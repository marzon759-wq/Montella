package dev.rev.denji;

import java.util.Arrays;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.registries.RegistryObject;

final class Jin {
    static RegistryObject<Item> blade;
    static final String[] FX = "jin_cut jin_draw jin_hilt jin_wall jin_whirl jin_shadow jin_snow jin_crash jin_wind".split(" ");

    Jin() {
    }

    static boolean is(int var0) {
        return var0 >= 60 && var0 <= 62;
    }

    static boolean canLink(Combat var0) {
        return is(var0.form) && var0.move == Denji.Move.SHIFT && var0.age >= 22;
    }

    static boolean isLink(int var0) {
        return var0 == 6;
    }

    static boolean rigged(int var0) {
        return is(var0) || Luffy.is(var0);
    }

    static boolean canTrail(int var0) {
        return is(var0) || Mirror.is(var0);
    }

    static String prefix(String var0, int var1) {
        return is(var1) ? "animation.jin." : var0;
    }

    static void register() {
        blade = Relics.ITEMS.register("snow_flower", () -> new Relics.Relic("snow_flower", ChatFormatting.LIGHT_PURPLE));
    }

    static void tab(BuildCreativeModeTabContentsEvent var0) {
        var0.accept(blade);
    }

    static boolean holding(Player var0) {
        return var0 != null && var0.isAlive() && !var0.isSpectator() && !var0.isRemoved() && var0.getMainHandItem().is((Item)blade.get());
    }

    static String tr(String var0) {
        return Component.translatable(var0).getString();
    }

    static String name(int var0) {
        return tr("jin.form." + var0);
    }

    static String label(int var0, Denji.Move var1) {
        return tr("jin." + var0 + "." + var1.clip);
    }

    static int color(int var0) {
        return switch (var0) {
            case 60 -> 13087231;
            case 61 -> 10398975;
            default -> 14785791;
        };
    }

    static float power(int var0) {
        return var0 == 61 ? 1.12F : (var0 == 62 ? 1.07F : 1.04F);
    }

    static double speed(int var0) {
        return var0 == 60 ? 0.73 : (var0 == 61 ? 0.43 : 0.56);
    }

    static int cost(int var0, Denji.Move var1) {
        return switch (var1) {
            case ULTIMATE -> var0 == 62 ? 52 : 46;
            case SIGNATURE -> var0 == 61 ? 16 : 20;
            case LUNGE -> 5;
            default -> Mirror.cost(var1);
        };
    }

    static int cooldown(int var0, Denji.Move var1) {
        return switch (var1) {
            case ULTIMATE -> 196;
            case SIGNATURE -> var0 == 61 ? 65 : 84;
            case LUNGE -> 22;
            case DASH -> var0 == 60 ? 23 : 30;
            case FLURRY -> 70;
            default -> var1.dodge() ? 19 : var1.cooldown;
        };
    }

    static int xp(ServerPlayer var0) {
        return Math.max(0, Math.min(9999, Ichigo.progress(var0).getInt("SnowFlowerHits")));
    }

    static void earn(ServerPlayer var0, int var1) {
        Ichigo.progress(var0).putInt("SnowFlowerHits", Math.min(9999, xp(var0) + var1));
    }

