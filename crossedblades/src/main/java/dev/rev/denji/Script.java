package dev.rev.denji;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The choreography of a cinematic. It is a pure function of (kind, form, variant): the server and every client build
 * the same script from the same three numbers and play it from the same anchors, so nothing has to be streamed.
 */
final class Script {
   /** anchors: where the attacker stood, where the victim stood, first crash, the sky, the last crash */
   static final int P = 0, V = 1, W = 2, S = 3, G = 4;
   static final int FINISHER = 0, PURSUIT = 1;

   enum Ease { LINEAR, IN, OUT, IO, SNAP }

   /** how the victim's body is carried */
   enum Pose { STAND, HURT, FLY, TUMBLE, HELD, FALL, LIE, SLUMP, RISE }

   enum Kind {
      HIT, BOOM, SHOCK, VANISH, INVERT, WHITE, TITLE, AURA, SLASH, BOLT, BEAM, WAVE, PILLAR, DOME, CLONES, COFFIN, RODS, DRAGONS, SOUND, RUMBLE, SPARKS, FINAL
   }

   /** a point relative to an anchor: forward, up, side (right) */
   record Pt(int at, double f, double u, double s) {}

   record Path(Pt a, Pt b, Ease ease, double arc, double orbit, double turns) {}

   record Ev(int t, Kind kind, float power, Pt at, int arg, String cue) {}

   /** the camera of one cut: circles a focus between the two fighters. mode 1/2 = stands still where it was at the start / where it would be at the end */
   static final class Cam {
      float mix, look = 1.05F;
      float a0 = 90, a1 = 90, d0 = 5, d1 = 5, h0 = 1, h1 = 1, fov0 = 1, fov1 = 1, r0, r1;
      int mode;
      boolean flow;

      Cam ang(double a, double b) { a0 = (float)a; a1 = (float)b; return this; }
      Cam dist(double a, double b) { d0 = (float)a; d1 = (float)b; return this; }
      Cam high(double a, double b) { h0 = (float)a; h1 = (float)b; return this; }
      Cam lens(double a, double b) { fov0 = (float)a; fov1 = (float)b; return this; }
      Cam roll(double a, double b) { r0 = (float)a; r1 = (float)b; return this; }
      Cam look(double y) { look = (float)y; return this; }
      Cam still() { mode = 1; return this; }
      Cam await() { mode = 2; return this; }
      /** glide from the last cut's camera instead of cutting */
      Cam flow() { flow = true; return this; }
   }

   static Cam on(double mix) { Cam c = new Cam(); c.mix = (float)mix; return c; }

   static final class Cut {
      int start, len;
      Path actor, victim;
      String clip = "c_hover";
      float from, to;
      Pose pose = Pose.HURT;
      float spin, tilt, lines;
      boolean drill, hidden, away;
      Cam cam = on(0.5);

      Cut a(Pt p) { return a(p, p, Ease.LINEAR, 0); }
      Cut a(Pt p, Pt q, Ease e, double arc) { actor = new Path(p, q, e, arc, 0, 0); return this; }
      Cut v(Pt p) { return v(p, p, Ease.LINEAR, 0); }
      Cut v(Pt p, Pt q, Ease e, double arc) { victim = new Path(p, q, e, arc, 0, 0); return this; }
      Cut vOrbit(Pt centre, double radius, double turns) { victim = new Path(centre, centre, Ease.IN, 0, radius, turns); return this; }
      Cut clip(String c, double a, double b) { clip = c; from = (float)a; to = (float)b; return this; }
      Cut pose(Pose p) { pose = p; return this; }
      Cut pose(Pose p, double s) { pose = p; spin = (float)s; return this; }
      Cut tilt(double t) { tilt = (float)t; return this; }
      Cut drill() { drill = true; return this; }
      Cut lines(double p) { lines = (float)p; return this; }
      Cut hide() { hidden = true; return this; }
      Cut away() { away = true; return this; }
      Cut cam(Cam c) { cam = c; return this; }
   }

   final int form, kind, variant;
   final List<Cut> cuts = new ArrayList<>();
   final List<Ev> events = new ArrayList<>();
   int length;
   private Cut now;

   private Script(int kind, int form, int variant) {
      this.kind = kind;
      this.form = form;
      this.variant = variant;
   }

   static Pt pt(int at, double f, double u, double s) { return new Pt(at, f, u, s); }
   static Pt pt(int at) { return new Pt(at, 0, 0, 0); }

   // ------------------------------------------------------------------ building
   private Cut cut(int len) {
      Cut c = new Cut();
      c.start = length;
      c.len = len;
      if (now != null) {
         c.actor = still(now.actor);
         c.victim = still(now.victim);
         c.pose = now.pose;
         c.clip = now.clip;
         c.from = c.to = now.to;
      } else {
         c.a(pt(P));
         c.v(pt(V));
      }
      cuts.add(c);
      length += len;
      return now = c;
   }

   private static Path still(Path p) { return new Path(p.b, p.b, Ease.LINEAR, 0, 0, 0); }

   private Script ev(int dt, Kind k, double power, Pt at, int arg, String cue) {
      events.add(new Ev(now.start + dt, k, (float)power, at, arg, cue));
      return this;
   }

   private Script ev(int dt, Kind k, double power) { return ev(dt, k, power, null, 0, null); }
   private Script ev(int dt, Kind k, double power, int arg) { return ev(dt, k, power, null, arg, null); }
   private Script boom(int dt, double r, Pt at) { return ev(dt, Kind.BOOM, r, at, 0, null); }
   private Script hit(int dt, double share) { return ev(dt, Kind.HIT, share); }
   private Script cue(int dt, String s, double pitch) { return ev(dt, Kind.SOUND, pitch, null, 0, s); }

   // ------------------------------------------------------------------ evaluation
   Cut at(float t) {
      Cut c = cuts.get(0);
      for (Cut x : cuts) if (t >= x.start) c = x; else break;
      return c;
   }

   static double ease(Ease e, double k) {
      k = Mth.clamp(k, 0, 1);
      return switch (e) {
         case LINEAR -> k;
         case IN -> k * k * k;
         case OUT -> 1 - Math.pow(1 - k, 3);
         case IO -> k * k * (3 - 2 * k);
         case SNAP -> 1 - Math.pow(1 - k, 7);
      };
   }

   /** the anchors of one performance in the world */
   record Ground(Vec3[] at, float yaw, boolean dig, float[] lift, Script script) {
      /** how much higher or lower the ground is at a point than at its anchor */
      private float rise(Pt p) {
         if (lift == null || p.u >= 6) return 0;
         int i = script.marks().indexOf(p);
         float r = i < 0 || i >= lift.length ? 0 : lift[i];
         return r > 0 ? (float)Math.max(0, r - Math.max(0, p.u - 1)) : p.u > 1.5 ? 0 : r;
      }

      Vec3 dir() { return Vec3.directionFromRotation(0, yaw); }

      Vec3 pos(Pt p) {
         Vec3 d = dir();
         double u = p.u < 0 && !dig && p.at != S ? 0 : p.u;
         return at[p.at].add(d.x * p.f - d.z * p.s, u + rise(p), d.z * p.f + d.x * p.s);
      }

      Vec3 along(Path p, double k) {
         if (p.orbit > 0) {
            double a = Math.toRadians(yaw) + ease(p.ease, k) * p.turns * Math.PI * 2;
            return pos(p.a).add(-Math.sin(a) * p.orbit, 0.12 * Math.sin(a * 2), Math.cos(a) * p.orbit);
         }
         double e = ease(p.ease, k);
         Vec3 a = pos(p.a), b = pos(p.b);
         return a.lerp(b, e).add(0, p.arc * 4 * e * (1 - e), 0);
      }
   }

   static double phase(Cut c, float t) { return c.len <= 0 ? 1 : Mth.clamp((t - c.start) / c.len, 0, 1); }

   static float age(Cut c, float t) { return Mth.lerp((float)phase(c, t), c.from, c.to); }

   // ------------------------------------------------------------------ the scripts
   private static Script[] cache = new Script[0];

