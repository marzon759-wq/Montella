package dev.rev.denji;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class Effects {
    private static final int INK = 1575189;
    private static final int SCARLET = 14031638;
    private static final int VERMILION = 15740952;
    private static final int AMBER = 16730676;
    private static final int WHITE = 16774386;
    private static final float PI = (float) Math.PI;
    private static final float TAU = (float) (Math.PI * 2);
    private static final int GOLD = 14477044;
    private static final int LEMON = 16645631;
    private static final float[] LINK_X = new float[]{0.0F, 0.71F, 1.0F, 1.0F, 0.71F, 0.0F, -0.71F, -1.0F, -1.0F, -0.71F, 0.0F};
    private static final float[] LINK_Y = new float[]{1.0F, 0.87F, 0.58F, -0.58F, -0.87F, -1.0F, -0.87F, -0.58F, 0.58F, 0.87F, 1.0F};
    private static final float[] BEVEL = new float[]{1.0F, 0.17F, -1.0F, 0.17F, 1.0F};
    private static final float[] THICK = new float[]{0.0F, 1.0F, 0.0F, -1.0F, 0.0F};
    private static final int[] STEEL = new int[]{10134182, 4077634, 2235427, 6446437};

    private Effects() {
    }

    private static float sin(float var0) {
        return (float)Math.sin((double)var0);
    }

    private static float cos(float var0) {
        return (float)Math.cos((double)var0);
    }

    private static float unit(float var0) {
        return Math.min(1.0F, Math.max(0.0F, var0));
    }

    private static float out(float var0) {
        float var1 = 1.0F - unit(var0);
        return 1.0F - var1 * var1;
    }

    private static float pulse(float var0, float var1) {
        return var0 < 0.0F ? 0.0F : 1.0F - out(var0 / var1);
    }

    private static float hash(int var0) {
        var0 ^= var0 >>> 16;
        var0 *= 2146121005;
        var0 ^= var0 >>> 15;
        var0 *= -2073254261;
        var0 ^= var0 >>> 16;
        return (float)(var0 & 16777215) / 1.6777216E7F;
    }

    private static void point(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, int var5, float var6) {
        var0.vertex(var1, var2, var3, var4).color(var5 >>> 16 & 0xFF, var5 >>> 8 & 0xFF, var5 & 0xFF, (int)(255.0F * unit(var6))).endVertex();
    }

    private static void ribbon(
        VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, int var7, float var8, boolean var9
    ) {
        float var10 = var3 - var2;
        if (!(var8 < 0.005F) && !(Math.abs(var10) < 0.02F) && !(var5 <= 0.0F)) {
            int var11 = Math.max(6, (int)(Math.abs(var10) * 13.5F));
            float var12 = 0.0F;
            float var13 = 0.0F;
            float var14 = 0.0F;
            float var15 = 0.0F;
            float var16 = 0.0F;
            float var17 = 0.0F;

            for (int var18 = 0; var18 <= var11; var18++) {
                float var19 = (float)var18 / (float)var11;
                float var20 = var2 + var10 * var19;
                float var21 = sin(var20);
                float var22 = -cos(var20);
                float var23 = 4.0F * var19 * (1.0F - var19) * (0.19F + 1.45F * var19);
                float var24 = var9 ? 0.65F + hash(var18 * 83 + 101) * 0.55F : 1.0F;
                float var25 = var4 - var5 * 0.14F * (1.0F - var19) * (1.0F - var19);
                float var26 = var5 * var23 * var24;
                float var27 = var21 * var25;
                float var28 = var22 * var25;
                float var29 = var21 * (var25 - var26);
                float var30 = var22 * (var25 - var26);
                float var31 = var26 * var6;
                float var32 = var8 * (0.21F + 0.79F * unit(var19 * 2.2F));
                if (var18 > 0) {
                    point(var0, var1, var12, 0.0F, var13, var7, var17);
                    point(var0, var1, var14, var15, var16, var7, var17 * 0.71F);
                    point(var0, var1, var29, var31, var30, var7, var32 * 0.71F);
                    point(var0, var1, var27, 0.0F, var28, var7, var32);
                }

                var12 = var27;
                var13 = var28;
                var14 = var29;
                var15 = var31;
                var16 = var30;
                var17 = var32;
            }
        }
    }

    private static void cut(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6) {
        cutBase(var0, var1, var2, var3, var4, var5, var6);
        AnimeFX.teeth(var0, var1, var2, var3, var4, var5, var6);
    }

    private static void cutBase(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6) {
        float var7 = var3 - var2;
        if (!(Math.abs(var7) < 0.02F) && !(var6 < 0.01F)) {
            ribbon(var0, var1, var2, var3, var4 + var5 * 0.23F, var5 * 1.62F, 0.71F, 15740952, var6 * 0.18F, false);
            ribbon(var0, var1, var2 - 0.18F * var7, var3, var4 + var5 * 0.052F, var5 * 1.03F, 0.67F, 1575189, var6, true);
            ribbon(var0, var1, var2 - 0.02F * var7, var3, var4, var5 * 0.93F, 0.65F, 8390422, var6, false);
            ribbon(var0, var1, var2, var3, var4, var5 * 0.82F, 0.64F, 14031638, var6, true);
            ribbon(var0, var1, var2 + 0.03F * var7, var3, var4, var5 * 0.53F, 0.63F, 15740952, var6, false);
            ribbon(var0, var1, var2 + 0.08F * var7, var3, var4, var5 * 0.375F, 0.65F, 16730676, var6, false);
            ribbon(var0, var1, var2 + 0.12F * var7, var3, var4, var5 * 0.181F, 0.69F, 16774386, var6, false);
            ribbon(var0, var1, var2 + 0.2F * var7, var3, var4 + 0.006F, var5 * 0.076F, 0.68F, 16777215, var6, false);
            ribbon(var0, var1, var2 - 0.23F * var7, var3, var4 + 0.48F * var5, var5 * 0.039F, -0.74F, 16730676, var6 * 0.94F, false);
            ribbon(var0, var1, var2 - 0.06F * var7, var3 - 0.12F * var7, var4 + 0.58F * var5, var5 * 0.026F, -0.61F, 16774386, var6 * 0.83F, false);
            ribbon(var0, var1, var2 - 0.27F * var7, var3 - 0.13F * var7, var4 + var5 * 0.26F, var5 * 0.084F, 0.8F, 1575189, 0.95F * var6, false);
            ribbon(var0, var1, var2 - 0.18F * var7, var3 - 0.05F * var7, var4 + var5 * 0.25F, var5 * 0.048F, 0.85F, 16774386, var6, false);
            ribbon(var0, var1, var2 - 0.1F * var7, var3 - 0.17F * var7, var4 - var5 * 0.94F, var5 * 0.11F, 0.37F, 14031638, 0.92F * var6, true);

            for (int var8 = 0; var8 < 10; var8++) {
                float var9 = hash(var8 + 861) * 0.87F - 0.25F;
                float var10 = 0.13F + 0.26F * hash(var8 + 778);
                float var11 = var4 + var5 * (var8 % 3 == 0 ? 0.33F + 0.35F * hash(var8 + 331) : -0.36F - hash(var8 + 668) * 0.75F);
                int var12 = var8 % 4 == 0 ? 16774386 : (var8 % 4 == 1 ? 1575189 : (var8 % 4 == 2 ? 14031638 : 16730676));
                ribbon(
                    var0,
                    var1,
                    var2 + var7 * var9,
                    var2 + var7 * (var9 + var10),
                    var11,
                    var5 * (0.026F + 0.062F * hash(var8 + 74)),
                    0.71F,
                    var12,
                    0.95F * var6,
                    false
                );
            }
        }
    }

    private static void swing(VertexConsumer var0, Matrix4f var1, float var2, float var3, int var4, float var5, float var6, float var7) {
        if (!(var2 < -2.65F) && !(var2 > 5.75F)) {
            float var8 = unit(0.59F + var2 * 0.223F);
            float var9 = var8 * var8 * (3.0F - 2.0F * var8);
            float var10 = unit((var2 - 0.59F) * 0.194F);
            float var11 = unit((5.75F - var2) * 0.31F);
            Matrix4f var12 = new Matrix4f(var1).translate(0.0F, var5, -0.16F).rotateZ(var3).rotateX(-0.1F * (float)var4);
            float var13 = var6 + 0.28F * out((var2 + 2.0F) / 6.0F);
            float var14 = (1.52F - 3.04F * var9) * (float)var4;
            float var15 = (1.52F - 3.04F * var10) * (float)var4;
            Matrix4f var16 = new Matrix4f(var12).rotateX(0.127F * (float)var4);
            ribbon(var0, var16, var15 + 0.44F * (float)var4, var14, var13 + 0.29F, 0.047F, 0.9F, 1575189, var11 * 0.92F, false);
            ribbon(var0, var16, var15 + 0.14F * (float)var4, var14, var13 + 0.28F, 0.036F, 0.9F, 15740952, var11, false);
            ribbon(var0, var16, var15 + 0.34F * (float)var4, var14 + 0.05F * (float)var4, var13 + 0.25F, 0.022F, 0.9F, 16774386, var11, false);
            float var17 = var14 - var15;
            ribbon(var0, var12, var15 - 0.14F * var17, var14, var13, var7 * 0.55F, -0.77F, 1575189, var11 * 0.97F, true);
            ribbon(var0, var12, var15, var14, var13, var7 * 0.46F, -0.72F, 14031638, var11, false);
            ribbon(var0, var12, var15 + 0.08F * var17, var14, var13, var7 * 0.26F, -0.69F, 15740952, var11, false);
            ribbon(var0, var12, var15 + 0.17F * var17, var14, var13, var7 * 0.13F, -0.61F, 16730676, var11, false);
            cut(var0, var12, var15, var14, var13, var7, var11);

            for (int var18 = 0; var18 < 14; var18++) {
                float var19 = unit((var2 + 1.6F - hash(var18 + 577) * 3.0F) / 4.7F);
                if (!(var19 <= 0.0F) && !(var19 >= 1.0F)) {
                    float var20 = (float)var4 * (hash(var18 + 331) - 0.5F) * 1.87F - (float)var4 * 1.55F * var19;
                    float var21 = var13 + hash(var18 + 178) * 0.69F * var19;
                    float var22 = 0.13F + 0.62F * hash(var18 + 711);
                    cinder(
                        var0,
                        var12,
                        sin(var20) * var21,
                        (hash(var18 + 24) - 0.35F) * var19,
                        -cos(var20) * var21,
                        (float)(-var4) * var22 * cos(var20),
                        0.14F * var19,
                        (float)(-var4) * var22 * sin(var20),
                        0.019F,
                        0.97F * sin(var19 * (float) Math.PI)
                    );
                }
            }
        }
    }

    private static void streak(
        VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9, float var10
    ) {
        if (!(var10 < 0.01F)) {
            float var11 = var2 - var5;
            float var12 = var3 - var6;
            float var13 = var4 - var7;
            float var14 = (float)Math.sqrt((double)(var5 * var5 + var6 * var6));
            float var15 = var14 > 1.0E-5F ? -var6 / var14 : 1.0F;
            float var16 = var14 > 1.0E-5F ? var5 / var14 : 0.0F;
            float var17 = Math.max(1.0E-5F, (float)Math.sqrt((double)(var14 * var14 + var7 * var7)));

            for (int var18 = 0; var18 < 2; var18++) {
                float var19 = (var18 == 0 ? var15 : -var7 * var16 / var17) * var8;
                float var20 = (var18 == 0 ? var16 : var7 * var15 / var17) * var8;
                float var21 = (var18 == 0 ? 0.0F : var14 / var17) * var8;
                point(var0, var1, var11, var12, var13, var9, 0.0F);
                point(var0, var1, var2 - var5 * 0.19F + var19, var3 - var6 * 0.19F + var20, var4 - var7 * 0.19F + var21, var9, var10);
                point(var0, var1, var2, var3, var4, 16774386, var10);
                point(var0, var1, var2 - var5 * 0.19F - var19, var3 - var6 * 0.19F - var20, var4 - var7 * 0.19F - var21, var9, var10);
            }
        }
    }

    private static void cinder(
        VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9
    ) {
        streak(var0, var1, var2, var3, var4, var5 * 1.3F, var6 * 1.3F, var7 * 1.3F, var8 * 2.8F, 15740952, var9 * 0.29F);
        streak(var0, var1, var2, var3, var4, var5, var6, var7, var8 * 1.36F, 14031638, var9);
        streak(var0, var1, var2, var3, var4, var5 * 0.76F, var6 * 0.76F, var7 * 0.76F, var8 * 0.76F, 16730676, var9);
    }

    private static void steam(VertexConsumer var0, Matrix4f var1, float var2, float var3, int var4) {
        if (!(var2 < 0.0F) && !(var2 >= var3)) {
            Matrix4f var5 = new Matrix4f();

            for (int var6 = 0; var6 < 10; var6++) {
                int var7 = 45 + var4 * 13 + var6 * 37;
                float var8 = var2 / (9.0F + hash(var7 + 2) * 6.0F) - (float)var6 * 0.052F;
                if (!(var8 < 0.0F) && !(var8 >= 1.0F)) {
                    float var9 = (float)var4 * (0.16F + out(var8) * (0.22F + 0.66F * hash(var7 + 1)));
                    float var10 = 1.59F + 0.72F * var8 * var8 + 0.11F * sin(var8 * 7.0F + (float)var7);
                    float var11 = 0.09F + out(var8) * (0.44F + 0.39F * hash(var7 + 3));
                    float var12 = 0.043F + out(var8) * (0.24F + 0.17F * hash(var7 + 4));
                    float var13 = unit((var3 - var2) * 0.25F) * 0.54F * unit(var8 * 8.0F) * unit((1.0F - var8) * 2.6F);

                    for (int var14 = 0; var14 < 2; var14++) {
                        var5.set(var1)
                            .translate(var9, var10, var11)
                            .rotateY((float)var14 * (float) Math.PI / 2.0F + var8 * 0.59F)
                            .rotateZ(var8 * (float)var4 + (float)var7);
                        int var15 = var6 % 3 == 0 ? 16181711 : (var6 % 3 == 1 ? 4800839 : 9074548);

                        for (int var16 = 0; var16 < 8; var16++) {
                            float var17 = (float)var16 * (float) Math.PI / 4.0F;
                            float var18 = var17 + (float) (Math.PI / 4);
                            point(var0, var5, cos(var17) * var12, sin(var17) * var12, 0.0F, var15, 0.0F);
                            point(var0, var5, cos(var18) * var12, sin(var18) * var12, 0.0F, var15, 0.0F);
                            point(var0, var5, cos(var18) * var12 * 0.28F, sin(var18) * var12 * 0.28F, 0.0F, var15, var13);
                            point(var0, var5, cos(var17) * var12 * 0.28F, sin(var17) * var12 * 0.28F, 0.0F, var15, var13);
                        }

                        for (int var19 = 0; var19 < 4; var19++) {
                            point(
                                var0,
                                var5,
                                cos((float)var19 * (float) Math.PI / 2.0F) * var12 * 0.34F,
                                sin((float)var19 * (float) Math.PI / 2.0F) * var12 * 0.34F,
                                0.0F,
                                var15,
                                var13
                            );
                        }
                    }
                }
            }
        }
    }

    private static void eruption(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4) {
        if (!(var2 < 0.0F) && !(var2 >= 11.0F)) {
            for (int var5 = 0; var5 < 34; var5++) {
                int var6 = 1231 + var5 * 73;
                float var7 = var2 / (6.0F + 5.0F * hash(var6 + 3));
                if (!(var7 >= 1.0F)) {
                    float var8 = (float)var5 * 2.39996F;
                    float var9 = (0.37F + hash(var6) * 0.96F) * var4;
                    float var10 = cos(var8) * var9;
                    float var11 = sin(var8) * var9;
                    float var12 = (hash(var6 + 4) * 1.32F - 0.26F) * var4;
                    float var13 = 0.12F + 0.88F * out(var7);
                    float var14 = Math.min(var13, (1.0F - var7) * (0.17F + 0.46F * hash(var6 + 2)));
                    float var15 = var10 * var13;
                    float var16 = var3 + var12 * var13 - 0.38F * var7 * var7;
                    float var17 = var11 * var13;
                    cinder(
                        var0,
                        var1,
                        var15,
                        var16,
                        var17,
                        var10 * var14,
                        (var12 - 0.4F * var7) * var14,
                        var11 * var14,
                        0.014F + 0.014F * hash(var6 + 6),
                        unit((1.0F - var7) * 2.0F)
                    );
                }
            }
        }
    }

    private static void ignition(VertexConsumer var0, Matrix4f var1, float var2) {
        ignitionBase(var0, var1, var2);
        AnimeFX.ignition(var0, var1, var2);
    }

    private static void ignitionBase(VertexConsumer var0, Matrix4f var1, float var2) {
        if (!(var2 < 13.0F)) {
            Matrix4f var3 = new Matrix4f(var1).translate(0.04F, 1.38F, -0.23F);
            spray(var0, var3, var2 - 15.0F, 0.0F, 0.0F, 0.0F, 0.53F, 19, 72);
            if (var2 < 25.0F) {
                float var4 = unit((var2 - 14.0F) / 3.0F) * unit((24.0F - var2) / 5.0F);
                cinder(var0, var3, 0.17F * var4, 0.16F * var4, -0.77F * var4, 0.15F * var4, 0.14F * var4, -0.81F * var4, 0.024F, var4);
            }

            for (int var11 = 0; var11 < 3; var11++) {
                float var5 = var2 - 23.0F - (float)(3 * var11);
                if (!(var5 < 0.0F) && !(var5 >= 8.0F)) {
                    Matrix4f var6 = new Matrix4f(var3).rotateX((float) (Math.PI / 2)).rotateZ(0.24F * (float)var11);
                    shock(var0, var6, var5, 8.0F, 0.38F + 0.13F * (float)var11);
                }
            }

            Matrix4f var12 = new Matrix4f(var1).translate(0.0F, 0.07F, 0.0F);
            shock(var0, var12, var2 - 24.0F, 10.0F, 1.55F);
            spray(var0, var3, var2 - 23.0F, 0.0F, 0.0F, -0.04F, 0.72F, 13, 127);
            if (var2 >= 23.0F && var2 < 30.0F) {
                float var13 = var2 - 23.0F;

                for (int var16 = -1; var16 <= 1; var16 += 2) {
                    for (int var7 = 0; var7 < 8; var7++) {
                        float var8 = (var13 + 0.44F - (float)var7 * 0.38F) / 4.3F;
                        if (!(var8 < 0.0F) && !(var8 > 1.0F)) {
                            float var9 = (float)var16 * (0.21F + 0.64F * out(var8));
                            float var10 = (hash(var7 + 533) - 0.62F) * out(var8);
                            cinder(var0, var3, var9, var10, -0.14F * var8, var9 * 0.72F, var10 * 0.84F, -0.07F, 0.021F, unit((1.0F - var8) * 2.0F));
                        }
                    }
                }
            }

            impact(var0, var1, var2 - 30.0F, 1.62F, -0.45F, 1.02F, 155);
            eruption(var0, var1, var2 - 30.0F, 1.63F, 1.03F);

            for (int var14 = -1; var14 <= 1; var14 += 2) {
                steam(var0, var1, var2 - 24.0F, 16.0F, var14);
                steam(var0, var1, var2 - 42.0F, 14.0F, var14);
                float var17 = var2 - (float)(var14 > 0 ? 37 : 41);
                spray(var0, var1, var17, 0.41F * (float)var14, 0.97F, -0.16F, 0.88F, 19, 310 + var14);
                if (var17 >= 0.0F && var17 < 7.0F) {
                    Matrix4f var19 = new Matrix4f(var1).translate((float)var14 * 0.34F, 1.23F, -0.12F).rotateZ((float)(-var14) * 1.14F);
                    cut(
                        var0,
                        var19,
                        (float)var14 * (-0.82F + 2.24F * out(var17 / 8.0F)),
                        (float)var14 * (-0.82F + 2.41F * out((var17 + 1.0F) / 4.0F)),
                        0.57F + 0.63F * out(var17 / 5.0F),
                        0.18F,
                        unit((7.0F - var17) / 4.0F)
                    );
                }
            }

            float var15 = var2 - 45.0F;
            if (!(var15 < 0.0F)) {
                eruption(var0, var1, var15, 0.64F, 1.87F);
                shock(var0, var12, var15, 10.0F, 2.87F);
                shock(var0, var12, var15 - 2.0F, 8.0F, 2.19F);

                for (int var18 = 0; var18 < 3; var18++) {
                    float var20 = unit((var15 - (float)var18 * 0.87F) / 8.0F);
                    if (!(var20 <= 0.0F) && !(var20 >= 1.0F)) {
                        Matrix4f var21 = new Matrix4f(var1).translate(0.0F, 0.34F + 1.97F * var20, 0.0F).rotateZ((float)(var18 - 1) * 0.2F);
                        float var22 = (float) (Math.PI * 2) * (float)var18 / 3.0F + var20 * 3.65F;
                        float var23 = 0.76F + out(var20) * 1.08F;
                        ribbon(var0, var21, var22, var22 + 2.26F, var23, 0.12F, 0.9F, 1575189, 0.71F * sin(var20 * (float) Math.PI), true);
                        ribbon(var0, var21, var22, var22 + 2.38F, var23, 0.076F, 0.9F, 15740952, sin(var20 * (float) Math.PI), false);
                        ribbon(var0, var21, var22 + 0.28F, var22 + 2.38F, var23, 0.036F, 0.77F, 16774386, sin(var20 * (float) Math.PI), false);
                    }
                }
            }
        }
    }

    private static void spray(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, int var7, int var8) {
        if (!(var2 < 0.0F) && !(var2 > 9.0F)) {
            for (int var9 = 0; var9 < var7; var9++) {
                int var10 = var8 + 17 * var9;
                float var11 = var2 / (4.0F + hash(var10 + 1) * 5.0F);
                if (!(var11 >= 1.0F)) {
                    float var12 = hash(var10 + 2) * (float) (Math.PI * 2);
                    float var13 = (0.4F + 0.8F * hash(var10 + 3)) * var6;
                    float var14 = cos(var12) * var13;
                    float var15 = sin(var12) * var13;
                    float var16 = (hash(var10 + 4) - 0.5F) * var13 * 1.55F;
                    float var17 = 0.08F + 0.92F * out(var11);
                    float var18 = Math.min(var17, (1.0F - var11) * (0.21F + 0.29F * hash(var10 + 5)));
                    float var19 = unit((1.0F - var11) * 2.0F);
                    int var20 = var9 % 5 == 0 ? 14031638 : (var9 % 3 == 0 ? 16730676 : 15740952);
                    streak(
                        var0,
                        var1,
                        var3 + var17 * var14,
                        var4 + var17 * var15 - 0.36F * var6 * var11 * var11,
                        var5 + var17 * var16,
                        var14 * var18,
                        (var15 - 0.36F * var6 * var11) * var18,
                        var16 * var18,
                        (0.015F + 0.019F * hash(var10 + 6)) * var6 * var19,
                        var20,
                        var19
                    );
                }
            }
        }
    }

    private static void shock(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4) {
        if (!(var2 < 0.0F) && !(var2 >= var3)) {
            float var5 = var2 / var3;
            float var6 = var4 * (0.1F + 0.9F * out(var5));
            float var7 = 1.0F - var5;
            float var8 = (0.08F + 0.16F * var7) * var4 * 0.46F;

            for (int var9 = 0; var9 < 3; var9++) {
                float var10 = (float)var9 * (float) (Math.PI * 2) / 3.0F + var5 * 0.8F;
                ribbon(var0, var1, var10 - 0.18F, var10 + 2.15F, var6 + var8 * 0.08F, var8 * 1.18F, 0.87F, 1575189, 0.86F * var7, true);
                ribbon(var0, var1, var10, var10 + 2.05F, var6, var8, 0.8F, 15740952, 0.82F * var7, true);
                ribbon(var0, var1, var10, var10 + 2.05F, var6, var8 * 0.25F, 0.6F, 16774386, var7, false);
                ribbon(var0, var1, var10 + 0.32F, var10 + 1.8F, var6 + 0.11F, var8 * 0.13F, 0.23F, 16730676, 0.88F * var7, false);
            }
        }
    }

    private static void impact(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, int var6) {
        if (!(var2 < 0.0F) && !(var2 >= 9.0F)) {
            spray(var0, var1, var2, 0.0F, var3, var4, var5, 23, var6);
            Matrix4f var7 = new Matrix4f(var1).translate(0.0F, var3, var4).rotateX((float) (Math.PI / 2));
            shock(var0, var7, var2, 4.0F, 0.7F * var5);
            if (var2 < 2.5F) {
                float var8 = pulse(var2, 2.5F);

                for (int var9 = 0; var9 < 8; var9++) {
                    float var10 = (float) (Math.PI * 2) * (float)var9 / 8.0F + 0.31F;
                    float var11 = (var9 % 2 == 0 ? 0.73F : 0.29F) * var5 * var8;
                    float var12 = cos(var10) * var11;
                    float var13 = sin(var10) * var11;
                    streak(var0, var1, var12, var3 + var13, var4, var12 * 1.2F, var13 * 1.2F, 0.0F, 0.056F * var5 * var8, 16730676, var8);
                }
            }
        }
    }

    private static void exhaust(VertexConsumer var0, Matrix4f var1, float var2, float var3, int var4) {
        for (int var5 = 0; var5 < 24; var5++) {
            int var6 = var4 + 7 * var5;
            float var7 = (float) (Math.PI * 2) * hash(var6 + 1);
            float var8 = 0.3F + 0.55F * hash(var6 + 2);
            float var9 = (var2 * (0.09F + 0.06F * hash(var6 + 4)) + hash(var6 + 3)) % 1.0F;
            float var10 = cos(var7) * var8;
            float var11 = sin(var7) * var8;
            float var12 = (0.58F + hash(var6 + 5) * 1.62F) * var3;
            streak(
                var0,
                var1,
                var10,
                var11,
                -0.73F + var9 * 2.95F,
                -0.11F * var10,
                -0.12F * var11,
                -var12,
                0.009F + 0.022F * hash(var6 + 6),
                var5 % 3 == 0 ? 16774386 : 15740952,
                var3 * sin(var9 * (float) Math.PI) * 0.89F
            );
        }
    }

    private static void sprint(VertexConsumer var0, Matrix4f var1, float var2) {
        sprintBase(var0, var1, var2);
        AnimeFX.sprint(var0, var1, var2);
    }

    private static void sprintBase(VertexConsumer var0, Matrix4f var1, float var2) {
        float var3 = var2 % 8.0F;

        for (int var4 = -1; var4 <= 1; var4 += 2) {
            float var5 = (var3 + (float)(var4 == 1 ? 0 : 4)) % 8.0F / 8.0F;
            float var6 = (float)var4 * 0.135F;
            if (var5 < 0.64F) {
                float var7 = 0.95F * unit((0.64F - var5) * 2.75F);

                for (int var8 = 0; var8 < 5; var8++) {
                    float var9 = (float)var4 * (0.11F + hash(var8 + 57) * 0.38F);
                    float var10 = 0.26F * hash(var8 + 92);
                    float var11 = 0.09F + var5 * (1.92F + hash(var8 + 25) * 0.64F);
                    cinder(
                        var0,
                        var1,
                        var6 + var9 * var5,
                        0.046F + var10 * sin(var5 * (float) Math.PI * 1.56F),
                        var11,
                        var9 * 0.31F,
                        var10 * cos(var5 * (float) Math.PI * 1.56F),
                        0.24F + hash(var8 + 76) * 0.31F,
                        0.018F,
                        var7
                    );
                }
            }

            for (int var12 = 0; var12 < 2; var12++) {
                float var13 = sin((var5 + 0.16F + (float)var12 * 0.13F) * (float) (Math.PI * 2)) * 0.395F + 0.605F;
                float var14 = var6 + (float)var4 * (0.07F + (float)var12 * 0.095F);
                float var15 = 0.11F + 0.23F * (float)var12;
                float var16 = 0.48F + var13 * 0.88F;
                streak(var0, var1, var14, 0.061F + 0.04F * (float)var12, var15, -0.073F, 0.023F, -var16, 0.032F, 1575189, 0.71F * var13);
                streak(var0, var1, var14, 0.066F + 0.04F * (float)var12, var15, -0.073F, 0.023F, -var16 * 0.91F, 0.021F, 15740952, 0.99F * var13);
                streak(var0, var1, var14, 0.069F + 0.04F * (float)var12, var15, -0.073F, 0.023F, -var16 * 0.78F, 0.011F, 16645631, 0.91F * var13);
            }
        }
    }

    private static void dodge(VertexConsumer var0, Matrix4f var1, String var2, float var3) {
        dodgeBase(var0, var1, var2, var3);
        AnimeFX.dodge(var0, var1, var2, var3);
    }

    private static void dodgeBase(VertexConsumer var0, Matrix4f var1, String var2, float var3) {
        if (!(var3 >= 10.0F)) {
            float var4 = switch (var2) {
                case "dodge_left" -> (float) (Math.PI / 2);
                case "dodge_right" -> (float) (-Math.PI / 2);
                case "dodge_back" -> (float) Math.PI;
                default -> 0.0F;
            };
            Matrix4f var5 = new Matrix4f(var1).rotateY(var4);
            float var19 = unit((var3 - 0.3F) / 1.75F) * unit((9.6F - var3) / 4.0F);
            float var7 = 3.18F * unit(var3 / 4.0F) * unit((10.0F - var3) / 4.0F);
            boolean var8 = var2.equals("dodge_back");
            float var9 = var8 ? 0.19F * sin((float) Math.PI * unit(var3 / 8.0F)) : 0.0F;

            for (int var10 = 0; var10 < 26; var10++) {
                float var11 = hash(var10 + 927);
                float var12 = (float)(var10 % 2 == 0 ? 1 : -1) * (0.14F + 0.24F * hash(var10 + 533));
                float var13 = var9 + 0.12F + var11 * (var8 ? 1.31F : 1.06F);
                float var14 = var7 * (0.41F + 0.59F * hash(var10 + 352));
                float var15 = 0.1F + 0.26F * hash(var10 + 521) + (1.0F - var19) * var14 * 0.62F;
                float var16 = 0.011F + 0.028F * hash(var10 + 117);
                float var17 = var19 * (0.42F + 0.58F * hash(var10 + 245));
                float var18 = (var8 ? 0.14F : -0.19F) * var14 * (0.71F + 0.26F * var11);
                streak(var0, var5, var12, var13, var15, -0.32F * var12, var18, -var14, var16 * 1.31F, 1575189, var17);
                streak(var0, var5, var12, var13, var15, -0.32F * var12, var18, -var14 * 0.97F, var16 * 0.81F, var10 % 3 == 0 ? 14031638 : 16774386, var17);
            }

            if (var3 < 7.0F) {
                Matrix4f var20 = new Matrix4f(var5).translate(0.0F, 0.78F, 0.19F + out(var3 / 6.0F) * 2.43F).rotateX((float) (Math.PI / 2));
                float var22 = 0.32F + 0.63F * out(var3 / 7.0F);

                for (int var24 = 0; var24 < 3; var24++) {
                    float var26 = (float) (Math.PI * 2) * (float)var24 / 3.0F + var3 * 0.21F;
                    ribbon(var0, var20, var26, var26 + 1.75F, var22, 0.097F, 0.63F, 1575189, 0.8F * var19, true);
                    ribbon(var0, var20, var26, var26 + 1.92F, var22, 0.058F, 0.64F, 16774386, 0.88F * var19, false);
                    ribbon(var0, var20, var26 + 0.41F, var26 + 1.56F, var22 + 0.094F, 0.026F, 0.78F, 14031638, var19, false);
                }
            }

            for (int var21 = 0; var21 < 16; var21++) {
                float var23 = (var3 - 4.3F - hash(var21 + 331) * 2.0F) / 3.9F;
                if (!(var23 < 0.0F) && !(var23 > 1.0F)) {
                    float var25 = hash(var21 + 781) - 0.5F;
                    float var27 = -out(var23) * (0.41F + 0.58F * hash(var21 + 44));
                    cinder(
                        var0,
                        var5,
                        var25 * (0.3F + 0.86F * var23),
                        0.061F + sin(var23 * (float) Math.PI) * 0.19F,
                        var27,
                        var25 * 0.33F,
                        0.19F * cos(var23 * (float) Math.PI),
                        -0.36F,
                        0.012F + 0.012F * hash(var21 + 26),
                        sin(var23 * (float) Math.PI)
                    );
                }
            }
        }
    }

    private static void flare(VertexConsumer var0, Matrix4f var1, float var2, float var3) {
        if (!(var2 < -0.75F) && !(var2 > 6.0F) && !(var3 <= 0.0F)) {
            float var4 = unit((var2 + 0.75F) / 0.88F) * unit((4.7F - var2) / 3.7F);

            for (int var5 = 0; var5 < 12; var5++) {
                float var6 = (float)var5 * (float) (Math.PI * 2) / 12.0F + 0.17F + var2 * 0.065F;
                float var7 = (var5 % 3 == 0 ? (var5 % 2 == 0 ? 1.29F : 0.85F) : 0.26F + hash(var5 + 811) * 0.36F) * var4;
                float var8 = cos(var6) * var7;
                float var9 = sin(var6) * var7;
                streak(var0, var1, 0.0F, 0.0F, 0.0F, -var8, -var9, 0.0F, 0.12F * var4, 14477044, var3 * 0.49F * var4);
                streak(var0, var1, 0.0F, 0.0F, 0.0F, -var8, -var9, 0.0F, 0.053F * var4, 14477044, var3 * var4);
                streak(var0, var1, 0.0F, 0.0F, 0.0F, -var8 * 0.87F, -var9 * 0.87F, 0.0F, 0.027F * var4, 16774386, var3 * var4);
            }

            for (int var12 = 0; var12 < 2; var12++) {
                float var13 = (var2 + 0.17F - (float)var12 * 0.77F) / 4.7F;
                if (!(var13 < 0.0F) && !(var13 >= 1.0F)) {
                    Matrix4f var14 = new Matrix4f(var1).rotateX((float) (Math.PI / 2));
                    float var15 = (0.13F + 0.95F * out(var13)) * (1.0F - (float)var12 * 0.23F);

                    for (int var16 = 0; var16 < 4; var16++) {
                        float var10 = (float)var16 * (float) Math.PI / 2.0F + var13 * (var12 == 0 ? 0.83F : -1.31F);
                        float var11 = var3 * (1.0F - var13);
                        ribbon(var0, var14, var10, var10 + 1.46F, var15 + 0.011F, 0.106F, 0.4F, 10830086, var11, true);
                        ribbon(var0, var14, var10, var10 + 1.56F, var15, 0.074F, 0.4F, 14477044, var11, false);
                        ribbon(var0, var14, var10 + 0.12F, var10 + 1.56F, var15, 0.039F, 0.4F, 16774386, var11, false);
                    }
                }
            }
        }
    }

    private static void parry(VertexConsumer var0, Matrix4f var1, float var2) {
        float var3 = var2 - 1.0F;
        Matrix4f var4 = new Matrix4f(var1).translate(0.05F, 1.26F, -0.69F);
        flare(var0, var4, var3, 1.0F);
        if (!(var3 < 0.0F) && !(var3 > 7.0F)) {
            for (int var5 = 0; var5 < 31; var5++) {
                float var6 = 2.39996F * (float)var5;
                float var7 = unit(var3 / (3.5F + hash(var5 + 712) * 3.5F));
                float var8 = 0.27F + 0.94F * hash(var5 + 216);
                float var9 = out(var7) * (cos(var6) * var8 + 0.57F);
                float var10 = out(var7) * sin(var6) * var8 - 0.38F * var7 * var7;
                float var11 = (hash(var5 + 151) - 0.81F) * out(var7);
                float var12 = unit((1.0F - var7) * 2.2F);
                streak(var0, var4, var9, var10, var11, var9 * 0.48F, (var10 - 0.48F * var7) * 0.48F, var11 * 0.48F, 0.029F, 16730676, var12);
                streak(var0, var4, var9, var10, var11, var9 * 0.35F, (var10 - 0.48F * var7) * 0.35F, var11 * 0.35F, 0.014F, 16645631, var12);
            }
        }
    }

    private static void counter(VertexConsumer var0, Matrix4f var1, float var2) {
        float var3 = var2 - 7.0F;
        if (!(var3 < -5.0F) && !(var3 > 9.0F)) {
            Matrix4f var4 = new Matrix4f(var1).translate(0.0F, 1.22F, -0.27F).rotateZ(0.11F);
            float var5 = out((var3 + 1.91F) / 5.53F);
            float var6 = unit((var3 - 0.64F) / 5.8F);
            float var7 = 1.74F - var6 * 3.47F;
            float var8 = 1.74F - var5 * 3.47F;
            float var9 = unit((6.5F - var3) / 3.35F);
            float var10 = 1.59F + 0.79F * var5;
            ribbon(var0, var4, var7 + 0.14F, var8, var10 + 0.06F, 0.39F, -0.81F, 1575189, var9, true);
            ribbon(var0, var4, var7, var8, var10, 0.29F, -0.81F, 10098704, var9, false);
            ribbon(var0, var4, var7, var8, var10, 0.18F, -0.77F, 14477044, var9, false);
            ribbon(var0, var4, var7, var8, var10, 0.44F, 0.83F, 1575189, var9, true);
            ribbon(var0, var4, var7, var8, var10, 0.31F, 0.82F, 15219232, var9, false);
            ribbon(var0, var4, var7, var8, var10, 0.19F, 0.81F, 14477044, var9, false);
            ribbon(var0, var4, var7, var8, var10, 0.096F, 0.73F, 16774386, var9, false);
            ribbon(var0, var4, var7 + 0.51F, var8, var10 + 0.22F, 0.061F, 0.9F, 14477044, var9, false);
            if (!(var3 < -0.95F) && !(var3 >= 8.0F)) {
                Matrix4f var11 = new Matrix4f(var4).translate(0.0F, 0.0F, -1.74F);

                for (int var12 = 0; var12 < 17; var12++) {
                    float var13 = unit((var3 + 0.92F - hash(var12 + 742) * 1.4F) / 6.3F);
                    float var14 = (hash(var12 + 238) - 0.5F) * 0.84F;
                    float var15 = (hash(var12 + 422) - 0.5F) * 0.98F;
                    float var16 = (0.54F - out(var13)) * (3.75F + 1.57F * hash(var12 + 576));
                    streak(
                        var0,
                        var11,
                        var16,
                        var14,
                        var15,
                        -2.45F,
                        0.02F,
                        0.14F,
                        0.022F,
                        var12 % 2 == 0 ? 14477044 : 16774386,
                        0.98F * sin(var13 * (float) Math.PI)
                    );
                }

                if (var3 >= 0.0F) {
                    spray(var0, var11, var3, 0.0F, 0.0F, 0.0F, 1.13F, 22, 414);
                    shock(var0, new Matrix4f(var1).translate(0.0F, 0.06F, -1.15F), var3, 7.0F, 2.25F);
                }
            }
        }
    }

    private static void smash(VertexConsumer var0, Matrix4f var1, float var2) {
        smashBase(var0, var1, var2);
        AnimeFX.smash(var0, var1, var2);
    }

    private static void smashBase(VertexConsumer var0, Matrix4f var1, float var2) {
        float var3 = var2 - 13.0F;
        if (!(var3 < -9.0F) && !(var3 >= 9.0F)) {
            for (int var4 = -1; var4 <= 1; var4 += 2) {
                Matrix4f var5 = new Matrix4f(var1).translate(0.26F * (float)var4, 1.12F, -0.18F).rotateZ((float) (Math.PI / 2) - 0.06F * (float)var4);
                float var6 = unit((var3 + 4.3F) / 4.3F);
                float var7 = unit((var3 + 1.36F) / 5.86F);
                float var8 = 1.52F - 2.18F * var6 * var6;
                float var9 = 1.52F - 2.18F * var7;
                float var10 = 1.61F + 0.31F * var6;
                float var11 = unit((5.0F - var3) / 4.0F);
                cut(var0, var5, var9, var8, var10, 0.33F, var11);
                ribbon(var0, var5, var9 + 0.07F, var8, var10, 0.24F, -0.79F, 14031638, var11, true);
                ribbon(var0, var5, var9, var8, var10, 0.13F, -0.73F, 16730676, var11, false);
                if (var3 < 0.0F) {
                    for (int var12 = 0; var12 < 16; var12++) {
                        float var13 = unit((var3 + 9.0F - hash(var12 + 142) * 4.0F) / 5.0F);
                        float var14 = (hash(var12 + 76) - 0.5F) * 1.12F;
                        float var15 = (hash(var12 + 11) - 0.5F) * 1.13F;
                        cinder(
                            var0,
                            var5,
                            1.44F + var14 * (1.0F - var13),
                            (float)var4 * 0.27F * (1.0F - var13),
                            var15 * (1.0F - var13),
                            -var14 * 0.39F,
                            (float)(-var4) * 0.18F,
                            -var15 * 0.41F,
                            0.022F,
                            sin(var13 * (float) Math.PI)
                        );
                    }
                }
            }

            if (!(var3 < 0.0F)) {
                Matrix4f var16 = new Matrix4f(var1).translate(0.0F, 0.067F, -1.64F);
                shock(var0, var16, var3, 8.9F, 3.14F);
                shock(var0, var16, var3 - 1.6F, 7.3F, 2.46F);
                eruption(var0, var16, var3, 0.18F, 1.75F);

                for (int var17 = 0; var17 < 21; var17++) {
                    float var18 = unit(var3 / (5.0F + hash(var17 + 715) * 4.0F));
                    float var19 = unit((1.0F - var18) * 2.0F);
                    float var20 = (var17 & 1) == 0 ? -1.0F : 1.0F;
                    float var21 = var20 * (0.26F + 1.45F * hash(var17 + 511));
                    float var22 = 0.65F - 1.43F * hash(var17 + 713);
                    float var23 = var21 * (0.24F + out(var18));
                    float var24 = var22 * out(var18);
                    float var25 = (0.42F + hash(var17 + 114) * 2.18F) * sin((float) Math.PI * (0.15F + 0.85F * var18));
                    float var26 = (0.014F + hash(var17 + 114) * 0.067F) * var19;
                    streak(var0, var16, var23, var25, var24, 0.74F * var23, var25, 0.74F * var24, var26 * 1.77F, 1575189, var19);
                    streak(var0, var16, var23, var25, var24, 0.74F * var23, var25, 0.74F * var24, var26, 15740952, var19);
                    streak(var0, var16, var23, var25, var24, 0.74F * var23, var25, 0.74F * var24, var26 * 0.49F, 16730676, var19);
                }
            }
        }
    }

    public static void draw(LivingEntity var0, PoseStack var1, MultiBufferSource var2, String var3, float var4, boolean var5, float var6) {
        if (var3 != null && !var3.isEmpty() && !(var4 < 0.0F) && (!(var4 > 56.0F) || var3.equals("guard") || var3.equals("sprint"))) {
            Matrix4f var7 = var1.last().pose();
            VertexConsumer var8 = var2.getBuffer(Effects.Brush.INK_PASS);
            if (var0 != null && CombatFX.apex(var0)) {
                var8 = CombatFX.blackSaws(var8);
            }

            switch (var3) {
                case "sprint":
                    if (var5) {
                        sprint(var8, var7, var4);
                    }
                    break;
                case "dodge_left":
                case "dodge_right":
                case "dodge_back":
                case "dodge_forward":
                    dodge(var8, var7, var3, var4);
                    break;
                case "parry":
                    parry(var8, var7, var4);
                    break;
                case "counter":
                    counter(var8, var7, var4);
                    break;
                case "smash":
                    smash(var8, var7, var4);
                    break;
                case "transform":
                    ignition(var8, var7, var4);
                    break;
                case "revert":
                    float var31 = var4 / 24.0F;
                    steam(var8, var7, var4 - 3.0F, 16.0F, 1);
                    steam(var8, var7, var4 - 3.0F, 16.0F, -1);

                    for (int var41 = 0; var41 < 2; var41++) {
                        float var53 = var31 * 5.0F + (float)var41 * (float) Math.PI;
                        ribbon(
                            var8,
                            new Matrix4f(var7).translate(0.0F, 1.63F - 1.46F * var31, 0.0F).rotateX(0.22F),
                            var53,
                            var53 + 2.9F,
                            0.52F - 0.28F * var31,
                            0.075F,
                            0.96F,
                            14031638,
                            1.0F - var31,
                            true
                        );
                    }

                    spray(var8, var7, var4 - 8.0F, 0.0F, 1.49F, 0.0F, 0.51F, 10, 81);
                    break;
                case "slash1":
                case "slash2":
                    int var30 = var3.equals("slash1") ? 1 : -1;
                    swing(var8, var7, var4 - 4.0F, var30 == 1 ? 0.49F : 0.68F, var30, 1.11F, 1.67F, 0.34F);
                    impact(var8, var7, var4 - 4.0F, 1.1F, -1.65F, 0.82F, 113 + var30);
                    break;
                case "slash3":
                    for (int var29 = -1; var29 <= 1; var29 += 2) {
                        swing(var8, var7, var4 - 7.0F, 0.98F * (float)var29, var29, 1.21F, 1.77F, 0.35F);
                    }

                    impact(var8, var7, var4 - 7.0F, 1.18F, -1.8F, 1.26F, 139);
                    break;
                case "slash4":
                    float var28 = var4 - 5.0F;
                    swing(var8, var7, var28, -1.28F, 1, 1.28F, 1.72F, 0.38F);
                    Matrix4f var40 = new Matrix4f(var7).translate(0.0F, 1.12F, -0.19F).rotateZ(-1.19F);
                    float var52 = unit(0.57F + var28 * 0.18F);
                    float var63 = unit((var28 - 0.6F) * 0.189F);
                    ribbon(var8, var40, 1.17F - var63 * 2.62F, 1.17F - var52 * 2.62F, 2.39F, 0.068F, 0.76F, 14031638, unit((6.0F - var28) / 3.0F), false);
                    if (var28 >= 0.0F && var28 < 7.0F) {
                        impact(var8, var7, var28, 1.32F, -1.86F, 1.13F, 496);

                        for (int var70 = 0; var70 < 20; var70++) {
                            float var76 = unit(var28 / (4.4F + hash(var70 + 30) * 2.6F));
                            float var81 = (hash(var70 + 7) - 0.5F) * 1.4F;
                            float var85 = 1.12F + out(var76) * (0.78F + 1.23F * hash(var70 + 99));
                            float var88 = -1.76F + 0.63F * (hash(var70 + 3) - 0.5F);
                            cinder(
                                var8,
                                var7,
                                var81 - 0.28F * var76,
                                var85,
                                var88,
                                -0.23F,
                                0.28F + 0.55F * hash(var70 + 40),
                                0.05F,
                                0.026F,
                                unit((1.0F - var76) * 2.0F)
                            );
                        }
                    }
                    break;
                case "slash5":
                    float var27 = var4 - 9.0F;
                    if (var4 < 10.0F) {
                        float var38 = unit((var4 - 0.68F) * 0.51F) * unit((10.0F - var4) * 0.27F);
                        Matrix4f var50 = new Matrix4f(var7)
                            .translate(0.0F, 0.85F + 0.18F * cos(var4 * 0.61F), 0.0F)
                            .rotateZ(0.23F * sin(var4 * 0.51F))
                            .rotateX(-0.17F);
                        float var61 = (float) (Math.PI * 2) * (8.0F - var4) / 8.0F;
                        cut(var8, var50, var61 + 3.54F * var38, var61, 0.91F + 0.72F * var38, 0.27F, var38);
                    }

                    for (int var39 = -1; var39 <= 1; var39 += 2) {
                        swing(var8, var7, var27 * 0.86F, 0.49F * (float)var39, -var39, 1.12F, 1.98F, 0.41F);
                        if (!(var27 < 0.0F) && !(var27 > 6.0F)) {
                            Matrix4f var51 = new Matrix4f(var7).translate(0.0F, 1.07F, -0.1F).rotateZ((float)(-var39) * 0.4F);
                            float var62 = out(var27 / 5.0F);
                            ribbon(
                                var8, var51, (float)(-var39) * 1.21F, (float)var39 * 1.33F, 2.07F + 0.61F * var62, 0.093F, 0.7F, 1575189, 1.0F - var62, false
                            );
                            ribbon(
                                var8, var51, (float)(-var39) * 1.21F, (float)var39 * 1.33F, 2.05F + 0.61F * var62, 0.054F, 0.7F, 16774386, 1.0F - var62, false
                            );
                        }
                    }

                    shock(var8, new Matrix4f(var7).translate(0.0F, 0.08F, -0.44F), var27, 8.4F, 3.32F);
                    impact(var8, var7, var27, 1.1F, -2.1F, 1.72F, 1197);
                    eruption(var8, new Matrix4f(var7).translate(0.0F, 0.0F, -1.78F), var27, 1.16F, 1.61F);
                    break;
                case "guard":
                    float var26 = var4 % 31.0F;
                    if (var26 >= 9.0F) {
                        return;
                    }

                    for (int var37 = -1; var37 <= 1; var37 += 2) {
                        float var49 = unit((var26 - (var37 == 1 ? 0.0F : 1.4F)) / 7.0F);
                        float var60 = (float)var37 * 0.59F;
                        float var69 = 0.73F;
                        cinder(
                            var8,
                            var7,
                            var60 * (var49 - 0.5F),
                            1.08F + var69 * var49,
                            -0.52F,
                            var60 * 0.29F,
                            var69 * 0.29F,
                            0.0F,
                            0.021F,
                            0.79F * sin(var49 * (float) Math.PI)
                        );
                    }
                    break;
                case "hurt":
                    spray(var8, var7, var4, 0.04F, 1.08F, -0.26F, 0.76F, 14, 918);

                    for (int var25 = 0; var25 < 7; var25++) {
                        float var36 = hash(var25 + 378) - 0.5F;
                        float var48 = 0.09F + 0.82F * out(var4 / 7.0F);
                        streak(var8, var7, var36, 0.64F + hash(var25 + 99), var48, var36 * 0.24F, 0.17F, 0.72F, 0.024F, 1575189, pulse(var4, 7.0F));
                    }
                    break;
                case "land":
                    Matrix4f var24 = new Matrix4f(var7).translate(0.0F, 0.07F, 0.0F);
                    shock(var8, var24, var4, 7.0F, 1.36F);
                    if (var5) {
                        eruption(var8, var24, var4 * 1.75F, 0.05F, 0.72F);
                    }
                    break;
                case "hook":
                    swing(var8, var7, var4 - 13.0F, 0.63F, -1, 1.14F, 1.71F, 0.33F);
                    impact(var8, var7, var4 - 13.0F, 1.13F, -1.54F, 0.83F, 179);
                    break;
                case "punch":
                    impact(var8, var7, var4 - 4.0F, 1.37F, -0.98F, 0.54F, 197);
                    break;
                case "dash":
                    float var23 = unit(var4 / 2.0F) * unit((14.0F - var4) / 4.0F);
                    Matrix4f var35 = new Matrix4f(var7).translate(0.0F, 1.0F, 0.0F);
                    exhaust(var8, var35, var4, var23, 233);

                    for (int var46 = -1; var46 <= 1; var46 += 2) {
                        float var57 = (float)var46 * 0.34F;
                        streak(var8, var35, var57, 0.21F, -1.51F, -var57 * 0.42F, 0.34F, -3.7F * var23, 0.056F, 15740952, var23);
                        streak(var8, var35, var57, 0.21F, -1.51F, -var57 * 0.42F, 0.34F, -2.6F * var23, 0.018F, 16774386, var23);
                    }

                    Matrix4f var47 = new Matrix4f(var7).translate(0.0F, 0.08F, 0.18F);

                    for (int var58 = -1; var58 <= 1; var58 += 2) {
                        for (int var66 = 0; var66 < 12; var66++) {
                            float var73 = (var4 * 0.096F + hash(var66 + 43)) % 1.0F;
                            float var79 = (float)var58 * (0.13F + var73 * (0.34F + hash(var66 + 718) * 0.72F));
                            cinder(
                                var8,
                                var47,
                                var79,
                                0.03F + 0.32F * sin(var73 * (float) Math.PI) * hash(var66 + 110),
                                var73 * 3.25F,
                                var79 * 0.24F,
                                0.22F * cos(var73 * (float) Math.PI),
                                0.72F,
                                0.024F,
                                var23 * sin(var73 * (float) Math.PI)
                            );
                        }

                        Matrix4f var67 = new Matrix4f(var7).translate(0.49F * (float)var58, 0.78F, 0.0F);

                        for (int var74 = 0; var74 < 5; var74++) {
                            float var80 = (float)var58 * (0.28F + 0.28F * hash(var74 + 80));
                            float var84 = hash(var74 + 43) - 0.47F;
                            float var87 = -1.66F + hash(var74 + 847);
                            streak(var8, var67, var80, var84, var87, -var80 * 0.28F, 0.21F, -3.27F * var23, 0.026F, 1575189, 0.85F * var23);
                            streak(var8, var67, var80, var84, var87, -var80 * 0.28F, 0.21F, -3.21F * var23, 0.013F, 16730676, var23);
                        }
                    }

                    for (int var59 = 0; var59 < 3; var59++) {
                        float var68 = var4 - (float)(3 * var59);
                        if (!(var68 < 0.0F) && !(var68 > 7.0F)) {
                            Matrix4f var75 = new Matrix4f(var35).translate(0.0F, 0.0F, var68 * 0.42F - 0.97F).rotateX((float) (Math.PI / 2));
                            shock(var8, var75, var68, 7.0F, 1.44F - (float)var59 * 0.16F);
                        }
                    }
                    break;
                case "cyclone":
                    float var22 = unit(var4 / 2.0F) * unit((24.0F - var4) / 3.0F);

                    for (int var33 = 0; var33 < 2; var33++) {
                        float var44 = (float) Math.PI * (float)var33 - (var4 - 4.0F) * (float) (Math.PI * 2) / 8.0F;
                        Matrix4f var55 = new Matrix4f(var7)
                            .translate(0.0F, 0.99F + 0.15F * sin(var4 * 0.66F + (float)var33 * (float) Math.PI), 0.0F)
                            .rotateZ(0.14F * cos(var4 * 0.52F))
                            .rotateX(0.11F);
                        cut(var8, var55, var44 + 2.97F * var22, var44, 1.75F + 0.41F * var22, 0.39F, var22);
                        spray(var8, var7, var4 - 4.0F - (float)(8 * var33), 0.0F, 1.12F, -1.85F, 0.88F, 18, 348 + var33);
                    }

                    for (int var34 = -1; var34 <= 1; var34 += 2) {
                        float var45 = (float)var34 * (float) Math.PI * 0.5F - (var4 - 4.0F) * (float) (Math.PI * 2) / 8.0F;
                        Matrix4f var56 = new Matrix4f(var7)
                            .translate(0.0F, 0.92F + 0.39F * (float)var34, 0.0F)
                            .rotateZ((float)var34 * 0.17F)
                            .rotateX(0.24F * cos(var4 * 0.49F) * (float)var34);
                        float var65 = 1.74F + 0.73F * var22 + 0.11F * (float)var34;
                        ribbon(var8, var56, var45 + 3.78F, var45, var65, 0.084F, 0.79F, 1575189, var22 * 0.92F, false);
                        ribbon(var8, var56, var45 + 3.45F, var45, var65, 0.053F, 0.72F, 15740952, var22, false);
                        ribbon(var8, var56, var45 + 3.12F, var45, var65, 0.026F, 0.79F, 16774386, var22, false);

                        for (int var72 = 0; var72 < 14; var72++) {
                            float var78 = (var4 * 0.084F + hash(var72 + 369)) % 1.0F;
                            float var83 = var45 + var78 * 3.5F;
                            float var86 = 1.94F + 0.78F * var78;
                            cinder(
                                var8,
                                var56,
                                var86 * sin(var83),
                                0.43F * var78,
                                -var86 * cos(var83),
                                -0.63F * cos(var83),
                                0.06F,
                                -0.63F * sin(var83),
                                0.024F,
                                var22 * sin(var78 * (float) Math.PI)
                            );
                        }
                    }

                    spray(var8, var7, var4 - 20.0F, 0.0F, 1.12F, -1.85F, 0.88F, 18, 357);
                    shock(var8, new Matrix4f(var7).translate(0.0F, 0.08F, 0.0F), var4 % 8.0F, 8.0F, 2.37F);
                    break;
                case "dive":
                    if (var4 < 16.0F && var4 > 6.0F) {
                        Matrix4f var20 = new Matrix4f(var7).translate(0.0F, 0.95F, 0.0F).rotateX((float) (-Math.PI / 2));
                        exhaust(var8, var20, var4, unit((var4 - 6.0F) * 0.34F) * unit((16.0F - var4) * 0.5F), 417);
                    }

                    float var21 = var4 - 15.0F;
                    if (var21 < 0.0F) {
                        return;
                    }

                    Matrix4f var32 = new Matrix4f(var7).translate(0.0F, 0.09F, -0.46F);
                    shock(var8, var32, var21, 8.0F, 3.51F);
                    shock(var8, var32, var21 - 1.3F, 6.7F, 2.24F);
                    spray(var8, var32, var21, 0.0F, 0.27F, 0.0F, 1.86F, 34, 509);
                    eruption(var8, var32, var21, 0.11F, 2.31F);

                    for (int var42 = 0; var42 < 16; var42++) {
                        float var14 = (float) (Math.PI * 2) * (float)var42 / 16.0F + 0.14F * hash(var42 + 76);
                        float var15 = (2.3F + 1.28F * hash(var42 + 43)) * out((var21 + 0.44F) / 6.0F);
                        float var16 = cos(var14) * var15;
                        float var17 = sin(var14) * var15;
                        float var18 = (0.084F + 0.52F * hash(var42 + 903)) * pulse(var21, 7.0F);
                        float var19 = unit((7.0F - var21) / 4.0F);
                        streak(var8, var32, var16, var18, var17, var16 * 0.71F, var18, var17 * 0.71F, 0.13F * var19, 1575189, var19);
                        streak(var8, var32, var16, var18, var17, var16 * 0.63F, var18, var17 * 0.63F, 0.086F * var19, 15740952, var19);
                        streak(var8, var32, var16, var18, var17, var16 * 0.52F, var18, var17 * 0.52F, 0.031F * var19, 16774386, var19);
                    }

                    for (int var43 = 0; var43 < 29; var43++) {
                        float var54 = (float) (Math.PI * 2) * (float)var43 / 29.0F;
                        float var64 = (0.24F + 0.94F * hash(var43 + 70)) * out((var21 + 1.0F) / 5.0F);
                        float var71 = (0.65F + 1.24F * hash(var43 + 45)) * pulse(var21, 7.0F);
                        float var77 = cos(var54) * var64;
                        float var82 = sin(var54) * var64;
                        streak(
                            var8,
                            var32,
                            var77,
                            var71,
                            var82,
                            var77 * 0.53F,
                            var71,
                            var82 * 0.53F,
                            0.07F,
                            var43 % 2 == 0 ? 16730676 : 14031638,
                            pulse(var21, 7.0F)
                        );
                    }
                    break;
                case "rip":
                    for (int var11 = 0; var11 < 7; var11++) {
                        float var12 = var4 - 3.0F - (float)(4 * var11);
                        int var13 = (var11 & 1) == 0 ? 1 : -1;
                        swing(var8, var7, var12 * 1.44F, 0.18F + hash(var11 + 752) * 0.61F, var13, 1.02F + 0.28F * hash(var11 + 751), 1.49F, 0.28F);
                        spray(var8, var7, var12, 0.09F * (float)var13, 1.14F, -1.44F, 0.91F, 17, 607 + var11);
                    }
            }
        }
    }

    private static float intensity() {
        return unit(((Double)Minecraft.getInstance().options.screenEffectScale().get()).floatValue());
    }

    public static void screen(GuiGraphics var0, String var1, float var2, int var3, int var4) {
        if (var1 != null && !(var2 < 0.0F) && !(var2 > 56.0F)) {
            float var5 = switch (var1) {
                case "transform" -> 0.42F * pulse(var2 - 15.0F, 6.0F)
                + 0.55F * pulse(var2 - 24.0F, 7.0F)
                + 0.83F * pulse(var2 - 30.0F, 8.0F)
                + 0.53F * pulse(var2 - 37.0F, 5.0F)
                + 0.56F * pulse(var2 - 41.0F, 5.0F)
                + 0.96F * pulse(var2 - 45.0F, 11.0F);
                case "slash1", "slash2" -> 0.53F * pulse(var2 - 4.0F, 5.0F);
                case "hook" -> 0.42F * pulse(var2 - 5.0F, 4.0F) + 0.56F * pulse(var2 - 13.0F, 4.0F);
                case "slash3" -> 0.78F * pulse(var2 - 7.0F, 7.0F);
                case "slash4" -> 0.78F * pulse(var2 - 5.0F, 7.0F);
                case "slash5" -> 0.25F * unit(var2 / 7.0F) * unit((9.0F - var2) / 3.0F) + pulse(var2 - 9.0F, 9.0F);
                case "dodge_left", "dodge_right", "dodge_forward", "dodge_back" -> 0.64F * unit(var2 / 2.0F) * unit((9.0F - var2) / 4.0F);
                case "parry" -> 0.36F * pulse(var2, 2.0F) + 0.74F * pulse(var2 - 1.0F, 6.0F);
                case "counter" -> 0.81F * pulse(var2 - 7.0F, 7.0F);
                case "smash" -> 0.22F * unit((var2 - 7.0F) / 6.0F) * unit((13.0F - var2) / 2.0F) + pulse(var2 - 13.0F, 9.0F);
                case "hurt" -> 0.69F * pulse(var2, 7.0F);
                case "land" -> 0.27F * pulse(var2, 5.0F);
                case "dash" -> 0.81F * unit(var2 * 0.5F) * unit((14.0F - var2) / 4.0F);
                case "cyclone" -> 0.44F * unit(var2 * 0.5F) * unit((24.0F - var2) / 3.0F);
                case "dive" -> (var2 > 8.0F && var2 < 15.0F ? 0.36F : 0.0F) + pulse(var2 - 15.0F, 8.0F);
                case "rip" -> 0.53F * unit(var2 * 0.5F) * unit((30.0F - var2) / 3.0F);
                default -> 0.0F;
            };
            if (!(var5 < 0.015F)) {
                var5 *= intensity();

                float var6 = switch (var1) {
                    case "cyclone" -> 0.74F;
                    case "slash5" -> var2 < 9.0F ? 0.92F : 0.16F;
                    case "dive" -> var2 < 15.0F ? -0.07F : 0.0F;
                    default -> 0.0F;
                };
                VertexConsumer var37 = var0.bufferSource().getBuffer(Effects.Brush.INK_PASS);
                Matrix4f var38 = new Matrix4f(var0.pose().last().pose()).translate((float)var3 * 0.5F, (float)var4 * 0.5F, 0.0F);
                int var9 = var1.hashCode();
                float var10 = (float)var3 * 0.5F;
                float var11 = (float)var4 * 0.5F;
                boolean var12 = var1.equals("parry") || var1.equals("counter");
                int var13 = var1.equals("hurt") ? 9831176 : (var12 ? 10701568 : 1575189);
                float var14 = var1.equals("dodge_left") ? -1.0F : (var1.equals("dodge_right") ? 1.0F : 0.0F);

                for (int var15 = -1; var15 <= 1; var15 += 2) {
                    float var16 = (float)var15 * var10;
                    float var17 = (float)var15 * var11;
                    point(var37, var38, var16, var11, 0.0F, var13, 0.31F * var5);
                    point(var37, var38, var16, -var11, 0.0F, var13, 0.31F * var5);
                    point(var37, var38, var16 * 0.71F, -var11, 0.0F, var13, 0.0F);
                    point(var37, var38, var16 * 0.71F, var11, 0.0F, var13, 0.0F);
                    point(var37, var38, var10, var17, 0.0F, var13, 0.32F * var5);
                    point(var37, var38, -var10, var17, 0.0F, var13, 0.32F * var5);
                    point(var37, var38, -var10, var17 * 0.69F, 0.0F, var13, 0.0F);
                    point(var37, var38, var10, var17 * 0.69F, 0.0F, var13, 0.0F);
                }

                for (int var39 = 0; var39 < 112; var39++) {
                    int var41 = var9 + var39 * 13;
                    float var43 = (float) (Math.PI * 2) * ((float)var39 + 0.79F * hash(var41 + 1)) / 112.0F + var6 * var2 * 0.031F;
                    float var18 = cos(var43);
                    float var19 = sin(var43);
                    float var20 = 0.5F / Math.max(Math.abs(var18) / (float)var3, Math.abs(var19) / (float)var4);
                    float var21 = (hash(var41 + 2) + var2 * (0.11F + hash(var41 + 3) * 0.043F)) % 1.0F;
                    float var22 = var20 * (1.0F - (0.19F + 0.28F * hash(var41 + 4)) * (1.0F - 0.82F * var21) * (0.61F + 0.39F * var5));
                    float var23 = (float)var4 * (0.0017F + 0.0063F * hash(var41 + 5)) * (var39 % 11 == 0 ? 1.72F : 1.0F);
                    float var24 = var6 * (var20 - var22) * 0.91F;
                    float var25 = -var19 * var24 + var14 * (float)var3 * 0.21F * var5;
                    float var26 = var18 * var24;
                    if (var1.equals("smash")) {
                        var26 -= 0.16F * (float)var4 * var5;
                    }

                    if (var1.equals("slash4") || var1.equals("dive")) {
                        var26 += 0.07F * (float)var4 * var5;
                    }

                    int var27 = var12 ? (var39 % 3 == 0 ? 16774386 : 14477044) : (var39 % 5 == 0 ? 15740952 : (var39 % 3 == 0 ? 16774386 : 1575189));
                    float var28 = var5 * (1.0F - 0.77F * var21) * 0.78F;
                    float var29 = var20 * var18;
                    float var30 = var20 * var19;
                    point(var37, var38, var22 * var18 + var25, var22 * var19 + var26, 0.0F, var27, 0.06F * var5);
                    point(var37, var38, var29 - var19 * var23, var30 + var18 * var23, 0.0F, var27, var28);
                    point(var37, var38, var29 * 1.08F, var30 * 1.08F, 0.0F, var27, var28);
                    point(var37, var38, var29 + var19 * var23, var30 - var18 * var23, 0.0F, var27, var28);
                    if (var39 % 3 == 0) {
                        float var31 = (float)var4 * (0.005F + 0.012F * hash(var41 + 6));
                        float var32 = var22 * var18 + var25 - var19 * var31;
                        float var33 = var22 * var19 + var26 + var18 * var31;
                        float var34 = var29 - var19 * var31;
                        float var35 = var30 + var18 * var31;
                        point(var37, var38, var32, var33, 0.0F, 16774386, 0.0F);
                        point(var37, var38, var34, var35, 0.0F, 16730676, var28 * 0.8F);
                        point(var37, var38, var34 * 1.04F, var35 * 1.04F, 0.0F, 16774386, var28);
                        point(var37, var38, var34 - var19 * var23 * 0.44F, var35 + var18 * var23 * 0.44F, 0.0F, 16774386, var28 * 0.98F);
                    }
                }

                if (var12) {
                    float var40 = var2 - (float)(var1.equals("parry") ? 1 : 7);
                    if (var40 >= -0.5F && var40 < 4.0F) {
                        float var42 = unit((var40 + 0.5F) * 1.31F) * unit((4.0F - var40) / 3.22F) * intensity();

                        for (int var44 = -1; var44 <= 1; var44 += 2) {
                            float var45 = (float)var44 * var10 * (0.24F + 0.75F * var42);
                            streak(var37, var38, 0.0F, 0.0F, 0.0F, var45, var45 * 0.042F, 0.0F, (float)var4 * 0.008F, 14477044, 0.81F * var42);
                            streak(var37, var38, 0.0F, 0.0F, 0.0F, var45, var45 * 0.042F, 0.0F, (float)var4 * 0.0028F, 16774386, 0.95F * var42);
                        }
                    }
                }

                var0.flush();
            }
        }
    }

    private static void lensCut(VertexConsumer var0, Matrix4f var1, float var2, float var3, int var4, float var5) {
        if (!(var2 < -2.0F) && !(var2 > 3.5F)) {
            float var6 = unit(0.5F + var2 * 0.25F);
            float var7 = unit((var2 + 0.1F) * 0.28F);
            Matrix4f var8 = new Matrix4f(var1).rotateZ(-var3).translate(0.0F, -1.32F, 0.0F).rotateX((float) (Math.PI / 2));
            cut(
                var0,
                var8,
                (1.0F - 2.0F * var7) * (float)var4,
                (1.0F - 2.0F * var6) * (float)var4,
                1.46F + 0.09F * var6,
                0.088F,
                intensity() * var5 * unit((3.5F - var2) * 0.38F)
            );
            if (!(var2 < 0.0F) && !(var2 >= 3.4F)) {
                float var9 = var2 / 3.4F;
                float var10 = var5 * (1.0F - var9) * intensity();
                Matrix4f var11 = new Matrix4f(var1).rotateZ(-var3);

                for (int var12 = 0; var12 < 16; var12++) {
                    float var13 = (float)(-var4) * (0.08F + 0.67F * hash(var12 + 88));
                    float var14 = 0.36F * (hash(var12 + 81) - 0.5F);
                    float var15 = 0.23F + out(var9);
                    cinder(
                        var0,
                        var11,
                        var13 * var15,
                        0.15F + var14 * var15 + 0.06F * var9 * var9,
                        0.0F,
                        var13 * 0.34F,
                        var14 * 0.34F,
                        0.0F,
                        0.0046F * hash(var12 + 100) + 0.002F,
                        var10
                    );
                }
            }
        }
    }

    public static void screenSlash(GuiGraphics var0, String var1, float var2, int var3, int var4) {
        if (var1 != null
            && !(var2 < 0.0F)
            && !(var2 >= 56.0F)
            && (
                var1.startsWith("slash")
                    || var1.equals("parry")
                    || var1.equals("counter")
                    || var1.equals("smash")
                    || var1.equals("transform")
                    || var1.equals("dive")
                    || var1.equals("dash")
                    || var1.equals("rip")
                    || var1.equals("cyclone")
                    || var1.equals("hook")
            )) {
            VertexConsumer var5 = var0.bufferSource().getBuffer(Effects.Brush.INK_PASS);
            Matrix4f var6 = new Matrix4f(var0.pose().last().pose())
                .translate((float)var3 * 0.5F, (float)var4 * 0.5F, 0.0F)
                .scale((float)var4, (float)var4, 1.0F);
            switch (var1) {
                case "transform":
                    for (int var25 = -1; var25 <= 1; var25 += 2) {
                        float var28 = var2 - (float)(var25 > 0 ? 37 : 41);
                        if (!(var28 < 0.0F) && !(var28 > 6.0F)) {
                            Matrix4f var30 = new Matrix4f(var6).translate(0.38F * (float)var25, 0.32F, 0.0F);
                            lensCut(var5, var30, var28 - 1.4F, (float)(-var25) * 1.22F, var25, 0.72F);
                        }
                    }
                    break;
                case "parry":
                    Matrix4f var24 = new Matrix4f(var6).translate(0.07F, 0.08F, 0.0F).scale(0.31F, 0.31F, 1.0F);
                    flare(var5, var24, var2 - 1.0F, 0.86F * intensity());
                    break;
                case "counter":
                    float var23 = var2 - 7.0F;
                    float var27 = unit((var23 + 2.1F) / 3.9F);
                    float var29 = unit((var23 + 0.14F) / 4.42F);
                    float var31 = unit((4.3F - var23) / 2.44F) * intensity();
                    Matrix4f var32 = new Matrix4f(var6).translate(0.0F, -1.29F, 0.0F).rotateZ(-0.09F).rotateX((float) (Math.PI / 2));
                    float var33 = 0.98F - var29 * 1.96F;
                    float var34 = 0.98F - var27 * 1.96F;
                    ribbon(var5, var32, var33, var34, 1.44F, 0.105F, 0.68F, 1575189, var31, true);
                    ribbon(var5, var32, var33, var34, 1.44F, 0.078F, 0.68F, 14477044, var31, false);
                    ribbon(var5, var32, var33, var34, 1.44F, 0.033F, 0.68F, 16774386, var31, false);
                    ribbon(var5, var32, var33 + 0.12F, var34, 1.51F, 0.016F, 0.68F, 16645631, var31, false);
                    break;
                case "smash":
                    for (int var22 = -1; var22 <= 1; var22 += 2) {
                        Matrix4f var26 = new Matrix4f(var6).translate(0.32F * (float)var22, 0.11F, 0.0F);
                        lensCut(var5, var26, (var2 - 12.2F) * 1.13F, (float)var22 * 1.49F, var22, 0.82F);
                    }
                    break;
                case "dive":
                case "dash":
                    boolean var21 = var1.equals("dive");
                    float var10 = (var21 ? unit((var2 - 7.0F) / 3.0F) * unit((16.0F - var2) / 2.0F) : unit(var2 / 2.0F) * unit((14.0F - var2) / 4.0F))
                        * intensity();
                    float var11 = (float)var3 / (float)var4;

                    for (int var12 = -1; var12 <= 1; var12 += 2) {
                        for (int var13 = 0; var13 < 13; var13++) {
                            float var14 = (var2 * (0.095F + 0.071F * hash(var13 + 90)) + hash(var13 + 81)) % 1.0F;
                            float var15 = (float)var12 * var11 * (0.22F + 0.13F * hash(var13 + 77));
                            float var16 = hash(var13 + 192) - 0.45F;
                            float var17 = 0.65F + var14 * 1.1F;
                            float var18 = var15 * (var21 ? 1.0F : var17);
                            float var19 = var21 ? 0.63F - var14 * 1.19F : var16 * var17;
                            cinder(
                                var5,
                                var6,
                                var18,
                                var19,
                                0.0F,
                                var21 ? 0.024F : var15 * 0.6F,
                                var21 ? -0.37F : var16 * 0.67F,
                                0.0F,
                                0.0036F + 0.003F * hash(var13 + 77),
                                0.83F * var10 * sin(var14 * (float) Math.PI)
                            );
                        }
                    }
                    break;
                case "slash4":
                    lensCut(var5, var6, var2 - 5.0F, -1.28F, 1, 0.82F);
                    break;
                case "slash5":
                    lensCut(var5, var6, var2 - 9.0F, 0.49F, -1, 0.87F);
                    lensCut(var5, var6, var2 - 9.0F, -0.49F, 1, 0.87F);
                    break;
                case "hook":
                    lensCut(var5, var6, var2 - 13.0F, 0.63F, -1, 0.75F);
                    break;
                case "slash1":
                    lensCut(var5, var6, var2 - 4.0F, 0.54F, 1, 0.81F);
                    break;
                case "slash2":
                    lensCut(var5, var6, var2 - 4.0F, 0.71F, -1, 0.81F);
                    break;
                case "slash3":
                    lensCut(var5, var6, var2 - 7.0F, 1.03F, 1, 0.88F);
                    lensCut(var5, var6, var2 - 7.0F, -1.03F, -1, 0.88F);
                    break;
                case "rip":
                    for (int var20 = 0; var20 < 7; var20++) {
                        lensCut(var5, var6, (var2 - 3.0F - (float)(var20 * 4)) * 1.44F, 0.18F + hash(var20 + 752) * 0.61F, (var20 & 1) == 0 ? 1 : -1, 0.62F);
                    }
                    break;
                case "cyclone":
                    for (int var9 = 0; var9 < 3; var9++) {
                        lensCut(var5, var6, var2 - 4.0F - (float)(var9 * 8), 0.16F * cos((float)var9 * (float) Math.PI), 1, 0.78F);
                    }
            }

            var0.flush();
        }
    }

    private static void linkPoint(VertexConsumer var0, Matrix4f var1, int var2, int var3, int var4) {
        point(var0, var1, LINK_X[var2] * (0.052F + 0.016F * BEVEL[var3]), LINK_Y[var2] * (0.109F + 0.015F * BEVEL[var3]), 0.016F * THICK[var3], var4, 1.0F);
    }

    public static void chain(PoseStack var0, MultiBufferSource var1, Vec3 var2, float var3) {
        if (var2 != null && !(var3 <= 1.0F) && !(var3 >= 15.0F)) {
            float var4 = unit((var3 - 11.0F) / 4.0F);
            float var5 = out((var3 - 1.0F) / 3.0F) * (1.0F - var4 * var4);
            float var6 = (float)(var2.x + 0.29) * var5;
            float var7 = (float)(var2.y - 1.28) * var5;
            float var8 = (float)(var2.z + 0.52) * var5;
            float var9 = (float)Math.sqrt((double)(var6 * var6 + var7 * var7 + var8 * var8));
            if (Float.isFinite(var9) && !(var9 < 0.05F) && !(var9 > 32.0F)) {
                Matrix4f var10 = new Matrix4f(var0.last().pose()).translate(-0.29F, 1.28F, -0.52F);
                VertexConsumer var11 = var1.getBuffer(Effects.Brush.INK_PASS);
                float var12 = Math.min(0.36F, var9 * (0.017F + 0.069F * (1.0F - var5)));
                float var13 = Math.min(0.13F, 0.044F * var9) * (1.0F - 0.71F * pulse(var3 - 4.0F, 6.0F));
                int var14 = Math.min(176, Math.max(1, Math.round(var9 / 0.165F)));
                Matrix4f var15 = new Matrix4f();
                Quaternionf var16 = new Quaternionf();

                for (int var17 = 0; var17 < var14; var17++) {
                    float var18 = ((float)var17 + 0.5F) / (float)var14;
                    float var19 = 4.0F * var18 * (1.0F - var18);
                    float var20 = 4.0F - 8.0F * var18;
                    float var21 = 8.0F * var18 - var3 * 1.15F;
                    float var22 = var6 * var18 + var13 * sin(var21) * var19;
                    float var23 = var7 * var18 - var12 * var19;
                    float var24 = var8 * var18;
                    float var25 = var6 + var13 * (sin(var21) * var20 + 8.0F * cos(var21) * var19);
                    float var26 = var7 - var12 * var20;
                    var16.rotationTo(0.0F, 1.0F, 0.0F, var25, var26, var8);
                    var15.set(var10)
                        .translate(var22, var23, var24)
                        .rotate(var16)
                        .rotateY((float)(var17 & 1) * (float) Math.PI * 0.5F + 0.6F + 0.36F * sin(var3 * 0.72F + var18 * 5.0F));
                    boolean var27 = Math.abs(var18 - (var3 - 2.0F) / 4.0F) < 0.11F || Math.abs(var18 - (13.0F - var3) / 3.0F) < 0.11F;

                    for (int var28 = 0; var28 < 4; var28++) {
                        for (int var29 = 0; var29 < 10; var29++) {
                            int var30 = var28 != 0 || var29 != 0 && var29 != 8
                                ? (var27 && var28 == 0 ? 16730676 : (var27 && var28 == 1 ? 15740952 : (var28 == 3 && var29 > 5 ? 14031638 : STEEL[var28])))
                                : 16774386;
                            linkPoint(var11, var15, var29, var28, var30);
                            linkPoint(var11, var15, var29 + 1, var28, var30);
                            linkPoint(var11, var15, var29 + 1, var28 + 1, var30);
                            linkPoint(var11, var15, var29, var28 + 1, var30);
                        }
                    }
                }

                spray(var11, var10, var3 - 4.0F, var6, var7, var8, 0.87F, 22, 917);
                if (var3 < 5.0F) {
                    streak(var11, var10, var6, var7, var8, var6 * 0.53F, var7 * 0.53F, var8 * 0.53F, 0.027F, 16730676, 0.87F);
                }
            }
        }
    }

    private abstract static class Brush extends RenderType {
        static final RenderType INK_PASS = create(
            "denji_ink",
            DefaultVertexFormat.POSITION_COLOR,
            Mode.QUADS,
            131072,
            false,
            false,
            CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setCullState(NO_CULL).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).createCompositeState(false)
        );

        private Brush() {
            super("denji_ink", DefaultVertexFormat.POSITION_COLOR, Mode.QUADS, 131072, false, false, () -> {
            }, () -> {
            });
        }
    }
}
