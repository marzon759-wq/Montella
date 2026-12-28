package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.rev.denji.CineFX.Brush;
import dev.rev.denji.IchigoFX.Paint;
import dev.rev.denji.Strike.S;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;

/**
 * Garou as he is seen. Every trail is drawn through the places his own knuckles, heels and wing tips have really been: the skeleton is asked while it
 * is drawn. Eight forms, eight materials: water, torn red air, cut wind, a turning current, violet lightning on black, earth and pressure, feathers and
 * storm, and the night sky itself. at() follows the body, event() follows what the server says has happened, blow() is a hit that landed.
 */
final class GarouFX {
   private static final Minecraft MC = Minecraft.getInstance();
   static final Vec3 Y = new Vec3(0, 1, 0);
   static final RenderType SKY = CineFX.Paints.of("garou_cosmos", false), POOL = CineFX.Paints.of("garou_water", false), RIP = CineFX.Paints.of("garou_tear", false), MAW = CineFX.Paints.of("garou_vortex", false),
      GASH = CineFX.Paints.of("garou_claw", false), HUSH = CineFX.Paints.of("garou_press", false), STAR = CineFX.Paints.of("garou_star", false);
   static final RenderType WATER = CineFX.Paints.of("garou_water", true), TEAR = CineFX.Paints.of("garou_tear", true), VORTEX = CineFX.Paints.of("garou_vortex", true), CLAW = CineFX.Paints.of("garou_claw", true),
      PRESS = CineFX.Paints.of("garou_press", true), GLINT = CineFX.Paints.of("garou_star", true), RAY = CineFX.Paints.of("garou_beam", true), GALAXY = CineFX.Paints.of("garou_galaxy", true);
   static final RenderType[] DARK = {SKY, POOL, HUSH, RIP, MAW, GASH, STAR}, LIGHT = {WATER, TEAR, VORTEX, CLAW, PRESS, GLINT, RAY, GALAXY};

   /** dark, body, light, core */
   static final int[][] P = {
      {0x0A2A44, 0x1E8FE0, 0x6FDCFF, 0xF0FDFF}, {0x240207, 0xD80F2A, 0xFF4B46, 0xFFDCD4}, {0x17100E, 0xB87440, 0xDCE4EC, 0xFFFFFF}, {0x03202A, 0x0FA898, 0x5FF8DE, 0xE6FFF8},
      {0x0A0314, 0x6A2CF0, 0xAE8CFF, 0xF4EEFF}, {0x160B08, 0xB8351A, 0xF07848, 0xFFDCC8}, {0x1A0612, 0xD03080, 0xF69ADC, 0xFFEFFA}, {0x04030F, 0x4B3AE6, 0xA6B4FF, 0xFFFFFF}};

   static final Map<LivingEntity, Integer> copies = new WeakHashMap<>();
   private static final Map<LivingEntity, long[]> echoes = new WeakHashMap<>();
   private static final Map<Integer, Long> clashes = new HashMap<>(), walls = new HashMap<>();
   /** how far the beast in him has come out: the server counts, everyone sees it */
   private static final Map<Integer, Integer> rage = new HashMap<>();
   static boolean walled(LivingEntity e) { Long at = walls.get(e.getId()); return at != null && e.level().getGameTime() - at < 3; }

   private GarouFX() {}

   // ------------------------------------------------------------------ small things
   private static float sat(double x) { return (float)Math.max(0, Math.min(1, x)); }
   private static float ease(double x) { float q = 1 - sat(x); return 1 - q * q; }
   private static float hash(int i) { return IchigoFX.hash(i * 7919 + 13); }
   private static double r() { return CineFX.r(); }
   private static float rnd() { return CineFX.R.nextFloat(); }
   private static Vec3 perp(Vec3 n) { return Math.abs(n.y) > 0.92 ? new Vec3(1, 0, 0) : n.cross(Y).normalize(); }
   private static Vec3 mid(LivingEntity e, float p) { return e.getPosition(p).add(0, e.getBbHeight() * 0.55, 0); }
   private static LivingEntity who(int id) { return MC.level != null && MC.level.getEntity(id) instanceof LivingEntity l ? l : null; }
   private static boolean own(LivingEntity e) { return e == MC.getCameraEntity() && MC.options.getCameraType().isFirstPerson(); }
   private static double far(Vec3 at) { return MC.gameRenderer.getMainCamera().getPosition().distanceTo(at); }
   /** how many of a thing: his own setting, then the distance, then the game's particle setting and the frame rate */
   private static int n(Vec3 at, double k) { return CineFX.amount(k * GarouTune.power() * Mth.clamp(1.25 - far(at) / 56, 0.12, 1)); }
   private static boolean near(Vec3 at) { return far(at) < (GarouTune.level() == 0 ? 20 : 48); }
   private static void later(int ticks, Runnable what) { int[] k = {0}; CineFX.add(ticks + 1, (b, t) -> {}, () -> { if (++k[0] == ticks) what.run(); }); }
   private static int mix(int a, int b, double k) { return IchigoFX.mix(a, b, (float)k); }
   static int[] pal(int f) { return P[Mth.clamp(f - 90, 0, 7)]; }

   private static int form(LivingEntity e) {
      if (e == null) return 90;
      Client.View v = Client.VIEWS.get(e.getId());
      int f = v != null ? v.form() : e instanceof Rival q ? q.form() : 90;
      return Garou.is(f) ? f : 90;
   }
   /** what he has taken from another keeps a shade of the other's colour, in his own material */
   private static int[] tone(LivingEntity e, int f) {
      int k = echoing(e), of = k >>> 8;
      if (k <= 0 || Garou.is(of)) return Garou.is(of) && k > 0 ? pal(of) : pal(f);
      int[] c = pal(f);
      int o = CineFX.color(of);
      return new int[]{mix(c[0], mix(0, o, 0.25), 0.5), mix(c[1], o, 0.62), mix(c[2], o, 0.4), c[3]};
   }
   static int echoing(LivingEntity e) {
      if (e == null || MC.level == null) return 0;
      long[] k = echoes.get(e);
      return k == null || k[1] < MC.level.getGameTime() ? 0 : (int)k[0];
   }
   private static void flash(Vec3 at, int color, int ticks) { if (GarouTune.flash()) WangLens.ink(at, color, ticks); }
   private static void spray(Vec3 at, Vec3 way, double wide, double speed, double count, int[] c, int life, float fall) {
      for (int i = n(at, count); i > 0; i--) CineFX.spark(at.add(CineFX.ball().scale(0.1)), way.scale(speed * (0.35 + rnd())).add(CineFX.ball().scale(wide * (0.4 + rnd()))), 0.022F + 0.03F * rnd(), 1.5F, life + CineFX.R.nextInt(6), c[i % 3 == 0 ? 3 : i % 3], fall);
   }
   private static void smoke(Vec3 at, double wide, double count, int col, float size, int life, float alpha, double up) {
      for (int i = n(at, count); i > 0; i--) CineFX.puff(at.add(CineFX.ball().scale(wide)), CineFX.ball().scale(0.04).add(0, up, 0), size * (0.6F + 0.7F * rnd()), size * 0.06F, life + CineFX.R.nextInt(10), col, alpha);
   }
   private static void shade(LivingEntity e, int life, int col, float alpha) { if (e != null && !own(e) && GarouTune.level() > 0 && near(e.position())) CineFX.ghost(e, null, life, col, alpha); }

   // ------------------------------------------------------------------ the skeleton is asked where the hands are
   private static final int RIGHT = 0, LEFT = 1, HEEL = 2, HEEL2 = 3, EXTRA = 4, EXTRA2 = 5, WING = 6, WING2 = 7, EYE = 8, EYE2 = 9, LIMBS = 10, KEEP = 96;
   private static final Map<String, Integer> INDEX = Map.of("rightHand", 0, "leftHand", 1, "rightFoot", 2, "leftFoot", 3, "rightExtraHand", 4, "leftExtraHand", 5, "rightWingTip", 6, "leftWingTip", 7, "head", 8);
   private static final class Trace {
      final Vec3[][] p = new Vec3[LIMBS][KEEP];
      final float[][] t = new float[LIMBS][KEEP];
      final int[] n = new int[LIMBS];
      final boolean[] down = new boolean[2];
      int form, seen;
      Vec3 was;

      void put(int k, Vec3 at, float now) {
         int last = (n[k] + KEEP - 1) % KEEP;
         if (n[k] > 0 && now - t[k][last] < 0.02F && now >= t[k][last]) { p[k][last] = at; return; }
         if (n[k] > 0 && (now < t[k][last] || now - t[k][last] > 8)) n[k] = 0;
         p[k][n[k] % KEEP] = at;
         t[k][n[k] % KEEP] = now;
         if (++n[k] >= KEEP * 1000) n[k] = KEEP;
      }
      Vec3 at(int k) { return n[k] == 0 ? null : p[k][(n[k] + KEEP - 1) % KEEP]; }
      List<Vec3> between(int k, float from, float to) {
         List<Vec3> l = new ArrayList<>();
         for (int i = Math.max(0, n[k] - KEEP); i < n[k]; i++) if (t[k][i % KEEP] >= from && t[k][i % KEEP] <= to) l.add(p[k][i % KEEP]);
         return l;
      }
   }
   private static final Map<LivingEntity, Trace> TRACES = new WeakHashMap<>();
   private static Trace open;
   private static float now;

   static void begin(LivingEntity e, int f, float partial) {
      open = null;
      if (e == null || CineFX.capturing() || MC.level == null || e.level() != MC.level || !LuffyFX.viewed()) return;
      open = TRACES.computeIfAbsent(e, k -> new Trace());
      open.form = f;
      open.seen = e.tickCount;
      now = e.tickCount + partial;
   }
   static void end() { open = null; }
   static void note(PoseStack pose, GeoBone b) {
      if (open == null) return;
      Integer k = INDEX.get(b.getName());
      if (k == null) return;
      PoseStack s = new PoseStack();
      s.last().pose().set(pose.last().pose());
      RenderUtils.prepMatrixForBone(s, b);
      float x = b.getPivotX(), y = b.getPivotY(), z = b.getPivotZ();
      if (k == EYE) {
         open.put(EYE, LuffyFX.world(s.last().pose(), (x - 0.85F) / 16, (y + 2.55F) / 16, (z - 2.05F) / 16), now);
         open.put(EYE2, LuffyFX.world(s.last().pose(), (x + 0.85F) / 16, (y + 2.55F) / 16, (z - 2.05F) / 16), now);
         return;
      }
      float side = Math.signum(x);
      if (k >= WING) { x += side * 9; y += 2; z += 2; }
      else y -= k < 2 || k > 3 ? 2 : 0.9F;
      open.put(k, LuffyFX.world(s.last().pose(), x / 16, y / 16, z / 16), now);
   }
   private static Vec3 limb(LivingEntity e, int k, Vec3 or) {
      Trace q = TRACES.get(e);
      Vec3 p = q == null || e.tickCount - q.seen > 2 || own(e) ? null : q.at(k);
      return p == null || or != null && p.distanceToSqr(or) > 36 ? or : p;
   }
   private static Vec3 hand(S s, int k) { return limb(s.e, k, s.p(0.75, k == HEEL || k == HEEL2 ? 0.6 : 1.3, k == LEFT ? -0.25 : 0.25)); }

   /** rounds off the corners between two frames, so a slow computer sees a curve too */
   private static List<Vec3> smooth(List<Vec3> p, int max) {
      if (p.size() < 3) return p;
      int each = Math.max(1, Math.min(5, max / p.size()));
      if (each == 1) return p;
      List<Vec3> o = new ArrayList<>();
      for (int i = 0; i + 1 < p.size(); i++) {
         Vec3 a = p.get(Math.max(0, i - 1)), b = p.get(i), c = p.get(i + 1), d = p.get(Math.min(p.size() - 1, i + 2));
         for (int j = 0; j < each; j++) {
            double t = j / (double)each, t2 = t * t, t3 = t2 * t;
            o.add(a.scale(-0.5 * t3 + t2 - 0.5 * t).add(b.scale(1.5 * t3 - 2.5 * t2 + 1)).add(c.scale(-1.5 * t3 + 2 * t2 + 0.5 * t)).add(d.scale(0.5 * t3 - 0.5 * t2)));
         }
      }
      o.add(p.get(p.size() - 1));
      return o;
   }

   private interface Bend { Vec3 at(Vec3 p, Vec3 along, Vec3 side, float q); }
   /** one unbroken strip that always shows its broad side: old end thin and faint, young end full, with a drawn point */
   private static void strip(Brush b, RenderType k, List<Vec3> p, float w, float u0, float u1, int col, float a, Bend bend) {
      int m = p.size();
      if (m < 2 || a < 0.01F || w <= 0) return;
      VertexConsumer o = b.out.getBuffer(k);
      Vec3 l1 = null, l2 = null, keep = null;
      float lu = 0, la = 0;
      for (int i = 0; i < m; i++) {
         float q = i / (float)(m - 1);
         Vec3 c = p.get(i), d = p.get(Math.min(m - 1, i + 1)).subtract(p.get(Math.max(0, i - 1)));
         if (d.lengthSqr() < 1e-8) { if (keep == null) continue; d = keep; }
         d = d.normalize();
         keep = d;
         Vec3 s = d.cross(c.subtract(b.eye));
         if (s.lengthSqr() < 1e-8) continue;
         s = s.normalize();
         if (bend != null) c = bend.at(c, d, s, q);
         float fat = w * (float)(Math.pow(q, 0.7) * (q > 0.86F ? Math.sqrt(Math.max(0, 1 - Math.pow((q - 0.86) / 0.14, 2) * 0.86)) : 1)), al = a * (float)Math.pow(q, 0.8) * sat((c.distanceTo(b.eye) - 0.35) / 0.6), u = Mth.lerp(q, u0, u1);
         Vec3 h1 = c.add(s.scale(fat)), h2 = c.subtract(s.scale(fat));
         if (l1 != null) { b.v(o, l1.x, l1.y, l1.z, lu, 0.02F, col, la); b.v(o, h1.x, h1.y, h1.z, u, 0.02F, col, al); b.v(o, h2.x, h2.y, h2.z, u, 0.98F, col, al); b.v(o, l2.x, l2.y, l2.z, lu, 0.98F, col, la); }
         l1 = h1; l2 = h2; lu = u; la = al;
      }
   }
   private static float length(List<Vec3> p) { double l = 0; for (int i = 1; i < p.size(); i++) l += p.get(i).distanceTo(p.get(i - 1)); return (float)l; }

   /** what a limb leaves behind it, in the material of the form */
   private static void paint(Brush b, int f, List<Vec3> p, float k, float a, float t, int[] c) {
      float l = length(p);
      a *= sat(l / 0.55);
      if (a < 0.01F) return;
      switch (f) {
         case 90 -> { // water: a dark body, light running along it, a bright lip
            strip(b, POOL, p, 0.30F * k, -t * 0.09F, l * 0.35F - t * 0.09F, mix(c[0], c[1], 0.45), a * 0.75F, null);
            strip(b, WATER, p, 0.27F * k, -t * 0.16F, l * 0.45F - t * 0.16F, c[1], a, null);
            strip(b, WATER, p, 0.15F * k, 0.4F - t * 0.24F, l * 0.7F - t * 0.24F, c[2], a, (v, d, s, q) -> v.add(s.scale(0.10 * k * Math.sin(q * 9 + t * 0.7))));
            strip(b, CineFX.STREAK, p, 0.045F * k, 0, 1, c[3], a, null);
         }
         case 91 -> { // the air is torn, and it bleeds light
            strip(b, RIP, p, 0.34F * k, 0, 1, c[0], a * 0.9F, null);
            strip(b, TEAR, p, 0.26F * k, 0, 1, c[1], a, null);
            strip(b, TEAR, p, 0.13F * k, 0.1F, 1.1F, c[2], a, (v, d, s, q) -> v.add(s.scale(0.09 * k)));
            strip(b, CineFX.STREAK, p, 0.032F * k, 0, 1, c[3], a, null);
         }
         case 92 -> { // three claws
            strip(b, TEAR, p, 0.30F * k, 0, 1, c[1], a * 0.42F, null);
            for (int i = -1; i <= 1; i++) { double o = i * 0.125 * k; float w = k * (i == 0 ? 1 : 0.75F); strip(b, RIP, p, 0.075F * w, 0, 1, c[0], a, (v, d, s, q) -> v.add(s.scale(o * (0.35 + 0.65 * q)))); strip(b, CineFX.STREAK, p, 0.042F * w, 0, 1, c[2], a, (v, d, s, q) -> v.add(s.scale(o * (0.35 + 0.65 * q)))); }
         }
         case 93 -> { // a current wound round the arm
            strip(b, POOL, p, 0.24F * k, -t * 0.1F, l * 0.4F - t * 0.1F, c[0], a * 0.85F, null);
            strip(b, WATER, p, 0.20F * k, -t * 0.2F, l * 0.5F - t * 0.2F, c[1], a, null);
            for (int i = 0; i < 3; i++) { double ph = i * 2.094 - t * 0.8; float w = k; strip(b, CineFX.STREAK, p, 0.04F * k, 0, 1, c[i == 0 ? 3 : 2], a, (v, d, s, q) -> { double x = ph + q * l * 3.2; return v.add(s.scale(Math.cos(x) * 0.24 * w * q)).add(d.cross(s).scale(Math.sin(x) * 0.24 * w * q)); }); }
         }
         case 94 -> { // a black stroke with violet burning at its edges
            strip(b, RIP, p, 0.21F * k, 0, 1, 0x05010B, a, null);
            for (int i = -1; i <= 1; i += 2) { double o = i * 0.115 * k; strip(b, CineFX.STREAK, p, 0.038F * k, 0, 1, c[i < 0 ? 1 : 2], a, (v, d, s, q) -> v.add(s.scale(o * Math.sin(Math.PI * Math.min(1, q * 1.08))))); }
            strip(b, TEAR, p, 0.17F * k, 0, 1, c[1], a * 0.6F, null);
         }
         case 95 -> { // not a line but a displaced weight of air
            strip(b, RIP, p, 0.52F * k, 0, 0.8F, c[0], a * 0.62F, null);
            strip(b, TEAR, p, 0.44F * k, 0, 0.8F, c[1], a * 0.55F, null);
            strip(b, CineFX.STREAK, p, 0.10F * k, 0, 1, c[2], a * 0.6F, null);
         }
         case 96 -> { // the barbs of a feather
            strip(b, TEAR, p, 0.30F * k, 0, 1, c[1], a * 0.6F, null);
            for (int i = 0; i < 5; i++) { double o = (i - 2) * 0.085 * k; strip(b, CineFX.STREAK, p, (i == 2 ? 0.045F : 0.026F) * k, 0, 1, i == 2 ? c[3] : c[2], a * (i == 2 ? 1 : 0.8F), (v, d, s, q) -> v.add(s.scale(o * q)).subtract(d.scale(Math.abs(o) * 1.6))); }
         }
         default -> { // the night sky, seen through the place where his hand has been
            strip(b, SKY, p, 0.27F * k, 0.2F + t * 0.004F, 0.2F + l * 0.13F + t * 0.004F, 0xFFFFFF, a * 0.8F, null);
            strip(b, VORTEX, p, 0.24F * k, 0.1F - t * 0.03F, 0.1F + l * 0.3F - t * 0.03F, c[1], a * 0.55F, null);
            for (int i = -1; i <= 1; i += 2) { double o = i * 0.27 * k; strip(b, CineFX.STREAK, p, 0.045F * k, 0, 1, c[i < 0 ? 1 : 2], a, (v, d, s, q) -> v.add(s.scale(o * Math.pow(q, 0.7)))); }
            strip(b, CineFX.STREAK, p, 0.022F * k, 0, 1, c[3], a * 0.8F, null);
         }
      }
   }

