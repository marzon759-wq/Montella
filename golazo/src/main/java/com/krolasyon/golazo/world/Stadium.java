package com.krolasyon.golazo.world;

import com.krolasyon.golazo.Golazo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * The shape of the stadium. Everything is worked out from the distance to the pitch, so the builder and the crowd
 * agree on where the seats are. Local coordinates: the pitch's centre is 0,0 and its grass is the layer y = -1.
 */
public final class Stadium {
    public static final int INX = 59, INZ = 39, ROWS = 13, DEPTH = ROWS * 2, HX = INX + DEPTH + 2, HZ = INZ + DEPTH + 2, ROOF = ROWS + 8;

    private Stadium() {}

    /** how far a block column lies behind the front of the stand; negative inside */
    private static int depth(int x, int z) { return Math.max((x < 0 ? -x - 1 : x) - INX, (z < 0 ? -z - 1 : z) - INZ); }

    private static boolean aisle(int x, int z) {
        int ax = (x < 0 ? -x - 1 : x) - INX, az = (z < 0 ? -z - 1 : z) - INZ;
        int along = ax > az ? (z < 0 ? -z - 1 : z) : (x < 0 ? -x - 1 : x);
        return along % 15 == 14 || Math.abs(ax - az) < 2 && ax > 0;
    }

    private static Direction towards(int x, int z) {
        int ax = (x < 0 ? -x - 1 : x) - INX, az = (z < 0 ? -z - 1 : z) - INZ;
        return ax > az ? x < 0 ? Direction.EAST : Direction.WEST : z < 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /** x, y, z of someone sitting there, and the way they look (degrees, 0 = +z) */
    public static List<float[]> seats() {
        List<float[]> l = new ArrayList<>();
        for (int x = -HX; x < HX; x++) for (int z = -HZ; z < HZ; z++) {
            int d = depth(x, z);
            if (d < 0 || d >= DEPTH || d % 2 == 0 || aisle(x, z)) continue;
            l.add(new float[]{x + .5f, d / 2 + 1 + .42f, z + .5f, towards(x, z).toYRot()});
        }
        return l;
    }

    public static void build(ServerLevel level, BlockPos c) {
        long t = System.nanoTime();
        BlockState light = s("pitch_light"), dark = s("pitch_dark"), run = s("runoff"), stand = s("stand"), deep = s("stand_dark"), roof = s("roof"), lamp = s("floodlight"), air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int n = 0;
        for (int x = -HX; x < HX; x++) for (int z = -HZ; z < HZ; z++) {
            int d = depth(x, z);
            boolean near = z > INZ && depth(x, z) == z - INZ && Math.abs(x) < INX;
            // clear what was there
            int top = ROOF + 3;
            for (int y = 0; y < top; y++) { p.set(c.getX() + x, c.getY() + y, c.getZ() + z); if (!level.getBlockState(p).isAir()) level.setBlock(p, air, 18); }
            p.set(c.getX() + x, c.getY() - 1, c.getZ() + z);
            if (d < 0) {
                boolean in = x >= -50 && x < 50 && z >= -32 && z < 32;
                level.setBlock(p, in ? Math.floorMod(Math.floorDiv(x, 5), 2) == 0 ? light : dark : run, 18); n++;
                continue;
            }
            level.setBlock(p, deep, 18);
            if (d < DEPTH) {
                int h = d / 2 + 1;
                put(level, p, c, x, h - 1, z, d == 0 ? deep : stand); n++;
                if (h > 1) put(level, p, c, x, h - 2, z, deep);
                if (d % 2 == 1 && !aisle(x, z)) {
                    String col = (d / 2) % 13 == 6 ? "seat_white" : Math.floorMod((Math.abs(x) + 7) / 15 + (Math.abs(z) + 7) / 15, 2) == 0 ? "seat_red" : (d / 2) < 6 ? "seat_red" : "seat_gray";
                    put(level, p, c, x, h, z, s(col).setValue(SeatBlock.FACING, towards(x, z)));
                }
            } else {
                for (int y = 0; y < ROOF; y++) put(level, p, c, x, y, z, y > ROWS + 2 && y < ROOF - 1 && Math.floorMod(x + z, 9) != 0 ? Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState() : y % 7 == 6 ? roof : deep);
            }
            // the roof reaches over the back rows; its front edge carries the lights
            if (d >= DEPTH / 2 - 3 && !near) {
                put(level, p, c, x, ROOF, z, d == DEPTH / 2 - 3 ? lamp : roof);
                if (d == DEPTH / 2 - 3) put(level, p, c, x, ROOF + 1, z, roof);
                if (d == DEPTH / 2 + 5 && Math.floorMod(x + z, 6) == 0) put(level, p, c, x, ROOF - 1, z, lamp);
            }
        }
        Golazo.LOG.info("stadium built at {} in {} ms", c, (System.nanoTime() - t) / 1000000);
    }

    private static BlockState s(String n) { return Golazo.B.get(n).get().defaultBlockState(); }
    private static void put(ServerLevel l, BlockPos.MutableBlockPos p, BlockPos c, int x, int y, int z, BlockState s) { l.setBlock(p.set(c.getX() + x, c.getY() + y, c.getZ() + z), s, 18); }
}
