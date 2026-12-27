package com.krolasyon.golazo.client;

import com.krolasyon.golazo.net.Net;
import com.krolasyon.golazo.sim.Match;
import com.krolasyon.golazo.sim.Pitch;
import com.krolasyon.golazo.sim.Team;
import com.krolasyon.golazo.world.Snapshot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/** The graphics of the broadcast: score, radar, names, banners, statistics. */
final class Hud {
    private static String big = "", small = ""; private static int bigT, bigCol, holdFor;

    private Hud() {}

    static String name(Team t) { return I18n.get("golazo.team." + t.id()); }
    static String code(Team t) { return I18n.get("golazo.code." + t.id()); }

    static String clock(PitchView v) {
        int s = v.clock();
        // the clock runs on between the messages of the server
        return String.format("%02d:%02d", s / 60, s % 60);
    }

    static void tick() { if (bigT > 0) bigT--; if (trickT > 0) trickT--; }
    private static void banner(String b, String s, int col, int t) { big = b; small = s; bigCol = col; bigT = holdFor = t; }

    static void event(PitchView v, Net.Event e) {
        Match.Ev t = Match.Ev.values()[e.type()];
        String who = e.player() >= 0 ? v.team(e.player() / 11).names[e.player() % 11] : "", team = e.side() >= 0 ? name(v.team(e.side())) : "";
        int col = e.side() >= 0 ? v.team(e.side()).main | 0xFF000000 : 0xFF1E8A4A;
        switch (t) {
            case GOAL -> banner(I18n.get("golazo.goal"), who + "  " + (int) (e.value() + 1) + "'" + (e.player() / 11 != e.side() ? " (" + I18n.get("golazo.own_goal") + ")" : "") + "   " + team, col, 100);
            case YELLOW -> banner(I18n.get("golazo.yellow"), who + " - " + team, 0xFFE8C81A, 50);
            case RED -> banner(I18n.get("golazo.red"), who + " - " + team, 0xFFD01818, 70);
            case PENALTY -> banner(I18n.get("golazo.penalty"), team, col, 60);
            case OFFSIDE -> banner(I18n.get("golazo.offside"), who + " - " + team, col, 40);
            case FOUL -> banner(I18n.get("golazo.foul"), who + " - " + team, col, 34);
            case CORNER -> banner(I18n.get("golazo.corner"), team, col, 34);
            case HALFTIME -> banner(I18n.get("golazo.halftime"), v.goals[0] + " - " + v.goals[1], 0xFF1E8A4A, 60);
            case KICKOFF -> { if (v.clock() == 0) banner(name(v.home) + "  -  " + name(v.away), I18n.get("golazo.kickoff"), 0xFF1E8A4A, 40); }
            default -> { }
        }
    }

    static void draw(GuiGraphics g, float pt, int w, int h) {
        PitchView v = Director.v;
        if (v == null || !Director.active()) return;
        Font f = Minecraft.getInstance().font;
        score(g, f, v);
        if (v.replaying) {
            int a = (int) (Math.sin(System.currentTimeMillis() / 200.0) * 60 + 190);
            box(g, w - 74, 10, 64, 16, 0xC0101418); g.fill(w - 69, 15, w - 63, 21, a << 24 | 0xE02020); g.drawString(f, I18n.get("golazo.replay"), w - 58, 14, -1, false);
            g.fill(0, 0, w, 5, 0xB0000000); g.fill(0, h - 5, w, h, 0xB0000000);
            return;
        }
        if (v.phase == Match.Phase.HALFTIME && v.phaseAge > 30 || v.phase == Match.Phase.FULLTIME && v.phaseAge > 70) { stats(g, f, v, w, h); return; }
        if (!v.afterGoal()) { radar(g, v, pt, w, h); me(g, f, v, w, h); styles(g, f, v, w, h); }
        if (bigT > 0) {
            float in = Math.min(1, Math.min((holdFor - bigT + pt) / 5f, (bigT - pt) / 5f)); in = Math.max(0, in);
            float sc = big.length() < 6 ? 2.6f : 1.7f;
            int tw = Math.max((int) (f.width(big) * sc), f.width(small)) + 44, y = h - 78 - (v.phase == Match.Phase.GOAL || v.phase == Match.Phase.HALFTIME || v.phase == Match.Phase.FULLTIME || v.clock() == 0 ? -20 : 62), half = (int) (tw / 2 * in);
            if (half > 4) {
                g.enableScissor(w / 2 - half, y, w / 2 + half, y + 50);
                g.fillGradient(w / 2 - tw / 2, y, w / 2 + tw / 2, y + 30, bigCol, mul(bigCol, .72f)); g.fill(w / 2 - tw / 2, y + 30, w / 2 + tw / 2, y + 46, 0xE8F4F6F8);
                g.pose().pushPose(); g.pose().translate(w / 2f, y + 15 - 4 * sc, 0); g.pose().scale(sc, sc, 1); g.drawString(f, big, -f.width(big) / 2, 0, bright(bigCol) ? 0xFF101418 : -1, false); g.pose().popPose();
                g.drawString(f, small, w / 2 - f.width(small) / 2, y + 34, 0xFF14202A, false);
                g.disableScissor();
            }
        }
        boolean mine = v.me < 22 && v.state.getInt("taker") == v.me && v.phase != Match.Phase.PLAY && v.phase != Match.Phase.KICKOFF && v.phaseAge > 40;
        if (mine) { String s = I18n.get("golazo.your_kick"); int sw = f.width(s); box(g, w / 2 - sw / 2 - 6, h - 112, sw + 12, 15, 0xB0101418); g.drawString(f, s, w / 2 - sw / 2, h - 108, 0xFFFFE04A, false); }
        if (v.clock() < 240 && v.phase == Match.Phase.PLAY && v.state.getInt("half") == 1) help(g, f, h);
    }

