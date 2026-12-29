package dev.rev.denji;

import java.util.Comparator;

final class GrandLine {
    final Script s;
    final int f;
    final double hand;
    final double z;
    final boolean fast;
    final boolean giant;
    final Script.Pt p = Script.pt(0);
    final Script.Pt v = Script.pt(1);
    final Script.Pt w = Script.pt(2);
    Script.Pt a;
    Script.Pt b;

    static void score(Script var0) {
        new GrandLine(var0).play();
    }

    GrandLine(Script var1) {
        this.s = var1;
        this.f = this.s.form;
        this.giant = this.f == 59;
        this.fast = this.f == 52 || this.f == 57;
        this.hand = (this.s.variant & 1) == 0 ? 1.0 : -1.0;
        this.z = this.giant ? 1.66 : (this.f != 56 && this.f != 55 && this.f != 54 ? 1.0 : 1.19);
        this.a = this.p;
        this.b = this.v;
    }

    Script.Pt near(double var1, double var3, double var5) {
        return Script.pt(1, var1, var3, var5 * this.hand);
    }

    Script.Pt wall(double var1, double var3, double var5) {
        return Script.pt(2, var1, var3, var5 * this.hand);
    }

    Script.Cam lens(double var1, double var3, double var5, double var7, double var9, double var11) {
        return Script.on(var1)
            .ang(var3 * this.hand, var5 * this.hand)
            .dist(var7 * this.z, var9 * this.z)
            .high(var11, var11 * 0.62)
            .look(this.giant ? 1.95 : 1.17)
            .lens(0.94, 0.83)
            .roll(this.hand * 4.0, -this.hand * 2.0);
    }

    Script.Cut shot(
        int var1,
        String var2,
        double var3,
        double var5,
        Script.Pt var7,
        Script.Pt var8,
        Script.Pose var9,
        Script.Ease var10,
        double var11,
        double var13,
        Script.Cam var15
    ) {
        Script.Cut var16 = this.s.cut(var1).a(this.a, var7, var10, var11).v(this.b, var8, var10, var13).clip(var2, var3, var5).pose(var9).cam(var15).bare();
        this.a = var7;
        this.b = var8;
        return var16;
    }

    Script.Cut still(int var1, String var2, int var3, int var4, Script.Pose var5, Script.Cam var6) {
        return this.shot(var1, var2, (double)var3, (double)var4, this.a, this.b, var5, Script.Ease.IO, 0.0, 0.0, var6);
    }

    void sound(int var1, String var2, double var3) {
        this.s.cue(var1, var2, var3);
    }

    void vo(int var1, String var2) {
        this.sound(var1, "lf_v_" + var2, 1.0);
    }

    void pulse(int var1, double var2, double var4) {
        this.s
            .hit(var1, var2)
            .ev(var1, Script.Kind.SHOCK, var4, null, 2, null)
            .ev(var1, Script.Kind.SPARKS, var4 * 0.7)
            .ev(var1, Script.Kind.RUMBLE, var4 * 0.52, 6);
        this.sound(var1, var4 > 2.9 ? "lf_hammer" : "lf_punch", this.fast ? 1.19 : (this.giant ? 0.74 : 0.95));
    }

    void dive(Script.Pt var1) {
        this.shot(
                13,
                "c_dive",
                0.0,
                16.0,
                this.wall(-2.1 * this.z, 2.0, 0.0),
                var1,
                Script.Pose.FALL,
                Script.Ease.IN,
                0.75,
                0.3,
                this.lens(0.56, 75.0, 102.0, 7.0, 4.1, -0.6)
            )
            .lines(1.0);
        this.sound(0, "lf_air", 0.77);
        this.s.ev(1, Script.Kind.VANISH, 1.0);
    }