   static synchronized Script of(int kind, int form, int variant) {
      int key = (kind * 64 + form) * 4 + (variant & 3);
      if (key >= cache.length) cache = java.util.Arrays.copyOf(cache, key + 64);
      if (cache[key] == null) {
         Script s = new Script(kind, form, variant & 3);
         if (kind == PURSUIT) s.pursuit(); else s.finisher();
         cache[key] = s;
      }
      return cache[key];
   }

   private void finisher() {
      switch (form) {
         // Denji: street fight, then saws, then the four-armed devil
         case 1 -> { punch("c_haymaker", 4); skyThrow("c_uppercut"); meteor("c_fall_fist", 6); }
         case 2 -> { sawRush(); drag(); skyThrow("c_uppercut"); meteor("c_dive", 7); }
         case 3 -> { roar(); punch("c_haymaker", 5.5); pinball(5); grind(); meteor("c_dive", 9); }
         // Ichigo
         case 11 -> { punch("c_haymaker", 4); flurryWall(); skyThrow("c_uppercut"); meteor("c_fall_fist", 6); }
         case 12 -> { pass("slash1", 1); skyThrow("smash"); fallingBlade(6.5); }
         case 13 -> { punch("smash", 4); launch("slash4"); wave("slash5", 8); }
         case 14 -> { pass("dash", 3); barrage(12); fallingBlade(7); }
         case 15 -> { roar(); punch("c_haymaker", 4.5); drag(); barrage(9); meteor("c_dive", 7); }
         case 16 -> { roar(); drag(); skyThrow("c_uppercut"); beam("cero", 8.5, false); }
         case 17 -> { pass("slash1", 1); launch("slash4"); lastCut(9); }
         case 18 -> { pass("lunge", 1); launch("slash4"); dark(); wave("slash5", 10); }
         case 19 -> { punch("c_haymaker", 4); pinball(4); skyThrow("c_uppercut"); meteor("c_fall_fist", 7); }
         case 20 -> { pass("dash", 4); pinball(6); lastCut(7); }
         case 21 -> { pass("slash1", 2); barrage(10); crossWave(8); }
         case 22 -> { roar(); punch("c_haymaker", 5); launch("slash4"); beam("cero", 9, true); }
         case 23 -> { pass("lunge", 2); skyThrow("c_uppercut"); fallingBlade(9); }
         case 24 -> { roar(); punch("smash", 5.5); barrage(14); beam("cero", 10, true); }
         // Mirror Guardian
         case 31 -> { pass("lunge", 2); prison(false, 40); skyThrow("c_uppercut"); beam("wave", 7, false); }
         case 32 -> { pass("dash", 4); barrage(12); lastCut(7); }
         case 33 -> { prison(false, 34); skyThrow("smash"); fallingBlade(8.5); }
         // Aizen: he hardly moves; the world does
         case 41 -> { stroll(); pass("slash1", 1); barrage(8); lastCut(6); }
         case 42 -> { pass("dash", 3); pinball(5); stroll(); lastCut(7); }
         case 43 -> { stroll(); launch("c_raise"); coffin(8); }
         case 44 -> { stroll(); prison(true, 46); beam("wave", 7.5, false); }
         case 45 -> { launch("c_raise"); prison(false, 34); meteor("c_fall_fist", 8); }
         case 46 -> { stroll(); punch("lunge", 5); beam("wave", 9, true); }
         case 47 -> { pass("dash", 3); skyThrow("c_uppercut"); coffin(9); }
         case 48 -> { roar(); punch("smash", 6); launch("c_raise"); beam("wave", 11, true); }
         case 49 -> { stroll(); launch("c_raise"); prison(true, 34); dragons(12); }
         default -> { punch("c_haymaker", 4); meteor("c_fall_fist", 6); }
      }
      farewell();
      events.sort(java.util.Comparator.comparingInt(Ev::t));
   }

   private List<Pt> marks;

   /** every point off the anchors, always in the same order: the server measures the ground there once */
   synchronized List<Pt> marks() {
      if (marks == null) {
         java.util.LinkedHashSet<Pt> all = new java.util.LinkedHashSet<>();
         for (Cut c : cuts) for (Path p : new Path[]{c.actor, c.victim}) {
            all.add(p.a);
            all.add(p.b);
         }
         for (Ev e : events) if (e.at != null) all.add(e.at);
         all.removeIf(p -> p.at == S || p.u >= 6 || Math.abs(p.f) + Math.abs(p.s) < 0.3);
         marks = new ArrayList<>(all);
      }
      return marks;
   }

   private boolean fresh() { return cuts.isEmpty(); }

   /** the name of the technique, with the attacker gathering himself */
   private void intro(String clip) {
      cut(22).clip(clip, 0, 22).pose(Pose.STAND).cam(on(0).ang(196, 158).dist(4.6, 2.5).high(0.15, 0.75).lens(1.1, 0.82).look(1.35));
      ev(0, Kind.TITLE, 1);
      ev(0, Kind.AURA, 1, 24);
      cue(0, "cine_riser", 1.0);
      ev(4, Kind.RUMBLE, 0.35, 16);
   }

   /** a monstrous wake-up: aura, thunder, the ground coming apart around his feet */
   private void roar() {
      cut(16).clip("c_charge", 0, 16).pose(Pose.STAND).cam(on(0).ang(172, 178).dist(1.7, 1.35).high(0.25, 0.35).lens(0.8, 0.7).look(1.6).roll(-5, -3));
      ev(0, Kind.TITLE, 1);
      ev(0, Kind.AURA, 1.4, 46);
      cue(0, "cine_riser", 0.9);
      cut(28).clip("c_roar", 0, 28).pose(Pose.STAND).cam(on(0).ang(150, 210).dist(3.2, 8.2).high(0.05, 1.6).lens(0.95, 1.15).look(1.3));
      ev(4, Kind.WHITE, 0.6);
      ev(4, Kind.BOOM, 3.2, pt(P), 1, null);
      ev(4, Kind.PILLAR, 1.1, pt(P), 26, null);
      ev(4, Kind.RUMBLE, 1.1, 24);
      ev(8, Kind.BOLT, 1, pt(P, 0, 1, 0), 8, null);
      ev(16, Kind.BOLT, 1, pt(P, 0, 1, 0), 8, null);
      cue(4, "cine_boom", 0.8);
   }

   /** he simply walks */
   private void stroll() {
      boolean first = fresh();
      Pt from = first ? pt(P) : now.actor.b;
      Pt v = now == null ? pt(V) : now.victim.b;
      Pt to = first ? pt(P, 0.9, 0, 0) : new Pt(v.at, v.f - 3.4, 0, 0);
      cut(20).a(first ? from : new Pt(v.at, v.f - 4.6, 0, 0), to, Ease.LINEAR, 0).clip("c_walk", 0, 20)
         .pose(first ? Pose.STAND : Pose.SLUMP).cam(on(0).ang(160, 176).dist(3.8, 2.3).high(0.1, 0.35).lens(0.9, 0.78).look(1.5));
      if (first) {
         ev(0, Kind.TITLE, 1);
         cue(0, "cine_riser", 0.8);
      }
      ev(0, Kind.AURA, 0.8, 30);
      cut(16).clip("c_raise", 0, 16).pose(first ? Pose.RISE : Pose.SLUMP).cam(on(0.8).ang(20, -14).dist(4.4, 5.6).high(0.6, 1.5).lens(0.95, 1.02));
      ev(3, Kind.SHOCK, 2.4, pt(v.at, v.f, 1, 0), 1, null);
      ev(3, Kind.RUMBLE, 0.8, 12);
      cue(3, "aizen_pressure", 1.0);
   }

