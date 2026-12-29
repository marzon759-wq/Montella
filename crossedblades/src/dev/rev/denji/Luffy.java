package dev.rev.denji;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.registries.RegistryObject;

final class Luffy {
    static final int[] RGB = new int[]{16757831, 16734020, 16741768, 16758631, 9991935, 16335189, 12946175, 16724058, 12054015, 16768904};
    static final String[] FIN = new String[]{
        "East Blue Storm",
        "Grizzly Magnum",
        "Jet Gatling",
        "Gigant Axe",
        "Nightmare Storm",
        "King Kong Gun",
        "Cannonball",
        "King Cobra",
        "Dawn Cymbal",
        "Bajrang Gun"
    };
    static final String[] SHIFT = new String[]{"hey", "intro", "second", "third", "laugh", "boundname", "fourth", "snake", "fifth", "joy"};
    static final Map<ServerPlayer, Integer> busy = new WeakHashMap<>();
    static final Map<ServerPlayer, Luffy.Pending> waiting = new WeakHashMap<>();
    static RegistryObject<Item> HAT;

    Luffy() {
    }

    static void spoken(ServerPlayer var0, Combat var1, String var2, int var3) {
        if (var0.tickCount >= busy.getOrDefault(var0, -1)) {
            say(var0, var2);
        } else if (var2 != null) {
            waiting.put(var0, new Luffy.Pending(var1.move, var1.form, var2, var0.tickCount + var3));
        }
    }

    static boolean specialParry(Combat var0) {
        if (Sung.is(var0.form)) {
            return false;
        } else if (Jin.is(var0.form)) {
            return false;
        } else {
            return is(var0.form) ? var0.form == 54 || var0.form == 56 : var0.mirror();
        }
    }

    static void armor(LivingHurtEvent var0) {
        if (var0.getEntity() instanceof ServerPlayer var1 && var0.getSource().getEntity() instanceof LivingEntity) {
            Combat var3 = Combat.players.get(var1);
            if (var3 != null && var3.bound == 5 && var3.form == 56 && !Saga.busy(var1)) {
                var0.setAmount(var0.getAmount() * 0.87F);
            }
        }
    }

    static boolean is(int var0) {
        return var0 >= 50 && var0 <= 59;
    }

    static boolean zero(int var0) {
        return var0 == 0;
    }

    static boolean exclude(int var0) {
        if (Sung.rig(var0)) {
            return true;
        } else {
            return Jin.is(var0) ? true : is(var0) || Mirror.is(var0);
        }
    }

    static void register() {
        HAT = Relics.ITEMS.register("straw_hat", () -> new Relics.Relic("straw_hat", ChatFormatting.GOLD));
    }

    static void tab(BuildCreativeModeTabContentsEvent var0) {
        var0.accept(HAT);
    }

    static boolean holding(Player var0) {
        return var0 != null && var0.isAlive() && !var0.isSpectator() && !var0.isRemoved() && var0.getMainHandItem().is((Item)HAT.get());
    }

    static String name(int var0) {
        return Component.translatable("luffy.form." + var0).getString();
    }

    static String label(int var0, Denji.Move var1) {
        return Component.translatable("luffy." + var0 + "." + var1.clip).getString();
    }

    static int color(int var0) {
        return RGB[var0 - 50];
    }

    static float power(int var0) {
        return switch (var0) {
            case 50 -> 0.9F;
            default -> 1.0F;
            case 52 -> 0.96F;
            case 53, 54, 56 -> 1.11F;
            case 55 -> 1.14F;
            case 58 -> 1.13F;
            case 59 -> 1.2F;
        };
    }

    static double speed(int var0) {
        return switch (var0) {
            case 50 -> 0.35;
            case 51 -> 0.49;
            case 52 -> 0.92;
            case 53, 56 -> 0.28;
            case 54 -> 0.38;
            case 55 -> 0.69;
            case 57 -> 0.98;
            case 58 -> 0.84;
            default -> 0.46;
        };
    }

