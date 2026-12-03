package com.krolasyon.shadowpet.entity;

import com.krolasyon.shadowpet.ShadowConfig;
import com.krolasyon.shadowpet.game.Abilities;
import com.krolasyon.shadowpet.game.ShadowData;
import com.krolasyon.shadowpet.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The shadow's mind (server only). Each tick it notices its owner (standing still, sneaking, looking at it, getting
 * hurt), now and then the world around it (light, storms, hostiles, strange mobs, dropped items), and it is either
 * busy with one {@link Task} or following. Idle behaviour is picked by weighted chance with a cooldown, coloured by
 * personality, stage, light and orders, so it never spams the same thing.
 */
public final class ShadowBrain {
    /** something the shadow is busy doing; while it runs the shadow does not follow on its own */
    public interface Task {
        /** @return false when finished */
        boolean tick(ServerPlayer o);

        /** urgent tasks are not cut short by idle choices, reactions or the owner walking a little away */
        default boolean urgent() { return false; }

        default void stop() {}
    }

    private final ShadowEntity s;
    private final RandomSource rnd;
    private Task task;
    private int t, idleCooldown = 160;

    // what it knows
    private boolean dark, bright, noon;
    private double sunX, sunY;
    private int stillTicks, lookedAt, sneakTicks;
    private boolean wasSneaking;
    private Vec3 lastOwnerPos = Vec3.ZERO;
    private float lastHealth = -1f;
    private BlockPos lastGround;
    private final Map<Integer, Long> warned = new HashMap<>();
    private final Map<Integer, Double> lastDist = new HashMap<>();
    private final Map<Integer, Long> strange = new HashMap<>();
    private final Map<Integer, Long> noticed = new HashMap<>();
    private int lastBolt = -1;

    // timers
    private int hurtCd, gestureCd, waveCd = 200, stormCd = 200, pokeCd, strangerCd, alertTicks, whisperCd = 1200, appearPending;

    // moving
    private double wander;
    private int wanderTimer;
    private Vec3 pathTarget;
    private int repath, stuck;
    private Vec3 stuckFrom = Vec3.ZERO;

    // looking
    private Entity lookEntity;
    private Vec3 lookPoint;
    private int lookTicks, lookCd;

    ShadowBrain(ShadowEntity s) {
        this.s = s;
        this.rnd = s.getRandom();
    }

    // ================================================================== the tick

    void tick(ServerPlayer o) {
        t++;
        ShadowData d = ShadowData.of(o);
        if (hurtCd > 0) hurtCd--;
        if (gestureCd > 0) gestureCd--;
        if (waveCd > 0) waveCd--;
        if (stormCd > 0) stormCd--;
        if (pokeCd > 0) pokeCd--;
        if (strangerCd > 0) strangerCd--;
        if (whisperCd > 0) whisperCd--;
        if (alertTicks > 0 && --alertTicks == 0) s.setFlag(ShadowEntity.F_ALERT, false);
        if (appearPending > 0 && --appearPending == 0) {
            s.level().broadcastEntityEvent(s, ShadowEntity.EV_APPEAR);
            sound(ModSounds.APPEAR.get(), 0.4f, 0.9f + rnd.nextFloat() * 0.2f);
        }

        if (s.hidden() && !(task instanceof VanishTask)) {
            // merged with its owner's own shadow: it travels with them, unseen
            if (t % 10 == 0 && s.level() == o.level()) s.moveTo(o.getX(), o.getY(), o.getZ(), o.getYRot(), 0f);
            if (t % 20 == 0) senseLight(o);
            Abilities.tickPassive(s, o, d, t, lastGround);
            senseOwnerHealth(o, d);
            return;
        }

        if (s.level() != o.level()) {
            // told to stay in another dimension: it waits there, quietly
            if (task != null) endTask();
            follow(o, d);
            return;
        }

        if (!o.isAlive()) {
            if (!(task instanceof MournTask)) start(new MournTask(o.position()));
            runTask(o);
            return;
        }

        senseOwner(o, d);
        if (t % 20 == 0) senseLight(o);
        if (t % 10 == 5) senseThreats(o, d);
        if (t % 10 == 0) senseStrange(o);
        if (t % 10 == 3 && s.level().isThundering()) senseStorm(o);
        if (t % 200 == 7) forget();
        Abilities.tickPassive(s, o, d, t, lastGround);

        runTask(o);
        if (task == null) {
            follow(o, d);
            if (--idleCooldown <= 0) chooseIdle(o, d);
        }
        keepUp(o, d);
    }

    private void runTask(ServerPlayer o) {
        if (task == null) return;
        boolean far = s.level() != o.level() || s.distanceToSqr(o) > sq(fd() + 7);
        if (far && !task.urgent() && s.mode() != Mode.STAY) { endTask(); return; }
        if (!task.tick(o)) endTask();
    }

    public void start(Task next) {
        endTask();
        task = next;
        lookTicks = 0;
    }

    public void endTask() {
        Task old = task;
        task = null;
        if (old != null) old.stop();
    }

    /** a reaction may replace an idle task, never an urgent one */
    private boolean free() { return task == null || !task.urgent(); }

    public boolean busyUrgent() { return task != null && task.urgent(); }

    /** an order from its owner waits only for things that must not be cut short (evolving, scouting, cowering) */
    public boolean blocksOrders() { return busyUrgent() && !(task instanceof MeltHopTask); }

    public boolean isDark() { return dark; }

    void onAnimEnd(Anim done) {
        if (done == Anim.POINT || done == Anim.GRIP) s.setPointPos(BlockPos.ZERO);
    }

    // ================================================================== senses

