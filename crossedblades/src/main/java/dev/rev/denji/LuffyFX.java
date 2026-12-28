package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;

/**
 * Rubber. It knows where every fist and foot of the model really is, lets a stretched limb reach the one it is meant for,
 * and hangs the wind, the steam and the blow itself on that very fist.
 */
final class LuffyFX {
   private static final Minecraft MC = Minecraft.getInstance();
   private static final Vec3 UP = new Vec3(0, 1, 0);
   private static final int KEEP = 28;
   private static final String[] LIMB = {"rightArm", "rightForearm", "rightHand", "rightUpperSkin", "rightLowerSkin",
      "leftArm", "leftForearm", "leftHand", "leftUpperSkin", "leftLowerSkin",
      "rightLeg", "rightShin", "rightFoot", "rightThighSkin", "rightShinSkin",
      "leftLeg", "leftShin", "leftFoot", "leftThighSkin", "leftShinSkin"};
   private static final Map<String, Integer> INDEX = new HashMap<>();
   static { for (int i = 0; i < LIMB.length; i++) INDEX.put(LIMB[i], i); }

   private LuffyFX() {}

   // ------------------------------------------------------------------ the limbs as they are drawn
   /** 0 right fist, 1 left fist, 2 right foot, 3 left foot */
   static final class Track {
      final Vec3[][] tip = new Vec3[4][KEEP];
      final float[] when = new float[KEEP];
      final Vec3[] root = new Vec3[4], knee = new Vec3[4];
      final float[] thick = {0.12F, 0.12F, 0.12F, 0.12F}, far = new float[4];
      int n, form = 50;
      float now = -100;
      String move = "";
      long shown = -1000;
      /** where the blow of this move is meant to land, and how it was found */
      Vec3 aim;
      int prey = -1;
      double range;

      Vec3 at(int limb) { return n == 0 ? null : tip[limb][(n - 1) % KEEP]; }
      boolean fresh() { return MC.level != null && MC.level.getGameTime() - shown < 3; }
   }

   private static final Map<LivingEntity, Track> TRACKS = new WeakHashMap<>();
   static final Matrix4f VIEW = new Matrix4f();
   private static boolean viewed;

   private static Track open;
   private static LivingEntity who;
   private static float partial;
   private static Rig rig;
   private static boolean measured;
   private static final float[] pull = new float[4];
   private static final Matrix4f[] swing = {new Matrix4f(), new Matrix4f(), new Matrix4f(), new Matrix4f()};
   private static final boolean[] swung = new boolean[4];

   static void view(Matrix4f m) { VIEW.set(m).invert(); viewed = true; }
   static void clear() { TRACKS.clear(); }
   static Track track(LivingEntity e) { return TRACKS.computeIfAbsent(e, k -> new Track()); }

   static void begin(LivingEntity e, Rig r, int form, String move, float age, float p) {
      open = null;
      if (!viewed || MC.level == null || CineFX.capturing() || e == null) return;
      Track t = track(e);
      if (t.n > 0 && (Math.abs(e.tickCount + p - t.now) > 6 || t.form != form)) t.n = 0;
      if (!move.equals(t.move)) { t.move = move; if (move.isEmpty() || move.startsWith("c_")) t.aim = null; }
      t.form = form;
      open = t;
      who = e;
      rig = r;
      partial = p;
      measured = false;
      for (int i = 0; i < 4; i++) { pull[i] = 1; swung[i] = false; }
   }

   static void end() { open = null; }

   static boolean viewed() { return viewed; }
   static Vec3 world(Matrix4f pose, float x, float y, float z) {
      Vector3f q = VIEW.transformPosition(pose.transformPosition(x, y, z, new Vector3f()));
      return MC.gameRenderer.getMainCamera().getPosition().add(q.x, q.y, q.z);
   }

   private static GeoBone bone(String n) { return (GeoBone)rig.renderer.getGeoModel().getBakedModel(rig.mesh).getBone(n).orElse(null); }

   private static Vector3f pivot(PoseStack s, GeoBone b, float down) {
      return s.last().pose().transformPosition(new Vector3f(b.getPivotX() / 16, (b.getPivotY() - down) / 16, b.getPivotZ() / 16));
   }

   private static void chain(PoseStack s, String... names) {
      for (String n : names) { GeoBone b = bone(n); if (b != null) RenderUtils.prepMatrixForBone(s, b); }
   }

   /** how far the clip itself has let this limb out, in model units */
   private static float out(int limb) {
      GeoBone a = bone(LIMB[limb * 5 + 1]), b = bone(LIMB[limb * 5 + 2]);
      return a == null || b == null ? 0 : Math.max(0, -a.getPosY()) + Math.max(0, -b.getPosY());
   }

   /** once a frame, before the first bone is drawn: how much more rubber each limb needs, and which way */
   private static void measure(PoseStack at) {
      measured = true;
      Track t = open;
      if (t.aim == null) return;
      Matrix4f here = new Matrix4f(at.last().pose());
      Vec3 cam = MC.gameRenderer.getMainCamera().getPosition();
      LivingEntity prey = t.prey >= 0 && MC.level.getEntity(t.prey) instanceof LivingEntity l && l.isAlive() ? l : null;
      Vec3 goal = prey == null ? t.aim : prey.getPosition(partial).add(0, prey.getBbHeight() * 0.62, 0);
      Vector3f g = new Matrix4f(here).invert().transformPosition(new Matrix4f(VIEW).invert().transformPosition(new Vector3f((float)(goal.x - cam.x), (float)(goal.y - cam.y), (float)(goal.z - cam.z))));
      for (int i = 0; i < 4; i++) {
         float peak = Reach.of(t.form, t.move, i);
         if (peak < 7) continue;
         float now = out(i), k = Mth.clamp(now / peak, 0, 1);
         if (k < 0.12F) continue;
         k = k * k * (3 - 2 * k);
         String side = i % 2 == 0 ? "right" : "left";
         PoseStack s = new PoseStack();
         chain(s, "root", "hips");
         if (i < 2) chain(s, "body");
         chain(s, LIMB[i * 5]);
         Vector3f from = pivot(s, bone(LIMB[i * 5]), 0);
         chain(s, LIMB[i * 5 + 1], LIMB[i * 5 + 2]);
         Vector3f tip = pivot(s, bone(LIMB[i * 5 + 2]), 1);
         Vector3f have = tip.sub(from, new Vector3f()), want = g.sub(from, new Vector3f());
         // the knuckles stop at the skin, not in the middle of the body
         float len = have.length(), rest = Math.max(0.2F, len - now / 16);
         float need = Math.max(0.3F, want.length() - (prey == null ? 0 : 0.28F));
         if (len < 0.2F || want.length() < 0.3F) continue;
         float f = Mth.clamp((need - rest) / Math.max(0.05F, peak / 16), 0.22F, 5F);
         pull[i] = Mth.lerp(k, 1, f);
         // a limb that is already on its way out is turned the last few degrees; a whip that sweeps round is not
         have.normalize();
         want.normalize();
         if (have.dot(want) < (t.move.equals("grip") ? 0.55F : -0.1F)) continue;
         Quaternionf q = new Quaternionf().rotationTo(have, want);
         q = new Quaternionf().slerp(q, k);
         swing[i].set(here).translate(from).rotate(q).translate(from.negate(new Vector3f())).mul(new Matrix4f(here).invert());
         swung[i] = true;
      }
   }

   /** called for every bone; true if the bone was changed and has to be put back */
   static LuffyView.Backup before(PoseStack pose, GeoBone b) {
      if (open == null) return null;
      if (!measured) measure(pose);
      Integer at = INDEX.get(b.getName());
      if (at == null) return null;
      int limb = at / 5, part = at % 5;
      float f = pull[limb];
      LuffyView.Backup back = null;
      if (f != 1 || swung[limb]) {
         back = new LuffyView.Backup(b);
         if (part == 0 && swung[limb]) {
            pose.last().pose().mulLocal(swing[limb]);
            pose.last().normal().mulLocal(swing[limb].normal(new org.joml.Matrix3f()));
         } else if (part == 1 || part == 2) {
            if (b.getPosY() < 0) b.updatePosition(b.getPosX(), b.getPosY() * f, b.getPosZ());
         } else if (part >= 3) {
            GeoBone next = bone(LIMB[limb * 5 + part - 2]);
            float base = limb < 2 ? 5 : 6.7F, d = next == null ? 0 : Math.max(0, -next.getPosY());
            if (d > 0) b.updateScale(b.getScaleX(), b.getScaleY() * (base + d * f) / (base + d), b.getScaleZ());
         }
      }
      return back;
   }

   /** the limb has its final shape now: remember where in the world it is */
   static void note(PoseStack pose, GeoBone b) {
      if (open == null) return;
      Integer at = INDEX.get(b.getName());
      if (at == null || at % 5 > 2) return;
      int limb = at / 5, part = at % 5;
      PoseStack s = new PoseStack();
      s.last().pose().set(pose.last().pose());
      RenderUtils.prepMatrixForBone(s, b);
      Vec3 p = world(s.last().pose(), b.getPivotX() / 16, (b.getPivotY() - (part == 2 ? 1 : 0)) / 16, b.getPivotZ() / 16);
      if (part == 0) { open.root[limb] = p; return; }
      if (part == 1) { open.knee[limb] = p; return; }
      float time = who.tickCount + partial;
      if (open.n == 0 || time - open.now > 0.02F) {
         open.n++;
         open.now = time;
         open.when[(open.n - 1) % KEEP] = time;
         for (int i = 0; i < 4; i++) open.tip[i][(open.n - 1) % KEEP] = open.n > 1 ? open.tip[i][(open.n - 2) % KEEP] : p;
      }
      open.tip[limb][(open.n - 1) % KEEP] = p;
      open.thick[limb] = 0.075F * LuffyView.size(open.form) * Math.abs(b.getScaleX());
      open.far[limb] = open.root[limb] == null ? 0 : (float)open.root[limb].distanceTo(p);
      open.shown = MC.level.getGameTime();
      if (open.n > 2 && !LIVE.containsKey(who)) ride(who, open);
   }

