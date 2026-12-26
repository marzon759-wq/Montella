package com.krolasyon.beyblade.client.fx;

import com.krolasyon.beyblade.client.SpecialClashFx;
import com.krolasyon.beyblade.entity.BeybladeEntity;
import com.krolasyon.beyblade.entity.StadiumEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What flies out when metal meets metal, a wall or the floor. One method per kind of hit. */
public final class ImpactBursts {
    private static final float[] DUST = {0.86F, 0.80F, 0.71F};
    private static final float[] PALE = {0.95F, 0.93F, 0.89F};
    private static final float[] HOT = {1.0F, 0.72F, 0.25F};

    private ImpactBursts() {
    }

    private static double floor(BeybladeEntity e) {
        return e.onGround() ? e.getY() : ground(e, StadiumEntity.near(e), e.position());
    }

    /** Height of the surface under a point: the bowl inside a stadium, otherwise the first solid block below. */
    private static double ground(BeybladeEntity e, StadiumEntity st, Vec3 c) {
        if (st != null) {
            double r = Math.hypot(c.x - st.getX(), c.z - st.getZ());
            if (r < 13.3) {
                return st.getY() + StadiumEntity.surface(r);
            }
        }
        BlockPos.MutableBlockPos p = BlockPos.containing(c.x, c.y + 0.5, c.z).mutable();
        for (int i = 0; i < 40; i++) {
            VoxelShape s = e.level().getBlockState(p).getCollisionShape(e.level(), p);
            if (!s.isEmpty()) {
                return p.getY() + s.max(Direction.Axis.Y);
            }
            p.move(Direction.DOWN);
        }
        return c.y - 0.3;
    }

    private static float[] mix(float[] a, float[] b, float k) {
        return new float[]{Mth.lerp(k, a[0], b[0]), Mth.lerp(k, a[1], b[1]), Mth.lerp(k, a[2], b[2])};
    }

    /** A ring of dust rolling outwards over the ground. */
    public static void ring(StadiumEntity st, double floor, Vec3 c, double n, double speed, float size, int life) {
        RandomSource r = st != null ? st.level().random : RandomSource.create();
        int k = FxParticles.count(n);
        double off = r.nextDouble() * Math.PI;
        for (int i = 0; i < k; i++) {
            double a = off + Math.PI * 2.0 * (i + 0.6 * r.nextDouble()) / k;
            double s = speed * (0.75 + 0.45 * r.nextDouble());
            Vec3 d = new Vec3(Math.cos(a), 0.0, Math.sin(a));
            FxParticles.dust(
                st, floor, new Vec3(c.x, floor + 0.12, c.z).add(d.scale(0.35)), d.scale(s).add(0.0, 0.01 + 0.03 * r.nextDouble(), 0.0),
                size * 0.45F, size * (1.2F + 0.7F * r.nextFloat()), life, 0.62F, r.nextInt(3) == 0 ? PALE : DUST
            );
        }
    }

    /** Dust thrown up into the air above the hit. */
    public static void column(StadiumEntity st, double floor, Vec3 c, double n, double up, float size, int life) {
        RandomSource r = st != null ? st.level().random : RandomSource.create();
        int k = FxParticles.count(n);
        for (int i = 0; i < k; i++) {
            double a = r.nextDouble() * Math.PI * 2.0;
            double w = 0.05 + 0.08 * r.nextDouble();
            FxParticles.dust(
                st, floor, c.add(Math.cos(a) * 0.2, 0.05, Math.sin(a) * 0.2), new Vec3(Math.cos(a) * w, up * (0.35 + 0.9 * r.nextDouble()), Math.sin(a) * w),
                size * 0.4F, size * (0.9F + 0.6F * r.nextFloat()), life, 0.5F, PALE
            );
        }
    }

