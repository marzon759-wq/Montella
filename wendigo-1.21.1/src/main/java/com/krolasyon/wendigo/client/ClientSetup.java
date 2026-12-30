package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.compat.Compat;
import com.krolasyon.wendigo.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer.FogMode;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

public final class ClientSetup {
   private ClientSetup() {
   }

   public static void init(IEventBus bus) {
      bus.addListener((net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers e) -> {
         e.registerEntityRenderer(ModEntities.WENDIGO.get(), WendigoRenderer::new);
         e.registerEntityRenderer(ModEntities.LURE.get(), LureRenderer::new);
         e.registerEntityRenderer(ModEntities.CORPSE.get(), CorpseRenderer::new);
      });
      bus.addListener((net.minecraftforge.client.event.RegisterClientReloadListenersEvent e) -> e.registerReloadListener((ResourceManagerReloadListener)manager -> Fur.reload()));
      MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, (net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> e) -> Pinned.before(e));
      MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderLivingEvent.Post<?, ?> e) -> Pinned.after(e));
      MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> e) -> CorpseRenderer.before(e.getEntity(), e.getRenderer().getModel()));
      MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderLivingEvent.Post<?, ?> e) -> CorpseRenderer.after(e.getEntity(), e.getRenderer().getModel()));
      Compat.onClientTick(Dread::tick);
      MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ViewportEvent.RenderFog e) -> {
         if (e.getMode() == FogMode.FOG_TERRAIN || e.getMode() == FogMode.FOG_SKY) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || !mc.player.isEyeInFluid(FluidTags.WATER) && !mc.player.isEyeInFluid(FluidTags.LAVA)) {
               float[] f = Dread.fog(e.getNearPlaneDistance(), e.getFarPlaneDistance());
               if (f != null) {
                  if (e.getMode() == FogMode.FOG_SKY) {
                     e.setNearPlaneDistance(0.0F);
                     e.setFarPlaneDistance(f[1]);
                  } else {
                     e.setNearPlaneDistance(f[0]);
                     e.setFarPlaneDistance(f[1]);
                  }

                  e.setCanceled(true);
               }
            }
         }
      });
      MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ViewportEvent.ComputeFogColor e) -> {
         float[] c = Dread.fogColor(e.getRed(), e.getGreen(), e.getBlue());
         if (c != null) {
            e.setRed(c[0]);
            e.setGreen(c[1]);
            e.setBlue(c[2]);
         }
      });
      MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles e) -> {
         float[] k = Dread.shake((float)e.getPartialTick());
         if (k != null) {
            e.setPitch(e.getPitch() + k[0]);
            e.setYaw(e.getYaw() + k[1]);
            e.setRoll(e.getRoll() + k[2]);
         }
      });
      MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.sound.PlaySoundEvent e) -> {
         SoundInstance s = VoiceLang.remap(e.getSound());
         if (s != e.getSound()) {
            e.setSound(s);
         }

         Acoustics.measure(s);
      });
      MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.sound.PlaySoundSourceEvent e) -> Acoustics.apply(e.getSound(), e.getChannel()));
      MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.sound.PlayStreamingSourceEvent e) -> Acoustics.apply(e.getSound(), e.getChannel()));
   }
}
