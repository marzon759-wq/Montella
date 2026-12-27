import com.krolasyon.golazo.sim.*;
import java.util.*;
public class GoalTrace {
    public static void main(String[] a) {
        int[] third = new int[3]; Map<String,Integer> loss = new TreeMap<>(); Map<Integer,Integer> sd = new TreeMap<>(); Map<String,Integer> kinds = new TreeMap<>(); int boxT = 0, own = 0;
        for (int g = 0; g < 10; g++) {
            Match m = new Match(Team.TURKIYE, Team.SPAIN, 180, g);
            Deque<String> log = new ArrayDeque<>(); Footballer prev = null;
            while (m.phase != Match.Phase.FULLTIME) {
                int[] sh = m.shots.clone(); if (m.tick == 1) log.clear(); 
                m.tick();
                if (m.owner != null) { own++; double u = m.owner.x * m.dir(m.owner.side); third[u < -17 ? 0 : u < 17 ? 1 : 2]++; if (Pitch.inBox(m.owner.x, m.owner.z, m.dir(m.owner.side))) boxT++; }
                if (m.shots[0] + m.shots[1] > sh[0] + sh[1]) { sd.merge((int) (Math.hypot(50 - Math.abs(m.last.x), m.last.z) / 5) * 5, 1, Integer::sum); log.add(String.format("SHOT by %d%s act=%s at %.0f,%.0f v=%.0f", m.last.side, m.last.name, m.last.act, m.last.x, m.last.z, m.ball.speed())); }
                for (Match.Event e : m.events) if (e.type() != Match.Ev.TOUCH && e.type() != Match.Ev.BOUNCE) { log.add(e.type() + " s" + e.side() + (e.player() >= 0 ? m.all[e.player()].name + (m.all[e.player()].keeper ? "(K)" : "") : ""));
                    if (e.type() == Match.Ev.GOAL) { kinds.merge((m.scorer.side != m.goalFor ? "own" : log.stream().anyMatch(q -> q.startsWith("SHOT")) ? (m.keeper(1-e.side()).act == Act.DIVE ? "shot-dive" : "shot-stand") : "other"), 1, Integer::sum); if (a.length > 2) System.out.println("GOAL s" + e.side() + " gk act " + m.keeper(1 - e.side()).act + m.keeper(1-e.side()).actT + String.format(" gk %.1f,%.1f ball %.1f,%.1f,%.1f v%.0f", m.keeper(1-e.side()).x, m.keeper(1-e.side()).z, m.ball.x, m.ball.y, m.ball.z, m.ball.speed()) + " <- " + log); } }
                while (log.size() > 6) log.poll();
                m.events.clear();
            }
        }
        System.out.println("owner by third " + Arrays.toString(third) + " in box " + boxT + " of " + own + " " + kinds + " shot dist " + sd);
    }
}
