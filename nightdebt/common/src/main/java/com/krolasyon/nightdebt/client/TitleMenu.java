package com.krolasyon.nightdebt.client;

import com.krolasyon.nightdebt.compat.Compat;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * The Night Debt's own title screen: a night sky with too many stars and a moon eaten away, the stripped village, the
 * black pillar on the horizon, the writing on the wall. Keep the mouse still and two lidless eyes open in the trees,
 * and come nearer. And in the corner, the app it is brought to you by.
 */
public class TitleMenu extends TitleScreen {
    public static final String APP_URL = "https://play.google.com/store/apps/details?id=com.kyvix.photoeditor&hl=tr";
    static final ResourceLocation APP = Compat.rl("textures/gui/menu_app.png");

    private final List<Entry> entries = new ArrayList<>();
    private Entry app;
    private int ticks, still;
    private double lmx, lmy;
    private float eyes, eyesO, near, nearO;
    private final float[][] stars = new float[260][];

    public TitleMenu() {
        super();
        java.util.Random r = new java.util.Random(1987);
        for (int i = 0; i < stars.length; i++) stars[i] = new float[]{r.nextFloat(), (float) Math.pow(r.nextFloat(), 1.6), r.nextFloat() * 6.28f, 0.4f + r.nextFloat() * 0.6f};
    }

    final class Entry extends AbstractButton {
        final Runnable action;
        final boolean small;
        float hover;

        Entry(int x, int y, int w, int h, Component label, Runnable action, boolean small) {
            super(x, y, w, h, label);
            this.action = action;
            this.small = small;
        }

        @Override public void onPress() { action.run(); }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            boolean on = isHoveredOrFocused();
            hover = Mth.lerp(0.25f, hover, on ? 1f : 0f);
            int col = on ? 0xFFF0EEF8 : 0xFFA8A8C0;
            if (small) {
                g.drawString(font, getMessage(), getX(), getY() + (height - 8) / 2, col, true);
                return;
            }
            String txt = getMessage().getString();
            int tx = getX() + (int) (10 * hover);
            g.pose().pushPose();
            g.pose().translate(tx, getY() + 2, 0);
            g.pose().scale(1.5f, 1.5f, 1f);
            g.drawString(font, txt, 0, 0, col, true);
            g.pose().popPose();
            if (hover > 0.02f) {
                int a = (int) (hover * 255) << 24;
                g.drawString(font, "›", getX() - 4, getY() + 3, a | 0x9098E0, false);
                int len = (int) ((font.width(txt) * 1.5f + 6) * hover);
                g.fill(tx, getY() + height - 3, tx + len, getY() + height - 2, a | 0x5A60A8);
            }
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
    }

    @Override
    protected void init() {
        entries.clear();
        clearWidgets();
        Minecraft mc = Minecraft.getInstance();
        int x = Math.max(28, width / 12), y = height / 2 - 6, step = 22;
        add(x, y, "menu.nightdebt.start", () -> mc.setScreen(new net.minecraft.client.gui.screens.worldselection.SelectWorldScreen(this)));
        add(x, y + step, "menu.nightdebt.multiplayer", () -> mc.setScreen(new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(this)));
        add(x, y + step * 2, "menu.nightdebt.settings", () -> mc.setScreen(com.krolasyon.nightdebt.compat.ClientCompat.options(this)));
        add(x, y + step * 3, "menu.nightdebt.quit", mc::stop);
        // the app this is brought to you by: straight to its store page
        Component by = Component.literal(I18n.get("menu.nightdebt.by"));
        int bw = font.width(by) + 30;
        app = new Entry(width - bw - 8, height - 26, bw, 20, by, () -> Util.getPlatform().openUri(APP_URL), true);
        entries.add(app);
        addWidget(app);
    }

    private void add(int x, int y, String key, Runnable r) {
        Component label = Component.translatable(key);
        Entry e = new Entry(x, y, (int) (font.width(label) * 1.5f) + 24, 18, label, r, false);
        entries.add(e);
        addWidget(e);
    }

    @Override
    public void tick() {
        ticks++;
        eyesO = eyes;
        nearO = near;
        // the eyes open when nobody moves, and come nearer while nobody does
        boolean waiting = still > 60;
        eyes = Mth.approach(eyes, waiting ? 1f : 0f, waiting ? 0.04f : 0.25f);
        near = waiting ? Math.min(1f, near + 0.0025f) : Math.max(0f, near - 0.05f);
        still++;
        MusicClient.menu(true);
    }

