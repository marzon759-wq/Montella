package com.krolasyon.beyblade.compat;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class BeyItem extends Item {
    public BeyItem(Properties p) {
        super(p);
    }

    protected void tooltip(ItemStack stack, List<Component> tip, TooltipFlag flag) {
    }

    protected int useDuration(ItemStack stack) {
        return 0;
    }

    public void appendHoverText(ItemStack stack, Level level, List<Component> tip, TooltipFlag flag) {
        this.tooltip(stack, tip, flag);
    }

    public int getUseDuration(ItemStack stack) {
        return this.useDuration(stack);
    }
}
