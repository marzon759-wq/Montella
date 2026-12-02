package com.krolasyon.bloodsea2.world;

import com.krolasyon.bloodsea2.block.BonePropBlock;
import com.krolasyon.bloodsea2.registry.ModBlocks;
import com.krolasyon.bloodsea2.registry.ModProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

import static com.krolasyon.bloodsea2.world.Regions.*;

/**
 * Every block of the Red Shore, column by column. One function decides a column (used by the chunk generator and by
 * height queries alike), so the sea is always the same and nothing depends on neighbouring chunks: the islands, the
 * wreck of the Margaret, the four lighthouses and everything on the islands are all worked out here.
 */
public final class SeaShape {
    public static final int HEIGHT = 384;
    private static final long S = 9127;

    private SeaShape() {}

    private static BlockState st(net.minecraftforge.registries.RegistryObject<Block> b) { return b.get().defaultBlockState(); }

    private static BlockState log(Block b, Direction.Axis a) { return b.defaultBlockState().setValue(RotatedPillarBlock.AXIS, a); }

    private static void put(BlockState[] col, int y, BlockState s) {
        int i = y - MIN_Y;
        if (i >= 0 && i < col.length) col[i] = s;
    }

    private static BlockState get(BlockState[] col, int y) {
        int i = y - MIN_Y;
        return i >= 0 && i < col.length ? col[i] : null;
    }

    private static void fill(BlockState[] col, int y0, int y1, BlockState s) {
        for (int y = Math.max(y0, MIN_Y); y <= y1; y++) put(col, y, s);
    }

    private static double d2(double x, double z, double ox, double oz) { return Math.sqrt((x - ox) * (x - ox) + (z - oz) * (z - oz)); }

    // ================================================================== the islands' ground
    /** how far inside an island a column is: >0 is land (1 at the middle), <0 is sea (-1 well out) */
    static double inland(Isle i, double x, double z) {
        double a = Math.atan2(z - i.z(), x - i.x());
        double R = i.r() * (1 + 0.22 * Noise.value(Math.cos(a) * 40 + i.x(), Math.sin(a) * 40 + i.z(), 18, S + i.x() * 7L + i.z()))
                + Noise.value(x, z, 9, S + 3) * 2.2;
        return 1 - i.dist(x, z) / R;
    }

    /** the height of the island's ground (the top block), or Integer.MIN_VALUE where there is none */
    public static int ground(Isle i, double x, double z) {
        if (i == REEF) {
            int best = Integer.MIN_VALUE;
            double e = inland(i, x, z);
            if (e > 0) best = SEA + 1 + (int) (Math.pow(e, 0.7) * 5 + Noise.fbm(x, z, 14, S + 41) * 1.2);
            for (double[] o : REEF_ISLETS) {
                double d = d2(x, z, o[0], o[1]);
                double r = o[2] * (1 + 0.25 * Noise.value(x, z, 7, S + 42));
                double ee = 1 - d / r;
                if (ee > 0) best = Math.max(best, SEA + 1 + (int) (Math.pow(ee, 0.8) * 3.4));
            }
            return best;
        }
        double e = inland(i, x, z);
        if (e <= 0) return Integer.MIN_VALUE;
        if (i == EYE) {
            // a high table of black stone; it slopes up gently only on its east side, toward the other islands
            double a = Math.atan2(z - i.z(), x - i.x());
            double ramp = 0.12 + 0.45 * Math.max(0, Math.cos(a));
            double t = Math.min(1, e / ramp);
            return SEA + 1 + (int) (Math.pow(t, ramp > 0.3 ? 1.1 : 0.35) * 17 + Noise.fbm(x, z, 20, S + 43) * 2 * t);
        }
        double hill = i == BONE ? 13 : 9;
        return SEA + (int) (1 + Math.pow(e, 0.75) * hill + Noise.fbm(x, z, 22, S + 44 + i.z()) * 3 * e);
    }

    /** the ground under a column with nothing built on it */
    public static int groundAt(double x, double z) {
        for (Isle i : ISLES) {
            int g = ground(i, x, z);
            if (g != Integer.MIN_VALUE) return g;
        }
        return Integer.MIN_VALUE;
    }

    // ================================================================== what stands on the islands
    /** a lamp-oil can, waiting on an island */
    public record Oil(String isle, int x, int z) {}

    /** a small hut: walls, a roof, one doorway */
    record Hut(int x, int z, int hx, int hz, int h, Direction door, String kind) {}

    public static final Oil[] OIL = {
            // Wreck Isle: in the hold of the Margaret, by the old campfire, in the shed under the lighthouse
            new Oil("wreck", -3, 37), new Oil("wreck", -20, -12), new Oil("wreck", 19, -14),
            // Bone Isle: in the bone huts
            new Oil("bone", -28, -418), new Oil("bone", 30, -436), new Oil("bone", -6, -392),
            // the Hair Reef: on the outer islets
            new Oil("reef", 470, 70), new Oil("reef", 448, 196), new Oil("reef", 372, 92),
            // Eye Isle: in the shrines along the top
            new Oil("eye", -399, 112), new Oil("eye", -432, 108), new Oil("eye", -448, 150)};

