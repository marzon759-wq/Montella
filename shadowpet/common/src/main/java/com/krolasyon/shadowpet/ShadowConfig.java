package com.krolasyon.shadowpet;

import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

import java.util.List;

/**
 * config/shadowpet-common.toml (gameplay, the server's copy decides) and config/shadowpet-client.toml (looks).
 */
public final class ShadowConfig {
    private ShadowConfig() {}

    public enum Particles { ALL, REDUCED, NONE }

    // ------------------------------------------------------------------ common (gameplay)
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final ForgeConfigSpec.BooleanValue ENABLED;
    public static final ForgeConfigSpec.DoubleValue FOLLOW_DISTANCE;
    public static final ForgeConfigSpec.DoubleValue TELEPORT_DISTANCE;
    public static final ForgeConfigSpec.DoubleValue LIVELINESS;
    public static final ForgeConfigSpec.BooleanValue AMBIENT_SOUNDS;
    public static final ForgeConfigSpec.BooleanValue WARNING_MESSAGES;
    public static final ForgeConfigSpec.IntValue WARNING_RANGE;
    public static final ForgeConfigSpec.IntValue SCOUT_COOLDOWN;
    public static final ForgeConfigSpec.IntValue SCOUT_RANGE;
    public static final ForgeConfigSpec.IntValue FINDER_RANGE;
    public static final ForgeConfigSpec.IntValue MARK_COOLDOWN;
    public static final ForgeConfigSpec.IntValue MARK_SECONDS;
    public static final ForgeConfigSpec.BooleanValue ALLOW_GRIP;
    public static final ForgeConfigSpec.IntValue GRIP_COOLDOWN;
    public static final ForgeConfigSpec.BooleanValue ALLOW_RESCUE;
    public static final ForgeConfigSpec.IntValue RESCUE_COOLDOWN;
    public static final ForgeConfigSpec.DoubleValue RESCUE_HEALTH;
    public static final ForgeConfigSpec.BooleanValue DIFFICULTY_SCALING;
    public static final ForgeConfigSpec.DoubleValue XP_MULTIPLIER;
    public static final ForgeConfigSpec.IntValue STAGE2_XP;
    public static final ForgeConfigSpec.IntValue STAGE3_XP;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> EXTRA_VALUABLES;

