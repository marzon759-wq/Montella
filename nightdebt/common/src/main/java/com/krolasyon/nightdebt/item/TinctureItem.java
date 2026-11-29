package com.krolasyon.nightdebt.item;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** What the Awake brew from a shard of night: it tastes of a morning, and it pays back one night. */
public class TinctureItem extends Item {
    public TinctureItem(Item.Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1f, 0.8f);
        if (!level.isClientSide && p instanceof net.minecraft.server.level.ServerPlayer sp) {
            com.krolasyon.nightdebt.game.Debt.tincture(sp);
            if (!p.getAbilities().instabuild) s.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }
}
