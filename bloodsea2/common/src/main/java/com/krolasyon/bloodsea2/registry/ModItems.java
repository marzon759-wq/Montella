package com.krolasyon.bloodsea2.registry;

import com.krolasyon.bloodsea2.BloodSea2;
import com.krolasyon.bloodsea2.compat.Compat;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BloodSea2.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, BloodSea2.MODID);

    public static final RegistryObject<Item> SEA_MAP = ITEMS.register("sea_map", () -> new com.krolasyon.bloodsea2.item.SeaMapItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> BLOOD_BUCKET = ITEMS.register("blood_bucket",
            () -> new BucketItem(ModFluids.BLOOD, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    public static final RegistryObject<Item> FLARE = ITEMS.register("flare", () -> new com.krolasyon.bloodsea2.item.FlareItem(new Item.Properties().stacksTo(16)));
    /** the lighthouse flame: the four lamps' fire, carried in a jar */
    public static final RegistryObject<Item> FLAME = ITEMS.register("flame", () -> new Item(new Item.Properties().stacksTo(1).fireResistant()) {
        @Override public boolean isFoil(ItemStack s) { return true; }
    });

    static {
        for (RegistryObject<Block> b : ModBlocks.WITH_ITEM) ITEMS.register(b.getId().getPath(), () -> new BlockItem(b.get(), new Item.Properties()));
    }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.bloodsea2.main"))
            .icon(() -> new ItemStack(ModProps.get("skull")))
            .displayItems((params, out) -> {
                out.accept(BLOOD_BUCKET.get());
                out.accept(FLARE.get());
                out.accept(FLAME.get());
                for (RegistryObject<Block> b : ModBlocks.WITH_ITEM) out.accept(b.get());
            }).build());

    private ModItems() {}
}
