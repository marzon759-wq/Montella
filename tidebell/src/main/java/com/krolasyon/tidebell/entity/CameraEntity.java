package com.krolasyon.tidebell.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;

/** The cutscene camera. Lives only on the client and is never added to the world. */
public class CameraEntity extends Entity {
    public CameraEntity(EntityType<?> t, Level l) { super(t, l); noPhysics = true; }
    @Override protected void defineSynchedData() {}
    @Override protected void readAdditionalSaveData(CompoundTag t) {}
    @Override protected void addAdditionalSaveData(CompoundTag t) {}
    @Override protected float getEyeHeight(Pose p, EntityDimensions d) { return 0; }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }
}