   /** from now on, for a few ticks, this limb draws */
   private static void stroke(LivingEntity e, int f, int limb, int run, float size, int[] c) {
      if (e == null || !near(e.position())) return;
      float from = e.tickCount;
      int life = run + 6, sub = GarouTune.level() == 0 ? 14 : 34;
      int[] k = {0};
      CineFX.add(life, (b, t) -> {
         Trace q = TRACES.get(e);
         if (q == null || own(e) || e.isRemoved()) return;
         float at = e.tickCount + b.partial, out = 1 - sat((t - run) / 6);
         // the tail burns down towards the hand
         List<Vec3> p = smooth(q.between(limb, Math.max(from, at - 6.5F * (0.4F + 0.6F * out)), from + run), sub);
         // drawn longer than it was, the way a pencil exaggerates: the young end stays on the knuckles
         if (p.size() > 1) { Vec3 tip = p.get(p.size() - 1); double wide = limb < 2 || limb > 3 && limb < 6 ? 1.35 : 0.55; for (int i = 0; i < p.size() - 1; i++) { Vec3 o = p.get(i).subtract(tip); p.set(i, tip.add(o.scale(1 + wide * Math.min(1, 1.1 / (0.3 + o.length()))))); } paint(b, f, p, size * (limb > 5 ? 1 : 0.72F), out, t, c); }
      }, () -> {
         if (++k[0] > run || own(e)) return;
         Trace q = TRACES.get(e);
         Vec3 p = q == null ? null : q.at(limb);
         if (p == null || p.distanceToSqr(e.position()) > 30) return;
         Vec3 v = q.n[limb] > 3 ? p.subtract(q.p[limb][(q.n[limb] + KEEP - 3) % KEEP]) : Vec3.ZERO;
         if (v.lengthSqr() < 0.01) return;
         v = v.normalize();
         switch (f) {
            case 90 -> { for (int i = n(p, 1.6); i > 0; i--) CineFX.spark(p, v.scale(0.16).add(CineFX.ball().scale(0.08)), 0.03F, 1.1F, 12, c[2], 0.03F); }
            case 94 -> { if (k[0] % 2 == 0) zap(p, p.subtract(v.scale(0.7)).add(CineFX.ball().scale(0.35)), 0.10F, 4, c); }
            case 95 -> smoke(p, 0.15, 0.8, 0x7E756C, 0.28F, 12, 0.35F, 0);
            case 97 -> { for (int i = n(p, 1.2); i > 0; i--) star(p.add(CineFX.ball().scale(0.22)), v.scale(0.03).add(CineFX.ball().scale(0.02)), 0.09F + 0.10F * rnd(), 14 + CineFX.R.nextInt(8), c); }
            default -> {}
         }
      });
   }
   private static void stroke(S s, char limb, int run, float size) {
      int f = s.f;
      int[] c = tone(s.e, f), l = switch (limb) { case 'R' -> new int[]{0}; case 'L' -> new int[]{1}; case 'r' -> new int[]{2}; case 'l' -> new int[]{3}; case 'A' -> new int[]{4}; case 'B' -> new int[]{5}; case 'W' -> new int[]{6, 7}; case 'D' -> new int[]{0, 1, 4, 5}; default -> new int[]{0, 1}; };
      if (s.own) { // inside his own eyes the skeleton is not drawn: the same material on an arc before him
         boolean kick = l[0] == 2 || l[0] == 3, left = l[0] == 1 || l[0] == 3 || l[0] == 5;
         double q = left ? -1 : 1;
         Vec3 y = s.side.scale(q * 0.86).add(0, kick ? -0.5 : -0.28, 0), at = s.at.add(0, kick ? 0.95 : 1.28, 0);
         int kind = f;
         CineFX.add(run + 3, (b, t) -> { List<Vec3> p = new ArrayList<>(); float h = ease(t / 3.4), z = sat((t - 2) / (run + 1)) * 0.8F; Vec3 o = s.e.getPosition(b.partial).add(at.subtract(s.at)); for (int i = 0; i <= 16; i++) { double a = Mth.lerp(z + (h - z) * i / 16.0, 1.35, -0.18); p.add(o.add(s.way.scale(Math.cos(a) * 1.35)).add(y.scale(Math.sin(a) * 1.35))); } if (h > z) paint(b, kind, p, size * 0.8F, 0.8F * (1 - sat((t - 3) / (run))), t, c); });
         return;
      }
      for (int i : l) stroke(s.e, f, i, run, size, c);
   }

   // ------------------------------------------------------------------ materials
   private static void quad(Brush b, RenderType k, Vec3 p, Vec3 q, Vec3 r, Vec3 s, float u0, float v0, float u1, float v1, int c, float a0, float a1) { WangFX.quad(b, k, p, q, r, s, u0, v0, u1, v1, c, a0, a1); }
   private static void zap(Vec3 a, Vec3 b, float w, int life, int[] c) { WangFX.arcs(p -> a, p -> b, w, life, c[1], c[3]); }
   private static void zaps(Vec3 at, double r, double count, float w, int life, int[] c) { for (int i = n(at, count); i > 0; i--) zap(at.add(CineFX.ball().scale(r * 0.15)), at.add(CineFX.ball().normalize().scale(r * (0.6 + 0.5 * rnd()))), w, life + CineFX.R.nextInt(4), c); }
   private static void star(Vec3 at, Vec3 v, float size, int life, int[] c) {
      float turn = rnd() * 1.5F;
      int seed = CineFX.R.nextInt(999);
      CineFX.add(life, (b, t) -> { float a = Math.min(1, t / 3) * sat((life - t) / 6) * (0.65F + 0.35F * Mth.sin(t * 1.1F + seed)); Vec3 p = at.add(v.scale(t)); b.board(CineFX.FLARE, p, size, turn, seed % 3 == 0 ? c[2] : c[3], a); b.board(CineFX.GLOW, p, size * 0.8F, 0, c[1], a * 0.7F); });
   }
   /** pressure: a torn ring, thick on the outside */
   private static void press(Vec3 at, Vec3 nor, float size, int life, int[] c, float alpha) {
      float turn = rnd() * 6;
      CineFX.add(life, (b, t) -> { float k = ease(t / life), a = alpha * (1 - t / life), s = size * (0.14F + 0.86F * k); b.disc(HUSH, at, nor, s * 1.05F, turn, c[0], a * 0.62F); b.disc(PRESS, at, nor, s, turn, c[1], a); b.disc(PRESS, at, nor, s * 0.86F, -turn, c[2], a * 0.7F); });
   }
   /** the drawn frame of contact: strokes of ink that leave the middle open */
   private static void inked(Vec3 at, float size, int life, int[] c) {
      if (GarouTune.level() == 0) return;
      float turn = rnd() * 6;
      CineFX.add(life, (b, t) -> { float a = 1 - sat((t - 1) / (life - 1)), s = size * (0.62F + 0.38F * ease(t / 3)); b.board(STAR, at, s * 1.06F, turn, c[0], a); b.board(GLINT, at, s * 0.82F, turn + 0.09F, c[2], a); });
   }
   private static void gash(Vec3 at, Vec3 x, Vec3 y, float size, int life, int[] c) {
      CineFX.add(life, (b, t) -> { float in = ease(t / 2), a = sat((life - t) / (life * 0.6)); Vec3 h = x.normalize().scale(size * in), v = y.normalize().scale(size * 0.62); b.plane(CLAW, at, h.scale(1.04), v.scale(1.16), c[1], a * 0.55F); b.plane(GASH, at, h, v, c[0], a); b.plane(CLAW, at, h.scale(0.96), v.scale(0.98), c[2], a * (t < 3 ? 1 : 0.65F)); });
   }
   private static void gash(Vec3 at, Vec3 way, float size, int life, int[] c) { double q = rnd() * 6.28; Vec3 x = perp(way), y = way.cross(x); gash(at, x.scale(Math.cos(q)).add(y.scale(Math.sin(q))), y.scale(Math.cos(q)).subtract(x.scale(Math.sin(q))), size, life, c); }
   private static void whirl(Vec3 at, Vec3 nor, float from, float to, int life, int[] c, float spin, float alpha) {
      CineFX.add(life, (b, t) -> { float k = ease(t / life), a = alpha * Math.min(1, t / 3) * sat((life - t) / (life * 0.45)), s = Mth.lerp(k, from, to); b.disc(MAW, at, nor, s * 1.05F, t * spin * 0.8F, c[0], a * 0.9F); b.disc(VORTEX, at, nor, s, t * spin, c[1], a); b.disc(VORTEX, at.add(nor.scale(0.05)), nor, s * 0.66F, t * spin * 1.7F, c[2], a * 0.85F); });
   }
   /** a wall that runs outwards: splashing water, dust or wind */
   private static void crown(Vec3 at, float r0, float r1, float tall, int life, RenderType k, int col, float alpha, float lean) {
      int seed = CineFX.R.nextInt(999), m = GarouTune.level() == 0 ? 14 : 26;
      CineFX.add(life, (b, t) -> {
         float q = ease(t / life), r = Mth.lerp(q, r0, r1), h = tall * (float)Math.sin(Math.PI * Math.pow(sat(t / life), 0.62)), a = alpha * sat((life - t) / (life * 0.55));
         Vec3 l0 = null, l1 = null;
         for (int i = 0; i <= m; i++) {
            double an = i * Math.PI * 2 / m;
            float x = 0.7F + 0.6F * hash(seed + i % m);
            Vec3 d = new Vec3(Math.cos(an), 0, Math.sin(an)), p0 = at.add(d.scale(r)), p1 = at.add(d.scale(r + lean * h * x)).add(0, h * x, 0);
            if (l0 != null) quad(b, k, l0, p0, p1, l1, i * 0.22F, 0.55F, (i + 1) * 0.22F, 0.03F, col, a, a);
            l0 = p0; l1 = p1;
         }
      });
   }
   /** threads wound round a way through the air */
   private static void helix(Vec3 a, Vec3 d, float r0, float r1, float turns, int arms, int life, float spin, float w, int[] c, float alpha) {
      Vec3 z = d.normalize(), x = perp(z), y = z.cross(x);
      int m = 22;
      CineFX.add(life, (b, t) -> {
         float in = ease(t / Math.min(6, life * 0.5)), tail = sat((t - life * 0.45) / (life * 0.55)), al = alpha * (1 - tail * tail);
         for (int j = 0; j < arms; j++) {
            List<Vec3> p = new ArrayList<>();
            for (int i = 0; i <= m; i++) { double u = tail * 0.6 + (in - tail * 0.6) * i / m, an = j * Math.PI * 2 / arms + u * turns * 6.283 - t * spin; float r = Mth.lerp((float)u, r0, r1); p.add(a.add(d.scale(u)).add(x.scale(Math.cos(an) * r)).add(y.scale(Math.sin(an) * r))); }
            strip(b, POOL, p, w * 1.5F, -t * 0.1F, 1.6F - t * 0.1F, c[0], al * 0.7F, null);
            strip(b, WATER, p, w * 1.3F, -t * 0.2F, 1.6F - t * 0.2F, c[1], al, null);
            strip(b, CineFX.STREAK, p, w * 0.32F, 0, 1, c[j % 2 == 0 ? 3 : 2], al, null);
         }
      });
   }
   /** wind with a direction: torn strokes that fly the way the blow went */
   private static void gust(Vec3 at, Vec3 way, double wide, double len, int life, double count, int[] c, float w) {
      Vec3 z = way.normalize(), x = perp(z), y = z.cross(x);
      int m = Math.max(2, n(at, count)), seed = CineFX.R.nextInt(9999);
      CineFX.add(life, (b, t) -> {
         float q = ease(t / life), a = 1 - sat((t - life * 0.35) / (life * 0.65));
         for (int i = 0; i < m; i++) {
            double an = i * 2.4 + seed, r = wide * Math.sqrt(hash(seed + i)) * (0.55 + 0.45 * q), s = len * (0.65 + 0.6 * hash(seed + i + 50));
            Vec3 o = at.add(x.scale(Math.cos(an) * r)).add(y.scale(Math.sin(an) * r * 0.8)), h = o.add(z.scale(s * q + 0.5)), g = o.add(z.scale(s * Math.max(0, q * 1.5 - 0.62)));
            Vec3 k = z.cross(h.subtract(b.eye));
            if (k.lengthSqr() < 1e-6) continue;
            k = k.normalize().scale(w * (0.7 + 0.7 * hash(seed + i + 90)));
            float f = a * sat((h.distanceTo(b.eye) - 0.8) / 1.5);
            quad(b, RIP, g.add(k), h.add(k), h.subtract(k), g.subtract(k), 0, 0, 1, 1, c[0], f * 0.5F, f * 0.5F);
            quad(b, TEAR, g.add(k), h.add(k), h.subtract(k), g.subtract(k), 0, 0, 1, 1, c[i % 3 == 0 ? 3 : i % 3], f * 0.8F, f);
         }
      });
   }
   /** a blade of any material along an arc: x is ahead, y is where it opens to */
   private static void fan(RenderType dark, RenderType light, Vec3 at, Vec3 x, Vec3 y, double a0, double a1, float r0, float r1, float grow, int life, int[] c, float alpha) {
      int m = GarouTune.level() == 0 ? 12 : 24;
      CineFX.add(life, (b, t) -> {
         float head = ease(t / 3), tail = sat((t - 2) / (life - 2.0)) * 0.7F, out = alpha * (1 - sat((t - life * 0.4) / (life * 0.6))), g = grow * ease(t / life);
         if (head <= tail) return;
         for (int l = 0; l < 3; l++) {
            Vec3 lo = null, li = null;
            float lu = 0, in = l == 2 ? Mth.lerp(0.55F, r0, r1) : r0;
            for (int i = 0; i <= m; i++) {
               float u = tail + (head - tail) * i / m, w = (float)Math.sin(Math.PI * Math.pow(u, 1.2)) * 0.93F + 0.07F;
               double a = a0 + (a1 - a0) * u;
               Vec3 d = x.scale(Math.cos(a)).add(y.scale(Math.sin(a))), po = at.add(d.scale(r1 + g)), pi = at.add(d.scale(r1 + g - (r1 - in) * w));
               if (lo != null) quad(b, l == 0 ? dark : light, lo, po, pi, li, lu * 1.6F - t * 0.05F * l, 0.03F, u * 1.6F - t * 0.05F * l, 0.97F, l == 0 ? c[0] : l == 1 ? c[1] : c[2], out * (0.3F + 0.7F * lu), out * (0.3F + 0.7F * u));
               lo = po; li = pi; lu = u;
            }
         }
      });
   }
   private static void feathers(Vec3 at, Vec3 v, double wide, double count, int life, int[] c) {
      int m = n(at, count), seed = CineFX.R.nextInt(9999);
      if (m == 0) return;
      CineFX.add(life, (b, t) -> {
         float a = Math.min(1, t / 2) * sat((life - t) / (life * 0.5));
         for (int i = 0; i < m; i++) {
            double go = (1 - Math.exp(-t * 0.16)) / 0.16, s = hash(seed + i) * 6.28, sway = Math.sin(t * 0.32 + s) * 0.22;
            Vec3 d = new Vec3(Math.cos(i * 2.4 + s), 0.5 * hash(seed + i + 30) + 0.1, Math.sin(i * 2.4 + s)).scale(wide * (0.05 + 0.09 * hash(seed + i + 60)));
            Vec3 p = at.add(v.add(d).scale(go)).add(sway, -0.0045 * t * t * (0.4 + hash(seed + i + 80)), Math.cos(t * 0.27 + s) * 0.2);
            Vec3 x = new Vec3(Math.cos(t * 0.21 + s), Math.sin(t * 0.33 + s) * 0.7, Math.sin(t * 0.21 + s)).normalize().scale(0.16), y = x.cross(Y).normalize().scale(0.045);
            b.solid(p.subtract(x), p.add(y), p.add(x), p.subtract(y), i % 3 == 0 ? c[1] : c[0], a);
            b.plane(CineFX.STREAK, p, x.scale(1.2), y.scale(0.5), c[2], a * 0.7F);
         }
      });
   }
   /** a ball whose skin is the night sky */
   private static void ball(Brush b, Vec3 m, float size, float a, float flow, int[] c) {
      if (a < 0.01F || size < 0.04F) return;
      int U = 18, V = 10;
      VertexConsumer o = b.out.getBuffer(SKY);
      Vec3[][] g = new Vec3[V + 1][U + 1];
      for (int j = 0; j <= V; j++) for (int i = 0; i <= U; i++) { double la = j * Math.PI / V - Math.PI / 2, lo = i * Math.PI * 2 / U; g[j][i] = m.add(new Vec3(Math.cos(la) * Math.cos(lo), Math.sin(la), Math.cos(la) * Math.sin(lo)).scale(size)); }
      for (int j = 0; j < V; j++) for (int i = 0; i < U; i++) {
         // only the half that is turned to the eye, or the far side would shine through
         Vec3 q = g[j][i].add(g[j + 1][i + 1]).scale(0.5);
         if (q.subtract(m).dot(b.eye.subtract(q)) < -0.12 * size * size && b.eye.distanceTo(m) > size) continue;
         int[][] z = {{j, i}, {j, i + 1}, {j + 1, i + 1}, {j + 1, i}};
         for (int[] k : z) { Vec3 p = g[k[0]][k[1]]; b.v(o, p.x, p.y, p.z, k[1] * 2F / U + flow, k[0] * 1F / V + flow * 0.4F, 0xFFFFFF, a); }
      }
      b.board(CineFX.RING, m, size * 1.16F, 0, c[2], a * 0.9F);
   }
   private static void globe(java.util.function.Function<Float, Vec3> at, float from, float to, int life, int[] c, float alpha) {
      CineFX.add(life, (b, t) -> ball(b, at.apply(b.partial), Mth.lerp(ease(t / life), from, to), alpha * (1 - sat((t - life * 0.45) / (life * 0.55))), t * 0.01F, c));
   }
   private static void galaxy(java.util.function.Function<Float, Vec3> at, Vec3 nor, float size, int life, float spin, float alpha) {
      CineFX.add(life, (b, t) -> { float in = ease(t / (life * 0.3)), a = alpha * in * sat((life - t) / (life * 0.4)); Vec3 p = at.apply(b.partial); b.disc(HUSH, p, nor, size * in * 1.1F, 0, 0x05030F, a * 0.72F); float dim = size > 3 ? 0.42F : size > 1.7F ? 0.6F : 0.78F; b.disc(GALAXY, p, nor, size * in, t * spin, 0xC9BEFF, a * dim); b.disc(GALAXY, p.add(nor.normalize().scale(0.04)), nor, size * in * 0.7F, t * spin * 1.4F, 0x7C86FF, a * dim * 0.55F); });
   }
   /** a hole here and a hole there: through it one sees another sky */
   private static void gate(java.util.function.Function<Float, Vec3> at, Vec3 nor, float size, int life, int[] c) {
      Vec3 z = nor.normalize(), x = perp(z), y = z.cross(x);
      int seed = CineFX.R.nextInt(999);
      CineFX.add(life, (b, t) -> {
         float in = ease(t / 3.5), out = sat((life - t) / 4), r = size * in * (0.35F + 0.65F * out), a = Math.min(1, t) * Math.min(1, out * 1.6F);
         Vec3 p = at.apply(b.partial);
         VertexConsumer o = b.out.getBuffer(SKY);
         int m = 20;
         for (int i = 0; i < m; i += 1) {
            double q0 = i * Math.PI * 2 / m, q1 = (i + 1) * Math.PI * 2 / m;
            Vec3 e0 = p.add(x.scale(Math.cos(q0) * r)).add(y.scale(Math.sin(q0) * r)), e1 = p.add(x.scale(Math.cos(q1) * r)).add(y.scale(Math.sin(q1) * r));
            // the sky in it hangs with the eye, not with the hole
            Vec3 look = p.subtract(b.eye).normalize();
            float u = (float)(look.x + look.z) * 0.4F + seed * 0.13F, v = (float)look.y * 0.4F;
            b.v(o, p.x, p.y, p.z, u, v, 0xFFFFFF, a);
            b.v(o, e0.x, e0.y, e0.z, u + (float)Math.cos(q0) * 0.16F, v + (float)Math.sin(q0) * 0.16F, 0xFFFFFF, a);
            b.v(o, e1.x, e1.y, e1.z, u + (float)Math.cos(q1) * 0.16F, v + (float)Math.sin(q1) * 0.16F, 0xFFFFFF, a);
            b.v(o, p.x, p.y, p.z, u, v, 0xFFFFFF, a);
         }
         b.disc(VORTEX, p, z, r * 1.24F, t * 0.42F, c[1], a);
         b.disc(CineFX.RING, p, z, r * 1.13F, 0, c[3], a);
         b.disc(CineFX.RING, p.subtract(z.scale(0.05)), z, r * 1.34F, 0, c[1], a * 0.7F);
      });
      WangLens.ripple(at.apply(1F), size * 3.2F, 0.8F, 10);
   }
   private static void drops(Vec3 at, Vec3 way, double speed, double count, int[] c) { for (int i = n(at, count); i > 0; i--) CineFX.spark(at, way.scale(speed * (0.3 + rnd())).add(CineFX.ball().scale(0.17)).add(0, 0.10, 0), 0.028F + 0.03F * rnd(), 1.2F, 15 + CineFX.R.nextInt(9), c[1 + i % 3], 0.034F); }
   private static void splash(Vec3 at, float k, int[] c) {
      crown(at, 0.2F, 1.7F * k, 0.9F * k, 13, POOL, mix(c[0], c[1], 0.4), 0.7F, 0.5F);
      crown(at, 0.2F, 1.8F * k, 1.05F * k, 13, WATER, c[2], 0.95F, 0.55F);
      drops(at.add(0, 0.2, 0), Y, 0.3 * k, 12 * k, c);
   }
   private static void boulders(Vec3 at, double r, double count, double up) {
      for (int i = n(at, count); i > 0; i--) { double a = rnd() * 6.283, d = r * (0.35 + 0.75 * rnd()); Vec3 p = CineFX.under(at.add(Math.cos(a) * d, 0.8, Math.sin(a) * d)); CineFX.Chunk k = CineFX.chunk(CineFX.ground(p), p.add(0, 0.2, 0), new Vec3(Math.cos(a) * 0.05, up * (0.6 + 0.7 * rnd()), Math.sin(a) * 0.05), 0.35F + 0.5F * rnd(), 40 + CineFX.R.nextInt(26)); if (k != null) k.spin *= 0.5F; }
   }

