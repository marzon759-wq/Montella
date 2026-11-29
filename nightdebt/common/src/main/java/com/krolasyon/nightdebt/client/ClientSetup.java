package com.krolasyon.nightdebt.client;

import com.krolasyon.nightdebt.compat.ClientCompat;
import com.krolasyon.nightdebt.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

public final class ClientSetup {
    private ClientSetup() {}

    public static void init(IEventBus bus) {
        ClientCompat.init(bus);
        com.krolasyon.nightdebt.item.BookItem.OPEN = (id, n) -> Minecraft.getInstance().setScreen(new JournalScreen(id, n));
        // the game's title screen is replaced by the Night Debt's own
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ScreenEvent.Opening e) -> {
            net.minecraft.client.gui.screens.Screen n = TitleMenu.replace(e.getNewScreen());
            if (n != e.getNewScreen()) e.setNewScreen(n);
        });
        // in a cutscene the body may stand anywhere: never paint the inside of a block over the picture
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderBlockScreenEffectEvent e) -> {
            if (Minecraft.getInstance().screen instanceof CutScreen) e.setCanceled(true);
        });
        MinecraftForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles e) -> {
            float[] k = StoryHud.shake((float) e.getPartialTick());
            if (k != null) {
                e.setPitch(e.getPitch() + k[0]);
                e.setYaw(e.getYaw() + k[1]);
                e.setRoll(e.getRoll() + k[2]);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((ViewportEvent.ComputeFov e) -> {
            if (CutScreen.fov > 0 && Minecraft.getInstance().screen instanceof CutScreen) e.setFOV(CutScreen.fov);
            else if (AutoTest.zoom > 0) e.setFOV(AutoTest.zoom);
        });
        MinecraftForge.EVENT_BUS.addListener((ViewportEvent.RenderFog e) -> {
            if (e.getMode() != net.minecraft.client.renderer.FogRenderer.FogMode.FOG_TERRAIN) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && (mc.player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER) || mc.player.isEyeInFluid(net.minecraft.tags.FluidTags.LAVA))) return;
            float[] nf = NightClient.fog(e.getNearPlaneDistance(), e.getFarPlaneDistance());
            if (nf == null) return;
            e.setNearPlaneDistance(nf[0]);
            e.setFarPlaneDistance(nf[1]);
            e.setCanceled(true);
        });
        MinecraftForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor e) -> {
            float[] c = NightClient.fogColor(e.getRed(), e.getGreen(), e.getBlue());
            if (c == null) return;
            e.setRed(c[0]);
            e.setGreen(c[1]);
            e.setBlue(c[2]);
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.sound.PlaySoundEvent e) -> {
            var s = NightClient.sound(e.getSound());
            if (s != e.getSound()) e.setSound(s);
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.ItemTooltipEvent e) -> {
            String id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(e.getItemStack().getItem()).getPath();
            String tip = id.startsWith("journal") || id.startsWith("tablet") || id.equals("nameless_journal") ? "tip.nightdebt.read"
                    : id.equals("dawn_tincture") ? "tip.nightdebt.tincture" : id.equals("seal_lantern") ? "tip.nightdebt.lantern"
                    : id.equals("vault_key") ? "tip.nightdebt.key" : null;
            if (tip != null && net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(e.getItemStack().getItem()).getNamespace().equals("nightdebt"))
                e.getToolTip().add(Component.translatable(tip).withStyle(ChatFormatting.GRAY));
        });
        bus.addListener((net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(ModEntities.SLEEPLESS.get(), c -> new CreatureRenderer<>(c, "sleepless", 0.5f));
            e.registerEntityRenderer(ModEntities.ILMEN.get(), c -> new CreatureRenderer<>(c, "ilmen", 0.6f));
            e.registerEntityRenderer(ModEntities.AWAKE.get(), c -> new CreatureRenderer<>(c, "awake_villager", 0.45f));
            e.registerEntityRenderer(ModEntities.ECHO.get(), EchoRenderer::new);
            e.registerEntityRenderer(ModEntities.CRACK.get(), CrackRenderer::new);
        });
    }
}