   /** the blow that starts it: hit-stop, then the victim is a cannonball that goes through whatever is in the way */
   private void punch(String clip, double crater) {
      if (fresh()) intro("c_charge");
      Pt v = now.victim.b;
      Pt near = new Pt(v.at, v.f - 1.25, v.u, 0);
      cut(5).a(now.actor.b, near, Ease.IN, 0).clip(clip, 0, swing(clip) - 1).pose(Pose.STAND).lines(0.8).cam(on(0.5).ang(100, 80).dist(5.2, 3.4).high(0.2, 0.2).lens(1.15, 1.0));
      ev(0, Kind.VANISH, 0.8);
      cue(0, "cine_vanish", 1.0);
      cut(9).a(near).clip(clip, swing(clip), swing(clip) + 1.4).pose(Pose.HURT).cam(on(0.55).ang(74, 68).dist(2.5, 2.1).high(0.25, 0.2).lens(0.82, 0.76).look(1.25).roll(-7, -9));
      hit(0, 0.1);
      ev(0, Kind.INVERT, 1, 4);
      ev(0, Kind.SHOCK, 2.2, null, 2, null);
      ev(0, Kind.SPARKS, 1.2);
      ev(0, Kind.RUMBLE, 1.3, 9);
      cue(0, "cine_boom", 1.15);
      cut(13).clip(clip, swing(clip) + 1.4, tail(clip)).v(v, pt(W), Ease.LINEAR, 1.1).pose(Pose.FLY).drill().lines(1).cam(on(1).ang(58, 118).dist(5.5, 7).high(0.6, 1.6).lens(1.2, 1.3));
      ev(0, Kind.WHITE, 0.55);
      ev(0, Kind.SHOCK, 4.2, v, 2, null);
      ev(0, Kind.BOOM, 2.2, v, 2, null);
      cue(0, "cine_sonic", 1.0);
      cut(20).v(pt(W), pt(W, 1.2, -0.7, 0), Ease.OUT, 0).pose(Pose.SLUMP).clip(clip, tail(clip), tail(clip)).cam(on(1).ang(150, 128).dist(9.5, 8).high(1.0, 2.6).lens(1.12, 1.0));
      hit(0, 0.05);
      boom(0, crater, pt(W));
      ev(0, Kind.RUMBLE, 1.7, 18);
      cue(0, "cine_boom", 0.85);
   }

   /** sheathed step: he is already behind you, and the cut comes afterwards */
   private void pass(String clip, int times) {
      if (fresh()) intro("c_charge");
      Pt v = now.victim.b;
      cut(10).a(new Pt(v.at, v.f - 6.0, v.u, 0)).clip("c_charge", 8, 18).pose(Pose.STAND).cam(on(0).ang(40, 28).dist(3.0, 2.2).high(0.2, 0.3).lens(0.85, 0.72).look(1.2));
      ev(2, Kind.DOME, 0.8, 34 + times * 7);
      for (int i = 0; i < times; i++) {
         double side = i % 2 == 0 ? 1 : -1;
         double f = 6.2 * side, s = times == 1 ? 0 : 1.6 * ((i % 3) - 1);
         cut(i == times - 1 ? 5 : 7).a(new Pt(v.at, v.f - f, v.u, -s), new Pt(v.at, v.f + f, v.u, s), Ease.SNAP, 0).clip(clip, 2, i == times - 1 ? 7 : 9).lines(1).pose(Pose.HURT)
            .cam(on(0.8).ang(84 + i * 47, 76 + i * 47).dist(5.4, 5.0).high(0.35, 0.8).lens(1.12, 1.0));
         ev(0, Kind.VANISH, 1);
         ev(1, Kind.SLASH, 1.25, 1);
         cue(0, "cine_vanish", 1.1);
         if (i < times - 1) hit(2, 0.04);
      }
      cut(16).clip("c_still", 0, 16).away().pose(Pose.HURT).cam(on(0).ang(8, -4).dist(2.6, 3.4).high(0.5, 0.45).lens(0.74, 0.78).look(1.45).roll(6, 2));
      cue(6, "aizen_unsheathe", 1.0);
      cut(15).v(v, pt(W), Ease.LINEAR, 0.9).pose(Pose.TUMBLE, 1.6).drill().lines(0.8).clip("c_still", 16, 20).away().cam(on(1).ang(64, 112).dist(5.6, 7.2).high(0.7, 1.6).lens(1.15, 1.25));
      hit(0, 0.12);
      ev(0, Kind.INVERT, 1, 4);
      ev(0, Kind.SLASH, 2.4, 5);
      ev(0, Kind.SHOCK, 3.6, v, 2, null);
      ev(0, Kind.RUMBLE, 1.2, 10);
      cue(0, "aizen_cut", 0.85);
      cue(1, "cine_sonic", 1.1);
      cut(16).v(pt(W), pt(W, 0.8, -0.5, 0), Ease.OUT, 0).pose(Pose.SLUMP).clip("c_still", 20, 24).away().cam(on(1).ang(146, 128).dist(9, 7.6).high(0.8, 2.2).lens(1.1, 1.0));
      boom(0, 3.6, pt(W));
      ev(0, Kind.RUMBLE, 1.4, 14);
      cue(0, "cine_boom", 0.95);
   }

   /** up into the sky */
   private void launch(String clip) {
      if (fresh()) intro("c_charge");
      Pt v = now.victim.b;
      Pt near = new Pt(v.at, v.f - 1.4, v.u, 0);
      cut(8).a(near).clip(clip, 0, swing(clip)).pose(Pose.SLUMP).cam(on(0.4).ang(118, 104).dist(3.4, 2.9).high(0.05, 0.05).lens(1.05, 0.92).look(0.9));
      ev(0, Kind.VANISH, 1, near, 0, null);
      cue(0, "cine_vanish", 0.9);
      cut(6).a(near).clip(clip, swing(clip), swing(clip) + 1).pose(Pose.HURT).cam(on(0.6).ang(96, 92).dist(2.4, 2.2).high(-0.1, -0.1).lens(0.85, 0.8).roll(8, 10));
      hit(0, 0.08);
      ev(0, Kind.INVERT, 1, 3);
      ev(0, Kind.SHOCK, 2.8, null, 0, null);
      ev(0, Kind.RUMBLE, 1.1, 7);
      cue(0, "cine_boom", 1.2);
      cut(17).v(v, pt(S), Ease.OUT, 0).a(near).clip(clip, swing(clip) + 1, tail(clip)).pose(Pose.TUMBLE, 2.2).drill().lines(0.9).cam(on(0.75).ang(70, 40).dist(6.5, 8.5).high(-2.2, -4.5).lens(1.1, 1.25));
      ev(0, Kind.PILLAR, 0.8, v, 14, null);
      ev(0, Kind.BOOM, 2.6, v, 2, null);
      cue(0, "cine_sonic", 0.95);
   }

   /** launched up, and he is already there above; caught by the throat, swung, and hurled back into the earth */
   private void skyThrow(String clip) {
      launch(clip);
      cut(12).a(pt(S, -0.4, 4.4, 0), pt(S, -0.6, 1.4, 0), Ease.IN, 0).v(pt(S, 0, -1.6, 0), pt(S, 0.2, 0, 0), Ease.OUT, 0).clip("c_hover", 0, 12).pose(Pose.RISE).cam(on(0.2).ang(198, 186).dist(5.0, 3.8).high(4.2, 3.0).lens(1.0, 0.9).look(0.4));
      ev(0, Kind.VANISH, 1.2, pt(S, -0.4, 4.4, 0), 0, null);
      cue(0, "cine_vanish", 0.8);
      cut(28).a(pt(S, -0.6, 1.4, 0), pt(S, -0.6, 1.0, 0), Ease.LINEAR, 0).v(pt(S, 0.3, 1.45, 0), pt(S, 0.3, 1.05, 0), Ease.LINEAR, 0).clip("c_grab", 0, 28).pose(Pose.HELD).cam(on(0.5).ang(120, -60).dist(3.6, 2.9).high(0.1, 0.5).lens(0.88, 0.8).look(1.2));
      ev(1, Kind.SHOCK, 1.5, null, 0, null);
      ev(4, Kind.AURA, 1.2, 40);
      cue(1, "hook", 0.8);
      cue(8, "cine_riser", 1.3);
      cut(17).a(pt(S, -0.6, 1.0, 0)).vOrbit(pt(S, -0.6, 1.2, 0), 1.75, 3).clip("c_spin", 0, 17).pose(Pose.FLY).lines(0.5).cam(on(0).ang(60, 100).dist(5.2, 6.4).high(1.8, 2.8).lens(1.0, 1.15).roll(0, 12));
      ev(3, Kind.SHOCK, 1.6, null, 0, null);
      ev(10, Kind.SHOCK, 2.2, null, 0, null);
      cue(2, "cyclone", 1.1);
      cut(4).v(pt(S, 0.9, 1.0, 0)).clip("c_throw", 4, 6).pose(Pose.FLY).cam(on(0.3).ang(150, 146).dist(2.8, 2.5).high(0.6, 0.5).lens(0.86, 0.82));
      hit(0, 0.1);
      ev(0, Kind.INVERT, 1, 3);
      ev(0, Kind.RUMBLE, 1.2, 6);
      cue(0, "cine_sonic", 0.9);
      cut(10).v(pt(S, 0.9, 1.0, 0), pt(G), Ease.IN, 0).clip("c_throw", 6, 14).pose(Pose.FALL, 1.5).drill().lines(1).cam(on(1).ang(34, 30).dist(7.5, 6.5).high(1.0, 0.9).lens(1.15, 1.35).await());
      ev(0, Kind.SHOCK, 4.5, pt(S, 0.9, 1.0, 0), 3, null);
      cut(22).v(pt(G), pt(G, 0, -1.4, 0), Ease.SNAP, 0).clip("c_hover", 0, 22).pose(Pose.LIE).cam(on(1).ang(24, 44).dist(12, 10.5).high(3.0, 6.0).lens(1.15, 1.0));
      hit(0, 0.12);
      ev(0, Kind.WHITE, 0.8);
      boom(0, kind == PURSUIT ? 4.2 : 5.6, pt(G));
      ev(0, Kind.RUMBLE, 2.2, 22);
      cue(0, "cine_boom", 0.7);
   }

