package dev.rev.denji;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.PacketDistributor.TargetPoint;

public final class Saga {
    private static final List<Saga> ACTIVE = new ArrayList<>();
    static IntPredicate hold;
    private final LivingEntity actor;
    private final LivingEntity victim;
    private final Script script;
    private final Script.Ground ground;
    private final Saga.Host host;
    private final ServerLevel level;
    private int t;
    private int cursor;
    private boolean dealing;
    private boolean fallen;
    private final boolean actorFly;
    private final boolean victimFly;
    private Vec3 lastVictim;
    private boolean open;
    private boolean spent;
    private int willAnswer;
    private int early;
    static int luck;
    private double sink;

    private Saga(ServerLevel level, LivingEntity actor, LivingEntity victim, Script script, Script.Ground ground, Saga.Host host) {
        boolean var10001;
        label21: {
            super();
            this.willAnswer = -1;
            this.early = -100;
            this.level = level;
            this.actor = actor;
            this.victim = victim;
            this.script = script;
            this.ground = ground;
            this.host = host;
            if (actor instanceof ServerPlayer p && p.getAbilities().mayfly) {
                var10001 = true;
                break label21;
            }

            var10001 = false;
        }

        label16: {
            this.actorFly = var10001;
            if (victim instanceof ServerPlayer p && p.getAbilities().mayfly) {
                var10001 = true;
                break label16;
            }

            var10001 = false;
        }

        this.victimFly = var10001;
        this.lastVictim = victim.position();
    }

    static Saga of(LivingEntity e) {
        for (Saga s : ACTIVE) {
            if (s.actor == e || s.victim == e) {
                return s;
            }
        }

        return null;
    }

    static boolean busy(LivingEntity e) {
        return !ACTIVE.isEmpty() && of(e) != null;
    }

    static boolean start(int kind, int form, int variant, LivingEntity actor, LivingEntity victim, Saga.Host host) {
        if (!(actor.level() instanceof ServerLevel level) || victim.level() != level || busy(actor) || busy(victim)) {
            return false;
        }

        if (!actor.isAlive()
            || !victim.isAlive()
            || actor.isPassenger()
            || victim.isPassenger()
            || victim.isVehicle() && victim.getPassengers().stream().anyMatch(ServerPlayer.class::isInstance)) {
            return false;
        } else if (!(victim.getBbWidth() > 3.2F) && !(victim instanceof EnderDragon)) {
            Vec3 way = victim.position().subtract(actor.position()).multiply(1.0, 0.0, 1.0);
            way = way.lengthSqr() < 0.04 ? Vec3.directionFromRotation(0.0F, actor.getYRot()) : way.normalize();
            float yaw = (float)Math.toDegrees(Math.atan2(-way.x, way.z));
            boolean dig = Destruction.permitted(actor, level);
            Vec3[] a = anchors(level, kind, actor, victim, way, dig);
            if (a == null) {
                return false;
            } else {
                Script script = Script.of(kind, form, variant);
                Script.Ground flat = new Script.Ground(a, yaw, dig, null, script);
                float[] lift = new float[script.marks().size()];

                for (int i = 0; i < lift.length; i++) {
                    Script.Pt m = script.marks().get(i);
                    Vec3 q = flat.pos(m);
                    double base = a[m.at()].y;
                    if (l(level, q)) {
                        lift[i] = (float)Mth.clamp(floor(level, q.x, base, q.z, base) - base, -5.0, 7.0);
                    }
                }

                Script.Ground g = new Script.Ground(a, yaw, dig, lift, script);
                Saga saga = new Saga(level, actor, victim, script, g, host);
                ACTIVE.add(saga);
                actor.stopUsingItem();
                victim.stopUsingItem();
                victim.ejectPassengers();
                Saga.Scene packet = new Saga.Scene(actor.getId(), victim.getId(), kind, form, variant, yaw, dig, a, lift, level.getGameTime());
                saga.tell(packet);
                return true;
            }
        } else {
            return false;
        }
    }

    private static boolean l(ServerLevel level, Vec3 q) {
        return level.isLoaded(BlockPos.containing(q));
    }

