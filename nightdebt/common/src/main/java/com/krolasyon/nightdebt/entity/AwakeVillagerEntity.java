package com.krolasyon.nightdebt.entity;

import com.krolasyon.nightdebt.compat.CreatureBase;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** One of the Awake: a villager who stopped sleeping. Red eyes, a shaking candle, and a morning in a bottle for a shard of night. */
public class AwakeVillagerEntity extends CreatureBase {
    public AwakeVillagerEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new PanicGoal(this, 0.7));
        goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.6));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 10f, 0.6f));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.35, 0.002f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override public String kind() { return "awake_villager"; }

    @Override
    public String loopAnim() {
        if (getDeltaMovement().horizontalDistanceSqr() > 2.5e-4) return "walk";
        long t = level().getDayTime() % 24000L;
        return t > 13000 && t < 23000 ? "stare" : "idle";
    }

    @Override public String[] actionNames() { return new String[]{"offer", "flinch", "whisper"}; }
    @Override public String[] lookBones() { return new String[]{"head"}; }
    @Override public float lookWeight() { return 0.5f; }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (p instanceof ServerPlayer sp) com.krolasyon.nightdebt.story.Story.onAwake(sp, this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public boolean removeWhenFarAway(double d) { return false; }
}
