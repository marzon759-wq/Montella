package com.krolasyon.golazo.sim;

import com.krolasyon.golazo.sim.Footballer.Human;
import com.krolasyon.golazo.sim.Footballer.Kick;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.krolasyon.golazo.sim.Pitch.*;

/** A whole football match: 22 players, the ball, the laws of the game and the people playing. 20 ticks a second. */
public final class Match {
    public enum Phase { PLAY, KICKOFF, THROW, CORNER, GOALKICK, FREEKICK, PENALTY, GOAL, HALFTIME, FULLTIME }
    public enum Ev { KICK, BOUNCE, POST, NET, WHISTLE, WHISTLE_LONG, GOAL, SAVE, FOUL, YELLOW, RED, OFFSIDE, CORNER, THROW, GOALKICK, PENALTY, HALFTIME, FULLTIME, KICKOFF, OOH, TOUCH }
    public record Event(Ev type, int side, int player, double value) {}

    public static final int PASS = 0, SHOOT = 1, LOB = 2, THROUGH = 3, SWITCH = 4, SKILL = 5;
    public static final int[] NUMS = {1, 2, 4, 5, 3, 6, 8, 10, 7, 9, 11};
    public static final double DT = 1 / 20.0;
    private static final int PRED = 70;

    public final Team[] teams = new Team[2];
    public final Footballer[] all = new Footballer[22];
    public final Ball ball = new Ball();
    public final List<Human> humans = new ArrayList<>();
    public final List<Event> events = new ArrayList<>();
    public final Random rnd;
    /** 0 easy, 1 normal, 2 hard: how good the computer is against people */
    public int level = 1;
    private long kickT;
    public final int halfTicks;

    public Phase phase = Phase.KICKOFF;
    public int phaseT, clock, half = 1, added, tick;
    public final int[] goals = new int[2], shots = new int[2], onTarget = new int[2], poss = new int[2], passes = new int[2], passOk = new int[2],
            fouls = new int[2], corners = new int[2], yellows = new int[2], reds = new int[2], saves = new int[2], offs = new int[2];
    public final List<String> scorers = new ArrayList<>();

    public Footballer owner, last, target, taker, scorer;
    public int restartSide;
    public double spotX, spotZ;
    private Footballer passer, before;
    private boolean shotLive, waitingKick;
    private int shotSide = -1, lastShotT = -999;
    private final boolean[] offside = new boolean[22];
    private boolean offsideArmed;
    private int nextKickSide;

    private final double[] px = new double[PRED], py = new double[PRED], pz = new double[PRED];
    private final Ball sim = new Ball();

    public Match(Team home, Team away, int secondsPerHalf, long seed) {
        teams[0] = home; teams[1] = away;
        halfTicks = secondsPerHalf * 20;
        rnd = new Random(seed);
        double[][] f = {{-1, 0}, {-.62, .78}, {-.74, .27}, {-.74, -.27}, {-.62, -.78}, {-.18, 0}, {.02, .42}, {.02, -.42}, {.56, .78}, {.68, 0}, {.56, -.78}};
        int[] nums = NUMS;
        for (int s = 0; s < 2; s++) for (int i = 0; i < 11; i++) {
            Footballer p = new Footballer(s, i);
            p.fx = f[i][0]; p.fz = f[i][1]; p.number = nums[i]; p.name = teams[s].names[i]; p.keeper = i == 0;
            int r = teams[s].rating;
            Random q = new Random(teams[s].ordinal() * 100L + i);
            boolean back = i >= 1 && i <= 4, mid = i >= 5 && i <= 7, fwd = i >= 8;
            p.pace = r + (fwd ? 3 : back ? -6 : -5) + q.nextInt(9) - 4;
            p.shot = r + (fwd ? 2 : mid ? -6 : -26) + q.nextInt(7) - 3;
            p.pass = r + (mid ? 2 : -6) + q.nextInt(7) - 3;
            p.drib = r + (fwd ? 2 : mid ? 1 : -14) + q.nextInt(7) - 3;
            p.def = r + (back ? 1 : i == 5 ? 0 : mid ? -12 : -40) + q.nextInt(7) - 3;
            p.gk = p.keeper ? r + q.nextInt(5) - 2 : 12;
            if (p.keeper) { p.pace = 60; p.shot = 40; p.pass = 70; }
            all[p.id] = p;
        }
        nextKickSide = rnd.nextInt(2);
        toKickoff(nextKickSide, true);
        nextKickSide = 1 - nextKickSide;
    }

    // ------------------------------------------------------------------ small helpers

    /** which way a side attacks: +1 towards +x */
    public int dir(int side) { return (side == 0) == (half == 1) ? 1 : -1; }
    private void ev(Ev t, int side, int player, double v) { events.add(new Event(t, side, player, v)); }
    public Footballer keeper(int side) { return all[side * 11]; }
    /** minutes shown on the scoreboard */
    public int minute() { return (half == 1 ? 0 : 45) + (int) (clock * 45L / halfTicks); }
    public int second() { return (int) (clock * 2700L / halfTicks % 60); }
    private boolean cpu(int side) { for (Human h : humans) if (h.side == side) return false; return true; }
    private double skill(int side) {
        boolean vs = false;
        for (Human h : humans) if (h.side != side) vs = true;
        return cpu(side) && vs ? (level == 0 ? 0.6 : level == 1 ? 0.86 : 1.08) : 1;
    }
    /** how much a computer side is held back when it meets people; 1 in a match between computers */
    private double grip(int side) { return skill(side) == 1 ? 1 : level == 0 ? .4 : level == 1 ? .72 : 1; }
    /** is this side people against the computer */
    private boolean people(int side) { return !cpu(side) && cpu(1 - side); }
    private double gauss(double s) { return Pitch.clamp(rnd.nextGaussian(), -2.5, 2.5) * s; }
    private static double angDiff(double a, double b) { double d = (a - b) % (Math.PI * 2); if (d > Math.PI) d -= Math.PI * 2; if (d < -Math.PI) d += Math.PI * 2; return d; }

    private double timeTo(Footballer p, double x, double z) {
        double dx = x - p.x, dz = z - p.z, d = Math.sqrt(dx * dx + dz * dz);
        double along = d < .01 ? 0 : (p.vx * dx + p.vz * dz) / d;
        double top = 6.6 + p.pace * 0.026;
        return Math.max(0, d - 0.6) / (top * 0.93) + (d > 1 ? (top - along) * 0.05 : 0);
    }

    private double nearestOpp(int side, double x, double z) {
        double b = 99;
        for (int i = 0; i < 11; i++) { Footballer o = all[(1 - side) * 11 + i]; if (!o.off) b = Math.min(b, o.dist(x, z)); }
        return b;
    }

    /** room a ball played from a to b keeps from the other side, in seconds they would come too late */
    private double lane(int side, double ax, double az, double bx, double bz, double v) {
        double d = Math.hypot(bx - ax, bz - az), best = 3;
        if (d < .1) return 0;
        for (int i = 0; i < 11; i++) {
            Footballer o = all[(1 - side) * 11 + i];
            if (o.off) continue;
            for (double s = 0.12; s <= 1.0; s += 0.146) {
                double x = ax + (bx - ax) * s, z = az + (bz - az) * s;
                double q = Math.max(0, o.dist(x, z) - 0.9) / 6.8 - d * s / v;
                if (q < best) best = q;
            }
        }
        return best;
    }

    private double offsideLine(int att) {
        int d = dir(att);
        double a = -99, b = -99;
        for (int i = 0; i < 11; i++) {
            Footballer o = all[(1 - att) * 11 + i];
            if (o.off) continue;
            double v = o.x * d;
            if (v > a) { b = a; a = v; } else if (v > b) b = v;
        }
        return Math.max(0, Math.max(b, ball.x * d));
    }

    // ------------------------------------------------------------------ people

    public Human join(Object key, int side) {
        leave(key);
        Human h = new Human(key, side);
        humans.add(h);
        pickFor(h, true);
        return h;
    }

    public void leave(Object key) {
        humans.removeIf(h -> { if (h.key.equals(key)) { if (h.who != null) h.who.human = null; return true; } return false; });
    }

    private void give(Human h, Footballer p) {
        if (p == null || p == h.who || p.off || p.human != null) return;
        if (h.who != null) h.who.human = null;
        h.who = p; p.human = h; h.stick = 12;
    }

    /** the best team-mate for a person to have: the one soonest to the ball */
    private void pickFor(Human h, boolean any) {
        Footballer best = null; double bt = 1e9;
        for (int i = 1; i < 11; i++) {
            Footballer p = all[h.side * 11 + i];
            if (p.off || p.human != null && p.human != h || !any && p == h.who) continue;
            double tx = ball.x + ball.vx * .4, tz = ball.z + ball.vz * .4;
            if (owner != null && owner.side != h.side) tx -= dir(h.side) * 1.5;
            double t = p.dist(tx, tz) + (p.x * dir(h.side) > ball.x * dir(h.side) + 1 ? 4 : 0);
            if (t < bt) { bt = t; best = p; }
        }
        give(h, best);
    }

    public void button(Human h, int b, boolean down, double power, int style) { h.style = Math.max(0, Math.min(Kick.STYLES - 1, style)); button(h, b, down, power); }

    public void button(Human h, int b, boolean down, double power) {
        Footballer p = h.who;
        if (p == null) return;
        boolean mine = owner == p || target == p || owner == null && last != null && last.side == h.side && p.dist(ball.x, ball.z) < 9;
        if (phase == Phase.PLAY && down && !mine) {
            if (owner == null || owner.side != h.side) {
                if (b == SHOOT && p.free() && p.tackleCd <= 0) slide(p);
                else if (b == PASS && p.free() && p.tackleCd <= 0) tackle(p);
            }
            if (b == SWITCH) pickFor(h, false);
            return;
        }
        if (down) {
            if (b == SWITCH && owner != p) pickFor(h, false);
            if (b == SKILL && owner == p && p.act == Act.NONE && phase == Phase.PLAY) {
                humanSkill(h, p);
            }
            return;
        }
        if (b <= THROUGH) { h.buf = b; h.bufP = Pitch.clamp(power, 0, 1); h.bufT = 16; }
    }

    // ------------------------------------------------------------------ tricks

    /** the stick, seen from where the player faces, chooses the trick; with the finesse key held there are four more */
    private void humanSkill(Human h, Footballer p) {
        boolean aim = Math.hypot(h.mx, h.mz) > .1;
        double a = aim ? angDiff(Math.atan2(h.mz, h.mx), p.face) : 0, to = p.face + a;
        int q = !aim ? 0 : Math.abs(a) < .6 ? 1 : Math.abs(a) > 2.2 ? 3 : 2;
        double s = q == 2 || q == 3 ? Math.signum(a) : roomSide(p, p.face);
        if (h.finesse) switch (q) {
            case 0 -> trick(p, Act.HEEL, s, p.face);
            case 1 -> trick(p, Act.RAINBOW, s, to);
            case 2 -> trick(p, Act.BALLROLL, s, p.face);
            default -> trick(p, Act.ROULETTE, s, p.face + s * .5);
        } else switch (q) {
            case 0 -> trick(p, Act.FAKE, s, p.face + s * .8);
            case 1 -> trick(p, Act.STEPOVER, s, p.face + s * .55);
            case 2 -> trick(p, Act.ELASTICO, s, p.face + s * 1.0);
            default -> trick(p, Act.DRAGBACK, s, to);
        }
    }

    /** the side with more grass on it */
    private double roomSide(Footballer p, double f) {
        double c = Math.cos(f), n = Math.sin(f);
        double r = nearestOpp(p.side, p.x + c * 2 - n * 2, p.z + n * 2 + c * 2), l = nearestOpp(p.side, p.x + c * 2 + n * 2, p.z + n * 2 - c * 2);
        if (Math.abs(p.z - n * 2 + c * 2) > HW - 1) r = 0;
        if (Math.abs(p.z + n * 2 - c * 2) > HW - 1) l = 0;
        return Math.abs(r - l) < .2 ? rnd.nextBoolean() ? 1 : -1 : r > l ? 1 : -1;
    }

    public boolean trick(Footballer p, Act a, double side, double exit) {
        if (owner != p || p.act != Act.NONE || p.kick != null || p.holding || p.skillCd > 0 || phase != Phase.PLAY || ball.y > .6 || p.dist(ball.x, ball.z) > 1.5) return false;
        p.start(a);
        p.skA = p.face; p.skX = exit; p.skS = side < 0 ? -1 : 1; p.skV = Math.min(p.speed(), 7); p.diveSide = p.skS; p.diveY = 0;
        p.skillRow = p.skillCd > -40 ? p.skillRow + 1 : 0; p.skillCd = a.ticks + 9; p.touchCd = 0;
        p.stamina = Math.max(0, p.stamina - .015);
        return true;
    }

    /** where the ball is during a trick: metres ahead and towards the side it leaves on */
    private static final double[][][] PATH = {
        /* STEPOVER */ {{.55, 0}, {.6, 0}, {.6, 0}, {.62, 0}, {.62, .15}},
        /* ELASTICO */ {{.5, 0}, {.56, -.30}, {.56, -.36}, {.55, .2}, {.5, .6}},
        /* DRAGBACK */ {{.5, .05}, {.48, .1}, {.2, .14}, {-.05, .16}, {-.3, .1}},
        /* RAINBOW  */ {{.4, 0}, {.2, .02}, {-.05, .02}, {-.2, .02}, {-.25, .02}},
        /* BALLROLL */ {{.42, -.18}, {.42, -.05}, {.42, .25}, {.44, .45}, {.5, .3}},
        /* ROULETTE */ {{.45, 0}, {.3, .1}, {.1, .2}, {.2, .2}, {.5, .1}},
        /* HEEL     */ {{.38, .1}, {.15, .08}, {-.08, 0}, {.3, 0}, {.9, 0}},
        /* FAKE     */ {{.5, .1}, {.5, .1}, {.5, .1}, {.5, .3}, {.45, .55}}};

