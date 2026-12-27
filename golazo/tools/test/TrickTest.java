import com.krolasyon.golazo.sim.*;
import java.util.*;
/** Do the tricks beat a man and what does each way of striking the ball do? Also how often the computer uses them. */
public class TrickTest {
    static void clear(Match m) { m.phase = Match.Phase.PLAY; for (Footballer p : m.all) { p.x = -45; p.z = -30 + p.id; p.vx = p.vz = 0; p.start(Act.NONE); p.kick = null; } }
    static void own(Match m, Footballer p, double x, double z, double v) { p.x = x; p.z = z; p.vx = v; p.vz = 0; p.face = 0; p.ballCd = 0; p.skillCd = -99; p.fooledCd = 0; m.ball.set(x + .6, Ball.R, z); m.ball.vx = v; m.owner = p; m.last = p; }
    public static void main(String[] a) {
        int n = Integer.parseInt(a[0]);
        Object[][] sk = {{"none", 9, 9., false}, {"fake shot", 0, 0., false}, {"stepover", 1, 0., false}, {"elastico", 1, 1.4, false}, {"dragback", 1, 3., false}, {"heel", 0, 0., true}, {"rainbow", 1, 0., true}, {"ball roll", 1, 1.4, true}, {"roulette", 1, 3., true}};
        for (Object[] s : sk) {
            int fool = 0, past = 0, lost = 0;
            for (int g = 0; g < n; g++) {
                Match m = new Match(Team.TURKIYE, Team.BRAZIL, 180, g); Footballer.Human h = m.join("a", 0); clear(m); Footballer p = m.all[9], o = m.all[13];
                own(m, p, 0, 0, 5); m.all[11].x = 49; m.all[11].z = 0; o.x = 5; o.z = (g % 5 - 2) * .3; o.face = Math.PI; h.who = p; p.human = h; h.mx = 1; h.sprint = false; boolean f = false, l = false;
                for (int t = 0; t < 44; t++) {
                    if (t == 5 && (int) s[1] != 9) { double q = (double) s[2]; h.mx = (int) s[1] * Math.cos(q); h.mz = (int) s[1] * Math.sin(q); h.finesse = (boolean) s[3]; m.button(h, Match.SKILL, true, 0); h.finesse = false; }
                    if (t == 8 || (int) s[1] == 9) { double av = (int) s[1] == 9 && o.dist(p.x, p.z) < 3 ? (o.z > p.z ? -.7 : .7) : 0; h.mx = Math.cos(av); h.mz = Math.sin(av); }
                    m.tick(); m.events.clear(); f |= o.act == Act.STUMBLE; if (m.owner != null && m.owner.side == 1 || m.phase != Match.Phase.PLAY) { l = true; break; }
                }
                if (f) fool++; if (l) lost++; else if (p.x > o.x) past++;
            }
            System.out.printf("%-10s fooled %3d%%  past him %3d%%  lost it %3d%%%n", s[0], fool * 100 / n, past * 100 / n, lost * 100 / n);
        }
        String[] st = {"normal", "placed", "knuckle", "trivela", "chip", "rabona"};
        for (int off = 0; off < 2; off++) for (int s = 0; s < 6; s++) {
            int goal = 0, saved = 0, wide = 0; double sp = 0; TreeSet<String> acts = new TreeSet<>();
            for (int g = 0; g < n; g++) {
                Match m = new Match(Team.TURKIYE, Team.BRAZIL, 180, g); Footballer.Human h = m.join("a", 0); clear(m); Footballer p = m.all[9]; own(m, p, 32, (g % 9 - 4) * 1.5, 3); m.all[11].x = off == 1 ? 41 : 49.2; m.all[11].z = 0; h.who = p; p.human = h; h.mx = .9; h.mz = g % 2 == 0 ? .45 : -.45;
                double top = 0; int res = 0;
                for (int t = 0; t < 70 && res == 0; t++) { if (t == 3) m.button(h, Match.SHOOT, false, .5, s); m.tick(); if (p.act != Act.NONE) acts.add(p.act.name()); if (t > 6) top = Math.max(top, m.ball.speed()); for (Match.Event e : m.events) if (e.type() == Match.Ev.GOAL) res = 1; else if (e.type() == Match.Ev.SAVE) res = 2; m.events.clear(); }
                if (res == 1) goal++; else if (res == 2) saved++; else wide++; sp += top;
            }
            System.out.printf("%s %-8s goal %3d%% saved %3d%% other %3d%%  %.0f km/h %s%n", off == 1 ? "keeper out " : "keeper home", st[s], goal * 100 / n, saved * 100 / n, wide * 100 / n, sp / n * 3.6, acts);
        }
        Map<Act, Integer> c = new EnumMap<>(Act.class); int ms = 40;
        for (int g = 0; g < ms; g++) { Match m = new Match(Team.ALL[g % 46], Team.ALL[(g * 7 + 5) % 46], 180, g); Act[] l = new Act[22]; int k = 0; while (m.phase != Match.Phase.FULLTIME && k++ < 30000) { m.tick(); m.events.clear(); for (int i = 0; i < 22; i++) { Act x = m.all[i].act; if (x != l[i]) c.merge(x, 1, Integer::sum); l[i] = x; } } }
        StringBuilder b = new StringBuilder("computer, per match:"); c.forEach((k, v) -> b.append(String.format(" %s %.1f", k, v / (double) ms))); System.out.println(b);
    }
}
