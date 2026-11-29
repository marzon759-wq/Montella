package com.krolasyon.nightdebt.entity;

import com.krolasyon.nightdebt.compat.CreatureBase;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Ilmen, the last of the Sealers, the Keeper of the door. He cannot die; he only gets tired. He walks up to the one he
 * is talking to and turns to keep facing them; the story tells him where to go and when to talk.
 */
public class IlmenEntity extends CreatureBase {
    /** where he is walking to, slowly, his staff planted every other step */
    public Vec3 walkTo;
    /** whom he faces */
    public ServerPlayer facing;
    /** the pose he goes back to when he stops walking */
    public String rest = "";

    public IlmenEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setNoAi(true);
    }

    @Override public String kind() { return "ilmen"; }
    @Override public String loopAnim() { return "idle"; }
    @Override public String[] actionNames() { return new String[]{"bow", "point", "raise_lantern"}; }
    @Override public boolean holds(String a) { return a.equals("die") || a.equals("kneel") || a.equals("raise_lantern") || a.equals("point") || a.equals("bow"); }
    @Override public String[] lookBones() { return new String[]{"head"}; }
    @Override public float lookWeight() { return 0.6f; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (walkTo != null) {
            Vec3 d = walkTo.subtract(position()).multiply(1, 0, 1);
            double len = d.length();
            if (len < 0.15) {
                walkTo = null;
                setAnim(rest);
            } else {
                if (!getAnim().equals("walk")) setAnim("walk");
                Vec3 step = d.scale(Math.min(len, 0.055) / len);
                double y = getY();
                // keep to the ground
                var below = blockPosition().below();
                if (level().getBlockState(blockPosition()).isSolid()) y = Math.floor(y) + 1;
                else if (!level().getBlockState(below).isSolid()) y -= 0.2;
                setPos(getX() + step.x, y, getZ() + step.z);
                float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90f;
                turn(yaw, 12f);
                return;
            }
        }
        if (facing != null && facing.isAlive() && facing.level() == level() && facing.distanceToSqr(this) < 40 * 40) {
            double dx = facing.getX() - getX(), dz = facing.getZ() - getZ();
            turn((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f, 6f);
        }
    }

    void turn(float want, float max) {
        float y = getYRot() + Mth.clamp(Mth.wrapDegrees(want - getYRot()), -max, max);
        setYRot(y);
        yRotO = y;
        setYBodyRot(y);
        setYHeadRot(y);
    }

    @Override
    public boolean hurt(DamageSource src, float amt) {
        return src.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(src, amt);
    }

    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
}
