package dev.rev.denji;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** What each of them has done to the land in his own story, tied to the tick in which that very blow lands. */
final class Feats {
   private Feats() {}

   private static Vec3 way(Combat c, ServerPlayer p) {
      if (c.lockId >= 0 && p.serverLevel().getEntity(c.lockId) instanceof LivingEntity v && v.distanceToSqr(p) > 1) return v.position().subtract(p.position());
      return Vec3.directionFromRotation(0, p.getYRot());
   }
   /** level enough to keep a floor, unless he really looks up or down */
   private static Vec3 sight(Combat c, ServerPlayer p) {
      if (c.lockId >= 0 && p.serverLevel().getEntity(c.lockId) instanceof LivingEntity v && v.distanceToSqr(p) > 1) return v.getBoundingBox().getCenter().subtract(p.position().add(0, 1.2, 0));
      Vec3 l = p.getLookAngle();
      return Math.abs(l.y) < 0.2 ? new Vec3(l.x, 0, l.z) : l;
   }
   private static Vec3 ahead(Combat c, ServerPlayer p, double far) {
      Vec3 at = p.position().add(way(c, p).multiply(1, 0, 1).normalize().scale(far));
      return Wang.floor(p.serverLevel(), at, 5);
   }
   private static void cleave(Combat c, ServerPlayer p, double reach, double half, int tall) { Ruin.cleave(p, p.position(), way(c, p), reach, half, tall, Ichigo.color(c.form)); }
   private static void reap(Combat c, ServerPlayer p, double reach, double wide, int thick) { Ruin.reap(p, p.position(), way(c, p), reach, wide, thick, Ichigo.color(c.form)); }
   private static void bore(Combat c, ServerPlayer p, double reach, double r) { Ruin.bore(p, p.position().add(0, 1.2, 0), sight(c, p), reach, r, Ichigo.color(c.form)); }
   private static void crater(Combat c, ServerPlayer p, double far, double r) { Ruin.crater(p, ahead(c, p, far), r, Ichigo.color(c.form)); }

   private static boolean at(Combat c, int t, Denji.Move m, int when) { return c.move == m && t == when; }

