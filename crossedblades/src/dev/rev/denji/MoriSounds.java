package dev.rev.denji;

import java.util.Map;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

final class MoriSounds {
    static final String[] EXTRA = new String[]{
        "mori_air",
        "mori_rush",
        "mori_impact_heavy",
        "mori_hit",
        "mori_staff_air",
        "mori_staff_hit",
        "mori_staff_crash",
        "mori_extend",
        "mori_lightning",
        "mori_cloud",
        "mori_guard",
        "mori_parry",
        "mori_dragon",
        "mori_focus",
        "mori_v_intro",
        "mori_v_duel",
        "mori_v_parry",
        "mori_v_allout",
        "mori_v_go",
        "mori_v_ok"
    };

    MoriSounds() {
    }

    static void register(DeferredRegister<SoundEvent> var0, Map<String, RegistryObject<SoundEvent>> var1) {
        for (String var5 : EXTRA) {
            var1.put(var5, var0.register(var5, () -> SoundEvent.createVariableRangeEvent(Denji.id(var5))));
        }
    }

    static boolean has(String var0) {
        return var0 != null && var0.startsWith("mori_v_");
    }

    static String fallback(boolean var0) {
        return var0 ? "mori_impact_heavy" : "mori_hit";
    }
}
