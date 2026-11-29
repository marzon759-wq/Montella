package com.krolasyon.nightdebt.story;

import com.krolasyon.nightdebt.NightDebt;
import com.krolasyon.nightdebt.compat.CreatureBase;
import com.krolasyon.nightdebt.entity.*;
import com.krolasyon.nightdebt.game.Cracks;
import com.krolasyon.nightdebt.game.Debt;
import com.krolasyon.nightdebt.game.Endings;
import com.krolasyon.nightdebt.net.Msg;
import com.krolasyon.nightdebt.net.Net;
import com.krolasyon.nightdebt.registry.ModEntities;
import com.krolasyon.nightdebt.registry.ModItems;
import com.krolasyon.nightdebt.registry.ModSounds;
import com.krolasyon.nightdebt.world.Sets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.Consumer;

/**
 * The story, run on the server: a chain of stages, each waiting for something (a sleep, three journals, three sealed
 * cracks, a place, a dawn), then playing a cutscene and setting the next objective.
 *
 * Prologue (the stripped village) - 1 Broken Beds (the journals of the Awake) - 2 Night Leak (the Crack Shadows) -
 * 3 The Keeper (Ilmen at the pillar) - 4 Sleepless (one night, awake, with it) - 5 Paying the Debt (the Vault) - an ending.
 */
public final class Story {
    private Story() {}

    // ================================================================== state, kept on the player
    public static CompoundTag st(ServerPlayer p) {
        CompoundTag d = p.getPersistentData();
        if (!d.contains("nightdebt_story")) d.put("nightdebt_story", new CompoundTag());
        return d.getCompound("nightdebt_story");
    }

    /** reading the stage never creates a story */
    public static String stage(ServerPlayer p) { return p.getPersistentData().getCompound("nightdebt_story").getString("stage"); }

    public static int act(ServerPlayer p) { return p.getPersistentData().getCompound("nightdebt_story").getInt("act"); }

    /** the story is going and its mechanics (debt, cracks, the Sleepless) are live */
    public static boolean running(ServerPlayer p) {
        String s = stage(p);
        return !s.isEmpty() && !s.equals("done");
    }

    static void stage(ServerPlayer p, String s) {
        CompoundTag t = st(p);
        t.putString("stage", s);
        t.putInt("t", 0);
        NightDebt.LOG.info("[STORY] {} -> {}", p.getName().getString(), s);
    }

    static void act(ServerPlayer p, int n) {
        if (act(p) == n && st(p).contains("act")) return;
        st(p).putInt("act", n);
        Net.toPlayer(p, Msg.of("act").i("n", n));
        Debt.sync(p);
    }

    static boolean once(ServerPlayer p, String flag) {
        CompoundTag t = st(p);
        if (t.getBoolean(flag)) return false;
        t.putBoolean(flag, true);
        return true;
    }

    static BlockPos pos(ServerPlayer p, String k) { return st(p).contains(k) ? BlockPos.of(st(p).getLong(k)) : null; }

    static void pos(ServerPlayer p, String k, BlockPos b) { st(p).putLong(k, b.asLong()); }

    public static void obj(ServerPlayer p, String key) { obj(p, key, ""); }

    public static void obj(ServerPlayer p, String key, String arg) {
        st(p).putString("obj", key);
        st(p).putString("obj_a", arg);
        Net.toPlayer(p, Msg.of("obj").s("key", key).s("a", arg));
    }

    /** where the objective points, shown as a marker; null for none */
    static void goal(ServerPlayer p, BlockPos b) {
        if (b == null) { st(p).remove("goal"); Net.toPlayer(p, Msg.of("goal").b("on", false)); return; }
        st(p).putLong("goal", b.asLong());
        Net.toPlayer(p, Msg.of("goal").b("on", true).i("x", b.getX()).i("y", b.getY()).i("z", b.getZ()));
    }

    public static void say(ServerPlayer p, String key) { Net.toPlayer(p, Msg.of("say").s("key", key)); }

    static ServerLevel ow(ServerPlayer p) { return p.server.overworld(); }

    // ================================================================== starting
    /** a new player in a new world: the village is built round them and the prologue begins */
    public static void start(ServerPlayer p) {
        ServerLevel l = ow(p);
        boolean again = st(p).getBoolean("looped");
        int seen = st(p).getInt("seen");
        CompoundTag t = new CompoundTag();
        t.putInt("seen", seen);
        t.putBoolean("looped", again);
        p.getPersistentData().put("nightdebt_story", t);
        p.getPersistentData().putBoolean("nightdebt_began", true);
        // the long sleep wakes you in another village, far from the last
        BlockPos near = again ? p.blockPosition().offset(1400 + l.random.nextInt(400), 0, 900 + l.random.nextInt(400)) : l.getSharedSpawnPos();
        BlockPos v = Sets.villageSite(l, near);
        BlockPos bed = Sets.village(l, v);
        Sets.writeNote(l, bed);
        pos(p, "village", v);
        pos(p, "bed", bed);
        BlockPos[] camps = Sets.campSites(l, v);
        for (int i = 0; i < 3; i++) pos(p, "camp" + i, camps[i]);
        BlockPos pil = Sets.pillarSite(l, v);
        pos(p, "pillar", pil);
        l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(true, p.server);
        l.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(true, p.server);
        l.setDayTime((l.getDayTime() / 24000L) * 24000L + 10200);
        Debt.setDebt(p, again ? 1 : 0);
        Debt.d(p).putFloat("wake", 30);
        p.teleportTo(l, v.getX() + 0.5, v.getY(), v.getZ() - 2.5, 180f, 0f);
        p.setRespawnPosition(Level.OVERWORLD, v, 0f, true, false);
        act(p, 0);
        stage(p, "intro");
        later(again ? 140 : 30, () -> playAt(p, "prologue", l, Vec3.atBottomCenterOf(v), 0f, () -> {
            stage(p, "sleep");
            obj(p, "sleep");
            goal(p, bed);
        }));
    }

