package dev.rev.denji;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

final class AnimeFX {
    private static final int BLACK = 591632;
    private static final int WHITE = 16776953;
    private static final IchigoFX.Ink ENGINE = new IchigoFX.Ink(1575189, 8390422, 15740952, 16774386, 16730676);
    private static final IchigoFX.Ink ABYSS = new IchigoFX.Ink(3278103, 591633, 7471130, 16768216, 16717627);
    private static final IchigoFX.Ink RED = new IchigoFX.Ink(2884117, 9437217, 16716599, 16775911, 16721223);
    private static final IchigoFX.Ink NIGHT = new IchigoFX.Ink(526097, 1051935, 2234685, 16776953, 11311359);

    private AnimeFX() {
    }

    private static float fract(float var0) {
        return var0 - (float)Math.floor((double)var0);
    }

    private static void ray(
        VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, IchigoFX.Ink var9, float var10
    ) {
        if (!(var10 < 0.01F) && !(var8 <= 0.0F)) {
            IchigoFX.line(var0, var1, var2, var3, var4, var5, var6, var7, var8 * 4.8F, var9.glow(), var9.glow(), var10 * 0.095F);
            IchigoFX.line(var0, var1, var2, var3, var4, var5, var6, var7, var8 * 1.76F, var9.body(), var9.glow(), var10);
            IchigoFX.line(var0, var1, var2, var3, var4, var5, var6, var7, var8 * 0.84F, var9.glow(), var9.edge(), var10);
            IchigoFX.line(var0, var1, var2, var3, var4, var5, var6, var7, var8 * 0.32F, var9.edge(), 16776953, var10);
        }
    }

    static void teeth(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6) {
        if (!(var5 < 0.13F) && !(var6 < 0.018F)) {
            serrate(var0, var1, var2, var3, var4, var5, var6, ENGINE);
        }
    }

    private static void serrate(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, IchigoFX.Ink var7) {
        float var8 = var3 - var2;
        float var9 = Math.abs(var8) * var4;
        if (!(var9 < 0.2F)) {
            float var10 = 0.226F / var9;
            float var11 = Math.signum(var8);
            float var12 = fract((var3 * 0.72F + var2 * 0.28F) * var4 * var11 * 2.37F);

            for (float var13 = 1.0F - var10 * (var12 + 0.5F); var13 > 0.0F; var13 -= var10) {
                float var14 = var2 + var8 * var13;
                float var15 = IchigoFX.sin(var14);
                float var16 = -IchigoFX.cos(var14);
                float var17 = -var16 * var11;
                float var18 = var15 * var11;
                float var19 = IchigoFX.sat(Math.min(var13 * 4.0F, (1.0F - var13) * 8.0F));
                float var20 = var5 * var19 * (0.45F + 0.16F * IchigoFX.sin(var14 * 11.0F));
                float var21 = var4 + 0.016F * var19;
                float var22 = -var20 * 0.38F;
                float var23 = var17 * 0.105F * var19;
                float var24 = var18 * 0.105F * var19;
                float var25 = var6 * var19;

                for (int var26 = 0; var26 < 3; var26++) {
                    float var27 = var26 == 0 ? 1.0F : (var26 == 1 ? 0.76F : 0.38F);
                    int var28 = var26 == 0 ? 591632 : (var26 == 1 ? var7.flame() : var7.glow());
                    float var29 = var21 + var20 * var27;
                    IchigoFX.pt(var0, var1, var15 * var21 - var23 * var27, 0.0F, var16 * var21 - var24 * var27, var28, var25);
                    IchigoFX.pt(
                        var0, var1, var15 * var29 + var23 * (1.2F - var27 * 0.9F), var22 * var27, var16 * var29 + var24 * (1.2F - var27 * 0.9F), var28, var25
                    );
                    IchigoFX.pt(var0, var1, var15 * var29 + var23 * 1.2F, var22 * var27, var16 * var29 + var24 * 1.2F, var7.edge(), var25);
                    IchigoFX.pt(var0, var1, var15 * var21 + var23 * 0.58F, 0.013F * var19, var16 * var21 + var24 * 0.58F, var28, var25);
                }
            }

            for (int var30 = 0; var30 < 13; var30++) {
                float var31 = fract(IchigoFX.hash(var30 + 12) + 0.24F * var11 * var3 + 0.13F * var11 * var2);
                float var32 = var3 - var8 * (0.07F + 0.76F * IchigoFX.hash(47 + var30));
                float var33 = IchigoFX.sin(var32);
                float var34 = -IchigoFX.cos(var32);
                float var35 = (0.32F + 0.74F * IchigoFX.hash(var30 + 212)) * var31;
                float var36 = var4 + var5 * 0.32F + 0.62F * var31;
                float var37 = -var34 * var11 * var35;
                float var38 = var33 * var11 * var35;
                float var39 = var31 * (0.86F * IchigoFX.hash(var30 + 9) - 0.43F);
                ray(
                    var0,
                    var1,
                    var33 * var36 + var37,
                    var39,
                    var34 * var36 + var38,
                    var37 * 0.65F + var33 * 0.13F,
                    var39 * 0.5F,
                    var38 * 0.65F + var34 * 0.13F,
                    0.018F,
                    var7,
                    var6 * IchigoFX.sin((float) Math.PI * var31) * IchigoFX.sat(var9 * 0.5F)
                );
            }
        }
    }

