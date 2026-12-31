package com.krolasyon.tidebell.client;

import com.krolasyon.tidebell.net.Net;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The last decision, and the end card. */
public final class Screens {
    static Component t(String k) { return Component.translatable("tidebell." + k); }
    public static class Choice extends Screen {
        int age; public Choice() { super(t("choice")); }
        @Override protected void init() { int w = Math.min(190, width / 2 - 16), y = height / 2 + 10; addRenderableWidget(Button.builder(t("choice.ring"), b -> pick(false)).bounds(width / 2 - w - 8, y, w, 20).build()); addRenderableWidget(Button.builder(t("choice.still"), b -> pick(true)).bounds(width / 2 + 8, y, w, 20).build()); }
        void pick(boolean still) { minecraft.setScreen(null); Net.up("choice", d -> d.putBoolean("still", still)); }
        @Override public boolean shouldCloseOnEsc() { return false; } @Override public boolean isPauseScreen() { return false; }
        @Override public void render(GuiGraphics g, int mx, int my, float pt) { g.fillGradient(0, 0, width, height, 0xC0060A10, 0xE0060A10); g.pose().pushPose(); g.pose().translate(width / 2f, height / 2f - 56, 0); g.pose().scale(2, 2, 1); g.drawCenteredString(font, title, 0, 0, 0xFFF2D48A); g.pose().popPose(); int w = Math.min(190, width / 2 - 16), y = height / 2 + 38; g.drawWordWrap(font, t("choice.ring.sub"), width / 2 - w - 8, y, w, 0xFFB8D8D0); g.drawWordWrap(font, t("choice.still.sub"), width / 2 + 8, y, w, 0xFFD0C0B0); super.render(g, mx, my, pt); }
    }
    public static class End extends Screen {
        final boolean still; public End(boolean s) { super(t("end")); still = s; }
        @Override protected void init() { addRenderableWidget(Button.builder(t("end.leave"), b -> { minecraft.setScreen(null); Net.up("leave", d -> {}); }).bounds(width / 2 - 90, height - 46, 180, 20).build()); }
        @Override public boolean shouldCloseOnEsc() { return false; } @Override public boolean isPauseScreen() { return false; }
        @Override public void render(GuiGraphics g, int mx, int my, float pt) { g.fill(0, 0, width, height, 0xFF05080C); g.pose().pushPose(); g.pose().translate(width / 2f, height * .2f, 0); g.pose().scale(3, 3, 1); g.drawCenteredString(font, t(still ? "end.still" : "end.tide"), 0, 0, 0xFFF2D48A); g.pose().popPose(); int y = (int) (height * .2f) + 44; for (int i = 1; i <= 6; i++) { g.drawCenteredString(font, t("credits." + i), width / 2, y, i % 2 == 1 ? 0xFFC79A3E : 0xFFE8E8E8); y += i % 2 == 0 ? 18 : 11; } super.render(g, mx, my, pt); }
    }
}
