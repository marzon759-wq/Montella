package dev.rev.denji;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

final class ReleaseFX {
    private static final int WHITE = 16776690;
    private static final int IVORY = 16772560;
    private static final int BLACK = 394772;
    private static final IchigoFX.Ink BANKAI = new IchigoFX.Ink(3474720, 526098, 1837593, 16761530, 16325175);
    private static final IchigoFX.Ink MASK = new IchigoFX.Ink(5575464, 11407652, 16768698, 16776434, 16726567);
    private static final IchigoFX.Ink VASTO = new IchigoFX.Ink(3736092, 10223639, 15602723, 16772304, 16738099);
    private static final IchigoFX.Ink FINAL = new IchigoFX.Ink(657177, 591380, 2167607, 14797311, 8345274);
    private static final IchigoFX.Ink HORN = new IchigoFX.Ink(3278106, 656912, 3609120, 16774621, 16720688);
    private static final IchigoFX.Ink TRUE = new IchigoFX.Ink(2563110, 1381661, 4469549, 16777215, 10277631);
    private static final IchigoFX.Ink DUAL = new IchigoFX.Ink(1057860, 1655668, 167628, 16055039, 5825791);
    private static final IchigoFX.Ink CLOTH = new IchigoFX.Ink(2566971, 8552330, 13092554, 16776433, 15721938);

    private ReleaseFX() {
    }

    private static IchigoFX.Ink tone(int var0) {
        return switch (var0) {
            case 14 -> BANKAI;
            case 15 -> MASK;
            case 16 -> VASTO;
            default -> IchigoFX.ink(var0);
            case 18 -> FINAL;
            case 21 -> DUAL;
            case 22, 24 -> HORN;
            case 23 -> TRUE;
        };
    }

    private static float smooth(float var0) {
        var0 = IchigoFX.sat(var0);
        return var0 * var0 * (3.0F - 2.0F * var0);
    }

    private static float ramp(float var0, float var1, float var2) {
        return smooth((var0 - var1) / (var2 - var1));
    }

    private static float window(float var0, float var1, float var2, float var3, float var4) {
        return ramp(var0, var1, var2) * (1.0F - ramp(var0, var3, var4));
    }

    private static float fract(float var0) {
        return var0 - (float)Math.floor((double)var0);
    }

    private static void silk(
        VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10
    ) {
        if (!(var10 < 0.012F) && !(var8 <= 0.001F)) {
            int var11 = Math.min(82, Math.max(20, (int)(Math.abs(var6) * 7.0F)));
            float var12 = 0.0F;
            float var13 = 0.0F;
            float var14 = 0.0F;
            float var15 = 0.0F;
            float var16 = 0.0F;
            float var17 = 0.0F;
            float var18 = 0.0F;
            int var19 = var2.body();

            for (int var20 = 0; var20 <= var11; var20++) {
                float var21 = (float)var20 / (float)var11;
                float var22 = var21 * var21 * (3.0F - 2.0F * var21);
                float var23 = var7 + var6 * var21 + 0.13F * IchigoFX.sin(var7 * 0.73F + var21 * 7.0F);
                float var24 = IchigoFX.sin(var21 * (float) Math.PI);
                float var25 = IchigoFX.sin(var9 + 11.0F * var21);
                float var26 = var3 + var4 * var22 + 0.085F * var25 * var24;
                float var27 = IchigoFX.sin(var23) * var26;
                float var28 = -IchigoFX.cos(var23) * var26;
                float var29 = var5 * var21 + 0.135F * var24 * IchigoFX.sin(var9 * 0.78F + var21 * 8.0F);
                float var30 = var8 * var24 * (0.82F + 0.18F * var25);
                float var31 = var9 * 0.28F + var21 * 7.0F;
                float var32 = var30 * IchigoFX.sin(var31) * IchigoFX.sin(var23);
                float var33 = var30 * (0.29F + 0.76F * IchigoFX.cos(var31));
                float var34 = -var30 * IchigoFX.sin(var31) * IchigoFX.cos(var23);
                float var35 = var10 * IchigoFX.sat(var24 * 4.2F);
                int var36 = IchigoFX.cos(var31) > 0.54F ? var2.flame() : var2.body();
                if (var20 > 0) {
                    IchigoFX.pt(var0, var1, var12 - var15, var13 - var16, var14 - var17, var19, var18);
                    IchigoFX.pt(var0, var1, var12 + var15, var13 + var16, var14 + var17, var2.dark(), var18);
                    IchigoFX.pt(var0, var1, var27 + var32, var29 + var33, var28 + var34, var2.dark(), var35);
                    IchigoFX.pt(var0, var1, var27 - var32, var29 - var33, var28 - var34, var36, var35);
                    IchigoFX.pt(var0, var1, var12 - var15, var13 - var16, var14 - var17, var2.edge(), var18);
                    IchigoFX.pt(var0, var1, var12 - var15 * 0.73F, var13 - var16 * 0.73F, var14 - var17 * 0.73F, var2.glow(), var18);
                    IchigoFX.pt(var0, var1, var27 - var32 * 0.73F, var29 - var33 * 0.73F, var28 - var34 * 0.73F, var2.glow(), var35);
                    IchigoFX.pt(var0, var1, var27 - var32, var29 - var33, var28 - var34, var2.edge(), var35);
                    IchigoFX.pt(var0, var1, var12 + var15, var13 + var16, var14 + var17, var2.glow(), var18 * 0.94F);
                    IchigoFX.pt(var0, var1, var12 + var15 * 0.87F, var13 + var16 * 0.87F, var14 + var17 * 0.87F, var2.glow(), var18 * 0.4F);
                    IchigoFX.pt(var0, var1, var27 + var32 * 0.87F, var29 + var33 * 0.87F, var28 + var34 * 0.87F, var2.glow(), var35 * 0.4F);
                    IchigoFX.pt(var0, var1, var27 + var32, var29 + var33, var28 + var34, var2.glow(), var35 * 0.94F);
                }

                var12 = var27;
                var13 = var29;
                var14 = var28;
                var15 = var32;
                var16 = var33;
                var17 = var34;
                var18 = var35;
                var19 = var36;
            }
        }
    }

