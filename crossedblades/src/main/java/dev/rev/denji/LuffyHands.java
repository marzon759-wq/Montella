package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

/** What he sees of himself: two loose arms that shoot out to the crosshair, and a leg when he kicks. */
final class LuffyHands {
   private static final float SIZE = 0.77F;

   private LuffyHands() {}

   private static float ease(float k) { k = Mth.clamp(k, 0, 1); return k * k * (3 - 2 * k); }

   /** -1 drawn all the way back, 0 at rest, 1 all the way out; past 1 it overshoots like rubber */
   private static float blow(float t, float hit, float hold, float end) {
      float snap = Math.min(1.8F, hit * 0.42F);
      if (t < hit - snap) return -ease(t / (hit - snap));
      if (t < hit) return -1 + 2 * (float)Math.pow((t - hit + snap) / snap, 1.6);
      if (t < hit + hold) return 1 + 0.07F * Mth.sin((t - hit) * 3) * (float)Math.exp(-(t - hit));
      float k = (t - hit - hold) / Math.max(1, end - hit - hold);
      return k >= 1 ? 0 : (float)((1 - ease(k * 1.7F)) - 0.16 * Math.sin(k * 14) * Math.exp(-k * 4) * (1 - k));
   }

   static void hands(Rig rig, PoseStack pose, MultiBufferSource out, int light, float partial, String m, float t, float time) {
      BakedGeoModel model = rig.renderer.getGeoModel().getBakedModel(rig.mesh);
      LocalPlayer p = Minecraft.getInstance().player;
      int f = rig.style, limb = Reach.limb(f, m);
      float walk = p == null ? 0 : Math.min(1, p.walkAnimation.speed(partial)), step = p == null ? 0 : p.walkAnimation.position(partial) * 0.6662F;
      boolean guard = m.equals("guard") || m.equals("block") || m.equals("parry"), both = m.equals("cross") || limb < 2 && limb >= 0 && Reach.of(f, m, 0) > 9 && Reach.of(f, m, 1) > 9;
      float hit = LuffyView.contact(m), far = switch (m) {
         case "lunge", "wave", "signature", "ultimate" -> 4.6F;
         case "cross" -> 3.6F;
         case "flurry" -> 2.4F;
         default -> 1.75F;
      };
      float end = switch (m) { case "slash1", "slash2" -> 10; case "slash3", "lunge", "grip" -> 14; case "slash4" -> 12; case "counter" -> 16; case "smash", "cross" -> 22; case "ultimate" -> 40; case "burst", "flurry", "signature" -> 24; default -> 18; };
      boolean big = f == 53 || f == 59;
      List<LuffyView.Backup> kept = new ArrayList<>();
      try {
         for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1 : -1, k = 0;
            if (m.equals("flurry") && t < 21) {
               float u = ((t + i * 1.1F) / 2.2F) % 1;
               k = t < 3 ? -ease(t / 3) : (u < 0.45F ? u / 0.45F : 1 - (u - 0.45F) / 0.55F) * ease((21 - t) / 3);
            } else if (m.equals("burst")) {
               k = 0.55F * ease(t / 4) * ease((22 - t) / 5);
            } else if (hit > 0 && !guard && !m.equals("shift") && limb < 2 && limb >= 0) {
               if (both || i == limb) k = blow(t, hit, m.equals("ultimate") ? 4 : m.startsWith("slash") ? 1 : 2.5F, end);
               else k = -0.35F * ease(t / hit) * ease((end - t) / 5);
            } else if (limb >= 2) k = -0.4F * ease(t / Math.max(1, hit)) * ease((end - t) / 5);
            float breath = Mth.sin(time * 0.11F + i) * 0.008F, sw = side * walk * Mth.sin(step) * 0.035F;
            Vector3f elbow = new Vector3f(side * (0.47F + 0.02F * walk), -0.62F + breath, -0.32F), fist = new Vector3f(side * 0.33F, -0.34F + breath + 0.5F * Math.abs(sw), -0.62F - sw);
            if (guard) {
               float g = m.equals("parry") ? 1 - ease((t - 4) / 4) : ease(t / 2);
               fist.lerp(new Vector3f(side * 0.13F, -0.13F, -0.52F - (m.equals("parry") ? 0.16F * (float)Math.exp(-t * 0.6F) : 0)), g);
               elbow.lerp(new Vector3f(side * 0.44F, -0.5F, -0.42F), g);
            } else if (m.equals("shift")) {
               float g = ease(t / 6) * (1 - ease((t - 30) / 3)), o = ease((t - 31) / 2) * (1 - ease((t - 44) / 7));
               fist.lerp(new Vector3f(side * (0.2F + 0.006F * Mth.sin(time * 2.4F)), -0.26F, -0.5F), g).lerp(new Vector3f(side * 0.62F, -0.12F, -0.7F), o);
            } else if (m.equals("burst")) {
               float an = t * 0.75F + (i == 0 ? 0 : Mth.PI);
               fist.lerp(new Vector3f(Mth.sin(an) * 2.2F, -0.32F, -0.9F - 0.9F * Math.abs(Mth.cos(an))), ease(k * 2));
            } else if (m.equals("dash") || m.startsWith("dodge_")) {
               float g = ease(t / 2) * ease((9 - t) / 4);
               fist.add(side * 0.12F * g, -0.1F * g, 0.18F * g);
            }
            if (k < 0) {
               fist.lerp(new Vector3f(side * 0.52F, -0.3F, -0.16F), -k * 0.9F);
               elbow.add(0, 0, 0.12F * -k);
            } else if (k > 0 && !m.equals("burst")) {
               float sx = m.equals("flurry") ? side * 0.05F + 0.42F * (IchigoFX.hash((int)((t + i * 1.1F) / 2.2F) * 7 + i) - 0.5F) : side * (both ? 0.16F : 0.02F);
               float sy = m.equals("flurry") ? -0.12F + 0.4F * (IchigoFX.hash((int)((t + i * 1.1F) / 2.2F) * 5 + i + 60) - 0.5F) : -0.1F;
               Vector3f to = new Vector3f(sx * far * 0.6F, sy * far * 0.5F, -far);
               fist.lerp(to, k);
               if (f == 57 && k < 0.95F) fist.add(side * 0.5F * Mth.sin(k * Mth.PI), 0.2F * Mth.sin(k * Mth.TWO_PI), 0);
            }
            float swell = 1;
            if (hit > 0 && limb >= 0 && limb < 2 && (both || i == limb) && !m.equals("shift")) swell += (big ? 1.05F : 0.18F) * ease((t - hit * 0.3F) / (hit * 0.5F)) * (1 - ease((t - hit - 3) / 5));
            float d = t - hit;
            boolean haki = f >= 55 && f <= 57 || f == 51 && hit > 0 && t < end - 3 || f == 59 && m.equals("ultimate");
            limb(rig, model, pose, out, light, partial, i == 0 ? "right" : "left", false, elbow, fist, swell, haki, kept, hit > 0 && d > 2 && d < 9 && k >= 0 && k < 0.5F ? 0.05F * Mth.sin(d * 2) : 0);
         }
         if (limb >= 2 && t < end - 1) {
            // the leg comes up into view
            String side = limb == 2 ? "right" : "left";
            float s = limb == 2 ? 1 : -1, in = ease(t / Math.max(1, hit * 0.6F)), off = ease((t - hit - 3) / Math.max(1, end - hit - 4));
            Vector3f knee = new Vector3f(s * 0.3F, -0.75F, -0.45F), foot;
            if (m.equals("smash")) {
               float up = ease(t / (hit - 2)) , down = ease((t - hit + 2) / 2);
               foot = new Vector3f(s * 0.12F, Mth.lerp(down, Mth.lerp(up, -0.9F, 1.5F), -0.95F), -1.7F);
            } else if (m.equals("grip")) {
               float w = Mth.clamp((t - hit + 2.6F) / 5.2F, 0, 1), an = Mth.lerp(ease(w), 1.5F, -1.5F) * s;
               foot = new Vector3f(Mth.sin(an) * 3.4F, -0.42F, -0.7F - 2.7F * Mth.cos(an));
            } else foot = new Vector3f(s * 0.1F, -0.22F, -0.6F - 1.5F * Math.max(0, blow(t, hit, 1.4F, end)));
            float drop = 1.3F * (1 - in + off);
            knee.y -= drop;
            foot.y -= drop;
            limb(rig, model, pose, out, light, partial, side, true, knee, foot, 1, f >= 55 && f <= 57 || f == 51, kept, 0);
         }
      } finally {
         for (int i = kept.size() - 1; i >= 0; i--) kept.get(i).reset();
      }
   }

   private static GeoBone neutral(BakedGeoModel model, String name, List<LuffyView.Backup> kept) {
      GeoBone b = (GeoBone)model.getBone(name).orElse(null);
      if (b == null) return null;
      kept.add(new LuffyView.Backup(b));
      b.updateRotation(0, 0, 0);
      b.updatePosition(0, 0, 0);
      b.updateScale(1, 1, 1);
      return b;
   }

   private static void limb(Rig rig, BakedGeoModel model, PoseStack pose, MultiBufferSource out, int light, float partial, String side, boolean leg, Vector3f from, Vector3f to, float swell, boolean haki, List<LuffyView.Backup> kept, float wobble) {
      GeoBone root = neutral(model, side + (leg ? "Shin" : "Forearm"), kept), skin = neutral(model, side + (leg ? "ShinSkin" : "LowerSkin"), kept), tip = neutral(model, side + (leg ? "Foot" : "Hand"), kept);
      if (root == null || skin == null || tip == null) return;
      for (String n : leg ? new String[]{"HakiShin", "HakiFoot"} : new String[]{"Haki", "HakiFist"}) {
         GeoBone h = neutral(model, side + n, kept);
         if (h != null && !haki) h.updateScale(1.0E-4F, 1.0E-4F, 1.0E-4F);
      }
      float unit = SIZE / 16, base = leg ? 6.7F : 5;
      Vector3f d = to.sub(from, new Vector3f());
      float len = Math.max(0.06F, d.length()) / unit;
      d.normalize();
      float slim = 1 / (float)Math.sqrt(Mth.clamp(len / base, 1, 2.2F));
      skin.updateScale(slim * (1 + (swell - 1) * 0.35F), len / base, slim * (1 + (swell - 1) * 0.35F));
      tip.updatePosition(0, base - len, 0);
      tip.updateScale(swell, swell, swell);
      pose.pushPose();
      pose.translate(from.x, from.y + wobble, from.z);
      pose.mulPose(new Quaternionf().rotationTo(0, -1, 0, d.x, d.y, d.z));
      pose.scale(SIZE, SIZE, SIZE);
      pose.translate(-root.getPivotX() / 16, -root.getPivotY() / 16, -root.getPivotZ() / 16);
      RenderType type = RenderType.entityCutoutNoCull(rig.weaponSkin);
      rig.renderer.renderRecursively(pose, rig, root, type, out, out.getBuffer(type), true, partial, light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
      pose.popPose();
   }
}
