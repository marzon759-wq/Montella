import com.krolasyon.golazo.sim.*;
import java.util.*;
import java.util.stream.*;
/** Plays many matches without Minecraft and prints what happened, to keep the game true to football. */
public class SimTest {
    public static void main(String[] a) {
        // ball
        Ball b = new Ball(); b.set(0, 2, 0); double top = 0; boolean hit = false;
        for (int i = 0; i < 400; i++) { b.fly(.005); b.ground(0, .005, .62, 1); if (b.bounceHit > 0) hit = true; if (hit) top = Math.max(top, b.y); }
        System.out.printf("drop 2m -> bounce %.2f m%n", top);
        for (double c : new double[]{0, 60}) { b.set(0, .13, 0); b.vx = 25; b.vy = 6; b.wy = c; double t = 0; while (b.x < 25) { b.fly(.005); t += .005; } System.out.printf("25 m/s, spin %.0f: after 25 m y=%.2f bend=%.2f v=%.1f%n", c, b.y, b.z, b.speed()); }
        int n = Integer.parseInt(a[0]), sec = Integer.parseInt(a[1]);
        long t0 = System.nanoTime();
        List<Match> ms = IntStream.range(0, n).parallel().mapToObj(i -> {
            Match m = new Match(Team.ALL[i % 46], Team.ALL[(i * 5 + 1) % 46], sec, i);
            int[] k = new int[1];
            Map<Match.Ev, Integer> c = new EnumMap<>(Match.Ev.class);
            while (m.phase != Match.Phase.FULLTIME && k[0]++ < 200000) {
                m.tick();
                for (Match.Event e : m.events) c.merge(e.type(), 1, Integer::sum);
                m.events.clear();
                if (Double.isNaN(m.ball.x) || Double.isNaN(m.all[5].x)) throw new RuntimeException("NaN " + m.phase);
            }
            synchronized (tot) { c.forEach((x, y) -> tot.merge(x, y, Integer::sum)); ticks += k[0]; if (k[0] > 199999) System.out.println("STUCK " + m.phase + " " + m.phaseT); }
            return m;
        }).collect(Collectors.toList());
        double g = 0, s = 0, o = 0, p = 0, po = 0, f = 0, co = 0, y = 0, r = 0, of = 0, sv = 0; int[] h = new int[10];
        for (Match m : ms) for (int i = 0; i < 2; i++) { g += m.goals[i]; s += m.shots[i]; o += m.onTarget[i]; p += m.passes[i]; po += m.passOk[i]; f += m.fouls[i]; co += m.corners[i]; y += m.yellows[i]; r += m.reds[i]; of += m.offs[i]; sv += m.saves[i]; h[Math.min(9, m.goals[i])]++; }
        System.out.printf("per match: goals %.2f shots %.1f on target %.1f saves %.1f passes %.0f (%.0f%%) fouls %.1f corners %.1f yellow %.2f red %.2f offside %.1f%n", g / n, s / n, o / n, sv / n, p / n, 100 * po / p, f / n, co / n, y / n, r / n, of / n);
        System.out.println("goals per side " + Arrays.toString(h) + " events " + tot);
        System.out.printf("%.3f ms/tick%n", (System.nanoTime() - t0) / 1e6 / ticks * Math.min(4, n));
    }
    static final Map<Match.Ev, Integer> tot = new EnumMap<>(Match.Ev.class); static long ticks;
}