    private static void fog(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5) {
        if (!(var5 < 0.01F)) {
            for (int var6 = 0; var6 < 2; var6++) {
                Matrix4f var7 = new Matrix4f(var1).rotateY((float)var6 * (float) Math.PI / 2.0F + var4 * 0.16F).rotateZ(var4 * 0.28F);
                float var8 = 0.0F;
                float var9 = 0.0F;

                for (int var10 = 0; var10 <= 13; var10++) {
                    float var11 = (float)var10 * (float) (Math.PI * 2) / 13.0F;
                    float var12 = var3 * (0.91F + 0.097F * IchigoFX.sin(var11 * 3.0F + var4) + 0.063F * IchigoFX.cos(var11 * 5.0F - 1.3F * var4));
                    float var13 = IchigoFX.cos(var11) * var12;
                    float var14 = IchigoFX.sin(var11) * var12 * 1.14F;
                    if (var10 > 0) {
                        IchigoFX.pt(var0, var7, var8, var9, 0.0F, var2.glow(), 0.0F);
                        IchigoFX.pt(var0, var7, var13, var14, 0.0F, var2.glow(), 0.0F);
                        IchigoFX.pt(var0, var7, var13 * 0.69F, var14 * 0.69F, 0.0F, var2.flame(), var5 * 0.55F);
                        IchigoFX.pt(var0, var7, var8 * 0.69F, var9 * 0.69F, 0.0F, var2.flame(), var5 * 0.55F);
                        IchigoFX.pt(var0, var7, var8 * 0.69F, var9 * 0.69F, 0.0F, var2.flame(), var5 * 0.55F);
                        IchigoFX.pt(var0, var7, var13 * 0.69F, var14 * 0.69F, 0.0F, var2.flame(), var5 * 0.55F);
                        IchigoFX.pt(var0, var7, var13 * 0.21F, var14 * 0.21F, 0.0F, var2.body(), var5);
                        IchigoFX.pt(var0, var7, var8 * 0.21F, var9 * 0.21F, 0.0F, var2.body(), var5);
                        IchigoFX.pt(var0, var7, var8 * 0.21F, var9 * 0.21F, 0.0F, var2.body(), var5);
                        IchigoFX.pt(var0, var7, var13 * 0.21F, var14 * 0.21F, 0.0F, var2.body(), var5);
                        IchigoFX.pt(var0, var7, 0.0F, 0.0F, 0.0F, var2.body(), var5);
                        IchigoFX.pt(var0, var7, 0.0F, 0.0F, 0.0F, var2.body(), var5);
                    }

                    var8 = var13;
                    var9 = var14;
                }
            }
        }
    }

    private static void smoke(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, boolean var6) {
        if (!(var5 < 0.01F)) {
            int var7 = var6 ? 12 : 21;
            Matrix4f var8 = new Matrix4f();

            for (int var9 = 0; var9 < var7; var9++) {
                float var10 = fract(var3 * (0.016F + 0.018F * IchigoFX.hash(var9 + 727)) + IchigoFX.hash(var9 + 92));
                float var11 = (float)var9 * 2.39996F + 0.07F * var3 + 0.62F * var10;
                float var12 = (0.44F + 0.48F * IchigoFX.hash(var9 + 83) + 0.37F * var10) * var4;
                if (var6) {
                    var12 += 0.91F;
                }

                float var13 = IchigoFX.sin(var11) * var12;
                float var14 = IchigoFX.cos(var11) * var12;
                float var15 = 0.013F + var10 * (1.37F + 1.84F * IchigoFX.hash(var9 + 17));
                float var16 = 0.32F + 0.46F * IchigoFX.hash(var9 + 31) + 0.23F * var10;
                float var17 = IchigoFX.sin(var10 * (float) Math.PI) * var5 * (var6 ? 0.41F : (var14 < 0.0F ? 0.46F : 0.83F));
                fog(var0, var8.set(var1).translate(var13, var15, var14), var2, var16, var3 * 0.13F + (float)var9, var17);
            }
        }
    }

