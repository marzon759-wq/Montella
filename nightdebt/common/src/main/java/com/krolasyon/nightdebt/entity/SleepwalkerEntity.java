package com.krolasyon.nightdebt.entity;

import com.krolasyon.nightdebt.compat.CreatureBase;
import com.krolasyon.nightdebt.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * A Sleepwalker: someone who went to sleep in the Hollow and never stopped walking. Its eyes are sewn shut; it finds
 * you by sound. Run, fight, jump, and it hears you from far off and comes with its arms out; crouch and keep quiet and
 * it walks right past, its blind face turned toward you, listening. Sunlight ends it.
 */
public class SleepwalkerEntity extends CreatureBase implements Enemy {
    public static final int IDLE = 0, SHUFFLE = 1, LISTEN = 2;
    /** in the vault it is awake: it always knows where you are */
    public boolean awake;
    private Player heard;
    private int attackCool, mumble;

    public SleepwalkerEntity(EntityType<? extends PathfinderMob> type, Level level) { super(type, level); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.45, 0.02f));
    }

    @Override public String kind() { return "sleepwalker"; }

    @Override
    public String loopAnim() {
        int s = getState() & 0xFF;
        if (s == LISTEN) return "listen";
        if (s == SHUFFLE || getDeltaMovement().horizontalDistanceSqr() > 2.5e-4) return "shuffle";
        return "idle";
    }

    @Override public String[] actionNames() { return new String[]{"grab", "wake", "dissolve"}; }
    @Override public boolean holds(String a) { return a.equals("wake") || a.equals("dissolve"); }

    /** how far away it hears a player: far for the loud, near for the quiet */
    double hearing(Player p) {
        if (awake) return 64;
        if (p.isCrouching()) return 2.5;
        if (p.isSprinting()) return 22;
        boolean moving = p.getDeltaMovement().horizontalDistanceSqr() > 0.003;
        return moving ? 12 : 5;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (attackCool > 0) attackCool--;
        long day = level().getDayTime() % 24000L;
        // the sun ends it, unless it is under the ground
        if (!awake && day < 12500 && level().canSeeSky(blockPosition().above()) && tickCount % 20 == 0) {
            ((ServerLevel) level()).sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 20, 0.3, 0.8, 0.3, 0.01);
            discard();
            return;
        }
        Player best = null;
        double bd = Double.MAX_VALUE;
        Player quiet = null;
        for (Player p : level().players()) {
            if (p.isSpectator() || p.isCreative()) continue;
            double d = distanceTo(p);
            if (d < hearing(p) && d < bd) { bd = d; best = p; }
            else if (d < 10 && quiet == null) quiet = p;
        }
        if (best != null) {
            if (heard == null) {
                playAction("wake");
                level().playSound(null, getX(), getY(), getZ(), ModSounds.get("whisper"), SoundSource.HOSTILE, 1f, 0.5f);
            }
            heard = best;
            getNavigation().moveTo(best, awake ? 1.15 : 1.0);
            setState(SHUFFLE);
            lookAt(best, 30, 30);
            if (bd < 1.7 && attackCool == 0) {
                attackCool = 24;
                playAction("grab");
                best.hurt(damageSources().mobAttack(this), 4f);
            }
        } else {
            heard = null;
            if (quiet != null) {
                // it knows something is there: it stops and listens
                getNavigation().stop();
                setState(LISTEN);
                lookAt(quiet, 10, 10);
            } else setState(IDLE);
        }
        if (++mumble % 140 == 0 && random.nextInt(3) == 0)
            level().playSound(null, getX(), getY(), getZ(), ModSounds.get("whisper"), SoundSource.HOSTILE, 0.5f, 0.7f + random.nextFloat() * 0.2f);
    }

    @Override public boolean removeWhenFarAway(double d) { return !awake && d > 96 * 96; }
}
