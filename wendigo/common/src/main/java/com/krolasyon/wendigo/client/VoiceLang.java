package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.WendigoMod;
import com.krolasyon.wendigo.compat.Compat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

/** The server always speaks the English line; a Turkish client hears the same line in Turkish. */
public final class VoiceLang {
    private VoiceLang() {}

    static String lang() {
        try {
            return Minecraft.getInstance().getLanguageManager().getSelected();
        } catch (Throwable t) {
            return "en_us";
        }
    }

    public static SoundInstance remap(SoundInstance s) {
        if (s == null) return null;
        ResourceLocation loc = s.getLocation();
        if (!WendigoMod.MODID.equals(loc.getNamespace())) return s;
        String path = loc.getPath();
        if (!path.startsWith("voice.en.") && !path.startsWith("own.en.")) return s;
        String l = lang();
        if (l == null || !l.startsWith("tr")) return s;
        var sm = Minecraft.getInstance().getSoundManager();
        ResourceLocation tr = Compat.rl(path.replace(".en.", ".tr."));
        if (sm.getSoundEvent(tr) == null) return s;
        s.resolve(sm);
        return new SimpleSoundInstance(tr, s.getSource(), s.getVolume(), s.getPitch(), RandomSource.create(), s.isLooping(), s.getDelay(),
                s.getAttenuation(), s.getX(), s.getY(), s.getZ(), s.isRelative());
    }
}