    void combo() {
        int var1 = this.f == 52 ? 3 : (this.f == 54 ? 2 : 1);

        for (int var2 = 0; var2 < var1; var2++) {
            int var3 = this.f == 52 ? 22 : 32;
            Script.Pt var4 = this.near(-1.85 * this.z, (double)var2 * 0.57, (double)(var2 == 0 ? 0 : (var2 % 2 == 1 ? 1 : -1)) * 0.66);
            this.shot(
                    var3,
                    "c_barrage",
                    0.0,
                    32.0,
                    var4,
                    this.near(0.4 * (double)var2, (double)var2 * 0.57, 0.0),
                    Script.Pose.HURT,
                    Script.Ease.IO,
                    0.07,
                    0.16,
                    this.lens(0.41, (double)(75 - 46 * var2), (double)(99 - 16 * var2), 4.4, 2.6, 0.17)
                )
                .lines(0.68);

            for (byte var5 = 4; var5 <= 26; var5 = (byte)(var5 + 2)) {
                int var6 = Math.round((float)(var5 * var3) / 32.0F);
                this.s.hit(var6, 0.009).ev(var6, Script.Kind.SPARKS, 0.53).ev(var6, Script.Kind.SHOCK, 0.8, null, 2, null);
                if (var5 % 6 == 0) {
                    this.s.ev(var6, Script.Kind.RUMBLE, 0.38, 3);
                }
            }

            this.sound(3, "lf_barrage", this.fast ? 1.22 : 1.0);
            if (var2 == 0) {
                this.vo(2, "gatling");
            }
        }
    }

