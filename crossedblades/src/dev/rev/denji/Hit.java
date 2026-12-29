package dev.rev.denji;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class Hit {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final int INK = 460298;

    private Hit() {
    }

    static float near(Vec3 at) {
        double d = MC.gameRenderer.getMainCamera().getPosition().distanceTo(at);
        return (MC.options.getCameraType().isFirstPerson() ? 0.72F : 1.0F) * (float)Mth.clamp(d / 3.6, 0.3, 1.0);
    }

    static int rim(int f) {
        if (Sung.rig(f)) {
            return Sung.color(f);
        } else if (Jin.is(f)) {
            return Jin.color(f);
        } else {
            return switch (f) {
                case 1 -> 13226714;
                case 2, 3 -> 13636620;
                default -> Luffy.is(f) ? LuffyFX.tone(f).glow() : (f >= 41 ? 10114559 : 16777215);
                case 11 -> 14082796;
                case 12 -> 11062527;
                case 13, 21 -> 5220607;
                case 14, 24 -> 16717350;
                case 15 -> 15209480;
                case 16 -> 16715824;
                case 17 -> 12573951;
                case 18 -> 5587838;
                case 19 -> 15209516;
                case 20 -> 3111935;
                case 22 -> 16724772;
                case 23 -> 9425151;
                case 31 -> 7128314;
                case 32 -> 12803327;
                case 33 -> 16738952;
            };
        }
    }

    private static boolean saw(int f) {
        return f == 2 || f == 3;
    }

    private static boolean fist(int f) {
        return f == 1 || f == 11 || f == 45 || Luffy.is(f);
    }

    static void stroke(CineFX.Brush b, Vec3 p, Vec3 q, double belly, float w, int c, float a) {
        Vec3 m = p.lerp(q, belly);
        Vec3 s = q.subtract(p).cross(m.subtract(b.eye));
        if (!(a < 0.01F) && !(w < 0.002F) && !(s.lengthSqr() < 1.0E-9)) {
            s = s.normalize().scale((double)w);
            b.solid(p, m.add(s), q, m.subtract(s), c, a);
        }
    }

    static void star(Vec3 at, Vec3 way, float size, int life, int teeth, int rim) {
        float s = size * near(at);
        int seed = CineFX.R.nextInt(5000);
        CineFX.add(
            life,
            (b, t) -> {
                Vec3 x = new Vec3(b.right);
                Vec3 y = new Vec3(b.up);
                double lean = Math.atan2(way.dot(y), way.dot(x));
                float grow = IchigoFX.ease((t + 0.7F) / 1.8F);
                float open = IchigoFX.sat((t - 1.1F) / ((float)life - 1.1F));
                float a = IchigoFX.sat(((float)life - t) / 1.6F);
                boolean flip = t >= 1.0F && t < 2.1F;

                for (int coat = 0; coat < 3; coat++) {
                    int c = coat == 0 ? 460298 : (coat == 1 ? rim : 16777215);
                    if (flip && coat == 2) {
                        c = 460298;
                    }

                    if (flip && coat == 0) {
                        c = 16777215;
                    }

                    for (int i = 0; i < teeth; i++) {
                        double an = lean + ((double)i + 0.7 * (double)IchigoFX.hash(seed + i)) * Math.PI * 2.0 / (double)teeth;
                        double with = Math.max(0.0, Math.cos(an - lean));
                        double far = (double)s
                            * (0.42 + 0.55 * (double)IchigoFX.hash(seed + i * 7 + 1))
                            * (1.0 + 1.25 * with * with * with)
                            * (double)grow
                            * (coat == 0 ? 1.12 : (coat == 1 ? 1.0 : 0.86));
                        Vec3 d = x.scale(Math.cos(an)).add(y.scale(Math.sin(an)));
                        double in = far * (double)open * 0.96;
                        float w = s
                            * (0.055F + 0.075F * IchigoFX.hash(seed + i * 3))
                            * (1.0F - 0.85F * open)
                            * (coat == 0 ? 1.75F : (coat == 1 ? 1.25F : 0.72F));
                        stroke(b, at.add(d.scale(in)), at.add(d.scale(far)), open > 0.0F ? 0.35 : 0.12, w, c, a);
                    }
                }
            }
        );
    }

    static void lines(Vec3 at, Vec3 way, float size, int count, int rim) {
        if (!(way.lengthSqr() < 0.001)) {
            Vec3 n = way.normalize();
            Vec3 x = (Math.abs(n.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : n.cross(new Vec3(0.0, 1.0, 0.0))).normalize();
            Vec3 y = x.cross(n);
            float s = size * near(at);
            int seed = CineFX.R.nextInt(5000);
            int m = Math.max(3, CineFX.amount((double)count));
            CineFX.add(8, (b, t) -> {
                for (int i = 0; i < m; i++) {
                    float k = t - 1.6F * IchigoFX.hash(seed + i * 5);
                    if (!(k < 0.0F) && !(k > 6.0F)) {
                        double an = (double)i * 2.4 + (double)seed;
                        double r = (double)s * (0.25 + 0.6 * (double)IchigoFX.hash(seed + i));
                        double go = (double)s * (0.2 + 0.62 * (double)k);
                        Vec3 p = at.add(x.scale(Math.cos(an) * r)).add(y.scale(Math.sin(an) * r)).add(n.scale(go));
                        Vec3 q = p.add(n.scale((double)s * (1.1 + 1.3 * (double)IchigoFX.hash(seed + i * 3)) * (double)(1.0F - k / 7.0F)));
                        float w = 0.028F * s * (1.0F - k / 6.5F);
                        stroke(b, p, q, 0.3, w * 2.0F, 460298, 0.85F);
                        stroke(b, p, q, 0.3, w, i % 4 == 0 ? rim : 16777215, 1.0F);
                    }
                }
            });
        }
    }

    static void cut(Vec3 at, Vec3 dir, float len, float w, int rim, boolean dark, float wait) {
        Vec3 d = dir.normalize();
        float s = near(at);
        float l = len * s;
        int life = 9 + Mth.ceil(wait);
        CineFX.add(life, (b, t0) -> {
            float t = t0 - wait;
            if (!(t < 0.0F)) {
                float in = IchigoFX.ease((t + 0.5F) / 1.6F);
                float thin = 1.0F - IchigoFX.sat((t - 1.2F) / 6.6F);
                Vec3 p = at.subtract(d.scale((double)l * 0.5));
                Vec3 q = p.add(d.scale((double)(l * in)));
                p = p.lerp(q, 0.42 * (double)(1.0F - thin));
                float k = w * s * thin * thin;
                stroke(b, p, q, 0.5, k * 2.5F, 460298, 1.0F);
                stroke(b, p, q, 0.5, k * 1.75F, rim, 1.0F);
                stroke(b, p, q, 0.5, k, dark ? 460298 : 16777215, 1.0F);
                if (dark) {
                    stroke(b, p, q, 0.5, k * 0.3F, 16777215, 1.0F);
                }
            }
        });
    }

    static void drops(Vec3 at, Vec3 way, float power, int count, int color, int dark) {
        int n = CineFX.amount((double)count);
        int seed = CineFX.R.nextInt(5000);
        Vec3 w = way.lengthSqr() < 0.001 ? new Vec3(0.0, 1.0, 0.0) : way.normalize();
        float s = near(at);
        Vec3[] v = new Vec3[n];

        for (int i = 0; i < n; i++) {
            v[i] = w.scale(0.12 + 0.3 * CineFX.R.nextDouble()).add(CineFX.ball().scale(0.17)).add(0.0, 0.08, 0.0).scale((double)(power * s));
        }

        CineFX.add(16, (b, t) -> {
            for (int ix = 0; ix < n; ix++) {
                float end = 9.0F + 7.0F * IchigoFX.hash(seed + ix);
                if (!(t > end)) {
                    Vec3 p = at.add(v[ix].scale((double)t)).add(0.0, -0.019 * (double)t * (double)t, 0.0);
                    Vec3 u = v[ix].add(0.0, -0.038 * (double)t, 0.0);
                    float k = (0.022F + 0.05F * IchigoFX.hash(seed + ix * 3)) * s * (1.0F - t / end);
                    stroke(b, p.subtract(u.scale(1.7)), p.add(u.scale(0.25)), 0.82, k, ix % 3 == 0 ? dark : color, 1.0F);
                }
            }
        });
    }

    private static void chips(Vec3 at, Vec3 way, int count, int color) {
        for (int i = 0; i < CineFX.amount((double)count); i++) {
            CineFX.spark(
                at,
                way.normalize().scale(0.2 + 0.35 * CineFX.R.nextDouble()).add(CineFX.ball().scale(0.24)),
                0.022F,
                1.9F,
                5 + CineFX.R.nextInt(5),
                i % 3 == 0 ? 16777215 : color,
                0.03F
            );
        }
    }

    private static void ring(Vec3 at, Vec3 n, float r, int life, int rim) {
        float s = near(at) * r;
        CineFX.add(life, (b, t) -> {
            float k = IchigoFX.ease(t / (float)life);
            float a = 1.0F - t / (float)life;
            b.disc(CineFX.RING, at, n, s * (0.25F + 0.75F * k), 0.0F, 16777215, a * 0.6F);
            b.disc(CineFX.RING, at.add(n.scale(0.35 * (double)s * (double)k)), n, s * (0.2F + 0.55F * k), 1.0F, rim, a * 0.5F);
        });
    }

    static void blow(Vec3 at, Vec3 dir, int power, int f) {
        if (Sung.rig(f)) {
            SungFX.blow(at, dir, power, f);
        } else if (Jin.is(f)) {
            JinFX.blow(at, dir, power, f);
        } else if (Cinema.mine() == null && power != 4) {
            Vec3 way = dir.lengthSqr() < 0.001 ? new Vec3(0.0, 1.0, 0.0) : dir.normalize();
            Vec3 flat = way.multiply(1.0, 0.0, 1.0);
            flat = flat.lengthSqr() < 0.001 ? new Vec3(0.0, 0.0, 1.0) : flat.normalize();
            Vec3 side = new Vec3(-flat.z, 0.0, flat.x);
            int rim = rim(f);
            boolean close = MC.player != null && MC.player.position().distanceToSqr(at) < 144.0;
            if (power == 5) {
                meet(at, way, side, f, rim);
                if (close) {
                    Cinema.quake(0.4F, 6);
                }
            } else {
                float p = power == 3 ? 1.0F : (power == 2 ? 0.6F : 0.4F);
                double a = CineFX.R.nextDouble() * 1.3 - 0.65 + (CineFX.R.nextBoolean() ? 0.5 : -0.5);
                Vec3 slant = side.scale(Math.cos(a)).add(0.0, Math.sin(a), 0.0).add(flat.scale(0.25));
                if (Luffy.is(f)) {
                    if (power >= 2) {
                        lines(at, way, 0.9F + p, power == 3 ? 16 : 8, rim);
                    }

                    if (power == 3 && close) {
                        Cinema.quake(0.6F, 8);
                    }
                } else {
                    if (saw(f)) {
                        for (int i = -1; i <= 1; i++) {
                            cut(
                                at.add(0.0, (double)i * 0.17 * (double)p, 0.0).add(side.scale((double)i * 0.1)),
                                slant.add(CineFX.ball().scale(0.16)),
                                (1.5F + 2.2F * p) * (i == 0 ? 1.0F : 0.72F),
                                0.05F + 0.05F * p,
                                12849162,
                                i != 0,
                                0.35F * (float)(i + 1)
                            );
                        }

                        drops(at, way, 0.8F + 0.7F * p, (int)(8.0F + 22.0F * p), 11537416, 5899524);
                        chips(at, slant, (int)(3.0F + 7.0F * p), 16747068);
                    } else if (fist(f)) {
                        ring(at, flat, 0.8F + 1.5F * p, 6 + (int)(4.0F * p), rim);
                    } else if (f >= 41) {
                        cut(at, slant, 3.0F + 5.0F * p, 0.022F + 0.022F * p, rim, false, 0.0F);
                        if (power >= 2) {
                            cut(at, side.scale(Math.sin(a)).add(0.0, -Math.cos(a), 0.0), 2.0F + 3.5F * p, 0.02F + 0.015F * p, rim, true, 1.4F);
                        }

                        if (power == 3) {
                            CineArt.shatter(at, 0.8F * near(at), 14, IchigoFX.ink(f));
                        }
                    } else {
                        boolean dark = f == 14 || f == 15 || f == 18 || f == 19 || f == 20 || f == 24;
                        cut(at, slant, 1.7F + 3.4F * p, 0.05F + 0.055F * p, rim, dark, 0.0F);
                        if (power >= 2) {
                            cut(at, side.scale(Math.cos(a)).add(0.0, -Math.sin(a), 0.0), 1.3F + 2.4F * p, 0.035F + 0.04F * p, rim, dark, 1.2F);
                        }

                        drops(at, way, 0.6F + 0.5F * p, (int)(3.0F + 10.0F * p), dark ? 460298 : rim, 460298);
                    }

                    star(at, way, 0.45F + 1.05F * p, power == 3 ? 6 : 4, power == 3 ? 17 : 11, rim);
                    if (power >= 2) {
                        lines(at, way, 0.7F + p, power == 3 ? 18 : 7, rim);
                    }

                    if (power == 3) {
                        if (close) {
                            Cinema.quake(0.75F, 9);
                        }

                        int c = CineFX.dust(CineFX.ground(at), at);

                        for (int i = 0; i < CineFX.amount(6.0); i++) {
                            CineFX.puff(
                                at.add(CineFX.ball().scale(0.4)),
                                way.scale(0.14 + CineFX.R.nextDouble() * 0.2).add(CineFX.ball().scale(0.05)),
                                0.4F,
                                0.05F,
                                14 + CineFX.R.nextInt(8),
                                c,
                                0.4F
                            );
                        }
                    }
                }
            }
        }
    }

    private static void meet(Vec3 at, Vec3 way, Vec3 side, int f, int rim) {
        cut(at, side.add(0.0, 0.8, 0.0), 2.4F, 0.06F, rim, false, 0.0F);
        cut(at, side.add(0.0, -0.8, 0.0), 2.4F, 0.06F, 16777215, true, 0.0F);
        star(at, new Vec3(0.0, 1.0, 0.0), 0.8F, 5, 14, rim);
        ring(at, way, 1.7F, 7, rim);
        chips(at, new Vec3(0.0, 1.0, 0.0), saw(f) ? 16 : 12, saw(f) ? 16747068 : rim);
        lines(at, side, 0.7F, 6, rim);
        lines(at, side.scale(-1.0), 0.7F, 6, rim);
    }
}
