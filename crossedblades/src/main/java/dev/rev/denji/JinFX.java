package dev.rev.denji;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * What Jin Mu-Won's sword leaves behind. 60: a hair of white light, and petals of snow that fall after it. 61: a loaded brush, ice and
 * broken ground. 62: black ink, and the same cut again from somebody who is not there. Every stroke is laid over the swing of the
 * clip: it starts one tick before the edge arrives and runs the way the edge runs.
 */
final class JinFX {
   static final Vec3 UP = new Vec3(0, 1, 0);
   static final int INK = 0x08060F, MOON = 0xFDF6FF, MAUVE = 0x953DFD, SNOW = 0xEDE4FF;
   static final RenderType SCRIPT = CineFX.Paints.of("jin_script", true), LOTUS = CineFX.Paints.of("jin_lotus", true), PHANTOM = CineFX.Paints.of("jin_phantom", false);
   private static final int N = 26;

   /** the shared pictures are also Sung's: whoever asks gets them in his own colour */
   static int hue(int form) { return Sung.rig(form) ? Sung.color(form) : Jin.color(form); }
   static float unit(float x) { return Math.min(1, Math.max(0, x)); }
   static float ease(float x) { float k = 1 - unit(x); return 1 - k * k * k; }
   private static Vec3 y(Vec3 p, double h) { return p.add(0, h, 0); }
   static float hash(int i) { return IchigoFX.hash(i); }
   private static int seed() { return CineFX.R.nextInt(9000); }

   // ------------------------------------------------------------------ the brush
   static void quad(CineFX.Brush b, Vec3 p, Vec3 q, Vec3 r, Vec3 s, int cp, float ap, int cq, float aq, int cr, float ar, int cs, float as) {
      var v = b.out.getBuffer(IchigoFX.Paint.PEN);
      Vec3 e = b.eye;
      IchigoFX.pt(v, b.m, (float)(p.x - e.x), (float)(p.y - e.y), (float)(p.z - e.z), cp, ap);
      IchigoFX.pt(v, b.m, (float)(q.x - e.x), (float)(q.y - e.y), (float)(q.z - e.z), cq, aq);
      IchigoFX.pt(v, b.m, (float)(r.x - e.x), (float)(r.y - e.y), (float)(r.z - e.z), cr, ar);
      IchigoFX.pt(v, b.m, (float)(s.x - e.x), (float)(s.y - e.y), (float)(s.z - e.z), cs, as);
   }

   /** a stroke in the plane of two directions: from angle a0 to a1 (0 = straight ahead, positive = towards 'across') */
   static void arc(Function<CineFX.Brush, Vec3> mid, Vec3 way, Vec3 across, double a0, double a1, float r, float thick, int life, int form, float strength, float wait) {
      int c = hue(form), sd = seed();
      Vec3 n = way.cross(across).normalize();
      CineFX.add(life + (int)Math.ceil(wait), (b, t0) -> {
         float t = t0 - wait;
         if (t < 0) return;
         float head = ease((t + 0.55F) / 2.3F), tail = unit((t - 1.1F) / (life - 1.6F));
         tail = tail * tail * 0.96F;
         if (head - tail < 0.02F) return;
         Vec3 o = mid.apply(b);
         float fade = unit((life - t) / (life * 0.45F)) * strength, big = r * (1 + 0.05F * t);
         Vec3[] out = new Vec3[N + 1], in = new Vec3[N + 1], core = new Vec3[N + 1];
         float[] w = new float[N + 1];
         for (int i = 0; i <= N; i++) {
            float u = tail + (head - tail) * i / N, k = (float)i / N;
            double an = a0 + (a1 - a0) * u;
            // heavy near the tip of the sword, a hair at the old end
            w[i] = (float)(Math.pow(k, 0.8) * Math.pow(1 - k, 0.28) * 1.55) * thick * (1 - 0.5F * tail);
            Vec3 d = way.scale(Math.cos(an)).add(across.scale(Math.sin(an)));
            double wave = form == 60 ? 0 : 0.03 * Math.sin(u * 19 + sd);
            out[i] = o.add(d.scale(big)).add(n.scale(wave));
            in[i] = o.add(d.scale(big * (1 - w[i]))).add(n.scale(wave));
            core[i] = o.add(d.scale(big * (1 - w[i] * 0.26))).add(n.scale(wave));
         }
         for (int i = 0; i < N; i++) {
            float k0 = (float)i / N, k1 = (i + 1F) / N, a = fade * (0.25F + 0.75F * k0), a2 = fade * (0.25F + 0.75F * k1);
            if (form == 60) {
               quad(b, in[i], core[i], core[i + 1], in[i + 1], c, 0, c, a * 0.5F, c, a2 * 0.5F, c, 0);
               quad(b, core[i], out[i], out[i + 1], core[i + 1], c, a * 0.5F, MOON, a, MOON, a2, c, a2 * 0.5F);
            } else {
               int deep = form == 61 ? 0x101B33 : INK;
               quad(b, in[i], core[i], core[i + 1], in[i + 1], deep, 0, deep, a * 0.88F, deep, a2 * 0.88F, deep, 0);
               quad(b, core[i], out[i], out[i + 1], core[i + 1], form == 61 ? c : deep, a * 0.9F, form == 61 ? MOON : c, a, form == 61 ? MOON : c, a2, form == 61 ? c : deep, a2 * 0.9F);
            }
            b.ribbon(CineFX.STREAK, out[i], out[i + 1], 0.03F + 0.05F * w[i] * r, 0.03F + 0.05F * w[i + 1] * r, form == 60 ? MOON : c, a * 0.8F, a2 * 0.8F);
         }
         // the hairs of the brush that ran dry
         for (int h = 0; h < (form == 60 ? 1 : 4); h++) {
            float off = 1.02F + 0.035F * h + 0.03F * hash(sd + h), from = tail + (head - tail) * (0.12F + 0.4F * hash(sd + h * 3)), to = tail + (head - tail) * (0.62F + 0.36F * hash(sd + h * 5));
            Vec3 last = null;
            for (int i = 0; i <= 9; i++) {
               double an = a0 + (a1 - a0) * (from + (to - from) * i / 9);
               Vec3 q = o.add(way.scale(Math.cos(an) * big * off)).add(across.scale(Math.sin(an) * big * off));
               if (last != null) b.ribbon(IchigoFX.Paint.PEN, last, q, 0.013F, 0.013F, h % 2 == 0 ? c : form == 62 ? INK : MOON, fade * 0.7F, fade * 0.7F);
               last = q;
            }
         }
         if (tail < 0.3F) b.board(CineFX.FLARE, out[N], 0.42F * fade, t * 0.3F, MOON, fade * 0.8F);
      });
   }