   /** a thousand blows from every side at once */
   private void barrage(int n) {
      if (now.victim.b.at != S) launch("slash4");
      cut(8).a(pt(S, -3.4, 0.6, 0)).v(pt(S), pt(S, 0, 0.3, 0), Ease.OUT, 0).clip("c_hover", 0, 8).pose(Pose.HURT).cam(on(0).ang(176, 184).dist(2.0, 1.6).high(0.4, 0.4).lens(0.76, 0.68).look(1.5));
      ev(0, Kind.VANISH, 1, pt(S, -3.4, 0.6, 0), 0, null);
      ev(0, Kind.DOME, 1, 14 + n * 4);
      ev(1, Kind.AURA, 1, 10);
      cue(0, "cine_vanish", 0.7);
      String[] swings = {"slash1", "slash2", "slash4", "slash3", "slash2", "slash1"};
      for (int i = 0; i < n; i++) {
         double a = i * 2.39996, r = 2.1, up = 1.5 * Math.sin(i * 1.7);
         Pt q = pt(S, -Math.cos(a) * r, 0.3 + up, Math.sin(a) * r);
         Pt q2 = pt(S, Math.cos(a) * r * 1.5, 0.3 - up, -Math.sin(a) * r * 1.5);
         String s = swings[i % swings.length];
         cut(4).a(q, q2, Ease.SNAP, 0).clip(s, swing(s) - 2, swing(s) + 3).pose(Pose.TUMBLE, 0.35).lines(0.7).cam(on(0.9).ang(60 + i * 31, 72 + i * 31).dist(4.8 - 1.4 * i / n, 4.5 - 1.4 * i / n).high(0.4 + 0.7 * Math.sin(i), 0.4 + 0.7 * Math.sin(i + 0.5)).lens(1.05, 0.98).roll(i % 2 == 0 ? 8 : -8, 0));
         hit(1, 0.22 / n);
         ev(0, Kind.CLONES, 1, 5);
         ev(1, Kind.SLASH, 1.5 + 0.08 * i, 2);
         ev(1, Kind.RUMBLE, 0.6, 3);
         if (i % 3 == 2) ev(1, Kind.SHOCK, 1.8, null, 0, null);
         cue(0, i % 2 == 0 ? "aizen_flash" : "aizen_cut", 1.0 + 0.03 * i);
      }
      cut(8).clip("c_hover", 0, 8).pose(Pose.HURT).cam(on(1).ang(90, 84).dist(3.4, 4.2).high(0.2, 0.3).lens(0.8, 0.84));
      hit(3, 0.06);
      ev(3, Kind.INVERT, 1, 4);
      ev(3, Kind.SLASH, 3.2, 14);
      ev(3, Kind.SHOCK, 4.5, null, 0, null);
      ev(3, Kind.RUMBLE, 1.6, 8);
      cue(3, "cine_boom", 1.2);
   }

   /** kept in the air, hit again wherever he flies */
   private void pinball(int n) {
      if (now.victim.b.at != S) launch("slash4");
      Pt last = pt(S);
      for (int i = 0; i < n; i++) {
         double a = i * 2.2 + 0.6;
         Pt next = i == n - 1 ? pt(S) : pt(S, Math.cos(a) * 7.5, (i % 2 == 0 ? 1 : -1) * 2.6, Math.sin(a) * 7.5);
         double ba = Math.atan2(next.s - last.s, next.f - last.f);
         String s = i % 3 == 0 ? "c_haymaker" : i % 3 == 1 ? "slash2" : "c_uppercut";
         cut(4).a(new Pt(S, last.f - 1.4 * Math.cos(ba), last.u, last.s - 1.4 * Math.sin(ba))).v(last).clip(s, swing(s) - 1, swing(s) + 1.5).pose(Pose.HURT)
            .cam(on(0.5).ang(80 + i * 55, 74 + i * 55).dist(3.4, 3.1).high(0.3, 0.3).lens(0.92, 0.86).roll(i % 2 == 0 ? -9 : 9, 0));
         hit(0, 0.18 / n);
         ev(0, Kind.VANISH, 1.1);
         ev(0, Kind.INVERT, 0.7, 2);
         ev(0, Kind.SHOCK, 2.4, null, 2, null);
         ev(0, Kind.SPARKS, 1.2);
         ev(0, Kind.RUMBLE, 1, 4);
         cue(0, "cine_boom", 1.35 + i * 0.04);
         cut(7).v(last, next, Ease.OUT, 0).clip(s, swing(s) + 1.5, tail(s)).pose(Pose.TUMBLE, 1.3).lines(0.9).drill().cam(on(0.9).ang(60 + i * 55, 84 + i * 55).dist(6.6, 7.6).high(0.8, 1.2).lens(1.18, 1.22));
         cue(0, "cine_sonic", 1.2);
         last = next;
      }
   }

   /** face first, along the ground, all the way */
   private void drag() {
      Pt v = now == null || now.victim.b.at == P ? pt(V) : now.victim.b;
      if (v.at == S) return;
      cut(8).a(new Pt(v.at, v.f - 0.9, v.u, 0)).clip("c_drag", 0, 6).pose(Pose.HELD).cam(on(0.5).ang(100, 88).dist(2.8, 2.4).high(0.1, 0.1).lens(0.86, 0.8).look(1.2));
      ev(0, Kind.VANISH, 1, new Pt(v.at, v.f - 0.9, v.u, 0), 0, null);
      ev(5, Kind.SHOCK, 1.6, null, 0, null);
      cue(0, "cine_vanish", 0.9);
      cue(5, "hook", 0.75);
      cut(24).a(new Pt(v.at, v.f - 1.0, -0.35, 0), pt(G, -1.0, -0.35, 0), Ease.IO, 0).v(new Pt(v.at, v.f, -0.75, 0), pt(G, 0, -0.75, 0), Ease.IO, 0).clip("c_drag", 6, 18).pose(Pose.LIE).tilt(10).drill().lines(1)
         .cam(on(0.7).ang(140, 40).dist(4.4, 5.6).high(-0.1, 0.9).lens(1.15, 1.3));
      for (int i = 0; i < 6; i++) {
         hit(i * 4, 0.02);
         ev(i * 4, Kind.SPARKS, 1);
      }
      ev(0, Kind.RUMBLE, 1.1, 24);
      cue(0, "cine_rumble", 1.0);
      cue(2, "cyclone", 0.8);
      cut(12).v(pt(G, 0, -0.75, 0), pt(G), Ease.OUT, 1.4).a(pt(G, -1.6, 0, 0)).clip("c_uppercut", 6, 12).pose(Pose.TUMBLE, 0.6).cam(on(0.8).ang(60, 72).dist(6, 7).high(0.6, 1.4).lens(1.05, 1.0));
      boom(0, 3.4, pt(G));
      ev(0, Kind.RUMBLE, 1.4, 10);
      cue(0, "cine_boom", 1.0);
      // whatever follows starts here
      Path p = now.victim;
      now.victim = new Path(p.a(), pt(G), p.ease(), p.arc(), 0, 0);
   }

