package com.krolasyon.bloodsea2.entity;

import com.krolasyon.bloodsea2.compat.CreatureBase;
import com.krolasyon.bloodsea2.registry.ModSounds;
import com.krolasyon.bloodsea2.world.SeaTime;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/**
 * Pip. A black cat with yellow-green eyes who was on the raft when you woke. She stays near you, sleeps on the
 * blanket, washes, stretches, rubs against your legs, purrs when you stroke her and brings you the fish she hooks out
 * of the blood. She is frightened of the things in the sea and she tells you when they are near.
 */
public class PipEntity extends CreatureBase {
    public static final int IDLE = 0, WANDER = 1, FOLLOW = 2, SLEEP = 3, GROOM = 4, STRETCH = 5, RUB = 6, FISH = 7, CARRY = 8,
            DROP = 9, EAT = 10, PETTED = 11, HISS = 12, SCARED = 13, RIDE = 14, MEOW = 15, GOFISH = 16;
    private static final Set<String> HOLD = Set.of("stretch", "meow", "drop", "swipe", "jump");
    public boolean scripted = false;
    public int bond = 0;
    private int stateT, nextGift = 1800, nextMeow = 300, petCool;
    private Vec3 goal;
    private float hunger;

    public PipEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setInvulnerable(true);
    }

    @Override public String kind() { return "pip"; }
    @Override public String[] actionNames() { return new String[]{"meow"}; }
    @Override public boolean holds(String a) { return HOLD.contains(a); }
    @Override protected void registerGoals() {}
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean hurt(DamageSource s, float a) { return s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(s, a); }

    @Override
    public String loopAnim() {
        return switch (getState()) {
            case WANDER, FOLLOW, GOFISH -> getDeltaMovement().horizontalDistanceSqr() > 0.0004 ? "walk" : "stand";
            case SLEEP -> "sleep";
            case GROOM -> "groom";
            case STRETCH -> "stretch";
            case RUB -> "rub";
            case FISH -> "swipe";
            case CARRY -> "carry";
            case DROP -> "drop";
            case EAT -> "eat";
            case PETTED -> "petted";
            case HISS -> "hiss";
            case SCARED -> "scared";
            case RIDE -> SeaTime.isDay(level()) ? "sit" : "sleep";
            default -> "sit";
        };
    }

    void go(int s) {
        setState(s);
        stateT = 0;
    }

    private RaftEntity raft() {
        var l = level().getEntitiesOfClass(RaftEntity.class, getBoundingBox().inflate(6));
        return l.isEmpty() ? null : l.get(0);
    }

    private ServerPlayer owner() {
        ServerPlayer best = null;
        double bd = 48 * 48;
        for (ServerPlayer p : ((ServerLevel) level()).players()) {
            double d = p.distanceToSqr(this);
            if (d < bd && !p.isSpectator()) { bd = d; best = p; }
        }
        return best;
    }

    /** somewhere on the deck, away from the edge */
    private Vec3 onDeck(RaftEntity r, double lx, double lz) {
        Vec3 v = r.local(Mth.clamp(lx, -1.9, 1.9), RaftEntity.TOP, Mth.clamp(lz, -1.9, 1.9));
        return v;
    }

    private void walkTo(Vec3 g, double speed) {
        goal = g;
        getMoveControl().setWantedPosition(g.x, g.y, g.z, speed);
    }

    /** the story sends her somewhere (the white room): she goes, and stays there */
    public Vec3 storyGoal;

    public void walkToStory(Vec3 g) {
        storyGoal = g;
        go(WANDER);
    }

    private boolean arrived() { return goal == null || position().distanceTo(new Vec3(goal.x, getY(), goal.z)) < 0.35; }

    @Override
    public InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (scripted) return InteractionResult.PASS;
        ItemStack it = p.getItemInHand(hand);
        if (com.krolasyon.bloodsea2.compat.Compat.edible(it) && getState() != EAT) {
            if (!p.getAbilities().instabuild) it.shrink(1);
            bond += 2;
            go(EAT);
            getLookControl().setLookAt(p);
            sound("pip_chirp", 0.8f, 1.1f);
            return InteractionResult.CONSUME;
        }
        if (it.isEmpty() && petCool <= 0) {
            bond += 1;
            petCool = 60;
            if (isPassenger()) stopRiding();
            go(PETTED);
            getLookControl().setLookAt(p);
            sound("pip_purr", 0.9f, 1f);

            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    private void sound(String n, float v, float pitch) {
        level().playSound(null, getX(), getY() + 0.3, getZ(), ModSounds.get(n), SoundSource.NEUTRAL, v, pitch * (0.95f + random.nextFloat() * 0.1f));
    }

    public void meow() {
        playAction("meow");
        sound("pip_meow", 1f, 1f);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        this.setYBodyRot(getYRot());
        if (scripted) {
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        stateT++;
        if (petCool > 0) petCool--;
        ServerPlayer o = owner();
        if (o == null) return;
        // the story has somewhere for her to be (the white room, the bed in it): she goes there and stays
        if (storyGoal != null) {
            if (isPassenger()) stopRiding();
            if (position().distanceTo(storyGoal) > 1.2) {
                if (stateT % 20 == 0) getNavigation().moveTo(storyGoal.x, storyGoal.y, storyGoal.z, 1.0);
                if (stateT > 1200) { teleportTo(storyGoal.x, storyGoal.y, storyGoal.z); }
            } else if (getState() != SLEEP) {
                getNavigation().stop();
                go(SLEEP);
                sound("pip_purr", 0.8f, 1f);
            }
            return;
        }
        // whoever she follows is on a raft: she rides it too
        RaftEntity ridden = o.getVehicle() instanceof RaftEntity rr ? rr : null;
        if (ridden != null && !isPassenger() && distanceTo(ridden) < 24) {
            startRiding(ridden, true);
            go(RIDE);
        }
        if (isPassenger() && (ridden == null || getVehicle() != ridden)) {
            stopRiding();
            Vec3 b = o.position().add(o.getViewVector(1f).scale(-1.2));
            teleportTo(b.x, o.getY(), b.z);
            go(IDLE);
        }
        // the things of the sea: she sees them first
        var near = level().getEntitiesOfClass(SeaCreature.class, getBoundingBox().inflate(28), c -> !c.scripted);
        if (!near.isEmpty() && getState() != HISS && getState() != SCARED) {
            SeaCreature c = near.get(0);
            getLookControl().setLookAt(c);
            go(c.distanceTo(this) < 12 ? SCARED : HISS);
            sound("pip_hiss", 1.2f, 1f);
        }
        if (getState() == HISS || getState() == SCARED) {
            getNavigation().stop();
            if (!near.isEmpty()) getLookControl().setLookAt(near.get(0));
            if (near.isEmpty() && stateT > 60) go(IDLE);
            if (stateT % 40 == 0 && getState() == HISS) sound("pip_hiss", 1f, 1f);
            return;
        }
        if (isPassenger()) return;
        double d = distanceTo(o);
        // left behind: she finds you
        if (d > 48 && o.onGround() && !o.isPassenger()) {
            Vec3 b = o.position().add(o.getViewVector(1f).scale(-1.5));
            teleportTo(b.x, o.getY(), b.z);
            go(IDLE);
            return;
        }
        if (--nextMeow <= 0) {
            nextMeow = 400 + random.nextInt(900);
            if (getState() != SLEEP) meow();
        }
        // she knows where the lamp oil is: she goes and sits by it, and calls
        if (--nextGift <= 0 && getState() != SLEEP) {
            nextGift = 500 + random.nextInt(400);
            net.minecraft.core.BlockPos can = com.krolasyon.bloodsea2.story.Story.oilNear((ServerLevel) level(), blockPosition(), 28);
            if (can != null) {
                walkTo(Vec3.atBottomCenterOf(can).add(0.8, 0, 0), 0.9);
                go(GOFISH);
                return;
            }
        }
        switch (getState()) {
            case IDLE -> {
                if (d > 7) { walkTo(o.position(), 1.0); go(FOLLOW); }
                else if (stateT > 60 + random.nextInt(200)) chooseIdle(o);
            }
            case WANDER, FOLLOW -> {
                if (d > 7 && stateT % 20 == 0) walkTo(o.position(), 1.0);
                if ((arrived() && d < 4) || stateT > 200) go(IDLE);
            }
            case SLEEP -> { if (stateT > 400 || d > 10) go(STRETCH); }
            case GROOM -> { if (stateT > 160 || d > 9) go(IDLE); }
            case STRETCH -> { if (stateT > 60) go(IDLE); }
            case RUB -> {
                if (d > 1.0) walkTo(o.position(), 0.6);
                if (stateT % 30 == 0) sound("pip_purr", 0.6f, 1f);
                if (stateT > 120) go(IDLE);
            }
            case PETTED -> {
                getLookControl().setLookAt(o);
                if (stateT > 70) go(random.nextInt(3) == 0 ? RUB : IDLE);
            }
            case EAT -> { if (stateT > 60) go(IDLE); }
            case GOFISH -> {
                // by the oil can, calling
                if (arrived() && stateT % 50 == 10) meow();
                if (stateT > 400 || d > 30) go(IDLE);
            }
            default -> go(IDLE);
        }
    }

    private void chooseIdle(ServerPlayer o) {
        int k = random.nextInt(10);
        if (k < 3) {
            walkTo(position().add(random.nextDouble() * 6 - 3, 0, random.nextDouble() * 6 - 3), 0.5);
            go(WANDER);
        } else if (k < 5) go(GROOM);
        else if (k < 6) go(STRETCH);
        else if (k < 8 && distanceTo(o) < 4) go(RUB);
        else if (k < 9 && !SeaTime.isDay(level())) go(SLEEP);
        else go(IDLE);
    }


    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("Bond", bond);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        bond = t.getInt("Bond");
    }
}
