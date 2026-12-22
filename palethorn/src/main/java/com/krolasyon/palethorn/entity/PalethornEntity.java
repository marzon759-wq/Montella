package com.krolasyon.palethorn.entity;

import com.krolasyon.palethorn.Config;
import com.krolasyon.palethorn.Palethorn;
import com.krolasyon.palethorn.rig.Animator;
import com.krolasyon.palethorn.rig.Clip;
import com.krolasyon.palethorn.rig.Clips;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** It has no eyes. It feels steps through its blades, follows, waits, and then it stops waiting. */
public class PalethornEntity extends Monster {
    // between 0.75 and 1 wide, path following never counts the middle of a block as reached, and it would stand there for ever
    public static final float WIDTH = 0.7f, HEIGHT = 3.3f, LOW = 1.9f;
    /** ids of {@link Clips} */
    public static final int STAB_R = 1, STAB_L = 2, SLAM = 3, ROAR = 4, IMPALE = 5, LEAP = 6, DEATH = 8, EMERGE = 9, BURROW = 10, LISTEN = 11;

    // the start time is declared first so that it has arrived when the client hears of the action
    private static final EntityDataAccessor<Integer> STARTED = SynchedEntityData.defineId(PalethornEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(PalethornEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AIM = SynchedEntityData.defineId(PalethornEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> FLAGS = SynchedEntityData.defineId(PalethornEntity.class, EntityDataSerializers.BYTE);
    private static final int F_LOW = 1, F_CLIMB = 2, F_FRENZY = 4;

    // ---- client
    public Animator animator;
    private int clientStart, hurtStart = -100, lastHurt, airTicks;

    // ---- server
    private int seq, actionTicks, attackCd, slamCd, grabCd = 100, leapCd = 60, roarCd, lowTicks, lostTicks, stalkTicks, stareTicks, listenCd = 100, callCd = 300;
    private int gripTicks;
    private boolean hunting, leaping, wild;
    private int leapTicks;
    private float grabDamage;
    private final Map<UUID, Vec3> lastSeen = new HashMap<>();
    private final Map<UUID, Double> moved = new HashMap<>();

    public PalethornEntity(EntityType<? extends PalethornEntity> t, Level l) {
        super(t, l);
        setMaxUpStep(1.25f);
        xpReward = 40;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 160).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 9)
                .add(Attributes.FOLLOW_RANGE, 56).add(Attributes.KNOCKBACK_RESISTANCE, 0.85).add(Attributes.ARMOR, 6);
    }

    // ================================================================ spawning
    public static boolean canSpawn(EntityType<PalethornEntity> t, ServerLevelAccessor l, MobSpawnType why, BlockPos pos, RandomSource r) {
        if (l.getDifficulty() == Difficulty.PEACEFUL) return false;
        if (why != MobSpawnType.NATURAL) return why == MobSpawnType.SPAWNER || why != MobSpawnType.CHUNK_GENERATION && checkMobSpawnRules(t, l, why, pos, r);
        return Config.SPAWNS.get() && r.nextDouble() < Config.SPAWN_CHANCE.get() && l.getLevel().getDayTime() / 24000 >= Config.FIRST_NIGHT.get()
                && l.canSeeSky(pos) && isDarkEnoughToSpawn(l, pos, r) && checkMobSpawnRules(t, l, why, pos, r)
                && l.getEntitiesOfClass(PalethornEntity.class, new AABB(pos).inflate(96)).isEmpty();
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor l, DifficultyInstance d, MobSpawnType why, @Nullable SpawnGroupData g, @Nullable CompoundTag tag) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(Config.HEALTH.get());
        setHealth(getMaxHealth());
        wild = why == MobSpawnType.NATURAL;
        if (why == MobSpawnType.NATURAL || why == MobSpawnType.SPAWN_EGG) perform(EMERGE);
        if (why == MobSpawnType.SPAWN_EGG) setPersistenceRequired();
        return super.finalizeSpawn(l, d, why, g, tag);
    }

    @Override
    public int getMaxSpawnClusterSize() { return 1; }

