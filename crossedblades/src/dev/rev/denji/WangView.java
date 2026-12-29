package dev.rev.denji;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

final class WangView {
    static final int[] FORMS = new int[]{63, 64, 65, 66, 67, 68};

    WangView() {
    }

    static ResourceLocation resource(int var0, String var1) {
        var0 -= 63;

        return Denji.id(switch (var1) {
            case "mesh" -> "geo/wang" + var0 + ".geo.json";
            case "animations" -> "animations/wang" + var0 + ".animation.json";
            default -> "textures/entity/wang" + var0 + ".png";
        });
    }

    static int hit(FormScreen var0, double var1, double var3) {
        double var5 = (var1 - (double)var0.left) / (double)var0.scale;
        double var7 = (var3 - (double)var0.top) / (double)var0.scale - 35.0;
        return var5 >= 10.0 && var5 < 160.0 && var7 >= 0.0 && var7 < 180.0 ? FORMS[(int)(var7 / 30.0)] : -1;
    }

    static void select(FormScreen var0, int var1) {
        if (Wang.is(var1)) {
            if (var0.initial.form() != var1) {
                Denji.NET.sendToServer(new Denji.Input(Denji.Key.values()[Denji.Key.FORM_11.ordinal() + (var1 - 63)]));
            }

            var0.onClose();
        }
    }

    static boolean arrow(FormScreen var0, int var1) {
        if (Wang.is(var0.selected) && var1 >= 262 && var1 <= 265) {
            var0.selected = FORMS[Math.floorMod(var0.selected - 63 + (var1 != 263 && var1 != 265 ? 1 : -1), 6)];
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
        FormScreen.text(var1, var8, "WANG LING", 12, 12, var5, 138);
        var1.drawCenteredString(var8, Sung.name(var3), 237, 12, var4);
        FormScreen.text(var1, var8, Sung.tr("sung.skills"), 319, 12, var6, 144);

        for (int var10 = 0; var10 < 6; var10++) {
            int var11 = FORMS[var10];
            int var12 = 35 + 30 * var10;
            int var13 = 0xFF000000 | Sung.color(var11);
            boolean var14 = var11 == var3;
            var1.fill(10, var12, 160, var12 + 28, var14 ? 1377907553 + (var13 & 986895) : -1727129038);
            var1.fill(10, var12, var14 ? 13 : 11, var12 + 28, var14 ? var13 : -13614488);
            FormScreen.text(var1, var8, (var10 < 9 ? "0" : "") + (var10 + 1), 17, var12 + 10, var13, 14);
            FormScreen.text(var1, var8, Sung.name(var11), 34, var12 + 10, var14 ? -1 : (var0.locked(var11) ? -9012358 : -4338201), 110);
            if (var0.locked(var11)) {
                FormScreen.lock(var1, 148, var12 + 10);
            }

            if (var0.initial.form() == var11) {
                var1.fill(154, var12 + 12, 158, var12 + 16, var13);
            }
        }

        for (int var15 = 0; var15 < CombatBar.SIZE; var15++) {
            int var16 = 38 + 15 * var15;
            Denji.Move var17 = CombatBar.skill(var3, var15);
            var1.fill(316, var16, 468, var16 + 14, (var15 & 1) == 1 ? -15331041 : -14804951);
            FormScreen.text(var1, var8, Client.name(CombatBar.key(var15)), 320, var16 + 3, var4, 26);
            FormScreen.text(var1, var8, Sung.label(var3, var17), 349, var16 + 3, var5, 113);
        }

        var1.fill(316, 205, 468, 221, -13031348);
        FormScreen.text(var1, var8, Client.name(Denji.Key.EXECUTION), 320, 209, var4, 26);
        FormScreen.text(var1, var8, Sung.tr("finale.denji." + var3), 349, 209, var5, 115);
        FormScreen.text(var1, var8, Sung.tr("wang.nav"), 11, 229, var6, 448);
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
        var9.translate(238.0F, 188.0F, 105.0F);
        var9.scale(65.0F, -65.0F, 65.0F);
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
