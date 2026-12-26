package dev.rev.denji;

import java.util.Comparator;

/**
 * One film for every form, and nothing shared between them but the camera's grammar. What a fighter cannot do in his own story he
 * does not do here either: Denji has feet, a cord and a chain; Kurosaki has his legs; only those who can step through the air, do.
 */
final class Scenes extends Script {
   /** forms that never leave the ground except by jumping, and never vanish */
   static boolean grounded(int form) { return form <= 3 || form == 11 || form == 12 || form == 13; }

   /** his legs, a badge or a spell: these do their work without the sword */
   private static boolean emptyHanded(int form) { return form == 11 || form == 19 || form >= 43 && form <= 46; }

   Scenes(int kind, int form, int variant) {
      super(kind, form, variant);
      if (kind == PURSUIT) chase();
      else if (kind == CLINCH) clinch();
      else film();
      if (kind == FINISHER) live();
      if (emptyHanded(form)) for (Cut c : cuts) c.bare = true;
      events.sort(Comparator.comparingInt(Ev::t));
      for (Cut c : cuts) if (c.len < 1) throw new IllegalStateException("empty cut in " + form);
   }

   private void film() {
      if (Luffy.is(form)) { GrandLine.score(this); return; }
      switch (form) {
         case 2 -> hybrid();
         case 3 -> devil();
         case 11 -> brawler();
         case 12 -> substitute();
         case 13 -> shikai();
         case 14 -> bankai();
         case 15 -> mask();
         case 16 -> vasto();
         case 17 -> dangai();
         case 18 -> mugetsu();
         case 19 -> badge();
         case 20 -> stitch();
         case 21 -> crossed();
         case 22 -> horn();
         case 23 -> fate();
         case 24 -> blackSun();
         case 31 -> cage();
         case 32 -> hall();
         case 33 -> crownfall();
         case 41 -> illusion();
         case 42 -> betrayal();
         case 43 -> coffin();
         case 44 -> kido();
         case 45 -> chrysalis();
         case 46 -> thunder();
         case 47 -> wings();
         case 48 -> monster();
         case 49 -> muken();
         case 60 -> horizon();
         case 61 -> mountain();
         case 62 -> shadows();
         case 70, 71, 72, 73, 74, 75, 76, 77, 78, 79, 81, 82 -> hunter();
         default -> street();
      }
      VoiceMix.score(this);
   }

   // ------------------------------------------------------------------ shorthand
   private static Cam c(double mix, double a0, double a1, double d0, double d1, double h0, double h1, double f0, double f1) {
      return on(mix).ang(a0, a1).dist(d0, d1).high(h0, h1).lens(f0, f1);
   }
   private static Pt v(double f, double u, double s) { return pt(V, f, u, s); }
   private static Pt v(double f) { return pt(V, f, 0, 0); }
   private static Pt w(double f) { return pt(W, f, 0, 0); }
   private static final Ease L = Ease.LINEAR, IN = Ease.IN, OUT = Ease.OUT, IO = Ease.IO, SNAP = Ease.SNAP;

   /** the actor goes on from where he is */
   private Cut go(int len, Pt to, Ease e, double arc) { Cut c = cut(len); return c.a(c.actor.b(), to, e, arc); }
   private void title() { ev(0, Kind.TITLE, 1); }
   private void rumble(int t, double p, int len) { ev(t, Kind.RUMBLE, p, len); }
   private void flip(int t, int len) { ev(t, Kind.INVERT, 1, len); }
   /** a hit that is felt */
   private void slam(int t, double share, double power) {
      hit(t, share);
      ev(t, Kind.SHOCK, 1.6 + power, null, 2, null);
      ev(t, Kind.SPARKS, power);
      rumble(t, power, 7);
   }
   /** the end of somebody: everything the form has, in one place */
   private void burst(double r, Pt at) {
      ev(0, Kind.WHITE, 1);
      ev(0, Kind.FINAL, r, at, 0, null);
      ev(0, Kind.PILLAR, 1.4 + r * 0.12, at, 34, null);
      rumble(0, 2.5, 34);
      ev(4, Kind.SHOCK, 10 + r, pt(at.at(), at.f(), at.u() + 0.8, at.s()), 0, null);
      cue(0, "cine_boom", 0.55);
      cue(2, "cine_rumble", 0.7);
      cue(1, Finale.has(form) ? Finale.get(form).crash() : "crash", 0.85);
   }

   // ================================================================== DENJI
   /** 1: no saws, no manners */
   private void street() {
      cut(30).a(pt(P), v(-1.5), L, 0).clip("c_1_slouch", 0, 30).pose(Pose.STAND).cam(c(0, 24, -20, 2.3, 2.0, 0.0, 0.25, 0.85, 0.8).look(1.35));
      title();
      cut(7).clip("c_1_groin", 0, 6).pose(Pose.STAND).cam(c(0.5, 88, 84, 3.4, 3.0, -0.5, -0.6, 0.95, 0.9).look(0.9));
      go(17, v(-1.4), L, 0).clip("c_1_groin", 7, 16).v(v(0), v(0.1, 0.35, 0), SNAP, 0).pose(Pose.SLUMP).cam(c(0.6, 80, 66, 2.1, 1.9, -0.55, -0.3, 0.76, 0.7).look(0.85).roll(-5, -8));
      slam(0, 0.12, 0.8);
      flip(0, 5);
      cue(0, "ichi_hit", 0.7);
      go(8, v(-0.75), L, 0).v(v(0.1, 0.35, 0), v(0), IN, 0).clip("c_1_headbutt", 0, 7).pose(Pose.SLUMP).cam(c(0.5, 100, 92, 2.8, 2.4, 0.2, 0.2, 0.9, 0.85).look(1.4));
      cut(12).v(v(0), v(1.1), OUT, 0).clip("c_1_headbutt", 8, 20).pose(Pose.HURT).cam(c(0.5, 60, 52, 2.4, 2.8, 0.3, 0.3, 0.8, 0.86).look(1.5).roll(7, 3));
      slam(1, 0.1, 0.9);
      cue(1, "impact_heavy", 1.1);
      go(28, v(1.7), L, 0).v(v(1.1), v(2.9), L, 0).clip("c_1_brawl", 0, 28).pose(Pose.HURT).lines(0.4).cam(c(0.5, 118, 38, 3.1, 2.5, 0.2, 0.4, 0.95, 0.84).look(1.3));
      for (int i = 0; i < 9; i++) { hit(3 + i * 3, 0.025); ev(3 + i * 3, Kind.SPARKS, 0.5); rumble(3 + i * 3, 0.45, 3); cue(3 + i * 3, "ichi_hit", 0.85 + 0.03 * i); }
      cut(5).clip("c_haymaker", 0, 5).pose(Pose.SLUMP).cam(c(0.4, 150, 142, 2.6, 2.4, 0.3, 0.3, 0.85, 0.8));
      cut(15).v(v(2.9), v(10), OUT, 1.5).clip("c_haymaker", 6, 14).pose(Pose.TUMBLE, 1).cam(c(0.6, 70, 96, 5, 7, 0.4, 0.8, 1.05, 1.12));
      slam(0, 0.14, 1.3);
      cue(0, "impact_heavy", 0.8);
      // he does not wait for him to get up: a run-up and both feet
      go(17, v(6.4), IN, 0).clip("c_1_run", 0, 20).pose(Pose.SLUMP).lines(0.7).cam(c(0.1, 24, 12, 5.2, 3.2, -0.5, -0.3, 1.15, 1.0).look(1.1));
      cue(0, "dash", 0.9);
      go(9, v(9.1, 0.5, 0), L, 1.0).clip("c_1_dropkick", 0, 9).pose(Pose.HURT).cam(c(0.5, 94, 88, 4.4, 3.4, -0.4, -0.2, 1.0, 0.9).look(1.0));
      cue(0, "v5_d_taunt", 1.0);
      cut(4).clip("c_1_dropkick", 9, 11).pose(Pose.HURT).cam(c(0.6, 88, 86, 2.6, 2.4, -0.2, -0.2, 0.8, 0.76).look(1.0).roll(-6, -8));
      slam(0, 0.16, 1.6);
      flip(0, 4);
      cue(0, "cine_boom", 1.2);
      go(18, v(9.3), IN, 0).v(v(10), w(0), OUT, 1.6).clip("c_1_dropkick", 11, 20).pose(Pose.TUMBLE, 2).drill().lines(0.6).cam(c(1, 150, 120, 6, 7.5, 0.6, 1.4, 1.1, 1.15));
      cut(8).v(w(0), w(0.4, -0.3), OUT, 0).clip("c_1_run", 0, 2).pose(Pose.LIE).cam(c(1, 120, 112, 6, 5.4, 0.8, 0.9, 1, 0.95));
      boom(0, 2.6, w(0));
      rumble(0, 1, 9);
      cue(0, "crash", 1.0);
      cut(7).clip("c_1_chop", 0, 6).pose(Pose.SLUMP).cam(c(0.1, 20, 8, 3.0, 2.4, 0.0, 0.1, 0.9, 0.8).look(1.4));
      cut(9).clip("c_1_chop", 7, 14).pose(Pose.LIE).cam(c(0.7, 84, 96, 4.6, 3.6, 0.2, 0.3, 1.0, 0.92));
      art(0, "axethrow", 1, null, 30);
      slam(4, 0.08, 1);
      art(4, "blood", 1.8, null, 1);
      cue(0, "slash1", 0.8);
      go(13, w(-2.2), IN, 0).clip("c_1_run", 0, 14).pose(Pose.LIE).cam(c(0.2, 8, -10, 4.4, 3, -0.3, 0.0, 1.05, 0.95));
      // Pochita, held like what he is
      go(9, w(-1.25), OUT, 0).clip("c_1_saw", 0, 8).pose(Pose.KNEEL).cam(c(0.2, 30, 40, 3.0, 2.5, -0.2, 0.0, 0.92, 0.82).look(1.2));
      cue(0, "motor", 1.3);
      cut(22).clip("c_1_saw", 9, 26).pose(Pose.KNEEL).cam(c(0.6, 76, 40, 2.7, 3.2, 0.1, 0.5, 0.84, 0.92).look(1.0));
      art(0, "fountain", 0.4, null, 20);
      cue(0, "rip", 1.2);
      rumble(0, 0.9, 20);
      for (int i = 0; i < 5; i++) { hit(2 + i * 4, 0.02); ev(2 + i * 4, Kind.SPARKS, 1.2); }
      cut(4).clip("c_1_saw", 24, 26).pose(Pose.LIE);
      flip(0, 4);
      ev(0, Kind.END, 1);
      boom(0, 1.9, w(0.4));
      rumble(0, 1.6, 14);
      cue(0, "cine_boom", 1.0);
      go(44, w(-0.9), OUT, 0.4).clip("c_1_squat", 0, 40).pose(Pose.LIE).cam(c(0, 26, 4, 3.4, 2.1, 0.3, 0.1, 0.95, 0.76).look(0.8));
   }

   private static Pt w(double f, double u) { return pt(W, f, u, 0); }

   /** 2: pull the cord, throw the chain, and put the head in last */
   private void hybrid() {
      cut(15).clip("c_2_cord", 0, 14).pose(Pose.STAND).cam(c(0, 20, 4, 2.0, 1.35, 0.1, 0.1, 0.8, 0.66).look(1.45));
      title();
      cue(2, "rip", 1.0);
      cut(17).clip("c_2_cord", 14, 28).pose(Pose.STAND).cam(c(0, -14, -40, 2.2, 4.6, -0.5, 0.2, 1.0, 1.1).look(1.35).roll(6, 0));
      art(0, "blood", 2.2, pt(P, 0.2, 1.7, 0), 1);
      art(0, "smoke", 1.6, null, 40);
      boom(0, 1.8, pt(P));
      rumble(0, 1.3, 16);
      cue(0, "motor", 0.9);
      cue(0, "v5_d_wake", 1.0);
      // dragging both blades through the dirt, round and in
      go(12, v(-3, 0, 3.4), IO, 0).clip("c_2_sawrun", 0, 12).pose(Pose.STAND).lines(0.7).cam(c(0.1, 160, 120, 4, 3.4, -0.4, -0.5, 1.1, 1.05).look(0.8));
      art(0, "grind", 1.4, null, 22);
      cue(0, "dash", 0.8);
      go(10, v(-1.3), IN, 0).clip("c_2_sawrun", 12, 22).pose(Pose.STAND).lines(0.9).cam(c(0.3, 60, 80, 4.4, 3.2, -0.5, 0.1, 1.15, 0.95).look(0.9));
      String[] s = {"slash1", "slash2", "slash3"};
      for (int i = 0; i < 3; i++) {
         cut(i == 2 ? 9 : 6).clip(s[i], swing(s[i]) - 2, swing(s[i]) + (i == 2 ? 5 : 3)).pose(Pose.HURT).cam(c(0.55, 70 + i * 30, 60 + i * 30, 2.9, 2.6, 0.2, 0.3, 0.94, 0.88).roll(i % 2 == 0 ? 8 : -8, 0));
         slam(2, 0.05, 0.7);
         art(2, "blood", 1.2, null, 1);
         ev(2, Kind.SLASH, 1.3, 1);
         cue(0, "slash" + (i + 1), 1.0);
      }
      cut(13).v(v(0), v(8.5), OUT, 1.4).clip("c_1_groin", 7, 14).pose(Pose.TUMBLE, 1).cam(c(0.6, 60, 90, 5, 6.4, 0.3, 0.8, 1.05, 1.1));
      slam(0, 0.06, 1.1);
      ev(0, Kind.SLASH, 2, 1);
      art(0, "blood", 2, null, 1);
      cue(0, "impact_heavy", 0.9);
      // the chain out of his arm
      cut(9).clip("c_2_hook", 0, 9).pose(Pose.SLUMP).cam(c(0.25, 158, 150, 4.6, 3.8, 0.5, 0.5, 1.0, 0.95));
      art(4, "chain", 0.1, null, 72);
      cue(4, "hook", 1.0);
      cut(9).v(v(8.5), v(3.8, 0.7, 0), IN, 0.6).clip("c_2_hook", 9, 18).pose(Pose.HELD).cam(c(0.7, 100, 80, 5, 4.4, 0.2, 0.4, 1.0, 0.95));
      hit(1, 0.04);
      cue(1, "v5_d_hook", 0.9);
      // round and round, through whatever stands there
      cut(18).vOrbit(v(-1.3, 0.8, 0), 5.1, 1).clip("c_2_whirl", 0, 18).pose(Pose.FLY).drill().lines(0.4).cam(c(0, 30, 60, 8.5, 9.5, 2.6, 4.4, 1.05, 1.12).look(0.8));
      cue(0, "cyclone", 0.8);
      rumble(0, 0.7, 34);
      cut(15).vOrbit(v(-1.3, 1.3, 0), 5.1, 2).clip("c_2_whirl", 18, 30).pose(Pose.FLY).drill().lines(0.8).cam(c(0, 110, 130, 4.6, 5.6, -0.3, 0.2, 1.1, 1.2).look(1.2).roll(-6, 6));
      now.victim = new Path(now.victim.a(), now.victim.b(), L, 0, 5.1, 2);
      cue(0, "cyclone", 1.15);
      for (int i = 0; i < 4; i++) hit(i * 4, 0.015);
      cut(10).v(v(3.8, 1.3, 0), v(-7.4), IN, 5.5).clip("c_2_overhead", 0, 9).pose(Pose.FALL, 0.5).lines(0.7).cam(c(0.2, 84, 92, 9, 8.4, 1.2, 1.4, 1.15, 1.1));
      cut(12).v(v(-7.4), v(-7.4, -0.7, 0), SNAP, 0).clip("c_2_overhead", 9, 14).pose(Pose.LIE).cam(c(0.8, 88, 70, 7, 6, 0.8, 1.6, 1.05, 1.0));
      slam(0, 0.14, 1.8);
      boom(0, 3.6, v(-7.4));
      cue(0, "crash", 0.9);
      // reeled in on his own chain, head first
      art(8, "chain", 0.1, null, 19);
      cue(8, "hook", 1.2);
      go(13, v(-5.4, 2.2, 0), IN, 2.4).clip("c_2_headsaw", 0, 14).pose(Pose.LIE).lines(1).cam(c(0, 176, 150, 5.6, 3.6, -0.5, 0.1, 1.2, 1.0).look(1.0));
      cue(0, "dive", 0.9);
      go(5, v(-6.6, 0.1, 0), L, 0).clip("c_2_headsaw", 14, 20).pose(Pose.LIE).cam(c(0.7, 92, 88, 3.2, 2.8, 0, 0, 0.9, 0.82).look(0.7));
      flip(3, 4);
      cut(34).clip("c_2_tear", 0, 34).pose(Pose.LIE).drill().cam(c(0.5, 84, 214, 3.1, 2.5, 0.0, 0.8, 0.88, 0.8).look(0.8));
      art(0, "fountain", 0.55, null, 32);
      art(0, "smoke", 1.4, null, 34);
      rumble(0, 1.1, 34);
      cue(0, "rip", 0.9);
      cue(14, "motor", 1.25);
      for (int i = 0; i < 8; i++) { hit(2 + i * 4, 0.025); ev(2 + i * 4, Kind.SPARKS, 1.8); }
      cut(6).clip("c_2_apart", 0, 6).pose(Pose.LIE).cam(c(0, 200, 196, 1.9, 1.7, 0.1, 0.1, 0.76, 0.7).look(1.3));
      cut(12).clip("c_2_apart", 7, 14).pose(Pose.LIE).cam(c(0.3, 170, 150, 3.4, 5.2, -0.4, 0.4, 1.0, 1.1).look(0.9));
      flip(0, 5);
      ev(0, Kind.END, 1);
      art(0, "blood", 5, null, 1);
      art(2, "blood", 4, null, 1);
      boom(0, 3.0, v(-7.4));
      rumble(0, 1.8, 16);
      cue(0, "cine_boom", 0.95);
      cue(0, "v5_d_finish", 1.0);
      cut(44).clip("c_2_grin", 0, 44).pose(Pose.LIE).cam(c(0, 200, 176, 4.6, 2.2, -0.3, 0.2, 1.0, 0.74).look(1.4));
      for (int i = 0; i < 5; i++) art(i * 4, "blood", 0.9, v(-6.6 + 0.4 * i, 5, 1.2 - 0.6 * i), 1);
      art(0, "smoke", 1, null, 40);
   }

   /** 3: the hero of hell hangs him between chains and hunts him along them */
   private void devil() {
      cut(16).clip("c_3_loom", 0, 16).pose(Pose.STAND).cam(c(0, 160, 176, 3.4, 2.7, -0.9, -0.7, 0.95, 0.85).look(1.7));
      title();
      cue(0, "motor", 0.6);
      cut(24).clip("c_roar", 2, 26).pose(Pose.STAND).cam(c(0, 28, -26, 3.2, 6.6, -0.7, 0.5, 1.0, 1.15).look(1.6));
      ev(0, Kind.WHITE, 0.5);
      boom(0, 3.4, pt(P));
      art(0, "smoke", 3, null, 30);
      rumble(0, 1.8, 24);
      cue(0, "v5_awaken", 0.8);
      // chains out of the ground, from every side
      cut(15).v(v(0), v(0, 5.2, 0), OUT, 0).clip("c_3_loom", 26, 38).pose(Pose.HELD).cam(c(1, 40, 66, 9, 10, -2.4, -2.8, 1.15, 1.2));
      double[][] web = {{8, 0.2, 5}, {-6, 0.2, 7}, {-8, 0.2, -4}, {6, 0.2, -7}, {1, 0.2, 9}, {-1, 0.2, -9}};
      for (int i = 0; i < 6; i++) { art(i, "anchor", 0.13, v(web[i][0], web[i][1], web[i][2]), 150 - i); ev(i, Kind.SHOCK, 1.8, v(web[i][0], web[i][1], web[i][2]), 0, null); cue(i, "hook", 0.7 + 0.08 * i); }
      hit(6, 0.06);
      // on all fours round his prey
      go(13, v(-6, 0, 7), IO, 0).clip("c_3_gallop", 0, 13).lines(0.6).pose(Pose.HELD).cam(c(0, 200, 150, 4.6, 5.2, -0.7, -0.5, 1.15, 1.2).look(1.0));
      art(0, "grind", 1.6, null, 13);
      cue(0, "dash", 0.6);
      // and up the chains, straight through him, five times
      double[][] n = {{-6, 0, 7}, {6, 7.2, -7}, {-8, 3.4, -4}, {8, 6.6, 5}, {-1, 2.4, -9}, {-2.2, 10.4, 0.6}};
      for (int i = 0; i < 5; i++) {
         go(i == 4 ? 11 : 9, v(n[i + 1][0], n[i + 1][1], n[i + 1][2]), IO, 0).clip("c_3_sling", 0, 12).pose(i % 2 == 0 ? Pose.HURT : Pose.HELD).lines(0.9).cam(c(0.7, 40 + i * 62, 70 + i * 62, 6.4, 5.6, i % 2 == 0 ? -1.6 : 1.4, 0, 1.15, 1.02).roll(i % 2 == 0 ? 9 : -9, 0));
         art(0, "tow", 0.12, v(n[i + 1][0], n[i + 1][1] + 0.4, n[i + 1][2]), 8);
         slam(4, 0.05, 1.1);
         art(4, "blood", 1.9, null, 1);
         ev(4, Kind.SLASH, 1.9, 2);
         cue(0, "hook", 1.1);
         cue(3, "slash" + (i % 4 + 1), 0.7);
      }
      cut(13).clip("c_3_perch", 0, 13).pose(Pose.HELD).cam(c(0, 190, 176, 3.6, 2.6, 0.7, 0.5, 0.95, 0.8).look(1.5));
      cue(0, "motor", 0.7);
      // all chains at once, downwards
      go(9, v(-1.9, 0, 0), IN, 0).clip("c_3_heave", 2, 10).v(v(0, 5.2, 0), v(0), IN, 0).pose(Pose.FALL, 0.5).lines(1).cam(c(1, 60, 54, 7, 6.4, 1, 0.8, 1.15, 1.2).await());
      cut(10).v(v(0), v(0, -1, 0), SNAP, 0).clip("c_3_heave", 10, 20).pose(Pose.LIE).cam(c(0.6, 70, 88, 7, 6, 1.2, 1.6, 1.1, 1.0));
      slam(0, 0.1, 2);
      boom(0, 5.2, v(0));
      cue(0, "crash", 0.7);
      go(36, v(-1.4, -0.8, 0), L, 0).clip("c_3_frenzy", 0, 36).pose(Pose.LIE).drill().cam(c(0.5, 100, 236, 4.0, 3.0, 0.4, 1.0, 1.0, 0.86).look(0.9));
      art(0, "fountain", 0.8, null, 34);
      rumble(0, 1.5, 36);
      cue(0, "rip", 0.65);
      cue(12, "motor", 1.0);
      cue(20, "rip", 0.8);
      for (int i = 0; i < 9; i++) { hit(2 + i * 4, 0.02); ev(2 + i * 4, Kind.SPARKS, 2.2); if (i % 3 == 1) boom(2 + i * 4, 2.2 + 0.2 * i, v(0, -1, 0)); }
      cut(7).clip("c_3_heave", 0, 6).pose(Pose.LIE).cam(c(0, 178, 180, 2.8, 2.5, 0.0, 0.0, 0.84, 0.76).look(1.7));
      cut(16).clip("c_3_heave", 9, 20).pose(Pose.LIE).cam(c(0.5, 130, 96, 8, 12, 1, 3.4, 1.15, 1.2));
      flip(0, 5);
      ev(0, Kind.WHITE, 0.6);
      ev(0, Kind.END, 1);
      art(0, "blood", 7, null, 1);
      art(3, "blood", 6, null, 1);
      boom(0, 6.6, v(0));
      ev(0, Kind.SHOCK, 12, v(0, 0.6, 0), 0, null);
      rumble(0, 2.4, 24);
      cue(0, "cine_boom", 0.6);
      go(20, v(-0.9, -0.8, 0), L, 0).clip("c_3_eat", 0, 16).pose(Pose.LIE).cam(c(0, 200, 176, 4.0, 2.8, -0.2, -0.3, 0.95, 0.82).look(1.3));
      cue(12, "v5_d_rip", 0.6);
      art(12, "blood", 1.6, null, 1);
      cut(24).clip("c_3_eat", 16, 38).pose(Pose.LIE).cam(c(0, 172, 150, 2.6, 2.0, -0.4, -0.3, 0.8, 0.7).look(1.4));
      art(0, "ash", 1.6, null, 26);
      art(0, "name", 0.75, v(0, 1.75, 0), 52);
      cue(2, "v5_d_rip", 0.5);
      flip(8, 4);
      flip(17, 5);
      cue(17, "cine_vanish", 0.4);
      // and nobody remembers what it was called
      go(46, v(-3.6), L, 0).v(v(0, -1, 0), v(0, -5, 0), SNAP, 0).clip("c_3_loom", 0, 46).pose(Pose.LIE).cam(c(0, 30, -8, 7, 3.2, -0.5, -0.6, 1.05, 0.86).look(1.8));
      art(0, "smoke", 3, null, 44);
      cue(26, "v5_d_wake", 0.6);
   }

   // ================================================================== ICHIGO
   /** 11: a schoolboy with a bad temper and very long legs */
   private void brawler() {
      go(24, v(-2.4), L, 0).clip("c_11_guard", 0, 24).pose(Pose.STAND).cam(c(0.4, 96, 74, 4.4, 3.6, -0.3, 0.1, 0.95, 0.85).look(1.2));
      title();
      cue(2, "v5_i_taunt", 1.0);
      cut(9).v(v(0), v(-1.2), IN, 0).pose(Pose.STAND).clip("c_11_guard", 24, 26).cam(c(0.4, 160, 150, 3.2, 2.8, 0.3, 0.3, 0.95, 0.9));
      go(8, v(-2.0, 0, 0.9), OUT, 0).v(v(-1.2), v(-0.9), OUT, 0).clip("c_11_slip", 0, 8).pose(Pose.STAND).cam(c(0.5, 32, 24, 2.8, 2.6, 0.2, 0.1, 0.88, 0.84).look(1.3));
      cue(0, "dodge", 1.0);
      cut(11).v(v(-0.9), v(-0.6, 0.7, 0), OUT, 0).clip("c_11_sweep", 2, 13).pose(Pose.TUMBLE, 0.24).cam(c(0.5, 76, 100, 3.6, 3.3, -0.7, -0.6, 1.0, 0.95).look(0.6));
      slam(3, 0.08, 0.8);
      cue(3, "ichi_hit", 0.8);
      // the falling man meets a heel
      go(7, v(-2.0), OUT, 0).v(v(-0.6, 0.7, 0), v(-0.5, 0.9, 0), L, 0).clip("c_11_spin", 0, 7).pose(Pose.RISE).cam(c(0.5, 110, 104, 3.4, 3, -0.1, 0, 0.95, 0.88).look(1.1));
      cut(13).v(v(-0.5, 0.9, 0), v(4), OUT, 0.6).clip("c_11_spin", 8, 16).pose(Pose.TUMBLE, 0.8).cam(c(0.4, 72, 90, 4.2, 5.4, 0, 0.4, 0.98, 1.05).roll(-8, 0));
      slam(0, 0.12, 1.3);
      flip(0, 3);
      cue(0, "impact_heavy", 1.0);
      go(9, v(2.7), IN, 0).clip("c_1_run", 0, 9).pose(Pose.SLUMP).lines(0.5).cam(c(0.2, 150, 170, 4, 3.4, 0, 0.2, 1.05, 1.0));
      cut(8).clip("c_11_knee", 1, 7).pose(Pose.SLUMP).cam(c(0.5, 80, 86, 2.6, 2.4, -0.2, 0, 0.88, 0.82).look(1.2));
      cut(9).v(v(4), v(4.2, 1.5, 0), OUT, 0).clip("c_11_knee", 7, 14).pose(Pose.RISE).cam(c(0.5, 92, 84, 2.5, 2.9, -0.4, -0.3, 0.84, 0.9).look(1.4));
      slam(0, 0.1, 1.1);
      cue(0, "ichi_hit", 0.65);
      for (int i = 0; i < 2; i++) {
         cut(6).clip("c_11_spin", 2, 8).v(now.victim.b(), v(4.3, 1.2, 0), L, 0).pose(Pose.HURT).cam(c(0.5, 120 - i * 60, 112 - i * 60, 3.2, 2.9, 0.1, 0.2, 0.95, 0.9));
         cut(4).clip("c_11_spin", 8, 11).pose(Pose.HURT).cam(c(0.5, 110 - i * 60, 106 - i * 60, 2.8, 2.7, 0.1, 0.1, 0.86, 0.84).roll(i == 0 ? 7 : -7, 0));
         slam(0, 0.07, 1);
         cue(0, "ichi_hit", 0.9 + 0.1 * i);
      }
      cut(16).v(v(4.3, 1.2, 0), v(12), OUT, 1.2).clip("c_11_spin", 11, 16).pose(Pose.TUMBLE, 1.4).cam(c(0.8, 60, 80, 6, 7, 0.4, 0.8, 1.1, 1.15));
      cue(0, "cine_sonic", 1.2);
      // run up, and the axe comes down
      go(15, v(6.6), IN, 0).clip("c_1_run", 0, 15).pose(Pose.SLUMP).lines(0.7).cam(c(0, 14, 4, 4.8, 3.2, -0.4, -0.2, 1.1, 0.95).look(1.1));
      cue(0, "dash", 1.1);
      go(20, v(10.6, 3.2, 0), OUT, 0.6).clip("c_11_axe", 0, 22).pose(Pose.SLUMP).cam(c(0.2, 60, 34, 5, 3.6, -1.6, -1.2, 1.05, 0.86).look(1.0));
      cue(4, "cine_riser", 1.3);
      go(4, v(11.1, 0.2, 0), IN, 0).clip("c_11_axe", 23, 27).pose(Pose.HURT).lines(1).cam(c(0.6, 90, 90, 4.6, 4.2, 0.1, 0.1, 1, 0.94));
      cut(18).v(v(12), v(11.9, -0.6, 0), SNAP, 0).clip("c_11_axe", 27, 30).pose(Pose.LIE).cam(c(0.6, 90, 72, 3.2, 5.2, 0.1, 1.2, 0.84, 1.0).look(0.8));
      flip(0, 6);
      ev(0, Kind.WHITE, 0.4);
      ev(0, Kind.END, 1);
      boom(0, 4, v(12));
      rumble(0, 1.9, 16);
      cue(0, "cine_boom", 0.9);
      cue(0, "impact_heavy", 0.7);
      go(42, v(7.6, 0, 0.6), L, 0).away().clip("c_11_leave", 0, 40).pose(Pose.LIE).cam(c(0, 176, 160, 2.8, 4.0, 0.0, 0.2, 0.84, 0.95).look(1.35));
      cue(8, "v5_i_reply", 1.0);
   }

   /** 12: a sword as tall as he is, no technique, and one blow that turns the street over */
   private void substitute() {
      cut(20).clip("c_12_block", 0, 12).pose(Pose.STAND).cam(c(0, 30, 10, 3.0, 2.2, 0.0, 0.1, 0.9, 0.78).look(1.3));
      title();
      ev(0, Kind.AURA, 0.6, 40);
      cue(0, "ichi_guard", 0.9);
      cut(9).a(pt(P)).v(v(0), pt(P, 1.5, 0, 0), IN, 0).clip("c_12_block", 12, 14).pose(Pose.STAND).cam(c(0.5, 84, 90, 4.6, 3.4, 0.1, 0.2, 1.0, 0.95));
      cut(17).clip("c_12_block", 14, 26).pose(Pose.STAND).cam(c(0.5, 62, 40, 2.5, 2.1, 0.1, 0.2, 0.82, 0.74).look(1.35));
      ev(0, Kind.SHOCK, 3.2, null, 2, null);
      ev(0, Kind.SPARKS, 2);
      ev(5, Kind.SPARKS, 1);
      ev(10, Kind.SPARKS, 1);
      rumble(0, 1, 16);
      cue(0, "v5_clash", 0.9);
      cut(6).clip("c_12_shove", 0, 6).cam(c(0.4, 110, 104, 3, 2.8, 0.2, 0.2, 0.92, 0.88));
      cut(13).v(pt(P, 1.5, 0, 0), v(5.5), OUT, 0.3).clip("c_12_shove", 6, 14).pose(Pose.HURT).cam(c(0.6, 74, 96, 5, 6.4, 0.3, 0.7, 1.05, 1.1));
      slam(0, 0.12, 1.2);
      cue(0, "ichi_smash", 1.0);
      go(15, v(1.6), IN, 0).clip("c_12_run", 0, 15).pose(Pose.SLUMP).lines(0.6).cam(c(0, 22, 12, 4.6, 3.2, -0.5, -0.2, 1.1, 0.98).look(1.1));
      cue(0, "ichi_dash", 0.9);
      go(15, v(2.6, 3.4, 0), OUT, 0.5).clip("c_12_split", 0, 12).pose(Pose.SLUMP).cam(c(0.1, 40, 16, 4.6, 3.2, -1.4, -0.8, 1.05, 0.88).look(1.4));
      cue(2, "cine_riser", 1.3);
      go(5, v(3.6), IN, 0).clip("c_12_split", 13, 18).pose(Pose.SLUMP).lines(1).cam(c(0.6, 88, 90, 5.6, 5.0, 0.3, 0.3, 1.0, 0.98));
      // the ground itself goes for him
      cut(20).v(v(5.5), v(7, 5.6, 0), OUT, 0).clip("c_12_split", 18, 24).pose(Pose.TUMBLE, 1.2).cam(c(0.5, 104, 84, 8.5, 9.5, -0.6, 0.2, 1.15, 1.18).look(1.6));
      flip(0, 4);
      ev(0, Kind.WHITE, 0.4);
      boom(0, 3.4, v(4.6));
      art(0, "gouge", 1.7, v(4.2), 12);
      for (int i = 1; i < 5; i++) boom(i * 2, 2.2 + i * 0.35, v(4.6 + i * 1.9));
      slam(3, 0.18, 1.8);
      rumble(0, 2, 18);
      cue(0, "cine_boom", 0.9);
      cue(1, "crash", 0.8);
      cue(4, "cine_rumble", 0.9);
      // through his own dust, and up after him
      go(13, v(5.6, 5.4, 0), OUT, 0.4).v(v(7, 5.6, 0), v(7.1, 6.2, 0), L, 0).clip("c_12_split", 0, 10).pose(Pose.TUMBLE, 0.4).lines(0.6).cam(c(0.4, 40, 60, 6, 4.6, -2.2, -1.2, 1.12, 1.0));
      cue(0, "ichi_dash", 0.8);
      cut(5).clip("c_12_split", 11, 13).pose(Pose.HURT).cam(c(0, 16, 10, 2.4, 2.0, 0.2, 0.2, 0.8, 0.72).look(1.5));
      cue(0, "v5_i_finish", 1.0);
      go(9, v(8.0, 0.2, 0), IN, 0).v(v(7.1, 6.2, 0), v(9.2), IN, 0).clip("c_12_split", 14, 20).pose(Pose.FALL, 0.5).lines(1).cam(c(0.6, 90, 94, 9, 8.4, 0.6, 1.0, 1.2, 1.15).await());
      slam(1, 0.35, 1.5);
      ev(1, Kind.SLASH, 3.4, 1);
      art(1, "blood", 2, null, 1);
      cue(1, "ichi_slash5", 0.7);
      cut(38).v(v(9.2), v(9.2, -1.0, 0), SNAP, 0).clip("c_12_split", 20, 24).pose(Pose.LIE).cam(c(0.7, 70, 110, 9, 13, 1.4, 4.2, 1.12, 1.08));
      flip(0, 5);
      ev(0, Kind.END, 1);
      ev(0, Kind.WHITE, 0.5);
      boom(0, 5.2, v(9.2));
      ev(0, Kind.SHOCK, 9, v(9.2, 0.4, 0), 0, null);
      art(1, "gouge", 1.5, v(9.6), 9);
      art(0, "cutup", 5.5, v(9.2, 1.4, 0), 18);
      rumble(0, 2.2, 24);
      cue(0, "cine_boom", 0.7);
      cue(1, "crash", 0.6);
      cut(38).clip("c_12_shoulder", 0, 34).pose(Pose.LIE).turn(150).cam(c(0, 10, 30, 2.8, 3.8, -0.4, 0.0, 0.84, 0.95).look(1.4));
   }