    static void edge(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6, float var7) {
        float var8 = var4 - var3;
        if (!(var6 < 0.12F) && !(Math.abs(var8) < 0.09F) && !(var7 < 0.02F)) {
            if (var2.glow() != 16726558 && var2.glow() != 16719145) {
                for (int var9 = 0; var9 < 2; var9++) {
                    Matrix4f var10 = new Matrix4f(var1).rotateX((var9 == 0 ? -0.106F : 0.14F) * IchigoFX.sin(var8 * 0.72F));
                    float var11 = var3 - var8 * (0.09F + (float)var9 * 0.11F);
                    float var12 = var4 - var8 * (0.06F + (float)var9 * 0.15F);
                    float var13 = var5 + var6 * (0.69F + 0.38F * (float)var9);
                    IchigoFX.arc(var0, var10, var11, var12, var13, 0.16F * var6, 0.86F, 591632, var7 * 0.97F, true);
                    IchigoFX.arc(var0, var10, var11 + 0.08F * var8, var12, var13, 0.062F * var6, 0.81F, var2.glow(), var7, false);
                    IchigoFX.arc(var0, var10, var11 + 0.24F * var8, var12, var13, 0.026F * var6, 0.84F, 16776953, var7, false);
                }

                for (int var17 = 0; var17 < 14; var17++) {
                    float var18 = IchigoFX.hash(var17 + 62) * 0.8F + 0.09F;
                    float var19 = var3 + var8 * var18;
                    float var20 = IchigoFX.sin(var19);
                    float var21 = -IchigoFX.cos(var19);
                    float var14 = Math.signum(var8) * (0.27F + 0.65F * IchigoFX.hash(var17 + 98)) * IchigoFX.sat(Math.abs(var8));
                    float var15 = var5 + var6 * (0.6F + IchigoFX.hash(var17 + 22));
                    float var16 = var6 * (IchigoFX.hash(var17 + 87) - 0.5F);
                    IchigoFX.line(
                        var0,
                        var1,
                        var20 * var15,
                        var16,
                        var21 * var15,
                        -var21 * var14 - 0.13F * var20,
                        var16 * 0.37F,
                        var20 * var14 - 0.13F * var21,
                        0.044F,
                        591632,
                        var17 % 3 == 0 ? var2.edge() : var2.body(),
                        var7 * IchigoFX.sin(var18 * (float) Math.PI)
                    );
                }
            } else {
                serrate(var0, var1, var3, var4, var5, var6, var7, var2.glow() == 16726558 ? ENGINE : ABYSS);
            }
        }
    }

