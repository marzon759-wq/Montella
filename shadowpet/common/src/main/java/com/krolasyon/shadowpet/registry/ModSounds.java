package com.krolasyon.shadowpet.registry;

import com.krolasyon.shadowpet.ShadowPet;
import com.krolasyon.shadowpet.compat.Compat;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Quiet sounds, defined in sounds.json (reworked from the game's own recordings: no extra files to download). */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ShadowPet.MODID);

    public static final RegistryObject<SoundEvent> WHISPER = reg("shadow.whisper");
    public static final RegistryObject<SoundEvent> GIGGLE = reg("shadow.giggle");
    public static final RegistryObject<SoundEvent> VANISH = reg("shadow.vanish");
    public static final RegistryObject<SoundEvent> APPEAR = reg("shadow.appear");
    public static final RegistryObject<SoundEvent> WARN = reg("shadow.warn");
    public static final RegistryObject<SoundEvent> FIND = reg("shadow.find");
    public static final RegistryObject<SoundEvent> EVOLVE = reg("shadow.evolve");
    public static final RegistryObject<SoundEvent> RESCUE = reg("shadow.rescue");
    public static final RegistryObject<SoundEvent> GRIP = reg("shadow.grip");
    public static final RegistryObject<SoundEvent> MARK = reg("shadow.mark");
    public static final RegistryObject<SoundEvent> FLINCH = reg("shadow.flinch");

    private static RegistryObject<SoundEvent> reg(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Compat.rl(name)));
    }

    private ModSounds() {}
}