    private void trickBall(Footballer p) {
        double t = Math.min(1, (p.actT + 1.0) / p.act.ticks), q = t * 4; int i = Math.min(3, (int) q); q -= i;
        double[][] w = PATH[p.act.ordinal() - Act.STEPOVER.ordinal()];
        double f = w[i][0] + (w[i + 1][0] - w[i][0]) * q, s = (w[i][1] + (w[i + 1][1] - w[i][1]) * q) * p.skS, c = Math.cos(p.skA), n = Math.sin(p.skA);
        double x = c * f - n * s, z = n * f + c * s, e = Pitch.clamp((t - .7) / .3, 0, 1);
        x += (Math.cos(p.skX) * .62 - x) * e; z += (Math.sin(p.skX) * .62 - z) * e;
        double vx = (p.x + x - ball.x) / DT, vz = (p.z + z - ball.z) / DT, v = Math.hypot(vx, vz), k = v > 13 ? 13 / v : 1;
        ball.vx = vx * k; ball.vz = vz * k; if (ball.y > .3) ball.vy = Math.min(ball.vy, -1);
        ball.rollSpin();
        if (p.act == Act.RAINBOW && p.actT >= 7) {
            // up over the head and down in front again
            double go = Math.max(3.2, p.skV) + 2.9;
            ball.x = p.x - Math.cos(p.skX) * .25; ball.z = p.z - Math.sin(p.skX) * .25; ball.y = .45; ball.onGround = false;
            ball.vx = Math.cos(p.skX) * go; ball.vz = Math.sin(p.skX) * go; ball.vy = 6.5; ball.wx = ball.wy = ball.wz = 0;
            owner = null; target = p; passer = null; offsideArmed = false; touch(p); p.ballCd = 15;
            ev(Ev.KICK, p.side, p.id, .15);
        }
    }

    /** defenders in front of a trick may go the wrong way */
    private void trickTick(Footballer p) {
        if (p.actT == 2 || p.actT == 6) ev(Ev.TOUCH, p.side, p.id, .5);
        if (p.actT >= p.act.ticks - 1) { p.dribX = Math.cos(p.skX); p.dribZ = Math.sin(p.skX); p.touchCd = 0; p.touchA = p.skX; p.burst = 16; p.thinkCd = Math.max(p.thinkCd, 5); }
        if (p.actT != 5 || owner != p) return;
        double edge = switch (p.act) { case ELASTICO -> .10; case RAINBOW -> .12; case STEPOVER -> -.02; case BALLROLL, HEEL -> -.08; case DRAGBACK -> .04; default -> 0; };
        int n = 0;
        for (int i = 0; i < 11; i++) {
            Footballer o = all[(1 - p.side) * 11 + i];
            double d = o.dist(p.x, p.z);
            if (o.off || o.keeper && (o.act != Act.NONE || p.act != Act.FAKE && p.act != Act.ELASTICO) || d > 3.3 || !o.free() || o.act != Act.NONE && o.act != Act.TACKLE || o.fooledCd > 0) continue;
            double off = Math.abs(angDiff(Math.atan2(o.z - p.z, o.x - p.x), p.skA));
            if (p.act == Act.DRAGBACK ? false : off > 1.5) continue;
            double c = .46 + edge + (p.drib - o.def) * .013 - Math.min(3, p.skillRow) * .16 - (o.keeper ? .15 : 0) - (o.human != null ? .22 : 0);
            c *= people(o.side) ? .5 + .5 * grip(p.side) : 1;
            if (rnd.nextDouble() > c) continue;
            n++;
            o.start(Act.STUMBLE); o.fooledCd = 70; o.tackleCd = 20; o.kick = null;
            // he bought the dummy: his weight goes to the side the ball does not
            double sx = -Math.sin(p.skA) * -p.skS, sz = Math.cos(p.skA) * -p.skS;
            o.vx = o.vx * .4 + sx * 2.4; o.vz = o.vz * .4 + sz * 2.4;
            o.diveSide = Math.signum(-Math.sin(o.face) * sx + Math.cos(o.face) * sz + 1e-6);
        }
        if (n > 0) ev(Ev.OOH, p.side, p.id, .45);
    }

    private void trickMove(Footballer p) {
        double t = p.actT / (double) p.act.ticks, k = switch (p.act) { case STEPOVER, ROULETTE -> .85; case ELASTICO -> .9; case FAKE -> .45; case BALLROLL -> .5; case DRAGBACK -> t < .55 ? 0 : 1; case HEEL -> 1.1; default -> 1; };
        boolean out = t > (p.act == Act.DRAGBACK ? .5 : .62);
        double h = out ? p.skX : p.skA, v = Math.max(p.act == Act.DRAGBACK ? 3.4 : out ? 3 : 1.2, p.skV) * k, wx = Math.cos(h) * v, wz = Math.sin(h) * v;
        if (p.act == Act.BALLROLL && t > .15 && t < .8) { wx += -Math.sin(p.skA) * p.skS * 3.4; wz += Math.cos(p.skA) * p.skS * 3.4; }
        double ax = wx - p.vx, az = wz - p.vz, al = Math.hypot(ax, az), max = 15 * DT;
        if (al > max) { ax *= max / al; az *= max / al; }
        p.vx += ax; p.vz += az;
        p.face += Pitch.clamp(angDiff(h, p.face), -.34, .34);
    }

    private void humanTick(Human h) {
        Footballer p = h.who;
        if (p == null || p.off) { if (p != null) p.human = null; h.who = null; pickFor(h, true); return; }
        if (h.stick > 0) h.stick--;
        // follow the ball between team-mates
        if (owner != null && owner.side == h.side && owner != p && owner.human == null && !owner.keeper) give(h, owner);
        else if (owner != null && owner.side == h.side && owner.keeper && owner.holding && owner.human == null) give(h, owner);
        else if (owner == null && target != null && target.side == h.side && target != p && target.human == null) give(h, target);
        else if (p.keeper && owner != p && phase == Phase.PLAY) pickFor(h, false);
        else if ((owner != null && owner.side != h.side || owner == null && last != null && last.side != h.side) && h.stick <= 0 && p.dist(ball.x, ball.z) > 17) pickFor(h, true);
        p = h.who;
        if (phase != Phase.PLAY && phase != Phase.KICKOFF && taker != null && taker.side == h.side && taker.human == null) { give(h, taker); p = h.who; }

        if (h.bufT > 0 && --h.bufT == 0) h.buf = -1;
        if (phase != Phase.PLAY) return;
        boolean moving = Math.hypot(h.mx, h.mz) > 0.1;
        p.sprint = h.sprint && moving && p.stamina > 0.03;
        p.pace01 = moving ? Pitch.clamp(Math.hypot(h.mx, h.mz) * 1.08, .3, 1) : 1; // a stick only half over: a walk
        if (p.kick == null) p.look = Double.NaN;
        if (owner == p) {
            if (moving) { p.dribX = h.mx; p.dribZ = h.mz; } else { p.dribX = p.dribZ = 0; }
            p.tx = p.x + h.mx * 5; p.tz = p.z + h.mz * 5;
            if (h.buf >= 0 && (p.act == Act.NONE || p.act == Act.TRAP) && p.kick == null) { humanKick(h, p); h.buf = -1; }
            if (p.holding && p.keeper && h.buf < 0) p.tx = clampBox(p, p.tx);
        } else {
            p.tx = p.x + h.mx * 5; p.tz = p.z + h.mz * 5;
            boolean ours = owner == null && (target == p || last != null && last.side == h.side && p.dist(ball.x, ball.z) < 5);
            if (ours) {
                int t = intercept(p);
                if (t < PRED) {
                    double ax = px[t] - p.x, az = pz[t] - p.z, al = Math.hypot(ax, az);
                    if (!moving || al > .3 && (ax * h.mx + az * h.mz) / al > -0.2) { p.tx = px[t]; p.tz = pz[t]; p.pace01 = 1; p.sprint = h.sprint || al > 4; }
                }
            } else if (!moving) p.look = Math.atan2(ball.z - p.z, ball.x - p.x);
            if (h.buf >= 0 && owner == null && (ball.y > 1.2 && p.dist(ball.x, ball.z) < 1.4 || h.buf == SHOOT && ball.y > .75 && Math.abs(HL * dir(p.side) - p.x) < 18 && p.dist(ball.x, ball.z) < 1.45)) aerial(p, h);
        }
    }

    private double clampBox(Footballer p, double x) { double d = -dir(p.side); return d * Pitch.clamp(x * d, HL - BOX_X + 1, HL - .5); }

    private void humanKick(Human h, Footballer p) {
        int d = dir(p.side);
        double ix = h.mx, iz = h.mz;
        boolean aim = Math.hypot(ix, iz) > .1;
        if (!aim) { ix = Math.cos(p.face); iz = Math.sin(p.face); }
        double pw = h.bufP;
        if (h.buf == SHOOT && !(p.keeper && p.holding)) {
            double gz = aim ? Pitch.clamp(iz * 1.35, -1, 1) * (POST - 0.45) : Math.signum(p.z == 0 ? 1 : -p.z) * 1.6;
            int st = h.finesse && h.style == Kick.NORMAL ? Kick.PLACED : h.style;
            double height = 0.25 + Math.pow(pw, 1.7) * 2.6, sp = 21 + pw * 11, curl = 0, in = (gz > p.z ? -1 : 1) * d;
            double over = Math.max(0, pw - .85) * .12;
            switch (st) {
                case Kick.PLACED -> { sp = 20 + pw * 6; curl = in * 62; over -= .010; gz = Pitch.clamp(gz * 1.3, -POST + .35, POST - .35); }
                case Kick.KNUCKLE -> { sp = 27 + pw * 8; height = .3 + Math.pow(pw, 1.7) * 2.1; over += .008; }
                case Kick.TRIVELA -> { sp = 21 + pw * 7; curl = -in * 62; over += .004; }
                case Kick.CHIP -> { sp = .93 + pw * .13; over -= .006; }
                case Kick.RABONA -> { sp = 18 + pw * 7; curl = in * 40; over += .014; }
                default -> { }
            }
            shoot(p, gz, height, sp, curl, over, st);
            return;
        }
        double want = 6 + pw * (h.buf == LOB ? 42 : 30);
        Footballer to = null; double bs = 1e9;
        for (int i = 0; i < 11; i++) {
            Footballer q = all[p.side * 11 + i];
            if (q == p || q.off) continue;
            double dx = q.x - p.x, dz = q.z - p.z, l = Math.hypot(dx, dz);
            if (l < 2) continue;
            double a = Math.acos(Pitch.clamp((dx * ix + dz * iz) / l / Math.hypot(ix, iz), -1, 1));
            if (a > 0.85) continue;
            double s = a * 26 + Math.abs(l - want) * (pw < .12 ? .25 : .55);
            // of two team-mates that way, the one the ball can reach
            if (h.buf != LOB) s -= Pitch.clamp(lane(p.side, p.x, p.z, q.x, q.z, Ball.passSpeed(l, 6.5) * .85), -.8, .5) * 15;
            if (s < bs) { bs = s; to = q; }
        }
        Kick k = new Kick();
        k.kind = h.buf == LOB ? Kick.Kind.LOFT : Kick.Kind.GROUND;
        if (to == null) {
            double l = Math.hypot(ix, iz);
            k.tx = p.x + ix / l * want; k.tz = p.z + iz / l * want;
        } else {
            k.to = to; double lead = 0;
            if (h.buf == THROUGH) {
                // as far ahead of the runner as he can still win the race
                double b = -99; lead = .7;
                for (double q = .3; q < 1.35; q += .2) { aimPass(p, k, q); double t = .15 + Math.hypot(k.tx - p.x, k.tz - p.z) / 13, m = Math.min(.5, soonest(1 - p.side, k.tx, k.tz, null) - Math.max(t, timeTo(to, k.tx, k.tz))) + q * .22; if (m > b) { b = m; lead = q; } }
            }
            aimPass(p, k, lead);
        }
        k.err = 0.02; k.style = h.style == Kick.TRIVELA || h.style == Kick.RABONA ? h.style : 0;
        kickWith(p, k);
    }

    // ------------------------------------------------------------------ kicks

    /** where to put a pass so that the receiver meets it; through = into the space ahead of them */
    private void aimPass(Footballer p, Kick k, double through) {
        Footballer r = k.to;
        double x = r.x, z = r.z;
        for (int i = 0; i < 4; i++) {
            double d = Math.hypot(x - ball.x, z - ball.z);
            double t = k.kind == Kick.Kind.LOFT ? 0.6 + d / 19 : 0.2 + d / (Ball.passSpeed(d, 6.5) * 0.8);
            x = r.x + r.vx * t * 0.85; z = r.z + r.vz * t * 0.85;
            if (through > 0) { x += dir(p.side) * through * (3 + 4.5 * t); }
        }
        k.tx = Pitch.clamp(x, -HL + 1, HL - 1); k.tz = Pitch.clamp(z, -HW + 1, HW - 1); k.through = through;
    }

    private void kickWith(Footballer p, Kick k) {
        p.kick = k;
        double d = Math.hypot(k.tx - ball.x, k.tz - ball.z);
        double a = Math.atan2(k.tz - p.z, k.tx - p.x), side = -Math.sin(p.face) * (ball.x - p.x) + Math.cos(p.face) * (ball.z - p.z);
        boolean shot = k.kind == Kick.Kind.SHOT, behind = Math.abs(angDiff(a, p.face)) > 2.15;
        p.foot = side < -.06 ? -1 : 1; p.look = a;
        Act before = p.act;
        if (phase == Phase.THROW) p.start(Act.THROW);
        else if (p.holding) p.start(d > 28 || k.kind != Kick.Kind.GROUND ? Act.GK_KICK : Act.GK_THROW);
        else if (shot && ball.y > .5) p.start(Act.VOLLEY);
        else if (k.style == Kick.RABONA) p.start(Act.RABONA);
        else if (k.style == Kick.TRIVELA) p.start(Act.TRIVELA);
        else if (shot) p.start(k.style == Kick.PLACED ? Act.FINESSE : k.style == Kick.KNUCKLE ? Act.KNUCKLE : k.style == Kick.CHIP ? Act.CHIP : Act.SHOT);
        else if (k.kind == Kick.Kind.GROUND && behind && d < 20 && phase == Phase.PLAY && !p.keeper && (p.human != null || p.drib > 78 && rnd.nextInt(4) == 0)) { p.start(Act.BACKHEEL); p.look = p.face; }
        else if (k.kind == Kick.Kind.GROUND && d < 32) p.start(Act.PASS);
        else p.start(Act.LONG);
        // a ball a stride ahead, or a body turned away, needs a step or two before the leg can swing
        p.wait = 0;
        if (phase != Phase.PLAY || p.holding) return;
        double[] o = kickSpot(p, p.act);
        double need = Math.hypot(ball.x - p.x - o[0], ball.z - p.z - o[1]) / .30, turn = p.act == Act.BACKHEEL ? 0 : (Math.abs(angDiff(a, p.face)) - 1.1) / .33 + 1;
        int w = (int) Math.ceil(Math.max(need, turn)) - p.act.hit;
        if (w > 0) { p.wait = Math.min(w, 5); p.kickAct = p.act; p.act = before == Act.TRAP ? before : Act.NONE; if (p.act == Act.NONE) p.actT = 0; }
    }

    /** where the ball has to lie, seen from the player, for a foot to strike it cleanly */
    private static double[] kickSpot(Footballer p, Act a) {
        double f = a == Act.RABONA ? .14 : a == Act.BACKHEEL ? .10 : a == Act.PASS || a == Act.FINESSE ? .46 : .50, l = p.foot * (a == Act.RABONA ? .28 : .13), c = Math.cos(p.face), n = Math.sin(p.face);
        return new double[]{c * f - n * l, n * f + c * l};
    }