    private static void bolt(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6, float var7, int var8) {
        if (!(var7 < 0.015F) && !(var3 < 0.05F)) {
            int var9 = (int)Math.floor((double)(var6 * 0.53F));
            float var10 = fract(var6 * 0.53F);
            var10 = var10 * var10 * (3.0F - 2.0F * var10);
            float var11 = 0.0F;
            float var12 = 0.0F;
            float var13 = 0.0F;

            for (int var14 = 1; var14 <= 13; var14++) {
                float var15 = (float)var14 / 13.0F;
                float var16 = IchigoFX.sin(var15 * (float) Math.PI);
                float var17 = var3 * var15;
                int var18 = var8 + 37 * var14 + var9 * 509;
                float var19 = var16 * (var4 + var3 * (IchigoFX.hash(var18) * (1.0F - var10) + IchigoFX.hash(var18 + 509) * var10 - 0.5F) * 0.184F);
                float var20 = var5 * (1.0F - var15) * (0.38F + IchigoFX.hash(var14 + var8) * 1.11F);

                for (int var21 = 0; var21 < 4; var21++) {
                    int var22 = var21 == 0 ? var2.glow() : (var21 == 1 ? 591632 : (var21 == 2 ? var2.glow() : 16776953));
                    float var23 = var21 == 0 ? 5.9F : (var21 == 1 ? 2.11F : (var21 == 2 ? 1.37F : 0.57F));
                    float var24 = var21 == 0 ? var7 * 0.14F : var7;
                    IchigoFX.pt(var0, var1, var11, var12 - var13 * var23, 0.0F, var22, var24);
                    IchigoFX.pt(var0, var1, var11, var12 + var13 * var23, 0.0F, var22, var24);
                    IchigoFX.pt(var0, var1, var17, var19 + var20 * var23, 0.0F, var22, var24);
                    IchigoFX.pt(var0, var1, var17, var19 - var20 * var23, 0.0F, var22, var24);
                }

                if (var14 == 4 || var14 == 8) {
                    float var26 = 0.17F * var3;
                    float var27 = (float)(var14 == 4 ? -1 : 1) * var26 * 0.81F;
                    ray(var0, var1, var17 + var26, var19 + var27, 0.0F, var26, var27, 0.0F, var20 * 0.68F, var2, var7);
                }

                var11 = var17;
                var12 = var19;
                var13 = var20;
            }
        }
    }

    static void moon(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6) {
        if (!(var4 < 0.1F) && !(var6 < 0.01F)) {
            float var7 = Math.min(var4 * 0.76F, var5 * 0.93F);
            float var8 = Math.min(var4 * 0.64F, var5 * 1.58F);

            for (int var9 = 0; var9 < 33; var9++) {
                float var10 = ((float)var9 + 0.5F) / 33.0F * 2.0F - 1.0F;
                float var11 = 1.0F - var10 * var10;
                float var12 = fract(var3 * 0.17F + IchigoFX.hash(var9 + 916));
                float var13 = var5 * var10;
                float var14 = (0.18F - 0.59F * var10 * var10) * var5;
                float var15 = var7 * var10 * var10;
                float var16 = var8 * var11 * (0.38F + 0.84F * IchigoFX.hash(102 + var9));
                float var17 = 0.17F * var5 * var10;
                float var18 = -var11 * var5 * (0.17F + 0.33F * IchigoFX.hash(var9 + 87));
                float var19 = var5 * (0.008F + 0.031F * IchigoFX.hash(var9 + 33)) * var11;
                float var20 = Math.min(var4 * 0.97F, var15 + var16 * (0.63F + 0.47F * var12));
                float var21 = var6 * IchigoFX.sat(var11 * 5.0F) * IchigoFX.sin((float) Math.PI * var12);
                IchigoFX.line(
                    var0, var1, var13 + var17 * var12, var14 + var18 * var12, var20, var17, var18, var20 - var15, var19 * 2.1F, var2.body(), 591632, var21
                );
                IchigoFX.line(
                    var0,
                    var1,
                    var13 + var17 * var12,
                    var14 + var18 * var12,
                    var20,
                    var17,
                    var18,
                    var20 - var15,
                    var19 * 0.43F,
                    var2.glow(),
                    var2.edge(),
                    var21
                );
            }

            for (int var23 = 0; var23 < 4; var23++) {
                float var25 = 0.0F;
                float var27 = 0.0F;
                float var28 = 0.0F;
                float var29 = 0.0F;

                for (int var30 = 0; var30 <= 42; var30++) {
                    float var31 = (float)var30 / 21.0F - 1.0F;
                    float var32 = 1.0F - var31 * var31;
                    float var33 = var5 * var31;
                    float var34 = var5 * (0.18F - 0.59F * var31 * var31 + var32 * (0.062F + 0.016F * IchigoFX.sin(8.0F * var31 + var3 * 1.4F)));
                    float var35 = var7 * var31 * var31;
                    float var36 = var5 * var32 * (var23 == 0 ? 0.118F : (var23 == 1 ? 0.042F : (var23 == 2 ? 0.026F : 0.011F)));
                    int var37 = var23 == 1 ? 591632 : (var23 == 3 ? 16776953 : var2.glow());
                    float var22 = var23 == 0 ? 0.23F * var6 : var6;
                    if (var30 > 0) {
                        IchigoFX.pt(var0, var1, var25, var27 + var29, var28, var37, var22);
                        IchigoFX.pt(var0, var1, var25, var27 - var29, var28 + var29 * 1.3F, var37, var22);
                        IchigoFX.pt(var0, var1, var33, var34 - var36, var35 + var36 * 1.3F, var37, var22);
                        IchigoFX.pt(var0, var1, var33, var34 + var36, var35, var37, var22);
                    }

                    var25 = var33;
                    var27 = var34;
                    var28 = var35;
                    var29 = var36;
                }
            }

            for (int var24 = -1; var24 <= 1; var24 += 2) {
                Matrix4f var26 = new Matrix4f(var1)
                    .translate(0.04F * (float)var24 * var5, 0.24F * var5, 0.02F)
                    .scale((float)var24, 1.0F, 1.0F)
                    .rotateZ(-0.41F)
                    .rotateY(-0.47F);
                bolt(var0, var26, var2, var5 * 0.94F, var5 * (0.26F + 0.046F * IchigoFX.sin(var3 * 1.72F)), 0.017F * var5, var3, var6 * 0.9F, 381 + var24);
                ray(
                    var0,
                    var1,
                    0.91F * (float)var24 * var5,
                    -0.26F * var5,
                    var7 * 0.83F,
                    0.21F * (float)var24 * var5,
                    -0.21F * var5,
                    0.33F * var7,
                    var5 * 0.032F,
                    var2,
                    var6
                );
            }
        }
    }