    // ------------------------------------------------------------------ client (looks)
    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final ForgeConfigSpec.EnumValue<Particles> PARTICLES;
    public static final ForgeConfigSpec.DoubleValue OPACITY;
    public static final ForgeConfigSpec.DoubleValue EYE_GLOW;
    public static final ForgeConfigSpec.BooleanValue AURA;
    public static final ForgeConfigSpec.BooleanValue HIDE_FIRST_PERSON_CLOSE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Shadow Pet gameplay settings. On a server, the server's file decides.").push("general");
        ENABLED = b.comment("Every player gets a living shadow. Turn off to remove all shadows (their progress is kept).")
                .define("enabled", true);
        FOLLOW_DISTANCE = b.comment("How far (blocks) the shadow likes to stay from its owner.")
                .defineInRange("followDistance", 3.0, 1.5, 10.0);
        TELEPORT_DISTANCE = b.comment("Past this distance (blocks) the shadow dissolves and reforms beside its owner.")
                .defineInRange("teleportDistance", 24.0, 10.0, 64.0);
        LIVELINESS = b.comment("How often the shadow does things on its own: 0.25 = calm, 1 = normal, 2 = restless.")
                .defineInRange("liveliness", 1.0, 0.25, 2.0);
        AMBIENT_SOUNDS = b.comment("Quiet whispers and sighs now and then.").define("ambientSounds", true);
        b.pop().push("abilities");
        WARNING_MESSAGES = b.comment("Awakened shadows tell you (action bar) where an unseen hostile is coming from.")
                .define("warningMessages", true);
        WARNING_RANGE = b.comment("Range (blocks) of the warning system.").defineInRange("warningRange", 14, 6, 32);
        SCOUT_COOLDOWN = b.comment("Seconds between Shadow Scout trips.").defineInRange("scoutCooldown", 60, 5, 3600);
        SCOUT_RANGE = b.comment("How far (blocks) an Awakened shadow scouts. Ancient shadows go 50% further.")
                .defineInRange("scoutRange", 16, 6, 48);
        FINDER_RANGE = b.comment("Range (blocks) of the Item Finder.").defineInRange("itemFinderRange", 16, 4, 48);
        MARK_COOLDOWN = b.comment("Seconds between Shadow Marks you place yourself.").defineInRange("markCooldown", 20, 0, 3600);
        MARK_SECONDS = b.comment("How long (seconds) a Shadow Mark stays. Ancient shadows keep them twice as long.")
                .defineInRange("markDuration", 60, 10, 1200);
        ALLOW_GRIP = b.comment("In Protect mode the shadow grips a mob that attacks its owner (Slowness, never damage).")
                .define("shadowGrip", true);
        GRIP_COOLDOWN = b.comment("Seconds between Shadow Grips.").defineInRange("shadowGripCooldown", 12, 3, 600);
        ALLOW_RESCUE = b.comment("Ancient shadows can pull their owner out of mortal danger.").define("emergencyRescue", true);
        RESCUE_COOLDOWN = b.comment("Seconds between Emergency Rescues.").defineInRange("emergencyRescueCooldown", 600, 30, 86400);
        RESCUE_HEALTH = b.comment("The rescue may happen when the owner's health falls below this fraction of their maximum.")
                .defineInRange("emergencyRescueHealth", 0.3, 0.05, 0.75);
        DIFFICULTY_SCALING = b.comment("Cooldowns are shorter on Easy and longer on Hard.").define("difficultyScaling", true);
        EXTRA_VALUABLES = b.comment("Extra item ids the Item Finder treats as valuable, e.g. \"minecraft:iron_ingot\".")
                .defineList("extraValuableItems", List.of(), o -> o instanceof String);
        b.pop().push("evolution");
        XP_MULTIPLIER = b.comment("Multiplies all shadow experience. 2 = evolves twice as fast.")
                .defineInRange("xpMultiplier", 1.0, 0.1, 20.0);
        STAGE2_XP = b.comment("Experience needed to become an Awakened Shadow.").defineInRange("awakenedXp", 250, 1, 100000);
        STAGE3_XP = b.comment("Experience needed to become an Ancient Shadow.").defineInRange("ancientXp", 1000, 2, 1000000);
        b.pop();
        COMMON_SPEC = b.build();

        ForgeConfigSpec.Builder c = new ForgeConfigSpec.Builder();
        c.comment("Shadow Pet looks (this computer only).").push("visuals");
        PARTICLES = c.comment("Shadow particles: ALL, REDUCED or NONE. Shadow Marks always show a few.")
                .defineEnum("particles", Particles.ALL);
        OPACITY = c.comment("How solid the shadow looks: 0.3 = faint, 1 = solid.").defineInRange("opacity", 0.9, 0.3, 1.0);
        EYE_GLOW = c.comment("Brightness of the shadow's eyes and markings.").defineInRange("eyeGlow", 1.0, 0.0, 1.5);
        AURA = c.comment("The swirling aura of Awakened and Ancient shadows.").define("aura", true);
        HIDE_FIRST_PERSON_CLOSE = c.comment("Fade your own shadow when it stands right in front of your camera.")
                .define("fadeWhenClose", true);
        c.pop();
        CLIENT_SPEC = c.build();
    }

    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, COMMON_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC);
    }

    /** a cooldown in ticks for this world, scaled by its difficulty when that is turned on */
    public static int cooldownTicks(Level level, int seconds) {
        double f = 1.0;
        if (DIFFICULTY_SCALING.get()) {
            Difficulty d = level.getDifficulty();
            f = switch (d) { case PEACEFUL -> 0.5; case EASY -> 0.75; case NORMAL -> 1.0; case HARD -> 1.4; };
        }
        return (int) Math.round(seconds * 20 * f);
    }
}
