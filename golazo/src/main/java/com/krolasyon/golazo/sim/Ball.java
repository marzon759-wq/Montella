package com.krolasyon.golazo.sim;

/**
 * The ball: a 0.43 kg sphere in air, in SI units (metres, seconds; one block is one metre).
 * Air drag with the drag crisis, Magnus lift from spin, bounces with friction that trades spin for speed,
 * and rolling resistance on grass. Has no Minecraft in it, so it can be tested on its own.
 */
public final class Ball {
    public static final double R = 0.13, G = 9.81;
    /** 0.5 * rho * area / mass */
    private static final double AIR = 0.053;
    private static final double MU = 0.45;

    public double x, y = R, z, vx, vy, vz;
    /** spin, rad/s */
    public double wx, wy, wz;
    /** speed of the hardest thing hit during the last step, 0 when nothing was */
    public double bounceHit, postHit, netHit;
    public double netX, netY, netZ;
    public boolean onGround;
    /** a ball struck without spin wanders on its way; kn runs in seconds while it does, 0 = it does not */
    public double kn, kp;

    public void set(double x, double y, double z) {
        this.x = x; this.y = y; this.z = z; vx = vy = vz = wx = wy = wz = kn = 0;
    }

    public void copy(Ball b) {
        x = b.x; y = b.y; z = b.z; vx = b.vx; vy = b.vy; vz = b.vz; wx = b.wx; wy = b.wy; wz = b.wz; onGround = b.onGround; kn = b.kn; kp = b.kp;
    }

    public double speed() { return Math.sqrt(vx * vx + vy * vy + vz * vz); }
    public double hspeed() { return Math.sqrt(vx * vx + vz * vz); }

    /** spin that matches rolling along the ground at the present speed */
    public void rollSpin() { wx = vz / R; wz = -vx / R; wy = 0; }

    public void clearHits() { bounceHit = postHit = netHit = 0; }

    /** forces and movement through the air, no contacts */
    public void fly(double dt) {
        double v = speed();
        if (v > 1e-4) {
            // a football's drag falls from about 0.45 to 0.2 once the air round it turns turbulent (around 12 m/s)
            double cd = v < 9 ? 0.45 : v > 15 ? 0.2 : 0.45 - 0.25 * (v - 9) / 6;
            double k = AIR * cd * v;
            double m = AIR * R * 0.55;
            double ax = -k * vx + m * (wy * vz - wz * vy);
            double ay = -k * vy + m * (wz * vx - wx * vz);
            double az = -k * vz + m * (wx * vy - wy * vx);
            if (kn > 0) {
                kn += dt;
                double h = hspeed(), a = v < 13 ? 0 : 9.5 * Math.sin(kn * 6.8 + kp), c = v < 13 ? 0 : 5 * Math.sin(kn * 8.3 + kp * 1.7);
                if (h > 1) { ax -= vz / h * a; az += vx / h * a; ay += c; }
            }
            // rolling spin of a ball on the grass does no lifting
            if (onGround) { ay = 0; ax = -k * vx; az = -k * vz; }
            vx += ax * dt; vy += ay * dt; vz += az * dt;
        }
        if (!onGround) vy -= G * dt;
        double s = Math.exp(-0.25 * dt);
        wx *= s; wy *= s; wz *= s;
        x += vx * dt; y += vy * dt; z += vz * dt;
    }

    /** bounce off a surface with unit normal n; grip and bounciness of that surface */
    public void bounce(double nx, double ny, double nz, double e, double mu) {
        double vn = vx * nx + vy * ny + vz * nz;
        if (vn >= 0) return;
        kn = 0;
        // speed of the ball's skin where it touches: v + w x (-R n)
        double cx = -R * nx, cy = -R * ny, cz = -R * nz;
        double sx = vx - vn * nx + (wy * cz - wz * cy);
        double sy = vy - vn * ny + (wz * cx - wx * cz);
        double sz = vz - vn * nz + (wx * cy - wy * cx);
        double sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
        double jn = -(1 + e) * vn;
        vx += jn * nx; vy += jn * ny; vz += jn * nz;
        if (sl > 1e-5) {
            // hollow sphere: I = 2/3 m r^2, so stopping the slip takes 1/(1 + 3/2) of it
            double jt = Math.min(mu * jn, sl * 0.4);
            double tx = -sx / sl * jt, ty = -sy / sl * jt, tz = -sz / sl * jt;
            vx += tx; vy += ty; vz += tz;
            double k = 1.5 / (R * R);
            wx += k * (cy * tz - cz * ty);
            wy += k * (cz * tx - cx * tz);
            wz += k * (cx * ty - cy * tx);
        }
    }

