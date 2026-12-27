package com.krolasyon.golazo.sim;

/** One footballer in a match. */
public final class Footballer {
    public final int side, slot, id;
    public int number;
    public String name = "";
    public boolean keeper;
    /** place in the formation: -1..1 up the pitch, -1..1 across */
    public double fx, fz;
    public int pace = 75, shot = 70, pass = 72, drib = 72, def = 70, gk = 15;

    public double x, z, y, vx, vz, vy;
    public double face;               // direction faced, radians, 0 = +x, turns towards +z
    public double stamina = 1;
    public Act act = Act.NONE;
    public int actT;
    /** -1..1 side and 0..1 height of a dive */
    public double diveSide, diveY;
    public boolean holding;           // the ball is in the hands
    public boolean off;               // sent off
    public int yellow;

    // what it wants
    public double tx, tz, look = Double.NaN;
    public boolean sprint;
    public double pace01 = 1;
    public Kick kick;
    public int ballCd, touchCd, tackleCd, thinkCd, holdT, runT, goT, runCd, reactT;
    public double dribX, dribZ;
    public double supX, supZ;
    public int supCd;
    public Human human;
    // a trick being done: heading at its start, heading it leaves with, side it leaves on, speed it began with
    public double skA, skX, skS = 1, skV;
    public int skillCd, burst, fooledCd, skillRow;
    /** which side of the body the ball is struck on, +1 right */
    public double foot = 1;
    /** a kick asked for while the ball is still a step away: ticks until the leg starts to swing, and with what */
    public int wait; public Act kickAct = Act.NONE;
    /** the touches of a dribble: heading of the last one, how many ticks it lasts, the foot of the next, and whether this tick is one */
    public double touchA; public int touchN = 5, touchFoot = 1; public boolean touched, headed;

    public Footballer(int side, int slot) { this.side = side; this.slot = slot; this.id = side * 11 + slot; }

    public double top() {
        double t = sprint ? 6.6 + pace * 0.026 : 5.0 + pace * 0.004;
        return t * (burst > 0 ? 1.1 : 1) * (0.86 + 0.14 * Math.min(1, stamina * 1.6));
    }

    public double speed() { return Math.sqrt(vx * vx + vz * vz); }
    public double dist(double px, double pz) { return Math.hypot(px - x, pz - z); }
    public boolean free() { return !off && !act.down() && act.ordinal() < Act.JOY_SLIDE.ordinal(); }
    public void start(Act a) { act = a; actT = 0; }

    /** A kick waiting for the foot to reach the ball. */
    public static final class Kick {
        public enum Kind { GROUND, LOFT, SHOT, CLEAR }
        public Kind kind;
        public double tx, tz, ty, speed, curl, err;
        public Footballer to;
        public int style;
        /** a pass aimed at a running team-mate is aimed again as the foot swings */
        public double through = -1;
        /** ways to strike the ball a player can choose between */
        public static final int NORMAL = 0, PLACED = 1, KNUCKLE = 2, TRIVELA = 3, CHIP = 4, RABONA = 5, STYLES = 6;
    }

    /** A person playing: what their keys say. */
    public static final class Human {
        public final Object key;
        public final int side;
        public Footballer who;
        public double mx, mz;
        public boolean sprint, finesse;
        public int buf = -1, bufT;
        public double bufP;
        public int stick, style;
        public boolean manual;
        public Human(Object key, int side) { this.key = key; this.side = side; }
    }
}
