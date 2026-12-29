package dev.rev.denji;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Locale;
import java.util.WeakHashMap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

final class MirrorFX {
    private static final int ICE = 16449535;
    private static final WeakHashMap<LivingEntity, MirrorFX.Cast> casts = new WeakHashMap<>();

    MirrorFX() {
    }

    static void clear() {
        casts.clear();
        NineFX.clear();
    }

    static void hit(Denji.Impact var0, int var1, long var2) {
        NineFX.hit(var0, var1, var2);
    }

    private static Matrix4f at(Matrix4f var0, Vec3 var1) {
        return new Matrix4f(var0).translate((float)var1.x, (float)var1.y, (float)var1.z);
    }

    static IchigoFX.Ink palette(int var0) {
        if (Nine.is(var0)) {
            return NineFX.dye(var0);
        } else {
            int var1 = Ichigo.color(var0);
            int var2 = var0 == 31 ? 2583802 : (var0 == 32 ? 16011753 : 16740920);
            return new IchigoFX.Ink(
                IchigoFX.mix(328986, var2, 0.18F),
                IchigoFX.mix(1318979, var2, 0.56F),
                IchigoFX.mix(var1, var2, 0.53F),
                IchigoFX.mix(var1, 16449535, 0.72F),
                var1
            );
        }
    }

    private static Vec3 endpoint(LivingEntity var0, Vec3 var1, float var2, float var3, double var4) {
        Vec3 var6 = var1.add(Vec3.directionFromRotation(var3, var2).scale(var4));
        return var0.level().clip(new ClipContext(var1, var6, Block.COLLIDER, Fluid.NONE, var0)).getLocation();
    }

