package dev.rev.denji;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

final class CineArt {
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

    private CineArt() {
    }

    private static float sat(float x) {
        return Mth.clamp(x, 0.0F, 1.0F);
    }

    private static float h(int i) {
        return IchigoFX.hash(i);
    }

    private static double r() {
        return CineFX.r();
    }

    private static Vec3 round(double a, double d, double y) {
        return new Vec3(Math.cos(a) * d, y, Math.sin(a) * d);
    }

    static void play(Cinema.Play p, Script.Ev e, Vec3 actor, Vec3 body, final Vec3 at, final IchigoFX.Ink ink) {
        if (e.cue().startsWith("sung_")) {
            SungFX.art(p, e, actor, body, at);
        } else if (e.cue().startsWith("jin_")) {
            JinFX.art(p, e, actor, body, at);
        } else {
            final int life = Math.max(1, e.arg());
            final float w = e.power();
            Vec3 way = p.ground.dir();
            Vec3 side = new Vec3(-way.z, 0.0, way.x);
            Function<CineFX.Brush, Vec3> hand = b -> hand(p, b.partial);
            Function<CineFX.Brush, Vec3> prey = b -> prey(p, b.partial);
            String var12 = e.cue();
            switch (var12) {
                case "chain":
                    line(hand, prey, life, w, true, 12172998, 3816772, e.at() == null);
                    break;
                case "cloth":
                    line(hand, prey, life, w, false, 16052712, 10131082, false);
                    break;
                case "rope":
                    line(hand, prey, life, w, false, ink.edge(), ink.glow(), true);
                    break;
                case "anchor":
                    line(b -> at, prey, life, w, true, 12172998, 3816772, true);
                    break;
                case "tow":
                    line(hand, b -> at, life, w, true, 12172998, 3816772, false);
                    break;
                case "blood":
                    blood(at, w, ink);
                    break;
                case "fountain":
                    CineFX.add(life, (b, t) -> {
                    }, () -> {
                        Vec3 q = prey(p, 1.0F);
                        if (q != null) {
                            blood(q, w, ink);
                        }
                    });
                    break;
                case "grind":
                    CineFX.add(
                        life,
                        (b, t) -> {
                        },
                        () -> {
                            LivingEntity a = p.actor();
                            if (a != null) {
                                Vec3 v = new Vec3(a.getX() - a.xo, 0.0, a.getZ() - a.zo);

                                for (int ix = 0; ix < CineFX.amount((double)(7.0F * w)); ix++) {
                                    CineFX.spark(
                                        a.position().add(side.scale(ix % 2 == 0 ? 0.6 : -0.6)).add(0.0, 0.12, 0.0),
                                        v.scale(-0.5 - CineFX.R.nextDouble() * 0.5).add(r() * 0.12, 0.12 + CineFX.R.nextDouble() * 0.22, r() * 0.12),
                                        0.035F,
                                        1.8F,
                                        9 + CineFX.R.nextInt(8),
                                        ix % 3 == 0 ? 16777215 : 16747068,
                                        0.03F
                                    );
                                }
                            }
                        }
                    );
                    break;
                case "smoke":
                    CineFX.add(
                        life,
                        (b, t) -> {
                        },
                        () -> {
                            LivingEntity a = p.actor();
                            if (a != null && Math.random() < 0.3 * (double)w) {
                                CineFX.puff(
                                    a.position().add(a.getLookAngle().multiply(-0.5, 0.0, -0.5)).add(r() * 0.3, (double)a.getBbHeight() + 0.1, r() * 0.3),
                                    new Vec3(r() * 0.03, 0.12, r() * 0.03),
                                    0.2F,
                                    0.035F,
                                    16,
                                    3814190,
                                    0.34F
                                );
                            }
                        }
                    );
                    break;
                case "mirrors":
                    mirrors(at, way, side, (int)w, life, ink);
                    break;
                case "corridor":
                    corridor(at, way, side, w, life, ink);
                    break;
                case "shatter":
                    shatter(at, w, life, ink);
                    break;
                case "images":
                    List<Vec3> many = new ArrayList<>();
                    int n = (int)w;

                    for (int i = 0; i < n; i++) {
                        many.add(at.add(round((double)i * Math.PI * 2.0 / (double)n + 0.4, 4.6, 0.0)));
                    }

                    CineFX.ghost(p.actor(), many, life, ink.glow(), 0.7F);
                    break;
                case "fates":
                    List<Vec3> many = new ArrayList<>();

                    for (int i = 0; i < 5; i++) {
                        many.add(at.add(side.scale((double)((float)(i - 2) * w))).add(way.scale((double)h(i) * 1.6)));
                    }

                    CineFX.ghost(p.victim(), many, life, ink.glow(), 0.2F);
                    break;
                case "wheel":
                    wheel(
                        b -> {
                            float k = sat(b.clock / (float)life);
                            float f = 1.0F - Math.abs(2.0F * k - 1.0F);
                            Vec3 a = hand(p, b.partial);
                            Vec3 v = prey(p, b.partial);
                            return a != null && v != null
                                ? a.lerp(v.add(v.subtract(a).scale(0.25)), CineFX.smooth((double)f))
                                    .add(side.scale(Math.sin((double)k * Math.PI * 2.0) * 2.4))
                                : null;
                        },
                        life,
                        w,
                        w,
                        ink
                    );
                    break;
                case "wheelorbit":
                    wheel(b -> {
                        Vec3 v = prey(p, b.partial);
                        return v == null ? null : v.add(round((double)b.clock * 0.62, 3.4 * (1.0 - 0.75 * (double)b.clock / (double)life), 0.3));
                    }, life, w, w, ink);
                    break;
                case "wheelhold":
                    wheel(prey, life, 0.4F, w, ink);
                    break;
                case "wheelback":
                    wheel(b -> {
                        Vec3 a = hand(p, b.partial);
                        return a == null ? null : a.add(0.0, 0.9 + 13.0 * Math.pow((double)(1.0F - b.clock / (float)life), 2.0), 0.0);
                    }, life, w, w * 0.55F, ink);
                    break;
                case "spinblade":
                    spinblade(p, life, w, ink);
                    break;
                case "throwblade":
                    thrown(p, life, w, ink, e.arg() > 30 ? 5 : 4, p.script.form == 13);
                    break;
                case "thread":
                    thread(p, actor.add(0.0, 1.0, 0.0), life, w, ink);
                    break;
                case "mugetsu":
                    mugetsu(actor, way, side, w, life);
                    break;
                case "darkpillar":
                    darkpillar(p, w, life, ink);
                    break;
                case "feathers":
                    CineFX.add(
                        life,
                        (b, t) -> {
                        },
                        () -> {
                            for (int ix = 0; ix < CineFX.amount(3.0); ix++) {
                                CineFX.puff(
                                    at.add(r() * (double)w, 1.0 + CineFX.R.nextDouble() * (double)w, r() * (double)w),
                                    new Vec3(r() * 0.03, -0.05, r() * 0.03),
                                    0.1F + 0.16F * CineFX.R.nextFloat(),
                                    -0.002F,
                                    40,
                                    328712,
                                    0.95F
                                );
                            }
                        }
                    );
                    break;
                case "eclipse":
                    eclipse(b -> at, b -> w * IchigoFX.ease(b.clock / 26.0F) * (1.0F + 0.5F * b.clock / (float)life), life, ink);
                    break;
                case "eclipsefall":
                    Vec3 from = p.ground.pos(new Script.Pt(1, 16.0, 20.0, 0.0));
                    eclipse(
                        b -> from.lerp(at, Math.pow((double)sat(b.clock / ((float)life * 0.62F)), 2.2)),
                        b -> w * (b.clock < (float)life * 0.62F ? 1.0F : 1.0F - 0.45F * sat((b.clock - (float)life * 0.62F) / ((float)life * 0.38F))),
                        life,
                        ink
                    );
                    break;
                case "crown":
                    crown(at, w, life, 0, ink);
                    break;
                case "crownfall":
                    crown(at, w, life, 15, ink);
                    break;
                case "spears":
                    spears(at, (int)w, life, 5, 2.2, ink);
                    break;
                case "rain":
                    spears(at, (int)w, life, 1, 5.5, ink);
                    break;
                case "javelin":
                    Vec3 a = hand(p, 1.0F);
                    Vec3 to = p.ground.pos(new Script.Pt(1, 0.0, 18.0, 0.0));
                    CineFX.add(life, (b, t) -> {
                        float k = t / (float)life;
                        Vec3 q = a.lerp(to, (double)k);
                        Vec3 d = to.subtract(a).normalize().scale(2.0);
                        beamlet(b, q.subtract(d), q.add(d), 0.3F, ink, 1.0F);
                        if (k > 0.6F) {
                            for (int ix = 0; ix < 24; ix++) {
                                Vec3 sx = round((double)ix * 2.4, 5.5 * Math.sqrt((double)ix / 24.0) * ((double)k - 0.6) / 0.4, 0.0);
                                beamlet(b, q.add(sx).subtract(d), q.add(sx).add(d), 0.16F, ink, (k - 0.6F) / 0.4F);
                            }
                        }
                    });
                    break;
                case "ripple":
                    CineFX.add(
                        life,
                        (b, t) -> {
                            for (int ix = 0; ix < 5; ix++) {
                                float k = (t * 0.022F + (float)ix * 0.2F) % 1.0F;
                                float ax = (1.0F - k) * Math.min(1.0F, t / 8.0F) * sat(((float)life - t) / 12.0F);
                                b.disc(
                                    CineFX.RING,
                                    at.add(0.0, 0.09 + (double)ix * 0.004, 0.0),
                                    UP,
                                    0.6F + w * k,
                                    (float)ix,
                                    ix % 2 == 0 ? 16777215 : ink.glow(),
                                    ax * 0.8F
                                );
                            }

                            b.disc(
                                CineFX.GLOW,
                                at.add(0.0, 0.07, 0.0),
                                UP,
                                w * 0.9F,
                                0.0F,
                                9423103,
                                0.34F * Math.min(1.0F, t / 8.0F) * sat(((float)life - t) / 12.0F)
                            );
                        }
                    );
                    break;
                case "butterflies":
                    butterflies(e.at() == null ? b -> actorMid(p, b.partial) : prey, w, life, ink);
                    break;
                case "negacion":
                    negacion(at, life);
                    break;
                case "jaws":
                    heads(p, w, life);
                    break;
                case "cutside":
                    split(at, side, w, life, ink);
                    break;
                case "cutway":
                    split(at, way, w, life, ink);
                    break;
                case "cutup":
                    split(at, UP.scale(0.86).add(side.scale(0.5)), w, life, ink);
                    break;
                case "konso":
                    konso(p, w, life, ink);
                    break;
                case "cocoon":
                    cocoon(p, w, life);
                    break;
                case "orb":
                    orb(b -> {
                        Vec3 q = hand(p, b.partial);
                        Vec3 v = prey(p, b.partial);
                        return q != null && v != null ? q.add(v.subtract(q).normalize().scale(0.7)) : null;
                    }, w, life, ink, false);
                    break;
                case "orbhorn":
                    orb(b -> {
                        LivingEntity ax = p.actor();
                        if (ax == null) {
                            return null;
                        } else {
                            Vec3 q = ax.getPosition(b.partial).add(0.0, (double)ax.getBbHeight() * 0.98, 0.0);
                            Vec3 v = prey(p, b.partial);
                            return v == null ? q : q.add(v.subtract(q).normalize().scale(0.75));
                        }
                    }, w, life, ink, false);
                    break;
                case "orbin":
                    orb(prey, w, life, ink, true);
                    break;
                case "twins":
                    for (int s = -1; s <= 1; s += 2) {
                        orb(b -> {
                            LivingEntity ax = p.actor();
                            return ax == null ? null : ax.getPosition(b.partial).add(0.0, 1.5, 0.0).add(side.scale((double)s * 1.35));
                        }, w, life, ink, false);
                    }
                    break;
                case "step":
                    CineFX.add(life, (b, t) -> {
                        float k = IchigoFX.ease(t / (float)life);
                        b.disc(CineFX.RING, at.add(0.0, 0.08, 0.0), UP, 0.25F + w * k, 0.0F, 16777215, 1.0F - t / (float)life);
                        b.disc(CineFX.GLOW, at.add(0.0, 0.07, 0.0), UP, 0.3F + w * 0.6F * k, 0.0F, ink.glow(), (1.0F - t / (float)life) * 0.9F);
                    });
                    break;
                case "storm":
                    CineFX.add(life, new CineFX.Draw() {
                        @Override
                        public void at(CineFX.Brush b, float t) {
                            CineArt.cloud(b, at, w, t, life, ink);
                        }
                    }, () -> {
                        if (CineFX.R.nextInt(5) == 0) {
                            CineFX.bolt(at.add(round(CineFX.R.nextDouble() * 6.28, 3.0 + CineFX.R.nextDouble() * (double)w, 0.0)), ink, 8);
                        }
                    });
                    break;
                case "arcs":
                    CineFX.add(
                        life,
                        (b, t) -> {
                            Vec3 v = prey(p, b.partial);
                            if (v != null) {
                                VertexConsumer q = b.out.getBuffer(IchigoFX.Paint.PEN);

                                for (int ix = 0; ix < 5; ix++) {
                                    Vec3 ax = round(
                                        (double)ix * 2.4 + (double)((int)(t / 2.0F)), 0.9 * (double)w, (double)(h(ix + (int)(t / 2.0F)) * 2.0F - 1.0F)
                                    );
                                    Vec3 c = ax.scale(-0.9);
                                    NineFX.bolt(
                                        q,
                                        b.at(v),
                                        ink,
                                        (float)ax.x,
                                        (float)ax.y,
                                        (float)ax.z,
                                        (float)c.x,
                                        (float)c.y,
                                        (float)c.z,
                                        ix * 31 + (int)(t / 2.0F),
                                        0.05F * w,
                                        0.95F
                                    );
                                }
                            }
                        }
                    );
                    break;
                case "gale":
                    Vec3 d = body.subtract(actor.add(0.0, 1.0, 0.0)).normalize();
                    CineFX.add(
                        life,
                        (b, t) -> {
                            for (int ix = 0; ix < 26; ix++) {
                                float k = (t * 0.07F + h(ix)) % 1.0F;
                                Vec3 q = actor.add(0.0, 0.2 + (double)h(ix + 60) * 3.4, 0.0)
                                    .add(side.scale(((double)h(ix + 30) - 0.5) * 9.0))
                                    .add(d.scale(-1.5 + (double)((float)(w < 0.0F ? -1 : 1) * k * 16.0F)));
                                b.ribbon(
                                    CineFX.STREAK,
                                    q,
                                    q.add(d.scale((double)(w < 0.0F ? -1 : 1) * 3.2)),
                                    0.05F,
                                    0.01F,
                                    16777215,
                                    sat(((float)life - t) / 6.0F) * (1.0F - k) * 0.7F,
                                    0.0F
                                );
                            }
                        },
                        () -> {
                            for (int ix = 0; ix < CineFX.amount(5.0); ix++) {
                                Vec3 q = actor.add(side.scale(r() * 5.0))
                                    .add(d.scale((double)(w < 0.0F ? -1 : 1) * CineFX.R.nextDouble() * 5.0))
                                    .add(0.0, 0.3, 0.0);
                                CineFX.puff(q, d.scale((double)w * 0.5).add(0.0, 0.06, 0.0), 0.8F, 0.09F, 24, CineFX.dust(CineFX.ground(q), q), 0.6F);
                            }
                        }
                    );
                    break;
                case "glass":
                    glass(at, way, side, w, life, ink);
                    break;
                case "bands":
                    bands(p, (int)w, life);
                    break;
                case "eyes":
                    CineFX.add(
                        life,
                        (b, t) -> {
                            Vec3 v = prey(p, b.partial);
                            if (v != null) {
                                float k = t / (float)life;
                                float far = 5.5F * (1.0F - (float)Math.pow((double)k, 5.0));

                                for (int ix = 0; ix < 12; ix++) {
                                    Vec3 q = v.add(
                                        round(
                                            (double)ix * Math.PI / 3.0 + (double)t * 0.03 * (double)(ix < 6 ? 1 : -1),
                                            (double)far * (ix < 6 ? 1.0 : 0.7),
                                            ix < 6 ? 0.4 : (double)(3.0F * far) / 5.5
                                        )
                                    );
                                    float in = sat((t - (float)ix * 1.6F) / 5.0F);
                                    float sx = w * in * (1.0F + 0.15F * Mth.sin(t + (float)ix));
                                    b.board(CineFX.GLOW, q, sx * 1.6F, 0.0F, 9055231, in);
                                    b.board(CineFX.GLOW, q, sx * 0.6F, 0.0F, 16777215, in);
                                    b.board(CineFX.FLARE, q, sx * 1.6F, t * 0.1F, 14264063, in * 0.8F);
                                    b.ribbon(CineFX.STREAK, q, v, 0.05F, 0.02F, 11563263, in * k, in * k);
                                }
                            }
                        }
                    );
                    break;
                case "mask":
                    CineFX.add(
                        life,
                        (b, t) -> {
                            LivingEntity ax = p.actor();
                            if (ax != null) {
                                Vec3 f = ax.getPosition(b.partial).add(0.0, (double)ax.getBbHeight() * 0.9, 0.0);
                                float k = sat(t / ((float)life * 0.6F));
                                float far = (1.0F - k * k) * 1.8F;

                                for (int ix = 0; ix < 26; ix++) {
                                    Vec3 q = f.add(
                                        round(
                                            (double)ix * 2.4,
                                            (double)far * (0.4 + (double)h(ix)) + 0.27,
                                            ((double)h(ix + 9) - 0.5) * ((double)(far * 2.0F) + 0.4)
                                        )
                                    );
                                    tri(
                                        b,
                                        q,
                                        0.12F * (1.2F - k * 0.6F),
                                        (float)ix + t * 0.3F * (1.0F - k),
                                        ix % 6 == 0 ? 12588566 : 16249574,
                                        k < 1.0F ? 1.0F : sat(((float)life - t) / 4.0F)
                                    );
                                }
                            }
                        }
                    );
                    break;
                case "gravity":
                    CineFX.add(life, (b, t) -> {
                        Vec3 v = prey(p, b.partial);
                        if (v != null) {
                            float ax = Math.min(1.0F, t / 5.0F) * sat(((float)life - t) / 6.0F);

                            for (int ixx = 0; ixx < 30; ixx++) {
                                float k = (t * 0.09F + h(ixx)) % 1.0F;
                                Vec3 q = v.add(round((double)ixx * 2.4, (double)w * Math.sqrt((double)h(ixx + 40)), (double)(7.0F * (1.0F - k)) - 0.8));
                                b.ribbon(CineFX.STREAK, q.add(0.0, 2.4, 0.0), q, 0.02F, 0.09F, ixx % 4 == 0 ? 16777215 : ink.glow(), 0.0F, ax * 0.8F);
                            }

                            for (int ix = 0; ix < 3; ix++) {
                                float k = 1.0F - (t * 0.05F + (float)ix / 3.0F) % 1.0F;
                                b.disc(CineFX.RING, v.add(0.0, -0.85, 0.0), UP, w * (0.4F + k), (float)ix, ink.glow(), ax * (1.0F - k) * 0.9F);
                            }
                        }
                    });
                    break;
                case "runes":
                    CineFX.add(
                        life,
                        (b, t) -> {
                            float ax = Math.min(1.0F, t / 10.0F) * sat(((float)life - t) / 8.0F);

                            for (int ring = 0; ring < 2; ring++) {
                                for (int ix = 0; ix < 22; ix++) {
                                    double an = (double)ix * Math.PI / 11.0 + (double)t * (ring == 0 ? 0.02 : -0.03);
                                    double dx = (double)w * (ring == 0 ? 1.0 : 0.68);
                                    Vec3 q = at.add(round(an, dx, 0.5 + (double)ring * 1.7 + 0.16 * Math.sin((double)t * 0.1 + (double)ix)));
                                    Vec3 x = round(an + (Math.PI / 2), 0.13, 0.0);

                                    for (int j = 0; j < 4; j++) {
                                        if (h(ix * 7 + j + ring * 90) > 0.3F) {
                                            double y = 0.22 * (double)j;
                                            b.ribbon(
                                                CineFX.STREAK,
                                                q.add(x).add(0.0, y, 0.0),
                                                q.subtract(x).add(0.0, y + ((double)h(ix + j) - 0.5) * 0.2, 0.0),
                                                0.05F,
                                                0.05F,
                                                ink.flame(),
                                                ax,
                                                ax
                                            );
                                        }
                                    }

                                    b.ribbon(CineFX.STREAK, q, q.add(0.0, 0.75, 0.0), 0.045F, 0.045F, ink.edge(), ax, ax);
                                }
                            }

                            b.disc(CineFX.RING, at.add(0.0, 0.1, 0.0), UP, w * 1.1F, t * 0.02F, ink.glow(), ax);
                        }
                    );
                    break;
                case "giantcoffin":
                    CineFX.coffin(at, life, (double)w, (double)w * 3.1);
                    break;
                case "implode":
                    CineFX.add(
                        life,
                        (b, t) -> {
                            float k = t / (float)life;
                            float sx = w * (1.0F - k * k);

                            for (int ix = 0; ix < 40; ix++) {
                                Vec3 dx = round((double)ix * 2.4, 1.0, ((double)h(ix) - 0.5) * 2.0).normalize();
                                b.ribbon(
                                    CineFX.STREAK,
                                    at.add(dx.scale((double)(sx * 2.0F) * (0.5 + (double)h(ix + 5)))),
                                    at.add(dx.scale((double)sx * 0.6 * (0.5 + (double)h(ix + 5)))),
                                    0.14F,
                                    0.02F,
                                    ix % 3 == 0 ? 16777215 : ink.glow(),
                                    0.0F,
                                    k
                                );
                            }

                            ball(b, at, sx * 0.5F, 262664, 1.0F);
                            b.board(CineFX.RING, at, sx * 0.8F, t, ink.glow(), 1.0F);
                        }
                    );
                    break;
                case "shardrain":
                    CineFX.add(life, (b, t) -> {
                        Vec3 ax = actorMid(p, b.partial);
                        Vec3 v = prey(p, b.partial);
                        if (ax != null && v != null) {
                            for (int ix = 0; ix < 46; ix++) {
                                float start = (float)life * 0.35F + (float)ix * 0.24F;
                                float k = sat((t - start) / 5.0F);
                                Vec3 fromx = ax.add(round((double)ix * 2.4, 1.5 + 2.6 * (double)h(ix), (double)(h(ix + 11) * 4.0F) - 0.6));
                                Vec3 q = fromx.lerp(v, (double)(k * k));
                                if (k < 1.0F) {
                                    tri(b, q, 0.34F, (float)ix + t * 0.1F, 16777215, Math.min(1.0F, t / 4.0F));
                                    if (k > 0.0F) {
                                        b.ribbon(CineFX.STREAK, q, q.subtract(v.subtract(fromx).normalize().scale(2.4)), 0.12F, 0.0F, ink.edge(), 0.9F, 0.0F);
                                    }
                                }
                            }
                        }
                    });
                    break;
                case "serpent":
                    serpent(p, at, w, life);
                    break;
                case "xscar":
                    for (int s = -1; s <= 1; s += 2) {
                        split(at, way.add(side.scale((double)s)).normalize(), w, life, s < 0 ? ink : IchigoFX.bladeInk(21, true));
                    }
                    break;
                case "grip":
                    CineFX.add(
                        life,
                        (b, t) -> {
                            LivingEntity v = p.victim();
                            if (v != null) {
                                Vec3 n = v.getPosition(b.partial).add(0.0, (double)v.getBbHeight() * 0.83, 0.0);
                                float in = sat(t / 4.0F);
                                float out = sat(((float)life - t) / 4.0F);
                                float beat = 0.75F + 0.25F * Mth.sin(t * 1.3F);
                                b.disc(CineFX.RING, n, UP.add(way.scale(0.25)), 0.3F + 0.5F * (1.0F - in), t * 0.1F, 16777215, in * out * beat);
                                b.board(CineFX.GLOW, n, 0.62F * beat, 0.0F, ink.glow(), 0.55F * in * out);

                                for (int ix = 0; ix < 9; ix++) {
                                    float k = (t * 0.11F + h(ix)) % 1.0F;
                                    Vec3 dx = round((double)ix * 2.4, 0.25 + 1.1 * (double)k, 0.25 * ((double)h(ix + 20) - 0.5) + 0.5 * (double)k);
                                    b.ribbon(
                                        CineFX.STREAK,
                                        n.add(dx.scale(0.7)),
                                        n.add(dx),
                                        0.045F * (1.0F - k),
                                        0.01F,
                                        ix % 3 == 0 ? 16777215 : ink.edge(),
                                        out * (1.0F - k),
                                        0.0F
                                    );
                                }
                            }
                        }
                    );
                    break;
                case "fistcharge":
                    CineFX.add(
                        life,
                        (b, t) -> {
                            LivingEntity ax = p.actor();
                            if (ax != null) {
                                Vec3 q = ax.getPosition(b.partial)
                                    .add(0.0, (double)ax.getBbHeight() * 0.72, 0.0)
                                    .subtract(way.scale(0.6))
                                    .add(side.scale(0.5));
                                float k = sat(t / (float)life);

                                for (int ix = 0; ix < 14; ix++) {
                                    float z = 1.0F - (t * 0.13F + h(ix)) % 1.0F;
                                    Vec3 dx = round((double)ix * 2.4, 1.7 * (double)z, ((double)h(ix + 9) - 0.5) * 2.4 * (double)z);
                                    b.ribbon(
                                        CineFX.STREAK,
                                        q.add(dx),
                                        q.add(dx.scale(0.55)),
                                        0.015F,
                                        0.07F,
                                        ix % 3 == 0 ? 16777215 : ink.glow(),
                                        0.0F,
                                        1.0F - z * 0.5F
                                    );
                                }

                                b.board(CineFX.GLOW, q, w * (0.35F + 0.75F * k), 0.0F, ink.glow(), 0.4F + 0.5F * k);
                                b.board(CineFX.FLARE, q, w * (0.5F + 1.2F * k), t * 0.12F, 16777215, k);
                            }
                        }
                    );
                    break;
                case "tip":
                    CineFX.add(life, (b, t) -> {
                        Vec3 q = e.at() != null ? at : hand(p, b.partial);
                        if (q != null) {
                            float k = sat(t / (float)life);
                            float ax = sat(t / 2.0F) * sat(((float)life - t) / 2.0F);
                            b.board(CineFX.FLARE, q, w * (0.35F + 0.9F * k), 0.2F, 16777215, ax);
                            b.board(CineFX.GLOW, q, w * (0.25F + 0.5F * k), 0.0F, ink.glow(), ax);
                            b.disc(CineFX.RING, q, way, w * 1.5F * (1.0F - t * 0.12F % 1.0F), t, ink.edge(), ax * 0.8F);
                        }
                    });
                    break;
                case "crystal":
                    CineFX.add(
                        life,
                        (b, t) -> {
                            LivingEntity v = p.victim();
                            if (v != null) {
                                Vec3 n = v.getPosition(b.partial);
                                float grow = IchigoFX.ease(t / 6.0F);

                                for (int ix = 0; ix < 16; ix++) {
                                    double an = (double)ix * 2.4;
                                    double lean = 0.5 + 0.35 * (double)h(ix);
                                    Vec3 foot = n.add(round(an, 0.95, 0.1 + 0.9 * (double)h(ix + 7)));
                                    Vec3 top = n.add(round(an + 0.5, 0.42, (0.9 + 1.5 * (double)h(ix + 3)) * (double)grow));
                                    Vec3 x = round(an + (Math.PI / 2), 0.13 * (double)grow * lean, 0.0);
                                    b.solid(
                                        foot.add(x),
                                        top.add(x.scale(0.3)),
                                        top.subtract(x.scale(0.3)),
                                        foot.subtract(x),
                                        ix % 3 == 0 ? 16777215 : IchigoFX.mix(ink.edge(), 16777215, 0.35F),
                                        0.62F
                                    );
                                    b.ribbon(CineFX.STREAK, foot, top, 0.05F, 0.02F, 16777215, 0.9F, 0.9F);
                                }

                                b.board(CineFX.GLOW, n.add(0.0, 1.0, 0.0), 1.7F, 0.0F, ink.glow(), 0.4F * grow);
                            }
                        }
                    );
                    break;
                default:
                    Strike.stage(e.cue(), p, actor, body, at, w, life, ink);
            }
        }
    }