    static final Hut[] HUTS = {
            new Hut(19, -14, 3, 3, 4, Direction.WEST, "shed"),
            new Hut(-28, -418, 3, 3, 4, Direction.EAST, "bone"), new Hut(30, -436, 3, 4, 4, Direction.WEST, "bone"),
            new Hut(-6, -392, 4, 3, 4, Direction.SOUTH, "bone"), new Hut(16, -404, 3, 3, 4, Direction.SOUTH, "bone"),
            new Hut(-399, 112, 3, 3, 5, Direction.EAST, "shrine"), new Hut(-416, 134, 3, 3, 5, Direction.EAST, "shrine"),
            new Hut(-432, 108, 3, 3, 5, Direction.NORTH, "shrine"), new Hut(-448, 150, 3, 3, 5, Direction.EAST, "shrine"),
            new Hut(-470, 100, 3, 3, 5, Direction.EAST, "shrine")};

    public static Isle isleOf(String key) { return Regions.isle(key); }

    /** the height an oil can stands at */
    public static int oilY(Oil o) {
        for (Hut h : HUTS) if (h.x() == o.x() && h.z() == o.z()) return base(h.x(), h.z()) + 1;
        if (o.isle().equals("wreck") && Math.abs(o.x() - SHIP_X) <= SHIP_L && Math.abs(o.z() - SHIP_Z) <= 8) return holdFloor() + 1;
        // the old camp's ground is levelled to its middle
        if (d2(o.x(), o.z(), -18, -8) < 7) return base(-18, -8) + 1;
        int g = groundAt(o.x(), o.z());
        return (g == Integer.MIN_VALUE ? SEA : g) + 1;
    }

    public static BlockPos oilPos(Oil o) { return new BlockPos(o.x(), oilY(o), o.z()); }

    /** the floor of a hut or a lighthouse: the ground at its middle, so it sits level */
    private static final java.util.Map<Long, Integer> BASE = new java.util.concurrent.ConcurrentHashMap<>();

    static int base(int x, int z) {
        return BASE.computeIfAbsent(((long) x << 32) ^ (z & 0xffffffffL), k -> {
            int g = groundAt(x, z);
            return g == Integer.MIN_VALUE ? SEA + 1 : g;
        });
    }

    // ================================================================== a column
    /** fills one column; returns nothing interesting (kept for the generator) */
    public static boolean column(int x, int z, BlockState[] col) {
        java.util.Arrays.fill(col, null);
        BlockState blood = st(ModBlocks.BLOOD);

        // the sea bed: deep everywhere, deeper toward the Deep, rising to meet the islands
        double floorF = 30 + 7 * Noise.fbm(x, z, 90, S + 1);
        double dd = d2(x, z, DEEP_X, DEEP_Z);
        if (dd < 160) floorF -= (160 - dd) / 160 * 60;
        for (Isle i : ISLES) {
            double e = i == REEF ? reefNear(x, z) : inland(i, x, z);
            if (e > -0.9) floorF = Math.max(floorF, SEA - 1 + e * 14);
        }
        int floor = (int) Math.min(SEA - 1, floorF);
        put(col, MIN_Y, Blocks.BEDROCK.defaultBlockState());
        fill(col, MIN_Y + 1, floor - 6, st(ModBlocks.EDGE_STONE));
        fill(col, floor - 5, floor - 1, st(ModBlocks.FLESH));
        put(col, floor, st(ModBlocks.CLOT));
        fill(col, floor + 1, SEA, blood);

        Region reg = Regions.at(x, z);
        Isle isle = Regions.isle(reg);
        if (isle != null) {
            int g = ground(isle, x, z);
            if (g != Integer.MIN_VALUE) land(isle, x, z, g, col);
            else shallows(isle, x, z, floor, col);
            huts(x, z, col);
            Isle li = isle;
            lighthouse(li.lx(), li.lz(), x, z, col);
            if (isle == WRECK) wreck(x, z, col);
            for (Oil o : OIL) if (o.x() == x && o.z() == z) put(col, oilY(o), st(ModBlocks.OIL_CAN));
        } else if (reg == Region.DEEP) deep(x, z, floor, col);
        else open(x, z, floor, col);
        return false;
    }

    private static double reefNear(double x, double z) {
        double best = inland(REEF, x, z);
        for (double[] o : REEF_ISLETS) best = Math.max(best, 1 - d2(x, z, o[0], o[1]) / o[2]);
        return best;
    }

    static int topSolid(BlockState[] col) {
        for (int i = col.length - 1; i >= 0; i--) if (col[i] != null && col[i].getBlock() != ModBlocks.BLOOD.get()) return MIN_Y + i;
        return MIN_Y;
    }

    // ---------------------------------------------------------------- the ground of each island
    private static final String[] GROUND = {"skull", "skull", "skull_side", "skull_side", "bone_pile", "bone_pile", "ribs", "ribs",
            "skeleton", "skeleton", "spine", "ribcage", "skull_heap", "hand"};
    private static final String[] FLOAT = {"skull_sunk", "skull_sunk", "ribs_sunk", "skeleton_sunk", "hand", "hand"};