    static void world(RenderLevelStageEvent var0, LivingEntity var1, Denji.State var2, float var3) {
        int var4 = var2.form();
        Denji.Move var5 = var2.move();
        boolean var6 = Nine.is(var4);
        if (var6 && !var1.isInvisible() && !var1.isSpectator()) {
            NineFX.impacts(var0.getPoseStack().last().pose(), var0.getCamera().getPosition(), var2, var1.level().getGameTime(), var0.getPartialTick());
        }

        if ((!var6 || !Strike.replaces(var5.name().toLowerCase(Locale.ROOT))) && (!var6 || var5 != Denji.Move.PLUNGE && !var5.dodge())) {
            int var7 = var5 == Denji.Move.SHIFT && Mirror.is(var2.target()) ? var2.target() : var4;
            int var8 = var5 == Denji.Move.SHIFT && Nine.is(var7) ? Release.length(var7) : var5.length;
            if (Mirror.is(var4) && var5 != Denji.Move.IDLE && !(var3 < 0.0F) && (var5 == Denji.Move.GUARD || !(var3 >= (float)var8))) {
                float var9 = var0.getPartialTick();
                Vec3 var10 = var1.getPosition(var9);
                Vec3 var11 = var0.getCamera().getPosition();
                if (!(var11.distanceToSqr(var10) > 7744.0) && !var1.isInvisible() && !var1.isSpectator()) {
                    if (var5 == Denji.Move.EXECUTION) {
                        casts.remove(var1);
                        CombatFX.world(var0, var1, var4, "execution", var3, var2.target());
                    } else {
                        float var12 = (float)var1.tickCount + var9 - var3;
                        MirrorFX.Cast var13 = casts.get(var1);
                        if (var13 == null || var13.move != var5 || Math.abs(var12 - var13.birth) > 3.5F) {
                            var13 = new MirrorFX.Cast(var1, var5, var12, var9);
                            casts.put(var1, var13);
                        }

                        float var14 = var1.getViewYRot(var9);
                        float var15 = var1.getViewXRot(var9);
                        boolean var16 = var0.getCamera().getEntity() == var1 && !var0.getCamera().isDetached();
                        IchigoFX.Ink var17 = palette(var7);
                        Matrix4f var18 = var0.getPoseStack().last().pose();
                        Matrix4f var19 = at(var18, var10.subtract(var11)).rotateY((float) Math.PI - var14 * (float) (Math.PI / 180.0));
                        VertexConsumer var20 = IchigoFX.Paint.WORLD.getBuffer(IchigoFX.Paint.PEN);
                        if (var5 == Denji.Move.WAVE || var5 == Denji.Move.CROSS) {
                            boolean var29 = var5 == Denji.Move.CROSS;
                            int var34 = var29 ? 13 : 9;
                            if (var13.origin == null || var3 < (float)var34) {
                                var13.yaw = var14;
                                var13.pitch = var29 ? 0.0F : var15;
                                var13.origin = var1.getEyePosition(var9).add(0.0, var29 ? -0.5 : -0.21, 0.0);
                                var13.limit = (float)var13.origin.distanceTo(endpoint(var1, var13.origin, var13.yaw, var13.pitch, var29 ? 14.0 : 22.0));
                            }

                            Matrix4f var38 = at(var18, var13.origin.subtract(var11))
                                .rotateY((float) Math.PI - var13.yaw * (float) (Math.PI / 180.0))
                                .rotateX(-var13.pitch * (float) (Math.PI / 180.0));
                            if (var6) {
                                float var40 = var13.limit;
                                if (var4 == 48 && !var29 && var3 >= (float)var34) {
                                    var40 = NineFX.stop(var2, var1, var13.origin, var13.limit);
                                }

                                NineFX.shot(var20, var38, var17, var4, var3 - (float)var34, var40, var29, var16);
                            } else {
                                emit(var20, var38, var17, var3 - (float)var34, var13.limit, var29, var16);
                            }
                        } else if (var5 == Denji.Move.ULTIMATE || var5 == Denji.Move.GRIP) {
                            boolean var28;
                            var28 = var5 == Denji.Move.GRIP;
                            label327:
                            if (var13.target == null || var3 < (float)(var28 ? 8 : 26)) {
                                if (var1.level().getEntity(var2.target()) instanceof LivingEntity var32 && var32 != var1) {
                                    var13.target = var32.getPosition(var9);
                                    break label327;
                                }

                                if (var13.target == null) {
                                    Vec3 var37 = endpoint(var1, var1.getEyePosition(var9), var14, 0.0F, var28 ? 7.0 : 6.0);
                                    var13.target = new Vec3(var37.x, var10.y, var37.z);
                                }
                            }

                            Matrix4f var33 = at(var18, var13.target.subtract(var11));
                            if (var28 && var6) {
                                NineFX.grip(var20, var33, var17, var4, var3, var10.subtract(var13.target), var16);
                            } else if (var28) {
                                bind(var20, var33, var17, var3, var10.subtract(var13.target), var16);
                            } else if (var6) {
                                NineFX.ultimate(var20, var33, var17, var4, var3, var11.subtract(var13.target), var10.subtract(var13.target));
                            } else {
                                prison(var20, var33, var17, var3, var4);
                            }
                        } else if (var6 && var5 == Denji.Move.SIGNATURE) {
                            label267:
                            if ((var4 == 44 || var4 == 46 || var4 == 49) && (var13.target == null || var3 < 14.0F)) {
                                if (var1.level().getEntity(var2.target()) instanceof LivingEntity var26 && var26 != var1) {
                                    var13.target = var26.getPosition(var9);
                                    break label267;
                                }

                                var13.target = endpoint(var1, var1.getEyePosition(var9), var14, var15, var4 == 46 ? 15.0 : 3.0).add(0.0, -1.0, 0.0);
                            }

                            if (var13.origin == null || var3 < 14.0F) {
                                var13.origin = var10;
                                var13.yaw = var14;
                            }

                            boolean var27 = var4 == 42 || var4 == 47;
                            Vec3 var31 = var27 ? var10 : var13.origin;
                            float var35 = (float) Math.PI - (var27 ? var14 : var13.yaw) * (float) (Math.PI / 180.0);
                            Matrix4f var39 = at(var18, var31.subtract(var11)).rotateY(var35);
                            NineFX.signature(
                                var20,
                                var39,
                                var17,
                                var4,
                                var3,
                                var16,
                                var13.start.subtract(var31).yRot(-var35),
                                var13.target == null ? Vec3.ZERO : var13.target.subtract(var31).yRot(-var35)
                            );
                        } else if (var6 && var5 == Denji.Move.BURST) {
                            if (var13.origin == null || var3 < 12.0F || var4 == 41 || (var4 == 42 || var4 == 46 || var4 == 48) && var3 >= 18.0F && var3 < 19.0F
                                )
                             {
                                var13.origin = var10;
                                var13.yaw = var14;
                            }

                            NineFX.burst(
                                var20,
                                at(var18, var13.origin.subtract(var11)).rotateY((float) Math.PI - var13.yaw * (float) (Math.PI / 180.0)),
                                var17,
                                var4,
                                var3,
                                var16
                            );
                        } else if (!var6 || var5 != Denji.Move.SHIFT && var5 != Denji.Move.TRANSFORM) {
                            if (!var6 || var5 != Denji.Move.DASH && !var5.dodge()) {
                                if (!var6 || var5 != Denji.Move.GUARD && var5 != Denji.Move.PARRY) {
                                    if (var5 != Denji.Move.DASH && !var5.dodge()) {
                                        switch (var5) {
                                            case SHIFT:
                                            case TRANSFORM:
                                                bloom(var20, var19, var17, var3, var16);
                                                break;
                                            case BURST:
                                                shock(var20, var19, var17, var3 - 12.0F, var4);
                                                break;
                                            case GUARD:
                                            case SIGNATURE:
                                            case PARRY:
                                                mirror(
                                                    var20,
                                                    new Matrix4f(var19).translate(0.0F, 1.28F, 0.0F).rotateX(-var15 * 0.72F * (float) (Math.PI / 180.0)),
                                                    var17,
                                                    var3,
                                                    var16,
                                                    var5
                                                );
                                                break;
                                            case FLURRY:
                                            case SLASH1:
                                            case SLASH2:
                                            case SLASH3:
                                            case SLASH4:
                                            case SLASH5:
                                            case COUNTER:
                                            case SMASH:
                                            case LUNGE:
                                            case PLUNGE:
                                            case OVERDRIVE:
                                                slashes(var20, var19, var17, var3, var5, var16, var4);
                                        }
                                    } else {
                                        int var21 = (int)Math.min(3.0, Math.floor((double)(var3 / 1.65F)));
                                        if (var13.echoes[var21] == null) {
                                            var13.echoes[var21] = var21 == 0 ? var13.start : var10;
                                        }

                                        for (int var22 = 0; var22 <= var21; var22++) {
                                            Vec3 var23 = var22 == 0 ? var13.start : var13.echoes[var22];
                                            if (var23 != null && !(var23.distanceToSqr(var10) < 0.15) && !(var23.distanceToSqr(var11) < 0.46)) {
                                                float var24 = var3 - (float)var22 * 1.65F;
                                                float var25 = IchigoFX.sat(((float)var5.length - var3) / 3.0F)
                                                    * IchigoFX.sat((float)(var22 == 0 ? 11 : 6) - var24)
                                                    * IchigoFX.sat(var24 * 1.8F)
                                                    * (var22 == 0 ? 0.86F : 0.47F);
                                                if (var25 > 0.01F) {
                                                    ghost(
                                                        var20,
                                                        at(var18, var23.subtract(var11)).rotateY((float) Math.PI - var13.heading * (float) (Math.PI / 180.0)),
                                                        var17,
                                                        var24,
                                                        var25,
                                                        var22 == 0
                                                    );
                                                }
                                            }
                                        }

                                        motion(
                                            var20,
                                            var19,
                                            var17,
                                            var3,
                                            (float)var5.length,
                                            var10.subtract(var13.start).yRot(var14 * (float) (Math.PI / 180.0) - (float) Math.PI),
                                            var16
                                        );
                                    }
                                } else {
                                    NineFX.guard(var20, var19, var17, var4, var3, var5, var16);
                                }
                            } else {
                                NineFX.step(
                                    var20,
                                    var19,
                                    var17,
                                    var4,
                                    var3,
                                    (float)var5.length,
                                    var10.subtract(var13.start).yRot(var14 * (float) (Math.PI / 180.0) - (float) Math.PI),
                                    var16
                                );
                            }
                        } else {
                            NineFX.shift(var20, var19, var17, var7, 50.0F * var3 / (float)var8, var16);
                        }

                        IchigoFX.Paint.WORLD.endBatch(IchigoFX.Paint.PEN);
                    }
                }
            } else {
                casts.remove(var1);
            }
        } else {
            casts.remove(var1);
        }
    }

