package com.krolasyon.nightdebt.compat;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** An entity with two whole numbers kept in step between server and client (Forge 1.20.1). */
public abstract class SyncedEntity extends Entity {
    private static final EntityDataAccessor<Integer> A = SynchedEntityData.defineId(SyncedEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> B = SynchedEntityData.defineId(SyncedEntity.class, EntityDataSerializers.INT);

    protected SyncedEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(A, 0);
        this.entityData.define(B, 0);
    }

    public int a() { return this.entityData.get(A); }
    public void a(int v) { this.entityData.set(A, v); }
    public int b() { return this.entityData.get(B); }
    public void b(int v) { this.entityData.set(B, v); }
}
