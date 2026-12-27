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

    /** pose the skeleton; the root is lifted so that the lower foot stands on the ground as far as pose.ground says */
    public void pose(Pose p) {
        build(p, 0);
        float g = p.v[Pose.G];
        if (g > .001f) {
            float low = Math.min(sole(FOOT_R), sole(FOOT_L));
            build(p, -low * g);
        }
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
            w.translate(-r[0], -r[1], -r[2], skin[b]);
        }
    }
}
