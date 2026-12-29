package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

final class MoriHands {
    MoriHands() {
    }

    static float q(float var0) {
        return Math.min(1.0F, Math.max(0.0F, var0));
    }

    static float ease(float var0) {
        var0 = q(var0);
        return var0 * var0 * (3.0F - 2.0F * var0);
    }

    static float window(float var0, float var1, float var2, float var3, float var4) {
        return ease((var0 - var1 + var2) / var2) * (1.0F - ease((var0 - var1 - var3) / var4));
    }

    static int[] beats(String var0, int var1) {
        for (Denji.Move var5 : Denji.Move.values()) {
            if (var5.clip.equals(var0)) {
                return Mori.beats(var1, var5);
            }
        }

        return Mori.NO;
    }

    static void paint(
        Rig var0,
        PoseStack var1,
        MultiBufferSource var2,
        int var3,
        float var4,
        GeoBone var5,
        float var6,
        float var7,
        float var8,
        Quaternionf var9,
        float var10,
        float var11
    ) {
        LuffyView.Backup var12 = new LuffyView.Backup(var5);
        var1.pushPose();

        try {
            var5.updatePosition(0.0F, 0.0F, 0.0F);
            var5.updateRotation(0.0F, 0.0F, 0.0F);
            var5.updateScale(1.0F, 1.0F, 1.0F);
            var1.translate(var6, var7, var8);
            var1.mulPose(var9);
            var1.scale(var11, var11, var11);
            var1.translate(-var5.getPivotX() / 16.0F, (var10 - var5.getPivotY()) / 16.0F, -var5.getPivotZ() / 16.0F);
            RenderType var13 = RenderType.entityCutoutNoCull(var0.weaponSkin);
            var0.renderer
                .renderRecursively(var1, var0, var5, var13, var2, var2.getBuffer(var13), true, var4, var3, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        } finally {
            var1.popPose();
            var12.reset();
        }
    }

    static void hands(Rig var0, PoseStack var1, MultiBufferSource var2, int var3, float var4, String var5, float var6, float var7) {
        var0.time = var7;
        boolean var8 = Mori.staff(var0.style);
        int var9 = Mori.SKIN[Mori.idx(var0.style)];
        BakedGeoModel var10 = var0.renderer.getGeoModel().getBakedModel(var0.mesh);

        boolean kata = var5.equals("execution") && Kata.is(var0.style);
        char lead = kata ? Kata.limb(var0.style, var6) : ' ';
        byte var11 = switch (var9) {
            case 1, 2, 4, 7, 9 -> -1;
            default -> 1;
        };
        int[] var12 = beats(var5, var0.style);
        float var13 = 0.0F;
        int var14 = 0;

        for (int var15 = 0; var15 < var12.length; var15++) {
            float var16 = window(var6, (float)var12[var15], 2.2F, 0.24F, 2.42F);
            if (var16 > var13) {
                var13 = var16;
                var14 = var15;
            }
        }

        float var17;
        float var51;
        float var52;
        boolean var63;
        label813: {
            label812: {
                var51 = var5.startsWith("shift") ? ease(var6 / 10.0F) * (1.0F - ease((var6 - 20.0F) / 9.0F)) : 0.0F;
                var52 = var5.equals("guard") ? ease(var6 / 2.4F) : (var5.equals("parry") ? window(var6, 2.0F, 2.0F, 2.0F, 3.0F) : 0.0F);
                var17 = !var5.startsWith("dodge") && !var5.equals("dash") ? 0.0F : window(var6, 3.0F, 3.0F, 3.0F, 4.0F);
                if (var8) {
                    switch (var5) {
                        case "signature":
                        case "smash":
                        case "burst":
                        case "ultimate":
                        case "flurry":
                            break label812;
                        case "execution":
                            if (lead == 'S') {
                                break label812;
                            }
                    }
                }

                var63 = false;
                break label813;
            }

            var63 = true;
        }

        boolean var18;
        label802: {
            label801: {
                var18 = var63;
                if (!var18) {
                    switch (var5) {
                        case "slash1":
                        case "slash2":
                        case "slash3":
                        case "slash4":
                        case "slash5":
                        case "wave":
                        case "counter":
                        case "cross":
                        case "flurry":
                        case "signature":
                        case "ultimate":
                        case "smash":
                        case "lunge":
                            break label801;
                        case "execution":
                            if (lead == 'K' || lead == 'J') {
                                break label801;
                            }
                            break;
                        case "grip":
                            if (var14 == 1) {
                                break label801;
                            }
                    }
                }

                var63 = false;
                break label802;
            }

            var63 = true;
        }

        boolean var19 = var63;

        boolean var53 = switch (var5) {
            case "slash2", "slash5", "lunge" -> var11 < 0;
            case "cross" -> var14 == 0 == var11 > 0;
            case "grip" -> var11 < 0;
            case "flurry" -> var14 < 3 == var11 > 0;
            case "execution" -> lead == 'K';
            case "signature", "ultimate" -> var14 != 1 == var11 > 0;
            default -> var11 > 0;
        };
        if (var19 && var13 > 0.035F) {
            GeoBone var54 = (GeoBone)var10.getBone(var53 ? "rightShin" : "leftShin").orElse(null);
            GeoBone var56 = (GeoBone)var10.getBone(var53 ? "rightFoot" : "leftFoot").orElse(null);
            if (var54 != null && var56 != null) {
                float var23 = var53 ? 1.0F : -1.0F;
                float var24 = var5.equals("slash2") ? 0.5F : (var5.equals("slash3") ? 0.86F : 0.72F);
                Quaternionf var25 = new Quaternionf().rotationTo(0.0F, -1.0F, 0.0F, -var23 * 0.16F, 0.25F + 0.28F * var13, -0.97F);
                LuffyView.Backup var26 = new LuffyView.Backup(var56);

                try {
                    var56.updateRotation(-0.42F, 0.03F, var23 * 0.18F);
                    paint(
                        var0,
                        var1,
                        var2,
                        var3,
                        var4,
                        var54,
                        var23 * (0.282F - 0.144F * var13),
                        -0.85F + var13 * var24,
                        -0.49F - 0.41F * var13,
                        var25,
                        6.5F,
                        0.86F
                    );
                } finally {
                    var26.reset();
                }
            }
        }

        for (byte var55 = 1; var55 >= -1; var55 -= 2) {
            GeoBone var57 = (GeoBone)var10.getBone(var55 > 0 ? "rightForearm" : "leftForearm").orElse(null);
            if (var57 != null) {
                float var58 = var13 * (var19 ? 0.0F : (kata && lead == 'L' ? (var55 > 0 ? 0.3F : 1.35F) : (var55 > 0 ? (kata ? 1.3F : 1.0F) : 0.4F)));
                float var59 = 0.008F * (float)Math.sin(0.12 * (double)var7 + (double)var55);
                float var60 = var51 * 0.42F + var52 * 0.6F + var58 * 0.38F;
                float var61 = var19 ? var13 * (float)(var53 == (var55 == 1) ? 1 : -1) : 0.0F;
                float var66;
                if (var18 && var55 == 1 && !var5.equals("signature")) {
                    var66 = window(var6, switch (var5) {
                        case "execution" -> (float)(var12[var14] - 2);
                        case "smash" -> 10.0F;
                        case "burst" -> 9.0F;
                        case "ultimate" -> 24.0F;
                        default -> -5.0F;
                    }, 4.0F, 1.0F, 2.0F);
                } else {
                    var66 = 0.0F;
                }

                float var27 = var66;
                float var28 = (float)var55 * (0.306F - 0.19F * var60 + 0.033F * var61 + 0.032F * var17);
                float var62 = -0.315F + var59 + 0.208F * var60 - 0.114F * var17 - 0.043F * var61 + 0.327F * var27;
                float var30 = -0.585F - 0.279F * var58 + 0.035F * var61;
                Vector3f var31 = new Vector3f((float)(-var55) * (0.123F + 0.042F * var60), 0.178F + 0.08F * var60 - 0.088F * var58, -0.27F - 0.12F * var58)
                    .normalize();
                Quaternionf var32 = new Quaternionf().rotationTo(0.0F, -1.0F, 0.0F, var31.x, var31.y, var31.z);
                GeoBone var33 = var55 > 0 && var8 ? (GeoBone)var10.getBone("sword").orElse(null) : null;
                GeoBone var34 = var55 > 0 && var8 ? (GeoBone)var10.getBone("yeoui").orElse(null) : null;
                if (var33 != null && var34 != null) {
                    LuffyView.Backup var35 = new LuffyView.Backup(var33);
                    LuffyView.Backup var36 = new LuffyView.Backup(var34);

                    try {
                        float var37 = var5.equals("signature")
                            ? window(var6, 12.0F, 1.55F, 2.75F, 2.54F)
                            : (kata && var14 == var12.length - 1 ? 0.7F * window(var6, (float)var12[var14], 2.6F, 2.0F, 5.0F) : 0.0F);
                        float var38 = var5.equals("flurry") ? (float)(var14 % 2 == 0 ? -1 : 1) * var13 : 0.0F;
                        float var39 = 0.21F - 0.24F * var37 + 0.56F * var38;
                        float var40 = 0.37F - 0.36F * var37 + 0.63F * var27 - 0.4F * (var18 ? var13 : 0.0F) * (1.0F - var37);
                        Vector3f var41 = new Vector3f(var39, var40, -1.0F);
                        new Quaternionf(var32).invert().transform(var41);
                        float var42 = (float)Math.atan2((double)(-var41.x), (double)(-var41.z));
                        float var43 = (float)Math.atan2((double)var41.y, Math.hypot((double)var41.x, (double)var41.z));
                        var33.updateRotation(var43, var42, 0.0F);
                        var34.updateScale(
                            1.0F + 0.36F * var37, 1.0F + 0.36F * var37, 1.0F + var37 * (float)(var0.style >= 105 ? 21 : (var0.style == 103 ? 18 : 14))
                        );
                        paint(var0, var1, var2, var3, var4, var57, var28, var62, var30, var32, 4.79F, 0.93F);
                    } finally {
                        var35.reset();
                        var36.reset();
                    }
                } else {
                    paint(var0, var1, var2, var3, var4, var57, var28, var62, var30, var32, 4.79F, 0.93F);
                }
            }
        }
    }
}