   /** 13: Zangetsu whirled on its own bandage, then the wave */
   private void shikai() {
      cut(20).clip("c_13_unwrap", 0, 20).pose(Pose.STAND).cam(c(0, 34, 8, 3.4, 2.5, -0.2, 0.1, 0.95, 0.82).look(1.4));
      title();
      ev(0, Kind.AURA, 1, 60);
      cue(0, "release_13", 1.0);
      cut(24).clip("c_13_whirl", 0, 24).bare().pose(Pose.STAND).cam(c(0, 40, 110, 5.4, 6.4, 1.8, 0.2, 1.05, 1.1).look(1.7));
      art(0, "spinblade", 1, null, 25);
      cue(0, "cyclone", 0.7);
      cue(12, "cyclone", 0.95);
      rumble(6, 0.6, 18);
      cut(6).clip("c_13_fling", 0, 6).bare().pose(Pose.STAND).cam(c(0.1, 160, 156, 3.4, 3.0, 0.4, 0.4, 0.9, 0.86));
      cut(5).clip("c_13_fling", 7, 9).bare().pose(Pose.STAND).lines(0.8).cam(c(0.6, 74, 84, 5.4, 5, 0.3, 0.3, 1.1, 1.05));
      art(0, "throwblade", 1.15, null, 46);
      cue(0, "v5_i_dash", 0.8);
      cut(15).v(v(0), v(10), OUT, 0.3).clip("c_13_fling", 9, 14).bare().pose(Pose.HURT).drill().cam(c(0.9, 60, 92, 5, 5.6, 0.3, 0.6, 1.1, 1.0));
      slam(0, 0.16, 1.7);
      flip(0, 3);
      boom(13, 3, v(10));
      cue(0, "impact_heavy", 0.8);
      cue(13, "crash", 1.1);
      cut(8).clip("c_13_yank", 0, 4).bare().pose(Pose.SLUMP).cam(c(0.1, 168, 172, 3, 2.7, 0.3, 0.3, 0.9, 0.84));
      go(12, v(-3), L, 0).v(v(10), v(-1.6, 0.6, 0), IN, 1.6).clip("c_13_yank", 5, 12).bare().pose(Pose.FLY).lines(0.8).cam(c(0.6, 100, 70, 6.6, 4.4, 0.4, 0.2, 1.15, 0.95));
      cue(0, "hook", 0.7);
      cut(4).clip("c_haymaker", 4, 7).pose(Pose.HURT).cam(c(0.5, 84, 82, 2.5, 2.3, 0.1, 0.1, 0.8, 0.76).roll(-8, -9));
      slam(1, 0.14, 1.6);
      flip(1, 3);
      cue(1, "cine_boom", 1.2);
      cut(15).v(v(-1.6, 0.6, 0), v(12), OUT, 0.8).clip("c_haymaker", 8, 14).pose(Pose.TUMBLE, 1.5).drill().lines(0.7).cam(c(0.8, 64, 90, 6, 7, 0.5, 1.2, 1.15, 1.1));
      boom(13, 3, v(12));
      cue(0, "cine_sonic", 1.0);
      // the edge ploughs the field while he runs
      go(20, v(1.5), IO, 0).clip("c_13_drag", 0, 20).pose(Pose.SLUMP).lines(0.7).cam(c(0, 150, 96, 3.8, 3.4, -0.6, -0.5, 1.12, 1.05).look(0.8));
      art(0, "grind", 1.8, null, 20);
      cue(0, "ichi_dash", 0.8);
      cut(26).clip("c_13_moon", 0, 21).pose(Pose.SLUMP).cam(c(0, 30, -10, 3.8, 2.5, -0.4, 0.2, 1.0, 0.78).look(1.2));
      ev(0, Kind.AURA, 2, 34);
      ev(4, Kind.PILLAR, 0.9, v(1.5), 24, null);
      rumble(0, 0.8, 26);
      cue(0, "cine_riser", 0.85);
      cue(20, "v5_i_moon", 1.0);
      cut(12).clip("c_13_moon", 22, 28).pose(Pose.HURT).lines(0.6).cam(c(0.5, 66, 96, 9.5, 11, 1.2, 2.8, 1.15, 1.2));
      ev(0, Kind.WAVE, 9, v(12), 11, null);
      ev(0, Kind.WHITE, 0.5);
      rumble(0, 1.6, 12);
      cue(0, "ichi_ultimate", 0.9);
      cut(6).clip("c_13_moon", 28, 30).pose(Pose.HURT).cam(c(1, 150, 146, 3.2, 2.9, 0.2, 0.2, 0.84, 0.8));
      flip(0, 6);
      hit(0, 0.1);
      cut(34).clip("c_13_moon", 30, 34).v(v(12), v(12, -1.4, 0), OUT, 0).pose(Pose.LIE).cam(c(0.7, 118, 92, 18, 24, 5, 9, 1.15, 1.1));
      burst(8, v(12));
      art(2, "cutway", 20, v(12, 0.6, 0), 34);
      cut(38).clip("c_12_shoulder", 6, 34).pose(Pose.LIE).cam(c(0, 186, 168, 3.2, 4.4, 0.0, 0.5, 0.9, 1.0).look(1.4));
   }

   /** 14: there are twelve of him, and none stands still */
   private void bankai() {
      cut(24).clip("c_14_ready", 0, 26).pose(Pose.STAND).cam(c(0, 40, 6, 4.2, 2.1, 0.1, 0.2, 1.0, 0.72).look(1.4));
      title();
      boom(2, 1.6, pt(P));
      ev(2, Kind.PILLAR, 0.9, pt(P), 24, null);
      ev(0, Kind.AURA, 1.3, 30);
      ev(0, Kind.DOME, 1, 150);
      cue(0, "release_14", 1.0);
      cut(5).clip("c_14_blur", 0, 5).a(pt(P), v(-4.5), SNAP, 0).turn(-80).lines(1).pose(Pose.STAND).cam(c(0.7, 160, 150, 4.6, 4.4, 0.3, 0.3, 1.05, 1.0));
      ev(0, Kind.VANISH, 1);
      cue(0, "cine_vanish", 1.1);
      double[] turns = {1.25, 1.5, 1.75, 2};
      for (int i = 0; i < 4; i++) {
         cut(12).aOrbit(v(0), 4.5 - i * 0.5, turns[i], L).turn(-80).clip("c_14_blur", 0, 24).v(v(0, i * 0.25, 0)).pose(i % 2 == 0 ? Pose.HURT : Pose.SLUMP).lines(0.5)
            .cam(i == 1 ? c(1, 0, 40, 7.5, 7, 5.6, 6.4, 1.05, 1.0).look(0.6) : c(1, 70 + i * 80, 100 + i * 80, 6.2 - i * 0.7, 5.6 - i * 0.8, -0.2, 0.3, 1.1, 1.0).roll(i % 2 == 0 ? 6 : -6, 0));
         art(0, "images", 7 + i, v(0), 12);
         for (int j = 0; j < 4; j++) { hit(1 + j * 3, 0.018); ev(1 + j * 3, Kind.SLASH, 1.6 + 0.25 * i, 2); cue(1 + j * 3, j % 2 == 0 ? "aizen_flash" : "ichi_slash1", 1.1 + 0.05 * i); }
         rumble(0, 0.6 + 0.15 * i, 12);
      }
      cut(22).a(v(-1.75)).v(v(0)).clip("c_14_point", 0, 22).pose(Pose.HURT).cam(c(0.5, 88, 66, 2.8, 1.9, 0.3, 0.35, 0.86, 0.7).look(1.4));
      cue(0, "ichi_guard", 1.2);
      art(3, "orb", 0.5, null, 22);
      cue(4, "cine_riser", 1.2);
      cue(8, "v5_i_bankai", 1.0);
      cut(5).clip("c_14_fire", 0, 5).pose(Pose.HURT).cam(c(0, 14, 10, 2.0, 1.8, 0.1, 0.1, 0.76, 0.7).look(1.5));
      cut(17).clip("c_14_fire", 6, 16).v(v(0), w(0), L, 0).pose(Pose.FLY).drill().lines(1).cam(c(0.9, 60, 116, 7, 9, 0.8, 2.2, 1.2, 1.3));
      ev(0, Kind.WAVE, 7, w(0.5), 17, null);
      ev(0, Kind.WHITE, 0.4);
      slam(0, 0.16, 2);
      rumble(1, 1.7, 16);
      cue(0, "ichi_ultimate", 1.1);
      cue(0, "cine_sonic", 0.7);
      cut(6).clip("c_14_fire", 15, 16).pose(Pose.HURT).cam(c(1, 20, 18, 2.8, 2.5, 0.2, 0.2, 0.8, 0.76));
      flip(0, 6);
      cut(32).v(w(0), w(0, -1.5), OUT, 0).pose(Pose.LIE).cam(c(1, 160, 130, 17, 22, 4, 7.5, 1.15, 1.1));
      burst(7.5, w(0));
      cut(36).clip("c_14_ready", 16, 30).pose(Pose.LIE).cam(c(0, 180, 150, 2.6, 3.8, -0.2, 0.3, 0.84, 0.95).look(1.45));
   }

   /** 15: eleven seconds, all of them bad */
   private void mask() {
      cut(17).clip("c_15_mask", 0, 16).pose(Pose.STAND).cam(c(0, 12, 0, 2.2, 1.2, 0.0, 0.1, 0.8, 0.62).look(1.6));
      title();
      art(0, "mask", 1, null, 24);
      ev(0, Kind.DOME, 1.1, 60);
      cue(0, "ichi_hollow", 1.0);
      cut(17).clip("c_15_mask", 16, 26).pose(Pose.STAND).cam(c(0, -20, -44, 2.6, 5.2, -0.6, 0.2, 1.05, 1.15).look(1.4).roll(7, 0));
      boom(0, 2.6, pt(P));
      ev(0, Kind.AURA, 2, 46);
      ev(0, Kind.BOLT, 1, pt(P, 0, 1, 0), 8, null);
      rumble(0, 1.6, 16);
      cue(0, "v5_i_hollow", 0.9);
      cut(4).a(pt(P), v(-0.95), SNAP, 0).clip("c_15_grip", 0, 4).lines(1).pose(Pose.STAND).cam(c(0.5, 90, 90, 4.6, 3.8, 0.2, 0.2, 1.1, 1.0));
      ev(0, Kind.VANISH, 1);
      cue(0, "cine_vanish", 0.7);
      cut(8).clip("c_15_grip", 4, 10).v(v(0), v(0, 0.4, 0), OUT, 0).pose(Pose.HELD).cam(c(0.8, 60, 54, 1.9, 1.7, 0.4, 0.4, 0.74, 0.7).look(1.6));
      slam(0, 0.06, 1.2);
      cue(0, "hook", 0.6);
      // by the face, through the whole countryside
      Pt[] road = {v(-0.95), v(6, 0, 3.5), v(12, 0, -2.5), w(-1)};
      for (int i = 0; i < 3; i++) {
         Pt a = road[i], b = road[i + 1];
         cut(12).a(a, b, L, 0).v(pt(a.at(), a.f() + 0.95, 0.4, a.s()), pt(b.at(), b.f() + 0.95, 0.4, b.s()), L, 0).clip("c_15_faceplant", 0, 24).pose(Pose.HELD).drill().lines(0.9)
            .cam(c(0.6, i == 0 ? 130 : i == 1 ? -40 : 60, i == 0 ? 90 : i == 1 ? -80 : 30, 4.2, 4.6, i == 1 ? -0.4 : 0.4, 0.5, 1.2, 1.25));
         hit(4, 0.03);
         hit(9, 0.03);
         rumble(0, 1.2, 12);
         cue(0, "cine_rumble", 0.9 + 0.1 * i);
         ev(6, Kind.SPARKS, 1.6);
      }
      cut(12).v(w(-0.05, 0.4), w(0, -0.8), SNAP, 0).clip("c_1_stomp", 9, 14).pose(Pose.LIE).cam(c(0.7, 80, 100, 5, 4.4, 0.8, 1.2, 1.05, 0.95));
      slam(0, 0.1, 1.8);
      boom(0, 3.8, w(0));
      cue(0, "crash", 0.8);
      cut(7).a(w(-7, 2.4)).clip("c_14_fire", 0, 5).pose(Pose.LIE).cam(c(0.2, 150, 144, 4.4, 4.0, 0.2, 0.2, 1.05, 1.0));
      ev(0, Kind.VANISH, 1);
      cue(0, "cine_vanish", 0.8);
      cut(26).hide().v(w(0, -0.4), w(0, 0.2), IO, 0).pose(Pose.HURT).cam(c(1, 60, 150, 11, 9, 5, 2.4, 1.2, 1.1));
      art(0, "moon", 3, w(0, 0.6), 8);
      for (int i = 1; i < 6; i++) { art(i * 3, "moonfrom", i, w(0, 0.6), 7); cue(i * 3, "ichi_slash" + (i % 4 + 1), 0.8 + 0.05 * i); }
      for (int i = 0; i < 6; i++) { slam(6 + i * 3, 0.025, 1.2); if (i % 2 == 0) boom(6 + i * 3, 2.4, w(0)); }
      cue(0, "v5_i_wave", 0.9);
      cut(4).a(w(-1)).v(w(0, -0.8)).clip("c_15_skewer", 0, 3).pose(Pose.LIE).cam(c(0, 200, 198, 2.4, 2.2, -0.2, -0.2, 0.84, 0.8).look(1.6));
      cut(30).clip("c_15_skewer", 4, 28).pose(Pose.LIE).cam(c(0.4, 150, 52, 3.2, 2.2, 0.3, 0.1, 0.94, 0.78).look(1.0));
      slam(0, 0.1, 1.2);
      art(0, "blood", 2.2, null, 1);
      art(2, "orbin", 1.7, null, 29);
      rumble(2, 1.2, 28);
      cue(0, "aizen_pierce", 0.7);
      cue(6, "v5_i_wave", 0.8);
      cue(2, "cine_riser", 0.8);
      for (int i = 0; i < 5; i++) hit(5 + i * 5, 0.02);
      cut(6).clip("c_15_skewer", 28, 30).pose(Pose.LIE).cam(c(0, 184, 182, 1.6, 1.4, 0.2, 0.2, 0.66, 0.6).look(1.35));
      flip(0, 6);
      cut(32).clip("c_15_skewer", 30, 30).pose(Pose.LIE).cam(c(1, 48, 84, 16, 21, 3, 7, 1.18, 1.1));
      burst(8, w(0));
      cut(38).a(w(-1), w(-3.4), OUT, 0).clip("c_15_pant", 0, 30).pose(Pose.LIE).cam(c(0, 30, 10, 3.0, 1.8, 0.0, 0.0, 0.88, 0.7).look(1.25));
   }

   /** 16: the thing that came out of the hole */
   private void vasto() {
      cut(18).clip("c_16_rise", 0, 16).pose(Pose.STAND).cam(c(0, 172, 160, 4.4, 3.4, -0.8, -0.6, 1.0, 0.9).look(1.3));
      title();
      ev(0, Kind.DOME, 1.2, 40);
      ev(0, Kind.AURA, 1.6, 40);
      cue(0, "cine_riser", 0.6);
      cut(20).clip("c_16_rise", 17, 32).pose(Pose.STAND).cam(c(0, 20, -12, 2.6, 5.4, -0.7, 0.2, 0.95, 1.15).look(1.6));
      boom(1, 3.6, pt(P));
      ev(1, Kind.WHITE, 0.4);
      rumble(1, 2, 20);
      cue(1, "release_16", 1.0);
      // no sound when he moves; that is what is wrong with it
      cut(20).a(pt(P)).hide().clip("c_16_loom", 0, 4).pose(Pose.STAND).cam(c(1, 172, 140, 3.4, 2.6, 0.3, 0.3, 0.95, 0.8).look(1.4));
      cut(22).a(v(1.3)).clip("c_16_loom", 0, 20).pose(Pose.STAND).cam(c(1, 196, 184, 3.2, 2.2, 0.0, 0.2, 0.9, 0.72).look(1.5));
      cue(10, "aizen_pressure", 0.6);
      cut(5).clip("c_16_claw", 2, 6).pose(Pose.HURT).cam(c(0.5, 270, 268, 3, 2.7, 0.1, 0.1, 0.9, 0.86));
      cut(14).v(v(0), v(-9), OUT, 1.2).clip("c_16_claw", 7, 14).pose(Pose.TUMBLE, 1.5).drill().cam(c(0.6, 250, 284, 6, 7.6, 0.4, 1, 1.1, 1.15));
      slam(0, 0.16, 1.8);
      art(0, "blood", 3, null, 1);
      ev(0, Kind.SLASH, 2.6, 4);
      flip(0, 3);
      cue(0, "impact_heavy", 0.6);
      cut(8).clip("c_16_hurl", 0, 8).pose(Pose.RISE).cam(c(0, 190, 184, 3.2, 2.6, 0.1, 0.1, 0.9, 0.82).look(1.4));
      cut(5).clip("c_16_hurl", 9, 12).bare().pose(Pose.HURT).lines(1).cam(c(0.5, 262, 270, 7, 6.6, 0.6, 0.6, 1.15, 1.1));
      art(0, "throwblade", 1.1, null, 84);
      cue(0, "cine_sonic", 1.3);
      cut(14).v(v(-9), v(-13.5), SNAP, 0).clip("c_16_hurl", 12, 16).bare().pose(Pose.LIE).drill().cam(c(1, 300, 280, 5, 4.6, 0.7, 1.4, 1.05, 0.95));
      slam(0, 0.12, 1.6);
      boom(2, 3, v(-13.5));
      cue(0, "aizen_pierce", 0.6);
      cue(2, "crash", 0.9);
      go(30, v(-11.6), L, 0).clip("c_16_prowl", 0, 32).bare().pose(Pose.LIE).cam(c(0, 178, 196, 6.4, 3.0, -0.9, -0.6, 1.0, 0.86).look(1.2));
      for (int i = 0; i < 4; i++) { rumble(3 + i * 7, 0.35, 4); cue(3 + i * 7, "aizen_step", 0.55); }
      go(9, v(-12.7), L, 0).clip("c_16_foot", 0, 9).bare().pose(Pose.LIE).cam(c(0.5, 262, 268, 3.0, 2.6, -0.2, 0, 0.92, 0.84).look(0.8));
      slam(8, 0.05, 1);
      boom(8, 1.8, v(-13.5));
      cue(8, "impact_heavy", 0.7);
      cut(38).clip("c_16_foot", 9, 46).bare().pose(Pose.LIE).cam(c(0.2, 196, 232, 3.2, 2.0, -0.9, -0.2, 1.0, 0.72).look(1.5));
      art(0, "orbhorn", 1.5, null, 40);
      ev(0, Kind.DOME, 1.35, 66);
      rumble(6, 1.1, 32);
      cue(0, "v5_i_cero", 0.8);
      cue(0, "cine_riser", 0.7);
      for (int i = 0; i < 3; i++) ev(10 + i * 9, Kind.BOLT, 1, v(-12.7, 2, 0), 7, null);
      cut(28).clip("c_16_foot", 47, 60).bare().pose(Pose.LIE).cam(c(0.5, 250, 286, 13, 18, 2, 4, 1.2, 1.25));
      ev(0, Kind.WHITE, 0.8);
      ev(0, Kind.BEAM, 2.4, v(-13.5), 28, null);
      ev(0, Kind.PILLAR, 2, v(-13.5), 34, null);
      boom(0, 4.5, v(-13.5));
      boom(12, 6, v(-13.5));
      rumble(0, 2, 28);
      cue(0, "ichi_cero", 0.7);
      cue(0, "cine_boom", 0.7);
      for (int i = 0; i < 5; i++) hit(2 + i * 5, 0.025);
      cut(5).clip("c_16_foot", 58, 60).bare().cam(c(0, 182, 181, 1.7, 1.5, 0, 0, 0.7, 0.64).look(1.75));
      flip(0, 5);
      cut(34).bare().pose(Pose.LIE).cam(c(1, 230, 262, 19, 24, 5, 9, 1.18, 1.1));
      burst(9, v(-13.5));
      cut(38).a(v(-12.7), v(-11), OUT, 0).clip("c_16_loom", 0, 20).pose(Pose.LIE).cam(c(0, 150, 176, 5.6, 3.0, -0.8, -0.3, 1.0, 0.8).look(1.5));
   }

   /** 17: one hand, one cut, one horizon */
   private void dangai() {
      cut(28).clip("c_17_calm", 0, 28).pose(Pose.STAND).cam(c(0, 160, 200, 3.8, 2.8, 0.0, 0.2, 0.95, 0.84).look(1.45));
      title();
      cue(0, "release_17", 1.0);
      cut(12).v(v(0), pt(P, 1.0, 0, 0), IN, 0).clip("c_17_calm", 28, 30).pose(Pose.STAND).lines(0.5).cam(c(0.6, 100, 88, 4.8, 3.4, 0.2, 0.2, 1.05, 0.95));
      cut(26).clip("c_17_catch", 3, 24).pose(Pose.STAND).cam(c(0.4, 84, 48, 3.0, 2.2, 0.2, 0.3, 0.88, 0.74).look(1.4));
      // the blow goes on without the arm that threw it
      art(0, "gale", -1, null, 26);
      ev(0, Kind.SHOCK, 5, null, 2, null);
      flip(0, 4);
      for (int i = 0; i < 4; i++) ev(1 + i * 2, Kind.BOOM, 2.4 + i, pt(P, -4.5 - i * 4, 0, 0), 1, null);
      rumble(0, 1.8, 20);
      cue(0, "cine_boom", 0.8);
      cue(2, "cine_rumble", 0.8);
      // a hand over the whole face, and the town is far behind them
      cut(9).clip("c_17_carry", 0, 4).v(pt(P, 1.0, 0, 0), pt(P, 0.95, 0.35, 0), OUT, 0).pose(Pose.HELD).cam(c(0.7, 56, 50, 2.0, 1.7, 0.4, 0.4, 0.74, 0.68).look(1.6));
      slam(0, 0.08, 1.1);
      cue(0, "hook", 0.6);
      Pt[] sky = {pt(P), v(3, 9, 0), v(9, 13, -3), w(-3, 9)};
      for (int i = 0; i < 3; i++) {
         Pt a = sky[i], b = sky[i + 1];
         cut(i == 0 ? 10 : 13).a(a, b, i == 0 ? OUT : L, 0).v(pt(a.at(), a.f() + 0.95, a.u() + 0.35, a.s()), pt(b.at(), b.f() + 0.95, b.u() + 0.35, b.s()), i == 0 ? OUT : L, 0).clip("c_17_carry", 0, 20).pose(Pose.HELD).lines(1)
            .cam(c(0.5, i == 0 ? 80 : i == 1 ? 130 : 30, i == 0 ? 90 : i == 1 ? 100 : 50, 5.4, 4.6, i == 0 ? -1.6 : 0.4, 0.6, 1.25, 1.2));
         ev(0, Kind.SHOCK, 5, null, 2, null);
         rumble(0, 1, 11);
         cue(0, i == 0 ? "cine_sonic" : "cine_rumble", 0.8 + 0.1 * i);
      }
      cut(8).a(w(-3, 9), w(-4, 8.6), OUT, 0).v(w(-2.05, 9.35), w(0), IN, 0).clip("c_17_flick", 4, 14).pose(Pose.FLY).drill().lines(1).cam(c(0.9, 60, 66, 12, 13, 1, 1.4, 1.2, 1.25).await());
      cut(16).a(w(-4, 8.6), w(-9), IN, 0).v(w(0), w(0, -1), SNAP, 0).clip("c_17_calm", 0, 12).pose(Pose.LIE).cam(c(1, 70, 96, 12, 11, 2.6, 4, 1.2, 1.1));
      slam(0, 0.14, 2.2);
      boom(0, 6, w(0));
      ev(0, Kind.WHITE, 0.3);
      cue(0, "crash", 0.6);
      cue(0, "cine_boom", 0.7);
      // the black coffin, complete. he does not even raise his sword
      cut(18).v(w(0, -1), w(0), IO, 0).clip("c_17_calm", 0, 18).pose(Pose.KNEEL).cam(c(0, 30, 60, 11, 12, 1.4, 2.4, 1.15, 1.18).look(2.6));
      ev(0, Kind.COFFIN, 1, w(-9), 26, null);
      cue(0, "aizen_coffin", 0.7);
      rumble(0, 1, 18);
      cut(9).clip("c_17_sweep", 0, 8).pose(Pose.KNEEL).cam(c(0, 14, 10, 2.4, 2.0, 0.1, 0.1, 0.8, 0.7).look(1.5));
      cut(24).clip("c_17_sweep", 9, 22).pose(Pose.KNEEL).cam(c(0, 24, 50, 7, 9, 0.2, 1.6, 1.15, 1.15).look(1.8));
      flip(0, 5);
      ev(0, Kind.WHITE, 0.6);
      art(0, "shatter", 5.5, w(-9, 3), 34);
      art(0, "shatter", 3.5, w(-9, 1.4), 40);
      ev(0, Kind.SHOCK, 12, w(-9, 1.4), 0, null);
      rumble(0, 2, 18);
      cue(0, "v5_break", 0.4);
      cue(0, "cine_boom", 0.8);
      cut(26).clip("c_17_stroke", 0, 24).pose(Pose.KNEEL).cam(c(0, 40, 4, 2.6, 1.5, 0.2, 0.2, 0.8, 0.62).look(1.6));
      ev(0, Kind.DOME, 1.45, 60);
      cue(4, "cine_riser", 0.6);
      cut(5).clip("c_17_stroke", 25, 29).pose(Pose.HURT).cam(c(0.5, 90, 90, 15, 15, 1.4, 1.4, 1.15, 1.15));
      art(1, "cutside", 60, w(0, 1.3), 46);
      cue(1, "aizen_unsheathe", 0.5);
      cut(26).clip("c_17_stroke", 30, 40).pose(Pose.HURT).cam(c(0.15, 188, 180, 4.2, 5.4, 0.6, 0.9, 1.0, 1.05).look(1.4));
      cue(20, "ichi_guard", 0.8);
      cut(7).pose(Pose.HURT).cam(c(1, 170, 168, 3, 2.8, 0.2, 0.2, 0.78, 0.74));
      flip(0, 6);
      hit(0, 0.1);
      ev(0, Kind.SLASH, 7, 1);
      cue(0, "aizen_cut", 0.5);
      cut(36).v(w(0), w(0, -1.6), OUT, 0).pose(Pose.LIE).cam(c(0.8, 168, 186, 21, 27, 7, 12, 1.2, 1.15));
      burst(7, w(0));
      // everything on that line, one after the other
      for (int i = 1; i <= 4; i++) for (int s = -1; s <= 1; s += 2) { boom(i * 2, 4.4, pt(W, 0, 0, s * i * 5.5)); ev(i * 2, Kind.PILLAR, 0.9, pt(W, 0, 0, s * i * 5.5), 24, null); }
      cue(5, "cine_boom", 0.7);
      cut(34).clip("c_17_calm", 0, 30).turn(140).pose(Pose.LIE).cam(c(0, 6, 28, 2.6, 3.6, 0.0, 0.2, 0.84, 0.95).look(1.45));
   }

   /** 18: the final Getsuga is not a wave, it is the absence of everything else */
   private void mugetsu() {
      cut(34).clip("c_18_drift", 0, 34).pose(Pose.STAND).cam(c(0, 170, 24, 3.6, 2.2, 0.4, 0.2, 0.95, 0.74).look(1.5));
      title();
      ev(0, Kind.DOME, 1.3, 120);
      art(0, "feathers", 5, pt(P), 110);
      art(0, "darkpillar", 0.5, null, 34);
      cue(0, "v6_i_mugetsu", 1.0);
      cue(0, "aizen_field", 0.6);
      // he only walks, and the other one cannot stay where he is
      go(28, v(-2.2), L, 0).v(v(0), v(3), IO, 0).clip("c_walk", 0, 28).pose(Pose.SLUMP).cam(c(0.5, 80, 100, 5, 5.6, -0.2, 0.2, 1.0, 1.0));
      art(4, "gravity", 1.6, null, 44);
      cue(4, "aizen_pressure", 0.6);
      hit(12, 0.05);
      cut(20).v(v(3), v(9), IO, 0).clip("c_18_drift", 20, 40).pose(Pose.SLUMP).cam(c(1, 172, 176, 4.4, 5.6, 0.3, 0.4, 0.95, 1.0));
      hit(4, 0.05);
      hit(14, 0.05);
      ev(4, Kind.BOOM, 3, v(5), 2, null);
      rumble(0, 0.9, 20);
      cut(40).clip("c_18_arm", 0, 40).pose(Pose.KNEEL).cam(c(0, 40, 10, 4.2, 3.0, -0.8, -0.9, 1.0, 0.92).look(1.8));
      art(16, "darkpillar", 1.6, null, 44);
      rumble(16, 1.2, 24);
      cue(10, "cine_riser", 0.55);
      ev(0, Kind.DOME, 1.45, 100);
      cut(8).clip("c_18_arm", 40, 40).pose(Pose.KNEEL).cam(c(0.5, 90, 90, 20, 20, 5, 5, 1.2, 1.2));
      cue(0, "aizen_step", 0.5);
      cut(5).clip("c_18_fall", 0, 5).pose(Pose.KNEEL).cam(c(0, 176, 178, 3.0, 2.8, 0.3, 0.3, 0.86, 0.84));
      flip(3, 4);
      cut(28).clip("c_18_fall", 5, 20).pose(Pose.HURT).cam(c(0.15, 158, 142, 13, 30, 3.5, 13, 1.25, 1.3).look(4));
      art(0, "mugetsu", 24, null, 40);
      for (int i = 0; i < 5; i++) boom(2 + i * 4, 3 + 0.6 * i, v(i * 3.6));
      hit(12, 0.15);
      rumble(0, 2.4, 28);
      cue(0, "cine_rumble", 0.5);
      cue(0, "ichi_ultimate", 0.6);
      cut(14).v(v(9), v(13), L, 0).clip("c_18_fall", 20, 24).pose(Pose.FLY).cam(c(1, 160, 150, 4, 3.4, 0.2, 0.2, 0.9, 0.84));
      ev(0, Kind.DOME, 1.6, 16);
      ev(4, Kind.SLASH, 6, 1);
      cue(4, "aizen_cut", 0.45);
      cut(38).v(v(13), v(13, -1.7, 0), OUT, 0).pose(Pose.LIE).cam(c(1, 176, 150, 22, 28, 6, 12, 1.2, 1.15));
      burst(10, v(13));
      art(0, "cutway", 26, v(13, 0.8, 0), 38);
      cut(44).clip("c_18_spent", 0, 40).pose(Pose.LIE).cam(c(0, 40, 16, 3.6, 2.3, 0.0, 0.0, 0.95, 0.8).look(1.0));
      art(0, "feathers", 6, v(-2.2), 44);
      art(16, "shatter", 1.4, v(-2.2, 1.2, 0), 28);
      cue(16, "v5_break", 0.8);
   }

   /** 19: the badge's cross becomes a wheel, and he skates round it */
   private void badge() {
      cut(24).clip("c_19_badge", 0, 24).pose(Pose.STAND).cam(c(0, 34, 6, 2.8, 1.8, 0.1, 0.1, 0.88, 0.7).look(1.4));
      title();
      art(8, "orb", 0.45, null, 16);
      ev(16, Kind.AURA, 1.2, 40);
      cue(0, "release_19", 1.0);
      Pt[] ice = {v(-2, 0, 4.5), v(3.5, 0, 3.5), v(-4.5)};
      for (int i = 0; i < 3; i++) {
         go(9, ice[i], IO, 0.25).clip("c_19_glide", 0, 12).pose(Pose.STAND).lines(0.5).cam(c(0.2, 170 - i * 60, 140 - i * 60, 4.4, 4.0, -0.5, -0.2, 1.1, 1.05).look(1.0));
         art(0, "bringer", 1.8, now.actor.a(), 9);
         art(4, "bringer", 1.3, now.actor.b(), 9);
         cue(0, "ichi_dash", 1.0 + 0.12 * i);
      }
      cut(7).clip("c_19_cast", 0, 7).pose(Pose.STAND).cam(c(0, 160, 150, 3.0, 2.7, 0.2, 0.2, 0.92, 0.86));
      cut(25).clip("c_19_cast", 8, 16).pose(Pose.HURT).cam(c(0.6, 60, 110, 7, 6, 2.6, 1.4, 1.1, 1.0));
      art(0, "bars", 1, null, 11);
      art(8, "bars", 1.3, null, 12);
      cue(0, "cyclone", 1.2);
      slam(10, 0.08, 1);
      slam(15, 0.08, 1);
      ev(10, Kind.SLASH, 2, 2);
      ev(15, Kind.SLASH, 2, 2);
      cue(10, "ichi_slash3", 1.0);
      go(7, v(-1.7), IN, 0).clip("c_11_spin", 0, 7).pose(Pose.SLUMP).cam(c(0.4, 100, 90, 3.4, 2.8, 0.1, 0.1, 0.95, 0.88));
      art(0, "bringer", 2.2, v(-4.5), 10);
      cut(14).v(v(0), v(7), OUT, 0.4).clip("c_11_spin", 8, 16).pose(Pose.TUMBLE, 1).cam(c(0.6, 76, 96, 5, 6.4, 0.2, 0.6, 1.05, 1.1));
      slam(0, 0.12, 1.5);
      cue(0, "impact_heavy", 0.9);
      cut(26).clip("c_19_cast", 5, 16).pose(Pose.HURT).cam(c(1, 20, 130, 6.4, 5, 3.4, 0.6, 1.05, 0.95));
      for (int i = 0; i < 5; i++) art(i * 5, "goldmoon", 1.5, null, 6);
      cue(0, "cyclone", 0.9);
      for (int i = 0; i < 5; i++) { hit(3 + i * 5, 0.03); ev(3 + i * 5, Kind.SLASH, 1.7, 2); cue(3 + i * 5, "ichi_slash1", 1 + 0.06 * i); }
      go(14, v(6.4, 4.2, 0), OUT, 0.8).clip("c_19_press", 0, 6).pose(Pose.SLUMP).cam(c(0.3, 50, 74, 6, 5.4, -0.8, 0, 1.1, 1.0));
      art(0, "bringer", 3, v(-1.7), 14);
      art(8, "wheelhold", 3.4, null, 42);
      cue(6, "v5_i_burst", 0.9);
      cut(30).a(v(6.4, 4.2, 0), v(6.4, 3.2, 0), L, 0).v(v(7), v(7, -2, 0), L, 0).clip("c_19_press", 6, 30).pose(Pose.LIE).drill().cam(c(0.7, 90, 190, 6.4, 5.6, 1.4, 0.7, 1.1, 1.0));
      rumble(0, 1.5, 30);
      cue(0, "rip", 1.2);
      cue(8, "cine_rumble", 1.1);
      for (int i = 0; i < 6; i++) { hit(2 + i * 5, 0.025); ev(2 + i * 5, Kind.SPARKS, 2); if (i % 2 == 0) boom(2 + i * 5, 2.4 + i * 0.3, v(7)); }
      cut(5).clip("c_19_press", 29, 30).cam(c(0, 160, 158, 2.4, 2.2, 0.0, 0.0, 0.8, 0.74).look(1.4));
      flip(0, 5);
      go(32, v(-2), OUT, 3).clip("c_land", 0, 12).pose(Pose.LIE).cam(c(1, 110, 84, 15, 20, 3.4, 7, 1.15, 1.1));
      burst(7, v(7, -1, 0));
      cut(36).clip("c_19_return", 0, 28).pose(Pose.LIE).cam(c(0, 30, 12, 3.6, 2.6, -0.5, 0.0, 0.95, 0.82).look(1.5));
      art(0, "wheelback", 1.2, null, 11);
      cue(9, "ichi_guard", 1.3);
   }