    private static String key(net.minecraft.client.KeyMapping k) { return k.getTranslatedKeyMessage().getString(); }

    private static void help(GuiGraphics g, Font f, int h) {
        boolean pad = Pad.on() && Pad.inUse;
        String c = pad ? Pad.secondName() : key(Keys.FINESSE) + "+" + key(Keys.SKILL), s = key(Keys.SKILL);
        net.minecraft.client.KeyMapping[] m = Keys.KICKS; String[] w = {"pass", "shoot", "lob", "through"}, l = new String[10];
        l[0] = pad ? I18n.get("golazo.help.padmove", Pad.sprintName()) : I18n.get("golazo.help.move", key(Keys.SPRINT));
        for (int i = 0; i < 4; i++) l[i + 1] = (pad ? Pad.kickName(i) : key(m[i])) + ": " + I18n.get("golazo.help." + w[i]);
        l[5] = (pad ? Pad.switchName() : key(Keys.SWITCH)) + ": " + I18n.get("golazo.help.switch");
        l[6] = (pad ? Pad.finesseName() : key(Keys.FINESSE)) + ": " + I18n.get("key.golazo.finesse");
        l[7] = I18n.get(pad ? "golazo.help.padstyle" : "golazo.help.style"); l[8] = I18n.get(pad ? "golazo.help.padtrick" : "golazo.help.trick1", s); l[9] = I18n.get(pad ? "golazo.help.padtrick2" : "golazo.help.trick2", c);
        g.pose().pushPose(); g.pose().translate(6, 34, 0); g.pose().scale(.75f, .75f, 1);
        int y = 0;
        for (String q : l) for (String p : q.split("\n")) { g.fill(0, y - 2, 6 + f.width(p), y + 9, 0x70101418); g.drawString(f, p, 3, y, 0xFFE8EEF2, false); y += 12; }
        g.pose().popPose();
    }

    /** the ways to strike the ball, the chosen one lit; and what the player is doing with it */
    private static void styles(GuiGraphics g, Font f, PitchView v, int w, int h) {
        if (v.me < 0 || v.me >= 22 || v.live.b == null) return;
        int bw = 84, x = w - bw - 10, y = h - 8 - Director.STYLES * 11;
        for (int i = 0; i < Director.STYLES; i++, y += 11) {
            boolean on = i == Director.style;
            g.fill(x, y, x + bw, y + 10, on ? 0xF0FFE04A : 0x90101822); g.fill(x, y, x + 10, y + 10, on ? 0xFF101822 : 0xA0303A44);
            g.drawString(f, "" + (i + 1), x + 3, y + 1, on ? 0xFFFFE04A : 0xFFB8C2CA, false); g.drawString(f, I18n.get("golazo.style." + i), x + 14, y + 1, on ? 0xFF101822 : 0xFFD8E0E6, false);
        }
        com.krolasyon.golazo.sim.Act a = com.krolasyon.golazo.sim.Act.ALL[v.live.b.act[v.me]];
        if (a.skill() || a == com.krolasyon.golazo.sim.Act.BICYCLE || a == com.krolasyon.golazo.sim.Act.DIVING || a == com.krolasyon.golazo.sim.Act.VOLLEY || a == com.krolasyon.golazo.sim.Act.BACKHEEL) { trick = "golazo.act." + a.name().toLowerCase(java.util.Locale.ROOT); trickT = 24; }
        if (trickT > 0) { String s = I18n.get(trick); int sw = f.width(s); box(g, 10, h - 62, sw + 12, 13, 0xE0FFE04A); g.drawString(f, s, 16, h - 59, 0xFF101822, false); }
    }
    private static String trick = ""; private static int trickT;