    private void shoot(Footballer p, double gz, double gy, double speed, double curl, double over, int style) {
        Kick k = new Kick(); k.style = style;
        k.kind = Kick.Kind.SHOT;
        k.tx = dir(p.side) * HL; k.tz = gz; k.ty = gy; k.speed = speed; k.curl = curl;
        double press = nearestOpp(p.side, p.x, p.z);
        double turn = Math.abs(angDiff(Math.atan2(k.tz - p.z, k.tx - p.x), p.face));
        k.err = 0.016 + 0.0011 * (100 - p.shot) + (press < 1.6 ? .022 : 0) + p.speed() * .0012 + Math.max(0, turn - .6) * .03 + over;
        if (cpu(p.side)) k.err /= skill(p.side);
        kickWith(p, k);
    }

    /** speed and climb that drop a lofted ball on a spot */
    private static double[] loft(double d, double landY) {
        double el = d < 14 ? 0.75 : d < 30 ? 0.62 : 0.55, lo = 3, hi = 45;
        Ball b = new Ball();
        for (int i = 0; i < 16; i++) {
            double v = (lo + hi) / 2;
            b.set(0, Ball.R, 0); b.vx = v * Math.cos(el); b.vy = v * Math.sin(el); b.wz = v * 1.1;
            for (int s = 0; s < 300; s++) { b.fly(.02); if (b.vy < 0 && b.y < landY) break; }
            if (b.x < d) lo = v; else hi = v;
        }
        return new double[]{lo, el};
    }

    private void strike(Footballer p) {
        Kick k = p.kick;
        p.kick = null;
        if (k == null) return;
        if (!p.holding && phase == Phase.PLAY && (p.dist(ball.x, ball.z) > 1.7 || ball.y > 2.7)) return; // the ball has gone
        if (k.to != null && k.through >= 0 && phase == Phase.PLAY) aimPass(p, k, k.through);
        double bx = ball.x, bz = ball.z;
        double dx = k.tx - bx, dz = k.tz - bz, d = Math.max(.5, Math.hypot(dx, dz)), a = Math.atan2(dz, dx);
        boolean thrown = phase == Phase.THROW, hand = p.act == Act.GK_THROW;
        double str;
        ball.onGround = false; ball.kn = 0;
        if (k.kind == Kick.Kind.SHOT) {
            double gy = k.ty, gz = k.tz, vy = 0, v = k.speed, tgt = Math.abs(k.tx - bx), ez = gz, ey = gy;
            if (tgt < 1) tgt = 1;
            double ang = 0, el = 0;
            if (k.style == Kick.CHIP) {
                // lifted over the keeper and down again under the bar
                double dd = Math.hypot(tgt, gz - bz);
                double[] l = loft((dd + .3) * v, 1.35); ang = Math.atan2(gz - bz, tgt); el = l[1]; v = l[0];
            } else for (int i = 0; i < 7; i++) {
                ang = Math.atan2(ez - bz, tgt);
                el = Math.atan2(ey - ball.y, Math.hypot(tgt, ez - bz)) ;
                sim.copy(ball);
                sim.onGround = false;
                launch(sim, ang, el, v, k.curl);
                double lx = 0, sx = sim.x;
                for (int s = 0; s < 400; s++) {
                    sim.fly(.01);
                    if (sim.y < Ball.R) { sim.y = Ball.R; if (sim.vy < 0) sim.vy *= -.5; }
                    lx = sim.x - sx; if (lx >= tgt) break;
                }
                ez += (gz - sim.z) * .9; ey += (gy - sim.y) * .9;
                ey = Pitch.clamp(ey, 0, 30);
            }
            ang += gauss(k.err); el = Math.max(0.01, el + gauss(k.err * .75) + k.err * .25);
            launch(ball, ang, el, v, k.curl);
            if (k.style == Kick.CHIP) ball.wz = v * 1.1;
            if (k.style == Kick.KNUCKLE) { ball.wz = ball.wy = 0; ball.kn = .001; ball.kp = rnd.nextDouble() * 6.28; }
            if (dir(p.side) < 0) { ball.vx = -ball.vx; ball.wy = -ball.wy; ball.wz = -ball.wz; }
            shots[p.side]++; shotLive = true; shotSide = p.side; lastShotT = tick;
            target = null; passer = null;
            str = v / 30;
        } else {
            double err = gauss(k.err + .012 + (100 - p.pass) * .0009);
            a += err;
            if (thrown || hand) {
                double v = Math.min(thrown ? 15 : 21, 6 + d * .55), el = thrown ? .32 : .16;
                ball.set(bx, ball.y, bz);
                ball.vx = v * Math.cos(a) * Math.cos(el); ball.vz = v * Math.sin(a) * Math.cos(el); ball.vy = v * Math.sin(el);
                str = .1;
            } else if (k.kind == Kick.Kind.GROUND) {
                double v = Math.min(27, Ball.passSpeed(d, k.speed > 0 ? k.speed : 6.5) * (1 + gauss(.03)));
                ball.y = Math.max(Ball.R, Math.min(ball.y, .3));
                ball.vx = v * Math.cos(a); ball.vz = v * Math.sin(a); ball.vy = 0;
                ball.rollSpin(); ball.onGround = true;
                str = v / 40;
            } else {
                double[] l = loft(d * (1 + gauss(.02 + (100 - p.pass) * .0008)), k.ty > 0 ? k.ty : Ball.R);
                ball.vx = l[0] * Math.cos(a) * Math.cos(l[1]); ball.vz = l[0] * Math.sin(a) * Math.cos(l[1]); ball.vy = l[0] * Math.sin(l[1]);
                double w = l[0] * 1.1; // backspin
                ball.wx = -Math.sin(a) * w; ball.wz = Math.cos(a) * w; ball.wy = 0;
                if (k.style == Kick.TRIVELA) { // bent with the outside of the boot, aimed off so that it still arrives
                    ball.wy = (rnd.nextBoolean() ? 1 : -1) * 45;
                    sim.copy(ball); for (int i = 0; i < 300 && (sim.vy > 0 || sim.y > .3); i++) sim.fly(.02);
                    double e = Math.atan2(sim.z - bz, sim.x - bx) - a, vx = ball.vx, vz = ball.vz, c = Math.cos(-e), n = Math.sin(-e);
                    ball.vx = vx * c - vz * n; ball.vz = vx * n + vz * c;
                }
                str = l[0] / 32;
            }
            passes[p.side]++;
            passer = p; target = k.to; shotLive = false;
            if (phase == Phase.PLAY && !p.keeper && p.fx > -.65 && k.kind == Kick.Kind.GROUND && d < 24 && rnd.nextInt(p.fx > -.1 ? 2 : 5) == 0) p.goT = 34 + rnd.nextInt(16);
        }
        boolean fromHand = p.holding; kickT = tick;
        p.holding = false;
        owner = null;
        touch(p);
        p.ballCd = 12;
        if (!thrown && !hand) ev(Ev.KICK, p.side, p.id, str);
        else ev(Ev.TOUCH, p.side, p.id, .5);
        // who is offside at this moment
        offsideArmed = phase == Phase.PLAY && !fromHand || phase == Phase.FREEKICK;
        double line = offsideLine(p.side);
        for (int i = 0; i < 11; i++) {
            Footballer q = all[p.side * 11 + i];
            offside[q.id] = offsideArmed && q != p && !q.off && q.x * dir(p.side) > line + 0.35;
        }
        if (phase != Phase.PLAY) { phase = Phase.PLAY; phaseT = 0; taker = null; }
        predict();
    }

    /** in the attacking frame (+x towards the goal) */
    private static void launch(Ball b, double ang, double el, double v, double curl) {
        b.vx = v * Math.cos(el) * Math.cos(ang); b.vz = v * Math.cos(el) * Math.sin(ang); b.vy = v * Math.sin(el);
        b.kn = 0; b.wx = 0; b.wy = curl; b.wz = v * .5; // some backspin holds a driven ball up
    }

    private void touch(Footballer p) {
        if (last != p) { before = last; last = p; }
    }

    // ------------------------------------------------------------------ tackles

    private void tackle(Footballer p) { p.start(Act.TACKLE); p.tackleCd = 22; p.look = Math.atan2(ball.z - p.z, ball.x - p.x); }

    private void slide(Footballer p) {
        p.start(Act.SLIDE); p.tackleCd = 46;
        double a = Math.atan2(ball.z + ball.vz * .15 - p.z, ball.x + ball.vx * .15 - p.x);
        if (p.dist(ball.x, ball.z) > 6) a = p.face;
        p.face = a;
        double v = Math.max(6.2, Math.min(8.5, p.speed() + 1.6));
        p.vx = Math.cos(a) * v; p.vz = Math.sin(a) * v;
    }

    private void tackleTick(Footballer p) {
        boolean sl = p.act == Act.SLIDE;
        if (sl ? p.actT < 2 || p.actT > 13 : p.actT < 2 || p.actT > 6) return;
        double reach = sl ? 1.25 : 1.05;
        double fx = p.x + Math.cos(p.face) * (sl ? .7 : .35), fz = p.z + Math.sin(p.face) * (sl ? .7 : .35);
        double bd = Math.hypot(ball.x - fx, ball.z - fz);
        Footballer o = owner;
        if (o != null && o.side != p.side && !o.holding) {
            double od = Math.hypot(o.x - fx, o.z - fz);
            boolean behind = Math.abs(angDiff(p.face, o.face)) < 0.8;
            if (bd < reach && ball.y < .7) {
                double c = (people(p.side) ? .85 : .5) + (p.def - o.drib) * .012 + (sl ? .12 : 0) - (behind ? .28 : 0) - (o.act.skill() ? .32 : 0);
                if (rnd.nextDouble() < c * .6) {
                    owner = null; touch(p); p.ballCd = sl ? 14 : 0; o.ballCd = 16; o.touchCd = 0; o.kick = null;
                    if (o.act.kick() || o.act.skill()) o.start(Act.NONE);
                    double a = p.face + gauss(.5), v = sl ? 7 + rnd.nextDouble() * 5 : 2.5;
                    ball.vx = Math.cos(a) * v; ball.vz = Math.sin(a) * v; ball.vy = sl ? 1.2 : 0; ball.rollSpin();
                    target = null; shotLive = false; passer = null;
                    ev(Ev.KICK, p.side, p.id, .25);
                    if (sl && od < .8) o.start(Act.FALL);
                    p.actT = Math.max(p.actT, sl ? 14 : 7);
                    return;
                }
                if (sl && rnd.nextDouble() < .5) p.actT = 14;
            }
            if (od < (sl ? .75 : .5) && rnd.nextDouble() < (sl ? (behind ? .38 : .16) : behind ? .035 : .012)) foul(p, o, sl, behind);
        } else if (o == null && bd < reach && ball.y < .8 && p.ballCd <= 0) {
            touch(p); p.ballCd = 10; target = null; passer = null; shotLive = false;
            double a = p.face + gauss(.3), v = sl ? 9 : 3;
            ball.vx = Math.cos(a) * v; ball.vz = Math.sin(a) * v; ball.rollSpin();
            ev(Ev.KICK, p.side, p.id, .25);
            p.actT = Math.max(p.actT, sl ? 14 : 7);
        }
    }

    private void foul(Footballer p, Footballer on, boolean sl, boolean behind) {
        fouls[p.side]++;
        on.start(Act.FALL); on.kick = null;
        ev(Ev.FOUL, p.side, p.id, 0);
        ev(Ev.WHISTLE, p.side, p.id, 0);
        double q = rnd.nextDouble();
        double near = HL - Math.abs(on.x);
        boolean yel = q < (sl ? behind ? .75 : .35 : .12), red = sl && behind && q < .06;
        if (red || yel && p.yellow > 0) {
            if (!red) { yellows[p.side]++; }
            reds[p.side]++; p.off = true; ev(Ev.RED, p.side, p.id, 0);
            if (p.human != null) { Human h = p.human; p.human = null; h.who = null; }
            p.x = 0; p.z = HW + 3.6; p.vx = p.vz = 0; p.start(Act.NONE); p.kick = null;
        } else if (yel) { p.yellow++; yellows[p.side]++; ev(Ev.YELLOW, p.side, p.id, near); }
        boolean pen = inBox(on.x, on.z, dir(on.side));
        if (pen) ev(Ev.PENALTY, on.side, on.id, 0);
        restart(pen ? Phase.PENALTY : Phase.FREEKICK, on.side, pen ? dir(on.side) * (HL - SPOT) : Pitch.clamp(on.x, -HL + 3, HL - 3), pen ? 0 : Pitch.clamp(on.z, -HW + 1, HW - 1));
    }

    // ------------------------------------------------------------------ phases

    private void restart(Phase ph, int side, double x, double z) {
        phase = ph; phaseT = 0; restartSide = side; spotX = x; spotZ = z;
        waitingKick = false; shotLive = false; target = null; passer = null; offsideArmed = false;
        if (owner != null) { owner.holding = false; owner = null; }
        for (Footballer p : all) { p.kick = null; p.holding = false; if (p.act.ordinal() <= Act.HEADER.ordinal() || p.act == Act.TACKLE) p.start(p.act == Act.NONE ? Act.NONE : p.act); p.dribX = p.dribZ = 0; }
        Footballer t = null; double b = 1e9;
        if (ph == Phase.GOALKICK) t = keeper(side);
        else if (ph == Phase.PENALTY) { for (int i = 1; i < 11; i++) { Footballer p = all[side * 11 + i]; if (!p.off && -p.shot < b) { b = -p.shot; t = p; } } }
        else for (int i = 1; i < 11; i++) {
            Footballer p = all[side * 11 + i];
            if (p.off) continue;
            double d = p.dist(x, z) + (ph == Phase.CORNER ? (p.fx > .4 || p.fx < -.5 ? 25 : 0) : ph == Phase.FREEKICK && HL - x * dir(side) < 30 ? (100 - p.shot) * .6 : 0) + (p.act == Act.FALL ? 6 : 0);
            if (d < b) { b = d; t = p; }
        }
        taker = t;
        for (Human h : humans) h.buf = -1;
    }

