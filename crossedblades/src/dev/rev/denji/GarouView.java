package dev.rev.denji;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

final class GarouView {
    static final int[] FORMS = new int[]{90, 91, 92, 93, 94, 95, 96, 97};
    private static final Map<LivingEntity, Integer> FORMER = new WeakHashMap<>();
    private static final Map<LivingEntity, Rig[]> SECOND = new WeakHashMap<>();

    GarouView() {
    }

    static ResourceLocation resource(int var0, String var1) {
        var0 -= 90;

        return Denji.id(switch (var1) {
            case "mesh" -> "geo/garou" + var0 + ".geo.json";
            case "animations" -> "animations/garou" + var0 + ".animation.json";
            default -> "textures/entity/garou" + var0 + ".png";
        });
    }

    static int hit(FormScreen var0, double var1, double var3) {
        double var5 = (var1 - (double)var0.left) / (double)var0.scale;
        double var7 = (var3 - (double)var0.top) / (double)var0.scale - 35.0;
        return var5 >= 10.0 && var5 < 160.0 && var7 >= 0.0 && var7 < 176.0 ? FORMS[(int)(var7 / 22.0)] : -1;
    }

    static void select(FormScreen var0, int var1) {
        if (Garou.is(var1)) {
            if (var0.initial.form() != var1) {
                Denji.NET.sendToServer(new Denji.Input(Denji.Key.values()[Denji.Key.FORM_11.ordinal() + (var1 - 90)]));
            }

            var0.onClose();
        }
    }

    static boolean arrow(FormScreen var0, int var1) {
        if (Garou.is(var0.selected) && var1 >= 262 && var1 <= 265) {
            var0.selected = FORMS[Math.floorMod(var0.selected - 90 + (var1 != 263 && var1 != 265 ? 1 : -1), 8)];
            return true;
        } else {
            return false;
        }
    }

    static void menu(FormScreen var0, GuiGraphics var1, float var2) {
        int var3 = var0.selected;
        int var4 = 0xFF000000 | Sung.color(var3);
        int var5 = -593921;
        int var6 = -4674613;
        Minecraft var7 = Minecraft.getInstance();
        Font var8 = var7.font;
        PoseStack var9 = var1.pose();
        var1.fill(0, 0, var1.guiWidth(), var1.guiHeight(), -1744501745);
        var9.pushPose();
        var9.translate(var0.left, var0.top, 0.0F);
        var9.scale(var0.scale, var0.scale, 1.0F);
        var1.fillGradient(0, 0, 478, 244, -133885920, -83491052);
        var1.fill(0, 0, 478, 2, var4);
        var1.fill(10, 30, 468, 31, -11979428);
        FormScreen.text(var1, var8, "GAROU", 12, 12, var5, 138);
        var1.drawCenteredString(var8, Sung.name(var3), 237, 12, var4);
        FormScreen.text(var1, var8, Sung.tr("sung.skills"), 319, 12, var6, 144);

        for (int var10 = 0; var10 < 8; var10++) {
            int var11 = FORMS[var10];
            int var12 = 35 + 22 * var10;
            int var13 = 0xFF000000 | Sung.color(var11);
            boolean var14 = var11 == var3;
            boolean var15 = var0.locked(var11);
            var1.fill(10, var12, 160, var12 + 20, var14 ? 1377907553 + (var13 & 986895) : -1727129038);
            var1.fill(10, var12, var14 ? 13 : 11, var12 + 20, var14 ? var13 : -13614488);
            FormScreen.text(var1, var8, (var10 < 9 ? "0" : "") + (var10 + 1), 17, var12 + 6, var13, 14);
            FormScreen.text(var1, var8, Sung.name(var11), 34, var12 + 6, var15 ? -7827031 : (var14 ? -1 : -4338201), var15 ? 92 : 119);
            if (var15) {
                FormScreen.lock(var1, 142, var12 + 6);
            }

            if (var0.initial.form() == var11) {
                var1.fill(154, var12 + 8, 158, var12 + 12, var13);
            }
        }

        for (int var16 = 0; var16 < CombatBar.SIZE; var16++) {
            int var18 = 38 + 15 * var16;
            Denji.Move var21 = CombatBar.skill(var3, var16);
            var1.fill(316, var18, 468, var18 + 14, (var16 & 1) == 1 ? -15331041 : -14804951);
            FormScreen.text(var1, var8, Client.name(CombatBar.key(var16)), 320, var18 + 3, var4, 26);
            FormScreen.text(var1, var8, Sung.label(var3, var21), 349, var18 + 3, var5, 113);
        }

        var1.fill(316, 205, 468, 221, -13031348);
        FormScreen.text(var1, var8, Client.name(Denji.Key.EXECUTION), 320, 209, var4, 26);
        FormScreen.text(var1, var8, Sung.tr("finale.denji." + var3), 349, 209, var5, 115);
        FormScreen.text(var1, var8, Sung.tr("garou.nav"), 11, 229, var6, 448);
        int var17 = GarouFX.copies.getOrDefault(var7.player, 0);
        if (var17 > 0 && (var17 & 0xFF) < Denji.Move.values().length) {
            String var19 = Sung.tr(Garou.tech(var17 >>> 8, Denji.Move.values()[var17 & 0xFF]));
            FormScreen.text(var1, var8, Sung.tr("garou.stored") + " " + var19 + "  >", 12, 214, -6494982, 146);
        }

        FormScreen.text(var1, var8, Sung.tr("sung.tech." + var3), 170, 207, var4, 137);
        var1.fillGradient(166, 33, 310, 202, 335544320 | var4 & 16777215, 1358954496 | var4 & 16777215);
        var1.flush();
        var1.enableScissor(
            (int)(var0.left + 164.0F * var0.scale),
            (int)(var0.top + 32.0F * var0.scale),
            (int)(var0.left + 313.0F * var0.scale),
            (int)(var0.top + 221.0F * var0.scale)
        );
        if (var0.preview == null || var0.preview.style != var3) {
            var0.preview = new Rig(var3);
            var0.preview.preview = true;
        }

        var9.pushPose();
        float var20 = var3 == 96 ? 52.0F : (var3 >= 94 ? 59.0F : 63.0F);
        var9.translate(238.0F, 188.0F, 105.0F);
        var9.scale(var20, -var20, var20);
        var9.mulPose(Axis.XP.rotationDegrees(4.0F));
        var9.mulPose(Axis.YP.rotationDegrees(159.0F + 22.0F * (float)Math.sin((double)((float)var7.player.tickCount + var2) * 0.036)));
        Lighting.setupForFlatItems();
        var0.preview.render(var7.player, var3, "", 0.0F, var2, var9, var1.bufferSource(), 15728880);
        var1.flush();
        Lighting.setupFor3DItems();
        var9.popPose();
        var1.disableScissor();
        switches(var1, var8);
        var9.popPose();
    }