    private static void motes(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6, int var7) {
        if (!(var6 < 0.008F)) {
            for (int var8 = 0; var8 < var7; var8++) {
                float var9 = fract(IchigoFX.hash(var8 + 731) + var3 * (0.016F + 0.023F * IchigoFX.hash(var8 + 91)));
                float var10 = (float)var8 * 2.39996F + 0.055F * var3 + 0.92F * IchigoFX.sin(var9 * 2.73F);
                float var11 = var5 * (0.31F + 0.66F * IchigoFX.hash(var8 + 591)) * (0.61F + 0.7F * var4);
                float var12 = IchigoFX.cos(var10) * var11;
                float var13 = IchigoFX.sin(var10) * var11;
                float var14 = 0.04F + var9 * (1.72F + 1.72F * IchigoFX.hash(var8 + 391));
                float var15 = (0.009F + 0.039F * IchigoFX.hash(var8 + 100)) * var5 * 0.55F;
                float var16 = var3 * 0.32F + (float)var8;
                float var17 = IchigoFX.cos(var16) * var15;
                float var18 = IchigoFX.sin(var16) * var15;
                float var19 = var15 * 0.51F * IchigoFX.sin(var16 * 2.0F);
                float var20 = var6 * IchigoFX.sin((float) Math.PI * var9);
                int var21 = var8 % 3 == 0 ? var2.body() : var2.glow();
                int var22 = var8 % 3 == 0 ? var2.glow() : var2.edge();
                IchigoFX.pt(var0, var1, var12 - var17 * 0.47F, var14 - var15 * 1.4F, var13 - var18 * 0.47F, var21, var20 * 0.6F);
                IchigoFX.pt(var0, var1, var12 - var17, var14 - var19, var13 - var18, var21, var20);
                IchigoFX.pt(var0, var1, var12 + var17 * 0.5F, var14 + var15 * 2.22F, var13 + var18 * 0.5F, var22, var20);
                IchigoFX.pt(var0, var1, var12 + var17, var14 + var19, var13 + var18, var22, var20 * 0.83F);
            }
        }
    }

    private static void halo(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6) {
        if (!(var6 < 0.01F)) {
            for (int var7 = 0; var7 < 3; var7++) {
                float var8 = var3 + (float)var7 * (float) (Math.PI * 2) / 3.0F;
                IchigoFX.arc(var0, var1, var8, var8 + 2.091F, var4, var5, 0.77F, var2.body(), var6, false);
                IchigoFX.arc(var0, var1, var8, var8 + 2.091F, var4, var5 * 0.42F, 0.71F, var2.glow(), var6, false);
                IchigoFX.arc(var0, var1, var8 + 0.31F, var8 + 1.93F, var4, var5 * 0.16F, 0.67F, var2.edge(), var6, false);
            }
        }
    }

    private static void veil(VertexConsumer var0, Matrix4f var1, int var2, float var3, float var4) {
        float var5 = window(var3, -17.0F, -7.0F, 0.6F, 9.0F);
        if (!(var5 < 0.01F)) {
            boolean var6 = var2 == 15;
            float var7 = ramp(var3, -13.0F, 1.0F);
            float var8 = IchigoFX.ease(var3 / 9.0F);
            Matrix4f var9 = new Matrix4f(var1).translate(0.0F, 1.952F - 0.331F * var7, 0.01F).rotateZ(var6 ? 0.08F - 0.18F * var7 : 0.23F * var7);

            for (int var10 = -1; var10 <= 1; var10 += 2) {
                if (var6 || var10 != -1) {
                    Matrix4f var11 = new Matrix4f(var9)
                        .translate((float)var10 * var8 * 0.34F, 0.22F * var8, -0.12F * var8)
                        .rotateY((float)var10 * var8 * 0.77F);

                    for (int var12 = 0; var12 < 11; var12++) {
                        float var13 = (float)var12 * 0.024F - 0.121F;
                        float var14 = 0.249F + 0.025F * IchigoFX.cos(var4 * 0.21F + (float)var12 * 0.57F);
                        float var15 = (float)var10 * (0.013F + 0.064F * IchigoFX.sin(var4 * 0.22F + (float)var12));
                        float var16 = (float)var10 * (1.38F + 0.27F * IchigoFX.sin((float)var12 * 0.71F));
                        Matrix4f var17 = new Matrix4f(var11).translate(0.0F, var13, 0.0F).rotateX(0.09F);
                        int var18 = var12 != 2 && var12 != 6 ? (var12 % 3 == 0 ? 16772560 : 16776690) : 13047848;
                        IchigoFX.arc(var0, var17, var15, var16, var14, 0.034F, 1.46F, var18, 0.89F * var5, false);
                        if (var12 == 1 || var12 == 9) {
                            IchigoFX.arc(var0, var17, var15, var16, var14 + 0.018F, 0.011F, 0.88F, 16776690, var5, false);
                        }
                    }
                }
            }
        }
    }

    private static void horn(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, int var4) {
        float var5 = window(var3, -8.0F, -2.0F, 3.0F, 13.0F);
        float var6 = ramp(var3, -8.0F, 2.0F);
        if (!(var5 < 0.01F)) {
            Matrix4f var7 = new Matrix4f(var1).translate((float)var4 * 0.084F, 1.85F, -0.14F).rotateZ((float)var4 * 0.63F).rotateX(-0.28F);
            silk(var0, var7, var2, 0.084F, 0.055F, 0.65F * var6, (float)(-var4) * 6.46F, var3 * 0.21F, 0.057F, var3 * 0.36F, var5);
            silk(var0, var7, CLOTH, 0.077F, 0.067F, 0.63F * var6, (float)(-var4) * 6.21F, var3 * 0.21F + (float) Math.PI, 0.041F, var3 * 0.26F, var5 * 0.91F);
        }
    }