   // ------------------------------------------------------------------ colours
   /** air, light, heart, skin of the arm, skin of the fist */
   record Tone(int air, int glow, int core, int arm, int fist, boolean haki, boolean cloud, boolean steam) {}
   private static final int SKIN = 0xE3AE82, IRON = 0x17131C;
   private static final Tone[] TONES = {
      new Tone(0xEEF4F8, 0xBFDCF2, 0xFFFFFF, SKIN, SKIN, false, false, false),
      new Tone(0xE8E2E6, 0xFF3A28, 0xFFD9C8, SKIN, IRON, true, false, false),
      new Tone(0xFFD8D0, 0xFF7C86, 0xFFFFFF, 0xEFA08A, 0xF2A894, false, false, true),
      new Tone(0xF4ECE6, 0xFFB7A0, 0xFFFFFF, SKIN, SKIN, false, false, false),
      new Tone(0xB9CBF2, 0x4A7CFF, 0xDCE8FF, 0x5B6FA8, 0x4C5F9A, false, false, false),
      new Tone(0xFFD0C2, 0xFF4326, 0xFFE9D6, 0x7E1F1C, IRON, true, false, true),
      new Tone(0xF5CFC0, 0xF2643C, 0xFFE4D2, 0x8A2A20, IRON, true, false, true),
      new Tone(0xFFC4DA, 0xFF2F6E, 0xFFE6F0, 0x7A1A2E, IRON, true, false, true),
      new Tone(0xFFFFFF, 0x6FDCFF, 0xFFFFFF, 0xF4F1F6, 0xFFFFFF, false, true, false),
      new Tone(0xFFFFFF, 0xDB7BFF, 0xFFFFFF, 0xF4F1F6, IRON, true, true, false)
   };
   static Tone tone(int form) { return TONES[Mth.clamp(form - 50, 0, 9)]; }

   // ------------------------------------------------------------------ what always hangs on a moving fist
   private static final Map<LivingEntity, Integer> LIVE = new WeakHashMap<>();

   private static void ride(LivingEntity e, Track t) {
      LIVE.put(e, 1);
      int life = 200;
      CineFX.add(life, (b, age) -> { if (!e.isRemoved() && t.fresh()) wind(b, t, e.tickCount + b.partial); }, new Runnable() {
         int n;
         @Override public void run() {
            if (++n >= life - 1) LIVE.remove(e);
            if (e.isRemoved() || !t.fresh()) return;
            shed(e, t);
         }
      });
   }

   private static Vec3 past(Track t, int limb, float when) {
      Vec3 last = null;
      float lt = 0;
      for (int i = t.n - 1; i >= Math.max(0, t.n - KEEP + 1); i--) {
         Vec3 p = t.tip[limb][i % KEEP];
         float w = t.when[i % KEEP];
         if (p == null) return last;
         if (w <= when) return last == null ? p : p.lerp(last, Mth.clamp((when - w) / Math.max(0.001F, lt - w), 0, 1));
         last = p;
         lt = w;
      }
      return last;
   }

   /** the path of every fist that is moving fast, and the air that spirals round a stretched arm */
   private static void wind(CineFX.Brush b, Track t, float now) {
      Tone c = tone(t.form);
      for (int i = 0; i < 4; i++) {
         Vec3 tip = t.at(i);
         if (tip == null || t.root[i] == null) continue;
         float w = t.thick[i];
         double fast = tip.distanceTo(past(t, i, now - 1.2F));
         if (fast > 0.55 && !t.move.isEmpty()) {
            float a = Mth.clamp((float)(fast - 0.55) / 1.1F, 0, 1);
            Vec3 l = tip;
            for (int k = 1; k <= 9; k++) {
               Vec3 q = past(t, i, now - k * 0.34F);
               float u = 1 - k / 9F, v = 1 - (k - 1) / 9F;
               if (l.distanceToSqr(q) > 1.0E-5) {
                  b.ribbon(CineFX.STREAK, l, q, w * 3.4F * v, w * 3.4F * u, c.glow, a * v * 0.6F, a * u * 0.6F);
                  b.ribbon(CineFX.STREAK, l, q, w * 1.7F * v, w * 1.7F * u, c.air, a * v * 0.85F, a * u * 0.85F);
                  if (c.haki) b.ribbon(CineFX.SMOKE, l, q, w * 0.9F * v, w * 0.9F * u, 0x08040A, a * v, a * u);
               }
               l = q;
            }
         }
         float far = t.far[i] / LuffyView.size(t.form);
         if (far > 1.7F && !t.move.isEmpty()) arm(b, t, i, now, c, Mth.clamp((far - 1.7F) / 1.2F, 0, 1), fast);
      }
   }

   private static void arm(CineFX.Brush b, Track t, int limb, float now, Tone c, float a, double fast) {
      Vec3 r = t.root[limb], k = t.knee[limb] == null ? r.lerp(t.at(limb), 0.5) : t.knee[limb], z = t.at(limb), d = z.subtract(r);
      if (d.lengthSqr() < 0.1) return;
      Vec3 n = d.normalize(), x = Math.abs(n.y) > 0.95 ? new Vec3(1, 0, 0) : n.cross(UP).normalize(), y = x.cross(n);
      float w = t.thick[limb];
      double len = d.length();
      // two threads of air wound round it, tighter towards the fist
      int steps = Mth.clamp((int)(len * 5), 12, 60);
      for (int s = 0; s < 2; s++) {
         Vec3 l = null;
         for (int i = 0; i <= steps; i++) {
            double u = i / (double)steps, an = u * len * 2.1 - now * 1.5 + s * Math.PI, rr = w * (1.5 + 1.5 * (1 - u)) * Math.sin(Math.PI * Math.min(1, u * 1.05));
            Vec3 mid = u < 0.5 ? r.lerp(k, u * 2) : k.lerp(z, u * 2 - 1);
            Vec3 q = mid.add(x.scale(Math.cos(an) * rr)).add(y.scale(Math.sin(an) * rr));
            if (l != null) b.ribbon(CineFX.STREAK, l, q, w * 0.34F, w * 0.34F, s == 0 ? c.air : c.glow, a * 0.8F * (float)u, a * 0.8F * (float)u);
            l = q;
         }
      }
      // rings that run down the arm and are pushed off the knuckles
      for (int i = 0; i < 3; i++) {
         double u = (now * 0.16 + i / 3.0) % 1;
         Vec3 q = u < 0.5 ? r.lerp(k, u * 2) : k.lerp(z, u * 2 - 1);
         b.disc(CineFX.RING, q, n, w * (2.6F + 2.4F * (float)u), 0, i == 0 ? c.glow : c.air, a * (float)Math.sin(Math.PI * u) * 0.8F);
      }
      if (fast > 0.8) {
         b.disc(CineFX.RING, z.add(n.scale(w * 1.6)), n, w * 3.4F, 0, 0xFFFFFF, a * 0.8F);
         b.board(CineFX.GLOW, z, w * 5.5F, 0, c.glow, a * 0.75F);
      }
   }

   private static void shed(LivingEntity e, Track t) {
      Tone c = tone(t.form);
      for (int i = 0; i < 4; i++) {
         Vec3 z = t.at(i), r = t.root[i];
         if (z == null || r == null || t.move.isEmpty()) continue;
         float far = t.far[i] / LuffyView.size(t.form);
         double fast = z.distanceTo(past(t, i, t.now - 1));
         if (fast > 1.2) {
            Vec3 back = past(t, i, t.now - 1).subtract(z).normalize();
            for (int k = 0; k < CineFX.amount(2); k++) CineFX.spark(z.add(CineFX.ball().scale(t.thick[i] * 2)), back.scale(0.18), 0.03F, 5, 5, k == 0 ? 0xFFFFFF : c.glow, 0);
         }
         if (far < 1.8F) continue;
         Vec3 q = r.lerp(z, CineFX.R.nextDouble());
         if (c.steam && CineFX.amount(1) > 0) steam(q, 1, t.thick[i] * 2.6F, c);
         if (c.cloud && CineFX.amount(1) > 0) CineFX.puff(q, new Vec3(CineFX.r() * 0.02, 0.01, CineFX.r() * 0.02), t.thick[i] * 1.8F, 0.012F, 11, 0xFFFFFF, 0.55F);
      }
   }

   // ------------------------------------------------------------------ small things
   /** through his own eyes a blow at arm's length must not fill the screen */
   private static float near(Vec3 at) {
      if (!MC.options.getCameraType().isFirstPerson()) return 1;
      return Mth.clamp((float)MC.gameRenderer.getMainCamera().getPosition().distanceTo(at) / 7, 0.5F, 1);
   }

   /** a thin ring of pushed air: it frames the blow and never hides it */
   private static void gust(Vec3 at, Vec3 way, float r, int life, int c0, int c1) {
      Vec3 n = way.lengthSqr() < 0.001 ? UP : way.normalize();
      float size = r * (Math.abs(n.y) > 0.8 ? 0.8F : 0.55F * near(at)), turn = CineFX.R.nextFloat() * 6;
      CineFX.add(life, (b, t) -> {
         float k = IchigoFX.ease(t / life), a = 1 - t / life;
         b.disc(CineFX.RING, at, n, size * (0.35F + 0.65F * k), turn, c0, a * a * 0.5F);
         b.disc(CineFX.RING, at.subtract(n.scale(0.12)), n, size * (0.25F + 0.55F * k), turn + 1, c1, a * 0.55F);
      });
   }

   static void steam(Vec3 at, int n, float size, Tone c) {
      for (int i = 0; i < CineFX.amount(n); i++) CineFX.puff(at.add(CineFX.ball().scale(size)), new Vec3(CineFX.r() * 0.025, 0.05 + 0.06 * CineFX.R.nextDouble(), CineFX.r() * 0.025), size * (0.8F + 0.5F * CineFX.R.nextFloat()), 0.028F, 13 + CineFX.R.nextInt(9), IchigoFX.mix(0xFFFFFF, c.air, 0.7F), 0.42F);
   }

