package com.krolasyon.shadowpet.game;

import com.krolasyon.shadowpet.ShadowConfig;
import com.krolasyon.shadowpet.entity.Anim;
import com.krolasyon.shadowpet.entity.Mode;
import com.krolasyon.shadowpet.entity.ShadowBrain;
import com.krolasyon.shadowpet.entity.ShadowEntity;
import com.krolasyon.shadowpet.net.Msg;
import com.krolasyon.shadowpet.net.Net;
import com.krolasyon.shadowpet.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The shadow's gifts, all decided on the server. Every one of them has a stage it unlocks at and a cooldown; none of
 * them makes, moves or copies items, and none of them deals damage.
 *
 * Stage 1 (Basic): follows, reacts, warns (sound and gesture). Stage 2 (Awakened): Shadow Scout, Item Finder, Shadow
 * Mark, warnings that say where, Shadow Grip in Protect mode. Stage 3 (Ancient): Emergency Rescue, a stronger grip,
 * longer scouting and marks.
 */
public final class Abilities {
    private Abilities() {}

    // ================================================================== experience and evolution

    public static int need(int stage) {
        int s2 = ShadowConfig.STAGE2_XP.get();
        int s3 = Math.max(ShadowConfig.STAGE3_XP.get(), s2 + 1);
        return stage == 1 ? s2 : stage == 2 ? s3 : -1;
    }

    public static void addXp(ShadowEntity s, ServerPlayer o, ShadowData d, int base) {
        int add = Math.max(1, (int) Math.round(base * ShadowConfig.XP_MULTIPLIER.get()));
        d.setXp(d.xp() + add);
        checkEvolve(s, o, d);
    }

    public static void checkEvolve(ShadowEntity s, ServerPlayer o, ShadowData d) {
        int st = d.stage();
        int target = st;
        while (target < 3 && d.xp() >= need(target)) target++;
        if (target > st) evolve(s, o, d, target);
    }