    static void ignition(VertexConsumer var0, Matrix4f var1, float var2) {
        if (!(var2 < 15.0F) && !(var2 >= 56.0F)) {
            if (var2 < 30.0F) {
                float var3 = IchigoFX.sat((var2 - 15.0F) / 15.0F);
                Matrix4f var4 = new Matrix4f(var1).translate(0.0F, 1.36F, -0.27F);

                for (int var5 = 0; var5 < 25; var5++) {
                    float var6 = fract(var2 * 0.123F + IchigoFX.hash(var5 + 181));
                    float var7 = (float) (Math.PI * 2) * (float)var5 / 25.0F + var2 * 0.094F;
                    float var8 = IchigoFX.cos(var7);
                    float var9 = IchigoFX.sin(var7);
                    float var10 = (1.0F - var6) * (0.61F + 0.44F * IchigoFX.hash(var5 + 41));
                    ray(
                        var0,
                        var4,
                        var8 * var10,
                        var9 * var10,
                        -var10 * 0.36F,
                        -var8 * var10 * 0.65F,
                        -var9 * var10 * 0.65F,
                        var10 * 0.19F,
                        0.017F,
                        ENGINE,
                        var3 * IchigoFX.sin(var6 * (float) Math.PI)
                    );
                }
            }

            fan(var0, new Matrix4f(var1).translate(0.0F, 1.64F, -0.29F), ENGINE, var2 - 30.0F, 0.81F, 79);

            for (int var11 = -1; var11 <= 1; var11 += 2) {
                Matrix4f var12 = new Matrix4f(var1).translate(0.43F * (float)var11, 1.11F, -0.17F).rotateZ((float)(-var11) * 0.75F);
                fan(var0, var12, ENGINE, var2 - (float)(var11 == 1 ? 37 : 41), 0.62F, 403 + var11);
            }

            breakFloor(var0, var1, ENGINE, var2 - 45.0F, 2.78F, 8, false);
        }
    }

