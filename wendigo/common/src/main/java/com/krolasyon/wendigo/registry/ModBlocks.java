package com.krolasyon.wendigo.registry;

import com.krolasyon.wendigo.WendigoMod;
import com.krolasyon.wendigo.block.BloodBlock;
import com.krolasyon.wendigo.block.ClawBlock;
import com.krolasyon.wendigo.block.TrackBlock;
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

    /** its hoof print in the snow */
    public static final RegistryObject<Block> TRACK = BLOCKS.register("track", () -> new TrackBlock(stain(MapColor.SNOW, SoundType.SNOW)));
    /** claw marks gouged into a tree */
    public static final RegistryObject<Block> CLAW_MARKS = BLOCKS.register("claw_marks", () -> new ClawBlock(stain(MapColor.WOOD, SoundType.WOOD)));
    /** the gut a carcass hangs by from a branch (never placed: only drawn) */
    public static final RegistryObject<Block> SINEW = BLOCKS.register("sinew", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
            .noCollission().instabreak().noOcclusion().noLootTable()));

    private ModBlocks() {}
}