    private void toKickoff(int side, boolean now) {
        phase = Phase.KICKOFF; phaseT = 0; restartSide = side; spotX = spotZ = 0; owner = null; target = null; passer = null; shotLive = false;
        ball.set(0, Ball.R, 0);
        for (Footballer p : all) {
            if (p.off) continue;
            p.start(Act.NONE); p.kick = null; p.holding = false; p.vx = p.vz = 0; p.y = 0; p.ballCd = 0;
            int d = dir(p.side);
            double x = p.keeper ? -HL + 2 : Math.min(-1.2, p.fx * 21 - 13), z = p.fz * 26;
            if (Math.hypot(x, z) < CIRCLE + .5) x = -CIRCLE - .7;
            p.x = x * d; p.z = z * d; p.face = d > 0 ? 0 : Math.PI;
        }
        int base = side * 11, d = dir(side);
        Footballer a = all[base + 9], b = all[base + 7];
        if (a.off) a = all[base + 8];
        if (a.off) a = all[base + 6];
        if (b.off) b = all[base + 5];
        a.x = -d * .55; a.z = 0.1; b.x = -d * 6; b.z = -3 * d;
        taker = a;
        for (Human h : humans) { h.buf = -1; if (h.who == null) pickFor(h, true); if (h.side == side && taker.human == null) give(h, taker); }
        predict();
    }

    private void phaseTick() {
        phaseT++;
        switch (phase) {
            case PLAY -> clock++;
            case KICKOFF -> {
                if (phaseT == 30) { ev(Ev.WHISTLE, restartSide, -1, 0); ev(Ev.KICKOFF, restartSide, -1, 0); }
                if (phaseT > 34 && taker.kick == null) {
                    Human h = taker.human;
                    if (h == null || h.buf >= 0 || phaseT > 160) {
                        if (h != null) h.buf = -1;
                        Kick k = new Kick(); k.kind = Kick.Kind.GROUND; k.to = all[restartSide * 11 + 7];
                        if (k.to.off || k.to == taker) k.to = all[restartSide * 11 + 5];
                        aimPass(taker, k, 0); kickWith(taker, k);
                    }
                }
            }
            case GOAL -> {
                if (phaseT >= 230) {
                    toKickoff(1 - scorer.side == 0 ? 0 : 1, false);
                    // the side that let it in kicks off; an own goal counts for the other side
                    if (restartSide == goalFor) toKickoff(1 - goalFor, false);
                }
            }
            case HALFTIME -> {
                if (phaseT >= 200) { half = 2; clock = 0; toKickoff(nextKickSide, true); for (Footballer p : all) p.stamina = Math.min(1, p.stamina + .3); }
            }
            case FULLTIME -> { }
            default -> setPiece();
        }
        if (phase == Phase.PLAY && clock >= halfTicks + added) {
            // not in the middle of an attack
            boolean danger = Math.abs(ball.x) > 28 || shotLive;
            if (!danger || clock > halfTicks + added + 200) {
                ev(Ev.WHISTLE_LONG, -1, -1, 0);
                phaseT = 0; owner = null; for (Footballer p : all) { p.kick = null; p.holding = false; }
                if (half == 1) { phase = Phase.HALFTIME; ev(Ev.HALFTIME, -1, -1, 0); }
                else {
                    phase = Phase.FULLTIME; ev(Ev.FULLTIME, -1, -1, 0);
                    for (Footballer p : all) if (!p.off) p.start(goals[p.side] > goals[1 - p.side] ? (p.slot % 2 == 0 ? Act.JOY_FIST : Act.JOY_PLANE) : goals[p.side] < goals[1 - p.side] ? Act.SAD : Act.NONE);
                }
            }
        }
    }
    public int goalFor;

    private void setPiece() {
        // the ball is fetched and put on its spot
        if (phaseT < 26) return;
        double d = dir(restartSide);
        if (phaseT == 26) { ball.set(spotX, Ball.R, spotZ); ball.onGround = true; predict(); }
        Footballer t = taker;
        if (t == null || t.off) { restart(phase, restartSide, spotX, spotZ); return; }
        ball.set(spotX, Ball.R, spotZ); ball.onGround = true;
        double back = phase == Phase.PENALTY ? 2.4 : phase == Phase.THROW ? 0 : 1.1;
        double ax = phase == Phase.CORNER ? spotX + Math.signum(spotX) * .5 : spotX - d * back * (phase == Phase.THROW ? 0 : 1);
        double az = phase == Phase.CORNER ? spotZ + Math.signum(spotZ) * .5 : phase == Phase.THROW ? spotZ + Math.signum(spotZ) * .25 : spotZ;
        boolean there = t.dist(ax, az) < .5;
        if (t.kick == null) { t.tx = ax; t.tz = az; t.sprint = t.dist(ax, az) > 6; t.pace01 = 1; }
        if (!there && phaseT > 150) { t.x = ax; t.z = az; there = true; }
        if (there && phase == Phase.THROW) { t.holding = true; owner = t; }
        int ready = phase == Phase.THROW ? 50 : phase == Phase.PENALTY ? 110 : 75;
        if (t.holding && phase == Phase.THROW) { ball.set(t.x - Math.cos(t.face) * .1, 2.1, t.z - Math.sin(t.face) * .1); }
        if (!there && t.kick == null) return;
        if (t.kick == null) {
            t.look = phase == Phase.THROW ? Math.atan2(-Math.signum(spotZ), d * .2) : phase == Phase.CORNER ? Math.atan2(-spotZ, d * (HL - 9) - spotX) : Math.atan2(-spotZ, d * HL - spotX);
            if (t.human != null) {
                Human h = t.human;
                if (Math.hypot(h.mx, h.mz) > .1) t.look = Math.atan2(h.mz, h.mx);
                if (phaseT > ready - 25 && h.buf >= 0) { humanKick(h, t); h.buf = -1; }
                else if (phaseT > ready + 260) aiRestart(t);
            } else if (phaseT > ready) aiRestart(t);
            if (phase == Phase.PENALTY && phaseT == ready - 20) ev(Ev.WHISTLE, -1, -1, 0);
        }
        // the run-up is the kick itself
        if (t.kick != null && phase != Phase.THROW && t.actT < t.act.hit) { t.x += (spotX - Math.cos(t.look) * .48 - t.x) * .5; t.z += (spotZ - Math.sin(t.look) * .48 - t.z) * .5; }
    }

    private void aiRestart(Footballer t) {
        int d = dir(t.side);
        double goal = Math.hypot(d * HL - t.x, t.z);
        if (phase == Phase.PENALTY) { shoot(t, (rnd.nextBoolean() ? 1 : -1) * (2.3 + rnd.nextDouble() * 1), .3 + rnd.nextDouble() * 1.6, 25 + rnd.nextDouble() * 4, 0, .012, rnd.nextInt(5) == 0 && t.shot > 80 ? Kick.CHIP : rnd.nextInt(3) == 0 ? Kick.PLACED : 0); if (t.kick != null && t.kick.style == Kick.CHIP) { t.kick.speed = 1; t.kick.tz *= .1; } return; }
        if (phase == Phase.FREEKICK && goal < 29 && Math.abs(t.z) < 17) {
            double s = t.z > 0 ? -1 : 1;
            if (rnd.nextBoolean()) s = -s;
            shoot(t, s * (2.4 + rnd.nextDouble() * .9), 1.3 + rnd.nextDouble() * .9, 23 + rnd.nextDouble() * 3, -s * d * 55, .008, Kick.PLACED);
            return;
        }
        if (phase == Phase.CORNER || phase == Phase.FREEKICK && t.x * d > 22) {
            Kick k = new Kick(); k.kind = Kick.Kind.LOFT; k.ty = 1.9;
            Footballer b = null; double bs = -1e9;
            for (int i = 1; i < 11; i++) {
                Footballer q = all[t.side * 11 + i];
                if (q == t || q.off || q.x * d < HL - 19) continue;
                double s = nearestOpp(t.side, q.x, q.z) + rnd.nextDouble() * 3 - Math.abs(q.z) * .1;
                if (s > bs) { bs = s; b = q; }
            }
            if (b != null) { k.to = b; k.tx = b.x + d * .8; k.tz = b.z; kickWith(t, k); return; }
        }
        Option o = bestPass(t, phase == Phase.THROW ? 20 : 60, phase == Phase.THROW);
        if (o != null) { kickWith(t, o.k); return; }
        Kick k = new Kick();
        k.kind = Kick.Kind.LOFT; k.tx = t.x + d * (phase == Phase.THROW ? 10 : 38); k.tz = t.z * .6; kickWith(t, k);
    }

    // ------------------------------------------------------------------ the main tick

    public void tick() {
        tick++;
        phaseTick();
        predict();
        for (Human h : new ArrayList<>(humans)) humanTick(h);
        ai();
        for (Footballer p : all) if (!p.off) move(p);
        separate();
        for (Footballer p : all) if (!p.off) actions(p);
        if (owner != null) dribble(owner);
        physics();
        if (phase == Phase.PLAY) { contacts(); if (phase == Phase.PLAY) outOfPlay(); if (owner != null) poss[owner.side]++; }
        else if (phase == Phase.GOAL || phase == Phase.HALFTIME || phase == Phase.FULLTIME) ballPosts();
    }

    private void ballPosts() { }

    private void predict() {
        sim.copy(ball);
        for (int i = 0; i < PRED; i++) {
            px[i] = sim.x; py[i] = sim.y; pz[i] = sim.z;
            for (int s = 0; s < 3; s++) { sim.fly(DT / 3); sim.ground(0, DT / 3, .62, 1); }
        }
    }

    /** first tick at which a player can be at the ball, PRED when never */
    private int intercept(Footballer p) {
        for (int i = 0; i < PRED; i++) {
            if (py[i] > (p.keeper ? 2.3 : 1.5)) continue;
            if (Math.abs(px[i]) > HL + .5 || Math.abs(pz[i]) > HW + .5) return PRED;
            if (timeTo(p, px[i], pz[i]) <= i * DT) return i;
        }
        return PRED;
    }

    private void physics() {
        if (owner != null && owner.holding) {
            Footballer p = owner;
            if (phase != Phase.THROW) {
                double f = p.act == Act.DIVE ? .2 : .38;
                double h = p.act == Act.DIVE ? .45 : p.act == Act.GK_KICK && p.actT > 3 ? Math.max(.3, 1.05 - (p.actT - 3) * .15) : 1.15;
                ball.set(p.x + Math.cos(p.face) * f, p.y + h, p.z + Math.sin(p.face) * f);
            }
            return;
        }
        if (phase != Phase.PLAY && phase != Phase.GOAL && phaseT > 26 && phase.ordinal() < Phase.GOAL.ordinal()) return;
        ball.clearHits();
        for (int s = 0; s < 8; s++) {
            Pitch.step(ball, DT / 8);
            if (phase == Phase.PLAY && Pitch.inGoal(ball)) goal();
        }
        if (ball.bounceHit > 1.6) ev(Ev.BOUNCE, -1, -1, Math.min(1, ball.bounceHit / 12));
        if (ball.postHit > 3) { ev(Ev.POST, -1, -1, Math.min(1, ball.postHit / 20)); if (shotLive) ev(Ev.OOH, shotSide, -1, 1); }
        if (ball.netHit > 1.5) ev(Ev.NET, -1, -1, ball.netHit);
    }

    private void goal() {
        int side = ball.x * dir(0) > 0 ? 0 : 1;
        goals[side]++; goalFor = side;
        Footballer s = last;
        // a deflection by the other side still belongs to the one who shot
        if (s != null && s.side != side && before != null && before.side == side && shotSide == side && tick - lastShotT < 50) s = before;
        if (s == null) s = all[side * 11 + 9];
        scorer = s;
        if (shotSide == side && tick - lastShotT < 80) onTarget[side]++;
        shotLive = false; owner = null; target = null; passer = null;
        scorers.add((s.side == side ? side : side) + "|" + s.name + (s.side != side ? " (k.k.)" : "") + "|" + Math.min(minute() + 1, half == 1 ? 45 : 90));
        phase = Phase.GOAL; phaseT = 0;
        ev(Ev.WHISTLE, side, -1, 0);
        ev(Ev.GOAL, side, s.id, minute());
        for (Footballer p : all) {
            p.kick = null; p.holding = false;
            if (p.off) continue;
            if (p.side != side) { if (p.act != Act.DIVE) p.start(rnd.nextInt(3) == 0 ? Act.SAD : Act.NONE); }
            else p.start(Act.NONE);
        }
        scorer.runT = 0;
    }

    // ------------------------------------------------------------------ bodies

    private void move(Footballer p) {
        if (p.ballCd > 0) p.ballCd--;
        if (p.touchCd > 0) p.touchCd--;
        if (p.tackleCd > 0) p.tackleCd--;
        if (p.skillCd > -99) p.skillCd--;
        if (p.burst > 0) p.burst--;
        if (p.goT > 0) p.goT--;
        if (p.fooledCd > 0) p.fooledCd--;
        p.touched = false;
        if (p.act == Act.SLIDE) {
            double k = p.actT < 9 ? .97 : .82; p.vx *= k; p.vz *= k;
        } else if (p.act == Act.FALL) { p.vx *= .84; p.vz *= .84; }
        else if (p.act == Act.STUMBLE) { p.vx *= .88; p.vz *= .88; }
        else if (p.act == Act.BICYCLE || p.act == Act.DIVING) { double k = p.actT < 9 ? .97 : .8; p.vx *= k; p.vz *= k; }
        else if (p.act.skill()) trickMove(p);
        else if (p.headed) p.face += Pitch.clamp(angDiff(p.skA, p.face), -.42, .42) * .9;
        else if (p.act == Act.DIVE) {
            if (p.y <= 0 && p.actT > 6) { p.vx *= .8; p.vz *= .8; }
        } else if (p.act == Act.JOY_SLIDE && p.actT > 14) { double k = p.actT < 40 ? .955 : .8; p.vx *= k; p.vz *= k; }
        else {
            double dx = p.tx - p.x, dz = p.tz - p.z, d = Math.sqrt(dx * dx + dz * dz);
            double top = p.top() * p.pace01;
            if (cpu(p.side)) top *= Math.min(1.01, .86 + .14 * skill(p.side));
            if (owner == p) top *= p.human != null ? .96 : p.sprint ? .90 : .92;
            boolean kicking = p.kick != null;
            if (kicking) top *= p.act == Act.NONE ? .85 : .62;
            if (p.act == Act.THROW || p.act == Act.CATCH || p.act == Act.GK_THROW || p.act == Act.SAD || p.act == Act.JOY_FIST || p.act == Act.JOY_FLIP || p.act == Act.JOY_SKY || p.act == Act.HEADER) top *= .12;
            if (p.act == Act.TACKLE) top *= .75;
            double want = d < .12 ? 0 : Math.min(top, d * 3.2);
            double wx = d < 1e-6 ? 0 : dx / d * want, wz = d < 1e-6 ? 0 : dz / d * want;
            double ax = wx - p.vx, az = wz - p.vz, al = Math.sqrt(ax * ax + az * az);
            // turning at full speed is slow, standing starts are quick
            double max = (want < p.speed() ? 13 : 9.5 - p.speed() * .35) * DT * (owner == p ? .8 + p.drib * .003 : 1);
            if (al > max) { ax *= max / al; az *= max / al; }
            p.vx += ax; p.vz += az;
            double f = !Double.isNaN(p.look) ? p.look : p.speed() > .6 ? Math.atan2(p.vz, p.vx) : p.face;
            double turn = Pitch.clamp(angDiff(f, p.face), -.42, .42);
            p.face += turn * .8;
        }
        p.x += p.vx * DT; p.z += p.vz * DT;
        p.x = Pitch.clamp(p.x, -BOARD_X + .5, BOARD_X - .5); p.z = Pitch.clamp(p.z, -BOARD_Z + .5, BOARD_Z - .5);
        // nobody walks through the net
        if (Math.abs(p.x) > HL + .1 && Math.abs(p.x) < HL + NET + .3 && Math.abs(p.z) < POST + .3) p.x = Math.signum(p.x) * (HL + .1);
        if (p.y > 0 || p.vy > 0) { p.vy -= 9.81 * DT; p.y += p.vy * DT; if (p.y <= 0) { p.y = 0; p.vy = 0; } }
        double sp = p.speed();
        if (phase == Phase.PLAY) p.stamina = Pitch.clamp(p.stamina + (sp > 6.2 ? -.0011 : sp > 4 ? .0004 : .0012), 0, 1);
    }