   /** the kinds of blow, named as in tools/combat_animations.py: how the plane leans, and from where to where */
   private static void swing(Strike.S s, char kind, float size, float wait, double yaw, Vec3 from) {
      double lean = 0, a = 1.75, z = -1.75;
      switch (kind) {
         case 'H' -> {}
         case 'S' -> { lean = 0.05; a = -2.6; z = 2.1; }
         case 'C' -> { lean = 0.12; a = -1.5; z = 2.1; }
         case 'R' -> { lean = 0.8; a = 2.0; z = -1.55; }
         case 'L' -> { lean = 2.35; a = 2.0; z = -1.55; }
         case 'A' -> { lean = 0.8; a = -1.75; z = 1.9; }
         case 'U' -> { lean = Math.PI / 2; a = -1.45; z = 2.0; }
         case 'O' -> { lean = Math.PI / 2 + 0.05; a = 2.3; z = -0.75; }
         case 'G' -> { lean = 0.1; a = -3.0; z = 3.1; }
         default -> {}
      }
      Vec3 way = yaw == 0 ? s.way : s.way.yRot((float)yaw), side = new Vec3(-way.z, 0, way.x), across = side.scale(Math.cos(lean)).add(0, Math.sin(lean), 0);
      float thick = s.f == 60 ? 0.26F : s.f == 61 ? 0.5F : 0.4F, power = s.own ? 0.42F : 1;
      LivingEntity e = s.e;
      double up = e.getBbHeight() * 0.62;
      arc(from != null ? b -> y(from, up) : b -> y(e.getPosition(b.partial), up).add(way.scale(0.15)), way, across, a, z, 2.45F * size, thick, size > 1.3F ? 9 : 7, s.f, power, wait);
   }

   /** a thrust: one needle of light, and the air opening round it */
   private static void needle(Strike.S s, float size) {
      Vec3 p = s.p(0.6, 1.22, 0), way = s.way, side = s.side;
      int c = Jin.color(s.f);
      float power = s.own ? 0.5F : 1;
      CineFX.add(7, (b, t) -> {
         float go = ease((t + 0.6F) / 1.8F), shut = unit((t - 1.4F) / 5.4F), a = power * (1 - shut * shut);
         Vec3 q = p.add(way.scale(4.4 * size * go)), o = p.lerp(q, shut * 0.85);
         float w = 0.2F * size * (1 - shut);
         Hit.stroke(b, o, q, 0.72, w * 1.5F, s.f == 60 ? c : INK, a * 0.75F);
         Hit.stroke(b, o, q, 0.75, w * 0.62F, s.f == 60 ? MOON : c, a);
         Hit.stroke(b, o, q, 0.78, w * 0.2F, 0xFFFFFF, a);
         for (int i = 0; i < 3; i++) {
            float k = t - i * 0.7F;
            if (k > 0) hoop(b, p.add(way.scale(size * (1.1 + i * 1.05))), way, side, size * (0.16F + 0.15F * k), 0.035F, c, a * 0.75F);
         }
      });
   }

   static void hoop(CineFX.Brush b, Vec3 p, Vec3 n, Vec3 x, double r, float w, int c, float a) {
      Vec3 v = n.cross(x).normalize(), last = null;
      for (int i = 0; i <= 16; i++) {
         double an = i * Math.PI / 8;
         Vec3 q = p.add(x.scale(Math.cos(an) * r)).add(v.scale(Math.sin(an) * r));
         if (last != null) b.ribbon(IchigoFX.Paint.PEN, last, q, w, w, c, a, a);
         last = q;
      }
   }

   // ------------------------------------------------------------------ what falls, rises and stays
   /** 60: petals of snow; 61: splinters of ice; 62: flakes of ink that rise like ash */
   static void petals(Vec3 at, int form, int count, double spread, Vec3 wind, int life) {
      int m = Math.max(4, CineFX.amount(count)), sd = seed(), c = hue(form);
      CineFX.add(life, (b, t) -> {
         for (int i = 0; i < m; i++) {
            float h = hash(sd + i), g = hash(sd + i * 7 + 1), f = hash(sd + i * 13 + 2), age = t - g * 3;
            if (age < 0) continue;
            float k = age / (life - 3), a = unit(age / 1.5F) * unit((1 - k) * 2.4F);
            double an = i * 2.39996 + sd, out = spread * (0.25 + 0.9 * h) * ease(k * 1.8F);
            double up = form == 62 ? 0.35 + 1.9 * k * (0.4 + f) : (0.9 * f + 0.25) * spread * 0.6 * ease(k * 2.5F) - (form == 60 ? 1.3 : 2.6) * k * k - 0.25 * k;
            Vec3 p = at.add(Math.cos(an + k * 0.9) * out, up, Math.sin(an + k * 0.9) * out).add(wind.scale(ease(k) * (0.6 + g)));
            double s1 = age * (0.16 + 0.22 * f) + i, s2 = age * (0.12 + 0.17 * h) + i * 2;
            float size = (form == 60 ? 0.075F : form == 61 ? 0.085F : 0.06F) * (0.6F + 0.9F * f);
            Vec3 x = new Vec3(Math.cos(s1), Math.sin(s2) * 0.8, Math.sin(s1)).scale(size * (form == 61 ? 1.7 : 1)), z = new Vec3(-Math.sin(s1) * Math.cos(s2), Math.cos(s2), Math.cos(s1) * Math.sin(s2)).scale(size * (form == 61 ? 0.45 : 0.62));
            int tone = form == 62 ? i % 3 == 0 ? c : INK : i % 3 == 0 ? c : i % 3 == 1 ? 0xFFFFFF : SNOW;
            b.solid(p.add(x), p.add(z), p.subtract(x), p.subtract(z), tone, a * 0.95F * unit((float)p.distanceTo(b.eye) / 1.6F - 1));
         }
      });
   }

   static void chips(Vec3 at, int form, int count, float power) {
      for (int i = 0; i < CineFX.amount(count); i++) {
         Vec3 v = CineFX.ball().add(0, 0.25, 0).scale(power * (0.35 + 0.4 * CineFX.R.nextDouble()));
         CineFX.spark(at, v, i % 3 == 0 ? 0.03F : 0.017F, 6, 6 + i % 7, i % 3 == 0 ? MOON : hue(form), 0.02F);
      }
   }