   // ------------------------------------------------------------------ a blow that lands
   static void blow(Vec3 at, Vec3 dir, int power, int f) {
      if (power == 4 || CineFX.capturing()) return;
      hit(at, dir, power, f, pal(f));
   }
   private static void hit(Vec3 at, Vec3 dir, int power, int f, int[] c) {
      Vec3 way = dir.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : dir.normalize(), g = CineFX.under(at);
      boolean low = at.y - g.y < 1.7;
      float k = power >= 5 ? 0.85F : power >= 3 ? 1.3F : power == 2 ? 0.95F : 0.66F;
      Vec3 x = perp(way), up = way.cross(x);
      switch (f) {
         case 90 -> { // the blow goes through him like a wave through a lake
            for (int i = 0; i < (power >= 3 ? 3 : 2); i++) { int j = i; Vec3 p = at.add(way.scale(0.35 * i)); later(1 + i * 2, () -> CineFX.add(9, (b, t) -> { float q = ease(t / 9), a = 1 - t / 9; b.disc(CineFX.RING, p, way, k * (0.25F + (0.9F - j * 0.2F) * q), 0, c[j == 0 ? 3 : 2], a * 0.9F); })); }
            drops(at, way, 0.34 * k, 9 * k, c);
            if (power >= 3) { fan(POOL, WATER, at.subtract(way.scale(0.5)), way, up.scale(rnd() < 0.5 ? 1 : -1).add(x.scale(0.4)).normalize(), -0.9, 1.1, 0.5F, 1.35F, 0.7F, 10, c, 0.9F); if (low) splash(g.add(way.scale(0.4)), 0.7F, c); }
         }
         case 91 -> { inked(at, 0.75F * k, 5, c); press(at, way, 1.05F * k, 7, c, 0.9F); gust(at, way, 0.35 * k, 1.9 * k, 7, 5 * k, c, 0.10F); spray(at, way, 0.2, 0.55 * k, 8 * k, c, 7, 0.012F); }
         case 92 -> { gash(at.subtract(way.scale(0.1)), MC.gameRenderer.getMainCamera().getPosition().subtract(at).normalize(), 0.95F * k, power >= 3 ? 12 : 9, c); spray(at, way, 0.24, 0.45 * k, 8 * k, c, 9, 0.02F); if (power >= 3) gust(at, way, 0.5, 2.2, 8, 6, c, 0.08F); }
         case 93 -> { whirl(at, way, 0.2F, 1.25F * k, 10, c, power % 2 == 0 ? -0.85F : 0.85F, 0.95F); spray(at, way, 0.16, 0.5 * k, 6 * k, c, 9, 0); if (power >= 3) helix(at.subtract(way.scale(0.2)), way.scale(2.2 * k), 0.15F, 0.75F, 1.3F, 3, 10, 0.7F, 0.08F, c, 1); }
         case 94 -> { // a point; then everything behind the point
            CineFX.add(5, (b, t) -> { float a = 1 - t / 5; b.board(CineFX.FLARE, at, 0.85F * k * (0.4F + a), 0.78F, c[3], a); b.board(CineFX.GLOW, at, 0.5F * k, 0, c[1], a); });
            Vec3 out = at.add(way.scale(0.7));
            zaps(out, 1.15 * k, 3 + 2 * k, 0.17F, 5, c);
            if (power >= 2) WangFX.glass(out, way, 0.55F * k, 10, 94);
            if (power >= 3) { CineFX.add(8, (b, t) -> { float a = 1 - t / 8; List<Vec3> p = List.of(at, at.add(way.scale(1.8 * ease(t / 3))), at.add(way.scale(3.4 * ease(t / 3)))); strip(b, RIP, p, 0.6F * a, 0, 1, 0x05010B, a, null); strip(b, TEAR, p, 0.42F * a, 0, 1, c[1], a, null); }); }
         }
         case 95 -> { // the whole body of the other gives way at once
            press(at, way, 1.7F * k, 9, c, 1); later(2, () -> press(at.add(way.scale(0.5)), way, 2.3F * k, 9, c, 0.6F));
            smoke(at, 0.3, 4 * k, 0x8C8278, 0.5F, 16, 0.45F, 0.01);
            if (low && power >= 2) { WangFX.dust(g, 1.1F * k, (int)(6 * k)); WangFX.rubble(g, 1.1F * k, (int)(4 * k)); }
            if (power >= 3) inked(at, 1.5F, 5, c);
         }
         case 96 -> { fan(RIP, TEAR, at.subtract(way.scale(0.7)), way, up.scale(0.8).add(x.scale(rnd() < 0.5 ? 0.7 : -0.7)).normalize(), -1, 1, 0.8F, 1.25F * k, 0.8F, 8, c, 0.95F); feathers(at, way.scale(0.09), 1, 3 * k, 24, c); if (power >= 3) press(at, way, 1.6F, 8, c, 0.8F); }
         default -> { // for an instant there is a galaxy where the fist was
            galaxy(p -> at, way, 0.95F * k, power >= 3 ? 14 : 10, 0.4F, 1);
            for (int i = n(at, 5 * k); i > 0; i--) star(at.add(CineFX.ball().scale(0.2)), way.scale(0.10 * k).add(CineFX.ball().scale(0.09 * k)), 0.14F + 0.16F * rnd(), 10 + CineFX.R.nextInt(10), c);
            WangLens.ripple(at, 2.6F * k, 0.55F * k, 8);
            if (power >= 3) press(at, way, 1.9F, 9, c, 0.7F);
         }
      }
      float w = f == 95 ? 0.75F : f == 97 ? 0.55F : f == 90 ? 0.3F : 0.42F;
      WangLens.jolt(at, w * k);
      if (power >= 3 && f != 97) WangLens.ripple(at, f == 95 ? 5 : 3, f == 95 ? 1 : 0.55F, 9);
      if (power >= 3 && f != 90) WangLens.lines(at, 0.4F, 3);
   }

   // ------------------------------------------------------------------ the clock: which limb, at which tick (tools/garou_animations.py)
   private static final Map<String, String> CLOCK = new HashMap<>();
   private static void score(int f, String x) { for (String q : x.split(" ")) CLOCK.put(f + q.substring(0, q.indexOf(':')), q.substring(q.indexOf(':') + 1)); }
   static {
      score(90, "slash1:4R,8L slash2:4L,8R slash3:6L,11R slash4:5r,9L slash5:9H counter:3L,6R,10l wave:9R cross:7R,13L burst:6R,9L,12R,15L,18H grip:6R,10R smash:13R lunge:6R flurry:4R,6L,8R,10L,12R,14L,17r,21L signature:5H,9H,13H,20R ultimate:8R,11L,14R,17L,20R,23L,26r,33R execution:8L,14R,20r,30R,34L,38R,42L,46r,52H,58H,72R");
      score(91, "slash1:4R,8L slash2:4r,8R slash3:6l,11r slash4:5R,9r slash5:9H counter:6R,11L wave:9R cross:7R,13L grip:6R,9r,11l,13R smash:13R lunge:6R flurry:4R,6L,8R,10L,13R,15L,17r,21R signature:11R,15L ultimate:8R,12L,16R,20L,24r,32H execution:6R,10L,16R,22r,28L,34R,41R,56R,71R");
      score(92, "slash1:4R,8L slash2:4H,8r slash3:6R,11L slash4:5R,9L slash5:9H counter:6R,11L wave:9R cross:7H,13H burst:6H,9H,12H,15H,18H grip:6R,11R smash:13R lunge:6H flurry:4R,6L,8R,10L,12R,14L,17H,21H signature:6R,9L,13R ultimate:8H,11H,14H,17H,20H,23H,31H execution:8H,12R,15L,18R,26H,29H,32H,35H,38H,41H,44H,52H,70H");
      score(93, "slash1:4R,8L slash2:4r,8l slash3:6L,11R slash4:5l,9R slash5:9R counter:3L,6R,11R wave:9H cross:7R,13L burst:6H,9H,12H,15H,18H grip:6R,11R smash:13R lunge:6R flurry:4R,7L,10R,13L,16R,20R signature:11R ultimate:12H,16H,20H,32R execution:12H,16H,20H,28R,32L,36R,40L,44R,55H,61H,70R,77R");
      score(94, "slash1:3R,6L,9R slash2:3r,6L,9r slash3:5R,8L,12r slash4:4R,8l slash5:8R counter:5L,8R,11r wave:9R cross:7R,13L burst:4R,6L,8R,10L,12R,14L,18H grip:6R,11R smash:13R lunge:6R flurry:3R,5L,7R,9L,11R,13L,15R,17r,21R signature:11R ultimate:8R,10L,12R,14L,16r,19L,21R,23L,25R,32R execution:10L,14R,17L,20R,23L,26r,29R,32L,35R,38l,41L,44R,62R,72H");
      score(95, "slash1:6R slash2:6L slash3:8R slash4:7L slash5:11H counter:7L,12R wave:9R cross:7R,13L burst:6r,12l,18H grip:6H,11H smash:13H lunge:6R flurry:5R,9L,14R,20H signature:11H ultimate:13r,20l,29H execution:14r,24R,34H,40H,48H,56H,76R");
      score(96, "slash1:4R,6L,8A,10B slash2:4R,8L slash3:7R,12r slash4:5D slash5:9D counter:5R,8A,11r dash:4W,8W wave:9W cross:7W,13W burst:6D,9D,12D,15D,18D grip:6D,11D smash:6W,13D lunge:6D flurry:4R,6L,8A,10B,12R,14L,17A,21D signature:5W,11W ultimate:8W,15R,17L,20A,23B,33D execution:8R,11L,14A,17B,22D,27W,33W,39W,45W,51W,60R,63L,66A,69B,73D,80W,88D");
      score(97, "slash1:4R,8L slash2:4R,8r slash3:7L,12r slash4:5R,9L slash5:9R counter:3L,7R wave:9R cross:7R,13L burst:6R,15L grip:6R,11R smash:13R lunge:6R flurry:4R,7L,10R,13L,16R,21R signature:6L,11R,15R execution:10R,18R,24L,30R,36L,46R,66H");
   }

   /** the same clock moves the hands he sees in front of him: each form strikes with its own shape of hand */
   static void poses() {
      for (Map.Entry<String, String> e : CLOCK.entrySet()) {
         int f = Integer.parseInt(e.getKey().substring(0, 2)), n = 0;
         String ways = new String[]{"pru", "fdr", "rrd", "fpr", "fup", "dpd", "rfr", "ppu"}[f - 90];
         StringBuilder o = new StringBuilder();
         for (String q : e.getValue().split(",")) {
            int at = Integer.parseInt(q.substring(0, q.length() - 1));
            char w = e.getKey().endsWith("smash") ? 'd' : e.getKey().endsWith("grip") && n == 0 ? 'f' : ways.charAt(n % 3);
            switch (q.charAt(q.length() - 1)) {
               case 'R', 'A' -> o.append('R').append(at).append(w).append(';');
               case 'L', 'B' -> o.append('L').append(at).append(w).append(';');
               case 'r' -> o.append('L').append(at).append("u;");
               case 'l' -> o.append('R').append(at).append("u;");
               default -> o.append('R').append(at).append(w).append(";L").append(at).append(w).append(';');
            }
            n++;
         }
         Hands.acts(f, e.getKey().substring(2) + " " + o);
      }
      Hands.acts(91, "burst R2-9d;L2-9d;R12-17u;L12-17u");
      Hands.acts(93, "signature R2-8u;L2-8u;R11f");
      Hands.acts(97, "signature L6p;R11p;R15f", "ultimate R4-18u;L6-18u;R22-34p;L22-34p", "execution R10p;L18f;R24f;L30p;R36f;L46u;R66r;L66r;R76-96u;L76-96u;R98-111p;L98-111p");
   }

   static void at(S s, String m, int t) {
      if (t < 0 || CineFX.capturing()) return;
      int f = s.f;
      if (m.startsWith("shift")) { rite(s, t); return; }
      String b = CLOCK.get(f + m);
      if (b != null) for (String q : b.split(",")) {
         int at = Integer.parseInt(q.substring(0, q.length() - 1));
         if (t == Math.max(1, at - 3)) stroke(s, q.charAt(q.length() - 1), 5, size(f, m, at));
      }
      if (m.startsWith("dodge") || m.equals("dash") || m.equals("lunge")) rush(s, m, t);
      if (echoing(s.e) > 0) return;
      if (m.equals("execution")) { finish(s, t); return; }
      cast(s, m, t);
   }
   private static float size(int f, String m, int at) {
      float k = switch (f) { case 95 -> 1.35F; case 94 -> 0.95F; case 97 -> 1.15F; default -> 1; };
      return k * switch (m) { case "slash5", "smash", "wave", "ultimate" -> 1.3F; case "execution" -> at > 45 ? 1.55F : 1.2F; case "flurry" -> 0.85F; default -> 1; };
   }

   /** how each of them covers ground */
   private static void rush(S s, String m, int t) {
      int f = s.f, len = m.equals("dash") ? 11 : m.equals("lunge") ? 7 : 6;
      if (t < 1 || t > len) return;
      int[] c = tone(s.e, f);
      Vec3 v = s.e.getDeltaMovement(), way = v.horizontalDistanceSqr() > 0.01 ? v.normalize() : s.way, mid = s.p(0, 1, 0), foot = CineFX.under(mid);
      boolean low = s.at.y - foot.y < 0.6;
      switch (f) {
         case 90 -> { if (low && t % 2 == 1) { Vec3 q = foot.add(0, 0.05, 0); CineFX.add(13, (b, k) -> b.disc(CineFX.RING, q, Y, 0.3F + 0.9F * ease(k / 13), 0, c[2], (1 - k / 13) * 0.75F)); drops(q, way.scale(-1), 0.2, 3, c); } if (t == 2) trail(s.e, f, 7, 0.55F, c); }
         case 91 -> { if (t % 3 == 1) shade(s.e, 7, 0x4A040C, 0.55F); if (t == 1) { press(mid, way, 1.3F, 7, c, 0.6F); if (low) WangFX.dust(foot, 0.7F, 4); } }
         case 92 -> { if (low && t % 2 == 0) { WangFX.dust(foot, 0.6F, 2); Vec3 q = foot.add(0, 0.04, 0); gash(q, way, s.side, 0.55F, 22, new int[]{0x0A0706, 0x2A1C12, 0x3A2C20, 0}); } if (t == 2) gust(mid.subtract(way.scale(0.6)), way.scale(-1), 0.5, 1.6, 7, 4, c, 0.06F); }
         case 93 -> { if (t == 2) { LivingEntity e = s.e; int life = len + 5; Vec3[] g = {null}; List<Vec3> path = new ArrayList<>(); CineFX.add(life, (b, k) -> { if (path.size() < 2) return; float a = sat((life - k) / 5); List<Vec3> p = smooth(path, 30); for (int i = 0; i < 3; i++) { double ph = i * 2.094 - k * 0.5; strip(b, WATER, p, 0.16F, -k * 0.2F, 2 - k * 0.2F, c[1], a, (x, d, h, q) -> { double z = ph + q * 9; return x.add(h.scale(Math.cos(z) * 0.62)).add(d.cross(h).scale(Math.sin(z) * 0.62)); }); strip(b, CineFX.STREAK, p, 0.045F, 0, 1, c[3], a, (x, d, h, q) -> { double z = ph + q * 9; return x.add(h.scale(Math.cos(z) * 0.62)).add(d.cross(h).scale(Math.sin(z) * 0.62)); }); } }, () -> { if (path.size() < len) path.add(mid(e, 1)); }); } }
         case 94 -> { if (t % 2 == 1) shade(s.e, 6, 0x160528, 0.8F); if (t % 3 == 0) zap(mid.add(CineFX.ball().scale(0.4)), mid.subtract(way.scale(1.6)).add(CineFX.ball().scale(0.5)), 0.16F, 5, c); }
         case 95 -> { if (t == 1) press(mid, way, 1.8F, 8, c, 0.7F); if (low && t % 3 == 0) { WangFX.dust(foot, 1, 4); WangFX.rubble(foot, 0.8F, 2); } }
         case 96 -> { if (t == 1) { press(mid.subtract(way.scale(0.7)), way, 2.1F, 9, c, 0.8F); feathers(mid, way.scale(-0.05), 1.3, 5, 26, c); gust(mid.subtract(way.scale(0.4)), way.scale(-1), 0.9, 2.6, 9, 7, c, 0.09F); if (low) WangFX.dust(foot, 1, 5); } }
         default -> { if (t == 1) { gate(p -> mid, way, 0.95F, 9, c); shade(s.e, 9, 0x1C1650, 0.7F); } if (t == 2) trail(s.e, f, 8, 0.8F, c); if (t == len) WangLens.ripple(mid, 3, 0.6F, 8); }
      }
   }
   /** the way his whole body took */
   private static void trail(LivingEntity e, int f, int run, float w, int[] c) {
      if (own(e)) return;
      List<Vec3> path = new ArrayList<>();
      CineFX.add(run + 7, (b, t) -> { if (path.size() < 2) return; List<Vec3> p = new ArrayList<>(path); if (t < run) p.add(mid(e, b.partial)); paint(b, f, smooth(p, 28), w * 1.7F, 1 - sat((t - run) / 7), t, c); }, () -> { if (path.size() < run) path.add(mid(e, 1)); });
   }

