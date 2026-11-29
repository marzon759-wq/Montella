package com.krolasyon.nightdebt.client;

import com.krolasyon.nightdebt.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/**
 * The score under the Night Debt: an uneasy day piece, an emptier night piece, dread when the Sleepless is near or you
 * stand inside a crack, and the Vault's own toll. One plays at a time, they cross-fade, and the game's music keeps quiet.
 */
public final class MusicClient {
    private static Track now;
    private static String want = "";
    private static int dreadHold;

    private MusicClient() {}

    /** the story can ask for dread for a while (a creature, a chase) */
    private static boolean menu;

    /** the title screen plays the drift too */
    public static void menu(boolean on) { menu = on; }

    public static void dread(int ticks) { dreadHold = Math.max(dreadHold, ticks); }

    static final class Track extends AbstractTickableSoundInstance {
        final String id;
        float target, level;

        Track(String id) {
            super(ModSounds.get("music_" + id), SoundSource.MUSIC, RandomSource.create());
            this.id = id;
            this.looping = true;
            this.delay = 0;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
            this.volume = 0.001f;
            this.target = 1f;
        }

        @Override
        public void tick() {
            float step = target > level ? 1f / 80f : 1f / 100f;
            level = level < target ? Math.min(target, level + step) : Math.max(target, level - step);
            volume = Math.max(0.001f, level * level * base(id));
            if (target == 0f && level <= 0f) stop();
        }

        void fadeOut() { target = 0f; }
    }

    static float base(String id) { return switch (id) { case "dread" -> 0.85f; case "vault" -> 0.8f; case "night" -> 0.7f; default -> 0.6f; }; }

    public static void tick() {
        TitleMenu.check();
        Minecraft mc = Minecraft.getInstance();
        boolean here = mc.level != null && mc.player != null && (ClientState.on || mc.screen instanceof CutScreen || NightClient.inVault());
        if (dreadHold > 0) dreadHold--;
        String w = "";
        if (here) {
            boolean close = !mc.level.getEntitiesOfClass(com.krolasyon.nightdebt.entity.SleeplessEntity.class, mc.player.getBoundingBox().inflate(28), e -> e.getId() >= 0).isEmpty();
            if (close || NightClient.crackDark(1f) > 0.4f) dreadHold = Math.max(dreadHold, 160);
            long day = mc.level.getDayTime() % 24000L;
            boolean night = day > 12800 && day < 23200;
            w = NightClient.inVault() ? "vault" : dreadHold > 0 ? "dread" : night ? "night" : "day";
            mc.getMusicManager().stopPlaying();
        }
        if (menu && mc.screen instanceof TitleMenu) {
            w = "menu";
            mc.getMusicManager().stopPlaying();
        }
        if (!w.equals(want)) {
            want = w;
            if (now != null) now.fadeOut();
            now = null;
            if (!w.isEmpty()) {
                now = new Track(w);
                mc.getSoundManager().play(now);
            }
        }
        if (now != null && !mc.getSoundManager().isActive(now) && now.target > 0) {
            now = new Track(want);
            mc.getSoundManager().play(now);
        }
    }
}
