package com.krolasyon.wendigo.game;

import com.krolasyon.wendigo.WendigoMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Where the story starts: a new world wakes up at a hunters' cabin deep in the frozen forest, the whole party together.
 * Built once, at the world spawn, only on a new world whose spawn is in the cold; the spawn is moved to its door.
 */
public final class Camp {
    private Camp() {}

    static Path marker(MinecraftServer s) { return s.getWorldPath(LevelResource.ROOT).resolve("wendigo_camp.txt"); }

    public static void onServerStarted(MinecraftServer server) {
        try {
            ServerLevel l = server.overworld();
            if (Files.exists(marker(server))) return;
            // an old world the mod was added to: leave it alone
            if (l.getGameTime() > 1200) { Files.writeString(marker(server), "skipped: old world"); return; }
            BlockPos spawn = l.getSharedSpawnPos();
            if (!Senses.cold(l, spawn) && !Settings.anyBiome) { Files.writeString(marker(server), "skipped: not cold"); return; }
            BlockPos at = dryGround(l, spawn);
            build(l, at);
            BlockPos door = at.offset(0, 0, 5);
            l.setDefaultSpawnPos(door, 180f);
            l.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(0, server);
            Files.writeString(marker(server), "camp at " + at.toShortString());
            WendigoMod.LOG.info("[Wendigo] the cabin stands at {}", at.toShortString());
        } catch (Exception e) {
            WendigoMod.LOG.warn("[Wendigo] could not build the camp: {}", e.toString());
        }
    }