   /** what gathers before it goes, where only his own clock is needed */
   private static void cast(S s, String m, int t) {
      int f = s.f;
      int[] c = pal(f);
      switch (f) {
         case 90 -> {
            if (m.equals("signature") && t == 1) ring(s, c, 18);
            if (m.equals("ultimate") && t == 2) helix(s.at, new Vec3(0, 2.4, 0), 1.5F, 0.6F, 1.6F, 3, 16, 0.3F, 0.16F, c, 0.9F);
            if (m.equals("counter") && t == 2) fan(POOL, WATER, s.p(0.1, 1.35, 0), s.way, s.side.scale(-0.8).add(0, 0.6, 0), 1.3, -1.1, 0.75F, 1.2F, 0.2F, 11, c, 0.9F);
         }
         case 91 -> { if (m.equals("burst") && t >= 2 && t <= 9 && t % 2 == 0) { Vec3 p = s.p(0, 0.3, 0); for (int i = n(p, 5); i > 0; i--) { Vec3 o = CineFX.ball().multiply(1, 0.3, 1).normalize().scale(2.4); CineFX.spark(p.add(o), o.scale(-0.13), 0.035F, 2, 9, c[1], 0); } smoke(s.at.add(0, 0.2, 0), 0.7, 2, c[0], 0.4F, 18, 0.55F, 0.02); } if (m.equals("signature") && t == 4) { shade(s.e, 14, 0x5A0610, 0.7F); press(s.p(0, 1, 0), s.way, 1.4F, 8, c, 0.8F); } }
         case 92 -> { if (m.equals("burst") || m.equals("ultimate")) { int a = m.equals("burst") ? 4 : 6, z = m.equals("burst") ? 18 : 25; if (t >= a && t <= z && t % 3 == 0) { double q = t * 1.9; Vec3 x = new Vec3(Math.cos(q), 0.12 * Math.sin(q * 2), Math.sin(q)); fan(GASH, CLAW, s.p(0, 0.7 + 0.5 * ((t / 3) % 3), 0), x, new Vec3(-x.z, 0.15 * Math.cos(q), x.x), 0, 3.9, 1.4F, 2.5F, 1.3F, 9, c, 0.9F); } } }
         case 93 -> { if (m.equals("ultimate") && t == 30) drill(s, 8, c); if (m.equals("smash") && t == 9 || m.equals("slash5") && t == 7) drill(s, 5, c); if ((m.equals("wave") || m.equals("grip")) && t == 3) whirl(s.p(0.9, 1.25, 0), s.way, 1.6F, 0.3F, 7, c, 0.9F, 0.9F); }
         case 94 -> { if (m.equals("signature") && t >= 3 && t <= 9 && t % 2 == 1) { Vec3 p = hand(s, RIGHT); zap(p, p.add(CineFX.ball().scale(0.7)), 0.12F, 4, c); } if (m.equals("ultimate") && t >= 8 && t <= 26 && t % 2 == 0) shade(s.e, 7, 0x1C0838, 0.6F); }
         case 95 -> { if ((m.equals("signature") || m.equals("smash")) && t == 3) WangFX.stones(s.at, 3.4F, (int)(10 * GarouTune.power()), 12, 0.02F); }
         case 96 -> { if ((m.equals("wave") || m.equals("signature")) && t == 3) smoke(s.p(-0.6, 1.4, 0), 0.8, 3, 0xD8C8D4, 0.4F, 10, 0.3F, 0); }
         default -> { if (m.equals("wave") && t == 2 || m.equals("slash5") && t == 2) orb(s, RIGHT, 7, 0.34F, c); if (m.equals("smash") && t == 2) orb(s, RIGHT, 10, 0.5F, c); }
      }
   }
   /** water that waits to be hit */
   private static void ring(S s, int[] c, int life) {
      LivingEntity e = s.e;
      CineFX.add(life, (b, t) -> {
         float a = Math.min(1, t / 3) * sat((life - t) / 4) * (own(e) ? 0.4F : 1);
         Vec3 m = e.getPosition(b.partial).add(0, 1.25, 0);
         for (int j = 0; j < 3; j++) { List<Vec3> p = new ArrayList<>(); double tilt = (j - 1) * 0.55, ph = t * (0.42 + j * 0.05) + j * 2.1; for (int i = 0; i <= 26; i++) { double q = ph + i * 0.19; p.add(m.add(Math.cos(q) * (1.15 + 0.1 * j), Math.sin(q) * tilt + 0.12 * Math.sin(q * 3 + t * 0.3), Math.sin(q) * (1.15 + 0.1 * j))); } strip(b, POOL, p, 0.17F, -t * 0.1F, 1.3F - t * 0.1F, mix(c[0], c[1], 0.4), a * 0.7F, null); strip(b, WATER, p, 0.16F, -t * 0.18F, 1.3F - t * 0.18F, c[2], a, null); strip(b, CineFX.STREAK, p, 0.03F, 0, 1, c[3], a, null); }
      });
   }
   private static void drill(S s, int life, int[] c) {
      LivingEntity e = s.e;
      CineFX.add(life + 4, (b, t) -> {
         float a = Math.min(1, t / 2) * sat((life + 4 - t) / 4);
         Vec3 w = Vec3.directionFromRotation(0, e.getViewYRot(b.partial)), p = limb(e, RIGHT, e.getPosition(b.partial).add(0, 1.3, 0).add(w.scale(0.9))), x = perp(w), y = w.cross(x);
         for (int i = 0; i < 5; i++) { float k = i / 4F; b.disc(i % 2 == 0 ? VORTEX : MAW, p.subtract(w.scale(k * 1.5 - 0.25)), w, 0.22F + k * 0.85F, t * (1.1F - 0.12F * i), i % 2 == 0 ? c[i == 0 ? 3 : 1] : c[0], a); }
         for (int j = 0; j < 3; j++) { List<Vec3> q = new ArrayList<>(); for (int i = 0; i <= 18; i++) { double u = 1 - i / 18.0, an = j * 2.094 + u * 7 - t * 1.1; q.add(p.subtract(w.scale(u * 1.8 - 0.4)).add(x.scale(Math.cos(an) * u * 0.95)).add(y.scale(Math.sin(an) * u * 0.95))); } strip(b, CineFX.STREAK, q, 0.07F, 0, 1, c[2], a, null); }
      });
   }
   /** a small sun he holds */
   private static void orb(S s, int limb, int life, float size, int[] c) {
      LivingEntity e = s.e;
      CineFX.add(life, (b, t) -> {
         Vec3 p = limb(e, limb, null);
         if (p == null || own(e)) p = e.getEyePosition(b.partial).add(e.getViewVector(b.partial).scale(1.1)).add(0, -0.45, 0);
         float k = size * ease(t / 5) * (1 + 0.08F * Mth.sin(t * 2.3F)), a = sat((life - t) / 2);
         ball(b, p, k * 0.62F, a, t * 0.02F, c);
         b.board(CineFX.GLOW, p, k * 2.1F, 0, c[1], a * 0.8F);
         b.board(CineFX.FLARE, p, k * 1.6F, t * 0.1F, c[3], a * 0.8F);
      });
      int[] k = {0};
      CineFX.add(life - 2, (b, t) -> {}, () -> { if (k[0]++ % 2 != 0) return; Vec3 p = limb(e, limb, mid(e, 1)); for (int i = n(p, 2.5); i > 0; i--) { Vec3 o = CineFX.ball().normalize().scale(1.1); CineFX.spark(p.add(o), o.scale(-0.16), 0.028F, 1.6F, 6, c[2], 0); } });
   }

   // ------------------------------------------------------------------ becoming
   private static void rite(S s, int t) {
      Client.View v = Client.VIEWS.get(s.e.getId());
      int to = v != null && Garou.is(v.packet().target()) ? v.packet().target() : s.f, i = to - 90, r = GarouArt.REVEAL[i];
      int[] c = pal(to);
      Vec3 m = s.p(0, 1.1, 0), g = CineFX.under(s.at.add(0, 0.5, 0));
      LivingEntity e = s.e;
      boolean mine = e == MC.player;
      float k = sat(t / (float)r);
      if (t == 1 && mine) { if (i >= 3) CineFX.dusk(new float[]{0, 0, 0, 0.25F, 0.45F, 0.35F, 0.4F, 0.78F}[i], r + 14, mix(0, c[0], 0.9)); if (i >= 4) WangLens.rim(0.35F + 0.06F * i, r); }
      if (t < r) {
         switch (to) {
            case 90 -> { if (t == 2) helix(s.at, new Vec3(0, 2.3, 0), 1.35F, 0.35F, 1.5F, 2, r + 4, 0.16F, 0.12F, c, 0.9F); if (t % 6 == 3) { Vec3 q = g.add(0, 0.05, 0); CineFX.add(18, (b, z) -> b.disc(CineFX.RING, q, Y, 0.4F + 2.2F * ease(z / 18), 0, c[2], (1 - z / 18) * 0.7F)); } }
            case 91 -> { if (t % 2 == 0) smoke(g.add(0, 0.2, 0), 0.8, 2.4, mix(c[0], c[1], 0.2), 0.5F, 24, 0.6F, 0.035); if (t % 5 == 0) press(m, Y, 1 + 1.5F * k, 8, c, 0.35F + 0.4F * k); if (t == r - 7) glint(e, 12, c); }
            case 92 -> { if (t % 3 == 0) gash(m.add(CineFX.ball().scale(0.9)), CineFX.ball().normalize(), 0.4F + 0.5F * k, 10, c); if (t % 6 == 0) { WangFX.dust(g, 0.8F, 5); gust(g.add(0, 0.3, 0), Y, 1.1, 2.2, 10, 5, c, 0.06F); } if (t == r - 6) glint(e, 12, c); }
            case 93 -> { if (t == 2) whirl(g.add(0, 0.07, 0), Y, 0.6F, 3.4F, r + 10, c, 0.34F, 0.85F); if (t == 6) helix(s.at, new Vec3(0, 3, 0), 1.9F, 0.5F, 2.2F, 3, r, 0.34F, 0.15F, c, 1); if (t % 4 == 0) inward(m, 3, 5, c); }
            case 94 -> { if (t % 2 == 0) zap(limb(e, CineFX.R.nextInt(4), m), m.add(CineFX.ball().scale(0.8 + 1.3 * k)), 0.12F + 0.1F * k, 5, c); if (t % 7 == 0) { WangFX.rift(m.add(CineFX.ball().multiply(1.6, 1, 1.6)), CineFX.ball(), 0.5F + 0.6F * k, 16, 94, 0.5F); } if (t % 4 == 0) smoke(m, 0.5, 2, 0x0A0314, 0.6F, 20, 0.75F, 0.01); if (t == r - 8) glint(e, 14, c); }
            case 95 -> { if (t == 3) WangFX.stones(s.at, 4.6F, (int)(26 * GarouTune.power()), r, 0.004F); if (t == 14 || t == 18 || t == 22 || t == 26) { WangFX.cracks(g, 1.6F + 0.09F * t, 60, 95, 0.6F); crown(g, 0.6F, 2.6F + 0.06F * t, 1.1F, 14, RIP, 0x8A7D70, 0.7F, 0.4F); WangFX.dust(g, 1.4F, 8); WangLens.jolt(m, 0.5F); } if (t % 5 == 0) press(m, Y, 2 + 1.6F * k, 9, c, 0.4F); if (t == r - 7) glint(e, 14, c); }
            case 96 -> { if (t % 4 == 0) { crown(g, 2.7F, 1, 2.6F, 12, TEAR, c[1], 0.35F + 0.4F * k, 0.12F); inward(m, 2.6, 4, c); } if (t == 8 || t == 18 || t == 28) feathers(m, new Vec3(0, 0.07, 0), 2, 7, 34, c); if (t % 5 == 2) smoke(m, 0.7, 2, c[0], 0.6F, 18, 0.7F, 0.015); if (t == r - 7) glint(e, 14, c); }
            default -> {
               if (t == 4) galaxy(p -> g.add(0, 0.08, 0), Y, 5.2F, r + 26, 0.045F, 0.95F);
               if (t == 8) heavens(e, r + 18, c);
               if (t == 14) { WangLens.hole(m, 1.3F, r - 12); WangFX.stones(s.at, 5, (int)(16 * GarouTune.power()), r, 0.003F); }
               if (t == 18) CineFX.add(r - 14, (b, z) -> { float q = ease(z / (r - 18F)); ball(b, e.getPosition(b.partial).add(0, 1.05, 0), 2.3F - 0.85F * q, 0.62F * q * sat((r - 14 - z) / 4F) * (own(e) ? 0 : 1), z * 0.012F, c); });
               if (t % 3 == 0) inward(m, 4.5, 4, c);
            }
         }
      }
      if (t == r - 2 && i >= 3) { WangLens.ripple(m, 6, -0.7F, 5); }
      if (t == r) {
         reveal(to, m, g, s.way, c);
         if (mine) { flash(m, c[1], i >= 4 ? 2 : 1); WangLens.jolt(m, 0.8F + 0.25F * i); }
         WangLens.ripple(m, 4 + 2 * i, 0.7F + 0.16F * i, 14);
      }
      if (t == r + 6 && to == 97) WangLens.ripple(m, 18, 1.2F, 22);
   }
   private static void reveal(int f, Vec3 m, Vec3 g, Vec3 way, int[] c) {
      switch (f) {
         case 90 -> { splash(g, 1.6F, c); }
         case 91 -> { press(m, Y, 4.2F, 11, c, 1); gust(m, way, 0.8, 3.4, 10, 9, c, 0.12F); inked(m, 1.9F, 5, c); WangFX.dust(g, 1.3F, 9); }
         case 92 -> { for (int j = 0; j < 4; j++) { int q = j; later(1 + j, () -> gash(m.add(CineFX.ball().scale(0.7)), Vec3.directionFromRotation(0, q * 90), 1.5F, 12, c)); } WangFX.dust(g, 1.5F, 10); WangFX.rubble(g, 1.1F, 5); press(m, Y, 3.4F, 10, c, 0.7F); }
         case 93 -> { helix(g, new Vec3(0, 5.5, 0), 0.7F, 2.6F, 2.4F, 4, 20, 0.6F, 0.24F, c, 1); whirl(m, Y, 0.5F, 4.6F, 14, c, -0.7F, 1); drops(m, Y, 0.4, 18, c); }
         case 94 -> { zaps(m, 4, 10, 0.4F, 9, c); WangFX.glass(m, way, 2.1F, 18, 94); smoke(m, 0.8, 9, 0x0A0314, 0.9F, 30, 0.8F, 0.03); inked(m, 2.6F, 6, c); WangFX.cracks(g, 3.4F, 60, 94, 1); }
         case 95 -> { crown(g, 0.8F, 7, 2.4F, 20, RIP, 0x8F8478, 0.9F, 0.6F); crown(g, 0.8F, 6, 1.6F, 16, TEAR, c[1], 0.7F, 0.6F); boulders(g, 3.6, 12, 0.5); WangFX.cracks(g, 6, 90, 95, 0.9F); WangFX.dust(g, 3, 20); press(m, Y, 6, 14, c, 1); inked(m, 2.8F, 6, c); }
         case 96 -> { crown(g, 0.6F, 6.5F, 3.4F, 18, TEAR, c[2], 0.9F, 0.35F); feathers(m, new Vec3(0, 0.12, 0), 4, 22, 46, c); press(m, way, 5, 12, c, 1); gust(m, way, 1.8, 5, 12, 12, c, 0.15F); }
         default -> { nova(m, 6.5F, 1, c); galaxy(p -> m, way, 6, 34, 0.12F, 1); for (int j = n(m, 26); j > 0; j--) star(m.add(CineFX.ball().scale(1.4)), CineFX.ball().scale(0.14), 0.16F + 0.24F * rnd(), 26 + CineFX.R.nextInt(26), c); }
      }
   }
   private static void inward(Vec3 m, double r, double count, int[] c) { for (int i = n(m, count); i > 0; i--) { Vec3 o = CineFX.ball().normalize().scale(r * (0.7 + 0.5 * rnd())), v = o.scale(-0.11).add(o.cross(Y).scale(0.045)); CineFX.spark(m.add(o), v, 0.04F, 2.2F, 9, c[1 + i % 2], 0); } }
   /** the eyes open */
   private static void glint(LivingEntity e, int life, int[] c) {
      CineFX.add(life, (b, t) -> { if (own(e)) return; float a = Math.min(1, t / 2) * sat((life - t) / 5); for (int i = EYE; i <= EYE2; i++) { Vec3 p = limb(e, i, null); if (p == null) return; Vec3 q = p.add(b.eye.subtract(p).normalize().scale(0.05)); b.board(CineFX.FLARE, q, 0.34F * a, 0, c[2], a); b.board(CineFX.GLOW, q, 0.17F, 0, c[1], a); } });
   }
   /** the stars come out over the place where he stands */
   private static void heavens(LivingEntity e, int life, int[] c) {
      int m = Math.max(12, (int)(70 * GarouTune.power())), seed = CineFX.R.nextInt(9999);
      CineFX.add(life, (b, t) -> {
         float a = sat(t / 14) * sat((life - t) / 14);
         Vec3 at = e.getPosition(b.partial).add(0, 1, 0);
         for (int i = 0; i < m; i++) { double an = hash(seed + i) * 6.283 + t * 0.004, up = 0.12 + 1.35 * hash(seed + i + 400), rr = 11 + 7 * hash(seed + i + 800); Vec3 p = at.add(Math.cos(an) * Math.cos(up) * rr, Math.sin(up) * rr, Math.sin(an) * Math.cos(up) * rr); float w = a * (0.55F + 0.45F * Mth.sin(t * 0.35F + i)); b.board(CineFX.FLARE, p, 0.12F + 0.28F * hash(seed + i + 90) * hash(seed + i + 7), 0, i % 4 == 0 ? c[2] : c[3], w); }
      });
   }

   // ------------------------------------------------------------------ the last technique: what his own clock can tell
   private static void finish(S s, int t) {
      int f = s.f;
      int[] c = pal(f);
      switch (f) {
         case 90 -> { if (t == 24) ring(s, c, 24); if (t == 48) helix(s.at, new Vec3(0, 3.4, 0), 1.4F, 0.4F, 2, 3, 18, 0.5F, 0.18F, c, 1); if (t >= 60 && t <= 70 && t % 3 == 0) press(s.p(0, 1, 0), Y, 1.6F, 7, c, 0.5F); }
         case 91 -> { if (t < 72 && t % 3 == 0) shade(s.e, 6, 0x4A040C, 0.5F); if (t >= 41 && t <= 53 && t % 2 == 0) { Vec3 g = CineFX.under(s.p(1, 0.6, 0)); WangFX.dust(g, 1, 4); WangFX.rubble(g, 1, 3); gust(s.p(-0.4, 0.8, 0), s.way.scale(-1), 0.6, 2, 7, 4, c, 0.09F); } if (t == 60) glint(s.e, 16, c); }
         case 92 -> { if (t >= 24 && t <= 45 && t % 3 == 0) { double q = t * 2.3; Vec3 x = new Vec3(Math.cos(q), 0.25 * Math.sin(q), Math.sin(q)); fan(GASH, CLAW, s.p(0.4, 0.6 + (t % 4) * 0.35, 0), x, new Vec3(-x.z, 0.2, x.x), 0, 4.2, 1.8F, 3.3F, 1.8F, 9, c, 1); } if (t == 52) { glint(s.e, 20, c); smoke(CineFX.under(s.at).add(0, 0.3, 0), 1, 7, 0x9A8F84, 0.6F, 26, 0.5F, 0.01); } if (t == 62) crown(CineFX.under(s.at), 0.4F, 3, 0.9F, 12, RIP, 0x9A8F84, 0.7F, 0.5F); }
         case 93 -> { if (t == 54) { helix(s.p(-0.3, 1.2, 0), s.way.scale(1.8), 1.5F, 0.2F, 2.4F, 3, 16, 0.9F, 0.15F, c, 1); whirl(s.p(0.4, 1.25, 0), s.way, 2.6F, 0.4F, 15, c, 0.9F, 1); } if (t == 66) drill(s, 19, c); if (t > 54 && t < 68 && t % 3 == 0) inward(s.p(0.6, 1.2, 0), 3, 6, c); }
         case 94 -> { if (t >= 12 && t <= 45 && t % 3 == 0) shade(s.e, 8, 0x1A0634, 0.75F); if (t == 48) { WangLens.gray(0.85F, 13); WangLens.rim(0.8F, 16); } if (t == 50) orb(s, RIGHT, 12, 0.3F, c); }
         case 95 -> { if (t == 60) { WangFX.dust(CineFX.under(s.at), 2, 12); crown(CineFX.under(s.at), 0.5F, 4, 1.4F, 14, RIP, 0x8F8478, 0.8F, 0.5F); } if (t == 66) glint(s.e, 12, c); }
         case 96 -> { if (t >= 25 && t <= 56 && t % 6 == 1) { Vec3 p = s.p(0, 0.6, 0); press(p, Y, 3, 10, c, 0.8F); feathers(p, new Vec3(0, -0.05, 0), 2, 4, 26, c); crown(p.subtract(0, 1.2, 0), 0.6F, 2.6F, -2.2F, 11, TEAR, c[2], 0.6F, -0.2F); } if (t == 77) trail(s.e, f, 12, 1.5F, c); if (t >= 78 && t <= 86 && t % 2 == 0) press(s.p(0, 0.6, 0), Y, 2.4F, 8, c, 0.7F); }
         default -> { if (t == 4) heavens(s.e, 108, c); if (t == 78) orb(s, RIGHT, 22, 0.8F, c); if (t >= 84 && t <= 97 && t % 3 == 0) inward(s.p(1, 1.2, 0), 6, 10, c); }
      }
   }

