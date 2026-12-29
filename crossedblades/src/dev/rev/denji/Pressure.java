package dev.rev.denji;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

final class Pressure {
    static final int PUSH = 0;
    static final int UP = 1;
    static final int IN = 2;
    static final int SPIN = 3;
    static final int DOWN = 4;
    static final int HOLD = 5;

    private Pressure() {
    }

    static Pressure.Pulse pulse(int var0, int var1) {
        if (var1 >= 9 && var1 <= 19) {
            return switch (var0) {
                case 11 -> var1 == 12 ? new Pressure.Pulse(0.0, 3.5, 8.0F, 0.85, 0) : null;
                case 12 -> var1 == 12 ? new Pressure.Pulse(0.0, 5.0, 10.0F, 1.32, 0) : null;
                case 13 -> var1 == 12 ? new Pressure.Pulse(0.0, 5.7, 12.0F, 0.08, 1) : null;
                case 14 -> var1 == 12 ? new Pressure.Pulse(0.0, 4.5, 6.0F, 0.0, 5) : (var1 == 16 ? new Pressure.Pulse(0.0, 6.0, 9.0F, 1.04, 0) : null);
                case 15 -> var1 == 12 ? new Pressure.Pulse(0.0, 4.4, 14.0F, 0.13, 2) : null;
                case 16 -> var1 == 12 ? new Pressure.Pulse(0.0, 7.6, 13.0F, 1.58, 0) : null;
                case 17 -> var1 == 12 ? new Pressure.Pulse(0.0, 3.8, 19.0F, 0.12, 4) : null;
                case 18 -> var1 == 12 ? new Pressure.Pulse(0.0, 7.3, 6.0F, 0.0, 2) : (var1 == 19 ? new Pressure.Pulse(0.0, 4.5, 10.0F, 0.0, 4) : null);
                case 19 -> var1 == 12 ? new Pressure.Pulse(0.0, 5.3, 10.0F, 0.64, 0) : null;
                case 20 -> var1 != 9 && var1 != 12
                ? (var1 == 16 ? new Pressure.Pulse(0.0, 5.8, 8.0F, 0.84, 0) : null)
                : new Pressure.Pulse(0.0, var1 == 9 ? 3.6 : 4.7, 4.0F, 0.0, 5);
                case 21 -> var1 == 12 ? new Pressure.Pulse(0.0, 3.65, 12.0F, 0.08, 1) : (var1 == 16 ? new Pressure.Pulse(3.65, 7.25, 13.0F, 1.06, 0) : null);
                case 22 -> var1 == 12 ? new Pressure.Pulse(0.0, 6.0, 14.0F, 0.0, 3) : null;
                case 23 -> var1 == 12 ? new Pressure.Pulse(0.0, 6.4, 13.0F, 1.27, 0) : null;
                case 24 -> var1 == 12 ? new Pressure.Pulse(0.0, 6.6, 7.0F, 0.03, 1) : (var1 == 18 ? new Pressure.Pulse(0.0, 6.6, 11.0F, 0.03, 4) : null);
                default -> null;
            };
        } else {
            return null;
        }
    }

    static float damage(int var0, Pressure.Pulse var1, double var2) {
        return var1.damage + (float)(var0 == 23 && var2 <= 2.8 ? 8 : 0);
    }

    static void apply(LivingEntity var0, LivingEntity var1, Pressure.Pulse var2) {
        if (var2.kind != 0 && !var1.isPassenger() && var1.isAlive()) {
            double var3 = 1.0 - Math.min(1.0, var1.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            if (!(var3 < 0.01)) {
                Vec3 var5 = var1.position().subtract(var0.position()).multiply(1.0, 0.0, 1.0);
                Vec3 var6 = var5.normalize();

                Vec3 var7 = switch (var2.kind) {
                    case 1 -> var6.scale(0.08).add(0.0, 0.74, 0.0);
                    case 2 -> var6.scale(-Math.min(1.31, Math.max(0.0, var5.length() - 1.35) * 0.305)).add(0.0, 0.16, 0.0);
                    case 3 -> new Vec3(-var6.z, 0.42, var6.x).scale(1.13);
                    case 4 -> new Vec3(0.0, -1.18, 0.0);
                    default -> new Vec3(0.0, 0.085, 0.0);
                };
                var1.setDeltaMovement(var7.scale(var3));
                var1.hasImpulse = true;
                var1.hurtMarked = true;
            }
        }
    }

    static record Pulse(double inner, double outer, float damage, double force, int kind) {
        boolean contains(double var1) {
            return var1 >= this.inner && var1 <= this.outer;
        }
    }
}