    private static Vec3 hand(Cinema.Play p, float partial) {
        LivingEntity a = p.actor();
        LivingEntity v = p.victim();
        if (a != null && v != null) {
            Vec3 q = a.getPosition(partial);
            Vec3 d = v.getPosition(partial).subtract(q).multiply(1.0, 0.0, 1.0);
            return q.add(0.0, (double)a.getBbHeight() * 0.74, 0.0).add(d.lengthSqr() < 0.01 ? Vec3.ZERO : d.normalize().scale(0.75));
        } else {
            return null;
        }
    }

    private static Vec3 prey(Cinema.Play p, float partial) {
        LivingEntity v = p.victim();
        return v == null ? null : v.getPosition(partial).add(0.0, (double)v.getBbHeight() * 0.55, 0.0);
    }

    private static Vec3 actorMid(Cinema.Play p, float partial) {
        LivingEntity a = p.actor();
        return a == null ? null : a.getPosition(partial).add(0.0, (double)a.getBbHeight() * 0.55, 0.0);
    }

    static void tri(CineFX.Brush b, Vec3 q, float s, float turn, int c, float a) {
        Vec3 x = new Vec3(Math.cos((double)turn), Math.sin((double)turn * 1.7), Math.sin((double)turn)).normalize();
        Vec3 y = x.cross(new Vec3(0.3, 1.0, 0.2)).normalize();
        b.solid(
            q.add(x.scale((double)s * 1.5)),
            q.add(y.scale((double)s * 0.6)),
            q.subtract(x.scale((double)s)),
            q.subtract(y.scale((double)s * 0.4)),
            c,
            a
        );
    }