    static void wire(
        VertexConsumer var0,
        Matrix4f var1,
        float var2,
        float var3,
        float var4,
        float var5,
        float var6,
        float var7,
        float var8,
        int var9,
        int var10,
        float var11
    ) {
        if (!(var11 < 0.005F) && !(var8 < 2.0E-4F)) {
            float var12 = var5 - var2;
            float var13 = var6 - var3;
            float var14 = var7 - var4;
            float var15 = (float)Math.sqrt((double)(var12 * var12 + var14 * var14));
            float var16 = (float)Math.sqrt((double)(var15 * var15 + var13 * var13));
            if (!(var16 < 0.001F)) {
                float var17 = var15 > 1.0E-4F ? -var14 / var15 : 1.0F;
                float var18 = var15 > 1.0E-4F ? var12 / var15 : 0.0F;

                for (int var19 = 0; var19 < 2; var19++) {
                    float var20 = var19 == 0 ? var17 * var8 : -var13 * var18 / var16 * var8;
                    float var21 = var19 == 0 ? 0.0F : var15 / var16 * var8;
                    float var22 = var19 == 0 ? var18 * var8 : var13 * var17 / var16 * var8;
                    IchigoFX.pt(var0, var1, var2 - var20, var3 - var21, var4 - var22, var9, var11);
                    IchigoFX.pt(var0, var1, var2 + var20, var3 + var21, var4 + var22, var9, var11);
                    IchigoFX.pt(var0, var1, var5 + var20, var6 + var21, var7 + var22, var10, var11);
                    IchigoFX.pt(var0, var1, var5 - var20, var6 - var21, var7 - var22, var10, var11);
                }
            }
        }
    }

    static void edge(
        VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10
    ) {
        wire(var0, var1, var3, var4, var5, var6, var7, var8, var9 * 3.7F, var2.flame(), var2.glow(), var10 * 0.18F);
        wire(var0, var1, var3, var4, var5, var6, var7, var8, var9, var2.glow(), var2.edge(), var10);
        wire(var0, var1, var3, var4, var5, var6, var7, var8, var9 * 0.37F, var2.edge(), 16449535, var10);
    }

    private static void shard(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5) {
        if (!(var5 < 0.008F) && !(var3 < 0.001F) && !(var4 < 0.001F)) {
            float var6 = -var4 * 0.24F;

            for (int var7 = 0; var7 < 4; var7++) {
                float var8 = (float)var7 * (float) Math.PI * 0.5F;
                float var9 = var3 * IchigoFX.cos(var8);
                float var10 = var3 * 0.64F * IchigoFX.sin(var8);
                float var11 = -var3 * IchigoFX.sin(var8);
                float var12 = var3 * 0.64F * IchigoFX.cos(var8);
                int var13 = var7 == 0 ? var2.edge() : (var7 == 1 ? var2.flame() : (var7 == 2 ? var2.dark() : var2.body()));
                int var14 = var7 == 3 ? var2.glow() : (var7 == 1 ? var2.dark() : var2.flame());
                IchigoFX.pt(var0, var1, 0.0F, var4, 0.0F, 16449535, var5);
                IchigoFX.pt(var0, var1, var9, var6, var10, var13, var5);
                IchigoFX.pt(var0, var1, var11, var6, var12, var14, var5);
                IchigoFX.pt(var0, var1, 0.0F, var4, 0.0F, 16449535, var5);
                IchigoFX.pt(var0, var1, 0.0F, -var4, 0.0F, var2.glow(), var5);
                IchigoFX.pt(var0, var1, var11, var6, var12, var2.body(), var5);
                IchigoFX.pt(var0, var1, var9, var6, var10, var13, var5);
                IchigoFX.pt(var0, var1, 0.0F, -var4, 0.0F, var2.glow(), var5);
                if (var7 % 2 == 0) {
                    wire(var0, var1, var9, var6, var10, 0.0F, var4, 0.0F, Math.min(0.018F, var3 * 0.082F), var2.glow(), 16449535, var5);
                }
            }
        }
    }

    static void gem(
        VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10
    ) {
        shard(var0, new Matrix4f(var1).translate(var3, var4, var5).rotateY(var6).rotateZ(var7), var2, var8, var9, var10);
    }

    static void loop(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, int var3, float var4, float var5, float var6, float var7, float var8) {
        if (!(var4 < 0.01F) && !(var8 < 0.01F)) {
            for (int var9 = 0; var9 < var3; var9++) {
                float var10 = var6 + (float) (Math.PI * 2) * (float)var9 / (float)var3;
                float var11 = var10 + (float) (Math.PI * 2) / (float)var3;
                wire(
                    var0,
                    var1,
                    var4 * IchigoFX.cos(var10),
                    var5,
                    var4 * IchigoFX.sin(var10),
                    var4 * IchigoFX.cos(var11),
                    var5,
                    var4 * IchigoFX.sin(var11),
                    var7 * 2.6F,
                    var2.body(),
                    var2.flame(),
                    var8 * 0.34F
                );
                wire(
                    var0,
                    var1,
                    var4 * IchigoFX.cos(var10),
                    var5,
                    var4 * IchigoFX.sin(var10),
                    var4 * IchigoFX.cos(var11),
                    var5,
                    var4 * IchigoFX.sin(var11),
                    var7,
                    var2.glow(),
                    var2.edge(),
                    var8
                );
            }
        }
    }

