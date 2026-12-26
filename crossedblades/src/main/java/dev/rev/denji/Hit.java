package dev.rev.denji;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The moment of contact, drawn the way an animator would: two or three frames of ink and white, torn open in the direction of the blow,
 * and then only the lines of speed are left. What colour runs along the edge, and what else flies, belongs to the one who struck.
 */
final class Hit {
   private static final Minecraft MC = Minecraft.getInstance();
   private static final int INK = 0x07060A;

   private Hit() {}

   static float near(Vec3 at) {
      double d = MC.gameRenderer.getMainCamera().getPosition().distanceTo(at);
      return (MC.options.getCameraType().isFirstPerson() ? 0.72F : 1) * (float)Mth.clamp(d / 3.6, 0.3, 1);
   }

   /** the colour along the edge; the light itself is always white, the body of it always ink */
   static int rim(int f) {
      if (Sung.rig(f)) return Sung.color(f);
      if (Jin.is(f)) return Jin.color(f);
      return switch (f) {
         case 1 -> 0xC9D2DA;
         case 2, 3 -> 0xD0140C;
         case 11 -> 0xD6E2EC;
         case 12 -> 0xA8CCFF;
         case 13, 21 -> 0x4FA8FF;
         case 14, 24 -> 0xFF1626;
         case 15 -> 0xE81408;
         case 16 -> 0xFF1030;
         case 17 -> 0xBFDCFF;
         case 18 -> 0x55437E;
         case 19 -> 0xE8142C;
         case 20 -> 0x2F7BFF;
         case 22 -> 0xFF3324;
         case 23 -> 0x8FD0FF;
         case 31 -> 0x6CC4FA;
         case 32 -> 0xC35CFF;
         case 33 -> 0xFF6A88;
         default -> Luffy.is(f) ? LuffyFX.tone(f).glow() : f >= 41 ? 0x9A55FF : 0xFFFFFF;
      };
   }

   private static boolean saw(int f) { return f == 2 || f == 3; }
   private static boolean fist(int f) { return f == 1 || f == 11 || f == 45 || Luffy.is(f); }

   // ------------------------------------------------------------------ the strokes
   /** a brush stroke: nothing at both ends, broad in the middle, always turned to the eye */
   static void stroke(CineFX.Brush b, Vec3 p, Vec3 q, double belly, float w, int c, float a) {
      Vec3 m = p.lerp(q, belly), s = q.subtract(p).cross(m.subtract(b.eye));
      if (a < 0.01F || w < 0.002F || s.lengthSqr() < 1.0E-9) return;
      s = s.normalize().scale(w);
      b.solid(p, m.add(s), q, m.subtract(s), c, a);
   }

   /** torn paper: long teeth the way the blow goes, short ones the other way */
   static void star(Vec3 at, Vec3 way, float size, int life, int teeth, int rim) {
      float s = size * near(at);
      int seed = CineFX.R.nextInt(5000);
      CineFX.add(life, (b, t) -> {
         Vec3 x = new Vec3(b.right), y = new Vec3(b.up);
         double lean = Math.atan2(way.dot(y), way.dot(x));
         float grow = IchigoFX.ease((t + 0.7F) / 1.8F), open = IchigoFX.sat((t - 1.1F) / (life - 1.1F)), a = IchigoFX.sat((life - t) / 1.6F);
         boolean flip = t >= 1 && t < 2.1F;
         for (int coat = 0; coat < 3; coat++) {
            int c = coat == 0 ? INK : coat == 1 ? rim : 0xFFFFFF;
            if (flip && coat == 2) c = INK;
            if (flip && coat == 0) c = 0xFFFFFF;
            for (int i = 0; i < teeth; i++) {
               double an = lean + (i + 0.7 * IchigoFX.hash(seed + i)) * Math.PI * 2 / teeth, with = Math.max(0, Math.cos(an - lean));
               double far = s * (0.42 + 0.55 * IchigoFX.hash(seed + i * 7 + 1)) * (1 + 1.25 * with * with * with) * grow * (coat == 0 ? 1.12 : coat == 1 ? 1 : 0.86);
               Vec3 d = x.scale(Math.cos(an)).add(y.scale(Math.sin(an)));
               double in = far * open * 0.96;
               float w = s * (0.055F + 0.075F * IchigoFX.hash(seed + i * 3)) * (1 - 0.85F * open) * (coat == 0 ? 1.75F : coat == 1 ? 1.25F : 0.72F);
               stroke(b, at.add(d.scale(in)), at.add(d.scale(far)), open > 0 ? 0.35 : 0.12, w, c, a);
            }
         }
      });
   }

