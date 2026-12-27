package dev.rev.denji;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.rev.denji.CineFX.Brush;
import dev.rev.denji.Strike.S;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Wang Ling as he is seen. Six hands paint here: still air, cinnabar on paper, a line of jade, weight and blood-red light,
 * a sky of burning swords, and broken space. at() follows the body, event() follows what the server says has happened.
 */
final class WangFX {
   private static final Minecraft MC = Minecraft.getInstance();
   static final Vec3 Y = new Vec3(0, 1, 0);
   private static final Vec3 O = Vec3.ZERO;

   private static final RenderType INKED = CineFX.Paints.of("wang_brush", false), PAPER = CineFX.Paints.of("wang_charm", false), VOID = CineFX.Paints.of("wang_void", false), WOOD = CineFX.Paints.of("wang_sword", false),
      HANDS = CineFX.Paints.of("wang_palm", false), DEEP = CineFX.Paints.of("wang_flow", false), GULF = CineFX.Paints.of("wang_rift", false);
   private static final RenderType BRUSH = CineFX.Paints.of("wang_brush", true), DAO = CineFX.Paints.of("wang_dao", true), TAIJI = CineFX.Paints.of("wang_taiji", true), SWORD = CineFX.Paints.of("wang_sword", true),
      FLOW = CineFX.Paints.of("wang_flow", true), GLASS = CineFX.Paints.of("wang_glass", true), RIFT = CineFX.Paints.of("wang_rift", true), PALM = CineFX.Paints.of("wang_palm", true),
      SPIRAL = CineFX.Paints.of("wang_spiral", true), ARCS = CineFX.Paints.of("wang_arcs", true);
   static final RenderType[] DARK = {DEEP, VOID, GULF, INKED, HANDS, PAPER, WOOD}, LIGHT = {FLOW, BRUSH, RIFT, GLASS, SPIRAL, TAIJI, DAO, PALM, ARCS, SWORD};

   /** dark, body, light, core */
   private static final int[][] PAL = {
      {0x16303E, 0x7CC4EE, 0xCDEBFF, 0xFFFFFF}, {0x3A0505, 0xE0281C, 0xFF8A72, 0xFFF3E4}, {0x052A1A, 0x2FE096, 0xA8FFDA, 0xF4FFFA},
      {0x2A0008, 0xF01838, 0xFF6A78, 0xFFECEC}, {0x3A0E02, 0xFF5A24, 0xFFA070, 0xFFF2E8}, {0x120A2C, 0x9A7CFF, 0xDCCBFF, 0xFFFFFF}};

   static int c(int f, int i) { return PAL[Mth.clamp(f - 63, 0, 5)][i]; }
   static IchigoFX.Ink ink(int f) { int[] p = PAL[Mth.clamp(f - 63, 0, 5)]; return new IchigoFX.Ink(p[0], p[1], p[1], p[2], p[1]); }

   private static float sat(float x) { return Math.max(0, Math.min(1, x)); }
   private static float ease(float x) { float q = 1 - sat(x); return 1 - q * q; }
   private static float hash(int i) { return IchigoFX.hash(i * 7919 + 13); }
   private static double r() { return CineFX.r(); }
   private static float rnd() { return CineFX.R.nextFloat(); }
   private static Vec3 perp(Vec3 n) { Vec3 x = Math.abs(n.y) > 0.92 ? new Vec3(1, 0, 0) : n.cross(Y); return x.normalize(); }
   private static Vec3 mid(LivingEntity e, float p) { return e.getPosition(p).add(0, e.getBbHeight() * 0.55, 0); }
   private static LivingEntity who(int id) { return MC.level != null && MC.level.getEntity(id) instanceof LivingEntity l ? l : null; }
   private static boolean own(LivingEntity e) { return e == MC.getCameraEntity() && MC.options.getCameraType().isFirstPerson(); }

   // ================================================================== the brushes
   private static void quad(Brush b, RenderType t, Vec3 p, Vec3 q, Vec3 r, Vec3 s, float u0, float v0, float u1, float v1, int c, float a0, float a1) {
      VertexConsumer o = b.out.getBuffer(t);
      b.v(o, p.x, p.y, p.z, u0, v0, c, a0);
      b.v(o, q.x, q.y, q.z, u1, v0, c, a1);
      b.v(o, r.x, r.y, r.z, u1, v1, c, a1);
      b.v(o, s.x, s.y, s.z, u0, v1, c, a0);
   }

   /** a stroke along an arc: the brush runs from a0 to a1, then the paint thins from where it began */
   static void sweep(Vec3 at, Vec3 x, Vec3 y, double a0, double a1, float r0, float r1, int life, int dark, int glow, int core, float alpha) {
      CineFX.add(life, (b, t) -> {
         float head = ease(t / 2.4F), tail = sat((t - 2) / (life - 2F)), out = alpha * (1 - tail * tail);
         tail *= 0.75F;
         int n = 22;
         for (int layer = 0; layer < 3; layer++) {
            RenderType k = layer == 0 ? INKED : BRUSH;
            int col = layer == 0 ? dark : layer == 1 ? glow : core;
            float in = layer == 2 ? Mth.lerp(0.62F, r0, r1) : layer == 0 ? r0 * 0.94F : r0, ou = r1 * (layer == 0 ? 1.03F : 1) + t * 0.03F, al = out * (layer == 0 ? 0.85F : layer == 1 ? 1 : 0.8F);
            Vec3 lo = null, li = null;
            float lu = 0;
            for (int i = 0; i <= n; i++) {
               float u = tail + (head - tail) * i / n;
               double a = a0 + (a1 - a0) * u;
               // narrow at both ends, like a drawn stroke
               float w = (float)Math.sin(Math.PI * Math.pow(sat(u), 1.35)) * 0.92F + 0.08F;
               Vec3 d = x.scale(Math.cos(a)).add(y.scale(Math.sin(a))), po = at.add(d.scale(ou)), pi = at.add(d.scale(ou - (ou - in) * w));
               if (lo != null && head > tail) quad(b, k, lo, po, pi, li, lu, 0.02F, u, 0.98F, col, al * (0.25F + 0.75F * lu), al * (0.25F + 0.75F * u));
               lo = po; li = pi; lu = u;
            }
         }
      });
   }
   /** from the body: roll turns the plane of the swing, 0 = level, 90 = straight up and down; angles in degrees, 0 = ahead, + = his right */
   private static void arc(S s, double up, double fwd, double roll, double a0, double a1, float r0, float r1, int life, float alpha) {
      double q = Math.toRadians(roll);
      Vec3 y = s.side.scale(Math.cos(q)).add(0, Math.sin(q), 0);
      sweep(s.p(fwd, up, 0), s.way, y, Math.toRadians(a0), Math.toRadians(a1), r0, r1, life, c(s.f, 0), c(s.f, 1), c(s.f, 3), s.own ? alpha * 0.8F : alpha);
   }

   /** a skin of pressed air: seen where it curves away */
   static void sphere(Function<Float, Vec3> at, float from, float to, int life, int col, float alpha, boolean half) {
      CineFX.add(life, (b, t) -> {
         float k = ease(t / life), size = Mth.lerp(k, from, to), a = alpha * (1 - t / life);
         Vec3 m = at.apply(b.partial);
         shell(b, m, size, col, a, half, t * 0.03F);
      });
   }
   private static void shell(Brush b, Vec3 m, float size, int col, float a, boolean half, float flow) {
      if (a < 0.01F || size < 0.05F) return;
      int U = 20, V = half ? 6 : 10;
      Vec3[][] g = new Vec3[V + 1][U + 1];
      float[][] al = new float[V + 1][U + 1];
      for (int j = 0; j <= V; j++) for (int i = 0; i <= U; i++) {
         double la = half ? j * Math.PI / 2 / V : j * Math.PI / V - Math.PI / 2, lo = i * Math.PI * 2 / U;
         Vec3 n = new Vec3(Math.cos(la) * Math.cos(lo), Math.sin(la), Math.cos(la) * Math.sin(lo)), p = m.add(n.scale(size));
         float d = (float)Math.abs(n.dot(p.subtract(b.eye).normalize())), f = 1 - d;
         g[j][i] = p;
         al[j][i] = a * f * f * f * (p.distanceToSqr(b.eye) < 1 ? 0 : 1);
      }
      VertexConsumer o = b.out.getBuffer(FLOW), w = b.out.getBuffer(IchigoFX.Paint.PEN);
      for (int j = 0; j < V; j++) for (int i = 0; i < U; i++) {
         float u0 = i * 4F / U + flow, u1 = (i + 1) * 4F / U + flow, v0 = j * 2F / V - flow * 2, v1 = (j + 1) * 2F / V - flow * 2;
         int[][] q = {{j, i}, {j, i + 1}, {j + 1, i + 1}, {j + 1, i}};
         float[] uu = {u0, u1, u1, u0}, vv = {v0, v0, v1, v1};
         for (int z = 0; z < 4; z++) { Vec3 p = g[q[z][0]][q[z][1]]; b.v(o, p.x, p.y, p.z, uu[z], vv[z], col, al[q[z][0]][q[z][1]]); }
         for (int z = 0; z < 4; z++) { Vec3 p = g[q[z][0]][q[z][1]]; IchigoFX.pt(w, b.m, (float)(p.x - b.eye.x), (float)(p.y - b.eye.y), (float)(p.z - b.eye.z), col, al[q[z][0]][q[z][1]] * 0.42F); }
      }
   }

   /** energy that has a volume: sleeves of flowing light, one inside the other, each with its own wind */
   private static void sleeve(Brush b, Vec3 foot, float w0, float w1, float tall, float flow, int col, float a, boolean deep) {
      if (a < 0.01F) return;
      VertexConsumer o = b.out.getBuffer(deep ? DEEP : FLOW);
      int U = 16, V = 4;
      for (int j = 0; j < V; j++) {
         float k0 = j / (float)V, k1 = (j + 1F) / V;
         for (int i = 0; i < U; i++) {
            for (int z = 0; z < 4; z++) {
               int ii = z == 1 || z == 2 ? i + 1 : i;
               float k = z >= 2 ? k1 : k0, w = Mth.lerp(k, w0, w1) * (1 + 0.10F * Mth.sin(ii * 2.4F * 3.1416F / U * 5 + flow * 9 + k * 5));
               double an = ii * Math.PI * 2 / U + flow * 0.7;
               double x = foot.x + Math.cos(an) * w, y = foot.y + tall * k, q = foot.z + Math.sin(an) * w;
               // the side that faces us is thin, the rim is thick
               double nx = Math.cos(an), nz = Math.sin(an), ex = x - b.eye.x, ez = q - b.eye.z, el = Math.max(0.3, Math.hypot(ex, ez));
               float rim = 1 - (float)Math.abs((nx * ex + nz * ez) / el);
               b.v(o, x, y, q, ii * 3F / U, k * 1.6F + flow, col, a * (0.25F + 0.75F * rim) * (1 - k) * Math.min(1, 0.35F + k * 4));
            }
         }
      }
   }
   static void aura(LivingEntity e, int f, int life, float power) {
      boolean me = own(e);
      CineFX.add(life, (b, t) -> {
         if (e.isRemoved()) return;
         float a = Math.min(1, t / 4) * sat((life - t) / 8) * (me ? 0.28F : 0.8F);
         Vec3 at = e.getPosition(b.partial).add(0, -0.05, 0);
         sleeve(b, at, 0.75F * power, 1.15F * power, 2.5F * power, -t * 0.05F, IchigoFX.mix(c(f, 0), c(f, 1), 0.4F), a * 0.8F, true);
         sleeve(b, at, 0.6F * power, 0.95F * power, 2.7F * power, -t * 0.075F, c(f, 1), a, false);
         sleeve(b, at, 0.45F * power, 0.5F * power, 3.3F * power, -t * 0.11F, c(f, 2), a * 0.7F, false);
         if (!me) b.board(CineFX.GLOW, b.behind(at.add(0, 1, 0), 0.9), 1.5F * power, 0, c(f, 1), a * 0.30F);
      });
   }
   static void column(Vec3 at, float w, float tall, int life, int f, boolean down) {
      CineFX.add(life, (b, t) -> {
         float in = ease(t / 6), a = in * sat((life - t) / 8), s = down ? 1 : -1;
         sleeve(b, at, w * 1.05F, w * 1.05F, tall * in, s * t * 0.09F, IchigoFX.mix(c(f, 0), c(f, 1), 0.45F), a * 0.95F, true);
         sleeve(b, at, w, w * 0.96F, tall * in, s * t * 0.13F, c(f, 1), a, false);
         sleeve(b, at, w * 0.6F, w * 0.6F, tall * in * 0.9F, s * t * 0.2F, c(f, 2), a * 0.7F, false);
      });
   }

   /** a circle written in the air or on the ground */
   static void sign(RenderType t0, Function<Float, Vec3> at, Vec3 n, float size, int life, int col, float alpha, float spin) {
      CineFX.add(life, (b, t) -> {
         float in = ease(t / 5), a = alpha * in * sat((life - t) / 7);
         b.disc(t0, at.apply(b.partial), n, size * (0.55F + 0.45F * in), t * spin, col, a);
      });
   }
   private static void sign(RenderType t0, Vec3 at, Vec3 n, float size, int life, int col, float alpha, float spin) { sign(t0, p -> at, n, size, life, col, alpha, spin); }

   /** lightning that jumps from one point to the other and will not stay the same for two ticks */
   static void arcs(Function<Float, Vec3> from, Function<Float, Vec3> to, float w, int life, int glow, int core) {
      int seed = CineFX.R.nextInt(999);
      CineFX.add(life, (b, t) -> {
         float a = 1 - t / life;
         int fr = (seed + (int)(t * 0.8F)) & 3;
         Vec3 p = from.apply(b.partial), q = to.apply(b.partial), d = q.subtract(p), look = p.add(q).scale(0.5).subtract(b.eye), s = d.cross(look);
         if (s.lengthSqr() < 1e-8) return;
         s = s.normalize();
         for (int i = 0; i < 2; i++) {
            Vec3 h = s.scale(w * (i == 0 ? 1.7 : 0.9));
            float v0 = fr * 0.25F + 0.004F, v1 = v0 + 0.242F;
            quad(b, ARCS, p.add(h), q.add(h), q.subtract(h), p.subtract(h), 0, v0, 1, v1, i == 0 ? glow : core, a, a);
         }
      });
   }
   private static void arcs(Vec3 a, Vec3 b, float w, int life, int f) { arcs(p -> a, p -> b, w, life, c(f, 1), c(f, 3)); }

   /** stones that forget to be heavy */
   static void stones(Vec3 at, float radius, int n, int life, float rise) {
      for (int i = 0; i < CineFX.amount(n); i++) {
         double a = rnd() * 6.283, d = radius * Math.sqrt(0.12 + 0.88 * rnd());
         Vec3 p = CineFX.under(at.add(Math.cos(a) * d, 0.6, Math.sin(a) * d));
         BlockState g = CineFX.ground(p);
         CineFX.Chunk k = CineFX.chunk(g, p.add(0, 0.25, 0), new Vec3(r() * 0.01, 0.02 + rnd() * 0.03, r() * 0.01), 0.10F + rnd() * rnd() * 0.42F, life + CineFX.R.nextInt(10));
         if (k == null) continue;
         k.lift = 0.052F + rise * (0.4F + rnd());
         k.spin *= 0.14F;
         if (i % 2 == 0) CineFX.puff(p.add(0, 0.1, 0), new Vec3(r() * 0.03, 0.03, r() * 0.03), 0.3F, 0.03F, 20, CineFX.dust(g, p), 0.4F);
      }
   }
   /** stones that remember it all at once */
   static void rubble(Vec3 at, float power, int n) {
      BlockState g = CineFX.ground(at);
      for (int i = 0; i < CineFX.amount(n); i++) {
         double a = rnd() * 6.283, o = 0.08 + rnd() * 0.10 * power;
         CineFX.chunk(g, at.add(Math.cos(a) * 0.5 * power, 0.3, Math.sin(a) * 0.5 * power), new Vec3(Math.cos(a) * o, 0.26 + rnd() * 0.11 * power, Math.sin(a) * o), 0.12F + rnd() * rnd() * 0.12F * (2 + power), 36 + CineFX.R.nextInt(24));
      }
   }
   static void dust(Vec3 at, float power, int n) {
      int col = CineFX.dust(CineFX.ground(at), at);
      n = CineFX.amount(n);
      for (int i = 0; i < n; i++) {
         double a = (i + rnd()) * 6.283 / Math.max(1, n), v = (0.10 + 0.10 * rnd()) * Math.sqrt(power) * 1.3;
         CineFX.puff(at.add(Math.cos(a) * power * 0.4, 0.25 + rnd() * 0.4, Math.sin(a) * power * 0.4), new Vec3(Math.cos(a) * v, 0.015 + rnd() * 0.04, Math.sin(a) * v), 0.4F + power * 0.09F, 0.045F + power * 0.007F, 22 + CineFX.R.nextInt(16), col, 0.5F);
      }
   }
   /** cracks that run out over the blocks, black, with his light in them for as long as it lasts */
   static void cracks(Vec3 at, float size, int life, int f, float glow) {
      Vec3 flat = new Vec3(at.x, Mth.floor(at.y + 0.3) + 0.03, at.z);
      List<int[]> cells = new ArrayList<>();
      int[] n = {0};
      float s = Math.min(11, size), turn = rnd() * 6.28F;
      CineFX.survey(cells, flat, s);
      CineFX.add(life, (b, t) -> {
         float k = ease(t / 5), out = sat((life - t) / 20);
         b.drape(GULF, cells, flat, s * k, turn, 0.021F, 0x070506, 0.95F * out);
         b.drape(GULF, cells, flat, s * k * 0.75F, turn + 1.9F, 0.024F, 0x070506, 0.75F * out);
         float g = glow * sat(1 - t / Math.min(life, 34F)) * (0.8F + 0.2F * Mth.sin(t * 0.9F));
         b.drape(RIFT, cells, flat, s * k * 0.97F, turn, 0.034F, c(f, 1), g);
         b.drape(RIFT, cells, flat, s * k * 0.72F, turn + 1.9F, 0.038F, c(f, 2), g * 0.7F);
      }, () -> { n[0]++; if (n[0] == 3 || n[0] == 7 || n[0] == 12) CineFX.survey(cells, flat, s); });
   }
   /** a ring of light that runs over the ground, with a torn edge */
   static void ring(Vec3 at, Vec3 n, float size, int life, int f) {
      float turn = rnd() * 6;
      CineFX.add(life, (b, t) -> {
         float k = ease(t / life), a = 1 - t / life;
         b.disc(CineFX.RING, at, n, size * (0.1F + 0.9F * k), turn, c(f, 3), a * 0.8F);
         b.disc(CineFX.RING, at, n, size * (0.08F + 0.75F * k), -turn, c(f, 1), a);
      });
   }
   private static void needles(Vec3 at, Vec3 way, double wide, float speed, int n, int f, int life) {
      for (int i = 0; i < CineFX.amount(n); i++) CineFX.spark(at.add(CineFX.ball().scale(0.12)), way.scale(speed * (0.5 + rnd())).add(CineFX.ball().scale(wide)), 0.03F + 0.02F * rnd(), 1.8F, life + CineFX.R.nextInt(6), c(f, i % 3 == 0 ? 3 : i % 3 == 1 ? 1 : 2), 0.012F);
   }

