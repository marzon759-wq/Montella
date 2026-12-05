package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.V;
import com.krolasyon.beyblade.compat.VClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * L-Drago's dragon as a real 3D creature, the fire dragon of the anime: a long Eastern dragon built every frame along
 * a spline - a glowing orange serpent body with a crest of flames down its back and four clawed legs, a lofted
 * crocodile head with swept-back horns, a white-hot eye and whiskers, a huge mane of flames streaming back from the
 * head, a flaming tail tuft and fire licking off the whole body. A glow shell around it gives the spirit look.
 *
 * The caller gives the spine (head first) in render space. Paths: {@link #coil} (wound round its bey, head reared),
 * {@link #rise} (climbing a fire column), {@link #sky} (the S / figure-eight it draws in the sky) and
 * {@link #corkscrew} (the spiralling dive).
 */
public final class DragonSpirit {
   private static final ResourceLocation SCALES = V.rl("librabeyblade", "textures/fx/dragon_scales.png");
   private static final ResourceLocation WHITE = V.rl("librabeyblade", "textures/fx/white.png");
   private static final int FULL = 15728880;
   private static final int SIDES = 14;
   // colours: a dragon of fire - deep orange-red back, bright orange flanks, yellow belly, orange glow
   private static final float[] BACK = {0.86F, 0.2F, 0.03F};
   private static final float[] FLANK = {1.0F, 0.47F, 0.06F};
   private static final float[] BELLY = {1.0F, 0.84F, 0.32F};
   private static final float[] GLOW = {1.0F, 0.4F, 0.05F};
   private static final float[] HORN = {1.0F, 0.9F, 0.55F};
   // flame colours, from the white-hot root to the red tip
   private static final float[] F_ROOT = {1.0F, 0.95F, 0.7F};
   private static final float[] F_MID = {1.0F, 0.6F, 0.1F};
   private static final float[] F_TIP = {0.9F, 0.18F, 0.02F};
   private static final Vec3 LIGHT = new Vec3(0.3, 0.9, 0.3).normalize();

   /** How much the dragon burns: 1 is the normal fire, more gives longer flames and flames all along the body. */
   public static float blaze = 1.0F;
   /** Heads of the dragon: Lightning L-Drago's dragon has three, two more necks branching off the main one. */
   public static int heads = 1;
   /** Drawing one of the extra necks: only the neck and its head, no legs and no tail. */
   static boolean neckOnly;

   private DragonSpirit() {
   }

   // ------------------------------------------------------------------ path
   /**
    * Spine of a dragon coiled around (cx,cy,cz): {@code n} points head first. {@code rise} lifts the head,
    * {@code lunge} (0..1) straightens the front of the body toward {@code target} (relative), as for a strike.
    */
   public static Vec3[] coil(int n, double cx, double cy, double cz, float t, double radius, double height, float spinDir, Vec3 target, float lunge) {
      return coil(n, cx, cy, cz, t, radius, height, spinDir, target, lunge, 0.09F);
   }

   /** As above, {@code speed} is how fast the coil turns around the bey (radians per tick). */
   public static Vec3[] coil(int n, double cx, double cy, double cz, float t, double radius, double height, float spinDir, Vec3 target, float lunge, float speed) {
      Vec3[] p = new Vec3[n];
      double headA = t * speed * spinDir;
      for (int i = 0; i < n; i++) {
         double s = (double)i / (n - 1);
         double a = headA - s * Math.PI * 2.6 * spinDir;
         double r = radius * (0.75 + 0.35 * s) + 0.25 * Math.sin(t * 0.21 + s * 9.0);
         double y = height * (1.0 - s) * (1.0 - 0.15 * s) + 0.35 * Math.sin(t * 0.17 + s * 12.0) + 0.6;
         // the neck rears up above the coil
         if (s < 0.18) {
            double k = 1.0 - s / 0.18;
            y += k * k * height * 0.35;
            r -= k * radius * 0.35;
         }
         Vec3 q = new Vec3(cx + Math.cos(a) * r, cy + y, cz + Math.sin(a) * r);
         if (lunge > 0.0F && target != null && s < 0.45) {
            double k = (1.0 - s / 0.45);
            k = k * k * lunge;
            Vec3 anchor = new Vec3(cx, cy + height * 0.6, cz);
            Vec3 strike = anchor.lerp(target, 1.0 - s / 0.45 * 0.9);
            q = q.lerp(strike, k);
         }
         p[i] = q;
      }
      return p;
   }

   /**
    * Circling the bey: the head chases its own tail around {@code center} on a helix. {@code y0} is the head's
    * height, {@code climb} how far the body trails below it, {@code turns} how many times the body winds around,
    * {@code speed} the angular speed (radians per tick) and {@code dir} the direction.
    */
   public static Vec3[] orbit(int n, Vec3 center, float t, double radius, double y0, double climb, double turns, float speed, float dir) {
      Vec3[] p = new Vec3[n];
      double headA = t * speed * dir;
      for (int i = 0; i < n; i++) {
         double s = (double)i / (n - 1);
         double a = headA - s * turns * Math.PI * 2.0 * dir;
         double r = radius * (1.0 + 0.12 * Math.sin(t * 0.23 + s * 11.0)) * (s < 0.05 ? 0.9 + s * 2.0 : 1.0);
         double y = y0 - s * climb + 0.3 * Math.sin(t * 0.19 + s * 13.0);
         p[i] = center.add(Math.cos(a) * r, y, Math.sin(a) * r);
      }
      return p;
   }

   /** Climbing a fire column: head at {@code head}, the body hanging below it and swimming from side to side. */
   public static Vec3[] rise(int n, Vec3 head, float t, double length) {
      Vec3[] p = new Vec3[n];
      for (int i = 0; i < n; i++) {
         double s = (double)i / (n - 1);
         double a = (0.5 + 1.6 * s) * Math.min(1.0, s * 4.0);
         p[i] = head.add(Math.sin(t * 0.32 - s * 9.0) * a, -s * length, Math.cos(t * 0.27 - s * 7.0) * a * 0.6);
      }
      return p;
   }

   /**
    * The dragon in the sky, as in the anime: its body drawn into a tall S / figure-eight, head on top looking down,
    * tail flicking up at the end. {@code right} and {@code up} span the plane of the shape (face it to the camera),
    * {@code w} and {@code h} its size.
    */
   public static Vec3[] sky(int n, Vec3 center, Vec3 right, Vec3 up, float t, double w, double h) {
      Vec3[] p = new Vec3[n];
      Vec3 depth = right.cross(up).normalize();
      for (int i = 0; i < n; i++) {
         double s = (double)i / (n - 1);
         double th = Math.PI * (0.08 + 1.8 * s);
         // lemniscate of Gerono: an 8 standing up; head at the top
         double x = Math.sin(2.0 * th) * 0.5 * w + Math.sin(t * 0.11 + s * 8.0) * 0.35;
         double y = Math.cos(th) * 0.5 * h + Math.sin(t * 0.09 + s * 6.0) * 0.3;
         double z = Math.sin(th * 1.5 + t * 0.05) * w * 0.18;
         p[i] = center.add(right.scale(x)).add(up.scale(y)).add(depth.scale(z));
      }
      return p;
   }

   /** The dive: head first along {@code dir}, the body trailing behind it in a widening, turning spiral. */
   public static Vec3[] corkscrew(int n, Vec3 head, Vec3 dir, float t, double length, double radius) {
      Vec3 d = dir.normalize();
      Vec3 u = Math.abs(d.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
      u = u.subtract(d.scale(u.dot(d))).normalize();
      Vec3 v = d.cross(u).normalize();
      Vec3[] p = new Vec3[n];
      for (int i = 0; i < n; i++) {
         double s = (double)i / (n - 1);
         double ph = s * Math.PI * 3.5 + t * 0.45;
         double r = radius * Math.pow(s, 0.8);
         p[i] = head.subtract(d.scale(s * length)).add(u.scale(Math.cos(ph) * r)).add(v.scale(Math.sin(ph) * r));
      }
      return p;
   }

   /**
    * The two side heads: each neck leaves the body a little behind the main head and swings out to its side, rising
    * and weaving on its own, the heads snapping their jaws out of step with the middle one.
    */
   private static void extraHeads(PoseStack pose, MultiBufferSource buf, Quaternionf cam, Vec3[] spine, float size, float t, float alpha, float jaw, float fire, Vec3 look) {
      int root = Math.min(spine.length - 2, Math.max(8, spine.length / 4));
      int k = root + 1;
      neckOnly = true;
      try {
         for (int sd = -1; sd <= 1; sd += 2) {
            Vec3[] neck = new Vec3[k];
            for (int i = 0; i < k; i++) {
               Vec3 a = spine[Math.max(0, i - 1)];
               Vec3 b = spine[Math.min(spine.length - 1, i + 1)];
               Vec3 tan = b.subtract(a);
               Vec3 side = tan.cross(new Vec3(0.0, 1.0, 0.0));
               side = side.lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
               float f = 1.0F - (float)i / (float)(k - 1);
               float out = f * f * (3.0F - 2.0F * f);
               float ph = t * 0.13F + (sd > 0 ? 0.0F : 2.1F) + i * 0.35F;
               double reach = (2.4 + 0.4 * Mth.sin(ph)) * size * out;
               double lift = (1.5 + 0.4 * Mth.sin(ph * 1.3F + 1.0F)) * size * out;
               neck[i] = spine[i].add(side.scale(reach * sd)).add(0.0, lift, 0.0);
            }
            float j = Mth.clamp(0.25F + 0.75F * Mth.sin(t * 0.21F + (sd > 0 ? 1.4F : 3.9F)) * Mth.sin(t * 0.21F + (sd > 0 ? 1.4F : 3.9F)), 0.0F, 1.0F);
            Vec3 lk = look != null ? look.add(new Vec3(look.x - spine[0].x, 0.0, look.z - spine[0].z).cross(new Vec3(0.0, 1.0, 0.0)).normalize().scale(1.2 * sd)) : null;
            render(pose, buf, cam, neck, size * 0.82F, t + 31.0F * sd, alpha, Math.max(j, jaw * 0.8F), fire * 0.7F, lk);
         }
      } finally {
         neckOnly = false;
      }
   }

   /** Blends two spines (same length) for a smooth change of pose. */
   public static Vec3[] blend(Vec3[] a, Vec3[] b, float f) {
      f = Mth.clamp(f, 0.0F, 1.0F);
      f = f * f * (3.0F - 2.0F * f);
      Vec3[] o = new Vec3[a.length];
      for (int i = 0; i < a.length; i++) {
         o[i] = a[i].lerp(b[i], f);
      }
      return o;
   }

   // ------------------------------------------------------------------ render
   /**
    * @param spine   head first, render space
    * @param size    body thickness scale (1 = 0.5 block at the thickest)
    * @param alpha   fade 0..1
    * @param jaw     jaw opening 0..1
    * @param fire    fire breath strength 0..1
    */
   public static void render(PoseStack pose, MultiBufferSource buf, Quaternionf cam, Vec3[] spine, float size, float t, float alpha, float jaw, float fire) {
      render(pose, buf, cam, spine, size, t, alpha, jaw, fire, null);
   }

   /** @param look where the head looks (render space point), or null to look along the neck */
   public static void render(PoseStack pose, MultiBufferSource buf, Quaternionf cam, Vec3[] spine, float size, float t, float alpha, float jaw, float fire, Vec3 look) {
      if (alpha <= 0.01F || spine.length < 4) {
         return;
      }
      if (heads > 1 && !neckOnly && spine.length >= 14) {
         extraHeads(pose, buf, cam, spine, size, t, alpha, jaw, fire, look);
      }
      int n = spine.length;
      Vec3[] tan = new Vec3[n];
      Vec3[] nor = new Vec3[n];
      Vec3[] bin = new Vec3[n];
      for (int i = 0; i < n; i++) {
         Vec3 a = spine[Math.max(0, i - 1)];
         Vec3 b = spine[Math.min(n - 1, i + 1)];
         tan[i] = b.subtract(a).normalize();
      }
      // parallel transport frames, the first "up" is world up
      Vec3 up = new Vec3(0.0, 1.0, 0.0);
      for (int i = 0; i < n; i++) {
         Vec3 nn = up.subtract(tan[i].scale(up.dot(tan[i])));
         if (nn.lengthSqr() < 1.0E-6) {
            nn = new Vec3(1.0, 0.0, 0.0);
         }
         nor[i] = nn.normalize();
         bin[i] = tan[i].cross(nor[i]).normalize();
         up = nor[i];
      }
      float[] rad = new float[n];
      for (int i = 0; i < n; i++) {
         float s = (float)i / (n - 1);
         float r;
         if (s < 0.06F) {
            r = 0.3F + s / 0.06F * 0.08F;
         } else if (s < 0.3F) {
            r = 0.38F + (s - 0.06F) / 0.24F * 0.14F;
         } else {
            float k = (s - 0.3F) / 0.7F;
            r = 0.52F * (1.0F - k * k * 0.92F);
         }
         rad[i] = r * size;
      }
      Matrix4f m = pose.last().pose();
      Matrix3f nm = pose.last().normal();
      // the head sits on the first spine point, looking along -tangent
      Vec3 fwd = tan[0].scale(-1.0);
      Vec3 hup = nor[0];
      {
         Vec3 want = look != null ? look.subtract(spine[0]) : new Vec3(spine[0].x, 0.0, spine[0].z);
         want = new Vec3(want.x, Math.max(-0.35 * want.horizontalDistance(), Math.min(0.15 * want.horizontalDistance(), want.y)), want.z);
         if (want.lengthSqr() > 1.0E-4) {
            fwd = fwd.scale(0.3).add(want.normalize().scale(0.7)).normalize();
            Vec3 side0 = fwd.cross(new Vec3(0.0, 1.0, 0.0));
            if (side0.lengthSqr() > 1.0E-4) {
               hup = side0.normalize().cross(fwd).normalize();
            }
         }
      }
      float hs = size * 1.45F;
      boolean geo = GeoDragon.ready();
      if (geo) {
         // the GeckoLib model of the anime's fire dragon
         GeoDragon.render(pose, buf, spine, tan, nor, rad, fwd, hup, hs, size, alpha, jaw, t);
         m = pose.last().pose();
         nm = pose.last().normal();
      } else {
         VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(SCALES));
         body(vc, m, nm, spine, nor, bin, rad, alpha, 1.0F, false);
         head(vc, null, m, nm, spine[0], fwd, hup, hs, alpha, jaw, t);
         // legs, fins, horns and teeth on the plain white texture
         VertexConsumer wv = buf.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
         if (!neckOnly) {
            legs(wv, m, nm, spine, tan, nor, bin, rad, alpha, t, size);
         }
         head(null, wv, m, nm, spine[0], fwd, hup, hs, alpha, jaw, t);
         horns(wv, m, nm, spine[0], fwd, hup, hs, alpha);
      }
      // glow shell, eyes, whiskers, fire (additive)
      VertexConsumer gv = Fx.buf(buf, Fx.SOFT);
      body(gv, m, nm, spine, nor, bin, scaled(rad, 1.45F), alpha * (geo ? 0.22F : 0.45F), 1.0F, true);
      Vec3 side = fwd.cross(hup).normalize();
      Vec3 eyeBase = spine[0].add(fwd.scale(0.42 * hs)).add(hup.scale(0.2 * hs));
      VertexConsumer ev = Fx.buf(buf, Fx.FLARE);
      float blink = 0.85F + 0.15F * Mth.sin(t * 0.7F);
      for (int sd = -1; sd <= 1; sd += 2) {
         // the white-hot eye of the anime, in a yellow halo
         Vec3 e = geo ? GeoDragon.eye(spine[0], fwd, hup, hs, sd) : eyeBase.add(side.scale(0.2 * size * sd));
         float es = geo ? 0.75F : 1.0F;
         Fx.billboard(ev, pose, cam, e.x, e.y, e.z, 0.42F * hs * es, t * 3.0F, Fx.c(1.0F, 0.8F, 0.2F, 1.3F * alpha * blink));
         Fx.billboard(ev, pose, cam, e.x, e.y, e.z, 0.2F * hs * es, -t * 5.0F, Fx.c(1.0F, 1.0F, 1.0F, 1.8F * alpha));
      }
      whiskers(buf, m, spine[0], fwd, hup, side, hs, alpha, t);
      // fire: the crest down the back, the mane, the tail tuft and flames licking off the body
      VertexConsumer fv = Fx.buf(buf, Fx.WISP);
      // the GeckoLib model has its own flame plates and mane, so the drawn fire is lighter over it
      float fa = geo ? alpha * 0.6F : alpha;
      crest(fv, m, spine, tan, nor, rad, fa, t);
      mane(fv, m, spine[0], fwd, hup, side, hs, fa, t);
      if (!neckOnly) {
         tailTuft(fv, m, spine, tan, nor, bin, rad, size, alpha, t);
      }
      flankFire(fv, m, spine, tan, nor, bin, rad, fa, t);
      VertexConsumer lv = Fx.buf(buf, Fx.FLARE);
      licks(lv, pose, cam, spine, nor, bin, rad, size * blaze, fa, t);
      if (blaze > 1.2F) {
         licks(lv, pose, cam, spine, bin, nor, rad, size * blaze * 0.8F, alpha * 0.8F, t + 37.0F);
      }
      Fx.billboard(lv, pose, cam, spine[0].x + hup.x * 0.3 * hs, spine[0].y + hup.y * 0.3 * hs, spine[0].z + hup.z * 0.3 * hs, 3.2F * hs * (0.6F + 0.4F * blaze), t * 2.0F,
         Fx.c(1.0F, 0.45F, 0.08F, (geo ? 0.18F : 0.5F) * alpha));
      if (fire > 0.01F) {
         breath(buf, pose, cam, spine[0].add(fwd.scale(1.1 * hs)), fwd, hs, fire * alpha, t);
      }
   }

   private static float[] scaled(float[] r, float k) {
      float[] o = new float[r.length];
      for (int i = 0; i < r.length; i++) {
         o[i] = r[i] * k;
      }
      return o;
   }

   private static void vtx(VertexConsumer vc, Matrix4f m, Matrix3f nm, Vec3 p, float[] c, float a, float u, float v, Vec3 n) {
      if (Fx.dark) {
         c = Fx.darkCol(c);
      }
      VClient.vertex(vc, m, nm, (float)p.x, (float)p.y, (float)p.z, c[0], c[1], c[2], a, u, v, OverlayTexture.NO_OVERLAY, FULL, (float)n.x, (float)n.y, (float)n.z);
   }

   private static float shade(Vec3 n) {
      return 0.5F + 0.5F * (float)Math.max(0.0, n.dot(LIGHT));
   }

   private static float[] skin(double cosTop, float shade, float k) {
      // cosTop: 1 = back, -1 = belly
      float[] c;
      if (cosTop > 0.2) {
         float f = (float)Math.min(1.0, (cosTop - 0.2) / 0.8);
         c = lerp(FLANK, BACK, f);
      } else if (cosTop > -0.45) {
         c = FLANK;
      } else {
         float f = (float)Math.min(1.0, (-cosTop - 0.45) / 0.4);
         c = lerp(FLANK, BELLY, f);
      }
      return new float[]{c[0] * shade * k, c[1] * shade * k, c[2] * shade * k};
   }

   private static float[] lerp(float[] a, float[] b, float f) {
      return new float[]{a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f};
   }

   private static void body(VertexConsumer vc, Matrix4f m, Matrix3f nm, Vec3[] sp, Vec3[] nor, Vec3[] bin, float[] rad, float alpha, float k, boolean glow) {
      int n = sp.length;
      for (int i = 0; i < n - 1; i++) {
         for (int j = 0; j < SIDES; j++) {
            Vec3[] q = new Vec3[4];
            Vec3[] qn = new Vec3[4];
            double[] ct = new double[4];
            int[][] idx = {{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j + 1}};
            for (int c = 0; c < 4; c++) {
               int ii = idx[c][0];
               double a = (double)idx[c][1] / SIDES * Math.PI * 2.0;
               Vec3 dir = nor[ii].scale(Math.cos(a)).add(bin[ii].scale(Math.sin(a)));
               // belly is a little flatter than the back
               double r = rad[ii] * (Math.cos(a) < 0.0 ? 0.88 : 1.0);
               q[c] = sp[ii].add(dir.scale(r));
               qn[c] = dir;
               ct[c] = Math.cos(a);
            }
            float s0 = (float)i / (n - 1);
            float fadeTail = s0 > 0.9F ? (1.0F - s0) / 0.1F : 1.0F;
            for (int c = 0; c < 4; c++) {
               float a = alpha * (glow ? (0.5F + 0.5F * (float)Math.max(0.0, -ct[c])) * fadeTail : Math.min(1.0F, 0.35F + fadeTail));
               float[] col = glow ? Fx.c(GLOW[0], GLOW[1], GLOW[2], a) : skin(ct[c], shade(qn[c]), k);
               float u = (float)idx[c][1] / SIDES * 3.0F;
               float v = (float)idx[c][0] * 0.45F;
               vtx(vc, m, nm, q[c], col, glow ? 1.0F : a, u, v, qn[c]);
            }
         }
      }
   }

   /**
    * One flame tongue: two crossed ribbons from {@code base} along {@code dir}, curling with {@code up} and flickering,
    * white-yellow at the root fading through orange to red at the tip (additive).
    */
   static void tongue(VertexConsumer vc, Matrix4f m, Vec3 base, Vec3 dir, Vec3 up, double len, double width, float alpha, float t, float phase) {
      Vec3 d = dir.normalize();
      Vec3 a1 = d.cross(up);
      a1 = a1.lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : a1.normalize();
      Vec3 a2 = d.cross(a1).normalize();
      int K = 6;
      Vec3[] c = new Vec3[K + 1];
      for (int k = 0; k <= K; k++) {
         double f = (double)k / K;
         double wob = Math.sin(t * 0.55 + phase + f * 4.0) * 0.18 * f * len;
         c[k] = base.add(d.scale(f * len)).add(up.scale(f * f * 0.35 * len)).add(a1.scale(wob)).add(a2.scale(Math.cos(t * 0.4 + phase * 1.3 + f * 3.0) * 0.1 * f * len));
      }
      for (int rib = 0; rib < 2; rib++) {
         Vec3 ax = rib == 0 ? a1 : a2;
         for (int k = 0; k < K; k++) {
            double f0 = (double)k / K;
            double f1 = (double)(k + 1) / K;
            double w0 = width * Math.sin(Math.PI * Math.min(1.0, 0.15 + f0)) * (1.0 - f0 * 0.75);
            double w1 = width * Math.sin(Math.PI * Math.min(1.0, 0.15 + f1)) * (1.0 - f1 * 0.75);
            float[] c0 = fireCol((float)f0, alpha * (1.0F - (float)f0 * 0.55F));
            float[] c1 = fireCol((float)f1, alpha * (1.0F - (float)f1 * 0.9F));
            Vec3 p0 = c[k].add(ax.scale(w0)), p1 = c[k].subtract(ax.scale(w0)), p2 = c[k + 1].subtract(ax.scale(w1)), p3 = c[k + 1].add(ax.scale(w1));
            float v0 = (float)f0 - t * 0.08F + phase, v1 = (float)f1 - t * 0.08F + phase;
            Fx.quad(vc, m, f3(p0), f3(p3), f3(p2), f3(p1), 0.0F, v0, 1.0F, v1, c0, c1);
         }
      }
   }

   private static float[] f3(Vec3 p) {
      return new float[]{(float)p.x, (float)p.y, (float)p.z};
   }

   private static float[] fireCol(float f, float k) {
      float[] c = f < 0.35F ? lerp(F_ROOT, F_MID, f / 0.35F) : lerp(F_MID, F_TIP, (f - 0.35F) / 0.65F);
      return new float[]{c[0] * k, c[1] * k, c[2] * k};
   }

   /** The crest: flames along the back, leaning back and up, tallest over the shoulders. */
   private static void crest(VertexConsumer vc, Matrix4f m, Vec3[] sp, Vec3[] tan, Vec3[] nor, float[] rad, float alpha, float t) {
      int n = sp.length;
      for (int i = 2; i < n - 3; i += 2) {
         float s = (float)i / (n - 1);
         Vec3 base = sp[i].add(nor[i].scale(rad[i] * 0.8));
         Vec3 dir = tan[i].scale(1.0).add(nor[i].scale(0.75));
         double len = rad[i] * (2.0 + 1.2 * Mth.sin(t * 0.3F + i)) * (s < 0.3F ? 1.4 : 1.0) * blaze;
         tongue(vc, m, base, dir, nor[i], len, rad[i] * 0.55, alpha, t, i * 0.9F);
      }
   }

   /** The mane: a crown of long flames streaming back and up from the head (the anime close-up). */
   private static void mane(VertexConsumer vc, Matrix4f m, Vec3 neck, Vec3 fwd, Vec3 up, Vec3 side, float size, float alpha, float t) {
      Vec3 root = neck.add(fwd.scale(0.2 * size)).add(up.scale(0.22 * size));
      // (side, up, back, length, width)
      double[][] sp = {{0.0, 1.0, 0.7, 2.1, 0.3}, {-0.5, 0.9, 0.8, 1.9, 0.27}, {0.5, 0.9, 0.8, 1.9, 0.27}, {-0.95, 0.55, 0.8, 1.6, 0.24},
         {0.95, 0.55, 0.8, 1.6, 0.24}, {-0.25, 1.2, 0.35, 1.5, 0.22}, {0.25, 1.2, 0.35, 1.5, 0.22}, {-1.1, 0.1, 0.7, 1.3, 0.2},
         {1.1, 0.1, 0.7, 1.3, 0.2}, {0.0, 0.5, 1.0, 2.4, 0.28}, {-0.7, 0.3, 1.0, 2.0, 0.22}, {0.7, 0.3, 1.0, 2.0, 0.22},
         {-1.2, -0.35, 0.5, 1.0, 0.17}, {1.2, -0.35, 0.5, 1.0, 0.17}};
      for (int i = 0; i < sp.length; i++) {
         double[] q = sp[i];
         Vec3 b = root.add(side.scale(q[0] * 0.28 * size)).add(up.scale(q[1] * 0.12 * size));
         Vec3 dir = side.scale(q[0]).add(up.scale(q[1])).add(fwd.scale(-q[2] * 1.6));
         float pulse = 1.0F + 0.12F * Mth.sin(t * 0.7F + i * 1.7F);
         tongue(vc, m, b, dir, up, q[3] * size * pulse * (0.4F + 0.6F * blaze), q[4] * size * (0.7F + 0.3F * blaze), alpha * 1.1F, t, i * 1.37F);
      }
      // cheek flames sweeping back along the jaw
      for (int sd = -1; sd <= 1; sd += 2) {
         Vec3 b = neck.add(fwd.scale(0.55 * size)).add(side.scale(0.34 * size * sd)).add(up.scale(-0.05 * size));
         tongue(vc, m, b, fwd.scale(-1.0).add(side.scale(0.6 * sd)), up, 0.9 * size, 0.14 * size, alpha, t, sd * 2.1F);
      }
   }

   /** A fan of flames at the end of the tail. */
   private static void tailTuft(VertexConsumer vc, Matrix4f m, Vec3[] sp, Vec3[] tan, Vec3[] nor, Vec3[] bin, float[] rad, float size, float alpha, float t) {
      int n = sp.length;
      Vec3 b = sp[n - 2];
      for (int k = -2; k <= 2; k++) {
         Vec3 dir = tan[n - 2].add(bin[n - 2].scale(k * 0.35)).add(nor[n - 2].scale(0.2 + Math.abs(k) * 0.1));
         tongue(vc, m, b, dir, nor[n - 2], (1.5 - Math.abs(k) * 0.2) * size * blaze, 0.22 * size, alpha, t, k * 1.9F + 7.0F);
      }
   }

   /** When it blazes: flames streaming off both flanks all along the body. */
   private static void flankFire(VertexConsumer vc, Matrix4f m, Vec3[] sp, Vec3[] tan, Vec3[] nor, Vec3[] bin, float[] rad, float alpha, float t) {
      if (blaze <= 1.05F) {
         return;
      }
      float k = Mth.clamp(blaze - 1.0F, 0.0F, 1.5F);
      int n = sp.length;
      for (int i = 3; i < n - 3; i += 3) {
         for (int sd = -1; sd <= 1; sd += 2) {
            Vec3 base = sp[i].add(bin[i].scale(rad[i] * 0.75 * sd)).add(nor[i].scale(rad[i] * 0.2));
            Vec3 dir = bin[i].scale(0.7 * sd).add(nor[i].scale(0.9)).add(tan[i].scale(0.9));
            double len = rad[i] * (1.5 + 0.9 * Mth.sin(t * 0.45F + i * 1.3F + sd)) * (0.6 + k);
            tongue(vc, m, base, dir, nor[i], len, rad[i] * 0.5, alpha * Math.min(1.0F, k + 0.3F), t, i * 1.1F + sd * 3.0F);
         }
      }
   }

   /** Flames licking off the body and the glow of fire around it. */
   private static void licks(VertexConsumer vc, PoseStack pose, Quaternionf cam, Vec3[] sp, Vec3[] nor, Vec3[] bin, float[] rad, float size, float alpha, float t) {
      int n = sp.length;
      for (int i = 1; i < n - 1; i++) {
         float ph = i * 2.39F;
         double a = ph + t * 0.05;
         float life = ((t * 0.09F + i * 0.37F) % 1.0F);
         Vec3 dir = nor[i].scale(Math.cos(a)).add(bin[i].scale(Math.sin(a)));
         Vec3 p = sp[i].add(dir.scale(rad[i] * (0.9 + life * 0.9))).add(0.0, life * 0.6 * size, 0.0);
         float sz = rad[i] * (1.6F - life) * 1.5F * (0.5F + 0.5F * blaze);
         float[] c = fireCol(life, alpha * (1.0F - life) * 0.9F);
         Fx.billboard(vc, pose, cam, p.x, p.y, p.z, sz, t * 4.0F + i * 40.0F, c);
      }
   }

   /** A tapered tube along a polyline (limbs, horns, claws). */
   private static void tube(VertexConsumer vc, Matrix4f m, Matrix3f nm, Vec3[] pts, float r0, float r1, float[] c0, float[] c1, float alpha) {
      int n = pts.length;
      int sides = 8;
      Vec3 up = new Vec3(0.0, 1.0, 0.0);
      Vec3[] nor = new Vec3[n];
      Vec3[] bin = new Vec3[n];
      for (int i = 0; i < n; i++) {
         Vec3 tg = pts[Math.min(n - 1, i + 1)].subtract(pts[Math.max(0, i - 1)]).normalize();
         Vec3 nn = up.subtract(tg.scale(up.dot(tg)));
         if (nn.lengthSqr() < 1.0E-6) {
            nn = new Vec3(1.0, 0.0, 0.0);
         }
         nor[i] = nn.normalize();
         bin[i] = tg.cross(nor[i]).normalize();
         up = nor[i];
      }
      for (int i = 0; i < n - 1; i++) {
         float f0 = (float)i / (n - 1);
         float f1 = (float)(i + 1) / (n - 1);
         for (int j = 0; j < sides; j++) {
            int[][] idx = {{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j + 1}};
            for (int[] id : idx) {
               double a = (double)id[1] / sides * Math.PI * 2.0;
               Vec3 dir = nor[id[0]].scale(Math.cos(a)).add(bin[id[0]].scale(Math.sin(a)));
               float f = id[0] == i ? f0 : f1;
               float r = r0 + (r1 - r0) * f;
               float sh = shade(dir);
               float[] c = lerp(c0, c1, f);
               vtx(vc, m, nm, pts[id[0]].add(dir.scale(r)), new float[]{c[0] * sh, c[1] * sh, c[2] * sh}, alpha, 0.0F, 0.0F, dir);
            }
         }
      }
   }

   private static void legs(VertexConsumer vc, Matrix4f m, Matrix3f nm, Vec3[] sp, Vec3[] tan, Vec3[] nor, Vec3[] bin, float[] rad, float alpha, float t, float size) {
      int n = sp.length;
      float[] at = {0.17F, 0.21F, 0.52F, 0.56F};
      for (int k = 0; k < 4; k++) {
         int i = Math.round(at[k] * (n - 1));
         double side = k % 2 == 0 ? 1.0 : -1.0;
         double swing = Math.sin(t * 0.25 + k * 1.7) * 0.35;
         Vec3 hip = sp[i].add(bin[i].scale(side * rad[i] * 0.8)).subtract(nor[i].scale(rad[i] * 0.3));
         Vec3 knee = hip.add(bin[i].scale(side * 0.45 * size)).subtract(nor[i].scale(0.25 * size)).add(tan[i].scale((0.15 + swing) * size));
         Vec3 foot = knee.subtract(nor[i].scale(0.4 * size)).add(tan[i].scale((-0.25 + swing) * size)).add(bin[i].scale(side * 0.1 * size));
         tube(vc, m, nm, new Vec3[]{hip, knee, foot}, 0.16F * size, 0.08F * size, FLANK, BACK, alpha);
         for (int c = -1; c <= 1; c++) {
            Vec3 dir = tan[i].scale(-0.6).add(bin[i].scale(side * 0.4 + c * 0.35)).subtract(nor[i].scale(0.5)).normalize();
            Vec3 mid = foot.add(dir.scale(0.12 * size));
            Vec3 tip = mid.add(dir.add(nor[i].scale(-0.6)).normalize().scale(0.14 * size));
            tube(vc, m, nm, new Vec3[]{foot, mid, tip}, 0.045F * size, 0.0F, HORN, HORN, alpha);
         }
      }
   }

   private static void horns(VertexConsumer vc, Matrix4f m, Matrix3f nm, Vec3 neck, Vec3 fwd, Vec3 up, float size, float alpha) {
      Vec3 side = fwd.cross(up).normalize();
      for (int sd = -1; sd <= 1; sd += 2) {
         Vec3[] pts = new Vec3[6];
         Vec3 base = neck.add(fwd.scale(0.12 * size)).add(up.scale(0.28 * size)).add(side.scale(0.17 * size * sd));
         for (int i = 0; i < 6; i++) {
            double f = i / 5.0;
            pts[i] = base.add(fwd.scale(-0.75 * f * size)).add(up.scale((0.45 * f - 0.25 * f * f) * size)).add(side.scale(0.18 * f * size * sd));
         }
         tube(vc, m, nm, pts, 0.09F * size, 0.005F, HORN, new float[]{0.7F, 0.5F, 0.3F}, alpha);
      }
   }

   /** Lofted head: skull + snout (upper half) and a jaw that swings open, with teeth. */
   private static void head(VertexConsumer vc, VertexConsumer wv, Matrix4f m, Matrix3f nm, Vec3 neck, Vec3 fwd, Vec3 up, float size, float alpha, float jaw, float t) {
      Vec3 side = fwd.cross(up).normalize();
      int K = 10;
      int P = 9;
      float L = 1.15F * size;
      // width / height of the head along its length
      float[] w = new float[K + 1];
      float[] h = new float[K + 1];
      for (int k = 0; k <= K; k++) {
         float x = (float)k / K;
         w[k] = size * (x < 0.35F ? 0.36F + 0.06F * Mth.sin(x / 0.35F * (float)Math.PI) : 0.36F - (x - 0.35F) / 0.65F * 0.2F);
         h[k] = size * (x < 0.3F ? 0.34F : 0.34F - (x - 0.3F) / 0.7F * 0.22F) + (x > 0.85F ? size * 0.03F : 0.0F);
      }
      double open = Math.toRadians(8.0 + 42.0 * jaw);
      for (int half = 0; half < 2; half++) {
         boolean upper = half == 0;
         for (int k = 0; k < (vc == null ? 0 : K); k++) {
            for (int j = 0; j < P; j++) {
               int[][] idx = {{k, j}, {k + 1, j}, {k + 1, j + 1}, {k, j + 1}};
               if (!upper) {
                  idx = new int[][]{{k, j}, {k, j + 1}, {k + 1, j + 1}, {k + 1, j}};
               }
               for (int[] id : idx) {
                  double x = (double)id[0] / K;
                  double a = (double)id[1] / P * Math.PI;
                  double cy = Math.sin(a) * h[id[0]] * (upper ? 1.0 : -0.55);
                  double cs = Math.cos(a) * w[id[0]] * (upper ? 1.0 : 0.85);
                  Vec3 local = new Vec3(x * L, cy, cs);
                  if (!upper) {
                     // jaw hinge near the back of the skull
                     double hx = 0.22 * L;
                     double dx = local.x - hx;
                     double dy = local.y;
                     double c = Math.cos(open);
                     double s = Math.sin(open);
                     local = new Vec3(hx + dx * c + dy * s, -dx * s + dy * c, local.z);
                  }
                  Vec3 p = neck.add(fwd.scale(local.x)).add(up.scale(local.y)).add(side.scale(local.z));
                  Vec3 nrm = up.scale(Math.sin(a) * (upper ? 1.0 : -1.0)).add(side.scale(Math.cos(a))).normalize();
                  float[] col = skin(upper ? Math.sin(a) : -Math.sin(a), shade(nrm), 1.0F);
                  vtx(vc, m, nm, p, col, alpha, (float)(id[1] / (double)P), (float)x * 2.0F, nrm);
               }
            }
         }
         // teeth along the rim
         for (int k = 2; k < (wv == null ? 0 : K); k++) {
            for (int sd = -1; sd <= 1; sd += 2) {
               double x = (double)k / K;
               double hx = 0.22 * L;
               Vec3 base;
               Vec3 dir;
               if (upper) {
                  base = new Vec3(x * L, 0.0, w[k] * 0.92 * sd);
                  dir = new Vec3(0.02, -1.0, 0.0);
               } else {
                  double dx = x * L - hx;
                  base = new Vec3(hx + dx * Math.cos(open), -dx * Math.sin(open), w[k] * 0.8 * sd);
                  dir = new Vec3(Math.sin(open), Math.cos(open), 0.0);
               }
               Vec3 b = neck.add(fwd.scale(base.x)).add(up.scale(base.y)).add(side.scale(base.z));
               Vec3 d = fwd.scale(dir.x).add(up.scale(dir.y)).normalize();
               Vec3 tip = b.add(d.scale(0.11 * size));
               Vec3 b2 = b.add(fwd.scale(0.06 * size));
               float[] white = {1.0F, 0.97F, 0.9F};
               vtx(wv, m, nm, b, white, alpha, 0, 0, side);
               vtx(wv, m, nm, tip, white, alpha, 0, 1, side);
               vtx(wv, m, nm, b2, white, alpha, 1, 1, side);
               vtx(wv, m, nm, b, white, alpha, 1, 0, side);
               vtx(wv, m, nm, b2, white, alpha, 1, 0, side);
               vtx(wv, m, nm, tip, white, alpha, 1, 1, side);
               vtx(wv, m, nm, b, white, alpha, 0, 1, side);
               vtx(wv, m, nm, b, white, alpha, 0, 0, side);
            }
         }
      }
      // inside of the mouth: a glowing slab between the jaws
      if (jaw > 0.05F && wv != null) {
         float[] in = {1.0F, 0.35F, 0.1F};
         Vec3 a0 = neck.add(fwd.scale(0.25 * L)).add(side.scale(0.25 * size));
         Vec3 a1 = neck.add(fwd.scale(0.25 * L)).add(side.scale(-0.25 * size));
         Vec3 b0 = neck.add(fwd.scale(0.95 * L)).add(side.scale(0.12 * size)).add(up.scale(-0.2 * jaw * size));
         Vec3 b1 = neck.add(fwd.scale(0.95 * L)).add(side.scale(-0.12 * size)).add(up.scale(-0.2 * jaw * size));
         vtx(wv, m, nm, a0, in, alpha, 0, 0, up);
         vtx(wv, m, nm, b0, in, alpha, 0, 1, up);
         vtx(wv, m, nm, b1, in, alpha, 1, 1, up);
         vtx(wv, m, nm, a1, in, alpha, 1, 0, up);
      }
   }

   private static void whiskers(MultiBufferSource buf, Matrix4f m, Vec3 neck, Vec3 fwd, Vec3 up, Vec3 side, float size, float alpha, float t) {
      VertexConsumer vc = Fx.buf(buf, Fx.SOFT);
      for (int sd = -1; sd <= 1; sd += 2) {
         Vec3 prev = neck.add(fwd.scale(1.0 * size)).add(side.scale(0.16 * size * sd));
         for (int i = 1; i <= 8; i++) {
            double f = i / 8.0;
            Vec3 next = neck.add(fwd.scale((1.0 - 1.6 * f) * size)).add(side.scale((0.16 + 0.9 * f) * size * sd))
               .add(up.scale(Math.sin(t * 0.25 + f * 5.0 + sd) * 0.35 * f * size - 0.2 * f * size));
            Fx.beam(vc, m, prev, next, 0.05F * size, Fx.c(1.0F, 0.75F, 0.4F, alpha * (float)(1.0 - f * 0.7)), Fx.c(1.0F, 0.4F, 0.3F, alpha * (float)(1.0 - f)), 1.0F, 0.0F);
            prev = next;
         }
      }
   }

   private static void breath(MultiBufferSource buf, PoseStack pose, Quaternionf cam, Vec3 mouth, Vec3 fwd, float size, float a, float t) {
      VertexConsumer vc = Fx.buf(buf, Fx.FLARE);
      for (int i = 0; i < 14; i++) {
         float f = (i + (t * 0.6F) % 1.0F) / 14.0F;
         Vec3 p = mouth.add(fwd.scale(f * 6.0 * size)).add(0.0, Math.sin(t * 0.5 + i) * 0.15 * f, 0.0);
         float s = (0.4F + f * 2.2F) * size;
         float[] c = f < 0.3F ? Fx.c(1.0F, 0.95F, 0.6F, a * 1.4F) : Fx.c(1.0F, 0.35F + 0.3F * (1.0F - f), 0.08F, a * (1.2F - f));
         Fx.billboard(vc, pose, cam, p.x, p.y, p.z, s, t * 7.0F + i * 40.0F, c);
      }
   }
}
