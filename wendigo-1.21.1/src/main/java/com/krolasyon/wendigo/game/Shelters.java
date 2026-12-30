package com.krolasyon.wendigo.game;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

public final class Shelters {
   private Shelters() {
   }

   public static boolean wood(BlockState s) {
      return s.getBlock() instanceof DoorBlock && s.is(BlockTags.WOODEN_DOORS) && s.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
   }

   public static boolean entrance(BlockState s) {
      return wood(s) || s.getBlock() instanceof FenceGateBlock;
   }

   public static boolean open(BlockState s) {
      return entrance(s) && (Boolean)s.getValue(DoorBlock.OPEN);
   }

   public static boolean toggle(ServerLevel l, BlockPos pos, Entity mob, boolean open) {
      if (l.hasChunkAt(pos) && ForgeEventFactory.getMobGriefingEvent(l, mob)) {
         BlockState s = l.getBlockState(pos);
         if (entrance(s) && !(Boolean)s.getValue(DoorBlock.POWERED) && open(s) != open) {
            if (wood(s)) {
               ((DoorBlock)s.getBlock()).setOpen(mob, l, s, pos, open);
            } else {
               l.setBlock(pos, (BlockState)s.setValue(FenceGateBlock.OPEN, open), 3);
               l.playSound(null, pos, open ? SoundEvents.FENCE_GATE_OPEN : SoundEvents.FENCE_GATE_CLOSE, SoundSource.BLOCKS, 1.0F, 0.82F);
               l.gameEvent(mob, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
            }

            return open(l.getBlockState(pos)) == open;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static Vec3 outside(ServerLevel l, BlockPos door, Vec3 inside) {
      Vec3 out = Vec3.atLowerCornerOf(((Direction)l.getBlockState(door).getValue(DoorBlock.FACING)).getNormal());
      return Vec3.atBottomCenterOf(door).subtract(inside).dot(out) < 0.0 ? out.scale(-1.0) : out;
   }

   public static BlockPos find(ServerLevel l, BlockPos origin, Vec3 from, BlockPos avoid, int radius, int height, boolean gates) {
      double score = Double.MAX_VALUE;
      BlockPos best = null;
      int x0 = origin.getX() - radius;
      int z0 = origin.getZ() - radius;
      int x1 = origin.getX() + radius;
      int z1 = origin.getZ() + radius;
      int low = Math.max(l.getMinBuildHeight(), origin.getY() - height);
      int high = Math.min(l.getMaxBuildHeight() - 1, origin.getY() + height);

      for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) {
         for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
            LevelChunk chunk = l.getChunkSource().getChunkNow(cx, cz);
            if (chunk != null) {
               for (int cy = low >> 4; cy <= high >> 4; cy++) {
                  LevelChunkSection section = chunk.getSection(l.getSectionIndex(cy << 4));
                  if (!section.hasOnlyAir() && section.maybeHas(Shelters::entrance)) {
                     for (int y = Math.max(low, cy << 4); y <= Math.min(high, (cy << 4) + 15); y++) {
                        for (int x = Math.max(x0, cx << 4); x <= Math.min(x1, (cx << 4) + 15); x++) {
                           for (int z = Math.max(z0, cz << 4); z <= Math.min(z1, (cz << 4) + 15); z++) {
                              BlockState s = section.getBlockState(x & 15, y & 15, z & 15);
                              if (wood(s) || gates && s.getBlock() instanceof FenceGateBlock) {
                                 BlockPos pos = new BlockPos(x, y, z);
                                 if (!pos.equals(avoid) && l.getWorldBorder().isWithinBounds(pos)) {
                                    double cost = Math.sqrt(pos.distSqr(origin))
                                       + 0.47 * Vec3.atBottomCenterOf(pos).distanceTo(from)
                                       + (double)Math.abs(origin.getY() - y) * 0.9
                                       + (double)(wood(s) ? 0 : 8)
                                       - (double)(open(s) ? 3 : 0);
                                    if (!(cost >= score)) {
                                       Vec3 outside = outside(l, pos, Vec3.atBottomCenterOf(origin));
                                       BlockPos approach = BlockPos.containing(Vec3.atBottomCenterOf(pos).add(outside));
                                       if (l.hasChunkAt(approach) && !l.getBlockState(approach.above()).isCollisionShapeFullBlock(l, approach.above())) {
                                          best = pos;
                                          score = cost;
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return best;
   }

   private static boolean glass(BlockState s) {
      return s.is(net.minecraftforge.common.Tags.Blocks.GLASS_BLOCKS) || s.is(net.minecraftforge.common.Tags.Blocks.GLASS_PANES);
   }

   private static boolean free(ServerLevel l, BlockPos p) {
      return l.getBlockState(p).getCollisionShape(l, p).isEmpty();
   }

   /** a pane somebody indoors could be watched through: glass with a roof on one side and open ground on the other */
   public static BlockPos window(ServerLevel l, BlockPos origin, Vec3 from, int radius, int height) {
      BlockPos best = null;
      double score = 1.0E9;

      for (int cx = origin.getX() - radius >> 4; cx <= origin.getX() + radius >> 4; cx++) {
         for (int cz = origin.getZ() - radius >> 4; cz <= origin.getZ() + radius >> 4; cz++) {
            LevelChunk chunk = l.getChunkSource().getChunkNow(cx, cz);
            if (chunk == null) {
               continue;
            }

            for (int y = Math.max(l.getMinBuildHeight(), origin.getY() - height); y <= Math.min(l.getMaxBuildHeight() - 1, origin.getY() + height); y++) {
               LevelChunkSection section = chunk.getSection(l.getSectionIndex(y));
               if (section.hasOnlyAir() || !section.maybeHas(Shelters::glass)) {
                  continue;
               }

               for (int x = Math.max(origin.getX() - radius, cx << 4); x <= Math.min(origin.getX() + radius, (cx << 4) + 15); x++) {
                  for (int z = Math.max(origin.getZ() - radius, cz << 4); z <= Math.min(origin.getZ() + radius, (cz << 4) + 15); z++) {
                     if (glass(section.getBlockState(x & 15, y & 15, z & 15))) {
                        BlockPos p = new BlockPos(x, y, z);
                        Vec3 out = outward(l, p, Vec3.atCenterOf(origin));
                        BlockPos o = BlockPos.containing(Vec3.atCenterOf(p).add(out));
                        int g = Senses.ground(l, o.getX() + 0.5, o.getZ() + 0.5).getY();
                        // the sill has to be between its knees and its eyes
                        if (l.canSeeSky(o) && free(l, o) && free(l, o.above()) && y - g >= 0 && y - g <= 3 && !l.canSeeSky(BlockPos.containing(Vec3.atCenterOf(p).subtract(out)))) {
                           double c = Math.sqrt(p.distSqr(origin)) + 0.3 * Vec3.atCenterOf(p).distanceTo(from) + Math.abs(y - g - 1.5);
                           if (c < score) {
                              score = c;
                              best = p;
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return best;
   }

   /** the horizontal direction out of the house through this opening */
   public static Vec3 outward(ServerLevel l, BlockPos p, Vec3 inside) {
      BlockState s = l.getBlockState(p);
      if (entrance(s)) {
         return outside(l, p, inside);
      }

      Direction best = null;
      double top = -1.0E9;

      for (Direction d : Direction.Plane.HORIZONTAL) {
         BlockPos q = p.relative(d);
         if (free(l, q)) {
            Vec3 n = Vec3.atLowerCornerOf(d.getNormal());
            double v = Vec3.atCenterOf(p).subtract(inside).dot(n) * 0.2 + (l.canSeeSky(q) ? 6.0 : 0.0) + (free(l, p.relative(d.getOpposite())) ? 3.0 : 0.0);
            if (v > top) {
               top = v;
               best = d;
            }
         }
      }

      return best == null ? new Vec3(0.0, 0.0, 1.0) : Vec3.atLowerCornerOf(best.getNormal());
   }

   /** is there a hole here that something thin could climb through? */
   public static boolean gap(ServerLevel l, BlockPos p) {
      return p != null && free(l, p) && (free(l, p.above()) || free(l, p.below()));
   }

   /** the pane and the ones that fall with it */
   public static boolean smash(ServerLevel l, BlockPos p, Entity mob) {
      if (p == null || !ForgeEventFactory.getMobGriefingEvent(l, mob) || !glass(l.getBlockState(p))) {
         return false;
      }

      for (BlockPos q : new BlockPos[]{p, p.above(), p.below()}) {
         if (glass(l.getBlockState(q))) {
            l.destroyBlock(q, false, mob);
         }
      }

      return true;
   }
}