    static int cost(int var0, Denji.Move var1) {
        return var1 == Denji.Move.ULTIMATE ? (var0 >= 58 ? 54 : 45) : (var1 == Denji.Move.SIGNATURE ? 20 : (var1 == Denji.Move.LUNGE ? 6 : Mirror.cost(var1)));
    }

    static int cooldown(int var0, Denji.Move var1) {
        int var2 = var1 == Denji.Move.SIGNATURE
            ? 103
            : (
                var1 == Denji.Move.DASH
                    ? 35
                    : (
                        var1 == Denji.Move.LUNGE
                            ? 26
                            : (var1 == Denji.Move.FLURRY ? 68 : (var1 == Denji.Move.ULTIMATE ? 205 : (var1.dodge() ? 22 : var1.cooldown)))
                    )
            );
        return var2 * (var0 != 52 && var0 != 57 ? (var0 != 56 && var0 != 59 ? 100 : 112) : 82) / 100;
    }

    static int xp(ServerPlayer var0) {
        return Math.max(0, Math.min(9999, Ichigo.progress(var0).getInt("StrawHatHits")));
    }

    static void earn(ServerPlayer var0, int var1) {
        Ichigo.progress(var0).putInt("StrawHatHits", Math.min(9999, xp(var0) + var1));
    }

    static void activate(Combat var0, ServerPlayer var1) {
        if (Combat.knows(var1, 5) && !var1.isPassenger() && !var1.isFallFlying()) {
            var0.clearAction();
            var0.bound = 5;
            var0.lastSwitch = var1.tickCount;
            var0.energy = Math.max(50, var0.energy);
            shift(var0, var1, Trials.open(var1, 51) ? 51 : 50);
        }
    }

    static boolean change(ServerPlayer var0, Denji.Key var1) {
        Combat var2 = Combat.players.get(var0);
        if (var2 != null && var2.bound == 5 && is(var2.form)) {
            int var3 = var1 == Denji.Key.START
                ? 50 + (var2.form - 49) % 10
                : (
                    var1 == Denji.Key.BACK
                        ? 50 + (var2.form - 41) % 10
                        : (
                            var1.ordinal() >= Denji.Key.FORM_11.ordinal() && var1.ordinal() <= Denji.Key.FORM_20.ordinal()
                                ? 50 + var1.ordinal() - Denji.Key.FORM_11.ordinal()
                                : 0
                        )
                );
            if (var3 == 0) {
                return false;
            } else {
                if (var3 != var2.form
                    && var2.move == Denji.Move.IDLE
                    && var0.isAlive()
                    && !var0.isSpectator()
                    && !var0.isRemoved()
                    && !var0.isSleeping()
                    && !var0.isPassenger()
                    && !var0.isFallFlying()
                    && var0.tickCount >= var2.parriedUntil
                    && var2.thrownAt < 0
                    && !Saga.busy(var0)
                    && Combat.knows(var0, 5)) {
                    shift(var2, var0, var3);
                }

                return true;
            }
        } else {
            return false;
        }
    }

    static void shift(Combat var0, ServerPlayer var1, int var2) {
        var0.form = var2;
        var0.nextForm = var2;
        var0.chain = 0;
        var0.lastSwitch = var1.tickCount;
        var0.counterUntil = -1;
        var0.sprint(var1);
        var0.begin(var1, Denji.Move.SHIFT);
    }

    static void patterns(Finale.Pattern[] var0) {
        for (int var1 = 0; var1 < 10; var1++) {
            var0[var1 + 50] = new Finale.Pattern(
                RGB[var1],
                var1 >= 8 ? 12.0 : 9.0,
                3.2 + (double)var1 * 0.14,
                (float)(32 + var1),
                1.4 + (double)var1 * 0.07,
                new Finale.Shape[]{
                    Finale.Shape.FAN,
                    Finale.Shape.CROSS,
                    Finale.Shape.LINE,
                    Finale.Shape.CRATER,
                    Finale.Shape.RING,
                    Finale.Shape.LINE,
                    Finale.Shape.SOLO,
                    Finale.Shape.STAR,
                    Finale.Shape.RING,
                    Finale.Shape.CRATER
                }[var1],
                Kata.plan(var1 + 50).hands,
                "lf_air",
                "lf_rubber",
                "lf_hammer",
                Kata.plan(var1 + 50).beats
            );
        }
    }