    private static void seal(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, int var6) {
        if (!(var5 < 0.01F) && !(var3 < 0.02F)) {
            float var7 = Math.min(0.028F, 0.014F * var3);
            loop(var0, var1, var2, 36, var3, 0.0F, var4, var7, var5);
            loop(var0, var1, var2, var6, var3 * 0.93F, 0.013F, var4, var7 * 0.88F, var5);
            loop(var0, var1, var2, var6, var3 * 0.77F, 0.024F, -var4 * 0.91F, var7 * 0.5F, var5 * 0.86F);

            for (int var8 = 0; var8 < var6; var8++) {
                float var9 = (float) (Math.PI * 2) * (float)var8 / (float)var6 + var4;
                float var10 = IchigoFX.cos(var9);
                float var11 = IchigoFX.sin(var9);

                for (int var15 : new int[]{-1, 1}) {
                    wire(
                        var0,
                        var1,
                        var3 * 0.98F * var10,
                        0.016F,
                        var3 * 0.98F * var11,
                        var3 * (0.89F * var10 + 0.047F * var11 * (float)var15),
                        0.016F,
                        var3 * (0.89F * var11 - 0.047F * var10 * (float)var15),
                        var7,
                        var2.edge(),
                        var2.glow(),
                        var5
                    );
                    float var16 = var9 + (float)var15 * 0.115F;
                    wire(
                        var0,
                        var1,
                        var3 * 0.99F * IchigoFX.cos(var16),
                        0.014F,
                        var3 * 0.99F * IchigoFX.sin(var16),
                        var3 * 0.94F * IchigoFX.cos(var16),
                        0.014F,
                        var3 * 0.94F * IchigoFX.sin(var16),
                        var7 * 0.84F,
                        var2.edge(),
                        16449535,
                        var5
                    );
                }

                IchigoFX.arc(
                    var0, var1, var9 + 0.04F, var9 + (float) (Math.PI * 2) / (float)var6 * 0.64F, var3 * 1.06F, var7 * 1.8F, 0.29F, var2.glow(), var5, false
                );
            }
        }
    }

    static void shards(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, float var5, int var6) {
        if (!(var3 < 0.0F) && !(var3 >= var4)) {
            for (int var7 = 0; var7 < var6; var7++) {
                float var8 = var3 / var4 * (0.94F + 0.54F * IchigoFX.hash(var7 * 73 + 1));
                float var9 = (float)var7 * 2.39996F;
                float var10 = IchigoFX.ease(var8);
                if (!(var8 >= 1.0F)) {
                    float var11 = var10 * var5 * (0.38F + 0.63F * IchigoFX.hash(var7 * 17 + 7));
                    float var12 = (IchigoFX.hash(var7 * 31 + 6) - 0.23F) * var5;
                    float var13 = var11 * IchigoFX.cos(var9);
                    float var14 = var11 * IchigoFX.sin(var9);
                    float var15 = var10 * var12 - var8 * var8 * var5 * 0.61F;
                    float var16 = IchigoFX.sat((1.0F - var8) * 3.0F);
                    IchigoFX.line(
                        var0, var1, var13, var15, var14, var13 * 0.35F, var15 * 0.29F, var14 * 0.35F, 0.021F + var5 * 0.006F, var2.flame(), var2.edge(), var16
                    );
                    gem(
                        var0,
                        var1,
                        var2,
                        var13,
                        var15,
                        var14,
                        var9 + var8 * 5.0F,
                        var8 * 7.0F + (float)var7,
                        0.038F + var5 * 0.008F,
                        0.078F + var5 * 0.04F * IchigoFX.hash(var7 * 9 + 2),
                        var16
                    );
                }
            }
        }
    }

    private static void bloom(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, boolean var4) {
        float var5 = IchigoFX.ease(var3 / 13.0F);
        float var6 = IchigoFX.ease((var3 - 16.0F) / 10.0F);
        float var7 = IchigoFX.sat(var3 / 4.0F) * IchigoFX.sat((32.0F - var3) / 9.0F);
        seal(var0, new Matrix4f(var1).translate(0.0F, 0.055F, 0.0F), var2, 0.65F + var5 * 1.1F + var6 * 1.63F, var3 * 0.096F, var7, 8);

        for (int var8 = 0; var8 < 12; var8++) {
            float var9 = (float)var8 * (float) (Math.PI * 2) / 12.0F + var3 * 0.085F + var5 * 1.3F - var6 * 1.18F;
            float var10 = IchigoFX.sin(var9);
            float var11 = IchigoFX.cos(var9);
            float var12 = 0.1F + (var8 % 2 == 0 ? 1.5F : 1.05F) * var5 + 0.27F * IchigoFX.sin(var3 * 0.28F + (float)var8) + var6 * 1.6F;
            float var13 = (2.32F - 1.48F * var5 + 2.72F * var6) * (var8 % 2 == 0 ? 1.0F : 0.87F);
            gem(var0, var1, var2, var11 * var13, var12, var10 * var13, var9 * 1.51F, var3 * 0.15F + (float)var8, 0.181F, 0.54F, var7 * (var4 ? 0.42F : 0.92F));
            IchigoFX.line(var0, var1, var11 * var13, var12, var10 * var13, -var10 * 0.37F, var12 * 0.81F, var11 * 0.37F, 0.052F, var2.body(), var2.glow(), var7);
        }

        for (int var14 = 0; var14 < 3; var14++) {
            float var15 = 0.24F + var5 * (0.6F + (float)var14 * 0.44F) + var6 * 0.6F;
            Matrix4f var16 = new Matrix4f(var1).translate(0.0F, var15, 0.0F).rotateZ(0.27F * IchigoFX.sin(var3 * 0.2F + (float)var14));
            float var17 = var3 * 0.23F + (float)(var14 * 2);
            IchigoFX.arc(var0, var16, var17 - 3.5F, var17, 1.64F - 0.73F * var5 + var6 * 1.31F, 0.142F, 0.78F, var2.glow(), var7 * 0.84F, false);
            IchigoFX.arc(var0, var16, var17 - 2.94F, var17, 1.65F - 0.73F * var5 + var6 * 1.31F, 0.026F, 0.71F, 16449535, var7, false);
        }

        shards(var0, new Matrix4f(var1).translate(0.0F, 1.0F, 0.0F), var2, var3 - 16.0F, 14.0F, 3.68F, 26);
    }