    private void senseOwner(ServerPlayer o, ShadowData d) {
        Vec3 op = o.position();
        if (op.distanceToSqr(lastOwnerPos) < 0.0009 && !o.isSleeping()) stillTicks++;
        else stillTicks = 0;
        lastOwnerPos = op;
        if (t % 10 == 0 && o.onGround() && !o.isInWater() && !o.isInLava() && !o.isPassenger()) lastGround = o.blockPosition();

        senseOwnerHealth(o, d);

        // sneaking: it crouches with you, and when you stand up it answers with a gesture of its own
        boolean sn = o.isShiftKeyDown();
        if (sn) sneakTicks++;
        if (sn && !wasSneaking && gestureCd <= 0 && free() && s.distanceToSqr(o) < 144 && s.mode() != Mode.PROTECT)
            start(new MimicTask());
        if (!sn) sneakTicks = 0;
        wasSneaking = sn;

        // looked at: it notices, and answers
        Vec3 to = s.getEyePosition().subtract(o.getEyePosition());
        double len = to.length();
        if (len < 14 && len > 0.5 && o.getViewVector(1f).dot(to.scale(1 / len)) > 0.975) lookedAt++;
        else lookedAt = 0;
        if (lookedAt == 25 && waveCd <= 0 && task == null) {
            waveCd = 500 + rnd.nextInt(400);
            switch (s.personality()) {
                case PLAYFUL -> { start(new AnimTask(Anim.WAVE, 40, o::getEyePosition)); sound(ModSounds.GIGGLE.get(), 0.35f, 1.1f); }
                case CURIOUS -> start(new AnimTask(Anim.TILT, 40, o::getEyePosition));
                case PROTECTIVE -> start(new AnimTask(rnd.nextBoolean() ? Anim.WAVE : Anim.SALUTE, 40, o::getEyePosition));
                case MYSTERIOUS -> start(rnd.nextInt(3) == 0 ? new AnimTask(Anim.HEAD_TURN, 70, null) : new AnimTask(Anim.WAVE, 40, o::getEyePosition));
            }
        }
        // the owner sleeps: it sits by the bed
        if (o.isSleeping() && task == null && s.mode() != Mode.STAY) start(new SitTask(true));
    }

    private void senseOwnerHealth(ServerPlayer o, ShadowData d) {
        float h = o.getHealth();
        if (lastHealth >= 0 && h < lastHealth - 0.01f && o.isAlive()) onOwnerHurt(o, d);
        lastHealth = h;
    }

    private void onOwnerHurt(ServerPlayer o, ShadowData d) {
        LivingEntity attacker = o.getLastHurtByMob();
        if (attacker != null && (o.tickCount - o.getLastHurtByMobTimestamp() > 40 || !attacker.isAlive())) attacker = null;
        if (Abilities.tryRescue(s, o, d, attacker, lastGround)) return;
        if (hurtCd > 0 || s.hidden() || !free()) return;
        hurtCd = 50;
        s.level().broadcastEntityEvent(s, ShadowEntity.EV_FLINCH);
        sound(ModSounds.FLINCH.get(), 0.4f, 0.8f + rnd.nextFloat() * 0.3f);
        final LivingEntity a = attacker;
        switch (s.personality()) {
            case PROTECTIVE -> { if (a instanceof Mob m) start(new GuardTask(m, 60)); else start(new AnimTask(Anim.FLINCH, 14, null)); }
            case PLAYFUL -> start(new AnimTask(Anim.SCARED, 40, a == null ? null : a::getEyePosition));
            case MYSTERIOUS -> { if (a != null) start(new StareTask(a, 45, Anim.STARE)); else start(new AnimTask(Anim.FLINCH, 14, null)); }
            case CURIOUS -> start(new AnimTask(Anim.FLINCH, 14, a == null ? o::getEyePosition : a::getEyePosition));
        }
    }

    private void senseLight(ServerPlayer o) {
        Level l = s.level();
        int light = l.getMaxLocalRawBrightness(s.blockPosition());
        long dt = Math.floorMod(l.getDayTime(), 24000L);
        double a = dt / 24000.0 * Math.PI * 2;
        sunX = Math.cos(a);
        sunY = Math.sin(a);
        boolean sky = l.canSeeSky(o.blockPosition().above());
        dark = light <= 4;
        bright = !dark && light >= 12 && sunY > 0.05 && sky && !l.isRaining() && l.dimensionType().hasSkyLight();
        noon = bright && sunY > 0.93;
        s.setFlag(ShadowEntity.F_DARK, dark);
        s.setFlag(ShadowEntity.F_BRIGHT, bright);
        s.setFlag(ShadowEntity.F_STORM, l.isThundering() && sky);
    }

    private void senseThreats(ServerPlayer o, ShadowData d) {
        int r = ShadowConfig.WARNING_RANGE.get();
        long now = s.level().getGameTime();
        List<Mob> list = s.level().getEntitiesOfClass(Mob.class, o.getBoundingBox().inflate(r), m -> m instanceof Enemy && m.isAlive());
        Mob best = null;
        double bestScore = Double.MAX_VALUE;
        boolean urgent = false;
        for (Mob m : list) {
            double dist = m.distanceTo(o);
            Double prev = lastDist.put(m.getId(), dist);
            boolean fuse = m instanceof Creeper c && c.getSwellDir() > 0 && dist < 7;
            boolean targeting = m.getTarget() == o;
            boolean approaching = prev != null && dist < prev - 0.2;
            Long last = warned.get(m.getId());
            if (last != null && now - last < (fuse ? 60 : 600)) continue;
            if (!(fuse || targeting || approaching && dist < r * 0.7)) continue;
            if (!fuse && !targeting && dist > 6 && !m.hasLineOfSight(o)) continue;
            double score = dist - (fuse ? 100 : 0) - (targeting ? 3 : 0);
            if (score < bestScore) { best = m; bestScore = score; urgent = fuse; }
        }
        if (best != null) {
            warned.put(best.getId(), now);
            warn(o, d, best, urgent);
        }
    }

    /** game time of the last warning (read by the dev autotest) */
    public long lastWarn = -1;

    private void warn(ServerPlayer o, ShadowData d, Mob m, boolean urgent) {
        lastWarn = s.level().getGameTime();
        s.setFlag(ShadowEntity.F_ALERT, true);
        alertTicks = 50;
        s.level().broadcastEntityEvent(s, ShadowEntity.EV_ALERT);
        double dx = m.getX() - o.getX(), dz = m.getZ() - o.getZ();
        float yawTo = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float rel = Mth.wrapDegrees(yawTo - o.getYRot());
        boolean behind = Math.abs(rel) > 70;
        o.playNotifySound(ModSounds.WARN.get(), SoundSource.HOSTILE, urgent ? 1.0f : behind ? 0.7f : 0.4f, urgent ? 1.3f : 1.0f);
        if (d.stage() >= 2 && ShadowConfig.WARNING_MESSAGES.get() && (behind || urgent)) {
            String[] arrows = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
            String arrow = arrows[Math.floorMod(Math.round(rel / 45f), 8)];
            int dist = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
            o.displayClientMessage(Component.translatable(urgent ? "shadowpet.warn.urgent" : "shadowpet.warn", arrow, m.getDisplayName(), dist)
                    .withStyle(urgent ? ChatFormatting.RED : ChatFormatting.GRAY), true);
        }
        Abilities.addXp(s, o, d, 1);
        if (!free()) return;
        if (urgent) { start(new HideTask(m)); return; }
        switch (s.personality()) {
            case PROTECTIVE -> start(new GuardTask(m, 70));
            case CURIOUS -> start(new PointTask(m.blockPosition(), 50, m, 0));
            case PLAYFUL -> start(new HideTask(m));
            case MYSTERIOUS -> start(rnd.nextBoolean() ? new StareTask(m, 60, Anim.STARE) : new HideTask(m));
        }
    }