    static BlockState prop(String name, int x, int z, boolean blood) {
        Direction[] dirs = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        return ModProps.get(name).defaultBlockState().setValue(BonePropBlock.FACING, dirs[(int) (Noise.rand(x, z, S + 90) * 4)])
                .setValue(BonePropBlock.BLOODLOGGED, blood);
    }

    private static String pick(String[] list, int x, int z, long salt) { return list[(int) (Noise.rand(x, z, salt) * list.length)]; }

    private static void land(Isle i, int x, int z, int g, BlockState[] col) {
        double e = i == REEF ? reefNear(x, z) : inland(i, x, z);
        boolean beach = g <= SEA + 1 || e < 0.1;
        double r = Noise.rand(x, z, S + 60);
        switch (i.region()) {
            case WRECK -> {
                fill(col, SEA - 4, g - 1, Blocks.RED_SANDSTONE.defaultBlockState());
                if (beach) put(col, g, Blocks.RED_SAND.defaultBlockState());
                else put(col, g, Noise.fbm(x, z, 12, S + 61) > 0.15 ? Blocks.PODZOL.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState());
                if (!beach) {
                    if (r < 0.05) put(col, g + 1, Blocks.DEAD_BUSH.defaultBlockState());
                    else if (r < 0.065) put(col, g + 1, prop(pick(GROUND, x, z, S + 62), x, z, false));
                    deadTree(x, z, g, col);
                } else if (r < 0.01) put(col, g + 1, prop("skull_side", x, z, false));
                camp(x, z, g, col);
            }
            case BONE -> {
                fill(col, SEA - 4, g - 1, st(ModBlocks.BONE_MUD));
                // the ground is bone: it cracks under your feet, and something hears it
                put(col, g, beach ? st(ModBlocks.BONE_MUD) : Noise.fbm(x, z, 6, S + 63) > -0.2 ? Blocks.BONE_BLOCK.defaultBlockState() : st(ModBlocks.BONE_MUD));
                if (!beach && r < 0.12) put(col, g + 1, prop(pick(GROUND, x, z, S + 64), x, z, false));
                else if (r < 0.03) put(col, g + 1, prop("skull_heap", x, z, false));
                // spines standing out of the ground like fence posts
                if (!beach && Noise.rand(x, z, S + 65) < 0.0015) fill(col, g + 1, g + 2 + (int) (Noise.rand(x, z, S + 66) * 5), Blocks.BONE_BLOCK.defaultBlockState());
            }
            case REEF -> {
                fill(col, SEA - 4, g - 1, st(ModBlocks.FLESH));
                put(col, g, beach ? st(ModBlocks.CLOT) : st(ModBlocks.FLESH));
                if (r < 0.28) put(col, g + 1, st(ModBlocks.HAIR));
                else if (r < 0.3) put(col, g + 1, prop(pick(GROUND, x, z, S + 66), x, z, false));
            }
            case EYE -> {
                fill(col, SEA - 4, g - 1, st(ModBlocks.EDGE_STONE));
                double n = Noise.fbm(x, z, 10, S + 67);
                put(col, g, beach ? Blocks.GRAVEL.defaultBlockState() : n > 0.25 ? Blocks.CALCITE.defaultBlockState() : st(ModBlocks.EDGE_STONE));
                if (!beach && r < 0.02) put(col, g + 1, prop(pick(GROUND, x, z, S + 68), x, z, false));
                obelisk(x, z, g, col);
            }
            default -> {}
        }
    }

    /** the water's edge round an island: what the sea left there */
    private static void shallows(Isle i, int x, int z, int floor, BlockState[] col) {
        double r = Noise.rand(x, z, S + 70);
        if (i == REEF) {
            // her hair: long strands drifting on the surface, all pointing the same way
            double e = reefNear(x, z);
            if (e > -0.6 && Math.abs(Noise.value(x * 0.7 + z * 0.3, z, 5, S + 71)) < 0.08 && r < 0.6) put(col, SEA + 1, st(ModBlocks.HAIR_MAT));
        } else if (r < 0.006) put(col, SEA + 1, prop(pick(FLOAT, x, z, S + 72), x, z, false));
        else if (r < 0.02 && floor > SEA - 4) put(col, floor + 1, prop(pick(GROUND, x, z, S + 73), x, z, true));
    }