    private static void ghost(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, boolean var5) {
        float var6 = IchigoFX.ease((var3 - 3.0F) / 6.0F);
        var1.translate(0.0F, 0.03F * var6, 0.0F).rotateX(-0.14F);
        gem(var0, var1, var2, 0.0F, 1.64F + var6 * 0.46F, 0.0F, 0.77F, 0.0F, 0.25F, 0.31F, var4);
        gem(var0, var1, var2, 0.0F, 1.07F, 0.0F, 0.87F, 0.0F, 0.38F, 0.54F, var4);

        for (int var10 : new int[]{-1, 1}) {
            gem(var0, var1, var2, (float)var10 * (0.365F + var6 * 0.32F), 1.17F, 0.08F, 0.0F, (float)var10 * 0.28F, 0.13F, 0.41F, var4);
            gem(var0, var1, var2, (float)var10 * (0.16F + var6 * 0.19F), 0.41F, (float)var10 * 0.16F, 0.6F, (float)var10 * 0.18F, 0.15F, 0.48F, var4);
            edge(var0, var1, var2, 0.08F * (float)var10, 1.7F, -0.127F, 0.18F * (float)var10, 1.94F, -0.18F, 0.027F, var4);
            edge(var0, var1, var2, (float)var10 * 0.27F, 1.34F, 0.0F, (float)var10 * 0.34F, 0.16F, 0.39F, 0.044F, var4 * 0.77F);
        }

        if (var5) {
            for (int var11 = 0; var11 < 4; var11++) {
                float var12 = var3 * 0.14F + (float)var11 * (float) Math.PI * 0.5F;
                gem(var0, var1, var2, 0.72F * IchigoFX.cos(var12), 1.09F + 0.66F * IchigoFX.sin(var12), 0.31F, 0.6F, var12, 0.105F, 0.21F, var4);
            }

            shards(var0, new Matrix4f(var1).translate(0.0F, 1.0F, 0.0F), var2, var3 - 4.0F, 6.0F, 1.84F, 9);
        }
    }

    private static void motion(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, Vec3 var5, boolean var6) {
        float var7 = IchigoFX.sat(var3 * 0.94F) * IchigoFX.sat((var4 - var3) / 4.0F) * (var6 ? 0.54F : 1.0F);
        if (var5.lengthSqr() > 0.03 && var5.lengthSqr() < 256.0) {
            for (int var8 = 0; var8 < 8; var8++) {
                float var9 = (float)(var8 % 2 == 0 ? 1 : -1) * (0.31F + 0.33F * IchigoFX.hash(var8 * 69));
                float var10 = 0.16F + IchigoFX.hash(var8 + 9) * 1.39F;
                float var11 = 0.36F + 0.62F * IchigoFX.hash(var8 + 23);
                IchigoFX.line(
                    var0,
                    var1,
                    var9,
                    var10,
                    0.0F,
                    (float)var5.x * var11,
                    (float)var5.y * var11,
                    (float)var5.z * var11,
                    0.041F,
                    var2.body(),
                    var2.glow(),
                    var7
                );
                IchigoFX.line(
                    var0,
                    var1,
                    var9,
                    var10,
                    0.0F,
                    (float)var5.x * var11 * 0.68F,
                    (float)var5.y * var11 * 0.68F,
                    (float)var5.z * var11 * 0.68F,
                    0.012F,
                    var2.glow(),
                    16449535,
                    var7
                );
            }
        }
    }

    private static void emit(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, float var4, boolean var5, boolean var6) {
        if (!(var4 < 0.18F)) {
            float var7 = IchigoFX.sat((var3 + (float)(var5 ? 13 : 9)) / 6.0F) * IchigoFX.sat((7.0F - var3) / 6.0F);
            float var8 = Math.min(var4, 0.96F);
            Matrix4f var9 = new Matrix4f(var1).translate(0.0F, 0.0F, -var8);
            Matrix4f var10 = new Matrix4f(var9).rotateX((float) (Math.PI / 2));
            seal(
                var0,
                var10,
                var2,
                (0.36F + 0.45F * var7 + 0.36F * IchigoFX.ease(var3 / 4.0F)) * var7,
                var3 * 0.153F,
                var7 * (var6 ? 0.48F : 1.0F),
                var5 ? 8 : 6
            );

            for (int var11 = 0; var11 < (var5 ? 4 : 6); var11++) {
                float var12 = (float) (Math.PI * 2) * (float)var11 / (float)(var5 ? 4 : 6) - 0.16F * var3;
                float var13 = 0.89F * var7;
                gem(var0, var9, var2, var13 * IchigoFX.cos(var12), var13 * IchigoFX.sin(var12), 0.0F, var3 * 0.16F, var12 + 0.53F, 0.078F, 0.24F, var7);
            }

            if (!(var3 < 0.0F)) {
                float var22 = Math.min(var4, (var3 + 0.23F) * (var5 ? 4.9F : 14.0F));
                float var23 = IchigoFX.sat((8.6F - var3) / 5.4F);
                if (var5) {
                    for (int var24 = 0; var24 < 2; var24++) {
                        Matrix4f var14 = new Matrix4f(var1).translate(0.0F, 0.0F, -var22).rotateZ(var24 == 0 ? 0.722F : -0.722F);
                        float var15 = 1.94F + 0.28F * IchigoFX.ease(var3 / 3.0F);

                        for (int var16 = -8; var16 <= 8; var16++) {
                            float var17 = (float)var16 / 8.0F;
                            float var18 = 1.0F - var17 * var17;
                            float var19 = var17 * var15;
                            float var20 = (1.0F - var18) * 1.14F;
                            edge(var0, var14, var2, var19, 0.0F, var20, var19, 0.04F, var20 + 0.28F + 1.65F * var18, 0.035F, var23 * 0.7F);
                            if (var16 < 8) {
                                float var21 = (float)(var16 + 1) / 8.0F;
                                edge(var0, var14, var2, var19, 0.0F, var20, var15 * var21, 0.0F, var21 * var21 * 1.14F, 0.066F, var23);
                            }
                        }

                        gem(var0, var14, var2, 0.0F, 0.0F, 0.036F, 0.0F, (float) (Math.PI / 2), 0.13F, var15 * 0.93F, var23);
                    }
                } else {
                    float var25 = Math.min(0.82F, var22 * 0.95F);
                    edge(var0, var1, var2, 0.0F, 0.0F, -var25, 0.0F, 0.0F, -var22, (var6 ? 0.037F : 0.078F) * var23, var23);

                    for (int var26 = 0; var26 < 3; var26++) {
                        for (int var28 = 0; var28 < 12; var28++) {
                            float var29 = (float)var26 * (float) (Math.PI * 2) / 3.0F + var3 * 0.66F + (float)var28 * 0.82F;
                            float var30 = 0.128F + var23 * 0.11F;
                            float var31 = (var22 - var25) / 12.0F;
                            wire(
                                var0,
                                var1,
                                var30 * IchigoFX.cos(var29),
                                var30 * IchigoFX.sin(var29),
                                -var25 - (float)var28 * var31,
                                var30 * IchigoFX.cos(var29 + 0.82F),
                                var30 * IchigoFX.sin(var29 + 0.82F),
                                -var25 - (float)(var28 + 1) * var31,
                                0.023F,
                                var2.flame(),
                                var2.edge(),
                                var23 * 0.87F
                            );
                        }
                    }

                    for (float var27 = 2.2F; var27 < var22; var27 += 3.85F) {
                        loop(
                            var0,
                            new Matrix4f(var1).translate(0.0F, 0.0F, -var27).rotateX((float) (Math.PI / 2)),
                            var2,
                            6,
                            0.25F + IchigoFX.ease((var3 - var27 / 14.0F) / 6.0F) * 0.76F,
                            0.0F,
                            var3 * 0.3F,
                            0.02F,
                            var23
                        );
                    }
                }

                shards(var0, new Matrix4f(var1).translate(0.0F, 0.0F, -var4), var2, var3 - var4 / (var5 ? 4.9F : 14.0F), 6.0F, var5 ? 2.12F : 1.48F, 18);
            }
        }
    }