    /** some creatures make a shadow act strangely */
    private void senseStrange(ServerPlayer o) {
        if (!free()) return;
        long now = s.level().getGameTime();
        List<Mob> list = s.level().getEntitiesOfClass(Mob.class, s.getBoundingBox().inflate(16, 24, 16),
                m -> m.isAlive() && (m instanceof EnderMan || m instanceof Warden || m instanceof Creeper || m instanceof Phantom
                        || m instanceof Witch || m instanceof Evoker || m instanceof Vex || m instanceof Allay));
        for (Mob m : list) {
            if (m instanceof Warden && m.distanceToSqr(s) < 24 * 24) {
                if (!(task instanceof CowerTask)) start(new CowerTask());
                return;
            }
            Long last = strange.get(m.getId());
            if (last != null && now - last < 1200) continue;
            double dsq = m.distanceToSqr(s);
            if (dsq > 14 * 14 && !(m instanceof Phantom)) continue;
            if (task != null) return;
            strange.put(m.getId(), now);
            if (m instanceof EnderMan) { start(new StareTask(m, 90, Anim.STARE, Anim.SHIVER)); return; }
            if (m instanceof Phantom) { start(new PointTask(m.blockPosition(), 50, m, 0)); return; }
            if (m instanceof Allay) { start(new AnimTask(Anim.WAVE, 40, m::getEyePosition)); return; }
            if (m instanceof Creeper && dsq < 8 * 8) {
                start(s.personality() == Personality.CURIOUS ? new StareTask(m, 50, Anim.TILT) : new AnimTask(Anim.SCARED, 40, m::getEyePosition));
                return;
            }
            if (m instanceof Witch || m instanceof Evoker || m instanceof Vex) { start(new StareTask(m, 50, Anim.SHIVER)); return; }
        }
    }

    private void senseStorm(ServerPlayer o) {
        List<LightningBolt> bolts = s.level().getEntitiesOfClass(LightningBolt.class, s.getBoundingBox().inflate(48));
        for (LightningBolt b : bolts) {
            if (b.getId() == lastBolt) continue;
            lastBolt = b.getId();
            if (free()) start(new AnimTask(Anim.SCARED, 40, () -> b.position().add(0, 4, 0)));
            sound(ModSounds.FLINCH.get(), 0.5f, 0.7f);
            return;
        }
        if (stormCd <= 0 && task == null && s.flag(ShadowEntity.F_STORM)) {
            stormCd = 500 + rnd.nextInt(500);
            start(new AnimTask(Anim.STORM, 60, () -> s.getEyePosition().add(s.getLookAngle().x, 6, s.getLookAngle().z)));
        }
    }

    private void forget() {
        long now = s.level().getGameTime();
        warned.values().removeIf(v -> now - v > 1200);
        strange.values().removeIf(v -> now - v > 2400);
        noticed.values().removeIf(v -> now - v > 2400);
        lastDist.clear();
    }

    // ================================================================== following

    private double fd() { return ShadowConfig.FOLLOW_DISTANCE.get(); }

    private static double sq(double d) { return d * d; }

    /** where it wants to be: never exactly on your heels, and never copying you step for step */
    private Vec3 anchor(ServerPlayer o, Mode m) {
        if (--wanderTimer <= 0) {
            wander = (rnd.nextDouble() - 0.5) * 140;
            wanderTimer = 100 + rnd.nextInt(160);
        }
        double fd = fd();
        if (m == Mode.PROTECT) return around(o, o.getYRot() + 180 + wander * 0.4, 1.7);
        if (bright && sunY > 0.08) {
            // like a real shadow: on the side away from the sun, long in the morning and evening, short at noon
            double len = Math.min(4.0, Math.abs(sunX / sunY) * 1.1 + 1.1);
            return o.position().add(-Math.signum(sunX) * len, 0, wander / 140.0);
        }
        if (dark && s.personality() != Personality.PROTECTIVE) return around(o, o.getYRot() + wander * 0.35, fd + 1.0);
        return around(o, o.getYRot() + 180 + wander, fd);
    }

    private static Vec3 around(Entity e, double yawDeg, double dist) {
        double r = Math.toRadians(yawDeg);
        return e.position().add(-Math.sin(r) * dist, 0, Math.cos(r) * dist);
    }

    private void follow(ServerPlayer o, ShadowData d) {
        Mode m = s.mode();
        if (m == Mode.STAY) {
            BlockPos sp = d.stayPos();
            if (sp != null && s.distanceToSqr(Vec3.atBottomCenterOf(sp)) > 2.5) walk(Vec3.atBottomCenterOf(sp), 1.0);
            else s.getNavigation().stop();
            idleLook(o);
            return;
        }
        Vec3 anchor = anchor(o, m);
        double dOwner = s.distanceTo(o);
        double dAnchor = s.position().distanceTo(anchor);
        double fd = fd();
        boolean need = dAnchor > (m == Mode.PROTECT ? 1.3 : 1.9) && (dOwner > fd * 0.65 || dAnchor > 3.5);
        if (need) {
            double speed = dOwner > fd + 7 ? 1.5 : dOwner > fd + 2 ? 1.2 : 0.85;
            if (dark) speed *= 1.1;
            walk(anchor, speed);
        } else if (!s.getNavigation().isDone() && dAnchor < 1.2) s.getNavigation().stop();
        if (s.getNavigation().isDone()) idleLook(o);
    }

    private void walk(Vec3 target, double speed) {
        if (pathTarget == null || pathTarget.distanceToSqr(target) > 2.25 || --repath <= 0 || s.getNavigation().isDone()) {
            if (!s.getNavigation().moveTo(target.x, target.y, target.z, speed)) {
                ServerPlayer o = s.owner();
                if (o != null) s.getNavigation().moveTo(o, speed);
            }
            pathTarget = target;
            repath = 20;
        }
    }

