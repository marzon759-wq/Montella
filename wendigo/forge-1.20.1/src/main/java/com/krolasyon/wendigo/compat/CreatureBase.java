package com.krolasyon.wendigo.compat;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/** GeckoLib and synched data plumbing for the Wendigo (Forge 1.20.1 / GeckoLib 4.4). */
public abstract class CreatureBase extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(CreatureBase.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> ANIM = SynchedEntityData.defineId(CreatureBase.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> GROWTH = SynchedEntityData.defineId(CreatureBase.class, EntityDataSerializers.FLOAT);
    /** who it looks like: "uuid|name|skin|signature", or "" when it is itself */
    private static final EntityDataAccessor<String> DISGUISE = SynchedEntityData.defineId(CreatureBase.class, EntityDataSerializers.STRING);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    protected CreatureBase(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setMaxUpStep(1.1f);
    }

    public static AttributeSupplier.Builder attributes(double health, double speed) {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.FOLLOW_RANGE, 64.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(STATE, 0);
        this.entityData.define(ANIM, "");
        this.entityData.define(GROWTH, 0f);
        this.entityData.define(DISGUISE, "");
    }

    private static final net.minecraft.world.entity.EntityDimensions PLAYER = net.minecraft.world.entity.EntityDimensions.scalable(0.6f, 1.8f);

    public String getDisguise() { return this.entityData.get(DISGUISE); }
    public void setDisguise(String d) { this.entityData.set(DISGUISE, d == null ? "" : d); }
    /** it is wearing someone's shape */
    public boolean isDisguised() { return !getDisguise().isEmpty(); }

    /** how far it has grown on what it has eaten, 0..1 */
    public float getGrowth() { return this.entityData.get(GROWTH); }
    public void setGrowth(float g) { this.entityData.set(GROWTH, g); }
    /** how much bigger than it started: up to half again */
    public float sizeScale() { return 1f + 0.5f * getGrowth(); }

    @Override
    public net.minecraft.world.entity.EntityDimensions getDimensions(net.minecraft.world.entity.Pose p) {
        if (isDisguised()) return PLAYER;
        return super.getDimensions(p).scale(sizeScale());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (GROWTH.equals(key) || DISGUISE.equals(key)) refreshDimensions();
    }

    public int getState() { return this.entityData.get(STATE); }
    public void setState(int s) { this.entityData.set(STATE, s); }

    /** an animation forced on it by a cutscene ("" for none): it wins over the creature's own choice */
    public String getAnim() { return this.entityData.get(ANIM); }
    public void setAnim(String a) { this.entityData.set(ANIM, a == null ? "" : a); }

    /** the creature's name in its animation file: animation.KIND.name */
    public abstract String kind();
    /** the animation that should be playing now */
    public abstract String loopAnim();
    /** one-shot animations that can be fired on top */
    public abstract String[] actionNames();
    /** animations that play once and freeze on their last frame when they are the loop */
    public boolean holds(String anim) { return false; }

    public void playAction(String name) { this.triggerAnim("action", name); }

    /** bones that turn toward what the creature looks at, and how far (0..1) */
    public String[] lookBones() { return new String[0]; }
    public float lookWeight() { return 1f; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar reg) {
        reg.add(new AnimationController<>(this, "move", 6, st -> {
            String a = getAnim().isEmpty() ? loopAnim() : getAnim();
            String full = "animation." + kind() + "." + a;
            return st.setAndContinue(holds(a) ? RawAnimation.begin().thenPlayAndHold(full) : RawAnimation.begin().thenLoop(full));
        }));
        AnimationController<CreatureBase> act = new AnimationController<>(this, "action", 3, st -> PlayState.STOP);
        for (String a : actionNames()) act.triggerableAnim(a, RawAnimation.begin().thenPlay("animation." + kind() + "." + a));
        reg.add(act);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