   /** the seal of the Ten Thousand Shadows, written on the ground or in the air */
   static void sigil(Vec3 at, Vec3 normal, int form, int life, float size, boolean script) {
      int c = hue(form);
      CineFX.add(life, (b, t) -> {
         float in = ease((t + 0.2F) / (life * 0.35F)), a = in * unit((life - t) / (life * 0.32F)), s = size * (0.45F + 0.55F * in);
         b.disc(script ? SCRIPT : LOTUS, at, normal, s, t * 0.04F, c, a * 0.85F);
         b.disc(LOTUS, at.add(normal.scale(0.02)), normal, s * (script ? 0.34F : 0.72F), -t * 0.065F, MOON, a * 0.7F);
      });
   }

   /** his shadow spreads over the ground */
   static void pool(Function<CineFX.Brush, Vec3> who, float size, int life, int form) {
      int sd = seed(), c = hue(form);
      CineFX.add(life, (b, t) -> {
         float in = ease(t / (life * 0.35F)), a = unit((life - t) / (life * 0.3F));
         Vec3 o = y(who.apply(b), 0.05), last = null, edge = null;
         for (int i = 0; i <= 44; i++) {
            double an = i % 44 * Math.PI / 22, arm = Math.pow(Math.abs(Math.sin(an * 3.5 + sd)), 5);
            double r = size * in * (0.55 + 0.1 * Math.sin(an * 5 + t * 0.12 + sd) + 0.42 * arm);
            Vec3 d = new Vec3(Math.cos(an), 0, Math.sin(an)), p = o.add(d.scale(r)), q = o.add(d.scale(r * 1.06 + 0.04));
            if (last != null) {
               quad(b, o, last, p, o, INK, 0.9F * a, INK, 0.72F * a, INK, 0.72F * a, INK, 0.9F * a);
               quad(b, last, edge, q, p, c, 0.55F * a, c, 0, c, 0, c, 0.55F * a);
            }
            last = p;
            edge = q;
         }
      });
   }

   /** blades that come up out of the shadow */
   static void thorns(Vec3 at, float radius, int count, float tall, int life, int form, Vec3 lean) {
      int sd = seed(), c = hue(form);
      CineFX.add(life, (b, t) -> {
         for (int i = 0; i < count; i++) {
            float h = hash(sd + i), wait = 2.4F * hash(sd + i * 3), k = t - wait;
            if (k < 0) continue;
            float up = ease(k / 1.8F) * unit((life - t) / 3.5F);
            double an = i * Math.PI * 2 / count + h * 0.5, r = radius * (0.55 + 0.5 * h);
            Vec3 p = at.add(Math.cos(an) * r, -0.05, Math.sin(an) * r), tip = p.add(Math.cos(an) * 0.35 * tall, tall * (0.6 + 0.6 * h) * up, Math.sin(an) * 0.35 * tall).add(lean.scale(up));
            if (p.distanceToSqr(b.eye) < 6) continue; // never across the eye
            Hit.stroke(b, p, tip, 0.3, 0.15F * up, c, 0.95F);
            Hit.stroke(b, p, tip, 0.3, 0.115F * up, INK, 1);
            Hit.stroke(b, p, tip, 0.55, 0.018F, MOON, 0.9F);
         }
      });
   }

   /** the wall of the north: slabs of ice and ink that stand up in front of him; you can see through it, you cannot get through it */
   static void wall(Vec3 at, Vec3 way, int life, float wide, float tall, int form) {
      Vec3 side = new Vec3(-way.z, 0, way.x);
      int c = hue(form), sd = seed(), m = 9;
      CineFX.add(life, (b, t) -> {
         for (int i = 0; i < m; i++) {
            double x = (i - (m - 1) / 2.0) / m, bow = -1.3 * x * x * wide * 0.5;
            float k = t - Math.abs(i - m / 2) * 0.35F;
            if (k < 0) continue;
            float up = ease(k / 2.6F), a = unit((life - t) / 3F), h = tall * (0.78F + 0.34F * hash(sd + i)) * up;
            Vec3 p = at.add(side.scale(x * wide)).add(way.scale(bow)), w = side.scale(wide / m * 0.47).add(way.scale(-2.6 * x * wide / m * 0.3)), top = p.add(0, h, 0).add(way.scale(0.12));
            quad(b, p.subtract(w), p.add(w), top.add(w.scale(0.8)), top.subtract(w), 0x101B33, 0.62F * a, 0x101B33, 0.5F * a, c, 0.16F * a, c, 0.26F * a);
            b.ribbon(IchigoFX.Paint.PEN, p.subtract(w), top.subtract(w), 0.012F, 0.022F, MOON, 0.25F * a, 0.9F * a);
            b.ribbon(CineFX.STREAK, top.subtract(w), top.add(w.scale(0.8)).add(0, 0.12 * hash(sd + i * 5), 0), 0.05F, 0.05F, c, 0.9F * a, 0.7F * a);
         }
      });
   }

   /** rings of pressure and ribbons of ink that wind round a place */
   static void storm(Function<CineFX.Brush, Vec3> who, int life, double radius, float tall, int bands, boolean inward, int form) {
      int c = hue(form), dark = form == 61 ? 0x101B33 : INK;
      CineFX.add(life, (b, t) -> {
         float k = unit(t / life), a = unit((1 - k) * 3) * unit((t + 1) / 3);
         Vec3 o = who.apply(b);
         for (int i = 0; i < bands; i++) {
            Vec3 last = null;
            float was = 0;
            for (int j = 0; j <= 22; j++) {
               double u = j / 22.0, an = (i * 2 * Math.PI / bands + t * (0.42 + i * 0.02) - u * 3.4) * (i % 2 == 0 ? 1 : -1);
               double r = 0.4 + radius * (inward ? 1 - ease(k) * 0.85 : ease(k)) * (0.8 + 0.2 * Math.cos(u * 2.5 + i));
               Vec3 q = o.add(r * Math.cos(an), 0.1 + tall * (0.3 + 0.7 * k) * (0.12 + 0.8 * u) + i * 0.1, r * Math.sin(an));
               float w = (float)(Math.sin(u * Math.PI) * (0.05 + 0.03 * r) * a);
               if (last != null) {
                  if (form != 60) b.ribbon(IchigoFX.Paint.PEN, last, q, was, w, dark, a * 0.8F, a * 0.8F);
                  b.ribbon(CineFX.STREAK, last, q, was * (form == 60 ? 1.1F : 0.5F), w * (form == 60 ? 1.1F : 0.5F), form == 60 ? MOON : c, a * 0.8F, a * 0.8F);
               }
               last = q;
               was = w;
            }
         }
      });
   }

