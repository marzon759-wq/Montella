package com.krolasyon.wendigo.game;

import com.krolasyon.wendigo.WendigoMod;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** Every public static field here is one line of config/wendigo.properties and one /wendigo set option. */
public final class Settings {
   // 2.x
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
   // 3.0, server side
   /** remembers each player's home, doors, habits and what worked on them, across restarts */
   public static boolean learning = true;
   /** the long build-up: days of watching before the first attack */
   public static boolean dreadPhases = true;
   /** grabbing, lifting, throwing, pinning and dragging players */
   public static boolean grabs = true;
   public static boolean finishers = true;
   public static boolean playDead = true;
   public static boolean breakGlass = true;
   public static boolean openChests = true;
   public static boolean clawMarks = true;
   public static boolean baitAnimals = true;
   public static boolean gameSounds = true;
   // 3.0, client side
   public static boolean texture4k = false;
   public static boolean footIk = true;
   public static boolean handIk = true;
   public static boolean smoothing = true;
   public static boolean footprints = true;
   public static boolean coldBreath = true;
   public static boolean ambience = true;
   public static boolean fog = true;
   public static boolean cameraShake = true;
   public static boolean soundOcclusion = true;

   private static final List<Field> FIELDS = new ArrayList<>();

   static {
      for (Field f : Settings.class.getDeclaredFields()) {
         if (Modifier.isPublic(f.getModifiers()) && Modifier.isStatic(f.getModifiers())) {
            FIELDS.add(f);
         }
      }
   }

   private Settings() {
   }

   private static Path file() {
      return Path.of("config", "wendigo.properties");
   }

   public static List<String> names() {
      return FIELDS.stream().map(Field::getName).toList();
   }

   private static boolean put(String k, String v) {
      for (Field f : FIELDS) {
         if (f.getName().equals(k)) {
            try {
               v = v.trim();
               if (f.getType() == boolean.class) {
                  if (!v.equalsIgnoreCase("true") && !v.equalsIgnoreCase("false")) {
                     return false;
                  }

                  f.setBoolean(null, Boolean.parseBoolean(v));
               } else if (f.getType() == int.class) {
                  f.setInt(null, Math.max(0, Math.min(3, Integer.parseInt(v))));
               } else {
                  double d = Double.parseDouble(v);
                  if (Double.isNaN(d)) {
                     return false;
                  }

                  f.setDouble(null, Math.max(0.1, Math.min(5.0, d)));
               }

               return true;
            } catch (NumberFormatException | IllegalAccessException e) {
               return false;
            }
         }
      }

      return false;
   }

   private static String get(Field f) {
      try {
         return String.valueOf(f.get(null));
      } catch (IllegalAccessException e) {
         return "?";
      }
   }

   public static void load() {
      Properties p = new Properties();
      if (Files.exists(file())) {
         try (Reader r = Files.newBufferedReader(file())) {
            p.load(r);
         } catch (Exception e) {
            WendigoMod.LOG.warn("wendigo.properties: {}", e.toString());
         }
      }

      for (Field f : FIELDS) {
         String v = p.getProperty(f.getName());
         if (v != null && !put(f.getName(), v)) {
            WendigoMod.LOG.warn("wendigo.properties: {}={} is not valid, keeping {}", f.getName(), v, get(f));
         }
      }

      save();
   }

   public static void save() {
      StringBuilder b = new StringBuilder("# Wendigo settings (also: /wendigo set <name> <value>)\n");

      for (Field f : FIELDS) {
         b.append(f.getName()).append('=').append(get(f)).append('\n');
      }

      try {
         Files.createDirectories(file().getParent());

         try (Writer w = Files.newBufferedWriter(file())) {
            w.write(b.toString());
         }
      } catch (Exception e) {
         WendigoMod.LOG.warn("wendigo.properties: {}", e.toString());
      }
   }

   public static boolean set(String k, String v) {
      if (!put(k, v)) {
         return false;
      }

      save();
      return true;
   }

   public static String describe() {
      StringBuilder b = new StringBuilder();

      for (Field f : FIELDS) {
         b.append(b.length() == 0 ? "" : " ").append(f.getName()).append('=').append(get(f));
      }

      return b.toString();
   }
}
