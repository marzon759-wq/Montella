package com.krolasyon.bloodsea2.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Bone Gatherer. It is the dead of the Bone Reach, all of them, put together. It comes slowly while you look at it
 * and quickly while you do not, and every skull in its crown turns to follow you.
 */
public class GathererEntity extends SeaCreature {
    public static final int ASSEMBLE = 0, STALK = 1, SWIPE = 2;
    private static final String[] SKULLS = new String[13];

    static {
        for (int i = 0; i < SKULLS.length; i++) SKULLS[i] = "sk" + i;
    }

    public GathererEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level, true);
        this.noCulling = true;
    }

    @Override public String kind() { return "gatherer"; }
    @Override public String[] actionNames() { return new String[]{"swipe", "roar"}; }
    @Override public boolean holds(String a) { return a.equals("assemble"); }
    @Override public String[] lookBones() { return getState() == ASSEMBLE ? new String[0] : SKULLS; }

    @Override
    public String loopAnim() {
        return switch (getState()) {
            case ASSEMBLE -> "assemble";
            case STALK -> "walk";
            default -> "idle";
        };
    }

    /** where it last heard bone crack, and when */
    private Vec3 heard;
    private int heardAt = -9999;
    private Vec3 roam;

    /** something cracked the ground at q: it turns its skulls that way and comes */
    public void hear(Vec3 q) {
        heard = q;
        heardAt = life;
        if (getState() == STALK && random.nextInt(4) == 0) sound("gatherer_rattle", 2f, rnd(0.7f, 0.9f));
    }

    @Override
    public void alert(net.minecraft.world.entity.player.Player p) { hear(p.position()); }

    @Override
    protected void brain(ServerLevel lvl) {
        ServerPlayer p = nearest(140);
        if (p == null) return;
        double y = surfaceAt(getX(), getZ());
        boolean fresh = life - heardAt < 100;
        switch (getState()) {
            case ASSEMBLE -> {
                setPos(getX(), y, getZ());
                if (stateTicks == 2) sound("gatherer_assemble", 3f, 0.9f);
                if (stateTicks == 85) {
                    go(STALK);
                    playAction("roar");
                    sound("gatherer_roar", 4f, 0.8f);
                }
            }
            case STALK -> {
                // blind: it goes where it last heard you, fast; otherwise it wanders the island, slowly, listening
                Vec3 goal = fresh ? heard : roam;
                if (goal == null || (!fresh && goal.distanceTo(new Vec3(getX(), goal.y, getZ())) < 2)) {
                    var isle = com.krolasyon.bloodsea2.world.Regions.BONE;
                    double a = random.nextDouble() * Math.PI * 2, r = random.nextDouble() * isle.r() * 0.8;
                    roam = new Vec3(isle.x() + Math.cos(a) * r, y, isle.z() + Math.sin(a) * r);
                    goal = roam;
                }
                if (fresh) lookAt(p);
                double d = glide(goal.x, goal.z, fresh ? 0.17 : 0.05, y);
                if (stateTicks % (fresh ? 14 : 30) == 0) sound("gatherer_step", 1.6f, rnd(0.8f, 1.0f));
                if (random.nextInt(90) == 0) sound("gatherer_rattle", 1.4f, rnd(0.8f, 1.1f));
                // close enough to touch, and you moved: it finds you
                double pd = p.distanceTo(this);
                boolean still = p.isCrouching() || p.getDeltaMovement().horizontalDistanceSqr() < 0.0004;
                if (pd < 4.4 && !still && !p.isCreative() && stateTicks > 10) {
                    go(SWIPE);
                    playAction("swipe");
                    sound("gatherer_swipe", 2f, 0.8f);
                }
            }
            case SWIPE -> {
                face(p, 10f);
                setPos(getX(), y, getZ());
                if (stateTicks == 13 && p.distanceTo(this) < 6) {
                    strike(p, 9f);
                    com.krolasyon.bloodsea2.game.Blood.add(p, 8);
                    Vec3 k = p.position().subtract(position()).normalize();
                    p.push(k.x * 1.1, 0.45, k.z * 1.1);
                    p.hurtMarked = true;
                }
                if (stateTicks > 34) go(STALK);
            }
        }
    }
}