    private void tell(Object packet) {
        Denji.NET
            .send(
                PacketDistributor.NEAR
                    .with(TargetPoint.p(this.ground.at()[1].x, this.ground.at()[1].y, this.ground.at()[1].z, 160.0, this.level.dimension())),
                packet
            );
    }

    private static boolean solid(ServerLevel l, double x, double y, double z) {
        BlockPos p = BlockPos.containing(x, y, z);
        BlockState s = l.getBlockState(p);
        return !s.getCollisionShape(l, p).isEmpty();
    }

    static double floor(ServerLevel l, double x, double y, double z, double other) {
        int by = Mth.floor(y + 0.01);
        if (solid(l, x, (double)by, z)) {
            for (int i = 1; i <= 14; i++) {
                if (!solid(l, x, (double)(by + i), z) && !solid(l, x, (double)(by + i + 1), z)) {
                    return (double)(by + i);
                }
            }

            return other;
        } else {
            for (int ix = 1; ix <= 26 && by - ix > l.getMinBuildHeight(); ix++) {
                BlockPos p = BlockPos.containing(x, (double)(by - ix), z);
                if (solid(l, x, (double)(by - ix), z)) {
                    return (double)p.getY() + Math.min(1.0, l.getBlockState(p).getCollisionShape(l, p).max(Axis.Y));
                }

                if (!l.getFluidState(p).isEmpty()) {
                    return (double)p.getY() + 0.6;
                }
            }

            return other;
        }
    }

    private static double reach(ServerLevel l, LivingEntity who, Vec3 from, Vec3 way, double max) {
        double best = max;

        for (double h : new double[]{0.5, 1.4}) {
            Vec3 a = from.add(0.0, h, 0.0);
            BlockHitResult hit = l.clip(new ClipContext(a, a.add(way.scale(max + 1.0)), Block.COLLIDER, Fluid.NONE, who));
            if (hit.getType() != Type.MISS) {
                best = Math.min(best, Math.sqrt(a.distanceToSqr(hit.getLocation())) - 1.0);
            }
        }

        return best;
    }

    private static Vec3[] anchors(ServerLevel l, int kind, LivingEntity actor, LivingEntity victim, Vec3 way, boolean dig) {
        Vec3 p = actor.position();
        Vec3 v = victim.position();
        if (kind == 0) {
            p = new Vec3(p.x, floor(l, p.x, p.y, p.z, p.y), p.z);
            v = new Vec3(v.x, floor(l, v.x, v.y, v.z, v.y), v.z);
        }

        double far = kind == 0 ? 18.0 : 12.0;
        if (!dig) {
            far = Math.max(2.5, reach(l, actor, v, way, far));
        }

        Vec3 w = v.add(way.scale(far));
        if (!l.isLoaded(BlockPos.containing(w)) || !l.getWorldBorder().isWithinBounds(BlockPos.containing(w))) {
            far = 2.5;
            w = v.add(way.scale(2.5));
        }

        w = new Vec3(w.x, floor(l, w.x, v.y, w.z, v.y), w.z);
        if (Math.abs(w.y - v.y) > 16.0) {
            w = new Vec3(w.x, v.y, w.z);
        }

        Vec3 side = way.yRot((float)Math.toRadians(actor.getRandom().nextBoolean() ? 42.0 : -42.0));
        double more = 9.0;
        if (!dig) {
            more = Math.max(0.0, reach(l, actor, w, side, more));
        }

        Vec3 g = w.add(side.scale(more));
        if (!l.isLoaded(BlockPos.containing(g)) || !l.getWorldBorder().isWithinBounds(BlockPos.containing(g))) {
            g = w;
        }

        g = new Vec3(g.x, floor(l, g.x, w.y, g.z, w.y), g.z);
        if (Math.abs(g.y - w.y) > 14.0) {
            g = w;
        }

        Vec3 mid = v.lerp(w, 0.6);
        double high = 20.0;
        int rock = 0;
        double clear = high;

        for (int i = 3; (double)i <= high + 4.0; i++) {
            if (solid(l, mid.x, w.y + (double)i, mid.z)) {
                if (clear == high) {
                    clear = (double)(i - 3);
                }

                rock++;
            }
        }

        if (rock > 0 && (!dig || rock > 7)) {
            high = Math.max(4.5, clear);
        }

        high = Math.min(high, (double)(l.getMaxBuildHeight() + 30) - w.y);
        Vec3 s = new Vec3(mid.x, Math.max(w.y, v.y) + high, mid.z);
        return new Vec3[]{p, v, w, s, g};
    }

