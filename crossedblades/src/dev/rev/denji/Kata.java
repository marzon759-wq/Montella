package dev.rev.denji;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.PacketDistributor;

/**
 * V34: one timeline per finisher (Luffy 50-59, Jin Mori 98-107). Everything that has to agree about "when"
 * (animation contact, damage, victim reaction, attacker path, sounds, effects) reads the same plan.
 */
@EventBusSubscriber(modid = "denji")
public final class Kata {
    static final double FREE = Double.NaN;
    /** kinds of {@link Beat} */
    static final int MISS = 0, HIT = 1, BLOCK = 2, GROUND = 3, WALL = 4, FLOOR = 5;
    private static final Map<Integer, Plan> PLANS = new HashMap<>();
    private static final Map<LivingEntity, Run> RUNS = new WeakHashMap<>();
    private static final Map<LivingEntity, Fall> FALLS = new WeakHashMap<>();

    private Kata() {
    }

    static boolean is(int form) {
        return PLANS.containsKey(form);
    }

    static boolean live(Combat c) {
        return c != null && c.move == Denji.Move.EXECUTION && is(c.form);
    }

    static Plan plan(int form) {
        return PLANS.get(form);
    }

    /** length of the finisher clip; other characters keep their 44 ticks */
    static int length(int form) {
        Plan p = PLANS.get(form);
        return p == null ? 44 : p.length;
    }

    static int free(int form) {
        return Finale.end(form) + 5;
    }

    static float share(int form, int beat) {
        Plan p = PLANS.get(form);
        float all = 0.0F;
        for (float s : p.share) {
            all += s;
        }
        return p.share[beat] / all;
    }

    /** 0..1: how firmly a limb is guided to the real target; only the striking limb, only around its contact */
    static float grip(int form, float age, int limb) {
        Plan p = PLANS.get(form);
        if (p == null) {
            return 1.0F;
        }
        float best = 0.0F;
        for (int i = 0; i < p.beats.length; i++) {
            char h = p.hands.charAt(i);
            boolean mine = h == 'P' ? limb < 2 : "RLKJ".indexOf(h) == limb;
            if (mine) {
                float d = age - p.beats[i];
                best = Math.max(best, d < 0.0F ? 1.0F + d / 2.6F : 1.0F - Math.max(0.0F, d - 1.4F) / 2.6F);
            }
        }
        return Mth.clamp(best, 0.0F, 1.0F);
    }

    /** age of the model being drawn right now (render thread only) */
    static float clock;
    /** how far each limb is stretched by the clip at every contact, in model units: right arm, left arm, right leg, left leg */
    private static final Map<Integer, float[][]> STRETCH = Map.ofEntries(
        Map.entry(50, new float[][]{{19, 0, 0, 0}, {0, 19, 0, 0}, {19, 0, 0, 0}, {19, 19, 0, 0}}),
        Map.entry(51, new float[][]{{17, 17, 0, 0}}),
        Map.entry(52, new float[][]{{16, 0, 0, 0}, {0, 16, 0, 0}, {16, 0, 0, 0}, {0, 16, 0, 0}, {16, 0, 0, 0}, {0, 16, 0, 0}, {16, 0, 0, 0}, {20, 0, 0, 0}}),
        Map.entry(53, new float[][]{{0, 0, 24, 0}}),
        Map.entry(54, new float[][]{{12, 0, 0, 0}, {0, 10, 0, 0}, {10, 0, 0, 0}, {12, 0, 0, 0}}),
        Map.entry(55, new float[][]{{28, 0, 0, 0}}),
        Map.entry(57, new float[][]{{30, 0, 0, 0}, {34, 0, 0, 0}, {44, 0, 0, 0}}),
        Map.entry(58, new float[][]{{0, 0, 0, 0}, {20, 20, 0, 0}, {16, 16, 0, 0}}),
        Map.entry(59, new float[][]{{34, 0, 0, 0}})
    );

    static float stretch(int form, float age, int limb) {
        float[][] s = STRETCH.get(form);
        return s == null || grip(form, age, limb) <= 0.0F ? 0.0F : s[Finale.nearest(form, age)][limb];
    }

    /** limb of the contact closest to this age: R L arms, K J legs, S staff, P both hands, B body */
    static char limb(int form, float age) {
        return PLANS.get(form).hands.charAt(Finale.nearest(form, age));
    }

    // ---------------------------------------------------------------- server

