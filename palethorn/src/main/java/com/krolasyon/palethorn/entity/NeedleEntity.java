package com.krolasyon.palethorn.entity;

import com.krolasyon.palethorn.Palethorn;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public class NeedleEntity extends ThrowableItemProjectile {
    public NeedleEntity(EntityType<? extends NeedleEntity> t, Level l) { super(t, l); }

    public NeedleEntity(Level l, LivingEntity owner) { super(Palethorn.NEEDLE_ENTITY.get(), owner, l); }

    @Override
    protected Item getDefaultItem() { return Palethorn.NEEDLE.get(); }

    @Override
    protected void onHitEntity(EntityHitResult r) {
        super.onHitEntity(r);
        if (level().isClientSide) return;
        if (r.getEntity().hurt(damageSources().thrown(this, getOwner()), 5) && r.getEntity() instanceof LivingEntity e)
            e.addEffect(new MobEffectInstance(Palethorn.BLEEDING.get(), 100), getOwner());
        playSound(SoundEvents.TRIDENT_HIT, 0.6f, 1.6f);
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult r) {
        super.onHitBlock(r);
        if (level().isClientSide) return;
        playSound(SoundEvents.TRIDENT_HIT_GROUND, 0.6f, 1.6f);
        if (random.nextInt(3) > 0) spawnAtLocation(getItem().copyWithCount(1));
        discard();
    }
}