    public static void evolve(ShadowEntity s, ServerPlayer o, ShadowData d, int stage) {
        d.setStage(stage);
        if (s != null) {
            s.setStage(stage);
            if (!s.hidden()) s.brain().startEvolve();
            s.level().playSound(null, s.getX(), s.getY(), s.getZ(), ModSounds.EVOLVE.get(), SoundSource.NEUTRAL, 1.0f, 1.0f);
        }
        String k = stage >= 3 ? "ancient" : "awakened";
        o.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 25));
        o.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("shadowpet.evolve.sub." + k).withStyle(ChatFormatting.GRAY)));
        o.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("shadowpet.stage." + stage).withStyle(stage >= 3 ? ChatFormatting.GOLD : ChatFormatting.LIGHT_PURPLE)));
        o.sendSystemMessage(Component.translatable("shadowpet.evolve.chat." + k).withStyle(ChatFormatting.LIGHT_PURPLE));
        ShadowManager.sendStatus(o);
    }

    // ================================================================== every tick

    public static void tickPassive(ShadowEntity s, ServerPlayer o, ShadowData d, int t, BlockPos lastGround) {
        if (t % 1200 == 0 && o.isAlive()) addXp(s, o, d, s.brain().isDark() ? 3 : 2);
        if (!o.isAlive() || o.isSpectator()) return;
        if (t % 5 == 0 && (o.isInLava() || o.getY() < o.level().getMinBuildHeight() - 6)) tryRescue(s, o, d, null, lastGround);
        if (s.hidden()) return;
        long now = o.level().getGameTime();
        if (d.stage() >= 2 && t % 60 == 13) itemFinder(s, o, d, now);
        if (s.mode() == Mode.PROTECT && t % 10 == 2) grip(s, o, d, now);
    }

    // ================================================================== Item Finder

    private static final Set<Item> VALUABLE = Set.of(Items.DIAMOND, Items.EMERALD, Items.GOLD_INGOT, Items.RAW_GOLD, Items.GOLD_BLOCK,
            Items.DIAMOND_BLOCK, Items.EMERALD_BLOCK, Items.NETHERITE_INGOT, Items.NETHERITE_SCRAP, Items.ANCIENT_DEBRIS,
            Items.ENDER_PEARL, Items.GOLDEN_APPLE, Items.NAME_TAG, Items.SADDLE, Items.LAPIS_BLOCK, Items.AMETHYST_SHARD,
            Items.DIAMOND_ORE, Items.DEEPSLATE_DIAMOND_ORE, Items.EMERALD_ORE, Items.DEEPSLATE_EMERALD_ORE, Items.SHULKER_SHELL,
            Items.BLAZE_ROD, Items.GHAST_TEAR, Items.PRISMARINE_CRYSTALS, Items.EXPERIENCE_BOTTLE);

    public static boolean valuable(ItemStack st) {
        if (st.isEmpty()) return false;
        if (st.isEnchanted() || st.getRarity() != Rarity.COMMON) return true;
        Item i = st.getItem();
        if (VALUABLE.contains(i)) return true;
        ResourceLocation k = BuiltInRegistries.ITEM.getKey(i);
        if (k.getNamespace().equals("minecraft") && (k.getPath().startsWith("diamond_") || k.getPath().startsWith("netherite_"))) return true;
        return ShadowConfig.EXTRA_VALUABLES.get().contains(k.toString());
    }

    private static void itemFinder(ShadowEntity s, ServerPlayer o, ShadowData d, long now) {
        if (!s.brain().idleOrInterruptible()) return;
        int r = ShadowConfig.FINDER_RANGE.get();
        ServerLevel l = o.serverLevel();
        ItemEntity best = null;
        double bd = (double) r * r;
        for (ItemEntity it : l.getEntitiesOfClass(ItemEntity.class, o.getBoundingBox().inflate(r), e -> e.isAlive() && valuable(e.getItem()))) {
            if (s.brain().wasNoticed(it.getId())) continue;
            double dd = it.distanceToSqr(o);
            if (dd < 6.25) { s.brain().notice(it.getId(), now); continue; }
            if (dd < bd) { bd = dd; best = it; }
        }
        if (best == null) return;
        s.brain().notice(best.getId(), now);
        s.brain().startPoint(best.blockPosition(), 70, best, 3.0);
        l.sendParticles(ParticleTypes.END_ROD, best.getX(), best.getY() + 0.6, best.getZ(), 6, 0.05, 0.35, 0.05, 0.005);
        o.playNotifySound(ModSounds.FIND.get(), SoundSource.NEUTRAL, 0.6f, 1.0f);
        ItemStack st = best.getItem();
        o.displayClientMessage(Component.translatable("shadowpet.found", st.getHoverName(), st.getCount(), (int) Math.round(Math.sqrt(bd)))
                .withStyle(ChatFormatting.AQUA), true);
        addXp(s, o, d, 2);
    }

    // ================================================================== Shadow Grip (Protect mode)

    private static void grip(ShadowEntity s, ServerPlayer o, ShadowData d, long now) {
        if (!ShadowConfig.ALLOW_GRIP.get() || d.stage() < 2 || !d.ready("grip", now) || !s.brain().idleOrInterruptible()) return;
        ServerLevel l = o.serverLevel();
        LivingEntity lastHurt = o.getLastHurtByMob();
        boolean recent = o.tickCount - o.getLastHurtByMobTimestamp() < 60;
        Mob target = null;
        double bd = 36;
        for (Mob m : l.getEntitiesOfClass(Mob.class, o.getBoundingBox().inflate(6), m -> m instanceof Enemy && m.isAlive())) {
            if (m.getTarget() != o && !(recent && lastHurt == m)) continue;
            double dd = m.distanceToSqr(o);
            if (dd < bd) { bd = dd; target = m; }
        }
        if (target == null) return;
        int dur = d.stage() >= 3 ? 80 : 60;
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, dur, 1), s);
        if (d.stage() >= 3) target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, dur, 0), s);
        s.brain().endTask();
        s.setPointPos(target.blockPosition());
        s.getLookControl().setLookAt(target, 30f, 30f);
        s.playAnim(Anim.GRIP);
        s.queueEvent(ShadowEntity.EV_GRIP);
        l.sendParticles(ParticleTypes.SQUID_INK, target.getX(), target.getY() + 0.3, target.getZ(), 8, 0.3, 0.1, 0.3, 0.01);
        l.playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.GRIP.get(), SoundSource.NEUTRAL, 0.7f, 1.0f);
        d.setReady("grip", now + ShadowConfig.cooldownTicks(l, ShadowConfig.GRIP_COOLDOWN.get()));
        addXp(s, o, d, 1);
    }

    // ================================================================== Emergency Rescue

    public static boolean tryRescue(ShadowEntity s, ServerPlayer o, ShadowData d, LivingEntity attacker, BlockPos lastGround) {
        if (!ShadowConfig.ALLOW_RESCUE.get() || d.stage() < 3 || o.isCreative() || o.isSpectator() || !o.isAlive()) return false;
        ServerLevel l = o.serverLevel();
        long now = l.getGameTime();
        if (!d.ready("rescue", now)) return false;
        float frac = o.getHealth() / Math.max(1f, o.getMaxHealth());
        boolean voidFall = o.getY() < l.getMinBuildHeight() - 6;
        boolean lava = o.isInLava();
        boolean low = frac <= ShadowConfig.RESCUE_HEALTH.get().floatValue();
        boolean danger = voidFall || lava && frac < 0.5f || low && (attacker != null || o.isOnFire() || o.getAirSupply() <= 0);
        if (!danger) return false;
        BlockPos to = null;
        if ((voidFall || lava) && lastGround != null && ShadowBrain.standable(l, lastGround)) to = lastGround;
        if (to == null && !voidFall) to = escape(l, o, attacker);
        if (to == null) return false;

        Vec3 old = o.position();
        l.sendParticles(ParticleTypes.REVERSE_PORTAL, old.x, old.y + 1, old.z, 30, 0.4, 0.8, 0.4, 0.05);
        l.sendParticles(ParticleTypes.LARGE_SMOKE, old.x, old.y + 0.5, old.z, 12, 0.3, 0.5, 0.3, 0.01);
        if (o.isPassenger()) o.stopRiding();
        o.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
        o.setDeltaMovement(Vec3.ZERO);
        o.hurtMarked = true;
        o.resetFallDistance();
        if (lava || o.isOnFire()) {
            o.clearFire();
            o.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 80, 0, false, true));
        }
        for (Mob m : l.getEntitiesOfClass(Mob.class, o.getBoundingBox().inflate(32), m -> m.getTarget() == o)) {
            m.setTarget(null);
            m.getNavigation().stop();
        }
        if (s.hidden()) { s.setHidden(false); d.setHidden(false); }
        BlockPos near = ShadowBrain.findNear(l, o.position(), 1.2, 2.0, s.getRandom(), 12);
        Vec3 sp = near != null ? Vec3.atBottomCenterOf(near) : o.position();
        s.moveTo(sp.x, sp.y, sp.z, o.getYRot(), 0f);
        s.getNavigation().stop();
        s.brain().startGuard(40);
        s.queueEvent(ShadowEntity.EV_RESCUE);
        l.playSound(null, o.getX(), o.getY(), o.getZ(), ModSounds.RESCUE.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        int cd = ShadowConfig.cooldownTicks(l, ShadowConfig.RESCUE_COOLDOWN.get());
        d.setReady("rescue", now + cd);
        o.sendSystemMessage(Component.translatable("shadowpet.rescue", time(cd)).withStyle(ChatFormatting.LIGHT_PURPLE));
        addXp(s, o, d, 5);
        ShadowManager.sendStatus(o);
        return true;
    }

    private static BlockPos escape(ServerLevel l, ServerPlayer o, LivingEntity attacker) {
        Vec3 from = attacker != null ? attacker.position() : o.position().add(o.getLookAngle());
        Vec3 away = o.position().subtract(from);
        Vec3 h = new Vec3(away.x, 0, away.z);
        if (h.lengthSqr() < 0.01) h = new Vec3(1, 0, 0);
        h = h.normalize();
        double base = Math.atan2(h.z, h.x);
        var r = o.getRandom();
        for (int i = 0; i < 64; i++) {
            double spread = i < 32 ? 1.2 : Math.PI;
            double a = base + (r.nextDouble() - 0.5) * 2 * spread;
            double dist = attacker != null ? 7 + r.nextDouble() * 6 : 3 + r.nextDouble() * 7;
            BlockPos p = ShadowBrain.ground(l, o.getX() + Math.cos(a) * dist, o.getBlockY(), o.getZ() + Math.sin(a) * dist, 4, 6);
            if (p == null) continue;
            if (attacker != null && p.distSqr(attacker.blockPosition()) < 36) continue;
            return p;
        }
        return null;
    }

    public static String time(long ticks) {
        long sec = (ticks + 19) / 20;
        return sec >= 60 ? (sec / 60) + ":" + String.format("%02d", sec % 60) : sec + "s";
    }

    // ================================================================== Shadow Scout

    private static final String[] CATS = {"spawner", "diamond", "debris", "emerald", "chest", "gold", "amethyst", "iron", "lava"};

    public static final class ScoutFindings {
        final Map<String, Integer> hostiles = new LinkedHashMap<>();
        final Map<String, Component> names = new LinkedHashMap<>();
        int animals;
        boolean dark;
        final int[] counts = new int[CATS.length];
        final BlockPos[] where = new BlockPos[CATS.length];
    }

    public static void scout(ServerPlayer o, ShadowData d, ShadowEntity s) {
        if (s == null || s.hidden()) { bar(o, "shadowpet.need_shadow"); return; }
        if (d.stage() < 2) { bar(o, "shadowpet.locked.awakened"); return; }
        long now = o.level().getGameTime();
        if (!d.ready("scout", now)) { o.displayClientMessage(Component.translatable("shadowpet.cooldown", time(d.remaining("scout", now))).withStyle(ChatFormatting.GRAY), true); return; }
        if (s.brain().blocksOrders()) { bar(o, "shadowpet.busy"); return; }
        int range = ShadowConfig.SCOUT_RANGE.get() * (d.stage() >= 3 ? 3 : 2) / 2;
        Vec3 look = o.getLookAngle();
        Vec3 h = new Vec3(look.x, 0, look.z);
        if (h.lengthSqr() < 0.01) h = Vec3.directionFromRotation(0, o.getYRot());
        h = h.normalize();
        Vec3 target = null;
        for (double dist = range; dist >= 5 && target == null; dist -= 3) {
            Vec3 c = o.position().add(h.scale(dist));
            BlockPos p = ShadowBrain.ground(s.level(), c.x, o.getBlockY(), c.z, 6, 8);
            if (p == null) continue;
            Path path = s.getNavigation().createPath(p, 1);
            if (path != null && path.canReach()) target = Vec3.atBottomCenterOf(p);
        }
        if (target == null) { bar(o, "shadowpet.scout.no_way"); return; }
        d.setReady("scout", now + ShadowConfig.cooldownTicks(o.level(), ShadowConfig.SCOUT_COOLDOWN.get()));
        s.brain().startScout(target);
        bar(o, "shadowpet.scout.start");
        s.level().playSound(null, s.getX(), s.getY(), s.getZ(), ModSounds.WHISPER.get(), SoundSource.NEUTRAL, 0.4f, 1.3f);
    }

    public static void scanEntities(ServerLevel l, BlockPos c, ServerPlayer o, ScoutFindings f) {
        for (Mob m : l.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(c).inflate(12), Mob::isAlive)) {
            if (m instanceof ShadowEntity) continue;
            if (m instanceof Enemy) {
                String k = BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).toString();
                f.hostiles.merge(k, 1, Integer::sum);
                f.names.putIfAbsent(k, m.getType().getDescription());
            } else if (m instanceof Animal) f.animals++;
        }
        long dt = Math.floorMod(l.getDayTime(), 24000L);
        boolean day = dt < 12300 || dt > 23850;
        f.dark = l.getMaxLocalRawBrightness(c) <= 7 && !(day && l.canSeeSky(c.above()));
    }

    private static final int R = 6, SIDE = R * 2 + 1, TOTAL = SIDE * SIDE * SIDE;

    /** look at up to {@code budget} blocks around the scout; returns where to continue, or -1 when done */
    public static int scanBlocks(ServerLevel l, BlockPos c, int idx, int budget, ScoutFindings f) {
        if (idx < 0) return -1;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int end = Math.min(TOTAL, idx + budget);
        for (; idx < end; idx++) {
            int dx = idx % SIDE - R, dy = idx / SIDE % SIDE - R, dz = idx / (SIDE * SIDE) - R;
            p.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
            if (!l.isLoaded(p)) continue;
            BlockState st = l.getBlockState(p);
            int cat = category(st);
            if (cat < 0) continue;
            boolean needsExposure = cat != 0 && cat != 4 && cat != 8;
            if (needsExposure && !exposed(l, p)) continue;
            f.counts[cat]++;
            if (f.where[cat] == null) f.where[cat] = p.immutable();
        }
        return idx >= TOTAL ? -1 : idx;
    }

    private static int category(BlockState st) {
        if (st.is(Blocks.SPAWNER)) return 0;
        if (st.is(BlockTags.DIAMOND_ORES)) return 1;
        if (st.is(Blocks.ANCIENT_DEBRIS)) return 2;
        if (st.is(BlockTags.EMERALD_ORES)) return 3;
        if (st.is(Blocks.CHEST) || st.is(Blocks.TRAPPED_CHEST) || st.is(Blocks.BARREL)) return 4;
        if (st.is(BlockTags.GOLD_ORES)) return 5;
        if (st.is(Blocks.BUDDING_AMETHYST)) return 6;
        if (st.is(BlockTags.IRON_ORES)) return 7;
        if (st.getFluidState().is(FluidTags.LAVA) && st.getFluidState().isSource()) return 8;
        return -1;
    }

    private static boolean exposed(ServerLevel l, BlockPos p) {
        for (Direction dir : Direction.values()) {
            BlockPos n = p.relative(dir);
            BlockState ns = l.getBlockState(n);
            if (ns.isAir() || !ns.getFluidState().isEmpty()) return true;
        }
        return false;
    }

    public static void scoutReport(ShadowEntity s, ServerPlayer o, ShadowData d, ScoutFindings f, BlockPos center) {
        List<Component> parts = new ArrayList<>();
        int hostiles = f.hostiles.values().stream().mapToInt(Integer::intValue).sum();
        if (hostiles > 0) {
            MutableComponent names = Component.empty();
            int n = 0;
            for (var e : f.hostiles.entrySet()) {
                if (n++ >= 3) break;
                if (n > 1) names.append(", ");
                names.append(Component.literal(e.getValue() + "× ")).append(f.names.get(e.getKey()));
            }
            parts.add(Component.translatable("shadowpet.scout.hostiles", hostiles, names).withStyle(ChatFormatting.RED));
        }
        if (f.animals > 0) parts.add(Component.translatable("shadowpet.scout.animals", f.animals).withStyle(ChatFormatting.GREEN));
        for (int i = 0; i < CATS.length; i++)
            if (f.counts[i] > 0) parts.add(Component.translatable("shadowpet.scout.found." + CATS[i], f.counts[i]).withStyle(i == 8 ? ChatFormatting.GOLD : ChatFormatting.AQUA));
        if (f.dark) parts.add(Component.translatable("shadowpet.scout.dark").withStyle(ChatFormatting.DARK_GRAY));
        if (parts.isEmpty()) parts.add(Component.translatable("shadowpet.scout.nothing").withStyle(ChatFormatting.GRAY));
        MutableComponent msg = Component.translatable("shadowpet.scout.report").withStyle(ChatFormatting.DARK_PURPLE).append(" ");
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) msg.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
            msg.append(parts.get(i));
        }
        o.sendSystemMessage(msg);
        for (int i = 0; i < CATS.length - 1; i++) {
            if (f.where[i] != null) { mark(o, d, s, f.where[i]); break; }
        }
        addXp(s, o, d, 4);
    }

    // ================================================================== Shadow Mark

    public static void mark(ServerPlayer o, ShadowData d, ShadowEntity s, BlockPos pos) {
        int ticks = ShadowConfig.MARK_SECONDS.get() * 20 * (d.stage() >= 3 ? 2 : 1);
        String dim = o.level().dimension().location().toString();
        d.setMark(pos, dim, o.level().getGameTime() + ticks);
        Net.send(o, Msg.of("mark").i("x", pos.getX()).i("y", pos.getY()).i("z", pos.getZ()).i("t", ticks).s("dim", dim));
        o.playNotifySound(ModSounds.MARK.get(), SoundSource.NEUTRAL, 0.6f, 1.0f);
        if (s != null && !s.hidden()) { s.setPointPos(pos); s.queueEvent(ShadowEntity.EV_MARK); }
    }

    public static void markLook(ServerPlayer o, ShadowData d, ShadowEntity s) {
        if (d.stage() < 2) { bar(o, "shadowpet.locked.awakened"); return; }
        long now = o.level().getGameTime();
        if (!d.ready("mark", now)) { o.displayClientMessage(Component.translatable("shadowpet.cooldown", time(d.remaining("mark", now))).withStyle(ChatFormatting.GRAY), true); return; }
        HitResult hit = o.pick(48, 1f, false);
        if (hit.getType() != HitResult.Type.BLOCK) { bar(o, "shadowpet.mark.nothing"); return; }
        BlockPos p = ((BlockHitResult) hit).getBlockPos();
        mark(o, d, s, p);
        d.setReady("mark", now + ShadowConfig.cooldownTicks(o.level(), ShadowConfig.MARK_COOLDOWN.get()));
        if (s != null && !s.hidden()) s.brain().startPoint(p, 50, null, 0);
        o.displayClientMessage(Component.translatable("shadowpet.mark.set", (int) Math.round(Math.sqrt(p.distToCenterSqr(o.position())))).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        addXp(s, o, d, 1);
    }

    /** the last action-bar message key (read by the dev autotest) */
    public static String lastBar = "";

    static void bar(ServerPlayer o, String key) {
        lastBar = key;
        o.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GRAY), true);
    }
}
