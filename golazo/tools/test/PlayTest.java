import com.krolasyon.golazo.sim.*;
import java.util.*;
import java.util.stream.*;
/** A stand-in for an ordinary player (eight directions, slow reactions) against each level: is it a game? */
public class PlayTest {
    static Object lastSide = null; static final List<Map<String, Integer>> why = List.of(new TreeMap<>(), new TreeMap<>(), new TreeMap<>());
    static void add(int l, String k) { synchronized (why) { why.get(l).merge(k, 1, Integer::sum); } }
    public static void main(String[] a) {
        int n = Integer.parseInt(a[0]), sec = Integer.parseInt(a[1]);
        for (int lv = 0; lv < 3; lv++) {
            final int L = lv; double[] s = new double[10];
            IntStream.range(0, n).parallel().forEach(g -> {
                int t0 = g % 12; Match m = new Match(Team.ALL[t0], Team.ALL[(g * 5 + 3) % 12], sec, g); m.level = L; Random r = new Random(g);
                Footballer.Human h = m.join("a", 0); int k = 0, wait = 0; double mx = 0, mz = 0;
                while (m.phase != Match.Phase.FULLTIME && k++ < 60000) {
                    Footballer p = h.who; int d = m.dir(0);
                    if (p != null && k % 6 == 0) {
                        double ox = 0, oz = 0;
                        if (m.owner == p) {
                            double near = 99; Footballer o = null; for (int i = 11; i < 22; i++) { Footballer q = m.all[i]; double x = (q.x - p.x) * d; if (x > -1 && q.dist(p.x, p.z) < near) { near = q.dist(p.x, p.z); o = q; } }
                            ox = d; oz = Math.abs(p.z) > 12 ? -Math.signum(p.z) * .5 : 0; if (o != null && near < 5) oz += p.z > o.z ? .8 : -.8;
                            double gd = Math.hypot(d * 50 - p.x, p.z);
                            if (wait <= 0 && gd < 21) { mx = d; mz = r.nextBoolean() ? .7 : -.7; h.mx = mx; h.mz = mz; m.button(h, Match.SHOOT, true, 0); m.button(h, Match.SHOOT, false, .3 + r.nextDouble() * .35); wait = 15; }
                            else if (wait <= 0 && near < 2.2 || m.phase != Match.Phase.PLAY) {
                                Footballer b = null; double bs = -9; for (int i = 1; i < 11; i++) { Footballer q = m.all[i]; if (q == p || q.off) continue; double l = q.dist(p.x, p.z), nn = 99; if (l < 5 || l > 28) continue; for (int j = 11; j < 22; j++) nn = Math.min(nn, m.all[j].dist(q.x, q.z)); double v = Math.min(nn, 6) + (q.x - p.x) * d * .15 - l * .05 + r.nextGaussian(); if (v > bs) { bs = v; b = q; } }
                                if (b != null) { double l = b.dist(p.x, p.z), q = Math.round(Math.atan2(b.z - p.z, b.x - p.x) / (Math.PI / 4)) * Math.PI / 4; h.mx = Math.cos(q); h.mz = Math.sin(q); m.button(h, Match.PASS, true, 0); m.button(h, Match.PASS, false, Math.min(1, (l - 6) / 30)); wait = 10; }
                            }
                        } else {
                            double x = m.ball.x - d * (m.owner != null ? .6 : 0) - p.x, z = m.ball.z - p.z, l = Math.hypot(x, z); if (l > .3) { ox = x / l; oz = z / l; }
                            if (m.owner != null && m.owner.side == 1 && l < 1.5 && wait <= 0) { m.button(h, Match.PASS, true, 0); wait = 14; }
                            if (l > 14 && wait <= 0) { m.button(h, Match.SWITCH, true, 0); wait = 10; }
                        }
                        if (wait <= 4) { double q = Math.round(Math.atan2(oz, ox) / (Math.PI / 4)) * Math.PI / 4; boolean go = Math.hypot(ox, oz) > .1; h.mx = go ? Math.cos(q) : 0; h.mz = go ? Math.sin(q) : 0; }
                        h.sprint = true;
                    }
                    Footballer o0 = m.owner, tg = m.target; int gone = m.passes[0], ok0 = m.passOk[0]; wait--; m.tick();
                    if (m.owner != null && m.owner.side == 1 && m.phase == Match.Phase.PLAY) { if (o0 != null && o0.side == 0) add(L, "nicked off the dribble"); else if (o0 == null && lastSide == null) { } }
                    if (o0 != null && o0.side == 0 && m.owner == null && m.phase == Match.Phase.PLAY) add(L, m.passes[0] > gone ? "own pass away" : m.last != null && m.last.side == 1 ? "tackled" : "ran away from it");
                    if (o0 == null && m.owner != null) add(L, m.owner.side == 0 ? "we take" : "they take");
                    if (m.phase == Match.Phase.THROW && m.phaseT == 1 && m.restartSide == 1) add(L, "we put it out"); m.events.clear();
                }
                synchronized (s) { s[0] += m.goals[0]; s[1] += m.goals[1]; s[2] += m.shots[0]; s[3] += m.shots[1]; s[4] += m.goals[0] > m.goals[1] ? 1 : 0; s[5] += m.goals[0] == m.goals[1] ? 1 : 0; s[6] += m.poss[0] * 100.0 / (m.poss[0] + m.poss[1] + 1); s[7] += m.passOk[0] * 100.0 / Math.max(1, m.passes[0]); s[8] += m.onTarget[0]; s[9] += m.fouls[0]; }
            });
            System.out.printf("level %d: goals %.2f : %.2f  shots %.1f (%.1f on) : %.1f  won %.0f%% drew %.0f%%  possession %.0f%% passes %.0f%% ok, fouls %.1f%n", L, s[0] / n, s[1] / n, s[2] / n, s[8] / n, s[3] / n, s[4] * 100 / n, s[5] * 100 / n, s[6] / n, s[7] / n, s[9] / n);
            StringBuilder b = new StringBuilder("   "); why.get(L).forEach((k, v) -> b.append(String.format(" %s %.1f,", k, v / (double) n))); System.out.println(b);
        }
    }
}