    private static void shock(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, int var4) {
        var1.translate(0.0F, 0.085F, 0.0F);
        float var5 = IchigoFX.sat((var3 + 12.0F) / 5.0F) * IchigoFX.sat((12.0F - var3) / 8.0F);
        float var6 = var3 < 0.0F ? 0.42F + 0.93F * IchigoFX.ease((var3 + 12.0F) / 10.0F) : 1.35F + 4.68F * IchigoFX.ease(var3 / 9.0F);
        seal(var0, var1, var2, var6, var3 * 0.073F, var5, var4 == 31 ? 6 : 8);
        if (!(var3 < 0.0F)) {
            loop(var0, var1, var2, 32, var6 * 0.78F, 0.08F, -var3 * 0.1F, 0.036F, var5);

            for (int var7 = 0; var7 < 24; var7++) {
                float var8 = (float)var7 * (float) (Math.PI * 2) / 24.0F;
                float var9 = 0.14F + 0.78F * IchigoFX.hash(var7 + 6);
                float var10 = IchigoFX.cos(var8);
                float var11 = IchigoFX.sin(var8);
                Matrix4f var12 = new Matrix4f(var1).rotateY(-var8).translate(var6, 0.0F, 0.0F);
                gem(var0, var12, var2, 0.0F, var9 * 0.42F, 0.0F, var3 * 0.23F, -0.47F, 0.195F, var9 * var5, var5);
                IchigoFX.line(
                    var0,
                    var1,
                    var6 * var10,
                    var9 * 0.7F,
                    var6 * var11,
                    var6 * var10 * 0.41F,
                    var9 * 0.64F,
                    var6 * var11 * 0.41F,
                    0.068F,
                    var2.body(),
                    var2.glow(),
                    var5
                );
            }
        }
    }

    private static void mirror(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, boolean var4, Denji.Move var5) {
        boolean var6 = var5 == Denji.Move.GUARD;
        float var7 = var6 ? 0.73F : (var5 == Denji.Move.PARRY ? IchigoFX.sat((8.0F - var3) / 5.0F) : IchigoFX.sat((19.0F - var3) / 5.0F));
        float var8 = (var6 ? 0.83F : 1.25F) * (0.68F + 0.32F * IchigoFX.ease(var3 / 3.0F));
        var1.translate(0.0F, 0.0F, -1.02F);
        seal(var0, new Matrix4f(var1).rotateX((float) (Math.PI / 2)), var2, var8, var3 * 0.054F, var7, 8);

        for (int var9 = 0; var9 < 8; var9++) {
            float var10 = (float)var9 * (float) Math.PI / 4.0F + var3 * 0.054F;
            float var11 = var10 + (float) (Math.PI / 4);
            float var12 = var8 * 0.91F;
            float var13 = 0.55F + 0.35F * IchigoFX.sin(var10 * 2.0F - var3 * 0.49F);
            float var14 = var7 * (var4 ? 0.094F : 0.34F);
            IchigoFX.pt(var0, var1, 0.0F, 0.0F, -0.28F, var2.edge(), var14 * 0.28F);
            IchigoFX.pt(var0, var1, var12 * IchigoFX.cos(var10), var12 * IchigoFX.sin(var10), 0.0F, var2.body(), var14);
            IchigoFX.pt(var0, var1, var12 * IchigoFX.cos(var11), var12 * IchigoFX.sin(var11), 0.0F, var2.glow(), var14 * var13);
            IchigoFX.pt(var0, var1, 0.0F, 0.0F, -0.28F, 16449535, var14 * 0.15F);
            wire(
                var0,
                var1,
                var12 * IchigoFX.cos(var10),
                var12 * IchigoFX.sin(var10),
                0.0F,
                0.0F,
                0.0F,
                -0.28F,
                0.01F,
                var2.edge(),
                var2.glow(),
                var7 * (var4 ? 0.16F : 0.63F)
            );
            gem(
                var0,
                var1,
                var2,
                var12 * IchigoFX.cos(var10),
                var12 * IchigoFX.sin(var10),
                0.0F,
                var3 * 0.18F,
                var10 + (float) (Math.PI / 2),
                0.115F * var8,
                0.28F * var8,
                var7 * var13
            );
        }

        float var15 = var5 == Denji.Move.PARRY ? var3 : var3 - 13.0F;
        if (!var6 && var15 >= 0.0F) {
            loop(
                var0,
                new Matrix4f(var1).rotateX((float) (Math.PI / 2)),
                var2,
                16,
                var8 * (1.0F + IchigoFX.ease(var15 / 5.0F)),
                0.0F,
                var3 * 0.15F,
                0.038F,
                var7
            );
            shards(var0, var1, var2, var15, 7.0F, 1.86F, 16);
        }
    }