    private static int mul(int c, float k) { return c & 0xFF000000 | (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k); }
    private static boolean bright(int c) { return (c >> 16 & 255) * .3 + (c >> 8 & 255) * .59 + (c & 255) * .11 > 165; }
    private static void box(GuiGraphics g, int x, int y, int w, int h, int c) { g.fill(x + 1, y, x + w - 1, y + h, c); g.fill(x, y + 1, x + 1, y + h - 1, c); g.fill(x + w - 1, y + 1, x + w, y + h - 1, c); }

    private static void score(GuiGraphics g, Font f, PitchView v) {
        int x = 10, y = 10;
        box(g, x, y, 146, 17, 0xE0101822);
        g.fill(x + 3, y + 3, x + 6, y + 14, v.home.main | 0xFF000000); g.fill(x + 99, y + 3, x + 102, y + 14, (v.awayKit.endsWith("_a") ? v.away.away : v.away.main) | 0xFF000000);
        g.drawString(f, code(v.home), x + 10, y + 5, -1, false); String a = code(v.away); g.drawString(f, a, x + 96 - f.width(a), y + 5, -1, false);
        String s = v.goals[0] + " - " + v.goals[1]; int sw = f.width(s);
        g.fill(x + 53 - sw / 2 - 4, y + 1, x + 53 + sw / 2 + 4, y + 16, 0xFFF2F4F6); g.drawString(f, s, x + 53 - sw / 2, y + 5, 0xFF101822, false);
        g.drawString(f, clock(v), x + 111, y + 5, 0xFFB8F0C8, false);
    }

    private static void radar(GuiGraphics g, PitchView v, float pt, int w, int h) {
        Playback p = v.live;
        int rw = 104, rh = 68, x = w / 2 - rw / 2, y = h - rh - 6;
        g.fill(x, y, x + rw, y + rh, 0x780A2A14); g.renderOutline(x, y, rw, rh, 0x90FFFFFF); g.fill(w / 2, y + 1, w / 2 + 1, y + rh - 1, 0x60FFFFFF);
        g.renderOutline(x, y + rh / 2 - 20, 17, 40, 0x60FFFFFF); g.renderOutline(x + rw - 17, y + rh / 2 - 20, 17, 40, 0x60FFFFFF);
        for (int i = 0; i < 22; i++) {
            if ((p.b.flags[i] & Snapshot.OFF) != 0) continue;
            float a = w / 2f + p.x(i, pt) * rw / 104f, b = y + rh / 2f + p.z(i, pt) * rh / 68f;
            int c = i < 11 ? v.home.main : v.awayKit.endsWith("_a") ? v.away.away : v.away.main;
            if (i < 11 && c == 0x111111) c = 0x444444;
            dot(g, a, b, i == v.me ? 2.6f : 2f, i == v.me ? 0xFFFFE03A : 0xFF101010); dot(g, a, b, 1.4f, c | 0xFF000000);
        }
        dot(g, w / 2f + p.bx(pt) * rw / 104f, y + rh / 2f + p.bz(pt) * rh / 68f, 1.7f, 0xFF000000); dot(g, w / 2f + p.bx(pt) * rw / 104f, y + rh / 2f + p.bz(pt) * rh / 68f, 1.1f, 0xFFFFFFFF);
    }

    private static void dot(GuiGraphics g, float x, float y, float r, int c) { g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(r, r, 1); g.fill(-1, -1, 1, 1, c); g.pose().popPose(); }

