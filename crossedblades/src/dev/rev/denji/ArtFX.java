package dev.rev.denji;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.WeakHashMap;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

final class ArtFX {
    private static final int WHITE = 16776956;
    private static final int BLACK = 328976;
    private static final WeakHashMap<LivingEntity, Signature.Anchor> shots = new WeakHashMap<>();

    ArtFX() {
    }

    static void clear() {
        shots.clear();
    }

    static void receive(Signature.Anchor var0) {
        ClientLevel var1 = Minecraft.getInstance().level;
        if (var1 != null && var1.getEntity(var0.id()) instanceof LivingEntity var2) {
            shots.put(var2, var0);
        }
    }

    static void world(RenderLevelStageEvent var0, LivingEntity var1, int var2, float var3) {
        if (!(var3 < 0.0F) && !(var3 >= 24.0F) && Ichigo.is(var2)) {
            Camera var4 = var0.getCamera();
            Vec3 var5 = var1.getPosition(var0.getPartialTick());
            if (!(var5.distanceToSqr(var4.getPosition()) > 5184.0)) {
                Signature.Anchor var6 = shots.get(var1);
                boolean var7 = var6 != null && var6.form() == var2 && var6.origin().distanceToSqr(var5) < 576.0;
                Vec3 var8 = var7 ? var6.origin() : var5;
                float var9 = var7 ? var6.yaw() : var1.yBodyRot;
                float var10 = var7 ? var6.limit() : (float)Signature.stop(var1, var8, Vec3.directionFromRotation(0.0F, var9), Signature.range(var2));
                Vec3 var11 = var8.subtract(var4.getPosition());
                Matrix4f var12 = new Matrix4f(var0.getPoseStack().last().pose())
                    .translate((float)var11.x, (float)var11.y, (float)var11.z)
                    .rotateY((float) Math.PI - var9 * (float) (Math.PI / 180.0));
                VertexConsumer var13 = IchigoFX.Paint.WORLD.getBuffer(IchigoFX.Paint.PEN);
                draw(var13, var12, var2, var3, var10, var4.getEntity() == var1 && !var4.isDetached());
                IchigoFX.Paint.WORLD.endBatch(IchigoFX.Paint.PEN);
            }
        }
    }

