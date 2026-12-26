package com.krolasyon.beyblade.entity;

import com.krolasyon.beyblade.compat.DataEntity;
import com.krolasyon.beyblade.registry.ModEntities;
import javax.annotation.Nullable;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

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
        d.define(DATA_TYPE, 4);
        d.define(DATA_R, 1.0F);
        d.define(DATA_LIFE, 600);
    }

    public int markType() {
        return (Integer)this.entityData.get(DATA_TYPE);
    }

    public float radius() {
        return (Float)this.entityData.get(DATA_R);
    }

    public int life() {
        return (Integer)this.entityData.get(DATA_LIFE);
    }

    public float strength(float partial) {
        float age = (float)this.tickCount + partial;
        float in = Math.min(1.0F, age / 6.0F);
        float out = Math.min(1.0F, Math.max(0.0F, ((float)this.life() - age) / 80.0F));
        return in * out;
    }

    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.tickCount > this.life()) {
            this.discard();
        }
    }

    public static void mark(ServerLevel l, Vec3 at, int type, double r, int life, @Nullable Entity owner) {
        StadiumEntity st = stadiumAt(l, at);
        if (st != null) {
            st.addZone(type, at.x, at.z, r, life, owner);
        } else {
            markGround(l, at, type, r, life);
        }
    }

    public static void markOutside(ServerLevel l, Vec3 at, int type, double r, int life) {
        if (stadiumAt(l, at) == null) {
            markGround(l, at, type, r, life);
        }
    }

    @Nullable
    public static StadiumEntity stadiumAt(ServerLevel l, Vec3 at) {
        for (StadiumEntity st : l.getEntitiesOfClass(StadiumEntity.class, new AABB(at, at).inflate(14.0, 6.0, 14.0))) {
            double dx = at.x - st.getX();
            double dz = at.z - st.getZ();
            if (dx * dx + dz * dz <= 132.25 && Math.abs(at.y - st.getY()) < 5.0) {
                return st;
            }
        }

        return null;
    }

    private static void markGround(ServerLevel l, Vec3 at, int type, double r, int life) {
        BlockPos g = groundBelow(l, at);
        if (g != null) {
            double y = (double)g.getY() + 1.0;

            for (GroundMarkEntity m : l.getEntitiesOfClass(
                GroundMarkEntity.class, new AABB(at.x, y, at.z, at.x, y, at.z).inflate(r * 0.7 + 0.2, 1.5, r * 0.7 + 0.2)
            )) {
                if (m.markType() == type && (double)m.radius() >= r * 0.8 && m.life() - m.tickCount > 100) {
                    return;
                }
            }

            GroundMarkEntity mx = new GroundMarkEntity((EntityType<? extends GroundMarkEntity>)ModEntities.GROUND_MARK.get(), l);
            mx.setPos(at.x, y, at.z);
            mx.setYRot(l.random.nextFloat() * 360.0F);
            mx.entityData.set(DATA_TYPE, type);
            mx.entityData.set(DATA_R, (float)r);
            mx.entityData.set(DATA_LIFE, life);
            l.addFreshEntity(mx);
            BlockState s = l.getBlockState(g);
            if (!s.isAir()) {
                int n = (int)Math.min(80.0, 10.0 + r * (double)(type == 3 ? 26 : 12));
                Px.send(l, new BlockParticleOption(ParticleTypes.BLOCK, s), at.x, y + 0.2, at.z, n, r * 0.4, 0.15, r * 0.4, type == 3 ? 0.5 : 0.25);
            }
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

    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    public boolean isPickable() {
        return false;
    }

    public boolean isPushable() {
        return false;
    }

    public boolean shouldBeSaved() {
        return false;
    }

    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 9216.0;
    }

    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
