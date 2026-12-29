package dev.rev.denji;

import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

final class Mori {
    static final int START = 98;
    static final int LAST = 107;
    static final int LINK = 10;
    static final int[] SKIN = new int[]{0, 1, 2, 3, 6, 7, 4, 8, 9, 5};
    static final int[] COLORS = new int[]{5622271, 16729937, 16763221, 3140266, 5636076, 16742703, 7773951, 5300735, 16356707, 16768918};
    static final double[] SPEED = new double[]{0.41, 0.7, 0.63, 0.67, 0.99, 0.48, 0.66, 0.85, 0.9, 0.97};
    static final float[] POWER = new float[]{0.98F, 1.12F, 1.13F, 1.16F, 1.12F, 1.32F, 1.24F, 1.3F, 1.36F, 1.44F};
    static final String[] ARCS = new String[]{"nlraf", "nlrfa", "nfrla", "nlraf", "nrllf", "nnafa", "nrlfa", "nflra", "nrlaf", "nfarl"};
    static RegistryObject<Item> goggles;
    static final int[] NO = new int[0];
    static final int[] TRIPLE = new int[]{5, 10, 17};
    static final int[] POLE = new int[]{12};
    static final int[] FINAL = new int[]{5, 11, 17, 24, 33};
    static final int[] ULTRA = new int[]{10, 18, 28};
    static final int[] RUSH = new int[]{4, 7, 10, 13, 16, 19};
    private static final Map<ServerPlayer, Integer> voice = new WeakHashMap<>();

    Mori() {
    }

    static boolean linked(int var0) {
        return var0 == 10;
    }

    static boolean is(int var0) {
        return var0 >= 98 && var0 <= 107;
    }

    static boolean active(Combat var0) {
        return var0 != null && is(var0.form);
    }

    static boolean staff(int var0) {
        return var0 >= 100 && var0 <= 107 && var0 != 104;
    }

    static int idx(int var0) {
        return var0 - 98;
    }

    static int color(int var0) {
        return COLORS[idx(var0)];
    }

    static double speed(int var0) {
        return SPEED[idx(var0)];
    }

    static float power(int var0) {
        return POWER[idx(var0)];
    }

    static int reach(int var0) {
        return staff(var0) ? 19 : 5;
    }

    static int[][] ladder(int[][] var0) {
        int[][] var1 = Arrays.copyOf(var0, 11);
        var1[10] = new int[]{98, 99, 100, 101, 102, 103, 104, 105, 106, 107};
        return var1;
    }

    static void register(IEventBus var0) {
        DeferredRegister var1 = DeferredRegister.create(ForgeRegistries.ITEMS, "denji");
        goggles = var1.register("mori_goggles", () -> new Relics.Relic("mori_goggles", ChatFormatting.GOLD));
        var1.register(var0);
    }

    static void tab(BuildCreativeModeTabContentsEvent var0) {
        var0.accept(goggles);
    }

    static boolean holding(Player var0) {
        return var0 != null && var0.isAlive() && !var0.isSpectator() && !var0.isRemoved() && var0.getMainHandItem().is((Item)goggles.get());
    }

    static void activate(Combat var0, ServerPlayer var1) {
        if (Combat.knows(var1, 10) && !var1.isPassenger() && !var1.isFallFlying()) {
            Shade.dismiss(var1);
            var0.clearAction();
            var0.bound = 10;
            var0.energy = Math.max(55, var0.energy);
            Jin.shift(var0, var1, 98);
            Trials.send(var1, 10);
        }
    }