    static void ball(CineFX.Brush b, Vec3 p, float s, int c, float a) {
        Vec3 x = new Vec3(b.right).scale((double)s);
        Vec3 y = new Vec3(b.up).scale((double)s);

        for (int i = 0; i < 14; i++) {
            double u = (double)i * Math.PI / 14.0;
            double v = (double)(i + 1) * Math.PI / 14.0;
            Vec3 p1 = x.scale(Math.cos(u)).add(y.scale(Math.sin(u)));
            Vec3 p2 = x.scale(Math.cos(v)).add(y.scale(Math.sin(v)));
            Vec3 p3 = x.scale(Math.cos(u)).subtract(y.scale(Math.sin(u)));
            Vec3 p4 = x.scale(Math.cos(v)).subtract(y.scale(Math.sin(v)));
            b.solid(p.add(p1), p.add(p2), p.add(p4), p.add(p3), c, a);
        }
    }

    static void beamlet(CineFX.Brush b, Vec3 p, Vec3 q, float w, IchigoFX.Ink ink, float a) {
        b.ribbon(CineFX.STREAK, p, q, w * 1.6F, w * 1.6F, ink.glow(), a * 0.8F, a * 0.8F);
        b.ribbon(CineFX.STREAK, p, q, w * 0.7F, w * 0.7F, ink.edge(), a, a);
        b.ribbon(CineFX.STREAK, p, q, w * 0.35F, w * 0.35F, 16777215, a, a);
    }

