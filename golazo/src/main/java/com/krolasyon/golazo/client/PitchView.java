package com.krolasyon.golazo.client;

import com.krolasyon.golazo.net.Net;
import com.krolasyon.golazo.sim.Match;
import com.krolasyon.golazo.sim.Team;
import com.krolasyon.golazo.world.PitchEntity;
import com.krolasyon.golazo.world.Snapshot;
import net.minecraft.nbt.CompoundTag;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** What this client knows about the match on one pitch. */
final class PitchView {
    private static final int KEEP = 220;
    final PitchEntity pitch;
    final Playback live = new Playback(), replay = new Playback();
    private final ArrayDeque<Snapshot> queue = new ArrayDeque<>();
    private final List<Snapshot> past = new ArrayList<>();
    private int pastBase;

    CompoundTag state;
    int me = -1;
    Team home = Team.TURKIYE, away = Team.BRAZIL;
    String homeKit = "", awayKit = "";
    Match.Phase phase = Match.Phase.KICKOFF;
    int[] goals = new int[2];
    int phaseAge;
    /** 0 calm to 1 wild, for each side's people */
    final float[] mood = {.15f, .15f};
    // the net's ripple: which goal, where and how hard
    float netX, netY, netZ, netHit; int netAge = 999;
    // replay
    private int goalAt = -1, goalAge = -1, repIndex, repEnd; double repTime, repSpeed; boolean replaying;
    int scorer = -1, goalSide, angle;

    PitchView(PitchEntity p) { pitch = p; }

    static PitchView of(PitchEntity p) { if (!(p.view instanceof PitchView)) p.view = new PitchView(p); return (PitchView) p.view; }

    boolean on() { return state != null && live.a != null; }
    Playback now() { return replaying && replay.a != null ? replay : live; }

    void snap(Snapshot s) { queue.add(s); if (queue.size() > 12) queue.poll(); }

    void state(Net.State s) {
        me = s.me();
        if (s.tag() == null) { state = null; me = -1; queue.clear(); past.clear(); pastBase = 0; live.clear(); replaying = false; goalAt = goalAge = -1; return; }
        state = s.tag();
        home = Team.ALL[state.getInt("home")]; away = Team.ALL[state.getInt("away")];
        homeKit = home.id() + "_h"; awayKit = away.id() + (home == away || Team.clash(home, away) ? "_a" : "_h");
        Match.Phase p = Match.Phase.values()[state.getInt("phase")];
        if (p != phase) { phase = p; phaseAge = 0; }
        goals = state.getIntArray("goals");
    }

    void event(Net.Event e) {
        Match.Ev t = Match.Ev.values()[e.type()];
        if (t == Match.Ev.NET) {
            Snapshot s = queue.isEmpty() ? live.b : queue.peekLast();
            if (s != null) { netX = s.bx; netY = s.by; netZ = s.bz; netHit = Math.min(1, e.value() / 22); netAge = 0; }
        }
        if (t == Match.Ev.GOAL) { goalAt = pastBase + past.size() + queue.size(); goalAge = 0; scorer = e.player(); goalSide = e.side(); angle = pitch.level().random.nextInt(3); mood[e.side()] = 1.6f; mood[1 - e.side()] = 0; }
        if (t == Match.Ev.OOH && e.side() >= 0) mood[e.side()] = Math.max(mood[e.side()], .75f);
        if (t == Match.Ev.CORNER || t == Match.Ev.PENALTY) mood[e.side()] = Math.max(mood[e.side()], .6f);
    }

    void tick() {
        phaseAge++; netAge++;
        int n = queue.size() > 6 ? 3 : queue.size() > 3 ? 2 : 1;
        for (int i = 0; i < n && !queue.isEmpty(); i++) { Snapshot s = queue.poll(); live.step(s); past.add(s); if (past.size() > KEEP) { past.remove(0); pastBase++; } }
        for (int i = 0; i < 2; i++) mood[i] += (.12f - mood[i]) * .006f;
        if (live.b != null && phase == Match.Phase.PLAY && live.b.owner >= 0) {
            // the noise grows as an attack nears the goal
            int s = live.b.owner / 11; float d = Math.abs(live.b.bx) - 28;
            if (d > 0 && state != null) mood[s] = Math.max(mood[s], Math.min(.5f, .15f + d * .016f));
        }
        if (goalAge >= 0) {
            goalAge++;
            if (goalAge == 96 && !past.isEmpty()) {
                int from = Math.max(pastBase, goalAt - 74); repEnd = Math.min(pastBase + past.size() - 1, goalAt + 16);
                if (repEnd - from > 20) { replay.clear(); repIndex = from; repTime = from; repSpeed = (repEnd - from) / 126.0; replaying = true; replay.step(copy(from)); netAge = 999; }
            }
            if (replaying) {
                repTime += repSpeed;
                if (repIndex < goalAt + 1 && repTime >= goalAt + 1) netAge = 0;
                if (repTime >= repEnd - 1 || goalAge > 228 || phase != Match.Phase.GOAL && goalAge > 110) { replaying = false; goalAge = -1; }
            } else if (goalAge > 230) goalAge = -1;
        }
    }

    // the replay changes the frames it plays, so it gets its own
    private Snapshot copy(int i) {
        Snapshot o = past.get(Math.max(0, Math.min(past.size() - 1, i - pastBase))), s = new Snapshot();
        System.arraycopy(o.x, 0, s.x, 0, 22); System.arraycopy(o.y, 0, s.y, 0, 22); System.arraycopy(o.z, 0, s.z, 0, 22); System.arraycopy(o.face, 0, s.face, 0, 22); System.arraycopy(o.dive, 0, s.dive, 0, 22); System.arraycopy(o.diveY, 0, s.diveY, 0, 22);
        System.arraycopy(o.act, 0, s.act, 0, 22); System.arraycopy(o.actT, 0, s.actT, 0, 22); System.arraycopy(o.flags, 0, s.flags, 0, 22);
        s.bx = o.bx; s.by = o.by; s.bz = o.bz; s.wx = o.wx; s.wy = o.wy; s.wz = o.wz; s.owner = o.owner;
        return s;
    }

    /** brings the replay to this instant and says how far between its two frames it stands */
    float partial(float pt) {
        if (!replaying || replay.a == null) return pt;
        double t = repTime - repSpeed + repSpeed * pt;
        while (repIndex < (int) t + 1 && repIndex < repEnd) replay.step(copy(++repIndex));
        return (float) Math.max(0, Math.min(1, t - (repIndex - 1)));
    }

    boolean afterGoal() { return goalAge >= 22 && goalAge < 96 && !replaying; }
    int clock() { return state == null ? 0 : state.getInt("sec"); }
    Team team(int s) { return s == 0 ? home : away; }
}