    static float size(int f) {
        return switch (f) {
            case 94 -> 1.04F;
            case 95 -> 1.18F;
            case 96 -> 1.12F;
            case 97 -> 1.06F;
            default -> 1.0F;
        };
    }

    static void draw(LivingEntity var0, int var1, String var2, float var3, float var4, PoseStack var5, MultiBufferSource var6, int var7) {
        float var8 = size(var1);
        var5.pushPose();

        try {
            GarouFX.begin(var0, var1, var4);
            var5.scale(var8, var8, var8);
            Client.rig(var0, var1).render(var0, var1, var2, var3, var4, var5, var6, var7);
            GarouFX.end();
            change(var0, var1, var2, var3, var4, var5, var6, var7, var8);
        } finally {
            GarouFX.end();
            var5.popPose();
        }
    }

    private static void change(LivingEntity e, int f, String clip, float age, float partial, PoseStack pose, MultiBufferSource out, int light, float size) {
        if (!clip.startsWith("shift_")) {
            FORMER.put(e, f);
            SECOND.remove(e);
        } else {
            int to = Integer.parseInt(clip.substring(6));
            if (Garou.is(to)) {
                int was = f != to ? f : FORMER.getOrDefault(e, to);
                if (was != to && Garou.is(was)) {
                    float at = (float)GarouArt.REVEAL[to - 90];
                    float k = f != to ? (age - at + 15.0F) / 15.0F : 1.0F - (age - at) / 9.0F;
                    if (!(k <= 0.02F) && !(k > 1.05F)) {
                        int other = f != to ? to : was;
                        Rig[] r = SECOND.computeIfAbsent(e, x -> new Rig[8]);
                        if (r[other - 90] == null) {
                            r[other - 90] = new Rig(Rig.styleFor(other));
                        }

                        Rig rig = r[other - 90];
                        float grow = (size(other) / size - 1.0F) * k + 1.012F;
                        pose.pushPose();
                        pose.scale(grow, grow, grow);
                        rig.gone = Math.max(0.02F, 1.0F - k);

                        try {
                            rig.render(e, other, clip, age, partial, pose, out, light);
                        } finally {
                            pose.popPose();
                        }
                    }
                }
            }
        }
    }

    static boolean turned(FormScreen s, double x, double y) {
        double u = (x - (double)s.left) / (double)s.scale;
        double v = (y - (double)s.top) / (double)s.scale;
        if (Garou.is(s.selected) && u >= 10.0 && u < 160.0 && v >= 212.0 && v < 224.0 && GarouFX.copies.getOrDefault(Minecraft.getInstance().player, 0) > 0) {
            Denji.NET.sendToServer(new Denji.Input(Denji.Key.PRISM_31));
            return true;
        } else if (Garou.is(s.selected) && !(v < 217.0) && !(v > 227.0) && !(u < 166.0) && !(u > 310.0)) {
            GarouTune.turn(u < 222.0 ? 0 : (u < 268.0 ? 1 : 2));
            return true;
        } else {
            return false;
        }
    }

    private static void switches(GuiGraphics g, Font font) {
        String[] t = new String[]{
            Sung.tr("garou.fx." + GarouTune.level()),
            Sung.tr("garou.shake." + (GarouTune.shake() ? 1 : 0)),
            Sung.tr("garou.flash." + (GarouTune.flash() ? 1 : 0))
        };
        int[] x = new int[]{166, 222, 268, 311};

        for (int i = 0; i < 3; i++) {
            g.fill(x[i], 217, x[i + 1] - 2, 227, -535289805);
            FormScreen.text(g, font, t[i], x[i] + 3, 218, -2563856, x[i + 1] - x[i] - 7);
        }
    }
}
