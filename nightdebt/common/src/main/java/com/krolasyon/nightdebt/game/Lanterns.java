package com.krolasyon.nightdebt.game;

import com.krolasyon.nightdebt.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Where the Seal Lanterns burn: on the ground, or in a player's hand. */
public final class Lanterns {
    private Lanterns() {}

    /** the nearest seal lantern within r of a place, or a player carrying one there; null if none */
    public static Vec3 near(Level level, BlockPos at, int r, Player carrier) {
        if (carrier != null && carrier.distanceToSqr(Vec3.atCenterOf(at)) < (r - 2) * (r - 2)
                && (carrier.getMainHandItem().is(ModBlocks.SEAL_LANTERN.get().asItem()) || carrier.getOffhandItem().is(ModBlocks.SEAL_LANTERN.get().asItem())))
            return carrier.position();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        Vec3 best = null;
        double bd = Double.MAX_VALUE;
        for (int y = -5; y <= 5; y++)
            for (int x = -r; x <= r; x++)
                for (int z = -r; z <= r; z++) {
                    m.set(at.getX() + x, at.getY() + y, at.getZ() + z);
                    if (level.getBlockState(m).is(ModBlocks.SEAL_LANTERN.get())) {
                        double d = x * x + z * z + y * y;
                        if (d < bd && d <= r * r) { bd = d; best = Vec3.atCenterOf(m); }
                    }
                }
        return best;
    }
}
