package com.krolasyon.wendigo.game;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.krolasyon.wendigo.WendigoMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * What the Wendigo of this world has eaten, kept in the world folder (wendigo_memory.json). A voice is something it
 * takes from what it eats: it cannot say a word in a human voice until it has eaten a person, and the voice is theirs;
 * a cow it has eaten it can call like a cow, a villager like a villager. Until then it has only its own throat.
 */
public final class Memory {
    private Memory() {}

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    /** entity type id -> how many it has eaten */
    private static final Map<String, Integer> EATEN = new LinkedHashMap<>();
    /** the people it has eaten: uuid -> name */
    private static final Map<String, String> PEOPLE = new LinkedHashMap<>();
    /** their last words in the chat: uuid -> lines */
    private static final Map<String, List<String>> WORDS = new HashMap<>();
    /** what they looked like: uuid -> [textures value, signature] from their game profile */
    private static final Map<String, String[]> SKINS = new HashMap<>();
    /** meals given by /wendigo feed */
    private static int bonus;
    private static Path file;

    public static void load(MinecraftServer s) {
        EATEN.clear();
        PEOPLE.clear();
        WORDS.clear();
        SKINS.clear();
        bonus = 0;
        file = s.getWorldPath(LevelResource.ROOT).resolve("wendigo_memory.json");
        try {
            if (!Files.exists(file)) return;
            JsonObject o = GSON.fromJson(Files.readString(file), JsonObject.class);
            if (o == null) return;
            if (o.has("eaten")) o.getAsJsonObject("eaten").entrySet().forEach(e -> EATEN.put(e.getKey(), e.getValue().getAsInt()));
            if (o.has("skins")) o.getAsJsonObject("skins").entrySet().forEach(e -> {
                JsonArray a = e.getValue().getAsJsonArray();
                SKINS.put(e.getKey(), new String[]{a.get(0).getAsString(), a.size() > 1 ? a.get(1).getAsString() : ""});
            });
            if (o.has("bonus")) bonus = o.get("bonus").getAsInt();
            if (o.has("people")) o.getAsJsonObject("people").entrySet().forEach(e -> PEOPLE.put(e.getKey(), e.getValue().getAsString()));
            if (o.has("words")) o.getAsJsonObject("words").entrySet().forEach(e -> {
                List<String> l = new ArrayList<>();
                e.getValue().getAsJsonArray().forEach(x -> l.add(x.getAsString()));
                WORDS.put(e.getKey(), l);
            });
        } catch (Exception e) {
            WendigoMod.LOG.warn("wendigo_memory.json: {}", e.toString());
        }
    }

    static void save() {
        if (file == null) return;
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
        o.addProperty("bonus", bonus);
        JsonObject sk = new JsonObject();
        SKINS.forEach((k, v) -> {
            JsonArray arr = new JsonArray();
            arr.add(v[0]);
            arr.add(v[1]);
            sk.add(k, arr);
        });
        o.add("skins", sk);
        try {
            Files.writeString(file, GSON.toJson(o));
        } catch (Exception e) {
            WendigoMod.LOG.warn("wendigo_memory.json: {}", e.toString());
        }
    }

    /** it has eaten something of this type ("minecraft:cow"); a person is ateHuman */
    public static void ate(String type) {
        if (type == null || type.isEmpty() || type.equals("player")) return;
        EATEN.merge(type, 1, Integer::sum);
        save();
    }

    public static void ateHuman(UUID id, String name, Collection<String> lastWords) {
        PEOPLE.put(id.toString(), name);
        if (lastWords != null && !lastWords.isEmpty()) {
            List<String> l = new ArrayList<>(WORDS.getOrDefault(id.toString(), List.of()));
            for (String w : lastWords) if (!l.contains(w)) l.add(w);
            while (l.size() > 16) l.remove(0);
            WORDS.put(id.toString(), l);
        }
        save();
    }

    /** keep what this player looks like (their skin), for when it wants to look like them */
    public static void rememberLook(net.minecraft.server.level.ServerPlayer p) {
        String[] t = com.krolasyon.wendigo.compat.Compat.skinOf(p);
        if (t == null) return;
        String[] old = SKINS.get(p.getUUID().toString());
        if (old != null && old[0].equals(t[0])) return;
        SKINS.put(p.getUUID().toString(), t);
        if (PEOPLE.containsKey(p.getUUID().toString())) save();
    }

    /** their skin, or null if it never saw it */
    public static String[] look(UUID id) { return SKINS.get(id.toString()); }

    /** the uuids of the people it has eaten */
    public static List<UUID> eatenIds() {
        List<UUID> l = new ArrayList<>();
        for (String k : PEOPLE.keySet()) l.add(UUID.fromString(k));
        return l;
    }

    public static String nameOf(UUID id) { return PEOPLE.get(id.toString()); }

    /** it has a human voice to speak with */
    public static boolean human() { return !PEOPLE.isEmpty(); }

    public static boolean ateHuman(UUID id) { return PEOPLE.containsKey(id.toString()); }

    /** the names of the people it has eaten */
    public static List<String> names() { return new ArrayList<>(PEOPLE.values()); }

    public static String anyName(RandomSource r) {
        List<String> n = names();
        return n.isEmpty() ? null : n.get(r.nextInt(n.size()));
    }

    public static List<String> words(UUID id) { return WORDS.getOrDefault(id.toString(), List.of()); }

    /** the uuid of an eaten person by name, or null */
    public static UUID idOf(String name) {
        for (var e : PEOPLE.entrySet()) if (e.getValue().equals(name)) return UUID.fromString(e.getKey());
        return null;
    }

    /** the kinds of creature whose voice it has */
    public static List<String> creatures() { return new ArrayList<>(EATEN.keySet()); }

    public static int count(String type) { return EATEN.getOrDefault(type, 0); }

    /** everything it has eaten; a person is a feast and counts for three */
    public static int meals() {
        int n = bonus + PEOPLE.size() * 3;
        for (int v : EATEN.values()) n += v;
        return n;
    }

    /**
     * How far it has grown on what it has eaten, 0 (starved) .. 1: quick at first, slower as it fills out; about half
     * way after ten meals, near its full size after forty.
     */
    public static float growth() { return (float) (1 - Math.exp(-meals() / 15.0)); }

    public static void feed(int n) {
        bonus = Math.max(0, bonus + n);
        save();
    }

    /** forget everything (/wendigo forget) */
    public static void forget() {
        bonus = 0;
        SKINS.clear();
        EATEN.clear();
        PEOPLE.clear();
        WORDS.clear();
        save();
    }

    public static String describe() {
        return "eaten=" + EATEN + " people=" + PEOPLE.values() + " meals=" + meals() + " growth=" + Math.round(growth() * 100) + "% stage=" + Stage.NAMES[Stage.of(growth())];
    }
}