    public static void rocks(StadiumEntity st, double floor, Vec3 c, double n, double speed) {
        RandomSource r = st != null ? st.level().random : RandomSource.create();
        int k = FxParticles.count(n);
        for (int i = 0; i < k; i++) {
            double a = r.nextDouble() * Math.PI * 2.0;
            double s = speed * (0.4 + 0.8 * r.nextDouble());
            FxParticles.debris(
                st, floor, new Vec3(c.x, floor + 0.1, c.z), new Vec3(Math.cos(a) * s, 0.2 + 0.3 * r.nextDouble() * (1.0 + speed), Math.sin(a) * s),
                0.05F + 0.11F * r.nextFloat() * r.nextFloat(), 30 + r.nextInt(26)
            );
        }
    }

    /**
     * Two beys meeting. The rims grind past each other at the contact point, so most sparks leave along the tangent,
     * in the direction each rim is turning; the rest fan out. Dust is pushed over the floor by the pressure wave.
     */
    public static void clash(BeybladeEntity e, BeybladeEntity o, boolean heavy) {
        Vec3 c = new Vec3(e.clashX, e.clashY, e.clashZ);
        if (!FxParticles.visible(c)) {
            return;
        }
        RandomSource r = e.level().random;
        StadiumEntity st = StadiumEntity.near(e);
        double fl = floor(e);
        Vec3 n = new Vec3(e.clashNX, 0.0, e.clashNZ);
        Vec3 t = new Vec3(-n.z, 0.0, n.x);
        float[] ca = SpecialClashFx.color(e);
        float[] cb = SpecialClashFx.color(o);
        int k = FxParticles.count(heavy ? 95 : 34);
        double power = heavy ? 1.0 : 0.6;
        for (int i = 0; i < k; i++) {
            boolean mine = i % 2 == 0;
            Vec3 d;
            if (i % 5 < 3) {
                double way = mine ? e.spinDir() : -o.spinDir();
                d = t.scale(way * (0.75 + 0.5 * r.nextDouble())).add(n.scale((r.nextDouble() - 0.5) * 0.55)).add(0.0, 0.05 + 0.5 * r.nextDouble(), 0.0);
            } else {
                double a = r.nextDouble() * Math.PI * 2.0;
                d = new Vec3(Math.cos(a), 0.1 + 0.9 * r.nextDouble(), Math.sin(a));
            }
            double s = power * (0.16 + 0.42 * r.nextDouble());
            float[] col = r.nextInt(3) == 0 ? mix(mine ? ca : cb, HOT, 0.25F) : HOT;
            FxParticles.spark(st, fl, c, d.scale(s), heavy ? 0.075F : 0.05F, heavy ? 17 : 11, col);
        }
        ring(st, fl, c, heavy ? 30 : 9, heavy ? 0.42 : 0.17, heavy ? 1.15F : 0.6F, heavy ? 30 : 18);
        column(st, fl, c.subtract(0.0, 0.2, 0.0), heavy ? 10 : 3, heavy ? 0.17 : 0.08, heavy ? 0.95F : 0.5F, heavy ? 32 : 18);
        if (heavy) {
            rocks(st, fl, c, 16, 0.24);
        }
    }

    public static void land(BeybladeEntity e) {
        if (FxParticles.visible(e.position())) {
            StadiumEntity st = StadiumEntity.near(e);
            ring(st, e.getY(), e.position(), 16, 0.24, 0.75F, 24);
            sparks(e, st, e.position().add(0.0, 0.08, 0.0), 14, 0.26);
        }
    }

    public static void wall(BeybladeEntity e) {
        if (FxParticles.visible(e.position())) {
            StadiumEntity st = StadiumEntity.near(e);
            Vec3 out = st == null ? Vec3.ZERO : e.position().subtract(st.position()).multiply(1.0, 0.0, 1.0).normalize();
            Vec3 p = e.position().add(out.scale(0.45)).add(0.0, 0.3, 0.0);
            sparks(e, st, p, 26, 0.34);
            column(st, floor(e), p, 5, 0.08, 0.6F, 20);
        }
    }

