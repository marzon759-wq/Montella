package com.krolasyon.bloodsea2.registry;

import com.krolasyon.bloodsea2.BloodSea2;
import com.krolasyon.bloodsea2.compat.Compat;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.HashMap;
import java.util.Map;

/** The sounds of the things in the Blood Sea (made by tools/gen_creature_sounds.py). */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, BloodSea2.MODID);
    public static final String[] NAMES = {
            "wake_swim", "wake_lunge", "wake_surface",
            "gatherer_rattle", "gatherer_step", "gatherer_roar", "gatherer_assemble", "gatherer_swipe",
            "caller_whisper", "caller_call", "caller_scream", "caller_wade", "caller_lunge",
            "changer_blink", "changer_scuttle", "changer_bite", "changer_squelch",
            "lev_heartbeat", "lev_roar", "lev_rise", "lev_bite",
            "watcher_stare", "pip_meow", "pip_chirp", "pip_purr", "pip_hiss", "pip_scream", "blood_splash", "monitor_beep", "storm",
            "stomach", "heartbeat_near", "talk_blip", "music_drift", "music_night", "music_dread", "omen_bell", "omen_rain", "omen_moan",
            "radio_static", "radio_on", "bone_crack", "hair_spread", "tide_rise", "tide_scream", "tide_breath",
            "drowned_call", "drowned_turn", "drowned_scream", "drowned_step", "horn", "lamp_light", "flare", "swallow", "whisper"};
    private static final Map<String, RegistryObject<SoundEvent>> MAP = new HashMap<>();

    static {
        for (String n : NAMES) MAP.put(n, SOUNDS.register(n, () -> SoundEvent.createVariableRangeEvent(Compat.rl(n))));

    }

    public static SoundEvent get(String n) { return MAP.get(n).get(); }

    private ModSounds() {}
}
