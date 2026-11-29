package com.krolasyon.nightdebt.compat;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** Server glue (Forge 1.20.1) */
public final class ServerCompat {
    private ServerCompat() {}

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase != TickEvent.Phase.END) return;
            com.krolasyon.nightdebt.story.Story.serverTick(e.getServer());
        });
    }

    /** turn a player away from a bed */
    public static void refuseSleep(net.minecraftforge.event.entity.player.PlayerSleepInBedEvent e) {
        e.setResult(net.minecraft.world.entity.player.Player.BedSleepingProblem.OTHER_PROBLEM);
    }
}
