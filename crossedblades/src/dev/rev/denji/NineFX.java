package dev.rev.denji;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayDeque;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

final class NineFX {
    private static final int WHITE = 16777212;
    private static final IchigoFX.Ink LIGHTNING = new IchigoFX.Ink(203338, 1202122, 1875967, 16777214, 8583679);
    private static final IchigoFX.Ink SCARLET = new IchigoFX.Ink(3998475, 10226952, 16525074, 16777215, 16734780);
    private static final IchigoFX.Ink INK = new IchigoFX.Ink(65800, 721678, 3539282, 14993919, 11166447);
    private static final IchigoFX.Ink SILK = new IchigoFX.Ink(1581106, 5461877, 9612482, 16777215, 15727871);
    private static final IchigoFX.Ink VIOLET = new IchigoFX.Ink(591385, 2688874, 9898723, 16775679, 15631865);
    private static final IchigoFX.Ink CORE = new IchigoFX.Ink(264754, 4922002, 2973402, 16777215, 10091775);
    private static final IchigoFX.Ink[] DYES = new IchigoFX.Ink[]{
        new IchigoFX.Ink(919334, 3481738, 8018152, 16118015, 11111679),
        new IchigoFX.Ink(1509674, 3215726, 7744490, 16640767, 12363263),
        new IchigoFX.Ink(262408, 3147600, 9575676, 16772863, 13535743),
        new IchigoFX.Ink(1181746, 4072854, 9070320, 16447231, 11832575),
        new IchigoFX.Ink(1123649, 6444918, 12236772, 16645631, 14937338),
        new IchigoFX.Ink(787504, 3413146, 7354608, 15919871, 10120447),
        new IchigoFX.Ink(2558521, 7618181, 11757524, 16776427, 15974655),
        new IchigoFX.Ink(1180467, 4851348, 11016186, 16771839, 12684031),
        new IchigoFX.Ink(197131, 1510961, 6892233, 16774911, 12425471)
    };
    private static final float[][] PLANES = new float[][]{
        {-0.36F, -0.44F, 0.05F, -0.88F, -1.05F, -1.28F, 0.06F},
        {0.1F, 0.25F, -0.7F, -0.95F, 0.22F, -0.64F, 0.02F},
        {-0.64F, -0.68F, 0.92F, 0.1F, -1.25F, -1.5F, 0.39F},
        {0.75F, 0.38F, -0.45F, -0.12F, -0.84F, -0.88F, -0.24F},
        {-0.15F, 0.08F, -1.32F, -0.81F, -0.35F, -1.48F, -0.12F},
        {-0.83F, -0.9F, -0.72F, 0.54F, -0.05F, -1.09F, 0.4F},
        {0.56F, -0.05F, 0.93F, -0.32F, -1.33F, -0.55F, 0.58F},
        {-0.9F, 0.11F, 0.68F, -1.08F, -0.08F, -1.48F, -0.23F},
        {-0.02F, -0.28F, -0.95F, -0.12F, 0.62F, -1.21F, 0.09F}
    };
    private static final ArrayDeque<NineFX.Contact> HITS = new ArrayDeque<>();

    private NineFX() {
    }

    static IchigoFX.Ink dye(int var0) {
        return DYES[var0 - 41];
    }

    static float tilt(int var0, Denji.Move var1, int var2) {
        int var3 = switch (var1) {
            case SLASH1 -> 0;
            case SLASH2 -> 1;
            case SLASH3, COUNTER -> 2;
            case SLASH4 -> 3;
            case SLASH5 -> 4;
            case SMASH, PLUNGE -> 5;
            case LUNGE -> 6;
            default -> var2 % 5;
        };
        return PLANES[var0 - 41][var3];
    }

    private static Matrix4f offset(Matrix4f var0, float var1, float var2, float var3) {
        return new Matrix4f(var0).translate(var1, var2, var3);
    }

    private static Matrix4f around(Matrix4f var0, float var1, float var2, float var3) {
        return new Matrix4f(var0).rotateY(-var1).translate(var2, var3, 0.0F);
    }

    private static float smooth(float var0) {
        var0 = IchigoFX.sat(var0);
        return var0 * var0 * (3.0F - 2.0F * var0);
    }

    static void spark(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4) {
        if (!(var4 < 0.01F) && !(var3 < 0.005F)) {
            for (int var5 = 0; var5 < 8; var5++) {
                float var6 = (float)var5 * (float) Math.PI / 4.0F;
                float var7 = var3 * (var5 % 2 == 0 ? 1.0F : 0.37F);
                IchigoFX.line(
                    var0,
                    var1,
                    0.0F,
                    0.0F,
                    0.0F,
                    IchigoFX.cos(var6) * var7,
                    IchigoFX.sin(var6) * var7,
                    0.0F,
                    var3 * 0.132F,
                    var2.flame(),
                    var2.glow(),
                    var4 * 0.5F
                );
                IchigoFX.line(
                    var0, var1, 0.0F, 0.0F, 0.0F, IchigoFX.cos(var6) * var7, IchigoFX.sin(var6) * var7, 0.0F, var3 * 0.046F, var2.edge(), 16777212, var4
                );
            }
        }
    }

    static void spiral(
        VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10
    ) {
        if (!(var10 < 0.01F)) {
            int var11 = Math.min(36, 9 + (int)(Math.abs(var4) * 2.0F));
            float var12 = IchigoFX.cos(var3) * var5;
            float var13 = var7;
            float var14 = IchigoFX.sin(var3) * var5;
            float var15 = 0.0F;

            for (int var16 = 1; var16 <= var11; var16++) {
                float var17 = (float)var16 / (float)var11;
                float var18 = var3 + var4 * var17;
                float var19 = var5 + (var6 - var5) * var17;
                float var20 = var19 * IchigoFX.cos(var18);
                float var21 = var7 + (var8 - var7) * var17;
                float var22 = var19 * IchigoFX.sin(var18);
                float var23 = var9 * IchigoFX.sin((float) Math.PI * var17) * (0.5F + var17);
                IchigoFX.pt(var0, var1, var12, var13 - var15, var14, var2.dark(), 0.19F * var10);
                IchigoFX.pt(var0, var1, var12, var13 + var15, var14, var2.glow(), 0.94F * var10);
                IchigoFX.pt(var0, var1, var20, var21 + var23, var22, var2.glow(), 0.94F * var10);
                IchigoFX.pt(var0, var1, var20, var21 - var23, var22, var2.body(), 0.26F * var10);
                MirrorFX.wire(var0, var1, var12, var13 + var15, var14, var20, var21 + var23, var22, 0.17F * var23, var2.glow(), var2.edge(), var10);
                var12 = var20;
                var13 = var21;
                var14 = var22;
                var15 = var23;
            }
        }
    }

    static void bolt(
        VertexConsumer var0,
        Matrix4f var1,
        IchigoFX.Ink var2,
        float var3,
        float var4,
        float var5,
        float var6,
        float var7,
        float var8,
        int var9,
        float var10,
        float var11
    ) {
        if (!(var11 < 0.01F)) {
            float var12 = var6 - var3;
            float var13 = var7 - var4;
            float var14 = var8 - var5;
            float var15 = (float)Math.sqrt((double)(var12 * var12 + var13 * var13 + var14 * var14));
            if (!(var15 < 0.12F)) {
                int var16 = Math.min(19, 4 + (int)(var15 * 1.22F));
                float var17 = var3;
                float var18 = var4;
                float var19 = var5;

                for (int var20 = 1; var20 <= var16; var20++) {
                    float var21 = (float)var20 / (float)var16;
                    float var22 = var20 == var16 ? 0.0F : Math.min(1.0F, var15 * 0.13F) * (0.6F + 0.4F * IchigoFX.sin((float) Math.PI * var21));
                    int var23 = var9 + var20 * 31;
                    float var24 = var3 + var12 * var21 + var22 * (IchigoFX.hash(var23) - 0.5F);
                    float var25 = var4 + var13 * var21 + var22 * (IchigoFX.hash(var23 + 2) - 0.5F);
                    float var26 = var5 + var14 * var21 + var22 * (IchigoFX.hash(var23 + 4) - 0.5F);
                    MirrorFX.wire(var0, var1, var17, var18, var19, var24, var25, var26, var10 * 3.7F, var2.flame(), var2.glow(), var11 * 0.24F);
                    MirrorFX.wire(var0, var1, var17, var18, var19, var24, var25, var26, var10, var2.glow(), 16777212, var11);
                    MirrorFX.wire(var0, var1, var17, var18, var19, var24, var25, var26, var10 * 0.42F, var2.edge(), 16777212, var11);
                    if (var20 % 4 == 1 && var20 < var16) {
                        float var27 = (IchigoFX.hash(var23 + 7) - 0.5F) * 2.0F * var22;
                        float var28 = (IchigoFX.hash(var23 + 8) - 0.5F) * 2.0F * var22;
                        MirrorFX.wire(
                            var0,
                            var1,
                            var24,
                            var25,
                            var26,
                            var24 + var27,
                            var25 + var13 * 0.09F,
                            var26 + var28,
                            var10 * 0.43F,
                            var2.glow(),
                            var2.edge(),
                            var11
                        );
                        IchigoFX.line(
                            var0,
                            var1,
                            var24 + var27 * 0.78F,
                            var25 + var13 * 0.19F,
                            var26 + var28 * 1.34F,
                            -var27 * 0.22F,
                            var13 * 0.1F,
                            var28 * 0.34F,
                            var10 * 0.74F,
                            var2.glow(),
                            16777212,
                            var11
                        );
                    }

                    var17 = var24;
                    var18 = var25;
                    var19 = var26;
                }
            }
        }
    }

    private static void nucleus(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5) {
        if (!(var4 < 0.005F) && !(var3 < 0.01F)) {
            Matrix4f var6 = new Matrix4f(var1).rotateZ(0.31F * var5);
            int var7 = 23;

            for (int var8 = 0; var8 < var7; var8++) {
                float var9 = (float)var8 * (float) (Math.PI * 2) / (float)var7;
                float var10 = (float)(var8 + 1) * (float) (Math.PI * 2) / (float)var7;
                float var11 = var3 * IchigoFX.cos(var9);
                float var12 = var3 * IchigoFX.sin(var9);
                float var13 = var3 * IchigoFX.cos(var10);
                float var14 = var3 * IchigoFX.sin(var10);
                IchigoFX.pt(var0, var6, 0.0F, 0.0F, 0.21F * var3, var2.edge(), var4);
                IchigoFX.pt(var0, var6, var11, var12, 0.0F, var2.body(), var4);
                IchigoFX.pt(var0, var6, var13, var14, 0.0F, var2.flame(), var4);
                IchigoFX.pt(var0, var6, 0.0F, 0.0F, 0.21F * var3, 16777212, var4);
                IchigoFX.pt(var0, var6, var11, var12, 0.0F, var2.glow(), var4);
                IchigoFX.pt(var0, var6, var13, var14, 0.0F, var2.glow(), var4);
                IchigoFX.pt(var0, var6, var13 * 1.57F, var14 * 1.57F, 0.0F, var2.flame(), 0.0F);
                IchigoFX.pt(var0, var6, var11 * 1.57F, var12 * 1.57F, 0.0F, var2.flame(), 0.0F);
                MirrorFX.wire(var0, var6, var11, var12, 0.0F, var13, var14, 0.0F, 0.048F * var3, var2.glow(), var2.edge(), var4);
                if (var8 % 4 == 0) {
                    float var15 = var9 + 0.56F;
                    IchigoFX.line(
                        var0,
                        var6,
                        var11,
                        var12,
                        0.0F,
                        var3 * 1.64F * IchigoFX.cos(var15),
                        var3 * 1.64F * IchigoFX.sin(var15),
                        0.0F,
                        var3 * 0.25F,
                        var2.body(),
                        var2.glow(),
                        var4 * 0.78F
                    );
                }
            }

            spark(var0, var6, var2, var3 * 0.93F, var4);
        }
    }

