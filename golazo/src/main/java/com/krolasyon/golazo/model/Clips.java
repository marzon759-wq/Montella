package com.krolasyon.golazo.model;

import com.krolasyon.golazo.sim.Act;

/** Every movement on the ball, on the ground and after a goal. All kicks are written for the right foot. */
public final class Clips {
    static final Clip[] C = new Clip[Act.ALL.length];
    static final Clip GK_READY, HOLD, THROW_READY;

    private static void c(Act a, float in, float out, String s) { C[a.ordinal()] = new Clip(a.ticks, in, out, s); }

    static {
        // side-foot pass: hip turned out, short swing, arms for balance
        c(Act.PASS, 1.5f, 4, "0: hR=-18 kR=45 wR=30 fR=8 hL=6 kL=14 sp=8 aL=20 oL=30 eL=40 aR=-20 oR=22 eR=40 yaw=0 " +
                "| 1.5: hR=-32 kR=58 wR=52 fR=14 hL=2 kL=20 sp=10 aL=35 oL=38 yaw=-10 spy=8 " +
                "| 3: hR=16 kR=16 wR=68 fR=16 hL=-2 kL=22 sp=14 aL=5 oL=42 aR=10 oR=30 yaw=8 spy=-6 " +
                "| 5.5: hR=46 kR=12 wR=50 fR=10 hL=-8 kL=16 sp=8 aL=-25 oL=36 aR=25 oR=32 yaw=14 " +
                "| 11: hR=16 kR=14 wR=8 fR=0 hL=0 kL=12 sp=5 aL=0 oL=12 aR=5 oR=12 yaw=0 spy=0");
        // long ball: more run-up, body leans back
        c(Act.LONG, 1.5f, 5, "0: hR=-25 kR=60 hL=12 kL=12 sp=4 aL=30 oL=50 eL=25 aR=-25 oR=30 eR=35 rol=0 " +
                "| 2: hR=-50 kR=98 fR=-25 hL=14 kL=14 sp=-10 aL=20 oL=88 eL=15 aR=-45 oR=35 rol=-8 yaw=-22 spy=14 " +
                "| 4: hR=14 kR=26 fR=-35 hL=0 kL=20 sp=-6 aL=20 oL=80 aR=5 oR=40 rol=-14 yaw=10 spy=-4 " +
                "| 6.5: hR=78 kR=8 fR=-25 hL=-14 kL=10 sp=6 aL=45 oL=40 aR=-40 oR=40 rol=-10 yaw=24 spy=-16 " +
                "| 10: hR=48 kR=40 fR=0 hL=-8 kL=14 sp=8 aL=20 oL=25 aR=-15 oR=22 rol=-3 yaw=10 spy=-4 " +
                "| 16: hR=12 kR=16 hL=0 kL=12 sp=4 aL=0 oL=12 aR=0 oR=12 rol=0 yaw=0 spy=0");
        // laces through the ball: big backswing, body over it, both feet leave the ground after
        c(Act.SHOT, 1.5f, 5, "0: hR=-22 kR=55 hL=20 kL=10 sp=10 aL=35 oL=45 eL=30 aR=-30 oR=30 eR=50 rol=0 yaw=0 " +
                "| 2.6: hR=-58 kR=112 fR=-35 hL=24 kL=18 sp=2 aL=15 oL=98 eL=12 aR=-55 oR=38 eR=45 rol=-10 yaw=-30 spy=22 chy=8 py=-3 " +
                "| 4.2: hR=-6 kR=78 fR=-40 hL=4 kL=30 sp=14 aL=20 oL=86 aR=-10 oR=44 rol=-14 yaw=2 spy=2 " +
                "| 5.2: hR=26 kR=14 fR=-40 hL=-6 kL=28 sp=22 aL=40 oL=62 aR=0 oR=48 rol=-12 yaw=16 spy=-10 chy=-4 py=-2 g=100 " +
                "| 8: hR=92 kR=4 fR=-28 hL=-26 kL=6 sp=26 aL=70 oL=20 eL=35 aR=-55 oR=40 rol=-6 yaw=30 spy=-24 chy=-10 py=8 " +
                "| 11: hR=58 kR=48 fR=-6 hL=-10 kL=26 sp=18 aL=30 oL=20 aR=-20 oR=26 rol=-2 yaw=14 spy=-8 py=0 " +
                "| 18: hR=14 kR=18 fR=0 hL=0 kL=14 sp=6 aL=0 oL=12 aR=0 oR=12 rol=0 yaw=0 spy=0 chy=0 g=100");
        c(Act.VOLLEY, 1, 5, "0: hR=-20 kR=60 hL=8 kL=14 sp=0 aL=20 oL=60 eL=20 aR=-20 oR=50 eR=30 rol=0 " +
                "| 1.6: hR=-35 kR=100 sR=30 fR=-30 hL=6 kL=20 sp=-6 oL=100 aL=10 oR=60 aR=-30 rol=-26 yaw=-25 " +
                "| 3: hR=55 kR=38 sR=48 fR=-35 hL=-2 kL=24 sp=-4 oL=95 aL=20 oR=50 aR=-20 rol=-38 yaw=15 " +
                "| 5: hR=88 kR=6 sR=40 hL=-10 kL=20 sp=8 oL=70 aL=40 oR=40 aR=-45 rol=-34 yaw=40 spy=-18 " +
                "| 9: hR=45 kR=45 sR=12 hL=-4 kL=20 oL=30 aL=15 oR=25 aR=-10 rol=-10 yaw=16 spy=-4 " +
                "| 16: hR=10 kR=16 sR=0 fR=0 hL=0 kL=12 sp=4 oL=12 aL=0 oR=12 aR=0 rol=0 yaw=0 spy=0");
        c(Act.HEADER, 1, 5, "0: sp=5 ch=0 hR=30 kR=70 hL=30 kL=70 aR=-40 oR=30 eR=60 aL=-40 oL=30 eL=60 g=100 " +
                "| 2: sp=-22 ch=-16 nk=-18 hR=-22 kR=70 hL=-14 kL=60 aR=55 oR=50 eR=85 aL=55 oL=50 eL=85 fR=-30 fL=-30 g=0 " +
                "| 4.5: sp=26 ch=16 nk=22 hR=22 kR=28 hL=14 kL=24 aR=-25 oR=45 eR=80 aL=-25 oL=45 eL=80 g=0 " +
                "| 8: sp=22 ch=8 nk=5 hR=20 kR=34 hL=12 kL=26 aR=-10 oR=40 eR=50 aL=-10 oL=40 eL=50 fR=-10 fL=-10 g=60 " +
                "| 16: sp=5 ch=0 nk=0 hR=6 kR=14 hL=4 kL=12 aR=0 oR=12 eR=30 aL=0 oL=12 eL=30 fR=0 fL=0 g=100");
        c(Act.TRAP, 1.5f, 3, "0: hR=20 kR=25 wR=30 sp=6 oL=25 oR=25 | 3: hR=34 kR=28 wR=48 fR=14 hL=-2 kL=22 sp=12 oL=42 oR=34 eL=40 eR=40 nk=18 | 8: hR=8 kR=14 wR=0 fR=0 hL=0 kL=12 sp=6 oL=14 oR=14 nk=6");
        c(Act.TACKLE, 1.5f, 4, "0: hR=10 kR=35 hL=5 kL=30 sp=14 oL=30 oR=30 | 3: hR=62 kR=14 wR=34 fR=20 hL=-22 kL=48 sp=22 pit=0 oL=62 aL=-20 oR=55 aR=10 eL=30 eR=30 rol=-6 yaw=16 " +
                "| 6: hR=56 kR=16 wR=30 hL=-26 kL=52 sp=24 oL=56 oR=50 rol=-6 yaw=18 | 13: hR=8 kR=14 wR=0 fR=0 hL=0 kL=14 sp=6 oL=14 aL=0 oR=14 aR=0 rol=0 yaw=0");
        // down on the left thigh, right leg leading
        c(Act.SLIDE, 2, 7, "0: hR=30 kR=30 hL=10 kL=40 sp=6 g=100 py=0 pit=0 rol=0 aR=-10 oR=30 aL=-10 oL=30 eR=30 eL=30 " +
                "| 4: g=0 py=-70 px=-10 pit=-46 rol=-24 hR=54 kR=6 fR=10 hL=48 kL=112 sL=26 sp=22 aL=-58 oL=30 eL=22 aR=10 oR=62 eR=24 nk=16 yaw=6 " +
                "| 8: py=-81 px=-14 pit=-60 rol=-28 hR=60 kR=3 fR=5 hL=42 kL=118 sL=34 sp=30 aL=-64 oL=26 eL=14 aR=26 oR=72 eR=20 nk=26 yaw=8 g=0 " +
                "| 15: py=-81 px=-14 pit=-54 rol=-26 hR=56 kR=12 hL=44 kL=116 sL=34 sp=34 aL=-60 oL=28 aR=22 oR=60 nk=26 g=0 " +
                "| 21: py=-48 px=-4 pit=4 rol=-12 hR=74 kR=84 fR=4 hL=20 kL=104 sL=8 sp=24 aL=-20 oL=34 aR=20 oR=30 nk=5 yaw=0 g=20 " +
                "| 28: py=0 px=0 pit=0 rol=0 hR=10 kR=20 hL=0 kL=16 sL=0 fR=0 sp=8 aL=0 oL=14 aR=0 oR=14 nk=0 g=100");
        // brought down: falls forward, rolls, holds the shin, gets up
        c(Act.FALL, 2, 6, "0: pit=0 py=0 g=100 sp=6 hR=20 kR=40 hL=-10 kL=40 aR=30 aL=30 oR=30 oL=30 rol=0 nk=0 eR=30 eL=30 " +
                "| 5: pit=48 py=-36 g=0 sp=12 hR=-6 kR=62 hL=-24 kL=70 aR=105 oR=26 eR=22 aL=112 oL=30 eL=20 nk=-26 rol=0 " +
                "| 9: pit=84 py=-81 px=22 sp=-6 hR=-6 kR=40 hL=-10 kL=62 aR=128 oR=38 eR=48 aL=120 oL=42 eL=50 nk=-26 rol=0 g=0 " +
                "| 15: pit=84 py=-79 rol=62 sp=22 hR=62 kR=92 hL=26 kL=70 aR=62 oR=12 eR=48 aL=80 oL=18 eL=60 nk=6 " +
                "| 28: pit=80 py=-79 px=22 rol=70 sp=34 hR=92 kR=112 hL=34 kL=66 aR=72 oR=4 eR=40 aL=84 oL=8 eL=44 nk=16 " +
                "| 36: pit=30 py=-52 px=8 rol=22 sp=26 hR=84 kR=112 hL=4 kL=92 aR=36 oR=20 eR=30 aL=52 oL=20 eL=30 nk=0 g=0 " +
                "| 44: pit=0 py=0 px=0 rol=0 sp=8 hR=8 kR=16 hL=0 kL=14 aR=0 oR=12 eR=25 aL=0 oL=12 eL=25 g=100");
        c(Act.THROW, 1, 5, "0: aR=172 aL=172 oR=10 oL=10 eR=70 eL=70 sp=-14 ch=-10 nk=0 hR=14 kR=16 hL=-22 kL=12 | 4: aR=180 aL=180 eR=112 eL=112 sp=-28 ch=-14 hR=18 kR=26 hL=-26 kL=22 " +
                "| 8: aR=140 aL=140 eR=26 eL=26 sp=16 ch=8 hR=14 kR=18 hL=-24 kL=16 | 11: aR=70 aL=70 eR=16 eL=16 oR=14 oL=14 sp=30 ch=10 hR=22 kR=24 hL=-30 kL=26 | 18: aR=0 aL=0 oR=12 oL=12 eR=25 eL=25 sp=6 ch=0 hR=4 kR=10 hL=0 kL=10");
        // the dive is written to the keeper's right, hands high; the height is added when it plays
        c(Act.DIVE, 1.5f, 8, "0: sp=16 hR=34 kR=62 hL=30 kL=60 aR=40 oR=30 eR=40 aL=40 oL=20 eL=40 rol=0 g=100 py=0 " +
                "| 3: sp=4 hR=30 kR=34 hL=-6 kL=28 sR=18 aR=90 oR=70 eR=20 aL=110 oL=10 eL=20 rol=42 g=0 py=-14 pz=16 " +
                "| 7: sp=-6 hR=16 kR=30 hL=-14 kL=16 sR=0 sL=24 aR=150 oR=36 eR=6 aL=160 oL=-14 eL=8 rol=80 py=-26 pz=26 nk=-10 spr=6 g=0 " +
                "| 12: sp=4 hR=34 kR=52 hL=2 kL=40 sL=26 aR=148 oR=30 eR=14 aL=156 oL=-14 eL=16 rol=88 py=-80 pz=28 nk=-6 spr=0 " +
                "| 22: sp=22 hR=62 kR=84 hL=36 kL=70 sL=14 aR=104 oR=16 eR=52 aL=108 oL=-6 eL=58 rol=84 py=-81 pz=26 g=0 " +
                "| 28: sp=26 hR=86 kR=112 hL=6 kL=94 sL=0 aR=40 oR=20 eR=60 aL=44 oL=10 eL=60 rol=20 py=-50 pz=8 g=10 " +
                "| 34: sp=12 hR=18 kR=30 hL=14 kL=28 aR=30 oR=18 eR=60 aL=30 oL=18 eL=60 rol=0 py=0 pz=0 nk=0 g=100");
        c(Act.CATCH, 1, 4, "0: aR=70 aL=70 eR=30 eL=30 oR=8 oL=8 tR=-14 tL=-14 sp=10 hR=16 kR=30 hL=10 kL=30 | 5: aR=34 aL=34 eR=98 eL=98 oR=6 oL=6 tR=-26 tL=-26 sp=18 | 12: aR=30 aL=30 eR=92 eL=92 oR=6 oL=6 tR=-24 tL=-24 sp=8 hR=8 kR=16 hL=4 kL=14");
        c(Act.GK_THROW, 2, 5, "0: aR=30 eR=80 oR=20 aL=40 eL=30 oL=30 sp=4 yaw=0 | 4: aR=-60 eR=40 oR=70 aL=80 eL=10 oL=20 sp=-10 yaw=-34 spy=-20 hL=26 kL=14 hR=-16 kR=20 | 8: aR=120 eR=20 oR=36 aL=10 eL=50 oL=30 sp=16 yaw=14 spy=20 hL=24 kL=26 hR=-26 kR=26 " +
                "| 11: aR=62 eR=14 oR=10 aL=-20 sp=28 yaw=22 spy=22 hL=22 kL=30 hR=-30 kR=40 | 18: aR=0 eR=25 oR=12 aL=0 eL=25 oL=12 sp=6 yaw=0 spy=0 hL=0 kL=10 hR=4 kR=12");
        c(Act.GK_KICK, 2, 5, "0: aR=34 aL=34 eR=90 eL=90 oR=6 oL=6 hR=0 kR=20 hL=14 kL=12 sp=6 | 4: aR=62 aL=62 eR=22 eL=22 oR=10 oL=10 hR=-44 kR=88 fR=-30 hL=16 kL=14 sp=2 yaw=-18 | 8: aR=20 aL=30 oR=50 oL=70 eR=20 eL=16 hR=52 kR=18 fR=-34 hL=-6 kL=14 sp=2 yaw=10 " +
                "| 10.5: aR=-30 aL=60 oR=46 oL=40 hR=106 kR=4 fR=-20 hL=-20 kL=6 sp=8 yaw=22 spy=-14 | 14: aR=-10 aL=20 oR=26 oL=22 hR=50 kR=46 hL=-6 kL=20 sp=10 yaw=8 | 20: aR=0 aL=0 oR=12 oL=12 eR=25 eL=25 hR=6 kR=12 fR=0 hL=0 kL=10 sp=5 yaw=0 spy=0");
        // a full turn on the ball
        c(Act.ROULETTE, 1, 2, "0: yaw=0 sp=10 oR=40 oL=40 eR=40 eL=40 | 4: yaw=-80 hR=36 kR=34 hL=-6 kL=26 sp=10 oR=58 oL=52 nk=16 | 8: yaw=-180 hR=-4 kR=30 hL=40 kL=36 sp=8 oR=60 oL=60 nk=16 | 12: yaw=-290 hR=24 kR=30 hL=-12 kL=30 oR=48 oL=48 | 16: yaw=-360 sp=8 oR=20 oL=20 hR=10 kR=20 hL=0 kL=18 nk=0");
        c(Act.STEPOVER, 1, 2, "0: hR=10 kR=30 sR=0 sp=12 rol=0 | 2.5: hR=42 kR=30 sR=-22 sp=14 rol=6 oR=34 oL=44 nk=18 | 5: hR=36 kR=22 sR=30 rol=-6 | 7: hR=0 kR=20 sR=12 hL=10 kL=30 sL=0 rol=-4 | 9.5: hL=42 kL=30 sL=-22 rol=-6 | 12: hL=34 kL=22 sL=28 rol=6 | 14: hL=0 kL=16 sL=0 hR=0 kR=16 sR=0 rol=0 nk=0 oR=14 oL=14 sp=8");
        // knee slide, chest out and arms wide
        c(Act.JOY_SLIDE, 3, 8, "0: g=100 py=0 pit=0 hR=20 kR=30 hL=10 kL=30 sp=4 aR=20 aL=20 oR=30 oL=30 eR=30 eL=30 nk=0 " +
                "| 14: g=100 py=0 pit=0 hR=20 kR=40 hL=16 kL=40 sp=6 oR=60 oL=60 | 19: g=0 py=-50 pit=-14 hR=26 kR=112 hL=26 kL=112 sR=12 sL=12 fR=-60 fL=-60 sp=-10 ch=-8 nk=-10 aR=10 aL=10 oR=104 oL=104 eR=14 eL=14 " +
                "| 24: g=0 py=-52 pit=-22 hR=18 kR=112 hL=18 kL=112 sR=14 sL=14 sp=-12 ch=-12 nk=-20 oR=128 oL=128 eR=10 eL=10 aR=0 aL=0 | 46: g=0 py=-52 pit=-22 hR=18 kR=112 hL=18 kL=112 sp=-14 ch=-12 nk=-22 oR=132 oL=132 " +
                "| 58: g=0 py=-50 pit=0 hR=4 kR=96 hL=4 kL=96 sp=2 ch=0 nk=0 oR=30 oL=30 aR=150 aL=150 eR=70 eL=70 fR=-60 fL=-60 | 74: g=0 py=-50 pit=0 hR=4 kR=96 hL=4 kL=96 oR=24 oL=24 aR=120 aL=120 eR=100 eL=100 " +
                "| 82: g=30 py=-34 pit=10 hR=70 kR=96 hL=-4 kL=80 sR=0 sL=0 sp=20 aR=30 aL=30 oR=20 oL=20 eR=40 eL=40 fR=0 fL=-30 | 90: g=100 py=0 pit=0 hR=4 kR=12 hL=0 kL=10 sp=4 aR=0 aL=0 oR=12 oL=12 eR=25 eL=25 fL=0");
        // the aeroplane, banking as it runs
        c(Act.JOY_PLANE, 5, 8, "0: oR=20 oL=20 aR=0 aL=0 eR=20 eL=20 rol=0 sp=8 | 8: oR=94 oL=94 aR=0 aL=0 eR=4 eL=4 rol=14 sp=12 nk=-10 | 26: rol=-14 oR=96 oL=90 | 44: rol=14 oR=90 oL=96 | 62: rol=-12 | 78: rol=4 oR=92 oL=92 sp=8 | 90: rol=0 oR=16 oL=16 nk=0 eR=25 eL=25");
        // jumps with the fist
        c(Act.JOY_FIST, 3, 8, "0: g=100 py=0 hR=10 kR=20 hL=10 kL=20 aR=0 oR=14 eR=30 aL=0 oL=14 eL=30 sp=6 " +
                "| 7: py=-6 g=100 hR=52 kR=88 hL=48 kL=84 aR=-30 oR=16 eR=100 aL=-30 oL=16 eL=60 sp=30 | 11: py=26 g=90 hR=34 kR=80 hL=-12 kL=34 aR=168 oR=10 eR=30 aL=20 oL=30 eL=70 sp=-6 nk=-20 | 15: py=10 aR=176 eR=10 hR=20 kR=40 hL=-4 kL=24 | 18: py=0 g=100 hR=24 kR=46 hL=16 kL=40 aR=150 eR=60 sp=6 " +
                "| 24: aR=172 eR=8 hR=6 kR=14 hL=4 kL=12 nk=-14 sp=-4 | 30: aR=120 eR=100 sp=8 | 36: aR=172 eR=8 sp=-4 | 42: aR=120 eR=100 sp=8 | 48: aR=172 eR=8 sp=-4 aL=20 oL=30 eL=70 | 60: aR=165 oR=-26 eR=14 aL=165 oL=-26 eL=14 sp=-6 nk=-16 | 76: aR=165 oR=-32 eR=14 aL=165 oL=-32 eL=14 | 90: aR=0 oR=12 eR=25 aL=0 oL=12 eL=25 sp=4 nk=0 hR=2 kR=8 hL=0 kL=8");
        // hands on the head, then on the knees
        c(Act.SAD, 6, 10, "0: aR=10 aL=10 oR=14 oL=14 eR=25 eL=25 sp=4 nk=0 | 12: aR=112 aL=112 oR=44 oL=44 eR=128 eL=128 tR=10 tL=10 sp=-6 nk=-12 | 40: aR=112 aL=112 oR=44 oL=44 eR=128 eL=128 tR=10 tL=10 sp=0 nk=16 " +
                "| 54: aR=52 aL=52 oR=16 oL=16 eR=14 eL=14 tR=0 tL=0 sp=54 ch=12 nk=16 hR=22 kR=30 hL=22 kL=30 | 78: aR=52 aL=52 oR=16 oL=16 eR=14 eL=14 sp=54 ch=12 nk=22 hR=22 kR=30 hL=22 kL=30 | 90: aR=0 aL=0 oR=10 oL=10 eR=16 eL=16 sp=10 ch=0 nk=14 hR=2 kR=6 hL=0 kL=6");
        c(Act.APPEAL, 4, 8, "0: aR=0 aL=0 oR=14 oL=14 eR=25 eL=25 | 8: aR=50 aL=50 oR=60 oL=60 eR=40 eL=40 sp=-4 nk=-6 | 26: aR=46 aL=46 oR=66 oL=66 eR=34 eL=34 sp=-4 | 34: aR=0 aL=0 oR=12 oL=12 eR=25 eL=25 sp=4 nk=0");
        GK_READY = new Clip(1000, 0, 0, "0: hR=34 kR=54 sR=12 fR=18 hL=34 kL=54 sL=12 fL=18 sp=24 ch=6 nk=-14 aR=26 oR=34 eR=54 aL=26 oL=34 eL=54");
        HOLD = new Clip(1000, 0, 0, "0: aR=30 aL=30 eR=92 eL=92 oR=6 oL=6 tR=-24 tL=-24");
        THROW_READY = new Clip(1000, 0, 0, "0: aR=172 aL=172 oR=10 oL=10 eR=70 eL=70 sp=-6 ch=-4");
    }

    private Clips() {}
}