    private static void fan(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, int var5) {
        if (!(var3 < 0.0F) && !(var3 >= 12.0F)) {
            for (int var6 = 0; var6 < 31; var6++) {
                int var7 = var5 + var6 * 13;
                float var8 = var3 / (6.0F + 6.0F * IchigoFX.hash(var7));
                float var9 = 1.0F - var8;
                if (!(var9 <= 0.0F)) {
                    float var10 = IchigoFX.hash(var7 + 1) * (float) (Math.PI * 2);
                    float var11 = var4 * (0.45F + 1.33F * IchigoFX.hash(var7 + 3));
                    float var12 = var11 * IchigoFX.cos(var10);
                    float var13 = var11 * (IchigoFX.sin(var10) * 0.68F + 0.58F);
                    float var14 = (IchigoFX.hash(var7 + 6) - 0.5F) * 1.73F * var4;
                    float var15 = (0.008F + 0.022F * IchigoFX.hash(var7 + 4)) * var4;

                    for (int var16 = 0; var16 < 3; var16++) {
                        float var17 = Math.max(0.0F, var8 - (float)var16 * 0.058F);
                        float var18 = Math.max(0.0F, var17 - 0.064F);
                        float var19 = var13 * var17 - 1.26F * var4 * var17 * var17;
                        float var20 = var13 * var18 - 1.26F * var4 * var18 * var18;
                        if (var17 <= 0.0F) {
                            break;
                        }

                        float var21 = IchigoFX.sat(var9 * 2.5F) * (1.0F - 0.27F * (float)var16);
                        IchigoFX.line(
                            var0,
                            var1,
                            var17 * var12,
                            var19,
                            var17 * var14,
                            (var17 - var18) * var12,
                            var19 - var20,
                            (var17 - var18) * var14,
                            var15 * 1.5F,
                            var2.flame(),
                            var2.glow(),
                            var21
                        );
                        IchigoFX.line(
                            var0,
                            var1,
                            var17 * var12,
                            var19,
                            var17 * var14,
                            (var17 - var18) * var12,
                            var19 - var20,
                            (var17 - var18) * var14,
                            var15 * 0.68F,
                            var2.glow(),
                            var16 == 0 ? 16776953 : var2.edge(),
                            var21
                        );
                    }
                }
            }
        }
    }

    private static void breakFloor(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, int var5, boolean var6) {
        if (!(var3 < 0.0F) && !(var3 >= 12.0F)) {
            float var7 = IchigoFX.sat((12.0F - var3) / 6.0F) * IchigoFX.sat((var3 + 0.3F) * 1.4F);

            for (int var8 = 0; var8 < var5; var8++) {
                float var9 = IchigoFX.sat((var3 - 0.72F * IchigoFX.hash(var8 + 88)) / 5.0F);
                if (!(var9 <= 0.0F)) {
                    float var10 = ((float)var8 + IchigoFX.hash(var8 + 913) * 0.61F) * (float) (Math.PI * 2) / (float)var5;
                    float var11 = var4 * (0.64F + 0.52F * IchigoFX.hash(var8 + 473)) * IchigoFX.ease(var9);
                    Matrix4f var12 = new Matrix4f(var1)
                        .translate(0.0F, 0.052F + (float)var8 * 0.001F, 0.0F)
                        .rotateY(var10)
                        .translate(0.21F + var4 * 0.32F * IchigoFX.ease((var3 - 3.0F) / 9.0F), 0.0F, 0.0F)
                        .rotateX((float) (Math.PI / 2));
                    bolt(var0, var12, var2, var11, 0.12F * var11, 0.021F * var4, var3 * 0.17F, var7 * (var6 ? 0.58F : 1.0F), 97 * var8);
                    if (var3 < 7.0F) {
                        var12.rotateX((float) (-Math.PI / 2));
                        float var13 = var4 * (0.11F + 0.32F * IchigoFX.hash(411 + var8)) * IchigoFX.sin((float) Math.PI * IchigoFX.sat(var3 / 7.0F));
                        ray(var0, var12, var11, var13, 0.0F, var11 * 0.32F, var13, 0.0F, 0.022F * var4, var2, var7);
                    }
                }
            }
        }
    }

    static void smash(VertexConsumer var0, Matrix4f var1, float var2) {
        Matrix4f var3 = new Matrix4f(var1).translate(0.0F, 0.0F, -1.64F);
        breakFloor(var0, var3, ENGINE, var2 - 13.0F, 3.16F, 10, false);
        fan(var0, var3, ENGINE, var2 - 13.0F, 1.78F, 623);
    }

    static void execution(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, int var3, float var4, boolean var5) {
        Matrix4f var6 = new Matrix4f(var1).translate(0.0F, 0.0F, -1.92F);
        breakFloor(var0, var6, var2, var4 - 31.0F, 4.3F, 11, var5);
        if (!var5 && var3 < 11) {
            fan(var0, var6, var3 == 3 ? ABYSS : ENGINE, var4 - 31.0F, 2.25F, 49);
        }
    }

