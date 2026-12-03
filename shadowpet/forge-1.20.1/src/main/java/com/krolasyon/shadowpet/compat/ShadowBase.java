package com.krolasyon.shadowpet.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.UUID;

/** The shadow's body: a pathfinding mob with the values the client needs to draw it (Forge 1.20.1). */
public abstract class ShadowBase extends PathfinderMob {
    public static final EntityDataAccessor<Integer> D_STAGE = SynchedEntityData.defineId(ShadowBase.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Integer> D_PERS = SynchedEntityData.defineId(ShadowBase.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Integer> D_MODE = SynchedEntityData.defineId(ShadowBase.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Integer> D_ANIM = SynchedEntityData.defineId(ShadowBase.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Integer> D_SEQ = SynchedEntityData.defineId(ShadowBase.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Integer> D_FLAGS = SynchedEntityData.defineId(ShadowBase.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Optional<UUID>> D_OWNER = SynchedEntityData.defineId(ShadowBase.class, EntityDataSerializers.OPTIONAL_UUID);
    public static final EntityDataAccessor<BlockPos> D_POINT = SynchedEntityData.defineId(ShadowBase.class, EntityDataSerializers.BLOCK_POS);

    protected ShadowBase(EntityType<? extends PathfinderMob> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(D_STAGE, 1);
        this.entityData.define(D_PERS, 0);
        this.entityData.define(D_MODE, 0);
        this.entityData.define(D_ANIM, 0);
        this.entityData.define(D_SEQ, 0);
        this.entityData.define(D_FLAGS, 0);
        this.entityData.define(D_OWNER, Optional.empty());
        this.entityData.define(D_POINT, BlockPos.ZERO);
    }

    /** a shadow cannot be tied to a fence */
    @Override
    public boolean canBeLeashed(Player player) { return false; }
}