   /** 20: a blast crushed in one hand, a sword cut in two, and the wind of it takes the street */
   private void stitch() {
      cut(24).clip("c_20_coil", 0, 22).pose(Pose.STAND).cam(c(0, 40, 14, 3.4, 2.4, -0.7, -0.5, 0.95, 0.82).look(1.0));
      title();
      ev(0, Kind.AURA, 1.4, 60);
      art(6, "reiatsu", 5, pt(P), 16);
      cue(0, "release_20", 1.0);
      cut(10).v(v(0), v(2.5), OUT, 0.4).clip("c_20_palm", 0, 2).pose(Pose.STAND).cam(c(0.7, 40, 50, 6, 5, 0.4, 0.4, 1.05, 1.0));
      // all of it, thrown at him
      cut(9).clip("c_20_palm", 2, 6).pose(Pose.STAND).lines(0.7).cam(c(0.4, 76, 88, 8, 6.4, 0.5, 0.5, 1.12, 1.05));
      art(0, "foeblast", 1.2, null, 9);
      cue(0, "ichi_cero", 1.1);
      cut(24).clip("c_20_palm", 6, 17).pose(Pose.STAND).cam(c(0, 34, 10, 2.8, 2.0, 0.1, 0.2, 0.88, 0.72).look(1.4));
      art(0, "crush", 1.15, null, 24);
      art(0, "gale", -0.8, null, 20);
      ev(0, Kind.SHOCK, 4, null, 2, null);
      rumble(0, 1.5, 22);
      cue(0, "ichi_guard", 0.6);
      cue(4, "cine_rumble", 1.1);
      cut(10).clip("c_20_palm", 18, 26).pose(Pose.HURT).cam(c(0, 0, -14, 2.3, 3.2, 0.1, 0.1, 0.8, 0.92).look(1.45));
      flip(0, 4);
      art(0, "crushed", 1.6, null, 14);
      ev(0, Kind.WHITE, 0.4);
      cue(0, "v5_break", 0.8);
      double[][] n = {{0.4, 0, 3}, {4.6, 1.6, 3}, {5, 0, -2.6}};
      for (int i = 0; i < 3; i++) {
         go(7, v(n[i][0], n[i][1], n[i][2]), IO, 0).clip("c_20_stitch", 0, 5).pose(i % 2 == 0 ? Pose.HURT : Pose.SLUMP).lines(0.8).cam(c(0.7, 30 + i * 80, 60 + i * 80, 6.4, 5.8, i % 2 == 0 ? -0.4 : 1.4, 0.6, 1.12, 1.04).roll(i % 2 == 0 ? 7 : -7, 0));
         art(0, "bringer", 1.6, now.actor.a(), 9);
         slam(4, 0.05, 1);
         ev(4, Kind.SLASH, 2, 1);
         cue(0, "ichi_dash", 0.95 + 0.08 * i);
         cue(3, "ichi_slash2", 1.0 + 0.05 * i);
      }
      // he guards. it does not help
      go(16, v(0.9, 1.5, 0), OUT, 0.7).v(v(2.5), v(2.5), L, 0).clip("c_20_cut", 0, 8).pose(Pose.HURT).cam(c(0.3, 40, 24, 4.4, 3.2, -1.0, -0.6, 1.0, 0.84).look(1.3));
      cue(0, "cine_riser", 1.1);
      ev(0, Kind.AURA, 2, 30);
      go(3, v(1.1), IN, 0).clip("c_20_cut", 9, 11).pose(Pose.HURT).lines(1).cam(c(0.6, 90, 90, 4.4, 4.0, 0.2, 0.2, 1.0, 0.94));
      cut(14).clip("c_20_cut", 11, 16).pose(Pose.HURT).cam(c(0.6, 84, 70, 2.8, 2.5, 0.2, 0.3, 0.8, 0.74));
      flip(0, 6);
      slam(0, 0.3, 2);
      art(0, "brokensword", 1, null, 60);
      art(0, "blood", 2.4, null, 1);
      cue(0, "aizen_cut", 0.6);
      cue(0, "v5_clash", 0.7);
      // and then the wind arrives
      cut(8).clip("c_20_cut", 16, 20).pose(Pose.HURT).cam(c(1, 160, 156, 4, 3.6, 0.3, 0.3, 0.95, 0.9));
      cut(36).v(v(2.5), v(13, 0.4, 0), OUT, 1.2).clip("c_20_cut", 20, 26).pose(Pose.TUMBLE, 2).cam(c(0.5, 50, 84, 15, 20, 3, 6, 1.22, 1.15));
      burst(6, v(5));
      art(0, "blackwall", 6.5, v(1.6), 24);
      art(0, "gale", 2.2, null, 26);
      for (int i = 1; i <= 5; i++) { ev(i * 2, Kind.SHOCK, 5 + i * 2.2, v(2.5 + i * 2.6, 1.2, 0), 3, null); boom(i * 2, 3.6, v(2.5 + i * 2.6)); }
      go(36, v(-2), OUT, 0).clip("c_20_coil", 8, 0).pose(Pose.LIE).cam(c(0, 200, 170, 3.8, 3.2, -0.2, 0.2, 0.95, 0.9).look(1.3));
   }

   /** 21: a long one, a short one, and the place where they meet */
   private void crossed() {
      cut(22).clip("c_21_stance", 0, 24).pose(Pose.STAND).cam(c(0, 30, 6, 3.4, 2.4, 0.1, 0.1, 0.95, 0.8).look(1.35));
      title();
      ev(6, Kind.AURA, 1.2, 40);
      ev(6, Kind.SPARKS, 1);
      cue(0, "release_21", 1.0);
      cut(9).v(v(0), pt(P, 1.3, 0, 0), IN, 0).clip("c_21_stance", 24, 24).pose(Pose.STAND).cam(c(0.4, 150, 140, 3.4, 3.0, 0.3, 0.3, 0.95, 0.9));
      // turned aside with the short blade
      cut(13).v(pt(P, 1.3, 0, 0), pt(P, 1.4, 0, 0.5), OUT, 0).clip("c_21_parry", 1, 14).pose(Pose.HURT).cam(c(0.5, 74, 52, 2.6, 2.3, 0.2, 0.3, 0.86, 0.8));
      ev(3, Kind.SPARKS, 2.2);
      ev(3, Kind.SHOCK, 2, null, 2, null);
      rumble(3, 0.8, 6);
      cue(3, "v5_clash", 1.2);
      cut(6).clip("c_21_shear", 1, 6).cam(c(0.5, 170, 166, 2.8, 2.6, 0.2, 0.2, 0.88, 0.84));
      cut(9).v(pt(P, 1.4, 0, 0.5), v(0), OUT, 0).clip("c_21_shear", 7, 14).pose(Pose.HURT).cam(c(0.5, 100, 110, 3, 3.6, 0.2, 0.3, 0.9, 0.95).roll(8, 0));
      slam(0, 0.12, 1.4);
      flip(0, 3);
      ev(0, Kind.SLASH, 2.4, 2);
      cue(0, "ichi_cross", 1.0);
      // left, right, round
      double[][] n = {{-1.9, 0, 0}, {0.4, 0, 2.1}, {2.1, 0, -0.4}, {-0.2, 0, -2.1}, {-2.0, 0, 0.6}, {1.2, 0, 1.8}, {0, 0, -2.0}};
      go(4, v(n[0][0], 0, 0), IN, 0).clip("c_21_dancea", 0, 2).cam(c(0.5, 120, 116, 3.4, 3.2, 0.2, 0.2, 1, 0.98));
      for (int i = 1; i < n.length; i++) {
         go(7, v(n[i][0], 0, n[i][2]), IO, 0).clip(i % 2 == 0 ? "c_21_dancea" : "c_21_danceb", 0, 8).pose(Pose.HURT).lines(0.4).cam(c(0.6, 80 + i * 46, 104 + i * 46, 4.2, 3.8, 0.1 + 0.2 * (i % 3), 0.3, 1.02, 0.96));
         hit(3, 0.03);
         hit(5, 0.02);
         ev(3, Kind.SLASH, 1.8, 1);
         ev(5, Kind.SLASH, 1.1, 1);
         rumble(3, 0.6, 4);
         cue(2, "ichi_slash" + (i % 4 + 1), 1.0);
         cue(5, "aizen_flash", 1.2);
      }
      go(5, v(-1.6), IN, 0).clip("c_uppercut", 1, 6).pose(Pose.SLUMP).cam(c(0.5, 104, 98, 3, 2.7, -0.3, -0.3, 0.92, 0.88));
      cut(16).v(v(0), v(9, 2.6, 0), OUT, 1.8).clip("c_uppercut", 7, 14).pose(Pose.TUMBLE, 1.2).cam(c(0.7, 60, 80, 6, 7.4, 0, 0.6, 1.1, 1.12));
      slam(0, 0.08, 1.3);
      cue(0, "ichi_slash4", 0.9);
      cut(28).clip("c_21_cross", 0, 27).pose(Pose.HURT).cam(c(0, 20, 0, 3.8, 2.3, -0.3, 0.2, 1.0, 0.76).look(1.55));
      ev(0, Kind.AURA, 2, 34);
      art(6, "twins", 0.55, null, 22);
      rumble(6, 0.8, 22);
      cue(0, "cine_riser", 0.95);
      cue(18, "v6_i_cross", 1.0);
      cut(13).clip("c_21_cross", 29, 36).pose(Pose.HURT).lines(0.6).cam(c(0.4, 150, 160, 7, 8.4, 1.4, 2.0, 1.15, 1.2));
      ev(0, Kind.WAVE, 8.5, v(9, 2.0, 0), 12, null);
      ev(0, Kind.WHITE, 0.5);
      rumble(0, 1.7, 12);
      cue(0, "ichi_ultimate", 1.0);
      cut(6).pose(Pose.HURT).cam(c(1, 170, 168, 3, 2.7, 0.1, 0.1, 0.82, 0.78));
      flip(0, 6);
      hit(0, 0.08);
      cut(36).v(v(9, 2.6, 0), v(9, -1.2, 0), IN, 0).clip("c_21_cross", 38, 40).pose(Pose.LIE).cam(c(0.9, 176, 164, 15, 20, 7, 13, 1.12, 1.05));
      burst(8, v(9, 1, 0));
      art(1, "xscar", 18, v(9, 0.5, 0), 36);
      cut(34).clip("c_21_stance", 12, 0).pose(Pose.LIE).turn(-150).cam(c(0, 10, -16, 2.6, 3.8, 0.0, 0.2, 0.86, 0.96).look(1.35));
   }

   /** 22: run him through, run on, and fire while he is still on the blade */
   private void horn() {
      cut(16).clip("c_22_wake", 0, 15).pose(Pose.STAND).cam(c(0, 30, 14, 2.4, 1.4, 0.2, 0.2, 0.84, 0.66).look(1.55));
      title();
      art(0, "mask", 1, null, 20);
      ev(0, Kind.DOME, 1.1, 40);
      cue(0, "ichi_hollow", 0.8);
      cut(18).clip("c_22_wake", 16, 28).pose(Pose.STAND).cam(c(0, -20, -52, 2.8, 4.8, -0.6, 0.0, 1.05, 1.1).look(1.4));
      boom(0, 2.8, pt(P));
      ev(0, Kind.AURA, 2, 50);
      rumble(0, 1.6, 16);
      cue(0, "release_22", 1.0);
      cut(4).a(pt(P), v(-1.5), SNAP, 0).clip("c_22_impale", 0, 4).pose(Pose.HURT).lines(1).cam(c(0.5, 90, 90, 5.4, 4.2, 0.2, 0.2, 1.1, 1.0));
      cue(0, "ichi_lunge", 0.8);
      cut(9).clip("c_22_impale", 4, 10).pose(Pose.HURT).cam(c(0.7, 60, 50, 2.3, 2.0, 0.2, 0.2, 0.78, 0.72));
      slam(0, 0.14, 1.6);
      flip(0, 4);
      art(0, "blood", 3, null, 1);
      cue(0, "aizen_pierce", 0.7);
      double[] f = {-1.5, 4.5, 10.5};
      for (int i = 0; i < 2; i++) {
         cut(12).a(v(f[i]), v(f[i + 1]), L, 0).v(v(f[i] + 1.5, 0.35, 0), v(f[i + 1] + 1.5, 0.35, 0), L, 0).clip("c_22_carry", 0, 24).pose(Pose.HURT).drill().lines(1).cam(c(0.6, i == 0 ? 130 : 20, i == 0 ? 70 : -20, 4.6, 5, -0.2, 0.3, 1.2, 1.25));
         hit(3, 0.03);
         hit(8, 0.03);
         art(3, "blood", 1, null, 1);
         rumble(0, 1.1, 12);
         cue(0, "cine_rumble", 1 + 0.1 * i);
      }
      art(0, "grind", 1.4, null, 12);
      cut(12).v(v(12, 0.35, 0), v(11.9, 1.7, 0), OUT, 0).clip("c_22_hoist", 0, 12).pose(Pose.HELD).cam(c(0.5, 80, 60, 4, 3.4, -0.6, -0.6, 1.0, 0.92).look(1.5));
      cue(0, "ichi_smash", 0.8);
      cut(32).clip("c_22_hoist", 12, 40).pose(Pose.HELD).cam(c(0.4, 200, 128, 4.4, 2.8, -0.7, -0.2, 1.05, 0.8).look(1.7));
      art(0, "orbin", 1.8, null, 34);
      art(0, "storm", 5, v(11), 70);
      ev(0, Kind.DOME, 1.4, 66);
      rumble(4, 1.3, 28);
      cue(0, "v5_i_rey", 0.9);
      cue(0, "cine_riser", 0.7);
      for (int i = 0; i < 4; i++) hit(6 + i * 7, 0.02);
      cut(5).clip("c_22_hoist", 39, 40).cam(c(0, 10, 8, 1.7, 1.5, 0.1, 0.1, 0.68, 0.62).look(1.6));
      flip(0, 5);
      // red outside, black inside, all the way to the horizon
      cut(28).v(v(11.9, 1.7, 0), w(9, 1.2), OUT, 0).clip("c_cannon", 26, 31).pose(Pose.FLY).drill().lines(0.6).cam(c(0.5, 64, 100, 16, 21, 2.4, 4.4, 1.25, 1.3));
      ev(0, Kind.WHITE, 0.9);
      ev(0, Kind.BEAM, 2.7, w(11, 1), 30, null);
      art(0, "cutway", 24, v(11, 1.6, 0), 28);
      rumble(0, 2.2, 28);
      cue(0, "ichi_cero", 0.75);
      cue(0, "cine_boom", 0.7);
      for (int i = 0; i < 4; i++) { hit(3 + i * 6, 0.03); ev(3 + i * 6, Kind.BOOM, 3.4, v(13 + i * 4), 2, null); }
      cut(34).v(w(9, 1.2), w(10, -1.4), IN, 0).pose(Pose.LIE).cam(c(1, 170, 140, 20, 26, 5, 10, 1.2, 1.12));
      burst(8.5, w(10));
      cut(36).clip("c_22_wake", 26, 28).pose(Pose.LIE).cam(c(0, 190, 164, 3.6, 3.0, -0.2, 0.3, 0.95, 0.86).look(1.4));
   }

   /** 23: two swords become one; the new blade breaks, the white falls off it, and the old Zangetsu is still there */
   private void fate() {
      cut(24).clip("c_23_stance", 0, 26).pose(Pose.STAND).cam(c(0, 164, 210, 3.8, 2.6, 0.2, 0.2, 0.95, 0.84).look(1.4));
      title();
      ev(0, Kind.AURA, 1.4, 60);
      cue(0, "release_23", 1.0);
      cut(26).clip("c_23_fuse", 0, 17).pose(Pose.STAND).cam(c(0, 26, 4, 3.0, 2.2, 0.0, 0.2, 0.92, 0.78).look(1.5));
      art(0, "fuse", 1, null, 20);
      art(18, "reiatsu", 5, pt(P), 14);
      cue(0, "cine_riser", 0.8);
      cue(16, "v5_clash", 1.4);
      cut(10).clip("c_23_fuse", 17, 25).pose(Pose.STAND).cam(c(0, 150, 160, 5, 6.4, -0.6, 0.2, 1.1, 1.18).look(1.8));
      ev(0, Kind.PILLAR, 1.6, pt(P), 26, null);
      cut(18).v(v(0), v(9, 1, 0), OUT, 0).clip("c_23_fuse", 26, 34).pose(Pose.FLY).lines(0.8).cam(c(0.5, 60, 88, 13, 16, 2, 3.6, 1.22, 1.2));
      art(0, "bigmoon", 7.5, v(13, 1.2, 0), 11);
      art(0, "gouge", 1.8, pt(P, 1.5, 0, 0), 15);
      ev(0, Kind.WHITE, 0.6);
      slam(2, 0.2, 2);
      flip(1, 4);
      rumble(0, 2, 18);
      cue(0, "ichi_ultimate", 0.7);
      cue(1, "cine_boom", 0.8);
      boom(12, 4.5, v(13));
      cut(18).v(v(9, 1, 0), v(8), IN, 0).clip("c_23_stance", 10, 20).pose(Pose.KNEEL).cam(c(1, 150, 120, 5, 4, 0.4, 0.6, 1.0, 0.92));
      go(10, v(6.6, 0, 1.2), SNAP, 0).v(v(8), v(8, 0, 1.2), OUT, 0).clip("c_23_break", 0, 5).pose(Pose.STAND).lines(0.8).cam(c(0.5, 88, 86, 4.2, 3.0, 0.2, 0.2, 1.0, 0.92));
      cue(0, "ichi_dash", 0.8);
      // it breaks on him, and time stops to look
      cut(34).clip("c_23_break", 5, 33).pose(Pose.HURT).cam(c(0.5, 84, 200, 2.8, 2.6, 0.3, 0.5, 0.84, 0.78).look(1.35));
      art(0, "shatter", 1.7, v(7.5, 1.4, 1.2), 90);
      ev(0, Kind.WHITE, 0.5);
      ev(0, Kind.DOME, 1.4, 90);
      flip(0, 3);
      hit(0, 0.05);
      cue(0, "v5_break", 0.7);
      cue(8, "cine_riser", 0.7);
      art(12, "whiteshell", 1, null, 30);
      cue(16, "v5_i_true", 1.0);
      cut(7).clip("c_23_break", 34, 40).pose(Pose.HURT).cam(c(0, 30, 24, 2.0, 1.7, 0.1, 0.1, 0.74, 0.68).look(1.5));
      art(0, "orb", 0.5, null, 7);
      cut(5).a(v(6.6, 0, 1.2), v(12.5, 0, -0.6), SNAP, 0).clip("c_23_true", 0, 4).pose(Pose.HURT).lines(1).cam(c(0.5, 94, 92, 8, 8, 0.6, 0.6, 1.1, 1.08));
      art(2, "cutup", 14, v(8, 1.4, 1.2), 44);
      cue(2, "aizen_unsheathe", 0.6);
      cut(30).clip("c_23_true", 5, 26).away().pose(Pose.HURT).cam(c(0.2, 10, -6, 3.2, 4.4, 0.2, 0.5, 0.86, 1.0).look(1.3));
      art(4, "glass", 9, v(9, 2.6, 1.2), 34);
      slam(4, 0.25, 1.6);
      cue(4, "v5_break", 0.6);
      cue(14, "mirror_shift", 0.6);
      cue(22, "mirror_shift", 0.8);
      cut(5).cam(c(1, 176, 174, 3, 2.8, 0.2, 0.2, 0.8, 0.76));
      flip(0, 5);
      cut(36).v(v(8, 0, 1.2), v(8, -1.6, 1.2), OUT, 0).pose(Pose.LIE).cam(c(1, 60, 26, 16, 23, 4, 9, 1.18, 1.1));
      burst(8.5, v(8, 0, 1.2));
      art(0, "shatter", 6, v(8, 3, 1.2), 40);
      cut(34).clip("c_23_stance", 10, 26).pose(Pose.LIE).away().cam(c(0, 0, 24, 2.7, 3.6, 0.0, 0.2, 0.86, 0.95).look(1.4));
   }

   /** 24: a red moon goes dark, his shadows strike a moment late, his blood holds, and a black crescent is left in the sky */
   private void blackSun() {
      cut(34).clip("c_24_summon", 0, 34).pose(Pose.STAND).cam(c(0, 160, 176, 4.0, 5.2, -1.6, -2.4, 1.15, 1.25).look(2.9));
      title();
      ev(0, Kind.DOME, 1.35, 290);
      art(6, "eclipse", 3.4, v(16, 20, 0), 190);
      ev(0, Kind.AURA, 1.8, 50);
      rumble(6, 0.8, 26);
      cue(0, "release_24", 1.0);
      cue(6, "aizen_field", 0.5);
      // where he walks the ground burns black
      go(20, v(-2.4), L, 0).clip("c_walk", 0, 20).pose(Pose.STAND).cam(c(0, 40, 14, 3.0, 2.4, -0.9, -0.6, 0.95, 0.84).look(0.9));
      art(0, "prints", 1, null, 20);
      cue(4, "aizen_step", 0.6);
      cue(14, "aizen_step", 0.6);
      double[][] n = {{1.8, 1.6}, {-1.4, 2.0}, {0.4, -2.2}};
      for (int i = 0; i < 3; i++) {
         cut(i == 0 ? 6 : 5).a(now.actor.b(), v(n[i][0], 0, n[i][1]), SNAP, 0).clip("c_24_cross", i % 2 == 0 ? 0 : 9, i % 2 == 0 ? 7 : 16).pose(Pose.HURT).lines(1).cam(c(0.6, 90 + i * 70, 80 + i * 70, 5, 4.4, 0.3, 0.3, 1.08, 1.0));
         ev(3, Kind.SLASH, 2.6, 1);
         slam(3, 0.03, 1);
         cue(0, "ichi_dash", 0.8 + 0.1 * i);
         cue(3, "ichi_slash" + (i + 1), 0.8);
      }
      // he has finished. they have not
      go(24, v(-4), OUT, 0).clip("c_24_cross", 14, 18).away().pose(Pose.HURT).cam(c(0.9, 30, 120, 7.4, 6.0, 2.4, 1.2, 1.12, 1.0));
      for (int i = 0; i < 4; i++) { art(i * 5, "clones", 7, v(0), 9); slam(3 + i * 5, 0.035, 1.2); ev(3 + i * 5, Kind.SLASH, 2.8, 4); cue(2 + i * 5, "ichi_slash" + (4 - i), 0.7); }
      cut(9).clip("c_24_pull", 0, 8).turn(0).pose(Pose.SLUMP).cam(c(0, 160, 150, 3.4, 3.0, 0.3, 0.3, 0.95, 0.88).look(1.5));
      cut(24).v(v(0), v(0, 2.6, 0), OUT, 0).clip("c_24_pull", 9, 18).pose(Pose.HELD).cam(c(0.7, 60, 96, 6.4, 5.4, -0.8, -1.2, 1.12, 1.0));
      art(0, "bloodchains", 0.13, null, 92);
      slam(4, 0.05, 1.2);
      flip(4, 4);
      cue(0, "aizen_binding", 0.6);
      cue(3, "hook", 0.6);
      cue(6, "v5_i_last", 1.0);
      cut(18).clip("c_24_pull", 18, 30).pose(Pose.HELD).cam(c(1, 176, 160, 3.4, 3.0, 0.2, 0.2, 0.9, 0.84));
      rumble(4, 0.9, 12);
      cue(4, "motor", 0.4);
      hit(10, 0.04);
      cut(28).clip("c_24_moon", 0, 12).pose(Pose.HELD).cam(c(0, 30, 6, 4.4, 2.6, -0.4, 0.1, 1.05, 0.8).look(1.4));
      ev(0, Kind.AURA, 2.2, 36);
      art(0, "clonesin", 9, null, 24);
      cue(0, "cine_riser", 0.6);
      rumble(6, 0.8, 22);
      cut(14).clip("c_24_moon", 13, 18).pose(Pose.HELD).lines(0.8).cam(c(0.4, 60, 84, 12, 15, 0.8, 2.4, 1.2, 1.25));
      art(0, "bigmoon", 7.5, v(1, 2.6, 0), 6);
      ev(0, Kind.WHITE, 0.6);
      rumble(0, 2, 14);
      cue(0, "ichi_ultimate", 0.6);
      cue(0, "cine_boom", 0.6);
      hit(5, 0.08);
      cut(6).pose(Pose.HURT).cam(c(1, 170, 168, 3, 2.7, 0.1, 0.1, 0.82, 0.78));
      flip(0, 6);
      cut(44).v(v(0, 2.6, 0), v(0, -1.4, 0), IN, 0).clip("c_24_moon", 18, 30).pose(Pose.LIE).cam(c(0.9, 160, 176, 20, 27, 3, 6, 1.25, 1.18).look(4));
      burst(9, v(0));
      art(2, "hang", 7.5, v(6, 6, 0), 84);
      for (int i = 0; i < 6; i++) ev(3 + i, Kind.PILLAR, 0.8, v(9 * Math.cos(i * 1.047), 0, 9 * Math.sin(i * 1.047)), 26, null);
      cut(40).clip("c_24_summon", 6, 0).pose(Pose.LIE).cam(c(0, 200, 176, 4.4, 5.0, -1.0, -1.4, 1.05, 1.1).look(2.2));
   }

   // ================================================================== THE GUARDIAN OF MIRRORS
   private static Pt pane(int i, int n, double d, double u) { double a = i * Math.PI * 2 / n; return v(Math.cos(a) * d, u, Math.sin(a) * d); }

   /** 31: eight panes, and he is in all of them */
   private void cage() {
      cut(26).clip("c_31_open", 0, 26).pose(Pose.STAND).cam(c(0.5, 160, 130, 9, 11, 3.4, 5, 1.1, 1.1));
      title();
      art(4, "mirrors", 8, v(0), 171);
      cue(0, "mirror_shift", 0.8);
      cue(10, "mirror_shift", 1.0);
      cut(22).a(pt(P), v(-6), IO, 0).clip("c_walk", 0, 20).pose(Pose.STAND).cam(c(1, 20, 60, 3.4, 3.0, 0.3, 0.3, 1.0, 0.95).look(1.4));
      ev(20, Kind.WHITE, 0.2);
      art(6, "images", 8, v(0), 30);
      cue(18, "mirror_shift", 1.4);
      // out of one, through him, into another
      int[] at = {4, 0, 3, 6, 2, 5, 1, 4};
      for (int i = 0; i < 7; i++) {
         cut(8).a(pane(at[i], 8, 6, 1.4 + (i % 3) * 0.5), pane(at[i + 1], 8, 6, 1.4 + ((i + 1) % 3) * 0.5), IO, 0).clip("c_31_pierce", 0, 8).pose(i % 2 == 0 ? Pose.HURT : Pose.SLUMP).lines(0.7).cam(c(0.8, 30 + i * 67, 50 + i * 67, 4.8, 4.4, 0.3 + 0.5 * (i % 2), 0.4, 1.1, 1.04));
         ev(0, Kind.SHOCK, 1.8, now.actor.a(), 2, null);
         slam(4, 0.035, 0.9);
         ev(4, Kind.SLASH, 1.8, 1);
         cue(0, "mirror_shift", 1.1 + 0.05 * i);
         cue(3, "aizen_thrust", 1.1);
      }
      // now only light: from pane to pane, and always across him
      cut(11).a(v(-9.5)).clip("c_31_snap", 0, 10).pose(Pose.HELD).cam(c(0, 40, 16, 2.8, 2.2, 0.1, 0.2, 0.9, 0.78).look(1.45));
      for (int r = 0; r < 2; r++) {
         cut(18).clip("c_31_snap", 10, 12).pose(Pose.HELD).v(v(0), v(0, 0.8, 0), OUT, 0).cam(c(1, 30 + r * 90, 80 + r * 90, r == 0 ? 8 : 4.8, r == 0 ? 7 : 4.0, r == 0 ? 5 : 0.4, r == 0 ? 3 : 0.3, 1.1, 1.0));
         if (r > 0) now.v(v(0, 0.8, 0));
         for (int i = 0; i < 6; i++) { ev(i * 3, Kind.RODS, i + r * 6, v(0, 1.7, 0), 38 - r * 18 - i * 3, null); hit(i * 3, 0.018); cue(i * 3, "aizen_ray", 1.1 + 0.06 * i); }
         rumble(0, 0.8, 18);
      }
      cut(14).clip("c_31_snap", 12, 14).pose(Pose.HURT).cam(c(0, 8, 4, 1.9, 1.5, 0.1, 0.1, 0.72, 0.64).look(1.55));
      cue(8, "hook", 1.8);
      flip(9, 5);
      cut(34).v(v(0, 0.8, 0), v(0, -1.2, 0), IN, 0).clip("c_31_snap", 14, 24).pose(Pose.LIE).cam(c(1, 120, 80, 14, 19, 3, 7, 1.15, 1.1));
      for (int i = 0; i < 8; i++) art(0, "shatter", 1.7, pane(i, 8, 5.4, 2.6), 40);
      burst(6.5, v(0));
      cue(0, "v5_break", 0.6);
      cue(3, "v5_break", 0.9);
      cut(34).clip("c_31_open", 10, 0).pose(Pose.LIE).turn(160).cam(c(0, 4, 26, 2.8, 3.8, 0, 0.2, 0.86, 0.96).look(1.45));
   }

   /** 32: a corridor with no end, because its end is its beginning */
   private void hall() {
      cut(26).clip("c_32_veil", 0, 26).pose(Pose.STAND).cam(c(0, 30, 10, 3.4, 2.4, 0.1, 0.2, 0.95, 0.8).look(1.45));
      title();
      ev(0, Kind.AURA, 1, 40);
      cue(0, "mirror_shift", 0.6);
      cut(18).a(pt(P)).clip("c_32_veil", 26, 30).pose(Pose.STAND).cam(c(1, 160, 176, 9, 7, 4.4, 2.2, 1.15, 1.1));
      art(0, "corridor", 15, v(0), 172);
      ev(0, Kind.DOME, 1.1, 165);
      cue(2, "mirror_shift", 0.8);
      cue(8, "mirror_shift", 1.0);
      // he falls along it, again and again, a little faster every time
      int[] len = {19, 15, 12, 10, 8, 8};
      for (int i = 0; i < 6; i++) {
         double s = i % 2 == 0 ? 2.0 : -2.0;
         cut(len[i]).a(v(4 + i % 3 * 3, 0, s)).v(v(-3, 0.6, 0), v(15, 0.6, 0), L, 0.4).clip("c_32_side", 0, 9).pose(Pose.TUMBLE, 1.2).lines(0.4 + 0.1 * i)
            .cam(i % 3 == 1 ? c(1, 2, 4, 5, 4.6, 0.4, 0.4, 1.15, 1.2) : i % 3 == 2 ? c(0.4, 90, 90, 3.0, 2.8, 0.2, 0.2, 1.1, 1.1) : c(1, 176, 178, 4.6, 5.4, 0.4, 0.3, 1.15, 1.2));
         ev(0, Kind.SHOCK, 2.4, v(-3, 1.4, 0), 2, null);
         ev(0, Kind.WHITE, 0.12);
         int mid = len[i] / 2;
         art(1, "images", 6, v(6), len[i]);
         hit(mid, 0.04);
         ev(mid, Kind.SLASH, 2.2, 2);
         rumble(mid, 0.6, 4);
         cue(0, "mirror_shift", 0.9 + 0.12 * i);
         cue(mid, "aizen_flash", 1 + 0.08 * i);
      }
      // a hand comes out of the last pane
      cut(8).a(v(13.2)).v(v(-3, 0.6, 0), v(12.1, 0.4, 0), L, 0).clip("c_32_seize", 0, 1).pose(Pose.FLY).lines(1).cam(c(1, 30, 24, 4.6, 3.4, 0.3, 0.3, 1.2, 1.0).await());
      cut(19).clip("c_32_seize", 1, 18).pose(Pose.HELD).cam(c(0.5, 70, 44, 2.4, 1.9, 0.3, 0.3, 0.84, 0.72).look(1.55));
      slam(0, 0.06, 1.1);
      cue(0, "aizen_pull", 0.8);
      cue(6, "cine_riser", 1.1);
      cut(16).clip("c_32_seize", 19, 26).pose(Pose.HURT).cam(c(0.6, 100, 90, 2.6, 2.3, 0.1, 0.1, 0.86, 0.76));
      slam(1, 0.12, 1.4);
      art(1, "blood", 2, null, 1);
      cue(1, "aizen_pierce", 0.8);
      flip(11, 5);
      go(34, v(16), OUT, 0).v(v(12.1, 0.4, 0), v(11, -1.2, 0), OUT, 0).clip("c_32_seize", 26, 26).pose(Pose.LIE).cam(c(0.9, 60, 96, 15, 20, 3.4, 7, 1.15, 1.1));
      for (int i = 0; i < 5; i++) for (int s = -1; s <= 1; s += 2) art(i, "shatter", 1.6, v(i * 3.4, 2.4, s * 1.8), 40);
      burst(6.8, v(11));
      cue(0, "v5_break", 0.7);
      cut(34).clip("c_32_veil", 12, 30).pose(Pose.LIE).cam(c(0, 200, 176, 3.4, 2.6, 0.1, 0.2, 0.9, 0.8).look(1.45));
      art(24, "shatter", 0.8, v(16, 1.2, 0), 16);
   }

   /** 33: he does not move from his place; the crown does */
   private void crownfall() {
      cut(28).clip("c_33_decree", 0, 28).pose(Pose.STAND).cam(c(0, 24, -14, 4.6, 5.6, -1.5, -1.6, 1.1, 1.18).look(2.0));
      title();
      art(6, "crown", 5.2, v(0, 14, 0), 130);
      ev(0, Kind.PILLAR, 0.9, pt(P), 26, null);
      ev(0, Kind.DOME, 1, 180);
      cue(0, "aizen_seal", 0.6);
      cue(8, "cine_riser", 0.6);
      cut(8).clip("c_33_brace", 0, 8).v(v(0), pt(P, 1.2, 0, 0), IN, 0).pose(Pose.STAND).cam(c(0.5, 90, 86, 5, 4, 0.2, 0.2, 1.05, 0.95));
      cut(16).clip("c_33_brace", 8, 20).v(pt(P, 1.2, 0, 0), v(4.5), OUT, 1).pose(Pose.TUMBLE, 1).cam(c(0.2, 70, 60, 3.4, 4, 0.1, 0.3, 0.92, 1.0));
      ev(0, Kind.SHOCK, 4, null, 2, null);
      slam(0, 0.06, 1.3);
      cue(0, "ichi_deflect", 0.7);
      cut(6).clip("c_33_decree", 8, 12).v(v(4.5), v(4), OUT, 0).pose(Pose.KNEEL).cam(c(0, 12, 8, 2.2, 1.9, 0, 0, 0.8, 0.74).look(1.5));
      // five judgements
      for (int i = 0; i < 2; i++) {
         cut(17).clip("c_33_decree", 14, 28).pose(Pose.KNEEL).cam(c(1, 40 + i * 100, 70 + i * 100, 8 - i * 3, 7 - i * 3, 3 - i * 2.6, 2 - i * 1.6, 1.12, 1.0));
         if (i == 0) art(0, "spears", 6, v(4), 96);
         for (int j = 0; j < 3; j++) { slam(3 + j * 5, 0.035, 1.2); ev(3 + j * 5, Kind.BOOM, 2.4, v(4 + Math.cos(i * 3 + j * 2) * 1.6, 0, Math.sin(i * 3 + j * 2) * 1.6), 1, null); cue(3 + j * 5, "aizen_pierce", 0.6 + 0.05 * (i * 3 + j)); }
      }
      cut(16).clip("c_33_verdict", 0, 13).v(v(4), v(0), IO, 0).pose(Pose.KNEEL).cam(c(0, 170, 184, 3.2, 2.6, -0.6, -0.4, 0.95, 0.86).look(1.7));
      cue(0, "cine_riser", 0.8);
      cut(15).clip("c_33_verdict", 14, 20).pose(Pose.KNEEL).cam(c(1, 50, 60, 13, 12, 0.6, 0.8, 1.2, 1.25).look(3));
      art(0, "crownfall", 5.2, v(0), 58);
      cue(0, "cine_sonic", 0.6);
      cut(24).clip("c_33_verdict", 20, 26).pose(Pose.LIE).cam(c(1, 60, 130, 10, 7, 2.4, 4.4, 1.15, 1.0));
      slam(0, 0.14, 2.2);
      boom(0, 5.6, v(0));
      ev(0, Kind.WHITE, 0.5);
      art(2, "gravity", 2.2, null, 22);
      rumble(1, 1.8, 22);
      cue(0, "crash", 0.55);
      cue(6, "aizen_pressure", 0.7);
      for (int i = 0; i < 4; i++) hit(5 + i * 5, 0.03);
      cut(14).clip("c_fist", 0, 8).pose(Pose.LIE).cam(c(0, 10, 4, 2.0, 1.6, 0.1, 0.1, 0.74, 0.66).look(1.5));
      flip(9, 5);
      cue(8, "aizen_collapse", 1.0);
      cut(36).clip("c_33_brace", 10, 20).v(v(0), v(0, -1.8, 0), OUT, 0).pose(Pose.LIE).cam(c(1, 150, 120, 16, 22, 4, 9, 1.18, 1.1));
      burst(8, v(0));
      art(0, "shatter", 6, v(0, 2, 0), 40);
      cut(32).clip("c_33_brace", 6, 20).pose(Pose.LIE).cam(c(0, 28, 6, 3.8, 2.8, -0.4, 0.0, 0.95, 0.82).look(1.45));
   }

