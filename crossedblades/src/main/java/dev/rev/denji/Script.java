package dev.rev.denji;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The choreography of a cinematic. It is a pure function of (kind, form, variant): the server and every client build
 * the same script from the same three numbers and play it from the same anchors, so nothing has to be streamed.
 */
class Script {
   /** anchors: where the attacker stood, where the victim stood, first crash, the sky, the last crash */
   static final int P = 0, V = 1, W = 2, S = 3, G = 4;
   static final int FINISHER = 0, PURSUIT = 1, CLINCH = 2;

   /** the tick of the blow that decides everything, and how long before it the other one can still answer */
   private int fatal = -1;

   synchronized int fatal() {
      if (fatal < 0) {
         int hit = 0, end = 0;
         for (Ev e : events) {
            if (e.kind == Kind.HIT) hit = Math.max(hit, e.t);
            if (e.kind == Kind.FINAL || e.kind == Kind.END) end = Math.max(end, e.t);
         }
         fatal = end > 0 ? end : hit;
      }
      return fatal;
   }

   int opening() { return Math.max(3, fatal() - (kind == FINISHER ? 15 : 11)); }

   enum Ease { LINEAR, IN, OUT, IO, SNAP }

   /** how the victim's body is carried */
   enum Pose { STAND, HURT, FLY, TUMBLE, HELD, FALL, LIE, SLUMP, RISE, KNEEL }

   enum Kind {
      HIT, BOOM, SHOCK, VANISH, INVERT, WHITE, TITLE, AURA, SLASH, BOLT, BEAM, WAVE, PILLAR, DOME, CLONES, COFFIN, RODS, DRAGONS, SOUND, RUMBLE, SPARKS, FINAL, END, ART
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
      boolean drill, hidden, bare;
      /** how far he looks away from the other one, in degrees */
      float turn;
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
      Cut away() { return turn(180); }
      Cut turn(double deg) { turn = (float)deg; return this; }
      /** the sword is not in his hand */
      Cut bare() { bare = true; return this; }
      Cut aOrbit(Pt centre, double radius, double turns, Ease e) { actor = new Path(centre, centre, e, 0, radius, turns); return this; }
      Cut cam(Cam c) { cam = c; return this; }
   }

   final int form, kind, variant;
   final List<Cut> cuts = new ArrayList<>();
   final List<Ev> events = new ArrayList<>();
   int length;
   Cut now;

   Script(int kind, int form, int variant) {
      this.kind = kind;
      this.form = form;
      this.variant = variant;
   }

   static Pt pt(int at, double f, double u, double s) { return new Pt(at, f, u, s); }
   static Pt pt(int at) { return new Pt(at, 0, 0, 0); }

   // ------------------------------------------------------------------ building
   Cut cut(int len) {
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

   Script ev(int dt, Kind k, double power, Pt at, int arg, String cue) {
      events.add(new Ev(now.start + dt, k, (float)power, at, arg, cue));
      return this;
   }

   Script ev(int dt, Kind k, double power) { return ev(dt, k, power, null, 0, null); }
   Script ev(int dt, Kind k, double power, int arg) { return ev(dt, k, power, null, arg, null); }
   Script boom(int dt, double r, Pt at) { return ev(dt, Kind.BOOM, r, at, 0, null); }
   Script hit(int dt, double share) { return ev(dt, Kind.HIT, share); }
   Script cue(int dt, String s, double pitch) { return ev(dt, Kind.SOUND, pitch, null, 0, s); }

   Script art(int dt, String name, double power, Pt at, int life) { return ev(dt, Kind.ART, power, at, life, name); }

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

   static float age(Cut c, float t) {
      float a = Mth.lerp((float)phase(c, t), c.from, c.to);
      Integer round = STRIDES.get(c.clip);
      return round == null ? a : a % round;
   }

   /** clips that run on: their lengths in ticks */
   private static final java.util.Map<String, Integer> STRIDES = java.util.Map.of("c_1_run", 20, "c_2_sawrun", 20, "c_3_gallop", 20, "c_12_run", 20, "c_13_drag", 20, "c_14_blur", 10, "c_15_faceplant", 20, "c_22_carry", 20);

   // ------------------------------------------------------------------ the scripts
   private static Script[] cache = new Script[0];

   static synchronized Script of(int kind, int form, int variant) {
      int key = (kind * 64 + form) * 4 + (variant & 3);
      if (key >= cache.length) cache = java.util.Arrays.copyOf(cache, key + 64);
      if (cache[key] == null) {
         cache[key] = new Scenes(kind, form, variant & 3);
      }
      return cache[key];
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

   /** the frame of a clip in which it lands */
   static float swing(String clip) {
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

   static float tail(String clip) {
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
