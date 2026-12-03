package com.krolasyon.shadowpet.entity;

import com.krolasyon.shadowpet.ShadowConfig;
import com.krolasyon.shadowpet.ShadowPet;
import com.krolasyon.shadowpet.compat.ShadowBase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The living shadow. It is never saved with the world: {@link com.krolasyon.shadowpet.game.ShadowManager} raises one
 * for every player that should have one, and everything worth keeping (stage, experience, personality, orders) lives
 * on the player. So a shadow can not be lost, duplicated or left behind, and it can never be killed for good.
 */
public class ShadowEntity extends ShadowBase {
    public static final byte EV_VANISH = 101, EV_APPEAR = 102, EV_EVOLVE = 103, EV_ALERT = 104, EV_GRIP = 105,
            EV_RESCUE = 106, EV_FOUND = 107, EV_DODGE = 108, EV_FLINCH = 109, EV_MARK = 110;
    public static final int F_DARK = 1, F_BRIGHT = 2, F_STORM = 4, F_HIDDEN = 8, F_ALERT = 16, F_SCOUTING = 32;

    /** set by the client: is this the local player's shadow (only the owner can click on it) */
    public static Predicate<ShadowEntity> localOwner = e -> false;

    private ServerPlayer owner;
    private int ownerless, animLeft;
    private byte queued;
    private final ShadowBrain brain;

    // client: the animation clock
    private Anim cAnim = Anim.NONE, cPrev = Anim.NONE;
    private int cStart, cPrevStart, cSwitch = -100;

    public ShadowEntity(EntityType<? extends ShadowEntity> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.brain = level.isClientSide ? null : new ShadowBrain(this);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
    }

    // ------------------------------------------------------------------ synced values

    public int stage() { return entityData.get(D_STAGE); }
    public void setStage(int s) { entityData.set(D_STAGE, Math.max(1, Math.min(3, s))); }
    public Personality personality() { return Personality.byId(entityData.get(D_PERS)); }
    public void setPersonality(Personality p) { entityData.set(D_PERS, p.ordinal()); }
    public Mode mode() { return Mode.byId(entityData.get(D_MODE)); }
    public void setMode(Mode m) { entityData.set(D_MODE, m.ordinal()); }
    public Anim anim() { return Anim.byId(entityData.get(D_ANIM)); }
    public boolean flag(int f) { return (entityData.get(D_FLAGS) & f) != 0; }
    public BlockPos pointPos() { return entityData.get(D_POINT); }
    public void setPointPos(BlockPos p) { entityData.set(D_POINT, p.immutable()); }
    public UUID ownerId() { return entityData.get(D_OWNER).orElse(null); }
    public boolean hidden() { return flag(F_HIDDEN); }

    public void setFlag(int f, boolean on) {
        int v = entityData.get(D_FLAGS);
        int n = on ? v | f : v & ~f;
        if (n != v) entityData.set(D_FLAGS, n);
    }

    public void setHidden(boolean h) {
        setFlag(F_HIDDEN, h);
        setInvisible(h);
        setNoGravity(h);
        this.noPhysics = h;
        if (h) getNavigation().stop();
    }

    /** start an animation on every client (the same one again restarts it) */
    public void playAnim(Anim a) {
        entityData.set(D_ANIM, a.ordinal());
        entityData.set(D_SEQ, entityData.get(D_SEQ) + 1);
        animLeft = a.duration;
    }

    public void stopAnim() { if (anim() != Anim.NONE) playAnim(Anim.NONE); }

    /** send an effect next tick, after the values it uses (where it points) have reached the clients */
    public void queueEvent(byte id) { queued = id; }

    // ------------------------------------------------------------------ server

    public ServerPlayer owner() { return owner; }

    public ShadowBrain brain() { return brain; }

