package dev.rev.denji;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

final class JinView {
    JinView() {
    }

    static ResourceLocation resource(int var0, String var1) {
        if (!Jin.is(var0)) {
            return LuffyView.resource(var0, var1);
        } else {
            return Denji.id(switch (var1) {
                case "mesh" -> "geo/jin" + var0 + ".geo.json";
                case "animations" -> "animations/jin" + var0 + ".animation.json";
                default -> "textures/entity/jin" + var0 + ".png";
            });
        }
    }

    static void draw(LivingEntity var0, int var1, String var2, float var3, float var4, PoseStack var5, MultiBufferSource var6, int var7) {
        Client.rig(var0, var1).render(var0, var1, var2, var3, var4, var5, var6, var7);
    }

    static void hands(Rig var0, PoseStack var1, MultiBufferSource var2, int var3, float var4, String var5, float var6, float var7) {
        var0.time = var7;
        IchigoHands.hands(
            var0,
            var0.renderer,
            var0.mesh,
            var0.weaponSkin,
            var1,
            var2,
            var3,
            var4,
            var5.equals("shift") ? "shift_12" : (var5.equals("grip") ? "lunge" : var5),
            var6,
            var7,
            14
        );
    }

    static IchigoFX.Ink ink(int var0) {
        return new IchigoFX.Ink(591378, 3153990, var0 == 61 ? 6641889 : 10373613, 16775935, Jin.color(var0));
    }

    static int hit(FormScreen var0, double var1, double var3) {
        double var5 = (var1 - (double)var0.left) / (double)var0.scale;
        double var7 = (var3 - (double)var0.top) / (double)var0.scale - 39.0;
        return var5 >= 10.0 && var5 < 160.0 && var7 >= 0.0 && var7 < 162.0 && var7 % 54.0 < 49.0 ? 60 + (int)(var7 / 54.0) : -1;
    }

    static void select(FormScreen var0, int var1) {
        if (Jin.is(var1)) {
            if (var0.initial.form() != var1) {
                Denji.NET.sendToServer(new Denji.Input(Denji.Key.values()[Denji.Key.FORM_11.ordinal() + var1 - 60]));
            }

            var0.onClose();
        }
    }

    static boolean arrow(FormScreen var0, int var1) {
        if (Jin.is(var0.selected) && var1 >= 262 && var1 <= 265) {
            var0.selected = 60 + Math.floorMod(var0.selected - 60 + (var1 != 263 && var1 != 265 ? 1 : -1), 3);
            return true;
        } else {
            return false;
        }
    }

    static void menu(FormScreen var0, GuiGraphics var1, float var2) {
        int var3 = var0.selected;
        int var4 = 0xFF000000 | Jin.color(var3);
        int var5 = -593921;
        int var6 = -4674613;
        Minecraft var7 = Minecraft.getInstance();
        Font var8 = var7.font;
        PoseStack var9 = var1.pose();
        var1.fill(0, 0, var1.guiWidth(), var1.guiHeight(), -1744501745);
        var9.pushPose();
        var9.translate(var0.left, var0.top, 0.0F);
        var9.scale(var0.scale, var0.scale, 1.0F);
        var1.fillGradient(0, 0, 478, 244, -65662945, -83294192);
        var1.fill(0, 0, 478, 2, var4);
        var1.fill(10, 30, 468, 31, -11979428);
        FormScreen.text(var1, var8, "JIN MU-WON", 12, 12, var5, 138);
        var1.drawCenteredString(var8, Jin.name(var3), 237, 12, var4);
        FormScreen.text(var1, var8, Jin.tr("jin.skills"), 319, 12, var6, 144);

        for (int var10 = 0; var10 < 3; var10++) {
            int var11 = 60 + var10;
            int var12 = 39 + 54 * var10;
            boolean var13 = var3 == var11;
            int var14 = 0xFF000000 | Jin.color(var11);
            var1.fill(10, var12, 160, var12 + 49, var13 ? -13622466 : -15002075);
            var1.fill(10, var12, var13 ? 13 : 11, var12 + 49, var13 ? var14 : -11583130);
            FormScreen.text(var1, var8, "0" + (var10 + 1), 19, var12 + 8, var14, 15);
            FormScreen.text(var1, var8, Jin.name(var11), 38, var12 + 8, var0.locked(var11) ? -7827031 : var5, 108);
            if (var0.locked(var11)) {
                FormScreen.lock(var1, 148, var12 + 8);
            }

            FormScreen.text(var1, var8, Jin.tr("jin.role." + var11), 19, var12 + 23, var13 ? var5 : var6, 133);
            FormScreen.text(var1, var8, (var0.initial.form() == var11 ? "• " : "") + Jin.tr("jin.hint." + var11), 19, var12 + 35, var14, 133);
        }

        for (int var15 = 0; var15 < CombatBar.SIZE; var15++) {
            int var16 = 38 + 15 * var15;
            Denji.Move var17 = CombatBar.skill(var3, var15);
            var1.fill(316, var16, 468, var16 + 14, (var15 & 1) == 1 ? -15331041 : -14804951);
            FormScreen.text(var1, var8, Client.name(CombatBar.key(var15)), 320, var16 + 3, var4, 26);
            FormScreen.text(var1, var8, Jin.label(var3, var17), 349, var16 + 3, var5, 113);
        }

        var1.fill(316, 205, 468, 221, -13031348);
        FormScreen.text(var1, var8, Client.name(Denji.Key.EXECUTION), 320, 209, var4, 26);
        FormScreen.text(var1, var8, Jin.tr("finale.denji." + var3), 349, 209, var5, 115);
        FormScreen.text(var1, var8, Jin.tr("jin.nav"), 11, 229, var6, 448);
        FormScreen.text(var1, var8, Jin.tr("jin.tech." + var3), 11, 208, var4, 149);
        var1.fillGradient(166, 33, 310, 221, 335544320 | var4 & 16777215, 1358954496 | var4 & 16777215);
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
        var9.translate(238.0F, 193.0F, 105.0F);
        var9.scale(62.0F, -62.0F, 62.0F);
        var9.mulPose(Axis.XP.rotationDegrees(4.0F));
        var9.mulPose(Axis.YP.rotationDegrees(159.0F + 22.0F * (float)Math.sin((double)((float)var7.player.tickCount + var2) * 0.036)));
        Lighting.setupForFlatItems();
        var0.preview.render(var7.player, var3, "", 0.0F, var2, var9, var1.bufferSource(), 15728880);
        var1.flush();
        Lighting.setupFor3DItems();
        var9.popPose();
        var1.disableScissor();
        var9.popPose();
    }
}