   private void sawRush() {
      intro("c_charge");
      cut(6).a(pt(P), pt(V, -1.3, 0, 0), Ease.IN, 0).clip("dash", 0, 6).pose(Pose.STAND).lines(1).cam(on(0.5).ang(110, 84).dist(5.6, 3.6).high(0.2, 0.3).lens(1.15, 1.0));
      cue(0, "motor", 1.0);
      String[] s = {"slash1", "slash2", "slash1", "slash4"};
      for (int i = 0; i < 4; i++) {
         cut(5).clip(s[i], swing(s[i]) - 2, swing(s[i]) + 3).pose(Pose.HURT).cam(on(0.6).ang(70 + i * 24, 62 + i * 24).dist(3, 2.7).high(0.3, 0.3).lens(0.95, 0.9).roll(i % 2 == 0 ? 7 : -7, 0));
         hit(2, 0.05);
         ev(2, Kind.SPARKS, 1.6);
         ev(2, Kind.SLASH, 1.1, 1);
         ev(2, Kind.RUMBLE, 0.8, 4);
         cue(0, "slash" + (i + 1), 1.0);
      }
   }

   /** the saws bite in and stay in */
   private void grind() {
      Pt v = now.victim.b;
      cut(34).a(new Pt(v.at, v.f - 1.15, v.u, 0)).v(v).clip("rip", 2, 26).pose(Pose.HURT).cam(on(0.55).ang(70, 190).dist(3.4, 2.8).high(0.2, 0.7).lens(0.9, 0.82));
      cue(0, "rip", 1.0);
      cue(12, "motor", 1.2);
      ev(0, Kind.VANISH, 1);
      ev(0, Kind.DOME, 1, 34);
      ev(0, Kind.RUMBLE, 0.8, 34);
      for (int i = 0; i < 8; i++) {
         hit(2 + i * 4, 0.02);
         ev(2 + i * 4, Kind.SPARKS, 2);
      }
   }

   /** pressed into the wall and hit until the wall is gone */
   private void flurryWall() {
      Pt v = now.victim.b;
      Pt near = new Pt(v.at, v.f - 1.2, v.u, 0);
      cut(6).a(near).clip("c_barrage", 0, 4).pose(Pose.SLUMP).cam(on(0.5).ang(120, 112).dist(3.4, 3).high(0.2, 0.3).lens(0.95, 0.9));
      ev(0, Kind.VANISH, 1, near, 0, null);
      cue(0, "cine_vanish", 1.0);
      cut(30).a(near).v(v, new Pt(v.at, v.f + 0.9, v.u, 0), Ease.LINEAR, 0).clip("c_barrage", 4, 34).pose(Pose.HURT).lines(0.6).drill().cam(on(0.5).ang(112, 60).dist(3.0, 2.4).high(0.3, 0.2).lens(0.95, 0.82));
      for (int i = 0; i < 10; i++) {
         hit(i * 3, 0.016);
         ev(i * 3, Kind.SPARKS, 0.8);
         ev(i * 3, Kind.RUMBLE, 0.6, 3);
         if (i % 3 == 0) ev(i * 3, Kind.SHOCK, 1.6, null, 2, null);
         cue(i * 3, "ichi_hit", 0.9 + 0.03 * i);
      }
   }

   private void prison(boolean rods, int hold) {
      if (fresh()) intro("c_raise");
      Pt v = now.victim.b;
      double up = v.at == S ? 0 : 1.7;
      Pt held = new Pt(v.at, v.f, v.u + up, 0);
      cut(12).a(new Pt(v.at, v.f - 5, v.u, 0)).v(v, held, Ease.OUT, 0).clip("c_raise", 0, 12).pose(Pose.RISE).cam(on(0).ang(200, 186).dist(4.6, 3.6).high(0.4, 0.8).lens(0.95, 0.88).look(1.5));
      ev(0, Kind.VANISH, 0.8);
      ev(0, Kind.DOME, 0.9, hold + 14);
      cue(0, "aizen_binding", 1.0);
      cut(hold).v(held).clip("c_raise", 12, 20).pose(Pose.HELD).cam(on(0.9).ang(-30, 120).dist(5.4, 4.2).high(0.2, 1.6).lens(1.0, 0.86));
      int n = rods ? 6 : 8;
      for (int i = 0; i < n; i++) {
         int t = 2 + i * Math.max(2, (hold - 14) / n);
         ev(t, Kind.RODS, i, held, hold - t + 2, null);
         ev(t, Kind.RUMBLE, 0.8, 4);
         hit(t, 0.02);
         cue(t, rods ? "aizen_pierce" : "mirror_shift", 0.9 + i * 0.05);
      }
      cut(5).v(held).clip("c_fist", 0, 5).pose(Pose.HURT).cam(on(0).ang(176, 178).dist(1.9, 1.6).high(0.4, 0.4).lens(0.72, 0.66).look(1.5));
      ev(3, Kind.INVERT, 1, 4);
      ev(3, Kind.SHOCK, 4, held, 0, null);
      hit(3, 0.06);
      cue(3, "v5_break", 0.8);
      now.v(held);
      if (v.at != S) {
         cut(4).v(held, v, Ease.IN, 0).pose(Pose.FALL).cam(on(1).ang(96, 92).dist(5, 5).high(0.6, 0.6));
      }
   }

   // ------------------------------------------------------------------ endings
   /** he comes down like a meteor */
   private void meteor(String clip, double crater) {
      cut(26).a(pt(S, -1.5, 3, 0), pt(S, -1.5, 3.6, 0), Ease.OUT, 0).clip("c_charge_air", 0, 26).cam(on(0).ang(150, 208).dist(3.8, 2.4).high(-0.5, 0.2).lens(1.0, 0.76).look(1.25));
      settle();
      ev(0, Kind.VANISH, 1.2);
      ev(0, Kind.AURA, 1.8, 40);
      ev(0, Kind.RUMBLE, 0.5, 26);
      ev(6, Kind.BOLT, 1, pt(S, -1.5, 4, 0), 7, null);
      ev(15, Kind.BOLT, 1, pt(S, -1.5, 4, 0), 7, null);
      cue(0, "cine_riser", 1.0);
      cut(11).a(pt(S, -1.5, 3.6, 0), pt(G, -0.2, 0.3, 0), Ease.IN, 0).clip(clip, 0, 11).tilt(clip.equals("c_dive") ? 0 : 24).lines(1).drill().cam(on(0.0).ang(24, 20).dist(8, 7).high(0.8, 1.0).lens(1.1, 1.4).await());
      ev(0, Kind.SHOCK, 5, pt(S, -1.5, 3.6, 0), 0, null);
      cue(0, "cine_sonic", 0.8);
      cut(7).a(pt(G, -0.2, 0.3, 0)).clip(clip, 11, 12).pose(Pose.LIE).cam(on(0.5).ang(84, 80).dist(3, 2.7).high(0.1, 0.1).lens(0.8, 0.74).roll(-10, -12));
      ev(0, Kind.INVERT, 1, 7);
      hit(0, 0.1);
      ev(0, Kind.RUMBLE, 1.6, 7);
      cue(0, "cine_sonic", 0.6);
      finale(crater, clip, 12, 16);
   }

   private void settle() {
      Pt v = now.victim.b;
      if (v.at != G) now.v(pt(G, 0, -1.2, 0));
      now.pose(Pose.LIE);
   }

