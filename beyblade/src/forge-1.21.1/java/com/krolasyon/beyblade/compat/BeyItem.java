package com.krolasyon.beyblade.compat;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;

public class BeyItem extends Item {
    public BeyItem(Properties p) {
        super(p);
    }

    protected void tooltip(ItemStack stack, List<Component> tip, TooltipFlag flag) {
    }

    protected int useDuration(ItemStack stack) {
        return 0;
    }

    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        this.tooltip(stack, tip, flag);
    }

    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return this.useDuration(stack);
    }
}
