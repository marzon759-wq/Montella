package com.krolasyon.golazo.model;

import org.joml.Matrix4f;

/** Skeleton of a footballer, 1.80 m tall. +x is forward, +y up, +z to the right. */
public final class Rig {
    public static final int HIPS = 0, SPINE = 1, CHEST = 2, NECK = 3, HEAD = 4, UARM_R = 5, FARM_R = 6, HAND_R = 7, UARM_L = 8, FARM_L = 9, HAND_L = 10,
            THIGH_R = 11, SHIN_R = 12, FOOT_R = 13, THIGH_L = 14, SHIN_L = 15, FOOT_L = 16, N = 17;
    static final int[] PARENT = {-1, 0, 1, 2, 3, 2, 5, 6, 2, 8, 9, 0, 11, 12, 0, 14, 15};
    static final float[][] REST = {
            {0, .97f, 0}, {0, 1.08f, 0}, {0, 1.26f, 0}, {-.012f, 1.50f, 0}, {-.005f, 1.585f, 0},
            {-.01f, 1.435f, .178f}, {-.01f, 1.155f, .205f}, {.0f, .905f, .215f}, {-.01f, 1.435f, -.178f}, {-.01f, 1.155f, -.205f}, {.0f, .905f, -.215f},
            {0, .93f, .092f}, {.005f, .505f, .098f}, {-.012f, .085f, .1f}, {0, .93f, -.092f}, {.005f, .505f, -.098f}, {-.012f, .085f, -.1f}};

    public final Matrix4f[] world = new Matrix4f[N], skin = new Matrix4f[N];

    public Rig() { for (int i = 0; i < N; i++) { world[i] = new Matrix4f(); skin[i] = new Matrix4f(); } }

    /** the way back from the pose the mesh was sculpted in: arms 50 degrees out, legs 7 */
    private static final Matrix4f[] BIND = new Matrix4f[N];
    static {
        for (int i = 0; i < N; i++) BIND[i] = new Matrix4f();
        Pose p = new Pose(); p.v[Pose.OR] = p.v[Pose.OL] = (float) Math.toRadians(50); p.v[Pose.SR] = p.v[Pose.SL] = (float) Math.toRadians(7);
        Rig r = new Rig(); r.build(p, 0);
        for (int i = 0; i < N; i++) { BIND[i] = new Matrix4f(r.world[i]).invert(); }
    }
    /** how heavily built: 1 as sculpted, more is broader round every bone */
    public float thick = 1;
    private final Matrix4f t0 = new Matrix4f(), t1 = new Matrix4f();
    private void fatten(int b) { // broader across the bone, no longer along it
        t0.scaling(thick, 1, thick); world[b].mul(t0, skin[b]).mul(BIND[b]);
    }

    /** pose the skeleton; the root is lifted so that the lower foot stands on the ground as far as pose.ground says */
    public void pose(Pose p) {
        float up = 0;
        build(p, 0);
        float g = p.v[Pose.G];
        if (g > .001f) {
            float low = Math.min(sole(FOOT_R), sole(FOOT_L));
            up = -low * g;
            build(p, up);
        }
        if (p.ik[0] > .001f || p.ik[5] > .001f) reach(p, up);
    }

    static final float THIGH = .425f, SHIN = .42f;
    private final Matrix4f inv = new Matrix4f();
    private final org.joml.Vector3f d = new org.joml.Vector3f();
    /** bend the legs so that the ankles come to where they were asked to be */
    private void reach(Pose p, float up) {
        // come down as far as the feet on the grass need
        for (int l = 0; l < 2; l++) {
            int k = l * 5; float w = p.ik[k];
            if (w < .001f || p.ik[k + 2] > .14f) continue;
            Matrix4f h = world[l == 0 ? THIGH_R : THIGH_L];
            float x = p.ik[k + 1] - h.m30(), z = p.ik[k + 3] - h.m32(), top = p.ik[k + 2] + (float) Math.sqrt(Math.max(.2f, .835f * .835f - x * x - z * z));
            if (h.m31() > top) up -= Math.min(.2f, h.m31() - top) * w;
        }
        build(p, up);
        world[HIPS].invert(inv);
        for (int l = 0; l < 2; l++) {
            int k = l * 5; float w = p.ik[k];
            if (w < .001f) continue;
            float[] r = REST[l == 0 ? THIGH_R : THIGH_L], h = REST[HIPS];
            inv.transformPosition(d.set(p.ik[k + 1], p.ik[k + 2], p.ik[k + 3])).sub(r[0] - h[0], r[1] - h[1], r[2] - h[2]);
            leg(p.v, l == 1, d.x, d.y, d.z, p.ik[k + 4], w);
        }
        build(p, up);
    }

    /** thigh, knee and ankle that put the ankle at x y z from the hip joint; pitch: slope of the sole against the pelvis' level */
    static void leg(float[] v, boolean left, float x, float y, float z, float pitch, float w) {
        int o = left ? Pose.HL : Pose.HR;
        float yaw = left ? v[Pose.WL] : -v[Pose.WR], c = (float) Math.cos(yaw), s = (float) Math.sin(yaw);
        float lx = x * c - z * s, lz = x * s + z * c, ro = (float) Math.sqrt(y * y + lz * lz), D = (float) Math.sqrt(ro * ro + lx * lx);
        D = Math.max(.22f, Math.min(THIGH + SHIN - .003f, D));
        float out = (float) Math.atan2(left ? -lz : lz, Math.max(.05f, -y));
        float in = (float) Math.acos((THIGH * THIGH + D * D - SHIN * SHIN) / (2 * THIGH * D)), knee = (float) (Math.PI - Math.acos(Math.max(-1, Math.min(1, (THIGH * THIGH + SHIN * SHIN - D * D) / (2 * THIGH * SHIN)))));
        float hip = (float) Math.atan2(lx, y > 0 ? .02f : ro) + in, foot = pitch + v[Pose.PIT] - hip + knee;
        foot = Math.max(-.95f, Math.min(.62f, foot));
        v[o] += (hip - v[o]) * w; v[o + 1] += (out - v[o + 1]) * w; v[o + 3] += (knee - v[o + 3]) * w; v[o + 4] += (foot - v[o + 4]) * w;
    }

    private static final float[][] SOLE = {{-.075f, -.085f, 0}, {.13f, -.085f, 0}, {.19f, -.07f, 0}};
    private float sole(int b) {
        float m = 9; Matrix4f w = world[b];
        for (float[] s : SOLE) m = Math.min(m, w.m01() * s[0] + w.m11() * s[1] + w.m21() * s[2] + w.m31());
        return m;
    }

    private void build(Pose p, float up) {
        float[] v = p.v;
        for (int b = 0; b < N; b++) {
            Matrix4f w = world[b];
            float[] r = REST[b];
            if (b == 0) w.translation(r[0] + v[Pose.PX], r[1] + v[Pose.PY] + up, r[2] + v[Pose.PZ]);
            else { float[] q = REST[PARENT[b]]; world[PARENT[b]].translate(r[0] - q[0], r[1] - q[1], r[2] - q[2], w); }
            w.rotateY(p.yaw(b)).rotateX(p.out(b)).rotateZ(p.bend(b));
            w.mul(BIND[b], skin[b]);
            if (thick != 1 && b != HEAD && b != FOOT_R && b != FOOT_L && b != HAND_R && b != HAND_L) fatten(b);
        }
    }
}
