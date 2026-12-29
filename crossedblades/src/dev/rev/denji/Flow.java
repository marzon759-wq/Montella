package dev.rev.denji;

import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class Flow {
    private static final String[] STEP = new String[60];
    private static final String[] GIVE = new String[60];

    private Flow() {
    }

    static int free(Combat c) {
        if (Mori.active(c)) {
            return Mori.free(c);
        } else if (Wang.is(c.form)) {
            return Wang.free(c);
        } else if (Garou.is(c.form)) {
            return GarouArt.free(c);
        } else if (Sung.canLink(c)) {
            return Sung.free(c);
        } else if (Jin.canLink(c)) {
            return 26;
        } else {
            return switch (c.move) {
                case SHIFT, TRANSFORM, REVERT, AWAKEN -> 1000;
                case SLASH1, SLASH2, PUNCH -> 7;
                case SLASH3, COUNTER -> 10;
                case SLASH4, DASH -> 8;
                case SLASH5 -> 12;
                case LUNGE -> 9;
                case PARRY -> 4;
                case GRIP -> 12;
                case HOOK, CYCLONE -> c.move.length - 2;
                case SMASH, CROSS -> 16;
                case WAVE -> 13;
                case SAW_THROW -> 13;
                case DODGE_BACK, DODGE_FORWARD, DODGE_LEFT, DODGE_RIGHT -> 6;
                case EXECUTION -> Finale.end(c.form) + (Kata.is(c.form) ? 5 : 3);
                default -> c.move.length - 4;
            };
        }
    }

    static boolean fights(Denji.Key k) {
        return k.name().startsWith("DODGE") || k == Denji.Key.SLASH || k == Denji.Key.EXECUTION || CombatBar.index(k) >= 0;
    }

    private static void drop(Combat c) {
        c.move = Denji.Move.IDLE;
        c.age = 0;
        c.queued = false;
        c.chase = null;
        c.finish = 0;
    }

    static boolean hold(Combat c, ServerPlayer p, Denji.Key k) {
        if (c.move != Denji.Move.IDLE && (Ichigo.armed(c.form) || c.form == 1)) {
            int free = free(c);
            if (free >= 1000) {
                return false;
            } else if (k == Denji.Key.GUARD) {
                if (c.move != Denji.Move.GUARD && c.move != Denji.Move.PARRY && c.move != Denji.Move.ULTIMATE && (c.age <= 2 || c.age >= free - 2)) {
                    drop(c);
                }

                return false;
            } else if (!fights(k) || c.move == Denji.Move.GUARD) {
                return false;
            } else if (k.name().startsWith("DODGE")) {
                boolean stuck = c.move == Denji.Move.ULTIMATE || c.move == Denji.Move.PARRY && c.age < 2 || c.move.dodge() && c.age < 6;
                if (!stuck && p.tickCount >= c.readyAt[6]) {
                    drop(c);
                    return false;
                } else {
                    keep(c, p, k);
                    return true;
                }
            } else {
                int slot = CombatBar.index(k);
                if (slot >= 0 && p.tickCount + Math.max(0, free - c.age) < c.readyAt[slot]) {
                    return true;
                } else if (c.age < free || p.tickCount < c.parriedUntil || c.move == Denji.Move.EXECUTION && c.age <= Finale.end(c.form)) {
                    keep(c, p, k);
                    return true;
                } else {
                    drop(c);
                    return false;
                }
            }
        } else {
            return false;
        }
    }

    private static void keep(Combat c, ServerPlayer p, Denji.Key k) {
        c.next = k;
        c.nextAt = p.tickCount;
    }

    static boolean release(Combat c, ServerPlayer p) {
        if (c.next == null) {
            return false;
        } else if (p.tickCount - c.nextAt > 11 || c.thrownAt >= 0) {
            c.next = null;
            return false;
        } else if (p.tickCount >= c.parriedUntil && (c.move == Denji.Move.IDLE || c.age >= free(c))) {
            if (c.next.name().startsWith("DODGE") && p.tickCount < c.readyAt[6]) {
                return false;
            } else {
                Denji.Key k = c.next;
                c.next = null;
                c.handle(p, k);
                return true;
            }
        } else {
            return false;
        }
    }

    static boolean aloft(Combat c, ServerPlayer p) {
        if (c.form >= 12 && c.airSteps < 2) {
            c.airSteps++;
            p.fallDistance = 0.0F;
            return true;
        } else {
            return false;
        }
    }

    private static Vec3 flat(Vec3 v) {
        return v.multiply(1.0, 0.0, 1.0);
    }

    private static Vec3 toward(LivingEntity a, LivingEntity b) {
        Vec3 d = flat(b.position().subtract(a.position()));
        return d.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0.0F, a.getYRot()) : d.normalize();
    }

    private static boolean loose(ServerPlayer p) {
        return !p.isPassenger() && !p.isFallFlying() && !p.isInWaterOrBubble();
    }

    private static void push(LivingEntity e, Vec3 v) {
        e.setDeltaMovement(v);
        e.hasImpulse = true;
        e.hurtMarked = true;
        if (v.y > -0.4) {
            e.fallDistance = 0.0F;
        }
    }

    private static void shove(LivingEntity e, Vec3 v) {
        if (!e.isPassenger()) {
            double k = 1.0 - Mth.clamp(e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.0, 1.0);
            if (k > 0.01) {
                push(e, e.getDeltaMovement().lerp(v, k));
            }
        }
    }

    static void close(Combat c, ServerPlayer p, int age, int contact) {
        if (age < contact && !p.isCrouching() && loose(p) && !p.getAbilities().flying && (!p.horizontalCollision || age <= 2)) {
            if (age == 1) {
                LivingEntity v = c.ahead(p, c.form == 1 ? 5.0 : (c.form < 12 ? 6.0 : 7.5));
                c.mark = v == null ? -1 : v.getId();
            }

            if (c.mark >= 0 && p.level().getEntity(c.mark) instanceof LivingEntity v && v.isAlive()) {
                double gap = flat(v.position().subtract(p.position())).length() - (Luffy.is(c.form) ? 2.6 : 1.75) - (double)v.getBbWidth() * 0.4;
                double dy = v.getY() - p.getY();
                boolean up = dy > 1.1 && dy < (c.form < 12 ? 3.4 : 6.0) && !v.onGround();
                if (!(gap < 0.25) || up) {
                    if (gap < 0.25 && !p.onGround()) {
                        gap = 0.0;
                    }

                    double top = c.form == 1 ? 0.6 : (c.form < 14 ? 0.8 : 1.05);
                    Vec3 d = toward(p, v).scale(Mth.clamp(gap / ((double)(contact - age) + 0.4), 0.0, top));
                    push(p, new Vec3(d.x, up ? Math.min(0.62, dy / ((double)(contact - age) + 0.5)) : p.getDeltaMovement().y, d.z));
                }
            }
        }
    }

    static void hang(Combat c, ServerPlayer p, LivingEntity v, double force) {
        if (!(force >= 0.55) && !p.onGround() && !v.onGround() && !p.getAbilities().flying && loose(p) && !(v.getY() - p.getY() > 3.0)) {
            Vec3 m = p.getDeltaMovement();
            push(p, new Vec3(m.x * 0.35, 0.24, m.z * 0.35));
            Vec3 way = toward(p, v);
            shove(v, new Vec3(way.x * 0.06, 0.27, way.z * 0.06));
        }
    }

    static boolean chase(Combat c, ServerPlayer p, LivingEntity v) {
        if (!Combat.defending(v, p) && !Combat.slipping(v) && (!(v instanceof Rival r) || !r.changing() && !r.slipping()) && !v.isPassenger()) {
            c.queued = false;
            c.begin(p, Denji.Move.DASH);
            c.chase = v.getUUID();
            c.finish = 0;
            c.target = v.getId();
            c.chaseUntil = p.tickCount + 16;
            c.safeUntil = p.tickCount + 60;
            if (v instanceof ServerPlayer q && Combat.players.get(q) != null) {
                Combat.players.get(q).hunted = p.tickCount + 16;
            }

            Flight.forget(v);
            c.sync(p);
            return true;
        } else {
            return false;
        }
    }

    static boolean hunt(Combat c, ServerPlayer p) {
        if (c.chase == null) {
            return false;
        } else {
            boolean var10000;
            label129: {
                if (p.serverLevel().getEntity(c.chase) instanceof LivingEntity w && w.isAlive() && loose(p) && !(w.distanceToSqr(p) > 900.0)) {
                    var10000 = false;
                    break label129;
                }

                var10000 = true;
            }

            boolean over = var10000;
            if (over) {
                c.chase = null;
                c.finish = 0;
                return false;
            } else {
                LivingEntity v = (LivingEntity)p.serverLevel().getEntity(c.chase);
                Vec3 way = toward(p, v);
                p.fallDistance = 0.0F;
                if (c.finish != 0) {
                    int touch = c.touch();
                    if (c.age < touch) {
                        push(
                            p,
                            flat(v.position().subtract(way.scale(1.9)).subtract(p.position()))
                                .scale(0.35)
                                .add(0.0, Mth.clamp((v.getY() - p.getY()) * 0.3 + 0.075, -0.4, 0.4), 0.0)
                        );
                        if (!v.onGround()) {
                            shove(v, new Vec3(v.getDeltaMovement().x * 0.4, 0.075, v.getDeltaMovement().z * 0.4));
                        }

                        return true;
                    } else {
                        int kind = c.finish;
                        c.chase = null;
                        c.finish = 0;
                        if (v instanceof Rival r && p.getRandom().nextFloat() < r.reads(1) * 0.8F) {
                            r.answered(p, p.getRandom().nextBoolean() ? 1 : -1);
                            return true;
                        }

                        if (!(p.distanceToSqr(v) > 14.0) && !Combat.slipping(v)) {
                            boolean on = c.hit(p, v, kind == 2 ? 12.0F : (kind == 3 ? 15.0F : 9.0F), kind == 1 ? 0.3 : 1.05);
                            if (on && v.isAlive() && !Combat.defending(v, p)) {
                                if (kind == 1) {
                                    shove(v, way.scale(0.5).add(0.0, 0.95, 0.0));
                                    window(c, p, v, 4);
                                } else if (kind == 2) {
                                    shove(v, way.scale(0.45).add(0.0, -1.5, 0.0));
                                    Flight.follow(p, v, way, 0.8);
                                } else {
                                    shove(v, way.scale(1.9).add(0.0, 0.34, 0.0));
                                    Flight.follow(p, v, way, 0.75);
                                }

                                if (kind != 1) {
                                    c.pursuitUntil = -1;
                                    c.pursuitReady = p.tickCount + 46;
                                }

                                return true;
                            } else {
                                return true;
                            }
                        } else {
                            return true;
                        }
                    }
                } else {
                    double top = c.form > 3 && c.form != 11 ? 1.9 : 1.35;
                    Vec3 to = v.position().add(v.getDeltaMovement().multiply(1.0, 0.6, 1.0)).subtract(way.scale(1.6)).subtract(p.position());
                    if (p.position().distanceToSqr(v.position()) < 6.8) {
                        arrive(c, p, v);
                    } else {
                        if (p.tickCount > c.chaseUntil || p.horizontalCollision && c.age > 5) {
                            c.chase = null;
                            if (c.age >= 8) {
                                drop(c);
                                c.sync(p);
                            }

                            return false;
                        }

                        double rise = c.form > 3 && c.form != 11 ? Mth.clamp(to.y * 0.6, -1.4, 1.3) : Mth.clamp(to.y * 0.42, -0.9, 0.72);
                        Vec3 run = flat(to);
                        run = run.scale(Math.min(1.0, top / Math.max(0.01, run.length())));
                        push(p, new Vec3(run.x, rise, run.z));
                        if (c.age > 11) {
                            c.age = 6;
                        }
                    }

                    return true;
                }
            }
        }
    }

    static void window(Combat c, ServerPlayer p, LivingEntity v, int wait) {
        c.pursued = v.getUUID();
        c.pursuitFrom = p.tickCount + wait;
        c.pursuitUntil = p.tickCount + 34;
        c.pursuitReady = p.tickCount;
    }

    private static void arrive(Combat c, ServerPlayer p, LivingEntity v) {
        UUID who = c.chase;
        int kind = v.onGround() ? 3 : (c.pursuits % 2 == 0 ? 1 : (p.getRandom().nextInt(3) == 0 ? 3 : 2));
        c.pursuits++;
        c.begin(p, kind == 1 ? Denji.Move.SLASH4 : (kind == 2 ? Denji.Move.SLASH3 : Denji.Move.COUNTER));
        c.chase = who;
        c.finish = kind;
        c.target = v.getId();
        c.sync(p);
        if (v instanceof ServerPlayer q && Combat.players.get(q) != null) {
            Combat.players.get(q).hunted = p.tickCount + 12;
        }

        if (v instanceof Rival r) {
            r.stagger(8);
        }
    }

    static boolean escape(Combat c, ServerPlayer p) {
        if (p.tickCount <= c.hunted && c.thrownAt >= 0 && loose(p) && Ichigo.armed(c.form)) {
            c.hunted = -1;
            c.thrownAt = -1;
            c.techBuffer = -100;
            c.parriedUntil = 0;
            c.begin(p, Denji.Move.valueOf(c.techKey.name()));
            push(p, c.facing.scale(c.form > 3 && c.form != 11 ? 1.15 : 0.8).add(0.0, 0.3, 0.0));
            c.untouchable = p.tickCount + 9;
            c.safeUntil = p.tickCount + 50;
            c.counterUntil = p.tickCount + 28;
            c.readyAt[6] = p.tickCount + 14;
            c.gain(p, 12);
            c.sync(p);
            Saga.Gap.send(p, null, 6, 10, p.position());
            return true;
        } else {
            return false;
        }
    }

    private static void put(int f, String step, String give) {
        STEP[f] = step;
        GIVE[f] = give;
    }

    static char step(int form, int i) {
        if (Sung.is(form)) {
            return Sung.stepCode(form, i);
        } else if (Jin.is(form)) {
            return Jin.stepCode(form, i);
        } else {
            String s = form < 60 ? STEP[form] : null;
            return s != null && i >= 0 && i < s.length() ? s.charAt(i) : 'n';
        }
    }

    static char give(int form, int i) {
        if (Sung.is(form)) {
            return Sung.giveCode(form, i);
        } else if (Jin.is(form)) {
            return Jin.giveCode(form, i);
        } else {
            String s = form < 60 ? GIVE[form] : null;
            return s != null && i >= 0 && i < s.length() ? s.charAt(i) : '.';
        }
    }

    static Vec3 run(LivingEntity a, LivingEntity v, int form, int i, int left) {
        return run(a, a.position(), v, form, i, left);
    }

    private static Vec3 run(LivingEntity a, Vec3 at, LivingEntity v, int form, int i, int left) {
        char s = step(form, i);
        Vec3 out = flat(at.subtract(v.position()));
        double r = out.length();
        double now = Math.atan2(out.z, out.x);
        double y = v.getY() - at.y;
        double far = Luffy.is(form) && s != 'f' ? (form == 59 ? 4.2 : 2.7) : 1.95 + (double)v.getBbWidth() * 0.35;
        double turn = 0.0;
        switch (s) {
            case 'a':
                far = 1.5;
                break;
            case 'c':
                far = Mth.clamp(r, 3.4, 6.5);
                break;
            case 'f':
                turn = i % 2 == 0 ? Math.PI : -Math.PI;
                break;
            case 'l':
                turn = 1.7;
                break;
            case 'r':
                turn = -1.7;
        }

        int span = Math.max(1, Math.min(left, 5));
        double ang = left <= 5 && (s == 'f' || s == 'l' || s == 'r') ? now + turn / 5.0 : now;
        double want = r + (far - r) / (double)span;
        if (turn != 0.0 && left <= 5) {
            want = Math.max(want, 1.7);
        }

        Vec3 goal = v.position().add(Math.cos(ang) * want, 0.0, Math.sin(ang) * want).add(flat(v.getDeltaMovement()).scale(0.5));
        Vec3 d = flat(goal.subtract(at));
        double top = form == 1 ? 0.62 : (form > 3 && form != 11 ? 1.55 : 0.95);
        if (s == 'c') {
            top = 0.35;
        }

        if (d.length() > top) {
            d = d.normalize().scale(top);
        }

        double up = a.getDeltaMovement().y;
        if (s == 'a') {
            up = left >= 4 ? Math.max(up, Math.min(0.9, (y + 3.0) / 5.0)) : (left <= 1 ? Math.min(0.55 * y, -0.35) : up);
        } else if (y > 0.8 && !v.onGround()) {
            up = s == 'c' ? up : Mth.clamp(y / Math.max(1.5, (double)left), 0.0, 0.8);
        } else if (y < -0.8) {
            up = Math.max(-1.1, y / Math.max(1.5, (double)left));
        }

        return new Vec3(d.x, up, d.z);
    }

    static void rush(Combat c, ServerPlayer p, LivingEntity v, int t) {
        int[] beats = Finale.beats(c.form);
        int i = 0;

        while (i < beats.length && beats[i] <= t) {
            i++;
        }

        if (i < beats.length && loose(p) && !p.getAbilities().flying) {
            p.fallDistance = 0.0F;
            Vec3 real = new Vec3(p.xo, p.yo, p.zo);
            if (c.path == null || t <= 1 || c.path.distanceToSqr(real) > 20.0) {
                c.path = real;
                c.pushed = Vec3.ZERO;
            }

            Vec3 q = c.path.lerp(real.add(c.pushed), 0.25);
            c.path = new Vec3(q.x, real.y + (p.onGround() ? 0.0 : c.pushed.y), q.z);
            c.pushed = run(p, c.path, v, c.form, i, beats[i] - t);
            c.path = c.path.add(c.pushed);
            push(p, c.pushed);
            if (i > 0 && !v.onGround() && !(v instanceof Player) && v.getDeltaMovement().y < 0.05) {
                Vec3 m = v.getDeltaMovement();
                shove(v, new Vec3(m.x * 0.6, Math.max(m.y, 0.03), m.z * 0.6));
            }
        }
    }

    static void dealt(LivingEntity a, LivingEntity v, int form, int i, boolean last) {
        Vec3 way = toward(a, v);
        switch (give(form, i)) {
            case 'd':
                shove(v, way.scale(0.4).add(0.0, v.onGround() ? 0.5 : -1.5, 0.0));
                break;
            case 'k':
                shove(v, way.scale(-0.35).add(0.0, 0.12, 0.0));
                break;
            case 'p':
                shove(v, way.scale(0.95).add(0.0, 0.3, 0.0));
                break;
            case 'u':
                shove(v, way.scale(0.12).add(0.0, 0.62, 0.0));
            case 'x':
                break;
            default:
                shove(v, way.scale(0.07).add(0.0, v.onGround() ? 0.04 : 0.12, 0.0));
        }

        if (last && a instanceof ServerPlayer p && give(form, i) == 'd') {
            Flight.follow(p, v, way, 0.95);
        }
    }

    static {
        put(1, "nlnn", ".k.x");
        put(2, "nlrnnn", ".k..kx");
        put(3, "nlrnnaa", "..k.u.d");
        put(11, "nlnna", "..kud");
        put(12, "nna", "pud");
        put(13, "nna", "u.d");
        put(14, "nfrflc", ".p...x");
        put(15, "nnfnn", "k..kx");
        put(16, "nccc", "p..x");
        put(17, "nc", ".x");
        put(18, "ncc", "u.x");
        put(19, "nfrnn", "..k.x");
        put(20, "nfrfn", "..u.x");
        put(21, "nlnc", ".ukx");
        put(22, "nnca", "k.ud");
        put(23, "nna", "..d");
        put(24, "nfnfa", ".k.ud");
        put(31, "cccc", "k..x");
        put(32, "nfrflc", "...u.x");
        put(33, "nccc", "u..d");
        put(41, "cffn", "...x");
        put(42, "nffrn", "....x");
        put(43, "ccccc", "k...x");
        put(44, "ccccc", "....x");
        put(45, "nnc", "..x");
        put(46, "cccc", ".u.x");
        put(47, "ncccc", "u...d");
        put(48, "ccccccc", ".u.u..x");
        put(49, "cccccc", "u.u..d");
        put(50, "nlrnn", "..k.x");
        put(51, "nfrna", "..k.d");
        put(52, "nfrfn", "..ukx");
        put(53, "nnnna", "...ud");
        put(54, "nlrna", "..kud");
        put(55, "nfafa", "p.d.d");
        put(56, "nlrnn", "p.k.x");
        put(57, "cccnn", "..k.x");
        put(58, "nfrfn", ".uk.x");
        put(59, "nnnna", "u.k.d");
    }
}
