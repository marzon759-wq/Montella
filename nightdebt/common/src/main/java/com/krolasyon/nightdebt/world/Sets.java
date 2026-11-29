package com.krolasyon.nightdebt.world;

import com.krolasyon.nightdebt.NightDebt;
import com.krolasyon.nightdebt.block.FacingBlock;
import com.krolasyon.nightdebt.compat.Compat;
import com.krolasyon.nightdebt.entity.AwakeVillagerEntity;
import com.krolasyon.nightdebt.registry.ModBlocks;
import com.krolasyon.nightdebt.registry.ModEntities;
import com.krolasyon.nightdebt.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.function.IntConsumer;

/** The places of the story, built into the player's own world: the village, the camps of the Awake, the pillar, the Vault. */
public final class Sets {
    private Sets() {}


    /** the Hollow: a world like ours, somewhere else, where the story happens */
    public static final ResourceKey<Level> HOLLOW = ResourceKey.create(Registries.DIMENSION, Compat.rl("hollow"));

    static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, 2); }
    static void set(ServerLevel l, int x, int y, int z, BlockState s) { l.setBlock(new BlockPos(x, y, z), s, 2); }

    /** the height of the land at a column, loading its chunk first (an unloaded one would answer the bottom of the world) */
    public static int height(ServerLevel l, Heightmap.Types t, int x, int z) {
        l.getChunk(x >> 4, z >> 4);
        return l.getHeight(t, x, z);
    }

    /** the first free block above the ground (leaves and plants do not count as ground) */
    public static int ground(ServerLevel l, int x, int z) {
        int y = height(l, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, y - 1, z);
        while (m.getY() > l.getMinBuildHeight() + 1) {
            BlockState s = l.getBlockState(m);
            if (!s.is(net.minecraft.tags.BlockTags.LOGS) && !s.is(net.minecraft.tags.BlockTags.LEAVES) && !s.isAir() && !s.canBeReplaced()) break;
            m.move(0, -1, 0);
        }
        return m.getY() + 1;
    }

    static boolean dry(ServerLevel l, int x, int z) {
        int y = height(l, Heightmap.Types.MOTION_BLOCKING, x, z);
        return l.getFluidState(new BlockPos(x, y - 1, z)).isEmpty();
    }

    // ------------------------------------------------------------------ finding places, one try at a time (a server must never wait long)
    /** the i-th place to try for the village, spiralling out from a point: it, if the land there is dry, or null */
    public static BlockPos villageCandidate(ServerLevel l, BlockPos near, int i) {
        int[] xz = spiral(near, i);
        if (xz == null) return null;
        int x = xz[0], z = xz[1];
        // the biome first: it is known without making the land, so the sea is ruled out cheaply
        if (wet(l, x, z) || wet(l, x + 16, z + 16) || wet(l, x - 16, z - 16) || wet(l, x + 16, z - 16) || wet(l, x - 16, z + 16)) return null;
        return dry(l, x, z) && dry(l, x + 14, z + 14) && dry(l, x - 14, z - 14) && dry(l, x + 14, z - 14) && dry(l, x - 14, z + 14)
                ? new BlockPos(x, ground(l, x, z), z) : null;
    }

    public static final int VILLAGE_TRIES = 3000;

    /** the i-th point of a spiral round a place, out to about five hundred blocks */
    static int[] spiral(BlockPos near, int i) {
        int k = i;
        for (int ring = 0; ring < 32; ring++) {
            int n = Math.max(1, ring * 6);
            if (k < n) {
                int r = ring * 36;
                double a = k * Math.PI * 2 / n + ring * 0.37;
                return new int[]{near.getX() + (int) (Math.cos(a) * r), near.getZ() + (int) (Math.sin(a) * r)};
            }
            k -= n;
        }
        return null;
    }

    /** when there is no land to be had: above the water, on ground the village brings with it */
    public static BlockPos landNear(ServerLevel l, BlockPos near) {
        int y = Math.max(ground(l, near.getX(), near.getZ()), l.getSeaLevel() + 1);
        return new BlockPos(near.getX(), y, near.getZ());
    }

    /** is the i-th try cheap to rule out (by the biome alone)? */
    public static boolean cheapNo(ServerLevel l, BlockPos near, int i) {
        int[] xz = spiral(near, i);
        return xz == null || wet(l, xz[0], xz[1]);
    }

    /** sea, river or beach, by the biome alone (no land is made to find out) */
    static boolean wet(ServerLevel l, int x, int z) {
        var b = l.getBiome(new BlockPos(x, 64, z));
        return b.is(net.minecraft.tags.BiomeTags.IS_OCEAN) || b.is(net.minecraft.tags.BiomeTags.IS_RIVER) || b.is(net.minecraft.tags.BiomeTags.IS_BEACH)
                || b.is(net.minecraft.tags.BiomeTags.IS_DEEP_OCEAN);
    }

    static final double[] CAMP_ANGLES = {0.6, 2.6, 4.4};

    /** the camp i, try t: a dry spot round the village, or (after enough tries) wherever it is */
    public static BlockPos campCandidate(ServerLevel l, BlockPos v, int i, int t) {
        double a = CAMP_ANGLES[i] + t * 0.18 * (t % 2 == 0 ? 1 : -1), d = 46 + t * 5;
        int x = v.getX() + (int) (Math.cos(a) * d), z = v.getZ() + (int) (Math.sin(a) * d);
        if (t < 11 && wet(l, x, z)) return null;
        if (t >= 11) return new BlockPos(x, Math.max(ground(l, x, z), l.getSeaLevel() + 1), z);
        if (dry(l, x, z) && dry(l, x + 4, z + 4) && dry(l, x - 4, z - 4)) return new BlockPos(x, ground(l, x, z), z);
        return null;
    }

    /** the pillar, try t */
    public static BlockPos pillarCandidate(ServerLevel l, BlockPos v, int t) {
        double a = -0.8 + t * 0.4;
        int x = v.getX() + (int) (Math.cos(a) * 95), z = v.getZ() + (int) (Math.sin(a) * 95);
        if (t < 15 && wet(l, x, z)) return null;
        if (t >= 15) return new BlockPos(x, Math.max(ground(l, x, z), l.getSeaLevel() + 1), z);
        if (dry(l, x, z) && dry(l, x + 6, z + 6) && dry(l, x - 6, z - 6)) return new BlockPos(x, ground(l, x, z), z);
        return null;
    }

    /** a dry place to put the village, as near the spawn as the land allows */
    public static BlockPos villageSite(ServerLevel l, BlockPos near) {
        for (int r = 0; r < 400; r += 16)
            for (int k = 0; k < Math.max(1, r / 4); k++) {
                double a = k * Math.PI * 2 / Math.max(1, r / 4);
                int x = near.getX() + (int) (Math.cos(a) * r), z = near.getZ() + (int) (Math.sin(a) * r);
                if (dry(l, x, z) && dry(l, x + 15, z + 15) && dry(l, x - 15, z - 15) && dry(l, x + 15, z - 15) && dry(l, x - 15, z + 15))
                    return new BlockPos(x, ground(l, x, z), z);
            }
        return new BlockPos(near.getX(), ground(l, near.getX(), near.getZ()), near.getZ());
    }

    /** level a round patch of land at height y */
    static void clearing(ServerLevel l, int cx, int y, int cz, int r) {
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > r) continue;
                int wx = cx + x, wz = cz + z;
                // soft at the edge: the land is only cut down to the clearing, never built up into a wall
                for (int yy = y; yy < y + 24; yy++) set(l, wx, yy, wz, Blocks.AIR.defaultBlockState());
                for (int yy = y - 4; yy < y - 1; yy++) set(l, wx, yy, wz, Blocks.DIRT.defaultBlockState());
                // over water or a drop, the ground goes down until it meets something
                for (int yy = y - 5; yy > y - 40; yy--) {
                    BlockState below = l.getBlockState(new BlockPos(wx, yy, wz));
                    if (!below.isAir() && below.getFluidState().isEmpty()) break;
                    set(l, wx, yy, wz, Blocks.DIRT.defaultBlockState());
                }
                set(l, wx, y - 1, wz, (d > r - 2 && l.random.nextInt(3) == 0) ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
            }
    }

    // ================================================================== the village
    /** the stripped village: four houses round a square, one bed left with its wool. Returns where that bed is. */
    public static BlockPos village(ServerLevel l, BlockPos v) {
        int x0 = v.getX(), y = v.getY(), z0 = v.getZ();
        clearing(l, x0, y, z0, 24);
        // paths
        for (int k = -18; k <= 18; k++) {
            set(l, x0 + k, y - 1, z0, Blocks.DIRT_PATH.defaultBlockState());
            set(l, x0, y - 1, z0 + k, Blocks.DIRT_PATH.defaultBlockState());
            if (l.random.nextInt(3) == 0) set(l, x0 + k, y - 1, z0 + 1, Blocks.DIRT_PATH.defaultBlockState());
        }
        house(l, x0 - 12, y, z0 - 12, 7, Direction.SOUTH, 2, false);
        house(l, x0 + 12, y, z0 - 12, 7, Direction.WEST, 2, false);
        house(l, x0 - 12, y, z0 + 12, 7, Direction.EAST, 3, false);
        BlockPos bed = house(l, x0 + 12, y, z0 + 12, 9, Direction.WEST, 0, true);
        // the well, dry
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            set(l, x0 + x + 5, y - 1, z0 + z + 5, Blocks.COBBLESTONE.defaultBlockState());
            if (x != 0 || z != 0) set(l, x0 + x + 5, y, z0 + z + 5, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
            else for (int d = 1; d < 6; d++) set(l, x0 + 5, y - d, z0 + 5, Blocks.AIR.defaultBlockState());
        }
        for (int[] c : new int[][]{{-1, -1}, {1, 1}}) {
            set(l, x0 + 5 + c[0], y + 1, z0 + 5 + c[1], Blocks.COBBLESTONE_WALL.defaultBlockState());
            set(l, x0 + 5 + c[0], y + 2, z0 + 5 + c[1], Blocks.COBBLESTONE_WALL.defaultBlockState());
        }
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) set(l, x0 + 5 + x, y + 3, z0 + 5 + z, Blocks.SPRUCE_SLAB.defaultBlockState());
        // the fires are out
        set(l, x0 - 4, y, z0 - 3, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        set(l, x0 + 3, y, z0 + 7, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        // stripped beds left out in the square, wool gone, and a pile of the wool burnt black
        set(l, x0 - 5, y, z0 + 4, ModBlocks.EXTINGUISHED_BED.get().defaultBlockState().setValue(FacingBlock.FACING, Direction.EAST));
        set(l, x0 - 5, y, z0 + 5, ModBlocks.EXTINGUISHED_BED.get().defaultBlockState().setValue(FacingBlock.FACING, Direction.EAST));
        set(l, x0 + 7, y, z0 - 4, Blocks.BLACK_CARPET.defaultBlockState());
        set(l, x0 + 8, y, z0 - 4, Blocks.GRAY_CARPET.defaultBlockState());
        set(l, x0 + 7, y, z0 - 5, Blocks.BLACK_CARPET.defaultBlockState());
        set(l, x0 + 4, y, z0 - 6, Blocks.COMPOSTER.defaultBlockState());
        set(l, x0 - 7, y, z0 + 8, Blocks.HAY_BLOCK.defaultBlockState());
        set(l, x0 - 8, y, z0 + 8, Blocks.BARREL.defaultBlockState());
        NightDebt.LOG.info("[SETS] village at {}", v);
        return bed;
    }

    /** a small house; the chapel holds the last bed with wool */
    static BlockPos house(ServerLevel l, int cx, int y, int cz, int size, Direction door, int beds, boolean chapel) {
        int h = size / 2, top = chapel ? 5 : 4;
        BlockState wall = chapel ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState();
        BlockState corner = chapel ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Blocks.OAK_LOG.defaultBlockState();
        for (int x = -h; x <= h; x++)
            for (int z = -h; z <= h; z++) {
                set(l, cx + x, y - 1, cz + z, (chapel ? Blocks.POLISHED_ANDESITE : Blocks.SPRUCE_PLANKS).defaultBlockState());
                boolean edge = Math.abs(x) == h || Math.abs(z) == h;
                boolean cor = Math.abs(x) == h && Math.abs(z) == h;
                for (int yy = 0; yy < top; yy++) {
                    BlockState s = Blocks.AIR.defaultBlockState();
                    if (edge) {
                        s = cor ? corner : wall;
                        boolean mid = (Math.abs(x) == h && Math.abs(z) == 1) || (Math.abs(z) == h && Math.abs(x) == 1);
                        if (mid && (yy == 1 || yy == 2)) s = Blocks.GLASS_PANE.defaultBlockState();
                    }
                    set(l, cx + x, y + yy, cz + z, s);
                }
            }
        // the roof, a step wider than the walls
        for (int x = -h - 1; x <= h + 1; x++)
            for (int z = -h - 1; z <= h + 1; z++) {
                boolean rim = Math.abs(x) == h + 1 || Math.abs(z) == h + 1;
                set(l, cx + x, y + top, cz + z, rim ? Blocks.SPRUCE_SLAB.defaultBlockState() : (chapel ? Blocks.STONE_BRICK_SLAB : Blocks.DARK_OAK_PLANKS).defaultBlockState());
            }
        if (chapel) for (int k = 1; k <= 3; k++) set(l, cx, y + top + k, cz, k == 3 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICK_WALL.defaultBlockState());
        else set(l, cx + h - 1, y + top + 1, cz - h + 1, Blocks.COBBLESTONE.defaultBlockState());
        // the door stands open: nobody closed it on the way out
        int dx = door.getStepX() * h, dz = door.getStepZ() * h;
        set(l, cx + dx, y, cz + dz, Blocks.AIR.defaultBlockState());
        set(l, cx + dx, y + 1, cz + dz, Blocks.AIR.defaultBlockState());
        set(l, cx + dx + door.getStepX(), y - 1, cz + dz + door.getStepZ(), Blocks.DIRT_PATH.defaultBlockState());
        Direction back = door.getOpposite();
        Direction side = door.getClockWise();
        // the beds, stripped to the frame, against the back wall
        for (int i = 0; i < beds; i++) {
            int o = -h + 1 + i * 2;
            if (o > h - 1) break;
            BlockPos bp = new BlockPos(cx + back.getStepX() * (h - 1) + side.getStepX() * o, y, cz + back.getStepZ() * (h - 1) + side.getStepZ() * o);
            set(l, bp, ModBlocks.EXTINGUISHED_BED.get().defaultBlockState().setValue(FacingBlock.FACING, door));
        }
        if (!chapel) {
            BlockPos t = new BlockPos(cx + side.getStepX() * (h - 1), y, cz + side.getStepZ() * (h - 1));
            set(l, t, Blocks.CRAFTING_TABLE.defaultBlockState());
            set(l, t.above(), Blocks.CANDLE.defaultBlockState());
            set(l, new BlockPos(cx - side.getStepX() * (h - 1), y, cz - side.getStepZ() * (h - 1)), Blocks.BARREL.defaultBlockState());
        } else {
            // the last bed with its wool, by the altar, and a note above it
            BlockPos foot = new BlockPos(cx + back.getStepX() * (h - 3), y, cz + back.getStepZ() * (h - 3));
            BlockPos head = foot.relative(back);
            set(l, foot, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, back).setValue(BedBlock.PART, BedPart.FOOT));
            set(l, head, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, back).setValue(BedBlock.PART, BedPart.HEAD));
            BlockPos altar = head.relative(back);
            set(l, altar, Blocks.LECTERN.defaultBlockState());
            set(l, head.relative(side), Blocks.CANDLE.defaultBlockState());
            set(l, head.relative(side.getOpposite()), Blocks.CANDLE.defaultBlockState());
            for (int k = -2; k <= 2; k += 4) set(l, altar.relative(side, k), Blocks.STONE_BRICK_WALL.defaultBlockState());
            return head;
        }
        return null;
    }

    /** the writing on the wall, red, as if done with a finger */
    public static Entity scrawl(ServerLevel l, double x, double y, double z, float yaw, String key, float scale, ChatFormatting color) {
        Entity e = Compat.textDisplay(l, x, y, z, yaw, Component.translatable(key).withStyle(color), scale);
        if (e != null) e.addTag("nightdebt_scrawl");
        return e;
    }

    /** where the wall writing goes on the village's first house: (x, y, z, yaw) */
    public static double[] wallSpot(BlockPos v) { return new double[]{v.getX() - 7.95, v.getY() + 1.7, v.getZ() - 11.5, -90}; }

    public static void writeWall(ServerLevel l, BlockPos v) {
        double[] w = wallSpot(v);
        for (Entity e : l.getEntitiesOfClass(Entity.class, new net.minecraft.world.phys.AABB(w[0] - 2, w[1] - 2, w[2] - 2, w[0] + 2, w[1] + 2, w[2] + 2), e -> e.getTags().contains("nightdebt_scrawl"))) e.discard();
        scrawl(l, w[0], w[1], w[2], (float) w[3], "wall.nightdebt.count", 1.4f, ChatFormatting.DARK_RED);
    }

    /** the note in the chapel, on the wall behind the altar (the chapel's door faces west) */
    public static void writeNote(ServerLevel l, BlockPos bedHead) {
        scrawl(l, bedHead.getX() + 1.0 + 0.95, bedHead.getY() + 2.3, bedHead.getZ() + 0.5, 90, "wall.nightdebt.note", 0.32f, ChatFormatting.GRAY);
    }

    // ================================================================== the camps of the Awake
    /** where the three camps are, round the village */
    public static BlockPos[] campSites(ServerLevel l, BlockPos v) {
        BlockPos[] out = new BlockPos[3];
        double[] ang = {0.6, 2.6, 4.4};
        for (int i = 0; i < 3; i++) {
            BlockPos best = null;
            for (int tries = 0; tries < 12 && best == null; tries++) {
                double a = ang[i] + tries * 0.18 * (tries % 2 == 0 ? 1 : -1), d = 46 + tries * 5;
                int x = v.getX() + (int) (Math.cos(a) * d), z = v.getZ() + (int) (Math.sin(a) * d);
                if (dry(l, x, z) && dry(l, x + 4, z + 4) && dry(l, x - 4, z - 4)) best = new BlockPos(x, ground(l, x, z), z);
            }
            if (best == null) {
                int x = v.getX() + (int) (Math.cos(ang[i]) * 46), z = v.getZ() + (int) (Math.sin(ang[i]) * 46);
                best = new BlockPos(x, ground(l, x, z), z);
            }
            out[i] = best;
        }
        return out;
    }

    public static void camp(ServerLevel l, BlockPos c, int i) {
        int x0 = c.getX(), y = c.getY(), z0 = c.getZ();
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) {
                if (x * x + z * z > 30) continue;
                for (int yy = y; yy < y + 8; yy++) set(l, x0 + x, yy, z0 + z, Blocks.AIR.defaultBlockState());
                set(l, x0 + x, y - 1, z0 + z, l.random.nextInt(3) == 0 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.PODZOL.defaultBlockState());
                for (int yy = y - 2; yy > y - 30; yy--) {
                    BlockState below = l.getBlockState(new BlockPos(x0 + x, yy, z0 + z));
                    if (!below.isAir() && below.getFluidState().isEmpty()) break;
                    set(l, x0 + x, yy, z0 + z, Blocks.DIRT.defaultBlockState());
                }
            }
        // a lean-to of fence posts and slabs
        for (int x = -2; x <= 2; x += 4) for (int z = -3; z <= -1; z += 2) for (int yy = 0; yy < 3; yy++) set(l, x0 + x, y + yy, z0 + z, Blocks.SPRUCE_FENCE.defaultBlockState());
        for (int x = -3; x <= 3; x++) for (int z = -4; z <= 0; z++) set(l, x0 + x, y + 3, z0 + z, Blocks.DARK_OAK_SLAB.defaultBlockState());
        // the fire they never let go out, and candles all round it
        set(l, x0, y, z0 + 2, Blocks.SOUL_CAMPFIRE.defaultBlockState());
        int[][] cs = {{-2, 2}, {2, 2}, {0, 4}, {-3, 0}, {3, 0}, {1, -2}};
        for (int[] k : cs) set(l, x0 + k[0], y, z0 + k[1], Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.LIT, true).setValue(CandleBlock.CANDLES, 1 + l.random.nextInt(4)));
        // logs to sit on, never to lie on
        set(l, x0 - 2, y, z0 + 3, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        set(l, x0 + 2, y, z0 + 3, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        // a barricade of bed frames
        for (int x = -1; x <= 1; x++) set(l, x0 + x, y, z0 - 4, ModBlocks.EXTINGUISHED_BED.get().defaultBlockState().setValue(FacingBlock.FACING, Direction.SOUTH));
        set(l, x0, y + 1, z0 - 4, ModBlocks.EXTINGUISHED_BED.get().defaultBlockState().setValue(FacingBlock.FACING, Direction.NORTH));
        // and what they left
        BlockPos chest = new BlockPos(x0 - 1, y, z0 - 2);
        set(l, chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
        if (l.getBlockEntity(chest) instanceof Container box) {
            box.setItem(4, new ItemStack(ModItems.byName("journal_" + (i + 1))));
            box.setItem(13, new ItemStack(ModItems.byName("tablet_" + (i + 1))));
            box.setItem(0, new ItemStack(Items.BREAD, 4));
            box.setItem(8, new ItemStack(Items.TORCH, 8));
            if (i >= 1) box.setItem(10, new ItemStack(ModBlocks.SEAL_LANTERN.get(), 2));
            if (i >= 1) box.setItem(16, new ItemStack(ModItems.NIGHT_SHARD.get(), 2));
            if (i == 2) box.setItem(22, new ItemStack(ModItems.DAWN_TINCTURE.get(), 1));
            if (i == 0) box.setItem(22, new ItemStack(Items.LANTERN, 2));
        }
        set(l, x0 + 1, y, z0 - 2, Blocks.BARREL.defaultBlockState());
        AwakeVillagerEntity a = ModEntities.AWAKE.get().create(l);
        if (a != null) {
            a.moveTo(x0 + 1.5, y, z0 + 0.5, 180, 0);
            a.restrictTo(c, 5);
            l.addFreshEntity(a);
        }
    }

    // ================================================================== the black pillar
    public static final int PILLAR_H = 150;

    /** where the pillar stands: well away from the village, on dry ground */
    public static BlockPos pillarSite(ServerLevel l, BlockPos v) {
        for (int k = 0; k < 16; k++) {
            double a = -0.8 + k * 0.4;
            int x = v.getX() + (int) (Math.cos(a) * 95), z = v.getZ() + (int) (Math.sin(a) * 95);
            if (dry(l, x, z) && dry(l, x + 6, z + 6) && dry(l, x - 6, z - 6)) return new BlockPos(x, ground(l, x, z), z);
        }
        int x = v.getX() + 67, z = v.getZ() - 67;
        return new BlockPos(x, ground(l, x, z), z);
    }

    /** which side of the pillar faces the village: the door is there */
    public static Direction doorSide(BlockPos p, BlockPos v) {
        int dx = v.getX() - p.getX(), dz = v.getZ() - p.getZ();
        return Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
    }

    /** the spot on the ground in front of the door */
    public static BlockPos doorFront(BlockPos p, BlockPos v) { return p.relative(doorSide(p, v), 5); }

    /** the plaza round the foot of the pillar: built at once, quietly, before anyone sees it */
    public static void plaza(ServerLevel l, BlockPos p) {
        int x0 = p.getX(), y = p.getY(), z0 = p.getZ();
        for (int x = -9; x <= 9; x++)
            for (int z = -9; z <= 9; z++) {
                if (x * x + z * z > 90) continue;
                for (int yy = y; yy < y + 10; yy++) set(l, x0 + x, yy, z0 + z, Blocks.AIR.defaultBlockState());
                for (int yy = y - 3; yy < y - 1; yy++) set(l, x0 + x, yy, z0 + z, Blocks.DEEPSLATE.defaultBlockState());
                int k = l.random.nextInt(5);
                set(l, x0 + x, y - 1, z0 + z, (k == 0 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : k == 1 ? Blocks.DEEPSLATE_TILES : Blocks.POLISHED_BLACKSTONE_BRICKS).defaultBlockState());
            }
        int[][] cols = {{-7, -7}, {7, -7}, {-7, 7}, {7, 7}};
        for (int[] c : cols) {
            int h = 2 + l.random.nextInt(4);
            for (int yy = 0; yy < h; yy++) set(l, x0 + c[0], y + yy, z0 + c[1], ModBlocks.NIGHT_STONE.get().defaultBlockState());
            set(l, x0 + c[0], y + h, z0 + c[1], Blocks.CANDLE.defaultBlockState());
        }
    }

    /** one layer of the pillar (k from 0 at the ground up) */
    public static void pillarLayer(ServerLevel l, BlockPos p, BlockPos v, int k) {
        int y = p.getY() - 3 + k;
        if (y >= l.getMaxBuildHeight() - 1) return;
        Direction d = doorSide(p, v);
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++) {
                if (Math.abs(x) == 3 && Math.abs(z) == 3) continue;
                BlockState s = ModBlocks.NIGHT_STONE.get().defaultBlockState();
                // the door: two blocks high, in the face toward the village
                int along = d.getAxis() == Direction.Axis.X ? x : z, across = d.getAxis() == Direction.Axis.X ? z : x;
                boolean face = along == 3 * (d.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : -1);
                if (face && across == 0 && (y == p.getY() || y == p.getY() + 1)) s = ModBlocks.VAULT_DOOR.get().defaultBlockState();
                set(l, p.getX() + x, y, p.getZ() + z, s);
            }
    }

    /** the whole pillar at once */
    public static void pillar(ServerLevel l, BlockPos p, BlockPos v) { for (int k = 0; k < PILLAR_H; k++) pillarLayer(l, p, v, k); }

    /** take the pillar down, from the top (the Dawn) */
    public static void unpillar(ServerLevel l, BlockPos p, IntConsumer done) {
        for (int k = PILLAR_H; k >= 0; k--) {
            int y = p.getY() - 3 + k;
            final int kk = k;
            com.krolasyon.nightdebt.story.Story.later((PILLAR_H - k) / 3, () -> {
                for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
                    BlockPos b = new BlockPos(p.getX() + x, y, p.getZ() + z);
                    if (l.getBlockState(b).is(ModBlocks.NIGHT_STONE.get()) || l.getBlockState(b).is(ModBlocks.VAULT_DOOR.get())) l.setBlock(b, Blocks.AIR.defaultBlockState(), 3);
                }
                if (kk % 6 == 0) l.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, p.getX() + 0.5, y, p.getZ() + 0.5, 20, 3, 1, 3, 0.02);
                if (kk == 0) done.accept(0);
            });
        }
    }

    // ================================================================== a faded copy of your house
    /** remember where a player builds */
    public static void recordPlace(ServerPlayer p, BlockPos at) {
        CompoundTag d = p.getPersistentData();
        long[] old = d.getLongArray("nightdebt_built");
        int n = Math.min(old.length + 1, 400);
        long[] nu = new long[n];
        nu[0] = at.asLong();
        System.arraycopy(old, 0, nu, 1, n - 1);
        d.putLongArray("nightdebt_built", nu);
    }

    /** where the player has built the most, or null if they have built next to nothing */
    public static BlockPos homeOf(ServerPlayer p) {
        long[] b = p.getPersistentData().getLongArray("nightdebt_built");
        BlockPos best = null;
        int bn = 0;
        for (long a : b) {
            BlockPos pa = BlockPos.of(a);
            int n = 0;
            for (long c : b) if (BlockPos.of(c).distSqr(pa) < 49) n++;
            if (n > bn) { bn = n; best = pa; }
        }
        return bn >= 24 ? best : null;
    }

    /** build the house a player remembers into a crack: their own, copied, or the one they always build. Returns the door. */
    public static BlockPos memoryHouse(ServerLevel l, BlockPos at, ServerPlayer owner) {
        BlockPos home = homeOf(owner);
        int y = at.getY();
        if (home != null && home.distSqr(at) > 30 * 30) {
            int hy = ground(l, home.getX(), home.getZ());
            for (int x = -6; x <= 6; x++)
                for (int z = -6; z <= 6; z++)
                    for (int yy = -1; yy <= 9; yy++) {
                        BlockState s = l.getBlockState(new BlockPos(home.getX() + x, hy + yy, home.getZ() + z));
                        if (s.hasBlockEntity() || s.is(Blocks.WATER) || s.is(Blocks.LAVA)) s = Blocks.AIR.defaultBlockState();
                        if (yy == -1 && s.isAir()) s = Blocks.COARSE_DIRT.defaultBlockState();
                        set(l, at.getX() + x, y + yy, at.getZ() + z, s);
                    }
            NightDebt.LOG.info("[SETS] copied the house at {} into a crack at {}", home, at);
            return at.offset(0, 0, 7);
        }
        // nothing built yet: the house it remembers from some other world
        clearing(l, at.getX(), y, at.getZ(), 8);
        house(l, at.getX(), y, at.getZ(), 7, Direction.SOUTH, 1, false);
        set(l, at.getX() + 2, y, at.getZ() + 6, Blocks.FLOWER_POT.defaultBlockState());
        for (int k = -3; k <= 3; k++) set(l, at.getX() + k, y, at.getZ() + 6, k == 0 ? Blocks.AIR.defaultBlockState() : Blocks.OAK_FENCE.defaultBlockState());
        return at.offset(0, 0, 5);
    }

    // ================================================================== the Vault, under the pillar
    /** where the vault's floor centre is: straight under the pillar, deep in the ground */
    public static BlockPos vaultCenter(ServerLevel l, BlockPos pillar) {
        return new BlockPos(pillar.getX(), Math.max(l.getMinBuildHeight() + 16, pillar.getY() - 64), pillar.getZ());
    }

    /** is a point inside the vault round this centre */
    public static boolean inVault(BlockPos c, double x, double y, double z) {
        double dx = x - c.getX() - 0.5, dz = z - c.getZ() - 0.5;
        return dx * dx + dz * dz < 46 * 46 && y < c.getY() + 22 && y > c.getY() - 20;
    }

    /** where you stand at the foot of the stairs */
    public static BlockPos vaultEntry(BlockPos c) { return c.offset(3, 1, -3); }

    /** the ring of the stairwell, five wide, in order round it starting at the door */
    static int[][] ring(Direction door) {
        java.util.List<int[]> cells = new java.util.ArrayList<>();
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (Math.max(Math.abs(x), Math.abs(z)) == 2) cells.add(new int[]{x, z});
        cells.sort(java.util.Comparator.comparingDouble(c -> Math.atan2(c[1], c[0])));
        int start = 0;
        for (int k = 0; k < cells.size(); k++) if (cells.get(k)[0] == door.getStepX() * 2 && cells.get(k)[1] == door.getStepZ() * 2) start = k;
        int[][] out = new int[cells.size()][];
        for (int k = 0; k < cells.size(); k++) out[k] = cells.get((start + k) % cells.size());
        return out;
    }

    /** the key turns: the door goes, and inside the pillar a stair winds down through the rock into the vault */
    public static void openDoor(ServerLevel l, BlockPos p, BlockPos v) {
        BlockPos c = vaultCenter(l, p);
        if (!vaultBuilt(l, c)) vault(l, c);
        Direction d = doorSide(p, v);
        int top = p.getY() + 2, ceil = c.getY() + 22;
        for (int y = ceil; y <= top; y++)
            for (int x = -3; x <= 3; x++)
                for (int z = -3; z <= 3; z++) {
                    int m = Math.max(Math.abs(x), Math.abs(z));
                    BlockState s = m == 3 ? ModBlocks.NIGHT_STONE.get().defaultBlockState() : m == 2 ? Blocks.AIR.defaultBlockState() : ModBlocks.NIGHT_STONE.get().defaultBlockState();
                    if (m == 3 && Math.abs(x) == 3 && Math.abs(z) == 3 && y >= p.getY() - 3) continue;
                    set(l, p.getX() + x, y, p.getZ() + z, s);
                }
        // the core goes on down through the vault to its floor
        for (int y = c.getY() + 1; y < ceil; y++)
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) set(l, p.getX() + x, y, p.getZ() + z, ModBlocks.NIGHT_STONE.get().defaultBlockState());
        // the doorway
        for (int y = p.getY(); y <= p.getY() + 1; y++) {
            set(l, p.getX() + d.getStepX() * 3, y, p.getZ() + d.getStepZ() * 3, Blocks.AIR.defaultBlockState());
            set(l, p.getX() + d.getStepX() * 4, y, p.getZ() + d.getStepZ() * 4, Blocks.AIR.defaultBlockState());
        }
        set(l, p.getX() + d.getStepX() * 3, p.getY() - 1, p.getZ() + d.getStepZ() * 3, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        // the steps, round and round and down
        int[][] r = ring(d);
        int y = p.getY() - 1, k = 0;
        while (y >= c.getY()) {
            int[] cell = r[k % r.length];
            set(l, p.getX() + cell[0], y, p.getZ() + cell[1], Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            // a soul torch on the core every so often, so it is never quite dark on the way down
            if (k % 6 == 3 && (cell[0] == 0 || cell[1] == 0)) {
                Direction f = Math.abs(cell[0]) > 0 ? (cell[0] > 0 ? Direction.EAST : Direction.WEST) : (cell[1] > 0 ? Direction.SOUTH : Direction.NORTH);
                set(l, p.getX() + cell[0], y + 2, p.getZ() + cell[1], Blocks.SOUL_WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, f));
            }
            y--;
            k++;
        }
        l.playSound(null, p.getX(), p.getY(), p.getZ(), com.krolasyon.nightdebt.registry.ModSounds.get("pillar_rise"), net.minecraft.sounds.SoundSource.BLOCKS, 3f, 1.4f);
        NightDebt.LOG.info("[SETS] door opened at {}, vault at {}", p, c);
    }

    /** the Night Vault: a round floor and its lanterns; around it, terraces of empty beds going down into the dark */
    public static void vault(ServerLevel l, BlockPos c) {
        int cx = c.getX(), cy = c.getY(), cz = c.getZ();
        for (int x = -47; x <= 47; x++)
            for (int z = -47; z <= 47; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 47) continue;
                int ceil = cy + 22 - (int) (d * 0.28);
                if (d > 44) {
                    // seal it from the caves round it
                    for (int y = cy - 20; y <= ceil + 1; y++) set(l, cx + x, y, cz + z, Blocks.DEEPSLATE.defaultBlockState());
                    continue;
                }
                int floor;
                if (d <= 15) {
                    BlockState s = ((int) d % 4 == 0 ? Blocks.DEEPSLATE_TILES : Blocks.POLISHED_BLACKSTONE_BRICKS).defaultBlockState();
                    if (d > 14) s = ModBlocks.NIGHT_STONE.get().defaultBlockState();
                    floor = cy;
                    set(l, cx + x, cy, cz + z, s);
                    set(l, cx + x, cy - 1, cz + z, Blocks.DEEPSLATE.defaultBlockState());
                } else {
                    int ring = (int) ((d - 15) / 2.5);
                    floor = cy - 1 - ring;
                    set(l, cx + x, floor, cz + z, Blocks.DEEPSLATE_TILES.defaultBlockState());
                    for (int y = floor - 3; y < floor; y++) set(l, cx + x, y, cz + z, Blocks.DEEPSLATE.defaultBlockState());
                }
                for (int y = floor + 1; y <= ceil; y++) set(l, cx + x, y, cz + z, Blocks.AIR.defaultBlockState());
                set(l, cx + x, ceil + 1, cz + z, Blocks.DEEPSLATE.defaultBlockState());
                if (d > 15) {
                    double fr = (d - 15) % 2.5;
                    if (fr > 0.9 && fr < 1.9 && ((int) Math.floor(Math.atan2(z, x) * d)) % 2 == 0) {
                        Direction f = Math.abs(x) > Math.abs(z) ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
                        set(l, cx + x, floor + 1, cz + z, ModBlocks.EXTINGUISHED_BED.get().defaultBlockState().setValue(FacingBlock.FACING, f));
                    }
                }
            }
        // the columns that hold up the ground
        for (int k = 0; k < 12; k++) {
            double a = k * Math.PI / 6;
            int x = (int) Math.round(Math.cos(a) * 12), z = (int) Math.round(Math.sin(a) * 12);
            for (int yy = 1; yy <= 22; yy++) set(l, cx + x, cy + yy, cz + z, ModBlocks.NIGHT_STONE.get().defaultBlockState());
        }
        // four lanterns round the foot of the stairs: the one place the Sleepless will not come
        for (int[] o : new int[][]{{5, 0}, {-5, 0}, {0, 5}, {0, -5}}) {
            set(l, cx + o[0], cy + 1, cz + o[1], ModBlocks.NIGHT_STONE.get().defaultBlockState());
            set(l, cx + o[0], cy + 2, cz + o[1], ModBlocks.SEAL_LANTERN.get().defaultBlockState());
        }
        NightDebt.LOG.info("[SETS] vault built at {}", c);
    }

    public static boolean vaultBuilt(ServerLevel l, BlockPos c) { return l.getBlockState(c.offset(5, 2, 0)).is(ModBlocks.SEAL_LANTERN.get()); }

    /** a spot on the floor's edge, for something to come up out of the dark */
    public static BlockPos vaultEdge(ServerLevel l, BlockPos c, int i) {
        double a = i * 2.39996 + l.random.nextDouble() * 0.4;
        double r = 13.5;
        return new BlockPos(c.getX() + Mth.floor(Math.cos(a) * r), c.getY() + 1, c.getZ() + Mth.floor(Math.sin(a) * r));
    }
}