    static void pressure(VertexConsumer var0, Matrix4f var1, int var2, float var3, boolean var4) {
        IchigoFX.Ink var5 = IchigoFX.ink(var2);
        Matrix4f var6 = new Matrix4f(var1).translate(0.0F, -1.3F, 0.0F);

        for (int var7 = 9; var7 <= 19; var7++) {
            float var8 = var3 - (float)var7;
            if (!(var8 < -3.5F) && !(var8 >= 9.0F)) {
                Pressure.Pulse var9 = Pressure.pulse(var2, var7);
                if (var9 != null) {
                    float var10 = (float)var9.outer();
                    float var11 = IchigoFX.sat(var8 / 7.0F);
                    float var12 = IchigoFX.sat((9.0F - var8) / 6.0F) * IchigoFX.sat((24.0F - var3) / 3.0F);
                    float var13 = (float)(var2 % 2 == 0 ? 1 : -1) * var3 * 0.042F;
                    float var14 = IchigoFX.sat((var8 + 3.5F) / 3.5F);
                    if (var8 < 0.0F) {
                        rim(var0, var6, var5, var10, var13, 0.3F * var14, 6);
                    } else {
                        boolean var15 = var9.kind() == 2;
                        boolean var16 = var9.kind() == 1;
                        boolean var17 = var9.kind() == 4;
                        float var18 = var15 ? var10 * (1.0F - IchigoFX.ease(var11)) + 0.25F : var10 * (0.6F + 0.4F * IchigoFX.ease(var8 / 2.6F));
                        float var19 = var16
                            ? 2.45F * IchigoFX.ease(var11)
                            : (var17 ? 2.55F * (1.0F - IchigoFX.ease(var8 / 4.0F)) : (var2 == 22 ? 0.82F * IchigoFX.ease(var11) : 0.0F));
                        rim(var0, new Matrix4f(var6).translate(0.0F, var19, 0.0F), var5, var18, var13, var12, var2 == 20 ? 3 : (var2 == 21 ? 2 : 8));
                        if (var9.inner() > 0.1) {
                            rim(var0, var6, var5, (float)var9.inner(), -var13, var12, 4);
                        }

                        if (var2 == 23) {
                            rim(var0, var6, var5, 2.8F, var13 * 3.0F, var12, 5);
                        }

                        if (var2 == 19) {
                            rim(var0, var6, var5, var10 * (1.0F - var11) + 0.16F, -var13, var12, 6);
                        }

                        IchigoFX.ring(var0, var6, var5, var8, 8.0F, var10);
                        int var20 = var2 == 16 ? 44 : (var2 == 17 ? 24 : 20);

                        for (int var21 = 0; var21 < var20; var21++) {
                            float var22 = (float) (Math.PI * 2) * (float)var21 / (float)var20 + var13 + (var2 == 22 ? var8 * 0.22F : 0.0F);
                            float var23 = IchigoFX.hash(var21 + var2 * 221);
                            float var24 = var18 * (0.54F + 0.44F * var23);
                            float var25 = IchigoFX.cos(var22) * var24;
                            float var26 = IchigoFX.sin(var22) * var24;
                            float var27 = (0.62F + 1.84F * var23) * (1.0F - var11);
                            if (!var16 && !var17) {
                                if (var2 != 22 && var2 != 15 && var2 != 19) {
                                    float var32 = var15 ? 1.54F : 0.63F;
                                    light(
                                        var0,
                                        var6,
                                        var5,
                                        var25,
                                        0.21F + var27 * 0.38F,
                                        var26,
                                        var25 * var32,
                                        0.055F,
                                        var26 * var32,
                                        var2 == 16 ? 0.065F : 0.036F,
                                        var12
                                    );
                                } else {
                                    Matrix4f var31 = new Matrix4f(var6).translate(0.0F, 0.09F + (var2 == 22 ? var11 * 2.8F : var23 * 0.75F), 0.0F);
                                    IchigoFX.arc(var0, var31, var22 - 0.92F, var22, var24, 0.073F, 0.8F, var5.edge(), var12 * 0.82F, false);
                                }
                            } else {
                                float var28 = var17 ? var19 : var19 + var27;
                                light(
                                    var0,
                                    var6,
                                    var5,
                                    var25,
                                    var28,
                                    var26,
                                    var25 * 0.96F,
                                    var17 ? var19 + var27 : var19 * 0.5F,
                                    var26 * 0.96F,
                                    0.034F,
                                    var12 * 0.84F
                                );
                            }
                        }

                        if (var2 == 22 || var2 == 14 || var2 == 21 || var2 == 24) {
                            for (int var29 = 0; var29 < 3; var29++) {
                                Matrix4f var30 = new Matrix4f(var6)
                                    .translate(0.0F, 0.54F + (float)var29 * 0.43F, 0.0F)
                                    .rotateY((float) (Math.PI * 2) * (float)var29 / 3.0F + var8 * 0.33F)
                                    .rotateZ((float)(var29 % 2 == 0 ? 1 : -1) * (var2 == 21 ? 0.39F : 0.17F));
                                IchigoFX.cut(var0, var30, var5, -1.6F, 0.49F, var18, 0.25F, var12 * (var4 ? 0.44F : 0.86F));
                            }
                        }
                    }
                }
            }
        }
    }

    private static Matrix4f at(Matrix4f var0, float var1, float var2) {
        return new Matrix4f(var0).translate(0.0F, var1, -var2);
    }

    private static void light(
        VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10
    ) {
        IchigoFX.line(var0, var1, var3, var4, var5, var6, var7, var8, var9 * 3.7F, var2.glow(), var2.flame(), var10 * 0.17F);
        IchigoFX.line(var0, var1, var3, var4, var5, var6, var7, var8, var9 * 1.32F, 328976, var2.body(), var10);
        IchigoFX.line(var0, var1, var3, var4, var5, var6, var7, var8, var9 * 0.75F, var2.flame(), var2.glow(), var10);
        IchigoFX.line(var0, var1, var3, var4, var5, var6, var7, var8, var9 * 0.24F, var2.edge(), 16776956, var10);
    }

