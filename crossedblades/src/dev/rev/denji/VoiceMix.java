package dev.rev.denji;

import java.util.Arrays;
import java.util.Comparator;
import java.util.ListIterator;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

final class VoiceMix {
    VoiceMix() {
    }

    static String[] extend(String[] var0) {
        String[] var1 = new String[]{
            "v6_a_ask",
            "v6_a_welcome",
            "v6_i_intro",
            "v6_i_true",
            "v6_i_resolve",
            "v6_i_rise",
            "v6_i_counter",
            "v6_i_stop",
            "v6_i_thanks",
            "v6_i_lastmoon",
            "v6_d_entry",
            "v6_d_groan",
            "v6_d_refuse"
        };
        String[] var2 = Arrays.copyOf(var0, var0.length + var1.length);
        System.arraycopy(var1, 0, var2, var0.length, var1.length);
        return var2;
    }

    static int length(String var0) {
        if (Luffy.isVoice(var0)) {
            return Luffy.length(var0);
        } else {
            return switch (var0) {
                case "aizen_voice_hypnosis" -> 65;
                case "aizen_voice_release" -> 15;
                case "aizen_voice_counter" -> 21;
                case "aizen_voice_dragons" -> 72;
                case "aizen_voice_coffin" -> 18;
                case "aizen_voice_pressure" -> 45;
                case "aizen_voice_evolve" -> 21;
                case "aizen_voice_seal" -> 22;
                case "aizen_voice_rods" -> 18;
                case "v6_a_ask" -> 32;
                case "v6_a_welcome" -> 17;
                case "aizen_voice_thunder" -> 15;
                case "aizen_voice_twin" -> 22;
                case "aizen_voice_fragor" -> 45;
                case "v6_i_intro" -> 54;
                case "v6_i_bankai" -> 20;
                case "v6_i_true" -> 56;
                case "v6_i_resolve" -> 70;
                case "v6_i_rise" -> 81;
                case "v6_i_counter" -> 29;
                case "v6_i_stop" -> 23;
                case "v6_i_thanks" -> 29;
                case "v6_i_lastmoon" -> 112;
                case "v6_i_moon" -> 37;
                case "v6_i_finish" -> 69;
                case "v6_i_wave" -> 38;
                case "v6_i_duel" -> 69;
                case "v6_i_cross" -> 41;
                case "v6_i_mugetsu" -> 27;
                case "v6_i_vasto" -> 44;
                case "v6_d_entry" -> 24;
                case "v6_d_groan" -> 19;
                case "v6_d_refuse" -> 40;
                case "v6_d_start" -> 59;
                case "v6_d_reply" -> 19;
                case "v6_d_counter" -> 15;
                case "v6_d_finish" -> 24;
                case "v6_d_wake" -> 50;
                case "v6_d_taunt" -> 34;
                default -> 0;
            };
        }
    }

    static int duration(String var0) {
        return length("v6_" + var0);
    }

    static String normal(int var0, String var1) {
        return switch (var1) {
            case "d_duel" -> "d_start";
            case "d_start" -> "d_entry";
            case "d_last" -> "d_refuse";
            case "d_evade" -> "d_groan";
            case "d_spin" -> "d_finish";
            case "i_reply" -> "i_stop";
            case "i_last" -> "i_rise";
            case "i_taunt" -> "i_counter";
            case "i_true" -> "i_true";
            case "i_hollow" -> var0 == 16 ? "i_vasto" : (var0 == 22 ? "i_stop" : "i_counter");
            case "i_shift" -> {
                switch (var0) {
                    case 12:
                        yield "i_intro";
                    case 13:
                    case 21:
                        yield "i_thanks";
                    case 14:
                    case 15:
                    case 16:
                    case 18:
                    case 20:
                    default:
                        yield "";
                    case 17:
                        yield "i_resolve";
                    case 19:
                        yield "i_stop";
                }
            }
            case "i_cero" -> var0 == 16 ? "i_vasto" : "i_stop";
            case "i_rey" -> "i_stop";
            case "i_burst" -> "i_counter";
            case "i_flurry" -> "i_stop";
            default -> var1;
        };
    }

    static boolean voice(String var0) {
        return Luffy.isVoice(var0)
            ? true
            : var0 != null && (var0.startsWith("v6_") || var0.startsWith("aizen_voice_") || var0.startsWith("v5_d_") || var0.startsWith("v5_i_"));
    }

    static SoundSource bus(Script.Ev var0) {
        return voice(var0.cue()) ? SoundSource.VOICE : SoundSource.PLAYERS;
    }

    static Vec3 source(Vec3 var0, Script.Ev var1, Vec3 var2) {
        return var1.kind() == Script.Kind.SOUND && voice(var1.cue()) ? var2 : var0;
    }

    static int hud(int var0, String var1) {
        return Math.max(24, length("aizen_voice_" + var1) + 5);
    }

    static void line(Script var0, int var1, String var2) {
        if (var1 >= 0 && var1 < var0.length && length(var2) > 0) {
            var0.events.add(new Script.Ev(var1, Script.Kind.SOUND, 1.0F, null, 0, var2));
        }
    }

    static void fx(Script var0, int var1, String var2, float var3) {
        if (var1 >= 0 && var1 < var0.length) {
            var0.events.add(new Script.Ev(var1, Script.Kind.SOUND, var3, null, 0, var2));
        }
    }

