package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.compat.Compat;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

public final class VoiceLang {
   private VoiceLang() {
   }

   public static String language(String locale) {
      if (locale != null && !locale.isBlank()) {
         String base = locale.toLowerCase(Locale.ROOT).split("[-_]", 2)[0];

         return switch (base) {
            case "nb", "nn" -> "no";
            case "val" -> "ca";
            default -> base.matches("[a-z]{2,3}") ? base : "en";
         };
      } else {
         return "en";
      }
   }

   public static SoundInstance remap(SoundInstance source) {
      if (source == null) {
         return null;
      } else {
         ResourceLocation id = source.getLocation();
         if (!"wendigo".equals(id.getNamespace())) {
            return source;
         } else {
            String path = id.getPath();
            if (!path.startsWith("voice.en.") && !path.startsWith("own.en.")) {
               return source;
            } else {
               Minecraft mc = Minecraft.getInstance();
               if (mc.getLanguageManager() == null) {
                  return source;
               } else {
                  String language = language(mc.getLanguageManager().getSelected());
                  if (language.equals("en")) {
                     return source;
                  } else {
                     SoundManager sounds = mc.getSoundManager();
                     ResourceLocation translated = Compat.rl(path.replace(".en.", "." + language + "."));
                     if (sounds.getSoundEvent(translated) == null) {
                        return source;
                     } else {
                        source.resolve(sounds);
                        return new SimpleSoundInstance(
                           translated,
                           source.getSource(),
                           source.getVolume(),
                           source.getPitch(),
                           RandomSource.create(),
                           source.isLooping(),
                           source.getDelay(),
                           source.getAttenuation(),
                           source.getX(),
                           source.getY(),
                           source.getZ(),
                           source.isRelative()
                        );
                     }
                  }
               }
            }
         }
      }
   }
}
