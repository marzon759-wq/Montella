package com.krolasyon.wendigo.entity;

import com.krolasyon.wendigo.game.Echoes;
import com.krolasyon.wendigo.game.Senses;
import com.krolasyon.wendigo.registry.ModEntities;
import com.krolasyon.wendigo.registry.ModSounds;
import java.util.UUID;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class LureEntity extends Entity {
   private static final EntityDataAccessor<Integer> SHAPE = SynchedEntityData.defineId(LureEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> ODD = SynchedEntityData.defineId(LureEntity.class, EntityDataSerializers.INT);
   /** what is wrong with it for a moment */
   public static final int PLAIN = 0;
   public static final int STARE = 1;
   public static final int FROZEN = 2;
   public static final int SLOW_TURN = 3;
   public static final int EYES = 4;
   public static final int TILT = 5;
   public static final int GRAZE = 6;
   /** how it ends when somebody comes close */
   public static final int SPRING = 0;
   public static final int GONE = 1;
   public static final int BEHIND = 2;
   public static final int DEEPER = 3;
   private int fate;
   private int oddUntil;
   private int nextOdd = 50;
   private Vec3 lead;
   private Vec3 walk;
   private int rests;
   private int wary;
   private double closest = 1.0E9;
   private int steps;
   private double tx;
   private double ty;
   private double tz;
   private float tyaw;
   private UUID stalker;
   private UUID watcher;
   private boolean touched;
   private LivingEntity puppet;

   public LureEntity(EntityType<? extends LureEntity> type, Level l) {
      super(type, l);
   }

   protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b) {
      b.define(SHAPE, 0);
      b.define(ODD, 0);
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

   public int odd() {
      return this.entityData.get(ODD);
   }

   int fate() {
      return this.fate;
   }

   void fate(int f) {
      this.fate = f;
   }

   /** somebody has looked at it for a while and is backing away */
   boolean seenThrough() {
      return this.wary > 90;
   }

   public void lerpTo(double x, double y, double z, float yaw, float pitch, int n) {
      this.tx = x;
      this.ty = y;
      this.tz = z;
      this.tyaw = yaw;
      this.steps = 3;
   }

   public float maxUpStep() {
      return 1.0F;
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
         Vec3 to = w.position().subtract(where).multiply(1.0, 0.0, 1.0);
         Vec3 from = where.subtract(p.position()).multiply(1.0, 0.0, 1.0);
         // away from the player and towards whoever sent it
         b.lead = to.lengthSqr() < 1.0 ? from.normalize() : to.normalize().scale(0.6).add(from.normalize()).normalize();
         b.fate = l.random.nextInt(10) < 5 ? SPRING : 1 + l.random.nextInt(3);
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
      if (this.level().isClientSide && this.steps > 0) {
         double k = 1.0 / this.steps--;
         this.setPos(this.getX() + (this.tx - this.getX()) * k, this.getY() + (this.ty - this.getY()) * k, this.getZ() + (this.tz - this.getZ()) * k);
         this.setYRot(this.getYRot() + net.minecraft.util.Mth.wrapDegrees(this.tyaw - this.getYRot()) * (float)k);
      }

      if (this.level() instanceof ServerLevel l) {
         if (this.stalker != null
            && this.watcher != null
            && this.tickCount <= 430
            && l.getEntity(this.stalker) instanceof WendigoEntity w
            && w.isAlive()
            && w.ownsLure(this)
            && l.getPlayerByUUID(this.watcher) instanceof ServerPlayer p
            && p.isAlive()
) {
            this.live(l, p);
            if (this.tickCount % 38 == 0 && p.distanceToSqr(this) < 100.0) {
               l.sendParticles(ParticleTypes.FALLING_DRIPSTONE_WATER, this.getX(), this.getY() + 0.78, this.getZ(), 2, 0.04, 0.02, 0.04, 0.0);
            }
         } else {
            this.shatter(l, false);
         }
      }
   }

   /** almost an animal */
   private void live(ServerLevel l, ServerPlayer p) {
      double d = p.distanceTo(this);
      boolean watched = Senses.inSight(p, this.position().add(0.0, 0.7, 0.0)) && p.getViewVector(1.0F).dot(this.position().subtract(p.position()).normalize()) > 0.8;
      this.closest = Math.min(this.closest, d);
      this.wary = watched && (d > this.closest + 3.0 || p.isBlocking() || p.isUsingItem()) ? this.wary + 1 : Math.max(0, this.wary - 1);
      int odd = this.odd();
      if (odd != PLAIN && this.tickCount >= this.oddUntil) {
         this.entityData.set(ODD, PLAIN);
         this.nextOdd = this.tickCount + 45 + this.random.nextInt(90);
         odd = PLAIN;
      } else if (odd == PLAIN && this.tickCount >= this.nextOdd) {
         // mostly nothing at all; the longer it lasts, the more it slips
         int slip = this.tickCount < 110 ? 5 : 2;
         odd = this.random.nextInt(slip) > 0 ? GRAZE : 1 + this.random.nextInt(5);
         if (odd == EYES && (!watched || d > 22.0)) {
            odd = STARE;
         }

         this.entityData.set(ODD, odd);
         this.oddUntil = this.tickCount + switch (odd) {
            case EYES -> 7;
            case STARE -> 90 + this.random.nextInt(80);
            case FROZEN -> 60 + this.random.nextInt(60);
            case SLOW_TURN -> 70;
            case TILT -> 40;
            default -> 50 + this.random.nextInt(50);
         };
         if (odd == SLOW_TURN || odd == TILT) {
            Echoes.emit(l, this.position().add(0.0, 0.8, 0.0), ModSounds.get("crack"), 0.35F, 0.7F);
         }
      }

      boolean still = odd == STARE || odd == FROZEN || odd == SLOW_TURN || odd == TILT;
      if (this.walk == null && !still && --this.rests <= 0) {
         // followed, it goes a little deeper into the forest and waits
         boolean followed = d < 10.0 && d > 4.5;
         Vec3 dir = followed && this.lead != null ? this.lead : Vec3.directionFromRotation(0.0F, this.random.nextFloat() * 360.0F).scale(0.6);
         Vec3 to = this.position().add(dir.scale(followed ? 5.0 : 2.5)).add(this.random.nextGaussian() * 0.6, 0.0, this.random.nextGaussian() * 0.6);
         this.walk = to;
         this.rests = followed ? 24 + this.random.nextInt(30) : 60 + this.random.nextInt(90);
      }

      Vec3 v = Vec3.ZERO;
      if (this.walk != null) {
         Vec3 to = this.walk.subtract(this.position()).multiply(1.0, 0.0, 1.0);
         if (still || to.length() < 0.4 || this.horizontalCollision || this.edge(l, to.normalize())) {
            this.walk = null;
         } else {
            v = to.normalize().scale(0.068);
            this.setYRot(net.minecraft.util.Mth.approachDegrees(this.getYRot(), heading(this.position(), this.walk), 9.0F));
            if (this.tickCount % 9 == 0) {
               BlockState under = l.getBlockState(this.blockPosition().below());
               this.playSound(under.getSoundType().getStepSound(), 0.13F, 1.05F);
            }
         }
      } else if (odd == STARE && d < 24.0) {
         this.setYRot(net.minecraft.util.Mth.approachDegrees(this.getYRot(), heading(this.position(), p.position()), 1.6F));
      }

      double fall = this.onGround() ? -0.08 : Math.max(-1.0, this.getDeltaMovement().y - 0.08);
      this.setDeltaMovement(v.x, fall, v.z);
      this.move(net.minecraft.world.entity.MoverType.SELF, this.getDeltaMovement());
      if (this.tickCount == 58 || this.tickCount == 148 || this.tickCount == 252 || this.tickCount == 360) {
         // the later calls come out wrong, or out of the wrong animal
         if (this.tickCount > 200 && this.random.nextInt(3) == 0) {
            Echoes.emit(l, this.position().add(0.0, 0.85, 0.0), ModSounds.get("throat"), 0.7F, 1.25F);
         } else {
            this.cry(l, this.tickCount >= 148 && this.random.nextInt(3) > 0);
         }
      }
   }

   /** no cliffs, no water, no fire */
   private boolean edge(ServerLevel l, Vec3 dir) {
      BlockPos n = BlockPos.containing(this.position().add(dir.scale(0.8)));
      return l.getBlockState(n.below()).getCollisionShape(l, n.below()).isEmpty() && l.getBlockState(n.below(2)).getCollisionShape(l, n.below(2)).isEmpty()
         || !l.getFluidState(n).isEmpty()
         || Senses.isFire(l.getBlockState(n))
         || Senses.isFire(l.getBlockState(n.below()));
   }

   /** simply not there any more */
   void fade(ServerLevel l) {
      if (!this.isRemoved()) {
         l.sendParticles(ParticleTypes.ASH, this.getX(), this.getY() + 0.7, this.getZ(), 26, 0.3, 0.45, 0.3, 0.02);
         this.discard();
      }
   }
}
