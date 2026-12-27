package com.krolasyon.golazo.model;
import com.krolasyon.golazo.sim.*;
import java.util.*;
import java.util.stream.*;
/** Does the boot really meet the ball? Plays matches, bends the real skeleton and measures the gap at every kick and touch. */
public class ContactTest {
    static final Map<String, List<Double>> gaps = new TreeMap<>();
    static void add(String k, double v) { synchronized (gaps) { gaps.computeIfAbsent(k, x -> new ArrayList<>()).add(v); } }
    /** from the ball's skin to the nearer (or given) boot, seen as a line from heel to toe with some thickness */
    static double gap(Rig r, Footballer p, double x, double z, double face, double bx, double by, double bz) {
        double c = Math.cos(face), s = Math.sin(face), dx = bx - x, dz = bz - z, f = dx * c + dz * s, q = -dx * s + dz * c, best = 9;
        for (int b : new int[]{Rig.FOOT_R, Rig.FOOT_L}) for (float t = -.07f; t <= .2f; t += .03f) {
            org.joml.Vector3f v = r.world[b].transformPosition(new org.joml.Vector3f(t, -.045f, 0));
            best = Math.min(best, Math.sqrt((v.x - f) * (v.x - f) + (v.y - by) * (v.y - by) + (v.z - q) * (v.z - q)) - Ball.R - .045);
        }
        return Math.max(0, best);
    }
    static double head(Rig r, double x, double z, double face, double bx, double by, double bz, double y) {
        double c = Math.cos(face), s = Math.sin(face), dx = bx - x, dz = bz - z;
        org.joml.Vector3f v = r.world[Rig.HEAD].transformPosition(new org.joml.Vector3f(.03f, .13f, 0));
        add("header ahead", dx * c + dz * s - v.x); add("header above", by - v.y - y); add("header right", Math.abs(-dx * s + dz * c - v.z));
        return Math.max(0, Math.sqrt(Math.pow(v.x - dx * c - dz * s, 2) + Math.pow(v.y + y - by, 2) + Math.pow(v.z + dx * s - dz * c, 2)) - Ball.R - .11);
    }
    public static void main(String[] a) {
        int n = Integer.parseInt(a[0]), sec = Integer.parseInt(a[1]);
        IntStream.range(0, n).parallel().forEach(g -> {
            Match m = new Match(Team.ALL[g % 46], Team.ALL[(g * 5 + 1) % 46], sec, g);
            Body[] body = new Body[22]; Rig rig = new Rig(); Pose pose = new Pose(); double[] lx = new double[22], lz = new double[22]; int[] lt = new int[22];
            for (int i = 0; i < 22; i++) body[i] = new Body(i * 7 + 3);
            for (int k = 0; m.phase != Match.Phase.FULLTIME && k < 60000; k++) {
                for (int i = 0; i < 22; i++) { lx[i] = m.all[i].x; lz[i] = m.all[i].z; lt[i] = m.all[i].actT; }
                double b0x = m.ball.x, b0z = m.ball.z, b0y = m.ball.y; m.tick();
                Footballer toucher = null; for (Match.Event e : m.events) if (e.type() == Match.Ev.TOUCH && m.owner != null && e.player() == m.owner.id && m.owner.act == Act.NONE && !m.owner.holding) toucher = m.owner;
                m.events.clear();
                for (int i = 0; i < 22; i++) {
                    Footballer p = m.all[i]; if (p.off) continue;
                    double vx = (p.x - lx[i]) * 20, vz = (p.z - lz[i]) * 20; if (vx * vx + vz * vz > 200) { vx = vz = 0; body[i].reset(); }
                    if (p == toucher && k > 0 && p.speed() > 2) { // the touch sets the ball off from where it was a tick ago
                        body[i].pose(pose, 1, 0, 0, 0); rig.pose(pose); add("TOUCH", gap(rig, p, lx[i], lz[i], p.face, b0x, b0y, b0z)); }
                    body[i].tick(vx, vz, p.face, p.act, m.ball.x - p.x, m.ball.y, m.ball.z - p.z, p.actT, p.keeper, p.holding, false, p.touched);
                    if ((p.act.kick() && p.kick != null || p.act == Act.TRAP && m.owner == p && p.ballCd == 0 && p.kick == null) && p.actT == p.act.hit) { body[i].pose(pose, 1, p.actT, 0, 0); rig.pose(pose); add(p.act + " shown", gap(rig, p, p.x, p.z, p.face, m.ball.x, m.ball.y, m.ball.z)); }
                    if (p.act == Act.HEADER && p.headed && p.actT == p.act.hit && p.dist(m.ball.x, m.ball.z) < .75) { body[i].pose(pose, 1, p.actT, 0, 0); rig.pose(pose); add("HEADER shown", head(rig, p.x, p.z, p.face, m.ball.x, m.ball.y, m.ball.z, p.y)); }
                }
            }
        });
        System.out.println("gap between boot and ball, cm:      n   half under   9 of 10 under   touching (<5 cm)");
        gaps.forEach((k, v) -> { Collections.sort(v); int z = v.size(); System.out.printf("%-20s %14d %10.0f %14.0f %14.0f%%%n", k, z, v.get(z / 2) * 100, v.get(z * 9 / 10) * 100, v.stream().filter(q -> q < .05).count() * 100.0 / z); });
    }
}
