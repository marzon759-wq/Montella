package com.krolasyon.wendigo.compat;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Synched data plumbing for what is left of the Wendigo's kills (Forge 1.20.1). */
public abstract class CorpseBase extends Entity {
    private static final EntityDataAccessor<String> KIND = SynchedEntityData.defineId(CorpseBase.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> OWNER = SynchedEntityData.defineId(CorpseBase.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> EATEN = SynchedEntityData.defineId(CorpseBase.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> FEEDING = SynchedEntityData.defineId(CorpseBase.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> HANG = SynchedEntityData.defineId(CorpseBase.class, EntityDataSerializers.INT);

    protected CorpseBase(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(KIND, "");
        this.entityData.define(OWNER, "");
        this.entityData.define(EATEN, 0f);
        this.entityData.define(FEEDING, false);
        this.entityData.define(HANG, 0);
    }

    /** the entity type it was ("minecraft:cow"), or "player" */
    public String getKind() { return this.entityData.get(KIND); }
    public void setKind(String k) { this.entityData.set(KIND, k); }
    /** for a person: "uuid|name" */
    public String getOwner() { return this.entityData.get(OWNER); }
    public void setOwner(String o) { this.entityData.set(OWNER, o); }
    /** 0 whole .. 1 nothing but bones */
    public float getEaten() { return this.entityData.get(EATEN); }
    public void setEaten(float e) { this.entityData.set(EATEN, Math.max(0f, Math.min(1f, e))); }
    /** something is at it right now */
    public boolean isFeeding() { return this.entityData.get(FEEDING); }
    public void setFeeding(boolean f) { this.entityData.set(FEEDING, f); }
    /** hung from a branch by this many blocks of gut (0: on the ground) */
    public int getHang() { return this.entityData.get(HANG); }
    public void setHang(int h) { this.entityData.set(HANG, Math.max(0, h)); }
}