    static boolean change(ServerPlayer var0, Denji.Key var1) {
        Combat var2 = Combat.players.get(var0);
        if (active(var2) && var2.bound == 10) {
            int var3 = var1 == Denji.Key.START
                ? Math.floorMod(idx(var2.form) + 1, 10)
                : (var1 == Denji.Key.BACK ? Math.floorMod(idx(var2.form) - 1, 10) : var1.ordinal() - Denji.Key.FORM_11.ordinal());
            if (var3 < 0 || var3 >= 10) {
                return false;
            } else if (var2.move != Denji.Move.IDLE
                || !var0.isAlive()
                || var0.isSpectator()
                || var0.isRemoved()
                || var0.isSleeping()
                || var0.isPassenger()
                || var0.isFallFlying()
                || var0.tickCount < var2.parriedUntil
                || var2.thrownAt >= 0
                || Saga.busy(var0)
                || Wang.still(var0)
                || !Combat.knows(var0, 10)) {
                return true;
            } else if (!Trials.open(var0, 98 + var3)) {
                Trials.tell(var0, 10);
                return true;
            } else {
                if (var2.form != 98 + var3) {
                    var2.next = null;
                    Jin.shift(var2, var0, 98 + var3);
                }

                return true;
            }
        } else {
            return false;
        }
    }

    static void patterns(Finale.Pattern[] var0) {
        Finale.Shape[] var1 = new Finale.Shape[]{
            Finale.Shape.FAN,
            Finale.Shape.LINE,
            Finale.Shape.BEAM,
            Finale.Shape.RING,
            Finale.Shape.CROSS,
            Finale.Shape.CRATER,
            Finale.Shape.SOLO,
            Finale.Shape.STAR,
            Finale.Shape.CAGE,
            Finale.Shape.RING
        };

        for (int var2 = 0; var2 < 10; var2++) {
            var0[98 + var2] = new Finale.Pattern(
                COLORS[var2],
                var2 >= 2 && var2 != 6 ? 11.0 : 8.0,
                2.2 + (double)var2 * 0.12,
                33.0F + (float)var2,
                1.26 + (double)var2 * 0.05,
                var1[var2],
                Kata.plan(98 + var2).hands,
                "mori_air",
                "mori_rush",
                staff(98 + var2) ? "mori_staff_crash" : "mori_impact_heavy",
                Kata.plan(98 + var2).beats
            );
        }
    }

    static int length(int var0, Denji.Move var1) {
        return var1 == Denji.Move.SIGNATURE ? 26 : (var1 == Denji.Move.SHIFT ? 32 : var1.length);
    }

    static int cost(int var0, Denji.Move var1) {
        return switch (var1) {
            case DASH -> 3;
            case LUNGE -> 5;
            case GRIP -> 9;
            case WAVE -> 12;
            case CROSS -> 13;
            case SMASH -> 10;
            case BURST -> 15;
            case FLURRY -> 17;
            case ULTIMATE -> 42;
            case SIGNATURE -> staff(var0) ? 21 : 16;
            default -> 0;
        };
    }

    static int cd(int var0, Denji.Move var1) {
        int var2 = switch (var1) {
            case DASH -> 21;
            case LUNGE -> 18;
            case GRIP -> 48;
            case WAVE -> 36;
            case CROSS -> 47;
            case SMASH -> 36;
            case BURST -> 76;
            case FLURRY -> 57;
            case ULTIMATE -> 166;
            case SIGNATURE -> 68;
            default -> var1.dodge() ? 16 : var1.cooldown;
        };
        return var0 == 102 && var2 < 100 ? var2 * 4 / 5 : (var0 == 99 && var2 < 70 ? var2 * 9 / 10 : var2);
    }

    static char stepCode(int var0, int var1) {
        return var1 >= 0 && var1 <= 4 ? ARCS[idx(var0)].charAt(var1) : 'n';
    }

    static char giveCode(int var0, int var1) {
        return var1 >= 0 && var1 <= 4 ? "..u.d".charAt(var1) : '.';
    }

