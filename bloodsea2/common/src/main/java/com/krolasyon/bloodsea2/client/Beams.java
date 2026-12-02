package com.krolasyon.bloodsea2.client;

import com.krolasyon.bloodsea2.world.Regions;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * The lighthouse beams: once a lamp is lit, a long cone of warm light sweeps round from it over the sea, seen from
 * anywhere. When all four burn, they stop sweeping and bend, all of them, toward the Deep - and cross there.
 */
public final class Beams {
    private Beams() {}

    static float bend = 0f, bendO = 0f;

    public static void tick() {
        bendO = bend;
        bend += ((ClientState.cross ? 1f : 0f) - bend) * 0.01f;
    }

    public static float[] quads(Vec3 cam, float pt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != com.krolasyon.bloodsea2.game.SeaEvents.SEA || !ClientState.on) return null;
        java.util.List<float[]> out = new java.util.ArrayList<>();
        double t = (mc.level.getGameTime() + pt) / 20.0;
        float b = bendO + (bend - bendO) * pt;
        for (int i = 0; i < 4; i++) {
            if (ClientState.LAMPS[i] == null) continue;
            int[] l = ClientState.LAMPS[i];
            if ((ClientState.beams & (1 << i)) == 0) {
                // a dark lighthouse: only a dim red light at its top, seen through the fog, to steer by
                Vec3 o = new Vec3(l[0] + 0.5, l[1] + 0.5, l[2] + 0.5).subtract(cam);
                float r = (float) (1.2 + o.length() * 0.012);
                int at = out.size();
                glow(out, o, r, cam);
                for (int k = at; k < out.size(); k++) { float[] q = out.get(k); q[3] = 0.9f; q[4] = 0.15f; q[5] = 0.1f; q[6] *= 0.5f + 0.15f * (float) Math.sin(t * 2 + i); }
                continue;
            }
            Vec3 o = new Vec3(l[0] + 0.5, l[1] + 0.5, l[2] + 0.5);
            // sweeping, or bent toward the crossing
            double sweep = t * 0.55 + i * 1.7;
            Vec3 dirSweep = new Vec3(Math.cos(sweep), -0.04, Math.sin(sweep));
            Vec3 toDeep = new Vec3(Regions.DEEP_X - o.x, Regions.SEA + 30 - o.y, Regions.DEEP_Z - o.z).normalize();
            Vec3 dir = dirSweep.scale(1 - b).add(toDeep.scale(b)).normalize();
            double len = b > 0.5 ? new Vec3(Regions.DEEP_X - o.x, 0, Regions.DEEP_Z - o.z).length() * 1.02 : 260;
            cone(out, o.subtract(cam), dir, len, 0.6, 11, cam, o);
            // the lamp itself: a hot glow
            glow(out, o.subtract(cam), 2.2f, cam);
        }
        // where they cross: a column of light standing on the sea
        if (b > 0.7) {
            Vec3 c = new Vec3(Regions.DEEP_X, Regions.SEA + 30, Regions.DEEP_Z).subtract(cam);
            glow(out, c, 14f * b, cam);
        }
        float[] d = new float[out.size() * 7];
        int k = 0;
        for (float[] v : out) { System.arraycopy(v, 0, d, k, 7); k += 7; }
        return d;
    }

    /** a cone from p along dir: soft at the edges (several shells), fading with length */
    static void cone(java.util.List<float[]> out, Vec3 p, Vec3 dir, double len, double r0, double r1, Vec3 cam, Vec3 world) {
        Vec3 side = dir.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1e-4) side = new Vec3(1, 0, 0);
        side = side.normalize();
        Vec3 up = side.cross(dir).normalize();
        int seg = 10, rings = 6;
        for (int shell = 0; shell < 2; shell++) {
            double sr = shell == 0 ? 1.0 : 0.45;
            float a0 = shell == 0 ? 0.10f : 0.16f;
            for (int s = 0; s < rings; s++) {
                double t0 = (double) s / rings, t1 = (double) (s + 1) / rings;
                Vec3 c0 = p.add(dir.scale(len * t0)), c1 = p.add(dir.scale(len * t1));
                double ra = (r0 + (r1 - r0) * t0) * sr, rb = (r0 + (r1 - r0) * t1) * sr;
                float fa = a0 * (float) (1 - t0 * 0.85), fb = a0 * (float) (1 - t1 * 0.85);
                for (int k = 0; k < seg; k++) {
                    double a = Math.PI * 2 * k / seg, a2 = Math.PI * 2 * (k + 1) / seg;
                    Vec3 e0 = side.scale(Math.cos(a)).add(up.scale(Math.sin(a))), e1 = side.scale(Math.cos(a2)).add(up.scale(Math.sin(a2)));
                    out.add(v(c0.add(e0.scale(ra)), fa));
                    out.add(v(c0.add(e1.scale(ra)), fa));
                    out.add(v(c1.add(e1.scale(rb)), fb));
                    out.add(v(c1.add(e0.scale(rb)), fb));
                }
            }
        }
    }

    /** a camera-facing disc of light */
    static void glow(java.util.List<float[]> out, Vec3 c, float r, Vec3 cam) {
        Vec3 f = c.normalize();
        Vec3 right = new Vec3(-f.z, 0, f.x);
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        right = right.normalize();
        Vec3 up = right.cross(f).normalize();
        for (int k = 0; k < 16; k++) {
            double a0 = Math.PI * 2 * k / 16, a1 = Math.PI * 2 * (k + 1) / 16;
            out.add(v(c, 0.55f));
            out.add(v(c.add(right.scale(Math.cos(a0) * r)).add(up.scale(Math.sin(a0) * r)), 0f));
            out.add(v(c.add(right.scale(Math.cos(a1) * r)).add(up.scale(Math.sin(a1) * r)), 0f));
            out.add(v(c, 0.55f));
        }
    }

    static float[] v(Vec3 p, float a) { return new float[]{(float) p.x, (float) p.y, (float) p.z, 1f, 0.86f, 0.55f, a}; }
}
