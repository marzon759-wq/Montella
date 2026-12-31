package com.krolasyon.tidebell.client;

import com.krolasyon.tidebell.Tidebell;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.*;

import java.util.List;

/** Everything drawn over the picture. */
public final class StoryHud {
    static float hp = 1, hpShown = 1, st = 1, stShown = 1, gun = 1, boss = -1, bossShown = 1; static int balm = 3, foes, wave, waves; static boolean armed, fight, go; static String goal = ""; static double gx, gy, gz;
    private static float fade, fadeO, fadeTo, fadeStep = .05f, bars, barsO, hurt, flash, shake; private static int goalT; static boolean loading;
    private static String line, who; private static int lineT; private static SoundInstance voice; private static String title; private static int titleT; static float skip;

    static void sound(String s, float pitch) { Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(Tidebell.id(s), SoundSource.PLAYERS, 1, pitch, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true)); }
    static void say(String id, String w, int len) { hush(); line = id; who = w; lineT = len; voice = new SimpleSoundInstance(Tidebell.id("voice." + id), SoundSource.VOICE, 1, 1, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true); Minecraft.getInstance().getSoundManager().play(voice); }
    static void hush() { if (voice != null) Minecraft.getInstance().getSoundManager().stop(voice); voice = null; line = null; }
    static boolean speaking(String rig) { return line != null && lineT > 8 && rig.equals(who); }
    static void fade(boolean out, int len) { fadeTo = out ? 1 : 0; fadeStep = 1f / Math.max(1, len); if (!out && fade < .5f) { fade = fadeO = 1; } }
    static void title(String k) { title = k; titleT = 0; }
    static void shake(float k) { shake = Math.max(shake, k); }
    static void hurt() { hurt = 1; } static void flash() { flash = 1; }
    static float shakeNow(float pt) { return shake; }
    static void goal(String g) { goal = g; goalT = 0; }
    static void cutStart() { loading = false; skip = 0; if (fadeTo == 1 || fade > 0) { fadeTo = 0; fadeStep = .08f; } }
    static void cutEnd() { hush(); title = null; if (fadeTo == 1 || fade > .1f) fade(false, 14); }
    static void reset() { hush(); loading = false; fade = fadeO = fadeTo = 0; goal = ""; boss = -1; fight = go = armed = false; title = null; }

    static void tick() {
        if (loading) { fade = fadeO = fadeTo = 1; }
        fadeO = fade; fade = Mth.approach(fade, fadeTo, fadeStep); barsO = bars; bars = Mth.approach(bars, CutPlayer.active() ? 1 : 0, .08f); hurt = Math.max(0, hurt - .06f); flash = Math.max(0, flash - .14f); shake *= .82f; if (shake < .01f) shake = 0;
        hpShown += (hp - hpShown) * .12f; stShown += (st - stShown) * .4f; bossShown += (Math.max(0, boss) - bossShown) * .12f; goalT++; titleT++; if (line != null && --lineT <= 0) line = null;
    }
    private static int a(float f, int rgb) { return ((int) (Mth.clamp(f, 0, 1) * 255) << 24) | rgb; }
    private static void bar(GuiGraphics g, int x, int y, int w, int h, float f, float ghost, int c0, int c1) { g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xB0140E0A); g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF6B4A22); g.fill(x, y, x + w, y + h, 0xFF1C1512); g.fill(x, y, x + (int) (w * Mth.clamp(ghost, 0, 1)), y + h, 0xFFD8C9A0); g.fillGradient(x, y, x + (int) (w * Mth.clamp(f, 0, 1)), y + h, c0, c1); }

    static void draw(GuiGraphics g, float pt) {
        Minecraft mc = Minecraft.getInstance(); Font f = mc.font; int W = g.guiWidth(), H = g.guiHeight(); RenderSystem.enableBlend(); g.pose().pushPose(); g.pose().translate(0, 0, 400);
        if (hurt > 0) { int c = a(hurt * .45f, 0x7A1010); g.fillGradient(0, 0, W, H / 3, c, 0x007A1010); g.fillGradient(0, H * 2 / 3, W, H, 0x007A1010, c); }
        if (flash > 0) g.fill(0, 0, W, H, a(flash * .22f, 0xFFF2C8));
        if (!CutPlayer.active() && !loading) play(g, f, mc, W, H);
        float b = Mth.lerp(pt, barsO, bars); int bh = (int) (H * .115f * b); if (bh > 0) { g.fill(0, 0, W, bh, 0xFF000000); g.fill(0, H - bh, W, H, 0xFF000000); }
        float fa = Mth.lerp(pt, fadeO, fade); if (fa > .004f) g.fill(0, 0, W, H, a(fa, 0));
        if (loading) { String s = Component.translatable("tidebell.loading").getString() + ".".repeat((goalT / 10) % 4); g.drawCenteredString(f, s, W / 2, H / 2, 0xFFE0C080); }
        if (title != null) { float k = Mth.clamp(titleT / 20f, 0, 1) * Mth.clamp((120 - titleT) / 20f, 0, 1); if (k > .03f) { g.pose().pushPose(); g.pose().translate(W / 2f, H * .4f, 0); g.pose().scale(4, 4, 1); String s = Component.translatable(title).getString(); g.drawString(f, s, -f.width(s) / 2, 0, a(k, 0xF2D48A), true); g.pose().popPose(); g.drawCenteredString(f, Component.translatable(title + ".sub"), W / 2, (int) (H * .4f) + 42, a(k, 0xCFE6E0)); int lw = (int) (110 * k); g.fill(W / 2 - lw, (int) (H * .4f) + 36, W / 2 + lw, (int) (H * .4f) + 37, a(k, 0xC79A3E)); } else if (titleT > 130) title = null; }
        if (line != null) {
            List<FormattedCharSequence> l = f.split(Component.translatable("line.tidebell." + line), Math.min(W - 40, 380)); int y = H - Math.max(bh, 34) + 16 - (l.size() - 1) * 4; if (bh < 10) y = H - 70 - l.size() * 10; String n = Component.translatable("who.tidebell." + who).getString(); int col = switch (who) { case "cakir" -> 0xFF6FE0C8; case "nil" -> 0xFFF0A070; case "lodos" -> 0xFFB8E08A; case "sarkac" -> 0xFFFFC04D; default -> 0xFFD8D0C0; };
            if (!who.equals("anlatici")) g.drawCenteredString(f, n, W / 2, y - 12, col); for (FormattedCharSequence s : l) { g.drawCenteredString(f, s, W / 2, y, 0xFFFFFFFF); y += 10; }
        }
        if (CutPlayer.active() && CutPlayer.time() > 20) { String s = Component.translatable("tidebell.skip").getString(); int w = f.width(s); g.drawString(f, s, W - w - 10, 8, 0x90FFFFFF, false); if (skip > 0) g.fill(W - w - 10, 18, W - w - 10 + (int) (w * skip), 19, 0xFFE0A02C); }
        g.pose().popPose();
    }
    private static void play(GuiGraphics g, Font f, Minecraft mc, int W, int H) {
        if (goal.isEmpty() || mc.options.hideGui) return;
        if (armed) {
            int x = 16, y = H - 44; bar(g, x, y, 132, 9, hp, hpShown, 0xFFC8443A, 0xFF7E1D1D); bar(g, x, y + 16, 104, 5, stShown, stShown, 0xFFF0C050, 0xFFB07820);
            for (int i = 0; i < 3; i++) { int bx = x + 142 + i * 11; g.fill(bx, y - 1, bx + 8, y + 10, 0xFF6B4A22); g.fill(bx + 1, y + 1, bx + 7, y + 9, i < balm ? 0xFF3FCFA8 : 0xFF241C18); g.fill(bx + 2, y - 3, bx + 6, y - 1, 0xFF9A7A4A); }
            g.drawString(f, "[" + ClientEvents.HEAL.getTranslatedKeyMessage().getString() + "]", x + 178, y, 0xB0FFFFFF);
            bar(g, x + 116, y + 16, 42, 5, gun, gun, gun >= 1 ? 0xFFBFD8E0 : 0xFF66747A, gun >= 1 ? 0xFF7FA0AC : 0xFF3A464A); g.drawString(f, "[" + ClientEvents.SHOOT.getTranslatedKeyMessage().getString() + "]", x + 178, y + 14, gun >= 1 ? 0xFFFFFFFF : 0x60FFFFFF);
            g.fill(W / 2 - 1, H / 2 - 1, W / 2 + 1, H / 2 + 1, 0x90FFFFFF);
        }
        float in = Mth.clamp(goalT / 12f, 0, 1); String s = Component.translatable("goal.tidebell." + goal).getString(); int w = f.width(s) + 24; g.fillGradient(W / 2 - w / 2, 10, W / 2 + w / 2, 26, a(in * .6f, 0x1A120C), a(in * .3f, 0x1A120C)); if (in > .05f) g.drawCenteredString(f, s, W / 2, 14, a(in, 0xF2D48A));
        if (go && mc.player != null) {                                                       // the compass: only where to go and how far
            double dx = gx - mc.player.getX(), dz = gz - mc.player.getZ(); float rel = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - mc.gameRenderer.getMainCamera().getYRot()); int cx = W / 2 + (int) (Mth.clamp(rel / 90, -1, 1) * 70);
            g.fill(W / 2 - 72, 33, W / 2 + 72, 34, 0x80E0C080); for (int i = -2; i <= 2; i++) g.fill(W / 2 + i * 35, 31, W / 2 + i * 35 + 1, 36, 0x60E0C080); g.fill(cx - 2, 30, cx + 3, 37, 0xFF6FE0C8); g.drawCenteredString(f, (int) Math.hypot(dx, dz) + " m", W / 2, 40, 0xC0FFFFFF);
        }
        if (fight && boss < 0 && waves > 1) g.drawCenteredString(f, Component.translatable("tidebell.wave", wave, waves), W / 2, 30, 0xC0FFFFFF);
        if (boss >= 0) { int bw = Math.min(300, W - 80); g.drawCenteredString(f, Component.translatable("who.tidebell.sarkac.full"), W / 2, 32, 0xFFFFC04D); bar(g, W / 2 - bw / 2, 45, bw, 6, boss, bossShown, 0xFFE0A02C, 0xFF8A4A18); for (int i = 1; i < 3; i++) g.fill(W / 2 - bw / 2 + bw * i / 3, 44, W / 2 - bw / 2 + bw * i / 3 + 1, 52, 0xFF140E0A); }
        if (goal.equals("first") || (goal.equals("ambush") && goalT < 260)) { int y = H / 2 - 44; Object[][] k = {{mc.options.keyAttack, "attack"}, {ClientEvents.HEAVY, "heavy"}, {mc.options.keyUse, "block"}, {ClientEvents.ROLL, "roll"}, {ClientEvents.SHOOT, "shoot"}, {ClientEvents.HEAL, "heal"}}; int mw = 0; for (Object[] q : k) mw = Math.max(mw, f.width(((KeyMapping) q[0]).getTranslatedKeyMessage().getString() + "  " + Component.translatable("hint.tidebell." + q[1]).getString())); g.fill(10, y - 6, 22 + mw, y + 6 * 13 + 2, 0x801A120C); for (Object[] q : k) { String key = ((KeyMapping) q[0]).getTranslatedKeyMessage().getString(); g.drawString(f, key, 16, y, 0xFFE0A02C); g.drawString(f, Component.translatable("hint.tidebell." + q[1]), 16 + f.width(key) + 6, y, 0xE0FFFFFF); y += 13; } }
    }
}