    private static void bind(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, Vec3 var4, boolean var5) {
        float var6 = IchigoFX.ease((var3 - 4.0F) / 4.0F);
        float var7 = IchigoFX.sat((14.0F - var3) / 4.0F) * IchigoFX.sat(var3 / 2.0F);
        if (var4.lengthSqr() < 625.0) {
            Matrix4f var8 = new Matrix4f(var1).translate(0.0F, 1.0F, 0.0F);
            float var9 = (float)var4.x;
            float var10 = (float)var4.y + 0.23F;
            float var11 = (float)var4.z;
            float var12 = var5 ? Math.min(0.93F, 0.73F / (float)Math.max(0.01, var4.length())) : 0.04F;
            float var13 = Math.max(0.0F, 1.0F - IchigoFX.ease(var3 / 7.0F));
            if (1.0F - var12 > var13) {
                edge(
                    var0,
                    var8,
                    var2,
                    var9 * (1.0F - var12),
                    var10 * (1.0F - var12),
                    var11 * (1.0F - var12),
                    var9 * var13,
                    var10 * var13,
                    var11 * var13,
                    0.055F,
                    var7
                );
            }

            for (int var14 = 0; var14 < 10; var14++) {
                float var15 = ((float)var14 + 0.5F) / 10.0F;
                if (!(var15 < var13) && !(var15 > 1.0F - var12)) {
                    gem(
                        var0,
                        var8,
                        var2,
                        var9 * var15,
                        var10 * var15 + 0.13F * IchigoFX.sin(var15 * (float) (Math.PI * 2) + var3),
                        var11 * var15,
                        var3 * 0.4F + (float)var14,
                        var15 * 7.0F,
                        0.071F,
                        0.16F,
                        var7
                    );
                }
            }
        }

        if (!(var6 <= 0.0F)) {
            float var16 = 1.69F - var6 * 0.96F;
            seal(var0, new Matrix4f(var1).translate(0.0F, 0.056F, 0.0F), var2, var16 * 1.25F, var3 * 0.11F, var7 * var6, 6);

            for (int var17 = 0; var17 < 3; var17++) {
                loop(var0, var1, var2, 6, var16, 0.24F + (float)var17 * 0.44F, var3 * 0.23F + (float)var17 * 0.42F, 0.032F, var7 * var6);
            }

            for (int var18 = 0; var18 < 6; var18++) {
                float var19 = var3 * 0.23F + (float) (Math.PI * 2) * (float)var18 / 6.0F;
                gem(var0, var1, var2, var16 * IchigoFX.cos(var19), 0.66F, var16 * IchigoFX.sin(var19), var19, 0.14F, 0.122F, 0.64F, var7 * var6);
            }

            shards(var0, new Matrix4f(var1).translate(0.0F, 0.42F, 0.0F), var2, var3 - 8.0F, 6.0F, 1.42F, 12);
        }
    }

    private static void prison(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, int var4) {
        float var5 = IchigoFX.sat((var3 - 15.0F) / 11.0F);
        var5 = var5 * var5 * (3.0F - 2.0F * var5);
        float var6 = IchigoFX.ease(var3 / 12.0F);
        float var7 = IchigoFX.sat(var3 / 4.0F) * IchigoFX.sat((30.0F - var3) / 4.0F);
        float var8 = var3 * 0.061F + var5 * 1.27F;
        float var9 = 1.78F + var6 * 0.95F - var5 * 2.49F;
        float var10 = 1.15F + var6 * 1.45F - var5 * 2.09F;
        int var11 = var4 == 31 ? 6 : (var4 == 32 ? 8 : 10);
        Matrix4f var12 = new Matrix4f(var1).translate(0.0F, 0.065F, 0.0F);
        seal(var0, var12, var2, 3.24F * var6, var8, var7, var11);
        if (var3 < 30.0F) {
            Matrix4f var13 = new Matrix4f(var1).translate(0.0F, 1.19F + var10, 0.0F);
            seal(var0, var13, var2, var9 * 0.7F, -var8, var7 * 0.84F, var11);
            loop(var0, var1, var2, var11, var9, 1.14F, var8, 0.037F, var7 * 0.91F);

            for (int var14 = 0; var14 < var11; var14++) {
                float var15 = (float) (Math.PI * 2) * (float)var14 / (float)var11 + var8;
                float var16 = var15 + (float) (Math.PI * 2) / (float)var11;
                float var17 = var9 * IchigoFX.cos(var15);
                float var18 = var9 * IchigoFX.sin(var15);
                float var19 = var9 * IchigoFX.cos(var16);
                float var20 = var9 * IchigoFX.sin(var16);
                float var21 = IchigoFX.ease((var3 - (float)var14 * 0.44F) / 8.0F);
                gem(var0, var1, var2, var17, 1.14F * var21, var18, -var15 + 0.7F, 0.06F * IchigoFX.sin(var3 * 0.31F + (float)var14), 0.24F, 0.92F * var21, var7);
                float var22 = var21 * var7 * (0.11F + 0.16F * var5);

                for (int var26 : new int[]{-1, 1}) {
                    float var27 = 1.14F + (float)var26 * var10 * var21;
                    IchigoFX.pt(var0, var1, var17, 1.14F, var18, var2.glow(), var22);
                    IchigoFX.pt(var0, var1, var19, 1.14F, var20, var2.body(), var22);
                    IchigoFX.pt(var0, var1, 0.0F, var27, 0.0F, var2.edge(), var22 * 0.65F);
                    IchigoFX.pt(var0, var1, var17, 1.14F, var18, var2.glow(), var22);
                    edge(var0, var1, var2, var17, 1.14F, var18, 0.0F, var27, 0.0F, 0.019F, var7 * var21 * 0.85F);
                }

                if (var3 < 20.0F) {
                    float var40 = var9 + 0.65F * (1.0F - var21);
                    float var41 = var21 * 2.4F;
                    IchigoFX.line(
                        var0, var1, var40 * IchigoFX.cos(var15), var41, var40 * IchigoFX.sin(var15), 0.0F, var41, 0.0F, 0.062F, var2.body(), var2.glow(), var7
                    );
                }
            }

            gem(var0, var1, var2, 0.0F, 1.55F + var10, 0.0F, var3 * 0.18F, 0.0F, 0.41F, 0.76F, var7);
        }

        float var29 = var3 - 26.0F;
        if (!(var29 < 0.0F)) {
            float var30 = IchigoFX.ease(var29 / 9.0F);
            float var31 = IchigoFX.sat((14.0F - var29) / 9.0F);
            Matrix4f var32 = new Matrix4f(var1).translate(0.0F, 1.15F, 0.0F);
            edge(var0, var32, var2, 0.0F, -1.08F, 0.0F, 0.0F, 5.0F + var30 * 4.0F, 0.0F, 0.39F * IchigoFX.pulse(var29, 9.0F), var31);
            shards(var0, var32, var2, var29, 14.0F, 4.72F, 44);

            for (int var33 = 0; var33 < 3; var33++) {
                float var35 = IchigoFX.sat((var29 - (float)var33 * 0.85F) / 8.0F);
                if (!(var35 <= 0.0F)) {
                    Matrix4f var37 = new Matrix4f(var32)
                        .rotateY((float)var33 * (float) (Math.PI * 2) / 3.0F)
                        .rotateZ(var33 == 0 ? 0.0F : (var33 == 1 ? 0.86F : -0.86F));
                    loop(var0, var37, var2, 32, 0.45F + IchigoFX.ease(var35) * 4.22F, 0.0F, (float)var33 * 0.4F, 0.054F, (1.0F - var35) * var31);
                    IchigoFX.arc(
                        var0,
                        var37,
                        var29 * 0.28F + (float)var33,
                        var29 * 0.28F + (float)var33 + 3.4F,
                        0.52F + IchigoFX.ease(var35) * 4.22F,
                        0.29F,
                        0.38F,
                        var2.glow(),
                        (1.0F - var35) * var31,
                        false
                    );
                }
            }

            for (int var34 = 0; var34 < var11; var34++) {
                float var36 = (float)var34 * (float) (Math.PI * 2) / (float)var11;
                float var38 = 0.27F + var30 * (1.64F + 0.59F * IchigoFX.hash(var34 + 6));
                float var39 = 2.26F + 3.0F * IchigoFX.hash(var34 * 3);
                gem(
                    var0,
                    var1,
                    var2,
                    var38 * IchigoFX.cos(var36),
                    0.34F + var39 * 0.28F,
                    var38 * IchigoFX.sin(var36),
                    -var36,
                    -0.33F,
                    0.35F * var31,
                    var39 * 0.62F * var31,
                    var31
                );
            }
        }
    }

