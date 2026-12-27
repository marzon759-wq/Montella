package com.krolasyon.golazo.client;

import com.krolasyon.golazo.model.Mesh;
import com.krolasyon.golazo.model.Pose;
import com.krolasyon.golazo.model.Rig;
import com.krolasyon.golazo.sim.Act;
import com.krolasyon.golazo.sim.Match;
import com.krolasyon.golazo.world.Snapshot;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Poses the 22 players and the referee, bends their skins and sends them to the card, sorted by picture. */
final class FootballerDraw {
    private static final Rig RIG = new Rig();
    private static final Pose POSE = new Pose();
    private static final float[] TMP = new float[Rig.N * 12];
    private static final float[][] OUT = new float[23][];
    private static final Mesh[] USED = new Mesh[23];
    private static final ResourceLocation[][] SKIN = new ResourceLocation[4][6];
    private static final ResourceLocation HAIR = Geo.tex("hair"), BOOTS = Geo.tex("boots"), ARMS = Geo.tex("keeper_arms"), NUMBERS = Geo.tex("numbers"), REF = Geo.tex("kit_referee");
    private static final int[] HAIRS = {0xFF4A3524, 0xFF2A201A, 0xFF8A6038, 0xFF1C1714, 0xFFC8A060, 0xFF5A3A26, 0xFF7A3A1E};
    private static final int[] BOOT = {0xFFF4F4F4, 0xFFFF5A2A, 0xFF35E0FF, 0xFFD8FF3A, 0xFFFF4FA0, 0xFFFFD23A, 0xFF6A6A74};
    private static final int[] FAIR = {0, 1, 0, 2, 1, 4, 0, 1}, DARK = {0, 3, 2, 5, 0, 2, 0, 5};
    static { for (int t = 0; t < 4; t++) for (int f = 0; f < 6; f++) SKIN[t][f] = Geo.tex("skin_" + t + "_" + f); }

    private FootballerDraw() {}

    /** everyone keeps their own looks: they come from the side and the shirt */
    private static int look(PitchView v, int i) {
        if (i == Playback.REF) return 1234;
        int h = v.team(i / 11).ordinal() * 7919 + i % 11 * 104729 + 17; h ^= h >>> 7; h *= 0x5bd1e995; h ^= h >>> 15;
        return h & 0xFFFFFF;
    }
    private static int tone(PitchView v, int i) { return i == Playback.REF ? 1 : v.team(i / 11).tones.charAt((i % 11 * 5 + 1) % 6) - '0'; }
    private static int face(int l) { return l % 6; }
    /** -1: shaved */
    private static int hair(int l, int tone) { int q = l / 6 % 11; return q > 7 ? tone > 1 || q == 8 ? q == 8 ? -1 : 0 : q - 9 : (tone > 1 ? DARK : FAIR)[q]; }
    private static int hairColour(PitchView v, int i, int l, int tone) {
        if (tone > 1) return l / 66 % 9 == 0 ? 0xFFD8B060 : 0xFF241C18;
        if (i < 22) switch (v.team(i / 11)) { case JAPAN, KOREA -> { return 0xFF1E1A18; } case TURKIYE, MEXICO, EGYPT, MOROCCO -> { return HAIRS[l / 66 % 2 * 3]; } default -> { } }
        return HAIRS[l / 66 % (tone == 0 ? 7 : 4)];
    }

