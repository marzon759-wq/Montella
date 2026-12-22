package com.krolasyon.palethorn.rig;

import org.joml.Vector3f;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.GZIPInputStream;

/** The sculpted body: a skeleton and one skinned mesh per level of detail, as written by tools/build.py. */
public final class MeshData {
    public final String[] bones;
    public final int[] parent;
    public final Vector3f[] pivot;
    public final Lod[] lods;

    public static final class Lod {
        public int verts, quads;
        public float[] pos, nor, uv;
        public float[] gloss;
        /** four bones and four weights for every vertex */
        public byte[] bone;
        public float[] weight;
        public int[] quad;
    }

    private MeshData(String[] bones, int[] parent, Vector3f[] pivot, Lod[] lods) {
        this.bones = bones;
        this.parent = parent;
        this.pivot = pivot;
        this.lods = lods;
    }

    public static MeshData read(InputStream raw) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(raw), 1 << 16))) {
            if (in.readInt() != 0x50544831) throw new IOException("not a palethorn mesh");
            int n = in.readInt();
            String[] names = new String[n];
            int[] parent = new int[n];
            Vector3f[] pivot = new Vector3f[n];
            for (int i = 0; i < n; i++) {
                byte[] b = new byte[in.readUnsignedByte()];
                in.readFully(b);
                names[i] = new String(b, java.nio.charset.StandardCharsets.US_ASCII);
                parent[i] = in.readInt();
                pivot[i] = new Vector3f(in.readFloat(), in.readFloat(), in.readFloat());
            }
            Lod[] lods = new Lod[in.readInt()];
            for (int l = 0; l < lods.length; l++) {
                Lod o = lods[l] = new Lod();
                o.verts = in.readInt();
                o.quads = in.readInt();
                o.pos = floats(in, o.verts * 3);
                o.nor = floats(in, o.verts * 3);
                o.uv = floats(in, o.verts * 2);
                o.gloss = bytes(in, o.verts);
                o.bone = new byte[o.verts * 4];
                in.readFully(o.bone);
                o.weight = bytes(in, o.verts * 4);
                o.quad = new int[o.quads * 4];
                for (int i = 0; i < o.quad.length; i++) o.quad[i] = in.readInt();
            }
            return new MeshData(names, parent, pivot, lods);
        }
    }

    private static float[] floats(DataInputStream in, int n) throws IOException {
        float[] a = new float[n];
        for (int i = 0; i < n; i++) a[i] = in.readFloat();
        return a;
    }

    private static float[] bytes(DataInputStream in, int n) throws IOException {
        float[] a = new float[n];
        for (int i = 0; i < n; i++) a[i] = in.readUnsignedByte() / 255f;
        return a;
    }

    public int bone(String name) {
        for (int i = 0; i < bones.length; i++) if (bones[i].equals(name)) return i;
        throw new IllegalArgumentException(name);
    }
}