    private static void slashes(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, Denji.Move var4, boolean var5, int var6) {
        int[] var7 = switch (var4) {
            case FLURRY -> new int[]{4, 8, 12, 16, 20};
            default -> new int[]{4};
            case SLASH3, COUNTER -> new int[]{7};
            case SLASH4 -> new int[]{5};
            case SLASH5 -> new int[]{9};
            case SMASH, PLUNGE -> new int[]{13};
            case LUNGE -> new int[]{6};
            case OVERDRIVE -> new int[]{4, 14, 33};
        };

        for (int var8 = 0; var8 < var7.length; var8++) {
            float var9 = var3 - (float)var7[var8];
            if (!(var9 < -3.0F) && !(var9 >= 7.0F)) {
                boolean var10 = var4 == Denji.Move.SMASH || var4 == Denji.Move.SLASH5 || var7[var8] >= 30;
                float var11 = ((var4 != Denji.Move.SLASH2 && var4 != Denji.Move.SLASH4 ? 0 : 1) + var8) % 2 == 0 ? 1.0F : -1.0F;
                if (var6 != 48 && var6 != 49) {
                    float var12 = Nine.is(var6)
                        ? NineFX.tilt(var6, var4, var8)
                        : (var4 == Denji.Move.SMASH ? 1.32F : (var4 == Denji.Move.SLASH3 ? -0.94F : var11 * (0.28F + 0.38F * IchigoFX.hash(var8 * 12))));
                    Matrix4f var13 = new Matrix4f(var1).translate(0.0F, 1.03F, -0.34F).rotateZ(var12);
                    float var14 = IchigoFX.ease((var9 + 3.0F) / 6.0F);
                    float var15 = var11 * (-1.26F + var14 * 2.67F);
                    float var16 = var11 * (-1.26F + Math.max(0.0F, var14 - 0.75F) * 2.67F);
                    float var17 = (var10 ? 2.27F : 1.77F) + var14 * 0.32F;
                    float var18 = IchigoFX.sat((var9 + 3.0F) / 2.0F) * IchigoFX.sat((5.0F - var9) / 4.0F);
                    if (var18 > 0.015F) {
                        IchigoFX.cut(var0, var13, var2, var16, var15, var17, var10 ? 0.33F : 0.197F, var18 * (var5 ? 0.72F : 1.0F));
                        if (!Nine.is(var6)) {
                            gem(var0, var13, var2, IchigoFX.sin(var15) * var17, 0.0F, -IchigoFX.cos(var15) * var17, var15, var11 * 0.86F, 0.092F, 0.26F, var18);
                        }
                    }

                    if (var9 > 0.4F) {
                        float var19 = IchigoFX.sat((var9 - 0.4F) / 5.0F);
                        float var20 = IchigoFX.sat((1.0F - var19) * 2.0F);
                        Matrix4f var21 = new Matrix4f(var1).translate(0.0F, 1.1F, -(var10 ? 3.42F : 2.91F)).rotateZ(-var12);
                        float var22 = var11 * (-1.39F + 2.78F * IchigoFX.ease(var19));
                        edge(var0, var21, var2, var22 - var11 * 1.74F, -0.13F, 0.0F, var22, 0.1F, 0.0F, 0.044F * var20, var20 * 0.95F);
                        if (var10) {
                            if (Nine.is(var6)) {
                                IchigoFX.spray(var0, var21, var2, var9 - 1.0F, 1.8F, 11, var6);
                            } else {
                                shards(var0, var21, var2, var9 - 1.0F, 6.0F, 1.81F, 12);
                            }
                        }
                    }
                } else {
                    NineFX.pressure(var0, var1, var2, var9, var10, var11, var6, var5);
                }
            }
        }
    }

    private static final class Cast {
        final Denji.Move move;
        final float birth;
        final Vec3 start;
        final float heading;
        Vec3 origin;
        Vec3 target;
        float yaw;
        float pitch;
        float limit;
        final Vec3[] echoes = new Vec3[4];

        Cast(LivingEntity var1, Denji.Move var2, float var3, float var4) {
            this.move = var2;
            this.birth = var3;
            this.start = var1.getPosition(var4);
            this.heading = var1.getViewYRot(var4);
        }
    }
}