    static void score(Script var0) {
        if (!Luffy.is(var0.form) && var0.kind == 0) {
            int var1 = var0.form;
            ListIterator var2 = var0.events.listIterator();

            while (var2.hasNext()) {
                Script.Ev var3 = (Script.Ev)var2.next();
                if (var3.kind() == Script.Kind.SOUND) {
                    String var4 = var3.cue();
                    if (voice(var4)) {
                        var2.remove();
                    } else if (var1 == 3 && var4.equals("hook") && var3.t() > 40 && var3.t() < 45) {
                        var2.remove();
                    } else {
                        String var5 = var4;
                        if (var1 == 1 && var4.equals("ichi_hit")) {
                            var5 = "hit";
                        }

                        if (var1 >= 11 && var1 <= 24) {
                            var5 = switch (var4) {
                                case "hook" -> "ichi_lunge";
                                case "motor" -> "ichi_hollow";
                                case "rip" -> "ichi_flurry";
                                default -> var4;
                            };
                        }

                        if (!var5.equals(var4)) {
                            var2.set(new Script.Ev(var3.t(), var3.kind(), var3.power(), var3.at(), var3.arg(), var5));
                        }
                    }
                }
            }

            switch (var1) {
                case 1:
                    line(var0, 4, "v6_d_reply");
                    line(var0, 120, "v6_d_taunt");
                    line(var0, 251, "v6_d_entry");
                    break;
                case 2:
                    line(var0, 12, "v6_d_wake");
                    line(var0, 98, "v6_d_counter");
                    line(var0, 224, "v6_d_finish");
                    break;
                case 3:
                    line(var0, 19, "v6_d_finish");
                    line(var0, 153, "v6_d_wake");
                    fx(var0, 218, "rip", 0.94F);
                    fx(var0, 228, "v5_break", 0.83F);
                    fx(var0, 276, "motor", 0.84F);
                case 4:
                case 5:
                case 6:
                case 7:
                case 8:
                case 9:
                case 10:
                case 25:
                case 26:
                case 27:
                case 28:
                case 29:
                case 30:
                case 31:
                case 32:
                case 33:
                case 34:
                case 35:
                case 36:
                case 37:
                case 38:
                case 39:
                case 40:
                default:
                    break;
                case 11:
                    line(var0, 2, "v6_i_counter");
                    line(var0, 147, "v6_i_stop");
                    break;
                case 12:
                    line(var0, 1, "v6_i_intro");
                    line(var0, 111, "v6_i_stop");
                    break;
                case 13:
                    line(var0, 15, "v6_i_thanks");
                    line(var0, 144, "v6_i_wave");
                    break;
                case 14:
                    line(var0, 81, "v6_i_bankai");
                    break;
                case 15:
                    line(var0, 14, "v6_i_counter");
                    line(var0, 113, "v6_i_finish");
                    break;
                case 16:
                    line(var0, 158, "v6_i_vasto");
                    break;
                case 17:
                    line(var0, 3, "v6_i_resolve");
                    line(var0, 154, "v6_i_rise");
                    break;
                case 18:
                    line(var0, 1, "v6_i_lastmoon");
                    line(var0, 118, "v6_i_mugetsu");
                    break;
                case 19:
                    line(var0, 141, "v6_i_stop");
                    break;
                case 20:
                    line(var0, 4, "v6_i_bankai");
                    line(var0, 109, "v6_i_wave");
                    break;
                case 21:
                    line(var0, 137, "v6_i_cross");
                    break;
                case 22:
                    line(var0, 82, "v6_i_stop");
                    line(var0, 112, "v6_i_cross");
                    break;
                case 23:
                    line(var0, 103, "v6_i_true");
                    break;
                case 24:
                    line(var0, 3, "v6_i_bankai");
                    line(var0, 118, "v6_i_finish");
                    break;
                case 41:
                    line(var0, 4, "aizen_voice_hypnosis");
                    line(var0, 115, "aizen_voice_counter");
                    break;
                case 42:
                    line(var0, 3, "aizen_voice_release");
                    line(var0, 62, "aizen_voice_rods");
                    line(var0, 132, "aizen_voice_seal");
                    break;
                case 43:
                    line(var0, 2, "v6_a_ask");
                    line(var0, 83, "aizen_voice_coffin");
                    break;
                case 44:
                    line(var0, 5, "v6_a_welcome");
                    line(var0, 196, "aizen_voice_seal");
                    break;
                case 45:
                    line(var0, 4, "aizen_voice_evolve");
                    line(var0, 91, "aizen_voice_pressure");
                    break;
                case 46:
                    line(var0, 2, "aizen_voice_pressure");
                    line(var0, 170, "aizen_voice_counter");
                    break;
                case 47:
                    line(var0, 1, "aizen_voice_evolve");
                    line(var0, 110, "aizen_voice_coffin");
                    break;
                case 48:
                    line(var0, 4, "aizen_voice_seal");
                    line(var0, 143, "aizen_voice_fragor");

                    for (int var8 = 0; var8 < 5; var8++) {
                        fx(var0, 49 + 16 * var8, "aizen_pierce", 0.84F + 0.08F * (float)var8);
                    }
                    break;
                case 49:
                    line(var0, 24, "aizen_voice_dragons");
                    line(var0, 257, "aizen_voice_rods");
            }

            var0.events.sort(Comparator.comparingInt(Script.Ev::t));
        }
    }

    static float level(float var0, Script.Ev var1, Script var2) {
        if (voice(var1.cue())) {
            return 1.65F;
        } else {
            float var4 = 0.0F;

            for (Script.Ev var6 : var2.events) {
                if (var6.kind() == Script.Kind.SOUND && voice(var6.cue())) {
                    int var7 = var1.t() - var6.t();
                    int var8 = length(var6.cue());
                    if (var7 >= -8 && var7 < var8 + 5) {
                        var4 = Math.max(var4, Math.min(1.0F, Math.min((float)(var7 + 8) * 0.16F, (float)(var8 + 5 - var7) * 0.2F)));
                    }
                }
            }

            return var4 > 0.0F ? 1.0F - 0.55F * var4 : var0;
        }
    }
}