   // ================================================================== AIZEN
   /** 41: since when did you think that was him? */
   private void illusion() {
      cut(28).clip("c_41_show", 0, 28).pose(Pose.STAND).cam(c(0, 20, 4, 2.8, 1.8, 0.2, 0.2, 0.86, 0.7).look(1.5));
      title();
      art(6, "ripple", 7, pt(P), 100);
      cue(4, "aizen_voice_hypnosis", 1.0);
      cue(0, "aizen_hypnosis", 0.8);
      cut(9).v(v(0), pt(P, 0.9, 0, 0), IN, 0).clip("c_41_show", 28, 28).pose(Pose.STAND).lines(0.5).cam(c(0.6, 100, 90, 5, 3.6, 0.2, 0.2, 1.05, 0.95));
      // it works. of course it does
      cut(20).clip("c_41_pierced", 0, 20).pose(Pose.STAND).cam(c(0.4, 80, 50, 2.5, 1.9, 0.2, 0.2, 0.82, 0.72).look(1.45));
      art(1, "blood", 2, pt(P, 0.2, 1.2, 0), 1);
      flip(1, 4);
      cue(1, "aizen_pierce", 0.9);
      cut(22).hide().clip("c_41_pierced", 20, 20).pose(Pose.STAND).cam(c(1, 176, 150, 2.6, 3.2, 0.3, 0.3, 0.84, 0.92));
      art(0, "shatter", 1.9, pt(P, 0, 1.1, 0), 40);
      ev(0, Kind.WHITE, 0.3);
      ev(0, Kind.DOME, 1.3, 120);
      cue(0, "v5_break", 0.9);
      cue(8, "aizen_veil", 0.8);
      // nine of him, and the water is quite still
      cut(34).hide().v(pt(P, 0.9, 0, 0), v(0), IO, 0).pose(Pose.HURT).cam(c(1, 40, 190, 7.4, 6.4, 0.8, 1.6, 1.12, 1.05));
      art(0, "ripple", 9, v(0), 130);
      art(0, "images", 9, v(0), 26);
      art(12, "images", 9, v(0), 26);
      cue(0, "aizen_doubles", 1.0);
      cut(24).a(v(1.9)).clip("c_41_iai", 0, 11).pose(Pose.HURT).cam(c(0.4, 210, 192, 3.6, 2.4, 0.2, 0.3, 0.92, 0.78).look(1.5));
      cue(2, "aizen_voice_counter", 1.0);
      cut(4).a(v(1.9), v(-3.4), SNAP, 0).clip("c_41_iai", 12, 15).pose(Pose.HURT).cam(c(0.5, 90, 90, 6, 6, 0.4, 0.4, 1.0, 1.0));
      art(1, "cutway", 7, v(0, 1.2, 0), 16);
      cue(0, "aizen_unsheathe", 1.0);
      cut(30).clip("c_41_iai", 15, 32).away().pose(Pose.HURT).cam(c(0.2, 186, 176, 2.8, 3.4, 0.3, 0.3, 0.84, 0.9).look(1.45));
      cut(6).clip("c_41_iai", 32, 34).away().pose(Pose.HURT).cam(c(1, 20, 18, 2.8, 2.6, 0.2, 0.2, 0.8, 0.76));
      cue(0, "aizen_unsheathe", 1.5);
      cut(26).v(v(0), v(0, 0, 0), L, 0).away().pose(Pose.KNEEL).cam(c(0.7, 150, 120, 4.4, 5.6, 0.3, 1.2, 1.0, 1.05));
      flip(0, 6);
      ev(0, Kind.END, 1);
      ev(0, Kind.SLASH, 5, 14);
      ev(0, Kind.SHOCK, 6, null, 0, null);
      art(0, "blood", 5, null, 1);
      art(4, "blood", 3, null, 1);
      art(0, "shatter", 3.4, v(0, 1.4, 0), 40);
      rumble(0, 1.3, 14);
      cue(0, "aizen_cut", 0.6);
      go(40, v(-7), L, 0).clip("c_walk", 0, 40).away().pose(Pose.LIE).cam(c(0, 176, 168, 2.8, 4.2, 0.1, 0.4, 0.86, 0.98).look(1.45));
      for (int i = 0; i < 4; i++) art(i * 10, "step", 1.8, v(-3.4 - i * 0.9), 18);
   }

   /** 42: the glasses, one finger, one stroke; then he leaves by the sky */
   private void betrayal() {
      cut(20).clip("c_42_glasses", 0, 14).pose(Pose.STAND).cam(c(0, 14, 0, 2.2, 1.4, 0.2, 0.2, 0.78, 0.62).look(1.6));
      title();
      cue(2, "aizen_veil", 0.9);
      cut(16).clip("c_42_glasses", 14, 26).pose(Pose.STAND).cam(c(0, -10, -26, 2.0, 2.8, 0.1, 0.1, 0.8, 0.9).look(1.55));
      art(4, "shatter", 0.45, pt(P, 0.4, 1.5, -0.2), 20);
      cue(4, "v5_break", 1.6);
      // everything the other one has
      cut(10).v(v(0), pt(P, 1.6, 0, 0), IN, 0).clip("c_42_finger", 0, 3).pose(Pose.STAND).lines(0.8).cam(c(0.5, 104, 92, 5.4, 3.8, 0.2, 0.2, 1.1, 0.98));
      cue(0, "dash", 1.0);
      cut(34).clip("c_42_finger", 4, 26).pose(Pose.HURT).cam(c(0.35, 80, 30, 2.6, 1.7, 0.3, 0.3, 0.84, 0.66).look(1.5));
      flip(0, 4);
      ev(0, Kind.SHOCK, 6, null, 2, null);
      ev(0, Kind.WHITE, 0.4);
      art(0, "gale", -0.9, null, 26);
      for (int i = 0; i < 3; i++) ev(1 + i * 2, Kind.BOOM, 2.2 + i * 0.7, pt(P, -3.4 - i * 3, 0, 0), 1, null);
      rumble(0, 1.6, 16);
      cue(0, "aizen_guard", 0.7);
      cue(0, "cine_boom", 1.0);
      cue(16, "aizen_voice_counter", 1.0);
      cut(12).clip("c_42_finger", 27, 32).pose(Pose.HURT).cam(c(1, 160, 150, 2.4, 2.1, 0.2, 0.2, 0.8, 0.74));
      cut(6).clip("c_42_cut", 0, 5).pose(Pose.HURT).cam(c(0.5, 90, 88, 3.6, 3.4, 0.2, 0.2, 0.95, 0.92));
      cue(4, "aizen_unsheathe", 0.9);
      cut(30).clip("c_42_cut", 6, 24).pose(Pose.HURT).cam(c(0.5, 88, 60, 3.4, 3.0, 0.2, 0.4, 0.92, 0.84));
      flip(0, 6);
      art(0, "cutside", 7, pt(P, 1.6, 1.1, 0), 22);
      slam(0, 0.5, 1.4);
      art(0, "blood", 3.4, null, 1);
      cue(0, "aizen_cut", 0.7);
      cut(28).pose(Pose.KNEEL).cam(c(0.7, 150, 128, 3.6, 4.6, 0.3, 0.8, 0.95, 1.0));
      ev(2, Kind.END, 1);
      art(2, "blood", 3, null, 1);
      ev(2, Kind.SHOCK, 4, null, 0, null);
      cue(4, "aizen_voice_seal", 0.9);
      cut(26).a(pt(P), v(4.6, 0, 1.2), L, 0).away().clip("c_walk", 0, 26).pose(Pose.LIE).cam(c(0, 0, 10, 3, 3.6, 0.1, 0.0, 0.9, 1.0).look(1.4));
      // the light comes for him
      cut(46).a(v(4.6, 0, 1.2), v(4.6, 7, 1.2), IO, 0).clip("c_42_ascend", 0, 46).pose(Pose.LIE).cam(c(0, 200, 160, 6.4, 7.6, -1.2, -2.6, 1.15, 1.2).look(1.4));
      art(0, "negacion", 1, v(4.6, 0, 1.2), 86);
      boom(0, 1.6, v(4.6, 0, 1.2));
      ev(0, Kind.WHITE, 0.5);
      rumble(0, 0.9, 20);
      cue(0, "aizen_field", 1.1);
      cue(8, "release_23", 0.8);
      cut(34).a(v(4.6, 7, 1.2), v(4.6, 11, 1.2), L, 0).clip("c_42_ascend", 46, 60).pose(Pose.LIE).cam(c(0, 150, 170, 3.0, 2.3, -0.6, -0.4, 0.92, 0.8).look(1.6));
      now.a(v(4.6, 7, 1.2), v(4.6, 11, 1.2), L, 0);
   }

   /** 43: the whole incantation */
   private void coffin() {
      go(30, v(-7), L, 0).clip("c_walk", 0, 30).pose(Pose.KNEEL).cam(c(0, 16, -8, 3.4, 2.4, 0.1, 0.2, 0.92, 0.78).look(1.45));
      title();
      art(0, "gravity", 1.6, null, 62);
      ev(0, Kind.AURA, 1.2, 60);
      hit(8, 0.04);
      cue(0, "aizen_voice_pressure", 1.0);
      cue(4, "aizen_pressure", 0.8);
      cut(22).clip("c_43_palm", 0, 22).pose(Pose.KNEEL).cam(c(1, 60, 90, 3.4, 4.6, 0.3, 1.0, 0.92, 1.05));
      now.pose(Pose.LIE);
      slam(8, 0.08, 1.2);
      ev(8, Kind.BOOM, 3.4, v(0), 0, null);
      rumble(8, 1.4, 14);
      cue(8, "crash", 0.7);
      cut(48).clip("c_43_chant", 0, 48).v(v(0), v(0, 1.3, 0), IO, 0).pose(Pose.HELD).cam(c(0, 170, 24, 4.0, 2.2, 0.4, 0.2, 1.0, 0.74).look(1.5));
      art(0, "runes", 2.6, v(-7), 66);
      art(8, "runes", 4.4, v(0), 60);
      ev(0, Kind.DOME, 1.45, 190);
      ev(0, Kind.AURA, 1.8, 60);
      rumble(10, 0.5, 38);
      cue(0, "aizen_voice_coffin", 1.0);
      cue(6, "aizen_field", 0.7);
      cue(20, "cine_riser", 0.6);
      cut(28).clip("c_43_chant", 48, 60).pose(Pose.HELD).cam(c(1, 40, 80, 10, 13, -0.4, 1.4, 1.15, 1.1).look(2.4));
      ev(0, Kind.COFFIN, 1, v(0), 88, null);
      rumble(0, 1.3, 28);
      cue(0, "aizen_coffin", 0.85);
      cut(36).pose(Pose.HELD).cam(c(1, 200, 280, 9, 7.6, 4.2, 1.2, 1.1, 0.95).look(2.2));
      for (int i = 0; i < 8; i++) { ev(2 + i * 4, Kind.RODS, i, v(0, 2.6, 0), 60 - i * 4, null); hit(2 + i * 4, 0.035); rumble(2 + i * 4, 0.8, 4); cue(2 + i * 4, "aizen_pierce", 0.7 + i * 0.05); }
      cut(18).clip("c_43_crush", 0, 16).cam(c(0, 10, 2, 2.2, 1.5, 0.2, 0.2, 0.76, 0.62).look(1.55));
      cue(9, "aizen_collapse", 0.7);
      flip(12, 6);
      cut(36).clip("c_43_crush", 16, 22).v(v(0, 1.3, 0), v(0, -1.7, 0), IN, 0).pose(Pose.LIE).cam(c(1, 140, 110, 17, 23, 4, 9, 1.18, 1.1));
      burst(8, v(0));
      go(36, v(-9), L, 0).clip("c_walk", 0, 36).away().pose(Pose.LIE).cam(c(0, 180, 168, 2.8, 4.0, 0.1, 0.4, 0.86, 0.96).look(1.45));
   }

   /** 44: a wall that will not break, a man who was never there, and a blade through the back */
   private void kido() {
      cut(20).clip("c_41_show", 0, 18).pose(Pose.STAND).cam(c(0, 24, 6, 2.6, 1.7, 0.2, 0.2, 0.84, 0.7).look(1.5));
      title();
      art(6, "ripple", 6, pt(P), 90);
      cue(0, "aizen_hypnosis", 0.8);
      // Danku
      cut(8).v(v(0), pt(P, 2.4, 0, 0), IN, 0).clip("c_43_palm", 0, 5).pose(Pose.STAND).lines(0.6).cam(c(0.5, 100, 90, 5.4, 4.2, 0.2, 0.2, 1.05, 0.98));
      cut(22).clip("c_43_palm", 5, 8).pose(Pose.HURT).cam(c(0.5, 88, 56, 4.4, 3.4, 0.3, 0.4, 0.98, 0.88));
      art(0, "danku", 1, null, 26);
      ev(2, Kind.SHOCK, 4, null, 2, null);
      ev(2, Kind.SPARKS, 2);
      rumble(2, 1.2, 12);
      cue(0, "aizen_guard", 0.8);
      cue(2, "v5_clash", 0.8);
      cut(15).v(pt(P, 2.4, 0, 0), v(0), OUT, 0.3).clip("c_44_polite", 0, 12).pose(Pose.SLUMP).cam(c(0.5, 60, 72, 4.6, 5, 0.3, 0.4, 1.0, 1.02));
      // he gets him at last
      cut(8).v(v(0), pt(P, 0.9, 0, 0), IN, 0).clip("c_44_polite", 12, 14).pose(Pose.STAND).lines(0.7).cam(c(0.5, 110, 96, 4.6, 3.4, 0.2, 0.2, 1.05, 0.95));
      cut(16).clip("c_41_pierced", 0, 16).pose(Pose.STAND).cam(c(0.4, 80, 56, 2.5, 2.0, 0.2, 0.2, 0.82, 0.74).look(1.45));
      art(1, "blood", 2, pt(P, 0.2, 1.2, 0), 1);
      flip(1, 3);
      cue(1, "aizen_pierce", 0.9);
      cut(14).hide().pose(Pose.STAND).cam(c(1, 176, 150, 2.6, 3.2, 0.3, 0.3, 0.84, 0.92));
      art(0, "shatter", 1.9, pt(P, 0, 1.1, 0), 40);
      ev(0, Kind.DOME, 1.3, 190);
      cue(0, "v5_break", 0.9);
      cue(4, "aizen_doubles", 0.9);
      // only the footsteps
      cut(30).hide().v(pt(P, 0.9, 0, 0), v(0), OUT, 0).pose(Pose.STAND).cam(c(1, 40, 120, 5.4, 3.6, 1.6, 0.4, 1.05, 0.9));
      double[][] n = {{-3.4, 1.4}, {-1.6, 2.6}, {0.8, 2.6}, {2.2, 1.2}, {1.8, -0.6}};
      for (int i = 0; i < 5; i++) { art(i * 6, "step", 1.3, v(n[i][0], 0, n[i][1]), 18); cue(i * 6, "aizen_step", 0.8); }
      for (int i = 0; i < 5; i++) {
         cut(i < 2 ? 13 : 8).hide().v(now.victim.b(), v(0.5 * Math.cos(i * 2), 0, 0.5 * Math.sin(i * 2)), SNAP, 0).pose(i % 2 == 0 ? Pose.HURT : Pose.SLUMP).cam(c(1, 100 + i * 75, 92 + i * 75, 3.4, 3.0, 0.3, 0.2, 0.92, 0.86).roll(i % 2 == 0 ? 6 : -6, 0));
         slam(0, 0.06, 0.8);
         ev(0, Kind.SLASH, 1.9, 1);
         art(0, "blood", 1.5, null, 1);
         cue(0, "aizen_cut", 1.0 + 0.07 * i);
      }
      cut(8).a(v(1.5)).hide().v(now.victim.b(), v(0), OUT, 0).pose(Pose.SLUMP).cam(c(1, 176, 178, 2.6, 2.4, 0.2, 0.2, 0.82, 0.8));
      // the blade first, then the man
      cut(34).a(v(1.45)).clip("c_42_behind", 3, 32).pose(Pose.HURT).cam(c(0.7, 196, 150, 2.6, 1.9, 0.2, 0.3, 0.84, 0.7).look(1.5));
      slam(0, 0.22, 1.2);
      flip(0, 5);
      art(0, "blood", 3, v(-0.4, 1.2, 0), 1);
      cue(0, "aizen_pierce", 0.7);
      cue(10, "aizen_voice_seal", 0.9);
      cut(22).clip("c_42_behind", 33, 40).pose(Pose.KNEEL).cam(c(0.5, 110, 80, 3.4, 4.4, 0.2, 0.6, 0.94, 1.0));
      ev(1, Kind.END, 1);
      art(1, "blood", 3.4, null, 1);
      ev(1, Kind.SHOCK, 4, null, 0, null);
      cue(1, "aizen_slash3", 0.8);
      // there was only ever one of him
      go(36, v(6), L, 0).clip("c_walk", 0, 36).away().pose(Pose.LIE).cam(c(0, 182, 170, 2.6, 3.6, 0.1, 0.4, 0.84, 0.94).look(1.45));
      for (int i = 0; i < 4; i++) art(i * 9, "step", 1.8, v(1.9 + i * 1.1), 18);
   }

   /** 45: hit him as often as you like, he is only waiting to be born */
   private void chrysalis() {
      cut(28).clip("c_45_shell", 0, 30).pose(Pose.STAND).cam(c(0, 28, 4, 3.6, 2.4, 0.0, 0.1, 0.95, 0.8).look(1.3));
      title();
      art(4, "cocoon", 1.25, null, 152);
      cue(0, "release_24", 0.6);
      cue(4, "aizen_voice_evolve", 1.0);
      Pt near = pt(P, 1.7, 0, 0);
      for (int i = 0; i < 3; i++) {
         cut(8).v(now.victim.b(), near, IN, 0).clip("c_45_shell", 30, 30).pose(Pose.STAND).lines(0.4).cam(c(0.5, 90 + i * 40, 84 + i * 40, 4.4, 3.4, 0.2, 0.2, 1.0, 0.92));
         cut(i == 2 ? 13 : 10).v(near, v(i == 2 ? 3 : 0.5), OUT, i == 2 ? 1 : 0.3).clip("c_45_shell", 30, 30).pose(i == 2 ? Pose.TUMBLE : Pose.HURT, 1).cam(c(0.3, 80 + i * 40, 70 + i * 40, 3.0, 3.6, 0.2, 0.3, 0.9, 0.98));
         ev(0, Kind.SHOCK, 2.6 + i, null, 2, null);
         ev(0, Kind.SPARKS, 1.4);
         rumble(0, 0.8 + 0.3 * i, 7);
         cue(0, "aizen_guard", 0.9 - 0.1 * i);
      }
      hit(1, 0.05);
      // nothing he did mattered. now he walks
      go(36, v(1.3), L, 0).clip("c_walk", 0, 36).v(v(3), v(3), L, 0).pose(Pose.KNEEL).cam(c(0, 170, 150, 4.6, 3.4, 0.2, 0.4, 1.0, 0.9).look(1.4));
      art(0, "gravity", 1.6, null, 60);
      ev(0, Kind.DOME, 1.2, 120);
      for (int i = 0; i < 4; i++) { rumble(2 + i * 9, 0.7, 6); cue(2 + i * 9, "aizen_step", 0.5); if (i > 0) ev(2 + i * 9, Kind.BOOM, 1.8, v(-3 + i * 1.3), 1, null); }
      cue(6, "aizen_voice_pressure", 0.9);
      cut(22).clip("c_45_touch", 0, 21).pose(Pose.HELD).cam(c(0.5, 100, 70, 3.0, 2.0, 0.3, 0.3, 0.86, 0.72).look(1.4));
      cue(4, "cine_riser", 0.9);
      cut(9).clip("c_45_touch", 22, 30).pose(Pose.HELD).cam(c(0.7, 64, 60, 1.6, 1.4, 0.2, 0.2, 0.64, 0.6).look(1.35));
      flip(3, 6);
      hit(3, 0.1);
      cut(16).v(v(3), w(0), OUT, 0.6).clip("c_roar", 5, 20).pose(Pose.FLY).drill().lines(1).cam(c(0.7, 60, 90, 8, 11, 0.8, 2.2, 1.2, 1.25));
      ev(0, Kind.WHITE, 0.9);
      art(0, "shatter", 5, v(1.3, 1.1, 0), 50);
      boom(0, 4, v(1.3));
      ev(0, Kind.PILLAR, 1.5, v(1.3), 50, null);
      slam(0, 0.14, 2.2);
      boom(13, 4, w(0));
      cue(0, "v5_break", 0.5);
      cue(0, "cine_sonic", 0.7);
      // one sweep, too quick to be seen
      cut(18).clip("c_42_cut", 0, 4).pose(Pose.SLUMP).cam(c(0, 30, 8, 2.8, 1.9, 0.1, 0.2, 0.88, 0.7).look(1.5));
      cue(0, "cine_riser", 1.3);
      cut(5).a(now.actor.b(), w(4), SNAP, 0).clip("c_42_cut", 5, 7).pose(Pose.HURT).lines(1).cam(c(0.9, 90, 90, 11, 11, 1, 1, 1.2, 1.2));
      art(1, "cutside", 22, w(0, 1.2), 34);
      art(1, "cutlines", 9, null, 14);
      cue(0, "aizen_unsheathe", 0.7);
      hit(2, 0.12);
      cut(16).clip("c_42_cut", 8, 24).away().pose(Pose.HURT).cam(c(0.2, 12, 0, 3.0, 3.6, 0.2, 0.3, 0.86, 0.94).look(1.4));
      cut(6).pose(Pose.HURT).cam(c(1, 30, 28, 2.8, 2.6, 0.2, 0.2, 0.8, 0.76));
      flip(0, 6);
      cut(34).v(w(0), w(0, -1.6), OUT, 0).pose(Pose.LIE).cam(c(1, 170, 140, 16, 22, 4, 9, 1.18, 1.1));
      burst(8, w(0));
      cut(34).clip("c_45_shell", 24, 30).pose(Pose.LIE).turn(-150).cam(c(0, 10, -14, 2.4, 3.4, 0, 0.2, 0.82, 0.94).look(1.45));
   }

   /** 46: nobody can stand near him any more, and what he touches is ash */
   private void thunder() {
      go(34, v(-6), L, 0).clip("c_walk", 0, 34).pose(Pose.STAND).cam(c(0, 30, -14, 5.2, 4.0, -0.9, -0.4, 1.08, 0.98).look(1.4));
      title();
      art(0, "debris", 7, v(-5), 60);
      ev(0, Kind.DOME, 0.75, 270);
      cue(0, "aizen_voice_pressure", 1.0);
      cue(0, "aizen_field", 0.6);
      for (int i = 0; i < 4; i++) { rumble(3 + i * 9, 0.6, 6); cue(3 + i * 9, "aizen_step", 0.5); }
      cut(30).clip("c_walk", 34, 40).pose(Pose.KNEEL).cam(c(1, 150, 110, 3.6, 4.2, 0.3, 0.5, 0.95, 0.98));
      art(0, "gravity", 1.8, null, 34);
      art(0, "ash", 0.8, null, 34);
      art(0, "debris", 5, v(0), 34);
      hit(6, 0.06);
      hit(18, 0.06);
      rumble(2, 0.9, 26);
      cue(2, "aizen_pressure", 0.6);
      // so be it: something as big as a train, straight into him
      cut(20).v(v(0), v(2.5), OUT, 0).clip("c_43_palm", 0, 5).pose(Pose.STAND).cam(c(0.6, 60, 76, 10, 11, 1.2, 1.8, 1.2, 1.2));
      art(0, "foecharge", 2.6, v(-5.2, 1.3, 0), 20);
      rumble(0, 1.3, 20);
      cue(0, "cine_rumble", 0.5);
      cue(0, "cine_riser", 0.9);
      cut(40).clip("c_43_palm", 6, 10).pose(Pose.HURT).cam(c(0.2, 110, 70, 15, 19, 2.4, 6, 1.22, 1.15).look(2));
      flip(0, 6);
      ev(0, Kind.WHITE, 1);
      art(0, "blast", 6.5, v(-5), 40);
      ev(0, Kind.SHOCK, 16, v(-5, 1.4, 0), 0, null);
      for (int i = 0; i < 5; i++) boom(i * 2, 4 + i * 0.5, v(-5 + 3 * Math.cos(i * 1.3), 0, 3 * Math.sin(i * 1.3)));
      rumble(0, 2.6, 34);
      cue(0, "cine_boom", 0.5);
      cue(2, "crash", 0.6);
      // and he comes out of it, not a hair out of place
      go(38, v(1.0), L, 0).clip("c_walk", 0, 38).pose(Pose.SLUMP).cam(c(0, 10, 0, 4.2, 2.2, -0.2, 0.2, 1.0, 0.74).look(1.5));
      art(0, "debris", 6, v(0), 60);
      cue(6, "aizen_step", 0.5);
      cue(24, "aizen_step", 0.5);
      cut(26).clip("c_46_touch", 0, 14).pose(Pose.HURT).cam(c(0.5, 88, 66, 2.8, 2.0, 0.3, 0.3, 0.84, 0.72).look(1.4));
      cue(8, "aizen_voice_evolve", 1.0);
      cut(40).clip("c_46_touch", 14, 36).v(v(2.5), v(2.5, 0.5, 0), IO, 0).pose(Pose.HELD).cam(c(0.7, 60, 130, 2.4, 3.2, 0.2, 0.5, 0.78, 0.9));
      flip(0, 5);
      ev(0, Kind.SHOCK, 3, null, 2, null);
      art(0, "ash", 3.4, null, 44);
      rumble(0, 0.7, 36);
      for (int i = 0; i < 6; i++) hit(4 + i * 6, 0.05);
      cue(0, "aizen_field", 1.2);
      cue(10, "aizen_veil", 0.6);
      cut(36).v(v(2.5, 0.5, 0), v(2.5, -4, 0), SNAP, 0).clip("c_46_touch", 36, 36).pose(Pose.LIE).cam(c(0.2, 40, 74, 6, 9, 0.4, 2.2, 1.08, 1.05));
      ev(0, Kind.END, 1);
      ev(0, Kind.WHITE, 0.35);
      art(0, "ashcloud", 4, v(2.5, 1, 0), 40);
      ev(0, Kind.SHOCK, 9, v(2.5, 0.6, 0), 0, null);
      cue(0, "cine_vanish", 0.4);
      cue(0, "aizen_collapse", 0.8);
      cut(34).clip("c_46_touch", 12, 0).pose(Pose.LIE).cam(c(0, 190, 166, 3.2, 3.0, 0.1, 0.3, 0.92, 0.86).look(1.45));
   }

   /** 47: wings, and a coffin the size of a church */
   private void wings() {
      cut(17).clip("c_47_unfold", 0, 16).pose(Pose.STAND).a(pt(P), pt(P, 0, 1.6, 0), IO, 0).cam(c(0, 150, 170, 4.6, 4.4, -0.4, 0, 1.05, 1.0).look(1.4));
      title();
      art(0, "butterflies", 3.4, null, 70);
      cue(0, "aizen_voice_evolve", 0.9);
      cut(19).clip("c_47_unfold", 17, 34).a(pt(P, 0, 1.6, 0), pt(P, 0, 4.4, 0), OUT, 0).cam(c(0, 20, -8, 3.8, 5.4, -1.4, -1.2, 1.05, 1.15).look(1.4));
      art(0, "gale", 1, null, 24);
      rumble(0, 0.9, 18);
      cue(0, "aizen_pressure", 1.0);
      cut(16).v(v(0), v(1.5, 8, 0), OUT, 0).clip("c_47_offer", 0, 6).pose(Pose.TUMBLE, 1.2).cam(c(1, 40, 60, 7, 8, -2, -2.6, 1.15, 1.2));
      slam(0, 0.08, 1.4);
      ev(0, Kind.PILLAR, 0.8, v(0), 16, null);
      cue(0, "cine_sonic", 1.0);
      double[][] n = {{0, 0, 0}, {8, 10.5, 5}, {-6, 7, 6}, {7, 6.6, -7}, {-7, 9.4, -1}};
      for (int i = 0; i < 4; i++) {
         go(12, v(n[i + 1][0], n[i + 1][1], n[i + 1][2]), IO, 0.8).clip("c_47_swoop", 4, 12).pose(i % 2 == 0 ? Pose.HURT : Pose.TUMBLE, 0.3).lines(0.6).cam(c(0.6, 60 + i * 80, 96 + i * 80, 9, 8, i % 2 == 0 ? -1 : 2.4, 0.4, 1.12, 1.05).roll(i % 2 == 0 ? 8 : -8, 0));
         now.actor = new Path(now.actor.a(), now.actor.b(), SNAP, 0, 0, 0);
         art(0, "shardstep", 1.8, now.actor.a(), 20);
         art(2, "shardstep", 1.6, now.actor.b(), 18);
         cue(0, "v5_break", 1.5);
         slam(6, 0.05, 1.3);
         ev(6, Kind.SLASH, 3.4, 2);
         cue(3, "aizen_slash" + (i + 1), 0.8);
      }
      cut(26).v(v(1.5, 8, 0), v(1.5, 8.6, 0), IO, 0).clip("c_47_offer", 0, 14).pose(Pose.HELD).cam(c(1, 20, 80, 5.4, 4.2, 0.4, 0.2, 1.05, 0.92));
      art(0, "butterflies", 2.4, v(0), 112);
      ev(0, Kind.DOME, 1.5, 130);
      cue(0, "aizen_hypnosis", 0.8);
      cue(4, "cine_riser", 0.55);
      hit(10, 0.03);
      hit(20, 0.03);
      cut(44).a(v(-7, 9.4, -1), v(-13, 12, 0), IO, 0).clip("c_47_offer", 14, 42).pose(Pose.HELD).cam(c(0.7, 100, 60, 21, 25, 0, 3.4, 1.25, 1.22));
      art(0, "giantcoffin", 5, v(1.5, 1, 0), 58);
      rumble(0, 1.6, 44);
      cue(0, "aizen_voice_coffin", 0.9);
      cue(2, "aizen_coffin", 0.6);
      for (int i = 0; i < 7; i++) { ev(12 + i * 4, Kind.RODS, i, v(1.5, 9.4, 0), 40 - i * 4, null); hit(12 + i * 4, 0.02); cue(12 + i * 4, "aizen_pierce", 0.55 + i * 0.04); }
      cut(14).clip("c_47_offer", 42, 50).cam(c(0, 10, 4, 3.0, 2.4, 0.2, 0.2, 0.82, 0.72).look(1.45));
      cue(3, "aizen_collapse", 0.5);
      cut(16).cam(c(1, 90, 100, 14, 15, 0.4, 0.4, 1.2, 1.2));
      art(0, "implode", 5, v(1.5, 9.4, 0), 14);
      cue(0, "cine_vanish", 0.4);
      flip(11, 5);
      cut(36).v(v(1.5, 8.6, 0), v(1.5, -1.4, 0), IN, 0).pose(Pose.LIE).cam(c(1, 60, 96, 22, 28, -2, 6, 1.25, 1.15).await());
      ev(0, Kind.SHOCK, 16, v(1.5, 8, 0), 0, null);
      burst(9, v(1.5));
      go(36, v(-6), IO, 0).clip("c_47_unfold", 34, 8).pose(Pose.LIE).cam(c(0, 30, 6, 5, 3.4, -0.6, 0.0, 1.0, 0.86).look(1.4));
   }

   /** 48: six heads and nobody thinking */
   private void monster() {
      cut(15).clip("c_48_scream", 0, 14).pose(Pose.STAND).cam(c(0, 24, 10, 4.2, 3.4, -0.7, -0.5, 1.0, 0.9).look(1.5));
      title();
      ev(0, Kind.DOME, 1.2, 240);
      cue(0, "cine_riser", 0.6);
      cut(24).clip("c_48_scream", 15, 38).pose(Pose.STAND).cam(c(0, -10, -30, 5, 8.4, -1.2, -0.4, 1.1, 1.25).look(2.2));
      art(0, "jaws", 1.1, null, 158);
      boom(0, 3.6, pt(P));
      ev(0, Kind.WHITE, 0.5);
      rumble(0, 2.2, 24);
      cue(0, "aizen_voice_fragor", 1.0);
      cue(0, "crash", 0.6);
      // passed from mouth to mouth
      double[][] n = {{0, 0, 0}, {0.4, 3.4, 3.2}, {-0.4, 5.6, -0.6}, {0.6, 3.0, -3.6}, {-0.6, 6, 1.6}, {0.4, 3.4, 3.4}};
      for (int i = 1; i < 6; i++) {
         cut(i == 1 ? 9 : 7).v(v(n[i - 1][0], n[i - 1][1], n[i - 1][2]), v(n[i][0], n[i][1], n[i][2]), IO, i == 1 ? 0 : 1).clip("c_48_hang", i * 6, i * 6 + 6).pose(Pose.TUMBLE, 0.7).cam(c(0.7, 40 + i * 24, 50 + i * 24, 7.4, 6.6, -0.6, 0, 1.12, 1.05));
         cut(i == 5 ? 13 : 9).v(v(n[i][0], n[i][1], n[i][2])).clip("c_48_hang", i * 6, i * 6 + 6).pose(Pose.HURT).cam(c(0.95, 60 + i * 50, 70 + i * 50, 4.6, 4.0, 0.2, 0.1, 1.0, 0.9).roll(i % 2 == 0 ? 8 : -8, 0));
         slam(0, 0.05, 1.5);
         art(0, "blood", 2.6, null, 1);
         cue(0, "aizen_fragor", 0.8 + 0.08 * i);
         cue(1, "v5_d_rip", 0.8);
      }
      cut(9).v(v(0.4, 3.4, 3.4), v(6), IN, 1.5).clip("c_48_scream", 10, 15).pose(Pose.FALL, 0.6).lines(0.7).cam(c(1, 60, 70, 7, 7, 1, 1, 1.15, 1.15).await());
      cut(12).v(v(6), v(6, -0.8, 0), SNAP, 0).clip("c_48_scream", 15, 26).pose(Pose.LIE).cam(c(1, 100, 90, 7, 6, 1, 1.8, 1.05, 1.0));
      slam(0, 0.1, 2);
      boom(0, 4.4, v(6));
      cue(0, "crash", 0.75);
      // six balls in six mouths, one ring, then three
      cut(42).clip("c_48_hang", 0, 40).v(v(6, -0.8, 0), v(6, 1.4, 0), IO, 0).pose(Pose.HELD).cam(c(1, 20, 150, 10, 7, 1.2, 2.6, 1.15, 1.02));
      art(0, "sixballs", 1, null, 48);
      rumble(8, 1.3, 34);
      cue(0, "aizen_field", 0.5);
      cue(4, "cine_riser", 0.5);
      for (int i = 0; i < 5; i++) hit(6 + i * 7, 0.02);
      cut(6).clip("c_48_scream", 14, 16).cam(c(0, 6, 4, 2.6, 2.3, 0.1, 0.1, 0.8, 0.72).look(1.6));
      flip(1, 5);
      cut(40).clip("c_48_scream", 16, 40).v(v(6, 1.4, 0), v(6, -2, 0), IN, 0).pose(Pose.LIE).cam(c(1, 120, 70, 23, 32, 5, 13, 1.25, 1.15));
      burst(11, v(6));
      for (int i = 0; i < 6; i++) { double a = i * 1.047; ev(4 + i * 2, Kind.PILLAR, 1.2, v(6 + 10 * Math.cos(a), 0, 10 * Math.sin(a)), 28, null); ev(4 + i * 2, Kind.BOOM, 3, v(6 + 10 * Math.cos(a), 0, 10 * Math.sin(a)), 0, null); }
      cue(6, "cine_boom", 0.6);
      cut(36).clip("c_48_hang", 0, 36).pose(Pose.LIE).cam(c(0, 200, 170, 5.4, 4.2, -0.4, 0.2, 1.05, 0.92).look(1.5));
   }