   /** the spirit in the sword stands up behind him */
   static void spirit(Function<CineFX.Brush, Vec3> who, Vec3 way, int life, float size) {
      CineFX.add(life, (b, t) -> {
         float in = ease(t / 7F), a = Math.min(in, unit((life - t) / 6F));
         Vec3 p = y(who.apply(b), 1.2 + in * size * 0.72 + 0.06 * Math.sin(0.33 * t)).add(way.scale(-1.3));
         a *= unit((float)(p.distanceTo(b.eye) - size * 0.9F - 1.2F) / 2.5F); // never a curtain in front of the fight
         if (a < 0.02F) return;
         b.board(PHANTOM, p, size * (0.62F + 0.38F * in), 0.015F * (float)Math.sin(t * 0.14), 0xFFFFFF, 0.92F * a);
      });
   }

   /** hands of shadow that close round somebody: he pulls, they do not give */
   static void bind(Function<CineFX.Brush, Vec3> whom, float tall, Vec3 from, int life, int form) {
      int c = hue(form), sd = seed();
      CineFX.add(life, (b, t) -> {
         Vec3 v = whom.apply(b);
         if (v == null) return;
         float in = ease((t + 0.3F) / 3F), a = unit((life - t) / 2.5F);
         for (int i = 0; i < 5; i++) {
            double an = i * Math.PI * 2 / 5 + sd, high = tall * (0.3 + 0.13 * i);
            Vec3 o = from.add(Math.cos(an) * 1.4, 0, Math.sin(an) * 1.4), last = null;
            float was = 0;
            for (int j = 0; j <= 18; j++) {
               double u = j / 18.0 * in, w = an + u * u * 9, r = 1.9 * (1 - u) + 0.38;
               Vec3 q = u < 0.45 ? o.lerp(v.add(Math.cos(w) * r, high * u / 0.45, Math.sin(w) * r), u / 0.45) : v.add(Math.cos(w) * r, high + 0.1 * Math.sin(w * 2 + t * 0.6), Math.sin(w) * r);
               float now = 0.075F * (1.1F - (float)(j / 18.0));
               if (last != null) {
                  b.ribbon(IchigoFX.Paint.PEN, last, q, was * 1.5F, now * 1.5F, c, a * 0.85F, a * 0.85F);
                  b.ribbon(IchigoFX.Paint.PEN, last, q, was, now, INK, a, a);
               }
               last = q;
               was = now;
            }
         }
      });
   }

   /** One Focus: for a moment the world is two halves. A line that was not there, and then the halves are not quite level */
   static void horizon(Vec3 at, Vec3 along, float len, int life, int form, float wait) {
      Vec3 d = along.normalize();
      int c = hue(form);
      CineFX.add(life + (int)Math.ceil(wait), (b, t0) -> {
         float t = t0 - wait;
         if (t < 0) return;
         float in = ease((t + 0.5F) / 1.6F), open = unit((t - 2.5F) / (life * 0.4F)), a = unit((life - t) / (life * 0.4F));
         Vec3 p = at.subtract(d.scale(len * in)), q = at.add(d.scale(len * in));
         float w = (0.014F + 0.05F * open * a) * Math.min(1, 0.4F + len * 0.07F);
         b.ribbon(CineFX.STREAK, p, at, 0, w * 4.5F, c, 0, a * 0.7F);
         b.ribbon(CineFX.STREAK, at, q, w * 4.5F, 0, c, a * 0.7F, 0);
         Hit.stroke(b, p, q, 0.5, w * 2F, INK, a);
         Hit.stroke(b, p, q, 0.5, w, MOON, a);
      });
   }

   /** a line of cuts that runs away over the ground */
   static void furrow(Vec3 at, Vec3 way, float len, int life, int form, boolean ice) {
      Vec3 side = new Vec3(-way.z, 0, way.x);
      int sd = seed(), c = hue(form), m = (int)(len * 1.5F);
      CineFX.add(life, (b, t) -> {
         for (int i = 0; i < m; i++) {
            float k = t - i * 4.2F / m;
            if (k < 0) continue;
            float up = ease(k / 1.7F) * unit((life - t) / 5F), h = hash(sd + i), big = 0.45F + 0.9F * i / m;
            Vec3 p = at.add(way.scale((i + 0.5) * len / m)).add(side.scale((h - 0.5) * 1.1)), tip = p.add(side.scale((h - 0.5) * 1.5 * big)).add(way.scale(0.7 * big)).add(0, big * (0.9 + h) * up, 0);
            if (ice) {
               Vec3 w = side.scale(0.2 * big);
               b.solid(p.subtract(w), p.add(way.scale(0.2)), tip, tip, 0x223A66, 0.9F * up);
               b.solid(p.add(way.scale(0.2)), p.add(w), tip, tip, c, 0.92F * up);
               b.ribbon(IchigoFX.Paint.PEN, p.add(way.scale(0.2)), tip, 0.02F, 0.008F, MOON, up, up);
            } else {
               Hit.stroke(b, p, tip, 0.35, 0.13F * big * up, c, 0.9F);
               Hit.stroke(b, p, tip, 0.35, 0.09F * big * up, INK, 1);
            }
         }
      });
   }

   /** the same cut again, from people who are not there */
   private static void echoes(Strike.S s, int count, double far, char kind, float size, boolean round) {
      LivingEntity prey = s.prey(9);
      Vec3 mid = prey == null ? s.p(2.2, 0, 0) : prey.position();
      List<Vec3> who = new ArrayList<>();
      for (int i = 0; i < count; i++) {
         double an = round ? i * Math.PI * 2 / count + 0.6 : (i - (count - 1) / 2.0) * 1.15;
         Vec3 d = s.way.scale(-Math.cos(an)).add(s.side.scale(Math.sin(an))), p = mid.add(d.scale(far));
         who.add(p);
         Strike.S o = new Strike.S();
         o.e = s.e; o.f = s.f; o.ink = s.ink; o.at = p; o.own = false; o.aim = s.aim; o.look = d.scale(-1); o.way = d.scale(-1); o.side = new Vec3(d.z, 0, -d.x);
         swing(o, i % 2 == 0 ? kind : kind == 'L' ? 'R' : 'L', size, 1.2F + i * 0.8F, 0, p);
      }
      CineFX.ghost(s.e, who, 9, 0x241038, 0.7F);
   }

