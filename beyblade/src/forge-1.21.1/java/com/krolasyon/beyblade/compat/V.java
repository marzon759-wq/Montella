package com.krolasyon.beyblade.compat;

import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;

public final class V {
    private V() {
    }

    public static ResourceLocation rl(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    public static ResourceLocation rl(String id) {
        return ResourceLocation.parse(id);
    }

    @Nullable
    public static CompoundTag tag(ItemStack stack) {
        CustomData d = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
        return d == null ? null : d.copyTag();
    }

    public static void editTag(ItemStack stack, Consumer<CompoundTag> edit) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, edit);
    }

    public static CompoundTag saveStack(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return new CompoundTag();
        } else {
            return stack.save(level.registryAccess()) instanceof CompoundTag c ? c : new CompoundTag();
        }
    }

    public static ItemStack loadStack(Level level, CompoundTag tag) {
        return ItemStack.parseOptional(level.registryAccess(), tag);
    }

    public static void ignite(Entity l, int seconds) {
        l.igniteForSeconds((float)seconds);
    }

    public static void chestLoot(RandomizableContainerBlockEntity chest, ResourceLocation table, long seed) {
        chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, table), seed);
    }
}