   static void step(Combat c, ServerPlayer p, int t) {
      if (c.bound == 0 || Garou.simulated(c)) return;
      int f = c.form;
      Rubber.step(c, p, t);
      if (c.move == Denji.Move.EXECUTION) {
         if (!Saga.busy(p) && t == Toll.last(c)) {
            LivingEntity v = p.serverLevel().getEntity(c.target) instanceof LivingEntity x && (x.getId() == c.target || x.getUUID().equals(c.finishId)) ? x : null;
            // a finisher that never reached him breaks nothing
            if (v != null && v.distanceToSqr(p) < 1600) finish(c, p, v);
         }
         return;
      }
      int beat = Garou.is(f) && (c.move == Denji.Move.ULTIMATE || c.move == Denji.Move.SMASH) ? GarouArt.beats(f, c.move)[GarouArt.beats(f, c.move).length - 1] : -1;
      switch (f) {
         // a chainsaw knows what trees are for
         case 1 -> { if (at(c, t, Denji.Move.PLUNGE, 13)) reap(c, p, 6, 3, 0); }
         case 2 -> { if (at(c, t, Denji.Move.CYCLONE, 12)) reap(c, p, 9, 7, 0); if (at(c, t, Denji.Move.OVERDRIVE, 20)) cleave(c, p, 16, 0.8, 9); }
         case 3 -> { if (at(c, t, Denji.Move.CYCLONE, 12)) reap(c, p, 15, 11, 1); if (at(c, t, Denji.Move.OVERDRIVE, 20)) cleave(c, p, 34, 1.6, 22); if (at(c, t, Denji.Move.DIVE, 14)) crater(c, p, 2, 5); }
         case 12 -> { if (at(c, t, Denji.Move.WAVE, 10)) cleave(c, p, 16, 0.7, 9); if (at(c, t, Denji.Move.SIGNATURE, 13)) cleave(c, p, 26, 1.1, 14); if (at(c, t, Denji.Move.BURST, 12)) crater(c, p, 0, 4); }
         case 13, 14, 15 -> { if (at(c, t, Denji.Move.WAVE, 10)) cleave(c, p, 22, 0.8, 13); if (at(c, t, Denji.Move.CERO, 14)) bore(c, p, 24, 1.6); if (at(c, t, Denji.Move.CROSS, 13)) cleave(c, p, 20, 1.3, 12); }
         case 16 -> { if (at(c, t, Denji.Move.CERO, 14)) bore(c, p, 48, 3.2); if (at(c, t, Denji.Move.WAVE, 10)) cleave(c, p, 24, 1, 16); if (at(c, t, Denji.Move.SMASH, 13)) crater(c, p, 3, 6); }
         // one swing without a technique, and the mountain behind Aizen is gone
         case 17 -> { if (at(c, t, Denji.Move.SMASH, 13)) cleave(c, p, 50, 2.4, 40); if (at(c, t, Denji.Move.SIGNATURE, 13)) reap(c, p, 48, 20, 2); if (at(c, t, Denji.Move.WAVE, 10)) cleave(c, p, 34, 1.4, 24); }
         case 18 -> { if (at(c, t, Denji.Move.ULTIMATE, 24)) { cleave(c, p, 64, 3.4, 48); } if (at(c, t, Denji.Move.WAVE, 10)) cleave(c, p, 34, 1.4, 26); }
         case 19, 20 -> { if (at(c, t, Denji.Move.WAVE, 10)) cleave(c, p, 24, 1, 15); if (at(c, t, Denji.Move.SMASH, 13)) crater(c, p, 3, 4.5); }
         case 21, 22 -> { if (at(c, t, Denji.Move.CROSS, 13)) { cleave(c, p, 36, 1.4, 24); reap(c, p, 32, 10, 1); } if (at(c, t, Denji.Move.CERO, 14)) bore(c, p, 46, 3); if (at(c, t, Denji.Move.WAVE, 10)) cleave(c, p, 26, 1, 17); }
         case 23, 24 -> { if (at(c, t, Denji.Move.ULTIMATE, 24)) cleave(c, p, 56, 2.6, 42); if (at(c, t, Denji.Move.WAVE, 10)) cleave(c, p, 32, 1.3, 22); if (at(c, t, Denji.Move.CERO, 14)) bore(c, p, 50, 3.2); }
         case 43 -> { if (at(c, t, Denji.Move.BURST, 12)) crater(c, p, 0, 5); }
         case 46 -> { if (at(c, t, Denji.Move.WAVE, 9)) cleave(c, p, 26, 1.2, 18); if (at(c, t, Denji.Move.ULTIMATE, 26)) crater(c, p, 8, 9); }
         case 47 -> { if (at(c, t, Denji.Move.WAVE, 9)) cleave(c, p, 46, 2.2, 36); if (at(c, t, Denji.Move.BURST, 12)) crater(c, p, 7, 7); }
         case 48 -> { if (at(c, t, Denji.Move.WAVE, 9)) crater(c, p, 14, 7); if (at(c, t, Denji.Move.ULTIMATE, 26)) crater(c, p, 20, 15); }
         case 49 -> { if (at(c, t, Denji.Move.WAVE, 9)) bore(c, p, 44, 2.6); if (at(c, t, Denji.Move.ULTIMATE, 26)) crater(c, p, 14, 11); }
         case 53 -> { if (at(c, t, Denji.Move.WAVE, 10) || at(c, t, Denji.Move.ULTIMATE, 24)) bore(c, p, c.move == Denji.Move.WAVE ? 14 : 24, 2.8); if (at(c, t, Denji.Move.SMASH, 13)) crater(c, p, 4, 6); }
         case 55 -> { if (at(c, t, Denji.Move.ULTIMATE, 24)) bore(c, p, 30, 3); if (at(c, t, Denji.Move.SMASH, 13)) crater(c, p, 4, 5.5); if (at(c, t, Denji.Move.CROSS, 12)) bore(c, p, 14, 2); }
         case 56 -> { if (at(c, t, Denji.Move.ULTIMATE, 24)) crater(c, p, 5, 8); }
         case 57 -> { if (at(c, t, Denji.Move.ULTIMATE, 24)) bore(c, p, 40, 1.7); if (at(c, t, Denji.Move.WAVE, 10)) bore(c, p, 20, 1.2); }
         case 58 -> { if (at(c, t, Denji.Move.CROSS, 12)) bore(c, p, 24, 2.4); }
         case 59 -> { if (at(c, t, Denji.Move.ULTIMATE, 24)) { bore(c, p, 34, 5); crater(c, p, 15, 15); } if (at(c, t, Denji.Move.SMASH, 13)) crater(c, p, 5, 8); if (at(c, t, Denji.Move.WAVE, 10)) bore(c, p, 24, 3.4); if (at(c, t, Denji.Move.CROSS, 12)) crater(c, p, 8, 7); }
         // the horizon itself is where Snow Flower stops
         case 60 -> { if (at(c, t, Denji.Move.WAVE, 9)) reap(c, p, 26, 9, 0); if (at(c, t, Denji.Move.ULTIMATE, 28)) { reap(c, p, 46, 18, 1); } if (at(c, t, Denji.Move.SMASH, 13)) cleave(c, p, 14, 0.7, 8); }
         case 61 -> { if (at(c, t, Denji.Move.WAVE, 9)) cleave(c, p, 24, 1.2, 18); if (at(c, t, Denji.Move.SMASH, 13)) cleave(c, p, 34, 1.8, 28); if (at(c, t, Denji.Move.ULTIMATE, 28)) cleave(c, p, 62, 3, 46); }
         case 62 -> { if (at(c, t, Denji.Move.WAVE, 9)) reap(c, p, 32, 12, 1); if (at(c, t, Denji.Move.SMASH, 13)) cleave(c, p, 32, 1.6, 26); if (at(c, t, Denji.Move.ULTIMATE, 28)) { reap(c, p, 64, 30, 2); cleave(c, p, 64, 2, 46); } }
         case 77, 78 -> { if (at(c, t, Denji.Move.SMASH, 13)) crater(c, p, 3, 5); }
         case 79 -> { if (at(c, t, Denji.Move.CROSS, 13)) cleave(c, p, 26, 1.1, 18); if (at(c, t, Denji.Move.ULTIMATE, 28)) crater(c, p, 0, 11); }
         case 81 -> { if (at(c, t, Denji.Move.ULTIMATE, 28)) crater(c, p, 10, 12); if (at(c, t, Denji.Move.WAVE, 9)) cleave(c, p, 24, 1, 16); }
         // the dragon's own daggers
         case 82 -> { if (at(c, t, Denji.Move.CROSS, 13)) cleave(c, p, 40, 1.8, 30); if (at(c, t, Denji.Move.ULTIMATE, 28)) { cleave(c, p, 60, 2.8, 44); } }
         case 63 -> { if (at(c, t, Denji.Move.WAVE, 9)) bore(c, p, 20, 2.2); if (at(c, t, Denji.Move.ULTIMATE, 31)) crater(c, p, 6, 11); }
         case 65 -> { if (at(c, t, Denji.Move.WAVE, 9)) cleave(c, p, 26, 1, 18); if (at(c, t, Denji.Move.ULTIMATE, 31)) cleave(c, p, 60, 2.8, 46); }
         case 66 -> { if (at(c, t, Denji.Move.WAVE, 9)) bore(c, p, 34, 3); if (at(c, t, Denji.Move.SMASH, 16)) cleave(c, p, 44, 2.2, 32); if (at(c, t, Denji.Move.ULTIMATE, 37)) crater(c, p, 3, 14); }
         case 67 -> { if (at(c, t, Denji.Move.WAVE, 9)) cleave(c, p, 32, 1.4, 24); if (at(c, t, Denji.Move.ULTIMATE, 30)) crater(c, p, 9, 11); }
         case 68 -> { if (at(c, t, Denji.Move.SMASH, 16)) crater(c, p, 6, 12); if (at(c, t, Denji.Move.WAVE, 9)) bore(c, p, 40, 2.6); }
         case 90 -> { if (at(c, t, Denji.Move.SMASH, beat)) crater(c, p, 2.5, 3.5); }
         case 91 -> { if (at(c, t, Denji.Move.WAVE, 9)) bore(c, p, 12, 1.4); if (at(c, t, Denji.Move.SMASH, beat)) crater(c, p, 2.5, 4); }
         case 92 -> { if (at(c, t, Denji.Move.WAVE, 9)) cleave(c, p, 18, 0.9, 12); if (at(c, t, Denji.Move.ULTIMATE, beat)) reap(c, p, 16, 12, 1); }
         case 93 -> { if (at(c, t, Denji.Move.WAVE, 9)) bore(c, p, 20, 1.8); if (at(c, t, Denji.Move.SMASH, beat)) bore(c, p, 34, 2.6); }
         case 94 -> { if (at(c, t, Denji.Move.WAVE, 9)) bore(c, p, 28, 1.8); if (at(c, t, Denji.Move.SMASH, beat)) cleave(c, p, 34, 1.7, 26); if (at(c, t, Denji.Move.ULTIMATE, beat)) cleave(c, p, 46, 2.2, 34); }
         case 95 -> { if (at(c, t, Denji.Move.WAVE, 9)) cleave(c, p, 26, 1.6, 14); if (at(c, t, Denji.Move.SMASH, beat)) crater(c, p, 3, 8); if (at(c, t, Denji.Move.ULTIMATE, beat)) { crater(c, p, 5, 12); cleave(c, p, 48, 2.6, 36); } }
         case 96 -> { if (at(c, t, Denji.Move.WAVE, 9)) reap(c, p, 30, 11, 1); if (at(c, t, Denji.Move.SMASH, beat)) crater(c, p, 3, 9); if (at(c, t, Denji.Move.ULTIMATE, beat)) crater(c, p, 6, 12); }
         // one punch: the rock is two rocks
         case 97 -> {
            if (at(c, t, Denji.Move.SLASH5, 9)) cleave(c, p, 24, 1.2, 20);
            if (at(c, t, Denji.Move.SMASH, beat)) cleave(c, p, 60, 3, 48);
            if (at(c, t, Denji.Move.WAVE, 9)) crater(c, p, 12, 9);
            if (at(c, t, Denji.Move.ULTIMATE, beat)) bore(c, p, 72, 4.6);
         }
         // glass and light: he does not strike the land, he shines through it
         case 31 -> { if (at(c, t, Denji.Move.WAVE, 9)) bore(c, p, 18, 0.9); }
         case 32 -> { if (at(c, t, Denji.Move.WAVE, 9)) bore(c, p, 20, 1.2); if (at(c, t, Denji.Move.SMASH, 13)) crater(c, p, 3, 3.5); }
         case 33 -> { if (at(c, t, Denji.Move.WAVE, 9)) bore(c, p, 42, 1.9); if (at(c, t, Denji.Move.SMASH, 13)) crater(c, p, 3, 5); if (at(c, t, Denji.Move.ULTIMATE, 34)) crater(c, p, 8, 10); }
         // the weight of his reiatsu alone, and one sweep of the arm
         case 41, 44 -> { if (at(c, t, Denji.Move.WAVE, 9)) cleave(c, p, 22, 0.9, 14); }
         case 42 -> { if (at(c, t, Denji.Move.ULTIMATE, 26)) reap(c, p, 20, 9, 0); }
         case 45 -> { if (at(c, t, Denji.Move.WAVE, 9)) crater(c, p, 5, 5); if (at(c, t, Denji.Move.ULTIMATE, 26)) reap(c, p, 44, 20, 2); }
         case 50, 52 -> { if (at(c, t, Denji.Move.SMASH, 13)) crater(c, p, 3, f == 50 ? 3 : 3.8); }
         case 51 -> { if (at(c, t, Denji.Move.SMASH, 13)) crater(c, p, 3, 5); if (at(c, t, Denji.Move.ULTIMATE, 24)) bore(c, p, 26, 3); }
         case 54 -> { if (at(c, t, Denji.Move.SMASH, 13)) crater(c, p, 3, 6.5); if (at(c, t, Denji.Move.CROSS, 12)) bore(c, p, 16, 2.2); }
         case 64 -> { if (at(c, t, Denji.Move.SMASH, 16)) crater(c, p, 4, 5); if (at(c, t, Denji.Move.ULTIMATE, 31)) crater(c, p, 6, 8); }
         case 71, 72, 73, 74, 75 -> { if (at(c, t, Denji.Move.SMASH, 13)) crater(c, p, 2.5, 2.6 + (f - 71) * 0.35); }
         case 76 -> { if (at(c, t, Denji.Move.SMASH, 13)) crater(c, p, 3, 4.5); if (at(c, t, Denji.Move.ULTIMATE, 28)) crater(c, p, 6, 8); }
         default -> { }
      }
   }