   /** the pace: what is left where he was a moment ago */
   private static void wake(Strike.S s, int t) {
      if (!s.own && t % 2 == 0) CineFX.ghost(s.e, null, s.f == 62 ? 9 : 6, s.f == 60 ? 0x46348E : s.f == 61 ? 0x24407A : 0x241038, 0.34F);
      for (int i = -1; i <= 1; i += 2) {
         double h = 0.25 + 0.27 * ((t + i + 2) % 6);
         Vec3 p = s.p(-2.1, h, i * 0.45), q = s.p(0.4, h + 0.1, i * 0.32);
         int c = Jin.color(s.f);
         CineFX.add(5, (b, k) -> {
            float a = 1 - k / 5F;
            Hit.stroke(b, p, q, 0.8, 0.055F * a, s.f == 60 ? c : INK, a * 0.7F);
            Hit.stroke(b, p, q, 0.85, 0.022F * a, s.f == 60 ? MOON : c, a);
         });
      }
      if (s.e.onGround()) for (int i = 0; i < CineFX.amount(2); i++) CineFX.puff(s.p(-0.5, 0.1, 0), s.way.scale(-0.08).add(CineFX.ball().scale(0.05)), 0.35F, 0.05F, 14, s.f == 62 ? 0x2A2036 : 0xE6E2EE, 0.4F);
   }

   private static void ground(Strike.S s, double f, float size) {
      Vec3 p = s.p(f, 0.06, 0);
      CineFX.shock(p, UP, size, 10, Jin.color(s.f), Jin.color(s.f));
      if (s.f == 61) thorns(p, size * 0.34F, 11, size * 0.32F, 13, 61, Vec3.ZERO);
   }

   // ------------------------------------------------------------------ a blow that lands
   static void blow(Vec3 at, Vec3 dir, int power, int form) {
      if (power == 4) return;
      Vec3 way = dir.multiply(1, 0, 1).lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : dir.multiply(1, 0, 1).normalize(), side = new Vec3(way.z, 0, -way.x);
      float k = power >= 3 ? 1.15F : power == 2 ? 0.8F : 0.58F;
      int c = hue(form);
      double tilt = (CineFX.R.nextDouble() - 0.5) * 1.5;
      if (form == 60) {
         // it goes through; a moment later he finds out
         Hit.cut(at, y(side, tilt), 4.4F * k, 0.05F * k, c, false, 0);
         if (power >= 2) Hit.cut(at, y(side, -tilt * 0.8), 3.2F * k, 0.034F * k, c, false, 1.6F);
         petals(at, 60, (int)(26 * k), 1.5 * k, way.scale(0.9), 22);
      } else if (form == 61) {
         Hit.star(at, way, 0.82F * k, 7, power >= 3 ? 13 : 9, c);
         Hit.cut(at, y(side, tilt + 0.6), 3.0F * k, 0.13F * k, c, true, 0);
         CineFX.shock(at, way, 1.9F * k, 8, c, c);
         petals(at, 61, (int)(18 * k), 1.6 * k, way.scale(1.3), 16);
      } else {
         for (int i = 0; i < (power >= 3 ? 4 : power == 2 ? 3 : 2); i++) Hit.cut(at.add(CineFX.ball().scale(0.2)), y(side.scale(i % 2 == 0 ? 1 : -1), 0.5 + 0.35 * i * (i % 2 == 0 ? 1 : -1)), 3.3F * k, 0.085F * k, c, true, i * 0.9F);
         petals(at, 62, (int)(22 * k), 1.3 * k, way.scale(0.7), 22);
      }
      if (power >= 3) Hit.lines(at, way, k, 9, c);
      chips(at, form, power >= 3 ? 12 : 5, 0.5F * k);
   }

   // ------------------------------------------------------------------ the clock of every move: tick of contact and kind of blow, as in tools/jin_animations.py
   private static final String[][] SCORE = {
      {"slash1:4H", "slash2:4A", "slash3:7S", "slash4:5T", "slash5:4L,9S", "counter:3A,7H", "smash:13O", "lunge:6T", "dash:5C", "flurry:4H,7A,10T,13L,16R,19S", "wave:9C", "cross:7R,13A", "burst:6S,12S,18S", "grip:11C", "signature:10C,16C", "ultimate:23C,28O"},
      {"slash1:4R", "slash2:4L", "slash3:7O", "slash4:5U", "slash5:9S", "counter:7U", "smash:13O", "lunge:6T", "dash:9R", "flurry:4R,7L,10O,13U,16H,19O", "wave:9U", "cross:13O", "burst:6S,12S,18S", "grip:11R", "signature:12H", "ultimate:23U,28O"},
      {"slash1:4A", "slash2:4R", "slash3:7S", "slash4:5L", "slash5:9O", "counter:7S", "smash:13O", "lunge:6T", "dash:5C", "flurry:4A,7R,10S,13L,16U,19S", "wave:9C", "cross:7R,13A", "burst:6G,12G,18G", "grip:11C", "signature:12G,18G", "ultimate:23G,28G"}};
   private static final java.util.Map<String, String> CLOCK = new java.util.HashMap<>();
   static {
      for (int f = 0; f < 3; f++) for (String x : SCORE[f]) CLOCK.put(60 + f + x.substring(0, x.indexOf(':')), x.substring(x.indexOf(':') + 1));
   }

