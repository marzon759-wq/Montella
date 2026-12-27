package com.krolasyon.golazo.model;

import java.util.HashMap;
import java.util.Map;

/** Joint angles in radians by name. Positive bends: limbs swing forward, the trunk leans forward, knees and elbows flex. */
public final class Pose {
    static final String[] NAMES = {
            "px", "py", "pz", "pit", "yaw", "rol", "sp", "spy", "spr", "ch", "chy", "chr", "nk", "nky", "hd", "hdy",
            "aR", "oR", "tR", "eR", "aL", "oL", "tL", "eL", "hR", "sR", "wR", "kR", "fR", "hL", "sL", "wL", "kL", "fL", "g"};
    static final Map<String, Integer> IX = new HashMap<>();
    static { for (int i = 0; i < NAMES.length; i++) IX.put(NAMES[i], i); }
    public static final int N = NAMES.length;
    public static final int PX = 0, PY = 1, PZ = 2, PIT = 3, YAW = 4, ROL = 5, SP = 6, SPY = 7, SPR = 8, CH = 9, CHY = 10, CHR = 11, NK = 12, NKY = 13, HD = 14, HDY = 15,
            AR = 16, OR = 17, TR = 18, ER = 19, AL = 20, OL = 21, TL = 22, EL = 23, HR = 24, SR = 25, WR = 26, KR = 27, FR = 28, HL = 29, SL = 30, WL = 31, KL = 32, FL = 33, G = 34;
    public final float[] v = new float[N];
    /** feet asked to be at a spot, right then left: how much, x y z of the ankle in metres from the player's place on the grass, and the slope of the sole */
    public final float[] ik = new float[10];

    public void set(Pose o) { System.arraycopy(o.v, 0, v, 0, N); System.arraycopy(o.ik, 0, ik, 0, 10); }
    public void clear() { java.util.Arrays.fill(v, 0); java.util.Arrays.fill(ik, 0); v[G] = 1; }

    float yaw(int b) {
        return switch (b) {
            case Rig.HIPS -> v[YAW]; case Rig.SPINE -> v[SPY]; case Rig.CHEST -> v[CHY]; case Rig.NECK -> v[NKY]; case Rig.HEAD -> v[HDY];
            case Rig.UARM_R -> -v[TR]; case Rig.UARM_L -> v[TL]; case Rig.THIGH_R -> -v[WR]; case Rig.THIGH_L -> v[WL]; default -> 0;
        };
    }
    float out(int b) {
        return switch (b) {
            case Rig.HIPS -> v[ROL]; case Rig.SPINE -> v[SPR]; case Rig.CHEST -> v[CHR];
            case Rig.UARM_R -> -v[OR]; case Rig.UARM_L -> v[OL]; case Rig.THIGH_R -> -v[SR]; case Rig.THIGH_L -> v[SL]; default -> 0;
        };
    }
    float bend(int b) {
        return switch (b) {
            case Rig.HIPS -> -v[PIT]; case Rig.SPINE -> -v[SP]; case Rig.CHEST -> -v[CH]; case Rig.NECK -> -v[NK]; case Rig.HEAD -> -v[HD];
            case Rig.UARM_R -> v[AR]; case Rig.UARM_L -> v[AL]; case Rig.FARM_R -> v[ER]; case Rig.FARM_L -> v[EL];
            case Rig.HAND_R -> v[ER] * .12f; case Rig.HAND_L -> v[EL] * .12f;
            case Rig.THIGH_R -> v[HR]; case Rig.THIGH_L -> v[HL]; case Rig.SHIN_R -> -v[KR]; case Rig.SHIN_L -> -v[KL];
            case Rig.FOOT_R -> v[FR]; case Rig.FOOT_L -> v[FL]; default -> 0;
        };
    }

    /** the same channel on the other side of the body; negative when its sign turns too */
    static int mirror(int i) {
        return switch (i) {
            case PZ, YAW, ROL, SPY, SPR, CHY, CHR, NKY, HDY -> -i - 1;
            case AR, OR, TR, ER -> i + 4; case AL, OL, TL, EL -> i - 4;
            case HR, SR, WR, KR, FR -> i + 5; case HL, SL, WL, KL, FL -> i - 5;
            default -> i;
        };
    }
}
