package dev.rev.denji;

import java.util.Arrays;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.RegistryObject;

final class Sung {
    static final int[] FORMS = new int[]{70, 71, 72, 73, 74, 75, 76, 77, 78, 79, 81, 82};
    static final int[] COLORS = new int[]{9745864, 2800895, 16733278, 11896575, 6575103, 9566975, 3333887, 5464063, 11627007, 9780735, 13015807, 7584767};
    static RegistryObject<Item> blade;
    static final int[][] BEATS = new int[][]{
        {6, 13, 22},
        {5, 11, 17, 24},
        {4, 8, 12, 17, 23},
        {6, 12, 18, 25},
        {5, 10, 15, 24},
        {6, 11, 17, 23},
        {7, 16, 25},
        {4, 7, 10, 13, 17, 23},
        {5, 10, 17, 25},
        {4, 8, 12, 16, 21, 28},
        {7, 15, 25},
        {5, 9, 13, 17, 21, 26}
    };
    static final String[] MOVES = new String[]{"nnn", "nlrn", "nrlfn", "nraa", "nfln", "nlna", "naa", "nlrlrn", "nlfa", "nrflan", "nna", "nrlfrn"};
    static final String[] FORCE = new String[]{".kx", "..kx", "..k.x", ".kud", ".k.x", "..ud", ".ud", "..k..x", ".kud", "..k.ud", ".ud", ".k...x"};
    static final String[] FX = "sung_cut sung_hit sung_pierce sung_impact_heavy sung_crash sung_guard sung_swift sung_system sung_arise sung_storm sung_gate"
        .split(" ");

    Sung() {
    }

    static int idx(int var0) {
        if (Mori.is(var0)) {
            return Mori.idx(var0);
        } else if (Garou.is(var0)) {
            return Garou.idx(var0);
        } else {
            return Wang.is(var0) ? Wang.idx(var0) : Math.max(0, Math.min(11, var0 - 70 - (var0 >= 80 ? 1 : 0)));
        }
    }

    static boolean rig(int var0) {
        if (Mori.is(var0)) {
            return true;
        } else if (Garou.is(var0)) {
            return true;
        } else if (Wang.is(var0)) {
            return true;
        } else {
            return Ranks.is(var0) ? true : var0 >= 70 && var0 <= 82;
        }
    }

    static boolean is(int var0) {
        return Ranks.is(var0) ? false : rig(var0) && var0 != 80;
    }

    static boolean dual(int var0) {
        return Mori.is(var0) ? false : is(var0) && var0 >= 74 && var0 != 76 && !Garou.is(var0);
    }

    static boolean army(int var0) {
        return Mori.is(var0) ? false : is(var0) && var0 >= 74 && !Garou.is(var0);
    }

    static boolean link(int var0) {
        return var0 == 7;
    }

    static int color(int var0) {
        if (Mori.is(var0)) {
            return Mori.color(var0);
        } else if (Garou.is(var0)) {
            return Garou.color(var0);
        } else if (Wang.is(var0)) {
            return Wang.color(var0);
        } else if (Ranks.is(var0)) {
            return Ranks.color(var0);
        } else {
            return var0 == 80 ? 10654719 : COLORS[idx(var0)];
        }
    }

    static int length(int var0) {
        if (Mori.is(var0)) {
            return Mori.reach(var0);
        } else if (Garou.is(var0)) {
            return Garou.length(var0);
        } else if (Wang.is(var0)) {
            return Wang.length(var0);
        } else if (Ranks.is(var0)) {
            return Ranks.length(var0);
        } else {
            return !rig(var0) ? 23 : (var0 == 70 ? 7 : (var0 < 76 ? 10 : (var0 == 76 ? 22 : (var0 == 80 ? 20 : (var0 >= 81 ? 13 : 12)))));
        }
    }

    static boolean rigged(int var0) {
        return rig(var0) || Jin.rigged(var0);
    }

    static boolean canTrail(int var0) {
        return rig(var0) || Jin.canTrail(var0);
    }

    static String prefix(String var0, int var1) {
        return rig(var1) ? "animation.sung." : Jin.prefix(var0, var1);
    }

    static boolean canLink(Combat var0) {
        return is(var0.form) && (var0.move == Denji.Move.SHIFT && var0.age >= 22 || var0.move == Denji.Move.SIGNATURE || var0.move == Denji.Move.ULTIMATE);
    }

