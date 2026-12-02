package com.krolasyon.bloodsea2.compat;

import com.krolasyon.bloodsea2.BloodSea2;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

public final class WorldCompat {
    private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS = DeferredRegister.create(Registries.CHUNK_GENERATOR, BloodSea2.MODID);
    private static final DeferredRegister<MapCodec<? extends BiomeSource>> SOURCES = DeferredRegister.create(Registries.BIOME_SOURCE, BloodSea2.MODID);

    static {
        GENERATORS.register("blood_sea", () -> SeaGenerator.CODEC);
        SOURCES.register("regions", () -> RegionSource.CODEC);
    }

    private WorldCompat() {}

    public static void register(IEventBus bus) {
        GENERATORS.register(bus);
        SOURCES.register(bus);
    }
}