    static void line(Function<CineFX.Brush, Vec3> from, Function<CineFX.Brush, Vec3> to, int life, float w, boolean links, int light, int deep, boolean wrap) {
        CineFX.add(
            life,
            (b, t) -> {
                Vec3 a = from.apply(b);
                Vec3 z = to.apply(b);
                if (a != null && z != null) {
                    float out = IchigoFX.ease(t / 4.0F);
                    float fade = sat(((float)life - t) / 3.0F);
                    Vec3 end = a.lerp(z, (double)out);
                    Vec3 d = end.subtract(a);
                    double len = d.length();
                    double slack = 0.3 * (double)(1.0F - out) + (links ? 0.02 : 0.05) * len * Math.exp((double)(-t) * 0.1);
                    int n = Mth.clamp((int)(len / (links ? 0.32 : 0.5)), 2, 90);
                    Vec3 last = a;
                    Vec3 s = d.cross(UP).lengthSqr() < 0.001 ? new Vec3(1.0, 0.0, 0.0) : d.cross(UP).normalize();
                    Vec3 u = s.cross(d).normalize();

                    for (int i = 1; i <= n; i++) {
                        double k = (double)i / (double)n;
                        double bow = 4.0 * k * (1.0 - k);
                        Vec3 q = a.add(d.scale(k))
                            .add(s.scale(Math.sin(k * 11.0 - (double)t * 0.8) * slack * bow))
                            .add(0.0, -slack * bow * 1.4, 0.0);
                        if (links) {
                            link(b, last, q, i % 2 == 0 ? s : u, w, light, deep, fade);
                        } else {
                            strap(b, last, q, w, light, deep, fade, wrap);
                        }

                        last = q;
                    }

                    if (links) {
                        tri(b, end, w * 2.2F, 0.0F, light, fade);
                    }

                    if (wrap && out > 0.95F) {
                        for (int c = 0; c < 3; c++) {
                            Vec3 l = null;

                            for (int i = 0; i <= 14; i++) {
                                Vec3 q = z.add(
                                    round((double)i * Math.PI / 7.0 + (double)c, 0.52, (double)(c - 1) * 0.38 + 0.12 * Math.sin((double)i * 0.9 + (double)c))
                                );
                                if (l != null) {
                                    if (links) {
                                        link(b, l, q, i % 2 == 0 ? UP : q.subtract(z).normalize(), w * 0.8F, light, deep, fade);
                                    } else {
                                        strap(b, l, q, w, light, deep, fade, true);
                                    }
                                }

                                l = q;
                            }
                        }
                    }
                }
            }
        );
    }

    private static void strap(CineFX.Brush b, Vec3 p, Vec3 q, float w, int light, int deep, float a, boolean spirit) {
        Vec3 h = new Vec3(0.0, (double)w, 0.0);
        Vec3 e = new Vec3(0.0, (double)w * 0.72, 0.0);
        b.solid(p.add(h), q.add(h), q.subtract(h), p.subtract(h), spirit ? 657422 : light, a);
        if (!spirit) {
            b.solid(p.subtract(e), q.subtract(e), q.subtract(h), p.subtract(h), deep, a);
        } else {
            b.ribbon(CineFX.STREAK, p.add(h), q.add(h), w * 0.7F, w * 0.7F, deep, a, a);
            b.ribbon(CineFX.STREAK, p.subtract(h), q.subtract(h), w * 0.7F, w * 0.7F, deep, a, a);
            b.ribbon(CineFX.STREAK, p.add(h), q.add(h), w * 0.22F, w * 0.22F, 16777215, a, a);
        }
    }

    static void link(CineFX.Brush b, Vec3 p, Vec3 q, Vec3 side, float w, int light, int deep, float a) {
        Vec3 d = q.subtract(p).scale(0.16);
        Vec3 x = side.scale((double)w);
        Vec3 y = side.scale((double)w * 0.42);
        p = p.subtract(d);
        q = q.add(d);
        b.solid(p.add(x), q.add(x), q.add(y), p.add(y), light, a);
        b.solid(p.subtract(x), q.subtract(x), q.subtract(y), p.subtract(y), deep, a);
        b.solid(p.add(x), p.subtract(x), p.subtract(x).add(d), p.add(x).add(d), light, a);
        b.solid(q.add(x), q.subtract(x), q.subtract(x).subtract(d), q.add(x).subtract(d), deep, a);
    }

    static void blood(Vec3 at, float w, IchigoFX.Ink ink) {
        boolean red = Client.spatter;

        for (int i = 0; i < CineFX.amount((double)(11.0F * w)); i++) {
            Vec3 v = CineFX.ball().scale(0.24 + 0.16 * (double)w).add(0.0, 0.16 + 0.05 * (double)w, 0.0);
            CineFX.spark(
                at, v, 0.05F + 0.05F * CineFX.R.nextFloat(), 1.7F, 14 + CineFX.R.nextInt(14), red ? (i % 3 == 0 ? 16722458 : 11536392) : ink.glow(), 0.05F
            );
            if (red && i % 2 == 0) {
                CineFX.puff(
                    at.add(CineFX.ball().scale(0.3)),
                    v.scale(0.7),
                    0.13F + 0.1F * CineFX.R.nextFloat(),
                    0.012F,
                    14 + CineFX.R.nextInt(10),
                    i % 4 == 0 ? 6161412 : 9308680,
                    0.85F
                );
            }
        }
    }

    static void pane(CineFX.Brush b, Vec3 mid, Vec3 x, double tall, float grow, float t, int seed, IchigoFX.Ink ink, float a) {
        Vec3 y = new Vec3(0.0, tall * 0.5 * (double)grow, 0.0);
        Vec3 n = x.cross(UP).normalize();
        Vec3 p = mid.subtract(x).subtract(y);
        Vec3 q = mid.add(x).subtract(y);
        Vec3 u = mid.add(x).add(y);
        Vec3 v = mid.subtract(x).add(y);
        b.solid(p, q, u, v, ink.body(), a * 0.3F);
        b.solid(p.add(n.scale(0.03)), q.add(n.scale(0.03)), u.add(n.scale(0.03)), v.add(n.scale(0.03)), ink.edge(), a * 0.13F);

        for (Vec3[] s : new Vec3[][]{{p, q}, {q, u}, {u, v}, {v, p}}) {
            b.ribbon(CineFX.STREAK, s[0], s[1], 0.09F, 0.09F, ink.glow(), a, a);
            b.ribbon(CineFX.STREAK, s[0], s[1], 0.035F, 0.035F, 16777215, a, a);
        }

        float k = (t * 0.018F + h(seed)) % 1.4F - 0.2F;

        for (int i = 0; i < 2; i++) {
            double f = Mth.clamp((double)k + (double)i * 0.13, 0.0, 1.0);
            double g = Mth.clamp((double)k + (double)i * 0.13 - 0.25, 0.0, 1.0);
            b.ribbon(CineFX.STREAK, p.lerp(v, f), q.lerp(u, g), 0.16F, 0.16F, 16777215, a * 0.35F, a * 0.35F);
        }
    }

    static void mirrors(Vec3 at, Vec3 way, Vec3 side, int n, int life, IchigoFX.Ink ink) {
        CineFX.add(life, (b, t) -> {
            for (int i = 0; i < n; i++) {
                float in = IchigoFX.ease((t - (float)i * 1.5F) / 8.0F);
                float a = in * sat(((float)life - t) * 0.7F);
                double an = (double)i * Math.PI * 2.0 / (double)n;
                Vec3 out = way.scale(Math.cos(an)).add(side.scale(Math.sin(an)));
                Vec3 x = way.scale(-Math.sin(an)).add(side.scale(Math.cos(an)));
                pane(b, at.add(out.scale(6.0)).add(0.0, 2.7, 0.0), x.scale(6.0 * Math.tan(Math.PI / (double)n) * 0.88), 5.2, in, t, i, ink, a);
            }

            b.disc(CineFX.RING, at.add(0.0, 0.1, 0.0), UP, 6.0F, t * 0.01F, ink.glow(), Math.min(1.0F, t / 10.0F) * sat(((float)life - t) / 3.0F) * 0.8F);
        });
    }

    static void corridor(Vec3 at, Vec3 way, Vec3 side, float len, int life, IchigoFX.Ink ink) {
        CineFX.add(
            life,
            (b, t) -> {
                float shut = sat((t - (float)(life - 22)) / 22.0F);
                float gone = sat(((float)life - t) * 0.7F);

                for (int i = 0; i < 6; i++) {
                    for (int s = -1; s <= 1; s += 2) {
                        float in = IchigoFX.ease((t - (float)i * 2.0F) / 8.0F);
                        Vec3 m = at.add(way.scale(((double)i - 0.5) * (double)len / 5.0))
                            .add(side.scale((double)s * 3.1 * (1.0 - 0.72 * (double)shut * (double)shut)))
                            .add(0.0, 2.5, 0.0);
                        pane(b, m, way.scale((double)(len / 11.0F)), 4.9, in, t, i * 2 + s, ink, in * gone);
                    }
                }

                for (int s = 0; s < 2; s++) {
                    pane(
                        b,
                        at.add(way.scale(s == 0 ? (double)(-len) * 0.22 : (double)len * 1.02)).add(0.0, 2.5, 0.0),
                        side.scale(2.7),
                        4.9,
                        Math.min(1.0F, t / 14.0F),
                        t,
                        s + 40,
                        ink,
                        Math.min(1.0F, t / 14.0F) * gone * 0.8F
                    );
                }
            }
        );
    }

