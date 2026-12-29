package dev.rev.denji;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
    modid = "denji"
)
public final class Rubber {
    private static final Map<ServerLevel, List<Rubber.Field>> FIELDS = new WeakHashMap<>();
    private static final Map<LivingEntity, Double> FALLING = new WeakHashMap<>();
    private static final Map<LivingEntity, Integer> SPRUNG = new WeakHashMap<>();

    private Rubber() {
    }

    static boolean is(int f) {
        return f == 58 || f == 59;
    }

    static boolean is(LivingEntity e) {
        Combat c = e instanceof ServerPlayer p ? Combat.players.get(p) : null;
        return c != null && c.bound == 5 && is(c.form);
    }

    private static void field(ServerPlayer p, Vec3 at, double r, int ticks) {
        Rubber.Field f = new Rubber.Field();
        f.at = at;
        f.r = r;
        f.owner = p;
        f.until = (int)(p.serverLevel().getGameTime() + (long)ticks);
        List<Rubber.Field> all = FIELDS.computeIfAbsent(p.serverLevel(), x -> new ArrayList<>());
        all.removeIf(x -> x.owner == p);
        all.add(f);
    }

    private static void wave(Combat c, ServerPlayer p, Vec3 at, double r, double lift, float damage) {
        Ruin.show(p, at, new Vec3(0.0, 1.0, 0.0), r, 0.5 + r * 0.09, 3, 16774880);

        for (LivingEntity v : p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r, 4.0, r))) {
            if (v != p && c.valid(p, v) && !(v.position().distanceToSqr(at) > r * r) && (!(damage > 0.0F) || c.hit(p, v, damage, 0.0))) {
                Vec3 out = v.position().subtract(at).multiply(1.0, 0.0, 1.0);
                out = out.lengthSqr() < 0.01 ? Vec3.ZERO : out.normalize().scale(0.35);
                v.setDeltaMovement(out.add(0.0, lift, 0.0));
                v.hurtMarked = true;
                squash(p, v, 0.8);
            }
        }
    }

    static void squash(ServerPlayer by, LivingEntity who, double how) {
        Ruin.tell(by.serverLevel(), who.position(), 96.0, new Ruin.Sweep(who.getId(), who.position(), new Vec3(0.0, 1.0, 0.0), 0.0F, (float)how, 4, 0));
    }

    static void step(Combat c, ServerPlayer p, int t) {
        if (c.bound == 5 && is(c.form)) {
            ServerLevel l = p.serverLevel();
            double k = c.form == 59 ? 1.35 : 1.0;
            if (c.move == Denji.Move.SHIFT && t == 34 || c.move == Denji.Move.ULTIMATE && t == 24 && c.form == 58) {
                field(p, p.position(), 15.0 * k, 220);
                wave(c, p, p.position(), 13.0 * k, 0.75, 0.0F);
            }

            if (c.move == Denji.Move.BURST) {
                if (t == 7) {
                    Luffy.at(p, "lf_spring", 0.9F, 0.9F);
                    field(p, p.position(), 14.0 * k, 180);
                    wave(c, p, p.position(), 7.0 * k, 0.55, 4.0F);
                }

                if (t == 17) {
                    Luffy.at(p, "lf_bounce", 1.0F, 0.8F);
                    wave(c, p, p.position(), 14.0 * k, 1.15, 8.0F);
                }
            }

            if (c.move == Denji.Move.SMASH && t == 13) {
                wave(c, p, p.position().add(c.facing.scale(3.0 * k)), 8.0 * k, 0.8, 0.0F);
            }

            if (c.move == Denji.Move.SIGNATURE && c.form == 58) {
                if (t == 3) {
                    Ruin.show(p, p.position().add(0.0, 26.0, 0.0), p.position().add(0.0, 2.4, 0.0), 9.0, 0.9, 5, 12572927);
                    Luffy.at(p, "wang_thunder", 1.1F, 1.2F);
                }

                if (t == 11) {
                    LivingEntity var10000;
                    label98: {
                        if (l.getEntity(c.lockId) instanceof LivingEntity x && c.valid(p, x) && x.distanceToSqr(p) < 1024.0) {
                            var10000 = x;
                            break label98;
                        }

                        var10000 = null;
                    }

                    LivingEntity v = var10000;
                    if (v == null) {
                        for (LivingEntity o : c.nearby(p, 26.0)) {
                            Vec3 to = o.getBoundingBox().getCenter().subtract(p.getEyePosition());
                            if (to.normalize().dot(p.getLookAngle()) > (o.distanceToSqr(p) < 25.0 ? 0.5 : 0.86) && (v == null || o.distanceToSqr(p) < v.distanceToSqr(p))) {
                                v = o;
                            }
                        }
                    }

                    Vec3 end = v != null ? v.getBoundingBox().getCenter() : p.getEyePosition().add(p.getLookAngle().scale(26.0));
                    Ruin.show(p, p.position().add(0.0, 2.1, 0.0).add(c.facing.scale(0.7)), end, 11.0, 1.3, 5, 12572927);
                    Luffy.at(p, "wang_thunder", 1.4F, 0.9F);
                    if (v != null && c.hit(p, v, 21.0F, 1.1)) {
                        squash(p, v, 1.1);
                        Combat.slow(p, v, 24, 3);
                    }
                }
            }

            if (c.move == Denji.Move.DASH && t == 2) {
                squash(p, p, -0.9);
            }

            if ((c.move == Denji.Move.SLASH5 || c.move == Denji.Move.CROSS) && t == 5) {
                squash(p, p, 0.5);
            }
        }
    }

    static void struck(ServerPlayer p, LivingEntity v, double force) {
        if (is(p)) {
            squash(p, v, 0.45 + Math.min(0.75, force * 0.5));
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGH
    )
    public static void arrow(ProjectileImpactEvent e) {
        if (e.getRayTraceResult() instanceof EntityHitResult h && h.getEntity() instanceof ServerPlayer p && is(p)) {
            Projectile a = e.getProjectile();
            if (a.getOwner() != p && !a.level().isClientSide) {
                LivingEntity shooter = a.getOwner() instanceof LivingEntity x ? x : null;
                double v = Math.max(1.2, a.getDeltaMovement().length() * 1.15);
                Vec3 back = shooter != null
                    ? shooter.getBoundingBox().getCenter().subtract(a.position()).normalize().add(0.0, 0.06, 0.0)
                    : a.getDeltaMovement().normalize().scale(-1.0);
                a.setOwner(p);
                a.setDeltaMovement(back.scale(v));
                a.setPos(a.position().add(back.scale(1.1)));
                if (a instanceof AbstractArrow s) {
                    s.setBaseDamage(s.getBaseDamage() * 1.3);
                }

                a.hurtMarked = true;
                squash(p, p, 0.8);
                Luffy.at(p, "lf_bounce", 0.9F, 1.1F);
                e.setCanceled(true);
                return;
            }

            return;
        }
    }

    @SubscribeEvent(
        priority = EventPriority.LOW
    )
    public static void soft(LivingDamageEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && is(p) && !(e.getAmount() <= 0.0F) && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            e.setAmount(e.getAmount() * 0.8F);
            if (p.tickCount - SPRUNG.getOrDefault(p, -99) < 7) {
                return;
            }

            SPRUNG.put(p, p.tickCount);
            squash(p, p, 0.9);
            Ruin.tell(p.serverLevel(), p.position(), 96.0, new Ruin.Sweep(p.getId(), p.position(), new Vec3(0.0, 1.0, 0.0), 0.0F, 1.0F, 7, 0));
            if (e.getSource().getDirectEntity() instanceof LivingEntity v && v != p && !Saga.busy(p) && v.distanceToSqr(p) < 36.0) {
                Vec3 out = v.position().subtract(p.position()).multiply(1.0, 0.0, 1.0).normalize();
                v.setDeltaMovement(out.scale(0.9).add(0.0, 0.32, 0.0));
                v.hurtMarked = true;
                squash(p, v, 0.7);
                Luffy.at(p, "lf_bounce", 0.8F, 1.25F);
            }

            return;
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGH
    )
    public static void land(LivingFallEvent e) {
        if (!e.getEntity().level().isClientSide) {
            if (is(e.getEntity()) || FALLING.containsKey(e.getEntity())) {
                e.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void world(LevelTickEvent e) {
        if (e.phase == Phase.END && e.level instanceof ServerLevel l) {
            for (ServerPlayer p : l.players()) {
                if (is(p)) {
                    Combat c = Combat.players.get(p);
                    boolean stride = p.onGround() && p.getDeltaMovement().horizontalDistanceSqr() + sq(p.getX() - p.xo) + sq(p.getZ() - p.zo) > 0.012;
                    if (stride && p.tickCount % 7 == 0 && c.move == Denji.Move.IDLE) {
                        Ruin.show(p, p.position(), new Vec3(0.0, 1.0, 0.0), c.form == 59 ? 5.0 : 3.4, c.form == 59 ? 0.6 : 0.36, 3, 16774880);
                    }

                    bounce(l, p, p, 0.52);
                }
            }

            List<Rubber.Field> all = FIELDS.get(l);
            if (all != null) {
                all.removeIf(fx -> (long)fx.until < l.getGameTime() || fx.owner.isRemoved() || !is(fx.owner));

                for (Rubber.Field f : all) {
                    Combat c = Combat.players.get(f.owner);

                    for (LivingEntity v : l.getEntitiesOfClass(LivingEntity.class, new AABB(f.at, f.at).inflate(f.r, 9.0, f.r))) {
                        if (v != f.owner && c != null && c.valid(f.owner, v)) {
                            bounce(l, f.owner, v, 0.62);
                        }
                    }
                }

                if (all.isEmpty()) {
                    FIELDS.remove(l);
                }
            }
        }
    }

    private static double sq(double x) {
        return x * x;
    }

    private static void bounce(ServerLevel l, ServerPlayer by, LivingEntity v, double keep) {
        if (v.onGround()) {
            Double was = FALLING.remove(v);
            if (was != null && !Saga.busy(v) && !v.isShiftKeyDown()) {
                double up = Math.min(1.3, was * keep);
                if (!(up < 0.26)) {
                    v.setDeltaMovement(v.getDeltaMovement().multiply(0.9, 0.0, 0.9).add(0.0, up, 0.0));
                    v.hurtMarked = true;
                    v.fallDistance = 0.0F;
                    Ruin.show(by, v.position(), new Vec3(0.0, 1.0, 0.0), 2.4 + up * 2.5, 0.25 + up * 0.5, 3, 16774880);
                    squash(by, v, Math.min(1.1, 0.4 + up * 0.6));
                    Luffy.at(v, "lf_bounce", 0.55F, 1.35F - (float)up * 0.35F);
                }
            }
        } else {
            double y = v.getDeltaMovement().y;
            if (y < -0.32 && !v.isInWater() && (!(v instanceof ServerPlayer q) || !q.getAbilities().flying)) {
                FALLING.put(v, Math.max(-y, fallen(v)));
            }
        }
    }

    private static double fallen(LivingEntity v) {
        return v instanceof ServerPlayer ? Math.min(2.0, Math.sqrt((double)v.fallDistance * 0.16)) : 0.0;
    }

    private static final class Field {
        Vec3 at;
        double r;
        int until;
        ServerPlayer owner;

        private Field() {
        }
    }
}
