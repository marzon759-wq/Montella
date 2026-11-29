package com.krolasyon.nightdebt.entity;

import com.krolasyon.nightdebt.compat.CreatureBase;
import com.krolasyon.nightdebt.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** An Echo: a smeared copy of who you were on some night you slept through. It guards what you built, from you. */
public class EchoEntity extends CreatureBase implements Enemy {
    /** an Echo on a player's trail: whose, and how many ticks behind them it walks */
    public java.util.UUID trailOf;
    public int lag;
    private net.minecraft.world.phys.Vec3 lastPos;
    private int stepT;
    private boolean saidClose;

    public EchoEntity(EntityType<? extends PathfinderMob> type, Level level) { super(type, level); }

    public int mutation() { return getState() >> 8; }
    public void mutation(int m) { setState((getState() & 0xFF) | (Math.min(15, Math.max(0, m)) << 8)); }
    void pose(int s) { setState((getState() & ~0xFF) | s); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override public String kind() { return "echo"; }

    @Override
    public String loopAnim() {
        int st = getState() & 0xFF;
        if (st == 2) return "build";
        if (st == 3) return "walk";
        double h = getDeltaMovement().horizontalDistanceSqr();
        if (h > 2.5e-4) return "walk";
        return hasRestriction() ? "guard" : "idle";
    }

    @Override public String[] actionNames() { return new String[]{"attack", "dissolve"}; }
    @Override public boolean holds(String a) { return a.equals("dissolve"); }
    @Override public String[] lookBones() { return new String[]{"head"}; }

    @Override
    public boolean doHurtTarget(Entity t) {
        playAction("attack");
        level().playSound(null, getX(), getY(), getZ(), ModSounds.get("echo_glitch"), SoundSource.HOSTILE, 0.7f, 0.8f + random.nextFloat() * 0.4f);
        return super.doHurtTarget(t);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && trailOf != null) { followTrail(); }
        if (level() instanceof ServerLevel sl && tickCount % 4 == 0)
            sl.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 1.2 + random.nextDouble() * 0.8, getZ(), 1, 0.25, 0.3, 0.25, 0.005);
        if (!level().isClientSide && tickCount % 160 == 0 && random.nextInt(3) == 0)
            level().playSound(null, getX(), getY(), getZ(), ModSounds.get("echo_glitch"), SoundSource.HOSTILE, 0.5f, 0.6f + random.nextFloat() * 0.5f);
    }

    /** it walks your path exactly, some seconds behind you, a little less behind every moment; if it reaches you it takes you */
    void followTrail() {
        var p = level().getPlayerByUUID(trailOf);
        long day = level().getDayTime() % 24000L;
        if (!(p instanceof net.minecraft.server.level.ServerPlayer sp) || !p.isAlive() || p.level() != level() || day < 13000 || day > 23000) {
            if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 20, 0.3, 0.6, 0.3, 0.01);
            discard();
            return;
        }
        if (tickCount % 3 == 0 && lag > 40) lag--;
        var at = com.krolasyon.nightdebt.game.Haunts.trailAt(trailOf, lag);
        if (at == null) return;
        var from = position();
        var to = from.lerp(at, 0.35);
        double dx = to.x - from.x, dz = to.z - from.z;
        boolean moving = dx * dx + dz * dz > 1e-4;
        setPos(to.x, to.y, to.z);
        if (moving) {
            float yaw = (float) (net.minecraft.util.Mth.atan2(dz, dx) * net.minecraft.util.Mth.RAD_TO_DEG) - 90f;
            setYRot(yaw); yRotO = yaw; setYBodyRot(yaw); setYHeadRot(yaw);
            // your own footsteps, behind you
            if (++stepT % 7 == 0) {
                var below = level().getBlockState(blockPosition().below());
                level().playSound(null, getX(), getY(), getZ(), below.getSoundType().getStepSound(), SoundSource.HOSTILE, 0.9f, 1f);
            }
        }
        pose(moving ? 3 : 0);
        double d = distanceTo(p);
        if (d < 14 && !saidClose) { saidClose = true; com.krolasyon.nightdebt.story.Story.say(sp, "think.echo_trail"); }
        if (d < 1.3) {
            p.hurt(damageSources().mobAttack(this), 6f + mutation() * 0.5f);
            com.krolasyon.nightdebt.net.Net.toPlayer(sp, com.krolasyon.nightdebt.net.Msg.of("scare").i("ticks", 8));
            com.krolasyon.nightdebt.game.Debt.addWake(sp, 12);
            level().playSound(null, getX(), getY(), getZ(), ModSounds.get("echo_glitch"), SoundSource.HOSTILE, 1.4f, 0.6f);
            if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 30, 0.3, 0.8, 0.3, 0.02);
            discard();
        }
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource src, float amt) {
        // the one on your trail cannot be fought: it is only you, earlier
        if (trailOf != null && !src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        return super.hurt(src, amt);
    }

    @Override
    public boolean removeWhenFarAway(double d) { return trailOf == null && !hasRestriction() && !getTags().contains("nightdebt_keep"); }

    @Override
    public boolean shouldBeSaved() { return trailOf == null && super.shouldBeSaved(); }
}