    static void shatter(Vec3 at, float w, int life, IchigoFX.Ink ink) {
        int n = CineFX.amount((double)(26.0F + 16.0F * w));
        int seed = CineFX.R.nextInt(999);
        CineFX.add(
            life,
            (b, t) -> {
                float a = sat(((float)life - t) / 8.0F);

                for (int i = 0; i < n; i++) {
                    Vec3 d = round((double)i * 2.4 + (double)h(seed + i), 1.0, (double)h(seed + i + 40) * 1.6 - 0.5);
                    double far = (double)w * (0.15 + 0.9 * (double)h(seed + i + 7)) * (1.0 - Math.exp((double)(-t) * 0.16)) * 1.4;
                    Vec3 q = at.add(d.scale(far)).add(0.0, -0.006 * (double)t * (double)t * (0.5 + (double)h(i)), 0.0);
                    tri(
                        b,
                        q,
                        (0.09F + 0.05F * w) * (0.5F + h(i + 3)),
                        (float)i + t * (0.06F + 0.12F * h(i + 5)),
                        i % 4 == 0 ? 16777215 : (i % 3 == 0 ? ink.glow() : ink.edge()),
                        a * 0.85F
                    );
                }
            }
        );
        CineFX.flash(at, w * 0.7F, ink, 6);
    }

    static void glass(Vec3 at, Vec3 way, Vec3 side, float w, int life, IchigoFX.Ink ink) {
        CineFX.add(life, (b, t) -> {
            float a = sat(((float)life - t) / 4.0F);

            for (int i = 0; i < 15; i++) {
                Vec3 last = at;
                double an = (double)i * 0.4189 + (double)h(i) * 0.3;

                for (int j = 0; j < 6 && !(t < (float)j * 1.6F + h(i + j) * 2.0F); j++) {
                    an += ((double)h(i * 9 + j) - 0.5) * 0.7;
                    double len = (double)w * (0.12 + 0.2 * (double)h(i + j * 13));
                    Vec3 q = last.add(side.scale(Math.cos(an) * len)).add(0.0, Math.sin(an) * len, 0.0);
                    float k = 0.13F * w / 8.0F * (1.0F - (float)j * 0.13F);
                    b.ribbon(CineFX.STREAK, last, q, k * 2.6F, k * 2.2F, ink.glow(), a * 0.8F, a * 0.8F);
                    b.ribbon(CineFX.STREAK, last, q, k, k * 0.8F, 16777215, a, a);
                    if (j > 0 && i % 2 == 0) {
                        Vec3 z = q.add(side.scale(-Math.sin(an) * len * 0.8)).add(0.0, Math.cos(an) * len * 0.8, 0.0);
                        b.ribbon(CineFX.STREAK, q, z, k, 0.01F, ink.edge(), a, 0.2F);
                    }

                    last = q;
                }
            }
        });
    }

    static void sword(CineFX.Brush b, Vec3 grip, Vec3 d, Vec3 flat, float w, int form) {
        boolean big = form == 13;
        boolean black = form == 16;
        d = d.normalize();
        Vec3 x = flat.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : flat.normalize();
        Vec3 z = d.cross(x).normalize();
        double len = big ? 2.0 : 1.75;
        double wide = (big ? 0.2 : 0.075) * (double)w;
        Vec3 tip = grip.add(d.scale(len * (double)w));
        Vec3 base = grip.add(d.scale(0.1));
        int steel = black ? 1381146 : 14541802;
        int back = black ? 3811892 : 1447965;

        for (Vec3 s : new Vec3[]{x, z.scale(big ? 0.12 : 0.4)}) {
            Vec3 e = s.scale(wide);
            b.solid(
                base.add(e),
                tip.add(e.scale(0.2)),
                tip.subtract(d.scale(0.4 * (double)w)).subtract(e.scale(0.2)),
                base.subtract(e.scale(0.2)),
                steel,
                1.0F
            );
            b.solid(
                base.subtract(e.scale(0.2)),
                tip.subtract(d.scale(0.4 * (double)w)).subtract(e.scale(0.2)),
                tip.subtract(d.scale(0.5 * (double)w)).subtract(e),
                base.subtract(e),
                back,
                1.0F
            );
            b.solid(
                grip.add(e.scale(0.4)), base.add(e.scale(0.4)), base.subtract(e.scale(0.4)), grip.subtract(e.scale(0.4)), 15262418, 1.0F
            );
            b.solid(
                grip.subtract(d.scale(0.55)).add(e.scale(0.4)),
                grip.add(e.scale(0.4)),
                grip.subtract(e.scale(0.4)),
                grip.subtract(d.scale(0.55)).subtract(e.scale(0.4)),
                15262418,
                1.0F
            );
        }
    }

    private static void spinblade(Cinema.Play p, int life, float w, IchigoFX.Ink ink) {
        CineFX.add(life, (b, t) -> {
            LivingEntity a = p.actor();
            if (a != null) {
                Vec3 c = a.getPosition(b.partial).add(0.0, (double)a.getBbHeight() * 1.25, 0.0);
                float grow = IchigoFX.ease(t / 8.0F);
                float an = t * (0.5F + 0.5F * sat(t / (float)life));
                Vec3 d = round((double)an, 1.0, 0.12 * Math.sin((double)an));
                Vec3 g = c.add(d.scale(1.5 * (double)grow * (double)w));
                b.solid(c.add(0.0, 0.05, 0.0), g.add(0.0, 0.05, 0.0), g.add(0.0, -0.05, 0.0), c.add(0.0, -0.05, 0.0), 16052712, 1.0F);
                sword(b, g, d, round((double)an + 1.57, 1.0, 0.0), 1.1F, p.script.form);

                for (int i = 0; i < 12; i++) {
                    Vec3 q = c.add(round((double)an - (double)i * 0.13, 3.6 * (double)grow * (double)w, 0.0));
                    Vec3 z = c.add(round((double)an - (double)(i + 1) * 0.13, 3.6 * (double)grow * (double)w, 0.0));
                    b.ribbon(CineFX.STREAK, q, z, 0.3F, 0.3F, ink.glow(), 1.0F - (float)i / 12.0F, 1.0F - (float)(i + 1) / 12.0F);
                    b.ribbon(CineFX.STREAK, q, z, 0.1F, 0.1F, 16777215, 1.0F - (float)i / 12.0F, 1.0F - (float)(i + 1) / 12.0F);
                }

                b.disc(CineFX.RING, c, UP, 3.9F * grow * w, an, ink.edge(), 0.6F);
            }
        }, () -> {
            LivingEntity a = p.actor();
            if (a != null) {
                for (int i = 0; i < CineFX.amount(4.0); i++) {
                    double an = CineFX.R.nextDouble() * 6.28;
                    Vec3 q = a.position().add(round(an, 2.8, 0.2));
                    CineFX.puff(q, round(an + 1.8, 0.24, 0.04), 0.5F, 0.06F, 20, CineFX.dust(CineFX.ground(q), q), 0.55F);
                }
            }
        });
    }

    private static void thrown(Cinema.Play p, int life, float w, IchigoFX.Ink ink, int flight, boolean cloth) {
        Vec3 from = hand(p, 1.0F);
        if (from != null) {
            CineFX.add(
                life,
                (b, t) -> {
                    Vec3 v = prey(p, b.partial);
                    Vec3 a = hand(p, b.partial);
                    if (v != null && a != null) {
                        float k = sat(t / (float)flight);
                        Vec3 d = v.subtract(from).normalize();
                        Vec3 tip = from.lerp(v.add(d.scale(0.5)), (double)k);
                        Vec3 grip = tip.subtract(d.scale(1.75 * (double)w));
                        sword(b, grip, d, UP, w, p.script.form);
                        if (k < 1.0F) {
                            beamlet(b, grip.subtract(d.scale(4.0)), tip, 0.35F, ink, 0.9F);
                        }

                        if (cloth) {
                            for (int i = 0; i < 24; i++) {
                                double q0 = (double)i / 24.0;
                                double q1 = (double)(i + 1) / 24.0;
                                Vec3 g = grip.subtract(d.scale(0.5));
                                Vec3 x = a.lerp(g, q0).add(0.0, 0.24 * Math.sin(q0 * 12.0 - (double)t) * q0 * (1.0 - q0) * 4.0, 0.0);
                                Vec3 z = a.lerp(g, q1).add(0.0, 0.24 * Math.sin(q1 * 12.0 - (double)t) * q1 * (1.0 - q1) * 4.0, 0.0);
                                b.solid(
                                    x.add(0.0, 0.09, 0.0),
                                    z.add(0.0, 0.09, 0.0),
                                    z.add(0.0, -0.09, 0.0),
                                    x.add(0.0, -0.09, 0.0),
                                    i % 2 == 0 ? 16052712 : 14209988,
                                    1.0F
                                );
                            }
                        }
                    }
                }
            );
        }
    }