   static void at(Strike.S s, String m, int t) {
      int f = s.f, c = Jin.color(f);
      if (m.startsWith("dodge")) { if (t >= 1 && t <= 5) wake(s, t); return; }
      String clock = CLOCK.get(f + m);
      float size = switch (m) { case "smash", "ultimate" -> 1.45F; case "signature", "wave", "cross" -> 1.3F; case "burst" -> 1.2F; case "flurry" -> 0.98F; default -> f == 61 ? 1.08F : 1; };
      if (clock != null) for (String x : clock.split(",")) {
         int hit = Integer.parseInt(x.substring(0, x.length() - 1));
         char k = x.charAt(x.length() - 1);
         if (t == hit - 1) {
            if (k == 'T') needle(s, size);
            else swing(s, k, size, 0, 0, null);
            // the shadow repeats him
            if (f == 62 && !s.own && (m.startsWith("slash") || m.equals("counter"))) swing(s, k, size * 1.14F, 2.2F, 0.35, s.at);
         }
         if (t == hit && k == 'O') ground(s, 2, m.equals("ultimate") ? 7 : m.equals("smash") ? 5 : 3);
         if (t == hit && f == 60 && k != 'T' && !s.own) petals(s.p(0.9, 1.1, 0), 60, 9, 1.7, s.way.scale(1.1), 20);
      }
      switch (m) {
         case "dash", "lunge" -> { if (t >= 1 && t <= 6) wake(s, t); }
         case "slash5", "smash" -> { if (t == 7) CineFX.shock(s.p(0, 0.08, 0), UP, 2.4F, 8, c, c); }
         case "guard", "parry" -> {
            if (t == 1) {
               boolean hit = m.equals("parry");
               if (f == 61) wall(s.p(1.25, 0, 0), s.way, hit ? 13 : 9, 3.4F, 2.1F, 61);
               else sigil(s.p(0.95, 1.13, 0), s.way, f, hit ? 10 : 6, 1.05F, f == 62);
               if (hit) { chips(s.p(0.9, 1.2, 0), f, 16, 0.6F); CineFX.shock(s.p(0.95, 1.2, 0), s.way, 2.1F, 7, c, c); petals(s.p(0.9, 1.2, 0), f, 16, 1.5, Vec3.ZERO, 16); }
            }
         }
         case "wave" -> {
            // he stands still; then what he meant arrives
            if (t == 3 && f == 60) { storm(b -> s.e.getPosition(b.partial), 7, 2.2, 1.2F, 3, true, 60); CineFX.shock(s.at.add(0, 0.08, 0), UP, 2.6F, 8, c, c); }
            if (t == 8) {
               if (f == 60) { horizon(s.p(4.5, 1.15, 0), s.side, 4.2F, 13, 60, 0.6F); travel(s, 17, 2.2F, 0, 8); }
               else if (f == 61) { furrow(s.p(1, 0.02, 0), s.way, 10, 22, 61, true); travel(s, 10, 2.7F, 1.4, 8); }
               else { travel(s, 13, 2.2F, 0.35, 9); travel(s, 12, 1.8F, -0.6, 10); travel(s, 11, 1.6F, 1.3, 11); }
            }
         }
         case "cross" -> {
            if (f == 61 && t == 2) wall(s.p(1.35, 0, 0), s.way, 9, 3.6F, 2.3F, 61);
            if (f == 61 && t == 7) { CineFX.shock(s.p(1.4, 1.2, 0), s.way, 3.2F, 9, c, c); chips(s.p(1.4, 1.2, 0), 61, 16, 0.6F); }
            if (f != 61 && (t == 7 || t == 13)) travel(s, 6, 1.9F, t == 7 ? 0.8 : -0.8, 7);
            if (f == 62 && t == 11) echoes(s, 2, 2.6, 'L', 0.9F, false);
         }
         case "burst" -> {
            if (t == 2) storm(b -> s.e.getPosition(b.partial), 18, f == 62 ? 5.2 : 4.2, 1.9F, 4, false, f);
            if (t == 6 || t == 12 || t == 18) CineFX.shock(s.at.add(0, 0.1, 0), UP, t == 18 ? 6 : 3.4F, 9, c, c);
            if (f == 60 && t % 6 == 0 && t > 0 && t < 19) petals(y(s.at, 0.7), 60, 22, 3.6, Vec3.ZERO, 24);
            if (f == 61 && (t == 6 || t == 18)) thorns(s.at, t == 18 ? 4 : 2.2F, t == 18 ? 18 : 11, t == 18 ? 1.9F : 1.1F, 14, 61, Vec3.ZERO);
            if (f == 62 && t == 2) pool(b -> s.e.getPosition(b.partial), 5.6F, 22, 62);
            if (f == 62 && (t == 11 || t == 17)) thorns(s.at, t == 17 ? 4.6F : 2.6F, t == 17 ? 17 : 11, 1.6F, 11, 62, Vec3.ZERO);
         }
         case "grip" -> {
            Entity v = s.e.level().getEntity(s.aim);
            if (t == 3 && v != null) {
               float tall = v.getBbHeight();
               if (f == 62) { pool(b -> v.getPosition(b.partial), 2.3F, 14, 62); bind(b -> v.getPosition(b.partial), tall, v.position(), 10, 62); }
               else CineFX.add(8, (b, k) -> {
                  Vec3 a = y(s.e.getPosition(b.partial), 1.15).add(s.way.scale(0.6)), z = y(v.getPosition(b.partial), tall * 0.55), last = a;
                  float al = unit(1.2F - k / 8);
                  for (int i = 1; i <= 16; i++) {
                     Vec3 q = y(a.lerp(z, i / 16.0), Math.sin(Math.PI * i / 16) * Math.sin(i * 0.5 - k) * 0.18);
                     b.ribbon(IchigoFX.Paint.PEN, last, q, 0.05F, 0.05F, f == 60 ? c : 0x101B33, al, al);
                     b.ribbon(IchigoFX.Paint.PEN, last, q, 0.017F, 0.017F, MOON, al, al);
                     last = q;
                  }
               });
            }
            if (t == 9 && f == 61) { CineFX.cone(s.p(1.2, 1.1, 0), s.way, 2.2F, s.ink); CineFX.shock(s.p(1, 1.1, 0), s.way, 2.4F, 8, c, c); }
         }
         case "flurry" -> {
            if (t % 3 == 0 && t < 20 && !s.own) CineFX.ghost(s.e, null, 6, f == 60 ? 0x46348E : f == 61 ? 0x24407A : 0x241038, 0.32F);
            if (f == 62 && (t == 8 || t == 14)) echoes(s, 2, 2.4, t == 8 ? 'R' : 'L', 0.85F, false);
            if (f == 60 && t == 19) petals(s.p(2.4, 1.1, 0), 60, 34, 2.4, s.way.scale(1.2), 26);
         }
         case "signature" -> signature(s, t, c);
         case "ultimate" -> ultimate(s, t, c);
         case "shift" -> {
            if (t == 1) {
               sigil(s.p(0, 0.065, 0), UP, f, 32, f == 62 ? 3.7F : 2.6F, f == 62);
               storm(b -> s.e.getPosition(b.partial), 22, 2.6, 2.75F, 4, true, f);
            }
            if (f == 60 && t == 6) petals(y(s.at, 1.6), 60, 40, 2.6, Vec3.ZERO, 34);
            if (f == 61 && t == 14) wall(s.p(1.6, 0, 0), s.way, 15, 4.6F, 3F, 61);
            if (f == 62 && t == 3) { pool(b -> s.e.getPosition(b.partial), 4.6F, 30, 62); spirit(b -> s.e.getPosition(b.partial), s.way, 28, 2.1F); }
            if (t == 21) {
               swing(s, f == 60 ? 'C' : f == 61 ? 'O' : 'G', 1.35F, 0, 0, null);
               chips(s.p(0.5, 1.2, 0), f, 20, 0.6F);
               petals(s.p(0, 1, 0), f, 40, 3.2, Vec3.ZERO, 30);
               CineFX.shock(s.p(0, 0.08, 0), UP, 5, 12, c, c);
               if (f == 61) thorns(s.at, 2.4F, 13, 1.3F, 16, 61, Vec3.ZERO);
            }
         }
         case "execution" -> {
            // only when there is nobody to fight the long version with
            if (t == 2) { storm(b -> s.e.getPosition(b.partial), 20, 3.6, 2.2F, 4, true, f); if (f == 62) spirit(b -> s.e.getPosition(b.partial), s.way, 28, 2.3F); }
            int i = Finale.index(f, t + 1);
            if (i >= 0) {
               boolean last = t + 1 == Finale.end(f);
               swing(s, last ? f == 60 ? 'C' : f == 61 ? 'O' : 'G' : i % 2 == 0 ? 'R' : 'A', last ? 1.7F : 1.1F, 0, 0, null);
               if (last) { petals(s.p(2, 1.2, 0), f, 44, 3, s.way, 30); ground(s, 2, 6); if (f == 60) horizon(s.p(2, 1.2, 0), s.side, 7, 18, 60, 0); }
            }
         }
         default -> {}
      }
   }

