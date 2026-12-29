package dev.rev.denji;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class Flight {
    private static final Map<ServerLevel, Map<UUID, Flight.Throw>> ACTIVE = new WeakHashMap<>();

    public Flight() {
    }

    static void strike(ServerPlayer var0, LivingEntity var1, Denji.Move var2, double var3, float var5) {
        if (!(var3 <= 0.0) && !var1.isPassenger()) {
            Vec3 var6 = var1.position().subtract(var0.position()).multiply(1.0, 0.0, 1.0).normalize();
            if (var6.lengthSqr() < 0.5) {
                var6 = Vec3.directionFromRotation(0.0F, var0.getYRot());
            }

            double var7 = Math.max(0.0, Math.min(1.0, var1.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)));
            if (!(var7 >= 1.0)) {
                double var9 = (1.0 - var7) / Math.max(1.0, Math.min(1.95, (double)var1.getBbWidth() * 0.84));
                if (var3 < 0.55) {
                    double var18 = var2 == Denji.Move.SLASH4 ? 0.475 : Math.min(0.17, 0.055 + (double)var5 * 0.007);
                    var1.setDeltaMovement(var6.scale((0.033 + var3 * 0.63) * var9).add(0.0, Math.max(var1.getDeltaMovement().y * 0.35, var18 * var9), 0.0));
                    var1.hurtMarked = true;
                } else {
                    double var11 = Math.min(1.0, (var3 * 0.44 + (double)var5 * 0.016 + (var0.isSprinting() ? 0.095 : 0.0)) * var9);
                    double var13 = 0.1 * var9 + var11 * 2.25;
                    double var15 = var11 * (var2 == Denji.Move.DIVE ? 0.86 : 0.58) + 0.1 * var9;
                    var1.setDeltaMovement(var6.scale(var13).add(0.0, var15, 0.0));
                    var1.hurtMarked = true;
                    if (var11 >= 0.41 && !(var1 instanceof Player)) {
                        ServerLevel var17 = var0.serverLevel();
                        ACTIVE.computeIfAbsent(var17, var0x -> new LinkedHashMap<>())
                            .put(var1.getUUID(), new Flight.Throw(var0.getUUID(), var1.getUUID(), var1.position(), var6, var11, var17.getGameTime()));
                    }
                }
            }
        }
    }

    static void follow(ServerPlayer p, LivingEntity v, Vec3 way, double power) {
        if (!(v instanceof Player)) {
            ACTIVE.computeIfAbsent(p.serverLevel(), x -> new LinkedHashMap<>())
                .put(v.getUUID(), new Flight.Throw(p.getUUID(), v.getUUID(), v.position(), way, power, p.serverLevel().getGameTime()));
        }
    }

    static void forget(LivingEntity e) {
        if (e.level() instanceof ServerLevel l && ACTIVE.get(l) != null) {
            ACTIVE.get(l).remove(e.getUUID());
        }
    }

    private static BlockHitResult trace(ServerLevel var0, LivingEntity var1, Vec3 var2, Vec3 var3) {
        return var0.clip(new ClipContext(var2, var2.add(var3), Block.COLLIDER, Fluid.NONE, var1));
    }

    private static Vec3 obstacle(ServerLevel var0, LivingEntity var1, Flight.Throw var2) {
        double var3 = (double)var1.getBbWidth() * 0.52 + 0.24;

        for (double var8 : new double[]{0.52, 0.1, 0.87}) {
            BlockHitResult var10 = trace(var0, var1, var1.getPosition(1.0F).add(0.0, (double)var1.getBbHeight() * var8, 0.0), var2.direction.scale(var3));
            if (var10.getType() == Type.BLOCK) {
                return var10.getLocation();
            }
        }

        return null;
    }

    @SubscribeEvent
    public static void unload(Unload var0) {
        if (var0.getLevel() instanceof ServerLevel var1) {
            ACTIVE.remove(var1);
        }
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent var0) {
        if (var0.phase == Phase.END && var0.level instanceof ServerLevel var1) {
            Destruction.work(var1);
            Map var12 = ACTIVE.get(var1);
            if (var12 != null && !var12.isEmpty()) {
                Iterator var3 = var12.values().iterator();
                ArrayList<Flight.Throw> var4 = new ArrayList<>();

                while (var3.hasNext()) {
                    Flight.Throw var5 = (Flight.Throw)var3.next();
                    long var6 = var1.getGameTime() - var5.launched;
                    if (var6 > 0L) {
                        Entity var8 = var1.getEntity(var5.victim);
                        if (var6 <= 26L && var8 instanceof LivingEntity) {
                            LivingEntity var9 = (LivingEntity)var8;
                            if (!var9.isRemoved() && !var9.isInWaterOrBubble() && !var9.isPassenger() && !(var9.distanceToSqr(var5.start) > 1600.0)) {
                                if (!var9.horizontalCollision && (var6 < 3L || !var9.onGround())) {
                                    if (var6 < 10L && (var6 & 1L) == 1L) {
                                        var1.sendParticles(ParticleTypes.SMOKE, var9.getX(), var9.getY(0.52), var9.getZ(), 2, 0.14, 0.2, 0.14, 0.026);
                                    }
                                } else {
                                    var3.remove();
                                    var4.add(var5);
                                }
                                continue;
                            }
                        }

                        var3.remove();
                    }
                }

                List<Flight.Throw> again = new ArrayList<>();

                for (Flight.Throw var14 : var4) {
                    Entity var16 = var1.getEntity(var14.victim);
                    if (var16 instanceof LivingEntity) {
                        LivingEntity var7 = (LivingEntity)var16;
                        var16 = var1.getEntity(var14.owner);
                        if (var16 instanceof ServerPlayer) {
                            ServerPlayer var15 = (ServerPlayer)var16;
                            if (var15.isAlive() && !var15.isSpectator() && !(var15.distanceToSqr(var7) > 1024.0)) {
                                Vec3 var18 = var7.horizontalCollision ? obstacle(var1, var7, var14) : null;
                                if (var18 != null) {
                                    Destruction.impact(var15, var18, var14.direction, var14.power);
                                    if (var14.power > 0.42 && Destruction.permitted(var15, var1)) {
                                        Vec3 mid = var7.position().add(0.0, (double)var7.getBbHeight() * 0.5, 0.0);
                                        int gone = 0;

                                        for (double far = 0.8; far <= 2.6; far += 0.9) {
                                            gone += Destruction.carve(
                                                var15,
                                                var1,
                                                mid.add(var14.direction.scale(far)),
                                                Math.max(1.35, (double)var7.getBbWidth()),
                                                1.1,
                                                var14.direction,
                                                false
                                            );
                                        }

                                        if (gone > 0) {
                                            var7.setDeltaMovement(var14.direction.scale(0.35 + var14.power * 1.15).add(0.0, 0.16, 0.0));
                                            var7.hurtMarked = true;
                                            again.add(
                                                new Flight.Throw(var14.owner, var14.victim, var14.start, var14.direction, var14.power * 0.7, var1.getGameTime())
                                            );
                                        }
                                    }

                                    if (var7.isAlive() && !var7.isAlliedTo(var15)) {
                                        int var10 = var7.invulnerableTime;
                                        if (var7.getLastHurtByMob() == var15) {
                                            var7.invulnerableTime = 0;
                                        }

                                        if (!var7.hurt(var15.damageSources().playerAttack(var15), (float)(3.0 + 5.0 * var14.power))) {
                                            var7.invulnerableTime = var10;
                                        }
                                    }
                                } else {
                                    if (var7 instanceof Rival rival && var7.onGround()) {
                                        rival.landed(var15);
                                        continue;
                                    }

                                    if (var7.onGround() && var14.power > 0.64 && var7.position().distanceToSqr(var14.start) > 5.0) {
                                        Vec3 var19 = new Vec3(0.0, -1.0, 0.0);
                                        BlockHitResult var11 = trace(var1, var7, var7.position().add(0.0, 0.18, 0.0), var19);
                                        if (var11.getType() == Type.BLOCK) {
                                            Destruction.impact(var15, var11.getLocation(), var19, var14.power * 0.65);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                for (Flight.Throw t : again) {
                    ACTIVE.get(var1).put(t.victim, t);
                }
            }
        }
    }

    private static record Throw(UUID owner, UUID victim, Vec3 start, Vec3 direction, double power, long launched) {
    }
}
