package com.krolasyon.wendigo.registry;

import com.krolasyon.wendigo.WendigoMod;
import com.krolasyon.wendigo.block.BloodBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, WendigoMod.MODID);

    private static BlockBehaviour.Properties stain(MapColor c, SoundType s) {
        return BlockBehaviour.Properties.of().mapColor(c).noCollission().instabreak().noOcclusion().randomTicks().replaceable()
                .sound(s).pushReaction(PushReaction.DESTROY).noLootTable();
    }

    /** blood splashed on bare ground */
    public static final RegistryObject<Block> BLOOD = BLOCKS.register("blood", () -> new BloodBlock(stain(MapColor.COLOR_RED, SoundType.SLIME_BLOCK), false));
    /** blood soaked into a thin layer of snow */
    public static final RegistryObject<Block> BLOODY_SNOW = BLOCKS.register("bloody_snow", () -> new BloodBlock(stain(MapColor.COLOR_RED, SoundType.SNOW), true));

    private ModBlocks() {}
}
