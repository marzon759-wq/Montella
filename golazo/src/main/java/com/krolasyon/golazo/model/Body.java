package com.krolasyon.golazo.model;

import com.krolasyon.golazo.sim.Act;

/**
 * One footballer's body over time: turns where they are, how they move and what they are doing into a pose.
 * tick() once a game tick, then pose() as often as frames are drawn.
 */
public final class Body {
    private static final float TAU = (float) (Math.PI * 2);
    // the way of an ankle through the air from push-off (-1) to landing (+1), its height, and the slope of the sole
    private static final float[][] WALK = {{-1, -.85f, -.3f, .35f, .9f, 1}, {.085f, .115f, .10f, .055f, .045f, 0}, {-38, -36, -10, 5, 15, 16}},
            JOG = {{-1, -1.1f, -.62f, .2f, .93f, 1}, {.10f, .25f, .30f, .20f, .08f, 0}, {-42, -62, -46, -20, 4, 5}},
            RUN = {{-1, -1.16f, -.64f, .24f, .98f, 1}, {.12f, .42f, .53f, .39f, .17f, 0}, {-46, -78, -62, -30, -4, 2}};

    private float phase, phase0, speed, speed0, lean, lean0, side, side0, rel, rel0, idle;
    private double lvx, lvz;
    private Act act = Act.NONE;
    private boolean mirror;
    // a change of movement starts from the pose the body is in and lets the difference die away
    private final float[] off = new float[Pose.N], shown = new float[Pose.N];
    private float offT = -99, shownT = -99, offLen = 5; private boolean change;
    // the ball as the feet see it: ahead, to the right, up; and how fast the body travels
    private float bf, br, bh, vf, vr, close, close0;
    public final int seed;
    private float ready, ready0, hold, hold0, up, up0, look, look0, nod, nod0;

    public Body(int seed) { this.seed = seed; phase = phase0 = seed * 1.7f; idle = seed * 13; }

    public void reset() { speed = speed0 = lean = lean0 = side = side0 = rel = rel0 = 0; lvx = lvz = 0; act = Act.NONE; }

    /**
     * vx, vz: metres a second; face: radians; ballX, ballZ, ballY: the ball seen from the player (world axes);
     * keeper: crouches when the ball is near; holding: ball in the hands; thrower: held over the head
     */
    public void tick(double vx, double vz, double face, Act a, double ballX, double ballY, double ballZ, int actT, boolean keeper, boolean holding, boolean thrower, boolean touch) {
        bf0 = bf; br0 = br; lf0 = lf; lr0 = lr;
        phase0 = phase; speed0 = speed; lean0 = lean; side0 = side; rel0 = rel; close0 = close; ready0 = ready; hold0 = hold; up0 = up; look0 = look; nod0 = nod;
        idle++;
        double cos = Math.cos(face), sin = Math.sin(face);
        double f = vx * cos + vz * sin, s = -vx * sin + vz * cos, sp = Math.hypot(vx, vz);
        speed += (sp - speed) * .5f;
        double ax = (vx - lvx) * 20, az = (vz - lvz) * 20;
        lvx = vx; lvz = vz;
        lean += (clamp((float) (ax * cos + az * sin) * .035f, -.3f, .3f) - lean) * .3f;
        side += (clamp((float) (-ax * sin + az * cos) * .04f, -.38f, .38f) - side) * .3f;
        if (sp > .4) rel += wrap((float) Math.atan2(s, f) - rel) * .4f;
        else rel *= .8f;
        if (rel > Math.PI) { rel -= TAU; rel0 -= TAU; } else if (rel < -Math.PI) { rel += TAU; rel0 += TAU; }
        phase += (float) (sp / 20 / stride((float) sp)) * TAU;
        double bd = Math.hypot(ballX, ballZ);
        float la = wrap((float) (Math.atan2(ballZ, ballX) - face));
        look += (clamp(la, -1.15f, 1.15f) * (Math.abs(la) > 2.4f ? .3f : 1) - look) * .3f;
        nod += (clamp(bd < 4 ? (float) (.55 - bd * .12 - ballY * .2) : 0, -.35f, .6f) - nod) * .3f;
        ready += ((keeper && !holding && a == Act.NONE && bd < 32 && sp < 4.5 ? 1 : 0) - ready) * .2f;
        hold += ((holding && !thrower && a != Act.DIVE ? 1 : 0) - hold) * .35f;
        up += ((holding && thrower ? 1 : 0) - up) * .3f;
        close += ((bd < 1.6 && ballY < .6 && sp > 1.5 ? 1 : 0) - close) * .2f;
        double bs = -ballX * sin + ballZ * cos;
        lf = (float) (ballX * cos + ballZ * sin); lr = (float) bs; lh = (float) ballY;
        if (touch && sp > 1.2) {
            // the foot on the ball's side should be coming through just now; the ball was met a tick ago
            float st = stance((float) sp), q = (phase0 / TAU + (lr0 < 0 ? .5f : 0)) - (st + MEET * (1 - st));
            beat = -(q - Math.round(q)) * TAU;
        }
        float step = beat * .3f; beat -= step; phase += step;
        if (a != act) {
            act = a; change = true;
            mirror = a.kick() || a == Act.TACKLE || a == Act.TRAP ? bs < -.05 : (a == Act.SLIDE || a == Act.FALL || a == Act.STUMBLE || a == Act.BICYCLE) && (seed + (int) idle) % 2 == 0;
            if (a == Act.RABONA) mirror = bs > .05; // the leg goes round behind to the far side
            hit = false;
        }
        // where the ball was met stays in mind for the follow-through
        if (!hit) { bf = (float) (ballX * cos + ballZ * sin); br = (float) bs; bh = (float) ballY; vf = (float) f; vr = (float) s; }
        if (a.hit > 0 && actT >= a.hit) hit = true;
    }
    private boolean hit;
    // the ball beside the feet of a dribbler, and how far the steps are out of time with the touches
    private float lf, lr, lh, lf0, lr0, bf0, br0, beat;
    /** the part of the forward swing in which a dribbling foot meets the ball */
    private static final float MEET = .80f;

