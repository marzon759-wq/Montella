package com.krolasyon.beyblade.entity;

import com.krolasyon.beyblade.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The kinds of clash seen in the anime's battles, on top of the plain hit, the grind lock and the special clash:
 * <ul>
 * <li>Aerial smash: a bey coming down onto its rival from above (Earth Eagle dropping on L-Drago) crushes it into
 * the floor.</li>
 * <li>Combo rush: hit after hit on the same rival in quick succession, each blow harder than the last.</li>
 * <li>Equal-power burst: a head-on hit between two beys of the same strength explodes between them and throws both
 * back.</li>
 * </ul>
 */
public final class ClashKinds {
   public static final byte EV_AERIAL = 118;
   public static final byte EV_COMBO = 119;
   public static final byte EV_EQUAL = 122;
   /** Ticks between two hits that still count as one combo. */
   public static final int COMBO_GAP = 30;

   private ClashKinds() {
   }

   /** Called from a fresh clash of a and b (b on the +normal side). Returns {damage to b, damage to a}. */
   static float[] onClash(BeybladeEntity a, BeybladeEntity b, double nx, double nz, double impact, float toB, float toA) {
      ServerLevel sl = (ServerLevel)a.level();
      if (System.getProperty("libra.autotest") != null) {
         com.mojang.logging.LogUtils.getLogger().info("[AUTOTEST] clash impact={} combo={} up={}", impact, a.comboCount, a.getY() - b.getY());
      }
      if (falling(a, b)) {
         toB *= 1.8F;
         smash(sl, a, b);
      } else if (falling(b, a)) {
         toA *= 1.8F;
         smash(sl, b, a);
      }
      int combo = combo(a, b);
      if (combo >= 2) {
         float k = 1.0F + 0.12F * (Math.min(combo, 6) - 1);
         toB *= k;
         toA *= k;
         sl.broadcastEntityEvent(a, EV_COMBO);
         sl.broadcastEntityEvent(b, EV_COMBO);
         if (combo >= 3) {
            sl.playSound(null, a.getX(), a.getY() + 0.4, a.getZ(), (SoundEvent)ModSounds.RICOCHET.get(), SoundSource.NEUTRAL, 1.2F, 0.8F + 0.1F * Math.min(combo, 6));
         }
      }
      float hi = Math.max(toA, toB);
      float lo = Math.min(toA, toB);
      if (impact > 0.45 && hi > 1.0F && lo / hi > 0.82F) {
         equalBurst(sl, a, b, nx, nz, impact);
         toA += 10.0F;
         toB += 10.0F;
      }
      return new float[]{toB, toA};
   }

   /** Is a coming down onto b from above? */
   private static boolean falling(BeybladeEntity a, BeybladeEntity b) {
      return a.getY() - b.getY() > 0.15 && (a.diving || a.getY() - a.yo < -0.04);
   }

   private static void smash(ServerLevel sl, BeybladeEntity top, BeybladeEntity under) {
      Vec3 v = under.getDeltaMovement();
      under.setDeltaMovement(v.x * 0.3, Math.min(v.y, -0.25), v.z * 0.3);
      under.hurtMarked = true;
      under.stun(10);
      top.setDeltaMovement(top.getDeltaMovement().multiply(0.6, 0.0, 0.6).add(0.0, 0.28, 0.0));
      double x = under.getX();
      double y = under.getY();
      double z = under.getZ();
      for (int i = 0; i < 24; i++) {
         double ang = i / 24.0 * Math.PI * 2.0;
         Px.send(sl, ParticleTypes.CLOUD, x + Math.cos(ang) * 0.5, y + 0.1, z + Math.sin(ang) * 0.5, 1, 0.0, 0.0, 0.0, 0.0);
      }
      Px.send(sl, ParticleTypes.ELECTRIC_SPARK, x, y + 0.5, z, 30, 0.2, 0.2, 0.2, 0.7);
      sl.playSound(null, x, y, z, (SoundEvent)ModSounds.METEOR_IMPACT.get(), SoundSource.NEUTRAL, 1.4F, 1.35F);
      sl.playSound(null, x, y, z, (SoundEvent)ModSounds.CLASH_HEAVY.get(), SoundSource.NEUTRAL, 1.8F, 0.7F);
      AnimeMoves.zone(top, under.position(), ArenaZones.CRATER, 1.3, 700);
      sl.broadcastEntityEvent(under, EV_AERIAL);
   }

   /** Counts the hits of a and b on each other in quick succession. */
   private static int combo(BeybladeEntity a, BeybladeEntity b) {
      int now = a.tickCount;
      if (a.comboPartner == b && now - a.comboTick <= COMBO_GAP) {
         a.comboCount++;
      } else {
         a.comboCount = 1;
      }
      a.comboPartner = b;
      a.comboTick = now;
      b.comboPartner = a;
      b.comboTick = b.tickCount;
      b.comboCount = a.comboCount;
      return a.comboCount;
   }

   private static void equalBurst(ServerLevel sl, BeybladeEntity a, BeybladeEntity b, double nx, double nz, double impact) {
      double push = Mth.clamp(0.45 + impact * 0.4, 0.5, 0.9);
      a.setDeltaMovement(a.getDeltaMovement().add(-nx * push * Mth.clamp(a.knockMul(), 0.6, 1.3), 0.14, -nz * push * Mth.clamp(a.knockMul(), 0.6, 1.3)));
      b.setDeltaMovement(b.getDeltaMovement().add(nx * push * Mth.clamp(b.knockMul(), 0.6, 1.3), 0.14, nz * push * Mth.clamp(b.knockMul(), 0.6, 1.3)));
      a.hurtMarked = true;
      b.hurtMarked = true;
      double cx = (a.getX() + b.getX()) * 0.5;
      double cy = a.getY() + 0.4;
      double cz = (a.getZ() + b.getZ()) * 0.5;
      Px.send(sl, ParticleTypes.END_ROD, cx, cy, cz, 30, 0.1, 0.1, 0.1, 0.4);
      Px.send(sl, ParticleTypes.FLASH, cx, cy, cz, 1, 0.0, 0.0, 0.0, 0.0);
      Px.send(sl, ParticleTypes.EXPLOSION, cx, cy, cz, 2, 0.3, 0.1, 0.3, 0.0);
      sl.playSound(null, cx, cy, cz, (SoundEvent)ModSounds.SHOCKWAVE.get(), SoundSource.NEUTRAL, 2.0F, 1.1F);
      sl.playSound(null, cx, cy, cz, (SoundEvent)ModSounds.CLASH_HEAVY.get(), SoundSource.NEUTRAL, 2.4F, 0.6F);
      AnimeMoves.zone(a, new Vec3(cx, a.getY(), cz), ArenaZones.CRACKS, 2.2, 800);
      sl.broadcastEntityEvent(a, EV_EQUAL);
   }
}
