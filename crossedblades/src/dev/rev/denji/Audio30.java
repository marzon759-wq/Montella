package dev.rev.denji;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

final class Audio30 {
    private static final String[] STYLE = new String[]{"flow", "hunt", "claw", "spiral", "awake", "horn", "wing", "nova"};
    private static final String[] ARMY = new String[]{"igris", "beru", "bellion", "tank", "iron", "tusk"};
    private static final Map<LivingEntity, Audio30.Track> channels = Collections.synchronizedMap(new WeakHashMap<>());

    Audio30() {
    }

    private static Audio30.Track track(LivingEntity var0) {
        return channels.computeIfAbsent(var0, var0x -> new Audio30.Track());
    }

    private static boolean hunter(int var0) {
        return var0 >= 70 && var0 <= 82 && var0 != 80;
    }

    private static boolean garou(int var0) {
        return var0 >= 90 && var0 <= 97;
    }

    private static boolean owner(Combat var0, ServerPlayer var1) {
        return var0 != null
            && Combat.players.get(var1) == var0
            && !Garou.simulated(var0)
            && (var0.bound == 9 && garou(var0.form) || var0.bound == 7 && hunter(var0.form));
    }

    private static boolean say(ServerPlayer var0, String var1, boolean var2, int var3) {
        int var4 = AudioIndex.length(var1);
        if (var4 != 0 && var0.isAlive() && !var0.isSilent()) {
            Audio30.Track var5 = track(var0);
            int var6 = var0.tickCount;
            if (var6 < var5.last) {
                var5.speaking = var5.quiet = -1;
                var5.replay.clear();
            }

            if (var6 >= var5.speaking && (var2 || var6 >= var5.quiet) && var6 >= var5.replay.getOrDefault(var1, -1)) {
                var5.last = var6;
                var5.speaking = var6 + var4 + 3;
                var5.quiet = var5.speaking + (var2 ? 20 : 38);
                var5.replay.put(var1, var6 + var3);
                Luffy.at(var0, var1, var2 ? 1.2F : 1.07F, 1.0F);
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    static float mix(LivingEntity var0, String var1, float var2) {
        if (AudioIndex.voice(var1)) {
            return var2;
        } else {
            Audio30.Track var3 = channels.get(var0);
            return var3 != null && var0.tickCount < var3.speaking ? var2 * 0.56F : var2;
        }
    }

    static void lock(ServerPlayer var0) {
        Combat var1 = Combat.players.get(var0);
        if (owner(var1, var0) && var1.move == Denji.Move.IDLE && var1.lockId >= 0) {
            say(var0, var1.bound == 9 ? "garou_v_ahead" : "sung_v_hunt", false, 280);
        }
    }

    static void hurt(LivingEntity var0, float var1) {
        if (var0 instanceof ServerPlayer var2 && !(var1 < 4.0F) && !(var2.getHealth() <= var1)) {
            Combat var3 = Combat.players.get(var2);
            if (owner(var3, var2)
                && var3.move != Denji.Move.SHIFT
                && var3.move != Denji.Move.EXECUTION
                && var3.move != Denji.Move.ULTIMATE
                && var3.move != Denji.Move.SIGNATURE) {
                say(var2, var3.bound == 9 ? "garou_v_hurt" : "sung_v_hurt", false, 146);
                return;
            }

            return;
        }
    }

    static void finish(Combat var0, ServerPlayer var1) {
        if (owner(var0, var1) && hunter(var0.form)) {
            say(var1, "sung_v_finish", true, 72);
        }
    }

    static void begin(Combat var0, ServerPlayer var1, Denji.Move var2) {
        if (owner(var0, var1) && var0.move == var2 && var2 != Denji.Move.SHIFT) {
            if (garou(var0.form)) {
                if (var2 == Denji.Move.SIGNATURE && Garou.mem(var0).clone != null) {
                    say(var1, "garou_v_feed", true, 84);
                } else if (var2 == Denji.Move.GRIP) {
                    say(var1, "garou_v_prey", false, 171);
                } else if (var2 == Denji.Move.COUNTER) {
                    say(var1, "garou_v_counter", false, 138);
                } else if (var2 == Denji.Move.PARRY) {
                    say(var1, "garou_v_taunt", false, 180);
                } else if (var2 != Denji.Move.DODGE_LEFT && var2 != Denji.Move.DODGE_RIGHT) {
                    if (var2 != Denji.Move.LUNGE && (var2 != Denji.Move.DASH || var0.lockId < 0)) {
                        if (var2 == Denji.Move.BURST && var0.form >= 94) {
                            say(var1, "garou_v_threat", false, 310);
                        }
                    } else {
                        say(var1, "garou_v_hunt", false, 148);
                    }
                } else {
                    say(var1, "garou_v_evade", false, 240);
                }
            } else if (var2 == Denji.Move.COUNTER) {
                say(var1, "sung_v_now", false, 92);
            } else if ((var2 != Denji.Move.DASH || var0.lockId < 0) && (var2 != Denji.Move.SIGNATURE || var0.form >= 74)) {
                if (var2 == Denji.Move.LUNGE || var2 == Denji.Move.GRIP) {
                    say(var1, "sung_v_there", false, 119);
                }
            } else {
                say(var1, var2 == Denji.Move.DASH ? "sung_v_dash" : "sung_v_go", false, 145);
            }
        }
    }

    static void frame(Combat var0, ServerPlayer var1, int var2) {
        if (owner(var0, var1) && var2 >= 1) {
            Denji.Move var3 = var0.move;
            int var4 = var0.form;
            if (hunter(var4)) {
                if (var3 == Denji.Move.SHIFT && var2 == 16) {
                    say(
                        var1,
                        var4 == 70 ? "sung_v_intro" : (var4 != 71 && var4 != 77 && var4 != 79 && var4 != 81 ? "sung_v_fight" : "sung_v_growth"),
                        true,
                        var4 == 70 ? 380 : 220
                    );
                }

                if (var3 == Denji.Move.FLURRY && var2 == 3) {
                    say(var1, "sung_v_combo", false, 128);
                }

                if (var3 == Denji.Move.WAVE && var2 == 4) {
                    say(var1, "sung_v_there", false, 125);
                }

                if (var3 == Denji.Move.ULTIMATE && var4 < 74 && var2 == 5) {
                    say(var1, "sung_v_go", true, 75);
                }

                if (var3 == Denji.Move.EXECUTION && var2 == 3) {
                    finish(var0, var1);
                }
            } else {
                boolean var5 = var1.getHealth() <= var1.getMaxHealth() * 0.3F;
                if (var3 == Denji.Move.SHIFT && garou(var0.target)) {
                    int var10 = var0.target;
                    int var7 = GarouArt.REVEAL[var10 - 90];
                    int var8 = var10 == 90 ? 10 : (var10 != 94 && var10 != 97 ? 16 : 19);
                    if (var2 == Math.max(1, var7 - var8)) {
                        String var10000;
                        if (var10 == 90) {
                            var10000 = "hero";
                        } else if (var5) {
                            var10000 = "struggle";
                        } else {
                            switch (var10) {
                                case 91:
                                    var10000 = "angry";
                                    break;
                                case 92:
                                case 96:
                                    var10000 = "roar";
                                    break;
                                case 93:
                                    var10000 = "feed";
                                    break;
                                case 94:
                                default:
                                    var10000 = "strongest";
                                    break;
                                case 95:
                                    var10000 = "effort";
                            }
                        }

                        say(var1, "garou_v_" + var10000, true, var10000.equals("roar") ? 184 : 103);
                    }
                } else if (var3 == Denji.Move.ULTIMATE || var3 == Denji.Move.EXECUTION || var3 == Denji.Move.SMASH) {
                    if (var2 == 1 && var5 && var3 != Denji.Move.SMASH) {
                        say(var1, "garou_v_struggle", true, 370);
                    }

                    int[] var6 = GarouArt.beats(var4, var3);
                    if (var6 != null && var6.length > 0 && var2 == Math.max(1, var6[var6.length - 1] - 7)) {
                        say(var1, "garou_v_effort", var3 != Denji.Move.SMASH, 85);
                    }
                }
            }
        }
    }

    static void summon(Combat var0, ServerPlayer var1, int var2) {
        if (owner(var0, var1) && var0.bound == 7 && var0.form >= 74) {
            say(var1, var2 == 83 ? "sung_v_igris" : (var2 == 88 ? "sung_v_tusk" : (var2 == 0 ? "sung_v_arise" : "sung_v_summon")), true, 31);
        }
    }

    static void exchange(ServerPlayer var0) {
        Combat var1 = Combat.players.get(var0);
        if (owner(var1, var0) && var1.bound == 7 && var1.form >= 74) {
            say(var0, "sung_v_exchange", true, 45);
        }
    }

    static void order(Combat var0, ServerPlayer var1) {
        if (owner(var0, var1) && var0.bound == 7 && var0.form >= 74) {
            say(var1, "sung_v_now", true, 48);
        }
    }

    static String fallback(String var0, int var1, boolean var2) {
        if (Mori.is(var1)) {
            return MoriSounds.fallback(var2);
        } else if (garou(var1)) {
            return "g30_" + STYLE[var1 - 90] + (var2 ? "_impact_heavy" : "_hit");
        } else if (var1 >= 83 && var1 <= 88) {
            return "army_" + ARMY[var1 - 83] + "_hit";
        } else if (var1 >= 60 && var1 <= 62) {
            return var2 ? "jin_crash" : "jin_hilt";
        } else {
            return switch (var1) {
                case 63 -> var2 ? "wang_flick" : "wang_tap";
                case 64 -> var2 ? "wang_heavy" : "wang_hit";
                case 65 -> "wang_woodhit";
                case 66 -> var2 ? "wang_bones" : "wang_hit2";
                case 67 -> "wang_steelhit";
                case 68 -> var2 ? "wang_cutspace" : "wang_hit2";
                default -> var0;
            };
        }
    }

    static void contact(Combat var0, LivingEntity var1, int var2) {
        int var3 = var0.form;
        boolean var4 = var2 >= 3;
        Audio30.Track var5 = track(var1);
        int var6 = var1.tickCount;
        int var7 = var6 - var5.previousHit;
        if (var7 != 0 || var4) {
            var5.previousHit = var6;
            float var8 = var4 ? 0.95F : (var2 >= 2 ? 0.82F : 0.71F);
            if (!var4 && var7 >= 0 && var7 <= 3) {
                var8 *= 0.73F;
            }

            float var9 = (var3 == 95 ? 0.88F : (var3 == 94 ? 1.04F : 1.0F)) + 0.021F * (float)(++var5.drum * 3 % 5 - 2);
            Luffy.at(var1, fallback(var4 ? "garou_blow" : "garou_jab", var3, var4), var8, var9);
        }
    }

    static void jin(Combat var0, ServerPlayer var1, LivingEntity var2, int var3) {
        if (var0.lastImpact != var1.tickCount && !Combat.defending(var2, var1)) {
            var0.lastImpact = var1.tickCount;
            Luffy.at(var2, var3 >= 3 ? "jin_crash" : "jin_hilt", var3 >= 3 ? 0.94F : 0.82F, 0.93F + 0.035F * (float)(var0.age % 5));
        }
    }

    static void shadow(LivingEntity var0, String var1, float var2, float var3, int var4) {
        if (var4 >= 83 && var4 <= 88) {
            boolean var5 = var1.equals("sung_hit") || var1.equals("sung_impact_heavy") || var1.equals("sung_pierce");
            boolean var6 = var1.equals("sung_crash")
                || var1.equals("sung_storm")
                || var1.equals("sung_gate")
                || var1.equals("sung_guard")
                || var1.equals("sung_system") && var4 == 84
                || var1.equals("sung_swift") && var4 == 83
                || var1.equals("sung_pierce") && var4 == 83;
            Audio30.Track var7 = track(var0);
            if (var6 && var0.tickCount - var7.previousSpecial < 9) {
                var6 = false;
            }

            if (var6) {
                var7.previousSpecial = var0.tickCount;
            }

            float var8 = var6 ? Math.min(0.71F, var2 * 1.08F) : (var5 ? Math.min(0.65F, var2 * 1.33F) : var2 * 0.96F);
            String var9 = "army_" + ARMY[var4 - 83] + (var6 ? "_special" : (var5 ? "_hit" : "_swing"));
            Luffy.at(var0, var9, var8, Math.max(0.84F, Math.min(1.22F, 0.55F + 0.45F * var3)));
        } else {
            Luffy.at(var0, var1, var2, var3);
        }
    }

    static final class Track {
        int speaking = -1;
        int quiet = -1;
        int last = -1;
        int previousHit = -100;
        int drum;
        int previousSpecial = -100;
        final Map<String, Integer> replay = new HashMap<>();

        Track() {
        }
    }
}
