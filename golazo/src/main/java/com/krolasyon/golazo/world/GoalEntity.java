package com.krolasyon.golazo.world;

import com.krolasyon.golazo.Golazo;
import com.krolasyon.golazo.sim.Ball;
import com.krolasyon.golazo.sim.Pitch;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;

/** A full-size goal with a net to put anywhere. The net runs back along the entity's yaw. */
public class GoalEntity extends Entity {
    private final Ball local = new Ball();
    public GoalEntity(EntityType<?> t, Level l) { super(t, l); noCulling = true; }

    @Override protected void defineSynchedData() { }
    @Override protected void readAdditionalSaveData(CompoundTag t) { }
    @Override protected void addAdditionalSaveData(CompoundTag t) { }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
    @Override public boolean isPickable() { return true; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(5); }

    @Override
    public boolean hurt(DamageSource s, float a) {
        if (level().isClientSide || !(s.getEntity() instanceof Player p)) return false;
        if (!p.getAbilities().instabuild) spawnAtLocation(Golazo.GOAL_ITEM.get());
        discard();
        return true;
    }

    /** bounce a ball given in world coordinates off this goal; true when it has just crossed the line */
    boolean meet(Ball b, double px, double py, double pz) {
        double a = Math.toRadians(getYRot()), c = Math.cos(a), s = Math.sin(a), x = getX(), y = getY(), z = getZ();
        local.copy(b);
        local.x = (b.x - x) * c + (b.z - z) * s; local.z = -(b.x - x) * s + (b.z - z) * c; local.y = b.y - y;
        double qx = (px - x) * c + (pz - z) * s, qz = -(px - x) * s + (pz - z) * c, qy = py - y;
        local.vx = b.vx * c + b.vz * s; local.vz = -b.vx * s + b.vz * c;
        local.wx = b.wx * c + b.wz * s; local.wz = -b.wx * s + b.wz * c;
        local.clearHits();
        double ox = local.x, oy = local.y, oz = local.z;
        local.goal(qx, qy, qz);
        if (local.postHit > 0 || local.netHit > 0 || ox != local.x || oy != local.y || oz != local.z) {
            b.x = x + local.x * c - local.z * s; b.z = z + local.x * s + local.z * c; b.y = y + local.y;
            b.vx = local.vx * c - local.vz * s; b.vz = local.vx * s + local.vz * c; b.vy = local.vy;
            b.wx = local.wx * c - local.wz * s; b.wz = local.wx * s + local.wz * c; b.wy = local.wy;
            b.onGround = local.onGround; b.postHit = Math.max(b.postHit, local.postHit); b.netHit = Math.max(b.netHit, local.netHit);
        }
        return qx <= Ball.R && local.x > Ball.R && Math.abs(local.z) < Pitch.POST && local.y < Pitch.BAR && local.y > 0;
    }
}