    static int free(Combat var0) {
        return switch (var0.move) {
            case DASH, LUNGE -> 8;
            default -> var0.move.dodge() ? 6 : Math.max(1, var0.move.length - 3);
            case WAVE -> 11;
            case CROSS -> 16;
            case SMASH -> 16;
            case BURST -> 16;
            case FLURRY -> 20;
            case ULTIMATE -> 31;
            case SIGNATURE -> staff(var0.form) ? 17 : 20;
            case SHIFT -> 24;
            case SLASH1, SLASH2 -> 6;
            case SLASH3 -> 9;
            case SLASH4 -> 7;
            case SLASH5 -> 12;
            case EXECUTION -> Kata.free(var0.form);
            case PARRY -> 4;
            case GUARD -> 1000;
        };
    }

    static int[] beats(int var0, Denji.Move var1) {
        return switch (var1) {
            case DASH, SLASH4 -> new int[]{5};
            case LUNGE -> new int[]{6};
            case GRIP -> new int[]{6, 11};
            case WAVE -> new int[]{8};
            case CROSS -> new int[]{6, 14};
            case SMASH -> new int[]{13};
            case BURST -> POLE;
            case FLURRY -> RUSH;
            case ULTIMATE -> ULTRA;
            case SIGNATURE -> staff(var0) ? POLE : TRIPLE;
            default -> NO;
            case SLASH1, SLASH2 -> new int[]{4};
            case SLASH3, COUNTER -> new int[]{7};
            case SLASH5 -> new int[]{9};
            case EXECUTION -> Finale.beats(var0);
        };
    }

    private static void say(ServerPlayer var0, String var1, int var2) {
        if (voice.getOrDefault(var0, -1) <= var0.tickCount && MoriSounds.has(var1)) {
            voice.put(var0, var0.tickCount + var2);
            Luffy.at(var0, var1, 1.14F, 1.0F);
        }
    }

    static boolean sound(ServerPlayer var0, String var1, float var2) {
        if (!is(Combat.current(var0))) {
            return false;
        } else {
            switch (var1) {
                case "parry":
                case "deflect":
                    Luffy.at(var0, "mori_parry", 0.9F * var2, 1.08F);
                    break;
                case "guard":
                    Luffy.at(var0, "mori_guard", 0.64F, 1.0F);
                    break;
                case "shift":
                    Luffy.at(var0, "mori_focus", 0.75F, 1.0F);
                    break;
                case "dash":
                case "lunge":
                    Luffy.at(var0, "mori_rush", 0.68F * var2, 1.04F);
                    break;
                default:
                    if (var1.startsWith("dodge")) {
                        Luffy.at(var0, "mori_air", 0.68F, 1.08F);
                    }
            }

            return true;
        }
    }

    static void impact(Combat var0, ServerPlayer var1, LivingEntity var2, int var3) {
        if (var0.lastImpact != var1.tickCount && !Combat.defending(var2, var1)) {
            var0.lastImpact = var1.tickCount;
            boolean var4 = staff(var0.form)
                && (
                    var0.move == Denji.Move.SIGNATURE
                        || var0.move == Denji.Move.SMASH
                        || var0.move == Denji.Move.FLURRY
                        || var0.move == Denji.Move.EXECUTION && var0.age == 33
                        || var0.move == Denji.Move.ULTIMATE && var0.age == 28
                );
            boolean var5 = var3 >= 3 || var0.form == 103 && var3 >= 2;
            Luffy.at(
                var2,
                var4 ? (var5 ? "mori_staff_crash" : "mori_staff_hit") : (var5 ? "mori_impact_heavy" : "mori_hit"),
                var5 ? 0.92F : 0.72F,
                0.93F + 0.035F * (float)(var0.age % 5)
            );
        }
    }