    private void separate() {
        for (int i = 0; i < 22; i++) for (int j = i + 1; j < 22; j++) {
            Footballer a = all[i], b = all[j];
            if (a.off || b.off || a.act == Act.SLIDE || b.act == Act.SLIDE || a.act == Act.FALL || b.act == Act.FALL) continue;
            double dx = b.x - a.x, dz = b.z - a.z, d = Math.sqrt(dx * dx + dz * dz), min = .62;
            if (d < min && d > 1e-6) {
                double q = (min - d) / 2 / d;
                double wa = a.keeper && a.holding ? 0 : 1, wb = b.keeper && b.holding ? 0 : 1;
                a.x -= dx * q * wa; a.z -= dz * q * wa; b.x += dx * q * wb; b.z += dz * q * wb;
            }
        }
    }

    private void actions(Footballer p) {
        if (p.kick != null && (p.act == Act.NONE || p.act == Act.TRAP)) {
            if (owner != p) p.kick = null;
            else if (--p.wait <= 0) p.start(p.kickAct);
        }
        if (p.act != Act.HEADER) p.headed = false;
        if (p.act == Act.NONE) return;
        p.actT++;
        if (p.act == Act.TACKLE || p.act == Act.SLIDE) { if (phase == Phase.PLAY) tackleTick(p); }
        if (p.act.skill()) trickTick(p);
        if (p.act == Act.HEADER && p.headed && p.actT > p.act.hit) { p.headed = false; if (phase == Phase.PLAY && owner == null && p.dist(ball.x, ball.z) < .75 && ball.y > 1.1 && ball.y < 3) aerial(p, p.human); }
        if (p.kick != null && p.wait <= 0 && p.actT > p.act.hit) strike(p); // one tick with the boot on the ball, then it goes
        if (p.actT >= p.act.ticks) {
            if (p.act == Act.FALL && p.actT < p.act.ticks) return;
            p.start(Act.NONE); p.look = Double.NaN;
        }
    }

    /** the feet push the ball on with every step: it leaves the boot, runs ahead and is caught up with as the other foot comes through */
    private void dribble(Footballer p) {
        if (p.holding || phase == Phase.THROW) return;
        double dx = ball.x - p.x, dz = ball.z - p.z, d = Math.hypot(dx, dz);
        if (d > 2.6 || ball.y > 1.6) { owner = null; p.kick = null; if (p.act.skill()) p.start(Act.NONE); return; }
        // where the ball lay beside the player a tick ago
        double rx = ball.x - (p.x - p.vx * DT), rz = ball.z - (p.z - p.vz * DT);
        if (p.kick != null) {
            // it comes to the foot just as the leg swings through
            boolean run = p.wait > 0; Act a = run ? p.kickAct : p.act;
            double[] o = kickSpot(p, a);
            int n = Math.max(1, run ? p.wait + a.hit : a.hit - p.actT + 1);
            carry(p, rx, rz, rx + (o[0] - rx) / n, rz + (o[1] - rz) / n, .5);
            return;
        }
        if (p.act.skill()) { trickBall(p); return; }
        if (d > 1.35) return;
        double sp = p.speed(), ux = p.dribX, uz = p.dribZ;
        if (sp < .8 && Math.hypot(ux, uz) < .1) {
            double gx = Math.cos(p.face) * .42, gz = Math.sin(p.face) * .42; p.touchA = p.face; p.touchCd = 0;
            carry(p, rx, rz, rx + (gx - rx) * .3, rz + (gz - rz) * .3, .16);
            return;
        }
        double want = Math.hypot(ux, uz) < .1 ? p.face : Math.atan2(uz, ux), turn = angDiff(want, p.touchA);
        if (p.touchCd <= 0 || Math.abs(turn) > .5 && p.touchN - p.touchCd >= 3) {
            // as long as a step lasts at this speed
            p.touchN = (int) Pitch.clamp(Math.round((1.02 + .375 * sp) / Math.max(1, sp) * 10), 4, 8); p.touchCd = p.touchN;
            p.touchFoot = -p.touchFoot; p.touched = true; touch(p);
            ev(Ev.TOUCH, p.side, p.id, Math.min(1, sp / 9));
        }
        p.touchA += Pitch.clamp(turn, -.38, .38);
        double q = Math.min(1, (p.touchN - p.touchCd + 1) / (double) p.touchN), near = .46 + Math.min(.12, sp * .02), loose = sp * (p.sprint ? .085 : .035) * (1.25 - p.drib * .004) * (1 + Math.abs(turn) * .3);
        double f = near + loose * Math.sin(Math.PI * q), l = -Math.cos(Math.PI * q) * .09 * p.touchFoot, c = Math.cos(p.touchA), n = Math.sin(p.touchA);
        double gx = c * f - n * l, gz = n * f + c * l;
        carry(p, rx, rz, rx + (gx - rx) * .8, rz + (gz - rz) * .8, .32);
    }

    /** moves the ball beside a player from one place to another in this tick, no faster than a foot can push it */
    private void carry(Footballer p, double rx, double rz, double gx, double gz, double max) {
        double x = gx - rx, z = gz - rz, l = Math.hypot(x, z), k = l > max ? max / l : 1;
        ball.vx = p.vx + x * k / DT; ball.vz = p.vz + z * k / DT;
        if (ball.y > .35) ball.vy = Math.min(ball.vy, -2.5); else if (ball.y > Ball.R + .02) ball.vy = Math.min(ball.vy, -.8); else ball.vy = 0;
        ball.rollSpin();
    }

    // ------------------------------------------------------------------ meeting the ball

    private void take(Footballer p) {
        if (last != null && last.side != p.side && phase == Phase.PLAY) lostT[last.side] = tick;
        if (offsideArmed && last != null && last.side == p.side && offside[p.id]) {
            offs[p.side]++;
            ev(Ev.OFFSIDE, p.side, p.id, 0); ev(Ev.WHISTLE, p.side, p.id, 0);
            restart(Phase.FREEKICK, 1 - p.side, p.x, Pitch.clamp(p.z, -HW + 1, HW - 1));
            return;
        }
        if (passer != null && passer.side == p.side && passer != p) passOk[p.side]++;
        if (passer == null && shotLive && p.side != shotSide && !p.keeper) shotLive = false;
        passer = null; target = null; offsideArmed = false; shotLive = false;
        owner = p; p.touchCd = 0; p.thinkCd = 5 + rnd.nextInt(5); p.runT = 0;
        p.dribX = p.vx; p.dribZ = p.vz; p.touchA = Math.atan2(ball.z - p.z, ball.x - p.x);
        touch(p);
    }

    private void contacts() {
        double v = ball.speed();
        // the ball at a dribbler's feet can be nicked away
        if (owner != null) {
            Footballer o = owner;
            if (o.holding) return;
            double od = o.dist(ball.x, ball.z);
            for (int i = 0; i < 11; i++) {
                Footballer q = all[(1 - o.side) * 11 + i];
                if (q.off || !q.free() || q.ballCd > 0 || q.act == Act.TACKLE) continue;
                double d = q.dist(ball.x, ball.z);
                if (d < .62 && d < od * .85 && ball.y < .8) {
                    double c = .11 + (q.def - o.drib) * .003 + (q.keeper ? .4 : 0) - (o.act.skill() ? .09 : 0);
                    c *= people(o.side) ? grip(q.side) * .8 : people(q.side) ? 1.6 : 1;
                    if (rnd.nextDouble() < c) { o.ballCd = 14; o.kick = null; owner = null; take(q); if (q.keeper && inBox(q.x, q.z, -dir(q.side))) { catchIt(q, false); } return; }
                }
            }
            return;
        }
        ready();
        Footballer best = null; double bd = 1e9;
        for (Footballer p : all) {
            if (p.off || p.ballCd > 0) continue;
            if (p.keeper && keeperMeets(p, v)) return;
            if (!p.free() || p.act.air()) continue;
            double d = p.dist(ball.x, ball.z);
            double reach = (ball.y < 1.1 ? .64 : .55) + (target == p ? .08 : 0) + Math.min(.12, v * .006);
            if (ball.y > 1.75 + (p.y > 0 ? .5 : 0) || d > reach) continue;
            if (d < bd) { bd = d; best = p; }
        }
        if (best != null) receive(best, v);
        else if (last != null && ball.y > .75 && ball.y < 1.6 && v > 6 && Math.abs(ball.x) > HL - 14 && rnd.nextInt(4) == 0) {
            // throwing oneself at a cross
            int s = dir(0) * ball.x > 0 ? 0 : 1;
            if (last.side == s) for (int i = 5; i < 11; i++) {
                Footballer p = all[s * 11 + i];
                if (p != last && p.free() && !p.act.air() && p.ballCd <= 0 && p.human == null && p.dist(ball.x, ball.z) < 1.45 && Math.hypot(dir(s) * HL - p.x, p.z) < 12) { aerial(p, null); break; }
            }
        }
        else for (Footballer p : all) if (!p.off && !p.keeper && p.free() && p.ballCd <= 0 && p.human == null && ball.y > 1.5 && ball.y < 2.75 && p.dist(ball.x, ball.z) < 1.0) { aerial(p, null); break; }
    }

    /** those about to meet the ball get ready for it: a foot goes out, or a jump begins */
    private void ready() {
        for (Footballer p : all) {
            if (p.off || !p.free() || p.act != Act.NONE || p.ballCd > 0 || p.kick != null) continue;
            if (p.keeper && inBox(p.x, p.z, -dir(p.side))) continue;
            double x = px[4] - p.x - p.vx * .15, z = pz[4] - p.z - p.vz * .15, d = Math.hypot(x, z), y = py[4];
            if (y < 1.1) { if (d < .62 && Math.hypot(ball.vx - p.vx, ball.vz - p.vz) > 4) p.start(Act.TRAP); }
            else if (d < 1.0 && y > 1.5 && y < 2.5) leap(p, x, z);
        }
    }

    private void leap(Footballer p, double x, double z) {
        Human h = p.human;
        if (h == null) {
            // with time and room, let it drop and bring it down instead
            boolean box = Math.abs(p.x) > HL - 17 && Math.abs(p.z) < 18;
            if (!box && nearestOpp(p.side, p.x, p.z) > 1.3 || rnd.nextDouble() < .3) return;
        } else if (h.buf < 0) return;
        int d = dir(p.side);
        double away = Math.abs(angDiff(Math.atan2(-p.z, d * HL - p.x), p.face));
        boolean shot = h != null ? h.buf == SHOOT && Math.hypot(d * HL - p.x, p.z) < 22 : Math.hypot(d * HL - p.x, p.z) < 13;
        if (shot && py[4] < 2.3 && away > 1.7) return; // that one is for the feet, over the head
        p.start(Act.HEADER); p.actT = 1; p.headed = true;
        // under the ball in time, and up to it
        double a = Math.atan2(-ball.vz, -ball.vx), hx = x - Math.cos(a) * .38, hz = z - Math.sin(a) * .38, l = Math.hypot(hx, hz), k = Math.min(l, .75) / Math.max(l, .01);
        p.vx += hx * k / .15; p.vz += hz * k / .15;
        p.vy = Pitch.clamp((py[4] - 1.66) / .15 + .5 * 9.81 * .15, .4, 3.4);
        p.look = p.skA = Math.atan2(ball.z - p.z, ball.x - p.x);
    }

    private void receive(Footballer p, double v) {
        boolean mate = last != null && last.side == p.side;
        double rel = Math.sqrt((ball.vx - p.vx) * (ball.vx - p.vx) + (ball.vz - p.vz) * (ball.vz - p.vz) + ball.vy * ball.vy * .5);
        // first-time hit asked for by the player
        if (p.human != null && p.human.buf >= 0 && mate) {
            Human h = p.human; take(p);
            if (owner == p) { humanKick(h, p); h.buf = -1; }
            return;
        }
        double limit = p == target ? 24 : mate ? 19 : 14.5;
        double miss = p == target ? .01 : mate ? .06 : .16;
        if (!mate && people(1 - p.side)) miss += .3 * (1 - grip(p.side));
        miss += Math.max(0, rel - 9) * (p == target ? .006 : .035) - (p.drib - 75) * .002;
        if (rel > limit || rnd.nextDouble() < miss) {
            // off the body: a block or a bad touch
            boolean shot = shotLive && shotSide != p.side;
            double n = Math.atan2(ball.z - p.z, ball.x - p.x) + gauss(.6), s = v * (.2 + rnd.nextDouble() * .25);
            ball.vx = Math.cos(n) * s; ball.vz = Math.sin(n) * s; ball.vy = rnd.nextDouble() * Math.min(4, v * .16);
            ball.wx = ball.wy = ball.wz = 0; ball.onGround = false;
            touch(p); p.ballCd = 7; passer = null; target = null;
            ev(Ev.TOUCH, p.side, p.id, 1);
            if (shot) { shotLive = false; ev(Ev.OOH, shotSide, p.id, .5); }
            return;
        }
        take(p);
        if (owner != p) return;
        if (ball.y > .55) { ball.vy = Math.min(ball.vy, 0) * .2 - .5; }
        double keep = .12 + Math.max(0, 80 - p.drib) * .003;
        ball.vx = p.vx + (ball.vx - p.vx) * keep; ball.vz = p.vz + (ball.vz - p.vz) * keep;
        ball.wx = ball.wy = ball.wz = 0;
        if (p.act == Act.NONE && rel > 5) p.start(Act.TRAP);
        ev(Ev.TOUCH, p.side, p.id, .6);
    }

