package com.krolasyon.tidebell.world;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The whole story world, built once in memory: the harbour, the dry sea bed, the wreck of the Marti, the land ship and the clock fortress.
 * The road runs along +z. x and z are block coordinates.
 */
public final class SeaMap {
    public static final int X0 = -112, Z0 = -112, W = 224, L = 528, H = 128;
    public static final int BED = 40, QUAY = 52, KEEP = 48, DIAL = 56;
    private static SeaMap instance;
    public static synchronized SeaMap get() { if (instance == null) instance = new SeaMap(); return instance; }

    private final byte[] data = new byte[W * L * H];
    private final List<BlockState> palette = new ArrayList<>();
    private final Map<BlockState, Integer> index = new HashMap<>();
    private final Random r = new Random(307);

    static final BlockState AIR = Blocks.AIR.defaultBlockState();
    static BlockState b(Block b) { return b.defaultBlockState(); }
    static final BlockState SAND = b(Blocks.SAND), STONE = b(Blocks.SANDSTONE), PLANK = b(Blocks.SPRUCE_PLANKS), DARK = b(Blocks.DARK_OAK_PLANKS), WHITE = b(Blocks.WHITE_WOOL),
            LANTERN = b(Blocks.LANTERN), HANG = b(Blocks.LANTERN).setValue(LanternBlock.HANGING, true), CHAIN = b(Blocks.CHAIN), BRICK = b(Blocks.STONE_BRICKS), DEEP = b(Blocks.DEEPSLATE_TILES),
            GOLD = b(Blocks.GOLD_BLOCK), COPPER = b(Blocks.WAXED_CUT_COPPER), OXI = b(Blocks.WAXED_OXIDIZED_CUT_COPPER), FENCE = b(Blocks.SPRUCE_FENCE), LOG = b(Blocks.SPRUCE_LOG), BONE = b(Blocks.BONE_BLOCK);

    private SeaMap() {
        id(AIR);
        terrain(); town(); seabed(); wreck(); landShip(); fortress(); connect();
    }