    static void rod(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5) {
        if (!(var4 < 0.01F) && !(var3 < 0.01F) && !(var5 < 0.01F)) {
            for (int var6 = 0; var6 < 4; var6++) {
                float var7 = var6 < 2 ? var3 : -var3;
                float var8 = var6 != 1 && var6 != 2 ? -var3 : var3;
                float var9 = -var8;
                IchigoFX.pt(var0, var1, var7, 0.0F, var8, var2.edge(), var5);
                IchigoFX.pt(var0, var1, var9, 0.0F, var7, 16777212, var5);
                IchigoFX.pt(var0, var1, var9, var4, var7, var2.glow(), var5 * 0.35F);
                IchigoFX.pt(var0, var1, var7, var4, var8, var2.body(), var5 * 0.19F);
                MirrorFX.wire(var0, var1, var7, 0.0F, var8, var7, var4, var8, 0.083F * var3, var2.edge(), var2.glow(), var5);
                MirrorFX.wire(var0, var1, var7, 0.0F, var8, var9, 0.0F, var7, 0.096F * var3, 16777212, var2.edge(), var5);
            }

            IchigoFX.pt(var0, var1, var3, 0.0F, -var3, 16777212, var5);
            IchigoFX.pt(var0, var1, var3, 0.0F, var3, var2.edge(), var5);
            IchigoFX.pt(var0, var1, -var3, 0.0F, var3, 16777212, var5);
            IchigoFX.pt(var0, var1, -var3, 0.0F, -var3, var2.edge(), var5);
            IchigoFX.line(var0, var1, 0.0F, 0.0F, 0.0F, 0.0F, -var4, 0.0F, 0.73F * var3, var2.flame(), 16777212, var5);
        }
    }

    static void bindLight(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6) {
        float var7 = IchigoFX.ease(var3 / (var4 * 0.75F));
        float var8 = smooth((var3 - var4 + 3.0F) / 3.0F);
        float var9 = IchigoFX.sat(var3 / 3.0F) * IchigoFX.sat((var4 + 8.0F - var3) * 0.23F) * var6;
        float var10 = (var5 - 0.19F) * (1.0F - var8) + 0.19F;
        if (!(var9 < 0.01F)) {
            for (int var11 = 0; var11 < 6; var11++) {
                float var12 = (float)var11 * (float) (Math.PI * 2) / 6.0F + 0.69F * (1.0F - var7);
                Matrix4f var13 = around(var1, var12, var10, 1.01F + 0.08F * IchigoFX.sin((float)var11 * (float) Math.PI / 3.0F))
                    .rotateZ((float) (-Math.PI / 2));
                rod(var0, var13, var2, 0.168F * var7, var7 * var5 * 0.71F, var9);
                if (var3 >= var4) {
                    spark(var0, var13, var2, IchigoFX.pulse(var3 - var4, 5.0F), var9);
                }
            }
        }
    }

    static void coffin(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, boolean var6, boolean var7) {
        float var8 = var3 - (float)(var7 ? 20 : 26);
        float var9 = smooth((var3 - 2.0F) / 14.0F);
        float var10 = smooth((var3 - 13.0F) / 6.0F);
        float var11 = smooth((var8 + 4.0F) / 4.0F);
        float var12 = var7 ? 34.0F : 30.0F;
        float var13 = ((var7 ? 9.42F : 6.68F) * var9 + 0.29F) * (1.0F - smooth((var3 - var12) / 6.0F));
        float var14 = var4 * 0.68F;
        float var15 = smooth((var3 - var12) / 6.0F);
        float var16 = (var6 ? 0.11F : 0.99F) * var5;
        Matrix4f var17 = new Matrix4f(var1).rotateY(0.39F);

        for (int var18 = 0; var18 < 4; var18++) {
            Matrix4f var19 = new Matrix4f(var17).rotateY((float)var18 * (float) Math.PI / 2.0F).translate(0.0F, 0.0F, var14 + var15 * 1.2F);

            for (int var20 = 0; var20 < 9; var20++) {
                float var21 = var14 * ((float)(2 * var20) / 9.0F - 1.0F);
                float var22 = var21 + var14 * 2.0F / 9.0F;
                float var23 = var13 * (0.94F + 0.06F * var10 + 0.071F * (1.0F - var10) * IchigoFX.sin((float)(7 * var20)));
                if (var20 % 2 == 0) {
                    var23 += 0.38F * (1.0F - var10) * var9;
                }

                IchigoFX.pt(var0, var19, var21, 0.0F, 0.0F, 393742, var16);
                IchigoFX.pt(var0, var19, var22, 0.0F, 0.0F, 1115683, var16);
                IchigoFX.pt(var0, var19, var22, var23, 0.0F, 1444899, var16);
                IchigoFX.pt(var0, var19, var21, var23, 0.0F, 327948, var16);
                MirrorFX.wire(var0, var19, var21, 0.0F, 0.018F, var21, var23, 0.018F, 0.016F, var2.body(), var2.flame(), var5 * 0.44F);
                if ((var20 & 1) == 1) {
                    float var24 = var21 + 0.11F * var14;
                    float var25 = var13 * (var20 != 3 && var20 != 5 ? 0.25F : 0.35F);
                    MirrorFX.wire(var0, var19, var24, var23 - 0.03F, 0.01F, var24, var23 - var25, 0.01F, 0.107F, var2.body(), 327688, var5);
                    MirrorFX.wire(
                        var0,
                        var19,
                        var24 - 0.25F,
                        var23 - var25 * 0.65F,
                        0.01F,
                        var24 + 0.25F,
                        var23 - var25 * 0.65F,
                        0.01F,
                        0.051F,
                        var2.flame(),
                        var2.body(),
                        var5
                    );
                }
            }

            MirrorFX.edge(var0, var19, var2, -var14, 0.0F, 0.0F, -var14, var13, 0.0F, 0.027F, var5);
            MirrorFX.edge(var0, var19, var2, -var14, var13, 0.0F, var14, var13, 0.0F, 0.033F, var5);

            for (int var32 = -1; var32 <= 1; var32++) {
                float var33 = (float)var32 * var14 * 0.65F;
                float var34 = (var32 == 0 ? 1.31F : 0.79F) * var9;
                Matrix4f var35 = offset(var19, var33, var13, 0.015F);
                MirrorFX.wire(var0, var35, 0.0F, 0.0F, 0.0F, 0.0F, var34, 0.0F, 0.098F, 196620, var2.body(), var5);
                MirrorFX.wire(var0, var35, -0.31F, var34 * 0.71F, 0.0F, 0.31F, var34 * 0.71F, 0.0F, 0.063F, 262153, 1508913, var5);
                MirrorFX.wire(var0, var35, -0.28F, var34 * 0.72F, 0.0F, 0.29F, var34 * 0.72F, 0.0F, 0.016F, var2.glow(), var2.edge(), var5);
                if (!(var3 < 12.0F)) {
                    float var36 = var7 ? (float)(var32 < 0 ? 20 : (var32 == 0 ? 26 : 30 + var18 % 2 * 4)) : 26.0F;
                    var11 = smooth((var3 - var36 + 3.6F) / 3.6F);
                    float var37 = (0.32F + (float)var32 * 0.18F + (float)var18 * 0.07F) * var13;
                    Matrix4f var26 = offset(var19, var33, var37, 3.75F - var11 * 5.73F).rotateX((float) (Math.PI / 2) + 0.18F * (float)var32);
                    float var27 = var5 * IchigoFX.ease((var3 - 12.0F - (float)var32) / 6.0F);
                    spear(var0, var26, var2, 0.132F, 4.8F, var27);
                    if (var3 >= var36 && var3 - var36 < 5.0F) {
                        spark(var0, offset(var19, var33, var37, 0.07F), var2, 1.66F * IchigoFX.pulse(var3 - var36, 5.0F), var5);
                        bolt(var0, var19, var2, var33, var37, 0.0F, var33 - 0.27F, var13, 0.1F, 142 + var32 * 61 + var18, 0.047F, var5);
                    }
                }
            }
        }

        if (var10 > 0.01F) {
            float var29 = var14 * var10;
            IchigoFX.pt(var0, var17, -var29, var13, -var29, var2.dark(), var16);
            IchigoFX.pt(var0, var17, -var29, var13, var29, 525069, var16);
            IchigoFX.pt(var0, var17, var29, var13, var29, var2.body(), var16);
            IchigoFX.pt(var0, var17, var29, var13, -var29, var2.dark(), var16);
        }

        for (int var30 = 14; var30 <= (var7 ? 34 : 26); var30 += var30 < 26 ? 6 : 4) {
            float var31 = var3 - (float)var30;
            if (var31 >= 0.0F && var31 < 5.0F) {
                rift(var0, var17, var2, var31, var14 * 1.8F, var5 * 0.84F, 14);
            }
        }

        if (var3 >= var12) {
            plumes(var0, var17, var2, var3 - var12, var14 * 1.2F, 5.0F, 27, var5, 1.0F);
        }
    }

    private static void spear(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5) {
        MirrorFX.wire(var0, var1, 0.0F, 0.21F, 0.0F, 0.0F, var4, 0.0F, var3 * 1.45F, var2.glow(), var2.flame(), var5);
        MirrorFX.wire(var0, var1, 0.0F, 0.16F, 0.0F, 0.0F, var4, 0.0F, var3, 131334, 721424, var5);
        MirrorFX.wire(var0, var1, -0.54F, var4 * 0.78F, 0.0F, 0.54F, var4 * 0.78F, 0.0F, var3 * 0.8F, 525073, var2.body(), var5);
        IchigoFX.line(var0, var1, 0.0F, -0.58F, 0.0F, 0.0F, -1.15F, 0.0F, var3 * 1.72F, var2.dark(), 524561, var5);
    }

    static void clear() {
        HITS.clear();
    }

    static void hit(Denji.Impact var0, int var1, long var2) {
        if (Nine.is(var1)) {
            if (HITS.size() >= 48) {
                HITS.removeFirst();
            }

            HITS.addLast(new NineFX.Contact(var0, var1, var2));
        }
    }

    static void impacts(Matrix4f var0, Vec3 var1, Denji.State var2, long var3, float var5) {
        if (!HITS.isEmpty()) {
            while (!HITS.isEmpty() && (var3 - HITS.peekFirst().tick >= 8L || var3 < HITS.peekFirst().tick)) {
                HITS.removeFirst();
            }

            VertexConsumer var6 = null;
            Vec3 var7 = null;
            if (var2.move() == Denji.Move.SIGNATURE && var2.form() == 46) {
                for (NineFX.Contact var9 : HITS) {
                    Denji.Impact var10 = var9.event;
                    if (var10.actor() == var2.entity() && var10.target() == var2.target() && var9.form == 46) {
                        var7 = var10.position();
                    }
                }
            }

            for (NineFX.Contact var19 : HITS) {
                Denji.Impact var20 = var19.event;
                if (var20.actor() == var2.entity()) {
                    Vec3 var11 = var20.position().subtract(var1);
                    if (!(var11.lengthSqr() > 4096.0) && !(var11.lengthSqr() < 0.08)) {
                        float var12 = (float)(var3 - var19.tick) + var5;
                        if (!(var12 < 0.0F) && !(var12 >= 8.0F)) {
                            float var13 = IchigoFX.sat((8.0F - var12) * 0.22F) * IchigoFX.sat((float)var11.lengthSqr() * 0.8F);
                            if (var6 == null) {
                                var6 = IchigoFX.Paint.WORLD.getBuffer(IchigoFX.Paint.PEN);
                            }

                            IchigoFX.Ink var14 = dye(var19.form);
                            Matrix4f var15 = offset(var0, (float)var11.x, (float)var11.y, (float)var11.z);
                            if (var7 != null && var19.form == 46 && var20.target() != var2.target()) {
                                Vec3 var16 = var7.subtract(var20.position());
                                if (var16.lengthSqr() < 64.0) {
                                    bolt(
                                        var6,
                                        var15,
                                        var14,
                                        0.0F,
                                        0.0F,
                                        0.0F,
                                        (float)var16.x,
                                        (float)var16.y,
                                        (float)var16.z,
                                        var20.seed() + 9 * (int)var12,
                                        0.065F,
                                        var13
                                    );
                                }

                                var7 = var20.position();
                            }

                            var15.rotateY((float)Math.atan2(var11.x, var11.z)).rotateX((float)(-Math.asin(var11.y / var11.length())));
                            float var21 = 0.43F + 0.18F * (float)Math.min(var20.power(), 4);
                            var15.rotateZ(0.63F + (float)(var20.seed() & 3) * 1.32F);
                            spark(var6, var15, var14, var21 * 2.4F * IchigoFX.pulse(var12, 5.0F), var13);
                            float var17 = var21 * (0.22F + IchigoFX.ease(var12 / 4.0F));
                            IchigoFX.line(var6, var15, var17, 0.08F, 0.0F, var17 * 2.0F, 0.16F, 0.0F, 0.095F * var13, var14.body(), var14.glow(), var13);
                            MirrorFX.wire(var6, var15, -var17, -0.08F, 0.0F, var17, 0.08F, 0.0F, 0.023F * var13, var14.edge(), 16777212, var13);
                            IchigoFX.spray(var6, var15, var14, var12, var21 * 2.0F, 11, var20.seed());
                            if (var20.power() >= 3) {
                                IchigoFX.line(var6, var15, 0.0F, 2.0F * var17, 0.0F, 0.0F, 3.4F * var17, 0.0F, 0.069F * var13, var14.glow(), 16777212, var13);
                                spark(var6, new Matrix4f(var15).rotateZ(0.46F), var14, 2.1F * IchigoFX.pulse(var12, 4.0F), var13);
                            }
                        }
                    }
                }
            }

            if (var6 != null) {
                IchigoFX.Paint.WORLD.endBatch(IchigoFX.Paint.PEN);
            }
        }
    }

