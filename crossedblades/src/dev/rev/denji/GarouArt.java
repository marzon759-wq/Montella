package dev.rev.denji;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

final class GarouArt {
    static final int[] FINISH = new int[]{100, 96, 98, 104, 98, 110, 114, 126};
    static final int[] RITE = new int[]{46, 50, 56, 52, 56, 62, 64, 74};
    static final int[] REVEAL = new int[]{20, 24, 31, 29, 31, 33, 37, 44};
    static final int[][] BEATS = new int[][]{
        {8, 14, 20, 30, 34, 38, 42, 46, 72},
        {6, 10, 16, 22, 28, 34, 41, 45, 49, 53, 57, 71},
        {8, 12, 15, 18, 26, 29, 32, 35, 38, 41, 44, 52, 58, 70},
        {28, 32, 36, 40, 44, 70},
        {10, 14, 17, 20, 23, 26, 29, 32, 35, 38, 41, 44, 62, 72},
        {14, 24, 40, 48, 76},
        {8, 11, 14, 17, 22, 60, 63, 66, 69, 73, 88},
        {10, 18, 24, 30, 36, 56, 66, 98}
    };
    static final int[][][] CUTS = new int[][][]{
        {{4, 8}, {4, 8}, {6, 11}, {5, 9}, {9}, {6, 10}},
        {{4, 8}, {4, 8}, {6, 11}, {5, 9}, {9}, {6, 11}},
        {{4, 8}, {4, 8}, {6, 11}, {5, 9}, {9}, {6, 11}},
        {{4, 8}, {4, 8}, {6, 11}, {5, 9}, {9}, {6, 11}},
        {{3, 6, 9}, {3, 6, 9}, {5, 8, 12}, {4, 8}, {8}, {5, 8, 11}},
        {{6}, {6}, {8}, {7}, {11}, {7, 12}},
        {{4, 6, 8, 10}, {4, 8}, {7, 12}, {5, 9}, {9}, {5, 8, 11}},
        {{4, 8}, {4, 8}, {7, 12}, {5, 9}, {9}, {7}}
    };
    static final int[][] FLURRY = new int[][]{
        {4, 6, 8, 10, 12, 14, 17, 21},
        {4, 6, 8, 10, 13, 15, 17, 21},
        {4, 6, 8, 10, 12, 14, 17, 21},
        {4, 7, 10, 13, 16, 20},
        {3, 5, 7, 9, 11, 13, 15, 17, 21},
        {5, 9, 14, 20},
        {4, 6, 8, 10, 12, 14, 17, 21},
        {4, 7, 10, 13, 16, 21}
    };
    static final int[][] ULTIMATE = new int[][]{
        {8, 11, 14, 17, 20, 23, 26, 33},
        {8, 12, 16, 20, 24, 32},
        {8, 11, 14, 17, 20, 23, 31},
        {12, 16, 20, 32},
        {8, 10, 12, 14, 16, 19, 21, 23, 25, 32},
        {13, 20, 29},
        {14, 17, 20, 23, 33},
        {22, 24, 26, 28, 30, 32, 34}
    };
    static final int WILD = 223;
    static final int ART = 210;
    static final int GUARD = 211;
    static final int BREAK = 212;
    static final int CATCH = 213;
    static final int PERFECT = 214;
    static final int DEFLECT = 215;
    static final int GATE = 216;
    static final int ADAPT = 217;
    static final int BEAM = 218;
    static final int NUKE = 219;
    static final int STAR = 220;
    static final int VOLLEY = 221;
    static final int CLASH = 222;
    private static final Map<Combat, GarouArt.Mind> MINDS = new WeakHashMap<>();
    private static final List<Map<String, String>> VOICE = new ArrayList<>();
    private static int speaks = 90;
    static final String[] SOUNDS;
    private static final Field ALOFT;

    private GarouArt() {
    }

    static int length(int f, Denji.Move m) {
        return switch (m) {
            case EXECUTION -> FINISH[f - 90];
            case SHIFT -> RITE[f - 90];
            case SLASH1, SLASH2, DASH, LUNGE -> 14;
            case SLASH3, SLASH5, COUNTER, WAVE -> f == 95 && m == Denji.Move.SLASH5 ? 20 : 18;
            case SLASH4, GRIP -> 16;
            case ULTIMATE -> 42;
            case PARRY -> 10;
            default -> m.length;
        };
    }

    static int cut(Denji.Move m) {
        return switch (m) {
            case SLASH1 -> 0;
            case SLASH2 -> 1;
            default -> -1;
            case SLASH3 -> 2;
            case SLASH5 -> 4;
            case COUNTER -> 5;
            case SLASH4 -> 3;
        };
    }

    static int[] beats(int f, Denji.Move m) {
        int i = f - 90;
        int k = cut(m);
        if (k >= 0) {
            return CUTS[i][k];
        } else {
            return switch (m) {
                case EXECUTION -> BEATS[i];
                default -> new int[0];
                case LUNGE -> new int[]{6};
                case WAVE -> new int[]{9};
                case GRIP -> new int[]{6, 11};
                case ULTIMATE -> ULTIMATE[i];
                case FLURRY -> FLURRY[i];
                case CROSS -> new int[]{7, 13};
                case BURST -> i == 1 ? new int[]{12, 15, 18} : (i == 5 ? new int[]{6, 12, 18} : (i == 7 ? new int[]{18} : new int[]{6, 9, 12, 15, 18}));
                case SMASH -> new int[]{13};
                case SIGNATURE -> i == 0 ? new int[]{20} : (i != 1 && i != 7 ? (i == 2 ? new int[]{6, 9, 13} : new int[]{11}) : new int[]{11, 15});
            };
        }
    }

    static int free(Combat c) {
        int f = c.form;
        int k = cut(c.move);
        if (k >= 0) {
            int[] b = CUTS[f - 90][k];
            return b[b.length - 1] + (k != 4 && f != 95 ? 2 : 3);
        } else {
            return switch (c.move) {
                case EXECUTION -> BEATS[f - 90][BEATS[f - 90].length - 1] + (f == 97 ? 14 : 6);
                case SHIFT -> c.form == c.target ? REVEAL[c.target - 90] + 8 : 1000;
                default -> c.move.length - 3;
                case DASH -> 7;
                case LUNGE -> 9;
                case WAVE -> 12;
                case GRIP -> 13;
                case ULTIMATE -> f == 97 ? 36 : 35;
                case PARRY -> 3;
                case FLURRY -> 22;
                case CROSS -> 15;
                case BURST -> 20;
                case SMASH -> 16;
                case SIGNATURE -> Garou.mem(c).clone != null ? 20 : (f == 90 ? 22 : (f != 91 && f != 97 && f != 92 ? 14 : 17));
                case DODGE_BACK, DODGE_FORWARD, DODGE_LEFT, DODGE_RIGHT -> 6;
            };
        }
    }

    static void contact(Combat c, LivingEntity v, int how) {
        speaks = c.form;
        Audio30.contact(c, v, how);
    }

    static void cue(ServerPlayer p, int f, String n, float vol) {
        if (Garou.is(f)) {
            speaks = f;
        }

        switch (n) {
            case "guard":
                snd(p, f == 90 ? "wang_whoosh" : (f >= 95 ? "wang_stomp" : "sung_swift"), 0.35F * vol, 1.3F);
                break;
            case "deflect":
            case "parry":
                snd(p, "wang_stop", 0.8F * vol, f == 95 ? 0.8F : (f == 90 ? 1.35F : 1.1F));
                if (f == 90) {
                    snd(p, "wang_palm", 0.5F, 1.5F);
                }

                if (f >= 95) {
                    snd(p, "wang_heavy", 0.4F, 1.3F);
                }
                break;
            case "hit":
                snd(p, "wang_hit2", 0.7F * vol, 1.0F);
                break;
            case "impact_heavy":
                snd(p, "wang_heavy", 0.8F * vol, 1.0F);
                break;
            default:
                if (n.startsWith("dodge")) {
                    snd(p, f == 97 ? "wang_blink" : (f == 96 ? "wang_gust" : (f == 95 ? "wang_step" : "wang_dodge")), 0.7F * vol, f == 94 ? 1.3F : 1.0F);
                } else if (n.equals("dash") || n.equals("lunge")) {
                    snd(p, f == 92 ? "wang_step" : (f == 97 ? "wang_blink" : "wang_whoosh"), 0.7F * vol, 0.95F);
                }
        }
    }

    static void clashed(Combat c, ServerPlayer p, Vec3 at, Vec3 way) {
        if (Garou.is(c.form)) {
            Wang.fx(p, -1, at, way, 222, c.form);
        }
    }

    static GarouArt.Mind mind(Combat c) {
        return MINDS.computeIfAbsent(c, x -> new GarouArt.Mind());
    }

    static void art(Combat c, ServerPlayer p, LivingEntity v, Vec3 at, Vec3 dir, int phase) {
        Wang.fx(p, v == null ? -1 : v.getId(), at, dir, 210, c.move.ordinal() << 8 | phase);
    }

    private static void snd(LivingEntity e, String n, float vol, float pitch) {
        n = VOICE.get(speaks - 90).getOrDefault(n.substring(n.indexOf(95) + 1), n);
        Luffy.at(e, n, vol, Math.max(0.55F, 0.55F * pitch + 0.45F) * (0.96F + e.getRandom().nextFloat() * 0.08F));
    }

    private static boolean hot(int t, int... at) {
        for (int a : at) {
            if (a == t) {
                return true;
            }
        }

        return false;
    }

    private static int which(int t, int[] at) {
        for (int i = 0; i < at.length; i++) {
            if (at[i] == t) {
                return i;
            }
        }

        return -1;
    }

    private static LivingEntity first(List<LivingEntity> l) {
        return l.isEmpty() ? null : l.get(0);
    }

    static boolean land(Combat c, ServerPlayer p, LivingEntity v, float dmg, int weight) {
        GarouArt.Mind m = mind(c);
        Vec3 w = Wang.to(p, v);
        if (Combat.defending(v, p) && c.move != Denji.Move.EXECUTION) {
            int need = v instanceof Player ? 7 : 5;
            int n = m.wear.merge(v.getUUID(), weight + (c.form == 95 ? 1 : 0), Integer::sum);
            Vec3 at = v.position().subtract(w.scale((double)v.getBbWidth() * 0.5 + 0.25)).add(0.0, (double)v.getBbHeight() * 0.65, 0.0);
            if (n < need) {
                Wang.fx(p, v.getId(), at, w, 211, n);
                snd(v, c.form >= 95 ? "wang_stop" : "sung_guard", 0.75F, 1.1F + (float)n * 0.06F);
                Wang.shove(v, w.scale(0.12 + 0.1 * (double)weight));
                return false;
            }

            m.wear.remove(v.getUUID());
            Wang.fx(p, v.getId(), at, w, 212, weight);
            snd(v, "wang_shatter", 0.9F, 1.15F);
            snd(v, "wang_heavy", 0.7F, 1.2F);
            if (v instanceof ServerPlayer q && Combat.players.get(q) != null) {
                Combat o = Combat.players.get(q);
                o.clearAction();
                o.parriedUntil = q.tickCount + 16;
                o.sync(q);
            }

            if (v instanceof Rival r) {
                r.stagger(18);
            }

            if (v instanceof Player q) {
                q.disableShield(true);
            }

            Flow.window(c, p, v, 3);
        }

        float k = 1.0F;
        double closing = -new Vec3(v.getX() - v.xo, 0.0, v.getZ() - v.zo).dot(w);
        if (closing > 0.1) {
            k += (float)Math.min(0.32, closing * 0.7) * (c.form == 90 ? 1.5F : 1.0F);
        }

        boolean var10000;
        label111: {
            if (v instanceof ServerPlayer q && Combat.players.get(q) != null && winding(Combat.players.get(q)) || v instanceof Rival r && winding(r)) {
                var10000 = true;
                break label111;
            }

            var10000 = false;
        }

        boolean caught = var10000;
        if (caught) {
            k += 0.24F;
            Wang.fx(p, v.getId(), Wang.mid(v), w, 213, weight);
            if (v instanceof Rival r) {
                r.stagger(9);
            }
        } else if (v.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().dot(w) > 0.55) {
            k += 0.14F;
        }

        if (c.form == 91 && v.getHealth() < v.getMaxHealth() * 0.4F) {
            k += 0.16F;
        }

        if (c.form == 92) {
            k += (float)m.wild * 0.0025F;
        }

        if (!Wang.hit(c, p, v, dmg * k)) {
            return false;
        } else {
            m.prey = v;
            if (c.form == 92 && Garou.mem(c).clone == null) {
                int had = m.wild / 20;
                m.wild = Math.min(100, m.wild + 3 + weight);
                if (m.wild / 20 != had) {
                    Wang.fx(p, -1, p.position(), Wang.way(p), 223, m.wild);
                    if (m.wild >= 60) {
                        speaks = 92;
                        snd(p, "garou_growl", 0.8F, 1.0F);
                    }
                }

                if (p.getHealth() < p.getMaxHealth()) {
                    p.heal(0.12F + (float)m.wild * 0.004F);
                }
            }

            return true;
        }
    }

    private static boolean winding(Combat o) {
        int t = o.touch();
        return t > 0
            ? o.age < t && o.age > 0
            : (o.move == Denji.Move.WAVE || o.move == Denji.Move.CROSS || o.move == Denji.Move.ULTIMATE || o.move == Denji.Move.SIGNATURE) && o.age < 9;
    }

    private static boolean winding(Rival r) {
        String n = r.move();
        return n != null && (n.startsWith("slash") || n.equals("smash") || n.equals("lunge") || n.equals("wave")) && r.due() > 0 && r.due() <= 8;
    }

    private static void move(Combat c, ServerPlayer p, LivingEntity v, Vec3 d) {
        Wang.shove(v, d);
        if (d.y >= 0.6) {
            Flow.window(c, p, v, 3);
        }
    }

    private static boolean on(Combat c, ServerPlayer p, double range, double wide, double cos, float dmg, int weight, double fwd, double up) {
        return on(c, p, range, wide, cos, dmg, weight, v -> move(c, p, v, Wang.to(p, v).scale(fwd).add(0.0, up, 0.0)));
    }

    private static boolean on(Combat c, ServerPlayer p, double range, double wide, double cos, float dmg, int weight, Consumer<LivingEntity> then) {
        c.lastImpact = -1;
        boolean any = false;

        for (LivingEntity v : Wang.front(c, p, range, wide, cos)) {
            if (land(c, p, v, dmg, weight)) {
                any = true;
                then.accept(v);
            }
        }

        return any;
    }

    private static void all(Combat c, ServerPlayer p, Vec3 at, double range, float dmg, int weight, Consumer<LivingEntity> then) {
        c.lastImpact = -1;

        for (LivingEntity v : Wang.round(c, p, at, range)) {
            if (land(c, p, v, dmg, weight)) {
                then.accept(v);
            }
        }
    }

    private static boolean off(
        Combat c, ServerPlayer p, double range, double wide, double cos, float dmg, Vec3 dir, double speed, int ticks, float crash, double crater
    ) {
        c.lastImpact = -1;
        boolean any = false;

        for (LivingEntity v : Wang.front(c, p, range, wide, cos)) {
            any |= off(c, p, v, dmg, dir, speed, ticks, crash, crater);
        }

        return any;
    }

    private static boolean off(Combat c, ServerPlayer p, LivingEntity v, float dmg, Vec3 dir, double speed, int ticks, float crash, double crater) {
        if (!(v instanceof Player) && Wang.movable(v)) {
            float k = Ichigo.multiplier(c.form) * 1.6F;
            float left = v.getHealth();
            if (left > 2.0F && dmg * k >= left) {
                dmg = (left - 1.0F) / k;
            }
        }

        if (!land(c, p, v, dmg, 3)) {
            return false;
        } else {
            Wang.fling(c, p, v, dir, speed, ticks, crash, crater);
            return true;
        }
    }

    private static void after(Combat c, ServerPlayer p, double reach, double top) {
        LivingEntity v = mind(c).prey;
        if (v == null || !v.isAlive() || v.level() != p.level() || p.isCrouching()) {
            v = first(Wang.front(c, p, reach + 5.0, 3.0, 0.2));
        }

        if (v != null && !(p.distanceToSqr(v) > 90.0)) {
            double gap = (double)p.distanceTo(v) - 1.6 - (double)v.getBbWidth() * 0.4;
            double dy = v.getY() - p.getY();
            if (!(gap < 0.2) || !(Math.abs(dy) < 0.7)) {
                Vec3 w = Wang.to(p, v).scale(Mth.clamp(gap * 0.45, -0.1, top));
                Wang.push(p, new Vec3(w.x, p.onGround() && !(dy > 0.8) ? p.getDeltaMovement().y : Mth.clamp(dy * 0.4 + 0.06, -0.7, 0.8), w.z));
            }
        }
    }

    private static void lie(ServerPlayer p, double k) {
        Wang.push(p, new Vec3(p.getDeltaMovement().x * k, p.getDeltaMovement().y, p.getDeltaMovement().z * k));
    }

    static void began(Combat c, ServerPlayer p, Denji.Move m) {
        GarouArt.Mind q = mind(c);
        q.prey = null;
        q.seen.clear();
        q.stops = 0;
        q.stored = 0.0F;
        q.stand = false;
        q.armor = c.form == 95 && m != Denji.Move.GUARD && !m.dodge();
        q.from = p.position();
        q.aim = Wang.way(p);
        if (m == Denji.Move.DASH) {
            Wang.push(p, new Vec3(p.getDeltaMovement().x * 0.3, Math.max(0.0, p.getDeltaMovement().y), p.getDeltaMovement().z * 0.3));
        }

        if (m.dodge()) {
            double k = switch (c.form) {
                case 91, 92 -> 1.05;
                default -> 0.88;
                case 94 -> 0.8;
                case 95 -> 0.62;
                case 96 -> 1.15;
                case 97 -> 0.0;
            };
            Wang.push(p, c.facing.scale(k).add(0.0, c.form == 96 && !p.onGround() ? 0.16 : Math.min(0.0, p.getDeltaMovement().y), 0.0));
        }
    }

