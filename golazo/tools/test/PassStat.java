import com.krolasyon.golazo.sim.*;
import java.util.*;
import java.util.stream.*;
/** What becomes of the computer's passes, by kind and length. */
public class PassStat {
    public static void main(String[] a) {
        int n = Integer.parseInt(a[0]), sec = Integer.parseInt(a[1]);
        Map<String, int[]> c = new TreeMap<>();
        IntStream.range(0, n).parallel().forEach(g -> {
            Match m = new Match(Team.ALL[g % 46], Team.ALL[(g * 5 + 1) % 46], sec, g); Footballer by = null, to = null; String k = null; int k0 = 0;
            for (int t = 0; m.phase != Match.Phase.FULLTIME && t < 60000; t++) {
                int[] was = m.passes.clone(); Footballer.Kick[] kk = new Footballer.Kick[22]; for (int i = 0; i < 22; i++) kk[i] = m.all[i].kick;
                m.tick(); m.events.clear();
                for (int s = 0; s < 2; s++) if (m.passes[s] > was[s] && m.last != null && kk[m.last.id] != null) {
                    if (k != null) { put(c, k, 3); }
                    Footballer.Kick q = kk[m.last.id]; by = m.last; to = q.to; k0 = t; double l = Math.hypot(q.tx - by.x, q.tz - by.z);
                    k = (q.to == null ? "clear" : q.kind == Footballer.Kick.Kind.LOFT ? "loft" : q.through > 0 ? "through" : "ground") + (l < 10 ? " 0-10" : l < 20 ? " 10-20" : l < 30 ? " 20-30" : " 30+");
                }
                if (k == null) continue;
                if (m.owner != null && m.owner != by) { put(c, k, m.owner == to ? 0 : m.owner.side == by.side ? 1 : 2); k = null; }
                else if (m.phase != Match.Phase.PLAY || t - k0 > 120) { put(c, k, m.phase != Match.Phase.PLAY ? 4 : 3); k = null; }
            }
        });
        System.out.println("pass             n   to him  mate  lost  loose  out/stopped");
        c.forEach((k, v) -> { int z = Arrays.stream(v).sum(); System.out.printf("%-14s %4.1f  %4d%% %4d%% %4d%% %4d%% %4d%%%n", k, z / (double) n, v[0] * 100 / z, v[1] * 100 / z, v[2] * 100 / z, v[3] * 100 / z, v[4] * 100 / z); });
    }
    static void put(Map<String, int[]> c, String k, int i) { synchronized (c) { c.computeIfAbsent(k, x -> new int[5])[i]++; } }
}
