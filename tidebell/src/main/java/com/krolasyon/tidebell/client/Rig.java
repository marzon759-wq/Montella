package com.krolasyon.tidebell.client;

import com.google.gson.*;
import com.krolasyon.tidebell.Tidebell;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.*;

import java.io.*;
import java.util.*;

/** A character model and the shared animation library. See tools/gen_rigs.py for the format. */
public final class Rig {
    public static final String[] BONES = {"root", "torso", "head", "jaw", "armR", "foreR", "armL", "foreL", "legR", "shinR", "legL", "shinL", "tail", "sideR", "sideL", "hand", "key", "pend", "pos", "spin", "flip"};
    public static final int N = BONES.length, HEAD = 2, JAW = 3, LEGS = 8, TAIL = 12, KEY = 16, PEND = 17, POS = 18, SPIN = 19, FLIP = 20;
    static int bone(String s) { for (int i = 0; i < N; i++) if (BONES[i].equals(s)) return i; throw new IllegalArgumentException(s); }

    record Mesh(int bone, boolean blade, boolean glow, float[] v) {}          // per quad: 4 x (x y z u v), normal
    final ResourceLocation texture; final float scale; final float[][] pivot = new float[18][]; final int[] parent = new int[18]; final List<Mesh> meshes = new ArrayList<>();

    private static final Map<String, Rig> RIGS = new HashMap<>(); private static Map<String, Anim> anims;
    public static Rig get(String n) { return RIGS.computeIfAbsent(n, Rig::new); }
    public static void reload() { RIGS.clear(); anims = null; }
    private static Reader open(String p) throws IOException { return Minecraft.getInstance().getResourceManager().openAsReader(Tidebell.id(p)); }

    private Rig(String n) {
        texture = Tidebell.id("textures/rig/" + n + ".png");
        try (Reader r = open("rigs/" + n + ".json")) {
            JsonObject o = JsonParser.parseReader(r).getAsJsonObject(); scale = o.get("scale").getAsFloat();
            for (JsonElement e : o.getAsJsonArray("bones")) { JsonObject b = e.getAsJsonObject(); int i = bone(b.get("name").getAsString()); JsonArray p = b.getAsJsonArray("pivot"); pivot[i] = new float[]{p.get(0).getAsFloat(), p.get(1).getAsFloat(), p.get(2).getAsFloat()}; parent[i] = b.get("parent").isJsonNull() ? -1 : bone(b.get("parent").getAsString()); }
            for (var e : o.getAsJsonObject("mesh").entrySet()) { String[] k = e.getKey().split("\\|"); JsonArray a = e.getValue().getAsJsonArray(); float[] v = new float[a.size() * 23]; int j = 0; for (JsonElement q : a) for (JsonElement f : q.getAsJsonArray()) v[j++] = f.getAsFloat(); meshes.add(new Mesh(bone(k[0]), e.getKey().contains("blade"), e.getKey().contains("glow"), v)); }
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    // ---------------------------------------------------------------- animations
    public record Key(float t, float[][] p) {}
    public record Anim(String name, float len, String mode, List<Key> keys) {
        boolean loops() { return mode.equals("loop") || mode.equals("cycle"); }
        void sample(float t, float[][] out) {
            if (loops()) t = ((t % len) + len) % len; Key a = keys.get(0), b = null;
            for (Key k : keys) if (k.t <= t) a = k; else { b = k; break; }
            float bt; if (b == null) { b = loops() ? keys.get(0) : a; bt = loops() ? len : a.t; } else bt = b.t;
            float f = bt <= a.t ? 0 : (t - a.t) / (bt - a.t); f = f * f * (3 - 2 * f);
            for (int i = 0; i < N; i++) for (int j = 0; j < 3; j++) out[i][j] = a.p[i][j] + (b.p[i][j] - a.p[i][j]) * f;
        }
    }
    public static Anim anim(String n) {
        if (anims == null) {
            anims = new HashMap<>(); Anim cur = null;
            try (BufferedReader r = new BufferedReader(open("anims.txt"))) {
                for (String l; (l = r.readLine()) != null; ) { l = l.trim(); if (l.isEmpty() || l.charAt(0) == '#') continue;
                    if (l.indexOf(':') < 0) { String[] q = l.split("\\s+"); cur = new Anim(q[0], Float.parseFloat(q[1]), q[2], new ArrayList<>()); anims.put(q[0], cur); }
                    else { String[] h = l.split(":"); float[][] p = new float[N][3]; for (String s : h[1].split("\\|")) { String[] q = s.trim().split("\\s+"); int b = bone(q[0]); for (int i = 0; i < 3; i++) p[b][i] = Float.parseFloat(q[i + 1]); } cur.keys.add(new Key(Float.parseFloat(h[0]), p)); } }
            } catch (IOException e) { throw new UncheckedIOException(e); }
        }
        return anims.get(n);
    }

    // ---------------------------------------------------------------- drawing
    public void draw(PoseStack ps, MultiBufferSource buf, float[][] p, int light, float red, boolean blade) {
        ps.pushPose(); float s = scale / 16; ps.scale(s, s, s);
        Matrix4f[] m = new Matrix4f[18];
        for (int i = 0; i < 18; i++) {
            Matrix4f a; float[] v = pivot[i];
            if (parent[i] < 0) { a = new Matrix4f().translate(v[0] + p[POS][0], v[1] + p[POS][1], v[2] + p[POS][2]); turn(a, p[SPIN]); turn(a, p[FLIP]); }
            else { float[] q = pivot[parent[i]]; a = new Matrix4f(m[parent[i]]).translate(v[0] - q[0], v[1] - q[1], v[2] - q[2]); }
            turn(a, p[i]); m[i] = a;
        }
        VertexConsumer c = buf.getBuffer(RenderType.entityCutoutNoCull(texture)); int over = OverlayTexture.pack(0, red > 0 ? 3 : 10); Matrix3f base = new Matrix3f(ps.last().normal());
        Vector4f q = new Vector4f(); Vector3f n = new Vector3f();
        for (Mesh h : meshes) {
            if (h.blade && !blade) continue; Matrix4f a = new Matrix4f(ps.last().pose()).mul(m[h.bone]); Matrix3f nm = new Matrix3f(base).mul(new Matrix3f(m[h.bone])); int li = h.glow ? LightTexture.FULL_BRIGHT : light;
            for (int i = 0; i < h.v.length; i += 23) { n.set(h.v[i + 20], h.v[i + 21], h.v[i + 22]).mul(nm).normalize(); if (h.glow) n.set(0, 1, 0);
                for (int k = 0; k < 4; k++) { int j = i + k * 5; q.set(h.v[j], h.v[j + 1], h.v[j + 2], 1).mul(a); c.vertex(q.x, q.y, q.z, 1, 1, 1, 1, h.v[j + 3], h.v[j + 4], over, li, n.x, n.y, n.z); } }
        }
        ps.popPose();
    }
    private static void turn(Matrix4f a, float[] r) { float k = (float) java.lang.Math.PI / 180; if (r[2] != 0) a.rotateZ(r[2] * k); if (r[1] != 0) a.rotateY(r[1] * k); if (r[0] != 0) a.rotateX(r[0] * k); }
}
