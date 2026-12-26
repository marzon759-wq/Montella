package com.krolasyon.beyblade.client;

import com.krolasyon.beyblade.compat.V;
import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.krolasyon.beyblade.entity.CommonBeybladeEntity;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The player's own bey, top left. Normally just the icon, the two bars and one box per special move; holding the player
 * list key (Tab) opens the list with names, battle mode, order and the rest of the keys.
 */
public class LibraHud {
    private static final float SCALE = 0.75F;
    private static final int WIDTH = 132;
    private static final int[] MODE_COLORS = new int[]{-40880, -10444545, -9371760, -12208};
    private static final int PANEL = 0x78080A10;
    private static final int TRACK = 0xFF1E2230;
    private static final int KEY = 0xFFFFE070;
    private static final int TEXT = 0xFFE4E8F0;
    private static final int DIM = 0xFF8A90A0;

    private static int argb(float[] c, float lift) {
        int r = (int)(255.0F * Mth.clamp(c[0] + lift, 0.0F, 1.0F));
        int g = (int)(255.0F * Mth.clamp(c[1] + lift, 0.0F, 1.0F));
        int b = (int)(255.0F * Mth.clamp(c[2] + lift, 0.0F, 1.0F));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static ResourceLocation icon(BeybladeEntity bey) {
        String n = bey instanceof CommonBeybladeEntity c ? "common_" + c.getVariant() : bey.kindId();
        return V.rl("librabeyblade", "textures/item/" + n + "_icon.png");
    }

    private static boolean locked(BeybladeEntity bey, int i) {
        return !bey.abilityAvailable(i);
    }

    private static boolean active(BeybladeEntity bey, int i) {
        return bey.getAbility() == i || i == bey.buffAbility() && bey.isShielded();
    }

    private static String key(KeyMapping k) {
        return k.getTranslatedKeyMessage().getString();
    }

    private static void bar(GuiGraphics g, int x, int y, int w, int h, float v, int col) {
        g.fill(x, y, x + w, y + h, TRACK);
        g.fill(x, y, x + (int)(w * Mth.clamp(v, 0.0F, 1.0F)), y + h, col);
    }

    public void render(GuiGraphics g, float partial, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) {
            return;
        }
        List<BeybladeEntity> list = mc.level
            .getEntitiesOfClass(BeybladeEntity.class, mc.player.getBoundingBox().inflate(96.0), b -> mc.player.getUUID().equals(b.getOwnerId()));
        if (list.isEmpty()) {
            return;
        }
        BeybladeEntity bey = list.get(0);
        Font font = mc.font;
        int accent = argb(SpecialClashFx.color(bey), 0.12F);
        boolean open = mc.options.keyPlayerList.isDown();
        g.pose().pushPose();
        g.pose().translate(4.0F, 4.0F, 0.0F);
        g.pose().scale(SCALE, SCALE, 1.0F);

        g.fill(0, 0, WIDTH, 45, PANEL);
        g.fill(0, 0, 2, 45, accent);
        g.blit(icon(bey), 6, 4, 0.0F, 0.0F, 20, 20, 20, 20);
        String lv = "Lv " + bey.getLevel();
        String name = font.plainSubstrByWidth(Component.translatable(bey.titleKey()).getString(), WIDTH - 40 - font.width(lv));
        g.drawString(font, name, 30, 4, accent, true);
        g.drawString(font, lv, WIDTH - 4 - font.width(lv), 4, DIM, true);

        float ratio = bey.spinRatio();
        bar(g, 30, 15, WIDTH - 34, 5, ratio, ratio > 0.5F ? 0xFF7CE07A : ratio > 0.2F ? 0xFFFFD040 : 0xFFFF4A36);
        boolean spirit = bey.isSpiritActive();
        boolean ready = bey.getSpirit() >= 100;
        float sr = spirit ? bey.spiritRemaining() / 180.0F : bey.getSpirit() / 100.0F;
        boolean blink = mc.level.getGameTime() / 4L % 2L == 0L;
        bar(g, 30, 22, WIDTH - 34, 3, sr, (spirit || ready) && blink ? 0xFFFFF0A0 : 0xFFE0A030);

        int n = bey.abilityCount();
        int step = Math.min(21, (WIDTH - 8) / Math.max(1, n));
        for (int i = 1; i <= n; i++) {
            this.box(g, font, bey, i, 6 + (i - 1) * step, 29, step - 2, accent);
        }
        if (open) {
            this.details(g, font, bey, accent);
        } else if (bey.tickCount < 200) {
            // only a short reminder after the launch, then it gets out of the way
            Component hint = Component.literal("[" + key(mc.options.keyPlayerList) + "] ").append(Component.translatable("hud.librabeyblade.more"));
            g.drawString(font, hint, 6, 48, DIM, true);
        }
        g.pose().popPose();
    }