    static float stop(Denji.State var0, LivingEntity var1, Vec3 var2, float var3) {
        long var4 = var1.level().getGameTime();

        for (NineFX.Contact var7 : HITS) {
            if (var7.form == 48 && var7.event.actor() == var0.entity() && var4 - var7.tick >= 0L && var4 - var7.tick <= 9L) {
                var3 = Math.min(var3, (float)var2.distanceTo(var7.event.position()));
            }
        }

        return var3;
    }

    private static float gate(float var0, float var1, float var2, float var3, float var4) {
        return smooth((var0 - var1) / (var2 - var1)) * smooth((var4 - var0) / (var4 - var3));
    }

    private static void plumes(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, int var6, float var7, float var8) {
        if (!(var7 < 0.005F) && !(var5 < 0.02F) && !(var4 < 0.02F)) {
            for (int var9 = 0; var9 < var6; var9++) {
                float var10 = (float)var9 * 2.39996F + 0.12F * IchigoFX.sin(var3 * 0.09F + (float)var9);
                float var11 = 0.07F + 0.04F * IchigoFX.hash(var9 * 43 + 11);
                float var12 = (var3 * var11 + IchigoFX.hash(var9 * 27)) % 1.0F;
                if (var12 < 0.0F) {
                    var12++;
                }

                float var13 = 0.5F * var4 * (0.66F + IchigoFX.hash(var9 * 41 + 2));
                float var14 = 0.6F + 0.42F * IchigoFX.hash(var9 * 71 + 12);
                float var15 = var5 * var14;
                float var16 = var7 * (0.32F + 0.68F * IchigoFX.sin(var12 * (float) Math.PI));
                float var17 = (0.06F + 0.17F * IchigoFX.hash(var9 + 104)) * Math.min(2.0F, var4);
                float var18 = IchigoFX.cos(var10);
                float var19 = IchigoFX.sin(var10);
                float var20 = IchigoFX.sin(4.0F * var12 + (float)var9) * 0.16F;
                float var21 = var13 * var18;
                float var22 = var13 * var19;
                float var23 = 0.04F;

                for (int var24 = 1; var24 <= 5; var24++) {
                    float var25 = (float)var24 * 0.2F;
                    float var26 = var13 + var8 * var25 * var25 + var13 * 0.15F * IchigoFX.sin(5.3F * var25 + (float)var9 + var3 * 0.33F);
                    float var27 = var15 * var25 * (0.53F + 0.47F * var12);
                    float var28 = var18 * var26 - var19 * var25 * var20;
                    float var29 = var19 * var26 + var18 * var25 * var20;
                    float var30 = var17 * (1.0F - var25 + 0.2F);
                    float var31 = var17 * (1.0F - var25);
                    IchigoFX.pt(var0, var1, var21 + var19 * var30, var23, var22 - var18 * var30, var2.body(), var16 * (1.1F - var25) * 0.28F);
                    IchigoFX.pt(var0, var1, var21 - var19 * var30, var23, var22 + var18 * var30, var2.flame(), var16 * (1.1F - var25) * 0.63F);
                    IchigoFX.pt(var0, var1, var28 - var19 * var31, var27, var29 + var18 * var31, var2.glow(), var16 * (1.0F - var25) * 0.61F);
                    IchigoFX.pt(var0, var1, var28 + var19 * var31, var27, var29 - var18 * var31, var2.body(), var16 * (1.0F - var25) * 0.15F);
                    if (var9 % 3 == 0) {
                        MirrorFX.wire(
                            var0, var1, var21, var23, var22, var28, var27, var29, 0.013F + var30 * 0.05F, var2.glow(), var2.edge(), var16 * (1.14F - var25)
                        );
                    }

                    var21 = var28;
                    var23 = var27;
                    var22 = var29;
                }

                ystroke(var0, var1, var2, var21, var23, var22, 0.03F + var18 * 0.08F, var15 * 0.29F, 0.04F * var19, var17 * 0.082F, var16);
            }
        }
    }

    private static void ystroke(
        VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10
    ) {
        IchigoFX.line(var0, var1, var3, var4, var5, var6, var7, var8, var9 * 2.35F, var2.body(), var2.flame(), var10 * 0.68F);
        IchigoFX.line(var0, var1, var3, var4, var5, var6, var7, var8, var9, var2.glow(), var2.edge(), var10);
    }

    static void rift(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, int var6) {
        if (!(var3 < 0.0F) && !(var3 >= 12.0F) && !(var5 < 0.01F)) {
            float var7 = var4 * IchigoFX.ease(var3 / 4.2F);
            float var8 = var5 * IchigoFX.sat((12.0F - var3) * 0.18F);
            if (!(var7 < 0.04F)) {
                for (int var9 = 0; var9 < var6; var9++) {
                    float var10 = (float)var9 * 2.39996F;
                    float var11 = var7 * (0.55F + IchigoFX.hash(9 * var9 + 9) * 0.55F);
                    float var12 = 0.0F;
                    float var13 = 0.0F;

                    for (int var14 = 1; var14 <= 4; var14++) {
                        float var15 = 0.25F * (float)var14;
                        float var16 = 0.09F * (1.2F - var15);
                        float var17 = var10 + 0.39F * (IchigoFX.hash(var9 * 29 + var14) - 0.5F);
                        float var18 = var11 * var15 * IchigoFX.cos(var17);
                        float var19 = var11 * var15 * IchigoFX.sin(var17);
                        MirrorFX.wire(var0, var1, var12, 0.049F, var13, var18, 0.049F, var19, var16, var2.dark(), var2.body(), var8);
                        MirrorFX.wire(var0, var1, var12, 0.057F, var13, var18, 0.057F, var19, var16 * 0.36F, var2.glow(), var2.edge(), var8);
                        if (var14 == 2) {
                            float var20 = var11 * 0.27F;
                            IchigoFX.line(
                                var0,
                                var1,
                                var12 + var20 * IchigoFX.cos(var10 - 0.71F),
                                0.059F,
                                var13 + var20 * IchigoFX.sin(var10 - 0.71F),
                                var20 * IchigoFX.cos(var10 - 0.71F),
                                0.0F,
                                var20 * IchigoFX.sin(var10 - 0.71F),
                                var16 * 0.78F,
                                var2.body(),
                                var2.flame(),
                                var8
                            );
                        }

                        var12 = var18;
                        var13 = var19;
                    }

                    float var21 = 0.25F + 1.8F * IchigoFX.hash(var9 * 37 + 33);
                    ystroke(
                        var0,
                        var1,
                        var2,
                        var12,
                        var21 * IchigoFX.pulse(Math.max(var3 - 2.0F, 0.0F), 7.0F),
                        var13,
                        var12 * 0.044F,
                        var21 * 0.51F,
                        var13 * 0.044F,
                        0.063F,
                        var8
                    );
                }
            }
        }
    }

    static void orb(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, boolean var5) {
        if (!(var3 <= 0.001F) && !(var4 < 0.01F)) {
            int var6 = 12;

            for (int var7 = 0; var7 < 6; var7++) {
                float var8 = (float) Math.PI * ((float)var7 / 6.0F - 0.5F);
                float var9 = var8 + (float) (Math.PI / 6);
                float var10 = IchigoFX.sin(var8) * var3;
                float var11 = IchigoFX.sin(var9) * var3;
                float var12 = IchigoFX.cos(var8) * var3;
                float var13 = IchigoFX.cos(var9) * var3;
                int var14 = var5
                    ? IchigoFX.mix(var2.dark(), var2.body(), IchigoFX.sat((float)(var7 - 2) * 0.2F))
                    : IchigoFX.mix(var2.flame(), var2.edge(), 0.3F + 0.13F * (float)var7);
                int var15 = var5
                    ? IchigoFX.mix(var2.body(), var2.flame(), IchigoFX.sat((float)(var7 - 3) * 0.26F))
                    : IchigoFX.mix(var2.glow(), 16777212, 0.18F + 0.14F * (float)var7);

                for (int var16 = 0; var16 < var6; var16++) {
                    float var17 = (float)var16 * (float) (Math.PI * 2) / (float)var6;
                    float var18 = (float)(var16 + 1) * (float) (Math.PI * 2) / (float)var6;
                    float var19 = IchigoFX.cos(var17);
                    float var20 = IchigoFX.sin(var17);
                    float var21 = IchigoFX.cos(var18);
                    float var22 = IchigoFX.sin(var18);
                    IchigoFX.pt(var0, var1, var19 * var12, var10, var20 * var12, var14, var4);
                    IchigoFX.pt(var0, var1, var21 * var12, var10, var22 * var12, var14, var4);
                    IchigoFX.pt(var0, var1, var21 * var13, var11, var22 * var13, var15, var4);
                    IchigoFX.pt(var0, var1, var19 * var13, var11, var20 * var13, var15, var4);
                }
            }

            for (int var23 = 0; var23 < 19; var23++) {
                float var24 = (float)var23 * 2.39996F;
                float var25 = (float)(var23 - 9) * 0.103F;
                float var26 = (float)Math.sqrt((double)Math.max(0.0F, 1.0F - var25 * var25));
                float var27 = var26 * IchigoFX.cos(var24) * var3;
                float var28 = var25 * var3;
                float var29 = var26 * IchigoFX.sin(var24) * var3;
                IchigoFX.line(
                    var0,
                    var1,
                    var27 * 1.48F,
                    var28 * 1.48F,
                    var29 * 1.48F,
                    var27 * 0.72F,
                    var28 * 0.72F,
                    var29 * 0.72F,
                    var3 * 0.31F,
                    var2.flame(),
                    var2.glow(),
                    0.18F * var4
                );
            }
        }
    }

    static void fire(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5) {
        if (!(var5 < 0.01F) && !(var4 < 0.005F)) {
            orb(var0, var1, var2, var4 * 0.57F, var5 * 0.84F, false);

            for (int var6 = 0; var6 < 18; var6++) {
                float var7 = (float)var6 * 2.39996F;
                float var8 = 0.24F + 0.67F * IchigoFX.hash(var6 + 1);
                float var9 = 0.5F + 0.5F * IchigoFX.sin(0.93F * var3 + (float)(var6 * 17));
                float var10 = var4 * IchigoFX.cos(var7) * var8;
                float var11 = var4 * IchigoFX.sin(var7) * var8;
                float var12 = var4 * (var8 + var9 * 0.64F);
                float var13 = var10 * 0.38F + 0.31F * var4 * IchigoFX.sin(var3 * 0.54F + (float)var6);
                float var14 = var4 * (1.0F + var8 + var9 * 0.68F);
                float var15 = var11 * 0.41F;
                IchigoFX.line(var0, var1, var10 + var13, var12, var11 + var15, var13, var14, var15, var4 * 0.27F, var2.body(), var2.flame(), var5 * 0.56F);
                IchigoFX.line(
                    var0,
                    var1,
                    var10 + var13 * 0.75F,
                    var12 * 0.82F,
                    var11 + var15 * 0.75F,
                    var13 * 0.76F,
                    var14 * 0.88F,
                    var15 * 0.76F,
                    var4 * 0.165F,
                    var2.flame(),
                    var2.glow(),
                    var5 * 0.88F
                );
                IchigoFX.line(
                    var0, var1, var10, var12 * 0.7F, var11, var13 * 0.37F, var14 * 0.83F, var15 * 0.34F, var4 * 0.075F, var2.glow(), 16777212, var5 * 0.86F
                );
            }
        }
    }