    private static Run open(LivingEntity a, LivingEntity v, int form, int t) {
        Run r = RUNS.get(a);
        if (r == null || t <= 1 || r.form != form || r.victim != v || t < r.last) {
            r = new Run();
            r.form = form;
            r.victim = v;
            Vec3 d = flat(a.position().subtract(v.position()));
            r.axis = d.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0.0F, a.getYRot()).scale(-1.0) : d.normalize();
            r.base = floor(v);
            r.was = a.position();
            r.leash = Mth.clamp(Math.sqrt(d.x * d.x + d.z * d.z) + 1.5, 6.5, 11.0);
            RUNS.put(a, r);
        }
        r.last = t;
        return r;
    }

    private static double floor(LivingEntity v) {
        Vec3 from = v.position().add(0.0, 0.3, 0.0);
        BlockHitResult h = v.level().clip(new ClipContext(from, from.add(0.0, -4.3, 0.0), Block.COLLIDER, Fluid.NONE, v));
        return h.getType() == Type.BLOCK ? h.getLocation().y : v.getY();
    }

    static Vec3 flat(Vec3 v) {
        return new Vec3(v.x, 0.0, v.z);
    }

    private static Vec3 turned(Vec3 v, double deg) {
        double a = Math.toRadians(deg);
        double c = Math.cos(a);
        double s = Math.sin(a);
        return new Vec3(v.x * c - v.z * s, 0.0, v.x * s + v.z * c);
    }

    private static double[] at(double[][] keys, double t) {
        if (t <= keys[0][0]) {
            return keys[0];
        }
        for (int i = 1; i < keys.length; i++) {
            if (t < keys[i][0]) {
                double[] a = keys[i - 1];
                double[] b = keys[i];
                double k = (t - a[0]) / (b[0] - a[0]);
                k = k * k * (3.0 - 2.0 * k);
                double[] r = new double[a.length];
                for (int j = 0; j < r.length; j++) {
                    r[j] = Double.isNaN(a[j]) || Double.isNaN(b[j]) ? (k < 0.5 ? a[j] : b[j]) : a[j] + (b[j] - a[j]) * k;
                }
                return r;
            }
        }
        return keys[keys.length - 1];
    }

    private static double pad(LivingEntity a, LivingEntity v) {
        return Math.max(0.0, (v.getBbWidth() - 0.6) * 0.5) + Math.max(0.0, (a.getBbWidth() - 0.6) * 0.5);
    }

    /** carries the attacker along the planned path; plain velocity, so walls and floors keep working */
    private static void carry(LivingEntity a, LivingEntity v, Run r, int t) {
        Plan p = PLANS.get(r.form);
        double[][] path = p.path;
        if (t >= path[path.length - 1][0] || a.isPassenger() || a.isFallFlying() || a.isInWaterOrBubble()) {
            return;
        }
        if (a instanceof Player q && q.getAbilities().flying) {
            return;
        }
        Vec3 seen = a.position();
        Vec3 moved = seen.subtract(r.was);
        r.was = seen;
        // the client is a little behind: trust half of what was just asked for
        Vec3 here = seen.add(r.sent.subtract(moved).scale(a instanceof Player ? 0.35 : 0.0));
        double[] k = at(path, t + 1);
        if (a.horizontalCollision && t > 3 && Math.abs(k[1]) > 1.0) {
            r.blocked = true;
        }
        if (flat(v.position().subtract(here)).length() > r.leash) {
            // it got away: the technique is finished where the attacker stands instead of gliding after it
            Vec3 m = a.getDeltaMovement();
            r.sent = Vec3.ZERO;
            a.setDeltaMovement(m.x * 0.6, Math.max(-1.2, m.y), m.z * 0.6);
            if (a instanceof Player) {
                a.hurtMarked = true;
            }
            return;
        }
        double turn = r.blocked ? 0.0 : k[1];
        Vec3 out = turned(r.axis, turn);
        Vec3 goal = v.position().add(flat(v.getDeltaMovement())).add(out.scale(k[2] + pad(a, v)));
        Vec3 d = flat(goal.subtract(here));
        int next = 999;
        for (int b : p.beats) {
            if (b > t) {
                next = b - t;
                break;
            }
        }
        double need = d.length() / Mth.clamp(next - 1, 1, 3);
        double top = p.speed * (t < p.beats[0] ? 1.35 : 1.0);
        Vec3 go = d.lengthSqr() < 0.0004 ? Vec3.ZERO : d.normalize().scale(Math.min(need, top));
        double y;
        if (Double.isNaN(k[3])) {
            double fall = a.onGround() ? -0.0784 : (moved.y - 0.08) * 0.98;
            // a target hanging in the air is followed, a target below is dropped onto
            double gap = v.getY() - here.y;
            if (gap > 1.0 && !v.onGround() && p.climbs) {
                y = Math.min(0.72, gap / Math.max(2.0, next));
            } else {
                y = Math.max(-1.2, fall);
            }
            r.hung = false;
        } else {
            double want = (k[4] > 0.5 ? v.getY() : r.base) + k[3];
            y = Mth.clamp((want - here.y) * 0.45, -1.7, 0.95);
            r.hung = true;
        }
        Vec3 go3 = new Vec3(go.x, y, go.z);
        r.sent = new Vec3(go.x, a.onGround() && y < 0.0 ? 0.0 : y, go.z);
        a.setDeltaMovement(go3);
        a.hasImpulse = true;
        if (a instanceof Player) {
            a.hurtMarked = true;
        }
        a.fallDistance = 0.0F;
    }

    private static double give(LivingEntity v) {
        return 1.0 - Mth.clamp(v.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.0, 1.0);
    }

    private static void shove(LivingEntity v, Vec3 to) {
        double k = give(v);
        if (!v.isPassenger() && k > 0.01) {
            v.setDeltaMovement(v.getDeltaMovement().lerp(to, k));
            v.hasImpulse = true;
            v.hurtMarked = true;
            if (to.y > -0.4) {
                v.fallDistance = 0.0F;
            }
        }
    }

    /** gentle holds between contacts (floating, being drawn in, dented into a belly); players are never pinned */
    private static void hold(LivingEntity a, LivingEntity v, Run r, int t) {
        if (v instanceof Player || !r.touched && r.form != 105) {
            return;
        }
        for (double[] h : PLANS.get(r.form).hold) {
            if (t > h[0] && t < h[1]) {
                double k = give(v);
                if (k < 0.05) {
                    return;
                }
                Vec3 to;
                if (h[2] > 0.0) {
                    Vec3 dir = flat(v.position().subtract(a.position()));
                    dir = dir.lengthSqr() < 0.01 ? r.axis.scale(-1.0) : dir.normalize();
                    to = flat(a.position().add(dir.scale(h[2] + pad(a, v))).subtract(v.position())).scale(0.3);
                    if (to.length() > 0.42) {
                        to = to.normalize().scale(0.42);
                    }
                } else {
                    to = flat(v.getDeltaMovement()).scale(0.55);
                }
                double y = Double.isNaN(h[3]) ? v.getDeltaMovement().y : Mth.clamp((r.base + h[3] - v.getY()) * 0.28 + 0.05, -0.4, 0.5);
                shove(v, new Vec3(to.x, y, to.z));
                return;
            }
        }
    }

    private static boolean reaches(LivingEntity a, LivingEntity v, Plan p, int i) {
        Vec3 d = v.position().subtract(a.position());
        double far = p.reach[i] + pad(a, v);
        double tall = (v.getBbHeight() + a.getBbHeight()) * 0.5 + p.tall;
        return d.horizontalDistanceSqr() <= far * far
            && Math.abs(d.y + (v.getBbHeight() - a.getBbHeight()) * 0.5) <= tall
            && (a.hasLineOfSight(v) || clear(a, v));
    }

    private static boolean clear(LivingEntity a, LivingEntity v) {
        return a.level()
                .clip(new ClipContext(a.position().add(0.0, 0.7, 0.0), v.getBoundingBox().getCenter(), Block.COLLIDER, Fluid.NONE, a))
                .getType()
            == Type.MISS;
    }

    private static Vec3 way(LivingEntity a, LivingEntity v, Run r, int i) {
        Vec3 d = flat(v.position().subtract(a.position()));
        d = d.lengthSqr() < 0.04 ? r.axis.scale(-1.0) : d.normalize();
        // the last exit of the lightning step leaves along the line it came from
        return r.form == 102 && i == PLANS.get(102).beats.length - 1 ? r.axis.scale(-1.0) : d;
    }

    private static Vec3 spot(LivingEntity a, LivingEntity v, float height) {
        Vec3 c = v.position().add(0.0, v.getBbHeight() * height, 0.0);
        Vec3 d = flat(a.position().subtract(v.position()));
        return d.lengthSqr() < 0.01 ? c : c.add(d.normalize().scale(v.getBbWidth() * 0.45));
    }

    static void tell(LivingEntity a, int victim, int form, int beat, int kind, Vec3 at, Vec3 dir) {
        Denji.NET.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> a), new Beat(a.getId(), victim, form, beat, kind, at, dir));
    }

    private static void sound(LivingEntity a, String key, float vol, float pitch) {
        Luffy.at(a, key, vol, pitch);
    }

    private static void cues(LivingEntity a, Plan p, int t) {
        for (Cue c : p.cues) {
            if (c.tick == t) {
                sound(a, c.key, c.vol, c.pitch);
            }
        }
    }

    /** one tick of a player's finisher; called instead of the old five beat loops */
    static void step(Combat c, ServerPlayer p, int t) {
        Plan plan = PLANS.get(c.form);
        int form = c.form;
        int end = Finale.end(form);
        p.fallDistance = 0.0F;
        if (t <= 1) {
            RUNS.remove(p);
        }
        LivingEntity v = p.level().getEntity(c.target) instanceof LivingEntity e && e.getUUID().equals(c.finishId) ? e : null;
        boolean good = v != null && c.valid(p, v);
        if (t == 1 && plan.voice != null && !Garou.simulated(c)) {
            Luffy.say(p, plan.voice);
        }
        cues(p, plan, t);
        if (t > end) {
            // recovery belongs to the player: walking off ends the pose, the client blends it out
            Vec3 m = p.position().subtract(p.xo, p.yo, p.zo);
            if (t > end + 7 && p.onGround() && m.horizontalDistance() > 0.1 && t < plan.length - 1) {
                finish(c, p);
            }
            return;
        }
        if (!good) {
            // the target is gone or already dead: nothing is hit, nothing keeps running
            if (v == null || !v.isAlive() || ++c.lostSight > 9) {
                finish(c, p);
            }
            return;
        }
        Run r = open(p, v, form, t);
        if (p.distanceToSqr(v) > 20.0 * 20.0) {
            finish(c, p);
            return;
        }
        carry(p, v, r, t);
        hold(p, v, r, t);
        Vec3 look = flat(v.position().subtract(p.position()));
        if (look.lengthSqr() > 0.01) {
            c.facing = look.normalize();
        }
        if (t == end - 4 && v instanceof Rival gap && p.getRandom().nextFloat() < gap.reads(0) * 0.7F) {
            gap.answered(p, p.getRandom().nextBoolean() ? 1 : -1);
            c.finisherReady = p.tickCount + 120;
            RUNS.remove(p);
            Combat.countered(p, 10);
            return;
        }
        int i = Finale.index(form, t);
        if (i < 0) {
            return;
        }
        boolean last = t == end;
        Vec3 way = way(p, v, r, i);
        Vec3 at = spot(p, v, plan.height[i]);
        if (last && plan.quake > 0.0) {
            floorHit(p, v, plan, at, i);
        }
        if (!reaches(p, v, plan, i) || Combat.elusive(v)) {
            tell(p, -1, form, i, MISS, at, way);
            return;
        }
        Vec3 before = v.getDeltaMovement();
        boolean guarded = Combat.defending(v, p);
        if (guarded && plan.breaks.indexOf((char)('0' + i)) >= 0) {
            open(v);
            guarded = Combat.defending(v, p);
        }
        if (!c.hit(p, v, Finale.damage(form, i), 0.0)) {
            if (c.move != Denji.Move.EXECUTION) {
                RUNS.remove(p);
                return;
            }
            if (v instanceof Rival o && o.move().equals("parry")) {
                RUNS.remove(p);
                finish(c, p);
                return;
            }
            tell(p, v.getId(), form, i, BLOCK, at, way);
            return;
        }
        r.touched = true;
        if (guarded) {
            tell(p, v.getId(), form, i, BLOCK, at, way);
            return;
        }
        react(p, v, r, plan, i, last, way, before);
        sound(v, plan.hit[i], last ? 1.0F : 0.72F, 0.95F + 0.03F * (i % 3) + p.getRandom().nextFloat() * 0.03F);
        tell(p, v.getId(), form, i, HIT, at, way);
        if (last) {
            perks(c, p, v, plan, way);
        }
    }

    private static void open(LivingEntity v) {
        if (v instanceof ServerPlayer q) {
            Combat d = Combat.players.get(q);
            if (d != null && d.move == Denji.Move.GUARD) {
                d.clearAction();
                d.parriedUntil = q.tickCount + 8;
                d.sync(q);
            }
            if (q.isBlocking()) {
                q.disableShield(true);
            }
        } else if (v instanceof Rival o && o.move().equals("guard")) {
            o.stagger(8);
        }
    }

    private static void react(LivingEntity a, LivingEntity v, Run r, Plan p, int i, boolean last, Vec3 way, Vec3 before) {
        double[] g = p.give[i];
        Vec3 side = new Vec3(-way.z, 0.0, way.x);
        double soft = v instanceof Player ? (last ? 0.85 : 0.55) : 1.0;
        double up = g[2] * soft;
        if (up > 0.0 && !v.onGround()) {
            up = Math.max(up * 0.55, Math.min(up, before.y + up * 0.6));
        }
        Vec3 push = way.scale(g[0] * soft).add(side.scale(g[1] * soft)).add(0.0, up, 0.0);
        if (v.isAlive()) {
            shove(v, push);
            if (!last) {
                if (v instanceof Rival o) {
                    o.stagger(Math.min(8, p.beats[i + 1] - p.beats[i] + 1));
                } else if (!(v instanceof Player)) {
                    v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, p.beats[i + 1] - p.beats[i] + 2, 4, false, false, false), a);
                }
            }
        }
        if (last || g[2] < -0.5) {
            Vec3 dir = push.lengthSqr() < 0.01 ? way : push.normalize();
            Fall f = new Fall();
            f.by = a;
            f.form = r.form;
            f.dir = dir;
            f.beat = i;
            f.speed = push;
            FALLS.put(v, f);
            if (a instanceof ServerPlayer q && last) {
                Flight.follow(q, v, flat(push).lengthSqr() < 0.02 ? way : flat(push).normalize(), p.power);
            }
        }
    }

    /** weapon, heel or fist that really reaches the floor, whether or not somebody stood there */
    private static void floorHit(LivingEntity a, LivingEntity v, Plan p, Vec3 at, int i) {
        Vec3 to = flat(at.subtract(a.position()));
        double far = Math.min(to.length(), p.reach[i]);
        Vec3 q = a.position().add(to.lengthSqr() < 0.01 ? Vec3.ZERO : to.normalize().scale(far)).add(0.0, 1.2, 0.0);
        BlockHitResult h = a.level().clip(new ClipContext(q, q.add(0.0, -4.5, 0.0), Block.COLLIDER, Fluid.NONE, a));
        if (h.getType() == Type.BLOCK) {
            Vec3 dir = to.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0.0F, a.getYRot()) : to.normalize();
            tell(a, v.getId(), PLANS.entrySet().stream().filter(e -> e.getValue() == p).findFirst().get().getKey(), i, FLOOR, h.getLocation(), dir);
            if (a instanceof ServerPlayer s) {
                Destruction.impact(s, h.getLocation(), new Vec3(0.0, -1.0, 0.0), p.quake * 0.6);
                for (int n = 0; n < p.holes; n++) {
                    bowl(s, h.getLocation().add(dir.scale(n * 1.9)), p.dig * (1.0 - 0.13 * n));
                }
            }
        }
    }

    private static void bowl(ServerPlayer p, Vec3 at, double r) {
        ServerLevel l = p.serverLevel();
        if (r < 0.8 || !Destruction.permitted(p, l)) {
            return;
        }

        List<net.minecraft.core.BlockPos> gone = new ArrayList<>();
        int n = Mth.ceil(r);
        int top = Mth.floor(at.y - 0.2);
        for (int x = -n; x <= n; x++) {
            for (int z = -n; z <= n; z++) {
                double q = (x * x + z * z) / (r * r);
                net.minecraft.core.BlockPos c = net.minecraft.core.BlockPos.containing(at.x + x, top, at.z + z);
                double dx = c.getX() + 0.5 - p.getX();
                double dz = c.getZ() + 0.5 - p.getZ();
                if (q < 1.0 && dx * dx + dz * dz > 2.2) {
                    int deep = (int)Math.round(Math.min(3.0, r * 0.42) * (1.0 - q));
                    for (int y = 0; y < deep; y++) {
                        net.minecraft.core.BlockPos b = c.below(y);
                        if (!l.getBlockState(b).isAir()) {
                            gone.add(b);
                        }
                    }
                }
            }
        }

        Destruction.queue(p, l, gone);
    }

    private static void perks(Combat c, ServerPlayer p, LivingEntity v, Plan plan, Vec3 way) {
        int f = c.form;
        switch (f) {
            case 98 -> c.energy = Math.min(100, c.energy + 14);
            case 99, 102 -> c.readyAt[0] = p.tickCount;
            case 101 -> c.safeUntil = Math.max(c.safeUntil, p.tickCount + 19);
            case 104 -> c.counterUntil = p.tickCount + 28;
            case 107 -> p.heal(2.0F);
            default -> {
            }
        }
        if (Mori.is(f)) {
            c.sync(p);
        } else {
            c.sync(p);
        }
        if (plan.splash > 0.0) {
            int n = 0;
            Vec3 mid = v.position();
            for (LivingEntity o : new ArrayList<>(c.nearby(p, plan.reach[plan.beats.length - 1] + plan.splash + 2.0))) {
                if (o != v && o != p && c.move == Denji.Move.EXECUTION && c.valid(p, o) && !Combat.elusive(o) && o.position().distanceTo(mid) < plan.splash && v.hasLineOfSight(o)) {
                    if (c.hit(p, o, Finale.get(f).damage() * 0.28F, 0.0) && !Combat.defending(o, p)) {
                        Vec3 out = flat(o.position().subtract(mid));
                        out = out.lengthSqr() < 0.01 ? way : out.normalize();
                        shove(o, out.scale(0.55).add(0.0, 0.32, 0.0));
                    }
                    if (++n >= 8) {
                        break;
                    }
                }
            }
        }
    }

    private static void finish(Combat c, ServerPlayer p) {
        RUNS.remove(p);
        c.move = Denji.Move.IDLE;
        c.age = 0;
        c.target = -1;
        c.queued = false;
        c.sync(p);
    }

    /** the same plan for rivals that use one of these forms; returns true when the beat really landed */
    static void rival(Rival a, LivingEntity v, int form, int t, java.util.function.BiPredicate<Double, Float> strike) {
        Plan plan = PLANS.get(form);
        if (t <= 1) {
            RUNS.remove(a);
        }
        cues(a, plan, t);
        Run r = open(a, v, form, t);
        if (t < Finale.end(form)) {
            carry(a, v, r, t);
            hold(a, v, r, t);
        }
        int i = Finale.index(form, t);
        if (i < 0) {
            return;
        }
        boolean last = t == Finale.end(form);
        Vec3 way = way(a, v, r, i);
        Vec3 at = spot(a, v, plan.height[i]);
        if (last && plan.quake > 0.0) {
            floorHit(a, v, plan, at, i);
        }
        if (!reaches(a, v, plan, i)) {
            tell(a, -1, form, i, MISS, at, way);
            return;
        }
        Vec3 before = v.getDeltaMovement();
        if (!strike.test(plan.reach[i] + 1.5, Finale.damage(form, i))) {
            tell(a, v.getId(), form, i, BLOCK, at, way);
            return;
        }
        r.touched = true;
        if (Combat.defending(v, a)) {
            tell(a, v.getId(), form, i, BLOCK, at, way);
            return;
        }
        react(a, v, r, plan, i, last, way, before);
        sound(v, plan.hit[i], last ? 1.0F : 0.72F, 0.97F);
        tell(a, v.getId(), form, i, HIT, at, way);
    }

    /** a thrown body reports the moment it really meets the ground or a wall */
    @SubscribeEvent
    public static void tick(LevelTickEvent e) {
        if (e.phase == Phase.END && e.level instanceof ServerLevel l && !FALLS.isEmpty()) {
            List<LivingEntity> done = new ArrayList<>();
            for (Map.Entry<LivingEntity, Fall> x : new ArrayList<>(FALLS.entrySet())) {
                LivingEntity v = x.getKey();
                Fall f = x.getValue();
                if (v == null || v.level() != l) {
                    if (v == null || v.isRemoved()) {
                        done.add(v);
                    }
                    continue;
                }
                f.age++;
                if (v.isRemoved() || f.age > 60 || f.by.isRemoved() || f.by.level() != l || v.isInWaterOrBubble()) {
                    done.add(v);
                    continue;
                }
                if (v.horizontalCollision && !f.wall && f.age >= 2 && f.speed.horizontalDistance() > 0.35) {
                    f.wall = true;
                    Vec3 n = flat(f.speed).normalize();
                    Vec3 mid = v.getBoundingBox().getCenter();
                    BlockHitResult h = l.clip(new ClipContext(mid, mid.add(n.scale(v.getBbWidth() + 0.9)), Block.COLLIDER, Fluid.NONE, v));
                    if (h.getType() == Type.BLOCK) {
                        tell(f.by, v.getId(), f.form, f.beat, WALL, h.getLocation(), n);
                        sound(v, Mori.is(f.form) ? "mori_staff_crash" : "lf_hammer", 0.62F, 0.8F);
                        f.speed = Vec3.ZERO;
                    }
                }
                if (v.onGround() && f.age >= (f.speed.y > 0.05 ? 4 : 1)) {
                    done.add(v);
                    if (f.air > 2 || f.speed.y < -0.5) {
                        tell(f.by, v.getId(), f.form, f.beat, GROUND, new Vec3(v.getX(), v.getY() + 0.03, v.getZ()), flat(f.dir));
                        sound(v, Mori.is(f.form) ? "mori_impact_heavy" : (f.form >= 58 ? "lf_bounce" : "lf_hammer"), 0.55F, 0.78F);
                        if (f.by instanceof ServerPlayer q && PLANS.get(f.form).land > 0.0 && !f.dug) {
                            f.dug = true;
                            bowl(q, v.position(), PLANS.get(f.form).land);
                        }

                        if (f.form == 58 && !(v instanceof Player) && v.isAlive()) {
                            shove(v, flat(f.speed).scale(0.35).add(0.0, 0.5, 0.0));
                        }
                    }
                } else if (!v.onGround()) {
                    f.air++;
                }
            }
            done.forEach(FALLS::remove);
        }
    }

    // ---------------------------------------------------------------- the twenty plans

    private static Plan put(int form, int length, String hands, int... beats) {
        Plan p = new Plan();
        p.length = length;
        p.hands = hands;
        p.beats = beats;
        int n = beats.length;
        p.share = new float[n];
        p.height = new float[n];
        p.reach = new double[n];
        p.hit = new String[n];
        p.give = new double[n][3];
        boolean mori = form >= 98;
        for (int i = 0; i < n; i++) {
            p.share[i] = i == n - 1 ? Math.max(1.0F, 1.1F * (n - 1)) : 0.8F + 0.2F * i;
            p.height[i] = 0.6F;
            p.reach[i] = mori ? 2.9 : 4.6;
            p.hit[i] = mori ? "mori_hit" : "lf_punch";
        }
        p.hit[n - 1] = mori ? "mori_impact_heavy" : "lf_hammer";
        PLANS.put(form, p);
        return p;
    }

    static {
        final double f = FREE;
        // path: tick, degrees around the victim, distance, height (NaN = own gravity), 1 = height above the victim
        // ---- Jin Mori
        put(98, 33, "KJK", 5, 10, 18)
            .path(k(0, 0, 1.2, f, 0), k(8, 0, 1.15, f, 0), k(18, 0, 1.15, f, 0), k(19, 0, 1.15, f, 0))
            .gives(g(.05, -.16, .06), g(.05, .2, .1), g(.42, -.95, .5)).height(.86, .82, .8)
            .cue(2, "mori_air", .55, 1.02).cue(8, "mori_air", .6, 1.12).cue(13, "mori_dragon", .8, 1.06).cue(17, "mori_rush", .6, 1.1).splash(2.6);
        put(99, 39, "RRJKJ", 7, 12, 15, 19, 27)
            .path(k(0, 0, 1.25, f, 0), k(12, 0, 1.05, f, 0), k(20, 0, 1.15, f, 0), k(23, 0, 1.1, 1.7, 0), k(26, 0, 1.15, 1.25, 0), k(28, 0, 1.2, .5, 0), k(29, 0, 1.2, f, 0))
            .gives(g(0, 0, 0), g(.1, 0, .03), g(.03, 0, .2), g(.12, 0, .5), g(.1, 0, -1.35)).height(.84, .7, .55, .6, .8).shares(.5, .7, .9, 1.1, 3.2)
            .cue(2, "mori_focus", .6, 1.2).cue(17, "mori_air", .6, .98).cue(22, "mori_rush", .7, .96).cue(33, "mori_air", .3, .74).splash(2.8).dig(0, 1, 1.7);
        put(100, 40, "SS", 9, 23)
            .path(k(0, 0, 1.9, f, 0), k(10, 0, 1.75, f, 0), k(12, 0, 1.7, .5, 0), k(16, 24, .75, 2.6, 0), k(19, 156, .9, 2.8, 0), k(21, 180, 2.0, 1.5, 0), k(23, 180, 2.5, .35, 0), k(24, 180, 2.5, f, 0))
            .gives(g(.02, 0, .6), g(1.75, 0, .32)).height(.35, .6).reach(3.3, 4.6).shares(1, 2.4).hits("mori_staff_hit", "mori_staff_crash")
            .cue(1, "mori_staff_air", .5, 1.24).cue(5, "mori_staff_air", .62, 1.0).cue(12, "mori_staff_hit", .34, .72).cue(19, "mori_extend", .95, 1.08).cue(30, "mori_extend", .32, 1.35).splash(0);
        put(101, 43, "SSS", 6, 16, 28)
            .path(k(0, 0, 1.15, f, 0), k(7, 0, 1.05, f, 0), k(14, 0, 2.1, f, 0), k(28, 0, 2.0, f, 0), k(29, 0, 2.0, f, 0))
            .gives(g(.42, 0, .1), g(.04, .12, .52), g(.25, 0, -1.45)).height(.62, .14, .78).reach(2.7, 3.7, 3.9).hits("mori_impact_heavy", "mori_staff_hit", "mori_staff_crash")
            .cue(3, "mori_rush", .7, .92).cue(12, "mori_staff_air", .66, .94).cue(20, "mori_dragon", .85, .9).cue(24, "mori_staff_air", .72, .82).splash(3.4).quake(.6).dig(2.1, 1, 0);
        put(102, 32, "KJKK", 4, 8, 13, 19)
            .path(k(0, 0, 1.2, f, 0), k(4, 0, 1.05, f, 0), k(8, 120, 1.3, f, 0), k(13, 240, 1.3, f, 0), k(19, 360, 1.3, f, 0), k(20, 360, 1.3, f, 0))
            .gives(g(.02, 0, .12), g(.02, 0, .06), g(.0, 0, .16), g(1.5, 0, .55)).height(.55, .62, .2, .75).speed(1.25)
            .cue(1, "mori_lightning", .5, 1.3).cue(5, "mori_rush", .55, 1.3).cue(9, "mori_rush", .55, 1.42).cue(14, "mori_lightning", .55, 1.44).splash(0);
        put(103, 50, "SS", 10, 31)
            .path(k(0, 0, 1.3, f, 0), k(10, 0, 1.15, f, 0), k(16, 0, 1.7, f, 0), k(31, 0, 2.6, f, 0), k(32, 0, 2.6, f, 0))
            .gives(g(.36, 0, .06), g(.2, 0, -1.7)).height(.62, .85).reach(2.8, 5.0).shares(1, 3.2).hits("mori_impact_heavy", "mori_staff_crash").breaks("0")
            .cue(4, "mori_guard", .6, .8).cue(15, "mori_extend", .85, .72).cue(26, "mori_staff_air", .85, .66).cue(40, "mori_extend", .3, .84).splash(4.6).quake(.95).dig(2.2, 5, 0);
        put(104, 29, "K", 11)
            .path(k(0, 0, 1.6, f, 0), k(6, -9, 1.55, f, 0), k(11, -9, 1.5, f, 0), k(12, -9, 1.5, f, 0))
            .gives(g(1.7, 0, .3)).height(.66).reach(3.0)
            .cue(6, "mori_focus", .34, 1.4).cue(10, "mori_air", .5, 1.36).splash(0);
        put(105, 46, "BSJ", 8, 20, 29)
            .path(k(0, 0, 2.1, f, 0), k(8, 0, 1.6, f, 0), k(20, 0, 1.45, f, 0), k(22, 0, 1.4, 1.6, 0), k(25.5, 0, 1.15, 4.4, 0), k(27.5, 0, 1.15, 3.6, 0), k(29, 0, 1.15, 2.2, 0), k(31, 0, 1.2, f, 0))
            .gives(g(-.22, 0, .1), g(.03, 0, .98), g(.2, 0, -1.9)).height(.6, .3, .85).reach(4.0, 3.4, 2.9).shares(.7, 1, 3).hits("mori_hit", "mori_staff_hit", "mori_impact_heavy")
            .holds(h(1, 9, 1.5, f), h(24, 29, 0, 2.6)).speed(1.0).tall(1.4)
            .cue(2, "mori_cloud", .6, 1.2).cue(15, "mori_extend", .9, 1.0).cue(24, "mori_air", .62, .84).cue(27, "mori_rush", .8, .8).splash(4.0).dig(0, 1, 2.3);
        put(106, 52, "SSSSS", 6, 14, 22, 27, 36)
            .path(k(0, 0, 2.3, f, 0), k(6, 0, 2.2, f, 0), k(24, 0, 2.6, f, 0), k(36, 0, 2.9, f, 0), k(37, 0, 2.9, f, 0))
            .gives(g(.02, .08, .3), g(0, 0, -.25), g(.02, -.1, .26), g(0, 0, .12), g(1.65, 0, .62)).height(.6, .9, .6, .6, .62).reach(4.8, 5.4, 5.4, 5.4, 5.4)
            .hits("mori_staff_hit", "mori_staff_hit", "mori_staff_hit", "mori_staff_hit", "mori_staff_crash").holds(h(14, 36, 0, .7))
            .cue(1, "mori_focus", .6, .92).cue(4, "mori_staff_air", .55, 1.2).cue(11, "mori_staff_air", .55, .84).cue(19, "mori_extend", .5, 1.3).cue(24, "mori_staff_air", .5, 1.4).cue(32, "mori_extend", .95, .92).splash(3.2);
        put(107, 58, "KSSK", 6, 17, 26, 37)
            .path(k(0, 0, 1.15, f, 0), k(7, 0, 1.15, f, 0), k(9, 0, 1.6, .7, 0), k(14, 0, 2.4, 2.4, 0), k(30, 0, 2.5, 2.5, 0), k(37, 0, 1.35, 2.7, 0), k(41, 0, 1.6, 2.3, 0), k(47, 0, 1.6, .1, 0), k(48, 0, 1.6, f, 0))
            .gives(g(.06, 0, .86), g(.04, .06, .14), g(.04, -.08, .12), g(1.7, 0, -.35)).height(.8, .6, .6, .7).reach(2.8, 4.8, 4.8, 3.2).hits("mori_impact_heavy", "mori_staff_hit", "mori_staff_hit", "mori_impact_heavy")
            .holds(h(9, 37, 0, 2.5)).tall(1.2)
            .cue(1, "mori_focus", .75, .82).cue(9, "mori_cloud", .6, 1.1).cue(14, "mori_staff_air", .7, .8).cue(23, "mori_staff_air", .7, .72).cue(30, "mori_cloud", .7, .8).cue(34, "mori_dragon", .9, .8).splash(4.8).dig(0, 1, 3.4);

        // ---- Luffy
        put(50, 45, "RLRP", 6, 13, 21, 30)
            .path(k(0, 0, 1.8, f, 0), k(6, 0, 1.7, f, 0), k(13, 0, 1.7, .7, 0), k(21, 0, 1.75, 1.6, 0), k(30, 0, 1.9, 2.2, 0), k(31, 0, 1.9, f, 0))
            .gives(g(.02, .05, .52), g(.03, -.05, .42), g(.03, .05, .42), g(.95, 0, 1.0)).height(.5, .5, .5, .4).voice("gomu").tall(1.2)
            .holds(h(7, 13, 0, 1.2), h(13, 21, 0, 2.1), h(21, 30, 0, 3.0))
            .cue(3, "lf_spring", .5, 1.1).cue(11, "lf_rubber", .5, 1.1).cue(19, "lf_rubber", .5, 1.2).cue(26, "lf_air", .6, .92).cue(33, "lf_rubber", .4, 1.3);
        put(51, 42, "P", 23)
            .path(k(0, 0, 3.0, f, 0), k(6, 0, 3.0, f, 0), k(7, 0, 3.0, f, 0)).gives(g(2.0, 0, .12)).height(.6).reach(6.4).voice("gomu")
            .cue(3, "lf_rubber", .6, .86).cue(12, "lf_inflate", .55, .9).cue(20, "lf_air", .8, .84).cue(27, "lf_rubber", .5, 1.1).splash(3.0);
        put(52, 44, "RLRLRLRR", 4, 7, 10, 13, 16, 19, 23, 28)
            .path(k(0, 0, 2.3, f, 0), k(4, 0, 2.2, f, 0), k(28, 0, 2.2, f, 0), k(29, 0, 2.2, f, 0)).speed(1.3).voice("gatling")
            .gives(g(.16, .02, .02), g(.18, -.03, .02), g(.18, .03, .02), g(.2, -.03, .03), g(.2, .03, .03), g(.22, -.03, .03), g(.24, 0, .05), g(1.0, 0, 1.05)).height(.62, .8, .45, .62, .8, .4, .6, .8)
            .cue(1, "lf_steam", .6, 1.1).cue(3, "lf_barrage", .5, 1.12).cue(25, "lf_air", .7, 1.1).cue(32, "lf_steam", .55, .92);
        put(53, 48, "K", 26)
            .path(k(0, 0, 3.4, f, 0), k(6, 0, 3.4, f, 0), k(7, 0, 3.4, f, 0)).gives(g(.12, 0, -1.8)).height(.95).reach(6.4).voice("gomu")
            .cue(2, "lf_inflate", .85, .92).cue(11, "lf_rubber", .5, .7).cue(22, "lf_air", .95, .66).cue(35, "lf_steam", .5, .8).splash(4.4).quake(.95).dig(3.6, 1, 0);
        put(54, 52, "RLRR", 8, 15, 24, 34)
            .path(k(0, 0, 2.4, f, 0), k(8, 0, 2.3, f, 0), k(34, 0, 2.4, f, 0), k(35, 0, 2.4, f, 0))
            .gives(g(.12, -.34, .08), g(.12, .38, .08), g(.05, 0, .62), g(.35, .1, -1.6)).height(.7, .7, .5, .85).voice("hey").tall(2.6)
            .cue(2, "lf_steam", .4, .64).cue(5, "lf_air", .6, .74).cue(12, "lf_air", .62, .68).cue(21, "lf_air", .62, .8).cue(30, "lf_air", .8, .6).hits("lf_punch", "lf_punch", "lf_punch", "lf_hammer").splash(3.0).dig(0, 1, 2.4);
        put(55, 54, "R", 32)
            .path(k(0, 0, 3.6, f, 0), k(3, 0, 3.8, f, 0), k(6, 0, 4.0, 1.0, 0), k(8.5, 0, 4.1, 1.1, 0), k(13, 0, 4.2, 2.3, 0), k(28, 0, 4.0, 2.3, 0), k(32, 0, 3.8, 1.6, 0), k(36, 0, 6.6, 1.7, 0), k(42, 0, 7.4, .6, 0), k(44, 0, 7.4, f, 0))
            .gives(g(2.15, 0, .5)).height(.6).reach(7.2).voice("gomu").tall(2.0)
            .cue(3, "lf_bounce", .7, .84).cue(8, "lf_bounce", .7, .96).cue(13, "lf_inflate", .6, .8).cue(19, "lf_rubber", .5, .7).cue(25, "lf_steam", .7, .74).cue(30, "lf_air", 1.0, .62).cue(38, "lf_rubber", .6, 1.0).splash(3.6);
        put(56, 43, "BB", 10, 25)
            .path(k(0, 0, 2.0, f, 0), k(7, 0, 1.5, f, 0), k(10, 0, 1.35, f, 0), k(25, 0, 1.35, f, 0), k(26, 0, 1.35, f, 0))
            .gives(g(-.02, 0, .04), g(1.25, 0, 1.35)).height(.5, .55).reach(3.2, 3.6).shares(.15, 3).hits("lf_bounce", "lf_hammer").holds(h(10, 25, 1.25, .35)).voice("gomu")
            .cue(3, "lf_inflate", .7, .84).cue(14, "lf_rubber", .6, .62).cue(20, "lf_steam", .5, .8).cue(25, "lf_spring", .95, .8);
        put(57, 49, "RRR", 9, 18, 33)
            .path(k(0, 0, 3.6, f, 0), k(33, 0, 3.6, f, 0), k(34, 0, 3.6, f, 0))
            .gives(g(.08, .3, .05), g(.06, -.32, .07), g(1.7, -.35, .42)).height(.7, .7, .6).reach(6.6, 6.6, 7.0).breaks("01").voice("hey")
            .cue(3, "lf_rubber", .5, 1.2).cue(12, "lf_rubber", .5, 1.32).cue(22, "lf_steam", .5, 1.2).cue(29, "lf_air", .85, 1.05).cue(37, "lf_rubber", .45, 1.3);
        put(58, 50, "BPP", 7, 20, 27)
            .path(k(0, 0, 2.7, f, 0), k(7, 0, 2.7, f, 0), k(9, 0, 2.6, .4, 0), k(14, 0, 2.7, 2.1, 0), k(27, 0, 2.7, 2.1, 0), k(34, 0, 3.4, 2.2, 0), k(40, 0, 3.4, .1, 0), k(42, 0, 3.4, f, 0))
            .gives(g(0, 0, .82), g(0, 0, .06), g(1.45, .5, .55)).height(.2, .6, .6).reach(7.0, 5.0, 5.0).tall(1.6).hits("lf_bounce", "lf_spring", "lf_hammer").holds(h(9, 27, 0, 2.2)).voice("joy")
            .cue(2, "lf_spring", .7, 1.0).cue(11, "lf_rubber", .55, .74).cue(17, "lf_air", .8, .8).cue(33, "lf_bounce", .5, 1.3).cue(39, "lf_bounce", .5, .9).splash(3.4);
        put(59, 64, "R", 36)
            .path(k(0, 0, 5.4, f, 0), k(10, 0, 5.4, f, 0), k(11, 0, 5.4, f, 0)).gives(g(.1, 0, -2.0)).height(.9).reach(10.5).voice("gomu").tall(2.0)
            .cue(2, "lf_spring", .7, .6).cue(10, "lf_rubber", .8, .54).cue(20, "lf_inflate", .9, .6).cue(29, "lf_air", 1.1, .54).cue(44, "lf_rubber", .7, .6).splash(6.5).quake(1.0).dig(7.5, 1, 0);
    }

    private static double[] k(double t, double turn, double dist, double height, double rel) {
        return new double[]{t, turn, dist, height, rel};
    }

    private static double[] g(double fwd, double side, double up) {
        return new double[]{fwd, side, up};
    }

    /** ticks (exclusive), distance in front of the attacker (0 = where it is), height above the floor */
    private static double[] h(double from, double to, double front, double height) {
        return new double[]{from, to, front, height};
    }

    static final class Plan {
        int length;
        int[] beats;
        String hands;
        float[] share;
        float[] height;
        double[] reach;
        double[][] give;
        String[] hit;
        double[][] path;
        double[][] hold = new double[0][];
        double speed = 0.85;
        double tall = 0.9;
        double splash;
        double quake;
        double dig;
        int holes = 1;
        double land;
        double power = 0.95;
        boolean climbs;
        String breaks = "";
        String voice;
        final List<Cue> cues = new ArrayList<>();

        Plan path(double[]... p) {
            this.path = p;
            return this;
        }

        Plan gives(double[]... p) {
            if (p.length != this.beats.length) {
                throw new IllegalArgumentException(Arrays.toString(this.beats));
            }
            this.give = p;
            return this;
        }

        Plan height(double... p) {
            for (int i = 0; i < this.beats.length; i++) {
                this.height[i] = (float)p[i];
            }
            return this;
        }

        Plan reach(double... p) {
            for (int i = 0; i < this.beats.length; i++) {
                this.reach[i] = p[i];
            }
            return this;
        }

        Plan shares(double... p) {
            for (int i = 0; i < this.beats.length; i++) {
                this.share[i] = (float)p[i];
            }
            return this;
        }

        Plan hits(String... p) {
            this.hit = p;
            return this;
        }

        Plan holds(double[]... p) {
            this.hold = p;
            return this;
        }

        Plan cue(int t, String key, double vol, double pitch) {
            this.cues.add(new Cue(t, key, (float)vol, (float)pitch));
            return this;
        }

        Plan speed(double s) {
            this.speed = s;
            return this;
        }

        Plan tall(double s) {
            this.tall = s;
            return this;
        }

        Plan splash(double s) {
            this.splash = s;
            return this;
        }

        /** hole at the struck floor, how many in a row, and the hole a thrown body leaves when it comes down */
        Plan dig(double r, int n, double land) {
            this.dig = r;
            this.holes = n;
            this.land = land;
            return this;
        }

        Plan quake(double s) {
            this.quake = s;
            return this;
        }

        Plan breaks(String s) {
            this.breaks = s;
            return this;
        }

        Plan voice(String s) {
            this.voice = s;
            return this;
        }
    }

    private record Cue(int tick, String key, float vol, float pitch) {
    }

    private static final class Run {
        int form;
        int last;
        LivingEntity victim;
        Vec3 axis;
        Vec3 was;
        Vec3 sent = Vec3.ZERO;
        double base;
        boolean blocked;
        double leash;
        boolean hung;
        boolean touched;
    }

    private static final class Fall {
        LivingEntity by;
        int form;
        int beat;
        int age;
        int air;
        boolean wall;
        boolean dug;
        Vec3 dir;
        Vec3 speed;
    }

    /** server -> client: what really happened at a contact time */
    record Beat(int actor, int victim, int form, int beat, int kind, Vec3 at, Vec3 dir) {
        void write(FriendlyByteBuf b) {
            b.writeVarInt(this.actor);
            b.writeInt(this.victim);
            b.writeByte(this.form);
            b.writeByte(this.beat);
            b.writeByte(this.kind);
            b.writeDouble(this.at.x);
            b.writeDouble(this.at.y);
            b.writeDouble(this.at.z);
            b.writeFloat((float)this.dir.x);
            b.writeFloat((float)this.dir.y);
            b.writeFloat((float)this.dir.z);
        }

        static Beat read(FriendlyByteBuf b) {
            return new Beat(
                b.readVarInt(),
                b.readInt(),
                b.readUnsignedByte(),
                b.readUnsignedByte(),
                b.readUnsignedByte(),
                new Vec3(b.readDouble(), b.readDouble(), b.readDouble()),
                new Vec3(b.readFloat(), b.readFloat(), b.readFloat())
            );
        }

        static void accept(Beat m, Supplier<Context> c) {
            c.get().enqueueWork(() -> Client.beat(m));
            c.get().setPacketHandled(true);
        }
    }
}
