package com.krolasyon.bloodsea2.client;

import com.krolasyon.bloodsea2.registry.ModSounds;
import com.krolasyon.bloodsea2.story.Lines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * What sits over the game: the objective and its marker, Anna's voice on the radio and your own thoughts as they come,
 * the cards that explain the rules, your Blood, and what is done to your eyes - red edges, the scare, the Watcher's
 * horn, being Marked, the fade at the end.
 */
public final class StoryHud {
    static String obj, objArg = "", sayKey;
    static int objT, sayT, sayLen, shakeT, scareT, clock;
    static String titleKey, subKey, titleArg;
    static int titleT = 999;
    static boolean goalOn;
    static int objBottom;
    static double gx, gy, gz;

    private StoryHud() {}

    public static void obj(String key, String arg) { obj = key == null || key.isEmpty() ? null : key; objArg = arg == null ? "" : arg; objT = 0; }

    public static void say(String key) {
        if (!Lines.ALL.containsKey(key)) return;
        sayKey = key;
        sayT = 0;
        sayLen = Lines.ticks(key) + 30;
    }

    public static void shake(int t) { shakeT = Math.max(shakeT, t); }
    public static void scare(int t) { scareT = Math.max(scareT, t); shake(t + 6); }

    // ------------------------------------------------------------------ cards, a name called, a toast, blood
    static String cardKey;
    static int cardT = 999;
    static String whisperText, whisperWho;
    static int whisperT = 999;
    static String toast;
    static int toastT = 999, bloodUpT = 999, bloodUpStage, heartT, tideT;

    public static void card(String key) { cardKey = key; cardT = 0; }

