package com.krolasyon.tidebell.story;

import java.util.HashMap;
import java.util.Map;

import static com.krolasyon.tidebell.story.Cut.v;
import static com.krolasyon.tidebell.world.SeaMap.*;

/** Every cutscene of the story. */
public final class Cuts {
    private static final Map<String, Cut> ALL = new HashMap<>();
    public static Cut get(String id) { return ALL.get(id); }
    private static Cut cut(String id) { Cut c = new Cut(id); ALL.put(id, c); return c; }
    static final double Q = QUAY + 1, B = BED + 1, K = KEEP + 1, D = DIAL + 1, G = BED + 2;

    static {
        cut("intro").hero(0.5, Q, -4, 0).music("sad").fade(false, 50).anim("hero", "look_far")
                .shot(62, v(30, 78, 78), v(4, 54, 8), v(14, 70, 54), v(0, 54, -10)).say("in1")
                .shot(55, v(-20, 44, 62), v(20, 50, 34), v(-6, 46, 54), v(22, 54, 30)).off(0, 1, -1).say("in2")
                .shot(50, v(-3.5, Q + .7, 4.5), v(0, Q + 1.3, -4), v(-2.2, Q + 1.3, 1.2), v(.4, Q + 1.5, -4)).say("in3")
                .shot(66, v(4, Q + 2.6, -13), v(0, Q + 1, 0), v(9, Q + 9, -25), v(0, Q - 2, 30)).off(0, 0, 0.5).sfx("chapter").title("title.game").wait(100).end();

        cut("nil").hero(0.5, Q, -15, 180).actor("nil", 0.5, Q, -21, 0).anim("nil", "plead").music("explore")
                .shot(48, v(4.2, Q + 1.9, -13), v(0, Q + 1.2, -20), v(3.4, Q + 1.8, -14), v(0, Q + 1.3, -20)).walk("nil", .5, Q, -17.4, 45).wait(45)
                .still(36, v(1.9, Q + 1.5, -14.4), v(.4, Q + 1.25, -17.4)).anim("nil", "plead").say("ni1")
                .still(36, v(-1.2, Q + 1.5, -18), v(.5, Q + 1.45, -15)).anim("hero", "talk").say("ni2")
                .shot(40, v(2.4, Q + 1.4, -15), v(.4, Q + 1.2, -17.4), v(1.8, Q + 1.4, -15.6), v(.4, Q + 1.25, -17.4)).anim("nil", "talk").say("ni3")
                .still(34, v(-1, Q + 1.5, -17.7), v(.5, Q + 1.45, -15)).anim("hero", "idle").say("ni4")
                .still(34, v(1.6, Q + 1.4, -15.2), v(.4, Q + 1.2, -17.4)).anim("nil", "brood").say("ni5")
                .shot(38, v(-3, Q + 1.4, -16.2), v(.5, Q + 1.3, -15), v(-2.2, Q + 1.5, -16), v(.5, Q + 1.4, -15)).hero(.5, Q, -15, 20).anim("hero", "brood").say("ni6")
                .shot(46, v(-4, Q + 2, -15.5), v(.4, Q + 1.2, -16.5), v(-3.4, Q + 1.9, -15.8), v(.4, Q + 1.2, -16.5)).anim("nil", "talk").say("ni7").wait(12)
                .hero(.5, Q, -15, 180).still(40, v(2.8, Q + 1.5, -16.2), v(.4, Q + 1.1, -16.2)).anim("nil", "offer").say("ni8").fx("arm").anim("hero", "take").sfx("clang").wait(26)
                .shot(58, v(1.8, Q + 1.4, -18.6), v(.4, Q + 1.4, -14), v(3.2, Q + 2.2, -21), v(0, Q + .8, -5)).hero(.5, Q, -15, 0).anim("hero", "guard").sfx("gears").wait(34).end();

        cut("nil2").hero(0.5, Q, -10, 180).actor("nil", .5, Q, -12.6, 0)
                .still(40, v(-1.6, Q + 1.4, -12.6), v(.5, Q + 1.4, -10)).anim("hero", "talk").say("ff1")
                .shot(42, v(2.6, Q + 1.6, -9.6), v(.3, Q + 1.1, -12.6), v(2, Q + 1.5, -10), v(.3, Q + 1.2, -12.6)).anim("nil", "point").say("ff2")
                .shot(64, v(-4, Q + 2.4, -10), v(1, Q, 4), v(-5, Q + 5, -7), v(0, B + 4, 50)).off(0.5, 1, 0).hero(.5, Q, -10, 0).heroTo(.5, Q, -3, 60).anim("hero", "idle").wait(70).end();

        cut("wreck").hero(.5, B, 117, 0).music("sad").anim("hero", "idle").heroTo(.5, B, 122.6, 60)
                .shot(60, v(6, B + 9, 112), v(0, B + 1, 124), v(4, B + 5, 114), v(0, B + 1.4, 124)).say("wr1")
                .hero(.5, B, 122.6, 0).shot(38, v(-1.8, B + 1.5, 126.6), v(.4, B + 1.4, 122.6), v(-1.1, B + 1.5, 125.4), v(.4, B + 1.45, 122.6)).off(-1, 0, 0).anim("hero", "brood").say("wr2")
                .actor("inci", 3.4, B, 124.6, 150).anim("inci", "helm").shot(44, v(1.4, B + 1.2, 121.2), v(3.2, B + .8, 124.4), v(.9, B + 1.3, 121.6), v(3.2, B + .8, 124.4)).say("wr3").leave("inci").wait(8)
                .shot(40, v(2, B + 1.8, 128.6), v(.4, B + 1.1, 123.4), v(1.6, B + 1.7, 127.6), v(.4, B + 1.2, 123)).anim("hero", "kneel").wait(20).say("wr4").sfx("bell_dull").fx("clapper").anim("hero", "take").wait(24)
                .shot(66, v(.5, B + 6, 134), v(.5, B + 1.4, 122), v(.5, B + 4.4, 131), v(.5, B + 1.4, 122)).off(-1, 0, 0).anim("hero", "guard").sfx("gears").say("wr5")
                .still(36, v(-1.4, B + 1.5, 125), v(.5, B + 1.45, 122.6)).anim("hero", "talk").say("wr6")
                .hero(.5, B, 122.6, 180).shot(60, v(.5, B + 1.2, 126.4), v(.5, B + 1.8, 110), v(.5, B + 1.6, 127.6), v(.5, B + 1.8, 108)).off(-1, 0.5, 0).anim("hero", "guard").sfx("gears").say("wr7").end();

        cut("ship").hero(-4.5, G, 191, 25).music("explore").actor("lodos", -8, G, 205.4, 90).anim("lodos", "stir").heroTo(-8.5, G, 200.4, 85)
                .shot(66, v(16, G + 16, 184), v(-20, G + 12, 208), v(9, G + 10, 188), v(-16, G + 9, 206)).wait(50).say("sh1")
                .hero(-8.5, G, 200.4, 10).face("lodos", 178).anim("lodos", "idle").still(38, v(-6.6, G + 1.7, 203.2), v(-8.5, G + 1.4, 200.4)).anim("hero", "talk").say("sh2")
                .shot(42, v(-6.6, G + 1.7, 200.6), v(-8, G + 1.4, 205.4), v(-7.2, G + 1.7, 201.6), v(-8, G + 1.4, 205.4)).anim("lodos", "talk").say("sh3")
                .still(40, v(-10.8, G + 1.6, 203), v(-8.5, G + 1.4, 200.4)).off(0, 0, -0.5).anim("hero", "point").say("sh4")
                .shot(44, v(-6.8, G + 1.4, 201.2), v(-8, G + 1.5, 205.4), v(-6.4, G + 1.8, 202.6), v(-8, G + 1.5, 205.4)).anim("lodos", "cheer").say("sh5").end();

        cut("breach").hero(-6.5, G, 208.5, 0).music("").actor("lodos", -4.8, G, 207.4, 0).anim("lodos", "cheer")
                .shot(52, v(-8.4, G + 2.6, 203.6), v(-3, G + 1.6, 216), v(-7.4, G + 2.2, 204.8), v(-3, G + 2, 216)).say("br1")
                .shot(60, v(5, G + 3, 214), v(-3, G + 1.8, 211), v(5, G + 3, 216), v(-3, G + 1.8, 211)).sfx("cannon").fx("cannon").wait(16)
                .shot(66, v(12, K + 8, 244), v(0, K + 5, GATE), v(9, K + 6, 248), v(0, K + 5, GATE)).wait(8).sfx("explosion").fx("breach").wait(56)
                .still(40, v(-4.4, G + 1.7, 212), v(-6, G + 1.4, 208)).anim("hero", "idle").anim("lodos", "idle").say("br2").wait(10).end();

        cut("fortress").hero(.5, K, 260, 0).music("explore").heroTo(.5, K, 272, 110)
                .shot(70, v(0, K + 2, 256), v(0, K + 12, 300), v((0) + ((0) - (0)) * .68, (K + 2) + ((K + 7) - (K + 2)) * .68, (256) + ((268) - (256)) * .68), v(0, K + 30, BELLZ)).wait(70).say("fo1").end();

        cut("admiral").hero(.5, D, 316, 0).music("sad").actor("sarkac", .5, D, 338, 0).anim("sarkac", "brood")
                .shot(58, v(-16, D + 14, 312), v(0, D + 2, 334), v(-9, D + 7, 318), v(0, D + 3, 336)).heroTo(.5, D, 327, 90).say("ad1")
                .hero(.5, D, 330, 0).shot(38, v(2.6, D + 2, 341.6), v(.4, D + 1.9, 338), v(1.7, D + 1.9, 340.8), v(.4, D + 1.95, 338)).anim("sarkac", "cradle").say("ad2")
                .still(38, v(-1.4, D + 1.6, 332.8), v(.5, D + 1.45, 330)).anim("hero", "plead").say("ad3")
                .face("sarkac", 180).shot(44, v(-2, D + 1.3, 333.6), v(.5, D + 2, 338), v(-1.4, D + 1.4, 334.6), v(.5, D + 2.1, 338)).anim("sarkac", "point").sfx("gears").say("ad4")
                .shot(36, v(1.8, D + 1.5, 332.8), v(.5, D + 1.45, 330), v(1.3, D + 1.5, 332.2), v(.5, D + 1.5, 330)).anim("hero", "brood").say("ad5")
                .shot(62, v(8.5, D + 1, 333.6), v(.5, D + 1.7, 334), v(9.8, D + 1.5, 333.8), v(.5, D + 1.7, 334)).anim("sarkac", "guard").anim("hero", "guard").sfx("bell").say("ad6").wait(14).end();

        cut("choice").hero(.5, D, 331.5, 0).music("sad").actor("sarkac", .5, D, 334.6, 180).anim("sarkac", "yield").anim("hero", "idle")
                .shot(46, v(4, D + 1.2, 331), v(.5, D + 1.1, 334), v(3, D + 1.2, 331.4), v(.5, D + 1.2, 334)).say("ch1")
                .still(36, v(-.9, D + 1.6, 334.2), v(.5, D + 1.45, 331.5)).anim("hero", "talk").say("ch2")
                .shot(34, v(1.7, D + 1.3, 332.2), v(.5, D + 1.4, 334.4), v(1.4, D + 1.35, 332.6), v(.5, D + 1.4, 334.4)).say("ch3").wait(20)
                .actor("nil", 1.2, D, 326, 0).shot(56, v(-5, D + 3, 324), v(0, D + 3, 340), v(-6, D + 5, 322), v(0, D + 8, BELLZ)).anim("nil", "idle").say("ch4").end();

        cut("tide").hero(.5, D, BELLZ - 8, 0).music("").shot(52, v(-6, D + 1.4, BELLZ - 12), v(0, D + 6, BELLZ), v(-4, D + 1.6, BELLZ - 11), v(0, D + 7, BELLZ)).anim("hero", "idle").say("ta1")
                .anim("hero", "ring").wait(18).sfx("bell").fx("bell").wait(70).fade(true, 16).wait(18)
                .hero(.5, Q, -3, 0).fx("flood").actor("nil", 2.2, Q, -3, 0).actor("lodos", -2.2, Q, -3.6, 0).anim("hero", "idle").anim("nil", "look_far").anim("lodos", "idle").sfx("sea").wait(40).fade(false, 20).music("ending").sfx("sea")
                .shot(58, v(-3.6, Q + 1.2, 3.6), v(.4, Q + 1.3, -3), v(-2.6, Q + 1.7, 2.6), v(.4, Q + 1.4, -3)).say("ta2").anim("nil", "cheer")
                .shot(70, v(-14, Q + 5, -6), v(14, Q - 6, 34), v(-10, Q + 9, -10), v(18, Q - 2, 40)).sfx("sea").wait(40).anim("lodos", "cheer").say("ta3").wait(20)
                .shot(64, v(-40, Q + 26, 70), v(4, Q, 10), v(-24, Q + 20, 80), v(10, Q, 20)).say("ta4").fade(true, 14).wait(16)
                .hero(20.5, B + 14, 26.5, 0).leave("lodos").leave("nil").anim("hero", "helm").wait(4).fade(false, 20)
                .shot(50, v(22.9, B + 15.6, 29.8), v(20.4, B + 15.3, 26.5), v(23.9, B + 16.4, 30.8), v(20.2, B + 15.3, 26.5)).say("ta5").wait(10)
                .shot(66, v(4, Q + 6, 50), v(20, Q + 6, 34), v(-20, Q + 16, 74), v(18, Q + 4, 30)).wait(120).fade(true, 50).wait(54).end();

        cut("still").hero(.5, D, 331.5, 0).music("sad").actor("sarkac", .5, D, 334.6, 180).anim("sarkac", "yield").actor("nil", 1.4, D, 326.5, 0)
                .shot(44, v(-2.6, D + 1.4, 334), v(.5, D + 1.2, 332.4), v(-3.4, D + 1.5, 333.6), v(.5, D + 1.2, 333)).anim("hero", "kneel").say("st1")
                .still(38, v(2.8, D + 1.5, 329), v(1.4, D + 1.3, 326.5)).anim("nil", "plead").say("st2").sfx("bell_dull").wait(20)
                .shot(62, v(10, D + 6, 318), v(0, D + 2, 333), v(20, D + 18, 306), v(0, D + 10, 345)).say("st3").fade(true, 14).wait(16)
                .hero(30.5, B, 66.5, 180).wait(20).fade(false, 20).shot(60, v(30, 90, 40), v(0, 54, -10), v(44, 104, 60), v(0, 50, -10)).say("st4").fade(true, 60).wait(64).end();
    }
}