    static void draw(Matrix4f var0, MultiBufferSource var1, int var2, float var3) {
        if (var2 >= 11 && var2 <= 24) {
            int var4 = Release.reveal(var2);
            int var5 = Release.length(var2);
            float var6 = var3 - (float)var4;
            float var7 = window(var3, 0.0F, (float)var4 * 0.44F, (float)(var5 - 10), (float)var5);
            float var8 = ramp(var6, -2.0F, 12.0F);
            if (!(var7 < 0.006F)) {
                VertexConsumer var9 = var1.getBuffer(IchigoFX.Paint.PEN);
                IchigoFX.Ink var10 = tone(var2);
                switch (var2) {
                    case 11:
                        Matrix4f var25 = new Matrix4f(var0).translate(0.16F, 1.04F, -0.23F).rotateZ(0.23F);
                        halo(var9, var25, CLOTH, var3 * 0.31F, 1.13F - 0.94F * IchigoFX.ease(var3 / 15.0F), 0.066F, var7);
                        motes(var9, var25, var10, var3, var8, 0.63F, var7, 16);
                        break;
                    case 12:
                    case 13:
                        int var24 = var2 == 12 ? 1 : -1;
                        Matrix4f var30 = new Matrix4f(var0)
                            .translate(0.31F, 1.32F, -0.36F)
                            .rotateZ((float)var24 * (0.32F + var8 * 0.94F))
                            .rotateX(-0.27F - 0.63F * var8);
                        silk(var9, var30, CLOTH, 0.16F, 0.47F + 0.51F * var8, 1.14F, -5.8F, var3 * 0.23F, 0.082F, var3 * 0.67F, var7);
                        silk(var9, var30, var10, 0.12F, 0.59F, 1.24F, -5.42F, var3 * 0.23F + 0.36F, 0.023F, var3 * 0.73F, var7);
                        IchigoFX.swing(var9, var0, var10, var6 * 0.67F, var2 == 12 ? -0.41F : 0.93F, var24, 1.76F, 0.27F);
                        break;
                    case 14:
                    case 17:
                    case 20:
                        float var23 = var2 == 17 ? 1.08F : 1.41F;
                        Matrix4f var29 = new Matrix4f(var0).translate(0.21F, var23, -0.47F).rotateX((float) (-Math.PI / 2));
                        float var33 = window(var6, -21.0F, -11.0F, 1.0F, 8.0F);

                        for (int var34 = 0; var34 < 2; var34++) {
                            float var36 = 0.045F + (float)var34 * 0.074F + 0.17F * (1.0F - ramp(var6, -17.0F, -1.0F));
                            silk(var9, var29, var10, var36, 0.014F, 1.29F, 6.93F, var3 * 0.41F + (float)var34 * (float) Math.PI, 0.025F, var3 * 0.31F, var33);
                        }

                        if (var2 == 20) {
                            IchigoFX.swing(var9, var0, var10, var6 * 0.56F, 0.18F, 1, 2.1F, 0.36F);
                        }

                        if (var2 == 17) {
                            Matrix4f var35 = new Matrix4f(var0).translate(0.0F, 1.77F, 0.09F).rotateX((float) (Math.PI / 2));

                            for (int var37 = 0; var37 < 3; var37++) {
                                Matrix4f var38 = new Matrix4f(var35).translate((float)(var37 - 1) * 0.14F, 0.0F, 0.0F).rotateZ((float)(var37 - 1) * 0.22F);
                                silk(
                                    var9,
                                    var38,
                                    var37 == 1 ? CLOTH : var10,
                                    0.05F,
                                    0.21F,
                                    1.38F + 0.24F * (float)var37,
                                    3.34F,
                                    var3 * 0.19F + (float)var37,
                                    0.063F,
                                    var3 * 0.42F,
                                    var7 * 0.75F
                                );
                            }
                        }
                        break;
                    case 15:
                        veil(var9, var0, var2, var6, var3);
                        break;
                    case 16:
                        horn(var9, var0, MASK, var6, -1);
                        horn(var9, var0, MASK, var6, 1);

                        for (int var22 = -1; var22 <= 1; var22 += 2) {
                            Matrix4f var28 = new Matrix4f(var0).translate(0.11F * (float)var22, 1.74F, 0.18F).rotateX(1.85F).rotateZ(0.29F * (float)var22);
                            silk(var9, var28, CLOTH, 0.11F, 0.36F, 1.36F + var8 * 0.51F, 4.2F * (float)var22, var3 * 0.31F, 0.094F, var3 * 0.63F, var7);
                        }
                        break;
                    case 18:
                        for (int var21 = 0; var21 < 4; var21++) {
                            float var27 = window(var6, (float)(-28 + var21 * 2), (float)(-12 + var21), (float)(2 + var21), (float)(15 + var21));
                            Matrix4f var32 = new Matrix4f(var0).translate(0.0F, 0.21F + 0.31F * (float)var21, 0.0F);
                            silk(
                                var9,
                                var32,
                                var21 == 2 ? CLOTH : var10,
                                0.43F,
                                0.18F * var8,
                                0.37F,
                                -6.93F,
                                var3 * 0.231F + (float)var21,
                                0.096F,
                                var3 * 0.47F,
                                var27 * 0.84F
                            );
                        }
                        break;
                    case 19:
                        Matrix4f var20 = new Matrix4f(var0).translate(0.07F + 0.18F * var8, 1.31F, -0.31F - 1.28F * var8).rotateX((float) (Math.PI / 2));

                        for (int var26 = 0; var26 < 3; var26++) {
                            float var31 = var3 * 0.093F + (float)var26 * (float) Math.PI * 0.16F;
                            float var14 = 0.14F + 0.091F * (float)var26 + 0.28F * var8;

                            for (int var15 = 0; var15 < 4; var15++) {
                                float var16 = var31 + (float)var15 * (float) Math.PI / 2.0F;
                                float var17 = IchigoFX.cos(var16) * var14;
                                float var18 = IchigoFX.sin(var16) * var14;
                                IchigoFX.line(var9, var20, var17, 0.0F, var18, var17 - var18, 0.0F, var18 + var17, 0.016F, var10.glow(), 16776690, var7);
                            }
                        }

                        halo(var9, var20, var10, var3 * 0.23F, 0.11F + 0.22F * var8, 0.032F, var7);
                        break;
                    case 21:
                        for (int var19 = -1; var19 <= 1; var19 += 2) {
                            float var12 = (float)var19 * (0.79F - var8 * 1.36F);
                            Matrix4f var13 = new Matrix4f(var0).translate((float)var19 * (0.24F + 0.21F * var8), 1.17F, -0.39F).rotateZ(var12).rotateX(-0.45F);
                            silk(
                                var9,
                                var13,
                                var19 == 1 ? DUAL : CLOTH,
                                0.11F,
                                0.04F,
                                var19 == 1 ? 1.37F : 0.91F,
                                (float)var19 * 6.9F,
                                var3 * 0.41F,
                                0.047F,
                                var3 * 0.44F,
                                var7
                            );
                            IchigoFX.swing(var9, var0, var19 == 1 ? var10 : CLOTH, var6 * 0.56F, (float)var19 * 0.82F, -var19, 1.94F, 0.23F);
                        }
                        break;
                    case 22:
                    case 24:
                        veil(var9, var0, var2, var6, var3);
                        horn(var9, var0, HORN, var6, -1);
                        if (var2 == 24) {
                            IchigoFX.swing(var9, var0, HORN, (var6 - 4.0F) * 0.6F, 1.48F, 1, 2.45F, 0.44F);
                        }
                        break;
                    case 23:
                        Matrix4f var11 = new Matrix4f(var0).translate(0.02F, 1.48F, -0.43F).rotateX(-var8 * 1.89F);
                        silk(var9, var11, TRUE, 0.16F, -0.083F, 1.72F, 7.21F, var3 * 0.39F, 0.054F, var3 * 0.58F, var7);
                        IchigoFX.swing(var9, var0, var10, (var6 - 2.0F) * 0.55F, 1.5393804F, 1, 2.36F, 0.36F);
                }
            }
        }
    }

