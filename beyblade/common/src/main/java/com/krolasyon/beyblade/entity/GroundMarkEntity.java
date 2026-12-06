package com.krolasyon.beyblade.entity;

import com.krolasyon.beyblade.compat.DataEntity;
import com.krolasyon.beyblade.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import javax.annotation.Nullable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A mark left on the ground outside a stadium by a clash or a special move: cracks, a crater, scorched or sandy ground.
 * Only a picture lying on the ground: the blocks underneath are never changed. It fades away after a while and is
 * not saved with the world.
 */
public class GroundMarkEntity extends DataEntity {
   private static final EntityDataAccessor<Integer> DATA_TYPE = SynchedEntityData.defineId(GroundMarkEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> DATA_R = SynchedEntityData.defineId(GroundMarkEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(GroundMarkEntity.class, EntityDataSerializers.INT);

   public GroundMarkEntity(EntityType<? extends GroundMarkEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
      this.blocksBuilding = false;
      this.setNoGravity(true);
   }

   @Override
   protected void defineData(DataDef d) {
      d.define(DATA_TYPE, ArenaZones.CRACKS);
      d.define(DATA_R, 1.0F);
      d.define(DATA_LIFE, 600);
   }

   public int markType() {
      return this.entityData.get(DATA_TYPE);
   }

   public float radius() {
      return this.entityData.get(DATA_R);
   }

   public int life() {
      return this.entityData.get(DATA_LIFE);
   }

   /** 0..1: grows in, wears away at the end. */
   public float strength(float partial) {
      float age = this.tickCount + partial;
      float in = Math.min(1.0F, age / 6.0F);
      float out = Math.min(1.0F, Math.max(0.0F, (this.life() - age) / 80.0F));
      return in * out;
   }

   @Override
   public void tick() {
      super.tick();
      if (!this.level().isClientSide() && this.tickCount > this.life()) {
         this.discard();
      }
   }

   // ------------------------------------------------------------------ making marks
   /**
    * A clash or a move marks the ground at {@code at}: inside a stadium's bowl the stadium floor changes as before
    * ({@link ArenaZones}); anywhere else a mark is laid on the ground, and stones and earth fly up, but no block is
    * touched.
    */
   public static void mark(ServerLevel l, Vec3 at, int type, double r, int life, @Nullable Entity owner) {
      StadiumEntity st = stadiumAt(l, at);
      if (st != null) {
         st.addZone(type, at.x, at.z, r, life, owner);
         return;
      }
      markGround(l, at, type, r, life);
   }

   /** Only outside a stadium (a clash in the bowl does not change the floor). */
   public static void markOutside(ServerLevel l, Vec3 at, int type, double r, int life) {
      if (stadiumAt(l, at) == null) {
         markGround(l, at, type, r, life);
      }
   }

   @Nullable
   public static StadiumEntity stadiumAt(ServerLevel l, Vec3 at) {
      for (StadiumEntity st : l.getEntitiesOfClass(StadiumEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(14.0, 6.0, 14.0))) {
         double dx = at.x - st.getX();
         double dz = at.z - st.getZ();
         if (dx * dx + dz * dz <= StadiumEntity.WALL_OUT * StadiumEntity.WALL_OUT && Math.abs(at.y - st.getY()) < 5.0) {
            return st;
         }
      }
      return null;
   }

   private static void markGround(ServerLevel l, Vec3 at, int type, double r, int life) {
      BlockPos g = groundBelow(l, at);
      if (g == null) {
         return;
      }
      double y = g.getY() + 1.0;
      // the same kind of mark already lies here: let it be (a long move would pile up hundreds)
      for (GroundMarkEntity m : l.getEntitiesOfClass(GroundMarkEntity.class, new net.minecraft.world.phys.AABB(at.x, y, at.z, at.x, y, at.z).inflate(r * 0.7 + 0.2, 1.5, r * 0.7 + 0.2))) {
         if (m.markType() == type && m.radius() >= r * 0.8 && m.life() - m.tickCount > 100) {
            return;
         }
      }
      GroundMarkEntity m = new GroundMarkEntity(ModEntities.GROUND_MARK.get(), l);
      m.setPos(at.x, y, at.z);
      m.setYRot(l.random.nextFloat() * 360.0F);
      m.entityData.set(DATA_TYPE, type);
      m.entityData.set(DATA_R, (float)r);
      m.entityData.set(DATA_LIFE, life);
      l.addFreshEntity(m);
      // stones and earth thrown up, as if the ground had broken
      BlockState s = l.getBlockState(g);
      if (!s.isAir()) {
         int n = (int)Math.min(80, 10 + r * (type == ArenaZones.CRATER ? 26 : 12));
         Px.send(l, new BlockParticleOption(ParticleTypes.BLOCK, s), at.x, y + 0.2, at.z, n, r * 0.4, 0.15, r * 0.4, type == ArenaZones.CRATER ? 0.5 : 0.25);
      }
   }

   private static BlockPos groundBelow(ServerLevel l, Vec3 at) {
      BlockPos p = BlockPos.containing(at.x, at.y + 0.5, at.z);
      for (int i = 0; i < 5; i++) {
         BlockState s = l.getBlockState(p);
         if (!s.isAir() && s.isSolidRender(l, p)) {
            return p;
         }
         p = p.below();
      }
      return null;
   }

   // ------------------------------------------------------------------ a picture only
   @Override
   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   @Override
   public boolean isPickable() {
      return false;
   }

   @Override
   public boolean isPushable() {
      return false;
   }

   @Override
   public boolean shouldBeSaved() {
      return false;
   }

   @Override
   public boolean shouldRenderAtSqrDistance(double d) {
      return d < 9216.0;
   }

   @Override
   protected void readAdditionalSaveData(CompoundTag tag) {
   }

   @Override
   protected void addAdditionalSaveData(CompoundTag tag) {
   }
}
