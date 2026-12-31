package com.krolasyon.tidebell.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** Copies chunks out of the hand-built map in {@link SeaMap}. */
public class SeaGenerator extends ChunkGenerator {
    public static final Codec<SeaGenerator> CODEC = RecordCodecBuilder.create(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource)).apply(i, SeaGenerator::new));

    public SeaGenerator(BiomeSource s) { super(s); }
    @Override protected Codec<? extends ChunkGenerator> codec() { return CODEC; }
    @Override public void applyCarvers(WorldGenRegion r, long s, RandomState rs, BiomeManager b, StructureManager sm, ChunkAccess c, GenerationStep.Carving st) {}
    @Override public void buildSurface(WorldGenRegion r, StructureManager sm, RandomState rs, ChunkAccess c) {}
    @Override public void spawnOriginalMobs(WorldGenRegion r) {}
    @Override public int getGenDepth() { return SeaMap.H; }
    @Override public int getSeaLevel() { return 0; }
    @Override public int getMinY() { return 0; }
    @Override public int getBaseHeight(int x, int z, Heightmap.Types t, LevelHeightAccessor h, RandomState rs) { return SeaMap.get().top(x, z) + 1; }
    @Override public void addDebugScreenInfo(List<String> info, RandomState rs, BlockPos p) {}

    @Override public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor h, RandomState rs) {
        BlockState[] c = new BlockState[SeaMap.H];
        for (int y = 0; y < c.length; y++) c[y] = SeaMap.get().at(x, y, z);
        return new NoiseColumn(0, c);
    }

    @Override public CompletableFuture<ChunkAccess> fillFromNoise(Executor ex, Blender b, RandomState rs, StructureManager sm, ChunkAccess c) {
        return CompletableFuture.supplyAsync(() -> {
            SeaMap m = SeaMap.get();
            Heightmap a = c.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG), s = c.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
            int bx = c.getPos().getMinBlockX(), bz = c.getPos().getMinBlockZ();
            for (int y = 0; y < SeaMap.H; y++) {
                var sec = c.getSection(c.getSectionIndex(y));
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                    BlockState st = m.at(bx + x, y, bz + z);
                    if (st.isAir()) continue;
                    sec.setBlockState(x, y & 15, z, st, false);
                    a.update(x, y, z, st); s.update(x, y, z, st);
                }
            }
            return c;
        }, ex);
    }
}
