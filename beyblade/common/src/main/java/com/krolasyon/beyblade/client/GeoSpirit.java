package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.V;
import com.krolasyon.beyblade.compat.VClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

/**
 * The bit-beasts of Storm Pegasus (a glowing winged horse) and Rock Leone (a golden lion) as GeckoLib models
 * (geo/pegasus_spirit.geo.json and geo/leone_lion.geo.json, made by tools/gen_spirits.py). Every part is a bone that
 * is placed and moved here each frame: the horse gallops through the air beating its wings, mane and tail streaming;
 * the lion runs and roars, its jaw opening wide and its mane shaking. Both turn three-quarters towards the camera.
 */
public final class GeoSpirit {
   public static final ResourceLocation PEGASUS_GEO = V.rl("librabeyblade", "geo/pegasus_spirit.geo.json");
   public static final ResourceLocation PEGASUS_TEX = V.rl("librabeyblade", "textures/entity/pegasus_spirit.png");
   public static final ResourceLocation LION_GEO = V.rl("librabeyblade", "geo/leone_lion.geo.json");
   public static final ResourceLocation LION_TEX = V.rl("librabeyblade", "textures/entity/leone_lion.png");
   public static final ResourceLocation EAGLE_GEO = V.rl("librabeyblade", "geo/eagle_spirit.geo.json");
   public static final ResourceLocation EAGLE_TEX = V.rl("librabeyblade", "textures/entity/eagle_spirit.png");
   /** The eagle model's wingspan in blocks at scale 1. */
   private static final float EAGLE_SPAN = 4.8F;
   private static final int LIGHT = 15728880;
   private static final float PX = 1.0F / 16.0F;
   /** Test only: both spirits drawn still over the stadium centre for close-up screenshots. */
   public static boolean preview;

   private GeoSpirit() {
   }

   private static GeoBone bone(ResourceLocation geo, String name) {
      BakedGeoModel m = GeckoLibCache.getBakedModels().get(geo);
      return m == null ? null : m.getBone(name).orElse(null);
   }

   public static boolean pegasusReady() {
      return bone(PEGASUS_GEO, "body") != null;
   }

   public static boolean eagleReady() {
      return bone(EAGLE_GEO, "body") != null;
   }

   public static boolean lionReady() {
      return bone(LION_GEO, "body") != null;
   }

   /** Which side (+1 / -1 on X) a baked bone's cubes lie on. */
   private static float side(GeoBone b) {
      float sx = 0.0F;
      for (GeoCube c : b.getCubes()) {
         for (GeoQuad q : c.quads()) {
            if (q != null) {
               for (GeoVertex v : q.vertices()) {
                  sx += v.position().x();
               }
            }
         }
      }
      return sx >= 0.0F ? 1.0F : -1.0F;
   }

   private static void cubes(GeoBone b, PoseStack pose, VertexConsumer vc, float r, float g, float bl, float a) {
      if (b == null) {
         return;
      }
      for (GeoCube c : b.getCubes()) {
         pose.pushPose();
         Vec3 pv = c.pivot();
         pose.translate(pv.x / 16.0, pv.y / 16.0, pv.z / 16.0);
         Vec3 rot = c.rotation();
         if (rot.z != 0.0) {
            pose.mulPose(Axis.ZP.rotation((float)rot.z));
         }
         if (rot.y != 0.0) {
            pose.mulPose(Axis.YP.rotation((float)rot.y));
         }
         if (rot.x != 0.0) {
            pose.mulPose(Axis.XP.rotation((float)rot.x));
         }
         pose.translate(-pv.x / 16.0, -pv.y / 16.0, -pv.z / 16.0);
         Matrix4f m = pose.last().pose();
         Matrix3f n = pose.last().normal();
         for (GeoQuad q : c.quads()) {
            if (q == null) {
               continue;
            }
            Vector3f nn = q.normal();
            for (GeoVertex v : q.vertices()) {
               Vector3f p = v.position();
               VClient.vertex(vc, m, n, p.x(), p.y(), p.z(), r, g, bl, a, v.texU(), v.texV(), OverlayTexture.NO_OVERLAY, LIGHT, nn.x(), nn.y(), nn.z());
            }
         }
         pose.popPose();
      }
   }

   /** Turns the model so it faces the camera three-quarters on (flip: the other three-quarter side). */
   private static void face(PoseStack pose, Quaternionf cam, boolean flip, float scale) {
      // the camera's view direction (the same in every version, unlike its rotation quaternion)
      Vector3f look = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getLookVector();
      float yaw = (float)Math.atan2(-look.x(), -look.z()) + (flip ? -0.75F : 0.75F);
      pose.mulPose(Axis.YP.rotation(yaw));
      pose.scale(scale, scale, scale);
   }