    private static void roar(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, boolean var4) {
        for (int var5 = 0; var5 < 4; var5++) {
            float var6 = (var3 - (float)var5 * 2.38F) / 12.4F;
            if (!(var6 < 0.0F) && !(var6 >= 1.0F)) {
                float var7 = 0.23F + IchigoFX.ease(var6) * 2.28F;
                Matrix4f var8 = new Matrix4f(var1).translate(0.0F, 1.66F + var6 * 0.52F, -0.4F - var6 * 3.92F).rotateX(1.4307964F);
                float var9 = IchigoFX.sin((float) Math.PI * var6) * (var4 ? 0.58F : 1.0F);
                halo(var0, var8, var2, var6 * 2.1F, var7, 0.093F, var9);
                halo(var0, var8, CLOTH, var6 * 2.1F + 0.13F, var7 + 0.14F, 0.027F, var9 * 0.71F);
            }
        }
    }

    private static void vortex(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, int var6, boolean var7, boolean var8) {
        float var9 = window(var3, 1.0F, 16.0F, var5 - 12.0F, var5) * (var7 ? 0.61F : 1.0F);
        float var10 = smooth(var3 / (var3 - var4));
        float var11 = IchigoFX.ease(var4 / 13.0F);

        for (int var12 = 0; var12 < var6; var12++) {
            float var13 = (float) (Math.PI * 2) * (float)var12 / (float)var6 + var3 * (var8 ? 0.143F : 0.236F) + var11 * 1.72F;
            float var14 = 1.61F - 0.91F * var10 + 1.29F * var11 + 0.17F * IchigoFX.sin(var4 * 0.21F + (float)var12);
            if (var7) {
                var14 = Math.max(1.34F, var14);
            }

            Matrix4f var15 = new Matrix4f(var1)
                .translate(0.0F, 0.047F + 0.13F * (float)var12, 0.0F)
                .rotateZ(0.034F * IchigoFX.cos(var4 * 0.13F + (float)var12));
            float var16 = 1.84F + 0.92F * var10 + var11 * 0.81F;
            silk(
                var0,
                var15,
                var2,
                var14,
                0.53F + 0.43F * var11,
                var16,
                5.73F,
                var13,
                (var8 ? 0.23F : 0.134F) * (1.0F - 0.46F * var11),
                var3 * 0.39F + (float)var12,
                var9
            );
            silk(
                var0, var15, var2, var14 + 0.16F, 0.54F + 0.43F * var11, var16 + 0.09F, 5.65F, var13 + 0.19F, 0.027F, var3 * 0.39F + (float)var12, var9 * 0.92F
            );
        }
    }

    static void world(RenderLevelStageEvent var0, LivingEntity var1, int var2, float var3) {
        if (var2 >= 11 && var2 <= 24) {
            float var4 = var0.getPartialTick();
            Vec3 var5 = var1.getPosition(var4).subtract(var0.getCamera().getPosition());
            if (!(var5.lengthSqr() > 5776.0)) {
                Matrix4f var6 = new Matrix4f(var0.getPoseStack().last().pose())
                    .translate((float)var5.x, (float)var5.y, (float)var5.z)
                    .rotateY((float) Math.PI - Mth.rotLerp(var4, var1.yBodyRotO, var1.yBodyRot) * (float) (Math.PI / 180.0));
                VertexConsumer var7 = IchigoFX.Paint.WORLD.getBuffer(IchigoFX.Paint.PEN);
                ambient(var7, var6, var2, var3, var0.getCamera().getEntity() == var1 && !var0.getCamera().isDetached());
                IchigoFX.Paint.WORLD.endBatch(IchigoFX.Paint.PEN);
            }
        }
    }