    private void aerial(Footballer p, Human h) {
        boolean met = p.act == Act.HEADER && p.actT == p.act.hit + 1;
        if (!p.free() || p.act.air() && !met || p.ballCd > 0) return;
        int d = dir(p.side);
        if (h == null && !met) {
            if (rnd.nextDouble() < .35) return;
            // with time and room, let it drop and bring it down instead
            boolean box = Math.abs(p.x) > HL - 17 && Math.abs(p.z) < 18;
            if (!box && nearestOpp(p.side, p.x, p.z) > 1.3) return;
        }
        if (offsideArmed && last != null && last.side == p.side && offside[p.id]) { take(p); return; }
        double goal = Math.hypot(d * HL - p.x, p.z);
        boolean ownBox = p.x * d < -HL + 25;
        double a, v, vy;
        boolean shot = h != null ? h.buf == SHOOT && goal < 22 : goal < 13;
        double away = Math.abs(angDiff(Math.atan2(-p.z, d * HL - p.x), p.face));
        boolean over = !met && shot && ball.y > .9 && ball.y < 2.3 && (away > 1.7 || h != null && h.style == Kick.RABONA), dive = !met && shot && !over && ball.y < 1.4;
        if (!met) { p.start(over ? Act.BICYCLE : dive ? Act.DIVING : Act.HEADER); p.actT = over ? 5 : dive ? 4 : 3; }
        if (p.y <= 0 && !met) p.vy = over ? 1.4 : dive ? .6 : 2.6;
        if (passer != null && passer.side == p.side) passOk[p.side]++;
        passer = null; target = null; shotLive = false;
        if (shot) {
            double gz = h != null && Math.abs(h.mz) > .2 ? Math.signum(h.mz) * 2.4 : (rnd.nextDouble() * 2 - 1) * 3;
            double err = .1 + (90 - p.shot) * .002;
            a = Math.atan2(gz - ball.z, d * HL - ball.x) + gauss(err); v = (over ? 17 : dive ? 15 : 13) + rnd.nextDouble() * 4; vy = -1 + gauss(1.6) + goal * (over ? .09 : .11) + (dive ? 1.2 : 0);
            shots[p.side]++; shotLive = true; shotSide = p.side; lastShotT = tick;
        } else if (ownBox) { a = Math.atan2((p.z > 0 ? 1 : -1) * .8, d) + gauss(.4); v = 11 + rnd.nextDouble() * 4; vy = 5; passer = null; }
        else {
            Footballer to = null; double bs = 1e9;
            for (int i = 1; i < 11; i++) { Footballer q = all[p.side * 11 + i]; if (q == p || q.off) continue; double s = Math.abs(q.dist(p.x, p.z) - 9) - nearestOpp(p.side, q.x, q.z) * .5 - (q.x - p.x) * d * .15; if (s < bs) { bs = s; to = q; } }
            a = to == null ? d > 0 ? 0 : Math.PI : Math.atan2(to.z - ball.z, to.x - ball.x); a += gauss(.18);
            double l = to == null ? 10 : Pitch.clamp(to.dist(p.x, p.z), 4, 18); v = 4 + l * .65; vy = 1.5; target = to; passer = p; passes[p.side]++;
        }
        ball.vx = Math.cos(a) * v; ball.vz = Math.sin(a) * v; ball.vy = vy; ball.wx = ball.wy = ball.wz = 0; ball.onGround = false;
        if (!met) p.face = over ? a + Math.PI : a; else p.look = a;
        if (dive) { p.vx = Math.cos(a) * 5; p.vz = Math.sin(a) * 5; }
        touch(p); p.ballCd = 14;
        if (h != null) h.buf = -1;
        ev(Ev.KICK, p.side, p.id, over ? .6 : .3);
        if (over || dive) ev(Ev.OOH, p.side, p.id, .5);
    }

    // ------------------------------------------------------------------ the keeper's hands

    private void catchIt(Footballer k, boolean save) {
        owner = k; k.holding = true; k.holdT = 0; k.kick = null; touch(k);
        if (k.act != Act.DIVE) k.start(Act.CATCH);
        ball.wx = ball.wy = ball.wz = 0; shotLive = false; passer = null; target = null; offsideArmed = false;
        ev(Ev.TOUCH, k.side, k.id, 1);
    }

    private boolean keeperMeets(Footballer k, double v) {
        if (!inBox(k.x, k.z, -dir(k.side))) return false;
        double d;
        // from the hips to the hands, as the body lies in the dive
        if (k.act == Act.DIVE) {
            double e = Math.min(1, k.actT / 6.0), f = k.face + Math.PI / 2;
            double ox = Math.cos(f) * k.diveSide, oz = Math.sin(f) * k.diveSide;
            double lx = ox * 1.45 * e, lz = oz * 1.45 * e;
            double y0 = k.y + .75 - .35 * e, y1 = k.y + 1.2 * (1 - e) + (.25 + k.diveY * 1.5) * e;
            d = seg(ball.x - k.x, ball.y - y0, ball.z - k.z, lx, y1 - y0, lz) - .1;
        } else if (k.free()) {
            double up = 2.35;
            d = seg(ball.x - k.x, ball.y - .3, ball.z - k.z, 0, up - .3, 0) - .28;
        } else return false;
        if (d > .22) return false;
        boolean shot = shotLive && shotSide != k.side;
        boolean back = last != null && last.side == k.side && !shot && ball.y < .8;
        if (back && k.act != Act.DIVE) { // a team-mate's pass is not for the hands
            if (k.dist(ball.x, ball.z) < .8) { take(k); ball.vx *= .1; ball.vz *= .1; return true; }
            return false;
        }
        double sk = (k.gk - 75) * .011 + (cpu(k.side) ? (skill(k.side) - 1) * .3 : 0);
        double beat = shot ? Pitch.clamp((v - 17) * .017 + (k.act == Act.DIVE ? .06 : 0) + (ball.kn > 0 ? .1 : 0) + (Math.abs(ball.wy) > 30 ? .08 : 0) - sk, 0, .75) : 0;
        if (k.reactT != lastShotT) { k.reactT = lastShotT; if (rnd.nextDouble() < beat) { k.ballCd = 12; return false; } }
        if (shot) { onTarget[shotSide]++; saves[k.side]++; ev(Ev.SAVE, k.side, k.id, v); ev(Ev.OOH, shotSide, k.id, 1); }
        double hold = Pitch.clamp(1.25 - v * .038 - (k.act == Act.DIVE ? .15 : 0) + sk, .05, 1);
        if (rnd.nextDouble() < hold) { catchIt(k, shot); return true; }
        // pushed away, wide of the goal
        double s = k.act == Act.DIVE ? Math.signum(Math.sin(k.face + Math.PI / 2) * k.diveSide) : Math.signum(ball.z - k.z + .001);
        double out = -dir(k.side);
        ball.vx = -out * (1 + rnd.nextDouble() * 4) + (rnd.nextInt(3) == 0 ? out * 6 : 0); ball.vz = s * (5 + rnd.nextDouble() * 5); ball.vy = 1.5 + rnd.nextDouble() * 3;
        ball.wx = ball.wy = ball.wz = 0; ball.onGround = false;
        touch(k); k.ballCd = 14; shotLive = false; passer = null; target = null;
        ev(Ev.KICK, k.side, k.id, .35);
        return true;
    }

    private static double seg(double px, double py, double pz, double dx, double dy, double dz) {
        double l = dx * dx + dy * dy + dz * dz, t = l < 1e-9 ? 0 : Pitch.clamp((px * dx + py * dy + pz * dz) / l, 0, 1);
        double ax = px - dx * t, ay = py - dy * t, az = pz - dz * t;
        return Math.sqrt(ax * ax + ay * ay + az * az);
    }

    private void keeperAi(Footballer k) {
        int d = dir(k.side);
        double gx = -d * HL;
        if (k.holding) {
            k.holdT++;
            k.sprint = false; k.look = d > 0 ? 0 : Math.PI; k.tx = clampBox(k, k.holdT > 15 ? gx + d * 13 : k.x); k.tz = k.z; k.pace01 = .5;
            if (k.human != null && k.holdT < 160) return;
            if (k.holdT > 55 && k.act == Act.NONE && k.kick == null) {
                Option o = bestPass(k, 38, true);
                if (o != null && o.score > -.004) kickWith(k, o.k);
                else { Kick q = new Kick(); q.kind = Kick.Kind.LOFT; q.to = all[k.side * 11 + 8 + rnd.nextInt(3)]; if (q.to.off) q.to = all[k.side * 11 + 6]; q.tx = q.to.x; q.tz = q.to.z; kickWith(k, q); }
            }
            return;
        }
        if (owner == k) { fieldAi(k); return; }
        if (!k.free() || k == taker && phase != Phase.PLAY) return;
        k.look = Math.atan2(ball.z - k.z, ball.x - k.x);
        k.pace01 = .75; k.sprint = false;
        double bd = Math.hypot(ball.x - gx, ball.z);
        double out = Pitch.clamp(bd * .13, .7, 5.5);
        if (ball.x * d > 5) out = 10;
        double ux = (ball.x - gx) / Math.max(bd, .1), uz = ball.z / Math.max(bd, .1);
        k.tx = gx + ux * out; k.tz = uz * out;
        if (Math.abs(k.tz) > POST - .3 && out < 6) k.tz = Math.signum(k.tz) * (POST - .3);
        // a shot on its way
        if (owner == null && ball.speed() > 7 && ball.vx * -d > 3) {
            double lx = Math.abs(k.x - gx) > 9 ? gx : k.x;
            for (int i = 1; i < 46; i++) {
                if ((px[i] - lx) * -d < 0) continue;
                if (py[i] > 2.25) {
                    // over the head: back to the line, if it comes down under the bar, and up for it there
                    int g = i; while (g < PRED - 1 && (px[g] - gx) * -d < 0) g++;
                    if (Math.abs(pz[g]) < POST + .3 && py[g] < 2.7) {
                        k.tx = gx + d * .15; k.tz = pz[g]; boolean far = Math.abs(k.x - gx) > 2.5; k.pace01 = far ? tick - lastShotT < 7 ? .1 : .8 : 1; k.sprint = !far;
                        if (g < 5 && k.dist(px[g], pz[g]) < 1.3 && k.y <= 0 && py[g] > 1.9) k.vy = 2.8;
                        return;
                    }
                }
                if (Math.abs(pz[i]) > POST + 1.1 || py[i] > 3.1) break;
                double react = 3.3 - (k.gk - 75) * .07 - (cpu(k.side) ? (skill(k.side) - 1) * 5 : 0);
                if (tick - lastShotT < react) break;
                double dz = pz[i] - k.z, need = Math.abs(dz), y = py[i];
                if (need > .75 || y > 2.2) {
                    double t = Math.max(4, (need - 1.35) / 5.2 * 20 + 3);
                    if (i <= t + 1 && need < 4.4) {
                        double toward = Math.signum(dz);
                        k.face = d > 0 ? 0 : Math.PI;
                        // left or right as seen from the keeper: face + 90 degrees points to +z when facing +x
                        k.diveSide = toward * (d > 0 ? 1 : -1);
                        k.diveY = Pitch.clamp((y - .25) / 1.5, 0, 1.2);
                        k.start(Act.DIVE);
                        double reachT = Math.max(3, i) * DT;
                        k.vz = toward * Pitch.clamp((need - 1.2) / reachT, 1.6, 6.4); k.vx = 0;
                        k.vy = Pitch.clamp((y - .5) * 2.2, .6, 3.6);
                        return;
                    }
                    k.tz = pz[i]; k.tx = lx; k.pace01 = 1; 
                } else { k.tz = pz[i]; k.tx = k.x; k.pace01 = 1; }
                return;
            }
        }
        if (phase != Phase.PLAY) return;
        if (target == k && owner == null && last != null && last.side == k.side) {
            int t = intercept(k);
            k.look = Double.NaN; k.sprint = true; k.pace01 = 1;
            if (t < PRED) { k.tx = px[t]; k.tz = pz[t]; } else { k.tx = ball.x; k.tz = ball.z; }
            return;
        }
        // coming off the line
        if (owner == null) {
            int t = intercept(k);
            if (t < PRED && inBox(px[t], pz[t], -d)) {
                int o = PRED;
                for (int i = 1; i < 11; i++) { Footballer q = all[(1 - k.side) * 11 + i]; if (!q.off) o = Math.min(o, intercept(q)); }
                boolean mates = last != null && last.side == k.side && target != null && target != k;
                if (t < o - 2 && !mates || t < 6 && !mates) { k.tx = px[t]; k.tz = pz[t]; k.sprint = true; k.pace01 = 1; }
            }
        } else if (owner.side != k.side && bd < 17) {
            double cover = 99;
            for (int i = 1; i < 11; i++) { Footballer q = all[k.side * 11 + i]; if (!q.off && Math.hypot(q.x - gx, q.z) < bd) cover = Math.min(cover, q.dist(owner.x, owner.z)); }
            if (cover > 3.5) {
                k.tx = gx + ux * bd * .55; k.tz = uz * bd * .55; k.pace01 = 1; k.sprint = true;
                if (k.dist(ball.x, ball.z) < 1.9 && owner.dist(ball.x, ball.z) > .75 && rnd.nextInt(5) == 0) slideKeeper(k);
            }
        }
    }

    private void slideKeeper(Footballer k) {
        k.diveSide = rnd.nextBoolean() ? 1 : -1; k.diveY = 0;
        double a = Math.atan2(ball.z - k.z, ball.x - k.x);
        k.face = a - k.diveSide * Math.PI / 2; k.start(Act.DIVE);
        k.vx = Math.cos(a) * 4; k.vz = Math.sin(a) * 4;
        shotLive = false;
    }

    // ------------------------------------------------------------------ thinking

    private record Option(Kick k, double score) {}

    /** how likely having the ball at a place is to end in a goal; in the attacking frame */
    private static double worth(double x, double z) {
        double t = Pitch.clamp((x + HL) / (2 * HL), 0, 1), g = Math.hypot(HL - x, z * 1.15);
        return .006 + .042 * t * t * (1 - Math.abs(z) / HW * .22) + .17 * Math.exp(-g / 10);
    }
    private static double sure(double x) { return 1 / (1 + Math.exp(-x)); }
    /** late and behind: +1, late and ahead: -1 */
    private double urge(int side) {
        int g = goals[side] - goals[1 - side];
        return half == 2 && clock > halfTicks * .7 ? g < 0 ? 1 : g > 0 ? -1 : 0 : 0;
    }
    /** soonest anyone of a side can be somewhere */
    private double soonest(int side, double x, double z, Footballer not) {
        double b = 99;
        for (int i = 0; i < 11; i++) { Footballer o = all[side * 11 + i]; if (o != not && !o.off && !o.act.down()) b = Math.min(b, timeTo(o, x, z)); }
        return b;
    }

