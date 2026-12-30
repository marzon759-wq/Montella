package com.krolasyon.wendigo.compat;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.Phase;

public final class Compat {
   public static final String MC = "1.20.1";

   private Compat() {
   }

   public static ResourceLocation rl(String path) {
      return new ResourceLocation("wendigo", path);
   }

   public static ResourceLocation rl(String ns, String path) {
      return new ResourceLocation(ns, path);
   }

   public static ResourceLocation parse(String s) {
      return new ResourceLocation(s);
   }

   public static void onServerTick(Consumer<MinecraftServer> f) {
      MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ServerTickEvent e) -> {
         if (e.phase == Phase.END) {
            f.accept(e.getServer());
         }
      });
   }

   public static void onClientTick(Runnable r) {
      MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ClientTickEvent e) -> {
         if (e.phase == Phase.END) {
            r.run();
         }
      });
   }

   public static float temperature(Level l, BlockPos p) {
      return ((Biome)l.getBiome(p).value()).getBaseTemperature();
   }

   public static void stepHeight(Entity e, float h) {
      e.setMaxUpStep(h);
   }
}