   /** a sword from hilt to point, two blades crossed so that it is never a line */
   static void sword(Brush b, Vec3 tail, Vec3 tip, float w, int f, float a) {
      Vec3 d = tip.subtract(tail), x = perp(d.normalize()).scale(w), y = d.normalize().cross(x);
      boolean wood = f == 65;
      for (int i = 0; i < 2; i++) {
         Vec3 h = i == 0 ? x : y;
         // a body that covers the sky behind it, then the light on it: light alone would be white on white by day
         blade(b, WOOD, tail, tip, h.scale(wood ? 1 : 1.15), wood ? 0xA77F52 : 0xE8481C, a);
         blade(b, SWORD, tail, tip, h.scale(wood ? 1.25 : 0.62), wood ? c(f, 1) : c(f, 2), a * (wood ? 0.55F : 0.55F));
      }
      b.ribbon(CineFX.STREAK, tail, tip, w * 1.6F, w * 0.4F, c(f, 1), a * 0.45F, a * 0.45F);
   }
   private static void blade(Brush b, RenderType t, Vec3 tail, Vec3 tip, Vec3 h, int col, float a) {
      VertexConsumer o = b.out.getBuffer(t);
      b.v(o, tail.x - h.x, tail.y - h.y, tail.z - h.z, 0, 1, col, a);
      b.v(o, tail.x + h.x, tail.y + h.y, tail.z + h.z, 1, 1, col, a);
      b.v(o, tip.x + h.x, tip.y + h.y, tip.z + h.z, 1, 0, col, a);
      b.v(o, tip.x - h.x, tip.y - h.y, tip.z - h.z, 0, 0, col, a);
   }
   /** a slip of yellowed paper with red signs, its flat side to n */
   private static void paper(Brush b, Vec3 at, Vec3 n, float size, float turn, float a) {
      Vec3 x = perp(n), y = x.cross(n).normalize();
      if (y.y < 0) { y = y.scale(-1); x = x.scale(-1); }
      double k = Math.cos(turn), s = Math.sin(turn);
      b.plane(PAPER, at, x.scale(k).add(y.scale(s)).scale(size * 0.5), y.scale(k).subtract(x.scale(s)).scale(size), 0xFFFFFF, a);
   }

   /** space that has been cut: black inside, light along the edge */
   static void rift(Vec3 at, Vec3 along, float len, int life, int f, float open) {
      Vec3 d = along.normalize();
      CineFX.add(life, (b, t) -> {
         float in = ease(t / 2), out = sat((life - t) / (life * 0.5F)), w = open * len * 0.16F * in * out;
         Vec3 n = d.cross(at.subtract(b.eye)).normalize(), p = at.subtract(d.scale(len * in)), q = at.add(d.scale(len * in));
         for (int l = 0; l < 3; l++) {
            float k = l == 0 ? 2.6F : l == 1 ? 1.35F : 1;
            Vec3 h = n.scale(w * k + 0.012);
            if (l < 2) { float g = out * (life > 20 ? 0.5F : 0.85F); b.ribbon(CineFX.STREAK, at, p, w * k * 1.5F + 0.03F, 0, c(f, l == 0 ? 1 : 2), g, g * 0.3F); b.ribbon(CineFX.STREAK, at, q, w * k * 1.5F + 0.03F, 0, c(f, l == 0 ? 1 : 2), g, g * 0.3F); }
            else { b.solid(p, at.add(h), q, at.subtract(h), 0x04020A, out); }
         }
      });
   }
   static void glass(Vec3 at, Vec3 n, float size, int life, int f) {
      float turn = rnd() * 6.28F;
      CineFX.add(life, (b, t) -> {
         float in = ease(t / 3), a = sat((life - t) / (life * 0.6F));
         b.disc(VOID, at, n, size * (0.7F + 0.3F * in), turn, 0x08041A, a * 0.75F);
         b.disc(GLASS, at, n, size * (0.7F + 0.35F * in), turn, c(f, 2), a);
         b.disc(GLASS, at, n, size * (0.5F + 0.2F * in), turn + 2, c(f, 1), a * 0.7F);
      });
      for (int i = 0; i < CineFX.amount(10 * size); i++) CineFX.spark(at.add(CineFX.ball().scale(size * 0.5)), CineFX.ball().scale(0.22), 0.05F, 1.2F, 12 + CineFX.R.nextInt(10), c(f, i % 2 == 0 ? 2 : 3), 0.02F);
   }
   private static void ghost(LivingEntity e, int f, int life, float a) { if (!own(e)) CineFX.ghost(e, null, life, GHOST[f - 63], a * 0.7F); }
   /** deep tones: this paint adds light, and over grass a bright one turns yellow or white */
   private static final int[] GHOST = {0x22384A, 0x86140E, 0x0C6A44, 0x86061E, 0x861402, 0x43309A};
   private static void wind(S s, double back, int n) {
      if (s.own) return;
      for (int i = 0; i < CineFX.amount(n); i++) { Vec3 p = s.p(-0.2 - rnd() * back, 0.2 + rnd() * 1.6, r() * 0.55); CineFX.spark(p, s.way.scale(-0.12), 0.035F, 8, 6, c(s.f, i % 2 == 0 ? 2 : 1), 0); }
   }

   // ================================================================== what follows the body
   static void at(S s, String m, int t) {
      if (t < 0 || CineFX.capturing()) return;
      int f = s.f;
      presence(s, m, t);
      if (m.equals("shift")) { rite(s, t); return; }
      if (m.equals("execution")) { finish(s, t); return; }
      if (m.startsWith("dodge")) {
         if (t == 1 || t == 3) ghost(s.e, f, 9, 0.55F);
         if (t == 1 && f != 68) { dust(s.at, 1.1F, 5); if (f == 66) CineFX.shock(s.p(0, 0.9, 0), s.way, 1.3F, 6, c(f, 3), c(f, 1)); }
         if (f == 64 && t == 2 && !s.own) for (int i = 0; i < 5; i++) leaf(s.p(r() * 0.5, 0.5 + rnd() * 1.2, r() * 0.5), CineFX.ball().scale(0.09), 14);
         if (f == 65 && t == 3) wind(s, 1.6, 4);
         if (f == 67 && t == 2 && !s.own) { Vec3 a = s.p(0, 0.9, 0); CineFX.add(10, (b, k) -> { for (int i = -1; i <= 1; i++) { Vec3 q = a.add(s.side.scale(i * 0.4)); sword(b, q.add(0, -0.7, 0), q.add(0, 0.7, 0), 0.14F, 67, (1 - k / 10) * 0.6F); } }); }
         return;
      }
      if (m.equals("guard") || m.equals("parry")) { guard(s, m, t); return; }
      switch (f) {
         case 63 -> calm(s, m, t);
         case 64 -> seals(s, m, t);
         case 65 -> wood(s, m, t);
         case 66 -> loose(s, m, t);
         case 67 -> swords(s, m, t);
         default -> king(s, m, t);
      }
   }

   private static final Map<Integer, Vec3> EYE = new HashMap<>();
   /** the eyes: a line of light that hangs behind when he moves; and in the higher forms what leaks out of him all the time */
   private static void presence(S s, String m, int t) {
      Vec3 look = Vec3.directionFromRotation(0, s.e.yHeadRot), side = new Vec3(-look.z, 0, look.x), eye = s.e.position().add(look.scale(0.2)).add(0, s.e.getBbHeight() * 0.9, 0), was = EYE.put(s.e.getId(), eye);
      if (s.own || was == null || s.f == 63) return;
      double step = was.distanceTo(eye);
      if (step > 0.25 && step < 1.8) for (int i = -1; i <= 1; i += 2) {
         Vec3 p = was.add(side.scale(0.075 * i)), q = eye.add(side.scale(0.075 * i));
         CineFX.add(7, (b, k) -> { float a = 1 - k / 7; b.ribbon(CineFX.STREAK, p, q, 0.045F * a * a, 0.05F * a, c(s.f, 1), a * 0.8F, a); });
      }
      if (s.f == 66 && t % 4 == 0) { Vec3 a = s.p(r() * 0.5, rnd() * 1.6, r() * 0.5); arcs(a, a.add(CineFX.ball().scale(0.7)), 0.14F, 4, 66); }
   }

   private static void leaf(Vec3 at, Vec3 v, int life) {
      Vec3 n = CineFX.ball().normalize();
      float turn = rnd() * 6;
      CineFX.add(life, (b, t) -> paper(b, at.add(v.scale(t)).add(0, -0.004 * t * t, 0), n.add(0, 0, Math.sin(t * 0.4)).normalize(), 0.2F, turn + t * 0.12F, sat((life - t) / 5)));
   }

   private static void guard(S s, String m, int t) {
      int f = s.f;
      Vec3 at = s.p(1.05, s.e.getBbHeight() * 0.7, 0), n = s.way;
      if (m.equals("parry")) {
         if (t != 1) return;
         CineFX.shock(at, n, 1.9F, 7, c(f, 3), c(f, 1));
         needles(at, n, 0.35, 0.3F, 16, f, 8);
         WangLens.ripple(at, 5, 1.0F, 9);
         WangLens.jolt(at, 1.1F);
         switch (f) { case 63 -> sign(TAIJI, at, n, 0.8F, 9, c(f, 2), 0.8F, 0.2F); case 64 -> CineFX.add(10, (b, k) -> paper(b, at, n, 0.8F, 0, 1 - k / 10)); case 68 -> glass(at, n, 1.2F, 12, f); default -> CineFX.slash(at, n, 1.1F, 2, ink(f)); }
         return;
      }
      if (t != 1 && t % 16 != 0) return;
      float a = s.own ? 0.22F : 0.7F;
      Function<Float, Vec3> p = q -> s.e.getPosition(q).add(Vec3.directionFromRotation(0, s.e.getViewYRot(q)).scale(1.0)).add(0, s.e.getBbHeight() * 0.68, 0);
      int life = 10;
      switch (f) {
         case 63 -> sign(TAIJI, p, n, 0.42F, life, c(f, 2), a, 0.08F);
         case 64 -> CineFX.add(life, (b, k) -> { for (int i = -1; i <= 1; i++) paper(b, p.apply(b.partial).add(s.side.scale(i * 0.42)), n, 0.42F, i * 0.12F, a * sat((life - k) / 4)); });
         case 66 -> aura(s.e, f, 16, 0.8F);
         case 68 -> sign(GLASS, p, n, 0.8F, life, c(f, 2), a, 0.01F);
         default -> {}
      }
   }

   /** what the air does before a hard blow: it is drawn in */
   private static void draw(S s, Vec3 at, float power, int life) {
      if (s.own) return;
      int f = s.f, seed = CineFX.R.nextInt(500);
      CineFX.add(life, (b, t) -> {
         for (int i = 0; i < 12; i++) {
            float u = (t / life + hash(i + seed)) % 1, an = i * 2.4F, y = hash(i + seed + 40) * 2 - 1;
            Vec3 d = new Vec3(Mth.cos(an), y, Mth.sin(an)).normalize();
            double q = 2.6 * power * (1 - u * u);
            b.ribbon(CineFX.STREAK, at.add(d.scale(q)), at.add(d.scale(q + 0.5 * power)), 0.03F * power, 0, c(f, i % 3 == 0 ? 3 : 1), u * 0.9F, 0);
         }
      });
   }

   // ------------------------------------------------------------------ 63: still air
   private static void calm(S s, String m, int t) {
      switch (m) {
         case "slash1" -> { if (t == 4) puffRing(s.p(0.9, 1.35, 0.15), s.way, 0.45F); if (t == 7) arc(s, 1.1, 0.2, 0, -50, 8, 0.9F, 1.7F, 6, 0.4F); if (t == 8) puffRing(s.p(1.5, 1.05, 0), s.way, 0.7F); }
         case "slash2" -> { if (t == 3) arc(s, 0.55, 0.1, 4, 80, -40, 0.9F, 1.6F, 7, 0.42F); if (t == 4) puffRing(s.p(1.2, 0.45, 0), s.way, 0.4F); if (t == 7) arc(s, 1.35, 0.1, 24, 95, -45, 1.0F, 1.9F, 9, 0.5F); if (t == 8) puffRing(s.p(1.35, 1.6, 0), s.way, 0.75F); }
         case "slash3" -> { if (t == 5) arc(s, 1.05, 0, 6, 250, 0, 0.9F, 1.8F, 9, 0.42F); if (t == 7) { puffRing(s.p(1.6, 1.15, 0), s.way, 0.95F); WangLens.ripple(s.p(1.5, 1.1, 0), 4, 0.6F, 9); } }
         case "slash4" -> { if (t == 5) puffRing(s.p(0.9, 1.1, 0), s.way, 0.45F); if (t == 8) arc(s, 0.9, 0.2, 90, -70, 85, 1.0F, 1.9F, 10, 0.55F); if (t == 9) puffRing(s.p(1.0, 1.9, 0), Y, 0.7F); }
         case "slash5" -> { if (t == 5) draw(s, s.p(0.9, 1.6, 0.1), 0.6F, 5); }
         case "counter" -> { if (t == 5) draw(s, s.p(0.9, 1.3, 0), 0.7F, 4); }
         case "dash" -> { if (t == 1 || t == 2) ghost(s.e, 63, 12, 0.6F); }
         case "wave" -> { if (t == 3) draw(s, s.p(1, 1.4, 0), 0.9F, 6); if (t == 9) { puffRing(s.p(1.2, 1.4, 0), s.way, 1.1F); WangLens.ripple(s.p(1.4, 1.4, 0), 6, 1.1F, 12); } }
         case "burst" -> { if (t == 10) { Vec3 a = s.at; sphere(p -> a, 0.4F, 7.5F, 22, c(63, 2), 0.75F, true); WangLens.ripple(s.p(0, 1, 0), 14, 0.9F, 24); ring(a.add(0, 0.12, 0), Y, 8, 20, 63); dust(a, 3, 16); } }
         case "smash" -> { if (t == 13) { cracks(s.p(1, 0, 0), 2.4F, 40, 63, 0.35F); dust(s.p(1, 0, 0), 1, 6); CineFX.shock(s.p(0.8, 0.1, 0), Y, 1.6F, 7, 0xFFFFFF, c(63, 1)); } }
         case "signature" -> { if (t == 20) draw(s, s.p(1, 1.4, 0), 0.8F, 3); }
         case "ultimate" -> { if (t == 10) { sign(DAO, s.p(0, 0.06, 0), Y, 2.8F, 26, c(63, 1), 0.45F, 0.05F); stones(s.at, 5, 10, 26, 0.004F); } }
         default -> {}
      }
   }
   /** burning spirit: covers what is behind it instead of adding to it, because added orange over grass is a yellow cloud */
   private static void ember(Vec3 p, Vec3 v, float size, float grow, int life, int color, int to, float alpha) {
      CineFX.puff(p, v, size, grow, life, IchigoFX.mix(color, to, 0.62F), alpha * 0.55F);
      CineFX.puff(p, v.scale(1.15), size * 0.5F, grow * 0.6F, Math.max(4, life * 2 / 3), IchigoFX.mix(color, 0xC81810, 0.55F), alpha * 0.8F);
      CineFX.spark(p, v.scale(1.6).add(0, 0.03, 0), 0.03F, 3, life, color, 0);
   }
   private static void puffRing(Vec3 at, Vec3 n, float size) {
      CineFX.shock(at, n, size, 7, 0xFFFFFF, c(63, 1));
      for (int i = 0; i < CineFX.amount(5 * size + 3); i++) CineFX.puff(at, perp(n).scale(r() * 0.1 * size).add(n.scale(0.08 + rnd() * 0.12)).add(0, r() * 0.1 * size, 0), 0.16F * size, 0.04F, 9, 0xF4FAFF, 0.4F);
   }

   // ------------------------------------------------------------------ 64: cinnabar
   private static void seals(S s, String m, int t) {
      switch (m) {
         case "slash1" -> { if (t == 3) arc(s, 1.3, 0.1, 18, -60, 40, 0.9F, 1.6F, 8, 0.8F); if (t == 7) { arc(s, 1.3, 0.1, -14, 75, -45, 1.0F, 1.8F, 10, 0.95F); } if (t == 8) CineFX.shock(s.p(1.2, 1.3, 0), s.way, 0.9F, 7, c(64, 3), c(64, 1)); }
         case "slash2" -> { if (t == 3) arc(s, 0.55, 0.2, -4, -85, 45, 0.9F, 1.8F, 9, 0.8F); if (t == 7) arc(s, 1.35, 0.1, 8, 85, -30, 0.7F, 1.6F, 9, 1); }
         case "slash3" -> { if (t == 6) arc(s, 1.3, 0, 0, -200, 160, 1.0F, 1.9F, 12, 0.8F); }
         case "slash4" -> { if (t == 5) CineFX.shock(s.p(0.9, 1.1, 0), s.way, 0.6F, 6, c(64, 3), c(64, 1)); if (t == 8) { arc(s, 0.9, 0.3, 90, -70, 85, 1.1F, 2.2F, 12, 1); sign(TAIJI, s.p(1.4, 1.9, 0), s.way, 0.7F, 12, c(64, 1), 0.9F, 0.12F); } }
         case "slash5" -> { if (t == 9) { CineFX.shock(s.p(0.7, 1.3, 0), s.way, 1.6F, 8, c(64, 3), c(64, 1)); WangLens.ripple(s.p(0.7, 1.3, 0), 7, 0.8F, 12); } }
         case "counter" -> { if (t == 7) arc(s, 1.2, 0.2, 40, 90, -90, 1.2F, 2.6F, 11, 1); }
         case "wave" -> { if (t == 3) { Function<Float, Vec3> p = q -> s.e.getPosition(q).add(Vec3.directionFromRotation(0, s.e.getViewYRot(q)).scale(1.1)).add(0, 1.35, 0); sign(DAO, p, s.way, 0.95F, 10, c(64, 1), 1, 0.1F); } }
         case "burst" -> { if (t == 6) cracks(s.at, 3, 40, 64, 0.8F); }
         case "smash" -> { if (t == 4) arc(s, 1.6, 0.1, 80, 100, -40, 1.1F, 2.0F, 10, 0.8F); }
         case "lunge" -> { if (t == 2 || t == 4) ghost(s.e, 64, 8, 0.5F); if (t == 6) { Vec3 a = s.p(1.3, 1.2, 0.2); for (int i = 0; i < 3; i++) arcs(a, a.add(s.way.scale(1.5)).add(CineFX.ball().scale(1)), 0.3F, 7, 64); CineFX.shock(a, s.way, 2, 8, c(64, 3), c(64, 1)); } }
         case "flurry" -> { if (t == 21) CineFX.shock(s.p(0.6, 1.3, 0), s.way, 1.3F, 7, c(64, 3), c(64, 1)); }
         case "signature" -> { if (t == 3) arc(s, 1.3, 0.1, 90, 80, -60, 1.0F, 1.6F, 9, 0.8F); }
         case "ultimate" -> { if (t == 6) { sign(DAO, s.p(0, 0.06, 0), Y, 3.2F, 30, c(64, 1), 0.85F, 0.035F); stones(s.at, 5, 8, 28, 0.004F); } }
         default -> {}
      }
   }

