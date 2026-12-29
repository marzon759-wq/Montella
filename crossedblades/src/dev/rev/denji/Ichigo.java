package dev.rev.denji;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

final class Ichigo {
    static final String[] NAME = new String[]{
        "Kurosaki",
        "Shinigami",
        "Shikai",
        "Bankai",
        "Hollow Mask",
        "Vasto Lorde",
        "Dangai",
        "Mugetsu",
        "Fullbring",
        "Fullbring Bankai",
        "True Shikai",
        "Horn of Salvation",
        "True Bankai",
        "Horned Bankai"
    };
    static final int[] XP = new int[]{0, 0, 4, 12, 23, 36, 50, 68, 83, 100, 120, 145, 170, 200};
    static final int[] RGB = new int[]{
        16365164, 8973055, 3525631, 16726094, 16733009, 16730417, 8110079, 10787583, 7142571, 12601087, 6481407, 16736850, 16312236, 16724794
    };
    private static final double[] SPEED = new double[]{0.0, 0.18, 0.28, 0.54, 0.6, 0.66, 0.77, 0.7, 0.37, 0.57, 0.63, 0.71, 0.75, 0.8};
    private static final float[] POWER = new float[]{0.62F, 0.8F, 0.89F, 0.94F, 1.0F, 1.06F, 1.11F, 1.14F, 0.97F, 1.04F, 1.09F, 1.12F, 1.16F, 1.2F};
    private static final UUID SPEED_ID = UUID.fromString("12ae4b50-63c0-4dd4-b40a-f2d267052a92");

    private Ichigo() {
    }

    static boolean is(int var0) {
        return var0 >= 11 && var0 <= 24;
    }

    static boolean armed(int var0) {
        if (Sung.rig(var0)) {
            return true;
        } else if (Jin.is(var0)) {
            return true;
        } else {
            return Luffy.is(var0) ? true : var0 == 2 || var0 == 3 || is(var0) || Mirror.is(var0);
        }
    }

    static int color(int var0) {
        if (Sung.rig(var0)) {
            return Sung.color(var0);
        } else if (Jin.is(var0)) {
            return Jin.color(var0);
        } else if (Luffy.is(var0)) {
            return Luffy.color(var0);
        } else {
            return Mirror.is(var0) ? Mirror.color(var0) : (is(var0) ? RGB[var0 - 11] : 16740900);
        }
    }

    static String name(int var0) {
        if (Sung.rig(var0)) {
            return Sung.name(var0);
        } else if (Jin.is(var0)) {
            return Jin.name(var0);
        } else if (Luffy.is(var0)) {
            return Luffy.name(var0);
        } else {
            return Mirror.is(var0) ? Mirror.title(var0) : (is(var0) ? NAME[var0 - 11] : "Denji");
        }
    }

    static boolean hollow(int var0) {
        return var0 == 15 || var0 == 16 || var0 == 22 || var0 == 24;
    }

    static float multiplier(int var0) {
        if (Sung.is(var0)) {
            return Sung.power(var0);
        } else if (Jin.is(var0)) {
            return Jin.power(var0);
        } else if (Luffy.is(var0)) {
            return Luffy.power(var0);
        } else {
            return Mirror.is(var0) ? Mirror.power(var0) : (is(var0) ? POWER[var0 - 11] : (var0 == 3 ? 1.23F : 1.0F));
        }
    }

    static double speed(int var0) {
        if (Sung.is(var0)) {
            return Sung.speed(var0);
        } else if (Jin.is(var0)) {
            return Jin.speed(var0);
        } else if (Luffy.is(var0)) {
            return Luffy.speed(var0);
        } else {
            return Mirror.is(var0) ? Mirror.speed(var0) : (is(var0) ? SPEED[var0 - 11] : (var0 == 3 ? 0.795 : 0.445));
        }
    }

    static AttributeModifier speedModifier(int var0) {
        return new AttributeModifier(SPEED_ID, "Crossed Blades / sprint", speed(var0), Operation.MULTIPLY_TOTAL);
    }

    static int required(int var0) {
        return var0 - 11;
    }

    static int unlocked(int var0) {
        int var1 = 24;

        while (var1 > 11 && required(var1) > var0) {
            var1--;
        }

        return var1;
    }

    static int cost(Denji.Move var0) {
        return switch (var0) {
            case OVERDRIVE -> 45;
            case GRIP -> 16;
            case PLUNGE -> 18;
            case SIGNATURE -> 22;
            case WAVE -> 14;
            case CROSS -> 24;
            case CERO -> 28;
            case BURST -> 18;
            case FLURRY -> 12;
            case ULTIMATE -> 60;
            default -> 0;
        };
    }

    static boolean allowed(int var0, Denji.Move var1) {
        return switch (var1) {
            case WAVE -> var0 >= 13 && var0 != 19;
            case CROSS -> var0 >= 21;
            case CERO -> hollow(var0);
            case BURST -> var0 >= 12;
            case FLURRY -> var0 >= 14;
            case ULTIMATE -> var0 == 18 || var0 >= 23;
            default -> true;
        };
    }

    static int cooldown(int var0, Denji.Move var1) {
        if (var1 == Denji.Move.SIGNATURE) {
            return Signature.cooldown(var0);
        } else if (var1 != Denji.Move.DASH) {
            if (var1.dodge()) {
                return var0 >= 14 ? 17 : 22;
            } else if (var1 == Denji.Move.FLURRY && var0 == 19) {
                return 54;
            } else if (var1 == Denji.Move.CERO && var0 == 16) {
                return 70;
            } else {
                return var1 == Denji.Move.WAVE && var0 == 13 ? 29 : var1.cooldown;
            }
        } else {
            return var0 < 12 ? 46 : (var0 < 14 ? 32 : (var0 != 17 && var0 < 21 ? 22 : 17));
        }
    }

    static CompoundTag progress(ServerPlayer var0) {
        CompoundTag var1 = var0.getPersistentData();
        if (!var1.contains("PlayerPersisted", 10)) {
            var1.put("PlayerPersisted", new CompoundTag());
        }

        return var1.getCompound("PlayerPersisted");
    }

    static int xp(ServerPlayer var0) {
        return Math.min(200, Math.max(0, progress(var0).getInt("CrossedBladesXP")));
    }

    static int mastery(ServerPlayer var0) {
        return Trials.rank(var0, 2);
    }

    static void earn(ServerPlayer var0, int var1) {
        if (!var0.isCreative() && var1 > 0) {
            int var2 = xp(var0);
            int var3 = Math.min(200, var2 + var1);
            if (var2 != var3) {
                progress(var0).putInt("CrossedBladesXP", var3);
            }
        }
    }

    static SoundEvent sound(int var0, String var1) {
        if (Sung.rig(var0)) {
            return Sung.effect(var1);
        } else if (Jin.is(var0)) {
            return Jin.effect(var1);
        } else if (Luffy.is(var0)) {
            return Luffy.effect(var1);
        } else if (var1.equals("signature")) {
            return Denji.sound("art_" + var0);
        } else {
            String var2 = var1;
            if (var1.equals("parry")) {
                var2 = "deflect";
            }

            if (var1.startsWith("dodge")) {
                var2 = "dodge";
            }

            if (var1.equals("shift") && is(var0)) {
                return Denji.sound("release_" + var0);
            } else {
                if (var1.equals("shift")) {
                    var2 = hollow(var0) ? "hollow" : (var0 != 14 && var0 != 18 && var0 != 20 && var0 != 23 ? "shift" : "bankai");
                }

                return Denji.sound("ichi_" + var2);
            }
        }
    }
}