   // ------------------------------------------------------------------ what the server says
   static boolean event(Denji.Impact e) {
      int code = e.power();
      if (code < 100) return false;
      if (MC.level == null) return code >= 210;
      LivingEntity a = who(e.actor()), v = who(e.target());
      if (code == Wang.WALL && v != null) walls.put(v.getId(), MC.level.getGameTime());
      Client.View view = Client.VIEWS.get(e.actor());
      int f = view != null ? view.form() : a instanceof Rival q ? q.form() : 0;
      if (code >= 240 && code <= 243) { learned(e, a, f); return true; }
      if (code < 210 && (!Garou.is(f) || echoing(a) > 0)) return false;
      if (code > 230) return false;
      if (CineFX.capturing() || far(e.position()) > 128) return code >= 210 || own(code);
      if (!Garou.is(f)) f = code == GarouArt.CLASH || code == GarouArt.PERFECT ? e.seed() : 90;
      f = Mth.clamp(f, 90, 97);
      Vec3 at = e.position(), d = e.direction(), way = d.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : d.normalize();
      int k = e.seed();
      int[] c = tone(a, f);
      switch (code) {
         case GarouArt.ART -> art(a, v, at, d, way, f, Denji.Move.values()[Mth.clamp(k >> 8, 0, Denji.Move.values().length - 1)], k & 255, c);
         case GarouArt.GUARD -> { press(at.subtract(way.scale(0.45)), way, 0.8F + 0.12F * k, 6, c, 0.55F); spray(at, way.scale(-1), 0.2, 0.2, 5, c, 7, 0.02F); WangLens.jolt(at, 0.25F); }
         case GarouArt.BREAK -> { inked(at, 1.7F, 6, c); WangFX.glass(at, way, 1.1F, 14, f); press(at, way, 2.6F, 10, c, 1); hit(at, way, 3, f, c); WangLens.lines(at, 0.6F, 4); }
         case GarouArt.CATCH -> { inked(at, 1.25F, 6, c); CineFX.add(6, (b, t) -> { float q = 1 - t / 6; b.board(CineFX.FLARE, at, 1.5F * q, 0.78F, c[3], q); }); WangLens.lines(at, 0.45F, 3); }
         case GarouArt.PERFECT -> slip(a, at, way, f, c);
         case GarouArt.DEFLECT -> { Vec3 x = perp(way), y = way.cross(x); double q = k * 2.1; Vec3 o = x.scale(Math.cos(q)).add(y.scale(Math.sin(q))); fan(POOL, WATER, at.subtract(way.scale(0.7)), way, o, -1.25, 1.35, 0.7F, 1.15F, 0.35F, 11, c, 1); drops(at, o, 0.35, 9, c); CineFX.add(9, (b, t) -> b.disc(CineFX.RING, at, way, 0.2F + 0.9F * ease(t / 9), 0, c[3], 1 - t / 9)); }
         case GarouArt.GATE -> portal(a, v, at, way, k, c);
         case GarouArt.WILD -> { if (a != null) { rage.put(a.getId(), k); if (k >= 40) { WangLens.ripple(mid(a, 1), 2.4F, 0.3F, 10); smoke(a.position().add(0, 0.6, 0), 0.5, 5, pal(92)[0], 0.6F, 26, 0.5F, 0.03); } } }
         case GarouArt.ADAPT -> { if (a != null && !own(a)) { LivingEntity who = a; float q = 0.3F + 0.04F * k; CineFX.add(12, (b, t) -> { float z = Math.min(1, t / 2) * sat((12 - t) / 7); Vec3 p = mid(who, b.partial); b.board(CineFX.RING, p, 1.1F - 0.4F * ease(t / 8), 0, c[2], z * q); b.board(CineFX.RING, p, 1.35F - 0.5F * ease(t / 8), 0, c[1], z * q); }); } }
         case GarouArt.BEAM -> beam(a, at, d, c);
         case GarouArt.NUKE -> nova(at, (k & 255) / 10F, k >> 8, c);
         case GarouArt.STAR -> fall(at, way, v, k & 255, (k & 0x100) != 0, c);
         case GarouArt.CLASH -> { clashes.put(e.actor(), MC.level.getGameTime()); inked(at, 1.5F, 6, c); press(at, way, 2.2F, 9, c, 0.9F); press(at, perp(way), 1.6F, 8, c, 0.5F); hit(at, way, 2, f, c); WangLens.ripple(at, 6, 1, 10); WangLens.jolt(at, 1); Vec3 g = CineFX.under(at); if (at.y - g.y < 2.2) { WangFX.dust(g, 1.2F, 8); crown(g, 0.4F, 3, 0.8F, 12, RIP, CineFX.dust(CineFX.ground(at), at), 0.6F, 0.5F); } }
         case Wang.OUT -> gone(at, d, f, a, c);
         case Wang.IN -> came(at, d, f, c);
         case Wang.FLICK -> hit(at, way, k >= 2 ? 3 : 2, f, c);
         case Wang.TRAIL -> { if ((k & 0x300) != 0) return false; flung(v, d, f, k, c); }
         case Wang.WALL -> wall(at, way, f, c);
         case Wang.CRASH -> crash(at, k / 10F, f, c);
         case Wang.BLAST -> { hit(at, Y, 3, f, c); press(at, Y, 2.4F + 0.2F * k, 11, c, 0.9F); }
         case Wang.BOLT -> bolt(at, d, k & 255, k >> 8, f, c);
         case Wang.END -> endBolt(at, way, k & 15, (k & 16) != 0, f, c);
         case Wang.REFLECT, Wang.STOP -> { press(at, way, 0.9F, 7, c, 0.9F); spray(at, way, 0.2, 0.5, 6, c, 7, 0); WangLens.ripple(at, 2.4F, 0.6F, 7); }
         case Wang.SHOVE -> { gust(at, way, 0.7, 2.8, 9, 7, c, 0.1F); press(at, way, 1.7F, 8, c, 0.7F); }
         default -> { return false; }
      }
      return true;
   }
   private static boolean own(int code) { return code == Wang.OUT || code == Wang.IN || code == Wang.FLICK || code == Wang.WALL || code == Wang.CRASH || code == Wang.BLAST; }

   /** the blow goes by; what it hit was only where he had been */
   private static void slip(LivingEntity a, Vec3 at, Vec3 way, int f, int[] c) {
      shade(a, 14, new int[]{0x0C4A7A, 0x5A0610, 0x4A3018, 0x0A5A50, 0x260A50, 0x4A1A0C, 0x6A1848, 0x221A6A}[f - 90], 0.75F);
      switch (f) { case 90 -> { CineFX.add(14, (b, t) -> b.disc(CineFX.RING, at.subtract(0, 0.9, 0), Y, 0.4F + 1.8F * ease(t / 14), 0, c[2], 1 - t / 14)); drops(at, way, 0.2, 7, c); } case 94 -> zaps(at, 1.3, 4, 0.2F, 7, c); case 97 -> gate(p -> at, way, 0.8F, 11, c); case 93 -> whirl(at, Y, 0.4F, 1.6F, 11, c, 0.7F, 0.8F); default -> press(at, Y, 1.7F, 10, c, 0.7F); }
      WangLens.ripple(at, 3.4F, 0.6F, 9);
      if (a == MC.player) { WangLens.gray(0.55F, 5); WangLens.rim(0.5F, 8); }
   }

   private static void learned(Denji.Impact e, LivingEntity a, int f) {
      int code = e.power(), k = e.seed(), of = k >>> 8;
      if ((code == 240 || code == 243) && MC.player != null && MC.player.getId() == e.actor()) copies.put(MC.player, k);
      if (code == 243) return;
      Vec3 at = e.position(), d = e.direction();
      if (!Garou.is(f)) f = 90;
      int[] mine = pal(f), c = Garou.is(of) ? pal(of) : new int[]{mix(0, CineFX.color(of), 0.2), CineFX.color(of), mix(CineFX.color(of), 0xFFFFFF, 0.35), 0xFFFFFF};
      if (code == 240) { // he has seen enough: two rings close on his eye
         if (a != null) { LivingEntity who = a; CineFX.add(16, (b, t) -> { if (own(who)) return; float z = Math.min(1, t / 3) * sat((16 - t) / 6), q = 1 - ease(t / 10); Vec3 p = limb(who, EYE, who.getEyePosition(b.partial)); b.board(CineFX.RING, p, 0.18F + 0.8F * q, 0, c[1], z); b.board(CineFX.RING, p, 0.12F + 1.3F * q, 0, mine[2], z * 0.7F); b.board(CineFX.FLARE, p, 0.4F * z, t * 0.1F, c[2], z); }); }
         return;
      }
      if (code == 241) {
         if (a != null) echoes.put(a, new long[]{k, MC.level.getGameTime() + 21});
         if (a != null) { LivingEntity who = a; for (int i = 0; i < 2; i++) { int j = i; CineFX.add(10, (b, t) -> { if (own(who)) return; Vec3 p = limb(who, j, mid(who, b.partial)); float z = Math.min(1, t / 3) * sat((10 - t) / 4); b.board(CineFX.GLOW, p, 0.55F, 0, c[1], z * 0.8F); b.board(CineFX.FLARE, p, 0.4F, t * 0.2F, c[2], z); }); } }
         return;
      }
      int[] tone = a == null ? c : tone(a, f);
      Vec3 way = d.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : d.normalize(), y = perp(way);
      switch (Denji.Move.values()[Mth.clamp(k & 255, 0, Denji.Move.values().length - 1)]) {
         // a cut he learned from a sword comes from the edge of his hand: a crescent that leaves the arm, not a blade in it
         case WAVE, CERO, SAW_THROW, CROSS -> { Vec3 up = way.cross(y); fan(RIP, TEAR, at, way, up.add(y.scale(0.5)).normalize(), -1.1, 1.1, 1.1F, 2, 2.4F, 11, tone, 1); if ((k & 255) == Denji.Move.CROSS.ordinal()) fan(RIP, TEAR, at, way, up.add(y.scale(-0.5)).normalize(), -1.1, 1.1, 1.1F, 2, 2.4F, 11, tone, 1); gust(at, way, 0.8, 5, 11, 7, tone, 0.1F); }
         case BURST, CYCLONE -> { press(at, Y, 5.5F, 12, tone, 1); crown(CineFX.under(at), 0.6F, 5, 1.6F, 13, TEAR, tone[1], 0.8F, 0.5F); }
         case GRIP, HOOK -> { inward(at.add(way.scale(1.4)), 1.8, 9, tone); press(at.add(way.scale(1.2)), way, 1.3F, 8, tone, 0.8F); }
         default -> { gust(at, way, 0.6, 3.4, 9, 9, tone, 0.12F); press(at.add(way.scale(0.8)), way, 1.7F, 9, tone, 1); spray(at, way, 0.25, 0.8, 10, tone, 9, 0.01F); }
      }
   }

   private static void gone(Vec3 at, Vec3 d, int f, LivingEntity a, int[] c) {
      Vec3 m = at.add(0, 1, 0);
      shade(a, f == 94 ? 12 : 9, mix(0, c[1], 0.32), 0.7F);
      switch (f) {
         case 91 -> { smoke(m, 0.4, 6, c[0], 0.5F, 18, 0.7F, 0.01); gust(m, d.lengthSqr() < 0.01 ? Y : d, 0.5, 2.4, 8, 6, c, 0.09F); }
         case 94 -> { zaps(m, 1.5, 5, 0.24F, 7, c); smoke(m, 0.4, 4, 0x0A0314, 0.5F, 14, 0.8F, 0); }
         case 97 -> gate(p -> m, d.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : d, 1.15F, 11, c);
         case 95 -> { WangFX.dust(at, 1.3F, 8); WangFX.rubble(at, 1, 4); press(m, Y, 2.4F, 9, c, 0.7F); }
         case 96 -> { feathers(m, new Vec3(0, 0.05, 0), 1.4, 7, 28, c); press(m, Y, 2, 9, c, 0.7F); }
         case 93 -> whirl(m, Y, 1.5F, 0.2F, 9, c, 0.9F, 1);
         case 92 -> { WangFX.dust(at, 0.9F, 6); gash(m, d.lengthSqr() < 0.01 ? Y : d.normalize(), 0.8F, 9, c); }
         default -> CineFX.add(12, (b, t) -> b.disc(CineFX.RING, at.add(0, 0.08, 0), Y, 0.3F + 1.4F * ease(t / 12), 0, c[2], 1 - t / 12));
      }
   }
   private static void came(Vec3 at, Vec3 d, int f, int[] c) {
      Vec3 m = at.add(0, 1, 0), from = m.subtract(d);
      if (f == 97) { gate(p -> m, d.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : d, 1, 10, c); return; }
      if (d.length() < 30 && d.length() > 1) { List<Vec3> p = new ArrayList<>(); for (int i = 0; i <= 10; i++) p.add(from.lerp(m, i / 10.0)); CineFX.add(8, (b, t) -> paint(b, f, p, 1.25F, 1 - t / 8, t, c)); }
      if (f == 94) zaps(m, 1.2, 3, 0.2F, 6, c);
      if (f == 95) { WangFX.cracks(at, 1.9F, 34, 95, 0.4F); WangFX.dust(at, 1.3F, 8); WangLens.jolt(at, 0.7F); }
      else press(at.add(0, 0.12, 0), Y, 1.6F, 8, c, 0.6F);
   }

   /** he flies, and the air keeps the road he took */
   private static void flung(LivingEntity v, Vec3 d, int f, int run, int[] c) {
      if (v == null || d.lengthSqr() < 1e-6) return;
      Vec3 way = d.normalize();
      List<Vec3> path = new ArrayList<>();
      int[] k = {0};
      float w = v.getBbHeight() * (f == 95 || f == 97 ? 1.05F : 0.8F);
      WangLens.jolt(mid(v, 1), f == 95 ? 1.3F : 0.8F);
      path.add(mid(v, 0));
      CineFX.add(run + 6, (b, t) -> {
         if (v.isRemoved()) return;
         List<Vec3> p = new ArrayList<>(path);
         float a = 1 - sat((t - run) / 6);
         Vec3 m = mid(v, b.partial);
         if (t < run) p.add(m);
         if (p.size() > 8) p = new ArrayList<>(p.subList(p.size() - 8, p.size()));
         paint(b, f, smooth(p, 30), w * 1.5F, a * 0.8F, t, c);
         if (t < run && p.size() > 1) { Vec3 z = p.get(p.size() - 1).subtract(p.get(p.size() - 2)); if (z.lengthSqr() > 0.04) { z = z.normalize(); b.disc(PRESS, m.add(z.scale(0.55)), z, v.getBbHeight() * 0.62F, t, c[2], a * 0.6F); } }
      }, () -> {
         if (v.isRemoved() || ++k[0] > run) return;
         Vec3 m = mid(v, 1), g = CineFX.under(m);
         path.add(m);
         if (k[0] % (f == 95 ? 2 : 4) == 1) press(m, way, f == 95 ? 2.4F : 1.5F, 9, c, 0.6F);
         if (m.y - g.y < 2.2) { WangFX.dust(g, 0.9F, 3); if (k[0] % 2 == 0) WangFX.rubble(g, 0.8F, f == 95 ? 3 : 1); if (f == 90) drops(g, way, 0.2, 3, c); }
         if (f == 96) feathers(m, Vec3.ZERO, 0.8, 1, 20, c);
      });
   }
   private static void wall(Vec3 at, Vec3 way, int f, int[] c) {
      Vec3 back = way.scale(-1), p = at.add(back.scale(0.08));
      CineFX.add(60, (b, t) -> { float in = ease(t / 3), a = sat((60 - t) / 20); b.disc(CineFX.CRACK, p, way, 1.7F * in, 0.6F, 0x080606, 0.9F * a); b.disc(CineFX.CRACK, p, way, 1.15F * in, 2.4F, 0x080606, 0.7F * a); });
      press(p, way, 2.7F, 10, c, 0.95F);
      WangFX.dust(at, 1.7F, 10);
      WangFX.rubble(at, 1.4F, 8);
      spray(at, back, 0.35, 0.35, 10, c, 10, 0.02F);
      if (f == 90) drops(at, back, 0.4, 10, c);
      if (f == 97) galaxy(q -> p, way, 1.9F, 20, 0.2F, 0.9F);
      if (f == 94) zaps(p, 1.8, 6, 0.24F, 8, c);
      WangLens.ripple(at, 6, 1, 10);
      WangLens.jolt(at, 1.4F);
   }

   /** where it comes down: one hole in the ground, eight ways of making it */
   private static void crash(Vec3 at, float r, int f, int[] c) {
      float s = Math.max(1, r);
      Vec3 g = at.add(0, 0.06, 0), up = at.add(0, 0.8, 0);
      int soil = CineFX.dust(CineFX.ground(at), at);
      WangFX.cracks(at, s * (f == 95 ? 2.3F : 1.7F), (int)(44 + 7 * s), f, f == 90 ? 0.35F : f == 92 ? 0.2F : 0.85F);
      WangFX.dust(at, s * 0.9F, (int)((6 + s * 4) * GarouTune.power()));
      WangFX.rubble(at, s, (int)((4 + s * 3) * GarouTune.power()));
      switch (f) {
         case 90 -> { splash(g, 0.7F + s * 0.42F, c); if (s > 2.4F) later(4, () -> { crown(g, s * 0.8F, s * 2.2F, 0.8F, 15, WATER, c[1], 0.8F, 0.7F); drops(up, Y, 0.55, 16, c); }); }
         case 91 -> { press(g, Y, s * 2.3F, 11, c, 1); crown(g, 0.3F, s * 1.9F, s * 0.7F, 12, TEAR, c[1], 0.9F, 0.7F); inked(up, 0.9F + s * 0.35F, 6, c); }
         case 92 -> { for (int i = 0; i < (s > 2.4F ? 4 : 2); i++) { double q = i * 0.9 + rnd(); gash(g.add(0, 0.05 + 0.01 * i, 0), new Vec3(Math.cos(q), 0, Math.sin(q)), new Vec3(-Math.sin(q), 0, Math.cos(q)), s * 1.25F, 34, c); } crown(g, 0.4F, s * 1.8F, s * 0.6F, 13, RIP, soil, 0.8F, 0.6F); }
         case 93 -> { whirl(g.add(0, 0.08, 0), Y, 0.5F, s * 2.3F, 20, c, 0.55F, 1); helix(g, new Vec3(0, s * 1.7, 0), s * 0.35F, s * 0.95F, 1.7F, 3, 16, 0.6F, 0.12F + 0.03F * s, c, 1); }
         case 94 -> { for (int i = n(at, 4 + s); i > 0; i--) { double q = rnd() * 6.28; Vec3 o = g.add(Math.cos(q) * s * 1.4, 0, Math.sin(q) * s * 1.4); zap(g, o, 0.3F, 7, c); zap(o, o.add(r() * 0.4, 1 + 1.4 * rnd(), r() * 0.4), 0.2F, 8, c); } press(g, Y, s * 2.2F, 11, c, 1); smoke(up, s * 0.4, 5, 0x0A0314, 0.8F, 22, 0.8F, 0.03); if (s > 3) WangFX.glass(up, Y, s * 0.6F, 14, 94); }
         case 95 -> { crown(g, 0.6F, s * 2.6F, 0.6F + s * 0.5F, 20, RIP, soil, 0.95F, 0.6F); crown(g, 0.6F, s * 2.2F, 0.5F + s * 0.3F, 14, TEAR, c[1], 0.6F, 0.6F); boulders(at, s * 1.2, 3 + s * 2, 0.34 + 0.05 * s); if (s > 2.4F) { later(5, () -> { crown(g, s, s * 3.6F, 0.9F, 22, RIP, soil, 0.8F, 0.8F); WangFX.dust(at, s * 1.5F, 12); }); press(g.add(0, 0.2, 0), Y, s * 3, 15, c, 0.9F); } }
         case 96 -> { crown(g, 0.4F, s * 2.4F, s * 0.9F, 14, TEAR, c[2], 0.85F, 0.35F); feathers(up, new Vec3(0, 0.08, 0), s, 4 + 2 * s, 34, c); press(g, Y, s * 2.1F, 11, c, 0.8F); }
         default -> { galaxy(p -> g.add(0, 0.05, 0), Y, s * 1.9F, 46, 0.10F, 1); press(up, Y, s * 2.6F, 13, c, 0.9F); for (int i = n(at, 5 + 2 * s); i > 0; i--) star(up.add(CineFX.ball().scale(s * 0.5)), new Vec3(r() * 0.05, 0.05 + 0.10 * rnd(), r() * 0.05), 0.12F + 0.2F * rnd(), 24 + CineFX.R.nextInt(20), c); if (s > 3) globe(p -> up, 0.3F, s * 0.9F, 12, c, 0.95F); }
      }
      WangLens.ripple(up, s * 3, Math.min(2.4F, 0.45F + s * 0.27F), 11 + (int)s);
      WangLens.jolt(at, Math.min(4, (f == 95 ? 1 : 0.6F) + s * 0.42F));
      if (s >= 4.4F) { flash(up, c[1], 2); WangFX.stones(at, s * 1.1F, (int)(14 * GarouTune.power()), 46, 0.0024F); }
   }

