package dev.rev.denji;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class Garou {
    static final int[] COST = new int[]{0, 12, 32, 60, 100, 155, 225, 320};
    static final int[] RGB = new int[]{5822719, 16734276, 16755287, 6289630, 10456319, 16734527, 16284382, 9215487};
    static final int[] ROUTE = new int[]{0, 1, 2, 3, 4, 5, 7, 9};
    static final double[] REACH = new double[]{7.0, 7.8, 8.0, 10.0, 12.0, 11.0, 14.0, 21.0};
    static RegistryObject<Item> relic;
    static final Map<Combat, Garou.Memory> memories = new WeakHashMap<>();
    static final Set<Combat> simulations = Collections.newSetFromMap(new WeakHashMap<>());
    static final int[] SLOTS = new int[]{2, 2, 3, 3, 4, 4, 5, 8};

    public Garou() {
    }

    static boolean is(int var0) {
        return var0 >= 90 && var0 <= 97;
    }

    static int idx(int var0) {
        return ROUTE[var0 - 90];
    }

    static int color(int var0) {
        return RGB[var0 - 90];
    }

    static int length(int var0) {
        return var0 >= 95 ? 7 : 5;
    }

    static float power(int var0) {
        return 0.97F + 0.032F * (float)(var0 - 90);
    }

    static double speed(int var0) {
        return 0.34 + 0.067 * (double)(var0 - 90);
    }

    static void patterns(Finale.Pattern[] var0) {
        Finale.Shape[] var1 = new Finale.Shape[]{
            Finale.Shape.SOLO,
            Finale.Shape.CAGE,
            Finale.Shape.LINE,
            Finale.Shape.CRATER,
            Finale.Shape.STAR,
            Finale.Shape.RING,
            Finale.Shape.FAN,
            Finale.Shape.CROSS
        };

        for (int var2 = 0; var2 < 8; var2++) {
            int var3 = var2 + 90;
            int[] var4 = GarouArt.BEATS[var2];
            var0[var3] = new Finale.Pattern(
                color(var3),
                7.8 + 0.61 * (double)var2,
                1.75 + 0.27 * (double)var2,
                31.0F + (float)var2 * 1.25F,
                1.46 + 0.086 * (double)var2,
                var1[var2],
                "RLLRLR".repeat(3).substring(0, var4.length - 1) + "P",
                "sung_swift",
                "lf_punch",
                var2 < 5 ? "sung_crash" : "sung_storm",
                var4
            );
        }
    }

    static void register() {
        relic = Relics.ITEMS.register("hunter_wrap", () -> new Relics.Relic("hunter_wrap", ChatFormatting.AQUA));
        MinecraftForge.EVENT_BUS.addListener(Garou::damage);
    }

    static void tab(BuildCreativeModeTabContentsEvent var0) {
        var0.accept(relic);
    }

    static boolean holding(Player var0) {
        return var0 != null && var0.isAlive() && !var0.isSpectator() && !var0.isRemoved() && var0.getMainHandItem().is((Item)relic.get());
    }

    static void activate(Combat var0, ServerPlayer var1) {
        if (Combat.knows(var1, 9) && !var1.isPassenger() && !var1.isFallFlying()) {
            Shade.dismiss(var1);
            var0.clearAction();
            var0.bound = 9;
            var0.energy = Math.max(50, var0.energy);
            memories.remove(var0);
            Jin.shift(var0, var1, 90);
        }
    }

    static int xp(ServerPlayer var0) {
        return Math.min(9999, Math.max(0, Ichigo.progress(var0).getInt("HunterXP")));
    }

    static int tier(int var0) {
        int var1 = 0;

        while (var1 < 7 && var0 >= COST[var1 + 1]) {
            var1++;
        }

        return var1;
    }

    static void tell(ServerPlayer var0, String var1, Object... var2) {
        var0.displayClientMessage(Component.translatable("garou." + var1, var2), true);
    }

    static void earn(ServerPlayer var0, int var1) {
        if (var1 > 0) {
            int var2 = xp(var0);
            int var3 = Math.min(9999, var2 + var1);
            Ichigo.progress(var0).putInt("HunterXP", var3);
            if (tier(var3) > tier(var2)) {
            }
        }
    }

    static boolean change(ServerPlayer var0, Denji.Key var1) {
        Combat var2 = Combat.players.get(var0);
        if (var2 == null || var2.bound != 9 || !is(var2.form)) {
            return false;
        } else if (var1 == Denji.Key.SIGNATURE && var0.isShiftKeyDown() && known(var0) == 0) {
            tell(var0, "empty");
            return true;
        } else {
            boolean var3 = var1 == Denji.Key.START || var1 == Denji.Key.BACK;
            if (var1 == Denji.Key.PRISM_31) {
                if (techniques(var0).length > 1) {
                    choose(var0, 1);
                }

                return true;
            } else if (var3 || var1.ordinal() >= Denji.Key.FORM_11.ordinal() && var1.ordinal() <= Denji.Key.FORM_18.ordinal()) {
                if ((var2.move == Denji.Move.IDLE || var2.move != Denji.Move.EXECUTION && var2.age >= GarouArt.free(var2))
                    && var0.isAlive()
                    && !var0.isSpectator()
                    && !var0.isRemoved()
                    && !var0.isSleeping()
                    && !var0.isPassenger()
                    && !var0.isFallFlying()
                    && var0.tickCount >= var2.parriedUntil
                    && var2.thrownAt < 0
                    && !Saga.busy(var0)
                    && !Wang.still(var0)
                    && Combat.knows(var0, 9)) {
                    int var4 = 7;
                    int var5 = var3
                        ? Math.floorMod(var2.form - 90 + (var1 == Denji.Key.START ? 1 : -1), var4 + 1)
                        : var1.ordinal() - Denji.Key.FORM_11.ordinal();
                    if (var5 <= var4 && (!var3 || var4 != 0)) {
                        if (var2.form != 90 + var5) {
                            var2.next = null;
                            var2.nextForm = 90 + var5;
                            var2.chain = 0;
                            var2.lastSwitch = var0.tickCount;
                            var2.counterUntil = -1;
                            var2.begin(var0, Denji.Move.SHIFT);
                        }

                        return true;
                    } else {
                        int var6 = Math.max(1, var5);
                        tell(var0, "locked", Component.translatable("sung.form." + (90 + var6)), xp(var0), COST[var6]);
                        return true;
                    }
                } else {
                    return true;
                }
            } else {
                return false;
            }
        }
    }

    static boolean simulated(Combat var0) {
        return simulations.contains(var0);
    }

    static boolean acting(Combat var0, ServerPlayer var1) {
        if (simulated(var0) && var1.isAlive() && !var1.isRemoved()) {
            Combat var2 = Combat.players.get(var1);
            return var2 != null && var2.bound == 9 && is(var2.form) && mem(var2).clone == var0 && var2.move == Denji.Move.SIGNATURE;
        } else {
            return false;
        }
    }

    static Garou.Memory mem(Combat var0) {
        return memories.computeIfAbsent(var0, var0x -> new Garou.Memory());
    }

    static boolean eligible(int var0, Denji.Move var1) {
        if (var0 == 0) {
            return var1 == Denji.Move.SMASH || var1 == Denji.Move.WAVE || var1 == Denji.Move.BURST || var1 == Denji.Move.CROSS;
        } else if (!Ichigo.armed(var0) || Ranks.is(var0) || var0 == 80) {
            return false;
        } else if (var1 == Denji.Move.SIGNATURE && Sung.army(var0) && !Wang.is(var0)) {
            return false;
        } else {
            return switch (var1) {
                case WAVE, CROSS, BURST, GRIP, FLURRY, SMASH, LUNGE, SIGNATURE, CYCLONE, RIP, DIVE, REV_RUSH, HOOK, PLUNGE -> true;
                case CERO -> Ichigo.is(var0);
                case SAW_THROW -> var0 == 2 || var0 == 3;
                default -> false;
            };
        }
    }

    static int known(ServerPlayer var0) {
        int var1 = Ichigo.progress(var0).getInt("GarouTechnique");
        int var2 = var1 & 0xFF;
        int var3 = var1 >>> 8;
        return var1 > 0 && var3 <= 97 && var2 < Denji.Move.values().length && eligible(var3, Denji.Move.values()[var2]) ? var1 : 0;
    }

    static String tech(int var0, Denji.Move var1) {
        if (Sung.is(var0)) {
            return "sung." + var0 + "." + var1.clip;
        } else if (var0 == 2 || var0 == 3) {
            return "ichi.saw." + var1.clip;
        } else if (Nine.is(var0)) {
            return "ichi.orbit." + var1.clip + switch (var1) {
                case WAVE, CROSS, BURST, GRIP, SIGNATURE -> "." + var0;
                default -> "";
            };
        } else if (Mirror.is(var0)) {
            return "ichi.mirror." + var1.clip + (var1 != Denji.Move.WAVE && var1 != Denji.Move.BURST ? "" : "." + var0);
        } else if (Ichigo.is(var0)) {
            if (var1 != Denji.Move.WAVE) {
                if (var1 == Denji.Move.SIGNATURE) {
                    return "ichi.art." + var0;
                } else {
                    return var1 == Denji.Move.BURST ? "ichi.pulse." + var0 : "ichi." + var1.clip;
                }
            } else {
                return "ichi." + (var0 <= 12 ? "shortwave" : (var0 == 19 ? "greenwave" : (var0 >= 14 && var0 <= 18 ? "black" : "wave")));
            }
        } else if (Jin.is(var0)) {
            return "jin." + var0 + "." + var1.clip;
        } else {
            return Luffy.is(var0) ? "luffy." + var0 + "." + var1.clip : "garou." + (var0 == 0 ? "mob." : "move.") + var1.clip;
        }
    }

    static int[] techniques(ServerPlayer p) {
        int now = known(p);
        int[] l = Arrays.stream(Ichigo.progress(p).getIntArray("GarouTechniques"))
            .filter(k -> k > 0 && k >>> 8 <= 97 && (k & 0xFF) < Denji.Move.values().length && eligible(k >>> 8, Denji.Move.values()[k & 0xFF]))
            .toArray();
        return l.length == 0 && now != 0 ? new int[]{now} : l;
    }

    private static void keep(ServerPlayer p, int[] l) {
        Ichigo.progress(p).putIntArray("GarouTechniques", l);
        Ichigo.progress(p).putInt("GarouTechnique", l[0]);
    }

    static void choose(ServerPlayer p, int by) {
        int[] l = techniques(p);
        int[] n = new int[l.length];

        for (int i = 0; i < l.length; i++) {
            n[i] = l[Math.floorMod(i + by, l.length)];
        }

        keep(p, n);
        Wang.fx(p, -1, p.position(), p.getLookAngle(), 243, n[0]);
        memory(p);
    }

    static void memory(ServerPlayer p) {
        int k = known(p);
        if (k != 0) {
            tell(p, "memory", Component.translatable(tech(k >>> 8, Denji.Move.values()[k & 0xFF])));
        }
    }

    static void learn(ServerPlayer p, int form, Denji.Move m) {
        if (eligible(form, m)) {
            int k = form << 8 | m.ordinal();
            int f = Combat.current(p);
            int[] l = techniques(p);

            for (int o : l) {
                if (o == k) {
                    return;
                }
            }

            int[] n = IntStream.concat(IntStream.of(k), Arrays.stream(l)).limit((long)SLOTS[is(f) ? f - 90 : 0]).toArray();
            keep(p, n);
            tell(p, "learn", Component.translatable(tech(form, m)));
            Luffy.at(p, "sung_system", 0.41F, 1.48F);
            Wang.fx(p, -1, p.position().add(0.0, 1.53, 0.0), p.getLookAngle(), 240, k);
        }
    }

    static int key(LivingEntity by, Entity with) {
        if (by instanceof ServerPlayer q && Combat.players.get(q) != null && Ichigo.armed(Combat.players.get(q).form)) {
            return Combat.players.get(q).form << 8 | Combat.players.get(q).move.ordinal();
        }

        if (by instanceof Rival r) {
            for (Denji.Move m : Denji.Move.values()) {
                if (!m.clip.isEmpty() && m.clip.equals(r.move())) {
                    return r.form() << 8 | m.ordinal();
                }
            }

            return r.form() << 8;
        } else {
            return 1048576 | (ForgeRegistries.ENTITY_TYPES.getKey(by.getType()).hashCode() & 262143) << 1 | (with instanceof Projectile ? 1 : 0);
        }
    }

    static int seen(ServerPlayer p, int key) {
        return Ichigo.progress(p).getCompound("GarouSeen").getInt(Integer.toHexString(key));
    }

    static void sight(ServerPlayer p, int key, int n) {
        CompoundTag t = Ichigo.progress(p);
        if (!t.contains("GarouSeen", 10)) {
            t.put("GarouSeen", new CompoundTag());
        }

        t = t.getCompound("GarouSeen");
        String k = Integer.toHexString(key);
        if (!t.contains(k) && t.size() >= 160) {
            String least = null;

            for (String o : t.getAllKeys()) {
                if (least == null || t.getInt(o) < t.getInt(least)) {
                    least = o;
                }
            }

            t.remove(least);
        }

        t.putInt(k, Math.min(20, t.getInt(k) + n));
    }

    static void observe(Combat c, ServerPlayer by, Denji.Move m) {
        if (m != Denji.Move.IDLE && Ichigo.armed(c.form) && !simulated(c)) {
            for (Entry<ServerPlayer, Combat> e : Combat.players.entrySet()) {
                Combat o = e.getValue();
                ServerPlayer p = e.getKey();
                if (o != c && p != null && is(o.form) && o.bound == 9 && p.isAlive() && by.level() == p.level() && !p.isAlliedTo(by)) {
                    boolean locked = o.lockId == by.getId() && by.getUUID().equals(o.lockUUID);
                    double far = locked ? 24.0 : (o.form == 97 ? 32.0 : (o.form >= 94 ? 18.0 : 9.0));
                    if (!(p.distanceToSqr(by) > far * far)
                        && p.hasLineOfSight(by)
                        && (locked || !(by.position().subtract(p.position()).normalize().dot(p.getLookAngle()) < 0.45))) {
                        int k = c.form << 8 | m.ordinal();
                        if (p.tickCount - mem(o).lastSight > 6) {
                            mem(o).lastSight = p.tickCount;
                            sight(p, k, o.form == 97 ? 2 : 1);
                        }

                        if (locked || o.form >= 94) {
                            learn(p, c.form, m);
                        }
                    }
                }
            }
        }
    }

    static float fidelity(ServerPlayer p, int f, int k) {
        return Math.min(1.35F, 0.78F + 0.025F * (float)(f - 90) + 0.018F * (float)Math.min(12, seen(p, k)) + (f == 97 ? 0.14F : 0.0F));
    }

    static void damage(LivingDamageEvent var0) {
        if (!(var0.getAmount() <= 0.0F) && var0.getSource().getEntity() instanceof LivingEntity var1 && var1 != var0.getEntity()) {
            Audio30.hurt(var0.getEntity(), var0.getAmount());
            if (var1 instanceof ServerPlayer var12 && is(Combat.current(var12)) && !(var0.getEntity() instanceof ArmorStand)) {
                var0.setAmount(var0.getAmount() * (1.0F + 0.012F * (float)tier(xp(var12))));
                Combat var3 = Combat.players.get(var12);
                if (var3 != null && var3.move == Denji.Move.SIGNATURE && mem(var3).clone != null) {
                    var0.setAmount(var0.getAmount() * fidelity(var12, var3.form, mem(var3).echo));
                }

                if (var3 != null && var3.move == Denji.Move.SIGNATURE && mem(var3).clone != null && var12.tickCount - var3.lastReward >= 3) {
                    var3.lastReward = var12.tickCount;
                    earn(var12, 2);
                    var3.gain(var12, 10);
                }
            }

            if (var0.getEntity() instanceof ServerPlayer var13 && is(Combat.current(var13)) && !var13.isAlliedTo(var1)) {
                Combat var15 = Combat.players.get(var13);
                Garou.Memory var4 = mem(var15);
                int var5 = var13.tickCount;
                var4.stack = var4.victim == var1.getId() && var5 - var4.lastHit <= 70 ? Math.min(5, var4.stack + 1) : 0;
                var4.victim = var1.getId();
                var4.lastHit = var5;
                var0.setAmount(var0.getAmount() * (1.0F - (float)var4.stack * (0.022F + 0.003F * (float)(var15.form - 90))));
                int seenKey = key(var1, var0.getSource().getDirectEntity());
                int before = seen(var13, seenKey);
                var0.setAmount(var0.getAmount() * GarouArt.soften(var15, var13, before));
                if (seenKey != var4.lastKey || var5 - var4.lastSeen > 14) {
                    var4.lastKey = seenKey;
                    var4.lastSeen = var5;
                    sight(var13, seenKey, var15.form == 97 ? 2 : 1);
                    if (before < 5 && seen(var13, seenKey) >= 5) {
                        tell(var13, "adapt");
                    }
                }

                if (var1 instanceof ServerPlayer var6) {
                    Combat var8 = Combat.players.get(var6);
                    if (var8 != null) {
                        learn(var13, var8.form, var8.move);
                    }
                } else if (var1 instanceof Rival var7) {
                    for (Denji.Move var11 : Denji.Move.values()) {
                        if (var11.clip.equals(var7.move())) {
                            learn(var13, var7.form(), var11);
                            break;
                        }
                    }
                } else if (var1 instanceof Mob) {
                    Denji.Move var17 = var1 instanceof Spider
                        ? Denji.Move.CROSS
                        : (var1 instanceof Creeper ? Denji.Move.BURST : (var0.getSource().getDirectEntity() instanceof Projectile ? Denji.Move.WAVE : Denji.Move.SMASH));
                    if (known(var13) < 256 || var13.isShiftKeyDown()) {
                        learn(var13, 0, var17);
                    }
                }

                if (var5 - var4.lastReward >= 12) {
                    earn(var13, 1);
                    var4.lastReward = var5;
                }

                return;
            }
        }
    }

    static void began(Combat var0, ServerPlayer var1, Denji.Move var2) {
        Garou.Memory var3 = mem(var0);
        var3.echo = 0;
        var3.clone = null;
        var0.shotOrigin = var1.position();
        if (var2 == Denji.Move.SHIFT) {
            Wang.fx(var1, -1, var1.position(), var0.facing, 243, known(var1));
        }

        GarouArt.began(var0, var1, var2);
        if (var2 == Denji.Move.SIGNATURE && var1.isShiftKeyDown() && known(var1) > 0) {
            var3.echo = known(var1);
            Combat var5 = var3.clone = new Combat();
            simulations.add(var5);
            var5.form = var3.echo >>> 8;
            var5.move = Denji.Move.values()[var3.echo & 0xFF];
            var5.target = var0.lockId;
            var5.lockId = var0.lockId;
            var5.lockUUID = var0.lockUUID;
            var5.facing = var0.facing;
            if (Wang.is(var5.form)) {
                Wang.began(var5, var1, var5.move);
            } else if (is(var5.form)) {
                GarouArt.began(var5, var1, var5.move);
            }

            var5.shotOrigin = var0.shotOrigin;
            var5.shotAim = var1.getLookAngle();
            var5.lastReward = var1.tickCount + 100;
            var5.drive = 100;
            Wang.fx(var1, -1, var1.position().add(0.0, 1.1, 0.0), var0.facing, 241, var3.echo);
        }
    }

    static void echo(Combat var0, ServerPlayer var1, Garou.Memory var2, int var3) {
        Combat var4 = var2.clone;
        int var5 = var4.form;
        Denji.Move var6 = var4.move;
        var4.age = var3;
        if (var3 == 7) {
            Wang.fx(var1, -1, var1.position().add(0.0, 1.15, 0.0), var0.facing, 242, var2.echo);
        }

        if (var5 == 0) {
            if (var3 == 5 && var6 == Denji.Move.CROSS) {
                var0.launch(var1, 0.78, 0.33);
            }

            if (var3 == 10) {
                if (var6 == Denji.Move.BURST) {
                    Jin.sweep(var0, var1, 6.0, 6.0, -1.1, 15.0F, 1.36, 0);
                } else if (var6 == Denji.Move.WAVE) {
                    Jin.sweep(var0, var1, 19.0, 0.84, 0.1, 14.0F, 0.4, 0);
                } else {
                    Jin.sweep(var0, var1, 4.7, 3.0, -0.11, 14.0F, var6 == Denji.Move.CROSS ? 0.1 : 1.16, var6 == Denji.Move.CROSS ? 2 : 0);
                }
            }
        } else if (var6 == Denji.Move.SAW_THROW) {
            var4.sawShot(var1, var3);
        } else {
            if (var6 == Denji.Move.SIGNATURE) {
                if (Ichigo.is(var5)) {
                    if (var3 == 1) {
                        var4.art = new Signature(var1, var5, var4.facing);
                    }

                    var4.special(var1, var3);
                    return;
                }

                if (Nine.is(var5)) {
                    var4.orbitArt(var1, var3);
                    return;
                }

                if (is(var5)) {
                    GarouArt.step(var4, var1, var3);
                    return;
                }

                if (Mirror.is(var5) || Jin.is(var5) || Luffy.is(var5) || Sung.is(var5) && !Wang.is(var5) && !Sung.army(var5)) {
                    var4.prismMove(var1, var3);
                    return;
                }
            }

            if (var6 == Denji.Move.WAVE || var6 == Denji.Move.CROSS || var6 == Denji.Move.BURST || var6 == Denji.Move.CERO) {
                if (Ichigo.is(var5)) {
                    if (var6 == Denji.Move.BURST) {
                        var4.pressure(var1, var3);
                    } else {
                        var4.ranged(var1, var3);
                    }

                    return;
                }

                if (Nine.is(var5)) {
                    if (var6 == Denji.Move.WAVE && var3 == 9 || var6 == Denji.Move.CROSS && var3 == 13) {
                        var4.orbitRay(var1, var6 == Denji.Move.CROSS);
                    }

                    if (var6 == Denji.Move.BURST && (var3 == 12 || var3 == 19 && (var5 == 42 || var5 == 46 || var5 == 48))) {
                        var4.orbitPulse(var1, var3);
                    }

                    return;
                }

                if (Mirror.is(var5) || Jin.is(var5) || Luffy.is(var5) || Sung.is(var5) && !is(var5)) {
                    var4.prismMove(var1, var3);
                    return;
                }

                if (is(var5)) {
                    GarouArt.step(var4, var1, var3);
                    return;
                }
            }

            if (var6 == Denji.Move.FLURRY && (Jin.is(var5) || Luffy.is(var5) || Sung.is(var5) && !Wang.is(var5) && !is(var5))) {
                var4.prismMove(var1, var3);
            } else if (var6 != Denji.Move.GRIP && var6 != Denji.Move.HOOK) {
                if (var6 != Denji.Move.FLURRY && var6 != Denji.Move.RIP && var6 != Denji.Move.CYCLONE && var6 != Denji.Move.REV_RUSH) {
                    if (var6 != Denji.Move.PLUNGE && var6 != Denji.Move.DIVE) {
                        if (var6 == Denji.Move.LUNGE) {
                            if (var3 <= 4) {
                                var0.launch(var1, 0.58, 0.02);
                            }

                            if (var3 == 6) {
                                Jin.sweep(var0, var1, 4.65, 2.5, 0.4, 13.0F, 0.67, 0);
                            }
                        } else if (var6 == Denji.Move.SMASH) {
                            if (var3 == 13) {
                                Jin.sweep(var0, var1, 4.65, 4.0, 0.02, 21.0F, 1.55, 0);
                            }
                        } else if (var3 == 11) {
                            Jin.sweep(var0, var1, Sung.is(var5) ? 8.0 : 5.6, 3.0, 0.01, 16.0F, 0.82, 0);
                        }
                    } else {
                        if (var3 == 2) {
                            var0.launch(var1, 0.46, 0.68);
                        }

                        if (var3 == 9) {
                            var1.fallDistance = 0.0F;
                            var0.launch(var1, 0.35, -1.0);
                        }

                        if (var3 == 13) {
                            Jin.sweep(var0, var1, 5.0, 5.0, -1.1, 16.0F, 1.08, 0);
                        }
                    }
                } else {
                    if (var3 == 2 && var6 == Denji.Move.REV_RUSH) {
                        var0.launch(var1, 1.3, 0.06);
                    }

                    if (var3 >= 4 && var3 <= 19 && var3 % 3 == 1) {
                        Jin.sweep(
                            var0,
                            var1,
                            4.65,
                            4.65,
                            var6 == Denji.Move.CYCLONE ? -1.1 : 0.0,
                            var3 == 19 ? 7.0F : 2.7F,
                            var3 == 19 ? 1.0 : 0.04,
                            var3 == 19 ? 0 : 1
                        );
                    }
                }
            } else if (var3 == 6 || var3 == 11) {
                Jin.sweep(var0, var1, var3 == 6 ? 14.0 : 5.0, 1.85, 0.18, var3 == 6 ? 6.0F : 11.0F, 0.12, var3 == 6 ? 1 : 2);
            }
        }
    }

    static void impact(Combat c, ServerPlayer p, LivingEntity v, int how) {
        if (c.lastImpact != p.tickCount && !Combat.defending(v, p)) {
            c.lastImpact = p.tickCount;
            if (!simulated(c) && is(c.form)) {
                GarouArt.contact(c, v, how);
            } else {
                Luffy.at(v, how >= 3 ? "sung_impact_heavy" : "lf_punch", 0.8F, 1.0F);
            }
        }
    }

    static boolean sound(ServerPlayer p, String cue, float vol) {
        int f = Combat.current(p);
        if (!is(f)) {
            return false;
        } else {
            GarouArt.cue(p, f, cue, vol);
            return true;
        }
    }

    static boolean step(Combat c, ServerPlayer p, int t) {
        if (c.move == Denji.Move.SIGNATURE && mem(c).clone != null) {
            echo(c, p, mem(c), t);
            return true;
        } else {
            return GarouArt.step(c, p, t);
        }
    }

    static final class Memory {
        int victim = -1;
        int lastHit = -100;
        int stack;
        int lastReward = -100;
        int echo;
        int lastKey = -1;
        int lastSeen = -100;
        int lastSight = -100;
        Combat clone;

        Memory() {
        }
    }
}