    static void began(Combat var0, ServerPlayer var1, Denji.Move var2) {
        if (active(var0) && !Garou.simulated(var0)) {
            if (var2 == Denji.Move.GUARD) {
                Luffy.at(var1, "mori_guard", 0.42F, 1.0F);
            }

            if (var2 == Denji.Move.DASH
                || var2 == Denji.Move.LUNGE
                || var2 == Denji.Move.SIGNATURE
                || var2 == Denji.Move.EXECUTION
                || var2 == Denji.Move.ULTIMATE) {
                var0.shotOrigin = var1.position();
            }

            if (var2 == Denji.Move.PARRY) {
                say(var1, "mori_v_parry", 124);
            }

            if (var2 == Denji.Move.ULTIMATE || var2 == Denji.Move.EXECUTION) {
                say(var1, "mori_v_allout", 100);
            }

            if (var2 == Denji.Move.SIGNATURE) {
                say(var1, "mori_v_go", 85);
            }

            if (var2 == Denji.Move.FLURRY) {
                say(var1, "mori_v_ok", 110);
            }
        }
    }

    static void lock(ServerPlayer var0) {
        if (is(Combat.current(var0))) {
            say(var0, "mori_v_duel", 220);
        }
    }

    static LivingEntity target(Combat var0, ServerPlayer var1, double var2) {
        if (var0.move == Denji.Move.EXECUTION) {
            if (var1.level().getEntity(var0.target) instanceof LivingEntity var6
                && var6.getUUID().equals(var0.finishId)
                && var0.valid(var1, var6)
                && var1.distanceToSqr(var6) < var2 * var2) {
                return var6;
            }

            return null;
        } else {
            LivingEntity var4 = Wang.prey(var0, var1, var2);
            return var4 != null && var0.valid(var1, var4) ? var4 : null;
        }
    }

    static void approach(Combat var0, ServerPlayer var1, double var2, double var4, double var6, boolean var8) {
        LivingEntity var9 = target(var0, var1, var2);
        if (var9 != null || var8) {
            Vec3 var10 = var9 == null ? Wang.way(var1) : Wang.to(var1, var9);
            double var11 = var9 == null ? var2 : Wang.flat(var9.position().subtract(var1.position())).length() - 1.45;
            if (var9 == null || !(var11 <= 0.0) || var6 != 0.0) {
                double var13 = Math.min(var4, Math.max(0.0, var11) * 0.59);
                Wang.push(var1, var10.scale(var13).add(0.0, var6 == 0.0 ? Math.min(0.1, var1.getDeltaMovement().y) : var6, 0.0));
            }
        }
    }

    static boolean hit(Combat var0, ServerPlayer var1, LivingEntity var2, float var3, double var4, double var6) {
        if (var2 == null || !var0.valid(var1, var2) || Combat.elusive(var2) || !Wang.enemy(var0, var1, var2)) {
            return false;
        } else if (!Jin.strike(var0, var1, var2, var3, Math.max(0.0, var4))) {
            return !var2.isAlive();
        } else {
            if (var6 != 0.0 || var4 < 0.0) {
                Wang.shove(var2, Wang.to(var1, var2).scale(var4).add(0.0, var6, 0.0));
            }

            return true;
        }
    }

    static int strike(Combat var0, ServerPlayer var1, double var2, double var4, double var6, float var8, double var9, double var11, int var13) {
        int var14 = 0;

        for (LivingEntity var16 : Wang.front(var0, var1, var2, var4, var6)) {
            if (hit(var0, var1, var16, var8, var9, var11)) {
                if (++var14 >= var13) {
                    break;
                }
            }

            if (var0.move == Denji.Move.IDLE || var1.tickCount < var0.parriedUntil) {
                break;
            }
        }

        return var14;
    }

    static void blast(Combat var0, ServerPlayer var1, Vec3 var2, double var3, float var5, double var6, double var8) {
        int var10 = 0;

        for (LivingEntity var12 : Wang.round(var0, var1, var2, var3)) {
            if (hit(var0, var1, var12, var5, var6, var8)) {
                if (++var10 >= 12) {
                    break;
                }
            }

            if (var0.move == Denji.Move.IDLE || var1.tickCount < var0.parriedUntil) {
                break;
            }
        }
    }

