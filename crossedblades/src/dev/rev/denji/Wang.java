package dev.rev.denji;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.RegistryObject;

@EventBusSubscriber(
    modid = "denji"
)
final class Wang {
    static RegistryObject<Item> relic;
    static final int[] COLORS = new int[]{10280191, 15745070, 5238952, 15738428, 16742970, 15259903};
    static final int[] STYLES = new int[]{0, 1, 2, 3, 7, 9};
    static final int[] REACH = new int[]{6, 8, 18, 9, 15, 11};
    static final int[] SIZES = new int[]{5, 6, 18, 6, 18, 7};
    static final double[] SPEED = new double[]{0.29, 0.39, 0.52, 0.71, 0.61, 0.73};
    static final float[] POWER = new float[]{1.0F, 0.98F, 1.04F, 1.12F, 1.08F, 1.14F};
    static final int[] FINISH = new int[]{92, 96, 84, 108, 110, 118};
    static final int[] RITE = new int[]{46, 58, 56, 62, 60, 66};
    static final int[] REVEAL = new int[]{20, 30, 29, 31, 31, 35};
    static final int[][] BEATS = new int[][]{
        {8, 20, 29, 46},
        {6, 10, 14, 18, 22, 26, 30, 34, 50, 72},
        {26, 48},
        {6, 11, 16, 22, 30, 34, 38, 46, 76},
        {6, 14, 32, 40, 48, 56, 84},
        {24, 34, 46, 58, 84}
    };
    static final int OUT = 100;
    static final int IN = 101;
    static final int FREEZE = 102;
    static final int THAW = 103;
    static final int SLOW = 104;
    static final int FLICK = 105;
    static final int TRAIL = 106;
    static final int WALL = 107;
    static final int CRASH = 108;
    static final int CHARM = 109;
    static final int BLAST = 110;
    static final int BOLT = 111;
    static final int FIELD = 112;
    static final int SWORD = 113;
    static final int MARK = 114;
    static final int ERUPT = 115;
    static final int LINK = 116;
    static final int LINE = 117;
    static final int PALM = 118;
    static final int STOP = 119;
    static final int REFLECT = 120;
    static final int HOLD = 121;
    static final int RIFT = 122;
    static final int STORED = 123;
    static final int HOLE = 124;
    static final int COLUMN = 125;
    static final int PORTAL = 126;
    static final int HALT = 127;
    static final int RESUME = 128;
    static final int REWIND = 129;
    static final int STAMP = 130;
    static final int CAGE = 131;
    static final int SKY = 132;
    static final int ORBIT = 133;
    static final int HUNT = 134;
    static final int INK = 135;
    static final int SHIELD = 136;
    static final int CHAIN = 137;
    static final int TILT = 138;
    static final int TWIN = 139;
    static final int GIANT = 140;
    static final int RIVER = 141;
    static final int SHATTER = 142;
    static final int DAO = 143;
    static final int SHOVE = 144;
    static final int END = 145;
    static final String[] FX = Arrays.stream(
            "flick tap hit hit2 heavy sky whoosh gust step blink appear dodge stop reflect palm press stomp fissure charm seal chain crack detonate wood woodhit draw sheath fly steel steelhit swords rain blaze roar thunder bones gravity lift tick halt resume rewind cutspace shatter portal hole dao charge rite0 rite1 rite2 rite3 rite4 rite5"
                .split(" ")
        )
        .map(s -> "wang_" + s)
        .toArray(String[]::new);
    private static final Map<ServerLevel, List<Wang.Job>> JOBS = new WeakHashMap<>();
    private static final Map<Combat, Wang.Body> BODIES = new WeakHashMap<>();
    static final Map<UUID, Object> FLUNG = new HashMap<>();
    static final Map<UUID, Wang.Halt> HALTS = new LinkedHashMap<>();
    private static final Map<UUID, Long> IMMUNE = new HashMap<>();
    static final Map<Integer, Long> STILL = new HashMap<>();
    static final Map<Integer, Long> LAZY = new HashMap<>();
    private static final Map<UUID, Long> SLOWED = new HashMap<>();
    private static final List<Wang.Pin> PINS = new ArrayList<>();

    Wang() {
    }

    static String[] append(String[] a) {
        String[] b = Arrays.copyOf(a, a.length + FX.length + GarouArt.SOUNDS.length);
        System.arraycopy(FX, 0, b, a.length, FX.length);
        System.arraycopy(GarouArt.SOUNDS, 0, b, a.length + FX.length, GarouArt.SOUNDS.length);
        return b;
    }

    static boolean is(int f) {
        return f >= 63 && f <= 68;
    }

    static boolean live(int f) {
        return is(f) || Garou.is(f);
    }

    static int color(int f) {
        return COLORS[f - 63];
    }

    static int length(int f) {
        return SIZES[f - 63];
    }

    static float power(int f) {
        return POWER[f - 63];
    }

    static double speed(int f) {
        return SPEED[f - 63];
    }

    static int idx(int f) {
        return STYLES[f - 63];
    }

    static boolean armed(int f) {
        return f == 65 || f == 67;
    }

    static int length(int form, Denji.Move m) {
        if (m == Denji.Move.EXECUTION && Kata.is(form)) {
            return Kata.length(form);
        } else if (Mori.is(form)) {
            return Mori.length(form, m);
        } else if (Garou.is(form)) {
            return GarouArt.length(form, m);
        } else if (!is(form)) {
            return m.length;
        } else if (m == Denji.Move.EXECUTION) {
            return FINISH[form - 63];
        } else if (m == Denji.Move.DASH && form == 67) {
            return 40;
        } else if (second(form, m) > 0) {
            return m == Denji.Move.SLASH3 ? 18 : (m == Denji.Move.SLASH4 ? 16 : 14);
        } else {
            return m.length;
        }
    }

    static int second(int form, Denji.Move m) {
        return switch (m) {
            case SLASH1 -> form != 63 && form != 64 && form != 66 && form != 68 ? 0 : 8;
            case SLASH2 -> is(form) ? 8 : 0;
            case SLASH3 -> form == 66 ? 10 : 0;
            case SLASH4 -> form != 63 && form != 64 && form != 66 ? 0 : 9;
            default -> 0;
        };
    }

    static void second(Combat c, ServerPlayer p, Denji.Move m, int t) {
        int at = second(c.form, m);
        if (at != 0) {
            Vec3 w = way(p);
            if (t == at - 3) {
                LivingEntity v = first(front(c, p, 6.0, 2.6, 0.0));
                if (v != null && p.distanceToSqr(v) > 5.3) {
                    push(p, w.scale(Math.min(0.62, ((double)p.distanceTo(v) - 1.9) * 0.3)).add(0.0, p.getDeltaMovement().y, 0.0));
                }
            }

            if (t == at - 2) {
                snd(p, c.form == 66 ? "gust" : "whoosh", 0.6F, 1.15F);
            }

            if (t == at) {
                c.struck.clear();
                c.lastImpact = -1;

                for (LivingEntity v : m == Denji.Move.SLASH3 ? round(c, p, p.position(), 4.8) : front(c, p, c.form == 68 ? 6.0 : 5.0, 2.4, -0.05)) {
                    if (hit(c, p, v, m == Denji.Move.SLASH4 ? 8.0F : (m == Denji.Move.SLASH3 ? 9.0F : 6.0F))) {
                        if (c.form == 64) {
                            mark(c, p, v, 1);
                        }

                        if (m == Denji.Move.SLASH4) {
                            shove(v, w.scale(0.12).add(0.0, c.form == 66 ? 1.0 : 0.88, 0.0));
                            Flow.window(c, p, v, 4);
                        } else if (m == Denji.Move.SLASH3) {
                            shove(v, w.scale(0.9).add(0.0, 0.3, 0.0));
                        } else {
                            shove(v, w.scale(m == Denji.Move.SLASH1 ? 0.34 : 0.46).add(0.0, 0.08, 0.0));
                        }
                    }
                }
            }
        }
    }

    static int free(Combat c) {
        int f = c.form;

        return switch (c.move) {
            case SLASH1, SLASH2 -> second(f, c.move) > 0 ? 10 : 6;
            case SLASH3 -> f == 66 ? 12 : 10;
            case SLASH4 -> second(f, c.move) > 0 ? 11 : 8;
            case SHIFT -> c.form == c.target ? REVEAL[c.target - 63] + 6 : 1000;
            case EXECUTION -> BEATS[f - 63][BEATS[f - 63].length - 1] + 5;
            case COUNTER -> 10;
            case SLASH5 -> 12;
            case PARRY -> 3;
            case DASH -> f == 67 ? 7 : (f == 66 ? 8 : 6);
            case LUNGE -> 9;
            case GRIP -> f == 66 ? 13 : 9;
            case SMASH -> 16;
            case WAVE -> 12;
            case CROSS -> 16;
            case BURST -> f == 66 ? 20 : 11;
            case SIGNATURE -> f == 63 ? 22 : (f == 64 ? 8 : (f == 66 ? 14 : 14));
            case ULTIMATE -> f != 65 && f != 63 ? (f == 66 ? 37 : (f == 64 ? 22 : 18)) : 31;
            case FLURRY -> 22;
            case DODGE_BACK, DODGE_FORWARD, DODGE_LEFT, DODGE_RIGHT -> 6;
            default -> c.move.length - 3;
        };
    }

    static void register() {
        relic = Relics.ITEMS.register("dao_seal", () -> new Relics.Relic("dao_seal", ChatFormatting.GOLD));
    }

    static void tab(BuildCreativeModeTabContentsEvent e) {
        e.accept(relic);
    }

    static boolean holding(Player p) {
        return p != null && p.isAlive() && !p.isSpectator() && !p.isRemoved() && p.getMainHandItem().is((Item)relic.get());
    }

    static int xp(ServerPlayer p) {
        return Math.max(0, Math.min(9999, Ichigo.progress(p).getInt("DaoHits")));
    }

    static void earn(ServerPlayer p, int n) {
        Ichigo.progress(p).putInt("DaoHits", Math.min(9999, xp(p) + n));
    }

    static void activate(Combat c, ServerPlayer p) {
        if (Combat.knows(p, 8) && !p.isPassenger() && !p.isFallFlying()) {
            Shade.dismiss(p);
            c.clearAction();
            c.bound = 8;
            c.energy = Math.max(50, c.energy);
            Jin.shift(c, p, 63);
        }
    }

    static boolean change(ServerPlayer p, Denji.Key k) {
        Combat c = Combat.players.get(p);
        if (c != null && c.bound == 8 && is(c.form)) {
            int n = switch (k) {
                case START -> (c.form - 62) % 6;
                case BACK -> (c.form - 58) % 6;
                default -> k.ordinal() - Denji.Key.FORM_11.ordinal();
            };
            if (n >= 0 && n < 6) {
                if ((c.move == Denji.Move.IDLE || c.move != Denji.Move.EXECUTION && c.age >= free(c))
                    && c.form != 63 + n
                    && p.isAlive()
                    && !p.isSpectator()
                    && !p.isRemoved()
                    && !p.isSleeping()
                    && !p.isPassenger()
                    && !p.isFallFlying()
                    && p.tickCount >= c.parriedUntil
                    && c.thrownAt < 0
                    && !Saga.busy(p)
                    && !still(p)
                    && Combat.knows(p, 8)) {
                    c.next = null;
                    c.nextForm = 63 + n;
                    c.chain = 0;
                    c.lastSwitch = p.tickCount;
                    c.counterUntil = -1;
                    c.begin(p, Denji.Move.SHIFT);
                }

                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    static void patterns(Finale.Pattern[] all) {
        Finale.Shape[] shape = new Finale.Shape[]{
            Finale.Shape.CRATER, Finale.Shape.CAGE, Finale.Shape.LINE, Finale.Shape.CRATER, Finale.Shape.STAR, Finale.Shape.RING
        };
        double[] reach = new double[]{9.0, 14.0, 14.0, 9.0, 16.0, 18.0};

        for (int i = 0; i < 6; i++) {
            int[] b = BEATS[i];
            String hands = "RL".repeat(b.length).substring(0, b.length - 1) + "P";
            all[63 + i] = new Finale.Pattern(
                COLORS[i], reach[i], 3.4, 31.0F + (float)i * 1.25F, 1.48 + (double)i * 0.105, shape[i], hands, "wang_charge", "wang_heavy", "wang_sky", b
            );
        }
    }

    static void job(ServerLevel l, Wang.Act a) {
        Wang.Job j = new Wang.Job();
        j.act = a;
        JOBS.computeIfAbsent(l, x -> new ArrayList<>()).add(j);
    }

    static void later(Combat c, ServerPlayer p, int ticks, Runnable r) {
        job(p.serverLevel(), t -> {
            if (!present(c, p)) {
                return true;
            } else if (t < ticks) {
                return false;
            } else {
                r.run();
                return true;
            }
        });
    }

    static boolean present(Combat c, ServerPlayer p) {
        return Garou.acting(c, p) || p.isAlive() && !p.isRemoved() && Combat.players.get(p) == c && (is(c.form) || Garou.is(c.form));
    }

    @SubscribeEvent
    public static void world(LevelTickEvent e) {
        if (e.phase == Phase.END && e.level instanceof ServerLevel l) {
            List<Wang.Job> js = JOBS.get(l);
            if (js != null) {
                for (Wang.Job j : List.copyOf(js)) {
                    if (j.act.run(++j.t)) {
                        js.remove(j);
                    }
                }

                if (js.isEmpty()) {
                    JOBS.remove(l);
                }
            }

            if (!HALTS.isEmpty()) {
                long now = l.getGameTime();

                for (Wang.Halt h : List.copyOf(HALTS.values())) {
                    if (h.level == l && (now >= h.until || h.who.isRemoved() || !h.who.isAlive())) {
                        thaw(h);
                    }
                }

                PINS.removeIf(q -> q.level == l && q.tick(now));
            }
        }
    }

    @SubscribeEvent
    public static void unload(Unload e) {
        if (e.getLevel() instanceof ServerLevel l) {
            JOBS.remove(l);
            HALTS.values().removeIf(h -> h.level == l);
            PINS.removeIf(q -> q.level == l);
        }
    }

    private static Wang.Body body(Combat c) {
        return BODIES.computeIfAbsent(c, x -> new Wang.Body());
    }

    static void fx(LivingEntity by, int target, Vec3 at, Vec3 dir, int code, int data) {
        Denji.NET.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> by), new Denji.Impact(by.getId(), target, at, dir, code, data));
    }

    static void fx(ServerPlayer p, LivingEntity v, int code, int data) {
        fx(p, v.getId(), v.position(), Vec3.ZERO, code, data);
    }

    static void snd(LivingEntity e, String n, float vol, float pitch) {
        snd(e.level(), e.position().add(0.0, 1.0, 0.0), n, vol, pitch);
    }

    static void snd(Level l, Vec3 at, String n, float vol, float pitch) {
        l.playSound(
            null, at.x, at.y, at.z, Denji.sound("wang_" + n), SoundSource.PLAYERS, vol, pitch * (0.97F + l.random.nextFloat() * 0.06F)
        );
    }

    static boolean sound(Combat c, ServerPlayer p, String n, float vol) {
        String s = switch (n) {
            case "deflect", "parry", "guard", "counter" -> "stop";
            case "hit" -> "hit";
            case "impact_heavy" -> "heavy";
            case "dodge", "dodge_left", "dodge_right", "dodge_forward", "dodge_back" -> c.form == 68 ? "blink" : "dodge";
            case "shift" -> "rite" + (Mth.clamp(c.nextForm, 63, 68) - 63);
            default -> null;
        };
        if (n.equals("counter")) {
            return true;
        } else {
            if (s != null) {
                snd(p, s, vol * (n.equals("shift") ? 1.0F : 0.85F), 1.0F);
            }

            return true;
        }
    }

    static void impact(Combat c, ServerPlayer p, LivingEntity v, int how) {
        if (c.lastImpact != p.tickCount && !Combat.defending(v, p)) {
            c.lastImpact = p.tickCount;
            boolean blade = armed(c.form);

            String s = switch (c.form) {
                case 63 -> how >= 3 ? "flick" : "tap";
                case 64 -> "hit";
                case 65 -> "woodhit";
                case 66 -> how >= 3 ? "bones" : (c.age % 2 == 0 ? "hit" : "hit2");
                case 67 -> "steelhit";
                default -> how >= 3 ? "cutspace" : "hit2";
            };
            snd(v, s, how >= 3 ? 1.0F : 0.82F, blade ? 0.95F + 0.05F * (float)(c.age % 4) : 1.0F);
        }
    }

    static Vec3 flat(Vec3 v) {
        return v.multiply(1.0, 0.0, 1.0);
    }

    static Vec3 way(ServerPlayer p) {
        return Vec3.directionFromRotation(0.0F, p.getYRot());
    }

    static Vec3 right(Vec3 w) {
        return new Vec3(-w.z, 0.0, w.x);
    }

    static Vec3 mid(LivingEntity v) {
        return v.position().add(0.0, (double)v.getBbHeight() * 0.55, 0.0);
    }

    static Vec3 to(LivingEntity a, LivingEntity b) {
        Vec3 d = flat(b.position().subtract(a.position()));
        return d.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0.0F, a.getYRot()) : d.normalize();
    }

    static Vec3 point(ServerPlayer p, double range) {
        Vec3 a = p.getEyePosition();
        return p.level().clip(new ClipContext(a, a.add(p.getLookAngle().scale(range)), Block.COLLIDER, Fluid.NONE, p)).getLocation();
    }

    static Vec3 floor(ServerLevel l, Vec3 at, double deep) {
        BlockHitResult h = l.clip(new ClipContext(at.add(0.0, 0.6, 0.0), at.add(0.0, -deep, 0.0), Block.COLLIDER, Fluid.NONE, null));
        return h.getType() == Type.BLOCK ? h.getLocation() : at;
    }