    static int free(Combat var0) {
        return var0.move == Denji.Move.SHIFT ? 24 : (var0.move == Denji.Move.SIGNATURE ? 15 : 31);
    }

    static void register() {
        blade = Relics.ITEMS.register("system_key", () -> new Relics.Relic("system_key", ChatFormatting.AQUA));
    }

    static void tab(BuildCreativeModeTabContentsEvent var0) {
        Mori.tab(var0);
        Garou.tab(var0);
        Wang.tab(var0);
        var0.accept(blade);
    }

    static boolean holding(Player var0) {
        return var0 != null && var0.isAlive() && !var0.isSpectator() && !var0.isRemoved() && var0.getMainHandItem().is((Item)blade.get());
    }

    static String tr(String var0) {
        return Component.translatable(var0).getString();
    }

    static String name(int var0) {
        return Jin.tr("sung.form." + var0);
    }

    static String label(int var0, Denji.Move var1) {
        return Jin.tr("sung." + var0 + "." + var1.clip);
    }

    static float power(int var0) {
        if (Mori.is(var0)) {
            return Mori.power(var0);
        } else if (Garou.is(var0)) {
            return Garou.power(var0);
        } else {
            return Wang.is(var0) ? Wang.power(var0) : 0.92F + (float)idx(var0) * 0.023F;
        }
    }

    static double speed(int var0) {
        if (Mori.is(var0)) {
            return Mori.speed(var0);
        } else if (Garou.is(var0)) {
            return Garou.speed(var0);
        } else if (Wang.is(var0)) {
            return Wang.speed(var0);
        } else {
            return var0 == 81 ? 0.41 : (var0 == 70 ? 0.24 : (var0 != 72 && var0 != 77 && var0 != 82 ? 0.4 + 0.033 * (double)idx(var0) : 0.78));
        }
    }

    static int cost(int var0, Denji.Move var1) {
        if (Mori.is(var0)) {
            return Mori.cost(var0, var1);
        } else {
            return switch (var1) {
                case ULTIMATE -> var0 < 74 ? 40 : 48;
                case SIGNATURE -> army(var0) ? 22 : 12;
                case LUNGE -> 5;
                case GRIP -> 12;
                default -> Mirror.cost(var1);
            };
        }
    }

    static int cooldown(int var0, Denji.Move var1) {
        if (Mori.is(var0)) {
            return Mori.cd(var0, var1);
        } else {
            return switch (var1) {
                case ULTIMATE -> 190;
                case SIGNATURE -> army(var0) ? 128 : 67;
                case LUNGE -> 21;
                case GRIP -> 62;
                case DASH -> var0 == 81 ? 35 : 21;
                case FLURRY -> 64;
                default -> var1.dodge() ? 18 : var1.cooldown;
            };
        }
    }

    static int xp(ServerPlayer var0) {
        return Math.max(0, Math.min(9999, Ichigo.progress(var0).getInt("SystemHits")));
    }

    static void earn(ServerPlayer var0, int var1) {
        Ichigo.progress(var0).putInt("SystemHits", Math.min(9999, xp(var0) + var1));
    }

    static void activate(Combat var0, ServerPlayer var1) {
        if (Combat.knows(var1, 7) && !var1.isPassenger() && !var1.isFallFlying()) {
            var0.clearAction();
            var0.bound = 7;
            var0.energy = Math.max(50, var0.energy);
            Jin.shift(var0, var1, 70);
        }
    }

    static boolean ready(Combat var0, ServerPlayer var1) {
        return var0.move == Denji.Move.IDLE
            && var1.isAlive()
            && !var1.isSpectator()
            && !var1.isRemoved()
            && !var1.isSleeping()
            && !var1.isPassenger()
            && !var1.isFallFlying()
            && var1.tickCount >= var0.parriedUntil
            && var0.thrownAt < 0
            && !Saga.busy(var1)
            && Combat.knows(var1, 7);
    }