    /** weighs every ball that could be played: the chance that it arrives, what it is worth there, and what losing it would cost */
    private Option bestPass(Footballer p, double maxD, boolean safe) {
        int d = dir(p.side);
        Option best = null;
        double line = offsideLine(p.side), wild = .0035 / Math.max(.4, skill(p.side)), urge = urge(p.side);
        boolean pressed = nearestOpp(p.side, p.x, p.z) < 2;
        for (int i = 0; i < 11; i++) {
            Footballer q = all[p.side * 11 + i];
            if (q == p || q.off || !q.free()) continue;
            if (q.keeper && (p.x * d > -14 || p.x * d < -HL + 9 || Math.abs(p.z) < 5 && p.x * d < -HL + 14)) continue;
            double l = p.dist(q.x, q.z);
            if (l < 3.5 || l > maxD) continue;
            if (phase == Phase.PLAY && q.x * d > line + .1) continue;
            for (int mode = 0; mode < 5; mode++) {
                if (mode > 0 && mode < 4 && (q.fx < -.65 || p.x * d < -22 || safe)) continue;
                if (mode == 4 && (l < 18 || safe && l < 26)) continue;
                if (phase == Phase.THROW && mode > 0) continue;
                Kick k = new Kick(); k.to = q; k.kind = mode == 4 ? Kick.Kind.LOFT : Kick.Kind.GROUND;
                aimPass(p, k, mode == 0 ? 0 : mode == 4 ? (q.fx > .4 && !safe ? .5 : 0) : mode * .45 - .05);
                double pl = Math.hypot(k.tx - p.x, k.tz - p.z);
                if (pl < 3 || Math.abs(k.tx) > HL - 2 && mode > 0) continue;
                double x = k.tx * d, z = k.tz * d, him = timeTo(q, k.tx, k.tz), they = soonest(1 - p.side, k.tx, k.tz, null), P;
                if (mode == 4) {
                    double t = .5 + pl / 19;
                    P = him > t + .25 ? .1 : .24 + .56 * sure((they - Math.max(t, him) - .05) / .2);
                    P *= 1.02 - pl * .006;
                } else {
                    double ln = lane(p.side, p.x, p.z, k.tx, k.tz, Ball.passSpeed(pl, 6.5) * .85), t = .15 + pl / (Ball.passSpeed(pl, 6.5) * .8);
                    P = sure((ln + .16) / .10) * (1 - pl * .0022);
                    if (mode > 0) P *= sure((they - Math.max(him, t) + .02) / .14); else P *= .86 + .14 * sure((they - .45) / .2);
                }
                if (pressed) P *= .97;
                double room = Math.min(6, nearestOpp(p.side, k.tx, k.tz)), win = worth(x, z) * (.86 + room * .05), lose = worth(-x, -z) * .9 + .013;
                // never across the face of one's own goal
                if (p.x * d < -HL + 14 && x < -HL + 12 && (p.z * k.tz < 0 || Math.abs(k.tz) < Math.abs(p.z))) lose += .12;
                if (urge != 0) lose *= 1 - urge * .3;
                double s = P * win - (1 - P) * lose * (safe ? 1.6 : 1);
                if (q == before && mode == 0 && l < 14) s -= .0025;
                if (q.keeper) s -= .004;
                s += gauss(wild);
                if (best == null || s > best.score) best = new Option(k, s);
            }
        }
        return best;
    }

    /** the player on the ball */
    private void fieldAi(Footballer p) {
        if (p.kick != null || p.holding) return;
        int d = dir(p.side);
        double goal = Math.hypot(d * HL - p.x, p.z), press = nearestOpp(p.side, p.x + p.vx * .25, p.z + p.vz * .25);
        p.look = Double.NaN; p.runT++;
        if (p.act == Act.NONE && press < 3.6 && p.drib > 70 && p.skillCd < -8 && p.x * d > -HL + 16 && !p.keeper && rnd.nextInt(p.x * d > 0 ? 9 : 22) == 0) aiTrick(p, d);
        if ((p.act == Act.NONE || p.act == Act.TRAP) && --p.thinkCd <= 0) {
            p.thinkCd = (int) (5 / skill(p.side)) + rnd.nextInt(3);
            // shoot?
            double ang = Math.abs(p.z) / Math.max(1, HL - p.x * d);
            if (goal < 27 && ang < 1.9 && p.x * d < HL - .8) {
                int block = 0;
                for (int i = 1; i < 11; i++) {
                    Footballer o = all[(1 - p.side) * 11 + i];
                    double t = ((o.x - p.x) * (d * HL - p.x) - (o.z - p.z) * p.z) / (goal * goal);
                    if (!o.off && t > .02 && t < .8 && Math.abs(o.dist(p.x + (d * HL - p.x) * t, p.z - p.z * t)) < 1.1) block++;
                }
                double xg = .80 * Math.exp(-goal / 9.5) / (1 + Math.max(0, ang - .35) * .75) * Math.pow(.62, block) * (1 + (p.shot - 78) * .012) * (press < 1.2 ? .8 : 1);
                Footballer out = keeper(1 - p.side);
                if (HL - out.x * d > 5 && goal > 10 && block == 0) xg += .06;
                Option t = bestPass(p, 30, false);
                if (xg * (1 + gauss(.16)) > Math.max(.026, t == null ? 0 : t.score * 1.05)) {
                    Footballer k = keeper(1 - p.side);
                    double s = k.z > .4 ? -1 : k.z < -.4 ? 1 : rnd.nextBoolean() ? 1 : -1;
                    if (rnd.nextInt(4) == 0) s = -s;
                    boolean fin = goal > 11 && goal < 21 && press > 1.6 && rnd.nextInt(3) == 0;
                    double gz = s * (1.9 + rnd.nextDouble() * 1.45);
                    int st = fin ? Kick.PLACED : 0; double sp = fin ? 21 + rnd.nextDouble() * 3 : 22.5 + rnd.nextDouble() * 6 + goal * .1, cu = fin ? (gz > p.z ? -1 : 1) * 55 * d : 0;
                    if (HL - k.x * d > 4.5 && goal > 10 && goal < 25 && k.dist(p.x, p.z) > 5 && rnd.nextInt(2) == 0) { st = Kick.CHIP; sp = 1; cu = 0; gz *= .7; }
                    else if (!fin && goal > 19 && p.shot > 80 && rnd.nextInt(2) == 0) { st = Kick.KNUCKLE; sp += 3; }
                    else if (!fin && goal > 12 && p.drib > 80 && rnd.nextInt(5) == 0) { st = Kick.TRIVELA; cu = (gz > p.z ? 1 : -1) * 55 * d; }
                    else if (!fin && goal > 9 && p.drib > 84 && press > 2 && rnd.nextInt(14) == 0) { st = Kick.RABONA; sp = 21; }
                    shoot(p, gz, .25 + rnd.nextDouble() * 1.7, sp, cu, 0, st);
                    return;
                }
            }
            // cross from the wing
            if (p.x * d > HL - 17 && Math.abs(p.z) > 14 && rnd.nextInt(3) == 0) {
                Footballer to = null; double bs = -9;
                for (int i = 5; i < 11; i++) { Footballer q = all[p.side * 11 + i]; if (q == p || q.off || q.x * d < HL - 16 || Math.abs(q.z) > 11) continue; double s = nearestOpp(p.side, q.x, q.z) + rnd.nextDouble(); if (s > bs) { bs = s; to = q; } }
                if (to != null) { Kick k = new Kick(); k.kind = Kick.Kind.LOFT; k.to = to; aimPass(p, k, 0); k.ty = 1.8; if (p.drib > 82 && rnd.nextInt(6) == 0) k.style = rnd.nextInt(3) == 0 ? Kick.RABONA : Kick.TRIVELA; kickWith(p, k); return; }
            }
            Option o = bestPass(p, 46, false);
            double run = room(p, d), keep = Pitch.clamp((press < 1.2 ? .66 : press < 2 ? .80 : press < 3.2 ? .91 : .975) + (p.drib - 78) * .004, .4, .99), cx = p.x * d, cz = p.z * d;
            double hold = keep * worth(Math.min(HL - 3, cx + Math.min(run, 9) * .75), cz * .96) - (1 - keep) * (worth(-cx, -cz) * .9 + .013);
            // a ball kept too long finds everybody marked
            hold -= Math.max(0, p.runT - 50) * .0001;
            if (o != null && o.score > hold + .0008) { kickWith(p, o.k); return; }
            if (press < 2 && p.x * d < -HL + 15 && Math.abs(p.z) < 17 && rnd.nextInt(3) == 0) {
                Kick k = new Kick(); k.kind = Kick.Kind.LOFT; k.tx = p.x + d * 38; k.tz = Pitch.clamp(p.z * 1.3, -HW + 4, HW - 4); kickWith(p, k); return;
            }
            steer(p, d);
        }
        p.tx = p.x + p.dribX * 5; p.tz = p.z + p.dribZ * 5;
        p.sprint = room(p, d) > 4.5 && p.stamina > .25;
        p.pace01 = 1;
    }

    private void aiTrick(Footballer p, int d) {
        // who is in the way?
        Footballer o = null; double b = 3.6;
        for (int i = 1; i < 11; i++) { Footballer q = all[(1 - p.side) * 11 + i]; if (!q.off && q.dist(p.x, p.z) < b && Math.abs(angDiff(Math.atan2(q.z - p.z, q.x - p.x), p.face)) < 1.3) { b = q.dist(p.x, p.z); o = q; } }
        if (o == null || b < .8) return;
        double s = roomSide(p, p.face), f = p.face, sp = p.speed(); int k = rnd.nextInt(100), good = p.drib;
        if (Math.cos(f) * d < -.2 || k < 12) trick(p, Act.DRAGBACK, s, d > 0 ? s * .4 : Math.PI + s * .4);
        else if (k < 34) trick(p, Act.STEPOVER, s, f + s * .55);
        else if (k < 52) trick(p, Act.BALLROLL, s, f);
        else if (k < 66) trick(p, Act.FAKE, s, f + s * .8);
        else if (k < 78 && sp > 2.5) trick(p, Act.ROULETTE, s, f + s * .5);
        else if (k < 92 && good > 80) trick(p, Act.ELASTICO, s, f + s);
        else if (k < 96 && good > 84 && sp > 3 && b > 1.6) trick(p, Act.RAINBOW, s, f);
        else if (sp > 3 && good > 78) trick(p, Act.HEEL, s, f);
        else trick(p, Act.STEPOVER, s, f + s * .55);
    }

    private double room(Footballer p, int d) {
        double best = 20;
        for (int i = 0; i < 11; i++) {
            Footballer o = all[(1 - p.side) * 11 + i];
            if (o.off) continue;
            double ax = (o.x - p.x) * d, az = Math.abs(o.z - p.z);
            if (ax > -1 && az < 2.5 + ax * .5) best = Math.min(best, Math.hypot(ax, az));
        }
        return best;
    }

    /** choose where to run with the ball */
    private void steer(Footballer p, int d) {
        double ba = 0, bs = -1e9;
        double toGoal = Math.atan2(-p.z * (p.x * d > 22 ? .9 : .15), d * Math.max(6, HL - p.x * d));
        for (int i = -5; i <= 5; i++) {
            double a = toGoal + i * .38, ux = Math.cos(a), uz = Math.sin(a), s = Math.cos(i * .38) * 1.35;
            for (double r = 2; r <= 6; r += 2) {
                double x = p.x + ux * r, z = p.z + uz * r;
                s -= Math.max(0, 3.0 - nearestOpp(p.side, x, z)) * .42;
                if (Math.abs(z) > HW - 1 || Math.abs(x) > HL - 1) s -= 2.2;
            }
            s += (ux * p.dribX + uz * p.dribZ) * .1;
            if (s > bs) { bs = s; ba = a; }
        }
        p.dribX = Math.cos(ba); p.dribZ = Math.sin(ba);
    }

    private void ai() {
        if (phase == Phase.GOAL) { celebrate(); return; }
        if (phase == Phase.HALFTIME || phase == Phase.FULLTIME) {
            for (Footballer p : all) if (!p.off) {
                p.sprint = false; p.pace01 = .32; p.look = Double.NaN;
                if (phase == Phase.HALFTIME) { p.tx = p.fx * 6; p.tz = HW - 2; } else { p.tx = p.x; p.tz = p.z; }
            }
            return;
        }
        for (int s = 0; s < 2; s++) {
            keeperAi(keeper(s));
            if (phase == Phase.KICKOFF) { for (int i = 0; i < 11; i++) { Footballer p = all[s * 11 + i]; p.tx = p.x; p.tz = p.z; p.sprint = false; if (p.kick == null) p.look = Math.atan2(-p.z, -p.x + 1e-6); if (p.keeper) p.look = dir(s) > 0 ? 0 : Math.PI; } continue; }
            teamAi(s);
        }
    }

