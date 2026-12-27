package com.krolasyon.golazo.model;

import com.krolasyon.golazo.sim.Act;

/**
 * One footballer's body over time: turns where they are, how they move and what they are doing into a pose.
 * tick() once a game tick, then pose() as often as frames are drawn.
 */
public final class Body {
    private static final float TAU = (float) (Math.PI * 2);
    // thigh, knee and ankle through one stride: strike, stance, push off, swing
    private static final float[][] WALK = {{25, 18, 4, -12, -14, 8, 26, 29}, {4, 17, 9, 9, 38, 60, 34, 5}, {4, 2, 8, 4, -18, -4, 4, 8}};
    private static final float[][] JOG = {{30, 16, -4, -22, -14, 12, 36, 39}, {14, 34, 27, 16, 58, 94, 74, 30}, {6, 18, 12, -22, -26, -8, 4, 8}};
    private static final float[][] RUN = {{34, 10, -16, -32, -16, 28, 66, 58}, {20, 32, 24, 16, 84, 126, 100, 44}, {4, 18, 10, -32, -34, -10, 2, 4}};

    private float phase, phase0, speed, speed0, lean, lean0, side, side0, rel, rel0, idle;
    private double lvx, lvz;
    private Act act = Act.NONE;
    private boolean mirror;
    public final int seed;
    private float ready, ready0, hold, hold0, up, up0, look, look0, nod, nod0;

    public Body(int seed) { this.seed = seed; phase = phase0 = seed * 1.7f; idle = seed * 13; }

    public void reset() { speed = speed0 = lean = lean0 = side = side0 = rel = rel0 = 0; lvx = lvz = 0; act = Act.NONE; }

    /**
     * vx, vz: metres a second; face: radians; ballX, ballZ, ballY: the ball seen from the player (world axes);
     * keeper: crouches when the ball is near; holding: ball in the hands; thrower: held over the head
     */
    public void tick(double vx, double vz, double face, Act a, double ballX, double ballY, double ballZ, boolean keeper, boolean holding, boolean thrower) {
        phase0 = phase; speed0 = speed; lean0 = lean; side0 = side; rel0 = rel; ready0 = ready; hold0 = hold; up0 = up; look0 = look; nod0 = nod;
        idle++;
        double cos = Math.cos(face), sin = Math.sin(face);
        double f = vx * cos + vz * sin, s = -vx * sin + vz * cos, sp = Math.hypot(vx, vz);
        speed += (sp - speed) * .5f;
        double ax = (vx - lvx) * 20, az = (vz - lvz) * 20;
        lvx = vx; lvz = vz;
        lean += (clamp((float) (ax * cos + az * sin) * .035f, -.3f, .3f) - lean) * .3f;
        side += (clamp((float) (-ax * sin + az * cos) * .04f, -.38f, .38f) - side) * .3f;
        float ang = sp < .4 ? 0 : (float) Math.atan2(s, f);
        boolean back = Math.abs(ang) > 1.9f;
        if (back) ang = ang > 0 ? ang - (float) Math.PI : ang + (float) Math.PI;
        rel += (clamp(ang, -1.5f, 1.5f) - rel) * .35f;
        float cyc = 1.05f + .37f * (float) sp;
        phase += (back ? -1 : 1) * (float) (sp / 20 / cyc) * TAU;
        double bd = Math.hypot(ballX, ballZ);
        float la = wrap((float) (Math.atan2(ballZ, ballX) - face));
        look += (clamp(la, -1.15f, 1.15f) * (Math.abs(la) > 2.4f ? .3f : 1) - look) * .3f;
        nod += (clamp(bd < 4 ? (float) (.55 - bd * .12 - ballY * .2) : 0, -.35f, .6f) - nod) * .3f;
        ready += ((keeper && !holding && a == Act.NONE && bd < 32 && sp < 4.5 ? 1 : 0) - ready) * .2f;
        hold += ((holding && !thrower && a != Act.DIVE ? 1 : 0) - hold) * .35f;
        up += ((holding && thrower ? 1 : 0) - up) * .3f;
        if (a != act) {
            act = a;
            double bs = -ballX * sin + ballZ * cos;
            mirror = (a == Act.PASS || a == Act.LONG || a == Act.SHOT || a == Act.VOLLEY || a == Act.TACKLE || a == Act.TRAP) ? bs < -.05 : (a == Act.SLIDE || a == Act.ROULETTE || a == Act.STEPOVER || a == Act.FALL) && (seed + (int) idle) % 2 == 0;
        }
    }

