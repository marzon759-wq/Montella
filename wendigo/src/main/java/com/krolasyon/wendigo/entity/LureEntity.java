package com.krolasyon.wendigo.entity;

import com.krolasyon.wendigo.game.Echoes;
import com.krolasyon.wendigo.registry.ModEntities;
import com.krolasyon.wendigo.registry.ModSounds;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class LureEntity extends Entity {
   private static final EntityDataAccessor<Integer> SHAPE = SynchedEntityData.defineId(LureEntity.class, EntityDataSerializers.INT);
   private UUID stalker;
   private UUID watcher;
   private boolean touched;
   private LivingEntity puppet;

   public LureEntity(EntityType<? extends LureEntity> type, Level l) {
      super(type, l);
   }

   protected void defineSynchedData() {
      this.entityData.define(SHAPE, 0);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }

   public boolean isPickable() {
      return true;
   }

   public boolean hurt(DamageSource s, float damage) {
      if (s.getEntity() instanceof Player p && !p.isSpectator()) {
         this.touched = true;
         return true;
      }

      return false;
   }

   public InteractionResult interact(Player p, InteractionHand hand) {
      if (!p.isSpectator()) {
         this.touched = true;
      }

      return InteractionResult.sidedSuccess(this.level().isClientSide);
   }

   public boolean disturbed() {
      return this.touched;
   }

   public int shape() {
      return (Integer)this.entityData.get(SHAPE);
   }

   public LivingEntity modelAnimal() {
      EntityType<?> type = switch (this.shape()) {
         case 1 -> EntityType.COW;
         case 2 -> EntityType.PIG;
         default -> EntityType.SHEEP;
      };
      if (this.puppet == null || this.puppet.getType() != type) {
         this.puppet = (LivingEntity)type.create(this.level());
      }

      return this.puppet;
   }

   static LureEntity place(ServerLevel l, WendigoEntity w, ServerPlayer p, Vec3 where, int kind) {
      LureEntity b = (LureEntity)((EntityType)ModEntities.LURE.get()).create(l);
      if (b == null) {
         return null;
      } else {
         b.stalker = w.getUUID();
         b.watcher = p.getUUID();
         b.entityData.set(SHAPE, kind);
         b.moveTo(where.x, where.y, where.z, heading(where, p.position()), 0.0F);
         if (l.noCollision(b) && l.addFreshEntity(b)) {
            b.cry(l, false);
            return b;
         } else {
            return null;
         }
      }
   }

   private static float heading(Vec3 a, Vec3 b) {
      return (float)Math.toDegrees(Math.atan2(a.x - b.x, b.z - a.z));
   }

   void cry(ServerLevel l, boolean twisted) {
      SoundEvent call = switch (this.shape()) {
         case 1 -> twisted ? SoundEvents.COW_HURT : SoundEvents.COW_AMBIENT;
         case 2 -> twisted ? SoundEvents.PIG_HURT : SoundEvents.PIG_AMBIENT;
         default -> twisted ? SoundEvents.SHEEP_HURT : SoundEvents.SHEEP_AMBIENT;
      };
      Echoes.emit(l, this.position().add(0.0, 0.85, 0.0), call, 1.48F, twisted ? 0.73F : 0.96F);
   }

   void shatter(ServerLevel l, boolean loud) {
      if (!this.isRemoved()) {
         if (loud) {
            this.cry(l, true);
            Echoes.emit(l, this.position(), ModSounds.get("crack"), 1.2F, 0.72F);
            l.sendParticles(
               new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()),
               this.getX(),
               this.getY() + 0.8,
               this.getZ(),
               32,
               0.29,
               0.32,
               0.29,
               0.18
            );
         }

         l.sendParticles(ParticleTypes.ASH, this.getX(), this.getY() + 0.7, this.getZ(), 18, 0.28, 0.45, 0.28, 0.03);
         l.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.7, this.getZ(), 17, 0.26, 0.34, 0.26, 0.01);
         this.discard();
      }
   }

   public void tick() {
      super.tick();
      if (this.level() instanceof ServerLevel l) {
         if (this.stalker != null
            && this.watcher != null
            && this.tickCount <= 430
            && l.getEntity(this.stalker) instanceof WendigoEntity w
            && w.isAlive()
            && w.ownsLure(this)
            && l.getPlayerByUUID(this.watcher) instanceof ServerPlayer p
            && p.isAlive()
            && l.noCollision(this, this.getBoundingBox().move(0.0, 0.01, 0.0))
            && !l.noCollision(this, this.getBoundingBox().move(0.0, -0.22, 0.0))) {
            if (this.tickCount % 5 == 0) {
               this.setYRot(heading(this.position(), p.position()));
            }

            if (this.tickCount == 58 || this.tickCount == 148 || this.tickCount == 252) {
               this.cry(l, this.tickCount >= 148);
            }

            if (this.tickCount % 38 == 0 && p.distanceToSqr(this) < 100.0) {
               l.sendParticles(ParticleTypes.FALLING_DRIPSTONE_WATER, this.getX(), this.getY() + 0.78, this.getZ(), 2, 0.04, 0.02, 0.04, 0.0);
            }
         } else {
            this.shatter(l, false);
         }
      }
   }
}