    private void place(LivingEntity e, Vec3 at, float yaw) {
        e.setPos(at.x, at.y, at.z);
        e.setDeltaMovement(Vec3.ZERO);
        e.fallDistance = 0.0F;
        e.setYRot(yaw);
        e.setYBodyRot(yaw);
        e.setYHeadRot(yaw);
        if (e instanceof ServerPlayer p) {
            p.noPhysics = true;
            p.getAbilities().mayfly = true;
        }
    }

    private boolean step() {
        label93:
        if (this.actor.isAlive()
            && !this.actor.isRemoved()
            && this.actor.level() == this.level
            && (this.fallen || !this.victim.isRemoved() && this.victim.level() == this.level && this.victim.isAlive())) {
            if (this.actor instanceof ServerPlayer p && p.hasDisconnected() || this.victim instanceof ServerPlayer q && q.hasDisconnected()) {
                break label93;
            }

            Script.Cut c = this.script.at((float)this.t);
            double k = Script.phase(c, (float)this.t);
            Vec3 a = this.ground.along(c.actor, k);
            Vec3 v = this.ground.along(c.victim, k);
            this.sink = Script.sink(this.level, c, this.script.form, a, this.sink);
            a = a.add(0.0, -this.sink, 0.0);
            if (c.drill && this.ground.dig()) {
                Vec3 from = this.script.at((float)(this.t - 1)) == c ? this.ground.along(c.victim, Script.phase(c, (float)(this.t - 1))) : v;
                double len = from.distanceTo(v);

                for (double d = 0.0; d <= len; d++) {
                    Vec3 at = from.lerp(v, len < 0.01 ? 1.0 : d / len);
                    Destruction.carve(this.actor, this.level, at.add(0.0, (double)this.victim.getBbHeight() * 0.5, 0.0), 1.7, 1.45, v.subtract(from), false);
                }

                if (c.actor.a().at() != c.actor.b().at()) {
                    Destruction.carve(this.actor, this.level, a.add(0.0, 0.9, 0.0), 1.6, 1.4, v.subtract(from), false);
                }
            }

            this.place(this.actor, a, this.face(a, v, c.turn));
            if (!this.fallen || !(this.victim instanceof ServerPlayer) && !this.victim.isRemoved()) {
                this.place(this.victim, v, this.face(v, a, 0.0F));
            }

            this.lastVictim = v;
            if (this.gap(a, v)) {
                return false;
            }

            while (this.cursor < this.script.events.size() && this.script.events.get(this.cursor).t() <= this.t) {
                this.fire(this.script.events.get(this.cursor++), a, v);
                if (!ACTIVE.contains(this)) {
                    return false;
                }
            }

            if (++this.t >= this.script.length) {
                this.close(true);
                return false;
            }

            return true;
        }

        this.close(false);
        return false;
    }