    private static void rim(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, int var6) {
        if (!(var3 < 0.035F) && !(var5 < 0.01F)) {
            float var7 = 0.035F + 0.036F * var3;

            for (int var8 = 0; var8 < var6; var8++) {
                float var9 = (float)var8 * (float) (Math.PI * 2) / (float)var6 + var4;
                float var10 = var9 + (float) (Math.PI * 2) / (float)var6 * 0.91F;
                IchigoFX.arc(var0, var1, var9, var10, var3, var7 * 2.5F, 0.61F, var2.glow(), var5 * 0.16F, false);
                IchigoFX.arc(var0, var1, var9, var10, var3, var7 * 1.6F, 0.8F, 328976, var5, true);
                IchigoFX.arc(var0, var1, var9, var10, var3, var7, 0.89F, var2.glow(), var5, false);
                IchigoFX.arc(var0, var1, var9 + 0.06F, var10, var3, var7 * 0.34F, 0.92F, 16776956, var5, false);
                IchigoFX.arc(var0, var1, var9 - 0.27F, var10 - 0.42F, var3 + var7, var7 * 0.12F, -0.7F, var2.edge(), var5 * 0.8F, false);
            }
        }
    }

    private static void splinter(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, int var5) {
        if (!(var3 < 0.0F) && !(var3 > 7.0F)) {
            float var6 = IchigoFX.sat((7.0F - var3) / 5.0F);

            for (int var7 = 0; var7 < 17; var7++) {
                int var8 = var7 * 59 + var5;
                float var9 = IchigoFX.sat((var3 + 0.21F) / (0.36F + 6.63F * IchigoFX.hash(var8 + 4)));
                float var10 = IchigoFX.ease(var9);
                float var11 = (float)var7 * 2.4F;
                if (!(var9 >= 1.0F)) {
                    float var12 = (0.22F + IchigoFX.hash(var8 + 8)) * var4;
                    float var13 = IchigoFX.cos(var11) * var10 * var12;
                    float var14 = IchigoFX.sin(var11) * var10 * var12;
                    float var15 = (IchigoFX.hash(var8 + 102) - 0.5F) * var4 * var10;
                    light(var0, var1, var2, var13, var14, var15, var13 * 0.61F, var14 * 0.61F, var15 * 0.61F, 0.027F * var4, var6);
                }
            }
        }
    }

    private static void split(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6, float var7) {
        if (!(var3 < 0.0F) && !(var3 >= 12.0F) && !(var4 < 0.18F)) {
            float var8 = IchigoFX.sat((12.0F - var3) / 5.0F);
            float var9 = Math.min(var4, var5 * (var3 + 0.62F));

            for (int var10 = 0; var10 < 44; var10++) {
                float var11 = var4 * (float)var10 / 44.0F;
                float var12 = Math.min(var9, var4 * (float)(var10 + 1) / 44.0F);
                if (var12 <= var11) {
                    break;
                }

                float var13 = IchigoFX.sat((var3 - var11 / var5 + 0.53F) / 6.3F);
                float var14 = IchigoFX.sat(1.0F - var13) * var8;
                if (!(var14 < 0.01F)) {
                    float var15 = var6 * (0.36F + 0.72F * IchigoFX.hash(var10 + 314)) * IchigoFX.sin((float) Math.PI * (0.14F + 0.86F * var13));
                    float var16 = var7 * (0.25F + 0.79F * IchigoFX.hash(var10 + 79)) * var14;

                    for (int var17 = -1; var17 <= 1; var17 += 2) {
                        float var18 = (float)var17 * var16;
                        IchigoFX.pt(var0, var1, 0.0F, 0.076F, -var11, var2.body(), var8);
                        IchigoFX.pt(var0, var1, var18, 0.084F, -var11, var2.glow(), var14);
                        IchigoFX.pt(var0, var1, var18 * 1.2F, 0.093F, -var12, var2.glow(), var14);
                        IchigoFX.pt(var0, var1, 0.0F, 0.076F, -var12, var2.body(), var8);
                        light(var0, var1, var2, var18, var15, -var12, var18 * 0.91F, var15, -0.39F, 0.078F * var6, var14);
                        if ((var10 & 3) == 0) {
                            light(var0, var1, var2, var18 * 2.7F, var15 * 0.42F, -var12, var18 * 1.57F, var15 * 0.42F, 0.32F, 0.029F, var14);
                        }
                    }
                }
            }

            light(var0, var1, var2, 0.0F, 0.11F, -var9, 0.0F, 0.015F, -var9, 0.113F, var8);
        }
    }

