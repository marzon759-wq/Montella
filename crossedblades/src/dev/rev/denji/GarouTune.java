package dev.rev.denji;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig.Type;

public final class GarouTune {
    private static final ForgeConfigSpec CLIENT;
    private static final ForgeConfigSpec COMMON;
    private static final IntValue LEVEL;
    private static final BooleanValue SHAKE;
    private static final BooleanValue FLASH;
    private static final DoubleValue EARTH;
    private static Integer level;
    private static Boolean shake;
    private static Boolean flash;

    private GarouTune() {
    }

    static void register() {
        ModLoadingContext.get().registerConfig(Type.CLIENT, CLIENT, "denji-client.toml");
        ModLoadingContext.get().registerConfig(Type.COMMON, COMMON, "denji-common.toml");
    }

    static int level() {
        return level != null ? level : (CLIENT.isLoaded() ? (Integer)LEVEL.get() : 2);
    }

    static float power() {
        return switch (level()) {
            case 0 -> 0.35F;
            case 1 -> 0.65F;
            case 2 -> 1.0F;
            default -> 1.5F;
        };
    }

    static boolean shake() {
        return shake != null ? shake : !CLIENT.isLoaded() || (Boolean)SHAKE.get();
    }

    static boolean flash() {
        return flash != null ? flash : !CLIENT.isLoaded() || (Boolean)FLASH.get();
    }

    static double earth() {
        return COMMON.isLoaded() ? (Double)EARTH.get() : 1.0;
    }

    static void turn(int which) {
        if (CLIENT.isLoaded()) {
            if (which == 0) {
                LEVEL.set(level = (level() + 1) % 4);
            }

            if (which == 1) {
                SHAKE.set(shake = !shake());
            }

            if (which == 2) {
                FLASH.set(flash = !flash());
            }

            CLIENT.save();
        }
    }

    static {
        Builder b = new Builder();
        b.push("garou");
        LEVEL = b.comment("Efekt kalitesi / effect quality: 0 dusuk-low, 1 orta-medium, 2 yuksek-high, 3 ultra").defineInRange("effects", 2, 0, 3);
        SHAKE = b.comment("Kamera sarsintisi / camera shake").define("shake", true);
        FLASH = b.comment("Vurus anindaki kontrast karesi / impact frame flash").define("flash", true);
        b.pop();
        CLIENT = b.build();
        b = new Builder();
        b.push("garou");
        EARTH = b.comment("Garou'nun cevre yikimi carpani / how much terrain Garou breaks: 0 = none, 1 = full").defineInRange("destruction", 1.0, 0.0, 1.0);
        b.pop();
        COMMON = b.build();
    }
}