    /** development: straight to a stage */
    public static void jump(ServerPlayer p, String s) {
        if (!running(p)) start(p);
        ServerLevel l = ow(p);
        switch (s) {
            case "camps" -> { pillarUp(p, false); toCamps(p); }
            case "seal" -> { pillarUp(p, false); act2(p); }
            case "pillar" -> { pillarUp(p, false); act3(p); }
            case "night" -> { pillarUp(p, false); ilmenAtPillar(p); act4(p); }
            case "return" -> { pillarUp(p, false); ilmenAtPillar(p); act(p, 4); stage(p, "return"); obj(p, "return"); }
            case "door" -> { pillarUp(p, false); ilmenAtPillar(p); act(p, 4); giveKey(p); }
            case "vault" -> { pillarUp(p, false); enterVault(p); }
            case "final" -> { pillarUp(p, false); enterVault(p); later(40, () -> { st(p).putInt("wave", st(p).getInt("waves")); stage(p, "waves"); st(p).putInt("pause", 1); }); }
            default -> stage(p, s);
        }
    }

    // ================================================================== every second, for each player in the story
    public static void tick(ServerPlayer p) {
        if (!running(p) || SESSIONS.containsKey(p.getUUID()) || ASKING.containsKey(p.getUUID())) return;
        CompoundTag s = st(p);
        int t = s.getInt("t") + 1;
        s.putInt("t", t);
        String stage = stage(p);
        ServerLevel l = p.serverLevel();
        long day = ow(p).getDayTime() % 24000L;
        boolean night = day > 13000 && day < 23000;
        // the Sleepless walks every night from the Keeper's warning on
        sleeplessDirector(p, stage, night);
        if (act(p) >= 2 && !stage.equals("waves") && !stage.equals("final") && !stage.startsWith("end")) Cracks.director(p);
        if (act(p) >= 2 && night && t % 30 == 0) echoDirector(p);
        // the goal marker follows the objective
        switch (stage) {
            case "camps" -> {
                int n = 0;
                for (int i = 0; i < 3; i++) {
                    Item j = ModItems.byName("journal_" + (i + 1));
                    if (!s.getBoolean("j" + i) && p.getInventory().contains(new ItemStack(j))) { s.putBoolean("j" + i, true); say(p, "think.journal"); }
                    if (s.getBoolean("j" + i)) n++;
                    BlockPos c = pos(p, "camp" + i);
                    if (c != null && p.blockPosition().distSqr(c) < 10 * 10 && once(p, "campseen" + i)) say(p, "think.camp");
                }
                if (!String.valueOf(n).equals(s.getString("obj_a"))) obj(p, "camps", String.valueOf(n));
                BlockPos next = null;
                double nd = Double.MAX_VALUE;
                for (int i = 0; i < 3; i++) if (!s.getBoolean("j" + i)) {
                    BlockPos c = pos(p, "camp" + i);
                    if (c != null && c.distSqr(p.blockPosition()) < nd) { nd = c.distSqr(p.blockPosition()); next = c; }
                }
                if (next != null && (!s.contains("goal") || s.getLong("goal") != next.asLong())) goal(p, next);
                if (n >= 3 && t > 3) {
                    goal(p, null);
                    stage(p, "sealers");
                    BlockPos pil = pos(p, "pillar");
                    playAt(p, "sealers", ow(p), Vec3.atBottomCenterOf(Sets.doorFront(pil, pos(p, "village"))), frontYaw(p), () -> act2(p));
                }
            }
            case "seal" -> {
                int n = s.getInt("sealed");
                if (!String.valueOf(n).equals(s.getString("obj_a"))) obj(p, "seal", String.valueOf(n));
                if (t == 60 && !p.getInventory().contains(new ItemStack(com.krolasyon.nightdebt.registry.ModBlocks.SEAL_LANTERN.get()))) say(p, "think.lantern");
                // point at the nearest crack
                var cs = Cracks.around(ow(p), p.position(), 220);
                CrackEntity near = null;
                for (CrackEntity c : cs) if (c.b() == 0 && (near == null || c.distanceToSqr(p) < near.distanceToSqr(p))) near = c;
                if (near != null && t % 3 == 0) goal(p, near.blockPosition());
                if (near != null && near.house && near.distanceToSqr(p) < 12 * 12 && once(p, "sawhouse")) {
                    say(p, "think.house");
                    later(140, () -> say(p, "think.echo"));
                }
                // a crack always somewhere, while there is sealing to do
                if (cs.isEmpty() && t % 20 == 0) {
                    double a = l.random.nextDouble() * Math.PI * 2;
                    Cracks.open(ow(p), p.getX() + Math.cos(a) * 45, p.getZ() + Math.sin(a) * 45, false, p);
                }
                if (n >= 3) act3(p);
            }
            case "pillar" -> {
                BlockPos f = Sets.doorFront(pos(p, "pillar"), pos(p, "village"));
                if (p.blockPosition().distSqr(f) < 18 * 18 && l.dimension() == Level.OVERWORLD) {
                    stage(p, "keeper");
                    goal(p, null);
                    ilmenAtPillar(p);
                    playAt(p, "keeper", ow(p), Vec3.atBottomCenterOf(f), frontYaw(p), () -> {});
                }
            }
            case "night" -> {
                if (!night && !s.getBoolean("dark")) {
                    if (t % 60 == 1) obj(p, "wait_night");
                } else if (night) {
                    if (!s.getBoolean("dark")) {
                        s.putBoolean("dark", true);
                        obj(p, "survive");
                        later(400, () -> say(p, "sl.1"));
                    }
                    if (t % 20 == 0) Net.toPlayer(p, Msg.of("dawn").i("secs", (int) ((23000 - day) / 20)));
                } else {
                    // first light
                    Net.toPlayer(p, Msg.of("dawn").i("secs", 0));
                    act(p, 4);
                    stage(p, "return");
                    say(p, "think.dawn");
                    obj(p, "return");
                    ilmenAtPillar(p);
                    goal(p, Sets.doorFront(pos(p, "pillar"), pos(p, "village")));
                }
            }
            case "return" -> {
                BlockPos f = Sets.doorFront(pos(p, "pillar"), pos(p, "village"));
                if (t % 10 == 1) goal(p, f);
                if (p.blockPosition().distSqr(f) < 12 * 12 && l.dimension() == Level.OVERWORLD) {
                    stage(p, "key");
                    goal(p, null);
                    ilmenAtPillar(p);
                    playAt(p, "key", ow(p), Vec3.atBottomCenterOf(f), frontYaw(p), () -> giveKey(p));
                }
            }
            case "door" -> {
                if (t % 10 == 1) goal(p, Sets.doorFront(pos(p, "pillar"), pos(p, "village")));
                if (!p.getInventory().contains(new ItemStack(ModItems.VAULT_KEY.get())) && t % 30 == 0) p.getInventory().add(new ItemStack(ModItems.VAULT_KEY.get()));
            }
            case "waves" -> waves(p);
            default -> {}
        }
    }

