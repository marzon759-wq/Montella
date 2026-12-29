package dev.rev.denji;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import java.util.WeakHashMap;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.GeoBone;

final class LuffyView {
    private static float trailing;
    private static int previous = -1;
    private static Cinema.Rite lastRite;
    private static float savedSide;
    static final IchigoFX.Ink[] PALETTE = new IchigoFX.Ink[10];
    static final WeakHashMap<LivingEntity, Integer> last = new WeakHashMap<>();

    LuffyView() {
    }

    static ResourceLocation resource(int var0, String var1) {
        return Denji.id(switch (var1) {
            case "animations" -> "animations/luffy" + var0 + ".animation.json";
            case "mesh" -> "geo/luffy" + var0 + ".geo.json";
            default -> "textures/entity/luffy" + var0 + ".png";
        });
    }

    static int duration(int var0, int var1) {
        return Luffy.is(var1) ? 56 : var0;
    }

    static void follow(ComputeCameraAngles var0, float var1) {
        Minecraft var2 = Minecraft.getInstance();
        LocalPlayer var3 = var2.player;
        if (var3 != null && var2.getCameraEntity() == var3 && var2.options.getCameraType() != CameraType.FIRST_PERSON && !var3.isSpectator() && !Cinema.shouldering()) {
            int var4 = Client.form(var3.getId());
            if (var4 != 59) {
                trailing = 0.0F;
                previous = -1;
            } else {
                Vec3 var5 = var3.getEyePosition(var1);
                Vec3 var6 = var0.getCamera().getPosition();
                Vec3 var7 = var6.subtract(var5);
                if (!(var7.length() < 0.22)) {
                    if (previous != var3.tickCount) {
                        previous = var3.tickCount;
                        trailing = Math.min(1.0F, trailing + 0.068F);
                    }

                    Vec3 var8 = var5.add(0.0, 1.16 * (double)trailing, 0.0);
                    if (!(Cinema.clear(var5, var8) < 1.0)) {
                        Vec3 var9 = var8.add(var7.normalize().scale(4.0 + 3.55 * (double)trailing));
                        double var10 = Cinema.clear(var8, var9);
                        Vec3 var12 = var10 >= 1.0 ? var9 : var8.lerp(var9, Math.max(0.02, var10 - 0.055));

                        try {
                            Cinema.MOVE.invoke(var0.getCamera(), var12);
                        } catch (ReflectiveOperationException var14) {
                        }
                    }
                }
            }
        } else {
            trailing = 0.0F;
            previous = -1;
        }
    }