   /** lines of speed that leave with him */
   static void lines(Vec3 at, Vec3 way, float size, int count, int rim) {
      if (way.lengthSqr() < 0.001) return;
      Vec3 n = way.normalize(), x = (Math.abs(n.y) > 0.95 ? new Vec3(1, 0, 0) : n.cross(new Vec3(0, 1, 0))).normalize(), y = x.cross(n);
      float s = size * near(at);
      int seed = CineFX.R.nextInt(5000), m = Math.max(3, CineFX.amount(count));
      CineFX.add(8, (b, t) -> {
         for (int i = 0; i < m; i++) {
            float k = t - 1.6F * IchigoFX.hash(seed + i * 5);
            if (k < 0 || k > 6) continue;
            double an = i * 2.4 + seed, r = s * (0.25 + 0.6 * IchigoFX.hash(seed + i)), go = s * (0.2 + 0.62 * k);
            Vec3 p = at.add(x.scale(Math.cos(an) * r)).add(y.scale(Math.sin(an) * r)).add(n.scale(go));
            Vec3 q = p.add(n.scale(s * (1.1 + 1.3 * IchigoFX.hash(seed + i * 3)) * (1 - k / 7)));
            float w = 0.028F * s * (1 - k / 6.5F);
            stroke(b, p, q, 0.3, w * 2, INK, 0.85F);
            stroke(b, p, q, 0.3, w, i % 4 == 0 ? rim : 0xFFFFFF, 1);
         }
      });
   }

   /** one cut through him: there at once, then it closes from the ends */
   static void cut(Vec3 at, Vec3 dir, float len, float w, int rim, boolean dark, float wait) {
      Vec3 d = dir.normalize();
      float s = near(at), l = len * s;
      int life = 9 + Mth.ceil(wait);
      CineFX.add(life, (b, t0) -> {
         float t = t0 - wait;
         if (t < 0) return;
         float in = IchigoFX.ease((t + 0.5F) / 1.6F), thin = 1 - IchigoFX.sat((t - 1.2F) / 6.6F);
         Vec3 p = at.subtract(d.scale(l * 0.5)), q = p.add(d.scale(l * in));
         p = p.lerp(q, 0.42 * (1 - thin));
         float k = w * s * thin * thin;
         stroke(b, p, q, 0.5, k * 2.5F, INK, 1);
         stroke(b, p, q, 0.5, k * 1.75F, rim, 1);
         stroke(b, p, q, 0.5, k, dark ? INK : 0xFFFFFF, 1);
         if (dark) stroke(b, p, q, 0.5, k * 0.3F, 0xFFFFFF, 1);
      });
   }

   /** drops with a tail, heavy enough to fall */
   static void drops(Vec3 at, Vec3 way, float power, int count, int color, int dark) {
      int n = CineFX.amount(count), seed = CineFX.R.nextInt(5000);
      Vec3 w = way.lengthSqr() < 0.001 ? new Vec3(0, 1, 0) : way.normalize();
      float s = near(at);
      Vec3[] v = new Vec3[n];
      for (int i = 0; i < n; i++) v[i] = w.scale(0.12 + 0.3 * CineFX.R.nextDouble()).add(CineFX.ball().scale(0.17)).add(0, 0.08, 0).scale(power * s);
      CineFX.add(16, (b, t) -> {
         for (int i = 0; i < n; i++) {
            float end = 9 + 7 * IchigoFX.hash(seed + i);
            if (t > end) continue;
            Vec3 p = at.add(v[i].scale(t)).add(0, -0.019 * t * t, 0), u = v[i].add(0, -0.038 * t, 0);
            float k = (0.022F + 0.05F * IchigoFX.hash(seed + i * 3)) * s * (1 - t / end);
            stroke(b, p.subtract(u.scale(1.7)), p.add(u.scale(0.25)), 0.82, k, i % 3 == 0 ? dark : color, 1);
         }
      });
   }

   /** a few hot chips off the iron; steel on steel, never a cloud of gold */
   private static void chips(Vec3 at, Vec3 way, int count, int color) {
      for (int i = 0; i < CineFX.amount(count); i++) CineFX.spark(at, way.normalize().scale(0.2 + 0.35 * CineFX.R.nextDouble()).add(CineFX.ball().scale(0.24)), 0.022F, 1.9F, 5 + CineFX.R.nextInt(5), i % 3 == 0 ? 0xFFFFFF : color, 0.03F);
   }

   private static void ring(Vec3 at, Vec3 n, float r, int life, int rim) {
      float s = near(at) * r;
      CineFX.add(life, (b, t) -> {
         float k = IchigoFX.ease(t / life), a = 1 - t / life;
         b.disc(CineFX.RING, at, n, s * (0.25F + 0.75F * k), 0, 0xFFFFFF, a * 0.6F);
         b.disc(CineFX.RING, at.add(n.scale(0.35 * s * k)), n, s * (0.2F + 0.55F * k), 1, rim, a * 0.5F);
      });
   }

