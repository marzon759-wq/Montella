package dev.rev.denji;

public final class Release {
    private static final int[] LENGTH = new int[]{24, 36, 38, 58, 38, 60, 46, 62, 38, 50, 54, 50, 60, 64};
    private static final int[] REVEAL = new int[]{12, 19, 20, 34, 21, 34, 26, 36, 21, 29, 31, 28, 35, 37};

    private Release() {
    }

    public static boolean is(String var0) {
        return target(var0) != 0;
    }

    public static int target(String var0) {
        if (var0 != null && var0.length() == 8 && var0.startsWith("shift_")) {
            int var1 = var0.charAt(6) - '0';
            int var2 = var0.charAt(7) - '0';
            int var3 = var1 * 10 + var2;
            return var2 >= 0 && var2 <= 9 && var3 >= 11 && var3 <= 24 ? var3 : 0;
        } else {
            return 0;
        }
    }

    public static int length(int var0) {
        if (Mori.is(var0)) {
            return 32;
        } else if (Garou.is(var0)) {
            return GarouArt.RITE[var0 - 90];
        } else if (Wang.is(var0)) {
            return Wang.RITE[var0 - 63];
        } else if (Sung.is(var0)) {
            return 36;
        } else if (Jin.is(var0)) {
            return 36;
        } else if (Luffy.is(var0)) {
            return 52;
        } else {
            return Nine.is(var0) ? 50 : (var0 >= 11 && var0 <= 24 ? LENGTH[var0 - 11] : 32);
        }
    }

    public static int reveal(int var0) {
        if (Mori.is(var0)) {
            return 18;
        } else if (Garou.is(var0)) {
            return GarouArt.REVEAL[var0 - 90];
        } else if (Wang.is(var0)) {
            return Wang.REVEAL[var0 - 63];
        } else if (Sung.is(var0)) {
            return 22;
        } else if (Jin.is(var0)) {
            return 22;
        } else if (Luffy.is(var0)) {
            return 32;
        } else {
            return Nine.is(var0) ? 25 : (var0 >= 11 && var0 <= 24 ? REVEAL[var0 - 11] : 16);
        }
    }

    public static String clip(int var0) {
        return (var0 < 11 || var0 > 24) && !Wang.live(var0) ? "shift" : "shift_" + var0;
    }
}
