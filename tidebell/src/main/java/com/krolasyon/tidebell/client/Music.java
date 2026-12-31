package com.krolasyon.tidebell.client;

import com.krolasyon.tidebell.Tidebell;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.sounds.SoundSource;

/** One looping piece at a time, faded into the next. */
public final class Music {
    static final class Loop extends AbstractTickableSoundInstance {
        final String name; final float max; boolean out;
        Loop(String n, SoundSource s, float max) { super(Tidebell.sound(n), s, SoundInstance.createUnseededRandom()); name = n; this.max = max; looping = true; delay = 0; volume = .01f; relative = true; attenuation = Attenuation.NONE; }
        @Override public boolean canStartSilent() { return true; }
        @Override public void tick() { volume = out ? volume - .02f : Math.min(max, volume + .02f); if (volume <= 0) stop(); }
    }
    private static Loop cur, wind;
    public static void play(String n) { if (cur != null && cur.name.equals("music." + n) && !cur.isStopped()) return; if (cur != null) cur.out = true; cur = null; if (!n.isEmpty()) { cur = new Loop("music." + n, SoundSource.MUSIC, .75f); Minecraft.getInstance().getSoundManager().play(cur); } }
    public static void wind(boolean on) { if (on && (wind == null || wind.isStopped())) { wind = new Loop("ambient.wind", SoundSource.AMBIENT, .5f); Minecraft.getInstance().getSoundManager().play(wind); } if (!on && wind != null) { wind.out = true; wind = null; } }
}
