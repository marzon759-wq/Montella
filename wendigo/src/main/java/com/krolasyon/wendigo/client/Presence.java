package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.entity.WendigoEntity;
import com.krolasyon.wendigo.game.Senses;
import com.krolasyon.wendigo.game.Settings;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What a body that size does to the world around it, on this client: prints, breath, branches, the ground under a fall. */
final class Presence {
   private static final Map<WendigoEntity, Trail> TRAILS = new WeakHashMap<>();

   private Presence() {
   }

   private static final class Trail {
      Vec3 last;
      double way;
      int side;
      int cues = -1;
      int breath;
      int bloody;
      boolean loud;
      final int[] seen = new int[2];
   }

   static void tick(WendigoEntity w, ClientLevel l, LocalPlayer p) {
      double d = w.distanceTo(p);
      if (d > 48.0) {
         return;
      }

      Trail t = TRAILS.computeIfAbsent(w, k -> new Trail());
      RandomSource r = l.random;
      Rig.State s = Rig.of(w);
      Vec3 now = w.position();
      Vec3 v = t.last == null ? Vec3.ZERO : now.subtract(t.last).multiply(1.0, 0.0, 1.0);
      if (v.lengthSqr() > 9.0) {
         v = Vec3.ZERO;
      }

      t.last = now;
      if (w.state() == 9 || w.state() == 14) {
         t.bloody = 16;
      }

      boolean seen = System.nanoTime() - s.seen < 200_000_000L;
      boolean low = w.low();
      float yaw = w.yBodyRot;
      if (seen) {
         for (int i = 0; i < 2; i++) {
            if (s.stepped[i] != null) {
               step(t, w, l, p, s.stepped[i], yaw, false, d);
               s.stepped[i] = null;
            }
         }
      } else if (w.onGround()) {
         // behind the player's back it still leaves a trail
         t.way += v.length();
         if (t.way > 1.25) {
            t.way = 0.0;
            t.side ^= 1;
            Vec3 across = Vec3.directionFromRotation(0.0F, yaw + 90.0F).scale(t.side == 0 ? 0.2 : -0.2);
            step(t, w, l, p, now.add(across), yaw, false, d);
         }
      }

      if (low && v.length() > 0.03 && w.onGround() && w.tickCount % 11 == 0 && Settings.footprints) {
         Vec3 at = now.add(Vec3.directionFromRotation(0.0F, yaw).scale(1.0)).add(Vec3.directionFromRotation(0.0F, yaw + 90.0F).scale(w.tickCount % 22 == 0 ? 0.4 : -0.4));
         Print.leave(l, at, yaw, true, t.bloody / 16.0F);
      }

      // a blow, a landing, a wall: the ground says so
      if (t.cues >= 0 && w.cues != t.cues) {
         Dread.jolt((float)(w.lastCue == 3 || w.lastCue == 1 ? 0.55 : 0.4) * (float)Math.max(0.0, 1.0 - d / 12.0));
         if (w.lastCue == 2) {
            dust(l, now, r);
         }
      }

      t.cues = w.cues;
      ParticleStatus detail = Minecraft.getInstance().options.particles().get();
      if (detail == ParticleStatus.MINIMAL) {
         return;
      }

      boolean loud = w.screaming();
      Vec3 mouth = seen && s.mouth != null ? s.mouth : now.add(Vec3.directionFromRotation(0.0F, w.yHeadRot).scale(0.6)).add(0.0, w.getEyeHeight() - 0.2, 0.0);
      Vec3 ahead = Vec3.directionFromRotation(w.getXRot() * 0.5F, w.yHeadRot);
      if (Settings.coldBreath && d < 32.0) {
         boolean cold = w.tickCount % 40 == 0 ? (t.breath = Senses.cold(l, w.blockPosition()) || Senses.night(l) ? 1 : 0) > 0 : t.breath > 0;
         int beat = v.length() > 0.14 ? 18 : 46;
         if (cold && w.isAlive() && w.tickCount % beat < 5 && !loud) {
            puff(mouth, ahead.scale(0.035), 0.55F, 20, 0.34F, r);
         }

         if (loud) {
            for (int i = 0; i < (detail == ParticleStatus.ALL ? 3 : 1); i++) {
               puff(mouth, ahead.scale(0.2 + r.nextDouble() * 0.16), 0.9F, 16 + r.nextInt(12), 0.3F, r);
            }
         }
      }

      if (loud && !t.loud) {
         Dread.jolt((float)Math.max(0.0, 0.8 - d / 34.0));
      }

      t.loud = loud;
      if (loud && w.tickCount % 2 == 0) {
         leaves(l, now.add(ahead.scale(2.0 + r.nextDouble() * 4.0)).add(0.0, 2.0, 0.0), 4, r, 3, false);
      } else if (v.length() > 0.045 && d < 32.0) {
         leaves(l, now.add(0.0, 2.6, 0.0), 1, r, v.length() > 0.2 ? 4 : 2, true);
      }
   }