    /** flat ground at height h; soft=grip/rolling factor (1 = grass) */
    public void ground(double h, double dt, double e, double roll) {
        if (y - R <= h + 1e-4 && vy <= 0.0001) {
            y = h + R;
            if (vy < -0.9) {
                bounceHit = Math.max(bounceHit, -vy);
                bounce(0, 1, 0, e, MU);
                onGround = false;
            } else {
                vy = 0;
                onGround = true;
                // sliding friction until the ball rolls, then rolling resistance
                double sx = vx + wz * R, sz = vz - wx * R;
                double sl = Math.sqrt(sx * sx + sz * sz);
                if (sl > 0.05) {
                    double jt = Math.min(MU * G * dt, sl * 0.4);
                    double tx = -sx / sl * jt, tz = -sz / sl * jt;
                    vx += tx; vz += tz;
                    wx += -1.5 / R * tz; wz += 1.5 / R * tx;
                }
                double v = hspeed();
                if (v > 0) {
                    double n = Math.max(0, v - rollDecel(v) * roll * dt) / v;
                    vx *= n; vz *= n; wx *= n; wz *= n;
                }
                wy *= Math.exp(-1.5 * dt);
            }
        } else if (y - R > h + 0.01) onGround = false;
    }

    public static double rollDecel(double v) { return 0.75 + 0.11 * v; }

    /** speed a ground pass needs to still have `arrive` m/s after `dist` metres */
    public static double passSpeed(double dist, double arrive) {
        double v = arrive;
        for (double s = 0; s < dist; s += 0.25) {
            double cd = v < 9 ? 0.45 : v > 15 ? 0.2 : 0.45 - 0.25 * (v - 9) / 6;
            v += (rollDecel(v) + AIR * cd * v * v) / v * 0.25;
        }
        return v;
    }

    /** push the ball out of a bar running from a to b and bounce it */
    public void bar(double ax, double ay, double az, double bx, double by, double bz, double rad) {
        double dx = bx - ax, dy = by - ay, dz = bz - az;
        double t = ((x - ax) * dx + (y - ay) * dy + (z - az) * dz) / (dx * dx + dy * dy + dz * dz);
        t = Math.max(0, Math.min(1, t));
        double px = x - (ax + dx * t), py = y - (ay + dy * t), pz = z - (az + dz * t);
        double d = Math.sqrt(px * px + py * py + pz * pz);
        double min = R + rad;
        if (d >= min || d < 1e-6) return;
        px /= d; py /= d; pz /= d;
        double vn = -(vx * px + vy * py + vz * pz);
        x += px * (min - d); y += py * (min - d); z += pz * (min - d);
        if (vn > 0) { postHit = Math.max(postHit, vn); bounce(px, py, pz, 0.68, 0.25); onGround = false; }
    }

    /**
     * A goal: its line lies on x = 0, the net reaches back to x = +DEPTH, posts at z = +-HALF.
     * Works in that frame; callers turn the ball into it first. (px,py,pz) is where the ball was before the step.
     */
    public void goal(double px, double py, double pz) {
        bar(0, 0, -Pitch.POST, 0, Pitch.BAR, -Pitch.POST, Pitch.POST_R);
        bar(0, 0, Pitch.POST, 0, Pitch.BAR, Pitch.POST, Pitch.POST_R);
        bar(0, Pitch.BAR, -Pitch.POST, 0, Pitch.BAR, Pitch.POST, Pitch.POST_R);
        if (x <= 0 && px <= 0) return;
        double top = Pitch.BAR, half = Pitch.POST, dep = Pitch.NET;
        boolean was = px > 0 && px < dep && Math.abs(pz) < half && py < top;
        boolean is = x > 0 && x < dep && Math.abs(z) < half && y < top;
        if (was && !is && x > 0) {
            if (x >= dep) { net(-1, 0, 0); x = dep - 0.02; }
            if (Math.abs(z) >= half) { double s = Math.signum(z); net(0, 0, -s); z = s * (half - 0.02); }
            if (y >= top) { net(0, -1, 0); y = top - 0.02; }
        } else if (!was && is && px > 0) {
            // from outside onto the net
            if (px >= dep) { net(1, 0, 0); x = dep + 0.02; }
            else if (Math.abs(pz) >= half) { double s = Math.signum(pz); net(0, 0, s); z = s * (half + 0.02); }
            else { net(0, 1, 0); y = top + 0.02; vx += 0.35; }
        }
    }

    private void net(double nx, double ny, double nz) {
        double vn = -(vx * nx + vy * ny + vz * nz);
        if (vn <= 0) return;
        if (vn > netHit) { netHit = vn; netX = x; netY = y; netZ = z; }
        double k = vn * 1.08;
        vx += nx * k; vy += ny * k; vz += nz * k;
        vx *= 0.45; vy *= 0.6; vz *= 0.45; wx *= 0.4; wy *= 0.4; wz *= 0.4;
        onGround = false;
    }
}
