package com.krolasyon.beyblade.client;

import net.minecraft.world.phys.Vec3;

public class Flow {
    public static Vec3[] refine(Vec3[] var0, double var1, float var3) {
        int var4 = var0.length;
        if (var4 >= 6 && !(var1 < 0.001)) {
            Vec3[] var5 = new Vec3[var4];
            var5[0] = var0[0];
            double var6 = var1 / (double)(var4 - 1);
            Vec3 var8 = null;

            for (int var9 = 1; var9 < var4; var9++) {
                double var10 = (double)var9 / ((double)var4 - 1.0);
                double var12 = 0.185 * (double)var3 - 9.6 * var10;
                Vec3 var14 = var0[Math.min(var4 - 1, var9 + 2)].subtract(var0[Math.max(0, var9 - 3)]).normalize();
                if (var14.lengthSqr() < 0.01) {
                    var14 = var8 == null ? new Vec3(0.0, 0.0, -1.0) : var8;
                }

                double var15 = (0.1 + 0.26 * var10) * Math.min(1.0, (double)var9 / 7.0);
                Vec3 var17 = var14.add(-var14.z * var15 * Math.sin(var12), var15 * 0.72 * Math.cos(var12 + 0.4), var14.x * var15 * Math.sin(var12)).normalize();
                if (var8 != null) {
                    var17 = var8.lerp(var17, 0.44).normalize();
                }

                var5[var9] = var5[var9 - 1].add(var17.scale(var6));
                var8 = var17;
            }

            return var5;
        } else {
            return var0;
        }
    }
}
