package com.krolasyon.nightdebt.registry;

import com.krolasyon.nightdebt.NightDebt;
import com.krolasyon.nightdebt.block.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, NightDebt.MODID);
    public static final List<RegistryObject<Block>> WITH_ITEM = new ArrayList<>();

    private static RegistryObject<Block> reg(String name, Supplier<Block> b, boolean item) {
        RegistryObject<Block> r = BLOCKS.register(name, b);
        if (item) WITH_ITEM.add(r);
        return r;
    }

    /** the stuff the night is made of when it is kept too long: black, cold, faintly starred */
    public static final RegistryObject<Block> NIGHT_STONE = reg("night_stone", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK).strength(2.5f, 9f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE)), true);
    public static final RegistryObject<Block> EXTINGUISHED_BED = reg("extinguished_bed", () -> new FacingBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD).strength(0.4f).sound(SoundType.WOOD).noOcclusion(), FacingBlock.BED), true);
    public static final RegistryObject<Block> SEAL_LANTERN = reg("seal_lantern", () -> new SealLanternBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(1.5f).sound(SoundType.LANTERN).lightLevel(s -> 15).noOcclusion()), true);
    public static final RegistryObject<Block> DEAD_TORCH = reg("dead_torch", () -> new FacingBlock(BlockBehaviour.Properties.of()
            .noCollission().instabreak().sound(SoundType.WOOD), FacingBlock.TORCH), false);
    public static final RegistryObject<Block> DEAD_WALL_TORCH = reg("dead_wall_torch", () -> new FacingBlock(BlockBehaviour.Properties.of()
            .noCollission().instabreak().sound(SoundType.WOOD), FacingBlock.WALL_TORCH), false);
    public static final RegistryObject<Block> VAULT_DOOR = reg("vault_door", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK).strength(-1f, 3600000f).sound(SoundType.DEEPSLATE).lightLevel(s -> 3)), false);

    private ModBlocks() {}
}