   /** a cut that has left the sword */
   private static void travel(Strike.S s, double far, float r, double lean, int life) {
      Vec3 at = s.p(0.8, 1.15, 0), way = s.way, across = s.side.scale(Math.cos(lean)).add(0, Math.sin(lean), 0);
      int c = Jin.color(s.f), f = s.f;
      float power = s.own ? 0.6F : 1;
      CineFX.add(life, (b, t) -> {
         float k = ease(t / life), a = unit((life - t) / 3F) * power, open = ease((t + 1) / 3F);
         Vec3 o = at.add(way.scale(far * k - r * 0.6)), la = null, lb = null, lc = null;
         for (int i = 0; i <= 18; i++) {
            double an = (i / 18.0 - 0.5) * 2.5 * open, w = Math.sin(Math.PI * i / 18) * (f == 60 ? 0.16 : 0.32);
            Vec3 d = way.scale(Math.cos(an)).add(across.scale(Math.sin(an))), p = o.add(d.scale(r)), q = o.add(d.scale(r * (1 - w))), z = o.add(d.scale(r * (1 - w * 3)));
            if (la != null) {
               int deep = f == 60 ? c : f == 61 ? 0x101B33 : INK;
               quad(b, lc, lb, q, z, deep, 0, deep, a * 0.6F, deep, a * 0.6F, deep, 0);
               quad(b, lb, la, p, q, deep, a * 0.9F, f == 62 ? c : MOON, a, f == 62 ? c : MOON, a, deep, a * 0.9F);
               b.ribbon(CineFX.STREAK, la, p, 0.07F, 0.07F, c, a * 0.8F, a * 0.8F);
            }
            la = p; lb = q; lc = z;
         }
      });
   }

   private static void signature(Strike.S s, int t, int c) {
      switch (s.f) {
         case 60 -> {
            if (t == 2) { sigil(s.p(0, 0.065, 0), UP, 60, 9, 1.7F, false); storm(b -> s.e.getPosition(b.partial), 8, 2.4, 1.1F, 3, true, 60); }
            if (t >= 8 && t <= 14) wake(s, t);
            if (t == 9) travel(s, 8, 2.1F, 0.1, 7);
            // the sword goes home, and everything it passed through comes apart
            if (t == 15) for (int i = 0; i < 4; i++) horizon(s.p(1.6 + i * 2.2, 0.8 + 0.25 * i % 2, 0), y(s.side, (i % 2 == 0 ? 1 : -1) * 0.35 * i), 3, 12, 60, i * 0.8F);
            if (t == 17) petals(s.p(4, 1.1, 0), 60, 54, 4.2, s.way.scale(1.2), 34);
         }
         case 61 -> {
            if (t == 1) wall(s.p(1.5, 0, 0), s.way, 12, 5, 2.8F, 61);
            if (t == 11) { travel(s, 7, 2.8F, 0.05, 8); CineFX.shock(s.p(1.4, 1.2, 0), s.way, 3.4F, 9, c, c); furrow(s.p(1, 0.02, 0), s.way, 6, 16, 61, true); }
         }
         default -> {
            if (t == 1) { pool(b -> s.e.getPosition(b.partial), 6.6F, 26, 62); sigil(s.p(0, 0.07, 0), UP, 62, 22, 5, true); }
            if (t == 5) for (LivingEntity v : s.around(6.6)) bind(b -> v.getPosition(b.partial), v.getBbHeight(), s.at, 12, 62);
            if (t == 9) echoes(s, 4, 2.7, 'R', 0.95F, true);
            if (t == 17) thorns(s.at, 5.4F, 19, 2.2F, 13, 62, Vec3.ZERO);
         }
      }
   }