   private static void clouds(Vec3 at, int n, float size, double push) {
      for (int i = 0; i < CineFX.amount(n); i++) {
         double a = (i + CineFX.R.nextDouble()) * Math.PI * 2 / Math.max(1, n);
         CineFX.puff(at.add(Math.cos(a) * size, CineFX.r() * 0.2, Math.sin(a) * size), new Vec3(Math.cos(a) * push, 0.02 + 0.04 * CineFX.R.nextDouble(), Math.sin(a) * push), size * 0.55F, 0.03F, 17 + CineFX.R.nextInt(8), i % 4 == 0 ? 0xFFF1C8 : 0xFFFFFF, 0.8F);
      }
   }

   private static void dust(Vec3 at, int n, float size, double push) {
      int c = CineFX.dust(CineFX.ground(at), at);
      for (int i = 0; i < CineFX.amount(n); i++) {
         double a = CineFX.R.nextDouble() * 6.28;
         CineFX.puff(at.add(Math.cos(a) * size * 0.4, 0.12, Math.sin(a) * size * 0.4), new Vec3(Math.cos(a) * push, 0.03 + 0.04 * CineFX.R.nextDouble(), Math.sin(a) * push), 0.32F * size, 0.045F, 14 + CineFX.R.nextInt(10), c, 0.5F);
      }
   }

   /** black lightning with a coloured edge */
   private static void crackle(Vec3 at, float size, int n, int life, Tone c) {
      float seed = CineFX.R.nextFloat() * 90;
      CineFX.add(life, (b, t) -> {
         float a = Mth.clamp((life - t) / (life * 0.6F), 0, 1);
         for (int i = 0; i < n; i++) {
            int s = (int)(seed + i * 31 + (int)(t / 1.6F) * 17);
            Vec3 d = new Vec3(IchigoFX.hash(s) - 0.5, IchigoFX.hash(s + 1) - 0.42, IchigoFX.hash(s + 2) - 0.5).normalize(), l = at.add(d.scale(size * 0.15));
            for (int k = 1; k <= 5; k++) {
               Vec3 q = at.add(d.scale(size * (0.15 + 0.85 * k / 5.0))).add((IchigoFX.hash(s + k * 5) - 0.5) * size * 0.42, (IchigoFX.hash(s + k * 5 + 1) - 0.5) * size * 0.42, (IchigoFX.hash(s + k * 5 + 2) - 0.5) * size * 0.42);
               float w = 0.05F * size * (1.1F - k / 5F) + 0.012F;
               b.ribbon(CineFX.STREAK, l, q, w * 1.7F, w * 1.3F, c.glow, a * 0.85F, a * 0.7F);
               strip(b, l, q, w * 0.75F, w * 0.5F, 0x0A0408, a);
               l = q;
            }
         }
      });
   }

   /** a flat opaque strip turned to the eye */
   private static void strip(CineFX.Brush b, Vec3 p, Vec3 q, float w0, float w1, int c, float a) {
      Vec3 s = q.subtract(p).cross(p.add(q).scale(0.5).subtract(b.eye));
      if (s.lengthSqr() < 1.0E-9) return;
      s = s.normalize();
      b.solid(p.subtract(s.scale(w0)), p.add(s.scale(w0)), q.add(s.scale(w1)), q.subtract(s.scale(w1)), c, a);
   }

   private static void flames(Vec3 at, Vec3 way, int n, float size, double push) {
      for (int i = 0; i < CineFX.amount(n); i++) CineFX.flame(at.add(CineFX.ball().scale(size * 0.5)), way.scale(push * CineFX.R.nextDouble()).add(CineFX.ball().scale(push * 0.45)).add(0, 0.04, 0), size * (0.45F + 0.4F * CineFX.R.nextFloat()), 0.02F, 9 + CineFX.R.nextInt(9), i % 3 == 0 ? 0xFF9A78 : 0xFF3E18, 0x7E0806, 0.9F);
   }

   /** a box in the game's own manner: only the sides that face the eye, each with its own shade */
   private static void box(CineFX.Brush b, Vec3 p, Vec3 q, float w0, float w1, int color, float a) {
      Vec3 d = q.subtract(p);
      if (d.lengthSqr() < 1.0E-6 || a < 0.01F) return;
      Vec3 n = d.normalize(), x = (Math.abs(n.y) > 0.95 ? new Vec3(1, 0, 0) : n.cross(UP)).normalize(), y = x.cross(n);
      Vec3[] g = {x.add(y), x.subtract(y), x.scale(-1).subtract(y), y.subtract(x)}, face = {x, y.scale(-1), x.scale(-1), y};
      for (int i = 0; i < 4; i++) {
         Vec3 u = g[i], v = g[(i + 1) % 4], f = face[i];
         if (f.dot(b.eye.subtract(p.add(f.scale(w0)))) <= 0) continue;
         b.solid(p.add(u.scale(w0)), p.add(v.scale(w0)), q.add(v.scale(w1)), q.add(u.scale(w1)), CineFX.dim(color, (float)(0.78 + 0.22 * f.y - 0.08 * Math.abs(f.x))), a);
      }
      for (int e = 0; e < 2; e++) {
         Vec3 c = e == 0 ? p : q, f = e == 0 ? n.scale(-1) : n;
         float w = e == 0 ? w0 : w1;
         if (f.dot(b.eye.subtract(c)) > 0) b.solid(c.add(g[0].scale(w)), c.add(g[1].scale(w)), c.add(g[2].scale(w)), c.add(g[3].scale(w)), CineFX.dim(color, 0.86F), a);
      }
   }

   /** one more arm than he has: thrown out along a path, there and back within a few ticks */
   private static void throwArm(java.util.function.Function<Float, Vec3> from, Vec3[] path, float w, float fist, float out, float hold, float back, Tone c, float alpha) {
      float life = out + hold + back;
      CineFX.add((int)Math.ceil(life), (b, t) -> {
         if (t > life) return;
         float k = t < out ? 1 - (float)Math.pow(1 - t / out, 2.4) : t < out + hold ? 1 : 1 - (float)Math.pow((t - out - hold) / back, 1.6);
         float a = alpha * Mth.clamp((life - t) / 1.4F, 0, 1);
         Vec3 r = from.apply(b.partial);
         if (r == null) return;
         double total = 0;
         Vec3 l = r;
         for (Vec3 p : path) { total += p.distanceTo(l); l = p; }
         double left = total * k;
         l = r;
         Vec3 dir = path[0].subtract(r).normalize();
         for (Vec3 p : path) {
            double s = p.distanceTo(l);
            if (s < 1.0E-4) continue;
            dir = p.subtract(l).scale(1 / s);
            Vec3 e = left >= s ? p : l.add(dir.scale(left));
            box(b, l, e, w, w, c.arm, a);
            if (l != r && path.length < 5) box(b, l.subtract(dir.scale(w)), l.add(dir.scale(w)), w * 1.12F, w * 1.12F, c.arm, a);
            left -= s;
            l = e;
            if (left <= 0) break;
         }
         box(b, l.subtract(dir.scale(fist * 0.6)), l.add(dir.scale(fist)), fist, fist * 0.94F, c.fist, a);
         b.board(CineFX.GLOW, l, fist * 3.4F, 0, c.glow, a * 0.55F);
         if (t < out + 1) for (int i = 0; i < 2; i++) b.disc(CineFX.RING, l.subtract(dir.scale(i * fist * 2.2)), dir, fist * (2.2F + i), 0, i == 0 ? 0xFFFFFF : c.glow, a * 0.8F);
         b.ribbon(CineFX.STREAK, l, l.subtract(dir.scale(Math.min(2.4, total * k))), fist * 1.7F, 0, c.air, a * 0.7F, 0);
      });
   }

   // ------------------------------------------------------------------ the blow
   /** what it looks like when rubber meets somebody; power 0 = a tap in a storm of fists, 4 = the end of a finisher */
   static void hit(Vec3 at, Vec3 way, float power, int form) {
      Tone c = tone(form);
      Vec3 n = way.lengthSqr() < 0.01 ? UP : way.normalize();
      Vec3 x = (Math.abs(n.y) > 0.95 ? new Vec3(1, 0, 0) : n.cross(UP)).normalize(), y = x.cross(n);
      float s = (0.55F + 0.36F * power) * near(at), turn = CineFX.R.nextFloat() * 6.28F;
      int life = 6 + (int)(power * 1.6F);
      CineFX.add(life, (b, t) -> {
         float a = Mth.clamp(1 - t / life, 0, 1), k = IchigoFX.ease(t / (life * 0.5F));
         // the fist sinks in: a pressed white disc, then the air is thrown out of it
         b.disc(CineFX.GLOW, at, n, s * (0.8F + 0.5F * k), 0, c.glow, a * a * 0.8F);
         b.disc(CineFX.RING, at.add(n.scale(-0.1)), n, s * (0.4F + 1.05F * k), turn, 0xFFFFFF, a * a * 0.75F);
         b.disc(CineFX.RING, at.add(n.scale(0.35 * s * k)), n, s * (0.3F + 0.75F * k), turn + 1, c.glow, a * 0.8F);
         int m = power >= 2 ? 18 : 11;
         for (int i = 0; i < m; i++) {
            double an = turn + i * Math.PI * 2 / m + 0.22 * IchigoFX.hash(i);
            Vec3 d = x.scale(Math.cos(an)).add(y.scale(Math.sin(an))).add(n.scale(0.25 + 0.5 * IchigoFX.hash(i + 40)));
            double r0 = s * (0.35 + 1.9 * k * (0.7 + 0.3 * IchigoFX.hash(i + 9))), r1 = r0 + s * (0.55 + 0.7 * IchigoFX.hash(i + 20)) * a;
            b.ribbon(CineFX.STREAK, at.add(d.scale(r0)), at.add(d.scale(r1)), 0.075F * s * a + 0.01F, 0, i % 3 == 0 ? c.glow : c.air, a, 0);
         }
      });
      Hit.star(at, n, (0.5F + 0.4F * power) * (form == 59 ? 1.5F : 1), power >= 2 ? 6 : 4, power >= 2 ? 18 : 12, c.glow);
      if (c.steam && power >= 1) steam(at, (int)(3 + 3 * power), 0.22F * s + 0.1F, c);
      if (c.haki && power >= 1.5F) crackle(at, 0.8F * s + 0.4F, 3 + (int)power, 6 + (int)power, c);
      if (c.cloud && power >= 1) { clouds(at, (int)(5 + 4 * power), 0.32F * s, 0.07 + 0.02 * power); if (power >= 2) stars(at, n, 5 + (int)power, s); }
      if (power >= 2) {
         // a cone of driven air behind the one who was hit
         for (int i = 0; i < 3; i++) {
            int j = i;
            CineFX.add(9 + 3 * i, (b, t) -> {
               float l = 9 + 3 * j, k = IchigoFX.ease(t / l);
               b.disc(CineFX.RING, at.add(n.scale(s * (0.5 + 1.5 * j) * (0.35 + k))), n, s * (0.4F + 0.55F * k) * (1 + 0.3F * j), j, j == 1 ? c.glow : 0xFFFFFF, 0.5F * (1 - t / l));
            });
         }
         for (int i = 0; i < CineFX.amount(5 * power); i++) CineFX.spark(at.add(CineFX.ball().scale(0.4 * s)), n.scale(0.5 + 0.5 * CineFX.R.nextDouble()).add(CineFX.ball().scale(0.12)), 0.045F, 3.4F, 7 + CineFX.R.nextInt(5), i % 2 == 0 ? 0xFFFFFF : c.glow, 0);
         if (CineFX.ground(at) != null && MC.level.getBlockState(net.minecraft.core.BlockPos.containing(at.add(0, -2.2, 0))).isSolid()) dust(new Vec3(at.x, Math.floor(at.y - 0.9) + 0.05, at.z), (int)(4 * power), 1 + 0.2F * power, 0.12);
      }
   }

