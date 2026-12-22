package com.krolasyon.palethorn;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;

/** An open wound. It never kills by itself in one go, but it keeps going, and it leaves a trail. */
public class BleedingEffect extends MobEffect {
    public BleedingEffect() { super(MobEffectCategory.HARMFUL, 0x7A0E16); }

    @Override
    public void applyEffectTick(LivingEntity e, int amp) {
        if (!(e.level() instanceof ServerLevel l)) return;
        e.hurt(Palethorn.damage(l, Palethorn.BLEED_DAMAGE, null), 1);
        l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()), e.getX(), e.getY(0.5), e.getZ(), 6, 0.15, 0.2, 0.15, 0.02);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amp) { return duration % Math.max(10, 30 >> amp) == 0; }
}
