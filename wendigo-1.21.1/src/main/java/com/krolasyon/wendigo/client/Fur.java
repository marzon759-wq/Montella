package com.krolasyon.wendigo.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.krolasyon.wendigo.WendigoMod;
import com.krolasyon.wendigo.compat.Compat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class Fur {
   public static final ResourceLocation TEX = Compat.rl("textures/entity/wendigo_fur.png");
   private static final ResourceLocation DATA = Compat.rl("fur/wendigo.json");
   private static final int F = 13;
   private static final int SEG = 3;
   private static Map<String, float[]> strands;
   private static final Map<String, Matrix4f> POSE = new HashMap<>();
   private static final Map<String, Matrix3f> NORM = new HashMap<>();
   private static final Map<Entity, float[]> MOTION = new WeakHashMap<>();
   private static final float[] ROOT = new float[]{0.05F, 0.035F, 0.028F};
   private static final float[][] TIP = new float[][]{{0.24F, 0.17F, 0.11F}, {0.47F, 0.42F, 0.37F}, {0.42F, 0.26F, 0.14F}};
   /** packed ARGB, root to tip */
   private static final int[][] COLORS = new int[3][4];

   private Fur() {
   }

   public static void reload() {
      strands = null;
      POSE.clear();
      NORM.clear();
      MOTION.clear();
   }

   private static Map<String, float[]> strands() {
      if (strands != null) {
         return strands;
      } else {
         HashMap<String, float[]> m = new HashMap<>();

         try {
            Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(DATA);
            if (res.isPresent()) {
               try (InputStreamReader r = new InputStreamReader(res.get().open(), StandardCharsets.UTF_8)) {
                  JsonObject o = JsonParser.parseReader(r).getAsJsonObject();

                  for (Entry<String, JsonElement> e : o.entrySet()) {
                     JsonArray a = e.getValue().getAsJsonArray();
                     float[] f = new float[a.size() * 13];
                     int i = 0;

                     for (JsonElement s : a) {
                        JsonArray v = s.getAsJsonArray();

                        for (int k = 0; k < 13; k++) {
                           f[i * 13 + k] = v.get(k).getAsFloat();
                        }

                        i++;
                     }

                     m.put(e.getKey(), f);
                  }
               }
            }
         } catch (Exception var15) {
            WendigoMod.LOG.warn("wendigo: no fur ({})", var15.toString());
         }

         strands = m;
         return m;
      }
   }

   public static void capture(String bone, Matrix4f pose, Matrix3f normal) {
      if (strands().containsKey(bone)) {
         POSE.put(bone, new Matrix4f(pose));
         NORM.put(bone, new Matrix3f(normal));
      }
   }

   public static void draw(Entity e, MultiBufferSource buffers, float partial, int light, int overlay) {
      if (!POSE.isEmpty()) {
         VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX));
         Entity camera = Minecraft.getInstance().getCameraEntity();
         double dist = camera == null ? 0.0 : e.distanceToSqr(camera);
         int stride = dist > 4096.0 ? 8 : (dist > 1444.0 ? 4 : (dist > 484.0 ? 2 : 1));
         int sides = dist > 1024.0 ? 1 : 2;
         float time = ((float)e.tickCount + partial) / 20.0F;
         double dx = e.getX() - e.xo;
         double dz = e.getZ() - e.zo;
         float yaw = (float)Math.toRadians((double)e.getYRot());
         float fwd = (float)(-dx * Math.sin((double)yaw) + dz * Math.cos((double)yaw));
         float side = (float)(dx * Math.cos((double)yaw) + dz * Math.sin((double)yaw));
         float[] mo = MOTION.computeIfAbsent(e, k -> new float[3]);
         mo[0] += (fwd - mo[0]) * 0.15F;
         mo[1] += (side - mo[1]) * 0.15F;
         mo[2] += ((float)(e.getY() - e.yo) - mo[2]) * 0.2F;
         float back = Math.min(1.2F, Math.abs(mo[0]) * 3.2F) * Math.signum(mo[0]);
         float gust = 0.55F + 0.45F * (float)Math.sin((double)time * 0.37) * (float)Math.sin((double)time * 0.23 + 1.3);
         Vector3f a = new Vector3f();
         Vector3f b = new Vector3f();
         Vector3f n = new Vector3f();
         float[] px = new float[12];
         Vector3f cross = new Vector3f();
         Vector3f nn = new Vector3f();

         for (Entry<String, float[]> en : strands().entrySet()) {
            Matrix4f pose = POSE.get(en.getKey());
            Matrix3f nm = NORM.get(en.getKey());
            if (pose != null) {
               float[] s = en.getValue();

               for (int i = 0; i < s.length; i += 13 * stride) {
                  float len = s[i + 9];
                  float w = s[i + 10];
                  float ph = s[i + 12];
                  int shade = (int)s[i + 11];
                  float sx = 0.16F * gust * (float)Math.sin((double)time * 1.7 + (double)ph) + mo[1] * -2.0F;
                  float sz = 0.1F * gust * (float)Math.cos((double)time * 1.3 + (double)ph * 1.7) + back;
                  float fl = Math.abs(back) * 0.25F * (float)Math.sin((double)(time * 9.0F + ph * 3.0F));

                  for (int k2 = 0; k2 <= 3; k2++) {
                     float t = (float)k2 / 3.0F;
                     float t2 = t * t;
                     px[k2 * 3] = s[i] + s[i + 6] * len * t + (sx + fl) * len * t2;
                     px[k2 * 3 + 1] = s[i + 1] + s[i + 7] * len * t - 0.22F * len * t2 + mo[2] * -2.0F * len * t2;
                     px[k2 * 3 + 2] = s[i + 2] + s[i + 8] * len * t + sz * len * t2;
                  }

                  int[] tip = COLORS[Mth.clamp(shade, 0, 2)];

                  for (int card = 0; card < sides; card++) {
                     for (int k3 = 0; k3 < 3; k3++) {
                        float ta = (float)k3 / 3.0F;
                        float tb = (float)(k3 + 1) / 3.0F;
                        float wa = w * (1.0F - ta * 0.8F);
                        float wb = w * (1.0F - tb * 0.8F);
                        a.set(px[k3 * 3 + 3] - px[k3 * 3], px[k3 * 3 + 4] - px[k3 * 3 + 1], px[k3 * 3 + 5] - px[k3 * 3 + 2]);
                        if (!(a.lengthSquared() < 1.0E-6F)) {
                           a.normalize();
                           n.set(s[i + 3], s[i + 4], s[i + 5]);
                           b.set(a).cross(n);
                           if (b.lengthSquared() < 1.0E-6F) {
                              b.set(1.0F, 0.0F, 0.0F);
                           }

                           b.normalize();
                           if (card == 1) {
                              cross.set(b).cross(a);
                              if (cross.lengthSquared() < 1.0E-7F) {
                                 continue;
                              }

                              cross.normalize();
                              n.set(b);
                              b.set(cross);
                           }

                           nn.set(-n.x, n.y, n.z).normalize();
                           nm.transform(nn);
                           quad(vc, pose, nn, px, k3, b, wa, wb, ta, tb, tip, light, overlay);
                        }
                     }
                  }
               }
            }
         }

         POSE.clear();
         NORM.clear();
      }
   }

   private static void quad(
      VertexConsumer vc,
      Matrix4f pose,
      Vector3f nn,
      float[] px,
      int k,
      Vector3f side,
      float wa,
      float wb,
      float ta,
      float tb,
      int[] tip,
      int light,
      int overlay
   ) {
      int ca = tip[k];
      int cb = tip[k + 1];
      v(vc, pose, px, k, side, -wa, ca, 0.0F, ta, nn, light, overlay);
      v(vc, pose, px, k, side, wa, ca, 1.0F, ta, nn, light, overlay);
      v(vc, pose, px, k + 1, side, wb, cb, 1.0F, tb, nn, light, overlay);
      v(vc, pose, px, k + 1, side, -wb, cb, 0.0F, tb, nn, light, overlay);
   }

   private static int mix(float[] tip, float t) {
      float u = (float)Math.pow((double)t, 0.8);
      return net.minecraft.util.FastColor.ARGB32.colorFromFloat(1.0F, ROOT[0] + (tip[0] - ROOT[0]) * u, ROOT[1] + (tip[1] - ROOT[1]) * u, ROOT[2] + (tip[2] - ROOT[2]) * u);
   }

   private static void v(
      VertexConsumer vc, Matrix4f pose, float[] px, int k, Vector3f side, float off, int c, float u, float vv, Vector3f nn, int light, int overlay
   ) {
      float x = px[k * 3] + side.x * off;
      float y = px[k * 3 + 1] + side.y * off;
      float z = px[k * 3 + 2] + side.z * off;
      float mx = x * -0.0625F;
      float my = y * 0.0625F;
      float mz = z * 0.0625F;
      // the one call with everything in it: written element by element this was most of the cost of drawing the beast
      vc.addVertex(
         pose.m00() * mx + pose.m10() * my + pose.m20() * mz + pose.m30(),
         pose.m01() * mx + pose.m11() * my + pose.m21() * mz + pose.m31(),
         pose.m02() * mx + pose.m12() * my + pose.m22() * mz + pose.m32(),
         c, u, vv, overlay, light, nn.x, nn.y, nn.z
      );
   }

   static {
      for (int i = 0; i < 3; i++) {
         for (int j = 0; j < 4; j++) {
            COLORS[i][j] = mix(TIP[i], (float)j / 3.0F);
         }
      }
   }
}