    static Cinema.Shot scene(Cinema.Rite var0, float var1) {
        LivingEntity var2 = Cinema.entity(var0.who);
        if (var2 == null) {
            return null;
        } else {
            float var3 = Math.max(0.0F, (float)(var0.t - 1) + var1);
            float var4 = IchigoFX.sat(var3 / 32.0F);
            float var5 = IchigoFX.ease((var3 - 32.0F) / 22.0F);
            boolean var6 = var0.form == 59;
            boolean var7 = var0.form >= 54 && var0.form <= 56;
            boolean var8 = var0.form == 52 || var0.form == 57;
            float var9 = var4 * var4 * (3.0F - 2.0F * var4);
            float var10 = 1.0F + (size(var0.form) - 1.0F) * IchigoFX.ease((var3 - (float)(var6 ? 9 : 19)) / (float)(var6 ? 22 : 15));
            float var11 = var0.yaw + (float)(var8 ? 1 : -1) * (44.0F - 37.0F * var9 - 48.0F * var5);
            float var12 = var10 * (3.96F - 1.54F * var9 + 1.41F * var5 + (var7 ? 0.68F : 0.0F) + 0.46F * IchigoFX.ease((var3 - 29.0F) / 5.0F));
            float var13 = var10 * (0.24F - 0.52F * var9 + 0.98F * var5);
            float var14 = var10 * (1.12F + 0.22F * var9 - 0.22F * var5 + (var0.form == 58 ? 0.26F : 0.0F));
            Vec3 var15 = var2.getPosition(var1).add(0.0, (double)var14, 0.0);
            if (lastRite != var0) {
                lastRite = var0;
                savedSide = 0.0F;
            }

            Vec3 var16 = null;
            double var17 = 0.0;
            double var19 = -1.0;
            float var21 = 0.0F;
            List<LivingEntity> var22 = var2.level()
                .getEntitiesOfClass(
                    LivingEntity.class,
                    var2.getBoundingBox().inflate((double)(var12 + 1.0F)),
                    var1x -> var1x != var2 && var1x.isAlive() && !var1x.isSpectator() && !var1x.isInvisible()
                );

            for (float var26 : new float[]{0.0F, -31.0F, 31.0F, -62.0F, 62.0F, -98.0F, 98.0F, -142.0F, 142.0F, 180.0F}) {
                double var27 = Math.toRadians((double)(var11 + var26));
                double var29 = (double)var13 + (Math.abs(var26) >= 98.0F ? (double)var10 * 0.92 : 0.0);
                Vec3 var31 = var15.add(-Math.sin(var27) * (double)var12, var29, Math.cos(var27) * (double)var12);
                double var32 = Cinema.clear(var15, var31);
                double var34 = var32 - (double)Math.abs(var26) * 0.0012 - (savedSide == var26 ? 0.0 : 0.17);
                boolean var36 = false;

                for (LivingEntity var38 : var22) {
                    AABB var39 = var38.getBoundingBox().inflate(0.23);
                    if (var39.contains(var31) || var39.clip(var15, var31).isPresent()) {
                        var34 -= 0.77;
                        var36 = true;
                        break;
                    }
                }

                if (var34 > var19) {
                    var16 = var31;
                    var17 = var32;
                    var19 = var34;
                    var21 = var26;
                }

                if (!var36 && var32 > 0.996 && savedSide == var26) {
                    break;
                }
            }

            savedSide = var21;
            if (var17 < 0.999) {
                var16 = var15.lerp(var16, Math.max(0.1, var17 - 0.065));
            }

            Vec3 var40 = var15.subtract(var16);
            float var41 = (float)Math.min(100.0, (double)(65.0F - 6.0F * var9 + 11.0F * var5) + 42.0 * (1.0 - var17) + (double)(var6 ? 6 : 0));
            return new Cinema.Shot(
                var16,
                (float)Math.toDegrees(Math.atan2(-var40.x, var40.z)),
                (float)(-Math.toDegrees(Math.atan2(var40.y, var40.horizontalDistance()))),
                (float)(var8 ? 4 : -3) * (1.0F - var5),
                var41
            );
        }
    }

    static IchigoFX.Ink ink(int var0) {
        int var1 = var0 - 50;
        if (PALETTE[var1] == null) {
            int var2 = Luffy.color(var0);
            PALETTE[var1] = new IchigoFX.Ink(
                var0 == 54 ? 1117217 : 1445144, var0 >= 58 ? 8483800 : (var0 == 54 ? 2824533 : 9573677), var2, 16777215, LuffyFX.tone(var0).glow()
            );
        }

        return PALETTE[var1];
    }

    static float size(int var0) {
        return switch (var0) {
            case 50 -> 0.94F;
            default -> 1.0F;
            case 53 -> 1.02F;
            case 54 -> 1.34F;
            case 55 -> 1.29F;
            case 56 -> 1.4F;
            case 57 -> 1.11F;
            case 58 -> 1.045F;
            case 59 -> 2.64F;
        };
    }

    static int contact(String var0) {
        return switch (var0) {
            case "slash1", "slash2" -> 4;
            case "slash3", "counter" -> 7;
            case "slash4" -> 5;
            case "slash5" -> 9;
            case "lunge", "grip", "c_haymaker", "c_fist", "c_uppercut" -> 6;
            case "wave" -> 10;
            case "cross" -> 12;
            case "smash" -> 13;
            case "signature" -> 11;
            case "ultimate" -> 24;
            case "shift" -> 32;
            case "c_fall_fist", "c_cannon" -> 16;
            case "c_slam_ground" -> 9;
            case "c_hammer" -> 7;
            case "parry" -> 1;
            default -> -1;
        };
    }