    private static void pull(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, boolean var5) {
        for (int var6 = 0; var6 < 5; var6++) {
            float var7 = IchigoFX.sat((var3 - (float)var6 * 0.47F) / 8.0F);
            float var8 = IchigoFX.sin((float) Math.PI * var7);
            if (!(var8 < 0.01F)) {
                float var9 = 0.0F;
                float var10 = 0.0F;
                float var11 = 0.0F;
                float var12 = 0.0F;

                for (int var13 = 0; var13 <= 21; var13++) {
                    float var14 = (float)var13 / 21.0F;
                    float var15 = (float)var6 * (float) (Math.PI * 2) / 5.0F + var14 * 2.1F + var3 * 0.39F;
                    float var16 = IchigoFX.sat(var7 - var14 * 0.42F);
                    float var17 = (var5 ? 1.36F : 0.74F) + (var4 - 1.4F) * (1.0F - IchigoFX.ease(var16));
                    float var18 = (0.29F + 1.29F * (1.0F - var16)) * IchigoFX.sin((0.25F + 0.69F * var14) * (float) Math.PI);
                    float var19 = var18 * IchigoFX.cos(var15);
                    float var20 = 1.14F + var18 * IchigoFX.sin(var15);
                    float var21 = -var17;
                    float var22 = 0.093F * IchigoFX.sin((float) Math.PI * var14) * var8;
                    if (var13 > 0) {
                        IchigoFX.pt(var0, var1, var9, var10 + var12, var11, var2.edge(), var8);
                        IchigoFX.pt(var0, var1, var9, var10 - var12, var11, var2.body(), var8);
                        IchigoFX.pt(var0, var1, var19, var20 - var22, var21, var2.flame(), var8);
                        IchigoFX.pt(var0, var1, var19, var20 + var22, var21, var2.glow(), var8);
                    }

                    var9 = var19;
                    var10 = var20;
                    var11 = var21;
                    var12 = var22;
                }
            }
        }
    }