    public void setOwner(ServerPlayer p) {
        this.owner = p;
        UUID cur = ownerId();
        if (cur == null || !cur.equals(p.getUUID())) entityData.set(D_OWNER, Optional.of(p.getUUID()));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) { clientTick(); return; }
        if (queued != 0) { level().broadcastEntityEvent(this, queued); queued = 0; }
        if (animLeft > 0 && --animLeft == 0) {
            Anim done = anim();
            stopAnim();
            if (brain != null) brain.onAnimEnd(done);
        }
        // a shadow without its owner fades away (the manager raises a new one when the owner is back)
        if (owner == null || owner.isRemoved()) {
            if (++ownerless > 60) discard();
        } else ownerless = 0;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (brain != null && owner != null && !owner.isRemoved() && !isNoAi()) brain.tick(owner);
    }

    // ------------------------------------------------------------------ it is a shadow: nothing touches it

    @Override public boolean hurt(DamageSource src, float amount) {
        if (level().isClientSide) return false;
        if (brain != null) {
            if (src.is(DamageTypes.FELL_OUT_OF_WORLD) || src.is(DamageTypes.IN_WALL)) brain.reformNearOwner();
            else if (src.getEntity() instanceof Player p) brain.onPoked(p);
        }
        return false;
    }

    @Override public boolean isPushable() { return false; }
    @Override public void push(Entity e) {}
    @Override protected void doPush(Entity e) {}
    @Override public boolean canBeCollidedWith() { return false; }
    @Override public boolean canBeHitByProjectile() { return false; }
    @Override public boolean isPickable() { return !hidden() && (!level().isClientSide || localOwner.test(this)); }
    @Override public boolean isAffectedByPotions() { return false; }
    @Override public boolean canBeAffected(MobEffectInstance e) { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public void checkDespawn() {}
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean requiresCustomPersistence() { return true; }
    @Override public boolean wantsToPickUp(ItemStack s) { return false; }
    @Override public boolean shouldShowName() { return !hidden() && super.shouldShowName(); }
    @Override protected float getSoundVolume() { return 0.3f; }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        boolean client = level().isClientSide;
        UUID o = ownerId();
        if (o == null || !o.equals(p.getUUID())) {
            // someone else's shadow: it only looks back at them (and their name tags do nothing)
            if (!client && brain != null) brain.onStranger(p);
            return InteractionResult.sidedSuccess(client);
        }
        if (p.getItemInHand(hand).is(Items.NAME_TAG)) return InteractionResult.PASS;
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (client) ShadowPet.openMenu.accept(this);
        return InteractionResult.sidedSuccess(client);
    }

    // ------------------------------------------------------------------ client

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (level().isClientSide && D_SEQ.equals(key)) {
            cPrev = cAnim;
            cPrevStart = cStart;
            cAnim = Anim.byId(entityData.get(D_ANIM));
            cStart = tickCount;
            cSwitch = tickCount;
        }
    }

    public Anim clientAnim() { return cAnim; }
    public Anim clientPrevAnim() { return cPrev; }

    public float animTime(float pt) { return tickCount - cStart + pt; }

    /** how much of the current animation shows: eases in, and out again at the end of a timed one */
    public float animWeight(float pt) {
        if (cAnim == Anim.NONE) return 0f;
        float t = animTime(pt);
        float w = Math.min(1f, t / 6f);
        if (cAnim.duration > 0) w = Math.min(w, (cAnim.duration - t) / 6f);
        return Math.max(0f, Math.min(1f, w));
    }

    /** the previous animation fades out over a few ticks after it was replaced (if it was cut short) */
    public float prevWeight(float pt) {
        if (cPrev == Anim.NONE) return 0f;
        int ran = cSwitch - cPrevStart;
        if (cPrev.duration > 0 && ran >= cPrev.duration - 1) return 0f;
        float since = tickCount - cSwitch + pt;
        float base = cPrev.duration > 0 ? Math.min(1f, Math.min(ran / 6f, (cPrev.duration - ran) / 6f)) : Math.min(1f, ran / 6f);
        return Math.max(0f, base * (1f - since / 6f));
    }

    public float prevTime() { return cSwitch - cPrevStart; }

    private int partCount(int all) {
        ShadowConfig.Particles p = ShadowConfig.PARTICLES.get();
        return p == ShadowConfig.Particles.ALL ? all : p == ShadowConfig.Particles.REDUCED ? Math.max(1, all / 3) : 0;
    }

    private void clientTick() {
        if (isInvisible()) return;
        if (tickCount == 1 && cAnim == Anim.RISE) burst(ParticleTypes.LARGE_SMOKE, partCount(12), 0.3, 0.02);
        ShadowConfig.Particles lvl = ShadowConfig.PARTICLES.get();
        if (lvl == ShadowConfig.Particles.NONE) return;
        int every = lvl == ShadowConfig.Particles.ALL ? 1 : 3;
        var r = getRandom();
        double hs = getDeltaMovement().horizontalDistanceSqr();
        // wisps rising from where it touches the ground
        if (tickCount % (7 * every) == 0 || hs > 0.004 && tickCount % (3 * every) == 0)
            level().addParticle(ParticleTypes.SMOKE, getX() + (r.nextDouble() - 0.5) * 0.5, getY() + 0.05, getZ() + (r.nextDouble() - 0.5) * 0.5, 0, 0.015, 0);
        int st = stage();
        if (st >= 2 && tickCount % (23 * every) == 0)
            level().addParticle(ParticleTypes.REVERSE_PORTAL, getX() + (r.nextDouble() - 0.5) * 0.6, getY() + 0.4 + r.nextDouble() * 1.2, getZ() + (r.nextDouble() - 0.5) * 0.6, 0, 0.01, 0);
        if (st >= 3 && tickCount % (17 * every) == 0)
            level().addParticle(new DustParticleOptions(new Vector3f(1.0f, 0.78f, 0.3f), 0.7f), getX() + (r.nextDouble() - 0.5) * 0.9, getY() + 1.3 + r.nextDouble() * 0.7, getZ() + (r.nextDouble() - 0.5) * 0.9, 0, 0.02, 0);
        if (flag(F_DARK) && tickCount % (31 * every) == 0)
            level().addParticle(ParticleTypes.SOUL, getX() + (r.nextDouble() - 0.5) * 0.5, getY() + 0.2, getZ() + (r.nextDouble() - 0.5) * 0.5, 0, 0.03, 0);
        if (flag(F_STORM) && tickCount % (19 * every) == 0)
            level().addParticle(ParticleTypes.ELECTRIC_SPARK, getX() + (r.nextDouble() - 0.5) * 0.7, getY() + 1.6 + r.nextDouble() * 0.3, getZ() + (r.nextDouble() - 0.5) * 0.7, 0, 0.05, 0);
    }

    private void burst(ParticleOptions p, int n, double spread, double speed) {
        var r = getRandom();
        for (int i = 0; i < n; i++)
            level().addParticle(p, getX() + (r.nextDouble() - 0.5) * spread * 2, getY() + r.nextDouble() * 1.8, getZ() + (r.nextDouble() - 0.5) * spread * 2,
                    (r.nextDouble() - 0.5) * speed, r.nextDouble() * speed, (r.nextDouble() - 0.5) * speed);
    }

    private void line(ParticleOptions p, Vec3 a, Vec3 b, int n) {
        for (int i = 0; i <= n; i++) {
            Vec3 v = a.lerp(b, i / (double) Math.max(1, n));
            level().addParticle(p, v.x, v.y, v.z, 0, 0.01, 0);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id < EV_VANISH || id > EV_MARK) { super.handleEntityEvent(id); return; }
        Vec3 pt = Vec3.atCenterOf(pointPos());
        Vec3 chest = position().add(0, 1.2, 0);
        switch (id) {
            case EV_VANISH -> { burst(ParticleTypes.LARGE_SMOKE, partCount(16), 0.3, 0.03); burst(ParticleTypes.REVERSE_PORTAL, partCount(10), 0.3, 0.1); }
            case EV_APPEAR -> { burst(ParticleTypes.SMOKE, partCount(18), 0.35, 0.05); burst(ParticleTypes.REVERSE_PORTAL, partCount(8), 0.3, 0.1); }
            case EV_EVOLVE -> {
                int n = Math.max(12, partCount(60));
                for (int i = 0; i < n; i++) {
                    double a = i * Math.PI * 2 / n;
                    level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 1.0, getZ(), Math.cos(a) * 0.25, 0.05, Math.sin(a) * 0.25);
                }
                burst(ParticleTypes.END_ROD, Math.max(6, partCount(30)), 0.5, 0.15);
            }
            case EV_ALERT -> burst(ParticleTypes.SCULK_CHARGE_POP, partCount(6), 0.25, 0.02);
            case EV_GRIP -> { line(ParticleTypes.SQUID_INK, chest, pt.add(0, 0.5, 0), partCount(10)); burst(ParticleTypes.SMOKE, partCount(6), 0.3, 0.02); }
            case EV_RESCUE -> {
                int n = Math.max(10, partCount(48));
                for (int i = 0; i < n; i++) {
                    double a = i * Math.PI * 2 / n;
                    level().addParticle(ParticleTypes.REVERSE_PORTAL, getX() + Math.cos(a) * 1.2, getY() + 0.2, getZ() + Math.sin(a) * 1.2, 0, 0.15, 0);
                }
                burst(ParticleTypes.SOUL, Math.max(4, partCount(14)), 0.6, 0.05);
            }
            case EV_FOUND -> { for (int i = 0; i < Math.max(3, partCount(10)); i++) level().addParticle(ParticleTypes.END_ROD, pt.x, pt.y + 0.3 + i * 0.12, pt.z, 0, 0.02, 0); }
            case EV_DODGE -> burst(ParticleTypes.SMOKE, partCount(10), 0.3, 0.04);
            case EV_FLINCH -> burst(ParticleTypes.SMOKE, partCount(5), 0.25, 0.03);
            case EV_MARK -> line(ParticleTypes.REVERSE_PORTAL, chest, pt.add(0, 0.6, 0), Math.max(4, partCount(14)));
            default -> { }
        }
    }
}