   /** 49: bound hand and foot, and it makes no difference */
   private void muken() {
      cut(34).clip("c_49_bound", 0, 34).pose(Pose.STAND).cam(c(0, 34, 2, 3.6, 1.8, 0.1, 0.2, 0.95, 0.68).look(1.5));
      title();
      art(0, "bands", 44, null, 100);
      ev(0, Kind.DOME, 1.4, 320);
      cue(0, "aizen_voice_dragons", 1.0);
      cue(0, "aizen_field", 0.6);
      cut(8).v(v(0), pt(P, 1.4, 0, 0), IN, 0).clip("c_49_bound", 34, 40).pose(Pose.STAND).cam(c(0.5, 90, 88, 5, 4, 0.2, 0.2, 1.05, 0.95));
      // the seals go, one after the other; the attack never arrives
      cut(48).clip("c_49_strain", 0, 20).v(pt(P, 1.4, 0, 0), v(2), OUT, 0.4).pose(Pose.KNEEL).cam(c(0.1, 60, -20, 3.4, 2.4, 0.0, 0.2, 0.98, 0.82).look(1.4));
      for (int i = 0; i < 6; i++) { ev(2 + i * 7, Kind.SHOCK, 2.4 + 0.5 * i, pt(P, 0, 0.4 + i * 0.3, 0), 0, null); rumble(2 + i * 7, 0.7 + 0.14 * i, 6); cue(2 + i * 7, "aizen_seal", 0.7 + 0.09 * i); }
      art(4, "gravity", 1.8, null, 44);
      hit(2, 0.05);
      hit(24, 0.05);
      cut(20).clip("c_49_release", 0, 18).pose(Pose.KNEEL).cam(c(0, 14, 0, 2.6, 2.0, 0.1, 0.1, 0.84, 0.72).look(1.45));
      ev(0, Kind.AURA, 2, 120);
      cue(4, "aizen_dragons", 0.8);
      cue(4, "cine_rumble", 0.6);
      // one, two, three: each takes him from the last
      double[][] n = {{2, 0, 0}, {3, 8, 5}, {9, 10, -4}, {4, 13, -2}}, from = {{5, 0, 8}, {12, 0, -7}, {-3, 0, -8}};
      for (int i = 0; i < 3; i++) {
         cut(19).v(v(n[i][0], n[i][1], n[i][2]), v(n[i + 1][0], n[i + 1][1], n[i + 1][2]), OUT, 0).clip("c_49_release", 18 + i * 6, 24 + i * 6).pose(Pose.TUMBLE, 0.8).lines(0.4).cam(c(0.9, 40 + i * 90, 66 + i * 90, 12, 11, -3, -1, 1.2, 1.15));
         art(0, "serpent", 1, v(from[i][0], 0, from[i][2]), 32);
         ev(0, Kind.BOOM, 3.2, v(from[i][0], 0, from[i][2]), 0, null);
         slam(6, 0.09, 1.8);
         rumble(0, 1.2, 14);
         cue(0, "crash", 0.7 + 0.08 * i);
         cue(5, "aizen_impact_heavy", 0.8);
      }
      cut(12).v(v(4, 13, -2), v(6, 1.4, 0), IN, 0).clip("c_49_release", 36, 46).pose(Pose.FALL, 0.6).lines(0.7).cam(c(1, 50, 60, 11, 11, 1, 1, 1.2, 1.2).await());
      cue(0, "cine_sonic", 0.8);
      cut(38).clip("c_49_release", 44, 50).pose(Pose.HELD).cam(c(1, 130, 40, 16, 20, 2, 7, 1.22, 1.1).look(3));
      ev(0, Kind.DRAGONS, 1, v(6), 38, null);
      rumble(0, 1.8, 38);
      cue(0, "aizen_dragons", 0.65);
      cue(6, "cine_rumble", 0.55);
      for (int i = 0; i < 6; i++) hit(6 + i * 5, 0.025);
      cut(9).clip("c_49_release", 50, 54).cam(c(0, 6, 2, 1.8, 1.5, 0.2, 0.2, 0.68, 0.6).look(1.6));
      flip(4, 5);
      cut(38).clip("c_49_release", 54, 60).v(v(6, 1.4, 0), v(6, -2, 0), IN, 0).pose(Pose.LIE).cam(c(1, 150, 100, 24, 33, 5, 13, 1.25, 1.15));
      burst(12, v(6));
      cut(40).clip("c_49_bound", 0, 40).pose(Pose.LIE).cam(c(0, 200, 168, 3.6, 2.8, 0.1, 0.3, 0.95, 0.84).look(1.4));
      art(4, "bands", 0, null, 40);
      cue(6, "aizen_seal", 0.8);
      cue(16, "aizen_seal", 0.6);
   }

   // ================================================================== JIN MU-WON
   /** a stroke and what it does: the clip meets him at tick t */
   private void cutHim(int t, char kind, double size, double share, double power, double pitch) {
      art(Math.max(0, t - 1), "jin_cut_" + kind, size, null, 9);
      hit(t, share);
      ev(t, Kind.SPARKS, power * 0.8);
      rumble(t, 0.4 + power * 0.4, 5);
      cue(Math.max(0, t - 1), "jin_cut", pitch);
   }

   /** 60, the silent horizon: in and out of his reach, up, down, and then one draw. Nothing happens. Then everything does */
   private void horizon() {
      cut(11).clip("j_iai", 0, 11).pose(Pose.STAND).cam(c(0.2, 40, 20, 4, 3, 0, 0.2, 1, 0.9));
      title();
      art(0, "jin_sigil", 2.4, pt(P), 18);
      art(1, "jin_storm", 3, null, 12);
      cue(0, "jin_wind", 1.1);
      cut(6).a(pt(P), v(-2.6), IN, 0).clip("j_dash", 0, 6).pose(Pose.STAND).lines(0.7);
      art(0, "jin_wake", 1, null, 9);
      cut(3).a(v(-2.6), v(-1.7), OUT, 0).clip("j_draw", 0, 3);
      cue(0, "jin_draw", 1.15);
      cut(6).a(v(-1.7), v(-1.2, 0, 1.6), OUT, 0).clip("j_draw", 3, 9).pose(Pose.HURT);
      art(0, "jin_cut_C", 1.25, null, 9);
      slam(0, 0.08, 1.1);
      art(0, "jin_petals", 1.3, null, 24);
      // round him, never standing where the answer goes
      double[][] at = {{-1.2, 1.6}, {0.6, 1.9}, {1.8, 0.4}, {1.1, -1.6}, {-0.8, -1.8}, {-1.8, 0}};
      String[] clip = {"slash1", "slash2", "slash4", "slash1", "slash3"};
      int[] on = {4, 4, 5, 4, 7};
      char[] kind = {'H', 'A', 'T', 'H', 'S'};
      for (int i = 0; i < 5; i++) {
         cut(8).a(v(at[i][0], 0, at[i][1]), v(at[i + 1][0], 0, at[i + 1][1]), IO, 0).v(v(0.12 * i, 0, 0), v(0.12 * (i + 1), 0, 0), L, 0).clip(clip[i], on[i] - 4, on[i] + 4).pose(i % 2 == 0 ? Pose.HURT : Pose.SLUMP).lines(0.3);
         cutHim(4, kind[i], 1.05, 0.04, 0.9, 1.0 + 0.06 * i);
         art(0, "jin_wake", 1, null, 7);
         if (i % 2 == 1) art(4, "jin_petals", 0.8, null, 18);
      }
      cut(3).clip("j_rise", 0, 3).pose(Pose.SLUMP);
      cue(0, "jin_whirl", 1.25);
      go(9, v(0, 5.4, 0), OUT, 0).v(v(0.6), v(1.5, 6.2, 0), OUT, 0).clip("j_rise", 3, 12).pose(Pose.RISE).lines(0.6);
      art(0, "jin_cut_U", 1.4, null, 9);
      slam(0, 0.08, 1.2);
      art(0, "jin_gale", 2.4, v(0.6), 11);
      // in the air: three, before either of them starts to fall
      double[][] sky = {{0, 5.4, 0}, {1.4, 6.6, 1.7}, {3.1, 6.2, 0}, {1.5, 7.6, -1.5}};
      for (int i = 0; i < 3; i++) {
         cut(7).a(v(sky[i][0], sky[i][1], sky[i][2]), v(sky[i + 1][0], sky[i + 1][1], sky[i + 1][2]), IO, 0).v(v(1.5, 6.2 + 0.15 * i, 0), v(1.5, 6.35 + 0.15 * i, 0), L, 0).clip(i == 1 ? "slash2" : "slash1", 1, 8).pose(Pose.HURT).lines(0.5);
         cutHim(3, i == 1 ? 'A' : i == 0 ? 'H' : 'R', 1.1, 0.04, 1, 1.15 + 0.07 * i);
         art(3, "jin_petals", 0.9, null, 22);
         art(0, "jin_wake", 1, null, 6);
      }
      cut(7).a(v(1.5, 7.6, -1.5), v(0.4, 8.6, 0), OUT, 0).v(v(1.5, 6.6, 0), v(1.6, 6.3, 0), L, 0).clip("j_fall", 2, 9).pose(Pose.FALL);
      cue(0, "jin_wind", 0.9);
      cut(6).a(v(0.4, 8.6, 0), v(1.1), IN, 0).v(v(1.6, 6.3, 0), v(3), IN, 0).clip("j_fall", 10, 14).pose(Pose.FALL, 1).drill().lines(1);
      art(0, "jin_cut_O", 1.5, null, 9);
      slam(0, 0.12, 1.7);
      cut(9).v(v(3), v(3.3, -0.3, 0), OUT, 0).clip("j_fall", 14, 18).pose(Pose.LIE);
      boom(0, 3.2, v(3));
      art(0, "jin_star", 1, v(3), 11);
      art(0, "jin_petals", 2.2, v(3, 0.6, 0), 30);
      ev(0, Kind.SHOCK, 6, v(3, 0.2, 0), 0, null);
      rumble(0, 1.6, 14);
      cue(0, "jin_crash", 0.95);
      // he steps away; the sword goes home first
      go(9, v(-3.2), OUT, 0.4).clip("j_iai", 0, 9).pose(Pose.RISE);
      cue(0, "jin_hilt", 1.2);
      cut(11).clip("j_iai", 9, 20).pose(Pose.SLUMP);
      art(0, "jin_storm", 5, null, 12);
      art(0, "jin_sigil", 3.2, v(-3.2), 14);
      cue(0, "jin_snow", 0.8);
      cut(3).a(v(-3.2), v(1.4), IN, 0).clip("j_draw", 0, 3).lines(1);
      cue(0, "jin_draw", 0.95);
      cut(8).a(v(1.4), v(6.6, 0, 0.6), SNAP, 0).clip("j_after", 0, 7).pose(Pose.STAND).away();
      art(0, "jin_horizon", 11, null, 26);
      art(0, "jin_cut_C", 1.9, null, 10);
      flip(0, 1);
      hit(0, 0.12);
      cut(14).clip("j_after", 15, 29).pose(Pose.SLUMP).away();
      ev(0, Kind.END, 1);
      art(0, "jin_lines", 5, null, 15);
      art(0, "jin_petals", 3.2, null, 44);
      ev(0, Kind.SHOCK, 7, null, 0, null);
      rumble(0, 1.8, 14);
      cue(0, "jin_hilt", 0.95);
      cue(1, "jin_crash", 1.1);
   }

   /** 61, the sword that splits the mountain: he does not step back once */
   private void mountain() {
      cut(5).clip("j_wall", 0, 3).v(v(0), pt(P, 2.2, 0, 0), IN, 0).pose(Pose.STAND);
      title();
      cue(0, "jin_wind", 0.8);
      cut(8).v(pt(P, 2.2, 0, 0), pt(P, 3.6, 0, 0), OUT, 0.2).clip("j_wall", 3, 11).pose(Pose.HURT);
      art(0, "jin_wall", 3, null, 13);
      slam(0, 0.05, 1.3);
      ev(0, Kind.SHOCK, 3.4, null, 2, null);
      cue(0, "jin_wall", 1.0);
      double x = 3.6;
      String[] clip = {"slash4", "slash1", "slash2", "slash3"};
      int[] on = {5, 4, 4, 7};
      char[] kind = {'U', 'R', 'L', 'O'};
      for (int i = 0; i < 4; i++) {
         cut(10).a(pt(P, i == 0 ? 0 : x - 1.9, 0, 0), pt(P, x - 1.6 + 0.0, 0, 0), IO, 0).v(pt(P, x, 0, 0), pt(P, x + 1.2, 0, 0), IN, 0).clip(clip[i], Math.max(0, on[i] - 5), on[i] + 5).pose(i % 2 == 0 ? Pose.HURT : Pose.SLUMP);
         x += 1.2;
         cutHim(5, kind[i], 1.2, 0.05, 1.3, 0.92 - 0.03 * i);
         art(5, "jin_petals", 0.8, null, 14);
         ev(5, Kind.SHOCK, 2.4, null, 2, null);
         if (i == 3) { boom(5, 1.8, pt(P, x, 0, 0)); art(5, "jin_thorns", 2, null, 12); cue(5, "jin_hilt", 0.8); }
      }
      go(4, pt(P, x - 1.15, 0, 0), OUT, 0).clip("j_palm", 0, 4).pose(Pose.SLUMP);
      cut(15).v(pt(P, x, 0, 0), w(0), OUT, 1.4).clip("j_palm", 4, 14).pose(Pose.TUMBLE, 1.5).drill().lines(1);
      slam(0, 0.12, 2);
      ev(0, Kind.SHOCK, 4.5, null, 2, null);
      art(0, "jin_ice", 8, null, 18);
      cue(0, "jin_hilt", 0.75);
      cue(1, "jin_crash", 1.15);
      cut(11).a(pt(P, x - 1.15, 0, 0), w(-5), IO, 0).clip("j_dash", 0, 15).v(w(0), w(0.5, -0.3), OUT, 0).pose(Pose.LIE).lines(0.7);
      boom(0, 2.8, w(0));
      art(0, "jin_wake", 1, null, 11);
      rumble(0, 1.1, 9);
      cut(9).a(w(-5), w(-1.7, 1.8), L, 2.6).clip("j_fall", 1.5, 10.5).pose(Pose.RISE);
      cue(0, "jin_wind", 0.75);
      cut(8).a(w(-1.7, 1.8), w(-1.7), OUT, 0).clip("j_fall", 10.5, 17).pose(Pose.LIE);
      slam(0, 0.12, 2);
      art(0, "jin_cut_O", 1.5, null, 9);
      art(0, "jin_thorns", 3.4, w(0), 14);
      boom(0, 3.4, w(0));
      cue(0, "jin_wall", 0.8);
      // the ground itself lifts him
      cut(4).clip("j_rise", 0, 3).pose(Pose.SLUMP);
      cut(12).v(w(0), w(0.8, 7.4), OUT, 0).clip("j_rise", 3, 7).a(w(-1.7)).pose(Pose.RISE).lines(0.6);
      slam(0, 0.08, 1.6);
      art(0, "jin_cut_U", 1.7, null, 9);
      art(0, "jin_ice", 6, null, 24);
      art(0, "jin_gale", 3, w(0), 14);
      cue(0, "jin_whirl", 0.75);
      cut(9).a(w(-1.7), w(-0.9, 9.6), OUT, 0).v(w(0.8, 7.4), w(0.8, 7.9), OUT, 0).clip("j_fall", 0, 8).pose(Pose.HURT);
      art(0, "jin_wake", 1, null, 9);
      cue(0, "jin_wind", 0.65);
      cut(9).a(w(-0.9, 9.6)).clip("j_fall", 7, 10).pose(Pose.HURT);
      art(0, "jin_storm", 4.6, null, 10);
      art(0, "jin_sigil", 5, w(0), 22);
      cue(0, "jin_snow", 0.65);
      cut(5).a(w(-0.9, 9.6), w(-1.8), IN, 0).v(w(0.8, 7.9), w(0), IN, 0).clip("j_fall", 10.3, 12).pose(Pose.FALL, 1).drill().lines(1);
      art(0, "jin_cut_O", 2.1, null, 10);
      slam(0, 0.12, 2);
      cut(14).v(w(0), w(0, -0.9), OUT, 0).clip("j_fall", 12, 18).pose(Pose.LIE);
      ev(0, Kind.FINAL, 6.5, w(0), 0, null);
      flip(0, 1);
      art(0, "jin_thorns", 6.5, w(0), 26);
      art(0, "jin_ice", 11, null, 30);
      art(0, "jin_petals", 3.4, w(0, 1), 34);
      ev(1, Kind.SHOCK, 13, pt(W, 0, 0.4, 0), 0, null);
      rumble(0, 2.5, 26);
      cue(0, "jin_crash", 0.72);
      cue(1, "jin_wall", 0.65);
   }

   /** 62, the storm of shadows: the sword goes into the ground, and from then on there is nowhere that is not him */
   private void shadows() {
      cut(9).clip("j_seal", 8, 17).pose(Pose.STAND);
      title();
      art(0, "jin_sigil", 5.5, pt(P), 26);
      cue(0, "jin_snow", 0.7);
      cut(9).clip("j_seal", 18, 27).pose(Pose.HURT);
      art(0, "jin_pool", 7, null, 40);
      art(0, "jin_spirit", 2.8, null, 42);
      art(2, "jin_bind", 1, null, 26);
      hit(3, 0.05);
      ev(0, Kind.SHOCK, 7, pt(P, 0, 0.1, 0), 0, null);
      rumble(0, 1.1, 10);
      cue(0, "jin_shadow", 0.9);
      cut(6).a(pt(P), v(-2), IN, 0).clip("j_dash", 0, 6).pose(Pose.HELD).lines(0.6);
      art(0, "jin_wake", 1, null, 34);
      double turn = 0;
      String[] clip = {"slash1", "slash2", "slash3", "slash4"};
      int[] on = {4, 4, 7, 5};
      char[] kind = {'A', 'R', 'S', 'L'};
      double[][] at = {{-2, 0}, {0.4, 2}, {2, -0.5}, {-0.5, -2}, {-1.9, 0.4}};
      for (int i = 0; i < 4; i++) {
         cut(9).a(v(at[i][0], 0, at[i][1]), v(at[i + 1][0], 0, at[i + 1][1]), IO, 0).clip(clip[i], on[i] - 4, on[i] + 5).pose(Pose.HELD).lines(0.4);
         cutHim(4, kind[i], 1.1, 0.04, 1, 1.1 - 0.05 * i);
         art(5, "jin_echo", 2 + i, null, 8 + i % 2);
         hit(7, 0.025);
         ev(7, Kind.SPARKS, 0.8);
         if (i % 2 == 0) cue(6, "jin_cut", 0.8);
         else cue(4, "jin_shadow", 1.35);
      }
      // the whirl: he turns, and what turns with him is not only cloth
      go(6, v(-1.5, 0, 0.2), OUT, 0).clip("burst", 0, 6).pose(Pose.SLUMP);
      art(3, "jin_gale", 4.2, v(0), 22);
      cut(6).clip("burst", 6, 12).v(v(0), v(0.2, 1.6, 0), OUT, 0).pose(Pose.RISE);
      cut(9).clip("burst", 12, 20).v(v(0.2, 1.6, 0), v(0.4, 4.2, 0), OUT, 0).pose(Pose.RISE, 0.5);
      for (int i = 0; i < 3; i++) { int t = -6 + i * 6; hit(t, 0.05); art(t, "jin_cut_G", 1.35, null, 8); ev(t, Kind.SHOCK, 3 + i, null, 0, null); cue(t, "jin_whirl", 1.05 - 0.08 * i); rumble(t, 0.8, 5); }
      art(0, "jin_thorns", 3.4, v(0), 13);
      // up after him, from three sides at once
      double[][] sky = {{-1.5, 0, 0.2}, {-0.9, 4.4, 1.3}, {1.9, 5.2, 0.6}, {0.2, 5.6, -1.6}};
      for (int i = 0; i < 3; i++) {
         cut(8).a(v(sky[i][0], sky[i][1], sky[i][2]), v(sky[i + 1][0], sky[i + 1][1], sky[i + 1][2]), IO, 0).v(v(0.4, 4.2 + 0.2 * i, 0), v(0.4, 4.4 + 0.2 * i, 0), L, 0).clip(i == 1 ? "slash3" : i == 0 ? "slash1" : "slash4", i == 1 ? 3 : 0, i == 1 ? 11 : 8).pose(Pose.HURT).lines(0.5);
         cutHim(4, i == 1 ? 'S' : i == 0 ? 'A' : 'L', 1.15, 0.04, 1.1, 1.2);
         art(4, "jin_petals", 1.2, null, 20);
         art(0, "jin_wake", 1, null, 8);
      }
      cut(5).a(v(0.2, 5.6, -1.6), v(-0.9, 6.4, 0), OUT, 0).clip("smash", 6, 12).pose(Pose.HURT);
      cue(0, "jin_wind", 0.85);
      cut(8).a(v(-0.9, 6.4, 0), v(-1.4), IN, 0).v(v(0.4, 4.8, 0), v(2), IN, 0).clip("smash", 13, 17).pose(Pose.FALL, 1.5).drill().lines(1);
      art(0, "jin_cut_O", 1.6, null, 9);
      slam(0, 0.1, 1.8);
      cue(0, "jin_shadow", 1.2);
      cut(6).v(v(2), v(2.2, -0.2, 0), OUT, 0).clip("ultimate", 8, 14).pose(Pose.LIE);
      boom(0, 3, v(2));
      art(0, "jin_pool", 9, v(2), 40);
      rumble(0, 1.4, 12);
      cue(0, "jin_crash", 1.0);
      cut(9).clip("ultimate", 14, 23).pose(Pose.HELD).v(v(2, -0.2, 0), v(2, 1.3, 0), IO, 0);
      art(0, "jin_spirit", 3.4, null, 24);
      art(0, "jin_bind", 1, null, 17);
      art(0, "jin_sigil", 7, v(2), 26);
      cue(0, "jin_shadow", 0.65);
      cut(5).clip("ultimate", 23, 28).a(v(-1.4), v(0.3), IO, 0).pose(Pose.HELD);
      hit(0, 0.1);
      art(0, "jin_cut_G", 1.8, null, 9);
      art(0, "jin_echo", 6, null, 8);
      cue(0, "jin_whirl", 0.8);
      cut(14).clip("ultimate", 28, 38).v(v(2, 1.3, 0), v(2), IN, 0).pose(Pose.LIE);
      ev(0, Kind.FINAL, 5.5, v(2), 0, null);
      flip(0, 1);
      art(0, "jin_cut_G", 2.4, null, 10);
      art(0, "jin_thorns", 7.5, v(2), 24);
      art(0, "jin_lines", 5, null, 14);
      art(0, "jin_gale", 8, v(2), 16);
      art(0, "jin_petals", 4, v(2, 0.6, 0), 40);
      ev(1, Kind.SHOCK, 12, v(2, 0.4, 0), 0, null);
      rumble(0, 2.3, 24);
      cue(0, "jin_crash", 0.78);
      cue(1, "jin_shadow", 0.7);
   }

   /** held: 60 calls him with two fingers and is already behind the draw; 61 hooks him with the hilt; 62 does not have to use his hands */
   private void snowGrip() {
      double near = form == 61 ? 1.35 : 1.8;
      if (form == 62) {
         cut(6).clip("j_seal", 13, 18).pose(Pose.STAND);
         cue(0, "jin_shadow", 1.15);
         cut(12).clip("j_seal", 18, 27).v(v(0), v(0, 0.7, 0), IO, 0).pose(Pose.HELD);
         art(-3, "jin_pool", 3, v(0), 24);
         art(0, "jin_bind", 1, null, 20);
         hit(2, 0.08);
         hit(8, 0.06);
         rumble(2, 0.5, 8);
         cut(7).a(pt(P), v(-1.7), IN, 0).clip("signature", 7, 11).pose(Pose.HELD);
         art(0, "jin_wake", 1, null, 7);
         cut(6).clip("signature", 12, 18).pose(Pose.HURT);
         hit(0, 0.12);
         art(0, "jin_cut_S", 1.2, null, 8);
         art(0, "jin_echo", 4, null, 8);
         cue(0, "jin_whirl", 1.15);
         sent(10, 8, 0.8, 0.6, 1.8);
         art(-4, "jin_cut_G", 1.4, null, 8);
         cue(-4, "jin_crash", 1.2);
         return;
      }
      cut(6).clip("grip", 0, 6).pose(Pose.STAND);
      cue(1, "jin_snow", form == 60 ? 1.15 : 0.85);
      cut(5).clip("grip", 6, form == 61 ? 9 : 9.6).v(v(0), pt(P, near, 0.15, 0), IN, 0.4).pose(Pose.FLY).lines(0.4);
      hit(0, 0.06);
      art(0, "jin_wake", 1, null, 3);
      if (form == 61) {
         // shoulder into his chest, palm against his ribs, and the edge last
         cut(6).clip("j_palm", 0, 4).pose(Pose.HURT);
         slam(0, 0.12, 1.2);
         cue(0, "jin_hilt", 0.85);
         cut(4).clip("j_palm", 4, 8).v(pt(P, near, 0.15, 0), pt(P, near + 0.7, 0.3, 0), OUT, 0).pose(Pose.HURT);
         slam(0, 0.14, 1.6);
         ev(0, Kind.SHOCK, 3, null, 2, null);
         cue(0, "jin_wall", 1.15);
         cut(6).clip("slash1", 0, 4).a(pt(P), pt(P, 0.6, 0, 0), IO, 0).pose(Pose.SLUMP);
         sent(10, 9, 1.0, 0.6, 2.1);
         art(-4, "jin_cut_R", 1.4, null, 8);
         art(-4, "jin_ice", 6, null, 14);
      } else {
         cut(2).clip("grip", 9.6, 11).pose(Pose.HURT);
         cut(6).clip("grip", 11, 14).a(pt(P), v(-0.4, 0, 1.2), SNAP, 0).pose(Pose.HURT);
         art(0, "jin_cut_C", 1.2, null, 8);
         slam(0, 0.14, 1.2);
         cue(0, "jin_draw", 1.15);
         cut(5).clip("slash3", 2, 7).a(v(-0.4, 0, 1.2), pt(P, 0.2, 0, 0), IO, 0).pose(Pose.SLUMP);
         sent(10, 8.5, 0.9, 0.6, 1.7);
         art(-4, "jin_cut_S", 1.3, null, 8);
         art(-4, "jin_lines", 2.2, null, 12);
         art(-4, "jin_petals", 1.8, null, 26);
      }
      cue(-4, "jin_crash", form == 61 ? 1.05 : 1.3);
   }

   /** a pursuit on foot: nobody disappears, he is only faster than what he has thrown */
   private void snowTrail() {
      fly(7, v(3.4, 1.0, 0), 0.7).a(pt(P), v(0.6), IN, 0).clip("j_dash", 0, 7).lines(0.6);
      art(0, "jin_wake", 1, null, 14);
      cue(0, "jin_wind", 1.15);
      if (form == 61 || variant == 1) {
         cut(7).a(v(0.6), v(2.6, 3.4, 0), OUT, 0.4).v(v(3.4, 1, 0), v(4.2, 1.7, 0), OUT, 0).clip("j_fall", 3, 10).pose(Pose.RISE);
         cut(6).a(v(2.6, 3.4, 0), v(4.6), IN, 0).v(v(4.2, 1.7, 0), v(6.6), IN, 0).clip("j_fall", 10.5, 14).pose(Pose.FALL, 1).drill().lines(1);
         art(0, "jin_cut_O", 1.5, null, 8);
         strike(0, 1.2);
         cue(0, "jin_cut", 0.8);
         cut(13).v(v(6.6), v(6.8, -0.6, 0), SNAP, 0).clip("j_fall", 14, 18).pose(Pose.LIE);
         crash(v(6.6), form == 61 ? 3.6 : 2.6);
         art(0, "jin_thorns", 2.8, v(6.6), 14);
         cue(0, "jin_crash", 0.95);
         return;
      }
      for (int i = 0; i < 2; i++) {
         cut(7).a(v(i == 0 ? 0.6 : 2.4, 0, i == 0 ? 0 : 1.6), v(i == 0 ? 2.4 : 5.6, 0, i == 0 ? 1.6 : 1.2), IO, 0).v(v(3.4 + i * 0.8, 1 + 0.4 * i, 0), v(4.2 + i * 0.8, 1.4 + 0.2 * i, 0), OUT, 0).clip(i == 0 ? "slash1" : "slash2", 0, 7).pose(Pose.HURT).lines(0.5);
         cutHim(4, i == 0 ? 'H' : 'A', 1.1, 0.08, 1, 1.1 + 0.1 * i);
         if (form == 62) art(5, "jin_echo", 3, null, 8);
      }
      cut(5).a(v(5.6, 0, 1.2), v(3.3), IO, 0).clip("slash3", 2, 7).pose(Pose.HURT);
      cut(11).v(v(5, 1.6, 0), w(0), L, 0.5).clip("slash3", 7, 14).pose(Pose.TUMBLE, 1.5).drill().lines(1);
      art(0, "jin_cut_S", 1.4, null, 8);
      strike(0, 1.2);
      cut(12).v(w(0), w(0.8, -0.6), OUT, 0).pose(Pose.LIE);
      crash(w(0), 2.8);
      art(0, "jin_petals", 1.8, w(0, 0.5), 24);
      cue(0, "jin_crash", 1.05);
   }

   // ================================================================== SUNG JIN-WOO
   /** a knife and what it does: the clip meets him at tick t */
   private void knife(int t, char kind, double size, double share, double power, double pitch) {
      art(Math.max(0, t - 1), "sung_cut_" + kind, size, null, 9);
      hit(t, share);
      ev(t, Kind.SPARKS, power * 0.8);
      rumble(t, 0.35 + power * 0.4, 5);
      cue(Math.max(0, t - 1), "sung_cut", pitch);
   }
   /** round him while he is still answering the last one: from here to there, and a cut on the way */
   private void round(int len, Pt from, Pt to, String clip, double contact, char kind, double size, double share, double pitch, Pose pose) {
      int at = Math.max(1, (int)Math.round(len * 0.45));
      cut(len).a(from, to, IO, 0).clip(clip, Math.max(0, contact - at), contact + len - at).pose(pose).lines(0.4);
      knife(at, kind, size, share, 1, pitch);
      art(0, "sung_rush", 1, null, Math.max(3, len - 2));
   }
   private void soldier(int t, int kind, String move, Pt at, double slide, int life) { art(t, "sung_men_" + kind + "_" + move, slide, at, life); }
   private void thrown(int len, Pt to, double arc, double power) {
      cut(len).v(now.victim.b(), to, OUT, arc).pose(Pose.TUMBLE, 1).drill().lines(0.6);
      ev(0, Kind.SHOCK, 2 + power, null, 2, null);
   }
   private void crater(Pt at, double r, double pitch) {
      boom(0, r, at);
      ev(0, Kind.SHOCK, 3 + r, at, 0, null);
      rumble(0, 0.6 + r * 0.3, 12);
      cue(0, "sung_crash", pitch);
   }
   private void fatal(double r, Pt at, double pitch) {
      ev(0, Kind.FINAL, r, at, 0, null);
      flip(0, 1);
      ev(1, Kind.SHOCK, 7 + r, at, 0, null);
      rumble(0, 2.3, 24);
      cue(0, "sung_impact_heavy", pitch);
      cue(1, "sung_crash", pitch * 0.92);
   }

   private void hunter() {
      switch (form) {
         case 70 -> lastStand();
         case 71 -> system();
         case 72 -> deathPoint();
         case 73 -> throne();
         case 74 -> deadWalk();
         case 75 -> iceGrave();
         case 76 -> verdict();
         case 77 -> raid();
         case 78 -> blackHeart();
         case 79 -> eternalNight();
         case 81 -> monarchHand();
         default -> lastGate();
      }
   }

   /** 70, the weakest hunter there is: no magic, no jumps, half a sword. He falls, and gets up, and falls, and gets up */
   private void lastStand() {
      cut(9).a(pt(P), v(-1.5), IN, 0).clip("s_dash", 0, 9).pose(Pose.STAND);
      title();
      art(0, "sung_rush", 1, null, 9);
      cue(0, "sung_swift", 0.9);
      round(9, v(-1.5), v(-1.1), "slash1", 4, 'R', 1, 0.05, 0.9, Pose.HURT);
      round(9, v(-1.1), v(-1.0), "slash2", 4, 'L', 1, 0.05, 0.95, Pose.HURT);
      // the answer throws him; he lands on his feet, more or less
      cut(10).a(v(-1), v(-4.6), OUT, 1.1).clip("hurt", 0, 8).pose(Pose.STAND);
      cue(0, "sung_guard", 0.8);
      ev(0, Kind.SHOCK, 2.2, v(-1, 1, 0), 2, null);
      rumble(0, 0.9, 6);
      cut(5).clip("land", 0, 6).pose(Pose.STAND);
      art(0, "sung_smoke", 0.6, v(-4.6), 1);
      cut(10).a(v(-4.6), v(-1.4, 0, 0.9), IN, 0).clip("s_dash", 0, 10).pose(Pose.STAND).lines(0.6);
      cue(0, "sung_swift", 1.05);
      art(0, "sung_rush", 1, null, 10);
      // under the arm, and into the back of the knee
      cut(10).a(v(-1.4, 0, 0.9), v(1.2, 0, 0.7), IO, 0).clip("slash4", 0, 10).pose(Pose.KNEEL);
      art(4, "sung_kick", 1, null, 7);
      slam(5, 0.08, 0.9);
      cue(5, "sung_hit", 0.8);
      cut(12).a(v(1.2, 0, 0.7), v(1.0), OUT, 0).clip("slash3", 0, 12).pose(Pose.SLUMP);
      knife(7, 'O', 1.2, 0.08, 1.2, 0.8);
      ev(7, Kind.SHOCK, 2.4, null, 2, null);
      // everything he has, which is only his arms
      cut(22).v(v(0), v(-1.6), L, 0).a(v(1.0), v(-0.6), L, 0).clip("flurry", 0, 22).pose(Pose.HURT).lines(0.4);
      char[] k = {'R', 'L', 'O', 'T', 'R', 'O'};
      for (int i = 0; i < 6; i++) knife(4 + 3 * i, k[i], 1, 0.04, 0.9, 0.9 + 0.05 * i);
      cut(9).a(v(-0.6), v(0.5), OUT, 0).clip("slash1", 4, 9).pose(Pose.SLUMP);
      cut(12).a(v(0.5), v(-0.5, 0.9, 0), IN, 1.6).clip("smash", 2, 13).pose(Pose.KNEEL).lines(0.8);
      cue(0, "sung_swift", 0.8);
      art(0, "sung_rush", 1, null, 11);
      art(11, "sung_cut_O", 1.7, null, 10);
      cut(12).a(v(-0.5, 0.9, 0), v(-0.6), IN, 0).v(v(-1.6), v(-1.7, -0.2, 0), OUT, 0).clip("smash", 13, 21).pose(Pose.LIE);
      fatal(2.2, v(-1.7), 0.95);
      art(0, "sung_line", 3.4, null, 14);
      art(0, "sung_star", 1, v(-1.7), 8);
   }