    /** the nearest place, spiralling out, that is dry, fairly flat land rather than a frozen lake */
    static BlockPos dryGround(ServerLevel l, BlockPos from) {
        for (int r = 0; r < 160; r += 4) {
            for (int a = 0; a < Math.max(1, r * 2); a++) {
                double ang = a * Math.PI * 2 / Math.max(1, r * 2);
                int x = from.getX() + (int) Math.round(Math.cos(ang) * r), z = from.getZ() + (int) Math.round(Math.sin(ang) * r);
                l.getChunk(x >> 4, z >> 4);
                BlockPos g = ground(l, x, z);
                if (g == null) continue;
                int lo = g.getY(), hi = g.getY();
                boolean ok = true;
                for (int dx = -6; dx <= 6 && ok; dx += 3)
                    for (int dz = -6; dz <= 9 && ok; dz += 3) {
                        BlockPos q = ground(l, x + dx, z + dz);
                        if (q == null) ok = false;
                        else { lo = Math.min(lo, q.getY()); hi = Math.max(hi, q.getY()); }
                    }
                if (ok && hi - lo <= 3) return g;
            }
        }
        return l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, from);
    }

    /** the first free block above solid land, or null over water and ice */
    static BlockPos ground(ServerLevel l, int x, int z) {
        BlockPos top = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
        // not the top of a trunk: down to the earth it grows from
        while (top.getY() > l.getMinBuildHeight() + 1 && (l.getBlockState(top.below()).is(net.minecraft.tags.BlockTags.LOGS)
                || l.getBlockState(top.below()).is(net.minecraft.tags.BlockTags.LEAVES))) top = top.below();
        BlockState below = l.getBlockState(top.below());
        if (!below.getFluidState().isEmpty() || below.is(Blocks.ICE) || below.is(Blocks.PACKED_ICE)) return null;
        if (below.is(Blocks.SNOW)) {
            BlockState b2 = l.getBlockState(top.below(2));
            if (!b2.getFluidState().isEmpty() || b2.is(Blocks.ICE)) return null;
        }
        return top;
    }

    static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, 2 | 16); }

    /** the cabin: 7 wide, 6 deep, door to the south (+z); campfire in front */
    static void build(ServerLevel l, BlockPos at) {
        int y = at.getY();
        // clear a glade: trees out, ground levelled with packed dirt under snow
        for (int dx = -9; dx <= 9; dx++)
            for (int dz = -8; dz <= 13; dz++) {
                double d = Math.sqrt(dx * dx * 0.8 + (dz - 2.5) * (dz - 2.5) * 0.6);
                if (d > 10.5) continue;
                int x = at.getX() + dx, z = at.getZ() + dz;
                for (int yy = y; yy < y + 22; yy++) set(l, new BlockPos(x, yy, z), Blocks.AIR.defaultBlockState());
                for (int yy = y - 4; yy < y - 1; yy++)
                    if (l.getBlockState(new BlockPos(x, yy, z)).isAir() || !l.getBlockState(new BlockPos(x, yy, z)).getFluidState().isEmpty())
                        set(l, new BlockPos(x, yy, z), Blocks.DIRT.defaultBlockState());
                set(l, new BlockPos(x, y - 1, z), Blocks.SNOW_BLOCK.defaultBlockState());
                if ((dx * 7 + dz * 13 & 3) != 0 && !(Math.abs(dx) <= 4 && dz >= -3 && dz <= 3))
                    set(l, new BlockPos(x, y, z), Blocks.SNOW.defaultBlockState());
            }

        BlockState log = Blocks.SPRUCE_LOG.defaultBlockState(), planks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        // floor
        for (int dx = -3; dx <= 3; dx++) for (int dz = -2; dz <= 3; dz++) set(l, at.offset(dx, -1, dz), planks);
        // walls, logs at the corners, windows on the sides
        for (int h = 0; h < 4; h++)
            for (int dx = -3; dx <= 3; dx++)
                for (int dz = -2; dz <= 3; dz++) {
                    boolean edge = Math.abs(dx) == 3 || dz == -2 || dz == 3;
                    if (!edge) { set(l, at.offset(dx, h, dz), Blocks.AIR.defaultBlockState()); continue; }
                    boolean corner = Math.abs(dx) == 3 && (dz == -2 || dz == 3);
                    BlockState s = corner || h == 3 ? log : planks;
                    if (h == 1 && !corner && ((Math.abs(dx) == 3 && dz == 0) || (dz == -2 && Math.abs(dx) == 1)))
                        s = Blocks.GLASS_PANE.defaultBlockState();
                    set(l, at.offset(dx, h, dz), s);
                }
        // the roof: stairs up both sides to a ridge of planks; gables filled under it
        for (int step = 0; step < 4; step++)
            for (int dz = -3; dz <= 4; dz++) {
                set(l, at.offset(-4 + step, 4 + step, dz), Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
                set(l, at.offset(4 - step, 4 + step, dz), Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
            }
        for (int dz = -3; dz <= 4; dz++) {
            set(l, at.offset(0, 8, dz), planks);
            set(l, at.offset(0, 9, dz), Blocks.SNOW.defaultBlockState());
        }
        for (int dx = -3; dx <= 3; dx++)
            for (int yy = 4; yy <= 4 + (3 - Math.abs(dx)); yy++) {
                set(l, at.offset(dx, yy, -2), planks);
                set(l, at.offset(dx, yy, 3), planks);
            }
        // the door, south
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
        set(l, at.offset(0, 0, 3), door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(l, at.offset(0, 1, 3), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        // inside: four beds along the back wall, a chest, a table, a stove, a lantern
        for (int i = 0; i < 4; i++) {
            int dx = i < 2 ? -2 + i : 1 + (i - 2);
            BlockState bed = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
            set(l, at.offset(dx, 0, -1), bed.setValue(BedBlock.PART, BedPart.HEAD));
            set(l, at.offset(dx, 0, 0), bed.setValue(BedBlock.PART, BedPart.FOOT));
        }
        set(l, at.offset(-2, 0, 2), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST));
        set(l, at.offset(2, 0, 2), Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.WEST));
        set(l, at.offset(2, 0, 1), Blocks.CRAFTING_TABLE.defaultBlockState());
        set(l, at.offset(0, 3, 0), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        fill(l, at.offset(-2, 0, 2));
        // the porch: a bench of logs round a campfire, a sign by the door
        BlockPos fire = at.offset(0, 0, 8);
        set(l, fire.below(), Blocks.COBBLESTONE.defaultBlockState());
        set(l, fire, Blocks.CAMPFIRE.defaultBlockState());
        set(l, fire.offset(-2, 0, 0), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        set(l, fire.offset(2, 0, 0), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        set(l, fire.offset(0, 0, 2), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        set(l, at.offset(2, 0, 6), Blocks.SPRUCE_LOG.defaultBlockState());                  // a chopping stump
        BlockPos signAt = at.offset(-2, 0, 5);
        set(l, signAt, Blocks.SPRUCE_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, 8));
        if (l.getBlockEntity(signAt) instanceof SignBlockEntity s) {
            SignText t = new SignText();
            for (int i = 0; i < 4; i++) t = t.setMessage(i, Component.translatable("wendigo.sign." + i));
            s.setText(t, true);
            s.setChanged();
        }
        // the woodpile by the wall
        for (int dz = -1; dz <= 1; dz++) for (int h = 0; h < 2; h++)
            set(l, at.offset(4, h, dz), Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
    }

    static void fill(ServerLevel l, BlockPos p) {
        if (!(l.getBlockEntity(p) instanceof ChestBlockEntity c)) return;
        ItemStack[] loot = {
                new ItemStack(Items.TORCH, 24), new ItemStack(Items.BREAD, 12), new ItemStack(Items.COOKED_PORKCHOP, 8),
                new ItemStack(Items.FLINT_AND_STEEL), new ItemStack(Items.FLINT_AND_STEEL), new ItemStack(Items.STONE_AXE),
                new ItemStack(Items.STONE_AXE), new ItemStack(Items.STONE_SWORD), new ItemStack(Items.STONE_SWORD),
                new ItemStack(Items.LEATHER_CHESTPLATE), new ItemStack(Items.LEATHER_CHESTPLATE), new ItemStack(Items.LANTERN, 2),
                new ItemStack(Items.COAL, 10), new ItemStack(Items.BOW), new ItemStack(Items.ARROW, 16), new ItemStack(Items.SPRUCE_LOG, 16)};
        for (int i = 0; i < loot.length; i++) c.setItem(i, loot[i]);
    }
}