    private static void wheel(Function<CineFX.Brush, Vec3> where, int life, float w0, float w1, IchigoFX.Ink ink) {
        CineFX.add(
            life,
            (b, t) -> {
                b.clock = t;
                Vec3 c = where.apply(b);
                if (c != null) {
                    float s = Mth.lerp(sat(t / (float)life), w0, w1);
                    float an = -t * 0.95F;
                    float a = sat(((float)life - t) / 2.0F + 0.3F);
                    Vec3 n = new Vec3(0.25, 1.0, 0.1).normalize();
                    Vec3 x = n.cross(new Vec3(0.0, 0.0, 1.0)).normalize();
                    Vec3 y = n.cross(x);

                    for (int i = 0; i < 4; i++) {
                        double q = (double)an + (double)i * Math.PI / 2.0;
                        Vec3 d = x.scale(Math.cos(q)).add(y.scale(Math.sin(q)));
                        Vec3 e = x.scale(-Math.sin(q)).add(y.scale(Math.cos(q)));
                        Vec3 k = c.add(d.scale((double)s));
                        Vec3 l = k.add(e.scale((double)s * 0.75));
                        b.solid(
                            c.add(e.scale((double)s * 0.14)),
                            k.add(e.scale((double)s * 0.14)),
                            k.subtract(e.scale((double)s * 0.14)),
                            c.subtract(e.scale((double)s * 0.14)),
                            724498,
                            a
                        );
                        b.solid(
                            k.add(d.scale((double)s * 0.13)),
                            l,
                            k.subtract(d.scale((double)s * 0.17)),
                            k.subtract(e.scale((double)s * 0.14)),
                            724498,
                            a
                        );
                        b.ribbon(CineFX.STREAK, c, k, 0.1F * s, 0.16F * s, ink.glow(), a, a);
                        b.ribbon(CineFX.STREAK, k, l, 0.2F * s, 0.0F, ink.edge(), a, a * 0.4F);
                    }

                    b.disc(CineFX.RING, c, n, s * 1.35F, an, ink.glow(), a);
                    b.disc(CineFX.RING, c, n, s * 1.1F, an * 0.7F, 16777215, a * 0.7F);
                    b.disc(CineFX.GLOW, c, n, s * 1.7F, 0.0F, ink.glow(), a * 0.6F);
                }
            }
        );
    }

    private static void thread(Cinema.Play p, Vec3 from, int life, float w, IchigoFX.Ink ink) {
        Vec3 v0 = prey(p, 1.0F);
        if (v0 != null) {
            Vec3 to = v0.add(v0.subtract(from));
            CineFX.add(life, (b, t) -> {
                Vec3 v = prey(p, b.partial);
                if (v != null) {
                    float in = IchigoFX.ease(t / 3.0F);
                    float end = sat(((float)life - t) / 7.0F);
                    float tight = 1.0F - end;
                    Vec3 a = from.lerp(v, (double)(tight * tight));
                    Vec3 z = to.lerp(v, (double)(tight * tight));

                    for (Vec3 q : new Vec3[]{a, z}) {
                        Vec3 m = v.lerp(q, (double)in);
                        b.ribbon(CineFX.STREAK, v, m, 0.1F * w, 0.1F * w, ink.glow(), 1.0F, 0.9F);
                        b.ribbon(CineFX.STREAK, v, m, 0.035F * w, 0.035F * w, 16777215, 1.0F, 1.0F);
                        b.board(CineFX.FLARE, m, 0.5F * w, t * 0.1F, ink.edge(), 0.9F);
                    }
                }
            });
        }
    }

    static void mugetsu(Vec3 from, Vec3 way, Vec3 side, float w, int life) {
        CineFX.add(
            life,
            (b, t) -> {
                float k = IchigoFX.ease(t / ((float)life * 0.75F));
                float rise = IchigoFX.ease(t / 9.0F);
                float out = sat(((float)life - t) / 9.0F);
                Vec3 c = from.add(way.scale((double)(3.0F + 34.0F * k)));

                for (int layer = 0; layer < 3; layer++) {
                    Vec3 lo = null;
                    Vec3 hi = null;

                    for (int i = 0; i <= 44; i++) {
                        double u = (double)i / 44.0 * 2.0 - 1.0;
                        double bow = 1.0 - u * u;
                        double tall = (double)(w * rise)
                            * (0.35 + 0.65 * bow)
                            * (0.72 + 0.4 * (double)h(i * 3 + layer + (int)((double)t * 0.6)))
                            * (1.0 - (double)layer * 0.16);
                        Vec3 g = c.add(side.scale(u * (6.0 + (double)w * 1.15 * (double)k)))
                            .add(way.scale((double)(-layer) * 2.2 - 9.0 * u * u * (double)k))
                            .add(0.0, -2.0, 0.0);
                        Vec3 q = g.add(way.scale(-1.5)).add(0.0, tall + 2.0, 0.0);
                        if (lo != null) {
                            b.solid(lo, g, q, hi, layer == 1 ? 657168 : 0, out);
                        }

                        if (lo != null) {
                            b.ribbon(CineFX.STREAK, hi, q, 0.28F, 0.28F, 8018872, out * 0.55F, out * 0.55F);
                        }

                        lo = g;
                        hi = q;
                    }
                }

                for (int i = 0; i < 30; i++) {
                    float qx = (t * 0.05F + h(i)) % 1.0F;
                    Vec3 s = c.add(side.scale(((double)h(i + 40) - 0.5) * (double)w * 2.0 * (double)k))
                        .add(way.scale((double)(-18.0F * qx)))
                        .add(0.0, (double)(w * h(i + 80) * rise), 0.0);
                    b.solid(
                        s,
                        s.add(0.0, 0.4, 0.0),
                        s.add(way.scale(-5.0)).add(0.0, 0.1, 0.0),
                        s.add(way.scale(-5.0)),
                        0,
                        out * (1.0F - qx)
                    );
                }
            }
        );
    }

    static void darkpillar(Cinema.Play p, float w, int life, IchigoFX.Ink ink) {
        CineFX.add(life, (b, t) -> {
            LivingEntity a = p.actor();
            if (a != null) {
                Vec3 foot = a.getPosition(b.partial).add(0.0, 1.9, 0.0);
                float in = IchigoFX.ease(t / 12.0F);
                float out = sat(((float)life - t) / 4.0F);
                Vec3 s = new Vec3(b.right).multiply(1.0, 0.0, 1.0).normalize();
                Vec3 l = null;
                Vec3 r = null;

                for (int i = 0; i <= 20; i++) {
                    double y = (double)i / 20.0 * 26.0 * (double)in;
                    double k = (double)w * (0.12 + 0.75 * (double)i / 20.0) * (0.8 + 0.35 * (double)h(i + (int)((double)t * 0.9)));
                    Vec3 q = foot.add(0.0, y, 0.0);
                    Vec3 l1 = q.subtract(s.scale(k));
                    Vec3 r1 = q.add(s.scale(k));
                    if (l != null) {
                        b.solid(l, r, r1, l1, 0, out);
                        b.ribbon(CineFX.STREAK, l, l1, 0.16F, 0.16F, 9071312, out * 0.7F, out * 0.7F);
                        b.ribbon(CineFX.STREAK, r, r1, 0.16F, 0.16F, 9071312, out * 0.7F, out * 0.7F);
                    }

                    l = l1;
                    r = r1;
                }
            }
        });
    }

    static void eclipse(Function<CineFX.Brush, Vec3> where, Function<CineFX.Brush, Float> big, int life, IchigoFX.Ink ink) {
        CineFX.add(
            life,
            (b, t) -> {
                b.clock = t;
                Vec3 c = where.apply(b);
                float s = big.apply(b);
                float a = sat(((float)life - t) / 3.0F);
                if (!(s < 0.05F)) {
                    ball(b, c, s, 327939, a);
                    b.board(CineFX.GLOW, b.behind(c, (double)(s + 1.0F)), s * 3.4F, 0.0F, ink.glow(), a * 0.28F);

                    for (int i = 0; i < 3; i++) {
                        b.board(
                            CineFX.RING,
                            c,
                            s * (1.32F + 0.1F * (float)i + 0.03F * Mth.sin(t * 0.4F + (float)i)),
                            t * 0.02F * (float)(i - 1),
                            i == 1 ? 16777215 : ink.glow(),
                            a
                        );
                    }

                    Vec3 x = new Vec3(b.right);
                    Vec3 y = new Vec3(b.up);

                    for (int i = 0; i < 26; i++) {
                        double an = (double)i * 0.2417 * 1.0 + (double)t * 0.012;
                        double len = (double)s * (0.3 + 1.1 * (double)h(i + (int)((double)t * 0.3)));
                        Vec3 d = x.scale(Math.cos(an)).add(y.scale(Math.sin(an)));
                        b.ribbon(
                            CineFX.STREAK,
                            c.add(d.scale((double)s * 0.98)),
                            c.add(d.scale((double)s + len)),
                            s * 0.09F,
                            0.0F,
                            i % 4 == 0 ? 16769232 : ink.glow(),
                            a,
                            0.0F
                        );
                    }
                }
            }
        );
    }

    private static void crown(Vec3 at, float w, int life, int fall, IchigoFX.Ink ink) {
        CineFX.add(life, (b, t) -> {
            float in = fall > 0 ? 1.0F : IchigoFX.ease(t / 14.0F);
            float k = fall > 0 ? sat(t / (float)fall) : 0.0F;
            float a = in * sat(((float)life - t) / 3.0F);
            float tight = fall > 0 ? 1.0F - 0.58F * sat((t - (float)fall - 6.0F) / (float)(life - fall - 6)) : 1.0F;
            Vec3 c = at.add(0.0, fall > 0 ? (double)(16.0F * (1.0F - k * k * k)) : 0.0, 0.0);
            double s = (double)(w * tight);
            double turn = (double)t * (fall > 0 ? 0.03 : 0.012);
            int n = 24;

            for (int i = 0; i < n; i++) {
                double u = (double)i * Math.PI * 2.0 / (double)n + turn;
                double v = (double)(i + 1) * Math.PI * 2.0 / (double)n + turn;
                double m = (u + v) / 2.0;
                Vec3 p = c.add(round(u, s, 0.0));
                Vec3 q = c.add(round(v, s, 0.0));
                double tall = i % 4 == 0 ? 2.6 : (i % 2 == 0 ? 1.6 : 0.9);
                Vec3 tip = c.add(round(m, s * 1.12, 0.8 + tall * (double)w / 4.0));
                b.solid(p, q, q.add(0.0, 0.8, 0.0), p.add(0.0, 0.8, 0.0), i % 2 == 0 ? 14721564 : 12155408, a);
                b.solid(p.add(0.0, 0.8, 0.0), q.add(0.0, 0.8, 0.0), tip, tip, i % 2 == 0 ? 16765266 : 14721564, a);
                b.ribbon(CineFX.STREAK, p.add(0.0, 0.8, 0.0), tip, 0.07F, 0.02F, 16774864, a, a);
                b.ribbon(CineFX.STREAK, p, q, 0.12F, 0.12F, ink.glow(), a, a);
                if (i % 4 == 0) {
                    b.board(CineFX.FLARE, tip, 1.1F, t * 0.05F, 16777215, a * 0.9F);
                }

                if (i % 4 == 2) {
                    b.board(CineFX.GLOW, c.add(round(m, s * 1.02, 0.4)), 0.5F, 0.0F, 16726570, a);
                }
            }

            b.disc(CineFX.GLOW, c, UP, (float)s * 1.5F, 0.0F, ink.glow(), a * 0.5F);
            if (fall == 0) {
                for (int i = 0; i < 9; i++) {
                    Vec3 qx = c.add(round((double)i * 0.7 + 0.2, s * 0.8 * (double)h(i), 0.0));
                    b.ribbon(CineFX.STREAK, qx, qx.add(0.0, -16.0, 0.0), 0.5F, 1.1F, ink.edge(), a * 0.16F, 0.0F);
                }
            }
        });
    }