    static void draw(PitchView v, Playback p, float pt, Matrix4f world, MultiBufferSource b, int light, float cx, float cy, float cz, float zoom) {
        Frustum seen = Minecraft.getInstance().levelRenderer.getFrustum(); Vec3 at = v.pitch.position();
        for (int i = 0; i < 23; i++) {
            USED[i] = null;
            if (i < 22 && (p.b.flags[i] & Snapshot.OFF) != 0) continue;
            float x = p.x(i, pt), y = p.y(i, pt), z = p.z(i, pt);
            if (seen != null && !seen.isVisible(new AABB(at.x + x - 1.6, at.y - .5, at.z + z - 1.6, at.x + x + 1.6, at.y + y + 3, at.z + z + 1.6))) continue;
            Act a = i == 22 ? Act.NONE : Act.ALL[p.b.act[i]];
            float t = i == 22 ? 0 : p.a.act[i] == p.b.act[i] && p.b.actT[i] >= p.a.actT[i] ? p.a.actT[i] + (p.b.actT[i] - p.a.actT[i]) * pt : Math.max(0, p.b.actT[i] - 1 + pt);
            p.body[i].pose(POSE, pt, t, i == 22 ? 0 : p.b.dive[i], i == 22 ? 0 : p.b.diveY[i]);
            int l = look(v, i); boolean gk = i < 22 && i % 11 == 0;
            // tall and lean, short and broad, and everything between
            float size = i == 22 ? 1 : .955f + (l / 7 % 100) * .00095f + (gk ? .035f : i % 11 == 2 || i % 11 == 3 ? .02f : 0);
            RIG.thick = i == 22 ? 1.03f : .955f + (l / 700 % 100) * .0012f + (i % 11 == 2 || i % 11 == 3 ? .02f : 0);
            RIG.pose(POSE);
            double d = Math.sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy) + (z - cz) * (z - cz)) * zoom;
            Mesh m = Mesh.LOD[d < 6.5 ? 0 : d < 13 ? 1 : d < 30 ? 2 : 3];
            if (OUT[i] == null || OUT[i].length < m.n * 6) OUT[i] = new float[m.n * 6];
            m.skin(RIG, new Matrix4f(world).translate(x, y, z).rotateY(-p.face(i, pt)).scale(size), OUT[i], TMP, hair(l, tone(v, i)), gk ? .007f : 0);
            USED[i] = m;
        }
        for (int s = 0; s < 2; s++) {
            VertexConsumer c = b.getBuffer(Cards.of(Geo.tex("kit_" + (s == 0 ? v.homeKit : v.awayKit))));
            for (int i = s * 11 + 1; i < s * 11 + 11; i++) part(c, i, Mesh.KIT, -1, light);
            part(b.getBuffer(Cards.of(Geo.tex(s == 0 ? "kit_keeper_h" : "kit_keeper_a"))), s * 11, Mesh.KIT, -1, light);
            c = b.getBuffer(Cards.of(ARMS));
            part(c, s * 11, Mesh.ARM, s == 0 ? 0xFFC9F03A : 0xFFFF7AB0, light); part(c, s * 11, Mesh.HAND, s == 0 ? 0xFFFFFFFF : 0xFFFFE070, light);
        }
        part(b.getBuffer(Cards.of(REF)), 22, Mesh.KIT, -1, light);
        for (int t = 0; t < 4; t++) for (int f = 0; f < 6; f++) {
            VertexConsumer c = null;
            for (int i = 0; i < 23; i++) {
                if (USED[i] == null || tone(v, i) != t || face(look(v, i)) != f) continue;
                if (c == null) c = b.getBuffer(Cards.of(SKIN[t][f]));
                part(c, i, Mesh.SKIN, -1, light);
                if (i % 11 != 0 || i == 22) { part(c, i, Mesh.ARM, -1, light); part(c, i, Mesh.HAND, -1, light); }
            }
        }
        VertexConsumer c = b.getBuffer(Cards.of(HAIR));
        for (int i = 0; i < 23; i++) { int l = look(v, i), t = tone(v, i), h = hair(l, t); if (h >= 0) part(c, i, Mesh.HAIR + h, hairColour(v, i, l, t), light); }
        c = b.getBuffer(Cards.of(BOOTS));
        for (int i = 0; i < 23; i++) part(c, i, Mesh.BOOT, i == 22 ? 0xFF303030 : BOOT[look(v, i) / 11 % 7], light);
        c = b.getBuffer(Cards.of(NUMBERS));
        for (int i = 0; i < 22; i++) if (USED[i] != null) {
            int n = Match.NUMS[i % 11];
            emit(c, USED[i], OUT[i], Mesh.NUMBER, -1, light, (n % 8) / 8f, (n / 8) / 3f, 1 / 8f, 1 / 3f);
        }
    }

    private static void part(VertexConsumer c, int i, int part, int col, int light) {
        if (USED[i] != null) emit(c, USED[i], OUT[i], part, col, light, 0, 0, 1, 1);
    }

    private static void emit(VertexConsumer c, Mesh m, float[] o, int part, int col, int light, float u0, float v0, float us, float vs) {
        float r = (col >> 16 & 255) / 255f, g = (col >> 8 & 255) / 255f, b = (col & 255) / 255f;
        float[] uv = m.uv;
        for (int q : m.tris[part]) {
            int k = q * 6; float s = m.ao[q];
            c.vertex(o[k], o[k + 1], o[k + 2], r * s, g * s, b * s, 1, u0 + uv[q * 2] * us, v0 + uv[q * 2 + 1] * vs, OverlayTexture.NO_OVERLAY, light, o[k + 3], o[k + 4], o[k + 5]);
        }
    }
}
