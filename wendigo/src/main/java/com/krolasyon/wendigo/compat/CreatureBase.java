package com.krolasyon.wendigo.compat;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public abstract class CreatureBase extends PathfinderMob implements GeoEntity {
   private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(CreatureBase.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<String> ANIM = SynchedEntityData.defineId(CreatureBase.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   protected CreatureBase(EntityType<? extends PathfinderMob> type, Level level) {
      super(type, level);
   }

   public static Builder attributes(double health, double speed) {
      return Mob.createMobAttributes()
         .add(Attributes.MAX_HEALTH, health)
         .add(Attributes.MOVEMENT_SPEED, speed)
         .add(Attributes.FOLLOW_RANGE, 64.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(STATE, 0);
      this.entityData.define(ANIM, "");
   }

   public int getState() {
      return (Integer)this.entityData.get(STATE);
   }

   public void setState(int s) {
      this.entityData.set(STATE, s);
   }

   public String getAnim() {
      return (String)this.entityData.get(ANIM);
   }

   public void setAnim(String a) {
      this.entityData.set(ANIM, a == null ? "" : a);
   }

   public abstract String kind();

   public abstract String loopAnim();

   public abstract String[] actionNames();

   public boolean holds(String anim) {
      return false;
   }

   public void playAction(String name) {
      this.triggerAnim("action", name);
   }

   public String[] lookBones() {
      return new String[0];
   }

   public float lookWeight() {
      return 1.0F;
   }

   protected double strideRate(String clip) {
      return 1.0;
   }

   public void registerControllers(ControllerRegistrar reg) {
      reg.add(new AnimationController[]{new AnimationController(this, "move", 4, st -> {
         String ax = this.isDeadOrDying() ? "death" : (this.getAnim().isEmpty() ? this.loopAnim() : this.getAnim());
         String full = "animation." + this.kind() + "." + ax;
         st.getController().setAnimationSpeed(this.strideRate(ax));
         return st.setAndContinue(this.holds(ax) ? RawAnimation.begin().thenPlayAndHold(full) : RawAnimation.begin().thenLoop(full));
      })});
      AnimationController<CreatureBase> act = new AnimationController(this, "action", 1, st -> PlayState.STOP);

      for (String a : this.actionNames()) {
         act.triggerableAnim(a, RawAnimation.begin().thenPlay("animation." + this.kind() + "." + a));
      }

      reg.add(new AnimationController[]{act});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
