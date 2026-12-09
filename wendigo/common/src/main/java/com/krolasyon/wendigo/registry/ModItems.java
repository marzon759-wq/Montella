package com.krolasyon.wendigo.registry;

import com.krolasyon.wendigo.WendigoMod;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, WendigoMod.MODID);

    public static final RegistryObject<Item> SPAWN_EGG = ITEMS.register("wendigo_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.WENDIGO, 0x17171c, 0xd3c9b0, new Item.Properties()));
    /** what it leaves behind: a broken tine of its crown */
    public static final RegistryObject<Item> ANTLER = ITEMS.register("wendigo_antler", () -> new Item(new Item.Properties()));

    public static void tabs(net.minecraftforge.event.BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) e.accept(SPAWN_EGG.get());
        if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) e.accept(ANTLER.get());
    }

    private ModItems() {}
}