    public static void whisper() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        whisperWho = "voice";
        whisperText = mc.player.getName().getString() + "...";
        whisperT = 0;
        var look = mc.player.getViewVector(1f);
        mc.level.playLocalSound(mc.player.getX() - look.x * 1.5, mc.player.getEyeY(), mc.player.getZ() - look.z * 1.5,
                ModSounds.get("whisper"), SoundSource.HOSTILE, 1.0f, 0.8f, false);
    }

    /** one of the Drowned, calling in a friend's voice (or, alone, yours) */
    public static void call(String name) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        boolean alone = name == null || name.isEmpty();
        whisperWho = alone ? mc.player.getName().getString() : name;
        whisperText = I18n.get("line.bs2." + (alone ? "call.alone" : "call.friend"));
        whisperT = 0;
    }

    public static void toast(String s) { toast = s; toastT = 0; }
    public static void bloodUp(int stage) { bloodUpStage = stage; bloodUpT = 0; }
    public static void heart(float d) { heartT = 20; if (d < 12) shake(4); }
    public static void tide() { tideT = 60; whisperWho = "voice"; whisperText = "..."; whisperT = 0; }

    /** the screen goes to a colour and back */
    static int fadeRgb, fadeIn, fadeHold, fadeOut, fadeT = -1;
    public static void fade(int rgb, int in, int hold, int out) { fadeRgb = rgb; fadeIn = Math.max(1, in); fadeHold = hold; fadeOut = Math.max(1, out); fadeT = 0; }
    public static void title(String t, String s, String a) { titleKey = t; subKey = s; titleArg = a; titleT = 0; }
    public static void goal(boolean on, int x, int y, int z) { goalOn = on; gx = x + 0.5; gy = y; gz = z + 0.5; }

    public static void tick() {
        objT++;
        clock++;
        cardT++;
        whisperT++;
        titleT++;
        toastT++;
        bloodUpT++;
        if (heartT > 0) heartT--;
        if (tideT > 0) tideT--;
        if (ClientState.eyeWarn > 0) ClientState.eyeWarn--;
        if (ClientState.flare > 0) ClientState.flare--;
        if (ClientState.radio > 0) ClientState.radio--;
        Beams.tick();
        if (sayKey != null) {
            String txt = I18n.get("line.bs2." + sayKey);
            int d = Lines.ticks(sayKey);
            murmur(Lines.ALL.get(sayKey).speaker(), txt, sayT == 0 ? 0 : typed(txt, d, sayT), typed(txt, d, sayT + 1));
            if (++sayT > sayLen) sayKey = null;
        }
        if (shakeT > 0) shakeT--;
        if (scareT > 0) scareT--;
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
        boolean sea = mc.level != null && mc.level.dimension() == com.krolasyon.bloodsea2.game.SeaEvents.SEA;
        // under blood rain the light itself goes red and low
        float rain = OmenClient.rain();
        if (rain > 0) g.fill(0, 0, w, h, argb(rain * 0.22f, 0x2A0003));
        // the Blood, at the edges of your sight
        int st = ClientState.on && sea ? ClientState.bloodStage() : 0;
        float pulse = heartT > 0 ? heartT / 20f : 0f;
        if (st > 0 || ClientState.marked || pulse > 0) {
            float k = st * 0.12f + (ClientState.marked ? 0.25f + 0.12f * (float) Math.sin(clock * 0.3) : 0) + pulse * 0.2f;
            vignette(g, w, h, Math.min(0.85f, k), 0x7A0000);
        }
        if (tideT > 0) vignette(g, w, h, tideT / 60f * 0.6f, 0x200000);
        if (scareT > 0) {
            float k = scareT / 8f;
            g.fill(0, 0, w, h, argb(Math.min(0.92f, k) * (clock % 2 == 0 ? 1f : 0.7f), 0x000000));
            if (scareT > 2) {
                int sz = (int) (Math.min(w, h) * (0.9f + 0.15f * (8 - Math.min(8, scareT)) / 8f));
                com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                g.blit(SCARE, (w - sz) / 2 + (clock % 3 - 1) * 3, (h - sz) / 2, sz, sz, 0, 0, 512, 512, 512, 512);
            }
            if (scareT > 4) g.fill(0, 0, w, h, argb(0.2f, 0x5A0000));
        }
        if (fadeT >= 0) {
            float ft = fadeT + pt;
            float k = ft < fadeIn ? ft / fadeIn : ft < fadeIn + fadeHold ? 1f : 1f - (ft - fadeIn - fadeHold) / fadeOut;
            if (fadeOut <= 1 && ft >= fadeIn) k = 1f;
            if (k > 0) g.fill(0, 0, w, h, argb(Math.min(1f, k), fadeRgb));
        }
        if (mc.options.hideGui) return;
        Font f = mc.font;
        // the Watcher's horn, and the eye open
        if (ClientState.eyeWarn > 0 && sea) {
            float a = (clock / 4) % 2 == 0 ? 1f : 0.55f;
            big(g, f, w, (int) (h * 0.28f), I18n.get("hud.bs2.eyewarn"), 2f, argb(a, 0xFF3020));
        } else if (WatcherClient.openness(pt) > 0.5f && sea) {
            g.drawCenteredString(f, I18n.get("hud.bs2.eyeopen"), w / 2, (int) (h * 0.2f), argb(0.6f + 0.4f * (float) Math.sin(clock * 0.2), 0xFFD0A0));
        }
        if (ClientState.marked) g.drawCenteredString(f, I18n.get("hud.bs2.marked"), w / 2, h - 92, argb(0.7f + 0.3f * (float) Math.sin(clock * 0.3), 0xFF2020));
        drawCard(g, f, w, h);
        if (whisperT < 80 && whisperText != null) {
            float a = Math.min(1f, Math.min(whisperT / 6f, (80 - whisperT) / 15f));
            subtitle(g, f, w, h - 100, whisperWho, whisperText, a * 0.85f, whisperText.length());
        }
        // the radio, on
        if (ClientState.radio > 0) {
            float a = Math.min(1f, ClientState.radio / 10f);
            String r = "◉ " + I18n.get("hud.bs2.radio");
            int x = w / 2 - f.width(r) / 2;
            g.fill(x - 4, h - 136, x + f.width(r) + 4, h - 124, argb(0.5f * a, 0x100804));
            g.drawString(f, r, x, h - 134, argb(a * ((clock / 6) % 2 == 0 ? 1f : 0.6f), 0xD8B070), false);
        }
        if (titleT < 110 && titleKey != null) {
            float a = Math.min(1f, Math.min(titleT / 10f, (110 - titleT) / 20f));
            Object[] args = titleArg == null || titleArg.isEmpty() ? new Object[0] : (Object[]) titleArg.split("\\|");
            String t = I18n.get(titleKey, args);
            if (!t.isEmpty()) {
                big(g, f, w, (int) (h * 0.32f), t, 3f, argb(a, 0xF0E0D0));
                if (subKey != null && !subKey.isEmpty()) g.drawCenteredString(f, I18n.get(subKey), w / 2, (int) (h * 0.32f) + 32, argb(a * 0.85f, 0xC09080));
            }
        }
        if (bloodUpT < 160) {
            float a = Math.min(1f, Math.min(bloodUpT / 10f, (160 - bloodUpT) / 25f));
            big(g, f, w, (int) (h * 0.5f), I18n.get("hud.bs2.blood").toUpperCase() + "  " + (bloodUpStage * 25), 2f, argb(a, 0xFF4040));
        }
        if (toastT < 100 && toast != null) {
            float a = Math.min(1f, Math.min(toastT / 6f, (100 - toastT) / 20f));
            g.fill(w - f.width(toast) - 16, 40, w - 6, 54, argb(0.55f * a, 0x0A0402));
            g.drawString(f, toast, w - f.width(toast) - 11, 43, argb(a, 0xF0D080), false);
        }
        if (obj != null && sea) {
            float a = Math.min(1f, objT / 20f);
            String head = I18n.get("hud.bs2.objective").toUpperCase();
            Object[] oa = objArg.split("\\|");
            for (int i = 0; i < oa.length; i++) if (((String) oa[i]).startsWith("isle.")) oa[i] = I18n.get((String) oa[i]);
            String txt = I18n.get("obj.bs2." + obj, oa);
            List<FormattedCharSequence> ls = new java.util.ArrayList<>();
            for (String part : txt.split("\n")) ls.addAll(f.split(Component.literal(part), 220));
            String hint = islandHint(mc);
            if (hint != null) ls.addAll(f.split(Component.literal("§7" + hint), 220));
            int bh = 14 + ls.size() * 10;
            g.fill(6, 6, 234, 10 + bh, argb(0.5f * a, 0x0A0202));
            g.fill(6, 6, 8, 10 + bh, argb(a, 0xA02020));
            g.drawString(f, head, 13, 10, argb(a, 0xC86060), false);
            int y = 22;
            for (FormattedCharSequence l : ls) { g.drawString(f, l, 13, y, argb(a, 0xEEE0DC), false); y += 10; }
            objBottom = 10 + bh;
        } else objBottom = 0;
        if (ClientState.on && sea) bloodBar(g, f, w, h);
        if (ClientState.flare > 0) g.drawString(f, "✦ " + I18n.get("hud.bs2.flare") + " " + (ClientState.flare / 20 + 1), w / 2 + 96, h - 20, 0xFFFFB060, false);
        // no marker: the objective and the island's own hint say where to look
        if (sayKey != null) {
            float a = Math.min(1f, Math.min(sayT / 8f, (sayLen - sayT) / 10f));
            String txt = I18n.get("line.bs2." + sayKey);
            subtitle(g, f, w, h - 70, Lines.ALL.get(sayKey).speaker(), txt, a, typed(txt, Lines.ticks(sayKey), sayT + pt));
        }
    }

    /** on an island whose lamp is still dark: where its oil is */
    static String islandHint(Minecraft mc) {
        if (mc.player == null || obj == null || !(obj.equals("oil") || obj.equals("lights") || obj.equals("lamp"))) return null;
        var r = com.krolasyon.bloodsea2.world.Regions.at(mc.player.getX(), mc.player.getZ());
        var isles = com.krolasyon.bloodsea2.world.Regions.ISLES;
        for (int i = 0; i < isles.length; i++)
            if (isles[i].region() == r && (ClientState.beams & (1 << i)) == 0)
                return I18n.get("obj.bs2.hint." + com.krolasyon.bloodsea2.world.Regions.key(r));
        return null;
    }

    static void big(GuiGraphics g, Font f, int w, int y, String s, float scale, int col) {
        g.pose().pushPose();
        g.pose().translate(w / 2f, y, 0);
        g.pose().scale(scale, scale, 1f);
        g.drawCenteredString(f, s, 0, 0, col);
        g.pose().popPose();
    }

    static void vignette(GuiGraphics g, int w, int h, float k, int rgb) {
        int a = (int) (k * 200);
        for (int i = 0; i < 12; i++) {
            int edge = (int) (Math.min(w, h) * 0.03f * (12 - i));
            int al = Math.max(0, a * (12 - i) / 12 / 4);
            int c = (al << 24) | rgb;
            g.fill(0, 0, w, edge / 3, c);
            g.fill(0, h - edge / 3, w, h, c);
            g.fill(0, 0, edge / 2, h, c);
            g.fill(w - edge / 2, 0, w, h, c);
        }
    }

    /** bottom left, by the hotbar: a vial of blood, filling */
    static void bloodBar(GuiGraphics g, Font f, int w, int h) {
        int x = w / 2 - 91 - 70, y = h - 22;
        float v = Mth.clamp(ClientState.blood / 100f, 0, 1);
        g.fill(x - 2, y - 2, x + 62, y + 18, 0x90080202);
        g.drawString(f, I18n.get("hud.bs2.blood"), x + 2, y, 0xFFD06060, false);
        String n = String.valueOf((int) ClientState.blood);
        g.drawString(f, n, x + 58 - f.width(n), y, heartT > 0 ? 0xFFFF6060 : 0xFFF0E0E0, false);
        g.fill(x + 2, y + 11, x + 58, y + 15, 0xFF180404);
        int fill = (int) (56 * v);
        int col = v < 0.25f ? 0xFF8A2A2A : v < 0.5f ? 0xFFA82020 : v < 0.75f ? 0xFFC81818 : 0xFFFF1010;
        g.fill(x + 2, y + 11, x + 2 + fill, y + 15, col);
        for (int k = 1; k < 4; k++) g.fill(x + 2 + k * 14, y + 10, x + 3 + k * 14, y + 16, 0xFF000000);
    }

    /** a small diamond at the top pointing where to go, with the distance */
    static void marker(GuiGraphics g, Font f, int w, int h, float pt) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 eye = mc.player.getEyePosition(pt);
        double dx = gx - eye.x, dz = gz - eye.z;
        double dist = Math.sqrt(dx * dx + dz * dz + (gy - eye.y) * (gy - eye.y));
        if (dist < 3) return;
        float yaw = mc.player.getViewYRot(pt);
        double ang = Mth.wrapDegrees(Math.toDegrees(Math.atan2(-dx, dz)) - yaw);
        int cx = w / 2 + (int) Mth.clamp(ang / 60.0 * (w * 0.3), -w * 0.3, w * 0.3);
        int cy = cx - 10 < 236 && objBottom > 0 ? objBottom + 10 : 12;
        boolean ahead = Math.abs(ang) < 60;
        int col = ahead ? 0xFFF0C070 : 0xA0C09060;
        for (int i = 0; i < 5; i++) g.fill(cx - 4 + i, cy - i, cx + 5 - i, cy + i + 1, col);
        for (int i = 0; i < 5; i++) g.fill(cx - 4 + i, cy + i, cx + 5 - i, cy + i + 1, col);
        String d = (int) dist + "m" + (gy - eye.y > 6 ? " ↑" : gy - eye.y < -6 ? " ↓" : "");
        g.drawCenteredString(f, d, cx, cy + 8, ahead ? 0xFFF0E0C0 : 0x90C0A080);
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
        float pitch = switch (speaker) { case "anna" -> 1.4f; case "elias" -> 0.85f; case "voice" -> 0.55f; default -> 1.0f; };
        pitch *= 0.94f + (float) Math.random() * 0.12f;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.get("talk_blip"), pitch, speaker.equals("anna") ? 0.25f : 0.32f));
    }

    static void subtitle(GuiGraphics g, Font font, int w, int y, String speaker, String txt, float a, int shown) {
        String key = "speaker.bs2." + speaker;
        String name = I18n.exists(key) ? I18n.get(key) : speaker;
        List<String> lines = new java.util.ArrayList<>();
        for (var ft : font.getSplitter().splitLines(Component.literal(txt), Math.min(360, w - 60), net.minecraft.network.chat.Style.EMPTY)) lines.add(ft.getString());
        int hh = lines.size() * 10 + 11;
        int mw = font.width(name);
        for (String l : lines) mw = Math.max(mw, font.width(l));
        g.fill((w - mw) / 2 - 8, y - 4, (w + mw) / 2 + 8, y + hh + 3, argb(0.55f * a, 0x040000));
        int col = switch (speaker) { case "anna" -> 0xE0B868; case "elias" -> 0xB8C8D8; case "voice" -> 0xB02828; case "you" -> 0xE8D0C0; default -> 0x80B0E0; };
        g.drawString(font, name, (w - font.width(name)) / 2, y, argb(a, col), false);
        y += 11;
        int pos = 0;
        for (String l : lines) {
            int at = txt.indexOf(l, pos);
            if (at < 0) at = pos;
            pos = at + l.length();
            String part = l.substring(0, Math.max(0, Math.min(l.length(), shown - at)));
            g.drawString(font, part, (w - font.width(l)) / 2, y, argb(a, 0xF4F0F0), false);
            y += 10;
        }
    }

    static final net.minecraft.resources.ResourceLocation SCARE = com.krolasyon.bloodsea2.compat.Compat.rl("textures/gui/scare_face.png");

    /** the explanation card: centred, a title and up to three lines, for fifteen seconds */
    static void drawCard(GuiGraphics g, Font f, int w, int h) {
        if (cardKey == null || cardT > 320) return;
        float a = Math.min(1f, Math.min(cardT / 12f, (320 - cardT) / 20f));
        String title = I18n.get("card.bs2." + cardKey + ".title");
        List<FormattedCharSequence> ls = new java.util.ArrayList<>();
        int bw = Math.min(w - 40, 340);
        for (int i = 1; i <= 3; i++) {
            String k = "card.bs2." + cardKey + "." + i;
            if (!I18n.exists(k) || I18n.get(k).isEmpty()) continue;
            ls.addAll(f.split(Component.literal(I18n.get(k)), bw - 24));
            ls.add(FormattedCharSequence.EMPTY);
        }
        int bh = 30 + ls.size() * 10;
        int x = (w - bw) / 2, y = (int) (h * 0.14f);
        g.fill(x, y, x + bw, y + bh, argb(0.84f * a, 0x0C0404));
        g.fill(x, y, x + bw, y + 2, argb(a, 0xB02020));
        g.drawCenteredString(f, title, w / 2, y + 9, argb(a, 0xFFE0D8));
        int yy = y + 24;
        for (FormattedCharSequence l : ls) { g.drawCenteredString(f, l, w / 2, yy, argb(a, 0xE0D0D0)); yy += 10; }
    }

    static int argb(float a, int rgb) { return ((int) (Math.max(0.02f, Math.min(1f, a)) * 255) << 24) | rgb; }
}