    static void awaken(VertexConsumer var0, Matrix4f var1, float var2, boolean var3) {
        if (!var3) {
            for (int var4 = -1; var4 <= 1; var4 += 2) {
                Matrix4f var5 = new Matrix4f(var1).translate(0.33F * (float)var4, 1.21F, 0.0F).rotateZ((float)var4 * 0.46F);
                fan(var0, var5, ABYSS, var2 - 17.0F, 0.94F, 738 + var4);

                for (int var6 = 0; var6 < 2; var6++) {
                    float var7 = IchigoFX.sat((var2 - 15.0F - (float)var6 * 2.14F) / 12.0F);
                    float var8 = IchigoFX.sin(var7 * (float) Math.PI);
                    if (!(var8 < 0.01F)) {
                        float var9 = (float)var4 * (1.82F - 3.65F * IchigoFX.ease(var7));
                        Matrix4f var10 = new Matrix4f(var5).rotateZ((float)var4 * (0.53F - 1.05F * (float)var6));
                        float var11 = 0.68F + 1.41F * var7;
                        IchigoFX.arc(var0, var10, var9 + (float)var4 * 2.22F * var8, var9, var11, 0.31F, 0.65F, 591632, var8, true);
                        IchigoFX.arc(var0, var10, var9 + (float)var4 * 2.22F * var8, var9, var11, 0.08F, 0.74F, ABYSS.glow(), var8, false);
                        serrate(var0, var10, var9 + (float)var4 * 2.22F * var8, var9, var11, 0.37F, var8, ABYSS);
                    }
                }
            }
        }

        breakFloor(var0, var1, ABYSS, var2 - 29.0F, 3.76F, 12, var3);
    }

    static void release(VertexConsumer var0, Matrix4f var1, int var2, float var3, boolean var4) {
        if (var2 >= 12) {
            float var5 = var3 - (float)Release.reveal(var2);
            if (!(var5 < -11.0F) && !(var5 > 16.0F)) {
                IchigoFX.Ink var6 = IchigoFX.ink(var2);
                boolean var7 = var2 == 14 || var2 == 16 || var2 == 18 || var2 >= 21;
                float var8 = IchigoFX.sat((var5 + 11.0F) / 8.0F)
                    * IchigoFX.sat((16.0F - var5) / 10.0F)
                    * IchigoFX.sat(((float)Release.length(var2) - var3) * 0.25F);
                if (var7) {
                    breakFloor(var0, var1, var6, var5, 3.22F, 8, var4);
                }

                if (!var4 && !(var8 < 0.01F)) {
                    float var9 = var7 ? 1.0F : 0.72F;
                    float var10 = IchigoFX.ease(var5 / 14.0F);
                    Matrix4f var11 = new Matrix4f(var1).translate(0.0F, 1.13F, 0.41F + var10 * 0.65F);
                    float var12 = (0.94F + IchigoFX.sat(-var5 / 11.0F) * 0.82F + 2.13F * var10) * var9;

                    for (int var13 = 0; var13 < 6; var13++) {
                        float var14 = (float) (Math.PI * 2) * (float)var13 / 6.0F + var5 * 0.067F;
                        Matrix4f var15 = new Matrix4f(var11).rotateZ(var14).rotateX((float) (Math.PI / 2) + 0.12F * IchigoFX.cos(var14 * 3.0F));
                        float var16 = 0.91F - 0.53F * var10;
                        IchigoFX.arc(var0, var15, 0.0F, var16, var12, var12 * 0.14F, 0.57F, 591632, var8, true);
                        IchigoFX.arc(var0, var15, 0.07F, var16, var12 + 0.012F, var12 * 0.056F, 0.69F, var6.glow(), var8, false);
                        IchigoFX.arc(var0, var15, 0.17F, var16, var12 + 0.015F, var12 * 0.018F, 0.56F, 16776953, var8, false);
                        if (var7) {
                            Matrix4f var17 = new Matrix4f(var11).rotateZ(var14).translate(var12 * 0.86F, 0.0F, 0.0F).rotateY(0.42F * IchigoFX.sin(var14));
                            bolt(var0, var17, var6, (0.49F + 1.42F * var10) * var9, 0.17F * IchigoFX.cos((float)(var13 * 5)), 0.033F, var5, var8, 317 * var13);
                        }
                    }

                    for (int var20 = 0; var20 < 32; var20++) {
                        float var21 = fract(0.057F * var3 + IchigoFX.hash(var20 + 61));
                        float var22 = var20 % 2 == 0 ? 1.0F : -1.0F;
                        float var23 = var22 * (0.46F + IchigoFX.hash(var20 + 118) * var12);
                        float var24 = var21 * (2.43F + 1.63F * IchigoFX.hash(var20 + 911));
                        float var18 = 0.36F + IchigoFX.hash(var20 + 35) * 1.43F;
                        float var19 = IchigoFX.hash(44 + var20) * 1.81F - 0.57F;
                        IchigoFX.line(
                            var0,
                            var1,
                            var23,
                            var24,
                            var19,
                            0.14F * var23,
                            var18,
                            0.06F,
                            0.018F + 0.034F * IchigoFX.hash(var20 + 216),
                            591632,
                            var20 % 3 == 1 ? var6.edge() : var6.glow(),
                            var8 * IchigoFX.sin(var21 * (float) Math.PI)
                        );
                    }
                }
            }
        }
    }

