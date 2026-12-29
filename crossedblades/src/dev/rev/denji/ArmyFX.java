package dev.rev.denji;

import java.util.WeakHashMap;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class ArmyFX {
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
    private static final int FIRE = 16738846;
    private static final int BLAZE = 16765066;
    private static final WeakHashMap<Shade, ArmyFX.Cue> HISTORY = new WeakHashMap<>();

    ArmyFX() {
    }

    static void watch(Shade e, int kind, String action, float age) {
        if (!CineFX.capturing() && Minecraft.getInstance().player != null) {
            ArmyFX.Cue q = HISTORY.computeIfAbsent(e, k -> new ArmyFX.Cue());
            if (q.seen != e.tickCount) {
                q.seen = e.tickCount;
                if (e.distanceToSqr(Minecraft.getInstance().player) < 1600.0) {
                    SungFX.presence(e, kind, false);
                    aura(e, kind);
                }
            }

            if (action.isEmpty()) {
                q.name = "";
            } else {
                int t = Mth.floor(age + 0.01F);
                if (q.epoch != e.started || !q.name.equals(action)) {
                    q.epoch = e.started;
                    q.name = action;
                    q.last = Math.max(-1, t - 3);
                }

                if (t > q.last) {
                    Strike.S s = new Strike.S();
                    s.e = e;
                    s.f = kind;
                    s.ink = CineFX.ink(kind);
                    s.at = e.position();
                    s.aim = e.targetId();
                    s.own = false;
                    Entity v = e.level().getEntity(s.aim);
                    Vec3 way = v == null ? Vec3.ZERO : v.position().subtract(s.at).multiply(1.0, 0.0, 1.0);
                    s.way = way.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0.0F, e.yBodyRot) : way.normalize();
                    s.look = s.way;
                    s.side = new Vec3(-s.way.z, 0.0, s.way.x);

                    for (int i = q.last + 1; i <= t; i++) {
                        at(s, action, i, v instanceof LivingEntity l ? l : null);
                    }

                    q.last = t;
                }
            }
        }
    }

    private static void aura(Shade e, int kind) {
        double a = Math.toRadians((double)e.yBodyRot);
        Vec3 way = new Vec3(-Math.sin(a), 0.0, Math.cos(a));
        Vec3 side = new Vec3(-way.z, 0.0, way.x);
        Vec3 p = e.position();
        int c = Sung.color(kind);
        int n = e.tickCount;
        if (kind == 83 && n % 2 == 0) {
            CineFX.flame(
                p.add(0.0, 2.02, 0.0).add(way.scale(-0.12)),
                way.scale(-0.05).add(0.0, 0.045, CineFX.r() * 0.01),
                0.2F,
                0.006F,
                9,
                14686252,
                2753544,
                0.8F
            );
        }

        if (kind == 84 && n % 5 == 0) {
            SungFX.smoke(p.add(way.scale(-0.35)).add(0.0, 1.2, 0.0), 84, 1, 0.3, 0.03, 0.2F);
        }

        if (kind == 85 && n % 3 == 0) {
            CineFX.flame(
                p.add(side.scale((double)(n % 2 == 0 ? 1 : -1) * 0.62)).add(0.0, 1.95, 0.0),
                new Vec3(0.0, 0.06, 0.0),
                0.24F,
                0.006F,
                11,
                c,
                460046,
                0.75F
            );
        }

        if (kind == 86 && n % 9 == 0) {
            CineFX.puff(
                p.add(way.scale(1.5)).add(0.0, 1.15, 0.0),
                way.scale(0.05).add(0.0, 0.02, 0.0),
                0.24F,
                0.03F,
                14,
                IchigoFX.mix(c, 16777215, 0.4F),
                0.35F
            );
        }

        if (kind == 88 && n % 2 == 0) {
            CineFX.flame(
                p.add(side.scale(0.55)).add(0.0, 2.35, 0.0).add(way.scale(0.2)),
                new Vec3(CineFX.r() * 0.02, 0.06, CineFX.r() * 0.02),
                0.26F,
                0.006F,
                9,
                16738846,
                3802120,
                0.9F
            );
        }
    }

    private static void at(Strike.S s, String m, int t, LivingEntity v) {
        int f = s.f;
        int c = Sung.color(f);
        if (m.equals("rise")) {
            rise(s, t);
        } else if (m.equals("fade")) {
            if (t == 0) {
                JinFX.pool(b -> s.at, s.e.getBbWidth() * 2.2F, 14, f);
                SungFX.smoke(s.at.add(0.0, 0.3, 0.0), f, 18, (double)s.e.getBbWidth(), 0.09, 0.5F);
            }

            if (t > 0 && t % 3 == 0) {
                SungFX.smoke(s.at.add(0.0, Math.max(0.0, 1.6 - (double)t * 0.15), 0.0), f, 6, 0.5, 0.05, 0.42F);
            }
        } else if (m.startsWith("slash")) {
            int which = m.charAt(5) - '1';
            if (which >= 0 && which <= 2) {
                Vec3 there = v == null ? s.p(2.0, 0.0, 0.0) : v.position();
                Vec3 heart = v == null ? s.p(2.0, 1.1, 0.0) : there.add(0.0, (double)v.getBbHeight() * 0.6, 0.0);
                if (which < 2) {
                    int hit = Ranks.BEAT[f - 83][which];
                    if (t == hit - 1) {
                        switch (f) {
                            case 83:
                                if (which == 0) {
                                    SungFX.swing(s, 'L', 1.2F, 0.0F, 0.0, null);
                                } else {
                                    SungFX.needle(s, 1.2F, 0.2, 0.0F);
                                    CineFX.ghost(s.e, null, 7, 1317960, 0.45F);
                                }
                                break;
                            case 84:
                                claws(s, heart, which == 0 ? 0.7 : -0.6, 1.25F, 0.0F);
                                if (which == 1) {
                                    claws(s, heart, 2.4, 1.25F, 0.4F);
                                }

                                CineFX.ghost(s.e, null, 7, 926768, 0.4F);
                                break;
                            case 85:
                                if (which == 0) {
                                    whip(s, 'S', 3.4F);
                                } else {
                                    whip(s, 'O', 3.8F);
                                }
                                break;
                            case 86:
                                claws(s, heart, which == 0 ? 0.5 : 1.45, 1.9F, 0.0F);
                                break;
                            case 87:
                                SungFX.swing(s, (char)(which == 0 ? 'O' : 'L'), 1.35F, 0.0F, 0.0, null);
                                break;
                            default:
                                fireball(s.p(0.7, 1.9, 0.35), heart, which == 0 ? 0.55F : 0.8F, 3);
                        }
                    }

                    if (t == hit && (f == 86 || f == 87)) {
                        CineFX.shock(CineFX.under(heart).add(0.0, 0.06, 0.0), UP, f == 86 && which == 1 ? 3.6F : 2.2F, 9, 16777215, c);
                    }

                    if (f == 86 && which == 1 && t == hit) {
                        JinFX.thorns(CineFX.under(s.p(1.8, 0.4, 0.0)), 1.3F, 9, 0.9F, 9, f, Vec3.ZERO);
                    }

                    if (f == 88 && t == 1) {
                        sigil(s.p(0.85, 1.7, 0.2), s.way, 0.6F, hit + 1);
                    }
                } else {
                    switch (f) {
                        case 83:
                            if (t >= 1 && t <= 5 || t == 9 || t == 13) {
                                dash(s, 1317960);
                            }

                            if (t == 5) {
                                SungFX.swing(s, 'R', 1.4F, 0.0F, 0.0, null);
                            }

                            if (t == 10) {
                                SungFX.swing(s, 'L', 1.4F, 0.0F, 0.0, null);
                                SungFX.swing(s, 'L', 1.6F, 0.8F, 0.2, null);
                            }

                            if (t == 15) {
                                SungFX.swing(s, 'S', 1.6F, 0.0F, 0.0, null);
                                SungFX.swing(s, 'S', 1.4F, 0.4F, Math.PI, null);
                                JinFX.horizon(heart, s.side.add(0.0, 0.18, 0.0), 3.4F, 12, f, 0.4F);
                            }

                            if (t == 16) {
                                CineFX.shock(heart, s.way, 2.4F, 8, 16777215, c);
                            }
                            break;
                        case 84:
                            if (t == 2) {
                                SungFX.wings(s.e, s.way, f, 1.3F, 14);
                                CineFX.shock(s.at.add(0.0, 0.1, 0.0), UP, 2.6F, 8, 16777215, c);
                            }

                            if (t >= 3 && t <= 9 || t == 11 || t == 15) {
                                dash(s, 926768);
                            }

                            if (t == 7) {
                                claws(s, heart, 1.4, 1.7F, 0.0F);
                            }

                            if (t == 11) {
                                claws(s, heart, 0.5, 1.5F, 0.0F);
                                claws(s, heart, 2.6, 1.5F, 0.3F);
                            }

                            if (t == 15) {
                                for (int i = 0; i < 4; i++) {
                                    claws(s, heart.add(CineFX.ball().scale(0.35)), (double)i * 0.8 + 0.2, 1.8F, (float)i * 0.45F);
                                }
                            }

                            if (t == 17 && v != null) {
                                CineFX.add(
                                    12,
                                    (b, k) -> {
                                        Vec3 z = s.e.getPosition(b.partial).add(0.0, 1.2, 0.0);

                                        for (int ix = 0; ix < 6; ix++) {
                                            double u = (double)JinFX.unit((k - (float)ix * 0.7F) / 7.0F);
                                            if (u > 0.0 && u < 1.0) {
                                                b.board(
                                                    CineFX.GLOW,
                                                    heart.lerp(z, u).add(0.0, Math.sin(u * Math.PI) * (0.5 + (double)ix * 0.12), 0.0),
                                                    0.28F,
                                                    0.0F,
                                                    ix % 2 == 0 ? 6094768 : c,
                                                    1.0F
                                                );
                                            }
                                        }
                                    }
                                );
                            }
                            break;
                        case 85:
                            if (t == 4) {
                                CineFX.shock(s.p(0.0, 1.4, 0.0), s.way, 2.2F, 8, 16777215, c);
                            }

                            if (t == 8) {
                                chain(
                                    b -> s.e.getPosition(b.partial).add(s.side.scale(0.5)).add(0.0, 1.7, 0.0),
                                    b -> v == null ? heart : v.getPosition(b.partial).add(0.0, (double)v.getBbHeight() * 0.6, 0.0),
                                    10,
                                    c,
                                    f
                                );
                            }

                            if (t == 12 || t == 15) {
                                dash(s, 2363456);
                            }

                            if (t == 17) {
                                for (int i = 0; i < 3; i++) {
                                    SungFX.swing(s, 'S', 2.1F - 0.3F * (float)i, (float)i * 0.9F, (double)i * 2.1, null);
                                }

                                whip(s, 'S', 4.6F);
                            }

                            if (t == 19) {
                                CineFX.shock(s.at.add(0.0, 0.1, 0.0), UP, 7.0F, 12, 16777215, c);
                                JinFX.petals(s.at.add(0.0, 0.8, 0.0), f, 34, 4.0, Vec3.ZERO, 26);
                                JinFX.thorns(s.at, 3.4F, 13, 1.1F, 10, f, Vec3.ZERO);
                            }
                            break;
                        case 86:
                            if (t == 5 || t == 7 || t == 9) {
                                for (int i = 0; i < 2; i++) {
                                    CineFX.shock(s.p(1.4 + (double)i * 1.3, 1.3, 0.0), s.way, 1.6F + 1.4F * (float)i, 9, 16777215, c);
                                }
                            }

                            if (t == 5) {
                                CineFX.shock(s.at.add(0.0, 0.1, 0.0), UP, 8.0F, 14, 16777215, c);
                                SungFX.smoke(s.at, f, 20, 2.0, 0.1, 0.6F);
                            }

                            if (t >= 7 && t <= 14) {
                                dash(s, 1056328);
                            }

                            if (t == 15) {
                                claws(s, heart, 1.5, 2.6F, 0.0F);
                            }

                            if (t == 16) {
                                slam(s, 5.6F);
                            }
                            break;
                        case 87:
                            if (t == 4 || t == 7 || t == 10) {
                                Vec3 p = s.p(0.75, 1.35, -0.1);
                                Hit.star(p, s.way, 0.7F, 6, 9, c);
                                CineFX.shock(p, s.way, 3.0F, 9, 16777215, c);
                            }

                            if (t == 7) {
                                wall(s);
                                CineFX.shock(s.at.add(0.0, 0.1, 0.0), UP, 11.0F, 16, c, c);
                            }

                            if (t == 12 || t == 14) {
                                dash(s, 792632);
                            }

                            if (t == 16) {
                                SungFX.swing(s, 'O', 1.8F, 0.0F, 0.0, null);
                            }

                            if (t == 17) {
                                slam(s, 4.6F);
                            }
                            break;
                        default:
                            if (t == 2) {
                                sigil(s.at.add(0.0, 0.07, 0.0), UP, 2.6F, 28);
                                sigil(s.p(1.0, 2.3, 0.0), s.way, 1.1F, 24);
                            }

                            if (t == 11 || t == 17) {
                                fireball(s.p(0.9, 2.3, t == 11 ? 0.8 : -0.8), heart, 1.2F, 2);
                            }

                            if (t == 12 || t == 18) {
                                blaze(there, 1.4F, 10);
                            }

                            if (t == 17) {
                                sigil(there.add(0.0, 0.08, 0.0), UP, 2.9F, 10);
                            }

                            if (t == 23) {
                                for (int i = 0; i < 3; i++) {
                                    fireball(s.p(0.6, 5.5 + (double)i, (double)(i - 1) * 1.6), heart, 1.5F, 2);
                                }
                            }

                            if (t == 24) {
                                blaze(there, 3.0F, 20);
                                CineFX.shock(there.add(0.0, 0.1, 0.0), UP, 6.0F, 12, 16765066, 16738846);
                                CineFX.flash(heart, 2.4F, s.ink, 7);
                            }
                    }
                }
            }
        }
    }

    private static void rise(Strike.S s, int t) {
        int f = s.f;
        int c = Sung.color(f);
        float wide = s.e.getBbWidth() * 1.7F;
        if (t == 0) {
            SungFX.grave(b -> s.at, Math.max(1.1F, wide), 20, f);
            SungFX.pillar(s.at, wide * 0.7F, s.e.getBbHeight() * 2.1F, 13, f);
        }

        if (t == 1) {
            SungFX.hands(s.at, wide * 0.8F, 6, 0.6F, 13, f);
        }

        if (t < 11 && t % 2 == 0) {
            SungFX.smoke(s.at.add(0.0, (double)t * 0.14, 0.0), f, 8, (double)wide * 0.5, 0.1, 0.46F);
        }

        if (t == 8) {
            Vec3 eye = s.p(f == 86 ? 1.2 : 0.25, (double)s.e.getBbHeight() * (f == 86 ? 0.85 : 0.9), 0.0);

            for (int i = -1; i <= 1; i += 2) {
                Vec3 p = eye.add(s.side.scale(0.09 * (double)i));
                CineFX.add(9, (b, k) -> {
                    float a = 1.0F - k / 9.0F;
                    b.board(CineFX.FLARE, p, 0.42F * a, 0.4F, c, a);
                    b.board(CineFX.FLARE, p, 0.18F * a, 0.0F, 16184063, a);
                });
            }
        }

        if (t == 10) {
            CineFX.shock(s.at.add(0.0, 0.1, 0.0), UP, f != 86 && f != 87 ? 3.0F : 4.4F, 10, 16777215, c);
            if (f == 85) {
                SungFX.wings(s.e, s.way, f, 1.6F, 12);
            }
        }
    }

    private static void dash(Strike.S s, int dark) {
        if (s.e.tickCount % 2 == 0) {
            CineFX.ghost(s.e, null, 7, dark, 0.4F);
        }

        SungFX.smoke(s.p(-0.3, 0.3, 0.0), s.f, 3, 0.4, 0.03, 0.34F);
        CineFX.shock(s.p(-0.4, 1.1, 0.0), s.way, 1.1F, 6, 16777215, Sung.color(s.f));
    }

    private static void claws(Strike.S s, Vec3 at, double tilt, float size, float wait) {
        int c = Sung.color(s.f);
        Vec3 d = s.side.scale(Math.cos(tilt)).add(0.0, Math.sin(tilt), 0.0);
        Vec3 n = s.side.scale(-Math.sin(tilt)).add(0.0, Math.cos(tilt), 0.0);
        CineFX.add(
            8 + (int)Math.ceil((double)wait),
            (b, t0) -> {
                float t = t0 - wait;
                if (!(t < 0.0F)) {
                    float go = JinFX.ease((t + 0.7F) / 2.0F);
                    float a = JinFX.unit((8.0F - t) / 5.0F) * JinFX.unit((float)(at.distanceTo(b.eye) - 1.6) / 2.4F);

                    for (int j = -1; j <= 1; j++) {
                        Vec3 last = null;
                        float lw = 0.0F;
                        double len = (double)size * (j == 0 ? 1.15 : 0.95);

                        for (int i = 0; i <= 12; i++) {
                            double u = (double)i / 12.0;
                            if (u > (double)go) {
                                break;
                            }

                            double k = u * 2.0 - 1.0;
                            Vec3 q = at.add(d.scale(k * len))
                                .add(n.scale((double)j * 0.24 * (double)size + 0.24 * (double)size * (1.0 - k * k)))
                                .add(s.way.scale(-0.25 * (1.0 - k * k) - 0.1));
                            float w = size * 0.075F * (float)Math.sqrt(Math.max(0.0, 1.0 - k * k)) * (0.4F + 0.6F * a);
                            if (last != null) {
                                b.ribbon(CineFX.STREAK, last, q, lw * 2.2F, w * 2.2F, c, a * 0.4F, a * 0.4F);
                                b.ribbon(IchigoFX.Paint.PEN, last, q, lw * 1.25F, w * 1.25F, c, a, a);
                                b.ribbon(IchigoFX.Paint.PEN, last, q, lw * 0.85F, w * 0.85F, 460046, a, a);
                                b.ribbon(IchigoFX.Paint.PEN, last, q, lw * 0.14F, w * 0.14F, 16184063, a * 0.85F, a * 0.85F);
                            }

                            last = q;
                            lw = w;
                        }
                    }
                }
            }
        );
    }

    private static void whip(Strike.S s, char kind, float r) {
        int c = Sung.color(s.f);
        boolean over = kind == 'O';
        Vec3 across = over ? UP : s.side;
        CineFX.add(
            8,
            (b, t) -> {
                float a = JinFX.unit((8.0F - t) / 4.0F);
                double head = (double)JinFX.ease((t + 0.6F) / 4.0F);
                Vec3 o = s.e.getPosition(b.partial).add(0.0, 1.5, 0.0);
                Vec3 last = null;

                for (int i = 0; i <= 15; i++) {
                    double u = (double)i / 15.0;
                    double an = (over ? 1.9 - 2.6 * head : 1.9 - 3.9 * head) + (1.0 - u) * -0.0 + u * u * 0.9 * (1.0 - head);
                    double rr = (double)r * u * Math.min(1.0, 0.5 + head);
                    Vec3 q = o.add(s.way.scale(Math.cos(an) * rr))
                        .add(across.scale(Math.sin(an) * rr))
                        .add(0.0, over ? 0.0 : 0.12 * Math.sin(u * 9.0 - (double)t), 0.0);
                    if (last != null) {
                        tooth(b, last, q, c, a, 0.11F + 0.05F * (float)u);
                    }

                    last = q;
                }

                if (last != null) {
                    b.board(CineFX.FLARE, last, 0.5F * a, t, 16184063, a);
                }
            }
        );
        SungFX.arc(b -> s.e.getPosition(b.partial).add(0.0, 1.5, 0.0), s.way, across, 1.9, over ? -0.7 : -2.0, r, 0.24F, 8, s.f, 0.9F, 0.4F);
    }

    private static void tooth(CineFX.Brush b, Vec3 p, Vec3 q, int c, float a, float w) {
        Vec3 m = p.lerp(q, 0.75);
        b.ribbon(CineFX.STREAK, p, q, w * 1.6F, w * 1.6F, c, a * 0.7F, a * 0.7F);
        b.ribbon(IchigoFX.Paint.PEN, p, q, 0.014F, 0.014F, 16184063, a, a);
        b.ribbon(IchigoFX.Paint.PEN, p, m, w * 1.1F, w * 0.25F, c, a, a);
        b.ribbon(IchigoFX.Paint.PEN, p, m, w * 0.8F, w * 0.1F, 1314848, a, a);
    }

    private static void chain(Function<CineFX.Brush, Vec3> from, Function<CineFX.Brush, Vec3> to, int life, int c, int f) {
        CineFX.add(life, (b, t) -> {
            float a = JinFX.unit(((float)life - t) / 3.0F);
            float out = JinFX.ease((t + 0.6F) / 2.0F);
            Vec3 p = from.apply(b);
            Vec3 z = p.lerp(to.apply(b), (double)out);
            Vec3 last = p;
            int n = Math.max(6, (int)(p.distanceTo(z) * 2.6));

            for (int i = 1; i <= n; i++) {
                double u = (double)i / (double)n;
                Vec3 q = p.lerp(z, u).add(0.0, Math.sin(u * 8.0 - (double)t * 1.4) * 0.22 * (1.0 - (double)out * 0.6) * Math.sin(Math.PI * u), 0.0);
                tooth(b, last, q, c, a, 0.14F);
                last = q;
            }

            b.disc(CineFX.RING, z, z.subtract(p).normalize(), 0.5F + 0.1F * t, 0.0F, c, a);
        });
    }

    private static void slam(Strike.S s, float size) {
        Vec3 p = CineFX.under(s.p(1.8, 0.4, 0.0)).add(0.0, 0.05, 0.0);
        int c = Sung.color(s.f);
        CineFX.shock(p, UP, size * 1.2F, 12, 16777215, c);
        CineFX.boom(p, size * 0.4F, s.ink, true, false);
        JinFX.thorns(p, size * 0.42F, 15, size * 0.32F, 13, s.f, Vec3.ZERO);
        SungFX.smoke(p, s.f, 22, (double)size * 0.4, 0.11, 0.62F);
    }

    private static void wall(Strike.S s) {
        int c = Sung.color(s.f);
        Vec3 at = s.p(1.25, 1.35, 0.0);
        CineFX.add(16, (b, t) -> {
            float in = JinFX.ease((t + 0.6F) / 3.0F);
            float a = JinFX.unit((16.0F - t) / 6.0F);
            Vec3[] v = new Vec3[7];
            double[][] m = new double[][]{{-1.0, 0.9}, {0.0, 1.15}, {1.0, 0.9}, {0.95, -0.35}, {0.0, -1.25}, {-0.95, -0.35}};

            for (int i = 0; i < 6; i++) {
                v[i] = at.add(s.side.scale(m[i][0] * 1.25 * (double)in)).add(0.0, m[i][1] * 1.15 * (double)in, 0.0);
            }

            JinFX.quad(b, v[0], v[1], v[4], v[5], 460046, a * 0.6F, c, a * 0.34F, c, a * 0.3F, 460046, a * 0.6F);
            JinFX.quad(b, v[1], v[2], v[3], v[4], c, a * 0.34F, 460046, a * 0.6F, 460046, a * 0.6F, c, a * 0.3F);

            for (int i = 0; i < 6; i++) {
                b.ribbon(CineFX.STREAK, v[i], v[(i + 1) % 6], 0.14F, 0.14F, c, a, a);
                b.ribbon(IchigoFX.Paint.PEN, v[i], v[(i + 1) % 6], 0.02F, 0.02F, 16184063, a, a);
            }
        });
    }

    private static void sigil(Vec3 at, Vec3 n, float size, int life) {
        Vec3 x = Math.abs(n.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(-n.z, 0.0, n.x).normalize();
        Vec3 z = n.cross(x).normalize();
        CineFX.add(
            life,
            (b, t) -> {
                float in = JinFX.ease((t + 0.5F) / 4.0F);
                float a = JinFX.unit(((float)life - t) / 4.0F);
                float r = size * in;
                JinFX.hoop(b, at, n, x, (double)r, 0.035F * size, 16738846, a);
                JinFX.hoop(b, at, n, x, (double)(r * 0.84F), 0.014F * size, 16765066, a);
                JinFX.hoop(b, at, n, x, (double)(r * 0.42F), 0.02F * size, 16738846, a);

                for (int k = 0; k < 2; k++) {
                    for (int i = 0; i < 3; i++) {
                        double p = (double)i * Math.PI * 2.0 / 3.0 + (double)k * Math.PI / 3.0 + (double)t * 0.05;
                        double q = p + (Math.PI * 2.0 / 3.0);
                        b.ribbon(
                            IchigoFX.Paint.PEN,
                            at.add(x.scale(Math.cos(p) * (double)r * 0.84)).add(z.scale(Math.sin(p) * (double)r * 0.84)),
                            at.add(x.scale(Math.cos(q) * (double)r * 0.84)).add(z.scale(Math.sin(q) * (double)r * 0.84)),
                            0.014F * size,
                            0.014F * size,
                            k == 0 ? 16765066 : 16738846,
                            a,
                            a
                        );
                    }
                }

                b.board(CineFX.GLOW, at, r * 1.3F, 0.0F, 16738846, a * 0.28F);
            }
        );
    }

    private static void fireball(Vec3 from, Vec3 to, float size, int fly) {
        CineFX.add(fly + 1, (b, t) -> {
            Vec3 px = from.lerp(to, (double)JinFX.unit(t / (float)fly));
            b.board(CineFX.GLOW, px, size * 1.5F, 0.0F, 16738846, 1.0F);
            b.board(CineFX.FLARE, px, size * 1.1F, t, 16765066, 1.0F);
            Hit.stroke(b, from.lerp(px, 0.3), px, 0.85, size * 0.28F, 16738846, 0.9F);
        });

        for (int i = 0; i < CineFX.amount(12.0); i++) {
            Vec3 p = from.lerp(to, CineFX.R.nextDouble());
            CineFX.flame(
                p.add(CineFX.ball().scale(0.2)),
                CineFX.ball().scale(0.04).add(0.0, 0.03, 0.0),
                size * 0.5F,
                0.012F,
                9 + CineFX.R.nextInt(6),
                16738846,
                2753544,
                0.9F
            );
        }
    }

    private static void blaze(Vec3 at, float size, int life) {
        Vec3 p = CineFX.under(at.add(0.0, 0.3, 0.0));
        CineFX.shock(p.add(0.0, 0.06, 0.0), UP, size * 1.5F, 9, 16765066, 16738846);

        for (int i = 0; i < CineFX.amount((double)(26.0F * size)); i++) {
            double a = CineFX.R.nextDouble() * Math.PI * 2.0;
            double r = (double)size * Math.sqrt(CineFX.R.nextDouble());
            CineFX.flame(
                p.add(Math.cos(a) * r, 0.1, Math.sin(a) * r),
                new Vec3(-Math.sin(a) * 0.05, 0.1 + 0.16 * CineFX.R.nextDouble(), Math.cos(a) * 0.05),
                0.6F + 0.35F * size * CineFX.R.nextFloat(),
                0.01F,
                life / 2 + 6 + CineFX.R.nextInt(8),
                i % 3 == 0 ? 16765066 : 16738846,
                2098186,
                0.95F
            );
        }
    }

    private static final class Cue {
        int epoch = -1;
        int last = -1;
        int seen = -1;
        String name = "";

        private Cue() {
        }
    }
}