    static void draw(LivingEntity var0, int var1, String var2, float var3, float var4, PoseStack var5, MultiBufferSource var6, int var7) {
        Rig var8 = Client.rig(var0, var1);
        boolean var9 = var2.equals("shift");
        boolean var10 = var1 == 52 || var1 == 57;
        boolean var11 = var1 >= 58;
        float var12 = size(var1);
        float var14 = (float)var0.tickCount + var4;
        if (var9 && var1 != 59) {
            var12 = 1.0F + (var12 - 1.0F) * IchigoFX.ease((var3 - 20.0F) / 15.0F);
        }

        var5.pushPose();
        var5.scale(var12, var12, var12);
        boolean film = Cinema.stars(var0);
        LuffyFX.begin(var0, var8, var1, var2, var3, var4);
        var8.render(var0, var1, var2, var3, var4, var5, var6, var7);
        LuffyFX.end();
        if (CineFX.capturing()) {
            var5.popPose();
        } else {
            boolean var15 = var2.isEmpty() && var0.isSprinting() && var0.getDeltaMovement().lengthSqr() > 0.018;
            boolean var16 = var2.equals("ultimate") || var2.equals("signature") || var2.equals("c_charge") || var2.equals("c_charge_air");
            boolean var17 = var2.equals("flurry") || var2.equals("c_barrage");
            boolean var18 = var2.equals("dash") || var2.startsWith("dodge") || var15;
            IchigoFX.Ink var19 = ink(var1);
            float var20 = (float)contact(var2);
            if (var17 && var3 >= 4.0F && var3 <= 26.0F) {
                var20 = (float)(4 + (int)(var3 - 4.0F) / 2 * 2);
            }

            if (var2.equals("burst") && var3 >= 7.0F) {
                var20 = (float)(7 + Math.min(2, (int)(var3 - 7.0F) / 5) * 5);
            }

            float var21 = var3 - var20;
            if (!last.containsKey(var0) || last.get(var0) != var0.tickCount) {
                last.put(var0, var0.tickCount);
                Vec3 var22 = var0.position();
                if ((var1 == 52 || var1 >= 55 || var9) && (var9 || var16 || var15 || var0.tickCount % 4 == 0)) {
                    int var23 = var9 && var3 >= 30.0F && var3 <= 35.0F ? 4 : 1;

                    for (int var24 = 0; var24 < var23; var24++) {
                        float var25 = (float)(var0.tickCount + var24 * 13) * 2.4F;
                        Vec3 var26 = new Vec3((double)IchigoFX.cos(var25), 0.0, (double)IchigoFX.sin(var25));
                        CineFX.puff(
                            var22.add(var26.scale((double)var12 * (var9 ? 0.55 : 0.42))).add(0.0, (double)var12 * (var24 == 0 ? 0.12 : 1.0), 0.0),
                            var26.scale(0.017).add(0.0, 0.057, 0.0),
                            var12 * 0.12F,
                            var12 * 0.019F,
                            15,
                            var1 == 54 ? 7631020 : (var11 ? 16776959 : (var1 == 52 ? 16767715 : 15068927)),
                            0.47F
                        );
                    }
                }

                if (film && var18 && (var10 || var11) && var14 % 3.0F < 1.0F) {
                    CineFX.ghost(var0, List.of(var22.subtract(var0.getDeltaMovement().scale(1.85))), 5, var19.flame(), 0.3F);
                }

                if (var9 && (int)var3 == 32) {
                    CineFX.bolt(var22, var19, 10);
                }
            }

            if (!var9 && !var16 && !var17 && !var18 && var20 < 0.0F && var1 < 52 && !var2.equals("burst")) {
                var5.popPose();
            } else {
                VertexConsumer var35 = var6.getBuffer(IchigoFX.Paint.PEN);
                Matrix4f var36 = var5.last().pose();
                if (var9 || film && var16 || var1 == 54) {
                    float var37 = var9 ? IchigoFX.sat(var3 / 14.0F) * IchigoFX.sat((52.0F - var3) / 14.0F) : (var16 ? 0.73F : 0.16F);
                    IchigoFX.aura(var35, var36, var19, var14, var37 * 0.72F, true);
                    if (var9) {
                        IchigoFX.ring(var35, var36, var19, var3 - 8.0F, 22.0F, 1.9F);
                        IchigoFX.ring(var35, var36, var19, var3 - 31.0F, 19.0F, var11 ? 4.3F : 3.2F);
                        IchigoFX.ring(var35, var36, var19, var3 - 36.0F, 16.0F, 2.4F);
                    }

                    if (var9 && var3 >= 16.0F && var3 <= 41.0F || var16 && var3 < 24.0F) {
                        float var41 = var9
                            ? IchigoFX.sat((var3 - 16.0F) / 9.0F) * IchigoFX.sat((41.0F - var3) / 6.0F)
                            : IchigoFX.sat(var3 / 6.0F) * IchigoFX.sat((24.0F - var3) / 5.0F);

                        for (int var45 = 0; var45 < (var11 ? 9 : 6); var45++) {
                            bolt(var35, var36, var19, var14, var45, var41, var11 ? 1.52F : 1.16F);
                        }
                    }
                }

                if (var9 || var1 >= 55 && var18 || var1 == 52 && var15) {
                    for (int var38 = 0; var38 < 4; var38++) {
                        float var42 = (var14 * 0.042F + 0.25F * (float)var38) % 1.0F;
                        float var46 = 0.64F + var42 * (var9 ? 1.09F : 0.36F);
                        float var27 = var14 * 0.19F + (float)var38 * 1.67F;
                        Matrix4f var28 = new Matrix4f(var36).translate(0.0F, 0.15F + var42 * 1.75F, 0.0F).rotateZ(0.26F * IchigoFX.sin(var27));
                        IchigoFX.arc(
                            var35,
                            var28,
                            var27,
                            var27 + 2.35F,
                            var46,
                            0.052F * (1.0F - var42) + 0.009F,
                            0.9F,
                            var11 ? 16513791 : var19.flame(),
                            0.75F * IchigoFX.sin(var42 * (float) Math.PI),
                            true
                        );
                    }
                }

                if (var18 && (film || var15)) {
                    for (int var39 = 0; var39 < 12; var39++) {
                        float var43 = (float)(var39 % 2 == 0 ? 1 : -1) * (0.5F + 0.38F * IchigoFX.hash(140 + var39));
                        IchigoFX.line(
                            var35,
                            var36,
                            var43,
                            0.18F + 1.5F * IchigoFX.hash(var39),
                            0.37F,
                            0.0F,
                            0.045F,
                            -0.45F - 1.56F * IchigoFX.hash(var39 + (int)var14 / 2),
                            0.017F,
                            var19.flame(),
                            var19.edge(),
                            var15 ? 0.35F : 0.86F
                        );
                    }
                }

                if (film && var20 >= 0.0F && var21 >= -3.0F && var21 < 9.0F) {
                    boolean var40 = var16 || var9 || var2.equals("c_fall_fist") || var2.equals("c_cannon");
                    float var44 = var40 ? 1.6F : (var17 ? 0.68F : 0.96F);

                    float var47 = switch (var2) {
                        case "lunge", "wave", "grip" -> 4.2F;
                        case "ultimate", "c_cannon" -> 4.4F;
                        case "cross" -> 3.1F;
                        case "smash" -> 1.95F;
                        default -> 1.67F;
                    };
                    float var48 = var2.equals("slash2") || var2.equals("slash4") || var17 && (int)var20 % 4 == 0 ? -0.31F : 0.31F;
                    if (var9 || var2.equals("burst")) {
                        var47 = 0.0F;
                    }

                    float var50 = var2.equals("smash") ? 0.22F : 1.25F;
                    Matrix4f var29 = new Matrix4f(var36).translate(var47 == 0.0F ? 0.0F : var48, var50, -var47 * IchigoFX.sat((var21 + 3.0F) / 3.0F));
                    if (var21 >= 0.0F) {
                        IchigoFX.ring(var35, new Matrix4f(var29).rotateX((float) (Math.PI / 2)), var19, var21, 9.0F, var44 * 1.28F);
                        if (var40 || var17) {
                            IchigoFX.flash(var35, var29, var19, var21, var44 * 0.78F);
                        }

                        if (var40 || var2.equals("smash") || var2.equals("burst")) {
                            IchigoFX.ring(var35, var36, var19, var21, 10.0F, var44 * 1.9F);
                        }
                    }

                    if (var47 > 0.0F && var21 < 4.0F) {
                        for (int var30 = 0; var30 < (var40 ? 26 : 13); var30++) {
                            float var31 = (float) (Math.PI * 2) * (float)var30 / (float)(var40 ? 26 : 13) + var14 * 0.02F;
                            float var32 = var44 * (0.3F + 0.08F * var21 + 0.23F * IchigoFX.hash(var30));
                            float var33 = IchigoFX.cos(var31) * var32;
                            float var34 = IchigoFX.sin(var31) * var32;
                            IchigoFX.line(
                                var35,
                                var29,
                                var33,
                                var34,
                                0.0F,
                                var33 * 0.34F,
                                var34 * 0.34F,
                                -(0.55F + IchigoFX.hash(var30 + 14)) * var44,
                                0.033F * var44,
                                var19.flame(),
                                var19.edge(),
                                IchigoFX.sat((4.0F - var21) / 4.0F)
                            );
                        }
                    }
                }

                var5.popPose();
            }
        }
    }

