package com.krolasyon.nightdebt.client;

import com.krolasyon.nightdebt.story.Lines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * What sits over the game: the objective and its marker, the Night Debt and the Wakefulness bar, your own thoughts as
 * you think them, act titles, and the things done to your eyes - the shake, the scare, passing out, the tired blinks.
 */
public final class StoryHud {
    static String obj, objArg = "", sayKey;
    static int objT, sayT, sayLen, shakeT, scareT, passT, passLen, clock;
    static int actN = -1, actT = 999;
    static String titleKey, subKey, titleArg;
    static int titleT = 999;
    static boolean goalOn;
    static double gx, gy, gz;

    private StoryHud() {}

    public static void obj(String key, String arg) { obj = key; objArg = arg == null ? "" : arg; objT = 0; }

    static int dawnSecs, dawnAt = -1;

    public static void dawn(int secs) { dawnSecs = secs; dawnAt = secs > 0 ? clock : -1; }

    public static void say(String key) {
        if (!Lines.ALL.containsKey(key)) return;
        sayKey = key;
        sayT = 0;
        sayLen = Lines.ticks(key) + 30;
    }

    public static void shake(int t) { shakeT = Math.max(shakeT, t); }
    public static void scare(int t) { scareT = Math.max(scareT, t); shake(t + 6); }
    public static void passout(int t) { passT = t; passLen = t; }

    // ------------------------------------------------------------------ explanations, the debt going up, a name whispered
    static String cardKey;
    static int cardT = 999, debtFrom, debtTo, debtUpT = 999;
    static String whisperText;
    static int whisperT = 999;

    public static void card(String key) { cardKey = key; cardT = 0; }
    public static void debtUp(int from, int to) { debtFrom = from; debtTo = to; debtUpT = 0; }

