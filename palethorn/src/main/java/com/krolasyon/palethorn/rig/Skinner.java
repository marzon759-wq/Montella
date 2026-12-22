package com.krolasyon.palethorn.rig;

/** Bends the mesh to the pose, on the CPU. */
public final class Skinner {
    private Skinner() {}

    public static void skin(MeshData.Lod m, float[] mat, float[] pos, float[] nor) {
        float[] sp = m.pos, sn = m.nor, w = m.weight;
        byte[] bn = m.bone;
        for (int v = 0, i = 0, j = 0; v < m.verts; v++, i += 3, j += 4) {
            float a0 = 0, a1 = 0, a2 = 0, a3 = 0, b0 = 0, b1 = 0, b2 = 0, b3 = 0, c0 = 0, c1 = 0, c2 = 0, c3 = 0;
            for (int k = 0; k < 4; k++) {
                float f = w[j + k];
                if (f == 0) break;
                int o = (bn[j + k] & 255) * 12;
                a0 += mat[o] * f; a1 += mat[o + 1] * f; a2 += mat[o + 2] * f; a3 += mat[o + 3] * f;
                b0 += mat[o + 4] * f; b1 += mat[o + 5] * f; b2 += mat[o + 6] * f; b3 += mat[o + 7] * f;
                c0 += mat[o + 8] * f; c1 += mat[o + 9] * f; c2 += mat[o + 10] * f; c3 += mat[o + 11] * f;
            }
            float x = sp[i], y = sp[i + 1], z = sp[i + 2], nx = sn[i], ny = sn[i + 1], nz = sn[i + 2];
            pos[i] = a0 * x + a1 * y + a2 * z + a3;
            pos[i + 1] = b0 * x + b1 * y + b2 * z + b3;
            pos[i + 2] = c0 * x + c1 * y + c2 * z + c3;
            float X = a0 * nx + a1 * ny + a2 * nz, Y = b0 * nx + b1 * ny + b2 * nz, Z = c0 * nx + c1 * ny + c2 * nz;
            float l = X * X + Y * Y + Z * Z;
            l = l > 1e-9f ? 1 / (float) Math.sqrt(l) : 1;
            nor[i] = X * l;
            nor[i + 1] = Y * l;
            nor[i + 2] = Z * l;
        }
    }
}