    /** dissolve and reform beside the owner when it falls too far behind or gets stuck */
    private void keepUp(ServerPlayer o, ShadowData d) {
        if (s.mode() == Mode.STAY || busyUrgent() && task instanceof ScoutTask) return;
        if (s.level() != o.level()) return;
        double dsq = s.distanceToSqr(o);
        double tp = ShadowConfig.TELEPORT_DISTANCE.get();
        if (dsq > tp * tp || o.isPassenger() && dsq > 64 || o.isFallFlying() && dsq > 100) { reformNearOwner(); return; }
        if (t % 40 == 0) {
            boolean shouldMove = dsq > sq(fd() + 4) && task == null;
            if (shouldMove && s.position().distanceToSqr(stuckFrom) < 0.25) {
                if (++stuck >= 2) reformNearOwner();
            } else stuck = 0;
            stuckFrom = s.position();
        }
    }

    public void reformNearOwner() {
        ServerPlayer o = s.owner();
        if (o == null || o.level() != s.level()) return;
        teleportNear(o, true);
    }

    void teleportNear(ServerPlayer o, boolean effects) {
        BlockPos p = findNear(o.level(), o.position(), 1.5, 3.2, rnd, 20);
        Vec3 to = p != null ? Vec3.atBottomCenterOf(p) : o.position();
        boolean show = effects && !s.hidden();
        if (show) { s.level().broadcastEntityEvent(s, ShadowEntity.EV_VANISH); sound(ModSounds.VANISH.get(), 0.3f, 1.2f); }
        endTask();
        s.getNavigation().stop();
        s.moveTo(to.x, to.y, to.z, o.getYRot() + 180f, 0f);
        s.setDeltaMovement(Vec3.ZERO);
        pathTarget = null;
        stuck = 0;
        if (show) { s.playAnim(Anim.RISE); appearPending = 2; }
    }

    // ================================================================== idle life

    private void idleLook(ServerPlayer o) {
        if (lookTicks > 0) {
            lookTicks--;
            if (lookEntity != null && lookEntity.isAlive()) s.getLookControl().setLookAt(lookEntity, 20f, 20f);
            else if (lookPoint != null) s.getLookControl().setLookAt(lookPoint.x, lookPoint.y, lookPoint.z, 10f, 20f);
            return;
        }
        if (--lookCd > 0) return;
        lookCd = 30 + rnd.nextInt(70);
        lookTicks = 25 + rnd.nextInt(50);
        lookEntity = null;
        lookPoint = null;
        double r = rnd.nextDouble();
        double pOwner = stillTicks > 60 ? 0.65 : 0.3;
        if (r < pOwner) lookEntity = o;
        else if (r < pOwner + 0.25) lookEntity = nearestMob(8);
        if (lookEntity == null) {
            double a = rnd.nextDouble() * Math.PI * 2;
            lookPoint = s.getEyePosition().add(Math.cos(a) * 5, (rnd.nextDouble() - 0.6) * 2, Math.sin(a) * 5);
        }
    }

    private Mob nearestMob(double r) {
        Mob best = null;
        double bd = r * r;
        for (Mob m : s.level().getEntitiesOfClass(Mob.class, s.getBoundingBox().inflate(r), m -> m != s && m.isAlive() && !(m instanceof ShadowEntity))) {
            double dd = m.distanceToSqr(s);
            if (dd < bd) { bd = dd; best = m; }
        }
        return best;
    }

    private ItemEntity nearestItem(double r) {
        ItemEntity best = null;
        double bd = r * r;
        for (ItemEntity it : s.level().getEntitiesOfClass(ItemEntity.class, s.getBoundingBox().inflate(r), ItemEntity::isAlive)) {
            double dd = it.distanceToSqr(s);
            if (dd < bd) { bd = dd; best = it; }
        }
        return best;
    }

    private static final class Weighted {
        final List<Double> w = new ArrayList<>();
        final List<Runnable> r = new ArrayList<>();
        double total;

        void add(double weight, Runnable run) { if (weight > 0) { w.add(weight); r.add(run); total += weight; } }

        void pick(RandomSource rnd) {
            double x = rnd.nextDouble() * total;
            for (int i = 0; i < w.size(); i++) { x -= w.get(i); if (x <= 0) { r.get(i).run(); return; } }
        }
    }

    private void chooseIdle(ServerPlayer o, ShadowData d) {
        idleCooldown = (int) ((140 + rnd.nextInt(220)) / ShadowConfig.LIVELINESS.get());
        Mode m = s.mode();
        Personality p = s.personality();
        int st = s.stage();
        boolean stay = m == Mode.STAY, protect = m == Mode.PROTECT;
        if (!stay && s.distanceTo(o) > fd() + 3) return;
        boolean myst = p == Personality.MYSTERIOUS, play = p == Personality.PLAYFUL, cur = p == Personality.CURIOUS, prot = p == Personality.PROTECTIVE;
        double mystery = (myst ? 3 : 0.5) * (dark ? 2 : 1);
        Weighted w = new Weighted();
        w.add(3, () -> start(new AnimTask(Anim.LOOK_AROUND, 60, null)));
        w.add(protect ? 0.4 : bright ? 3 : 2, () -> start(new AnimTask(Anim.STRETCH, 50, null)));
        if (!protect) w.add(1.2, () -> start(new AnimTask(Anim.CROUCH, 40 + rnd.nextInt(40), () -> s.position().add(s.getLookAngle().scale(1.5)))));
        ItemEntity item = nearestItem(8);
        if (item != null && !stay && !protect) w.add(cur ? 7 : 2.5, () -> start(new InvestigateTask(item)));
        Mob mob = nearestMob(10);
        if (mob != null) w.add(cur ? 4 : 1.5, () -> start(new StareTask(mob, 50 + rnd.nextInt(40), cur ? Anim.TILT : Anim.NONE)));
        if (stillTicks > 100 && !protect) w.add((play ? 2 : 5) * (bright ? 1.5 : 1), () -> start(new SitTask(false)));
        if (noon && stillTicks > 40 && m == Mode.FOLLOW) w.add(6, () -> start(new FlatTask()));
        w.add(mystery, () -> start(new MirrorTask(100 + rnd.nextInt(80))));
        w.add(mystery * 0.8, () -> start(new AnimTask(Anim.HEAD_TURN, 70, null)));
        w.add(mystery * 0.6, () -> start(new StareTask(null, 80, Anim.STARE)));
        if (!stay && !protect) w.add(myst ? 2 : play ? 1 : 0.3, () -> start(new MeltHopTask()));
        if (!stay && !protect) w.add(play ? 4 : 0.6, () -> start(new CircleTask()));
        w.add(play ? 3 : 0.5, () -> start(new AnimTask(Anim.HOP, 30, null)));
        if (!stay) w.add(prot ? 4 : protect ? 3 : 0.4, () -> start(new PatrolTask()));
        w.add(play ? 2 : 0.6, () -> start(new AnimTask(Anim.WAVE, 40, o::getEyePosition)));
        if (cur) w.add(1.5, () -> start(new AnimTask(Anim.TILT, 40, o::getEyePosition)));
        if (st >= 2 && dark) w.add(1.5, () -> start(new AnimTask(Anim.SCAN, 40, null)));
        if (st >= 3) {
            w.add(2, () -> start(new AnimTask(Anim.LEVITATE, 120, null)));
            w.add(myst ? 2 : 0.8, () -> start(new AnimTask(Anim.SPLIT, 60, null)));
        }
        w.pick(rnd);
        if (ShadowConfig.AMBIENT_SOUNDS.get() && whisperCd <= 0 && rnd.nextFloat() < (dark ? 0.3f : 0.12f)) {
            sound(ModSounds.WHISPER.get(), 0.3f, 0.85f + rnd.nextFloat() * 0.3f);
            whisperCd = 900 + rnd.nextInt(1200);
        }
    }