   /** 71, the player: the window gives him a quest, and the quest has a time limit */
   private void system() {
      cut(6).clip("signature", 0, 6).pose(Pose.STAND);
      title();
      art(0, "sung_window", 1.1, null, 14);
      cue(0, "sung_system", 1.0);
      cut(6).a(pt(P), v(-1.6), IN, 0).clip("s_dash", 0, 6).pose(Pose.STAND).lines(0.7);
      art(0, "sung_rush", 1, null, 6);
      cue(0, "sung_swift", 1.15);
      art(3, "sung_dungeon", 5, v(0), 60);
      double[][] at = {{-1.6, 0}, {-0.3, 1.6}, {1.6, 0.3}, {0.2, -1.6}, {-1.5, -0.3}};
      round(8, v(at[0][0], 0, at[0][1]), v(at[1][0], 0, at[1][1]), "slash1", 4, 'T', 1, 0.05, 1.1, Pose.HURT);
      round(8, v(at[1][0], 0, at[1][1]), v(at[2][0], 0, at[2][1]), "slash2", 4, 'L', 1.1, 0.04, 1.15, Pose.SLUMP);
      round(9, v(at[2][0], 0, at[2][1]), v(at[3][0], 0, at[3][1]), "slash5", 9, 'S', 1.2, 0.05, 1.05, Pose.HURT);
      round(8, v(at[3][0], 0, at[3][1]), v(at[4][0], 0, at[4][1]), "slash1", 4, 'T', 1, 0.05, 1.2, Pose.HURT);
      // two throws, and he is there before the second arrives
      go(9, v(-3.6, 0.5, 0), OUT, 0.6).clip("s_throw", 0, 11).pose(Pose.SLUMP);
      art(2, "sung_knives", 1, null, 7);
      art(6, "sung_knives", 2, null, 6);
      cue(2, "sung_pierce", 1.3);
      hit(5, 0.03);
      cue(6, "sung_pierce", 1.4);
      go(5, v(-1.1), IN, 0).clip("s_dash", 0, 5).pose(Pose.HURT).lines(0.9);
      art(0, "sung_rush", 1, null, 5);
      cut(3).clip("s_rise", 0, 3).pose(Pose.SLUMP);
      go(10, v(0.2, 5.2, 0), OUT, 0).v(v(0), v(1.2, 5.6, 0), OUT, 0).clip("s_rise", 3, 13).pose(Pose.RISE).lines(0.6);
      art(0, "sung_kick", 1.3, null, 7);
      slam(0, 0.07, 1.2);
      cue(0, "sung_hit", 0.85);
      cue(1, "sung_swift", 1.0);
      cut(12).a(v(0.2, 5.2, 0), v(0.3, 5.9, 0), L, 0).v(v(1.2, 5.6, 0), v(1.6, 6, 0), L, 0).clip("s_flurry", 0, 12).pose(Pose.HURT).lines(0.5);
      for (int i = 0; i < 6; i++) knife(1 + 2 * i, "RLTRLO".charAt(i), 1.05, 0.025, 0.9, 1.1 + 0.05 * i);
      cut(7).a(v(0.3, 5.9, 0), v(1.0, 7.2, 0), OUT, 0).clip("s_fall", 0, 8).pose(Pose.FALL);
      cut(5).a(v(1.0, 7.2, 0), v(1.6), IN, 0).v(v(1.6, 6, 0), v(3), IN, 0).clip("s_fall", 8, 12).pose(Pose.FALL, 1).drill().lines(1);
      art(0, "sung_cut_O", 1.5, null, 9);
      slam(0, 0.1, 1.6);
      cut(8).v(v(3), v(3.2, -0.2, 0), OUT, 0).clip("s_fall", 12, 18).pose(Pose.LIE);
      crater(v(3), 2.6, 1.05);
      // quest complete
      go(8, v(-1.6), OUT, 0.7).clip("s_after", 13, 6).pose(Pose.KNEEL);
      art(0, "sung_window", 0.9, v(1.0, 2, -1.4), 16);
      cue(0, "sung_system", 1.3);
      cut(4).a(v(-1.6), v(2.2), IN, 0).clip("s_pass", 0, 3).lines(1);
      art(0, "sung_rush", 1, null, 4);
      cut(14).a(v(2.2), v(6.6), SNAP, 0).clip("s_pass", 3, 14).pose(Pose.SLUMP).away();
      art(0, "sung_cut_S", 1.7, null, 10);
      art(0, "sung_line", 7, null, 18);
      art(1, "sung_lines", 3, null, 13);
      cue(0, "sung_cut", 0.85);
      ev(4, Kind.FINAL, 3, v(3), 0, null);
      flip(4, 1);
      rumble(4, 1.8, 14);
      art(4, "sung_petals", 2.6, v(3, 0.8, 0), 30);
      cue(4, "sung_impact_heavy", 1.0);
   }

   /** 72, the assassin: he is not there. Four times something red happens, and then he shows him the point */
   private void deathPoint() {
      cut(6).clip("signature", 0, 5).pose(Pose.STAND);
      title();
      art(1, "sung_smoke", 1.3, pt(P, 0, 0.4, 0), 1);
      cue(2, "sung_gate", 1.4);
      cut(4).a(pt(P), v(0.2, 0, -2), SNAP, 0).clip("s_dash", 0, 4).pose(Pose.STAND);
      ev(0, Kind.VANISH, 0.9, pt(P, 0, 1, 0), 0, null);
      cue(0, "sung_swift", 1.35);
      double[][] at = {{0.2, -2}, {1.7, 0.6}, {-0.8, 1.7}, {-1.6, -0.8}, {1.3, -1.3}, {1.7, 0.3}};
      String[] clip = {"slash1", "slash2", "slash4", "slash1", "slash3"};
      double[] on = {4, 4, 5, 4, 7};
      for (int i = 0; i < 5; i++) {
         round(i == 4 ? 9 : 7, v(at[i][0], 0, at[i][1]), v(at[i + 1][0], 0, at[i + 1][1]), clip[i], on[i], "RLURS".charAt(i), 1.1, 0.04, 1.15 + 0.05 * i, i % 2 == 0 ? Pose.HURT : Pose.SLUMP);
         if (i > 0) art(1, "sung_echo", 1, null, 7);
         if (i % 2 == 1) art(3, "sung_petals", 0.7, null, 16);
      }
      // he gives him his back, and the darkness has a knife in it
      cut(6).a(v(1.7, 0, 0.3), v(3.4, 0, 1.4), OUT, 0).clip("dodge_back", 0, 6).pose(Pose.SLUMP);
      art(0, "sung_smoke", 1, v(1.7, 0.4, 0.3), 1);
      cut(10).a(v(3.4, 0, 1.4), v(3.4, 0, -1.6), IO, 0.5).clip("s_throw", 1, 11).pose(Pose.HURT);
      art(1, "sung_knives", 3, null, 7);
      hit(5, 0.05);
      art(6, "sung_knives", 3, null, 7);
      hit(9, 0.05);
      cue(1, "sung_pierce", 1.2);
      cue(6, "sung_pierce", 1.35);
      ev(5, Kind.SPARKS, 1);
      cut(5).a(v(3.4, 0, -1.6), v(1), IN, 0).clip("s_dash", 0, 5).pose(Pose.KNEEL).lines(0.8);
      art(0, "sung_rush", 1, null, 5);
      cut(12).a(v(1), v(0.9), L, 0).clip("s_flurry", 0, 12).v(v(0), v(-1), L, 0).pose(Pose.HURT).lines(0.4);
      for (int i = 0; i < 6; i++) { knife(1 + 2 * i, "RLSULO".charAt(i), 1.05, 0.03, 0.9, 1.2 + 0.05 * i); }
      cut(9).a(v(0.9), v(-0.7, 2.4, 0), OUT, 0.6).clip("s_rise", 3, 12).pose(Pose.SLUMP);
      cue(0, "sung_swift", 1.2);
      art(0, "sung_grave", 3, v(-1), 34);
      cut(7).a(v(-0.7, 2.4, 0), v(-2.4), IN, 0).clip("s_fall", 9, 14).pose(Pose.HURT);
      art(1, "sung_cut_O", 1.3, null, 8);
      hit(2, 0.07);
      cue(1, "sung_cut", 0.9);
      ev(2, Kind.SHOCK, 2.6, null, 0, null);
      cut(6).a(v(-2.4), v(-3.4), OUT, 0).clip("lunge", 0, 3).pose(Pose.KNEEL);
      cue(0, "sung_gate", 1.6);
      cut(3).a(v(-3.4), v(-1.8), IN, 0).clip("lunge", 3, 6).pose(Pose.HURT).lines(1);
      art(0, "sung_rush", 1, null, 3);
      cut(13).a(v(-1.8), v(3.2), SNAP, 0).clip("s_pass", 3, 14).pose(Pose.SLUMP).away();
      art(0, "sung_cut_T", 1.8, null, 9);
      art(0, "sung_line", 8, null, 20);
      hit(0, 0.1);
      cue(0, "sung_pierce", 0.9);
      ev(5, Kind.END, 1);
      flip(5, 1);
      art(5, "sung_lines", 4, null, 14);
      art(5, "sung_petals", 3, null, 34);
      ev(5, Kind.SHOCK, 6, null, 0, null);
      rumble(5, 1.8, 14);
      cue(5, "sung_impact_heavy", 1.05);
   }

   /** 73, the trial before the throne: he fights it the way he fought the red knight, with his feet, his fists and two bad knives */
   private void throne() {
      cut(6).a(pt(P), v(-1.5), IN, 0).clip("s_dash", 0, 6).pose(Pose.STAND).lines(0.7);
      title();
      art(0, "sung_rush", 1, null, 6);
      art(0, "sung_star", 1, v(0), 9);
      cue(0, "sung_gate", 0.9);
      cut(10).a(v(-1.5), v(-1.0), OUT, 0).clip("slash3", 0, 10).v(v(0), v(1.6), OUT, 0).pose(Pose.HURT);
      art(6, "sung_kick", 1.4, null, 7);
      slam(7, 0.06, 1.2);
      cue(7, "sung_hit", 0.85);
      go(9, v(0.5), IO, 0).v(v(1.6), v(2.4), OUT, 0).clip("slash1", 0, 9).pose(Pose.SLUMP);
      knife(4, 'L', 1.1, 0.05, 1, 1.0);
      go(9, v(1.2, 0, 1.2), IO, 0).clip("slash2", 0, 9).pose(Pose.HURT);
      knife(4, 'R', 1.1, 0.05, 1, 1.05);
      // the knight's sword goes over his head
      go(8, v(3.6, 0, 1.0), IO, 0).clip("dodge_left", 0, 8).pose(Pose.STAND);
      art(0, "sung_rush", 1, null, 8);
      go(9, v(3.4), IO, 0).clip("slash4", 0, 9).pose(Pose.HURT).v(v(2.4), v(1.8, 0.6, 0), OUT, 0);
      art(4, "sung_kick", 1.5, null, 7);
      slam(5, 0.07, 1.3);
      cue(5, "sung_impact_heavy", 1.25);
      go(6, v(2.6), IN, 0).clip("s_dash", 0, 6).pose(Pose.HURT);
      go(20, v(1.4), L, 0).v(v(1.8, 0.6, 0), v(0.1), L, 0).clip("flurry", 0, 20).pose(Pose.HURT).lines(0.5);
      char[] k = {'R', 'K', 'L', 'K', 'T', 'O'};
      for (int i = 0; i < 6; i++) if (k[i] == 'K') { art(3 + 3 * i, "sung_kick", 1, null, 7); hit(4 + 3 * i, 0.03); cue(4 + 3 * i, "sung_hit", 1 + 0.04 * i); rumble(4 + 3 * i, 0.7, 4); } else knife(4 + 3 * i, k[i], 1.05, 0.03, 0.9, 1 + 0.04 * i);
      cut(3).clip("s_rise", 0, 3).pose(Pose.SLUMP);
      go(10, v(0.7, 5.6, 0), OUT, 0).v(v(0.1), v(-0.4, 6, 0), OUT, 0).clip("s_rise", 3, 13).pose(Pose.RISE).lines(0.6);
      art(0, "sung_kick", 1.6, null, 8);
      art(0, "sung_gale", 2.6, v(0), 12);
      slam(0, 0.07, 1.4);
      cue(0, "sung_impact_heavy", 1.1);
      cut(8).a(v(0.7, 5.6, 0), v(0.6, 6.6, 0), OUT, 0).clip("slash5", 3, 11).pose(Pose.HURT);
      knife(6, 'S', 1.3, 0.05, 1.1, 0.95);
      cut(6).clip("s_fall", 3, 9).a(v(0.6, 6.6, 0), v(0.4, 7.6, 0), OUT, 0).pose(Pose.FALL);
      art(0, "sung_star", 1, v(-0.4), 14);
      cue(0, "sung_storm", 1.1);
      cut(5).a(v(0.4, 7.6, 0), v(0.6), IN, 0).v(v(-0.4, 6, 0), v(-0.6), IN, 0).clip("s_fall", 9, 12).pose(Pose.FALL, 1).drill().lines(1);
      art(0, "sung_cut_O", 1.7, null, 9);
      slam(0, 0.1, 1.6);
      cut(14).v(v(-0.6), v(-0.6, -0.5, 0), OUT, 0).clip("s_fall", 12, 18).pose(Pose.LIE);
      fatal(4, v(-0.6), 0.9);
      art(0, "sung_star", 1, v(-0.6), 14);
      art(0, "sung_petals", 3, v(-0.6, 0.6, 0), 34);
      art(0, "sung_gale", 5, v(-0.6), 15);
   }

   /** 74, the necromancer: he hardly has to lift his hand. They do it */
   private void deadWalk() {
      cut(6).clip("s_arise", 4, 10).pose(Pose.STAND);
      title();
      art(0, "sung_grave", 4.6, null, 60);
      cue(0, "sung_gate", 0.75);
      cut(8).clip("s_arise", 10, 18).pose(Pose.HURT);
      art(1, "sung_hands", 2.4, v(0), 26);
      art(3, "sung_pillars", 3.4, v(0), 18);
      hit(4, 0.04);
      ev(3, Kind.SHOCK, 8, pt(P, 0, 0.1, 0), 0, null);
      rumble(3, 1.2, 12);
      cue(3, "sung_arise", 1.0);
      soldier(1, 83, "slash3", v(-0.6, 0, 3), 1.4, 28);
      cut(18).clip("s_after", 0, 13).pose(Pose.HELD).a(pt(P), v(-3), IO, 0);
      hit(0, 0.04); hit(4, 0.03); hit(9, 0.05);
      for (int i = 0; i < 3; i++) { ev(i == 0 ? 0 : i == 1 ? 4 : 9, Kind.SPARKS, 1); cue(i == 0 ? 0 : i == 1 ? 4 : 9, "sung_cut", 0.9 + 0.08 * i); }
      soldier(2, 87, "slash3", v(3.4, 0, -0.4), 1.6, 28);
      cut(6).v(v(0), v(-0.4), OUT, 0).clip("s_dash", 0, 6).a(v(-3), v(-1.6), IN, 0).pose(Pose.HURT).lines(0.6);
      slam(1, 0.06, 1.5);
      cue(1, "sung_impact_heavy", 0.95);
      round(8, v(-1.6), v(-0.6, 0, 1.6), "slash1", 4, 'R', 1.1, 0.04, 1.05, Pose.HURT);
      round(8, v(-0.6, 0, 1.6), v(1.4, 0, 0.6), "slash2", 4, 'r', 1.1, 0.04, 1.1, Pose.SLUMP);
      round(11, v(1.4, 0, 0.6), v(1.2, 0, -0.8), "slash3", 7, 'X', 1.2, 0.06, 0.95, Pose.HURT);
      // he steps back, and the ground takes hold
      soldier(0, 86, "slash2", v(-3.0), 1, 18);
      go(9, v(3.2), OUT, 0.8).clip("s_hand", 0, 9).pose(Pose.HURT);
      art(2, "sung_hands", 2, null, 24);
      slam(5, 0.08, 1.8);
      cue(5, "sung_crash", 1.0);
      cut(9).clip("s_hand", 9, 18).v(v(-0.4), v(-0.2, 3.2, 0), IO, 0).pose(Pose.HELD);
      art(0, "sung_authority", 1.3, null, 14);
      cue(0, "sung_storm", 1.2);
      cut(5).clip("s_hand", 18, 23).v(v(-0.2, 3.2, 0), v(0), IN, 0).pose(Pose.FALL, 1).lines(0.8);
      cut(5).clip("s_hand", 23, 27).v(v(0), v(0, -0.2, 0), OUT, 0).pose(Pose.LIE);
      slam(0, 0.09, 1.6);
      crater(v(0), 2.4, 0.95);
      // all of them
      cut(9).a(v(3.2), v(2.6), IO, 0).clip("s_arise", 7, 16).pose(Pose.KNEEL);
      art(0, "sung_pillars", 3.6, v(0), 18);
      art(0, "sung_grave", 5, v(0), 34);
      soldier(0, 83, "slash1", v(0, 0, 2.6), 0.6, 18);
      soldier(1, 80 + 7, "slash1", v(0, 0, -2.7), 0.6, 20);
      soldier(2, 88, "slash1", v(-3.6, 0, 0.4), 0, 20);
      cue(0, "sung_arise", 0.85);
      hit(5, 0.04);
      cut(4).a(v(2.6), v(1.4), IN, 0).clip("s_pass", 0, 3).pose(Pose.HURT).lines(1);
      hit(1, 0.04);
      cut(14).a(v(1.4), v(-3.8), SNAP, 0).clip("s_pass", 3, 14).pose(Pose.SLUMP).away();
      art(0, "sung_cut_X", 1.9, null, 10);
      hit(0, 0.06);
      cue(0, "sung_cut", 0.75);
      ev(4, Kind.FINAL, 3.6, v(0), 0, null);
      flip(4, 1);
      art(4, "sung_thorns", 4.4, v(0), 20);
      art(4, "sung_lines", 3.6, null, 14);
      art(4, "sung_smoke", 2.4, v(0), 1);
      rumble(4, 2, 18);
      cue(4, "sung_impact_heavy", 0.9);
   }

   /** 75, the red gate: it is thirty below, and he moves like the bear and the elf he killed there */
   private void iceGrave() {
      cut(5).clip("smash", 9, 14).pose(Pose.STAND);
      title();
      art(3, "sung_ice", 9, null, 40);
      cue(3, "sung_storm", 1.3);
      cut(6).a(pt(P), v(-1.7), IN, 0).clip("s_dash", 0, 6).pose(Pose.HURT).lines(0.7);
      hit(0, 0.05);
      art(0, "sung_thorns", 1.4, v(0), 26);
      art(0, "sung_rush", 1, null, 6);
      art(0, "sung_gale", 5.4, v(0), 44);
      cue(0, "sung_crash", 1.35);
      // on the ice: he slides past, and past, and past
      double[][] at = {{-1.7, 0.4}, {2.4, 0.9}, {-1.9, 1.3}, {1.6, -1.6}, {-1.8, -0.4}};
      char[] k = {'R', 'l', 'S', 'Y'};
      String[] clip = {"slash1", "slash2", "slash3", "slash5"};
      double[] on = {4, 4, 7, 9};
      for (int i = 0; i < 4; i++) {
         round(9, v(at[i][0], 0, at[i][1]), v(at[i + 1][0], 0, at[i + 1][1]), clip[i], on[i], k[i], 1.15, 0.045, 1.2 + 0.05 * i, i % 2 == 0 ? Pose.HURT : Pose.SLUMP);
         art(4, "sung_petals", 1, null, 18);
         if (i % 2 == 1) art(5, "sung_thorns", 1.2, null, 12);
      }
      go(9, v(-0.9), IO, 0).clip("cross", 0, 9).pose(Pose.HURT);
      knife(6, 'X', 1.3, 0.06, 1.2, 1.05);
      go(8, v(-1.1, 0, 0.3), IO, 0).clip("cross", 9, 17).v(v(0), v(1.4, 0.8, 0), OUT, 0).pose(Pose.HURT);
      knife(4, 'Y', 1.4, 0.06, 1.3, 0.95);
      // he shuts him in
      go(8, v(-2.6), OUT, 0.5).v(v(1.4, 0.8, 0), v(1.6), IN, 0).clip("s_hand", 0, 6).pose(Pose.KNEEL);
      cue(0, "sung_gate", 1.3);
      cut(10).clip("s_hand", 6, 14).v(v(1.6), v(1.6, 1.6, 0), IO, 0).pose(Pose.HELD);
      art(0, "sung_coffin", 1.1, null, 26);
      hit(1, 0.06);
      rumble(0, 1.2, 12);
      ev(0, Kind.SHOCK, 5, v(1.6, 0.2, 0), 0, null);
      cue(0, "sung_crash", 1.25);
      cut(8).clip("s_throw", 1, 10).a(v(-2.6), v(-3, 1.6, 0), OUT, 0.4).pose(Pose.HELD);
      art(2, "sung_knives", 3, null, 7);
      art(5, "sung_knives", 3, null, 7);
      hit(5, 0.05);
      cue(2, "sung_pierce", 1.4);
      cue(5, "sung_pierce", 1.5);
      cut(5).a(v(-3, 1.6, 0), v(-1.6), IN, 0).clip("lunge", 0, 4).pose(Pose.HELD);
      cue(0, "sung_swift", 1.2);
      cut(3).a(v(-1.6), v(0.6, 0.6, 0), IN, 0).clip("s_pass", 0, 3).pose(Pose.HELD).lines(1);
      cut(15).a(v(0.6, 0.6, 0), v(6), SNAP, 0).clip("s_pass", 3, 14).v(v(1.6, 1.6, 0), v(1.6), IN, 0).pose(Pose.LIE).away();
      art(0, "sung_cut_X", 1.9, null, 10);
      art(0, "sung_line", 7, null, 18);
      hit(0, 0.08);
      cue(0, "sung_cut", 1.0);
      ev(4, Kind.FINAL, 3.8, v(1.6), 0, null);
      flip(4, 1);
      art(4, "sung_petals", 5, v(1.6, 1.2, 0), 44);
      art(4, "sung_thorns", 5, v(1.6), 26);
      rumble(4, 2, 18);
      cue(4, "sung_crash", 1.4);
      cue(4, "sung_impact_heavy", 1.05);
   }

   /** 76, the castle's hundredth floor: a long sword and the weather */
   private void verdict() {
      cut(10).clip("s_bolt", 0, 10).pose(Pose.STAND);
      title();
      art(6, "sung_bolt", 1.8, pt(P), 12);
      art(6, "sung_crackle", 1, null, 90);
      art(7, "sung_storm", 3.4, null, 14);
      rumble(6, 1.3, 10);
      cue(6, "sung_storm", 0.95);
      cut(9).clip("s_bolt", 10, 19).pose(Pose.HURT);
      art(5, "sung_wave", 12, null, 10);
      art(6, "sung_bolt", 1.6, v(0), 10);
      slam(6, 0.08, 1.6);
      cue(5, "sung_storm", 1.2);
      cut(6).a(pt(P), v(-1.9), IN, 0).clip("s_dash", 0, 6).pose(Pose.SLUMP).lines(0.8);
      art(0, "sung_rush", 1, null, 6);
      cue(0, "sung_swift", 0.85);
      round(10, v(-1.9), v(-1.6, 0, 1.0), "slash1", 4, 'L', 1.25, 0.05, 0.85, Pose.HURT);
      art(4, "sung_bolt", 0.8, v(0.8, 0, 1.6), 7);
      round(10, v(-1.6, 0, 1.0), v(-1.5, 0, -0.6), "slash2", 4, 'L', 1.25, 0.05, 0.9, Pose.SLUMP);
      art(4, "sung_bolt", 0.8, v(0.6, 0, -1.6), 7);
      cut(13).a(v(-1.5, 0, -0.6), v(-1.4), IO, 0).clip("slash3", 0, 13).v(v(0), v(1), OUT, 0).pose(Pose.KNEEL);
      knife(7, 'O', 1.5, 0.08, 1.4, 0.75);
      ev(7, Kind.SHOCK, 4, null, 0, null);
      art(7, "sung_bolt", 1.4, null, 9);
      cue(7, "sung_storm", 1.3);
      cut(4).a(v(-1.4), v(-0.4), IN, 0).clip("s_rise", 0, 3).pose(Pose.SLUMP);
      go(11, v(0.2, 6.6, 0), OUT, 0).v(v(1), v(1.8, 7.4, 0), OUT, 0).clip("s_rise", 3, 14).pose(Pose.RISE).lines(0.7);
      art(0, "sung_cut_U", 1.6, null, 9);
      slam(0, 0.07, 1.5);
      cue(0, "sung_cut", 0.75);
      // the sky hits him four times, he only has to point
      cut(18).a(v(0.2, 6.6, 0), v(-0.6, 8, 0), OUT, 0).v(v(1.8, 7.4, 0), v(2.2, 7.8, 0), L, 0).clip("s_bolt", 0, 11).pose(Pose.HURT);
      for (int i = 0; i < 4; i++) { art(2 + i * 4, "sung_bolt", 1.2 + 0.2 * i, null, 8); hit(2 + i * 4, 0.035); rumble(2 + i * 4, 0.9, 5); ev(2 + i * 4, Kind.SPARKS, 1.6); cue(2 + i * 4, "sung_storm", 1.35 - 0.08 * i); }
      art(14, "sung_bolt", 1.8, v(-0.6, 9.8, 0), 9);
      cut(6).a(v(-0.6, 8, 0), v(0.9), IN, 0).v(v(2.2, 7.8, 0), v(2.8), IN, 0).clip("s_fall", 8, 12).pose(Pose.FALL, 1).drill().lines(1);
      art(0, "sung_cut_O", 2, null, 10);
      slam(0, 0.12, 2);
      cue(0, "sung_cut", 0.65);
      cut(15).v(v(2.8), v(2.9, -0.6, 0), OUT, 0).clip("s_fall", 12, 18).pose(Pose.LIE);
      fatal(5, v(2.8), 0.85);
      art(0, "sung_bolt", 3.4, v(2.8), 16);
      for (int i = 0; i < 4; i++) art(2 + i * 2, "sung_bolt", 1.5, v(2.8 + (i % 2 == 0 ? 2.4 : -1.6), 0, i < 2 ? 2 : -2.2), 9);
      art(0, "sung_star", 1, v(2.8), 14);
      cue(0, "sung_storm", 0.7);
   }

   /** 77, the ant nest: nobody has been this fast. Mutilation, with everything that means */
   private void raid() {
      cut(5).a(pt(P), v(-3.4), IN, 0).clip("s_dash", 0, 5).pose(Pose.STAND).lines(0.8);
      title();
      art(0, "sung_rush", 1, null, 5);
      cue(0, "sung_swift", 1.2);
      cut(3).a(v(-3.4), v(-1.2), IN, 0).clip("s_pass", 0, 3).pose(Pose.STAND);
      cut(7).a(v(-1.2), v(2.6, 0, 0.6), SNAP, 0).clip("s_pass", 3, 9).pose(Pose.HURT);
      art(0, "sung_cut_X", 1.3, null, 9);
      hit(0, 0.05);
      cue(0, "sung_cut", 1.1);
      ev(0, Kind.SPARKS, 1.2);
      double[][] at = {{2.6, 0.6}, {-0.4, 1.8}, {-1.8, -0.4}, {0.3, -1.8}, {1.7, 0.6}, {-0.8, 1.5}, {-1.3, 0}};
      String[] clip = {"slash1", "slash2", "slash1", "slash2", "slash3", "slash1"};
      double[] on = {4, 4, 4, 4, 7, 4};
      for (int i = 0; i < 6; i++) {
         round(i == 4 ? 8 : 6, v(at[i][0], 0, at[i][1]), v(at[i + 1][0], 0, at[i + 1][1]), clip[i], on[i], "YlXrWX".charAt(i), 1.1, 0.025, 1.1 + 0.06 * i, i % 2 == 0 ? Pose.HURT : Pose.SLUMP);
         if (i % 2 == 0) art(2, "sung_echo", 1, null, 6);
      }
      cut(3).clip("s_rise", 0, 3).pose(Pose.SLUMP);
      go(9, v(0, 6.4, 0), OUT, 0).v(v(0), v(1.2, 6.6, 0), OUT, 0).clip("s_rise", 3, 12).pose(Pose.RISE).lines(0.7);
      art(0, "sung_kick", 1.5, null, 7);
      slam(0, 0.06, 1.3);
      cue(0, "sung_impact_heavy", 1.25);
      // in the air there is nothing to hold on to except him
      double[][] sky = {{0, 6.4, 0}, {2.6, 7.2, 1.0}, {-0.2, 7.6, 0.6}, {2.4, 6.6, -1}, {0, 7.4, 0}};
      for (int i = 0; i < 4; i++) {
         cut(6).a(v(sky[i][0], sky[i][1], sky[i][2]), v(sky[i + 1][0], sky[i + 1][1], sky[i + 1][2]), SNAP, 0).v(v(1.2, 6.6 + 0.12 * i, 0), v(1.2, 6.7 + 0.12 * i, 0), L, 0).clip("s_pass", 1, 7).pose(Pose.HURT).lines(0.6);
         knife(2, "XSYW".charAt(i), 1.25, 0.03, 1, 1.25 + 0.06 * i);
         art(0, "sung_rush", 1, null, 5);
      }
      cut(24).a(v(0, 7.4, 0), v(0.1, 7.2, 0), L, 0).clip("s_flurry", 0, 24).v(v(1.2, 7.1, 0), v(1.4, 6.9, 0), L, 0).pose(Pose.HURT).lines(0.7);
      art(0, "sung_storm", 3, null, 22);
      for (int i = 0; i < 12; i++) knife(1 + 2 * i, "RlSrLXRlSrYX".charAt(i), 1.05 + 0.02 * i, 0.016, 0.8 + 0.03 * i, 1.05 + 0.04 * i);
      cut(6).a(v(0.1, 7.2, 0), v(0.9, 8.6, 0), OUT, 0).clip("s_fall", 2, 8).pose(Pose.FALL);
      cut(5).a(v(0.9, 8.6, 0), v(1.2), IN, 0).v(v(1.4, 6.9, 0), v(2.8), IN, 0).clip("s_fall", 8, 12).pose(Pose.FALL, 1).drill().lines(1);
      art(0, "sung_cut_D", 1.7, null, 9);
      slam(0, 0.08, 1.8);
      cut(8).v(v(2.8), v(3, -0.4, 0), OUT, 0).clip("s_fall", 12, 18).pose(Pose.LIE);
      crater(v(2.8), 3.2, 0.95);
      go(10, v(-3), OUT, 1.8).clip("s_hand", 0, 12).pose(Pose.LIE);
      art(0, "sung_rain", 4.4, v(3), 34);
      cue(0, "sung_system", 0.8);
      cut(15).clip("s_hand", 16, 28).pose(Pose.LIE);
      for (int i = 0; i < 5; i++) { hit(i * 2, 0.02); cue(i * 2, "sung_pierce", 1.1 + 0.06 * i); rumble(i * 2, 0.6, 3); }
      ev(10, Kind.FINAL, 4.4, v(3), 0, null);
      flip(10, 1);
      art(10, "sung_lines", 5, null, 14);
      art(10, "sung_thorns", 4, v(3), 18);
      art(10, "sung_petals", 3.4, v(3, 0.6, 0), 34);
      rumble(10, 2.1, 18);
      cue(10, "sung_impact_heavy", 0.85);
      cue(11, "sung_crash", 0.85);
   }

   /** 78, a dragon's heart where his own was: with every beat something else gives way */
   private void blackHeart() {
      cut(7).clip("burst", 0, 6).pose(Pose.STAND);
      title();
      art(0, "sung_grave", 4, null, 30);
      art(5, "sung_pulse", 6, null, 12);
      rumble(5, 1.4, 8);
      cue(5, "sung_gate", 0.6);
      cut(5).v(v(0), v(2.6, 0.5, 0), OUT, 0).clip("burst", 6, 10).pose(Pose.HURT);
      slam(0, 0.06, 1.4);
      go(7, v(1.0), IN, 0).v(v(2.6, 0.5, 0), v(3), OUT, 0).clip("s_dash", 0, 7).pose(Pose.SLUMP).lines(0.8);
      art(0, "sung_rush", 1, null, 7);
      cue(0, "sung_swift", 0.95);
      go(8, v(1.7), IO, 0).clip("slash1", 0, 8).pose(Pose.HURT);
      knife(4, 'O', 1.3, 0.05, 1.2, 0.85);
      go(8, v(1.9), IO, 0).clip("slash2", 0, 8).pose(Pose.SLUMP);
      knife(4, 'o', 1.3, 0.05, 1.2, 0.88);
      go(11, v(2.0), IO, 0).clip("slash3", 0, 11).pose(Pose.HURT);
      knife(7, 'X', 1.4, 0.06, 1.3, 0.8);
      art(8, "sung_pulse", 5, null, 10);
      cue(8, "sung_gate", 0.7);
      thrown(9, v(8.5, 0.6, 0), 0.8, 1.4);
      now.clip("slash3", 11, 13);
      hit(0, 0.03);
      // no hands: he takes him out of the air and gives him back to the ground, twice
      cut(5).a(v(2), v(3.6), OUT, 0).clip("s_hand", 0, 5).v(v(8.5, 0.6, 0), v(7.4, 1.4, 0), OUT, 0).pose(Pose.HELD);
      art(0, "sung_authority", 1.35, null, 40);
      cue(0, "sung_storm", 1.1);
      cut(8).clip("s_hand", 10, 18).v(v(7.4, 1.4, 0), v(7.2, 5.4, 0), OUT, 0).pose(Pose.HELD);
      cut(4).clip("s_hand", 18, 21).v(v(7.2, 5.4, 0), v(7.2), IN, 0).pose(Pose.FALL, 1).lines(0.8);
      cut(6).clip("s_hand", 21, 16).v(v(7.2), v(7.0, 1, 0), OUT, 0).pose(Pose.HELD);
      slam(0, 0.08, 1.7);
      crater(v(7.2), 2.6, 0.95);
      cut(7).clip("s_hand", 14, 18).v(v(7.0, 1, 0), v(5.4, 6.4, 0), OUT, 0).pose(Pose.HELD);
      cut(5).clip("s_hand", 18, 22).v(v(5.4, 6.4, 0), v(5.2), IN, 0).pose(Pose.FALL, 1).lines(1);
      cut(6).clip("s_hand", 22, 28).v(v(5.2), v(5.2, -0.3, 0), OUT, 0).pose(Pose.LIE);
      slam(0, 0.09, 1.9);
      crater(v(5.2), 3.4, 0.85);
      art(0, "sung_thorns", 3, v(5.2), 14);
      go(6, v(4), IN, 0).clip("s_dash", 0, 6).v(v(5.2, -0.3, 0), v(5.2, 0.7, 0), OUT, 0).pose(Pose.SLUMP).lines(0.7);
      art(0, "sung_rush", 1, null, 6);
      go(18, v(4.4), L, 0).v(v(5.2, 0.7, 0), v(5.8, 1, 0), L, 0).clip("s_flurry", 0, 18).pose(Pose.HURT).lines(0.6);
      for (int i = 0; i < 8; i++) knife(1 + 2 * i, "RlXrLXSX".charAt(i), 1.15, 0.018, 1, 0.9 + 0.04 * i);
      // the hand on his chest, and the heart beats once more
      cut(8).clip("s_fist", 0, 8).pose(Pose.HELD);
      art(0, "sung_gale", 4, v(5.8), 10);
      cue(0, "sung_gate", 0.55);
      cut(15).clip("s_fist", 8.5, 21).v(v(5.8, 1, 0), v(13), OUT, 1.2).pose(Pose.TUMBLE, 1.5).drill();
      ev(0, Kind.FINAL, 4.6, v(5.8), 0, null);
      flip(0, 1);
      art(0, "sung_pulse", 10, v(5.8, 1.1, 0), 16);
      art(2, "sung_pulse", 7, v(5.8, 1.1, 0), 13);
      art(0, "sung_fist", 1.8, null, 9);
      art(0, "sung_thorns", 6, v(5.8), 22);
      art(0, "sung_smoke", 3, v(5.8), 1);
      ev(1, Kind.SHOCK, 13, v(5.8, 0.4, 0), 0, null);
      rumble(0, 2.5, 26);
      cue(0, "sung_impact_heavy", 0.7);
      cue(1, "sung_crash", 0.75);
   }