    /** dead trees on Wreck Isle: black trunks, a few bare arms */
    private static void deadTree(int x, int z, int g, BlockState[] col) {
        int cell = 11;
        int cx = Math.floorDiv(x, cell), cz = Math.floorDiv(z, cell);
        if (Noise.rand(cx, cz, S + 80) > 0.5) return;
        int tx = cx * cell + 3 + (int) (Noise.rand(cx, cz, S + 81) * (cell - 6)), tz = cz * cell + 3 + (int) (Noise.rand(cx, cz, S + 82) * (cell - 6));
        if (d2(tx, tz, WRECK.lx(), WRECK.lz()) < 9 || d2(tx, tz, 0, 34) < 30 || d2(tx, tz, -18, -8) < 7 || d2(tx, tz, 19, -14) < 7) return;
        int tg = base(tx, tz);
        if (tg <= SEA + 2) return;
        int h = 5 + (int) (Noise.rand(cx, cz, S + 83) * 5);
        Block wood = Blocks.STRIPPED_DARK_OAK_LOG;
        if (x == tx && z == tz) fill(col, tg + 1, tg + h, log(wood, Direction.Axis.Y));
        // arms: out along the four ways, one or two blocks, at different heights
        for (int k = 0; k < 4; k++) {
            if (Noise.rand(cx * 4 + k, cz, S + 84) < 0.35) continue;
            int ox = k == 0 ? 1 : k == 1 ? -1 : 0, oz = k == 2 ? 1 : k == 3 ? -1 : 0;
            int ay = tg + h - 1 - (int) (Noise.rand(cx * 4 + k, cz, S + 85) * 3);
            int len = 1 + (int) (Noise.rand(cx * 4 + k, cz, S + 86) * 2.5);
            for (int s = 1; s <= len; s++)
                if (x == tx + ox * s && z == tz + oz * s) put(col, ay + (s == len ? 1 : 0), log(wood, ox != 0 ? Direction.Axis.X : Direction.Axis.Z));
        }
    }

