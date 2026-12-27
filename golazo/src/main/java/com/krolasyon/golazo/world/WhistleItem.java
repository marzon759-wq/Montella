package com.krolasyon.golazo.world;

import com.krolasyon.golazo.Golazo;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import java.util.List;

/** Blow it: opens the match menu. */
public class WhistleItem extends Item {
    public WhistleItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        level.playSound(p, p.blockPosition(), Golazo.S.get("whistle").get(), SoundSource.PLAYERS, .5f, 1);
        if (level.isClientSide) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> com.krolasyon.golazo.client.ClientSetup::openMenu);
        return InteractionResultHolder.sidedSuccess(p.getItemInHand(hand), level.isClientSide);
    }

    @Override public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) { t.add(Component.translatable("golazo.whistle.tip").withStyle(net.minecraft.ChatFormatting.GRAY)); }
}
