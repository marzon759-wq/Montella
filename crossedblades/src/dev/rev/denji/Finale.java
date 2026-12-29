package dev.rev.denji;

final class Finale {
    static final int LENGTH = 44;
    private static final Finale.Pattern[] MAP = new Finale.Pattern[108];

    private Finale() {
    }

    private static void put(
        int var0,
        int var1,
        double var2,
        double var4,
        int var6,
        double var7,
        Finale.Shape var9,
        String var10,
        String var11,
        String var12,
        String var13,
        int... var14
    ) {
        if (var14.length == var10.length() && MAP[var0] == null) {
            int var15 = 0;

            for (int var19 : var14) {
                if (var19 <= var15 || var19 >= 44) {
                    throw new IllegalArgumentException("Beat " + var0);
                }

                var15 = var19;
            }

            MAP[var0] = new Finale.Pattern(var1, var2, var4, (float)var6, var7, var9, var10, var11, var12, var13, var14);
        } else {
            throw new IllegalArgumentException("Invalid finisher " + var0);
        }
    }

    static boolean has(int var0) {
        return var0 > 0 && var0 < MAP.length && MAP[var0] != null;
    }

    static Finale.Pattern get(int var0) {
        return has(var0) ? MAP[var0] : MAP[1];
    }

    static int[] beats(int var0) {
        return get(var0).beats();
    }

    static int start(int var0) {
        return beats(var0)[0];
    }

    static int end(int var0) {
        int[] var1 = beats(var0);
        return var1[var1.length - 1];
    }

    static int color(int var0) {
        return get(var0).color();
    }

    static int index(int var0, int var1) {
        int[] var2 = beats(var0);

        for (int var3 = 0; var3 < var2.length; var3++) {
            if (var2[var3] == var1) {
                return var3;
            }
        }

        return -1;
    }

    static int nearest(int var0, float var1) {
        int[] var2 = beats(var0);
        int var3 = 0;

        while (var3 + 1 < var2.length && var1 > (float)(var2[var3] + var2[var3 + 1]) * 0.5F) {
            var3++;
        }

        return var3;
    }

    static float delta(int var0, float var1) {
        return var1 - (float)beats(var0)[nearest(var0, var1)];
    }

    static boolean cast(int var0) {
        return switch (var0) {
            case 16, 18, 22, 31, 33, 43, 44, 45, 46, 47, 48, 49 -> true;
            default -> false;
        };
    }

    static float damage(int var0, int var1) {
        if (Kata.is(var0)) {
            return get(var0).damage() * Kata.share(var0, var1);
        }

        Finale.Pattern var2 = get(var0);
        int var3 = var2.beats().length - 1;

        float var4 = switch (var0) {
            case 3, 14, 32, 48 -> 0.47F;
            case 13, 18, 23, 43, 47, 49 -> 0.64F;
            case 17 -> 0.81F;
            default -> 0.54F;
        };
        return var1 == var3 ? var2.damage() * var4 : var2.damage() * (1.0F - var4) * (0.8F + 0.4F * (float)(var1 + 1) / ((float)var3 + 1.0F)) / (float)var3;
    }

    static int charge(int var0) {
        return switch (var0) {
            case 16, 22 -> end(var0) - 16;
            case 17 -> end(var0) - 7;
            default -> Math.max(start(var0) + 1, end(var0) - 11);
            case 24 -> end(var0) - 21;
            case 43, 47 -> 10;
            case 45 -> 19;
            case 48 -> 26;
            case 49 -> 14;
        };
    }

    static boolean covers(int var0, double var1, double var3, double var5, double var7) {
        Finale.Pattern var9 = get(var0);
        double var10 = var9.width();

        return switch (var9.shape()) {
            case SOLO -> false;
            case FAN -> var1 >= -0.25 && var1 <= var7 + var10 && Math.abs(var3) < 0.6 + 0.72 * var1 && var5 < var10;
            case CRATER, RING -> var5 <= var10;
            case LINE -> var1 >= 0.0 && var1 <= Math.max(var7 + 0.9, var10) && Math.abs(var3) < (var0 == 14 ? 0.87 : 1.25);
            case BEAM -> var1 >= 0.0 && var1 <= Math.max(var7 + 1.0, var10) && Math.abs(var3) < (var0 == 44 ? 0.75 : 1.38);
            case STAR -> var5 < var10 && Math.abs(Math.sin(Math.atan2(var3, var1 - var7) * (var0 == 49 ? 2.5 : 2.0) + 0.785)) * var5 < 1.22;
            case CROSS -> var5 < var10 && (Math.abs(var1 - var7) < 0.79 || Math.abs(var3) < 0.79);
            case CAGE -> Math.abs(var1 - var7) < var10 * 0.83 && Math.abs(var3) < var10 * 0.83;
        };
    }