   // ------------------------------------------------------------------ who it was
   /** power: 1 light, 2 middle, 3 heavy, 5 iron on iron */
   static void blow(Vec3 at, Vec3 dir, int power, int f) {
      if (Sung.rig(f)) { SungFX.blow(at, dir, power, f); return; }
      if (Jin.is(f)) { JinFX.blow(at, dir, power, f); return; }
      if (Cinema.mine() != null || power == 4) return;
      Vec3 way = dir.lengthSqr() < 0.001 ? new Vec3(0, 1, 0) : dir.normalize();
      Vec3 flat = way.multiply(1, 0, 1);
      flat = flat.lengthSqr() < 0.001 ? new Vec3(0, 0, 1) : flat.normalize();
      Vec3 side = new Vec3(-flat.z, 0, flat.x);
      int rim = rim(f);
      boolean close = MC.player != null && MC.player.position().distanceToSqr(at) < 144;
      if (power == 5) { meet(at, way, side, f, rim); if (close) Cinema.quake(0.4F, 6); return; }

      float p = power == 3 ? 1 : power == 2 ? 0.6F : 0.4F;
      double a = CineFX.R.nextDouble() * 1.3 - 0.65 + (CineFX.R.nextBoolean() ? 0.5 : -0.5);
      Vec3 slant = side.scale(Math.cos(a)).add(0, Math.sin(a), 0).add(flat.scale(0.25));
      if (Luffy.is(f)) {
         // the fist itself has already been drawn where it really is; here only what the blow does to the air behind him
         if (power >= 2) lines(at, way, 0.9F + p, power == 3 ? 16 : 8, rim);
         if (power == 3 && close) Cinema.quake(0.6F, 8);
         return;
      }
      if (saw(f)) {
         // teeth, not an edge: three ragged rips, and what they tear loose
         for (int i = -1; i <= 1; i++) cut(at.add(0, i * 0.17 * p, 0).add(side.scale(i * 0.1)), slant.add(CineFX.ball().scale(0.16)), (1.5F + 2.2F * p) * (i == 0 ? 1 : 0.72F), 0.05F + 0.05F * p, 0xC4100A, i != 0, 0.35F * (i + 1));
         drops(at, way, 0.8F + 0.7F * p, (int)(8 + 22 * p), 0xB00C08, 0x5A0504);
         chips(at, slant, (int)(3 + 7 * p), 0xFF8A3C);
      } else if (fist(f)) {
         ring(at, flat, 0.8F + 1.5F * p, 6 + (int)(4 * p), rim);
      } else if (f >= 41) {
         // he hardly moved: a hair of light, and the world is in two pieces
         cut(at, slant, 3 + 5 * p, 0.022F + 0.022F * p, rim, false, 0);
         if (power >= 2) cut(at, side.scale(Math.sin(a)).add(0, -Math.cos(a), 0), 2 + 3.5F * p, 0.02F + 0.015F * p, rim, true, 1.4F);
         if (power == 3) CineArt.shatter(at, 0.8F * near(at), 14, IchigoFX.ink(f));
      } else {
         boolean dark = f == 14 || f == 15 || f == 18 || f == 19 || f == 20 || f == 24;
         cut(at, slant, 1.7F + 3.4F * p, 0.05F + 0.055F * p, rim, dark, 0);
         if (power >= 2) cut(at, side.scale(Math.cos(a)).add(0, -Math.sin(a), 0), 1.3F + 2.4F * p, 0.035F + 0.04F * p, rim, dark, 1.2F);
         drops(at, way, 0.6F + 0.5F * p, (int)(3 + 10 * p), dark ? INK : rim, INK);
      }
      star(at, way, 0.45F + 1.05F * p, power == 3 ? 6 : 4, power == 3 ? 17 : 11, rim);
      if (power >= 2) lines(at, way, 0.7F + p, power == 3 ? 18 : 7, rim);
      if (power == 3) {
         if (close) Cinema.quake(0.75F, 9);
         int c = CineFX.dust(CineFX.ground(at), at);
         for (int i = 0; i < CineFX.amount(6); i++) CineFX.puff(at.add(CineFX.ball().scale(0.4)), way.scale(0.14 + CineFX.R.nextDouble() * 0.2).add(CineFX.ball().scale(0.05)), 0.4F, 0.05F, 14 + CineFX.R.nextInt(8), c, 0.4F);
      }
   }

   /** two blades want the same place */
   private static void meet(Vec3 at, Vec3 way, Vec3 side, int f, int rim) {
      cut(at, side.add(0, 0.8, 0), 2.4F, 0.06F, rim, false, 0);
      cut(at, side.add(0, -0.8, 0), 2.4F, 0.06F, 0xFFFFFF, true, 0);
      star(at, new Vec3(0, 1, 0), 0.8F, 5, 14, rim);
      ring(at, way, 1.7F, 7, rim);
      chips(at, new Vec3(0, 1, 0), saw(f) ? 16 : 12, saw(f) ? 0xFF8A3C : rim);
      lines(at, side, 0.7F, 6, rim);
      lines(at, side.scale(-1), 0.7F, 6, rim);
   }
}
