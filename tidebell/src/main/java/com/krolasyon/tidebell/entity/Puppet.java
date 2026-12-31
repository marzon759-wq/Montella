package com.krolasyon.tidebell.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Anyone on stage: a rig (which model) and an animation, both synced. Moved by the story, not by itself. */
public class Puppet extends PathfinderMob {
    private static final EntityDataAccessor<String> RIG = SynchedEntityData.defineId(Puppet.class, EntityDataSerializers.STRING);
    /** "name#n": the number changes every time, so the same animation can be played twice in a row */
    private static final EntityDataAccessor<String> ANIM = SynchedEntityData.defineId(Puppet.class, EntityDataSerializers.STRING);
    private int seq;
    private Vec3 from, to; private int moveT, moveLen;

    public Puppet(EntityType<? extends Puppet> t, Level l) { super(t, l); setPersistenceRequired(); }
    public static AttributeSupplier.Builder attributes() { return createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, .25).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.ATTACK_DAMAGE, 1); }

    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(RIG, "nil"); entityData.define(ANIM, "idle#0"); }
    public String rig() { return entityData.get(RIG); }
    public void rig(String s) { entityData.set(RIG, s); refreshDimensions(); }
    public String animKey() { return entityData.get(ANIM); }
    public void anim(String s) { entityData.set(ANIM, s + "#" + (++seq)); }
    public void face(float yaw) { setYRot(yaw); yRotO = yaw; yBodyRot = yBodyRotO = yaw; yHeadRot = yHeadRotO = yaw; }
    /** walk in a straight line; noPhysics, so the mark must be reachable */
    public void walk(Vec3 dest, int ticks) { from = position(); to = dest; moveT = 0; moveLen = Math.max(1, ticks); Vec3 d = to.subtract(from); if (d.horizontalDistanceSqr() > .01) face((float) Math.toDegrees(Math.atan2(-d.x, d.z))); }

    @Override public void tick() {
        super.tick();
        if (!level().isClientSide && to != null) { double t = ++moveT / (double) moveLen; setPos(from.lerp(to, Math.min(1, t))); if (t >= 1) to = null; }
    }
    protected boolean staged() { return true; }
    @Override protected void registerGoals() {}
    @Override public boolean isNoGravity() { return staged() || super.isNoGravity(); }
    @Override public boolean isPushable() { return !staged(); }
    @Override protected void doPush(Entity e) { if (!staged()) super.doPush(e); }
    @Override public boolean isInvulnerableTo(DamageSource s) { return staged() || super.isInvulnerableTo(s); }
    @Override protected void playStepSound(BlockPos p, BlockState s) {}
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }
}