    static {
        put(1, 15051870, 4.7, 0.0, 30, 1.2, Finale.Shape.SOLO, "RLRR", "dodge", "ichi_dodge", "hit", 6, 10, 17, 28);
        put(2, 16344871, 6.4, 2.4, 38, 1.44, Finale.Shape.FAN, "LRRLRX", "motor", "rip", "smash", 6, 11, 15, 19, 23, 32);
        put(3, 15084354, 7.0, 3.6, 37, 1.75, Finale.Shape.CRATER, "RLRLUXD", "motor", "cyclone", "v5_break", 5, 9, 13, 17, 22, 26, 35);
        put(11, 16756802, 5.1, 0.0, 35, 1.24, Finale.Shape.SOLO, "LRLRD", "ichi_dodge", "art_11", "hit", 5, 9, 14, 21, 30);
        put(12, 10807039, 6.3, 2.5, 39, 1.12, Finale.Shape.RING, "RUD", "ichi_lunge", "art_12", "ichi_smash", 9, 16, 29);
        put(13, 2473215, 6.9, 6.8, 40, 1.68, Finale.Shape.LINE, "UWD", "ichi_slash3", "ichi_smash", "art_13", 8, 19, 32);
        put(14, 15213890, 7.7, 6.6, 39, 1.38, Finale.Shape.LINE, "RBRBRW", "ichi_dash", "art_14", "aizen_cut", 6, 10, 14, 18, 22, 33);
        put(15, 16733767, 6.9, 3.9, 38, 1.55, Finale.Shape.FAN, "LRBRP", "ichi_hollow", "ichi_flurry", "ichi_burst", 7, 13, 16, 21, 30);
        put(16, 15607580, 8.8, 9.0, 38, 1.66, Finale.Shape.BEAM, "LWWP", "release_15", "ichi_cero", "ichi_burst", 8, 18, 24, 34);
        put(17, 8641017, 7.5, 4.7, 42, 1.87, Finale.Shape.FAN, "LW", "ichi_guard", "aizen_unsheathe", "ichi_impact_heavy", 12, 33);
        put(18, 9204705, 9.0, 7.2, 43, 1.58, Finale.Shape.FAN, "UPD", "art_18", "aizen_pressure", "aizen_collapse", 10, 24, 35);
        put(19, 5692586, 6.3, 3.3, 38, 1.42, Finale.Shape.RING, "RBLRP", "art_19", "mirror_shift", "ichi_burst", 6, 12, 20, 25, 31);
        put(20, 10506495, 7.7, 4.2, 39, 1.41, Finale.Shape.STAR, "RBRLU", "ichi_dash", "art_20", "ichi_cross", 5, 13, 20, 28, 34);
        put(21, 5756927, 7.3, 6.0, 40, 1.6, Finale.Shape.CROSS, "RLXX", "art_21", "ichi_cross", "ichi_wave", 7, 12, 22, 32);
        put(22, 16732722, 8.7, 8.0, 40, 1.69, Finale.Shape.BEAM, "LUWX", "ichi_hollow", "ichi_cero", "ichi_cross", 8, 15, 24, 36);
        put(23, 16768144, 7.0, 6.3, 41, 1.82, Finale.Shape.LINE, "RUD", "aizen_unsheathe", "art_23", "v5_break", 9, 20, 31);
        put(24, 16721991, 7.4, 4.4, 41, 1.75, Finale.Shape.CRATER, "RBUXD", "art_24", "ichi_ultimate", "aizen_collapse", 5, 11, 18, 26, 37);
        put(31, 7136747, 7.9, 3.0, 37, 1.1, Finale.Shape.CAGE, "LPXP", "mirror_shift", "aizen_binding", "v5_break", 8, 16, 23, 30);
        put(32, 11431167, 7.1, 4.5, 38, 1.38, Finale.Shape.STAR, "RBRBRW", "ichi_dash", "mirror_shift", "aizen_cut", 5, 10, 15, 20, 25, 32);
        put(33, 16301641, 8.0, 3.4, 40, 1.41, Finale.Shape.CRATER, "ULXD", "aizen_seal", "mirror_shift", "v5_break", 10, 17, 26, 35);
        put(41, 6941924, 6.8, 3.5, 38, 1.25, Finale.Shape.STAR, "WBRD", "aizen_hypnosis", "aizen_doubles", "aizen_cut", 9, 18, 27, 33);
        put(42, 12487423, 7.5, 4.0, 38, 1.57, Finale.Shape.CROSS, "RBLRW", "aizen_doubles", "aizen_flash", "aizen_unsheathe", 6, 14, 22, 29, 35);
        put(43, 8797678, 9.0, 3.25, 40, 0.73, Finale.Shape.CAGE, "LPPPX", "aizen_pressure", "aizen_coffin", "aizen_collapse", 10, 17, 21, 25, 34);
        put(44, 16764499, 8.4, 6.0, 38, 0.86, Finale.Shape.BEAM, "LLPXP", "aizen_binding", "aizen_seal", "aizen_ray", 7, 14, 19, 24, 30);
        put(45, 8842965, 7.0, 4.1, 37, 1.94, Finale.Shape.RING, "WWX", "aizen_binding", "mirror_shift", "aizen_field", 12, 21, 31);
        put(46, 7387903, 9.0, 7.4, 40, 1.53, Finale.Shape.BEAM, "LPXP", "aizen_ray", "aizen_pressure", "aizen_fragor", 7, 15, 22, 33);
        put(47, 15173631, 9.4, 4.3, 40, 1.17, Finale.Shape.CAGE, "ULXPD", "aizen_flash", "aizen_coffin", "aizen_collapse", 9, 16, 24, 31, 36);
        put(48, 16731314, 9.3, 4.4, 41, 1.81, Finale.Shape.RING, "LPLPLPX", "aizen_pressure", "aizen_fragor", "aizen_collapse", 8, 12, 16, 20, 24, 28, 36);
        put(49, 10837247, 9.6, 4.6, 41, 1.73, Finale.Shape.STAR, "ULPLPD", "aizen_pressure", "aizen_dragons", "aizen_collapse", 10, 14, 18, 22, 26, 37);
        Luffy.patterns(MAP);
        Jin.patterns(MAP);
        Sung.patterns(MAP);
    }

    static record Pattern(
        int color,
        double reach,
        double width,
        float damage,
        double force,
        Finale.Shape shape,
        String hands,
        String opening,
        String charge,
        String crash,
        int[] beats
    ) {
    }

    static enum Shape {
        SOLO,
        FAN,
        CRATER,
        LINE,
        RING,
        BEAM,
        STAR,
        CROSS,
        CAGE;

        private Shape() {
        }
    }
}
