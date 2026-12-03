package com.krolasyon.shadowpet.compat;

import com.krolasyon.shadowpet.game.ShadowManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** Server glue (Forge 1.20.1). */
public final class ServerCompat {
    private ServerCompat() {}

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) ShadowManager.serverTick(e.getServer());
        });
    }
}