   /** the end of a finisher: where he falls */
   static void finish(Combat c, ServerPlayer p, LivingEntity v) {
      int f = c.form;
      Vec3 at = Wang.floor(p.serverLevel(), v.position(), 6), d = v.position().subtract(p.position());
      if (d.multiply(1, 0, 1).lengthSqr() < 0.5) d = Vec3.directionFromRotation(0, p.getYRot());
      int col = Ichigo.color(f);
      switch (f) {
         case 3, 12, 13, 14, 15, 19, 20 -> Ruin.cleave(p, at.subtract(d.normalize().scale(3)), d, 28, 1.3, 18, col);
         case 11, 41, 42, 44 -> Ruin.cleave(p, at.subtract(d.normalize().scale(3)), d, 18, 0.9, 14, col);
         case 17, 18, 21, 23, 24, 47, 65, 67, 82 -> Ruin.cleave(p, at.subtract(d.normalize().scale(3)), d, 60, 3, 46, col);
         case 60 -> Ruin.reap(p, at, d, 54, 24, 1, col);
         case 61 -> { Ruin.cleave(p, at.subtract(d.normalize().scale(3)), d, 72, 3.6, 52, col); }
         case 62 -> { Ruin.reap(p, at, d, 66, 32, 2, col); Ruin.crater(p, at, 6, col); }
         case 16, 22, 49 -> Ruin.bore(p, at.subtract(d.normalize().scale(2)).add(0, 1.2, 0), d.multiply(1, 0, 1), 54, 3.4, col);
         case 43, 45, 46, 51, 53, 54, 55, 56, 64, 76, 77, 78, 79, 81, 91, 92 -> Ruin.crater(p, at, 8, col);
         case 33, 48, 58, 66, 68, 95, 96 -> Ruin.crater(p, at, 13, col);
         case 59 -> Ruin.crater(p, at, 17, col);
         case 93 -> Ruin.bore(p, at.add(0, 1.2, 0), d.multiply(1, 0, 1), 34, 3, col);
         case 94 -> Ruin.cleave(p, at.subtract(d.normalize().scale(3)), d, 50, 2.4, 38, col);
         case 97 -> { Ruin.crater(p, at, 14, col); Ruin.cleave(p, at, d, 70, 3.4, 52, col); }
         default -> Ruin.crater(p, at, 4, col);
      }
   }
}
