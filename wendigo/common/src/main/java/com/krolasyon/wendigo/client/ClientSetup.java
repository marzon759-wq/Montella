package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.compat.Compat;
import com.krolasyon.wendigo.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.tags.FluidTags;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

public final class ClientSetup {
    private ClientSetup() {}

    public static void init(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(ModEntities.WENDIGO.get(), WendigoRenderer::new);
            e.registerEntityRenderer(ModEntities.CORPSE.get(), CorpseRenderer::new);
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> e) -> CorpseRenderer.before(e.getEntity(), e.getRenderer().getModel()));
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderLivingEvent.Post<?, ?> e) -> CorpseRenderer.after(e.getEntity(), e.getRenderer().getModel()));
        Compat.onClientTick(() -> {
            Dread.tick();
            AutoTest.tick();
        });
        MinecraftForge.EVENT_BUS.addListener((ViewportEvent.RenderFog e) -> {
            if (e.getMode() != FogRenderer.FogMode.FOG_TERRAIN && e.getMode() != FogRenderer.FogMode.FOG_SKY) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && (mc.player.isEyeInFluid(FluidTags.WATER) || mc.player.isEyeInFluid(FluidTags.LAVA))) return;
            float[] f = Dread.fog(e.getNearPlaneDistance(), e.getFarPlaneDistance());
            if (f == null) return;
            if (e.getMode() == FogRenderer.FogMode.FOG_SKY) { e.setNearPlaneDistance(0f); e.setFarPlaneDistance(f[1]); }
            else { e.setNearPlaneDistance(f[0]); e.setFarPlaneDistance(f[1]); }
            e.setCanceled(true);
        });
        MinecraftForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor e) -> {
            float[] c = Dread.fogColor(e.getRed(), e.getGreen(), e.getBlue());
            if (c == null) return;
            e.setRed(c[0]);
            e.setGreen(c[1]);
            e.setBlue(c[2]);
        });
        MinecraftForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles e) -> {
            float[] k = Dread.shake((float) e.getPartialTick());
            if (k == null) return;
            e.setPitch(e.getPitch() + k[0]);
            e.setYaw(e.getYaw() + k[1]);
            e.setRoll(e.getRoll() + k[2]);
        });
        MinecraftForge.EVENT_BUS.addListener((PlaySoundEvent e) -> {
            var s = VoiceLang.remap(e.getSound());
            if (s != e.getSound()) e.setSound(s);
        });
    }
}