    private void teamAi(int s) {
        int d = dir(s);
        boolean play = phase == Phase.PLAY;
        boolean attack = play ? owner != null ? owner.side == s : last != null && last.side == s : restartSide == s;
        double bx = Pitch.clamp((play ? ball.x : spotX) * d, -HL, HL), bz = Pitch.clamp((play ? ball.z : spotZ) * d, -HW, HW);
        // who goes for it
        Footballer c1 = null, c2 = null;
        int t1 = PRED + 1; double b1 = 1e9, b2 = 1e9;
        if (play && (owner == null || owner.side != s)) {
            for (int i = 1; i < 11; i++) {
                Footballer p = all[s * 11 + i];
                if (p.off || !p.free() || p.human != null) continue;
                double v;
                if (owner == null) { int t = intercept(p); v = t + p.dist(ball.x, ball.z) * .02 + (target == p ? -8 : 0) + (t >= PRED ? p.dist(px[PRED - 1], pz[PRED - 1]) : 0); }
                else { boolean goalSide = p.x * d < owner.x * d; v = p.dist(owner.x + owner.vx * .5, owner.z + owner.vz * .5) + (goalSide ? 0 : 3.5) + (p.fx < -.5 && bx > -5 ? 6 : 0); }
                if (v < b1) { b2 = b1; c2 = c1; b1 = v; c1 = p; } else if (v < b2) { b2 = v; c2 = p; }
            }
        }
        double line = offsideLine(s), urge = urge(s);
        boolean hunt = tick - lostT[s] < 60;
        if (!attack) mark(s, d);
        for (int i = 1; i < 11; i++) {
            Footballer p = all[s * 11 + i];
            if (p.off || p == taker && !play) continue;
            if (p.human != null && play) continue;
            if (owner == p) { fieldAi(p); continue; }
            if (p.kick != null) continue;
            p.look = Double.NaN; p.pace01 = 1;
            // reading a person's pass takes the computer a moment
            if (play && owner == null && p == c1 && p != target && last != null && last.side != s && people(1 - s) && tick - kickT < 15 * (1 - grip(s))) continue;
            if (play && owner == null && (p == c1 || p == target)) {
                int t = intercept(p);
                if (t < PRED) { p.tx = px[t]; p.tz = pz[t]; if (t < 3) { p.tx = ball.x; p.tz = ball.z; } }
                else { p.tx = Pitch.clamp(px[PRED - 1], -HL, HL); p.tz = Pitch.clamp(pz[PRED - 1], -HW, HW); }
                double sl = t * DT - timeTo(p, p.tx, p.tz);
                p.sprint = sl < .5; if (!p.sprint) p.look = Math.atan2(ball.z - p.z, ball.x - p.x);
                continue;
            }
            if (play && owner != null && owner.side != s && p == c1) { press(p, d); continue; }
            if (play && owner != null && owner.side != s && p == c2 && bx < 20) {
                p.look = Math.atan2(ball.z - p.z, ball.x - p.x);
                Footballer near = bx < -22 ? null : outlet(owner, p);
                if (hunt && p.dist(owner.x, owner.z) < 9) press(p, d); // just lost: two go for it at once
                else if (near != null) { // stand in the way of the nearest pass
                    p.tx = owner.x + (near.x - owner.x) * .5; p.tz = owner.z + (near.z - owner.z) * .5; p.sprint = p.dist(p.tx, p.tz) > 3;
                } else { p.tx = owner.x - d * 4.2; p.tz = owner.z * .82; p.sprint = p.dist(p.tx, p.tz) > 4; }
                continue;
            }
            double x, z;
            if (attack) {
                x = bx * .66 + p.fx * 27 + 8 + urge * 4; z = p.fz * 27 + bz * .18;
                if (p.fx > .4) {
                    // runs in behind
                    if (p.runT > 0) { p.runT--; x = line + (owner == null ? 9 : -.4) + 0; if (owner != null && p.runT < 8) x = line + 3; z = p.fz * 27 * .55 + bz * .15; p.sprint = true; }
                    else if (p.runCd-- <= 0 && owner != null && bx > -15) { p.runT = 30 + rnd.nextInt(25); p.runCd = 70 + rnd.nextInt(130); }
                    x = Math.min(x, line + (p.runT > 0 && p.runT < 8 ? 2.5 : -.5));
                    if (bx > HL - 22) { x = Math.min(HL - 5 - Math.abs(p.fz) * 4, Math.max(line, bx) - .3); z = Math.signum(bz) * p.fz < 0 ? p.fz * 9 : p.fz * 20; if (Math.abs(p.fz) < .1) z = bz > 0 ? -2 : 2; }
                } else if (p.fx > -.1 && bx > 20) { x = Math.max(x, HL - 20); z = p.fz * 20; }
                if (p.fx < -.5 && p.fx > -.7 && bx > 5) x += 8; // full backs push on
                x = Math.max(x, -HL + 8);
                if (p.goT > 0 && p.runT <= 0 && last != p) p.goT = Math.min(p.goT, 30);
                if (p.goT > 0 && p.fx <= .4) { x = Math.min(line - .4, Math.max(x, p.x * d + 8)); z = p.z * d * .85; p.sprint = true; }
                if (owner != null && owner != p && --p.supCd <= 0) {
                    // slip into a lane the ball can reach
                    p.supCd = 12 + rnd.nextInt(8); double bs = -1e9;
                    for (int q = 0; q < 9; q++) {
                        double ox = q == 0 ? 0 : (rnd.nextDouble() * 2 - 1) * 7, oz = q == 0 ? 0 : (rnd.nextDouble() * 2 - 1) * 7;
                        double wx = (x + ox) * d, wz = (z + oz) * d;
                        double sc = Math.min(.5, lane(s, owner.x, owner.z, wx, wz, 13)) * 3 + Math.min(6, nearestOpp(s, wx, wz)) * .3 - Math.hypot(ox, oz) * .06 + ox * .02 + worth(wx * d, wz * d) * 6;
                        for (int j = 1; j < 11; j++) { Footballer m = all[s * 11 + j]; if (m != p && !m.off) sc -= Math.max(0, 7 - m.dist(wx, wz)) * .12; }
                        if (sc > bs) { bs = sc; p.supX = ox; p.supZ = oz; }
                    }
                }
                if (p.runT <= 0) { x += p.supX; z += p.supZ; if (p.fx > .4) x = Math.min(x, line - .3); }
            } else {
                x = bx * (phase == Phase.GOALKICK ? .3 : bx > 0 ? .42 : .6) + p.fx * 19 - 7 + urge * 3.5; z = p.fz * 19 + bz * .42;
                if (p.fx < -.5) { x = Math.min(x, bx - 3); if (bx < -HL + 20) x = Math.max(-HL + 5.5, bx - 5); }
                x = Math.max(x, -HL + 5);
                // stay with a man near by, goal side
                Footballer m = man[p.id];
                if (m != null && p.fx < .4) {
                    double gx = -HL - m.x * d, gz = -m.z * d, gl = Math.max(.1, Math.hypot(gx, gz)), w = bx < -15 ? .88 : bx < 8 ? .6 : .35;
                    double mx = m.x * d + gx / gl * 1.3, mz = m.z * d + gz / gl * 1.3;
                    x += (mx - x) * w; z += (mz - z) * w;
                }
            }
            if (!play) { double[] sp = restartSpot(p, attack, d, x, z); x = sp[0]; z = sp[1]; }
            p.tx = Pitch.clamp(x, -HL + 1, HL - 1) * d; p.tz = Pitch.clamp(z, -HW + 1, HW - 1) * d;
            double far = p.dist(p.tx, p.tz);
            p.sprint = far > (attack ? 11 : 5) && p.stamina > .2 || attack && (p.runT > 0 || p.goT > 0 && p.fx <= .4);
            if (far < 2.5) p.pace01 = .5;
            if (far < 5) p.look = Math.atan2(ball.z - p.z, ball.x - p.x);
        }
    }

    /** who looks after whom: the most dangerous men first, each with a marker of his own */
    private final Footballer[] man = new Footballer[22];
    private final int[] lostT = {-999, -999};
    private void mark(int s, int d) {
        if (tick % 6 != s) return;
        for (int i = 0; i < 11; i++) man[s * 11 + i] = null;
        boolean[] done = new boolean[11];
        for (int n = 0; n < 10; n++) {
            Footballer o = null; int oi = 0; double b = -1;
            for (int j = 1; j < 11; j++) { Footballer q = all[(1 - s) * 11 + j]; if (done[j] || q.off || q == owner) continue; double v = worth(-q.x * d, -q.z * d); if (v > b) { b = v; o = q; oi = j; } }
            if (o == null) return;
            done[oi] = true;
            Footballer m = null; double md = b > .03 ? 13 : 9;
            for (int i = 1; i < 9; i++) {
                Footballer p = all[s * 11 + i]; if (p.off || p.human != null || man[p.id] != null || p.fx > .4) continue;
                double hx = Pitch.clamp(ball.x * d, -HL, HL) * .6 + p.fx * 19 - 7, q = p.dist(o.x, o.z) * .6 + Math.hypot(hx - o.x * d, p.fz * 19 + ball.z * d * .42 - o.z * d) * .4;
                if (q < md) { md = q; m = p; }
            }
            if (m != null) man[m.id] = o;
        }
    }

    /** the team-mate a man on the ball will most likely turn to, if somebody can still get in between */
    private Footballer outlet(Footballer o, Footballer p) {
        Footballer b = null; double bs = 9;
        for (int i = 1; i < 11; i++) {
            Footballer q = all[o.side * 11 + i]; double l = q.dist(o.x, o.z);
            if (q == o || q.off || l < 5 || l > 20) continue;
            double v = p.dist((o.x + q.x) / 2, (o.z + q.z) / 2) - worth(q.x * dir(o.side), q.z * dir(o.side)) * 60;
            if (v < bs) { bs = v; b = q; }
        }
        return b;
    }

    /** places at dead balls, in the attacking frame of the player's own side */
    private double[] restartSpot(Footballer p, boolean attack, int d, double x, double z) {
        double sx = spotX * d, sz = spotZ * d;
        if (phase == Phase.CORNER || phase == Phase.FREEKICK && attack && sx > 22) {
            double[][] in = {{0, 0}, {-22, 8}, {-7, 3}, {-9, -3}, {-22, -8}, {-19, 0}, {-12, 7}, {-13, -6}, {-5, 5}, {-6, 0}, {-5, -5}};
            if (attack) { x = HL + in[p.slot][0]; z = in[p.slot][1]; }
            else if (phase == Phase.CORNER) { x = -HL - in[p.slot == 9 ? 5 : p.slot][0] * .92 - 1.0; z = in[p.slot][1] * .9; if (p.slot == 9) x = -8; }
            x += Math.sin(phaseT * .09 + p.id * 2) * 1.2; z += Math.cos(phaseT * .07 + p.id) * 1.2;
        } else if (phase == Phase.PENALTY) {
            x = attack ? HL - BOX_X - 1.5 - (p.slot % 3) : -HL + BOX_X + 1.2 + (p.slot % 3);
            z = (p.slot - 5.5) * 2.6 + (attack ? .8 : -.8);
        } else if (phase == Phase.GOALKICK) {
            if (!attack && x > HL - BOX_X - 3) x = HL - BOX_X - 3;
        } else if (phase == Phase.THROW && attack) {
            double l = Math.hypot(x - sx, z - sz);
            if (p.slot % 3 == 0 && l > 9) { x = sx + (p.slot - 6) * 1.6; z = sz - Math.signum(sz) * (6 + p.slot % 4); }
        } else if (phase == Phase.FREEKICK && !attack && sx < -20 && p.slot >= 5 && p.slot <= 8) {
            // the wall
            double gx = -HL - sx, gz = -sz, l = Math.max(1, Math.hypot(gx, gz)); gx /= l; gz /= l;
            double o = (p.slot - 6.5) * .62;
            return new double[]{sx + gx * CIRCLE - gz * o, sz + gz * CIRCLE + gx * o};
        }
        if (!attack) {
            double min = phase == Phase.THROW ? 3 : CIRCLE, dx = x - sx, dz = z - sz, l = Math.hypot(dx, dz);
            if (l < min) { if (l < .1) { dx = -1; dz = 0; l = 1; } x = sx + dx / l * min; z = sz + dz / l * min; }
        }
        return new double[]{x, z};
    }

    private void press(Footballer p, int d) {
        Footballer o = owner;
        double gx = -d * HL - o.x, gz = -o.z, gl = Math.max(1, Math.hypot(gx, gz)), far = p.dist(o.x, o.z);
        double lead = Math.min(.7, far * .07), stand = o.x * dir(o.side) < -12 && p.supCd % 3 != 0 ? 3.2 : far > 4 ? 1.4 : .45;
        p.tx = o.x + o.vx * lead + gx / gl * stand; p.tz = o.z + o.vz * lead + gz / gl * stand;
        p.sprint = far > 2.2 || o.speed() > 5.2;
        if (far < 3) p.look = Math.atan2(ball.z - p.z, ball.x - p.x);
        if (o.holding) { p.tx = o.x + d * -7; p.tz = o.z; p.sprint = false; return; }
        if (!p.free() || p.act != Act.NONE || p.tackleCd > 0) return;
        double bd = p.dist(ball.x, ball.z), sk = skill(p.side);
        if (bd < 1.35 && rnd.nextDouble() < .22 * (people(o.side) ? grip(p.side) * .7 : 1)) tackle(p);
        else if (bd > 1.4 && bd < 2.6 && o.speed() > 5 && rnd.nextDouble() < .012 + (inBox(o.x, o.z, dir(o.side)) ? -.008 : 0)) slide(p);
    }

    private void celebrate() {
        int d = dir(goalFor);
        double cx = d * (HL - 4), cz = (scorer.z >= 0 ? 1 : -1) * (HW - 5);
        boolean own = scorer.side != goalFor;
        Footballer hero = own ? all[goalFor * 11 + 9] : scorer;
        if (hero.off) hero = all[goalFor * 11 + 8];
        for (Footballer p : all) {
            if (p.off) continue;
            p.look = Double.NaN; p.pace01 = 1; p.sprint = false;
            if (p == hero) {
                p.tx = cx; p.tz = cz; p.sprint = true;
                if (p.act == Act.NONE && (phaseT > 24 && p.dist(cx, cz) < 9 || phaseT == 60)) p.start(new Act[]{Act.JOY_SLIDE, Act.JOY_PLANE, Act.JOY_FLIP, Act.JOY_FIST, Act.JOY_SKY}[(p.id + goals[0] + goals[1]) % 5]);
                if (p.act == Act.JOY_PLANE) { double a = phaseT * .09; p.tx = p.x + Math.cos(a) * 5; p.tz = p.z + Math.sin(a) * 5; p.pace01 = .7; }
                else if (p.act == Act.JOY_FIST || p.act == Act.JOY_FLIP || p.act == Act.JOY_SKY) { p.tx = p.x; p.tz = p.z; p.look = Math.PI / 2; }
            } else if (p.side == goalFor && !p.keeper) {
                double a = p.slot * .7;
                p.tx = hero.x + Math.cos(a) * 1.7; p.tz = hero.z + Math.sin(a) * 1.7; p.sprint = p.dist(p.tx, p.tz) > 7;
                if (p.act == Act.NONE && p.dist(p.tx, p.tz) < 2 && phaseT > 60) { p.start(Act.JOY_FIST); p.look = Math.atan2(hero.z - p.z, hero.x - p.x); }
            } else if (p.keeper && p.side == goalFor) {
                p.tx = p.x; p.tz = p.z; if (phaseT == 12) p.start(Act.JOY_FIST);
            } else { p.tx = p.x * .98; p.tz = p.z * .98; p.pace01 = .25; }
        }
    }

    // ------------------------------------------------------------------ over the lines

    private void outOfPlay() {
        double r = Ball.R;
        if (owner != null && owner.holding) return;
        boolean overGoal = Math.abs(ball.x) > HL + r, overSide = Math.abs(ball.z) > HW + r;
        if (!overGoal && !overSide || last == null) return;
        int out = last.side;
        if (overGoal) {
            double s = Math.signum(ball.x);
            int defending = dir(0) * s < 0 ? 0 : 1; // the side whose goal line it is
            if (shotLive && shotSide != defending && Math.abs(ball.z) < POST + 3) ev(Ev.OOH, shotSide, -1, 1);
            if (out == defending) {
                corners[1 - defending]++; ev(Ev.CORNER, 1 - defending, -1, 0);
                restart(Phase.CORNER, 1 - defending, s * (HL - .3), Math.signum(ball.z) * (HW - .3));
            } else { ev(Ev.GOALKICK, defending, -1, 0); restart(Phase.GOALKICK, defending, s * (HL - SIX_X), Math.signum(ball.z) * 5); }
        } else { ev(Ev.THROW, 1 - out, -1, 0); restart(Phase.THROW, 1 - out, Pitch.clamp(ball.x, -HL + 1, HL - 1), Math.signum(ball.z) * (HW + .1)); }
    }
}
