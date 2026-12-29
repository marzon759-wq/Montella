package dev.rev.denji;

import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

final class Ranks {
    static final int[] COLORS = new int[]{2613247, 10275583, 13015295, 5630719, 1695999, 16717368};
    static final int[] REACH = new int[]{18, 8, 20, 6, 11, 16};
    static final float[] WIDTH = new float[]{0.64F, 0.6F, 0.76F, 1.42F, 0.93F, 0.77F};
    static final float[] HEIGHT = new float[]{1.97F, 1.93F, 2.22F, 1.53F, 2.14F, 2.05F};
    static final double[] HP = new double[]{34.0, 25.0, 38.0, 51.0, 58.0, 26.0};
    static final double[] SPEED = new double[]{0.364, 0.399, 0.33, 0.345, 0.284, 0.295};
    static final int[][] TIME = new int[][]{{11, 14, 22}, {9, 11, 22}, {15, 17, 26}, {13, 16, 25}, {16, 18, 26}, {15, 17, 32}};
    static final int[][] BEAT = new int[][]{{4, 6}, {3, 5}, {7, 9}, {6, 8}, {8, 10}, {7, 9}};
    static final int[] SPECIAL = new int[]{72, 81, 93, 88, 107, 115};
    static final double[] BASIC = new double[]{2.73, 2.52, 3.55, 2.76, 2.85, 10.6};
    static final double[] RANGE = new double[]{6.1, 6.95, 8.2, 7.75, 5.2, 12.0};
    static final float[] HIT = new float[]{4.2F, 3.2F, 5.25F, 5.5F, 5.1F, 3.8F};
    static final float[] SCALE = new float[]{1.03F, 0.99F, 1.17F, 1.28F, 1.14F, 1.1F};
    static final WeakHashMap<ServerPlayer, Integer> next = new WeakHashMap<>();

    Ranks() {
    }

    static boolean is(int var0) {
        return var0 >= 83 && var0 <= 88;
    }

    static int color(int var0) {
        return COLORS[var0 - 83];
    }

    static int length(int var0) {
        return REACH[var0 - 83];
    }

    static int selected(ServerPlayer var0) {
        int var1 = Ichigo.progress(var0).getInt("ShadowDeployment");
        return is(var1) ? var1 : 0;
    }

    static int count(Combat var0, ServerPlayer var1) {
        if (selected(var1) > 0) {
            return 1;
        } else {
            return var0.form >= 79 ? 6 : Math.min(6, (var0.form >= 77 ? 3 : (var0.form >= 75 ? 2 : 1)) + Shade.bank(var1));
        }
    }

    static boolean select(ServerPlayer var0, Denji.Key var1) {
        if (var1 == Denji.Key.SIGNATURE && var0.isShiftKeyDown()) {
            Combat var2 = Combat.players.get(var0);
            if (var2 != null && var2.bound == 7 && Sung.army(var2.form)) {
                if (var0.tickCount >= next.getOrDefault(var0, Integer.valueOf(0)) && Sung.ready(var2, var0)) {
                    next.put(var0, var0.tickCount + 4);
                    int var3 = selected(var0);
                    var3 = var3 == 88 ? 0 : (var3 == 0 ? 83 : var3 + 1);
                    Ichigo.progress(var0).putInt("ShadowDeployment", var3);
                    var0.displayClientMessage(
                        Component.translatable(
                            "sung.order",
                            new Object[]{Component.translatable(var3 == 0 ? "sung.squad" : "sung.form." + var3), Component.translatable("sung.style." + var3)}
                        ),
                        true
                    );
                    Luffy.at(var0, "sung_system", 0.31F, 0.98F + (float)(var3 == 0 ? 0 : var3 - 82) * 0.073F);
                    return true;
                } else {
                    return true;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }
}
