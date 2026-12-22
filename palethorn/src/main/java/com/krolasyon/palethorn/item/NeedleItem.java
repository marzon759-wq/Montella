package com.krolasyon.palethorn.item;

import com.krolasyon.palethorn.entity.NeedleEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A back needle. Thrown, it sticks and bleeds. */
public class NeedleItem extends Item {
    public NeedleItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.5f, 1.7f);
        player.getCooldowns().addCooldown(this, 8);
        if (!level.isClientSide) {
            NeedleEntity n = new NeedleEntity(level, player);
            n.setItem(s);
            n.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 2.4f, 0.6f);
            level.addFreshEntity(n);
        }
        if (!player.getAbilities().instabuild) s.shrink(1);
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide());
    }
}