    static void push(LivingEntity e, Vec3 v) {
        e.setDeltaMovement(v);
        e.hasImpulse = true;
        e.hurtMarked = true;
        if (v.y > -0.4) {
            e.fallDistance = 0.0F;
        }
    }

    static double light(LivingEntity v) {
        return v.isPassenger() ? 0.0 : Mth.clamp((1.0 - v.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)) / Math.max(1.0, (double)v.getBbWidth() * 0.7), 0.0, 1.0);
    }

    static boolean movable(LivingEntity v) {
        return light(v) > 0.05 && !Combat.elusive(v) && !still(v);
    }

    static void shove(LivingEntity v, Vec3 d) {
        if (movable(v)) {
            push(v, d.scale(Math.max(0.35, light(v))));
        }
    }

    static LivingEntity prey(Combat c, ServerPlayer p, double range) {
        for (int id : new int[]{c.lockId, c.acquire(p)}) {
            if (id >= 0 && p.level().getEntity(id) instanceof LivingEntity l && p.distanceToSqr(l) <= range * range && c.valid(p, l)) {
                return l;
            }
        }

        return c.ahead(p, range);
    }

    static Vec3 spot(Combat c, ServerPlayer p, double range) {
        LivingEntity v = prey(c, p, range);
        return v != null ? v.position() : floor(p.serverLevel(), point(p, range), 14.0);
    }

    static List<LivingEntity> front(Combat c, ServerPlayer p, double range, double wide, double cos) {
        Vec3 w = way(p);
        List<LivingEntity> r = c.nearby(p, range + 1.0);
        r.removeIf(
            v -> {
                Vec3 d = flat(v.position().subtract(p.position()));
                double n = Math.max(0.0, d.length() - (double)v.getBbWidth() * 0.5);
                return n > range
                    || Math.abs(v.getY() - p.getY()) > 3.6
                    || d.length() > 0.9 && d.normalize().dot(w) < cos
                    || Math.abs(d.x * w.z - d.z * w.x) > wide + (double)v.getBbWidth() * 0.5;
            }
        );
        r.sort(Comparator.comparingDouble(p::distanceToSqr));
        return r;
    }

    static List<LivingEntity> round(Combat c, ServerPlayer p, Vec3 at, double range) {
        return p.level()
            .getEntitiesOfClass(
                LivingEntity.class,
                new AABB(at, at).inflate(range, Math.max(3.0, range * 0.7), range),
                v -> flat(v.position().subtract(at)).length() <= range + (double)v.getBbWidth() * 0.5 && enemy(c, p, v)
            );
    }

    static boolean enemy(Combat c, ServerPlayer p, LivingEntity v) {
        if (v != p && v.isAlive() && !v.isSpectator() && !Shade.friendly(p, v) && !(v instanceof Ally) && !(v instanceof ArmorStand) && !p.isAlliedTo(v)) {
            if (v instanceof TamableAnimal t && t.isTame()) {
                return false;
            }

            if (v instanceof Player q && (!p.canHarmPlayer(q) || q.isCreative())) {
                return false;
            }

            return true;
        } else {
            return false;
        }
    }

    static List<LivingEntity> along(Combat c, ServerPlayer p, Vec3 a, Vec3 b, double wide) {
        return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(a, b).inflate(wide + 1.0), v -> {
            AABB x = v.getBoundingBox().inflate(wide);
            return (x.contains(a) || x.clip(a, b).isPresent()) && enemy(c, p, v);
        });
    }

    static boolean hit(Combat c, ServerPlayer p, LivingEntity v, float dmg) {
        if (present(c, p) && v.isAlive()) {
            Wang.Body b = body(c);
            if (b.open.getOrDefault(v.getUUID(), -1) > p.tickCount) {
                dmg *= 1.35F;
            }

            Wang.Halt h = HALTS.get(v.getUUID());
            if (h != null) {
                h.debt += dmg;
                h.count++;
                fx(p, v, 123, h.count);
                snd(v, "tap", 0.5F, 0.7F + 0.06F * (float)Math.min(8, h.count));
                return true;
            } else if (v instanceof Rival r && r.slipping() || Combat.slipping(v)) {
                return false;
            } else if (!Jin.strike(c, p, v, dmg, 0.0)) {
                return false;
            } else {
                if (p.tickCount < b.linkUntil && b.linked.contains(v.getUUID())) {
                    float share = dmg * 0.45F;
                    b.linkUntil = -b.linkUntil;

                    for (UUID id : b.linked) {
                        if (!id.equals(v.getUUID())) {
                            Entity var10 = p.serverLevel().getEntity(id);
                            if (var10 instanceof LivingEntity) {
                                LivingEntity o = (LivingEntity)var10;
                                if (o.isAlive() && o.distanceToSqr(v) < 900.0 && enemy(c, p, o)) {
                                    fx(p, v.getId(), o.position(), Vec3.ZERO, 116, o.getId() | 1073741824);
                                    Jin.strike(c, p, o, share, 0.0);
                                }
                            }
                        }
                    }

                    b.linkUntil = -b.linkUntil;
                }

                if (v instanceof Rival r) {
                    r.stagger(5);
                }

                Flow.hang(c, p, v, 0.0);
                return true;
            }
        } else {
            return false;
        }
    }

    static boolean send(Combat c, ServerPlayer p, LivingEntity v, float dmg, Vec3 dir, double speed, int ticks, float crash, double crater) {
        if (!(v instanceof Player) && !still(v) && movable(v)) {
            float k = Ichigo.multiplier(c.form);
            float left = v.getHealth();
            if (left > 2.0F && dmg * k >= left) {
                dmg = (left - 1.0F) / k;
            }
        }

        Wang.Halt h = HALTS.get(v.getUUID());
        if (!hit(c, p, v, dmg)) {
            return false;
        } else if (h != null) {
            h.after = () -> fling(c, p, v, dir, speed, ticks, crash, crater);
            return true;
        } else {
            fling(c, p, v, dir, speed, ticks, crash, crater);
            return true;
        }
    }

    static void fling(Combat c, ServerPlayer p, LivingEntity v, Vec3 dir, double speed0, int ticks0, float dmg, double crater) {
        if (v.isAlive() && movable(v)) {
            boolean human = v instanceof Player;
            double k = Math.max(0.45, light(v));
            double speed = Math.min(human ? 1.7 : 4.0, speed0 * k);
            int ticks = human ? Math.min(9, ticks0) : ticks0;
            Vec3 d = dir.normalize();
            Object token = new Object();
            FLUNG.put(v.getUUID(), token);
            Flight.forget(v);
            if (v instanceof ServerPlayer q) {
                Combat.thrown(q, p);
            }

            if (v instanceof Mob m) {
                m.getNavigation().stop();
            }

            if (v instanceof Rival r) {
                r.stagger(12);
            }

            fx(p, v.getId(), v.position(), d.scale(speed), 106, ticks);
            push(v, d.scale(speed).add(0.0, 0.08, 0.0));
            if (d.y < 0.7) {
                Flow.window(c, p, v, 4);
            }

            ServerLevel l = p.serverLevel();
            int[] walls = new int[]{0};
            job(l, t -> {
                if (FLUNG.get(v.getUUID()) != token) {
                    return true;
                } else if (!v.isAlive() || v.isRemoved() || v.level() != l || !present(c, p) || Combat.slipping(v)) {
                    FLUNG.remove(v.getUUID());
                    return true;
                } else if (still(v)) {
                    return false;
                } else {
                    v.fallDistance = 0.0F;
                    Vec3 m = mid(v);
                    Vec3 ahead = m.add(d.scale(speed * 1.3 + (double)v.getBbWidth() * 0.6));
                    BlockHitResult h = l.clip(new ClipContext(m, ahead, Block.COLLIDER, Fluid.NONE, v));
                    boolean floor = d.y < -0.3 && (v.onGround() || h.getType() == Type.BLOCK);
                    boolean wall = !floor && (h.getType() == Type.BLOCK || v.horizontalCollision && t > 1);
                    if (wall) {
                        int gone = 0;
                        if (walls[0]++ < 5 && Destruction.permitted(p, l)) {
                            for (double far = 0.4; far <= speed + 1.8; far += 0.9) {
                                gone += Destruction.carve(p, l, m.add(d.scale(far)), Math.max(1.5, (double)v.getBbWidth()), 1.1, d, false);
                            }
                        }

                        fx(p, v.getId(), h.getType() == Type.BLOCK ? h.getLocation() : m, d, 107, 1);
                        snd(v, "fissure", 0.9F, 1.1F);
                        if (gone == 0) {
                            FLUNG.remove(v.getUUID());
                            crash(c, p, v, h.getType() == Type.BLOCK ? h.getLocation().subtract(d.scale(0.5)) : m, dmg, crater * 0.7);
                            return true;
                        }

                        hit(c, p, v, 1.5F);
                    }

                    if (!floor && t < ticks) {
                        if (!human || t % 2 == 0) {
                            push(v, d.scale(speed * (1.0 - 0.35 * (double)t / (double)ticks)).add(0.0, 0.08, 0.0));
                        }

                        return false;
                    } else {
                        FLUNG.remove(v.getUUID());
                        if (!floor && (!(d.y < 0.5) || !(crater > 0.0) || l.noCollision(v, v.getBoundingBox().expandTowards(0.0, -3.2, 0.0)))) {
                            push(v, d.scale(speed * 0.35));
                        } else {
                            crash(c, p, v, floor(l, v.position(), 5.0), dmg, crater);
                        }

                        return true;
                    }
                }
            });
        }
    }

    static void crash(Combat c, ServerPlayer p, LivingEntity v, Vec3 at, float dmg, double crater) {
        push(v, new Vec3(0.0, 0.3, 0.0));
        if (dmg > 0.0F) {
            hit(c, p, v, dmg);
        }

        if (v instanceof Rival r) {
            r.landed(p);
        }

        ground(c, p, at, crater, v, dmg * 0.4F);
    }

    static void ground(Combat c, ServerPlayer p, Vec3 at, double crater, LivingEntity but, float dmg) {
        if (!(crater <= 0.0)) {
            ServerLevel l = p.serverLevel();
            if (crater >= 1.6) {
                Destruction.carve(p, l, at, crater, crater * 0.42, new Vec3(0.0, -1.0, 0.0), true);
            }

            fx(p, but == null ? -1 : but.getId(), at, new Vec3(0.0, -1.0, 0.0), 108, (int)(crater * 10.0));
            snd(l, at, crater >= 5.0 ? "sky" : (crater >= 2.6 ? "heavy" : "stomp"), (float)Math.min(3.0, 0.8 + crater * 0.26), crater >= 5.0 ? 1.0F : 1.05F);
            if (dmg > 0.4F) {
                for (LivingEntity o : round(c, p, at, crater * 1.1)) {
                    if (o != but) {
                        Vec3 d = flat(o.position().subtract(at));
                        if (hit(c, p, o, dmg)) {
                            shove(o, d.normalize().scale(0.5).add(0.0, 0.5, 0.0));
                        }
                    }
                }
            }
        }
    }

    static void root(ServerPlayer p, LivingEntity v, int ticks) {
        Combat.slow(p, v, ticks, 6);
        if (v instanceof Mob m) {
            m.getNavigation().stop();
        }

        if (v instanceof Rival r) {
            r.stagger(Math.min(12, ticks));
        }

        if (movable(v)) {
            push(v, new Vec3(0.0, Math.min(0.0, v.getDeltaMovement().y), 0.0));
        }
    }

    static void hold(LivingEntity v, Vec3 at) {
        if (movable(v)) {
            Vec3 d = at.subtract(v.position());
            double top = v instanceof Player ? 1.1 : 2.6;
            d = d.scale(0.55);
            if (d.length() > top) {
                d = d.normalize().scale(top);
            }

            push(v, d.add(0.0, 0.08, 0.0));
            v.fallDistance = 0.0F;
            if (v instanceof Mob m) {
                m.getNavigation().stop();
            }

            if (v instanceof Rival r) {
                r.stagger(4);
            }
        }
    }

    static boolean blink(ServerPlayer p, Vec3 want, LivingEntity face) {
        ServerLevel l = p.serverLevel();
        Vec3 old = p.position();
        Vec3 at = null;
        if (!p.isPassenger() && Double.isFinite(want.lengthSqr())) {
            label44:
            for (double y : new double[]{0.0, 0.6, 1.1, 2.0, -0.6, 3.0}) {
                for (double q : new double[]{0.0, 0.25, 0.5, 0.75}) {
                    Vec3 w = want.lerp(old, q).add(0.0, y, 0.0);
                    if (l.isInWorldBounds(BlockPos.containing(w))
                        && l.getWorldBorder().isWithinBounds(w.x, w.z)
                        && l.noCollision(p, p.getBoundingBox().move(w.subtract(old)).deflate(0.05))) {
                        at = w;
                        break label44;
                    }
                }
            }

            if (at != null && !(at.distanceToSqr(old) < 0.05)) {
                fx(p, p.getId(), old, at.subtract(old), 100, 0);
                if (face != null) {
                    Vec3 d = mid(face).subtract(at.add(0.0, (double)p.getEyeHeight(), 0.0));
                    float yaw = (float)Math.toDegrees(Math.atan2(-d.x, d.z));
                    float pitch = (float)Mth.clamp(-Math.toDegrees(Math.atan2(d.y, Math.max(0.1, Math.hypot(d.x, d.z)))), -60.0, 60.0);
                    p.connection.teleport(at.x, at.y, at.z, yaw, pitch);
                    p.setYBodyRot(yaw);
                    p.setYHeadRot(yaw);
                } else {
                    p.connection.teleport(at.x, at.y, at.z, 0.0F, 0.0F, EnumSet.of(RelativeMovement.X_ROT, RelativeMovement.Y_ROT));
                }

                push(p, Vec3.ZERO);
                p.fallDistance = 0.0F;
                Combat c = Combat.players.get(p);
                if (c != null) {
                    c.safeUntil = Math.max(c.safeUntil, p.tickCount + 45);
                    c.facing = way(p);
                    c.path = null;
                }

                fx(p, p.getId(), at, at.subtract(old), 101, 0);
                snd(l, at, "blink", 0.8F, 1.0F);
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    static boolean behind(ServerPlayer p, LivingEntity v, double far) {
        return blink(p, v.position().add(to(p, v).scale(far + (double)v.getBbWidth() * 0.5)), v);
    }

    static void hover(ServerPlayer p, double y) {
        push(p, new Vec3(p.getDeltaMovement().x * 0.5, y, p.getDeltaMovement().z * 0.5));
        p.fallDistance = 0.0F;
        Combat c = Combat.players.get(p);
        if (c != null) {
            c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60);
        }
    }

    static boolean still(LivingEntity v) {
        return HALTS.containsKey(v.getUUID());
    }

    static boolean freeze(Combat c, ServerPlayer p, LivingEntity v, int ticks) {
        long now = p.level().getGameTime();
        if (v != p && !Combat.elusive(v)) {
            if (v instanceof Player) {
                if (IMMUNE.getOrDefault(v.getUUID(), 0L) > now) {
                    return false;
                }

                ticks = Math.min(ticks, 28);
                IMMUNE.put(v.getUUID(), now + (long)ticks + 90L);
            }

            Wang.Halt h = HALTS.get(v.getUUID());
            if (h == null) {
                h = new Wang.Halt();
                h.who = v;
                h.level = p.serverLevel();
                h.by = p.getUUID();
                h.speed = v.getDeltaMovement();
                HALTS.put(v.getUUID(), h);
            }

            h.until = Math.max(h.until, now + (long)ticks);
            if (v instanceof ServerPlayer q) {
                Combat o = Combat.players.get(q);
                if (o != null && o.move == Denji.Move.EXECUTION) {
                    o.clearAction();
                }
            }

            v.setDeltaMovement(Vec3.ZERO);
            v.hurtMarked = true;
            fx(p, v, 102, (int)(h.until - now));
            return true;
        } else {
            return false;
        }
    }

    static void thaw(Wang.Halt h) {
        HALTS.remove(h.who.getUUID());
        LivingEntity v = h.who;
        if (!v.isRemoved() && v.isAlive()) {
            push(v, h.speed.scale(0.4));
            ServerPlayer p = h.level.getServer().getPlayerList().getPlayer(h.by);
            Combat c = p == null ? null : Combat.players.get(p);
            if (p != null && c != null && p.level() == h.level) {
                fx(p, v, 103, h.count);
                if (h.debt > 0.0F && (is(c.form) || Garou.is(c.form))) {
                    float d = Math.min(h.debt, v instanceof Player ? 60.0F : 200.0F);
                    if (h.after != null && !(v instanceof Player) && v.getHealth() > 2.0F) {
                        d = Math.min(d, (v.getHealth() - 1.0F) / Ichigo.multiplier(c.form));
                    }

                    if (Jin.strike(c, p, v, d, 0.0)) {
                        if (h.after != null) {
                            h.after.run();
                        } else {
                            shove(v, to(p, v).scale(0.7).add(0.0, 0.5, 0.0));
                        }
                    }
                }
            } else {
                Denji.NET
                    .send(
                        PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> v),
                        new Denji.Impact(v.getId(), v.getId(), v.position(), Vec3.ZERO, 103, 0)
                    );
            }
        }
    }

    static void resume(ServerPlayer p) {
        for (Wang.Halt h : List.copyOf(HALTS.values())) {
            if (h.by.equals(p.getUUID())) {
                thaw(h);
            }
        }

        for (Wang.Pin q : PINS) {
            q.until = 0L;
        }
    }

    static List<LivingEntity> halt(Combat c, ServerPlayer p, Vec3 at, double range, int ticks) {
        List<LivingEntity> r = new ArrayList<>();

        for (LivingEntity v : p.level()
            .getEntitiesOfClass(
                LivingEntity.class,
                new AABB(at, at).inflate(range),
                vx -> vx != p && vx.isAlive() && vx.distanceToSqr(at) < range * range && (!(vx instanceof Player qx) || enemy(c, p, qx)) && !p.isAlliedTo(vx)
            )) {
            if (r.size() < 80 && freeze(c, p, v, ticks)) {
                r.add(v);
            }
        }

        long now = p.level().getGameTime();

        for (Entity e : p.level()
            .getEntities(
                p,
                new AABB(at, at).inflate(range),
                ex -> (ex instanceof Projectile || ex instanceof ItemEntity || ex instanceof FallingBlockEntity || ex instanceof PrimedTnt) && !ex.isRemoved()
            )) {
            if (PINS.size() <= 160 && !PINS.stream().anyMatch(qx -> qx.e == e)) {
                Wang.Pin q = new Wang.Pin();
                q.e = e;
                q.level = p.serverLevel();
                q.at = e.position();
                q.v = e.getDeltaMovement();
                q.until = now + (long)ticks;
                q.grav = e.isNoGravity();
                e.setNoGravity(true);
                e.setDeltaMovement(Vec3.ZERO);
                e.hurtMarked = true;
                PINS.add(q);
            }
        }

        fx(p, -1, at, new Vec3(range, 0.0, 0.0), 127, ticks);
        return r;
    }

    @SubscribeEvent
    public static void living(LivingTickEvent e) {
        LivingEntity v = e.getEntity();
        if (v.level().isClientSide) {
            if (!STILL.isEmpty() || !LAZY.isEmpty()) {
                long now = v.level().getGameTime();
                if (STILL.getOrDefault(v.getId(), 0L) > now || LAZY.getOrDefault(v.getId(), 0L) > now && now % 3L != 0L) {
                    e.setCanceled(true);
                }
            }
        } else if (!HALTS.isEmpty() || !SLOWED.isEmpty()) {
            if (still(v)) {
                e.setCanceled(true);
            } else {
                Long s = SLOWED.get(v.getUUID());
                if (s != null) {
                    long now = v.level().getGameTime();
                    if (s <= now) {
                        SLOWED.remove(v.getUUID());
                    } else if (now % 3L != 0L) {
                        e.setCanceled(true);
                    }
                }
            }
        }
    }

    static void burn(Combat c, ServerPlayer p, LivingEntity v, int ticks) {
        fx(p, v, 134, ticks);
        job(p.serverLevel(), t -> {
            if (v.isAlive() && t <= ticks && present(c, p)) {
                if (t % 10 == 5) {
                    hit(c, p, v, 1.0F);
                }

                return false;
            } else {
                return true;
            }
        });
    }

    static void lazy(ServerPlayer p, LivingEntity v, int ticks) {
        if (v instanceof Player) {
            Combat.slow(p, v, ticks, 3);
            v.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, ticks, 2, false, false));
        } else {
            Long old = SLOWED.put(v.getUUID(), p.level().getGameTime() + (long)ticks);
            if (old == null || old - p.level().getGameTime() < 4L) {
                fx(p, v, 104, ticks + 6);
            }
        }
    }

    static void bolt(Combat c, ServerPlayer p, Vec3 from, Vec3 dir, double speed, int ticks, double wide, int kind, Wang.Met met, Consumer<Vec3> end) {
        Vec3 d = dir.normalize().scale(speed);
        Set<Integer> seen = new HashSet<>();
        ServerLevel l = p.serverLevel();
        fx(p, -1, from, d, 111, ticks | kind << 8);
        job(l, t -> {
            if (!present(c, p)) {
                return true;
            } else {
                Vec3 a = from.add(d.scale((double)(t - 1)));
                Vec3 b = from.add(d.scale((double)t));
                BlockHitResult h = l.clip(new ClipContext(a, b, Block.COLLIDER, Fluid.NONE, p));
                boolean wall = h.getType() == Type.BLOCK;

                for (LivingEntity v : along(c, p, a, wall ? h.getLocation() : b, wide)) {
                    if (seen.add(v.getId()) && !met.at(v, mid(v))) {
                        fx(p, -1, mid(v), d, 145, kind);
                        return true;
                    }
                }

                for (Projectile x : l.getEntitiesOfClass(Projectile.class, new AABB(a, b).inflate(wide), xx -> xx.getOwner() != p)) {
                    x.discard();
                }

                if (!wall && t < ticks) {
                    return false;
                } else {
                    Vec3 at = wall ? h.getLocation() : b;
                    fx(p, -1, at, d, 145, kind | (wall ? 16 : 0));
                    if (end != null && wall) {
                        end.accept(at);
                    }

                    return true;
                }
            }
        });
    }

    static void seek(Combat c, ServerPlayer p, Vec3 from, LivingEntity v, int ticks, int kind, Runnable there) {
        fx(p, v.getId(), from, Vec3.ZERO, 113, ticks | kind << 8);
        later(c, p, ticks, () -> {
            if (v.isAlive() && v.level() == p.level()) {
                there.run();
            }
        });
    }

    static int reflect(Combat c, ServerPlayer p, double range) {
        int n = 0;

        for (Projectile x : p.level()
            .getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(range), xx -> xx.getOwner() != p && xx.isAlive() && xx.getDeltaMovement().lengthSqr() > 0.01)) {
            Vec3 at = x.position();
            if (!(x.getDeltaMovement().dot(mid(p).subtract(at)) < 0.0)) {
                Entity home = x.getOwner();
                Vec3 d = (home != null && home.level() == p.level()
                        ? home.position().add(0.0, (double)home.getBbHeight() * 0.6, 0.0).subtract(at)
                        : x.getDeltaMovement().scale(-1.0))
                    .normalize();
                x.setOwner(p);
                x.setDeltaMovement(d.scale(2.1));
                if (x instanceof AbstractHurtingProjectile f) {
                    f.xPower = d.x * 0.1;
                    f.yPower = d.y * 0.1;
                    f.zPower = d.z * 0.1;
                }

                x.hasImpulse = true;
                x.hurtMarked = true;
                fx(p, -1, at, d, 120, 0);
                snd(p.level(), at, "reflect", 0.9F, 1.0F);
                n++;
            }
        }

        return n;
    }

    static boolean avoid(LivingAttackEvent e) {
        if (still(e.getEntity()) && !(e.getSource().getEntity() instanceof ServerPlayer)) {
        }

        if (e.getEntity() instanceof ServerPlayer p && !(e.getAmount() <= 0.0F) && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Combat c = Combat.players.get(p);
            if (c != null && is(c.form) && !Saga.busy(p)) {
                Entity d = e.getSource().getDirectEntity();
                if (!(d instanceof LivingEntity) && !(d instanceof Projectile)) {
                    return false;
                }

                LivingEntity var10000;
                label149: {
                    if (e.getSource().getEntity() instanceof LivingEntity l && l != p) {
                        var10000 = l;
                        break label149;
                    }

                    var10000 = null;
                }

                LivingEntity by = var10000;
                if (d instanceof LivingEntity l && still(l)) {
                    e.setCanceled(true);
                    return true;
                }

                Wang.Body b = body(c);
                Vec3 face = way(p);
                Vec3 from = flat(d.position().subtract(p.position())).normalize();
                boolean seen = from.dot(face) > 0.1;
                if (c.form == 63 && (c.move == Denji.Move.SIGNATURE && c.age <= 18 || c.move == Denji.Move.CROSS && c.age <= 7) && seen && by != null) {
                    e.setCanceled(true);
                    Vec3 tip = p.position().add(face.scale(1.05)).add(0.0, 1.4, 0.0);
                    if (d instanceof Projectile) {
                        reflect(c, p, 3.4);
                        return true;
                    }

                    fx(p, by.getId(), tip, from, 119, 0);
                    snd(p, "stop", 1.1F, 1.0F);
                    if (by.distanceToSqr(p) < 36.0 && enemy(c, p, by)) {
                        b.caught = by.getId();
                        if (c.move == Denji.Move.SIGNATURE) {
                            freeze(c, p, by, 9);
                            c.age = 17;
                        } else {
                            root(p, by, 14);
                        }
                    }

                    c.energy = Math.min(100, c.energy + 14);
                    c.gain(p, 25);
                    c.sync(p);
                    return true;
                }

                if (c.form == 64 && p.tickCount < b.wardUntil && b.ward == 64 && by != null) {
                    e.setCanceled(true);
                    fx(p, by.getId(), p.position().add(from.scale(1.2)).add(0.0, 1.3, 0.0), from, 136, 64);
                    snd(p, "reflect", 1.0F, 0.9F);
                    if (d instanceof Projectile) {
                        reflect(c, p, 3.4);
                    } else if (enemy(c, p, by) && hit(c, p, by, Math.min(24.0F, 5.0F + e.getAmount() * 1.6F))) {
                        mark(c, p, by, 1);
                        shove(by, from.scale(1.1).add(0.0, 0.4, 0.0));
                    }

                    c.counterUntil = p.tickCount + 24;
                    if (--b.charges <= 0) {
                        b.wardUntil = -1;
                    }

                    c.sync(p);
                    return true;
                }

                if (armed(c.form) && p.tickCount < b.wardUntil && b.ward == c.form && b.charges > 0) {
                    e.setCanceled(true);
                    b.charges--;
                    fx(p, by == null ? -1 : by.getId(), p.position().add(from.scale(1.3)).add(0.0, 1.2, 0.0), from, 136, c.form);
                    snd(p, c.form == 65 ? "woodhit" : "steelhit", 1.0F, 1.2F);
                    if (d instanceof Projectile) {
                        reflect(c, p, 3.4);
                    } else if (by != null && c.form == 67 && enemy(c, p, by)) {
                        seek(c, p, p.position().add(0.0, 2.4, 0.0), by, 5, 2, () -> hit(c, p, by, 7.0F));
                    }

                    c.counterUntil = p.tickCount + 20;
                    c.sync(p);
                    return true;
                }

                if (c.form == 63
                    && c.move == Denji.Move.IDLE
                    && by != null
                    && p.tickCount >= b.tiltReady
                    && c.energy >= 10
                    && c.thrownAt < 0
                    && p.tickCount >= c.parriedUntil) {
                    e.setCanceled(true);
                    b.tiltReady = p.tickCount + 55;
                    c.energy -= 10;
                    c.begin(p, p.getRandom().nextBoolean() ? Denji.Move.DODGE_LEFT : Denji.Move.DODGE_RIGHT);
                    b.stand = true;
                    push(p, new Vec3(0.0, Math.min(0.0, p.getDeltaMovement().y), 0.0));
                    c.counterUntil = p.tickCount + 26;
                    fx(p, by.getId(), p.getEyePosition(), from, 138, 0);
                    c.sync(p);
                    return true;
                }

                return false;
            }

            return false;
        }

        return false;
    }

    static void began(Combat c, ServerPlayer p, Denji.Move m) {
        Wang.Body b = body(c);
        b.stand = false;
        b.prey = null;
        b.many.clear();
        if (m != Denji.Move.CROSS && m != Denji.Move.SIGNATURE) {
            b.caught = -1;
        }

        if (m == Denji.Move.DASH) {
            push(p, new Vec3(p.getDeltaMovement().x * 0.3, Math.max(0.0, p.getDeltaMovement().y), p.getDeltaMovement().z * 0.3));
        }

        if (m.dodge()) {
            push(p, c.form == 68 ? Vec3.ZERO : c.facing.scale(c.form == 63 ? 0.62 : 0.89).add(0.0, Math.min(0.0, p.getDeltaMovement().y), 0.0));
        }

        if (m == Denji.Move.GUARD) {
            snd(p, c.form == 65 ? "wood" : (c.form == 67 ? "steel" : "whoosh"), 0.4F, 1.2F);
        }
    }

    static void mark(Combat c, ServerPlayer p, LivingEntity v, int n) {
        int k = Math.min(8, body(c).marks.merge(v.getUUID(), n, Integer::sum));
        body(c).marks.put(v.getUUID(), k);
        fx(p, v, 109, k);
    }

    static boolean tear(Combat c, ServerPlayer p, LivingEntity v) {
        Integer k = body(c).marks.remove(v.getUUID());
        if (k != null && v.isAlive()) {
            fx(p, v, 110, k);
            snd(v, "detonate", 0.7F + 0.08F * (float)k.intValue(), 1.1F - 0.03F * (float)k.intValue());
            if (hit(c, p, v, 3.2F * (float)k.intValue())) {
                shove(v, to(p, v).scale(0.25 + 0.06 * (double)k.intValue()).add(0.0, 0.25 + 0.05 * (double)k.intValue(), 0.0));
            }

            return true;
        } else {
            return false;
        }
    }

    static void tearAll(Combat c, ServerPlayer p, double range) {
        for (UUID id : List.copyOf(body(c).marks.keySet())) {
            Entity var7 = p.serverLevel().getEntity(id);
            if (var7 instanceof LivingEntity) {
                LivingEntity v = (LivingEntity)var7;
                if (v.distanceToSqr(p) < range * range) {
                    tear(c, p, v);
                }
            }
        }
    }

    static void field(Combat c, ServerPlayer p, Supplier<Vec3> at, double range, int ticks, int kind, BiConsumer<LivingEntity, Integer> each, Runnable end) {
        fx(p, -1, at.get(), new Vec3(range, 0.0, 0.0), 112, ticks | kind << 12);
        job(p.serverLevel(), t -> {
            if (!present(c, p)) {
                return true;
            } else {
                for (LivingEntity v : round(c, p, at.get(), range)) {
                    each.accept(v, t);
                }

                if (t < ticks) {
                    return false;
                } else {
                    if (end != null) {
                        end.run();
                    }

                    return true;
                }
            }
        });
    }

    static boolean hot(int t, int... at) {
        for (int a : at) {
            if (a == t) {
                return true;
            }
        }

        return false;
    }

    static LivingEntity first(List<LivingEntity> l) {
        return l.isEmpty() ? null : l.get(0);
    }

    static void pulse(Combat c, ServerPlayer p) {
        if (is(c.form)) {
            Wang.Body b = body(c);
            if (c.form == 68 && p.tickCount % 4 == 0 && (c.move != Denji.Move.SIGNATURE || c.age < 8)) {
                Map<Integer, Vec3> o = new HashMap<>();

                for (LivingEntity v : round(c, p, p.position(), 18.0)) {
                    if (o.size() < 24) {
                        o.put(v.getId(), v.position());
                    }
                }

                b.past.addLast(new Wang.Snap(p.position(), p.getHealth(), o));

                while (b.past.size() > 20) {
                    b.past.removeFirst();
                }
            } else if (c.form != 68 && !b.past.isEmpty()) {
                b.past.clear();
            }

            if (p.tickCount % 100 == 0) {
                b.marks.keySet().removeIf(id -> {
                    if (p.serverLevel().getEntity(id) instanceof LivingEntity vx && vx.isAlive()) {
                        return false;
                    }

                    return true;
                });
                b.open.values().removeIf(x -> x < p.tickCount);
            }
        }
    }

    static boolean intercept(Combat c, ServerPlayer p, int t) {
        return is(c.form) && step(c, p, t);
    }

    static boolean step(Combat c, ServerPlayer p, int t) {
        Denji.Move m = c.move;
        Wang.Body b = body(c);
        if (m == Denji.Move.SHIFT) {
            rite(c, p, t);
            return true;
        } else if (m == Denji.Move.EXECUTION) {
            finish(c, p, b, t);
            return true;
        } else if (m == Denji.Move.PARRY) {
            return true;
        } else if (m.dodge()) {
            slip(c, p, b, t);
            return true;
        } else {
            if (m.clip.startsWith("slash") && t == Combat.contactTime(m) - 2 || t == 5 && (m == Denji.Move.COUNTER || m == Denji.Move.WAVE)) {
                String s = switch (c.form) {
                    case 63 -> "whoosh";
                    case 64 -> "charm";
                    case 65 -> "wood";
                    case 66 -> "gust";
                    case 67 -> "steel";
                    default -> "whoosh";
                };
                snd(p, s, 0.62F, 1.05F);
            }

            second(c, p, m, t);
            switch (c.form) {
                case 63:
                    calm(c, p, b, m, t);
                    break;
                case 64:
                    seals(c, p, b, m, t);
                    break;
                case 65:
                    wood(c, p, b, m, t);
                    break;
                case 66:
                    loose(c, p, b, m, t);
                    break;
                case 67:
                    swords(c, p, b, m, t);
                    break;
                default:
                    king(c, p, b, m, t);
            }

            return true;
        }
    }

    static void slip(Combat c, ServerPlayer p, Wang.Body b, int t) {
        if (!b.stand) {
            if (c.form == 68) {
                if (t == 1) {
                    blink(p, p.position().add(c.facing.scale(5.5)), null);
                }
            } else {
                if (t == 1 && c.form == 64) {
                    fx(p, -1, p.position(), Vec3.ZERO, 139, 64);
                    snd(p, "charm", 0.5F, 1.2F);
                }

                if (t >= 2 && t <= 6 && !p.horizontalCollision) {
                    double k = new double[]{0.84, 0.77, 0.56, 0.35, 0.15}[t - 2] * (c.form == 63 ? 0.72 : (c.form == 66 ? 1.15 : 1.0));
                    push(p, c.facing.scale(k).add(0.0, Math.min(0.0, p.getDeltaMovement().y), 0.0));
                }
            }
        }
    }

    static void rite(Combat c, ServerPlayer p, int t) {
        int f = c.target;
        if (is(f)) {
            int at = REVEAL[f - 63];
            c.safeUntil = Math.max(c.safeUntil, p.tickCount + 40);
            if (t < at) {
                if (p.onGround()) {
                    push(p, new Vec3(0.0, 0.0, 0.0));
                }

                if (t % 6 == 0) {
                    for (LivingEntity v : round(c, p, p.position(), 4.0 + (double)t * 0.15)) {
                        Combat.slow(p, v, 14, f >= 66 ? 3 : 1);
                        if (f == 66) {
                            shove(v, to(p, v).scale(0.16));
                        }
                    }
                }
            }

            if (t == at) {
                c.form = f;
                c.nextForm = f;
                c.sprint(p);
                Wang.Body b = body(c);
                b.wardUntil = -1;
                double r = 4.5 + (double)(f - 63) * 0.9;

                for (LivingEntity vx : round(c, p, p.position(), r)) {
                    if (f == 68) {
                        freeze(c, p, vx, 24);
                    } else {
                        shove(vx, to(p, vx).scale(f == 63 ? 0.25 : 0.95).add(0.0, f == 63 ? 0.0 : 0.42, 0.0));
                    }
                }

                if (f >= 66) {
                    Destruction.carve(
                        p, p.serverLevel(), floor(p.serverLevel(), p.position().add(way(p).scale(-4.0)), 4.0), 1.6, 0.8, new Vec3(0.0, -1.0, 0.0), true
                    );
                }

                c.sync(p);
            }
        }
    }

    static void calm(Combat c, ServerPlayer p, Wang.Body b, Denji.Move m, int t) {
        Vec3 w = way(p);
        switch (m) {
            case SLASH1:
                if (t == 4) {
                    LivingEntity vx = first(front(c, p, 4.4, 1.6, 0.1));
                    if (vx != null && hit(c, p, vx, 7.0F)) {
                        fx(p, vx.getId(), mid(vx), w, 105, 0);
                        shove(vx, w.scale(0.12).add(0.0, 0.04, 0.0));
                    }
                }
                break;
            case SLASH2:
                if (t == 4) {
                    for (LivingEntity vxxxx : front(c, p, 4.0, 2.4, -0.1)) {
                        if (hit(c, p, vxxxx, 6.0F)) {
                            shove(vxxxx, w.scale(0.06));
                        }
                    }
                }
                break;
            case SLASH3:
                if (t == 7) {
                    LivingEntity vx = first(front(c, p, 4.4, 1.5, 0.1));
                    if (vx != null && hit(c, p, vx, 10.0F)) {
                        root(p, vx, 24);
                        b.open.put(vx.getUUID(), p.tickCount + 60);
                        fx(p, vx, 114, 24);
                    }
                }
                break;
            case SLASH4:
                if (t == 5) {
                    for (LivingEntity vxxx : front(c, p, 4.2, 1.8, 0.05)) {
                        if (hit(c, p, vxxx, 6.0F)) {
                            shove(vxxx, new Vec3(0.0, 0.12, 0.0));
                        }
                    }
                }
            case SHIFT:
            case EXECUTION:
            case PARRY:
            default:
                break;
            case COUNTER:
                if (t == 7) {
                    for (LivingEntity vxxx : front(c, p, 4.8, 1.8, 0.0)) {
                        fx(p, vxxx.getId(), mid(vxxx), w, 144, 1);
                        send(c, p, vxxx, 20.0F, w.add(0.0, 0.1, 0.0), 2.0, 10, 6.0F, 2.0);
                        snd(vxxx, "palm", 1.0F, 1.0F);
                    }
                }
                break;
            case SLASH5:
                if (t == 9) {
                    LivingEntity vx = first(front(c, p, 4.8, 1.7, 0.05));
                    if (vx != null) {
                        fx(p, vx.getId(), mid(vx), w, 105, 2);
                        if (send(c, p, vx, 16.0F, w.add(0.0, 0.13, 0.0), 2.35, 14, 8.0F, 2.6)) {
                            snd(vx, "flick", 1.2F, 1.0F);
                        }
                    }
                }
                break;
            case DASH:
                if (t == 3) {
                    LivingEntity vx = prey(c, p, 14.0);
                    snd(p, "step", 0.8F, 1.0F);
                    if (vx != null) {
                        behind(p, vx, 1.7);
                    } else {
                        blink(p, p.position().add(w.scale(9.0)), null);
                    }
                }
                break;
            case LUNGE:
                if (t == 3) {
                    b.prey = prey(c, p, 13.0);
                    if (b.prey != null) {
                        behind(p, b.prey, 1.4);
                    } else {
                        push(p, w.scale(0.9));
                    }
                }

                if (t == 6) {
                    LivingEntity v = b.prey != null ? b.prey : first(front(c, p, 4.4, 1.6, 0.0));
                    if (v != null && v.distanceToSqr(p) < 30.0 && hit(c, p, v, 11.0F)) {
                        snd(v, "tap", 1.0F, 0.9F);
                        root(p, v, 16);
                        b.open.put(v.getUUID(), p.tickCount + 90);
                        fx(p, v, 114, 90);
                    }
                }
                break;
            case GRIP:
                if (t == 6 && p.level().getEntity(c.target) instanceof LivingEntity v && enemy(c, p, v)) {
                    fx(p, v, 121, 22);
                    snd(p, "lift", 0.9F, 1.0F);
                    if (hit(c, p, v, 5.0F)) {
                        job(p.serverLevel(), k -> {
                            if (present(c, p) && v.isAlive() && k <= 22 && (k <= 4 || c.move == Denji.Move.GRIP || c.move == Denji.Move.IDLE)) {
                                hold(v, p.position().add(way(p).scale(2.1)).add(0.0, 0.55, 0.0));
                                return false;
                            } else {
                                return true;
                            }
                        });
                    }
                }
                break;
            case SMASH:
                if (t == 13) {
                    snd(p, "stomp", 0.9F, 1.1F);
                    LivingEntity v = prey(c, p, 13.0);
                    fissure(
                        c,
                        p,
                        p.position().add(w.scale(1.2)),
                        v == null ? w : to(p, v),
                        v == null ? 9 : (int)Math.min(12.0, flat(v.position().subtract(p.position())).length()),
                        1.5,
                        1.3,
                        17.0F,
                        0.95,
                        false
                    );
                }
                break;
            case WAVE:
                if (t == 9) {
                    snd(p, "gust", 1.0F, 1.0F);
                    bolt(c, p, p.getEyePosition().add(0.0, -0.3, 0.0).add(w.scale(0.8)), aim(c, p, 28.0), 1.8, 16, 1.0, 0, (vx, at) -> {
                        if (hit(c, p, vx, 12.0F)) {
                            shove(vx, w.scale(1.45).add(0.0, 0.3, 0.0));
                        }

                        snd(vx, "palm", 0.9F, 1.1F);
                        return false;
                    }, null);
                }
                break;
            case CROSS:
                if (t == 7) {
                    b.prey = b.caught >= 0 && p.level().getEntity(b.caught) instanceof LivingEntity x ? x : first(front(c, p, 4.6, 1.7, 0.1));
                    if (b.prey != null) {
                        fx(p, b.prey.getId(), p.position().add(w.scale(1.1)).add(0.0, 1.4, 0.0), w, 119, 1);
                        snd(p, "stop", 0.8F, 1.1F);
                        hit(c, p, b.prey, 5.0F);
                    }
                }

                if (b.prey != null && t >= 7 && t < 13) {
                    hold(b.prey, p.position().add(w.scale(1.5)).add(0.0, (double)(t - 7) * 0.2, 0.0));
                }

                if (t == 13 && b.prey != null) {
                    Vec3 d = w.scale(-1.0).add(right(w).scale(0.35)).add(0.0, 0.42, 0.0);
                    fx(p, b.prey.getId(), mid(b.prey), d, 144, 0);
                    send(c, p, b.prey, b.caught >= 0 ? 22.0F : 15.0F, d, 1.7, 10, 9.0F, 2.6);
                    snd(p, "gust", 1.0F, 0.9F);
                }
                break;
            case BURST:
                if (t == 10) {
                    Vec3 at = p.position();
                    snd(p, "gravity", 0.9F, 1.1F);

                    for (LivingEntity vxxx : round(c, p, at, 7.0)) {
                        hit(c, p, vxxx, 7.0F);
                    }

                    field(c, p, () -> at, 7.0, 44, 0, (vxxx, k) -> {
                        if (k % 5 == 1) {
                            Combat.slow(p, vxxx, 12, 5);
                            if (vxxx instanceof Rival r) {
                                r.stagger(5);
                            }
                        }

                        if (movable(vxxx) && !vxxx.onGround()) {
                            push(vxxx, new Vec3(vxxx.getDeltaMovement().x * 0.4, -0.9, vxxx.getDeltaMovement().z * 0.4));
                        }

                        if (k % 14 == 0) {
                            hit(c, p, vxxx, 2.5F);
                        }
                    }, null);
                }
                break;
            case SIGNATURE:
                if (t <= 18) {
                    reflect(c, p, 3.4);
                    if (t == 2) {
                        fx(p, -1, p.position().add(w.scale(1.05)).add(0.0, 1.4, 0.0), w, 136, 63);
                    }
                }

                if (t == 21) {
                    LivingEntity vx = b.caught >= 0 && p.level().getEntity(b.caught) instanceof LivingEntity x && x.isAlive()
                        ? x
                        : first(front(c, p, 5.2, 1.8, 0.1));
                    if (vx != null) {
                        Wang.Halt h = HALTS.get(vx.getUUID());
                        if (h != null) {
                            h.speed = Vec3.ZERO;
                            thaw(h);
                        }

                        fx(p, vx.getId(), mid(vx), w, 105, 3);
                        snd(vx, "flick", 1.3F, 0.8F);
                        snd(vx, "heavy", 1.1F, 1.0F);
                        send(c, p, vx, b.caught >= 0 ? 30.0F : 19.0F, w.add(0.0, 0.12, 0.0), 2.9, 18, 12.0F, 3.6);
                    } else {
                        snd(p, "flick", 0.8F, 1.0F);
                    }

                    b.caught = -1;
                }
                break;
            case ULTIMATE:
                if (t == 11) {
                    b.aim = floor(p.serverLevel(), spot(c, p, 20.0), 10.0);
                    fx(p, -1, b.aim, w, 118, 16657);
                    snd(p, "charge", 0.9F, 0.9F);
                }

                if (t >= 17 && t < 28 && b.aim != Vec3.ZERO) {
                    for (LivingEntity vx : round(c, p, b.aim, 6.5)) {
                        Combat.slow(p, vx, 6, 5);
                    }
                }

                if (t == 28) {
                    palm(c, p, b.aim, 6.5, 32.0F, 5.0);
                }
                break;
            case FLURRY:
                if (hot(t, 4, 7, 10, 13, 16)) {
                    List<LivingEntity> l = front(c, p, 4.8, 2.4, -0.2);

                    for (LivingEntity vx : l.subList(0, Math.min(3, l.size()))) {
                        if (hit(c, p, vx, 2.0F)) {
                            root(p, vx, 8);
                            if (!b.many.contains(vx)) {
                                b.many.add(vx);
                            }

                            fx(p, vx, 114, 24 - t);
                        }
                    }
                }

                if (t == 21) {
                    snd(p, "flick", 1.0F, 1.1F);

                    for (LivingEntity vxx : List.copyOf(b.many)) {
                        if (vxx.isAlive() && vxx.distanceToSqr(p) < 400.0) {
                            fx(p, vxx, 110, 5);
                            snd(vxx, "detonate", 0.8F, 1.2F);
                            if (hit(c, p, vxx, 15.0F)) {
                                shove(vxx, to(p, vxx).scale(0.9).add(0.0, 0.5, 0.0));
                            }
                        }
                    }
                }
        }
    }

    static Vec3 aim(Combat c, ServerPlayer p, double range) {
        LivingEntity v = prey(c, p, range);
        return v == null ? p.getLookAngle() : mid(v).subtract(p.getEyePosition().add(0.0, -0.3, 0.0)).normalize();
    }

    static void palm(Combat c, ServerPlayer p, Vec3 at, double r, float dmg, double crater) {
        snd(p.level(), at, "palm", 2.0F, 0.7F);

        for (LivingEntity v : round(c, p, at, r)) {
            if (hit(c, p, v, dmg)) {
                shove(v, flat(v.position().subtract(at)).normalize().scale(0.35).add(0.0, 0.65, 0.0));
            }
        }

        ground(c, p, at, crater, null, 0.0F);
    }

    static void fissure(Combat c, ServerPlayer p, Vec3 from, Vec3 d, int far, double wide, double deep, float dmg, double up, boolean open) {
        ServerLevel l = p.serverLevel();
        Set<Integer> seen = new HashSet<>();
        Vec3[] at = new Vec3[]{floor(l, from, 3.0)};
        fx(p, -1, at[0], d.scale((double)far), 135, open ? 1 : 0);
        job(l, t -> {
            if (!present(c, p)) {
                return true;
            } else {
                for (int i = 0; i < 2; i++) {
                    Vec3 n = floor(l, at[0].add(d).add(0.0, 1.2, 0.0), 4.0);
                    at[0] = n;

                    for (LivingEntity v : round(c, p, n, wide)) {
                        if (Math.abs(v.getY() - n.y) < 2.4 && seen.add(v.getId())) {
                            fx(p, v.getId(), v.position(), new Vec3(0.0, 1.0, 0.0), 115, open ? 1 : 0);
                            snd(v, "fissure", 0.9F, 1.0F);
                            if (hit(c, p, v, dmg)) {
                                shove(v, d.scale(0.2).add(0.0, up, 0.0));
                                Flow.window(c, p, v, 5);
                            }
                        }
                    }

                    if (open && (t * 2 + i) % 3 == 0) {
                        Destruction.carve(p, l, n, 1.7, deep, new Vec3(0.0, -1.0, 0.0), true);
                    }
                }

                if (t * 2 < far) {
                    return false;
                } else {
                    if (!open) {
                        fx(p, -1, at[0], new Vec3(0.0, 1.0, 0.0), 115, 2);
                        Destruction.carve(p, l, at[0], 1.9, deep, new Vec3(0.0, -1.0, 0.0), true);
                    }

                    return true;
                }
            }
        });
    }

    static void seals(Combat c, ServerPlayer p, Wang.Body b, Denji.Move m, int t) {
        Vec3 w = way(p);
        switch (m) {
            case SLASH1:
                if (t == 4) {
                    LivingEntity v = first(front(c, p, 4.6, 1.7, 0.05));
                    if (v != null && hit(c, p, v, 6.0F)) {
                        mark(c, p, v, 1);
                        snd(v, "charm", 0.8F, 1.0F);
                    }
                }
                break;
            case SLASH2:
                if (t == 4) {
                    for (LivingEntity vxxxx : front(c, p, 4.6, 2.8, -0.1)) {
                        if (hit(c, p, vxxxx, 7.0F)) {
                            mark(c, p, vxxxx, 1);
                        }
                    }
                }
                break;
            case SLASH3:
                if (t == 7) {
                    for (int i = -1; i <= 1; i++) {
                        bolt(c, p, p.position().add(0.0, 1.3, 0.0), w.add(right(w).scale((double)i * 0.24)), 1.3, 9, 0.6, 4, (vxxxx, atx) -> {
                            if (hit(c, p, vxxxx, 6.0F)) {
                                mark(c, p, vxxxx, 1);
                            }

                            return false;
                        }, null);
                    }
                }
                break;
            case SLASH4:
                if (t == 5) {
                    for (LivingEntity vxxx : front(c, p, 4.6, 2.0, 0.0)) {
                        if (hit(c, p, vxxx, 6.0F)) {
                            mark(c, p, vxxx, 1);
                            snd(vxxx, "seal", 0.7F, 1.3F);
                            shove(vxxx, new Vec3(0.0, 0.12, 0.0));
                        }
                    }
                }
            case SHIFT:
            case EXECUTION:
            case PARRY:
            default:
                break;
            case COUNTER:
                if (t == 7) {
                    fx(p, -1, p.position().add(w.scale(1.6)), w, 136, 1);
                    snd(p, "seal", 1.0F, 1.0F);

                    for (LivingEntity vxx : front(c, p, 5.2, 2.6, 0.0)) {
                        mark(c, p, vxx, 2);
                        send(c, p, vxx, 17.0F, w.add(0.0, 0.12, 0.0), 1.7, 8, 5.0F, 1.8);
                    }
                }
                break;
            case SLASH5:
                if (t == 9) {
                    snd(p, "seal", 1.0F, 1.1F);

                    for (LivingEntity vxx : front(c, p, 5.0, 2.6, 0.0)) {
                        if (hit(c, p, vxx, 9.0F)) {
                            mark(c, p, vxx, 1);
                            shove(vxx, w.scale(0.9).add(0.0, 0.35, 0.0));
                        }
                    }

                    tearAll(c, p, 22.0);
                }
                break;
            case DASH:
                if (t == 3) {
                    Vec3 trap = p.position();
                    if (blink(p, trap.add(w.scale(9.0)), null)) {
                        snd(p, "charm", 0.8F, 0.9F);
                        boolean[] shut = new boolean[]{false};
                        field(c, p, () -> trap, 2.3, 70, 5, (vx, k) -> {
                            if (!shut[0]) {
                                shut[0] = true;
                                root(p, vx, 34);
                                mark(c, p, vx, 2);
                                fx(p, vx, 137, 34);
                                snd(vx, "chain", 1.0F, 1.0F);
                                hit(c, p, vx, 4.0F);
                            }
                        }, null);
                    }
                }
                break;
            case LUNGE:
                if (t >= 2 && t <= 5) {
                    push(p, w.scale(1.15).add(0.0, Math.min(0.02, p.getDeltaMovement().y), 0.0));
                }

                if (t == 6) {
                    snd(p, "crack", 1.0F, 1.0F);
                    if (p.getHealth() > 6.0F && !p.isCreative()) {
                        p.setHealth(p.getHealth() - 2.0F);
                    }

                    for (LivingEntity v : front(c, p, 4.8, 1.9, 0.0)) {
                        fx(p, v.getId(), mid(v), w, 110, 4);
                        send(c, p, v, 18.0F, w.add(0.0, 0.1, 0.0), 1.9, 9, 7.0F, 2.4);
                        mark(c, p, v, 1);
                    }
                }
                break;
            case GRIP:
                if (t == 5 && p.level().getEntity(c.target) instanceof LivingEntity v && enemy(c, p, v)) {
                    List<LivingEntity> l = round(c, p, v.position(), 9.0);
                    l.sort(Comparator.comparingDouble(v::distanceToSqr));
                    b.linked.clear();

                    for (LivingEntity o : l.subList(0, Math.min(4, l.size()))) {
                        b.linked.add(o.getUUID());
                        fx(p, v.getId(), o.position(), Vec3.ZERO, 116, o.getId());
                        mark(c, p, o, 1);
                        if (o != v) {
                            shove(o, to(o, v).scale(Math.min(1.0, (double)o.distanceTo(v) * 0.14)).add(0.0, 0.2, 0.0));
                        }
                    }

                    b.linkUntil = p.tickCount + 170;
                    snd(v, "chain", 1.0F, 0.9F);
                    if (hit(c, p, v, 6.0F)) {
                        shove(v, to(v, p).scale(Math.min(1.5, (double)v.distanceTo(p) * 0.18)).add(0.0, 0.24, 0.0));
                    }
                }
                break;
            case SMASH:
                if (t == 5) {
                    b.aim = floor(p.serverLevel(), spot(c, p, 11.0), 8.0);
                    fx(p, -1, b.aim, w, 130, 10248);
                }

                if (t == 13) {
                    snd(p.level(), b.aim, "seal", 1.6F, 0.6F);

                    for (LivingEntity v : round(c, p, b.aim, 4.0)) {
                        if (hit(c, p, v, 21.0F)) {
                            root(p, v, 22);
                            mark(c, p, v, 2);
                        }
                    }

                    ground(c, p, b.aim, 3.0, null, 0.0F);
                }
                break;
            case WAVE:
                if (t == 9) {
                    bolt(c, p, p.position().add(0.0, 1.3, 0.0).add(w.scale(0.9)), aim(c, p, 28.0), 1.35, 20, 1.1, 1, (vx, atx) -> {
                        if (hit(c, p, vx, 10.0F)) {
                            hush(p, vx);
                        }

                        mark(c, p, vx, 1);
                        snd(vx, "seal", 1.0F, 0.9F);
                        return false;
                    }, null);
                }
                break;
            case CROSS:
                if (t == 7) {
                    LivingEntity vx = prey(c, p, 14.0);
                    if (vx != null) {
                        for (LivingEntity ox : round(c, p, vx.position(), 5.0)) {
                            if (b.many.size() < 4) {
                                b.many.add(ox);
                                fx(p, ox, 137, 26);
                                root(p, ox, 26);
                                snd(ox, "chain", 1.0F, 1.0F);
                                hit(c, p, ox, 5.0F);
                            }
                        }
                    }
                }

                if (t > 7 && t < 13) {
                    for (LivingEntity vx : b.many) {
                        hold(vx, vx.position().add(0.0, 0.12, 0.0));
                    }
                }

                if (t == 13) {
                    for (LivingEntity vx : b.many) {
                        if (vx.isAlive()) {
                            snd(vx, "seal", 1.0F, 0.9F);
                            fx(p, vx, 110, 3);
                            if (hit(c, p, vx, 14.0F)) {
                                mark(c, p, vx, 2);
                                shove(vx, to(vx, p).scale(Math.min(1.3, (double)vx.distanceTo(p) * 0.16)).add(0.0, 0.25, 0.0));
                            }
                        }
                    }
                }
                break;
            case BURST:
                if (t == 9) {
                    Vec3 at = p.position();
                    snd(p, "seal", 1.2F, 0.8F);
                    field(c, p, () -> at, 9.0, 80, 2, (vx, k) -> {
                        double r = flat(vx.position().subtract(at)).length();
                        if (r > 7.2 && r < 8.8) {
                            shove(vx, flat(at.subtract(vx.position())).normalize().scale(0.75).add(0.0, 0.12, 0.0));
                            if (k % 6 == 0) {
                                hit(c, p, vx, 3.0F);
                                snd(vx, "reflect", 0.5F, 1.2F);
                            }
                        }

                        if (k % 16 == 8) {
                            hit(c, p, vx, 3.0F);
                            mark(c, p, vx, 1);
                        }
                    }, null);
                }
                break;
            case SIGNATURE:
                if (t == 3) {
                    b.ward = 64;
                    b.charges = 3;
                    b.wardUntil = p.tickCount + 80;
                    fx(p, p.getId(), p.position(), w, 133, 16464);
                    snd(p, "charm", 1.0F, 0.8F);
                }
                break;
            case ULTIMATE:
                if (t == 12) {
                    b.aim = floor(p.serverLevel(), spot(c, p, 18.0), 8.0);
                    fx(p, -1, b.aim, w, 131, 48);
                    snd(p, "seal", 1.4F, 0.7F);
                }

                if (t == 14) {
                    for (LivingEntity v : round(c, p, b.aim, 5.5)) {
                        freeze(c, p, v, 46);
                        hit(c, p, v, 22.0F);
                        mark(c, p, v, 2);
                    }
                }

                if (t == 14) {
                    Vec3 at = b.aim;
                    later(c, p, 46, () -> {
                        snd(p.level(), at, "sky", 1.6F, 1.1F);
                        fx(p, -1, at, w, 110, 12);
                        ground(c, p, at, 4.0, null, 0.0F);
                    });
                }
                break;
            case FLURRY:
                if (hot(t, 4, 7, 10, 13, 16)) {
                    List<LivingEntity> l = round(c, p, p.position().add(w.scale(5.0)), 7.0);
                    l.sort(Comparator.comparingDouble(p::distanceToSqr));

                    for (LivingEntity v : l.subList(0, Math.min(3, l.size()))) {
                        seek(c, p, p.position().add(right(w).scale(t % 2 == 0 ? 0.7 : -0.7)).add(0.0, 1.4, 0.0), v, 4, 0, () -> {
                            if (hit(c, p, v, 3.0F)) {
                                mark(c, p, v, 1);
                            }
                        });
                    }

                    snd(p, "charm", 0.6F, 1.1F);
                }

                if (t == 22) {
                    tearAll(c, p, 24.0);
                }
        }
    }

    static void hush(ServerPlayer p, LivingEntity v) {
        fx(p, v, 114, 60);
        if (v instanceof ServerPlayer q) {
            Combat o = Combat.players.get(q);
            if (o != null) {
                o.energy = Math.max(0, o.energy - 35);
                o.drive = Math.max(0, o.drive - 15);

                for (int i = 0; i < o.readyAt.length; i++) {
                    if (i != 6) {
                        o.readyAt[i] = Math.max(o.readyAt[i], q.tickCount + 45);
                    }
                }

                o.sync(q);
            }
        } else {
            root(p, v, 22);
            v.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2, false, false), p);
        }
    }

    static void wood(Combat c, ServerPlayer p, Wang.Body b, Denji.Move m, int t) {
        Vec3 w = way(p);
        ServerLevel l = p.serverLevel();
        switch (m) {
            case SLASH1:
                if (t == 4) {
                    for (LivingEntity vxxxxxx : front(c, p, 5.4, 3.0, -0.1)) {
                        if (hit(c, p, vxxxxxx, 7.0F)) {
                            shove(vxxxxxx, right(w).scale(0.25));
                        }
                    }
                }
                break;
            case SLASH2:
                if (t == 4) {
                    for (LivingEntity vxxxxx : front(c, p, 5.4, 3.0, -0.1)) {
                        if (hit(c, p, vxxxxx, 8.0F)) {
                            shove(vxxxxx, right(w).scale(-0.25));
                        }
                    }
                }
                break;
            case SLASH3:
                if (t == 7) {
                    snd(p, "fly", 0.8F, 1.0F);
                    fx(p, -1, p.position().add(0.0, 1.2, 0.0), w.scale(10.0), 106, 266);
                    Set<Integer> out = new HashSet<>();
                    Set<Integer> back = new HashSet<>();
                    job(
                        l,
                        k -> {
                            if (present(c, p) && k <= 10) {
                                double r = k <= 5 ? (double)(k * 2) : (double)((10 - k) * 2);

                                for (LivingEntity vx : along(
                                    c,
                                    p,
                                    p.position().add(0.0, 1.1, 0.0).add(w.scale(Math.max(0.0, r - 2.0))),
                                    p.position().add(0.0, 1.1, 0.0).add(w.scale(r + 0.5)),
                                    0.9
                                )) {
                                    if ((k <= 5 ? out : back).add(vx.getId()) && hit(c, p, vx, 6.0F) && k > 5) {
                                        shove(vx, w.scale(-0.45).add(0.0, 0.12, 0.0));
                                    }
                                }

                                return false;
                            } else {
                                return true;
                            }
                        }
                    );
                }
                break;
            case SLASH4:
                if (t == 5) {
                    LivingEntity v = prey(c, p, 10.0);
                    if (v != null) {
                        fx(p, v, 115, 4);
                        if (hit(c, p, v, 9.0F)) {
                            shove(v, new Vec3(0.0, 0.88, 0.0));
                            Flow.window(c, p, v, 4);
                        }
                    }
                }
            case SHIFT:
            case EXECUTION:
            case PARRY:
            default:
                break;
            case COUNTER:
                if (t == 7) {
                    List<LivingEntity> v = front(c, p, 5.6, 2.2, 0.0);
                    Vec3 a = p.position();
                    if (!v.isEmpty()) {
                        blink(p, a.add(w.scale((double)Math.min(8.0F, v.get(0).distanceTo(p) + 3.0F))), null);
                        snd(p, "draw", 1.0F, 1.0F);
                    }

                    line(c, p, a.add(0.0, 1.1, 0.0), w, 8.0, 1.4, 4, 21.0F, 0.9);
                }
                break;
            case SLASH5:
                if (t == 9) {
                    line(c, p, p.position().add(0.0, 1.1, 0.0), w, 13.0, 1.1, 7, 17.0F, 1.0);
                }
                break;
            case DASH:
                if (t == 4) {
                    Vec3 a = p.position();
                    double far = Math.min(
                        10.0,
                        a.distanceTo(
                            p.level()
                                .clip(new ClipContext(p.getEyePosition(), p.getEyePosition().add(w.scale(10.0)), Block.COLLIDER, Fluid.NONE, p))
                                .getLocation()
                                .subtract(0.0, (double)p.getEyeHeight(), 0.0)
                        )
                    );
                    snd(p, "draw", 0.9F, 1.1F);
                    if (blink(p, a.add(w.scale(Math.max(1.0, far - 0.6))), null)) {
                        line(c, p, a.add(0.0, 1.1, 0.0), w, (double)((int)far + 1), 1.3, 5, 11.0F, 0.3);
                    }
                }
                break;
            case LUNGE:
                if (t == 2) {
                    b.from = p.position();
                }

                if (t >= 3 && t <= 5) {
                    push(p, w.scale(1.5).add(0.0, Math.min(0.02, p.getDeltaMovement().y), 0.0));
                }

                if (t == 6) {
                    fx(p, -1, p.position().add(0.0, 1.2, 0.0), w.scale(8.0), 117, 3);
                    snd(p, "draw", 0.8F, 1.25F);

                    for (LivingEntity vxxx : along(c, p, b.from.add(0.0, 1.1, 0.0), p.position().add(0.0, 1.1, 0.0).add(w.scale(7.0)), 0.7)) {
                        if (hit(c, p, vxxx, 15.0F)) {
                            root(p, vxxx, 8);
                            shove(vxxx, w.scale(0.5));
                        }
                    }
                }
                break;
            case GRIP:
                if (t == 5 && p.level().getEntity(c.target) instanceof LivingEntity v && enemy(c, p, v)) {
                    snd(p, "fly", 0.9F, 1.2F);
                    seek(c, p, p.position().add(0.0, 1.3, 0.0), v, 4, 1, () -> {
                        if (hit(c, p, v, 9.0F)) {
                            job(l, k -> {
                                if (v.isAlive() && k <= 9) {
                                    Vec3 q = p.position().add(way(p).scale(2.2));
                                    if (movable(v)) {
                                        Vec3 d = q.subtract(v.position());
                                        push(v, d.scale(0.34).add(0.0, 0.1, 0.0));
                                    }

                                    return false;
                                } else {
                                    return true;
                                }
                            });
                        }
                    });
                }
                break;
            case SMASH:
                if (t == 13) {
                    LivingEntity n = prey(c, p, 11.0);
                    Vec3 d = n == null ? w : to(p, n);
                    Vec3 a = p.position().add(d.scale(1.4));
                    fx(p, -1, a.add(0.0, 0.2, 0.0), d.scale(11.0), 117, 2);
                    snd(p, "heavy", 1.0F, 1.15F);

                    for (LivingEntity vxxxx : along(c, p, a.add(0.0, 1.0, 0.0), a.add(d.scale(10.0)).add(0.0, 1.0, 0.0), 1.2)) {
                        if (hit(c, p, vxxxx, 22.0F)) {
                            shove(vxxxx, d.scale(0.35).add(0.0, 0.55, 0.0));
                        }
                    }

                    for (int i = 0; i < 5; i++) {
                        Destruction.carve(p, l, floor(l, a.add(d.scale((double)i * 2.1)), 3.0), 1.5, 1.4, new Vec3(0.0, -1.0, 0.0), true);
                    }
                }
                break;
            case WAVE:
                if (t == 9) {
                    snd(p, "fly", 1.0F, 0.9F);
                    bolt(c, p, p.position().add(0.0, 1.1, 0.0), aim(c, p, 28.0), 1.7, 15, 1.6, 2, (vx, at) -> {
                        hit(c, p, vx, 12.0F);
                        return true;
                    }, null);
                }
                break;
            case CROSS:
                if (t == 7 || t == 13) {
                    for (LivingEntity v : front(c, p, 6.2, 3.0, -0.1)) {
                        if (hit(c, p, v, t == 7 ? 9.0F : 10.0F) && t == 7) {
                            root(p, v, 10);
                        }
                    }

                    snd(p, "wood", 0.8F, 1.1F);
                }

                if (t == 13) {
                    LivingEntity vx = prey(c, p, 9.0);
                    if (vx != null) {
                        Vec3 q = vx.position().add(to(p, vx).scale(2.4));
                        fx(p, vx.getId(), q, to(vx, p).scale(-1.0), 139, 65);
                        later(c, p, 3, () -> {
                            if (hit(c, p, v, 9.0F)) {
                                shove(v, w.scale(-0.3).add(0.0, 0.55, 0.0));
                            }
                        });
                    }
                }
                break;
            case BURST:
                if (t == 8) {
                    shield(c, p, b, 65, 4);
                }
                break;
            case SIGNATURE:
                if (t == 11) {
                    fx(p, p.getId(), p.position(), w, 133, 366);
                    snd(p, "fly", 1.0F, 0.8F);
                    Vec3[] at = new Vec3[]{p.position().add(0.0, 2.6, 0.0)};
                    job(l, k -> {
                        if (present(c, p) && k <= 110) {
                            if (k % 11 == 0) {
                                List<LivingEntity> o = round(c, p, p.position(), 15.0);
                                o.removeIf(vxx -> !p.hasLineOfSight(vxx));
                                o.sort(Comparator.comparingDouble(vxx -> vxx.distanceToSqr(at[0]) * (vxx.getId() == c.lockId ? 0.1 : 1.0)));
                                if (!o.isEmpty()) {
                                    LivingEntity vx = o.get(0);
                                    seek(c, p, at[0], vx, 7, 1, () -> {
                                        if (hit(c, p, vx, 5.5F)) {
                                            shove(vx, new Vec3(0.0, 0.16, 0.0));
                                        }
                                    });
                                    at[0] = mid(vx).add(p.getRandom().nextGaussian() * 1.6, 2.0, p.getRandom().nextGaussian() * 1.6);
                                }
                            }

                            return false;
                        } else {
                            return true;
                        }
                    });
                }
                break;
            case ULTIMATE:
                if (hot(t, 9, 16, 24)) {
                    b.aim = floor(l, spot(c, p, 22.0), 8.0);
                    fx(p, -1, b.aim, t == 9 ? right(w) : (t == 16 ? right(w).scale(-1.0) : w), 140, t == 24 ? 16642 : 16640 | (t == 9 ? 0 : 1));
                    snd(p, "fly", 1.1F, 0.65F);
                }

                if (hot(t, 13, 20, 28)) {
                    boolean e = t == 28;

                    for (LivingEntity vx : round(c, p, b.aim, 5.2)) {
                        if (hit(c, p, vx, e ? 22.0F : 11.0F)) {
                            if (e) {
                                shove(vx, new Vec3(0.0, 0.7, 0.0));
                            } else {
                                root(p, vx, 7);
                            }
                        }
                    }

                    snd(p.level(), b.aim, "woodhit", 1.4F, 0.6F);
                    if (e) {
                        ground(c, p, b.aim, 4.0, null, 0.0F);
                    }
                }
                break;
            case FLURRY:
                if (hot(t, 4, 7, 10, 13, 19)) {
                    snd(p, "wood", 0.7F, 1.0F + (float)t * 0.02F);

                    for (LivingEntity vxx : front(c, p, 5.8, 3.0, -0.1)) {
                        if (hit(c, p, vxx, t == 19 ? 11.0F : 4.0F)) {
                            if (t == 19) {
                                shove(vxx, w.scale(1.1).add(0.0, 0.42, 0.0));
                            } else {
                                root(p, vxx, 5);
                            }
                        }
                    }
                }
        }
    }

    static void line(Combat c, ServerPlayer p, Vec3 a, Vec3 d, double far, double wide, int wait, float dmg, double force) {
        List<LivingEntity> hit = along(c, p, a, a.add(d.scale(far)), wide);
        fx(p, -1, a, d.scale(far), 117, wait << 8);

        for (LivingEntity v : hit) {
            root(p, v, wait + 2);
        }

        later(c, p, wait, () -> {
            snd(p, "sheath", 0.8F, 1.1F);

            for (LivingEntity vx : hit) {
                if (vx.isAlive() && hit(c, p, vx, dmg)) {
                    shove(vx, d.scale(force).add(0.0, force * 0.42, 0.0));
                }
            }
        });
    }

    static void shield(Combat c, ServerPlayer p, Wang.Body b, int kind, int n) {
        b.ward = kind;
        b.charges = n;
        b.wardUntil = p.tickCount + 110;
        fx(p, p.getId(), p.position(), way(p), 133, 110 | kind << 8);
        snd(p, kind == 65 ? "fly" : "swords", 1.0F, 1.0F);
        job(p.serverLevel(), k -> {
            if (present(c, p) && c.form == kind && b.charges > 0 && p.tickCount < b.wardUntil) {
                if (k % 10 == 0) {
                    for (LivingEntity v : round(c, p, p.position(), 3.4)) {
                        if (hit(c, p, v, 3.0F)) {
                            shove(v, to(p, v).scale(0.4).add(0.0, 0.12, 0.0));
                        }
                    }
                }

                return false;
            } else {
                b.wardUntil = -1;
                if (present(c, p)) {
                    fx(p, p.getId(), p.position(), Vec3.ZERO, 133, 0);
                }

                return true;
            }
        });
    }

    static void loose(Combat c, ServerPlayer p, Wang.Body b, Denji.Move m, int t) {
        Vec3 w = way(p);
        ServerLevel l = p.serverLevel();
        switch (m) {
            case SLASH1:
                if (t == 4) {
                    for (LivingEntity vxxxxxxxxxxxx : front(c, p, 4.6, 1.9, 0.0)) {
                        if (hit(c, p, vxxxxxxxxxxxx, 6.0F)) {
                            shove(vxxxxxxxxxxxx, w.scale(0.1));
                        }
                    }
                }
                break;
            case SLASH2:
                if (t == 4) {
                    for (LivingEntity vxxxxxxxxxxx : front(c, p, 4.6, 2.3, -0.1)) {
                        if (hit(c, p, vxxxxxxxxxxx, 6.0F)) {
                            shove(vxxxxxxxxxxx, w.scale(0.06));
                        }
                    }
                }
                break;
            case SLASH3:
                if (t == 5) {
                    for (LivingEntity vxxxxxxxxxx : round(c, p, p.position(), 4.6)) {
                        if (hit(c, p, vxxxxxxxxxx, 7.0F)) {
                            shove(vxxxxxxxxxx, to(p, vxxxxxxxxxx).scale(0.1));
                        }
                    }
                }
                break;
            case SLASH4:
                if (t == 5) {
                    for (LivingEntity vxxxxxxxxx : front(c, p, 4.4, 1.9, 0.0)) {
                        if (hit(c, p, vxxxxxxxxx, 7.0F)) {
                            shove(vxxxxxxxxx, new Vec3(0.0, 0.14, 0.0));
                        }
                    }
                }
            case SHIFT:
            case EXECUTION:
            case PARRY:
            default:
                break;
            case COUNTER:
                if (t == 7) {
                    for (LivingEntity vxxxxxxxx : front(c, p, 5.0, 2.0, 0.0)) {
                        fx(p, vxxxxxxxx.getId(), mid(vxxxxxxxx), w, 144, 2);
                        send(c, p, vxxxxxxxx, 23.0F, w.add(0.0, 0.12, 0.0), 2.5, 11, 9.0F, 3.0);
                        snd(vxxxxxxxx, "bones", 1.0F, 0.9F);
                    }
                }
                break;
            case SLASH5:
                if (t == 9) {
                    for (LivingEntity vxxxxxxxx : front(c, p, 5.0, 2.3, 0.0)) {
                        if (vxxxxxxxx.onGround()) {
                            if (hit(c, p, vxxxxxxxx, 17.0F)) {
                                shove(vxxxxxxxx, w.scale(1.5).add(0.0, 0.45, 0.0));
                            }
                        } else {
                            send(c, p, vxxxxxxxx, 17.0F, w.scale(0.45).add(0.0, -1.0, 0.0), 2.4, 14, 9.0F, 3.0);
                        }
                    }

                    ground(c, p, floor(l, p.position().add(w.scale(2.0)), 4.0), 2.0, null, 0.0F);
                }
                break;
            case DASH:
                if (t == 1) {
                    snd(p, "whoosh", 1.0F, 0.85F);
                }

                if (t <= 5) {
                    push(p, w.scale(t <= 3 ? 1.85 : 1.0).add(0.0, Math.max(-0.1, Math.min(0.1, p.getLookAngle().y * 0.6)), 0.0));

                    for (LivingEntity vxxxxxxx : round(c, p, p.position(), 2.0)) {
                        if (c.struck.add(vxxxxxxx.getId()) && hit(c, p, vxxxxxxx, 7.0F)) {
                            shove(vxxxxxxx, w.scale(0.9).add(0.0, 0.4, 0.0));
                        }
                    }
                }
                break;
            case LUNGE:
                if (t == 2) {
                    b.prey = prey(c, p, 13.0);
                }

                if (t == 5 && b.prey != null) {
                    Vec3 a = p.position();
                    Vec3 d = to(p, b.prey);
                    blink(p, b.prey.position().subtract(d.scale(1.6 + (double)b.prey.getBbWidth() * 0.5)), b.prey);
                    fx(p, -1, a.add(0.0, 1.2, 0.0), p.position().subtract(a), 141, 16902);
                } else if (t >= 3 && t <= 5) {
                    push(p, w.scale(1.4));
                }

                if (t == 6) {
                    snd(p, "thunder", 1.0F, 1.0F);

                    for (LivingEntity vxxxx : b.prey != null ? List.of(b.prey) : front(c, p, 4.8, 1.8, 0.0)) {
                        if (vxxxx.distanceToSqr(p) < 30.0) {
                            Vec3 d = to(p, vxxxx);
                            fx(p, vxxxx.getId(), mid(vxxxx), d, 144, 3);
                            send(c, p, vxxxx, 18.0F, d.add(0.0, 0.1, 0.0), 2.3, 10, 8.0F, 2.6);
                        }
                    }
                }
                break;
            case GRIP:
                if (t == 3 && p.level().getEntity(c.target) instanceof LivingEntity v && enemy(c, p, v)) {
                    b.prey = v;
                    fx(p, v, 121, 9);
                    snd(p, "gravity", 0.9F, 1.3F);
                }

                if (b.prey != null && t > 3 && t < 11) {
                    hold(b.prey, p.position().add(w.scale(1.5)).add(0.0, t > 7 ? 1.1 : 0.4, 0.0));
                }

                if (t == 7 && b.prey != null) {
                    hit(c, p, b.prey, 5.0F);
                }

                if (t == 11 && b.prey != null && b.prey.distanceToSqr(p) < 40.0) {
                    send(c, p, b.prey, 17.0F, w.scale(0.4).add(0.0, -1.0, 0.0), 2.4, 8, 6.0F, 3.2);
                }
                break;
            case SMASH:
                if (t == 13) {
                    snd(p, "heavy", 1.2F, 0.9F);
                    LivingEntity v = prey(c, p, 15.0);
                    fissure(c, p, p.position().add(w.scale(1.6)), v == null ? w : to(p, v), 14, 2.1, 1.8, 21.0F, 0.9, true);
                }
                break;
            case WAVE:
                if (t == 9) {
                    snd(p, "roar", 1.0F, 1.0F);
                    bolt(c, p, p.position().add(0.0, 1.2, 0.0), aim(c, p, 26.0), 2.1, 11, 2.0, 5, (vx, atx) -> {
                        if (hit(c, p, vx, 13.0F)) {
                            shove(vx, w.scale(1.6).add(0.0, 0.36, 0.0));
                        }

                        return true;
                    }, atx -> {
                        for (double q = 0.0; q < 3.0; q++) {
                            Destruction.carve(p, l, atx.add(w.scale(q)), 2.0, 1.1, w, false);
                        }
                    });
                }
                break;
            case CROSS:
                if (t == 3) {
                    push(p, w.scale(0.85));
                }

                if (t == 7) {
                    b.many.addAll(front(c, p, 4.4, 2.0, 0.0));

                    for (LivingEntity vxxxxxx : b.many) {
                        if (hit(c, p, vxxxxxx, 9.0F)) {
                            shove(vxxxxxx, w.scale(0.12).add(0.0, 0.42, 0.0));
                            snd(vxxxxxx, "bones", 0.7F, 1.2F);
                        }
                    }
                }

                if (t == 13) {
                    for (LivingEntity vxxxxxxx : front(c, p, 5.0, 2.4, 0.0)) {
                        send(c, p, vxxxxxxx, 16.0F, w.scale(1.0).add(0.0, -0.12, 0.0), 2.0, 9, 8.0F, 2.6);
                    }
                }
                break;
            case BURST:
                if (hot(t, 6, 12, 18)) {
                    int i = t / 6 - 1;
                    double r = (double)(5 + i * 3);
                    Vec3 at = floor(l, p.position(), 3.0);
                    ground(c, p, at, new double[]{1.3, 1.5, 3.0}[i], null, 0.0F);
                    fx(p, -1, at, new Vec3(r, 0.0, 0.0), 115, 3);

                    for (LivingEntity vxxxxx : round(c, p, at, r)) {
                        if (Math.abs(vxxxxx.getY() - p.getY()) < 3.0 && hit(c, p, vxxxxx, i == 2 ? 12.0F : 5.0F)) {
                            shove(vxxxxx, to(p, vxxxxx).scale(i == 2 ? 0.7 : 0.1).add(0.0, 0.38 + (double)i * 0.22, 0.0));
                        }
                    }
                }
                break;
            case SIGNATURE:
                if (t == 3) {
                    c.untouchable = Math.max(c.untouchable, p.tickCount + 9);
                }

                if (t == 9) {
                    snd(p, "blaze", 1.0F, 1.0F);
                }

                if (t == 11) {
                    for (LivingEntity vx : front(c, p, 5.0, 2.4, -0.1)) {
                        if (hit(c, p, vx, 15.0F)) {
                            burn(c, p, vx, 60);
                            fling(c, p, vx, new Vec3(0.0, 1.0, 0.0), 1.5, 6, 0.0F, 0.0);
                            Flow.window(c, p, vx, 5);
                            b.prey = vx;
                        }
                    }
                }

                if (t == 12 && b.prey != null) {
                    push(p, new Vec3(0.0, 1.25, 0.0));
                    c.safeUntil = p.tickCount + 60;
                }
                break;
            case ULTIMATE:
                if (t == 12) {
                    b.aim = floor(l, spot(c, p, 14.0), 6.0);
                    fx(p, -1, b.aim, w, 125, 16918);
                    snd(p, "gravity", 1.4F, 0.7F);
                    b.many.addAll(round(c, p, b.aim, 9.0));
                }

                if (t >= 14 && t < 34) {
                    int i = 0;

                    for (LivingEntity vxx : b.many) {
                        if (vxx.isAlive()) {
                            double a = (double)(i++) * 2.4;
                            hold(
                                vxx,
                                b.aim
                                    .add(
                                        Math.cos(a) * Math.min(3.0, (double)i * 0.6),
                                        Math.min(5.5, (double)(t - 13) * 0.5),
                                        Math.sin(a) * Math.min(3.0, (double)i * 0.6)
                                    )
                            );
                            if (t == 20 || t == 26) {
                                hit(c, p, vxx, 5.0F);
                            }
                        }
                    }
                }

                if (t == 34) {
                    for (LivingEntity vxxx : b.many) {
                        if (vxxx.isAlive()) {
                            send(c, p, vxxx, 9.0F, new Vec3(0.0, -1.0, 0.0), 3.2, 12, 15.0F, 1.4);
                        }
                    }

                    Vec3 at = b.aim;
                    later(c, p, 2, () -> ground(c, p, at, 6.0, null, 0.0F));
                }
                break;
            case FLURRY:
                if (hot(t, 4, 7, 10, 13, 16, 19)) {
                    boolean e = t == 19;

                    for (LivingEntity v : front(c, p, 4.9, 2.4, -0.1)) {
                        if (e) {
                            send(c, p, v, 13.0F, w.add(0.0, 0.14, 0.0), 2.2, 10, 8.0F, 2.8);
                        } else if (hit(c, p, v, 4.0F)) {
                            root(p, v, 4);
                            shove(v, w.scale(0.2).add(0.0, 0.05, 0.0));
                        }
                    }

                    if (!e && t % 2 == 0) {
                        push(p, w.scale(0.3));
                    }
                }
        }
    }

    static void swords(Combat c, ServerPlayer p, Wang.Body b, Denji.Move m, int t) {
        Vec3 w = way(p);
        ServerLevel l = p.serverLevel();
        switch (m) {
            case SLASH1:
            case SLASH2:
                if (t == 4) {
                    double s = m == Denji.Move.SLASH1 ? 1.0 : -1.0;

                    for (LivingEntity v : front(c, p, 5.6, 3.0, -0.1)) {
                        if (hit(c, p, v, 7.0F)) {
                            shove(v, right(w).scale(0.2 * s));
                        }
                    }

                    LivingEntity vx = prey(c, p, 11.0);
                    if (vx != null) {
                        seek(c, p, p.position().add(right(w).scale(1.6 * s)).add(0.0, 2.2, 0.0), vx, 5, 2, () -> hit(c, p, v, 3.0F));
                    }
                }
                break;
            case SLASH3:
                if (t == 7) {
                    for (LivingEntity vxxxxxx : round(c, p, p.position(), 5.0)) {
                        if (hit(c, p, vxxxxxx, 11.0F)) {
                            shove(vxxxxxx, to(p, vxxxxxx).scale(0.45).add(0.0, 0.2, 0.0));
                        }
                    }
                }
                break;
            case SLASH4:
                if (t == 5) {
                    LivingEntity v = prey(c, p, 11.0);
                    if (v != null) {
                        fx(p, v, 115, 5);
                        if (hit(c, p, v, 9.0F)) {
                            shove(v, new Vec3(0.0, 0.95, 0.0));
                            Flow.window(c, p, v, 4);
                        }
                    }
                }
            case SHIFT:
            case EXECUTION:
            case PARRY:
            default:
                break;
            case COUNTER:
                if (t == 7) {
                    for (LivingEntity vxxxxxx : front(c, p, 6.0, 2.8, 0.0)) {
                        send(c, p, vxxxxxx, 20.0F, w.add(0.0, 0.16, 0.0), 1.7, 8, 6.0F, 2.0);
                        seek(c, p, p.position().add(0.0, 3.0, 0.0), vxxxxxx, 7, 2, () -> hit(c, p, v, 4.0F));
                    }
                }
                break;
            case SLASH5:
                if (t == 9) {
                    LivingEntity vxxxxxx = prey(c, p, 12.0);
                    snd(p, "swords", 0.8F, 1.2F);
                    if (vxxxxxx != null) {
                        for (int i = 0; i < 3; i++) {
                            Vec3 q = vxxxxxx.position().add(Math.cos((double)i * 2.09) * 5.0, 4.0, Math.sin((double)i * 2.09) * 5.0);
                            seek(c, p, q, vxxxxxx, 4 + i, 2, () -> {
                                if (hit(c, p, v, 6.5F) && i == 2) {
                                    shove(v, w.scale(1.2).add(0.0, 0.45, 0.0));
                                }
                            });
                        }
                    }
                }
                break;
            case DASH:
                if (t == 1) {
                    snd(p, "fly", 1.0F, 1.0F);
                    fx(p, p.getId(), p.position(), w, 106, 552);
                }

                Vec3 d = p.getLookAngle();
                push(
                    p,
                    new Vec3(d.x, Mth.clamp(d.y, -0.7, 0.62), d.z)
                        .normalize()
                        .scale(t < 5 ? 0.6 + (double)t * 0.12 : 1.12)
                        .add(0.0, t < 4 && p.onGround() ? 0.22 : 0.0, 0.0)
                );
                c.safeUntil = Math.max(c.safeUntil, p.tickCount + 40);

                for (LivingEntity vxxxxx : round(c, p, p.position(), 1.9)) {
                    if (Math.abs(vxxxxx.getY() - p.getY()) < 2.2 && c.struck.add(vxxxxx.getId()) && hit(c, p, vxxxxx, 8.0F)) {
                        shove(vxxxxx, w.scale(0.8).add(0.0, 0.42, 0.0));
                    }
                }

                if (p.horizontalCollision && t > 6 || p.isInWater()) {
                    c.age = Math.max(c.age, 39);
                }
                break;
            case LUNGE:
                if (t == 2) {
                    b.from = p.position();
                    LivingEntity vxx = prey(c, p, 14.0);
                    b.aim = vxx == null ? w : mid(vxx).subtract(mid(p)).normalize();
                    snd(p, "fly", 1.0F, 1.2F);
                }

                if (t >= 3 && t <= 6) {
                    push(p, b.aim.scale(1.9));
                }

                if (t == 7) {
                    fx(p, -1, b.from.add(0.0, 1.1, 0.0), p.position().subtract(b.from), 141, 17160);

                    for (LivingEntity vxx : along(c, p, b.from.add(0.0, 1.0, 0.0), p.position().add(0.0, 1.0, 0.0).add(b.aim.scale(2.5)), 1.2)) {
                        if (hit(c, p, vxx, 16.0F)) {
                            shove(vxx, w.scale(0.9).add(0.0, 0.4, 0.0));
                        }
                    }

                    push(p, b.aim.scale(0.4));
                }
                break;
            case GRIP:
                if (t == 5 && p.level().getEntity(c.target) instanceof LivingEntity v && enemy(c, p, v)) {
                    snd(p, "chain", 1.0F, 1.1F);
                    seek(
                        c,
                        p,
                        p.position().add(0.0, 1.4, 0.0),
                        v,
                        4,
                        3,
                        () -> {
                            if (hit(c, p, v, 7.0F)) {
                                job(
                                    l,
                                    k -> {
                                        if (v.isAlive() && k <= 10 && present(c, p)) {
                                            if (movable(v)) {
                                                push(
                                                    v,
                                                    p.position()
                                                        .add(way(p).scale(2.4))
                                                        .add(0.0, 0.5, 0.0)
                                                        .subtract(v.position())
                                                        .scale(0.34)
                                                        .add(0.0, 0.08, 0.0)
                                                );
                                            }

                                            return false;
                                        } else {
                                            return true;
                                        }
                                    }
                                );
                            }
                        }
                    );
                }
                break;
            case SMASH:
                if (t == 6) {
                    b.aim = floor(l, spot(c, p, 14.0), 8.0);
                    fx(p, -1, b.aim, w, 140, 17154);
                    snd(p, "fly", 1.0F, 0.6F);
                }

                if (t == 13) {
                    for (LivingEntity vxxx : round(c, p, b.aim, 4.6)) {
                        if (hit(c, p, vxxx, 22.0F)) {
                            shove(vxxx, flat(vxxx.position().subtract(b.aim)).normalize().scale(0.5).add(0.0, 0.6, 0.0));
                        }
                    }

                    ground(c, p, b.aim, 3.4, null, 0.0F);
                }
                break;
            case WAVE:
                if (t == 9) {
                    snd(p, "blaze", 0.9F, 1.1F);
                    bolt(c, p, p.position().add(0.0, 1.2, 0.0), aim(c, p, 30.0), 1.55, 18, 2.0, 3, (vx, atx) -> {
                        if (hit(c, p, vx, 12.0F)) {
                            burn(c, p, vx, 80);
                        }

                        return true;
                    }, atx -> ground(c, p, atx, 1.6, null, 0.0F));
                }
                break;
            case CROSS:
                if (t == 7 || t == 13) {
                    LivingEntity n = prey(c, p, 10.0);
                    Vec3 at = n == null ? p.position().add(w.scale(4.0)) : n.position();
                    fx(
                        p,
                        n == null ? -1 : n.getId(),
                        at.add(0.0, 1.1, 0.0),
                        t == 7 ? right(w) : right(w).scale(-1.0),
                        122,
                        17152 | (t == 13 ? 1 : 0)
                    );
                    snd(p, "steel", 1.0F, 1.0F);

                    for (LivingEntity vxxxx : round(c, p, at, 2.8)) {
                        if (hit(c, p, vxxxx, t == 7 ? 9.0F : 14.0F)) {
                            if (t == 7) {
                                root(p, vxxxx, 8);
                            } else {
                                shove(vxxxx, w.scale(0.5).add(0.0, 0.5, 0.0));
                            }
                        }
                    }
                }
                break;
            case BURST:
                if (t == 8) {
                    shield(c, p, b, 67, 4);
                }
                break;
            case SIGNATURE:
                if (t == 4) {
                    fx(p, p.getId(), p.position(), w, 133, 520);
                    snd(p, "swords", 0.9F, 1.0F);
                }

                if (t == 11) {
                    for (int i = 0; i < 8; i++) {
                        later(
                            c,
                            p,
                            1 + i * 2,
                            () -> {
                                List<LivingEntity> o = round(c, p, p.position(), 17.0);
                                o.removeIf(vxx -> !p.hasLineOfSight(vxx));
                                o.sort(Comparator.comparingDouble(vxx -> vxx.getId() == c.lockId ? 0.0 : p.distanceToSqr(vxx)));
                                if (!o.isEmpty()) {
                                    LivingEntity vxx = o.get(i % Math.min(3, o.size()));
                                    double a = (double)i * 0.785;
                                    Vec3 h = right(way(p));
                                    seek(
                                        c,
                                        p,
                                        p.position().add(h.scale(Math.cos(a) * 1.9)).add(0.0, 1.6 + Math.sin(a) * 1.9, 0.0),
                                        vxx,
                                        7,
                                        2,
                                        () -> hit(c, p, vx, 4.0F)
                                    );
                                }
                            }
                        );
                    }
                }
                break;
            case ULTIMATE:
                if (t == 13) {
                    Vec3 at = floor(l, spot(c, p, 22.0), 10.0);
                    snd(p.level(), at, "rain", 2.0F, 1.0F);
                    field(c, p, () -> at, 9.0, 32, 3, (vx, k) -> {
                        if (k > 5 && (k + vx.getId()) % 5 == 0 && hit(c, p, vx, 5.0F)) {
                            Combat.slow(p, vx, 10, 3);
                        }
                    }, () -> {
                        for (LivingEntity vx : round(c, p, at, 9.0)) {
                            if (hit(c, p, vx, 14.0F)) {
                                shove(vx, new Vec3(0.0, 0.7, 0.0));
                            }
                        }

                        ground(c, p, at, 4.6, null, 0.0F);
                    });
                }
                break;
            case FLURRY:
                if (t == 4) {
                    b.many.addAll(round(c, p, p.position().add(w.scale(4.0)), 5.5));
                    snd(p, "steel", 0.6F, 1.4F);
                }

                if (hot(t, 19, 20, 21, 22)) {
                    boolean e = t == 22;

                    for (LivingEntity vx : b.many) {
                        if (vx.isAlive()) {
                            fx(p, vx, 122, 17152 | t - 19);
                            if (hit(c, p, vx, e ? 10.0F : 5.0F) && e) {
                                shove(vx, to(p, vx).scale(0.8).add(0.0, 0.5, 0.0));
                            }
                        }
                    }

                    if (t == 19) {
                        snd(p, "swords", 1.0F, 1.3F);
                    }
                }
        }
    }

    static void king(Combat c, ServerPlayer p, Wang.Body b, Denji.Move m, int t) {
        Vec3 w = way(p);
        ServerLevel l = p.serverLevel();
        switch (m) {
            case SLASH1:
                if (t == 4) {
                    LivingEntity nx = prey(c, p, 9.0);
                    Vec3 at = nx == null ? p.position().add(w.scale(4.0)) : nx.position();
                    fx(p, nx == null ? -1 : nx.getId(), at.add(0.0, 1.1, 0.0), right(w), 122, 17408);
                    snd(l, at, "cutspace", 0.8F, 1.15F);

                    for (LivingEntity vxxxxx : round(c, p, at, 2.2)) {
                        if (hit(c, p, vxxxxx, 8.0F)) {
                            shove(vxxxxx, w.scale(0.2));
                        }
                    }
                }
                break;
            case SLASH2:
                if (t == 4) {
                    LivingEntity v = prey(c, p, 9.0);
                    if (v != null) {
                        fx(p, v.getId(), mid(v), w, 105, 4);
                        if (hit(c, p, v, 8.0F)) {
                            root(p, v, 6);
                        }
                    }
                }
                break;
            case SLASH3:
                if (t == 7) {
                    snd(p, "gravity", 0.7F, 1.4F);

                    for (LivingEntity vxxxxx : front(c, p, 8.0, 3.0, 0.0)) {
                        fx(p, vxxxxx.getId(), mid(vxxxxx), right(w), 144, 4);
                        send(c, p, vxxxxx, 11.0F, right(w).add(w.scale(0.2)).add(0.0, 0.12, 0.0), 1.6, 6, 5.0F, 1.6);
                    }
                }
                break;
            case SLASH4:
                if (t == 5) {
                    LivingEntity nx = prey(c, p, 10.0);
                    Vec3 at = nx == null ? p.position().add(w.scale(3.0)) : nx.position();
                    fx(p, -1, at, new Vec3(3.0, 0.0, 0.0), 125, 17420);
                    snd(l, at, "lift", 0.9F, 1.0F);

                    for (LivingEntity vxxxx : round(c, p, at, 3.2)) {
                        if (hit(c, p, vxxxx, 9.0F)) {
                            shove(vxxxx, new Vec3(0.0, 1.05, 0.0));
                            Flow.window(c, p, vxxxx, 4);
                        }
                    }
                }
            case SHIFT:
            case EXECUTION:
            case PARRY:
            default:
                break;
            case COUNTER:
                if (t == 7) {
                    for (LivingEntity vxxxx : front(c, p, 7.0, 2.6, 0.0)) {
                        freeze(c, p, vxxxx, 14);
                        send(c, p, vxxxx, 21.0F, w.add(0.0, 0.15, 0.0), 2.1, 10, 7.0F, 2.4);
                        snd(vxxxx, "halt", 0.7F, 1.3F);
                    }
                }
                break;
            case SLASH5:
                if (t == 7) {
                    LivingEntity v = prey(c, p, 13.0);
                    b.prey = v;
                    if (v != null) {
                        Vec3 d = to(p, v);
                        fx(p, v.getId(), v.position().add(d.scale(2.3)).add(0.0, 1.2, 0.0), d.scale(-1.0), 126, 1);
                        fx(p, -1, p.position().add(w.scale(1.3)).add(0.0, 1.3, 0.0), w, 126, 0);
                        snd(v, "portal", 1.0F, 1.0F);
                    }
                }

                if (t == 9 && b.prey != null && hit(c, p, b.prey, 18.0F)) {
                    snd(b.prey, "bones", 1.0F, 1.0F);
                    shove(b.prey, to(b.prey, p).scale(Math.min(1.7, 0.5 + (double)p.distanceTo(b.prey) * 0.12)).add(0.0, 0.5, 0.0));
                }
                break;
            case DASH:
                if (t == 3) {
                    LivingEntity v = c.lockId >= 0 ? prey(c, p, 26.0) : null;
                    if (v != null) {
                        behind(p, v, 1.9);
                    } else {
                        Vec3 a = p.getEyePosition();
                        Vec3 z = point(p, 24.0);
                        blink(
                            p,
                            z.subtract(p.getLookAngle().scale(0.8)).subtract(0.0, z.y < a.y - 0.5 ? 0.0 : (double)p.getEyeHeight() * 0.8, 0.0),
                            null
                        );
                    }
                }
                break;
            case LUNGE:
                if (t == 3) {
                    b.prey = prey(c, p, 15.0);
                    if (b.prey != null) {
                        freeze(c, p, b.prey, 8);
                        snd(b.prey, "tick", 1.0F, 1.2F);
                    }
                }

                if (t == 5) {
                    if (b.prey != null) {
                        behind(p, b.prey, 1.7);
                    } else {
                        blink(p, p.position().add(w.scale(8.0)), null);
                    }
                }

                if (t == 6 && b.prey != null) {
                    Vec3 d = way(p);
                    fx(p, b.prey.getId(), mid(b.prey), d, 122, 17410);
                    send(c, p, b.prey, 17.0F, d.add(0.0, 0.14, 0.0), 1.9, 9, 7.0F, 2.2);
                }
                break;
            case GRIP:
                if (t == 6) {
                    Vec3 at = p.level().getEntity(c.target) instanceof LivingEntity v
                        ? mid(v).add(0.0, 0.8, 0.0)
                        : p.getEyePosition().add(w.scale(6.0));
                    fx(p, -1, at, w, 124, 34);
                    snd(l, at, "hole", 1.4F, 1.0F);
                    job(l, k -> {
                        if (!present(c, p)) {
                            return true;
                        } else {
                            for (LivingEntity vx : round(c, p, at.subtract(0.0, 1.0, 0.0), 8.5)) {
                                if (movable(vx)) {
                                    Vec3 d = at.subtract(mid(vx));
                                    double r = Math.max(0.4, d.length());
                                    push(vx, vx.getDeltaMovement().scale(0.6).add(d.normalize().scale(Math.min(0.55, 1.5 / r))));
                                }

                                if (k % 7 == 0) {
                                    hit(c, p, vx, 2.5F);
                                }

                                if (k == 34 && hit(c, p, vx, 11.0F)) {
                                    shove(vx, mid(vx).subtract(at).normalize().scale(1.1).add(0.0, 0.4, 0.0));
                                }
                            }

                            return k >= 34;
                        }
                    });
                }
                break;
            case SMASH:
                if (t == 6) {
                    b.aim = floor(l, spot(c, p, 18.0), 10.0);
                    fx(p, -1, b.aim, new Vec3(4.2, 0.0, 0.0), 125, 17182);
                    snd(l, b.aim, "gravity", 1.2F, 0.7F);
                }

                if (t == 13) {
                    for (LivingEntity vxx : round(c, p, b.aim, 4.4)) {
                        if (hit(c, p, vxx, 22.0F) && movable(vxx)) {
                            push(vxx, new Vec3(0.0, -2.0, 0.0));
                        }
                    }

                    ground(c, p, b.aim, 4.2, null, 0.0F);
                    Vec3 at = b.aim;
                    field(c, p, () -> at, 4.4, 30, 1, (vxxx, k) -> {
                        Combat.slow(p, vxxx, 6, 6);
                        if (movable(vxxx)) {
                            push(vxxx, new Vec3(0.0, -1.0, 0.0));
                        }

                        if (k % 10 == 0) {
                            hit(c, p, vxxx, 2.0F);
                        }
                    }, null);
                }
                break;
            case WAVE:
                if (t == 9) {
                    Vec3 a = p.position().add(0.0, 1.2, 0.0);
                    Vec3 d = aim(c, p, 18.0);
                    fx(p, -1, a, d.scale(16.0), 122, 17417);
                    snd(p, "cutspace", 1.0F, 0.8F);

                    for (LivingEntity vxxx : along(c, p, a, a.add(d.scale(16.0)), 2.0)) {
                        if (hit(c, p, vxxx, 13.0F)) {
                            fx(p, vxxx.getId(), mid(vxxx), d, 126, 2);
                            Vec3 q = p.position().add(w.scale(2.6));
                            if (movable(vxxx) && !(vxxx instanceof Player) && l.noCollision(vxxx, vxxx.getBoundingBox().move(q.subtract(vxxx.position())))) {
                                vxxx.teleportTo(q.x, q.y, q.z);
                                root(p, vxxx, 14);
                            } else {
                                shove(vxxx, to(vxxx, p).scale(1.3).add(0.0, 0.2, 0.0));
                            }
                        }
                    }
                }
                break;
            case CROSS:
                if (t == 5) {
                    b.prey = prey(c, p, 13.0);
                    if (b.prey != null) {
                        Vec3 d = to(p, b.prey);
                        fx(p, b.prey.getId(), b.prey.position().add(d.scale(2.2)), d.scale(-1.0), 139, 68);
                        snd(b.prey, "appear", 1.0F, 1.0F);
                    }
                }

                if ((t == 7 || t == 13) && b.prey != null && b.prey.isAlive()) {
                    LivingEntity vxxx = b.prey;
                    fx(p, vxxx.getId(), mid(vxxx), t == 7 ? w : right(w), 122, 17409);
                    if (hit(c, p, vxxx, t == 7 ? 10.0F : 15.0F)) {
                        if (t == 7) {
                            root(p, vxxx, 8);
                        } else {
                            shove(vxxx, right(w).scale(0.8).add(0.0, 0.6, 0.0));
                        }
                    }
                }
                break;
            case BURST:
                if (t == 8) {
                    Vec3 at = floor(l, spot(c, p, 12.0), 6.0);
                    snd(l, at, "tick", 1.2F, 0.8F);
                    field(c, p, () -> at, 8.0, 110, 4, (vx, k) -> {
                        lazy(p, vx, 6);
                        if (k % 28 == 1) {
                            hit(c, p, vx, 4.0F);
                        }
                    }, null);
                    job(l, k -> {
                        if (k > 110) {
                            return true;
                        } else {
                            for (Projectile x : l.getEntitiesOfClass(Projectile.class, new AABB(at, at).inflate(8.0), xx -> xx.getOwner() != p)) {
                                if (x.getDeltaMovement().length() > 0.22) {
                                    x.setDeltaMovement(x.getDeltaMovement().normalize().scale(0.18));
                                    x.hurtMarked = true;
                                }
                            }

                            return false;
                        }
                    });
                }
                break;
            case SIGNATURE:
                if (t == 8) {
                    snd(p, "rewind", 1.2F, 1.0F);
                    fx(p, p.getId(), p.position(), Vec3.ZERO, 129, b.past.size());
                }

                if (t == 12 && !b.past.isEmpty()) {
                    Wang.Snap s = b.past.peekFirst();

                    for (Entry<Integer, Vec3> e : s.others().entrySet()) {
                        Entity q = l.getEntity(e.getKey());
                        if (q instanceof LivingEntity) {
                            LivingEntity v = (LivingEntity)q;
                            if (enemy(c, p, v) && v.distanceToSqr(p) < 900.0 && v.distanceToSqr(e.getValue()) < 900.0) {
                                hit(c, p, v, 8.0F);
                                if (!(v instanceof Player) && movable(v)) {
                                    fx(p, v.getId(), v.position(), e.getValue().subtract(v.position()), 129, 0);
                                    v.teleportTo(e.getValue().x, e.getValue().y, e.getValue().z);
                                }

                                root(p, v, 20);
                            }
                        }
                    }

                    if (s.health() > p.getHealth()) {
                        p.setHealth(Math.min(s.health(), p.getHealth() + 10.0F));
                    }

                    p.clearFire();
                    blink(p, s.at(), null);
                    b.past.clear();
                }
                break;
            case ULTIMATE:
                if (t == 13) {
                    snd(p, "halt", 1.6F, 1.0F);
                    Vec3 at = p.position();

                    for (LivingEntity v : halt(c, p, at, 24.0, 105)) {
                        if (enemy(c, p, v)) {
                            hit(c, p, v, 12.0F);
                        }
                    }

                    later(c, p, 99, () -> {
                        fx(p, -1, at, new Vec3(24.0, 0.0, 0.0), 128, 0);
                        snd(p, "resume", 1.6F, 1.0F);
                    });

                    for (int i = 1; i < 5; i++) {
                        later(c, p, i * 20, () -> snd(p, "tick", 0.7F, 1.0F));
                    }
                }
                break;
            case FLURRY:
                if (t == 3) {
                    LivingEntity n = prey(c, p, 11.0);
                    if (n != null) {
                        for (LivingEntity vx : round(c, p, n.position(), 3.4)) {
                            b.many.add(vx);
                            freeze(c, p, vx, 18);
                        }
                    }

                    if (n != null) {
                        snd(n, "halt", 0.8F, 1.3F);
                    }
                }

                if (hot(t, 4, 7, 10, 13, 16)) {
                    for (LivingEntity vx : b.many) {
                        if (vx.isAlive()) {
                            fx(p, vx.getId(), mid(vx), Vec3.ZERO, 122, 17408 | 3 + t % 4);
                            hit(c, p, vx, t == 16 ? 10.0F : 4.5F);
                        }
                    }
                }

                if (t == 21) {
                    for (LivingEntity vxx : b.many) {
                        snd(vxx, "shatter", 0.8F, 1.2F);
                    }
                }
        }
    }

    static LivingEntity mark(Combat c, ServerPlayer p) {
        if (p.level().getEntity(c.target) instanceof LivingEntity v && v.getUUID().equals(c.finishId) && v.isAlive() && v.distanceToSqr(p) < 6400.0) {
            return v;
        }

        return null;
    }

    static boolean chip(Combat c, ServerPlayer p, LivingEntity v, float dmg) {
        if (!(v instanceof Player) && !still(v)) {
            dmg = Math.min(dmg, Math.max(0.1F, (v.getHealth() - 1.0F) / Ichigo.multiplier(c.form)));
        }

        return hit(c, p, v, dmg);
    }

    static void over(Combat c, ServerPlayer p) {
        resume(p);
        c.move = Denji.Move.IDLE;
        c.age = 0;
        c.target = -1;
        c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60);
        c.sync(p);
    }

    static boolean slipped(Combat c, ServerPlayer p, LivingEntity v) {
        label28: {
            if (v instanceof Rival r && p.getRandom().nextFloat() < r.reads(0)) {
                FLUNG.remove(v.getUUID());
                r.answered(p, p.getRandom().nextBoolean() ? 1 : -1);
                break label28;
            }

            if (!(v instanceof ServerPlayer q) || !Combat.slipping(q) && !Combat.defending(q, p)) {
                return false;
            }
        }

        c.finisherReady = p.tickCount + 120;
        snd(v, "dodge", 1.0F, 1.0F);
        over(c, p);
        return true;
    }

    static void finish(Combat c, ServerPlayer p, Wang.Body b, int t) {
        int f = c.form;
        int end = BEATS[f - 63][BEATS[f - 63].length - 1];
        LivingEntity v = mark(c, p);
        if (v == null && t < end) {
            over(c, p);
        } else {
            c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60);
            p.fallDistance = 0.0F;
            if (t == 1) {
                snd(p, "charge", 1.0F, 1.0F);
            }

            if (v != null && t <= end + 1) {
                Vec3 w = to(p, v);
                ServerLevel l = p.serverLevel();
                if (t == 2 && f != 68 && (double)p.distanceTo(v) > (f == 64 ? 6.0 : (f == 65 ? 5.0 : 2.6))) {
                    blink(p, v.position().subtract(w.scale(f == 64 ? 4.5 : (f == 65 ? 4.0 : 1.8 + (double)v.getBbWidth() * 0.5))), v);
                }

                switch (f) {
                    case 63:
                        if (t < 8) {
                            root(p, v, 4);
                        }

                        if (t == 8) {
                            b.aim = w;
                            fx(p, v.getId(), mid(v), w, 105, 3);
                            snd(v, "tap", 1.2F, 0.7F);
                            snd(v, "heavy", 1.0F, 1.2F);
                            chip(c, p, v, 6.0F);
                            fling(c, p, v, w.add(0.0, 0.07, 0.0), 2.7, 13, 0.0F, 0.0);
                        }

                        if (t == 15) {
                            FLUNG.remove(v.getUUID());
                            blink(p, v.position().add(b.aim.scale(5.0)), v);
                        }

                        if (t > 15 && t < 20) {
                            shove(
                                v, p.position().add(way(p).scale(1.5)).subtract(v.position()).scale(1.0 / (double)(21 - t)).add(0.0, 0.08, 0.0)
                            );
                        }

                        if (t == 20) {
                            if (slipped(c, p, v)) {
                                return;
                            }

                            snd(v, "stop", 1.2F, 0.8F);
                            fx(p, v.getId(), mid(v), way(p), 119, 1);
                            chip(c, p, v, 6.0F);
                        }

                        if (t >= 20 && t < 28) {
                            hold(v, p.position().add(way(p).scale(1.25)).add(0.0, 0.5, 0.0));
                        }

                        if (t == 28) {
                            snd(p, "gust", 1.2F, 0.9F);
                            chip(c, p, v, 5.0F);
                            fling(c, p, v, new Vec3(0.0, 1.0, 0.0), 2.5, 8, 0.0F, 0.0);
                        }

                        if (t == 36) {
                            FLUNG.remove(v.getUUID());
                            blink(p, v.position().add(way(p).scale(-1.1)).add(0.0, 1.6, 0.0), v);
                            b.from = p.position();
                        }

                        if (t >= 36 && t < 46) {
                            hover(p, 0.085);
                            hold(v, p.position().add(way(p).scale(1.2)).add(0.0, -0.9, 0.0));
                        }

                        if (t == 42 && slipped(c, p, v)) {
                            return;
                        }

                        if (t == 46) {
                            fx(p, v.getId(), mid(v), new Vec3(0.0, -1.0, 0.0), 105, 3);
                            snd(v, "flick", 2.0F, 0.6F);
                            snd(v, "sky", 1.6F, 1.1F);
                            hit(c, p, v, 9.0F);
                            fling(c, p, v, new Vec3(0.0, -1.0, 0.0), 3.6, 16, 27.0F, 8.0);
                            push(p, new Vec3(0.0, 0.25, 0.0));
                        }
                        break;
                    case 64:
                        if (t == 1) {
                            b.from = v.position();
                        }

                        if (t >= 4 && t < 72) {
                            hold(v, b.from.add(0.0, Math.min(2.2, (double)t * 0.09), 0.0));
                        }

                        for (int i = 0; i < 8; i++) {
                            if (t == 6 + i * 4) {
                                fx(p, v, 131, 4096 | i << 8 | 72 - t);
                                snd(v, i % 2 == 0 ? "chain" : "seal", 1.0F, 0.9F + (float)i * 0.05F);
                                chip(c, p, v, 2.4F);
                            }
                        }

                        if (t == 38) {
                            fx(p, v.getId(), b.from, w, 132, 16424);
                            snd(p, "dao", 1.3F, 1.1F);
                        }

                        if (t == 46) {
                            blink(p, v.position().subtract(w.scale(1.5 + (double)v.getBbWidth() * 0.5)).subtract(0.0, 1.2, 0.0), v);
                        }

                        if (t == 48 && slipped(c, p, v)) {
                            return;
                        }

                        if (t == 50) {
                            chip(c, p, v, 5.0F);
                            mark(c, p, v, 8);
                            snd(v, "seal", 1.6F, 0.7F);
                        }

                        if (t == 60) {
                            snd(v, "charge", 1.2F, 0.8F);
                        }

                        if (t == 72) {
                            body(c).marks.remove(v.getUUID());
                            Vec3 at = floor(l, v.position(), 6.0);
                            fx(p, v.getId(), mid(v), w, 110, 20);
                            snd(v, "detonate", 2.0F, 0.6F);
                            snd(v, "sky", 2.0F, 1.0F);
                            hit(c, p, v, 31.0F);

                            for (LivingEntity oxxx : round(c, p, at, 8.0)) {
                                if (oxxx != v && hit(c, p, oxxx, 12.0F)) {
                                    shove(oxxx, flat(oxxx.position().subtract(at)).normalize().scale(0.8).add(0.0, 0.6, 0.0));
                                }
                            }

                            ground(c, p, at, 6.5, v, 0.0F);
                        }
                        break;
                    case 65:
                        if (t < 48) {
                            root(p, v, 4);
                        }

                        if (t == 12) {
                            fx(p, v.getId(), v.position(), w, 135, 294);
                            snd(p, "halt", 0.7F, 0.8F);
                        }

                        if (t == 23 && slipped(c, p, v)) {
                            return;
                        }

                        if (t == 26) {
                            b.from = p.position();
                            b.aim = w;
                            snd(p, "draw", 1.6F, 0.8F);
                            blink(p, v.position().add(w.scale(4.5 + (double)v.getBbWidth())), null);
                            fx(p, v.getId(), b.from.add(0.0, 1.2, 0.0), w.scale(20.0), 117, 5633);
                        }

                        if (t == 47) {
                            snd(p, "sheath", 1.5F, 1.0F);
                        }

                        if (t == 48) {
                            snd(v, "cutspace", 2.0F, 0.7F);
                            snd(v, "sky", 1.4F, 1.2F);
                            List<LivingEntity> all = along(
                                c, p, b.from.add(0.0, 1.1, 0.0), b.from.add(b.aim.scale(22.0)).add(0.0, 1.1, 0.0), 2.0
                            );

                            for (int i = 1; i < 10; i++) {
                                Vec3 g = floor(l, b.from.add(b.aim.scale((double)i * 2.2)), 4.0);
                                Destruction.carve(p, l, g, 1.7, 1.7, new Vec3(0.0, -1.0, 0.0), true);
                            }

                            if (hit(c, p, v, 44.0F)) {
                                shove(v, right(b.aim).scale(0.6).add(0.0, 0.8, 0.0));
                            }

                            for (LivingEntity oxx : all) {
                                if (oxx != v && hit(c, p, oxx, 20.0F)) {
                                    shove(oxx, right(b.aim).scale(0.6).add(0.0, 0.6, 0.0));
                                }
                            }
                        }
                        break;
                    case 66:
                        if (t < 22 && t > 2) {
                            hold(v, p.position().add(way(p).scale(1.7 + (double)v.getBbWidth() * 0.4)).add(0.0, t > 16 ? 0.4 : 0.0, 0.0));
                        }

                        if (hot(t, 6, 11, 16)) {
                            chip(c, p, v, 4.0F);
                            fx(p, v.getId(), mid(v), w, 144, 2);
                            snd(v, "bones", 0.9F, 1.1F);
                        }

                        if (t == 22) {
                            chip(c, p, v, 5.0F);
                            snd(v, "heavy", 1.0F, 1.0F);
                            fling(c, p, v, new Vec3(0.0, 1.0, 0.0), 2.3, 7, 0.0F, 0.0);
                            ground(c, p, floor(l, p.position(), 3.0), 2.0, v, 0.0F);
                        }

                        if (t == 29) {
                            FLUNG.remove(v.getUUID());
                            blink(p, v.position().subtract(w.scale(1.6)), v);
                        }

                        if (t >= 29 && t < 46) {
                            hover(p, 0.08);
                            hold(v, p.position().add(way(p).scale(1.6)).add(0.0, 0.1, 0.0));
                        }

                        if (hot(t, 30, 34, 38)) {
                            chip(c, p, v, 4.0F);
                            fx(p, v.getId(), mid(v), way(p), 144, 3);
                            snd(v, "hit", 1.0F, 0.9F);
                        }

                        if (t == 42 && slipped(c, p, v)) {
                            return;
                        }

                        if (t == 46) {
                            chip(c, p, v, 7.0F);
                            snd(v, "bones", 1.3F, 0.8F);
                            fling(c, p, v, way(p).scale(0.25).add(0.0, -1.0, 0.0), 3.4, 14, 0.0F, 4.0);
                        }

                        if (t > 46 && t < 76) {
                            hover(p, t < 58 ? 0.32 : 0.04);
                            root(p, v, 4);
                        }

                        if (t == 58) {
                            b.aim = floor(l, v.position(), 20.0);
                            fx(p, v.getId(), b.aim, w, 118, 4356114);
                            snd(p, "roar", 1.6F, 0.8F);
                        }

                        if (t == 76) {
                            palm(c, p, b.aim, 10.0, 32.0F, 9.0);
                            snd(l, b.aim, "sky", 3.0F, 0.8F);
                        }
                        break;
                    case 67:
                        if (t < 14) {
                            root(p, v, 4);
                        }

                        if (t == 6) {
                            chip(c, p, v, 4.0F);
                        }

                        if (t == 14) {
                            chip(c, p, v, 4.0F);
                            b.from = floor(l, v.position(), 6.0);
                        }

                        if (t >= 14 && t < 84) {
                            hold(v, b.from.add(0.0, Math.min(6.0, (double)(t - 13) * 0.6), 0.0));
                        }

                        if (t == 18) {
                            snd(p, "swords", 1.4F, 1.0F);
                            fx(p, v.getId(), b.from, w, 132, 17222);
                        }

                        if (t >= 18 && t < 86) {
                            hover(p, p.getY() < b.from.y + 5.0 ? 0.3 : 0.02);
                        }

                        if (hot(t, 28, 36, 44, 52)) {
                            fx(p, v.getId(), p.position().add(0.0, 9.0, 0.0), v.position().subtract(p.position()), 141, 256 | 4 + t % 5);
                        }

                        if (hot(t, 32, 40, 48, 56)) {
                            chip(c, p, v, 4.0F);
                            snd(v, "steelhit", 1.1F, 1.0F);
                        }

                        if (t == 62 && slipped(c, p, v)) {
                            return;
                        }

                        if (t == 70) {
                            fx(p, v.getId(), v.position(), new Vec3(0.0, -1.0, 0.0), 140, 17155);
                            snd(p, "rain", 1.5F, 0.8F);
                        }

                        if (t == 84) {
                            snd(v, "swords", 2.0F, 0.7F);
                            hit(c, p, v, 12.0F);
                            fling(c, p, v, new Vec3(0.0, -1.0, 0.0), 3.4, 14, 24.0F, 8.0);

                            for (LivingEntity ox : round(c, p, b.from, 9.0)) {
                                if (ox != v && hit(c, p, ox, 14.0F)) {
                                    shove(ox, new Vec3(0.0, 0.8, 0.0));
                                }
                            }
                        }
                        break;
                    default:
                        if (t == 4 && slipped(c, p, v)) {
                            return;
                        }

                        if (t == 6) {
                            b.aim = v.position();
                            snd(p, "halt", 2.0F, 1.0F);
                            halt(c, p, p.position(), 26.0, 80);
                            freeze(c, p, v, 80);
                        }

                        if (t == 12) {
                            fx(p, v.getId(), b.aim, w, 143, 74);
                            snd(p, "dao", 1.6F, 0.9F);
                        }

                        if (hot(t, 24, 34, 46, 58)) {
                            int i = t == 24 ? 0 : (t == 34 ? 1 : (t == 46 ? 2 : 3));
                            fx(p, v.getId(), mid(v), w, 122, 17408 | 3 + i);
                            snd(v, "cutspace", 1.0F, 0.8F + (float)i * 0.08F);
                            hit(c, p, v, 6.0F);
                        }

                        if (t == 66) {
                            fx(p, v.getId(), v.position().add(0.0, 2.0, 0.0), w, 142, 20);
                            snd(v, "crack", 1.6F, 0.8F);
                        }

                        if (t == 30 || t == 40 || t == 52 || t == 62 || t == 74) {
                            snd(p, "tick", 0.9F, 1.0F);
                        }

                        if (t == 84) {
                            fx(p, -1, p.position(), new Vec3(26.0, 0.0, 0.0), 128, 1);
                            snd(p, "resume", 2.0F, 1.0F);
                            snd(v, "shatter", 2.0F, 0.8F);
                            snd(v, "sky", 2.0F, 0.9F);
                            resume(p);
                            if (v.isAlive()) {
                                hit(c, p, v, 28.0F);
                                fling(c, p, v, w.scale(0.6).add(0.0, 0.8, 0.0), 1.6, 8, 0.0F, 0.0);
                            }

                            for (LivingEntity o : round(c, p, b.aim, 9.0)) {
                                if (o != v && hit(c, p, o, 16.0F)) {
                                    shove(o, flat(o.position().subtract(b.aim)).normalize().scale(0.9).add(0.0, 0.7, 0.0));
                                }
                            }

                            ground(c, p, floor(l, b.aim, 6.0), 9.0, v, 0.0F);
                        }
                }
            } else {
                if ((f == 63 || f == 66 || f == 67) && !p.onGround() && p.getDeltaMovement().y < -0.55) {
                    push(p, new Vec3(0.0, -0.55, 0.0));
                }
            }
        }
    }

    interface Act {
        boolean run(int var1);
    }

    private static final class Body {
        int ward;
        int wardUntil = -1;
        int charges;
        int tiltReady;
        int caught = -1;
        boolean stand;
        final Map<UUID, Integer> marks = new HashMap<>();
        final Map<UUID, Integer> open = new HashMap<>();
        final Set<UUID> linked = new HashSet<>();
        int linkUntil = -1;
        final ArrayDeque<Wang.Snap> past = new ArrayDeque<>();
        Vec3 from = Vec3.ZERO;
        Vec3 aim = Vec3.ZERO;
        LivingEntity prey;
        final List<LivingEntity> many = new ArrayList<>();

        private Body() {
        }
    }

    static final class Halt {
        LivingEntity who;
        ServerLevel level;
        long until;
        UUID by;
        float debt;
        int count;
        Vec3 speed;
        Runnable after;

        Halt() {
        }
    }

    private static final class Job {
        Wang.Act act;
        int t;

        private Job() {
        }
    }

    interface Met {
        boolean at(LivingEntity var1, Vec3 var2);
    }

    private static final class Pin {
        Entity e;
        ServerLevel level;
        Vec3 at;
        Vec3 v;
        long until;
        boolean grav;

        private Pin() {
        }

        boolean tick(long now) {
            if (this.e.isRemoved()) {
                return true;
            } else if (now >= this.until) {
                this.e.setDeltaMovement(this.v);
                this.e.setNoGravity(this.grav);
                this.e.hurtMarked = true;
                return true;
            } else {
                this.e.setPos(this.at);
                this.e.setDeltaMovement(Vec3.ZERO);
                if (this.e instanceof PrimedTnt t) {
                    t.setFuse(t.getFuse() + 1);
                }

                return false;
            }
        }
    }

    private static record Snap(Vec3 at, float health, Map<Integer, Vec3> others) {
    }
}
