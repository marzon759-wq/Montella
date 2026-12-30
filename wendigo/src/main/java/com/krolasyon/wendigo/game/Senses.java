package com.krolasyon.wendigo.game;

import com.krolasyon.wendigo.compat.Compat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class Senses {
   private Senses() {
   }

   public static boolean seenBy(Player p, LivingEntity e) {
      if (!p.isSpectator() && p.isAlive()) {
         Vec3 eye = p.getEyePosition();
         Vec3 look = p.getViewVector(1.0F);

         for (double h : new double[]{0.4, 1.7, 3.1}) {
            Vec3 to = e.position().add(0.0, h, 0.0).subtract(eye);
            double d = to.length();
            if (d < 0.01) {
               return true;
            }

            double d2 = look.dot(to.scale(1.0 / d));
            double d3 = d < 8.0 ? 0.45 : 0.72;
            if (d2 > d3 && clear(p.level(), eye, e.position().add(0.0, h, 0.0), p)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean clear(Level l, Vec3 a, Vec3 b, Entity who) {
      return l.clip(new ClipContext(a, b, Block.VISUAL, Fluid.NONE, who)).getType() == Type.MISS;
   }

   public static boolean inSight(Player p, Vec3 at) {
      return clear(p.level(), p.getEyePosition(), at, p);
   }

   public static boolean isFire(BlockState s) {
      return s.is(Blocks.FIRE)
         || s.is(Blocks.SOUL_FIRE)
         || s.is(Blocks.LAVA)
         || s.is(Blocks.MAGMA_BLOCK)
         || (s.is(Blocks.CAMPFIRE) || s.is(Blocks.SOUL_CAMPFIRE)) && (Boolean)s.getValue(CampfireBlock.LIT);
   }

   public static boolean fireNear(Level l, BlockPos pos, int r) {
      MutableBlockPos m = new MutableBlockPos();

      for (int y = -2; y <= 2; y++) {
         for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
               m.set(pos.getX() + x, pos.getY() + y, pos.getZ() + z);
               if (l.hasChunkAt(m) && isFire(l.getBlockState(m))) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   public static boolean holdsFire(Player p) {
      for (ItemStack s : new ItemStack[]{p.getMainHandItem(), p.getOffhandItem()}) {
         if (s.is(Items.TORCH)
            || s.is(Items.SOUL_TORCH)
            || s.is(Items.LANTERN)
            || s.is(Items.SOUL_LANTERN)
            || s.is(Items.FLINT_AND_STEEL)
            || s.is(Items.FIRE_CHARGE)
            || s.is(Items.CAMPFIRE)
            || s.is(Items.LAVA_BUCKET)) {
            return true;
         }
      }

      return p.isOnFire();
   }

   public static int light(Level l, BlockPos p) {
      return l.getBrightness(LightLayer.BLOCK, p);
   }

   public static boolean cold(Level l, BlockPos p) {
      return Settings.anyBiome || Compat.temperature(l, p) <= 0.35F;
   }

   public static boolean night(Level l) {
      long t = l.getDayTime() % 24000L;
      return t > 12800L && t < 23200L;
   }

   public static boolean indoors(Level l, BlockPos p) {
      return !l.canSeeSky(p.above());
   }

   public static List<ServerPlayer> playersNear(ServerLevel l, Vec3 c, double r) {
      ArrayList<ServerPlayer> out = new ArrayList<>();

      for (ServerPlayer p : l.players()) {
         if (!p.isSpectator() && !p.isCreative() && p.isAlive() && p.position().distanceToSqr(c) < r * r) {
            out.add(p);
         }
      }

      return out;
   }

   public static BlockPos ground(ServerLevel l, double x, double z) {
      return l.getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(x, 0.0, z));
   }

   public static BlockPos trunkNear(Level l, BlockPos c, int r) {
      BlockPos best = null;
      double bd = 1.0E9;
      MutableBlockPos m = new MutableBlockPos();

      for (int x = -r; x <= r; x++) {
         for (int z = -r; z <= r; z++) {
            for (int y = 0; y <= 2; y++) {
               m.set(c.getX() + x, c.getY() + y, c.getZ() + z);
               double d;
               if (l.hasChunkAt(m) && l.getBlockState(m).is(BlockTags.LOGS) && (d = (double)(x * x + z * z)) < bd) {
                  bd = d;
                  best = m.immutable().atY(c.getY());
               }
            }
         }
      }

      return best;
   }

   /** the first thing with a collision shape between two points, or null */
   public static BlockPos solidBetween(Level l, Vec3 a, Vec3 b, Entity who) {
      net.minecraft.world.phys.BlockHitResult h = l.clip(new ClipContext(a, b, Block.COLLIDER, Fluid.NONE, who));
      return h.getType() == Type.MISS ? null : h.getBlockPos();
   }

   public static Vec3 cover(ServerLevel l, LivingEntity self, Player p, Vec3 pp, Vec3 look, double dist) {
      Vec3 best = null;
      double bs = -1.0E9;

      for (int i = 0; i < 14; i++) {
         double a = (double)i / 14.0 * Math.PI * 2.0 + self.getRandom().nextDouble() * 0.3;
         Vec3 dir = new Vec3(Math.cos(a), 0.0, Math.sin(a));
         Vec3 c = pp.add(dir.scale(dist));
         if (l.hasChunkAt(BlockPos.containing(c))) {
            BlockPos g = ground(l, c.x, c.z);
            BlockPos trunk = trunkNear(l, g, 4);
            if (trunk != null) {
               Vec3 tc = Vec3.atBottomCenterOf(trunk);
               Vec3 away = tc.subtract(pp).multiply(1.0, 0.0, 1.0).normalize();
               Vec3 spot = tc.add(away.scale(1.3));
               if (l.hasChunkAt(BlockPos.containing(spot))) {
                  BlockPos sg = ground(l, spot.x, spot.z);
                  if (Math.abs(sg.getY() - g.getY()) <= 4 && l.getBlockState(sg.below()).isSolid()) {
                     Vec3 s = Vec3.atBottomCenterOf(sg);
                     if (l.noCollision(self, self.getBoundingBox().move(s.subtract(self.position()))) && l.getFluidState(sg).isEmpty()) {
                        double score = -look.dot(dir) * 3.0
                           - s.distanceTo(self.position()) * 0.08
                           + (double)(clear(l, pp.add(0.0, 1.62, 0.0), s.add(0.0, 2.5, 0.0), self) ? -4 : 2)
                           + (double)(light(l, sg) < 7 ? 1 : -3);
                        if (score > bs) {
                           bs = score;
                           best = s;
                        }
                     }
                  }
               }
            }
         }
      }

      return best;
   }

   public static Vec3 away(ServerLevel l, Vec3 from, Vec3 danger, double r) {
      Vec3 d = from.subtract(danger).multiply(1.0, 0.0, 1.0);
      if (d.lengthSqr() < 1.0E-4) {
         d = new Vec3(1.0, 0.0, 0.0);
      }

      d = d.normalize();

      Vec3 t;
      for (t = from.add(d.scale(r)); r > 4.0 && !l.hasChunkAt(BlockPos.containing(t)); t = from.add(d.scale(r))) {
         r *= 0.65;
      }

      if (!l.hasChunkAt(BlockPos.containing(t))) {
         return from;
      } else {
         BlockPos g = ground(l, t.x, t.z);
         return Vec3.atBottomCenterOf(g);
      }
   }

   public static double angleTo(Vec3 a, Vec3 b) {
      return Mth.atan2(b.z - a.z, b.x - a.x);
   }
}
