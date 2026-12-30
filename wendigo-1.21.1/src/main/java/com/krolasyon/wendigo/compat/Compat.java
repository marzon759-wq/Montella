package com.krolasyon.wendigo.compat;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.common.MinecraftForge;

public final class Compat {
   public static final String MC = "1.21.1";

   private Compat() {
   }

   public static ResourceLocation rl(String path) {
      return ResourceLocation.fromNamespaceAndPath("wendigo", path);
   }

   public static ResourceLocation rl(String ns, String path) {
      return ResourceLocation.fromNamespaceAndPath(ns, path);
   }

   public static ResourceLocation parse(String s) {
      return ResourceLocation.parse(s);
   }

   public static void onServerTick(Consumer<MinecraftServer> f) {
      MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ServerTickEvent.Post e) -> {
         f.accept(e.getServer());
      });
   }

   public static void onClientTick(Runnable r) {
      MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ClientTickEvent.Post e) -> {
         r.run();
      });
   }

   public static float temperature(Level l, BlockPos p) {
      return ((Biome)l.getBiome(p).value()).getBaseTemperature();
   }

   public static void stepHeight(Entity e, float h) {
      if (e instanceof LivingEntity l && l.getAttribute(Attributes.STEP_HEIGHT) != null) {
         l.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(h);
      }
   }
}