    private static void slash(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6) {
        if (!(var3 < -3.0F) && !(var3 > 7.0F) && !(var6 < 0.01F)) {
            Matrix4f var7 = offset(var1, 0.0F, 1.07F, 0.0F).rotateZ(var5);
            float var8 = smooth((var3 + 3.0F) / 4.0F);
            float var9 = IchigoFX.ease(Math.max(0.0F, var3) / 7.0F);
            float var10 = var4 * (2.0F * var8 - 1.0F);
            float var11 = 0.06F * var4;
            float var12 = -0.09F;
            float var13 = var4 * (0.012F + 0.029F * IchigoFX.pulse(var3, 5.0F));
            float var14 = var6 * gate(var3, -3.0F, -1.0F, 2.0F, 7.0F);
            MirrorFX.wire(var0, var7, -var4, -var11, var12, var10, var11, var12, var13 * 3.0F, var2.dark(), var2.flame(), var14 * 0.53F);
            MirrorFX.wire(var0, var7, -var4, -var11, var12, var10, var11, var12, var13, var2.glow(), 16777212, var14);
            if (var3 < 2.0F) {
                spark(var0, offset(var7, var10, var11, var12), var2, var13 * 6.0F, var14);
            }

            if (var3 >= 0.0F) {
                for (int var15 = -1; var15 < 2; var15 += 2) {
                    IchigoFX.line(
                        var0,
                        var7,
                        (float)var15 * var4 * (1.0F + 0.24F * var9),
                        (float)var15 * (var11 + 0.28F * var9),
                        var12,
                        (float)var15 * var4,
                        (float)var15 * (var11 + 0.2F * var9),
                        var12,
                        var13 * 0.47F,
                        var2.flame(),
                        var2.edge(),
                        var14
                    );
                }
            }
        }
    }

    static void step(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, int var3, float var4, float var5, Vec3 var6, boolean var7) {
        float var8 = gate(var4, 0.0F, 2.0F, 6.0F, var5) * (var7 ? 0.38F : 0.9F);
        if (!(var8 < 0.01F)) {
            float var9 = (float)(-var6.x);
            float var10 = (float)(-var6.y);
            float var11 = (float)(-var6.z);
            if (!(var9 * var9 + var10 * var10 + var11 * var11 < 0.013F)) {
                for (int var12 = 0; var12 < 18; var12++) {
                    float var13 = IchigoFX.hash(var12 * 709 + 11);
                    float var14 = IchigoFX.hash(var12 * 12 + 87);
                    float var15 = (var13 - 0.5F) * 1.16F;
                    float var16 = 0.08F + 1.78F * var14;
                    float var17 = (IchigoFX.hash(9 * var12) - 0.5F) * 0.95F;
                    float var18 = IchigoFX.sat(var4 / var5);
                    float var19 = 0.9F * (1.0F - var18) * (0.5F + var14);
                    ystroke(
                        var0,
                        var1,
                        var2,
                        var15,
                        var16,
                        var17,
                        -var9 * var19,
                        -var10 * var19 + 0.16F * (var14 - 0.5F),
                        -var11 * var19,
                        0.014F + var13 * 0.033F,
                        var8
                    );
                }

                if (var3 == 42) {
                    slash(var0, offset(var1, var9, var10, var11), SILK, var4 - 3.0F, 0.97F, -0.13F, var8 * 0.78F);
                }
            }
        }
    }

    static void guard(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, int var3, float var4, Denji.Move var5, boolean var6) {
        boolean var7 = var5 == Denji.Move.PARRY;
        float var8 = var7 ? IchigoFX.sat((11.0F - var4) * 0.2F) : 0.52F + 0.13F * IchigoFX.sin(var4 * 0.33F);
        if (var6) {
            var8 *= 0.43F;
        }

        if (var3 <= 44 && var3 != 43) {
            Matrix4f var9 = offset(var1, 0.05F, 1.14F, -0.68F).rotateZ(-0.55F);
            MirrorFX.wire(var0, var9, 0.0F, -0.59F, 0.0F, 0.0F, 1.24F, 0.0F, 0.035F, var2.glow(), 16777212, var8);
            spark(var0, offset(var9, 0.0F, 0.26F + 0.5F * IchigoFX.sin(0.38F * var4), 0.0F), SILK, 0.32F, var8);
        } else {
            plumes(var0, var1, var2, var4, 0.83F, 2.01F, 9, var8, 0.14F);
        }

        if (var7) {
            slash(var0, offset(var1, 0.0F, 0.26F, -0.98F), var2, var4 - 1.0F, 1.83F, 0.26F, var8);
            IchigoFX.spray(var0, offset(var1, 0.0F, 1.22F, -1.0F), IchigoFX.GOLD, var4, 1.5F, 15, 41);
        }
    }

    static void pressure(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, boolean var4, float var5, int var6, boolean var7) {
        float var8 = gate(var3, -3.0F, -0.7F, 1.3F, 6.0F) * (var7 ? 0.51F : 1.0F);
        float var9 = IchigoFX.ease((var3 + 3.0F) / 3.0F);
        float var10 = IchigoFX.ease(var3 / 5.0F);
        Matrix4f var11 = offset(var1, var5 * (0.52F - 0.31F * var9), 1.22F, -0.7F - 0.49F * var9 - 1.58F * var10);
        if (var6 == 48) {
            orb(var0, var11, VIOLET, (var4 ? 0.44F : 0.23F) * var9 * (1.0F - var10), var8, false);
        }

        if (var3 >= 0.0F) {
            for (int var12 = 0; var12 < 10; var12++) {
                float var13 = (float)var12 * 2.39996F;
                float var14 = var10 * (var4 ? 2.32F : 1.44F);
                ystroke(
                    var0,
                    var11,
                    var2,
                    var14 * IchigoFX.cos(var13),
                    var14 * IchigoFX.sin(var13),
                    -var10 * 1.2F,
                    var14 * IchigoFX.cos(var13) * 0.68F,
                    var14 * IchigoFX.sin(var13) * 0.68F,
                    -var10 * 0.86F,
                    0.07F,
                    var8
                );
            }

            slash(var0, offset(var1, 0.0F, 0.18F, -2.1F - var10 * 0.74F), var2, var3, var4 ? 1.9F : 1.2F, var5 * 0.13F, var8);
        }
    }

    static void carapace(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6) {
        if (!(var2 < 0.01F) && !(var4 < 0.01F)) {
            for (int var7 = 0; var7 < 12; var7++) {
                float var8 = (float)var7 * (float) (Math.PI * 2) / 12.0F;
                float var9 = var8 + 0.5078908F;
                float var10 = var3 * (1.42F + IchigoFX.hash(var7) * 0.68F);
                float var11 = 0.0F;
                float var12 = 0.0F;
                float var13 = 0.0F;
                float var14 = 0.0F;
                float var15 = 0.0F;

                for (int var16 = 0; var16 <= 9; var16++) {
                    float var17 = var2 * (float)var16 / 9.0F;
                    float var18 = var17 * 1.07F;
                    float var19 = var5 * (0.12F + IchigoFX.sin((float) Math.PI * var17) * 0.93F + var10 * (0.06F + var17));
                    float var20 = var17 * var6 * (1.0F - var3 * var3 * 0.51F) + 0.07F + var3 * IchigoFX.hash(var7);
                    float var21 = var19 * IchigoFX.cos(var8 + var18);
                    float var22 = var19 * IchigoFX.sin(var8 + var18);
                    float var23 = var19 * IchigoFX.cos(var9 + var18);
                    float var24 = var19 * IchigoFX.sin(var9 + var18);
                    if (var16 > 0) {
                        IchigoFX.pt(var0, var1, var11, var12, var13, SILK.body(), var4 * 0.75F);
                        IchigoFX.pt(var0, var1, var14, var12, var15, SILK.edge(), var4);
                        IchigoFX.pt(var0, var1, var23, var20, var24, 16777212, var4);
                        IchigoFX.pt(var0, var1, var21, var20, var22, SILK.flame(), var4 * 0.91F);
                        MirrorFX.wire(var0, var1, var11, var12, var13, var21, var20, var22, 0.012F * var5, SILK.body(), 16777212, var4);
                    }

                    var11 = var21;
                    var12 = var20;
                    var13 = var22;
                    var14 = var23;
                    var15 = var24;
                }
            }
        }
    }

    private static void wake(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, boolean var6) {
        if (!(var4 < 0.02F) && !(var5 < 0.006F)) {
            for (int var7 = -1; var7 <= 1; var7 += 2) {
                for (int var8 = 0; var8 < 3; var8++) {
                    float var9 = 0.23F * var3 - 0.66F * (float)var8;
                    float var10 = 0.74F - 0.705F * (float)var8 + 0.13F * IchigoFX.sin(var9);
                    float var11 = 0.24F * (float)var7;
                    float var12 = 1.23F + 0.13F * (float)(1 - var8);
                    float var13 = 0.2F;
                    float var14 = 0.0F;
                    float var15 = 0.0F;
                    float var16 = var4 * (var8 == 1 ? 1.02F : (var8 == 2 ? 0.72F : 0.94F));

                    for (int var17 = 1; var17 <= 22; var17++) {
                        float var18 = (float)var17 / 22.0F;
                        float var19 = IchigoFX.sin(var18 * (float) Math.PI);
                        float var20 = var16 * var18;
                        float var21 = var10 + 0.25F * var19 + 0.06F * IchigoFX.sin(var9 - 3.0F * var18);
                        float var22 = (float)var7 * (0.24F + IchigoFX.cos(var21) * var20);
                        float var23 = 1.23F + 0.13F * (float)(1 - var8) + IchigoFX.sin(var21) * var20 + 0.14F * var19;
                        float var24 = 0.2F + var20 * (0.23F + 0.16F * IchigoFX.sin(var9 - 2.4F * var18)) + 0.4F * var19;
                        float var25 = var16 * (0.052F + 0.031F * var18) * Math.max(0.0F, var19);
                        float var26 = (float)(-var7) * IchigoFX.sin(var21) * var25;
                        float var27 = IchigoFX.cos(var21) * var25;
                        float var28 = 0.43F + 0.57F * IchigoFX.sat(0.46F + 0.54F * IchigoFX.cos(8.0F * var18 - 0.67F * var3 - (float)var8));

                        for (int var29 = -1; var29 <= 1; var29 += 2) {
                            int var30 = var29 > 0 ? var2.edge() : var2.glow();
                            IchigoFX.pt(var0, var1, var11, var12, var13, var2.glow(), var5 * 0.6F);
                            IchigoFX.pt(var0, var1, var11 + var14 * (float)var29, var12 + var15 * (float)var29, var13, var30, 0.055F * var5);
                            IchigoFX.pt(var0, var1, var22 + var26 * (float)var29, var23 + var27 * (float)var29, var24, var30, 0.055F * var5);
                            IchigoFX.pt(var0, var1, var22, var23, var24, var2.glow(), var5 * 0.6F);
                        }

                        MirrorFX.wire(
                            var0,
                            var1,
                            var11,
                            var12,
                            var13,
                            var22,
                            var23,
                            var24,
                            0.005F + 0.016F * var19,
                            var2.glow(),
                            16777212,
                            var5 * (0.57F + 0.43F * var28)
                        );
                        MirrorFX.wire(
                            var0,
                            var1,
                            var11 + var14,
                            var12 + var15,
                            var13,
                            var22 + var26,
                            var23 + var27,
                            var24,
                            0.009F,
                            var2.flame(),
                            var2.edge(),
                            var5 * 0.69F * var19
                        );
                        MirrorFX.wire(
                            var0,
                            var1,
                            var11 - var14 * 0.75F,
                            var12 - var15 * 0.75F,
                            var13,
                            var22 - var26 * 0.75F,
                            var23 - var27 * 0.75F,
                            var24,
                            0.005F,
                            var2.edge(),
                            16777212,
                            var5 * var28 * var19
                        );
                        if (!var6 && var18 > 0.44F && var17 % 3 == 0) {
                            float var31 = 0.28F * var4 * (0.3F + var28) * var19;
                            IchigoFX.line(
                                var0,
                                var1,
                                var22,
                                var23,
                                var24,
                                (float)var7 * var31 * IchigoFX.cos(var21 - 0.58F),
                                var31 * IchigoFX.sin(var21 - 0.58F),
                                0.23F * var31,
                                0.017F * var4 * var19,
                                var2.flame(),
                                16777212,
                                var5 * 0.53F
                            );
                        }

                        var11 = var22;
                        var12 = var23;
                        var13 = var24;
                        var14 = var26;
                        var15 = var27;
                    }

                    if (var6) {
                        orb(var0, offset(var1, var11, var12, var13), var2, var4 * 0.073F, var5, false);
                        bolt(
                            var0,
                            var1,
                            var2,
                            var11,
                            var12,
                            var13,
                            var11 - 0.08F * (float)var7,
                            var12 + 0.44F * IchigoFX.sin(var3 * 0.25F + (float)var8),
                            var13 - 0.92F,
                            var8 + (int)var3,
                            0.025F,
                            var5
                        );
                    } else {
                        spark(var0, offset(var1, var11, var12, var13), var2, var4 * 0.114F, var5);
                    }
                }
            }
        }
    }

