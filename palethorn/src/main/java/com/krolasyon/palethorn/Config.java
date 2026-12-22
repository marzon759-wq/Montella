package com.krolasyon.palethorn;

import net.minecraftforge.common.ForgeConfigSpec;

public final class Config {
    private Config() {}

    public static final ForgeConfigSpec COMMON_SPEC, CLIENT_SPEC;
    public static final ForgeConfigSpec.DoubleValue HEALTH, DAMAGE, HEARING, SPAWN_CHANCE;
    public static final ForgeConfigSpec.IntValue FIRST_NIGHT;
    public static final ForgeConfigSpec.BooleanValue SPAWNS, STALKS, IMPALES, BREAKS_DOORS, SHEEN;
    public static final ForgeConfigSpec.IntValue DETAIL_DISTANCE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("palethorn");
        HEALTH = b.comment("Health of a newly spawned Palethorn").defineInRange("health", 160.0, 1.0, 1024.0);
        DAMAGE = b.comment("Multiplier on all damage it deals").defineInRange("damage", 1.0, 0.0, 20.0);
        HEARING = b.comment("Multiplier on how far it feels footsteps").defineInRange("hearing", 1.0, 0.1, 4.0);
        STALKS = b.comment("It follows its prey from a distance before it attacks").define("stalks", true);
        IMPALES = b.comment("It can lift its prey on a blade").define("impales", true);
        BREAKS_DOORS = b.comment("It breaks wooden doors while hunting (also needs mobGriefing)").define("breaksDoors", true);
        b.pop().push("spawning");
        SPAWNS = b.comment("Spawn naturally at night").define("enabled", true);
        SPAWN_CHANCE = b.comment("Chance that a spawn attempt goes through; lower is rarer").defineInRange("chance", 0.25, 0.0, 1.0);
        FIRST_NIGHT = b.comment("Do not spawn before this many days have passed").defineInRange("firstNight", 2, 0, 1000);
        b.pop();
        COMMON_SPEC = b.build();
        b = new ForgeConfigSpec.Builder();
        SHEEN = b.comment("Moving highlights on the wet blades and flesh. Turn off if a shader pack draws them wrong").define("sheen", true);
        DETAIL_DISTANCE = b.comment("Beyond this many blocks the simpler model is drawn").defineInRange("detailDistance", 28, 0, 128);
        CLIENT_SPEC = b.build();
    }
}
