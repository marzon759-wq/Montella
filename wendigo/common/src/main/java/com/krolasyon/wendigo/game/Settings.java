package com.krolasyon.wendigo.game;

import com.krolasyon.wendigo.WendigoMod;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** A handful of switches, kept in config/wendigo.properties and changed in game with /wendigo set. */
public final class Settings {
    /** 0 never comes by itself .. 3 every night it can */
    public static int spawnRate = 1;
    /** it talks in the voices it has stolen */
    public static boolean voiceMimic = true;
    /** with Simple Voice Chat: it repeats what you really said into your microphone */
    public static boolean realVoice = true;
    /** it writes in the chat under your friends' names */
    public static boolean chatMimic = true;
    /** it puts out torches and lanterns at the edge of your camp */
    public static boolean douse = true;
    /** it can come anywhere at night, not only in the cold */
    public static boolean anyBiome = false;
    /** it comes in the daytime too, under a heavy fog */
    public static boolean daytime = false;
    /** it can carry someone off alive instead of killing them */
    public static boolean kidnap = true;
    /** what it has killed is left lying in the forest for you to find */
    public static boolean omens = true;
    /** it comes to you in the shape of someone it has eaten */
    public static boolean disguise = true;
    /** a giant Wendigo breaks through the trees in its way (only where mobGriefing is on) */
    public static boolean treeBreak = true;
    /** it leaves signs: hoof prints in the snow, claw marks on the trees, carcasses hung in the branches */
    public static boolean signs = true;
    /** it comes to your shelter when your fire is out: at the door, on the roof, at the window */
    public static boolean raids = true;
    /** its bite: 1.0 is the default */
    public static double damage = 1.0;

    private static Path file() { return Path.of("config", "wendigo.properties"); }

    public static void load() {
        Properties p = new Properties();
        try {
            if (Files.exists(file())) try (Reader r = Files.newBufferedReader(file())) { p.load(r); }
            spawnRate = Integer.parseInt(p.getProperty("spawnRate", "" + spawnRate));
            voiceMimic = Boolean.parseBoolean(p.getProperty("voiceMimic", "" + voiceMimic));
            chatMimic = Boolean.parseBoolean(p.getProperty("chatMimic", "" + chatMimic));
            realVoice = Boolean.parseBoolean(p.getProperty("realVoice", "" + realVoice));
            douse = Boolean.parseBoolean(p.getProperty("douse", "" + douse));
            anyBiome = Boolean.parseBoolean(p.getProperty("anyBiome", "" + anyBiome));
            daytime = Boolean.parseBoolean(p.getProperty("daytime", "" + daytime));
            damage = Double.parseDouble(p.getProperty("damage", "" + damage));
            kidnap = Boolean.parseBoolean(p.getProperty("kidnap", "" + kidnap));
            omens = Boolean.parseBoolean(p.getProperty("omens", "" + omens));
            disguise = Boolean.parseBoolean(p.getProperty("disguise", "" + disguise));
            treeBreak = Boolean.parseBoolean(p.getProperty("treeBreak", "" + treeBreak));
            signs = Boolean.parseBoolean(p.getProperty("signs", "" + signs));
            raids = Boolean.parseBoolean(p.getProperty("raids", "" + raids));
            save();
        } catch (Exception e) {
            WendigoMod.LOG.warn("wendigo.properties: {}", e.toString());
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("spawnRate", "" + spawnRate);
        p.setProperty("voiceMimic", "" + voiceMimic);
        p.setProperty("chatMimic", "" + chatMimic);
        p.setProperty("realVoice", "" + realVoice);
        p.setProperty("douse", "" + douse);
        p.setProperty("anyBiome", "" + anyBiome);
        p.setProperty("daytime", "" + daytime);
        p.setProperty("damage", "" + damage);
        p.setProperty("kidnap", "" + kidnap);
        p.setProperty("omens", "" + omens);
        p.setProperty("disguise", "" + disguise);
        p.setProperty("treeBreak", "" + treeBreak);
        p.setProperty("signs", "" + signs);
        p.setProperty("raids", "" + raids);
        try {
            Files.createDirectories(file().getParent());
            try (Writer w = Files.newBufferedWriter(file())) { p.store(w, "Wendigo settings (also: /wendigo set <name> <value>)"); }
        } catch (Exception e) {
            WendigoMod.LOG.warn("wendigo.properties: {}", e.toString());
        }
    }

    /** set one by name; false if there is no such setting or the value does not fit */
    public static boolean set(String k, String v) {
        try {
            switch (k) {
                case "spawnRate" -> spawnRate = Math.max(0, Math.min(3, Integer.parseInt(v)));
                case "voiceMimic" -> voiceMimic = Boolean.parseBoolean(v);
                case "chatMimic" -> chatMimic = Boolean.parseBoolean(v);
                case "realVoice" -> realVoice = Boolean.parseBoolean(v);
                case "douse" -> douse = Boolean.parseBoolean(v);
                case "anyBiome" -> anyBiome = Boolean.parseBoolean(v);
                case "daytime" -> daytime = Boolean.parseBoolean(v);
                case "kidnap" -> kidnap = Boolean.parseBoolean(v);
                case "omens" -> omens = Boolean.parseBoolean(v);
                case "disguise" -> disguise = Boolean.parseBoolean(v);
                case "treeBreak" -> treeBreak = Boolean.parseBoolean(v);
                case "signs" -> signs = Boolean.parseBoolean(v);
                case "raids" -> raids = Boolean.parseBoolean(v);
                case "damage" -> damage = Math.max(0.1, Math.min(5, Double.parseDouble(v)));
                default -> { return false; }
            }
        } catch (NumberFormatException e) {
            return false;
        }
        save();
        return true;
    }

    public static String describe() {
        return "spawnRate=" + spawnRate + " voiceMimic=" + voiceMimic + " chatMimic=" + chatMimic + " realVoice=" + realVoice + " douse=" + douse
                + " anyBiome=" + anyBiome + " daytime=" + daytime + " kidnap=" + kidnap + " omens=" + omens + " disguise=" + disguise + " treeBreak=" + treeBreak + " signs=" + signs + " raids=" + raids + " damage=" + damage;
    }

    private Settings() {}
}
