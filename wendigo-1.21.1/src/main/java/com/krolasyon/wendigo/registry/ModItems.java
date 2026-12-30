package com.krolasyon.wendigo.registry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
   public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "wendigo");
   public static final RegistryObject<Item> SPAWN_EGG = ITEMS.register(
      "wendigo_spawn_egg", () -> new ForgeSpawnEggItem(ModEntities.WENDIGO, 1513244, 13879728, new Properties())
   );
   public static final RegistryObject<Item> ANTLER = ITEMS.register("wendigo_antler", () -> new Item(new Properties()));

   public static void tabs(BuildCreativeModeTabContentsEvent e) {
      if (e.getTabKey().location().equals(ResourceLocation.fromNamespaceAndPath("minecraft", "spawn_eggs"))) {
         e.accept((ItemLike)SPAWN_EGG.get());
      }

      if (e.getTabKey().location().equals(ResourceLocation.fromNamespaceAndPath("minecraft", "ingredients"))) {
         e.accept((ItemLike)ANTLER.get());
      }
   }

   private ModItems() {
   }
}