   // ------------------------------------------------------------------ what flies
   private static final Map<Integer, Vec3[]> BOLTS = new HashMap<>();
   private static int serial;
   private static void bolt(Vec3 at, Vec3 d, int run, int kind, int f, int[] c) {
      Vec3 w = d.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : d.normalize(), x = perp(w), y = w.cross(x);
      int id = ++serial, seed = CineFX.R.nextInt(99);
      if (BOLTS.size() > 40) BOLTS.clear();
      BOLTS.put(id, new Vec3[]{at});
      CineFX.add(run + 1, (b, t) -> {
         Vec3[] z = BOLTS.get(id);
         if (z == null) return;
         Vec3 p = z[0].add(d.scale(b.partial));
         float in = ease(t / 3);
         if (kind == 2) { // the drill
            for (int i = 0; i < 7; i++) { float k = i / 6F; b.disc(i % 2 == 0 ? VORTEX : MAW, p.subtract(w.scale(k * 2.6 - 0.8)), w, in * (0.2F + 1.25F * k), t * (1.2F - 0.1F * i), i % 2 == 0 ? c[i == 0 ? 3 : i < 4 ? 2 : 1] : c[0], 1 - k * 0.35F); }
            for (int j = 0; j < 4; j++) { List<Vec3> q = new ArrayList<>(); for (int i = 0; i <= 20; i++) { double u = 1 - i / 20.0, an = j * 1.571 + u * 8 - t * 1.15; q.add(p.subtract(w.scale(u * 3.4 - 1)).add(x.scale(Math.cos(an) * u * 1.4 * in)).add(y.scale(Math.sin(an) * u * 1.4 * in))); } strip(b, WATER, q, 0.16F, -t * 0.2F, 1.2F - t * 0.2F, c[1], 0.9F, null); strip(b, CineFX.STREAK, q, 0.06F, 0, 1, c[j % 2 == 0 ? 3 : 2], 1, null); }
            return;
         }
         // crescents: of water, of claws, of feathers
         int m = kind == 1 ? 3 : kind == 3 ? 2 : 1;
         float big = kind == 0 ? 2 : kind == 1 ? 1.65F : 2.1F;
         for (int j = 0; j < m; j++) {
            double tilt = kind == 0 ? 0.12 : kind == 1 ? 0.9 + (seed % 2) * 1.3 : (j == 0 ? 0.5 : -0.5), back = kind == 1 ? (j - 1) * 0.42 : 0;
            Vec3 h = x.scale(Math.cos(tilt)).add(y.scale(Math.sin(tilt))), o = p.subtract(w.scale(big * 0.8)).add(h.cross(w).scale(back));
            Vec3 lo = null, li = null;
            for (int l = 0; l < 3; l++) {
               lo = null;
               for (int i = 0; i <= 18; i++) {
                  double q = (i / 9.0 - 1) * 1.22, th = (l == 0 ? 0.40 : l == 1 ? 0.30 : 0.10) * (kind == 1 ? 0.6 : 1) * Math.cos(q * 1.25);
                  Vec3 k = w.scale(Math.cos(q)).add(h.scale(Math.sin(q) * 1.1)), po = o.add(k.scale(big * in)), pi = o.add(k.scale(big * in * (1 - th)));
                  if (lo != null) quad(b, l == 0 ? kind == 0 ? POOL : RIP : l == 2 ? CineFX.STREAK : kind == 0 ? WATER : TEAR, lo, po, pi, li, (i - 1) / 9F - t * 0.06F * (l == 2 ? 0 : 1), 0.04F, i / 9F - t * 0.06F * (l == 2 ? 0 : 1), 0.96F, l == 0 ? c[0] : l == 1 ? c[1 + j % 2] : c[3], l == 0 ? 0.85F : 1, l == 0 ? 0.85F : 1);
                  lo = po; li = pi;
               }
            }
         }
      }, () -> {
         Vec3[] z = BOLTS.get(id);
         if (z == null) return;
         z[0] = z[0].add(d);
         Vec3 p = z[0], g = CineFX.under(p);
         if (p.y - g.y < 2.4) { if (kind == 0) { splash(g, 0.45F, c); } else WangFX.dust(g, 0.8F, 2); }
         if (kind == 2) { WangLens.ripple(p, 3.4F, 0.7F, 7); if (p.y - g.y < 2.4) WangFX.rubble(g, 1, 2); }
         if (kind == 3) feathers(p, w.scale(0.05), 1, 1.4, 22, c);
      });
   }
   private static void endBolt(Vec3 at, Vec3 way, int kind, boolean wall, int f, int[] c) {
      int best = -1;
      double near = 60;
      for (Map.Entry<Integer, Vec3[]> e : BOLTS.entrySet()) { double q = e.getValue()[0].distanceToSqr(at); if (q < near) { near = q; best = e.getKey(); } }
      if (best >= 0) BOLTS.remove(best);
      hit(at, wall ? way.scale(-1) : way, 3, f, c);
      if (kind == 2) { whirl(at, way, 0.4F, 3, 13, c, 1, 1); helix(at, way.scale(3.4), 0.3F, 1.5F, 1.6F, 4, 12, 0.9F, 0.14F, c, 1); }
      if (kind == 0) { splash(CineFX.under(at), 1.2F, c); drops(at, way, 0.5, 12, c); }
      if (wall) { WangFX.dust(at, 1.3F, 8); WangFX.rubble(at, 1.1F, 5); }
   }

   // ------------------------------------------------------------------ the sky
   private static void portal(LivingEntity a, LivingEntity v, Vec3 at, Vec3 way, int k, int[] c) {
      gate(p -> at, way, k == 0 ? 0.62F : k >= 3 ? 1.15F : 0.85F, k >= 3 ? 16 : 12, c);
      if (k == 0) { for (int i = n(at, 5); i > 0; i--) star(at.add(CineFX.ball().scale(0.5)), way.scale(-0.05), 0.12F, 12, c); return; }
      if (v == null) { // a gate for somebody else's blow
         press(at, way, 1.5F, 9, c, 0.7F);
         return;
      }
      // his arm, with the stars in it, out of the hole
      float s = k >= 3 ? 1.5F : 1;
      Vec3 x = perp(way), y = way.cross(x);
      CineFX.add(9, (b, t) -> {
         float u = ease(t / 1.6) * sat((9 - t) / 4), l = 1.35F * u * s;
         if (l < 0.05F) return;
         Vec3 z = at.add(way.scale(l));
         VertexConsumer o = b.out.getBuffer(SKY);
         for (int i = 0; i < 6; i++) { double q0 = i * 1.0472, q1 = q0 + 1.0472; Vec3 h0 = x.scale(Math.cos(q0)).add(y.scale(Math.sin(q0))), h1 = x.scale(Math.cos(q1)).add(y.scale(Math.sin(q1))); Vec3 p0 = at.add(h0.scale(0.17 * s)), p1 = at.add(h1.scale(0.17 * s)), p2 = z.add(h1.scale(0.12 * s)), p3 = z.add(h0.scale(0.12 * s)); b.v(o, p0.x, p0.y, p0.z, i * 0.06F, 0, 0xFFFFFF, 1); b.v(o, p1.x, p1.y, p1.z, i * 0.06F + 0.06F, 0, 0xFFFFFF, 1); b.v(o, p2.x, p2.y, p2.z, i * 0.06F + 0.06F, 0.3F, 0xFFFFFF, 1); b.v(o, p3.x, p3.y, p3.z, i * 0.06F, 0.3F, 0xFFFFFF, 1); }
         ball(b, z.add(way.scale(0.06)), 0.21F * s, 1, 0.3F, c);
         b.ribbon(CineFX.STREAK, at, z, 0.34F * s, 0.42F * s, c[1], 0.3F, 0.8F * u);
      });
   }

   private static void nova(Vec3 at, float r, int stages, int[] c) {
      if (r < 0.3F) r = 0.3F;
      float s = r;
      int life = 12 + (int)s;
      // it draws itself together first
      CineFX.add(3, (b, t) -> { b.board(CineFX.FLARE, at, s * 0.7F * (1 - t / 3), 0.4F, c[3], 1); b.board(CineFX.GLOW, at, s * 0.45F, 0, c[1], t / 3); });
      later(2, () -> {
         globe(p -> at, s * 0.16F, s * 0.72F, life, c, 0.96F);
         Vec3 n1 = new Vec3(0.35, 1, 0.1).normalize(), n2 = new Vec3(-0.7, 0.55, 0.5).normalize();
         CineFX.add(life + 2, (b, t) -> {
            float k = ease(t / life), a = 1 - sat(t / (life + 2));
            b.disc(GALAXY, at, n1, s * (0.4F + 0.9F * k), t * 0.18F, 0xFFFFFF, a);
            b.disc(CineFX.RING, at, n1, s * (0.2F + 1.05F * k), 0, c[3], a);
            b.disc(CineFX.RING, at, n2, s * (0.2F + 0.85F * k), 0, c[1], a);
            b.board(CineFX.FLARE, at, s * (0.95F - 0.5F * k), 0.3F, c[3], a * a);
            b.board(CineFX.GLOW, at, s * (0.6F + 0.5F * k), 0, c[1], a * 0.8F);
         });
         for (int i = n(at, 4 + 2.4 * s); i > 0; i--) { Vec3 v = CineFX.ball().normalize(); CineFX.spark(at.add(v.scale(s * 0.3)), v.scale(0.12 + 0.085 * s * rnd()), 0.03F + 0.007F * s, 2.2F, 12 + CineFX.R.nextInt(10), c[1 + i % 3], 0); if (i % 3 == 0) star(at.add(v.scale(s * 0.5)), v.scale(0.05), 0.14F + 0.03F * s, 20 + CineFX.R.nextInt(14), c); }
         Vec3 g = CineFX.under(at);
         if (s > 2 && at.y - g.y < s) { WangFX.dust(g, s * 0.8F, (int)(8 + s)); crown(g, s * 0.3F, s * 1.6F, s * 0.3F, 15, RIP, CineFX.dust(CineFX.ground(g), g), 0.7F, 0.5F); }
         WangLens.ripple(at, s * 2.6F, Math.min(2.4F, 0.4F + s * 0.24F), 12 + (int)(s * 0.6F));
         WangLens.jolt(at, Math.min(3.4F, 0.35F * s));
         if (stages > 0 && s >= 5) { flash(at, c[1], 2); WangLens.hole(at, s * 0.16F, 7); }
      });
   }

   private static final class Ray { Vec3 from, dir, was; int left, age; }
   private static final Map<LivingEntity, Ray> RAYS = new WeakHashMap<>();
   private static void beam(LivingEntity a, Vec3 at, Vec3 d, int[] c) {
      if (a == null || d.lengthSqr() < 0.1) return;
      Ray q = RAYS.get(a);
      if (q != null && q.left > 0) { q.was = q.dir; q.from = at; q.dir = d; q.left = 4; return; }
      Ray z = new Ray();
      z.from = at; z.dir = z.was = d; z.left = 4;
      RAYS.put(a, z);
      flash(at.add(d.normalize().scale(2)), c[1], 2);
      WangLens.jolt(at, 2);
      CineFX.Fx[] own = {null};
      own[0] = CineFX.add(64, (b, t) -> {
         if (z.age < 0) return;
         float in = ease(t / 3), out = sat((z.left + 1 - b.partial) / 3F), k = in * out * (own(a) ? 0.5F : 1), pulse = 1 + 0.08F * Mth.sin(t * 2.7F);
         if (k < 0.02F) return;
         Vec3 w = z.was.lerp(z.dir, 0.5), n = w.normalize(), p0 = z.from.add(own(a) ? new Vec3(0, -0.35, 0).add(n.scale(1.2)) : Vec3.ZERO);
         float len = (float)w.length() * ease(t / 2.4);
         List<Vec3> p = new ArrayList<>();
         int m = 14;
         for (int i = m; i >= 0; i--) p.add(p0.add(n.scale(len * Math.pow(i / (double)m, 1.4))));
         float u = len / 9, go = t * 0.42F;
         line(b, SKY, p, 1.75F * k * pulse, u * 0.6F + go * 0.2F, go * 0.2F, 0xFFFFFF, 0.88F * Math.min(1, k * 2));
         line(b, RAY, p, 2.4F * k * pulse, u - go, -go, c[1], 0.95F);
         line(b, RAY, p, 1.35F * k, u * 1.4F - go * 1.7F, -go * 1.7F, c[2], 1);
         line(b, CineFX.GLOW, p, 0.62F * k * pulse, 0.5F, 0.5F, c[3], 1);
         line(b, CineFX.GLOW, p, 0.34F * k, 0.5F, 0.5F, c[3], 1);
         Vec3 x = perp(n), y = n.cross(x);
         for (int j = 0; j < 2; j++) { List<Vec3> h = new ArrayList<>(); for (int i = 0; i <= 40; i++) { double g = len * i / 40.0, an = j * Math.PI + g * 0.62 - t * 0.9, r = 1.25 * k * Math.min(1, 0.3 + g * 0.2); h.add(p0.add(n.scale(g)).add(x.scale(Math.cos(an) * r)).add(y.scale(Math.sin(an) * r))); } line(b, CineFX.STREAK, h, 0.11F * k, 0, 1, c[j == 0 ? 2 : 3], 0.9F); }
         for (int i = 0; i < 4; i++) { double g = (t * 1.9 + i * len / 4) % Math.max(1, len); b.disc(PRESS, p0.add(n.scale(g)), n, k * (1.7F + 0.5F * i % 2), t * 0.3F, c[1], 0.55F * (float)(1 - g / len)); }
         if (!own(a)) { b.disc(GALAXY, p0, n, 2.3F * k, t * 0.3F, 0xFFFFFF, 1); b.disc(VORTEX, p0.add(n.scale(0.2)), n, 1.5F * k, -t * 0.5F, c[2], 0.9F); b.board(CineFX.FLARE, p0, 2.2F * k * pulse, t * 0.05F, c[3], 0.9F); }
         Vec3 e = p0.add(n.scale(len));
         b.board(CineFX.FLARE, e, 3.4F * k * pulse, t * 0.13F, c[3], 1);
         b.board(CineFX.GLOW, e, 3 * k, 0, c[1], 1);
      }, () -> {
         if (z.age < 0) return;
         z.age++;
         if (--z.left < 0) { z.age = -1; return; }
         Vec3 e = z.from.add(z.dir), n = z.dir.normalize();
         spray(e, n.scale(-1), 0.5, 0.4, 7, c, 11, 0.01F);
         if (z.age % 2 == 0) { WangFX.dust(e, 2, 5); WangFX.rubble(e, 1.6F, 3); WangLens.ripple(e, 7, 1.1F, 8); WangLens.jolt(z.from, 0.9F); }
         for (int i = n(z.from, 2); i > 0; i--) { double g = rnd() * z.dir.length(); star(z.from.add(n.scale(g)).add(CineFX.ball().scale(1.3)), n.scale(0.1), 0.16F + 0.16F * rnd(), 14, c); }
      });
   }
   /** like strip, but of one width from end to end */
   private static void line(Brush b, RenderType k, List<Vec3> p, float w, float u0, float u1, int col, float a) {
      VertexConsumer o = b.out.getBuffer(k);
      Vec3 l1 = null, l2 = null;
      float lu = 0, la = 0;
      int m = p.size();
      for (int i = 0; i < m; i++) {
         Vec3 c = p.get(i), s = p.get(Math.min(m - 1, i + 1)).subtract(p.get(Math.max(0, i - 1))).cross(c.subtract(b.eye));
         if (s.lengthSqr() < 1e-9) continue;
         s = s.normalize().scale(w);
         float u = Mth.lerp(i / (float)(m - 1), u0, u1), al = a * sat((c.distanceTo(b.eye) - 0.4) / 1.2);
         Vec3 h1 = c.add(s), h2 = c.subtract(s);
         if (l1 != null) { b.v(o, l1.x, l1.y, l1.z, lu, 0.02F, col, la); b.v(o, h1.x, h1.y, h1.z, u, 0.02F, col, al); b.v(o, h2.x, h2.y, h2.z, u, 0.98F, col, al); b.v(o, l2.x, l2.y, l2.z, lu, 0.98F, col, la); }
         l1 = h1; l2 = h2; lu = u; la = al;
      }
   }

   /** stars that come when they are called: one out of the sky, or two from both sides */
   private static void fall(Vec3 at, Vec3 way, LivingEntity v, int run, boolean down, int[] c) {
      int ticks = Math.max(3, run);
      if (down) {
         Vec3 from = at.add(way.scale(-9)).add(0, 26, 0);
         CineFX.add(ticks + 1, (b, t) -> { float k = sat(t / ticks); k = k * k; Vec3 p = from.lerp(at, k), d = at.subtract(from).normalize(); List<Vec3> l = List.of(p.subtract(d.scale(11 * Math.min(1, k * 3))), p.subtract(d.scale(5 * Math.min(1, k * 3))), p.add(d.scale(0.4))); strip(b, SKY, l, 2, 0, 1, 0xFFFFFF, 0.95F, null); strip(b, RAY, l, 2.6F, -t * 0.3F, 1 - t * 0.3F, c[1], 1, null); strip(b, RAY, l, 1.3F, -t * 0.5F, 1 - t * 0.5F, c[3], 0.9F, null); ball(b, p, 1.15F, 1, t * 0.03F, c); b.board(CineFX.GLOW, p, 3, 0, c[1], 0.9F); b.board(CineFX.FLARE, p, 3.2F, t * 0.1F, c[3], 0.9F); b.disc(CineFX.RING, at.add(0, 0.1, 0), Y, 4.4F * (1.15F - k), 0, c[2], 0.25F + 0.7F * k); });
         return;
      }
      Vec3 x = perp(way), y = way.cross(x);
      for (int i = 0; i < 2; i++) {
         int j = i;
         List<Vec3> path = new ArrayList<>();
         CineFX.add(ticks + 5, (b, t) -> { float k = sat(t / ticks), q = 5.6F * (1 - k * k) + 0.1F, a = 1 - sat((t - ticks) / 5); double an = j * Math.PI + k * 3.4; Vec3 m = v == null ? at : mid(v, b.partial), p = m.add(x.scale(Math.cos(an) * q)).add(y.scale(Math.sin(an) * q * 0.55)); if (t <= ticks) { path.add(p); if (path.size() > 26) path.remove(0); } strip(b, SKY, path, 0.42F, 0, 0.6F, 0xFFFFFF, a, null); strip(b, CineFX.STREAK, path, 0.5F, 0, 1, c[1 + j], a, null); if (t <= ticks) { ball(b, p, 0.42F, 1, t * 0.03F + j * 0.5F, c); b.board(CineFX.GLOW, p, 1.15F, 0, c[1 + j], 1); b.board(CineFX.FLARE, p, 1.2F, t * 0.1F, c[3], 1); } });
      }
   }