    static boolean change(ServerPlayer var0, Denji.Key var1) {
        if (Mori.change(var0, var1)) {
            return true;
        } else if (Garou.change(var0, var1)) {
            return true;
        } else if (Wang.change(var0, var1)) {
            return true;
        } else if (Ranks.select(var0, var1)) {
            return true;
        } else {
            Combat var2 = Combat.players.get(var0);
            if (var2 != null && var2.bound == 7 && is(var2.form)) {
                int var3 = switch (var1) {
                    case START -> (idx(var2.form) + 1) % 12;
                    case BACK -> (idx(var2.form) + 11) % 12;
                    default -> var1.ordinal() - Denji.Key.FORM_11.ordinal();
                };
                if (var3 >= 0 && var3 < 12) {
                    if (var2.form != FORMS[var3] && ready(var2, var0)) {
                        if (var3 < 4) {
                            Shade.dismiss(var0);
                        }

                        Jin.shift(var2, var0, FORMS[var3]);
                    }

                    return true;
                } else {
                    return false;
                }
            } else {
                return false;
            }
        }
    }

    static void off(Combat var0, ServerPlayer var1) {
        if (is(var0.form)) {
            Shade.dismiss(var1);
        }
    }

    static boolean exchange(Combat var0, ServerPlayer var1, Denji.Key var2) {
        if (army(var0.form) && var2 == Denji.Key.HOOK && var1.isShiftKeyDown()) {
            if (ready(var0, var1) && var1.tickCount >= var0.readyAt[4] && var0.energy >= 12) {
                if (Shade.swap(var1)) {
                    var0.energy -= 12;
                    var0.readyAt[4] = var1.tickCount + 62;
                    var0.sync(var1);
                } else {
                    var1.displayClientMessage(Component.translatable("sung.none"), true);
                }
            }

            return true;
        } else {
            return false;
        }
    }

    static char stepCode(int var0, int var1) {
        if (Mori.is(var0)) {
            return Mori.stepCode(var0, var1);
        } else {
            String var2 = MOVES[idx(var0)];
            return var1 >= 0 && var1 < var2.length() ? var2.charAt(var1) : 'n';
        }
    }

    static char giveCode(int var0, int var1) {
        if (Mori.is(var0)) {
            return Mori.giveCode(var0, var1);
        } else {
            String var2 = FORCE[idx(var0)];
            return var1 >= 0 && var1 < var2.length() ? var2.charAt(var1) : '.';
        }
    }

    static void patterns(Finale.Pattern[] var0) {
        Mori.patterns(var0);
        Garou.patterns(var0);
        Wang.patterns(var0);
        Finale.Shape[] var1 = new Finale.Shape[]{
            Finale.Shape.SOLO,
            Finale.Shape.LINE,
            Finale.Shape.FAN,
            Finale.Shape.CRATER,
            Finale.Shape.RING,
            Finale.Shape.CROSS,
            Finale.Shape.BEAM,
            Finale.Shape.STAR,
            Finale.Shape.CAGE,
            Finale.Shape.CROSS,
            Finale.Shape.CRATER,
            Finale.Shape.LINE
        };
        String[] var2 = new String[]{"RRP", "RLRP", "RRRRP", "RLRP", "RLRP", "LRLP", "RRP", "RLRLRP", "RLRP", "LRLRLP", "RLP", "LRLRRP"};

        for (int var6 : FORMS) {
            int var7 = idx(var6);
            var0[var6] = new Finale.Pattern(
                color(var6),
                var6 == 76 ? 14.0 : 8.0 + (double)var7 * 0.28,
                1.6 + (double)var7 * 0.21,
                31.0F + (float)var7 * 0.8F,
                var6 == 81 ? 2.12 : 1.47 + (double)var7 * 0.04,
                var1[var7],
                var2[var7],
                var7 < 4 ? "sung_swift" : "sung_gate",
                "sung_cut",
                var6 == 76 ? "sung_storm" : "sung_crash",
                BEATS[var7]
            );
        }
    }

    static String[] append(String[] var0) {
        String[] var1 = Arrays.copyOf(var0, var0.length + FX.length);
        System.arraycopy(FX, 0, var1, var0.length, FX.length);
        return var1;
    }

    static String cue(String var0) {
        return switch (var0) {
            case "deflect", "parry", "counter", "guard" -> "sung_guard";
            case "hit" -> "sung_hit";
            case "impact_heavy" -> "sung_impact_heavy";
            case "shift" -> "sung_system";
            case "signature", "ultimate" -> "sung_gate";
            case "wave", "grip", "lunge" -> "sung_pierce";
            case "dash", "dodge", "dodge_left", "dodge_right", "dodge_forward", "dodge_back" -> "sung_swift";
            default -> "sung_cut";
        };
    }

