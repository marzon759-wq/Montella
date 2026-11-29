package com.krolasyon.nightdebt.registry;

import com.krolasyon.nightdebt.NightDebt;
import com.krolasyon.nightdebt.item.BookItem;
import com.krolasyon.nightdebt.item.TinctureItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, NightDebt.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, NightDebt.MODID);

    public static final RegistryObject<Item> NIGHT_SHARD = ITEMS.register("night_shard", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DAWN_TINCTURE = ITEMS.register("dawn_tincture", () -> new TinctureItem(new Item.Properties().stacksTo(8)));
    public static final RegistryObject<Item> VAULT_KEY = ITEMS.register("vault_key", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMELESS = ITEMS.register("nameless_journal", () -> new BookItem(new Item.Properties().stacksTo(1), "nameless"));
    public static final RegistryObject<Item> JOURNAL_1 = ITEMS.register("journal_1", () -> new BookItem(new Item.Properties().stacksTo(1), "journal_1"));
    public static final RegistryObject<Item> JOURNAL_2 = ITEMS.register("journal_2", () -> new BookItem(new Item.Properties().stacksTo(1), "journal_2"));
    public static final RegistryObject<Item> JOURNAL_3 = ITEMS.register("journal_3", () -> new BookItem(new Item.Properties().stacksTo(1), "journal_3"));
    public static final RegistryObject<Item> TABLET_1 = ITEMS.register("tablet_1", () -> new BookItem(new Item.Properties().stacksTo(1), "tablet_1"));
    public static final RegistryObject<Item> TABLET_2 = ITEMS.register("tablet_2", () -> new BookItem(new Item.Properties().stacksTo(1), "tablet_2"));
    public static final RegistryObject<Item> TABLET_3 = ITEMS.register("tablet_3", () -> new BookItem(new Item.Properties().stacksTo(1), "tablet_3"));

    static {
        for (RegistryObject<Block> b : ModBlocks.WITH_ITEM) ITEMS.register(b.getId().getPath(), () -> new BlockItem(b.get(), new Item.Properties()));
    }

    public static Item byName(String n) { return ForgeRegistries.ITEMS.getValue(com.krolasyon.nightdebt.compat.Compat.rl(n)); }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.nightdebt.main"))
            .icon(() -> new ItemStack(ModBlocks.SEAL_LANTERN.get()))
            .displayItems((params, out) -> {
                for (RegistryObject<Block> b : ModBlocks.WITH_ITEM) out.accept(b.get());
                for (var i : new RegistryObject[]{NIGHT_SHARD, DAWN_TINCTURE, VAULT_KEY, NAMELESS, JOURNAL_1, JOURNAL_2, JOURNAL_3, TABLET_1, TABLET_2, TABLET_3})
                    out.accept((Item) i.get());
            }).build());

    private ModItems() {}
}
