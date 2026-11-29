package com.krolasyon.nightdebt.game;

import com.krolasyon.nightdebt.NightDebt;
import com.krolasyon.nightdebt.entity.*;
import com.krolasyon.nightdebt.registry.ModEntities;
import com.krolasyon.nightdebt.registry.ModSounds;
import com.krolasyon.nightdebt.story.Story;
import com.krolasyon.nightdebt.world.Sets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * Each thing of the night frightens in its own way.
 *
 * The Sleepless moves only while unseen, puts out the lights it walks past, waits at the head of your bed, and grows
 * with every night you owe. An Echo walks exactly where you walked a little while ago, step for step, with your own
 * footsteps, catching up. One of the Awake knocks on your wall at night and begs you not to sleep, then is gone. And
 * before you have met him, Ilmen stands far off on a hill with his lantern up, watching, and is not there when you come.
 */
public final class Haunts {
    private Haunts() {}

    // ================================================================== where the player has been (for the Echo that follows)
    static final Map<UUID, ArrayDeque<Vec3>> TRAIL = new HashMap<>();
    static final int TRAIL_EVERY = 4, TRAIL_LEN = 900;

    public static Vec3 trailAt(UUID id, int ticksAgo) {
        ArrayDeque<Vec3> q = TRAIL.get(id);
        if (q == null || q.isEmpty()) return null;
        int back = Math.min(q.size() - 1, ticksAgo / TRAIL_EVERY);
        Iterator<Vec3> it = q.descendingIterator();
        Vec3 v = null;
        for (int i = 0; i <= back && it.hasNext(); i++) v = it.next();
        return v;
    }

    /** every tick, for each player */
    public static void tick(ServerPlayer p) {
        if (p.tickCount % TRAIL_EVERY == 0) {
            ArrayDeque<Vec3> q = TRAIL.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
            Vec3 last = q.peekLast();
            if (last == null || last.distanceToSqr(p.position()) > 0.01 || q.size() < 2) q.addLast(p.position());
            else q.addLast(last);
            while (q.size() > TRAIL_LEN) q.removeFirst();
        }
    }

    // ================================================================== once a second
    public static void second(ServerPlayer p, String stage, boolean night) {
        sleepless(p, stage, night);
        if (!Story.inHollow(p) || Story.inVault(p) || stage.startsWith("end")) return;
        int act = Story.act(p);
        ServerLevel l = p.serverLevel();
        // the sleepwalkers come out at night
        if (act >= 1 && night) sleepwalkers(p, l);
        // something watching you from far off
        if (act >= 1 && !Story.talking(p)) watcher(p, l, night);
        // your name, at your ear
        if (act >= 1 && night && l.random.nextInt(240) == 0) com.krolasyon.nightdebt.net.Net.toPlayer(p, com.krolasyon.nightdebt.net.Msg.of("whisper"));
        // an Echo on your trail: the nights you owe walk after you
        if (act >= 2 && night && Debt.debt(p) >= 2 && !Story.talking(p)) trailEcho(p, l);
        if (act >= 2 && night && p.tickCount % 600 < 20) guardEcho(p, l);
        // a knock on the wall
        if (act >= 1 && night && l.random.nextInt(260) == 0) knock(p, l);
        // a lantern on the hill, before you know whose it is
        if (act >= 1 && act <= 2 && night && l.random.nextInt(420) == 0) apparition(p, l);
        tidy(p, l);
    }

    // ================================================================== the Sleepless
    static void sleepless(ServerPlayer p, String stage, boolean night) {
        ServerLevel l = p.serverLevel();
        boolean vault = Story.inVault(p);
        boolean wanted = vault ? stage.equals("waves")
                : night && Story.inHollow(p) && Story.act(p) >= 4
                && (stage.equals("night") || stage.equals("return") || stage.equals("door") || stage.equals("key") || stage.equals("descend"));
        var have = l.getEntitiesOfClass(SleeplessEntity.class, p.getBoundingBox().inflate(150), e -> !e.scripted && !e.getTags().contains("nightdebt_watcher"));
        if (!wanted) {
            for (SleeplessEntity e : have) vanish(l, e);
            return;
        }
        if (!have.isEmpty() || p.isCreative()) return;
        SleeplessEntity e = ModEntities.SLEEPLESS.get().create(l);
        if (e == null) return;
        int debt = Debt.debt(p);
        e.mutation(debt);
        e.moveTo(p.getX(), p.getY(), p.getZ(), 0, 0);
        l.addFreshEntity(e);
        e.behind(p, vault ? 14 : 30);
        if (vault) {
            BlockPos c = Story.pos(p, "vault");
            Vec3 d = e.position().subtract(Vec3.atCenterOf(c)).multiply(1, 0, 1).normalize().scale(14);
            e.moveTo(c.getX() + 0.5 + d.x, c.getY() + 1, c.getZ() + 0.5 + d.z, e.getYRot(), 0);
        }
        if (Story.once(p, "sl_first")) Story.later(60, () -> Story.say(p, "sl.2"));
        else if (debt >= 3 && Story.once(p, "sl_mut" + debt)) Story.later(80, () -> Story.say(p, "think.mutated"));
    }