    private void box(GuiGraphics g, Font font, BeybladeEntity bey, int i, int x, int y, int w, int accent) {
        int cd = bey.cooldownRemaining(i);
        boolean off = cd > 0 || locked(bey, i);
        boolean on = active(bey, i);
        g.fill(x, y, x + w, y + 12, on ? accent : TRACK);
        g.fill(x, y + 11, x + w, y + 12, off ? 0xFF3A4050 : accent);
        String s = locked(bey, i) ? "-" : cd > 0 ? String.valueOf((cd + 19) / 20) : key(ClientSetup.ABILITY_KEYS[i - 1]);
        s = font.plainSubstrByWidth(s, w);
        g.drawString(font, s, x + (w - font.width(s)) / 2 + 1, y + 2, on ? 0xFFFFFFFF : off ? DIM : KEY, !on);
    }

    private void details(GuiGraphics g, Font font, BeybladeEntity bey, int accent) {
        Component passive = bey.passiveLine();
        boolean last = bey.isFinalDrive() || bey.isLifeAfterDeath();
        int rows = bey.abilityCount() + 5 + (passive != null ? 1 : 0) + (last ? 1 : 0);
        int w = WIDTH;
        for (int i = 1; i <= bey.abilityCount(); i++) {
            w = Math.max(w, 34 + font.width(Component.translatable(bey.abilityKey(i))));
        }
        if (passive != null) {
            w = Math.max(w, 12 + font.width(passive));
        }
        int y = 48;
        g.fill(0, y, w, y + rows * 10 + 6, PANEL);
        g.fill(0, y, 2, y + rows * 10 + 6, accent);
        y += 4;
        for (int i = 1; i <= bey.abilityCount(); i++) {
            boolean off = bey.cooldownRemaining(i) > 0 || locked(bey, i);
            MutableComponent t = Component.translatable(bey.abilityKey(i));
            if (locked(bey, i) && bey instanceof CommonBeybladeEntity && i == 3) {
                t.append(" (Lv5)");
            }
            y = this.row(g, font, ClientSetup.ABILITY_KEYS[i - 1], t, off ? DIM : TEXT, y);
        }
        y = this.row(
            g, font, ClientSetup.MODE_KEY,
            Component.translatable("mode.librabeyblade." + BeybladeEntity.MODE_IDS[bey.getMode()]).append(bey.getMode() == bey.nativeMode() ? " ★" : ""),
            MODE_COLORS[bey.getMode()], y
        );
        y = this.row(g, font, ClientSetup.COMMAND_KEY, Component.translatable("order.librabeyblade." + BeybladeEntity.ORDER_IDS[bey.getOrder()]), TEXT, y);
        String sp = bey.isSpiritActive() ? "hud.librabeyblade.spirit_on" : bey.getSpirit() >= 100 ? "hud.librabeyblade.spirit_ready" : "hud.librabeyblade.spirit";
        y = this.row(g, font, ClientSetup.SPIRIT_KEY, Component.translatable(sp), 0xFFFFC860, y);
        y = this.row(g, font, ClientSetup.RECALL_KEY, Component.translatable("hud.librabeyblade.recall"), TEXT, y);
        g.drawString(font, Component.translatable("hud.librabeyblade.spin", Mth.ceil(bey.getSpin()), Mth.ceil(bey.getMaxSpin())), 6, y, DIM, true);
        y += 10;
        if (passive != null) {
            g.drawString(font, passive, 6, y, 0xFFFF6070, true);
            y += 10;
        }
        if (last) {
            g.drawString(font, Component.translatable(bey.isFinalDrive() ? "hud.librabeyblade.final_drive" : "hud.librabeyblade.lad"), 6, y, 0xFF60FF90, true);
        }
    }

    private int row(GuiGraphics g, Font font, KeyMapping k, Component text, int col, int y) {
        g.drawString(font, "[" + key(k) + "]", 6, y, KEY, true);
        g.drawString(font, text, 28, y, col, true);
        return y + 10;
    }
}
