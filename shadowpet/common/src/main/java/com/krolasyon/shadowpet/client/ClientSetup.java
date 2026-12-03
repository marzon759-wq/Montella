package com.krolasyon.shadowpet.client;

import com.krolasyon.shadowpet.ShadowPet;
import com.krolasyon.shadowpet.compat.ClientCompat;
import com.krolasyon.shadowpet.compat.Compat;
import com.krolasyon.shadowpet.dev.AutoTest;
import com.krolasyon.shadowpet.entity.ShadowEntity;
import com.krolasyon.shadowpet.net.Msg;
import com.krolasyon.shadowpet.net.Net;
import com.krolasyon.shadowpet.registry.ModEntities;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import org.lwjgl.glfw.GLFW;

/** Client start-up: the renderer, the menu key, packets from the server. */
public final class ClientSetup {
    private ClientSetup() {}

    public static KeyMapping MENU_KEY;

    public static void init(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(ModEntities.SHADOW.get(), ShadowRenderer::new));
        bus.addListener((RegisterKeyMappingsEvent e) -> {
            MENU_KEY = new KeyMapping("key.shadowpet.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.shadowpet");
            e.register(MENU_KEY);
        });
        ClientCompat.init(ClientSetup::tick);
        ShadowPet.openMenu = e -> openMenu();
        ShadowEntity.localOwner = e -> {
            var p = Minecraft.getInstance().player;
            return p != null && p.getUUID().equals(e.ownerId());
        };
        Net.clientHandler = ClientState::handle;
        AutoTest.init();
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        AutoTest.tick();
        if (mc.player == null) { ClientState.reset(); return; }
        while (MENU_KEY != null && MENU_KEY.consumeClick()) if (mc.screen == null) openMenu();
        ClientState.tick(mc);
    }

    public static void openMenu() {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new ShadowMenuScreen());
        Compat.sendToServer(Msg.of("status"));
    }
}