    private static void dazzle(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4) {
        if (!(var4 < 0.01F)) {
            Matrix4f var5 = offset(var1, -0.31F, 1.3F, -0.75F);
            float var6 = smooth((var3 + 9.0F) / 8.0F);
            MirrorFX.wire(var0, var5, 0.0F, 0.1F, 0.0F, 0.0F, 0.1F - 1.06F * var6, 0.0F, 0.021F, 16777212, var2.glow(), var4);
            spark(var0, offset(var5, 0.0F, 0.1F - 1.06F * var6, 0.0F), var2, 0.23F + 0.49F * IchigoFX.pulse(var3, 4.0F), var4);
            if (!(var3 < -3.0F)) {
                float var7 = gate(var3, -3.0F, 0.0F, 1.0F, 7.0F) * var4;
                float var8 = 4.8F * IchigoFX.ease((var3 + 3.0F) / 5.0F);

                for (int var9 = -1; var9 <= 1; var9 += 2) {
                    ystroke(var0, var1, var2, var8 * (float)var9, 1.62F, -0.54F, var8 * (float)var9, 0.014F, 0.01F, 0.035F, var7);
                    ystroke(var0, var1, var2, (float)var9 * var8 * 0.59F, 0.19F, -0.82F, var8 * (float)var9 * 0.59F, -0.04F, 0.02F, 0.024F, var7);
                }

                for (int var12 = 0; var12 < 13; var12++) {
                    float var10 = IchigoFX.hash(var12 + 20);
                    float var11 = (IchigoFX.hash(var12 + 8) - 0.5F) * var8;
                    IchigoFX.line(
                        var0,
                        var1,
                        var11,
                        0.1F + 1.9F * var10,
                        0.4F - var10,
                        0.51F + 0.93F * var10,
                        0.04F,
                        0.03F,
                        0.009F + var10 * 0.018F,
                        INK.body(),
                        var2.edge(),
                        var7
                    );
                }
            }
        }
    }

    static void shift(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, int var3, float var4, boolean var5) {
        float var6 = var4 - 25.0F;
        float var7 = IchigoFX.ease(var6 / 8.0F);
        float var8 = gate(var4, 1.0F, 10.0F, 35.0F, 50.0F);
        float var9 = gate(var4, 7.0F, 21.0F, 23.0F, 31.0F);
        float var10 = var8 * (var5 ? 0.32F : 1.0F);
        float var11 = 0.43F * IchigoFX.pulse(var4 - 21.0F, 4.0F) + IchigoFX.pulse(var4 - 25.0F, 6.0F) + 0.7F * IchigoFX.pulse(var4 - 32.0F, 8.0F);
        if (var3 <= 44) {
            dazzle(var0, var1, var2, var6, var10 * gate(var4, 10.0F, 14.0F, 24.0F, 34.0F));
            if (var3 == 43) {
                plumes(var0, var1, INK, var4, 0.87F + var7, 3.8F, 21, var10, 0.71F * var7);
            }

            if (var3 == 44) {
                for (int var12 = 0; var12 < 3; var12++) {
                    float var13 = 0.26F + (float)var12 * 0.5F;
                    spiral(var0, var1, IchigoFX.GOLD, var4 * 0.26F + (float)var12, 3.27F, 1.6F - var9, 1.37F + var7, 0.0F, var13 + 1.87F * var7, 0.039F, var10);
                }
            }

            if (var3 == 42) {
                for (int var22 = -1; var22 <= 1; var22 += 2) {
                    slash(
                        var0,
                        offset(var1, (float)var22 * (0.55F + var7 * 1.34F), 0.5F, 0.23F),
                        SILK,
                        var6 - (float)(var22 * 2),
                        1.86F,
                        (float)var22 * 0.78F,
                        var10
                    );
                }
            }
        } else {
            Matrix4f var23 = offset(var1, 0.0F, 1.34F, -0.23F);
            if (!var5) {
                nucleus(var0, var23, CORE, 0.112F * var9 + 0.27F * var11, var8, var4);
                spark(var0, var23, CORE, 0.44F * var9 + 1.23F * var11, var8);
            }

            for (int var24 = 0; var24 < 17; var24++) {
                float var14 = IchigoFX.hash(7 * var24 + 35);
                float var15 = IchigoFX.sat((var4 - 5.0F - var14 * 7.0F) / 12.0F);
                float var16 = (float)var24 * 2.39996F;
                float var17 = (1.0F - var15) * 2.17F + 0.085F;
                float var18 = 0.22F + var17 * 0.5F;
                float var19 = IchigoFX.cos(var16);
                float var20 = IchigoFX.sin(var16);
                float var21 = 0.68F * IchigoFX.cos(2.0F * var16);
                IchigoFX.line(
                    var0,
                    var23,
                    var19 * var17,
                    var20 * var17,
                    var21 * var17,
                    -var19 * var18,
                    -var20 * var18,
                    -var21 * var18,
                    0.038F,
                    CORE.body(),
                    CORE.edge(),
                    var10 * var9
                );
            }

            switch (var3) {
                case 45:
                case 46:
                    carapace(
                        var0,
                        var1,
                        smooth((var4 - 8.0F) / 15.0F),
                        smooth(var6 / (float)(var3 == 45 ? 14 : 8)),
                        var10 * IchigoFX.sat((37.0F - var4) / 7.0F),
                        0.86F,
                        2.47F
                    );
                    if (var3 == 46) {
                        for (int var27 = 0; var27 < 7; var27++) {
                            float var29 = (float)var27 * (float) (Math.PI * 2) / 7.0F;
                            float var31 = 0.44F + var7 * 2.41F;
                            bolt(
                                var0,
                                var1,
                                LIGHTNING,
                                var31 * IchigoFX.cos(var29),
                                0.08F,
                                var31 * IchigoFX.sin(var29),
                                0.0F,
                                1.44F + 3.0F * var7,
                                0.05F,
                                var27 * 47 + (int)var4,
                                0.039F,
                                var10 * (var9 + var11 * 0.76F)
                            );
                        }
                    }
                    break;
                case 47:
                case 48:
                    float var26 = smooth((var4 - 20.0F) / 12.0F);
                    wake(var0, var1, var2, var4, 0.56F + var26 * 2.31F, var10 * gate(var4, 17.0F, 26.0F, 32.0F, 47.0F), var3 == 48);
                    if (var3 == 48) {
                        plumes(var0, var1, INK, var4, 0.76F + var7, 3.28F, 13, var10 * 0.8F, 0.14F);
                    }
                    break;
                case 49:
                    for (int var25 = 0; var25 < 5; var25++) {
                        float var28 = 0.48F + var7 * (2.21F + 0.73F * IchigoFX.hash(var25));
                        float var30 = 0.32F + (float)var25 * 0.31F + var7 * (1.74F * IchigoFX.hash(var25 + 4) - 0.42F);
                        spiral(
                            var0,
                            var1,
                            INK,
                            (float)var25 * 0.85F + var4 * 0.06F + var7 * 4.0F,
                            4.72F - 2.6F * var7,
                            var28,
                            var28 + 0.11F,
                            var30,
                            var30 + 0.22F,
                            0.091F * (1.0F - var7 * 0.42F),
                            var10
                        );
                    }

                    plumes(var0, var1, INK, var4, 0.56F + var7 * 0.92F, 2.11F + var7 * 2.9F, 24, var10, 1.03F);
            }
        }

        if (var6 >= 0.0F) {
            if (var3 >= 43) {
                rift(var0, var1, var3 == 49 ? INK : var2, var6, 3.62F, var10, 15);
            }

            if (var3 != 49) {
                plumes(var0, var1, var2, var6, 0.74F + var7 * 0.92F, 1.62F + var7 * 1.6F, 14, var10 * 0.78F, 0.53F);
            }

            if (!var5) {
                IchigoFX.spray(var0, offset(var1, 0.0F, 1.28F, 0.0F), var2, var6, 2.63F, 19, 63);
            }
        }

        if (var6 >= 7.0F) {
            rift(var0, var1, var2, var6 - 7.0F, 4.47F, var10 * 0.75F, 12);
        }
    }

    private static void wall(VertexConsumer var0, Matrix4f var1, float var2, float var3) {
        float var4 = 3.31F * IchigoFX.ease(var2 / 6.0F);
        float var5 = 2.67F * IchigoFX.ease(var2 / 5.0F);
        Matrix4f var6 = offset(var1, 0.0F, 0.06F, -1.5F);
        IchigoFX.pt(var0, var6, -var5, 0.0F, 0.0F, LIGHTNING.glow(), var3 * 0.22F);
        IchigoFX.pt(var0, var6, -var5, var4, 0.0F, 16777212, var3 * 0.16F);
        IchigoFX.pt(var0, var6, var5, var4, 0.0F, LIGHTNING.glow(), var3 * 0.29F);
        IchigoFX.pt(var0, var6, var5, 0.0F, 0.0F, LIGHTNING.body(), var3 * 0.15F);

        for (int var7 = -1; var7 <= 1; var7 += 2) {
            MirrorFX.edge(var0, var6, LIGHTNING, (float)var7 * var5, 0.0F, 0.0F, (float)var7 * var5, var4, 0.0F, 0.018F, var3);
            float var8 = var7 < 0 ? 0.0F : var4;
            MirrorFX.edge(var0, var6, LIGHTNING, -var5, var8, 0.0F, var5, var8, 0.0F, 0.021F, var3);
        }

        for (int var9 = 0; var9 < 6; var9++) {
            float var10 = (var2 * 0.23F + (float)var9 * 1.72F) % (2.0F * var5 + 0.01F) - var5;
            MirrorFX.wire(var0, var6, var10, 0.0F, 0.0F, Math.min(var5, var10 + 0.62F), var4, 0.0F, 0.019F, LIGHTNING.glow(), 16777212, var3 * 0.29F);
        }

        if (var2 >= 12.0F) {
            spark(var0, offset(var6, 0.0F, 1.21F, 0.0F), LIGHTNING, IchigoFX.pulse(var2 - 12.0F, 7.0F) * 1.71F, var3);
            IchigoFX.spray(var0, offset(var6, 0.0F, 1.18F, 0.0F), LIGHTNING, var2 - 12.0F, 1.94F, 17, 73);
        }
    }