    static SoundEvent effect(String var0) {
        return Denji.sound(cue(var0));
    }

    static boolean sound(ServerPlayer var0, String var1, float var2) {
        if (Mori.sound(var0, var1, var2)) {
            return true;
        } else {
            Combat var3 = Combat.players.get(var0);
            if (var3 != null && Garou.is(var3.form)) {
                return Garou.sound(var0, var1, var2);
            } else if (var3 != null && Wang.is(var3.form)) {
                return Wang.sound(var3, var0, var1, var2);
            } else if (var3 != null && is(var3.form)) {
                if (!var1.startsWith("slash")) {
                    Luffy.at(
                        var0,
                        var1.startsWith("sung_") ? var1 : (var1.equals("signature") && var3.form < 74 ? "sung_swift" : cue(var1)),
                        var2 * 0.88F,
                        1.12F - 0.02F * (float)idx(var3.form)
                    );
                }

                return true;
            } else {
                return false;
            }
        }
    }

    static void impact(Combat var0, ServerPlayer var1, LivingEntity var2, int var3) {
        if (Mori.active(var0)) {
            Mori.impact(var0, var1, var2, var3);
        } else if (Garou.is(var0.form)) {
            Garou.impact(var0, var1, var2, var3);
        } else if (Wang.is(var0.form)) {
            Wang.impact(var0, var1, var2, var3);
        } else {
            if (var0.lastImpact != var1.tickCount && !Combat.defending(var2, var1)) {
                var0.lastImpact = var1.tickCount;
                Luffy.at(
                    var2,
                    var3 >= 3 ? "sung_impact_heavy" : (var0.move == Denji.Move.LUNGE ? "sung_pierce" : "sung_hit"),
                    var3 >= 3 ? 0.97F : 0.76F,
                    0.92F + 0.038F * (float)(var0.age % 5)
                );
            }
        }
    }

    static void began(Combat var0, ServerPlayer var1, Denji.Move var2) {
        if (Mori.active(var0)) {
            Garou.observe(var0, var1, var2);
            Mori.began(var0, var1, var2);
        } else {
            Garou.observe(var0, var1, var2);
            if (Garou.is(var0.form)) {
                Garou.began(var0, var1, var2);
            } else if (Wang.is(var0.form)) {
                Wang.began(var0, var1, var2);
            } else {
                if (is(var0.form)) {
                    if (var2 == Denji.Move.DASH || var2 == Denji.Move.SIGNATURE && var0.form < 74 || var2 == Denji.Move.ULTIMATE && var0.form < 74) {
                        var0.shotOrigin = var1.position();
                    }

                    if (var2 == Denji.Move.DASH) {
                        var0.launch(var1, var0.form == 81 ? 1.1 : (var0.form == 70 ? 0.92 : 1.58), 0.06);
                    }

                    if (var2 == Denji.Move.GUARD) {
                        Luffy.at(var1, "sung_guard", 0.38F, 1.24F);
                    }
                }
            }
        }
    }

    static void swept(Combat var0, ServerPlayer var1, double var2, double var4, float var6, double var7) {
        Vec3 var9 = var1.position();
        Vec3 var10 = var0.shotOrigin;
        if (var10 == null || var10.distanceToSqr(var9) > 100.0) {
            var10 = var9;
        }

        Vec3 var11 = var10.add(0.0, 0.93, 0.0);
        Vec3 var12 = var9.add(var0.facing.scale(var2)).add(0.0, 0.93, 0.0);
        Denji.Move var13 = var0.move;

        for (LivingEntity var15 : var0.nearby(var1, Math.max(var2, var10.subtract(var9).length()) + var4 + 1.5)) {
            if (var0.move != var13) {
                break;
            }

            AABB var16 = var15.getBoundingBox().inflate(var4);
            if ((var16.contains(var11) || var16.clip(var11, var12).isPresent()) && var0.struck.add(var15.getId())) {
                Jin.strike(var0, var1, var15, var6, var7);
            }
        }

        var0.shotOrigin = var9;
    }