   /** 79, the Shadow Monarch: the lights go out, and everybody he ever beat is standing there */
   private void eternalNight() {
      cut(6).clip("s_arise", 5, 11).pose(Pose.STAND);
      title();
      art(0, "sung_grave", 7, null, 90);
      art(0, "sung_wings", 2.7, null, 30);
      cue(0, "sung_gate", 0.6);
      cut(8).clip("s_arise", 11, 19).pose(Pose.HURT);
      art(0, "sung_pillars", 4, v(0), 20);
      art(0, "sung_hands", 3, v(0), 30);
      hit(2, 0.03);
      ev(1, Kind.SHOCK, 12, pt(P, 0, 0.1, 0), 0, null);
      rumble(1, 1.6, 14);
      cue(1, "sung_arise", 0.85);
      soldier(1, 83, "slash3", v(-0.4, 0, 3.2), 1.5, 28);
      soldier(5, 84, "slash3", v(0.5, 0, -3.2), 1.6, 28);
      cut(5).a(pt(P), v(-1.5), IN, 0).clip("s_dash", 0, 5).pose(Pose.HELD).lines(0.8);
      art(0, "sung_rush", 1, null, 5);
      double[][] at = {{-1.5, 0}, {-0.4, 1.5}, {1.6, 0.2}, {0.2, -1.6}, {-1.5, 0}};
      String[] clip = {"slash1", "slash2", "slash3", "slash1"};
      double[] on = {4, 4, 7, 4};
      for (int i = 0; i < 4; i++) {
         round(8, v(at[i][0], 0, at[i][1]), v(at[i + 1][0], 0, at[i + 1][1]), clip[i], on[i], "LlXY".charAt(i), 1.2, 0.03, 0.95 + 0.05 * i, i % 2 == 0 ? Pose.HURT : Pose.SLUMP);
         hit(6, 0.015);
         ev(6, Kind.SPARKS, 0.8);
      }
      // up, by nothing at all
      go(7, v(-3), OUT, 0.4).clip("s_hand", 0, 7).pose(Pose.HELD);
      art(2, "sung_authority", 1.5, null, 34);
      cue(1, "sung_storm", 1.0);
      cut(10).clip("s_hand", 9, 18).v(v(0), v(0.4, 4.8, 0), OUT, 0).pose(Pose.HELD);
      soldier(0, 85, "slash3", v(3.6, 0, 0), 0.4, 28);
      cut(8).a(v(-3), v(-1.6, 4.8, 0), OUT, 0.8).clip("s_rise", 3, 12).pose(Pose.HELD);
      cue(0, "sung_swift", 0.9);
      hit(2, 0.04);
      cut(20).a(v(-1.6, 4.8, 0), v(-0.8, 5, 0), L, 0).v(v(0.4, 4.8, 0), v(0.6, 5, 0), L, 0).clip("s_flurry", 0, 20).pose(Pose.HURT).lines(0.6);
      for (int i = 0; i < 9; i++) knife(1 + 2 * i, "RlXrLYRlX".charAt(i), 1.2, 0.018, 1, 1 + 0.04 * i);
      art(0, "sung_storm", 3.6, null, 18);
      art(6, "sung_echo", 4, null, 8);
      cut(8).a(v(-0.8, 5, 0), v(0, 6.6, 0), OUT, 0).clip("s_throw", 1, 10).pose(Pose.HURT);
      art(2, "sung_knives", 5, null, 7);
      art(5, "sung_knives", 5, null, 7);
      hit(5, 0.04);
      cue(2, "sung_pierce", 1.1);
      cue(5, "sung_pierce", 1.2);
      cut(6).a(v(0, 6.6, 0), v(0.1, 6.9, 0), OUT, 0).clip("s_fall", 3, 9).pose(Pose.FALL);
      art(0, "sung_wings", 3.2, null, 24);
      cue(0, "sung_gate", 0.7);
      cut(6).a(v(0.1, 6.9, 0), v(-0.6), IN, 0).v(v(0.6, 5, 0), v(1), IN, 0).clip("s_fall", 9, 12).pose(Pose.FALL, 1).drill().lines(1);
      art(0, "sung_cut_D", 1.9, null, 10);
      slam(0, 0.1, 2);
      cue(0, "sung_cut", 0.7);
      cut(8).v(v(1), v(1.2, -0.4, 0), OUT, 0).clip("s_fall", 12, 18).pose(Pose.LIE);
      crater(v(1), 4, 0.8);
      art(0, "sung_thorns", 4, v(1), 16);
      // and then all of them, and him, at once
      go(8, v(-2.6), OUT, 0.8).clip("s_arise", 7, 15).pose(Pose.KNEEL);
      art(0, "sung_grave", 6, v(1), 40);
      soldier(0, 83, "slash1", v(1, 0, 2.7), 0.8, 22);
      soldier(0, 84, "slash1", v(1.4, 0, -2.7), 0.8, 22);
      soldier(0, 85, "slash1", v(4.4), 0.6, 24);
      soldier(1, 86, "slash1", v(-1.2, 0, -2.6), 0.8, 22);
      art(1, "sung_hands", 3, v(1), 24);
      cue(0, "sung_arise", 0.7);
      hit(5, 0.03);
      cut(4).a(v(-2.6), v(-0.4), IN, 0).clip("s_pass", 0, 3).pose(Pose.HELD).lines(1);
      cut(16).a(v(-0.4), v(5.8, 0, 0.6), SNAP, 0).clip("s_pass", 3, 14).pose(Pose.SLUMP).away();
      art(0, "sung_cut_X", 2.2, null, 11);
      art(0, "sung_line", 11, null, 22);
      hit(0, 0.05);
      cue(0, "sung_cut", 0.65);
      ev(5, Kind.FINAL, 5.4, v(1), 0, null);
      flip(5, 1);
      art(5, "sung_thorns", 7.5, v(1), 26);
      art(5, "sung_lines", 5.5, null, 16);
      art(5, "sung_gale", 8, v(1), 18);
      art(5, "sung_petals", 4, v(1, 0.6, 0), 40);
      ev(6, Kind.SHOCK, 14, v(1, 0.4, 0), 0, null);
      rumble(5, 2.5, 26);
      cue(5, "sung_impact_heavy", 0.68);
      cue(6, "sung_crash", 0.7);
   }

   /** 81, the spirit body: he does not cut any more. He closes his hand, and it is the size of a house */
   private void monarchHand() {
      cut(8).clip("s_fist", 0, 8).a(pt(P), v(-2), IN, 0).pose(Pose.STAND);
      title();
      art(0, "sung_grave", 6, null, 70);
      cue(0, "sung_gate", 0.5);
      thrown(8, v(6.4, 0.8, 0), 0.8, 2);
      now.clip("s_fist", 8.5, 14);
      art(0, "sung_fist", 1.8, null, 9);
      hit(0, 0.07);
      flip(0, 1);
      rumble(0, 1.6, 10);
      cue(0, "sung_impact_heavy", 0.75);
      // the arm behind him is longer than his own
      cut(9).clip("s_hand", 0, 9).v(v(6.4, 0.8, 0), v(7.2), IN, 0).pose(Pose.LIE);
      art(0, "sung_giant", 4, v(7.2), 9);
      cut(5).clip("slash3", 6, 11).v(v(7.2), v(7.2, -0.4, 0), OUT, 0).pose(Pose.LIE);
      slam(0, 0.08, 2);
      crater(v(7.2), 3.6, 0.75);
      go(9, v(5), IN, 0).clip("s_dash", 0, 9).v(v(7.2, -0.4, 0), v(7.2, 0.4, 0), IO, 0).pose(Pose.KNEEL).lines(0.7);
      art(0, "sung_rush", 1, null, 9);
      rumble(0, 0.7, 9);
      cue(0, "sung_crash", 1.2);
      go(9, v(5.5), IO, 0).clip("slash1", 0, 9).pose(Pose.HURT);
      knife(4, 'R', 1.3, 0.05, 1.5, 0.7);
      art(4, "sung_fist", 1, null, 9);
      go(9, v(5.7), IO, 0).clip("slash2", 0, 9).pose(Pose.SLUMP);
      knife(4, 'r', 1.3, 0.05, 1.5, 0.72);
      cut(6).clip("s_fist", 3, 8.5).pose(Pose.HURT);
      cut(10).clip("s_fist", 8.5, 13).v(v(7.2, 0.4, 0), v(8.4, 4.4, 0), OUT, 0).pose(Pose.RISE).lines(0.8);
      art(0, "sung_fist", 1.8, null, 10);
      slam(0, 0.08, 2.1);
      art(0, "sung_thorns", 3, v(7.2), 14);
      cue(0, "sung_impact_heavy", 0.7);
      // he is taken out of the sky
      cut(7).clip("s_hand", 0, 7).v(v(8.4, 4.4, 0), v(8.2, 4.1, 0), OUT, 0).pose(Pose.HELD);
      art(0, "sung_authority", 2, null, 26);
      cue(0, "sung_storm", 0.75);
      hit(3, 0.04);
      rumble(2, 0.8, 8);
      cut(8).clip("s_hand", 11, 18).v(v(8.2, 4.1, 0), v(7, 5, 0), IO, 0).pose(Pose.HELD);
      hit(3, 0.04);
      cut(5).clip("s_hand", 18, 22).v(v(7, 5, 0), v(6.6), IN, 0).pose(Pose.FALL, 1).drill().lines(1);
      cut(8).clip("s_hand", 22, 28).v(v(6.6), v(6.6, -0.8, 0), OUT, 0).pose(Pose.LIE);
      slam(0, 0.1, 2.4);
      crater(v(6.6), 5, 0.65);
      art(0, "sung_thorns", 5.4, v(6.6), 18);
      // left, right, and then he jumps
      cut(9).clip("slash1", 0, 7).pose(Pose.LIE);
      art(0, "sung_giant", 4.2, v(6.6), 7);
      hit(7, 0.05);
      ev(7, Kind.SHOCK, 7, v(6.6, 0.2, 0), 0, null);
      rumble(7, 1.7, 8);
      cue(7, "sung_crash", 0.85);
      cut(9).clip("slash2", 0, 7).pose(Pose.LIE);
      art(0, "sung_giant", 4.6, v(6.6), 8);
      hit(8, 0.05);
      ev(8, Kind.SHOCK, 8, v(6.6, 0.2, 0), 0, null);
      rumble(8, 1.8, 8);
      cue(8, "sung_crash", 0.78);
      go(11, v(5.4, 4.6, 0), OUT, 0).clip("s_fall", 0, 9).pose(Pose.LIE);
      art(0, "sung_wings", 4, null, 24);
      cue(0, "sung_gate", 0.55);
      cut(5).a(v(5.4, 4.6, 0), v(5), IN, 0).clip("s_fall", 9, 12).pose(Pose.LIE).lines(1);
      art(0, "sung_giant", 6, v(6.6), 5);
      cut(16).clip("s_fall", 12, 18).pose(Pose.LIE);
      fatal(6.8, v(6.6), 0.6);
      art(0, "sung_thorns", 9, v(6.6), 28);
      art(0, "sung_smoke", 4, v(6.6), 1);
      art(0, "sung_gale", 8, v(6.6), 18);
      art(0, "sung_hands", 6, v(6.6), 24);
   }

   /** 82, the other time line: he has done this before. He is standing where he will be needed */
   private void lastGate() {
      cut(5).clip("signature", 0, 5).pose(Pose.STAND);
      title();
      art(0, "sung_rift", 1.7, pt(P, 0.8, 1.2, 0), 12);
      cue(0, "sung_gate", 1.2);
      double[][] at = {{-1.6, 0}, {1.6, 0.9}, {-0.5, -1.9}, {0.9, 1.8}, {-1.7, 0.5}};
      String[] clip = {"slash1", "slash2", "slash3", "slash5"};
      double[] on = {4, 4, 7, 9};
      for (int i = 0; i < 4; i++) {
         // out of one crack, a cut, and into the next
         cut(9).a(v(at[i][0], 0, at[i][1]), v(at[i][0] * 0.75, 0, at[i][1] * 0.75), OUT, 0).clip(clip[i], on[i] - 4, on[i] + 5).pose(i % 2 == 0 ? Pose.HURT : Pose.SLUMP);
         ev(0, Kind.VANISH, 0.7, v(at[i][0], 1, at[i][1]), 0, null);
         art(0, "sung_rift", 1.5, v(at[i][0] * 1.25, 1.2, at[i][1] * 1.25), 11);
         knife(4, "LlKW".charAt(i) == 'K' ? 'X' : "LlKW".charAt(i), 1.2, 0.04, 1.1, 1.1 + 0.06 * i);
         art(5, "sung_echo", 1 + i % 2, null, 8);
         hit(7, 0.015);
         cue(0, "sung_swift", 1.2 + 0.05 * i);
      }
      cut(10).a(v(-1.7, 0, 0.5), v(-1.2), OUT, 0).clip("cross", 0, 10).pose(Pose.HURT);
      knife(6, 'W', 1.3, 0.05, 1.2, 0.95);
      cut(8).clip("cross", 10, 18).v(v(0), v(4), OUT, 0.9).pose(Pose.TUMBLE, 1);
      knife(2, 'X', 1.4, 0.06, 1.4, 0.85);
      ev(2, Kind.SHOCK, 3.4, null, 2, null);
      // he falls into a crack, and out of the sky
      cut(5).v(v(4), v(6.4), L, 0).clip("s_hand", 0, 6).pose(Pose.TUMBLE, 1);
      art(0, "sung_rift", 2.4, v(6.6, 1.2, 0), 13);
      cue(1, "sung_gate", 1.35);
      cut(9).v(v(0.6, 5.4, 0), v(0.6, 3.6, 0), IN, 0).a(v(-1.2), v(-0.7, 3.4, 0), OUT, 0).clip("s_rise", 3, 12).pose(Pose.FALL, 0.6);
      art(0, "sung_rift", 2.4, v(0.6, 6.2, 0), 14);
      cue(0, "sung_swift", 1.0);
      double[][] sky = {{-0.7, 3.4, 0}, {1.9, 4.1, 0.8}, {0.3, 4.4, -1.4}, {-0.6, 4, 0.6}};
      for (int i = 0; i < 3; i++) {
         cut(7).a(v(sky[i][0], sky[i][1], sky[i][2]), v(sky[i + 1][0], sky[i + 1][1], sky[i + 1][2]), SNAP, 0).v(v(0.6, 3.6 + 0.15 * i, 0), v(0.6, 3.75 + 0.15 * i, 0), L, 0).clip("s_pass", 1, 8).pose(Pose.HURT).lines(0.6);
         knife(2, "YXW".charAt(i), 1.3, 0.04, 1.1, 1.2 + 0.07 * i);
         art(2, "sung_crack", 1.7, null, 11);
         art(4, "sung_echo", 2, null, 7);
      }
      cut(18).a(v(-0.6, 4, 0.6), v(-0.5, 4.1, 0), L, 0).v(v(0.6, 4.05, 0), v(0.8, 4.1, 0), L, 0).clip("s_flurry", 0, 18).pose(Pose.HURT).lines(0.6);
      for (int i = 0; i < 8; i++) knife(1 + 2 * i, "RlXrLWYX".charAt(i), 1.15, 0.018, 1, 1.1 + 0.05 * i);
      art(4, "sung_echo", 3, null, 7);
      art(11, "sung_echo", 3, null, 8);
      cut(6).a(v(-0.5, 4.1, 0), v(0, 5.6, 0), OUT, 0).clip("s_fall", 2, 8).pose(Pose.FALL);
      cut(5).a(v(0, 5.6, 0), v(0.2), IN, 0).v(v(0.8, 4.1, 0), v(1.6), IN, 0).clip("s_fall", 8, 12).pose(Pose.FALL, 1).drill().lines(1);
      art(0, "sung_cut_O", 1.8, null, 9);
      slam(0, 0.08, 1.8);
      cut(7).v(v(1.6), v(1.7, -0.3, 0), OUT, 0).clip("s_fall", 12, 18).pose(Pose.LIE);
      crater(v(1.6), 3.2, 0.95);
      // the last gate, and nobody comes out of it
      go(9, v(-2.6), OUT, 0.6).v(v(1.7, -0.3, 0), v(1.6, 1.3, 0), IO, 0).clip("s_hand", 3, 13).pose(Pose.HELD);
      art(0, "sung_rift", 4.6, v(2.6, 2, 0), 40);
      art(2, "sung_authority", 1.3, null, 22);
      cue(0, "sung_gate", 0.7);
      rumble(0, 1, 12);
      cut(4).a(v(-2.6), v(-0.2, 0.6, 0), IN, 0).clip("s_pass", 0, 3).pose(Pose.HELD).lines(1);
      cut(16).a(v(-0.2, 0.6, 0), v(6.6), SNAP, 0).clip("s_pass", 3, 14).pose(Pose.HELD).away();
      art(0, "sung_cut_X", 2, null, 10);
      art(0, "sung_line", 10, null, 20);
      hit(0, 0.06);
      cue(0, "sung_cut", 0.75);
      ev(5, Kind.FINAL, 4.6, v(1.6), 0, null);
      flip(5, 1);
      art(5, "sung_crack", 5, v(1.6, 1.4, 0), 16);
      art(5, "sung_crack", 3.6, v(1.6, 2.2, 0.8), 14);
      art(5, "sung_lines", 4.6, null, 14);
      art(5, "sung_petals", 4, v(1.6, 1, 0), 36);
      ev(6, Kind.SHOCK, 12, v(1.6, 0.4, 0), 0, null);
      rumble(5, 2.3, 22);
      cue(5, "sung_impact_heavy", 0.8);
      cue(6, "sung_gate", 0.6);
   }

   /** held: the chain and the hook until the job changed; since then his hand stays where it is and the other one comes */
   private void hook() {
      double near = 1.5;
      if (form < 74) {
         cut(5).clip("grip", 0, 5).pose(Pose.STAND);
         cue(1, "sung_swift", 1.25);
         cut(6).clip("grip", 5, 9).v(v(0), pt(P, near, 0.2, 0), IN, 0.4).pose(Pose.FLY).lines(0.4);
         hit(0, 0.06);
         art(-2, "chain", 0.05, null, 10);
         cue(0, "sung_guard", 1.2);
         cut(5).clip("grip", 9, 14).v(pt(P, near, 0.2, 0), pt(P, near, 0, 0), IN, 0).pose(Pose.HURT);
         knife(2, form == 72 ? 'L' : 'T', 1.15, 0.14, 1.2, 1.05);
         round(8, pt(P), pt(P, near + 0.4, 0, 1.3), "slash1", 4, form == 72 ? 'U' : 'R', 1.1, 0.12, 1.15, Pose.HURT);
         cut(5).clip(form == 73 ? "slash3" : "slash5", form == 73 ? 2 : 4, form == 73 ? 7 : 9).a(pt(P, near + 0.4, 0, 1.3), pt(P, near - 1.3, 0, 0), IO, 0).pose(Pose.SLUMP);
         sent(10, 8, 0.9, 0.6, 1.7);
         art(-4, form == 73 ? "sung_kick" : "sung_cut_S", 1.4, null, 8);
         art(-4, "sung_lines", 2, null, 11);
         cue(-4, "sung_impact_heavy", 1.15);
         return;
      }
      cut(5).clip("s_hand", 0, 4).pose(Pose.STAND);
      art(1, "sung_authority", form == 81 ? 1.9 : 1.25, null, 26);
      cue(2, "sung_storm", 1.15);
      cut(8).clip("s_hand", 5, 14).v(v(0), v(-0.2, 2.6, 0), OUT, 0).pose(Pose.HELD);
      hit(0, 0.08);
      hit(5, 0.06);
      rumble(0, 0.6, 8);
      cut(4).clip("s_hand", 17, 20.5).v(v(-0.2, 2.6, 0), v(0), IN, 0).pose(Pose.FALL, 1).lines(0.7);
      cut(5).clip("s_hand", 20.5, 25).v(v(0), v(-0.3, 0.9, 0), OUT, 0).pose(Pose.HURT);
      slam(0, 0.12, 1.6);
      ev(0, Kind.SHOCK, 4, v(0, 0.1, 0), 0, null);
      art(0, "sung_thorns", 1.8, v(0), 12);
      cue(0, "sung_crash", 1.1);
      if (form == 81) {
         cut(6).a(pt(P), v(-2.2), IN, 0).clip("s_fist", 2, 8.5).pose(Pose.HURT).lines(0.7);
         sent(10, 9.5, 1.1, 0.6, 2.3);
         art(-4, "sung_fist", 1.6, null, 9);
      } else {
         cut(6).a(pt(P), v(-1.7), IN, 0).clip(form == 76 ? "slash3" : "s_pass", form == 76 ? 1 : 0, form == 76 ? 7 : 3).pose(Pose.HURT).lines(0.7);
         art(0, "sung_rush", 1, null, 6);
         sent(10, 8.5, 0.9, 0.6, 1.9);
         art(-4, form == 76 ? "sung_cut_O" : "sung_cut_X", 1.6, null, 9);
         if (form == 76) art(-4, "sung_bolt", 1.4, v(-0.3), 9);
         else if (form == 75) art(-4, "sung_ice", 7, null, 16);
         else if (form == 82) art(-4, "sung_crack", 1.8, v(0, 1.2, 0), 12);
         else art(-4, "sung_smoke", 1.4, v(0), 1);
      }
      cue(-4, "sung_impact_heavy", 1.0);
   }

   /** a pursuit: the assassin outruns what he has thrown; the monarch lets go of it, and it stops */
   private void hunt() {
      fly(7, v(3.4, 1, 0), 0.7).a(pt(P), v(0.8), IN, 0).clip("s_dash", 0, 7).lines(0.7);
      art(0, "sung_rush", 1, null, 7);
      cue(0, "sung_swift", 1.1);
      if (form >= 74 && variant == 1) {
         cut(7).v(v(3.4, 1, 0), v(4.2, 4.4, 0), OUT, 0).a(v(0.8), v(1.6), OUT, 0).clip("s_hand", 3, 12).pose(Pose.HELD);
         art(0, "sung_authority", form == 81 ? 1.9 : 1.3, null, 14);
         hit(1, 0.08);
         cue(0, "sung_storm", 1.2);
         cut(5).v(v(4.2, 4.4, 0), v(6.6), IN, 0).clip("s_hand", 17, 21).pose(Pose.FALL, 1).drill().lines(1);
         strike(0, 1.2);
         cut(12).v(v(6.6), v(6.8, -0.6, 0), SNAP, 0).clip("s_hand", 21, 28).pose(Pose.LIE);
         crash(v(6.6), form == 81 ? 4 : 2.8);
         art(0, form == 75 ? "sung_thorns" : "sung_hands", 2.8, v(6.6), 14);
         cue(0, "sung_crash", 0.95);
         return;
      }
      for (int i = 0; i < 2; i++) {
         cut(7).a(v(i == 0 ? 0.8 : 2.4, 0, i == 0 ? 0 : 1.6), v(i == 0 ? 2.4 : 5.6, 0, i == 0 ? 1.6 : 1.2), IO, 0).v(v(3.4 + i * 0.8, 1 + 0.4 * i, 0), v(4.2 + i * 0.8, 1.4 + 0.2 * i, 0), OUT, 0).clip(i == 0 ? "slash1" : "slash2", 0, 7).pose(Pose.HURT).lines(0.5);
         knife(4, Sung.dual(form) ? i == 0 ? 'X' : 'l' : i == 0 ? 'R' : 'L', 1.1, 0.08, 1, 1.1 + 0.1 * i);
         art(0, "sung_rush", 1, null, 6);
      }
      cut(6).a(v(5.6, 0, 1.2), v(3.6, 3.2, 0), OUT, 0).clip("s_fall", 3, 9).pose(Pose.HURT);
      cut(6).a(v(3.6, 3.2, 0), v(5.4), IN, 0).v(v(5, 1.6, 0), v(7), IN, 0).clip("s_fall", 9, 12.5).pose(Pose.FALL, 1).drill().lines(1);
      art(0, Sung.dual(form) ? "sung_cut_D" : "sung_cut_O", 1.5, null, 8);
      strike(0, 1.2);
      cue(0, "sung_cut", 0.8);
      cut(12).v(v(7), v(7.2, -0.6, 0), SNAP, 0).clip("s_fall", 12.5, 18).pose(Pose.LIE);
      crash(v(7), 2.7);
      if (form == 76) art(0, "sung_bolt", 1.8, v(7), 10);
      else if (form >= 74) art(0, "sung_thorns", 2.6, v(7), 13);
      art(0, "sung_petals", 1.6, v(7, 0.5, 0), 22);
      cue(0, "sung_crash", 1.0);
   }

   // ================================================================== inside an ordinary fight

   // ================================================================== LIVE GRIPS: nobody's camera is taken, and the held one can still answer
   private void clinch() {
      if (Luffy.is(form)) { GrandLine.score(this); return; }
      if (Sung.is(form)) { hook(); return; }
      if (Jin.is(form)) { snowGrip(); return; }
      if (variant == 1) {
         switch (form) {
            case 41 -> oneStroke();
            case 42 -> kickAndCut();
            case 45 -> blinding();
            case 46 -> burningTouch();
            default -> violetStep();
         }
         return;
      }
      switch (form) {
         case 1, 2, 3 -> chainHook();
         case 31, 32, 33 -> crystalBond();
         case 41 -> finger();
         case 42 -> changePlaces();
         case 43 -> weight();
         case 44 -> fromBehind();
         case 45 -> caught();
         case 46 -> throat();
         case 47 -> armBreaker();
         case 48 -> claws();
         case 49 -> blackCoffin();
         default -> soulRope();
      }
   }

   /** he is there before the eye has moved */
   private void step(int len, Pt to, String clip, double a, double b, String sound) {
      ev(0, Kind.VANISH, 0.9, pt(P, 0, 1, 0), 0, null);
      now.a(pt(P), to, SNAP, 0).clip(clip, a, b);
      cue(0, sound, 1.0);
   }

   /** he goes flying, through whatever is in the way */
   private void sent(int len, double f, double u, double share, double power) {
      cut(len).v(now.victim.b(), v(f), OUT, u).pose(Pose.TUMBLE, 1).drill();
      now.clip(now.clip, now.from, now.from + 6);
      slam(0, share, power);
      ev(0, Kind.INVERT, 0.9, 2);
      cut(4).v(v(f), v(f + 0.7), OUT, 0).pose(Pose.LIE);
      ev(0, Kind.SHOCK, 2.6, v(f, 0.2, 0), 0, null);
   }

   /** 46: the hand closes round his throat, lifts him off his feet, and the other fist does the talking */
   private void throat() {
      cut(4).pose(Pose.STAND);
      step(4, v(-0.98), "c_choke", 0, 4, "aizen_step");
      cut(4).clip("c_choke", 4, 8).pose(Pose.HURT);
      hit(0, 0.08);
      ev(0, Kind.SHOCK, 1.5, null, 2, null);
      ev(0, Kind.RUMBLE, 0.6, 5);
      cue(0, "impact_heavy", 1.2);
      cut(12).clip("c_choke", 8, 22).v(v(0), v(0.02, 0.62, 0), IO, 0).pose(Pose.HELD);
      art(0, "grip", 1, null, 30);
      art(0, "arcs", 0.8, null, 26);
      ev(2, Kind.SHOCK, 3.4, v(-0.98, 0.1, 0), 0, null);
      cue(0, "aizen_pressure", 1.2);
      hit(4, 0.06);
      hit(9, 0.06);
      cut(14).clip("c_choke", 22, 36).pose(Pose.HELD);
      art(5, "fistcharge", 1, null, 9);
      hit(3, 0.06);
      rumble(6, 0.5, 8);
      cue(5, "aizen_field", 1.4);
      cut(2).clip("c_choke", 36, 38).pose(Pose.HURT);
      sent(9, 8.5, 1.1, 0.7, 2.0);
      now.clip("c_choke", 42, 48);
      art(-4, "arcs", 1.2, null, 10);
      cue(-4, "aizen_collapse", 1.3);
   }

   /** 47: one arm, both hands, and a foot against his ribs */
   private void armBreaker() {
      cut(4).pose(Pose.STAND);
      step(4, v(-1.0), "c_wrench", 0, 5, "aizen_step");
      cut(12).clip("c_wrench", 5, 14).v(v(0), v(0, 0.12, 0), IO, 0).pose(Pose.HURT);
      hit(0, 0.1);
      art(0, "arcs", 0.7, null, 12);
      for (int i = 0; i < 4; i++) ev(i * 3, Kind.SPARKS, 0.7);
      rumble(0, 0.5, 11);
      cue(0, "aizen_binding", 1.2);
      cut(4).clip("c_wrench", 14, 20).v(v(0, 0.12, 0), v(-0.25, 0.2, 0), IN, 0);
      cut(9).clip("c_wrench", 20, 30).v(v(-0.25, 0.2, 0), v(6), OUT, 1.2).pose(Pose.TUMBLE, 1.2).drill();
      slam(0, 0.7, 1.8);
      ev(0, Kind.INVERT, 0.9, 3);
      ev(0, Kind.SLASH, 2.4, 2);
      art(0, "fountain", 1.1, null, 9);
      art(0, "blood", 2.6, null, 1);
      cue(0, "aizen_cut", 0.8);
      cue(0, "v5_break", 1.2);
      cut(4).v(v(6), v(6.6), OUT, 0).pose(Pose.LIE);
   }

   /** 45: the blow lands in an open palm; the rest is his own weight */
   private void caught() {
      cut(4).pose(Pose.HURT);
      step(4, v(-0.95), "c_catch", 0, 4, "aizen_step");
      cut(11).clip("c_catch", 4, 14).pose(Pose.HURT);
      hit(0, 0.08);
      ev(0, Kind.SHOCK, 3, null, 2, null);
      art(0, "whiteshell", 1.0, null, 12);
      cue(0, "aizen_guard", 0.9);
      cut(6).clip("c_catch", 14, 21).v(v(0), v(-0.9, 2.1, 0), IN, 0).pose(Pose.RISE);
      ev(0, Kind.SHOCK, 2, null, 3, null);
      cut(4).clip("c_catch", 21, 25).v(v(-0.9, 2.1, 0), v(-2.4), IN, 0).pose(Pose.FALL, 0.4).turn(140);
      cut(7).clip("c_catch", 25, 34).v(v(-2.4), v(-2.6), SNAP, 0).pose(Pose.LIE).turn(180);
      slam(0, 0.7, 1.8);
      boom(0, 2.6, v(-2.5));
      ev(0, Kind.INVERT, 0.9, 2);
      cue(0, "aizen_collapse", 1.1);
   }

   /** 41: a fingertip on the forehead, a breath of silence, and he is gone */
   private void finger() {
      cut(4).pose(Pose.STAND);
      step(4, v(-1.05), "c_44_point", 0, 5, "aizen_step");
      cut(15).clip("c_44_point", 5, 6).pose(Pose.HURT);
      hit(0, 0.06);
      art(0, "ripple", 3.6, v(0), 16);
      art(0, "tip", 1, null, 15);
      cue(0, "aizen_seal", 1.2);
      sent(9, 10, 0.6, 0.8, 2.2);
      now.clip("c_44_point", 8, 20);
      ev(-9, Kind.SHOCK, 5, null, 2, null);
      cue(-9, "aizen_pressure", 1.0);
      cue(-9, "cine_sonic", 1.2);
   }

   /** 42: what he cut was never there; they have changed places */
   private void changePlaces() {
      cut(5).a(pt(P)).v(v(0), pt(P, 0.5, 0, 0), IN, 0).clip("c_41_show", 20, 28).pose(Pose.STAND);
      art(0, "images", 3, pt(P), 16);
      cue(0, "aizen_doubles", 1.0);
      cut(4).hide().pose(Pose.STAND);
      art(0, "shatter", 2.2, pt(P, 0, 1.1, 0), 26);
      ev(0, Kind.VANISH, 1, pt(P, 0, 1, 0), 0, null);
      cue(0, "aizen_hypnosis", 1.2);
      cut(12).a(pt(P, -0.9, 0, 0)).v(pt(P, 0.5, 0, 0)).clip("c_42_behind", 3, 14).pose(Pose.HURT);
      hit(0, 0.12);
      ev(0, Kind.SPARKS, 1);
      cue(0, "aizen_pierce", 1.1);
      cut(3).clip("c_42_cut", 0, 5).pose(Pose.HURT);
      cut(9).clip("c_42_cut", 6, 20).v(pt(P, 0.5, 0, 0), pt(P, 4.4, 0, 0), OUT, 0.5).pose(Pose.TUMBLE, 0.6);
      slam(0, 0.75, 1.5);
      ev(0, Kind.SLASH, 3.4, 1);
      art(0, "blood", 1.8, null, 1);
      ev(0, Kind.INVERT, 0.9, 2);
      cue(0, "aizen_cut", 0.9);
      cut(3).pose(Pose.LIE);
   }

   /** 43: he does not touch him at all; the ground does */
   private void weight() {
      cut(8).clip("c_43_palm", 0, 9).pose(Pose.STAND);
      art(0, "gravity", 3.6, null, 34);
      cue(0, "aizen_pressure", 0.9);
      cut(9).clip("c_43_palm", 9, 14).pose(Pose.KNEEL);
      hit(0, 0.12);
      boom(0, 2.4, v(0));
      rumble(0, 0.8, 10);
      hit(5, 0.08);
      cut(8).clip("c_43_crush", 0, 8).pose(Pose.KNEEL);
      hit(2, 0.08);
      ev(0, Kind.SHOCK, 5, v(0, 0.1, 0), 0, null);
      cut(9).clip("c_43_crush", 8, 18).v(v(0), v(0, -0.7, 0), SNAP, 0).pose(Pose.LIE);
      slam(0, 0.7, 2.2);
      boom(0, 4, v(0));
      ev(0, Kind.INVERT, 0.9, 3);
      art(0, "runes", 2.6, v(0), 12);
      cue(0, "aizen_collapse", 0.9);
   }

   /** 44: the step, then the voice behind him, then the hand through the back */
   private void fromBehind() {
      cut(5).a(pt(P)).hide().pose(Pose.STAND);
      ev(0, Kind.VANISH, 1.2, pt(P, 0, 1, 0), 0, null);
      cue(0, "aizen_step", 1.0);
      cut(12).a(v(1.05)).clip("c_44_polite", 4, 13).pose(Pose.STAND);
      ev(0, Kind.VANISH, 0.8);
      art(0, "eyes", 0.22, null, 13);
      cut(3).a(v(1.05)).clip("c_41_iai", 11, 14).pose(Pose.HURT);
      cut(3).a(v(1.05), v(-3.2), SNAP, 0).clip("c_41_iai", 14, 17).pose(Pose.HURT);
      ev(0, Kind.SLASH, 3.8, 1);
      hit(1, 0.25);
      cue(0, "aizen_unsheathe", 1.1);
      cut(6).clip("c_41_iai", 17, 24).away().pose(Pose.HURT);
      cut(8).clip("c_41_iai", 24, 34).away().v(v(0), v(2.6), OUT, 0.4).pose(Pose.TUMBLE, 0.5);
      slam(0, 0.6, 1.5);
      art(0, "blood", 2.6, null, 1);
      art(0, "cutside", 2.6, v(0, 1, 0), 14);
      ev(0, Kind.INVERT, 0.9, 2);
      cue(0, "aizen_cut", 0.85);
   }