    static void activate(Combat var0, ServerPlayer var1) {
        if (Combat.knows(var1, 6) && !var1.isPassenger() && !var1.isFallFlying()) {
            var0.clearAction();
            var0.bound = 6;
            var0.energy = Math.max(50, var0.energy);
            shift(var0, var1, 60);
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

    static boolean change(ServerPlayer var0, Denji.Key var1) {
        Combat var2 = Combat.players.get(var0);
        if (var2 != null && var2.bound == 6 && is(var2.form)) {
            int var3 = var1 == Denji.Key.START
                ? 60 + (var2.form - 59) % 3
                : (
                    var1 == Denji.Key.BACK
                        ? 60 + (var2.form - 58) % 3
                        : (
                            var1.ordinal() >= Denji.Key.FORM_11.ordinal() && var1.ordinal() <= Denji.Key.FORM_13.ordinal()
                                ? 60 + var1.ordinal() - Denji.Key.FORM_11.ordinal()
                                : -1
                        )
                );
            if (!is(var3)) {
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
                    && Combat.knows(var0, 6)) {
                    shift(var2, var0, var3);
                }

                return true;
            }
        } else {
            return false;
        }
    }

    static void patterns(Finale.Pattern[] var0) {
        var0[60] = new Finale.Pattern(
            color(60), 10.0, 2.2, 34.0F, 1.65, Finale.Shape.LINE, "RLRP", "jin_draw", "jin_snow", "jin_crash", new int[]{5, 10, 15, 23}
        );
        var0[61] = new Finale.Pattern(color(61), 8.0, 3.4, 36.0F, 1.89, Finale.Shape.CRATER, "RRP", "jin_wind", "jin_wall", "jin_crash", new int[]{6, 14, 22});
        var0[62] = new Finale.Pattern(
            color(62), 10.0, 3.9, 38.0F, 1.73, Finale.Shape.RING, "RLRLRP", "jin_shadow", "jin_whirl", "jin_crash", new int[]{4, 8, 12, 16, 21, 28}
        );
    }

    static char stepCode(int var0, int var1) {
        String var2 = var0 == 60 ? "nlrn" : (var0 == 61 ? "naa" : "nlrlfn");
        return var1 >= 0 && var1 < var2.length() ? var2.charAt(var1) : 'n';
    }

    static char giveCode(int var0, int var1) {
        String var2 = var0 == 60 ? ".k.x" : (var0 == 61 ? ".ud" : "..k..x");
        return var1 >= 0 && var1 < var2.length() ? var2.charAt(var1) : '.';
    }

    static String[] append(String[] var0) {
        String[] var1 = Arrays.copyOf(var0, var0.length + FX.length);
        System.arraycopy(FX, 0, var1, var0.length, FX.length);
        return var1;
    }

    static String voice(String var0) {
        return switch (var0) {
            case "deflect", "parry", "counter", "guard" -> "jin_wall";
            case "hit" -> "jin_hilt";
            case "impact_heavy" -> "jin_crash";
            case "shift", "signature" -> "jin_draw";
            case "ultimate" -> "jin_shadow";
            case "cross", "flurry", "burst" -> "jin_whirl";
            case "wave", "grip" -> "jin_snow";
            default -> var0.startsWith("slash") ? "jin_cut" : "jin_wind";
        };
    }

    static SoundEvent effect(String var0) {
        return Denji.sound(voice(var0));
    }

    static boolean sound(ServerPlayer var0, String var1, float var2) {
        Combat var3 = Combat.players.get(var0);
        if (var3 != null && is(var3.form)) {
            String var4 = voice(var1);
            if (var1.equals("ultimate") || var1.equals("signature")) {
                var4 = var3.form == 60 ? "jin_draw" : (var3.form == 61 ? "jin_wall" : "jin_shadow");
            }

            if (var1.equals("shift") && var3.form == 62) {
                var4 = "jin_shadow";
            }

            if (!var1.startsWith("slash")) {
                Luffy.at(var0, var4, var2 * 0.9F, 1.05F - 0.07F * (float)(var3.form - 60));
            }

            return true;
        } else {
            return false;
        }
    }

    static void impact(Combat var0, ServerPlayer var1, LivingEntity var2, int var3) {
        Audio30.jin(var0, var1, var2, var3);
    }

    static void began(Combat var0, ServerPlayer var1, Denji.Move var2) {
        if (is(var0.form)) {
            if (var2 == Denji.Move.SIGNATURE) {
                var0.mark = -1;
            }

            if (var2 == Denji.Move.DASH && var0.form == 60) {
                var0.launch(var1, 1.52, 0.07);
            }

            if (var2 == Denji.Move.GUARD) {
                Luffy.at(var1, "jin_hilt", 0.43F, 1.1F);
            }
        }
    }

    static boolean wall(LivingAttackEvent var0) {
        if (var0.getEntity() instanceof ServerPlayer var1 && var1.isAlive() && !(var0.getAmount() <= 0.0F) && !var0.isCanceled()) {
            Combat var5 = Combat.players.get(var1);
            if (var5 != null && var5.form == 61 && var5.move == Denji.Move.SIGNATURE && var5.age <= 10 && var5.mark == -1) {
                if (var0.getSource().getEntity() instanceof LivingEntity var3 && var3 != var1 && Combat.frontal(var1, var3)) {
                    if (!(var0.getSource().getDirectEntity() instanceof LivingEntity) && !(var0.getSource().getDirectEntity() instanceof Projectile)) {
                        return false;
                    }

                    var0.setCanceled(true);
                    var5.mark = var3.getId();
                    var5.energy = Math.min(100, var5.energy + 10);
                    var5.gain(var1, 10);
                    var5.counterUntil = var1.tickCount + 34;
                    Luffy.at(var1, "jin_wall", 1.15F, 1.29F);
                    Denji.effect(var1, var5.mark, var1.getEyePosition().add(var5.facing.scale(0.7)), var5.facing, 5);
                    var5.sync(var1);
                    return true;
                }

                return false;
            }

            return false;
        }

        return false;
    }

    static boolean strike(Combat var0, ServerPlayer var1, LivingEntity var2, float var3, double var4) {
        int var6 = var2.invulnerableTime;
        if (var2.getLastHurtByMob() == var1) {
            var2.invulnerableTime = 0;
        }

        if (!var0.hit(var1, var2, var3, var4)) {
            var2.invulnerableTime = var6;
            return false;
        } else {
            return var2.isAlive() && !Combat.defending(var2, var1);
        }
    }

    static void sweep(Combat var0, ServerPlayer var1, double var2, double var4, double var6, float var8, double var9, int var11) {
        Vec3 var12 = var0.facing;
        Denji.Move var13 = var0.move;

        for (LivingEntity var15 : var0.nearby(var1, var2)) {
            if (var0.move != var13) {
                break;
            }

            Vec3 var16 = var15.position().subtract(var1.position());
            double var17 = var16.dot(var12);
            if (!(var17 < var6 * var16.length())
                && !(Math.abs(var16.y) > 3.8)
                && !(Math.abs(var16.x * var12.z - var16.z * var12.x) > var4 + (double)var15.getBbWidth() * 0.5)
                && strike(var0, var1, var15, var8, var9)
                && var11 != 0) {
                Vec3 var19 = var11 == 1
                    ? var1.position().add(var12.scale(1.8)).subtract(var15.position()).normalize().scale(0.51).add(0.0, 0.11, 0.0)
                    : var12.scale(0.16).add(0.0, 0.59, 0.0);
                var15.setDeltaMovement(var19);
                var15.hurtMarked = true;
            }
        }
    }

    static boolean step(Combat var0, ServerPlayer var1, int var2) {
        int var3 = var0.form;
        boolean var4 = var3 == 60;
        boolean var5 = var3 == 61;
        boolean var6 = var3 == 62;
        Denji.Move var7 = var0.move;
        int var8 = Combat.contactTime(var7);
        if (var7.clip.startsWith("slash") && var2 == var8 - 2) {
            Luffy.at(var1, "jin_cut", 0.8F, 1.24F - 0.08F * (float)(var7.ordinal() - Denji.Move.SLASH1.ordinal()) - (var5 ? 0.16F : 0.0F));
        }

        switch (var7) {
            case ULTIMATE:
                if (var2 == 23 || var2 == 28) {
                    boolean var14 = var2 == 28;
                    Luffy.at(var1, var14 ? "jin_crash" : "jin_whirl", 1.18F, var14 ? 0.88F : 0.8F);
                    if (var4) {
                        sweep(var0, var1, 19.0, 2.5, 0.04, var14 ? 25.0F : 11.0F, var14 ? 1.74 : 0.08, 0);
                    } else if (var5) {
                        sweep(var0, var1, 9.0, 7.0, -0.3, var14 ? 26.0F : 12.0F, var14 ? 1.93 : 0.05, var14 ? 0 : 2);
                    } else {
                        sweep(var0, var1, 9.4, 10.0, -1.01, var14 ? 22.0F : 12.0F, var14 ? 1.51 : 0.04, var14 ? 0 : 1);
                    }
                }
                break;
            case SIGNATURE:
                if (var4) {
                    if (var2 == 7) {
                        var0.launch(var1, 0.88, 0.035);
                    }

                    if (var2 == 10 || var2 == 16) {
                        Luffy.at(var1, var2 == 10 ? "jin_cut" : "jin_snow", 0.9F, 1.04F);
                        sweep(var0, var1, var2 == 10 ? 8.0 : 10.0, 2.08, 0.09, var2 == 10 ? 11.0F : 12.0F, var2 == 10 ? 0.05 : 1.2, 0);
                    }
                } else if (var5 && var2 == 12) {
                    boolean var13 = var0.mark >= 0;
                    Luffy.at(var1, var13 ? "jin_crash" : "jin_cut", 0.92F, 0.83F);
                    sweep(var0, var1, var13 ? 8.0 : 5.0, 4.2, -0.05, var13 ? 26.0F : 12.0F, var13 ? 1.61 : 0.7, 0);
                } else if (var6 && (var2 == 12 || var2 == 18)) {
                    sweep(var0, var1, 6.8, 7.0, -1.01, var2 == 12 ? 8.0F : 14.0F, var2 == 12 ? 0.03 : 1.1, var2 == 12 ? 1 : 0);
                }
                break;
            case LUNGE:
            default:
                return false;
            case DASH:
                if (var2 == 5) {
                    sweep(var0, var1, 3.8, 1.6, -0.05, var4 ? 9.0F : 7.0F, 0.28, 0);
                }
                break;
            case FLURRY:
                if (var2 >= 4 && var2 <= 19 && var2 % 3 == 1) {
                    Luffy.at(var1, "jin_cut", 0.46F, 1.38F - (float)var2 * 0.018F);
                    sweep(var0, var1, var4 ? 5.9 : 4.8, 2.5, -0.04, var2 == 19 ? 7.0F : 3.0F, var2 == 19 ? 0.81 : 0.02, var2 == 19 ? 0 : 1);
                }
                break;
            case SHIFT:
                if (var2 == 4 && var4) {
                    Luffy.at(var1, "jin_snow", 0.8F, 1.0F);
                }

                if (var2 == 22) {
                    var0.nextForm = 0;
                    Luffy.at(var1, var5 ? "jin_wall" : "jin_cut", 0.9F, 1.1F);
                    var0.sync(var1);
                }
                break;
            case WAVE:
                if (var2 == 9) {
                    sweep(var0, var1, var4 ? 17.0 : (var5 ? 10.0 : 13.0), var4 ? 1.35 : (var5 ? 3.6 : 2.45), 0.12, var5 ? 15.0F : 12.0F, var5 ? 1.16 : 0.62, 0);
                }
                break;
            case CROSS:
                if (var2 == 7 || var2 == 13) {
                    if (var2 == 13) {
                        Luffy.at(var1, "jin_cut", 0.91F, 0.91F);
                    }

                    sweep(var0, var1, var6 ? 8.0 : 6.0, 2.75, 0.03, var2 == 7 ? 6.0F : 11.0F, var2 == 7 ? 0.03 : 0.71, var2 == 7 ? 1 : 0);
                }
                break;
            case BURST:
                if (var2 == 6 || var2 == 12 || var2 == 18) {
                    boolean var12 = var2 == 18;
                    sweep(var0, var1, var6 ? 6.2 : 4.9, 8.0, -1.01, var12 ? 9.0F : 4.0F, var12 ? 1.09 : 0.04, var12 ? 0 : 1);
                }
                break;
            case GRIP:
                if (var2 == 6 || var2 == 11) {
                    for (LivingEntity var10 : var0.nearby(var1, var2 == 6 ? 14.0 : 5.8)) {
                        if (var10.getId() == var0.target) {
                            if (strike(var0, var1, var10, var2 == 6 ? 4.0F : 12.0F, var2 == 6 ? 0.03 : 0.72) && var2 == 6) {
                                Vec3 var11 = var1.position().add(var0.facing.scale(1.8)).subtract(var10.position());
                                var10.setDeltaMovement(var11.normalize().scale(Math.min(2.35, var11.length() * 0.29)).add(0.0, 0.21, 0.0));
                                var10.hurtMarked = true;
                            }
                            break;
                        }
                    }
                }
                break;
            case EXECUTION:
                if (Finale.index(var3, var2) >= 0 && var2 != Finale.end(var3)) {
                    Luffy.at(var1, "jin_cut", 0.84F, 1.13F - (float)var2 * 0.009F);
                }

                return false;
        }

        return true;
    }
}
