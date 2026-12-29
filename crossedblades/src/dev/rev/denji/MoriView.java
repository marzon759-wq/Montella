package dev.rev.denji;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.GeoBone;

final class MoriView {
    MoriView() {
    }

    static ResourceLocation resource(int var0, String var1) {
        String var2 = "mori" + Mori.SKIN[Mori.idx(var0)];

        return Denji.id(switch (var1) {
            case "mesh" -> "geo/" + var2 + ".geo.json";
            case "animations" -> "animations/" + var2 + ".animation.json";
            default -> "textures/entity/" + var2 + ".png";
        });
    }

    static int lighting(Rig var0, GeoBone var1, int var2) {
        String var3 = var1.getName();

        return switch (var3) {
            case "irises", "moriFire", "moriGleam", "moriHalo" -> 15728880;
            default -> var2;
        };
    }

    static int hit(FormScreen var0, double var1, double var3) {
        double var5 = (var1 - (double)var0.left) / (double)var0.scale;
        double var7 = (var3 - (double)var0.top) / (double)var0.scale - 36.0;
        return var5 >= 10.0 && var5 < 158.0 && var7 >= 0.0 && var7 < 180.0 ? 98 + (int)(var7 / 18.0) : -1;
    }

    static void select(FormScreen var0, int var1) {
        if (Mori.is(var1)) {
            if (var0.locked(var1)) {
                var0.selected = var1;
            } else {
                if (var1 != var0.initial.form()) {
                    Denji.NET.sendToServer(new Denji.Input(Denji.Key.values()[Denji.Key.FORM_11.ordinal() + Mori.idx(var1)]));
                }

                var0.onClose();
            }
        }
    }

    static boolean arrow(FormScreen var0, int var1) {
        if (var1 >= 262 && var1 <= 265) {
            var0.selected = 98 + Math.floorMod(var0.selected - 98 + (var1 != 263 && var1 != 265 ? 1 : -1), 10);
            return true;
        } else {
            return false;
        }
    }

    static void menu(FormScreen var0, GuiGraphics var1, float var2) {
        int var3 = var0.selected;
        int var4 = Mori.color(var3);
        int var5 = 0xFF000000 | var4;
        int var6 = -1641992;
        int var7 = -6179644;
        Minecraft var8 = Minecraft.getInstance();
        Font var9 = var8.font;
        if (var8.player != null) {
            PoseStack var10 = var1.pose();
            var1.fill(0, 0, var1.guiWidth(), var1.guiHeight(), -1476065264);
            var10.pushPose();
            var10.translate(var0.left, var0.top, 0.0F);
            var10.scale(var0.scale, var0.scale, 1.0F);
            var1.fillGradient(0, 0, 478, 244, -99542232, -49803495);
            var1.fill(0, 0, 478, 2, var5);
            var1.fill(10, 30, 468, 31, -13548713);
            var1.fill(12, 10, 15, 21, var5);
            FormScreen.text(var1, var9, "JIN MORI", 22, 12, var6, 74);
            FormScreen.text(var1, var9, "GOH", 125, 12, var7, 31);
            var1.drawCenteredString(var9, Sung.name(var3), 237, 12, var5);
            FormScreen.text(var1, var9, Sung.tr("mori.moves"), 318, 12, var7, 142);

            for (int var11 = 0; var11 < 10; var11++) {
                int var12 = 98 + var11;
                int var13 = 36 + var11 * 18;
                int var14 = Mori.color(var12) | 0xFF000000;
                var1.fill(10, var13, 158, var13 + 17, var12 == var3 ? -14272696 : -15589586);
                var1.fill(10, var13, var12 == var3 ? 13 : 11, var13 + 17, var14);
                FormScreen.text(var1, var9, var11 < 9 ? "0" + (var11 + 1) : "10", 17, var13 + 5, var14, 14);
                FormScreen.text(var1, var9, Sung.name(var12), 35, var13 + 5, var12 == var3 ? -1 : (var0.locked(var12) ? -8220508 : var6), 101);
                if (var0.locked(var12)) {
                    FormScreen.lock(var1, 142, var13 + 4);
                } else if (var0.initial.form() == var12) {
                    var1.fill(146, var13 + 6, 151, var13 + 11, var14);
                }
            }

            for (int var15 = 0; var15 <= CombatBar.SIZE; var15++) {
                boolean var16 = var15 == CombatBar.SIZE;
                int var17 = 36 + 15 * var15;
                var1.fill(316, var17, 468, var17 + 14, var16 ? -13620694 : (var15 % 2 == 0 ? -15589586 : -15787739));
                FormScreen.text(var1, var9, Client.name(var16 ? Denji.Key.EXECUTION : CombatBar.key(var15)), 320, var17 + 3, var16 ? -14479 : var5, 27);
                FormScreen.text(var1, var9, var16 ? Sung.tr("finale.denji." + var3) : Sung.label(var3, CombatBar.skill(var3, var15)), 350, var17 + 3, var6, 113);
            }

            FormScreen.text(var1, var9, Sung.tr("sung.tech." + var3), 169, 206, var5, 139);
            FormScreen.text(var1, var9, Sung.tr(var0.locked(var3) ? "mori.locked" : "mori.nav"), 12, 227, var7, 450);
            var1.fillGradient(165, 36, 309, 199, 251658240 | var4, 922746880 | var4);
            var1.flush();
            var1.enableScissor(
                (int)(var0.left + 164.0F * var0.scale),
                (int)(var0.top + 31.0F * var0.scale),
                (int)(var0.left + 312.0F * var0.scale),
                (int)(var0.top + 200.0F * var0.scale)
            );
            if (var0.preview == null || var0.preview.style != var3) {
                var0.preview = new Rig(var3);
                var0.preview.preview = true;
            }

            var10.pushPose();
            var10.translate(237.0F, 188.0F, 105.0F);
            var10.scale(60.0F, -60.0F, 60.0F);
            var10.mulPose(Axis.XP.rotationDegrees(3.0F));
            var10.mulPose(Axis.YP.rotationDegrees(164.0F + 16.0F * (float)Math.sin((double)((float)var8.player.tickCount + var2) * 0.035)));
            Lighting.setupForFlatItems();
            var0.preview.render(var8.player, var3, "", 0.0F, var2, var10, var1.bufferSource(), 15728880);
            var1.flush();
            Lighting.setupFor3DItems();
            var10.popPose();
            var1.disableScissor();
            var10.popPose();
        }
    }
}