   // ------------------------------------------------------------------ what each technique does to the air, at the tick at which it really strikes
   private static void art(LivingEntity a, LivingEntity v, Vec3 at, Vec3 d, Vec3 w, int f, Denji.Move m, int n, int[] c) {
      Vec3 side = perp(w), g = CineFX.under(at.add(0, 0.4, 0)), up = side.cross(w).normalize();
      boolean low = at.y - g.y < 2.4;
      if (m == Denji.Move.EXECUTION) { last(a, v, at, w, side, g, f, n, c); return; }
      switch (f) {
         case 90 -> {
            switch (m) {
               case BURST -> { if (n == 0) { if (a != null) helix(at.add(0, 0.2, 0), new Vec3(0, 1.8, 0), 1.7F, 1.3F, 1.8F, 4, 16, 0.55F, 0.2F, c, 1); whirl(g.add(0, 0.06, 0), Y, 0.8F, 3.4F, 17, c, 0.5F, 0.8F); } else { splash(g, 2.4F, c); crown(g, 0.8F, 6, 1.7F, 16, WATER, c[1], 1, 0.6F); drops(at.add(0, 1, 0), Y, 0.45, 20, c); WangLens.ripple(at.add(0, 1, 0), 7, 1, 12); } }
               case SIGNATURE -> { if (n == 0) return; float k = 0.9F + 0.3F * n; gust(at, w, 0.6 * k, 4 * k, 12, 9 * k, c, 0.13F); for (int i = 0; i < n + 1; i++) { int j = i; later(1 + i, () -> { fan(POOL, WATER, at.add(w.scale(j * 0.8 - 0.6)), w, side.scale(j % 2 == 0 ? 1 : -1).add(0, 0.7 - 0.3 * j, 0).normalize(), -1.2, 1.2, 1.1F, 1.7F + 0.2F * j, 1.4F, 12, c, 1); }); } drops(at, w, 0.7, 10 * k, c); WangLens.ripple(at, 4 * k, 0.6F * k, 11); if (n >= 3) flash(at, c[1], 2); }
               case ULTIMATE -> { // the river breaks the rock
                  for (int i = 0; i < 3; i++) { double q = i * 2.094; fan(POOL, WATER, at.subtract(w.scale(0.4)), w, side.scale(Math.cos(q)).add(up.scale(Math.sin(q))), -1.3, 1.3, 1.3F, 2.3F, 2.6F, 15, c, 1); }
                  helix(at, w.scale(6), 0.4F, 1.7F, 1.8F, 4, 16, 0.8F, 0.24F, c, 1); gust(at, w, 1.1, 6.5, 13, 12, c, 0.16F); if (low) splash(g.add(w.scale(1.4)), 2, c); drops(at, w, 0.9, 24, c); flash(at, c[1], 2); WangLens.ripple(at, 8, 1.3F, 14); WangLens.jolt(at, 1.6F); }
               case GRIP -> { fan(POOL, WATER, at, w, up, -1.6, 1.6, 0.9F, 1.6F, 0.6F, 12, c, 1); gust(at, w, 0.5, 2.6, 9, 6, c, 0.1F); }
               default -> { CineFX.add(10, (b, t) -> { for (int i = 0; i < 3; i++) b.disc(CineFX.RING, at.add(w.scale(i * 0.55 * ease(t / 10))), w, (0.3F + (1 - 0.22F * i) * ease(t / 10)), 0, c[i == 0 ? 3 : 2], (1 - t / 10) * (1 - i * 0.2F)); }); gust(at, w, 0.5, 3, 10, 7, c, 0.1F); drops(at, w, 0.5, 9, c); WangLens.ripple(at, 3.2F, 0.6F, 9); }
            }
         }
         case 91 -> {
            switch (m) {
               case BURST -> { press(at.add(0, 1, 0), Y, 3.6F + 1.7F * n, 11, c, 1); crown(g, 0.6F, 4 + 1.6F * n, 1.5F, 12, TEAR, c[1], 0.9F, 0.7F); if (n == 0) { inked(at.add(0, 1.2, 0), 2.1F, 6, c); if (a != null) glint(a, 10, c); smoke(at.add(0, 0.6, 0), 0.9, 6, c[0], 0.7F, 24, 0.7F, 0.02); } WangFX.dust(g, 1.4F, 7); WangLens.ripple(at.add(0, 1, 0), 6 + 2 * n, 1.1F, 11); WangLens.jolt(at, 1); }
               case WAVE -> { gust(at, w, 1.2, 10, 12, 14, c, 0.2F); for (int i = 0; i < 3; i++) { int j = i; later(1 + i * 2, () -> press(at.add(w.scale(1 + 2.6 * j)), w, 1.3F + 0.75F * j, 9, c, 1 - 0.2F * j)); } if (low) for (int i = 1; i < 5; i++) { Vec3 q = CineFX.under(at.add(w.scale(i * 2))); WangFX.dust(q, 1, 3); WangFX.rubble(q, 0.9F, 2); } WangLens.ripple(at.add(w.scale(2)), 6, 1.1F, 11); WangLens.jolt(at, 1); }
               case ULTIMATE -> { inked(at.add(0, 1, 0), 2.7F, 7, c); crown(g, 0.6F, 6, 2.2F, 15, TEAR, c[1], 1, 0.6F); press(at.add(0, 0.6, 0), Y, 6, 13, c, 1); flash(at.add(0, 1, 0), c[1], 2); }
               default -> { inked(at, 1.2F, 6, c); gust(at, w, 0.7, 4, 10, 9, c, 0.15F); press(at, w, 1.6F, 9, c, 1); }
            }
         }
         case 92 -> {
            switch (m) {
               case BURST, ULTIMATE -> {
                  if (n == 0) { // the whirlwind that cuts iron
                     int life = m == Denji.Move.BURST ? 17 : 16; float big = m == Denji.Move.BURST ? 1 : 1.35F;
                     CineFX.add(life, (b, t) -> { Vec3 o = a == null ? at : a.getPosition(b.partial); float k = ease(t / 5) * sat((life - t) / 5); for (int i = 0; i < 9; i++) { double ph = i * 1.3 + t * (0.9 + 0.06 * i); float r = big * (1.2F + 0.27F * i) * k; List<Vec3> p = new ArrayList<>(); for (int j = 0; j <= 14; j++) { double q = ph + j * 0.17; p.add(o.add(Math.cos(q) * r, 0.15 + i * 0.36 * big + 0.1 * Math.sin(q * 2), Math.sin(q) * r)); } strip(b, RIP, p, 0.16F * big, 0, 1, c[0], k * 0.8F, null); strip(b, TEAR, p, 0.13F * big, 0, 1, c[i % 3 == 0 ? 1 : 2], k, null); strip(b, CineFX.STREAK, p, 0.03F, 0, 1, c[3], k, null); } });
                     crown(g, 1, 4 * big, 1, 14, RIP, CineFX.dust(CineFX.ground(at), at), 0.6F, 0.4F); WangFX.dust(g, 1.6F, 9); WangFX.rubble(g, 1.1F, 5); return;
                  }
                  for (int i = 0; i < 3; i++) { double q = i * 1.05; gash(at.add(0, 1.2, 0), side.scale(Math.cos(q)).add(up.scale(Math.sin(q))), side.scale(-Math.sin(q)).add(up.scale(Math.cos(q))), 2.7F, 15, c); }
                  gust(at.add(0, 1, 0), w, 1.4, 5, 11, 12, c, 0.13F); WangFX.cracks(g, 3.6F, 60, 92, 0.2F); flash(at.add(0, 1, 0), c[1], 2);
               }
               case CROSS -> { gash(at, side.add(up).normalize(), up.subtract(side).normalize(), 1.7F, 14, c); gash(at, side.subtract(up).normalize(), up.add(side).normalize(), 1.7F, 14, c); gust(at, w, 0.8, 3.4, 9, 7, c, 0.1F); }
               case SIGNATURE -> { double q = n * 1.05 + 0.3; gash(at.add(w.scale(0.25 * n)), side.scale(Math.cos(q)).add(up.scale(Math.sin(q))), side.scale(-Math.sin(q)).add(up.scale(Math.cos(q))), 1.45F + 0.3F * n, 15 + 2 * n, c); gust(at, w, 0.7, 2.4 + n, 8, 5, c, 0.09F); }
               default -> { double q = m == Denji.Move.SMASH ? 1.4 : 0.5; gash(at.add(0, m == Denji.Move.SMASH ? 1 : 0, 0), side.scale(Math.cos(q)).add(up.scale(Math.sin(q))), side.scale(-Math.sin(q)).add(up.scale(Math.cos(q))), 1.8F, 13, c); gust(at, w, 0.7, 3, 9, 6, c, 0.1F); }
            }
         }
         case 93 -> {
            switch (m) {
               case SLASH4 -> { helix(at, new Vec3(0, 4, 0), 0.5F, 1.4F, 2, 3, 13, 0.8F, 0.15F, c, 1); whirl(g.add(0, 0.07, 0), Y, 0.6F, 2.4F, 12, c, 0.8F, 1); }
               case BURST, SIGNATURE, ULTIMATE -> {
                  if (n == 0) { float r = m == Denji.Move.BURST ? 4 : m == Denji.Move.ULTIMATE ? 3.8F : 3; int life = m == Denji.Move.BURST ? 16 : m == Denji.Move.ULTIMATE ? 28 : 9; Vec3 q = m == Denji.Move.BURST ? at.add(0, 0.9, 0) : at, nor = m == Denji.Move.ULTIMATE ? w : Y; whirl(q, nor, r, 0.7F, life, c, 0.75F, 1); whirl(q.add(nor.scale(0.35)), nor, r * 0.7F, 0.4F, life, c, 1.1F, 0.8F); if (low) whirl(g.add(0, 0.07, 0), Y, r * 1.2F, 1, life, c, 0.5F, 0.6F); int[] k = {0}; CineFX.add(life, (b, t) -> {}, () -> { if (k[0]++ % 2 == 0) inward(q, r * 1.3, 5, c); }); WangLens.hole(q, 0.7F, life); WangFX.stones(g, r, (int)(8 * GarouTune.power()), life, 0.012F); return; }
                  Vec3 q = m == Denji.Move.BURST ? at.add(0, 0.9, 0) : at;
                  if (m == Denji.Move.ULTIMATE) { helix(q, w.scale(9), 0.5F, 1.9F, 2.6F, 5, 18, 1, 0.24F, c, 1); for (int i = 0; i < 4; i++) { int j = i; later(1 + i * 2, () -> whirl(q.add(w.scale(1.5 + 1.8 * j)), w, 0.6F, 1.7F + 0.5F * j, 11, c, j % 2 == 0 ? 1 : -1, 1)); } gust(q, w, 1.2, 8, 14, 10, c, 0.15F); flash(q, c[1], 2); WangLens.ripple(q, 9, 1.4F, 14); WangLens.jolt(q, 1.6F); }
                  else { helix(q.subtract(0, 1, 0), new Vec3(0, 4, 0), 0.4F, 2.4F, 1.8F, 4, 14, 0.8F, 0.18F, c, 1); whirl(q, Y, 0.6F, 4, 13, c, -0.8F, 1); spray(q, Y, 0.5, 0.3, 16, c, 12, 0.02F); WangLens.ripple(q, 6, 1.1F, 11); WangLens.jolt(q, 0.9F); }
               }
               default -> { whirl(at, w, 0.3F, 1.5F, 11, c, 0.95F, 1); helix(at.subtract(w.scale(0.3)), w.scale(3), 0.2F, 0.85F, 1.6F, 3, 11, 0.8F, 0.11F, c, 1); if (m == Denji.Move.SLASH5) gust(at, w, 0.6, 3.6, 10, 6, c, 0.1F); }
            }
         }
         case 94 -> {
            switch (m) {
               case DASH, LUNGE -> { Vec3 q = m == Denji.Move.LUNGE ? at.add(d) : v == null ? at : mid(v, 1); for (int i = 0; i < 3; i++) zap(at.add(CineFX.ball().scale(0.3)).add(0, m == Denji.Move.DASH ? 1 : 0, 0), q.add(CineFX.ball().scale(0.4)), 0.35F, 6 + i, c); if (m == Denji.Move.LUNGE) { Vec3 p = at; CineFX.add(10, (b, t) -> { float z = 1 - t / 10; List<Vec3> l = List.of(p, p.lerp(q, 0.5), q); strip(b, RIP, l, 0.34F * z, 0, 1, 0x05010B, z, null); strip(b, TEAR, l, 0.22F * z, 0, 1, c[2], z, null); }); } }
               case WAVE -> { // a cut through nothing, twenty blocks long
                  WangFX.rift(at.add(d.scale(0.5)), d, 10, 16, 94, 0.18F); for (int i = 1; i < 6; i++) { Vec3 p = at.add(d.scale(i / 6.0)); zaps(p, 0.9, 2, 0.16F, 6, c); if (i % 2 == 0) press(p, w, 1.2F, 8, c, 0.6F); } gust(at, w, 0.4, 7, 10, 6, c, 0.09F); WangLens.ripple(at.add(w.scale(3)), 5, 0.9F, 10); }
               case BURST -> { if (n < 5) { zaps(at, 1.5, 5, 0.26F, 6, c); inked(at, 0.95F, 5, c); if (a != null) shade(a, 9, 0x1C0838, 0.75F); } else { press(at.add(0, 1, 0), Y, 7, 12, c, 1); zaps(at.add(0, 1, 0), 5, 9, 0.42F, 9, c); WangFX.cracks(g, 4.4F, 54, 94, 1); smoke(at.add(0, 1, 0), 0.8, 7, 0x0A0314, 0.9F, 24, 0.8F, 0.02); flash(at.add(0, 1, 0), c[1], 2); WangLens.ripple(at.add(0, 1, 0), 8, 1.2F, 12); } }
               case SIGNATURE -> { if (n == 0) { Vec3 p = at.subtract(w.scale(1.6)); CineFX.add(16, (b, t) -> { float z = Math.min(1, t) * sat((16 - t) / 12); b.ribbon(CineFX.STREAK, p, at.add(w.scale(2.6 * ease(t / 3))), 0.02F, 0.10F * z, c[3], z, z); b.ribbon(CineFX.GLOW, p, at.add(w.scale(2.6 * ease(t / 3))), 0.05F, 0.3F * z, c[1], z, z); }); later(6, () -> zaps(at, 0.9, 4, 0.14F, 6, c)); later(10, () -> inward(at, 1.6, 9, c)); } else { nil(at, 2.1F, c); zaps(at, 2.4, 9, 0.34F, 9, c); } }
               case ULTIMATE -> { // the fist that kills gods
                  Vec3 q = at.add(w.scale(1.2)); nil(q, 2.6F, c); for (int i = 0; i < 7; i++) zap(q, q.add(w.scale(5 + 3 * rnd())).add(CineFX.ball().scale(2.4)), 0.5F, 9 + i % 3, c); gust(at, w, 1.1, 9, 14, 13, c, 0.18F); WangFX.glass(q, w, 2.6F, 20, 94); press(q, w, 5, 13, c, 1); flash(q, c[1], 2); WangLens.shatter(q, 0.55F, 9); WangLens.ripple(q, 10, 1.7F, 15); WangLens.jolt(q, 2); if (low) WangFX.cracks(g.add(w.scale(2)), 4.6F, 70, 94, 1); }
               default -> { inked(at, 1, 5, c); zaps(at, 1.5, 5, 0.24F, 7, c); gust(at, w, 0.5, 4.4, 9, 6, c, 0.1F); }
            }
         }
         case 95 -> {
            int soil = CineFX.dust(CineFX.ground(at), at);
            switch (m) {
               case DASH -> { WangFX.cracks(g, 1.5F, 40, 95, 0.35F); crown(g, 0.3F, 2, 0.7F, 11, RIP, soil, 0.8F, 0.5F); WangFX.dust(g, 1.2F, 6); WangFX.rubble(g, 1.1F, 4); WangLens.jolt(g, 0.7F); }
               case WAVE -> { crown(g, 0.4F, 2.6F, 1.4F, 13, RIP, soil, 0.9F, 0.5F); boulders(g.add(w.scale(1.6)), 1.4, 5, 0.42); WangFX.dust(g, 1.5F, 8); press(at.add(0, 0.3, 0), Y, 3.4F, 11, c, 0.9F); WangLens.jolt(g, 1.5F); }
               case BURST -> { float r = 3 + 1.7F * n; crown(g, 0.6F, r * 1.6F, 0.9F + 0.55F * n, 14 + 2 * n, RIP, soil, 0.95F, 0.6F); if (n == 2) { crown(g, 0.6F, r * 1.35F, 1.4F, 13, TEAR, c[1], 0.7F, 0.6F); inked(g.add(0, 1.2, 0), 2.6F, 6, c); flash(g.add(0, 1, 0), c[1], 2); } boulders(g, 1.6 + n, 3 + 3 * n, 0.32 + 0.07 * n); WangFX.dust(g, 1.5F + 0.5F * n, 9 + 4 * n); WangLens.ripple(g.add(0, 0.5, 0), r * 1.8F, 1 + 0.3F * n, 12); WangLens.jolt(g, 1.2F + 0.6F * n); }
               case ULTIMATE -> { if (n == 0) { for (int i = 0; i < 4; i++) { int j = i; later(1 + i * 2, () -> { press(at.add(0, 2.1, 0), Y, 3 + j * 1.6F, 11, c, 0.8F); WangLens.ripple(at.add(0, 2, 0), 5 + 2 * j, 0.7F, 9); }); } WangFX.stones(at, 5.5F, (int)(20 * GarouTune.power()), 26, 0.006F); if (a != null) glint(a, 14, c); WangLens.jolt(at, 1.2F); return; } float k = n == 3 ? 2 : 1; crown(g, 0.6F, 5 * k, 1.5F * k, 14 + (int)(5 * k), RIP, soil, 1, 0.6F); boulders(g.add(w.scale(n == 3 ? 3 : 0)), 2 * k, 5 * k, 0.34 + 0.16 * k); WangFX.dust(g, 1.6F * k, (int)(9 * k)); WangLens.ripple(g.add(0, 0.6, 0), 7 * k, 0.9F * k, 13); WangLens.jolt(g, 1.4F * k); if (n == 3) { crown(g, 0.8F, 8, 2.1F, 16, TEAR, c[1], 0.8F, 0.6F); inked(g.add(0, 1.6, 0), 3.4F, 7, c); flash(g.add(0, 1, 0), c[1], 2); } }
               default -> { float k = m == Denji.Move.SIGNATURE || m == Denji.Move.SMASH ? 1.5F : 1; press(g.add(0, 0.35, 0), Y, 4 * k, 12, c, 1); crown(g, 0.5F, 3.4F * k, 1.3F * k, 15, RIP, soil, 0.95F, 0.55F); boulders(g, 1.4 * k, 4 * k, 0.4); WangFX.dust(g, 1.4F * k, (int)(8 * k)); if (k > 1) inked(g.add(0, 1.2, 0), 2.4F, 6, c); WangLens.jolt(g, 1.3F * k); }
            }
         }
         case 96 -> {
            switch (m) {
               case SLASH4 -> { press(at.add(0, 0.5, 0), Y, 2.8F, 10, c, 0.9F); feathers(at.add(0, 1, 0), new Vec3(0, 0.15, 0), 1.5, 7, 30, c); gust(at.add(0, 0.6, 0), Y, 0.7, 4, 10, 8, c, 0.1F); if (low) WangFX.dust(g, 1.2F, 7); }
               case BURST -> { // an eye of wind with him in it
                  int life = 17; CineFX.add(life, (b, t) -> { Vec3 o = a == null ? at : a.getPosition(b.partial); float k = ease(t / 5) * sat((life - t) / 5); for (int i = 0; i < 8; i++) { double ph = -i * 0.9 - t * (0.62 - 0.02 * i); float r = (0.9F + 0.42F * i) * k; List<Vec3> p = new ArrayList<>(); for (int j = 14; j >= 0; j--) { double q = ph + j * 0.2; p.add(o.add(Math.cos(q) * r, -0.3 + i * 0.55, Math.sin(q) * r)); } strip(b, RIP, p, 0.22F, 0, 1, c[0], k * 0.6F, null); strip(b, TEAR, p, 0.22F, 0, 1, c[1 + i % 2], k * 0.9F, null); } });
                  feathers(at.add(0, 1.5, 0), new Vec3(0, 0.05, 0), 3.4, 15, 34, c); crown(g, 1, 5, 1.4F, 16, RIP, CineFX.dust(CineFX.ground(at), at), 0.6F, 0.4F); WangLens.ripple(at.add(0, 1, 0), 6, 0.8F, 12); }
               case SIGNATURE, WAVE -> { if (m == Denji.Move.SIGNATURE && n == 0) { press(at.add(0, 0.6, 0), Y, 3.4F, 10, c, 0.9F); feathers(at.add(0, 1, 0), new Vec3(0, 0.1, 0), 1.8, 8, 28, c); if (low) WangFX.dust(g, 1.5F, 9); return; } Vec3 o = side.scale(1.2); gust(at.add(o), w, 1.4, 11, 14, 12, c, 0.2F); gust(at.subtract(o), w, 1.4, 11, 14, 12, c, 0.2F); for (int i = -1; i <= 1; i += 2) fan(RIP, TEAR, at.subtract(w.scale(0.6)), w, side.scale(i).add(0, 0.35, 0).normalize(), 0.1, 1.5, 1.6F, 3.2F, 3, 12, c, 1); for (int i = 0; i < 3; i++) { int j = i; later(1 + i * 2, () -> press(at.add(w.scale(1.5 + 2.6 * j)), w, 2.2F + j, 10, c, 0.9F - 0.2F * j)); } feathers(at.add(w), w.scale(0.28), 2, 12, 32, c); WangLens.ripple(at.add(w.scale(3)), 9, 1.2F, 13); WangLens.jolt(at, 1.1F); }
               case ULTIMATE -> { if (n == 0) { press(at.add(0, 0.5, 0), Y, 5, 12, c, 1); crown(g, 0.6F, 4.6F, 2, 14, TEAR, c[2], 0.8F, 0.3F); feathers(at.add(0, 1, 0), new Vec3(0, 0.22, 0), 2.4, 14, 40, c); gust(at, Y, 1, 7, 13, 10, c, 0.13F); return; } inked(at, 2.8F, 7, c); press(at, Y, 6, 13, c, 1); gust(at, w, 1.4, 9, 12, 12, c, 0.18F); flash(at, c[1], 2); }
               default -> { fan(RIP, TEAR, at.subtract(w.scale(0.8)), w, side.add(0, 0.5, 0).normalize(), -1.3, 1.3, 1, 1.9F, 1.2F, 11, c, 1); fan(RIP, TEAR, at.subtract(w.scale(0.8)), w, side.scale(-1).add(0, 0.5, 0).normalize(), -1.3, 1.3, 1, 1.9F, 1.2F, 11, c, 1); gust(at, w, 0.8, 4, 10, 7, c, 0.12F); feathers(at, w.scale(0.13), 1.4, 6, 28, c); }
            }
         }
         default -> {
            switch (m) {
               case BURST -> { if (n == 0) { galaxy(p -> g.add(0, 0.08, 0), Y, 8.4F, 15, 0.08F, 1); Vec3 top = at.add(0, 5.4, 0); CineFX.add(14, (b, t) -> { float k = ease(t / 6); ball(b, top, 1.05F * k, sat((14 - t) / 2), t * 0.03F, c); b.board(CineFX.GLOW, top, 3.2F * k, 0, c[1], 0.8F); b.disc(GALAXY, top, new Vec3(0.2, 1, 0.1), 3.6F * k, t * 0.3F, 0xFFFFFF, k * sat((14 - t) / 3)); }); WangFX.stones(at, 7, (int)(22 * GarouTune.power()), 13, 0.014F); WangLens.hole(top, 1.6F, 13); } else { crown(g, 8, 0.6F, 2.6F, 9, TEAR, c[1], 0.8F, 0.1F); press(g.add(0, 0.2, 0), Y, 10, 13, c, 1); WangFX.cracks(g, 8, 70, 97, 0.8F); CineFX.add(8, (b, t) -> { for (int i = 0; i < 26; i++) { double q = i * 2.4, r = 1 + 7 * hash(i); float z = 1 - t / 8; Vec3 p = g.add(Math.cos(q) * r, 7 * (1 - ease(t / 3)), Math.sin(q) * r); b.ribbon(CineFX.STREAK, p, p.add(0, 5 * z, 0), 0.12F, 0, c[1 + i % 3], z, 0); } }); WangFX.dust(g, 3, 18); WangLens.ripple(g.add(0, 0.5, 0), 16, 1.6F, 14); WangLens.jolt(g, 2); } }
               case GRIP -> { LivingEntity x = v; if (n == 0) { galaxy(p -> x == null ? at : mid(x, p), new Vec3(0.3, 1, 0.2), 1.9F, 15, 0.35F, 1); if (x != null) CineFX.add(8, (b, t) -> { Vec3 p = mid(x, b.partial); float z = sat((8 - t) / 4); for (int i = 0; i < 3; i++) b.disc(CineFX.RING, p, new Vec3(Math.sin(i * 2.1 + t * 0.2), 0.7, Math.cos(i * 2.1 + t * 0.2)), 1.5F - 0.5F * ease(t / 6), 0, c[1 + i % 3], z); }); } else { press(at, Y, 3, 10, c, 1); gust(at, w, 0.6, 5, 9, 7, c, 0.12F); } }
               case ULTIMATE -> { if (n == 0) { LivingEntity e = a; CineFX.add(20, (b, t) -> { if (e == null) return; Vec3 p = limb(e, RIGHT, e.getEyePosition(b.partial).add(e.getViewVector(b.partial).scale(1.3)).add(0, -0.3, 0)); float k = ease(t / 16) * (own(e) ? 0.55F : 1); Vec3 z = e.getViewVector(b.partial); ball(b, p, 0.52F * k, 1, t * 0.04F, c); b.board(CineFX.GLOW, p, 2.4F * k, 0, c[1], 0.9F); b.board(CineFX.FLARE, p, 2.6F * k, t * 0.12F, c[3], 0.9F); for (int i = 0; i < 3; i++) b.disc(i == 0 ? GALAXY : CineFX.RING, p, z.add(Math.sin(t * 0.13 + i * 2), Math.cos(t * 0.1 + i), 0).normalize(), k * (1.9F - 0.35F * i), t * 0.2F, i == 0 ? 0xFFFFFF : c[i], 0.95F); }); int[] k = {0}; CineFX.add(18, (b, t) -> {}, () -> { k[0]++; Vec3 p = limb(e, RIGHT, at); inward(p, 4.6, 5, c); if (k[0] % 5 == 0) WangLens.ripple(p, 5, -0.6F, 6); }); WangLens.hole(at, 0.9F, 19); if (e == MC.player) { CineFX.dusk(0.55F, 38, 0x02020A); WangLens.rim(0.7F, 34); } } else { press(at, w, 5, 13, c, 1); galaxy(p -> at, w, 4.4F, 18, 0.4F, 1); WangLens.ripple(at, 9, 1.6F, 14); WangLens.lines(at, 0.8F, 8); } }
               case SMASH -> { nova(at.add(0, 1, 0), 5.4F, 1, c); crown(g, 0.8F, 8, 1.7F, 17, RIP, CineFX.dust(CineFX.ground(at), at), 0.9F, 0.6F); }
               default -> { galaxy(p -> at.add(w.scale(0.25)), w, 1.7F, 13, 0.4F, 1); press(at, w, 2, 10, c, 0.9F); gust(at, w, 0.5, 4.4, 10, 6, c, 0.11F); for (int i = n(at, 7); i > 0; i--) star(at, w.scale(0.1 + 0.16 * rnd()).add(CineFX.ball().scale(0.06)), 0.14F + 0.16F * rnd(), 14, c); WangLens.ripple(at, 4, 0.8F, 9); }
            }
         }
      }
   }
   /** light that burns inward: black, with an edge */
   private static void nil(Vec3 at, float r, int[] c) {
      CineFX.add(11, (b, t) -> {
         float k = ease(t / 4) * r, a = sat((11 - t) / 6), z = k * 0.42F * a;
         Vec3 n = at.subtract(b.eye).normalize(), x = perp(n), y = n.cross(x);
         for (int i = 0; i < 18; i++) { double p = i * 0.349, q = p + 0.349; b.solid(at, at.add(x.scale(Math.cos(p) * z)).add(y.scale(Math.sin(p) * z)), at.add(x.scale(Math.cos(q) * z)).add(y.scale(Math.sin(q) * z)), at, 0x020006, 1); }
         b.board(CineFX.RING, at, z * 1.3F, 0, c[3], a);
         b.board(CineFX.GLOW, at, k * 1.1F, 0, c[1], a * 0.8F);
         b.board(GLINT, at, k * 1.25F, 0.4F, c[1], a);
      });
   }

