package dev.rev.denji;

import java.util.Comparator;

final class Scenes extends Script {
    private static final Script.Ease L = Script.Ease.LINEAR;
    private static final Script.Ease IN = Script.Ease.IN;
    private static final Script.Ease OUT = Script.Ease.OUT;
    private static final Script.Ease IO = Script.Ease.IO;
    private static final Script.Ease SNAP = Script.Ease.SNAP;

    static boolean grounded(int form) {
        return form <= 3 || form == 11 || form == 12 || form == 13;
    }

    private static boolean emptyHanded(int form) {
        return form == 11 || form == 19 || form >= 43 && form <= 46;
    }

    Scenes(int kind, int form, int variant) {
        super(kind, form, variant);
        if (kind == 1) {
            this.chase();
        } else if (kind == 2) {
            this.clinch();
        } else {
            this.film();
        }

        if (kind == 0) {
            this.live();
        }

        if (emptyHanded(form)) {
            for (Script.Cut c : this.cuts) {
                c.bare = true;
            }
        }

        this.events.sort(Comparator.comparingInt(Script.Ev::t));

        for (Script.Cut c : this.cuts) {
            if (c.len < 1) {
                throw new IllegalStateException("empty cut in " + form);
            }
        }
    }

    private void film() {
        if (Luffy.is(this.form)) {
            GrandLine.score(this);
        } else {
            switch (this.form) {
                case 2:
                    this.hybrid();
                    break;
                case 3:
                    this.devil();
                    break;
                case 4:
                case 5:
                case 6:
                case 7:
                case 8:
                case 9:
                case 10:
                case 25:
                case 26:
                case 27:
                case 28:
                case 29:
                case 30:
                case 34:
                case 35:
                case 36:
                case 37:
                case 38:
                case 39:
                case 40:
                case 50:
                case 51:
                case 52:
                case 53:
                case 54:
                case 55:
                case 56:
                case 57:
                case 58:
                case 59:
                case 63:
                case 64:
                case 65:
                case 66:
                case 67:
                case 68:
                case 69:
                case 80:
                default:
                    this.street();
                    break;
                case 11:
                    this.brawler();
                    break;
                case 12:
                    this.substitute();
                    break;
                case 13:
                    this.shikai();
                    break;
                case 14:
                    this.bankai();
                    break;
                case 15:
                    this.mask();
                    break;
                case 16:
                    this.vasto();
                    break;
                case 17:
                    this.dangai();
                    break;
                case 18:
                    this.mugetsu();
                    break;
                case 19:
                    this.badge();
                    break;
                case 20:
                    this.stitch();
                    break;
                case 21:
                    this.crossed();
                    break;
                case 22:
                    this.horn();
                    break;
                case 23:
                    this.fate();
                    break;
                case 24:
                    this.blackSun();
                    break;
                case 31:
                    this.cage();
                    break;
                case 32:
                    this.hall();
                    break;
                case 33:
                    this.crownfall();
                    break;
                case 41:
                    this.illusion();
                    break;
                case 42:
                    this.betrayal();
                    break;
                case 43:
                    this.coffin();
                    break;
                case 44:
                    this.kido();
                    break;
                case 45:
                    this.chrysalis();
                    break;
                case 46:
                    this.thunder();
                    break;
                case 47:
                    this.wings();
                    break;
                case 48:
                    this.monster();
                    break;
                case 49:
                    this.muken();
                    break;
                case 60:
                    this.horizon();
                    break;
                case 61:
                    this.mountain();
                    break;
                case 62:
                    this.shadows();
                    break;
                case 70:
                case 71:
                case 72:
                case 73:
                case 74:
                case 75:
                case 76:
                case 77:
                case 78:
                case 79:
                case 81:
                case 82:
                    this.hunter();
            }

            VoiceMix.score(this);
        }
    }

    private static Script.Cam c(double mix, double a0, double a1, double d0, double d1, double h0, double h1, double f0, double f1) {
        return on(mix).ang(a0, a1).dist(d0, d1).high(h0, h1).lens(f0, f1);
    }

    private static Script.Pt v(double f, double u, double s) {
        return pt(1, f, u, s);
    }

    private static Script.Pt v(double f) {
        return pt(1, f, 0.0, 0.0);
    }

    private static Script.Pt w(double f) {
        return pt(2, f, 0.0, 0.0);
    }

    private Script.Cut go(int len, Script.Pt to, Script.Ease e, double arc) {
        Script.Cut c = this.cut(len);
        return c.a(c.actor.b(), to, e, arc);
    }

    private void title() {
        this.ev(0, Script.Kind.TITLE, 1.0);
    }

    private void rumble(int t, double p, int len) {
        this.ev(t, Script.Kind.RUMBLE, p, len);
    }

    private void flip(int t, int len) {
        this.ev(t, Script.Kind.INVERT, 1.0, len);
    }

    private void slam(int t, double share, double power) {
        this.hit(t, share);
        this.ev(t, Script.Kind.SHOCK, 1.6 + power, null, 2, null);
        this.ev(t, Script.Kind.SPARKS, power);
        this.rumble(t, power, 7);
    }

    private void burst(double r, Script.Pt at) {
        this.ev(0, Script.Kind.WHITE, 1.0);
        this.ev(0, Script.Kind.FINAL, r, at, 0, null);
        this.ev(0, Script.Kind.PILLAR, 1.4 + r * 0.12, at, 34, null);
        this.rumble(0, 2.5, 34);
        this.ev(4, Script.Kind.SHOCK, 10.0 + r, pt(at.at(), at.f(), at.u() + 0.8, at.s()), 0, null);
        this.cue(0, "cine_boom", 0.55);
        this.cue(2, "cine_rumble", 0.7);
        this.cue(1, Finale.has(this.form) ? Finale.get(this.form).crash() : "crash", 0.85);
    }

    private void street() {
        this.cut(30)
            .a(pt(0), v(-1.5), L, 0.0)
            .clip("c_1_slouch", 0.0, 30.0)
            .pose(Script.Pose.STAND)
            .cam(c(0.0, 24.0, -20.0, 2.3, 2.0, 0.0, 0.25, 0.85, 0.8).look(1.35));
        this.title();
        this.cut(7).clip("c_1_groin", 0.0, 6.0).pose(Script.Pose.STAND).cam(c(0.5, 88.0, 84.0, 3.4, 3.0, -0.5, -0.6, 0.95, 0.9).look(0.9));
        this.go(17, v(-1.4), L, 0.0)
            .clip("c_1_groin", 7.0, 16.0)
            .v(v(0.0), v(0.1, 0.35, 0.0), SNAP, 0.0)
            .pose(Script.Pose.SLUMP)
            .cam(c(0.6, 80.0, 66.0, 2.1, 1.9, -0.55, -0.3, 0.76, 0.7).look(0.85).roll(-5.0, -8.0));
        this.slam(0, 0.12, 0.8);
        this.flip(0, 5);
        this.cue(0, "ichi_hit", 0.7);
        this.go(8, v(-0.75), L, 0.0)
            .v(v(0.1, 0.35, 0.0), v(0.0), IN, 0.0)
            .clip("c_1_headbutt", 0.0, 7.0)
            .pose(Script.Pose.SLUMP)
            .cam(c(0.5, 100.0, 92.0, 2.8, 2.4, 0.2, 0.2, 0.9, 0.85).look(1.4));
        this.cut(12)
            .v(v(0.0), v(1.1), OUT, 0.0)
            .clip("c_1_headbutt", 8.0, 20.0)
            .pose(Script.Pose.HURT)
            .cam(c(0.5, 60.0, 52.0, 2.4, 2.8, 0.3, 0.3, 0.8, 0.86).look(1.5).roll(7.0, 3.0));
        this.slam(1, 0.1, 0.9);
        this.cue(1, "impact_heavy", 1.1);
        this.go(28, v(1.7), L, 0.0)
            .v(v(1.1), v(2.9), L, 0.0)
            .clip("c_1_brawl", 0.0, 28.0)
            .pose(Script.Pose.HURT)
            .lines(0.4)
            .cam(c(0.5, 118.0, 38.0, 3.1, 2.5, 0.2, 0.4, 0.95, 0.84).look(1.3));

        for (int i = 0; i < 9; i++) {
            this.hit(3 + i * 3, 0.025);
            this.ev(3 + i * 3, Script.Kind.SPARKS, 0.5);
            this.rumble(3 + i * 3, 0.45, 3);
            this.cue(3 + i * 3, "ichi_hit", 0.85 + 0.03 * (double)i);
        }

        this.cut(5).clip("c_haymaker", 0.0, 5.0).pose(Script.Pose.SLUMP).cam(c(0.4, 150.0, 142.0, 2.6, 2.4, 0.3, 0.3, 0.85, 0.8));
        this.cut(15)
            .v(v(2.9), v(10.0), OUT, 1.5)
            .clip("c_haymaker", 6.0, 14.0)
            .pose(Script.Pose.TUMBLE, 1.0)
            .cam(c(0.6, 70.0, 96.0, 5.0, 7.0, 0.4, 0.8, 1.05, 1.12));
        this.slam(0, 0.14, 1.3);
        this.cue(0, "impact_heavy", 0.8);
        this.go(17, v(6.4), IN, 0.0)
            .clip("c_1_run", 0.0, 20.0)
            .pose(Script.Pose.SLUMP)
            .lines(0.7)
            .cam(c(0.1, 24.0, 12.0, 5.2, 3.2, -0.5, -0.3, 1.15, 1.0).look(1.1));
        this.cue(0, "dash", 0.9);
        this.go(9, v(9.1, 0.5, 0.0), L, 1.0)
            .clip("c_1_dropkick", 0.0, 9.0)
            .pose(Script.Pose.HURT)
            .cam(c(0.5, 94.0, 88.0, 4.4, 3.4, -0.4, -0.2, 1.0, 0.9).look(1.0));
        this.cue(0, "v5_d_taunt", 1.0);
        this.cut(4).clip("c_1_dropkick", 9.0, 11.0).pose(Script.Pose.HURT).cam(c(0.6, 88.0, 86.0, 2.6, 2.4, -0.2, -0.2, 0.8, 0.76).look(1.0).roll(-6.0, -8.0));
        this.slam(0, 0.16, 1.6);
        this.flip(0, 4);
        this.cue(0, "cine_boom", 1.2);
        this.go(18, v(9.3), IN, 0.0)
            .v(v(10.0), w(0.0), OUT, 1.6)
            .clip("c_1_dropkick", 11.0, 20.0)
            .pose(Script.Pose.TUMBLE, 2.0)
            .drill()
            .lines(0.6)
            .cam(c(1.0, 150.0, 120.0, 6.0, 7.5, 0.6, 1.4, 1.1, 1.15));
        this.cut(8).v(w(0.0), w(0.4, -0.3), OUT, 0.0).clip("c_1_run", 0.0, 2.0).pose(Script.Pose.LIE).cam(c(1.0, 120.0, 112.0, 6.0, 5.4, 0.8, 0.9, 1.0, 0.95));
        this.boom(0, 2.6, w(0.0));
        this.rumble(0, 1.0, 9);
        this.cue(0, "crash", 1.0);
        this.cut(7).clip("c_1_chop", 0.0, 6.0).pose(Script.Pose.SLUMP).cam(c(0.1, 20.0, 8.0, 3.0, 2.4, 0.0, 0.1, 0.9, 0.8).look(1.4));
        this.cut(9).clip("c_1_chop", 7.0, 14.0).pose(Script.Pose.LIE).cam(c(0.7, 84.0, 96.0, 4.6, 3.6, 0.2, 0.3, 1.0, 0.92));
        this.art(0, "axethrow", 1.0, null, 30);
        this.slam(4, 0.08, 1.0);
        this.art(4, "blood", 1.8, null, 1);
        this.cue(0, "slash1", 0.8);
        this.go(13, w(-2.2), IN, 0.0).clip("c_1_run", 0.0, 14.0).pose(Script.Pose.LIE).cam(c(0.2, 8.0, -10.0, 4.4, 3.0, -0.3, 0.0, 1.05, 0.95));
        this.go(9, w(-1.25), OUT, 0.0).clip("c_1_saw", 0.0, 8.0).pose(Script.Pose.KNEEL).cam(c(0.2, 30.0, 40.0, 3.0, 2.5, -0.2, 0.0, 0.92, 0.82).look(1.2));
        this.cue(0, "motor", 1.3);
        this.cut(22).clip("c_1_saw", 9.0, 26.0).pose(Script.Pose.KNEEL).cam(c(0.6, 76.0, 40.0, 2.7, 3.2, 0.1, 0.5, 0.84, 0.92).look(1.0));
        this.art(0, "fountain", 0.4, null, 20);
        this.cue(0, "rip", 1.2);
        this.rumble(0, 0.9, 20);

        for (int i = 0; i < 5; i++) {
            this.hit(2 + i * 4, 0.02);
            this.ev(2 + i * 4, Script.Kind.SPARKS, 1.2);
        }

        this.cut(4).clip("c_1_saw", 24.0, 26.0).pose(Script.Pose.LIE);
        this.flip(0, 4);
        this.ev(0, Script.Kind.END, 1.0);
        this.boom(0, 1.9, w(0.4));
        this.rumble(0, 1.6, 14);
        this.cue(0, "cine_boom", 1.0);
        this.go(44, w(-0.9), OUT, 0.4).clip("c_1_squat", 0.0, 40.0).pose(Script.Pose.LIE).cam(c(0.0, 26.0, 4.0, 3.4, 2.1, 0.3, 0.1, 0.95, 0.76).look(0.8));
    }

    private static Script.Pt w(double f, double u) {
        return pt(2, f, u, 0.0);
    }

    private void hybrid() {
        this.cut(15).clip("c_2_cord", 0.0, 14.0).pose(Script.Pose.STAND).cam(c(0.0, 20.0, 4.0, 2.0, 1.35, 0.1, 0.1, 0.8, 0.66).look(1.45));
        this.title();
        this.cue(2, "rip", 1.0);
        this.cut(17).clip("c_2_cord", 14.0, 28.0).pose(Script.Pose.STAND).cam(c(0.0, -14.0, -40.0, 2.2, 4.6, -0.5, 0.2, 1.0, 1.1).look(1.35).roll(6.0, 0.0));
        this.art(0, "blood", 2.2, pt(0, 0.2, 1.7, 0.0), 1);
        this.art(0, "smoke", 1.6, null, 40);
        this.boom(0, 1.8, pt(0));
        this.rumble(0, 1.3, 16);
        this.cue(0, "motor", 0.9);
        this.cue(0, "v5_d_wake", 1.0);
        this.go(12, v(-3.0, 0.0, 3.4), IO, 0.0)
            .clip("c_2_sawrun", 0.0, 12.0)
            .pose(Script.Pose.STAND)
            .lines(0.7)
            .cam(c(0.1, 160.0, 120.0, 4.0, 3.4, -0.4, -0.5, 1.1, 1.05).look(0.8));
        this.art(0, "grind", 1.4, null, 22);
        this.cue(0, "dash", 0.8);
        this.go(10, v(-1.3), IN, 0.0)
            .clip("c_2_sawrun", 12.0, 22.0)
            .pose(Script.Pose.STAND)
            .lines(0.9)
            .cam(c(0.3, 60.0, 80.0, 4.4, 3.2, -0.5, 0.1, 1.15, 0.95).look(0.9));
        String[] s = new String[]{"slash1", "slash2", "slash3"};

        for (int i = 0; i < 3; i++) {
            this.cut(i == 2 ? 9 : 6)
                .clip(s[i], (double)(swing(s[i]) - 2.0F), (double)(swing(s[i]) + (float)(i == 2 ? 5 : 3)))
                .pose(Script.Pose.HURT)
                .cam(c(0.55, (double)(70 + i * 30), (double)(60 + i * 30), 2.9, 2.6, 0.2, 0.3, 0.94, 0.88).roll(i % 2 == 0 ? 8.0 : -8.0, 0.0));
            this.slam(2, 0.05, 0.7);
            this.art(2, "blood", 1.2, null, 1);
            this.ev(2, Script.Kind.SLASH, 1.3, 1);
            this.cue(0, "slash" + (i + 1), 1.0);
        }

        this.cut(13)
            .v(v(0.0), v(8.5), OUT, 1.4)
            .clip("c_1_groin", 7.0, 14.0)
            .pose(Script.Pose.TUMBLE, 1.0)
            .cam(c(0.6, 60.0, 90.0, 5.0, 6.4, 0.3, 0.8, 1.05, 1.1));
        this.slam(0, 0.06, 1.1);
        this.ev(0, Script.Kind.SLASH, 2.0, 1);
        this.art(0, "blood", 2.0, null, 1);
        this.cue(0, "impact_heavy", 0.9);
        this.cut(9).clip("c_2_hook", 0.0, 9.0).pose(Script.Pose.SLUMP).cam(c(0.25, 158.0, 150.0, 4.6, 3.8, 0.5, 0.5, 1.0, 0.95));
        this.art(4, "chain", 0.1, null, 72);
        this.cue(4, "hook", 1.0);
        this.cut(9)
            .v(v(8.5), v(3.8, 0.7, 0.0), IN, 0.6)
            .clip("c_2_hook", 9.0, 18.0)
            .pose(Script.Pose.HELD)
            .cam(c(0.7, 100.0, 80.0, 5.0, 4.4, 0.2, 0.4, 1.0, 0.95));
        this.hit(1, 0.04);
        this.cue(1, "v5_d_hook", 0.9);
        this.cut(18)
            .vOrbit(v(-1.3, 0.8, 0.0), 5.1, 1.0)
            .clip("c_2_whirl", 0.0, 18.0)
            .pose(Script.Pose.FLY)
            .drill()
            .lines(0.4)
            .cam(c(0.0, 30.0, 60.0, 8.5, 9.5, 2.6, 4.4, 1.05, 1.12).look(0.8));
        this.cue(0, "cyclone", 0.8);
        this.rumble(0, 0.7, 34);
        this.cut(15)
            .vOrbit(v(-1.3, 1.3, 0.0), 5.1, 2.0)
            .clip("c_2_whirl", 18.0, 30.0)
            .pose(Script.Pose.FLY)
            .drill()
            .lines(0.8)
            .cam(c(0.0, 110.0, 130.0, 4.6, 5.6, -0.3, 0.2, 1.1, 1.2).look(1.2).roll(-6.0, 6.0));
        this.now.victim = new Script.Path(this.now.victim.a(), this.now.victim.b(), L, 0.0, 5.1, 2.0);
        this.cue(0, "cyclone", 1.15);

        for (int i = 0; i < 4; i++) {
            this.hit(i * 4, 0.015);
        }

        this.cut(10)
            .v(v(3.8, 1.3, 0.0), v(-7.4), IN, 5.5)
            .clip("c_2_overhead", 0.0, 9.0)
            .pose(Script.Pose.FALL, 0.5)
            .lines(0.7)
            .cam(c(0.2, 84.0, 92.0, 9.0, 8.4, 1.2, 1.4, 1.15, 1.1));
        this.cut(12)
            .v(v(-7.4), v(-7.4, -0.7, 0.0), SNAP, 0.0)
            .clip("c_2_overhead", 9.0, 14.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.8, 88.0, 70.0, 7.0, 6.0, 0.8, 1.6, 1.05, 1.0));
        this.slam(0, 0.14, 1.8);
        this.boom(0, 3.6, v(-7.4));
        this.cue(0, "crash", 0.9);
        this.art(8, "chain", 0.1, null, 19);
        this.cue(8, "hook", 1.2);
        this.go(13, v(-5.4, 2.2, 0.0), IN, 2.4)
            .clip("c_2_headsaw", 0.0, 14.0)
            .pose(Script.Pose.LIE)
            .lines(1.0)
            .cam(c(0.0, 176.0, 150.0, 5.6, 3.6, -0.5, 0.1, 1.2, 1.0).look(1.0));
        this.cue(0, "dive", 0.9);
        this.go(5, v(-6.6, 0.1, 0.0), L, 0.0)
            .clip("c_2_headsaw", 14.0, 20.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.7, 92.0, 88.0, 3.2, 2.8, 0.0, 0.0, 0.9, 0.82).look(0.7));
        this.flip(3, 4);
        this.cut(34).clip("c_2_tear", 0.0, 34.0).pose(Script.Pose.LIE).drill().cam(c(0.5, 84.0, 214.0, 3.1, 2.5, 0.0, 0.8, 0.88, 0.8).look(0.8));
        this.art(0, "fountain", 0.55, null, 32);
        this.art(0, "smoke", 1.4, null, 34);
        this.rumble(0, 1.1, 34);
        this.cue(0, "rip", 0.9);
        this.cue(14, "motor", 1.25);

        for (int i = 0; i < 8; i++) {
            this.hit(2 + i * 4, 0.025);
            this.ev(2 + i * 4, Script.Kind.SPARKS, 1.8);
        }

        this.cut(6).clip("c_2_apart", 0.0, 6.0).pose(Script.Pose.LIE).cam(c(0.0, 200.0, 196.0, 1.9, 1.7, 0.1, 0.1, 0.76, 0.7).look(1.3));
        this.cut(12).clip("c_2_apart", 7.0, 14.0).pose(Script.Pose.LIE).cam(c(0.3, 170.0, 150.0, 3.4, 5.2, -0.4, 0.4, 1.0, 1.1).look(0.9));
        this.flip(0, 5);
        this.ev(0, Script.Kind.END, 1.0);
        this.art(0, "blood", 5.0, null, 1);
        this.art(2, "blood", 4.0, null, 1);
        this.boom(0, 3.0, v(-7.4));
        this.rumble(0, 1.8, 16);
        this.cue(0, "cine_boom", 0.95);
        this.cue(0, "v5_d_finish", 1.0);
        this.cut(44).clip("c_2_grin", 0.0, 44.0).pose(Script.Pose.LIE).cam(c(0.0, 200.0, 176.0, 4.6, 2.2, -0.3, 0.2, 1.0, 0.74).look(1.4));

        for (int i = 0; i < 5; i++) {
            this.art(i * 4, "blood", 0.9, v(-6.6 + 0.4 * (double)i, 5.0, 1.2 - 0.6 * (double)i), 1);
        }

        this.art(0, "smoke", 1.0, null, 40);
    }

    private void devil() {
        this.cut(16).clip("c_3_loom", 0.0, 16.0).pose(Script.Pose.STAND).cam(c(0.0, 160.0, 176.0, 3.4, 2.7, -0.9, -0.7, 0.95, 0.85).look(1.7));
        this.title();
        this.cue(0, "motor", 0.6);
        this.cut(24).clip("c_roar", 2.0, 26.0).pose(Script.Pose.STAND).cam(c(0.0, 28.0, -26.0, 3.2, 6.6, -0.7, 0.5, 1.0, 1.15).look(1.6));
        this.ev(0, Script.Kind.WHITE, 0.5);
        this.boom(0, 3.4, pt(0));
        this.art(0, "smoke", 3.0, null, 30);
        this.rumble(0, 1.8, 24);
        this.cue(0, "v5_awaken", 0.8);
        this.cut(15)
            .v(v(0.0), v(0.0, 5.2, 0.0), OUT, 0.0)
            .clip("c_3_loom", 26.0, 38.0)
            .pose(Script.Pose.HELD)
            .cam(c(1.0, 40.0, 66.0, 9.0, 10.0, -2.4, -2.8, 1.15, 1.2));
        double[][] web = new double[][]{{8.0, 0.2, 5.0}, {-6.0, 0.2, 7.0}, {-8.0, 0.2, -4.0}, {6.0, 0.2, -7.0}, {1.0, 0.2, 9.0}, {-1.0, 0.2, -9.0}};

        for (int i = 0; i < 6; i++) {
            this.art(i, "anchor", 0.13, v(web[i][0], web[i][1], web[i][2]), 150 - i);
            this.ev(i, Script.Kind.SHOCK, 1.8, v(web[i][0], web[i][1], web[i][2]), 0, null);
            this.cue(i, "hook", 0.7 + 0.08 * (double)i);
        }

        this.hit(6, 0.06);
        this.go(13, v(-6.0, 0.0, 7.0), IO, 0.0)
            .clip("c_3_gallop", 0.0, 13.0)
            .lines(0.6)
            .pose(Script.Pose.HELD)
            .cam(c(0.0, 200.0, 150.0, 4.6, 5.2, -0.7, -0.5, 1.15, 1.2).look(1.0));
        this.art(0, "grind", 1.6, null, 13);
        this.cue(0, "dash", 0.6);
        double[][] n = new double[][]{{-6.0, 0.0, 7.0}, {6.0, 7.2, -7.0}, {-8.0, 3.4, -4.0}, {8.0, 6.6, 5.0}, {-1.0, 2.4, -9.0}, {-2.2, 10.4, 0.6}};

        for (int i = 0; i < 5; i++) {
            this.go(i == 4 ? 11 : 9, v(n[i + 1][0], n[i + 1][1], n[i + 1][2]), IO, 0.0)
                .clip("c_3_sling", 0.0, 12.0)
                .pose(i % 2 == 0 ? Script.Pose.HURT : Script.Pose.HELD)
                .lines(0.9)
                .cam(
                    c(0.7, (double)(40 + i * 62), (double)(70 + i * 62), 6.4, 5.6, i % 2 == 0 ? -1.6 : 1.4, 0.0, 1.15, 1.02).roll(i % 2 == 0 ? 9.0 : -9.0, 0.0)
                );
            this.art(0, "tow", 0.12, v(n[i + 1][0], n[i + 1][1] + 0.4, n[i + 1][2]), 8);
            this.slam(4, 0.05, 1.1);
            this.art(4, "blood", 1.9, null, 1);
            this.ev(4, Script.Kind.SLASH, 1.9, 2);
            this.cue(0, "hook", 1.1);
            this.cue(3, "slash" + (i % 4 + 1), 0.7);
        }

        this.cut(13).clip("c_3_perch", 0.0, 13.0).pose(Script.Pose.HELD).cam(c(0.0, 190.0, 176.0, 3.6, 2.6, 0.7, 0.5, 0.95, 0.8).look(1.5));
        this.cue(0, "motor", 0.7);
        this.go(9, v(-1.9, 0.0, 0.0), IN, 0.0)
            .clip("c_3_heave", 2.0, 10.0)
            .v(v(0.0, 5.2, 0.0), v(0.0), IN, 0.0)
            .pose(Script.Pose.FALL, 0.5)
            .lines(1.0)
            .cam(c(1.0, 60.0, 54.0, 7.0, 6.4, 1.0, 0.8, 1.15, 1.2).await());
        this.cut(10)
            .v(v(0.0), v(0.0, -1.0, 0.0), SNAP, 0.0)
            .clip("c_3_heave", 10.0, 20.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.6, 70.0, 88.0, 7.0, 6.0, 1.2, 1.6, 1.1, 1.0));
        this.slam(0, 0.1, 2.0);
        this.boom(0, 5.2, v(0.0));
        this.cue(0, "crash", 0.7);
        this.go(36, v(-1.4, -0.8, 0.0), L, 0.0)
            .clip("c_3_frenzy", 0.0, 36.0)
            .pose(Script.Pose.LIE)
            .drill()
            .cam(c(0.5, 100.0, 236.0, 4.0, 3.0, 0.4, 1.0, 1.0, 0.86).look(0.9));
        this.art(0, "fountain", 0.8, null, 34);
        this.rumble(0, 1.5, 36);
        this.cue(0, "rip", 0.65);
        this.cue(12, "motor", 1.0);
        this.cue(20, "rip", 0.8);

        for (int i = 0; i < 9; i++) {
            this.hit(2 + i * 4, 0.02);
            this.ev(2 + i * 4, Script.Kind.SPARKS, 2.2);
            if (i % 3 == 1) {
                this.boom(2 + i * 4, 2.2 + 0.2 * (double)i, v(0.0, -1.0, 0.0));
            }
        }

        this.cut(7).clip("c_3_heave", 0.0, 6.0).pose(Script.Pose.LIE).cam(c(0.0, 178.0, 180.0, 2.8, 2.5, 0.0, 0.0, 0.84, 0.76).look(1.7));
        this.cut(16).clip("c_3_heave", 9.0, 20.0).pose(Script.Pose.LIE).cam(c(0.5, 130.0, 96.0, 8.0, 12.0, 1.0, 3.4, 1.15, 1.2));
        this.flip(0, 5);
        this.ev(0, Script.Kind.WHITE, 0.6);
        this.ev(0, Script.Kind.END, 1.0);
        this.art(0, "blood", 7.0, null, 1);
        this.art(3, "blood", 6.0, null, 1);
        this.boom(0, 6.6, v(0.0));
        this.ev(0, Script.Kind.SHOCK, 12.0, v(0.0, 0.6, 0.0), 0, null);
        this.rumble(0, 2.4, 24);
        this.cue(0, "cine_boom", 0.6);
        this.go(20, v(-0.9, -0.8, 0.0), L, 0.0)
            .clip("c_3_eat", 0.0, 16.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.0, 200.0, 176.0, 4.0, 2.8, -0.2, -0.3, 0.95, 0.82).look(1.3));
        this.cue(12, "v5_d_rip", 0.6);
        this.art(12, "blood", 1.6, null, 1);
        this.cut(24).clip("c_3_eat", 16.0, 38.0).pose(Script.Pose.LIE).cam(c(0.0, 172.0, 150.0, 2.6, 2.0, -0.4, -0.3, 0.8, 0.7).look(1.4));
        this.art(0, "ash", 1.6, null, 26);
        this.art(0, "name", 0.75, v(0.0, 1.75, 0.0), 52);
        this.cue(2, "v5_d_rip", 0.5);
        this.flip(8, 4);
        this.flip(17, 5);
        this.cue(17, "cine_vanish", 0.4);
        this.go(46, v(-3.6), L, 0.0)
            .v(v(0.0, -1.0, 0.0), v(0.0, -5.0, 0.0), SNAP, 0.0)
            .clip("c_3_loom", 0.0, 46.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.0, 30.0, -8.0, 7.0, 3.2, -0.5, -0.6, 1.05, 0.86).look(1.8));
        this.art(0, "smoke", 3.0, null, 44);
        this.cue(26, "v5_d_wake", 0.6);
    }

    private void brawler() {
        this.go(24, v(-2.4), L, 0.0).clip("c_11_guard", 0.0, 24.0).pose(Script.Pose.STAND).cam(c(0.4, 96.0, 74.0, 4.4, 3.6, -0.3, 0.1, 0.95, 0.85).look(1.2));
        this.title();
        this.cue(2, "v5_i_taunt", 1.0);
        this.cut(9).v(v(0.0), v(-1.2), IN, 0.0).pose(Script.Pose.STAND).clip("c_11_guard", 24.0, 26.0).cam(c(0.4, 160.0, 150.0, 3.2, 2.8, 0.3, 0.3, 0.95, 0.9));
        this.go(8, v(-2.0, 0.0, 0.9), OUT, 0.0)
            .v(v(-1.2), v(-0.9), OUT, 0.0)
            .clip("c_11_slip", 0.0, 8.0)
            .pose(Script.Pose.STAND)
            .cam(c(0.5, 32.0, 24.0, 2.8, 2.6, 0.2, 0.1, 0.88, 0.84).look(1.3));
        this.cue(0, "dodge", 1.0);
        this.cut(11)
            .v(v(-0.9), v(-0.6, 0.7, 0.0), OUT, 0.0)
            .clip("c_11_sweep", 2.0, 13.0)
            .pose(Script.Pose.TUMBLE, 0.24)
            .cam(c(0.5, 76.0, 100.0, 3.6, 3.3, -0.7, -0.6, 1.0, 0.95).look(0.6));
        this.slam(3, 0.08, 0.8);
        this.cue(3, "ichi_hit", 0.8);
        this.go(7, v(-2.0), OUT, 0.0)
            .v(v(-0.6, 0.7, 0.0), v(-0.5, 0.9, 0.0), L, 0.0)
            .clip("c_11_spin", 0.0, 7.0)
            .pose(Script.Pose.RISE)
            .cam(c(0.5, 110.0, 104.0, 3.4, 3.0, -0.1, 0.0, 0.95, 0.88).look(1.1));
        this.cut(13)
            .v(v(-0.5, 0.9, 0.0), v(4.0), OUT, 0.6)
            .clip("c_11_spin", 8.0, 16.0)
            .pose(Script.Pose.TUMBLE, 0.8)
            .cam(c(0.4, 72.0, 90.0, 4.2, 5.4, 0.0, 0.4, 0.98, 1.05).roll(-8.0, 0.0));
        this.slam(0, 0.12, 1.3);
        this.flip(0, 3);
        this.cue(0, "impact_heavy", 1.0);
        this.go(9, v(2.7), IN, 0.0).clip("c_1_run", 0.0, 9.0).pose(Script.Pose.SLUMP).lines(0.5).cam(c(0.2, 150.0, 170.0, 4.0, 3.4, 0.0, 0.2, 1.05, 1.0));
        this.cut(8).clip("c_11_knee", 1.0, 7.0).pose(Script.Pose.SLUMP).cam(c(0.5, 80.0, 86.0, 2.6, 2.4, -0.2, 0.0, 0.88, 0.82).look(1.2));
        this.cut(9)
            .v(v(4.0), v(4.2, 1.5, 0.0), OUT, 0.0)
            .clip("c_11_knee", 7.0, 14.0)
            .pose(Script.Pose.RISE)
            .cam(c(0.5, 92.0, 84.0, 2.5, 2.9, -0.4, -0.3, 0.84, 0.9).look(1.4));
        this.slam(0, 0.1, 1.1);
        this.cue(0, "ichi_hit", 0.65);

        for (int i = 0; i < 2; i++) {
            this.cut(6)
                .clip("c_11_spin", 2.0, 8.0)
                .v(this.now.victim.b(), v(4.3, 1.2, 0.0), L, 0.0)
                .pose(Script.Pose.HURT)
                .cam(c(0.5, (double)(120 - i * 60), (double)(112 - i * 60), 3.2, 2.9, 0.1, 0.2, 0.95, 0.9));
            this.cut(4)
                .clip("c_11_spin", 8.0, 11.0)
                .pose(Script.Pose.HURT)
                .cam(c(0.5, (double)(110 - i * 60), (double)(106 - i * 60), 2.8, 2.7, 0.1, 0.1, 0.86, 0.84).roll(i == 0 ? 7.0 : -7.0, 0.0));
            this.slam(0, 0.07, 1.0);
            this.cue(0, "ichi_hit", 0.9 + 0.1 * (double)i);
        }

        this.cut(16)
            .v(v(4.3, 1.2, 0.0), v(12.0), OUT, 1.2)
            .clip("c_11_spin", 11.0, 16.0)
            .pose(Script.Pose.TUMBLE, 1.4)
            .cam(c(0.8, 60.0, 80.0, 6.0, 7.0, 0.4, 0.8, 1.1, 1.15));
        this.cue(0, "cine_sonic", 1.2);
        this.go(15, v(6.6), IN, 0.0)
            .clip("c_1_run", 0.0, 15.0)
            .pose(Script.Pose.SLUMP)
            .lines(0.7)
            .cam(c(0.0, 14.0, 4.0, 4.8, 3.2, -0.4, -0.2, 1.1, 0.95).look(1.1));
        this.cue(0, "dash", 1.1);
        this.go(20, v(10.6, 3.2, 0.0), OUT, 0.6)
            .clip("c_11_axe", 0.0, 22.0)
            .pose(Script.Pose.SLUMP)
            .cam(c(0.2, 60.0, 34.0, 5.0, 3.6, -1.6, -1.2, 1.05, 0.86).look(1.0));
        this.cue(4, "cine_riser", 1.3);
        this.go(4, v(11.1, 0.2, 0.0), IN, 0.0)
            .clip("c_11_axe", 23.0, 27.0)
            .pose(Script.Pose.HURT)
            .lines(1.0)
            .cam(c(0.6, 90.0, 90.0, 4.6, 4.2, 0.1, 0.1, 1.0, 0.94));
        this.cut(18)
            .v(v(12.0), v(11.9, -0.6, 0.0), SNAP, 0.0)
            .clip("c_11_axe", 27.0, 30.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.6, 90.0, 72.0, 3.2, 5.2, 0.1, 1.2, 0.84, 1.0).look(0.8));
        this.flip(0, 6);
        this.ev(0, Script.Kind.WHITE, 0.4);
        this.ev(0, Script.Kind.END, 1.0);
        this.boom(0, 4.0, v(12.0));
        this.rumble(0, 1.9, 16);
        this.cue(0, "cine_boom", 0.9);
        this.cue(0, "impact_heavy", 0.7);
        this.go(42, v(7.6, 0.0, 0.6), L, 0.0)
            .away()
            .clip("c_11_leave", 0.0, 40.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.0, 176.0, 160.0, 2.8, 4.0, 0.0, 0.2, 0.84, 0.95).look(1.35));
        this.cue(8, "v5_i_reply", 1.0);
    }

    private void substitute() {
        this.cut(20).clip("c_12_block", 0.0, 12.0).pose(Script.Pose.STAND).cam(c(0.0, 30.0, 10.0, 3.0, 2.2, 0.0, 0.1, 0.9, 0.78).look(1.3));
        this.title();
        this.ev(0, Script.Kind.AURA, 0.6, 40);
        this.cue(0, "ichi_guard", 0.9);
        this.cut(9)
            .a(pt(0))
            .v(v(0.0), pt(0, 1.5, 0.0, 0.0), IN, 0.0)
            .clip("c_12_block", 12.0, 14.0)
            .pose(Script.Pose.STAND)
            .cam(c(0.5, 84.0, 90.0, 4.6, 3.4, 0.1, 0.2, 1.0, 0.95));
        this.cut(17).clip("c_12_block", 14.0, 26.0).pose(Script.Pose.STAND).cam(c(0.5, 62.0, 40.0, 2.5, 2.1, 0.1, 0.2, 0.82, 0.74).look(1.35));
        this.ev(0, Script.Kind.SHOCK, 3.2, null, 2, null);
        this.ev(0, Script.Kind.SPARKS, 2.0);
        this.ev(5, Script.Kind.SPARKS, 1.0);
        this.ev(10, Script.Kind.SPARKS, 1.0);
        this.rumble(0, 1.0, 16);
        this.cue(0, "v5_clash", 0.9);
        this.cut(6).clip("c_12_shove", 0.0, 6.0).cam(c(0.4, 110.0, 104.0, 3.0, 2.8, 0.2, 0.2, 0.92, 0.88));
        this.cut(13)
            .v(pt(0, 1.5, 0.0, 0.0), v(5.5), OUT, 0.3)
            .clip("c_12_shove", 6.0, 14.0)
            .pose(Script.Pose.HURT)
            .cam(c(0.6, 74.0, 96.0, 5.0, 6.4, 0.3, 0.7, 1.05, 1.1));
        this.slam(0, 0.12, 1.2);
        this.cue(0, "ichi_smash", 1.0);
        this.go(15, v(1.6), IN, 0.0)
            .clip("c_12_run", 0.0, 15.0)
            .pose(Script.Pose.SLUMP)
            .lines(0.6)
            .cam(c(0.0, 22.0, 12.0, 4.6, 3.2, -0.5, -0.2, 1.1, 0.98).look(1.1));
        this.cue(0, "ichi_dash", 0.9);
        this.go(15, v(2.6, 3.4, 0.0), OUT, 0.5)
            .clip("c_12_split", 0.0, 12.0)
            .pose(Script.Pose.SLUMP)
            .cam(c(0.1, 40.0, 16.0, 4.6, 3.2, -1.4, -0.8, 1.05, 0.88).look(1.4));
        this.cue(2, "cine_riser", 1.3);
        this.go(5, v(3.6), IN, 0.0).clip("c_12_split", 13.0, 18.0).pose(Script.Pose.SLUMP).lines(1.0).cam(c(0.6, 88.0, 90.0, 5.6, 5.0, 0.3, 0.3, 1.0, 0.98));
        this.cut(20)
            .v(v(5.5), v(7.0, 5.6, 0.0), OUT, 0.0)
            .clip("c_12_split", 18.0, 24.0)
            .pose(Script.Pose.TUMBLE, 1.2)
            .cam(c(0.5, 104.0, 84.0, 8.5, 9.5, -0.6, 0.2, 1.15, 1.18).look(1.6));
        this.flip(0, 4);
        this.ev(0, Script.Kind.WHITE, 0.4);
        this.boom(0, 3.4, v(4.6));
        this.art(0, "gouge", 1.7, v(4.2), 12);

        for (int i = 1; i < 5; i++) {
            this.boom(i * 2, 2.2 + (double)i * 0.35, v(4.6 + (double)i * 1.9));
        }

        this.slam(3, 0.18, 1.8);
        this.rumble(0, 2.0, 18);
        this.cue(0, "cine_boom", 0.9);
        this.cue(1, "crash", 0.8);
        this.cue(4, "cine_rumble", 0.9);
        this.go(13, v(5.6, 5.4, 0.0), OUT, 0.4)
            .v(v(7.0, 5.6, 0.0), v(7.1, 6.2, 0.0), L, 0.0)
            .clip("c_12_split", 0.0, 10.0)
            .pose(Script.Pose.TUMBLE, 0.4)
            .lines(0.6)
            .cam(c(0.4, 40.0, 60.0, 6.0, 4.6, -2.2, -1.2, 1.12, 1.0));
        this.cue(0, "ichi_dash", 0.8);
        this.cut(5).clip("c_12_split", 11.0, 13.0).pose(Script.Pose.HURT).cam(c(0.0, 16.0, 10.0, 2.4, 2.0, 0.2, 0.2, 0.8, 0.72).look(1.5));
        this.cue(0, "v5_i_finish", 1.0);
        this.go(9, v(8.0, 0.2, 0.0), IN, 0.0)
            .v(v(7.1, 6.2, 0.0), v(9.2), IN, 0.0)
            .clip("c_12_split", 14.0, 20.0)
            .pose(Script.Pose.FALL, 0.5)
            .lines(1.0)
            .cam(c(0.6, 90.0, 94.0, 9.0, 8.4, 0.6, 1.0, 1.2, 1.15).await());
        this.slam(1, 0.35, 1.5);
        this.ev(1, Script.Kind.SLASH, 3.4, 1);
        this.art(1, "blood", 2.0, null, 1);
        this.cue(1, "ichi_slash5", 0.7);
        this.cut(38)
            .v(v(9.2), v(9.2, -1.0, 0.0), SNAP, 0.0)
            .clip("c_12_split", 20.0, 24.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.7, 70.0, 110.0, 9.0, 13.0, 1.4, 4.2, 1.12, 1.08));
        this.flip(0, 5);
        this.ev(0, Script.Kind.END, 1.0);
        this.ev(0, Script.Kind.WHITE, 0.5);
        this.boom(0, 5.2, v(9.2));
        this.ev(0, Script.Kind.SHOCK, 9.0, v(9.2, 0.4, 0.0), 0, null);
        this.art(1, "gouge", 1.5, v(9.6), 9);
        this.art(0, "cutup", 5.5, v(9.2, 1.4, 0.0), 18);
        this.rumble(0, 2.2, 24);
        this.cue(0, "cine_boom", 0.7);
        this.cue(1, "crash", 0.6);
        this.cut(38).clip("c_12_shoulder", 0.0, 34.0).pose(Script.Pose.LIE).turn(150.0).cam(c(0.0, 10.0, 30.0, 2.8, 3.8, -0.4, 0.0, 0.84, 0.95).look(1.4));
    }

    private void shikai() {
        this.cut(20).clip("c_13_unwrap", 0.0, 20.0).pose(Script.Pose.STAND).cam(c(0.0, 34.0, 8.0, 3.4, 2.5, -0.2, 0.1, 0.95, 0.82).look(1.4));
        this.title();
        this.ev(0, Script.Kind.AURA, 1.0, 60);
        this.cue(0, "release_13", 1.0);
        this.cut(24).clip("c_13_whirl", 0.0, 24.0).bare().pose(Script.Pose.STAND).cam(c(0.0, 40.0, 110.0, 5.4, 6.4, 1.8, 0.2, 1.05, 1.1).look(1.7));
        this.art(0, "spinblade", 1.0, null, 25);
        this.cue(0, "cyclone", 0.7);
        this.cue(12, "cyclone", 0.95);
        this.rumble(6, 0.6, 18);
        this.cut(6).clip("c_13_fling", 0.0, 6.0).bare().pose(Script.Pose.STAND).cam(c(0.1, 160.0, 156.0, 3.4, 3.0, 0.4, 0.4, 0.9, 0.86));
        this.cut(5).clip("c_13_fling", 7.0, 9.0).bare().pose(Script.Pose.STAND).lines(0.8).cam(c(0.6, 74.0, 84.0, 5.4, 5.0, 0.3, 0.3, 1.1, 1.05));
        this.art(0, "throwblade", 1.15, null, 46);
        this.cue(0, "v5_i_dash", 0.8);
        this.cut(15)
            .v(v(0.0), v(10.0), OUT, 0.3)
            .clip("c_13_fling", 9.0, 14.0)
            .bare()
            .pose(Script.Pose.HURT)
            .drill()
            .cam(c(0.9, 60.0, 92.0, 5.0, 5.6, 0.3, 0.6, 1.1, 1.0));
        this.slam(0, 0.16, 1.7);
        this.flip(0, 3);
        this.boom(13, 3.0, v(10.0));
        this.cue(0, "impact_heavy", 0.8);
        this.cue(13, "crash", 1.1);
        this.cut(8).clip("c_13_yank", 0.0, 4.0).bare().pose(Script.Pose.SLUMP).cam(c(0.1, 168.0, 172.0, 3.0, 2.7, 0.3, 0.3, 0.9, 0.84));
        this.go(12, v(-3.0), L, 0.0)
            .v(v(10.0), v(-1.6, 0.6, 0.0), IN, 1.6)
            .clip("c_13_yank", 5.0, 12.0)
            .bare()
            .pose(Script.Pose.FLY)
            .lines(0.8)
            .cam(c(0.6, 100.0, 70.0, 6.6, 4.4, 0.4, 0.2, 1.15, 0.95));
        this.cue(0, "hook", 0.7);
        this.cut(4).clip("c_haymaker", 4.0, 7.0).pose(Script.Pose.HURT).cam(c(0.5, 84.0, 82.0, 2.5, 2.3, 0.1, 0.1, 0.8, 0.76).roll(-8.0, -9.0));
        this.slam(1, 0.14, 1.6);
        this.flip(1, 3);
        this.cue(1, "cine_boom", 1.2);
        this.cut(15)
            .v(v(-1.6, 0.6, 0.0), v(12.0), OUT, 0.8)
            .clip("c_haymaker", 8.0, 14.0)
            .pose(Script.Pose.TUMBLE, 1.5)
            .drill()
            .lines(0.7)
            .cam(c(0.8, 64.0, 90.0, 6.0, 7.0, 0.5, 1.2, 1.15, 1.1));
        this.boom(13, 3.0, v(12.0));
        this.cue(0, "cine_sonic", 1.0);
        this.go(20, v(1.5), IO, 0.0)
            .clip("c_13_drag", 0.0, 20.0)
            .pose(Script.Pose.SLUMP)
            .lines(0.7)
            .cam(c(0.0, 150.0, 96.0, 3.8, 3.4, -0.6, -0.5, 1.12, 1.05).look(0.8));
        this.art(0, "grind", 1.8, null, 20);
        this.cue(0, "ichi_dash", 0.8);
        this.cut(26).clip("c_13_moon", 0.0, 21.0).pose(Script.Pose.SLUMP).cam(c(0.0, 30.0, -10.0, 3.8, 2.5, -0.4, 0.2, 1.0, 0.78).look(1.2));
        this.ev(0, Script.Kind.AURA, 2.0, 34);
        this.ev(4, Script.Kind.PILLAR, 0.9, v(1.5), 24, null);
        this.rumble(0, 0.8, 26);
        this.cue(0, "cine_riser", 0.85);
        this.cue(20, "v5_i_moon", 1.0);
        this.cut(12).clip("c_13_moon", 22.0, 28.0).pose(Script.Pose.HURT).lines(0.6).cam(c(0.5, 66.0, 96.0, 9.5, 11.0, 1.2, 2.8, 1.15, 1.2));
        this.ev(0, Script.Kind.WAVE, 9.0, v(12.0), 11, null);
        this.ev(0, Script.Kind.WHITE, 0.5);
        this.rumble(0, 1.6, 12);
        this.cue(0, "ichi_ultimate", 0.9);
        this.cut(6).clip("c_13_moon", 28.0, 30.0).pose(Script.Pose.HURT).cam(c(1.0, 150.0, 146.0, 3.2, 2.9, 0.2, 0.2, 0.84, 0.8));
        this.flip(0, 6);
        this.hit(0, 0.1);
        this.cut(34)
            .clip("c_13_moon", 30.0, 34.0)
            .v(v(12.0), v(12.0, -1.4, 0.0), OUT, 0.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.7, 118.0, 92.0, 18.0, 24.0, 5.0, 9.0, 1.15, 1.1));
        this.burst(8.0, v(12.0));
        this.art(2, "cutway", 20.0, v(12.0, 0.6, 0.0), 34);
        this.cut(38).clip("c_12_shoulder", 6.0, 34.0).pose(Script.Pose.LIE).cam(c(0.0, 186.0, 168.0, 3.2, 4.4, 0.0, 0.5, 0.9, 1.0).look(1.4));
    }

    private void bankai() {
        this.cut(24).clip("c_14_ready", 0.0, 26.0).pose(Script.Pose.STAND).cam(c(0.0, 40.0, 6.0, 4.2, 2.1, 0.1, 0.2, 1.0, 0.72).look(1.4));
        this.title();
        this.boom(2, 1.6, pt(0));
        this.ev(2, Script.Kind.PILLAR, 0.9, pt(0), 24, null);
        this.ev(0, Script.Kind.AURA, 1.3, 30);
        this.ev(0, Script.Kind.DOME, 1.0, 150);
        this.cue(0, "release_14", 1.0);
        this.cut(5)
            .clip("c_14_blur", 0.0, 5.0)
            .a(pt(0), v(-4.5), SNAP, 0.0)
            .turn(-80.0)
            .lines(1.0)
            .pose(Script.Pose.STAND)
            .cam(c(0.7, 160.0, 150.0, 4.6, 4.4, 0.3, 0.3, 1.05, 1.0));
        this.ev(0, Script.Kind.VANISH, 1.0);
        this.cue(0, "cine_vanish", 1.1);
        double[] turns = new double[]{1.25, 1.5, 1.75, 2.0};

        for (int i = 0; i < 4; i++) {
            this.cut(12)
                .aOrbit(v(0.0), 4.5 - (double)i * 0.5, turns[i], L)
                .turn(-80.0)
                .clip("c_14_blur", 0.0, 24.0)
                .v(v(0.0, (double)i * 0.25, 0.0))
                .pose(i % 2 == 0 ? Script.Pose.HURT : Script.Pose.SLUMP)
                .lines(0.5)
                .cam(
                    i == 1
                        ? c(1.0, 0.0, 40.0, 7.5, 7.0, 5.6, 6.4, 1.05, 1.0).look(0.6)
                        : c(1.0, (double)(70 + i * 80), (double)(100 + i * 80), 6.2 - (double)i * 0.7, 5.6 - (double)i * 0.8, -0.2, 0.3, 1.1, 1.0)
                            .roll(i % 2 == 0 ? 6.0 : -6.0, 0.0)
                );
            this.art(0, "images", (double)(7 + i), v(0.0), 12);

            for (int j = 0; j < 4; j++) {
                this.hit(1 + j * 3, 0.018);
                this.ev(1 + j * 3, Script.Kind.SLASH, 1.6 + 0.25 * (double)i, 2);
                this.cue(1 + j * 3, j % 2 == 0 ? "aizen_flash" : "ichi_slash1", 1.1 + 0.05 * (double)i);
            }

            this.rumble(0, 0.6 + 0.15 * (double)i, 12);
        }

        this.cut(22)
            .a(v(-1.75))
            .v(v(0.0))
            .clip("c_14_point", 0.0, 22.0)
            .pose(Script.Pose.HURT)
            .cam(c(0.5, 88.0, 66.0, 2.8, 1.9, 0.3, 0.35, 0.86, 0.7).look(1.4));
        this.cue(0, "ichi_guard", 1.2);
        this.art(3, "orb", 0.5, null, 22);
        this.cue(4, "cine_riser", 1.2);
        this.cue(8, "v5_i_bankai", 1.0);
        this.cut(5).clip("c_14_fire", 0.0, 5.0).pose(Script.Pose.HURT).cam(c(0.0, 14.0, 10.0, 2.0, 1.8, 0.1, 0.1, 0.76, 0.7).look(1.5));
        this.cut(17)
            .clip("c_14_fire", 6.0, 16.0)
            .v(v(0.0), w(0.0), L, 0.0)
            .pose(Script.Pose.FLY)
            .drill()
            .lines(1.0)
            .cam(c(0.9, 60.0, 116.0, 7.0, 9.0, 0.8, 2.2, 1.2, 1.3));
        this.ev(0, Script.Kind.WAVE, 7.0, w(0.5), 17, null);
        this.ev(0, Script.Kind.WHITE, 0.4);
        this.slam(0, 0.16, 2.0);
        this.rumble(1, 1.7, 16);
        this.cue(0, "ichi_ultimate", 1.1);
        this.cue(0, "cine_sonic", 0.7);
        this.cut(6).clip("c_14_fire", 15.0, 16.0).pose(Script.Pose.HURT).cam(c(1.0, 20.0, 18.0, 2.8, 2.5, 0.2, 0.2, 0.8, 0.76));
        this.flip(0, 6);
        this.cut(32).v(w(0.0), w(0.0, -1.5), OUT, 0.0).pose(Script.Pose.LIE).cam(c(1.0, 160.0, 130.0, 17.0, 22.0, 4.0, 7.5, 1.15, 1.1));
        this.burst(7.5, w(0.0));
        this.cut(36).clip("c_14_ready", 16.0, 30.0).pose(Script.Pose.LIE).cam(c(0.0, 180.0, 150.0, 2.6, 3.8, -0.2, 0.3, 0.84, 0.95).look(1.45));
    }

    private void mask() {
        this.cut(17).clip("c_15_mask", 0.0, 16.0).pose(Script.Pose.STAND).cam(c(0.0, 12.0, 0.0, 2.2, 1.2, 0.0, 0.1, 0.8, 0.62).look(1.6));
        this.title();
        this.art(0, "mask", 1.0, null, 24);
        this.ev(0, Script.Kind.DOME, 1.1, 60);
        this.cue(0, "ichi_hollow", 1.0);
        this.cut(17).clip("c_15_mask", 16.0, 26.0).pose(Script.Pose.STAND).cam(c(0.0, -20.0, -44.0, 2.6, 5.2, -0.6, 0.2, 1.05, 1.15).look(1.4).roll(7.0, 0.0));
        this.boom(0, 2.6, pt(0));
        this.ev(0, Script.Kind.AURA, 2.0, 46);
        this.ev(0, Script.Kind.BOLT, 1.0, pt(0, 0.0, 1.0, 0.0), 8, null);
        this.rumble(0, 1.6, 16);
        this.cue(0, "v5_i_hollow", 0.9);
        this.cut(4)
            .a(pt(0), v(-0.95), SNAP, 0.0)
            .clip("c_15_grip", 0.0, 4.0)
            .lines(1.0)
            .pose(Script.Pose.STAND)
            .cam(c(0.5, 90.0, 90.0, 4.6, 3.8, 0.2, 0.2, 1.1, 1.0));
        this.ev(0, Script.Kind.VANISH, 1.0);
        this.cue(0, "cine_vanish", 0.7);
        this.cut(8)
            .clip("c_15_grip", 4.0, 10.0)
            .v(v(0.0), v(0.0, 0.4, 0.0), OUT, 0.0)
            .pose(Script.Pose.HELD)
            .cam(c(0.8, 60.0, 54.0, 1.9, 1.7, 0.4, 0.4, 0.74, 0.7).look(1.6));
        this.slam(0, 0.06, 1.2);
        this.cue(0, "hook", 0.6);
        Script.Pt[] road = new Script.Pt[]{v(-0.95), v(6.0, 0.0, 3.5), v(12.0, 0.0, -2.5), w(-1.0)};

        for (int i = 0; i < 3; i++) {
            Script.Pt a = road[i];
            Script.Pt b = road[i + 1];
            this.cut(12)
                .a(a, b, L, 0.0)
                .v(pt(a.at(), a.f() + 0.95, 0.4, a.s()), pt(b.at(), b.f() + 0.95, 0.4, b.s()), L, 0.0)
                .clip("c_15_faceplant", 0.0, 24.0)
                .pose(Script.Pose.HELD)
                .drill()
                .lines(0.9)
                .cam(c(0.6, i == 0 ? 130.0 : (i == 1 ? -40.0 : 60.0), i == 0 ? 90.0 : (i == 1 ? -80.0 : 30.0), 4.2, 4.6, i == 1 ? -0.4 : 0.4, 0.5, 1.2, 1.25));
            this.hit(4, 0.03);
            this.hit(9, 0.03);
            this.rumble(0, 1.2, 12);
            this.cue(0, "cine_rumble", 0.9 + 0.1 * (double)i);
            this.ev(6, Script.Kind.SPARKS, 1.6);
        }

        this.cut(12)
            .v(w(-0.05, 0.4), w(0.0, -0.8), SNAP, 0.0)
            .clip("c_1_stomp", 9.0, 14.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.7, 80.0, 100.0, 5.0, 4.4, 0.8, 1.2, 1.05, 0.95));
        this.slam(0, 0.1, 1.8);
        this.boom(0, 3.8, w(0.0));
        this.cue(0, "crash", 0.8);
        this.cut(7).a(w(-7.0, 2.4)).clip("c_14_fire", 0.0, 5.0).pose(Script.Pose.LIE).cam(c(0.2, 150.0, 144.0, 4.4, 4.0, 0.2, 0.2, 1.05, 1.0));
        this.ev(0, Script.Kind.VANISH, 1.0);
        this.cue(0, "cine_vanish", 0.8);
        this.cut(26).hide().v(w(0.0, -0.4), w(0.0, 0.2), IO, 0.0).pose(Script.Pose.HURT).cam(c(1.0, 60.0, 150.0, 11.0, 9.0, 5.0, 2.4, 1.2, 1.1));
        this.art(0, "moon", 3.0, w(0.0, 0.6), 8);

        for (int i = 1; i < 6; i++) {
            this.art(i * 3, "moonfrom", (double)i, w(0.0, 0.6), 7);
            this.cue(i * 3, "ichi_slash" + (i % 4 + 1), 0.8 + 0.05 * (double)i);
        }

        for (int i = 0; i < 6; i++) {
            this.slam(6 + i * 3, 0.025, 1.2);
            if (i % 2 == 0) {
                this.boom(6 + i * 3, 2.4, w(0.0));
            }
        }

        this.cue(0, "v5_i_wave", 0.9);
        this.cut(4)
            .a(w(-1.0))
            .v(w(0.0, -0.8))
            .clip("c_15_skewer", 0.0, 3.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.0, 200.0, 198.0, 2.4, 2.2, -0.2, -0.2, 0.84, 0.8).look(1.6));
        this.cut(30).clip("c_15_skewer", 4.0, 28.0).pose(Script.Pose.LIE).cam(c(0.4, 150.0, 52.0, 3.2, 2.2, 0.3, 0.1, 0.94, 0.78).look(1.0));
        this.slam(0, 0.1, 1.2);
        this.art(0, "blood", 2.2, null, 1);
        this.art(2, "orbin", 1.7, null, 29);
        this.rumble(2, 1.2, 28);
        this.cue(0, "aizen_pierce", 0.7);
        this.cue(6, "v5_i_wave", 0.8);
        this.cue(2, "cine_riser", 0.8);

        for (int ix = 0; ix < 5; ix++) {
            this.hit(5 + ix * 5, 0.02);
        }

        this.cut(6).clip("c_15_skewer", 28.0, 30.0).pose(Script.Pose.LIE).cam(c(0.0, 184.0, 182.0, 1.6, 1.4, 0.2, 0.2, 0.66, 0.6).look(1.35));
        this.flip(0, 6);
        this.cut(32).clip("c_15_skewer", 30.0, 30.0).pose(Script.Pose.LIE).cam(c(1.0, 48.0, 84.0, 16.0, 21.0, 3.0, 7.0, 1.18, 1.1));
        this.burst(8.0, w(0.0));
        this.cut(38)
            .a(w(-1.0), w(-3.4), OUT, 0.0)
            .clip("c_15_pant", 0.0, 30.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.0, 30.0, 10.0, 3.0, 1.8, 0.0, 0.0, 0.88, 0.7).look(1.25));
    }

    private void vasto() {
        this.cut(18).clip("c_16_rise", 0.0, 16.0).pose(Script.Pose.STAND).cam(c(0.0, 172.0, 160.0, 4.4, 3.4, -0.8, -0.6, 1.0, 0.9).look(1.3));
        this.title();
        this.ev(0, Script.Kind.DOME, 1.2, 40);
        this.ev(0, Script.Kind.AURA, 1.6, 40);
        this.cue(0, "cine_riser", 0.6);
        this.cut(20).clip("c_16_rise", 17.0, 32.0).pose(Script.Pose.STAND).cam(c(0.0, 20.0, -12.0, 2.6, 5.4, -0.7, 0.2, 0.95, 1.15).look(1.6));
        this.boom(1, 3.6, pt(0));
        this.ev(1, Script.Kind.WHITE, 0.4);
        this.rumble(1, 2.0, 20);
        this.cue(1, "release_16", 1.0);
        this.cut(20).a(pt(0)).hide().clip("c_16_loom", 0.0, 4.0).pose(Script.Pose.STAND).cam(c(1.0, 172.0, 140.0, 3.4, 2.6, 0.3, 0.3, 0.95, 0.8).look(1.4));
        this.cut(22).a(v(1.3)).clip("c_16_loom", 0.0, 20.0).pose(Script.Pose.STAND).cam(c(1.0, 196.0, 184.0, 3.2, 2.2, 0.0, 0.2, 0.9, 0.72).look(1.5));
        this.cue(10, "aizen_pressure", 0.6);
        this.cut(5).clip("c_16_claw", 2.0, 6.0).pose(Script.Pose.HURT).cam(c(0.5, 270.0, 268.0, 3.0, 2.7, 0.1, 0.1, 0.9, 0.86));
        this.cut(14)
            .v(v(0.0), v(-9.0), OUT, 1.2)
            .clip("c_16_claw", 7.0, 14.0)
            .pose(Script.Pose.TUMBLE, 1.5)
            .drill()
            .cam(c(0.6, 250.0, 284.0, 6.0, 7.6, 0.4, 1.0, 1.1, 1.15));
        this.slam(0, 0.16, 1.8);
        this.art(0, "blood", 3.0, null, 1);
        this.ev(0, Script.Kind.SLASH, 2.6, 4);
        this.flip(0, 3);
        this.cue(0, "impact_heavy", 0.6);
        this.cut(8).clip("c_16_hurl", 0.0, 8.0).pose(Script.Pose.RISE).cam(c(0.0, 190.0, 184.0, 3.2, 2.6, 0.1, 0.1, 0.9, 0.82).look(1.4));
        this.cut(5).clip("c_16_hurl", 9.0, 12.0).bare().pose(Script.Pose.HURT).lines(1.0).cam(c(0.5, 262.0, 270.0, 7.0, 6.6, 0.6, 0.6, 1.15, 1.1));
        this.art(0, "throwblade", 1.1, null, 84);
        this.cue(0, "cine_sonic", 1.3);
        this.cut(14)
            .v(v(-9.0), v(-13.5), SNAP, 0.0)
            .clip("c_16_hurl", 12.0, 16.0)
            .bare()
            .pose(Script.Pose.LIE)
            .drill()
            .cam(c(1.0, 300.0, 280.0, 5.0, 4.6, 0.7, 1.4, 1.05, 0.95));
        this.slam(0, 0.12, 1.6);
        this.boom(2, 3.0, v(-13.5));
        this.cue(0, "aizen_pierce", 0.6);
        this.cue(2, "crash", 0.9);
        this.go(30, v(-11.6), L, 0.0)
            .clip("c_16_prowl", 0.0, 32.0)
            .bare()
            .pose(Script.Pose.LIE)
            .cam(c(0.0, 178.0, 196.0, 6.4, 3.0, -0.9, -0.6, 1.0, 0.86).look(1.2));

        for (int i = 0; i < 4; i++) {
            this.rumble(3 + i * 7, 0.35, 4);
            this.cue(3 + i * 7, "aizen_step", 0.55);
        }

        this.go(9, v(-12.7), L, 0.0)
            .clip("c_16_foot", 0.0, 9.0)
            .bare()
            .pose(Script.Pose.LIE)
            .cam(c(0.5, 262.0, 268.0, 3.0, 2.6, -0.2, 0.0, 0.92, 0.84).look(0.8));
        this.slam(8, 0.05, 1.0);
        this.boom(8, 1.8, v(-13.5));
        this.cue(8, "impact_heavy", 0.7);
        this.cut(38).clip("c_16_foot", 9.0, 46.0).bare().pose(Script.Pose.LIE).cam(c(0.2, 196.0, 232.0, 3.2, 2.0, -0.9, -0.2, 1.0, 0.72).look(1.5));
        this.art(0, "orbhorn", 1.5, null, 40);
        this.ev(0, Script.Kind.DOME, 1.35, 66);
        this.rumble(6, 1.1, 32);
        this.cue(0, "v5_i_cero", 0.8);
        this.cue(0, "cine_riser", 0.7);

        for (int i = 0; i < 3; i++) {
            this.ev(10 + i * 9, Script.Kind.BOLT, 1.0, v(-12.7, 2.0, 0.0), 7, null);
        }

        this.cut(28).clip("c_16_foot", 47.0, 60.0).bare().pose(Script.Pose.LIE).cam(c(0.5, 250.0, 286.0, 13.0, 18.0, 2.0, 4.0, 1.2, 1.25));
        this.ev(0, Script.Kind.WHITE, 0.8);
        this.ev(0, Script.Kind.BEAM, 2.4, v(-13.5), 28, null);
        this.ev(0, Script.Kind.PILLAR, 2.0, v(-13.5), 34, null);
        this.boom(0, 4.5, v(-13.5));
        this.boom(12, 6.0, v(-13.5));
        this.rumble(0, 2.0, 28);
        this.cue(0, "ichi_cero", 0.7);
        this.cue(0, "cine_boom", 0.7);

        for (int i = 0; i < 5; i++) {
            this.hit(2 + i * 5, 0.025);
        }

        this.cut(5).clip("c_16_foot", 58.0, 60.0).bare().cam(c(0.0, 182.0, 181.0, 1.7, 1.5, 0.0, 0.0, 0.7, 0.64).look(1.75));
        this.flip(0, 5);
        this.cut(34).bare().pose(Script.Pose.LIE).cam(c(1.0, 230.0, 262.0, 19.0, 24.0, 5.0, 9.0, 1.18, 1.1));
        this.burst(9.0, v(-13.5));
        this.cut(38)
            .a(v(-12.7), v(-11.0), OUT, 0.0)
            .clip("c_16_loom", 0.0, 20.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.0, 150.0, 176.0, 5.6, 3.0, -0.8, -0.3, 1.0, 0.8).look(1.5));
    }

    private void dangai() {
        this.cut(28).clip("c_17_calm", 0.0, 28.0).pose(Script.Pose.STAND).cam(c(0.0, 160.0, 200.0, 3.8, 2.8, 0.0, 0.2, 0.95, 0.84).look(1.45));
        this.title();
        this.cue(0, "release_17", 1.0);
        this.cut(12)
            .v(v(0.0), pt(0, 1.0, 0.0, 0.0), IN, 0.0)
            .clip("c_17_calm", 28.0, 30.0)
            .pose(Script.Pose.STAND)
            .lines(0.5)
            .cam(c(0.6, 100.0, 88.0, 4.8, 3.4, 0.2, 0.2, 1.05, 0.95));
        this.cut(26).clip("c_17_catch", 3.0, 24.0).pose(Script.Pose.STAND).cam(c(0.4, 84.0, 48.0, 3.0, 2.2, 0.2, 0.3, 0.88, 0.74).look(1.4));
        this.art(0, "gale", -1.0, null, 26);
        this.ev(0, Script.Kind.SHOCK, 5.0, null, 2, null);
        this.flip(0, 4);

        for (int i = 0; i < 4; i++) {
            this.ev(1 + i * 2, Script.Kind.BOOM, 2.4 + (double)i, pt(0, -4.5 - (double)(i * 4), 0.0, 0.0), 1, null);
        }

        this.rumble(0, 1.8, 20);
        this.cue(0, "cine_boom", 0.8);
        this.cue(2, "cine_rumble", 0.8);
        this.cut(9)
            .clip("c_17_carry", 0.0, 4.0)
            .v(pt(0, 1.0, 0.0, 0.0), pt(0, 0.95, 0.35, 0.0), OUT, 0.0)
            .pose(Script.Pose.HELD)
            .cam(c(0.7, 56.0, 50.0, 2.0, 1.7, 0.4, 0.4, 0.74, 0.68).look(1.6));
        this.slam(0, 0.08, 1.1);
        this.cue(0, "hook", 0.6);
        Script.Pt[] sky = new Script.Pt[]{pt(0), v(3.0, 9.0, 0.0), v(9.0, 13.0, -3.0), w(-3.0, 9.0)};

        for (int i = 0; i < 3; i++) {
            Script.Pt a = sky[i];
            Script.Pt b = sky[i + 1];
            this.cut(i == 0 ? 10 : 13)
                .a(a, b, i == 0 ? OUT : L, 0.0)
                .v(pt(a.at(), a.f() + 0.95, a.u() + 0.35, a.s()), pt(b.at(), b.f() + 0.95, b.u() + 0.35, b.s()), i == 0 ? OUT : L, 0.0)
                .clip("c_17_carry", 0.0, 20.0)
                .pose(Script.Pose.HELD)
                .lines(1.0)
                .cam(c(0.5, i == 0 ? 80.0 : (i == 1 ? 130.0 : 30.0), i == 0 ? 90.0 : (i == 1 ? 100.0 : 50.0), 5.4, 4.6, i == 0 ? -1.6 : 0.4, 0.6, 1.25, 1.2));
            this.ev(0, Script.Kind.SHOCK, 5.0, null, 2, null);
            this.rumble(0, 1.0, 11);
            this.cue(0, i == 0 ? "cine_sonic" : "cine_rumble", 0.8 + 0.1 * (double)i);
        }

        this.cut(8)
            .a(w(-3.0, 9.0), w(-4.0, 8.6), OUT, 0.0)
            .v(w(-2.05, 9.35), w(0.0), IN, 0.0)
            .clip("c_17_flick", 4.0, 14.0)
            .pose(Script.Pose.FLY)
            .drill()
            .lines(1.0)
            .cam(c(0.9, 60.0, 66.0, 12.0, 13.0, 1.0, 1.4, 1.2, 1.25).await());
        this.cut(16)
            .a(w(-4.0, 8.6), w(-9.0), IN, 0.0)
            .v(w(0.0), w(0.0, -1.0), SNAP, 0.0)
            .clip("c_17_calm", 0.0, 12.0)
            .pose(Script.Pose.LIE)
            .cam(c(1.0, 70.0, 96.0, 12.0, 11.0, 2.6, 4.0, 1.2, 1.1));
        this.slam(0, 0.14, 2.2);
        this.boom(0, 6.0, w(0.0));
        this.ev(0, Script.Kind.WHITE, 0.3);
        this.cue(0, "crash", 0.6);
        this.cue(0, "cine_boom", 0.7);
        this.cut(18)
            .v(w(0.0, -1.0), w(0.0), IO, 0.0)
            .clip("c_17_calm", 0.0, 18.0)
            .pose(Script.Pose.KNEEL)
            .cam(c(0.0, 30.0, 60.0, 11.0, 12.0, 1.4, 2.4, 1.15, 1.18).look(2.6));
        this.ev(0, Script.Kind.COFFIN, 1.0, w(-9.0), 26, null);
        this.cue(0, "aizen_coffin", 0.7);
        this.rumble(0, 1.0, 18);
        this.cut(9).clip("c_17_sweep", 0.0, 8.0).pose(Script.Pose.KNEEL).cam(c(0.0, 14.0, 10.0, 2.4, 2.0, 0.1, 0.1, 0.8, 0.7).look(1.5));
        this.cut(24).clip("c_17_sweep", 9.0, 22.0).pose(Script.Pose.KNEEL).cam(c(0.0, 24.0, 50.0, 7.0, 9.0, 0.2, 1.6, 1.15, 1.15).look(1.8));
        this.flip(0, 5);
        this.ev(0, Script.Kind.WHITE, 0.6);
        this.art(0, "shatter", 5.5, w(-9.0, 3.0), 34);
        this.art(0, "shatter", 3.5, w(-9.0, 1.4), 40);
        this.ev(0, Script.Kind.SHOCK, 12.0, w(-9.0, 1.4), 0, null);
        this.rumble(0, 2.0, 18);
        this.cue(0, "v5_break", 0.4);
        this.cue(0, "cine_boom", 0.8);
        this.cut(26).clip("c_17_stroke", 0.0, 24.0).pose(Script.Pose.KNEEL).cam(c(0.0, 40.0, 4.0, 2.6, 1.5, 0.2, 0.2, 0.8, 0.62).look(1.6));
        this.ev(0, Script.Kind.DOME, 1.45, 60);
        this.cue(4, "cine_riser", 0.6);
        this.cut(5).clip("c_17_stroke", 25.0, 29.0).pose(Script.Pose.HURT).cam(c(0.5, 90.0, 90.0, 15.0, 15.0, 1.4, 1.4, 1.15, 1.15));
        this.art(1, "cutside", 60.0, w(0.0, 1.3), 46);
        this.cue(1, "aizen_unsheathe", 0.5);
        this.cut(26).clip("c_17_stroke", 30.0, 40.0).pose(Script.Pose.HURT).cam(c(0.15, 188.0, 180.0, 4.2, 5.4, 0.6, 0.9, 1.0, 1.05).look(1.4));
        this.cue(20, "ichi_guard", 0.8);
        this.cut(7).pose(Script.Pose.HURT).cam(c(1.0, 170.0, 168.0, 3.0, 2.8, 0.2, 0.2, 0.78, 0.74));
        this.flip(0, 6);
        this.hit(0, 0.1);
        this.ev(0, Script.Kind.SLASH, 7.0, 1);
        this.cue(0, "aizen_cut", 0.5);
        this.cut(36).v(w(0.0), w(0.0, -1.6), OUT, 0.0).pose(Script.Pose.LIE).cam(c(0.8, 168.0, 186.0, 21.0, 27.0, 7.0, 12.0, 1.2, 1.15));
        this.burst(7.0, w(0.0));

        for (int i = 1; i <= 4; i++) {
            for (int s = -1; s <= 1; s += 2) {
                this.boom(i * 2, 4.4, pt(2, 0.0, 0.0, (double)(s * i) * 5.5));
                this.ev(i * 2, Script.Kind.PILLAR, 0.9, pt(2, 0.0, 0.0, (double)(s * i) * 5.5), 24, null);
            }
        }

        this.cue(5, "cine_boom", 0.7);
        this.cut(34).clip("c_17_calm", 0.0, 30.0).turn(140.0).pose(Script.Pose.LIE).cam(c(0.0, 6.0, 28.0, 2.6, 3.6, 0.0, 0.2, 0.84, 0.95).look(1.45));
    }

    private void mugetsu() {
        this.cut(34).clip("c_18_drift", 0.0, 34.0).pose(Script.Pose.STAND).cam(c(0.0, 170.0, 24.0, 3.6, 2.2, 0.4, 0.2, 0.95, 0.74).look(1.5));
        this.title();
        this.ev(0, Script.Kind.DOME, 1.3, 120);
        this.art(0, "feathers", 5.0, pt(0), 110);
        this.art(0, "darkpillar", 0.5, null, 34);
        this.cue(0, "v6_i_mugetsu", 1.0);
        this.cue(0, "aizen_field", 0.6);
        this.go(28, v(-2.2), L, 0.0)
            .v(v(0.0), v(3.0), IO, 0.0)
            .clip("c_walk", 0.0, 28.0)
            .pose(Script.Pose.SLUMP)
            .cam(c(0.5, 80.0, 100.0, 5.0, 5.6, -0.2, 0.2, 1.0, 1.0));
        this.art(4, "gravity", 1.6, null, 44);
        this.cue(4, "aizen_pressure", 0.6);
        this.hit(12, 0.05);
        this.cut(20).v(v(3.0), v(9.0), IO, 0.0).clip("c_18_drift", 20.0, 40.0).pose(Script.Pose.SLUMP).cam(c(1.0, 172.0, 176.0, 4.4, 5.6, 0.3, 0.4, 0.95, 1.0));
        this.hit(4, 0.05);
        this.hit(14, 0.05);
        this.ev(4, Script.Kind.BOOM, 3.0, v(5.0), 2, null);
        this.rumble(0, 0.9, 20);
        this.cut(40).clip("c_18_arm", 0.0, 40.0).pose(Script.Pose.KNEEL).cam(c(0.0, 40.0, 10.0, 4.2, 3.0, -0.8, -0.9, 1.0, 0.92).look(1.8));
        this.art(16, "darkpillar", 1.6, null, 44);
        this.rumble(16, 1.2, 24);
        this.cue(10, "cine_riser", 0.55);
        this.ev(0, Script.Kind.DOME, 1.45, 100);
        this.cut(8).clip("c_18_arm", 40.0, 40.0).pose(Script.Pose.KNEEL).cam(c(0.5, 90.0, 90.0, 20.0, 20.0, 5.0, 5.0, 1.2, 1.2));
        this.cue(0, "aizen_step", 0.5);
        this.cut(5).clip("c_18_fall", 0.0, 5.0).pose(Script.Pose.KNEEL).cam(c(0.0, 176.0, 178.0, 3.0, 2.8, 0.3, 0.3, 0.86, 0.84));
        this.flip(3, 4);
        this.cut(28).clip("c_18_fall", 5.0, 20.0).pose(Script.Pose.HURT).cam(c(0.15, 158.0, 142.0, 13.0, 30.0, 3.5, 13.0, 1.25, 1.3).look(4.0));
        this.art(0, "mugetsu", 24.0, null, 40);

        for (int i = 0; i < 5; i++) {
            this.boom(2 + i * 4, 3.0 + 0.6 * (double)i, v((double)i * 3.6));
        }

        this.hit(12, 0.15);
        this.rumble(0, 2.4, 28);
        this.cue(0, "cine_rumble", 0.5);
        this.cue(0, "ichi_ultimate", 0.6);
        this.cut(14).v(v(9.0), v(13.0), L, 0.0).clip("c_18_fall", 20.0, 24.0).pose(Script.Pose.FLY).cam(c(1.0, 160.0, 150.0, 4.0, 3.4, 0.2, 0.2, 0.9, 0.84));
        this.ev(0, Script.Kind.DOME, 1.6, 16);
        this.ev(4, Script.Kind.SLASH, 6.0, 1);
        this.cue(4, "aizen_cut", 0.45);
        this.cut(38).v(v(13.0), v(13.0, -1.7, 0.0), OUT, 0.0).pose(Script.Pose.LIE).cam(c(1.0, 176.0, 150.0, 22.0, 28.0, 6.0, 12.0, 1.2, 1.15));
        this.burst(10.0, v(13.0));
        this.art(0, "cutway", 26.0, v(13.0, 0.8, 0.0), 38);
        this.cut(44).clip("c_18_spent", 0.0, 40.0).pose(Script.Pose.LIE).cam(c(0.0, 40.0, 16.0, 3.6, 2.3, 0.0, 0.0, 0.95, 0.8).look(1.0));
        this.art(0, "feathers", 6.0, v(-2.2), 44);
        this.art(16, "shatter", 1.4, v(-2.2, 1.2, 0.0), 28);
        this.cue(16, "v5_break", 0.8);
    }

    private void badge() {
        this.cut(24).clip("c_19_badge", 0.0, 24.0).pose(Script.Pose.STAND).cam(c(0.0, 34.0, 6.0, 2.8, 1.8, 0.1, 0.1, 0.88, 0.7).look(1.4));
        this.title();
        this.art(8, "orb", 0.45, null, 16);
        this.ev(16, Script.Kind.AURA, 1.2, 40);
        this.cue(0, "release_19", 1.0);
        Script.Pt[] ice = new Script.Pt[]{v(-2.0, 0.0, 4.5), v(3.5, 0.0, 3.5), v(-4.5)};

        for (int i = 0; i < 3; i++) {
            this.go(9, ice[i], IO, 0.25)
                .clip("c_19_glide", 0.0, 12.0)
                .pose(Script.Pose.STAND)
                .lines(0.5)
                .cam(c(0.2, (double)(170 - i * 60), (double)(140 - i * 60), 4.4, 4.0, -0.5, -0.2, 1.1, 1.05).look(1.0));
            this.art(0, "bringer", 1.8, this.now.actor.a(), 9);
            this.art(4, "bringer", 1.3, this.now.actor.b(), 9);
            this.cue(0, "ichi_dash", 1.0 + 0.12 * (double)i);
        }

        this.cut(7).clip("c_19_cast", 0.0, 7.0).pose(Script.Pose.STAND).cam(c(0.0, 160.0, 150.0, 3.0, 2.7, 0.2, 0.2, 0.92, 0.86));
        this.cut(25).clip("c_19_cast", 8.0, 16.0).pose(Script.Pose.HURT).cam(c(0.6, 60.0, 110.0, 7.0, 6.0, 2.6, 1.4, 1.1, 1.0));
        this.art(0, "bars", 1.0, null, 11);
        this.art(8, "bars", 1.3, null, 12);
        this.cue(0, "cyclone", 1.2);
        this.slam(10, 0.08, 1.0);
        this.slam(15, 0.08, 1.0);
        this.ev(10, Script.Kind.SLASH, 2.0, 2);
        this.ev(15, Script.Kind.SLASH, 2.0, 2);
        this.cue(10, "ichi_slash3", 1.0);
        this.go(7, v(-1.7), IN, 0.0).clip("c_11_spin", 0.0, 7.0).pose(Script.Pose.SLUMP).cam(c(0.4, 100.0, 90.0, 3.4, 2.8, 0.1, 0.1, 0.95, 0.88));
        this.art(0, "bringer", 2.2, v(-4.5), 10);
        this.cut(14)
            .v(v(0.0), v(7.0), OUT, 0.4)
            .clip("c_11_spin", 8.0, 16.0)
            .pose(Script.Pose.TUMBLE, 1.0)
            .cam(c(0.6, 76.0, 96.0, 5.0, 6.4, 0.2, 0.6, 1.05, 1.1));
        this.slam(0, 0.12, 1.5);
        this.cue(0, "impact_heavy", 0.9);
        this.cut(26).clip("c_19_cast", 5.0, 16.0).pose(Script.Pose.HURT).cam(c(1.0, 20.0, 130.0, 6.4, 5.0, 3.4, 0.6, 1.05, 0.95));

        for (int i = 0; i < 5; i++) {
            this.art(i * 5, "goldmoon", 1.5, null, 6);
        }

        this.cue(0, "cyclone", 0.9);

        for (int i = 0; i < 5; i++) {
            this.hit(3 + i * 5, 0.03);
            this.ev(3 + i * 5, Script.Kind.SLASH, 1.7, 2);
            this.cue(3 + i * 5, "ichi_slash1", 1.0 + 0.06 * (double)i);
        }

        this.go(14, v(6.4, 4.2, 0.0), OUT, 0.8).clip("c_19_press", 0.0, 6.0).pose(Script.Pose.SLUMP).cam(c(0.3, 50.0, 74.0, 6.0, 5.4, -0.8, 0.0, 1.1, 1.0));
        this.art(0, "bringer", 3.0, v(-1.7), 14);
        this.art(8, "wheelhold", 3.4, null, 42);
        this.cue(6, "v5_i_burst", 0.9);
        this.cut(30)
            .a(v(6.4, 4.2, 0.0), v(6.4, 3.2, 0.0), L, 0.0)
            .v(v(7.0), v(7.0, -2.0, 0.0), L, 0.0)
            .clip("c_19_press", 6.0, 30.0)
            .pose(Script.Pose.LIE)
            .drill()
            .cam(c(0.7, 90.0, 190.0, 6.4, 5.6, 1.4, 0.7, 1.1, 1.0));
        this.rumble(0, 1.5, 30);
        this.cue(0, "rip", 1.2);
        this.cue(8, "cine_rumble", 1.1);

        for (int i = 0; i < 6; i++) {
            this.hit(2 + i * 5, 0.025);
            this.ev(2 + i * 5, Script.Kind.SPARKS, 2.0);
            if (i % 2 == 0) {
                this.boom(2 + i * 5, 2.4 + (double)i * 0.3, v(7.0));
            }
        }

        this.cut(5).clip("c_19_press", 29.0, 30.0).cam(c(0.0, 160.0, 158.0, 2.4, 2.2, 0.0, 0.0, 0.8, 0.74).look(1.4));
        this.flip(0, 5);
        this.go(32, v(-2.0), OUT, 3.0).clip("c_land", 0.0, 12.0).pose(Script.Pose.LIE).cam(c(1.0, 110.0, 84.0, 15.0, 20.0, 3.4, 7.0, 1.15, 1.1));
        this.burst(7.0, v(7.0, -1.0, 0.0));
        this.cut(36).clip("c_19_return", 0.0, 28.0).pose(Script.Pose.LIE).cam(c(0.0, 30.0, 12.0, 3.6, 2.6, -0.5, 0.0, 0.95, 0.82).look(1.5));
        this.art(0, "wheelback", 1.2, null, 11);
        this.cue(9, "ichi_guard", 1.3);
    }

    private void stitch() {
        this.cut(24).clip("c_20_coil", 0.0, 22.0).pose(Script.Pose.STAND).cam(c(0.0, 40.0, 14.0, 3.4, 2.4, -0.7, -0.5, 0.95, 0.82).look(1.0));
        this.title();
        this.ev(0, Script.Kind.AURA, 1.4, 60);
        this.art(6, "reiatsu", 5.0, pt(0), 16);
        this.cue(0, "release_20", 1.0);
        this.cut(10).v(v(0.0), v(2.5), OUT, 0.4).clip("c_20_palm", 0.0, 2.0).pose(Script.Pose.STAND).cam(c(0.7, 40.0, 50.0, 6.0, 5.0, 0.4, 0.4, 1.05, 1.0));
        this.cut(9).clip("c_20_palm", 2.0, 6.0).pose(Script.Pose.STAND).lines(0.7).cam(c(0.4, 76.0, 88.0, 8.0, 6.4, 0.5, 0.5, 1.12, 1.05));
        this.art(0, "foeblast", 1.2, null, 9);
        this.cue(0, "ichi_cero", 1.1);
        this.cut(24).clip("c_20_palm", 6.0, 17.0).pose(Script.Pose.STAND).cam(c(0.0, 34.0, 10.0, 2.8, 2.0, 0.1, 0.2, 0.88, 0.72).look(1.4));
        this.art(0, "crush", 1.15, null, 24);
        this.art(0, "gale", -0.8, null, 20);
        this.ev(0, Script.Kind.SHOCK, 4.0, null, 2, null);
        this.rumble(0, 1.5, 22);
        this.cue(0, "ichi_guard", 0.6);
        this.cue(4, "cine_rumble", 1.1);
        this.cut(10).clip("c_20_palm", 18.0, 26.0).pose(Script.Pose.HURT).cam(c(0.0, 0.0, -14.0, 2.3, 3.2, 0.1, 0.1, 0.8, 0.92).look(1.45));
        this.flip(0, 4);
        this.art(0, "crushed", 1.6, null, 14);
        this.ev(0, Script.Kind.WHITE, 0.4);
        this.cue(0, "v5_break", 0.8);
        double[][] n = new double[][]{{0.4, 0.0, 3.0}, {4.6, 1.6, 3.0}, {5.0, 0.0, -2.6}};

        for (int i = 0; i < 3; i++) {
            this.go(7, v(n[i][0], n[i][1], n[i][2]), IO, 0.0)
                .clip("c_20_stitch", 0.0, 5.0)
                .pose(i % 2 == 0 ? Script.Pose.HURT : Script.Pose.SLUMP)
                .lines(0.8)
                .cam(
                    c(0.7, (double)(30 + i * 80), (double)(60 + i * 80), 6.4, 5.8, i % 2 == 0 ? -0.4 : 1.4, 0.6, 1.12, 1.04).roll(i % 2 == 0 ? 7.0 : -7.0, 0.0)
                );
            this.art(0, "bringer", 1.6, this.now.actor.a(), 9);
            this.slam(4, 0.05, 1.0);
            this.ev(4, Script.Kind.SLASH, 2.0, 1);
            this.cue(0, "ichi_dash", 0.95 + 0.08 * (double)i);
            this.cue(3, "ichi_slash2", 1.0 + 0.05 * (double)i);
        }

        this.go(16, v(0.9, 1.5, 0.0), OUT, 0.7)
            .v(v(2.5), v(2.5), L, 0.0)
            .clip("c_20_cut", 0.0, 8.0)
            .pose(Script.Pose.HURT)
            .cam(c(0.3, 40.0, 24.0, 4.4, 3.2, -1.0, -0.6, 1.0, 0.84).look(1.3));
        this.cue(0, "cine_riser", 1.1);
        this.ev(0, Script.Kind.AURA, 2.0, 30);
        this.go(3, v(1.1), IN, 0.0).clip("c_20_cut", 9.0, 11.0).pose(Script.Pose.HURT).lines(1.0).cam(c(0.6, 90.0, 90.0, 4.4, 4.0, 0.2, 0.2, 1.0, 0.94));
        this.cut(14).clip("c_20_cut", 11.0, 16.0).pose(Script.Pose.HURT).cam(c(0.6, 84.0, 70.0, 2.8, 2.5, 0.2, 0.3, 0.8, 0.74));
        this.flip(0, 6);
        this.slam(0, 0.3, 2.0);
        this.art(0, "brokensword", 1.0, null, 60);
        this.art(0, "blood", 2.4, null, 1);
        this.cue(0, "aizen_cut", 0.6);
        this.cue(0, "v5_clash", 0.7);
        this.cut(8).clip("c_20_cut", 16.0, 20.0).pose(Script.Pose.HURT).cam(c(1.0, 160.0, 156.0, 4.0, 3.6, 0.3, 0.3, 0.95, 0.9));
        this.cut(36)
            .v(v(2.5), v(13.0, 0.4, 0.0), OUT, 1.2)
            .clip("c_20_cut", 20.0, 26.0)
            .pose(Script.Pose.TUMBLE, 2.0)
            .cam(c(0.5, 50.0, 84.0, 15.0, 20.0, 3.0, 6.0, 1.22, 1.15));
        this.burst(6.0, v(5.0));
        this.art(0, "blackwall", 6.5, v(1.6), 24);
        this.art(0, "gale", 2.2, null, 26);

        for (int i = 1; i <= 5; i++) {
            this.ev(i * 2, Script.Kind.SHOCK, 5.0 + (double)i * 2.2, v(2.5 + (double)i * 2.6, 1.2, 0.0), 3, null);
            this.boom(i * 2, 3.6, v(2.5 + (double)i * 2.6));
        }

        this.go(36, v(-2.0), OUT, 0.0).clip("c_20_coil", 8.0, 0.0).pose(Script.Pose.LIE).cam(c(0.0, 200.0, 170.0, 3.8, 3.2, -0.2, 0.2, 0.95, 0.9).look(1.3));
    }

    private void crossed() {
        this.cut(22).clip("c_21_stance", 0.0, 24.0).pose(Script.Pose.STAND).cam(c(0.0, 30.0, 6.0, 3.4, 2.4, 0.1, 0.1, 0.95, 0.8).look(1.35));
        this.title();
        this.ev(6, Script.Kind.AURA, 1.2, 40);
        this.ev(6, Script.Kind.SPARKS, 1.0);
        this.cue(0, "release_21", 1.0);
        this.cut(9)
            .v(v(0.0), pt(0, 1.3, 0.0, 0.0), IN, 0.0)
            .clip("c_21_stance", 24.0, 24.0)
            .pose(Script.Pose.STAND)
            .cam(c(0.4, 150.0, 140.0, 3.4, 3.0, 0.3, 0.3, 0.95, 0.9));
        this.cut(13)
            .v(pt(0, 1.3, 0.0, 0.0), pt(0, 1.4, 0.0, 0.5), OUT, 0.0)
            .clip("c_21_parry", 1.0, 14.0)
            .pose(Script.Pose.HURT)
            .cam(c(0.5, 74.0, 52.0, 2.6, 2.3, 0.2, 0.3, 0.86, 0.8));
        this.ev(3, Script.Kind.SPARKS, 2.2);
        this.ev(3, Script.Kind.SHOCK, 2.0, null, 2, null);
        this.rumble(3, 0.8, 6);
        this.cue(3, "v5_clash", 1.2);
        this.cut(6).clip("c_21_shear", 1.0, 6.0).cam(c(0.5, 170.0, 166.0, 2.8, 2.6, 0.2, 0.2, 0.88, 0.84));
        this.cut(9)
            .v(pt(0, 1.4, 0.0, 0.5), v(0.0), OUT, 0.0)
            .clip("c_21_shear", 7.0, 14.0)
            .pose(Script.Pose.HURT)
            .cam(c(0.5, 100.0, 110.0, 3.0, 3.6, 0.2, 0.3, 0.9, 0.95).roll(8.0, 0.0));
        this.slam(0, 0.12, 1.4);
        this.flip(0, 3);
        this.ev(0, Script.Kind.SLASH, 2.4, 2);
        this.cue(0, "ichi_cross", 1.0);
        double[][] n = new double[][]{
            {-1.9, 0.0, 0.0}, {0.4, 0.0, 2.1}, {2.1, 0.0, -0.4}, {-0.2, 0.0, -2.1}, {-2.0, 0.0, 0.6}, {1.2, 0.0, 1.8}, {0.0, 0.0, -2.0}
        };
        this.go(4, v(n[0][0], 0.0, 0.0), IN, 0.0).clip("c_21_dancea", 0.0, 2.0).cam(c(0.5, 120.0, 116.0, 3.4, 3.2, 0.2, 0.2, 1.0, 0.98));

        for (int i = 1; i < n.length; i++) {
            this.go(7, v(n[i][0], 0.0, n[i][2]), IO, 0.0)
                .clip(i % 2 == 0 ? "c_21_dancea" : "c_21_danceb", 0.0, 8.0)
                .pose(Script.Pose.HURT)
                .lines(0.4)
                .cam(c(0.6, (double)(80 + i * 46), (double)(104 + i * 46), 4.2, 3.8, 0.1 + 0.2 * (double)(i % 3), 0.3, 1.02, 0.96));
            this.hit(3, 0.03);
            this.hit(5, 0.02);
            this.ev(3, Script.Kind.SLASH, 1.8, 1);
            this.ev(5, Script.Kind.SLASH, 1.1, 1);
            this.rumble(3, 0.6, 4);
            this.cue(2, "ichi_slash" + (i % 4 + 1), 1.0);
            this.cue(5, "aizen_flash", 1.2);
        }

        this.go(5, v(-1.6), IN, 0.0).clip("c_uppercut", 1.0, 6.0).pose(Script.Pose.SLUMP).cam(c(0.5, 104.0, 98.0, 3.0, 2.7, -0.3, -0.3, 0.92, 0.88));
        this.cut(16)
            .v(v(0.0), v(9.0, 2.6, 0.0), OUT, 1.8)
            .clip("c_uppercut", 7.0, 14.0)
            .pose(Script.Pose.TUMBLE, 1.2)
            .cam(c(0.7, 60.0, 80.0, 6.0, 7.4, 0.0, 0.6, 1.1, 1.12));
        this.slam(0, 0.08, 1.3);
        this.cue(0, "ichi_slash4", 0.9);
        this.cut(28).clip("c_21_cross", 0.0, 27.0).pose(Script.Pose.HURT).cam(c(0.0, 20.0, 0.0, 3.8, 2.3, -0.3, 0.2, 1.0, 0.76).look(1.55));
        this.ev(0, Script.Kind.AURA, 2.0, 34);
        this.art(6, "twins", 0.55, null, 22);
        this.rumble(6, 0.8, 22);
        this.cue(0, "cine_riser", 0.95);
        this.cue(18, "v6_i_cross", 1.0);
        this.cut(13).clip("c_21_cross", 29.0, 36.0).pose(Script.Pose.HURT).lines(0.6).cam(c(0.4, 150.0, 160.0, 7.0, 8.4, 1.4, 2.0, 1.15, 1.2));
        this.ev(0, Script.Kind.WAVE, 8.5, v(9.0, 2.0, 0.0), 12, null);
        this.ev(0, Script.Kind.WHITE, 0.5);
        this.rumble(0, 1.7, 12);
        this.cue(0, "ichi_ultimate", 1.0);
        this.cut(6).pose(Script.Pose.HURT).cam(c(1.0, 170.0, 168.0, 3.0, 2.7, 0.1, 0.1, 0.82, 0.78));
        this.flip(0, 6);
        this.hit(0, 0.08);
        this.cut(36)
            .v(v(9.0, 2.6, 0.0), v(9.0, -1.2, 0.0), IN, 0.0)
            .clip("c_21_cross", 38.0, 40.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.9, 176.0, 164.0, 15.0, 20.0, 7.0, 13.0, 1.12, 1.05));
        this.burst(8.0, v(9.0, 1.0, 0.0));
        this.art(1, "xscar", 18.0, v(9.0, 0.5, 0.0), 36);
        this.cut(34).clip("c_21_stance", 12.0, 0.0).pose(Script.Pose.LIE).turn(-150.0).cam(c(0.0, 10.0, -16.0, 2.6, 3.8, 0.0, 0.2, 0.86, 0.96).look(1.35));
    }

    private void horn() {
        this.cut(16).clip("c_22_wake", 0.0, 15.0).pose(Script.Pose.STAND).cam(c(0.0, 30.0, 14.0, 2.4, 1.4, 0.2, 0.2, 0.84, 0.66).look(1.55));
        this.title();
        this.art(0, "mask", 1.0, null, 20);
        this.ev(0, Script.Kind.DOME, 1.1, 40);
        this.cue(0, "ichi_hollow", 0.8);
        this.cut(18).clip("c_22_wake", 16.0, 28.0).pose(Script.Pose.STAND).cam(c(0.0, -20.0, -52.0, 2.8, 4.8, -0.6, 0.0, 1.05, 1.1).look(1.4));
        this.boom(0, 2.8, pt(0));
        this.ev(0, Script.Kind.AURA, 2.0, 50);
        this.rumble(0, 1.6, 16);
        this.cue(0, "release_22", 1.0);
        this.cut(4)
            .a(pt(0), v(-1.5), SNAP, 0.0)
            .clip("c_22_impale", 0.0, 4.0)
            .pose(Script.Pose.HURT)
            .lines(1.0)
            .cam(c(0.5, 90.0, 90.0, 5.4, 4.2, 0.2, 0.2, 1.1, 1.0));
        this.cue(0, "ichi_lunge", 0.8);
        this.cut(9).clip("c_22_impale", 4.0, 10.0).pose(Script.Pose.HURT).cam(c(0.7, 60.0, 50.0, 2.3, 2.0, 0.2, 0.2, 0.78, 0.72));
        this.slam(0, 0.14, 1.6);
        this.flip(0, 4);
        this.art(0, "blood", 3.0, null, 1);
        this.cue(0, "aizen_pierce", 0.7);
        double[] f = new double[]{-1.5, 4.5, 10.5};

        for (int i = 0; i < 2; i++) {
            this.cut(12)
                .a(v(f[i]), v(f[i + 1]), L, 0.0)
                .v(v(f[i] + 1.5, 0.35, 0.0), v(f[i + 1] + 1.5, 0.35, 0.0), L, 0.0)
                .clip("c_22_carry", 0.0, 24.0)
                .pose(Script.Pose.HURT)
                .drill()
                .lines(1.0)
                .cam(c(0.6, i == 0 ? 130.0 : 20.0, i == 0 ? 70.0 : -20.0, 4.6, 5.0, -0.2, 0.3, 1.2, 1.25));
            this.hit(3, 0.03);
            this.hit(8, 0.03);
            this.art(3, "blood", 1.0, null, 1);
            this.rumble(0, 1.1, 12);
            this.cue(0, "cine_rumble", 1.0 + 0.1 * (double)i);
        }

        this.art(0, "grind", 1.4, null, 12);
        this.cut(12)
            .v(v(12.0, 0.35, 0.0), v(11.9, 1.7, 0.0), OUT, 0.0)
            .clip("c_22_hoist", 0.0, 12.0)
            .pose(Script.Pose.HELD)
            .cam(c(0.5, 80.0, 60.0, 4.0, 3.4, -0.6, -0.6, 1.0, 0.92).look(1.5));
        this.cue(0, "ichi_smash", 0.8);
        this.cut(32).clip("c_22_hoist", 12.0, 40.0).pose(Script.Pose.HELD).cam(c(0.4, 200.0, 128.0, 4.4, 2.8, -0.7, -0.2, 1.05, 0.8).look(1.7));
        this.art(0, "orbin", 1.8, null, 34);
        this.art(0, "storm", 5.0, v(11.0), 70);
        this.ev(0, Script.Kind.DOME, 1.4, 66);
        this.rumble(4, 1.3, 28);
        this.cue(0, "v5_i_rey", 0.9);
        this.cue(0, "cine_riser", 0.7);

        for (int i = 0; i < 4; i++) {
            this.hit(6 + i * 7, 0.02);
        }

        this.cut(5).clip("c_22_hoist", 39.0, 40.0).cam(c(0.0, 10.0, 8.0, 1.7, 1.5, 0.1, 0.1, 0.68, 0.62).look(1.6));
        this.flip(0, 5);
        this.cut(28)
            .v(v(11.9, 1.7, 0.0), w(9.0, 1.2), OUT, 0.0)
            .clip("c_cannon", 26.0, 31.0)
            .pose(Script.Pose.FLY)
            .drill()
            .lines(0.6)
            .cam(c(0.5, 64.0, 100.0, 16.0, 21.0, 2.4, 4.4, 1.25, 1.3));
        this.ev(0, Script.Kind.WHITE, 0.9);
        this.ev(0, Script.Kind.BEAM, 2.7, w(11.0, 1.0), 30, null);
        this.art(0, "cutway", 24.0, v(11.0, 1.6, 0.0), 28);
        this.rumble(0, 2.2, 28);
        this.cue(0, "ichi_cero", 0.75);
        this.cue(0, "cine_boom", 0.7);

        for (int i = 0; i < 4; i++) {
            this.hit(3 + i * 6, 0.03);
            this.ev(3 + i * 6, Script.Kind.BOOM, 3.4, v((double)(13 + i * 4)), 2, null);
        }

        this.cut(34).v(w(9.0, 1.2), w(10.0, -1.4), IN, 0.0).pose(Script.Pose.LIE).cam(c(1.0, 170.0, 140.0, 20.0, 26.0, 5.0, 10.0, 1.2, 1.12));
        this.burst(8.5, w(10.0));
        this.cut(36).clip("c_22_wake", 26.0, 28.0).pose(Script.Pose.LIE).cam(c(0.0, 190.0, 164.0, 3.6, 3.0, -0.2, 0.3, 0.95, 0.86).look(1.4));
    }

    private void fate() {
        this.cut(24).clip("c_23_stance", 0.0, 26.0).pose(Script.Pose.STAND).cam(c(0.0, 164.0, 210.0, 3.8, 2.6, 0.2, 0.2, 0.95, 0.84).look(1.4));
        this.title();
        this.ev(0, Script.Kind.AURA, 1.4, 60);
        this.cue(0, "release_23", 1.0);
        this.cut(26).clip("c_23_fuse", 0.0, 17.0).pose(Script.Pose.STAND).cam(c(0.0, 26.0, 4.0, 3.0, 2.2, 0.0, 0.2, 0.92, 0.78).look(1.5));
        this.art(0, "fuse", 1.0, null, 20);
        this.art(18, "reiatsu", 5.0, pt(0), 14);
        this.cue(0, "cine_riser", 0.8);
        this.cue(16, "v5_clash", 1.4);
        this.cut(10).clip("c_23_fuse", 17.0, 25.0).pose(Script.Pose.STAND).cam(c(0.0, 150.0, 160.0, 5.0, 6.4, -0.6, 0.2, 1.1, 1.18).look(1.8));
        this.ev(0, Script.Kind.PILLAR, 1.6, pt(0), 26, null);
        this.cut(18)
            .v(v(0.0), v(9.0, 1.0, 0.0), OUT, 0.0)
            .clip("c_23_fuse", 26.0, 34.0)
            .pose(Script.Pose.FLY)
            .lines(0.8)
            .cam(c(0.5, 60.0, 88.0, 13.0, 16.0, 2.0, 3.6, 1.22, 1.2));
        this.art(0, "bigmoon", 7.5, v(13.0, 1.2, 0.0), 11);
        this.art(0, "gouge", 1.8, pt(0, 1.5, 0.0, 0.0), 15);
        this.ev(0, Script.Kind.WHITE, 0.6);
        this.slam(2, 0.2, 2.0);
        this.flip(1, 4);
        this.rumble(0, 2.0, 18);
        this.cue(0, "ichi_ultimate", 0.7);
        this.cue(1, "cine_boom", 0.8);
        this.boom(12, 4.5, v(13.0));
        this.cut(18)
            .v(v(9.0, 1.0, 0.0), v(8.0), IN, 0.0)
            .clip("c_23_stance", 10.0, 20.0)
            .pose(Script.Pose.KNEEL)
            .cam(c(1.0, 150.0, 120.0, 5.0, 4.0, 0.4, 0.6, 1.0, 0.92));
        this.go(10, v(6.6, 0.0, 1.2), SNAP, 0.0)
            .v(v(8.0), v(8.0, 0.0, 1.2), OUT, 0.0)
            .clip("c_23_break", 0.0, 5.0)
            .pose(Script.Pose.STAND)
            .lines(0.8)
            .cam(c(0.5, 88.0, 86.0, 4.2, 3.0, 0.2, 0.2, 1.0, 0.92));
        this.cue(0, "ichi_dash", 0.8);
        this.cut(34).clip("c_23_break", 5.0, 33.0).pose(Script.Pose.HURT).cam(c(0.5, 84.0, 200.0, 2.8, 2.6, 0.3, 0.5, 0.84, 0.78).look(1.35));
        this.art(0, "shatter", 1.7, v(7.5, 1.4, 1.2), 90);
        this.ev(0, Script.Kind.WHITE, 0.5);
        this.ev(0, Script.Kind.DOME, 1.4, 90);
        this.flip(0, 3);
        this.hit(0, 0.05);
        this.cue(0, "v5_break", 0.7);
        this.cue(8, "cine_riser", 0.7);
        this.art(12, "whiteshell", 1.0, null, 30);
        this.cue(16, "v5_i_true", 1.0);
        this.cut(7).clip("c_23_break", 34.0, 40.0).pose(Script.Pose.HURT).cam(c(0.0, 30.0, 24.0, 2.0, 1.7, 0.1, 0.1, 0.74, 0.68).look(1.5));
        this.art(0, "orb", 0.5, null, 7);
        this.cut(5)
            .a(v(6.6, 0.0, 1.2), v(12.5, 0.0, -0.6), SNAP, 0.0)
            .clip("c_23_true", 0.0, 4.0)
            .pose(Script.Pose.HURT)
            .lines(1.0)
            .cam(c(0.5, 94.0, 92.0, 8.0, 8.0, 0.6, 0.6, 1.1, 1.08));
        this.art(2, "cutup", 14.0, v(8.0, 1.4, 1.2), 44);
        this.cue(2, "aizen_unsheathe", 0.6);
        this.cut(30).clip("c_23_true", 5.0, 26.0).away().pose(Script.Pose.HURT).cam(c(0.2, 10.0, -6.0, 3.2, 4.4, 0.2, 0.5, 0.86, 1.0).look(1.3));
        this.art(4, "glass", 9.0, v(9.0, 2.6, 1.2), 34);
        this.slam(4, 0.25, 1.6);
        this.cue(4, "v5_break", 0.6);
        this.cue(14, "mirror_shift", 0.6);
        this.cue(22, "mirror_shift", 0.8);
        this.cut(5).cam(c(1.0, 176.0, 174.0, 3.0, 2.8, 0.2, 0.2, 0.8, 0.76));
        this.flip(0, 5);
        this.cut(36).v(v(8.0, 0.0, 1.2), v(8.0, -1.6, 1.2), OUT, 0.0).pose(Script.Pose.LIE).cam(c(1.0, 60.0, 26.0, 16.0, 23.0, 4.0, 9.0, 1.18, 1.1));
        this.burst(8.5, v(8.0, 0.0, 1.2));
        this.art(0, "shatter", 6.0, v(8.0, 3.0, 1.2), 40);
        this.cut(34).clip("c_23_stance", 10.0, 26.0).pose(Script.Pose.LIE).away().cam(c(0.0, 0.0, 24.0, 2.7, 3.6, 0.0, 0.2, 0.86, 0.95).look(1.4));
    }

    private void blackSun() {
        this.cut(34).clip("c_24_summon", 0.0, 34.0).pose(Script.Pose.STAND).cam(c(0.0, 160.0, 176.0, 4.0, 5.2, -1.6, -2.4, 1.15, 1.25).look(2.9));
        this.title();
        this.ev(0, Script.Kind.DOME, 1.35, 290);
        this.art(6, "eclipse", 3.4, v(16.0, 20.0, 0.0), 190);
        this.ev(0, Script.Kind.AURA, 1.8, 50);
        this.rumble(6, 0.8, 26);
        this.cue(0, "release_24", 1.0);
        this.cue(6, "aizen_field", 0.5);
        this.go(20, v(-2.4), L, 0.0).clip("c_walk", 0.0, 20.0).pose(Script.Pose.STAND).cam(c(0.0, 40.0, 14.0, 3.0, 2.4, -0.9, -0.6, 0.95, 0.84).look(0.9));
        this.art(0, "prints", 1.0, null, 20);
        this.cue(4, "aizen_step", 0.6);
        this.cue(14, "aizen_step", 0.6);
        double[][] n = new double[][]{{1.8, 1.6}, {-1.4, 2.0}, {0.4, -2.2}};

        for (int i = 0; i < 3; i++) {
            this.cut(i == 0 ? 6 : 5)
                .a(this.now.actor.b(), v(n[i][0], 0.0, n[i][1]), SNAP, 0.0)
                .clip("c_24_cross", i % 2 == 0 ? 0.0 : 9.0, i % 2 == 0 ? 7.0 : 16.0)
                .pose(Script.Pose.HURT)
                .lines(1.0)
                .cam(c(0.6, (double)(90 + i * 70), (double)(80 + i * 70), 5.0, 4.4, 0.3, 0.3, 1.08, 1.0));
            this.ev(3, Script.Kind.SLASH, 2.6, 1);
            this.slam(3, 0.03, 1.0);
            this.cue(0, "ichi_dash", 0.8 + 0.1 * (double)i);
            this.cue(3, "ichi_slash" + (i + 1), 0.8);
        }

        this.go(24, v(-4.0), OUT, 0.0).clip("c_24_cross", 14.0, 18.0).away().pose(Script.Pose.HURT).cam(c(0.9, 30.0, 120.0, 7.4, 6.0, 2.4, 1.2, 1.12, 1.0));

        for (int i = 0; i < 4; i++) {
            this.art(i * 5, "clones", 7.0, v(0.0), 9);
            this.slam(3 + i * 5, 0.035, 1.2);
            this.ev(3 + i * 5, Script.Kind.SLASH, 2.8, 4);
            this.cue(2 + i * 5, "ichi_slash" + (4 - i), 0.7);
        }

        this.cut(9).clip("c_24_pull", 0.0, 8.0).turn(0.0).pose(Script.Pose.SLUMP).cam(c(0.0, 160.0, 150.0, 3.4, 3.0, 0.3, 0.3, 0.95, 0.88).look(1.5));
        this.cut(24)
            .v(v(0.0), v(0.0, 2.6, 0.0), OUT, 0.0)
            .clip("c_24_pull", 9.0, 18.0)
            .pose(Script.Pose.HELD)
            .cam(c(0.7, 60.0, 96.0, 6.4, 5.4, -0.8, -1.2, 1.12, 1.0));
        this.art(0, "bloodchains", 0.13, null, 92);
        this.slam(4, 0.05, 1.2);
        this.flip(4, 4);
        this.cue(0, "aizen_binding", 0.6);
        this.cue(3, "hook", 0.6);
        this.cue(6, "v5_i_last", 1.0);
        this.cut(18).clip("c_24_pull", 18.0, 30.0).pose(Script.Pose.HELD).cam(c(1.0, 176.0, 160.0, 3.4, 3.0, 0.2, 0.2, 0.9, 0.84));
        this.rumble(4, 0.9, 12);
        this.cue(4, "motor", 0.4);
        this.hit(10, 0.04);
        this.cut(28).clip("c_24_moon", 0.0, 12.0).pose(Script.Pose.HELD).cam(c(0.0, 30.0, 6.0, 4.4, 2.6, -0.4, 0.1, 1.05, 0.8).look(1.4));
        this.ev(0, Script.Kind.AURA, 2.2, 36);
        this.art(0, "clonesin", 9.0, null, 24);
        this.cue(0, "cine_riser", 0.6);
        this.rumble(6, 0.8, 22);
        this.cut(14).clip("c_24_moon", 13.0, 18.0).pose(Script.Pose.HELD).lines(0.8).cam(c(0.4, 60.0, 84.0, 12.0, 15.0, 0.8, 2.4, 1.2, 1.25));
        this.art(0, "bigmoon", 7.5, v(1.0, 2.6, 0.0), 6);
        this.ev(0, Script.Kind.WHITE, 0.6);
        this.rumble(0, 2.0, 14);
        this.cue(0, "ichi_ultimate", 0.6);
        this.cue(0, "cine_boom", 0.6);
        this.hit(5, 0.08);
        this.cut(6).pose(Script.Pose.HURT).cam(c(1.0, 170.0, 168.0, 3.0, 2.7, 0.1, 0.1, 0.82, 0.78));
        this.flip(0, 6);
        this.cut(44)
            .v(v(0.0, 2.6, 0.0), v(0.0, -1.4, 0.0), IN, 0.0)
            .clip("c_24_moon", 18.0, 30.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.9, 160.0, 176.0, 20.0, 27.0, 3.0, 6.0, 1.25, 1.18).look(4.0));
        this.burst(9.0, v(0.0));
        this.art(2, "hang", 7.5, v(6.0, 6.0, 0.0), 84);

        for (int i = 0; i < 6; i++) {
            this.ev(3 + i, Script.Kind.PILLAR, 0.8, v(9.0 * Math.cos((double)i * 1.047), 0.0, 9.0 * Math.sin((double)i * 1.047)), 26, null);
        }

        this.cut(40).clip("c_24_summon", 6.0, 0.0).pose(Script.Pose.LIE).cam(c(0.0, 200.0, 176.0, 4.4, 5.0, -1.0, -1.4, 1.05, 1.1).look(2.2));
    }

    private static Script.Pt pane(int i, int n, double d, double u) {
        double a = (double)i * Math.PI * 2.0 / (double)n;
        return v(Math.cos(a) * d, u, Math.sin(a) * d);
    }

    private void cage() {
        this.cut(26).clip("c_31_open", 0.0, 26.0).pose(Script.Pose.STAND).cam(c(0.5, 160.0, 130.0, 9.0, 11.0, 3.4, 5.0, 1.1, 1.1));
        this.title();
        this.art(4, "mirrors", 8.0, v(0.0), 171);
        this.cue(0, "mirror_shift", 0.8);
        this.cue(10, "mirror_shift", 1.0);
        this.cut(22)
            .a(pt(0), v(-6.0), IO, 0.0)
            .clip("c_walk", 0.0, 20.0)
            .pose(Script.Pose.STAND)
            .cam(c(1.0, 20.0, 60.0, 3.4, 3.0, 0.3, 0.3, 1.0, 0.95).look(1.4));
        this.ev(20, Script.Kind.WHITE, 0.2);
        this.art(6, "images", 8.0, v(0.0), 30);
        this.cue(18, "mirror_shift", 1.4);
        int[] at = new int[]{4, 0, 3, 6, 2, 5, 1, 4};

        for (int i = 0; i < 7; i++) {
            this.cut(8)
                .a(pane(at[i], 8, 6.0, 1.4 + (double)(i % 3) * 0.5), pane(at[i + 1], 8, 6.0, 1.4 + (double)((i + 1) % 3) * 0.5), IO, 0.0)
                .clip("c_31_pierce", 0.0, 8.0)
                .pose(i % 2 == 0 ? Script.Pose.HURT : Script.Pose.SLUMP)
                .lines(0.7)
                .cam(c(0.8, (double)(30 + i * 67), (double)(50 + i * 67), 4.8, 4.4, 0.3 + 0.5 * (double)(i % 2), 0.4, 1.1, 1.04));
            this.ev(0, Script.Kind.SHOCK, 1.8, this.now.actor.a(), 2, null);
            this.slam(4, 0.035, 0.9);
            this.ev(4, Script.Kind.SLASH, 1.8, 1);
            this.cue(0, "mirror_shift", 1.1 + 0.05 * (double)i);
            this.cue(3, "aizen_thrust", 1.1);
        }

        this.cut(11).a(v(-9.5)).clip("c_31_snap", 0.0, 10.0).pose(Script.Pose.HELD).cam(c(0.0, 40.0, 16.0, 2.8, 2.2, 0.1, 0.2, 0.9, 0.78).look(1.45));

        for (int r = 0; r < 2; r++) {
            this.cut(18)
                .clip("c_31_snap", 10.0, 12.0)
                .pose(Script.Pose.HELD)
                .v(v(0.0), v(0.0, 0.8, 0.0), OUT, 0.0)
                .cam(
                    c(
                        1.0,
                        (double)(30 + r * 90),
                        (double)(80 + r * 90),
                        r == 0 ? 8.0 : 4.8,
                        r == 0 ? 7.0 : 4.0,
                        r == 0 ? 5.0 : 0.4,
                        r == 0 ? 3.0 : 0.3,
                        1.1,
                        1.0
                    )
                );
            if (r > 0) {
                this.now.v(v(0.0, 0.8, 0.0));
            }

            for (int i = 0; i < 6; i++) {
                this.ev(i * 3, Script.Kind.RODS, (double)(i + r * 6), v(0.0, 1.7, 0.0), 38 - r * 18 - i * 3, null);
                this.hit(i * 3, 0.018);
                this.cue(i * 3, "aizen_ray", 1.1 + 0.06 * (double)i);
            }

            this.rumble(0, 0.8, 18);
        }

        this.cut(14).clip("c_31_snap", 12.0, 14.0).pose(Script.Pose.HURT).cam(c(0.0, 8.0, 4.0, 1.9, 1.5, 0.1, 0.1, 0.72, 0.64).look(1.55));
        this.cue(8, "hook", 1.8);
        this.flip(9, 5);
        this.cut(34)
            .v(v(0.0, 0.8, 0.0), v(0.0, -1.2, 0.0), IN, 0.0)
            .clip("c_31_snap", 14.0, 24.0)
            .pose(Script.Pose.LIE)
            .cam(c(1.0, 120.0, 80.0, 14.0, 19.0, 3.0, 7.0, 1.15, 1.1));

        for (int i = 0; i < 8; i++) {
            this.art(0, "shatter", 1.7, pane(i, 8, 5.4, 2.6), 40);
        }

        this.burst(6.5, v(0.0));
        this.cue(0, "v5_break", 0.6);
        this.cue(3, "v5_break", 0.9);
        this.cut(34).clip("c_31_open", 10.0, 0.0).pose(Script.Pose.LIE).turn(160.0).cam(c(0.0, 4.0, 26.0, 2.8, 3.8, 0.0, 0.2, 0.86, 0.96).look(1.45));
    }

    private void hall() {
        this.cut(26).clip("c_32_veil", 0.0, 26.0).pose(Script.Pose.STAND).cam(c(0.0, 30.0, 10.0, 3.4, 2.4, 0.1, 0.2, 0.95, 0.8).look(1.45));
        this.title();
        this.ev(0, Script.Kind.AURA, 1.0, 40);
        this.cue(0, "mirror_shift", 0.6);
        this.cut(18).a(pt(0)).clip("c_32_veil", 26.0, 30.0).pose(Script.Pose.STAND).cam(c(1.0, 160.0, 176.0, 9.0, 7.0, 4.4, 2.2, 1.15, 1.1));
        this.art(0, "corridor", 15.0, v(0.0), 172);
        this.ev(0, Script.Kind.DOME, 1.1, 165);
        this.cue(2, "mirror_shift", 0.8);
        this.cue(8, "mirror_shift", 1.0);
        int[] len = new int[]{19, 15, 12, 10, 8, 8};

        for (int i = 0; i < 6; i++) {
            double s = i % 2 == 0 ? 2.0 : -2.0;
            this.cut(len[i])
                .a(v((double)(4 + i % 3 * 3), 0.0, s))
                .v(v(-3.0, 0.6, 0.0), v(15.0, 0.6, 0.0), L, 0.4)
                .clip("c_32_side", 0.0, 9.0)
                .pose(Script.Pose.TUMBLE, 1.2)
                .lines(0.4 + 0.1 * (double)i)
                .cam(
                    i % 3 == 1
                        ? c(1.0, 2.0, 4.0, 5.0, 4.6, 0.4, 0.4, 1.15, 1.2)
                        : (i % 3 == 2 ? c(0.4, 90.0, 90.0, 3.0, 2.8, 0.2, 0.2, 1.1, 1.1) : c(1.0, 176.0, 178.0, 4.6, 5.4, 0.4, 0.3, 1.15, 1.2))
                );
            this.ev(0, Script.Kind.SHOCK, 2.4, v(-3.0, 1.4, 0.0), 2, null);
            this.ev(0, Script.Kind.WHITE, 0.12);
            int mid = len[i] / 2;
            this.art(1, "images", 6.0, v(6.0), len[i]);
            this.hit(mid, 0.04);
            this.ev(mid, Script.Kind.SLASH, 2.2, 2);
            this.rumble(mid, 0.6, 4);
            this.cue(0, "mirror_shift", 0.9 + 0.12 * (double)i);
            this.cue(mid, "aizen_flash", 1.0 + 0.08 * (double)i);
        }

        this.cut(8)
            .a(v(13.2))
            .v(v(-3.0, 0.6, 0.0), v(12.1, 0.4, 0.0), L, 0.0)
            .clip("c_32_seize", 0.0, 1.0)
            .pose(Script.Pose.FLY)
            .lines(1.0)
            .cam(c(1.0, 30.0, 24.0, 4.6, 3.4, 0.3, 0.3, 1.2, 1.0).await());
        this.cut(19).clip("c_32_seize", 1.0, 18.0).pose(Script.Pose.HELD).cam(c(0.5, 70.0, 44.0, 2.4, 1.9, 0.3, 0.3, 0.84, 0.72).look(1.55));
        this.slam(0, 0.06, 1.1);
        this.cue(0, "aizen_pull", 0.8);
        this.cue(6, "cine_riser", 1.1);
        this.cut(16).clip("c_32_seize", 19.0, 26.0).pose(Script.Pose.HURT).cam(c(0.6, 100.0, 90.0, 2.6, 2.3, 0.1, 0.1, 0.86, 0.76));
        this.slam(1, 0.12, 1.4);
        this.art(1, "blood", 2.0, null, 1);
        this.cue(1, "aizen_pierce", 0.8);
        this.flip(11, 5);
        this.go(34, v(16.0), OUT, 0.0)
            .v(v(12.1, 0.4, 0.0), v(11.0, -1.2, 0.0), OUT, 0.0)
            .clip("c_32_seize", 26.0, 26.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.9, 60.0, 96.0, 15.0, 20.0, 3.4, 7.0, 1.15, 1.1));

        for (int i = 0; i < 5; i++) {
            for (int s = -1; s <= 1; s += 2) {
                this.art(i, "shatter", 1.6, v((double)i * 3.4, 2.4, (double)s * 1.8), 40);
            }
        }

        this.burst(6.8, v(11.0));
        this.cue(0, "v5_break", 0.7);
        this.cut(34).clip("c_32_veil", 12.0, 30.0).pose(Script.Pose.LIE).cam(c(0.0, 200.0, 176.0, 3.4, 2.6, 0.1, 0.2, 0.9, 0.8).look(1.45));
        this.art(24, "shatter", 0.8, v(16.0, 1.2, 0.0), 16);
    }

    private void crownfall() {
        this.cut(28).clip("c_33_decree", 0.0, 28.0).pose(Script.Pose.STAND).cam(c(0.0, 24.0, -14.0, 4.6, 5.6, -1.5, -1.6, 1.1, 1.18).look(2.0));
        this.title();
        this.art(6, "crown", 5.2, v(0.0, 14.0, 0.0), 130);
        this.ev(0, Script.Kind.PILLAR, 0.9, pt(0), 26, null);
        this.ev(0, Script.Kind.DOME, 1.0, 180);
        this.cue(0, "aizen_seal", 0.6);
        this.cue(8, "cine_riser", 0.6);
        this.cut(8)
            .clip("c_33_brace", 0.0, 8.0)
            .v(v(0.0), pt(0, 1.2, 0.0, 0.0), IN, 0.0)
            .pose(Script.Pose.STAND)
            .cam(c(0.5, 90.0, 86.0, 5.0, 4.0, 0.2, 0.2, 1.05, 0.95));
        this.cut(16)
            .clip("c_33_brace", 8.0, 20.0)
            .v(pt(0, 1.2, 0.0, 0.0), v(4.5), OUT, 1.0)
            .pose(Script.Pose.TUMBLE, 1.0)
            .cam(c(0.2, 70.0, 60.0, 3.4, 4.0, 0.1, 0.3, 0.92, 1.0));
        this.ev(0, Script.Kind.SHOCK, 4.0, null, 2, null);
        this.slam(0, 0.06, 1.3);
        this.cue(0, "ichi_deflect", 0.7);
        this.cut(6)
            .clip("c_33_decree", 8.0, 12.0)
            .v(v(4.5), v(4.0), OUT, 0.0)
            .pose(Script.Pose.KNEEL)
            .cam(c(0.0, 12.0, 8.0, 2.2, 1.9, 0.0, 0.0, 0.8, 0.74).look(1.5));

        for (int i = 0; i < 2; i++) {
            this.cut(17)
                .clip("c_33_decree", 14.0, 28.0)
                .pose(Script.Pose.KNEEL)
                .cam(
                    c(
                        1.0,
                        (double)(40 + i * 100),
                        (double)(70 + i * 100),
                        (double)(8 - i * 3),
                        (double)(7 - i * 3),
                        3.0 - (double)i * 2.6,
                        2.0 - (double)i * 1.6,
                        1.12,
                        1.0
                    )
                );
            if (i == 0) {
                this.art(0, "spears", 6.0, v(4.0), 96);
            }

            for (int j = 0; j < 3; j++) {
                this.slam(3 + j * 5, 0.035, 1.2);
                this.ev(
                    3 + j * 5, Script.Kind.BOOM, 2.4, v(4.0 + Math.cos((double)(i * 3 + j * 2)) * 1.6, 0.0, Math.sin((double)(i * 3 + j * 2)) * 1.6), 1, null
                );
                this.cue(3 + j * 5, "aizen_pierce", 0.6 + 0.05 * (double)(i * 3 + j));
            }
        }

        this.cut(16)
            .clip("c_33_verdict", 0.0, 13.0)
            .v(v(4.0), v(0.0), IO, 0.0)
            .pose(Script.Pose.KNEEL)
            .cam(c(0.0, 170.0, 184.0, 3.2, 2.6, -0.6, -0.4, 0.95, 0.86).look(1.7));
        this.cue(0, "cine_riser", 0.8);
        this.cut(15).clip("c_33_verdict", 14.0, 20.0).pose(Script.Pose.KNEEL).cam(c(1.0, 50.0, 60.0, 13.0, 12.0, 0.6, 0.8, 1.2, 1.25).look(3.0));
        this.art(0, "crownfall", 5.2, v(0.0), 58);
        this.cue(0, "cine_sonic", 0.6);
        this.cut(24).clip("c_33_verdict", 20.0, 26.0).pose(Script.Pose.LIE).cam(c(1.0, 60.0, 130.0, 10.0, 7.0, 2.4, 4.4, 1.15, 1.0));
        this.slam(0, 0.14, 2.2);
        this.boom(0, 5.6, v(0.0));
        this.ev(0, Script.Kind.WHITE, 0.5);
        this.art(2, "gravity", 2.2, null, 22);
        this.rumble(1, 1.8, 22);
        this.cue(0, "crash", 0.55);
        this.cue(6, "aizen_pressure", 0.7);

        for (int i = 0; i < 4; i++) {
            this.hit(5 + i * 5, 0.03);
        }

        this.cut(14).clip("c_fist", 0.0, 8.0).pose(Script.Pose.LIE).cam(c(0.0, 10.0, 4.0, 2.0, 1.6, 0.1, 0.1, 0.74, 0.66).look(1.5));
        this.flip(9, 5);
        this.cue(8, "aizen_collapse", 1.0);
        this.cut(36)
            .clip("c_33_brace", 10.0, 20.0)
            .v(v(0.0), v(0.0, -1.8, 0.0), OUT, 0.0)
            .pose(Script.Pose.LIE)
            .cam(c(1.0, 150.0, 120.0, 16.0, 22.0, 4.0, 9.0, 1.18, 1.1));
        this.burst(8.0, v(0.0));
        this.art(0, "shatter", 6.0, v(0.0, 2.0, 0.0), 40);
        this.cut(32).clip("c_33_brace", 6.0, 20.0).pose(Script.Pose.LIE).cam(c(0.0, 28.0, 6.0, 3.8, 2.8, -0.4, 0.0, 0.95, 0.82).look(1.45));
    }

    private void illusion() {
        this.cut(28).clip("c_41_show", 0.0, 28.0).pose(Script.Pose.STAND).cam(c(0.0, 20.0, 4.0, 2.8, 1.8, 0.2, 0.2, 0.86, 0.7).look(1.5));
        this.title();
        this.art(6, "ripple", 7.0, pt(0), 100);
        this.cue(4, "aizen_voice_hypnosis", 1.0);
        this.cue(0, "aizen_hypnosis", 0.8);
        this.cut(9)
            .v(v(0.0), pt(0, 0.9, 0.0, 0.0), IN, 0.0)
            .clip("c_41_show", 28.0, 28.0)
            .pose(Script.Pose.STAND)
            .lines(0.5)
            .cam(c(0.6, 100.0, 90.0, 5.0, 3.6, 0.2, 0.2, 1.05, 0.95));
        this.cut(20).clip("c_41_pierced", 0.0, 20.0).pose(Script.Pose.STAND).cam(c(0.4, 80.0, 50.0, 2.5, 1.9, 0.2, 0.2, 0.82, 0.72).look(1.45));
        this.art(1, "blood", 2.0, pt(0, 0.2, 1.2, 0.0), 1);
        this.flip(1, 4);
        this.cue(1, "aizen_pierce", 0.9);
        this.cut(22).hide().clip("c_41_pierced", 20.0, 20.0).pose(Script.Pose.STAND).cam(c(1.0, 176.0, 150.0, 2.6, 3.2, 0.3, 0.3, 0.84, 0.92));
        this.art(0, "shatter", 1.9, pt(0, 0.0, 1.1, 0.0), 40);
        this.ev(0, Script.Kind.WHITE, 0.3);
        this.ev(0, Script.Kind.DOME, 1.3, 120);
        this.cue(0, "v5_break", 0.9);
        this.cue(8, "aizen_veil", 0.8);
        this.cut(34).hide().v(pt(0, 0.9, 0.0, 0.0), v(0.0), IO, 0.0).pose(Script.Pose.HURT).cam(c(1.0, 40.0, 190.0, 7.4, 6.4, 0.8, 1.6, 1.12, 1.05));
        this.art(0, "ripple", 9.0, v(0.0), 130);
        this.art(0, "images", 9.0, v(0.0), 26);
        this.art(12, "images", 9.0, v(0.0), 26);
        this.cue(0, "aizen_doubles", 1.0);
        this.cut(24).a(v(1.9)).clip("c_41_iai", 0.0, 11.0).pose(Script.Pose.HURT).cam(c(0.4, 210.0, 192.0, 3.6, 2.4, 0.2, 0.3, 0.92, 0.78).look(1.5));
        this.cue(2, "aizen_voice_counter", 1.0);
        this.cut(4).a(v(1.9), v(-3.4), SNAP, 0.0).clip("c_41_iai", 12.0, 15.0).pose(Script.Pose.HURT).cam(c(0.5, 90.0, 90.0, 6.0, 6.0, 0.4, 0.4, 1.0, 1.0));
        this.art(1, "cutway", 7.0, v(0.0, 1.2, 0.0), 16);
        this.cue(0, "aizen_unsheathe", 1.0);
        this.cut(30).clip("c_41_iai", 15.0, 32.0).away().pose(Script.Pose.HURT).cam(c(0.2, 186.0, 176.0, 2.8, 3.4, 0.3, 0.3, 0.84, 0.9).look(1.45));
        this.cut(6).clip("c_41_iai", 32.0, 34.0).away().pose(Script.Pose.HURT).cam(c(1.0, 20.0, 18.0, 2.8, 2.6, 0.2, 0.2, 0.8, 0.76));
        this.cue(0, "aizen_unsheathe", 1.5);
        this.cut(26).v(v(0.0), v(0.0, 0.0, 0.0), L, 0.0).away().pose(Script.Pose.KNEEL).cam(c(0.7, 150.0, 120.0, 4.4, 5.6, 0.3, 1.2, 1.0, 1.05));
        this.flip(0, 6);
        this.ev(0, Script.Kind.END, 1.0);
        this.ev(0, Script.Kind.SLASH, 5.0, 14);
        this.ev(0, Script.Kind.SHOCK, 6.0, null, 0, null);
        this.art(0, "blood", 5.0, null, 1);
        this.art(4, "blood", 3.0, null, 1);
        this.art(0, "shatter", 3.4, v(0.0, 1.4, 0.0), 40);
        this.rumble(0, 1.3, 14);
        this.cue(0, "aizen_cut", 0.6);
        this.go(40, v(-7.0), L, 0.0)
            .clip("c_walk", 0.0, 40.0)
            .away()
            .pose(Script.Pose.LIE)
            .cam(c(0.0, 176.0, 168.0, 2.8, 4.2, 0.1, 0.4, 0.86, 0.98).look(1.45));

        for (int i = 0; i < 4; i++) {
            this.art(i * 10, "step", 1.8, v(-3.4 - (double)i * 0.9), 18);
        }
    }

    private void betrayal() {
        this.cut(20).clip("c_42_glasses", 0.0, 14.0).pose(Script.Pose.STAND).cam(c(0.0, 14.0, 0.0, 2.2, 1.4, 0.2, 0.2, 0.78, 0.62).look(1.6));
        this.title();
        this.cue(2, "aizen_veil", 0.9);
        this.cut(16).clip("c_42_glasses", 14.0, 26.0).pose(Script.Pose.STAND).cam(c(0.0, -10.0, -26.0, 2.0, 2.8, 0.1, 0.1, 0.8, 0.9).look(1.55));
        this.art(4, "shatter", 0.45, pt(0, 0.4, 1.5, -0.2), 20);
        this.cue(4, "v5_break", 1.6);
        this.cut(10)
            .v(v(0.0), pt(0, 1.6, 0.0, 0.0), IN, 0.0)
            .clip("c_42_finger", 0.0, 3.0)
            .pose(Script.Pose.STAND)
            .lines(0.8)
            .cam(c(0.5, 104.0, 92.0, 5.4, 3.8, 0.2, 0.2, 1.1, 0.98));
        this.cue(0, "dash", 1.0);
        this.cut(34).clip("c_42_finger", 4.0, 26.0).pose(Script.Pose.HURT).cam(c(0.35, 80.0, 30.0, 2.6, 1.7, 0.3, 0.3, 0.84, 0.66).look(1.5));
        this.flip(0, 4);
        this.ev(0, Script.Kind.SHOCK, 6.0, null, 2, null);
        this.ev(0, Script.Kind.WHITE, 0.4);
        this.art(0, "gale", -0.9, null, 26);

        for (int i = 0; i < 3; i++) {
            this.ev(1 + i * 2, Script.Kind.BOOM, 2.2 + (double)i * 0.7, pt(0, -3.4 - (double)(i * 3), 0.0, 0.0), 1, null);
        }

        this.rumble(0, 1.6, 16);
        this.cue(0, "aizen_guard", 0.7);
        this.cue(0, "cine_boom", 1.0);
        this.cue(16, "aizen_voice_counter", 1.0);
        this.cut(12).clip("c_42_finger", 27.0, 32.0).pose(Script.Pose.HURT).cam(c(1.0, 160.0, 150.0, 2.4, 2.1, 0.2, 0.2, 0.8, 0.74));
        this.cut(6).clip("c_42_cut", 0.0, 5.0).pose(Script.Pose.HURT).cam(c(0.5, 90.0, 88.0, 3.6, 3.4, 0.2, 0.2, 0.95, 0.92));
        this.cue(4, "aizen_unsheathe", 0.9);
        this.cut(30).clip("c_42_cut", 6.0, 24.0).pose(Script.Pose.HURT).cam(c(0.5, 88.0, 60.0, 3.4, 3.0, 0.2, 0.4, 0.92, 0.84));
        this.flip(0, 6);
        this.art(0, "cutside", 7.0, pt(0, 1.6, 1.1, 0.0), 22);
        this.slam(0, 0.5, 1.4);
        this.art(0, "blood", 3.4, null, 1);
        this.cue(0, "aizen_cut", 0.7);
        this.cut(28).pose(Script.Pose.KNEEL).cam(c(0.7, 150.0, 128.0, 3.6, 4.6, 0.3, 0.8, 0.95, 1.0));
        this.ev(2, Script.Kind.END, 1.0);
        this.art(2, "blood", 3.0, null, 1);
        this.ev(2, Script.Kind.SHOCK, 4.0, null, 0, null);
        this.cue(4, "aizen_voice_seal", 0.9);
        this.cut(26)
            .a(pt(0), v(4.6, 0.0, 1.2), L, 0.0)
            .away()
            .clip("c_walk", 0.0, 26.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.0, 0.0, 10.0, 3.0, 3.6, 0.1, 0.0, 0.9, 1.0).look(1.4));
        this.cut(46)
            .a(v(4.6, 0.0, 1.2), v(4.6, 7.0, 1.2), IO, 0.0)
            .clip("c_42_ascend", 0.0, 46.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.0, 200.0, 160.0, 6.4, 7.6, -1.2, -2.6, 1.15, 1.2).look(1.4));
        this.art(0, "negacion", 1.0, v(4.6, 0.0, 1.2), 86);
        this.boom(0, 1.6, v(4.6, 0.0, 1.2));
        this.ev(0, Script.Kind.WHITE, 0.5);
        this.rumble(0, 0.9, 20);
        this.cue(0, "aizen_field", 1.1);
        this.cue(8, "release_23", 0.8);
        this.cut(34)
            .a(v(4.6, 7.0, 1.2), v(4.6, 11.0, 1.2), L, 0.0)
            .clip("c_42_ascend", 46.0, 60.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.0, 150.0, 170.0, 3.0, 2.3, -0.6, -0.4, 0.92, 0.8).look(1.6));
        this.now.a(v(4.6, 7.0, 1.2), v(4.6, 11.0, 1.2), L, 0.0);
    }

    private void coffin() {
        this.go(30, v(-7.0), L, 0.0).clip("c_walk", 0.0, 30.0).pose(Script.Pose.KNEEL).cam(c(0.0, 16.0, -8.0, 3.4, 2.4, 0.1, 0.2, 0.92, 0.78).look(1.45));
        this.title();
        this.art(0, "gravity", 1.6, null, 62);
        this.ev(0, Script.Kind.AURA, 1.2, 60);
        this.hit(8, 0.04);
        this.cue(0, "aizen_voice_pressure", 1.0);
        this.cue(4, "aizen_pressure", 0.8);
        this.cut(22).clip("c_43_palm", 0.0, 22.0).pose(Script.Pose.KNEEL).cam(c(1.0, 60.0, 90.0, 3.4, 4.6, 0.3, 1.0, 0.92, 1.05));
        this.now.pose(Script.Pose.LIE);
        this.slam(8, 0.08, 1.2);
        this.ev(8, Script.Kind.BOOM, 3.4, v(0.0), 0, null);
        this.rumble(8, 1.4, 14);
        this.cue(8, "crash", 0.7);
        this.cut(48)
            .clip("c_43_chant", 0.0, 48.0)
            .v(v(0.0), v(0.0, 1.3, 0.0), IO, 0.0)
            .pose(Script.Pose.HELD)
            .cam(c(0.0, 170.0, 24.0, 4.0, 2.2, 0.4, 0.2, 1.0, 0.74).look(1.5));
        this.art(0, "runes", 2.6, v(-7.0), 66);
        this.art(8, "runes", 4.4, v(0.0), 60);
        this.ev(0, Script.Kind.DOME, 1.45, 190);
        this.ev(0, Script.Kind.AURA, 1.8, 60);
        this.rumble(10, 0.5, 38);
        this.cue(0, "aizen_voice_coffin", 1.0);
        this.cue(6, "aizen_field", 0.7);
        this.cue(20, "cine_riser", 0.6);
        this.cut(28).clip("c_43_chant", 48.0, 60.0).pose(Script.Pose.HELD).cam(c(1.0, 40.0, 80.0, 10.0, 13.0, -0.4, 1.4, 1.15, 1.1).look(2.4));
        this.ev(0, Script.Kind.COFFIN, 1.0, v(0.0), 88, null);
        this.rumble(0, 1.3, 28);
        this.cue(0, "aizen_coffin", 0.85);
        this.cut(36).pose(Script.Pose.HELD).cam(c(1.0, 200.0, 280.0, 9.0, 7.6, 4.2, 1.2, 1.1, 0.95).look(2.2));

        for (int i = 0; i < 8; i++) {
            this.ev(2 + i * 4, Script.Kind.RODS, (double)i, v(0.0, 2.6, 0.0), 60 - i * 4, null);
            this.hit(2 + i * 4, 0.035);
            this.rumble(2 + i * 4, 0.8, 4);
            this.cue(2 + i * 4, "aizen_pierce", 0.7 + (double)i * 0.05);
        }

        this.cut(18).clip("c_43_crush", 0.0, 16.0).cam(c(0.0, 10.0, 2.0, 2.2, 1.5, 0.2, 0.2, 0.76, 0.62).look(1.55));
        this.cue(9, "aizen_collapse", 0.7);
        this.flip(12, 6);
        this.cut(36)
            .clip("c_43_crush", 16.0, 22.0)
            .v(v(0.0, 1.3, 0.0), v(0.0, -1.7, 0.0), IN, 0.0)
            .pose(Script.Pose.LIE)
            .cam(c(1.0, 140.0, 110.0, 17.0, 23.0, 4.0, 9.0, 1.18, 1.1));
        this.burst(8.0, v(0.0));
        this.go(36, v(-9.0), L, 0.0)
            .clip("c_walk", 0.0, 36.0)
            .away()
            .pose(Script.Pose.LIE)
            .cam(c(0.0, 180.0, 168.0, 2.8, 4.0, 0.1, 0.4, 0.86, 0.96).look(1.45));
    }

    private void kido() {
        this.cut(20).clip("c_41_show", 0.0, 18.0).pose(Script.Pose.STAND).cam(c(0.0, 24.0, 6.0, 2.6, 1.7, 0.2, 0.2, 0.84, 0.7).look(1.5));
        this.title();
        this.art(6, "ripple", 6.0, pt(0), 90);
        this.cue(0, "aizen_hypnosis", 0.8);
        this.cut(8)
            .v(v(0.0), pt(0, 2.4, 0.0, 0.0), IN, 0.0)
            .clip("c_43_palm", 0.0, 5.0)
            .pose(Script.Pose.STAND)
            .lines(0.6)
            .cam(c(0.5, 100.0, 90.0, 5.4, 4.2, 0.2, 0.2, 1.05, 0.98));
        this.cut(22).clip("c_43_palm", 5.0, 8.0).pose(Script.Pose.HURT).cam(c(0.5, 88.0, 56.0, 4.4, 3.4, 0.3, 0.4, 0.98, 0.88));
        this.art(0, "danku", 1.0, null, 26);
        this.ev(2, Script.Kind.SHOCK, 4.0, null, 2, null);
        this.ev(2, Script.Kind.SPARKS, 2.0);
        this.rumble(2, 1.2, 12);
        this.cue(0, "aizen_guard", 0.8);
        this.cue(2, "v5_clash", 0.8);
        this.cut(15)
            .v(pt(0, 2.4, 0.0, 0.0), v(0.0), OUT, 0.3)
            .clip("c_44_polite", 0.0, 12.0)
            .pose(Script.Pose.SLUMP)
            .cam(c(0.5, 60.0, 72.0, 4.6, 5.0, 0.3, 0.4, 1.0, 1.02));
        this.cut(8)
            .v(v(0.0), pt(0, 0.9, 0.0, 0.0), IN, 0.0)
            .clip("c_44_polite", 12.0, 14.0)
            .pose(Script.Pose.STAND)
            .lines(0.7)
            .cam(c(0.5, 110.0, 96.0, 4.6, 3.4, 0.2, 0.2, 1.05, 0.95));
        this.cut(16).clip("c_41_pierced", 0.0, 16.0).pose(Script.Pose.STAND).cam(c(0.4, 80.0, 56.0, 2.5, 2.0, 0.2, 0.2, 0.82, 0.74).look(1.45));
        this.art(1, "blood", 2.0, pt(0, 0.2, 1.2, 0.0), 1);
        this.flip(1, 3);
        this.cue(1, "aizen_pierce", 0.9);
        this.cut(14).hide().pose(Script.Pose.STAND).cam(c(1.0, 176.0, 150.0, 2.6, 3.2, 0.3, 0.3, 0.84, 0.92));
        this.art(0, "shatter", 1.9, pt(0, 0.0, 1.1, 0.0), 40);
        this.ev(0, Script.Kind.DOME, 1.3, 190);
        this.cue(0, "v5_break", 0.9);
        this.cue(4, "aizen_doubles", 0.9);
        this.cut(30).hide().v(pt(0, 0.9, 0.0, 0.0), v(0.0), OUT, 0.0).pose(Script.Pose.STAND).cam(c(1.0, 40.0, 120.0, 5.4, 3.6, 1.6, 0.4, 1.05, 0.9));
        double[][] n = new double[][]{{-3.4, 1.4}, {-1.6, 2.6}, {0.8, 2.6}, {2.2, 1.2}, {1.8, -0.6}};

        for (int i = 0; i < 5; i++) {
            this.art(i * 6, "step", 1.3, v(n[i][0], 0.0, n[i][1]), 18);
            this.cue(i * 6, "aizen_step", 0.8);
        }

        for (int i = 0; i < 5; i++) {
            this.cut(i < 2 ? 13 : 8)
                .hide()
                .v(this.now.victim.b(), v(0.5 * Math.cos((double)(i * 2)), 0.0, 0.5 * Math.sin((double)(i * 2))), SNAP, 0.0)
                .pose(i % 2 == 0 ? Script.Pose.HURT : Script.Pose.SLUMP)
                .cam(c(1.0, (double)(100 + i * 75), (double)(92 + i * 75), 3.4, 3.0, 0.3, 0.2, 0.92, 0.86).roll(i % 2 == 0 ? 6.0 : -6.0, 0.0));
            this.slam(0, 0.06, 0.8);
            this.ev(0, Script.Kind.SLASH, 1.9, 1);
            this.art(0, "blood", 1.5, null, 1);
            this.cue(0, "aizen_cut", 1.0 + 0.07 * (double)i);
        }

        this.cut(8).a(v(1.5)).hide().v(this.now.victim.b(), v(0.0), OUT, 0.0).pose(Script.Pose.SLUMP).cam(c(1.0, 176.0, 178.0, 2.6, 2.4, 0.2, 0.2, 0.82, 0.8));
        this.cut(34).a(v(1.45)).clip("c_42_behind", 3.0, 32.0).pose(Script.Pose.HURT).cam(c(0.7, 196.0, 150.0, 2.6, 1.9, 0.2, 0.3, 0.84, 0.7).look(1.5));
        this.slam(0, 0.22, 1.2);
        this.flip(0, 5);
        this.art(0, "blood", 3.0, v(-0.4, 1.2, 0.0), 1);
        this.cue(0, "aizen_pierce", 0.7);
        this.cue(10, "aizen_voice_seal", 0.9);
        this.cut(22).clip("c_42_behind", 33.0, 40.0).pose(Script.Pose.KNEEL).cam(c(0.5, 110.0, 80.0, 3.4, 4.4, 0.2, 0.6, 0.94, 1.0));
        this.ev(1, Script.Kind.END, 1.0);
        this.art(1, "blood", 3.4, null, 1);
        this.ev(1, Script.Kind.SHOCK, 4.0, null, 0, null);
        this.cue(1, "aizen_slash3", 0.8);
        this.go(36, v(6.0), L, 0.0).clip("c_walk", 0.0, 36.0).away().pose(Script.Pose.LIE).cam(c(0.0, 182.0, 170.0, 2.6, 3.6, 0.1, 0.4, 0.84, 0.94).look(1.45));

        for (int i = 0; i < 4; i++) {
            this.art(i * 9, "step", 1.8, v(1.9 + (double)i * 1.1), 18);
        }
    }

    private void chrysalis() {
        this.cut(28).clip("c_45_shell", 0.0, 30.0).pose(Script.Pose.STAND).cam(c(0.0, 28.0, 4.0, 3.6, 2.4, 0.0, 0.1, 0.95, 0.8).look(1.3));
        this.title();
        this.art(4, "cocoon", 1.25, null, 152);
        this.cue(0, "release_24", 0.6);
        this.cue(4, "aizen_voice_evolve", 1.0);
        Script.Pt near = pt(0, 1.7, 0.0, 0.0);

        for (int i = 0; i < 3; i++) {
            this.cut(8)
                .v(this.now.victim.b(), near, IN, 0.0)
                .clip("c_45_shell", 30.0, 30.0)
                .pose(Script.Pose.STAND)
                .lines(0.4)
                .cam(c(0.5, (double)(90 + i * 40), (double)(84 + i * 40), 4.4, 3.4, 0.2, 0.2, 1.0, 0.92));
            this.cut(i == 2 ? 13 : 10)
                .v(near, v(i == 2 ? 3.0 : 0.5), OUT, i == 2 ? 1.0 : 0.3)
                .clip("c_45_shell", 30.0, 30.0)
                .pose(i == 2 ? Script.Pose.TUMBLE : Script.Pose.HURT, 1.0)
                .cam(c(0.3, (double)(80 + i * 40), (double)(70 + i * 40), 3.0, 3.6, 0.2, 0.3, 0.9, 0.98));
            this.ev(0, Script.Kind.SHOCK, 2.6 + (double)i, null, 2, null);
            this.ev(0, Script.Kind.SPARKS, 1.4);
            this.rumble(0, 0.8 + 0.3 * (double)i, 7);
            this.cue(0, "aizen_guard", 0.9 - 0.1 * (double)i);
        }

        this.hit(1, 0.05);
        this.go(36, v(1.3), L, 0.0)
            .clip("c_walk", 0.0, 36.0)
            .v(v(3.0), v(3.0), L, 0.0)
            .pose(Script.Pose.KNEEL)
            .cam(c(0.0, 170.0, 150.0, 4.6, 3.4, 0.2, 0.4, 1.0, 0.9).look(1.4));
        this.art(0, "gravity", 1.6, null, 60);
        this.ev(0, Script.Kind.DOME, 1.2, 120);

        for (int i = 0; i < 4; i++) {
            this.rumble(2 + i * 9, 0.7, 6);
            this.cue(2 + i * 9, "aizen_step", 0.5);
            if (i > 0) {
                this.ev(2 + i * 9, Script.Kind.BOOM, 1.8, v(-3.0 + (double)i * 1.3), 1, null);
            }
        }

        this.cue(6, "aizen_voice_pressure", 0.9);
        this.cut(22).clip("c_45_touch", 0.0, 21.0).pose(Script.Pose.HELD).cam(c(0.5, 100.0, 70.0, 3.0, 2.0, 0.3, 0.3, 0.86, 0.72).look(1.4));
        this.cue(4, "cine_riser", 0.9);
        this.cut(9).clip("c_45_touch", 22.0, 30.0).pose(Script.Pose.HELD).cam(c(0.7, 64.0, 60.0, 1.6, 1.4, 0.2, 0.2, 0.64, 0.6).look(1.35));
        this.flip(3, 6);
        this.hit(3, 0.1);
        this.cut(16)
            .v(v(3.0), w(0.0), OUT, 0.6)
            .clip("c_roar", 5.0, 20.0)
            .pose(Script.Pose.FLY)
            .drill()
            .lines(1.0)
            .cam(c(0.7, 60.0, 90.0, 8.0, 11.0, 0.8, 2.2, 1.2, 1.25));
        this.ev(0, Script.Kind.WHITE, 0.9);
        this.art(0, "shatter", 5.0, v(1.3, 1.1, 0.0), 50);
        this.boom(0, 4.0, v(1.3));
        this.ev(0, Script.Kind.PILLAR, 1.5, v(1.3), 50, null);
        this.slam(0, 0.14, 2.2);
        this.boom(13, 4.0, w(0.0));
        this.cue(0, "v5_break", 0.5);
        this.cue(0, "cine_sonic", 0.7);
        this.cut(18).clip("c_42_cut", 0.0, 4.0).pose(Script.Pose.SLUMP).cam(c(0.0, 30.0, 8.0, 2.8, 1.9, 0.1, 0.2, 0.88, 0.7).look(1.5));
        this.cue(0, "cine_riser", 1.3);
        this.cut(5)
            .a(this.now.actor.b(), w(4.0), SNAP, 0.0)
            .clip("c_42_cut", 5.0, 7.0)
            .pose(Script.Pose.HURT)
            .lines(1.0)
            .cam(c(0.9, 90.0, 90.0, 11.0, 11.0, 1.0, 1.0, 1.2, 1.2));
        this.art(1, "cutside", 22.0, w(0.0, 1.2), 34);
        this.art(1, "cutlines", 9.0, null, 14);
        this.cue(0, "aizen_unsheathe", 0.7);
        this.hit(2, 0.12);
        this.cut(16).clip("c_42_cut", 8.0, 24.0).away().pose(Script.Pose.HURT).cam(c(0.2, 12.0, 0.0, 3.0, 3.6, 0.2, 0.3, 0.86, 0.94).look(1.4));
        this.cut(6).pose(Script.Pose.HURT).cam(c(1.0, 30.0, 28.0, 2.8, 2.6, 0.2, 0.2, 0.8, 0.76));
        this.flip(0, 6);
        this.cut(34).v(w(0.0), w(0.0, -1.6), OUT, 0.0).pose(Script.Pose.LIE).cam(c(1.0, 170.0, 140.0, 16.0, 22.0, 4.0, 9.0, 1.18, 1.1));
        this.burst(8.0, w(0.0));
        this.cut(34).clip("c_45_shell", 24.0, 30.0).pose(Script.Pose.LIE).turn(-150.0).cam(c(0.0, 10.0, -14.0, 2.4, 3.4, 0.0, 0.2, 0.82, 0.94).look(1.45));
    }

    private void thunder() {
        this.go(34, v(-6.0), L, 0.0).clip("c_walk", 0.0, 34.0).pose(Script.Pose.STAND).cam(c(0.0, 30.0, -14.0, 5.2, 4.0, -0.9, -0.4, 1.08, 0.98).look(1.4));
        this.title();
        this.art(0, "debris", 7.0, v(-5.0), 60);
        this.ev(0, Script.Kind.DOME, 0.75, 270);
        this.cue(0, "aizen_voice_pressure", 1.0);
        this.cue(0, "aizen_field", 0.6);

        for (int i = 0; i < 4; i++) {
            this.rumble(3 + i * 9, 0.6, 6);
            this.cue(3 + i * 9, "aizen_step", 0.5);
        }

        this.cut(30).clip("c_walk", 34.0, 40.0).pose(Script.Pose.KNEEL).cam(c(1.0, 150.0, 110.0, 3.6, 4.2, 0.3, 0.5, 0.95, 0.98));
        this.art(0, "gravity", 1.8, null, 34);
        this.art(0, "ash", 0.8, null, 34);
        this.art(0, "debris", 5.0, v(0.0), 34);
        this.hit(6, 0.06);
        this.hit(18, 0.06);
        this.rumble(2, 0.9, 26);
        this.cue(2, "aizen_pressure", 0.6);
        this.cut(20).v(v(0.0), v(2.5), OUT, 0.0).clip("c_43_palm", 0.0, 5.0).pose(Script.Pose.STAND).cam(c(0.6, 60.0, 76.0, 10.0, 11.0, 1.2, 1.8, 1.2, 1.2));
        this.art(0, "foecharge", 2.6, v(-5.2, 1.3, 0.0), 20);
        this.rumble(0, 1.3, 20);
        this.cue(0, "cine_rumble", 0.5);
        this.cue(0, "cine_riser", 0.9);
        this.cut(40).clip("c_43_palm", 6.0, 10.0).pose(Script.Pose.HURT).cam(c(0.2, 110.0, 70.0, 15.0, 19.0, 2.4, 6.0, 1.22, 1.15).look(2.0));
        this.flip(0, 6);
        this.ev(0, Script.Kind.WHITE, 1.0);
        this.art(0, "blast", 6.5, v(-5.0), 40);
        this.ev(0, Script.Kind.SHOCK, 16.0, v(-5.0, 1.4, 0.0), 0, null);

        for (int i = 0; i < 5; i++) {
            this.boom(i * 2, 4.0 + (double)i * 0.5, v(-5.0 + 3.0 * Math.cos((double)i * 1.3), 0.0, 3.0 * Math.sin((double)i * 1.3)));
        }

        this.rumble(0, 2.6, 34);
        this.cue(0, "cine_boom", 0.5);
        this.cue(2, "crash", 0.6);
        this.go(38, v(1.0), L, 0.0).clip("c_walk", 0.0, 38.0).pose(Script.Pose.SLUMP).cam(c(0.0, 10.0, 0.0, 4.2, 2.2, -0.2, 0.2, 1.0, 0.74).look(1.5));
        this.art(0, "debris", 6.0, v(0.0), 60);
        this.cue(6, "aizen_step", 0.5);
        this.cue(24, "aizen_step", 0.5);
        this.cut(26).clip("c_46_touch", 0.0, 14.0).pose(Script.Pose.HURT).cam(c(0.5, 88.0, 66.0, 2.8, 2.0, 0.3, 0.3, 0.84, 0.72).look(1.4));
        this.cue(8, "aizen_voice_evolve", 1.0);
        this.cut(40)
            .clip("c_46_touch", 14.0, 36.0)
            .v(v(2.5), v(2.5, 0.5, 0.0), IO, 0.0)
            .pose(Script.Pose.HELD)
            .cam(c(0.7, 60.0, 130.0, 2.4, 3.2, 0.2, 0.5, 0.78, 0.9));
        this.flip(0, 5);
        this.ev(0, Script.Kind.SHOCK, 3.0, null, 2, null);
        this.art(0, "ash", 3.4, null, 44);
        this.rumble(0, 0.7, 36);

        for (int i = 0; i < 6; i++) {
            this.hit(4 + i * 6, 0.05);
        }

        this.cue(0, "aizen_field", 1.2);
        this.cue(10, "aizen_veil", 0.6);
        this.cut(36)
            .v(v(2.5, 0.5, 0.0), v(2.5, -4.0, 0.0), SNAP, 0.0)
            .clip("c_46_touch", 36.0, 36.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.2, 40.0, 74.0, 6.0, 9.0, 0.4, 2.2, 1.08, 1.05));
        this.ev(0, Script.Kind.END, 1.0);
        this.ev(0, Script.Kind.WHITE, 0.35);
        this.art(0, "ashcloud", 4.0, v(2.5, 1.0, 0.0), 40);
        this.ev(0, Script.Kind.SHOCK, 9.0, v(2.5, 0.6, 0.0), 0, null);
        this.cue(0, "cine_vanish", 0.4);
        this.cue(0, "aizen_collapse", 0.8);
        this.cut(34).clip("c_46_touch", 12.0, 0.0).pose(Script.Pose.LIE).cam(c(0.0, 190.0, 166.0, 3.2, 3.0, 0.1, 0.3, 0.92, 0.86).look(1.45));
    }

    private void wings() {
        this.cut(17)
            .clip("c_47_unfold", 0.0, 16.0)
            .pose(Script.Pose.STAND)
            .a(pt(0), pt(0, 0.0, 1.6, 0.0), IO, 0.0)
            .cam(c(0.0, 150.0, 170.0, 4.6, 4.4, -0.4, 0.0, 1.05, 1.0).look(1.4));
        this.title();
        this.art(0, "butterflies", 3.4, null, 70);
        this.cue(0, "aizen_voice_evolve", 0.9);
        this.cut(19)
            .clip("c_47_unfold", 17.0, 34.0)
            .a(pt(0, 0.0, 1.6, 0.0), pt(0, 0.0, 4.4, 0.0), OUT, 0.0)
            .cam(c(0.0, 20.0, -8.0, 3.8, 5.4, -1.4, -1.2, 1.05, 1.15).look(1.4));
        this.art(0, "gale", 1.0, null, 24);
        this.rumble(0, 0.9, 18);
        this.cue(0, "aizen_pressure", 1.0);
        this.cut(16)
            .v(v(0.0), v(1.5, 8.0, 0.0), OUT, 0.0)
            .clip("c_47_offer", 0.0, 6.0)
            .pose(Script.Pose.TUMBLE, 1.2)
            .cam(c(1.0, 40.0, 60.0, 7.0, 8.0, -2.0, -2.6, 1.15, 1.2));
        this.slam(0, 0.08, 1.4);
        this.ev(0, Script.Kind.PILLAR, 0.8, v(0.0), 16, null);
        this.cue(0, "cine_sonic", 1.0);
        double[][] n = new double[][]{{0.0, 0.0, 0.0}, {8.0, 10.5, 5.0}, {-6.0, 7.0, 6.0}, {7.0, 6.6, -7.0}, {-7.0, 9.4, -1.0}};

        for (int i = 0; i < 4; i++) {
            this.go(12, v(n[i + 1][0], n[i + 1][1], n[i + 1][2]), IO, 0.8)
                .clip("c_47_swoop", 4.0, 12.0)
                .pose(i % 2 == 0 ? Script.Pose.HURT : Script.Pose.TUMBLE, 0.3)
                .lines(0.6)
                .cam(
                    c(0.6, (double)(60 + i * 80), (double)(96 + i * 80), 9.0, 8.0, i % 2 == 0 ? -1.0 : 2.4, 0.4, 1.12, 1.05).roll(i % 2 == 0 ? 8.0 : -8.0, 0.0)
                );
            this.now.actor = new Script.Path(this.now.actor.a(), this.now.actor.b(), SNAP, 0.0, 0.0, 0.0);
            this.art(0, "shardstep", 1.8, this.now.actor.a(), 20);
            this.art(2, "shardstep", 1.6, this.now.actor.b(), 18);
            this.cue(0, "v5_break", 1.5);
            this.slam(6, 0.05, 1.3);
            this.ev(6, Script.Kind.SLASH, 3.4, 2);
            this.cue(3, "aizen_slash" + (i + 1), 0.8);
        }

        this.cut(26)
            .v(v(1.5, 8.0, 0.0), v(1.5, 8.6, 0.0), IO, 0.0)
            .clip("c_47_offer", 0.0, 14.0)
            .pose(Script.Pose.HELD)
            .cam(c(1.0, 20.0, 80.0, 5.4, 4.2, 0.4, 0.2, 1.05, 0.92));
        this.art(0, "butterflies", 2.4, v(0.0), 112);
        this.ev(0, Script.Kind.DOME, 1.5, 130);
        this.cue(0, "aizen_hypnosis", 0.8);
        this.cue(4, "cine_riser", 0.55);
        this.hit(10, 0.03);
        this.hit(20, 0.03);
        this.cut(44)
            .a(v(-7.0, 9.4, -1.0), v(-13.0, 12.0, 0.0), IO, 0.0)
            .clip("c_47_offer", 14.0, 42.0)
            .pose(Script.Pose.HELD)
            .cam(c(0.7, 100.0, 60.0, 21.0, 25.0, 0.0, 3.4, 1.25, 1.22));
        this.art(0, "giantcoffin", 5.0, v(1.5, 1.0, 0.0), 58);
        this.rumble(0, 1.6, 44);
        this.cue(0, "aizen_voice_coffin", 0.9);
        this.cue(2, "aizen_coffin", 0.6);

        for (int i = 0; i < 7; i++) {
            this.ev(12 + i * 4, Script.Kind.RODS, (double)i, v(1.5, 9.4, 0.0), 40 - i * 4, null);
            this.hit(12 + i * 4, 0.02);
            this.cue(12 + i * 4, "aizen_pierce", 0.55 + (double)i * 0.04);
        }

        this.cut(14).clip("c_47_offer", 42.0, 50.0).cam(c(0.0, 10.0, 4.0, 3.0, 2.4, 0.2, 0.2, 0.82, 0.72).look(1.45));
        this.cue(3, "aizen_collapse", 0.5);
        this.cut(16).cam(c(1.0, 90.0, 100.0, 14.0, 15.0, 0.4, 0.4, 1.2, 1.2));
        this.art(0, "implode", 5.0, v(1.5, 9.4, 0.0), 14);
        this.cue(0, "cine_vanish", 0.4);
        this.flip(11, 5);
        this.cut(36).v(v(1.5, 8.6, 0.0), v(1.5, -1.4, 0.0), IN, 0.0).pose(Script.Pose.LIE).cam(c(1.0, 60.0, 96.0, 22.0, 28.0, -2.0, 6.0, 1.25, 1.15).await());
        this.ev(0, Script.Kind.SHOCK, 16.0, v(1.5, 8.0, 0.0), 0, null);
        this.burst(9.0, v(1.5));
        this.go(36, v(-6.0), IO, 0.0).clip("c_47_unfold", 34.0, 8.0).pose(Script.Pose.LIE).cam(c(0.0, 30.0, 6.0, 5.0, 3.4, -0.6, 0.0, 1.0, 0.86).look(1.4));
    }

    private void monster() {
        this.cut(15).clip("c_48_scream", 0.0, 14.0).pose(Script.Pose.STAND).cam(c(0.0, 24.0, 10.0, 4.2, 3.4, -0.7, -0.5, 1.0, 0.9).look(1.5));
        this.title();
        this.ev(0, Script.Kind.DOME, 1.2, 240);
        this.cue(0, "cine_riser", 0.6);
        this.cut(24).clip("c_48_scream", 15.0, 38.0).pose(Script.Pose.STAND).cam(c(0.0, -10.0, -30.0, 5.0, 8.4, -1.2, -0.4, 1.1, 1.25).look(2.2));
        this.art(0, "jaws", 1.1, null, 158);
        this.boom(0, 3.6, pt(0));
        this.ev(0, Script.Kind.WHITE, 0.5);
        this.rumble(0, 2.2, 24);
        this.cue(0, "aizen_voice_fragor", 1.0);
        this.cue(0, "crash", 0.6);
        double[][] n = new double[][]{{0.0, 0.0, 0.0}, {0.4, 3.4, 3.2}, {-0.4, 5.6, -0.6}, {0.6, 3.0, -3.6}, {-0.6, 6.0, 1.6}, {0.4, 3.4, 3.4}};

        for (int i = 1; i < 6; i++) {
            this.cut(i == 1 ? 9 : 7)
                .v(v(n[i - 1][0], n[i - 1][1], n[i - 1][2]), v(n[i][0], n[i][1], n[i][2]), IO, i == 1 ? 0.0 : 1.0)
                .clip("c_48_hang", (double)(i * 6), (double)(i * 6 + 6))
                .pose(Script.Pose.TUMBLE, 0.7)
                .cam(c(0.7, (double)(40 + i * 24), (double)(50 + i * 24), 7.4, 6.6, -0.6, 0.0, 1.12, 1.05));
            this.cut(i == 5 ? 13 : 9)
                .v(v(n[i][0], n[i][1], n[i][2]))
                .clip("c_48_hang", (double)(i * 6), (double)(i * 6 + 6))
                .pose(Script.Pose.HURT)
                .cam(c(0.95, (double)(60 + i * 50), (double)(70 + i * 50), 4.6, 4.0, 0.2, 0.1, 1.0, 0.9).roll(i % 2 == 0 ? 8.0 : -8.0, 0.0));
            this.slam(0, 0.05, 1.5);
            this.art(0, "blood", 2.6, null, 1);
            this.cue(0, "aizen_fragor", 0.8 + 0.08 * (double)i);
            this.cue(1, "v5_d_rip", 0.8);
        }

        this.cut(9)
            .v(v(0.4, 3.4, 3.4), v(6.0), IN, 1.5)
            .clip("c_48_scream", 10.0, 15.0)
            .pose(Script.Pose.FALL, 0.6)
            .lines(0.7)
            .cam(c(1.0, 60.0, 70.0, 7.0, 7.0, 1.0, 1.0, 1.15, 1.15).await());
        this.cut(12)
            .v(v(6.0), v(6.0, -0.8, 0.0), SNAP, 0.0)
            .clip("c_48_scream", 15.0, 26.0)
            .pose(Script.Pose.LIE)
            .cam(c(1.0, 100.0, 90.0, 7.0, 6.0, 1.0, 1.8, 1.05, 1.0));
        this.slam(0, 0.1, 2.0);
        this.boom(0, 4.4, v(6.0));
        this.cue(0, "crash", 0.75);
        this.cut(42)
            .clip("c_48_hang", 0.0, 40.0)
            .v(v(6.0, -0.8, 0.0), v(6.0, 1.4, 0.0), IO, 0.0)
            .pose(Script.Pose.HELD)
            .cam(c(1.0, 20.0, 150.0, 10.0, 7.0, 1.2, 2.6, 1.15, 1.02));
        this.art(0, "sixballs", 1.0, null, 48);
        this.rumble(8, 1.3, 34);
        this.cue(0, "aizen_field", 0.5);
        this.cue(4, "cine_riser", 0.5);

        for (int i = 0; i < 5; i++) {
            this.hit(6 + i * 7, 0.02);
        }

        this.cut(6).clip("c_48_scream", 14.0, 16.0).cam(c(0.0, 6.0, 4.0, 2.6, 2.3, 0.1, 0.1, 0.8, 0.72).look(1.6));
        this.flip(1, 5);
        this.cut(40)
            .clip("c_48_scream", 16.0, 40.0)
            .v(v(6.0, 1.4, 0.0), v(6.0, -2.0, 0.0), IN, 0.0)
            .pose(Script.Pose.LIE)
            .cam(c(1.0, 120.0, 70.0, 23.0, 32.0, 5.0, 13.0, 1.25, 1.15));
        this.burst(11.0, v(6.0));

        for (int i = 0; i < 6; i++) {
            double a = (double)i * 1.047;
            this.ev(4 + i * 2, Script.Kind.PILLAR, 1.2, v(6.0 + 10.0 * Math.cos(a), 0.0, 10.0 * Math.sin(a)), 28, null);
            this.ev(4 + i * 2, Script.Kind.BOOM, 3.0, v(6.0 + 10.0 * Math.cos(a), 0.0, 10.0 * Math.sin(a)), 0, null);
        }

        this.cue(6, "cine_boom", 0.6);
        this.cut(36).clip("c_48_hang", 0.0, 36.0).pose(Script.Pose.LIE).cam(c(0.0, 200.0, 170.0, 5.4, 4.2, -0.4, 0.2, 1.05, 0.92).look(1.5));
    }

    private void muken() {
        this.cut(34).clip("c_49_bound", 0.0, 34.0).pose(Script.Pose.STAND).cam(c(0.0, 34.0, 2.0, 3.6, 1.8, 0.1, 0.2, 0.95, 0.68).look(1.5));
        this.title();
        this.art(0, "bands", 44.0, null, 100);
        this.ev(0, Script.Kind.DOME, 1.4, 320);
        this.cue(0, "aizen_voice_dragons", 1.0);
        this.cue(0, "aizen_field", 0.6);
        this.cut(8)
            .v(v(0.0), pt(0, 1.4, 0.0, 0.0), IN, 0.0)
            .clip("c_49_bound", 34.0, 40.0)
            .pose(Script.Pose.STAND)
            .cam(c(0.5, 90.0, 88.0, 5.0, 4.0, 0.2, 0.2, 1.05, 0.95));
        this.cut(48)
            .clip("c_49_strain", 0.0, 20.0)
            .v(pt(0, 1.4, 0.0, 0.0), v(2.0), OUT, 0.4)
            .pose(Script.Pose.KNEEL)
            .cam(c(0.1, 60.0, -20.0, 3.4, 2.4, 0.0, 0.2, 0.98, 0.82).look(1.4));

        for (int i = 0; i < 6; i++) {
            this.ev(2 + i * 7, Script.Kind.SHOCK, 2.4 + 0.5 * (double)i, pt(0, 0.0, 0.4 + (double)i * 0.3, 0.0), 0, null);
            this.rumble(2 + i * 7, 0.7 + 0.14 * (double)i, 6);
            this.cue(2 + i * 7, "aizen_seal", 0.7 + 0.09 * (double)i);
        }

        this.art(4, "gravity", 1.8, null, 44);
        this.hit(2, 0.05);
        this.hit(24, 0.05);
        this.cut(20).clip("c_49_release", 0.0, 18.0).pose(Script.Pose.KNEEL).cam(c(0.0, 14.0, 0.0, 2.6, 2.0, 0.1, 0.1, 0.84, 0.72).look(1.45));
        this.ev(0, Script.Kind.AURA, 2.0, 120);
        this.cue(4, "aizen_dragons", 0.8);
        this.cue(4, "cine_rumble", 0.6);
        double[][] n = new double[][]{{2.0, 0.0, 0.0}, {3.0, 8.0, 5.0}, {9.0, 10.0, -4.0}, {4.0, 13.0, -2.0}};
        double[][] from = new double[][]{{5.0, 0.0, 8.0}, {12.0, 0.0, -7.0}, {-3.0, 0.0, -8.0}};

        for (int i = 0; i < 3; i++) {
            this.cut(19)
                .v(v(n[i][0], n[i][1], n[i][2]), v(n[i + 1][0], n[i + 1][1], n[i + 1][2]), OUT, 0.0)
                .clip("c_49_release", (double)(18 + i * 6), (double)(24 + i * 6))
                .pose(Script.Pose.TUMBLE, 0.8)
                .lines(0.4)
                .cam(c(0.9, (double)(40 + i * 90), (double)(66 + i * 90), 12.0, 11.0, -3.0, -1.0, 1.2, 1.15));
            this.art(0, "serpent", 1.0, v(from[i][0], 0.0, from[i][2]), 32);
            this.ev(0, Script.Kind.BOOM, 3.2, v(from[i][0], 0.0, from[i][2]), 0, null);
            this.slam(6, 0.09, 1.8);
            this.rumble(0, 1.2, 14);
            this.cue(0, "crash", 0.7 + 0.08 * (double)i);
            this.cue(5, "aizen_impact_heavy", 0.8);
        }

        this.cut(12)
            .v(v(4.0, 13.0, -2.0), v(6.0, 1.4, 0.0), IN, 0.0)
            .clip("c_49_release", 36.0, 46.0)
            .pose(Script.Pose.FALL, 0.6)
            .lines(0.7)
            .cam(c(1.0, 50.0, 60.0, 11.0, 11.0, 1.0, 1.0, 1.2, 1.2).await());
        this.cue(0, "cine_sonic", 0.8);
        this.cut(38).clip("c_49_release", 44.0, 50.0).pose(Script.Pose.HELD).cam(c(1.0, 130.0, 40.0, 16.0, 20.0, 2.0, 7.0, 1.22, 1.1).look(3.0));
        this.ev(0, Script.Kind.DRAGONS, 1.0, v(6.0), 38, null);
        this.rumble(0, 1.8, 38);
        this.cue(0, "aizen_dragons", 0.65);
        this.cue(6, "cine_rumble", 0.55);

        for (int i = 0; i < 6; i++) {
            this.hit(6 + i * 5, 0.025);
        }

        this.cut(9).clip("c_49_release", 50.0, 54.0).cam(c(0.0, 6.0, 2.0, 1.8, 1.5, 0.2, 0.2, 0.68, 0.6).look(1.6));
        this.flip(4, 5);
        this.cut(38)
            .clip("c_49_release", 54.0, 60.0)
            .v(v(6.0, 1.4, 0.0), v(6.0, -2.0, 0.0), IN, 0.0)
            .pose(Script.Pose.LIE)
            .cam(c(1.0, 150.0, 100.0, 24.0, 33.0, 5.0, 13.0, 1.25, 1.15));
        this.burst(12.0, v(6.0));
        this.cut(40).clip("c_49_bound", 0.0, 40.0).pose(Script.Pose.LIE).cam(c(0.0, 200.0, 168.0, 3.6, 2.8, 0.1, 0.3, 0.95, 0.84).look(1.4));
        this.art(4, "bands", 0.0, null, 40);
        this.cue(6, "aizen_seal", 0.8);
        this.cue(16, "aizen_seal", 0.6);
    }

    private void cutHim(int t, char kind, double size, double share, double power, double pitch) {
        this.art(Math.max(0, t - 1), "jin_cut_" + kind, size, null, 9);
        this.hit(t, share);
        this.ev(t, Script.Kind.SPARKS, power * 0.8);
        this.rumble(t, 0.4 + power * 0.4, 5);
        this.cue(Math.max(0, t - 1), "jin_cut", pitch);
    }

    private void horizon() {
        this.cut(11).clip("j_iai", 0.0, 11.0).pose(Script.Pose.STAND).cam(c(0.2, 40.0, 20.0, 4.0, 3.0, 0.0, 0.2, 1.0, 0.9));
        this.title();
        this.art(0, "jin_sigil", 2.4, pt(0), 18);
        this.art(1, "jin_storm", 3.0, null, 12);
        this.cue(0, "jin_wind", 1.1);
        this.cut(6).a(pt(0), v(-2.6), IN, 0.0).clip("j_dash", 0.0, 6.0).pose(Script.Pose.STAND).lines(0.7);
        this.art(0, "jin_wake", 1.0, null, 9);
        this.cut(3).a(v(-2.6), v(-1.7), OUT, 0.0).clip("j_draw", 0.0, 3.0);
        this.cue(0, "jin_draw", 1.15);
        this.cut(6).a(v(-1.7), v(-1.2, 0.0, 1.6), OUT, 0.0).clip("j_draw", 3.0, 9.0).pose(Script.Pose.HURT);
        this.art(0, "jin_cut_C", 1.25, null, 9);
        this.slam(0, 0.08, 1.1);
        this.art(0, "jin_petals", 1.3, null, 24);
        double[][] at = new double[][]{{-1.2, 1.6}, {0.6, 1.9}, {1.8, 0.4}, {1.1, -1.6}, {-0.8, -1.8}, {-1.8, 0.0}};
        String[] clip = new String[]{"slash1", "slash2", "slash4", "slash1", "slash3"};
        int[] on = new int[]{4, 4, 5, 4, 7};
        char[] kind = new char[]{'H', 'A', 'T', 'H', 'S'};

        for (int i = 0; i < 5; i++) {
            this.cut(8)
                .a(v(at[i][0], 0.0, at[i][1]), v(at[i + 1][0], 0.0, at[i + 1][1]), IO, 0.0)
                .v(v(0.12 * (double)i, 0.0, 0.0), v(0.12 * (double)(i + 1), 0.0, 0.0), L, 0.0)
                .clip(clip[i], (double)(on[i] - 4), (double)(on[i] + 4))
                .pose(i % 2 == 0 ? Script.Pose.HURT : Script.Pose.SLUMP)
                .lines(0.3);
            this.cutHim(4, kind[i], 1.05, 0.04, 0.9, 1.0 + 0.06 * (double)i);
            this.art(0, "jin_wake", 1.0, null, 7);
            if (i % 2 == 1) {
                this.art(4, "jin_petals", 0.8, null, 18);
            }
        }

        this.cut(3).clip("j_rise", 0.0, 3.0).pose(Script.Pose.SLUMP);
        this.cue(0, "jin_whirl", 1.25);
        this.go(9, v(0.0, 5.4, 0.0), OUT, 0.0).v(v(0.6), v(1.5, 6.2, 0.0), OUT, 0.0).clip("j_rise", 3.0, 12.0).pose(Script.Pose.RISE).lines(0.6);
        this.art(0, "jin_cut_U", 1.4, null, 9);
        this.slam(0, 0.08, 1.2);
        this.art(0, "jin_gale", 2.4, v(0.6), 11);
        double[][] sky = new double[][]{{0.0, 5.4, 0.0}, {1.4, 6.6, 1.7}, {3.1, 6.2, 0.0}, {1.5, 7.6, -1.5}};

        for (int ix = 0; ix < 3; ix++) {
            this.cut(7)
                .a(v(sky[ix][0], sky[ix][1], sky[ix][2]), v(sky[ix + 1][0], sky[ix + 1][1], sky[ix + 1][2]), IO, 0.0)
                .v(v(1.5, 6.2 + 0.15 * (double)ix, 0.0), v(1.5, 6.35 + 0.15 * (double)ix, 0.0), L, 0.0)
                .clip(ix == 1 ? "slash2" : "slash1", 1.0, 8.0)
                .pose(Script.Pose.HURT)
                .lines(0.5);
            this.cutHim(3, (char)(ix == 1 ? 'A' : (ix == 0 ? 'H' : 'R')), 1.1, 0.04, 1.0, 1.15 + 0.07 * (double)ix);
            this.art(3, "jin_petals", 0.9, null, 22);
            this.art(0, "jin_wake", 1.0, null, 6);
        }

        this.cut(7)
            .a(v(1.5, 7.6, -1.5), v(0.4, 8.6, 0.0), OUT, 0.0)
            .v(v(1.5, 6.6, 0.0), v(1.6, 6.3, 0.0), L, 0.0)
            .clip("j_fall", 2.0, 9.0)
            .pose(Script.Pose.FALL);
        this.cue(0, "jin_wind", 0.9);
        this.cut(6)
            .a(v(0.4, 8.6, 0.0), v(1.1), IN, 0.0)
            .v(v(1.6, 6.3, 0.0), v(3.0), IN, 0.0)
            .clip("j_fall", 10.0, 14.0)
            .pose(Script.Pose.FALL, 1.0)
            .drill()
            .lines(1.0);
        this.art(0, "jin_cut_O", 1.5, null, 9);
        this.slam(0, 0.12, 1.7);
        this.cut(9).v(v(3.0), v(3.3, -0.3, 0.0), OUT, 0.0).clip("j_fall", 14.0, 18.0).pose(Script.Pose.LIE);
        this.boom(0, 3.2, v(3.0));
        this.art(0, "jin_star", 1.0, v(3.0), 11);
        this.art(0, "jin_petals", 2.2, v(3.0, 0.6, 0.0), 30);
        this.ev(0, Script.Kind.SHOCK, 6.0, v(3.0, 0.2, 0.0), 0, null);
        this.rumble(0, 1.6, 14);
        this.cue(0, "jin_crash", 0.95);
        this.go(9, v(-3.2), OUT, 0.4).clip("j_iai", 0.0, 9.0).pose(Script.Pose.RISE);
        this.cue(0, "jin_hilt", 1.2);
        this.cut(11).clip("j_iai", 9.0, 20.0).pose(Script.Pose.SLUMP);
        this.art(0, "jin_storm", 5.0, null, 12);
        this.art(0, "jin_sigil", 3.2, v(-3.2), 14);
        this.cue(0, "jin_snow", 0.8);
        this.cut(3).a(v(-3.2), v(1.4), IN, 0.0).clip("j_draw", 0.0, 3.0).lines(1.0);
        this.cue(0, "jin_draw", 0.95);
        this.cut(8).a(v(1.4), v(6.6, 0.0, 0.6), SNAP, 0.0).clip("j_after", 0.0, 7.0).pose(Script.Pose.STAND).away();
        this.art(0, "jin_horizon", 11.0, null, 26);
        this.art(0, "jin_cut_C", 1.9, null, 10);
        this.flip(0, 1);
        this.hit(0, 0.12);
        this.cut(14).clip("j_after", 15.0, 29.0).pose(Script.Pose.SLUMP).away();
        this.ev(0, Script.Kind.END, 1.0);
        this.art(0, "jin_lines", 5.0, null, 15);
        this.art(0, "jin_petals", 3.2, null, 44);
        this.ev(0, Script.Kind.SHOCK, 7.0, null, 0, null);
        this.rumble(0, 1.8, 14);
        this.cue(0, "jin_hilt", 0.95);
        this.cue(1, "jin_crash", 1.1);
    }

    private void mountain() {
        this.cut(5).clip("j_wall", 0.0, 3.0).v(v(0.0), pt(0, 2.2, 0.0, 0.0), IN, 0.0).pose(Script.Pose.STAND);
        this.title();
        this.cue(0, "jin_wind", 0.8);
        this.cut(8).v(pt(0, 2.2, 0.0, 0.0), pt(0, 3.6, 0.0, 0.0), OUT, 0.2).clip("j_wall", 3.0, 11.0).pose(Script.Pose.HURT);
        this.art(0, "jin_wall", 3.0, null, 13);
        this.slam(0, 0.05, 1.3);
        this.ev(0, Script.Kind.SHOCK, 3.4, null, 2, null);
        this.cue(0, "jin_wall", 1.0);
        double x = 3.6;
        String[] clip = new String[]{"slash4", "slash1", "slash2", "slash3"};
        int[] on = new int[]{5, 4, 4, 7};
        char[] kind = new char[]{'U', 'R', 'L', 'O'};

        for (int i = 0; i < 4; i++) {
            this.cut(10)
                .a(pt(0, i == 0 ? 0.0 : x - 1.9, 0.0, 0.0), pt(0, x - 1.6 + 0.0, 0.0, 0.0), IO, 0.0)
                .v(pt(0, x, 0.0, 0.0), pt(0, x + 1.2, 0.0, 0.0), IN, 0.0)
                .clip(clip[i], (double)Math.max(0, on[i] - 5), (double)(on[i] + 5))
                .pose(i % 2 == 0 ? Script.Pose.HURT : Script.Pose.SLUMP);
            x++;
            this.cutHim(5, kind[i], 1.2, 0.05, 1.3, 0.92 - 0.03 * (double)i);
            this.art(5, "jin_petals", 0.8, null, 14);
            this.ev(5, Script.Kind.SHOCK, 2.4, null, 2, null);
            if (i == 3) {
                this.boom(5, 1.8, pt(0, x, 0.0, 0.0));
                this.art(5, "jin_thorns", 2.0, null, 12);
                this.cue(5, "jin_hilt", 0.8);
            }
        }

        this.go(4, pt(0, x - 1.15, 0.0, 0.0), OUT, 0.0).clip("j_palm", 0.0, 4.0).pose(Script.Pose.SLUMP);
        this.cut(15).v(pt(0, x, 0.0, 0.0), w(0.0), OUT, 1.4).clip("j_palm", 4.0, 14.0).pose(Script.Pose.TUMBLE, 1.5).drill().lines(1.0);
        this.slam(0, 0.12, 2.0);
        this.ev(0, Script.Kind.SHOCK, 4.5, null, 2, null);
        this.art(0, "jin_ice", 8.0, null, 18);
        this.cue(0, "jin_hilt", 0.75);
        this.cue(1, "jin_crash", 1.15);
        this.cut(11)
            .a(pt(0, x - 1.15, 0.0, 0.0), w(-5.0), IO, 0.0)
            .clip("j_dash", 0.0, 15.0)
            .v(w(0.0), w(0.5, -0.3), OUT, 0.0)
            .pose(Script.Pose.LIE)
            .lines(0.7);
        this.boom(0, 2.8, w(0.0));
        this.art(0, "jin_wake", 1.0, null, 11);
        this.rumble(0, 1.1, 9);
        this.cut(9).a(w(-5.0), w(-1.7, 1.8), L, 2.6).clip("j_fall", 1.5, 10.5).pose(Script.Pose.RISE);
        this.cue(0, "jin_wind", 0.75);
        this.cut(8).a(w(-1.7, 1.8), w(-1.7), OUT, 0.0).clip("j_fall", 10.5, 17.0).pose(Script.Pose.LIE);
        this.slam(0, 0.12, 2.0);
        this.art(0, "jin_cut_O", 1.5, null, 9);
        this.art(0, "jin_thorns", 3.4, w(0.0), 14);
        this.boom(0, 3.4, w(0.0));
        this.cue(0, "jin_wall", 0.8);
        this.cut(4).clip("j_rise", 0.0, 3.0).pose(Script.Pose.SLUMP);
        this.cut(12).v(w(0.0), w(0.8, 7.4), OUT, 0.0).clip("j_rise", 3.0, 7.0).a(w(-1.7)).pose(Script.Pose.RISE).lines(0.6);
        this.slam(0, 0.08, 1.6);
        this.art(0, "jin_cut_U", 1.7, null, 9);
        this.art(0, "jin_ice", 6.0, null, 24);
        this.art(0, "jin_gale", 3.0, w(0.0), 14);
        this.cue(0, "jin_whirl", 0.75);
        this.cut(9).a(w(-1.7), w(-0.9, 9.6), OUT, 0.0).v(w(0.8, 7.4), w(0.8, 7.9), OUT, 0.0).clip("j_fall", 0.0, 8.0).pose(Script.Pose.HURT);
        this.art(0, "jin_wake", 1.0, null, 9);
        this.cue(0, "jin_wind", 0.65);
        this.cut(9).a(w(-0.9, 9.6)).clip("j_fall", 7.0, 10.0).pose(Script.Pose.HURT);
        this.art(0, "jin_storm", 4.6, null, 10);
        this.art(0, "jin_sigil", 5.0, w(0.0), 22);
        this.cue(0, "jin_snow", 0.65);
        this.cut(5).a(w(-0.9, 9.6), w(-1.8), IN, 0.0).v(w(0.8, 7.9), w(0.0), IN, 0.0).clip("j_fall", 10.3, 12.0).pose(Script.Pose.FALL, 1.0).drill().lines(1.0);
        this.art(0, "jin_cut_O", 2.1, null, 10);
        this.slam(0, 0.12, 2.0);
        this.cut(14).v(w(0.0), w(0.0, -0.9), OUT, 0.0).clip("j_fall", 12.0, 18.0).pose(Script.Pose.LIE);
        this.ev(0, Script.Kind.FINAL, 6.5, w(0.0), 0, null);
        this.flip(0, 1);
        this.art(0, "jin_thorns", 6.5, w(0.0), 26);
        this.art(0, "jin_ice", 11.0, null, 30);
        this.art(0, "jin_petals", 3.4, w(0.0, 1.0), 34);
        this.ev(1, Script.Kind.SHOCK, 13.0, pt(2, 0.0, 0.4, 0.0), 0, null);
        this.rumble(0, 2.5, 26);
        this.cue(0, "jin_crash", 0.72);
        this.cue(1, "jin_wall", 0.65);
    }

    private void shadows() {
        this.cut(9).clip("j_seal", 8.0, 17.0).pose(Script.Pose.STAND);
        this.title();
        this.art(0, "jin_sigil", 5.5, pt(0), 26);
        this.cue(0, "jin_snow", 0.7);
        this.cut(9).clip("j_seal", 18.0, 27.0).pose(Script.Pose.HURT);
        this.art(0, "jin_pool", 7.0, null, 40);
        this.art(0, "jin_spirit", 2.8, null, 42);
        this.art(2, "jin_bind", 1.0, null, 26);
        this.hit(3, 0.05);
        this.ev(0, Script.Kind.SHOCK, 7.0, pt(0, 0.0, 0.1, 0.0), 0, null);
        this.rumble(0, 1.1, 10);
        this.cue(0, "jin_shadow", 0.9);
        this.cut(6).a(pt(0), v(-2.0), IN, 0.0).clip("j_dash", 0.0, 6.0).pose(Script.Pose.HELD).lines(0.6);
        this.art(0, "jin_wake", 1.0, null, 34);
        double turn = 0.0;
        String[] clip = new String[]{"slash1", "slash2", "slash3", "slash4"};
        int[] on = new int[]{4, 4, 7, 5};
        char[] kind = new char[]{'A', 'R', 'S', 'L'};
        double[][] at = new double[][]{{-2.0, 0.0}, {0.4, 2.0}, {2.0, -0.5}, {-0.5, -2.0}, {-1.9, 0.4}};

        for (int i = 0; i < 4; i++) {
            this.cut(9)
                .a(v(at[i][0], 0.0, at[i][1]), v(at[i + 1][0], 0.0, at[i + 1][1]), IO, 0.0)
                .clip(clip[i], (double)(on[i] - 4), (double)(on[i] + 5))
                .pose(Script.Pose.HELD)
                .lines(0.4);
            this.cutHim(4, kind[i], 1.1, 0.04, 1.0, 1.1 - 0.05 * (double)i);
            this.art(5, "jin_echo", (double)(2 + i), null, 8 + i % 2);
            this.hit(7, 0.025);
            this.ev(7, Script.Kind.SPARKS, 0.8);
            if (i % 2 == 0) {
                this.cue(6, "jin_cut", 0.8);
            } else {
                this.cue(4, "jin_shadow", 1.35);
            }
        }

        this.go(6, v(-1.5, 0.0, 0.2), OUT, 0.0).clip("burst", 0.0, 6.0).pose(Script.Pose.SLUMP);
        this.art(3, "jin_gale", 4.2, v(0.0), 22);
        this.cut(6).clip("burst", 6.0, 12.0).v(v(0.0), v(0.2, 1.6, 0.0), OUT, 0.0).pose(Script.Pose.RISE);
        this.cut(9).clip("burst", 12.0, 20.0).v(v(0.2, 1.6, 0.0), v(0.4, 4.2, 0.0), OUT, 0.0).pose(Script.Pose.RISE, 0.5);

        for (int ix = 0; ix < 3; ix++) {
            int t = -6 + ix * 6;
            this.hit(t, 0.05);
            this.art(t, "jin_cut_G", 1.35, null, 8);
            this.ev(t, Script.Kind.SHOCK, (double)(3 + ix), null, 0, null);
            this.cue(t, "jin_whirl", 1.05 - 0.08 * (double)ix);
            this.rumble(t, 0.8, 5);
        }

        this.art(0, "jin_thorns", 3.4, v(0.0), 13);
        double[][] sky = new double[][]{{-1.5, 0.0, 0.2}, {-0.9, 4.4, 1.3}, {1.9, 5.2, 0.6}, {0.2, 5.6, -1.6}};

        for (int ix = 0; ix < 3; ix++) {
            this.cut(8)
                .a(v(sky[ix][0], sky[ix][1], sky[ix][2]), v(sky[ix + 1][0], sky[ix + 1][1], sky[ix + 1][2]), IO, 0.0)
                .v(v(0.4, 4.2 + 0.2 * (double)ix, 0.0), v(0.4, 4.4 + 0.2 * (double)ix, 0.0), L, 0.0)
                .clip(ix == 1 ? "slash3" : (ix == 0 ? "slash1" : "slash4"), ix == 1 ? 3.0 : 0.0, ix == 1 ? 11.0 : 8.0)
                .pose(Script.Pose.HURT)
                .lines(0.5);
            this.cutHim(4, (char)(ix == 1 ? 'S' : (ix == 0 ? 'A' : 'L')), 1.15, 0.04, 1.1, 1.2);
            this.art(4, "jin_petals", 1.2, null, 20);
            this.art(0, "jin_wake", 1.0, null, 8);
        }

        this.cut(5).a(v(0.2, 5.6, -1.6), v(-0.9, 6.4, 0.0), OUT, 0.0).clip("smash", 6.0, 12.0).pose(Script.Pose.HURT);
        this.cue(0, "jin_wind", 0.85);
        this.cut(8)
            .a(v(-0.9, 6.4, 0.0), v(-1.4), IN, 0.0)
            .v(v(0.4, 4.8, 0.0), v(2.0), IN, 0.0)
            .clip("smash", 13.0, 17.0)
            .pose(Script.Pose.FALL, 1.5)
            .drill()
            .lines(1.0);
        this.art(0, "jin_cut_O", 1.6, null, 9);
        this.slam(0, 0.1, 1.8);
        this.cue(0, "jin_shadow", 1.2);
        this.cut(6).v(v(2.0), v(2.2, -0.2, 0.0), OUT, 0.0).clip("ultimate", 8.0, 14.0).pose(Script.Pose.LIE);
        this.boom(0, 3.0, v(2.0));
        this.art(0, "jin_pool", 9.0, v(2.0), 40);
        this.rumble(0, 1.4, 12);
        this.cue(0, "jin_crash", 1.0);
        this.cut(9).clip("ultimate", 14.0, 23.0).pose(Script.Pose.HELD).v(v(2.0, -0.2, 0.0), v(2.0, 1.3, 0.0), IO, 0.0);
        this.art(0, "jin_spirit", 3.4, null, 24);
        this.art(0, "jin_bind", 1.0, null, 17);
        this.art(0, "jin_sigil", 7.0, v(2.0), 26);
        this.cue(0, "jin_shadow", 0.65);
        this.cut(5).clip("ultimate", 23.0, 28.0).a(v(-1.4), v(0.3), IO, 0.0).pose(Script.Pose.HELD);
        this.hit(0, 0.1);
        this.art(0, "jin_cut_G", 1.8, null, 9);
        this.art(0, "jin_echo", 6.0, null, 8);
        this.cue(0, "jin_whirl", 0.8);
        this.cut(14).clip("ultimate", 28.0, 38.0).v(v(2.0, 1.3, 0.0), v(2.0), IN, 0.0).pose(Script.Pose.LIE);
        this.ev(0, Script.Kind.FINAL, 5.5, v(2.0), 0, null);
        this.flip(0, 1);
        this.art(0, "jin_cut_G", 2.4, null, 10);
        this.art(0, "jin_thorns", 7.5, v(2.0), 24);
        this.art(0, "jin_lines", 5.0, null, 14);
        this.art(0, "jin_gale", 8.0, v(2.0), 16);
        this.art(0, "jin_petals", 4.0, v(2.0, 0.6, 0.0), 40);
        this.ev(1, Script.Kind.SHOCK, 12.0, v(2.0, 0.4, 0.0), 0, null);
        this.rumble(0, 2.3, 24);
        this.cue(0, "jin_crash", 0.78);
        this.cue(1, "jin_shadow", 0.7);
    }

    private void snowGrip() {
        double near = this.form == 61 ? 1.35 : 1.8;
        if (this.form == 62) {
            this.cut(6).clip("j_seal", 13.0, 18.0).pose(Script.Pose.STAND);
            this.cue(0, "jin_shadow", 1.15);
            this.cut(12).clip("j_seal", 18.0, 27.0).v(v(0.0), v(0.0, 0.7, 0.0), IO, 0.0).pose(Script.Pose.HELD);
            this.art(-3, "jin_pool", 3.0, v(0.0), 24);
            this.art(0, "jin_bind", 1.0, null, 20);
            this.hit(2, 0.08);
            this.hit(8, 0.06);
            this.rumble(2, 0.5, 8);
            this.cut(7).a(pt(0), v(-1.7), IN, 0.0).clip("signature", 7.0, 11.0).pose(Script.Pose.HELD);
            this.art(0, "jin_wake", 1.0, null, 7);
            this.cut(6).clip("signature", 12.0, 18.0).pose(Script.Pose.HURT);
            this.hit(0, 0.12);
            this.art(0, "jin_cut_S", 1.2, null, 8);
            this.art(0, "jin_echo", 4.0, null, 8);
            this.cue(0, "jin_whirl", 1.15);
            this.sent(10, 8.0, 0.8, 0.6, 1.8);
            this.art(-4, "jin_cut_G", 1.4, null, 8);
            this.cue(-4, "jin_crash", 1.2);
        } else {
            this.cut(6).clip("grip", 0.0, 6.0).pose(Script.Pose.STAND);
            this.cue(1, "jin_snow", this.form == 60 ? 1.15 : 0.85);
            this.cut(5).clip("grip", 6.0, this.form == 61 ? 9.0 : 9.6).v(v(0.0), pt(0, near, 0.15, 0.0), IN, 0.4).pose(Script.Pose.FLY).lines(0.4);
            this.hit(0, 0.06);
            this.art(0, "jin_wake", 1.0, null, 3);
            if (this.form == 61) {
                this.cut(6).clip("j_palm", 0.0, 4.0).pose(Script.Pose.HURT);
                this.slam(0, 0.12, 1.2);
                this.cue(0, "jin_hilt", 0.85);
                this.cut(4).clip("j_palm", 4.0, 8.0).v(pt(0, near, 0.15, 0.0), pt(0, near + 0.7, 0.3, 0.0), OUT, 0.0).pose(Script.Pose.HURT);
                this.slam(0, 0.14, 1.6);
                this.ev(0, Script.Kind.SHOCK, 3.0, null, 2, null);
                this.cue(0, "jin_wall", 1.15);
                this.cut(6).clip("slash1", 0.0, 4.0).a(pt(0), pt(0, 0.6, 0.0, 0.0), IO, 0.0).pose(Script.Pose.SLUMP);
                this.sent(10, 9.0, 1.0, 0.6, 2.1);
                this.art(-4, "jin_cut_R", 1.4, null, 8);
                this.art(-4, "jin_ice", 6.0, null, 14);
            } else {
                this.cut(2).clip("grip", 9.6, 11.0).pose(Script.Pose.HURT);
                this.cut(6).clip("grip", 11.0, 14.0).a(pt(0), v(-0.4, 0.0, 1.2), SNAP, 0.0).pose(Script.Pose.HURT);
                this.art(0, "jin_cut_C", 1.2, null, 8);
                this.slam(0, 0.14, 1.2);
                this.cue(0, "jin_draw", 1.15);
                this.cut(5).clip("slash3", 2.0, 7.0).a(v(-0.4, 0.0, 1.2), pt(0, 0.2, 0.0, 0.0), IO, 0.0).pose(Script.Pose.SLUMP);
                this.sent(10, 8.5, 0.9, 0.6, 1.7);
                this.art(-4, "jin_cut_S", 1.3, null, 8);
                this.art(-4, "jin_lines", 2.2, null, 12);
                this.art(-4, "jin_petals", 1.8, null, 26);
            }

            this.cue(-4, "jin_crash", this.form == 61 ? 1.05 : 1.3);
        }
    }

    private void snowTrail() {
        this.fly(7, v(3.4, 1.0, 0.0), 0.7).a(pt(0), v(0.6), IN, 0.0).clip("j_dash", 0.0, 7.0).lines(0.6);
        this.art(0, "jin_wake", 1.0, null, 14);
        this.cue(0, "jin_wind", 1.15);
        if (this.form != 61 && this.variant != 1) {
            for (int i = 0; i < 2; i++) {
                this.cut(7)
                    .a(v(i == 0 ? 0.6 : 2.4, 0.0, i == 0 ? 0.0 : 1.6), v(i == 0 ? 2.4 : 5.6, 0.0, i == 0 ? 1.6 : 1.2), IO, 0.0)
                    .v(v(3.4 + (double)i * 0.8, 1.0 + 0.4 * (double)i, 0.0), v(4.2 + (double)i * 0.8, 1.4 + 0.2 * (double)i, 0.0), OUT, 0.0)
                    .clip(i == 0 ? "slash1" : "slash2", 0.0, 7.0)
                    .pose(Script.Pose.HURT)
                    .lines(0.5);
                this.cutHim(4, (char)(i == 0 ? 'H' : 'A'), 1.1, 0.08, 1.0, 1.1 + 0.1 * (double)i);
                if (this.form == 62) {
                    this.art(5, "jin_echo", 3.0, null, 8);
                }
            }

            this.cut(5).a(v(5.6, 0.0, 1.2), v(3.3), IO, 0.0).clip("slash3", 2.0, 7.0).pose(Script.Pose.HURT);
            this.cut(11).v(v(5.0, 1.6, 0.0), w(0.0), L, 0.5).clip("slash3", 7.0, 14.0).pose(Script.Pose.TUMBLE, 1.5).drill().lines(1.0);
            this.art(0, "jin_cut_S", 1.4, null, 8);
            this.strike(0, 1.2);
            this.cut(12).v(w(0.0), w(0.8, -0.6), OUT, 0.0).pose(Script.Pose.LIE);
            this.crash(w(0.0), 2.8);
            this.art(0, "jin_petals", 1.8, w(0.0, 0.5), 24);
            this.cue(0, "jin_crash", 1.05);
        } else {
            this.cut(7).a(v(0.6), v(2.6, 3.4, 0.0), OUT, 0.4).v(v(3.4, 1.0, 0.0), v(4.2, 1.7, 0.0), OUT, 0.0).clip("j_fall", 3.0, 10.0).pose(Script.Pose.RISE);
            this.cut(6)
                .a(v(2.6, 3.4, 0.0), v(4.6), IN, 0.0)
                .v(v(4.2, 1.7, 0.0), v(6.6), IN, 0.0)
                .clip("j_fall", 10.5, 14.0)
                .pose(Script.Pose.FALL, 1.0)
                .drill()
                .lines(1.0);
            this.art(0, "jin_cut_O", 1.5, null, 8);
            this.strike(0, 1.2);
            this.cue(0, "jin_cut", 0.8);
            this.cut(13).v(v(6.6), v(6.8, -0.6, 0.0), SNAP, 0.0).clip("j_fall", 14.0, 18.0).pose(Script.Pose.LIE);
            this.crash(v(6.6), this.form == 61 ? 3.6 : 2.6);
            this.art(0, "jin_thorns", 2.8, v(6.6), 14);
            this.cue(0, "jin_crash", 0.95);
        }
    }

    private void knife(int t, char kind, double size, double share, double power, double pitch) {
        this.art(Math.max(0, t - 1), "sung_cut_" + kind, size, null, 9);
        this.hit(t, share);
        this.ev(t, Script.Kind.SPARKS, power * 0.8);
        this.rumble(t, 0.35 + power * 0.4, 5);
        this.cue(Math.max(0, t - 1), "sung_cut", pitch);
    }

    private void round(int len, Script.Pt from, Script.Pt to, String clip, double contact, char kind, double size, double share, double pitch, Script.Pose pose) {
        int at = Math.max(1, (int)Math.round((double)len * 0.45));
        this.cut(len).a(from, to, IO, 0.0).clip(clip, Math.max(0.0, contact - (double)at), contact + (double)len - (double)at).pose(pose).lines(0.4);
        this.knife(at, kind, size, share, 1.0, pitch);
        this.art(0, "sung_rush", 1.0, null, Math.max(3, len - 2));
    }

    private void soldier(int t, int kind, String move, Script.Pt at, double slide, int life) {
        this.art(t, "sung_men_" + kind + "_" + move, slide, at, life);
    }

    private void thrown(int len, Script.Pt to, double arc, double power) {
        this.cut(len).v(this.now.victim.b(), to, OUT, arc).pose(Script.Pose.TUMBLE, 1.0).drill().lines(0.6);
        this.ev(0, Script.Kind.SHOCK, 2.0 + power, null, 2, null);
    }

    private void crater(Script.Pt at, double r, double pitch) {
        this.boom(0, r, at);
        this.ev(0, Script.Kind.SHOCK, 3.0 + r, at, 0, null);
        this.rumble(0, 0.6 + r * 0.3, 12);
        this.cue(0, "sung_crash", pitch);
    }

    private void fatal(double r, Script.Pt at, double pitch) {
        this.ev(0, Script.Kind.FINAL, r, at, 0, null);
        this.flip(0, 1);
        this.ev(1, Script.Kind.SHOCK, 7.0 + r, at, 0, null);
        this.rumble(0, 2.3, 24);
        this.cue(0, "sung_impact_heavy", pitch);
        this.cue(1, "sung_crash", pitch * 0.92);
    }

    private void hunter() {
        switch (this.form) {
            case 70:
                this.lastStand();
                break;
            case 71:
                this.system();
                break;
            case 72:
                this.deathPoint();
                break;
            case 73:
                this.throne();
                break;
            case 74:
                this.deadWalk();
                break;
            case 75:
                this.iceGrave();
                break;
            case 76:
                this.verdict();
                break;
            case 77:
                this.raid();
                break;
            case 78:
                this.blackHeart();
                break;
            case 79:
                this.eternalNight();
                break;
            case 80:
            default:
                this.lastGate();
                break;
            case 81:
                this.monarchHand();
        }
    }

    private void lastStand() {
        this.cut(9).a(pt(0), v(-1.5), IN, 0.0).clip("s_dash", 0.0, 9.0).pose(Script.Pose.STAND);
        this.title();
        this.art(0, "sung_rush", 1.0, null, 9);
        this.cue(0, "sung_swift", 0.9);
        this.round(9, v(-1.5), v(-1.1), "slash1", 4.0, 'R', 1.0, 0.05, 0.9, Script.Pose.HURT);
        this.round(9, v(-1.1), v(-1.0), "slash2", 4.0, 'L', 1.0, 0.05, 0.95, Script.Pose.HURT);
        this.cut(10).a(v(-1.0), v(-4.6), OUT, 1.1).clip("hurt", 0.0, 8.0).pose(Script.Pose.STAND);
        this.cue(0, "sung_guard", 0.8);
        this.ev(0, Script.Kind.SHOCK, 2.2, v(-1.0, 1.0, 0.0), 2, null);
        this.rumble(0, 0.9, 6);
        this.cut(5).clip("land", 0.0, 6.0).pose(Script.Pose.STAND);
        this.art(0, "sung_smoke", 0.6, v(-4.6), 1);
        this.cut(10).a(v(-4.6), v(-1.4, 0.0, 0.9), IN, 0.0).clip("s_dash", 0.0, 10.0).pose(Script.Pose.STAND).lines(0.6);
        this.cue(0, "sung_swift", 1.05);
        this.art(0, "sung_rush", 1.0, null, 10);
        this.cut(10).a(v(-1.4, 0.0, 0.9), v(1.2, 0.0, 0.7), IO, 0.0).clip("slash4", 0.0, 10.0).pose(Script.Pose.KNEEL);
        this.art(4, "sung_kick", 1.0, null, 7);
        this.slam(5, 0.08, 0.9);
        this.cue(5, "sung_hit", 0.8);
        this.cut(12).a(v(1.2, 0.0, 0.7), v(1.0), OUT, 0.0).clip("slash3", 0.0, 12.0).pose(Script.Pose.SLUMP);
        this.knife(7, 'O', 1.2, 0.08, 1.2, 0.8);
        this.ev(7, Script.Kind.SHOCK, 2.4, null, 2, null);
        this.cut(22).v(v(0.0), v(-1.6), L, 0.0).a(v(1.0), v(-0.6), L, 0.0).clip("flurry", 0.0, 22.0).pose(Script.Pose.HURT).lines(0.4);
        char[] k = new char[]{'R', 'L', 'O', 'T', 'R', 'O'};

        for (int i = 0; i < 6; i++) {
            this.knife(4 + 3 * i, k[i], 1.0, 0.04, 0.9, 0.9 + 0.05 * (double)i);
        }

        this.cut(9).a(v(-0.6), v(0.5), OUT, 0.0).clip("slash1", 4.0, 9.0).pose(Script.Pose.SLUMP);
        this.cut(12).a(v(0.5), v(-0.5, 0.9, 0.0), IN, 1.6).clip("smash", 2.0, 13.0).pose(Script.Pose.KNEEL).lines(0.8);
        this.cue(0, "sung_swift", 0.8);
        this.art(0, "sung_rush", 1.0, null, 11);
        this.art(11, "sung_cut_O", 1.7, null, 10);
        this.cut(12).a(v(-0.5, 0.9, 0.0), v(-0.6), IN, 0.0).v(v(-1.6), v(-1.7, -0.2, 0.0), OUT, 0.0).clip("smash", 13.0, 21.0).pose(Script.Pose.LIE);
        this.fatal(2.2, v(-1.7), 0.95);
        this.art(0, "sung_line", 3.4, null, 14);
        this.art(0, "sung_star", 1.0, v(-1.7), 8);
    }

    private void system() {
        this.cut(6).clip("signature", 0.0, 6.0).pose(Script.Pose.STAND);
        this.title();
        this.art(0, "sung_window", 1.1, null, 14);
        this.cue(0, "sung_system", 1.0);
        this.cut(6).a(pt(0), v(-1.6), IN, 0.0).clip("s_dash", 0.0, 6.0).pose(Script.Pose.STAND).lines(0.7);
        this.art(0, "sung_rush", 1.0, null, 6);
        this.cue(0, "sung_swift", 1.15);
        this.art(3, "sung_dungeon", 5.0, v(0.0), 60);
        double[][] at = new double[][]{{-1.6, 0.0}, {-0.3, 1.6}, {1.6, 0.3}, {0.2, -1.6}, {-1.5, -0.3}};
        this.round(8, v(at[0][0], 0.0, at[0][1]), v(at[1][0], 0.0, at[1][1]), "slash1", 4.0, 'T', 1.0, 0.05, 1.1, Script.Pose.HURT);
        this.round(8, v(at[1][0], 0.0, at[1][1]), v(at[2][0], 0.0, at[2][1]), "slash2", 4.0, 'L', 1.1, 0.04, 1.15, Script.Pose.SLUMP);
        this.round(9, v(at[2][0], 0.0, at[2][1]), v(at[3][0], 0.0, at[3][1]), "slash5", 9.0, 'S', 1.2, 0.05, 1.05, Script.Pose.HURT);
        this.round(8, v(at[3][0], 0.0, at[3][1]), v(at[4][0], 0.0, at[4][1]), "slash1", 4.0, 'T', 1.0, 0.05, 1.2, Script.Pose.HURT);
        this.go(9, v(-3.6, 0.5, 0.0), OUT, 0.6).clip("s_throw", 0.0, 11.0).pose(Script.Pose.SLUMP);
        this.art(2, "sung_knives", 1.0, null, 7);
        this.art(6, "sung_knives", 2.0, null, 6);
        this.cue(2, "sung_pierce", 1.3);
        this.hit(5, 0.03);
        this.cue(6, "sung_pierce", 1.4);
        this.go(5, v(-1.1), IN, 0.0).clip("s_dash", 0.0, 5.0).pose(Script.Pose.HURT).lines(0.9);
        this.art(0, "sung_rush", 1.0, null, 5);
        this.cut(3).clip("s_rise", 0.0, 3.0).pose(Script.Pose.SLUMP);
        this.go(10, v(0.2, 5.2, 0.0), OUT, 0.0).v(v(0.0), v(1.2, 5.6, 0.0), OUT, 0.0).clip("s_rise", 3.0, 13.0).pose(Script.Pose.RISE).lines(0.6);
        this.art(0, "sung_kick", 1.3, null, 7);
        this.slam(0, 0.07, 1.2);
        this.cue(0, "sung_hit", 0.85);
        this.cue(1, "sung_swift", 1.0);
        this.cut(12)
            .a(v(0.2, 5.2, 0.0), v(0.3, 5.9, 0.0), L, 0.0)
            .v(v(1.2, 5.6, 0.0), v(1.6, 6.0, 0.0), L, 0.0)
            .clip("s_flurry", 0.0, 12.0)
            .pose(Script.Pose.HURT)
            .lines(0.5);

        for (int i = 0; i < 6; i++) {
            this.knife(1 + 2 * i, "RLTRLO".charAt(i), 1.05, 0.025, 0.9, 1.1 + 0.05 * (double)i);
        }

        this.cut(7).a(v(0.3, 5.9, 0.0), v(1.0, 7.2, 0.0), OUT, 0.0).clip("s_fall", 0.0, 8.0).pose(Script.Pose.FALL);
        this.cut(5)
            .a(v(1.0, 7.2, 0.0), v(1.6), IN, 0.0)
            .v(v(1.6, 6.0, 0.0), v(3.0), IN, 0.0)
            .clip("s_fall", 8.0, 12.0)
            .pose(Script.Pose.FALL, 1.0)
            .drill()
            .lines(1.0);
        this.art(0, "sung_cut_O", 1.5, null, 9);
        this.slam(0, 0.1, 1.6);
        this.cut(8).v(v(3.0), v(3.2, -0.2, 0.0), OUT, 0.0).clip("s_fall", 12.0, 18.0).pose(Script.Pose.LIE);
        this.crater(v(3.0), 2.6, 1.05);
        this.go(8, v(-1.6), OUT, 0.7).clip("s_after", 13.0, 6.0).pose(Script.Pose.KNEEL);
        this.art(0, "sung_window", 0.9, v(1.0, 2.0, -1.4), 16);
        this.cue(0, "sung_system", 1.3);
        this.cut(4).a(v(-1.6), v(2.2), IN, 0.0).clip("s_pass", 0.0, 3.0).lines(1.0);
        this.art(0, "sung_rush", 1.0, null, 4);
        this.cut(14).a(v(2.2), v(6.6), SNAP, 0.0).clip("s_pass", 3.0, 14.0).pose(Script.Pose.SLUMP).away();
        this.art(0, "sung_cut_S", 1.7, null, 10);
        this.art(0, "sung_line", 7.0, null, 18);
        this.art(1, "sung_lines", 3.0, null, 13);
        this.cue(0, "sung_cut", 0.85);
        this.ev(4, Script.Kind.FINAL, 3.0, v(3.0), 0, null);
        this.flip(4, 1);
        this.rumble(4, 1.8, 14);
        this.art(4, "sung_petals", 2.6, v(3.0, 0.8, 0.0), 30);
        this.cue(4, "sung_impact_heavy", 1.0);
    }

    private void deathPoint() {
        this.cut(6).clip("signature", 0.0, 5.0).pose(Script.Pose.STAND);
        this.title();
        this.art(1, "sung_smoke", 1.3, pt(0, 0.0, 0.4, 0.0), 1);
        this.cue(2, "sung_gate", 1.4);
        this.cut(4).a(pt(0), v(0.2, 0.0, -2.0), SNAP, 0.0).clip("s_dash", 0.0, 4.0).pose(Script.Pose.STAND);
        this.ev(0, Script.Kind.VANISH, 0.9, pt(0, 0.0, 1.0, 0.0), 0, null);
        this.cue(0, "sung_swift", 1.35);
        double[][] at = new double[][]{{0.2, -2.0}, {1.7, 0.6}, {-0.8, 1.7}, {-1.6, -0.8}, {1.3, -1.3}, {1.7, 0.3}};
        String[] clip = new String[]{"slash1", "slash2", "slash4", "slash1", "slash3"};
        double[] on = new double[]{4.0, 4.0, 5.0, 4.0, 7.0};

        for (int i = 0; i < 5; i++) {
            this.round(
                i == 4 ? 9 : 7,
                v(at[i][0], 0.0, at[i][1]),
                v(at[i + 1][0], 0.0, at[i + 1][1]),
                clip[i],
                on[i],
                "RLURS".charAt(i),
                1.1,
                0.04,
                1.15 + 0.05 * (double)i,
                i % 2 == 0 ? Script.Pose.HURT : Script.Pose.SLUMP
            );
            if (i > 0) {
                this.art(1, "sung_echo", 1.0, null, 7);
            }

            if (i % 2 == 1) {
                this.art(3, "sung_petals", 0.7, null, 16);
            }
        }

        this.cut(6).a(v(1.7, 0.0, 0.3), v(3.4, 0.0, 1.4), OUT, 0.0).clip("dodge_back", 0.0, 6.0).pose(Script.Pose.SLUMP);
        this.art(0, "sung_smoke", 1.0, v(1.7, 0.4, 0.3), 1);
        this.cut(10).a(v(3.4, 0.0, 1.4), v(3.4, 0.0, -1.6), IO, 0.5).clip("s_throw", 1.0, 11.0).pose(Script.Pose.HURT);
        this.art(1, "sung_knives", 3.0, null, 7);
        this.hit(5, 0.05);
        this.art(6, "sung_knives", 3.0, null, 7);
        this.hit(9, 0.05);
        this.cue(1, "sung_pierce", 1.2);
        this.cue(6, "sung_pierce", 1.35);
        this.ev(5, Script.Kind.SPARKS, 1.0);
        this.cut(5).a(v(3.4, 0.0, -1.6), v(1.0), IN, 0.0).clip("s_dash", 0.0, 5.0).pose(Script.Pose.KNEEL).lines(0.8);
        this.art(0, "sung_rush", 1.0, null, 5);
        this.cut(12).a(v(1.0), v(0.9), L, 0.0).clip("s_flurry", 0.0, 12.0).v(v(0.0), v(-1.0), L, 0.0).pose(Script.Pose.HURT).lines(0.4);

        for (int i = 0; i < 6; i++) {
            this.knife(1 + 2 * i, "RLSULO".charAt(i), 1.05, 0.03, 0.9, 1.2 + 0.05 * (double)i);
        }

        this.cut(9).a(v(0.9), v(-0.7, 2.4, 0.0), OUT, 0.6).clip("s_rise", 3.0, 12.0).pose(Script.Pose.SLUMP);
        this.cue(0, "sung_swift", 1.2);
        this.art(0, "sung_grave", 3.0, v(-1.0), 34);
        this.cut(7).a(v(-0.7, 2.4, 0.0), v(-2.4), IN, 0.0).clip("s_fall", 9.0, 14.0).pose(Script.Pose.HURT);
        this.art(1, "sung_cut_O", 1.3, null, 8);
        this.hit(2, 0.07);
        this.cue(1, "sung_cut", 0.9);
        this.ev(2, Script.Kind.SHOCK, 2.6, null, 0, null);
        this.cut(6).a(v(-2.4), v(-3.4), OUT, 0.0).clip("lunge", 0.0, 3.0).pose(Script.Pose.KNEEL);
        this.cue(0, "sung_gate", 1.6);
        this.cut(3).a(v(-3.4), v(-1.8), IN, 0.0).clip("lunge", 3.0, 6.0).pose(Script.Pose.HURT).lines(1.0);
        this.art(0, "sung_rush", 1.0, null, 3);
        this.cut(13).a(v(-1.8), v(3.2), SNAP, 0.0).clip("s_pass", 3.0, 14.0).pose(Script.Pose.SLUMP).away();
        this.art(0, "sung_cut_T", 1.8, null, 9);
        this.art(0, "sung_line", 8.0, null, 20);
        this.hit(0, 0.1);
        this.cue(0, "sung_pierce", 0.9);
        this.ev(5, Script.Kind.END, 1.0);
        this.flip(5, 1);
        this.art(5, "sung_lines", 4.0, null, 14);
        this.art(5, "sung_petals", 3.0, null, 34);
        this.ev(5, Script.Kind.SHOCK, 6.0, null, 0, null);
        this.rumble(5, 1.8, 14);
        this.cue(5, "sung_impact_heavy", 1.05);
    }

    private void throne() {
        this.cut(6).a(pt(0), v(-1.5), IN, 0.0).clip("s_dash", 0.0, 6.0).pose(Script.Pose.STAND).lines(0.7);
        this.title();
        this.art(0, "sung_rush", 1.0, null, 6);
        this.art(0, "sung_star", 1.0, v(0.0), 9);
        this.cue(0, "sung_gate", 0.9);
        this.cut(10).a(v(-1.5), v(-1.0), OUT, 0.0).clip("slash3", 0.0, 10.0).v(v(0.0), v(1.6), OUT, 0.0).pose(Script.Pose.HURT);
        this.art(6, "sung_kick", 1.4, null, 7);
        this.slam(7, 0.06, 1.2);
        this.cue(7, "sung_hit", 0.85);
        this.go(9, v(0.5), IO, 0.0).v(v(1.6), v(2.4), OUT, 0.0).clip("slash1", 0.0, 9.0).pose(Script.Pose.SLUMP);
        this.knife(4, 'L', 1.1, 0.05, 1.0, 1.0);
        this.go(9, v(1.2, 0.0, 1.2), IO, 0.0).clip("slash2", 0.0, 9.0).pose(Script.Pose.HURT);
        this.knife(4, 'R', 1.1, 0.05, 1.0, 1.05);
        this.go(8, v(3.6, 0.0, 1.0), IO, 0.0).clip("dodge_left", 0.0, 8.0).pose(Script.Pose.STAND);
        this.art(0, "sung_rush", 1.0, null, 8);
        this.go(9, v(3.4), IO, 0.0).clip("slash4", 0.0, 9.0).pose(Script.Pose.HURT).v(v(2.4), v(1.8, 0.6, 0.0), OUT, 0.0);
        this.art(4, "sung_kick", 1.5, null, 7);
        this.slam(5, 0.07, 1.3);
        this.cue(5, "sung_impact_heavy", 1.25);
        this.go(6, v(2.6), IN, 0.0).clip("s_dash", 0.0, 6.0).pose(Script.Pose.HURT);
        this.go(20, v(1.4), L, 0.0).v(v(1.8, 0.6, 0.0), v(0.1), L, 0.0).clip("flurry", 0.0, 20.0).pose(Script.Pose.HURT).lines(0.5);
        char[] k = new char[]{'R', 'K', 'L', 'K', 'T', 'O'};

        for (int i = 0; i < 6; i++) {
            if (k[i] == 'K') {
                this.art(3 + 3 * i, "sung_kick", 1.0, null, 7);
                this.hit(4 + 3 * i, 0.03);
                this.cue(4 + 3 * i, "sung_hit", 1.0 + 0.04 * (double)i);
                this.rumble(4 + 3 * i, 0.7, 4);
            } else {
                this.knife(4 + 3 * i, k[i], 1.05, 0.03, 0.9, 1.0 + 0.04 * (double)i);
            }
        }

        this.cut(3).clip("s_rise", 0.0, 3.0).pose(Script.Pose.SLUMP);
        this.go(10, v(0.7, 5.6, 0.0), OUT, 0.0).v(v(0.1), v(-0.4, 6.0, 0.0), OUT, 0.0).clip("s_rise", 3.0, 13.0).pose(Script.Pose.RISE).lines(0.6);
        this.art(0, "sung_kick", 1.6, null, 8);
        this.art(0, "sung_gale", 2.6, v(0.0), 12);
        this.slam(0, 0.07, 1.4);
        this.cue(0, "sung_impact_heavy", 1.1);
        this.cut(8).a(v(0.7, 5.6, 0.0), v(0.6, 6.6, 0.0), OUT, 0.0).clip("slash5", 3.0, 11.0).pose(Script.Pose.HURT);
        this.knife(6, 'S', 1.3, 0.05, 1.1, 0.95);
        this.cut(6).clip("s_fall", 3.0, 9.0).a(v(0.6, 6.6, 0.0), v(0.4, 7.6, 0.0), OUT, 0.0).pose(Script.Pose.FALL);
        this.art(0, "sung_star", 1.0, v(-0.4), 14);
        this.cue(0, "sung_storm", 1.1);
        this.cut(5)
            .a(v(0.4, 7.6, 0.0), v(0.6), IN, 0.0)
            .v(v(-0.4, 6.0, 0.0), v(-0.6), IN, 0.0)
            .clip("s_fall", 9.0, 12.0)
            .pose(Script.Pose.FALL, 1.0)
            .drill()
            .lines(1.0);
        this.art(0, "sung_cut_O", 1.7, null, 9);
        this.slam(0, 0.1, 1.6);
        this.cut(14).v(v(-0.6), v(-0.6, -0.5, 0.0), OUT, 0.0).clip("s_fall", 12.0, 18.0).pose(Script.Pose.LIE);
        this.fatal(4.0, v(-0.6), 0.9);
        this.art(0, "sung_star", 1.0, v(-0.6), 14);
        this.art(0, "sung_petals", 3.0, v(-0.6, 0.6, 0.0), 34);
        this.art(0, "sung_gale", 5.0, v(-0.6), 15);
    }

    private void deadWalk() {
        this.cut(6).clip("s_arise", 4.0, 10.0).pose(Script.Pose.STAND);
        this.title();
        this.art(0, "sung_grave", 4.6, null, 60);
        this.cue(0, "sung_gate", 0.75);
        this.cut(8).clip("s_arise", 10.0, 18.0).pose(Script.Pose.HURT);
        this.art(1, "sung_hands", 2.4, v(0.0), 26);
        this.art(3, "sung_pillars", 3.4, v(0.0), 18);
        this.hit(4, 0.04);
        this.ev(3, Script.Kind.SHOCK, 8.0, pt(0, 0.0, 0.1, 0.0), 0, null);
        this.rumble(3, 1.2, 12);
        this.cue(3, "sung_arise", 1.0);
        this.soldier(1, 83, "slash3", v(-0.6, 0.0, 3.0), 1.4, 28);
        this.cut(18).clip("s_after", 0.0, 13.0).pose(Script.Pose.HELD).a(pt(0), v(-3.0), IO, 0.0);
        this.hit(0, 0.04);
        this.hit(4, 0.03);
        this.hit(9, 0.05);

        for (int i = 0; i < 3; i++) {
            this.ev(i == 0 ? 0 : (i == 1 ? 4 : 9), Script.Kind.SPARKS, 1.0);
            this.cue(i == 0 ? 0 : (i == 1 ? 4 : 9), "sung_cut", 0.9 + 0.08 * (double)i);
        }

        this.soldier(2, 87, "slash3", v(3.4, 0.0, -0.4), 1.6, 28);
        this.cut(6).v(v(0.0), v(-0.4), OUT, 0.0).clip("s_dash", 0.0, 6.0).a(v(-3.0), v(-1.6), IN, 0.0).pose(Script.Pose.HURT).lines(0.6);
        this.slam(1, 0.06, 1.5);
        this.cue(1, "sung_impact_heavy", 0.95);
        this.round(8, v(-1.6), v(-0.6, 0.0, 1.6), "slash1", 4.0, 'R', 1.1, 0.04, 1.05, Script.Pose.HURT);
        this.round(8, v(-0.6, 0.0, 1.6), v(1.4, 0.0, 0.6), "slash2", 4.0, 'r', 1.1, 0.04, 1.1, Script.Pose.SLUMP);
        this.round(11, v(1.4, 0.0, 0.6), v(1.2, 0.0, -0.8), "slash3", 7.0, 'X', 1.2, 0.06, 0.95, Script.Pose.HURT);
        this.soldier(0, 86, "slash2", v(-3.0), 1.0, 18);
        this.go(9, v(3.2), OUT, 0.8).clip("s_hand", 0.0, 9.0).pose(Script.Pose.HURT);
        this.art(2, "sung_hands", 2.0, null, 24);
        this.slam(5, 0.08, 1.8);
        this.cue(5, "sung_crash", 1.0);
        this.cut(9).clip("s_hand", 9.0, 18.0).v(v(-0.4), v(-0.2, 3.2, 0.0), IO, 0.0).pose(Script.Pose.HELD);
        this.art(0, "sung_authority", 1.3, null, 14);
        this.cue(0, "sung_storm", 1.2);
        this.cut(5).clip("s_hand", 18.0, 23.0).v(v(-0.2, 3.2, 0.0), v(0.0), IN, 0.0).pose(Script.Pose.FALL, 1.0).lines(0.8);
        this.cut(5).clip("s_hand", 23.0, 27.0).v(v(0.0), v(0.0, -0.2, 0.0), OUT, 0.0).pose(Script.Pose.LIE);
        this.slam(0, 0.09, 1.6);
        this.crater(v(0.0), 2.4, 0.95);
        this.cut(9).a(v(3.2), v(2.6), IO, 0.0).clip("s_arise", 7.0, 16.0).pose(Script.Pose.KNEEL);
        this.art(0, "sung_pillars", 3.6, v(0.0), 18);
        this.art(0, "sung_grave", 5.0, v(0.0), 34);
        this.soldier(0, 83, "slash1", v(0.0, 0.0, 2.6), 0.6, 18);
        this.soldier(1, 87, "slash1", v(0.0, 0.0, -2.7), 0.6, 20);
        this.soldier(2, 88, "slash1", v(-3.6, 0.0, 0.4), 0.0, 20);
        this.cue(0, "sung_arise", 0.85);
        this.hit(5, 0.04);
        this.cut(4).a(v(2.6), v(1.4), IN, 0.0).clip("s_pass", 0.0, 3.0).pose(Script.Pose.HURT).lines(1.0);
        this.hit(1, 0.04);
        this.cut(14).a(v(1.4), v(-3.8), SNAP, 0.0).clip("s_pass", 3.0, 14.0).pose(Script.Pose.SLUMP).away();
        this.art(0, "sung_cut_X", 1.9, null, 10);
        this.hit(0, 0.06);
        this.cue(0, "sung_cut", 0.75);
        this.ev(4, Script.Kind.FINAL, 3.6, v(0.0), 0, null);
        this.flip(4, 1);
        this.art(4, "sung_thorns", 4.4, v(0.0), 20);
        this.art(4, "sung_lines", 3.6, null, 14);
        this.art(4, "sung_smoke", 2.4, v(0.0), 1);
        this.rumble(4, 2.0, 18);
        this.cue(4, "sung_impact_heavy", 0.9);
    }

    private void iceGrave() {
        this.cut(5).clip("smash", 9.0, 14.0).pose(Script.Pose.STAND);
        this.title();
        this.art(3, "sung_ice", 9.0, null, 40);
        this.cue(3, "sung_storm", 1.3);
        this.cut(6).a(pt(0), v(-1.7), IN, 0.0).clip("s_dash", 0.0, 6.0).pose(Script.Pose.HURT).lines(0.7);
        this.hit(0, 0.05);
        this.art(0, "sung_thorns", 1.4, v(0.0), 26);
        this.art(0, "sung_rush", 1.0, null, 6);
        this.art(0, "sung_gale", 5.4, v(0.0), 44);
        this.cue(0, "sung_crash", 1.35);
        double[][] at = new double[][]{{-1.7, 0.4}, {2.4, 0.9}, {-1.9, 1.3}, {1.6, -1.6}, {-1.8, -0.4}};
        char[] k = new char[]{'R', 'l', 'S', 'Y'};
        String[] clip = new String[]{"slash1", "slash2", "slash3", "slash5"};
        double[] on = new double[]{4.0, 4.0, 7.0, 9.0};

        for (int i = 0; i < 4; i++) {
            this.round(
                9,
                v(at[i][0], 0.0, at[i][1]),
                v(at[i + 1][0], 0.0, at[i + 1][1]),
                clip[i],
                on[i],
                k[i],
                1.15,
                0.045,
                1.2 + 0.05 * (double)i,
                i % 2 == 0 ? Script.Pose.HURT : Script.Pose.SLUMP
            );
            this.art(4, "sung_petals", 1.0, null, 18);
            if (i % 2 == 1) {
                this.art(5, "sung_thorns", 1.2, null, 12);
            }
        }

        this.go(9, v(-0.9), IO, 0.0).clip("cross", 0.0, 9.0).pose(Script.Pose.HURT);
        this.knife(6, 'X', 1.3, 0.06, 1.2, 1.05);
        this.go(8, v(-1.1, 0.0, 0.3), IO, 0.0).clip("cross", 9.0, 17.0).v(v(0.0), v(1.4, 0.8, 0.0), OUT, 0.0).pose(Script.Pose.HURT);
        this.knife(4, 'Y', 1.4, 0.06, 1.3, 0.95);
        this.go(8, v(-2.6), OUT, 0.5).v(v(1.4, 0.8, 0.0), v(1.6), IN, 0.0).clip("s_hand", 0.0, 6.0).pose(Script.Pose.KNEEL);
        this.cue(0, "sung_gate", 1.3);
        this.cut(10).clip("s_hand", 6.0, 14.0).v(v(1.6), v(1.6, 1.6, 0.0), IO, 0.0).pose(Script.Pose.HELD);
        this.art(0, "sung_coffin", 1.1, null, 26);
        this.hit(1, 0.06);
        this.rumble(0, 1.2, 12);
        this.ev(0, Script.Kind.SHOCK, 5.0, v(1.6, 0.2, 0.0), 0, null);
        this.cue(0, "sung_crash", 1.25);
        this.cut(8).clip("s_throw", 1.0, 10.0).a(v(-2.6), v(-3.0, 1.6, 0.0), OUT, 0.4).pose(Script.Pose.HELD);
        this.art(2, "sung_knives", 3.0, null, 7);
        this.art(5, "sung_knives", 3.0, null, 7);
        this.hit(5, 0.05);
        this.cue(2, "sung_pierce", 1.4);
        this.cue(5, "sung_pierce", 1.5);
        this.cut(5).a(v(-3.0, 1.6, 0.0), v(-1.6), IN, 0.0).clip("lunge", 0.0, 4.0).pose(Script.Pose.HELD);
        this.cue(0, "sung_swift", 1.2);
        this.cut(3).a(v(-1.6), v(0.6, 0.6, 0.0), IN, 0.0).clip("s_pass", 0.0, 3.0).pose(Script.Pose.HELD).lines(1.0);
        this.cut(15).a(v(0.6, 0.6, 0.0), v(6.0), SNAP, 0.0).clip("s_pass", 3.0, 14.0).v(v(1.6, 1.6, 0.0), v(1.6), IN, 0.0).pose(Script.Pose.LIE).away();
        this.art(0, "sung_cut_X", 1.9, null, 10);
        this.art(0, "sung_line", 7.0, null, 18);
        this.hit(0, 0.08);
        this.cue(0, "sung_cut", 1.0);
        this.ev(4, Script.Kind.FINAL, 3.8, v(1.6), 0, null);
        this.flip(4, 1);
        this.art(4, "sung_petals", 5.0, v(1.6, 1.2, 0.0), 44);
        this.art(4, "sung_thorns", 5.0, v(1.6), 26);
        this.rumble(4, 2.0, 18);
        this.cue(4, "sung_crash", 1.4);
        this.cue(4, "sung_impact_heavy", 1.05);
    }

    private void verdict() {
        this.cut(10).clip("s_bolt", 0.0, 10.0).pose(Script.Pose.STAND);
        this.title();
        this.art(6, "sung_bolt", 1.8, pt(0), 12);
        this.art(6, "sung_crackle", 1.0, null, 90);
        this.art(7, "sung_storm", 3.4, null, 14);
        this.rumble(6, 1.3, 10);
        this.cue(6, "sung_storm", 0.95);
        this.cut(9).clip("s_bolt", 10.0, 19.0).pose(Script.Pose.HURT);
        this.art(5, "sung_wave", 12.0, null, 10);
        this.art(6, "sung_bolt", 1.6, v(0.0), 10);
        this.slam(6, 0.08, 1.6);
        this.cue(5, "sung_storm", 1.2);
        this.cut(6).a(pt(0), v(-1.9), IN, 0.0).clip("s_dash", 0.0, 6.0).pose(Script.Pose.SLUMP).lines(0.8);
        this.art(0, "sung_rush", 1.0, null, 6);
        this.cue(0, "sung_swift", 0.85);
        this.round(10, v(-1.9), v(-1.6, 0.0, 1.0), "slash1", 4.0, 'L', 1.25, 0.05, 0.85, Script.Pose.HURT);
        this.art(4, "sung_bolt", 0.8, v(0.8, 0.0, 1.6), 7);
        this.round(10, v(-1.6, 0.0, 1.0), v(-1.5, 0.0, -0.6), "slash2", 4.0, 'L', 1.25, 0.05, 0.9, Script.Pose.SLUMP);
        this.art(4, "sung_bolt", 0.8, v(0.6, 0.0, -1.6), 7);
        this.cut(13).a(v(-1.5, 0.0, -0.6), v(-1.4), IO, 0.0).clip("slash3", 0.0, 13.0).v(v(0.0), v(1.0), OUT, 0.0).pose(Script.Pose.KNEEL);
        this.knife(7, 'O', 1.5, 0.08, 1.4, 0.75);
        this.ev(7, Script.Kind.SHOCK, 4.0, null, 0, null);
        this.art(7, "sung_bolt", 1.4, null, 9);
        this.cue(7, "sung_storm", 1.3);
        this.cut(4).a(v(-1.4), v(-0.4), IN, 0.0).clip("s_rise", 0.0, 3.0).pose(Script.Pose.SLUMP);
        this.go(11, v(0.2, 6.6, 0.0), OUT, 0.0).v(v(1.0), v(1.8, 7.4, 0.0), OUT, 0.0).clip("s_rise", 3.0, 14.0).pose(Script.Pose.RISE).lines(0.7);
        this.art(0, "sung_cut_U", 1.6, null, 9);
        this.slam(0, 0.07, 1.5);
        this.cue(0, "sung_cut", 0.75);
        this.cut(18)
            .a(v(0.2, 6.6, 0.0), v(-0.6, 8.0, 0.0), OUT, 0.0)
            .v(v(1.8, 7.4, 0.0), v(2.2, 7.8, 0.0), L, 0.0)
            .clip("s_bolt", 0.0, 11.0)
            .pose(Script.Pose.HURT);

        for (int i = 0; i < 4; i++) {
            this.art(2 + i * 4, "sung_bolt", 1.2 + 0.2 * (double)i, null, 8);
            this.hit(2 + i * 4, 0.035);
            this.rumble(2 + i * 4, 0.9, 5);
            this.ev(2 + i * 4, Script.Kind.SPARKS, 1.6);
            this.cue(2 + i * 4, "sung_storm", 1.35 - 0.08 * (double)i);
        }

        this.art(14, "sung_bolt", 1.8, v(-0.6, 9.8, 0.0), 9);
        this.cut(6)
            .a(v(-0.6, 8.0, 0.0), v(0.9), IN, 0.0)
            .v(v(2.2, 7.8, 0.0), v(2.8), IN, 0.0)
            .clip("s_fall", 8.0, 12.0)
            .pose(Script.Pose.FALL, 1.0)
            .drill()
            .lines(1.0);
        this.art(0, "sung_cut_O", 2.0, null, 10);
        this.slam(0, 0.12, 2.0);
        this.cue(0, "sung_cut", 0.65);
        this.cut(15).v(v(2.8), v(2.9, -0.6, 0.0), OUT, 0.0).clip("s_fall", 12.0, 18.0).pose(Script.Pose.LIE);
        this.fatal(5.0, v(2.8), 0.85);
        this.art(0, "sung_bolt", 3.4, v(2.8), 16);

        for (int i = 0; i < 4; i++) {
            this.art(2 + i * 2, "sung_bolt", 1.5, v(2.8 + (i % 2 == 0 ? 2.4 : -1.6), 0.0, i < 2 ? 2.0 : -2.2), 9);
        }

        this.art(0, "sung_star", 1.0, v(2.8), 14);
        this.cue(0, "sung_storm", 0.7);
    }

    private void raid() {
        this.cut(5).a(pt(0), v(-3.4), IN, 0.0).clip("s_dash", 0.0, 5.0).pose(Script.Pose.STAND).lines(0.8);
        this.title();
        this.art(0, "sung_rush", 1.0, null, 5);
        this.cue(0, "sung_swift", 1.2);
        this.cut(3).a(v(-3.4), v(-1.2), IN, 0.0).clip("s_pass", 0.0, 3.0).pose(Script.Pose.STAND);
        this.cut(7).a(v(-1.2), v(2.6, 0.0, 0.6), SNAP, 0.0).clip("s_pass", 3.0, 9.0).pose(Script.Pose.HURT);
        this.art(0, "sung_cut_X", 1.3, null, 9);
        this.hit(0, 0.05);
        this.cue(0, "sung_cut", 1.1);
        this.ev(0, Script.Kind.SPARKS, 1.2);
        double[][] at = new double[][]{{2.6, 0.6}, {-0.4, 1.8}, {-1.8, -0.4}, {0.3, -1.8}, {1.7, 0.6}, {-0.8, 1.5}, {-1.3, 0.0}};
        String[] clip = new String[]{"slash1", "slash2", "slash1", "slash2", "slash3", "slash1"};
        double[] on = new double[]{4.0, 4.0, 4.0, 4.0, 7.0, 4.0};

        for (int i = 0; i < 6; i++) {
            this.round(
                i == 4 ? 8 : 6,
                v(at[i][0], 0.0, at[i][1]),
                v(at[i + 1][0], 0.0, at[i + 1][1]),
                clip[i],
                on[i],
                "YlXrWX".charAt(i),
                1.1,
                0.025,
                1.1 + 0.06 * (double)i,
                i % 2 == 0 ? Script.Pose.HURT : Script.Pose.SLUMP
            );
            if (i % 2 == 0) {
                this.art(2, "sung_echo", 1.0, null, 6);
            }
        }

        this.cut(3).clip("s_rise", 0.0, 3.0).pose(Script.Pose.SLUMP);
        this.go(9, v(0.0, 6.4, 0.0), OUT, 0.0).v(v(0.0), v(1.2, 6.6, 0.0), OUT, 0.0).clip("s_rise", 3.0, 12.0).pose(Script.Pose.RISE).lines(0.7);
        this.art(0, "sung_kick", 1.5, null, 7);
        this.slam(0, 0.06, 1.3);
        this.cue(0, "sung_impact_heavy", 1.25);
        double[][] sky = new double[][]{{0.0, 6.4, 0.0}, {2.6, 7.2, 1.0}, {-0.2, 7.6, 0.6}, {2.4, 6.6, -1.0}, {0.0, 7.4, 0.0}};

        for (int ix = 0; ix < 4; ix++) {
            this.cut(6)
                .a(v(sky[ix][0], sky[ix][1], sky[ix][2]), v(sky[ix + 1][0], sky[ix + 1][1], sky[ix + 1][2]), SNAP, 0.0)
                .v(v(1.2, 6.6 + 0.12 * (double)ix, 0.0), v(1.2, 6.7 + 0.12 * (double)ix, 0.0), L, 0.0)
                .clip("s_pass", 1.0, 7.0)
                .pose(Script.Pose.HURT)
                .lines(0.6);
            this.knife(2, "XSYW".charAt(ix), 1.25, 0.03, 1.0, 1.25 + 0.06 * (double)ix);
            this.art(0, "sung_rush", 1.0, null, 5);
        }

        this.cut(24)
            .a(v(0.0, 7.4, 0.0), v(0.1, 7.2, 0.0), L, 0.0)
            .clip("s_flurry", 0.0, 24.0)
            .v(v(1.2, 7.1, 0.0), v(1.4, 6.9, 0.0), L, 0.0)
            .pose(Script.Pose.HURT)
            .lines(0.7);
        this.art(0, "sung_storm", 3.0, null, 22);

        for (int ix = 0; ix < 12; ix++) {
            this.knife(1 + 2 * ix, "RlSrLXRlSrYX".charAt(ix), 1.05 + 0.02 * (double)ix, 0.016, 0.8 + 0.03 * (double)ix, 1.05 + 0.04 * (double)ix);
        }

        this.cut(6).a(v(0.1, 7.2, 0.0), v(0.9, 8.6, 0.0), OUT, 0.0).clip("s_fall", 2.0, 8.0).pose(Script.Pose.FALL);
        this.cut(5)
            .a(v(0.9, 8.6, 0.0), v(1.2), IN, 0.0)
            .v(v(1.4, 6.9, 0.0), v(2.8), IN, 0.0)
            .clip("s_fall", 8.0, 12.0)
            .pose(Script.Pose.FALL, 1.0)
            .drill()
            .lines(1.0);
        this.art(0, "sung_cut_D", 1.7, null, 9);
        this.slam(0, 0.08, 1.8);
        this.cut(8).v(v(2.8), v(3.0, -0.4, 0.0), OUT, 0.0).clip("s_fall", 12.0, 18.0).pose(Script.Pose.LIE);
        this.crater(v(2.8), 3.2, 0.95);
        this.go(10, v(-3.0), OUT, 1.8).clip("s_hand", 0.0, 12.0).pose(Script.Pose.LIE);
        this.art(0, "sung_rain", 4.4, v(3.0), 34);
        this.cue(0, "sung_system", 0.8);
        this.cut(15).clip("s_hand", 16.0, 28.0).pose(Script.Pose.LIE);

        for (int ix = 0; ix < 5; ix++) {
            this.hit(ix * 2, 0.02);
            this.cue(ix * 2, "sung_pierce", 1.1 + 0.06 * (double)ix);
            this.rumble(ix * 2, 0.6, 3);
        }

        this.ev(10, Script.Kind.FINAL, 4.4, v(3.0), 0, null);
        this.flip(10, 1);
        this.art(10, "sung_lines", 5.0, null, 14);
        this.art(10, "sung_thorns", 4.0, v(3.0), 18);
        this.art(10, "sung_petals", 3.4, v(3.0, 0.6, 0.0), 34);
        this.rumble(10, 2.1, 18);
        this.cue(10, "sung_impact_heavy", 0.85);
        this.cue(11, "sung_crash", 0.85);
    }

    private void blackHeart() {
        this.cut(7).clip("burst", 0.0, 6.0).pose(Script.Pose.STAND);
        this.title();
        this.art(0, "sung_grave", 4.0, null, 30);
        this.art(5, "sung_pulse", 6.0, null, 12);
        this.rumble(5, 1.4, 8);
        this.cue(5, "sung_gate", 0.6);
        this.cut(5).v(v(0.0), v(2.6, 0.5, 0.0), OUT, 0.0).clip("burst", 6.0, 10.0).pose(Script.Pose.HURT);
        this.slam(0, 0.06, 1.4);
        this.go(7, v(1.0), IN, 0.0).v(v(2.6, 0.5, 0.0), v(3.0), OUT, 0.0).clip("s_dash", 0.0, 7.0).pose(Script.Pose.SLUMP).lines(0.8);
        this.art(0, "sung_rush", 1.0, null, 7);
        this.cue(0, "sung_swift", 0.95);
        this.go(8, v(1.7), IO, 0.0).clip("slash1", 0.0, 8.0).pose(Script.Pose.HURT);
        this.knife(4, 'O', 1.3, 0.05, 1.2, 0.85);
        this.go(8, v(1.9), IO, 0.0).clip("slash2", 0.0, 8.0).pose(Script.Pose.SLUMP);
        this.knife(4, 'o', 1.3, 0.05, 1.2, 0.88);
        this.go(11, v(2.0), IO, 0.0).clip("slash3", 0.0, 11.0).pose(Script.Pose.HURT);
        this.knife(7, 'X', 1.4, 0.06, 1.3, 0.8);
        this.art(8, "sung_pulse", 5.0, null, 10);
        this.cue(8, "sung_gate", 0.7);
        this.thrown(9, v(8.5, 0.6, 0.0), 0.8, 1.4);
        this.now.clip("slash3", 11.0, 13.0);
        this.hit(0, 0.03);
        this.cut(5).a(v(2.0), v(3.6), OUT, 0.0).clip("s_hand", 0.0, 5.0).v(v(8.5, 0.6, 0.0), v(7.4, 1.4, 0.0), OUT, 0.0).pose(Script.Pose.HELD);
        this.art(0, "sung_authority", 1.35, null, 40);
        this.cue(0, "sung_storm", 1.1);
        this.cut(8).clip("s_hand", 10.0, 18.0).v(v(7.4, 1.4, 0.0), v(7.2, 5.4, 0.0), OUT, 0.0).pose(Script.Pose.HELD);
        this.cut(4).clip("s_hand", 18.0, 21.0).v(v(7.2, 5.4, 0.0), v(7.2), IN, 0.0).pose(Script.Pose.FALL, 1.0).lines(0.8);
        this.cut(6).clip("s_hand", 21.0, 16.0).v(v(7.2), v(7.0, 1.0, 0.0), OUT, 0.0).pose(Script.Pose.HELD);
        this.slam(0, 0.08, 1.7);
        this.crater(v(7.2), 2.6, 0.95);
        this.cut(7).clip("s_hand", 14.0, 18.0).v(v(7.0, 1.0, 0.0), v(5.4, 6.4, 0.0), OUT, 0.0).pose(Script.Pose.HELD);
        this.cut(5).clip("s_hand", 18.0, 22.0).v(v(5.4, 6.4, 0.0), v(5.2), IN, 0.0).pose(Script.Pose.FALL, 1.0).lines(1.0);
        this.cut(6).clip("s_hand", 22.0, 28.0).v(v(5.2), v(5.2, -0.3, 0.0), OUT, 0.0).pose(Script.Pose.LIE);
        this.slam(0, 0.09, 1.9);
        this.crater(v(5.2), 3.4, 0.85);
        this.art(0, "sung_thorns", 3.0, v(5.2), 14);
        this.go(6, v(4.0), IN, 0.0).clip("s_dash", 0.0, 6.0).v(v(5.2, -0.3, 0.0), v(5.2, 0.7, 0.0), OUT, 0.0).pose(Script.Pose.SLUMP).lines(0.7);
        this.art(0, "sung_rush", 1.0, null, 6);
        this.go(18, v(4.4), L, 0.0).v(v(5.2, 0.7, 0.0), v(5.8, 1.0, 0.0), L, 0.0).clip("s_flurry", 0.0, 18.0).pose(Script.Pose.HURT).lines(0.6);

        for (int i = 0; i < 8; i++) {
            this.knife(1 + 2 * i, "RlXrLXSX".charAt(i), 1.15, 0.018, 1.0, 0.9 + 0.04 * (double)i);
        }

        this.cut(8).clip("s_fist", 0.0, 8.0).pose(Script.Pose.HELD);
        this.art(0, "sung_gale", 4.0, v(5.8), 10);
        this.cue(0, "sung_gate", 0.55);
        this.cut(15).clip("s_fist", 8.5, 21.0).v(v(5.8, 1.0, 0.0), v(13.0), OUT, 1.2).pose(Script.Pose.TUMBLE, 1.5).drill();
        this.ev(0, Script.Kind.FINAL, 4.6, v(5.8), 0, null);
        this.flip(0, 1);
        this.art(0, "sung_pulse", 10.0, v(5.8, 1.1, 0.0), 16);
        this.art(2, "sung_pulse", 7.0, v(5.8, 1.1, 0.0), 13);
        this.art(0, "sung_fist", 1.8, null, 9);
        this.art(0, "sung_thorns", 6.0, v(5.8), 22);
        this.art(0, "sung_smoke", 3.0, v(5.8), 1);
        this.ev(1, Script.Kind.SHOCK, 13.0, v(5.8, 0.4, 0.0), 0, null);
        this.rumble(0, 2.5, 26);
        this.cue(0, "sung_impact_heavy", 0.7);
        this.cue(1, "sung_crash", 0.75);
    }

    private void eternalNight() {
        this.cut(6).clip("s_arise", 5.0, 11.0).pose(Script.Pose.STAND);
        this.title();
        this.art(0, "sung_grave", 7.0, null, 90);
        this.art(0, "sung_wings", 2.7, null, 30);
        this.cue(0, "sung_gate", 0.6);
        this.cut(8).clip("s_arise", 11.0, 19.0).pose(Script.Pose.HURT);
        this.art(0, "sung_pillars", 4.0, v(0.0), 20);
        this.art(0, "sung_hands", 3.0, v(0.0), 30);
        this.hit(2, 0.03);
        this.ev(1, Script.Kind.SHOCK, 12.0, pt(0, 0.0, 0.1, 0.0), 0, null);
        this.rumble(1, 1.6, 14);
        this.cue(1, "sung_arise", 0.85);
        this.soldier(1, 83, "slash3", v(-0.4, 0.0, 3.2), 1.5, 28);
        this.soldier(5, 84, "slash3", v(0.5, 0.0, -3.2), 1.6, 28);
        this.cut(5).a(pt(0), v(-1.5), IN, 0.0).clip("s_dash", 0.0, 5.0).pose(Script.Pose.HELD).lines(0.8);
        this.art(0, "sung_rush", 1.0, null, 5);
        double[][] at = new double[][]{{-1.5, 0.0}, {-0.4, 1.5}, {1.6, 0.2}, {0.2, -1.6}, {-1.5, 0.0}};
        String[] clip = new String[]{"slash1", "slash2", "slash3", "slash1"};
        double[] on = new double[]{4.0, 4.0, 7.0, 4.0};

        for (int i = 0; i < 4; i++) {
            this.round(
                8,
                v(at[i][0], 0.0, at[i][1]),
                v(at[i + 1][0], 0.0, at[i + 1][1]),
                clip[i],
                on[i],
                "LlXY".charAt(i),
                1.2,
                0.03,
                0.95 + 0.05 * (double)i,
                i % 2 == 0 ? Script.Pose.HURT : Script.Pose.SLUMP
            );
            this.hit(6, 0.015);
            this.ev(6, Script.Kind.SPARKS, 0.8);
        }

        this.go(7, v(-3.0), OUT, 0.4).clip("s_hand", 0.0, 7.0).pose(Script.Pose.HELD);
        this.art(2, "sung_authority", 1.5, null, 34);
        this.cue(1, "sung_storm", 1.0);
        this.cut(10).clip("s_hand", 9.0, 18.0).v(v(0.0), v(0.4, 4.8, 0.0), OUT, 0.0).pose(Script.Pose.HELD);
        this.soldier(0, 85, "slash3", v(3.6, 0.0, 0.0), 0.4, 28);
        this.cut(8).a(v(-3.0), v(-1.6, 4.8, 0.0), OUT, 0.8).clip("s_rise", 3.0, 12.0).pose(Script.Pose.HELD);
        this.cue(0, "sung_swift", 0.9);
        this.hit(2, 0.04);
        this.cut(20)
            .a(v(-1.6, 4.8, 0.0), v(-0.8, 5.0, 0.0), L, 0.0)
            .v(v(0.4, 4.8, 0.0), v(0.6, 5.0, 0.0), L, 0.0)
            .clip("s_flurry", 0.0, 20.0)
            .pose(Script.Pose.HURT)
            .lines(0.6);

        for (int i = 0; i < 9; i++) {
            this.knife(1 + 2 * i, "RlXrLYRlX".charAt(i), 1.2, 0.018, 1.0, 1.0 + 0.04 * (double)i);
        }

        this.art(0, "sung_storm", 3.6, null, 18);
        this.art(6, "sung_echo", 4.0, null, 8);
        this.cut(8).a(v(-0.8, 5.0, 0.0), v(0.0, 6.6, 0.0), OUT, 0.0).clip("s_throw", 1.0, 10.0).pose(Script.Pose.HURT);
        this.art(2, "sung_knives", 5.0, null, 7);
        this.art(5, "sung_knives", 5.0, null, 7);
        this.hit(5, 0.04);
        this.cue(2, "sung_pierce", 1.1);
        this.cue(5, "sung_pierce", 1.2);
        this.cut(6).a(v(0.0, 6.6, 0.0), v(0.1, 6.9, 0.0), OUT, 0.0).clip("s_fall", 3.0, 9.0).pose(Script.Pose.FALL);
        this.art(0, "sung_wings", 3.2, null, 24);
        this.cue(0, "sung_gate", 0.7);
        this.cut(6)
            .a(v(0.1, 6.9, 0.0), v(-0.6), IN, 0.0)
            .v(v(0.6, 5.0, 0.0), v(1.0), IN, 0.0)
            .clip("s_fall", 9.0, 12.0)
            .pose(Script.Pose.FALL, 1.0)
            .drill()
            .lines(1.0);
        this.art(0, "sung_cut_D", 1.9, null, 10);
        this.slam(0, 0.1, 2.0);
        this.cue(0, "sung_cut", 0.7);
        this.cut(8).v(v(1.0), v(1.2, -0.4, 0.0), OUT, 0.0).clip("s_fall", 12.0, 18.0).pose(Script.Pose.LIE);
        this.crater(v(1.0), 4.0, 0.8);
        this.art(0, "sung_thorns", 4.0, v(1.0), 16);
        this.go(8, v(-2.6), OUT, 0.8).clip("s_arise", 7.0, 15.0).pose(Script.Pose.KNEEL);
        this.art(0, "sung_grave", 6.0, v(1.0), 40);
        this.soldier(0, 83, "slash1", v(1.0, 0.0, 2.7), 0.8, 22);
        this.soldier(0, 84, "slash1", v(1.4, 0.0, -2.7), 0.8, 22);
        this.soldier(0, 85, "slash1", v(4.4), 0.6, 24);
        this.soldier(1, 86, "slash1", v(-1.2, 0.0, -2.6), 0.8, 22);
        this.art(1, "sung_hands", 3.0, v(1.0), 24);
        this.cue(0, "sung_arise", 0.7);
        this.hit(5, 0.03);
        this.cut(4).a(v(-2.6), v(-0.4), IN, 0.0).clip("s_pass", 0.0, 3.0).pose(Script.Pose.HELD).lines(1.0);
        this.cut(16).a(v(-0.4), v(5.8, 0.0, 0.6), SNAP, 0.0).clip("s_pass", 3.0, 14.0).pose(Script.Pose.SLUMP).away();
        this.art(0, "sung_cut_X", 2.2, null, 11);
        this.art(0, "sung_line", 11.0, null, 22);
        this.hit(0, 0.05);
        this.cue(0, "sung_cut", 0.65);
        this.ev(5, Script.Kind.FINAL, 5.4, v(1.0), 0, null);
        this.flip(5, 1);
        this.art(5, "sung_thorns", 7.5, v(1.0), 26);
        this.art(5, "sung_lines", 5.5, null, 16);
        this.art(5, "sung_gale", 8.0, v(1.0), 18);
        this.art(5, "sung_petals", 4.0, v(1.0, 0.6, 0.0), 40);
        this.ev(6, Script.Kind.SHOCK, 14.0, v(1.0, 0.4, 0.0), 0, null);
        this.rumble(5, 2.5, 26);
        this.cue(5, "sung_impact_heavy", 0.68);
        this.cue(6, "sung_crash", 0.7);
    }

    private void monarchHand() {
        this.cut(8).clip("s_fist", 0.0, 8.0).a(pt(0), v(-2.0), IN, 0.0).pose(Script.Pose.STAND);
        this.title();
        this.art(0, "sung_grave", 6.0, null, 70);
        this.cue(0, "sung_gate", 0.5);
        this.thrown(8, v(6.4, 0.8, 0.0), 0.8, 2.0);
        this.now.clip("s_fist", 8.5, 14.0);
        this.art(0, "sung_fist", 1.8, null, 9);
        this.hit(0, 0.07);
        this.flip(0, 1);
        this.rumble(0, 1.6, 10);
        this.cue(0, "sung_impact_heavy", 0.75);
        this.cut(9).clip("s_hand", 0.0, 9.0).v(v(6.4, 0.8, 0.0), v(7.2), IN, 0.0).pose(Script.Pose.LIE);
        this.art(0, "sung_giant", 4.0, v(7.2), 9);
        this.cut(5).clip("slash3", 6.0, 11.0).v(v(7.2), v(7.2, -0.4, 0.0), OUT, 0.0).pose(Script.Pose.LIE);
        this.slam(0, 0.08, 2.0);
        this.crater(v(7.2), 3.6, 0.75);
        this.go(9, v(5.0), IN, 0.0).clip("s_dash", 0.0, 9.0).v(v(7.2, -0.4, 0.0), v(7.2, 0.4, 0.0), IO, 0.0).pose(Script.Pose.KNEEL).lines(0.7);
        this.art(0, "sung_rush", 1.0, null, 9);
        this.rumble(0, 0.7, 9);
        this.cue(0, "sung_crash", 1.2);
        this.go(9, v(5.5), IO, 0.0).clip("slash1", 0.0, 9.0).pose(Script.Pose.HURT);
        this.knife(4, 'R', 1.3, 0.05, 1.5, 0.7);
        this.art(4, "sung_fist", 1.0, null, 9);
        this.go(9, v(5.7), IO, 0.0).clip("slash2", 0.0, 9.0).pose(Script.Pose.SLUMP);
        this.knife(4, 'r', 1.3, 0.05, 1.5, 0.72);
        this.cut(6).clip("s_fist", 3.0, 8.5).pose(Script.Pose.HURT);
        this.cut(10).clip("s_fist", 8.5, 13.0).v(v(7.2, 0.4, 0.0), v(8.4, 4.4, 0.0), OUT, 0.0).pose(Script.Pose.RISE).lines(0.8);
        this.art(0, "sung_fist", 1.8, null, 10);
        this.slam(0, 0.08, 2.1);
        this.art(0, "sung_thorns", 3.0, v(7.2), 14);
        this.cue(0, "sung_impact_heavy", 0.7);
        this.cut(7).clip("s_hand", 0.0, 7.0).v(v(8.4, 4.4, 0.0), v(8.2, 4.1, 0.0), OUT, 0.0).pose(Script.Pose.HELD);
        this.art(0, "sung_authority", 2.0, null, 26);
        this.cue(0, "sung_storm", 0.75);
        this.hit(3, 0.04);
        this.rumble(2, 0.8, 8);
        this.cut(8).clip("s_hand", 11.0, 18.0).v(v(8.2, 4.1, 0.0), v(7.0, 5.0, 0.0), IO, 0.0).pose(Script.Pose.HELD);
        this.hit(3, 0.04);
        this.cut(5).clip("s_hand", 18.0, 22.0).v(v(7.0, 5.0, 0.0), v(6.6), IN, 0.0).pose(Script.Pose.FALL, 1.0).drill().lines(1.0);
        this.cut(8).clip("s_hand", 22.0, 28.0).v(v(6.6), v(6.6, -0.8, 0.0), OUT, 0.0).pose(Script.Pose.LIE);
        this.slam(0, 0.1, 2.4);
        this.crater(v(6.6), 5.0, 0.65);
        this.art(0, "sung_thorns", 5.4, v(6.6), 18);
        this.cut(9).clip("slash1", 0.0, 7.0).pose(Script.Pose.LIE);
        this.art(0, "sung_giant", 4.2, v(6.6), 7);
        this.hit(7, 0.05);
        this.ev(7, Script.Kind.SHOCK, 7.0, v(6.6, 0.2, 0.0), 0, null);
        this.rumble(7, 1.7, 8);
        this.cue(7, "sung_crash", 0.85);
        this.cut(9).clip("slash2", 0.0, 7.0).pose(Script.Pose.LIE);
        this.art(0, "sung_giant", 4.6, v(6.6), 8);
        this.hit(8, 0.05);
        this.ev(8, Script.Kind.SHOCK, 8.0, v(6.6, 0.2, 0.0), 0, null);
        this.rumble(8, 1.8, 8);
        this.cue(8, "sung_crash", 0.78);
        this.go(11, v(5.4, 4.6, 0.0), OUT, 0.0).clip("s_fall", 0.0, 9.0).pose(Script.Pose.LIE);
        this.art(0, "sung_wings", 4.0, null, 24);
        this.cue(0, "sung_gate", 0.55);
        this.cut(5).a(v(5.4, 4.6, 0.0), v(5.0), IN, 0.0).clip("s_fall", 9.0, 12.0).pose(Script.Pose.LIE).lines(1.0);
        this.art(0, "sung_giant", 6.0, v(6.6), 5);
        this.cut(16).clip("s_fall", 12.0, 18.0).pose(Script.Pose.LIE);
        this.fatal(6.8, v(6.6), 0.6);
        this.art(0, "sung_thorns", 9.0, v(6.6), 28);
        this.art(0, "sung_smoke", 4.0, v(6.6), 1);
        this.art(0, "sung_gale", 8.0, v(6.6), 18);
        this.art(0, "sung_hands", 6.0, v(6.6), 24);
    }

    private void lastGate() {
        this.cut(5).clip("signature", 0.0, 5.0).pose(Script.Pose.STAND);
        this.title();
        this.art(0, "sung_rift", 1.7, pt(0, 0.8, 1.2, 0.0), 12);
        this.cue(0, "sung_gate", 1.2);
        double[][] at = new double[][]{{-1.6, 0.0}, {1.6, 0.9}, {-0.5, -1.9}, {0.9, 1.8}, {-1.7, 0.5}};
        String[] clip = new String[]{"slash1", "slash2", "slash3", "slash5"};
        double[] on = new double[]{4.0, 4.0, 7.0, 9.0};

        for (int i = 0; i < 4; i++) {
            this.cut(9)
                .a(v(at[i][0], 0.0, at[i][1]), v(at[i][0] * 0.75, 0.0, at[i][1] * 0.75), OUT, 0.0)
                .clip(clip[i], on[i] - 4.0, on[i] + 5.0)
                .pose(i % 2 == 0 ? Script.Pose.HURT : Script.Pose.SLUMP);
            this.ev(0, Script.Kind.VANISH, 0.7, v(at[i][0], 1.0, at[i][1]), 0, null);
            this.art(0, "sung_rift", 1.5, v(at[i][0] * 1.25, 1.2, at[i][1] * 1.25), 11);
            this.knife(4, "LlKW".charAt(i) == 'K' ? 'X' : "LlKW".charAt(i), 1.2, 0.04, 1.1, 1.1 + 0.06 * (double)i);
            this.art(5, "sung_echo", (double)(1 + i % 2), null, 8);
            this.hit(7, 0.015);
            this.cue(0, "sung_swift", 1.2 + 0.05 * (double)i);
        }

        this.cut(10).a(v(-1.7, 0.0, 0.5), v(-1.2), OUT, 0.0).clip("cross", 0.0, 10.0).pose(Script.Pose.HURT);
        this.knife(6, 'W', 1.3, 0.05, 1.2, 0.95);
        this.cut(8).clip("cross", 10.0, 18.0).v(v(0.0), v(4.0), OUT, 0.9).pose(Script.Pose.TUMBLE, 1.0);
        this.knife(2, 'X', 1.4, 0.06, 1.4, 0.85);
        this.ev(2, Script.Kind.SHOCK, 3.4, null, 2, null);
        this.cut(5).v(v(4.0), v(6.4), L, 0.0).clip("s_hand", 0.0, 6.0).pose(Script.Pose.TUMBLE, 1.0);
        this.art(0, "sung_rift", 2.4, v(6.6, 1.2, 0.0), 13);
        this.cue(1, "sung_gate", 1.35);
        this.cut(9)
            .v(v(0.6, 5.4, 0.0), v(0.6, 3.6, 0.0), IN, 0.0)
            .a(v(-1.2), v(-0.7, 3.4, 0.0), OUT, 0.0)
            .clip("s_rise", 3.0, 12.0)
            .pose(Script.Pose.FALL, 0.6);
        this.art(0, "sung_rift", 2.4, v(0.6, 6.2, 0.0), 14);
        this.cue(0, "sung_swift", 1.0);
        double[][] sky = new double[][]{{-0.7, 3.4, 0.0}, {1.9, 4.1, 0.8}, {0.3, 4.4, -1.4}, {-0.6, 4.0, 0.6}};

        for (int i = 0; i < 3; i++) {
            this.cut(7)
                .a(v(sky[i][0], sky[i][1], sky[i][2]), v(sky[i + 1][0], sky[i + 1][1], sky[i + 1][2]), SNAP, 0.0)
                .v(v(0.6, 3.6 + 0.15 * (double)i, 0.0), v(0.6, 3.75 + 0.15 * (double)i, 0.0), L, 0.0)
                .clip("s_pass", 1.0, 8.0)
                .pose(Script.Pose.HURT)
                .lines(0.6);
            this.knife(2, "YXW".charAt(i), 1.3, 0.04, 1.1, 1.2 + 0.07 * (double)i);
            this.art(2, "sung_crack", 1.7, null, 11);
            this.art(4, "sung_echo", 2.0, null, 7);
        }

        this.cut(18)
            .a(v(-0.6, 4.0, 0.6), v(-0.5, 4.1, 0.0), L, 0.0)
            .v(v(0.6, 4.05, 0.0), v(0.8, 4.1, 0.0), L, 0.0)
            .clip("s_flurry", 0.0, 18.0)
            .pose(Script.Pose.HURT)
            .lines(0.6);

        for (int i = 0; i < 8; i++) {
            this.knife(1 + 2 * i, "RlXrLWYX".charAt(i), 1.15, 0.018, 1.0, 1.1 + 0.05 * (double)i);
        }

        this.art(4, "sung_echo", 3.0, null, 7);
        this.art(11, "sung_echo", 3.0, null, 8);
        this.cut(6).a(v(-0.5, 4.1, 0.0), v(0.0, 5.6, 0.0), OUT, 0.0).clip("s_fall", 2.0, 8.0).pose(Script.Pose.FALL);
        this.cut(5)
            .a(v(0.0, 5.6, 0.0), v(0.2), IN, 0.0)
            .v(v(0.8, 4.1, 0.0), v(1.6), IN, 0.0)
            .clip("s_fall", 8.0, 12.0)
            .pose(Script.Pose.FALL, 1.0)
            .drill()
            .lines(1.0);
        this.art(0, "sung_cut_O", 1.8, null, 9);
        this.slam(0, 0.08, 1.8);
        this.cut(7).v(v(1.6), v(1.7, -0.3, 0.0), OUT, 0.0).clip("s_fall", 12.0, 18.0).pose(Script.Pose.LIE);
        this.crater(v(1.6), 3.2, 0.95);
        this.go(9, v(-2.6), OUT, 0.6).v(v(1.7, -0.3, 0.0), v(1.6, 1.3, 0.0), IO, 0.0).clip("s_hand", 3.0, 13.0).pose(Script.Pose.HELD);
        this.art(0, "sung_rift", 4.6, v(2.6, 2.0, 0.0), 40);
        this.art(2, "sung_authority", 1.3, null, 22);
        this.cue(0, "sung_gate", 0.7);
        this.rumble(0, 1.0, 12);
        this.cut(4).a(v(-2.6), v(-0.2, 0.6, 0.0), IN, 0.0).clip("s_pass", 0.0, 3.0).pose(Script.Pose.HELD).lines(1.0);
        this.cut(16).a(v(-0.2, 0.6, 0.0), v(6.6), SNAP, 0.0).clip("s_pass", 3.0, 14.0).pose(Script.Pose.HELD).away();
        this.art(0, "sung_cut_X", 2.0, null, 10);
        this.art(0, "sung_line", 10.0, null, 20);
        this.hit(0, 0.06);
        this.cue(0, "sung_cut", 0.75);
        this.ev(5, Script.Kind.FINAL, 4.6, v(1.6), 0, null);
        this.flip(5, 1);
        this.art(5, "sung_crack", 5.0, v(1.6, 1.4, 0.0), 16);
        this.art(5, "sung_crack", 3.6, v(1.6, 2.2, 0.8), 14);
        this.art(5, "sung_lines", 4.6, null, 14);
        this.art(5, "sung_petals", 4.0, v(1.6, 1.0, 0.0), 36);
        this.ev(6, Script.Kind.SHOCK, 12.0, v(1.6, 0.4, 0.0), 0, null);
        this.rumble(5, 2.3, 22);
        this.cue(5, "sung_impact_heavy", 0.8);
        this.cue(6, "sung_gate", 0.6);
    }

    private void hook() {
        double near = 1.5;
        if (this.form < 74) {
            this.cut(5).clip("grip", 0.0, 5.0).pose(Script.Pose.STAND);
            this.cue(1, "sung_swift", 1.25);
            this.cut(6).clip("grip", 5.0, 9.0).v(v(0.0), pt(0, near, 0.2, 0.0), IN, 0.4).pose(Script.Pose.FLY).lines(0.4);
            this.hit(0, 0.06);
            this.art(-2, "chain", 0.05, null, 10);
            this.cue(0, "sung_guard", 1.2);
            this.cut(5).clip("grip", 9.0, 14.0).v(pt(0, near, 0.2, 0.0), pt(0, near, 0.0, 0.0), IN, 0.0).pose(Script.Pose.HURT);
            this.knife(2, (char)(this.form == 72 ? 'L' : 'T'), 1.15, 0.14, 1.2, 1.05);
            this.round(8, pt(0), pt(0, near + 0.4, 0.0, 1.3), "slash1", 4.0, (char)(this.form == 72 ? 'U' : 'R'), 1.1, 0.12, 1.15, Script.Pose.HURT);
            this.cut(5)
                .clip(this.form == 73 ? "slash3" : "slash5", this.form == 73 ? 2.0 : 4.0, this.form == 73 ? 7.0 : 9.0)
                .a(pt(0, near + 0.4, 0.0, 1.3), pt(0, near - 1.3, 0.0, 0.0), IO, 0.0)
                .pose(Script.Pose.SLUMP);
            this.sent(10, 8.0, 0.9, 0.6, 1.7);
            this.art(-4, this.form == 73 ? "sung_kick" : "sung_cut_S", 1.4, null, 8);
            this.art(-4, "sung_lines", 2.0, null, 11);
            this.cue(-4, "sung_impact_heavy", 1.15);
        } else {
            this.cut(5).clip("s_hand", 0.0, 4.0).pose(Script.Pose.STAND);
            this.art(1, "sung_authority", this.form == 81 ? 1.9 : 1.25, null, 26);
            this.cue(2, "sung_storm", 1.15);
            this.cut(8).clip("s_hand", 5.0, 14.0).v(v(0.0), v(-0.2, 2.6, 0.0), OUT, 0.0).pose(Script.Pose.HELD);
            this.hit(0, 0.08);
            this.hit(5, 0.06);
            this.rumble(0, 0.6, 8);
            this.cut(4).clip("s_hand", 17.0, 20.5).v(v(-0.2, 2.6, 0.0), v(0.0), IN, 0.0).pose(Script.Pose.FALL, 1.0).lines(0.7);
            this.cut(5).clip("s_hand", 20.5, 25.0).v(v(0.0), v(-0.3, 0.9, 0.0), OUT, 0.0).pose(Script.Pose.HURT);
            this.slam(0, 0.12, 1.6);
            this.ev(0, Script.Kind.SHOCK, 4.0, v(0.0, 0.1, 0.0), 0, null);
            this.art(0, "sung_thorns", 1.8, v(0.0), 12);
            this.cue(0, "sung_crash", 1.1);
            if (this.form == 81) {
                this.cut(6).a(pt(0), v(-2.2), IN, 0.0).clip("s_fist", 2.0, 8.5).pose(Script.Pose.HURT).lines(0.7);
                this.sent(10, 9.5, 1.1, 0.6, 2.3);
                this.art(-4, "sung_fist", 1.6, null, 9);
            } else {
                this.cut(6)
                    .a(pt(0), v(-1.7), IN, 0.0)
                    .clip(this.form == 76 ? "slash3" : "s_pass", this.form == 76 ? 1.0 : 0.0, this.form == 76 ? 7.0 : 3.0)
                    .pose(Script.Pose.HURT)
                    .lines(0.7);
                this.art(0, "sung_rush", 1.0, null, 6);
                this.sent(10, 8.5, 0.9, 0.6, 1.9);
                this.art(-4, this.form == 76 ? "sung_cut_O" : "sung_cut_X", 1.6, null, 9);
                if (this.form == 76) {
                    this.art(-4, "sung_bolt", 1.4, v(-0.3), 9);
                } else if (this.form == 75) {
                    this.art(-4, "sung_ice", 7.0, null, 16);
                } else if (this.form == 82) {
                    this.art(-4, "sung_crack", 1.8, v(0.0, 1.2, 0.0), 12);
                } else {
                    this.art(-4, "sung_smoke", 1.4, v(0.0), 1);
                }
            }

            this.cue(-4, "sung_impact_heavy", 1.0);
        }
    }

    private void hunt() {
        this.fly(7, v(3.4, 1.0, 0.0), 0.7).a(pt(0), v(0.8), IN, 0.0).clip("s_dash", 0.0, 7.0).lines(0.7);
        this.art(0, "sung_rush", 1.0, null, 7);
        this.cue(0, "sung_swift", 1.1);
        if (this.form >= 74 && this.variant == 1) {
            this.cut(7).v(v(3.4, 1.0, 0.0), v(4.2, 4.4, 0.0), OUT, 0.0).a(v(0.8), v(1.6), OUT, 0.0).clip("s_hand", 3.0, 12.0).pose(Script.Pose.HELD);
            this.art(0, "sung_authority", this.form == 81 ? 1.9 : 1.3, null, 14);
            this.hit(1, 0.08);
            this.cue(0, "sung_storm", 1.2);
            this.cut(5).v(v(4.2, 4.4, 0.0), v(6.6), IN, 0.0).clip("s_hand", 17.0, 21.0).pose(Script.Pose.FALL, 1.0).drill().lines(1.0);
            this.strike(0, 1.2);
            this.cut(12).v(v(6.6), v(6.8, -0.6, 0.0), SNAP, 0.0).clip("s_hand", 21.0, 28.0).pose(Script.Pose.LIE);
            this.crash(v(6.6), this.form == 81 ? 4.0 : 2.8);
            this.art(0, this.form == 75 ? "sung_thorns" : "sung_hands", 2.8, v(6.6), 14);
            this.cue(0, "sung_crash", 0.95);
        } else {
            for (int i = 0; i < 2; i++) {
                this.cut(7)
                    .a(v(i == 0 ? 0.8 : 2.4, 0.0, i == 0 ? 0.0 : 1.6), v(i == 0 ? 2.4 : 5.6, 0.0, i == 0 ? 1.6 : 1.2), IO, 0.0)
                    .v(v(3.4 + (double)i * 0.8, 1.0 + 0.4 * (double)i, 0.0), v(4.2 + (double)i * 0.8, 1.4 + 0.2 * (double)i, 0.0), OUT, 0.0)
                    .clip(i == 0 ? "slash1" : "slash2", 0.0, 7.0)
                    .pose(Script.Pose.HURT)
                    .lines(0.5);
                this.knife(4, (char)(Sung.dual(this.form) ? (i == 0 ? 'X' : 'l') : (i == 0 ? 'R' : 'L')), 1.1, 0.08, 1.0, 1.1 + 0.1 * (double)i);
                this.art(0, "sung_rush", 1.0, null, 6);
            }

            this.cut(6).a(v(5.6, 0.0, 1.2), v(3.6, 3.2, 0.0), OUT, 0.0).clip("s_fall", 3.0, 9.0).pose(Script.Pose.HURT);
            this.cut(6)
                .a(v(3.6, 3.2, 0.0), v(5.4), IN, 0.0)
                .v(v(5.0, 1.6, 0.0), v(7.0), IN, 0.0)
                .clip("s_fall", 9.0, 12.5)
                .pose(Script.Pose.FALL, 1.0)
                .drill()
                .lines(1.0);
            this.art(0, Sung.dual(this.form) ? "sung_cut_D" : "sung_cut_O", 1.5, null, 8);
            this.strike(0, 1.2);
            this.cue(0, "sung_cut", 0.8);
            this.cut(12).v(v(7.0), v(7.2, -0.6, 0.0), SNAP, 0.0).clip("s_fall", 12.5, 18.0).pose(Script.Pose.LIE);
            this.crash(v(7.0), 2.7);
            if (this.form == 76) {
                this.art(0, "sung_bolt", 1.8, v(7.0), 10);
            } else if (this.form >= 74) {
                this.art(0, "sung_thorns", 2.6, v(7.0), 13);
            }

            this.art(0, "sung_petals", 1.6, v(7.0, 0.5, 0.0), 22);
            this.cue(0, "sung_crash", 1.0);
        }
    }

    private void clinch() {
        if (Luffy.is(this.form)) {
            GrandLine.score(this);
        } else if (Sung.is(this.form)) {
            this.hook();
        } else if (Jin.is(this.form)) {
            this.snowGrip();
        } else if (this.variant == 1) {
            switch (this.form) {
                case 41:
                    this.oneStroke();
                    break;
                case 42:
                    this.kickAndCut();
                    break;
                case 43:
                case 44:
                default:
                    this.violetStep();
                    break;
                case 45:
                    this.blinding();
                    break;
                case 46:
                    this.burningTouch();
            }
        } else {
            switch (this.form) {
                case 1:
                case 2:
                case 3:
                    this.chainHook();
                    break;
                case 4:
                case 5:
                case 6:
                case 7:
                case 8:
                case 9:
                case 10:
                case 11:
                case 12:
                case 13:
                case 14:
                case 15:
                case 16:
                case 17:
                case 18:
                case 19:
                case 20:
                case 21:
                case 22:
                case 23:
                case 24:
                case 25:
                case 26:
                case 27:
                case 28:
                case 29:
                case 30:
                case 34:
                case 35:
                case 36:
                case 37:
                case 38:
                case 39:
                case 40:
                default:
                    this.soulRope();
                    break;
                case 31:
                case 32:
                case 33:
                    this.crystalBond();
                    break;
                case 41:
                    this.finger();
                    break;
                case 42:
                    this.changePlaces();
                    break;
                case 43:
                    this.weight();
                    break;
                case 44:
                    this.fromBehind();
                    break;
                case 45:
                    this.caught();
                    break;
                case 46:
                    this.throat();
                    break;
                case 47:
                    this.armBreaker();
                    break;
                case 48:
                    this.claws();
                    break;
                case 49:
                    this.blackCoffin();
            }
        }
    }

    private void step(int len, Script.Pt to, String clip, double a, double b, String sound) {
        this.ev(0, Script.Kind.VANISH, 0.9, pt(0, 0.0, 1.0, 0.0), 0, null);
        this.now.a(pt(0), to, SNAP, 0.0).clip(clip, a, b);
        this.cue(0, sound, 1.0);
    }

    private void sent(int len, double f, double u, double share, double power) {
        this.cut(len).v(this.now.victim.b(), v(f), OUT, u).pose(Script.Pose.TUMBLE, 1.0).drill();
        this.now.clip(this.now.clip, (double)this.now.from, (double)(this.now.from + 6.0F));
        this.slam(0, share, power);
        this.ev(0, Script.Kind.INVERT, 0.9, 2);
        this.cut(4).v(v(f), v(f + 0.7), OUT, 0.0).pose(Script.Pose.LIE);
        this.ev(0, Script.Kind.SHOCK, 2.6, v(f, 0.2, 0.0), 0, null);
    }

    private void throat() {
        this.cut(4).pose(Script.Pose.STAND);
        this.step(4, v(-0.98), "c_choke", 0.0, 4.0, "aizen_step");
        this.cut(4).clip("c_choke", 4.0, 8.0).pose(Script.Pose.HURT);
        this.hit(0, 0.08);
        this.ev(0, Script.Kind.SHOCK, 1.5, null, 2, null);
        this.ev(0, Script.Kind.RUMBLE, 0.6, 5);
        this.cue(0, "impact_heavy", 1.2);
        this.cut(12).clip("c_choke", 8.0, 22.0).v(v(0.0), v(0.02, 0.62, 0.0), IO, 0.0).pose(Script.Pose.HELD);
        this.art(0, "grip", 1.0, null, 30);
        this.art(0, "arcs", 0.8, null, 26);
        this.ev(2, Script.Kind.SHOCK, 3.4, v(-0.98, 0.1, 0.0), 0, null);
        this.cue(0, "aizen_pressure", 1.2);
        this.hit(4, 0.06);
        this.hit(9, 0.06);
        this.cut(14).clip("c_choke", 22.0, 36.0).pose(Script.Pose.HELD);
        this.art(5, "fistcharge", 1.0, null, 9);
        this.hit(3, 0.06);
        this.rumble(6, 0.5, 8);
        this.cue(5, "aizen_field", 1.4);
        this.cut(2).clip("c_choke", 36.0, 38.0).pose(Script.Pose.HURT);
        this.sent(9, 8.5, 1.1, 0.7, 2.0);
        this.now.clip("c_choke", 42.0, 48.0);
        this.art(-4, "arcs", 1.2, null, 10);
        this.cue(-4, "aizen_collapse", 1.3);
    }

    private void armBreaker() {
        this.cut(4).pose(Script.Pose.STAND);
        this.step(4, v(-1.0), "c_wrench", 0.0, 5.0, "aizen_step");
        this.cut(12).clip("c_wrench", 5.0, 14.0).v(v(0.0), v(0.0, 0.12, 0.0), IO, 0.0).pose(Script.Pose.HURT);
        this.hit(0, 0.1);
        this.art(0, "arcs", 0.7, null, 12);

        for (int i = 0; i < 4; i++) {
            this.ev(i * 3, Script.Kind.SPARKS, 0.7);
        }

        this.rumble(0, 0.5, 11);
        this.cue(0, "aizen_binding", 1.2);
        this.cut(4).clip("c_wrench", 14.0, 20.0).v(v(0.0, 0.12, 0.0), v(-0.25, 0.2, 0.0), IN, 0.0);
        this.cut(9).clip("c_wrench", 20.0, 30.0).v(v(-0.25, 0.2, 0.0), v(6.0), OUT, 1.2).pose(Script.Pose.TUMBLE, 1.2).drill();
        this.slam(0, 0.7, 1.8);
        this.ev(0, Script.Kind.INVERT, 0.9, 3);
        this.ev(0, Script.Kind.SLASH, 2.4, 2);
        this.art(0, "fountain", 1.1, null, 9);
        this.art(0, "blood", 2.6, null, 1);
        this.cue(0, "aizen_cut", 0.8);
        this.cue(0, "v5_break", 1.2);
        this.cut(4).v(v(6.0), v(6.6), OUT, 0.0).pose(Script.Pose.LIE);
    }

    private void caught() {
        this.cut(4).pose(Script.Pose.HURT);
        this.step(4, v(-0.95), "c_catch", 0.0, 4.0, "aizen_step");
        this.cut(11).clip("c_catch", 4.0, 14.0).pose(Script.Pose.HURT);
        this.hit(0, 0.08);
        this.ev(0, Script.Kind.SHOCK, 3.0, null, 2, null);
        this.art(0, "whiteshell", 1.0, null, 12);
        this.cue(0, "aizen_guard", 0.9);
        this.cut(6).clip("c_catch", 14.0, 21.0).v(v(0.0), v(-0.9, 2.1, 0.0), IN, 0.0).pose(Script.Pose.RISE);
        this.ev(0, Script.Kind.SHOCK, 2.0, null, 3, null);
        this.cut(4).clip("c_catch", 21.0, 25.0).v(v(-0.9, 2.1, 0.0), v(-2.4), IN, 0.0).pose(Script.Pose.FALL, 0.4).turn(140.0);
        this.cut(7).clip("c_catch", 25.0, 34.0).v(v(-2.4), v(-2.6), SNAP, 0.0).pose(Script.Pose.LIE).turn(180.0);
        this.slam(0, 0.7, 1.8);
        this.boom(0, 2.6, v(-2.5));
        this.ev(0, Script.Kind.INVERT, 0.9, 2);
        this.cue(0, "aizen_collapse", 1.1);
    }

    private void finger() {
        this.cut(4).pose(Script.Pose.STAND);
        this.step(4, v(-1.05), "c_44_point", 0.0, 5.0, "aizen_step");
        this.cut(15).clip("c_44_point", 5.0, 6.0).pose(Script.Pose.HURT);
        this.hit(0, 0.06);
        this.art(0, "ripple", 3.6, v(0.0), 16);
        this.art(0, "tip", 1.0, null, 15);
        this.cue(0, "aizen_seal", 1.2);
        this.sent(9, 10.0, 0.6, 0.8, 2.2);
        this.now.clip("c_44_point", 8.0, 20.0);
        this.ev(-9, Script.Kind.SHOCK, 5.0, null, 2, null);
        this.cue(-9, "aizen_pressure", 1.0);
        this.cue(-9, "cine_sonic", 1.2);
    }

    private void changePlaces() {
        this.cut(5).a(pt(0)).v(v(0.0), pt(0, 0.5, 0.0, 0.0), IN, 0.0).clip("c_41_show", 20.0, 28.0).pose(Script.Pose.STAND);
        this.art(0, "images", 3.0, pt(0), 16);
        this.cue(0, "aizen_doubles", 1.0);
        this.cut(4).hide().pose(Script.Pose.STAND);
        this.art(0, "shatter", 2.2, pt(0, 0.0, 1.1, 0.0), 26);
        this.ev(0, Script.Kind.VANISH, 1.0, pt(0, 0.0, 1.0, 0.0), 0, null);
        this.cue(0, "aizen_hypnosis", 1.2);
        this.cut(12).a(pt(0, -0.9, 0.0, 0.0)).v(pt(0, 0.5, 0.0, 0.0)).clip("c_42_behind", 3.0, 14.0).pose(Script.Pose.HURT);
        this.hit(0, 0.12);
        this.ev(0, Script.Kind.SPARKS, 1.0);
        this.cue(0, "aizen_pierce", 1.1);
        this.cut(3).clip("c_42_cut", 0.0, 5.0).pose(Script.Pose.HURT);
        this.cut(9).clip("c_42_cut", 6.0, 20.0).v(pt(0, 0.5, 0.0, 0.0), pt(0, 4.4, 0.0, 0.0), OUT, 0.5).pose(Script.Pose.TUMBLE, 0.6);
        this.slam(0, 0.75, 1.5);
        this.ev(0, Script.Kind.SLASH, 3.4, 1);
        this.art(0, "blood", 1.8, null, 1);
        this.ev(0, Script.Kind.INVERT, 0.9, 2);
        this.cue(0, "aizen_cut", 0.9);
        this.cut(3).pose(Script.Pose.LIE);
    }

    private void weight() {
        this.cut(8).clip("c_43_palm", 0.0, 9.0).pose(Script.Pose.STAND);
        this.art(0, "gravity", 3.6, null, 34);
        this.cue(0, "aizen_pressure", 0.9);
        this.cut(9).clip("c_43_palm", 9.0, 14.0).pose(Script.Pose.KNEEL);
        this.hit(0, 0.12);
        this.boom(0, 2.4, v(0.0));
        this.rumble(0, 0.8, 10);
        this.hit(5, 0.08);
        this.cut(8).clip("c_43_crush", 0.0, 8.0).pose(Script.Pose.KNEEL);
        this.hit(2, 0.08);
        this.ev(0, Script.Kind.SHOCK, 5.0, v(0.0, 0.1, 0.0), 0, null);
        this.cut(9).clip("c_43_crush", 8.0, 18.0).v(v(0.0), v(0.0, -0.7, 0.0), SNAP, 0.0).pose(Script.Pose.LIE);
        this.slam(0, 0.7, 2.2);
        this.boom(0, 4.0, v(0.0));
        this.ev(0, Script.Kind.INVERT, 0.9, 3);
        this.art(0, "runes", 2.6, v(0.0), 12);
        this.cue(0, "aizen_collapse", 0.9);
    }

    private void fromBehind() {
        this.cut(5).a(pt(0)).hide().pose(Script.Pose.STAND);
        this.ev(0, Script.Kind.VANISH, 1.2, pt(0, 0.0, 1.0, 0.0), 0, null);
        this.cue(0, "aizen_step", 1.0);
        this.cut(12).a(v(1.05)).clip("c_44_polite", 4.0, 13.0).pose(Script.Pose.STAND);
        this.ev(0, Script.Kind.VANISH, 0.8);
        this.art(0, "eyes", 0.22, null, 13);
        this.cut(3).a(v(1.05)).clip("c_41_iai", 11.0, 14.0).pose(Script.Pose.HURT);
        this.cut(3).a(v(1.05), v(-3.2), SNAP, 0.0).clip("c_41_iai", 14.0, 17.0).pose(Script.Pose.HURT);
        this.ev(0, Script.Kind.SLASH, 3.8, 1);
        this.hit(1, 0.25);
        this.cue(0, "aizen_unsheathe", 1.1);
        this.cut(6).clip("c_41_iai", 17.0, 24.0).away().pose(Script.Pose.HURT);
        this.cut(8).clip("c_41_iai", 24.0, 34.0).away().v(v(0.0), v(2.6), OUT, 0.4).pose(Script.Pose.TUMBLE, 0.5);
        this.slam(0, 0.6, 1.5);
        this.art(0, "blood", 2.6, null, 1);
        this.art(0, "cutside", 2.6, v(0.0, 1.0, 0.0), 14);
        this.ev(0, Script.Kind.INVERT, 0.9, 2);
        this.cue(0, "aizen_cut", 0.85);
    }

    private void claws() {
        this.cut(5).pose(Script.Pose.HURT);
        this.step(5, v(-1.5), "c_16_claw", 0.0, 5.0, "aizen_step");

        for (int i = 0; i < 3; i++) {
            this.cut(6)
                .clip("c_16_claw", 5.0, 10.0)
                .v(v((double)i * 0.5), v((double)i * 0.5 + 0.5, (double)i * 0.35, 0.0), OUT, 0.0)
                .a(v(-1.5 + (double)i * 0.5), v(-1.0 + (double)i * 0.5), OUT, 0.0)
                .pose(Script.Pose.HURT);
            this.hit(1, 0.09);
            this.ev(1, Script.Kind.SLASH, 2.3, 4);
            this.ev(1, Script.Kind.SPARKS, 1.0);
            this.art(1, "blood", 1.0, null, 1);
            this.rumble(1, 0.6, 4);
            this.cue(1, i % 2 == 0 ? "aizen_cut" : "aizen_flash", 0.8 + (double)i * 0.1);
        }

        this.cut(6).a(v(0.0), v(0.5, 1.4, 0.0), OUT, 0.0).clip("c_slam_ground", 4.0, 12.0).pose(Script.Pose.HURT);
        this.art(0, "jaws", 1.2, null, 12);
        this.cut(8)
            .a(v(0.5, 1.4, 0.0), v(0.4), SNAP, 0.0)
            .clip("c_slam_ground", 13.0, 24.0)
            .v(v(1.5, 0.7, 0.0), v(1.7, -0.4, 0.0), SNAP, 0.0)
            .pose(Script.Pose.LIE);
        this.slam(0, 0.7, 2.0);
        this.boom(0, 3.4, v(1.7));
        this.ev(0, Script.Kind.INVERT, 0.9, 3);
        this.cue(0, "aizen_collapse", 1.0);
    }

    private void blackCoffin() {
        this.cut(7).clip("c_49_strain", 0.0, 8.0).pose(Script.Pose.HURT);
        this.art(0, "runes", 2.4, v(0.0), 30);
        this.cue(0, "aizen_binding", 0.9);
        this.cut(16).clip("c_49_strain", 8.0, 20.0).v(v(0.0), v(0.0, 0.7, 0.0), IO, 0.0).pose(Script.Pose.HELD);
        this.ev(0, Script.Kind.COFFIN, 1.0, v(0.0), 26, null);

        for (int i = 0; i < 3; i++) {
            this.hit(3 + i * 4, 0.05);
        }

        this.cue(0, "aizen_field", 0.8);
        this.cut(4).clip("c_49_release", 0.0, 8.0).pose(Script.Pose.HELD);
        this.cut(9).clip("c_49_release", 8.0, 18.0).v(v(0.0, 0.7, 0.0), v(0.0), IN, 0.0).pose(Script.Pose.LIE);
        this.slam(0, 0.8, 2.2);
        this.art(0, "spears", 12.0, v(0.0), 10);
        this.ev(0, Script.Kind.PILLAR, 1.6, v(0.0), 14, null);
        this.ev(0, Script.Kind.INVERT, 0.9, 3);
        this.boom(0, 3.0, v(0.0));
        this.cue(0, "aizen_coffin", 1.1);
        this.cue(0, "aizen_pierce", 0.8);
    }

    private void oneStroke() {
        this.cut(12).clip("c_41_iai", 2.0, 12.0).pose(Script.Pose.STAND);
        this.art(0, "tip", 0.8, pt(0, 0.4, 1.1, 0.0), 12);
        this.cue(0, "aizen_unsheathe", 1.0);
        this.cut(2).a(pt(0), v(2.6), SNAP, 0.0).clip("c_41_iai", 12.0, 15.0).pose(Script.Pose.HURT);
        this.ev(0, Script.Kind.VANISH, 1.2, pt(0, 0.0, 1.0, 0.0), 0, null);
        this.ev(1, Script.Kind.SLASH, 5.2, 1);
        this.cut(6).a(v(2.6)).clip("c_41_iai", 15.0, 24.0).away().pose(Script.Pose.HURT);
        this.cut(8).clip("c_41_iai", 24.0, 34.0).away().v(v(0.0), v(-2.2), OUT, 0.6).pose(Script.Pose.TUMBLE, 0.6);
        this.slam(0, 0.95, 1.9);
        this.art(0, "cutside", 3.6, v(0.0, 1.0, 0.0), 16);
        this.art(0, "blood", 2.4, null, 1);
        this.ev(0, Script.Kind.INVERT, 0.9, 3);
        this.cue(0, "aizen_cut", 0.8);
    }

    private void kickAndCut() {
        this.cut(4).pose(Script.Pose.STAND);
        this.step(4, v(-1.1), "c_11_knee", 0.0, 5.0, "aizen_step");
        this.cut(9).clip("c_11_axe", 12.0, 20.0).v(v(0.0), v(1.0, 2.7, 0.0), OUT, 0.0).pose(Script.Pose.RISE);
        this.slam(0, 0.25, 1.3);
        this.ev(0, Script.Kind.SHOCK, 2.4, null, 3, null);
        this.cue(0, "impact_heavy", 1.1);
        this.cut(6).a(v(-1.1), v(-0.5), IO, 0.0).clip("c_42_cut", 0.0, 5.0).v(v(1.0, 2.7, 0.0), v(1.0, 0.7, 0.0), IN, 0.0).pose(Script.Pose.FALL, 0.4);
        this.cut(9).a(v(-0.5), v(2.6), SNAP, 0.0).clip("c_42_cut", 6.0, 22.0).v(v(1.0, 0.7, 0.0), v(-1.6), OUT, 0.4).away().pose(Script.Pose.TUMBLE, 0.8);
        this.slam(0, 0.7, 1.8);
        this.ev(0, Script.Kind.SLASH, 4.0, 1);
        this.art(0, "blood", 2.0, null, 1);
        this.ev(0, Script.Kind.INVERT, 0.9, 2);
        this.cue(0, "aizen_cut", 0.9);
    }

    private void blinding() {
        double[][] n = new double[][]{{-1.4, 0.0}, {1.5, 1.2}, {-0.6, -1.6}, {0.8, 1.6}, {1.6, -0.8}, {-1.5, 0.3}};
        this.cut(4).hide().pose(Script.Pose.STAND);
        this.ev(0, Script.Kind.VANISH, 1.2, pt(0, 0.0, 1.0, 0.0), 0, null);
        this.cue(0, "aizen_flash", 1.2);

        for (int i = 0; i < 5; i++) {
            this.cut(4).a(v(n[i][0], 0.0, n[i][1]), v(n[i + 1][0], 0.0, n[i + 1][1]), SNAP, 0.0).clip("slash" + (i % 2 + 1), 2.0, 7.0).pose(Script.Pose.HURT);
            this.ev(1, Script.Kind.SLASH, 2.2, 1);
            this.hit(1, 0.07);
            this.ev(0, Script.Kind.VANISH, 0.5);
            this.rumble(1, 0.4, 3);
            this.cue(0, "aizen_flash", 1.1 + (double)i * 0.07);
        }

        this.cut(5).a(v(-1.5, 0.0, 0.3), v(-1.5), IO, 0.0).clip("c_42_cut", 0.0, 5.0).pose(Script.Pose.HURT);
        this.sent(9, 7.5, 0.8, 0.6, 1.8);
        this.now.clip("c_42_cut", 14.0, 24.0);
        this.ev(-9, Script.Kind.SLASH, 4.0, 3);
        this.cue(-9, "aizen_cut", 1.0);
    }

    private void burningTouch() {
        this.cut(4).pose(Script.Pose.STAND);
        this.step(4, v(-1.02), "c_46_touch", 0.0, 14.0, "aizen_step");
        this.cut(16).clip("c_46_touch", 14.0, 24.0).pose(Script.Pose.HURT);
        this.art(0, "ash", 1.5, null, 22);
        this.art(0, "arcs", 0.9, null, 16);

        for (int i = 0; i < 4; i++) {
            this.hit(i * 4, 0.06);
        }

        this.rumble(0, 0.5, 14);
        this.cue(0, "aizen_field", 1.2);
        this.sent(9, 7.0, 0.7, 0.75, 1.9);
        this.now.clip("c_46_touch", 24.0, 36.0);
        this.ev(-9, Script.Kind.PILLAR, 1.2, null, 10, null);
        this.art(-9, "ashcloud", 1.6, v(0.0, 1.0, 0.0), 14);
        this.cue(-9, "aizen_collapse", 1.2);
    }

    private void violetStep() {
        this.cut(4).hide().pose(Script.Pose.STAND);
        this.ev(0, Script.Kind.VANISH, 1.3, pt(0, 0.0, 1.0, 0.0), 0, null);
        this.art(0, "butterflies", 1.0, pt(0, 0.0, 1.0, 0.0), 24);
        this.cue(0, "aizen_step", 1.2);
        this.cut(7).a(v(1.2, 0.3, 0.8)).clip("slash2", 2.0, 9.0).pose(Script.Pose.HURT);
        this.ev(0, Script.Kind.VANISH, 0.8);
        this.hit(2, 0.18);
        this.ev(2, Script.Kind.SLASH, 2.6, 1);
        this.cue(2, "aizen_flash", 1.1);
        this.cut(3).hide().pose(Script.Pose.HURT);
        this.ev(0, Script.Kind.VANISH, 0.9);
        this.cut(8).a(v(-1.2, 3.2, 0.0), v(-0.9, 3.0, 0.0), IO, 0.0).clip("c_47_swoop", 0.0, 6.0).pose(Script.Pose.HURT);
        this.ev(0, Script.Kind.VANISH, 1.0);
        this.art(0, "tip", 1.6, v(-0.7, 3.6, 0.0), 8);
        this.cut(8).a(v(-0.9, 3.0, 0.0), v(-0.7), SNAP, 0.0).clip("c_47_swoop", 6.0, 12.0).v(v(0.0), v(0.3, -0.4, 0.0), SNAP, 0.0).pose(Script.Pose.LIE);
        this.slam(0, 0.8, 2.0);
        this.boom(0, 3.0, v(0.3));
        this.ev(0, Script.Kind.INVERT, 0.9, 2);
        this.cue(0, "aizen_collapse", 1.2);
    }

    private void chainHook() {
        this.cut(6).clip("c_2_hook", 0.0, 7.0).pose(Script.Pose.STAND);
        this.art(2, "chain", 0.1, null, 26);
        this.cue(0, "hook", 1.0);
        this.cut(4).clip("c_2_hook", 7.0, 9.0).pose(Script.Pose.HURT);
        this.hit(0, 0.12);
        this.ev(0, Script.Kind.SPARKS, 1.2);
        this.art(0, "blood", 1.0, null, 1);
        this.cut(9).clip("c_2_hook", 9.0, 16.0).v(v(0.0), pt(0, 1.7, 0.3, 0.0), IN, 0.9).pose(Script.Pose.FLY).lines(0.4);
        this.ev(0, Script.Kind.SHOCK, 2.0, null, 2, null);
        this.cue(0, "motor", 1.2);
        this.cut(5).clip(this.form == 3 ? "c_3_heave" : "c_2_overhead", 1.0, 5.0).v(pt(0, 1.7, 0.3, 0.0)).pose(Script.Pose.HURT);
        this.cut(9)
            .clip(this.form == 3 ? "c_3_heave" : "c_2_overhead", this.form == 3 ? 10.0 : 7.0, this.form == 3 ? 18.0 : 13.0)
            .v(pt(0, 1.7, 0.3, 0.0), pt(0, 2.2, -0.3, 0.0), SNAP, 0.0)
            .pose(Script.Pose.LIE);
        this.slam(0, 0.75, 1.9);
        this.boom(0, 2.6, pt(0, 2.0, 0.0, 0.0));
        this.ev(0, Script.Kind.INVERT, 0.9, 2);
        this.art(0, "blood", 2.6, null, 1);
        this.art(0, "grind", 1.4, null, 8);
        this.cue(0, "crash", 1.1);
        this.cue(0, "rip", 1.2);
    }

    private void soulRope() {
        this.cut(7).clip("c_24_pull", 0.0, 9.0).pose(Script.Pose.STAND);
        this.art(2, this.form == 13 ? "cloth" : "rope", 0.09, null, 26);
        this.ev(4, Script.Kind.SHOCK, 1.6, null, 2, null);
        this.cue(0, "ichi_guard", 1.2);
        this.cut(5).clip("c_24_pull", 9.0, 17.0).pose(Script.Pose.HURT);
        this.hit(0, 0.1);
        this.art(0, "arcs", 0.6, null, 10);
        this.cut(8).clip("c_24_pull", 18.0, 26.0).v(v(0.0), pt(0, 1.75, 0.2, 0.0), IN, 0.7).pose(Script.Pose.FLY).lines(0.4);
        this.cue(0, "ichi_dash", 1.1);
        String clip = this.form == 11
            ? "c_11_knee"
            : (
                this.form == 12
                    ? "c_12_shove"
                    : (
                        this.form == 17
                            ? "c_17_flick"
                            : (
                                this.form == 19
                                    ? "c_19_palm"
                                    : (this.form == 21 ? "c_21_shear" : (this.form == 23 ? "slash5" : (this.form == 18 ? "slash3" : "smash")))
                            )
                    )
            );
        int land = this.form == 21
            ? 7
            : (this.form == 23 ? 9 : (this.form == 18 ? 7 : (this.form != 11 && this.form != 12 && this.form != 17 && this.form != 19 ? 13 : 6)));
        this.cut(5).clip(clip, (double)Math.max(0, land - 5), (double)(land - 1)).v(pt(0, 1.75, 0.2, 0.0)).pose(Script.Pose.HURT);
        this.cut(9).clip(clip, (double)land, (double)(land + 7)).v(pt(0, 1.75, 0.2, 0.0), pt(0, 8.0, 0.0, 0.0), OUT, 0.9).pose(Script.Pose.TUMBLE, 1.0).drill();
        this.slam(0, 0.75, 1.9);
        if (this.form != 11 && this.form != 12 && this.form != 19) {
            this.ev(0, Script.Kind.SLASH, 3.6, this.form == 21 ? 2 : 1);
        }

        this.ev(0, Script.Kind.INVERT, 0.9, 2);
        this.ev(0, Script.Kind.SHOCK, 3.2, null, 2, null);
        this.cue(0, this.form == 11 ? "ichi_hit" : "ichi_slash2", 0.9);
        this.cue(0, "impact_heavy", 1.0);
        this.cut(3).pose(Script.Pose.LIE);
    }

    private void crystalBond() {
        this.cut(6).clip("c_31_snap", 0.0, 10.0).pose(Script.Pose.HURT);
        this.art(0, "mirrors", 6.0, v(0.0), 26);
        this.cue(0, "mirror_shift", 1.1);
        this.cut(15).clip("c_31_snap", 10.0, 13.0).v(v(0.0), v(0.0, 0.35, 0.0), IO, 0.0).pose(Script.Pose.HELD);
        this.art(0, "crystal", 1.0, null, 15);

        for (int i = 0; i < 3; i++) {
            this.hit(2 + i * 4, 0.05);
        }

        this.cut(8).clip("c_31_snap", 13.0, 24.0).v(v(0.0, 0.35, 0.0), v(0.0), IN, 0.0).pose(Script.Pose.SLUMP);
        this.slam(0, 0.85, 1.8);
        this.art(0, "shatter", 3.0, v(0.0, 1.2, 0.0), 26);
        this.ev(0, Script.Kind.SLASH, 2.6, 3);
        this.ev(0, Script.Kind.INVERT, 0.9, 3);
        this.cue(0, "v5_break", 1.0);
    }

    private void chase() {
        if (Luffy.is(this.form)) {
            GrandLine.score(this);
        } else if (Sung.is(this.form)) {
            this.hunt();
        } else if (Jin.is(this.form)) {
            this.snowTrail();
        } else {
            if (this.form <= 3) {
                if (this.variant == 1) {
                    this.headlong();
                } else if (this.variant == 2) {
                    this.towed();
                } else {
                    this.hooked();
                }
            } else if (this.form <= 13) {
                if (this.variant == 1) {
                    this.runUp();
                } else {
                    this.shoulder();
                }
            } else if (this.form != 15 && this.form != 16) {
                if (this.form == 19) {
                    this.skate();
                } else if (Mirror.is(this.form) && this.form < 41) {
                    if (this.variant == 1) {
                        this.returned();
                    } else {
                        this.fromPane();
                    }
                } else if (this.form >= 41) {
                    if (this.variant == 1) {
                        this.nail();
                    } else {
                        this.waiting();
                    }
                } else if (this.variant == 1) {
                    this.overtake();
                } else {
                    this.above();
                }
            } else if (this.variant == 1) {
                this.maul();
            } else {
                this.ground();
            }
        }
    }

    private void strike(int dt, double power) {
        this.hit(dt, 0.3);
        this.ev(dt, Script.Kind.INVERT, 0.9, 3);
        this.ev(dt, Script.Kind.SHOCK, 2.4 * power, null, 2, null);
        this.ev(dt, Script.Kind.SPARKS, 1.2);
        this.rumble(dt, power, 6);
        this.cue(dt, "cine_boom", 1.25);
    }

    private void crash(Script.Pt at, double r) {
        this.hit(0, 0.45);
        this.ev(0, Script.Kind.WHITE, 0.4);
        this.boom(0, r, at);
        this.rumble(0, 1.7, 16);
        this.cue(0, "cine_boom", 0.85);
    }

    private Script.Cut fly(int len, Script.Pt to, double mix) {
        return this.cut(len).v(v(0.0), to, L, 0.0).pose(Script.Pose.FLY).cam(c(mix, 150.0, 126.0, 5.0, 4.8, 0.8, 0.7, 1.12, 1.08).flow());
    }

    private void hooked() {
        this.fly(8, v(4.0, 1.0, 0.0), 0.4).clip("c_2_hook", 0.0, 8.0);
        this.art(3, "chain", 0.1, null, 34);
        this.cue(3, "hook", 1.0);
        this.cut(7)
            .v(v(4.0, 1.0, 0.0), v(3.6, 1.0, 0.0), OUT, 0.0)
            .clip("c_2_hook", 8.0, 15.0)
            .pose(Script.Pose.HELD)
            .cam(c(0.6, 100.0, 90.0, 5.4, 4.6, 0.2, 0.3, 1.0, 0.92));
        this.strike(1, 0.9);
        this.cut(11)
            .v(v(3.6, 1.0, 0.0), pt(0, -6.0, 0.0, 0.0), IN, 5.0)
            .clip("c_2_overhead", 0.0, 9.0)
            .pose(Script.Pose.FALL, 0.5)
            .lines(0.8)
            .cam(c(0.2, 80.0, 92.0, 8.6, 8.0, 1.0, 1.4, 1.15, 1.1));
        this.cue(0, "cyclone", 1.0);
        this.cut(18)
            .v(pt(0, -6.0, 0.0, 0.0), pt(0, -6.0, -0.8, 0.0), SNAP, 0.0)
            .clip("c_2_overhead", 9.0, 14.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.7, 90.0, 70.0, 7.0, 6.0, 0.8, 1.8, 1.05, 1.0));
        this.crash(pt(0, -6.0, 0.0, 0.0), 3.8);
        this.art(0, "blood", 2.0, null, 1);
        this.cue(0, "crash", 1.0);
    }

    private void headlong() {
        this.fly(8, v(4.0, 1.0, 0.0), 0.4).a(pt(0), v(-1.0), IN, 0.0).clip("c_2_sawrun", 0.0, 8.0).lines(0.6);
        this.art(0, "grind", 1.4, null, 8);
        this.cue(0, "motor", 1.0);
        this.cut(11)
            .a(v(-1.0), v(6.2, 0.7, 0.0), L, 1.6)
            .v(v(4.0, 1.0, 0.0), v(7.6, 0.6, 0.0), L, 0.0)
            .clip("c_2_headsaw", 0.0, 18.0)
            .pose(Script.Pose.RISE)
            .lines(0.9)
            .cam(c(0.5, 80.0, 100.0, 5.6, 4.4, 0.0, 0.1, 1.15, 1.0));
        this.cue(2, "dive", 1.0);
        this.cut(16)
            .a(v(6.2, 0.7, 0.0), v(8.6, 0.0, 0.0), L, 0.0)
            .v(v(7.6, 0.6, 0.0), v(10.0, 0.0, 0.0), L, 0.0)
            .clip("c_2_tear", 0.0, 16.0)
            .pose(Script.Pose.LIE)
            .drill()
            .cam(c(0.5, 100.0, 40.0, 3.6, 3.0, 0.2, 0.6, 0.98, 0.9));
        this.strike(0, 1.2);
        this.art(0, "fountain", 0.6, null, 15);
        this.cue(0, "rip", 1.1);

        for (int i = 1; i < 4; i++) {
            this.ev(i * 4, Script.Kind.SPARKS, 2.0);
        }

        this.cut(16)
            .v(v(10.0), v(10.4, -0.6, 0.0), SNAP, 0.0)
            .clip("c_2_apart", 6.0, 14.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.5, 60.0, 80.0, 4.0, 5.6, 0.0, 0.8, 0.98, 1.05));
        this.crash(v(10.0), 3.4);
        this.art(0, "blood", 3.4, null, 1);
    }

    private void towed() {
        this.fly(8, v(4.0, 1.0, 0.0), 0.4).clip("c_2_hook", 0.0, 8.0);
        this.art(3, "chain", 0.1, null, 16);
        this.cue(3, "hook", 1.1);
        this.cut(9)
            .a(pt(0), v(3.4, 0.5, 0.0), IN, 0.6)
            .v(v(4.0, 1.0, 0.0), v(4.6, 0.2, 0.0), L, 0.0)
            .clip("c_1_dropkick", 0.0, 9.0)
            .pose(Script.Pose.HELD)
            .lines(1.0)
            .cam(c(0.3, 150.0, 120.0, 4.6, 4.0, 0.0, 0.2, 1.15, 1.0));
        this.cut(16)
            .a(v(3.4), w(-1.2), IO, 0.0)
            .v(v(4.6, -0.5, 0.0), w(0.0, -0.5), IO, 0.0)
            .clip("c_2_tear", 3.0, 20.0)
            .pose(Script.Pose.LIE)
            .tilt(6.0)
            .drill()
            .lines(1.0)
            .cam(c(0.6, 130.0, 60.0, 4.8, 5.4, 0.0, 0.8, 1.15, 1.2));
        this.strike(0, 1.1);
        this.art(0, "grind", 2.0, null, 16);
        this.cue(0, "rip", 1.2);
        this.cue(0, "cine_rumble", 1.1);
        this.cut(16)
            .v(w(0.0, -0.5), w(1.4, -0.6), OUT, 0.7)
            .clip("c_haymaker", 6.0, 14.0)
            .pose(Script.Pose.TUMBLE, 0.5)
            .cam(c(0.8, 60.0, 74.0, 6.0, 7.0, 0.6, 1.8, 1.05, 1.0));
        this.crash(w(0.0), 3.6);
        this.art(0, "blood", 2.4, null, 1);
    }

    private void runUp() {
        this.fly(9, v(4.5, 1.0, 0.0), 0.4)
            .a(pt(0), v(0.5), IN, 0.0)
            .clip(this.form == 13 ? "c_13_drag" : (this.form == 12 ? "c_12_run" : "c_1_run"), 0.0, 9.0)
            .lines(0.6);
        this.cue(0, "ichi_dash", 1.0);
        this.cut(12)
            .a(v(0.5), v(5.6, 3.6, 0.0), OUT, 0.4)
            .v(v(4.5, 1.0, 0.0), v(6.6, 0.6, 0.0), L, 0.0)
            .clip(this.form == 11 ? "c_11_axe" : "c_12_split", 0.0, this.form == 11 ? 20.0 : 12.0)
            .pose(Script.Pose.RISE)
            .cam(c(0.4, 60.0, 40.0, 5.4, 4.4, -1.2, -0.8, 1.08, 0.95));
        this.cut(4)
            .a(v(5.6, 3.6, 0.0), v(5.8, 0.2, 0.0), IN, 0.0)
            .clip(this.form == 11 ? "c_11_axe" : "c_12_split", this.form == 11 ? 22.0 : 13.0, this.form == 11 ? 28.0 : 18.0)
            .pose(Script.Pose.HURT)
            .lines(1.0)
            .cam(c(0.6, 90.0, 90.0, 4.6, 4.2, 0.1, 0.1, 1.0, 0.94));
        this.cut(18).v(v(6.6, 0.6, 0.0), v(7.0, -0.7, 0.0), SNAP, 0.0).pose(Script.Pose.LIE).cam(c(0.6, 88.0, 68.0, 3.6, 5.4, 0.2, 1.4, 0.88, 1.0));
        this.strike(0, 1.3);
        this.crash(v(7.0), 3.8);
        if (this.form != 11) {
            this.ev(0, Script.Kind.SLASH, 3.4, 1);
        }
    }

    private void shoulder() {
        this.fly(10, v(5.0, 0.8, 0.0), 0.4).a(pt(0), v(3.4), IN, 0.0).clip("c_1_run", 0.0, 10.0).lines(0.7);
        this.cue(0, "ichi_dash", 0.9);
        this.cut(5).clip("c_11_spin", 3.0, 8.0).pose(Script.Pose.HURT).cam(c(0.5, 104.0, 98.0, 3.4, 3.0, 0.0, 0.0, 0.95, 0.88));
        this.cut(12)
            .v(v(5.0, 0.8, 0.0), w(0.0), L, 0.6)
            .clip("c_11_spin", 8.0, 16.0)
            .pose(Script.Pose.TUMBLE, 1.4)
            .drill()
            .lines(0.9)
            .cam(c(0.8, 66.0, 100.0, 6.0, 7.0, 0.6, 1.4, 1.15, 1.2));
        this.strike(0, 1.4);
        this.cue(0, "impact_heavy", 1.0);
        this.cut(18).v(w(0.0), w(0.8, -0.6), OUT, 0.0).pose(Script.Pose.LIE).cam(c(1.0, 140.0, 122.0, 8.0, 7.0, 1.0, 2.6, 1.1, 1.0));
        this.crash(w(0.0), 3.6);
    }

    private void above() {
        this.fly(6, v(3.0, 1.6, 0.0), 1.0).hide().clip("c_hover", 0.0, 6.0);
        this.ev(0, Script.Kind.VANISH, 1.1);
        this.cue(0, "cine_vanish", 1.0);
        this.cut(8)
            .a(v(2.6, 5.4, 0.0), v(2.5, 4.0, 0.0), IN, 0.0)
            .v(v(3.0, 1.6, 0.0), v(3.2, 2.2, 0.0), OUT, 0.0)
            .clip("c_12_split", 4.0, 12.0)
            .pose(Script.Pose.RISE)
            .cam(c(0.3, 196.0, 184.0, 4.6, 3.8, 1.6, 1.2, 1.0, 0.92));
        this.ev(0, Script.Kind.VANISH, 1.1);
        this.cut(4).clip("c_12_split", 13.0, 16.0).pose(Script.Pose.HURT).cam(c(0.6, 92.0, 90.0, 3.0, 2.8, 0.2, 0.2, 0.88, 0.84).roll(-9.0, -10.0));
        this.strike(1, 1.3);
        this.ev(1, Script.Kind.SLASH, 3.0, 1);
        this.cut(7)
            .v(v(3.2, 2.2, 0.0), v(7.0), IN, 0.0)
            .clip("c_12_split", 16.0, 17.0)
            .pose(Script.Pose.FALL, 1.0)
            .drill()
            .lines(1.0)
            .cam(c(1.0, 60.0, 66.0, 6.6, 6.0, 0.8, 0.8, 1.15, 1.25).await());
        this.ev(0, Script.Kind.WAVE, 3.4, v(7.0), 7, null);
        this.cue(0, "ichi_wave", 1.0);
        this.cut(16)
            .a(v(2.5, 4.0, 0.0), v(2.5), IN, 0.0)
            .v(v(7.0), v(7.0, -0.8, 0.0), SNAP, 0.0)
            .clip("c_land", 0.0, 12.0)
            .pose(Script.Pose.LIE)
            .cam(c(1.0, 130.0, 112.0, 9.0, 8.0, 1.4, 3.6, 1.12, 1.0));
        this.crash(v(7.0), 4.0);
    }

    private void overtake() {
        this.fly(6, v(3.5, 1.2, 0.0), 1.0).hide().clip("c_hover", 0.0, 6.0);
        this.ev(0, Script.Kind.VANISH, 1.1);
        this.cue(0, "cine_vanish", 1.0);
        double[][] n = new double[][]{{5.2, 1.0, 1.4}, {2.2, 1.8, -1.6}, {5.4, 0.6, -1.2}, {2.0, 0.0, 0.4}};

        for (int i = 0; i < 3; i++) {
            this.cut(5)
                .a(v(n[i][0], n[i][1], n[i][2]), v(n[i + 1][0], n[i + 1][1], n[i + 1][2]), SNAP, 0.0)
                .clip("slash" + (i % 2 + 1), 2.0, 7.0)
                .pose(Script.Pose.HURT)
                .lines(0.6)
                .cam(c(0.7, (double)(80 + i * 70), (double)(92 + i * 70), 4.4, 4.0, 0.3, 0.3, 1.05, 0.98));
            this.ev(1, Script.Kind.SLASH, 2.2, 1);
            this.ev(1, Script.Kind.RUMBLE, 0.7, 4);
            this.cue(0, "aizen_flash", 1.1 + 0.1 * (double)i);
            if (i == 1) {
                this.hit(1, 0.12);
            }
        }

        this.cut(12)
            .v(v(3.5, 1.2, 0.0), w(0.0), L, 0.5)
            .clip("lunge", 6.0, 13.0)
            .pose(Script.Pose.TUMBLE, 1.5)
            .drill()
            .lines(1.0)
            .cam(c(0.9, 64.0, 104.0, 6.0, 7.4, 0.7, 1.6, 1.2, 1.25));
        this.strike(0, 1.3);
        this.cue(0, "cine_sonic", 1.0);
        this.cut(16).v(w(0.0), w(1.0, -0.8), OUT, 0.0).pose(Script.Pose.LIE).cam(c(1.0, 140.0, 122.0, 9.0, 8.0, 1.2, 3.0, 1.12, 1.0));
        this.crash(w(0.0), 4.0);
    }

    private void ground() {
        this.fly(6, v(2.6, 0.5, 0.0), 1.0).hide().clip("c_hover", 0.0, 6.0);
        this.cue(0, "cine_vanish", 0.6);
        this.cut(5).a(v(1.7, 0.2, 0.0)).clip("c_15_grip", 0.0, 6.0).pose(Script.Pose.HELD).cam(c(0.6, 96.0, 88.0, 3.0, 2.6, 0.2, 0.2, 0.9, 0.82));
        this.strike(1, 1.0);
        this.cut(16)
            .a(v(1.7), w(-0.9), IO, 0.0)
            .v(v(2.6, 0.3, 0.0), w(0.0, 0.3), IO, 0.0)
            .clip("c_15_faceplant", 0.0, 24.0)
            .pose(Script.Pose.HELD)
            .drill()
            .lines(1.0)
            .cam(c(0.7, 130.0, 50.0, 4.6, 5.6, 0.0, 1.0, 1.15, 1.25));
        this.cue(0, "cine_rumble", 1.0);
        this.rumble(1, 1.0, 15);
        this.cut(16)
            .v(w(0.0, 0.3), w(0.0, -0.9), SNAP, 0.0)
            .clip("c_1_stomp", 9.0, 14.0)
            .pose(Script.Pose.LIE)
            .cam(c(0.8, 70.0, 84.0, 6.0, 6.6, 0.8, 2.0, 1.1, 1.0));
        this.crash(w(0.0), 4.2);
    }

    private void maul() {
        this.fly(6, v(3.5, 1.0, 0.0), 1.0).hide().clip("c_hover", 0.0, 6.0);
        this.cue(0, "cine_vanish", 0.6);
        this.cut(6).a(v(5.0, 0.4, 0.0)).clip("c_16_claw", 0.0, 6.0).pose(Script.Pose.HURT).cam(c(0.5, 280.0, 274.0, 3.4, 3.0, 0.1, 0.1, 0.94, 0.88));
        this.cut(12)
            .v(v(3.5, 1.0, 0.0), v(-5.0), L, 1.0)
            .clip("c_16_claw", 7.0, 14.0)
            .pose(Script.Pose.TUMBLE, 1.4)
            .drill()
            .lines(0.8)
            .cam(c(0.7, 250.0, 284.0, 6.0, 7.0, 0.4, 1.0, 1.12, 1.15));
        this.strike(0, 1.4);
        this.ev(0, Script.Kind.SLASH, 3.0, 4);
        this.art(0, "blood", 2.4, null, 1);
        this.cut(16).v(v(-5.0), v(-5.6, -0.8, 0.0), OUT, 0.0).pose(Script.Pose.LIE).cam(c(1.0, 220.0, 240.0, 8.0, 7.0, 1.0, 2.6, 1.1, 1.0));
        this.crash(v(-5.0), 4.0);
    }

    private void skate() {
        this.fly(8, v(4.0, 1.1, 0.0), 0.5).clip("c_19_cast", 1.0, 9.0);
        this.cut(12)
            .v(v(4.0, 1.1, 0.0), v(4.4, 1.6, 0.0), OUT, 0.0)
            .a(pt(0), v(1.0, 0.0, 3.0), IO, 0.3)
            .clip("c_19_glide", 0.0, 12.0)
            .pose(Script.Pose.HURT)
            .cam(c(0.7, 80.0, 120.0, 6.0, 5.0, 1.6, 0.8, 1.1, 1.0));
        this.art(0, "wheelorbit", 1.2, null, 13);
        this.art(0, "step", 2.0, pt(0), 12);
        this.cue(0, "cyclone", 1.2);
        this.strike(4, 0.9);
        this.cut(7)
            .a(v(1.0, 0.0, 3.0), v(4.2, 3.8, 0.0), OUT, 0.4)
            .clip("c_19_press", 0.0, 6.0)
            .pose(Script.Pose.RISE)
            .cam(c(0.4, 40.0, 60.0, 5.0, 4.2, -0.6, 0.0, 1.05, 0.95));
        this.art(0, "step", 2.4, v(1.0, 0.0, 3.0), 12);
        this.cut(5)
            .a(v(4.2, 3.8, 0.0), v(4.2, 1.0, 0.0), IN, 0.0)
            .v(v(4.4, 1.6, 0.0), v(4.4), IN, 0.0)
            .clip("c_19_press", 6.0, 14.0)
            .pose(Script.Pose.LIE)
            .lines(1.0)
            .cam(c(0.7, 88.0, 86.0, 4.4, 4.0, 0.2, 0.2, 1.05, 1.0));
        this.cut(16)
            .a(v(4.2, 1.0, 0.0), v(3.0), OUT, 0.6)
            .v(v(4.4), v(4.4, -0.8, 0.0), SNAP, 0.0)
            .clip("c_land", 0.0, 12.0)
            .pose(Script.Pose.LIE)
            .cam(c(1.0, 100.0, 76.0, 7.0, 7.4, 1.0, 3.0, 1.1, 1.0));
        this.crash(v(4.4), 4.0);
        this.art(0, "wheelhold", 2.4, null, 9);
    }

    private void fromPane() {
        this.fly(9, v(5.6, 1.0, 0.0), 0.9).clip("c_31_snap", 6.0, 14.0);
        this.art(0, "corridor", 5.6, v(0.6), 34);
        this.cue(0, "mirror_shift", 1.0);
        this.cut(4)
            .v(v(-1.4, 1.0, 0.0), v(0.0, 1.0, 0.0), L, 0.0)
            .a(v(3.6))
            .clip("c_31_pierce", 0.0, 3.0)
            .pose(Script.Pose.FLY)
            .cam(c(0.5, 270.0, 268.0, 5.0, 4.6, 0.3, 0.3, 1.1, 1.05));
        this.ev(0, Script.Kind.SHOCK, 2.4, v(-1.4, 1.4, 0.0), 2, null);
        this.cut(5)
            .v(v(0.0, 1.0, 0.0), v(2.0, 0.9, 0.0), L, 0.0)
            .a(v(3.6), v(3.3), L, 0.0)
            .clip("lunge", 4.0, 7.0)
            .pose(Script.Pose.HURT)
            .cam(c(0.5, 258.0, 256.0, 3.0, 2.7, 0.2, 0.2, 0.9, 0.84));
        this.strike(3, 1.3);
        this.cue(3, "aizen_pierce", 0.9);
        this.cut(11)
            .v(v(2.0, 0.9, 0.0), v(-5.0), L, 0.8)
            .clip("lunge", 7.0, 13.0)
            .pose(Script.Pose.TUMBLE, 1.2)
            .drill()
            .lines(0.8)
            .cam(c(0.8, 240.0, 278.0, 6.0, 7.0, 0.6, 1.4, 1.15, 1.15));
        this.art(0, "shatter", 2.6, v(-1.4, 1.6, 0.0), 30);
        this.cue(0, "v5_break", 0.9);
        this.cut(16).v(v(-5.0), v(-5.6, -0.7, 0.0), OUT, 0.0).pose(Script.Pose.LIE).cam(c(1.0, 220.0, 240.0, 8.0, 7.0, 1.0, 2.6, 1.1, 1.0));
        this.crash(v(-5.0), 3.6);
    }

    private void returned() {
        this.fly(7, v(3.0, 1.2, 0.0), 0.9).clip("c_32_veil", 10.0, 18.0);
        this.art(0, "mirrors", 6.0, v(3.0), 40);
        this.cue(0, "mirror_shift", 1.0);

        for (int i = 0; i < 3; i++) {
            this.cut(6)
                .a(
                    v(3.0 + 5.0 * Math.cos((double)i * 2.1), 1.0, 5.0 * Math.sin((double)i * 2.1)),
                    v(3.0 - 5.0 * Math.cos((double)i * 2.1), 1.0, -5.0 * Math.sin((double)i * 2.1)),
                    IO,
                    0.0
                )
                .clip("c_31_pierce", 0.0, 8.0)
                .pose(Script.Pose.HURT)
                .lines(0.6)
                .cam(c(0.8, (double)(70 + i * 80), (double)(86 + i * 80), 5.0, 4.6, 0.6, 0.3, 1.1, 1.0));
            this.ev(3, Script.Kind.SLASH, 2.0, 1);
            this.rumble(3, 0.7, 4);
            if (i == 1) {
                this.hit(3, 0.15);
            }

            this.cue(0, "mirror_shift", 1.2 + 0.1 * (double)i);
            this.cue(3, "aizen_flash", 1.1);
        }

        this.cut(5)
            .a(v(1.0, 3.4, 0.0))
            .v(v(3.0, 1.2, 0.0), v(3.0, 1.0, 0.0), L, 0.0)
            .clip("c_hammer", 5.0, 10.0)
            .pose(Script.Pose.HURT)
            .cam(c(0.6, 92.0, 90.0, 3.4, 3.0, 0.4, 0.4, 0.92, 0.86));
        this.strike(3, 1.3);
        this.cut(18)
            .a(v(1.0, 3.4, 0.0), v(0.0), IN, 0.0)
            .v(v(3.0, 1.0, 0.0), v(4.0, -0.9, 0.0), SNAP, 0.0)
            .clip("c_land", 0.0, 12.0)
            .pose(Script.Pose.LIE)
            .cam(c(1.0, 120.0, 100.0, 9.0, 8.0, 1.2, 3.6, 1.12, 1.0));
        this.crash(v(4.0), 4.0);

        for (int i = 0; i < 6; i++) {
            this.art(0, "shatter", 1.1, v(3.0 + 5.6 * Math.cos((double)i * 1.047), 2.4, 5.6 * Math.sin((double)i * 1.047)), 28);
        }
    }

    private void waiting() {
        this.fly(9, v(5.0, 0.7, 0.0), 1.0).a(v(6.6)).clip("c_43_palm", 0.0, 8.0);
        this.art(0, "ripple", 3.0, v(6.6), 40);
        this.cue(0, "aizen_step", 1.0);
        this.cut(14)
            .v(v(5.0, 0.7, 0.0), v(5.6, 0.5, 0.0), OUT, 0.0)
            .clip("c_17_catch", 4.0, 20.0)
            .pose(Script.Pose.HURT)
            .cam(c(0.6, 250.0, 226.0, 3.4, 2.5, 0.2, 0.3, 0.92, 0.8).look(1.4));
        this.ev(2, Script.Kind.SHOCK, 3.0, null, 2, null);
        this.hit(2, 0.1);
        this.rumble(2, 0.8, 8);
        this.cue(2, "aizen_guard", 0.8);
        this.cut(12)
            .v(v(5.6, 0.5, 0.0), v(-4.0), L, 0.4)
            .clip("c_17_flick", 6.0, 14.0)
            .pose(Script.Pose.FLY)
            .drill()
            .lines(1.0)
            .cam(c(0.8, 250.0, 284.0, 6.0, 7.4, 0.5, 1.4, 1.2, 1.2));
        this.strike(0, 1.4);
        this.cue(0, "cine_sonic", 0.9);
        this.cut(18)
            .v(v(-4.0), v(-4.8, -0.8, 0.0), OUT, 0.0)
            .clip("c_43_palm", 24.0, 10.0)
            .pose(Script.Pose.LIE)
            .cam(c(1.0, 214.0, 236.0, 9.0, 8.0, 1.2, 3.0, 1.12, 1.0));
        this.crash(v(-4.0), 4.0);
    }

    private void nail() {
        this.fly(8, v(3.6, 1.6, 0.0), 0.7).clip("c_44_point", 0.0, 8.0);
        this.cue(2, "aizen_binding", 1.1);
        this.cut(20)
            .v(v(3.6, 1.6, 0.0), v(3.8, 2.0, 0.0), OUT, 0.0)
            .clip("c_44_point", 8.0, 20.0)
            .pose(Script.Pose.HELD)
            .cam(c(1.0, 60.0, 130.0, 5.4, 4.4, 0.4, 0.4, 1.08, 0.95));

        for (int i = 0; i < 6; i++) {
            this.ev(1 + i * 2, Script.Kind.RODS, (double)i, v(3.8, 3.0, 0.0), 26 - i * 2, null);
            this.cue(1 + i * 2, "aizen_pierce", 1.0 + 0.06 * (double)i);
            this.rumble(1 + i * 2, 0.6, 3);
        }

        this.strike(12, 1.0);
        this.cut(7)
            .v(v(3.8, 2.0, 0.0), v(4.0), IN, 0.0)
            .clip("c_43_crush", 8.0, 14.0)
            .pose(Script.Pose.FALL, 0.4)
            .lines(0.8)
            .cam(c(1.0, 80.0, 78.0, 6.0, 5.6, 0.8, 0.8, 1.1, 1.1).await());
        this.cut(18)
            .v(v(4.0), v(4.0, -0.9, 0.0), SNAP, 0.0)
            .clip("c_43_crush", 14.0, 22.0)
            .pose(Script.Pose.LIE)
            .cam(c(1.0, 120.0, 100.0, 8.0, 8.0, 1.2, 3.4, 1.12, 1.0));
        this.crash(v(4.0), 4.0);
        this.cue(0, "aizen_collapse", 1.1);
    }
}
