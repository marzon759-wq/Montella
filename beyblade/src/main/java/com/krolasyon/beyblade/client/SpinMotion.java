package com.krolasyon.beyblade.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;

public final class SpinMotion {
    private static final float RAD = (float) (Math.PI / 180.0);

    public static void pose(BeyRig var0) {
        float var1 = var0.spin;
        var0.spin = 0.49F * var1 + 13.0F * (float)Math.sin((double)(var1 * (float) (Math.PI / 180.0)) * 0.11);
        if (var0.state == 0) {
            float var2 = Math.max(0.0F, Math.min(1.0F, var0.ratio));
            double var3 = (double)var0.dir * ((double)var0.t * 0.48 + 0.16 * Math.sin((double)var0.t * 0.27));
            float var5 = (1.42F + 2.1F * (1.0F - var2) + 5.4F * (float)Math.exp((double)(-var0.t) * 0.155)) * Math.min(1.0F, 10.0F * var2);
            var0.tx = var0.tx + var5 * (float)Math.cos(var3);
            var0.tz = var0.tz + var5 * (float)Math.sin(var3);
        }
    }

    public static void edge(BeyRig var0, PoseStack var1, MultiBufferSource var2) {
        if (var0.state == 0 && !(var0.ratio < 0.08F) && var0.streak != null && var0.streak.length >= 3) {
            float var3 = Math.min(1.0F, (var0.ratio - 0.08F) * 1.32F);
            VertexConsumer var4 = Fx.buf(var2, Fx.SOFT);
            Matrix4f var5 = var1.last().pose();

            for (int var6 = 0; var6 < 2; var6++) {
                float var7 = var0.spin * (float) (Math.PI / 180.0) * (float)var0.dir
                    + (float)var6 * 2.63F
                    + 0.15F * (float)Math.sin((double)var0.t * 0.39 + (double)var6);
                float var8 = 0.79F + var0.partLift + (float)var6 * 0.095F + 0.044F * (float)Math.sin((double)var0.t * 0.46 + (double)var6);
                float var9 = (var6 == 0 ? 1.68F : 0.91F) * (0.48F + 0.52F * var3) * (float)var0.dir;
                float var10 = var3 * (var6 == 0 ? 0.94F : 0.58F);

                for (int var11 = 0; var11 < 14; var11++) {
                    float var12 = (float)var11 / 14.0F;
                    float var13 = (float)(var11 + 1) / 14.0F;

                    for (int var14 = 0; var14 < 4; var14++) {
                        float var15 = var14 < 2 ? var12 : var13;
                        float var16 = var14 != 0 && var14 != 3 ? 1.0F : -1.0F;
                        float var17 = var7 - var15 * var9;
                        float var18 = (1.0F - var15) * 0.045F;
                        float var19 = 1.052F + 0.065F * var15 + var16 * var18;
                        float var20 = var10 * (1.0F - var15) * (1.0F - var15) * Math.min(1.0F, 14.0F * var15);
                        float var21 = 0.76F * (1.0F - var15);
                        Fx.v(
                            var4,
                            var5,
                            var19 * (float)Math.cos((double)var17),
                            var8 + var16 * var18 - 0.048F * var15,
                            var19 * (float)Math.sin((double)var17),
                            var20 * (var21 + (1.0F - var21) * var0.streak[0]),
                            var20 * (var21 + (1.0F - var21) * var0.streak[1]),
                            var20 * (var21 + (1.0F - var21) * var0.streak[2]),
                            0.5F,
                            0.5F + var16 * 0.35F
                        );
                    }
                }
            }
        }
    }
}