    /** metres travelled in one full stride */
    private static float stride(float v) { return 1.02f + .375f * v; }

    private static float clamp(float v, float a, float b) { return v < a ? a : Math.min(v, b); }
    private static float wrap(float a) { while (a > Math.PI) a -= TAU; while (a < -Math.PI) a += TAU; return a; }
    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }
    private static float rad(float d) { return d * .017453292f; }

    private static float curve(float[] k, float u) {
        float q = clamp(u, 0, .9999f) * (k.length - 1); int i = (int) q; float t = q - i;
        float a = k[Math.max(0, i - 1)], b = k[i], c = k[i + 1], d = k[Math.min(k.length - 1, i + 2)];
        return b + .5f * t * (c - a + t * (2 * a - 5 * b + 4 * c - d + t * (3 * (b - c) + d - a)));
    }
    /** walking, jogging and sprinting run into each other */
    private static float gait(int k, float u, float v) {
        return v < 4 ? lerp(curve(WALK[k], u), curve(JOG[k], u), smooth((v - 1.6f) / 2.2f)) : lerp(curve(JOG[k], u), curve(RUN[k], u), smooth((v - 4) / 4));
    }
    /** the part of a stride one foot spends on the grass */
    private static float stance(float v) { return v < 4 ? lerp(.55f, .33f, smooth((v - 1.4f) / 2.6f)) : lerp(.33f, .205f, smooth((v - 4) / 4)); }
    private static float smooth(float t) { t = clamp(t, 0, 1); return t * t * (3 - 2 * t); }

    /** actT: ticks into the action, with the fraction; diveSide -1..1, diveY 0..1 */
    public void pose(Pose p, float partial, float actT, float diveSide, float diveY) {
        float[] o = p.v;
        p.clear();
        float ph = lerp(phase0, phase, partial), v = lerp(speed0, speed, partial), t = idle + partial;
        float run = smooth((v - 1.8f) / 3.5f), fast = smooth((v - 4.5f) / 4), mv = Math.min(1, v / 1.2f);
        float r = lerp(rel0, rel, partial) * mv;
        float sn = (float) Math.sin(ph), cs = (float) Math.cos(ph), breathe = (float) Math.sin(t * .11f);
        // hips go where the feet go, the chest stays on the ball
        float face = Math.abs(r) > 1.75f ? r - Math.signum(r) * (float) Math.PI : r; face = clamp(face, -1.1f, 1.1f) * .62f;
        float cl = lerp(close0, close, partial);
        o[Pose.YAW] = -face - cs * rad(6 + 5 * run) * mv;
        o[Pose.SPY] = face * .55f + cs * rad(6 + 5 * run) * mv;
        o[Pose.CHY] = face * .4f + cs * rad(5 + 5 * run) * mv;
        o[Pose.ROL] = lerp(side0, side, partial) + sn * rad(2.4f) * mv * (1 - run);
        o[Pose.PIT] = lerp(lean0, lean, partial) + rad(3 * run + 5 * fast);
        o[Pose.SP] = rad(3 + 5 * run + 5 * cl) + breathe * .008f;
        o[Pose.CH] = rad(1 + 3 * run) + breathe * .012f;
        // arms swing against the legs
        float sw = rad(lerp(16, lerp(30, 48, fast), run)) * mv, bend = rad(lerp(16, lerp(82, 94, fast), run));
        for (int s = 0; s < 2; s++) {
            int a = s == 0 ? Pose.AR : Pose.AL;
            float c = s == 0 ? -cs : cs;
            o[a] = c * sw + rad(run * -6) + rad(2);
            o[a + 1] = rad(9 + 7 * run + 9 * cl) + breathe * .01f;
            o[a + 2] = -rad(10 * run) * (c > 0 ? 1 : .3f);
            o[a + 3] = bend + c * rad(18) * run;
        }
        feet(o, ph, v, r, face, run, fast, mv, cl);
        // shifting the weight when standing about
        float still = 1 - mv;
        if (still > 0) {
            float w = (float) Math.sin(t * .025f + seed) * still;
            o[Pose.SPR] -= w * .035f; o[Pose.CHY] += w * .05f;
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
        if (act.skill() || act == Act.STUMBLE) mirror = diveSide < 0;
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
        if (change) {
            change = false; boolean known = t - shownT < 3 && t >= shownT;
            for (int i = 0; i < Pose.N; i++) off[i] = !known ? 0 : i == Pose.YAW || i == Pose.PIT || i == Pose.ROL ? wrap(shown[i] - o[i]) : shown[i] - o[i];
            offT = t; offLen = act.hit > 0 ? act.hit + 1.5f : act == Act.DIVE ? 3.5f : 6;
        }
        float e = 1 - (t - offT) / offLen;
        if (e > 0 && e <= 1) { e = e * e * (3 - 2 * e); for (int i = 0; i < Pose.N; i++) o[i] += off[i] * e; }
        System.arraycopy(o, 0, shown, 0, Pose.N); shownT = t;
        if (act.kick() || act == Act.TRAP) contact(p, actT, partial); else if (act == Act.NONE && v > 1) nudge(p, ph / TAU, v, partial);
    }

    /** legs from where the feet have to be: a foot on the grass stays where it is while the body goes over it */
    private void feet(float[] o, float ph, float v, float r, float face, float run, float fast, float mv, float cl) {
        float st = stance(v), half = stride(v) * st / 2, u = ph / TAU;
        float bob = (float) Math.cos(4 * Math.PI * (u - st / 2));
        o[Pose.G] = 0;
        o[Pose.PY] = -(.012f + .034f * run + .012f * fast + .028f * cl * run) + mv * lerp(.013f, -lerp(.030f, .036f, fast), run) * bob;
        float dx = (float) Math.cos(r), dz = (float) Math.sin(r), cy = (float) Math.cos(o[Pose.YAW]), sy = (float) Math.sin(o[Pose.YAW]), roll = (float) Math.sin(o[Pose.ROL]), cr = (float) Math.cos(o[Pose.ROL]), cp = (float) Math.cos(o[Pose.PIT]), sp = (float) Math.sin(o[Pose.PIT]);
        float ahead = lerp(0, -.085f, fast) - (float) Math.sin(clamp(o[Pose.PIT], -.4f, .4f)) * .30f, apart = lerp(.098f, .062f, run);
        for (int s = 0; s < 2; s++) {
            float q = u + s * .5f; q -= (float) Math.floor(q);
            float along, h, slope;
            if (q < st) {
                float k = q / st, off = smooth((k - .52f) / .48f), flat = smooth(k / .16f);
                along = 1 - 2 * k; h = gait(1, 0, v) * off; slope = gait(2, 0, v) * off + gait(2, .9999f, v) * (1 - flat);
            } else { float w = (q - st) / (1 - st); along = gait(0, w, v); h = gait(1, w, v); slope = gait(2, w, v); }
            along = (along * half + ahead) * mv; h *= mv; slope = rad(slope) * mv * (Math.abs(r) > 1.75f ? .35f : 1);
            float side = (s == 0 ? 1 : -1) * apart, sx = (s == 0 ? .035f : -.03f) * (1 - mv);
            // turned with the pelvis; when the body banks the feet go out to the other side
            float x = side * sy + sx * cy + dx * along, z = side * cy - sx * sy + dz * along - roll * .52f, y = .085f + h - (.93f + o[Pose.PY]);
            // into the pelvis' own frame: undo yaw, then roll, then pitch
            float x1 = x * cy - z * sy, z1 = x * sy + z * cy, y2 = y * cr + z1 * roll, z2 = -y * roll + z1 * cr;
            float x3 = x1 * cp - y2 * sp, y3 = x1 * sp + y2 * cp;
            int w = s == 0 ? Pose.WR : Pose.WL;
            o[w] = rad(9) * (1 - mv);
            Rig.leg(o, s == 1, x3, y3, z2 - (s == 0 ? .092f : -.092f), slope, 1);
        }
    }

    /** the kicking foot really meets the ball, and the other one stands still beside it */
    private void contact(Pose p, float t, float partial) {
        float bf = lerp(this.bf0, this.bf, partial), br = lerp(this.br0, this.br, partial);
        int foot = mirror ? 1 : 0, k = foot * 5, n = 5 - k;
        float h = act.hit, d = t - h, w = d < 0 ? smooth(1 + d / 2.6f) : smooth(1 - d / 1.8f);
        float side = mirror ? -1 : 1;
        if (w > 0 && bf > -.25f && bf < 1.1f && Math.abs(br) < .6f && bh < 1.2f) {
            boolean in = act == Act.PASS || act == Act.FINESSE || act == Act.TRAP, heel = act == Act.BACKHEEL, under = act == Act.CHIP || act == Act.LONG;
            // from the ankle to the ball's skin: the side of the foot, the laces or the heel
            float gx = heel ? -.19f : act == Act.RABONA ? .13f : in ? .15f : .22f, gz = in ? .02f : act == Act.TRIVELA ? .07f : 0;
            float go = Math.max(0, d) * .045f; // through the ball
            p.ik[k] = w * (act == Act.RABONA ? .75f : .95f); p.ik[k + 1] = bf - gx + (heel ? -go : go); p.ik[k + 2] = Math.max(.095f, bh + (under ? -.03f : in ? .01f : .035f) + go * .5f); p.ik[k + 3] = br - side * gz; p.ik[k + 4] = rad(in ? 4 : heel ? 12 : under ? -14 : -34);
        }
        if (act == Act.TRAP) return;
        float s = d < 0 ? smooth(1 + (d + .6f) / 1.9f) : smooth(1 - (d - 1.2f) / 2.4f);
        if (s > 0) {
            float a = clamp(bf - .12f, -.05f, .34f) - d / 20 * vf, z = br + side * (act == Act.RABONA ? .22f : -.24f) - d / 20 * vr;
            if (Math.abs(a) < .55f) { p.ik[n] = s; p.ik[n + 1] = a; p.ik[n + 2] = .085f; p.ik[n + 3] = clamp(z, -.3f, .3f); }
        }
    }

    /** while dribbling, the foot that comes through goes to the ball and pushes it on */
    private void nudge(Pose p, float u, float v, float partial) {
        float f = lerp(lf0, lf, partial), r = lerp(lr0, lr, partial), st = stance(v);
        if (f < .15f || f > .95f || Math.abs(r) > .42f || lh > .35f) return;
        for (int s = 0; s < 2; s++) {
            float q = u + s * .5f; q -= (float) Math.floor(q);
            if (q < st) continue;
            float w = (q - st) / (1 - st), b = w < MEET ? smooth((w - .42f) / (MEET - .42f)) : smooth((1 - w) / (1 - MEET));
            b *= (1 - smooth((f - .74f) / .18f)) * smooth((v - 1) / 1.2f) * .97f;
            if (b < .02f) continue;
            int k = s * 5;
            p.ik[k] = b; p.ik[k + 1] = f - .24f; p.ik[k + 2] = .15f; p.ik[k + 3] = clamp(r, s == 0 ? -.03f : -.3f, s == 0 ? .3f : .03f); p.ik[k + 4] = rad(-26);
        }
    }

    private static void mix(Pose p, Clip c, float w) {
        for (int i = 0; i < Pose.N; i++) if (c.time[i] != null) p.v[i] += (c.val[i][0] - p.v[i]) * w;
        if (c.time[Pose.HR] != null) { p.v[Pose.G] += (1 - p.v[Pose.G]) * w; p.v[Pose.PY] *= 1 - w; }
    }
}
