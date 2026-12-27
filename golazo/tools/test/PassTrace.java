import com.krolasyon.golazo.sim.*;
import java.util.*;
public class PassTrace {
    public static void main(String[] a) {
        Map<String,int[]> r = new TreeMap<>(); int shown = 0;
        for (int g = 0; g < 8; g++) {
            Match m = new Match(Team.TURKIYE, Team.SPAIN, 120, g);
            Footballer from = null, to = null; String kind = ""; double d = 0, fx=0; int t = 0; double sp=0, op=0;
            while (m.phase != Match.Phase.FULLTIME) {
                int[] ps = m.passes.clone(); Footballer ow = m.owner; Match.Phase ph = m.phase;
                Act pre = ow == null ? null : ow.act; if (ow != null && ow.kick != null) { kind = ow.kick.kind + (ow.holding ? "H" : ""); d = Math.hypot(ow.kick.tx - m.ball.x, ow.kick.tz - m.ball.z); }
                m.tick();
                if (m.passes[0] + m.passes[1] > ps[0] + ps[1]) { from = m.last; to = m.target; t = 0; sp = m.ball.speed(); if (from.act == Act.HEADER) kind = "HEAD"; if (ph != Match.Phase.PLAY) kind = ph.toString(); fx = from.x; }
                else if (from != null) {
                    t++;
                    String res = null;
                    if (m.phase != Match.Phase.PLAY) res = "dead-" + m.phase; 
                    else if (m.owner != null) res = m.owner == to ? "ok" : m.owner.side == from.side ? "mate" : "LOST";
                    else if (m.last != from) res = m.last.side == from.side ? "bobble" : "deflect";
                    if (res != null) { r.computeIfAbsent(kind + " " + (d < 12 ? "short" : d < 25 ? "mid" : "long"), k -> new int[5])[res.equals("ok") ? 0 : res.equals("mate") ? 1 : res.equals("LOST") ? 2 : res.startsWith("dead") ? 3 : 4]++;
                        if (g == 0 && shown++ < 25) System.out.printf("%s d=%.0f v=%.1f t=%d -> %s taker-dist-target %.1f%n", kind, d, sp, t, res, to == null ? -1 : to.dist(m.ball.x, m.ball.z)); from = null; }
                }
                m.events.clear();
            }
        }
        System.out.println("            ok mate LOST dead bobble"); r.forEach((k, v) -> System.out.println(k + " " + Arrays.toString(v)));
    }
}