    static String[] append(String[] var0) {
        String[] var1 = StrawSounds.NAMES;
        String[] var2 = Arrays.copyOf(var0, var0.length + var1.length);
        System.arraycopy(var1, 0, var2, var0.length, var1.length);
        return var2;
    }

    static boolean isVoice(String var0) {
        return MoriSounds.has(var0) ? true : var0 != null && var0.startsWith("lf_v_") || AudioIndex.voice(var0);
    }

    static int length(String var0) {
        return StrawSounds.ticks(var0) | AudioIndex.length(var0);
    }

    static String choose(String var0) {
        return switch (var0) {
            case "deflect", "parry", "counter", "hit" -> "lf_punch";
            case "impact_heavy", "smash" -> "lf_hammer";
            case "grip", "wave", "cross", "lunge", "hook", "ultimate", "signature" -> "lf_rubber";
            case "flurry", "burst" -> "lf_barrage";
            case "shift" -> "lf_inflate";
            default -> "lf_air";
        };
    }

    static SoundEvent effect(String var0) {
        return Denji.sound(choose(var0));
    }

    static void at(LivingEntity var0, String var1, float var2, float var3) {
        var2 = Audio30.mix(var0, var1, var2);
        if (!var0.isSilent()) {
            var0.level()
                .playSound(
                    null,
                    var0.getX(),
                    var0.getY(0.62),
                    var0.getZ(),
                    Denji.sound(var1),
                    isVoice(var1) ? SoundSource.VOICE : SoundSource.PLAYERS,
                    var2,
                    var3
                );
        }
    }

    static void say(ServerPlayer var0, String var1) {
        if (var1 != null && var0.tickCount >= busy.getOrDefault(var0, -1)) {
            String var2 = "lf_v_" + var1;
            int var3 = length(var2);
            if (var3 >= 1) {
                at(var0, var2, 1.35F, 1.0F);
                busy.put(var0, var0.tickCount + var3 + 4);
            }
        }
    }

    static boolean sound(ServerPlayer var0, String var1, float var2) {
        Combat var3 = Combat.players.get(var0);
        if (var3 == null || !is(var3.form)) {
            return false;
        } else if (var1.equals("shift")) {
            return true;
        } else {
            String var4 = choose(var1);
            if (var1.equals("smash")) {
                var4 = "lf_air";
            }

            if (var1.equals("flurry") || var1.equals("burst")) {
                var4 = "lf_rubber";
            }

            if (var1.equals("dash") && (var3.form == 55 || var3.form >= 58)) {
                var4 = "lf_bounce";
            }

            at(var0, var4, var2 * (var4.equals("lf_air") ? 0.48F : 0.61F), var3.form == 59 ? 0.78F : (var3.form != 52 && var3.form != 57 ? 1.0F : 1.17F));
            return true;
        }
    }