    private int id(BlockState s) { return index.computeIfAbsent(s, k -> { palette.add(k); if (palette.size() > 255) throw new IllegalStateException("palette"); return palette.size() - 1; }); }
    private static boolean in(int x, int y, int z) { return x >= X0 && x < X0 + W && z >= Z0 && z < Z0 + L && y >= 0 && y < H; }
    private static int ix(int x, int y, int z) { return ((x - X0) * L + (z - Z0)) * H + y; }
    void set(int x, int y, int z, BlockState s) { if (in(x, y, z)) data[ix(x, y, z)] = (byte) id(s); }
    public BlockState at(int x, int y, int z) {
        if (y < 0 || y >= H) return AIR;
        x = Math.max(X0, Math.min(X0 + W - 1, x)); z = Math.max(Z0, Math.min(Z0 + L - 1, z));
        return palette.get(data[ix(x, y, z)] & 255);
    }
    public int top(int x, int z) { for (int y = H - 1; y > 0; y--) if (!at(x, y, z).isAir()) return y; return 0; }
    void soft(int x, int y, int z, BlockState s) { if (at(x, y, z).isAir()) set(x, y, z, s); }
    void box(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) { for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = y0; y <= y1; y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) set(x, y, z, s); }
    static BlockState stair(Block b, Direction up) { return b(b).setValue(StairBlock.FACING, up); }
    static BlockState stairTop(Block b, Direction up) { return stair(b, up).setValue(StairBlock.HALF, Half.TOP); }
    static BlockState slab(Block b, boolean top) { return b(b).setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM); }
    static BlockState log(Block b, Direction.Axis a) { return b(b).setValue(RotatedPillarBlock.AXIS, a); }
    @SafeVarargs private <T> T pick(T... o) { return o[r.nextInt(o.length)]; }

    // ---------------------------------------------------------------- noise and ground
    static double hash(int x, int z) { long h = x * 374761393L + z * 668265263L + 97; h = (h ^ (h >> 13)) * 1274126177L; return ((h ^ (h >> 16)) & 0xffff) / 65535.0; }
    static double noise(double x, double z) {
        int a = (int) Math.floor(x), c = (int) Math.floor(z); double u = x - a, v = z - c; u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v);
        return (hash(a, c) * (1 - u) + hash(a + 1, c) * u) * (1 - v) + (hash(a, c + 1) * (1 - u) + hash(a + 1, c + 1) * u) * v;
    }
    static double sm(double a, double b, double t) { t = Math.max(0, Math.min(1, (t - a) / (b - a))); return t * t * (3 - 2 * t); }

    static double ground(int x, int z) {
        double n = noise(x / 23.0, z / 23.0) * .65 + noise(x / 9.0 + 40, z / 9.0) * .35;
        double road = 1 - sm(5, 20, Math.abs(x + 5 * Math.sin(z / 26.0)));
        double h = BED - 2 + n * 8 * (1 - .8 * road) + 2.2 * road;
        h += (sm(236, 264, z)) * (KEEP - BED);                                           // the ramp up to the fortress
        double wall = 60 + 9 * noise(z / 17.0, x > 0 ? 3 : 90);                         // cliffs on both sides: the old shore
        double c = sm(wall, wall + 26, Math.abs(x)); c = Math.max(c, sm(384, 404, z)); c = Math.max(c, sm(68, 96, -z));
        double terr = Math.floor((c * 34 + 3 * noise(x / 6.0, z / 6.0)) / 4) * 4;
        return c > .02 ? Math.max(h, h + terr * .6 + c * 14) : h;
    }

    private void terrain() {
        BlockState[] strata = {STONE, b(Blocks.SMOOTH_SANDSTONE), b(Blocks.TERRACOTTA), STONE, b(Blocks.CUT_SANDSTONE), b(Blocks.WHITE_TERRACOTTA), b(Blocks.STONE), STONE};
        for (int x = X0; x < X0 + W; x++) for (int z = Z0; z < Z0 + L; z++) {
            int g = (int) Math.round(ground(x, z)); double k = noise(x / 5.0, z / 5.0);
            boolean steep = Math.abs(ground(x + 1, z) - ground(x - 1, z)) + Math.abs(ground(x, z + 1) - ground(x, z - 1)) > 3;
            for (int y = 0; y <= g; y++) {
                BlockState s = y == 0 ? b(Blocks.BEDROCK) : y < g - 3 || steep ? strata[((y + (int) (2 * noise(x / 14.0, z / 14.0))) / 2) % strata.length] : SAND;
                if (y == g && !steep) s = k > .74 ? b(Blocks.GRAVEL) : k < .2 ? b(Blocks.SMOOTH_SANDSTONE) : k < .27 ? b(Blocks.PACKED_MUD) : SAND;
                set(x, y, z, s);
            }
        }
    }
    int gy(int x, int z) { return (int) Math.round(ground(x, z)); }

    // ---------------------------------------------------------------- the harbour
    private void town() {
        for (int x = -62; x <= 62; x++) for (int z = -70; z <= 0; z++) {
            for (int y = 30; y <= QUAY; y++) set(x, y, z, z > -3 ? (y > 49 ? BRICK : hash(x + y * 7, z) > .72 ? b(Blocks.MOSSY_STONE_BRICKS) : hash(x, y) > .9 ? b(Blocks.DEAD_BRAIN_CORAL_BLOCK) : BRICK) : STONE);
            for (int y = QUAY + 1; y < 100; y++) set(x, y, z, AIR);
            double p = hash(x, z); boolean street = Math.abs(x) < 5 || z > -12 || (z < -30 && z > -36);
            set(x, QUAY, z, street ? (p > .8 ? b(Blocks.ANDESITE) : p > .5 ? b(Blocks.COBBLESTONE) : p > .2 ? BRICK : b(Blocks.GRAVEL)) : p > .5 ? SAND : b(Blocks.COARSE_DIRT));
        }
        for (int x = -62; x <= 62; x += 1) if (Math.abs(x) > 4) { set(x, QUAY, 0, b(Blocks.POLISHED_ANDESITE)); if (x % 9 == 0) { set(x, QUAY + 1, 0, b(Blocks.POLISHED_BLACKSTONE_WALL)); for (int y = 45; y < QUAY; y++) set(x, y, 1, CHAIN); } }
        // the great stair down to where the sea was
        for (int i = 0; i < 14; i++) for (int x = -4; x <= 4; x++) {
            int y = QUAY - i; for (int q = 30; q < y; q++) set(x, q, 1 + i, BRICK);
            if (y > gy(x, 1 + i)) set(x, y, 1 + i, Math.abs(x) == 4 ? b(Blocks.POLISHED_ANDESITE) : stair(Blocks.STONE_BRICK_STAIRS, Direction.NORTH));
        }
        for (int s : new int[]{-5, 5}) { box(s, QUAY, 0, s, QUAY + 3, 0, b(Blocks.POLISHED_ANDESITE)); set(s, QUAY + 4, 0, LANTERN); }
        // wooden piers on stilts, now standing over nothing
        for (int px : new int[]{-40, -21, 24, 45}) {
            int len = 14 + r.nextInt(8);
            for (int z = 1; z <= len; z++) for (int x = px - 2; x <= px + 2; x++) {
                if (hash(x * 3, z) < .06) continue; set(x, QUAY, z, PLANK);
                if (Math.abs(x - px) == 2 && z % 5 == 0) { for (int y = 34; y < QUAY; y++) set(x, y, z, y < 49 && hash(y, z) > .6 ? b(Blocks.STRIPPED_SPRUCE_LOG) : LOG); set(x, QUAY + 1, z, LOG); if (z % 10 == 0) set(x, QUAY + 2, z, LANTERN); }
            }
            barrels(px, QUAY + 1, len - 3);
        }
        int[][] hs = {{-19, -20, 11, 10, 6}, {-34, -22, 10, 12, 8}, {-52, -20, 12, 10, 6}, {10, -21, 12, 11, 8}, {26, -20, 10, 10, 6}, {41, -22, 11, 12, 7},
                {-18, -48, 12, 10, 7}, {-35, -50, 11, 11, 9}, {-53, -49, 12, 10, 6}, {9, -48, 11, 10, 6}, {25, -50, 12, 12, 9}, {43, -49, 11, 10, 7}};
        for (int[] h : hs) house(h[0], h[1], h[2], h[3], h[4]);
        // the dry fountain in the square, and the bell post beside it
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) { double d = Math.hypot(x, z); if (d < 4.4) { set(x, QUAY, z - 33, d < 3.3 ? b(Blocks.CRACKED_STONE_BRICKS) : BRICK); if (d >= 3.3) set(x, QUAY + 1, z - 33, b(Blocks.STONE_BRICK_SLAB)); } }
        box(0, QUAY + 1, -33, 0, QUAY + 3, -33, b(Blocks.CHISELED_STONE_BRICKS)); set(0, QUAY + 4, -33, b(Blocks.DEAD_FIRE_CORAL_BLOCK));
        for (int x : new int[]{-11, -7, 8, 12}) stall(x, -9, x < 0 ? Blocks.RED_WOOL : Blocks.CYAN_WOOL);
        for (int[] p : new int[][]{{-7, -16}, {6, -28}, {-8, -42}, {7, -56}, {-46, -8}, {36, -8}, {56, -10}}) palm(p[0], QUAY + 1, p[1]);
        lighthouse(-54, -9);
        for (int z = -8; z > -66; z -= 9) for (int x : new int[]{-5, 5}) { box(x, QUAY + 1, z, x, QUAY + 3, z, b(Blocks.DARK_OAK_FENCE)); set(x, QUAY + 4, z, LANTERN); }
        for (int i = 0; i < 26; i++) barrels(-58 + r.nextInt(116), QUAY + 1, -3 - r.nextInt(6));
        // the old sloop that will float again
        for (int[] q : new int[][]{{20, 27}, {20, 34}, {20, 41}, {-33, 33}, {-33, 43}}) for (int s : new int[]{-3, 0, 3}) for (int y = 38; y < 47; y++) set(q[0] + s, y, q[1], LOG);     // props under the hulls
        ship(20, 34, 45, 24, 4, false, false, Blocks.WHITE_WOOL); ship(-33, 38, 45, 18, 3, false, false, null);
        for (int[] p : new int[][]{{-12, 30}, {9, 52}, {-46, 22}, {42, 60}, {38, 24}}) rowboat(p[0], p[1]);
    }

    private void barrels(int x, int y, int z) {
        if (Math.abs(x) < 4) return;
        for (int i = 0; i < 3; i++) { int a = x + r.nextInt(3) - 1, c = z + r.nextInt(3) - 1; if (!at(a, y, c).isAir() || at(a, y - 1, c).isAir()) continue; set(a, y, c, pick(b(Blocks.BARREL).setValue(BarrelBlock.FACING, Direction.UP), b(Blocks.BARREL), b(Blocks.STRIPPED_SPRUCE_WOOD), b(Blocks.HAY_BLOCK))); if (r.nextInt(3) == 0) soft(a, y + 1, c, pick(LANTERN, b(Blocks.BARREL))); }
    }

    private void house(int x0, int z0, int w, int d, int h) {
        int y0 = QUAY + 1, x1 = x0 + w - 1, z1 = z0 + d - 1, my = y0 + h; boolean alongX = w >= d;
        BlockState wall = pick(b(Blocks.WHITE_TERRACOTTA), b(Blocks.SMOOTH_SANDSTONE), b(Blocks.CALCITE), b(Blocks.MUD_BRICKS), b(Blocks.LIGHT_BLUE_TERRACOTTA));
        Block roof = pick(Blocks.BRICK_STAIRS, Blocks.DARK_OAK_STAIRS, Blocks.WAXED_OXIDIZED_CUT_COPPER_STAIRS, Blocks.MUD_BRICK_STAIRS); BlockState roofFill = roof == Blocks.BRICK_STAIRS ? b(Blocks.BRICKS) : roof == Blocks.DARK_OAK_STAIRS ? DARK : roof == Blocks.MUD_BRICK_STAIRS ? b(Blocks.MUD_BRICKS) : OXI;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean ex = x == x0 || x == x1, ez = z == z0 || z == z1, corner = ex && ez;
            set(x, QUAY, z, PLANK);
            for (int y = y0; y < my; y++) {
                if (!ex && !ez) { set(x, y, z, y == y0 + 3 && h > 6 ? PLANK : AIR); continue; }
                int k = ez ? x - x0 : z - z0, span = ez ? w : d; boolean beam = corner || y == y0 + 3 || y == my - 1;
                BlockState s = corner ? b(Blocks.DARK_OAK_LOG) : beam ? log(Blocks.STRIPPED_DARK_OAK_LOG, ez ? Direction.Axis.X : Direction.Axis.Z) : y == y0 ? b(Blocks.COBBLESTONE) : wall;
                boolean win = k % 3 == 2 && k < span - 1 && (y == y0 + 1 || y == y0 + 5); if (win) s = r.nextInt(5) == 0 ? AIR : b(Blocks.GLASS_PANE);
                set(x, y, z, s);
            }
        }
        // the gable runs along the longer side; jettied one block over the walls
        int half = (alongX ? d : w) / 2 + 1;
        for (int i = 0; i <= half; i++) for (int q = -1; q <= (alongX ? w : d); q++) {
            int y = my + i - 1;
            if (alongX) {
                int a = z0 - 1 + i, c = z1 + 1 - i; if (a > c) break;
                if (a == c) set(x0 + q, y, a, roofFill); else { set(x0 + q, y, a, stair(roof, Direction.SOUTH)); set(x0 + q, y, c, stair(roof, Direction.NORTH)); if (q == 0 || q == w - 1) for (int z = a + 1; z < c; z++) set(x0 + q, y, z, wall); }
            } else {
                int a = x0 - 1 + i, c = x1 + 1 - i; if (a > c) break;
                if (a == c) set(a, y, z0 + q, roofFill); else { set(a, y, z0 + q, stair(roof, Direction.EAST)); set(c, y, z0 + q, stair(roof, Direction.WEST)); if (q == 0 || q == d - 1) for (int x = a + 1; x < c; x++) set(x, y, z0 + q, wall); }
            }
        }
        int dx = x0 + w / 2; box(dx, y0, z1, dx, y0 + 1, z1, AIR);
        set(dx, y0, z1, b(Blocks.SPRUCE_DOOR).setValue(DoorBlock.FACING, Direction.NORTH)); set(dx, y0 + 1, z1, b(Blocks.SPRUCE_DOOR).setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        for (int x = dx - 1; x <= dx + 1; x++) set(x, y0 + 2, z1 + 1, slab(Blocks.SPRUCE_SLAB, true)); set(dx + 2, y0 + 2, z1 + 1, b(Blocks.WALL_TORCH).setValue(WallTorchBlock.FACING, Direction.SOUTH));
        set(x0 + 2, y0, z0 + 2, b(Blocks.CRAFTING_TABLE)); set(x1 - 2, y0, z0 + 2, b(Blocks.BARREL)); set(x0 + w / 2, y0 + 2, z0 + d / 2, HANG);
        if (h > 6) { set(x0 + w / 2, my - 2, z0 + d / 2, LANTERN); for (int x = dx - 2; x <= dx + 2; x++) { set(x, y0 + 3, z1 + 1, PLANK); set(x, y0 + 4, z1 + 1, FENCE); } }
        box(x0 + 1, my, z0 + 1, x0 + 1, my + half, z0 + 1, b(Blocks.BRICKS));
    }

    private void stall(int x, int z, Block cloth) {
        for (int a = 0; a < 2; a++) for (int c = 0; c < 2; c++) box(x + a * 3 - 1, QUAY + 1, z + c * 2, x + a * 3 - 1, QUAY + 2, z + c * 2, b(Blocks.SPRUCE_FENCE));
        for (int a = -2; a <= 3; a++) for (int c = -1; c <= 3; c++) set(x + a, QUAY + 3, z + c, a % 2 == 0 ? WHITE : b(cloth));
        for (int a = 0; a < 2; a++) set(x + a, QUAY + 1, z + 1, pick(b(Blocks.BARREL), b(Blocks.COMPOSTER), b(Blocks.SMOKER))); set(x, QUAY + 2, z + 1, LANTERN);
    }
    private void palm(int x, int y, int z) {
        int h = 6 + r.nextInt(4); double lx = r.nextDouble() * 2 - 1, lz = r.nextDouble() * 2 - 1; int tx = x, tz = z;
        for (int i = 0; i < h; i++) { tx = x + (int) Math.round(lx * i * i / h / 3); tz = z + (int) Math.round(lz * i * i / h / 3); set(tx, y + i, tz, b(Blocks.STRIPPED_JUNGLE_LOG)); }
        BlockState leaf = b(Blocks.JUNGLE_LEAVES).setValue(LeavesBlock.PERSISTENT, true).setValue(LeavesBlock.DISTANCE, 1), dry = b(Blocks.BROWN_WOOL); set(tx, y + h, tz, leaf);
        for (int a = 0; a < 8; a++) { double t = a * Math.PI / 4; for (int i = 1; i < 5; i++) soft(tx + (int) Math.round(Math.cos(t) * i), y + h - (i > 3 ? 2 : i > 2 ? 1 : 0), tz + (int) Math.round(Math.sin(t) * i), a % 3 == 0 ? dry : leaf); }
    }
    private void lighthouse(int cx, int cz) {
        for (int y = QUAY + 1; y < QUAY + 34; y++) { double rad = 5.4 - (y - QUAY) * .065; for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) { double d = Math.hypot(x, z); if (d < rad && d > rad - 1.3) set(cx + x, y, cz + z, (y - QUAY) / 6 % 2 == 0 ? b(Blocks.WHITE_CONCRETE) : b(Blocks.RED_TERRACOTTA)); } }
        int t = QUAY + 34;
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) { double d = Math.hypot(x, z); if (d < 5.6) set(cx + x, t, cz + z, b(Blocks.POLISHED_ANDESITE)); if (d < 5.6 && d > 4.6) set(cx + x, t + 1, cz + z, b(Blocks.IRON_BARS)); if (d < 3.4 && d > 2.3) for (int y = 1; y < 5; y++) set(cx + x, t + y, cz + z, b(Blocks.GLASS)); if (d < 4) set(cx + x, t + 5, cz + z, OXI); if (d < 2.6) set(cx + x, t + 6, cz + z, OXI); }
        box(cx, t + 1, cz, cx, t + 3, cz, b(Blocks.REDSTONE_LAMP)); set(cx, t + 7, cz, b(Blocks.LIGHTNING_ROD));
    }

    // ---------------------------------------------------------------- ships
    /** a hull lying along z. y = the keel. */
    private void ship(int cx, int cz, int y, int len, int half, boolean broken, boolean wheels, Block sail) {
        int hull = half + 2, deck = y + hull - 1;
        for (int i = -len / 2; i <= len / 2; i++) {
            double t = i / (len / 2.0), taper = t > .25 ? Math.sqrt(Math.max(0, 1 - Math.pow((t - .25) / .75, 2.2))) : t < -.75 ? .82 : 1, w = half * taper;
            int z = cz + i, lift = t > .6 ? (int) Math.round((t - .6) * 5) : 0, stern = t < -.55 ? 3 : 0;
            for (int k = lift; k <= hull + (t > .72 ? 1 : 0); k++) {
                double ww = w * Math.min(1, .45 + .62 * Math.sqrt((k - lift + .2) / hull)); int a = (int) Math.round(ww);
                for (int s : new int[]{-1, 1}) { if (broken && (hash(z * 5 + s, k + y) < .24 || (Math.abs(i) < 4 && k > 1))) continue; set(cx + s * a, y + k, z, k == hull - 1 ? DARK : k == hull ? b(Blocks.STRIPPED_DARK_OAK_WOOD) : hash(z, k) > .7 ? b(Blocks.STRIPPED_SPRUCE_WOOD) : PLANK); }
                if (k == lift || i == -len / 2 || (t > .9 && k <= hull)) for (int x = -a; x <= a; x++) if (!(broken && hash(x, z + k) < .3)) set(cx + x, y + k, z, PLANK);
            }
            int a = (int) Math.round(w);
            for (int x = -a + 1; x < a; x++) if (!broken || (hash(x * 3, z) < .5 && Math.abs(i) > 5)) set(cx + x, deck, z, (x + 64) % 3 == 0 ? b(Blocks.STRIPPED_OAK_WOOD) : b(Blocks.OAK_PLANKS));
            if (stern > 0 && !broken) { for (int k = 1; k <= stern; k++) for (int s : new int[]{-1, 1}) set(cx + s * a, deck + k, z, k == 2 && i % 2 == 0 ? b(Blocks.ORANGE_STAINED_GLASS) : DARK); for (int x = -a; x <= a; x++) { set(cx + x, deck + stern + 1, z, b(Blocks.OAK_PLANKS)); if (i == -len / 2) for (int k = 1; k <= stern; k++) set(cx + x, deck + k, z, k == 2 && x % 2 == 0 ? b(Blocks.ORANGE_STAINED_GLASS) : DARK); }
                for (int s : new int[]{-1, 1}) set(cx + s * a, deck + stern + 2, z, FENCE); if (i == -len / 2) { for (int x = -a; x <= a; x++) set(cx + x, deck + stern + 2, z, FENCE); set(cx, deck + stern + 3, z, LANTERN); } if (i == -len / 2 + 2) set(cx, deck + 2, z, LANTERN); }
        }
        for (int i = 0; i < len / 4; i++) set(cx, y + hull + 1 + i / 2, cz + len / 2 + i, log(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z));
        int[] masts = len > 28 ? new int[]{-len / 6, len / 5} : new int[]{len / 10};
        for (int m : masts) {
            int mh = broken ? 7 : len > 28 ? 25 : 15; for (int k = 0; k < mh; k++) set(cx, y + 1 + k + (broken ? 0 : 1), cz + m, LOG);
            if (broken) { for (int k = 0; k < 13; k++) set(cx + 1 + k, y + 8 - k / 3, cz + m + k / 3, log(Blocks.SPRUCE_LOG, Direction.Axis.X)); continue; }
            int top = y + 1 + mh; set(cx, top + 1, cz + m, b(Blocks.SPRUCE_FENCE));
            for (int lvl = 0; lvl < (len > 28 ? 2 : 1); lvl++) {
                int yy = top - 1 - lvl * 9, hw = half + 1 + lvl * 2; for (int x = -hw; x <= hw; x++) set(cx + x, yy, cz + m + 1, log(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
                if (sail != null) for (int k = 1; k < 8; k++) for (int x = -hw + 1; x <= hw - 1; x++) { double belly = Math.sin(k / 8.0 * Math.PI) * 2.4 * Math.cos(x / (hw + .5) * 1.3); if (hash(x * 9 + k, m + lvl) > .035) soft(cx + x, yy - k, cz + m + 1 + (int) Math.round(belly), (k == 3 || k == 4) && sail != Blocks.WHITE_WOOL ? b(sail) : WHITE); }
            }
            for (int s : new int[]{-1, 1}) for (int k = 0; k < mh - 4; k++) { double q = k / (double) (mh - 4); soft(cx + (int) Math.round(s * half * (1 - q)), deck + 1 + k, cz + m - 1, k % 2 == 0 ? b(Blocks.SPRUCE_FENCE) : CHAIN); }
        }
        if (wheels) for (int wz : new int[]{-len / 3, 0, len / 3}) for (int s : new int[]{-1, 1}) for (int dz = -5; dz <= 5; dz++) for (int dy = -5; dy <= 5; dy++) { double d = Math.hypot(dz, dy); if (d < 5.3 && (d > 3.9 || dz == 0 || dy == 0 || d < 1.5)) set(cx + s * (half + 1), y + 1 + dy, cz + wz + dz, d > 3.9 ? b(Blocks.STRIPPED_DARK_OAK_WOOD) : d < 1.5 ? COPPER : DARK); }
    }
    private void rowboat(int x, int z) { int y = gy(x, z) + 1; for (int i = -3; i <= 3; i++) { int w = Math.abs(i) == 3 ? 0 : 1; for (int a = -w; a <= w; a++) set(x + a, y, z + i, slab(Blocks.SPRUCE_SLAB, false)); if (w == 1) { set(x - 2, y, z + i, stair(Blocks.DARK_OAK_STAIRS, Direction.WEST)); set(x + 2, y, z + i, stair(Blocks.DARK_OAK_STAIRS, Direction.EAST)); } } }

    // ---------------------------------------------------------------- the dry sea bed
    private void seabed() {
        BlockState[][] coral = {{b(Blocks.DEAD_TUBE_CORAL_BLOCK), b(Blocks.DEAD_BRAIN_CORAL_BLOCK), b(Blocks.DEAD_HORN_CORAL_BLOCK)}, {b(Blocks.BRAIN_CORAL_BLOCK), b(Blocks.PINK_TERRACOTTA), b(Blocks.DEAD_BUBBLE_CORAL_BLOCK)}, {b(Blocks.HORN_CORAL_BLOCK), b(Blocks.YELLOW_TERRACOTTA), b(Blocks.DEAD_FIRE_CORAL_BLOCK)}, {b(Blocks.TUBE_CORAL_BLOCK), b(Blocks.BLUE_TERRACOTTA), b(Blocks.DEAD_TUBE_CORAL_BLOCK)}, {b(Blocks.FIRE_CORAL_BLOCK), b(Blocks.RED_TERRACOTTA), b(Blocks.DEAD_FIRE_CORAL_BLOCK)}};
        for (int i = 0; i < 210; i++) {
            int x = -66 + r.nextInt(132), z = 18 + r.nextInt(218); if (Math.abs(x + 5 * Math.sin(z / 26.0)) < 9 || (Math.abs(x) < 17 && z > 96 && z < 150) || (Math.abs(x + 24) < 18 && z > 180 && z < 236) || (z < 54 && (Math.abs(x - 20) < 8 || Math.abs(x + 33) < 8))) continue;
            int y = gy(x, z) + 1; BlockState[] c = pick(coral); int kind = r.nextInt(5);
            if (kind == 0) { int h = 3 + r.nextInt(6); for (int k = 0; k < h; k++) set(x, y + k, z, c[k % 3]); for (int a = 0; a < 5; a++) { double t = r.nextDouble() * 6.3; int k0 = 1 + r.nextInt(h); for (int k = 0; k < 4; k++) set(x + (int) Math.round(Math.cos(t) * Math.min(k, 3)), y + k0 + k / 2, z + (int) Math.round(Math.sin(t) * Math.min(k, 3)), c[r.nextInt(3)]); } }
            else if (kind == 1) { double q = 1.6 + r.nextDouble() * 2.2; blob(x, y, z, q, q * .8, c); }
            else if (kind == 2) { int h = 2 + r.nextInt(4); for (int k = 0; k < h; k++) set(x, y + k, z, c[0]); for (int a = -3; a <= 3; a++) for (int q = -3; q <= 3; q++) if (Math.hypot(a, q) < 3.2) set(x + a, y + h, z + q, c[1 + r.nextInt(2)]); }   // table coral
            else if (kind == 3) { double q = 1.5 + r.nextDouble() * 2.6; blob(x, y, z, q, q * 1.1, new BlockState[]{b(Blocks.STONE), b(Blocks.ANDESITE), b(Blocks.MOSSY_COBBLESTONE)}); }
            else { set(x, y, z, b(Blocks.DEAD_BUSH)); if (at(x, y - 1, z) != SAND) set(x, y, z, AIR); set(x + 1, y, z, b(Blocks.SEA_PICKLE).setValue(SeaPickleBlock.WATERLOGGED, false).setValue(SeaPickleBlock.PICKLES, 3)); }
        }
        // the whale: the road runs between its ribs
        for (int k = 0; k < 9; k++) { int z = 70 + k * 4; int cx = (int) Math.round(-5 * Math.sin(z / 26.0)); double R = 7.5 - Math.abs(k - 3) * .55; for (double t = -.25; t < Math.PI + .25; t += .06) set(cx + (int) Math.round(Math.cos(t) * R), gy(cx, z) + (int) Math.round(Math.sin(t) * R * 1.15), z, log(Blocks.BONE_BLOCK, Math.abs(Math.cos(t)) > .7 ? Direction.Axis.Y : Direction.Axis.X)); for (int q = 0; q < 4; q++) set(cx, gy(cx, z) + (int) Math.round(R * 1.15) + 1, z + q, log(Blocks.BONE_BLOCK, Direction.Axis.Z)); }
        blob(-15, gy(-15, 60) + 1, 61, 4, 3.2, new BlockState[]{BONE, BONE, b(Blocks.CALCITE)});
        // a giant anchor with its chain
        int ax = 24, az = 88, ay = gy(ax, az); box(ax, ay, az, ax + 1, ay + 17, az + 1, b(Blocks.POLISHED_DEEPSLATE)); box(ax - 6, ay + 13, az, ax + 7, ay + 14, az + 1, b(Blocks.POLISHED_DEEPSLATE));
        for (double t = -.1; t < 3.3; t += .08) box(ax + (int) Math.round(Math.cos(t) * 8), ay + 9 - (int) Math.round(Math.sin(t) * 8), az, ax + (int) Math.round(Math.cos(t) * 8), ay + 10 - (int) Math.round(Math.sin(t) * 8), az + 1, b(Blocks.POLISHED_DEEPSLATE));
        for (int i = 0; i < 30; i++) set(ax - i, ay + 18 - (int) (14 * Math.sin(Math.min(1, i / 26.0) * 1.5)), az, log(Blocks.CHAIN, Direction.Axis.X));
        rowboat(-22, 100); rowboat(17, 168); barrels(-9, gy(-9, 158) + 1, 158); barrels(12, gy(12, 178) + 1, 178);
        for (int z = 24; z < 250; z += 22) { int x = (int) Math.round(-5 * Math.sin(z / 26.0)) + (z / 22 % 2 == 0 ? 6 : -6), y = gy(x, z); box(x, y, z, x, y + 3, z, FENCE); set(x, y + 4, z, LANTERN); }     // the lamps of the sea road
    }
    private void blob(int x, int y, int z, double q, double h, BlockState[] c) { int n = (int) Math.ceil(q + 1); for (int a = -n; a <= n; a++) for (int k = -n; k <= n; k++) for (int d = -n; d <= n; d++) if (a * a / (q * q) + k * k / (h * h) + d * d / (q * q) < 1 + .35 * hash(x + a * 7 + k, z + d)) set(x + a, y + k, z + d, c[r.nextInt(c.length)]); }

    // ---------------------------------------------------------------- the wreck of the Marti
    private void wreck() {
        for (int x = -16; x <= 16; x++) for (int z = 98; z <= 148; z++) { for (int y = BED + 1; y < 60; y++) set(x, y, z, AIR); for (int y = 36; y <= BED; y++) set(x, y, z, SAND); }
        ship(0, 122, BED + 1, 46, 10, true, false, null);
        for (int z = 98; z <= 148; z++) for (int x = -9; x <= 9; x++) { if (at(x, BED + 1, z).is(Blocks.SPRUCE_PLANKS)) { set(x, BED + 1, z, AIR); set(x, BED, z, noise(x / 2.6 + 9, z / 3.4) > .36 ? (x % 4 == 0 ? DARK : PLANK) : SAND); } }
        for (int z = 97; z < 103; z++) for (int x = -3; x <= 3; x++) for (int y = BED + 1; y < BED + 6; y++) set(x, y, z, AIR);                    // the way in, through the stern
        for (int z = 140; z < 150; z++) for (int x = -2; x <= 2; x++) for (int y = BED + 1; y < BED + 5; y++) set(x, y, z, AIR);                  // and out through the bow
        for (int[] p : new int[][]{{-6, 108}, {6, 111}, {-7, 118}, {7, 130}, {-6, 133}}) { set(p[0], BED + 1, p[1], b(Blocks.SOUL_LANTERN)); barrels(p[0], BED + 1, p[1] + 1); }
        box(-1, BED + 1, 125, 1, BED + 1, 127, b(Blocks.PRISMARINE_BRICKS)); set(0, BED + 2, 126, b(Blocks.SEA_LANTERN));                       // where the clapper lies
        for (int x = -2; x <= 2; x += 4) box(x, BED + 1, 126, x, BED + 4, 126, CHAIN);
    }

    private void landShip() {
        for (int x = -44; x <= 6; x++) for (int z = 176; z <= 238; z++) { int g = gy(x, z); double f = sm(0, 8, Math.min(Math.min(x + 44, 6 - x), Math.min(z - 176, 238 - z))); int y = (int) Math.round(g * (1 - f) + (BED + 1) * f); for (int q = y + 1; q < g + 12; q++) set(x, q, z, AIR); for (int q = g; q <= y; q++) set(x, q, z, SAND); }
        ship(-24, 206, BED + 6, 38, 6, false, true, Blocks.CYAN_WOOL);
        for (int i = 0; i < 9; i++) for (int x = -15; x <= -13; x++) { set(x - i / 2, BED + 2 + i, 200 + i, stair(Blocks.SPRUCE_STAIRS, Direction.SOUTH)); }
        // Lodos's kitchen and his cannon
        set(-10, BED + 2, 205, b(Blocks.CAMPFIRE)); set(-10, BED + 3, 205, b(Blocks.CAULDRON)); set(-12, BED + 2, 203, b(Blocks.BARREL)); set(-12, BED + 3, 203, LANTERN); set(-12, BED + 2, 207, b(Blocks.CRAFTING_TABLE));
        for (int x = -4; x <= -2; x++) for (int z = 210; z <= 213; z++) set(x, BED + 2, z, PLANK);
        for (int z = 209; z <= 215; z++) set(-3, BED + 3 + (z > 212 ? 1 : 0), z, log(Blocks.POLISHED_BASALT, Direction.Axis.Z)); set(-3, BED + 3, 208, b(Blocks.POLISHED_BLACKSTONE)); for (int x : new int[]{-5, -1}) for (int z : new int[]{210, 213}) set(x, BED + 2, z, COPPER);
        for (int[] p : new int[][]{{8, 196}, {10, 208}, {9, 220}, {-6, 226}, {4, 228}}) { int y = gy(p[0], p[1]); blob(p[0], y + 1, p[1], 1.8, 1.6, new BlockState[]{b(Blocks.STONE), b(Blocks.ANDESITE)}); }
    }

    // ---------------------------------------------------------------- the clock fortress
    public static final int GATE = 264, AX = 0, AZ = 330, AR = 21, BELLZ = 366;
    private void fortress() {
        int y0 = KEEP;
        for (int x = -46; x <= 46; x++) for (int z = GATE - 2; z <= 384; z++) { for (int y = 36; y <= y0; y++) set(x, y, z, DEEP); for (int y = y0 + 1; y < H; y++) set(x, y, z, AIR); double p = hash(x, z); set(x, y0, z, p > .75 ? b(Blocks.POLISHED_DEEPSLATE) : p > .4 ? b(Blocks.DEEPSLATE_TILES) : b(Blocks.CRACKED_DEEPSLATE_TILES)); }
        // curtain walls and towers
        for (int y = y0 + 1; y <= y0 + 15; y++) for (int t = -46; t <= 46; t++) { BlockState s = y % 5 == 0 ? b(Blocks.POLISHED_DEEPSLATE) : hash(t, y) > .8 ? b(Blocks.CRACKED_DEEPSLATE_BRICKS) : b(Blocks.DEEPSLATE_BRICKS); if (y == y0 + 15 && Math.floorMod(t, 4) < 2) s = AIR; for (int k = 0; k < 3; k++) set(t, y, GATE + k, s); }
        for (int y = y0 + 1; y <= y0 + 15; y++) for (int z = GATE; z <= 384; z++) for (int s : new int[]{-1, 1}) { BlockState q = y % 5 == 0 ? b(Blocks.POLISHED_DEEPSLATE) : b(Blocks.DEEPSLATE_BRICKS); if (y == y0 + 15 && z % 4 < 2) q = AIR; set(s * 46, y, z, q); set(s * 45, y, z, q); }
        for (int[] t : new int[][]{{-46, GATE}, {46, GATE}, {-12, GATE - 1}, {12, GATE - 1}, {-46, 330}, {46, 330}}) tower(t[0], t[1], y0, 24, 6);
        for (int x = -5; x <= 5; x++) for (int y = y0 + 1; y <= y0 + 10; y++) if (Math.hypot(x, Math.max(0, y - y0 - 5)) < 5.4) for (int k = 0; k < 3; k++) set(x, y, GATE + k, k == 1 ? (y % 3 == 0 || Math.abs(x) % 3 == 2 ? COPPER : b(Blocks.DARK_OAK_PLANKS)) : AIR);
        dial(0, y0 + 13, GATE - 1, 3); for (int s : new int[]{-1, 1}) { set(s * 7, y0 + 5, GATE - 1, b(Blocks.SOUL_LANTERN)); box(s * 9, y0 + 6, GATE - 3, s * 9, y0 + 12, GATE - 3, b(Blocks.WHITE_WOOL)); }
        // courtyard: gears half sunk in the floor, braziers, colonnades
        for (int[] g : new int[][]{{-24, 284, 8}, {26, 290, 9}, {-30, 306, 6}, {33, 312, 6}}) gear(g[0], y0 + 1, g[1], g[2], true);
        for (int z = 272; z <= 304; z += 8) for (int s : new int[]{-1, 1}) { box(s * 14, y0 + 1, z, s * 14, y0 + 9, z, b(Blocks.POLISHED_BASALT)); set(s * 14, y0 + 10, z, GOLD); for (int q = 0; q < 8; q++) set(s * 14, y0 + 11, z + q, OXI); set(s * 13, y0 + 5, z, COPPER); set(s * 13, y0 + 4, z, HANG); }
        // the great dial: the arena is a clock face
        for (int x = -40; x <= 40; x++) for (int z = 306; z <= 384; z++) { boolean t = Math.hypot(x - AX, z - AZ) < AR + 4 || (z > 330 && Math.abs(x) < 20); if (t) for (int y = y0; y <= DIAL; y++) set(x, y, z, y == DIAL ? b(Blocks.POLISHED_DEEPSLATE) : b(Blocks.DEEPSLATE_BRICKS)); }
        for (int i = 0; i < 9; i++) for (int x = -5; x <= 5; x++) { int z = 297 + i; for (int y = y0; y < y0 + i; y++) set(x, y, z, DEEP); set(x, y0 + i, z, i == 0 ? DEEP : stair(Blocks.DEEPSLATE_TILE_STAIRS, Direction.SOUTH)); for (int y = y0 + i + 1; y < y0 + 16; y++) set(x, y, z, AIR); }
        for (int x = -5; x <= 5; x++) for (int z = 305; z < 312; z++) { for (int y = y0; y <= DIAL; y++) set(x, y, z, DEEP); }
        for (int x = -AR; x <= AR; x++) for (int z = -AR; z <= AR; z++) {
            double d = Math.hypot(x, z), a = Math.toDegrees(Math.atan2(x, z)); if (d > AR + .3) continue; a = ((a % 30) + 30) % 30; double off = Math.min(a, 30 - a) * Math.PI / 180 * d;
            BlockState s = d > AR - 1 ? GOLD : d > AR - 2 ? b(Blocks.BLACKSTONE) : d > 13.5 && off < 1.1 ? GOLD : d > 12 && d < 13 ? COPPER : d < 2.6 ? GOLD : d < 3.6 ? b(Blocks.BLACKSTONE) : hash(x, z) > .7 ? b(Blocks.SMOOTH_QUARTZ) : b(Blocks.QUARTZ_BLOCK);
            set(AX + x, DIAL, AZ + z, s);
        }
        hand(90 + 3.5, 10, 1); hand(42, 16, 0);                                               // seven past three
        for (int a = 0; a < 12; a++) { double t = a * Math.PI / 6; int x = (int) Math.round(Math.sin(t) * (AR + 2)), z = AZ + (int) Math.round(Math.cos(t) * (AR + 2)); if (z < AZ - 18) continue; box(x, DIAL + 1, z, x, DIAL + 4, z, b(Blocks.POLISHED_BASALT)); set(x, DIAL + 5, z, a % 2 == 0 ? b(Blocks.SOUL_LANTERN) : LANTERN); }
        // the bell tower
        int h = 46; for (int s : new int[]{-1, 1}) for (int q : new int[]{-1, 1}) for (int y = DIAL + 1; y < DIAL + h; y++) box(s * 12, y, BELLZ + q * 9, s * 9, y, BELLZ + q * 7, y % 7 == 0 ? COPPER : b(Blocks.DEEPSLATE_BRICKS));
        for (int y : new int[]{DIAL + 21, DIAL + h}) for (int x = -12; x <= 12; x++) for (int z = -9; z <= 9; z++) if (Math.abs(x) > 8 || Math.abs(z) > 6 || y > DIAL + 30) set(x, y, BELLZ + z, y % 2 == 0 ? COPPER : DEEP);
        for (int y = DIAL + 22; y < DIAL + h; y++) for (int x = -12; x <= 12; x++) for (int s : new int[]{-1, 1}) { set(x, y, BELLZ + s * 9, b(Blocks.DEEPSLATE_BRICKS)); if (Math.abs(x) <= 9) set(s * 12, y, BELLZ + x, b(Blocks.DEEPSLATE_BRICKS)); }
        dial(0, DIAL + 34, BELLZ - 10, 9);
        for (int k = 0; k < 14; k++) for (int x = -12 + k; x <= 12 - k; x++) for (int z = -9 + k * 9 / 13; z <= 9 - k * 9 / 13; z++) set(x, DIAL + h + 1 + k, BELLZ + z, OXI);
        box(-8, DIAL + 19, BELLZ, 8, DIAL + 20, BELLZ, b(Blocks.DARK_OAK_WOOD)); box(0, DIAL + 15, BELLZ, 0, DIAL + 18, BELLZ, CHAIN);
        double[] prof = {5.4, 5.0, 4.4, 4.0, 3.8, 3.7, 3.6, 3.4, 2.9, 1.8}; for (int k = 0; k < prof.length; k++) for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) { double d = Math.hypot(x, z); if (d < prof[k] && (d > prof[k] - 1.4 || k > 7)) set(x, DIAL + 5 + k, BELLZ + z, k == 0 || k == 6 ? GOLD : COPPER); }
        for (int[] g : new int[][]{{-15, 350, 5}, {15, 352, 6}}) gear(g[0], DIAL + 1, g[1], g[2], true); wallGear(-10, DIAL + 28, BELLZ - 10, 4); wallGear(10, DIAL + 26, BELLZ - 10, 4);
    }
    private void tower(int cx, int cz, int y0, int h, int rad) {
        for (int y = y0 + 1; y <= y0 + h; y++) for (int x = -rad; x <= rad; x++) for (int z = -rad; z <= rad; z++) { double d = Math.hypot(x, z); if (d < rad - .4 && d > rad - 2.2) set(cx + x, y, cz + z, y % 8 == 0 ? COPPER : hash(x * 5 + z, y) > .85 ? b(Blocks.CRACKED_DEEPSLATE_BRICKS) : b(Blocks.DEEPSLATE_BRICKS)); }
        for (int k = 0; k <= rad + 3; k++) for (int x = -rad; x <= rad; x++) for (int z = -rad; z <= rad; z++) if (Math.hypot(x, z) < rad + .3 - k * .7) set(cx + x, y0 + h + 1 + k, cz + z, OXI);
        for (int s : new int[]{-1, 1}) set(cx + s * 2, y0 + h - 4, cz - rad, b(Blocks.ORANGE_STAINED_GLASS));
    }
    private void dial(int cx, int cy, int z, int rad) {
        for (int x = -rad - 1; x <= rad + 1; x++) for (int y = -rad - 1; y <= rad + 1; y++) { double d = Math.hypot(x, y); if (d < rad + .5) { double a = ((Math.toDegrees(Math.atan2(x, y)) % 30) + 30) % 30, off = Math.min(a, 30 - a) * Math.PI / 180 * d; set(cx + x, cy + y, z, d > rad - .6 ? GOLD : rad > 5 && d > rad - 2.6 && off < .6 ? b(Blocks.BLACK_CONCRETE) : b(Blocks.OCHRE_FROGLIGHT)); } }
        double[][] hs = {{93.5, rad * .5}, {42, rad * .78}}; for (double[] q : hs) for (double d = 0; d < q[1]; d += .4) set(cx - (int) Math.round(Math.sin(Math.toRadians(q[0])) * d), cy + (int) Math.round(Math.cos(Math.toRadians(q[0])) * d), z, b(Blocks.BLACK_CONCRETE));
    }
    /** a hand on the arena floor; twelve o'clock points to the bell */
    private void hand(double deg, int len, int w) { double a = Math.toRadians(deg); for (double d = -3; d < len; d += .3) for (int q = -w; q <= w; q++) if (d < len - 2 || q == 0) set(AX + (int) Math.round(-Math.sin(a) * d + Math.cos(a) * q), DIAL, AZ + (int) Math.round(Math.cos(a) * d + Math.sin(a) * q), b(Blocks.BLACK_CONCRETE)); }
    private void gear(int cx, int y, int cz, int rad, boolean flat) { for (int x = -rad - 1; x <= rad + 1; x++) for (int z = -rad - 1; z <= rad + 1; z++) { double d = Math.hypot(x, z), a = Math.atan2(z, x) * (rad + 2); boolean tooth = d < rad + 1.2 && Math.sin(a) > .1; if ((d < rad && d > rad * .55) || d < rad * .25 || (tooth && d >= rad) || (d < rad && (Math.abs(x) < 1 || Math.abs(z) < 1))) { set(cx + x, y, cz + z, COPPER); if (d < rad * .25) set(cx + x, y + 1, cz + z, GOLD); } } }
    private void wallGear(int cx, int cy, int z, int rad) { for (int x = -rad - 1; x <= rad + 1; x++) for (int y = -rad - 1; y <= rad + 1; y++) { double d = Math.hypot(x, y), a = Math.atan2(y, x) * (rad + 2); if ((d < rad && d > rad * .55) || d < 1.2 || (d >= rad && d < rad + 1.2 && Math.sin(a) > .1) || (d < rad && (x == 0 || y == 0))) soft(cx + x, cy + y, z, COPPER); } }

    /** fences, bars, panes and walls join up with what is beside them */
    private void connect() {
        for (int x = X0 + 1; x < X0 + W - 1; x++) for (int z = Z0 + 1; z < Z0 + L - 1; z++) for (int y = 30; y < H - 1; y++) {
            BlockState s = at(x, y, z); if (!(s.getBlock() instanceof CrossCollisionBlock)) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) { BlockState n = at(x + d.getStepX(), y, z + d.getStepZ()); boolean c = n.getBlock() instanceof CrossCollisionBlock || (n.canOcclude() && !(n.getBlock() instanceof StairBlock) && !(n.getBlock() instanceof SlabBlock)); s = s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), c); }
            set(x, y, z, s);
        }
    }
}
