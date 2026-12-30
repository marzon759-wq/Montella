package com.krolasyon.wendigo.game;

import com.krolasyon.wendigo.WendigoMod;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Settings {
   public static int spawnRate = 1;
   public static boolean voiceMimic = true;
   public static volatile boolean realVoice = false;
   public static boolean chatMimic = true;
   public static boolean douse = true;
   public static boolean anyBiome = false;
   public static boolean daytime = false;
   public static boolean kidnap = true;
   public static boolean echoes = true;
   public static boolean decoys = true;
   public static boolean climbing = true;
   public static boolean houseVisits = true;
   public static boolean mauling = true;
   public static boolean omens = true;
   public static double damage = 1.0;

   private static Path file() {
      return Path.of("config", "wendigo.properties");
   }

   public static void load() {
      Properties p = new Properties();

      try {
         if (Files.exists(file())) {
            try (Reader r = Files.newBufferedReader(file())) {
               p.load(r);
            }
         }

         spawnRate = Integer.parseInt(p.getProperty("spawnRate", spawnRate + ""));
         voiceMimic = Boolean.parseBoolean(p.getProperty("voiceMimic", voiceMimic + ""));
         chatMimic = Boolean.parseBoolean(p.getProperty("chatMimic", chatMimic + ""));
         realVoice = Boolean.parseBoolean(p.getProperty("realVoice", realVoice + ""));
         douse = Boolean.parseBoolean(p.getProperty("douse", douse + ""));
         anyBiome = Boolean.parseBoolean(p.getProperty("anyBiome", anyBiome + ""));
         daytime = Boolean.parseBoolean(p.getProperty("daytime", daytime + ""));
         damage = Double.parseDouble(p.getProperty("damage", damage + ""));
         kidnap = Boolean.parseBoolean(p.getProperty("kidnap", kidnap + ""));
         echoes = Boolean.parseBoolean(p.getProperty("echoes", echoes + ""));
         decoys = Boolean.parseBoolean(p.getProperty("decoys", decoys + ""));
         climbing = Boolean.parseBoolean(p.getProperty("climbing", climbing + ""));
         houseVisits = Boolean.parseBoolean(p.getProperty("houseVisits", houseVisits + ""));
         mauling = Boolean.parseBoolean(p.getProperty("mauling", mauling + ""));
         omens = Boolean.parseBoolean(p.getProperty("omens", omens + ""));
         save();
      } catch (Exception var61) {
         WendigoMod.LOG.warn("wendigo.properties: {}", var61.toString());
      }
   }

   public static void save() {
      Properties p = new Properties();
      p.setProperty("spawnRate", spawnRate + "");
      p.setProperty("voiceMimic", voiceMimic + "");
      p.setProperty("chatMimic", chatMimic + "");
      p.setProperty("realVoice", realVoice + "");
      p.setProperty("douse", douse + "");
      p.setProperty("anyBiome", anyBiome + "");
      p.setProperty("daytime", daytime + "");
      p.setProperty("damage", damage + "");
      p.setProperty("kidnap", kidnap + "");
      p.setProperty("echoes", echoes + "");
      p.setProperty("decoys", decoys + "");
      p.setProperty("climbing", climbing + "");
      p.setProperty("houseVisits", houseVisits + "");
      p.setProperty("mauling", mauling + "");
      p.setProperty("omens", omens + "");

      try {
         Files.createDirectories(file().getParent());

         try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Wendigo settings (also: /wendigo set <name> <value>)");
         }
      } catch (Exception var61) {
         WendigoMod.LOG.warn("wendigo.properties: {}", var61.toString());
      }
   }

   public static boolean set(String k, String v) {
      try {
         switch (k) {
            case "spawnRate":
               spawnRate = Math.max(0, Math.min(3, Integer.parseInt(v)));
               break;
            case "voiceMimic":
               voiceMimic = Boolean.parseBoolean(v);
               break;
            case "chatMimic":
               chatMimic = Boolean.parseBoolean(v);
               break;
            case "realVoice":
               realVoice = Boolean.parseBoolean(v);
               break;
            case "douse":
               douse = Boolean.parseBoolean(v);
               break;
            case "anyBiome":
               anyBiome = Boolean.parseBoolean(v);
               break;
            case "daytime":
               daytime = Boolean.parseBoolean(v);
               break;
            case "kidnap":
               kidnap = Boolean.parseBoolean(v);
               break;
            case "echoes":
               echoes = Boolean.parseBoolean(v);
               break;
            case "decoys":
               decoys = Boolean.parseBoolean(v);
               break;
            case "climbing":
               climbing = Boolean.parseBoolean(v);
               break;
            case "houseVisits":
               houseVisits = Boolean.parseBoolean(v);
               break;
            case "mauling":
               mauling = Boolean.parseBoolean(v);
               break;
            case "omens":
               omens = Boolean.parseBoolean(v);
               break;
            case "damage":
               damage = Math.max(0.1, Math.min(5.0, Double.parseDouble(v)));
               break;
            default:
               return false;
         }
      } catch (NumberFormatException var4) {
         return false;
      }

      save();
      return true;
   }

   public static String describe() {
      return "spawnRate="
         + spawnRate
         + " voiceMimic="
         + voiceMimic
         + " chatMimic="
         + chatMimic
         + " realVoice="
         + realVoice
         + " douse="
         + douse
         + " anyBiome="
         + anyBiome
         + " daytime="
         + daytime
         + " kidnap="
         + kidnap
         + " echoes="
         + echoes
         + " decoys="
         + decoys
         + " climbing="
         + climbing
         + " houseVisits="
         + houseVisits
         + " mauling="
         + mauling
         + " omens="
         + omens
         + " damage="
         + damage;
   }

   private Settings() {
   }
}