   /** the beats of the last technique, each at the moment the server lets it land */
   private static void last(LivingEntity a, LivingEntity v, Vec3 at, Vec3 w, Vec3 side, Vec3 g, int f, int n, int[] c) {
      int[] beats = GarouArt.BEATS[f - 90];
      boolean end = n == beats.length - 1;
      switch (f) {
         case 90 -> { double q = n * 1.9; Vec3 o = side.scale(Math.cos(q)).add(0, Math.sin(q), 0); fan(POOL, WATER, at.subtract(w.scale(0.7)), w, o, -1.4, 1.4, 0.9F, end ? 2.6F : 1.5F, end ? 2 : 0.7F, end ? 16 : 11, c, 1); if (n == 2 || end) { helix(at.subtract(0, end ? 0 : 1, 0), new Vec3(0, end ? -3.4 : 4, 0), 0.4F, 1.6F, 1.8F, 4, 15, 0.8F, 0.18F, c, 1); drops(at, Y, 0.6, 18, c); } if (n > 2 && !end) press(at, Y, 1.4F, 8, c, 0.6F); if (end) { flash(at, c[1], 2); gust(at, new Vec3(0, -1, 0), 1.2, 6, 11, 10, c, 0.16F); } }
         case 91 -> { inked(at, end ? 2.6F : 1.05F, 6, c); if (n % 2 == 0 || end) press(at, w, end ? 5 : 1.9F, 10, c, 1); gust(at, end ? new Vec3(0, -1, 0) : w, 0.6, end ? 5 : 2.6, 9, end ? 12 : 5, c, 0.13F); if (end) flash(at, c[1], 2); }
         case 92 -> { double q = n * 1.35 + 0.4; Vec3 up = new Vec3(0, 1, 0); float k = end ? 3.1F : n < 4 ? 1 : 1.6F; gash(at, side.scale(Math.cos(q)).add(up.scale(Math.sin(q))), side.scale(-Math.sin(q)).add(up.scale(Math.cos(q))), k, end ? 26 : 13, c); if (end) { gash(at, side.scale(Math.cos(q + 1.57)).add(up.scale(Math.sin(q + 1.57))), side.scale(-Math.sin(q + 1.57)).add(up.scale(Math.cos(q + 1.57))), k, 26, c); gust(at, w, 1.4, 7, 13, 14, c, 0.14F); flash(at, c[1], 2); WangLens.ripple(at, 7, 1.2F, 12); } }
         case 93 -> { if (n == 100) { whirl(at, w, 4.2F, 0.8F, 24, c, 0.8F, 1); if (at.y - g.y < 3) whirl(g.add(0, 0.07, 0), Y, 5, 1, 26, c, 0.45F, 0.8F); WangLens.hole(at, 0.9F, 20); return; } whirl(at, w, 0.3F, end ? 5 : 1.8F, end ? 20 : 11, c, n % 2 == 0 ? 0.9F : -0.9F, 1); if (end) { helix(at, w.scale(10), 0.6F, 2.4F, 3, 6, 22, 1.1F, 0.26F, c, 1); for (int i = 0; i < 5; i++) { int j = i; later(2 + 2 * i, () -> whirl(at.add(w.scale(2 * j)), w, 0.6F, 2 + 0.5F * j, 12, c, j % 2 == 0 ? 1 : -1, 1)); } flash(at, c[1], 2); WangLens.ripple(at, 11, 1.7F, 16); WangLens.jolt(at, 2); } }
         case 94 -> { if (end) { nil(at, 4, c); zaps(at, 5, 14, 0.5F, 12, c); WangFX.glass(at, w, 3.2F, 24, 94); press(at, w, 7, 15, c, 1); WangLens.shatter(at, 0.8F, 12); flash(at, c[1], 2); WangLens.ripple(at, 13, 2, 17); smoke(at, 1, 10, 0x0A0314, 1.1F, 34, 0.85F, 0.03); } else { zaps(at, 1.3, 4, 0.24F, 5, c); if (n % 3 == 0) inked(at, 1, 5, c); if (n == beats.length - 2) { WangLens.thaw(); zaps(at, 2.4, 6, 0.3F, 9, c); } } }
         case 95 -> { int soil = CineFX.dust(CineFX.ground(g), g); boolean low = at.y - g.y < 3; press(at, end ? Y : w, end ? 8 : 3, end ? 17 : 11, c, 1); if (low) { crown(g, 0.6F, end ? 10 : 4, end ? 3 : 1.4F, end ? 24 : 15, RIP, soil, 1, 0.6F); boulders(g, end ? 5 : 2, end ? 16 : 5, end ? 0.62 : 0.4); WangFX.dust(g, end ? 3.4F : 1.7F, end ? 22 : 9); } inked(at, end ? 3.8F : 1.8F, 7, c); if (end) flash(at, c[1], 2); }
         case 96 -> { if (n == 100) return; feathers(at, new Vec3(0, end ? 0.2 : 0.04, 0), end ? 4 : 1.4, end ? 26 : 4, 34, c); if (end) { crown(g, 0.8F, 9, 3.6F, 21, TEAR, c[2], 1, 0.35F); press(at, Y, 8, 16, c, 1); inked(at, 3.2F, 7, c); flash(at, c[1], 2); } else fan(RIP, TEAR, at.subtract(w.scale(0.8)), w, side.scale(n % 2 == 0 ? 1 : -1).add(0, 0.6 - 0.4 * (n % 4), 0).normalize(), -1.2, 1.2, 1, 1.7F, 1, 10, c, 1); }
         default -> {
            switch (n) {
               case 100 -> { if (a == MC.player || v == MC.player) { CineFX.dusk(0.8F, 112, 0x020208); WangLens.rim(0.6F, 106); } galaxy(p -> g.add(0, 0.09, 0), Y, 11, 104, 0.02F, 0.95F); WangLens.ripple(at.add(0, 1, 0), 16, 1.3F, 18); }
               case 101 -> { LivingEntity x = v; galaxy(p -> x == null ? at : mid(x, p), new Vec3(0.2, 1, 0.3), 2.8F, 24, 0.25F, 1); WangFX.stones(at, 6, (int)(20 * GarouTune.power()), 22, 0.01F); WangLens.hole(at, 1, 14); }
               case 102 -> { WangFX.rift(at, side.add(0, 1.1, 0), 4.6F, 24, 97, 0.7F); gate(p -> at, w, 2.6F, 20, c); WangLens.shatter(at, 0.8F, 12); WangLens.jolt(at, 1.6F); }
               case 103 -> { WangLens.hole(at, 1.1F, 22); if (a == MC.player || v == MC.player) WangLens.rim(0.95F, 34); WangFX.stones(g, 7, (int)(24 * GarouTune.power()), 26, 0.008F); }
               default -> { galaxy(p -> at, w, 2.2F, 14, 0.35F, 1); inked(at, 1.5F, 6, c); }
            }
         }
      }
   }

   // ------------------------------------------------------------------ what he is when he does nothing
   static void presence(LivingEntity e, int f, boolean own) {}
   private static void live(LivingEntity e, Trace q) {
      int f = q.form, t = e.tickCount;
      int[] c = pal(f);
      Vec3 m = mid(e, 1), was = q.was;
      q.was = m;
      if (own(e) || e.isInvisible() || !near(m) || was == null) return;
      double v = m.distanceTo(was);
      // the eyes do not keep up with him: where he moves fast, their light stays a moment
      if (f != 90 && f != 93 && v > 0.17 && v < 3 && t % 4 == 0) for (int i = EYE; i <= EYE2; i++) { int j = i; float from = t; CineFX.add(9, (b, k) -> { if (own(e)) return; List<Vec3> p = smooth(q.between(j, Math.max(from, e.tickCount + b.partial - 5), from + 4), 20); float a = 1 - sat((k - 3) / 6); strip(b, CineFX.STREAK, p, 0.052F, 0, 1, c[f == 97 ? 2 : 1], a, null); strip(b, CineFX.STREAK, p, 0.018F, 0, 1, c[3], a, null); }); }
      switch (f) {
         case 90 -> { if (v < 0.03 && t % 58 == 0) { Vec3 h = limb(e, EYE, e.getEyePosition()), w = Vec3.directionFromRotation(0, e.yHeadRot); for (int i = 0; i < 2; i++) CineFX.puff(h.add(0, -0.14, 0), w.scale(0.022 + 0.01 * i).add(0, 0.004, 0), 0.07F, 0.012F, 20, 0xDDE8EE, 0.22F); } }
         case 91 -> { if (t % 9 == 0) smoke(e.position().add(0, 0.15, 0), 0.25, 1, c[0], 0.3F, 20, 0.45F, 0.012); }
         case 92 -> {
            int w = rage.getOrDefault(e.getId(), 0);
            if (w >= 20 && t % (w >= 60 ? 6 : 12) == 0) smoke(m.add(CineFX.ball().scale(0.35)), 0.2, 1, c[0], 0.3F + w * 0.003F, 22, 0.35F + w * 0.003F, 0.035);
            if (w >= 40 && v > 0.12 && t % 4 == 0) for (int i = 0; i < 2; i++) stroke(e, 92, i, 5, 0.16F + w * 0.002F, c);
            if (w >= 60 && t % 40 < 20 && t % 10 == 0) { Vec3 h = limb(e, EYE, e.getEyePosition()); CineFX.puff(h.add(0, -0.2, 0), Vec3.directionFromRotation(0, e.yHeadRot).scale(0.05), 0.12F, 0.014F, 18, 0xE8E0DC, 0.4F); }
         }
         case 93 -> { if (t % 34 == 0) { Vec3 p = limb(e, t % 68 == 0 ? RIGHT : LEFT, null); if (p != null) { int l = t % 68 == 0 ? RIGHT : LEFT; CineFX.add(24, (b, k) -> { Vec3 h = limb(e, l, null); if (h == null || own(e)) return; float a = Math.min(1, k / 6) * sat((24 - k) / 8); List<Vec3> s = new ArrayList<>(); for (int i = 0; i <= 16; i++) { double an = i * 0.55 + k * 0.28; s.add(h.add(Math.cos(an) * 0.17, 0.42 - i * 0.034, Math.sin(an) * 0.17)); } strip(b, WATER, s, 0.045F, 0, 1, c[1], a, null); strip(b, CineFX.STREAK, s, 0.016F, 0, 1, c[2], a, null); }); } } }
         case 94 -> { if (t % 13 == 0) { Vec3 p = limb(e, CineFX.R.nextInt(4), null); if (p != null) zap(p, p.lerp(m, 0.55).add(CineFX.ball().scale(0.2)), 0.075F, 5, c); } }
         case 96 -> { if (!e.onGround() && t % 11 == 0) feathers(m, new Vec3(0, -0.02, 0), 0.7, 1.4, 28, c); if (!e.onGround() && v > 0.3 && t % 5 == 0) for (int i = WING; i <= WING2; i++) stroke(e, 96, i, 5, 0.45F, c); }
         case 97 -> { if (t % 15 == 0) star(m.add(CineFX.ball().scale(0.8)), new Vec3(r() * 0.01, 0.012, r() * 0.01), 0.10F + 0.08F * rnd(), 26, c); if (t % 90 == 0 && v < 0.05) WangLens.ripple(m, 3, 0.28F, 30); }
         default -> {}
      }
      // whoever is heavy is heard by the ground
      if (f == 95 || f == 92) for (int i = 0; i < 2; i++) {
         Vec3 p = q.at(HEEL + i);
         if (p == null) continue;
         Vec3 g = CineFX.under(p.add(0, 0.4, 0));
         boolean on = p.y - g.y < 0.17;
         if (on && !q.down[i] && v > 0.06) {
            if (f == 95) { boolean run = v > 0.2; WangFX.cracks(g, run ? 1.05F : 0.65F, 46, 95, run ? 0.3F : 0.1F); WangFX.dust(g, run ? 0.9F : 0.5F, run ? 5 : 3); if (run) { WangFX.rubble(g, 0.7F, 2); crown(g, 0.2F, 1.2F, 0.35F, 9, RIP, CineFX.dust(CineFX.ground(g), g), 0.6F, 0.5F); } WangLens.jolt(g, run ? 0.34F : 0.14F); }
            else if (v > 0.2) WangFX.dust(g, 0.4F, 2);
         }
         q.down[i] = on;
      }
   }

   /** which picture of him belongs to what the server calls a parry or a signature */
   static String clip(Client.View v, String clip) {
      if (!Garou.is(v.form()) || MC.level == null) return clip;
      if (clip.equals("parry")) { Long at = clashes.get(v.packet().entity()); return at != null && MC.level.getGameTime() - at < 10 ? "clash" : clip; }
      if (!clip.equals("signature")) return clip;
      int k = echoing(who(v.packet().entity()));
      if (k <= 0) return clip;
      return switch (Denji.Move.values()[Mth.clamp(k & 255, 0, Denji.Move.values().length - 1)]) {
         case WAVE, CERO, SAW_THROW, SIGNATURE -> "wave";
         case CROSS -> "cross";
         case BURST, CYCLONE -> "burst";
         case GRIP, HOOK -> "grip";
         case SMASH -> "smash";
         case LUNGE, DASH -> "lunge";
         case FLURRY -> "flurry";
         case SLASH1 -> "slash1"; case SLASH2 -> "slash2"; case SLASH3 -> "slash3"; case SLASH4 -> "slash4";
         default -> "slash5";
      };
   }

   static void tick() {
      if (MC.level == null) { reset(); return; }
      if (MC.isPaused()) return;
      long time = MC.level.getGameTime();
      TRACES.entrySet().removeIf(e -> e.getKey().isRemoved() || e.getKey().level() != MC.level || e.getKey().tickCount - e.getValue().seen > 200);
      for (Map.Entry<LivingEntity, Trace> e : List.copyOf(TRACES.entrySet())) if (e.getKey().tickCount - e.getValue().seen <= 2 && Garou.is(e.getValue().form)) live(e.getKey(), e.getValue());
      if (time % 40 == 0) { clashes.values().removeIf(x -> time - x > 20); walls.values().removeIf(x -> time - x > 20); echoes.values().removeIf(x -> x[1] < time); }
   }
   static void reset() { TRACES.clear(); BOLTS.clear(); RAYS.clear(); echoes.clear(); clashes.clear(); walls.clear(); rage.clear(); copies.clear(); open = null; }
}
