package com.krolasyon.wendigo.game;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.krolasyon.wendigo.WendigoMod;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.storage.LevelResource;

public final class Memory {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Map<String, Integer> EATEN = new LinkedHashMap<>();
   private static final Map<String, String> PEOPLE = new LinkedHashMap<>();
   private static final Map<String, List<String>> WORDS = new HashMap<>();
   private static Path file;

   private Memory() {
   }

   public static void load(MinecraftServer s) {
      EATEN.clear();
      PEOPLE.clear();
      WORDS.clear();
      file = s.getWorldPath(LevelResource.ROOT).resolve("wendigo_memory.json");

      try {
         if (!Files.exists(file)) {
            return;
         }

         JsonObject o = (JsonObject)GSON.fromJson(Files.readString(file), JsonObject.class);
         if (o == null) {
            return;
         }

         if (o.has("eaten")) {
            o.getAsJsonObject("eaten").entrySet().forEach(ex -> EATEN.put((String)ex.getKey(), ((JsonElement)ex.getValue()).getAsInt()));
         }

         if (o.has("people")) {
            o.getAsJsonObject("people").entrySet().forEach(ex -> PEOPLE.put((String)ex.getKey(), ((JsonElement)ex.getValue()).getAsString()));
         }

         if (o.has("words")) {
            o.getAsJsonObject("words").entrySet().forEach(ex -> {
               List<String> l = new ArrayList<>();
               ((JsonElement)ex.getValue()).getAsJsonArray().forEach(x -> l.add(x.getAsString()));
               WORDS.put((String)ex.getKey(), l);
            });
         }
      } catch (Exception var21) {
         WendigoMod.LOG.warn("wendigo_memory.json: {}", var21.toString());
      }
   }

   static void save() {
      if (file != null) {
         JsonObject o = new JsonObject();
         JsonObject a = new JsonObject();
         EATEN.forEach(a::addProperty);
         o.add("eaten", a);
         JsonObject b = new JsonObject();
         PEOPLE.forEach(b::addProperty);
         o.add("people", b);
         JsonObject c = new JsonObject();
         WORDS.forEach((k, v) -> {
            JsonArray arr = new JsonArray();
            v.forEach(arr::add);
            c.add(k, arr);
         });
         o.add("words", c);

         try {
            Files.writeString(file, GSON.toJson(o));
         } catch (Exception var5) {
            WendigoMod.LOG.warn("wendigo_memory.json: {}", var5.toString());
         }
      }
   }

   public static void ate(String type) {
      if (type != null && !type.isEmpty() && !type.equals("player")) {
         EATEN.merge(type, 1, Integer::sum);
         save();
      }
   }

   public static void ateHuman(UUID id, String name, Collection<String> lastWords) {
      PEOPLE.put(id.toString(), name);
      if (lastWords != null && !lastWords.isEmpty()) {
         List<String> l = new ArrayList<>(WORDS.getOrDefault(id.toString(), List.of()));

         for (String w : lastWords) {
            if (!l.contains(w)) {
               l.add(w);
            }
         }

         while (l.size() > 16) {
            l.remove(0);
         }

         WORDS.put(id.toString(), l);
      }

      save();
   }

   public static boolean human() {
      return !PEOPLE.isEmpty();
   }

   public static boolean ateHuman(UUID id) {
      return PEOPLE.containsKey(id.toString());
   }

   public static List<String> names() {
      return new ArrayList<>(PEOPLE.values());
   }

   public static String anyName(RandomSource r) {
      List<String> n = names();
      return n.isEmpty() ? null : n.get(r.nextInt(n.size()));
   }

   public static List<String> words(UUID id) {
      return WORDS.getOrDefault(id.toString(), List.of());
   }

   public static UUID idOf(String name) {
      for (Entry<String, String> e : PEOPLE.entrySet()) {
         if (e.getValue().equals(name)) {
            return UUID.fromString(e.getKey());
         }
      }

      return null;
   }

   public static List<String> creatures() {
      return new ArrayList<>(EATEN.keySet());
   }

   public static int count(String type) {
      return EATEN.getOrDefault(type, 0);
   }

   public static void forget() {
      EATEN.clear();
      PEOPLE.clear();
      WORDS.clear();
      save();
   }

   public static String describe() {
      return "eaten=" + EATEN + " people=" + PEOPLE.values();
   }
}