   private static void ultimate(Strike.S s, int t, int c) {
      Function<CineFX.Brush, Vec3> me = b -> s.e.getPosition(b.partial);
      switch (s.f) {
         case 60 -> {
            // the soul of the star: the wind goes in for as long as he breathes in
            if (t == 1) { storm(me, 21, 6, 2.6F, 5, true, 60); sigil(s.p(0, 0.065, 0), UP, 60, 28, 3.4F, false); }
            if (t == 12) star(s.p(0.2, 0, 0), 10, c);
            if (t == 22) { travel(s, 19, 2.6F, 0, 11); horizon(s.p(6, 1.2, 0), s.side, 9, 18, 60, 0.5F); }
            if (t == 27) { star(s.p(3, 0, 0), 12, c); horizon(s.p(9.5, 0.6, 0), s.way, 9.5F, 20, 60, 0); petals(s.p(5, 1.4, 0), 60, 80, 6.5, s.way, 42); }
         }
         case 61 -> {
            if (t == 1) wall(s.p(1.8, 0, 0), s.way, 17, 6.5F, 3.6F, 61);
            if (t == 6) storm(me, 14, 5, 3, 4, true, 61);
            if (t == 20) { thorns(s.at, 2.6F, 13, 1.6F, 10, 61, Vec3.ZERO); CineFX.shock(s.p(0.6, 0.1, 0), UP, 5, 10, c, c); }
            if (t == 22) furrow(s.p(1, 0.02, 0), s.way, 9, 26, 61, true);
            if (t == 28) { for (int i = -1; i <= 1; i++) furrow(s.p(1.5, 0.02, 0), s.way.yRot(i * 0.6F), 8, 30, 61, true); CineFX.cone(s.p(2, 0.6, 0), s.way, 5, s.ink); }
         }
         default -> {
            if (t == 1) sigil(s.p(0, 0.07, 0), UP, 62, 32, 7, true);
            if (t == 9) { pool(me, 9.6F, 30, 62); spirit(me, s.way, 26, 3); CineFX.shock(s.at.add(0, 0.1, 0), UP, 8, 13, c, c); }
            if (t == 13) for (LivingEntity v : s.around(9.4)) bind(b -> v.getPosition(b.partial), v.getBbHeight(), s.at, 16, 62);
            if (t == 20) echoes(s, 6, 2.9, 'R', 1.05F, true);
            if (t == 24) echoes(s, 5, 3.3, 'L', 1.15F, true);
            if (t == 27) { thorns(s.at, 7.4F, 26, 3, 15, 62, Vec3.ZERO); storm(me, 12, 8.4, 2.4F, 5, false, 62); petals(y(s.at, 0.5), 62, 70, 7, Vec3.ZERO, 34); }
         }
      }
   }

   /** a star falls down a well of wind */
   static void star(Vec3 at, int life, int c) {
      CineFX.add(life, (b, t) -> {
         float k = unit((t + 0.5F) / 3F), a = unit((life - t) / 5F);
         Vec3 top = at.add(0, 15, 0), tip = top.lerp(at, k * k);
         Vec3 end = top.lerp(at, Math.max(0, k * k - 0.55));
         Hit.stroke(b, end, tip, 0.86, 0.5F * a, c, a * 0.7F);
         Hit.stroke(b, end, tip, 0.9, 0.22F * a, MOON, a);
         b.board(CineFX.FLARE, tip, 1.8F * a, t * 0.2F, MOON, a);
         for (int i = 0; i < 4; i++) b.disc(CineFX.RING, at.add(0, 0.3 + i * 1.5 * (1 - t / life), 0), UP, (1.1F + 0.5F * i) * ease((t + 1) / 4), 0, c, a * 0.6F);
      });
   }

   // ------------------------------------------------------------------ the grand finisher
   static void art(Cinema.Play p, Script.Ev e, Vec3 actor, Vec3 body, Vec3 at) {
      LivingEntity a = p.actor(), v = p.victim();
      if (a == null || v == null) return;
      int f = p.scene.form(), life = Math.max(1, e.arg()), c = Jin.color(f);
      float w = e.power();
      Strike.S s = new Strike.S();
      s.e = a; s.f = f; s.ink = CineFX.ink(f); s.at = actor; s.aim = v.getId();
      Vec3 to = body.subtract(actor).multiply(1, 0, 1);
      s.way = to.lengthSqr() < 0.04 ? p.ground.dir() : to.normalize();
      s.look = s.way;
      s.side = new Vec3(-s.way.z, 0, s.way.x);
      s.own = a == net.minecraft.client.Minecraft.getInstance().getCameraEntity() && net.minecraft.client.Minecraft.getInstance().options.getCameraType().isFirstPerson();
      Function<CineFX.Brush, Vec3> me = b -> a.getPosition(b.partial), him = b -> v.getPosition(b.partial);
      Vec3 feet = y(body, -v.getBbHeight() * 0.5);
      if (e.cue().startsWith("jin_cut_")) { char k = e.cue().charAt(8); if (k == 'T') needle(s, w); else swing(s, k, w, 0, 0, null); return; }
      switch (e.cue()) {
         case "jin_storm" -> storm(me, life, w, w * 0.55F, 4, true, f);
         case "jin_gale" -> storm(e.at() == null ? him : b -> at, life, w, w * 0.6F, 5, false, f);
         case "jin_petals" -> petals(e.at() == null ? body : at, f, (int)(24 * w), 1.6 * w, s.way.scale(0.8), life);
         case "jin_sigil" -> sigil(y(at, 0.07), UP, f, life, w, f == 62);
         case "jin_horizon" -> horizon(e.at() == null ? body : at, s.side, w, life, f, 0);
         case "jin_lines" -> { for (int i = 0; i < 5; i++) horizon(body.add(CineFX.ball().scale(0.5)), y(s.side.scale(i % 2 == 0 ? 1 : -1), (i - 2) * 0.55), w, life, f, i * 0.7F); }
         case "jin_wall" -> wall(s.p(1.3, 0, 0), s.way, life, w * 1.7F, w, f);
         case "jin_ice" -> furrow(s.p(0.8, 0.02, 0), s.way, w, life, f, true);
         case "jin_thorns" -> thorns(e.at() == null ? feet : at, w, 15, w * 0.62F, life, f, Vec3.ZERO);
         case "jin_pool" -> pool(e.at() == null ? me : b -> at, w, life, f);
         case "jin_spirit" -> spirit(me, s.way, life, w);
         case "jin_bind" -> bind(him, v.getBbHeight(), feet, life, f);
         case "jin_star" -> star(e.at() == null ? feet : at, life, c);
         case "jin_echo" -> echoes(s, (int)w, 2.7, life % 2 == 0 ? 'R' : 'L', 1, true);
         case "jin_travel" -> travel(s, w, 2.4F, f == 61 ? 1.3 : 0.1, life);
         case "jin_wake" -> CineFX.add(life, (b, t) -> {}, () -> { s.at = a.position(); wake(s, (int)(a.level().getGameTime() % 1000)); });
         default -> {}
      }
   }
}