    static void beam(VertexConsumer var0, Matrix4f var1, float var2, float var3, boolean var4) {
        if (!(var2 < 0.0F) && !(var2 >= 12.0F) && !(var3 < 1.6F)) {
            for (int var5 = 0; var5 < 5; var5++) {
                float var6 = fract(var2 * 0.135F + (float)var5 * 0.2F);
                float var7 = IchigoFX.sin((float) Math.PI * var6) * IchigoFX.sat((12.0F - var2) * 0.34F);
                float var8 = 1.46F + var6 * (var3 - 1.46F);
                float var9 = (var4 ? 0.37F : 0.66F) + var6 * 0.85F;
                Matrix4f var10 = new Matrix4f(var1).translate(0.0F, 0.0F, -var8).rotateZ((float)var5 + var2 * 0.34F).rotateX((float) (Math.PI / 2));

                for (int var11 = 0; var11 < 2; var11++) {
                    float var12 = (float)var11 * (float) Math.PI;
                    IchigoFX.arc(var0, var10, var12, var12 + 2.44F, var9, 0.21F, 1.3F, 591632, var7, true);
                    IchigoFX.arc(var0, var10, var12, var12 + 2.44F, var9, 0.13F, 1.1F, RED.glow(), var7, false);
                    IchigoFX.arc(var0, var10, var12 + 0.2F, var12 + 2.44F, var9, 0.055F, 1.2F, 16776953, var7, false);
                }
            }
        }
    }

    static void eclipse(VertexConsumer var0, Matrix4f var1, float var2, float var3, boolean var4) {
        if (!(var2 < 0.0F) && !(var2 >= 17.0F) && !(var3 < 1.6F)) {
            float var5 = IchigoFX.sat((17.0F - var2) / 6.0F);

            for (int var6 = 0; var6 < 14; var6++) {
                float var7 = ((float)var6 + 0.15F) / 14.0F;
                float var8 = IchigoFX.sat((var2 - var7 * 4.0F) / 6.0F);
                if (!(var8 < 0.01F)) {
                    int var9 = var6 % 2 == 0 ? 1 : -1;
                    float var10 = (float)var9 * (0.53F + 2.22F * var8);
                    float var11 = -1.46F - (var3 - 1.46F) * var7;
                    Matrix4f var12 = new Matrix4f(var1)
                        .translate(var10, -1.17F, var11)
                        .rotateZ((float) (Math.PI / 2) - (float)var9 * (0.08F + 0.36F * IchigoFX.hash(var6 + 87)))
                        .rotateX(0.47F * IchigoFX.sin((float)var6));
                    bolt(
                        var0,
                        var12,
                        NIGHT,
                        (2.36F + IchigoFX.hash(var6 + 25) * 5.78F) * IchigoFX.ease(var8),
                        0.59F * (float)var9,
                        0.091F,
                        var2,
                        var5,
                        70 * var6
                    );
                }
            }
        }
    }

