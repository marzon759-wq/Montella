package dev.rev.denji;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;

final class Hypnosis {
    private static final Map<LivingEntity, Hypnosis.Scene> casts = new WeakHashMap<>();
    private static final BufferSource images = MultiBufferSource.immediate(new BufferBuilder(524288));
    static int rendered;

    Hypnosis() {
    }

    static void clear() {
        casts.clear();
    }

    private static float ease(float var0) {
        var0 = Mth.clamp(var0, 0.0F, 1.0F);
        return var0 * var0 * (3.0F - 2.0F * var0);
    }

    static void render(RenderLevelStageEvent var0, LivingEntity var1, Denji.State var2, float var3) {
        int var4 = var2.form();
        Denji.Move var5 = var2.move();
        boolean var6 = var5 == Denji.Move.ULTIMATE && (var4 == 41 || var4 == 42);
        boolean var7 = var5 == Denji.Move.EXECUTION && (var4 == 41 || var4 == 42);
        boolean var8 = var4 == 41 && (var5 == Denji.Move.PARRY || var5 == Denji.Move.COUNTER);
        boolean var9 = var4 == 42 && var5 == Denji.Move.DASH;
        boolean var10 = var4 == 42 && var5 == Denji.Move.BURST;
        boolean var11 = var4 == 42 && var5 == Denji.Move.GRIP;
        boolean var12 = (var4 == 41 || var4 == 42 || var4 == 49) && var5 == Denji.Move.SIGNATURE;
        if ((var7 || var6 || var8 || var9 || var10 || var11 || var12) && !(var3 >= (float)var5.length) && var1.isAlive() && !var1.isSpectator()) {
            float var13 = var0.getPartialTick();
            Vec3 var14 = var0.getCamera().getPosition();
            if (!(var1.distanceToSqr(var14) > 2304.0) && !var1.isInvisible()) {
                Hypnosis.Scene var15 = casts.get(var1);
                if (var15 == null || var15.form != var4 || var15.move != var5 || Math.abs((float)var1.tickCount + var13 - var3 - var15.birth) > 3.1F) {
                    var15 = new Hypnosis.Scene(var1, var2, var13, var3);
                    casts.put(var1, var15);
                }

                label577:
                if (var15.focus == null || var3 < (float)(var7 ? Finale.end(var4) : (var6 ? 26 : (var11 ? 8 : 13)))) {
                    if (var1.level().getEntity(var2.target()) instanceof LivingEntity var16 && var16 != var1) {
                        var15.focus = var16.getPosition(var13);
                        break label577;
                    }

                    if (var15.focus == null) {
                        var15.focus = var15.origin.add(var15.forward.scale(var6 ? 6.0 : (var10 ? 2.7 : 3.1)));
                    }
                }

                int var36 = var7 ? (var4 == 41 ? 3 : 4) : (var6 ? (var4 == 41 ? 3 : 4) : (!var10 && var4 != 49 ? 1 : 2));
                float var37 = var6 ? 7.0F : (var8 ? 0.0F : (var11 ? 3.0F : (var9 ? 1.0F : (var4 == 41 ? 3.0F : 5.0F))));
                float var18 = var6 ? 37.0F : (var8 ? 8.0F : (var11 ? 14.0F : (var9 ? 12.0F : 22.0F)));
                if (var7) {
                    var37 = 0.0F;
                    var18 = (float)(Finale.end(var4) + 1);
                }

                if (!(var3 < var37) && !(var3 >= var18)) {
                    PoseStack var19 = var0.getPoseStack();

                    for (int var20 = 0; var20 < var36; var20++) {
                        float var21 = var3 - var37 - (float)var20 * (var6 ? 1.46F : 0.65F);
                        if (var7) {
                            var21 = var3 - (float)Finale.beats(var4)[var20] + (float)(var4 == 41 ? 6 : 8);
                        }

                        float var22 = var18 - var3;
                        if (var7) {
                            var22 = Math.min(var22, (float)(Finale.beats(var4)[var20] + (var4 == 41 ? 3 : 5)) - var3);
                        }

                        if (!(var21 <= 0.0F) && !(var22 <= 0.0F)) {
                            Vec3 var24 = var15.focus;
                            float var25 = var6
                                ? (float)(var4 == 41 ? 26 + 3 * var20 : 18 + 8 * (var20 % 2))
                                : (var10 ? (float)(12 + 7 * var20) : (var11 ? 8.0F : (var8 ? 5.0F : 14.0F)));
                            if (var7) {
                                var25 = (float)Finale.beats(var4)[var20];
                            }

                            float var26 = var3 - var25 + 4.0F;
                            Vec3 var23;
                            if (var7) {
                                float var38 = (var20 & 1) == 0 ? 1.0F : -1.0F;
                                float var28 = var4 == 41 ? 1.7F : 2.3F;
                                double var41 = (double)var38
                                    * ((double)var28 + 0.82 * (double)(1.0F - ease(var21 / 4.0F)) - (double)ease((var3 - var25 + 3.0F) / 4.0F) * 0.64);
                                double var44 = var4 == 41 ? (double)(var20 - 1) * 1.11 : (var20 < 2 ? 0.58 : -0.61);
                                var23 = var15.focus.add(var15.right.scale(var41)).add(var15.forward.scale(var44));
                            } else if (!var6 && !var10) {
                                if (var11) {
                                    var23 = var15.focus.add(var15.forward.scale(-1.42)).add(var15.right.scale(0.65));
                                } else if (var4 == 49) {
                                    var23 = var15.origin
                                        .add(var15.right.scale((double)(var20 == 0 ? -1 : 1) * (1.7 + 0.41 * (double)ease(var21 / 6.0F))))
                                        .add(var15.forward.scale(0.47));
                                } else if (var9 || var4 == 42 && var12) {
                                    var23 = var15.origin.add(var15.right.scale((var9 ? -0.92 : 1.22) * (double)ease(var21 / 4.0F)));
                                    var24 = var23.add(var15.forward);
                                } else {
                                    var23 = var15.origin
                                        .add(var15.right.scale((double)(var8 ? -1 : 1) * (1.14 + 0.62 * (double)ease(var21 / 5.0F))))
                                        .add(var15.forward.scale(0.63));
                                    var24 = var23.add(var15.forward.scale(2.0));
                                }
                            } else {
                                double var27 = var6 ? (var4 == 41 ? (double)(var20 * 2) * Math.PI / 3.0 : (Math.PI / 4) + (double)var20 * Math.PI * 0.5) : 0.0;
                                Vec3 var29 = var10 ? var15.right.scale(var20 == 0 ? 1.0 : -1.0) : new Vec3(Math.cos(var27), 0.0, Math.sin(var27));
                                float var30 = ease((var3 - var25 + 4.0F) / 5.0F);
                                double var31 = (var4 == 41 ? 2.25 : 2.5) + 0.7 * (double)(1.0F - ease(var21 / 4.0F)) - 0.85 * (double)var30;
                                var23 = var15.focus.add(var29.scale(var31));
                            }

                            if (!(var23.distanceToSqr(var14) < 0.85)
                                && !var1.level()
                                    .getBlockState(BlockPos.containing(var23.add(0.0, 1.0, 0.0)))
                                    .isSolidRender(var1.level(), BlockPos.containing(var23.add(0.0, 1.0, 0.0)))) {
                                Vec3 var39 = var24.subtract(var23);
                                float var40 = 180.0F - (float)Math.toDegrees(Math.atan2(-var39.x, var39.z));
                                if (var15.rigs[var20] == null) {
                                    var15.rigs[var20] = new Rig(var4);
                                    var15.rigs[var20].preview = true;
                                }

                                String var42 = var26 >= 0.0F && var26 < 10.0F && (var7 || var6 || var10 || var11 || var8)
                                    ? (var20 % 2 == 0 ? "slash1" : "slash2")
                                    : "";
                                Vec3 var43 = var23.subtract(var14);
                                var19.pushPose();

                                try {
                                    var19.translate(var43.x, var43.y, var43.z);
                                    var19.mulPose(Axis.YP.rotationDegrees(var40));
                                    float var45 = ease(Math.min(var22, var21) / 1.8F);
                                    var19.scale(0.08F + 0.92F * var45, 1.0F, 0.08F + 0.92F * var45);
                                    var15.rigs[var20]
                                        .render(
                                            var1,
                                            var4,
                                            var42,
                                            var42.isEmpty() ? 0.0F : var26,
                                            var13,
                                            var19,
                                            images,
                                            Minecraft.getInstance().getEntityRenderDispatcher().getPackedLightCoords(var1, var13)
                                        );
                                    rendered++;
                                } finally {
                                    var19.popPose();
                                }
                            }
                        }
                    }

                    images.endBatch();
                }
            }
        } else {
            casts.remove(var1);
        }
    }

    private static final class Scene {
        final int form;
        final Denji.Move move;
        final float birth;
        final Vec3 origin;
        final Vec3 forward;
        final Vec3 right;
        final Rig[] rigs = new Rig[4];
        Vec3 focus;

        Scene(LivingEntity var1, Denji.State var2, float var3, float var4) {
            this.form = var2.form();
            this.move = var2.move();
            this.birth = (float)var1.tickCount + var3 - var4;
            this.origin = var1.getPosition(var3);
            this.forward = Vec3.directionFromRotation(0.0F, var1.getViewYRot(var3));
            this.right = new Vec3(-this.forward.z, 0.0, this.forward.x);
        }
    }
}
