package dev.rev.denji;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

final class AizenCues {
    static final String[] FX = new String[]{
        "veil",
        "unsheathe",
        "step",
        "pressure",
        "seal",
        "coffin",
        "dragons",
        "fragor",
        "slash1",
        "slash2",
        "slash3",
        "slash4",
        "slash5",
        "hit",
        "impact_heavy",
        "guard",
        "deflect",
        "counter",
        "dodge",
        "lunge",
        "smash",
        "flurry",
        "ray",
        "cut",
        "thrust",
        "field",
        "doubles",
        "binding",
        "pull",
        "flash",
        "hypnosis",
        "pierce",
        "collapse"
    };
    static final String[] VOICES = new String[]{
        "release", "evolve", "hypnosis", "coffin", "fragor", "dragons", "seal", "pressure", "thunder", "counter", "rods", "twin"
    };

    AizenCues() {
    }

    static String attack(int var0, String var1) {
        return switch (var1) {
            case "parry", "guard" -> "guard";
            case "dash" -> "step";
            case "shift" -> "unsheathe";
            case "ultimate" -> var0 != 41 && var0 != 42 ? "pressure" : "hypnosis";
            case "signature" -> {
                switch (var0) {
                    case 42:
                    case 47:
                        yield "flash";
                    case 43:
                    case 48:
                        yield "pressure";
                    case 44:
                    case 45:
                        yield "binding";
                    case 46:
                        yield "ray";
                    default:
                        yield "veil";
                }
            }
            case "wave" -> {
                switch (var0) {
                    case 41:
                    case 44:
                        yield "ray";
                    case 42:
                        yield "cut";
                    case 43:
                    case 45:
                    case 47:
                    default:
                        yield "field";
                    case 46:
                    case 48:
                        yield "fragor";
                    case 49:
                        yield "seal";
                }
            }
            case "cross", "cero" -> "thrust";
            case "burst" -> {
                switch (var0) {
                    case 41:
                    case 45:
                        yield "binding";
                    case 42:
                        yield "doubles";
                    case 43:
                    case 48:
                    case 49:
                        yield "pull";
                    case 44:
                        yield "seal";
                    case 46:
                        yield "fragor";
                    case 47:
                    default:
                        yield "field";
                }
            }
            case "grip" -> "pull";
            case "hit", "impact_heavy", "deflect", "dodge", "counter", "lunge", "smash", "flurry", "slash1", "slash2", "slash3", "slash4", "slash5" -> var1;
            default -> null;
        };
    }

    static void emit(ServerPlayer var0, String var1, float var2, float var3) {
        var0.level().playSound(null, var0.getX(), var0.getY(0.7), var0.getZ(), Denji.sound("aizen_" + var1), SoundSource.PLAYERS, var2, var3);
    }

    static void beat(ServerPlayer var0, int var1, Denji.Move var2, int var3, int var4) {
        if (var2 == Denji.Move.SHIFT) {
            if (var4 == 14) {
                emit(var0, var3 <= 44 ? "veil" : "pressure", 0.69F, 1.08F);
            }

            if (var4 == 25) {
                emit(var0, var3 == 48 ? "fragor" : (var3 < 45 ? "step" : "seal"), 0.82F, var3 == 49 ? 0.76F : 1.08F);
            }
        } else if (var2 == Denji.Move.ULTIMATE) {
            int var5 = switch (var1) {
                case 41, 42 -> 10;
                case 43, 47 -> 10;
                default -> 14;
                case 48 -> 15;
                case 49 -> 9;
            };
            if (var4 == var5) {
                emit(var0, switch (var1) {
                    case 41, 42 -> "step";
                    case 43, 47 -> "coffin";
                    case 44 -> "seal";
                    case 45 -> "pressure";
                    default -> "fragor";
                    case 49 -> "dragons";
                }, 1.16F, var1 == 47 ? 0.74F : (var1 == 46 ? 1.35F : 1.0F));
            }

            if (var4 == 26 && var1 == 48) {
                emit(var0, "pressure", 0.86F, 0.87F);
            }

            if (var1 == 49 && var4 >= 18 && var4 <= 34 && (var4 - 18) % 4 == 0) {
                emit(var0, "pierce", 0.53F, 0.87F + (float)(var4 - 18) * 0.018F);
            }
        } else if (var2 == Denji.Move.SIGNATURE && var4 == 9) {
            emit(var0, switch (var1) {
                case 41, 49 -> "step";
                case 42 -> "veil";
                default -> "pressure";
                case 44, 45 -> "seal";
                case 46, 48 -> "fragor";
            }, 0.79F, var1 == 46 ? 1.32F : 1.0F);
        }
    }
}