   private static void step(Trail t, WendigoEntity w, ClientLevel l, LocalPlayer p, Vec3 at, float yaw, boolean hand, double d) {
      if (Settings.footprints && !w.isInWater()) {
         Print.leave(l, at, yaw, hand, t.bloody / 16.0F);
      }

      if (t.bloody > 0) {
         t.bloody--;
      }

      // close by, a hoof of that weight can be felt through the ground
      if (d < 7.0 && !w.low()) {
         Dread.jolt((float)(0.07 * (1.0 - d / 7.0)));
      }
   }

   /** a cloud of breath: the ordinary cloud, small, pale and short-lived */
   static void puff(Vec3 at, Vec3 v, float size, int life, float grey, RandomSource r) {
      Particle c = Minecraft.getInstance().particleEngine.createParticle(ParticleTypes.POOF, at.x, at.y, at.z, v.x + r.nextGaussian() * 0.004, v.y + 0.006, v.z + r.nextGaussian() * 0.004);
      if (c != null) {
         c.scale(size);
         c.setLifetime(life);
         float g = 0.6F + grey;
         c.setColor(g, g, Math.min(1.0F, g + 0.03F));
      }
   }

   private static void dust(ClientLevel l, Vec3 at, RandomSource r) {
      BlockPos under = BlockPos.containing(at.x, at.y - 0.2, at.z);
      BlockState s = l.getBlockState(under);
      if (!s.isAir()) {
         for (int i = 0; i < 14; i++) {
            double a = r.nextDouble() * Math.PI * 2.0;
            l.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, s), at.x + Math.cos(a) * 0.6, at.y + 0.08, at.z + Math.sin(a) * 0.6, Math.cos(a) * 0.16, 0.12, Math.sin(a) * 0.16);
         }
      }
   }

   /** branches it brushes against, or that its voice reaches, let go of leaves */
   private static void leaves(ClientLevel l, Vec3 at, int tries, RandomSource r, int most, boolean rustle) {
      for (int i = 0; i < tries; i++) {
         BlockPos q = BlockPos.containing(at.x + r.nextGaussian() * 1.3, at.y + r.nextDouble() * 2.6 - 0.6, at.z + r.nextGaussian() * 1.3);
         BlockState s = l.getBlockState(q);
         if (s.getBlock() instanceof LeavesBlock) {
            for (int k = 0; k < most; k++) {
               l.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, s), q.getX() + r.nextDouble(), q.getY() - 0.05, q.getZ() + r.nextDouble(), 0.0, 0.0, 0.0);
            }

            if (rustle && r.nextInt(5) == 0) {
               l.playLocalSound(q, SoundEvents.AZALEA_LEAVES_STEP, SoundSource.HOSTILE, 0.4F, 0.6F + r.nextFloat() * 0.2F, false);
            }
         }
      }
   }

   static void forget() {
      TRAILS.clear();
      Print.forget();
   }
}
