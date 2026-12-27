import com.krolasyon.golazo.sim.*;
import java.util.*;
import java.util.stream.*;
/** People hammering the keys at random, on one or both sides: nothing may become NaN, leave the ground or get stuck. */
public class HumanTest {
    public static void main(String[] a) {
        int n = Integer.parseInt(a[0]), sec = Integer.parseInt(a[1]);
        Map<String, Integer> bad = new TreeMap<>(); int[] sum = new int[8];
        IntStream.range(0, n).parallel().forEach(g -> {
            Match m = new Match(Team.ALL[g % 12], Team.ALL[(g * 5 + 1) % 12], sec, g); Random r = new Random(g);
            List<Footballer.Human> hs = new ArrayList<>(); hs.add(m.join("a", 0)); if (g % 3 == 0) hs.add(m.join("b", 1)); if (g % 4 == 0) hs.add(m.join("c", 0));
            int k = 0, stuck = 0; Match.Phase was = null; String prev = "";
            while (m.phase != Match.Phase.FULLTIME && k++ < 60000) {
                for (Footballer.Human h : hs) {
                    if (r.nextInt(12) == 0) { double q = r.nextInt(9) * Math.PI / 4; boolean still = r.nextInt(5) == 0; h.mx = still ? 0 : Math.cos(q); h.mz = still ? 0 : Math.sin(q); h.sprint = r.nextBoolean(); h.finesse = r.nextInt(4) == 0; }
                    if (r.nextInt(g % 2 == 0 ? 8 : 30) == 0) { int b = r.nextInt(6); m.button(h, b, true, 0); if (r.nextInt(5) > 0) m.button(h, b, false, r.nextDouble()); }
                }
                if (r.nextInt(3000) == 0) { m.leave("c"); }
                String now = m.phase + " " + (m.owner == null ? "-" : m.owner.act + (m.owner.human != null ? " human" : " cpu")) + " human " + (hs.get(0).who == null ? "-" : hs.get(0).who.act);
                try { m.tick(); } catch (Throwable t) { synchronized (bad) { bad.merge("THROW " + t + " " + t.getStackTrace()[0], 1, Integer::sum); } break; }
                boolean nan = Double.isNaN(m.ball.x + m.ball.y + m.ball.z + m.ball.wx + m.ball.wy + m.ball.wz); int who = -1;
                for (Footballer p : m.all) if (Double.isNaN(p.x + p.z + p.face + p.y + p.vx + p.vz + p.stamina)) { nan = true; who = p.id; }
                if (nan) { synchronized (bad) { bad.merge("NaN player " + (who < 0 ? "ball only" : m.all[who].act + " x" + m.all[who].x + " face" + m.all[who].face) + " after " + now, 1, Integer::sum); } break; }
                if (m.phase == was && m.phase != Match.Phase.PLAY) { if (++stuck == 1200) synchronized (bad) { bad.merge("STUCK " + m.phase, 1, Integer::sum); } } else stuck = 0;
                was = m.phase; m.events.clear();
            }
            synchronized (sum) { sum[0] += m.goals[0]; sum[1] += m.goals[1]; sum[2] += m.shots[0]; sum[3] += m.passes[0]; sum[4] += m.passOk[0]; sum[5] += m.fouls[0]; sum[6] += k; }
        });
        System.out.println("goals " + sum[0] + ":" + sum[1] + " shots " + sum[2] + " passes " + sum[3] + "/" + sum[4] + " fouls " + sum[5] + " ticks " + sum[6]);
        bad.forEach((k, v) -> System.out.println(v + " x " + k)); if (bad.isEmpty()) System.out.println("clean");
    }
}
