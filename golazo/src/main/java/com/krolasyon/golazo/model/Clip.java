package com.krolasyon.golazo.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A movement written as keyframes: "tick: joint=degrees ... | tick: ...". Joints a clip never names stay with whatever
 * the body was doing; px py pz are in centimetres and g (how firmly the feet are kept on the ground) in percent.
 */
public final class Clip {
    final float[][] time = new float[Pose.N][], val = new float[Pose.N][];
    final float in, out, len;

    Clip(float len, float in, float out, String src) {
        this.len = len; this.in = in; this.out = out;
        List<List<float[]>> k = new ArrayList<>();
        for (int i = 0; i < Pose.N; i++) k.add(new ArrayList<>());
        for (String key : src.split("\\|")) {
            String[] h = key.trim().split(":");
            float t = Float.parseFloat(h[0].trim());
            for (String s : h[1].trim().split("\\s+")) {
                String[] e = s.split("=");
                Integer ix = Pose.IX.get(e[0]);
                if (ix == null) throw new IllegalArgumentException(e[0]);
                float v = Float.parseFloat(e[1]);
                k.get(ix).add(new float[]{t, ix <= Pose.PZ || ix == Pose.G ? v / 100 : (float) Math.toRadians(v)});
            }
        }
        for (int i = 0; i < Pose.N; i++) {
            int n = k.get(i).size();
            if (n == 0) continue;
            time[i] = new float[n]; val[i] = new float[n];
            for (int j = 0; j < n; j++) { time[i][j] = k.get(i).get(j)[0]; val[i][j] = k.get(i).get(j)[1]; }
        }
    }

    private float at(int c, float t) {
        float[] ts = time[c], vs = val[c];
        int n = ts.length;
        if (t <= ts[0]) return vs[0];
        if (t >= ts[n - 1]) return vs[n - 1];
        int i = 0;
        while (t > ts[i + 1]) i++;
        float h = ts[i + 1] - ts[i], u = (t - ts[i]) / h;
        // smooth through the keys, but never past a turning point
        float m0 = i == 0 ? 0 : tan(ts, vs, i), m1 = i + 2 >= n ? 0 : tan(ts, vs, i + 1);
        float u2 = u * u, u3 = u2 * u;
        return (2 * u3 - 3 * u2 + 1) * vs[i] + (u3 - 2 * u2 + u) * h * m0 + (-2 * u3 + 3 * u2) * vs[i + 1] + (u3 - u2) * h * m1;
    }

    private static float tan(float[] t, float[] v, int i) {
        float a = (v[i] - v[i - 1]) / (t[i] - t[i - 1]), b = (v[i + 1] - v[i]) / (t[i + 1] - t[i]);
        return a * b <= 0 ? 0 : 2 * a * b / (a + b);
    }

    void apply(Pose p, float t, boolean mirror) {
        float w = Math.min(1, out <= 0 ? 1 : (len - t) / out); // the way in is smoothed by the body itself
        if (w <= 0) return;
        w = w * w * (3 - 2 * w);
        for (int i = 0; i < Pose.N; i++) {
            if (time[i] == null) {
                if (time[Pose.HR] != null && (i == Pose.G || i == Pose.PY)) p.v[i] += ((i == Pose.G ? 1 : 0) - p.v[i]) * w; // legs written by hand stand on the grass
                continue;
            }
            float v = at(i, t);
            int j = i;
            if (mirror) { j = Pose.mirror(i); if (j < 0) { j = -j - 1; v = -v; } }
            p.v[j] += (v - p.v[j]) * w;
        }
    }
}
