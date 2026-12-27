package com.krolasyon.golazo.client;

import com.krolasyon.golazo.model.Mesh;
import com.krolasyon.golazo.model.Pose;
import com.krolasyon.golazo.model.Rig;
import com.krolasyon.golazo.sim.Act;
import com.krolasyon.golazo.sim.Match;
import com.krolasyon.golazo.world.Snapshot;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/** Poses the 22 players and the referee, bends their skins and sends them to the card, sorted by picture. */
final class FootballerDraw {
    private static final Rig RIG = new Rig();
    private static final Pose POSE = new Pose();
    private static final float[] TMP = new float[Rig.N * 12];
    private static final float[][] HIGH = new float[23][], LOW = new float[23][];
    private static final Mesh[] USED = new Mesh[23];
    private static final ResourceLocation[][] SKIN = new ResourceLocation[4][4];
    private static final ResourceLocation HAIR = Geo.tex("hair"), BOOTS = Geo.tex("boots"), ARMS = Geo.tex("keeper_arms"), NUMBERS = Geo.tex("numbers"), REF = Geo.tex("kit_referee");
    private static final int[] HAIRS = {0xFF3A2A1E, 0xFF1C1714, 0xFF7A5230, 0xFF120E0C, 0xFFB08A50, 0xFF2A201A};
    private static final int[] BOOT = {0xFFFFFFFF, 0xFFFF5A2A, 0xFF35E0FF, 0xFFD8FF3A, 0xFFFF4FA0, 0xFFFFD23A, 0xFF9A9AA4};
    static { for (int t = 0; t < 4; t++) for (int f = 0; f < 4; f++) SKIN[t][f] = Geo.tex("skin_" + t + "_" + f); }
    // where people's skins range over the four tones, per side
    private static final int[][] TONES = {{0, 1, 1, 0, 1, 0}, {1, 2, 3, 0, 2, 1}, {0, 1, 0, 0, 1, 0}, {3, 0, 2, 3, 1, 0}, {0, 0, 2, 0, 0, 1}, {0, 1, 0, 1, 1, 0}, {0, 2, 0, 3, 0, 0}, {0, 1, 0, 0, 1, 0}, {1, 0, 2, 1, 1, 0}, {0, 0, 3, 0, 2, 0}, {0, 0, 0, 0, 0, 0}, {3, 3, 3, 3, 3, 3}};

    private FootballerDraw() {}

    private static int look(PitchView v, int i) { return i == Playback.REF ? 5 : (v.team(i / 11).ordinal() * 13 + i % 11 * 7) & 1023; }
    private static int tone(PitchView v, int i) { return i == Playback.REF ? 1 : TONES[v.team(i / 11).ordinal()][(i % 11 * 5 + 1) % 6]; }