    /** the survivors' old camp on Wreck Isle: a ring of stones, a dead fire, a lean-to of planks */
    private static void camp(int x, int z, int g, BlockState[] col) {
        int cx = -18, cz = -8;
        double d = d2(x, z, cx, cz);
        if (d > 7) return;
        int b = base(cx, cz);
        for (int y = b + 1; y <= b + 5; y++) put(col, y, null);
        fill(col, g, b, Blocks.COARSE_DIRT.defaultBlockState());
        if (d < 1) put(col, b + 1, Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false));
        else if (d > 1.6 && d < 2.6 && Noise.rand(x, z, S + 87) < 0.7) put(col, b + 1, Blocks.COBBLESTONE_SLAB.defaultBlockState());
        // the lean-to on its north side
        int lx = x - cx, lz = z - cz;
        if (lz >= -6 && lz <= -4 && Math.abs(lx) <= 3) {
            int h = 3 - (lz + 6);
            if (Math.abs(lx) == 3 && lz == -6) fill(col, b + 1, b + 3, log(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Y));
            put(col, b + 1 + h, Blocks.SPRUCE_SLAB.defaultBlockState());
        }
        if (lx == 2 && lz == -4) put(col, b + 1, Blocks.BARREL.defaultBlockState());
        if (lx == -2 && lz == -5) put(col, b + 1, Blocks.RED_WOOL.defaultBlockState());
    }

    /** standing stones on Eye Isle, each with an eye cut in it */
    private static void obelisk(int x, int z, int g, BlockState[] col) {
        int cell = 17;
        int cx = Math.floorDiv(x, cell), cz = Math.floorDiv(z, cell);
        if (Noise.rand(cx, cz, S + 88) > 0.45) return;
        int ox = cx * cell + 4 + (int) (Noise.rand(cx, cz, S + 89) * (cell - 8)), oz = cz * cell + 4 + (int) (Noise.rand(cx, cz, S + 90) * (cell - 8));
        if (Math.abs(x - ox) > 1 || Math.abs(z - oz) > 1) return;
        for (Hut h : HUTS) if (d2(ox, oz, h.x(), h.z()) < 8) return;
        if (d2(ox, oz, EYE.lx(), EYE.lz()) < 10) return;
        int b = base(ox, oz);
        if (b < SEA + 8) return;
        int h = 6 + (int) (Noise.rand(cx, cz, S + 91) * 6);
        boolean core = x == ox && z == oz;
        boolean edge = !core && (x == ox || z == oz);
        if (core) fill(col, b + 1, b + h, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
        else if (edge) {
            fill(col, b + 1, b + h - 2, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
            // the eye, on the face toward the lighthouse
            if (z == oz + 1 && x == ox) put(col, b + h - 3, Blocks.SHROOMLIGHT.defaultBlockState());
        } else put(col, b + 1, Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState());
    }

    // ---------------------------------------------------------------- huts, sheds and shrines
    private static void huts(int x, int z, BlockState[] col) {
        for (Hut h : HUTS) {
            int lx = x - h.x(), lz = z - h.z();
            if (Math.abs(lx) > h.hx() + 1 || Math.abs(lz) > h.hz() + 1) continue;
            int b = base(h.x(), h.z());
            boolean in = Math.abs(lx) <= h.hx() && Math.abs(lz) <= h.hz();
            boolean wall = in && (Math.abs(lx) == h.hx() || Math.abs(lz) == h.hz());
            boolean door = switch (h.door()) {
                case EAST -> lx == h.hx() && lz == 0;
                case WEST -> lx == -h.hx() && lz == 0;
                case NORTH -> lz == -h.hz() && lx == 0;
                default -> lz == h.hz() && lx == 0;
            };
            BlockState wallS, roofS, floorS;
            switch (h.kind()) {
                case "bone" -> { wallS = Blocks.BONE_BLOCK.defaultBlockState(); roofS = st(ModBlocks.BONE_MUD); floorS = st(ModBlocks.BONE_MUD); }
                case "shrine" -> { wallS = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(); roofS = Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState(); floorS = Blocks.CALCITE.defaultBlockState(); }
                default -> { wallS = Blocks.SPRUCE_PLANKS.defaultBlockState(); roofS = Blocks.SPRUCE_SLAB.defaultBlockState(); floorS = Blocks.SPRUCE_PLANKS.defaultBlockState(); }
            }
            if (!in) {
                // a step of ground round it so it does not hang over a slope
                int g = topSolid(col);
                if (g < b) fill(col, g, b, h.kind().equals("shed") ? Blocks.COARSE_DIRT.defaultBlockState() : floorS);
                continue;
            }
            for (int y = b + 1; y <= b + h.h() + 2; y++) put(col, y, null);
            int g = topSolid(col);
            fill(col, Math.min(g, b - 3), b, floorS);
            if (h.kind().equals("shrine")) {
                // shrines are open: four pillars and a heavy roof - shade, and nothing more
                boolean corner = Math.abs(lx) == h.hx() && Math.abs(lz) == h.hz();
                boolean side = wall && (Math.abs(lx) == h.hx() ? Math.abs(lz) % 3 == 0 : Math.abs(lx) % 3 == 0);
                if (corner || side) fill(col, b + 1, b + h.h(), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                fill(col, b + h.h() + 1, b + h.h() + 1, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                if (!wall) put(col, b + h.h() + 2, roofS);
                continue;
            }
            if (wall && !door) {
                fill(col, b + 1, b + h.h(), wallS);
                // a gap here and there: boards gone, bones fallen out
                if (Noise.rand(x, z, S + 100) < 0.18) put(col, b + 2, null);
            } else if (wall) put(col, b + h.h(), wallS);
            boolean hole = Noise.rand(x, z, S + 101) < 0.12;
            if (!hole) put(col, b + h.h() + 1, roofS);
            if (!wall && h.kind().equals("bone") && Noise.rand(x, z, S + 102) < 0.18) put(col, b + 1, prop(pick(GROUND, x, z, S + 103), x, z, false));
        }
    }

    // ---------------------------------------------------------------- the lighthouses
    static final int TOWER = 30;

    /** the floor of a lighthouse's lamp room */
    public static int lampY(Isle i) { return base(i.lx(), i.lz()) + TOWER + 1; }

    public static BlockPos lampPos(Isle i) { return new BlockPos(i.lx(), lampY(i) + 2, i.lz()); }

    private static void lighthouse(int cx, int cz, int x, int z, BlockState[] col) {
        double d = d2(x, z, cx, cz);
        if (d > 8.5) return;
        int b = base(cx, cz);
        int top = b + TOWER + 1;                  // the lamp room's floor
        BlockState wall = st(ModBlocks.LIGHTHOUSE_WALL), red = Blocks.RED_TERRACOTTA.defaultBlockState();
        BlockState stair = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        // the rock it stands on
        if (d < 8.5) {
            int g = topSolid(col);
            if (g < b) fill(col, g, b, Blocks.STONE_BRICKS.defaultBlockState());
            if (d < 7.5) {
                for (int y = b + 1; y <= top + 8; y++) put(col, y, null);
                put(col, b, Blocks.STONE_BRICKS.defaultBlockState());
            }
        }
        if (d < 4.5) {
            boolean shell = d >= 3.5;
            double a = Math.atan2(z - cz, x - cx);              // -pi..pi
            int dir = Math.floorMod((int) Math.round((a + Math.PI) / (Math.PI * 2) * 16), 16);
            for (int y = b + 1; y < top; y++) {
                if (shell) {
                    // bands of red; a door facing the island's middle; slit windows up the tower
                    boolean band = ((y - b) / 5) % 2 == 1;
                    put(col, y, band ? red : wall);
                } else if (d < 1.2) put(col, y, wall);         // the newel post the stair winds round
            }
            if (shell) {
                // door: toward the middle of the island the tower stands on
                Isle isle = null;
                for (Isle i : ISLES) if (i.lx() == cx && i.lz() == cz) isle = i;
                double ta = isle == null ? 0 : Math.atan2(isle.z() - cz, isle.x() - cx);
                double off = Math.abs(Math.atan2(Math.sin(a - ta), Math.cos(a - ta)));
                if (off < 0.3) { put(col, b + 1, null); put(col, b + 2, null); }
                // slit windows
                for (int k = 1; k <= 5; k++) if (Math.abs(Math.atan2(Math.sin(a - ta - k * 1.3), Math.cos(a - ta - k * 1.3))) < 0.18) put(col, b + 2 + k * 5, null);
            }
            if (!shell && d >= 1.2) {
                // the spiral stair: one block higher every sixteenth of a turn
                for (int s = dir; s < TOWER; s += 16) {
                    int y = b + 1 + s;
                    if (y < top) put(col, y, stair);
                }
            }
            // the lamp room floor, open over the last steps
            // (the last four steps are 26..29, i.e. the second turn's sixteenths 10..13)
            boolean opening = !shell && d >= 1.2 && dir >= TOWER - 20 && dir <= TOWER - 17;
            if (!opening) put(col, top, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        }
        // the gallery round the lamp room
        if (d >= 4.5 && d < 6.5) put(col, top, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        if (d >= 5.6 && d < 6.5) put(col, top + 1, Blocks.IRON_BARS.defaultBlockState());
        // the lamp room: glass all round, the lamp in the middle, a black cap
        if (d >= 3.3 && d < 4.5) {
            fill(col, top + 1, top + 3, Blocks.TINTED_GLASS.defaultBlockState());
            // a way out to the gallery
            double a = Math.atan2(z - cz, x - cx);
            if (Math.abs(a - 1.0) < 0.25) { put(col, top + 1, null); put(col, top + 2, null); }
        }
        if (d < 1.2) put(col, top + 1, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        if (d < 0.5) put(col, top + 2, st(ModBlocks.LAMP));
        if (d < 5.2) put(col, top + 4, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        if (d < 3.6) put(col, top + 5, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        if (d < 1.8) put(col, top + 6, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        if (d < 0.8) put(col, top + 7, Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    // ---------------------------------------------------------------- the Margaret
    /** the wreck lies along x on Wreck Isle's south beach, keeled over toward the sea */
    static final int SHIP_X = 0, SHIP_Z = 36, SHIP_L = 24;

    public static BlockPos radioPos() { return new BlockPos(SHIP_X + 18, shipDeck(SHIP_X + 18, SHIP_Z) + 2, SHIP_Z); }

    static int shipDeck(int x, int z) { return SEA + 5 + (int) Math.floor((z - SHIP_Z) * -0.22); }

    static int holdFloor() { return SEA - 2; }

    public static int holdFloorY() { return holdFloor(); }

    private static void wreck(int x, int z, BlockState[] col) {
        int u = x - SHIP_X, v = z - SHIP_Z;
        if (Math.abs(u) > SHIP_L + 1) return;
        double t = (double) u / SHIP_L;
        double hw = 7.2 * Math.pow(Math.max(0, 1 - t * t), 0.45) * (u > 0 ? 1 : 1 - 0.25 * t * t);
        int deck = shipDeck(x, z);
        // the storm piled sand against her landward side: a dune you can walk up onto the deck
        if (v < -hw - 0.5 && u >= 2 && u <= 8) {
            double k = -v - hw;
            int h = (int) (deck - k * 0.8);
            int g = topSolid(col);
            if (h > g) fill(col, g, h, Blocks.RED_SAND.defaultBlockState());
            return;
        }
        if (Math.abs(v) > hw + 0.5) return;
        int keel = SEA - 4 + (int) (Math.abs(v) / Math.max(1, hw) * 3);
        boolean side = Math.abs(v) > hw - 1.1;
        BlockState plank = Noise.rand(x, z, S + 110) < 0.3 ? Blocks.MANGROVE_PLANKS.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState();
        // the hull breached on the sea side, amidships, and her rail broken where the dune is
        boolean breach = v > 0 && Math.abs(u + 3) < 4 && side;
        boolean railGone = v < 0 && u >= 2 && u <= 8;
        boolean deckHole = (Math.abs(u + 2) < 4 && Math.abs(v) < hw - 2 && Noise.rand(x, z, S + 111) < 0.85) || (u == -3 && v == 1);
        for (int y = keel; y <= deck + 7; y++) put(col, y, null);
        int hf = holdFloor();
        if (side) {
            for (int y = keel; y <= deck + 1; y++) {
                if (breach && y > hf && y < deck - 1) continue;
                if (railGone && y > deck - 1) continue;
                put(col, y, y == deck + 1 ? log(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.X) : plank);
            }
        } else {
            fill(col, keel, hf, plank);
            // the hold: knee-deep in blood
            fill(col, hf + 1, SEA, st(ModBlocks.BLOOD));
            if (!deckHole) put(col, deck, plank);
            if (Noise.rand(x, z, S + 112) < 0.05) put(col, hf + 1, Blocks.BARREL.defaultBlockState());
            else if (Noise.rand(x, z, S + 113) < 0.04) put(col, hf + 1, prop("skeleton_sunk", x, z, true));
            // a ladder up out of the hold, at the stern end
            if (u == 10 && v == 1) fill(col, hf + 1, deck - 1, plank);
            if (u == 10 && v == 0) {
                fill(col, hf + 1, deck, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.NORTH));
            }
        }
        // the bow comes to a point and up
        if (u < -SHIP_L + 3 && !side) put(col, deck + 1, plank);
        // the mast, snapped, and its yard
        if (u == -6 && v == 0) fill(col, deck + 1, deck + 13, log(Blocks.DARK_OAK_LOG, Direction.Axis.Y));
        if (u == -6 && Math.abs(v) <= 4 && v != 0) put(col, deck + 10, log(Blocks.DARK_OAK_LOG, Direction.Axis.Z));
        if (u == -6 && v == 3) fill(col, deck + 6, deck + 9, Blocks.CHAIN.defaultBlockState());
        // the wheelhouse at the stern, with the radio in it
        if (u >= 13 && u <= 20 && Math.abs(v) <= 3) {
            int f = shipDeck(SHIP_X + 16, SHIP_Z);
            boolean w = u == 13 || u == 20 || Math.abs(v) == 3;
            for (int y = f + 1; y <= f + 5; y++) put(col, y, null);
            put(col, f, Blocks.DARK_OAK_PLANKS.defaultBlockState());
            if (w) {
                for (int y = f + 1; y <= f + 4; y++) put(col, y, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                if ((Math.abs(v) == 3 && (u == 15 || u == 18)) || (u == 20 && Math.abs(v) == 1)) put(col, f + 3, Blocks.TINTED_GLASS.defaultBlockState());
                if (u == 13 && v == 0) { put(col, f + 1, null); put(col, f + 2, null); }
            }
            put(col, f + 5, Blocks.DARK_OAK_SLAB.defaultBlockState());
            if (u == 18 && v == 0) {
                put(col, f + 1, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                put(col, f + 2, st(ModBlocks.RADIO));
            }
            if (u == 19 && v == -1) put(col, f + 1, Blocks.LANTERN.defaultBlockState());
            if (u == 18 && v == 2) put(col, f + 1, st(ModBlocks.WATER_TANK));   // the clean water tank
            if (u == 14 && v == -2) put(col, f + 1, Blocks.RED_BED.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.WEST)
                    .setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
            if (u == 13 && v == -2) put(col, f + 1, Blocks.RED_BED.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.WEST)
                    .setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        }
    }

    // ---------------------------------------------------------------- the sea between
    private static void open(int x, int z, int floor, BlockState[] col) {
        double r = Noise.rand(x, z, S + 120);
        if (r < 0.0012) put(col, SEA + 1, prop(pick(FLOAT, x, z, S + 121), x, z, false));
        else if (r < 0.0016) put(col, SEA + 1, Blocks.BARREL.defaultBlockState());
        // sandbars: low humps of red sand, sometimes with a dead tree; the Name Caller likes them
        int cell = 90;
        int cx = Math.floorDiv(x, cell), cz = Math.floorDiv(z, cell);
        if (Noise.rand(cx, cz, S + 122) < 0.3) {
            double ox = cx * cell + 20 + Noise.rand(cx, cz, S + 123) * (cell - 40), oz = cz * cell + 20 + Noise.rand(cx, cz, S + 124) * (cell - 40);
            if (Regions.at(ox, oz) != Region.OPEN) return;
            double R = 4 + Noise.rand(cx, cz, S + 125) * 5;
            double d = d2(x, z, ox, oz) + Noise.value(x, z, 4, S + 126) * 1.2;
            if (d < R) {
                int top = SEA + ((R - d) > 2.5 ? 1 : 0);
                fill(col, floor, top, Blocks.RED_SAND.defaultBlockState());
                if (d < 0.8 && R > 6.5) fill(col, top + 1, top + 4, log(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Y));
                else if (Noise.rand(x, z, S + 127) < 0.05) put(col, top + 1, prop(pick(GROUND, x, z, S + 128), x, z, false));
            }
        }
    }

    /** the Deep: a graveyard of ships, their masts standing out of the blood in a ring */
    private static void deep(int x, int z, int floor, BlockState[] col) {
        double d = d2(x, z, DEEP_X, DEEP_Z);
        int cell = 13;
        int cx = Math.floorDiv(x, cell), cz = Math.floorDiv(z, cell);
        double ox = cx * cell + 3 + Noise.rand(cx, cz, S + 130) * (cell - 6), oz = cz * cell + 3 + Noise.rand(cx, cz, S + 131) * (cell - 6);
        double od = d2(ox, oz, DEEP_X, DEEP_Z);
        if (od > 60 && od < 120 && Noise.rand(cx, cz, S + 132) < 0.5 && Math.round(ox) == x && Math.round(oz) == z) {
            int h = 4 + (int) (Noise.rand(cx, cz, S + 133) * 12);
            fill(col, floor, SEA + h, log(Blocks.DARK_OAK_LOG, Direction.Axis.Y));
            if (h > 8) put(col, SEA + h - 2, Blocks.CHAIN.defaultBlockState());
        }
        if (d > 40 && Noise.rand(x, z, S + 134) < 0.003) put(col, SEA + 1, prop(pick(FLOAT, x, z, S + 135), x, z, false));
    }

    // ================================================================== the giant dead on Bone Isle's shore
    public record Giant(String variant, double x, double y, double z, float yaw) {}

    private static final Giant[] GIANTS = {
            new Giant("giant_ribcage", -70, SEA - 2, -420, 80), new Giant("giant_skull", 62, SEA + 1, -446, 250),
            new Giant("giant_ribcage_broken", 30, SEA - 2, -500, 170), new Giant("giant_ribcage", -40, SEA - 2, -372, 20),
            new Giant("giant_skull", -150, SEA + 1, -260, 120), new Giant("giant_ribcage_broken", 200, SEA - 2, 330, 40),
            new Giant("giant_skull", -40, SEA + 1, 520, 200), new Giant("giant_ribcage", 60, SEA - 2, 400, 300)};

    public static java.util.List<Giant> giantsIn(int cx, int cz) {
        java.util.List<Giant> out = new java.util.ArrayList<>();
        for (Giant g : GIANTS) if (Math.floorDiv((int) Math.floor(g.x()), 16) == cx && Math.floorDiv((int) Math.floor(g.z()), 16) == cz) out.add(g);
        return out;
    }

    public static void spawnGiants(net.minecraft.server.level.WorldGenRegion region) {
        net.minecraft.world.level.ChunkPos cp = region.getCenter();
        for (Giant g : giantsIn(cp.x, cp.z)) {
            com.krolasyon.bloodsea2.entity.GiantEntity e = new com.krolasyon.bloodsea2.entity.GiantEntity(com.krolasyon.bloodsea2.registry.ModEntities.GIANT.get(), region.getLevel());
            e.moveTo(g.x(), g.y(), g.z(), g.yaw(), 0);
            e.setYRot(g.yaw());
            e.setVariant(g.variant());
            region.addFreshEntity(e);
        }
    }

    // ================================================================== into a chunk
    public static void fillChunk(ChunkAccess chunk) {
        BlockState[] col = new BlockState[HEIGHT];
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        Heightmap floorMap = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap surfMap = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        int bx = chunk.getPos().getMinBlockX(), bz = chunk.getPos().getMinBlockZ();
        for (int lx = 0; lx < 16; lx++)
            for (int lz = 0; lz < 16; lz++) {
                column(bx + lx, bz + lz, col);
                for (int i = 0; i < col.length; i++) {
                    BlockState s = col[i];
                    if (s == null) continue;
                    m.set(bx + lx, MIN_Y + i, bz + lz);
                    chunk.setBlockState(m, s, false);
                    floorMap.update(lx, MIN_Y + i, lz, s);
                    surfMap.update(lx, MIN_Y + i, lz, s);
                }
            }
        colliders(chunk);
    }

    // ================================================================== the solid parts of the giants
    private static final java.util.Map<String, int[][]> CELLS = new java.util.concurrent.ConcurrentHashMap<>();

    static int[][] cells(String variant) {
        return CELLS.computeIfAbsent(variant, v -> {
            try (var in = SeaShape.class.getResourceAsStream("/data/bloodsea2/giant_collision/" + v + ".json")) {
                if (in == null) return new int[0][];
                var arr = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in)).getAsJsonObject().getAsJsonArray("cells");
                int[][] out = new int[arr.size()][3];
                for (int i = 0; i < arr.size(); i++) {
                    var c = arr.get(i).getAsJsonArray();
                    out[i][0] = c.get(0).getAsInt();
                    out[i][1] = c.get(1).getAsInt();
                    out[i][2] = c.get(2).getAsInt();
                }
                return out;
            } catch (Exception e) {
                return new int[0][];
            }
        });
    }

    private static void colliders(ChunkAccess chunk) {
        int cx = chunk.getPos().x, cz = chunk.getPos().z;
        int bx = cx * 16, bz = cz * 16;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int ox = cx - 3; ox <= cx + 3; ox++)
            for (int oz = cz - 3; oz <= cz + 3; oz++)
                for (Giant g : giantsIn(ox, oz)) {
                    double a = Math.toRadians(-g.yaw());
                    double ca = Math.cos(a), sa = Math.sin(a);
                    for (int[] c : cells(g.variant())) {
                        double mx = -(c[0] + 0.5), my = c[1] + 0.5, mz = c[2] + 0.5;
                        double wx = g.x() + mx * ca + mz * sa, wz = g.z() - mx * sa + mz * ca;
                        int x = (int) Math.floor(wx), y = (int) Math.floor(g.y() + my), z = (int) Math.floor(wz);
                        if (x < bx || x >= bx + 16 || z < bz || z >= bz + 16 || y <= MIN_Y || y >= MIN_Y + HEIGHT) continue;
                        m.set(x, y, z);
                        BlockState here = chunk.getBlockState(m);
                        boolean blood = here.getBlock() == ModBlocks.BLOOD.get();
                        if (!here.isAir() && !blood) continue;
                        chunk.setBlockState(m, ModBlocks.BONE_COLLIDER.get().defaultBlockState()
                                .setValue(com.krolasyon.bloodsea2.block.BoneColliderBlock.BLOODLOGGED, blood), false);
                    }
                }
    }

    /** the highest non-air block of a column, for height queries */
    public static int top(int x, int z) {
        BlockState[] col = new BlockState[HEIGHT];
        column(x, z, col);
        for (int i = col.length - 1; i >= 0; i--) if (col[i] != null) return MIN_Y + i + 1;
        return MIN_Y;
    }
}
