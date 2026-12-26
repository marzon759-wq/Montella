package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.entity.Duel23;

public class Display23 {
    public static void adjust(BeyRig var0) {
        double var1 = Duel23.floor(var0.e, var0.ex, var0.ey, var0.ez) - var0.ey;
        double var3 = Math.toRadians(Math.min(90.0, Math.hypot((double)var0.tx, (double)var0.tz)));
        double var5 = Math.max(0.005, 0.46 * Math.sin(var3) - 0.23 * Math.cos(var3) + 0.07);
        if (Double.isFinite(var1)) {
            var0.lift = Math.max(var0.lift, (float)(var1 + var5));
        }
    }
}