    public static void grind(BeybladeEntity e) {
        if (FxParticles.visible(e.position())) {
            StadiumEntity st = StadiumEntity.near(e);
            BeybladeEntity o = null;
            double best = 2.4;
            for (BeybladeEntity b : e.level().getEntitiesOfClass(BeybladeEntity.class, e.getBoundingBox().inflate(1.0), x -> x != e)) {
                if (b.distanceToSqr(e) < best) {
                    best = b.distanceToSqr(e);
                    o = b;
                }
            }
            if (o != null) {
                Vec3 n = o.position().subtract(e.position()).multiply(1.0, 0.0, 1.0).normalize();
                Vec3 c = e.position().add(n.scale(0.45)).add(0.0, 0.38, 0.0);
                Vec3 t = new Vec3(-n.z, 0.0, n.x);
                RandomSource r = e.level().random;
                for (int i = FxParticles.count(9); i > 0; i--) {
                    double way = i % 2 == 0 ? e.spinDir() : -o.spinDir();
                    Vec3 d = t.scale(way).add(n.scale((r.nextDouble() - 0.5) * 0.4)).add(0.0, 0.1 + 0.4 * r.nextDouble(), 0.0);
                    FxParticles.spark(st, floor(e), c, d.scale(0.14 + 0.26 * r.nextDouble()), 0.045F, 10, HOT);
                }
            }
        }
    }

    /** The really big hits: finishers, dives and colliding special moves. */
    public static void blast(BeybladeEntity e, Vec3 c, float k) {
        if (FxParticles.visible(c)) {
            StadiumEntity st = StadiumEntity.near(e);
            double fl = ground(e, st, c);
            c = new Vec3(c.x, Math.min(c.y, fl + 0.6), c.z);
            ring(st, fl, c, 46 * k, 0.62 * k, 1.7F * k, 40);
            ring(st, fl, c, 24 * k, 0.32 * k, 1.5F * k, 48);
            column(st, fl, c, 22 * k, 0.32 * k, 1.6F * k, 46);
            rocks(st, fl, c, 34 * k, 0.36 * k);
            sparks(e, st, c, 80 * k, 0.55);
        }
    }

    private static void sparks(BeybladeEntity e, StadiumEntity st, Vec3 c, double n, double speed) {
        RandomSource r = e.level().random;
        float[] own = SpecialClashFx.color(e);
        for (int i = FxParticles.count(n); i > 0; i--) {
            double a = r.nextDouble() * Math.PI * 2.0;
            Vec3 d = new Vec3(Math.cos(a), 0.15 + 0.9 * r.nextDouble(), Math.sin(a)).scale(speed * (0.3 + 0.8 * r.nextDouble()));
            FxParticles.spark(st, floor(e), c, d, 0.055F, 14, i % 3 == 0 ? mix(own, HOT, 0.25F) : HOT);
        }
    }

    /** Dust kicked up behind a fast bey. */
    public static void trail(BeybladeEntity e) {
        double vx = e.getX() - e.xo;
        double vz = e.getZ() - e.zo;
        double sp = Math.sqrt(vx * vx + vz * vz);
        if (e.getState() == 0 && e.onGround() && sp > 0.15 && FxParticles.visible(e.position())) {
            RandomSource r = e.level().random;
            if (r.nextDouble() < Math.min(1.0, sp * 2.2)) {
                FxParticles.dust(
                    StadiumEntity.near(e), e.getY(), e.position().add(-vx, 0.1, -vz),
                    new Vec3(-vx * 0.12 + (r.nextDouble() - 0.5) * 0.05, 0.012, -vz * 0.12 + (r.nextDouble() - 0.5) * 0.05),
                    0.2F, 0.45F + (float)Math.min(0.7, sp), 16, 0.38F, DUST
                );
            }
        }
    }
}
