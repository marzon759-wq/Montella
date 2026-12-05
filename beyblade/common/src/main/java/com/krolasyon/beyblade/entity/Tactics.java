package com.krolasyon.beyblade.entity;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Stadium strategy: what the blader's orders and the changed floor do in a battle.
 *
 * Circle the Arena  running the rim builds up momentum (up to 1 in about 4 seconds). The next clash hits up to 70%
 *                   harder and knocks a centre-holder out of its spot. The rim run drags beys near it along in its
 *                   wind and wears their spin, but it costs spin, and an attacker that catches it knocks it off
 *                   balance (momentum lost, thrown further).
 * Hold the Center   settled in the middle the bey loses up to 40% less spin and takes up to 50% less knock back;
 *                   its spin pushes nearby beys out onto the slope. It hits 15% softer. A momentum hit breaks it.
 *
 * Floor zones (made by special moves, see {@link ArenaZones}); the bey that made a zone is not hurt by it:
 * sand      slows beys down and drains spin faster (Libra's own sand is its home ground)
 * burn      molten floor burns spin
 * crater    pulls beys into its dip, where they lose spin
 * cracks    beys running over broken floor jolt and wobble
 */
public final class Tactics {
   private Tactics() {
   }

   /** Every tick, both sides (the client only works out the build-up for the effects drawn). */
   public static void tick(BeybladeEntity e) {
      if (e.tacticSpent) {
         e.tacticSpent = false;
         e.momentum = 0.0F;
      }
      if (e.tacticStadium == null || e.tickCount % 20 == 0) {
         e.tacticStadium = StadiumEntity.near(e);
      }
      StadiumEntity st = e.tacticStadium;
      e.zoneDecay = 1.0F;
      e.zoneSlow = 1.0F;
      if (st == null || e.getState() != 0) {
         e.momentum = Math.max(0.0F, e.momentum - 0.05F);
         e.centerHold = Math.max(0.0F, e.centerHold - 0.05F);
         return;
      }
      double rx = e.getX() - st.getX();
      double rz = e.getZ() - st.getZ();
      double r = Math.sqrt(rx * rx + rz * rz);
      if (r > 11.0) {
         e.momentum = Math.max(0.0F, e.momentum - 0.05F);
         e.centerHold = Math.max(0.0F, e.centerHold - 0.05F);
         return;
      }
      Vec3 v = e.getDeltaMovement();
      double sp = Math.sqrt(v.x * v.x + v.z * v.z);
      int order = e.getOrder();
      if (order == 3 && r > 6.0 && sp > 0.16) {
         e.momentum = Math.min(1.0F, e.momentum + 0.012F);
      } else {
         e.momentum = Math.max(0.0F, e.momentum - (order == 3 ? 0.006F : 0.03F));
      }
      if (order == 4 && r < 1.9) {
         e.centerHold = Math.min(1.0F, e.centerHold + 0.015F);
      } else {
         e.centerHold = Math.max(0.0F, e.centerHold - 0.04F);
      }
      if (!(e.level() instanceof ServerLevel l)) {
         return;
      }
      long now = l.getGameTime();
      // the rim run's wind drags the beys it passes along and wears their spin
      if (e.momentum > 0.25F && sp > 0.05) {
         Vec3 dir = new Vec3(v.x / sp, 0.0, v.z / sp);
         for (BeybladeEntity o : l.getEntitiesOfClass(BeybladeEntity.class, e.getBoundingBox().inflate(2.6, 1.0, 2.6), b -> b != e && b.getState() == 0)) {
            if (!e.isEnemy(o)) {
               continue;
            }
            o.setDeltaMovement(o.getDeltaMovement().add(dir.scale(0.035 * e.momentum)));
            o.tacticDrain(0.18F * e.momentum);
         }
         if (e.tickCount % 3 == 0) {
            Px.send(l, ParticleTypes.CLOUD, e.getX() - dir.x * 0.6, e.getY() + 0.2, e.getZ() - dir.z * 0.6, 2, 0.15, 0.05, 0.15, 0.01);
         }
      }
      // the held centre: the bey's spin pushes the others out onto the slope
      if (e.centerHold > 0.3F) {
         for (BeybladeEntity o : l.getEntitiesOfClass(BeybladeEntity.class, e.getBoundingBox().inflate(4.0, 1.0, 4.0), b -> b != e && b.getState() == 0)) {
            if (!e.isEnemy(o)) {
               continue;
            }
            Vec3 out = new Vec3(o.getX() - e.getX(), 0.0, o.getZ() - e.getZ());
            double d = out.length();
            if (d > 0.01) {
               o.setDeltaMovement(o.getDeltaMovement().add(out.scale(0.014 * e.centerHold * (1.0 - d / 4.5) / d)));
            }
         }
         if (e.tickCount % 8 == 0) {
            for (int i = 0; i < 8; i++) {
               double a = i * Math.PI / 4.0 + e.tickCount * 0.1;
               Px.send(l, ParticleTypes.END_ROD, e.getX() + Math.cos(a) * 1.6, e.getY() + 0.1, e.getZ() + Math.sin(a) * 1.6, 1, 0.0, 0.0, 0.0, 0.0);
            }
         }
      }
      // the changed floor
      ArenaZones z = st.zones;
      ArenaZones.Zone sand = z.at(rx, rz, ArenaZones.SAND, now, e);
      if (sand != null) {
         float s = sand.strength(now);
         // Libra's sand: the rival runs at half speed, its spin wears a little faster and Libra grinds it down
         e.zoneSlow = 1.0F - 0.5F * s;
         e.zoneDecay *= 1.0F + 0.4F * s;
         e.tacticDrain(0.2F * s);
         if (sp > 0.1 && e.tickCount % 2 == 0) {
            Px.send(l, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), e.getX(), e.getY() + 0.1, e.getZ(), 3, 0.2, 0.05, 0.2, 0.1);
         }
      }
      ArenaZones.Zone burn = z.at(rx, rz, ArenaZones.BURN, now, e);
      if (burn != null) {
         float s = burn.strength(now);
         e.tacticDrain(0.35F * s);
         if (e.tickCount % 4 == 0) {
            Px.send(l, ParticleTypes.FLAME, e.getX(), e.getY() + 0.15, e.getZ(), 2, 0.2, 0.05, 0.2, 0.01);
         }
      }
      ArenaZones.Zone crater = z.at(rx, rz, ArenaZones.CRATER, now, e);
      if (crater != null) {
         float s = crater.strength(now);
         double d = crater.dist(rx, rz);
         Vec3 in = new Vec3(crater.x - rx, 0.0, crater.z - rz);
         double len = in.length();
         if (len > 0.05) {
            e.setDeltaMovement(e.getDeltaMovement().add(in.scale(0.03 * s * (1.0 - d) / len)));
         }
         e.zoneDecay *= 1.0F + 0.35F * s;
      }
      ArenaZones.Zone cr = z.at(rx, rz, ArenaZones.CRACKS, now, e);
      if (cr != null) {
         float s = cr.strength(now);
         e.zoneDecay *= 1.0F + 0.2F * s;
         if (sp > 0.12 && e.onGround() && e.level().getRandom().nextFloat() < 0.1F * s) {
            double a = e.level().getRandom().nextDouble() * Math.PI * 2.0;
            e.setDeltaMovement(e.getDeltaMovement().add(Math.cos(a) * 0.14, 0.12, Math.sin(a) * 0.14));
            Px.send(l, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRAY_CONCRETE.defaultBlockState()), e.getX(), e.getY() + 0.1, e.getZ(), 6, 0.2, 0.05, 0.2, 0.15);
         }
      }
   }

   /** Spin loss per tick. */
   public static float decayMul(BeybladeEntity e) {
      float m = (1.0F - 0.4F * e.centerHold) * e.zoneDecay;
      if (e.getOrder() == 3) {
         m *= 1.0F + 0.25F * e.momentum;
      }
      return m;
   }

   /** Damage dealt. */
   public static float powerMul(BeybladeEntity e) {
      return (1.0F + 0.7F * e.momentum) * (1.0F - 0.15F * e.centerHold);
   }

   /** Knock back taken. */
   public static double knockMul(BeybladeEntity e) {
      double m = 1.0 - 0.5 * e.centerHold;
      if (e.getOrder() == 3 && e.momentum > 0.2F) {
         m *= 1.2;
      }
      return m;
   }

   /** A clash between two enemies (server): momentum is spent, a held centre can be broken. */
   public static void clash(BeybladeEntity a, BeybladeEntity b, double nx, double nz) {
      hit(a, b, nx, nz);
      hit(b, a, -nx, -nz);
   }

   private static void hit(BeybladeEntity a, BeybladeEntity b, double nx, double nz) {
      if (a.momentum > 0.4F) {
         double k = 0.35 * a.momentum;
         if (b.centerHold > 0.0F) {
            // the momentum hit breaks the hold
            b.centerHold = 0.0F;
            k *= 1.6;
         }
         b.setDeltaMovement(b.getDeltaMovement().add(nx * k, 0.08, nz * k));
         if (a.level() instanceof ServerLevel l) {
            Px.send(l, ParticleTypes.SWEEP_ATTACK, (a.getX() + b.getX()) * 0.5, a.getY() + 0.3, (a.getZ() + b.getZ()) * 0.5, 1, 0.0, 0.0, 0.0, 0.0);
            Px.send(l, ParticleTypes.CRIT, (a.getX() + b.getX()) * 0.5, a.getY() + 0.3, (a.getZ() + b.getZ()) * 0.5, 12, 0.3, 0.2, 0.3, 0.4);
         }
         a.tacticSpent = true;
      }
      // an attacker catching a rim runner knocks it off balance
      int ao = a.getOrder();
      if (b.getOrder() == 3 && b.momentum > 0.2F && (ao == 1 || ao == 7 || ao == 10 || ao == 12)) {
         b.tacticSpent = true;
      }
   }

   /** 0..1, for the effects drawn. */
   public static float circleGlow(BeybladeEntity e) {
      return Mth.clamp((e.momentum - 0.15F) / 0.85F, 0.0F, 1.0F);
   }

   public static float centerGlow(BeybladeEntity e) {
      return Mth.clamp((e.centerHold - 0.2F) / 0.8F, 0.0F, 1.0F);
   }
}
