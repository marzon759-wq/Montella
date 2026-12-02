package com.krolasyon.bloodsea2.entity;

import com.krolasyon.bloodsea2.game.Blood;
import com.krolasyon.bloodsea2.net.Msg;
import com.krolasyon.bloodsea2.net.Net;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Drowned Crew: the Margaret's sailors, what the sea gave back of them. They stand with their backs to you and
 * call in the voices of the people you came with (alone, in Pip's voice, and in your own). Follow the voice close
 * enough and the head turns round first, all the way, and then the rest of it.
 *
 * WATCH: at the edge of the land, looking at you; gone if you look back long enough.
 */
public class DrownedEntity extends SeaCreature {
    public static final int STAND = 0, CALL = 1, TURN = 2, CHASE = 3, GRAB = 4, SINK = 5, WATCH = 6, RISE = 7;
    private int callCool = 60;
    private int watched;
    /** stands still where it was put (the stomach): no wandering, and never sinks on its own */
    public boolean fixed;

    public DrownedEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level, false);
    }

    @Override public String kind() { return "drowned"; }
    @Override public String[] actionNames() { return new String[]{"scream", "grab"}; }
    @Override public boolean holds(String a) { return a.equals("turn") || a.equals("sink"); }
    @Override public String[] lookBones() { return getState() == CHASE || getState() == WATCH ? new String[]{"head"} : new String[0]; }
    @Override public float lookWeight() { return 0.7f; }

    @Override
    public String loopAnim() {
        return switch (getState()) {
            case CALL -> "call";
            case TURN -> "turn";
            case CHASE -> "run";
            case SINK -> "sink";
            case RISE -> "rise";
            case WATCH -> "watch";
            default -> "idle";
        };
    }

    public void watch() { go(WATCH); }

    /** marked by the Watcher, or the flare gone out: it comes straight for p */
    @Override
    public void alert(net.minecraft.world.entity.player.Player p) {
        if (getState() == STAND || getState() == CALL || getState() == WATCH || getState() == RISE) {
            go(CHASE);
            playAction("scream");
            sound("drowned_scream", 3f, rnd(0.9f, 1.05f));
        }
    }

    /** someone the sea has not yet taken (Blood 75 and over: you are nearly one of them) */
    static boolean prey(ServerPlayer p) { return !p.isCreative() && !p.isSpectator() && Blood.level(p) < 75; }

    @Override
    protected void brain(ServerLevel lvl) {
        ServerPlayer p = nearest(70);
        if (p == null) return;
        double dist = p.distanceTo(this);
        if (com.krolasyon.bloodsea2.item.FlareItem.burningNear(lvl, position(), 12) && getState() != SINK) {
            go(SINK);
            sound("drowned_scream", 2f, 1.3f);
            return;
        }
        switch (getState()) {
            case RISE -> { if (stateTicks > 40) go(STAND); }
            case STAND -> {
                getNavigation().stop();
                // back to you, always: it turns away whenever you are not looking
                if (!watchedBy(p, 0.6)) turnTo((float) (Mth.atan2(p.getZ() - getZ(), p.getX() - getX()) * Mth.RAD_TO_DEG) + 90f, 4f);
                if (--callCool <= 0 && dist < 34 && dist > 8 && !fixed) {
                    go(CALL);
                    callCool = 200 + random.nextInt(200);
                }
                if (dist < (fixed ? 4.5 : 6.5) && prey(p)) go(TURN);
                if (!fixed && life > 2400 && dist > 40) go(SINK);
            }
            case CALL -> {
                if (stateTicks == 6) {
                    sound("drowned_call", 2.2f, rnd(0.9f, 1.05f));
                    // the voice: one of the others' names, or (alone) Pip, or your own
                    String name = "";
                    var others = lvl.players().stream().filter(o -> o != p && !o.isSpectator()).toList();
                    if (!others.isEmpty()) name = others.get(random.nextInt(others.size())).getName().getString();
                    for (ServerPlayer q : lvl.players()) if (q.distanceTo(this) < 40)
                        Net.toPlayer(q, Msg.of("call").s("name", name).d("x", getX()).d("y", getY() + 2).d("z", getZ()));
                }
                if (dist < 6.5 && prey(p)) go(TURN);
                else if (stateTicks > 60) go(STAND);
            }
            case TURN -> {
                getNavigation().stop();
                if (stateTicks == 1) sound("drowned_turn", 2f, 1f);
                if (stateTicks == 16) {
                    face(p, 360f);
                    go(CHASE);
                    playAction("scream");
                    sound("drowned_scream", 3f, rnd(0.9f, 1.05f));
                    if (dist < 7) Net.toPlayer(p, Msg.of("scare").i("ticks", 8));
                }
            }
            case CHASE -> {
                lookAt(p);
                getNavigation().moveTo(p, 1.25);
                if (stateTicks % 9 == 0) sound("drowned_step", 1f, rnd(0.8f, 1.0f));
                if (dist < 1.9) go(GRAB);
                if (stateTicks > 320 || dist > 40 || !prey(p)) go(fixed ? STAND : SINK);
            }
            case GRAB -> {
                getNavigation().stop();
                face(p, 20f);
                if (stateTicks == 1) playAction("grab");
                if (stateTicks == 7 && dist < 2.8) {
                    strike(p, 6f);
                    Blood.add(p, 8);
                    // it pulls you toward the water
                    Vec3 k = position().subtract(p.position()).normalize();
                    p.push(k.x * 0.6, 0.2, k.z * 0.6);
                    p.hurtMarked = true;
                }
                if (stateTicks > 22) go(fixed ? STAND : random.nextInt(3) == 0 ? SINK : CHASE);
            }
            case WATCH -> {
                getNavigation().stop();
                face(p, 8f);
                if (watchedBy(p, 0.97)) watched++;
                if (watched > 25 || stateTicks > 700) go(SINK);
            }
            case SINK -> {
                getNavigation().stop();
                if (stateTicks == 1) sound("blood_splash", 1.2f, 0.6f);
                if (stateTicks > 40) discard();
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && getState() == SINK) setPos(getX(), getY() - 0.05, getZ());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putBoolean("Fixed", fixed);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        fixed = t.getBoolean("Fixed");
    }
}