    static void burst(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, int var3, float var4, boolean var5) {
        float var6 = (float)Nine.radius(var3);
        float var7 = gate(var4, 0.0F, 5.0F, 19.0F, 24.0F) * (var5 ? 0.58F : 1.0F);
        float var8 = var4 - 12.0F;
        float var9 = smooth(var4 / 12.0F);
        float var10 = IchigoFX.ease(var8 / 8.0F);
        if (var3 == 41) {
            wall(var0, var1, var4, var7);
        } else {
            switch (var3) {
                case 42:
                    for (int var19 = 0; var19 < 4; var19++) {
                        slash(
                            var0,
                            around(var1, (float) (Math.PI * 2) * (float)var19 / 4.0F, var6 * 0.45F, 0.0F).rotateY((float) (Math.PI / 2)),
                            var2,
                            var8 - (float)var19 * 2.3F,
                            var6 * 0.71F,
                            ((float)var19 - 1.5F) * 0.54F,
                            var7
                        );
                    }
                    break;
                case 43:
                case 49:
                    float var18 = var6 * (1.0F - 0.84F * var9 + 0.45F * var10);
                    plumes(var0, var1, INK, var4, var18, 0.52F + 3.0F * var9, 23, var7, -0.16F);
                    if (var8 >= 0.0F) {
                        rift(var0, var1, INK, var8, var6, var7, 22);
                    }

                    for (int var22 = 0; var22 < 17; var22++) {
                        float var25 = (float)var22 * 2.39996F;
                        float var27 = 1.21F + 1.63F * IchigoFX.hash(var22 + 42);
                        ystroke(
                            var0,
                            var1,
                            var2,
                            var18 * IchigoFX.cos(var25),
                            0.05F,
                            var18 * IchigoFX.sin(var25),
                            -0.27F * IchigoFX.cos(var25),
                            -var27,
                            -0.27F * IchigoFX.sin(var25),
                            0.046F,
                            var7
                        );
                    }
                    break;
                case 44:
                    for (int var17 = 0; var17 < 5; var17++) {
                        float var21 = (float)var17 * (float) (Math.PI * 2) / 5.0F;
                        float var24 = var6 * 0.67F;
                        float var26 = 7.0F * (1.0F - smooth((var4 - (float)var17 * 0.45F) / 10.0F));
                        Matrix4f var15 = around(var1, var21, var24, var26).rotateX(0.14F);
                        rod(var0, var15, INK, 0.32F, 4.6F, var7);
                        rod(var0, offset(var15, 0.0F, 0.21F, 0.0F), IchigoFX.GOLD, 0.39F, 0.16F, var7);
                        if (var8 >= 0.0F) {
                            IchigoFX.spray(var0, var15, IchigoFX.GOLD, var8, 1.27F, 8, var17);
                        }
                    }
                    break;
                case 45:
                    carapace(var0, var1, var9, var10, var7 * 0.65F, 1.02F, 2.7F);
                    plumes(var0, var1, SILK, var4, 0.87F + var10 * var6, 2.9F, 17, var7, 0.61F);
                    break;
                case 46:
                    for (int var16 = 0; var16 < 9; var16++) {
                        float var20 = (float)var16 * (float) (Math.PI * 2) / 9.0F;
                        float var23 = var6 * (var4 < 16.0F ? var9 : IchigoFX.ease((var4 - 16.0F) / 3.0F));
                        bolt(
                            var0,
                            var1,
                            LIGHTNING,
                            0.0F,
                            1.24F,
                            0.0F,
                            var23 * IchigoFX.cos(var20),
                            0.2F + IchigoFX.hash(var16 + 19),
                            var23 * IchigoFX.sin(var20),
                            var16 * 19 + (int)var4,
                            0.046F,
                            var7 * gate(var4, 6.0F, 10.0F, 19.0F, 24.0F)
                        );
                    }

                    rift(var0, var1, LIGHTNING, var8, var6, var7, 14);
                    rift(var0, var1, IchigoFX.GOLD, var8 - 7.0F, var6, var7, 15);
                    break;
                case 47:
                    wake(var0, var1, var2, var4, 1.0F + var9 * 2.0F, var7, false);
                    plumes(var0, var1, SILK, var4, var6 * var9, 1.2F + var10 * 3.3F, 19, var7, 0.32F);
                    break;
                case 48:
                    for (int var11 = 0; var11 < 6; var11++) {
                        float var12 = (float)var11 * (float) (Math.PI * 2) / 6.0F;
                        float var13 = var6 * (1.0F - 0.7F * var9 + 0.35F * var10);
                        Matrix4f var14 = around(var1, var12, var13, 1.0F).rotateY((float) (Math.PI / 2));
                        jaws(var0, var14, var2, var4, 1.27F, var7);
                        if (var4 >= 12.0F) {
                            bolt(var0, var14, var2, 0.0F, 0.0F, 0.0F, 0.0F, 0.13F, -var13, var11 + (int)var4, 0.043F, var7);
                        }
                    }

                    if (var8 >= 7.0F) {
                        fire(var0, offset(var1, 0.0F, 0.77F, 0.0F), VIOLET, var8, 2.0F * IchigoFX.pulse(var8 - 7.0F, 6.0F), var7);
                    }
            }
        }
    }

    static void grip(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, int var3, float var4, Vec3 var5, boolean var6) {
        float var7 = gate(var4, 0.0F, 3.0F, 11.0F, 14.0F) * (var6 ? 0.7F : 1.0F);
        float var8 = smooth(var4 / 8.0F);
        float var9 = IchigoFX.ease((var4 - 8.0F) / 6.0F);
        switch (var3) {
            case 41:
            case 44:
            case 46:
                IchigoFX.Ink var14 = var3 == 46 ? SCARLET : IchigoFX.GOLD;

                for (int var16 = -1; var16 <= 1; var16 += 2) {
                    spiral(
                        var0,
                        var1,
                        var14,
                        (float)var16 * 1.54F + var4 * 0.29F,
                        8.9F * var8,
                        2.12F - 1.72F * var8,
                        0.32F,
                        0.41F + 0.47F * (float)(1 + var16),
                        1.16F,
                        0.041F,
                        var7
                    );
                    if (var4 >= 8.0F) {
                        spark(var0, offset(var1, (float)var16 * 0.34F, 1.06F, 0.0F), var14, (1.0F - var9) * 0.83F, var7);
                    }
                }

                if (var3 == 44) {
                    MirrorFX.wire(
                        var0,
                        var1,
                        (float)var5.x,
                        1.23F + (float)var5.y,
                        (float)var5.z,
                        0.0F,
                        1.0F,
                        0.0F,
                        0.036F,
                        IchigoFX.GOLD.body(),
                        IchigoFX.GOLD.glow(),
                        var7
                    );
                }

                if (var3 == 46) {
                    plumes(var0, var1, var14, var4, 0.69F, 2.22F, 14, var7, 0.23F);
                }
                break;
            case 42:
                slash(var0, var1, var2, var4 - 8.0F, 2.13F, 0.31F, var7);
                slash(var0, var1, SILK, var4 - 9.0F, 1.83F, -0.71F, var7);
                break;
            case 43:
            case 49:
                for (int var13 = 0; var13 < 4; var13++) {
                    Matrix4f var15 = around(var1, (float)var13 * (float) Math.PI / 2.0F, 1.56F - var8, 0.01F);
                    float var12 = 2.34F * var8;
                    IchigoFX.pt(var0, var15, 0.0F, 0.0F, -0.54F, INK.dark(), var7);
                    IchigoFX.pt(var0, var15, 0.0F, var12, -0.54F, INK.body(), var7 * 0.64F);
                    IchigoFX.pt(var0, var15, 0.0F, var12, 0.54F, INK.flame(), var7 * 0.53F);
                    IchigoFX.pt(var0, var15, 0.0F, 0.0F, 0.54F, INK.dark(), var7);
                    if (var3 == 49) {
                        spear(var0, offset(var15, 0.0F, var12 * 0.85F, 0.0F), INK, 0.067F, 0.87F * var8, var7);
                    }
                }
                break;
            case 45:
                carapace(var0, var1, var8, var9, var7, 0.77F, 2.61F);
                break;
            case 47:
                plumes(var0, var1, SILK, var4, 0.88F, 3.39F * var8, 19, var7, 0.61F);
                break;
            case 48:
                Matrix4f var10 = offset(var1, 0.0F, 1.04F, 0.0F).rotateY((float)Math.atan2(-var5.x, -var5.z));
                jaws(var0, var10, var2, var4 + 3.0F, 1.91F, var7);

                for (int var11 = -1; var11 <= 1; var11++) {
                    ystroke(var0, var10, var2, (float)var11 * 0.27F, -0.75F, 0.1F, 0.24F, -1.73F, 0.1F, 0.078F, var7 * var8);
                }
        }
    }

    static void jaws(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5) {
        float var6 = 0.39F + 0.21F * IchigoFX.sin(0.37F * var3);
        float var7 = 0.64F;
        Matrix4f var8 = new Matrix4f(var1).scale(var4);

        for (int var9 = -1; var9 <= 1; var9 += 2) {
            float var10 = 0.24F * (float)var9;
            MirrorFX.wire(var0, var8, 0.0F, 0.0F, 0.48F, var10, 0.06F, 0.04F, 0.22F, INK.dark(), INK.body(), var5);
            MirrorFX.wire(var0, var8, var10, 0.04F, 0.04F, var10 * 0.92F, var6 * 0.51F, -var7, 0.096F, var2.glow(), SILK.edge(), var5);
            MirrorFX.wire(var0, var8, var10, 0.04F, 0.04F, var10 * 0.82F, -var6 * 0.71F, -var7, 0.076F, INK.flame(), SILK.edge(), var5);
            ystroke(var0, var8, var2, var10 * 1.81F, 0.67F, 0.48F, var10, 0.57F, 0.56F, 0.089F, var5);
            MirrorFX.wire(var0, var8, var10 * 1.21F, 0.17F, -0.12F, var10 * 0.84F, 0.09F, -0.36F, 0.052F, SCARLET.flame(), 16777212, var5);

            for (int var11 = 0; var11 < 3; var11++) {
                float var12 = 0.14F + 0.16F * (float)var11;
                IchigoFX.line(var0, var8, var10, var6 * var12 - 0.12F, -var12, 0.0F, -0.16F, -0.045F, 0.048F, SILK.glow(), 16777212, var5);
                IchigoFX.line(var0, var8, var10 * 0.89F, -var6 * var12 + 0.069F, -var12, 0.0F, 0.13F, -0.06F, 0.04F, SILK.body(), 16777212, var5);
            }
        }
    }