   /** small yellow stars, as in an old cartoon */
   private static void stars(Vec3 at, Vec3 n, int count, float s) {
      float seed = CineFX.R.nextFloat() * 40;
      CineFX.add(16, (b, t) -> {
         float a = Mth.clamp((16 - t) / 6, 0, 1);
         for (int i = 0; i < count; i++) {
            double an = seed + i * 2.4;
            Vec3 d = new Vec3(Math.cos(an), 0.35 + 0.8 * IchigoFX.hash(i + (int)seed), Math.sin(an));
            Vec3 q = at.add(d.scale(s * (0.5 + 1.7 * (1 - Math.exp(-t * 0.22))))).add(n.scale(0.3 * s)).add(0, -0.006 * t * t, 0);
            Vec3 x = new Vec3(b.right), y = new Vec3(b.up);
            double r = 0.13 * s + 0.05, sp = t * 0.22 + i;
            for (int k = 0; k < 5; k++) {
               double u = sp + k * Math.PI * 0.4, v = u + Math.PI * 0.2, w = u - Math.PI * 0.2;
               b.solid(q, q.add(x.scale(Math.cos(v) * r * 0.45)).add(y.scale(Math.sin(v) * r * 0.45)), q.add(x.scale(Math.cos(u) * r)).add(y.scale(Math.sin(u) * r)), q.add(x.scale(Math.cos(w) * r * 0.45)).add(y.scale(Math.sin(w) * r * 0.45)), k % 2 == 0 ? 0xFFFFFF : 0xFFC4E6, a);
            }
         }
      });
   }

   /** the ground turns to rubber: rings that rise and fall as they run outwards */
   private static void ripple(Vec3 at, float r, int life, Tone c) {
      CineFX.add(life, (b, t) -> {
         float a = Mth.clamp((life - t) / (life * 0.6F), 0, 1);
         for (int j = 0; j < 3; j++) {
            float k = (t - j * 3) / (life - 3);
            if (k <= 0 || k > 1) continue;
            double rr = r * IchigoFX.ease(k), tall = 0.5 * (1 - k) * (1 - j * 0.25);
            Vec3 l = null, m = null;
            for (int i = 0; i <= 40; i++) {
               double an = i * Math.PI / 20;
               Vec3 d = new Vec3(Math.cos(an), 0, Math.sin(an)), g = at.add(d.scale(rr)).add(0, 0.06, 0), h = at.add(d.scale(rr * 1.05)).add(0, 0.08 + tall, 0);
               if (l != null) { b.solid(l, g, h, m, c.air, a * (1 - k) * 0.42F); b.ribbon(CineFX.STREAK, m, h, 0.1F, 0.1F, c.glow, a * (1 - k), a * (1 - k)); }
               l = g;
               m = h;
            }
         }
      });
   }

   /** air drawn into a fist that swells */
   private static void swell(LivingEntity e, int limb, int life, float size, Tone c) {
      Track t = track(e);
      CineFX.add(life, (b, u) -> {
         Vec3 z = t.fresh() ? t.at(limb) : null;
         if (z == null) return;
         float k = u / life, a = Math.min(1, u / 2) * Mth.clamp((life - u) / 2, 0, 1), w = Math.max(size * 0.4F, t.thick[limb] * 3);
         for (int i = 0; i < 12; i++) {
            float q = (u * 0.13F + IchigoFX.hash(i)) % 1;
            Vec3 d = new Vec3(Math.cos(i * 2.4 + u * 0.1), IchigoFX.hash(i + 8) * 2 - 1, Math.sin(i * 2.4 + u * 0.1)).normalize();
            b.ribbon(CineFX.STREAK, z.add(d.scale(w * (0.5 + 2.6 * (1 - q)))), z.add(d.scale(w * (0.9 + 2.9 * (1 - q)))), 0.05F * size + 0.02F, 0, i % 3 == 0 ? 0xFFFFFF : c.glow, a * q, 0);
         }
         b.board(CineFX.GLOW, z, w * (1.3F + k), 0, c.glow, a * 0.55F * k);
         for (int i = 0; i < 2; i++) b.disc(CineFX.RING, z, UP, w * (2.6F - 1.9F * ((u * 0.12F + i * 0.5F) % 1)), 0, c.air, a * ((u * 0.12F + i * 0.5F) % 1) * 0.8F);
      });
   }