    static void ambient(VertexConsumer var0, Matrix4f var1, int var2, float var3, boolean var4) {
        ambientBase(var0, var1, var2, var3, var4);
        AnimeFX.release(var0, var1, var2, var3, var4);
    }

    private static void ambientBase(VertexConsumer var0, Matrix4f var1, int var2, float var3, boolean var4) {
        float var5 = (float)Release.length(var2);
        float var6 = (float)Release.reveal(var2);
        float var7 = var3 - var6;
        float var8 = window(var3, 0.0F, var6 * 0.55F, var5 - 10.0F, var5);
        float var9 = IchigoFX.ease(var7 / 13.0F);
        float var10 = smooth(var3 / var6);
        IchigoFX.Ink var11 = tone(var2);
        Matrix4f var12 = new Matrix4f(var1).translate(0.0F, 0.072F, 0.0F);

        float var13 = switch (var2) {
            case 11 -> 0.41F;
            case 12, 15, 19 -> 0.67F;
            default -> 1.0F;
            case 14, 16, 18, 23, 24 -> 1.49F;
        };
        if (var2 != 11) {
            float var14 = window(var3, 0.0F, var6 * 0.42F, var6, var6 + 7.0F);
            halo(var0, var12, var11, var3 * 0.183F, 1.33F - var10 * 0.87F + 0.96F * var9, 0.077F, var14);
        }

        if (var7 >= 0.0F) {
            float var19 = Math.min(17.0F, var5 - var6);
            IchigoFX.ring(var0, var12, var11, var7, var19, var13 * 2.66F);
            if (var13 > 1.0F) {
                IchigoFX.ring(var0, new Matrix4f(var12).rotateX(0.055F), var11, var7 - 3.0F, var19, 2.97F);
            }
        }

        motes(var0, var1, var11, var3, var9, 1.23F + 0.63F * var13, var8, Math.round(var13 * 24.0F));
        switch (var2) {
            case 11:
                silk(
                    var0,
                    var1,
                    CLOTH,
                    0.64F - 0.29F * var10,
                    0.47F * var9,
                    1.37F * (1.0F - var9) + 0.17F,
                    5.7F,
                    -var3 * 0.37F,
                    0.058F,
                    var3 * 0.24F,
                    var8 * 0.83F
                );
                Matrix4f var31 = new Matrix4f(var1).translate(0.0F, 1.42F * (1.0F - var10) + 0.18F, 0.0F);
                halo(var0, var31, CLOTH, var3 * 0.24F, 0.8F - 0.41F * var10, 0.049F, var8);
                break;
            case 12:
            case 13:
                for (int var30 = 0; var30 < 2; var30++) {
                    Matrix4f var38 = new Matrix4f(var1).translate(0.0F, 0.29F + 0.47F * (float)var30, 0.0F).rotateZ(0.24F * (float)(1 - 2 * var30));
                    silk(
                        var0,
                        var38,
                        var30 == 0 ? CLOTH : var11,
                        0.77F + var9 * 0.81F,
                        0.68F,
                        0.74F,
                        4.13F,
                        var3 * 0.23F + (float) Math.PI * (float)var30,
                        var2 == 12 ? 0.066F : 0.088F,
                        var3 * 0.27F,
                        var8 * (var4 ? 0.46F : 0.92F)
                    );
                }
                break;
            case 14:
                vortex(var0, var1, BANKAI, var3, var7, var5, 3, var4, false);
                smoke(var0, var1, BANKAI, var3, 0.84F + var9 * 0.89F, var8 * (0.58F - 0.24F * var9), var4);
                Matrix4f var29 = new Matrix4f(var1).translate(0.0F, 1.17F, 0.0F).rotateZ(0.12F);
                if (var7 >= 0.0F) {
                    halo(var0, var29, var11, var7 * 0.38F, 1.02F + var9 * 3.14F, 0.13F, IchigoFX.pulse(var7, 16.0F));
                    halo(var0, var29, var11, var7 * 0.33F, 1.12F + var9 * 3.18F, 0.044F, IchigoFX.pulse(var7, 16.0F));
                }
                break;
            case 15:
                float var28 = window(var7, -9.0F, -1.0F, 3.0F, 15.0F);
                Matrix4f var37 = new Matrix4f(var1).translate(0.0F, 1.65F, -0.36F - 0.91F * var9).rotateX((float) (Math.PI / 2));
                halo(var0, var37, MASK, var3 * 0.17F, 0.19F + 1.29F * var9, 0.051F, var28 * (var4 ? 0.52F : 1.0F));
                if (var7 >= 0.0F) {
                    motes(var0, var37, CLOTH, var3, var9, 0.63F, var28, 17);
                }
                break;
            case 16:
                smoke(var0, var1, var11, var3, 1.41F, var8 * (0.54F - 0.22F * window(var7, -2.0F, 3.0F, 10.0F, 15.0F)), var4);
                roar(var0, var1, MASK, var7 - 0.21F, var4);

                for (int var27 = -1; var27 <= 1; var27 += 2) {
                    Matrix4f var36 = new Matrix4f(var1)
                        .translate((float)var27 * 0.43F, 1.14F, 0.32F)
                        .rotateX(0.14F)
                        .rotateZ((float)(-var27) * (0.26F + 0.87F * var9));
                    silk(var0, var36, VASTO, 0.43F, 0.65F, 1.41F + var9 * 1.13F, 4.98F * (float)var27, var3 * 0.19F, 0.13F, var3 * 0.47F, var8);
                }
                break;
            case 17:
                Matrix4f var26 = new Matrix4f(var1).translate(0.0F, 1.13F, -0.74F - 0.54F * var9).rotateX((float) (Math.PI / 2));
                halo(var0, var26, CLOTH, var7 * 0.13F, 1.68F - 1.43F * var10 + var9 * 1.73F, 0.053F, var8 * 0.92F);

                for (int var35 = 0; var35 < 4; var35++) {
                    Matrix4f var42 = new Matrix4f(var1)
                        .translate(-1.31F, 0.51F + (float)var35 * 0.32F, 0.0F)
                        .rotateZ((float) (-Math.PI / 2))
                        .rotateX(0.16F * IchigoFX.sin((float)var35));
                    silk(
                        var0,
                        var42,
                        var35 == 0 ? CLOTH : var11,
                        0.27F + 0.13F * (float)var35,
                        0.34F,
                        2.67F,
                        3.71F,
                        var3 * 0.11F + (float)var35,
                        0.056F,
                        var3 * 0.21F,
                        var8 * 0.63F
                    );
                }
                break;
            case 18:
                float var25 = window(var3, 1.0F, 21.0F, var5 - 14.0F, var5);
                smoke(var0, var1, FINAL, var3, 0.71F + 1.14F * var9, var25, var4);
                vortex(var0, var1, FINAL, var3, var7, var5, 3, var4, true);

                for (int var34 = -1; var34 <= 1; var34 += 2) {
                    Matrix4f var41 = new Matrix4f(var1)
                        .translate((float)var34 * 0.28F, 1.29F, 0.33F)
                        .rotateX((float) (Math.PI / 2))
                        .rotateZ(0.39F * (float)var34);
                    silk(var0, var41, FINAL, 0.16F, 0.77F, 2.76F, 4.61F * (float)var34, var3 * 0.14F, 0.19F, var3 * 0.24F, var25);
                }
                break;
            case 19:
                Matrix4f var24 = new Matrix4f(var1).translate(0.0F, 1.26F, -0.61F - 1.01F * var9).rotateX((float) (Math.PI / 2));

                for (int var33 = 0; var33 < 3; var33++) {
                    IchigoFX.ring(var0, var24, var11, var7 - (float)(2 * var33), 11.0F, 1.49F + 0.47F * (float)var33);
                }
                break;
            case 20:
                vortex(var0, var1, var11, var3, var7, var5, 2, var4, false);
                Matrix4f var23 = new Matrix4f(var1).translate(0.0F, 1.12F, 0.0F).rotateZ(0.21F);
                if (var7 >= -3.0F) {
                    IchigoFX.cut(var0, var23, var11, var7 * 0.41F, var7 * 0.41F + 3.57F, 1.42F + var9 * 1.71F, 0.22F, window(var7, -3.0F, 1.0F, 4.0F, 16.0F));
                }
                break;
            case 21:
                for (int var22 = -1; var22 <= 1; var22 += 2) {
                    Matrix4f var32 = new Matrix4f(var1).translate(0.0F, 1.16F, -0.48F - 0.72F * var9).rotateZ((float)var22 * 0.78F);
                    float var40 = (float)var22 * (1.43F - 1.64F * var10);
                    float var44 = (float)var22 * (-0.36F + 2.17F * var9);
                    IchigoFX.arc(var0, var32, var40, var44, 1.47F + 0.96F * var9, 0.17F, 0.73F, var22 == 1 ? var11.flame() : 16772560, var8, false);
                    IchigoFX.arc(var0, var32, var40, var44, 1.47F + 0.96F * var9, 0.049F, 0.77F, 16776690, var8, false);
                    silk(
                        var0,
                        var12,
                        var22 == 1 ? var11 : CLOTH,
                        1.02F + 0.64F * var9,
                        0.07F,
                        2.09F,
                        (float)var22 * 5.3F,
                        var3 * 0.16F * (float)var22,
                        0.065F,
                        var3 * 0.29F,
                        var8 * 0.86F
                    );
                }
                break;
            case 22:
                Matrix4f var21 = new Matrix4f(var1).translate(0.31F, 1.26F, 0.13F).rotateZ(-0.29F);
                silk(var0, var21, HORN, 0.56F, 0.31F, 1.74F, 6.18F, var3 * 0.26F, 0.132F, var3 * 0.42F, var8);
                roar(var0, var1, HORN, var7 - 1.0F, var4);
                break;
            case 23:
            case 24:
                vortex(var0, var1, var11, var3, var7, var5, var2 == 24 ? 3 : 2, var4, var2 == 24);
                if (var2 == 24) {
                    roar(var0, var1, HORN, var7 + 1.0F, var4);
                }

                float var20 = window(var7, -20.0F, -7.0F, 0.29F, 9.0F);
                float var15 = 2.68F + var10 * 5.37F;

                for (int var16 = 0; var16 < 3; var16++) {
                    Matrix4f var17 = new Matrix4f(var1).translate(0.0F, 1.81F, -0.45F);
                    silk(
                        var0,
                        var17,
                        var11,
                        0.13F,
                        0.66F,
                        var15,
                        5.43F,
                        var3 * 0.24F + (float)var16 * (float) (Math.PI * 2) / 3.0F,
                        var16 == 0 ? 0.123F : 0.057F,
                        var3 * 0.27F,
                        var20
                    );
                }

                if (var7 >= 0.0F) {
                    Matrix4f var39 = new Matrix4f(var1).translate(0.0F, 1.58F, -0.68F).rotateZ((float) (Math.PI / 2));
                    float var43 = IchigoFX.sat(var7 / 6.0F);
                    float var18 = IchigoFX.sat((var7 - 3.0F) / 11.0F);
                    IchigoFX.cut(var0, var39, var11, 1.48F - 2.15F * var18, 1.48F - 2.15F * var43, 2.69F, 0.47F, var8);
                }
        }
    }