    // ================================================================ data
    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ACTION, 0);
        entityData.define(STARTED, 0);
        entityData.define(AIM, 0);
        entityData.define(FLAGS, (byte) 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> k) {
        super.onSyncedDataUpdated(k);
        if (FLAGS.equals(k)) refreshDimensions();
        if (ACTION.equals(k) && level().isClientSide) {
            int late = (int) level().getGameTime() - entityData.get(STARTED);
            clientStart = tickCount - (late > 8 ? late : 0);      // walked into view halfway through
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putBoolean("Wild", wild);
        t.putBoolean("Hunting", hunting);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        wild = t.getBoolean("Wild");
        hunting = t.getBoolean("Hunting");
    }

    private boolean flag(int f) { return (entityData.get(FLAGS) & f) != 0; }

    private void flag(int f, boolean on) {
        byte v = entityData.get(FLAGS);
        byte w = (byte) (on ? v | f : v & ~f);
        if (v != w) entityData.set(FLAGS, w);
    }

    public boolean isLow() { return flag(F_LOW); }
    public boolean isClimbing() { return flag(F_CLIMB); }
    public boolean isFrenzied() { return flag(F_FRENZY); }
    public int action() { return entityData.get(ACTION) & 255; }
    public boolean busy() { return action() != 0 && action() != LEAP; }
    @Nullable public Entity aim() { int i = entityData.get(AIM); return i == 0 ? null : level().getEntity(i - 1); }

    /** seconds into the current performance, on the client */
    public float actionTime(float pt) { return (tickCount - clientStart + pt) / 20f * (speedsUp(action()) && isFrenzied() ? 1.2f : 1); }
    public float hurtAge(float pt) { return (tickCount - hurtStart + pt) / 20f; }
    public boolean inAir() { return airTicks > 3 || action() == LEAP && tickCount - clientStart > 8 && !onGround() && !isNoAi(); }

    private static boolean speedsUp(int a) { return a == STAB_R || a == STAB_L || a == SLAM; }

    public void perform(int id) {
        if (isDeadOrDying() && id != DEATH) return;
        entityData.set(STARTED, (int) level().getGameTime());
        entityData.set(ACTION, id | (++seq & 0xFFFF) << 8);
        actionTicks = 0;
        SoundEvent s = switch (id) {
            case ROAR -> Palethorn.S_ROAR.get();
            case STAB_R, STAB_L, SLAM, IMPALE -> Palethorn.S_SWING.get();
            case LEAP -> Palethorn.S_LISTEN.get();
            case EMERGE, BURROW -> Palethorn.S_EMERGE.get();
            case LISTEN -> Palethorn.S_LISTEN.get();
            default -> null;
        };
        if (s != null) playSound(s, id == ROAR ? 3.2f : id == EMERGE || id == BURROW ? 2 : 1, 0.94f + random.nextFloat() * 0.12f);
        if (id != 0) getNavigation().stop();
    }

    // ================================================================ body
    @Override
    public EntityDimensions getDimensions(Pose p) { return EntityDimensions.scalable(WIDTH, isLow() ? LOW : HEIGHT); }

    @Override
    protected float getStandingEyeHeight(Pose p, EntityDimensions d) { return d.height * 0.92f; }

    @Override
    public float getPickRadius() { return 0.5f; }

    @Override
    public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(3, 1.8, 3); }

    @Override
    protected PathNavigation createNavigation(Level l) {
        WallClimberNavigation n = new WallClimberNavigation(this, l) {
            @Override
            protected PathFinder createPathFinder(int max) {
                nodeEvaluator = new WalkNodeEvaluator() {
                    @Override
                    public void prepare(PathNavigationRegion r, Mob m) {
                        super.prepare(r, m);
                        entityWidth = entityDepth = 1;      // it folds itself through any gap a man fits through
                        entityHeight = 2;
                    }
                };
                nodeEvaluator.setCanPassDoors(true);
                nodeEvaluator.setCanOpenDoors(true);
                return new PathFinder(nodeEvaluator, max);
            }
        };
        n.setCanFloat(true);
        return n;
    }

    @Override
    public boolean onClimbable() { return isClimbing(); }

    @Override
    public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }

    @Override
    protected void playStepSound(BlockPos p, BlockState s) {}      // each blade makes its own, where it lands

    @Override
    public boolean isPushable() { return !busy(); }

    /** folds down where the ceiling is low, and stays down until there is room again */
    private void fold() {
        AABB tall = EntityDimensions.scalable(WIDTH - 0.05f, HEIGHT).makeBoundingBox(position()).move(0, 0.05, 0);
        boolean low = !level().noCollision(this, tall);
        Path p = getNavigation().getPath();
        if (!low && p != null && !p.isDone()) {
            for (int i = p.getNextNodeIndex(); i < Math.min(p.getNodeCount(), p.getNextNodeIndex() + 2) && !low; i++) {
                Vec3 at = p.getEntityPosAtNode(this, i);
                if (at.distanceToSqr(position()) < 5) low = !level().noCollision(this, EntityDimensions.scalable(0.6f, HEIGHT - 0.15f).makeBoundingBox(at).move(0, 0.1, 0));
            }
        }
        lowTicks = low ? 12 : Math.max(0, lowTicks - 1);
        flag(F_LOW, lowTicks > 0 && !isClimbing());
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (hurtTime > lastHurt) hurtStart = tickCount;
            lastHurt = hurtTime;
            airTicks = onGround() || isNoAi() || isClimbing() || isInWater() ? 0 : airTicks + 1;
            return;
        }
        if (isDeadOrDying()) return;
        gripTicks = horizontalCollision ? 6 : onGround() ? 0 : Math.max(0, gripTicks - 1);      // a blade that misses the wall for a moment does not drop it
        boolean want = gripTicks > 0 && !isLow() && !busy() && !leaping && (getNavigation().isInProgress() || getTarget() != null);
        flag(F_CLIMB, want);
        if (tickCount % 2 == 0) fold();
        flag(F_FRENZY, getHealth() < getMaxHealth() * 0.35f);
        if (action() != 0) runAction();
        if (leaping) runLeap();
        if (attackCd > 0) attackCd--;
        if (slamCd > 0) slamCd--;
        if (grabCd > 0) grabCd--;
        if (leapCd > 0) leapCd--;
        if (roarCd > 0) roarCd--;
        if (listenCd > 0) listenCd--;
        if (tickCount % 10 == 0) feel();
        if (tickCount % 20 == 0) quiet();
        LivingEntity t = getTarget();
        Entity held = getFirstPassenger();
        entityData.set(AIM, held != null ? held.getId() + 1 : t != null ? t.getId() + 1 : 0);
    }

    // ================================================================ senses
    private void feel() {
        for (Player p : level().players()) {
            if (p.distanceToSqr(this) > 80 * 80) { moved.remove(p.getUUID()); lastSeen.remove(p.getUUID()); continue; }
            Vec3 was = lastSeen.put(p.getUUID(), p.position());
            moved.put(p.getUUID(), was == null ? 0 : was.distanceTo(p.position()));
        }
    }

    /** how far away this one's steps can be felt */
    public double loudness(LivingEntity e) {
        double r = 16;
        if (e instanceof Player p) {
            boolean walks = moved.getOrDefault(p.getUUID(), 0.0) > 0.35;
            r = p.isCrouching() ? walks ? 7 : 4 : !walks ? 12 : p.isSprinting() ? 42 : 24;
        }
        return r * Config.HEARING.get();
    }

    private boolean feels(LivingEntity e) { return distanceTo(e) < loudness(e); }

    /** things that happen once a second */
    private void quiet() {
        LivingEntity t = getTarget();
        if (t != null) {
            boolean lost = !feels(t) && distanceTo(t) > 5 && !(hunting && hasLineOfSight(t) && distanceTo(t) < 14 && !t.isCrouching());
            lostTicks = lost ? lostTicks + 20 : 0;
            if (lostTicks > 160 || distanceTo(t) > 70) {
                calm();
                if (action() == 0) perform(LISTEN);
            }
        } else if (action() == 0) {
            if (listenCd <= 0 && random.nextInt(8) == 0) { perform(LISTEN); listenCd = 300; }
            if (wild && level().isDay() && level().canSeeSky(blockPosition()) && onGround()) perform(BURROW);
        }
        if (--callCd <= 0 && !hunting && action() == 0) {
            playSound(Palethorn.S_CALL.get(), 4, 0.9f + random.nextFloat() * 0.2f);
            callCd = 40 + random.nextInt(50);
        }
    }

    public void calm() {
        setTarget(null);
        hunting = false;
        lostTicks = stalkTicks = stareTicks = 0;
    }

    public void enrage() {
        hunting = true;
        lostTicks = 0;
        if (roarCd <= 0 && action() == 0 && !leaping && !isLow()) { perform(ROAR); roarCd = 400; }
    }

    @Override
    public void setTarget(@Nullable LivingEntity t) {
        if (t != null && getTarget() == null) {
            stalkTicks = 300 + random.nextInt(300);
            stareTicks = 0;
            if (!Config.STALKS.get() || !(t instanceof Player)) hunting = true;
        }
        super.setTarget(t);
    }

    // ================================================================ performances with teeth
    private float base(float v) { return v * Config.DAMAGE.get().floatValue() * (level().getDifficulty() == Difficulty.HARD ? 1.3f : level().getDifficulty() == Difficulty.EASY ? 0.7f : 1); }

    private void runAction() {
        int a = action();
        float rate = speedsUp(a) && isFrenzied() ? 1.2f : 1;
        float was = actionTicks / 20f * rate, now = ++actionTicks / 20f * rate;
        LivingEntity t = getTarget();
        switch (a) {
            case STAB_R, STAB_L -> { if (was < 0.45f && now >= 0.45f) stab(t); }
            case SLAM -> { if (was < 0.70f && now >= 0.70f) slam(); }
            case LEAP -> { if (was < 0.40f && now >= 0.40f) launch(t); }
            case IMPALE -> impale(t, was, now);
            case EMERGE, BURROW -> { if (actionTicks % 2 == 0) dirt(a == EMERGE ? now < 2.4f : now > 0.8f); }
            case ROAR -> {
                if (was < 0.8f && now >= 0.8f)
                    for (Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(12)))
                        p.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 30, 0, false, false), this);
            }
            default -> {}
        }
        if (action() != a) return;
        if (t != null && (now < 0.4f || a == ROAR)) face(t);
        Clip c = Clips.byId(a);
        if (c == null || now >= c.length) {
            if (a == BURROW) { discard(); return; }
            entityData.set(ACTION, (++seq & 0xFFFF) << 8);
        }
    }

    private void face(Entity e) {
        float y = (float) (Mth.atan2(e.getZ() - getZ(), e.getX() - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(Mth.approachDegrees(getYRot(), y, 24));
        yBodyRot = getYRot();
        getLookControl().setLookAt(e, 30, 30);
    }

    private boolean inReach(LivingEntity t, double r) {
        double dy = t.getY() - getY();
        return horizontal(t) < r + t.getBbWidth() / 2 && dy < (isLow() ? 2.2 : 3.8) && dy > -2.6 && hasLineOfSight(t);
    }

    private double horizontal(Entity e) { return Math.sqrt(Mth.square(e.getX() - getX()) + Mth.square(e.getZ() - getZ())); }

    private boolean ahead(Entity e, double cos) {
        Vec3 d = new Vec3(e.getX() - getX(), 0, e.getZ() - getZ());
        return d.lengthSqr() < 1 || d.normalize().dot(Vec3.directionFromRotation(0, yBodyRot)) > cos;
    }

    private void stab(@Nullable LivingEntity t) {
        if (t == null || !t.isAlive() || !inReach(t, 3.7) || !ahead(t, 0.6)) return;
        boolean blocked = t.isDamageSourceBlocked(damageSources().mobAttack(this));
        if (t.hurt(damageSources().mobAttack(this), base(9))) wound(t, 100, 0);
        else if (blocked && t instanceof Player p) p.disableShield(true);
    }

    private void wound(LivingEntity t, int ticks, int amp) {
        t.addEffect(new MobEffectInstance(Palethorn.BLEEDING.get(), ticks, amp), this);
        playSound(Palethorn.S_IMPALE.get(), 1, 0.9f + random.nextFloat() * 0.2f);
        blood(t, 18);
    }

    private void blood(LivingEntity t, int n) {
        ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState()), t.getX(), t.getY(0.6), t.getZ(), n, 0.2, 0.25, 0.2, 0.12);
    }

    private void slam() {
        ServerLevel l = (ServerLevel) level();
        Vec3 c = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(2.3));
        playSound(Palethorn.S_SLAM.get(), 1.6f, 0.95f + random.nextFloat() * 0.1f);
        BlockState g = l.getBlockState(BlockPos.containing(c.x, getY() - 0.3, c.z));
        if (!g.isAir()) l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, g), c.x, getY() + 0.1, c.z, 70, 1.1, 0.1, 1.1, 0.25);
        l.sendParticles(ParticleTypes.CLOUD, c.x, getY() + 0.1, c.z, 10, 1, 0.05, 1, 0.04);
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(2.7, 2.2, 2.7), x -> x != this && x.isAlive() && !(x instanceof PalethornEntity))) {
            if (!hasLineOfSight(e)) continue;
            boolean close = e.distanceToSqr(c.x, e.getY(), c.z) < 2.2;
            if (e.hurt(damageSources().mobAttack(this), base(close ? 13 : 7))) {
                if (close) wound(e, 120, 0);
                e.knockback(1.1, getX() - e.getX(), getZ() - e.getZ());
                e.push(0, 0.25, 0);
                e.hurtMarked = true;
            }
        }
    }

    private void launch(@Nullable LivingEntity t) {
        Vec3 d = t != null ? new Vec3(t.getX() - getX(), 0, t.getZ() - getZ()) : Vec3.directionFromRotation(0, yBodyRot).scale(8);
        double dist = Mth.clamp(d.length(), 3, 15), dy = t != null ? Mth.clamp(t.getY() - getY(), -3, 5) : 0;
        d = d.normalize().scale(0.18 + dist * 0.098);
        setDeltaMovement(d.x, 0.52 + dy * 0.075, d.z);
        hasImpulse = true;
        leaping = true;
        leapTicks = 0;
        playSound(Palethorn.S_HURT.get(), 1.6f, 0.7f);
    }

    private void runLeap() {
        leapTicks++;
        LivingEntity t = getTarget();
        boolean hit = false;
        if (t != null && leapTicks > 3 && getBoundingBox().inflate(1.1, 0.4, 1.1).intersects(t.getBoundingBox())) {
            if (t.hurt(damageSources().mobAttack(this), base(8))) { wound(t, 80, 0); t.knockback(0.9, getX() - t.getX(), getZ() - t.getZ()); }
            hit = true;
        }
        if (hit || leapTicks > 6 && onGround() || leapTicks > 60 || isInWater()) {
            leaping = false;
            if (hit) setDeltaMovement(getDeltaMovement().multiply(0.25, 1, 0.25));
            attackCd = hit ? 14 : 8;
            if (onGround()) playSound(Palethorn.S_SLAM.get(), 0.8f, 1.3f);
        }
    }

    public boolean isHolding(Entity e) { return e.isPassengerOfSameVehicle(this) && isAlive() && action() == IMPALE && actionTicks < 54 && e.isAlive(); }

    private void impale(@Nullable LivingEntity t, float was, float now) {
        if (was < 0.45f && now >= 0.45f) {
            if (t != null && t.isAlive() && inReach(t, 3.7) && ahead(t, 0.6)) {
                if (t.isDamageSourceBlocked(damageSources().mobAttack(this))) { if (t instanceof Player p) p.disableShield(true); }
                else if (t.hurt(Palethorn.damage(level(), Palethorn.IMPALE_DAMAGE, this), base(6)) && t.isAlive()) {
                    wound(t, 160, 0);
                    grabDamage = 0;
                    t.stopRiding();
                    if (t.startRiding(this, true) && t instanceof Player p) p.displayClientMessage(Component.translatable("message.palethorn.impaled"), true);
                }
            }
            if (getFirstPassenger() == null) perform(STAB_L);       // missed: go on with the other blade
            return;
        }
        if (!(getFirstPassenger() instanceof LivingEntity v)) { if (now > 0.5f && now < 2.6f) entityData.set(ACTION, (++seq & 0xFFFF) << 8); return; }
        if (actionTicks % 9 == 0 && now > 1.1f && now < 2.6f) {
            v.invulnerableTime = 0;
            v.hurt(Palethorn.damage(level(), Palethorn.IMPALE_DAMAGE, this), base(2.5f));
            blood(v, 8);
        }
        if (was < 2.0f && now >= 2.0f) playSound(Palethorn.S_ROAR.get(), 1.6f, 1.25f);
        if (now >= 2.70f || grabDamage >= 16) drop(v, grabDamage < 16);
    }

    private void drop(LivingEntity v, boolean thrown) {
        entityData.set(ACTION, thrown ? entityData.get(ACTION) : (++seq & 0xFFFF) << 8);
        actionTicks = Math.max(actionTicks, 54);
        v.stopRiding();
        v.fallDistance = 0;
        if (thrown) {
            Vec3 f = Vec3.directionFromRotation(0, yBodyRot), left = new Vec3(f.z, 0, -f.x);
            v.setDeltaMovement(f.scale(0.85).add(left.scale(0.55)).add(0, 0.42, 0));
        } else v.setDeltaMovement(Vec3.directionFromRotation(0, yBodyRot).scale(0.25));
        v.hurtMarked = true;
        grabCd = 360 + random.nextInt(200);
        attackCd = 30;
    }

    /** the middle of whoever hangs on the blade follows the tip */
    @Override
    protected void positionRider(Entity e, MoveFunction f) {
        float t = level().isClientSide ? actionTime(0) : actionTicks / 20f;
        float k = Mth.clamp((t - 0.6f) / 0.45f, 0, 1);
        k = k * k * (3 - 2 * k);
        Vec3 d = Vec3.directionFromRotation(0, yBodyRot);
        double z = Mth.lerp(k, 2.35, 1.95), y = Mth.lerp(k, 1.0, 2.95);
        f.accept(e, getX() + d.x * z, getY() + y - e.getBbHeight() * 0.55, getZ() + d.z * z);
    }

    @Override public boolean shouldRiderSit() { return false; }
    @Override public boolean canBeRiddenUnderFluidType(net.minecraftforge.fluids.FluidType t, Entity r) { return true; }
    @Override @Nullable public LivingEntity getControllingPassenger() { return null; }
    @Override public Vec3 getDismountLocationForPassenger(LivingEntity e) { return level().noCollision(e, e.getBoundingBox()) ? e.position() : position(); }

    private void dirt(boolean on) {
        if (!on) return;
        BlockPos p = getBlockPosBelowThatAffectsMyMovement();
        BlockState s = level().getBlockState(p);
        if (!s.isAir()) ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), getX(), getY() + 0.1, getZ(), 26, 0.7, 0.1, 0.7, 0.18);
    }

    // ================================================================ being hurt
    @Override
    public boolean hurt(DamageSource s, float v) {
        int a = action();
        if ((a == EMERGE || a == BURROW) && !s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        if (s.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) return false;
        boolean ok = super.hurt(s, v);
        if (ok && !level().isClientSide && isAlive()) {
            grabDamage += v;
            if (s.getEntity() instanceof LivingEntity && !hunting) {
                hunting = true;
                stalkTicks = 0;
                if (getTarget() != null) enrage();
            }
        }
        return ok;
    }

    @Override
    public void die(DamageSource s) {
        super.die(s);
        if (!level().isClientSide) { ejectPassengers(); perform(DEATH); }
    }

    @Override
    protected void tickDeath() {
        if (++deathTime >= 110 && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override public boolean removeWhenFarAway(double d) { return wild && !hunting; }
    @Override public int getAmbientSoundInterval() { return 130; }
    @Override @Nullable protected SoundEvent getAmbientSound() { return action() == 0 ? Palethorn.S_AMBIENT.get() : null; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return Palethorn.S_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return Palethorn.S_DEATH.get(); }
    @Override protected float getSoundVolume() { return 1.6f; }
    @Override public boolean isMaxGroupSizeReached(int n) { return true; }

    // ================================================================ mind
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new Perform());
        goalSelector.addGoal(1, new Prey());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.75));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, PalethornEntity.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, this::feels));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 20, false, false,
                e -> (e instanceof AbstractVillager || e instanceof IronGolem) && feels(e)));
    }

    /** holds the legs still while something is being performed */
    private class Perform extends Goal {
        Perform() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }
        @Override public boolean canUse() { return action() != 0 || leaping; }
        @Override public void start() { getNavigation().stop(); }
        @Override public void tick() { getNavigation().stop(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
    }

    private class Prey extends Goal {
        private int repath, ring, scale, scaleWait;
        private Vec3 spot;

        Prey() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override public boolean canUse() { return getTarget() != null && getTarget().isAlive(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void stop() { getNavigation().stop(); if (getTarget() == null) hunting = false; }
        @Override public void start() { repath = 0; spot = null; }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (t == null) return;
            getLookControl().setLookAt(t, 30, 40);
            if (hunting) hunt(t); else stalk(t);
        }

        /** keeps its distance, circles, stares back; loses patience in the end */
        private void stalk(LivingEntity t) {
            double d = distanceTo(t);
            Vec3 to = getEyePosition().subtract(t.getEyePosition()).normalize();
            if (d < 34 && t.getViewVector(1).dot(to) > 0.965 && hasLineOfSight(t)) stareTicks++;
            if (--stalkTicks <= 0 || d < 8.5 || stareTicks > 70) { enrage(); return; }
            if (stareTicks > 0 && stareTicks % 70 < 60 && t.getViewVector(1).dot(to) > 0.965) { getNavigation().stop(); return; }    // seen: it freezes
            if (--ring <= 0 || spot != null && position().distanceToSqr(spot) < 4) {
                ring = 50 + random.nextInt(50);
                double a = Math.atan2(getZ() - t.getZ(), getX() - t.getX()) + (random.nextDouble() - 0.5) * 1.6, r = 14 + random.nextDouble() * 5;
                int x = Mth.floor(t.getX() + Math.cos(a) * r), z = Mth.floor(t.getZ() + Math.sin(a) * r);
                spot = new Vec3(x + 0.5, level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5);
                if (!getNavigation().moveTo(spot.x, spot.y, spot.z, d > 26 ? 1.05 : 0.8)) ring = 5;
            }
        }

        private void hunt(LivingEntity t) {
            double d = horizontal(t);
            boolean mad = isFrenzied();
            double up = t.getY() - getY();
            if (scaleWait > 0) scaleWait--;
            boolean over = up > -0.5 && !(onGround() && inReach(t, 3.1));
            if (scale > 0 && over) {      // no way round: straight at the wall and up it, until it stands beside its prey
                getNavigation().stop();
                getMoveControl().setWantedPosition(t.getX(), getY(), t.getZ(), 1.25);
                if (--scale == 0) scaleWait = 100;
            } else if (--repath <= 0) {
                scale = 0;
                repath = d > 20 ? 12 : 5;
                if (d > 1.8 || Math.abs(up) > 2.5) getNavigation().moveTo(t, isLow() ? 1.0 : mad ? 1.33 : 1.2); else getNavigation().stop();
                Path p = getNavigation().getPath();
                if (scaleWait <= 0 && up > 2 && d < 7 && !isLow() && (p == null || !p.canReach())) scale = 160;
            }
            doors();
            if (attackCd > 0 || action() != 0 || !onGround() && !isInWater()) return;      // not while it hangs on a wall
            if (inReach(t, 3.1)) {
                boolean small = t.getBbWidth() < 1 && t.getBbHeight() < 2.3 && !t.isPassenger();
                if (grabCd <= 0 && !isLow() && small && Config.IMPALES.get() && random.nextInt(3) == 0 && room()) perform(IMPALE);
                else if (slamCd <= 0 && !isLow() && random.nextInt(3) == 0) { perform(SLAM); slamCd = 120; }
                else perform(random.nextBoolean() ? STAB_R : STAB_L);
                attackCd = (int) (Clips.byId(action()).length * 20) - 4 + (mad ? 0 : random.nextInt(10));
            } else if (leapCd <= 0 && d > 5.5 && d < 14 && onGround() && !isLow() && hasLineOfSight(t) && random.nextInt(12) == 0) {
                perform(LEAP);
                leapCd = mad ? 90 : 160 + random.nextInt(80);
            }
        }

        /** is there air to lift somebody into */
        private boolean room() {
            Vec3 c = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(1.95));
            return level().noCollision(PalethornEntity.this, new AABB(c.x - 0.35, getY() + 1.4, c.z - 0.35, c.x + 0.35, getY() + 3.9, c.z + 0.35));
        }

        private void doors() {
            if (tickCount % 10 != 0 || !Config.BREAKS_DOORS.get() || !level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
            Vec3 f = Vec3.directionFromRotation(0, yBodyRot);
            for (double r = 0.3; r < 1.7; r += 0.6) {
                BlockPos p = BlockPos.containing(getX() + f.x * r, getY() + 0.5, getZ() + f.z * r);
                BlockState s = level().getBlockState(p);
                if (s.is(BlockTags.WOODEN_DOORS) && s.hasProperty(DoorBlock.OPEN) && !s.getValue(DoorBlock.OPEN) && ForgeHooks.canEntityDestroy(level(), p, PalethornEntity.this)) {
                    level().destroyBlock(p, false, PalethornEntity.this);
                    level().playSound(null, p, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 1.4f, 0.8f);
                    if (action() == 0) perform(STAB_R);
                    return;
                }
            }
        }
    }
}
