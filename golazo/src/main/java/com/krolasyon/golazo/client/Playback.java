package com.krolasyon.golazo.client;

import com.krolasyon.golazo.model.Body;
import com.krolasyon.golazo.sim.Act;
import com.krolasyon.golazo.world.BallEntity;
import com.krolasyon.golazo.world.Snapshot;
import org.joml.Quaternionf;

/** A run of snapshots being shown: bodies that move with them and the ball's turning. One for live play, one for replays. */
final class Playback {
    Snapshot a, b;
    final Body[] body = new Body[23];
    final Quaternionf rot = new Quaternionf(), rot0 = new Quaternionf();
    /** the referee, who exists only here */
    float rx = -6, rz = 8, rx0 = -6, rz0 = 8, rf, rf0;
    private float rvx, rvz;
    static final int REF = 22;

    Playback() { for (int i = 0; i < 23; i++) body[i] = new Body(i * 7 + 3); }

    void clear() { a = b = null; for (Body x : body) x.reset(); }

    void step(Snapshot n) {
        a = b == null ? n : b; b = n;
        for (int i = 0; i < 22; i++) {
            double vx = (b.x[i] - a.x[i]) * 20, vz = (b.z[i] - a.z[i]) * 20;
            if (vx * vx + vz * vz > 200) { a.x[i] = b.x[i]; a.z[i] = b.z[i]; a.face[i] = b.face[i]; vx = vz = 0; body[i].reset(); }
            body[i].tick(vx, vz, b.face[i], Act.ALL[b.act[i]], b.bx - b.x[i], b.by, b.bz - b.z[i], b.actT[i], i % 11 == 0, (b.flags[i] & Snapshot.HOLD) != 0, (b.flags[i] & Snapshot.THROWER) != 0, (b.flags[i] & Snapshot.TOUCH) != 0);
        }
        double dx = b.bx - a.bx, dy = b.by - a.by, dz = b.bz - a.bz;
        if (dx * dx + dy * dy + dz * dz > 25) { a.bx = b.bx; a.by = b.by; a.bz = b.bz; }
        rot0.set(rot);
        float w = (float) Math.sqrt(b.wx * b.wx + b.wy * b.wy + b.wz * b.wz);
        boolean held = b.owner >= 0 && (b.flags[b.owner] & Snapshot.HOLD) != 0;
        // spin seen at 20 frames a second would seem to run backwards, so very fast spin is shown slower
        if (w > .05f && !held) rot.premul(new Quaternionf().rotateAxis(Math.min(1.25f, w / 20), b.wx / w, b.wy / w, b.wz / w)).normalize();
        rx0 = rx; rz0 = rz; rf0 = rf;
        float tx = b.bx * .86f - Math.signum(b.bx) * 3 - 5, tz = b.bz * .7f + 9, ddx = tx - rx, ddz = tz - rz, d = (float) Math.hypot(ddx, ddz);
        float v = d < 1.5f ? 0 : Math.min(6.5f, d * .6f);
        rvx += ((d < .01f ? 0 : ddx / d * v) - rvx) * .12f; rvz += ((d < .01f ? 0 : ddz / d * v) - rvz) * .12f;
        if (d > 45) { rx = rx0 = tx; rz = rz0 = tz; rvx = rvz = 0; }
        rx += rvx / 20; rz += rvz / 20;
        float want = Math.hypot(rvx, rvz) > 2.5 ? (float) Math.atan2(rvz, rvx) : (float) Math.atan2(b.bz - rz, b.bx - rx);
        rf += angle(want - rf) * .2f;
        body[REF].tick(rvx, rvz, rf, Act.NONE, b.bx - rx, b.by, b.bz - rz, 0, false, false, false, false);
    }

    static float angle(float d) { while (d > Math.PI) d -= Math.PI * 2; while (d < -Math.PI) d += Math.PI * 2; return d; }
    static float lerp(float a, float b, float t) { return a + (b - a) * t; }
    float x(int i, float t) { return i == REF ? lerp(rx0, rx, t) : lerp(a.x[i], b.x[i], t); }
    float y(int i, float t) { return i == REF ? 0 : lerp(a.y[i], b.y[i], t); }
    float z(int i, float t) { return i == REF ? lerp(rz0, rz, t) : lerp(a.z[i], b.z[i], t); }
    float face(int i, float t) { return i == REF ? rf0 + angle(rf - rf0) * t : a.face[i] + angle(b.face[i] - a.face[i]) * t; }
    float bx(float t) { return lerp(a.bx, b.bx, t); }
    float by(float t) { return lerp(a.by, b.by, t); }
    float bz(float t) { return lerp(a.bz, b.bz, t); }
}
