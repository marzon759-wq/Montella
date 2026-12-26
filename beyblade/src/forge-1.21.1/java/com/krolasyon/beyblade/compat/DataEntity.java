package com.krolasyon.beyblade.compat;

import com.krolasyon.beyblade.entity.DataDef;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public abstract class DataEntity extends Entity {
    private float stepHeight = 0.0F;

    protected DataEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    protected final void defineSynchedData(Builder b) {
        this.defineData(b::define);
    }

    protected abstract void defineData(DataDef var1);

    protected void setStepHeight(float h) {
        this.stepHeight = h;
    }

    public float maxUpStep() {
        return this.stepHeight;
    }
}