    static void began(Combat var0, ServerPlayer var1, Denji.Move var2) {
        if (is(var0.form)) {
            int var3 = var0.form;
            waiting.remove(var1);
            switch (var2) {
                case SHIFT:
                    spoken(var1, var0, SHIFT[var3 - 50], 34);

                    at(var1, switch (var3) {
                        case 52, 57 -> "lf_steam";
                        case 53, 55, 56 -> "lf_inflate";
                        default -> "lf_air";
                        case 58, 59 -> "lf_spring";
                    }, 0.39F, 1.0F);
                    break;
                case LUNGE:
                    spoken(var1, var0, var3 == 57 ? "culverin" : (var3 <= 52 ? "pistol" : null), 9);
                    break;
                case PARRY:
                    say(var1, "parry");
                    break;
                case WAVE:
                    if (var3 == 50) {
                        say(var1, "rifle");
                    }
                    break;
                case CROSS:
                    if (var3 == 50 || var3 == 51 || var3 == 52) {
                        say(var1, "bazooka");
                    }
                    break;
                case SIGNATURE:
                    if (var3 == 56 || var3 == 54) {
                        at(var1, "lf_bounce", 0.47F, 0.88F);
                    }
                    break;
                case DASH:
                    var0.launch(var1, 1.04 + speed(var3) * 0.81, var3 != 55 && var3 < 58 ? 0.06 : 0.26);
                    break;
                case ULTIMATE:
                    if (var3 == 58) {
                        say(var1, "joy");
                    } else if (var3 == 57) {
                        say(var1, "culverin");
                    } else if (var3 == 50 || var3 == 52 || var3 == 54) {
                        say(var1, "gatling");
                    } else if (var3 == 51 || var3 == 53 || var3 == 55 || var3 == 59) {
                        say(var1, "gomu");
                    }
            }
        }
    }

    static void impact(Combat var0, ServerPlayer var1, LivingEntity var2, int var3) {
        if (var0.lastImpact != var1.tickCount && !Combat.defending(var2, var1)) {
            var0.lastImpact = var1.tickCount;
            boolean var4 = var1.tickCount < busy.getOrDefault(var1, -1) || Saga.busy(var1);
            at(var2, var3 >= 3 ? "lf_hammer" : "lf_punch", var4 ? 0.42F : 0.85F, 0.9F + 0.045F * (float)(var0.age % 5));
        }
    }