   // ------------------------------------------------------------------ 65: jade
   private static void jade(S s, double up, double roll, double a0, double a1, float r, int life) {
      double q = Math.toRadians(roll);
      Vec3 y = s.side.scale(Math.cos(q)).add(0, Math.sin(q), 0), at = s.p(0.3, up, 0);
      sweep(at, s.way, y, Math.toRadians(a0), Math.toRadians(a1), r * 0.66F, r, life, 0x04150E, c(65, 1), 0xFFFFFF, s.own ? 0.75F : 1);
      // the wooden blade itself, seen three times over
      if (!s.own) CineFX.add(6, (b, t) -> { for (int i = 0; i < 3; i++) { double a = Math.toRadians(Mth.lerp(0.35 + i * 0.3, a0, a1)); Vec3 d = s.way.scale(Math.cos(a)).add(y.scale(Math.sin(a))); sword(b, at.add(d.scale(0.5)), at.add(d.scale(r * 0.98)), 0.10F, 65, 0.42F * (1 - t / 6) * (i + 1) / 3F); } });
   }
   private static void wood(S s, String m, int t) {
      switch (m) {
         case "slash1" -> { if (t == 3) jade(s, 1.2, 14, 88, -88, 3.0F, 9); }
         case "slash2" -> { if (t == 3) jade(s, 1.2, -24, -92, 86, 3.1F, 9); if (t == 8) CineFX.shock(s.p(1.5, 1.05, 0), s.way, 1.0F, 7, 0xFFFFFF, c(65, 1)); }
         case "slash3" -> { if (t == 4) wind(s, 1, 4); }
         case "slash5" -> { if (t == 8) jade(s, 1.3, 78, 100, -70, 3.4F, 10); }
         case "counter" -> { if (t == 6) { draw(s, s.p(0, 1, 0), 0.8F, 3); ghost(s.e, 65, 12, 0.6F); } }
         case "dash" -> { if (t == 2) { draw(s, s.p(-0.2, 0.9, -0.3), 0.9F, 3); ghost(s.e, 65, 14, 0.6F); } }
         case "wave" -> { if (t == 8) jade(s, 1.1, 8, 95, -95, 3.3F, 9); }
         case "cross" -> { if (t == 6) jade(s, 1.3, 48, 95, -85, 3.4F, 11); if (t == 12) jade(s, 1.3, -48, -95, 85, 3.4F, 11); }
         case "burst" -> { if (t == 8) { ring(s.p(0, 1, 0), Y, 3.4F, 12, 65); jade(s, 1.1, 0, -180, 170, 2.8F, 12); } }
         case "smash" -> { if (t == 12) jade(s, 1.5, 90, 115, -65, 3.8F, 11); }
         case "lunge" -> { if (t >= 3 && t <= 6) wind(s, 2.2, 5); }
         case "flurry" -> { int i = t == 3 ? 0 : t == 6 ? 1 : t == 9 ? 2 : t == 12 ? 3 : t == 18 ? 4 : -1; if (i >= 0) { double[] roll = {20, -30, 62, -66, 86}; boolean h = i % 2 == 0; jade(s, 1.25, roll[i], h ? 90 : -90, h ? -85 : 85, i == 4 ? 3.8F : 2.9F, i == 4 ? 11 : 7); } }
         case "ultimate" -> { if (t == 4) { aura(s.e, 65, 30, 1.0F); sign(DAO, s.p(0, 0.06, 0), Y, 2.4F, 30, c(65, 1), 0.55F, 0.04F); } }
         default -> {}
      }
   }

   // ------------------------------------------------------------------ 66: weight
   private static void fist(S s, Vec3 at, Vec3 way, float k) {
      CineFX.shock(at, way, 1.5F * k, 7, c(66, 3), c(66, 1));
      sphere(p -> at, 0.2F, 1.5F * k, 6, c(66, 2), 0.7F, false);
      needles(at, way, 0.28 * k, 0.55F * k, (int)(14 * k), 66, 7);
      for (int i = 0; i < 2; i++) arcs(at, at.add(way.scale(1.2 * k)).add(CineFX.ball().scale(0.9 * k)), 0.24F * k, 5, 66);
      for (int i = 0; i < CineFX.amount(5 * k); i++) ember(at.add(CineFX.ball().scale(0.2)), way.scale(0.12 + rnd() * 0.2).add(CineFX.ball().scale(0.05)), 0.32F * k, 0.03F, 9, c(66, 1), c(66, 0), 0.8F);
   }
   private static void loose(S s, String m, int t) {
      switch (m) {
         case "slash1" -> { if (t == 4) fist(s, s.p(1.3, 1.4, -0.15), s.way, 0.5F); if (t == 8) { fist(s, s.p(1.65, 1.35, 0.12), s.way, 0.95F); wind(s, 1.2, 3); } }
         case "slash2" -> { if (t == 3) arc(s, 0.5, 0.1, 4, 85, -30, 0.8F, 1.7F, 7, 0.8F); if (t == 4) fist(s, s.p(1.25, 0.5, 0), s.way, 0.5F); if (t == 7) arc(s, 1.35, 0.1, 5, -85, 40, 0.7F, 1.8F, 8, 0.8F); if (t == 8) fist(s, s.p(1.4, 1.4, 0), s.side.scale(1).add(s.way).normalize(), 0.9F); }
         case "slash3" -> { if (t == 4) arc(s, 1.4, 0, 2, -220, 10, 0.7F, 1.7F, 8, 0.7F); if (t == 5) fist(s, s.p(1.3, 1.45, 0), s.way, 0.6F); if (t == 9) { arc(s, 1.35, 0, -16, -200, 40, 1.3F, 2.6F, 11, 1); wind(s, 1, 3); } if (t == 10) { fist(s, s.p(1.5, 1.55, 0), s.way, 1.1F); WangLens.ripple(s.p(1, 1.3, 0), 8, 0.9F, 12); dust(s.at, 2, 10); } }
         case "slash4" -> { if (t == 5) fist(s, s.p(0.95, 1.05, 0), s.way, 0.6F); if (t == 8) arc(s, 0.9, 0.5, 90, -75, 95, 0.9F, 2.4F, 11, 1); if (t == 9) fist(s, s.p(1.2, 1.95, 0), Y, 0.95F); }
         case "slash5" -> { if (t == 3) draw(s, s.p(0.2, 2.3, 0), 0.9F, 5); if (t == 8) arc(s, 1.5, 0.2, 90, 110, -50, 1.0F, 2.7F, 10, 1); }
         case "counter" -> { if (t == 7) fist(s, s.p(1.7, 1.3, 0), s.way, 1.4F); }
         case "dash" -> { if (t <= 5) { ghost(s.e, 66, 8, 0.6F); wind(s, 2.5, 6); if (t % 2 == 1) CineFX.shock(s.p(0.3, 1, 0), s.way, 1.6F, 7, c(66, 3), c(66, 1)); } if (t == 1) { rubble(s.at, 1, 5); cracks(s.at, 1.8F, 30, 66, 0.7F); } }
         case "wave" -> { if (t == 4) draw(s, s.p(0.6, 1.4, 0), 1.2F, 5); if (t == 9) { CineFX.cone(s.p(1.2, 1.3, 0), s.way, 3.2F, ink(66)); WangLens.ripple(s.p(1.6, 1.3, 0), 10, 1.6F, 12); WangLens.jolt(s.at, 1.3F); } }
         case "cross" -> { if (t == 7) fist(s, s.p(1.2, 1.1, 0), Y.add(s.way).normalize(), 1); if (t == 12) arc(s, 1.6, 0.2, 70, 95, -60, 0.8F, 2.1F, 9, 0.9F); if (t == 13) fist(s, s.p(1.4, 1.3, 0), s.way.add(0, -0.4, 0).normalize(), 1.2F); }
         case "burst" -> { if (t == 3) aura(s.e, 66, 24, 1.1F); }
         case "smash" -> { if (t == 4) { aura(s.e, 66, 14, 1); } if (t == 12) arc(s, 1.4, 0.4, 90, 120, -55, 1.1F, 3.2F, 11, 1); if (t == 13) WangLens.jolt(s.p(2, 0, 0), 2.1F); }
         case "lunge" -> { if (t == 3) ghost(s.e, 66, 9, 0.6F); if (t == 6) fist(s, s.p(1.6, 1.35, 0.1), s.way, 1.5F); }
         case "flurry" -> { if (t == 4 || t == 7 || t == 10 || t == 13 || t == 16) { boolean h = t % 2 == 0; fist(s, s.p(1.45, 1.1 + 0.12 * (t % 5), h ? 0.25 : -0.25), s.way, 0.75F); } if (t == 19) fist(s, s.p(1.6, 1.3, 0), s.way, 1.5F); }
         case "signature" -> {
            if (t == 4) aura(s.e, 66, 18, 1);
            if (t == 10) arc(s, 0.8, 0.5, 90, -85, 100, 1.0F, 3.0F, 13, 1);
            if (t >= 10 && t <= 15) for (int i = 0; i < CineFX.amount(6); i++) { double a = t * 1.1 + i; ember(s.p(0.7, 0.4 + (t - 10) * 0.45, 0).add(Math.cos(a) * 0.5, rnd() * 0.4, Math.sin(a) * 0.5), new Vec3(r() * 0.04, 0.24, r() * 0.04), 0.5F, 0.04F, 14, IchigoFX.mix(c(66, 2), c(66, 1), rnd()), c(66, 0), 0.9F); }
         }
         case "ultimate" -> { if (t == 3) aura(s.e, 66, 38, 1.2F); if (t == 34) { WangLens.jolt(s.at, 3); } }
         default -> {}
      }
   }

   // ------------------------------------------------------------------ 67: a hundred edges
   private static void fan(S s, double up, double roll, double a0, double a1, float r, int life, int n) {
      double q = Math.toRadians(roll);
      Vec3 y = s.side.scale(Math.cos(q)).add(0, Math.sin(q), 0), at = s.p(0.2, up, 0);
      sweep(at, s.way, y, Math.toRadians(a0), Math.toRadians(a1), r * 0.62F, r, life, c(67, 0), c(67, 1), c(67, 3), s.own ? 0.7F : 1);
      CineFX.add(life + 2, (b, t) -> {
         // swords that follow the hand, one after the other
         for (int i = 0; i < n; i++) {
            float k = ease((t - i * 0.45F) / 3), a = sat((life + 2 - t) / 5) * (t > i * 0.45F ? 0.85F : 0);
            double an = Math.toRadians(Mth.lerp(k, a0, a1 + (a0 - a1) * i * 0.11));
            Vec3 d = s.way.scale(Math.cos(an)).add(y.scale(Math.sin(an)));
            sword(b, at.add(d.scale(r * 0.55)), at.add(d.scale(r * 1.12)), 0.11F, 67, a);
         }
      });
   }
   private static void swords(S s, String m, int t) {
      switch (m) {
         case "slash1" -> { if (t == 3) fan(s, 1.2, 12, 90, -88, 3.1F, 9, 3); }
         case "slash2" -> { if (t == 3) fan(s, 1.2, -20, -90, 88, 3.1F, 9, 3); if (t == 8) CineFX.shock(s.p(1.5, 1.05, 0), s.way, 1.1F, 7, c(67, 3), c(67, 1)); }
         case "slash3" -> { if (t == 6) { fan(s, 1.1, 5, -230, 130, 3.4F, 12, 6); } }
         case "slash4" -> { if (t == 4) fan(s, 0.9, 88, -80, 100, 3.0F, 11, 4); }
         case "slash5" -> { if (t == 8) fan(s, 1.4, 70, 110, -60, 3.5F, 10, 4); }
         case "counter" -> { if (t == 6) fan(s, 1.2, 30, 100, -100, 3.8F, 11, 5); }
         case "wave" -> { if (t == 8) fan(s, 1.1, 0, 95, -95, 3.4F, 9, 2); if (t == 5) aura(s.e, 67, 14, 0.9F); }
         case "lunge" -> { if (t >= 3 && t <= 7) { ghost(s.e, 67, 7, 0.5F); wind(s, 2.5, 6); } }
         case "flurry" -> { if (t == 4) { WangLens.rim(0.45F, 16); ghost(s.e, 67, 16, 0.6F); } if (t == 21) CineFX.shock(s.p(1, 1.2, 0), s.way, 2, 8, c(67, 3), c(67, 1)); }
         case "ultimate" -> { if (t == 5) { aura(s.e, 67, 34, 1.1F); sign(DAO, s.p(0, 0.06, 0), Y, 3, 34, c(67, 1), 0.7F, 0.05F); } }
         case "signature" -> { if (t == 11) CineFX.shock(s.p(0.4, 1.5, 0), s.way, 2.2F, 8, c(67, 3), c(67, 1)); }
         default -> {}
      }
   }

   // ------------------------------------------------------------------ 68: space
   private static void king(S s, String m, int t) {
      switch (m) {
         case "slash1", "slash2" -> { if (t == 1) draw(s, s.p(0.8, 1.4, 0), 0.6F, 3); if (t == 8) { Vec3 a = s.p(1.5, m.equals("slash1") ? 1.35 : 1.1, 0); CineFX.shock(a, s.way, 1.4F, 8, c(68, 3), c(68, 1)); glass(a, s.way, 0.8F, 9, 68); WangLens.ripple(a, 5, 0.7F, 9); } }
         case "slash3" -> { if (t == 6) arc(s, 1.3, 0.2, 0, -80, 85, 1.6F, 2.7F, 12, 0.6F); }
         case "counter" -> { if (t == 2) draw(s, s.p(0.8, 1.3, 0), 0.8F, 5); if (t == 7) { Vec3 a = s.p(1.3, 1.3, 0); sign(DAO, a, s.way, 1.7F, 16, c(68, 1), 1, 0.02F); glass(a, s.way, 1.5F, 15, 68); rift(s.p(2.2, 1.2, 0), s.side.add(0, 0.5, 0), 3, 20, 68, 0.6F); WangLens.ripple(a, 7, 1.1F, 12); WangLens.jolt(a, 0.9F); } }
         case "dash" -> { if (t == 2 && !s.own) glass(s.p(0, 1, 0), s.way, 1.4F, 14, 68); }
         case "wave" -> { if (t == 4) draw(s, s.p(1, 1.4, 0), 1, 5); }
         case "smash" -> { if (t == 3) sign(DAO, s.p(0, 0.06, 0), Y, 2.4F, 18, c(68, 1), 0.8F, 0.06F); }
         case "signature" -> { if (t == 1) { Function<Float, Vec3> p = q -> s.e.getPosition(q).add(0, 1.1, 0); sign(DAO, p, s.way, 1.9F, 22, c(68, 2), s.own ? 0.4F : 0.9F, -0.35F); sign(TAIJI, p, s.way, 0.9F, 22, 0xFFFFFF, s.own ? 0.3F : 0.8F, -0.5F); } }
         case "ultimate" -> { if (t == 2) { aura(s.e, 68, 20, 1.1F); draw(s, s.p(0, 1.4, 0), 1.6F, 11); sign(DAO, s.p(0, 0.06, 0), Y, 5, 60, c(68, 1), 0.9F, 0.03F); } }
         default -> {}
      }
   }

