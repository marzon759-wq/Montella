package com.krolasyon.bloodsea2.registry;

import com.krolasyon.bloodsea2.BloodSea2;
import com.krolasyon.bloodsea2.compat.Compat;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BloodSea2.MODID);
    /** blocks that get a block item */
    public static final List<RegistryObject<Block>> WITH_ITEM = new ArrayList<>();

    private static BlockBehaviour.Properties bone() { return BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(2.0f).sound(SoundType.BONE_BLOCK); }
    private static BlockBehaviour.Properties meat() { return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(0.8f).sound(SoundType.SLIME_BLOCK); }
    private static BlockBehaviour.Properties stone() { return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.0f, 9f).sound(SoundType.DEEPSLATE); }

    private static RegistryObject<Block> reg(String name, Supplier<Block> s) {
        RegistryObject<Block> r = BLOCKS.register(name, s);
        WITH_ITEM.add(r);
        return r;
    }

    public static final RegistryObject<Block> BLOOD = BLOCKS.register("blood", () -> Compat.liquidBlock(ModFluids.BLOOD,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).replaceable().noCollission().strength(100f).pushReaction(PushReaction.DESTROY).noLootTable().liquid()));

    // ---- the Bone Reach
    public static final RegistryObject<Block> BONE_MUD = reg("bone_mud", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BLACK).strength(0.6f).sound(SoundType.MUD)));
    public static final RegistryObject<Block> MUD_LAYER = reg("mud_layer", () -> new com.krolasyon.bloodsea2.block.MudLayerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BLACK).strength(0.5f).sound(SoundType.MUD).noOcclusion()));
    public static final RegistryObject<Block> BONE_COLLIDER = BLOCKS.register("bone_collider", () -> new com.krolasyon.bloodsea2.block.BoneColliderBlock(BlockBehaviour.Properties.of().strength(-1f, 3600000f).noOcclusion().noLootTable()));
    // ---- the sea floor
    public static final RegistryObject<Block> CLOT = reg("clot", () -> new Block(meat().strength(1.0f)));
    public static final RegistryObject<Block> FLESH = reg("flesh", () -> new Block(meat()));
    public static final RegistryObject<Block> EDGE_STONE = reg("edge_stone", () -> new Block(stone()));
    public static final RegistryObject<Block> LIGHTHOUSE_WALL = reg("lighthouse_wall", () -> new Block(stone().mapColor(MapColor.SNOW).sound(SoundType.STONE)));
    public static final RegistryObject<Block> LIGHTHOUSE_LAMP = reg("lighthouse_lamp", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(1f).sound(SoundType.GLASS).lightLevel(s -> 15)));
    public static final RegistryObject<Block> LAMP = reg("lamp", () -> new com.krolasyon.bloodsea2.block.LampBlock(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD)
            .strength(-1f, 3600000f).sound(SoundType.GLASS).noOcclusion().lightLevel(s -> s.getValue(com.krolasyon.bloodsea2.block.LampBlock.LIT) ? 15 : 3)));
    // ---- the Red Shore
    public static final RegistryObject<Block> OIL_CAN = reg("oil_can", () -> new com.krolasyon.bloodsea2.block.ShapedBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
            .strength(-1f, 3600000f).sound(SoundType.LANTERN).noOcclusion().lightLevel(s -> 7), 4, 0, 4, 12, 12, 12));
    public static final RegistryObject<Block> RADIO = reg("radio", () -> new com.krolasyon.bloodsea2.block.ShapedBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
            .strength(-1f, 3600000f).sound(SoundType.METAL).noOcclusion().lightLevel(s -> 4), 2, 0, 4, 14, 9, 12));
    public static final RegistryObject<Block> WATER_TANK = reg("water_tank", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
            .strength(-1f, 3600000f).sound(SoundType.WOOD)));
    public static final RegistryObject<Block> HEART = reg("heart_flesh", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
            .strength(-1f, 3600000f).sound(SoundType.SLIME_BLOCK).lightLevel(s -> 5)));
    public static final RegistryObject<Block> HAIR = reg("hair", () -> new com.krolasyon.bloodsea2.block.ShapedBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
            .strength(0.1f).sound(SoundType.WET_GRASS).noCollission().noOcclusion().replaceable(), 2, 0, 2, 14, 13, 14));
    public static final RegistryObject<Block> HAIR_MAT = reg("hair_mat", () -> new com.krolasyon.bloodsea2.block.ShapedBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
            .strength(0.1f).sound(SoundType.WET_GRASS).noCollission().noOcclusion().replaceable(), 0, 0, 0, 16, 1, 16));

    private ModBlocks() {}
}
