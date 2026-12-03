package com.krolasyon.shadowpet.game;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Forge game events the shadows care about. */
public final class ShadowEvents {
    private ShadowEvents() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) ShadowManager.onLogin(p);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        ShadowManager.despawn(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        ShadowData.copy(e.getOriginal(), e.getEntity());
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity().level().isClientSide) return;
        if (e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() instanceof Enemy) ShadowManager.onKill(p, e.getEntity());
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        ShadowCommands.register(e.getDispatcher());
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent e) {
        ShadowManager.clear();
    }
}
