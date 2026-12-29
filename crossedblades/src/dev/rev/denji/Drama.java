package dev.rev.denji;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.GameRules.Category;
import net.minecraft.world.level.GameRules.Key;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class Drama {
    private static Key<BooleanValue> extra;
    private static final Map<ServerLevel, List<Drama.Line>> stage = new WeakHashMap<>();
    private static final Map<LivingEntity, Long> cooldown = new WeakHashMap<>();
    private static final Map<LivingEntity, String> previous = new WeakHashMap<>();
    private static final Map<ServerLevel, Drama.Talk> talks = new WeakHashMap<>();

    private Drama() {
    }

    static void register() {
        if (extra == null) {
            extra = GameRules.register("denjiExtraVoices", Category.PLAYER, BooleanValue.create(false));
        }
    }

    private static String recording(int var0, String var1) {
        return VoiceMix.normal(var0, var1);
    }

    static int style(LivingEntity var0) {
        if (var0 instanceof Rival var2) {
            return var2.form();
        } else {
            return var0 instanceof ServerPlayer var1 ? Combat.current(var1) : 0;
        }
    }

    static void exchange(LivingEntity var0, LivingEntity var1, boolean var2) {
        if (var0.level() instanceof ServerLevel var3 && var1 != null && !var0.isSilent() && !var1.isSilent() && var1.isAlive() && var0.isAlive()) {
            int var15 = style(var0);
            int var5 = style(var1);
            if (!Luffy.exclude(var15) && !Luffy.exclude(var5)) {
                if (Ichigo.armed(var15) && Ichigo.armed(var5) && Ichigo.is(var15) != Ichigo.is(var5)) {
                    LivingEntity var6 = Ichigo.is(var15) ? var0 : var1;
                    LivingEntity var7 = var6 == var0 ? var1 : var0;
                    long var8 = var3.getGameTime();
                    Drama.Talk var10 = talks.computeIfAbsent(var3, var0x -> new Drama.Talk());
                    Drama.Pair var11 = new Drama.Pair(var7.getUUID(), var6.getUUID());
                    Map<Drama.Pair, Long> var12 = var2 ? var10.lastTaunt : var10.lastMeet;
                    if (var8 - var12.getOrDefault(var11, -10000L) >= (long)(var2 ? 500 : 900) && var10.queue.size() < 32) {
                        if (var2 && var8 - var10.lastMeet.getOrDefault(var11, -10000L) < 100L) {
                            return;
                        }

                        var12.put(var11, var8);
                        String var13 = Ichigo.is(var15) ? "i_" : "d_";
                        String var14 = Ichigo.is(var5) ? "i_" : "d_";
                        var10.queue.add(new Drama.Cue(var0.getUUID(), var1.getUUID(), var13 + (var2 ? "taunt" : "duel"), var8, var8 + 74L));
                        var10.queue.add(new Drama.Cue(var1.getUUID(), var0.getUUID(), var14 + (var2 ? "last" : "reply"), var8 + 24L, var8 + 150L));
                        return;
                    }

                    return;
                }

                return;
            }

            return;
        }
    }

    @SubscribeEvent
    public static void conversations(LevelTickEvent var0) {
        if (var0.phase == Phase.END && var0.level instanceof ServerLevel var1) {
            Drama.Talk var10 = talks.get(var1);
            if (var10 != null) {
                long var3 = var1.getGameTime();
                if (var3 % 300L == 0L) {
                    var10.lastMeet.values().removeIf(var2 -> var3 - var2 > 900L);
                    var10.lastTaunt.values().removeIf(var2 -> var3 - var2 > 500L);
                }

                Iterator var5 = var10.queue.iterator();

                while (var5.hasNext()) {
                    Drama.Cue var6 = (Drama.Cue)var5.next();
                    if (var3 >= var6.due()) {
                        if (var3 <= var6.end()) {
                            Entity var9 = var1.getEntity(var6.who());
                            if (var9 instanceof LivingEntity) {
                                LivingEntity var7 = (LivingEntity)var9;
                                var9 = var1.getEntity(var6.other());
                                if (var9 instanceof LivingEntity) {
                                    LivingEntity var8 = (LivingEntity)var9;
                                    if (var7.isAlive()
                                        && var8.isAlive()
                                        && !Mirror.is(style(var7))
                                        && !Mirror.is(style(var8))
                                        && Ichigo.armed(style(var7))
                                        && Ichigo.armed(style(var8))
                                        && Ichigo.is(style(var7)) == var6.line().startsWith("i_")
                                        && !(var7.distanceToSqr(var8) > 625.0)) {
                                        if (say(var1, var7, style(var7), var6.line(), true)) {
                                            var5.remove();
                                        }
                                        continue;
                                    }
                                }
                            }
                        }

                        var5.remove();
                    }
                }
            }
        }
    }

    static void start(LivingEntity var0, int var1, String var2) {
        if (!Luffy.exclude(var1) && var0.level() instanceof ServerLevel var3 && !var0.isSilent()) {
            boolean var10 = Ichigo.is(var1);

            String var5 = switch (var2) {
                case "awaken" -> "v5_awaken";
                case "clash" -> "v5_clash";
                default -> "";
            };
            if (!var5.isEmpty()) {
                var3.playSound(
                    null,
                    var0.getX(),
                    var0.getY(0.62),
                    var0.getZ(),
                    Denji.sound(var5),
                    SoundSource.PLAYERS,
                    var5.equals("v5_clash") ? 0.85F : 1.0F,
                    1.0F
                );
            }
            String var6 = switch (var2) {
                case "cb19_no_generic_execution" -> var10 ? "i_finish" : "d_finish";
                case "duel" -> var10 ? "i_duel" : "d_duel";
                case "awaken" -> "d_wake";
                case "transform" -> "d_start";
                case "shift" -> {
                    switch (var1) {
                        case 14:
                        case 20:
                            yield "i_bankai";
                        case 15:
                        case 16:
                        case 22:
                            yield "i_hollow";
                        case 17:
                        case 19:
                        case 21:
                        default:
                            yield "i_shift";
                        case 18:
                            yield "i_moon";
                        case 23:
                        case 24:
                            yield "i_true";
                    }
                }
                case "wave" -> "i_wave";
                case "cross" -> "i_cross";
                case "cero" -> var1 >= 22 ? "i_rey" : "i_cero";
                case "ultimate" -> var1 == 18 ? "i_mugetsu" : "i_wave";
                case "burst" -> "i_burst";
                case "flurry" -> "i_flurry";
                case "cyclone" -> "d_spin";
                case "dive" -> "d_dive";
                case "hook" -> "d_hook";
                case "rip" -> "d_rip";
                case "counter" -> var10 ? "i_counter" : "d_counter";
                case "smash" -> var10 ? "i_smash" : "d_smash";
                case "slash5" -> var10 ? "i_smash" : "d_charge";
                case "dash" -> var10 ? "i_dash" : "d_charge";
                case "dodge_left", "dodge_right" -> var10 ? "i_dash" : "d_evade";
                default -> "";
            };
            if (!var6.isEmpty()) {
                boolean var11 = switch (var2) {
                    case "shift", "cb19_no_generic_execution", "transform", "awaken", "ultimate", "duel", "cero", "cross", "wave" -> true;
                    default -> false;
                };
                long var12 = var3.getGameTime();
                if (var11 || cooldown.getOrDefault(var0, 0L) <= var12 && !var6.equals(previous.get(var0))) {
                    if (!var2.startsWith("dodge") && !var2.equals("dash") || !(var0.getRandom().nextFloat() > 0.32F)) {
                        say(var3, var0, var1, var6, false);
                    }
                }
            }
        }
    }

    private static boolean say(ServerLevel var0, LivingEntity var1, int var2, String var3, boolean var4) {
        long var5 = var0.getGameTime();
        Drama.Talk var7 = talks.get(var0);
        if (!var4 && var7 != null && var7.queue.stream().anyMatch(var1xx -> var1xx.who().equals(var1.getUUID()) || var1xx.other().equals(var1.getUUID()))) {
            return false;
        } else {
            List<Drama.Line> var8 = stage.computeIfAbsent(var0, var0x -> new ArrayList<>());
            var8.removeIf(var2x -> var5 >= var2x.until());
            if (var8.stream().anyMatch(var1xx -> var1xx.at().distanceToSqr(var1.position()) < 400.0)) {
                return false;
            } else {
                String var9 = recording(var2, var3);
                int var10 = Lines.clipDuration(var9);
                boolean var11 = var10 > 0;
                if (!var11) {
                    if (extra == null || !var0.getGameRules().getBoolean(extra)) {
                        return false;
                    }

                    var10 = Math.round((float)Lines.duration(var3) * (var2 == 3 ? 1.15F : 1.0F));
                }

                var8.add(new Drama.Line(var1.position(), var5 + (long)var10 + (long)(var4 ? 2 : 0)));
                cooldown.put(var1, var5 + (long)var10 + (long)(var1 instanceof Rival ? 48 : 29));
                previous.put(var1, var3);
                var0.playSound(
                    null,
                    var1.getX(),
                    var1.getY(0.81),
                    var1.getZ(),
                    Denji.sound(var11 ? "v6_" + var9 : "v5_" + var3),
                    SoundSource.VOICE,
                    var11 ? 1.65F : 1.48F,
                    !var11 && var2 == 3 ? 0.865F : 1.0F
                );
                return true;
            }
        }
    }

    private static record Cue(UUID who, UUID other, String line, long due, long end) {
    }

    private static record Line(Vec3 at, long until) {
    }

    private static record Pair(UUID first, UUID second) {
    }

    private static class Talk {
        final Map<Drama.Pair, Long> lastMeet = new HashMap<>();
        final Map<Drama.Pair, Long> lastTaunt = new HashMap<>();
        final List<Drama.Cue> queue = new ArrayList<>();

        private Talk() {
        }
    }
}