    void play() {
        if (this.s.kind != 0) {
            this.shot(
                    11,
                    "c_charge_in",
                    0.0,
                    12.0,
                    this.near(-2.0 * this.z, 0.0, 0.0),
                    this.v,
                    Script.Pose.FLY,
                    Script.Ease.OUT,
                    0.55,
                    0.2,
                    this.lens(0.58, 104.0, 64.0, 6.0, 3.0, 0.9)
                )
                .lines(1.0);
            this.s.ev(0, Script.Kind.VANISH, 1.0);
            this.sound(1, "lf_air", 1.0);
            this.still(7, "c_uppercut", 0, 6, Script.Pose.HURT, this.lens(0.45, 44.0, 22.0, 3.4, 2.2, -0.56));
            this.shot(
                    14,
                    "c_uppercut",
                    6.0,
                    14.0,
                    this.near(-1.0, 2.0, 0.0),
                    this.near(2.0, 3.0, 0.0),
                    Script.Pose.TUMBLE,
                    Script.Ease.OUT,
                    0.9,
                    1.9,
                    this.lens(0.58, 87.0, 127.0, 3.0, 6.0, 0.48)
                )
                .pose(Script.Pose.TUMBLE, 310.0);
            this.pulse(0, 0.25, 2.1);
            this.shot(
                13,
                "c_fall_fist",
                0.0,
                16.0,
                this.near(0.4, 3.5, 0.0),
                this.near(2.0, 3.0, 0.0),
                Script.Pose.FLY,
                Script.Ease.IO,
                1.54,
                0.0,
                this.lens(0.5, -90.0, -46.0, 5.0, 3.0, 0.7)
            );
            this.shot(
                    10,
                    "c_fall_fist",
                    16.0,
                    27.0,
                    this.near(1.0, 0.0, 0.0),
                    this.near(4.0, 0.0, 0.0),
                    Script.Pose.FALL,
                    Script.Ease.IN,
                    0.0,
                    0.27,
                    this.lens(0.64, 84.0, 94.0, 5.0, 7.0, 0.48)
                )
                .lines(0.9);
            this.pulse(0, 0.2, 2.7);
            this.still(17, "c_land", 0, 12, Script.Pose.LIE, this.lens(0.61, 96.0, 110.0, 6.0, 8.0, 0.8));
            this.s.ev(0, Script.Kind.END, 1.0).boom(0, 2.3, this.b).ev(0, Script.Kind.SHOCK, 5.0);
            this.sound(0, "cine_boom", 0.95);
        } else {
            int var1 = this.f == 55 ? 44 : (this.fast ? 22 : 32);
            this.still(var1, this.f >= 58 ? "c_hover" : "c_charge", 0, this.f >= 58 ? 34 : 21, Script.Pose.STAND, this.lens(0.04, 31.0, -14.0, 3.9, 2.3, -0.25));
            this.s.ev(0, Script.Kind.TITLE, 1.0).ev(2, Script.Kind.AURA, 1.26, 32);
            this.sound(3, "cine_riser", 1.01);
            if (this.f == 55) {
                this.vo(0, "bound");
            } else if (this.f == 58 || this.giant) {
                this.vo(0, "joy");
            } else if (this.f == 50) {
                this.vo(0, "laugh");
            } else if (this.f == 51) {
                this.vo(0, "king");
            } else if (this.f == 56) {
                this.vo(0, "fourth");
            }

            if (this.f >= 54) {
                this.s.ev(13, Script.Kind.BOLT, 1.0, this.p, 12, null);
            }

            this.shot(
                    this.fast ? 7 : 15,
                    this.fast ? "c_charge_in" : "c_walk",
                    0.0,
                    this.fast ? 19.0 : 16.0,
                    this.near(-2.22 * this.z, 0.0, 0.0),
                    this.v,
                    Script.Pose.STAND,
                    Script.Ease.IN,
                    this.f == 55 ? 1.75 : 0.25,
                    0.0,
                    this.lens(0.26, 115.0, 64.0, 6.7, 3.6, -0.62)
                )
                .lines(0.74);
            if (this.fast) {
                this.s.ev(1, Script.Kind.VANISH, 1.0);
            }

            this.sound(1, "lf_air", this.fast ? 1.25 : 0.9);
            switch (this.f) {
                case 50:
                case 52:
                case 54:
                    this.combo();
                    this.still(11, "c_uppercut", 0, 6, Script.Pose.HURT, this.lens(0.36, -34.0, -65.0, 3.6, 2.3, -0.6));
                    this.sound(1, "lf_rubber", 0.98);
                    this.shot(
                            24,
                            "c_uppercut",
                            6.0,
                            14.0,
                            this.near(-1.0, 0.0, 0.0),
                            this.near(4.0, 5.6, 0.0),
                            Script.Pose.TUMBLE,
                            Script.Ease.OUT,
                            0.21,
                            2.9,
                            this.lens(0.55, 92.0, 123.0, 4.9, 8.6, 0.1)
                        )
                        .pose(Script.Pose.TUMBLE, 405.0)
                        .lines(1.0);
                    this.pulse(0, 0.08, 3.0);
                    this.s.ev(1, Script.Kind.WHITE, 0.6);
                    this.shot(
                            22,
                            this.f == 54 ? "c_spin" : "c_charge_air",
                            0.0,
                            this.f == 54 ? 17.0 : 23.0,
                            this.near(1.95, 5.5, 0.0),
                            this.b,
                            Script.Pose.FLY,
                            Script.Ease.OUT,
                            1.65,
                            0.0,
                            this.lens(0.16, 128.0, 41.0, 5.3, 3.7, 1.8)
                        )
                        .lines(0.96);
                    this.sound(1, "lf_bounce", 0.87);
                    if (this.f == 54) {
                        this.s.ev(9, Script.Kind.BOLT, 2.0, this.b, 14, null);
                    }
                    break;
                case 51:
                case 55:
                    if (this.f == 51) {
                        this.vo(12, "bazooka");
                    }

                    this.still(
                        12,
                        this.f == 51 ? "c_cannon" : "c_haymaker",
                        0,
                        this.f == 51 ? 15 : 6,
                        Script.Pose.STAND,
                        this.lens(0.35, -52.0, -28.0, 4.0, 2.7, -0.6)
                    );
                    this.sound(0, "lf_rubber", 0.79);
                    this.shot(
                            21,
                            this.f == 51 ? "c_cannon" : "c_haymaker",
                            this.f == 51 ? 15.0 : 6.0,
                            this.f == 51 ? 30.0 : 14.0,
                            this.a,
                            this.near(6.0, 1.0, 0.0),
                            Script.Pose.FLY,
                            Script.Ease.OUT,
                            0.0,
                            1.2,
                            this.lens(0.6, 88.0, 124.0, 4.0, 8.5, 0.4)
                        )
                        .lines(1.0);
                    this.pulse(0, 0.11, 3.5);
                    this.shot(
                        15,
                        "c_grab",
                        0.0,
                        10.0,
                        this.near(4.0, 1.3, 0.0),
                        this.b,
                        Script.Pose.HELD,
                        Script.Ease.IN,
                        this.f == 55 ? 3.0 : 1.1,
                        0.5,
                        this.lens(0.54, 46.0, -12.0, 5.2, 3.6, -0.36)
                    );
                    this.sound(2, "lf_air", 1.0);
                    this.shot(
                        27,
                        "c_grab",
                        10.0,
                        28.0,
                        this.near(5.0, 5.0, 0.0),
                        this.near(6.1, 5.5, 0.0),
                        Script.Pose.HELD,
                        Script.Ease.OUT,
                        1.4,
                        1.43,
                        this.lens(0.51, 64.0, 153.0, 3.2, 5.3, 0.9)
                    );
                    this.s.ev(2, Script.Kind.SPARKS, 1.0);
                    this.still(8, "c_throw", 0, 6, Script.Pose.HELD, this.lens(0.44, 140.0, 87.0, 3.2, 3.9, 1.2));
                    this.sound(1, "lf_rubber", 0.9);
                    break;
                case 53:
                case 59:
                    this.still(21, "c_raise", 0, 21, Script.Pose.STAND, this.lens(0.16, 45.0, -10.0, 4.0, 2.9, -0.32));
                    this.sound(1, "lf_inflate", 1.0);
                    if (this.f == 53) {
                        this.vo(1, "third");
                    } else {
                        this.vo(2, "king");
                        this.s.ev(11, Script.Kind.BOLT, 1.0, this.a, 16, null);
                    }

                    this.still(12, "c_slam_ground", 0, 9, Script.Pose.HURT, this.lens(0.49, 107.0, 83.0, 5.2, 3.0, -0.5));
                    this.shot(
                            32,
                            "c_slam_ground",
                            9.0,
                            24.0,
                            this.near(-1.3, 0.0, 0.0),
                            this.near(4.0, 7.6, 0.0),
                            Script.Pose.TUMBLE,
                            Script.Ease.OUT,
                            0.2,
                            2.3,
                            this.lens(0.56, 95.0, 74.0, 6.0, 9.0, 1.4)
                        )
                        .pose(Script.Pose.TUMBLE, -450.0);
                    this.pulse(0, 0.14, 4.1);
                    this.s.boom(0, 2.1, this.v);
                    this.sound(1, "crash", 0.73);
                    this.shot(
                        31,
                        "c_hover",
                        0.0,
                        31.0,
                        this.near(1.7, 8.0, 0.0),
                        this.near(4.0, 6.0, 0.0),
                        Script.Pose.FALL,
                        Script.Ease.IO,
                        2.1,
                        0.0,
                        this.lens(0.26, 132.0, 50.0, 8.4, 4.4, 1.55)
                    );
                    this.s.ev(0, Script.Kind.AURA, 1.7, 31);
                    this.sound(0, "lf_spring", 0.72);
                    break;
                case 56:
                    this.shot(
                            22,
                            "c_catch",
                            0.0,
                            20.0,
                            this.a,
                            this.near(-1.6, 0.0, 0.0),
                            Script.Pose.HELD,
                            Script.Ease.IN,
                            0.15,
                            0.6,
                            this.lens(0.61, -80.0, -125.0, 4.4, 2.8, -0.2)
                        )
                        .lines(0.8);
                    this.pulse(18, 0.08, 1.6);
                    this.sound(15, "lf_bounce", 0.75);
                    this.still(23, "c_catch", 20, 33, Script.Pose.HELD, this.lens(0.6, 160.0, 91.0, 3.9, 2.7, 0.25));
                    this.sound(0, "lf_inflate", 0.7);
                    this.s.ev(9, Script.Kind.AURA, 1.25, 21);
                    this.shot(
                            22, "c_spin", 0.0, 16.0, this.a, this.b, Script.Pose.TUMBLE, Script.Ease.IO, 0.8, 2.4, this.lens(0.54, 99.0, 32.0, 3.9, 6.4, 0.38)
                        )
                        .vOrbit(this.a, 2.1, 1.45 * this.hand)
                        .pose(Script.Pose.TUMBLE, 360.0);
                    this.sound(1, "lf_rubber", 0.92);
                    this.still(11, "c_cannon", 0, 16, Script.Pose.HELD, this.lens(0.45, 44.0, 68.0, 4.5, 2.3, -0.55));
                    break;
                case 57:
                    this.voOpen();
                    int var6 = 0;

                    for (; var6 < 5; var6++) {
                        int var8 = var6 % 2 == 0 ? 1 : -1;
                        this.shot(
                                11,
                                var6 % 2 == 0 ? "c_haymaker" : "c_fist",
                                0.0,
                                12.0,
                                this.near(-1.8 + (double)var6 * 0.85, (double)var6 * 0.42, (double)var8 * 1.9),
                                this.near(0.85 * (double)var6, (double)var6 * 0.42, 0.0),
                                Script.Pose.HURT,
                                Script.Ease.SNAP,
                                0.48,
                                0.2,
                                this.lens(0.59, var6 % 2 == 0 ? 69.0 : -69.0, (double)(var8 * 112), 3.6, 4.6, 1.06)
                            )
                            .lines(1.0);
                        this.pulse(6, 0.047, 1.74);
                        this.s.ev(0, Script.Kind.VANISH, 0.95);
                        if (var6 == 0) {
                            this.vo(0, "culverin");
                        }
                    }

                    this.still(14, "c_charge_air", 0, 16, Script.Pose.FLY, this.lens(0.3, 101.0, 59.0, 4.1, 2.3, 0.42));
                    this.s.ev(0, Script.Kind.AURA, 1.6, 14);
                    break;
                case 58:
                    this.still(15, "c_slam_ground", 0, 9, Script.Pose.STAND, this.lens(0.27, 43.0, -30.0, 4.0, 2.6, -0.29));

                    for (int var2 = 0; var2 < 3; var2++) {
                        double var3 = 3.2 + 2.1 * (double)var2;
                        this.shot(
                                24,
                                var2 == 0 ? "c_slam_ground" : "c_hover",
                                var2 == 0 ? 9.0 : 0.0,
                                var2 == 0 ? 23.0 : 22.0,
                                this.near(-1.0 + (double)var2 * 1.5, 0.0, 0.0),
                                this.near((double)var2 * 1.5 + 1.0, 0.0, 0.0),
                                Script.Pose.TUMBLE,
                                Script.Ease.LINEAR,
                                var3 * 0.63,
                                var3,
                                this.lens(0.56, (double)(72 + 32 * var2), (double)(125 + 35 * var2), 6.0, 5.4, 1.53)
                            )
                            .pose(Script.Pose.TUMBLE, (double)(360 + 180 * var2));
                        this.sound(0, "lf_bounce", 1.18 - 0.16 * (double)var2);
                        this.pulse(1, 0.057, 2.4);
                        this.s.ev(0, Script.Kind.SHOCK, 5.7, this.b, 0, null);
                    }

                    this.still(12, "c_grab", 0, 9, Script.Pose.HELD, this.lens(0.58, 54.0, 82.0, 3.0, 3.4, 0.35));
                    this.sound(1, "lf_spring", 1.27);
            }

            this.shot(
                    this.fast ? 15 : 24,
                    this.f != 51 && this.f != 55 ? "c_fist" : "c_throw",
                    6.0,
                    14.0,
                    this.a,
                    this.wall(0.0, 0.15, 0.0),
                    Script.Pose.TUMBLE,
                    Script.Ease.OUT,
                    0.0,
                    1.95,
                    this.lens(0.74, 82.0, 144.0, 7.0, 10.0, 1.65)
                )
                .lines(1.0)
                .pose(Script.Pose.TUMBLE, 385.0)
                .drill();
            this.pulse(0, 0.095, 3.3);
            this.s.ev(1, Script.Kind.INVERT, 0.73, 3);
            this.sound(2, "cine_sonic", 0.94);
            this.shot(
                    14,
                    "c_hover",
                    0.0,
                    14.0,
                    this.wall(-4.0 * this.z, 2.5, 0.0),
                    this.w,
                    Script.Pose.LIE,
                    Script.Ease.OUT,
                    2.0,
                    0.0,
                    this.lens(0.64, 116.0, 71.0, 8.0, 6.0, 0.99)
                )
                .lines(0.96);
            this.s.boom(0, 2.5, this.w);
            this.sound(0, "crash", 0.68);
            this.s.ev(1, Script.Kind.VANISH, 1.3);
            int var7 = this.f == 55 ? 42 : 36;
            this.shot(
                var7,
                "c_charge_air",
                0.0,
                25.0,
                this.wall(-3.0 * this.z, this.f != 53 && !this.giant ? 1.1 : 5.6, 0.0),
                this.wall(0.0, 0.21, 0.0),
                Script.Pose.KNEEL,
                Script.Ease.IO,
                0.65,
                0.0,
                this.lens(0.15, 74.0, -26.0, 4.3, 2.45, 0.14)
            );
            this.sound(0, "cine_riser", 0.71);
            this.s.ev(0, Script.Kind.AURA, 1.86, var7);
            this.s.ev(14, Script.Kind.BOLT, 1.5, this.a, 19, null);
            if (this.f == 51 || this.f == 50 || this.f == 52 || this.f == 57 || this.f == 55 || this.f == 54 || this.f == 53 || this.giant) {
                this.vo(2, "gomu");
            } else if (this.f == 58 || this.f == 56) {
                this.vo(0, "king");
            }

            boolean var9 = this.f == 53 || this.giant || this.f == 54;
            String var4 = var9 ? "c_fall_fist" : (this.f == 52 ? "c_barrage" : (this.f != 50 && this.f != 57 && this.f != 55 ? "c_cannon" : "c_fist"));
            int var5 = var4.equals("c_fist") ? 5 : (this.f == 52 ? 10 : 15);
            this.still(18, var4, 0, var5, Script.Pose.KNEEL, this.lens(0.34, -43.0, -79.0, 3.5, 5.3, -0.6)).lines(0.89);
            this.sound(0, "lf_rubber", 0.78);
            if (this.f == 50) {
                this.vo(1, "pistol");
            }

            if (this.f == 52) {
                this.vo(1, "gatling");
                this.sound(11, "lf_barrage", 1.23);
            }

            this.shot(
                    8,
                    var4,
                    (double)var5,
                    (double)(var5 + 2),
                    this.wall(-1.86 * this.z, 0.23, 0.0),
                    this.w,
                    Script.Pose.SLUMP,
                    Script.Ease.IN,
                    0.0,
                    0.0,
                    this.lens(0.66, 100.0, 81.0, 4.5, 2.8, -0.5)
                )
                .lines(0.92);
            this.s.ev(4, Script.Kind.INVERT, 0.9, 3).ev(5, Script.Kind.SHOCK, 4.8, null, 2, null).ev(6, Script.Kind.RUMBLE, 1.3, 8);
            this.sound(5, "lf_hammer", 0.72);
            this.shot(
                23,
                var4,
                (double)(var5 + 2),
                var9 ? 27.0 : (var5 == 5 ? 14.0 : 30.0),
                this.wall(-1.9 * this.z, 0.0, 0.0),
                this.w,
                Script.Pose.LIE,
                Script.Ease.OUT,
                0.0,
                0.0,
                this.lens(0.64, 43.0, 113.0, 4.8, 13.2, 4.3)
            );
            this.s
                .ev(0, Script.Kind.WHITE, 0.9)
                .ev(0, Script.Kind.FINAL, this.f >= 58 ? 5.2 : 3.92, this.w, 0, null)
                .ev(1, Script.Kind.PILLAR, (double)var7 * 0.065, this.w, 26, null)
                .ev(0, Script.Kind.RUMBLE, 2.4, 26);
            this.s.ev(4, Script.Kind.SHOCK, 11.0, this.w, 0, null);
            this.sound(1, "cine_boom", 0.68);
            this.sound(4, "cine_rumble", 0.8);
            this.still(25, this.f == 58 ? "c_roar" : "c_land", 0, this.f == 58 ? 24 : 11, Script.Pose.LIE, this.lens(0.45, 135.0, 160.0, 10.0, 5.1, 1.34));
            if (this.f == 58) {
                this.vo(-14, "laugh");
            }

            this.s.events.sort(Comparator.comparingInt(Script.Ev::t));
        }
    }

    void voOpen() {
        this.s.ev(0, Script.Kind.AURA, 1.15, 18);
    }
}