    public static void whisper() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        whisperText = mc.player.getName().getString() + "...";
        whisperT = 0;
        var look = mc.player.getViewVector(1f);
        mc.level.playLocalSound(mc.player.getX() - look.x * 1.5, mc.player.getEyeY(), mc.player.getZ() - look.z * 1.5,
                com.krolasyon.nightdebt.registry.ModSounds.get("whisper"), net.minecraft.sounds.SoundSource.HOSTILE, 1.2f, 0.8f, false);
    }

    /** the screen goes to a colour and back */
    static int fadeRgb, fadeIn, fadeHold, fadeOut, fadeT = -1;
    public static void fade(int rgb, int in, int hold, int out) { fadeRgb = rgb; fadeIn = Math.max(1, in); fadeHold = hold; fadeOut = Math.max(1, out); fadeT = 0; }
    public static void act(int n) { if (n != actN) { actN = n; actT = 0; } }
    public static void title(String t, String s, String a) { titleKey = t; subKey = s; titleArg = a; titleT = 0; }
    public static void goal(boolean on, int x, int y, int z) { goalOn = on; gx = x + 0.5; gy = y; gz = z + 0.5; }

    public static void tick() {
        objT++;
        clock++;
        cardT++;
        debtUpT++;
        whisperT++;
        actT++;
        titleT++;
        if (sayKey != null) {
            String txt = I18n.get("line.nightdebt." + sayKey);
            int d = Lines.ticks(sayKey);
            murmur(Lines.ALL.get(sayKey).speaker(), txt, sayT == 0 ? 0 : typed(txt, d, sayT), typed(txt, d, sayT + 1));
            if (++sayT > sayLen) sayKey = null;
        }
        if (shakeT > 0) shakeT--;
        if (scareT > 0) scareT--;
        if (passT > 0) passT--;
        if (fadeT >= 0 && ++fadeT > fadeIn + fadeHold + fadeOut + 400) fadeT = -1;
    }

    /** camera shake offsets in degrees: {pitch, yaw, roll} */
    public static float[] shake(float pt) {
        if (shakeT <= 0) return null;
        float k = Math.min(1f, shakeT / 10f);
        long n = System.nanoTime();
        return new float[]{(float) Math.sin(n * 7.1e-8) * 2.2f * k, (float) Math.sin(n * 5.3e-8) * 1.6f * k, (float) Math.sin(n * 6.2e-8) * 2.5f * k};
    }

    public static void render(GuiGraphics g, float pt, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        boolean cut = false;
        // the eyes first: tiredness closes in from the edges, and now and then the lids come down
        if (!cut && ClientState.on) {
            float tired = Mth.clamp((ClientState.wake - 60f) / 40f, 0, 1);
            if (tired > 0) {
                int a = (int) (tired * 150 + 40 * tired * Math.sin(clock * 0.08));
                for (int i = 0; i < 14; i++) {
                    int edge = (int) (h * 0.025f * (14 - i));
                    int al = Math.max(0, a * (14 - i) / 14 / 3);
                    g.fill(0, 0, w, edge / 3, al << 24);
                    g.fill(0, h - edge / 3, w, h, al << 24);
                    g.fill(0, 0, edge / 2, h, al << 24);
                    g.fill(w - edge / 2, 0, w, h, al << 24);
                }
                float blink = NightClient.blink(pt);
                if (blink > 0) {
                    int lid = (int) (h * 0.5f * blink);
                    g.fill(0, 0, w, lid, 0xFF000000);
                    g.fill(0, h - lid, w, h, 0xFF000000);
                }
            }
            float inCrack = NightClient.crackDark(pt);
            if (inCrack > 0) g.fill(0, 0, w, h, argb(inCrack * 0.28f, 0x000004));
        }
        if (scareT > 0) {
            float k = scareT / 8f;
            g.fill(0, 0, w, h, argb(Math.min(0.92f, k) * (clock % 2 == 0 ? 1f : 0.7f), 0x000000));
            // its face, right there, for a moment
            if (scareT > 2) {
                int sz = (int) (Math.min(w, h) * (0.9f + 0.15f * (8 - Math.min(8, scareT)) / 8f));
                com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                g.blit(SCARE, (w - sz) / 2 + (clock % 3 - 1) * 3, (h - sz) / 2, sz, sz, 0, 0, 512, 512, 512, 512);
            }
            if (scareT > 4) g.fill(0, 0, w, h, argb(0.2f, 0x5A0000));
        }
        if (passT > 0) {
            float k = passT > passLen - 30 ? (passLen - passT) / 30f : passT < 20 ? passT / 20f : 1f;
            g.fill(0, 0, w, h, argb(k, 0x000000));
        }
        if (fadeT >= 0) {
            float ft = fadeT + pt;
            float k = ft < fadeIn ? ft / fadeIn : ft < fadeIn + fadeHold ? 1f : 1f - (ft - fadeIn - fadeHold) / fadeOut;
            // an ending's fade stays up until the ending's screen comes
            if (fadeOut <= 1 && ft >= fadeIn) k = 1f;
            if (k > 0) g.fill(0, 0, w, h, argb(Math.min(1f, k), fadeRgb));
        }
        if (cut || mc.options.hideGui) return;
        Font f = mc.font;
        drawCard(g, f, w, h);
        drawDebtUp(g, f, w, h);
        if (whisperT < 70 && whisperText != null) {
            float a = Math.min(1f, Math.min(whisperT / 6f, (70 - whisperT) / 15f));
            subtitle(g, f, w, h - 100, "voice", whisperText, a * 0.8f);
        }
        // the act title, when an act begins
        if (actT < 160 && actN >= 0) {
            float a = Math.min(1f, Math.min(actT / 25f, (160 - actT) / 30f));
            String head = actN == 0 ? "" : I18n.get("hud.nightdebt.act", actN).toUpperCase();
            String name = I18n.get("act.nightdebt." + actN);
            g.pose().pushPose();
            g.pose().translate(w / 2f, h * 0.3f, 0);
            g.pose().scale(2.6f, 2.6f, 1f);
            g.drawCenteredString(f, name, 0, 0, argb(a, 0xE6DED0));
            g.pose().popPose();
            if (!head.isEmpty()) g.drawCenteredString(f, head, w / 2, (int) (h * 0.3f) - 14, argb(a * 0.8f, 0x8A90B8));
            int lw = (int) (f.width(name) * 1.3f * a);
            g.fill(w / 2 - lw, (int) (h * 0.3f) + 28, w / 2 + lw, (int) (h * 0.3f) + 29, argb(a * 0.7f, 0x6A70A0));
        }
        // a big title (the nights in the Vault)
        if (titleT < 90 && titleKey != null) {
            float a = Math.min(1f, Math.min(titleT / 10f, (90 - titleT) / 20f));
            Object[] args = titleArg == null || titleArg.isEmpty() ? new Object[0] : (Object[]) titleArg.split("\\|");
            g.pose().pushPose();
            g.pose().translate(w / 2f, h * 0.36f, 0);
            g.pose().scale(3f, 3f, 1f);
            g.drawCenteredString(f, I18n.get(titleKey, args), 0, 0, argb(a, 0xE8E0F0));
            g.pose().popPose();
            if (subKey != null && !subKey.isEmpty()) g.drawCenteredString(f, I18n.get(subKey), w / 2, (int) (h * 0.36f) + 32, argb(a * 0.8f, 0xA8A0C0));
        }
        if (obj != null) {
            float a = Math.min(1f, objT / 20f);
            String head = I18n.get("hud.nightdebt.objective").toUpperCase();
            String txt = I18n.get("obj.nightdebt." + obj, (Object[]) objArg.split("\\|"));
            List<FormattedCharSequence> ls = f.split(Component.literal(txt), 200);
            int bh = 14 + ls.size() * 10;
            g.fill(6, 6, 214, 10 + bh, argb(0.5f * a, 0x02020A));
            g.fill(6, 6, 8, 10 + bh, argb(a, 0x5A60A0));
            g.drawString(f, head, 13, 10, argb(a, 0x8A90C8), false);
            int y = 22;
            for (FormattedCharSequence l : ls) { g.drawString(f, l, 13, y, argb(a, 0xE0DCE8), false); y += 10; }
            if (dawnAt >= 0) {
                int left = Math.max(0, dawnSecs - (clock - dawnAt) / 20);
                if (left > 0) {
                    String d = I18n.get("hud.nightdebt.dawn", String.format("%d:%02d", left / 60, left % 60));
                    g.fill(6, 12 + bh, 6 + f.width(d) + 14, 26 + bh, argb(0.5f * a, 0x02020A));
                    g.drawString(f, d, 13, 15 + bh, argb(a, 0xC8B080), false);
                }
            }
        }
        if (ClientState.on) gauges(g, f, w, h);
        if (goalOn) marker(g, f, w, h, pt);
        if (sayKey != null) {
            float a = Math.min(1f, Math.min(sayT / 8f, (sayLen - sayT) / 10f));
            String txt = I18n.get("line.nightdebt." + sayKey);
            subtitle(g, f, w, h - 70, Lines.ALL.get(sayKey).speaker(), txt, a, typed(txt, Lines.ticks(sayKey), sayT + pt));
        }
    }

    /** top right: the moon of the Night Debt with its count, and the eye of Wakefulness with its bar */
    static void gauges(GuiGraphics g, Font f, int w, int h) {
        int x = w - 118, y = 8;
        g.fill(x - 4, y - 3, w - 6, y + 33, 0x90020208);
        // the moon: a disc eaten away as the debt grows
        int cx = x + 7, cy = y + 7;
        float eaten = Math.min(1f, ClientState.debt / 10f);
        for (int dy = -6; dy <= 6; dy++)
            for (int dx = -6; dx <= 6; dx++) {
                if (dx * dx + dy * dy > 36) continue;
                double ox = dx + 12 - eaten * 10;
                boolean dark = ox * ox + dy * dy < 40;
                g.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, dark ? 0xFF14142A : 0xFFD8D8E8);
            }
        String debt = I18n.get("hud.nightdebt.debt");
        g.drawString(f, debt, x + 18, y + 3, 0xFFA0A8D0, false);
        String n = String.valueOf(ClientState.debt);
        int pulse = NightClient.debtPulse();
        g.drawString(f, n, w - 12 - f.width(n), y + 3, pulse > 0 ? 0xFFFF6060 : 0xFFE8E4F0, false);
        // the eye: it opens wider the longer you stay up
        int ey = y + 21;
        float wk = ClientState.wake / 100f;
        int open = 1 + (int) (wk * 3);
        g.fill(cx - 6, ey - open, cx + 7, ey + open + 1, 0xFFE8E2D8);
        g.fill(cx - 1, ey - 1, cx + 2, ey + 2, 0xFF601010);
        g.fill(cx - 6, ey - open, cx + 7, ey - open + 1, 0xFF8A2020);
        int bx = x + 18, bw = w - 12 - bx;
        g.fill(bx, ey - 2, bx + bw, ey + 3, 0xFF101018);
        int col = wk < 0.6f ? 0xFF7A82C0 : wk < 0.85f ? 0xFFC0A060 : 0xFFD04040;
        g.fill(bx, ey - 2, bx + (int) (bw * wk), ey + 3, col);
    }

    /** a small diamond at the edge of the screen pointing where to go, with the distance */
    static void marker(GuiGraphics g, Font f, int w, int h, float pt) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 eye = mc.player.getEyePosition(pt);
        double dx = gx - eye.x, dz = gz - eye.z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist < 4) return;
        float yaw = mc.player.getViewYRot(pt);
        double ang = Math.toDegrees(Math.atan2(-dx, dz)) - yaw;
        ang = Mth.wrapDegrees(ang);
        int cx = w / 2 + (int) Mth.clamp(ang / 60.0 * (w * 0.3), -w * 0.3, w * 0.3);
        int cy = 12;
        boolean ahead = Math.abs(ang) < 60;
        int col = ahead ? 0xFFC8CCF0 : 0xA08890B8;
        for (int i = 0; i < 5; i++) g.fill(cx - 4 + i, cy - i, cx + 5 - i, cy + i + 1, col);
        for (int i = 0; i < 5; i++) g.fill(cx - 4 + i, cy + i, cx + 5 - i, cy + i + 1, col);
        String d = (int) dist + "m";
        g.drawCenteredString(f, d, cx, cy + 8, ahead ? 0xFFD8DCF0 : 0x909098B0);
        if (!ahead) g.drawCenteredString(f, ang > 0 ? "›" : "‹", ang > 0 ? cx + 10 : cx - 10, cy - 4, col);
    }

    // ------------------------------------------------------------------ the line types itself out, with a murmur per syllable
    public static int typed(String txt, int dur, float since) {
        float rate = Math.max(1.3f, txt.length() / Math.max(1f, dur * 0.55f));
        return Math.min(txt.length(), (int) (since * rate));
    }

    public static void murmur(String speaker, String txt, int before, int now) {
        int voiced = 0;
        for (int i = Math.max(0, before); i < now && i < txt.length(); i++) if (Character.isLetterOrDigit(txt.charAt(i))) voiced++;
        if (voiced == 0) return;
        if (((before / 3) == (now / 3)) && before > 0) return;
        float pitch = switch (speaker) { case "ilmen" -> 0.72f; case "voice" -> 0.55f; case "awake" -> 1.2f; default -> 1.0f; };
        pitch *= 0.94f + (float) Math.random() * 0.12f;
        Minecraft mc = Minecraft.getInstance();
        mc.getSoundManager().play(SimpleSoundInstance.forUI(com.krolasyon.nightdebt.registry.ModSounds.get("talk_blip"), pitch, 0.32f));
    }

    static void subtitle(GuiGraphics g, Font font, int w, int y, String speaker, String txt, float a) { subtitle(g, font, w, y, speaker, txt, a, txt.length()); }

    static void subtitle(GuiGraphics g, Font font, int w, int y, String speaker, String txt, float a, int shown) {
        String name = I18n.get("speaker.nightdebt." + speaker);
        List<String> lines = new java.util.ArrayList<>();
        for (var ft : font.getSplitter().splitLines(Component.literal(txt), Math.min(360, w - 60), net.minecraft.network.chat.Style.EMPTY)) lines.add(ft.getString());
        int hh = lines.size() * 10 + 11;
        int mw = font.width(name);
        for (String l : lines) mw = Math.max(mw, font.width(l));
        g.fill((w - mw) / 2 - 8, y - 4, (w + mw) / 2 + 8, y + hh + 3, argb(0.55f * a, 0x000004));
        int col = switch (speaker) { case "ilmen" -> 0xB8B0E8; case "voice" -> 0xB02828; case "awake" -> 0xD89070; default -> 0xC8D0E0; };
        g.drawString(font, name, (w - font.width(name)) / 2, y, argb(a, col), false);
        y += 11;
        int pos = 0;
        for (String l : lines) {
            int at = txt.indexOf(l, pos);
            if (at < 0) at = pos;
            pos = at + l.length();
            String part = l.substring(0, Math.max(0, Math.min(l.length(), shown - at)));
            g.drawString(font, part, (w - font.width(l)) / 2, y, argb(a, 0xF0F0F4), false);
            y += 10;
        }
    }

    static final net.minecraft.resources.ResourceLocation SCARE = com.krolasyon.nightdebt.compat.Compat.rl("textures/gui/scare_face.png");

    /** the explanation card: centred, a title and up to three lines, for twelve seconds */
    static void drawCard(GuiGraphics g, Font f, int w, int h) {
        if (cardKey == null || cardT > 300) return;
        float a = Math.min(1f, Math.min(cardT / 12f, (300 - cardT) / 20f));
        String title = I18n.get("card.nightdebt." + cardKey + ".title");
        List<FormattedCharSequence> ls = new java.util.ArrayList<>();
        int bw = Math.min(w - 40, 330);
        for (int i = 1; i <= 3; i++) {
            String k = "card.nightdebt." + cardKey + "." + i;
            if (!I18n.exists(k) || I18n.get(k).isEmpty()) continue;
            ls.addAll(f.split(Component.literal(I18n.get(k)), bw - 24));
            ls.add(FormattedCharSequence.EMPTY);
        }
        int bh = 30 + ls.size() * 10;
        int x = (w - bw) / 2, y = (int) (h * 0.14f);
        g.fill(x, y, x + bw, y + bh, argb(0.82f * a, 0x04040C));
        g.fill(x, y, x + bw, y + 2, argb(a, 0x6A70B8));
        g.drawCenteredString(f, title, w / 2, y + 9, argb(a, 0xE8E6FF));
        int yy = y + 24;
        for (FormattedCharSequence l : ls) { g.drawCenteredString(f, l, w / 2, yy, argb(a, 0xD0D0E0)); yy += 10; }
    }

    /** the debt went up: by how much, and what it does */
    static void drawDebtUp(GuiGraphics g, Font f, int w, int h) {
        if (debtUpT > 200) return;
        float a = Math.min(1f, Math.min(debtUpT / 10f, (200 - debtUpT) / 25f));
        String head = I18n.get("hud.nightdebt.debtup", debtFrom, debtTo);
        String what = I18n.get("debtup.nightdebt." + Math.max(1, Math.min(5, debtTo)));
        int y = (int) (h * 0.5f);
        g.pose().pushPose();
        g.pose().translate(w / 2f, y, 0);
        g.pose().scale(2f, 2f, 1f);
        g.drawCenteredString(f, head, 0, 0, argb(a, 0xFF5050));
        g.pose().popPose();
        g.drawCenteredString(f, what, w / 2, y + 22, argb(a, 0xE0D8E8));
    }

    static int argb(float a, int rgb) { return ((int) (Math.max(0.02f, Math.min(1f, a)) * 255) << 24) | rgb; }
}
