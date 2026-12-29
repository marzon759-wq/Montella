package dev.rev.denji;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;

final class Signature {
    final int form;
    final Vec3 origin;
    final Vec3 dir;
    final double limit;
    boolean riposte;
    boolean refunded;
    private final Map<Integer, Integer> struck = new HashMap<>();

    static int cooldown(int var0) {
        return switch (var0) {
            case 11, 12 -> 52;
            default -> 82;
            case 14, 19, 20 -> 68;
            case 16, 17, 22 -> 100;
            case 18, 23, 24 -> 134;
        };
    }

    static int contact(int var0) {
        return switch (var0) {
            case 11, 15, 19, 21 -> 6;
            default -> 10;
            case 13 -> 12;
            case 17, 23 -> 14;
            case 18 -> 15;
            case 20 -> 5;
            case 22 -> 8;
            case 24 -> 9;
        };
    }

    static double range(int var0) {
        return switch (var0) {
            case 11 -> 3.4;
            case 12 -> 4.5;
            case 13 -> 14.0;
            case 14 -> 8.0;
            case 15 -> 7.5;
            case 16 -> 7.0;
            case 17 -> 10.0;
            case 18 -> 12.0;
            case 19 -> 11.0;
            case 20 -> 6.0;
            case 21 -> 4.8;
            case 22 -> 15.0;
            case 23 -> 17.0;
            case 24 -> 18.0;
            default -> 0.0;
        };
    }

    static boolean lane(int var0) {
        return var0 == 13 || var0 == 14 || var0 == 17 || var0 == 18 || var0 == 19 || var0 >= 22;
    }

    static double stop(LivingEntity var0, Vec3 var1, Vec3 var2, double var3) {
        Vec3 var5 = var1.add(0.0, 1.0, 0.0);
        BlockHitResult var6 = var0.level().clip(new ClipContext(var5, var5.add(var2.scale(var3)), Block.COLLIDER, Fluid.NONE, var0));
        return var6.getType() == Type.MISS ? var3 : var5.distanceTo(var6.getLocation());
    }