    private static void spears(Vec3 at, int n, int life, int every, double wide, IchigoFX.Ink ink) {
        CineFX.add(life, (b, t) -> {
            float out = sat(((float)life - t) / 4.0F);

            for (int i = 0; i < n; i++) {
                float s = t - (float)(i * every);
                if (s < 0.0F) {
                    break;
                }

                float k = sat(s / 4.0F);
                Vec3 lean = round((double)i * 2.4, 0.22, 1.0).normalize();
                Vec3 foot = at.add(round((double)i * 2.4, wide * Math.sqrt(((double)i + 0.4) / (double)n), 0.0));
                Vec3 q = foot.add(lean.scale((double)(20.0F * (1.0F - k))));
                beamlet(b, q, q.add(lean.scale(every > 1 ? 5.2 : 3.4)), every > 1 ? 0.36F : 0.2F, ink, out);
                if (s > 4.0F && s < 11.0F) {
                    b.disc(CineFX.RING, foot.add(0.0, 0.12, 0.0), UP, (s - 3.0F) * (every > 1 ? 0.5F : 0.28F), 0.0F, ink.glow(), 1.0F - (s - 4.0F) / 7.0F);
                }
            }
        });
    }

    private static void split(Vec3 at, Vec3 dir, float len, int life, IchigoFX.Ink ink) {
        Vec3 d = dir.normalize();
        CineFX.add(life, (b, t) -> {
            float k = IchigoFX.ease(t / 4.0F);
            float a = sat(((float)life - t) / ((float)life * 0.6F));
            float w = 0.05F + len * 0.011F * a;

            for (int s = -1; s <= 1; s += 2) {
                Vec3 e = at.add(d.scale((double)((float)s * len * k)));
                b.ribbon(CineFX.STREAK, at, e, w * 4.0F, 0.02F, ink.glow(), a * 0.9F, a * 0.3F);
                b.ribbon(CineFX.STREAK, at, e, w * 1.7F, 0.02F, ink.edge(), a, a);
                b.ribbon(CineFX.STREAK, at, e, w * 0.7F, 0.01F, 16777215, a, a);
            }
        });
    }

    private static void konso(Cinema.Play p, float w, int life, IchigoFX.Ink ink) {
        CineFX.add(
            life,
            (b, t) -> {
                LivingEntity v = p.victim();
                LivingEntity a = p.actor();
                if (v != null && a != null) {
                    Vec3 f = v.getPosition(b.partial).add(0.0, (double)v.getBbHeight() * 0.86, 0.0);
                    Vec3 n = a.getPosition(b.partial).add(0.0, 1.6, 0.0).subtract(f).normalize();
                    f = f.add(n.scale(0.45));
                    float in = IchigoFX.ease(t / 7.0F);
                    float o = in * sat(((float)life - t) / 6.0F);
                    b.disc(CineFX.RING, f, n, w * in, t * 0.05F, 16777215, o);
                    b.disc(CineFX.RING, f, n, w * 0.66F * in, -t * 0.08F, ink.glow(), o);
                    b.disc(CineFX.RING, f, n, w * 1.7F * in, t * 0.02F, ink.edge(), o * 0.6F);
                    b.disc(CineFX.FLARE, f, n, w * 0.9F * in, t * 0.03F, ink.edge(), o);
                    Vec3 x = n.cross(UP).normalize();
                    Vec3 y = x.cross(n);

                    for (int i = 0; i < 8; i++) {
                        double an = (double)i * Math.PI / 4.0 + (double)t * 0.02;
                        Vec3 q = x.scale(Math.cos(an)).add(y.scale(Math.sin(an)));
                        b.ribbon(
                            CineFX.STREAK,
                            f.add(q.scale((double)w * 0.7 * (double)in)),
                            f.add(q.scale((double)w * 1.6 * (double)in)),
                            0.05F,
                            0.01F,
                            16777215,
                            o,
                            0.0F
                        );
                    }
                }
            }
        );
    }

    static void butterflies(Function<CineFX.Brush, Vec3> who, float w, int life, IchigoFX.Ink ink) {
        int n = Math.min(70, (int)(w * 12.0F));
        CineFX.add(
            life,
            (b, t) -> {
                Vec3 c = who.apply(b);
                if (c != null) {
                    for (int i = 0; i < n; i++) {
                        double an = (double)i * 2.4 + (double)t * (0.05 + 0.05 * (double)h(i));
                        double d = 0.8 + (double)(w * h(i + 20)) * (0.6 + 0.4 * Math.sin((double)t * 0.05 + (double)i));
                        double y = ((double)h(i + 60) - 0.4) * (double)w * 1.3 + 0.3 * Math.sin((double)t * 0.2 + (double)i);
                        Vec3 q = c.add(round(an, d, y));
                        Vec3 f = round(an + 1.6, 0.17, 0.05);
                        Vec3 s = round(an, 0.2, 0.0);
                        double flap = Math.sin((double)t * 1.1 + (double)(i * 2)) * 0.17;
                        float a = Math.min(1.0F, t / 8.0F) * sat(((float)life - t) / 8.0F);

                        for (int k = -1; k <= 1; k += 2) {
                            Vec3 e = s.scale((double)k).add(0.0, Math.abs(flap) + 0.02, 0.0);
                            b.solid(
                                q.add(f.scale(0.6)),
                                q.add(e.scale(1.1)).add(f),
                                q.add(e).subtract(f.scale(0.7)),
                                q.subtract(f.scale(0.6)),
                                k > 0 ? 657424 : 1511711,
                                a
                            );
                        }

                        if (i % 3 == 0) {
                            b.board(CineFX.GLOW, q, 0.3F, 0.0F, ink.glow(), a * 0.6F);
                        }
                    }
                }
            }
        );
    }

    private static void negacion(Vec3 at, int life) {
        CineFX.add(
            life,
            (b, t) -> {
                float in = sat(t / 6.0F);
                float a = in * sat(((float)life - t) / 6.0F);
                double w = 1.7;
                double top = 46.0;
                double y0 = top * (double)(1.0F - in);

                for (int l = 0; l < 2; l++) {
                    double s = w * (l == 0 ? 1.0 : 0.62);
                    Vec3[] c = new Vec3[]{at.add(-s, y0, -s), at.add(s, y0, -s), at.add(s, y0, s), at.add(-s, y0, s)};

                    for (int i = 0; i < 4; i++) {
                        Vec3 p = c[i];
                        Vec3 q = c[(i + 1) % 4];
                        Vec3 u = new Vec3(0.0, top - y0, 0.0);
                        b.solid(p, q, q.add(u), p.add(u), l == 0 ? 16769658 : 16775120, a * (l == 0 ? 0.24F : 0.2F));
                        b.ribbon(CineFX.STREAK, p, p.add(u), 0.12F, 0.12F, 16774072, a, a);
                    }
                }

                b.disc(CineFX.GLOW, at.add(0.0, 0.12, 0.0), UP, 5.0F, 0.0F, 16766810, a * 0.8F);

                for (int i = 0; i < 26; i++) {
                    float k = (t * 0.012F + h(i)) % 1.0F;
                    b.board(
                        CineFX.GLOW,
                        at.add(((double)h(i + 9) - 0.5) * 3.0, (double)(k * 16.0F), ((double)h(i + 19) - 0.5) * 3.0),
                        0.11F,
                        0.0F,
                        16777215,
                        a * (1.0F - k)
                    );
                }
            }
        );
    }

    private static void cocoon(Cinema.Play p, float w, int life) {
        IchigoFX.Ink ink = IchigoFX.ink(45);
        CineFX.add(
            life,
            (b, t) -> {
                LivingEntity a = p.actor();
                if (a != null) {
                    Vec3 c = a.getPosition(b.partial).add(0.0, 1.05, 0.0);
                    float o = Math.min(1.0F, t / 12.0F) * sat(((float)life - t) / 2.0F);
                    float k = t / (float)life;

                    for (int i = 0; i < 9; i++) {
                        for (int j = 0; j < 16; j++) {
                            if (!(h(i * 31 + j) > 0.32F + 0.5F * Math.min(1.0F, t / 20.0F))) {
                                double y0 = Math.cos((double)i * Math.PI / 9.0);
                                double y1 = Math.cos((double)(i + 1) * Math.PI / 9.0);
                                double r0 = Math.sin((double)i * Math.PI / 9.0) * (double)w;
                                double r1 = Math.sin((double)(i + 1) * Math.PI / 9.0) * (double)w;
                                double u = ((double)j + (double)t * 0.02) * Math.PI / 8.0;
                                double v = u + (Math.PI / 8);
                                b.solid(
                                    c.add(round(u, r0, y0 * 1.35)),
                                    c.add(round(v, r0, y0 * 1.35)),
                                    c.add(round(v, r1, y1 * 1.35)),
                                    c.add(round(u, r1, y1 * 1.35)),
                                    (i + j) % 2 == 0 ? 16777215 : 14277868,
                                    o * 0.4F
                                );
                            }
                        }
                    }

                    b.board(CineFX.GLOW, b.behind(c, 0.8), 2.2F + 2.4F * k, 0.0F, ink.glow(), o * (0.4F + 0.5F * k));

                    for (int i = 0; i < 3; i++) {
                        b.disc(
                            CineFX.RING,
                            c,
                            new Vec3(Math.sin((double)(i * 2) + (double)t * 0.03), 1.0, Math.cos((double)(i * 2) + (double)t * 0.03)),
                            w * (1.25F + 0.2F * (float)i),
                            t * 0.03F,
                            16777215,
                            o * 0.6F
                        );
                    }

                    b.board(CineFX.FLARE, c.add(0.0, 0.25, 0.0), 0.5F + 1.6F * k, t * 0.04F, 10473727, o);
                }
            }
        );
    }

