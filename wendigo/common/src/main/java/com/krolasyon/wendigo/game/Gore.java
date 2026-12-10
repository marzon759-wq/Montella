package com.krolasyon.wendigo.game;

import com.krolasyon.wendigo.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Blood on the snow: where something was killed, where it was dragged, where it was eaten. */
public final class Gore {
    private Gore() {}

    /** bodies whose own death we replace with a corpse: taken away on the next tick */
    private static final List<Entity> GONE = new ArrayList<>();

    public static void removeLater(Entity e) { GONE.add(e); }

    public static void tick() {
        if (GONE.isEmpty()) return;
        for (Entity e : GONE) if (!e.isRemoved()) e.discard();
        GONE.clear();
    }

    /** n stains scattered round a point */
    public static void splatter(ServerLevel l, Vec3 at, int n, double r) {
        RandomSource rnd = l.random;
        stain(l, at.x, at.y, at.z);
        for (int i = 0; i < n; i++) stain(l, at.x + rnd.nextGaussian() * r, at.y, at.z + rnd.nextGaussian() * r);
    }

    /** a dragged line of blood from a to b */
    public static void trail(ServerLevel l, Vec3 a, Vec3 b) {
        double d = a.distanceTo(b);
        RandomSource rnd = l.random;
        for (double s = 0; s < d; s += 1.1 + rnd.nextDouble() * 0.8) {
            Vec3 p = a.lerp(b, s / d);
            stain(l, p.x + rnd.nextGaussian() * 0.3, p.y, p.z + rnd.nextGaussian() * 0.3);
        }
    }

    /** blood on whatever ground is at x, z near height y */
    public static boolean stain(ServerLevel l, double x, double y, double z) {
        BlockPos p = BlockPos.containing(x, y + 1.5, z);
        for (int i = 0; i < 5; i++, p = p.below()) {
            BlockState s = l.getBlockState(p);
            BlockState below = l.getBlockState(p.below());
            if (s.is(ModBlocks.BLOOD.get()) || s.is(ModBlocks.BLOODY_SNOW.get())) return false;
            if (s.is(Blocks.SNOW) && s.getValue(SnowLayerBlock.LAYERS) <= 3) {
                l.setBlock(p, ModBlocks.BLOODY_SNOW.get().defaultBlockState(), 2);
                return true;
            }
            boolean open = s.isAir() || (s.canBeReplaced() && s.getFluidState().isEmpty());
            if (open && !below.isAir() && below.isFaceSturdy(l, p.below(), Direction.UP)) {
                l.setBlock(p, (below.is(Blocks.SNOW_BLOCK) || below.is(Blocks.POWDER_SNOW) ? ModBlocks.BLOODY_SNOW : ModBlocks.BLOOD).get().defaultBlockState(), 2);
                return true;
            }
        }
        return false;
    }
}