    static void status(Combat var0, ServerPlayer var1, double var2, int var4) {
        for (LivingEntity var6 : var0.nearby(var1, var2)) {
            if (var6.getLastHurtByMob() == var1 && !Combat.defending(var6, var1)) {
                switch (var0.form) {
                    case 72:
                        var6.addEffect(new MobEffectInstance(MobEffects.POISON, 62, 0, false, false), var1);
                        break;
                    case 73:
                    case 77:
                        var6.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 55, 0, false, false), var1);
                    case 74:
                    case 80:
                    default:
                        break;
                    case 75:
                        Combat.slow(var1, var6, 36, 3);
                        break;
                    case 76:
                    case 78:
                    case 79:
                    case 81:
                        Combat.slow(var1, var6, var4, 1);
                }
            }
        }
    }

    static boolean step(Combat var0, ServerPlayer var1, int var2) {
        if (Mori.active(var0)) {
            return Mori.step(var0, var1, var2);
        } else {
            Audio30.frame(var0, var1, var2);
            if (Garou.is(var0.form)) {
                return Garou.step(var0, var1, var2);
            } else if (Wang.intercept(var0, var1, var2)) {
                return true;
            } else {
                int var3 = var0.form;
                Denji.Move var4 = var0.move;
                boolean var5 = dual(var3);
                boolean var6 = var3 == 81;
                boolean var7 = var3 == 76;
                if (var4.clip.startsWith("slash") && var2 == Combat.contactTime(var4) - 2) {
                    Luffy.at(var1, "sung_cut", 0.73F, (var6 ? 0.98F : 1.31F) - 0.07F * (float)(var4.ordinal() - Denji.Move.SLASH1.ordinal()));
                }

                switch (var4) {
                    case ULTIMATE:
                        if (var3 < 74) {
                            if (var2 == 9) {
                                var0.launch(var1, 1.04, 0.035);
                            }

                            if (var2 >= 14 && var2 <= 29 && var2 % 5 == 4) {
                                if (var2 == 14) {
                                    swept(var0, var1, 5.1, 1.2, 6.0F, 0.12);
                                } else {
                                    Jin.sweep(var0, var1, 6.2, 2.85, -1.01, var2 == 29 ? 16.0F : 6.0F, var2 == 29 ? 1.48 : 0.02, var2 < 29 ? 1 : 0);
                                }

                                status(var0, var1, 6.2, 20);
                                Luffy.at(var1, var2 == 29 ? "sung_crash" : "sung_pierce", 0.86F, 1.28F - (float)var2 * 0.013F);
                            }
                        } else {
                            if (var2 == 13) {
                                Shade.command(var0, var1);
                                Luffy.at(var1, var7 ? "sung_storm" : "sung_arise", 1.0F, 0.84F);
                                if (var3 == 78) {
                                    var1.setHealth(4.0F);
                                }

                                if (var3 == 82) {
                                    var0.launch(var1, 1.42, 0.05);
                                }
                            }

                            if (var2 == 23 || var2 == 28) {
                                boolean var14 = var2 == 28;
                                double var16 = var7 ? 20.0 : (var6 ? 12.0 : (var3 == 82 ? 16.0 : 9.0));
                                boolean var11 = var7 || var3 == 82 || var3 == 77;
                                Jin.sweep(
                                    var0,
                                    var1,
                                    var16,
                                    var11 ? 2.92 : var16,
                                    var11 ? 0.03 : -1.02,
                                    var14 ? 24.0F : 11.0F,
                                    var14 ? (var6 ? 2.01 : 1.5) : 0.07,
                                    var14 ? 0 : (!var6 && var3 != 75 ? 1 : 2)
                                );
                                status(var0, var1, var16, 28);
                                Luffy.at(var1, var14 ? (var7 ? "sung_storm" : "sung_crash") : "sung_cut", 1.13F, var14 ? 0.83F : 1.12F);
                            }
                        }
                        break;
                    case SIGNATURE:
                        if (army(var3)) {
                            if (var2 == 11) {
                                Shade.call(var0, var1);
                                Luffy.at(var1, "sung_arise", 1.15F, 0.95F);
                            }
                        } else {
                            if (var2 == 4) {
                                var1.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 9, 0, false, false), var1);
                                var0.launch(var1, var3 == 70 ? 0.74 : 1.23, 0.035);
                            }

                            if (var2 == 11) {
                                swept(var0, var1, 4.3, 1.12, 15.0F, var3 == 73 ? 0.9 : 0.45);
                                status(var0, var1, 5.5, 22);
                            }
                        }
                        break;
                    case LUNGE:
                    default:
                        return false;
                    case GRIP:
                        if (var2 == 6 || var2 == 11) {
                            for (LivingEntity var15 : var0.nearby(var1, var2 == 6 ? 14.0 : 6.0)) {
                                if (var15.getId() == var0.target) {
                                    if (Jin.strike(var0, var1, var15, var2 == 6 ? 4.0F : 12.0F, var2 == 6 ? 0.03 : 0.75) && var2 == 6) {
                                        Vec3 var10 = var1.position().add(var0.facing.scale(1.9)).subtract(var15.position());
                                        var15.setDeltaMovement(var10.normalize().scale(Math.min(2.35, var10.length() * 0.28)).add(0.0, 0.18, 0.0));
                                        var15.hurtMarked = true;
                                    }
                                    break;
                                }
                            }
                        }
                        break;
                    case DASH:
                        if (var2 >= 2 && var2 <= 6) {
                            swept(var0, var1, var2 < 5 ? 1.6 : 2.8, 0.83, var3 == 72 ? 9.0F : 7.0F, 0.24);
                        }
                        break;
                    case FLURRY:
                        if (var2 >= 4 && var2 <= 19 && var2 % 3 == 1) {
                            Luffy.at(var1, "sung_cut", 0.51F, 1.42F - 0.019F * (float)var2);
                            Jin.sweep(
                                var0, var1, var6 ? 6.9 : 5.3, var5 ? 2.9 : 1.92, -0.06, var2 == 19 ? 7.0F : 3.0F, var2 == 19 ? 0.89 : 0.016, var2 == 19 ? 0 : 1
                            );
                        }
                        break;
                    case SHIFT:
                        if (var2 == 22) {
                            var0.nextForm = 0;
                            Luffy.at(var1, army(var3) ? "sung_gate" : "sung_swift", 0.73F, 1.12F);
                            var0.sync(var1);
                        }
                        break;
                    case WAVE:
                        if (var2 == 9) {
                            double var12 = var7 ? 19.0 : (var3 <= 71 ? 11.0 : 15.0);
                            Jin.sweep(var0, var1, var12, var7 ? 2.1 : (var5 ? 1.58 : 1.08), 0.12, var7 ? 15.0F : 12.0F, 0.5, 0);
                            status(var0, var1, var12, 19);
                            Luffy.at(var1, var7 ? "sung_storm" : "sung_pierce", 0.81F, 1.12F);
                        }
                        break;
                    case CROSS:
                        if (var2 == 4 && (var3 == 72 || var3 == 77 || var3 == 82)) {
                            var0.launch(var1, 0.72, 0.025);
                        }

                        if (var2 == 7 || var2 == 13) {
                            Jin.sweep(
                                var0,
                                var1,
                                var6 ? 8.0 : 5.6,
                                var5 ? 3.45 : 2.5,
                                -0.09,
                                var2 == 7 ? 6.0F : 11.0F,
                                var2 == 7 ? 0.03 : 0.77,
                                var2 == 7 ? 1 : (var3 == 73 ? 2 : 0)
                            );
                            if (var2 == 13) {
                                Luffy.at(var1, "sung_cut", 0.84F, 0.89F);
                            }
                        }
                        break;
                    case BURST:
                        if (var2 == 6 || var2 == 12 || var2 == 18) {
                            boolean var8 = var2 == 18;
                            double var9 = var6 ? 7.4 : (var3 < 74 ? 4.0 : 5.9);
                            Jin.sweep(var0, var1, var9, var9, -1.01, var8 ? 9.0F : 4.0F, var8 ? 1.22 : 0.03, var8 ? 0 : (var3 != 71 && var3 != 81 ? 1 : 2));
                            status(var0, var1, var9, 17);
                            Luffy.at(var1, var8 ? (var7 ? "sung_storm" : "sung_crash") : "sung_swift", 0.73F, 1.24F - (float)var2 * 0.017F);
                        }
                }

                return true;
            }
        }
    }
}