    static void orb(Function<CineFX.Brush, Vec3> where, float w, int life, IchigoFX.Ink ink, boolean inside) {
        CineFX.add(
            life,
            (b, t) -> {
                Vec3 c = where.apply(b);
                if (c != null) {
                    float k = t / (float)life;
                    float s = w * (0.15F + 0.85F * k) * (1.0F + 0.07F * Mth.sin(t * 2.1F));
                    float a = sat(((float)life - t) / 2.0F);
                    b.board(CineFX.GLOW, c, s * 2.4F, 0.0F, ink.glow(), a);
                    if (!inside) {
                        ball(b, c, s * 0.5F, ink.body(), a);
                    }

                    b.board(CineFX.RING, c, s * 0.8F, t * 0.2F, ink.edge(), a);
                    b.board(CineFX.GLOW, c, s * 0.7F, 0.0F, 16777215, a * (inside ? 1.0F : 0.7F));

                    for (int i = 0; i < 24; i++) {
                        float u = (t * 0.07F + h(i)) % 1.0F;
                        Vec3 d = round((double)i * 2.4, 1.0, (double)(h(i + 30) * 2.0F - 1.0F)).normalize();
                        double near = inside ? (double)(s * u * 2.0F) : (double)s * (3.6 * (double)(1.0F - u) + 0.3);
                        double far = inside ? near + (double)s * 0.9 : near + (double)s * 0.8;
                        b.ribbon(
                            CineFX.STREAK,
                            c.add(d.scale(near)),
                            c.add(d.scale(far)),
                            0.05F * w,
                            0.0F,
                            i % 3 == 0 ? 16777215 : ink.glow(),
                            a * (inside ? 1.0F - u : u),
                            0.0F
                        );
                    }
                }
            }
        );
    }

    private static void cloud(CineFX.Brush b, Vec3 at, float w, float t, int life, IchigoFX.Ink ink) {
        float a = Math.min(1.0F, t / 14.0F) * sat(((float)life - t) / 10.0F);

        for (int i = 0; i < 34; i++) {
            Vec3 q = at.add(round((double)i * 2.4 + (double)t * 0.012, (double)w * 1.7 * Math.sqrt((double)i / 34.0), (double)(15.0F + 2.0F * h(i))));
            boolean flash = h(i + (int)(t / 3.0F) * 7) > 0.9F;
            b.board(
                CineFX.SMOKE,
                q,
                4.6F + 2.0F * h(i + 3),
                (float)i,
                flash ? IchigoFX.mix(ink.glow(), 16777215, 0.5F) : 1711142,
                a * 0.85F,
                (float)(i & 1) * 0.5F,
                (float)(i >> 1 & 1) * 0.5F,
                (float)(i & 1) * 0.5F + 0.5F,
                (float)(i >> 1 & 1) * 0.5F + 0.5F
            );
            if (flash) {
                b.board(CineFX.GLOW, q, 5.0F, 0.0F, ink.glow(), a * 0.7F);
            }
        }
    }

    private static void bands(Cinema.Play p, int broken, int life) {
        CineFX.add(
            life,
            (b, t) -> {
                LivingEntity a = p.actor();
                if (a != null) {
                    Vec3 c = a.getPosition(b.partial).add(0.0, 0.1, 0.0);

                    for (int i = 0; i < 6; i++) {
                        float snap = broken == 0 ? -1.0F : t - (float)broken - (float)(i * 7);
                        float o = broken == 0 ? IchigoFX.ease((t - (float)(i * 3)) / 8.0F) : (snap > 0.0F ? sat(1.0F - snap / 12.0F) : 1.0F);
                        if (!(o <= 0.0F)) {
                            double y = 0.25 + (double)i * 0.3;
                            double d = 0.55 + (broken == 0 ? (double)(2.0F * (1.0F - o)) : (double)Math.max(0.0F, snap) * 0.13);
                            Vec3 l = null;

                            for (int j = 0; j <= 16 && (!(snap > 0.0F) || !((float)j > 16.0F - snap)); j++) {
                                Vec3 q = c.add(
                                    round(
                                        (double)j * Math.PI / 8.0 + (double)i + (snap > 0.0F ? (double)snap * 0.1 : 0.0),
                                        d,
                                        y + 0.16 * Math.sin((double)j * 0.8 + (double)(i * 2))
                                    )
                                );
                                if (l != null) {
                                    b.solid(
                                        l.add(0.0, 0.09, 0.0),
                                        q.add(0.0, 0.09, 0.0),
                                        q.add(0.0, -0.09, 0.0),
                                        l.add(0.0, -0.09, 0.0),
                                        j % 5 == 0 ? 15263472 : 526091,
                                        o
                                    );
                                    b.ribbon(CineFX.STREAK, l, q, 0.16F, 0.16F, 8015103, o * 0.35F, o * 0.35F);
                                }

                                l = q;
                            }

                            if (snap > 0.0F) {
                                b.disc(CineFX.RING, c.add(0.0, y, 0.0), UP, 0.6F + snap * 0.35F, 0.0F, 12033279, o);
                            }
                        }
                    }
                }
            }
        );
    }

    static void neck(CineFX.Brush b, Vec3 a, Vec3 m, Vec3 z, float w, int light, int deep, float o) {
        Vec3 l = a;

        for (int i = 1; i <= 16; i++) {
            double k = (double)i / 16.0;
            Vec3 q = a.scale((1.0 - k) * (1.0 - k)).add(m.scale(2.0 * k * (1.0 - k))).add(z.scale(k * k));
            Vec3 d = q.subtract(l);
            Vec3 s = d.cross(q.subtract(b.eye)).normalize().scale((double)w * (1.15 - 0.4 * k));
            b.solid(l.add(s), q.add(s), q.subtract(s.scale(0.1)), l.subtract(s.scale(0.1)), light, o);
            b.solid(l.subtract(s.scale(0.1)), q.subtract(s.scale(0.1)), q.subtract(s), l.subtract(s), deep, o);
            l = q;
        }
    }

    static void jaw(CineFX.Brush b, Vec3 at, Vec3 look, float t, float size, IchigoFX.Ink ink, float a) {
        Matrix4f m = b.at(at).rotateY((float)Math.atan2(look.x, look.z)).rotateX((float)(-Math.atan2(look.y, look.horizontalDistance())));
        NineFX.jaws(b.out.getBuffer(IchigoFX.Paint.PEN), m, ink, t, size, a);
        b.board(CineFX.GLOW, at, size * 1.3F, 0.0F, ink.glow(), a * 0.45F);
    }

    private static void heads(Cinema.Play p, float w, int life) {
        IchigoFX.Ink ink = IchigoFX.ink(48);
        Vec3 way = p.ground.dir();
        Vec3 side = new Vec3(-way.z, 0.0, way.x);
        CineFX.add(
            life,
            (b, t) -> {
                LivingEntity e = p.actor();
                Vec3 v = prey(p, b.partial);
                if (e != null && v != null) {
                    Vec3 root = e.getPosition(b.partial).add(0.0, 1.2, 0.0);
                    float o = sat(((float)life - t) / 5.0F);

                    for (int i = 0; i < 6; i++) {
                        float in = IchigoFX.ease((t - (float)(i * 2)) / 12.0F);
                        if (!(in <= 0.0F)) {
                            double s = (double)i - 2.5;
                            Vec3 home = root.add(side.scale(s * 1.7))
                                .add(way.scale(1.6 + 0.4 * Math.sin((double)t * 0.09 + (double)i)))
                                .add(0.0, 4.4 - Math.abs(s) * 0.8 + 0.4 * Math.sin((double)t * 0.13 + (double)(i * 2)), 0.0);
                            double far = home.distanceTo(v);
                            double bite = Math.max(0.0, 1.0 - far / 6.5);
                            Vec3 z = root.lerp(home.lerp(v, bite * 1.35 > 1.0 ? 1.0 : bite * 1.35), (double)in);
                            neck(
                                b,
                                root,
                                root.add(side.scale(s * 1.3)).subtract(way.scale(1.6)).add(0.0, 2.4, 0.0),
                                z,
                                0.3F * w,
                                15591668,
                                5982840,
                                o
                            );
                            jaw(b, z, v.subtract(z).normalize(), t * 2.0F + (float)(i * 5), 0.85F * w, ink, o);
                        }
                    }
                }
            }
        );
    }

    private static void serpent(Cinema.Play p, Vec3 at, float w, int life) {
        IchigoFX.Ink ink = IchigoFX.ink(49);
        new ArrayList();
        CineFX.add(life, (b, t) -> {
            Vec3 v = prey(p, b.partial);
            if (v != null) {
                float in = IchigoFX.ease(t / 7.0F);
                float o = sat(((float)life - t) / 5.0F);
                Vec3 head = at.lerp(v, (double)in);
                Vec3 bend = at.lerp(v, 0.45).add(0.0, 3.5, 0.0);
                neck(b, at.add(0.0, -1.0, 0.0), bend, head, 0.62F * w, 2757712, 525074, o);

                for (int i = 0; i < 3; i++) {
                    Vec3 q = at.lerp(head, (double)i / 3.0);
                    b.board(CineFX.GLOW, q, 1.8F * w, 0.0F, ink.glow(), o * 0.4F);
                }

                jaw(b, head, head.subtract(bend).normalize(), t * 1.6F, 1.5F * w, ink, o);
            }
        }, () -> {
            for (int i = 0; i < CineFX.amount(3.0); i++) {
                BlockState g = CineFX.ground(at);
                CineFX.puff(at.add(r(), 0.3, r()), new Vec3(r() * 0.15, 0.2, r() * 0.15), 0.9F, 0.08F, 26, CineFX.dust(g, at), 0.6F);
                if (i == 0) {
                    CineFX.chunk(g, at, new Vec3(r() * 0.3, 0.6, r() * 0.3), 0.3F, 50);
                }
            }
        });
    }
}