    static void bolt(VertexConsumer var0, Matrix4f var1, IchigoFX.Ink var2, float var3, int var4, float var5, float var6) {
        float var7 = (float)var4 * 2.4F + var3 * 0.065F;
        float var8 = 0.27F * IchigoFX.cos(var7);
        float var9 = 0.94F;
        float var10 = 0.27F * IchigoFX.sin(var7);

        for (int var11 = 1; var11 <= 6; var11++) {
            float var12 = (float)var11 / 6.0F;
            float var13 = var7 + (IchigoFX.hash((int)var3 / 2 + var4 * 57 + var11 * 16) - 0.5F) * 0.9F;
            float var14 = (0.28F + var12 * var6) * IchigoFX.cos(var13);
            float var15 = 1.0F + var12 * (var4 % 2 == 0 ? 1.23F : -0.77F) + IchigoFX.hash(var4 + 31 * var11) * 0.23F;
            float var16 = (0.28F + var12 * var6) * IchigoFX.sin(var13);

            for (int var17 = 0; var17 < 2; var17++) {
                IchigoFX.line(
                    var0,
                    var1,
                    var14,
                    var15,
                    var16,
                    var14 - var8,
                    var15 - var9,
                    var16 - var10,
                    (var17 == 0 ? 0.064F : 0.023F) * (1.1F - var12 * 0.72F),
                    var17 == 0 ? var2.dark() : var2.flame(),
                    var17 == 0 ? var2.body() : var2.edge(),
                    var5
                );
            }

            var8 = var14;
            var9 = var15;
            var10 = var16;
        }
    }