    @Override
    public void mouseMoved(double x, double y) {
        if (Math.abs(x - lmx) + Math.abs(y - lmy) > 2) still = 0;
        lmx = x;
        lmy = y;
        super.mouseMoved(x, y);
    }

    @Override
    public boolean keyPressed(int k, int s, int m) { still = 0; return super.keyPressed(k, s, m); }

    @Override
    public void removed() {
        MusicClient.menu(false);
        super.removed();
    }

    static int col(float r, float g, float b) { return 0xFF000000 | ((int) (Mth.clamp(r, 0, 1) * 255) << 16) | ((int) (Mth.clamp(g, 0, 1) * 255) << 8) | (int) (Mth.clamp(b, 0, 1) * 255); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        float t = ticks + pt;
        int w = width, h = height;
        int horizon = (int) (h * 0.66f);
        RenderSystem.enableBlend();
        g.fillGradient(0, 0, w, horizon, 0xFF02020A, 0xFF101634);
        // too many stars, some of them blinking out and back
        for (float[] s : stars) {
            int sx = (int) (s[0] * w), sy = (int) (s[1] * horizon * 0.95f);
            float tw = 0.5f + 0.5f * Mth.sin(t * 0.05f * s[3] + s[2]);
            int a = (int) (tw * 220 * s[3]);
            g.fill(sx, sy, sx + 1, sy + 1, (a << 24) | 0xE8ECFF);
            if (s[3] > 0.93f) g.fill(sx - 1, sy, sx + 2, sy + 1, ((a / 3) << 24) | 0xE8ECFF);
        }
        // the moon, eaten away from one side
        int mr = Math.max(14, h / 14), mxx = (int) (w * 0.74f), myy = (int) (h * 0.17f);
        for (int dy = -mr; dy <= mr; dy++)
            for (int dx = -mr; dx <= mr; dx++) {
                if (dx * dx + dy * dy > mr * mr) continue;
                float ox = dx + mr * 0.55f;
                if (ox * ox + dy * dy < mr * mr * 0.9f) continue;
                float sh = 0.75f + 0.25f * (float) Math.sin(dx * 0.7 + dy * 0.4);
                g.fill(mxx + dx, myy + dy, mxx + dx + 1, myy + dy + 1, col(0.86f * sh, 0.86f * sh, 0.92f * sh));
            }
        // the black pillar, up out of the world and off the top of the sky
        int px = (int) (w * 0.88f), pw = Math.max(6, w / 70);
        g.fill(px - pw / 2, 0, px + pw / 2, horizon + 2, 0xFF000002);
        g.fill(px - pw / 2 - 1, 0, px - pw / 2, horizon + 2, 0x40303050);
        // far hills, then near ground
        for (int x = 0; x < w; x += 2) {
            int hy = horizon - (int) (10 + Math.sin(x * 0.013) * 8 + Math.sin(x * 0.041 + 1) * 4);
            g.fill(x, hy, x + 2, h, 0xFF060812);
        }
        // the village: stripped houses, dark windows, one roof with a little cross of stone
        int vx = (int) (w * 0.62f), vy = horizon + 6;
        int[][] houses = {{-70, 26, 22}, {-36, 30, 26}, {4, 26, 20}, {36, 34, 30}, {78, 24, 18}};
        for (int[] hs : houses) {
            int x0 = vx + hs[0], hw = hs[1], hh = hs[2];
            g.fill(x0, vy - hh, x0 + hw, vy, 0xFF030308);
            g.fill(x0 - 3, vy - hh - 3, x0 + hw + 3, vy - hh, 0xFF030308);
            g.fill(x0 + hw / 2 - 2, vy - hh / 2 - 3, x0 + hw / 2 + 2, vy - hh / 2 + 2, 0xFF0A0C18);
        }
        g.fill(vx + 36 + 15, vy - 30 - 10, vx + 36 + 17, vy - 30, 0xFF030308);
        g.fill(vx + 36 + 12, vy - 30 - 7, vx + 36 + 20, vy - 30 - 5, 0xFF030308);
        // the writing on the wall, faint, red
        String scrawl = I18n.get("wall.nightdebt.count");
        float flick = 0.55f + 0.45f * (float) Math.abs(Math.sin(t * 0.013) * Math.sin(t * 0.071));
        g.pose().pushPose();
        g.pose().translate(vx - 36 + 15, vy - 18, 0);
        g.pose().scale(0.75f, 0.75f, 1f);
        g.drawCenteredString(font, scrawl, 0, 0, ((int) (flick * 170) << 24) | 0x8A1010);
        g.pose().popPose();
        // trees at the edge, black on black
        for (int i = 0; i < 40; i++) {
            int tx = (int) ((i * 0.618034f % 1f) * w);
            int th = 18 + (i * 37 % 26);
            int ty = horizon + 14 + (i * 13 % 12);
            for (int k = 0; k < th; k++) g.fill(tx - k / 3, ty - th + k, tx + k / 3 + 1, ty - th + k + 1, 0xFF020306);
        }
        // the eyes, when nobody is moving
        float e = Mth.lerp(pt, eyesO, eyes), nr = Mth.lerp(pt, nearO, near);
        if (e > 0.01f) {
            int ex = (int) (w * 0.72f + Math.sin(t * 0.004) * 3), ey = (int) (horizon + 20 + nr * h * 0.12f);
            int sz = 1 + (int) (nr * 4);
            int gap = 3 + (int) (nr * 6);
            for (int s = -1; s <= 1; s += 2) {
                int cx = ex + s * gap;
                int open = Math.max(1, (int) (sz * e));
                g.fill(cx - sz - 1, ey - open - 1, cx + sz + 1, ey + open + 1, ((int) (e * 200) << 24) | 0x6A0A0A);
                g.fill(cx - sz, ey - open, cx + sz, ey + open, ((int) (e * 255) << 24) | 0xE8E2D8);
                g.fill(cx - 1, ey - 1, cx + 1, ey + 1, ((int) (e * 255) << 24) | 0x050505);
            }
        }
        // a vignette
        g.fillGradient(0, 0, w, h / 4, 0xA0000000, 0x00000000);
        g.fillGradient(0, h - h / 3, w, h, 0x00000000, 0xD0000000);
        for (int i = 0; i < 24; i++) {
            int x0 = i * w / 48, x1 = (i + 1) * w / 48;
            g.fill(x0, 0, x1, h, ((int) (0x60 * (1 - i / 24f)) << 24));
        }
        // the title, written large, one letter now and then slipping
        String title = I18n.get("menu.nightdebt.title");
        int lx = Math.max(24, w / 14), ly = (int) (h * 0.14f);
        float sc = Math.min(5f, (w * 0.5f) / Math.max(1, font.width(title)));
        g.pose().pushPose();
        g.pose().translate(lx, ly, 0);
        g.pose().scale(sc, sc, 1f);
        int cx = 0;
        for (int i = 0; i < title.length(); i++) {
            String ch = String.valueOf(title.charAt(i));
            int jit = ((ticks / 3 + i * 7) % 97 == 0) ? 1 : 0;
            g.drawString(font, ch, cx + jit, -jit, 0xFFE8E6F2, false);
            cx += font.width(ch);
        }
        g.pose().popPose();
        g.drawString(font, I18n.get("menu.nightdebt.tagline"), lx + 2, ly + (int) (9 * sc) + 4, 0xFF8A90B8, true);
        for (Entry en : entries) en.render(g, mx, my, pt);
        int bx = app.getX(), by = app.getY();
        g.blit(APP, bx + app.getWidth() - 20, by + 1, 18, 18, 0, 0, 128, 128, 128, 128);
        if (app.isHoveredOrFocused()) g.fill(bx, by + 19, bx + app.getWidth() - 24, by + 20, 0xFF6A70B8);
        g.drawString(font, "Night Debt 1.0", 6, h - 12, 0x80606478, false);
        RenderSystem.disableBlend();
    }

    @Override public boolean isPauseScreen() { return false; }

    public static void check() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null && mc.screen.getClass() == TitleScreen.class && mc.getOverlay() == null) mc.setScreen(new TitleMenu());
    }

    public static Screen replace(Screen s) {
        return s != null && s.getClass() == TitleScreen.class ? new TitleMenu() : s;
    }
}
