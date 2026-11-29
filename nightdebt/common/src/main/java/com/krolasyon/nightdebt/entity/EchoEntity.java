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
    public EchoEntity(EntityType<? extends PathfinderMob> type, Level level) { super(type, level); }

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
        if (getState() == 2) return "build";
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
        if (level() instanceof ServerLevel sl && tickCount % 4 == 0)
            sl.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 1.2 + random.nextDouble() * 0.8, getZ(), 1, 0.25, 0.3, 0.25, 0.005);
        if (!level().isClientSide && tickCount % 160 == 0 && random.nextInt(3) == 0)
            level().playSound(null, getX(), getY(), getZ(), ModSounds.get("echo_glitch"), SoundSource.HOSTILE, 0.5f, 0.6f + random.nextFloat() * 0.5f);
    }

    @Override
    public boolean removeWhenFarAway(double d) { return !hasRestriction() && !getTags().contains("nightdebt_keep"); }
}