    static int hit(FormScreen var0, double var1, double var3) {
        double var5 = (var1 - (double)var0.left) / (double)var0.scale - 9.0;
        double var7 = (var3 - (double)var0.top) / (double)var0.scale - 34.0;
        return !(var5 < 0.0) && !(var5 > 148.0) && !(var7 < 0.0) && !(var7 >= 190.0) && !(var7 % 19.0 > 17.0) ? 50 + (int)(var7 / 19.0) : -1;
    }

    static void select(FormScreen var0, int var1) {
        if (Luffy.is(var1)) {
            if (var0.initial.form() != var1) {
                Denji.NET.sendToServer(new Denji.Input(Denji.Key.values()[Denji.Key.FORM_11.ordinal() + var1 - 50]));
            }

            var0.onClose();
        }
    }

    static boolean arrow(FormScreen var0, int var1) {
        if (Luffy.is(var0.selected) && var1 >= 262 && var1 <= 265) {
            var0.selected = 50 + Math.floorMod(var0.selected - 50 + (var1 != 263 && var1 != 265 ? 1 : -1), 10);
            return true;
        } else {
            return false;
        }
    }

    static String tr(String var0) {
        return Component.translatable("luffy." + var0).getString();
    }

    static void menu(FormScreen var0, GuiGraphics var1, float var2) {
        int var3 = var0.selected;
        int var4 = 0xFF000000 | Luffy.color(var3);
        Minecraft var5 = Minecraft.getInstance();
        Font var6 = var5.font;
        PoseStack var7 = var1.pose();
        var1.fill(0, 0, var1.guiWidth(), var1.guiHeight(), -1996093168);
        var7.pushPose();
        var7.translate(var0.left, var0.top, 0.0F);
        var7.scale(var0.scale, var0.scale, 1.0F);
        var1.fill(0, 0, 478, 244, -183429599);
        var1.fill(0, 0, 478, 2, var4);
        var1.fillGradient(163, 24, 309, 219, 570425344 | Luffy.color(var3), 790294);
        FormScreen.text(var1, var6, "MONKEY D. LUFFY", 11, 12, -9356, 135);
        FormScreen.text(var1, var6, tr("skills"), 319, 12, -1, 148);
        FormScreen.text(var1, var6, tr("pick"), 11, 229, -1971979, 147);

        for (int var8 = 0; var8 < 10; var8++) {
            int var9 = 50 + var8;
            int var10 = 34 + var8 * 19;
            boolean var11 = var3 == var9;
            var1.fill(9, var10, 157, var10 + 17, var11 ? var4 : -987747783);
            FormScreen.text(
                var1,
                var6,
                var9 == var0.initial.form() ? ">" : (var8 == 9 ? "10" : "0" + (var8 + 1)),
                14,
                var10 + 5,
                var11 ? -15657693 : 0xFF000000 | Luffy.color(var9),
                13
            );
            FormScreen.text(var1, var6, Luffy.name(var9), 32, var10 + 5, var11 ? -15920096 : (var0.locked(var9) ? -8748920 : -1183235), 108);
            if (var0.locked(var9)) {
                FormScreen.lock(var1, 145, var10 + 5);
            }
        }

        for (int var12 = 0; var12 < CombatBar.SIZE; var12++) {
            Denji.Move var14 = CombatBar.skill(var3, var12);
            int var15 = 34 + 16 * var12;
            var1.fill(317, var15, 470, var15 + 14, -1272895178);
            FormScreen.text(var1, var6, Client.name(CombatBar.key(var12)), 320, var15 + 3, var4, 24);
            FormScreen.text(var1, var6, Luffy.label(var3, var14), 346, var15 + 3, -1116930, 120);
        }

        FormScreen.text(var1, var6, Client.name(Denji.Key.EXECUTION) + "  " + Luffy.FIN[var3 - 50], 317, 217, var4, 151);
        FormScreen.text(var1, var6, tr("hint." + var3), 169, 224, -1709580, 137);
        var1.drawCenteredString(var6, Luffy.name(var3), 236, 12, var4);
        var1.flush();
        var1.enableScissor(
            (int)(var0.left + 162.0F * var0.scale),
            (int)(var0.top + 24.0F * var0.scale),
            (int)(var0.left + 311.0F * var0.scale),
            (int)(var0.top + 215.0F * var0.scale)
        );
        if (var0.preview == null || var0.preview.style != var3) {
            var0.preview = new Rig(var3);
            var0.preview.preview = true;
        }

        var7.pushPose();
        var7.translate(236.0F, 196.0F, 105.0F);
        float var13 = var3 == 56 ? 48.0F : (var3 != 55 && var3 != 54 ? 64.0F : 55.0F);
        var7.scale(var13, -var13, var13);
        var7.mulPose(Axis.XP.rotationDegrees(4.0F));
        var7.mulPose(Axis.YP.rotationDegrees(158.0F + IchigoFX.sin(((float)var5.player.tickCount + var2) * 0.034F) * 15.0F));
        Lighting.setupForFlatItems();
        var0.preview.render(var5.player, var3, "", 0.0F, var2, var7, var1.bufferSource(), 15728880);
        var1.flush();
        Lighting.setupFor3DItems();
        var7.popPose();
        var1.disableScissor();
        var7.popPose();
    }

    static record Backup(GeoBone bone, float x, float y, float z, float rx, float ry, float rz, float sx, float sy, float sz) {
        Backup(GeoBone var1) {
            this(
                var1,
                var1.getPosX(),
                var1.getPosY(),
                var1.getPosZ(),
                var1.getRotX(),
                var1.getRotY(),
                var1.getRotZ(),
                var1.getScaleX(),
                var1.getScaleY(),
                var1.getScaleZ()
            );
        }

        void reset() {
            this.bone.updatePosition(this.x, this.y, this.z);
            this.bone.updateRotation(this.rx, this.ry, this.rz);
            this.bone.updateScale(this.sx, this.sy, this.sz);
        }
    }
}
