package com.krolasyon.golazo.client;

import com.krolasyon.golazo.Golazo;
import com.krolasyon.golazo.model.Mesh;
import com.krolasyon.golazo.net.Net;
import com.krolasyon.golazo.sim.Team;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Choose the teams and start; during a match: go on, change the camera or leave. */
public class MenuScreen extends Screen {
    private static final ResourceLocation LOGO = Golazo.id("textures/gui/logo.png");
    private static int home = 0, away = 1, minutes = 6, level = 1, side = 0;
    private static boolean night = true;

    public MenuScreen() { super(Component.translatable("golazo.menu")); }
    @Override public boolean isPauseScreen() { return true; }

    @Override
    protected void init() {
        int x = width / 2, y = height / 2;
        if (Director.active()) {
            first(addRenderableWidget(Button.builder(Component.translatable("golazo.menu.resume"), b -> onClose()).bounds(x - 80, y - 34, 160, 20).build()));
            addRenderableWidget(CycleButton.<Director.View>builder(q -> Component.translatable("golazo.view." + q.name().toLowerCase(java.util.Locale.ROOT))).withValues(Director.View.values()).withInitialValue(Director.view).create(x - 80, y - 10, 160, 20, Component.translatable("golazo.menu.camera"), (b, q) -> { Director.view = q; Pad.save(); }));
            pad(x - 80, y + 38, 160);
            addRenderableWidget(Button.builder(Component.translatable("golazo.menu.leave"), b -> { Net.CH.sendToServer(new Net.Leave()); onClose(); }).bounds(x - 80, y + 14, 160, 20).build());
            return;
        }
        for (int s = 0; s < 2; s++) {
            int q = s, cx = x + (s == 0 ? -100 : 100);
            addRenderableWidget(Button.builder(Component.literal("<"), b -> pick(q, -1)).bounds(cx - 76, y - 22, 20, 20).build());
            addRenderableWidget(Button.builder(Component.literal(">"), b -> pick(q, 1)).bounds(cx + 56, y - 22, 20, 20).build());
            addRenderableWidget(Button.builder(kindName(q), b -> { kind(q); b.setMessage(kindName(q)); }).bounds(cx + 37, y - 62, 42, 14).build());
            addRenderableWidget(Button.builder(Component.literal("?"), b -> { for (int i = new java.util.Random().nextInt(20) + 1; i > 0; i--) pick(q, 1); }).bounds(cx + 64, y - 46, 14, 14).build());
        }
        int by = y + 34;
        pad(x - 154, by + 48, 308);
        addRenderableWidget(CycleButton.<Integer>builder(m -> Component.translatable("golazo.menu.min", m)).withValues(4, 6, 8, 10, 12, 16, 20).withInitialValue(minutes).create(x - 154, by, 100, 20, Component.translatable("golazo.menu.length"), (b, m) -> minutes = m));
        addRenderableWidget(CycleButton.<Integer>builder(m -> Component.translatable("golazo.level." + m)).withValues(0, 1, 2).withInitialValue(level).create(x - 50, by, 100, 20, Component.translatable("golazo.menu.level"), (b, m) -> level = m));
        addRenderableWidget(CycleButton.<Boolean>builder(m -> Component.translatable(m ? "golazo.night" : "golazo.day")).withValues(true, false).withInitialValue(night).create(x + 54, by, 100, 20, Component.translatable("golazo.menu.time"), (b, m) -> night = m));
        addRenderableWidget(CycleButton.<Integer>builder(m -> Component.translatable(m == 0 ? "golazo.side.home" : "golazo.side.away")).withValues(0, 1).withInitialValue(side).create(x - 154, by + 24, 100, 20, Component.translatable("golazo.menu.side"), (b, m) -> side = m));
        first(addRenderableWidget(Button.builder(Component.translatable("golazo.menu.start"), b -> { Net.CH.sendToServer(new Net.Start(home, away, minutes, level, night, side)); onClose(); }).bounds(x - 50, by + 24, 100, 20).build()));
        addRenderableWidget(Button.builder(Component.translatable("golazo.menu.join"), b -> { Net.CH.sendToServer(new Net.Join(side)); onClose(); }).bounds(x + 54, by + 24, 100, 20).build());
    }

