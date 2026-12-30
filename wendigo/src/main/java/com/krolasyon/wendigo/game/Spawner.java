package com.krolasyon.wendigo.game;

import com.krolasyon.wendigo.entity.CorpseEntity;
import com.krolasyon.wendigo.entity.WendigoEntity;
import com.krolasyon.wendigo.registry.ModEntities;
import com.krolasyon.wendigo.registry.ModSounds;
import com.krolasyon.wendigo.mind.Traces;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Spawner {
   private static final Map<UUID, Long> QUIET = new HashMap<>();
   private static final Map<UUID, Integer> EXPOSED = new HashMap<>();
   private static final Map<UUID, Long> OMEN = new HashMap<>();
   private static final String[] CARCASS = new String[]{
      "minecraft:cow",
      "minecraft:sheep",
      "minecraft:pig",
      "minecraft:fox",
      "minecraft:rabbit",
      "minecraft:wolf",
      "minecraft:goat",
      "minecraft:cow",
      "minecraft:sheep",
      "minecraft:villager"
   };

   private Spawner() {
   }

   public static void tick(MinecraftServer server) {
      Gore.tick();
      Traces.tick(server);
      ServerLevel l = server.getLevel(Level.OVERWORLD);
      if (l != null && l.getGameTime() % 100L == 0L) {
         if (Settings.spawnRate > 0 && l.getDifficulty() != Difficulty.PEACEFUL) {
            boolean night = Senses.night(l) || Settings.daytime || l.isThundering();

            for (ServerPlayer p : l.players()) {
               if (!p.isSpectator() && !p.isCreative() && p.isAlive()) {
                  boolean home = night && atHome(l, p);
                  boolean cold = (home || Senses.cold(l, p.blockPosition())) && surfacePlayer(l, p);
                  if (night && cold) {
                     int exp = EXPOSED.merge(p.getUUID(), 100, Integer::sum);
                     if (exp > 600) {
                        omen(l, p, false);
                     }

                     if (l.getGameTime() >= QUIET.getOrDefault(p.getUUID(), 0L)
                        && l.getEntitiesOfClass(WendigoEntity.class, new AABB(p.blockPosition()).inflate(192.0)).isEmpty()
                        && exp >= 1200) {
                        float chance = (home ? 0.065F : 0.034F) * (float)Settings.spawnRate * Math.min(3.0F, (float)exp / 2100.0F);
                        if (!(l.random.nextFloat() > chance) && place(l, p, home ? 29.0 : 38.0, home ? 44.0 : 60.0, true) != null) {
                           QUIET.put(p.getUUID(), l.getGameTime() + 1200L * (long)(4 - Settings.spawnRate) * 2L);
                        }
                     }
                  } else {
                     EXPOSED.merge(p.getUUID(), -100, (a, b) -> Math.max(0, a + b));
                  }
               }
            }
         }
      }
   }

   public static WendigoEntity spawnNear(ServerLevel l, ServerPlayer p, double rMin, double rMax) {
      return place(l, p, rMin, rMax, false);
   }

   private static boolean sheltered(ServerLevel l, BlockPos foot) {
      if (Settings.houseVisits && Senses.indoors(l, foot)) {
         int covered = 0;

         for (Direction dir : Plane.HORIZONTAL) {
            BlockPos beside = foot.relative(dir);
            if (l.hasChunkAt(beside)
               && !l.canSeeSky(beside.above())
               && Senses.ground(l, (double)beside.getX(), (double)beside.getZ()).getY() > foot.getY() + 1) {
               covered++;
            }
         }

         return covered >= 2;
      } else {
         return false;
      }
   }

   static boolean atHome(ServerLevel l, ServerPlayer p) {
      return sheltered(l, p.blockPosition()) && Shelters.find(l, p.blockPosition(), p.position(), null, 18, 6, false) != null;
   }

   static boolean surfacePlayer(ServerLevel l, ServerPlayer p) {
      if (!Level.OVERWORLD.equals(l.dimension())) {
         return false;
      } else {
         BlockPos foot = p.blockPosition();
         int roof = Senses.ground(l, p.getX(), p.getZ()).getY() - foot.getY();
         if (roof >= 3) {
            if (sheltered(l, foot)) {
               BlockPos door = Shelters.find(l, foot, p.position(), null, 18, 6, false);
               if (door != null) {
                  BlockPos outside = BlockPos.containing(Vec3.atBottomCenterOf(door).add(Shelters.outside(l, door, p.position()).scale(3.0)));
                  if (l.hasChunkAt(outside)
                     && Math.abs(Senses.ground(l, (double)outside.getX(), (double)outside.getZ()).getY() - door.getY()) <= 2) {
                     return true;
                  }
               }
            }

            if (roof > 10) {
               return false;
            }
         }

         if (roof <= 1 && l.canSeeSky(foot.above())) {
            return true;
         } else {
            for (Direction dir : Plane.HORIZONTAL) {
               BlockPos near = foot.relative(dir, 6);
               if (l.hasChunkAt(near) && Math.abs(Senses.ground(l, (double)near.getX(), (double)near.getZ()).getY() - foot.getY()) <= 2) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   static boolean surfaceSpawn(ServerLevel l, BlockPos g) {
      return surfaceSpawn(l, g, false);
   }

   static boolean surfaceSpawn(ServerLevel l, BlockPos g, boolean home) {
      return Level.OVERWORLD.equals(l.dimension())
            && (home || Senses.cold(l, g))
            && Senses.ground(l, (double)g.getX(), (double)g.getZ()).equals(g)
            && l.canSeeSky(g)
            && l.getWorldBorder().isWithinBounds(g)
            && l.getBlockState(g.below()).isFaceSturdy(l, g.below(), Direction.UP)
         ? !l.getBlockState(g.below()).is(BlockTags.LOGS) && !Senses.fireNear(l, g, 3) && !l.getBlockState(g.below()).is(BlockTags.LEAVES)
         : false;
   }

   private static WendigoEntity place(ServerLevel l, ServerPlayer p, double rMin, double rMax, boolean natural) {
      if (natural && !surfacePlayer(l, p)) {
         return null;
      } else {
         boolean home = natural && atHome(l, p);
         Vec3 look = p.getViewVector(1.0F).multiply(1.0, 0.0, 1.0).normalize();

         for (int tries = 0; tries < 24; tries++) {
            double a = Math.atan2(-look.z, -look.x) + (l.random.nextDouble() - 0.5) * (tries < 12 ? 2.2 : 6.2);
            double r = rMin + l.random.nextDouble() * (rMax - rMin);
            double x = p.getX() + Math.cos(a) * r;
            BlockPos g;
            double z;
            if (l.hasChunkAt(BlockPos.containing(x, 64.0, z = p.getZ() + Math.sin(a) * r))
               && l.getBlockState((g = Senses.ground(l, x, z)).below()).isSolid()
               && (!natural || surfaceSpawn(l, g, home))
               && l.getFluidState(g).isEmpty()
               && l.getBlockState(g).getCollisionShape(l, g).isEmpty()
               && l.getBlockState(g.above(3)).isAir()
               && !(Math.abs((double)g.getY() - p.getY()) > 20.0)
               && Senses.light(l, g) <= 7) {
               Vec3 at = Vec3.atBottomCenterOf(g);
               boolean visible = false;

               for (ServerPlayer o : l.players()) {
                  if (o.distanceToSqr(at) < 14400.0
                     && Senses.inSight(o, at.add(0.0, 2.5, 0.0))
                     && o.getViewVector(1.0F).dot(at.subtract(o.position()).normalize()) > 0.3) {
                     visible = true;
                  }
               }

               if (!visible) {
                  WendigoEntity w = (WendigoEntity)((EntityType)ModEntities.WENDIGO.get()).create(l);
                  if (w == null) {
                     return null;
                  }

                  w.moveTo(at.x, at.y, at.z, l.random.nextFloat() * 360.0F, 0.0F);
                  if (l.noCollision(w) && !l.containsAnyLiquid(w.getBoundingBox())) {
                     if (!l.addFreshEntity(w)) {
                        return null;
                     }

                     w.emerge();
                     return w;
                  }
               }
            }
         }

         return null;
      }
   }

   public static boolean omen(ServerLevel l, ServerPlayer p, boolean force) {
      if (!force) {
         if (!Settings.omens || Settings.spawnRate <= 0 || !surfacePlayer(l, p)) {
            return false;
         }

         if (l.getGameTime() < OMEN.getOrDefault(p.getUUID(), 0L)) {
            return false;
         }

         if (l.random.nextFloat() > 0.012F * (float)Settings.spawnRate) {
            return false;
         }

         if (!l.getEntitiesOfClass(CorpseEntity.class, p.getBoundingBox().inflate(48.0)).isEmpty()) {
            return false;
         }
      }

      Vec3 look = p.getViewVector(1.0F).multiply(1.0, 0.0, 1.0).normalize();

      for (int tries = 0; tries < 20; tries++) {
         double a = Math.atan2(look.z, look.x) + (l.random.nextDouble() - 0.5) * (force ? 0.6 : 1.6);
         double r = force ? 7.0 + l.random.nextDouble() * 3.0 : 18.0 + l.random.nextDouble() * 14.0;
         double x = p.getX() + Math.cos(a) * r;
         BlockPos g;
         double z;
         if (l.hasChunkAt(BlockPos.containing(x, 64.0, z = p.getZ() + Math.sin(a) * r))
            && l.getBlockState((g = Senses.ground(l, x, z)).below()).isSolid()
            && !(Math.abs((double)g.getY() - p.getY()) > 8.0)
            && Senses.light(l, g) <= 7) {
            Vec3 at = Vec3.atBottomCenterOf(g);
            if (force || surfaceSpawn(l, g) && l.getBlockState(g).getCollisionShape(l, g).isEmpty()) {
               CorpseEntity c = CorpseEntity.left(
                  l, at, CARCASS[l.random.nextInt(CARCASS.length)], 0.5F + l.random.nextFloat() * 0.45F, l.random.nextFloat() * 360.0F
               );
               if (c == null) {
                  return false;
               }

               double b = l.random.nextDouble() * Math.PI * 2.0;
               Gore.trail(l, at, at.add(Math.cos(b) * 9.0, 0.0, Math.sin(b) * 9.0));
               if (l.random.nextInt(3) == 0) {
                  l.playSound(null, at.x, at.y, at.z, ModSounds.get("tear"), SoundSource.HOSTILE, 1.2F, 0.8F);
               }

               OMEN.put(p.getUUID(), l.getGameTime() + 7200L);
               return true;
            }
         }
      }

      return false;
   }

   public static void forget() {
      QUIET.clear();
      EXPOSED.clear();
      OMEN.clear();
   }
}