    static void shot(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, int var3, float var4, float var5, boolean var6, boolean var7) {
        float var8 = gate(var4, -8.0F, -1.0F, 1.0F, 9.0F);
        float var9 = var7 ? 0.61F : 1.0F;
        boolean var10 = var6 && (var3 == 41 || var3 == 42 || var3 == 45 || var3 == 47);
        float var11 = var6 ? 0.31F : 0.11F;
        if ((var3 == 41 || var3 == 44) && !var6) {
            var2 = LIGHTNING;
        }

        if (var3 == 44 && var6) {
            var2 = SCARLET;
        }

        if (var3 == 46) {
            var2 = LIGHTNING;
        }

        if (var10) {
            float var23 = IchigoFX.ease((var4 + 2.0F) / 6.0F);
            Matrix4f var25 = new Matrix4f(var1).rotateZ(var3 == 42 ? -0.41F : (var3 == 47 ? 0.34F : 0.04F));
            float var26 = Math.min(6.0F, var5) * (0.31F + 0.69F * var23);
            if (var4 >= -3.0F && var26 > 0.16F) {
                IchigoFX.cut(var0, var25, var2, -1.1F, 1.1F, var26, var3 == 45 ? 0.52F : 0.28F, var8 * var9);
            }

            if (var3 == 42 && var4 > 0.0F) {
                IchigoFX.cut(var0, new Matrix4f(var1).rotateZ(0.4F), SILK, 1.07F, -1.07F, var26 * 0.93F, 0.155F, var8 * var9);
            }

            if (var3 == 47) {
                wake(var0, offset(var1, 0.0F, -1.1F, 0.0F), SILK, var4, 1.0F + var23 * 2.15F, var8 * var9, false);
            }

            if (var3 == 45 && var4 >= 0.0F) {
                rift(var0, offset(var1, 0.0F, -1.05F, -var26 * 0.73F), SILK, var4, var26 * 0.53F, var8, 11);
            }
        } else {
            Matrix4f var12 = offset(var1, 0.24F, -0.07F, -0.79F);
            if (var4 < 1.0F) {
                float var13 = smooth((var4 + 9.0F) / 9.0F) * IchigoFX.sat(1.0F - var4);
                if (var3 == 48) {
                    orb(var0, var12, var2, 0.44F * var13, var9, false);
                } else {
                    spark(var0, var12, var2, (var6 ? 0.67F : 0.41F) * var13, var9);
                }
            }

            if (!(var4 < -0.65F) && !(var5 < 0.17F)) {
                float var24 = Math.min(var5, 0.77F);
                float var14 = Math.max(var24, var5 * smooth(var4 + 1.0F));
                Matrix4f var15 = offset(var1, 0.0F, 0.0F, -var14);
                float var16 = var9 * var8;
                if (var3 == 42) {
                    slash(var0, var15, SILK, var4, 2.1F, -0.59F, var16);

                    for (int var17 = 0; var17 < 7; var17++) {
                        float var18 = IchigoFX.hash(var17 + 29) - 0.5F;
                        ystroke(var0, var1, var2, var18 * 0.4F, var18, -var14, 0.0F, var18 * 0.22F, -var14, 0.029F, var16);
                    }
                } else if (var3 == 48 && var6) {
                    jaws(var0, offset(var1, 0.0F, 0.0F, -1.42F), var2, var4, var7 ? 0.69F : 1.65F, var16);

                    for (int var31 = -1; var31 <= 1; var31++) {
                        ystroke(var0, var1, var2, (float)var31 * 0.41F, (float)var31 * 0.18F, -var14, (float)var31 * 0.34F, 0.26F, -var14, 0.139F, var16);
                    }
                } else if ((var3 == 41 || var3 == 44) && !var6 || var3 == 46 && var6) {
                    int var27 = var3 == 46 ? 4 : 1;

                    for (int var32 = 0; var32 < var27; var32++) {
                        float var19 = ((float)var32 - (float)(var27 - 1) * 0.5F) * 0.41F;
                        bolt(
                            var0,
                            var1,
                            var2,
                            0.24F,
                            -0.07F,
                            -var24,
                            var19,
                            -var19 * 0.46F,
                            -var14,
                            (int)(var4 * 1.6F) + 73 * var32,
                            var3 == 46 ? 0.069F : 0.032F,
                            var16
                        );
                    }

                    MirrorFX.edge(var0, var1, var2, 0.24F, -0.07F, -var24, 0.0F, 0.0F, -var14, var3 == 46 ? 0.137F : 0.043F, var16);
                    spark(var0, var15, var2, 1.62F * IchigoFX.pulse(var4, 6.0F), var16);
                } else if ((var3 != 43 || !var6) && var3 != 44 && var3 != 46 && var3 != 48) {
                    for (int var29 = 0; var29 < 9; var29++) {
                        float var34 = (float)var29 * 2.39996F;
                        float var37 = (var6 ? 1.24F : 0.46F) * IchigoFX.ease((var4 + 1.0F) / 4.0F);
                        IchigoFX.line(
                            var0,
                            var1,
                            var37 * IchigoFX.cos(var34),
                            var37 * IchigoFX.sin(var34),
                            -var14,
                            var37 * IchigoFX.cos(var34),
                            var37 * IchigoFX.sin(var34),
                            var24 - var14,
                            var11 * 0.69F,
                            var2.dark(),
                            var2.glow(),
                            var16
                        );
                    }

                    for (int var30 = -1; var30 <= 1; var30 += 2) {
                        float var35 = 0.27F * (float)var30;
                        MirrorFX.wire(var0, var1, var35, 0.0F, -var24, var35 * 2.0F, 0.1F, -var14, 0.058F, var2.body(), var2.flame(), var16);
                        if (var3 == 49) {
                            bolt(var0, var1, INK, var35, 0.04F, -var24, var35 * 1.6F, 0.02F, -var14, (int)var4 + var30, 0.049F, var16);
                        }
                    }

                    if (var4 >= 0.0F) {
                        IchigoFX.spray(var0, var15, var2, var4, 1.8F, 12, 34);
                    }
                } else {
                    float var28 = var3 == 48 ? 0.63F : 0.48F;

                    for (int var33 = 0; var33 < 16; var33++) {
                        float var36 = (float)var33 * 2.39996F;
                        float var20 = var28 * IchigoFX.hash(var33 + 73);
                        float var21 = var20 * IchigoFX.cos(var36);
                        float var22 = var20 * IchigoFX.sin(var36);
                        IchigoFX.line(var0, var1, var21, var22, -var14, var21 * 0.83F, var22 * 0.84F, -var14 * 0.96F, 0.13F, var2.body(), var2.glow(), var16);
                    }

                    MirrorFX.edge(var0, var1, var2, 0.24F, -0.07F, -var24, 0.0F, 0.0F, -var14, 0.1F, var16);
                    if (var3 == 48) {
                        orb(var0, var15, var2, var28 * (1.0F + 2.71F * IchigoFX.ease(var4 / 5.0F)), var8, false);
                        if (var4 >= 0.0F) {
                            IchigoFX.spray(var0, var15, var2, var4, 2.8F, 17, 42);
                        }
                    } else {
                        fire(var0, var15, var2, var4, (0.65F + IchigoFX.ease(var4 / 5.0F)) * (var6 ? 1.27F : 1.0F), var8);
                    }
                }
            }
        }
    }

    static void signature(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, int var3, float var4, boolean var5, Vec3 var6, Vec3 var7) {
        float var8 = var4 - 14.0F;
        float var9 = smooth(var4 / 14.0F);
        float var10 = gate(var4, 0.0F, 5.0F, 17.0F, 24.0F);
        float var11 = var10 * (var5 ? 0.51F : 1.0F);
        float var12 = (float)Nine.radius(var3);
        Matrix4f var13 = offset(var1, (float)var7.x, (float)var7.y, (float)var7.z);
        switch (var3) {
            case 41:
                dazzle(var0, var1, var2, var8, var11);
                if (var8 >= 0.0F) {
                    IchigoFX.cut(
                        var0, offset(var1, 0.0F, 1.13F, 0.0F).rotateZ(0.04F), SILK, -1.66F, 1.66F, 1.54F + IchigoFX.ease(var8 / 5.0F) * 2.37F, 0.14F, var11
                    );
                }
                break;
            case 42:
                slash(var0, offset(var1, (float)var6.x, (float)var6.y, (float)var6.z), SILK, var8 + 4.0F, 1.88F, 0.5F, var11);
                step(var0, var1, var2, var3, var4 - 9.0F, 12.0F, var6.scale(-1.0), var5);
                slash(var0, offset(var1, 0.0F, 0.11F, -0.89F), var2, var8, 2.98F, -0.54F, var11);
                break;
            case 43:
                for (int var20 = 0; var20 < 19; var20++) {
                    float var22 = (IchigoFX.hash(var20 + 7) - 0.5F) * 1.39F;
                    float var24 = 7.0F * IchigoFX.ease((var8 + 2.0F) / 4.0F);
                    float var25 = 0.25F + IchigoFX.hash(var20 + 15) * 2.0F;
                    ystroke(
                        var0,
                        var1,
                        INK,
                        var24 * IchigoFX.sin(var22),
                        var25,
                        -var24 * IchigoFX.cos(var22),
                        var24 * IchigoFX.sin(var22) * 0.8F,
                        var25 - 0.98F,
                        -var24 * IchigoFX.cos(var22) * 0.86F,
                        0.148F,
                        var11
                    );
                }

                plumes(var0, var1, var2, var4, 0.75F, 3.49F * var9, 15, var11, 0.24F);
                rift(var0, offset(var1, 0.0F, 0.0F, -4.2F), INK, var8, 2.71F, var11, 13);
                break;
            case 44:
                bindLight(var0, var13, IchigoFX.GOLD, var4, 14.0F, 3.24F, var10);
                break;
            case 45:
                carapace(var0, var1, var9, IchigoFX.ease(var8 / 9.0F), var11 * 0.79F, 0.92F, 2.58F);
                if (!var5) {
                    nucleus(var0, offset(var1, 0.0F, 1.28F, -0.24F), CORE, 0.14F + 0.3F * IchigoFX.pulse(var8, 5.0F), var10, var4);
                }

                plumes(var0, var1, SILK, var4, var9 * 0.8F + IchigoFX.ease(var8 / 9.0F) * var12, 2.31F, 17, var11, 0.73F);
                break;
            case 46:
                spark(var0, offset(var1, 0.27F, 1.35F, -0.82F), IchigoFX.GOLD, 0.76F * var9, var11);
                if (var8 >= -2.0F) {
                    float var19 = (float)var7.x;
                    float var21 = 1.11F + (float)var7.y;
                    float var23 = (float)var7.z;
                    bolt(var0, var1, IchigoFX.GOLD, 0.27F, 1.35F, -0.82F, var19, var21, var23, (int)var4, 0.095F, var11);
                    MirrorFX.edge(var0, var1, IchigoFX.GOLD, 0.27F, 1.35F, -0.82F, var19, var21, var23, 0.049F, var11);
                    fire(var0, offset(var13, 0.0F, 1.0F, 0.0F), IchigoFX.GOLD, var8, 0.96F * IchigoFX.ease((var8 + 1.0F) / 3.0F), var10);
                }
                break;
            case 47:
                wake(var0, var1, SILK, var4, 0.62F + var9 * 2.26F, var11, false);
                plumes(var0, var1, var2, var4, 1.67F * var9, 3.7F * var9, 17, var11, 1.21F);
                rift(var0, var1, var2, var8, var12, var11, 15);
                break;
            case 48:
                for (int var14 = 0; var14 < 6; var14++) {
                    float var15 = (float)var14 * (float) (Math.PI * 2) / 6.0F + 0.52F;
                    float var16 = IchigoFX.cos(var15) * 1.83F;
                    float var17 = 1.58F + 1.24F * IchigoFX.sin(var15);
                    Matrix4f var18 = offset(var1, var16, var17, 0.28F);
                    jaws(var0, var18, var2, var4, 0.76F, var11);
                    orb(var0, offset(var18, 0.0F, 0.0F, -0.52F), var2, 0.27F * var9, var11, false);
                    if (var8 >= -3.0F) {
                        bolt(var0, var1, var2, var16, var17, -0.27F, 0.0F, 1.0F, -2.38F, var14 * 37 + (int)var4, 0.044F, var11);
                    }
                }

                if (var8 >= 0.0F) {
                    fire(var0, offset(var1, 0.0F, 1.0F, -2.38F), VIOLET, var8, 0.61F + 0.66F * IchigoFX.ease(var8 / 4.0F), var11);
                }
                break;
            case 49:
                dazzle(var0, var1, INK, var8, var11 * 0.83F);
                plumes(var0, var1, INK, var4, 0.39F + var9 * 0.6F, 3.84F * var9, 23, var11, 0.53F);
                rift(var0, var1, var2, var8, var12, var11, 19);
                if (var8 > -2.0F) {
                    plumes(var0, var13, INK, var4, 1.45F - var9 * 0.51F, var9 * 3.07F, 12, var11, -0.48F);
                }
        }
    }