   /** a cut from the sky, drawn all the way to the ground */
   private void fallingBlade(double crater) {
      cut(28).a(pt(S, -2, 2.4, 0), pt(S, -2, 3, 0), Ease.OUT, 0).clip("c_blade_up", 0, 28).cam(on(0).ang(206, 152).dist(4.2, 2.5).high(-0.9, 0.0).lens(1.05, 0.76).look(1.5));
      settle();
      ev(0, Kind.VANISH, 1.2);
      ev(0, Kind.DOME, 0.9, 46);
      ev(0, Kind.AURA, 1.8, 44);
      ev(4, Kind.PILLAR, 0.8, pt(S, -2, 3, 0), 24, null);
      ev(10, Kind.BOLT, 1, pt(S, -2, 4, 0), 8, null);
      ev(20, Kind.BOLT, 1, pt(S, -2, 4, 0), 8, null);
      cue(0, "cine_riser", 0.9);
      cut(10).a(pt(S, -2, 3, 0), pt(G, -1.4, 0.2, 0), Ease.IN, 0).clip("smash", 9, 13).lines(1).drill().cam(on(0).ang(30, 24).dist(8.5, 7.5).high(0.8, 1.0).lens(1.1, 1.4).await());
      ev(0, Kind.SHOCK, 5, pt(S, -2, 3, 0), 0, null);
      cue(0, "cine_sonic", 0.75);
      cut(8).clip("smash", 13, 14).pose(Pose.LIE).cam(on(0.5).ang(92, 86).dist(3.6, 3.2).high(0.2, 0.2).lens(0.82, 0.76).roll(10, 12));
      ev(0, Kind.INVERT, 1, 7);
      ev(0, Kind.SLASH, 5, 1);
      hit(0, 0.1);
      cue(0, "aizen_cut", 0.6);
      finale(crater, "smash", 14, 22);
   }

   /** the wave that eats the road */
   private void wave(String clip, double crater) {
      Pt v = now.victim.b;
      Pt aim = v.at == S ? pt(S) : pt(G);
      Pt from = v.at == S ? pt(S, -10, 1.5, 0) : pt(G, -12, 0, 0);
      cut(26).a(from).clip("c_blade_up", 0, 26).v(aim).pose(v.at == S ? Pose.HURT : Pose.SLUMP).cam(on(0).ang(168, 200).dist(4.4, 2.6).high(0.0, 0.3).lens(1.05, 0.8).look(1.6));
      ev(0, Kind.VANISH, 1.2);
      ev(0, Kind.AURA, 2, 34);
      ev(0, Kind.RUMBLE, 0.7, 26);
      ev(2, Kind.PILLAR, 1.0, from, 24, null);
      cue(0, "cine_riser", 0.85);
      cut(6).clip(clip, swing(clip) - 3, swing(clip) + 1).cam(on(0).ang(140, 120).dist(3, 3.6).high(0.3, 0.6).lens(0.85, 0.95));
      cue(1, "ichi_ultimate", 0.9);
      cut(12).clip(clip, swing(clip) + 1, tail(clip)).lines(0.7).cam(on(0.55).ang(66, 98).dist(9, 11).high(1.4, 3.2).lens(1.15, 1.25));
      ev(0, Kind.WAVE, crater, aim, 11, null);
      ev(0, Kind.WHITE, 0.5);
      ev(0, Kind.RUMBLE, 1.5, 12);
      cue(0, "cine_sonic", 0.7);
      cut(7).pose(Pose.HURT).cam(on(1).ang(86, 82).dist(3.4, 3).high(0.2, 0.2).lens(0.82, 0.76));
      ev(0, Kind.INVERT, 1, 6);
      hit(0, 0.12);
      if (aim.at == S) {
         cut(9).v(pt(S), pt(G), Ease.IN, 0).pose(Pose.FALL, 1.2).drill().lines(1).cam(on(1).ang(30, 26).dist(8, 7).high(0.8, 0.9).lens(1.1, 1.35).await());
         cue(0, "cine_sonic", 0.9);
      }
      finale(crater, "c_still", 20, 24);
   }

   private void crossWave(double crater) { wave("slash2", crater); }

   /** everything goes black first */
   private void dark() {
      Pt v = now.victim.b;
      cut(26).a(pt(S, -6, 1.2, 0)).v(v).clip("c_still", 0, 22).pose(Pose.HURT).cam(on(0).ang(182, 176).dist(2.6, 1.7).high(0.5, 0.45).lens(0.78, 0.66).look(1.55));
      ev(0, Kind.VANISH, 1);
      ev(0, Kind.DOME, 1.6, 84);
      cue(0, "aizen_field", 0.7);
   }

   /** a sheathing sword, and then the horizon falls apart */
   private void lastCut(double crater) {
      Pt v = now.victim.b;
      boolean sky = v.at == S;
      if (sky) {
         cut(9).v(pt(S), pt(G), Ease.IN, 0).pose(Pose.FALL, 1.2).drill().lines(1).cam(on(1).ang(30, 26).dist(8, 7).high(0.8, 0.9).lens(1.1, 1.3).await());
         cue(0, "cine_sonic", 0.9);
         cut(12).v(pt(G), pt(G, 0, -0.6, 0), Ease.SNAP, 0).a(pt(G, -7, 0, 0)).clip("c_still", 0, 10).pose(Pose.SLUMP).cam(on(1).ang(130, 120).dist(8, 7).high(1, 2).lens(1.1, 1.0));
         boom(0, 3.6, pt(G));
         ev(0, Kind.RUMBLE, 1.4, 12);
         cue(0, "cine_boom", 1.0);
      }
      int at = sky ? G : v.at;
      cut(24).a(pt(at, -7, 0, 0)).clip("c_charge", 0, 22).pose(Pose.SLUMP).cam(on(0).ang(150, 176).dist(3.0, 1.7).high(0.2, 0.3).lens(0.85, 0.66).look(1.3));
      ev(0, Kind.VANISH, 0.8);
      ev(0, Kind.DOME, 1.4, 66);
      ev(0, Kind.AURA, 1.5, 24);
      cue(0, "cine_riser", 0.8);
      cut(4).a(pt(at, -7, 0, 0), pt(at, 7, 0, 0), Ease.SNAP, 0).clip("slash1", 2, 6).pose(Pose.STAND).lines(1).cam(on(0.5).ang(90, 90).dist(9, 9).high(0.8, 0.8).lens(1.0, 1.0));
      ev(0, Kind.VANISH, 1.4);
      ev(1, Kind.SLASH, 7, 1);
      cue(0, "cine_vanish", 0.7);
      cue(1, "aizen_unsheathe", 0.7);
      cut(26).clip("c_sheathe", 0, 26).away().pose(Pose.STAND).cam(on(0).ang(4, -10).dist(2.6, 3.5).high(0.35, 0.5).lens(0.8, 0.72).look(1.4));
      cue(18, "aizen_unsheathe", 1.3);
      ev(22, Kind.INVERT, 1, 4);
      ev(22, Kind.SLASH, 6, 18);
      hit(22, 0.12);
      cue(22, "aizen_cut", 0.55);
      if (at != G) {
         // the last blast is always at G: carry him there with it
         cut(8).v(pt(at), pt(G), Ease.LINEAR, 1.4).pose(Pose.TUMBLE, 1.4).drill().away().clip("c_still", 14, 20).cam(on(1).ang(70, 100).dist(6, 7).high(0.8, 1.4).lens(1.15, 1.2));
         cue(0, "cine_sonic", 1.0);
      }
      finale(crater, "c_still", 20, 24);
      now.away();
   }