    private static float clamp(float v, float a, float b) { return v < a ? a : Math.min(v, b); }
    private static float wrap(float a) { while (a > Math.PI) a -= TAU; while (a < -Math.PI) a += TAU; return a; }
    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }
    private static float rad(float d) { return d * .017453292f; }

    private static float curve(float[] k, float ph) {
        float u = ph / TAU; u = (u - (float) Math.floor(u)) * 8;
        int i = (int) u & 7; float t = u - (int) u;
        float a = k[(i + 7) & 7], b = k[i], c = k[(i + 1) & 7], d = k[(i + 2) & 7];
        return b + .5f * t * (c - a + t * (2 * a - 5 * b + 4 * c - d + t * (3 * (b - c) + d - a)));
    }

    /** gait curves for a speed: standing, walking, jogging, sprinting run into each other */
    private static float gait(int joint, float ph, float v) {
        if (v < 1.6f) return curve(WALK[joint], ph) * Math.min(1, v / 1.2f) * (joint == 1 ? 1 : .95f);
        if (v < 4) return lerp(curve(WALK[joint], ph), curve(JOG[joint], ph), smooth((v - 1.6f) / 2.4f));
        return lerp(curve(JOG[joint], ph), curve(RUN[joint], ph), smooth((v - 4) / 4.2f));
    }
    private static float smooth(float t) { t = clamp(t, 0, 1); return t * t * (3 - 2 * t); }

    /** actT: ticks into the action, with the fraction; diveSide -1..1, diveY 0..1 */
    public void pose(Pose p, float partial, float actT, float diveSide, float diveY) {
        float[] o = p.v;
        p.clear();
        float ph = lerp(phase0, phase, partial), v = lerp(speed0, speed, partial), t = idle + partial;
        float run = smooth((v - 1.8f) / 3.5f), fast = smooth((v - 4.5f) / 4), mv = Math.min(1, v / 1.2f);
        float r = lerp(rel0, rel, partial) * mv;
        // legs
        for (int s = 0; s < 2; s++) {
            float q = ph + (s == 0 ? 0 : (float) Math.PI);
            int h = s == 0 ? Pose.HR : Pose.HL;
            float across = 1 - .35f * Math.min(1, Math.abs(r));
            o[h] = rad(gait(0, q, v)) * across;
            o[h + 3] = rad(gait(1, q, v)) + rad(5);
            o[h + 4] = rad(gait(2, q, v)) * mv;
            o[h + 1] = rad(3.5f) * (1 - run);
        }
        float sn = (float) Math.sin(ph), cs = (float) Math.cos(ph), breathe = (float) Math.sin(t * .11f);
        // hips go where the feet go, the chest stays on the ball
        o[Pose.YAW] = -r * .8f - cs * rad(6 + 5 * run) * mv;
        o[Pose.SPY] = r * .45f + cs * rad(6 + 5 * run) * mv;
        o[Pose.CHY] = r * .3f + cs * rad(5 + 5 * run) * mv;
        o[Pose.ROL] = lerp(side0, side, partial) + sn * rad(2.4f) * mv * (1 - run);
        o[Pose.PIT] = lerp(lean0, lean, partial) + rad(3 * run + 5 * fast);
        o[Pose.SP] = rad(3 + 5 * run) + breathe * .008f;
        o[Pose.CH] = rad(1 + 3 * run) + breathe * .012f;
        // arms swing against the legs
        float sw = rad(lerp(16, lerp(30, 48, fast), run)) * mv, bend = rad(lerp(16, lerp(82, 94, fast), run));
        for (int s = 0; s < 2; s++) {
            int a = s == 0 ? Pose.AR : Pose.AL;
            float c = s == 0 ? -cs : cs;
            o[a] = c * sw + rad(run * -6) + rad(2);
            o[a + 1] = rad(9 + 7 * run) + breathe * .01f;
            o[a + 2] = -rad(10 * run) * (c > 0 ? 1 : .3f);
            o[a + 3] = bend + c * rad(18) * run;
        }
        // both feet leave the ground twice a stride
        if (run > 0) o[Pose.PY] += run * (.028f + .022f * fast) * (1 - (float) Math.cos(2 * ph + 2.3f));
        // shifting the weight when standing about
        float still = 1 - mv;
        if (still > 0) {
            float w = (float) Math.sin(t * .025f + seed) * still;
            o[Pose.ROL] += w * .035f; o[Pose.SPR] -= w * .045f; o[Pose.KR] += Math.max(0, w) * .2f; o[Pose.HR] += Math.max(0, w) * .1f; o[Pose.KL] += Math.max(0, -w) * .2f; o[Pose.HL] += Math.max(0, -w) * .1f;
        }
        float rd = lerp(ready0, ready, partial);
        if (rd > .01f) mix(p, Clips.GK_READY, rd * (1 - run * .5f));
        float hd = lerp(hold0, hold, partial), u = lerp(up0, up, partial);
        if (hd > .01f) mix(p, Clips.HOLD, hd);
        if (u > .01f) mix(p, Clips.THROW_READY, u);
        float lk = lerp(look0, look, partial);
        o[Pose.NK] += lerp(nod0, nod, partial) * .5f - (o[Pose.PIT] + o[Pose.SP] + o[Pose.CH]) * .5f; o[Pose.HD] += lerp(nod0, nod, partial) * .5f;
        // yaw turns the other way round in the model than the angles of the pitch
        o[Pose.NKY] += -lk * .4f; o[Pose.HDY] += -lk * .45f;
        Clip c = Clips.C[act.ordinal()];
        if (c != null) {
            if (act == Act.DIVE) {
                float sd = Math.abs(diveSide);
                c.apply(p, actT, diveSide < 0);
                float e = clamp((actT - 2) / 4, 0, 1) * clamp((12 - actT) / 5, 0, 1);
                o[Pose.PY] += e * (diveY * .75f - .3f) * sd;
                float low = clamp(1 - diveY * 1.4f, 0, 1) * e;
                o[Pose.ROL] += Math.signum(diveSide) * low * .2f;
            } else c.apply(p, actT, mirror);
        }
    }

    private static void mix(Pose p, Clip c, float w) {
        for (int i = 0; i < Pose.N; i++) if (c.time[i] != null) p.v[i] += (c.val[i][0] - p.v[i]) * w;
    }
}