    static void dragon(VertexConsumer var0, Matrix4f var1, float var2, int var3, float var4, float var5) {
        float var6 = (float)(18 + 4 * var3);
        if (!(var2 > var6 + 6.0F) && !(var2 < 1.1F * (float)var3)) {
            Matrix4f var7 = new Matrix4f(var1).rotateY((float) (Math.PI * 2) * (float)var3 / 5.0F);
            float var8 = 0.0F;
            float var9 = 0.0F;
            float var10 = 0.0F;

            for (int var11 = 0; var11 <= 21; var11++) {
                float var12 = var2 - (float)var11 * 0.41F - (float)var3 * 1.1F;
                float var13 = (float)var11 / 21.0F;
                if (var12 < 0.0F) {
                    break;
                }

                float var14 = IchigoFX.ease(var12 / (9.0F + 0.46F * (float)var3));
                float var15 = smooth((var2 - (float)var11 * 0.41F - var6 + 7.0F) / 7.0F);
                float var16 = (0.91F + 0.13F * (float)var3) * var14 + 0.24F * IchigoFX.sin(var12 * 0.54F + (float)var3) + 0.35F * var15;
                float var17 = var5 * (0.85F + 0.17F * IchigoFX.sin(var12 * 0.4F + (float)var3)) * (1.0F - var15);
                float var18 = var17 * IchigoFX.cos(var16);
                float var19 = 0.04F + var14 * (5.66F + 0.72F * (float)var3) * (1.0F - var15) + var15 + 0.86F * IchigoFX.sin(var15 * (float) Math.PI);
                float var20 = var17 * IchigoFX.sin(var16);
                float var21 = 0.49F * (1.0F - var13 * 0.91F);
                float var22 = var4 * IchigoFX.sat(var14 * 5.0F) * IchigoFX.sat((var6 - var2 + (float)var11 * 0.41F + 1.2F) * 0.77F);
                if (var11 != 0) {
                    MirrorFX.wire(var0, var7, var8, var9, var10, var18, var19, var20, var21 * 1.39F, INK.glow(), INK.flame(), var22 * 0.38F);
                    MirrorFX.wire(var0, var7, var8, var9, var10, var18, var19, var20, var21, INK.body(), INK.dark(), var22);
                    MirrorFX.wire(
                        var0,
                        var7,
                        var8,
                        var9 + var21 * 0.48F,
                        var10,
                        var18,
                        var19 + var21 * 0.48F,
                        var20,
                        var21 * 0.11F,
                        INK.flame(),
                        INK.glow(),
                        var22 * 0.91F
                    );
                    float var27 = var21 * 1.41F * IchigoFX.cos(var16);
                    float var28 = var21 * 1.41F * IchigoFX.sin(var16);
                    ystroke(var0, var7, INK, var18 + var27, var19 + var21 * 1.85F, var20 + var28, var27, var21 * 2.26F, var28, var21 * 0.22F, var22);
                } else {
                    Matrix4f var23 = offset(var7, var18, var19, var20).rotateY((float) (Math.PI / 2) - var16).rotateX(1.37F * (1.0F - var14) - 1.12F * var15);
                    jaws(var0, var23, INK, var2 + (float)var3, 1.59F, var22);

                    for (int var24 = -1; var24 <= 1; var24 += 2) {
                        ystroke(var0, var23, INK, (float)var24 * 0.96F, 0.97F, 1.26F, (float)var24 * 0.69F, 0.81F, 1.1F, 0.11F, var22);
                        ystroke(var0, var23, INK, (float)var24 * 1.71F, -0.81F, 0.48F, (float)var24 * 1.43F, -0.52F, 1.36F, 0.038F, var22);
                        MirrorFX.wire(
                            var0, var23, 0.51F * (float)var24, 0.18F, -0.16F, 0.27F * (float)var24, 0.11F, -0.63F, 0.063F, INK.glow(), 16777212, var22
                        );

                        for (int var25 = 0; var25 < 5; var25++) {
                            ystroke(
                                var0,
                                var23,
                                INK,
                                (float)var24 * (0.69F + (float)var25 * 0.13F),
                                0.38F - (float)var25 * 0.17F,
                                1.66F - (float)var25 * 0.13F,
                                (float)var24 * (0.34F + (float)var25 * 0.13F),
                                0.47F - (float)var25 * 0.18F,
                                1.36F - (float)var25 * 0.12F,
                                0.093F,
                                var22
                            );
                        }
                    }
                }

                var8 = var18;
                var9 = var19;
                var10 = var20;
            }

            float var26 = var2 - var6;
            if (var26 >= 0.0F) {
                rift(var0, var1, INK, var26, var5, var4, 9);
                if (var26 < 4.0F) {
                    bolt(var0, var7, VIOLET, 0.0F, 1.0F, 0.0F, var5 * 0.77F, 4.4F, var5 * 0.66F, (int)var2, 0.081F, var4 * IchigoFX.pulse(var26, 4.0F));
                }
            }
        }
    }

    static void ultimate(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, int var3, float var4, Vec3 var5, Vec3 var6) {
        float var7 = (float)Nine.radius(var3);
        float var8 = gate(var4, 0.0F, 4.0F, 34.0F, 40.0F);
        float var9 = smooth(var4 / 23.0F);
        float var10 = var4 - 26.0F;
        boolean var11 = var5.lengthSqr() < (double)(var7 * var7) * 0.78;
        float var12 = var8 * (var11 ? 0.47F : 1.0F);
        switch (var3) {
            case 41:
            case 42:
                int var32 = var3 == 41 ? 3 : 4;

                for (int var36 = 0; var36 < var32; var36++) {
                    float var40 = (float)var36 * (float) (Math.PI * 2) / (float)var32 + (var32 == 4 ? (float) (Math.PI / 4) : 0.0F);
                    float var43 = var3 == 41 ? 2.25F : 2.5F;
                    float var46 = var3 == 41 ? (float)(26 + 3 * var36) : (float)(18 + 8 * (var36 % 2));
                    float var49 = var4 - var46;
                    Matrix4f var52 = around(var1, var40, var43, 0.0F).rotateY((float) (Math.PI / 2));
                    float var55 = gate(var49, -12.0F, -8.0F, 1.0F, 8.0F);
                    if (!(var55 < 0.01F)) {
                        dazzle(var0, var52, SILK, var49, var12 * 0.64F * var55);
                        Matrix4f var57 = offset(var52, 0.0F, 0.0F, -var43);
                        slash(var0, var57, var2, var49, 2.49F, var36 % 2 == 0 ? 0.83F : -0.74F, var12);
                        if (var49 >= 0.0F && var49 < 4.0F) {
                            ystroke(var0, var52, var2, 0.0F, 1.11F, -2.0F * var43, 0.0F, 0.06F, -2.0F * var43, 0.06F, var12);
                            IchigoFX.spray(var0, offset(var1, 0.0F, 1.09F, 0.0F), var2, var49, 1.93F, 9, 31 * var36 + 117);
                        }
                    }
                }
                break;
            case 43:
            case 47:
                coffin(var0, var1, INK, var4, var7, var8, var11, var3 == 47);
                break;
            case 44:
                for (int var31 = 0; var31 < 32; var31++) {
                    float var35 = (float)(20 + 3 * (var31 % 4));
                    float var39 = var4 - var35;
                    float var42 = var7 * 0.93F * (float)Math.sqrt((double)IchigoFX.hash(var31 * 33));
                    float var45 = (float)var31 * 2.39996F;
                    float var48 = smooth((var39 + 9.0F) / 9.0F);
                    float var51 = (1.0F - var48) * (7.9F + IchigoFX.hash(var31 + 7) * 2.13F);
                    float var54 = var42 * IchigoFX.cos(var45);
                    float var56 = var42 * IchigoFX.sin(var45);
                    float var58 = var12 * gate(var39, -13.0F, -8.0F, 1.0F, 7.0F);
                    if (!(var58 < 0.01F)) {
                        Matrix4f var59 = offset(var1, var54 + var51 * 0.14F, var51, var56 + var51 * 0.19F).rotateZ(-0.14F).rotateX(0.19F);
                        rod(var0, var59, SILK, 0.088F, 1.87F + 0.83F * IchigoFX.hash(var31 * 2 + 3), var58);
                        if (var39 >= 0.0F && var39 < 3.0F) {
                            spark(var0, offset(var1, var54, 0.18F, var56), IchigoFX.GOLD, 0.69F * IchigoFX.pulse(var39, 3.0F), var58);
                        }
                    }
                }

                bindLight(var0, var1, IchigoFX.GOLD, var4, 26.0F, 2.7F, var12);
                break;
            case 45:
                float var30 = 1.84F + 0.92F * var9 - 1.8F * smooth((var4 - 19.0F) / 7.0F);
                carapace(var0, var1, smooth(var4 / 17.0F), smooth(var10 / 8.0F), var12, var30, 5.9F);
                if (var10 >= 0.0F) {
                    plumes(var0, var1, SILK, var4, 1.0F + var7 * 0.63F * IchigoFX.ease(var10 / 7.0F), 5.83F, 27, var12, 1.34F);
                    rift(var0, var1, CORE, var10, var7, var12, 16);
                }

                orb(var0, offset(var1, 0.0F, 1.44F, 0.0F), CORE, 0.46F * var9 + 1.24F * IchigoFX.pulse(var10, 5.0F), var12, false);
                break;
            case 46:
                float var29 = (float)var6.x;
                float var34 = 1.42F + (float)var6.y;
                float var38 = (float)var6.z;

                for (int var41 = -1; var41 <= 1; var41 += 2) {
                    float var44 = var4 - (float)(var41 < 0 ? 26 : 32);
                    float var47 = gate(var44, -19.0F, -9.0F, 1.0F, 8.0F);
                    float var50 = IchigoFX.ease((var44 + 5.0F) / 5.0F);
                    if (!(var47 < 0.01F)) {
                        Matrix4f var53 = offset(var1, var29 + 0.39F * (float)var41, var34, var38);
                        spark(var0, var53, LIGHTNING, 0.79F * var47, var12);
                        if (!(var44 < -6.0F)) {
                            float var21 = var29 * (1.0F - var50);
                            float var22 = var34 * (1.0F - var50) + var50;
                            float var23 = var38 * (1.0F - var50);
                            MirrorFX.edge(var0, var1, LIGHTNING, var29 + 0.39F * (float)var41, var34, var38, var21, var22, var23, 0.19F, var12 * var47);

                            for (int var24 = 0; var24 < 7; var24++) {
                                float var25 = (float)var24 * (float) (Math.PI * 2) / 7.0F;
                                ystroke(
                                    var0,
                                    var1,
                                    LIGHTNING,
                                    var21 + 0.84F * IchigoFX.cos(var25),
                                    var22 + 0.84F * IchigoFX.sin(var25),
                                    var23,
                                    (var21 - var29) * 0.77F,
                                    var22 - var34,
                                    (var23 - var38) * 0.74F,
                                    0.14F,
                                    var12 * var47
                                );
                            }

                            fire(var0, offset(var1, var21, var22, var23), LIGHTNING, var44, 0.51F + 1.86F * IchigoFX.ease(var44 / 4.0F), var12 * var47);
                            rift(var0, var1, LIGHTNING, var44, var7, var12, 13);
                        }
                    }
                }
                break;
            case 48:
                for (int var26 = 0; var26 < 6; var26++) {
                    float var14 = (float) (Math.PI * 2) * (float)var26 / 6.0F + 0.71F * var9;
                    float var15 = var4 - (float)(18 + 4 * (var26 % 3));
                    float var16 = smooth((var15 + 6.0F) / 6.0F);
                    float var17 = var7 * 0.84F * (1.0F - var16);
                    float var18 = 1.0F + (3.35F + 1.13F * IchigoFX.sin((float)var26 * 2.19F + var4 * 0.26F)) * (1.0F - var16);
                    float var19 = gate(var15, -19.0F, -6.0F, 0.0F, 4.0F);
                    if (!(var19 < 0.01F)) {
                        Matrix4f var20 = around(var1, var14, var17, var18).rotateY((float) (Math.PI / 2));
                        orb(var0, var20, VIOLET, 0.26F + 0.62F * var19, var12 * var19, true);
                        bolt(var0, var20, VIOLET, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F - var18, -var17, var26 * 21 + (int)var4, 0.034F, var12 * var19);
                    }
                }

                for (int var27 = 18; var27 <= 26; var27 += 4) {
                    rift(var0, var1, INK, var4 - (float)var27, var7, var12, 12);
                }

                if (var10 >= 0.0F) {
                    float var28 = 0.41F + var7 * 0.82F * IchigoFX.ease(var10 / 7.0F);
                    orb(var0, offset(var1, 0.0F, 1.5F, 0.0F), VIOLET, var28, var12 * 0.91F, true);

                    for (int var33 = 0; var33 < 18; var33++) {
                        float var37 = (float)var33 * 2.39996F;
                        ystroke(
                            var0,
                            var1,
                            VIOLET,
                            1.4F * var28 * IchigoFX.cos(var37),
                            1.0F + var28 * 1.51F * IchigoFX.hash(var33 + 4),
                            1.4F * var28 * IchigoFX.sin(var37),
                            var28 * IchigoFX.cos(var37),
                            var28,
                            var28 * IchigoFX.sin(var37),
                            var28 * 0.057F,
                            var12
                        );
                    }
                }
                break;
            case 49:
                for (int var13 = 0; var13 < 5; var13++) {
                    dragon(var0, var1, var4, var13, var12, var7);
                }

                plumes(var0, var1, INK, var4, var7 * 0.73F, 1.5F + 2.0F * var9, 18, var12 * 0.63F, 0.31F);
                if (var4 > 31.0F) {
                    fire(var0, offset(var1, 0.0F, 1.08F, 0.0F), INK, var4, 2.16F * IchigoFX.ease((var4 - 31.0F) / 4.0F), var12);
                }
        }
    }

    private static record Contact(Denji.Impact event, int form, long tick) {
    }
}