    private boolean gap(Vec3 a, Vec3 v) {
        if (!this.spent && !this.fallen) {
            int from = this.script.opening();
            int to = this.script.fatal();
            if (this.t == from) {
                this.open = true;
                this.tell(new Saga.Gap(this.actor.getId(), this.victim.getId(), 0, to - from, Vec3.ZERO));
                if (this.victim instanceof Rival r) {
                    float chance = luck != 0 ? (float)luck : r.reads(this.script.kind);
                    if (r.getRandom().nextFloat() < chance) {
                        this.willAnswer = from + 2 + r.getRandom().nextInt(Math.max(1, to - from - 3));
                    }
                }
            }

            if (this.t >= to) {
                this.open = false;
                this.spent = true;
            }

            if (this.open && this.t == this.willAnswer) {
                this.answer(
                    this.actor.distanceToSqr(this.victim) < 20.0 && this.victim.getRandom().nextFloat() < 0.6F ? 0 : (this.victim.getRandom().nextBoolean() ? 1 : -1)
                );
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    static void answer(ServerPlayer p, Denji.Key key) {
        Saga s = of(p);
        if (s != null && s.victim == p && !s.spent && p.isAlive()) {
            boolean guard = key == Denji.Key.GUARD;
            boolean dodge = key.name().startsWith("DODGE");
            if (guard || dodge) {
                if (!s.open) {
                    if (s.t > s.script.opening() - 14) {
                        s.early = s.t;
                    }
                } else if (s.t - s.early >= 9) {
                    s.answer(guard ? 0 : (key == Denji.Key.DODGE_LEFT ? -1 : 1));
                }
            }
        }
    }

    private void answer(int hand) {
        this.spent = true;
        this.open = false;
        Vec3 a = this.actor.position();
        Vec3 v = this.victim.position();
        Vec3 way = v.subtract(a).multiply(1.0, 0.0, 1.0);
        way = way.lengthSqr() < 0.04 ? this.ground.dir() : way.normalize();
        Vec3 right = new Vec3(-way.z, 0.0, way.x);
        this.close(false);
        v = this.victim.position();
        boolean near = a.distanceToSqr(v) < 49.0;
        if (hand == 0) {
            if (near) {
                this.settle(this.actor, v.subtract(way.scale(2.4)));
            }

            push(this.actor, way.scale(-0.85).add(0.0, 0.3, 0.0));
            push(this.victim, way.scale(0.42).add(0.0, 0.1, 0.0));
            Vec3 mid = this.victim.getEyePosition().subtract(way.scale(0.9)).add(0.0, -0.15, 0.0);
            Denji.effect(this.victim, this.actor.getId(), mid, way.scale(-1.0).add(0.0, 0.4, 0.0), 5);
            if (this.script.kind == 0 && this.ground.dig()) {
                Destruction.carve(this.victim, this.level, v.add(0.0, -0.2, 0.0), 3.0, 1.1, new Vec3(0.0, -1.0, 0.0), true);
            }

            this.tell(new Saga.Gap(this.actor.getId(), this.victim.getId(), 1, 0, mid));
        } else {
            Vec3 to = v.add(right.scale((double)hand * 3.4)).subtract(way.scale(0.6));
            if (this.level.clip(new ClipContext(v.add(0.0, 1.0, 0.0), to.add(0.0, 1.0, 0.0), Block.COLLIDER, Fluid.NONE, this.victim)).getType()
                != Type.MISS) {
                to = v.subtract(right.scale((double)hand * 3.4)).subtract(way.scale(0.6));
            }

            this.settle(this.victim, to);
            if (near) {
                this.settle(this.actor, v.subtract(way.scale(0.6)));
            }

            if (this.ground.dig()) {
                Destruction.carve(this.actor, this.level, v, this.script.kind == 0 ? 4.2 : 2.6, 1.6, new Vec3(0.0, -1.0, 0.0), true);
            }

            push(this.victim, right.scale((double)hand * 0.35));
            this.tell(new Saga.Gap(this.actor.getId(), this.victim.getId(), hand < 0 ? 2 : 3, 0, v));
        }

        face(this.actor, this.victim);
        face(this.victim, this.actor);
        if (this.actor instanceof ServerPlayer p) {
            Combat.countered(p, hand == 0 ? 20 : 16);
        }

        if (this.actor instanceof Rival r) {
            r.countered(hand == 0 ? 22 : 17);
        }

        if (this.victim instanceof ServerPlayer p) {
            Combat.answered(p, hand == 0);
        }

        if (this.victim instanceof Rival r) {
            r.answered(this.actor, hand);
        }
    }

    private void settle(LivingEntity e, Vec3 near) {
        if (!e.isRemoved() && e.isAlive() && e.level() == this.level) {
            Vec3 at = this.safe(e, near);
            if (e instanceof ServerPlayer p) {
                if (!p.hasDisconnected()) {
                    p.connection.teleport(at.x, at.y, at.z, p.getYRot(), p.getXRot());
                }
            } else {
                e.setPos(at.x, at.y, at.z);
            }
        }
    }

    private static void push(LivingEntity e, Vec3 v) {
        e.setDeltaMovement(v);
        e.hurtMarked = true;
        e.hasImpulse = true;
    }

    private static void face(LivingEntity e, LivingEntity to) {
        Vec3 d = to.position().subtract(e.position());
        if (!(d.horizontalDistanceSqr() < 0.01) && !e.isRemoved()) {
            float yaw = (float)Math.toDegrees(Math.atan2(-d.x, d.z));
            if (e instanceof ServerPlayer p) {
                if (!p.hasDisconnected()) {
                    p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw, 0.0F);
                }
            } else {
                e.setYRot(yaw);
                e.setYBodyRot(yaw);
                e.setYHeadRot(yaw);
            }
        }
    }

    private float face(Vec3 a, Vec3 b, float turn) {
        double dx = b.x - a.x;
        double dz = b.z - a.z;
        float yaw = dx * dx + dz * dz < 0.09 ? this.ground.yaw() : (float)Math.toDegrees(Math.atan2(-dx, dz));
        return Mth.wrapDegrees(yaw + turn);
    }

    private void fire(Script.Ev e, Vec3 a, Vec3 v) {
        Vec3 at = VoiceMix.source(e.at() == null ? v.add(0.0, (double)this.victim.getBbHeight() * 0.55, 0.0) : this.ground.pos(e.at()), e, a);
        switch (e.kind()) {
            case HIT:
                this.deal(e.power(), false);
                break;
            case BOOM:
                if (this.ground.dig()) {
                    Destruction.carve(
                        this.actor, this.level, at, (double)e.power(), e.arg() == 0 ? (double)e.power() * 0.62 : 1.0, new Vec3(0.0, -1.0, 0.0), true
                    );
                }
                break;
            case FINAL:
                if (this.ground.dig()) {
                    Destruction.carve(this.actor, this.level, at, (double)e.power(), (double)e.power() * 0.6, new Vec3(0.0, -1.0, 0.0), true);
                }

                this.deal(1.0F, true);
                break;
            case END:
                this.deal(1.0F, true);
                break;
            case WAVE:
                if (this.ground.dig() && e.at().at() != 3) {
                    Vec3 way = at.subtract(a);

                    for (double d = 3.0; d < way.length(); d += 2.2) {
                        Destruction.carve(this.actor, this.level, a.add(way.normalize().scale(d)).add(0.0, 0.2, 0.0), 1.9, 1.9, way, false);
                    }
                }
                break;
            case SOUND:
                float vol = e.cue().startsWith("cine") ? 3.2F : 2.0F;
                this.level
                    .playSound(
                        null,
                        at.x,
                        at.y,
                        at.z,
                        Denji.sound(e.cue()),
                        VoiceMix.bus(e),
                        VoiceMix.level(vol, e, this.script),
                        Mth.clamp(e.power(), 0.5F, 2.0F)
                    );
        }
    }

    private void deal(float share, boolean last) {
        this.dealing = true;

        try {
            this.host.strike(this.victim, share, last);
        } finally {
            this.dealing = false;
            if (last && !this.victim.isAlive()) {
                this.fallen = true;
            }
        }
    }

    private void release(LivingEntity e, boolean fly, Vec3 near) {
        if (!e.isRemoved() && e.level() == this.level) {
            if (e instanceof ServerPlayer q && !q.isAlive()) {
                q.getAbilities().mayfly = fly;
                return;
            }

            Vec3 at = this.safe(e, near);
            if (e instanceof ServerPlayer p) {
                p.noPhysics = p.isSpectator();
                p.getAbilities().mayfly = fly;
                if (!p.hasDisconnected()) {
                    p.connection.teleport(at.x, at.y, at.z, p.getYRot(), p.getXRot());
                }
            } else {
                e.setPos(at.x, at.y, at.z);
            }

            e.setDeltaMovement(Vec3.ZERO);
            e.fallDistance = 0.0F;
        }
    }

    private Vec3 safe(LivingEntity e, Vec3 near) {
        for (int r = 0; r <= 4; r++) {
            for (int i = 0; i < (r == 0 ? 1 : 8); i++) {
                double x = near.x + (double)r * 1.2 * Math.cos((double)i * Math.PI / 4.0);
                double z = near.z + (double)r * 1.2 * Math.sin((double)i * Math.PI / 4.0);
                double y = floor(this.level, x, near.y + 0.2, z, Double.NaN);
                if (!Double.isNaN(y)) {
                    Vec3 q = new Vec3(x, y + 0.01, z);
                    if (this.level.noCollision(e, e.getDimensions(e.getPose()).makeBoundingBox(q))) {
                        return q;
                    }
                }
            }
        }

        for (int up = 0; up < 40; up++) {
            Vec3 q = near.add(0.0, (double)up, 0.0);
            if (this.level.noCollision(e, e.getDimensions(e.getPose()).makeBoundingBox(q))) {
                return q;
            }
        }

        return near;
    }

    private void close(boolean complete) {
        if (ACTIVE.remove(this)) {
            this.release(this.actor, this.actorFly, this.actor.position());
            this.release(this.victim, this.victimFly, this.lastVictim);
            this.tell(new Saga.Stop(this.actor.getId(), complete));
            this.host.done(complete);
            if (complete && this.victim.isAlive() && !this.victim.isRemoved()) {
                if (this.victim instanceof ServerPlayer p) {
                    Combat.floored(p, this.actor);
                }

                if (this.victim instanceof Rival r) {
                    r.landed(this.actor);
                }
            }
        }
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent e) {
        if (e.phase == Phase.END && e.level instanceof ServerLevel l && !ACTIVE.isEmpty()) {
            for (Saga s : List.copyOf(ACTIVE)) {
                if (s.level == l && (hold == null || !hold.test(s.t))) {
                    s.step();
                }
            }
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void living(LivingTickEvent e) {
        if (!ACTIVE.isEmpty() && !e.getEntity().level().isClientSide && !(e.getEntity() instanceof ServerPlayer)) {
            Saga s = of(e.getEntity());
            if (s != null) {
                if (e.getEntity().hurtTime > 0) {
                    e.getEntity().hurtTime--;
                }

                if (e.getEntity().invulnerableTime > 0) {
                    e.getEntity().invulnerableTime--;
                }

                e.setCanceled(true);
            }
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void guard(LivingAttackEvent e) {
        if (!ACTIVE.isEmpty() && !e.getEntity().level().isClientSide && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Saga s = of(e.getEntity());
            if (s != null && (!s.dealing || e.getEntity() != s.victim)) {
                e.setCanceled(true);
            }
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void fall(LivingFallEvent e) {
        if (!ACTIVE.isEmpty() && !e.getEntity().level().isClientSide && busy(e.getEntity())) {
            e.setCanceled(true);
        }
    }

    private static void end(Predicate<Saga> which) {
        for (Saga s : List.copyOf(ACTIVE)) {
            if (which.test(s)) {
                s.close(false);
            }
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void leave(PlayerLoggedOutEvent e) {
        end(s -> s.actor == e.getEntity() || s.victim == e.getEntity());
    }

    @SubscribeEvent
    public static void unload(Unload e) {
        ACTIVE.removeIf(s -> s.level == e.getLevel());
    }

    @SubscribeEvent
    public static void stopping(ServerStoppingEvent e) {
        end(s -> true);
    }

    @SubscribeEvent
    public static void changed(PlayerChangedDimensionEvent e) {
        end(s -> s.actor == e.getEntity() || s.victim == e.getEntity());
    }

    static record Gap(int actor, int victim, int what, int ticks, Vec3 at) {
        static final int OPEN = 0;
        static final int BLADE = 1;
        static final int LEFT = 2;
        static final int RIGHT = 3;
        static final int THROWN = 4;
        static final int DOWN = 5;
        static final int ROLL = 6;
        static final int UP = 7;

        void write(FriendlyByteBuf b) {
            b.writeVarInt(this.actor);
            b.writeVarInt(this.victim);
            b.writeByte(this.what);
            b.writeByte(this.ticks);
            b.writeDouble(this.at.x);
            b.writeDouble(this.at.y);
            b.writeDouble(this.at.z);
        }

        static Saga.Gap read(FriendlyByteBuf b) {
            return new Saga.Gap(b.readVarInt(), b.readVarInt(), b.readByte(), b.readByte(), new Vec3(b.readDouble(), b.readDouble(), b.readDouble()));
        }

        static void accept(Saga.Gap g, Supplier<Context> c) {
            c.get().enqueueWork(() -> DuelFX.receive(g));
            c.get().setPacketHandled(true);
        }

        static void send(LivingEntity who, LivingEntity by, int what, int ticks, Vec3 at) {
            Denji.NET
                .send(
                    PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> who), new Saga.Gap(by == null ? -1 : by.getId(), who.getId(), what, ticks, at)
                );
        }
    }

    interface Host {
        void strike(LivingEntity var1, float var2, boolean var3);

        void done(boolean var1);
    }

    static record Quake(Vec3 at, Vec3 way, float radius, boolean crater, int[] blocks) {
        void write(FriendlyByteBuf b) {
            b.writeDouble(this.at.x);
            b.writeDouble(this.at.y);
            b.writeDouble(this.at.z);
            b.writeFloat((float)this.way.x);
            b.writeFloat((float)this.way.y);
            b.writeFloat((float)this.way.z);
            b.writeFloat(this.radius);
            b.writeBoolean(this.crater);
            b.writeVarIntArray(this.blocks);
        }

        static Saga.Quake read(FriendlyByteBuf b) {
            return new Saga.Quake(
                new Vec3(b.readDouble(), b.readDouble(), b.readDouble()),
                new Vec3((double)b.readFloat(), (double)b.readFloat(), (double)b.readFloat()),
                b.readFloat(),
                b.readBoolean(),
                b.readVarIntArray(64)
            );
        }

        static void accept(Saga.Quake q, Supplier<Context> c) {
            c.get().enqueueWork(() -> CineFX.quake(q));
            c.get().setPacketHandled(true);
        }
    }

    static record Scene(int actor, int victim, int kind, int form, int variant, float yaw, boolean dig, Vec3[] at, float[] lift, long since) {
        void write(FriendlyByteBuf b) {
            b.writeVarInt(this.actor);
            b.writeVarInt(this.victim);
            b.writeByte(this.kind);
            b.writeByte(this.form);
            b.writeByte(this.variant);
            b.writeFloat(this.yaw);
            b.writeBoolean(this.dig);

            for (Vec3 v : this.at) {
                b.writeDouble(v.x);
                b.writeDouble(v.y);
                b.writeDouble(v.z);
            }

            b.writeByte(this.lift.length);

            for (float f : this.lift) {
                b.writeFloat(f);
            }

            b.writeLong(this.since);
        }

        static Saga.Scene read(FriendlyByteBuf b) {
            int a = b.readVarInt();
            int v = b.readVarInt();
            int k = b.readByte();
            int f = b.readByte();
            int n = b.readByte();
            float yaw = b.readFloat();
            boolean dig = b.readBoolean();
            Vec3[] at = new Vec3[5];

            for (int i = 0; i < 5; i++) {
                at[i] = new Vec3(b.readDouble(), b.readDouble(), b.readDouble());
            }

            float[] lift = new float[b.readUnsignedByte()];

            for (int i = 0; i < lift.length; i++) {
                lift[i] = b.readFloat();
            }

            return new Saga.Scene(a, v, k, f, n, yaw, dig, at, lift, b.readLong());
        }

        static void accept(Saga.Scene s, Supplier<Context> c) {
            c.get().enqueueWork(() -> Cinema.receive(s));
            c.get().setPacketHandled(true);
        }
    }

    static record Stop(int actor, boolean complete) {
        static void accept(Saga.Stop s, Supplier<Context> c) {
            c.get().enqueueWork(() -> Cinema.stop(s.actor, s.complete));
            c.get().setPacketHandled(true);
        }
    }
}