   private static void at(PoseStack pose, float x, float y, float z) {
      pose.translate(x * PX, y * PX, z * PX);
   }

   /** Bone colour for a pass: the plain model, or the soft glow around it (tinted). */
   private interface Pass {
      void draw(GeoBone b, PoseStack pose);
   }

   // ------------------------------------------------------------------------------------------------ Pegasus

   /**
    * Storm Pegasus' spirit at (x, y, z) relative to the pose: about {@code size} blocks across the wings.
    * {@code t} drives the gallop and the wing beat.
    */
   public static void pegasus(MultiBufferSource buf, PoseStack pose, Quaternionf cam, double x, double y, double z, float size, float alpha, float t, boolean flip) {
      if (alpha <= 0.01F || size <= 0.01F) {
         return;
      }
      VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(PEGASUS_TEX));
      pose.pushPose();
      pose.translate(x, y + size / 3.2F * 0.6F, z);
      face(pose, cam, flip, size / 3.2F);
      float a = Mth.clamp(alpha, 0.0F, 1.0F);
      drawPegasus(pose, t, (b, p) -> cubes(b, p, vc, 1.0F, 1.0F, 1.0F, 0.92F * a));
      // the blue glow around it
      pose.scale(1.05F, 1.04F, 1.04F);
      drawPegasus(pose, t, (b, p) -> cubes(b, p, vc, 0.45F, 0.75F, 1.0F, 0.2F * a));
      pose.popPose();
   }

   private static void drawPegasus(PoseStack pose, float t, Pass d) {
      ResourceLocation g = PEGASUS_GEO;
      float ph = t * 0.42F;
      float bob = Mth.sin(ph * 2.0F) * 0.7F;
      pose.pushPose();
      at(pose, 0.0F, bob, 0.0F);
      // body slightly rearing up as it gallops
      pose.mulPose(Axis.XP.rotation(-0.12F + Mth.sin(ph * 2.0F + 0.6F) * 0.05F));
      d.draw(bone(g, "body"), pose);
      // neck and head nodding with the stride
      pose.pushPose();
      at(pose, 0.0F, 2.5F, 9.5F);
      pose.mulPose(Axis.XP.rotation(Mth.sin(ph * 2.0F - 0.8F) * 0.1F - 0.05F));
      d.draw(bone(g, "head"), pose);
      pose.popPose();
      // the four legs: a rotary gallop (left fore, right fore, left hind, right hind)
      float[][] legs = {{-2.4F, -2.5F, 8.0F, 0.0F, 1.0F}, {2.4F, -2.5F, 8.0F, 0.35F, 1.0F}, {-2.6F, -2.0F, -9.5F, 3.3F, -1.0F}, {2.6F, -2.0F, -9.5F, 3.7F, -1.0F}};
      GeoBone thigh = bone(g, "thigh");
      GeoBone shin = bone(g, "shin");
      for (float[] l : legs) {
         float p = ph + l[3];
         pose.pushPose();
         at(pose, l[0], l[1], l[2]);
         pose.mulPose(Axis.XP.rotation(Mth.sin(p) * 0.75F * l[4] - 0.1F));
         d.draw(thigh, pose);
         at(pose, 0.0F, -7.6F, 0.0F);
         float bend = Math.max(0.0F, Mth.sin(p + 1.3F));
         pose.mulPose(Axis.XP.rotation(l[4] > 0.0F ? bend * 1.3F : -bend * 0.9F));
         d.draw(shin, pose);
         pose.popPose();
      }
      // the tail streaming back
      pose.pushPose();
      at(pose, 0.0F, 3.0F, -12.5F);
      pose.mulPose(Axis.YP.rotation(Mth.sin(t * 0.13F) * 0.25F));
      pose.mulPose(Axis.XP.rotation(0.15F + Mth.sin(ph * 2.0F) * 0.12F));
      d.draw(bone(g, "tail"), pose);
      pose.popPose();
      // the wings: a full beat, the outer half following a little behind
      float wb = t * 0.3F;
      float flap = 0.3F + 0.65F * Mth.sin(wb);
      float outer = 0.15F + 0.35F * Mth.sin(wb - 0.9F);
      for (String sfx : new String[]{"a", "b"}) {
         GeoBone in = bone(g, "wing_in_" + sfx);
         GeoBone out = bone(g, "wing_out_" + sfx);
         if (in == null || out == null) {
            continue;
         }
         float sd = side(in);
         pose.pushPose();
         at(pose, sd * 2.8F, 4.2F, 5.0F);
         pose.mulPose(Axis.ZP.rotation(sd * flap));
         pose.mulPose(Axis.YP.rotation(sd * (0.25F + 0.1F * Mth.sin(wb + 0.5F))));
         d.draw(in, pose);
         at(pose, sd * 11.0F, 0.0F, 0.0F);
         pose.mulPose(Axis.ZP.rotation(sd * outer));
         d.draw(out, pose);
         pose.popPose();
      }
      pose.popPose();
   }

   // ------------------------------------------------------------------------------------------------ Leone

   /** Rock Leone's lion at (x, y, z): about {@code size} blocks long, running and roaring. */
   public static void lion(MultiBufferSource buf, PoseStack pose, Quaternionf cam, double x, double y, double z, float size, float alpha, float t) {
      if (alpha <= 0.01F || size <= 0.01F) {
         return;
      }
      VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(LION_TEX));
      pose.pushPose();
      // the point given is where its paws touch: the body stands above it
      pose.translate(x, y + size / 2.4F * 1.05F, z);
      face(pose, cam, false, size / 2.4F);
      float a = Mth.clamp(alpha, 0.0F, 1.0F);
      drawLion(pose, t, (b, p) -> cubes(b, p, vc, 1.0F, 1.0F, 1.0F, 0.95F * a));
      // the green aura
      pose.scale(1.05F, 1.04F, 1.04F);
      drawLion(pose, t, (b, p) -> cubes(b, p, vc, 0.35F, 1.0F, 0.4F, 0.16F * a));
      pose.popPose();
   }

   private static void drawLion(PoseStack pose, float t, Pass d) {
      ResourceLocation g = LION_GEO;
      float ph = t * 0.38F;
      // the roar: the jaw opens wide, the head lifts and the mane shakes
      float roar = Mth.clamp(0.5F + 0.5F * Mth.sin(t * 0.14F), 0.0F, 1.0F);
      roar = roar * roar * (3.0F - 2.0F * roar);
      pose.pushPose();
      at(pose, 0.0F, Math.abs(Mth.sin(ph)) * 1.2F, 0.0F);
      pose.mulPose(Axis.XP.rotation(Mth.sin(ph * 2.0F) * 0.06F));
      d.draw(bone(g, "body"), pose);
      // head, jaw and mane
      pose.pushPose();
      at(pose, 0.0F, 2.5F, 11.5F);
      pose.mulPose(Axis.XP.rotation(-0.3F * roar + Mth.sin(ph * 2.0F) * 0.05F));
      d.draw(bone(g, "head"), pose);
      pose.pushPose();
      at(pose, 0.0F, -3.4F, 0.5F);
      pose.mulPose(Axis.XP.rotation(0.08F + 0.75F * roar));
      d.draw(bone(g, "jaw"), pose);
      pose.popPose();
      pose.pushPose();
      float shake = 1.0F + 0.06F * roar * Mth.sin(t * 1.7F) + 0.03F * Mth.sin(t * 0.5F);
      pose.mulPose(Axis.ZP.rotation(Mth.sin(t * 0.21F) * 0.06F));
      pose.scale(shake, shake, 1.0F);
      d.draw(bone(g, "mane"), pose);
      pose.popPose();
      pose.popPose();
      // legs: a bounding run, the forelegs and hind legs as pairs
      float[][] legs = {{-3.8F, -2.5F, 7.5F, 0.0F, 1.0F}, {3.8F, -2.5F, 7.5F, 0.3F, 1.0F}, {-3.6F, -2.0F, -8.5F, 2.9F, -1.0F}, {3.6F, -2.0F, -8.5F, 3.2F, -1.0F}};
      GeoBone thigh = bone(g, "thigh");
      GeoBone shin = bone(g, "shin");
      for (float[] l : legs) {
         float p = ph + l[3];
         pose.pushPose();
         at(pose, l[0], l[1], l[2]);
         pose.mulPose(Axis.XP.rotation(Mth.sin(p) * 0.65F));
         d.draw(thigh, pose);
         at(pose, 0.0F, -7.2F, 0.0F);
         float bend = Math.max(0.0F, Mth.sin(p + 1.2F));
         pose.mulPose(Axis.XP.rotation(l[4] > 0.0F ? bend * 1.1F : -bend * 0.8F));
         d.draw(shin, pose);
         pose.popPose();
      }
      // the tail, swishing
      pose.pushPose();
      at(pose, 0.0F, 2.5F, -12.0F);
      pose.mulPose(Axis.YP.rotation(Mth.sin(t * 0.17F) * 0.45F));
      pose.mulPose(Axis.XP.rotation(-0.35F + Mth.sin(t * 0.23F) * 0.25F));
      d.draw(bone(g, "tail"), pose);
      pose.popPose();
      pose.popPose();
   }

   // ------------------------------------------------------------------------------------------------ Eagle

   /**
    * Earth Eagle's violet eagle at (x, y, z): {@code span} blocks from wing tip to wing tip, soaring towards the
    * camera with its belly half turned to it, as it comes down out of the sky. {@code beat} 0..1: how hard the wings
    * beat (0 = a glide); {@code t} drives the beat.
    */
   public static void eagle(MultiBufferSource buf, PoseStack pose, double x, double y, double z, float span, float alpha, float t, float beat) {
      if (alpha <= 0.01F || span <= 0.01F) {
         return;
      }
      VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(EAGLE_TEX));
      pose.pushPose();
      pose.translate(x, y, z);
      Vector3f look = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getLookVector();
      float yaw = (float)Math.atan2(-look.x(), -look.z()) + 0.35F * Mth.sin(t * 0.02F);
      pose.mulPose(Axis.YP.rotation(yaw));
      // the nose lifted, the belly turned to the viewer, a slow bank from side to side
      pose.mulPose(Axis.XP.rotation(-0.9F));
      pose.mulPose(Axis.ZP.rotation(0.18F * Mth.sin(t * 0.05F)));
      float sc = span / EAGLE_SPAN;
      pose.scale(sc, sc, sc);
      float a = Mth.clamp(alpha, 0.0F, 1.0F);
      drawEagle(pose, t, beat, (b, p) -> cubes(b, p, vc, 1.0F, 1.0F, 1.0F, 0.94F * a));
      // the violet glow around it
      pose.scale(1.05F, 1.05F, 1.04F);
      drawEagle(pose, t, beat, (b, p) -> cubes(b, p, vc, 0.6F, 0.45F, 1.0F, 0.22F * a));
      pose.popPose();
   }

   private static void drawEagle(PoseStack pose, float t, float beat, Pass d) {
      ResourceLocation g = EAGLE_GEO;
      float wb = t * 0.32F;
      // a glide holds the wings up in a shallow V; a beat sweeps them down and back up
      float k = Mth.clamp(beat, 0.0F, 1.0F);
      float flap = 0.1F + k * 0.55F * Mth.sin(wb) + (1.0F - k) * 0.04F * Mth.sin(t * 0.1F);
      float outer = 0.1F + k * 0.4F * Mth.sin(wb - 0.9F);
      float rise = -Mth.sin(wb) * 1.2F * k;
      pose.pushPose();
      at(pose, 0.0F, rise, 0.0F);
      d.draw(bone(g, "body"), pose);
      // the head, looking about
      pose.pushPose();
      at(pose, 0.0F, 0.9F, 8.3F);
      pose.mulPose(Axis.YP.rotation(Mth.sin(t * 0.045F) * 0.3F));
      pose.mulPose(Axis.XP.rotation(0.25F + Mth.sin(t * 0.07F) * 0.06F));
      d.draw(bone(g, "head"), pose);
      pose.popPose();
      // the fan tail, steering
      pose.pushPose();
      at(pose, 0.0F, 0.6F, -8.6F);
      pose.mulPose(Axis.XP.rotation(-0.08F + Mth.sin(wb + 1.0F) * 0.08F * k));
      pose.mulPose(Axis.ZP.rotation(Mth.sin(t * 0.05F) * 0.15F));
      d.draw(bone(g, "tail"), pose);
      pose.popPose();
      // the legs tucked back under the tail, the talons ready
      GeoBone leg = bone(g, "leg");
      for (int sd = -1; sd <= 1; sd += 2) {
         pose.pushPose();
         at(pose, sd * 1.9F, -2.4F, -4.0F);
         pose.mulPose(Axis.XP.rotation(-1.1F));
         d.draw(leg, pose);
         pose.popPose();
      }
      // the wings
      for (String sfx : new String[]{"a", "b"}) {
         GeoBone in = bone(g, "wing_in_" + sfx);
         GeoBone out = bone(g, "wing_out_" + sfx);
         if (in == null || out == null) {
            continue;
         }
         float sd = side(in);
         pose.pushPose();
         at(pose, sd * 3.2F, 1.8F, 3.0F);
         pose.mulPose(Axis.ZP.rotation(sd * flap));
         pose.mulPose(Axis.YP.rotation(sd * (0.08F + 0.06F * k * Mth.sin(wb + 0.5F))));
         d.draw(in, pose);
         at(pose, sd * 14.0F, 0.0F, 0.0F);
         pose.mulPose(Axis.ZP.rotation(sd * outer));
         d.draw(out, pose);
         pose.popPose();
      }
      pose.popPose();
   }
}