   // ================================================================== the seal gives way
   private static void rite(S s, int t) {
      int f = s.aim < 63 || s.aim > 68 ? s.f : s.aim, at = Wang.REVEAL[f - 63];
      LivingEntity e = s.e;
      Vec3 here = s.at;
      float k = t / (float)at;
      if (t == 1) {
         aura(e, f, at + 16, f == 63 ? 0.7F : 0.9F + (f - 63) * 0.06F);
         if (f >= 66) CineFX.dusk(f == 68 ? 0.62F : 0.46F, at + 18, IchigoFX.mix(0x000000, c(f, 0), 0.8F));
         else if (f != 63) CineFX.dusk(0.26F, at + 8, IchigoFX.mix(0x000000, c(f, 0), 0.6F));
         WangLens.rim(0.55F, at + 6);
         if (f != 63) WangLens.tint(c(f, 2), 0.35F, at + 10);
      }
      // the eyes light up before anything else does
      if (t == 4 && !s.own) CineFX.add(at + 8, (b, q) -> {
         Vec3 look = Vec3.directionFromRotation(e.getViewXRot(b.partial), Mth.rotLerp(b.partial, e.yHeadRotO, e.yHeadRot)), sd = new Vec3(-look.z, 0, look.x).normalize(), eye = e.getPosition(b.partial).add(look.scale(0.27)).add(0, e.getBbHeight() * 0.895, 0);
         float a = ease(q / 8) * sat((at + 8 - q) / 6);
         for (int i = -1; i <= 1; i += 2) { Vec3 p = eye.add(sd.scale(i * 0.085)); b.board(CineFX.GLOW, p, 0.085F * a, 0, c(f, 3), a); b.board(CineFX.FLARE, p, 0.36F * a, 0.0F, c(f, 1), a * 0.8F); }
      });
      if (t < at) {
         // it cracks: on the ground, in the air around him, wider each time
         if (t % 6 == 3 && f != 63) { cracks(here, 1.6F + 3.2F * k, 40, f, 0.9F); WangLens.ripple(here.add(0, 1, 0), 4 + 6 * k, 0.45F + 0.5F * k, 14); WangLens.jolt(here, 0.35F + 0.7F * k); }
         if (t % 4 == 0) stones(here, 2.2F + 4 * k, f == 63 ? 2 : 4 + (f - 63), at - t + 14, 0.003F + 0.003F * k);
         if (t % 5 == 0 && f != 63) ring(here.add(0, 0.1, 0), Y, 3 + 4 * k, 12, f);
      }
      Function<Float, Vec3> body = p -> e.getPosition(p).add(0, 1.1, 0);
      switch (f) {
         case 63 -> { if (t == 3) { sign(DAO, body, s.way, 2.4F, 24, c(63, 1), 0.55F, 0.10F); sign(TAIJI, p -> here.add(0, 0.07, 0), Y, 2.0F, 28, c(63, 1), 0.4F, 0.09F); } if (t < at && t % 2 == 0) draw(s, body.apply(1F), 0.9F, 6); }
         case 64 -> {
            if (t == 2 && !s.own) CineFX.add(at, (b, q) -> { // the slips that held him, tearing one by one
               for (int i = 0; i < 8; i++) { float gone = sat((q - 8 - i * 2.6F) / 7); double a = i * 0.785 + q * 0.03; Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a)); paper(b, body.apply(b.partial).add(d.scale(0.8 + gone * 2.6)).add(0, Math.sin(i * 2.2) * 0.5 + gone * 0.9, 0), d, 0.42F, gone * 5, 1 - gone); } });
            if (t % 5 == 0 && t < at) for (int i = 0; i < 2; i++) { Vec3 a = here.add(r() * 0.6, rnd() * 1.8, r() * 0.6); arcs(a, a.add(CineFX.ball().scale(1.8)), 0.3F, 6, 64); }
         }
         case 65 -> {
            if (t == 5) CineFX.add(at - 3, (b, q) -> { // the sword comes from the sky to his hand
               float u = ease(q / (at - 6F)); Vec3 p = here.add(s.side.scale(0.7)).add(s.way.scale(0.5)).add(0, 11 * (1 - u) + 1.0, 0); sword(b, p.add(0, 1.3, 0), p.add(0, -1.1, 0), 0.24F, 65, sat(q / 5)); b.ribbon(CineFX.STREAK, p.add(0, 1, 0), p.add(0, 5, 0), 0.25F, 0, c(65, 1), 0.7F, 0); });
            if (t < at && t % 3 == 0) for (int i = 0; i < 3; i++) { double a = rnd() * 6.28; CineFX.spark(here.add(Math.cos(a) * 2, 0.1, Math.sin(a) * 2), new Vec3(-Math.cos(a) * 0.09, 0.26, -Math.sin(a) * 0.09), 0.05F, 2, 14, c(65, 1), 0); }
         }
         case 66 -> { if (t % 3 == 0 && t < at) for (int i = 0; i < 2; i++) { double a = rnd() * 6.28, d = 1 + 3 * k; Vec3 p = CineFX.under(here.add(Math.cos(a) * d, 0.5, Math.sin(a) * d)); arcs(p, here.add(0, 0.5 + rnd() * 1.4, 0), 0.42F, 6, 66); } if (t == 10 || t == 20) { sphere(p -> here, 1, 5 + t * 0.12F, 12, c(66, 1), 0.7F, true); } }
         case 67 -> {
            if (t == 4) CineFX.add(at + 14, (b, q) -> { // swords rise out of the earth round him and turn towards the sky
               for (int i = 0; i < 16; i++) { float u = ease((q - i * 0.9F) / 10), out = sat((at + 14 - q) / 8); double a = i * 0.3927 + q * 0.05 * u; Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a)), p = here.add(d.scale(2.1 + (i % 2) * 0.9)).add(0, -1.7 + u * (2.4 + (i % 2) * 0.5), 0); sword(b, p.add(0, -0.7, 0), p.add(d.scale(0.12)).add(0, 0.8, 0), 0.15F, 67, u * out); } });
         }
         default -> {
            if (t == 3) { Vec3 up = here.add(0, 17, 0); sign(DAO, up, Y, 17, 62, c(68, 1), 1, 0.012F); sign(DAO, up.add(0, 1.4, 0), Y, 10, 60, c(68, 2), 0.9F, -0.02F); sign(TAIJI, up.add(0, 2.4, 0), Y, 5, 58, 0xFFFFFF, 0.8F, 0.03F); }
            if (t == 12 || t == 20 || t == 28) glass(here.add(r() * 2.6, 1.6 + rnd() * 1.4, r() * 2.6), CineFX.ball().normalize(), 1.6F, 30, 68);
            if (t == 16) WangLens.shatter(here.add(0, 1.2, 0), 0.5F, at - 16);
            if (t == 6) WangLens.gray(0.6F, at - 6);
         }
      }
      if (t != at) return;
      // and there he is
      int far = f == 63 ? 5 : 7 + (f - 63);
      Vec3 heart = here.add(0, 1.1, 0);
      sphere(p -> here, 0.5F, far, 16, c(f, 2), f == 63 ? 0.6F : 1, true);
      ring(here.add(0, 0.12, 0), Y, far * 1.15F, 18, f);
      dust(here, f == 63 ? 1.5F : 3.2F, f == 63 ? 8 : 26);
      WangLens.ripple(heart, far * 1.6F, f == 63 ? 0.7F : 1.7F, 20);
      WangLens.jolt(here, f == 63 ? 0.6F : 1.6F + (f - 63) * 0.25F);
      if (f == 63) return;
      WangLens.ink(heart, c(f, 1), 2);
      cracks(here, 4.5F + (f - 63) * 0.7F, 90, f, 1);
      rubble(here, 2.5F, 14);
      column(here, 1.1F + (f - 63) * 0.12F, 15, 26, f, false);
      if (f == 64) { for (int i = 0; i < 12; i++) leaf(heart, CineFX.ball().normalize().scale(0.22), 26); sign(DAO, here.add(0, 0.09, 0), Y, 5, 44, c(64, 1), 1, 0.03F); }
      if (f == 65) { jadeCross(heart, s.way); sign(DAO, here.add(0, 0.09, 0), Y, 4.4F, 40, c(65, 1), 0.8F, 0.03F); }
      if (f == 66) for (int i = 0; i < 9; i++) { double a = i * 0.7; arcs(heart, here.add(Math.cos(a) * 6, 0.2 + rnd() * 3, Math.sin(a) * 6), 0.7F, 9, 66); }
      if (f == 67) CineFX.add(20, (b, q) -> { for (int i = 0; i < 16; i++) { double a = i * 0.3927; Vec3 d = new Vec3(Math.cos(a), 0.35, Math.sin(a)).normalize(), p = heart.add(d.scale(1 + ease(q / 14) * 9)); sword(b, p, p.add(d.scale(1.6)), 0.15F, 67, 1 - q / 20); } });
      if (f == 68) { glass(heart, s.way, 5, 26, 68); WangLens.shatter(heart, 1, 6); }
   }
   private static void jadeCross(Vec3 at, Vec3 way) { rift(at, perp(way).add(0, 0.7, 0), 5, 14, 65, 0.35F); rift(at, perp(way).add(0, -0.7, 0), 5, 14, 65, 0.35F); }

   // ================================================================== Ç, as far as the body itself is concerned
   private static void finish(S s, int t) {
      int f = s.f;
      if (t == 1) { WangLens.rim(0.5F, Wang.FINISH[f - 63] - 12); WangLens.lines(s.p(1, 1, 0), 0.35F, 5); aura(s.e, f, f == 63 ? 10 : 30, 1); }
      switch (f) {
         case 63 -> { if (t == 14 || t == 13 || t == 35) ghost(s.e, 63, 10, 0.6F); if (t == 31) { CineFX.dusk(0.3F, 26, 0x0A1622); } if (t == 37) sign(TAIJI, p -> s.e.getPosition(p).add(0, 2.6, 0), Y, 3.4F, 14, c(63, 2), 0.8F, 0.1F); }
         case 64 -> { if (t < 36 && t % 4 == 2) arc(s, 1.3, 0.1, t % 8 == 2 ? 50 : -50, 90, -80, 1.0F, 1.8F, 9, 0.9F); }
         case 65 -> { if (t == 14) draw(s, s.p(-0.2, 0.9, 0), 1.2F, 11); }
         case 66 -> {
            if (t == 6 || t == 30) fist(s, s.p(1.4, 1.3, 0), s.way, 1.1F);
            if (t == 11 || t == 34) fist(s, s.p(1.2, 1.0, 0), s.way.add(0, 0.5, 0).normalize(), 1.2F);
            if (t == 16 || t == 38) fist(s, s.p(1.3, 1.4, 0), s.way, 1.3F);
            if (t == 21) arc(s, 0.9, 0.5, 90, -85, 100, 1.0F, 3.2F, 13, 1);
            if (t == 22) fist(s, s.p(1.2, 2, 0), Y, 1.7F);
            if (t == 45) arc(s, 1.8, 0.2, 90, 110, -60, 1.0F, 3.0F, 11, 1);
            if (t == 50) aura(s.e, 66, 30, 1.4F);
         }
         case 67 -> { if (t == 5) fan(s, 1.2, 15, 95, -90, 3.4F, 10, 4); if (t == 13) fan(s, 0.9, 88, -80, 100, 3.4F, 12, 6); if (t == 26) aura(s.e, 67, 60, 1.1F); }
         default -> { if (t == 4) draw(s, s.p(0.6, 1.5, 0), 1.2F, 3); }
      }
   }

   // ================================================================== what the server says has happened
   private static final Map<Integer, Integer> ORBITS = new HashMap<>();
   private static int stopSeen = -1;

   static void event(Denji.Impact e) {
      if (CineFX.capturing()) return;
      LivingEntity a = who(e.actor()), v = who(e.target());
      if (e.power() == Wang.THAW || e.power() == Wang.FREEZE || e.power() == Wang.SLOW) time(e, a, v);
      Vec3 at = e.position(), d = e.direction();
      if (MC.gameRenderer.getMainCamera().getPosition().distanceToSqr(at) > 128 * 128) return;
      Client.View view = Client.VIEWS.get(e.actor());
      int f = view != null && Wang.is(view.form()) ? view.form() : 68, n = e.seed();
      Vec3 way = d.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : d.normalize();
      switch (e.power()) {
         case Wang.OUT -> gone(at, f, a);
         case Wang.IN -> { came(at, f, a); if (f != 63 && f != 68) trail(at.subtract(d), at, f); }
         case Wang.FLICK -> flick(at, way, f, n);
         case Wang.TRAIL -> { if ((n & 0x100) != 0) boomerang(a, d, n & 255); else if ((n & 0x200) != 0) ride(a, n & 255); else flung(v, d, f, n); }
         case Wang.WALL -> { CineFX.shock(at, way, 3.2F, 9, 0xFFFFFF, c(f, 1)); dust(at, 2, 12); rubble(at, 1.6F, 9); WangLens.ripple(at, 7, 1.1F, 10); WangLens.jolt(at, 1.5F); needles(at, way.scale(-1), 0.4, 0.3F, 12, f, 10); }
         case Wang.CRASH -> crash(at, n / 10F, f);
         case Wang.CHARM -> { if (v != null) stuck(v, n); }
         case Wang.BLAST -> blast(v == null || f != 64 || n >= 12 ? at.add(0, v == null ? 0.4 : 0, 0) : mid(v, 1), n, f);
         case Wang.BOLT -> bolt(at, d, n & 255, n >> 8, a);
         case Wang.END -> end(at, way, n & 15, (n & 16) != 0);
         case Wang.FIELD -> field(at, (float)d.x, n & 0xFFF, n >> 12);
         case Wang.SWORD -> { if (v != null) seek(at, v, n & 255, n >> 8); }
         case Wang.MARK -> { if (v != null) marked(v, f, n); }
         case Wang.ERUPT -> erupt(at, d, n, f, v);
         case Wang.LINK -> { LivingEntity o = who(n & 0x3FFFFFFF); if (v != null && o != null) link(v, o, (n & 0x40000000) != 0); }
         case Wang.LINE -> line(at, d, n, f);
         case Wang.PALM -> palm(at, way, n & 255, (n >> 8 & 255) / 10F, (n >> 16) == 0 ? 63 : n >> 16);
         case Wang.STOP -> stop(at, way, n);
         case Wang.REFLECT -> { CineFX.shock(at, way, 1.1F, 7, 0xFFFFFF, c(f, 1)); sign(f == 64 ? DAO : TAIJI, at, way, 0.9F, 9, c(f, 2), 0.9F, 0.2F); needles(at, way, 0.15, 0.6F, 9, f, 8); WangLens.ripple(at, 3, 0.7F, 8); }
         case Wang.HOLD -> { if (v != null) held(v, f, n); }
         case Wang.RIFT -> cut(at, d, n >> 8, n & 255, v);
         case Wang.STORED -> { if (v != null) { float turn = n * 0.7F; Function<Float, Vec3> p = q -> mid(v, q); CineFX.shock(p.apply(1F), CineFX.ball(), 0.9F, 8, 0xFFFFFF, c(f, 1)); sign(GLASS, p, new Vec3(Math.cos(turn), 0.4, Math.sin(turn)), 0.5F + 0.09F * Math.min(8, n), 34, c(f, 2), 0.7F, 0); } }
         case Wang.HOLE -> hole(at, n);
         case Wang.COLUMN -> columnAt(at, (float)d.length(), n >> 8, n & 255);
         case Wang.PORTAL -> portal(at, way, n);
         case Wang.HALT -> halt(at, (float)d.x, n);
         case Wang.RESUME -> resume(at, (float)d.x, n == 1);
         case Wang.REWIND -> rewind(a, v, at, d, n);
         case Wang.STAMP -> stamp(at, n & 255, (n >> 8) / 10F);
         case Wang.CAGE -> cage(v, at, n);
         case Wang.SKY -> sky(at, n >> 8, n & 255);
         case Wang.ORBIT -> { if (a != null) orbit(a, n & 255, n >> 8); }
         case Wang.HUNT -> { if (v != null) burn(v, f, n); }
         case Wang.INK -> { if ((n & 0x100) != 0) { WangLens.gray(1, n & 255); WangLens.rim(0.9F, n & 255); } else crackRun(at, d, n == 1, f); }
         case Wang.SHIELD -> shield(at, way, n, a);
         case Wang.CHAIN -> { if (v != null) chains(v, n, 6); }
         case Wang.TILT -> { if (a != null) { ghost(a, 63, 12, 0.6F); CineFX.add(8, (b, t) -> b.ribbon(CineFX.STREAK, at.add(way.scale(1.6)), at.subtract(way.scale(1.8)), 0.05F, 0, 0xFFFFFF, 1 - t / 8, 0)); WangLens.ripple(at, 3, 0.5F, 8); } }
         case Wang.TWIN -> twin(a, v, at, way, n);
         case Wang.GIANT -> giant(at, way, n >> 8, n & 255, v);
         case Wang.RIVER -> { if ((n >> 8) == 1) river(at, v, d); else rush(at, d, n >> 8, n & 255); }
         case Wang.SHATTER -> { WangLens.shatter(at, 1, n + 4); for (int i = 0; i < 7; i++) { Vec3 p = at.add(r() * 7, r() * 3, r() * 7); glass(p, CineFX.ball().normalize(), 2 + rnd() * 3, n + 12, 68); } }
         case Wang.DAO -> three(at, n);
         case Wang.SHOVE -> { CineFX.shock(at, way, n == 3 ? 2.6F : 1.9F, 8, c(f, 3), c(f, 1)); sphere(p -> at, 0.2F, n == 1 ? 2.2F : 1.7F, 8, c(f, 2), 0.85F, false); CineFX.cone(at, way, 1.6F, ink(f)); needles(at, way, 0.3, 0.7F, 16, f, 8); WangLens.ripple(at, 5, n >= 2 ? 1.2F : 0.9F, 10); WangLens.jolt(at, n >= 2 ? 1.5F : 1); if (f == 66) for (int i = 0; i < 3; i++) arcs(at, at.add(way.scale(2.4)).add(CineFX.ball().scale(1.4)), 0.4F, 7, 66); if (n == 3) WangLens.ink(at, c(f, 1), 1); }
         default -> {}
      }
   }

   /** an ordinary blow of his that landed: no blood and no yellow star, the thing it was struck with */
   static void struck(Denji.Impact e, int f) {
      Vec3 at = e.position(), way = e.direction();
      int p = e.power();
      float k = p >= 3 ? 1.35F : p == 2 ? 1 : 0.72F;
      Vec3 look = at.subtract(MC.gameRenderer.getMainCamera().getPosition());
      switch (f) {
         case 63 -> { CineFX.shock(at, way, 0.9F * k, 7, 0xFFFFFF, c(63, 1)); CineFX.flash(at, 0.22F * k, ink(63), 3); }
         case 64 -> { CineFX.add(8, (b, t) -> b.board(CineFX.FLARE, at, k * (0.5F + 0.05F * t), 0.6F, c(64, 2), 1 - t / 8)); for (int i = 0; i < 2 + 2 * k; i++) leaf(at, CineFX.ball().scale(0.12), 9); needles(at, way, 0.25, 0.2F, 7, 64, 7); }
         case 65 -> { CineFX.slash(at, look, 0.9F * k, p >= 3 ? 2 : 1, ink(65)); needles(at, way, 0.18, 0.25F, 7, 65, 8); }
         case 66 -> { CineFX.shock(at, way, 1.2F * k, 7, c(66, 3), c(66, 1)); needles(at, way, 0.4, 0.3F, (int)(12 * k), 66, 7); arcs(at, at.add(CineFX.ball().scale(1.1 * k)), 0.25F, 5, 66); }
         case 67 -> { CineFX.slash(at, look, 0.8F * k, 2, ink(67)); needles(at, way, 0.3, 0.2F, 11, 67, 10); }
         default -> { glass(at, look.normalize(), 0.55F * k, 10, 68); }
      }
      WangLens.jolt(at, 0.42F * k);
      if (p >= 3) { WangLens.ripple(at, 4, 0.8F, 9); WangLens.lines(at, 0.5F, 3); }
   }

   // ------------------------------------------------------------------ time
   private static void time(Denji.Impact e, LivingEntity a, LivingEntity v) {
      long now = MC.level.getGameTime();
      int id = e.target(), n = e.seed();
      if (e.power() == Wang.THAW) {
         Wang.STILL.remove(id);
         if (v == null) return;
         Vec3 m = mid(v, 1);
         CineFX.shock(m, Y, 1.6F, 8, 0xFFFFFF, c(68, 1));
         if (n > 1) { glass(m, m.subtract(MC.gameRenderer.getMainCamera().getPosition()).normalize(), 0.9F + 0.16F * Math.min(10, n), 16, 68); CineFX.slash(m, m.subtract(MC.gameRenderer.getMainCamera().getPosition()), 1.2F + 0.12F * Math.min(10, n), Math.min(6, n), ink(68)); WangLens.jolt(m, 1.2F); WangLens.ripple(m, 6, 1.1F, 10); }
         return;
      }
      if (e.power() == Wang.SLOW) {
         Wang.LAZY.put(id, now + n);
         if (v != null) { Function<Float, Vec3> p = q -> v.getPosition(q).add(0, 0.06, 0); sign(TAIJI, p, Y, 0.8F + v.getBbWidth() * 0.4F, n, c(68, 1), 0.6F, 0.02F); }
         return;
      }
      Wang.STILL.put(id, now + n);
      if (v == null) return;
      // held in the moment: the outline of him, and the sign under his feet that does not turn
      CineFX.add(n, (b, t) -> {
         if (v.isRemoved() || Wang.STILL.getOrDefault(id, 0L) <= MC.level.getGameTime()) return;
         float in = ease(t / 4);
         Vec3 foot = v.getPosition(b.partial).add(0, 0.05, 0);
         b.disc(DAO, foot, Y, (1.0F + v.getBbWidth() * 0.7F) * in, 0.4F, c(68, 1), 0.9F);
         if (v != MC.getCameraEntity()) { b.board(DAO, b.behind(mid(v, b.partial), 0.5), v.getBbHeight() * 0.85F * (1.5F - 0.5F * in), id * 1.3F, c(68, 1), 0.8F * in); b.board(GLASS, b.behind(mid(v, b.partial), 0.4), v.getBbHeight() * 0.62F, id * 1.3F, c(68, 1), 0.5F * in); }
      });
   }
   private static void halt(Vec3 at, float range, int n) {
      sphere(p -> at.add(0, 1, 0), 0.6F, range, 16, c(68, 2), 1, false);
      WangLens.ripple(at.add(0, 1, 0), range, 2.2F, 18);
      WangLens.jolt(at, 1.4F);
      Vec3 me = MC.gameRenderer.getMainCamera().getPosition();
      if (me.distanceTo(at) < range + 6) { WangLens.gray(1, n); WangLens.ink(at.add(0, 1, 0), c(68, 1), 1); }
      stones(at, Math.min(13, range * 0.55F), 22, n + 6, 0.0016F);
      sign(DAO, at.add(0, 0.08, 0), Y, 9, n, c(68, 1), 0.8F, 0.004F);
      Vec3 up = at.add(0, 13, 0);
      sign(DAO, up, Y, 13, n, c(68, 1), 0.7F, 0.006F);
      sign(TAIJI, up.add(0, 0.6, 0), Y, 6, n, 0xFFFFFF, 0.6F, -0.008F);
      // motes that hang where they were
      for (int i = 0; i < CineFX.amount(40); i++) { Vec3 p = at.add(r() * 9, rnd() * 5, r() * 9); float z = 0.03F + 0.05F * rnd(); CineFX.add(n, (b, t) -> b.board(CineFX.GLOW, p, z, 0, 0xFFFFFF, ease(t / 6) * sat((n - t) / 4) * 0.7F)); }
   }
   private static void resume(Vec3 at, float range, boolean end) {
      WangLens.thaw();
      sphere(p -> at.add(0, 1, 0), range, 0.5F, 7, c(68, 2), 1, false);
      WangLens.ripple(at.add(0, 1, 0), range, end ? 3 : 2, 16);
      WangLens.jolt(at, end ? 3.4F : 1.6F);
      ring(at.add(0, 0.2, 0), Y, range * 0.8F, 18, 68);
      if (end) { WangLens.ink(at, c(68, 1), 3); CineFX.dusk(0, 1, 0); }
   }
   private static void rewind(LivingEntity a, LivingEntity v, Vec3 at, Vec3 d, int n) {
      if (n > 0 && a != null) {
         WangLens.gray(0.75F, 9);
         WangLens.ripple(at.add(0, 1, 0), 9, 1.6F, 14);
         ghost(a, 68, 22, 0.8F);
         Vec3 m = at.add(0, 1.1, 0);
         CineFX.add(14, (b, t) -> { float k = 1 - t / 14; for (int i = 0; i < 3; i++) b.disc(DAO, m, new Vec3(Math.sin(i * 2.1 + t * 0.1), 0.4, Math.cos(i * 2.1 + t * 0.1)), (3.2F - i * 0.6F) * (0.3F + k), -t * (0.25F + i * 0.1F), c(68, 1 + i % 2), k); });
         return;
      }
      if (v != null && d.lengthSqr() > 0.1) { Vec3 p = at.add(0, v.getBbHeight() * 0.5, 0), q = p.add(d); CineFX.add(14, (b, t) -> { float u = ease(t / 9); b.ribbon(CineFX.STREAK, p.lerp(q, u), p, 0.4F, 0.05F, c(68, 1), 1 - t / 14, 0); b.ribbon(CineFX.STREAK, p.lerp(q, u), p, 0.14F, 0, 0xFFFFFF, 1 - t / 14, 0); }); ghost(v, 68, 14, 0.6F); }
   }

   // ------------------------------------------------------------------ coming and going
   private static void gone(Vec3 at, int f, LivingEntity a) {
      Vec3 m = at.add(0, 1, 0);
      if (a != null) ghost(a, f, f == 63 ? 14 : 10, 0.7F);
      switch (f) {
         case 63 -> { CineFX.shock(at.add(0, 0.1, 0), Y, 1.3F, 8, 0xFFFFFF, c(63, 1)); dust(at, 0.7F, 5); }
         case 64 -> { for (int i = 0; i < 9; i++) leaf(m.add(CineFX.ball().scale(0.5)), CineFX.ball().scale(0.1), 18); sign(TAIJI, at.add(0, 0.07, 0), Y, 1.1F, 14, c(64, 1), 0.9F, 0.2F); }
         case 65 -> { needles(m, Y, 0.2, 0.2F, 10, 65, 9); CineFX.shock(m, Y, 1.4F, 7, 0xFFFFFF, c(65, 1)); }
         case 68 -> glass(m, CineFX.ball().multiply(1, 0.3, 1).normalize(), 1.5F, 16, 68);
         default -> { CineFX.shock(m, Y, 2, 8, c(f, 3), c(f, 1)); needles(m, Y, 0.3, 0.2F, 14, f, 9); }
      }
   }
   private static void came(Vec3 at, int f, LivingEntity a) {
      Vec3 m = at.add(0, 1, 0);
      if (f == 68) { glass(m, CineFX.ball().multiply(1, 0.3, 1).normalize(), 1.2F, 12, 68); WangLens.ripple(m, 5, 1, 10); }
      else { CineFX.shock(at.add(0, 0.12, 0), Y, f == 63 ? 1.1F : 2, 8, 0xFFFFFF, c(f, 1)); if (f == 66) { cracks(at, 1.6F, 24, 66, 0.7F); WangLens.ripple(m, 5, 0.9F, 9); } }
   }
   private static void trail(Vec3 p0, Vec3 q0, int f) {
      Vec3 p = p0.add(0, 1.1, 0), q = q0.add(0, 1.1, 0);
      if (p.distanceTo(q) > 40) return;
      CineFX.add(9, (b, t) -> { float a = 1 - t / 9; b.ribbon(CineFX.STREAK, p.lerp(q, sat(t / 9)), q, 0.05F, 0.45F * a, c(f, 1), 0, a); b.ribbon(CineFX.STREAK, p.lerp(q, sat(t / 9)), q, 0.01F, 0.14F * a, c(f, 3), 0, a); });
   }
   private static void rush(Vec3 at, Vec3 d, int f, int n) {
      Vec3 q = at.add(d);
      for (int i = 0; i < 3; i++) arcs(at, q, 0.5F + 0.3F * i, n + i * 2, f);
      CineFX.add(n + 3, (b, t) -> { float a = 1 - t / (n + 3); b.ribbon(CineFX.STREAK, at, q, 0.1F, 0.8F * a, c(f, 1), a * 0.4F, a); if (f == 67) { Vec3 w = d.normalize(); for (int i = -2; i <= 2; i++) { Vec3 o = perp(w).scale(i * 0.4); sword(b, q.add(o).subtract(w.scale(1.2)), q.add(o).add(w.scale(1.6 - Math.abs(i) * 0.4)), 0.13F, 67, a); } } });
      WangLens.ripple(q, 6, 1, 10);
   }

   /** he flies: the air closes behind him with a clap, again and again */
   private static void flung(LivingEntity v, Vec3 d, int f, int n) {
      if (v == null) return;
      Vec3 way = d.normalize();
      int[] k = {0};
      Vec3[] last = {mid(v, 1)};
      WangLens.jolt(last[0], 1.2F);
      CineFX.add(n + 2, (b, t) -> {
         if (v.isRemoved()) return;
         Vec3 m = mid(v, b.partial);
         float a = sat((n + 2 - t) / 4) * Math.min(1, t / 2);
         for (int i = 0; i < 9; i++) { double an = i * 0.698 + t * 0.12; Vec3 x = perp(way), y = way.cross(x), o = x.scale(Math.cos(an)).add(y.scale(Math.sin(an))).scale(v.getBbHeight() * (0.32 + 0.1 * hash(i))); b.ribbon(CineFX.STREAK, m.add(o), m.add(o.scale(0.5)).subtract(way.scale(2.5 + 3 * hash(i + 9))), 0.05F, 0, c(f, i % 3 == 0 ? 3 : 1), a * 0.8F, 0); }
         // the bow wave in front of him
         for (int i = 0; i < 3; i++) b.disc(CineFX.RING, m.add(way.scale(0.7 - i * 0.55)), way, v.getBbHeight() * (0.38F + i * 0.26F), 0, i == 0 ? 0xFFFFFF : c(f, 1), a * (0.85F - i * 0.22F));
      }, () -> {
         if (v.isRemoved() || ++k[0] >= n) return;
         Vec3 m = mid(v, 1);
         if (k[0] % 3 == 1) CineFX.shock(m, way, 2.0F, 9, 0xFFFFFF, c(f, 1));
         Vec3 g = CineFX.under(m);
         if (m.y - g.y < 2.4 && m.y - g.y > 0.01) { dust(g, 0.9F, 3); if (k[0] % 2 == 0) rubble(g, 0.8F, 2); }
      });
   }

   private static void flick(Vec3 at, Vec3 way, int f, int n) {
      float k = n == 0 ? 0.6F : n == 4 ? 0.8F : 1 + 0.35F * n;
      Vec3 back = at.subtract(way.scale(0.5));
      // a point of light first, then the ring, then the wind
      CineFX.add(4, (b, t) -> { b.board(CineFX.FLARE, back, 0.9F * k * (1 - t / 4), 0.4F, 0xFFFFFF, 1); b.board(CineFX.GLOW, back, 0.4F * k, 0, c(f, 2), 1 - t / 4); });
      for (int i = 0; i < (n >= 2 ? 4 : 2); i++) { int j = i; CineFX.add(8 + i * 2, (b, t) -> { float q = ease(t / (8 + j * 2F)); b.disc(CineFX.RING, back.add(way.scale(j * 1.1 * q)), way, k * (0.4F + 1.5F * q) * (1 - j * 0.14F), 0, j == 0 ? 0xFFFFFF : c(f, 1), 1 - t / (8 + j * 2F)); }); }
      needles(at, way, 0.16 * k, 0.6F * k, (int)(8 * k), f, 7);
      WangLens.ripple(back, 4 + 3 * k, 0.6F + 0.5F * k, 10);
      WangLens.jolt(at, 0.6F * k);
      if (n >= 2 && n < 4) { sphere(p -> back, 0.2F, 2.6F * k, 9, c(f, 2), 0.9F, false); WangLens.lines(at, 0.7F, 4); }
      if (n == 3) WangLens.ink(at, c(f, 1), 2);
   }

   private static void crash(Vec3 at, float r, int f) {
      float s = Math.max(1, r);
      Vec3 g = at.add(0, 0.12, 0);
      cracks(at, s * 1.9F, (int)(40 + 6 * s), f, f == 63 ? 0.45F : 1);
      ring(g, Y, s * 2.6F, 12 + (int)s, f);
      CineFX.shock(g.add(0, 0.3, 0), Y, s * 1.9F, 9 + (int)s, 0xFFFFFF, c(f, 1));
      dust(at, s, (int)(9 + s * 5));
      rubble(at, s, (int)(4 + s * 3.4));
      WangLens.ripple(at.add(0, 0.6, 0), s * 3.4F, Math.min(2.6F, 0.5F + s * 0.28F), 12 + (int)s);
      WangLens.jolt(at, Math.min(4.2F, 0.7F + s * 0.42F));
      if (s < 2.4F) return;
      sphere(p -> at, 0.4F, s * 2.2F, 12 + (int)s, c(f, 2), 0.9F, true);
      if (s < 4.5F) return;
      // the great ones: earth stands up as a wall, falls back, and stones hang a while over the hole
      column(at, s * 0.5F, s * 3.2F, 20, f, false);
      WangLens.ink(at.add(0, 1, 0), c(f, 1), 2);
      int col = CineFX.dust(CineFX.ground(at), at);
      for (int i = 0; i < CineFX.amount(30); i++) { double a = rnd() * 6.283, d = s * (0.35 + 0.5 * rnd()); CineFX.puff(at.add(Math.cos(a) * d, 0.3, Math.sin(a) * d), new Vec3(Math.cos(a) * 0.08, 0.25 + rnd() * 0.45, Math.sin(a) * 0.08), 0.9F + s * 0.08F, 0.08F, 40 + CineFX.R.nextInt(24), CineFX.dim(col, 0.85F + 0.2F * rnd()), 0.62F); }
      stones(at, s * 1.2F, 18, 60, 0.0022F);
      for (int i = 1; i <= 2; i++) { int w = i * 4; int[] k = {0}; CineFX.add(w + 1, (b, t) -> {}, () -> { if (++k[0] == w) { ring(g, Y, s * (2.6F + w * 0.25F), 16, f); WangLens.ripple(at, s * 4, 0.9F, 16); dust(at, s * 1.4F, 16); } }); }
   }

   private static void crackRun(Vec3 at, Vec3 d, boolean open, int f) {
      double far = d.length();
      Vec3 w = d.normalize(), side = perp(w);
      int life = 46;
      List<Vec3> p = new ArrayList<>();
      for (int i = 0; i <= far * 1.4; i++) p.add(CineFX.under(at.add(w.scale(i / 1.4)).add(side.scale((hash(i * 3 + (int)at.x) - 0.5) * (open ? 1.1 : 0.6))).add(0, 1.2, 0)).add(0, 0.05, 0));
      CineFX.add(life, (b, t) -> {
         int n = Math.min(p.size() - 1, (int)(t * 2.8F) + 1);
         float out = sat((life - t) / 14), g = sat(1 - t / 26);
         for (int i = 0; i < n; i++) {
            Vec3 a = p.get(i), q = p.get(i + 1), h = side.scale((open ? 0.42 : 0.13) * (0.6 + 0.8 * hash(i)));
            b.solid(a.subtract(h), a.add(h), q.add(h.scale(0.8)), q.subtract(h.scale(0.8)), 0x050304, 0.92F * out);
            b.plane(CineFX.STREAK, a.lerp(q, 0.5).add(0, 0.02, 0), h.scale(2.6), q.subtract(a).scale(0.55), c(f, 1), g * (open ? 1 : 0.7F));
         }
      });
      int[] k = {0};
      CineFX.add((int)(far / 2) + 1, (b, t) -> {}, () -> { Vec3 q = p.get(Math.min(p.size() - 1, ++k[0] * 3)); dust(q, open ? 1.6F : 0.8F, 5); rubble(q, open ? 1.6F : 0.8F, open ? 5 : 2); if (open) for (int i = 0; i < CineFX.amount(3); i++) ember(q.add(r() * 0.4, 0, r() * 0.4), new Vec3(0, 0.16 + rnd() * 0.2, 0), 0.5F, 0.03F, 14, c(f, 1), c(f, 0), 0.85F); });
   }
   private static void erupt(Vec3 at, Vec3 d, int n, int f, LivingEntity v) {
      if (n == 3) { float r = (float)d.x; ring(at.add(0, 0.15, 0), Y, r * 1.15F, 14, f); sphere(p -> at, 0.6F, r, 13, c(f, 1), 0.85F, true); for (int i = 0; i < 5; i++) { double a = i * 1.257 + r; arcs(at.add(0, 0.2, 0), at.add(Math.cos(a) * r, 0.3 + rnd(), Math.sin(a) * r), 0.5F, 7, f); } return; }
      if (n >= 4) { // a sword out of the ground
         Vec3 g = CineFX.under(at.add(0, 0.5, 0));
         CineFX.add(16, (b, t) -> { float u = ease(t / 4), out = sat((16 - t) / 6); int c0 = n == 4 ? 1 : 3; for (int i = 0; i < c0; i++) { double a = i * 2.09; Vec3 q = g.add(Math.cos(a) * (c0 == 1 ? 0 : 0.55), -2 + u * 3.2, Math.sin(a) * (c0 == 1 ? 0 : 0.55)); sword(b, q.add(0, -1, 0), q.add(0, 1.4, 0), 0.24F, f, out); } });
         cracks(g, 1.7F, 26, f, 0.9F); dust(g, 1, 6); rubble(g, 1, 4); ring(g.add(0, 0.1, 0), Y, 2, 9, f); WangLens.jolt(g, 0.8F);
         return;
      }
      dust(at, n == 2 ? 1.6F : 1.3F, 9);
      rubble(at, 2, 8);
      cracks(at, 2.2F, 40, f, n == 1 ? 1 : 0.4F);
      CineFX.shock(at.add(0, 0.2, 0), Y, 2.6F, 9, 0xFFFFFF, c(f, 1));
      column(at, 0.7F, 5, 12, f, false);
      WangLens.jolt(at, 1.1F);
      WangLens.ripple(at.add(0, 0.8, 0), 5, 0.9F, 10);
   }

   private static void stop(Vec3 at, Vec3 way, int n) {
      // the whole force of the blow spreads out behind the fingertip, and nothing else moves
      sign(TAIJI, at, way, 1.15F, 14, c(63, 2), 1, 0.14F);
      sign(DAO, at.add(way.scale(0.05)), way, 1.9F, 12, c(63, 1), 0.6F, -0.08F);
      CineFX.shock(at, way, 3.2F, 10, 0xFFFFFF, c(63, 1));
      CineFX.shock(at, way, 1.4F, 6, 0xFFFFFF, 0xFFFFFF);
      Vec3 x = perp(way), y = way.cross(x);
      for (int i = 0; i < CineFX.amount(18); i++) { double a = i * 0.35; Vec3 o = x.scale(Math.cos(a)).add(y.scale(Math.sin(a))); CineFX.spark(at.add(o.scale(0.2)), o.scale(0.5 + 0.3 * rnd()), 0.03F, 3, 8, i % 2 == 0 ? 0xFFFFFF : c(63, 1), 0); }
      WangLens.ripple(at, 8, 1.6F, 14);
      WangLens.jolt(at, 1.3F);
      if (n == 0) WangLens.ink(at, c(63, 1), 2);
   }
   private static void shield(Vec3 at, Vec3 way, int n, LivingEntity a) {
      if (n == 63) { if (a != null && !own(a)) { Vec3 q = at; CineFX.add(17, (b, t) -> { b.board(CineFX.GLOW, q, 0.12F + 0.02F * Mth.sin(t), 0, 0xFFFFFF, 0.9F * sat((17 - t) / 3)); b.disc(CineFX.RING, q, way, 0.25F + 0.5F * ((t * 0.12F) % 1), 0, c(63, 1), 0.7F * (1 - (t * 0.12F) % 1)); }); } return; }
      if (n == 1 || n == 64) {
         Vec3 x = perp(way);
         CineFX.add(16, (b, t) -> { float out = sat((16 - t) / 8); for (int i = -2; i <= 2; i++) for (int j = 0; j < 2; j++) paper(b, at.add(x.scale(i * 0.52)).add(0, (n == 1 ? 0.7 : -0.35) + j * 0.9, 0).add(way.scale(0.02 * t)), way, 0.44F, 0, ease((t + 1 - Math.abs(i) * 0.6F) / 2) * out); });
         sign(DAO, at.add(0, n == 1 ? 1.2 : 0, 0), way, 1.9F, 14, c(64, 1), 1, 0.1F);
         CineFX.shock(at.add(0, n == 1 ? 1.2 : 0, 0), way, 2.6F, 9, c(64, 3), c(64, 1));
         WangLens.ripple(at, 6, 1.2F, 11);
         WangLens.jolt(at, 1.1F);
         return;
      }
      CineFX.shock(at, way, 1.6F, 7, 0xFFFFFF, c(n, 1));
      needles(at, way, 0.4, 0.25F, 18, n, 9);
      CineFX.slash(at, way, 1.2F, 2, ink(n));
      WangLens.ripple(at, 5, 0.9F, 9);
      WangLens.jolt(at, 0.9F);
   }

   // ------------------------------------------------------------------ paper
   private static final Map<Integer, Integer> SLIPS = new HashMap<>();
   private static void stuck(LivingEntity v, int n) {
      int id = v.getId();
      boolean fresh = !SLIPS.containsKey(id);
      SLIPS.put(id, n);
      CineFX.shock(mid(v, 1), CineFX.ball(), 0.8F, 6, c(64, 3), c(64, 1));
      if (!fresh) return;
      int[] age = {0};
      slips(v, id, age);
   }
   private static void slips(LivingEntity v, int id, int[] age) {
      CineFX.add(200, (b, t) -> {
         Integer n = SLIPS.get(id);
         if (n == null || v.isRemoved() || !v.isAlive()) return;
         float w = v.getBbWidth() * 0.56F + 0.06F, yaw = Mth.rotLerp(b.partial, v.yBodyRotO, v.yBodyRot) * 0.01745F;
         for (int i = 0; i < n; i++) { double a = yaw + i * 2.4; Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a)); paper(b, v.getPosition(b.partial).add(d.scale(w)).add(0, v.getBbHeight() * (0.32 + 0.5 * hash(i + 3)), 0), d, 0.24F, (hash(i) - 0.5F) * 0.9F, 1); if ((t + i * 3) % 12 < 4) b.board(CineFX.GLOW, v.getPosition(b.partial).add(d.scale(w + 0.03)).add(0, v.getBbHeight() * (0.32 + 0.5 * hash(i + 3)), 0), 0.17F, 0, c(64, 1), 0.7F); }
      }, () -> { if (++age[0] % 200 == 199) { if (SLIPS.containsKey(id) && v.isAlive() && !v.isRemoved() && age[0] < 1200) slips(v, id, age); else SLIPS.remove(id); } });
   }
   private static void blast(Vec3 at, int n, int f) {
      LivingEntity near = null;
      float k = 0.8F + n * 0.14F;
      if (f == 64) for (LivingEntity l : MC.level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(1.6))) SLIPS.remove(l.getId());
      if (n >= 12) {
         // everything falls in first, and only then out
         WangLens.hole(at, 1.4F, 7);
         WangLens.ink(at, c(f, 1), 3);
         sphere(p -> at, 7, 0.3F, 5, c(f, 1), 1, false);
         int[] w = {0};
         CineFX.add(6, (b, t) -> b.board(CineFX.GLOW, at, 2.4F * (1 - t / 6), 0, 0xFFFFFF, 1), () -> { if (++w[0] == 4) { seal(at, 5, f); sphere(p -> at, 0.5F, n * 0.45F, 14, c(f, 2), 1, false); CineFX.shock(at, Y, n * 0.6F, 15, 0xFFFFFF, c(f, 1)); needles(at, Y, 0.9, 0.3F, 40, f, 16); for (int i = 0; i < 26; i++) leaf(at, CineFX.ball().normalize().scale(0.2 + 0.3 * rnd()), 30); WangLens.ripple(at, n * 0.8F, 2.4F, 18); WangLens.jolt(at, 3); } });
         return;
      }
      seal(at, k, f);
      sphere(p -> at, 0.2F, 1.5F * k, 8, c(f, 2), 0.9F, false);
      CineFX.shock(at, CineFX.ball(), 2 * k, 8, c(f, 3), c(f, 1));
      needles(at, O, 0.45 * k, 0, (int)(12 * k), f, 9);
      if (f == 64) for (int i = 0; i < 5; i++) leaf(at, CineFX.ball().scale(0.24), 13);
      WangLens.ripple(at, 3.5F * k, 0.7F * k, 9);
      WangLens.jolt(at, 0.7F * k);
   }
   /** the sign itself bursts, not a ball of fire */
   private static void seal(Vec3 at, float k, int f) {
      float turn = rnd() * 6;
      CineFX.add(11, (b, t) -> { float u = ease(t / 11), a = 1 - t / 11; Vec3 n = at.subtract(b.eye).normalize(); b.disc(DAO, at, n, k * (0.6F + 1.3F * u), turn + t * 0.09F, c(f, 1), a); b.disc(RIFT, at, n, k * (0.5F + 1.5F * u), turn, c(f, 2), a); b.board(CineFX.FLARE, at, k * 1.6F * a, turn, c(f, 3), a); });
   }
   private static void marked(LivingEntity v, int f, int n) {
      Function<Float, Vec3> p = q -> v.getPosition(q).add(0, v.getBbHeight() + 0.45, 0);
      CineFX.add(n, (b, t) -> { if (v.isRemoved() || !v.isAlive()) return; float a = ease(t / 3) * sat((n - t) / 4); b.board(f == 64 ? DAO : TAIJI, p.apply(b.partial), 0.28F, t * 0.06F, c(f, f == 64 ? 1 : 2), a); });
      CineFX.shock(mid(v, 1), CineFX.ball(), 0.8F, 7, 0xFFFFFF, c(f, 1));
   }

   /** links of red light, from four corners of the air */
   private static void chain(Brush b, Vec3 p, Vec3 q, float w, int f, float a, float run) {
      Vec3 d = q.subtract(p);
      int n = Mth.clamp((int)(d.length() / (w * 2.6)), 2, 40);
      Vec3 u = d.scale(1.0 / n), x = perp(d.normalize()), y = d.normalize().cross(x);
      for (int i = 0; i < n * run; i++) { Vec3 m = p.add(u.scale(i + 0.5)), h = (i % 2 == 0 ? x : y).scale(w); b.plane(CineFX.RING, m, h, u.scale(0.72), 0x000000 | c(f, 1), a); b.plane(CineFX.RING, m, h.scale(0.8), u.scale(0.62), c(f, 3), a * 0.6F); }
      b.ribbon(CineFX.STREAK, p, p.add(d.scale(run)), w * 0.6F, w * 0.6F, c(f, 1), a * 0.4F, a * 0.4F);
   }
   private static void chains(LivingEntity v, int n, int count) {
      int seed = CineFX.R.nextInt(100);
      Vec3 g = v.position();
      CineFX.add(n, (b, t) -> { if (v.isRemoved()) return; float a = sat((n - t) / 6); for (int i = 0; i < count; i++) { double an = i * 6.283 / count + seed; Vec3 p = g.add(Math.cos(an) * 2.8, i % 2 == 0 ? 0.05 : 3.0, Math.sin(an) * 2.8); chain(b, p, mid(v, b.partial), 0.11F, 64, a, ease((t - i * 0.4F) / 4)); b.disc(TAIJI, p, mid(v, 1).subtract(p), 0.4F, t * 0.1F, c(64, 1), a); } });
   }
   private static void link(LivingEntity v, LivingEntity o, boolean pulse) {
      if (pulse) { CineFX.add(7, (b, t) -> b.ribbon(CineFX.STREAK, mid(v, b.partial), mid(o, b.partial), 0.3F * (1 - t / 7), 0.3F * (1 - t / 7), c(64, 2), 1, 1)); blast(mid(v, 1), 1, 64); return; }
      CineFX.add(170, (b, t) -> { if (v.isRemoved() || o.isRemoved() || !v.isAlive() || !o.isAlive()) return; float a = ease(t / 5) * sat((170 - t) / 12); if (v != o) chain(b, mid(v, b.partial), mid(o, b.partial), 0.09F, 64, a * 0.75F, ease(t / 5)); b.board(TAIJI, b.behind(mid(v, b.partial), -0.6), 0.26F, t * 0.08F, c(64, 1), a); });
   }
   private static void stamp(Vec3 at, int wait, float r) {
      int life = wait + 26;
      CineFX.add(life, (b, t) -> {
         float u = sat(t / wait), y = (1 - u * u * u) * 9, a = ease(t / 4) * sat((life - t) / 12);
         b.disc(DAO, at.add(0, 0.12 + y, 0), Y, r, 0.4F, c(64, 1), a);
         b.disc(TAIJI, at.add(0, 0.14 + y, 0), Y, r * 0.42F, 0.4F, c(64, 3), a);
         if (u < 1) { b.disc(CineFX.RING, at.add(0, 0.1, 0), Y, r * 0.96F, 0, c(64, 1), 0.5F); for (int i = 0; i < 4; i++) { double q = i * 1.571 + 0.785; Vec3 e = new Vec3(Math.cos(q) * r * 0.7, 0, Math.sin(q) * r * 0.7); b.ribbon(CineFX.STREAK, at.add(e).add(0, y, 0), at.add(e).add(0, y + 4, 0), 0.2F, 0, c(64, 1), a, 0); } }
      });
   }
   private static void cage(LivingEntity v, Vec3 at, int n) {
      if ((n & 0x1000) != 0) { // one of the eight gates of the finisher
         if (v == null) return;
         int i = n >> 8 & 15, life = Math.max(6, n & 255);
         double an = i * 0.785;
         Vec3 p = at.add(Math.cos(an) * 4.2, 0.4 + (i % 2) * 2.6, Math.sin(an) * 4.2);
         CineFX.add(life, (b, t) -> { Vec3 m = mid(v, b.partial), w = m.subtract(p).normalize(); float a = ease(t / 3) * sat((life - t) / 3); b.disc(DAO, p, w, 1.3F, t * 0.07F, c(64, 1), a); b.disc(TAIJI, p.add(w.scale(0.05)), w, 0.55F, -t * 0.1F, c(64, 3), a); chain(b, p, m, 0.15F, 64, a, ease(t / 3)); });
         CineFX.shock(p, mid(v, 1).subtract(p), 2, 8, c(64, 3), c(64, 1)); WangLens.jolt(p, 0.8F); WangLens.ripple(mid(v, 1), 4, 0.7F, 8);
         return;
      }
      // the eight-sided box that nothing leaves, not even a moment
      CineFX.add(n, (b, t) -> {
         float in = ease(t / 7), out = sat((n - t) / 4);
         float r = 5.2F, h = 5 * in;
         for (int i = 0; i < 8; i++) {
            double a = i * 0.7854 + 0.39, a2 = a + 0.7854;
            Vec3 p = at.add(Math.cos(a) * r, 0, Math.sin(a) * r), q = at.add(Math.cos(a2) * r, 0, Math.sin(a2) * r), m = p.lerp(q, 0.5), w = at.subtract(m).normalize();
            b.solid(p, q, q.add(0, h, 0), p.add(0, h, 0), c(64, 1), 0.09F * out);
            b.ribbon(CineFX.STREAK, p, p.add(0, h, 0), 0.13F, 0.13F, c(64, 1), out, out * 0.7F);
            b.ribbon(CineFX.STREAK, p.add(0, h, 0), q.add(0, h, 0), 0.1F, 0.1F, c(64, 1), out, out);
            b.disc(DAO, m.add(0, h * 0.5, 0), w, 1.5F * in, t * 0.05F, c(64, 1), out);
         }
         b.disc(DAO, at.add(0, 0.09, 0), Y, r * 1.05F * in, t * 0.03F, c(64, 1), out);
         b.disc(TAIJI, at.add(0, h, 0), Y, r * 0.6F * in, -t * 0.05F, c(64, 2), out * 0.8F);
      });
      WangLens.ripple(at.add(0, 1, 0), 10, 1.1F, 16);
      WangLens.jolt(at, 1.2F);
   }

   // ------------------------------------------------------------------ swords
   private static void seek(Vec3 from, LivingEntity v, int n, int kind) {
      Vec3 bow = CineFX.ball().scale(kind == 0 ? 0.8 : 0.45 * Math.min(3, from.distanceTo(mid(v, 1)) * 0.2));
      int f = kind == 0 || kind == 3 ? kind == 3 ? 67 : 64 : kind == 1 ? 65 : 67, life = n + (kind == 3 ? 10 : 4);
      Function<Float, Vec3> path = u -> { Vec3 m = mid(v, 1); double q = Math.min(1, u); q = q * q * (1.6 - 0.6 * q); return from.lerp(m, q).add(bow.scale(Math.sin(q * Math.PI))); };
      if (kind == 3) { LivingEntity[] own = {null}; CineFX.add(life, (b, t) -> chain(b, from, path.apply(t / n), 0.13F, 67, sat((life - t) / 5), 1)); return; }
      CineFX.add(life, (b, t) -> {
         float u = t / n, a = sat((life - t) / 4);
         Vec3 p = path.apply(u), q = path.apply(Math.max(0, u - 0.12F)), d = p.subtract(q);
         if (d.lengthSqr() < 1e-6) d = mid(v, b.partial).subtract(from);
         d = d.normalize();
         if (kind == 0) paper(b, p, d.cross(Y).lengthSqr() < 0.01 ? Y : perp(d), 0.26F, t * 0.6F, a);
         else sword(b, p.subtract(d.scale(1.0)), p.add(d.scale(0.5)), kind == 1 ? 0.15F : 0.12F, f, a);
         Vec3 z = path.apply(Math.max(0, u - 0.35F));
         b.ribbon(CineFX.STREAK, p, z, kind == 0 ? 0.06F : 0.13F, 0, c(f, 1), a * 0.85F, 0);
         b.ribbon(CineFX.STREAK, p, z, 0.035F, 0, c(f, 3), a, 0);
      });
   }
   private static void orbit(LivingEntity e, int n, int kind) {
      int id = e.getId();
      int mine = ORBITS.merge(id, 1, Integer::sum);
      if (n == 0) return;
      boolean me = own(e);
      if (kind != 1 && kind != 2) { ring(e.position().add(0, 0.8, 0), Y, 2.6F, 10, kind); }
      CineFX.add(n, (b, t) -> {
         if (e.isRemoved() || kind != 1 && ORBITS.getOrDefault(id, 0) != mine) return;
         float a = ease(t / 5) * sat((n - t) / 6) * (me ? 0.6F : 1);
         Vec3 at = e.getPosition(b.partial).add(0, 1.05, 0);
         switch (kind) {
            case 64 -> { for (int i = 0; i < 6; i++) { double q = i * 1.047 + t * 0.09; Vec3 d = new Vec3(Math.cos(q), 0, Math.sin(q)); paper(b, at.add(d.scale(1.35)).add(0, 0.12 * Math.sin(t * 0.12 + i), 0), d, 0.42F, 0.1F * Mth.sin(t * 0.1F + i), a); } b.disc(DAO, at.add(0, -0.98, 0), Y, 1.7F, t * 0.05F, c(64, 1), a * 0.8F); }
            case 65 -> { for (int i = 0; i < 3; i++) { double q = i * 2.094 + t * 0.34; Vec3 d = new Vec3(Math.cos(q), 0, Math.sin(q)), k = new Vec3(-Math.sin(q), 0, Math.cos(q)), p = at.add(d.scale(1.9)).add(0, 0.2 * Math.sin(t * 0.2 + i * 2), 0); sword(b, p.subtract(k.scale(0.9)), p.add(k.scale(0.75)), 0.15F, 65, a); Vec3 z = at.add(new Vec3(Math.cos(q - 0.9), 0, Math.sin(q - 0.9)).scale(1.9)); b.ribbon(CineFX.STREAK, p, z, 0.1F, 0, c(65, 1), a * 0.8F, 0); } }
            case 67 -> { for (int i = 0; i < 8; i++) { double q = i * 0.785 + t * 0.26 * (i % 2 == 0 ? 1 : -1); Vec3 d = new Vec3(Math.cos(q), 0, Math.sin(q)), p = at.add(d.scale(i % 2 == 0 ? 1.7 : 2.3)).add(0, i % 2 == 0 ? 0.25 : -0.2, 0); sword(b, p.add(0, -0.75, 0), p.add(d.scale(0.1)).add(0, 0.8, 0), 0.12F, 67, a); } sleeve(b, at.add(0, -1.1, 0), 2.2F, 2.5F, 2.2F, -t * 0.09F, c(67, 1), a * 0.35F, false); }
            case 2 -> { Vec3 w = Vec3.directionFromRotation(0, e.getViewYRot(b.partial)), sd = new Vec3(-w.z, 0, w.x); for (int i = 0; i < 8; i++) { double q = i * 0.785; Vec3 p = at.add(sd.scale(Math.cos(q) * 1.9)).add(0, 0.55 + Math.sin(q) * 1.9, 0); sword(b, p.subtract(w.scale(0.7)), p.add(w.scale(0.8)), 0.13F, 67, a); } b.disc(DAO, at.add(0, 0.55, 0), w, 2.3F, t * 0.08F, c(67, 1), a * 0.7F); }
            default -> { // Jingke waits over his shoulder
               Vec3 w = Vec3.directionFromRotation(0, e.getViewYRot(b.partial)), sd = new Vec3(-w.z, 0, w.x), p = at.add(sd.scale(1.1)).add(0, 1.2 + 0.12 * Math.sin(t * 0.13), 0); sword(b, p.subtract(w.scale(0.7)), p.add(w.scale(0.8)), 0.16F, 65, a * (t % 11 < 7 && t > 11 ? 0.35F : 1)); }
         }
      });
   }
   private static void boomerang(LivingEntity e, Vec3 d, int n) {
      if (e == null) return;
      Vec3 w = d.normalize();
      double far = d.length();
      CineFX.add(n, (b, t) -> {
         float u = t < n / 2F ? ease(t / (n / 2F)) : 1 - (t - n / 2F) / (n / 2F);
         Vec3 p = e.getPosition(b.partial).add(0, 1.15, 0).add(w.scale(0.6 + u * far)), sd = perp(w);
         double q = t * 1.35;
         Vec3 k = w.scale(Math.cos(q)).add(sd.scale(Math.sin(q)));
         sword(b, p.subtract(k.scale(0.95)), p.add(k.scale(0.95)), 0.17F, 65, 1);
         b.disc(BRUSH, p, Y, 0.01F, 0, 0, 0);
         b.disc(CineFX.RING, p, Y, 1.15F, 0, c(65, 1), 0.7F);
         b.disc(SPIRAL, p, Y, 1.1F, (float)-q, c(65, 2), 0.55F);
      });
   }
   private static void ride(LivingEntity e, int n) {
      if (e == null) return;
      int[] k = {0};
      CineFX.add(n, (b, t) -> {
         Client.View w = Client.VIEWS.get(e.getId());
         if (e.isRemoved() || w == null || w.packet().move() != Denji.Move.DASH) return;
         Vec3 look = e.getViewVector(b.partial), d = new Vec3(look.x, Mth.clamp(look.y, -0.6, 0.6), look.z).normalize(), p = e.getPosition(b.partial).add(0, -0.10, 0);
         sword(b, p.subtract(d.scale(1.6)), p.add(d.scale(1.75)), 0.34F, 67, 1);
         for (int i = -1; i <= 1; i++) b.ribbon(CineFX.STREAK, p.subtract(d.scale(1.2)).add(perp(d).scale(i * 0.2)), p.subtract(d.scale(5.5 - Math.abs(i))).add(perp(d).scale(i * 0.5)), 0.17F, 0, c(67, i == 0 ? 3 : 1), 0.85F, 0);
      }, () -> {
         Client.View w = Client.VIEWS.get(e.getId());
         if (++k[0] >= n || w == null || w.packet().move() != Denji.Move.DASH) return;
         Vec3 g = CineFX.under(e.position());
         if (e.getY() - g.y < 2.5) dust(g, 0.7F, 2);
         for (int i = 0; i < CineFX.amount(2); i++) ember(e.position().add(r() * 0.3, -0.1, r() * 0.3), CineFX.ball().scale(0.04), 0.3F, 0.02F, 12, c(67, 1), c(67, 0), 0.8F);
         if (k[0] % 5 == 1) CineFX.shock(e.position().add(0, 0.6, 0), e.getDeltaMovement().lengthSqr() < 0.01 ? e.getViewVector(1) : e.getDeltaMovement(), 1.6F, 8, c(67, 3), c(67, 1));
      });
   }
   private static void giant(Vec3 at, Vec3 way, int f, int n, LivingEntity v) {
      if (n == 3) { // the last of the ten thousand: made of all of them
         CineFX.add(30, (b, t) -> { Vec3 g = v == null || v.isRemoved() ? at : v.getPosition(b.partial); float u = sat((t - 13) / 3F), in = ease(t / 10), a = sat((30 - t) / 8); double y = Mth.lerp(u * u, 15F, 1.5F); sword(b, g.add(0, y + 13 * in, 0), g.add(0, y - 1.5, 0), 2.6F, 67, a); for (int i = 0; i < 28; i++) { double q = i * 2.4 + t * 0.12, r = (1 - in) * 9 + 1.7; Vec3 p = g.add(Math.cos(q) * r, y + (i % 14) * 0.95 * in, Math.sin(q) * r); sword(b, p.add(0, 0.8, 0), p.add(0, -0.8, 0), 0.13F, 67, a); } });
         return;
      }
      int wait = n == 2 ? 7 : 4;
      if (f == 65 && n != 2) { // it cuts across, level with the breast
         Vec3 s = way.normalize(), w = Y.cross(s).normalize();
         CineFX.add(13, (b, t) -> { float u = ease(t / (wait + 3F)), a = sat((13 - t) / 5); double an = Mth.lerp(u, -1.5, 1.5); Vec3 hub = at.subtract(w.scale(5)).add(0, 1.4, 0), d = w.scale(Math.cos(an)).add(s.scale(Math.sin(an))); sword(b, hub.add(d.scale(0.6)), hub.add(d.scale(10)), 0.95F, 65, a); });
         sweep(at.subtract(w.scale(5)).add(0, 1.4, 0), w, s, -1.4, 1.4, 6, 10, 14, 0x04150E, c(65, 1), 0xFFFFFF, 0.9F);
         int[] k = {0};
         CineFX.add(5, (b, t) -> {}, () -> { if (++k[0] == 4) { WangLens.jolt(at, 1.4F); WangLens.ripple(at.add(0, 1, 0), 8, 1, 11); dust(at, 2.4F, 12); } });
         return;
      }
      CineFX.add(wait + 30, (b, t) -> { float u = sat(t / wait), a = Math.min(1, t / 2) * sat((wait + 30 - t) / 12); double y = (1 - u * u) * 13; sword(b, at.add(0, y + 9, 0), at.add(0, y - 1.6, 0), 1.15F, f, a); if (u < 1) for (int i = 0; i < 4; i++) b.ribbon(CineFX.STREAK, at.add(Math.cos(i * 1.57) * 0.6, y + 2, Math.sin(i * 1.57) * 0.6), at.add(Math.cos(i * 1.57) * 0.6, y + 14, Math.sin(i * 1.57) * 0.6), 0.3F, 0, c(f, 1), 0.7F, 0); });
      sign(DAO, at.add(0, 0.08, 0), Y, 4.4F, wait + 24, c(f, 1), 0.9F, 0.05F);
   }
   private static void river(Vec3 at, LivingEntity v, Vec3 d) {
      if (v == null) return;
      int seed = CineFX.R.nextInt(900);
      Vec3 side = perp(d.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : d.multiply(1, 0, 1).normalize());
      Vec3 bow = side.scale((seed % 2 == 0 ? 1 : -1) * 7).add(0, 3, 0);
      CineFX.add(16, (b, t) -> {
         Vec3 m = mid(v, b.partial);
         for (int i = 0; i < 26; i++) {
            float u = (t - i * 0.28F) / 5;
            if (u <= 0 || u >= 1.5F) continue;
            float q = Math.min(1.25F, u);
            Vec3 o = new Vec3(hash(seed + i) - 0.5, hash(seed + i + 60) - 0.5, hash(seed + i + 120) - 0.5).scale(2.4 * (1 - 0.7 * Math.min(1, q)));
            Vec3 p = at.lerp(m, q).add(bow.scale(Math.sin(Math.min(1, q) * Math.PI))).add(o), z = at.lerp(m, q - 0.07).add(bow.scale(Math.sin(Math.min(1, q - 0.07) * Math.PI))).add(o), w = p.subtract(z).normalize();
            sword(b, p.subtract(w.scale(0.8)), p.add(w.scale(0.7)), 0.12F, 67, sat((1.5F - u) * 3));
            if (i % 2 == 0) b.ribbon(CineFX.STREAK, p, p.subtract(w.scale(3.2)), 0.12F, 0, c(67, 1), 0.7F, 0);
         }
      });
   }
   private static void rainOf(Vec3 at, float r, int n) {
      sign(DAO, at.add(0, 14, 0), Y, r * 1.25F, n + 8, c(67, 1), 1, 0.03F);
      sign(DAO, at.add(0, 0.09, 0), Y, r, n + 6, c(67, 1), 0.6F, -0.02F);
      int[] k = {0};
      CineFX.add(n, (b, t) -> {}, () -> {
         if (++k[0] >= n - 1) return;
         if (k[0] % 6 == 0) WangLens.jolt(at, 0.6F);
         for (int i = 0; i < Math.max(2, CineFX.amount(6)); i++) {
            double a = rnd() * 6.283, d = r * Math.sqrt(rnd());
            Vec3 g = CineFX.under(at.add(Math.cos(a) * d, 2.4, Math.sin(a) * d)), w = new Vec3(0.12, -1, 0.05).normalize();
            CineFX.add(24, (b, t) -> { float u = sat(t / 4), out = sat((24 - t) / 8); Vec3 p = g.subtract(w.scale(14 * (1 - u) + 0.3)); sword(b, p.subtract(w.scale(1.5)), p.add(w.scale(0.1)), 0.13F, 67, out); if (u < 1) b.ribbon(CineFX.STREAK, p, p.subtract(w.scale(5)), 0.14F, 0, c(67, 1), 0.8F, 0); else if (t < 9) b.disc(CineFX.RING, g.add(0, 0.06, 0), Y, 0.25F * (t - 3), 0, c(67, 1), 1 - (t - 4) / 5); });
         }
      });
   }

   private static void line(Vec3 at, Vec3 d, int n, int f) {
      int kind = n & 255, wait = n >> 8;
      if (kind == 2) { crackRun(at.subtract(0, 0.2, 0), d, false, f); Vec3 w = d.normalize(); CineFX.add(14, (b, t) -> { float u = ease(t / 4), a = 1 - t / 14; Vec3 q = at.add(d.scale(u)); Vec3 h = new Vec3(0, 3.2 * a, 0); b.solid(at, q, q.add(h.scale(0.4)), at.add(h), c(65, 1), 0.28F * a); b.ribbon(CineFX.STREAK, at.add(h), q.add(h.scale(0.4)), 0.12F, 0.12F, 0xFFFFFF, a, a); b.ribbon(CineFX.STREAK, at, q, 0.5F, 0.3F, c(65, 1), a, a); }); WangLens.jolt(at, 1.6F); WangLens.ripple(at.add(d.scale(0.4)), 9, 1, 12); return; }
      Vec3 q = at.add(d);
      if (kind == 3) { CineFX.add(10, (b, t) -> { float a = 1 - t / 10; b.ribbon(CineFX.STREAK, at, q, 0.35F * a, 0.02F, c(65, 1), a, a); b.ribbon(CineFX.STREAK, at, q, 0.1F * a, 0.01F, 0xFFFFFF, a, a); Vec3 w = d.normalize(); for (int i = 0; i < 3; i++) b.disc(CineFX.RING, at.add(d.scale(0.25 + i * 0.25)), w, 0.3F + 0.09F * t, 0, c(65, 2), a * 0.7F); }); return; }
      boolean end = kind == 1;
      // for a while there is only a hair of light; then the cut opens along all its length
      int life = wait + (end ? 26 : 12);
      CineFX.add(life, (b, t) -> {
         float in = ease(t / 2);
         if (t < wait) { float g = 0.7F + 0.3F * Mth.sin(t * 1.3F); b.ribbon(CineFX.STREAK, at, at.add(d.scale(in)), 0.035F, 0.035F, c(65, 1), g, g); b.ribbon(CineFX.STREAK, at, at.add(d.scale(in)), 0.012F, 0.012F, 0xFFFFFF, 1, 1); return; }
         float u = (t - wait) / (life - wait), o = (float)Math.sin(Math.min(1, u * 1.6 + 0.12) * Math.PI) * (end ? 0.75F : 0.13F), a = 1 - u * u;
         Vec3 up = new Vec3(0, 1, 0).add(perp(d.normalize()).scale(0.35)).normalize().scale(o), m = at.add(d.scale(0.5));
         for (int l = 0; l < 3; l++) { float s = l == 0 ? 3 : l == 1 ? 1.5F : 1; Vec3 h = up.scale(s); b.solid(at, m.add(h), q, m.subtract(h), l == 0 ? c(65, 1) : l == 1 ? 0xE8FFF6 : 0x020806, l == 0 ? 0.35F * a : a); }
         b.ribbon(CineFX.STREAK, m, at, o * 2.4F + 0.05F, 0, c(65, 1), a, a * 0.4F);
         b.ribbon(CineFX.STREAK, m, q, o * 2.4F + 0.05F, 0, c(65, 1), a, a * 0.4F);
      });
      int[] k = {0};
      CineFX.add(wait + 1, (b, t) -> {}, () -> {
         if (++k[0] != wait) return;
         Vec3 m = at.add(d.scale(0.5));
         for (int i = 0; i < CineFX.amount(end ? 60 : 14); i++) CineFX.spark(at.add(d.scale(rnd())), new Vec3(r() * 0.12, 0.1 + rnd() * 0.4, r() * 0.12), 0.05F, 2.2F, 14, c(65, i % 2 == 0 ? 1 : 3), 0.012F);
         WangLens.ripple(m, end ? 18 : 6, end ? 2.6F : 0.9F, end ? 18 : 10);
         WangLens.jolt(m, end ? 3.2F : 0.9F);
         if (end) { WangLens.thaw(); WangLens.ink(m, c(65, 1), 3); crackRun(CineFX.under(at), d, true, 65); for (int i = 1; i < 5; i++) dust(CineFX.under(at.add(d.scale(i * 0.2))), 3, 12); rubble(CineFX.under(m), 4, 20); }
      });
   }

   // ------------------------------------------------------------------ what flies straight
   private static void bolt(Vec3 at, Vec3 d, int n, int kind, LivingEntity a) {
      Vec3 w = d.normalize(), x = perp(w), y = w.cross(x);
      int life = n + 1;
      stopSeen++;
      int id = stopSeen;
      BOLTS.put(id, new Vec3[]{at, d});
      CineFX.add(life, (b, t) -> {
         if (!BOLTS.containsKey(id)) return;
         Vec3 p = at.add(d.scale(t));
         float in = ease(t / 2);
         switch (kind) {
            case 0 -> { for (int i = 0; i < 5; i++) b.disc(CineFX.RING, p.subtract(w.scale(i * 0.5)), w, in * (0.45F + 0.2F * i), t + i, i == 0 ? 0xFFFFFF : c(63, 1), 0.85F - i * 0.15F); b.disc(SPIRAL, p.subtract(w.scale(0.4)), w, 0.95F * in, -t * 0.9F, c(63, 2), 0.7F); for (int i = 0; i < 6; i++) { double q = i * 1.047 + t * 0.7; Vec3 o = x.scale(Math.cos(q)).add(y.scale(Math.sin(q))).scale(0.75); b.ribbon(CineFX.STREAK, p.add(o.scale(0.5)), p.add(o).subtract(w.scale(3)), 0.05F, 0, 0xFFFFFF, 0.6F, 0); } }
            case 1 -> { b.disc(DAO, p, w, 1.15F * in, t * 0.22F, c(64, 1), 1); b.disc(TAIJI, p.add(w.scale(0.05)), w, 0.5F * in, -t * 0.3F, c(64, 3), 1); paper(b, p.add(w.scale(0.1)), w, 0.42F, 0, 1); for (int i = 0; i < 4; i++) { double q = i * 1.571 + t * 0.3; Vec3 o = x.scale(Math.cos(q)).add(y.scale(Math.sin(q))); b.ribbon(CineFX.STREAK, p.add(o), p.add(o.scale(0.6)).subtract(w.scale(3)), 0.09F, 0, c(64, 1), 0.8F, 0); } }
            case 2, 3 -> {
               int f = kind == 2 ? 65 : 67;
               float r = kind == 2 ? 2.7F : 3.4F;
               Vec3 o = p.subtract(w.scale(r * 0.75));
               for (int l = 0; l < 3; l++) { Vec3 lo = null, li = null; for (int i = 0; i <= 16; i++) { double q = (i / 8.0 - 1) * 1.25, th = (l == 0 ? 0.42 : l == 1 ? 0.26 : 0.10) * Math.cos(q * 1.2); Vec3 k = w.scale(Math.cos(q)).add(x.scale(Math.sin(q) * 1.12)).add(y.scale(Math.sin(q) * 0.16)), po = o.add(k.scale(r * in)), pi = o.add(k.scale(r * in * (1 - th))); if (lo != null) quad(b, l == 0 ? INKED : BRUSH, lo, po, pi, li, (i - 1) / 16F, 0.03F, i / 16F, 0.97F, l == 0 ? kind == 2 ? 0x0A5C3C : 0xC8300C : l == 1 ? c(f, 1) : 0xFFFFFF, 1, 1); lo = po; li = pi; } }
               b.ribbon(CineFX.STREAK, p, p.subtract(w.scale(3.4)), 0.5F, 0, c(f, 1), 0.6F, 0);
            }
            case 4 -> { paper(b, p, x, 0.3F, 1.57F, 1); b.ribbon(CineFX.STREAK, p, p.subtract(w.scale(1.6)), 0.1F, 0, c(64, 1), 0.9F, 0); }
            default -> { // the roar: a tunnel of torn air
               for (int i = 0; i < 6; i++) { float r = (1.1F + 0.28F * i) * in; b.disc(CineFX.RING, p.subtract(w.scale(i * 0.8)), w, r, i, i == 0 ? c(66, 3) : c(66, 1), 0.95F - i * 0.14F); } b.disc(SPIRAL, p, w, 1.9F * in, t * 0.8F, c(66, 1), 0.9F); b.disc(SPIRAL, p.subtract(w.scale(1)), w, 1.5F * in, -t * 0.6F, c(66, 2), 0.6F); for (int i = 0; i < 9; i++) { double q = i * 0.698 + t * 0.5; Vec3 o = x.scale(Math.cos(q)).add(y.scale(Math.sin(q))).scale(1.8); b.ribbon(CineFX.STREAK, p.add(o), p.add(o.scale(0.8)).subtract(w.scale(5)), 0.14F, 0, c(66, i % 3 == 0 ? 3 : 1), 0.8F, 0); } }
         }
      }, () -> {
         Vec3[] z = BOLTS.get(id);
         if (z == null) return;
         z[0] = z[0].add(d);
         Vec3 p = z[0], g = CineFX.under(p);
         if (kind == 3) for (int i = 0; i < CineFX.amount(6); i++) ember(p.add(x.scale(r() * 2.2)).add(y.scale(r() * 0.3)), w.scale(0.1).add(0, 0.05, 0), 0.5F, 0.03F, 12, IchigoFX.mix(c(67, 1), c(67, 2), rnd()), c(67, 0), 0.9F);
         if (kind == 5) { rubble(g, 1.2F, 2); if (p.y - g.y < 3) dust(g, 1.6F, 5); WangLens.ripple(p, 5, 0.9F, 8); }
         else if (kind == 0) { if (p.y - g.y < 3) dust(g, 0.8F, 2); WangLens.ripple(p, 2.6F, 0.8F, 6); }
      });
   }
   private static final Map<Integer, Vec3[]> BOLTS = new HashMap<>();
   private static void end(Vec3 at, Vec3 way, int kind, boolean wall) {
      int best = -1;
      double near = 40;
      for (Map.Entry<Integer, Vec3[]> e : BOLTS.entrySet()) { double q = e.getValue()[0].distanceToSqr(at); if (q < near) { near = q; best = e.getKey(); } }
      if (best >= 0) BOLTS.remove(best);
      if (BOLTS.size() > 40) BOLTS.clear();
      int f = kind == 0 ? 63 : kind == 1 || kind == 4 ? 64 : kind == 2 ? 65 : kind == 3 ? 67 : 66;
      float k = kind == 4 ? 0.5F : kind == 5 ? 1.8F : 1.1F;
      CineFX.shock(at, way, 2.2F * k, 9, c(f, 3), c(f, 1));
      sphere(p -> at, 0.2F, 2 * k, 9, c(f, 2), 0.9F, false);
      if (f == 64) seal(at, k, 64);
      needles(at, way.scale(wall ? -1 : 1), 0.35 * k, 0.35F, (int)(14 * k), f, 9);
      if (wall) { dust(at, 1.4F * k, 9); rubble(at, 1.2F * k, 6); }
      WangLens.ripple(at, 5 * k, 0.9F * k, 10);
      WangLens.jolt(at, 0.8F * k);
   }

   private static void palm(Vec3 at, Vec3 way, int wait, float r, int f) {
      Vec3 side = perp(way);
      int life = wait + 22;
      sign(DAO, at.add(0, 0.08, 0), Y, r * 1.15F, wait + 6, c(f, 1), 0.7F, 0.04F);
      CineFX.add(life, (b, t) -> {
         float u = sat(t / wait), y = (float)(1 - Math.pow(u, 5)) * 15 + 0.35F, in = ease(t / 6), a = in * sat((life - t) / 14), z = r * (0.55F + 0.45F * in);
         Vec3 p = at.add(0, y, 0);
         // a hand with thickness: shadow above, light below, the sign of the way in the middle of it
         for (int i = 0; i < 5; i++) b.plane(HANDS, p.add(0, 0.8 - i * 0.16, 0), side.scale(z * (0.95 + i * 0.01)), way.scale(z * (0.95 + i * 0.01)), IchigoFX.mix(c(f, 0), c(f, 1), i * 0.10F), a * 0.55F);
         b.plane(HANDS, p, side.scale(z), way.scale(z), c(f, 1), a * 0.95F);
         b.plane(PALM, p.add(0, 0.02, 0), side.scale(z), way.scale(z), c(f, 1), a * (0.25F + 0.35F * u));
         b.plane(PALM, p.add(0, -0.08, 0), side.scale(z), way.scale(z), c(f, 1), a * (0.25F + 0.35F * u));
         for (int i = -1; i <= 1; i += 2) b.disc(DAO, p.add(way.scale(-0.35 * z)).add(0, i * 0.12, 0), Y, z * 0.34F, t * 0.09F, c(f, 2), a * 0.7F);
         if (u < 1) for (int i = 0; i < 10; i++) { double q = i * 0.628; Vec3 e = new Vec3(Math.cos(q) * z * 0.85, 0, Math.sin(q) * z * 0.85); b.ribbon(CineFX.STREAK, p.add(e), p.add(e).add(0, 5 + 3 * hash(i), 0), 0.22F, 0, c(f, 1), 0.8F * a * u, 0); }
         b.disc(CineFX.RING, at.add(0, 0.1, 0), Y, z * (1.05F - 0.1F * Mth.sin(t * 0.8F)), 0, c(f, 2), a * u * 0.8F);
      });
      stones(at, r, 12, wait, 0.003F);
      WangLens.rim(0.4F, wait);
   }

   // ------------------------------------------------------------------ places
   private static void field(Vec3 at, float r, int n, int kind) {
      switch (kind) {
         case 0 -> { sign(TAIJI, at.add(0, 0.07, 0), Y, r * 0.45F, n, c(63, 0), 0.8F, 0.02F); sign(DAO, at.add(0, 0.08, 0), Y, r, n, c(63, 1), 0.35F, -0.01F); CineFX.add(n, (b, t) -> { float a = ease(t / 6) * sat((n - t) / 8); for (int i = 0; i < 26; i++) { double q = i * 2.4, d = r * Math.sqrt(hash(i)); float u = (t * 0.07F + hash(i + 70)) % 1; Vec3 p = at.add(Math.cos(q) * d, 4.5 * (1 - u), Math.sin(q) * d); b.ribbon(CineFX.STREAK, p, p.add(0, 1.1, 0), 0.035F, 0, i % 3 == 0 ? 0xFFFFFF : c(63, 1), a * 0.55F * (float)Math.sin(u * Math.PI), 0); } b.disc(CineFX.RING, at.add(0, 0.1, 0), Y, r * (1 - (t * 0.04F) % 1), 0, c(63, 2), a * 0.4F); }); }
         case 1 -> column(at, r, 9, n, 68, true);
         case 2 -> { sign(DAO, at.add(0, 0.08, 0), Y, 8.4F, n, c(64, 1), 0.9F, 0.012F); sign(TAIJI, at.add(0, 0.1, 0), Y, 2.2F, n, c(64, 2), 0.8F, -0.03F); CineFX.add(n, (b, t) -> { float in = ease(t / 8), a = in * sat((n - t) / 8); for (int i = 0; i < 8; i++) { double q = i * 0.7854; Vec3 d = new Vec3(Math.cos(q), 0, Math.sin(q)), s = new Vec3(-d.z, 0, d.x), p = at.add(d.scale(7.6)); Vec3 l = p.subtract(s.scale(0.85)), g = p.add(s.scale(0.85)); double h = 3.6 * in; b.solid(l, g, g.add(0, h, 0), l.add(0, h, 0), 0x240304, 0.42F * a); b.ribbon(CineFX.STREAK, l, l.add(0, h, 0), 0.16F, 0.16F, c(64, 1), a, a); b.ribbon(CineFX.STREAK, g, g.add(0, h, 0), 0.16F, 0.16F, c(64, 1), a, a); b.ribbon(CineFX.STREAK, l.add(0, h, 0), g.add(0, h, 0), 0.2F, 0.2F, c(64, 2), a, a); b.disc(TAIJI, p.add(0, h * 0.55, 0), d, 0.6F, t * 0.05F + i, c(64, 1), a); paper(b, p.add(0, h * 0.9, 0).subtract(d.scale(0.06)), d, 0.34F, 0, a); } }); for (int i = 0; i < 8; i++) { double q = i * 0.7854; Vec3 p = at.add(Math.cos(q) * 7.6, 0, Math.sin(q) * 7.6); dust(p, 0.8F, 3); } WangLens.jolt(at, 1.2F); }
         case 3 -> rainOf(at, r, n);
         case 4 -> { sign(DAO, at.add(0, 0.08, 0), Y, r, n, c(68, 1), 0.8F, 0.006F); CineFX.add(n, (b, t) -> { float a = ease(t / 8) * sat((n - t) / 8); shell(b, at, r, c(68, 1), 0.8F * a, true, t * 0.002F); // the hands of a clock that hardly move
               for (int i = 0; i < 2; i++) { double q = t * (i == 0 ? 0.02 : 0.004) + i; Vec3 d = new Vec3(Math.cos(q), 0, Math.sin(q)); b.ribbon(CineFX.STREAK, at.add(0, 0.12, 0), at.add(d.scale(r * (i == 0 ? 0.85 : 0.55))).add(0, 0.12, 0), 0.12F, 0.03F, c(68, 2), a, a); } for (int i = 0; i < 20; i++) { double q = i * 2.4; float d = r * hash(i); Vec3 p = at.add(Math.cos(q) * d, 0.3 + 3.4 * hash(i + 31) + t * 0.002, Math.sin(q) * d); b.board(CineFX.GLOW, p, 0.06F, 0, 0xFFFFFF, a * 0.7F); } }); WangLens.ripple(at.add(0, 1, 0), 12, 1.1F, 18); }
         default -> CineFX.add(n, (b, t) -> { float a = ease(t / 5) * sat((n - t) / 6) * (0.45F + 0.2F * Mth.sin(t * 0.25F)); b.disc(DAO, at.add(0, 0.07, 0), Y, r, t * 0.03F, c(64, 1), a); paper(b, at.add(0, 0.09, 0), Y, 0.4F, t * 0.01F, a); });
      }
   }
   /** spirit fire: it has his colour and it climbs */
   private static void burn(LivingEntity v, int f, int n) {
      int[] k = {0};
      CineFX.add(n, (b, t) -> {}, () -> {
         if (v.isRemoved() || !v.isAlive() || ++k[0] >= n) return;
         for (int i = 0; i < CineFX.amount(2); i++) { double a = k[0] * 0.9 + i * 3.1; ember(v.position().add(Math.cos(a) * v.getBbWidth() * 0.55, rnd() * v.getBbHeight() * 0.7, Math.sin(a) * v.getBbWidth() * 0.55), new Vec3(r() * 0.02, 0.07 + rnd() * 0.06, r() * 0.02), 0.26F, 0.02F, 12, IchigoFX.mix(c(f, 1), c(f, 2), rnd()), c(f, 0), 0.9F); }
      });
   }
   private static void held(LivingEntity v, int f, int n) {
      CineFX.add(n, (b, t) -> { if (v.isRemoved()) return; float a = ease(t / 3) * sat((n - t) / 4); Vec3 m = mid(v, b.partial); for (int i = 0; i < 3; i++) b.disc(CineFX.RING, m, new Vec3(Math.sin(t * 0.1 + i * 2.1), 0.8, Math.cos(t * 0.1 + i * 2.1)), v.getBbHeight() * 0.62F, 0, c(f, i == 0 ? 3 : 1), a * 0.7F); shell(b, m, v.getBbHeight() * 0.7F, c(f, 1), a * 0.8F, false, t * 0.02F); });
      stones(v.position(), 1.6F, 7, n + 6, 0.005F);
      WangLens.ripple(mid(v, 1), 4, 0.7F, 10);
   }
   private static void columnAt(Vec3 at, float r, int f, int n) {
      if (f == 66) { sign(DAO, at.add(0, 0.08, 0), Y, 9, n + 8, c(66, 1), 1, 0.05F); column(at, 4.5F, 8, n + 2, 66, false); stones(at, 9, 34, n + 4, 0.011F); cracks(at, 8, 60, 66, 1); WangLens.tint(c(66, 2), 0.4F, n); WangLens.rim(0.6F, n); CineFX.dusk(0.4F, n + 6, 0x140004); return; }
      if (f == 67) { column(at, r, 13, n, 68, true); sign(DAO, at.add(0, 12, 0), Y, r * 1.5F, n, c(68, 1), 1, 0.06F); sign(DAO, at.add(0, 0.08, 0), Y, r, n, c(68, 1), 0.8F, -0.04F); WangLens.ripple(at.add(0, 1, 0), 7, 1, 12); return; }
      column(at, r, 6, n + 4, 68, false);
      stones(at, r, 14, n + 12, 0.013F);
      ring(at.add(0, 0.1, 0), Y, r * 1.3F, 10, 68);
   }
   private static void hole(Vec3 at, int n) {
      WangLens.hole(at, 1.5F, n);
      CineFX.add(n + 4, (b, t) -> {
         float a = ease(t / 6) * sat((n + 4 - t) / 4), s = 1.1F * a;
         Vec3 look = at.subtract(b.eye).normalize(), tilt = new Vec3(0.25, 1, 0.12).normalize();
         b.disc(SPIRAL, at, tilt, 3.6F * a, t * 0.22F, c(68, 1), a);
         b.disc(SPIRAL, at, tilt, 2.6F * a, t * 0.34F, 0xFFFFFF, a * 0.7F);
         // black, then the ring of light that got round it
         Vec3 x = perp(look), y = look.cross(x);
         for (int i = 0; i < 20; i++) { double p = i * 0.31416, q = p + 0.31416; b.solid(at, at.add(x.scale(Math.cos(p) * s)).add(y.scale(Math.sin(p) * s)), at.add(x.scale(Math.cos(q) * s)).add(y.scale(Math.sin(q) * s)), at, 0x000000, 1); }
         b.disc(CineFX.RING, at.subtract(look.scale(0.1)), look, s * 1.32F, 0, 0xFFFFFF, a);
         b.disc(CineFX.RING, at.subtract(look.scale(0.1)), look, s * 1.6F, 0, c(68, 1), a);
         for (int i = 0; i < 18; i++) { float u = (t * 0.06F + hash(i)) % 1; double p = i * 2.4 + u * 5, d = 6.5 * (1 - u) + 0.9; Vec3 q = at.add(Math.cos(p) * d, (hash(i + 40) - 0.5) * 4 * (1 - u), Math.sin(p) * d), z = at.add(Math.cos(p - 0.35) * (d + 0.7), (hash(i + 40) - 0.5) * 4 * (1 - u) + 0.1, Math.sin(p - 0.35) * (d + 0.7)); b.ribbon(CineFX.STREAK, q, z, 0.07F, 0, c(68, i % 2 + 1), a * u, 0); }
      });
      stones(at.subtract(0, 1.5, 0), 5, 16, n, 0.01F);
      int[] k = {0};
      CineFX.add(n + 1, (b, t) -> {}, () -> { if (++k[0] == n) { CineFX.shock(at, Y, 7, 12, 0xFFFFFF, c(68, 1)); sphere(p -> at, 0.4F, 6, 11, c(68, 2), 1, false); WangLens.ripple(at, 12, 1.9F, 14); WangLens.jolt(at, 1.8F); } });
   }
   private static void portal(Vec3 at, Vec3 n, int kind) {
      if (kind == 2) { glass(at, n, 1.5F, 15, 68); WangLens.ripple(at, 5, 1, 10); return; }
      CineFX.add(16, (b, t) -> {
         float a = ease(t / 3) * sat((16 - t) / 6), r = (kind == 1 ? 1.05F : 0.75F) * a;
         Vec3 x = perp(n), y = n.cross(x);
         for (int i = 0; i < 16; i++) { double p = i * 0.3927, q = p + 0.3927; b.solid(at, at.add(x.scale(Math.cos(p) * r * 0.9)).add(y.scale(Math.sin(p) * r * 0.9)), at.add(x.scale(Math.cos(q) * r * 0.9)).add(y.scale(Math.sin(q) * r * 0.9)), at, 0x05020E, 0.95F * a); }
         b.disc(SPIRAL, at.add(n.scale(0.03)), n, r, t * 0.4F, c(68, 1), a);
         b.disc(CineFX.RING, at, n, r * 1.12F, 0, 0xFFFFFF, a);
         b.disc(GLASS, at.subtract(n.scale(0.04)), n, r * 1.7F, 1, c(68, 2), a);
         if (kind == 1 && t > 1) { // his fist comes out of it
            float u = ease((t - 1) / 2) * sat((13 - t) / 4); Vec3 p = at.add(n.scale(1.5 * u)); b.ribbon(CineFX.STREAK, at, p, 0.34F, 0.5F, c(68, 1), 0.7F * u, u); b.ribbon(CineFX.STREAK, at, p, 0.16F, 0.3F, 0xFFFFFF, 0.6F * u, u); b.board(CineFX.GLOW, p, 0.42F, 0, 0xFFFFFF, u); b.disc(CineFX.RING, p, n, 0.4F + 0.08F * t, 0, c(68, 2), u); }
      });
   }

   /** cuts through a place: 67 with blades, 68 through space itself */
   private static void cut(Vec3 at, Vec3 d, int f, int n, LivingEntity v) {
      if (f == 67) {
         Vec3 s = d.lengthSqr() < 0.01 ? perp(CineFX.ball().normalize()) : d.normalize(), m = v == null ? at : mid(v, 1);
         if (n >= 2 || d.lengthSqr() < 0.01) { CineFX.slash(m, m.subtract(MC.gameRenderer.getMainCamera().getPosition()), 2.4F, 3, ink(67)); return; }
         Vec3 up = new Vec3(0, n == 0 ? 0.8 : -0.8, 0).add(s).normalize();
         CineFX.add(11, (b, t) -> { float u = ease(t / 4), a = sat((11 - t) / 5); for (int i = -1; i <= 1; i += 2) { Vec3 p = m.add(up.scale(i * (3.4 - 3.6 * u))).add(s.scale(i * 0.4)); sword(b, p.add(up.scale(i * 1.4)), p.subtract(up.scale(i * 1.4)), 0.34F, 67, a); } });
         rift(m, up, 3.2F, 11, 67, 0.3F);
         WangLens.jolt(m, 0.9F);
         return;
      }
      if (n == 9) { Vec3 m = at.add(d.scale(0.5)); rift(m, d, (float)d.length() * 0.5F, 18, 68, 0.6F); for (int i = 1; i < 6; i++) { Vec3 p = at.add(d.scale(i / 6.0)); glass(p, d.normalize(), 1.5F, 14 + i, 68); } WangLens.ripple(m, 14, 1.8F, 14); WangLens.shatter(m, 0.4F, 5); WangLens.jolt(at, 1.2F); return; }
      Vec3 m = v == null ? at : mid(v, 1), look = m.subtract(MC.gameRenderer.getMainCamera().getPosition()).normalize();
      if (n >= 3) { double a = n * 1.9; Vec3 x = perp(look), y = look.cross(x); rift(m, x.scale(Math.cos(a)).add(y.scale(Math.sin(a))), 2.4F + 0.4F * (n - 3), 30, 68, 0.55F); WangLens.ripple(m, 5, 0.7F, 9); return; }
      Vec3 s = d.lengthSqr() < 0.01 ? perp(look) : d.normalize();
      rift(m, s.add(0, n == 1 ? 0.8 : 0.35, 0), n == 2 ? 3.4F : 2.4F, 14, 68, 0.6F);
      glass(m, look, n == 2 ? 2.2F : 1.3F, 13, 68);
      WangLens.ripple(m, 5, 1, 10);
      WangLens.jolt(m, 0.8F);
   }
   private static void twin(LivingEntity a, LivingEntity v, Vec3 at, Vec3 way, int f) {
      if (a == null) return;
      List<Vec3> one = List.of(at);
      CineFX.ghost(a, one, f == 64 ? 22 : 16, GHOST[f - 63], 0.85F);
      Vec3 m = at.add(0, 1.1, 0);
      if (f == 68) glass(m, way, 1.6F, 16, 68);
      if (f == 65) { Vec3 x = perp(way); int[] k = {0}; CineFX.add(4, (b, t) -> {}, () -> { if (++k[0] == 2) sweep(m, way, x, -1.5, 1.5, 2.4F, 3, 9, 0x04150E, c(65, 1), 0xFFFFFF, 1); }); }
      if (f == 64) for (int i = 0; i < 7; i++) leaf(m, CineFX.ball().scale(0.08), 22);
   }

   // ------------------------------------------------------------------ the sky
   private static void sky(Vec3 at, int f, int n) {
      Vec3 up = at.add(0, 18, 0);
      CineFX.dusk(0.55F, n + 6, IchigoFX.mix(0, c(f, 0), 0.8F));
      WangLens.tint(c(f, 2), 0.25F, n);
      sign(DAO, up, Y, 19, n + 10, c(f, 1), 1, 0.014F);
      sign(DAO, up.add(0, 1.6, 0), Y, 12, n + 10, c(f, 2), 0.9F, -0.024F);
      sign(TAIJI, up.add(0, 2.6, 0), Y, 6, n + 10, c(f, 3), 0.9F, 0.04F);
      WangLens.ripple(up, 24, 1.4F, 22);
      if (f != 67) { CineFX.add(n, (b, t) -> { for (int i = 0; i < 8; i++) { double a = i * 0.785 + t * 0.014; Vec3 p = up.add(Math.cos(a) * 15, 0, Math.sin(a) * 15); b.ribbon(CineFX.STREAK, p, at.add(Math.cos(a) * 5, 0, Math.sin(a) * 5), 0.5F, 0.08F, c(f, 1), 0.5F * ease(t / 10) * sat((n - t) / 5), 0); } }); return; }
      // ten thousand of them, wheeling: three rings of blades with a haze of points between
      CineFX.add(n + 4, (b, t) -> {
         float a = ease(t / 12) * sat((n + 4 - t) / 6);
         for (int g = 0; g < 3; g++) { int c0 = 14 + g * 8; float r = 5.5F + g * 4; for (int i = 0; i < c0; i++) { double q = i * 6.2832 / c0 + t * (0.05 - 0.014 * g) * (g == 1 ? -1 : 1); Vec3 p = at.add(Math.cos(q) * r, 9 + g * 2.6 + 0.5 * Math.sin(q * 3 + t * 0.1), Math.sin(q) * r), w = at.add(0, 4, 0).subtract(p).normalize(); sword(b, p.subtract(w.scale(0.9)), p.add(w.scale(0.9)), 0.16F, 67, a); } }
         for (int i = 0; i < 90; i++) { double q = i * 2.39996 + t * 0.03; float r = 4 + 15 * hash(i); Vec3 p = at.add(Math.cos(q) * r, 10 + 8 * hash(i + 200), Math.sin(q) * r); b.ribbon(CineFX.STREAK, p, p.add(0, -0.9, 0), 0.05F, 0.02F, c(67, i % 3 == 0 ? 3 : 1), a * 0.9F, a * 0.9F); }
      });
   }
   private static void three(Vec3 at, int n) {
      CineFX.dusk(0.5F, n, 0x140A30);
      // one below, one above, and four that stand round the field like gates; they come one after the other
      Vec3 up = at.add(0, 20, 0);
      sign(DAO, at.add(0, 0.1, 0), Y, 14, n, c(68, 1), 1, 0.008F);
      sign(DAO, up, Y, 24, n, c(68, 1), 1, -0.007F);
      sign(TAIJI, up.add(0, 1, 0), Y, 10, n, 0xFFFFFF, 0.9F, 0.012F);
      for (int i = 0; i < 4; i++) {
         int j = i;
         CineFX.add(n, (b, t) -> { float u = ease((t - 6 - j * 9) / 9), a = u * sat((n - t) / 4); if (a <= 0) return; double q = j * 1.571 + 0.785 + t * 0.002; Vec3 d = new Vec3(Math.cos(q), 0, Math.sin(q)), p = at.add(d.scale(17)).add(0, 7, 0); b.disc(DAO, p, d, 8.5F * u, t * 0.012F * (j % 2 == 0 ? 1 : -1), c(68, 1 + j % 2), a); b.disc(TAIJI, p.subtract(d.scale(0.2)), d, 3.2F * u, -t * 0.02F, 0xFFFFFF, a * 0.9F); });
      }
      CineFX.add(n, (b, t) -> { for (int i = 0; i < 60; i++) { double q = i * 2.39996; float r = 3 + 12 * hash(i); Vec3 p = at.add(Math.cos(q) * r, 0.5 + 9 * hash(i + 77), Math.sin(q) * r); b.board(CineFX.GLOW, p, 0.05F + 0.05F * hash(i + 5), 0, i % 3 == 0 ? 0xFFFFFF : c(68, 1), ease(t / 10) * sat((n - t) / 3) * 0.8F); } });
   }

   static void tick() {
      if (MC.level == null) { reset(); return; }
      if (MC.isPaused()) return;
      WangLens.tick();
      long now = MC.level.getGameTime();
      if (now % 20 == 0) { Wang.STILL.values().removeIf(x -> x <= now); Wang.LAZY.values().removeIf(x -> x <= now); if (EYE.size() > 64) EYE.clear(); }
   }
   static void reset() {
      Wang.STILL.clear();
      Wang.LAZY.clear();
      SLIPS.clear();
      ORBITS.clear();
      BOLTS.clear();
      EYE.clear();
      WangLens.clear();
   }
}