    /** with a controller something has to be chosen from the start */
    private void first(Button b) { if (Pad.on() && Pad.inUse) setInitialFocus(b); }
    private void pad(int x, int y, int w) {
        addRenderableWidget(CycleButton.<Pad.Layout>builder(q -> Component.translatable("golazo.pad." + q.name().toLowerCase(java.util.Locale.ROOT)).append(q == Pad.Layout.OFF ? "" : Pad.title().isEmpty() ? " - " + net.minecraft.client.resources.language.I18n.get("golazo.pad.none") : w > 200 ? " - " + Pad.title() : "")).withValues(Pad.Layout.values()).withInitialValue(Pad.layout).create(x, y, w, 20, Component.translatable("golazo.menu.pad"), (b, q) -> { Pad.layout = q; Pad.save(); }));
    }
    /** LB / RB: the other teams; the one of whichever side the buttons are on */
    void padPick(int d) { if (!Director.active()) pick(getFocused() instanceof net.minecraft.client.gui.components.AbstractWidget w && w.getX() > width / 2 ? 1 : 0, d); }
    /** Start: off we go, or back to the pitch */
    void padStart() { if (!Director.active()) Net.CH.sendToServer(new Net.Start(home, away, minutes, level, night, side)); onClose(); }

    /** the next one of the same kind, country or club */
    private static void pick(int s, int d) {
        int n = Team.ALL.length, q = s == 0 ? home : away, o = s == 0 ? away : home; boolean c = Team.ALL[q].club;
        do q = Math.floorMod(q + d, n); while (q == o || Team.ALL[q].club != c);
        if (s == 0) home = q; else away = q;
    }
    private static void kind(int s) {
        int q = s == 0 ? home : away, o = s == 0 ? away : home; boolean c = !Team.ALL[q].club;
        for (q = 0; q == o || Team.ALL[q].club != c; q++) { }
        if (s == 0) home = q; else away = q;
    }
    private static Component kindName(int s) { return Component.translatable(Team.ALL[s == 0 ? home : away].club ? "golazo.menu.clubs" : "golazo.menu.nations"); }

    @Override
    public boolean mouseScrolled(double mx, double my, double d) {
        if (Director.active() || Math.abs(my - (height / 2f - 19)) > 48 || Math.abs(Math.abs(mx - width / 2f) - 100) > 80) return super.mouseScrolled(mx, my, d);
        pick(mx < width / 2f ? 0 : 1, d > 0 ? -1 : 1); return true;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int x = width / 2, y = height / 2;
        g.pose().pushPose(); g.pose().translate(x - 80, Math.max(4, y - 118), 0); g.pose().scale(.625f, .625f, 1); com.mojang.blaze3d.systems.RenderSystem.enableBlend(); g.blit(LOGO, -20, 0, 0, 0, 0, 296, 74, 296, 74); g.pose().popPose();
        if (!Director.active()) {
            for (int s = 0; s < 2; s++) {
                Team t = Team.ALL[s == 0 ? home : away]; int cx = x + (s == 0 ? -100 : 100);
                g.fill(cx - 80, y - 66, cx + 80, y + 28, 0xB0101822); g.fill(cx - 80, y - 66, cx + 80, y - 64, t.main | 0xFF000000); g.fill(cx - 80, y - 64, cx + 80, y - 63, t.second | 0xFF000000);
                boolean alt = s == 1 && Team.clash(Team.ALL[home], t);
                shirt(g, cx, y - 58, Golazo.id("textures/entity/kit_" + t.id() + (alt ? "_a" : "_h") + ".png"));
                g.drawCenteredString(font, Hud.name(t), cx, y + 2, -1);
                String st = "★".repeat(Math.max(1, (t.rating - 74) / 3)); g.drawCenteredString(font, st + "  " + t.rating, cx, y + 14, 0xFFFFD84A);
            }
            g.drawCenteredString(font, "VS", x, y - 20, 0xFFFFE04A);
        }
        super.render(g, mx, my, pt);
    }

    /** the front of a shirt cut from the kit picture */
    private static void shirt(GuiGraphics g, int cx, int y, ResourceLocation t) {
        // the front of the chest, and the sleeves from their own strip
        g.pose().pushPose(); g.pose().translate(cx - 17, y + 3, 0); g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(26)); g.blit(t, -9, 0, 14, 25, 340, 257, 88, 62, 512, 512); g.pose().popPose();
        g.pose().pushPose(); g.pose().translate(cx + 17, y + 3, 0); g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-26)); g.blit(t, -5, 0, 14, 25, 84, 257, 88, 62, 512, 512); g.pose().popPose();
        g.blit(t, cx - 18, y, 36, 56, 56, 2, 144, 250, 512, 512);
    }
}
