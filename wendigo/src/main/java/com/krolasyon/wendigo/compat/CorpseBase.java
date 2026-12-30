package com.krolasyon.wendigo.compat;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public abstract class CorpseBase extends Entity {
   private static final EntityDataAccessor<String> KIND = SynchedEntityData.defineId(CorpseBase.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<String> OWNER = SynchedEntityData.defineId(CorpseBase.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Float> EATEN = SynchedEntityData.defineId(CorpseBase.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Boolean> FEEDING = SynchedEntityData.defineId(CorpseBase.class, EntityDataSerializers.BOOLEAN);

   protected CorpseBase(EntityType<?> type, Level level) {
      super(type, level);
   }

   protected void defineSynchedData() {
      this.entityData.define(KIND, "");
      this.entityData.define(OWNER, "");
      this.entityData.define(EATEN, 0.0F);
      this.entityData.define(FEEDING, false);
   }

   public String getKind() {
      return (String)this.entityData.get(KIND);
   }

   public void setKind(String k) {
      this.entityData.set(KIND, k);
   }

   public String getOwner() {
      return (String)this.entityData.get(OWNER);
   }

   public void setOwner(String o) {
      this.entityData.set(OWNER, o);
   }

   public float getEaten() {
      return (Float)this.entityData.get(EATEN);
   }

   public void setEaten(float e) {
      this.entityData.set(EATEN, Math.max(0.0F, Math.min(1.0F, e)));
   }

   public boolean isFeeding() {
      return (Boolean)this.entityData.get(FEEDING);
   }

   public void setFeeding(boolean f) {
      this.entityData.set(FEEDING, f);
   }
}
