package com.krolasyon.beyblade.client;

public final class SpiritMotion {
    public static String select(String var0, boolean var1) {
        if (!var1) {
            return var0;
        } else {
            return switch (var0) {
                case "head" -> "night_head";
                case "segment" -> "night_segment";
                case "leg" -> "night_leg";
                case "tail" -> "night_tail";
                default -> var0;
            };
        }
    }

    static float sin(float var0) {
        return (float)Math.sin((double)var0);
    }

    public static float wave(float var0, int var1) {
        return switch (var1) {
            case 1 -> 1.21F * sin(var0 - 0.18F) + 0.14F * sin(2.0F * var0);
            case 2, 3 -> 1.16F * sin(var0 - 0.24F);
            case 4, 5, 28, 29 -> sin(var0 + 0.19F * sin(var0 - 0.65F));
            case 6, 7, 30, 31 -> 1.13F * sin(var0 - 0.35F) + 0.14F * sin(2.0F * var0);
            case 8 -> 1.14F * sin(var0 + 0.27F * sin(var0 - 0.7F));
            case 9 -> 1.24F * sin(var0 - 0.29F) + 0.13F * sin(2.0F * var0 - 0.8F);
            case 10 -> 1.43F * sin(var0 - 0.18F);
            default -> sin(var0);
            case 21 -> {
                float var2 = 0.5F + 0.5F * sin(var0);
                yield 2.0F * var2 * var2 * (3.0F - 2.0F * var2) - 1.0F;
            }
            case 22 -> sin(var0 + 0.27F * sin(2.0F * var0));
            case 23, 24 -> 1.29F * sin(var0 - 0.22F);
            case 25, 26, 27 -> 1.27F * sin(var0 - 0.46F) + 0.16F * sin(2.0F * var0);
        };
    }

    public static float jaw(float var0, float var1, boolean var2) {
        float var3 = sin(var1 * (var2 ? 0.52F : 0.37F));
        return Math.min(1.23F, Math.max(0.0F, var0) * (0.99F + 0.15F * var3) + 0.055F * (1.0F + var3));
    }

    public static float dragon(float var0, int var1, boolean var2) {
        if (var1 == 1) {
            return 1.08F * sin(var0 + 0.2F * sin(var0) + (var2 ? 0.41F : 0.0F));
        } else {
            return var1 == 2 ? sin(var0 - 0.23F) : (var2 ? 1.29F : 1.13F) * sin(var0 - 0.3F) + 0.22F * sin(2.0F * var0 + (var2 ? 0.6F : 0.0F));
        }
    }
}