    static boolean avoid(LivingAttackEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && !(e.getAmount() <= 0.0F) && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Combat c = Combat.players.get(p);
            if (c != null && Garou.is(c.form) && !Saga.busy(p)) {
                Entity d = e.getSource().getDirectEntity();
                if (!(d instanceof LivingEntity) && !(d instanceof Projectile)) {
                    return false;
                }

                LivingEntity var10000;
                label172: {
                    if (e.getSource().getEntity() instanceof LivingEntity l && l != p) {
                        var10000 = l;
                        break label172;
                    }

                    var10000 = null;
                }

                LivingEntity by = var10000;
                if (by != null && !Wang.still(by)) {
                    GarouArt.Mind m = mind(c);
                    Vec3 from = Wang.flat(d.position().subtract(p.position())).normalize();
                    Vec3 face = Wang.way(p);
                    boolean seen = from.dot(face) > 0.05;
                    if (c.form == 90 && c.move == Denji.Move.SIGNATURE && Garou.mem(c).clone == null && c.age >= 1 && c.age <= 17 && seen) {
                        e.setCanceled(true);
                        m.stops++;
                        m.stored = Math.min(26.0F, m.stored + e.getAmount());
                        Wang.fx(p, by.getId(), p.position().add(from.scale(0.95)).add(0.0, 1.35, 0.0), from, 215, m.stops);
                        snd(p, "wang_palm", 0.7F, 1.35F);
                        if (d instanceof Projectile) {
                            Wang.reflect(c, p, 3.4);
                        } else if (Wang.enemy(c, p, by)) {
                            Vec3 side = Wang.right(from).scale(m.stops % 2 == 0 ? 0.42 : -0.42);
                            Wang.shove(by, side.subtract(from.scale(0.34)));
                            if (by instanceof Rival r) {
                                r.stagger(8);
                            }

                            m.prey = by;
                        }

                        c.energy = Math.min(100, c.energy + 6);
                        c.gain(p, 14);
                        c.sync(p);
                        return true;
                    }

                    if (c.move.dodge() && c.age <= 3 && !m.seen.contains(-1)) {
                        e.setCanceled(true);
                        m.seen.add(-1);
                        c.counterUntil = p.tickCount + 34;
                        c.untouchable = p.tickCount + 9;
                        c.readyAt[6] = Math.min(c.readyAt[6], p.tickCount + 7);
                        c.energy = Math.min(100, c.energy + 12);
                        c.gain(p, 18);
                        Wang.fx(p, by.getId(), p.position().add(0.0, 1.1, 0.0), c.facing, 214, c.form);
                        snd(p, c.form == 97 ? "wang_blink" : "wang_dodge", 1.0F, 1.25F);
                        if (by instanceof Rival r) {
                            r.stagger(9);
                        }

                        if (d instanceof LivingEntity && by.distanceToSqr(p) < 30.0 && Wang.enemy(c, p, by) && (c.form == 91 || c.form == 94 || c.form == 97)) {
                            Wang.behind(p, by, 1.5);
                        }

                        c.sync(p);
                        return true;
                    }

                    int key = Garou.key(by, d);
                    int known = Garou.seen(p, key);
                    int need = c.form >= 97 ? 2 : (c.form == 94 ? 3 : (c.form >= 95 ? 6 : 5));
                    int wait = c.form == 97 ? 34 : (c.form == 94 ? 40 : 70);
                    if ((c.move == Denji.Move.IDLE || c.move.clip.startsWith("slash") && c.age >= free(c))
                        && known >= need
                        && p.tickCount >= m.slipReady
                        && c.energy >= 8
                        && c.thrownAt < 0
                        && p.tickCount >= c.parriedUntil
                        && (seen || c.form >= 94)) {
                        e.setCanceled(true);
                        m.slipReady = p.tickCount + wait;
                        c.energy -= 8;
                        c.counterUntil = p.tickCount + 24;
                        Garou.sight(p, key, 1);
                        Vec3 at = p.position().add(from.scale(0.8)).add(0.0, 1.35, 0.0);
                        Wang.fx(p, by.getId(), at, from, 217, Math.min(20, known));
                        snd(p, c.form == 97 ? "wang_portal" : "wang_dodge", 0.7F, 1.3F);
                        if (d instanceof Projectile) {
                            Wang.reflect(c, p, 3.4);
                        }

                        if (c.form == 97 && d instanceof LivingEntity && Wang.enemy(c, p, by)) {
                            Wang.fx(p, by.getId(), at, from, 216, 2);
                            Wang.later(c, p, 3, () -> {
                                if (by.isAlive() && Wang.hit(c, p, by, Math.min(12.0F, 3.0F + e.getAmount()))) {
                                    Wang.shove(by, from.scale(-0.35).add(0.0, 0.1, 0.0));
                                }
                            });
                        }

                        c.begin(p, p.getRandom().nextBoolean() ? Denji.Move.DODGE_LEFT : Denji.Move.DODGE_RIGHT);
                        m.stand = true;
                        m.seen.add(-1);
                        Wang.push(p, new Vec3(0.0, Math.min(0.0, p.getDeltaMovement().y), 0.0));
                        c.sync(p);
                        return true;
                    }

                    return false;
                }

                return false;
            }

            return false;
        }