   /** the sky opens */
   private void beam(String clip, double crater, boolean huge) {
      boolean cero = clip.equals("cero");
      cut(huge ? 38 : 30).a(pt(S, -3, 2, 0), pt(S, -3, 2.6, 0), Ease.OUT, 0).clip(cero ? "c_cannon" : "c_raise", 0, huge ? 26 : 22).cam(on(0).ang(148, 196).dist(4.6, 2.4).high(-0.8, 0.25).lens(1.08, 0.76).look(1.5));
      settle();
      ev(0, Kind.VANISH, 1.2);
      ev(0, Kind.DOME, huge ? 1.4 : 0.9, huge ? 78 : 62);
      ev(0, Kind.AURA, huge ? 2.4 : 1.7, huge ? 44 : 34);
      ev(0, Kind.RUMBLE, 0.7, huge ? 38 : 30);
      for (int i = 0; i < 3; i++) ev(6 + i * 9, Kind.BOLT, 1, pt(S, -3, 3.5, 0), 8, null);
      cue(0, "cine_riser", huge ? 0.75 : 0.9);
      cue(2, cero ? "ichi_cero" : "aizen_ray", 0.8);
      cut(8).clip("c_cannon", 26, 28).cam(on(1).ang(16, 14).dist(5.4, 5.0).high(0.3, 0.3).lens(1.2, 1.1));
      ev(0, Kind.WHITE, 0.7);
      ev(0, Kind.BEAM, huge ? 2.6 : 1.7, pt(G), huge ? 34 : 26, null);
      ev(0, Kind.RUMBLE, 1.8, huge ? 34 : 26);
      cue(0, "cine_boom", 0.9);
      cue(0, "cine_rumble", 0.8);
      hit(4, 0.08);
      cut(huge ? 22 : 15).clip("c_cannon", 28, 30).cam(on(0.55).ang(70, 104).dist(17, 21).high(1, 3).lens(1.2, 1.28));
      for (int i = 0; i < 4; i++) {
         hit(i * 4, 0.03);
         ev(i * 4, Kind.SHOCK, 5 + i, pt(G, 0, 0.6, 0), 0, null);
      }
      cut(5).clip("c_cannon", 30, 31).cam(on(0).ang(176, 178).dist(1.8, 1.6).high(0.3, 0.3).lens(0.74, 0.68).look(1.55));
      ev(1, Kind.INVERT, 1, 4);
      finale(crater, "c_hover", 0, 20);
   }

   /** Kurohitsugi: a box with the night inside */
   private void coffin(double crater) {
      Pt v = now.victim.b;
      if (v.at == S) {
         cut(9).v(pt(S), pt(G, 0, 0.4, 0), Ease.IN, 0).pose(Pose.FALL, 1.0).lines(1).drill().cam(on(1).ang(30, 26).dist(8, 7).high(0.8, 0.9).lens(1.1, 1.3).await());
         cue(0, "cine_sonic", 0.9);
      }
      cut(22).a(pt(G, -8, 0, 0)).v(pt(G, 0, 0.4, 0), pt(G, 0, 1.6, 0), Ease.IO, 0).clip("c_raise", 0, 20).pose(Pose.HELD).cam(on(0).ang(172, 190).dist(3.4, 2.1).high(0.3, 0.5).lens(0.88, 0.72).look(1.55));
      ev(0, Kind.VANISH, 0.8);
      ev(0, Kind.DOME, 1.2, 100);
      ev(0, Kind.AURA, 1.6, 60);
      cue(0, "aizen_field", 0.8);
      cue(4, "cine_riser", 0.7);
      cut(40).v(pt(G, 0, 1.6, 0)).clip("c_raise", 20, 22).pose(Pose.HELD).cam(on(1).ang(-40, 70).dist(11, 13).high(0.4, 4.2).lens(1.1, 0.95).look(2.2));
      ev(0, Kind.COFFIN, 1, pt(G), 62, null);
      ev(0, Kind.RUMBLE, 0.9, 40);
      cue(0, "aizen_coffin", 0.85);
      for (int i = 0; i < 6; i++) {
         hit(16 + i * 4, 0.025);
         ev(16 + i * 4, Kind.RODS, i, pt(G, 0, 1.6, 0), 40 - i * 4, null);
         cue(16 + i * 4, "aizen_pierce", 0.8 + i * 0.06);
      }
      cut(16).clip("c_fist", 0, 14).cam(on(0).ang(184, 178).dist(2.1, 1.5).high(0.4, 0.4).lens(0.74, 0.64).look(1.55));
      cue(10, "aizen_collapse", 0.8);
      ev(12, Kind.INVERT, 1, 5);
      hit(12, 0.1);
      now.a(pt(G, -8, 0, 0));
      finale(crater, "c_still", 20, 24);
   }

   /** Goryutenmetsu: the road gets up and bites */
   private void dragons(double crater) {
      cut(9).v(now.victim.b, pt(G, 0, 1.2, 0), Ease.IN, 0).pose(Pose.FALL, 1.0).lines(1).drill().cam(on(1).ang(30, 26).dist(9, 8).high(0.8, 0.9).lens(1.1, 1.3).await());
      cue(0, "cine_sonic", 0.9);
      cut(26).a(pt(G, -10, 0, 0)).v(pt(G, 0, 1.2, 0)).clip("c_slam_ground", 0, 24).pose(Pose.HELD).cam(on(0).ang(150, 186).dist(4.6, 2.6).high(0.1, 0.4).lens(1.0, 0.8).look(1.2));
      ev(0, Kind.VANISH, 1);
      ev(0, Kind.DOME, 1.4, 104);
      ev(0, Kind.AURA, 2.4, 80);
      ev(14, Kind.BOOM, 3.6, pt(G, -10, 0, 0), 2, null);
      ev(14, Kind.RUMBLE, 1.6, 60);
      cue(0, "cine_riser", 0.7);
      cue(14, "cine_boom", 0.7);
      cue(14, "aizen_dragons", 0.8);
      cut(34).cam(on(1).ang(120, 40).dist(15, 18).high(2, 6).lens(1.2, 1.05).look(3));
      ev(0, Kind.DRAGONS, 1, pt(G), 34, null);
      cue(4, "cine_rumble", 0.7);
      for (int i = 0; i < 5; i++) hit(8 + i * 5, 0.03);
      cut(6).cam(on(1).ang(90, 88).dist(4, 3.6).high(0.4, 0.4).lens(0.8, 0.74));
      ev(0, Kind.INVERT, 1, 6);
      hit(0, 0.1);
      finale(crater, "c_still", 20, 24);
   }

   /** the last explosion: wide, long, and nothing left standing */
   private void finale(double crater, String clip, double a, double b) {
      Pt act = now.actor.b;
      cut(34).a(act).v(pt(G, 0, -1.8, 0)).clip(clip, a, b).pose(Pose.LIE).cam(on(1).ang(48, 80).dist(15 + crater, 19 + crater).high(3.2, 7.5).lens(1.2, 1.08));
      ev(0, Kind.WHITE, 1);
      ev(0, Kind.FINAL, crater, pt(G), 0, null);
      ev(0, Kind.PILLAR, 1.6 + crater * 0.12, pt(G), 40, null);
      ev(0, Kind.RUMBLE, 2.6, 34);
      ev(3, Kind.SHOCK, 9 + crater, pt(G, 0, 1, 0), 0, null);
      ev(7, Kind.SHOCK, 13 + crater, pt(G, 0, 0.6, 0), 0, null);
      cue(0, "cine_boom", 0.55);
      cue(2, "cine_rumble", 0.7);
      cue(1, Finale.has(form) ? Finale.get(form).crash() : "crash", 0.85);
   }

   /** smoke, a back, and silence */
   private void farewell() {
      cut(40).a(pt(G, -8.2, 0, 0), pt(G, -9.4, 0, 0), Ease.LINEAR, 0).clip("c_walk", 0, 40).away().pose(Pose.LIE).cam(on(0).ang(188, 172).dist(3.1, 4.2).high(0.15, 0.4).lens(0.86, 0.94).look(1.45));
      ev(0, Kind.RUMBLE, 0.35, 20);
      for (Cut c : cuts) if (c.len < 1) throw new IllegalStateException("empty cut in " + form);
   }