    static boolean step(Combat var0, ServerPlayer var1, int var2) {
        if (!is(var0.form)) {
            return false;
        } else {
            int var3 = var0.form;
            Denji.Move var4 = var0.move;
            boolean var5 = var3 == 52 || var3 == 57;
            boolean var6 = var3 == 59;
            Luffy.Pending var7 = waiting.get(var1);
            if (var7 != null) {
                if (var7.move == var4 && var7.form == var3 && var1.tickCount <= var7.until) {
                    if (var1.tickCount >= busy.getOrDefault(var1, -1)) {
                        waiting.remove(var1);
                        say(var1, var7.key);
                    }
                } else {
                    waiting.remove(var1);
                }
            }

            if (var4 == Denji.Move.SHIFT) {
                if (var2 == 21 && var3 >= 54) {
                    at(var1, "cine_riser", 0.48F, 1.24F);
                }

                if (var2 == 32) {
                    at(var1, var3 >= 55 ? "cine_boom" : "lf_bounce", 0.65F, var3 == 59 ? 0.65F : 1.12F);
                    var0.ring(var1, var6 ? 3.7 : 1.8);
                }

                if (var2 == 41 && (var3 == 55 || var3 == 56 || var3 >= 58)) {
                    at(var1, "lf_steam", 0.39F, 1.24F);
                }

                return true;
            } else if (var4 == Denji.Move.EXECUTION) {
                return false;
            } else {
                if (var4 == Denji.Move.FLURRY && var2 == 3) {
                    if (var3 != 55 && var3 != 57) {
                        say(var1, "gatling");
                    }

                    at(var1, "lf_barrage", 0.55F, 1.17F);
                }

                if (var4 == Denji.Move.SIGNATURE && var2 == 6 && var5) {
                    var0.launch(var1, 1.26, 0.085);
                }

                if (var4 == Denji.Move.ULTIMATE && var2 == 12) {
                    at(var1, var3 >= 58 ? "lf_spring" : "cine_riser", 0.64F, 1.2F);
                    if (var3 == 55) {
                        var0.launch(var1, 0.39, 0.56);
                    }
                }

                if (var4 == Denji.Move.ULTIMATE && var2 == 19 && var3 == 55) {
                    var0.launch(var1, 1.25, -0.25);
                }

                if (var4 == Denji.Move.ULTIMATE && var2 == 24) {
                    at(var1, "cine_sonic", 0.76F, var6 ? 0.71F : 1.0F);
                }

                int var8 = Combat.contactTime(var4);
                if (!var4.clip.startsWith("slash") && var4 != Denji.Move.COUNTER) {
                    switch (var4) {
                        case LUNGE:
                            if (var2 == 6) {
                                punch(var0, var1, var3 == 57 ? 14.0 : (var6 ? 13.0 : 9.5), var3 == 57 ? 0.54 : 0.87, 12.0F, 0.68, 0);
                            }
                        case PARRY:
                        case SLASH3:
                        case SLASH4:
                        case SLASH5:
                        default:
                            break;
                        case WAVE:
                            if (var2 == 10) {
                                punch(
                                    var0,
                                    var1,
                                    var3 == 57 ? 16.0 : 10.5,
                                    var3 == 57 ? 0.46 : 0.75,
                                    var3 == 56 ? 14.0F : 16.0F,
                                    1.04,
                                    var3 != 51 && var3 != 52 && var3 != 55 ? 0 : 2
                                );
                            }
                            break;
                        case CROSS:
                            if (var2 == 12) {
                                punch(var0, var1, var6 ? 12.0 : 8.0, 0.57, 19.0F, var3 == 56 ? 2.15 : 1.59, 0);
                            }
                            break;
                        case SIGNATURE:
                            if (var2 == 11 && var3 != 58) {
                                if (var3 <= 51) {
                                    punch(var0, var1, 13.0, 0.74, 10.0F, 0.0, 3);
                                } else if (var5) {
                                    punch(var0, var1, 9.0, 0.5, 16.0F, 1.26, 0);
                                } else if (var3 != 56 && var3 != 54) {
                                    punch(var0, var1, var3 == 58 ? 7.1 : 5.6, var3 == 58 ? -1.0 : 0.21, 13.0F, 0.43, 4);
                                    if (var3 == 58) {
                                        at(var1, "lf_bounce", 0.7F, 0.93F);
                                        var0.launch(var1, 0.08, 0.74);
                                    }
                                } else {
                                    punch(var0, var1, 5.8, -1.1, 13.0F, 2.13, 0);
                                }
                            }
                            break;
                        case DASH:
                            if (var2 == 5 && (var3 == 55 || var3 == 56 || var3 == 59)) {
                                punch(var0, var1, 3.2, 0.16, 6.5F, 0.8, 0);
                            }
                            break;
                        case ULTIMATE:
                            boolean var10 = var3 == 50 || var3 == 52 || var3 == 54;
                            if (var10 && var2 >= 12 && var2 < 24 && var2 % 3 == 0) {
                                punch(var0, var1, 8.0, 0.51, 3.4F, 0.05, 0);
                            }

                            if (var2 == 24) {
                                punch(
                                    var0,
                                    var1,
                                    var3 == 57 ? 17.0 : (var6 ? 15.0 : 11.0),
                                    var3 != 58 && var3 != 54 ? (var3 == 57 ? 0.35 : 0.61) : -1.0,
                                    var10 ? 18.0F : 31.0F,
                                    !var6 && var3 != 56 ? 1.95 : 2.5,
                                    var3 == 58 ? 4 : 0
                                );
                                if (var3 == 59 || var3 == 53 || var3 == 55) {
                                    floor(var0, var1, var6 ? 2.75 : 1.65);
                                }

                                if (var3 == 58) {
                                    at(var1, "lf_spring", 0.8F, 0.8F);
                                }
                            }
                            break;
                        case SMASH:
                            if (var2 == 13) {
                                punch(var0, var1, var6 ? 7.2 : 5.1, 0.04, 20.0F, 1.45, 0);
                                floor(var0, var1, var6 ? 2.2 : 1.1);
                            }
                            break;
                        case GRIP:
                            if (var2 == 6) {
                                punch(var0, var1, 14.0, -1.0, 9.0F, 0.16, 1);
                            }
                            break;
                        case FLURRY:
                            if (var2 >= 4 && var2 <= 18 && (var2 & 1) == 0) {
                                punch(var0, var1, var3 == 57 ? 9.0 : (var6 ? 8.0 : 6.6), 0.54, var2 == 18 ? 6.5F : 2.15F, var2 == 18 ? 1.29 : 0.04, 0);
                            }
                            break;
                        case BURST:
                            if (var2 == 7 || var2 == 12 || var2 == 17) {
                                punch(var0, var1, var6 ? 7.0 : 5.5, -1.01, var2 == 17 ? 9.0F : 5.0F, var2 == 17 ? 1.28 : 0.04, 0);
                            }
                    }
                } else if (var2 == var8) {
                    float var10000;
                    if (var4 == Denji.Move.COUNTER) {
                        var10000 = 19.0F;
                    } else {
                        switch (var4) {
                            case SLASH3:
                                var10000 = 10.0F;
                                break;
                            case SLASH4:
                                var10000 = 9.0F;
                                break;
                            case SLASH5:
                                var10000 = 15.0F;
                                break;
                            default:
                                var10000 = 7.0F;
                        }
                    }

                    punch(var0, var1, var6 ? 6.8 : (var3 == 53 ? 5.6 : (var5 ? 4.9 : 4.3)), 0.26, var10000, var10000 >= 15.0F ? 1.39 : 0.13, 0);
                }

                return true;
            }
        }
    }