    static void draw(VertexConsumer var0, Matrix4f var1, int var2, float var3, float var4, boolean var5) {
        IchigoFX.Ink var6 = IchigoFX.ink(var2);
        float var7 = var3 - (float)Signature.contact(var2);
        Matrix4f var8 = at(var1, 0.068F, 0.0F);
        if (!var5 && var7 < 0.0F && var2 != 11 && var2 != 12) {
            float var9 = var2 == 22 ? 1.98F : (var2 == 23 ? 2.35F : (var2 == 16 ? 1.62F : 1.14F));
            IchigoFX.charge(var0, at(var1, var9, 0.36F), var6, var3, (float)Signature.contact(var2), var2 >= 22 ? 1.74F : 1.1F);
        }

        switch (var2) {
            case 11:
                for (int var30 = 0; var30 < 2; var30++) {
                    float var44 = var7 - (float)(6 * var30);
                    if (!(var44 < 0.0F) && !(var44 >= 6.0F)) {
                        Matrix4f var57 = at(var1, var30 == 0 ? 1.37F : 0.89F, 1.26F + IchigoFX.ease(var44 / 6.0F) * 0.99F);
                        rim(
                            var0,
                            new Matrix4f(var57).rotateX((float) (Math.PI / 2)),
                            var6,
                            0.13F + 0.73F * IchigoFX.ease(var44 / 6.0F),
                            -0.27F * var44,
                            IchigoFX.pulse(var44, 6.0F),
                            3
                        );
                        splinter(var0, var57, var6, var44, 0.78F + (float)var30 * 0.23F, 462 + var30);
                    }
                }
                break;
            case 12:
                float var29 = IchigoFX.ease(var3 / 5.0F);
                float var43 = IchigoFX.sat((12.0F - var3) / 3.0F) * var29;
                Matrix4f var56 = at(var1, 1.22F, 0.91F + 0.53F * IchigoFX.ease(var7 / 4.0F)).rotateX((float) (Math.PI / 2));
                rim(var0, var56, var6, 1.18F * var29, var3 * 0.16F, var43, 6);
                rim(var0, var56, var6, 0.96F * var29, -var3 * 0.11F, var43 * 0.81F, 3);
                if (var7 >= 0.0F && var7 < 7.0F) {
                    Matrix4f var67 = at(var1, 1.18F, 1.1F + IchigoFX.ease(var7 / 6.0F) * 2.5F).rotateZ(0.11F);
                    IchigoFX.cut(var0, var67, var6, -1.26F, 1.26F, 1.35F, 0.25F, IchigoFX.pulse(var7, 7.0F));
                }
                break;
            case 13:
            case 23:
                boolean var28 = var2 == 23;
                split(var0, var1, var6, var7, var4, var28 ? 2.5F : 1.75F, var28 ? 3.9F : 1.72F, var28 ? 1.19F : 0.52F);
                if (var7 >= 0.0F && var4 > 0.6F) {
                    IchigoFX.ring(var0, at(var8, 0.0F, Math.min(var4, 2.1F)), var6, var7, 7.0F, var28 ? 3.14F : 1.98F);
                    if (var28) {
                        for (int var42 = 0; var42 < 3; var42++) {
                            float var55 = (var7 - (float)var42) * 2.5F;
                            if (var55 > 1.0F && var55 < var4) {
                                rim(
                                    var0,
                                    at(var1, 0.3F, var55).rotateX((float) (Math.PI / 2)),
                                    var6,
                                    1.55F + (float)var42 * 0.61F,
                                    var7 * 0.32F,
                                    0.71F - (float)var42 * 0.13F,
                                    4
                                );
                            }
                        }
                    }
                }
                break;
            case 14:
                float var27 = IchigoFX.sat((var3 - 4.0F) / 2.0F) * IchigoFX.sat((17.0F - var3) / 6.0F);
                float var41 = Math.min(var4, Math.max(0.0F, var3 - 4.0F) * 1.61F);

                for (int var53 = 0; var53 < 19; var53++) {
                    float var64 = IchigoFX.hash(94 + var53) * 1.24F - 0.62F;
                    float var72 = 0.1F + 1.74F * IchigoFX.hash(222 + var53);
                    light(var0, var1, var6, var64, var72, -var41, 0.0F, 0.12F, -var41 * (0.27F + 0.73F * IchigoFX.hash(var53 + 131)), 0.021F, var27 * 0.8F);
                }

                if (var7 >= 0.0F && var7 < 9.0F) {
                    float var54 = IchigoFX.pulse(var7, 9.0F);

                    for (int var65 = -1; var65 <= 1; var65++) {
                        light(var0, var1, var6, (float)var65 * 0.19F, 1.36F, -var4, 0.0F, 0.41F, -var4, var65 == 0 ? 0.21F : 0.043F, var54);
                    }

                    for (int var66 = 0; var66 < 5; var66++) {
                        splinter(var0, at(var1, 1.18F, var4 * (0.89F - (float)var66 * 0.18F)), var6, var7 - (float)var66 * 0.49F, 0.77F, var66 * 5);
                    }
                }
                break;
            case 15:
                pull(var0, var1, var6, var3 - 1.0F, var4, var5);
                if (var7 >= 7.0F && var7 < 15.0F) {
                    Matrix4f var26 = at(var1, 1.31F, 1.95F).rotateZ(-0.77F);
                    float var40 = 2.51F * IchigoFX.ease((var7 - 7.0F) / 3.0F);
                    light(var0, var26, var6, var40, 0.0F, 0.0F, 2.0F * var40, 0.0F, 0.0F, 0.23F, IchigoFX.pulse(var7 - 7.0F, 8.0F));
                    splinter(var0, var26, var6, var7 - 8.0F, 1.28F, 25);
                }
                break;
            case 16:
                if (var7 < 0.0F) {
                    return;
                }

                for (int var24 = 0; var24 < 3; var24++) {
                    float var38 = var7 - (float)var24 * 1.42F;
                    if (!(var38 < 0.0F) && !(var38 > 10.0F)) {
                        float var51 = Math.min(7.0F, 0.66F + var38);
                        float var62 = 0.1F + (float)var24 * 0.36F;
                        rim(var0, at(var1, var62, 0.0F).rotateX(0.035F * (float)var24), var6, var51, 0.26F * var7, IchigoFX.sat((10.0F - var38) / 4.0F), 7);
                    }
                }

                for (int var25 = 0; var25 < 28; var25++) {
                    float var39 = (float)var25 * 2.4F;
                    float var52 = Math.min(var7 + 1.0F, 7.0F);
                    float var63 = var52 * IchigoFX.cos(var39);
                    float var71 = var52 * IchigoFX.sin(var39);
                    float var74 = (0.47F + IchigoFX.hash(var25 + 62) * 1.54F) * IchigoFX.sat((10.0F - var7) / 5.0F);
                    light(var0, var1, var6, var63, var74, var71, 0.16F * var63, var74, 0.16F * var71, 0.051F, IchigoFX.sat((9.0F - var7) / 5.0F));
                }
                break;
            case 17:
                if (var7 < 0.0F) {
                    return;
                }

                float var23 = IchigoFX.pulse(var7, 8.0F);
                light(var0, var1, var6, 0.0F, 0.74F, -var4, 0.0F, -1.23F, -var4, 0.27F, var23);

                for (int var37 = 1; var37 <= 10; var37++) {
                    float var50 = var7 - (float)var37 * 0.28F;
                    if (!(var50 <= 0.0F) && !(var50 >= 6.0F)) {
                        Matrix4f var61 = at(var1, 1.3F, (float)var37 * 0.098F * var4);
                        float var70 = 2.64F * IchigoFX.ease(var50 / 3.0F);
                        light(var0, var61, var6, 0.0F, var70, 0.0F, 0.0F, 2.0F * var70, 0.0F, 0.09F, IchigoFX.pulse(var50, 6.0F));
                        if (var37 % 3 == 0) {
                            rim(var0, var61.rotateX((float) (Math.PI / 2)).scale(0.28F, 1.0F, 1.0F), var6, var70, var7 * 0.29F, IchigoFX.pulse(var50, 6.0F), 3);
                        }
                    }
                }
                break;
            case 18:
                float var22 = IchigoFX.sat(var3 / 12.0F) * IchigoFX.sat((24.0F - var3) / 3.0F);

                for (int var36 = 0; var36 < 28; var36++) {
                    float var49 = var4 * ((float)var36 + 0.5F) / 28.0F;
                    float var60 = IchigoFX.sat((var7 + 1.0F) / 5.0F);
                    float var69 = 1.0F - IchigoFX.ease(var60);
                    float var73 = (float)(var36 % 2 == 0 ? -1 : 1) * (0.24F + 2.41F * var69);
                    float var76 = (1.0F + 4.0F * IchigoFX.hash(var36 + 72)) * var22;
                    if (!(var49 < 1.0F) || !var5) {
                        light(var0, var1, var6, var73, var76, -var49, var73 * 0.43F, var76, -0.27F, 0.057F * var22, var22 * 0.74F);
                    }
                }

                if (var7 >= 0.0F) {
                    split(var0, var1, var6, var7, var4, 12.0F, 4.5F, 2.12F * IchigoFX.sat((5.0F - var7) / 5.0F));
                }
                break;
            case 19:
                if (var7 < 0.0F || var7 >= 13.0F) {
                    return;
                }

                float var21 = var4 * IchigoFX.sat(1.0F - Math.abs(var7 - 6.0F) / 6.0F);
                float var35 = IchigoFX.sat(var7 * 2.0F) * IchigoFX.sat(13.0F - var7);
                if (var5 && var21 < 1.0F) {
                    return;
                }

                Matrix4f var48 = at(var1, 1.08F, var21).rotateZ(0.22F * IchigoFX.sin(var7 * 0.4F));
                rim(var0, var48, var6, 1.38F, var7 * 0.85F, var35, 4);
                rim(var0, var48, var6, 0.83F, -var7 * 0.51F, var35, 3);

                for (int var59 = 0; var59 < 6; var59++) {
                    float var68 = (float)var59 * (float) (Math.PI * 2) / 6.0F + var7 * 0.85F;
                    light(
                        var0,
                        var48,
                        var6,
                        IchigoFX.cos(var68) * 1.29F,
                        0.0F,
                        IchigoFX.sin(var68) * 1.29F,
                        IchigoFX.cos(var68) * 0.76F,
                        0.13F,
                        IchigoFX.sin(var68) * 0.76F,
                        0.087F,
                        var35
                    );
                }
                break;
            case 20:
            case 21:
                for (int var20 = 0; var20 < 3; var20++) {
                    float var34 = var3 - (float)(var2 == 20 ? 5 + 6 * var20 : (var20 == 0 ? 6 : (var20 == 1 ? 11 : 17)));
                    if (!(var34 < 0.0F) && !(var34 >= 6.0F)) {
                        int var47 = var20 == 1 ? -1 : 1;
                        Matrix4f var58 = at(var1, 1.15F, var2 == 20 ? 2.1F + (float)var20 * 0.93F : 2.22F).rotateZ((float)var47 * 0.76F);
                        float var13 = IchigoFX.ease(var34 / 3.0F);
                        float var14 = IchigoFX.pulse(var34, 6.0F);
                        if (var2 == 20) {
                            rim(var0, new Matrix4f(var58).rotateX((float) (Math.PI / 2)), var6, 0.45F + var13 * 0.84F, -var34 * 0.29F, var14, 3);

                            for (int var15 = 0; var15 < 7; var15++) {
                                light(var0, var58, var6, 0.23F * (float)(var15 - 3), 0.0F, -var13, 0.0F, 0.08F, -1.65F, 0.032F, var14);
                            }
                        } else {
                            for (int var75 = 0; var75 < (var20 == 2 ? 2 : 1); var75++) {
                                IchigoFX.Ink var16 = IchigoFX.bladeInk(var2, var20 == 1 || var75 == 1);
                                float var17 = 1.72F * var13 + 0.43F;
                                light(var0, var58, var16, (float)var47 * var17, 0.0F, 0.0F, (float)(var47 * 2) * var17, 0.0F, 0.0F, 0.17F, var14);
                                var58.rotateZ((float) (Math.PI / 2));
                            }
                        }

                        splinter(var0, var58, var6, var34, 0.81F + (float)var20 * 0.16F, var20 * 79);
                    }
                }
                break;
            case 22:
                if (var7 < 0.0F) {
                    return;
                }

                float var19 = IchigoFX.pulse(var7, 8.0F);

                for (int var31 = 0; var31 < 6; var31++) {
                    Matrix4f var45 = new Matrix4f(var1).translate(0.0F, 1.77F, 0.0F).rotateX(-0.044F).rotateZ((float)var31 * (float) Math.PI / 6.0F);
                    light(var0, var45, var6, 0.0F, 0.0F, -var4, 0.24F, 0.0F, -var4 + 0.34F, 0.19F, var19);
                }

                for (int var32 = 0; var32 < 4; var32++) {
                    float var46 = IchigoFX.sat((var7 - (float)var32 * 0.92F) / 4.0F);
                    rim(
                        var0,
                        at(var1, 1.7F - var46 * 0.58F, var4 * var46).rotateX((float) (Math.PI / 2)),
                        var6,
                        0.66F + var46,
                        var7 * 0.29F,
                        IchigoFX.sin((float) Math.PI * var46),
                        4
                    );
                }

                if (var7 >= 7.0F) {
                    for (int var33 = -1; var33 < 2; var33 += 2) {
                        IchigoFX.cut(
                            var0,
                            at(var1, 1.27F, 1.1F).rotateZ(0.77F * (float)var33),
                            IchigoFX.bladeInk(22, var33 < 0),
                            (float)var33 * 1.12F,
                            (float)(-var33) * 1.12F,
                            1.89F,
                            0.24F,
                            IchigoFX.pulse(var7 - 7.0F, 7.0F)
                        );
                    }
                }
                break;
            case 24:
                for (int var18 = 0; var18 < 2; var18++) {
                    float var10 = var7 - (float)(7 * var18);
                    if (!(var10 < 0.0F) && !(var10 > 8.0F)) {
                        float var11 = Math.min(var4, (var10 + 0.6F) * 2.6F);
                        float var12 = IchigoFX.sat((var4 / 2.6F + 0.84F - var10) * 1.54F);
                        if (var11 > 0.19F && var12 > 0.01F) {
                            IchigoFX.crescent(
                                var0,
                                at(var1, 1.32F, var11).rotateZ(var18 == 0 ? 0.83F : -0.83F),
                                var18 == 0 ? var6 : IchigoFX.ink(23),
                                var10,
                                var11,
                                1.3F + IchigoFX.ease(var10 / 6.0F) * 1.82F,
                                var12
                            );
                        }
                    }
                }
        }
    }
}