   // ------------------------------------------------------------------ the short ones, inside an ordinary fight
   private void pursuit() {
      switch (variant) {
         case 1 -> {
            // he is waiting where you were going to land
            cut(6).v(pt(V), pt(V, 3.5, 1.2, 0), Ease.LINEAR, 0).a(pt(P)).pose(Pose.FLY).hide().clip("c_hover", 0, 6).cam(on(1).ang(150, 128).dist(4.6, 4.6).high(0.8, 0.8).lens(1.15, 1.1).flow());
            ev(0, Kind.VANISH, 1.1);
            cue(0, "cine_vanish", 1.0);
            cut(5).a(pt(V, 5.0, 0.9, 0)).clip("c_uppercut", 3, 7).pose(Pose.HURT).cam(on(0.5).ang(96, 88).dist(3.4, 3.0).high(0.2, 0.2).lens(0.92, 0.85));
            strike(1, 1.25);
            cut(9).v(pt(V, 3.5, 1.2, 0), pt(V, 4, 7, 0), Ease.OUT, 0).clip("c_uppercut", 7, 14).pose(Pose.TUMBLE, 1.5).lines(0.8).cam(on(0.7).ang(80, 60).dist(6.2, 7.5).high(-1.2, -2.6).lens(1.1, 1.2));
            hammer(pt(V, 4, 7, 0));
         }
         case 2 -> {
            // through the dirt
            cut(6).v(pt(V), pt(V, 2.5, 0.4, 0), Ease.LINEAR, 0).a(pt(P)).pose(Pose.FLY).hide().clip("c_hover", 0, 6).cam(on(1).ang(146, 126).dist(4.6, 4.2).high(0.7, 0.6).lens(1.12, 1.05).flow());
            ev(0, Kind.VANISH, 1.1);
            cue(0, "cine_vanish", 1.0);
            cut(5).a(pt(V, 1.5, 0.2, 0)).clip("c_drag", 0, 6).pose(Pose.HELD).cam(on(0.5).ang(96, 88).dist(3, 2.6).high(0.1, 0.1).lens(0.9, 0.82));
            strike(1, 1.0);
            cut(17).a(pt(V, 1.5, -0.3, 0), pt(W, -1, -0.3, 0), Ease.IO, 0).v(pt(V, 2.5, -0.7, 0), pt(W, 0, -0.7, 0), Ease.IO, 0).clip("c_drag", 6, 18).pose(Pose.LIE).tilt(10).drill().lines(1).cam(on(0.7).ang(130, 50).dist(4.6, 5.8).high(0, 1).lens(1.15, 1.25));
            ev(0, Kind.RUMBLE, 1, 17);
            cue(0, "cine_rumble", 1.1);
            for (int i = 0; i < 4; i++) ev(i * 4, Kind.SPARKS, 1);
            cut(15).v(pt(W, 0, -0.7, 0), pt(W, 1.6, -0.6, 0), Ease.OUT, 0.8).clip("c_throw", 4, 14).pose(Pose.TUMBLE, 0.5).cam(on(1).ang(60, 72).dist(7, 8).high(1, 2.2).lens(1.1, 1.0));
            crash(pt(W), 3.8);
         }
         default -> {
            // above you; a hand on your throat; the ground
            cut(6).v(pt(V), pt(V, 3, 1.6, 0), Ease.LINEAR, 0).a(pt(P)).pose(Pose.FLY).hide().clip("c_hover", 0, 6).cam(on(1).ang(150, 126).dist(4.8, 4.8).high(1.0, 0.6).lens(1.15, 1.08).flow());
            ev(0, Kind.VANISH, 1.1);
            cue(0, "cine_vanish", 1.0);
            cut(7).a(pt(V, 2.6, 5.2, 0), pt(V, 2.3, 2.9, 0), Ease.IN, 0).v(pt(V, 3, 1.6, 0), pt(V, 3.2, 2.9, 0), Ease.OUT, 0).clip("c_hover", 0, 7).pose(Pose.RISE).cam(on(0.3).ang(196, 184).dist(4.4, 3.6).high(2.6, 1.8).lens(1.0, 0.92));
            ev(0, Kind.VANISH, 1.1);
            cut(9).a(pt(V, 2.3, 2.9, 0)).v(pt(V, 3.2, 2.95, 0)).clip("c_grab", 0, 14).pose(Pose.HELD).cam(on(0.5).ang(104, 60).dist(3.1, 2.8).high(0.2, 0.3).lens(0.88, 0.82).look(1.2));
            ev(1, Kind.SHOCK, 1.5, null, 0, null);
            cue(1, "hook", 0.85);
            cut(10).vOrbit(pt(V, 2.3, 3.0, 0), 1.6, 2).clip("c_spin", 0, 17).pose(Pose.FLY).lines(0.5).cam(on(0).ang(70, 96).dist(5, 5.6).high(1.2, 1.8).lens(1.0, 1.12).roll(0, 9));
            cue(0, "cyclone", 1.2);
            cut(3).v(pt(V, 3.4, 2.9, 0)).clip("c_throw", 4, 6).cam(on(0.3).ang(146, 142).dist(2.8, 2.6).high(0.5, 0.5).lens(0.88, 0.84));
            strike(0, 1.2);
            cut(8).v(pt(V, 3.4, 2.9, 0), pt(W), Ease.LINEAR, 0).clip("c_throw", 6, 14).pose(Pose.FALL, 1.3).drill().lines(1).cam(on(1).ang(70, 108).dist(6, 7).high(1, 1.6).lens(1.18, 1.28));
            cue(0, "cine_sonic", 1.0);
            cut(16).v(pt(W), pt(W, 1.2, -1.0, 0), Ease.SNAP, 0).pose(Pose.LIE).clip("c_hover", 0, 16).cam(on(1).ang(140, 122).dist(9, 8).high(1.4, 3.4).lens(1.12, 1.0));
            crash(pt(W), 4.2);
         }
      }
      // he touches down in front of the hole
      cut(12).a(pt(W, -4.6, 3.0, 0), pt(W, -4.2, 0, 0), Ease.IN, 0).clip("c_land", 0, 12).pose(Pose.LIE).cam(on(0.15).ang(200, 182).dist(5.6, 4.4).high(1.0, 1.5).lens(1.0, 1.0));
      ev(0, Kind.VANISH, 0.8);
      events.sort(java.util.Comparator.comparingInt(Ev::t));
   }

   private void strike(int dt, double power) {
      hit(dt, 0.3);
      ev(dt, Kind.INVERT, 0.9, 3);
      ev(dt, Kind.SHOCK, 2.4 * power, null, 2, null);
      ev(dt, Kind.SPARKS, 1.2);
      ev(dt, Kind.RUMBLE, power, 6);
      cue(dt, "cine_boom", 1.25);
   }

   private void crash(Pt at, double r) {
      hit(0, 0.45);
      ev(0, Kind.WHITE, 0.5);
      boom(0, r, at);
      ev(0, Kind.RUMBLE, 1.7, 16);
      cue(0, "cine_boom", 0.85);
   }

   private void hammer(Pt high) {
      cut(8).a(new Pt(high.at, high.f - 0.7, high.u + 3, 0), new Pt(high.at, high.f - 0.7, high.u + 1.2, 0), Ease.IN, 0).v(high).clip("c_hammer", 0, 8).pose(Pose.RISE).cam(on(0.3).ang(190, 178).dist(4.2, 3.4).high(1.8, 1.2).lens(0.95, 0.86));
      ev(0, Kind.VANISH, 1.1);
      cue(0, "cine_vanish", 0.85);
      cut(3).clip("c_hammer", 9, 10).pose(Pose.HURT).cam(on(0.6).ang(92, 90).dist(2.9, 2.7).high(0.4, 0.4).lens(0.88, 0.84).roll(-9, -10));
      strike(0, 1.4);
      cut(7).v(high, pt(W), Ease.IN, 0).clip("c_hammer", 10, 16).pose(Pose.FALL, 1.0).drill().lines(1).cam(on(1).ang(40, 34).dist(7.5, 6.5).high(0.9, 0.9).lens(1.15, 1.3).await());
      cue(0, "cine_sonic", 0.95);
      cut(16).v(pt(W), pt(W, 0.6, -1.0, 0), Ease.SNAP, 0).clip("c_hover", 0, 16).pose(Pose.LIE).cam(on(1).ang(130, 114).dist(9, 8).high(1.4, 3.6).lens(1.12, 1.0));
      crash(pt(W), 4.2);
   }

   /** the frame of a clip in which it lands */
   private static float swing(String clip) {
      return switch (clip) {
         case "slash1", "slash2" -> 4;
         case "slash3" -> 7;
         case "slash4" -> 5;
         case "slash5" -> 9;
         case "smash" -> 13;
         case "lunge" -> 6;
         case "dash" -> 5;
         case "c_uppercut" -> 7;
         case "c_haymaker" -> 6;
         case "c_raise" -> 8;
         default -> 6;
      };
   }

   private static float tail(String clip) {
      return switch (clip) {
         case "slash1", "slash2" -> 9;
         case "slash3" -> 13;
         case "slash4" -> 11;
         case "slash5" -> 17;
         case "smash" -> 21;
         case "lunge", "dash" -> 13;
         case "c_raise" -> 20;
         default -> 14;
      };
   }
}