   /** 48: he comes at him like an animal: three times across, once down */
   private void claws() {
      cut(5).pose(Pose.HURT);
      step(5, v(-1.5), "c_16_claw", 0, 5, "aizen_step");
      for (int i = 0; i < 3; i++) {
         cut(6).clip("c_16_claw", 5, 10).v(v(i * 0.5), v(i * 0.5 + 0.5, i * 0.35, 0), OUT, 0).a(v(-1.5 + i * 0.5), v(-1.0 + i * 0.5), OUT, 0).pose(Pose.HURT);
         hit(1, 0.09);
         ev(1, Kind.SLASH, 2.3, 4);
         ev(1, Kind.SPARKS, 1);
         art(1, "blood", 1, null, 1);
         rumble(1, 0.6, 4);
         cue(1, i % 2 == 0 ? "aizen_cut" : "aizen_flash", 0.8 + i * 0.1);
      }
      cut(6).a(v(0), v(0.5, 1.4, 0), OUT, 0).clip("c_slam_ground", 4, 12).pose(Pose.HURT);
      art(0, "jaws", 1.2, null, 12);
      cut(8).a(v(0.5, 1.4, 0), v(0.4), SNAP, 0).clip("c_slam_ground", 13, 24).v(v(1.5, 0.7, 0), v(1.7, -0.4, 0), SNAP, 0).pose(Pose.LIE);
      slam(0, 0.7, 2);
      boom(0, 3.4, v(1.7));
      ev(0, Kind.INVERT, 0.9, 3);
      cue(0, "aizen_collapse", 1.0);
   }

   /** 49: no incantation, and the box closes all the same */
   private void blackCoffin() {
      cut(7).clip("c_49_strain", 0, 8).pose(Pose.HURT);
      art(0, "runes", 2.4, v(0), 30);
      cue(0, "aizen_binding", 0.9);
      cut(16).clip("c_49_strain", 8, 20).v(v(0), v(0, 0.7, 0), IO, 0).pose(Pose.HELD);
      ev(0, Kind.COFFIN, 1, v(0), 26, null);
      for (int i = 0; i < 3; i++) hit(3 + i * 4, 0.05);
      cue(0, "aizen_field", 0.8);
      cut(4).clip("c_49_release", 0, 8).pose(Pose.HELD);
      cut(9).clip("c_49_release", 8, 18).v(v(0, 0.7, 0), v(0), IN, 0).pose(Pose.LIE);
      slam(0, 0.8, 2.2);
      art(0, "spears", 12, v(0), 10);
      ev(0, Kind.PILLAR, 1.6, v(0), 14, null);
      ev(0, Kind.INVERT, 0.9, 3);
      boom(0, 3, v(0));
      cue(0, "aizen_coffin", 1.1);
      cue(0, "aizen_pierce", 0.8);
   }

   /** 41, a cross-cut worth its name: one stroke, already over */
   private void oneStroke() {
      cut(12).clip("c_41_iai", 2, 12).pose(Pose.STAND);
      art(0, "tip", 0.8, pt(P, 0.4, 1.1, 0), 12);
      cue(0, "aizen_unsheathe", 1.0);
      cut(2).a(pt(P), v(2.6), SNAP, 0).clip("c_41_iai", 12, 15).pose(Pose.HURT);
      ev(0, Kind.VANISH, 1.2, pt(P, 0, 1, 0), 0, null);
      ev(1, Kind.SLASH, 5.2, 1);
      cut(6).a(v(2.6)).clip("c_41_iai", 15, 24).away().pose(Pose.HURT);
      cut(8).clip("c_41_iai", 24, 34).away().v(v(0), v(-2.2), OUT, 0.6).pose(Pose.TUMBLE, 0.6);
      slam(0, 0.95, 1.9);
      art(0, "cutside", 3.6, v(0, 1, 0), 16);
      art(0, "blood", 2.4, null, 1);
      ev(0, Kind.INVERT, 0.9, 3);
      cue(0, "aizen_cut", 0.8);
   }

   /** 42: a heel under the ribs, and the sword is waiting where he comes down */
   private void kickAndCut() {
      cut(4).pose(Pose.STAND);
      step(4, v(-1.1), "c_11_knee", 0, 5, "aizen_step");
      cut(9).clip("c_11_axe", 12, 20).v(v(0), v(1.0, 2.7, 0), OUT, 0).pose(Pose.RISE);
      slam(0, 0.25, 1.3);
      ev(0, Kind.SHOCK, 2.4, null, 3, null);
      cue(0, "impact_heavy", 1.1);
      cut(6).a(v(-1.1), v(-0.5), IO, 0).clip("c_42_cut", 0, 5).v(v(1.0, 2.7, 0), v(1.0, 0.7, 0), IN, 0).pose(Pose.FALL, 0.4);
      cut(9).a(v(-0.5), v(2.6), SNAP, 0).clip("c_42_cut", 6, 22).v(v(1.0, 0.7, 0), v(-1.6), OUT, 0.4).away().pose(Pose.TUMBLE, 0.8);
      slam(0, 0.7, 1.8);
      ev(0, Kind.SLASH, 4, 1);
      art(0, "blood", 2, null, 1);
      ev(0, Kind.INVERT, 0.9, 2);
      cue(0, "aizen_cut", 0.9);
   }

   /** 45: too fast to look at: white flashes from every side */
   private void blinding() {
      double[][] n = {{-1.4, 0}, {1.5, 1.2}, {-0.6, -1.6}, {0.8, 1.6}, {1.6, -0.8}, {-1.5, 0.3}};
      cut(4).hide().pose(Pose.STAND);
      ev(0, Kind.VANISH, 1.2, pt(P, 0, 1, 0), 0, null);
      cue(0, "aizen_flash", 1.2);
      for (int i = 0; i < 5; i++) {
         cut(4).a(v(n[i][0], 0, n[i][1]), v(n[i + 1][0], 0, n[i + 1][1]), SNAP, 0).clip("slash" + (i % 2 + 1), 2, 7).pose(Pose.HURT);
         ev(1, Kind.SLASH, 2.2, 1);
         hit(1, 0.07);
         ev(0, Kind.VANISH, 0.5);
         rumble(1, 0.4, 3);
         cue(0, "aizen_flash", 1.1 + i * 0.07);
      }
      cut(5).a(v(-1.5, 0, 0.3), v(-1.5), IO, 0).clip("c_42_cut", 0, 5).pose(Pose.HURT);
      sent(9, 7.5, 0.8, 0.6, 1.8);
      now.clip("c_42_cut", 14, 24);
      ev(-9, Kind.SLASH, 4, 3);
      cue(-9, "aizen_cut", 1.0);
   }

   /** 46: an open hand laid on the chest, and it burns */
   private void burningTouch() {
      cut(4).pose(Pose.STAND);
      step(4, v(-1.02), "c_46_touch", 0, 14, "aizen_step");
      cut(16).clip("c_46_touch", 14, 24).pose(Pose.HURT);
      art(0, "ash", 1.5, null, 22);
      art(0, "arcs", 0.9, null, 16);
      for (int i = 0; i < 4; i++) hit(i * 4, 0.06);
      rumble(0, 0.5, 14);
      cue(0, "aizen_field", 1.2);
      sent(9, 7, 0.7, 0.75, 1.9);
      now.clip("c_46_touch", 24, 36);
      ev(-9, Kind.PILLAR, 1.2, null, 10, null);
      art(-9, "ashcloud", 1.6, v(0, 1, 0), 14);
      cue(-9, "aizen_collapse", 1.2);
   }

   /** 47: violet, here; violet, there; and from above */
   private void violetStep() {
      cut(4).hide().pose(Pose.STAND);
      ev(0, Kind.VANISH, 1.3, pt(P, 0, 1, 0), 0, null);
      art(0, "butterflies", 1, pt(P, 0, 1, 0), 24);
      cue(0, "aizen_step", 1.2);
      cut(7).a(v(1.2, 0.3, 0.8)).clip("slash2", 2, 9).pose(Pose.HURT);
      ev(0, Kind.VANISH, 0.8);
      hit(2, 0.18);
      ev(2, Kind.SLASH, 2.6, 1);
      cue(2, "aizen_flash", 1.1);
      cut(3).hide().pose(Pose.HURT);
      ev(0, Kind.VANISH, 0.9);
      cut(8).a(v(-1.2, 3.2, 0), v(-0.9, 3.0, 0), IO, 0).clip("c_47_swoop", 0, 6).pose(Pose.HURT);
      ev(0, Kind.VANISH, 1.0);
      art(0, "tip", 1.6, v(-0.7, 3.6, 0), 8);
      cut(8).a(v(-0.9, 3.0, 0), v(-0.7), SNAP, 0).clip("c_47_swoop", 6, 12).v(v(0), v(0.3, -0.4, 0), SNAP, 0).pose(Pose.LIE);
      slam(0, 0.8, 2);
      boom(0, 3, v(0.3));
      ev(0, Kind.INVERT, 0.9, 2);
      cue(0, "aizen_collapse", 1.2);
   }

   /** Denji: get over here */
   private void chainHook() {
      cut(6).clip("c_2_hook", 0, 7).pose(Pose.STAND);
      art(2, "chain", 0.1, null, 26);
      cue(0, "hook", 1.0);
      cut(4).clip("c_2_hook", 7, 9).pose(Pose.HURT);
      hit(0, 0.12);
      ev(0, Kind.SPARKS, 1.2);
      art(0, "blood", 1, null, 1);
      cut(9).clip("c_2_hook", 9, 16).v(v(0), pt(P, 1.7, 0.3, 0), IN, 0.9).pose(Pose.FLY).lines(0.4);
      ev(0, Kind.SHOCK, 2, null, 2, null);
      cue(0, "motor", 1.2);
      cut(5).clip(form == 3 ? "c_3_heave" : "c_2_overhead", 1, 5).v(pt(P, 1.7, 0.3, 0)).pose(Pose.HURT);
      cut(9).clip(form == 3 ? "c_3_heave" : "c_2_overhead", form == 3 ? 10 : 7, form == 3 ? 18 : 13).v(pt(P, 1.7, 0.3, 0), pt(P, 2.2, -0.3, 0), SNAP, 0).pose(Pose.LIE);
      slam(0, 0.75, 1.9);
      boom(0, 2.6, pt(P, 2, 0, 0));
      ev(0, Kind.INVERT, 0.9, 2);
      art(0, "blood", 2.6, null, 1);
      art(0, "grind", 1.4, null, 8);
      cue(0, "crash", 1.1);
      cue(0, "rip", 1.2);
   }

   /** Ichigo: the thread between two souls, taken hold of and pulled; each blade ends it in its own way */
   private void soulRope() {
      cut(7).clip("c_24_pull", 0, 9).pose(Pose.STAND);
      art(2, form == 13 ? "cloth" : "rope", 0.09, null, 26);
      ev(4, Kind.SHOCK, 1.6, null, 2, null);
      cue(0, "ichi_guard", 1.2);
      cut(5).clip("c_24_pull", 9, 17).pose(Pose.HURT);
      hit(0, 0.1);
      art(0, "arcs", 0.6, null, 10);
      cut(8).clip("c_24_pull", 18, 26).v(v(0), pt(P, 1.75, 0.2, 0), IN, 0.7).pose(Pose.FLY).lines(0.4);
      cue(0, "ichi_dash", 1.1);
      String clip = form == 11 ? "c_11_knee" : form == 12 ? "c_12_shove" : form == 17 ? "c_17_flick" : form == 19 ? "c_19_palm" : form == 21 ? "c_21_shear" : form == 23 ? "slash5" : form == 18 ? "slash3" : "smash";
      int land = form == 21 ? 7 : form == 23 ? 9 : form == 18 ? 7 : form == 11 || form == 12 || form == 17 || form == 19 ? 6 : 13;
      cut(5).clip(clip, Math.max(0, land - 5), land - 1).v(pt(P, 1.75, 0.2, 0)).pose(Pose.HURT);
      cut(9).clip(clip, land, land + 7).v(pt(P, 1.75, 0.2, 0), pt(P, 8, 0, 0), OUT, 0.9).pose(Pose.TUMBLE, 1).drill();
      slam(0, 0.75, 1.9);
      if (form != 11 && form != 12 && form != 19) ev(0, Kind.SLASH, 3.6, form == 21 ? 2 : 1);
      ev(0, Kind.INVERT, 0.9, 2);
      ev(0, Kind.SHOCK, 3.2, null, 2, null);
      cue(0, form == 11 ? "ichi_hit" : "ichi_slash2", 0.9);
      cue(0, "impact_heavy", 1.0);
      cut(3).pose(Pose.LIE);
   }

   /** the mirrors: he is set in glass, and the glass is broken */
   private void crystalBond() {
      cut(6).clip("c_31_snap", 0, 10).pose(Pose.HURT);
      art(0, "mirrors", 6, v(0), 26);
      cue(0, "mirror_shift", 1.1);
      cut(15).clip("c_31_snap", 10, 13).v(v(0), v(0, 0.35, 0), IO, 0).pose(Pose.HELD);
      art(0, "crystal", 1, null, 15);
      for (int i = 0; i < 3; i++) hit(2 + i * 4, 0.05);
      cut(8).clip("c_31_snap", 13, 24).v(v(0, 0.35, 0), v(0), IN, 0).pose(Pose.SLUMP);
      slam(0, 0.85, 1.8);
      art(0, "shatter", 3, v(0, 1.2, 0), 26);
      ev(0, Kind.SLASH, 2.6, 3);
      ev(0, Kind.INVERT, 0.9, 3);
      cue(0, "v5_break", 1.0);
   }

   private void chase() {
      if (Luffy.is(form)) { GrandLine.score(this); return; }
      if (Sung.is(form)) { hunt(); return; }
      if (Jin.is(form)) { snowTrail(); return; }
      if (form <= 3) { if (variant == 1) headlong(); else if (variant == 2) towed(); else hooked(); }
      else if (form <= 13) { if (variant == 1) runUp(); else shoulder(); }
      else if (form == 15 || form == 16) { if (variant == 1) maul(); else ground(); }
      else if (form == 19) skate();
      else if (Mirror.is(form) && form < 41) { if (variant == 1) returned(); else fromPane(); }
      else if (form >= 41) { if (variant == 1) nail(); else waiting(); }
      else { if (variant == 1) overtake(); else above(); }
   }

   private void strike(int dt, double power) {
      hit(dt, 0.3);
      ev(dt, Kind.INVERT, 0.9, 3);
      ev(dt, Kind.SHOCK, 2.4 * power, null, 2, null);
      ev(dt, Kind.SPARKS, 1.2);
      rumble(dt, power, 6);
      cue(dt, "cine_boom", 1.25);
   }

   private void crash(Pt at, double r) {
      hit(0, 0.45);
      ev(0, Kind.WHITE, 0.4);
      boom(0, r, at);
      rumble(0, 1.7, 16);
      cue(0, "cine_boom", 0.85);
   }

   /** the first moment of a pursuit: he is in the air and the other one is on his way */
   private Cut fly(int len, Pt to, double mix) {
      return cut(len).v(v(0), to, L, 0).pose(Pose.FLY).cam(c(mix, 150, 126, 5, 4.8, 0.8, 0.7, 1.12, 1.08).flow());
   }

   /** Denji: the hook catches up with him and brings him back over the shoulder */
   private void hooked() {
      fly(8, v(4, 1, 0), 0.4).clip("c_2_hook", 0, 8);
      art(3, "chain", 0.1, null, 34);
      cue(3, "hook", 1.0);
      cut(7).v(v(4, 1, 0), v(3.6, 1, 0), OUT, 0).clip("c_2_hook", 8, 15).pose(Pose.HELD).cam(c(0.6, 100, 90, 5.4, 4.6, 0.2, 0.3, 1.0, 0.92));
      strike(1, 0.9);
      cut(11).v(v(3.6, 1, 0), pt(P, -6, 0, 0), IN, 5).clip("c_2_overhead", 0, 9).pose(Pose.FALL, 0.5).lines(0.8).cam(c(0.2, 80, 92, 8.6, 8, 1, 1.4, 1.15, 1.1));
      cue(0, "cyclone", 1.0);
      cut(18).v(pt(P, -6, 0, 0), pt(P, -6, -0.8, 0), SNAP, 0).clip("c_2_overhead", 9, 14).pose(Pose.LIE).cam(c(0.7, 90, 70, 7, 6, 0.8, 1.8, 1.05, 1.0));
      crash(pt(P, -6, 0, 0), 3.8);
      art(0, "blood", 2, null, 1);
      cue(0, "crash", 1.0);
   }

   /** Denji: head first after him */
   private void headlong() {
      fly(8, v(4, 1, 0), 0.4).a(pt(P), v(-1), IN, 0).clip("c_2_sawrun", 0, 8).lines(0.6);
      art(0, "grind", 1.4, null, 8);
      cue(0, "motor", 1.0);
      cut(11).a(v(-1), v(6.2, 0.7, 0), L, 1.6).v(v(4, 1, 0), v(7.6, 0.6, 0), L, 0).clip("c_2_headsaw", 0, 18).pose(Pose.RISE).lines(0.9).cam(c(0.5, 80, 100, 5.6, 4.4, 0, 0.1, 1.15, 1.0));
      cue(2, "dive", 1.0);
      cut(16).a(v(6.2, 0.7, 0), v(8.6, 0, 0), L, 0).v(v(7.6, 0.6, 0), v(10, 0, 0), L, 0).clip("c_2_tear", 0, 16).pose(Pose.LIE).drill().cam(c(0.5, 100, 40, 3.6, 3.0, 0.2, 0.6, 0.98, 0.9));
      strike(0, 1.2);
      art(0, "fountain", 0.6, null, 15);
      cue(0, "rip", 1.1);
      for (int i = 1; i < 4; i++) ev(i * 4, Kind.SPARKS, 2);
      cut(16).v(v(10), v(10.4, -0.6, 0), SNAP, 0).clip("c_2_apart", 6, 14).pose(Pose.LIE).cam(c(0.5, 60, 80, 4, 5.6, 0, 0.8, 0.98, 1.05));
      crash(v(10), 3.4);
      art(0, "blood", 3.4, null, 1);
   }

   /** Denji: the chain holds; so he comes along it, and both plough on */
   private void towed() {
      fly(8, v(4, 1, 0), 0.4).clip("c_2_hook", 0, 8);
      art(3, "chain", 0.1, null, 16);
      cue(3, "hook", 1.1);
      cut(9).a(pt(P), v(3.4, 0.5, 0), IN, 0.6).v(v(4, 1, 0), v(4.6, 0.2, 0), L, 0).clip("c_1_dropkick", 0, 9).pose(Pose.HELD).lines(1).cam(c(0.3, 150, 120, 4.6, 4, 0, 0.2, 1.15, 1.0));
      cut(16).a(v(3.4), w(-1.2), IO, 0).v(v(4.6, -0.5, 0), w(0, -0.5), IO, 0).clip("c_2_tear", 3, 20).pose(Pose.LIE).tilt(6).drill().lines(1).cam(c(0.6, 130, 60, 4.8, 5.4, 0, 0.8, 1.15, 1.2));
      strike(0, 1.1);
      art(0, "grind", 2, null, 16);
      cue(0, "rip", 1.2);
      cue(0, "cine_rumble", 1.1);
      cut(16).v(w(0, -0.5), w(1.4, -0.6), OUT, 0.7).clip("c_haymaker", 6, 14).pose(Pose.TUMBLE, 0.5).cam(c(0.8, 60, 74, 6, 7, 0.6, 1.8, 1.05, 1.0));
      crash(w(0), 3.6);
      art(0, "blood", 2.4, null, 1);
   }

   /** Ichigo before he learned to step: run, jump, and come down with everything */
   private void runUp() {
      fly(9, v(4.5, 1, 0), 0.4).a(pt(P), v(0.5), IN, 0).clip(form == 13 ? "c_13_drag" : form == 12 ? "c_12_run" : "c_1_run", 0, 9).lines(0.6);
      cue(0, "ichi_dash", 1.0);
      cut(12).a(v(0.5), v(5.6, 3.6, 0), OUT, 0.4).v(v(4.5, 1, 0), v(6.6, 0.6, 0), L, 0).clip(form == 11 ? "c_11_axe" : "c_12_split", 0, form == 11 ? 20 : 12).pose(Pose.RISE).cam(c(0.4, 60, 40, 5.4, 4.4, -1.2, -0.8, 1.08, 0.95));
      cut(4).a(v(5.6, 3.6, 0), v(5.8, 0.2, 0), IN, 0).clip(form == 11 ? "c_11_axe" : "c_12_split", form == 11 ? 22 : 13, form == 11 ? 28 : 18).pose(Pose.HURT).lines(1).cam(c(0.6, 90, 90, 4.6, 4.2, 0.1, 0.1, 1, 0.94));
      cut(18).v(v(6.6, 0.6, 0), v(7, -0.7, 0), SNAP, 0).pose(Pose.LIE).cam(c(0.6, 88, 68, 3.6, 5.4, 0.2, 1.4, 0.88, 1.0));
      strike(0, 1.3);
      crash(v(7), 3.8);
      if (form != 11) ev(0, Kind.SLASH, 3.4, 1);
   }

   /** Ichigo before he learned to step: he simply keeps up */
   private void shoulder() {
      fly(10, v(5, 0.8, 0), 0.4).a(pt(P), v(3.4), IN, 0).clip("c_1_run", 0, 10).lines(0.7);
      cue(0, "ichi_dash", 0.9);
      cut(5).clip("c_11_spin", 3, 8).pose(Pose.HURT).cam(c(0.5, 104, 98, 3.4, 3, 0, 0, 0.95, 0.88));
      cut(12).v(v(5, 0.8, 0), w(0), L, 0.6).clip("c_11_spin", 8, 16).pose(Pose.TUMBLE, 1.4).drill().lines(0.9).cam(c(0.8, 66, 100, 6, 7, 0.6, 1.4, 1.15, 1.2));
      strike(0, 1.4);
      cue(0, "impact_heavy", 1.0);
      cut(18).v(w(0), w(0.8, -0.6), OUT, 0).pose(Pose.LIE).cam(c(1, 140, 122, 8, 7, 1, 2.6, 1.1, 1.0));
      crash(w(0), 3.6);
   }

   /** those who step: he is above, then the ground is */
   private void above() {
      fly(6, v(3, 1.6, 0), 1).hide().clip("c_hover", 0, 6);
      ev(0, Kind.VANISH, 1.1);
      cue(0, "cine_vanish", 1.0);
      cut(8).a(v(2.6, 5.4, 0), v(2.5, 4.0, 0), IN, 0).v(v(3, 1.6, 0), v(3.2, 2.2, 0), OUT, 0).clip("c_12_split", 4, 12).pose(Pose.RISE).cam(c(0.3, 196, 184, 4.6, 3.8, 1.6, 1.2, 1.0, 0.92));
      ev(0, Kind.VANISH, 1.1);
      cut(4).clip("c_12_split", 13, 16).pose(Pose.HURT).cam(c(0.6, 92, 90, 3.0, 2.8, 0.2, 0.2, 0.88, 0.84).roll(-9, -10));
      strike(1, 1.3);
      ev(1, Kind.SLASH, 3, 1);
      cut(7).v(v(3.2, 2.2, 0), v(7), IN, 0).clip("c_12_split", 16, 17).pose(Pose.FALL, 1).drill().lines(1).cam(c(1, 60, 66, 6.6, 6, 0.8, 0.8, 1.15, 1.25).await());
      ev(0, Kind.WAVE, 3.4, v(7), 7, null);
      cue(0, "ichi_wave", 1.0);
      cut(16).a(v(2.5, 4, 0), v(2.5), IN, 0).v(v(7), v(7, -0.8, 0), SNAP, 0).clip("c_land", 0, 12).pose(Pose.LIE).cam(c(1, 130, 112, 9, 8, 1.4, 3.6, 1.12, 1.0));
      crash(v(7), 4);
   }

   /** those who step: three cuts, each from where he is going to be */
   private void overtake() {
      fly(6, v(3.5, 1.2, 0), 1).hide().clip("c_hover", 0, 6);
      ev(0, Kind.VANISH, 1.1);
      cue(0, "cine_vanish", 1.0);
      double[][] n = {{5.2, 1.0, 1.4}, {2.2, 1.8, -1.6}, {5.4, 0.6, -1.2}, {2.0, 0, 0.4}};
      for (int i = 0; i < 3; i++) {
         cut(5).a(v(n[i][0], n[i][1], n[i][2]), v(n[i + 1][0], n[i + 1][1], n[i + 1][2]), SNAP, 0).clip("slash" + (i % 2 + 1), 2, 7).pose(Pose.HURT).lines(0.6).cam(c(0.7, 80 + i * 70, 92 + i * 70, 4.4, 4, 0.3, 0.3, 1.05, 0.98));
         ev(1, Kind.SLASH, 2.2, 1);
         ev(1, Kind.RUMBLE, 0.7, 4);
         cue(0, "aizen_flash", 1.1 + 0.1 * i);
         if (i == 1) hit(1, 0.12);
      }
      cut(12).v(v(3.5, 1.2, 0), w(0), L, 0.5).clip("lunge", 6, 13).pose(Pose.TUMBLE, 1.5).drill().lines(1).cam(c(0.9, 64, 104, 6, 7.4, 0.7, 1.6, 1.2, 1.25));
      strike(0, 1.3);
      cue(0, "cine_sonic", 1.0);
      cut(16).v(w(0), w(1, -0.8), OUT, 0).pose(Pose.LIE).cam(c(1, 140, 122, 9, 8, 1.2, 3, 1.12, 1.0));
      crash(w(0), 4);
   }

   /** the hollows: a hand over the face, and the earth for a grater */
   private void ground() {
      fly(6, v(2.6, 0.5, 0), 1).hide().clip("c_hover", 0, 6);
      cue(0, "cine_vanish", 0.6);
      cut(5).a(v(1.7, 0.2, 0)).clip("c_15_grip", 0, 6).pose(Pose.HELD).cam(c(0.6, 96, 88, 3, 2.6, 0.2, 0.2, 0.9, 0.82));
      strike(1, 1);
      cut(16).a(v(1.7), w(-0.9), IO, 0).v(v(2.6, 0.3, 0), w(0, 0.3), IO, 0).clip("c_15_faceplant", 0, 24).pose(Pose.HELD).drill().lines(1).cam(c(0.7, 130, 50, 4.6, 5.6, 0, 1, 1.15, 1.25));
      cue(0, "cine_rumble", 1.0);
      rumble(1, 1, 15);
      cut(16).v(w(0, 0.3), w(0, -0.9), SNAP, 0).clip("c_1_stomp", 9, 14).pose(Pose.LIE).cam(c(0.8, 70, 84, 6, 6.6, 0.8, 2, 1.1, 1.0));
      crash(w(0), 4.2);
   }

   private void maul() {
      fly(6, v(3.5, 1, 0), 1).hide().clip("c_hover", 0, 6);
      cue(0, "cine_vanish", 0.6);
      cut(6).a(v(5, 0.4, 0)).clip("c_16_claw", 0, 6).pose(Pose.HURT).cam(c(0.5, 280, 274, 3.4, 3.0, 0.1, 0.1, 0.94, 0.88));
      cut(12).v(v(3.5, 1, 0), v(-5), L, 1).clip("c_16_claw", 7, 14).pose(Pose.TUMBLE, 1.4).drill().lines(0.8).cam(c(0.7, 250, 284, 6, 7, 0.4, 1, 1.12, 1.15));
      strike(0, 1.4);
      ev(0, Kind.SLASH, 3, 4);
      art(0, "blood", 2.4, null, 1);
      cut(16).v(v(-5), v(-5.6, -0.8, 0), OUT, 0).pose(Pose.LIE).cam(c(1, 220, 240, 8, 7, 1, 2.6, 1.1, 1.0));
      crash(v(-5), 4);
   }

   /** the badge: a wheel to stop him, a heel to finish */
   private void skate() {
      fly(8, v(4, 1.1, 0), 0.5).clip("c_19_cast", 1, 9);
      cut(12).v(v(4, 1.1, 0), v(4.4, 1.6, 0), OUT, 0).a(pt(P), v(1, 0, 3), IO, 0.3).clip("c_19_glide", 0, 12).pose(Pose.HURT).cam(c(0.7, 80, 120, 6, 5, 1.6, 0.8, 1.1, 1.0));
      art(0, "wheelorbit", 1.2, null, 13);
      art(0, "step", 2, pt(P), 12);
      cue(0, "cyclone", 1.2);
      strike(4, 0.9);
      cut(7).a(v(1, 0, 3), v(4.2, 3.8, 0), OUT, 0.4).clip("c_19_press", 0, 6).pose(Pose.RISE).cam(c(0.4, 40, 60, 5, 4.2, -0.6, 0, 1.05, 0.95));
      art(0, "step", 2.4, v(1, 0, 3), 12);
      cut(5).a(v(4.2, 3.8, 0), v(4.2, 1, 0), IN, 0).v(v(4.4, 1.6, 0), v(4.4), IN, 0).clip("c_19_press", 6, 14).pose(Pose.LIE).lines(1).cam(c(0.7, 88, 86, 4.4, 4, 0.2, 0.2, 1.05, 1.0));
      cut(16).a(v(4.2, 1, 0), v(3), OUT, 0.6).v(v(4.4), v(4.4, -0.8, 0), SNAP, 0).clip("c_land", 0, 12).pose(Pose.LIE).cam(c(1, 100, 76, 7, 7.4, 1, 3, 1.1, 1.0));
      crash(v(4.4), 4);
      art(0, "wheelhold", 2.4, null, 9);
   }

   /** the mirrors: he flies into one and out of another, onto the point */
   private void fromPane() {
      fly(9, v(5.6, 1, 0), 0.9).clip("c_31_snap", 6, 14);
      art(0, "corridor", 5.6, v(0.6), 34);
      cue(0, "mirror_shift", 1.0);
      cut(4).v(v(-1.4, 1, 0), v(0, 1, 0), L, 0).a(v(3.6)).clip("c_31_pierce", 0, 3).pose(Pose.FLY).cam(c(0.5, 270, 268, 5, 4.6, 0.3, 0.3, 1.1, 1.05));
      ev(0, Kind.SHOCK, 2.4, v(-1.4, 1.4, 0), 2, null);
      cut(5).v(v(0, 1, 0), v(2, 0.9, 0), L, 0).a(v(3.6), v(3.3), L, 0).clip("lunge", 4, 7).pose(Pose.HURT).cam(c(0.5, 258, 256, 3.0, 2.7, 0.2, 0.2, 0.9, 0.84));
      strike(3, 1.3);
      cue(3, "aizen_pierce", 0.9);
      cut(11).v(v(2, 0.9, 0), v(-5), L, 0.8).clip("lunge", 7, 13).pose(Pose.TUMBLE, 1.2).drill().lines(0.8).cam(c(0.8, 240, 278, 6, 7, 0.6, 1.4, 1.15, 1.15));
      art(0, "shatter", 2.6, v(-1.4, 1.6, 0), 30);
      cue(0, "v5_break", 0.9);
      cut(16).v(v(-5), v(-5.6, -0.7, 0), OUT, 0).pose(Pose.LIE).cam(c(1, 220, 240, 8, 7, 1, 2.6, 1.1, 1.0));
      crash(v(-5), 3.6);
   }

   /** the mirrors: six of him wait along the way */
   private void returned() {
      fly(7, v(3, 1.2, 0), 0.9).clip("c_32_veil", 10, 18);
      art(0, "mirrors", 6, v(3), 40);
      cue(0, "mirror_shift", 1.0);
      for (int i = 0; i < 3; i++) {
         cut(6).a(v(3 + 5 * Math.cos(i * 2.1), 1, 5 * Math.sin(i * 2.1)), v(3 - 5 * Math.cos(i * 2.1), 1, -5 * Math.sin(i * 2.1)), IO, 0).clip("c_31_pierce", 0, 8).pose(Pose.HURT).lines(0.6).cam(c(0.8, 70 + i * 80, 86 + i * 80, 5, 4.6, 0.6, 0.3, 1.1, 1.0));
         ev(3, Kind.SLASH, 2, 1);
         rumble(3, 0.7, 4);
         if (i == 1) hit(3, 0.15);
         cue(0, "mirror_shift", 1.2 + 0.1 * i);
         cue(3, "aizen_flash", 1.1);
      }
      cut(5).a(v(1, 3.4, 0)).v(v(3, 1.2, 0), v(3, 1, 0), L, 0).clip("c_hammer", 5, 10).pose(Pose.HURT).cam(c(0.6, 92, 90, 3.4, 3, 0.4, 0.4, 0.92, 0.86));
      strike(3, 1.3);
      cut(18).a(v(1, 3.4, 0), v(0), IN, 0).v(v(3, 1, 0), v(4, -0.9, 0), SNAP, 0).clip("c_land", 0, 12).pose(Pose.LIE).cam(c(1, 120, 100, 9, 8, 1.2, 3.6, 1.12, 1.0));
      crash(v(4), 4);
      for (int i = 0; i < 6; i++) art(0, "shatter", 1.1, v(3 + 5.6 * Math.cos(i * 1.047), 2.4, 5.6 * Math.sin(i * 1.047)), 28);
   }

   /** Aizen: he was standing there all along */
   private void waiting() {
      fly(9, v(5, 0.7, 0), 1).a(v(6.6)).clip("c_43_palm", 0, 8);
      art(0, "ripple", 3, v(6.6), 40);
      cue(0, "aizen_step", 1.0);
      cut(14).v(v(5, 0.7, 0), v(5.6, 0.5, 0), OUT, 0).clip("c_17_catch", 4, 20).pose(Pose.HURT).cam(c(0.6, 250, 226, 3.4, 2.5, 0.2, 0.3, 0.92, 0.8).look(1.4));
      ev(2, Kind.SHOCK, 3, null, 2, null);
      hit(2, 0.1);
      rumble(2, 0.8, 8);
      cue(2, "aizen_guard", 0.8);
      cut(12).v(v(5.6, 0.5, 0), v(-4), L, 0.4).clip("c_17_flick", 6, 14).pose(Pose.FLY).drill().lines(1).cam(c(0.8, 250, 284, 6, 7.4, 0.5, 1.4, 1.2, 1.2));
      strike(0, 1.4);
      cue(0, "cine_sonic", 0.9);
      cut(18).v(v(-4), v(-4.8, -0.8, 0), OUT, 0).clip("c_43_palm", 24, 10).pose(Pose.LIE).cam(c(1, 214, 236, 9, 8, 1.2, 3, 1.12, 1.0));
      crash(v(-4), 4);
   }

   /** Aizen: a finger, and six rods of light */
   private void nail() {
      fly(8, v(3.6, 1.6, 0), 0.7).clip("c_44_point", 0, 8);
      cue(2, "aizen_binding", 1.1);
      cut(20).v(v(3.6, 1.6, 0), v(3.8, 2, 0), OUT, 0).clip("c_44_point", 8, 20).pose(Pose.HELD).cam(c(1, 60, 130, 5.4, 4.4, 0.4, 0.4, 1.08, 0.95));
      for (int i = 0; i < 6; i++) { ev(1 + i * 2, Kind.RODS, i, v(3.8, 3, 0), 26 - i * 2, null); cue(1 + i * 2, "aizen_pierce", 1 + 0.06 * i); rumble(1 + i * 2, 0.6, 3); }
      strike(12, 1);
      cut(7).v(v(3.8, 2, 0), v(4), IN, 0).clip("c_43_crush", 8, 14).pose(Pose.FALL, 0.4).lines(0.8).cam(c(1, 80, 78, 6, 5.6, 0.8, 0.8, 1.1, 1.1).await());
      cut(18).v(v(4), v(4, -0.9, 0), SNAP, 0).clip("c_43_crush", 14, 22).pose(Pose.LIE).cam(c(1, 120, 100, 8, 8, 1.2, 3.4, 1.12, 1.0));
      crash(v(4), 4);
      cue(0, "aizen_collapse", 1.1);
   }
}
