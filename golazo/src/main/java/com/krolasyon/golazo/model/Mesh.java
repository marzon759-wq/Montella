package com.krolasyon.golazo.model;

import org.joml.Matrix4f;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;

/** The footballer's skin, sculpted by tools/gen_player.py: triangles, each corner tied to as many as four bones. */
public final class Mesh {
    /** parts are drawn with their own texture */
    public static final int KIT = 0, SKIN = 1, BOOT = 2, ARM = 3, HAND = 4, NUMBER = 5, HAIR = 6, HAIRS = 6, PARTS = HAIR + HAIRS;

    public final int n;
    public final float[] pos, nor, uv, wt;
    /** soft shadow at every corner, 0 to 1 */
    public final float[] ao;
    private final int[] bone;
    public final int[][] tris = new int[PARTS][];
    private final int[] partOf;

    /** from a portrait to a dot on the far wing */
    public static final Mesh[] LOD = {load(0), load(1), load(2), load(3)};

    private static Mesh load(int i) {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Mesh.class.getResourceAsStream("/assets/golazo/mesh/player_" + i + ".bin"), 1 << 16))) { return new Mesh(in); }
        catch (IOException | NullPointerException e) { throw new IllegalStateException("GOLAZO: the footballer's mesh is missing", e); }
    }

    private Mesh(DataInputStream in) throws IOException {
        n = in.readInt(); int parts = in.readInt();
        if (parts != PARTS) throw new IOException("parts " + parts);
        pos = new float[n * 3]; nor = new float[n * 3]; uv = new float[n * 2]; wt = new float[n * 4]; ao = new float[n]; bone = new int[n * 4]; partOf = new int[n];
        for (int i = 0; i < n * 3; i++) pos[i] = in.readShort() / 16000f;
        for (int i = 0; i < n * 3; i++) nor[i] = in.readShort() / 32000f;
        for (int i = 0; i < n * 2; i++) uv[i] = in.readShort() / 15000f;
        for (int i = 0; i < n * 4; i++) bone[i] = in.readUnsignedByte() * 12;
        for (int i = 0; i < n; i++) {
            float s = 0;
            for (int k = 0; k < 4; k++) s += wt[i * 4 + k] = in.readUnsignedByte();
            for (int k = 0; k < 4; k++) wt[i * 4 + k] /= s;
        }
        for (int i = 0; i < n; i++) ao[i] = in.readUnsignedByte() / 255f;
        for (int p = 0; p < PARTS; p++) {
            tris[p] = new int[in.readInt() * 3];
            for (int i = 0; i < tris[p].length; i++) partOf[tris[p][i] = in.readUnsignedShort()] = p;
        }
    }

    /**
     * bend the skin to the skeleton; out gets x y z nx ny nz for every corner, turned by m.
     * hair: the one style to bend, the others are left out; gloves: how far hands stand off for a keeper
     */
    public void skin(Rig rig, Matrix4f m, float[] out, float[] tmp, int hair, float gloves) {
        for (int b = 0; b < Rig.N; b++) {
            Matrix4f s = rig.skin[b];
            int o = b * 12;
            for (int c = 0; c < 4; c++) {
                float x = c == 0 ? s.m00() : c == 1 ? s.m10() : c == 2 ? s.m20() : s.m30(), y = c == 0 ? s.m01() : c == 1 ? s.m11() : c == 2 ? s.m21() : s.m31(), z = c == 0 ? s.m02() : c == 1 ? s.m12() : c == 2 ? s.m22() : s.m32();
                float w = c == 3 ? 1 : 0;
                tmp[o + c] = m.m00() * x + m.m10() * y + m.m20() * z + m.m30() * w;
                tmp[o + 4 + c] = m.m01() * x + m.m11() * y + m.m21() * z + m.m31() * w;
                tmp[o + 8 + c] = m.m02() * x + m.m12() * y + m.m22() * z + m.m32() * w;
            }
        }
        for (int i = 0, k = 0; i < n; i++, k += 3) {
            int p = partOf[i];
            if (p >= HAIR && p != HAIR + hair) continue;
            float x = pos[k], y = pos[k + 1], z = pos[k + 2], a = nor[k], b = nor[k + 1], c = nor[k + 2];
            if (p == HAND && gloves > 0) { x += a * gloves; y += b * gloves; z += c * gloves; }
            float m0 = 0, m1 = 0, m2 = 0, m3 = 0, m4 = 0, m5 = 0, m6 = 0, m7 = 0, m8 = 0, m9 = 0, m10 = 0, m11 = 0;
            for (int j = i * 4, e = j + 4; j < e; j++) {
                float w = wt[j];
                if (w == 0) break; // heaviest first
                int o = bone[j];
                m0 += tmp[o] * w; m1 += tmp[o + 1] * w; m2 += tmp[o + 2] * w; m3 += tmp[o + 3] * w; m4 += tmp[o + 4] * w; m5 += tmp[o + 5] * w; m6 += tmp[o + 6] * w; m7 += tmp[o + 7] * w; m8 += tmp[o + 8] * w; m9 += tmp[o + 9] * w; m10 += tmp[o + 10] * w; m11 += tmp[o + 11] * w;
            }
            int o = k * 2;
            out[o] = m0 * x + m1 * y + m2 * z + m3; out[o + 1] = m4 * x + m5 * y + m6 * z + m7; out[o + 2] = m8 * x + m9 * y + m10 * z + m11;
            float nx = m0 * a + m1 * b + m2 * c, ny = m4 * a + m5 * b + m6 * c, nz = m8 * a + m9 * b + m10 * c, l = 1 / (float) Math.sqrt(nx * nx + ny * ny + nz * nz + 1e-9f);
            out[o + 3] = nx * l; out[o + 4] = ny * l; out[o + 5] = nz * l;
        }
    }
}