    // ================================================================== things the owner does to it

    public void onPoked(Player p) {
        if (pokeCd > 0 || s.hidden()) return;
        pokeCd = 20;
        Vec3 side = s.position().subtract(p.position()).normalize().cross(new Vec3(0, 1, 0)).scale(rnd.nextBoolean() ? 1.3 : -1.3);
        BlockPos to = ground(s.level(), s.getX() + side.x, s.getBlockY(), s.getZ() + side.z, 1, 2);
        s.level().broadcastEntityEvent(s, ShadowEntity.EV_DODGE);
        if (free()) endTask();
        if (to != null) s.moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, s.getYRot(), s.getXRot());
        s.playAnim(Anim.DODGE);
        lookEntity = p;
        lookTicks = 30;
        boolean owner = p == s.owner();
        if (owner && s.personality() == Personality.PLAYFUL) sound(ModSounds.GIGGLE.get(), 0.4f, 1.2f);
        else sound(ModSounds.FLINCH.get(), 0.3f, 1.3f);
    }

    public void onStranger(Player p) {
        if (strangerCd > 0 || s.hidden() || !free()) return;
        strangerCd = 40;
        switch (s.personality()) {
            case CURIOUS -> start(new AnimTask(Anim.TILT, 40, p::getEyePosition));
            case PLAYFUL -> start(new AnimTask(Anim.WAVE, 40, p::getEyePosition));
            case MYSTERIOUS -> start(new StareTask(p, 40, Anim.STARE));
            case PROTECTIVE -> start(new StareTask(p, 40, Anim.NONE));
        }
    }

    /** an order from the menu, the key or a command */
    public void onOrder(Mode m) {
        if (s.hidden() || busyUrgent()) return;
        ServerPlayer o = s.owner();
        Supplier<Vec3> look = o == null ? null : o::getEyePosition;
        switch (m) {
            case FOLLOW -> start(new AnimTask(Anim.WAVE, 40, look));
            case STAY -> start(new AnimTask(Anim.BOW, 40, look));
            case PROTECT -> start(new AnimTask(Anim.GUARD, 40, look));
        }
    }

    public void vanish() { if (!s.hidden() && !(task instanceof VanishTask)) start(new VanishTask()); }

    public void appear(ServerPlayer o) {
        if (task instanceof VanishTask) endTask();
        s.setHidden(false);
        teleportNear(o, false);
        s.playAnim(Anim.RISE);
        appearPending = 1;
    }

    public void startEvolve() { start(new EvolveTask()); }

    /** play one pose for a while (development test driver and admin use) */
    public void devPose(Anim a, int ticks) { start(new AnimTask(a, ticks, null)); }

    public String taskName() { return task == null ? "none" : task.getClass().getSimpleName(); }

    public void startScout(Vec3 target) { start(new ScoutTask(target)); }

    public void startPoint(BlockPos at, int ticks, Entity follow, double approach) { if (free()) start(new PointTask(at, ticks, follow, approach)); }

    public void startGuard(int ticks) { start(new AnimTask(Anim.GUARD, ticks, null)); }

    public boolean wasNoticed(int entityId) { return noticed.containsKey(entityId); }

    public void notice(int entityId, long now) { noticed.put(entityId, now); }

    public boolean idleOrInterruptible() { return free() && !(task instanceof ScoutTask); }

    // ================================================================== helpers

    private void sound(SoundEvent e, float vol, float pitch) {
        s.level().playSound(null, s.getX(), s.getY(), s.getZ(), e, SoundSource.NEUTRAL, vol, pitch);
    }

    private void face(Vec3 v) { s.getLookControl().setLookAt(v.x, v.y, v.z, 30f, 30f); }

    private void setYaw(float yaw) {
        s.setYRot(yaw);
        s.yBodyRot = yaw;
        s.setYHeadRot(yaw);
    }

    /** dry, solid ground with room for a body */
    public static boolean standable(Level l, BlockPos p) {
        if (!l.isLoaded(p)) return false;
        BlockPos below = p.below();
        BlockState b = l.getBlockState(below);
        if (!b.isFaceSturdy(l, below, Direction.UP)) return false;
        if (b.is(Blocks.MAGMA_BLOCK) || b.is(Blocks.CAMPFIRE) || b.is(Blocks.SOUL_CAMPFIRE)) return false;
        for (int i = 0; i < 2; i++) {
            BlockPos q = p.above(i);
            BlockState st = l.getBlockState(q);
            if (!st.getCollisionShape(l, q).isEmpty()) return false;
            if (!l.getFluidState(q).isEmpty()) return false;
            if (st.is(BlockTags.FIRE) || st.is(Blocks.SWEET_BERRY_BUSH) || st.is(Blocks.POWDER_SNOW) || st.is(Blocks.CACTUS)) return false;
        }
        return true;
    }

    public static BlockPos ground(Level l, double x, int y, double z, int up, int down) {
        int bx = Mth.floor(x), bz = Mth.floor(z);
        for (int dy = up; dy >= -down; dy--) {
            BlockPos p = new BlockPos(bx, y + dy, bz);
            if (standable(l, p)) return p;
        }
        return null;
    }

    public static BlockPos findNear(Level l, Vec3 c, double rMin, double rMax, RandomSource r, int tries) {
        for (int i = 0; i < tries; i++) {
            double a = r.nextDouble() * Math.PI * 2, dist = rMin + r.nextDouble() * (rMax - rMin);
            BlockPos p = ground(l, c.x + Math.cos(a) * dist, Mth.floor(c.y), c.z + Math.sin(a) * dist, 2, 3);
            if (p != null) return p;
        }
        return null;
    }

    // ================================================================== tasks

    /** stand and play one animation, optionally looking at something */
    final class AnimTask implements Task {
        final Anim anim;
        final Supplier<Vec3> look;
        int left;
        boolean started;

        AnimTask(Anim anim, int ticks, Supplier<Vec3> look) { this.anim = anim; this.left = ticks; this.look = look; }

        @Override public boolean tick(ServerPlayer o) {
            if (!started) { s.getNavigation().stop(); s.playAnim(anim); started = true; }
            if (look != null) { Vec3 v = look.get(); if (v != null) face(v); }
            return --left > 0;
        }

        @Override public boolean urgent() { return anim == Anim.EVOLVE; }

        @Override public void stop() { if (s.anim() == anim) s.stopAnim(); }
    }

    final class SitTask implements Task {
        final boolean byBed;
        int t;

        SitTask(boolean byBed) { this.byBed = byBed; }

        @Override public boolean tick(ServerPlayer o) {
            if (t++ == 0) { s.getNavigation().stop(); s.playAnim(Anim.SIT); }
            idleLook(o);
            if (byBed) return o.isSleeping() && t < 2400;
            return stillTicks > 0 && t < 900;
        }

        @Override public void stop() { if (s.anim() == Anim.SIT) s.stopAnim(); }
    }

    /** at noon in full sun it lies down at your feet, like the shadow it was */
    final class FlatTask implements Task {
        int t;
        boolean down;

        @Override public boolean tick(ServerPlayer o) {
            t++;
            if (!noon || stillTicks == 0 && t > 5 || t > 1200) return false;
            double dir = -Math.signum(sunX == 0 ? 1 : sunX);
            Vec3 spot = o.position().add(dir * 0.35, 0, 0);
            if (!down) {
                if (s.position().distanceToSqr(spot) > 1.5 && t < 60) { walk(spot, 0.9); return true; }
                s.getNavigation().stop();
                s.moveTo(spot.x, o.getY(), spot.z, s.getYRot(), 0f);
                s.playAnim(Anim.FLAT);
                down = true;
            }
            setYaw(dir < 0 ? -90f : 90f);
            return true;
        }

        @Override public void stop() { if (s.anim() == Anim.FLAT) s.stopAnim(); }
    }

    final class InvestigateTask implements Task {
        final ItemEntity it;
        int t;
        boolean arrived;

        InvestigateTask(ItemEntity it) { this.it = it; }

        @Override public boolean tick(ServerPlayer o) {
            t++;
            if (!it.isAlive() || t > 260) return false;
            if (!arrived) {
                if (s.distanceToSqr(it) < 2.0) { arrived = true; s.getNavigation().stop(); s.playAnim(Anim.CROUCH); t = 200; }
                else if (t % 20 == 1) s.getNavigation().moveTo(it.getX(), it.getY(), it.getZ(), 1.0);
            }
            face(it.position());
            return true;
        }

        @Override public void stop() { if (s.anim() == Anim.CROUCH) s.stopAnim(); }
    }

    final class StareTask implements Task {
        final Entity target;
        final Anim pose, after;
        final Vec3 fixed;
        int left;
        boolean started;

        StareTask(Entity target, int ticks, Anim pose) { this(target, ticks, pose, Anim.NONE); }

        StareTask(Entity target, int ticks, Anim pose, Anim after) {
            this.target = target;
            this.left = ticks;
            this.pose = pose;
            this.after = after;
            double a = rnd.nextDouble() * Math.PI * 2;
            this.fixed = s.getEyePosition().add(Math.cos(a) * 6, (rnd.nextDouble() - 0.3) * 2, Math.sin(a) * 6);
        }

        @Override public boolean tick(ServerPlayer o) {
            if (!started) { s.getNavigation().stop(); if (pose != Anim.NONE) s.playAnim(pose); started = true; }
            if (target != null && !target.isAlive()) left = Math.min(left, 1);
            face(target != null ? target.getEyePosition() : fixed);
            if (--left > 0) return true;
            if (after != Anim.NONE) s.playAnim(after);
            return false;
        }

        @Override public void stop() { if (pose != Anim.NONE && s.anim() == pose) s.stopAnim(); }
    }

    final class PointTask implements Task {
        final BlockPos at;
        final Entity follow;
        final double approach;
        int left, walked;
        boolean pointing;

        PointTask(BlockPos at, int ticks, Entity follow, double approach) {
            this.at = at;
            this.left = ticks;
            this.follow = follow;
            this.approach = approach;
        }

        @Override public boolean tick(ServerPlayer o) {
            BlockPos p = follow != null && follow.isAlive() ? follow.blockPosition() : at;
            if (follow != null && !follow.isAlive()) return false;
            if (!pointing) {
                if (approach > 0 && s.distanceToSqr(Vec3.atCenterOf(p)) > approach * approach && walked++ < 100) {
                    if (walked % 20 == 1) s.getNavigation().moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 1.15);
                    return true;
                }
                s.getNavigation().stop();
                s.setPointPos(p);
                s.playAnim(Anim.POINT);
                pointing = true;
            }
            if (t % 5 == 0) s.setPointPos(p);
            face(Vec3.atCenterOf(p));
            return --left > 0;
        }

        @Override public void stop() {
            if (s.anim() == Anim.POINT) s.stopAnim();
        }
    }

    /** looks the way you look, for a while */
    final class MirrorTask implements Task {
        int left;

        MirrorTask(int ticks) { this.left = ticks; }

        @Override public boolean tick(ServerPlayer o) {
            s.getNavigation().stop();
            s.yBodyRot = o.yBodyRot;
            s.setYRot(o.getYRot());
            face(s.getEyePosition().add(o.getViewVector(1f).scale(8)));
            boolean crouch = o.isShiftKeyDown();
            if (crouch && s.anim() != Anim.CROUCH) s.playAnim(Anim.CROUCH);
            else if (!crouch && s.anim() == Anim.CROUCH) s.stopAnim();
            return --left > 0;
        }

        @Override public void stop() { if (s.anim() == Anim.CROUCH) s.stopAnim(); }
    }

    /** sinks into the ground and comes up on your other side */
    final class MeltHopTask implements Task {
        int t;

        @Override public boolean tick(ServerPlayer o) {
            t++;
            if (t == 1) { s.getNavigation().stop(); s.playAnim(Anim.SINK); sound(ModSounds.VANISH.get(), 0.2f, 1.4f); }
            if (t == 20) {
                Vec3 away = o.position().subtract(s.position());
                Vec3 h = new Vec3(away.x, 0, away.z);
                if (h.lengthSqr() < 0.01) h = new Vec3(1, 0, 0);
                Vec3 spot = o.position().add(h.normalize().scale(2.3));
                BlockPos p = ground(s.level(), spot.x, o.getBlockY(), spot.z, 2, 3);
                if (p != null) s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, s.getYRot(), 0f);
                s.playAnim(Anim.RISE);
                s.level().broadcastEntityEvent(s, ShadowEntity.EV_APPEAR);
            }
            if (t > 20) face(o.getEyePosition());
            return t < 42;
        }

        @Override public boolean urgent() { return t > 0 && t < 21; }
    }

    final class CircleTask implements Task {
        int t, i;
        final double start = rnd.nextDouble() * Math.PI * 2;
        final int dir = rnd.nextBoolean() ? 1 : -1;

        @Override public boolean tick(ServerPlayer o) {
            if (t++ == 0 && s.personality() == Personality.PLAYFUL) sound(ModSounds.GIGGLE.get(), 0.3f, 1.0f + rnd.nextFloat() * 0.2f);
            if (t > 220 || i >= 9) return false;
            double a = start + dir * i * Math.PI / 4;
            Vec3 wp = o.position().add(Math.cos(a) * 2.6, 0, Math.sin(a) * 2.6);
            if (s.position().distanceToSqr(wp) < 1.1) i++;
            else walk(wp, 1.35);
            return true;
        }
    }

    final class PatrolTask implements Task {
        int t, i, pause;
        final double start = rnd.nextDouble() * Math.PI * 2;

        @Override public boolean tick(ServerPlayer o) {
            if (t++ > 320 || i >= 4) return false;
            double a = start + i * Math.PI / 2;
            Vec3 wp = o.position().add(Math.cos(a) * 3.2, 0, Math.sin(a) * 3.2);
            if (pause > 0) {
                pause--;
                face(s.getEyePosition().add(wp.subtract(o.position()).normalize().scale(6)));
                if (pause == 0) i++;
                return true;
            }
            if (s.position().distanceToSqr(wp) < 1.2) { s.getNavigation().stop(); pause = 18; }
            else walk(wp, 1.0);
            return true;
        }
    }

    /** finds a block between itself and the danger, and peeks out from behind it */
    final class HideTask implements Task {
        final Mob threat;
        Vec3 spot;
        int t;
        boolean hidden;

        HideTask(Mob threat) { this.threat = threat; }

        @Override public boolean tick(ServerPlayer o) {
            t++;
            if (!threat.isAlive() || threat.distanceToSqr(s) > 18 * 18 || t > 220) return false;
            if (spot == null) spot = cover(o);
            if (!hidden) {
                if (s.position().distanceToSqr(spot) > 1.0 && t < 80) walk(spot, 1.4);
                else { s.getNavigation().stop(); s.playAnim(Anim.HIDE); hidden = true; }
            }
            face(threat.getEyePosition());
            return true;
        }

        private Vec3 cover(ServerPlayer o) {
            Level l = s.level();
            Vec3 eye = threat.getEyePosition();
            Vec3 best = null;
            double bd = Double.MAX_VALUE;
            for (int i = 0; i < 20; i++) {
                double a = rnd.nextDouble() * Math.PI * 2, r = 1.5 + rnd.nextDouble() * 4;
                BlockPos p = ground(l, s.getX() + Math.cos(a) * r, s.getBlockY(), s.getZ() + Math.sin(a) * r, 2, 2);
                if (p == null) continue;
                Vec3 c = Vec3.atBottomCenterOf(p).add(0, 1.2, 0);
                HitResult hit = l.clip(new ClipContext(eye, c, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, s));
                if (hit.getType() != HitResult.Type.BLOCK) continue;
                double dd = c.distanceToSqr(s.position()) + c.distanceToSqr(o.position()) * 0.5;
                if (dd < bd) { bd = dd; best = Vec3.atBottomCenterOf(p); }
            }
            if (best != null) return best;
            // no wall nearby: behind its owner then
            Vec3 away = o.position().subtract(threat.position());
            Vec3 h = new Vec3(away.x, 0, away.z);
            if (h.lengthSqr() < 0.01) h = new Vec3(0, 0, 1);
            return o.position().add(h.normalize().scale(1.3));
        }

        @Override public void stop() { if (s.anim() == Anim.HIDE) s.stopAnim(); }
    }

    /** steps between its owner and the danger */
    final class GuardTask implements Task {
        final Mob threat;
        int left;
        boolean posed;

        GuardTask(Mob threat, int ticks) { this.threat = threat; this.left = ticks; }

        @Override public boolean tick(ServerPlayer o) {
            if (!threat.isAlive()) return false;
            Vec3 dir = threat.position().subtract(o.position());
            Vec3 h = new Vec3(dir.x, 0, dir.z);
            if (h.lengthSqr() > 0.01) {
                Vec3 spot = o.position().add(h.normalize().scale(1.5));
                if (s.position().distanceToSqr(spot) > 0.8) walk(spot, 1.35);
                else { s.getNavigation().stop(); if (!posed) { s.playAnim(Anim.GUARD); posed = true; } }
            }
            face(threat.getEyePosition());
            return --left > 0;
        }
    }

    /** you sneak, it crouches with you; you stand, it answers with a gesture of its own */
    final class MimicTask implements Task {
        int t, gesture = -1;

        @Override public boolean tick(ServerPlayer o) {
            t++;
            if (gesture < 0) {
                if (o.isShiftKeyDown()) {
                    if (t == 3) { s.getNavigation().stop(); s.playAnim(Anim.CROUCH); }
                    if (t > 3) {
                        s.yBodyRot = Mth.approachDegrees(s.yBodyRot, o.yBodyRot, 8f);
                        face(s.getEyePosition().add(o.getViewVector(1f).scale(6)));
                    }
                    return t < 1200;
                }
                if (t < 15) return false;
                Anim g = switch (s.personality()) {
                    case PROTECTIVE -> Anim.SALUTE;
                    case PLAYFUL -> Anim.HOP;
                    case CURIOUS -> Anim.TILT;
                    case MYSTERIOUS -> Anim.BOW;
                };
                s.playAnim(g);
                gesture = g.duration;
                if (g == Anim.HOP) sound(ModSounds.GIGGLE.get(), 0.35f, 1.15f);
                gestureCd = 100;
            }
            face(o.getEyePosition());
            return --gesture > 0;
        }

        @Override public void stop() { if (s.anim() == Anim.CROUCH) s.stopAnim(); }
    }

    /** a Warden is near: it melts into the ground and waits until it is gone */
    final class CowerTask implements Task {
        int t, clear;

        @Override public boolean tick(ServerPlayer o) {
            t++;
            if (t == 1) { s.getNavigation().stop(); s.playAnim(Anim.SINK); sound(ModSounds.VANISH.get(), 0.2f, 0.7f); }
            if (t == 20) s.playAnim(Anim.SUNK);
            if (t % 10 == 0) {
                boolean near = !s.level().getEntitiesOfClass(Warden.class, s.getBoundingBox().inflate(24)).isEmpty();
                clear = near ? 0 : clear + 10;
                if (s.distanceToSqr(o) > sq(fd() + 5)) { reformNearOwner(); s.playAnim(Anim.SUNK); }
            }
            if (clear >= 60) { s.playAnim(Anim.RISE); return false; }
            return t < 6000;
        }

        @Override public boolean urgent() { return true; }

        @Override public void stop() { if (s.anim() == Anim.SUNK || s.anim() == Anim.SINK) s.playAnim(Anim.RISE); }
    }

    /** the owner died: it kneels where they fell */
    final class MournTask implements Task {
        final Vec3 where;
        int t;

        MournTask(Vec3 where) { this.where = where; }

        @Override public boolean tick(ServerPlayer o) {
            t++;
            if (o.isAlive()) return false;
            if (s.position().distanceToSqr(where) > 2.5 && t < 100) { if (t % 20 == 1) s.getNavigation().moveTo(where.x, where.y, where.z, 1.0); return true; }
            if (s.anim() != Anim.MOURN) { s.getNavigation().stop(); s.playAnim(Anim.MOURN); }
            face(where);
            return true;
        }

        @Override public boolean urgent() { return true; }

        @Override public void stop() { if (s.anim() == Anim.MOURN) s.stopAnim(); }
    }

    final class VanishTask implements Task {
        int t;

        @Override public boolean tick(ServerPlayer o) {
            t++;
            if (t == 1) { s.getNavigation().stop(); s.playAnim(Anim.SINK); sound(ModSounds.VANISH.get(), 0.35f, 1.0f); }
            if (t == 20) {
                s.level().broadcastEntityEvent(s, ShadowEntity.EV_VANISH);
                s.stopAnim();
                s.setHidden(true);
                return false;
            }
            return true;
        }

        @Override public boolean urgent() { return true; }
    }

    final class EvolveTask implements Task {
        int t;

        @Override public boolean tick(ServerPlayer o) {
            if (t++ == 0) { s.getNavigation().stop(); s.playAnim(Anim.EVOLVE); }
            if (t == 30 || t == 70) s.level().broadcastEntityEvent(s, ShadowEntity.EV_EVOLVE);
            face(s.getEyePosition().add(0, 5, 0).add(s.getLookAngle()));
            return t < Anim.EVOLVE.duration;
        }

        @Override public boolean urgent() { return true; }
    }

    /**
     * Shadow Scout: it runs out the way its owner is looking, looks around, takes stock of what is there (a few
     * hundred blocks a tick, never more), comes back and tells. Anything worth a look gets a Shadow Mark.
     */
    final class ScoutTask implements Task {
        final Vec3 target;
        int phase, t, idx;
        BlockPos center;
        final Abilities.ScoutFindings found = new Abilities.ScoutFindings();

        ScoutTask(Vec3 target) { this.target = target; }

        @Override public boolean tick(ServerPlayer o) {
            t++;
            s.setFlag(ShadowEntity.F_SCOUTING, true);
            switch (phase) {
                case 0 -> {
                    if (t % 30 == 1) s.getNavigation().moveTo(target.x, target.y, target.z, 1.55);
                    boolean there = s.position().distanceToSqr(target) < 2.5;
                    if (there || t > 300 || t > 40 && s.getNavigation().isDone()) {
                        phase = 1;
                        t = 0;
                        center = s.blockPosition();
                        s.getNavigation().stop();
                        s.playAnim(Anim.SCAN);
                        Abilities.scanEntities((ServerLevel) s.level(), center, o, found);
                    }
                }
                case 1 -> {
                    idx = Abilities.scanBlocks((ServerLevel) s.level(), center, idx, 140, found);
                    if (t >= 40 && idx < 0 || t > 80) { phase = 2; t = 0; }
                }
                default -> {
                    if (t % 20 == 1) s.getNavigation().moveTo(o, 1.55);
                    double dsq = s.distanceToSqr(o);
                    if (dsq < 9 || t > 400 || dsq > sq(ShadowConfig.TELEPORT_DISTANCE.get() + 16) || s.level() != o.level()) {
                        if (dsq >= 9 && s.level() == o.level()) teleportNear(o, true);
                        Abilities.scoutReport(s, o, ShadowData.of(o), found, center);
                        s.playAnim(Anim.BOW);
                        return false;
                    }
                }
            }
            return true;
        }

        @Override public boolean urgent() { return true; }

        @Override public void stop() { s.setFlag(ShadowEntity.F_SCOUTING, false); if (s.anim() == Anim.SCAN) s.stopAnim(); }
    }

    /** used by the item finder */
    public void lookAtBriefly(Entity e, int ticks) { lookEntity = e; lookTicks = ticks; }

    /** for the bounding box queries of abilities */
    public AABB around(double r) { return s.getBoundingBox().inflate(r); }
}
