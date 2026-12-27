package com.krolasyon.golazo.sim;

/** Pitch sizes in metres. The pitch runs along x, its centre is the origin. */
public final class Pitch {
    public static final double HL = 50, HW = 32;
    public static final double POST = 3.66, BAR = 2.44, POST_R = 0.06, NET = 2.0;
    public static final double BOX_X = 16.5, BOX_Z = 20.16, SIX_X = 5.5, SIX_Z = 9.16, SPOT = 11, CIRCLE = 9.15;
    /** advertising boards */
    public static final double BOARD_X = HL + 6, BOARD_Z = HW + 4.5, BOARD_H = 0.9;

    private Pitch() {}

    public static double clamp(double v, double a, double b) { return v < a ? a : Math.min(v, b); }

    /** one physics step on the pitch, with goals and boards */
    public static void step(Ball b, double dt) {
        double px = b.x, py = b.y, pz = b.z;
        b.fly(dt);
        b.ground(0, dt, 0.62, 1);
        if (Math.abs(b.x) > HL - 1 && Math.abs(b.z) < POST + 3) {
            double s = Math.signum(b.x);
            // into the goal's own frame: mirror x
            flip(b, s);
            double had = b.netHit;
            b.goal(px * s - HL, py, pz);
            if (b.netHit > had) b.netX = (b.netX + HL) * s;
            unflip(b, s);
        }
        if (b.y < BOARD_H + 1) {
            if (Math.abs(b.x) > BOARD_X - Ball.R) { double s = Math.signum(b.x); b.x = s * (BOARD_X - Ball.R); b.bounce(-s, 0, 0, 0.4, 0.3); }
            if (Math.abs(b.z) > BOARD_Z - Ball.R) { double s = Math.signum(b.z); b.z = s * (BOARD_Z - Ball.R); b.bounce(0, 0, -s, 0.4, 0.3); }
        } else {
            // into the stand: the crowd keeps it from going further
            if (Math.abs(b.x) > BOARD_X + 7) { b.vx *= -0.2; b.x = Math.signum(b.x) * (BOARD_X + 7); }
            if (Math.abs(b.z) > BOARD_Z + 7) { b.vz *= -0.2; b.z = Math.signum(b.z) * (BOARD_Z + 7); }
        }
    }

    private static void flip(Ball b, double s) {
        b.x = b.x * s - HL; b.vx *= s; b.wy *= s; b.wz *= s;
    }

    private static void unflip(Ball b, double s) {
        b.x = (b.x + HL) * s; b.vx *= s; b.wy *= s; b.wz *= s;
    }

    /** whole ball over the goal line, between the posts */
    public static boolean inGoal(Ball b) {
        return Math.abs(b.x) > HL + Ball.R && Math.abs(b.z) < POST && b.y < BAR;
    }

    public static boolean inBox(double x, double z, double side) {
        return x * side > HL - BOX_X && x * side <= HL && Math.abs(z) < BOX_Z;
    }
}