   /** a lane of wind and torn dust from the shoulder to where the blow went */
   private static void lane(Vec3 from, Vec3 to, float w, int life, Tone c, boolean fire) {
      Vec3 d = to.subtract(from);
      double len = d.length();
      if (len < 0.5) return;
      Vec3 n = d.scale(1 / len);
      int rings = Mth.clamp((int)(len / 1.3), 2, 12);
      CineFX.add(life, (b, t) -> {
         for (int i = 0; i < rings; i++) {
            float at = t - i * 0.28F;
            if (at < 0) continue;
            float k = Math.min(1, at / (life * 0.6F)), a = 1 - k;
            b.disc(CineFX.RING, from.add(n.scale(len * (i + 0.6) / rings)), n, w * (0.5F + 0.75F * IchigoFX.ease(k)) * (0.7F + 0.5F * i / rings), i, i % 2 == 0 ? 0xFFFFFF : c.glow, a * 0.6F);
         }
         float a = Mth.clamp(1 - t / (life * 0.6F), 0, 1);
         b.ribbon(CineFX.STREAK, from, to, w * 0.35F, w * 0.9F, c.air, 0, a * 0.7F);
      });
      for (int i = 0; i < CineFX.amount(len * 1.2); i++) {
         Vec3 q = from.add(n.scale(len * CineFX.R.nextDouble()));
         Vec3 g = MC.level.clip(new ClipContext(q, q.add(0, -2.6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, MC.player)).getLocation();
         if (g.y > q.y - 2.5) CineFX.puff(g.add(0, 0.1, 0), n.scale(0.1).add(CineFX.r() * 0.05, 0.035, CineFX.r() * 0.05), 0.3F * w + 0.12F, 0.035F, 13 + CineFX.R.nextInt(8), CineFX.dust(CineFX.ground(g), g), 0.42F);
         if (fire) flames(q, n, 2, 0.34F * w, 0.12);
      }
   }

   /** a wheel of arms */
   private static void wheel(Strike.S s, float r, float w, int life, Tone c, int arms, float speed) {
      LivingEntity e = s.e;
      CineFX.add(life, (b, t) -> {
         if (e.isRemoved()) return;
         float a = Math.min(1, t / 2) * Mth.clamp((life - t) / 3, 0, 1);
         Vec3 m = e.getPosition(b.partial).add(0, e.getBbHeight() * 0.62, 0);
         for (int j = 0; j < 3; j++) for (int i = 0; i < arms; i++) {
            Vec3 l = null;
            double head = i * Math.PI * 2 / arms - t * speed;
            for (int k = 0; k <= 9; k++) {
               double an = head + k * 0.13;
               Vec3 q = m.add(Math.cos(an) * r * (1 - 0.16 * j), Math.sin(an * 1 + i) * 0.16 + (j - 1) * 0.12, Math.sin(an) * r * (1 - 0.16 * j));
               float v = 1 - k / 9F;
               if (l != null) b.ribbon(CineFX.STREAK, l, q, w * (j == 0 ? 2.4F : 1.1F) * v, w * (j == 0 ? 2.4F : 1.1F) * v, j == 0 ? c.air : c.glow, a * v * 0.8F, a * v * 0.7F);
               l = q;
            }
         }
         b.disc(CineFX.RING, m, UP, r * 1.06F, t * 0.3F, c.air, a * 0.5F);
      }, () -> { if (e.onGround()) dust(e.position().add(CineFX.r() * r * 0.7, 0.05, CineFX.r() * r * 0.7), 2, 0.9F, 0.09); });
   }

   // ------------------------------------------------------------------ the timetable
   private static final double[] SPAN = {9.5, 9.5, 9.5, 9.5, 9.5, 9.5, 9.5, 14, 9.5, 13};

   /** as far as the server lets this move strike */
   private static double range(int f, String m) {
      return switch (m) {
         case "lunge" -> SPAN[f - 50];
         case "wave" -> f == 57 ? 16 : 10.5;
         case "cross" -> f == 59 ? 12 : 8;
         case "signature" -> f <= 51 ? 13 : f == 52 || f == 57 ? 9 : 6;
         case "ultimate" -> f == 57 ? 17 : f == 59 ? 15 : 11;
         case "grip" -> 14;
         case "flurry" -> f == 57 ? 9 : f == 59 ? 8 : 6.6;
         case "smash" -> f == 59 ? 7 : 5;
         case "burst" -> f == 59 ? 7 : 5.5;
         default -> f == 59 ? 6.8 : f == 53 ? 5.6 : 4.6;
      };
   }

   private static int contact(String m) { return LuffyView.contact(m); }

   private static Vec3 body(Strike.S s, Track t) {
      LivingEntity l = t.prey >= 0 && MC.level.getEntity(t.prey) instanceof LivingEntity q ? q : null;
      return l == null ? null : l.position().add(0, l.getBbHeight() * 0.62, 0);
   }

   /** where this blow lands: the one it was meant for, else the drawn fist, else the end of its reach */
   private static Vec3 land(Strike.S s, Track t, String m) {
      Vec3 b = body(s, t);
      if (b != null) { Vec3 d = b.subtract(s.eye()); return b.subtract(d.normalize().scale(Math.min(0.34, d.length() * 0.3))); }
      int limb = Reach.limb(t.form, m);
      if (!s.own && t.fresh() && limb >= 0 && t.at(limb) != null) return t.at(limb);
      return t.aim != null ? t.aim : s.p(1.6, 1.2, 0);
   }

   private static Vec3 shoulder(Strike.S s, int limb) {
      Track t = track(s.e);
      if (!s.own && t.fresh() && limb >= 0 && t.root[limb] != null) return t.root[limb];
      return s.p(0.2, s.e.getBbHeight() * 0.74 * tall(s.f), limb % 2 == 0 ? 0.3 : -0.3);
   }

   private static double tall(int f) { return f == 59 ? 2.1 : LuffyView.size(f); }

   private static void quake(Strike.S s, float p) { Strike.quake(s, p); }

   static void at(Strike.S s, String m, int t) {
      int f = s.f;
      Tone c = tone(f);
      Track k = track(s.e);
      float big = f == 59 ? 2.1F : f == 53 || f == 55 || f == 56 ? 1.35F : 1;
      if (m.equals("shift")) { change(s, t, c, big); return; }
      if (m.equals("dash") || m.startsWith("dodge_")) { step(s, m, t, c, big); return; }
      if (m.equals("parry")) { if (t == 1) { hit(s.p(0.7, 1.35 * tall(f), 0), s.way, 1.2F, f); if (f == 56 || f == 55) sway(s, 1.6F, 8, c); } return; }
      int touch = contact(m);
      boolean many = m.equals("flurry") || m.equals("burst");
      if (touch < 0 && !many) return;

      // look for the one he means until the fist leaves
      if (many || t <= touch) {
         double r = range(f, m);
         LivingEntity l = s.prey(r + 1);
         Vec3 end = s.end(m.startsWith("slash") || m.equals("counter") ? Math.min(3.2 * big, r) : r * 0.9);
         k.range = r;
         k.prey = l != null && l.distanceTo(s.e) <= r + 1 && !m.equals("burst") && l.position().subtract(s.at).multiply(1, 0, 1).normalize().dot(s.way) > 0.2 ? l.getId() : -1;
         k.aim = m.equals("burst") ? null : m.equals("smash") ? null : end;
      }
      int limb = Reach.limb(f, m);
      switch (m) {
         case "slash1", "slash2", "slash3", "slash4", "slash5", "counter" -> {
            float p = m.equals("counter") || m.equals("slash5") ? 2.2F : m.equals("slash3") ? 1.5F : 1;
            if (t == 1 && p >= 2 && f >= 51) swell(s.e, Math.max(0, limb), touch - 1, 0.7F * big, c);
            if (t == touch) {
               Vec3 at = land(s, k, m);
               Vec3 way = at.subtract(shoulder(s, limb));
               hit(at, way, p * (big > 1 ? 1.3F : 1), f);
               if (p > 2) { lane(shoulder(s, limb), at, 0.5F * big, 9, c, false); quake(s, 0.35F * big); }
               flavour(s, at, way, p, t, c);
            }
         }
         case "lunge" -> {
            if (t == 1) { stance(s, c, 1); if (f != 57) swell(s.e, Math.max(0, limb), 4, 0.6F * big, c); }
            if (f == 57 && t == 2) snakes(s, k, 2, 4, c);
            if (t == touch) far(s, k, m, 2.2F * (big > 1 ? 1.25F : 1), c, limb, false);
         }
         case "wave" -> {
            boolean fire = f == 51 || f == 52 || f == 55;
            if (t == 1) { stance(s, c, 1.3F); swell(s.e, Math.max(0, limb), 8, 0.9F * big, c); }
            if (fire && t >= 3 && t <= 9 && !s.own && k.fresh() && limb >= 0) flames(k.at(limb), UP, 5, 0.32F * big, 0.08);
            if (f == 57 && t == 5) snakes(s, k, 3, 5, c);
            if (t == touch) {
               far(s, k, m, 2.8F * (big > 1 ? 1.2F : 1), c, limb, fire);
               if (!fire) corkscrew(shoulder(s, limb), land(s, k, m), 0.42F * big, 10, c);
               else burn(s, k, land(s, k, m), big);
            }
         }
         case "cross" -> {
            if (t == 1) { stance(s, c, 1.4F); swell(s.e, 0, 10, 0.8F * big, c); swell(s.e, 1, 10, 0.8F * big, c); }
            if (t == touch) {
               far(s, k, m, 3.0F * (big > 1 ? 1.2F : 1), c, 0, false);
               Vec3 at = land(s, k, m), n = at.subtract(s.eye()).normalize();
               for (int i = 0; i < 2; i++) gust(at.add(s.side.scale(i == 0 ? 0.35 * big : -0.35 * big)), n, 2.6F * big, 11, 0xFFFFFF, c.glow);
               CineFX.cone(at, n, 2.5F * big, LuffyView.ink(f));
            }
         }
         case "grip" -> {
            if (t == 1) stance(s, c, 0.9F);
            if (t == touch) {
               Vec3 at = land(s, k, m);
               hit(at, s.side.scale(-1).add(s.way.scale(0.3)), 1.9F * (big > 1 ? 1.2F : 1), f);
               sweep(s, (float)Math.min(range(f, m), at.distanceTo(s.eye())), 0.34F * big, c);
               quake(s, 0.3F * big);
            }
         }
         case "smash" -> {
            if (t == 2) { stance(s, c, 1); swell(s.e, Math.max(0, limb), 9, 0.9F * big, c); }
            if (t == 11) CineFX.add(5, (b, u) -> { Vec3 z = !s.own && k.fresh() && limb >= 0 ? k.at(limb) : s.p(1.4, 2.4, 0); b.ribbon(CineFX.STREAK, z, z.add(0, 3.4 * big, 0), 0.5F * big, 0, c.air, 1 - u / 5, 0); });
            if (t == touch) slam(s, k, big, c, limb);
         }
         case "flurry" -> storm(s, k, t, big, c, false);
         case "burst" -> {
            if (t == 1) { stance(s, c, 1.2F); wheel(s, (float)range(f, m) * 0.86F, 0.2F * big, 22, c, f == 57 ? 5 : 3, f == 52 || f == 57 ? 0.78F : 0.56F); }
            if (t == 7 || t == 12 || t == 17) {
               boolean last = t == 17;
               for (LivingEntity l : s.around(range(f, m))) { Vec3 at = l.position().add(0, l.getBbHeight() * 0.6, 0); hit(at, at.subtract(s.at).multiply(1, 0, 1), last ? 2.2F : 1, f); }
               gust(s.at.add(0, 0.9 * tall(f), 0), UP, (float)range(f, m) * (last ? 1.5F : 1), last ? 14 : 8, 0xFFFFFF, c.glow);
               if (last) { dust(s.at.add(0, 0.05, 0), 20, 1.5F, 0.3); quake(s, 0.6F * big); if (c.haki) crackle(s.p(0, 1.1, 0), 3.4F, 7, 10, c); if (c.cloud) clouds(s.p(0, 0.4, 0), 16, 1.6F, 0.22); }
            }
         }
         case "signature" -> art(s, k, t, big, c, limb);
         case "ultimate" -> end(s, k, t, big, c, limb);
         default -> {}
      }
   }

   /** the finisher, live: rubber goes to him from wherever its owner happens to be */
   static void rush(Strike.S s, LivingEntity v, Vec3 mid, int i, boolean last) {
      int f = s.f, limb = i % 2;
      Tone c = tone(f);
      Track k = track(s.e);
      float big = f == 59 ? 2.0F : f == 53 || f == 55 || f == 56 ? 1.35F : 1;
      k.prey = v == null ? -1 : v.getId();
      k.aim = mid;
      k.range = 9;
      Vec3 from = !s.own && k.fresh() && k.root[limb] != null ? k.root[limb] : s.eye().add(s.side.scale(limb == 0 ? 0.35 : -0.35)), way = mid.subtract(from), foot = CineFX.under(new Vec3(mid.x, v == null ? s.at.y : v.getY(), mid.z));
      if (f == 57) snakes(s, k, last ? 3 : 1, 5, c);
      throwArm(b -> from, new Vec3[]{from, from.lerp(mid, 0.5).add(0, 0.1 * (limb == 0 ? 1 : -1), 0), mid}, 0.11F * big, 0.24F * big, 1.2F, 1.2F, 3.4F, c, s.own ? 0.8F : 0.95F);
      hit(mid, way, (last ? 3.4F : 1.2F + 0.2F * i) * (big > 1 ? 1.2F : 1), f);
      if (!last) {
         lane(from, mid, 0.34F * big, 7, c, false);
         flavour(s, mid, way, 1.2F, 0, c);
         return;
      }
      lane(from, mid, 0.9F * big, 13, c, f == 51 || f == 52 || f == 55);
      Hit.lines(mid, way, 2.2F * (big > 1 ? 1.4F : 1), 28, c.glow);
      gust(mid, way, 4.2F * big, 13, 0xFFFFFF, c.glow);
      flavour(s, mid, way, 3, 0, c);
      switch (f) {
         case 50 -> { corkscrew(from, mid, 0.5F, 10, c); dust(foot, 14, 1.4F, 0.2); }
         case 51, 52 -> { burn(s, k, mid, 1.4F); if (f == 51) crackle(mid, 2.4F, 9, 11, c); else steam(mid, 14, 0.7F, c); }
         case 53 -> { CineFX.boom(foot, 2.6F, LuffyView.ink(f), false, false); dust(foot, 20, 1.8F, 0.3); }
         case 54 -> { for (int j = 0; j < 5; j++) Hit.cut(mid.add(CineFX.ball().scale(0.4)), CineFX.ball(), 5, 0.08F, c.glow, j % 2 == 0, j * 0.4F); CineFX.boom(foot, 1.8F, LuffyView.ink(f), false, false); }
         case 55, 56 -> { CineFX.boom(foot, 3.0F, LuffyView.ink(f), false, false); crackle(mid, 3.2F, 12, 12, c); steam(mid, 14, 0.9F, c); }
         case 57 -> crackle(mid, 3, 12, 12, c);
         default -> { ripple(foot, 5.5F * big, 24, c); clouds(mid, 22, 0.9F * big, 0.24); stars(mid, UP, 10, 1.5F * big); bolts(mid, 4.0F * big, c); if (f == 59) CineFX.boom(foot, 3.2F, LuffyView.ink(f), false, true); }
      }
   }

   /** white hair, black sky: the lightning he can hold in his hand */
   private static void bolts(Vec3 at, float size, Tone c) {
      crackle(at, size, 10, 14, c);
      for (int i = 0; i < 2; i++) CineFX.bolt(at.add(CineFX.r() * size, -0.8, CineFX.r() * size), LuffyView.ink(58), 8);
   }

   private static void stance(Strike.S s, Tone c, float p) {
      if (!s.e.onGround()) return;
      gust(s.at.add(0, 0.07, 0), UP, 2.1F * p * (s.f == 59 ? 1.8F : 1), 10, 0xFFFFFF, c.glow);
      dust(s.at, (int)(6 * p), p, 0.11);
      if (c.steam) steam(s.p(0, 0.7, 0), (int)(5 * p), 0.4F, c);
   }

   private static void far(Strike.S s, Track k, String m, float p, Tone c, int limb, boolean fire) {
      Vec3 at = land(s, k, m), from = shoulder(s, limb);
      hit(at, at.subtract(from), p, s.f);
      lane(from, at, 0.42F + 0.17F * p, 11 + (int)p, c, fire);
      gust(from.add(at.subtract(from).normalize().scale(0.7)), at.subtract(from), 1.4F + 0.4F * p, 8, 0xFFFFFF, c.glow);
      quake(s, 0.2F * p);
      flavour(s, at, at.subtract(from), p, contact(m), c);
   }

   /** the thing no other form would leave behind */
   private static void flavour(Strike.S s, Vec3 at, Vec3 way, float p, int t, Tone c) {
      Vec3 n = way.lengthSqr() < 0.01 ? s.way : way.normalize();
      switch (s.f) {
         case 50 -> { // the wobble that runs back up a loose arm
            for (int i = 0; i < 3; i++) { int j = i; CineFX.add(8 + 2 * i, (b, u) -> b.disc(CineFX.RING, at.subtract(n.scale(0.5 + (u + j * 1.6) * 0.42)), n, 0.42F + 0.1F * j, 0, 0xFFFFFF, 0.6F * (1 - u / (8 + 2 * j)))); }
         }
         case 51 -> { if (p > 1.3F) Hit.lines(s.p(-0.4, 1.0, 0), n, 0.9F, 7, c.glow); }
         case 52 -> { Hit.lines(s.p(-0.7, 1.0, 0), n, 1.1F, 10, c.glow); steam(s.p(-0.4, 0.9, 0), 4, 0.35F, c); }
         case 53 -> { gust(at, n, 1.7F + p, 12, 0xFFFFFF, c.glow); dust(s.p(0.6, 0.05, 0), 8, 1.3F, 0.16); }
         case 54 -> { CineFX.ghost(s.e, List.of(s.p(-0.4, 0, 0.7), s.p(-0.4, 0, -0.7)), 8, 0x3E6BFF, 0.17F); for (int i = 0; i < CineFX.amount(7); i++) CineFX.puff(at.add(CineFX.ball().scale(0.4)), n.scale(0.05).add(0, 0.04, 0), 0.3F, 0.03F, 14, 0x0A1030, 0.75F); }
         case 55 -> { // he is a ball: the blow throws rings both ways
            gust(at.subtract(n.scale(0.9)), n, 1.5F + 0.5F * p, 9, 0xFFFFFF, c.glow);
            gust(at.add(n.scale(1.2)), n, 1.9F + 0.6F * p, 12, 0xFFFFFF, c.glow);
         }
         case 56 -> { gust(s.at.add(0, 0.08, 0), UP, 2.4F + p, 13, 0xFFFFFF, c.glow); dust(s.at, 9, 1.4F, 0.18); }
         case 57 -> { for (int i = 0; i < 3; i++) CineFX.spark(at, n.scale(-0.4).add(CineFX.ball().scale(0.35)), 0.06F, 4, 9, c.glow, 0); }
         case 58, 59 -> { if (p > 1.3F && s.e.onGround()) ripple(new Vec3(at.x, s.at.y, at.z), 1.8F + p, 16, c); }
         default -> {}
      }
   }

   /** a body that swells and gives back what hits it */
   private static void sway(Strike.S s, float r, int life, Tone c) {
      LivingEntity e = s.e;
      CineFX.add(life, (b, t) -> {
         float a = 1 - t / life, k = r * (0.75F + 0.35F * Mth.sin(t * 1.7F) * a);
         Vec3 m = e.getPosition(b.partial).add(0, e.getBbHeight() * 0.62 * tall(s.f), 0);
         for (int i = 0; i < 3; i++) b.disc(CineFX.RING, m, new Vec3(Math.sin(i * 2.1), 0.6 * i - 0.5, Math.cos(i * 2.1)), k * (1 + 0.12F * i), 0, i == 0 ? 0xFFFFFF : c.glow, a * 0.85F);
         b.board(CineFX.GLOW, b.behind(m, 0.6), k * 1.5F, 0, c.glow, a * 0.6F);
      });
   }

   /** arms that change their mind twice before they arrive */
   private static void snakes(Strike.S s, Track k, int n, int ticks, Tone c) {
      Vec3 to = land(s, k, k.move.isEmpty() ? "lunge" : k.move);
      LivingEntity e = s.e;
      for (int i = 0; i < n; i++) {
         double side = i % 2 == 0 ? 1 : -1, wide = 0.9 + 0.5 * CineFX.R.nextDouble();
         Vec3 from = shoulder(s, i % 2), d = to.subtract(from), right = d.normalize().cross(UP).normalize();
         Vec3[] path = {from.add(d.scale(0.22)).add(right.scale(side * wide * 1.4)).add(0, 0.4 * i, 0), from.add(d.scale(0.5)).add(right.scale(side * wide * 1.5)).add(0, 1.0 + 0.3 * i, 0), from.add(d.scale(0.66)).add(right.scale(-side * wide)).add(0, 0.7, 0), to};
         int limb = i % 2;
         throwArm(p -> e.isRemoved() ? null : s.own ? from : track(e).fresh() && track(e).root[limb] != null ? track(e).root[limb] : from, curve(from, path, 5), 0.075F, 0.15F, ticks, 1.5F, 3, c, 0.92F);
      }
   }

   /** the same corners, rounded off */
   private static Vec3[] curve(Vec3 from, Vec3[] p, int cut) {
      Vec3[] o = new Vec3[p.length * cut];
      for (int i = 0; i < p.length; i++) {
         Vec3 b = i == 0 ? from : p[i - 1], c = p[i], a = i == 0 ? b : i == 1 ? from : p[i - 2], d = i + 1 < p.length ? p[i + 1] : c;
         for (int k = 1; k <= cut; k++) {
            double u = k / (double)cut, v = u * u, w = v * u;
            o[i * cut + k - 1] = a.scale(-0.5 * w + v - 0.5 * u).add(b.scale(1.5 * w - 2.5 * v + 1)).add(c.scale(-1.5 * w + 2 * v + 0.5 * u)).add(d.scale(0.5 * w - 0.5 * v));
         }
      }
      return o;
   }

   private static void corkscrew(Vec3 from, Vec3 to, float w, int life, Tone c) {
      Vec3 d = to.subtract(from);
      if (d.lengthSqr() < 0.3) return;
      Vec3 n = d.normalize(), x = (Math.abs(n.y) > 0.95 ? new Vec3(1, 0, 0) : n.cross(UP)).normalize(), y = x.cross(n);
      double len = d.length() + 1.5;
      CineFX.add(life, (b, t) -> {
         float a = Mth.clamp((life - t) / (life * 0.7F), 0, 1);
         for (int s = 0; s < 3; s++) {
            Vec3 l = null;
            for (int i = 0; i <= 44; i++) {
               double u = i / 44.0, an = u * len * 1.9 - t * 1.1 + s * 2.094, r = w * (0.4 + 1.8 * u) * (1 + 0.06 * t);
               Vec3 q = from.add(n.scale(len * u)).add(x.scale(Math.cos(an) * r)).add(y.scale(Math.sin(an) * r));
               if (l != null) b.ribbon(CineFX.STREAK, l, q, 0.13F * w + 0.03F, 0.13F * w + 0.03F, s == 0 ? 0xFFFFFF : s == 1 ? c.air : c.glow, a * (float)u, a * (float)u);
               l = q;
            }
         }
      });
   }

   private static void burn(Strike.S s, Track k, Vec3 at, float big) {
      Vec3 n = at.subtract(s.eye()).normalize();
      flames(at, n, 26, 0.75F * big, 0.42);
      flames(at.add(n.scale(1.2)), n, 14, 0.6F * big, 0.5);
      CineFX.add(12, (b, t) -> {
         float a = 1 - t / 12, r = big * (0.8F + 1.8F * IchigoFX.ease(t / 8));
         b.board(CineFX.GLOW, at, r * 1.5F, 0, 0xF02A10, a * 0.7F);
         b.board(CineFX.GLOW, at, r * 0.5F, 0, 0xFFFFFF, a * a * a);
         b.disc(CineFX.RING, at.add(n.scale(0.12 * t)), n, r * 1.5F, t * 0.2F, 0xFF3A16, a);
      });
      if (s.e.onGround()) CineFX.boom(new Vec3(at.x, s.at.y, at.z), 1.1F * big, LuffyView.ink(51), false, false);
   }

   /** a leg that goes all the way round, as long as it has to be */
   private static void sweep(Strike.S s, float r, float w, Tone c) {
      LivingEntity e = s.e;
      Vec3 way = s.way, side = s.side;
      double high = 0.9 * tall(s.f);
      float rr = Mth.clamp(r, 1.8F, 14);
      CineFX.add(10, (b, t) -> {
         double head = Math.min(1, (t + 1.5) / 3), tail = Mth.clamp((t - 1.5) / 7, 0, 1);
         float a = Mth.clamp((10 - t) / 5, 0, 1);
         Vec3 m = e.getPosition(b.partial).add(0, high, 0), l = null, li = null;
         for (int i = 0; i <= 26; i++) {
            double u = tail + (head - tail) * i / 26, an = 1.75 - 3.1 * u;
            Vec3 d = way.scale(Math.cos(an)).add(side.scale(Math.sin(an))), q = m.add(d.scale(rr)), in = m.add(d.scale(rr * (0.86 - 0.12 * Math.sin(Math.PI * i / 26.0))));
            float v = i / 26F;
            if (l != null) {
               b.solid(l, q, in, li, c.air, a * v * 0.4F);
               b.ribbon(CineFX.STREAK, l, q, w * v, w * v, 0xFFFFFF, a * v, a * v);
               b.ribbon(CineFX.STREAK, li, in, w * 2.2F * v, w * 2.2F * v, c.glow, a * v * 0.8F, a * v * 0.8F);
            }
            l = q;
            li = in;
         }
      });
      if (s.e.onGround()) for (int i = 0; i < CineFX.amount(9); i++) { double an = 1.4 - 2.8 * CineFX.R.nextDouble(); Vec3 d = way.scale(Math.cos(an)).add(side.scale(Math.sin(an))); dust(s.at.add(d.scale(rr * (0.6 + 0.35 * CineFX.R.nextDouble()))), 1, 0.9F, 0.05); }
   }

   private static void slam(Strike.S s, Track k, float big, Tone c, int limb) {
      Vec3 z = !s.own && k.fresh() && limb >= 0 ? k.at(limb) : s.p(1.8 * big, 0, 0);
      Vec3 at = new Vec3(z.x, s.at.y, z.z);
      if (at.distanceTo(s.at) > 5.5 * big || at.distanceTo(s.at) < 0.8) at = s.p(1.9 * big, 0, 0);
      CineFX.boom(at, 1.9F * big, LuffyView.ink(s.f), false, big > 2);
      hit(at.add(0, 0.25, 0), UP, 2.6F * (big > 1 ? 1.2F : 1), s.f);
      for (int i = 0; i < 4; i++) { double a = i * Math.PI / 2 + 0.6; Strike.gouge(at, new Vec3(Math.cos(a), 0, Math.sin(a)), 2.4 * big, 0.45F * big); }
      if (c.cloud) { ripple(at, 5 * big, 22, c); clouds(at.add(0, 0.3, 0), 14, 0.9F * big, 0.2); }
      if (c.haki) crackle(at.add(0, 0.6, 0), 2.2F * big, 6, 10, c);
      if (c.steam) steam(at.add(0, 0.4, 0), 10, 0.6F, c);
      quake(s, 0.75F * big);
   }

   /** more fists than anyone can count: the real two, and all the places they have just been */
   private static void storm(Strike.S s, Track k, int t, float big, Tone c, boolean grand) {
      int first = grand ? 12 : 4, last = grand ? 23 : 18;
      if (t == 1) stance(s, c, 1.2F);
      if (t < first - 1 || t > last) return;
      Vec3 mid = land(s, k, grand ? "ultimate" : "flurry"), d = mid.subtract(s.eye());
      if (d.length() > range(s.f, grand ? "ultimate" : "flurry")) d = d.normalize().scale(range(s.f, "flurry"));
      Vec3 n = d.normalize(), x = (Math.abs(n.y) > 0.95 ? new Vec3(1, 0, 0) : n.cross(UP)).normalize(), y = x.cross(n);
      LivingEntity e = s.e;
      int arms = CineFX.amount((s.f == 52 || s.f == 57 ? 4.2 : big > 1 ? 2.2 : 3) * (grand ? 1.35 : 1));
      float w = 0.07F * (s.f == 59 ? 2.2F : big > 1 ? 1.25F : 1), fist = w * (s.f == 53 || s.f == 55 || s.f == 59 ? 3.2F : s.f == 54 ? 2.4F : 1.75F);
      double wide = (0.75 + 0.1 * d.length()) * (big > 1 ? 1.35 : 1);
      for (int i = 0; i < arms; i++) {
         int side = (t + i) % 2;
         double an = CineFX.R.nextDouble() * 6.28, r = wide * Math.sqrt(CineFX.R.nextDouble());
         Vec3 to = s.eye().add(d.scale(0.88 + 0.16 * CineFX.R.nextDouble())).add(x.scale(Math.cos(an) * r)).add(y.scale(Math.sin(an) * r));
         Vec3 from = shoulder(s, side);
         Vec3[] path = s.f == 57 ? new Vec3[]{from.lerp(to, 0.45).add(x.scale(Math.cos(an) * 1.3)).add(y.scale(Math.sin(an) * 1.1)), to} : new Vec3[]{to};
         throwArm(p -> e.isRemoved() ? null : track(e).fresh() && !s.own && track(e).root[side] != null ? track(e).root[side] : from, path, w, fist, 1.1F, 0.4F, 1.9F, c, s.own ? 0.6F : 0.85F);
         if (i % 2 == 0) CineFX.add(5, (b, u) -> { float a = 1 - u / 5; b.disc(CineFX.RING, to, n, fist * (1.6F + 0.9F * u), 0, 0xFFFFFF, a); b.board(CineFX.FLARE, to, fist * 2.6F, (float)an, c.core, a * a); });
      }
      if (t % 2 == 0 && t >= first) {
         hit(mid.add(x.scale(CineFX.r() * 0.35)).add(y.scale(CineFX.r() * 0.4)), n, t == last ? 2.3F : 0.4F, s.f);
         if (t % 4 == 0 || t == last) gust(s.eye().add(n.scale(0.9)), n, 1.5F * big, 6, 0xFFFFFF, c.glow);
         quake(s, t == last ? 0.55F * big : 0.13F);
      }
      if (t == last && !grand) { lane(s.eye(), mid, 0.8F * big, 12, c, false); flavour(s, mid, d, 2, t, c); }
      if (c.steam && t % 3 == 0) steam(s.p(0, 1.2, 0), 3, 0.4F, c);
   }

   /** the one art each of them has to himself */
   private static void art(Strike.S s, Track k, int t, float big, Tone c, int limb) {
      int f = s.f;
      if (f == 54 || f == 56) {
         // he takes the blow into his body and hands it back
         k.aim = null;
         if (t == 1) { stance(s, c, 1.3F); sway(s, 1.5F * big, 10, c); }
         if (t == 11) {
            sway(s, 2.8F * big, 12, c);
            gust(s.p(0, 1.1, 0), UP, 7.5F, 14, 0xFFFFFF, c.glow);
            gust(s.p(0, 0.1, 0), UP, 6, 16, 0xFFFFFF, c.glow);
            for (LivingEntity l : s.around(5.8)) { Vec3 at = l.position().add(0, l.getBbHeight() * 0.6, 0); hit(at, at.subtract(s.at), 2.4F, f); }
            if (c.haki) crackle(s.p(0, 1.2, 0), 3, 7, 10, c); else CineFX.ghost(s.e, List.of(s.p(0, 0, 1), s.p(0, 0, -1), s.p(1, 0, 0), s.p(-1, 0, 0)), 11, 0x3E6BFF, 0.19F);
            dust(s.at, 18, 1.6F, 0.3);
            quake(s, 0.85F);
         }
         return;
      }
      if (f == 52 || f == 57) {
         k.aim = t < 11 ? k.aim : null;
         if (t == 1) stance(s, c, 1);
         if (t == 5) { CineFX.vanish(s.p(0, 1, 0), 1.2F, LuffyView.ink(f)); steam(s.p(0, 0.8, 0), 10, 0.5F, c); }
         if (t >= 6 && t <= 10) { CineFX.ghost(s.e, null, 8, c.glow, 0.19F); if (t % 2 == 0) gust(s.p(0, 1, 0), s.way, 1.6F, 7, 0xFFFFFF, c.glow); }
         if (f == 57 && t == 6) snakes(s, k, 4, 5, c);
         if (t == 11) { far(s, k, "signature", 2.6F, c, limb, false); gust(s.p(0.6, 1, 0), s.way, 3.4F, 10, 0xFFFFFF, c.glow); }
         return;
      }
      if (f <= 51) {
         // both hands take hold far away, and the rubber does the rest
         if (t == 1) stance(s, c, 1);
         if (t == 11) {
            far(s, k, "signature", 2.3F, c, limb, false);
            Vec3 at = land(s, k, "signature");
            corkscrew(at, s.eye(), 0.3F, 9, c);
            for (int i = 0; i < CineFX.amount(14); i++) CineFX.spark(at.add(CineFX.ball()), s.eye().subtract(at).normalize().scale(0.8), 0.05F, 4, 9, i % 2 == 0 ? 0xFFFFFF : c.glow, 0);
         }
         return;
      }
      if (f == 58) { if (t == 1) stance(s, c, 1.3F); if (t == 11) gust(s.p(0.6, 1.2, 0), s.way, 2.4F, 8, 0xFFFFFF, c.glow); return; }
      // an uppercut that takes the air with it
      if (t == 1) { stance(s, c, 1.3F); swell(s.e, Math.max(0, limb), 9, 1.1F * big, c); }
      if (t == 11) {
         Vec3 at = land(s, k, "signature"), foot = new Vec3(at.x, s.at.y, at.z);
         hit(at, new Vec3(0, 1, 0).add(s.way.scale(0.35)), 2.8F * (big > 1 ? 1.15F : 1), f);
         rise(foot, 1.1F * big, 7 * big, 14, c);
         gust(foot.add(0, 0.1, 0), UP, 4.2F * big, 14, 0xFFFFFF, c.glow);
         dust(foot, 14, 1.4F * big, 0.24);
         if (c.cloud) { ripple(foot, 5.5F * big, 24, c); clouds(foot.add(0, 0.3, 0), 14, big, 0.2); }
         quake(s, 0.7F * big);
      }
   }

   /** a column of wind that turns as it climbs */
   private static void rise(Vec3 foot, float w, float tall, int life, Tone c) {
      CineFX.add(life, (b, t) -> {
         float a = Mth.clamp((life - t) / (life * 0.7F), 0, 1), up = IchigoFX.ease(t / 5);
         for (int s = 0; s < 4; s++) {
            Vec3 l = null;
            for (int i = 0; i <= 30; i++) {
               double u = i / 30.0, an = u * 7 + t * 0.9 + s * Math.PI / 2, r = w * (0.35 + 1.1 * u);
               Vec3 q = foot.add(Math.cos(an) * r, tall * u * up, Math.sin(an) * r);
               float v = a * (float)Math.sin(Math.PI * Math.min(1, u + 0.06));
               if (l != null) { b.ribbon(CineFX.STREAK, l, q, 0.3F * w, 0.3F * w, s % 2 == 0 ? c.air : c.glow, v * 0.6F, v * 0.6F); b.ribbon(CineFX.STREAK, l, q, 0.09F * w, 0.09F * w, 0xFFFFFF, v, v); }
               l = q;
            }
         }
         for (int i = 0; i < 3; i++) { float u = (t * 0.09F + i / 3F) % 1; b.disc(CineFX.RING, foot.add(0, tall * u * up, 0), UP, w * (0.8F + 1.6F * u), 0, 0xFFFFFF, a * (1 - u)); }
      });
   }

   private static void end(Strike.S s, Track k, int t, float big, Tone c, int limb) {
      int f = s.f;
      boolean storm = f == 50 || f == 52 || f == 54;
      if (t == 1) { stance(s, c, 1.5F); if (!s.own) CineFX.flash(s.p(0, 1.1, 0), 1.3F, LuffyView.ink(f), 7); }
      if (t == 3 && f != 56) swell(s.e, Math.max(0, limb), storm ? 8 : 18, 1.5F * big, c);
      if (t >= 4 && t <= 20 && t % 4 == 0 && s.e.onGround()) {
         // the ground feels it coming
         gust(s.at.add(0, 0.08, 0), UP, 2 + t * 0.12F * big, 9, 0xFFFFFF, c.glow);
         dust(s.at, 6, 1.1F * big, 0.14);
         if (c.haki) crackle(!s.own && k.fresh() && limb >= 0 ? k.at(limb) : s.p(0.5, 1.6, 0), 0.8F * big + t * 0.03F, 4, 6, c);
         quake(s, 0.1F + t * 0.012F);
      }
      if (c.steam && t < 22 && t % 2 == 0) steam(s.p(0, 0.9, 0), 4, 0.55F, c);
      if (c.cloud && t < 22 && t % 3 == 0) clouds(s.p(0, 0.3, 0), 6, 0.9F * big, 0.1);
      if (storm && t >= 11 && t <= 23) storm(s, k, t, big, c, true);
      if (f == 57 && t >= 14 && t <= 20 && t % 3 == 2) snakes(s, k, 3, 24 - t, c);
      if (f == 56 && t >= 6 && t <= 22 && t % 4 == 2) sway(s, 1.2F + t * 0.05F, 6, c);
      if (t != 24) return;
      Vec3 at = land(s, k, "ultimate"), from = shoulder(s, Math.max(0, limb)), way = at.subtract(from), n = way.normalize(), foot = new Vec3(at.x, s.at.y, at.z);
      hit(at, way, 4.2F * (big > 1 ? 1.15F : 1), f);
      lane(from, at, 1.2F * big, 17, c, f == 55);
      CineFX.cone(at, way, 4.2F * big, LuffyView.ink(f));
      for (int i = 0; i < 3; i++) gust(at.add(n.scale(i * 1.1)), n, (3.4F + 1.5F * i) * big, 12 + 3 * i, 0xFFFFFF, c.glow);
      if (at.y - s.at.y < 5) { CineFX.boom(foot, 2.6F * big, LuffyView.ink(f), true, f == 59); Strike.gouge(foot, new Vec3(n.x, 0, n.z).normalize(), 5 * big, 0.8F * big); }
      if (c.haki) crackle(at, 3.2F * big, 9, 14, c);
      if (c.cloud) { ripple(foot, 9 * big, 30, c); clouds(foot.add(0, 0.4, 0), 24, 1.6F * big, 0.28); stars(at, n, 12, 1.8F * big); }
      if (f == 55 || f == 51) flames(at, n, 24, 0.7F * big, 0.42);
      if (f == 54) CineFX.ghost(s.e, List.of(s.p(-0.8, 0, 1.2), s.p(-0.8, 0, -1.2), s.p(-1.4, 0, 0)), 12, 0x3E6BFF, 0.21F);
      if (f == 56) { sway(s, 3 * big, 12, c); rise(foot, 1.3F, 6, 16, c); }
      quake(s, 1.25F * Math.min(1.6F, big));
   }

   // ------------------------------------------------------------------ feet, and the change of gear
   private static void step(Strike.S s, String m, int t, Tone c, float big) {
      boolean dash = m.equals("dash");
      Vec3 mid = s.p(0, 1 * tall(s.f), 0);
      switch (s.f) {
         case 52, 57 -> {
            if (t == 1) { CineFX.vanish(mid, 1.1F, LuffyView.ink(s.f)); steam(s.p(0, 0.6, 0), 8, 0.4F, c); gust(s.at.add(0, 0.08, 0), UP, 2.2F, 8, 0xFFFFFF, c.glow); }
            if (t >= 2 && t <= 8) CineFX.ghost(s.e, null, 7, c.glow, 0.18F);
            if (dash && t == 6) CineFX.vanish(mid, 0.8F, LuffyView.ink(s.f));
         }
         case 55, 56, 58, 59 -> {
            // the ground, or the air itself, is a spring under his feet
            if (t == 1 || dash && t == 5) {
               for (int i = 0; i < 3; i++) { int j = i; Vec3 at = s.at.add(0, 0.08, 0); CineFX.add(9 + 2 * i, (b, u) -> b.disc(CineFX.RING, at.add(0, -0.05 * j, 0), UP, big * (0.5F + 0.34F * u * (1 - j * 0.2F)), 0, j == 1 ? c.glow : 0xFFFFFF, 1 - u / (9 + 2 * j))); }
               if (c.cloud) clouds(s.at.add(0, 0.2, 0), 8, 0.6F * big, 0.12); else steam(s.at.add(0, 0.2, 0), 8, 0.5F * big, c);
               if (s.e.onGround()) dust(s.at, 8, 1.1F * big, 0.16);
            }
            if (dash && t >= 2 && t <= 8 && t % 2 == 0) { gust(mid, s.way, 1.5F * big, 7, 0xFFFFFF, c.glow); CineFX.ghost(s.e, null, 6, c.glow, 0.13F); }
         }
         case 54 -> { if (t >= 1 && t <= 8 && t % 2 == 1) CineFX.ghost(s.e, null, 9, 0x3E6BFF, 0.19F); if (t == 1) dust(s.at, 6, 1, 0.12); }
         default -> {
            if (t == 1) { dust(s.at, 9 * (int)Math.ceil(big), 1.1F * big, 0.15); gust(s.at.add(0, 0.08, 0), UP, 1.9F * big, 8, 0xFFFFFF, c.glow); }
            if (dash && t >= 2 && t <= 7) { dust(s.at, 3, 0.8F, 0.06); if (t % 3 == 0) gust(mid, s.way, 1.3F, 7, 0xFFFFFF, c.air); }
         }
      }
      if (dash && t >= 1 && t <= 7 && !s.own) for (int i = 0; i < CineFX.amount(4); i++) CineFX.spark(mid.add(CineFX.ball().scale(0.75 * big)), s.way.scale(-0.4), 0.045F, 10, 6, i % 2 == 0 ? 0xFFFFFF : c.air, 0);
   }

   private static void change(Strike.S s, int t, Tone c, float big) {
      Vec3 foot = s.at.add(0, 0.08, 0), mid = s.p(0, 1.1, 0);
      if (t == 2) stance(s, c, 1.2F);
      if (s.f == 52 || s.f == 55 || s.f == 56 || s.f == 57) {
         // blood pumped harder and harder: every beat is stronger than the last
         if (t == 6 || t == 12 || t == 17 || t == 21 || t == 25 || t == 28) {
            float p = 0.6F + t * 0.035F;
            gust(mid, UP, 1.6F * p, 8, 0xFFFFFF, c.glow);
            gust(foot, UP, 2.4F * p, 10, 0xFFFFFF, c.glow);
            steam(s.p(0, 0.9, 0), 4 + t / 4, 0.55F, c);
            if (t > 14 && c.haki) crackle(mid, 1 + p, 4, 6, c);
            quake(s, 0.12F * p);
         }
      } else if (c.cloud) {
         if (t >= 4 && t <= 30 && t % 5 == 0) { ripple(s.at, 1.6F + t * 0.1F, 14, c); clouds(s.p(0, 0.3, 0), 7, 0.8F, 0.1); }
      } else if (t >= 5 && t <= 30 && t % 5 == 0) {
         gust(foot, UP, 1.4F + t * 0.06F, 10, 0xFFFFFF, c.glow);
         dust(s.at, 5, 1, 0.12);
         if (c.haki) crackle(mid, 1.2F, 3, 6, c);
      }
      if (t == 32) {
         hit(mid, UP, 3.2F * (big > 1 ? 1.2F : 1), s.f);
         rise(s.at, 1.2F * big, 6 * big, 20, c);
         if (c.cloud) { ripple(s.at, 8 * big, 30, c); clouds(s.p(0, 0.4, 0), 26, 1.4F * big, 0.26); stars(mid, UP, 12, 1.6F * big); }
         if (c.steam) steam(mid, 26, 0.9F * big, c);
         if (c.haki) crackle(mid, 3 * big, 8, 13, c);
         if (s.f == 54) CineFX.ghost(s.e, List.of(s.p(0, 0, 1.4), s.p(0, 0, -1.4), s.p(1.4, 0, 0), s.p(-1.4, 0, 0)), 14, 0x3E6BFF, 0.21F);
      }
   }
}
