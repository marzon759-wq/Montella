package com.krolasyon.wendigo.game;

import com.krolasyon.wendigo.WendigoMod;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameRules.IntegerValue;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.storage.LevelResource;

public final class Camp {
   private Camp() {
   }

   static Path marker(MinecraftServer s) {
      return s.getWorldPath(LevelResource.ROOT).resolve("wendigo_camp.txt");
   }

   public static void onServerStarted(MinecraftServer server) {
      try {
         ServerLevel l = server.overworld();
         if (Files.exists(marker(server))) {
            return;
         }

         if (l.getGameTime() > 1200L) {
            Files.writeString(marker(server), "skipped: old world");
            return;
         }

         BlockPos spawn = l.getSharedSpawnPos();
         if (!Senses.cold(l, spawn) && !Settings.anyBiome) {
            Files.writeString(marker(server), "skipped: not cold");
            return;
         }

         BlockPos at = dryGround(l, spawn);
         build(l, at);
         BlockPos door = at.offset(0, 0, 5);
         l.setDefaultSpawnPos(door, 180.0F);
         ((IntegerValue)l.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS)).set(0, server);
         Files.writeString(marker(server), "camp at " + at.toShortString());
         WendigoMod.LOG.info("[Wendigo] the cabin stands at {}", at.toShortString());
      } catch (Exception var51) {
         WendigoMod.LOG.warn("[Wendigo] could not build the camp: {}", var51.toString());
      }
   }

   static BlockPos dryGround(ServerLevel l, BlockPos from) {
      for (int r = 0; r < 160; r += 4) {
         for (int a = 0; a < Math.max(1, r * 2); a++) {
            double ang = (double)a * Math.PI * 2.0 / (double)Math.max(1, r * 2);
            int x = from.getX() + (int)Math.round(Math.cos(ang) * (double)r);
            int z = from.getZ() + (int)Math.round(Math.sin(ang) * (double)r);
            l.getChunk(x >> 4, z >> 4);
            BlockPos g = ground(l, x, z);
            if (g != null) {
               int lo = g.getY();
               int hi = g.getY();
               boolean ok = true;

               for (int dx = -6; dx <= 6 && ok; dx += 3) {
                  for (int dz = -6; dz <= 9 && ok; dz += 3) {
                     BlockPos q = ground(l, x + dx, z + dz);
                     if (q == null) {
                        ok = false;
                     } else {
                        lo = Math.min(lo, q.getY());
                        hi = Math.max(hi, q.getY());
                     }
                  }
               }

               if (ok && hi - lo <= 3) {
                  return g;
               }
            }
         }
      }

      return l.getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, from);
   }

   static BlockPos ground(ServerLevel l, int x, int z) {
      BlockPos top = l.getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));

      while (
         top.getY() > l.getMinBuildHeight() + 1
            && (l.getBlockState(top.below()).is(BlockTags.LOGS) || l.getBlockState(top.below()).is(BlockTags.LEAVES))
      ) {
         top = top.below();
      }

      BlockState below = l.getBlockState(top.below());
      if (below.getFluidState().isEmpty() && !below.is(Blocks.ICE) && !below.is(Blocks.PACKED_ICE)) {
         if (below.is(Blocks.SNOW)) {
            BlockState b2 = l.getBlockState(top.below(2));
            if (!b2.getFluidState().isEmpty() || b2.is(Blocks.ICE)) {
               return null;
            }
         }

         return top;
      } else {
         return null;
      }
   }

   static void set(ServerLevel l, BlockPos p, BlockState s) {
      l.setBlock(p, s, 18);
   }

   static void build(ServerLevel l, BlockPos at) {
      int y = at.getY();

      for (int dx = -9; dx <= 9; dx++) {
         for (int dz = -8; dz <= 13; dz++) {
            double d = Math.sqrt((double)(dx * dx) * 0.8 + ((double)dz - 2.5) * ((double)dz - 2.5) * 0.6);
            if (!(d > 10.5)) {
               int x = at.getX() + dx;
               int z = at.getZ() + dz;

               for (int yy = y; yy < y + 22; yy++) {
                  set(l, new BlockPos(x, yy, z), Blocks.AIR.defaultBlockState());
               }

               for (int yy = y - 4; yy < y - 1; yy++) {
                  if (l.getBlockState(new BlockPos(x, yy, z)).isAir() || !l.getBlockState(new BlockPos(x, yy, z)).getFluidState().isEmpty()) {
                     set(l, new BlockPos(x, yy, z), Blocks.DIRT.defaultBlockState());
                  }
               }

               set(l, new BlockPos(x, y - 1, z), Blocks.SNOW_BLOCK.defaultBlockState());
               if ((dx * 7 + dz * 13 & 3) != 0 && (Math.abs(dx) > 4 || dz < -3 || dz > 3)) {
                  set(l, new BlockPos(x, y, z), Blocks.SNOW.defaultBlockState());
               }
            }
         }
      }

      BlockState log = Blocks.SPRUCE_LOG.defaultBlockState();
      BlockState planks = Blocks.SPRUCE_PLANKS.defaultBlockState();

      for (int dx = -3; dx <= 3; dx++) {
         for (int dzx = -2; dzx <= 3; dzx++) {
            set(l, at.offset(dx, -1, dzx), planks);
         }
      }

      for (int h = 0; h < 4; h++) {
         for (int dx = -3; dx <= 3; dx++) {
            for (int dzx = -2; dzx <= 3; dzx++) {
               boolean edge = Math.abs(dx) == 3 || dzx == -2 || dzx == 3;
               if (!edge) {
                  set(l, at.offset(dx, h, dzx), Blocks.AIR.defaultBlockState());
               } else {
                  boolean corner = Math.abs(dx) == 3 && (dzx == -2 || dzx == 3);
                  BlockState s = !corner && h != 3 ? planks : log;
                  if (h == 1 && !corner && (Math.abs(dx) == 3 && dzx == 0 || dzx == -2 && Math.abs(dx) == 1)) {
                     s = connectedWindow(Blocks.GLASS_PANE.defaultBlockState(), dx);
                  }

                  set(l, at.offset(dx, h, dzx), s);
               }
            }
         }
      }

      for (int step = 0; step < 4; step++) {
         for (int dzxx = -3; dzxx <= 4; dzxx++) {
            set(l, at.offset(-4 + step, 4 + step, dzxx), (BlockState)Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
            set(l, at.offset(4 - step, 4 + step, dzxx), (BlockState)Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
         }
      }

      for (int dzxx = -3; dzxx <= 4; dzxx++) {
         set(l, at.offset(0, 8, dzxx), planks);
         set(l, at.offset(0, 9, dzxx), Blocks.SNOW.defaultBlockState());
      }

      for (int dx = -3; dx <= 3; dx++) {
         for (int yyx = 4; yyx <= 4 + (3 - Math.abs(dx)); yyx++) {
            set(l, at.offset(dx, yyx, -2), planks);
            set(l, at.offset(dx, yyx, 3), planks);
         }
      }

      BlockState door = (BlockState)Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
      set(l, at.offset(0, 0, 3), (BlockState)door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
      set(l, at.offset(0, 1, 3), (BlockState)door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));

      for (int i = 0; i < 4; i++) {
         int dx = i < 2 ? -2 + i : 1 + (i - 2);
         BlockState bed = (BlockState)Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
         set(l, at.offset(dx, 0, -1), (BlockState)bed.setValue(BedBlock.PART, BedPart.HEAD));
         set(l, at.offset(dx, 0, 0), (BlockState)bed.setValue(BedBlock.PART, BedPart.FOOT));
      }

      set(l, at.offset(-2, 0, 2), (BlockState)Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST));
      set(l, at.offset(2, 0, 2), (BlockState)Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.WEST));
      set(l, at.offset(2, 0, 1), Blocks.CRAFTING_TABLE.defaultBlockState());
      set(l, at.offset(-3, 4, 0), (BlockState)log.setValue(RotatedPillarBlock.AXIS, Axis.X));
      set(l, at.offset(-2, 4, 0), (BlockState)log.setValue(RotatedPillarBlock.AXIS, Axis.X));
      set(l, at.offset(-1, 4, 0), (BlockState)log.setValue(RotatedPillarBlock.AXIS, Axis.X));
      set(l, at.offset(0, 4, 0), (BlockState)log.setValue(RotatedPillarBlock.AXIS, Axis.X));
      set(l, at.offset(1, 4, 0), (BlockState)log.setValue(RotatedPillarBlock.AXIS, Axis.X));
      set(l, at.offset(2, 4, 0), (BlockState)log.setValue(RotatedPillarBlock.AXIS, Axis.X));
      set(l, at.offset(3, 4, 0), (BlockState)log.setValue(RotatedPillarBlock.AXIS, Axis.X));
      set(l, at.offset(0, 3, 0), (BlockState)Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
      fill(l, at.offset(-2, 0, 2));
      BlockPos fire = at.offset(0, 0, 8);
      set(l, fire.below(), Blocks.COBBLESTONE.defaultBlockState());
      set(l, fire, Blocks.CAMPFIRE.defaultBlockState());
      set(l, fire.offset(-2, 0, 0), (BlockState)Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.Z));
      set(l, fire.offset(2, 0, 0), (BlockState)Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.Z));
      set(l, fire.offset(0, 0, 2), (BlockState)Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.X));
      set(l, at.offset(2, 0, 6), Blocks.SPRUCE_LOG.defaultBlockState());
      BlockPos signAt = at.offset(-2, 0, 5);
      set(l, signAt, (BlockState)Blocks.SPRUCE_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, 8));
      if (l.getBlockEntity(signAt) instanceof SignBlockEntity s) {
         SignText t = new SignText();

         for (int i = 0; i < 4; i++) {
            t = t.setMessage(i, Component.translatable("wendigo.sign." + i));
         }

         s.setText(t, true);
         s.setChanged();
      }

      for (int dzxx = -1; dzxx <= 1; dzxx++) {
         for (int h = 0; h < 2; h++) {
            set(l, at.offset(4, h, dzxx + 2), (BlockState)Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.Z));
         }
      }
   }

   static void fill(ServerLevel l, BlockPos p) {
      if (l.getBlockEntity(p) instanceof ChestBlockEntity c) {
         ItemStack[] var5 = new ItemStack[]{
            new ItemStack(Items.TORCH, 24),
            new ItemStack(Items.BREAD, 12),
            new ItemStack(Items.COOKED_PORKCHOP, 8),
            new ItemStack(Items.FLINT_AND_STEEL),
            new ItemStack(Items.FLINT_AND_STEEL),
            new ItemStack(Items.STONE_AXE),
            new ItemStack(Items.STONE_AXE),
            new ItemStack(Items.STONE_SWORD),
            new ItemStack(Items.STONE_SWORD),
            new ItemStack(Items.LEATHER_CHESTPLATE),
            new ItemStack(Items.LEATHER_CHESTPLATE),
            new ItemStack(Items.LANTERN, 2),
            new ItemStack(Items.COAL, 10),
            new ItemStack(Items.BOW),
            new ItemStack(Items.ARROW, 16),
            new ItemStack(Items.SPRUCE_LOG, 16)
         };

         for (int i = 0; i < var5.length; i++) {
            c.setItem(i, var5[i]);
         }
      }
   }

   private static BlockState connectedWindow(BlockState var0, int var1) {
      return Math.abs(var1) == 3
         ? (BlockState)((BlockState)var0.setValue(BlockStateProperties.NORTH, Boolean.TRUE)).setValue(BlockStateProperties.SOUTH, Boolean.TRUE)
         : (BlockState)((BlockState)var0.setValue(BlockStateProperties.EAST, Boolean.TRUE)).setValue(BlockStateProperties.WEST, Boolean.TRUE);
   }
}