    // ================================================================== the acts
    /** after the first sleep: the pillar comes up on the horizon */
    public static void onSlept(ServerPlayer p) {
        String s = stage(p);
        if (s.equals("sleep")) {
            stage(p, "morning");
            goal(p, null);
            later(30, () -> {
                BlockPos v = pos(p, "village"), pil = pos(p, "pillar");
                Vec3 o = Vec3.atBottomCenterOf(v);
                playAt(p, "pillar", ow(p), o, yawTo(o, Vec3.atCenterOf(pil)), () -> toCamps(p));
            });
        }
    }

    static float yawTo(Vec3 from, Vec3 to) { return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z)); }

    /** the frame at the pillar's door: local +z points out of the door, toward the village */
    static float frontYaw(ServerPlayer p) {
        Direction d = Sets.doorSide(pos(p, "pillar"), pos(p, "village"));
        return d.toYRot();
    }

    static void pillarUp(ServerPlayer p, boolean slow) {
        if (st(p).getBoolean("pillar_up")) return;
        st(p).putBoolean("pillar_up", true);
        ServerLevel l = ow(p);
        BlockPos pil = pos(p, "pillar"), v = pos(p, "village");
        Sets.plaza(l, pil);
        if (!slow) { Sets.pillar(l, pil, v); return; }
        for (int k = 0; k < Sets.PILLAR_H; k++) {
            final int kk = k;
            later(k / 2, () -> Sets.pillarLayer(l, pil, v, kk));
        }
        l.playSound(null, pil.getX(), pil.getY() + 20, pil.getZ(), ModSounds.get("pillar_rise"), SoundSource.AMBIENT, 30f, 0.8f);
    }

    static void toCamps(ServerPlayer p) {
        pillarUp(p, false);
        act(p, 1);
        stage(p, "camps");
        ServerLevel l = ow(p);
        for (int i = 0; i < 3; i++) if (once(p, "campbuilt" + i)) Sets.camp(l, pos(p, "camp" + i), i);
        later(60, () -> say(p, "think.camps"));
        obj(p, "camps", "0");
    }

    static void act2(ServerPlayer p) {
        act(p, 2);
        stage(p, "seal");
        obj(p, "seal", String.valueOf(st(p).getInt("sealed")));
        // the first crack opens in front of them, and it has their house in it
        if (once(p, "firstcrack")) {
            ServerLevel l = ow(p);
            Vec3 look = p.getViewVector(1f).multiply(1, 0, 1).normalize();
            if (look.lengthSqr() < 0.1) look = new Vec3(0, 0, 1);
            Vec3 at = p.position().add(look.scale(34));
            CrackEntity c = Cracks.open(l, at.x, at.z, true, p);
            if (c != null) {
                c.first = true;
                later(50, () -> playAt(p, "crack", l, c.position(), yawTo(p.position(), c.position()), () -> {}));
            }
        }
    }

    static void act3(ServerPlayer p) {
        act(p, 3);
        stage(p, "pillar");
        say(p, "think.lean");
        obj(p, "pillar");
        ilmenAtPillar(p);
        goal(p, Sets.doorFront(pos(p, "pillar"), pos(p, "village")));
    }

    static void act4(ServerPlayer p) {
        act(p, 4);
        stage(p, "night");
        st(p).putBoolean("dark", false);
        obj(p, "wait_night");
    }

    static IlmenEntity ilmenAtPillar(ServerPlayer p) {
        ServerLevel l = ow(p);
        BlockPos pil = pos(p, "pillar"), v = pos(p, "village");
        pillarUp(p, false);
        Direction d = Sets.doorSide(pil, v);
        BlockPos at = pil.relative(d, 7);
        var have = l.getEntitiesOfClass(IlmenEntity.class, new AABB(at).inflate(32));
        if (!have.isEmpty()) return have.get(0);
        IlmenEntity e = ModEntities.ILMEN.get().create(l);
        e.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, d.toYRot(), 0);
        e.setYHeadRot(d.toYRot());
        e.setYBodyRot(d.toYRot());
        l.addFreshEntity(e);
        return e;
    }

    static void giveKey(ServerPlayer p) {
        stage(p, "door");
        if (!p.getInventory().contains(new ItemStack(ModItems.VAULT_KEY.get()))) p.getInventory().add(new ItemStack(ModItems.VAULT_KEY.get()));
        act(p, 4);
        obj(p, "vault");
        goal(p, Sets.doorFront(pos(p, "pillar"), pos(p, "village")));
    }

    /** the key in the door: down into the Vault */
    public static void onDoor(ServerPlayer p) {
        String s = stage(p);
        boolean key = p.getMainHandItem().is(ModItems.VAULT_KEY.get()) || p.getInventory().contains(new ItemStack(ModItems.VAULT_KEY.get()));
        if (!key || !(s.equals("door") || s.equals("waves") || s.equals("final"))) {
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable("hud.nightdebt.locked"), true);
            return;
        }
        enterVault(p);
    }

    static void enterVault(ServerPlayer p) {
        ServerLevel vault = p.server.getLevel(Sets.VAULT);
        if (vault == null) return;
        if (!Sets.vaultBuilt(vault)) Sets.vault(vault);
        act(p, 5);
        goal(p, null);
        BlockPos e = Sets.VAULT_ENTRY;
        p.teleportTo(vault, e.getX() + 0.5, e.getY(), e.getZ() + 0.5, 0f, 0f);
        if (!stage(p).equals("waves")) {
            int debt = Debt.debt(p);
            st(p).putInt("waves", Mth.clamp(debt + 2, 3, 10));
            st(p).putInt("wave", 0);
            st(p).putInt("pause", 6);
            stage(p, "vault_in");
            later(20, () -> {
                IlmenEntity il = ilmenInVault(p);
                playAt(p, "vault", vault, Vec3.atBottomCenterOf(Sets.VAULT_C.above()), 0f, () -> {
                    stage(p, "waves");
                    obj(p, "waves", String.valueOf(st(p).getInt("waves")));
                });
            });
        }
    }

    static IlmenEntity ilmenInVault(ServerPlayer p) {
        ServerLevel vault = p.server.getLevel(Sets.VAULT);
        var have = vault.getEntitiesOfClass(IlmenEntity.class, new AABB(Sets.VAULT_C).inflate(40));
        if (!have.isEmpty()) return have.get(0);
        IlmenEntity e = ModEntities.ILMEN.get().create(vault);
        e.moveTo(0.5, Sets.VAULT_C.getY() + 1, 3.5, 180f, 0);
        e.setYHeadRot(180f);
        e.setYBodyRot(180f);
        vault.addFreshEntity(e);
        return e;
    }

    // ================================================================== act 5: every owed night, one after another
    static void waves(ServerPlayer p) {
        ServerLevel vault = p.server.getLevel(Sets.VAULT);
        if (vault == null || p.level() != vault) return;
        CompoundTag s = st(p);
        int total = s.getInt("waves"), w = s.getInt("wave");
        int pause = s.getInt("pause");
        if (pause > 0) {
            s.putInt("pause", pause - 1);
            if (pause - 1 == 0) {
                if (w >= total) { finale(p); return; }
                startWave(p, vault, w + 1, total);
            }
            return;
        }
        List<Mob> alive = vault.getEntitiesOfClass(Mob.class, new AABB(Sets.VAULT_C).inflate(60), m -> m.getTags().contains("nightdebt_wave") && m.isAlive());
        int el = s.getInt("wave_t") + 1;
        s.putInt("wave_t", el);
        // the ones who fall off the edge into the dark are gone too
        for (Mob m : alive) if (m.getY() < Sets.VAULT_C.getY() - 30) m.discard();
        if (alive.isEmpty() || el > 90) {
            for (Mob m : alive) { vault.sendParticles(ParticleTypes.LARGE_SMOKE, m.getX(), m.getY() + 1, m.getZ(), 12, 0.3, 0.5, 0.3, 0.01); m.discard(); }
            Net.toPlayer(p, Msg.of("title").s("t", "hud.nightdebt.paid").s("s", "").s("a", ""));
            vault.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("toll"), SoundSource.MASTER, 1.5f, 1.2f);
            // every night paid is a night off the debt
            Debt.setDebt(p, Debt.debt(p) - 1);
            Debt.addWake(p, -10);
            s.putInt("pause", 8);
            obj(p, "waves", String.valueOf(total - w));
            NightDebt.LOG.info("[STORY] night {} of {} paid", w, total);
        } else if (el % 15 == 0) {
            // stragglers come to the player
            for (Mob m : alive) if (m.getTarget() == null) m.setTarget(p);
        }
    }

    static void startWave(ServerPlayer p, ServerLevel vault, int w, int total) {
        CompoundTag s = st(p);
        s.putInt("wave", w);
        s.putInt("wave_t", 0);
        Net.toPlayer(p, Msg.of("title").s("t", "hud.nightdebt.night_n").s("s", "hud.nightdebt.night_sub").s("a", w + "|" + total));
        vault.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("toll"), SoundSource.MASTER, 2f, 0.7f);
        if (w == 1 || w == total) say(p, "think.wave");
        int n = Math.min(12, 2 + w + Debt.debt(p) / 3);
        for (int i = 0; i < n; i++) {
            BlockPos at = Sets.vaultEdge(vault, i + w * 7);
            int k = vault.random.nextInt(10);
            EntityType<? extends Mob> type;
            if (w >= 2 && k < 3) type = ModEntities.ECHO.get();
            else if (k < 5) type = EntityType.ZOMBIE;
            else if (k < 7) type = EntityType.SKELETON;
            else if (k < 8 && w >= 3) type = EntityType.STRAY;
            else if (k < 9) type = EntityType.SPIDER;
            else type = w >= 4 ? EntityType.WITHER_SKELETON : EntityType.HUSK;
            Mob m = type.create(vault);
            if (m == null) continue;
            m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, vault.random.nextFloat() * 360, 0);
            m.addTag("nightdebt_wave");
            m.setPersistenceRequired();
            if (type == EntityType.SKELETON || type == EntityType.STRAY) m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(net.minecraft.world.item.Items.BOW));
            if (type == EntityType.WITHER_SKELETON) m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(net.minecraft.world.item.Items.STONE_SWORD));
            m.setTarget(p);
            vault.addFreshEntity(m);
            vault.sendParticles(ParticleTypes.LARGE_SMOKE, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 14, 0.3, 0.6, 0.3, 0.01);
        }
        if (w >= 5) for (int i = 0; i < Math.min(3, w - 4); i++) {
            Mob ph = EntityType.PHANTOM.create(vault);
            if (ph == null) continue;
            ph.moveTo(vault.random.nextInt(20) - 10, Sets.VAULT_C.getY() + 14, vault.random.nextInt(20) - 10, 0, 0);
            ph.addTag("nightdebt_wave");
            ph.setPersistenceRequired();
            vault.addFreshEntity(ph);
        }
    }

    /** dying in the Vault: back to its edge, and the night you were living starts again */
    public static void onVaultDeath(ServerPlayer p) {
        ServerLevel vault = p.server.getLevel(Sets.VAULT);
        if (vault == null) return;
        for (Mob m : vault.getEntitiesOfClass(Mob.class, new AABB(Sets.VAULT_C).inflate(60), m -> m.getTags().contains("nightdebt_wave"))) m.discard();
        CompoundTag s = st(p);
        if (stage(p).equals("waves") && s.getInt("pause") == 0) {
            s.putInt("wave", Math.max(0, s.getInt("wave") - 1));
            s.putInt("pause", 6);
        }
        BlockPos e = Sets.VAULT_ENTRY;
        p.teleportTo(vault, e.getX() + 0.5, e.getY(), e.getZ() + 0.5, 0f, 0f);
        later(40, () -> say(p, "think.died"));
    }

    static void finale(ServerPlayer p) {
        stage(p, "final");
        ServerLevel vault = p.server.getLevel(Sets.VAULT);
        for (SleeplessEntity e : vault.getEntitiesOfClass(SleeplessEntity.class, new AABB(Sets.VAULT_C).inflate(80))) e.discard();
        ilmenInVault(p);
        playAt(p, "final", vault, Vec3.atBottomCenterOf(Sets.VAULT_C.above()), 0f, () -> {});
    }

    // ================================================================== the Sleepless and the Echoes
    static void sleeplessDirector(ServerPlayer p, String stage, boolean night) {
        boolean wanted;
        ServerLevel l = p.serverLevel();
        if (l.dimension() == Sets.VAULT) wanted = stage.equals("waves");
        else wanted = night && l.dimension() == Level.OVERWORLD && act(p) >= 4
                && (stage.equals("night") || stage.equals("return") || stage.equals("door") || stage.equals("key"));
        var have = l.getEntitiesOfClass(SleeplessEntity.class, p.getBoundingBox().inflate(150), e -> !e.scripted);
        if (!wanted) {
            for (SleeplessEntity e : have) {
                l.sendParticles(ParticleTypes.SQUID_INK, e.getX(), e.getY() + 1.4, e.getZ(), 30, 0.3, 0.8, 0.3, 0.02);
                e.discard();
            }
            return;
        }
        if (have.isEmpty() && !p.isCreative()) {
            SleeplessEntity e = ModEntities.SLEEPLESS.get().create(l);
            if (e == null) return;
            e.moveTo(p.getX(), p.getY(), p.getZ(), 0, 0);
            l.addFreshEntity(e);
            e.behind(p, l.dimension() == Sets.VAULT ? 16 : 30);
            if (l.dimension() == Sets.VAULT) {
                Vec3 d = e.position().subtract(Vec3.atCenterOf(Sets.VAULT_C)).multiply(1, 0, 1).normalize().scale(14);
                e.moveTo(d.x, Sets.VAULT_C.getY() + 1, d.z, e.getYRot(), 0);
            }
            if (once(p, "sl_first")) later(60, () -> say(p, "sl.2"));
        }
    }

    static void echoDirector(ServerPlayer p) {
        if (Debt.debt(p) < 3 || p.level().dimension() != Level.OVERWORLD) return;
        BlockPos home = Sets.homeOf(p);
        if (home == null) return;
        double d = Math.sqrt(home.distSqr(p.blockPosition()));
        if (d < 24 || d > 90) return;
        ServerLevel l = p.serverLevel();
        if (!l.getEntitiesOfClass(EchoEntity.class, new AABB(home).inflate(20)).isEmpty() || l.random.nextInt(3) != 0) return;
        EchoEntity e = ModEntities.ECHO.get().create(l);
        if (e == null) return;
        int y = Sets.ground(l, home.getX() + 2, home.getZ() + 2);
        e.moveTo(home.getX() + 2.5, y, home.getZ() + 2.5, 0, 0);
        e.restrictTo(home, 10);
        l.addFreshEntity(e);
    }

    // ================================================================== sleep
    /** may the player sleep now? (null: yes; otherwise the reason, and something may happen instead) */
    public static String sleepBlocked(ServerPlayer p, BlockPos bed) {
        if (!running(p)) return null;
        String s = stage(p);
        if (s.equals("night") || ((s.equals("return") || s.equals("door") || s.equals("key")) && act(p) >= 4)) {
            if (!SESSIONS.containsKey(p.getUUID())) bedhead(p, bed);
            return "hud.nightdebt.nosleep";
        }
        if (s.equals("intro") || s.startsWith("end") || s.equals("final") || s.equals("waves")) return "hud.nightdebt.nosleep";
        return null;
    }

    /** you lie down, and it is standing at the head of the bed */
    static void bedhead(ServerPlayer p, BlockPos bed) {
        ServerLevel l = p.serverLevel();
        var st = l.getBlockState(bed);
        Direction f = st.hasProperty(net.minecraft.world.level.block.BedBlock.FACING) ? st.getValue(net.minecraft.world.level.block.BedBlock.FACING) : p.getDirection();
        BlockPos head = st.hasProperty(net.minecraft.world.level.block.BedBlock.PART) && st.getValue(net.minecraft.world.level.block.BedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.FOOT ? bed.relative(f) : bed;
        Debt.addWake(p, 10);
        playAt(p, "bedhead", l, Vec3.atBottomCenterOf(head).add(0, 0.56, 0), f.toYRot(), () -> say(p, "bh.2"));
    }

    // ================================================================== things the player does
    public static void onRead(ServerPlayer p, String id) {
        if (id.startsWith("journal_")) st(p).putBoolean("read_" + id, true);
    }

    public static void onSealed(ServerPlayer p) {
        if (!stage(p).equals("seal")) return;
        st(p).putInt("sealed", st(p).getInt("sealed") + 1);
    }

    /** right-click on one of the Awake: a shard of night for a morning in a bottle, or a word */
    public static void onAwake(ServerPlayer p, AwakeVillagerEntity a) {
        ItemStack held = p.getMainHandItem();
        if (held.is(ModItems.NIGHT_SHARD.get())) {
            held.shrink(1);
            p.getInventory().add(new ItemStack(ModItems.DAWN_TINCTURE.get()));
            a.playAction("offer");
            say(p, "aw.trade");
            a.level().playSound(null, a.getX(), a.getY(), a.getZ(), net.minecraft.sounds.SoundEvents.BREWING_STAND_BREW, SoundSource.NEUTRAL, 1f, 0.8f);
            return;
        }
        int k = st(p).getInt("awk") % 4;
        st(p).putInt("awk", k + 1);
        a.playAction(k % 2 == 0 ? "whisper" : "flinch");
        say(p, "aw." + (k + 1));
    }

    // ================================================================== endings
    static void ending(ServerPlayer p, String which) {
        stage(p, "end_" + which);
        ServerLevel vault = p.server.getLevel(Sets.VAULT);
        Vec3 c = Vec3.atBottomCenterOf(Sets.VAULT_C.above());
        switch (which) {
            case "dawn" -> playAt(p, "dawn_end", vault, c, 0f, () -> Endings.dawn(p));
            case "keeper" -> playAt(p, "keeper_end", vault, c, 0f, () -> Endings.keeper(p));
            default -> {
                // you flee up the stairs and lie down in the last bed with wool
                BlockPos bed = pos(p, "bed");
                ServerLevel l = ow(p);
                var bs = l.getBlockState(bed);
                Direction f = bs.hasProperty(net.minecraft.world.level.block.BedBlock.FACING) ? bs.getValue(net.minecraft.world.level.block.BedBlock.FACING) : Direction.NORTH;
                playAt(p, "sleep_end", l, Vec3.atBottomCenterOf(bed.relative(f)).add(0, 0.56, 0), f.toYRot(), () -> Endings.longSleep(p));
            }
        }
    }

    // ================================================================== choices
    static final Map<UUID, Consumer<String>> ASKING = new HashMap<>();

    static void ask(ServerPlayer p, String id, Consumer<String> then) {
        ASKING.put(p.getUUID(), then);
        Net.toPlayer(p, Msg.of("choice").s("id", id).i("secs", id.equals("end") ? 30 : 15));
    }

    public static void onPick(ServerPlayer p, String id, String pick) {
        Consumer<String> c = ASKING.remove(p.getUUID());
        if (c == null) return;
        String[] opts = Lines.CHOICES.get(id);
        if (opts == null) return;
        if (!Arrays.asList(opts).contains(pick)) pick = opts[0];
        NightDebt.LOG.info("[STORY] choice {} -> {}", id, pick);
        st(p).putString("pick_" + id, pick);
        c.accept(pick);
    }

    /** what each choice leads to */
    static void afterChoice(ServerPlayer p, String id, String pick) {
        switch (id) {
            case "believe" -> {
                say(p, "kp." + pick);
                act4(p);
            }
            case "end" -> ending(p, pick);
            default -> {}
        }
    }

    // ================================================================== cutscenes
    static final Map<UUID, Session> SESSIONS = new HashMap<>();

    public static boolean inCut(ServerPlayer p) { return SESSIONS.containsKey(p.getUUID()); }

    public static void playAt(ServerPlayer p, String id, ServerLevel where, Vec3 origin, float yaw, Runnable then) {
        Cut c = Cuts.ALL.get(id);
        if (c == null || where == null) { then.run(); return; }
        Session old = SESSIONS.remove(p.getUUID());
        if (old != null) old.cleanup(false);
        Session s = new Session(p, c, where, origin, yaw, then);
        SESSIONS.put(p.getUUID(), s);
        s.begin();
    }

    public static void onCutDone(ServerPlayer p) {
        Session s = SESSIONS.get(p.getUUID());
        if (s != null && s.t > 20) s.end();
    }

    private static final List<Object[]> LATER = new ArrayList<>();
    private static int clock;

    /** run something a number of server ticks from now */
    public static void later(int ticks, Runnable r) { LATER.add(new Object[]{clock + ticks, r}); }

    public static void serverTick(MinecraftServer server) {
        clock++;
        if (!LATER.isEmpty()) for (Object[] o : new ArrayList<>(LATER)) if ((int) o[0] <= clock) {
            LATER.remove(o);
            try { ((Runnable) o[1]).run(); } catch (Throwable ex) { NightDebt.LOG.error("[STORY] a later job failed", ex); }
        }
        for (Session s : new ArrayList<>(SESSIONS.values())) s.tick();
        if (clock % 20 == 0) for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            try { tick(p); Debt.tick(p); } catch (Throwable ex) { NightDebt.LOG.error("[STORY] tick failed", ex); }
        }
    }

    /** a running cutscene: its clock, the people and things in it */
    public static final class Session {
        public final ServerPlayer p;
        public final Cut cut;
        public final Vec3 o;
        public final float yaw;
        final Runnable then;
        int t;
        final Map<String, Entity> things = new HashMap<>();
        final List<Mover> movers = new ArrayList<>();
        Vec3 home;
        net.minecraft.resources.ResourceKey<Level> homeDim;
        float homeYaw, homePitch;
        boolean ended;
        long[] timeRamp;
        final ServerLevel where;

        Session(ServerPlayer p, Cut cut, ServerLevel where, Vec3 o, float yaw, Runnable then) {
            this.p = p; this.cut = cut; this.where = where; this.o = o; this.yaw = yaw; this.then = then;
        }

        public ServerLevel lvl() { return where; }

        public Vec3 at(double lx, double ly, double lz) {
            double a = Math.toRadians(yaw), c = Math.cos(a), s = Math.sin(a);
            return new Vec3(o.x + lx * c - lz * s, o.y + ly, o.z + lx * s + lz * c);
        }

        void begin() {
            home = p.position();
            homeDim = p.level().dimension();
            homeYaw = p.getYRot();
            homePitch = p.getXRot();
            if (p.isSleeping()) p.stopSleeping();
            // the set may be far away: the body goes with the camera so the world is loaded there
            if (o.distanceTo(p.position()) > 48 || !p.level().dimension().equals(lvl().dimension())) {
                // somewhere free near the set, on top of whatever is there
                Vec3 w = at(0, 0, 9);
                int top = Sets.height(lvl(), net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, Mth.floor(w.x), Mth.floor(w.z));
                p.teleportTo(lvl(), w.x, Math.max(w.y + 1, top + 1), w.z, p.getYRot(), 0);
            }
            p.setInvulnerable(true);
            p.setNoGravity(true);
            p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 999999, 0, false, false));
            Net.toPlayer(p, Msg.of("cut").s("id", cut.id).d("x", o.x).d("y", o.y).d("z", o.z).f("yaw", yaw));
            NightDebt.LOG.info("[STORY] cut {} begins", cut.id);
        }

        void tick() {
            if (ended) return;
            for (Cut.Ev e : cut.events) if (e.t() == t) {
                try { e.run().accept(this); } catch (Throwable ex) { NightDebt.LOG.error("[STORY] event failed in {} at {}", cut.id, t, ex); }
            }
            for (Iterator<Mover> it = movers.iterator(); it.hasNext(); ) if (it.next().step(t)) it.remove();
            if (timeRamp != null) {
                float k = Mth.clamp((t - timeRamp[2]) / (float) timeRamp[3], 0, 1);
                long base = p.server.overworld().getDayTime() / 24000L * 24000L;
                p.server.overworld().setDayTime(base + (long) Mth.lerp(k, timeRamp[0], timeRamp[1]));
            }
            p.setDeltaMovement(Vec3.ZERO);
            if (t == 4 || t == 30) for (Entity e : things.values()) retrack(e);
            t++;
            if (t > cut.length + 80) end();
        }

        void end() {
            if (ended) return;
            ended = true;
            SESSIONS.remove(p.getUUID());
            cleanup(true);
            Net.toPlayer(p, Msg.of("cut_end"));
            NightDebt.LOG.info("[STORY] cut {} ends", cut.id);
            if (cut.choice != null) ask(p, cut.choice, pick -> { then.run(); afterChoice(p, cut.choice, pick); });
            else then.run();
        }

        void cleanup(boolean restore) {
            for (Entity e : things.values()) if (e != null && !e.getTags().contains("keep")) e.discard();
            p.removeEffect(MobEffects.INVISIBILITY);
            p.setInvulnerable(false);
            p.setNoGravity(false);
            if (restore && home != null && (p.position().distanceTo(home) > 2 || !p.level().dimension().equals(homeDim))) {
                ServerLevel hl = p.server.getLevel(homeDim);
                if (hl != null) p.teleportTo(hl, home.x, home.y, home.z, homeYaw, homePitch);
            }
        }

        // ------------------------------------------------------------------ what events can do
        public Entity spawn(String kind, double lx, double ly, double lz, float lyaw) {
            EntityType<?> type = switch (kind) {
                case "sleepless" -> ModEntities.SLEEPLESS.get();
                case "ilmen" -> ModEntities.ILMEN.get();
                case "echo" -> ModEntities.ECHO.get();
                default -> ModEntities.AWAKE.get();
            };
            Entity e = type.create(lvl());
            if (e instanceof SleeplessEntity se) se.scripted = true;
            if (e instanceof Mob m) m.setNoAi(true);
            Vec3 w = at(lx, ly, lz);
            e.moveTo(w.x, w.y, w.z, yaw + lyaw, 0);
            e.setYHeadRot(yaw + lyaw);
            if (e instanceof Mob m) m.setYBodyRot(yaw + lyaw);
            lvl().addFreshEntity(e);
            things.put(kind, e);
            return e;
        }

        /** Ilmen where he already stands near the set, or a new one (who stays) */
        public void ilmen(double lx, double ly, double lz, float lyaw) {
            var have = lvl().getEntitiesOfClass(IlmenEntity.class, new AABB(o, o).inflate(40));
            Entity e;
            if (!have.isEmpty()) {
                e = have.get(0);
                things.put("ilmen", e);
                e.addTag("keep");
                put(e, lx, ly, lz, lyaw);
            } else {
                e = spawn("ilmen", lx, ly, lz, lyaw);
                e.addTag("keep");
            }
        }

        public void anim(String kind, String anim) { if (things.get(kind) instanceof CreatureBase c) c.setAnim(anim); }

        public void act(String kind, String action) { if (things.get(kind) instanceof CreatureBase c) c.playAction(action); }

        public void moveThing(String kind, double lx, double ly, double lz, float lyaw, int ticks) {
            Entity e = things.get(kind);
            if (e != null) move(e, lx, ly, lz, lyaw, ticks);
        }

        public void place(String kind, double lx, double ly, double lz, float lyaw) {
            Entity e = things.get(kind);
            if (e != null) put(e, lx, ly, lz, lyaw);
        }

        public void gone(String kind) { Entity e = things.remove(kind); if (e != null) e.discard(); }

        public void sound(String name, float vol, float pitch) {
            lvl().playSound(null, o.x, o.y + 1, o.z, ModSounds.get(name), SoundSource.MASTER, vol, pitch);
        }

        public void soundAt(String name, double lx, double ly, double lz, float vol, float pitch) {
            Vec3 w = at(lx, ly, lz);
            lvl().playSound(null, w.x, w.y, w.z, ModSounds.get(name), SoundSource.MASTER, vol, pitch);
        }

        public void time(long t0, long t1, int ticks) { timeRamp = new long[]{t0, t1, t, Math.max(1, ticks)}; }

        /** let the camera see in the dark for a moment (the face over the bed must be seen) */
        public void see(int ticks) { p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, ticks, 0, false, false)); }

        public void shake(int ticks) { Net.toPlayer(p, Msg.of("shake").i("ticks", ticks)); }

        public void scare(int ticks) { Net.toPlayer(p, Msg.of("scare").i("ticks", ticks)); }

        public void puff(double lx, double ly, double lz, int n) {
            Vec3 w = at(lx, ly, lz);
            lvl().sendParticles(ParticleTypes.LARGE_SMOKE, w.x, w.y, w.z, n, 0.3, 0.4, 0.3, 0.01);
        }

        public void motes(double lx, double ly, double lz, int n) {
            Vec3 w = at(lx, ly, lz);
            lvl().sendParticles(ParticleTypes.END_ROD, w.x, w.y, w.z, n, 0.6, 0.8, 0.6, 0.03);
        }

        public void ink(double lx, double ly, double lz, int n, double spread) {
            Vec3 w = at(lx, ly, lz);
            lvl().sendParticles(ParticleTypes.SQUID_INK, w.x, w.y, w.z, n, spread, spread * 0.6, spread, 0.02);
        }

        /** the writing appears on the village wall */
        public void scrawl() {
            BlockPos v = pos(p, "village");
            if (v != null) Sets.writeWall(lvl(), v);
        }

        /** the pillar comes up out of the ground on the horizon */
        public void raisePillar() { pillarUp(p, true); }

        public void give(ItemStack s) { p.getInventory().add(s); }

        public ServerPlayer player() { return p; }

        void put(Entity e, double lx, double ly, double lz, float lyaw) {
            Vec3 w = at(lx, ly, lz);
            e.moveTo(w.x, w.y, w.z, yaw + lyaw, 0);
            e.setYHeadRot(yaw + lyaw);
            if (e instanceof Mob m) m.setYBodyRot(yaw + lyaw);
            movers.removeIf(m -> m.e == e);
        }

        void move(Entity e, double lx, double ly, double lz, float lyaw, int ticks) {
            movers.removeIf(m -> m.e == e);
            movers.add(new Mover(e, e.position(), at(lx, ly, lz), e.getYRot(), yaw + lyaw, t, Math.max(1, ticks)));
        }
    }

    static void retrack(Entity e) {
        if (e == null || e.isRemoved() || e instanceof ServerPlayer || !(e.level() instanceof ServerLevel sl)) return;
        sl.getChunkSource().removeEntity(e);
        sl.getChunkSource().addEntity(e);
    }

    record Mover(Entity e, Vec3 a, Vec3 b, float ya, float yb, int t0, int dur) {
        boolean step(int t) {
            float k = Mth.clamp((t - t0) / (float) dur, 0, 1);
            final float r = 0.15f;
            float s = k < r ? k * k / (2 * r * (1 - r)) : k > 1 - r ? 1 - (1 - k) * (1 - k) / (2 * r * (1 - r)) : (k - r / 2) / (1 - r);
            Vec3 v = a.lerp(b, s);
            float y = ya + Mth.wrapDegrees(yb - ya) * s;
            e.moveTo(v.x, v.y, v.z, y, e.getXRot());
            e.setYHeadRot(y);
            if (e instanceof Mob m) m.setYBodyRot(y);
            return k >= 1;
        }
    }
}
