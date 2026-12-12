package com.krolasyon.wendigo.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.krolasyon.wendigo.WendigoMod;
import com.krolasyon.wendigo.compat.Compat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The Wendigo's coat, drawn by hand rather than built from model boxes: thousands of tufts of hair, each rooted on a bone
 * of the animated model, curving down under its own weight, stirring in the wind and streaming back when it runs.
 *
 * <p>The strands come from tools/gen_wendigo.py (assets/wendigo/fur/wendigo.json): per bone, a list of
 * root xyz, surface normal xyz, growth direction xyz, length, width, shade, phase, in model pixels. While GeckoLib draws
 * the model, {@link #capture} keeps each bone's pose; after it, {@link #draw} lays every tuft down as two crossed,
 * tapering, three-segment hair cards in a render type of their own.
 */
public final class Fur {
    private Fur() {}

    public static final ResourceLocation TEX = Compat.rl("textures/entity/wendigo_fur.png");
    private static final ResourceLocation DATA = Compat.rl("fur/wendigo.json");
    private static final int F = 13;
    private static final int SEG = 3;

    private static Map<String, float[]> strands;
    private static final Map<String, Matrix4f> POSE = new HashMap<>();
    private static final Map<String, Matrix3f> NORM = new HashMap<>();
    /** per creature, smoothed: how fast it moves (blocks/tick) along its own forward and sideways */
    private static final Map<Entity, float[]> MOTION = new WeakHashMap<>();

    // root, then tip colours by shade: brown, grizzled, warm
    private static final float[] ROOT = {0.05f, 0.035f, 0.028f};
    private static final float[][] TIP = {{0.24f, 0.17f, 0.11f}, {0.47f, 0.42f, 0.37f}, {0.42f, 0.26f, 0.14f}};

    public static void reload() { strands = null; }

    private static Map<String, float[]> strands() {
        if (strands != null) return strands;
        Map<String, float[]> m = new HashMap<>();
        try {
            var res = Minecraft.getInstance().getResourceManager().getResource(DATA);
            if (res.isPresent()) {
                try (Reader r = new InputStreamReader(res.get().open(), StandardCharsets.UTF_8)) {
                    JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
                    for (var e : o.entrySet()) {
                        JsonArray a = e.getValue().getAsJsonArray();
                        float[] f = new float[a.size() * F];
                        int i = 0;
                        for (JsonElement s : a) {
                            JsonArray v = s.getAsJsonArray();
                            for (int k = 0; k < F; k++) f[i * F + k] = v.get(k).getAsFloat();
                            i++;
                        }
                        m.put(e.getKey(), f);
                    }
                }
            }
        } catch (Exception ex) {
            WendigoMod.LOG.warn("wendigo: no fur ({})", ex.toString());
        }
        strands = m;
        return m;
    }

    /** called for every bone while the model is drawn: remember where that bone is */
    public static void capture(String bone, Matrix4f pose, Matrix3f normal) {
        if (!strands().containsKey(bone)) return;
        POSE.put(bone, new Matrix4f(pose));
        NORM.put(bone, new Matrix3f(normal));
    }

    /** after the model: the coat, on the bones as they were drawn this frame */
    public static void draw(Entity e, MultiBufferSource buffers, float partial, int light, int overlay) {
        if (POSE.isEmpty()) return;
        var vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX));
        float time = (e.tickCount + partial) / 20f;
        // how it moves, in its own frame (forward is -z in the model), eased so the hair lags behind the body
        double dx = e.getX() - e.xo, dz = e.getZ() - e.zo;
        float yaw = (float) Math.toRadians(e.getYRot());
        float fwd = (float) (-dx * Math.sin(yaw) + dz * Math.cos(yaw));
        float side = (float) (dx * Math.cos(yaw) + dz * Math.sin(yaw));
        float[] mo = MOTION.computeIfAbsent(e, k -> new float[3]);
        mo[0] += (fwd - mo[0]) * 0.15f;
        mo[1] += (side - mo[1]) * 0.15f;
        mo[2] += ((float) (e.getY() - e.yo) - mo[2]) * 0.2f;
        float back = Math.min(1.2f, Math.abs(mo[0]) * 3.2f) * Math.signum(mo[0]);
        // a fed one is shaggier: longer, heavier hair
        float g = e instanceof com.krolasyon.wendigo.compat.CreatureBase cb ? cb.getGrowth() : 0f;
        float shag = 1 + 0.45f * g;
        // a starved one is mangy: the coat over its trunk is patchy and the ribs show through; it grows in as it feeds
        float coat = 0.3f + 0.7f * com.krolasyon.wendigo.game.Stage.fed(g);
        float gust = 0.55f + 0.45f * (float) Math.sin(time * 0.37) * (float) Math.sin(time * 0.23 + 1.3);
        Vector3f a = new Vector3f(), b = new Vector3f(), n = new Vector3f();
        float[] px = new float[(SEG + 1) * 3];
        for (var en : strands().entrySet()) {
            Matrix4f pose = POSE.get(en.getKey());
            Matrix3f nm = NORM.get(en.getKey());
            if (pose == null) continue;
            float[] s = en.getValue();
            String bn = en.getKey();
            boolean trunk = bn.equals("collar") || bn.equals("chest") || bn.equals("waist") || bn.equals("body");
            for (int i = 0; i < s.length; i += F) {
                if (trunk && coat < 1f && (((i / F) * 2654435761L >>> 8) & 1023) / 1024f > coat) continue;
                float len = s[i + 9] * shag, w = s[i + 10] * (0.5f + 0.5f * shag), ph = s[i + 12];
                int shade = (int) s[i + 11];
                // the curve, in model pixels: out along its growth, sagging, blown and dragged back at the tip
                float sx = 0.16f * gust * (float) Math.sin(time * 1.7 + ph) + mo[1] * -2.0f;
                float sz = 0.10f * gust * (float) Math.cos(time * 1.3 + ph * 1.7) + back;
                float fl = Math.abs(back) * 0.25f * (float) Math.sin(time * 9 + ph * 3);
                for (int k = 0; k <= SEG; k++) {
                    float t = k / (float) SEG, t2 = t * t;
                    px[k * 3] = s[i] + s[i + 6] * len * t + (sx + fl) * len * t2;
                    px[k * 3 + 1] = s[i + 1] + s[i + 7] * len * t - 0.22f * len * t2 + mo[2] * -2f * len * t2;
                    px[k * 3 + 2] = s[i + 2] + s[i + 8] * len * t + sz * len * t2;
                }
                float[] tip = TIP[Math.min(shade, 2)];
                // two cards through the strand: one lying along the coat, one standing out from it
                for (int card = 0; card < 2; card++) {
                    for (int k = 0; k < SEG; k++) {
                        float ta = k / (float) SEG, tb = (k + 1) / (float) SEG;
                        float wa = w * (1 - ta * 0.8f), wb = w * (1 - tb * 0.8f);
                        a.set(px[k * 3 + 3] - px[k * 3], px[k * 3 + 4] - px[k * 3 + 1], px[k * 3 + 5] - px[k * 3 + 2]);
                        if (a.lengthSquared() < 1e-6f) continue;
                        a.normalize();
                        n.set(s[i + 3], s[i + 4], s[i + 5]);
                        b.set(a).cross(n);
                        if (b.lengthSquared() < 1e-6f) b.set(1, 0, 0);
                        b.normalize();
                        if (card == 1) { Vector3f c = new Vector3f(b).cross(a).normalize(); n.set(b); b.set(c); }
                        Vector3f nn = new Vector3f(-n.x, n.y, n.z).normalize();
                        nm.transform(nn);
                        quad(vc, pose, nn, px, k, b, wa, wb, ta, tb, tip, light, overlay);
                    }
                }
            }
        }
        POSE.clear();
        NORM.clear();
    }

    private static void quad(com.mojang.blaze3d.vertex.VertexConsumer vc, Matrix4f pose, Vector3f nn, float[] px, int k, Vector3f side,
                             float wa, float wb, float ta, float tb, float[] tip, int light, int overlay) {
        float[] ca = mix(tip, ta), cb = mix(tip, tb);
        v(vc, pose, px, k, side, -wa, ca, 0f, ta, nn, light, overlay);
        v(vc, pose, px, k, side, wa, ca, 1f, ta, nn, light, overlay);
        v(vc, pose, px, k + 1, side, wb, cb, 1f, tb, nn, light, overlay);
        v(vc, pose, px, k + 1, side, -wb, cb, 0f, tb, nn, light, overlay);
    }

    private static float[] mix(float[] tip, float t) {
        float u = (float) Math.pow(t, 0.8);
        return new float[]{ROOT[0] + (tip[0] - ROOT[0]) * u, ROOT[1] + (tip[1] - ROOT[1]) * u, ROOT[2] + (tip[2] - ROOT[2]) * u};
    }

    /** one corner: model pixels to GeckoLib's space (x mirrored, sixteenths of a block) */
    private static void v(com.mojang.blaze3d.vertex.VertexConsumer vc, Matrix4f pose, float[] px, int k, Vector3f side, float off,
                          float[] c, float u, float vv, Vector3f nn, int light, int overlay) {
        float x = px[k * 3] + side.x * off, y = px[k * 3 + 1] + side.y * off, z = px[k * 3 + 2] + side.z * off;
        Compat.vertex(vc, pose, -x / 16f, y / 16f, z / 16f, c[0], c[1], c[2], 1f, u, vv, overlay, light, nn.x, nn.y, nn.z);
    }
}