    static void floor(Combat var0, ServerPlayer var1, double var2) {
        if (Destruction.permitted(var1, var1.serverLevel()) && var1.onGround()) {
            Vec3 var4 = var1.position().add(var0.facing.scale(2.3)).add(0.0, -0.15, 0.0);
            Destruction.impact(var1, var4, new Vec3(0.0, -1.0, 0.0), var2);
        }
    }

    static void punch(Combat var0, ServerPlayer var1, double var2, double var4, float var6, double var7, int var9) {
        Vec3 var10 = Vec3.directionFromRotation(0.0F, var1.getYRot());
        int var11 = 0;
        ArrayList<LivingEntity> var12 = new ArrayList<>(var0.nearby(var1, var2));
        var12.sort(Comparator.comparingDouble(var2x -> var2x.getId() == var0.lockId ? -1.0 : var2x.distanceToSqr(var1)));

        for (LivingEntity var14 : var12) {
            Vec3 var15 = var14.position().subtract(var1.position());
            if (!(Math.abs(var15.y) > (var0.form == 59 ? 6.5 : 4.4))
                && (var9 != 1 || var14.getId() == var0.target)
                && (!(var15.lengthSqr() > 0.32) || !(var10.dot(var15.multiply(1.0, 0.0, 1.0).normalize()) < var4))
                && var0.hit(var1, var14, var6, var7)) {
                if (!Combat.defending(var14, var1)) {
                    if (var9 == 3) {
                        var14.setDeltaMovement(var15.normalize().scale(-Math.min(2.3, var15.length() * 0.24)).add(0.0, 0.27, 0.0));
                        var14.hurtMarked = true;
                    }

                    if (var9 == 1) {
                        Vec3 var16 = new Vec3(var10.z, 0.37, -var10.x);
                        var14.setDeltaMovement(var16.scale(1.28));
                        var14.hurtMarked = true;
                    }

                    if (var9 == 2) {
                        var14.setSecondsOnFire(2);
                    }

                    if (var9 == 4) {
                        var14.setDeltaMovement(var14.getDeltaMovement().scale(0.44).add(0.0, 1.15, 0.0));
                        var14.hurtMarked = true;
                    }
                }

                if (++var11 >= (var0.move == Denji.Move.LUNGE ? 1 : 8) || var0.move == Denji.Move.PARRY) {
                    break;
                }
            }
        }
    }

    static record Pending(Denji.Move move, int form, String key, int until) {
    }
}
