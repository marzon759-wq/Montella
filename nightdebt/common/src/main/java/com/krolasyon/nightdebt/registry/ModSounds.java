package com.krolasyon.nightdebt.registry;

import com.krolasyon.nightdebt.NightDebt;
import com.krolasyon.nightdebt.compat.Compat;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.HashMap;
import java.util.Map;

/** The sounds of the Night Debt (made by tools/gen_sounds.py and tools/gen_music.py). */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, NightDebt.MODID);
    public static final String[] NAMES = {
            "creak", "whisper", "sleepless_step", "sleepless_sting", "crack_hum", "crack_open", "seal", "heartbeat", "scrawl",
            "pillar_rise", "toll", "talk_blip", "passout", "echo_glitch", "count", "knock",
            "music_day", "music_night", "music_dread", "music_vault", "music_menu"};
    private static final Map<String, RegistryObject<SoundEvent>> MAP = new HashMap<>();

    static {
        for (String n : NAMES) MAP.put(n, SOUNDS.register(n, () -> SoundEvent.createVariableRangeEvent(Compat.rl(n))));
    }

    public static SoundEvent get(String n) { return MAP.get(n).get(); }

    private ModSounds() {}
}
