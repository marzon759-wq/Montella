package com.krolasyon.wendigo.game;

/**
 * What it has become on what it has eaten (growth 0..1, see {@link Memory#growth}). Three shapes, and the way between them:
 * <ul>
 * <li>starved: thin, the coat patchy over the ribs, the eyes a dull amber</li>
 * <li>fed (from about six meals): the coat grown in thick, the eyes gone red</li>
 * <li>a giant (from about eighteen): a second crown of antler broken out along its spine; it runs upright, and the
 * trees in its way come down</li>
 * </ul>
 */
public final class Stage {
    private Stage() {}

    public static final float FED = 0.3f, GIANT = 0.7f;
    public static final String[] NAMES = {"starved", "fed", "giant"};

    public static int of(float g) { return g >= GIANT ? 2 : g >= FED ? 1 : 0; }

    /** 0..1: how far into being fed (coat, eyes), easing in round the threshold */
    public static float fed(float g) { return smooth((g - (FED - 0.08f)) / 0.16f); }

    /** 0..1: how far into being a giant (the back crown) */
    public static float giant(float g) { return smooth((g - (GIANT - 0.08f)) / 0.16f); }

    static float smooth(float x) {
        x = Math.max(0f, Math.min(1f, x));
        return x * x * (3 - 2 * x);
    }
}