    static void line(Combat var0, ServerPlayer var1, double var2, double var4, float var6, double var7, double var9) {
        Vec3 var11 = Wang.mid(var1);
        Vec3 var12 = Wang.point(var1, var2);
        int var13 = 0;

        for (LivingEntity var15 : Wang.along(var0, var1, var11, var12, var4)) {
            if (hit(var0, var1, var15, var6, var7, var9)) {
                if (++var13 == 10) {
                    break;
                }
            }

            if (var0.move == Denji.Move.IDLE || var1.tickCount < var0.parriedUntil) {
                break;
            }
        }
    }

    static boolean step(Combat var0, ServerPlayer var1, int var2) {
        if (var0.move == Denji.Move.EXECUTION) {
            Kata.step(var0, var1, var2);
            return true;
        }

        int var3 = var0.form;
        int var4 = idx(var3);
        Denji.Move var5 = var0.move;
        boolean var6 = staff(var3);
        boolean var7 = var3 == 102 || var3 == 99;
        boolean var8 = var3 == 103;
        boolean var9 = var3 == 104;
        boolean var10 = var3 >= 105;
        if (var5 == Denji.Move.SHIFT) {
            if (var2 == 6 && var3 == 98) {
                say(var1, "mori_v_intro", 66);
            }

            if (var2 == 18) {
                var0.nextForm = 0;
                Luffy.at(var1, var6 ? "mori_cloud" : "mori_rush", 0.9F, 1.19F - 0.027F * (float)var4);
                var0.sync(var1);
            }

            return true;
        } else if (!var5.dodge() && var5 != Denji.Move.GUARD && var5 != Denji.Move.PARRY) {
            if (!Garou.simulated(var0) && !Garou.acting(var0, var1) && Combat.players.get(var1) != var0) {
                return true;
            } else {
                if (var5 == Denji.Move.BURST && var2 == 4) {
                    Luffy.at(var1, "mori_focus", 0.66F, 1.12F);
                }

                if ((var5 == Denji.Move.EXECUTION || var5 == Denji.Move.ULTIMATE) && var6 && var2 == 6) {
                    Luffy.at(var1, "mori_cloud", 0.68F, 1.0F);
                }

                if (var5 == Denji.Move.DASH && var2 == 1) {
                    approach(var0, var1, 10.0, var7 ? 1.83 : 1.34, 0.075, true);
                }

                if (var5 == Denji.Move.LUNGE && var2 == 2) {
                    approach(var0, var1, 10.0, var8 ? 1.1 : 1.51, var9 ? 0.29 : 0.14, true);
                }

                if (var5 == Denji.Move.CROSS && var2 == 2) {
                    approach(var0, var1, 7.0, 0.95, 0.32, false);
                }

                if (var5 == Denji.Move.FLURRY && var2 % 3 == 2 && var2 <= 17) {
                    approach(var0, var1, 6.0, 0.48, 0.0, false);
                }

                if (var5 == Denji.Move.EXECUTION && (var2 == 1 || var2 == 8 || var2 == 14 || var2 == 21 || var2 == 29)) {
                    approach(var0, var1, 14.0, var2 == 1 ? 1.7 : 1.04, var2 == 21 ? 0.37 : 0.06, false);
                }

                if (var5 == Denji.Move.ULTIMATE && var2 == 5 && !var6) {
                    approach(var0, var1, 10.0, 1.33, 0.14, false);
                }

                if (var5 == Denji.Move.SIGNATURE && !var6 && (var2 == 2 || var2 == 7 || var2 == 14)) {
                    approach(var0, var1, 8.0, 0.91, 0.09, false);
                }

                if (var5 == Denji.Move.SIGNATURE && var6 && var2 == 6) {
                    Luffy.at(var1, "mori_extend", 0.89F, var8 ? 0.81F : 1.06F);
                }

                if (var5 == Denji.Move.SMASH && var2 == 6 && var1.onGround()) {
                    approach(var0, var1, 6.0, 0.57, 0.34, true);
                }

                int[] var11 = beats(var3, var5);
                int var12 = -1;

                for (int var13 = 0; var13 < var11.length; var13++) {
                    if (var11[var13] == var2 + 2 && var5 != Denji.Move.DASH && var5 != Denji.Move.LUNGE) {
                        Luffy.at(
                            var1,
                            !var6 || var5 != Denji.Move.FLURRY && var5 != Denji.Move.SIGNATURE && var5 != Denji.Move.SMASH ? "mori_air" : "mori_staff_air",
                            var5 == Denji.Move.FLURRY ? 0.38F : 0.61F,
                            (var7 ? 1.14F : (var8 ? 0.83F : 1.0F)) + 0.04F * (float)(var13 % 3)
                        );
                    }

                    if (var2 == var11[var13]) {
                        var12 = var13;
                    }
                }

                if (var12 < 0) {
                    return !var5.clip.isEmpty() && var11.length > 0;
                } else {
                    double var18 = var8 ? 4.5 : 3.94;
                    switch (var5) {
                        case DASH:
                            strike(var0, var1, var18, 1.7, 0.01, 5.0F, 0.32, 0.06, 2);
                            break;
                        case LUNGE:
                            strike(var0, var1, var18 + 0.8, 1.47, 0.05, 7.6F, 0.45, var9 ? 0.54 : 0.33, 2);
                            break;
                        case GRIP:
                            if (var12 == 0) {
                                line(var0, var1, var6 ? 10.0 : 6.0, 1.25, 3.8F, -0.92, 0.16);
                            } else {
                                strike(var0, var1, 4.9, 2.0, 0.05, 7.6F, 0.58, 0.59, 2);
                            }
                            break;
                        case WAVE:
                            Luffy.at(var1, "mori_dragon", 0.8F, var9 ? 1.18F : 0.94F);
                            line(var0, var1, var10 ? 23.0 : (var9 ? 17.0 : 14.0), var8 ? 1.9 : 1.3, var9 ? 12.0F : 9.7F, var8 ? 1.15 : 0.7, 0.22);
                            break;
                        case CROSS:
                            strike(var0, var1, 5.0, 2.8, -0.28, var12 == 0 ? 5.0F : 8.0F, var12 == 0 ? 0.1 : 0.93, var12 == 0 ? 0.35 : -0.35, 5);
                            break;
                        case SMASH:
                            blast(var0, var1, var1.position().add(Wang.way(var1).scale(1.8)), var8 ? 4.7 : 3.35, 10.3F, var8 ? 1.54 : 1.04, 0.26);
                            if (var8 && !Garou.simulated(var0)) {
                                Destruction.impact(var1, var1.position().add(Wang.way(var1).scale(2.0)), new Vec3(0.0, -1.0, 0.0), 0.82);
                            }
                            break;
                        case BURST:
                            if (var3 == 99) {
                                var0.energy = Math.min(100, var0.energy + 9);
                                var0.readyAt[0] = var1.tickCount;
                                var0.sync(var1);
                            }

                            if (var3 == 101 || var3 == 105) {
                                var0.safeUntil = Math.max(var0.safeUntil, var1.tickCount + 7);
                            }

                            if (var3 == 102) {
                                approach(var0, var1, 8.0, 1.62, 0.1, true);
                            }

                            if (var3 == 107) {
                                var1.heal(3.0F);
                            }

                            blast(var0, var1, var1.position(), var10 ? 6.0 : 4.9, var8 ? 12.0F : 8.4F, var3 == 105 ? -0.66 : 0.93, 0.26);
                            Luffy.at(var1, var6 ? "mori_cloud" : "mori_dragon", 0.9F, 1.0F);
                            break;
                        case FLURRY:
                            strike(var0, var1, var6 ? 5.0 : 4.2, 2.25, -0.23, var12 == 5 ? 5.2F : 2.65F, var12 == 5 ? 0.83 : 0.026, var12 == 5 ? 0.2 : 0.0, 4);
                            break;
                        case ULTIMATE:
                            boolean var19 = var2 == 28;
                            LivingEntity var20 = target(var0, var1, var10 ? 21.0 : 16.0);
                            Vec3 var17 = var20 != null ? var20.position() : Wang.point(var1, 7.0);
                            Luffy.at(var1, var6 ? "mori_lightning" : "mori_dragon", var19 ? 1.0F : 0.74F, var19 ? 0.87F : 1.08F);
                            if (var6) {
                                if (var3 == 106 && var12 < 2) {
                                    blast(var0, var1, var1.position(), 6.3, 6.0F, -0.62, 0.12);
                                } else {
                                    blast(
                                        var0,
                                        var1,
                                        var17,
                                        var19 ? (var3 == 107 ? 8.3 : 5.5) : 3.35,
                                        var19 ? 16.0F : 6.6F,
                                        var19 ? 1.54 : 0.06,
                                        var19 ? 0.46 : 0.15
                                    );
                                }

                                if (var19 && var8 && !Garou.simulated(var0)) {
                                    Destruction.impact(var1, var17, new Vec3(0.0, -1.0, 0.0), 1.05);
                                }
                            } else {
                                line(var0, var1, 18.0, 2.1, var19 ? 14.0F : 6.0F, var19 ? 1.62 : 0.12, var19 ? 0.34 : 0.095);
                            }
                            break;
                        case SIGNATURE:
                            if (var6) {
                                line(var0, var1, var10 ? 26.0 : (var8 ? 22.0 : 18.0), var8 ? 2.12 : 1.18, var8 ? 19.0F : 15.0F, var8 ? 1.64 : 1.28, 0.26);
                                if (var3 == 106 || var3 == 107) {
                                    blast(var0, var1, var1.position(), 4.2, 5.0F, 0.61, 0.21);
                                }
                            } else {
                                strike(
                                    var0,
                                    var1,
                                    4.65,
                                    2.25,
                                    -0.08,
                                    var12 == 2 ? (float)(var9 ? 11 : 8) : 4.0F,
                                    var12 == 2 ? 1.25 : 0.058,
                                    var12 == 2 ? 0.25 : 0.105,
                                    4
                                );
                            }
                            break;
                        case SHIFT:
                        case PARRY:
                        case GUARD:
                        default:
                            return false;
                        case SLASH1:
                            strike(var0, var1, var18, 1.25, 0.2, 4.1F, 0.07, 0.0, 2);
                            break;
                        case SLASH2:
                            strike(var0, var1, var18, 1.9, -0.07, 4.25F, 0.06, 0.0, 3);
                            break;
                        case SLASH3:
                            strike(var0, var1, var18 + 0.2, 2.0, 0.06, 5.1F, 0.12, 0.33, 3);
                            break;
                        case SLASH4:
                            blast(var0, var1, var1.position(), var18, 5.3F, 0.11, 0.09);
                            break;
                        case SLASH5:
                            strike(var0, var1, var18 + 0.56, 2.2, -0.12, 8.0F, var8 ? 1.48 : 1.12, -0.33, 4);
                            break;
                        case COUNTER:
                            strike(var0, var1, 5.0, 2.1, -0.18, var9 ? 12.0F : 9.6F, 1.08, 0.26, 3);
                    }

                    return true;
                }
            }
        } else {
            return false;
        }
    }

    static void blastOthers(Combat var0, ServerPlayer var1, LivingEntity var2, Vec3 var3, double var4) {
        int var6 = 0;

        for (LivingEntity var8 : Wang.round(var0, var1, var3, var4)) {
            if (var8 != var2 && hit(var0, var1, var8, 9.0F, var0.form == 105 ? -0.82 : 0.95, 0.37)) {
                if (++var6 >= 10) {
                    break;
                }
            }
        }
    }
}