        return false;
    }

    static float soften(Combat c, ServerPlayer p, int known) {
        float k = 1.0F - Math.min(c.form == 97 ? 0.55F : 0.24F + 0.028F * (float)(c.form - 90), (float)known * (c.form == 97 ? 0.055F : 0.026F));
        if (mind(c).armor && c.move != Denji.Move.IDLE) {
            k *= 0.62F;
        }

        return k;
    }

    static void aloft(LivingEntity e) {
        if (e instanceof ServerPlayer p) {
            try {
                ALOFT.setInt(p.connection, 0);
            } catch (IllegalAccessException var3) {
                throw new IllegalStateException(var3);
            }
        }
    }

    static void pulse(Combat c, ServerPlayer p) {
        if (Garou.is(c.form)) {
            speaks = c.form;
        }

        if (Garou.is(c.form)) {
            if (c.move != Denji.Move.IDLE) {
                aloft(p);
                aloft(Wang.mark(c, p));
            } else if (c.form == 96) {
                aloft(p);
            }

            GarouArt.Mind m = mind(c);
            if (c.form == 92) {
                if (m.wild > 0 && p.tickCount % 12 == 0 && p.tickCount - p.getLastHurtMobTimestamp() > 100) {
                    m.wild -= 2;
                    if (m.wild % 20 < 2) {
                        Wang.fx(p, -1, p.position(), Wang.way(p), 223, m.wild);
                    }
                }
            } else {
                m.wild = 0;
            }

            if (c.form == 96
                && !p.onGround()
                && !p.isCrouching()
                && !p.isFallFlying()
                && !p.getAbilities().flying
                && !p.isInWaterOrBubble()
                && c.thrownAt < 0
                && c.move == Denji.Move.IDLE
                && p.getDeltaMovement().y < -0.24) {
                Vec3 d = p.getDeltaMovement();
                p.setDeltaMovement(d.x, -0.24, d.z);
                p.hurtMarked = p.tickCount % 3 == 0;
                p.fallDistance = 0.0F;
            }

            if (c.form == 97) {
                p.fallDistance = Math.min(p.fallDistance, 1.0F);
            }

            if (p.tickCount % 120 == 0) {
                m.wear.keySet().removeIf(id -> {
                    if (p.serverLevel().getEntity(id) instanceof LivingEntity v && v.isAlive()) {
                        return false;
                    }

                    return true;
                });
            }

            if (p.tickCount % 60 == 0) {
                m.wear.replaceAll((k, n) -> Math.max(0, n - 1));
            }
        }
    }

    static boolean step(Combat c, ServerPlayer p, int t) {
        Denji.Move m = c.move;
        GarouArt.Mind q = mind(c);
        if (m == Denji.Move.SHIFT) {
            rite(c, p, t);
            return true;
        } else if (m == Denji.Move.EXECUTION) {
            finish(c, p, q, t);
            return true;
        } else if (m == Denji.Move.PARRY) {
            return true;
        } else if (m.dodge()) {
            slip(c, p, q, t);
            return true;
        } else {
            if (t == 1 && m != Denji.Move.DASH) {
                q.prey = first(Wang.front(c, p, 9.0, 3.0, 0.2));
            }

            int[] b = beats(c.form, m);
            int n = which(t, b);
            if (which(t + 2, b) >= 0 && (c.form != 97 || m == Denji.Move.WAVE)) {
                whoosh(p, c.form, m, which(t + 2, b));
            }

            for (int i = 0; i < b.length; i++) {
                if ((i > 0 || m == Denji.Move.SMASH)
                    && (t == b[i] - 2 || t == b[i] - 1)
                    && b[i] - (i > 0 ? b[i - 1] : 0) > 1
                    && (cut(m) >= 0 || m == Denji.Move.CROSS || m == Denji.Move.FLURRY || m == Denji.Move.ULTIMATE && c.form != 97 && c.form != 95)
                    && c.form != 97) {
                    after(c, p, 5.0, m == Denji.Move.ULTIMATE ? 1.1 : 0.75);
                }
            }

            if (n >= 0) {
                c.struck.clear();
            }

            switch (c.form) {
                case 90:
                    water(c, p, q, m, t, n);
                    break;
                case 91:
                    hunt(c, p, q, m, t, n);
                    break;
                case 92:
                    claws(c, p, q, m, t, n);
                    break;
                case 93:
                    coil(c, p, q, m, t, n);
                    break;
                case 94:
                    still(c, p, q, m, t, n);
                    break;
                case 95:
                    mountain(c, p, q, m, t, n);
                    break;
                case 96:
                    wings(c, p, q, m, t, n);
                    break;
                default:
                    cosmos(c, p, q, m, t, n);
            }

            return true;
        }
    }

    private static void whoosh(ServerPlayer p, int f, Denji.Move m, int n) {
        if (n % 3 == 2 && p.onGround() && f < 96) {
            snd(p, "garou_scrape", 0.3F, f == 95 ? 0.6F : 1.0F);
        }
        String s = switch (f) {
            case 90 -> "wang_whoosh";
            case 91 -> "lf_air";
            case 92 -> "sung_cut";
            case 93 -> "wang_gust";
            case 94 -> "sung_swift";
            case 95 -> "wang_gust";
            case 96 -> "wang_gust";
            default -> "wang_whoosh";
        };
        if (f == 92 && n % 2 == 1 || f == 94 && n % 2 == 0) {
            s = "wang_whoosh";
        }

        snd(p, s, 0.46F + 0.05F * (float)Math.min(3, n), f == 95 ? 0.72F : (f == 94 ? 1.45F : 1.05F + 0.09F * (float)(n % 4)));
    }

    private static void slip(Combat c, ServerPlayer p, GarouArt.Mind q, int t) {
        if (!q.stand) {
            if (c.form == 97) {
                if (t == 1) {
                    Wang.blink(p, p.position().add(c.facing.scale(5.5)), null);
                }
            } else {
                if (t >= 2 && t <= 6 && !p.horizontalCollision) {
                    double k = new double[]{0.84, 0.77, 0.56, 0.35, 0.15}[t - 2] * switch (c.form) {
                        case 91, 92, 96 -> 1.16;
                        default -> 0.95;
                        case 94 -> 0.8;
                        case 95 -> 0.7;
                    };
                    Vec3 d = c.facing.scale(k);
                    if (c.form == 90) {
                        d = d.yRot((float)(t - 4) * 0.22F);
                    }

                    if (c.form == 91) {
                        d = d.yRot(t % 2 == 0 ? 0.5F : -0.5F);
                    }

                    Wang.push(p, d.add(0.0, Math.min(0.0, p.getDeltaMovement().y), 0.0));
                }

                if (c.form == 95 && t == 5) {
                    Wang.ground(c, p, Wang.floor(p.serverLevel(), p.position(), 2.0), 1.2, null, 0.0F);
                }
            }
        }
    }

    private static void rite(Combat c, ServerPlayer p, int t) {
        int f = c.target;
        if (Garou.is(f)) {
            int at = REVEAL[f - 90];
            speaks = f;
            if (t == 3) {
                snd(p, "garou_strain", 0.8F, f >= 95 ? 0.7F : 1.0F);
            }

            if (t < at && t % 9 == 4) {
                snd(p, "garou_heart", 0.5F + 0.02F * (float)t, f >= 95 ? 0.7F : 1.0F);
            }

            if (f == 92 && t == 12 || f == 91 && t == 9 || f == 95 && t == 10) {
                snd(p, "garou_growl", 0.9F, f == 95 ? 0.6F : 1.0F);
            }

            if (f == 96 && hot(t, 20, 27)) {
                snd(p, "garou_flap", 0.8F, 1.0F);
            }

            if (f == 97 && t == 6) {
                snd(p, "garou_swell", 1.0F, 1.0F);
            }

            c.safeUntil = Math.max(c.safeUntil, p.tickCount + 40);
            ServerLevel l = p.serverLevel();
            if (t == 1) {
                snd(p, f >= 95 ? "wang_bones" : "wang_charge", 0.9F, f == 97 ? 0.7F : 0.9F);
            }

            if (t < at) {
                if (p.onGround()) {
                    Wang.push(p, Vec3.ZERO);
                } else {
                    Wang.push(p, new Vec3(0.0, Math.max(-0.1, p.getDeltaMovement().y), 0.0));
                }

                if (f == 92 && hot(t, 12, 18, 23)) {
                    snd(p, "wang_bones", 1.0F, 1.2F - (float)t * 0.01F);
                }

                if (f == 94 && hot(t, 18, 26)) {
                    snd(p, "wang_crack", 0.8F, 0.9F);
                }

                if (f == 95 && hot(t, 14, 18, 22, 26)) {
                    snd(p, "wang_bones", 1.1F, 0.95F - (float)t * 0.008F);
                    Wang.ground(c, p, Wang.floor(l, p.position(), 2.0), 1.3 + (double)t * 0.03, null, 0.0F);
                }

                if (f == 96 && hot(t, 18, 24, 28, 33)) {
                    snd(p, "wang_bones", 0.9F, 1.15F);
                }

                if (f == 97 && t == 18) {
                    snd(p, "wang_halt", 0.8F, 0.8F);
                }

                if (f == 97 && t == 36) {
                    snd(p, "wang_hole", 1.0F, 0.9F);
                }

                if (f >= 94 && t % 6 == 0) {
                    for (LivingEntity v : Wang.round(c, p, p.position(), 4.0 + (double)t * 0.12)) {
                        Combat.slow(p, v, 12, 2);
                        if (f == 97) {
                            Wang.shove(v, Wang.to(p, v).scale(-0.12));
                        }
                    }
                }
            }

            if (t == at) {
                c.form = f;
                c.nextForm = f;
                c.sprint(p);
                mind(c).wild = 0;
                snd(
                    p,
                    new String[]{"wang_gust", "wang_roar", "wang_roar", "wang_gust", "wang_thunder", "wang_sky", "wang_gust", "wang_cutspace"}[f - 90],
                    1.1F,
                    f == 91 ? 1.25F : (f == 92 ? 0.85F : 1.0F)
                );
                snd(p, f >= 94 ? "wang_sky" : "wang_heavy", f >= 95 ? 1.2F : 0.75F, f == 97 ? 0.75F : 1.0F);
                double r = 4.2 + (double)(f - 90) * 0.7;

                for (LivingEntity vx : Wang.round(c, p, p.position(), r)) {
                    Wang.shove(vx, Wang.to(p, vx).scale(f == 90 ? 0.4 : 0.7 + 0.06 * (double)(f - 90)).add(0.0, f == 90 ? 0.08 : 0.36, 0.0));
                }

                if (f == 95) {
                    Wang.ground(c, p, Wang.floor(l, p.position().add(Wang.way(p).scale(-3.0)), 4.0), 2.6, null, 0.0F);
                }

                if (f == 97 || f == 94) {
                    Destruction.carve(p, l, Wang.floor(l, p.position().add(Wang.way(p).scale(-4.0)), 4.0), 1.8, 0.8, new Vec3(0.0, -1.0, 0.0), true);
                }

                Garou.memory(p);
                c.sync(p);
            }
        }
    }

    private static void water(Combat c, ServerPlayer p, GarouArt.Mind q, Denji.Move m, int t, int n) {
        Vec3 w = Wang.way(p);
        Vec3 s = Wang.right(w);
        switch (m) {
            case SLASH1:
                if (n == 0) {
                    on(c, p, 4.4, 2.2, 0.0, 5.0F, 1, vx -> Wang.shove(vx, s.scale(-0.2).add(w.scale(-0.06))));
                }

                if (n == 1) {
                    on(c, p, 4.8, 1.8, 0.05, 6.0F, 1, 0.42, 0.06);
                }
                break;
            case SLASH2:
                if (n == 0) {
                    on(c, p, 4.4, 2.2, 0.0, 5.0F, 1, vx -> Wang.shove(vx, s.scale(0.2).subtract(w.scale(0.1))));
                }

                if (n == 1) {
                    on(c, p, 4.4, 1.7, 0.05, 7.0F, 2, 0.34, 0.08);
                }
                break;
            case DASH:
                if (t >= 2 && t <= 7 && !p.horizontalCollision) {
                    Wang.push(
                        p,
                        q.aim
                            .scale(t < 5 ? 1.02 : 0.6)
                            .add(Wang.right(q.aim).scale(Math.sin((double)t * 1.25) * 0.3))
                            .add(0.0, Math.min(0.02, p.getDeltaMovement().y), 0.0)
                    );
                    swept(c, p, q, 1.5, 7.0F, vx -> Wang.shove(vx, s.scale(p.getRandom().nextBoolean() ? 0.3 : -0.3).add(0.0, 0.12, 0.0)));
                }

                if (t == 2) {
                    c.untouchable = Math.max(c.untouchable, p.tickCount + 4);
                }
                break;
            case LUNGE:
                if (t <= 5) {
                    after(c, p, 9.0, 1.35);
                }

                if (n == 0) {
                    art(c, p, null, p.position().add(w).add(0.0, 1.3, 0.0), w, 0);
                    on(c, p, 5.0, 1.9, 0.0, 13.0F, 3, 1.05, 0.2);
                }
                break;
            case SLASH3:
                if (t >= 2 && t <= 5 && q.prey != null && p.distanceToSqr(q.prey) < 16.0) {
                    Wang.push(p, Wang.right(Wang.to(p, q.prey)).scale(0.34).add(0.0, p.getDeltaMovement().y, 0.0));
                }

                if (n == 0) {
                    all(c, p, p.position(), 3.9, 6.0F, 1, vx -> Wang.shove(vx, Wang.to(p, vx).scale(-0.12)));
                }

                if (n == 1) {
                    on(c, p, 4.8, 2.0, -0.1, 9.0F, 2, 0.14, 0.82);
                }
                break;
            case SLASH5:
                if (n == 0) {
                    art(c, p, null, p.position().add(w).add(0.0, 1.3, 0.0), w, 0);
                    snd(p, "wang_palm", 1.0F, 0.95F);
                    off(c, p, 5.2, 2.2, 0.0, 15.0F, w.add(0.0, 0.12, 0.0), 2.1, 12, 7.0F, 2.1);
                }
                break;
            case COUNTER:
                if (t == 2 && q.prey != null && p.distanceToSqr(q.prey) < 12.0) {
                    Wang.shove(q.prey, s.scale(-0.3));
                }

                if (n == 0) {
                    snd(p, "lf_punch", 0.9F, 0.8F);
                    on(c, p, 4.6, 2.0, -0.1, 11.0F, 2, vx -> Wang.root(p, vx, 5));
                }

                if (n == 1) {
                    on(c, p, 4.8, 2.0, -0.1, 13.0F, 3, 0.16, 1.12);
                }
                break;
            case WAVE:
                if (n == 0) {
                    snd(p, "wang_gust", 1.0F, 1.15F);
                    Wang.bolt(c, p, p.position().add(w.scale(0.9)).add(0.0, 1.05, 0.0), Wang.aim(c, p, 22.0), 1.55, 13, 1.35, 0, (vx, at) -> {
                        if (land(c, p, vx, 11.0F, 2)) {
                            Wang.shove(vx, w.scale(0.9).add(s.scale(0.25)).add(0.0, 0.26, 0.0));
                        }

                        return true;
                    }, null);
                }
                break;
            case SLASH4:
                if (n == 0) {
                    on(c, p, 4.6, 1.9, 0.0, 5.0F, 1, vx -> Wang.root(p, vx, 6));
                }

                if (n == 1) {
                    on(c, p, 4.6, 1.9, 0.0, 8.0F, 2, 0.12, 0.94);
                }
                break;
            case GRIP:
                if (n == 0) {
                    LivingEntity v = first(Wang.front(c, p, 5.0, 1.9, 0.0));
                    q.prey = v != null && land(c, p, v, 5.0F, 2) ? v : null;
                    if (v != null) {
                        snd(v, "wang_stop", 0.7F, 1.2F);
                    }
                }

                if (t > 6 && t < 11 && q.prey != null) {
                    Wang.hold(q.prey, p.position().add(w.scale(1.3)).add(0.0, (double)(t - 6) * 0.22, 0.0));
                }

                if (n == 1 && q.prey != null) {
                    art(c, p, q.prey, Wang.mid(q.prey), w.scale(-1.0), 0);
                    snd(p, "wang_gust", 0.9F, 1.0F);
                    if (land(c, p, q.prey, 9.0F, 3)) {
                        Wang.fling(c, p, q.prey, w.scale(-1.0).add(0.0, 0.3, 0.0), 1.7, 9, 8.0F, 2.4);
                    }
                }
                break;
            case ULTIMATE:
                if (t >= 7 && t < 26 && t % 3 == 0 && q.prey != null && p.distanceToSqr(q.prey) < 25.0) {
                    Wang.push(
                        p,
                        Wang.right(Wang.to(p, q.prey))
                            .scale(t % 2 == 0 ? 0.3 : -0.3)
                            .add(Wang.to(p, q.prey).scale(Mth.clamp(((double)p.distanceTo(q.prey) - 1.9) * 0.3, -0.1, 0.5)))
                    );
                }

                if (n >= 0 && n < 7) {
                    on(c, p, 5.4, 2.8, -0.2, 4.0F, 1, vx -> {
                        Wang.root(p, vx, 5);
                        Wang.shove(vx, s.scale(n % 2 == 0 ? 0.16 : -0.16).add(0.0, 0.05, 0.0));
                    });
                }

                if (t == 28) {
                    snd(p, "wang_charge", 0.7F, 1.4F);
                }

                if (n == 7) {
                    art(c, p, q.prey, p.position().add(w).add(0.0, 1.3, 0.0), w, 0);
                    snd(p, "wang_sky", 1.0F, 1.2F);
                    snd(p, "lf_punch", 1.2F, 0.6F);
                    off(c, p, 6.5, 2.8, -0.1, 21.0F, w.add(0.0, 0.14, 0.0), 2.8, 18, 11.0F, 3.6);
                }
            case PARRY:
            default:
                break;
            case FLURRY:
                if (n >= 0 && n < 7) {
                    on(c, p, 5.0, 2.3, -0.1, n == 6 ? 4.0F : 2.6F, 1, vx -> Wang.shove(vx, s.scale(n % 2 == 0 ? 0.13 : -0.13).add(0.0, 0.03, 0.0)));
                }

                if (n == 7) {
                    off(c, p, 5.2, 2.3, 0.0, 8.0F, w.add(0.0, 0.15, 0.0), 1.8, 10, 5.0F, 1.6);
                }
                break;
            case CROSS:
                if (n == 0) {
                    on(c, p, 4.8, 2.0, 0.0, 8.0F, 2, vx -> Wang.shove(vx, w.scale(-0.1)));
                }

                if (n == 1) {
                    off(c, p, 5.0, 2.4, -0.2, 13.0F, w.add(0.0, 0.16, 0.0), 1.6, 9, 5.0F, 1.6);
                }
                break;
            case BURST:
                if (t == 2) {
                    art(c, p, null, p.position(), w, 0);
                }

                if (t >= 4 && t < 18) {
                    for (LivingEntity v : Wang.round(c, p, p.position(), 6.0)) {
                        Vec3 d = Wang.to(p, v);
                        double far = (double)p.distanceTo(v);
                        Wang.shove(v, Wang.right(d).scale(0.46).subtract(d.scale((far - 3.0) * 0.14)).add(0.0, v.onGround() ? 0.05 : 0.02, 0.0));
                    }
                }

                if (n >= 0 && n < 4) {
                    all(c, p, p.position(), 5.6, 3.5F, 1, vx -> {
                    });
                }

                if (n == 4) {
                    snd(p, "wang_palm", 1.0F, 0.8F);
                    art(c, p, null, p.position(), w, 1);
                    all(c, p, p.position(), 6.2, 9.0F, 3, vx -> move(c, p, vx, Wang.to(p, vx).scale(1.05).add(0.0, 0.42, 0.0)));
                }
                break;
            case SMASH:
                leap(c, p, q, t, 0.62, -1.1);
                if (n == 0) {
                    quake(c, p, w, 1.5, 2.8, 20.0F, 4.0, 0.55);
                }
                break;
            case SIGNATURE:
                if (t <= 17) {
                    Wang.reflect(c, p, 3.2);
                    if (t == 1) {
                        art(c, p, null, p.position(), w, 0);
                    }

                    lie(p, 0.6);
                }

                if (t == 18 && q.prey != null && p.distanceToSqr(q.prey) < 40.0) {
                    after(c, p, 6.0, 1.2);
                }

                if (n == 0) {
                    art(c, p, q.prey, p.position().add(w).add(0.0, 1.3, 0.0), w, 1 + Math.min(4, q.stops));
                    snd(p, "wang_palm", 1.2F, 0.75F);
                    off(
                        c,
                        p,
                        5.6,
                        2.6,
                        -0.1,
                        11.0F + q.stored * 1.1F,
                        w.add(0.0, 0.14, 0.0),
                        1.9 + 0.12 * (double)q.stops,
                        13,
                        (float)(6 + q.stops * 2),
                        2.0 + 0.4 * (double)q.stops
                    );
                }
        }
    }

    private static void leap(Combat c, ServerPlayer p, GarouArt.Mind q, int t, double up, double down) {
        if (t == 3) {
            LivingEntity v = q.prey = Wang.prey(c, p, 11.0);
            Vec3 w = v == null ? Wang.way(p).scale(3.0) : Wang.flat(v.position().subtract(p.position()));
            double far = Math.min(8.0, Math.max(0.0, w.length() - 1.7));
            q.aim = w.normalize().scale(far / 9.5);
            Wang.push(p, q.aim.add(0.0, up, 0.0));
            c.safeUntil = Math.max(c.safeUntil, p.tickCount + 40);
        }

        if (t > 3 && t < 11) {
            Wang.push(p, q.aim.add(0.0, p.getDeltaMovement().y, 0.0));
        }

        if (t == 11 || t == 12) {
            Wang.push(p, q.aim.scale(0.5).add(0.0, down, 0.0));
        }
    }

    private static void quake(Combat c, ServerPlayer p, Vec3 w, double ahead, double crater, float dmg, double range, double up) {
        Vec3 at = Wang.floor(p.serverLevel(), p.position().add(w.scale(ahead)), 6.0);
        snd(p, "wang_stomp", 1.0F, 1.0F);
        all(c, p, at, range, dmg, 3, v -> move(c, p, v, Wang.flat(v.position().subtract(at)).normalize().scale(0.3).add(0.0, up, 0.0)));
        Wang.ground(c, p, at, crater, null, 0.0F);
    }

    private static void swept(Combat c, ServerPlayer p, GarouArt.Mind q, double wide, float dmg, Consumer<LivingEntity> then) {
        for (LivingEntity v : Wang.round(c, p, p.position(), wide)) {
            if (q.seen.add(v.getId())) {
                c.lastImpact = -1;
                if (land(c, p, v, dmg, 2)) {
                    then.accept(v);
                }
            }
        }
    }

    private static void hunt(Combat c, ServerPlayer p, GarouArt.Mind q, Denji.Move m, int t, int n) {
        Vec3 w = Wang.way(p);
        Vec3 s = Wang.right(w);
        switch (m) {
            case SLASH1:
                if (n >= 0) {
                    on(
                        c,
                        p,
                        4.7,
                        2.5,
                        -0.05,
                        n == 0 ? 6.0F : 7.0F,
                        1 + n,
                        vx -> Wang.shove(vx, s.scale(n == 0 ? -0.2 : 0.2).add(w.scale(0.2)).add(0.0, 0.05, 0.0))
                    );
                }
                break;
            case SLASH2:
                if (n == 0) {
                    on(c, p, 4.3, 1.8, 0.0, 7.0F, 2, 0.05, 0.2);
                }

                if (n == 1) {
                    on(c, p, 4.7, 2.0, 0.0, 8.0F, 2, 0.2, -0.3);
                }
                break;
            case DASH:
                if (t >= 2 && t <= 8 && !p.horizontalCollision) {
                    Wang.push(
                        p,
                        q.aim
                            .yRot((t / 2 % 2 == 0 ? 0.62F : -0.62F) * (t > 6 ? 0.3F : 1.0F))
                            .scale(1.24)
                            .add(0.0, Math.min(0.02, p.getDeltaMovement().y), 0.0)
                    );
                    swept(c, p, q, 1.7, 8.0F, vx -> Wang.shove(vx, new Vec3(0.0, 0.22, 0.0)));
                }
                break;
            case LUNGE:
                if (t <= 5) {
                    after(c, p, 11.0, 1.7);
                }

                if (n == 0) {
                    on(c, p, 5.0, 2.4, -0.1, 13.0F, 2, vx -> {
                        Wang.shove(vx, w.scale(0.5).add(0.0, 0.16, 0.0));
                        if (vx instanceof Rival r) {
                            r.stagger(7);
                        }
                    });
                }
                break;
            case SLASH3:
                if (n == 0) {
                    all(c, p, p.position(), 4.2, 6.0F, 1, vx -> {
                        Wang.shove(vx, new Vec3(0.0, 0.34, 0.0));
                        if (vx instanceof Mob) {
                            Wang.root(p, vx, 5);
                        }
                    });
                }

                if (n == 1) {
                    all(c, p, p.position(), 4.4, 9.0F, 3, vx -> move(c, p, vx, Wang.to(p, vx).scale(0.95).add(0.0, 0.34, 0.0)));
                }
                break;
            case SLASH5:
                if (n == 0) {
                    art(c, p, null, p.position().add(w.scale(1.2)).add(0.0, 1.2, 0.0), w, 0);
                    snd(p, "sung_cut", 1.0F, 0.85F);
                    off(c, p, 5.0, 2.8, -0.1, 16.0F, w.add(0.0, 0.18, 0.0), 1.9, 11, 7.0F, 2.0);
                }
                break;
            case COUNTER:
                if (t == 3 && q.prey != null && p.distanceToSqr(q.prey) < 20.0) {
                    Wang.behind(p, q.prey, 1.4);
                }

                if (n == 0) {
                    on(c, p, 4.6, 2.1, -0.1, 11.0F, 2, 0.02, 0.25);
                }

                if (n == 1) {
                    off(c, p, 5.0, 2.4, -0.1, 13.0F, w.add(0.0, 0.12, 0.0), 2.1, 11, 7.0F, 2.0);
                }
                break;
            case WAVE:
                if (n == 0) {
                    snd(p, "wang_heavy", 0.9F, 1.3F);
                    art(c, p, null, p.position().add(w).add(0.0, 1.2, 0.0), w, 0);
                    Vec3 a = p.position().add(w.scale(0.8)).add(0.0, 1.2, 0.0);
                    Vec3 d = Wang.aim(c, p, 16.0);
                    c.lastImpact = -1;

                    for (LivingEntity vx : Wang.along(c, p, a, a.add(d.scale(11.0)), 1.3)) {
                        if (land(c, p, vx, 13.0F, 3)) {
                            Wang.shove(vx, d.scale(1.25 - 0.05 * (double)p.distanceTo(vx)).add(0.0, 0.24, 0.0));
                        }
                    }

                    if (Destruction.permitted(p, p.serverLevel())) {
                        for (int i = 2; i < 10; i += 2) {
                            Destruction.carve(p, p.serverLevel(), Wang.floor(p.serverLevel(), a.add(d.scale((double)i)), 2.0), 1.2, 0.6, d, false);
                        }
                    }
                }
                break;
            case SLASH4:
                if (n == 0) {
                    on(c, p, 4.4, 1.8, 0.0, 6.0F, 1, 0.04, 0.05);
                }

                if (t == 6) {
                    Wang.push(p, w.scale(-0.12).add(0.0, 0.46, 0.0));
                }

                if (n == 1) {
                    on(c, p, 4.8, 1.9, -0.1, 9.0F, 2, 0.12, 1.0);
                }
                break;
            case GRIP:
                if (t <= 5) {
                    after(c, p, 9.0, 1.2);
                }

                if (n == 0) {
                    LivingEntity v = first(Wang.front(c, p, 4.8, 1.9, 0.0));
                    q.prey = v != null && land(c, p, v, 5.0F, 2) ? v : null;
                }

                if (t > 6 && t < 11 && q.prey != null) {
                    Wang.hold(q.prey, p.position().add(w.scale(1.1)));
                }

                if (t == 9 && q.prey != null) {
                    c.lastImpact = -1;
                    snd(p, "wang_bones", 0.7F, 1.2F);
                    land(c, p, q.prey, 7.0F, 2);
                }

                if (t == 13 && q.prey != null) {
                    c.lastImpact = -1;
                    if (land(c, p, q.prey, 6.0F, 3)) {
                        Wang.fling(c, p, q.prey, w.scale(0.4).add(0.0, -1.0, 0.0), 2.0, 6, 6.0F, 1.9);
                    }
                }
                break;
            case ULTIMATE:
                if (n >= 0 && n < 4) {
                    LivingEntity v = q.prey != null && q.prey.isAlive() ? q.prey : Wang.prey(c, p, 12.0);
                    if (v != null && p.distanceToSqr(v) < 200.0) {
                        q.prey = v;
                        if (n > 0) {
                            Wang.blink(p, v.position().add(Wang.to(p, v).yRot(n % 2 == 0 ? 1.7F : -1.7F).scale(1.7)), v);
                        }
                    }

                    on(c, p, 5.2, 2.8, -0.3, 6.0F, 2, x -> Wang.root(p, x, 7));
                }

                if (n == 4) {
                    all(c, p, p.position(), 5.4, 7.0F, 2, vx -> move(c, p, vx, new Vec3(0.0, 0.85, 0.0)));
                }

                if (t == 27) {
                    Wang.push(p, w.scale(0.1).add(0.0, 0.62, 0.0));
                }

                if (t == 31) {
                    Wang.push(p, w.scale(0.2).add(0.0, -1.3, 0.0));
                }

                if (n == 5) {
                    art(c, p, q.prey, p.position(), w, 0);
                    snd(p, "wang_roar", 0.8F, 1.3F);
                    c.lastImpact = -1;

                    for (LivingEntity v : Wang.round(c, p, p.position().add(w), 5.4)) {
                        if (land(c, p, v, 20.0F, 3)) {
                            Wang.fling(c, p, v, w.scale(0.5).add(0.0, -1.0, 0.0), 2.6, 9, 9.0F, 3.2);
                        }
                    }

                    Wang.ground(c, p, Wang.floor(p.serverLevel(), p.position().add(w.scale(1.4)), 6.0), 2.8, null, 0.0F);
                }
            case PARRY:
            default:
                break;
            case FLURRY:
                if (n >= 0 && n < 7) {
                    on(
                        c,
                        p,
                        4.9,
                        2.7,
                        -0.2,
                        2.8F,
                        1,
                        vx -> Wang.shove(vx, s.scale(n % 2 == 0 ? -0.18 : 0.18).add(w.scale(0.06)).add(0.0, n == 2 ? 0.2 : 0.02, 0.0))
                    );
                }

                if (n == 7) {
                    off(c, p, 5.2, 2.6, -0.1, 9.0F, w.add(0.0, 0.2, 0.0), 1.9, 10, 6.0F, 1.7);
                }
                break;
            case CROSS:
                if (n == 0) {
                    on(c, p, 5.0, 2.0, 0.0, 8.0F, 2, 0.05, 0.4);
                }

                if (n == 1) {
                    off(c, p, 5.2, 2.8, -0.2, 13.0F, w.add(s.scale(0.5)).add(0.0, 0.18, 0.0), 1.7, 9, 6.0F, 1.7);
                }
                break;
            case BURST:
                if (t == 10) {
                    snd(p, "wang_roar", 1.1F, 1.15F);
                }

                if (n >= 0) {
                    art(c, p, null, p.position(), w, n);
                    all(c, p, p.position(), 5.0 + (double)n * 1.6, n == 0 ? 7.0F : 4.0F, 2, vx -> {
                        Combat.slow(p, vx, 24, 2);
                        move(c, p, vx, Wang.to(p, vx).scale(0.45 + 0.24 * (double)n).add(0.0, 0.22, 0.0));
                        if (vx instanceof Mob x && !(vx instanceof Rival)) {
                            x.getNavigation().stop();
                        }
                    });
                }
                break;
            case SMASH:
                leap(c, p, q, t, 0.7, -1.35);
                if (n == 0) {
                    quake(c, p, w, 1.3, 2.2, 21.0F, 3.4, 0.28);
                    snd(p, "wang_bones", 1.0F, 0.9F);
                }
                break;
            case SIGNATURE:
                if (t == 2) {
                    q.prey = Wang.prey(c, p, 14.0);
                    snd(p, "wang_step", 1.0F, 1.2F);
                }

                if (t == 6) {
                    if (q.prey != null) {
                        Wang.behind(p, q.prey, 1.5);
                    } else {
                        Wang.push(p, w.scale(1.3));
                    }
                }

                if (n == 0) {
                    snd(p, "sung_cut", 1.0F, 0.9F);
                    on(c, p, 5.0, 2.4, -0.1, 14.0F, 3, vx -> Wang.root(p, vx, 14));
                    c.energy = Math.min(100, c.energy + 5);
                }

                if (n == 1) {
                    off(c, p, 5.2, 2.4, -0.1, 11.0F, w.add(0.0, 0.2, 0.0), 1.9, 10, 6.0F, 2.0);
                }
        }
    }

    private static void claws(Combat c, ServerPlayer p, GarouArt.Mind q, Denji.Move m, int t, int n) {
        Vec3 w = Wang.way(p);
        Vec3 s = Wang.right(w);
        switch (m) {
            case SLASH1:
                if (n >= 0) {
                    on(
                        c,
                        p,
                        4.9,
                        2.6,
                        -0.1,
                        (float)(6 + n),
                        1 + n,
                        vx -> Wang.shove(vx, w.scale(0.22 + 0.16 * (double)n).add(s.scale(n == 0 ? 0.12 : -0.12)).add(0.0, 0.05, 0.0))
                    );
                }
                break;
            case SLASH2:
                if (n == 0) {
                    on(c, p, 4.8, 2.4, 0.0, 8.0F, 2, 0.06, 0.1);
                }

                if (n == 1) {
                    on(c, p, 4.8, 1.8, 0.0, 7.0F, 2, 0.75, 0.16);
                }
                break;
            case DASH:
                if (t == 2) {
                    Wang.push(p, q.aim.scale(1.3).add(0.0, 0.3, 0.0));
                }

                if (t > 2 && t <= 8 && !p.horizontalCollision) {
                    Wang.push(p, q.aim.scale(1.28).add(0.0, p.getDeltaMovement().y, 0.0));
                    swept(c, p, q, 1.9, 8.0F, vx -> Wang.shove(vx, q.aim.scale(0.5).add(0.0, 0.2, 0.0)));
                }
                break;
            case LUNGE:
                if (t == 3) {
                    q.prey = Wang.prey(c, p, 12.0);
                    Vec3 d = q.prey == null ? w : Wang.to(p, q.prey);
                    Wang.push(p, d.scale(q.prey == null ? 1.1 : Math.min(1.7, (double)p.distanceTo(q.prey) * 0.3)).add(0.0, 0.28, 0.0));
                }

                if (t == 4 || t == 5) {
                    after(c, p, 9.0, 1.5);
                }

                if (n == 0) {
                    on(c, p, 5.0, 2.4, -0.1, 14.0F, 2, vx -> {
                        Wang.shove(vx, w.scale(0.4).add(0.0, -0.1, 0.0));
                        Wang.root(p, vx, 7);
                    });
                }
                break;
            case SLASH3:
                if (n == 0) {
                    all(c, p, p.position(), 4.4, 7.0F, 1, vx -> Wang.shove(vx, Wang.to(p, vx).scale(-0.1).add(0.0, 0.12, 0.0)));
                }

                if (n == 1) {
                    Wang.push(p, w.scale(0.3).add(0.0, 0.2, 0.0));
                    all(c, p, p.position(), 4.7, 9.0F, 2, vx -> move(c, p, vx, Wang.to(p, vx).scale(0.75).add(0.0, 0.4, 0.0)));
                }
                break;
            case SLASH5:
                if (t == 4) {
                    Wang.push(p, w.scale(0.42).add(0.0, 0.44, 0.0));
                }

                if (t == 8) {
                    Wang.push(p, w.scale(0.5).add(0.0, -0.8, 0.0));
                }

                if (n == 0) {
                    art(c, p, null, p.position().add(w.scale(1.4)).add(0.0, 1.0, 0.0), w, 0);
                    snd(p, "sung_cut", 1.1F, 0.7F);
                    off(c, p, 5.2, 2.8, -0.1, 17.0F, w.add(0.0, -0.25, 0.0), 2.0, 9, 7.0F, 2.4);
                }
                break;
            case COUNTER:
                if (n == 0) {
                    on(c, p, 4.7, 2.3, -0.1, 11.0F, 2, 0.04, 0.3);
                }

                if (n == 1) {
                    all(c, p, p.position(), 5.0, 13.0F, 3, vx -> move(c, p, vx, Wang.to(p, vx).scale(1.15).add(0.0, 0.4, 0.0)));
                }
                break;
            case WAVE:
                if (n == 0) {
                    snd(p, "sung_cut", 1.0F, 0.75F);

                    for (int i = -1; i <= 1; i++) {
                        Vec3 d = Wang.aim(c, p, 20.0).yRot((float)i * 0.2F);
                        Wang.bolt(c, p, p.position().add(w.scale(0.9)).add(0.0, 1.1, 0.0), d, 1.7, 11, 0.8, 1, (vx, at) -> {
                            if (land(c, p, vx, 7.0F, 2)) {
                                Wang.shove(vx, d.scale(0.45).add(0.0, 0.4, 0.0));
                            }

                            return true;
                        }, null);
                    }
                }
                break;
            case SLASH4:
                if (n >= 0) {
                    on(c, p, 4.8, 2.2, -0.05, (float)(6 + 2 * n), 1 + n, 0.1, n == 0 ? 0.3 : 0.96);
                }
                break;
            case GRIP:
                if (t <= 5) {
                    after(c, p, 9.0, 1.3);
                }

                if (n == 0) {
                    LivingEntity v = first(Wang.front(c, p, 4.9, 1.9, 0.0));
                    q.prey = v != null && land(c, p, v, 6.0F, 2) ? v : null;
                }

                if (t > 6 && t < 11 && q.prey != null) {
                    Wang.hold(q.prey, p.position().add(w.scale(1.1)).add(0.0, t < 10 ? 1.3 : 0.0, 0.0));
                }

                if (n == 1 && q.prey != null) {
                    c.lastImpact = -1;
                    if (land(c, p, q.prey, 11.0F, 3)) {
                        Wang.fling(c, p, q.prey, new Vec3(w.x * 0.1, -1.0, w.z * 0.1), 2.2, 6, 7.0F, 2.4);
                    }

                    snd(p, "wang_bones", 0.9F, 1.0F);
                }
                break;
            case ULTIMATE:
                if (n == 0 || n == 1) {
                    on(c, p, 5.4, 2.8, -0.1, 6.0F, 2, vx -> Wang.root(p, vx, 5));
                }

                if (t == 12) {
                    art(c, p, null, p.position(), w, 0);
                    snd(p, "wang_gust", 1.4F, 0.7F);
                }

                if (t >= 13 && t < 25) {
                    storm(c, p, 8.0, 0.4);
                    if (q.prey != null && p.distanceToSqr(q.prey) < 80.0) {
                        Wang.push(p, Wang.to(p, q.prey).scale(Math.min(0.5, Math.max(0.0, (double)p.distanceTo(q.prey) - 1.4) * 0.3)).add(0.0, 0.1, 0.0));
                    }
                }

                if (n >= 2 && n < 6) {
                    snd(p, "sung_cut", 0.9F, 0.9F + 0.08F * (float)n);
                    all(c, p, p.position().add(0.0, 0.6, 0.0), 6.6, 5.0F, 2, vx -> {
                    });
                }

                if (t == 26) {
                    Wang.push(p, w.scale(0.15).add(0.0, 0.6, 0.0));
                }

                if (t == 30) {
                    Wang.push(p, w.scale(0.2).add(0.0, -1.5, 0.0));
                }

                if (n == 6) {
                    art(c, p, q.prey, p.position().add(w.scale(1.4)), w, 1);
                    c.lastImpact = -1;

                    for (LivingEntity v : Wang.round(c, p, p.position().add(w), 6.0)) {
                        if (land(c, p, v, 21.0F, 3)) {
                            Wang.fling(c, p, v, new Vec3(w.x * 0.2, -1.0, w.z * 0.2), 2.8, 10, 9.0F, 3.4);
                        }
                    }

                    Wang.ground(c, p, Wang.floor(p.serverLevel(), p.position().add(w.scale(1.3)), 6.0), 3.0, null, 0.0F);
                }
            case PARRY:
            default:
                break;
            case FLURRY:
                if (n >= 0 && n < 7) {
                    snd(p, "sung_cut", 0.4F, 1.1F + 0.05F * (float)n);
                    on(
                        c,
                        p,
                        5.0,
                        2.7,
                        -0.2,
                        2.8F,
                        1,
                        vx -> Wang.shove(vx, w.scale(0.07).add(s.scale(n % 2 == 0 ? 0.14 : -0.14)).add(0.0, 0.04, 0.0))
                    );
                }

                if (n == 7) {
                    art(c, p, null, p.position().add(w.scale(1.4)).add(0.0, 1.2, 0.0), w, 0);
                    off(c, p, 5.3, 2.8, -0.1, 9.0F, w.add(0.0, 0.2, 0.0), 1.9, 10, 6.0F, 1.8);
                }
                break;
            case CROSS:
                if (n == 0) {
                    on(c, p, 5.2, 2.7, -0.05, 8.0F, 2, vx -> {
                        Wang.root(p, vx, 5);
                        Wang.shove(vx, w.scale(-0.08));
                    });
                }

                if (n == 1) {
                    art(c, p, null, p.position().add(w.scale(1.4)).add(0.0, 1.2, 0.0), w, 0);
                    off(c, p, 5.3, 2.8, -0.1, 14.0F, w.add(0.0, 0.34, 0.0), 1.8, 10, 6.0F, 1.8);
                }
                break;
            case BURST:
                if (t == 3) {
                    art(c, p, null, p.position(), w, 0);
                    snd(p, "wang_gust", 1.1F, 0.85F);
                }

                if (t >= 4 && t < 18) {
                    storm(c, p, 6.4, 0.24);
                }

                if (n >= 0) {
                    snd(p, "sung_cut", 0.6F, 1.0F + 0.08F * (float)n);
                    all(c, p, p.position(), 5.6, n == 4 ? 7.0F : 4.0F, 2, vx -> {
                        if (n == 4) {
                            move(c, p, vx, Wang.to(p, vx).scale(1.1).add(0.0, 0.7, 0.0));
                        }
                    });
                }
                break;
            case SMASH:
                leap(c, p, q, t, 0.74, -1.5);
                if (n == 0) {
                    quake(c, p, w, 1.4, 2.7, 22.0F, 3.9, 0.4);
                    art(c, p, null, p.position().add(w.scale(1.4)), w, 0);
                }
                break;
            case SIGNATURE:
                if (n >= 0) {
                    art(c, p, null, p.position().add(w.scale(1.4)).add(0.0, 1.2, 0.0), w, n);
                    snd(p, "sung_cut", 0.9F, 1.05F - 0.12F * (float)n);
                    if (n < 2) {
                        on(c, p, 5.2, 2.8, -0.1, 7.0F, 2, 0.1, 0.1);
                    } else {
                        off(c, p, 5.5, 2.8, -0.1, 14.0F, w.add(0.0, 0.2, 0.0), 2.1, 11, 7.0F, 2.1);
                    }
                }
        }
    }

    private static void storm(Combat c, ServerPlayer p, double range, double up) {
        for (LivingEntity v : Wang.round(c, p, p.position(), range)) {
            Vec3 d = Wang.to(p, v);
            double far = (double)p.distanceTo(v);
            double high = v.getY() - p.getY();
            Wang.shove(v, Wang.right(d).scale(0.62).subtract(d.scale((far - 2.4) * 0.2)).add(0.0, high < 1.6 ? up : -0.05, 0.0));
            v.fallDistance = 0.0F;
        }
    }

    private static void coil(Combat c, ServerPlayer p, GarouArt.Mind q, Denji.Move m, int t, int n) {
        Vec3 w = Wang.way(p);
        Vec3 s = Wang.right(w);
        switch (m) {
            case SLASH1:
                if (n == 0) {
                    on(c, p, 4.8, 1.8, 0.0, 6.0F, 1, vx -> Wang.shove(vx, s.scale(0.18).subtract(w.scale(0.06))));
                }

                if (n == 1) {
                    all(
                        c,
                        p,
                        p.position(),
                        4.4,
                        7.0F,
                        2,
                        vx -> Wang.shove(vx, Wang.to(p, vx).scale(0.3).add(Wang.right(Wang.to(p, vx)).scale(0.3)).add(0.0, 0.08, 0.0))
                    );
                }
                break;
            case SLASH2:
                if (n == 0) {
                    on(c, p, 4.8, 2.4, -0.1, 7.0F, 2, 0.12, 0.14);
                }

                if (n == 1) {
                    all(
                        c,
                        p,
                        p.position(),
                        4.6,
                        8.0F,
                        2,
                        vx -> Wang.shove(vx, Wang.right(Wang.to(p, vx)).scale(-0.5).add(Wang.to(p, vx).scale(0.3)).add(0.0, 0.16, 0.0))
                    );
                }
                break;
            case DASH:
                if (t >= 2 && t <= 8 && !p.horizontalCollision) {
                    Wang.push(
                        p,
                        q.aim
                            .scale(1.34)
                            .add(Wang.right(q.aim).scale(Math.cos((double)t * 1.4) * 0.24))
                            .add(0.0, Math.min(0.03, p.getDeltaMovement().y), 0.0)
                    );
                    swept(c, p, q, 1.7, 8.5F, vx -> Wang.shove(vx, q.aim.scale(0.7).add(0.0, 0.2, 0.0)));
                }
                break;
            case LUNGE:
                if (t <= 5) {
                    after(c, p, 11.0, 1.6);
                }

                if (n == 0) {
                    art(c, p, null, p.position().add(w).add(0.0, 1.3, 0.0), w, 0);
                    on(c, p, 5.2, 1.8, 0.0, 13.0F, 3, 0.95, 0.2);
                }
                break;
            case SLASH3:
                if (n == 0) {
                    on(c, p, 4.4, 2.0, -0.1, 7.0F, 2, vx -> Wang.shove(vx, w.scale(-0.14)));
                }

                if (n == 1) {
                    art(c, p, null, p.position().add(w).add(0.0, 1.3, 0.0), w, 0);
                    on(c, p, 5.2, 1.9, 0.0, 10.0F, 3, 0.95, 0.3);
                }
                break;
            case SLASH5:
                if (n == 0) {
                    art(c, p, null, p.position().add(w).add(0.0, 1.3, 0.0), w, 0);
                    snd(p, "wang_gust", 1.0F, 0.8F);
                    off(c, p, 5.6, 1.9, 0.0, 16.0F, w.add(0.0, 0.1, 0.0), 2.4, 13, 7.0F, 2.3);
                }
                break;
            case COUNTER:
                if (n == 0) {
                    on(c, p, 4.6, 2.0, -0.1, 10.0F, 2, vx -> Wang.root(p, vx, 5));
                }

                if (n == 1) {
                    all(c, p, p.position(), 4.8, 14.0F, 3, vx -> move(c, p, vx, Wang.to(p, vx).scale(0.4).add(0.0, 0.95, 0.0)));
                }
                break;
            case WAVE:
                if (n == 0) {
                    snd(p, "wang_gust", 1.0F, 0.95F);
                    Vec3 d = Wang.aim(c, p, 24.0);
                    new HashMap();
                    Wang.bolt(c, p, p.position().add(w).add(0.0, 1.2, 0.0), d, 1.25, 18, 1.5, 2, (vx, at) -> {
                        Wang.later(c, p, 1, () -> drill(c, p, vx, d, 4, 3.4F));
                        return true;
                    }, null);
                }
                break;
            case SLASH4:
                if (n == 0) {
                    all(c, p, p.position(), 4.2, 6.0F, 1, vx -> Wang.root(p, vx, 5));
                }

                if (n == 1) {
                    Wang.push(p, w.scale(0.1).add(0.0, 0.5, 0.0));
                    art(c, p, null, p.position(), w, 0);
                    all(c, p, p.position(), 4.0, 9.0F, 2, vx -> move(c, p, vx, new Vec3(0.0, 1.02, 0.0)));
                }
                break;
            case GRIP:
                if (t == 2) {
                    q.prey = Wang.prey(c, p, 9.0);
                }

                if (t >= 3 && t < 6 && q.prey != null && !Combat.defending(q.prey, p)) {
                    Wang.shove(q.prey, Wang.to(p, q.prey).scale(-0.7).add(0.0, 0.05, 0.0));
                }

                if (n == 0) {
                    LivingEntity v = first(Wang.front(c, p, 4.9, 2.0, 0.0));
                    q.prey = v != null && land(c, p, v, 5.0F, 2) ? v : null;
                }

                if (t > 6 && t < 12 && q.prey != null) {
                    double a = (double)(t - 6) * 1.2;
                    Wang.hold(q.prey, p.position().add(w.scale(Math.cos(a) * 1.9)).add(s.scale(Math.sin(a) * 1.9)).add(0.0, 0.35, 0.0));
                }

                if (t == 12 && q.prey != null) {
                    c.lastImpact = -1;
                    if (land(c, p, q.prey, 10.0F, 3)) {
                        Wang.fling(c, p, q.prey, w.add(0.0, 0.18, 0.0), 2.1, 11, 7.0F, 2.1);
                    }
                }
                break;
            case ULTIMATE:
                if (t >= 4 && t < 12) {
                    for (LivingEntity v : Wang.round(c, p, p.position().add(w.scale(2.0)), 9.0)) {
                        Wang.shove(
                            v, p.position().add(w.scale(2.0)).subtract(v.position()).scale(0.16).multiply(1.0, 0.0, 1.0).add(0.0, 0.05, 0.0)
                        );
                    }
                }

                if (t == 3) {
                    art(c, p, null, p.position().add(w.scale(2.0)).add(0.0, 1.0, 0.0), w, 0);
                    snd(p, "wang_hole", 0.9F, 1.2F);
                }

                if (n >= 0 && n < 3) {
                    on(c, p, 5.4, 2.8, -0.3, 7.0F, 2, vx -> Wang.root(p, vx, 7));
                }

                if (t == 24) {
                    snd(p, "wang_charge", 1.0F, 1.1F);
                }

                if (t == 30) {
                    q.aim = w;
                    art(c, p, q.prey, p.position().add(0.0, 1.2, 0.0), w, 1);
                    snd(p, "wang_roar", 1.1F, 1.0F);
                }

                if (t >= 30 && t <= 37) {
                    if (!p.horizontalCollision) {
                        Wang.push(p, q.aim.scale(t < 36 ? 1.45 : 0.5).add(0.0, Math.min(0.05, p.getDeltaMovement().y), 0.0));
                    }

                    for (LivingEntity v : Wang.round(c, p, p.position().add(q.aim.scale(1.2)), 2.8)) {
                        c.lastImpact = -1;
                        if (land(c, p, v, t == 37 ? 10.0F : 2.2F, 3)) {
                            if (t < 37) {
                                Wang.hold(v, p.position().add(q.aim.scale(2.6)).add(0.0, 0.4, 0.0));
                            } else {
                                Wang.fling(c, p, v, q.aim.add(0.0, 0.16, 0.0), 2.6, 14, 9.0F, 3.2);
                            }
                        }
                    }

                    if (Destruction.permitted(p, p.serverLevel())) {
                        Destruction.carve(p, p.serverLevel(), p.position().add(q.aim.scale(2.0)).add(0.0, 1.2, 0.0), 1.7, 1.2, q.aim, false);
                    }
                }
            case PARRY:
            default:
                break;
            case FLURRY:
                if (n >= 0 && n < 5) {
                    on(
                        c,
                        p,
                        4.9,
                        2.8,
                        -0.3,
                        3.8F,
                        1,
                        vx -> Wang.shove(vx, Wang.right(Wang.to(p, vx)).scale(n % 2 == 0 ? 0.26 : -0.26).add(0.0, 0.06, 0.0))
                    );
                }

                if (n == 5) {
                    art(c, p, null, p.position().add(w).add(0.0, 1.3, 0.0), w, 0);
                    off(c, p, 5.5, 2.0, -0.1, 10.0F, w.add(0.0, 0.16, 0.0), 2.1, 11, 6.0F, 1.9);
                }
                break;
            case CROSS:
                if (n == 0) {
                    on(c, p, 5.2, 2.0, 0.0, 8.0F, 2, vx -> Wang.shove(vx, w.scale(-0.2).add(0.0, 0.08, 0.0)));
                }

                if (n == 1) {
                    art(c, p, null, p.position().add(w).add(0.0, 1.3, 0.0), w, 0);
                    off(c, p, 5.4, 2.0, -0.1, 14.0F, w.add(0.0, 0.16, 0.0), 1.9, 10, 6.0F, 1.9);
                }
                break;
            case BURST:
                if (t == 3) {
                    q.aim = p.position().add(w.scale(2.6));
                    art(c, p, null, q.aim, w, 0);
                    snd(p, "wang_hole", 0.8F, 1.3F);
                }

                if (t >= 5 && t < 18) {
                    for (LivingEntity v : Wang.round(c, p, q.aim, 9.0)) {
                        Vec3 d = Wang.flat(v.position().subtract(q.aim));
                        double far = Math.max(0.2, d.length());
                        d = d.normalize();
                        Wang.shove(v, d.scale(-Math.min(0.62, far * 0.24)).add(Wang.right(d).scale(0.4)).add(0.0, 0.05, 0.0));
                    }
                }

                if (n >= 0 && n < 4) {
                    all(c, p, q.aim, 4.0, 3.5F, 1, vx -> {
                    });
                }

                if (n == 4) {
                    art(c, p, null, q.aim, w, 1);
                    snd(p, "wang_heavy", 0.9F, 1.1F);
                    all(c, p, q.aim, 5.0, 10.0F, 3, vx -> move(c, p, vx, new Vec3(0.0, 0.9, 0.0).add(Wang.to(p, vx).scale(0.35))));
                }
                break;
            case SMASH:
                leap(c, p, q, t, 0.68, -1.5);
                if (n == 0) {
                    art(c, p, null, p.position().add(w.scale(1.2)), w, 0);
                    quake(c, p, w, 1.2, 3.1, 21.0F, 4.0, 0.75);
                }
                break;
            case SIGNATURE:
                if (t == 2) {
                    q.aim = Wang.floor(p.serverLevel(), p.position().add(w.scale(2.4)), 3.0);
                    art(c, p, null, q.aim.add(0.0, 1.2, 0.0), w, 0);
                    snd(p, "wang_hole", 1.0F, 1.0F);
                }

                if (t >= 3 && t < 11) {
                    for (LivingEntity vx : Wang.round(c, p, q.aim, 11.0)) {
                        Wang.hold(vx, vx.position().lerp(q.aim.add(0.0, 0.7, 0.0), 0.4));
                    }
                }

                if (n == 0) {
                    art(c, p, null, q.aim.add(0.0, 1.2, 0.0), w, 1);
                    snd(p, "wang_shatter", 0.8F, 0.9F);
                    snd(p, "wang_heavy", 1.1F, 0.8F);
                    c.lastImpact = -1;

                    for (LivingEntity vx : Wang.round(c, p, q.aim, 4.4)) {
                        off(c, p, vx, 16.0F, w.add(0.0, 0.2, 0.0), 2.2, 12, 8.0F, 2.6);
                    }
                }
        }
    }

    private static void drill(Combat c, ServerPlayer p, LivingEntity v, Vec3 d, int times, float dmg) {
        Wang.job(p.serverLevel(), k -> {
            if (Wang.present(c, p) && v.isAlive() && k <= times * 2) {
                if (k % 2 == 1) {
                    c.lastImpact = -1;
                    if (land(c, p, v, dmg, 1)) {
                        Wang.shove(v, d.scale(k >= times * 2 - 1 ? 0.95 : 0.16).add(0.0, k >= times * 2 - 1 ? 0.32 : 0.1, 0.0));
                    }
                }

                return false;
            } else {
                return true;
            }
        });
    }

    private static void still(Combat c, ServerPlayer p, GarouArt.Mind q, Denji.Move m, int t, int n) {
        Vec3 w = Wang.way(p);
        Vec3 s = Wang.right(w);
        switch (m) {
            case SLASH1:
            case SLASH2:
                if (n >= 0) {
                    on(c, p, 5.0, 2.0, 0.0, n == 2 ? 7.0F : 4.0F, n == 2 ? 2 : 1, n == 2 ? 0.42 : 0.04, n == 2 ? 0.08 : 0.03);
                }
                break;
            case DASH:
                if (t == 2) {
                    LivingEntity v = Wang.prey(c, p, 16.0);
                    snd(p, "wang_blink", 0.9F, 1.2F);
                    art(c, p, v, p.position(), w, 0);
                    if (v != null) {
                        Wang.behind(p, v, 1.6);
                    } else {
                        Wang.blink(p, p.position().add(w.scale(9.0)), null);
                    }
                }

                if (t == 3) {
                    swept(c, p, q, 2.0, 8.0F, vx -> Wang.root(p, vx, 5));
                }
                break;
            case LUNGE:
                if (t == 5) {
                    q.prey = Wang.prey(c, p, 14.0);
                    q.from = p.position();
                }

                if (n == 0) {
                    if (q.prey != null) {
                        LivingEntity v = q.prey;
                        Vec3 d = Wang.to(p, v);
                        if (p.distanceToSqr(v) < 200.0) {
                            Wang.blink(p, v.position().add(d.scale(2.2 + (double)v.getBbWidth() * 0.5)), null);
                            art(c, p, v, q.from.add(0.0, 1.2, 0.0), p.position().subtract(q.from), 0);
                            Wang.root(p, v, 6);
                            Wang.later(c, p, 4, () -> {
                                c.lastImpact = -1;
                                if (v.isAlive() && land(c, p, v, 14.0F, 3)) {
                                    move(c, p, v, d.scale(0.4).add(0.0, 0.42, 0.0));
                                }
                            });
                        }
                    } else {
                        Wang.push(p, w.scale(1.5));
                    }
                }
                break;
            case SLASH3:
                if (n == 0) {
                    on(c, p, 5.0, 2.0, 0.0, 6.0F, 1, 0.05, 0.04);
                }

                if (n > 0) {
                    all(
                        c,
                        p,
                        p.position(),
                        4.4,
                        n == 2 ? 8.0F : 6.0F,
                        n,
                        vx -> move(c, p, vx, Wang.to(p, vx).scale(n == 2 ? 0.95 : 0.06).add(0.0, n == 2 ? 0.36 : 0.06, 0.0))
                    );
                }
                break;
            case SLASH5:
                if (n == 0) {
                    art(c, p, null, p.position().add(w).add(0.0, 1.35, 0.0), w, 0);
                    snd(p, "wang_thunder", 0.6F, 1.4F);
                    off(c, p, 5.6, 2.0, 0.0, 17.0F, w.add(0.0, 0.1, 0.0), 2.7, 13, 8.0F, 2.4);
                }
                break;
            case COUNTER:
                if (t == 2 && q.prey != null) {
                    Wang.root(p, q.prey, 6);
                }

                if (n == 0) {
                    on(c, p, 4.8, 2.0, -0.1, 9.0F, 2, 0.02, 0.03);
                }

                if (n == 1) {
                    on(c, p, 4.8, 2.0, -0.1, 8.0F, 2, 0.05, 0.06);
                }

                if (n == 2) {
                    on(c, p, 5.0, 2.0, -0.1, 11.0F, 3, 0.18, 1.16);
                }
                break;
            case WAVE:
                if (n == 0) {
                    Vec3 a = p.position().add(w.scale(0.7)).add(0.0, 1.35, 0.0);
                    Vec3 d = Wang.aim(c, p, 26.0);
                    snd(p, "wang_cutspace", 0.8F, 1.25F);
                    art(c, p, null, a, d.scale(20.0), 0);
                    c.lastImpact = -1;

                    for (LivingEntity vx : Wang.along(c, p, a, a.add(d.scale(20.0)), 1.1)) {
                        if (land(c, p, vx, 14.0F, 3)) {
                            Wang.shove(vx, d.scale(0.8).add(0.0, 0.22, 0.0));
                        }
                    }
                }
                break;
            case SLASH4:
                if (n >= 0) {
                    on(c, p, 4.9, 2.0, 0.0, (float)(6 + 3 * n), 1 + n, 0.1, n == 0 ? 0.1 : 1.05);
                }
                break;
            case GRIP:
                if (n == 0) {
                    LivingEntity v = Wang.prey(c, p, 9.0);
                    if (v != null && p.distanceToSqr(v) > 9.0) {
                        Wang.blink(p, v.position().subtract(Wang.to(p, v).scale(1.5 + (double)v.getBbWidth() * 0.5)), v);
                    }

                    q.prey = v != null && land(c, p, v, 6.0F, 2) ? v : null;
                    if (v != null) {
                        art(c, p, v, Wang.mid(v), w, 0);
                        snd(v, "wang_thunder", 0.6F, 1.5F);
                    }
                }

                if (t > 6 && t < 11 && q.prey != null) {
                    Wang.hold(q.prey, p.position().add(w.scale(1.3)).add(0.0, 0.7, 0.0));
                }

                if (n == 1 && q.prey != null) {
                    c.lastImpact = -1;
                    if (land(c, p, q.prey, 11.0F, 3)) {
                        Wang.fling(c, p, q.prey, w.add(0.0, -0.3, 0.0), 2.4, 11, 7.0F, 2.2);
                    }
                }
                break;
            case ULTIMATE:
                if (t == 2) {
                    snd(p, "wang_charge", 0.9F, 1.3F);
                    q.prey = Wang.prey(c, p, 14.0);
                    if (q.prey != null && p.distanceToSqr(q.prey) > 12.0) {
                        Wang.blink(p, q.prey.position().subtract(Wang.to(p, q.prey).scale(1.7 + (double)q.prey.getBbWidth() * 0.5)), q.prey);
                    }
                }

                if (n >= 0 && n < 9) {
                    on(c, p, 5.8, 2.8, -0.2, 3.6F, 1, vx -> {
                        Wang.root(p, vx, 7);
                        Wang.shove(vx, new Vec3(0.0, 0.05, 0.0));
                    });
                }

                if (n == 9) {
                    art(c, p, q.prey, p.position().add(w).add(0.0, 1.35, 0.0), w, 0);
                    snd(p, "wang_sky", 1.3F, 1.1F);
                    snd(p, "wang_thunder", 1.0F, 0.8F);
                    off(c, p, 7.0, 3.0, -0.1, 24.0F, w.add(0.0, 0.13, 0.0), 3.2, 20, 12.0F, 4.2);
                }
            case PARRY:
            default:
                break;
            case FLURRY:
                if (n >= 0 && n < 8) {
                    on(c, p, 5.2, 2.4, -0.1, 2.7F, 1, vx -> Wang.root(p, vx, 3));
                }

                if (n == 8) {
                    art(c, p, null, p.position().add(w).add(0.0, 1.35, 0.0), w, 0);
                    off(c, p, 5.6, 2.2, -0.1, 10.0F, w.add(0.0, 0.12, 0.0), 2.5, 12, 7.0F, 2.1);
                }
                break;
            case CROSS:
                if (n == 0) {
                    art(c, p, null, p.position().add(w.scale(1.2)).add(0.0, 1.0, 0.0), w, 0);
                    on(c, p, 5.2, 2.0, 0.0, 9.0F, 2, vx -> move(c, p, vx, new Vec3(0.0, 1.0, 0.0)));
                }

                if (t == 11 && q.prey != null) {
                    after(c, p, 9.0, 1.2);
                }

                if (n == 1) {
                    on(c, p, 5.6, 2.4, -0.3, 13.0F, 3, vx -> Wang.fling(c, p, vx, w.add(0.0, 0.5, 0.0), 2.0, 9, 7.0F, 2.0));
                }
                break;
            case BURST:
                if (n >= 0 && n < 4) {
                    List<LivingEntity> l = Wang.round(c, p, p.position(), 8.0);
                    if (!l.isEmpty()) {
                        LivingEntity v = l.get(n % l.size());
                        art(c, p, v, Wang.mid(v), Wang.to(p, v), n);
                        c.lastImpact = -1;
                        snd(v, "sung_swift", 0.7F, 1.3F);
                        if (land(c, p, v, 6.0F, 2)) {
                            Wang.root(p, v, 9);
                        }
                    }
                }

                if (n == 4) {
                    snd(p, "wang_thunder", 0.9F, 1.1F);
                    art(c, p, null, p.position(), w, 5);
                    all(c, p, p.position(), 8.0, 10.0F, 3, vx -> move(c, p, vx, Wang.to(p, vx).scale(0.85).add(0.0, 0.62, 0.0)));
                }
                break;
            case SMASH:
                if (t == 3) {
                    q.prey = Wang.prey(c, p, 14.0);
                    if (q.prey != null) {
                        Wang.blink(p, q.prey.position().subtract(w.scale(1.2)).add(0.0, 3.2, 0.0), q.prey);
                    } else {
                        Wang.push(p, w.scale(0.3).add(0.0, 0.7, 0.0));
                    }
                }

                if (t > 3 && t < 11) {
                    Wang.hover(p, 0.05);
                }

                if (t == 11 || t == 12) {
                    Wang.push(p, new Vec3(0.0, -1.8, 0.0));
                }

                if (n == 0) {
                    art(c, p, null, p.position().add(w.scale(1.2)), w, 0);
                    quake(c, p, w, 1.2, 3.2, 23.0F, 4.0, 0.6);
                    snd(p, "wang_thunder", 0.8F, 0.9F);
                }
                break;
            case SIGNATURE:
                if (n == 0) {
                    LivingEntity v = first(Wang.front(c, p, 6.0, 1.7, 0.0));
                    if (v != null) {
                        art(c, p, v, Wang.mid(v), w, 0);
                        snd(v, "sung_pierce", 1.0F, 1.2F);
                        mind(c).wear.put(v.getUUID(), 9);
                        if (land(c, p, v, 9.0F, 3)) {
                            Wang.root(p, v, 15);
                            Wang.later(c, p, 13, () -> {
                                if (v.isAlive()) {
                                    c.lastImpact = -1;
                                    art(c, p, v, Wang.mid(v), w, 1);
                                    snd(v, "wang_detonate", 1.0F, 1.1F);
                                    off(c, p, v, 15.0F, w.add(0.0, 0.2, 0.0), 1.9, 10, 6.0F, 2.0);
                                }
                            });
                        }
                    }
                }
        }
    }

    private static void mountain(Combat c, ServerPlayer p, GarouArt.Mind q, Denji.Move m, int t, int n) {
        Vec3 w = Wang.way(p);
        Vec3 s = Wang.right(w);
        ServerLevel l = p.serverLevel();
        switch (m) {
            case SLASH1:
                if (n == 0) {
                    snd(p, "wang_stomp", 0.6F, 1.1F);
                    on(c, p, 5.2, 2.8, 0.0, 13.0F, 3, 0.85, 0.2);
                }
                break;
            case SLASH2:
                if (n == 0) {
                    on(c, p, 5.2, 3.0, -0.25, 13.0F, 3, vx -> move(c, p, vx, s.scale(-0.7).add(w.scale(0.35)).add(0.0, 0.22, 0.0)));
                }
                break;
            case DASH:
            case LUNGE:
                boolean on = m == Denji.Move.DASH ? t >= 3 && t <= 10 : t >= 3 && t <= 8;
                if (on) {
                    Vec3 d = m == Denji.Move.LUNGE && q.prey != null && p.distanceToSqr(q.prey) < 140.0 && t < 5 ? (q.aim = Wang.to(p, q.prey)) : q.aim;
                    if (Destruction.permitted(p, l)) {
                        for (int i = 1; i <= 2; i++) {
                            Destruction.carve(p, l, p.position().add(d.scale((double)i * 1.1)).add(0.0, 1.3, 0.0), 1.5, 1.1, d, false);
                        }
                    }

                    Wang.push(p, d.scale(m == Denji.Move.DASH ? 1.05 : 1.2).add(0.0, Math.min(0.0, p.getDeltaMovement().y), 0.0));
                    if (t % 3 == 0) {
                        snd(p, "wang_stomp", 0.8F, 0.9F);
                        art(c, p, null, Wang.floor(l, p.position(), 2.0), d, t);
                    }

                    for (LivingEntity vx : Wang.round(c, p, p.position().add(d.scale(0.8)), 2.2)) {
                        if (q.seen.add(vx.getId())) {
                            c.lastImpact = -1;
                            land(c, p, vx, m == Denji.Move.DASH ? 10.0F : 14.0F, 3);
                        }

                        if (!Combat.defending(vx, p)) {
                            Wang.shove(vx, d.scale(1.35).add(0.0, 0.14, 0.0));
                        }
                    }
                }

                if (m == Denji.Move.LUNGE && t == 8) {
                    for (LivingEntity vx : Wang.front(c, p, 4.4, 2.6, -0.1)) {
                        if (q.seen.contains(vx.getId())) {
                            Wang.fling(c, p, vx, q.aim.add(0.0, 0.14, 0.0), 2.1, 10, 7.0F, 2.3);
                        }
                    }
                }
                break;
            case SLASH3:
                if (n == 0) {
                    on(c, p, 5.4, 3.0, -0.2, 16.0F, 3, 1.15, 0.28);
                    Wang.ground(c, p, Wang.floor(l, p.position().add(w.scale(1.4)), 3.0), 1.3, null, 0.0F);
                }
                break;
            case SLASH5:
                if (n == 0) {
                    quake(c, p, w, 2.0, 3.4, 19.0F, 4.6, 0.6);
                    art(c, p, null, p.position().add(w.scale(2.0)), w, 0);
                }
                break;
            case COUNTER:
                if (n == 0) {
                    on(c, p, 4.8, 2.6, -0.1, 9.0F, 3, vx -> Wang.root(p, vx, 7));
                    snd(p, "wang_bones", 0.8F, 0.9F);
                }

                if (n == 1) {
                    snd(p, "wang_heavy", 1.1F, 0.8F);
                    off(c, p, 5.6, 3.0, -0.1, 18.0F, w.add(0.0, 0.14, 0.0), 2.7, 14, 10.0F, 3.2);
                }
                break;
            case WAVE:
                if (n == 0) {
                    LivingEntity v = Wang.prey(c, p, 17.0);
                    Vec3 d = v == null ? w : Wang.to(p, v);
                    snd(p, "wang_fissure", 1.2F, 0.85F);
                    art(c, p, null, p.position().add(w.scale(1.4)), d, 0);
                    Wang.ground(c, p, Wang.floor(l, p.position().add(w.scale(1.4)), 3.0), 2.0, null, 0.0F);
                    Wang.fissure(c, p, p.position().add(d.scale(2.0)), d, 16, 2.0, 1.7, 14.0F, 0.9, true);
                }
                break;
            case SLASH4:
                if (n == 0) {
                    snd(p, "wang_heavy", 0.8F, 1.0F);
                    on(c, p, 5.2, 2.6, -0.1, 15.0F, 3, 0.12, 1.28);
                }
                break;
            case GRIP:
                if (t <= 5) {
                    after(c, p, 8.0, 0.8);
                }

                if (n == 0) {
                    LivingEntity v = first(Wang.front(c, p, 5.0, 2.4, 0.0));
                    q.prey = v != null && land(c, p, v, 6.0F, 3) ? v : null;
                    if (q.prey != null) {
                        snd(p, "wang_bones", 1.0F, 0.85F);
                    }
                }

                if (t > 6 && t < 10 && q.prey != null) {
                    Wang.hold(q.prey, p.position().add(w.scale(0.9)).add(0.0, (double)(t - 6) * 0.65, 0.0));
                }

                if (n == 1 && q.prey != null) {
                    c.lastImpact = -1;
                    Vec3 at = p.position().add(w.scale(1.8));
                    art(c, p, q.prey, at, w, 0);
                    if (land(c, p, q.prey, 15.0F, 3)) {
                        Wang.fling(c, p, q.prey, new Vec3(w.x * 0.3, -1.0, w.z * 0.3), 2.6, 7, 8.0F, 3.2);
                    }
                }
                break;
            case ULTIMATE:
                if (t == 4) {
                    snd(p, "wang_roar", 1.4F, 0.6F);
                    art(c, p, null, p.position(), w, 0);

                    for (LivingEntity v : Wang.round(c, p, p.position(), 9.0)) {
                        Combat.slow(p, v, 24, 3);
                        if (v instanceof Rival r) {
                            r.stagger(8);
                        }
                    }
                }

                if (n == 0 || n == 1) {
                    Vec3 at = Wang.floor(l, p.position().add(s.scale(n == 0 ? 0.6 : -0.6)), 3.0);
                    snd(p, "wang_stomp", 1.3F, 0.8F);
                    art(c, p, null, at, w, 1 + n);
                    all(c, p, at, 7.0, 7.0F, 3, vx -> move(c, p, vx, new Vec3(0.0, 0.62, 0.0).subtract(Wang.to(p, vx).scale(0.12))));
                    Wang.ground(c, p, at, 1.6, null, 0.0F);
                }

                if (t == 22) {
                    Wang.push(p, w.scale(0.25).add(0.0, 0.72, 0.0));
                }

                if (t == 27 || t == 28) {
                    Wang.push(p, w.scale(0.2).add(0.0, -1.8, 0.0));
                }

                if (n == 2) {
                    LivingEntity vx = Wang.prey(c, p, 20.0);
                    Vec3 d = vx == null ? w : Wang.to(p, vx);
                    Vec3 at = Wang.floor(l, p.position().add(w.scale(1.5)), 4.0);
                    art(c, p, vx, at, d, 3);
                    snd(p, "wang_sky", 1.8F, 0.7F);
                    all(c, p, at, 6.0, 25.0F, 3, x -> move(c, p, x, d.scale(0.6).add(0.0, 0.95, 0.0)));
                    Wang.ground(c, p, at, 5.4, null, 0.0F);

                    for (int i = -1; i <= 1; i++) {
                        Wang.fissure(c, p, at.add(d.scale(3.0)), d.yRot((float)i * 0.42F), i == 0 ? 22 : 14, 2.2, 2.4, 13.0F, 1.0, true);
                    }
                }
            case PARRY:
            default:
                break;
            case FLURRY:
                if (n == 0 || n == 1) {
                    snd(p, "wang_stomp", 0.5F, 1.1F);
                    on(c, p, 5.3, 2.9, -0.1, 7.0F, 3, 0.3, 0.12);
                }

                if (n == 2) {
                    on(c, p, 5.3, 2.8, -0.1, 7.0F, 3, 0.1, 0.7);
                }

                if (n == 3) {
                    quake(c, p, w, 1.8, 3.0, 12.0F, 4.4, 0.55);
                    art(c, p, null, p.position().add(w.scale(1.8)), w, 0);
                }
                break;
            case CROSS:
                if (n == 0) {
                    on(c, p, 5.2, 2.8, 0.0, 12.0F, 3, vx -> Wang.root(p, vx, 7));
                    Wang.ground(c, p, Wang.floor(l, p.position().add(w.scale(1.6)), 3.0), 1.5, null, 0.0F);
                }

                if (n == 1) {
                    snd(p, "wang_heavy", 1.1F, 0.85F);
                    off(c, p, 5.6, 3.0, -0.2, 17.0F, s.scale(-0.4).add(w).add(0.0, 0.16, 0.0), 2.3, 12, 9.0F, 2.7);
                }
                break;
            case BURST:
                if (n >= 0) {
                    snd(p, "wang_stomp", 1.2F, 0.95F - 0.08F * (float)n);
                    double r = (double)(5 + n * 2);
                    Vec3 at = Wang.floor(l, p.position(), 2.0);
                    art(c, p, null, at, w, n);
                    all(
                        c,
                        p,
                        at,
                        r,
                        (float)(7 + n * 3),
                        2 + n / 2,
                        vx -> move(c, p, vx, Wang.to(p, vx).scale(0.18 + 0.2 * (double)n).add(0.0, n == 2 ? 0.95 : 0.42, 0.0))
                    );
                    Wang.ground(c, p, at.add(w.scale(1.2)), n == 2 ? 3.4 : 1.4, null, 0.0F);
                }
                break;
            case SMASH:
                leap(c, p, q, t, 0.82, -2.0);
                if (n == 0) {
                    art(c, p, null, p.position().add(w.scale(1.4)), w, 0);
                    quake(c, p, w, 1.4, 4.6, 27.0F, 5.6, 0.75);
                    snd(p, "wang_sky", 0.8F, 1.1F);
                }
                break;
            case SIGNATURE:
                if (t == 8) {
                    snd(p, "wang_charge", 0.8F, 0.7F);
                }

                if (n == 0) {
                    Vec3 at = Wang.floor(l, p.position().add(w.scale(1.6)), 3.0);
                    art(c, p, null, at, w, 0);
                    snd(p, "wang_sky", 1.3F, 0.85F);
                    all(c, p, at, 9.5, 19.0F, 3, vx -> move(c, p, vx, Wang.to(p, vx).scale(0.35).add(0.0, 1.05, 0.0)));
                    Wang.ground(c, p, at, 5.2, null, 0.0F);
                }
        }
    }

    private static void wings(Combat c, ServerPlayer p, GarouArt.Mind q, Denji.Move m, int t, int n) {
        Vec3 w = Wang.way(p);
        Vec3 s = Wang.right(w);
        ServerLevel l = p.serverLevel();
        switch (m) {
            case SLASH1:
                if (n >= 0) {
                    on(
                        c,
                        p,
                        5.0,
                        2.6,
                        -0.05,
                        n == 3 ? 6.0F : 3.4F,
                        n == 3 ? 2 : 1,
                        vx -> Wang.shove(vx, n == 3 ? w.scale(0.42).add(0.0, 0.08, 0.0) : s.scale(n % 2 == 0 ? -0.1 : 0.1).add(0.0, 0.03, 0.0))
                    );
                }
                break;
            case SLASH2:
                if (n >= 0) {
                    on(c, p, 5.0, 2.4, 0.0, 7.0F, 2, 0.2 + 0.4 * (double)n, 0.08);
                }
                break;
            case DASH:
                if (t >= 2 && t <= 8 && !p.horizontalCollision) {
                    Vec3 d = p.onGround() && p.getXRot() > -12.0F ? Wang.way(p) : p.getLookAngle();
                    Wang.push(p, d.scale(1.42).add(0.0, t == 2 ? 0.16 : 0.0, 0.0));
                    p.fallDistance = 0.0F;
                    c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60);
                    swept(c, p, q, 2.0, 9.0F, vx -> Wang.shove(vx, d.scale(0.6).add(0.0, 0.34, 0.0)));
                }

                if (t == 2) {
                    art(c, p, null, p.position(), w, 0);
                }
                break;
            case LUNGE:
                if (t == 3) {
                    q.prey = Wang.prey(c, p, 16.0);
                    snd(p, "wang_gust", 1.0F, 1.1F);
                }

                if (t >= 3 && t <= 7) {
                    Vec3 d = q.prey != null && p.distanceToSqr(q.prey) > 5.0
                        ? Wang.mid(q.prey).subtract(p.position().add(0.0, 0.9, 0.0)).normalize()
                        : p.getLookAngle();
                    if (q.prey == null || p.distanceToSqr(q.prey) > 5.0) {
                        Wang.push(p, d.scale(1.75));
                    }

                    c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60);
                }

                if ((n == 0 || t == 7 && q.seen.isEmpty()) && on(c, p, 5.2, 2.6, -0.2, 14.0F, 3, 1.05, 0.34)) {
                    q.seen.add(1);
                }
                break;
            case SLASH3:
                if (n == 0) {
                    all(c, p, p.position(), 4.8, 7.0F, 2, vx -> Wang.shove(vx, Wang.to(p, vx).scale(-0.1).add(0.0, 0.2, 0.0)));
                }

                if (n == 1) {
                    all(c, p, p.position(), 5.0, 10.0F, 3, vx -> move(c, p, vx, Wang.to(p, vx).scale(0.9).add(0.0, 0.45, 0.0)));
                }
                break;
            case SLASH5:
                if (t == 4) {
                    Wang.push(p, w.scale(0.3).add(0.0, 0.4, 0.0));
                }

                if (n == 0) {
                    art(c, p, null, p.position().add(w.scale(1.3)).add(0.0, 1.2, 0.0), w, 0);
                    off(c, p, 5.4, 2.8, -0.1, 17.0F, p.onGround() ? w.add(0.0, 0.14, 0.0) : w.add(0.0, -0.7, 0.0), 2.3, 12, 8.0F, 2.5);
                }
                break;
            case COUNTER:
                if (n == 0) {
                    on(c, p, 4.8, 2.4, -0.1, 8.0F, 2, 0.02, 0.05);
                }

                if (n == 1) {
                    on(c, p, 5.0, 2.4, -0.1, 9.0F, 2, 0.05, 0.1);
                }

                if (n == 2) {
                    on(c, p, 5.0, 2.4, -0.1, 11.0F, 3, 0.1, 1.2);
                    Wang.push(p, new Vec3(0.0, 0.6, 0.0));
                }
                break;
            case WAVE:
                if (t == 3 && p.onGround()) {
                    Wang.push(p, new Vec3(0.0, 0.36, 0.0));
                }

                if (n == 0) {
                    snd(p, "wang_gust", 1.2F, 0.8F);

                    for (int i = -2; i <= 2; i++) {
                        Vec3 d = Wang.aim(c, p, 26.0).yRot((float)i * 0.16F);
                        Wang.bolt(c, p, p.position().add(w).add(0.0, 1.4, 0.0), d, 1.9, 13, 0.85, 3, (vxx, at) -> {
                            if (land(c, p, vxx, 6.0F, 2)) {
                                Wang.shove(vxx, d.scale(0.4).add(0.0, 0.2, 0.0));
                            }

                            return true;
                        }, null);
                    }
                }
                break;
            case SLASH4:
                if (n == 0) {
                    on(c, p, 5.0, 2.4, -0.1, 10.0F, 2, 0.05, 1.12);
                    Wang.push(p, w.scale(0.06).add(0.0, 0.94, 0.0));
                    c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60);
                    art(c, p, null, p.position(), w, 0);
                }

                if (n == 1) {
                    on(c, p, 5.0, 2.6, -0.4, 6.0F, 1, 0.05, 0.5);
                }
                break;
            case GRIP:
                if (t <= 5) {
                    after(c, p, 9.0, 1.3);
                }

                if (n == 0) {
                    LivingEntity v = first(Wang.front(c, p, 5.2, 2.2, 0.0));
                    q.prey = v != null && land(c, p, v, 6.0F, 3) ? v : null;
                }

                if (t >= 6 && t < 11 && q.prey != null) {
                    Wang.push(p, new Vec3(0.0, 0.92, 0.0));
                    Wang.hold(q.prey, p.position().add(w.scale(1.1)).add(0.0, 0.9, 0.0));
                    c.safeUntil = Math.max(c.safeUntil, p.tickCount + 70);
                    if (t == 7) {
                        snd(p, "wang_gust", 1.0F, 1.0F);
                    }
                }

                if (n == 1 && q.prey != null) {
                    c.lastImpact = -1;
                    art(c, p, q.prey, Wang.mid(q.prey), new Vec3(0.0, -1.0, 0.0), 0);
                    if (land(c, p, q.prey, 9.0F, 3)) {
                        Wang.fling(c, p, q.prey, w.scale(0.25).add(0.0, -1.0, 0.0), 3.0, 14, 11.0F, 3.4);
                    }

                    Wang.push(p, new Vec3(0.0, 0.2, 0.0));
                }
                break;
            case ULTIMATE:
                if (t == 5) {
                    q.prey = Wang.prey(c, p, 12.0);
                    if (q.prey != null && p.distanceToSqr(q.prey) > 8.0) {
                        Wang.blink(p, q.prey.position().subtract(Wang.to(p, q.prey).scale(1.6 + (double)q.prey.getBbWidth() * 0.5)), q.prey);
                    }
                }

                c.safeUntil = Math.max(c.safeUntil, p.tickCount + 80);
                if (t == 6) {
                    q.from = p.position();
                    art(c, p, null, p.position(), w, 0);
                    snd(p, "wang_gust", 1.4F, 0.8F);
                    if (q.prey != null && !land(c, p, q.prey, 6.0F, 3) && Combat.defending(q.prey, p)) {
                        q.prey = null;
                    }
                }

                if (t >= 6 && t < 13) {
                    Wang.push(p, new Vec3(0.0, 1.15, 0.0));
                    if (q.prey != null) {
                        Wang.hold(q.prey, p.position().add(w.scale(1.5)).add(0.0, 1.2, 0.0));
                    }
                }

                if (t >= 13 && t < 30) {
                    Wang.hover(p, 0.045);
                    if (q.prey != null && q.prey.isAlive()) {
                        Wang.hold(q.prey, p.position().add(w.scale(1.7)).add(0.0, 0.1, 0.0));
                    }
                }

                if (n >= 0 && n < 4) {
                    on(c, p, 5.4, 2.8, -0.4, 5.0F, 2, vx -> {
                    });
                }

                if (t == 30 || t == 31) {
                    Wang.push(p, w.scale(0.2).add(0.0, 0.12, 0.0));
                }

                if (n == 4) {
                    art(c, p, q.prey, p.position().add(w), new Vec3(0.0, -1.0, 0.0), 1);
                    snd(p, "wang_sky", 1.2F, 1.0F);
                    c.lastImpact = -1;

                    for (LivingEntity v : Wang.round(c, p, p.position().add(w), 5.0)) {
                        if (land(c, p, v, 17.0F, 3)) {
                            Wang.fling(c, p, v, w.scale(0.16).add(0.0, -1.0, 0.0), 3.8, 20, 16.0F, 5.4);
                        }
                    }

                    Wang.push(p, new Vec3(0.0, -1.6, 0.0));
                }
            case PARRY:
            default:
                break;
            case FLURRY:
                if (n >= 0 && n < 7) {
                    on(c, p, 5.2, 2.8, -0.2, 3.0F, 1, vx -> Wang.shove(vx, new Vec3(0.0, n == 5 ? 0.42 : 0.05, 0.0)));
                    if (n == 5) {
                        Wang.push(p, new Vec3(0.0, 0.36, 0.0));
                    }
                }

                if (n == 7) {
                    art(c, p, null, p.position().add(w.scale(1.3)).add(0.0, 1.2, 0.0), w, 0);
                    off(c, p, 5.6, 2.8, -0.2, 11.0F, w.add(0.0, p.onGround() ? 0.16 : -0.3, 0.0), 2.2, 12, 7.0F, 2.2);
                }
                break;
            case CROSS:
                if (t == 5) {
                    after(c, p, 9.0, 1.4);
                }

                if (n == 0) {
                    on(c, p, 5.2, 2.6, -0.1, 9.0F, 2, 0.12, 0.98);
                }

                if (t == 8) {
                    Wang.push(p, w.scale(0.1).add(0.0, 0.9, 0.0));
                    c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60);
                }

                if (t == 11 && q.prey != null && p.distanceToSqr(q.prey) < 60.0) {
                    Wang.push(p, q.prey.position().add(0.0, 0.5, 0.0).subtract(p.position()).scale(0.4));
                }

                if (n == 1) {
                    art(c, p, null, p.position().add(w).add(0.0, 0.8, 0.0), w.add(0.0, -0.8, 0.0), 0);
                    off(c, p, 5.6, 2.8, -0.4, 14.0F, w.scale(0.5).add(0.0, -1.0, 0.0), 2.6, 12, 8.0F, 2.6);
                }
                break;
            case BURST:
                if (t == 3) {
                    art(c, p, null, p.position(), w, 0);
                    snd(p, "wang_gust", 1.3F, 0.75F);
                }

                if (t >= 4 && t < 18) {
                    storm(c, p, 7.6, 0.5);
                    if (t < 12) {
                        Wang.push(p, new Vec3(p.getDeltaMovement().x * 0.5, 0.16, p.getDeltaMovement().z * 0.5));
                    }
                }

                if (n >= 0) {
                    all(c, p, p.position(), 6.6, n == 4 ? 9.0F : 3.6F, 2, vx -> {
                        if (n == 4) {
                            move(c, p, vx, Wang.to(p, vx).scale(1.3).add(0.0, 0.8, 0.0));
                        }
                    });
                }

                if (n == 4) {
                    art(c, p, null, p.position(), w, 1);
                    snd(p, "wang_gust", 1.2F, 1.0F);
                }
                break;
            case SMASH:
                if (t == 3) {
                    leap(c, p, q, t, 1.0, -2.2);
                } else {
                    leap(c, p, q, t, 1.0, -2.2);
                }

                if (n == 0) {
                    art(c, p, null, p.position().add(w.scale(1.2)), w, 0);
                    quake(c, p, w, 1.2, 3.8, 23.0F, 5.0, 0.7);
                    snd(p, "wang_sky", 0.7F, 1.2F);
                }
                break;
            case SIGNATURE:
                if (t == 4) {
                    Wang.push(p, new Vec3(0.0, 0.95, 0.0));
                    c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60);
                    art(c, p, null, p.position(), w, 0);
                    all(c, p, p.position(), 5.4, 6.0F, 2, vx -> move(c, p, vx, new Vec3(0.0, 0.8, 0.0)));
                }

                if (t > 6 && t < 11) {
                    Wang.hover(p, 0.03);
                }

                if (n == 0) {
                    snd(p, "wang_gust", 1.6F, 0.7F);
                    Vec3 d = Wang.aim(c, p, 20.0);
                    art(c, p, null, p.position().add(0.0, 1.2, 0.0), d, 1);
                    Wang.reflect(c, p, 7.0);
                    c.lastImpact = -1;

                    for (LivingEntity vx : Wang.round(c, p, p.position().add(d.scale(6.0)), 8.0)) {
                        if (Wang.mid(vx).subtract(p.position()).normalize().dot(d) > 0.25 && land(c, p, vx, 15.0F, 3)) {
                            Wang.fling(c, p, vx, d.add(0.0, 0.06, 0.0), 2.2, 11, 8.0F, 2.4);
                        }
                    }
                }
        }
    }

    private static void gate(Combat c, ServerPlayer p, LivingEntity v, float dmg, int turn, int weight, Consumer<LivingEntity> then) {
        if (v != null && v.isAlive()) {
            Vec3 d = Vec3.directionFromRotation(0.0F, p.getYRot() + (float)turn);
            Vec3 at = Wang.mid(v).subtract(d.scale(1.5 + (double)v.getBbWidth() * 0.5));
            Wang.fx(p, v.getId(), at, d, 216, weight);
            snd(v, "wang_portal", 0.6F, 1.25F);
            c.lastImpact = -1;
            if (land(c, p, v, dmg, weight)) {
                then.accept(v);
            }
        }
    }

    static void fission(Combat c, ServerPlayer p, Vec3 at, double r, float dmg, double crater, int stages) {
        Wang.fx(p, -1, at, Wang.way(p), 219, (int)(r * 10.0) | stages << 8);
        Wang.snd(p.level(), at, "sky", stages > 0 ? 1.3F : 0.6F, stages > 0 ? 0.9F : 1.4F);
        c.lastImpact = -1;

        for (LivingEntity v : Wang.round(c, p, at, r)) {
            if (land(c, p, v, dmg, 3)) {
                move(c, p, v, Wang.flat(v.position().subtract(at)).normalize().scale(0.8).add(0.0, 0.5, 0.0));
            }
        }

        if (crater > 0.0) {
            Destruction.carve(p, p.serverLevel(), Wang.floor(p.serverLevel(), at, 3.0), crater, crater * 0.42, new Vec3(0.0, -1.0, 0.0), true);
        }

        if (stages > 0) {
            Vec3 w = Wang.way(p);

            for (int i = 0; i < 3; i++) {
                Vec3 o = at.add(w.yRot((float)(i - 1) * 1.15F).scale(r * 0.95)).add(0.0, i == 1 ? 0.8 : -0.2, 0.0);
                Wang.later(c, p, 4 + i * 2, () -> fission(c, p, o, r * 0.55, dmg * 0.4F, 0.0, stages - 1));
            }
        }
    }

    private static void ray(Combat c, ServerPlayer p, GarouArt.Mind q, int t, float dmg, double wide) {
        Vec3 a = p.position().add(0.0, 1.35, 0.0).add(q.aim.scale(1.1));
        q.aim = q.aim.lerp(p.getLookAngle(), 0.16).normalize();
        double far = 44.0;
        Vec3 b = a.add(q.aim.scale(far));
        if (t % 2 == 0) {
            BlockHitResult h = p.level().clip(new ClipContext(a, b, Block.COLLIDER, Fluid.NONE, p));
            boolean wall = h.getType() == Type.BLOCK;
            int gone = 0;
            if (wall && Destruction.permitted(p, p.serverLevel())) {
                gone = Destruction.carve(p, p.serverLevel(), h.getLocation().add(q.aim.scale(0.8)), 2.4, 2.0, q.aim, true);
            }

            if (wall) {
                b = h.getLocation();
            }

            c.lastImpact = -1;

            for (LivingEntity v : Wang.along(c, p, a, b, wide)) {
                if (land(c, p, v, dmg, 2)) {
                    Wang.shove(v, q.aim.scale(0.75).add(0.0, 0.12, 0.0));
                }
            }

            Wang.fx(p, -1, a, b.subtract(a), 218, t);
        }
    }

    private static void cosmos(Combat c, ServerPlayer p, GarouArt.Mind q, Denji.Move m, int t, int n) {
        Vec3 w = Wang.way(p);
        Vec3 s = Wang.right(w);
        Vec3 hand = p.position().add(w.scale(1.1)).add(0.0, 1.45, 0.0);
        ServerLevel l = p.serverLevel();
        switch (m) {
            case SLASH1:
                if (n >= 0) {
                    on(c, p, 5.4, 2.2, 0.0, 8.0F, 2, 0.1 + 0.5 * (double)n, 0.08);
                }
                break;
            case SLASH2:
                if (n == 0) {
                    on(c, p, 5.2, 2.6, -0.1, 7.0F, 1, vx -> Wang.shove(vx, s.scale(-0.34)));
                }

                if (n == 1) {
                    on(c, p, 5.4, 2.0, 0.0, 10.0F, 2, 0.85, 0.16);
                }
                break;
            case DASH:
                if (t == 3) {
                    LivingEntity v = Wang.prey(c, p, 24.0);
                    if (v != null) {
                        Wang.blink(p, v.position().subtract(Wang.to(p, v).scale(1.9 + (double)v.getBbWidth() * 0.5)), v);
                    } else {
                        Wang.blink(p, p.position().add(p.getLookAngle().scale(12.0)), null);
                    }
                }
                break;
            case LUNGE:
                if (t == 3) {
                    q.prey = Wang.prey(c, p, 20.0);
                    if (q.prey != null) {
                        Wang.behind(p, q.prey, 1.7);
                    } else {
                        Wang.push(p, w.scale(1.6));
                    }
                }

                if (n == 0) {
                    art(c, p, null, hand, w, 0);
                    on(c, p, 5.6, 2.2, -0.1, 16.0F, 3, 1.1, 0.24);
                }
                break;
            case SLASH3:
                if (n == 0) {
                    on(c, p, 5.4, 2.2, 0.0, 10.0F, 2, vx -> Wang.shove(vx, w.scale(-0.12)));
                }

                if (n == 1) {
                    all(c, p, p.position(), 5.0, 10.0F, 3, vx -> move(c, p, vx, Wang.to(p, vx).scale(0.9).add(0.0, 0.4, 0.0)));
                }
                break;
            case SLASH5:
                if (n == 0) {
                    art(c, p, null, hand, w, 0);
                    snd(p, "wang_heavy", 1.0F, 0.8F);
                    off(c, p, 6.0, 2.4, 0.0, 19.0F, w.add(0.0, 0.1, 0.0), 3.0, 15, 10.0F, 3.0);
                }
                break;
            case COUNTER:
                if (t == 2 && q.prey != null) {
                    Wang.root(p, q.prey, 8);
                }

                if (n == 0) {
                    art(c, p, null, hand, w, 0);
                    snd(p, "wang_cutspace", 0.9F, 1.0F);
                    off(c, p, 6.0, 2.4, -0.1, 23.0F, w.add(0.0, 0.12, 0.0), 2.8, 14, 10.0F, 3.0);
                }
                break;
            case WAVE:
                if (n == 0) {
                    snd(p, "wang_charge", 0.5F, 1.4F);
                    Vec3 d = Wang.aim(c, p, 24.0);
                    LivingEntity v = Wang.prey(c, p, 13.0);
                    Vec3 at = v != null ? Wang.mid(v) : p.getEyePosition().add(d.scale(6.0));
                    fission(c, p, at, 3.4, 14.0F, 2.4, 1);
                }
                break;
            case SLASH4:
                if (n == 0) {
                    on(c, p, 5.2, 2.2, 0.0, 7.0F, 1, 0.02, 0.1);
                }

                if (n == 1) {
                    art(c, p, null, hand, w, 0);
                    on(c, p, 5.4, 2.4, -0.1, 10.0F, 3, 0.1, 1.12);
                }
                break;
            case GRIP:
                if (n == 0) {
                    LivingEntity v = Wang.prey(c, p, 17.0);
                    q.prey = v != null && land(c, p, v, 5.0F, 3) ? v : null;
                    if (v != null) {
                        art(c, p, v, Wang.mid(v), w, 0);
                        snd(v, "wang_gravity", 0.8F, 1.2F);
                    }
                }

                if (t > 6 && t < 11 && q.prey != null) {
                    LivingEntity v = q.prey;
                    Wang.hold(v, v.position().lerp(p.position().add(w.scale(4.0)).add(0.0, 2.6, 0.0), 0.35));
                }

                if (n == 1 && q.prey != null) {
                    c.lastImpact = -1;
                    art(c, p, q.prey, Wang.mid(q.prey), new Vec3(0.0, -1.0, 0.0), 1);
                    if (land(c, p, q.prey, 13.0F, 3)) {
                        Wang.fling(c, p, q.prey, w.scale(0.15).add(0.0, -1.0, 0.0), 3.2, 12, 10.0F, 3.6);
                    }
                }
                break;
            case ULTIMATE:
                c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60);
                if (t == 3) {
                    snd(p, "wang_charge", 1.2F, 0.7F);
                    art(c, p, null, hand, w, 0);
                }

                if (t == 21) {
                    q.aim = p.getLookAngle();
                    LivingEntity v = Wang.prey(c, p, 40.0);
                    if (v != null) {
                        q.aim = Wang.mid(v).subtract(p.position().add(0.0, 1.35, 0.0)).normalize();
                    }

                    snd(p, "wang_detonate", 1.4F, 0.7F);
                    snd(p, "wang_sky", 1.4F, 0.8F);
                    art(c, p, null, hand, q.aim, 1);
                }

                if (t >= 22 && t <= 34) {
                    ray(c, p, q, t, 5.4F, 1.9);
                    if (t % 4 == 0) {
                        snd(p, "wang_cutspace", 0.7F, 0.6F);
                    }
                }
            case PARRY:
            default:
                break;
            case FLURRY:
                if (t == 1) {
                    q.prey = Wang.prey(c, p, 16.0);
                }

                if (n >= 0 && n < 5) {
                    if (q.prey != null) {
                        gate(c, p, q.prey, 4.4F, new int[]{70, -80, 160, 20, -140}[n], 1, vx -> Wang.root(p, vx, 5));
                    } else {
                        on(c, p, 5.4, 2.4, 0.0, 4.0F, 1, 0.05, 0.04);
                    }
                }

                if (n == 5) {
                    if (q.prey != null && p.distanceToSqr(q.prey) > 30.0) {
                        gate(c, p, q.prey, 11.0F, 0, 3, vx -> Wang.fling(c, p, vx, w.add(0.0, 0.2, 0.0), 2.2, 11, 7.0F, 2.2));
                    } else {
                        art(c, p, null, hand, w, 0);
                        off(c, p, 6.0, 2.4, -0.1, 11.0F, w.add(0.0, 0.14, 0.0), 2.3, 12, 8.0F, 2.4);
                    }
                }
                break;
            case CROSS:
                if (t == 2) {
                    q.prey = Wang.prey(c, p, 18.0);
                    q.aim = q.prey == null ? p.position().add(w.scale(7.0)).add(0.0, 1.0, 0.0) : Wang.mid(q.prey);
                    Wang.fx(p, q.prey == null ? -1 : q.prey.getId(), q.aim, w, 220, 11);
                    snd(p, "wang_dao", 0.8F, 1.2F);
                }

                if (t > 3 && t < 13) {
                    for (LivingEntity v : Wang.round(c, p, q.aim, 6.0)) {
                        Wang.shove(v, q.aim.subtract(Wang.mid(v)).scale(0.12).add(0.0, 0.05, 0.0));
                    }
                }

                if (n == 0) {
                    all(c, p, q.aim.subtract(0.0, 1.0, 0.0), 4.0, 6.0F, 2, vx -> {
                    });
                }

                if (n == 1) {
                    fission(c, p, q.aim, 4.0, 15.0F, 2.8, 0);
                }
                break;
            case BURST:
                if (t == 5) {
                    q.aim = p.position();
                    Vec3 at = q.aim;
                    art(c, p, null, at, w, 0);
                    snd(p, "wang_gravity", 1.0F, 0.85F);
                }

                if (t >= 6 && t < 18) {
                    for (LivingEntity v : Wang.round(c, p, q.aim, 10.0)) {
                        double high = v.getY() - q.aim.y;
                        Wang.shove(v, new Vec3(0.0, high < 3.4 ? 0.26 : 0.08, 0.0));
                        v.fallDistance = 0.0F;
                        Combat.slow(p, v, 8, 3);
                        if (v instanceof Rival r) {
                            r.stagger(4);
                        }
                    }
                }

                if (t >= 6 && t < 18) {
                    for (Projectile x : l.getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(9.0), xx -> xx.getOwner() != p)) {
                        x.setDeltaMovement(x.getDeltaMovement().scale(0.2));
                        x.hurtMarked = true;
                    }
                }

                if (n == 0) {
                    art(c, p, null, q.aim, w, 1);
                    snd(p, "wang_gravity", 1.2F, 0.6F);
                    c.lastImpact = -1;

                    for (LivingEntity vx : Wang.round(c, p, q.aim, 10.0)) {
                        if (land(c, p, vx, 12.0F, 3)) {
                            Wang.fling(c, p, vx, new Vec3(0.0, -1.0, 0.0), 2.6, 7, 9.0F, 2.2);
                        }
                    }
                }
                break;
            case SMASH:
                if (t == 4) {
                    q.aim = Wang.floor(l, Wang.spot(c, p, 19.0), 10.0);
                    Wang.fx(p, -1, q.aim, w, 220, 265);
                    snd(p, "wang_charge", 0.8F, 0.8F);
                }

                if (n == 0) {
                    snd(p, "wang_sky", 1.4F, 0.8F);
                    art(c, p, null, q.aim, w, 0);
                    all(
                        c,
                        p,
                        q.aim,
                        5.4,
                        26.0F,
                        3,
                        vx -> move(c, p, vx, Wang.flat(vx.position().subtract(q.aim)).normalize().scale(0.5).add(0.0, 0.8, 0.0))
                    );
                    Wang.ground(c, p, q.aim, 4.6, null, 0.0F);
                }
                break;
            case SIGNATURE:
                if (t == 3) {
                    q.prey = Wang.prey(c, p, 26.0);
                }

                if (t == 5) {
                    Wang.fx(p, q.prey == null ? -1 : q.prey.getId(), hand.add(w.scale(0.3)), w, 216, 0);
                    snd(p, "wang_portal", 1.0F, 0.9F);
                }

                if (n == 0) {
                    gate(c, p, q.prey, 14.0F, 180, 3, vx -> Wang.shove(vx, w.scale(-0.3).add(0.0, 0.62, 0.0)));
                }

                if (n == 1) {
                    gate(c, p, q.prey, 13.0F, 0, 3, vx -> Wang.fling(c, p, vx, w.add(0.0, -0.4, 0.0), 2.6, 12, 9.0F, 2.8));
                }
        }
    }

    private static void finish(Combat c, ServerPlayer p, GarouArt.Mind q, int t) {
        int f = c.form - 90;
        int end = BEATS[f][BEATS[f].length - 1];
        LivingEntity v = Wang.mark(c, p);
        if (v == null && t < end) {
            Wang.over(c, p);
        } else {
            c.safeUntil = Math.max(c.safeUntil, p.tickCount + 60);
            p.fallDistance = 0.0F;
            if (t == 1) {
                snd(p, "wang_charge", 0.7F, 1.2F);
            }

            if (v != null && t <= end + 14) {
                Vec3 w = Wang.to(p, v);
                Vec3 h = Wang.way(p);
                ServerLevel l = p.serverLevel();
                int n = which(t, BEATS[f]);
                if (n >= 0) {
                    c.lastImpact = -1;
                }

                if (which(t + 2, BEATS[f]) >= 0 && f != 7) {
                    whoosh(p, c.form, Denji.Move.EXECUTION, which(t + 2, BEATS[f]));
                }

                if (t == 2 && f != 7 && p.distanceTo(v) > 3.0F) {
                    Wang.blink(p, v.position().subtract(w.scale(1.7 + (double)v.getBbWidth() * 0.5)), v);
                }

                Vec3 fore = p.position().add(h.scale(1.55 + (double)v.getBbWidth() * 0.4));
                if (n >= 0) {
                    art(c, p, v, Wang.mid(v), h, n);
                }

                switch (f) {
                    case 0:
                        if (t < 20) {
                            if (t > 2) {
                                Wang.hold(v, fore);
                            }

                            after(c, p, 5.0, 0.6);
                        }

                        if (n == 0) {
                            Wang.chip(c, p, v, 4.0F);
                            snd(v, "wang_palm", 0.8F, 1.3F);
                        }

                        if (n == 1) {
                            if (Wang.slipped(c, p, v)) {
                                return;
                            }

                            Wang.chip(c, p, v, 6.0F);
                        }

                        if (n == 2) {
                            Wang.chip(c, p, v, 7.0F);
                            snd(v, "wang_heavy", 0.8F, 1.3F);
                            Wang.fling(c, p, v, new Vec3(0.0, 1.0, 0.0), 1.35, 9, 0.0F, 0.0);
                        }

                        if (t == 27) {
                            Wang.FLUNG.remove(v.getUUID());
                            Wang.blink(p, v.position().subtract(w.scale(1.6)).subtract(0.0, 0.2, 0.0), v);
                        }

                        if (t >= 27 && t < 52) {
                            Wang.hover(p, 0.16);
                            Wang.hold(v, fore.add(0.0, 0.2, 0.0));
                        }

                        if (n >= 3 && n <= 7) {
                            Wang.chip(c, p, v, 3.4F);
                            snd(v, n % 2 == 0 ? "wang_hit" : "wang_hit2", 0.9F, 1.0F + (float)n * 0.05F);
                        }

                        if (t >= 52 && t < 68) {
                            Wang.hover(p, t < 60 ? 0.42 : 0.05);
                            Wang.hold(v, p.position().add(h.scale(1.0)).subtract(0.0, 1.7, 0.0));
                        }

                        if (t == 64 && Wang.slipped(c, p, v)) {
                            return;
                        }

                        if (t == 69) {
                            Wang.fling(c, p, v, new Vec3(0.0, -1.0, 0.0), 3.0, 9, 0.0F, 0.0);
                        }

                        if (t >= 69 && t < 72) {
                            Vec3 to = v.position().subtract(h.scale(1.0)).subtract(p.position());
                            Wang.push(p, new Vec3(to.x * 0.5, Math.max(-3.0, to.y * 0.6 - 0.4), to.z * 0.5));
                        }

                        if (n == 8) {
                            Wang.FLUNG.remove(v.getUUID());
                            Vec3 at = Wang.floor(l, v.position(), 12.0);
                            Wang.blink(p, at.subtract(h), v);
                            snd(v, "wang_sky", 1.6F, 1.0F);
                            snd(v, "wang_palm", 1.4F, 0.6F);
                            Wang.hit(c, p, v, 30.0F);
                            Wang.ground(c, p, at, 5.6, v, 12.0F);
                        }
                        break;
                    case 1:
                        if (n >= 0 && n < 6) {
                            if (n > 1) {
                                Wang.blink(p, v.position().add(w.yRot(n % 2 == 0 ? 2.0F : -2.0F).scale(1.7 + (double)v.getBbWidth() * 0.4)), v);
                            }

                            Wang.root(p, v, 9);
                            Wang.chip(c, p, v, 3.6F);
                            snd(v, "sung_cut", 0.9F, 0.9F + 0.06F * (float)n);
                        }

                        if (n == 4 && Wang.slipped(c, p, v)) {
                            return;
                        }

                        if (t >= 38 && t < 57) {
                            Wang.push(p, h.scale(1.05).add(0.0, Math.min(0.0, p.getDeltaMovement().y), 0.0));
                            Wang.hold(v, p.position().add(h.scale(2.4)).subtract(0.0, 0.25, 0.0));
                            if (t % 3 == 0) {
                                Destruction.carve(p, l, Wang.floor(l, v.position(), 3.0), 1.4, 1.0, h, true);
                                snd(v, "wang_fissure", 0.8F, 1.2F);
                            }
                        }

                        if (n >= 6 && n < 10) {
                            Wang.chip(c, p, v, 3.0F);
                        }

                        if (n == 10) {
                            Wang.chip(c, p, v, 5.0F);
                            Wang.fling(c, p, v, new Vec3(h.x * 0.2, 1.0, h.z * 0.2), 1.5, 9, 0.0F, 0.0);
                            snd(v, "wang_heavy", 1.0F, 1.2F);
                        }

                        if (t == 64) {
                            Wang.FLUNG.remove(v.getUUID());
                            Wang.blink(p, v.position().subtract(w.scale(1.1)).add(0.0, 1.4, 0.0), v);
                            snd(p, "wang_roar", 1.0F, 1.3F);
                            if (Wang.slipped(c, p, v)) {
                                return;
                            }
                        }

                        if (t >= 64 && t < 69) {
                            Wang.hover(p, 0.05);
                            Wang.hold(v, p.position().add(h.scale(1.1)).subtract(0.0, 1.3, 0.0));
                        }

                        if (t == 69) {
                            Wang.push(p, new Vec3(0.0, -2.4, 0.0));
                            Wang.fling(c, p, v, new Vec3(0.0, -1.0, 0.0), 3.0, 8, 0.0F, 0.0);
                        }

                        if (n == 11) {
                            Wang.FLUNG.remove(v.getUUID());
                            Vec3 at = Wang.floor(l, v.position(), 12.0);
                            Wang.blink(p, at.subtract(h.scale(1.1)), v);
                            snd(v, "wang_sky", 1.4F, 1.1F);
                            snd(v, "wang_bones", 1.4F, 0.8F);
                            Wang.hit(c, p, v, 31.0F);
                            Wang.ground(c, p, at, 5.0, v, 12.0F);
                        }
                        break;
                    case 2:
                        if (t < 8 && t > 2) {
                            after(c, p, 9.0, 1.3);
                        }

                        if (n == 0) {
                            Wang.chip(c, p, v, 5.0F);
                            Wang.ground(c, p, Wang.floor(l, v.position(), 3.0), 1.8, v, 0.0F);
                            snd(v, "wang_stomp", 1.0F, 1.0F);
                        }

                        if (t >= 8 && t < 22) {
                            Wang.root(p, v, 3);
                            Wang.hold(v, fore.subtract(h.scale(0.4)).subtract(0.0, 0.2, 0.0));
                        }

                        if (n >= 1 && n <= 3) {
                            Wang.chip(c, p, v, 4.0F);
                            snd(v, "sung_cut", 1.0F, 0.8F + 0.08F * (float)n);
                            if (n == 3 && Wang.slipped(c, p, v)) {
                                return;
                            }
                        }

                        if (t == 24) {
                            snd(p, "wang_gust", 1.5F, 0.7F);
                            art(c, p, null, p.position(), h, 100);
                        }

                        if (t >= 24 && t < 47) {
                            storm(c, p, 8.0, 0.3);
                            Wang.push(p, new Vec3(0.0, t < 34 ? 0.17 : 0.03, 0.0));
                            double a = (double)t * 0.75;
                            Wang.hold(v, p.position().add(Math.cos(a) * 1.8, 0.4, Math.sin(a) * 1.8));
                        }

                        if (n >= 4 && n <= 10) {
                            Wang.chip(c, p, v, 2.6F);
                            snd(v, "sung_cut", 0.8F, 0.9F + 0.05F * (float)n);

                            for (LivingEntity o : Wang.round(c, p, p.position(), 5.6)) {
                                if (o != v) {
                                    Wang.hit(c, p, o, 3.0F);
                                }
                            }
                        }

                        if (t == 48) {
                            Wang.fling(c, p, v, new Vec3(0.0, -1.0, 0.0), 2.6, 7, 0.0F, 0.0);
                            Wang.push(p, new Vec3(0.0, -1.8, 0.0));
                        }

                        if (n == 11) {
                            Wang.FLUNG.remove(v.getUUID());
                            Vec3 at = Wang.floor(l, v.position(), 8.0);
                            Wang.blink(p, at.subtract(h.scale(1.2)), v);
                            Wang.chip(c, p, v, 6.0F);
                            Wang.ground(c, p, at, 3.2, v, 6.0F);
                        }

                        if (t > 52 && t < 62) {
                            Wang.root(p, v, 4);
                        }

                        if (n == 12) {
                            Wang.chip(c, p, v, 6.0F);
                            snd(v, "wang_bones", 1.4F, 0.9F);
                        }

                        if (t == 62) {
                            Wang.push(p, new Vec3(0.0, 0.5, 0.0));
                            Wang.shove(v, new Vec3(0.0, 0.55, 0.0));
                            if (Wang.slipped(c, p, v)) {
                                return;
                            }
                        }

                        if (n == 13) {
                            snd(v, "sung_cut", 1.5F, 0.6F);
                            snd(v, "wang_sky", 1.3F, 1.1F);
                            Wang.hit(c, p, v, 30.0F);
                            Wang.fling(c, p, v, h.add(0.0, 0.16, 0.0), 2.6, 14, 0.0F, 4.0);
                        }
                        break;
                    case 3:
                        if (t == 4) {
                            art(c, p, null, p.position().add(h.scale(3.0)).add(0.0, 1.2, 0.0), h, 100);
                            snd(p, "wang_hole", 1.2F, 0.9F);
                        }

                        if (t >= 4 && t < 27) {
                            double a = (double)t * 0.55;
                            double r = Math.max(1.7, 6.0 - (double)t * 0.17);
                            Wang.hold(v, p.position().add(Math.cos(a) * r, 1.1, Math.sin(a) * r));

                            for (LivingEntity ox : Wang.round(c, p, p.position(), 10.0)) {
                                if (ox != v) {
                                    Wang.shove(ox, Wang.to(p, ox).scale(-0.3).add(Wang.right(Wang.to(p, ox)).scale(0.3)));
                                }
                            }
                        }

                        if (t >= 27 && t < 48) {
                            Wang.root(p, v, 4);
                            if (n > 0) {
                                Wang.blink(p, v.position().add(w.yRot(2.2F).scale(1.8)), v);
                            }
                        }

                        if (n >= 0 && n < 5) {
                            Wang.chip(c, p, v, 4.5F);
                            snd(v, "wang_hit2", 1.0F, 0.9F + 0.06F * (float)n);
                            if (n == 3 && Wang.slipped(c, p, v)) {
                                return;
                            }
                        }

                        if (t == 49 && p.distanceTo(v) < 5.0F) {
                            Wang.shove(v, h.scale(0.7).add(0.0, 0.2, 0.0));
                        }

                        if (t >= 52 && t < 70) {
                            Wang.root(p, v, 4);
                            Wang.hold(v, p.position().add(h.scale(4.4)).add(0.0, 0.5, 0.0));
                        }

                        if (t == 54) {
                            snd(p, "wang_charge", 1.4F, 0.9F);
                        }

                        if (t == 64 && Wang.slipped(c, p, v)) {
                            return;
                        }

                        if (n == 5) {
                            q.aim = h;
                            snd(p, "wang_roar", 1.8F, 0.75F);
                            snd(p, "wang_sky", 1.5F, 0.9F);
                            Wang.hit(c, p, v, 31.0F);
                        }

                        if (t >= 70 && t < 82) {
                            Wang.push(p, q.aim.scale(1.4).add(0.0, 0.02, 0.0));
                            Wang.hold(v, p.position().add(q.aim.scale(3.0)).add(0.0, 0.4, 0.0));
                            Destruction.carve(p, l, p.position().add(q.aim.scale(2.4)).add(0.0, 0.8, 0.0), 2.0, 1.6, q.aim, false);

                            for (LivingEntity oxx : Wang.round(c, p, p.position(), 3.4)) {
                                if (oxx != v && q.seen.add(oxx.getId()) && Wang.hit(c, p, oxx, 12.0F)) {
                                    Wang.shove(oxx, Wang.to(p, oxx).add(0.0, 0.5, 0.0));
                                }
                            }
                        }

                        if (t == 82) {
                            Wang.fling(c, p, v, q.aim.add(0.0, 0.2, 0.0), 2.4, 12, 6.0F, 3.6);
                        }
                        break;
                    case 4:
                        if (n == 0) {
                            Wang.chip(c, p, v, 2.0F);
                            snd(p, "wang_stop", 0.8F, 1.3F);
                        }

                        if (t > 2 && t < 48) {
                            Wang.root(p, v, 4);
                            Wang.hold(v, fore.add(0.0, Math.min(0.5, (double)t * 0.02), 0.0));
                        }

                        if (n >= 1 && n <= 11) {
                            Wang.chip(c, p, v, 1.9F);
                            if (n % 3 == 0) {
                                Wang.blink(p, v.position().add(w.yRot(n % 2 == 0 ? 1.5F : 2.6F).scale(1.7)), v);
                            }

                            snd(v, n % 2 == 0 ? "lf_punch" : "wang_hit2", 0.8F, 1.1F + 0.03F * (float)n);
                            if (n == 7 && Wang.slipped(c, p, v)) {
                                return;
                            }
                        }

                        if (t >= 48 && t < 72) {
                            Wang.root(p, v, 4);
                            Wang.hold(v, p.position().add(h.scale(1.7)));
                        }

                        if (t == 50) {
                            snd(p, "wang_halt", 0.8F, 1.2F);
                        }

                        if (n == 12) {
                            if (Wang.slipped(c, p, v)) {
                                return;
                            }

                            Wang.chip(c, p, v, 4.0F);
                            snd(v, "wang_palm", 1.0F, 0.8F);
                        }

                        if (n == 13) {
                            snd(v, "wang_thunder", 1.5F, 0.8F);
                            snd(v, "wang_sky", 1.6F, 1.0F);
                            Wang.hit(c, p, v, 33.0F);
                            Wang.fling(c, p, v, h.add(0.0, 0.1, 0.0), 3.7, 22, 0.0F, 6.0);

                            for (int i = 1; i < 9; i++) {
                                Destruction.carve(p, l, Wang.floor(l, p.position().add(h.scale((double)(i * 2))), 3.0), 1.5, 1.4, h, true);
                            }
                        }
                        break;
                    case 5:
                        if (t == 8) {
                            snd(p, "wang_roar", 1.6F, 0.6F);
                            Combat.slow(p, v, 20, 5);
                        }

                        if (t < 24) {
                            Wang.root(p, v, 4);
                        }

                        if (n == 0) {
                            Vec3 at = Wang.floor(l, p.position(), 3.0);
                            snd(p, "wang_stomp", 1.5F, 0.7F);
                            Wang.chip(c, p, v, 5.0F);
                            Wang.ground(c, p, at, 2.4, v, 0.0F);
                            Wang.shove(v, new Vec3(0.0, 0.6, 0.0).subtract(w.scale(0.1)));
                        }

                        if (t > 18 && t < 24) {
                            after(c, p, 6.0, 0.9);
                        }

                        if (n == 1) {
                            if (Wang.slipped(c, p, v)) {
                                return;
                            }

                            Wang.chip(c, p, v, 8.0F);
                            snd(v, "wang_heavy", 1.3F, 0.8F);
                            Wang.fling(c, p, v, w.add(0.0, 0.16, 0.0), 2.0, 6, 0.0F, 0.0);
                            q.aim = w;
                        }

                        if (t == 31) {
                            Wang.FLUNG.remove(v.getUUID());
                            Wang.blink(p, v.position().subtract(q.aim.scale(1.8)), v);
                        }

                        if (t >= 34 && t < 56) {
                            double u = t < 40 ? (double)(t - 34) / 6.0 : (t < 48 ? (double)(t - 40) / 8.0 : (double)(t - 48) / 8.0);
                            int k = t < 40 ? 0 : (t < 48 ? 1 : 2);
                            Vec3 side = h.scale(k % 2 == 0 ? 1.0 : -1.0);
                            double ax = Math.PI * u;
                            Wang.hold(
                                v, p.position().add(side.scale(k == 0 ? 1.9 * u : 2.0 * -Math.cos(ax) * -1.0)).add(0.0, 3.4 * Math.sin(ax), 0.0)
                            );
                        }

                        if (n == 2 || n == 3) {
                            Vec3 at = Wang.floor(l, v.position(), 5.0);
                            Wang.chip(c, p, v, 7.0F);
                            snd(v, "wang_heavy", 1.4F, 0.85F);
                            Wang.ground(c, p, at, 3.0, v, 6.0F);
                            if (n == 3 && Wang.slipped(c, p, v)) {
                                return;
                            }
                        }

                        if (t == 57) {
                            Wang.fling(c, p, v, new Vec3(0.0, 1.0, 0.0), 1.6, 10, 0.0F, 0.0);
                            snd(p, "wang_gust", 1.2F, 0.7F);
                        }

                        if (t == 64) {
                            Wang.push(p, new Vec3(0.0, 1.1, 0.0));
                        }

                        if (t >= 68 && t < 74) {
                            Wang.FLUNG.remove(v.getUUID());
                            Wang.hover(p, 0.03);
                            Wang.hold(v, p.position().add(h.scale(1.2)).subtract(0.0, 0.8, 0.0));
                        }

                        if (t == 71 && Wang.slipped(c, p, v)) {
                            return;
                        }

                        if (t == 74) {
                            Wang.fling(c, p, v, new Vec3(0.0, -1.0, 0.0), 3.8, 9, 0.0F, 0.0);
                            Wang.push(p, new Vec3(0.0, -2.8, 0.0));
                        }

                        if (n == 4) {
                            Wang.FLUNG.remove(v.getUUID());
                            Vec3 at = Wang.floor(l, v.position(), 14.0);
                            Wang.blink(p, at.subtract(h.scale(1.4)), v);
                            snd(v, "wang_sky", 2.0F, 0.7F);
                            Wang.hit(c, p, v, 34.0F);
                            Wang.ground(c, p, at, 8.0, v, 16.0F);

                            for (int i = 0; i < 5; i++) {
                                Wang.fissure(
                                    c, p, at.add(h.yRot((float)i * 1.257F).scale(4.0)), h.yRot((float)i * 1.257F), 9, 1.8, 1.6, 8.0F, 0.7, true
                                );
                            }
                        }
                        break;
                    case 6:
                        if (t < 22) {
                            if (t > 2) {
                                Wang.hold(v, fore);
                            }

                            if (n >= 0) {
                                Wang.chip(c, p, v, 3.2F);
                                snd(v, "wang_hit2", 0.9F, 1.0F + 0.06F * (float)n);
                            }
                        }

                        if (n == 4) {
                            if (Wang.slipped(c, p, v)) {
                                return;
                            }

                            snd(p, "wang_gust", 1.5F, 0.8F);
                            q.from = p.position();
                        }

                        if (t >= 23 && t < 56) {
                            double up = Math.min(1.25, 0.4 + (double)(t - 23) * 0.05);
                            if (p.getY() - q.from.y > 24.0) {
                                up = 0.05;
                            }

                            Wang.push(p, new Vec3(0.0, up, 0.0));
                            Wang.hold(v, p.position().add(h.scale(1.35)).add(0.0, up, 0.0));
                            if (t % 7 == 0) {
                                snd(p, "wang_gust", 1.0F, 0.9F);
                            }
                        }

                        if (t >= 56 && t < 75) {
                            Wang.hover(p, 0.05);
                            Wang.hold(v, p.position().add(h.scale(1.6)).add(0.0, 0.1, 0.0));
                        }

                        if (n >= 5 && n <= 8) {
                            Wang.chip(c, p, v, 3.6F);
                            snd(v, "wang_hit", 1.0F, 1.0F + 0.05F * (float)n);
                            if (n == 7 && Wang.slipped(c, p, v)) {
                                return;
                            }
                        }

                        if (n == 9) {
                            Wang.chip(c, p, v, 2.0F);
                        }

                        if (t >= 75 && t < 88) {
                            double left = p.getY() - Wang.floor(l, p.position(), 60.0).y;
                            Wang.push(p, new Vec3(0.0, -Math.min(3.4, Math.max(0.3, left / (double)Math.max(1, 88 - t))), 0.0));
                            Wang.hold(v, p.position().add(h.scale(0.7)).subtract(0.0, 2.4, 0.0));
                        }

                        if (n == 10) {
                            Vec3 at = Wang.floor(l, v.position(), 30.0);
                            Wang.blink(p, at.subtract(h.scale(1.2)), v);
                            snd(v, "wang_sky", 2.0F, 0.85F);
                            Wang.hit(c, p, v, 33.0F);
                            Wang.ground(c, p, at, 7.4, v, 14.0F);
                        }
                        break;
                    default:
                        Vec3 a = p.position().add(0.0, 1.35, 0.0);
                        if (t < 98) {
                            Combat.slow(p, v, 6, 4);
                        }

                        if (t == 4) {
                            snd(p, "wang_halt", 1.0F, 0.7F);
                            art(c, p, null, p.position(), h, 100);
                            if (p.distanceTo(v) > 9.0F) {
                                Wang.blink(p, v.position().subtract(w.scale(5.0)), v);
                            }
                        }

                        if (n == 0) {
                            Wang.chip(c, p, v, 4.0F);
                            snd(v, "wang_flick", 1.0F, 0.7F);
                            Wang.fling(c, p, v, w.add(0.0, 0.1, 0.0), 1.2, 6, 0.0F, 0.0);
                        }

                        if (t == 16) {
                            Wang.FLUNG.remove(v.getUUID());
                            q.from = v.position();
                        }

                        if (t >= 16 && t < 40) {
                            Wang.hold(v, q.from.add(0.0, 1.2 + (double)(t - 16) * 0.05, 0.0));
                        }

                        if (n >= 1 && n <= 4) {
                            int yaw = new int[]{0, 90, 180, -90, 45}[n];
                            Vec3 d = Vec3.directionFromRotation(0.0F, p.getYRot() + (float)yaw);
                            Wang.fx(p, v.getId(), Wang.mid(v).subtract(d.scale(1.7)), d, 216, 3);
                            snd(v, "wang_portal", 1.0F, 1.0F + 0.08F * (float)n);
                            snd(v, "wang_heavy", 0.9F, 1.1F);
                            Wang.chip(c, p, v, 4.5F);
                            q.from = q.from.add(d.scale(0.8));
                            if (n == 3 && Wang.slipped(c, p, v)) {
                                return;
                            }
                        }

                        if (t == 42) {
                            snd(v, "wang_gravity", 1.3F, 0.7F);
                            art(c, p, v, Wang.mid(v), h, 101);
                        }

                        if (t >= 42 && t < 66) {
                            Wang.hold(v, p.position().add(h.scale(5.0)).add(0.0, 2.6 + (t > 50 ? 0.6 : 0.0), 0.0));
                        }

                        if (n == 5) {
                            Wang.chip(c, p, v, 6.0F);
                            snd(v, "wang_bones", 1.3F, 0.8F);
                            snd(v, "wang_gravity", 1.0F, 1.0F);
                        }

                        if (n == 6) {
                            Wang.chip(c, p, v, 2.0F);
                            snd(p, "wang_portal", 1.3F, 0.7F);
                            q.from = p.position().add(h.scale(14.0)).add(0.0, 9.0, 0.0);
                            art(c, p, v, Wang.mid(v), h, 102);
                            if (Wang.movable(v)) {
                                if (v instanceof ServerPlayer x) {
                                    x.connection.teleport(q.from.x, q.from.y, q.from.z, x.getYRot(), x.getXRot());
                                } else {
                                    v.teleportTo(q.from.x, q.from.y, q.from.z);
                                }
                            } else {
                                q.from = v.position();
                            }
                        }

                        if (t > 66 && t < 98) {
                            Wang.hold(v, q.from);
                        }

                        if (t > 66) {
                            Vec3 d = Wang.mid(v).subtract(a).normalize();
                            q.aim = d;
                        }

                        if (t == 76) {
                            snd(p, "wang_charge", 1.6F, 0.6F);
                            art(c, p, null, a.add(h), h, 103);
                        }

                        if (t == 92 && Wang.slipped(c, p, v)) {
                            return;
                        }

                        if (n == 7) {
                            snd(p, "wang_sky", 2.0F, 0.6F);
                            snd(p, "wang_detonate", 1.6F, 0.6F);
                            q.aim = Wang.mid(v).subtract(a).normalize();
                            Wang.hit(c, p, v, 38.0F);
                        }

                        if (t >= 98 && t <= 110) {
                            Vec3 from = a.add(q.aim.scale(1.1));
                            Wang.fx(p, -1, from, q.aim.scale(52.0), 218, t % 2 == 0 ? t : t | 1);
                            if (v.isAlive()) {
                                Wang.shove(v, q.aim.scale(1.8));
                            }

                            if (t % 3 == 0) {
                                for (LivingEntity oxxx : Wang.along(c, p, from, from.add(q.aim.scale(52.0)), 2.4)) {
                                    if (oxxx != v) {
                                        Wang.hit(c, p, oxxx, 9.0F);
                                    }
                                }
                            }
                        }

                        if (t == 111) {
                            Vec3 at = v.isAlive() ? Wang.mid(v) : a.add(q.aim.scale(30.0));
                            Wang.fx(p, -1, at, q.aim, 219, 602);
                            Wang.snd(l, at, "sky", 3.0F, 0.7F);
                        }
                }
            } else {
                if (!p.onGround() && p.getDeltaMovement().y < -0.6 && f != 7) {
                    Wang.push(p, new Vec3(0.0, -0.6, 0.0));
                }
            }
        }
    }

    static {
        for (String form : new String[]{
            "palm tide,gust water,whoosh water,hit jab,hit2 jab,punch jab,heavy blow,stop turn,dodge water,step scrape,charge swell,sky tide",
            "hit jab,hit2 rend,heavy blow,bones bone,cut claw,whoosh swing,air swing,step scrape,roar howl,dodge swing,stop turn,gust claw",
            "cut claw,hit rend,hit2 rend,bones bone,heavy blow,whoosh claw,roar howl,step scrape,pierce rend,dodge claw,stop turn,gust vortex,punch rend",
            "gust spin,hit2 drill,hit jab,heavy drill,hole vortex,whoosh spin,step scrape,stop turn,dodge spin,roar howl,punch jab",
            "hit jab,hit2 void,heavy void,cut spark,swift spark,crack void,blink afterimage,dodge afterimage,thunder void,stop turn,step afterimage,punch jab,pierce spark",
            "heavy hammer,hammer hammer,hit hammer,hit2 hammer,bones bone,stomp quake,fissure quake,step tread,gust swing,whoosh swing,stop turn,dodge tread,roar howl",
            "gust flap,heavy blow,hit jab,hit2 blow,punch jab,bones bone,whoosh flap,stop turn,dodge flap,step flap,roar howl,stomp quake",
            "hit star,hit2 star,heavy star,portal gate,sky nova,cutspace ray,charge swell,blink gate,whoosh swing,stop turn,dodge gate,dao swell,hole vortex"
        }) {
            Map<String, String> m = new HashMap<>();

            for (String q : form.split(",")) {
                m.put(q.substring(0, q.indexOf(32)), "garou_" + q.substring(q.indexOf(32) + 1));
            }

            VOICE.add(m);
        }

        SOUNDS = Arrays.stream(
                "swing jab blow bone scrape turn strain heart water tide claw rend growl howl spin drill vortex spark void afterimage quake hammer tread flap dive star gate swell ray nova"
                    .split(" ")
            )
            .map(x -> "garou_" + x)
            .toArray(String[]::new);
        ALOFT = ObfuscationReflectionHelper.findField(ServerGamePacketListenerImpl.class, "aboveGroundTickCount");
    }

    static final class Mind {
        LivingEntity prey;
        Vec3 from = Vec3.ZERO;
        Vec3 aim = Vec3.ZERO;
        float stored;
        int stops;
        int wild;
        int slipReady;
        int lastHurt = -100;
        int gate = -100;
        boolean stand;
        boolean armor;
        final Map<UUID, Integer> wear = new HashMap<>();
        final Set<Integer> seen = new HashSet<>();

        Mind() {
        }
    }
}