    static void draw(PitchView v, Playback p, float pt, Matrix4f world, MultiBufferSource b, int light, float cx, float cy, float cz, float zoom) {
        for (int i = 0; i < 23; i++) {
            USED[i] = null;
            if (i < 22 && (p.b.flags[i] & Snapshot.OFF) != 0) continue;
            float x = p.x(i, pt), y = p.y(i, pt), z = p.z(i, pt);
            Act a = i == 22 ? Act.NONE : Act.ALL[p.b.act[i]];
            float t = i == 22 ? 0 : p.a.act[i] == p.b.act[i] && p.b.actT[i] >= p.a.actT[i] ? p.a.actT[i] + (p.b.actT[i] - p.a.actT[i]) * pt : Math.max(0, p.b.actT[i] - 1 + pt);
            p.body[i].pose(POSE, pt, t, i == 22 ? 0 : p.b.dive[i], i == 22 ? 0 : p.b.diveY[i]);
            RIG.pose(POSE);
            double d = Math.sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy) + (z - cz) * (z - cz)) * zoom;
            Mesh m = d < 13 ? Mesh.HIGH : Mesh.LOW;
            float[][] store = m == Mesh.HIGH ? HIGH : LOW;
            if (store[i] == null) store[i] = new float[m.n * 6];
            float size = i == 22 ? 1 : .97f + (look(v, i) * 7 % 9) * .0085f + (i % 11 == 0 ? .03f : 0);
            m.skin(RIG, new Matrix4f(world).translate(x, y, z).rotateY(-p.face(i, pt)).scale(size), store[i], TMP);
            USED[i] = m;
        }
        for (int s = 0; s < 2; s++) {
            VertexConsumer c = b.getBuffer(RenderType.entityCutoutNoCull(Geo.tex("kit_" + (s == 0 ? v.homeKit : v.awayKit))));
            for (int i = s * 11 + 1; i < s * 11 + 11; i++) part(c, i, Mesh.KIT, -1, light);
            part(b.getBuffer(RenderType.entityCutoutNoCull(Geo.tex(s == 0 ? "kit_keeper_h" : "kit_keeper_a"))), s * 11, Mesh.KIT, -1, light);
            part(b.getBuffer(RenderType.entityCutoutNoCull(ARMS)), s * 11, Mesh.ARM, s == 0 ? 0xFFD7F04A : 0xFFFF7AB0, light);
            part(b.getBuffer(RenderType.entityCutoutNoCull(ARMS)), s * 11, Mesh.HAND, -1, light);
        }
        part(b.getBuffer(RenderType.entityCutoutNoCull(REF)), 22, Mesh.KIT, -1, light);
        for (int t = 0; t < 4; t++) for (int f = 0; f < 4; f++) {
            VertexConsumer c = null;
            for (int i = 0; i < 23; i++) {
                if (USED[i] == null || tone(v, i) != t || (look(v, i) & 3) != f) continue;
                if (c == null) c = b.getBuffer(RenderType.entityCutoutNoCull(SKIN[t][f]));
                part(c, i, Mesh.SKIN, -1, light);
                if (i % 11 != 0 || i == 22) { part(c, i, Mesh.ARM, -1, light); part(c, i, Mesh.HAND, -1, light); }
            }
        }
        VertexConsumer c = b.getBuffer(RenderType.entityCutoutNoCull(HAIR));
        for (int i = 0; i < 23; i++) { int l = look(v, i); if (l % 9 == 8) continue; int t = tone(v, i); part(c, i, l % 5 == 1 || t > 1 && l % 3 == 0 ? Mesh.HAIR2 : Mesh.HAIR, HAIRS[t > 1 ? 3 : v.team(Math.min(1, i / 11)).ordinal() == 10 ? 1 : l / 4 % 6], light); }
        c = b.getBuffer(RenderType.entityCutoutNoCull(BOOTS));
        for (int i = 0; i < 23; i++) part(c, i, Mesh.BOOT, i == 22 ? 0xFF303030 : BOOT[look(v, i) % 7], light);
        c = b.getBuffer(RenderType.entityCutoutNoCull(NUMBERS));
        for (int i = 0; i < 22; i++) if (USED[i] != null) {
            int n = Match.NUMS[i % 11];
            emit(c, USED[i], USED[i] == Mesh.HIGH ? HIGH[i] : LOW[i], Mesh.NUMBER, -1, light, (n % 8) / 8f, (n / 8) / 3f, 1 / 8f, 1 / 3f);
        }
    }

    private static void part(VertexConsumer c, int i, int part, int col, int light) {
        if (USED[i] != null) emit(c, USED[i], USED[i] == Mesh.HIGH ? HIGH[i] : LOW[i], part, col, light, 0, 0, 1, 1);
    }

    private static void emit(VertexConsumer c, Mesh m, float[] o, int part, int col, int light, float u0, float v0, float us, float vs) {
        float r = (col >> 16 & 255) / 255f, g = (col >> 8 & 255) / 255f, b = (col & 255) / 255f;
        float[] uv = m.uv;
        for (int q : m.quads[part]) {
            int k = q * 6;
            float nx = o[k + 3], ny = o[k + 4], nz = o[k + 5], l = 1 / (float) Math.sqrt(nx * nx + ny * ny + nz * nz + 1e-9f);
            c.vertex(o[k], o[k + 1], o[k + 2], r, g, b, 1, u0 + uv[q * 2] * us, v0 + uv[q * 2 + 1] * vs, OverlayTexture.NO_OVERLAY, light, nx * l, ny * l, nz * l);
        }
    }
}
