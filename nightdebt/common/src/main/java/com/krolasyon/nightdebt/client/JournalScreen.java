package com.krolasyon.nightdebt.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.RandomSource;

import java.util.List;

/**
 * Reading: a journal of the Awake (ink on old paper), a tablet of the Sealers (cut into stone), or the journal with no
 * name - one page for every night you have slept, written in a hand that gets worse.
 */
public class JournalScreen extends Screen {
    private final String id;
    private final int debt;
    private int page, t;
    private final boolean tablet, nameless;

    public JournalScreen(String id, int debt) {
        super(Component.literal(""));
        this.id = id;
        this.debt = debt;
        this.tablet = id.startsWith("tablet");
        this.nameless = id.equals("nameless");
    }

    int pages() {
        if (nameless) return Math.max(1, debt);
        try { return Integer.parseInt(I18n.get("journal.nightdebt." + id + ".pages")); } catch (Exception e) { return 1; }
    }

    @Override public void tick() { t++; }

    @Override
    public boolean mouseClicked(double x, double y, int b) {
        if (b == 1 || page >= pages() - 1) onClose();
        else page++;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int sc, int mod) {
        if (key == 262 || key == 32) { if (page < pages() - 1) page++; return true; }
        if (key == 263) { if (page > 0) page--; return true; }
        return super.keyPressed(key, sc, mod);
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, 0xB0000000);
        int pw = Math.min(260, width - 40), ph = Math.min(200, height - 40);
        int x = (width - pw) / 2, y = (height - ph) / 2;
        int paper = tablet ? 0xFF4A4A52 : 0xFFD8CCAE, ink = tablet ? 0xFFD8D8E0 : 0xFF2A1E14;
        g.fill(x - 3, y - 3, x + pw + 3, y + ph + 3, tablet ? 0xFF1A1A20 : 0xFF5A4530);
        g.fill(x, y, x + pw, y + ph, paper);
        RandomSource r = RandomSource.create(id.hashCode() * 31L + page);
        // stains and grain
        for (int i = 0; i < 160; i++) {
            int sx = x + r.nextInt(pw), sy = y + r.nextInt(ph);
            int c = tablet ? 0x30000000 : 0x18402010;
            g.fill(sx, sy, sx + 1 + r.nextInt(3), sy + 1, c);
        }
        if (tablet) for (int i = 0; i < 6; i++) {
            int sx = x + r.nextInt(pw), sy = y + r.nextInt(ph), len = 10 + r.nextInt(40);
            for (int k = 0; k < len; k++) g.fill(sx + k, sy + (int) (Math.sin(k * 0.4 + i) * 2), sx + k + 1, sy + (int) (Math.sin(k * 0.4 + i) * 2) + 1, 0x50000000);
        }
        String title = nameless ? "" : I18n.get("journal.nightdebt." + id + ".title");
        int ty = y + 12;
        if (!title.isEmpty()) {
            g.drawCenteredString(font, title, width / 2, ty, tablet ? 0xFFB0B8E0 : 0xFF6A2A1A);
            ty += 18;
        }
        String body;
        if (nameless) {
            int n = page + 1;
            body = I18n.get("nameless.nightdebt.page", n) + " " + I18n.get("nameless.nightdebt.slept");
            if (debt >= 5 && page == pages() - 1) body += "\n\n" + I18n.get("nameless.nightdebt.last");
        } else body = I18n.get("journal.nightdebt." + id + "." + page);
        int y2 = ty;
        for (String para : body.split("\n")) {
            List<FormattedCharSequence> ls = font.split(Component.literal(para), pw - 28);
            for (FormattedCharSequence l : ls) {
                // the nameless hand shakes worse the more nights there are
                int jx = nameless ? (int) (Math.sin(t * 0.7 + y2) * Math.min(3, page * 0.4)) : 0;
                g.drawString(font, l, x + 14 + jx, y2, ink, false);
                y2 += 11;
            }
            y2 += 4;
        }
        if (nameless) {
            // scribbles under the words, more of them every night
            for (int i = 0; i < Math.min(14, page + 2); i++) {
                int sy = y2 + 6 + i * 8;
                if (sy > y + ph - 24) break;
                int len = 40 + r.nextInt(pw - 80);
                for (int k = 0; k < len; k += 2) g.fill(x + 14 + k, sy + (int) (Math.sin(k * (0.3 + page * 0.05)) * (1 + page * 0.3)), x + 16 + k, sy + 1 + (int) (Math.sin(k * (0.3 + page * 0.05)) * (1 + page * 0.3)), 0x90201810);
            }
        }
        String foot = I18n.get("hud.nightdebt.page", page + 1, pages());
        g.drawCenteredString(font, foot, width / 2, y + ph - 14, tablet ? 0xFF9098B0 : 0xFF7A6A50);
        g.drawCenteredString(font, I18n.get("hud.nightdebt.close"), width / 2, y + ph + 10, 0x80FFFFFF);
    }
}