    private static void me(GuiGraphics g, Font f, PitchView v, int w, int h) {
        if (v.me < 0 || v.me >= 22) return;
        Team t = v.team(v.me / 11); int x = 10, y = h - 34;
        byte[] st = v.state.getByteArray("stam"), cd = v.state.getByteArray("cards");
        String n = Match.NUMS[v.me % 11] + "  " + t.names[v.me % 11];
        box(g, x, y, 122, 26, 0xD0101822); g.fill(x + 3, y + 3, x + 6, y + 23, t.main | 0xFF000000); g.drawString(f, n, x + 11, y + 4, -1, false);
        if (cd.length == 22 && cd[v.me] > 0) g.fill(x + 111, y + 4, x + 116, y + 11, 0xFFF0D020);
        g.fill(x + 11, y + 16, x + 115, y + 20, 0xFF303A44);
        float s = st.length == 22 ? st[v.me] / 100f : 1; g.fill(x + 11, y + 16, x + 11 + (int) (104 * s), y + 20, s > .5 ? 0xFF4CD964 : s > .2 ? 0xFFF0C030 : 0xFFE04030);
        float p = Director.power();
        if (p > 0) { g.fill(x, y - 10, x + 122, y - 3, 0xD0101822); for (int i = 0; i < (int) (118 * p); i += 2) { float q = i / 118f; g.fill(x + 2 + i, y - 9, x + 3 + i, y - 4, 0xFF000000 | (int) (Math.min(1, q * 2) * 235) << 16 | (int) (Math.min(1, 2.2f - q * 2) * 215) << 8 | 40); } }
    }

    static void stats(GuiGraphics g, Font f, PitchView v, int w, int h) {
        int bw = 230, x = w / 2 - bw / 2, y = Math.max(12, h / 2 - 104);
        g.fill(x, y, x + bw, y + 208, 0xE0101822); g.fill(x, y, x + 5, y + 34, v.home.main | 0xFF000000); g.fill(x + bw - 5, y, x + bw, y + 34, v.away.main | 0xFF000000);
        g.drawCenteredString(f, I18n.get(v.phase == Match.Phase.HALFTIME ? "golazo.halftime" : "golazo.fulltime"), w / 2, y + 5, 0xFFB8F0C8);
        g.drawString(f, name(v.home), x + 12, y + 18, -1, false); String a = name(v.away); g.drawString(f, a, x + bw - 12 - f.width(a), y + 18, -1, false);
        g.pose().pushPose(); g.pose().translate(w / 2f, y + 16, 0); g.pose().scale(1.6f, 1.6f, 1); String s = v.goals[0] + " - " + v.goals[1]; g.drawString(f, s, -f.width(s) / 2, 0, 0xFFFFE04A, false); g.pose().popPose();
        ListTag l = v.state.getList("scorers", Tag.TAG_STRING); int[] n = {0, 0};
        for (int i = 0; i < l.size(); i++) { String[] q = l.getString(i).split("\\|"); if (q.length < 3) continue; int sd = q[0].equals("0") ? 0 : 1; if (n[sd] >= 4) continue; String line = q[1] + " " + q[2] + "'"; g.drawString(f, line, sd == 0 ? x + 12 : x + bw - 12 - f.width(line), y + 38 + n[sd]++ * 10, 0xFFC8D2DA, false); }
        String[] k = {"poss", "shots", "on", "saves", "pass", "corners", "fouls", "offs", "yellow", "red"};
        int yy = y + 82;
        for (String q : k) {
            int[] r = v.state.getIntArray(q); if (r.length < 2) continue;
            float p0 = r[0], p1 = r[1]; String a0 = "" + r[0], a1 = "" + r[1];
            if (q.equals("poss")) { int t = Math.max(1, r[0] + r[1]), z = Math.round(r[0] * 100f / t); a0 = "%" + z; a1 = "%" + (100 - z); }
            if (q.equals("pass")) { int[] ok = v.state.getIntArray("ok"); a0 = r[0] + " (%" + ok[0] * 100 / Math.max(1, r[0]) + ")"; a1 = r[1] + " (%" + ok[1] * 100 / Math.max(1, r[1]) + ")"; }
            g.drawString(f, a0, x + 12, yy, -1, false); g.drawString(f, a1, x + bw - 12 - f.width(a1), yy, -1, false); g.drawCenteredString(f, I18n.get("golazo.stat." + q), w / 2, yy, 0xFFA8B4BE);
            float sum = Math.max(1, p0 + p1); int m = x + 12 + (int) ((bw - 24) * (p0 + p1 == 0 ? .5f : p0 / sum));
            g.fill(x + 12, yy + 9, m, yy + 10, v.home.main | 0xFF000000); g.fill(m, yy + 9, x + bw - 12, yy + 10, v.away.main | 0xFF000000);
            yy += 12;
        }
        if (v.phase == Match.Phase.FULLTIME) g.drawCenteredString(f, I18n.get("golazo.press_menu", Keys.MENU.getTranslatedKeyMessage().getString()), w / 2, Math.min(h - 12, y + 212), 0xFFFFE04A);
    }
}
