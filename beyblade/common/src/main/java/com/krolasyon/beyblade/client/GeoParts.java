package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.V;
import com.krolasyon.beyblade.compat.VClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

/**
 * The stock track and bottom of every bey as GeckoLib models (geo/bey_bottoms.geo.json, made by
 * tools/gen_bottoms.py), after the box photos of the toys: Pegasus's light blue hexagonal block with its red rubber
 * flat, L-Drago's notched purple block, Libra's smoke tornado ring over the pink sharp, Leone's wide green ball...
 * GeckoLib loads and bakes the model; each part is drawn in the bey's mesh space, stretched to the room under the
 * wheel.
 */
public final class GeoParts {
   public static final ResourceLocation GEO = V.rl("librabeyblade", "geo/bey_bottoms.geo.json");
   public static final ResourceLocation TEX = V.rl("librabeyblade", "textures/entity/bey_bottoms.png");
   /** Heights the parts are modelled at, in mesh units (8 and 6 model pixels). */
   private static final float TRACK_H = 0.5F;
   private static final float TIP_H = 0.375F;

   private GeoParts() {
   }

   private static GeoBone bone(String name) {
      BakedGeoModel m = GeckoLibCache.getBakedModels().get(GEO);
      return m == null ? null : m.getBone(name).orElse(null);
   }

   private static String key(String kind) {
      return kind.startsWith("common") ? "common" : kind;
   }

   private static String tipBone(String kind, String tipId) {
      if (kind.startsWith("common")) {
         return "common_" + tipId;
      }
      return kind + "_tip";
   }

   public static boolean ready(String kind, String tipId) {
      return bone(key(kind) + "_track") != null && bone(tipBone(kind, tipId)) != null;
   }

   /** The track, from y0 (the top of the bottom) to y1 (under the wheel). */
   public static void renderTrack(PoseStack pose, MultiBufferSource buf, int light, int overlay, String kind, float y0, float y1) {
      GeoBone b = bone(key(kind) + "_track");
      if (b != null) {
         pose.pushPose();
         pose.translate(0.0F, y0, 0.0F);
         pose.scale(1.0F, Math.max(0.05F, y1 - y0) / TRACK_H, 1.0F);
         cubes(b, pose, buf.getBuffer(RenderType.entityCutoutNoCull(TEX)), light, overlay);
         pose.popPose();
      }
   }

   /** The bottom, from the floor (y = 0) to its top. */
   public static void renderTip(PoseStack pose, MultiBufferSource buf, int light, int overlay, String kind, String tipId, float top) {
      GeoBone b = bone(tipBone(kind, tipId));
      if (b != null) {
         pose.pushPose();
         pose.scale(1.0F, top / TIP_H, 1.0F);
         cubes(b, pose, buf.getBuffer(RenderType.entityCutoutNoCull(TEX)), light, overlay);
         pose.popPose();
      }
   }

   private static void cubes(GeoBone b, PoseStack pose, VertexConsumer vc, int light, int overlay) {
      for (GeoCube c : b.getCubes()) {
         pose.pushPose();
         Vec3 pv = c.pivot();
         pose.translate(pv.x / 16.0, pv.y / 16.0, pv.z / 16.0);
         Vec3 rot = c.rotation();
         if (rot.y != 0.0) {
            pose.mulPose(Axis.YP.rotation((float)rot.y));
         }
         pose.translate(-pv.x / 16.0, -pv.y / 16.0, -pv.z / 16.0);
         Matrix4f m = pose.last().pose();
         Matrix3f n = pose.last().normal();
         for (GeoQuad q : c.quads()) {
            if (q == null) {
               continue;
            }
            Vector3f nn = q.normal();
            // a little shading by face, so the flat sides of the blocks read
            float s = nn.y() > 0.5F ? 1.0F : nn.y() < -0.5F ? 0.55F : 0.78F + 0.12F * nn.x();
            for (GeoVertex v : q.vertices()) {
               Vector3f p = v.position();
               VClient.vertex(vc, m, n, p.x(), p.y(), p.z(), s, s, s, 1.0F, v.texU(), v.texV(), overlay, light, nn.x(), nn.y(), nn.z());
            }
         }
         pose.popPose();
      }
   }
}
