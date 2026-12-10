package com.krolasyon.wendigo.registry;

import com.krolasyon.wendigo.WendigoMod;
import com.krolasyon.wendigo.compat.Compat;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.HashMap;
import java.util.Map;

/** The Wendigo's sounds (tools/gen_sounds2.py): its own, and the voices it steals in English and Turkish. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, WendigoMod.MODID);
    public static final String[] FX = {"growl", "breath", "clack", "crack", "scream", "roar", "step", "wind", "heartbeat", "stinger",
            "whisper", "sniff", "hurt", "death", "eat", "tear"};
    /** the lines it has learned, each in three stolen voices: a (a man), b (a woman), c (a child) */
    public static final String[] LINES = {"help", "over_here", "come_here", "found", "where", "hurt", "gone", "dont_leave", "hear_me",
            "cold", "follow", "hello", "let_in", "its_me", "laugh"};
    public static final String[] VOICES = {"a", "b", "c"};
    /** its own voice */
    public static final String[] OWN = {"hungry", "see_you", "run"};
    private static final Map<String, RegistryObject<SoundEvent>> MAP = new HashMap<>();

    static {
        for (String n : FX) reg(n);
        for (String lang : new String[]{"en", "tr"}) {
            for (String l : LINES) for (String v : VOICES) reg("voice." + lang + "." + l + "." + v);
            for (String o : OWN) reg("own." + lang + "." + o);
        }
    }

    private static void reg(String n) { MAP.put(n, SOUNDS.register(n, () -> SoundEvent.createVariableRangeEvent(Compat.rl(n)))); }

    public static SoundEvent get(String n) { return MAP.get(n).get(); }

    private ModSounds() {}
}
