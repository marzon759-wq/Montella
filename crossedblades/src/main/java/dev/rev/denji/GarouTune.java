package dev.rev.denji;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

/** What may be turned up and down for Garou: how much is painted, whether the picture shakes or flashes, and how much earth he may take. */
public final class GarouTune {
   private static final ForgeConfigSpec CLIENT, COMMON;
   private static final ForgeConfigSpec.IntValue LEVEL;
   private static final ForgeConfigSpec.BooleanValue SHAKE, FLASH;
   private static final ForgeConfigSpec.DoubleValue EARTH;
   static {
      ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
      b.push("garou");
      LEVEL = b.comment("Efekt kalitesi / effect quality: 0 dusuk-low, 1 orta-medium, 2 yuksek-high, 3 ultra").defineInRange("effects", 2, 0, 3);
      SHAKE = b.comment("Kamera sarsintisi / camera shake").define("shake", true);
      FLASH = b.comment("Vurus anindaki kontrast karesi / impact frame flash").define("flash", true);
      b.pop();
      CLIENT = b.build();
      b = new ForgeConfigSpec.Builder();
      b.push("garou");
      EARTH = b.comment("Garou'nun cevre yikimi carpani / how much terrain Garou breaks: 0 = none, 1 = full").defineInRange("destruction", 1.0, 0, 1);
      b.pop();
      COMMON = b.build();
   }
   private GarouTune() {}

   static void register() {
      ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, CLIENT, "denji-client.toml");
      ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, COMMON, "denji-common.toml");
   }
   /** what was chosen in the menu counts at once; the file may be read again a moment later with what stood there before */
   private static Integer level;
   private static Boolean shake, flash;
   static int level() { return level != null ? level : CLIENT.isLoaded() ? LEVEL.get() : 2; }
   static float power() { return switch (level()) { case 0 -> 0.35F; case 1 -> 0.65F; case 2 -> 1; default -> 1.5F; }; }
   static boolean shake() { return shake != null ? shake : !CLIENT.isLoaded() || SHAKE.get(); }
   static boolean flash() { return flash != null ? flash : !CLIENT.isLoaded() || FLASH.get(); }
   static double earth() { return COMMON.isLoaded() ? EARTH.get() : 1; }

   /** the three switches in the form menu */
   static void turn(int which) {
      if (!CLIENT.isLoaded()) return;
      if (which == 0) LEVEL.set(level = (level() + 1) % 4);
      if (which == 1) SHAKE.set(shake = !shake());
      if (which == 2) FLASH.set(flash = !flash());
      CLIENT.save();
   }
}