    static void screen(GuiGraphics var0, int var1, float var2, int var3, int var4, boolean var5) {
        if (var1 >= 11 && var1 <= 24) {
            float var6 = ((Double)Minecraft.getInstance().options.screenEffectScale().get()).floatValue();
            if (!(var6 < 0.01F)) {
                float var7 = (float)Release.reveal(var1);
                float var8 = var2 - var7;
                float var9 = (float)Release.length(var1);
                float var10 = IchigoFX.ease(var8 / 9.0F);
                IchigoFX.Ink var11 = tone(var1);
                float var12 = window(var2, 0.0F, var7 * 0.84F, var7 + 2.0F, var9 - 1.0F);
                float var13 = IchigoFX.pulse(var8, 11.0F);
                float var14 = var6 * (var12 * 0.36F + var13 * 0.54F) * (var1 == 11 ? 0.38F : 1.0F);
                if (!(var14 < 0.01F)) {
                    VertexConsumer var15 = var0.bufferSource().getBuffer(IchigoFX.Paint.PEN);
                    Matrix4f var16 = new Matrix4f(var0.pose().last().pose())
                        .translate((float)var3 * 0.5F, (float)var4 * 0.5F, 0.0F)
                        .scale((float)var4, (float)var4, 1.0F);
                    float var17 = (float)var3 * 0.5F / (float)var4;
                    boolean var18 = var1 == 15 || var1 == 22 || var1 == 24;

                    for (int var19 = -1; var19 <= 1; var19 += 2) {
                        float var20 = 0.0F;
                        float var21 = 0.0F;
                        float var22 = (var18 ? 0.16F : 0.0F) * window(var8, -9.0F, -2.0F, 0.5F, 7.0F);

                        for (int var23 = 0; var23 <= 42; var23++) {
                            float var24 = (float)var23 / 21.0F - 1.0F;
                            float var25 = var24 * var17;
                            float var26 = (float)var19
                                * (0.47F - 0.11F * var24 * var24 - var22 - 0.042F * var13 + 0.01F * IchigoFX.sin(var24 * 6.0F + var2 * 0.31F));
                            if (var23 > 0) {
                                IchigoFX.pt(var15, var16, var20, 0.51F * (float)var19, 0.0F, var11.dark(), var14 * 0.88F);
                                IchigoFX.pt(var15, var16, var25, 0.51F * (float)var19, 0.0F, var11.dark(), var14 * 0.88F);
                                IchigoFX.pt(var15, var16, var25, var26, 0.0F, var11.body(), var14 * 0.21F);
                                IchigoFX.pt(var15, var16, var20, var21, 0.0F, var11.body(), var14 * 0.21F);
                                if (var18 || var1 == 18) {
                                    IchigoFX.pt(var15, var16, var20, var21, 0.0F, var11.glow(), var14 * 0.61F);
                                    IchigoFX.pt(var15, var16, var25, var26, 0.0F, var11.glow(), var14 * 0.61F);
                                    IchigoFX.pt(var15, var16, var25, var26 + 0.009F * (float)var19, 0.0F, var11.edge(), var14 * 0.18F);
                                    IchigoFX.pt(var15, var16, var20, var21 + 0.009F * (float)var19, 0.0F, var11.edge(), var14 * 0.18F);
                                }
                            }

                            var20 = var25;
                            var21 = var26;
                        }

                        for (int var29 = 0; var29 < 15; var29++) {
                            float var31 = fract(IchigoFX.hash(var29 * 3 + var19) + var2 * 0.024F);
                            float var33 = var17
                                * (float)var19
                                * (0.69F + 0.26F * IchigoFX.hash(var29 + 48) + 0.05F * IchigoFX.sin(var31 * 6.0F + (float)var29));
                            float var35 = 0.55F - 1.1F * var31;
                            float var27 = 0.002F + 0.006F * IchigoFX.hash(var29 + 17);
                            float var28 = IchigoFX.sin(var31 * (float) Math.PI) * var14;
                            IchigoFX.pt(var15, var16, var33 - var27, var35, 0.0F, var11.glow(), var28);
                            IchigoFX.pt(var15, var16, var33, var35 - var27 * 1.71F, 0.0F, var11.edge(), var28);
                            IchigoFX.pt(var15, var16, var33 + var27, var35, 0.0F, var11.glow(), var28);
                            IchigoFX.pt(var15, var16, var33, var35 + var27 * 1.71F, 0.0F, var11.body(), var28);
                        }

                        if (var5 && var13 > 0.0F) {
                            float var30 = (float)var19 * (var1 == 21 ? 0.78F : 0.17F);
                            Matrix4f var32 = new Matrix4f(var16)
                                .rotateZ(var30)
                                .translate(0.0F, -0.74F * (float)var19, 0.0F)
                                .rotateX((float)var19 * (float) Math.PI / 2.0F);
                            float var34 = 0.91F + var10 * 0.53F;
                            IchigoFX.arc(var15, var32, -1.22F * (float)var19, 1.22F * (float)var19, var34, 0.024F, 0.63F, var11.glow(), var14 * var13, false);
                            IchigoFX.arc(var15, var32, -0.86F * (float)var19, 0.92F * (float)var19, var34, 0.009F, 0.72F, var11.edge(), var14 * var13, false);
                        }
                    }

                    var0.flush();
                }
            }
        }
    }
}