    static void impact(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, int var5, boolean var6) {
        if (!(var3 < 0.0F) && !(var3 > 5.6F)) {
            float var7 = IchigoFX.ease(var3 / 5.6F);
            float var8 = IchigoFX.sat((5.6F - var3) * 0.38F);
            float var9 = IchigoFX.hash(var5) * (float) Math.PI - 0.7F;
            int var10 = var6 ? 8 : 12;
            Matrix4f var11 = new Matrix4f();

            for (int var12 = 0; var12 < var10; var12++) {
                float var13 = var9 + (float) (Math.PI * 2) * (float)var12 / (float)var10 + 0.12F * var7;
                var11.set(var1).rotateZ(var13);
                float var14 = var4 * (0.32F + 0.58F * var7);
                float var15 = var4 * (0.45F + 0.68F * IchigoFX.hash(var5 + 81 * var12));
                float var16 = (var12 % 3 == 0 ? 0.083F : 0.028F) * var4 * (1.0F - var7);
                IchigoFX.line(var0, var11, var14 + var15 * 0.62F, 0.0F, 0.0F, var15, 0.04F, 0.0F, var16 * 1.8F, 591632, 591632, var8);
                ray(var0, var11, var14 + var15 * 0.61F, 0.0F, 0.0F, var15, 0.04F, 0.0F, var16, var2, var8);
                if ((var6 || var4 > 1.25F) && var12 % 2 == 0) {
                    bolt(var0, var11.translate(var14, 0.0F, 0.0F), var2, var15 * (0.53F + var7), 0.17F, var16 * 0.38F, var3, var8, var5 + var12);
                }
            }
        }
    }

    private static void wake(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4) {
        if (!(var3 < 0.01F)) {
            for (int var5 = -1; var5 <= 1; var5 += 2) {
                for (int var6 = 0; var6 < 2; var6++) {
                    float var7 = fract(var2 * 0.125F + 0.5F * (float)var6 + 0.25F * (float)var5);
                    float var8 = IchigoFX.sin(var7 * (float) Math.PI) * var3;
                    float var9 = 0.27F + 0.6F * var7;
                    Matrix4f var10 = new Matrix4f(var1)
                        .translate(0.0F, 0.76F, var7 * var4)
                        .rotateZ((float)var5 * (0.27F + 0.29F * var7))
                        .rotateX((float) (Math.PI / 2));
                    float var11 = (float)var5 * (0.51F + 0.37F * var7);
                    IchigoFX.arc(var0, var10, var11, var11 + (float)var5 * 1.87F, var9, 0.071F, 0.87F, ENGINE.dark(), var8 * 0.77F, false);
                    IchigoFX.arc(var0, var10, var11, var11 + (float)var5 * 1.75F, var9, 0.039F, 0.9F, ENGINE.flame(), var8, false);
                    IchigoFX.arc(var0, var10, var11 + 0.31F * (float)var5, var11 + (float)var5 * 1.76F, var9, 0.015F, 0.91F, ENGINE.edge(), var8, false);
                }

                for (int var12 = 0; var12 < 6; var12++) {
                    float var13 = fract(var2 * 0.147F + IchigoFX.hash(var12 + 97 * var5));
                    float var14 = (float)var5 * (0.3F + 0.26F * var13 + 0.24F * IchigoFX.hash(var12 + 10));
                    float var15 = var13 * var4;
                    float var16 = 0.15F + 0.99F * IchigoFX.hash(var12 + 49);
                    ray(
                        var0,
                        var1,
                        var14,
                        var16,
                        var15,
                        -0.12F * (float)var5,
                        -0.12F,
                        -(0.47F + 0.64F * IchigoFX.hash(var12 + 83)),
                        0.012F,
                        ENGINE,
                        IchigoFX.sin(var13 * (float) Math.PI) * var3
                    );
                }
            }
        }
    }

    static void sprint(VertexConsumer var0, Matrix4f var1, float var2) {
        wake(var0, var1, var2, 0.54F, 2.11F);
    }

    static void dodge(VertexConsumer var0, Matrix4f var1, String var2, float var3) {
        float var4 = IchigoFX.sat((var3 - 0.44F) / 2.0F) * IchigoFX.sat((9.0F - var3) / 4.0F);
        if (!(var4 < 0.01F)) {
            float var5 = switch (var2) {
                case "dodge_left" -> (float) (Math.PI / 2);
                case "dodge_right" -> (float) (-Math.PI / 2);
                case "dodge_back" -> (float) Math.PI;
                default -> 0.0F;
            };
            wake(var0, new Matrix4f(var1).rotateY(var5), var3 * 1.47F, var4, 2.92F);
        }
    }
}