    static void vanish(ServerLevel l, SleeplessEntity e) {
        l.sendParticles(ParticleTypes.SQUID_INK, e.getX(), e.getY() + 1.4, e.getZ(), 30, 0.3, 0.8, 0.3, 0.02);
        e.discard();
    }

    /** you lie down, and it is standing at the head of the bed, bent over you */
    public static void bedhead(ServerPlayer p, BlockPos bed) {
        if (p.getPersistentData().getLong("nightdebt_bedhead") > p.level().getGameTime() - 300) return;
        p.getPersistentData().putLong("nightdebt_bedhead", p.level().getGameTime());
        ServerLevel l = p.serverLevel();
        BlockState st = l.getBlockState(bed);
        Direction f = st.hasProperty(BedBlock.FACING) ? st.getValue(BedBlock.FACING) : p.getDirection();
        BlockPos head = st.hasProperty(BedBlock.PART) && st.getValue(BedBlock.PART) == BedPart.FOOT ? bed.relative(f) : bed;
        // it stands past the headboard if there is room, or beside the pillow if not
        BlockPos stand = head.relative(f);
        if (l.getBlockState(stand).isSolid() || l.getBlockState(stand.above()).isSolid()) stand = head.relative(f.getClockWise());
        for (SleeplessEntity e : l.getEntitiesOfClass(SleeplessEntity.class, p.getBoundingBox().inflate(150), e -> !e.scripted)) e.discard();
        SleeplessEntity e = ModEntities.SLEEPLESS.get().create(l);
        if (e == null) return;
        e.mutation(Debt.debt(p));
        e.scripted = true;
        double yaw = Math.toDegrees(Math.atan2(p.getZ() - (stand.getZ() + 0.5), p.getX() - (stand.getX() + 0.5))) - 90;
        e.moveTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, (float) yaw, 0);
        e.setYHeadRot((float) yaw);
        e.setYBodyRot((float) yaw);
        e.setAnim("lean_over");
        l.addFreshEntity(e);
        l.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("sleepless_sting"), SoundSource.HOSTILE, 2f, 0.8f);
        // the eyes open wide in the dark: for a moment you see it all too well
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 120, 0, false, false));
        Story.scare(p, 8);
        Story.shake(p, 16);
        Story.say(p, "bh.1");
        Debt.addWake(p, 10);
        // it stays while you look at it; the moment you look away, it lets go of the pose and comes for you
        Story.later(140, () -> {
            if (e.isAlive()) { e.scripted = false; e.setAnim(""); }
            Story.say(p, "bh.2");
        });
    }

    // ================================================================== Echoes
    /** an Echo of you, walking your own path a few seconds behind, footstep for footstep */
    static void trailEcho(ServerPlayer p, ServerLevel l) {
        boolean have = !l.getEntitiesOfClass(EchoEntity.class, p.getBoundingBox().inflate(120), e -> p.getUUID().equals(e.trailOf)).isEmpty();
        if (have || l.random.nextInt(150) != 0) return;
        Vec3 start = trailAt(p.getUUID(), 30 * 20);
        if (start == null || start.distanceToSqr(p.position()) < 15 * 15) return;
        EchoEntity e = ModEntities.ECHO.get().create(l);
        if (e == null) return;
        e.trailOf = p.getUUID();
        e.lag = 30 * 20;
        e.setNoAi(true);
        e.moveTo(start.x, start.y, start.z, 0, 0);
        mutate(e, Debt.debt(p));
        l.addFreshEntity(e);
        NightDebt.LOG.info("[HAUNT] trail echo behind {}", p.getName().getString());
        Story.later(200, () -> { if (e.isAlive()) Story.say(p, "think.steps"); });
    }

    /** an Echo standing guard at the place you have built most */
    static void guardEcho(ServerPlayer p, ServerLevel l) {
        if (Debt.debt(p) < 3) return;
        BlockPos home = Sets.homeOf(p);
        if (home == null) return;
        double d = Math.sqrt(home.distSqr(p.blockPosition()));
        if (d < 24 || d > 90) return;
        if (!l.getEntitiesOfClass(EchoEntity.class, new AABB(home).inflate(20)).isEmpty() || l.random.nextInt(3) != 0) return;
        EchoEntity e = ModEntities.ECHO.get().create(l);
        if (e == null) return;
        int y = Sets.ground(l, home.getX() + 2, home.getZ() + 2);
        e.moveTo(home.getX() + 2.5, y, home.getZ() + 2.5, 0, 0);
        e.restrictTo(home, 10);
        mutate(e, Debt.debt(p));
        l.addFreshEntity(e);
    }

    /** the more nights you owe, the more of you there is in them */
    public static void mutate(EchoEntity e, int debt) {
        var hp = e.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(24 + debt * 3);
        var sp = e.getAttribute(Attributes.MOVEMENT_SPEED);
        if (sp != null) sp.setBaseValue(0.27 + Math.min(0.12, debt * 0.012));
        e.setHealth(e.getMaxHealth());
        e.mutation(debt);
    }

    // ================================================================== the knock
    static void knock(ServerPlayer p, ServerLevel l) {
        // only when you are under a roof: someone outside your wall
        if (l.canSeeSky(p.blockPosition().above())) return;
        if (!l.getEntitiesOfClass(AwakeVillagerEntity.class, p.getBoundingBox().inflate(30), e -> e.getTags().contains("nightdebt_knock")).isEmpty()) return;
        BlockPos at = null;
        for (int k = 0; k < 24 && at == null; k++) {
            double a = l.random.nextDouble() * Math.PI * 2, d = 5 + l.random.nextDouble() * 4;
            int x = Mth.floor(p.getX() + Math.cos(a) * d), z = Mth.floor(p.getZ() + Math.sin(a) * d);
            int y = Sets.height(l, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(y - p.getY()) < 4 && l.canSeeSky(new BlockPos(x, y, z))) at = new BlockPos(x, y, z);
        }
        if (at == null) return;
        AwakeVillagerEntity a = ModEntities.AWAKE.get().create(l);
        if (a == null) return;
        double yaw = Math.toDegrees(Math.atan2(p.getZ() - at.getZ(), p.getX() - at.getX())) - 90;
        a.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, (float) yaw, 0);
        a.setYHeadRot((float) yaw);
        a.setNoAi(true);
        a.addTag("nightdebt_knock");
        a.setAnim("whisper");
        l.addFreshEntity(a);
        final BlockPos wall = at;
        for (int i = 0; i < 3; i++) {
            int delay = i * 12;
            Story.later(delay, () -> l.playSound(null, (wall.getX() + p.getX()) / 2, p.getY() + 1, (wall.getZ() + p.getZ()) / 2, ModSounds.get("knock"), SoundSource.HOSTILE, 1.2f, 0.9f + l.random.nextFloat() * 0.15f));
        }
        if (Story.once(p, "knock_first")) Story.later(60, () -> Story.say(p, "think.knock"));
        Story.later(140, () -> { if (a.isAlive()) Story.say(p, l.random.nextBoolean() ? "aw.knock1" : "aw.knock2"); });
        Story.later(160, () -> {
            for (int i = 0; i < 3; i++) {
                int delay = i * 10;
                Story.later(delay, () -> l.playSound(null, (wall.getX() + p.getX()) / 2, p.getY() + 1, (wall.getZ() + p.getZ()) / 2, ModSounds.get("knock"), SoundSource.HOSTILE, 1.4f, 1.0f));
            }
        });
        a.getPersistentData().putLong("nightdebt_until", l.getGameTime() + 20 * 30);
        NightDebt.LOG.info("[HAUNT] knock at {}", at);
    }

    // ================================================================== sleepwalkers
    static void sleepwalkers(ServerPlayer p, ServerLevel l) {
        int want = Math.min(7, 2 + Debt.debt(p));
        int have = l.getEntitiesOfClass(SleepwalkerEntity.class, p.getBoundingBox().inflate(48)).size();
        if (have >= want || l.random.nextInt(4) != 0) return;
        double a = l.random.nextDouble() * Math.PI * 2, d = 22 + l.random.nextDouble() * 16;
        int x = Mth.floor(p.getX() + Math.cos(a) * d), z = Mth.floor(p.getZ() + Math.sin(a) * d);
        int y = Sets.height(l, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos at = new BlockPos(x, y, z);
        if (!l.getFluidState(at.below()).isEmpty() || Math.abs(y - p.getY()) > 12 || l.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, at) > 6) return;
        SleepwalkerEntity e = ModEntities.SLEEPWALKER.get().create(l);
        if (e == null) return;
        e.moveTo(x + 0.5, y, z + 0.5, l.random.nextFloat() * 360, 0);
        l.addFreshEntity(e);
        Story.card(p, "sleepwalker");
    }

    // ================================================================== watched
    /** the Sleepless, far off at the edge of things, standing still and looking at you; it is gone when you go to it */
    static void watcher(ServerPlayer p, ServerLevel l, boolean night) {
        var have = l.getEntitiesOfClass(SleeplessEntity.class, p.getBoundingBox().inflate(90), e -> e.getTags().contains("nightdebt_watcher"));
        long now = l.getGameTime();
        for (SleeplessEntity e : have) {
            boolean seen = SleeplessEntity.seenBy(p, e);
            long seenFor = e.getPersistentData().getLong("nightdebt_seen");
            if (seen) {
                e.getPersistentData().putLong("nightdebt_seen", seenFor + 1);
                if (seenFor == 0) l.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get("heartbeat"), SoundSource.HOSTILE, 1f, 1f);
            }
            // looked at long enough, come too close, or kept waiting: it is simply not there any more
            if (e.distanceToSqr(p) < 22 * 22 || seenFor > 3 || now > e.getPersistentData().getLong("nightdebt_until")) {
                if (!seen) e.discard();
                else e.getPersistentData().putLong("nightdebt_until", 0);
            }
        }
        if (!have.isEmpty()) return;
        int chance = night ? 90 : 260;
        if (Story.act(p) >= 4 && night) return;
        if (l.random.nextInt(chance) != 0) return;
        Vec3 look = p.getViewVector(1f).multiply(1, 0, 1).normalize();
        double a = Math.atan2(look.z, look.x) + (l.random.nextBoolean() ? 1 : -1) * (0.5 + l.random.nextDouble() * 0.4), d = 38 + l.random.nextDouble() * 18;
        int x = Mth.floor(p.getX() + Math.cos(a) * d), z = Mth.floor(p.getZ() + Math.sin(a) * d);
        int y = Sets.height(l, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (!l.getFluidState(new BlockPos(x, y - 1, z)).isEmpty()) return;
        SleeplessEntity e = ModEntities.SLEEPLESS.get().create(l);
        if (e == null) return;
        e.scripted = true;
        e.addTag("nightdebt_watcher");
        e.mutation(Debt.debt(p));
        double yaw = Math.toDegrees(Math.atan2(p.getZ() - z, p.getX() - x)) - 90;
        e.moveTo(x + 0.5, y, z + 0.5, (float) yaw, 0);
        e.setYHeadRot((float) yaw);
        e.setYBodyRot((float) yaw);
        e.setAnim("idle");
        e.getPersistentData().putLong("nightdebt_until", now + 20 * 30);
        l.addFreshEntity(e);
        Story.card(p, "watched");
    }

    // ================================================================== the lantern on the hill
    static void apparition(ServerPlayer p, ServerLevel l) {
        if (!l.getEntitiesOfClass(IlmenEntity.class, p.getBoundingBox().inflate(120), e -> e.getTags().contains("nightdebt_apparition")).isEmpty()) return;
        Vec3 look = p.getViewVector(1f).multiply(1, 0, 1).normalize();
        double a = Math.atan2(look.z, look.x) + (l.random.nextDouble() - 0.5) * 1.6, d = 45 + l.random.nextDouble() * 15;
        int x = Mth.floor(p.getX() + Math.cos(a) * d), z = Mth.floor(p.getZ() + Math.sin(a) * d);
        int y = Sets.height(l, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (!l.getFluidState(new BlockPos(x, y - 1, z)).isEmpty()) return;
        IlmenEntity e = ModEntities.ILMEN.get().create(l);
        if (e == null) return;
        e.addTag("nightdebt_apparition");
        e.moveTo(x + 0.5, y, z + 0.5, 0, 0);
        e.facing = p;
        e.setAnim("raise_lantern");
        e.getPersistentData().putLong("nightdebt_until", l.getGameTime() + 20 * 45);
        l.addFreshEntity(e);
        if (Story.once(p, "apparition_first")) Story.later(80, () -> Story.say(p, "think.lantern_far"));
    }

    /** the knockers and the far lanterns go when you come close, or in time */
    static void tidy(ServerPlayer p, ServerLevel l) {
        long now = l.getGameTime();
        for (IlmenEntity e : l.getEntitiesOfClass(IlmenEntity.class, p.getBoundingBox().inflate(150), e -> e.getTags().contains("nightdebt_apparition")))
            if (e.distanceToSqr(p) < 28 * 28 || now > e.getPersistentData().getLong("nightdebt_until") || !Story.isNightFor(p)) {
                l.sendParticles(ParticleTypes.LARGE_SMOKE, e.getX(), e.getY() + 1.4, e.getZ(), 30, 0.3, 0.8, 0.3, 0.01);
                e.discard();
            }
        for (AwakeVillagerEntity e : l.getEntitiesOfClass(AwakeVillagerEntity.class, p.getBoundingBox().inflate(60), e -> e.getTags().contains("nightdebt_knock")))
            if (e.distanceToSqr(p) < 3 * 3 || now > e.getPersistentData().getLong("nightdebt_until")) {
                e.playAction("flinch");
                l.sendParticles(ParticleTypes.LARGE_SMOKE, e.getX(), e.getY() + 1, e.getZ(), 20, 0.3, 0.6, 0.3, 0.01);
                e.discard();
            }
    }
}
