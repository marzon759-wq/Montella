package com.krolasyon.bloodsea2.entity;

import com.krolasyon.bloodsea2.game.Blood;
import com.krolasyon.bloodsea2.net.Msg;
import com.krolasyon.bloodsea2.net.Net;
import com.krolasyon.bloodsea2.world.Waves;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Tide Mother. Under the Hair Reef. What you see first is her hair, spreading over the blood round you; what you
 * see second is her, coming up out of it behind you, three times your height, her face behind the hair except for the
 * mouth. She takes only what is on or in the blood: land is safe, and a flare drives her down.
 */
public class TideMotherEntity extends SeaCreature {
    public static final int RISE = 0, LOOM = 1, REACH = 2, SINK = 3, SCREAM = 4;
    public ServerPlayer prey;

    public TideMotherEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level, true);
        this.noCulling = true;
    }

    @Override public String kind() { return "tide_mother"; }
    @Override public String[] actionNames() { return new String[]{"reach", "scream"}; }
    @Override public boolean holds(String a) { return a.equals("rise") || a.equals("sink"); }
    @Override public String[] lookBones() { return getState() == LOOM ? new String[]{"head"} : new String[0]; }
    @Override public float lookWeight() { return 0.6f; }
    @Override protected double drawRange() { return 220; }

    @Override
    public String loopAnim() {
        return switch (getState()) {
            case RISE -> "rise";
            case SINK -> "sink";
            default -> "idle";
        };
    }

    /** on or in the blood, and so hers */
    public static boolean onBlood(ServerPlayer p) {
        if (p.getVehicle() instanceof RaftEntity) return true;
        return p.isInFluidType(com.krolasyon.bloodsea2.registry.ModFluids.BLOOD_TYPE.get());
    }

    public void driveOff() {
        if (getState() == SINK) return;
        playAction("scream");
        sound("tide_scream", 5f, 0.9f);
        go(SINK);
    }

    @Override
    protected void brain(ServerLevel lvl) {
        ServerPlayer p = prey != null && prey.isAlive() && !prey.isRemoved() ? prey : nearest(60);
        setPos(getX(), Waves.MEAN - 0.3, getZ());
        if (p == null) { if (getState() != SINK) go(SINK); }
        if (getState() != SINK && com.krolasyon.bloodsea2.item.FlareItem.burningNear(lvl, position(), 18)) { driveOff(); return; }
        switch (getState()) {
            case RISE -> {
                if (p != null) face(p, 2f);
                if (stateTicks == 2) sound("tide_rise", 5f, 0.85f);
                if (stateTicks > 50) go(LOOM);
            }
            case LOOM -> {
                if (p == null) return;
                face(p, 3f);
                if (!onBlood(p)) { driveOff(); return; }
                double d = Math.hypot(p.getX() - getX(), p.getZ() - getZ());
                if (d > 4) glide(p.getX(), p.getZ(), 0.09, Waves.MEAN - 0.3);
                if (stateTicks == 10) sound("tide_breath", 3f, 0.9f);
                if (d < 7 && stateTicks > 20) go(REACH);
                if (stateTicks > 260) go(SINK);
            }
            case REACH -> {
                if (p == null) return;
                face(p, 10f);
                if (stateTicks == 1) {
                    playAction("reach");
                    sound("tide_scream", 5f, 1f);
                }
                if (stateTicks == 12) {
                    double d = Math.hypot(p.getX() - getX(), p.getZ() - getZ());
                    if (d < 8.5 && onBlood(p)) {
                        // she takes you down with her
                        if (p.isPassenger()) p.stopRiding();
                        strike(p, 9f);
                        Blood.add(p, 20);
                        Vec3 k = position().subtract(p.position()).normalize();
                        p.push(k.x * 0.8, -0.8, k.z * 0.8);
                        p.hurtMarked = true;
                        Net.toPlayer(p, Msg.of("scare").i("ticks", 10));
                    }
                }
                if (stateTicks > 30) go(SINK);
            }
            case SINK -> {
                if (stateTicks > 70) discard();
            }
        }
    }
}