    Signature(LivingEntity var1, int var2, Vec3 var3) {
        this.form = var2;
        this.origin = var1.position();
        this.dir = var3.normalize();
        this.limit = lane(var2) ? stop(var1, this.origin, this.dir, range(var2)) : range(var2);
        float var4 = (float)Math.toDegrees(Math.atan2(-this.dir.x, this.dir.z));
        Denji.NET
            .send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> var1), new Signature.Anchor(var1.getId(), var2, this.origin, var4, (float)this.limit)
            );
    }

    boolean brace(LivingEntity var1, LivingEntity var2, int var3) {
        if (this.form == 12
            && !this.riposte
            && var3 <= 8
            && !(var1.distanceToSqr(var2) > 25.0)
            && !(var2.position().subtract(var1.position()).dot(this.dir) < 0.0)) {
            this.riposte = true;
            Denji.effect(var1, var2.getId(), var1.position().add(0.0, 1.15, 0.0).add(this.dir.scale(0.62)), this.dir, 5);
            var1.playSound(Ichigo.sound(12, "deflect"), 0.85F, 1.15F);
            return true;
        } else {
            return false;
        }
    }

    static boolean dodge(int var0, int var1) {
        return var0 == 14 && var1 >= 5 && var1 <= 8 || var0 == 20 && (var1 == 3 || var1 == 9 || var1 == 15);
    }

    void step(LivingEntity var1, int var2) {
        if (!var1.horizontalCollision && !var1.isPassenger() && !var1.isInWaterOrBubble()) {
            double var3 = switch (this.form) {
                case 11 -> var2 == 3 ? 0.31 : 0.0;
                case 14 -> {
                    if (var2 >= 5 && var2 <= 8) {
                        yield Math.min(1.28, Math.max(0.0, this.limit - 0.55 - var1.position().subtract(this.origin).dot(this.dir)));
                    }

                    yield 0.0;
                }
                case 20 -> {
                    if (var2 != 3 && var2 != 9 && var2 != 15) {
                        yield 0.0;
                    }

                    yield 0.69;
                }
                case 21 -> var2 == 14 ? 0.38 : 0.0;
                default -> 0.0;
            };
            if (var3 > 0.0) {
                var1.setDeltaMovement(this.dir.scale(var3).add(0.0, Math.min(0.02, var1.getDeltaMovement().y), 0.0));
                var1.hasImpulse = true;
                var1.hurtMarked = true;
            }
        }
    }

    private static Signature.Beat arc(int var0, float var1, double var2, double var4, double var6) {
        return new Signature.Beat(var0, var1, var2, var4, var6, 0.0, 0.0, 0.0);
    }

    private Signature.Beat ray(int var1, float var2, double var3, double var5, double var7, double var9) {
        return var5 > this.limit ? null : new Signature.Beat(var1, var2, var3, this.limit + var9 + 1.0, -1.0, var5, Math.min(this.limit, var7), var9);
    }

    Signature.Beat beat(int var1) {
        return switch (this.form) {
            case 11 -> var1 == 6 ? arc(1, 7.0F, 0.07, 3.0, 0.32) : (var1 == 12 ? arc(2, 11.0F, 0.99, 3.4, 0.15) : null);
            case 12 -> var1 == 10 ? arc(1, this.riposte ? 27.0F : 13.0F, this.riposte ? 1.44 : 0.55, 4.5, -0.26) : null;
            case 13 -> var1 >= 12 && var1 < 20 ? this.ray(1, 21.0F, 0.83, (double)(var1 - 12) * 1.75, (double)(var1 - 11) * 1.75, 1.13) : null;
            case 14 -> var1 == 10 ? this.ray(1, 20.0F, 0.55, 0.0, 8.0, 1.47) : null;
            case 15 -> var1 == 6 ? arc(1, 4.0F, 0.0, 7.5, 0.48) : (var1 == 14 ? arc(2, 18.0F, 1.0, 4.8, 0.04) : null);
            case 16 -> var1 >= 10 && var1 <= 16 ? arc(1, 18.0F, 1.47, (double)(var1 - 9), -1.0) : null;
            case 17 -> var1 == 14 ? this.ray(1, 27.0F, 1.72, 0.0, 10.0, 0.77) : null;
            case 18 -> var1 == 15 ? this.ray(1, 15.0F, 0.01, 0.0, 12.0, 2.5) : (var1 == 20 ? this.ray(2, 12.0F, 0.77, 0.0, 12.0, 1.3) : null);
            case 19 -> var1 >= 6 && var1 < 12
            ? this.ray(1, 9.0F, 0.15, this.limit * (double)(var1 - 6) / 6.0, this.limit * (double)(var1 - 5) / 6.0, 1.3)
            : (var1 >= 12 && var1 < 18 ? this.ray(2, 11.0F, 0.43, this.limit * (double)(17 - var1) / 6.0, this.limit * (double)(18 - var1) / 6.0, 1.3) : null);
            case 20 -> var1 != 5 && var1 != 11 && var1 != 17
            ? null
            : arc(var1, var1 == 17 ? 11.0F : 6.0F, var1 == 17 ? 0.87 : 0.06, var1 == 17 ? 4.6 : 3.6, var1 == 17 ? 0.62 : 0.07);
            case 21 -> var1 != 6 && var1 != 11 && var1 != 17
            ? null
            : arc(var1, var1 == 17 ? 13.0F : 6.0F, var1 == 17 ? 1.06 : 0.03, var1 == 17 ? 4.8 : 3.9, var1 == 17 ? 0.29 : -0.18);
            case 22 -> var1 == 8 ? this.ray(1, 13.0F, 0.04, 0.0, 15.0, 1.0) : (var1 == 15 ? arc(2, 16.0F, 1.15, 5.2, -0.13) : null);
            case 23 -> var1 >= 14 && var1 < 21
            ? this.ray(1, 29.0F, 1.59, (double)(var1 - 14) * 2.5, (double)(var1 - 13) * 2.5, 0.73 + 0.21 * (double)(var1 - 14))
            : null;
            case 24 -> var1 >= 9 && var1 < 23
            ? this.ray(
                var1 < 16 ? 1 : 2, var1 < 16 ? 12.0F : 16.0F, var1 < 16 ? 0.13 : 1.23, (double)((var1 - 9) % 7) * 2.6, (double)((var1 - 9) % 7 + 1) * 2.6, 1.68
            )
            : null;
            default -> null;
        };
    }

    boolean touches(LivingEntity var1, LivingEntity var2, Signature.Beat var3) {
        if (var3 != null && this.struck.getOrDefault(var2.getId(), -1) != var3.id && var2.isAlive() && var1.hasLineOfSight(var2)) {
            if (var3.width > 0.0) {
                Vec3 var4 = this.origin.add(0.0, 1.0, 0.0);
                double var5 = stop(var1, this.origin, this.dir, var3.to);
                if (var5 < 0.1 || var5 < var3.from) {
                    return false;
                }

                AABB var7 = var2.getBoundingBox().inflate(var3.width, this.form == 13 ? 0.35 : var3.width, var3.width);
                Vec3 var8 = var4.add(this.dir.scale(var3.from));
                if (!var7.contains(var8) && var7.clip(var8, var4.add(this.dir.scale(var5))).isEmpty()) {
                    return false;
                }
            } else {
                Vec3 var9 = var2.position().subtract(var1.position());
                if (var9.lengthSqr() > var3.reach * var3.reach) {
                    return false;
                }

                Vec3 var10 = var9.multiply(1.0, 0.0, 1.0);
                if (var10.lengthSqr() > 0.05 && var10.normalize().dot(this.dir) < var3.cone) {
                    return false;
                }
            }

            this.struck.put(var2.getId(), var3.id);
            return true;
        } else {
            return false;
        }
    }

    void after(LivingEntity var1, LivingEntity var2, Signature.Beat var3) {
        if (var2.isAlive() && !var2.isPassenger()) {
            double var4 = 1.0 - Math.min(1.0, var2.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            if (!(var4 < 0.01)) {
                if ((this.form == 15 || this.form == 18) && var3.id == 1) {
                    Vec3 var7 = var1.position().subtract(var2.position()).multiply(1.0, 0.0, 1.0);
                    double var8 = Math.min(this.form == 15 ? 1.32 : 0.47, Math.max(0.0, var7.length() - 1.5) * 0.27);
                    var2.setDeltaMovement(var7.normalize().scale(var4 * var8).add(0.0, 0.18 * var4, 0.0));
                } else if (this.form == 11 && var3.id == 1) {
                    var2.setDeltaMovement(this.dir.scale(0.035).add(0.0, 0.43 * var4, 0.0));
                } else if (this.form == 13) {
                    var2.setDeltaMovement(var2.getDeltaMovement().multiply(0.48, 0.0, 0.48).add(0.0, 0.73 * var4, 0.0));
                } else if (this.form == 16) {
                    var2.setDeltaMovement(
                        var2.position().subtract(var1.position()).multiply(1.0, 0.0, 1.0).normalize().scale(1.14 * var4).add(0.0, 0.35 * var4, 0.0)
                    );
                } else if (this.form == 21 && var3.id != 17) {
                    var2.setDeltaMovement(this.dir.scale(0.02).add(0.0, 0.1, 0.0));
                } else {
                    if (this.form != 17 || !(var2 instanceof Rival var6)) {
                        return;
                    }

                    var6.stagger(9);
                }

                var2.hurtMarked = true;
                var2.hasImpulse = true;
            }
        }
    }

    static record Anchor(int id, int form, Vec3 origin, float yaw, float limit) {
        void write(FriendlyByteBuf var1) {
            var1.writeVarInt(this.id);
            var1.writeByte(this.form);
            var1.writeDouble(this.origin.x);
            var1.writeDouble(this.origin.y);
            var1.writeDouble(this.origin.z);
            var1.writeFloat(this.yaw);
            var1.writeFloat(this.limit);
        }

        static Signature.Anchor read(FriendlyByteBuf var0) {
            return new Signature.Anchor(
                var0.readVarInt(),
                var0.readUnsignedByte(),
                new Vec3(var0.readDouble(), var0.readDouble(), var0.readDouble()),
                var0.readFloat(),
                var0.readFloat()
            );
        }

        static void accept(Signature.Anchor var0, Supplier<Context> var1) {
            Context var2 = var1.get();
            var2.enqueueWork(() -> ArtFX.receive(var0));
            var2.setPacketHandled(true);
        }
    }

    static record Beat(int id, float damage, double force, double reach, double cone, double from, double to, double width) {
    }
}
