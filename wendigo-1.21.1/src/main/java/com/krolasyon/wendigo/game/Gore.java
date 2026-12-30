package com.krolasyon.wendigo.game;

import com.krolasyon.wendigo.registry.ModBlocks;
import com.krolasyon.wendigo.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import org.joml.Vector3f;

public final class Gore {
   private static final List<Entity> GONE = new ArrayList<>();

   private Gore() {
   }

   public static void removeLater(Entity e) {
      GONE.add(e);
   }

   public static void tick() {
      if (!GONE.isEmpty()) {
         for (Entity e : GONE) {
            if (!e.isRemoved()) {
               e.discard();
            }
         }

         GONE.clear();
      }
   }

   public static void burst(ServerLevel l, LivingEntity target, Entity attacker, boolean heavy) {
      Vec3 at = target.position().add(0.0, (double)target.getBbHeight() * 0.63, 0.0);
      Vec3 away = target.position().subtract(attacker.position()).normalize();
      BlockParticleOption chips = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState());
      DustParticleOptions mist = new DustParticleOptions(new Vector3f(0.53F, 0.006F, 0.018F), 1.12F);

      for (int i = 0; i < (heavy ? 4 : 2); i++) {
         Vec3 p = at.add(away.scale((double)i * 0.24)).add(0.0, 0.12 * (double)i - 0.05 * (double)i * (double)i, 0.0);
         l.sendParticles(chips, p.x, p.y, p.z, 6, 0.16, 0.13, 0.16, 0.085);
         l.sendParticles(mist, p.x, p.y, p.z, 4, 0.14, 0.12, 0.14, 0.018);
      }

      if (heavy) {
         l.playSound(null, at.x, at.y, at.z, ModSounds.get("tear"), SoundSource.HOSTILE, 1.13F, 0.93F);
      }

      if (ForgeEventFactory.getMobGriefingEvent(l, attacker)) {
         splatter(l, target.position(), heavy ? 3 : 1, 0.85);
      }
   }

   public static void splatter(ServerLevel l, Vec3 at, int n, double r) {
      RandomSource rnd = l.random;
      stain(l, at.x, at.y, at.z);

      for (int i = 0; i < n; i++) {
         stain(l, at.x + rnd.nextGaussian() * r, at.y, at.z + rnd.nextGaussian() * r);
      }
   }

   public static void trail(ServerLevel l, Vec3 a, Vec3 b) {
      double d = a.distanceTo(b);
      RandomSource rnd = l.random;

      for (double s = 0.0; s < d; s += 1.1 + rnd.nextDouble() * 0.8) {
         Vec3 p = a.lerp(b, s / d);
         stain(l, p.x + rnd.nextGaussian() * 0.3, p.y, p.z + rnd.nextGaussian() * 0.3);
      }
   }

   public static boolean stain(ServerLevel l, double x, double y, double z) {
      if (!l.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
         return false;
      } else {
         BlockPos p = BlockPos.containing(x, y + 1.5, z);
         if (l.hasChunkAt(p) && l.getWorldBorder().isWithinBounds(p)) {
            for (int i = 0; i < 5; p = p.below()) {
               BlockState s = l.getBlockState(p);
               BlockState below = l.getBlockState(p.below());
               if (s.is((Block)ModBlocks.BLOOD.get()) || s.is((Block)ModBlocks.BLOODY_SNOW.get())) {
                  return false;
               }

               if (s.is(Blocks.SNOW) && (Integer)s.getValue(SnowLayerBlock.LAYERS) <= 3) {
                  l.setBlock(p, ((Block)ModBlocks.BLOODY_SNOW.get()).defaultBlockState(), 2);
                  return true;
               }

               boolean open = s.isAir();
               if (open && !below.isAir() && below.isFaceSturdy(l, p.below(), Direction.UP)) {
                  l.setBlock(
                     p,
                     ((Block)(!below.is(Blocks.SNOW_BLOCK) && !below.is(Blocks.POWDER_SNOW) ? ModBlocks.BLOOD : ModBlocks.BLOODY_SNOW).get())
                        .defaultBlockState(),
                     2
                  );
                  return true;
               }

               i++;
            }

            return false;
         } else {
            return false;
         }
      }
   }
}
