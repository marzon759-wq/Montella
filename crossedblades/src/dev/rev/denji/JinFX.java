package dev.rev.denji;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class JinFX {
    static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
    static final int INK = 525839;
    static final int MOON = 16643839;
    static final int MAUVE = 9780733;
    static final int SNOW = 15590655;
    static final RenderType SCRIPT = CineFX.Paints.of("jin_script", true);
    static final RenderType LOTUS = CineFX.Paints.of("jin_lotus", true);
    static final RenderType PHANTOM = CineFX.Paints.of("jin_phantom", false);
    private static final int N = 26;
    private static final String[][] SCORE = new String[][]{
        {
                "slash1:4H",
                "slash2:4A",
                "slash3:7S",
                "slash4:5T",
                "slash5:4L,9S",
                "counter:3A,7H",
                "smash:13O",
                "lunge:6T",
                "dash:5C",
                "flurry:4H,7A,10T,13L,16R,19S",
                "wave:9C",
                "cross:7R,13A",
                "burst:6S,12S,18S",
                "grip:11C",
                "signature:10C,16C",
                "ultimate:23C,28O"
        },
        {
                "slash1:4R",
                "slash2:4L",
                "slash3:7O",
                "slash4:5U",
                "slash5:9S",
                "counter:7U",
                "smash:13O",
                "lunge:6T",
                "dash:9R",
                "flurry:4R,7L,10O,13U,16H,19O",
                "wave:9U",
                "cross:13O",
                "burst:6S,12S,18S",
                "grip:11R",
                "signature:12H",
                "ultimate:23U,28O"
        },
        {
                "slash1:4A",
                "slash2:4R",
                "slash3:7S",
                "slash4:5L",
                "slash5:9O",
                "counter:7S",
                "smash:13O",
                "lunge:6T",
                "dash:5C",
                "flurry:4A,7R,10S,13L,16U,19S",
                "wave:9C",
                "cross:7R,13A",
                "burst:6G,12G,18G",
                "grip:11C",
                "signature:12G,18G",
                "ultimate:23G,28G"
        }
    };
    private static final Map<String, String> CLOCK = new HashMap<>();

    JinFX() {
    }

    static int hue(int form) {
        return Sung.rig(form) ? Sung.color(form) : Jin.color(form);
    }

    static float unit(float x) {
        return Math.min(1.0F, Math.max(0.0F, x));
    }

    static float ease(float x) {
        float k = 1.0F - unit(x);
        return 1.0F - k * k * k;
    }

    private static Vec3 y(Vec3 p, double h) {
        return p.add(0.0, h, 0.0);
    }

    static float hash(int i) {
        return IchigoFX.hash(i);
    }

    private static int seed() {
        return CineFX.R.nextInt(9000);
    }

    static void quad(CineFX.Brush b, Vec3 p, Vec3 q, Vec3 r, Vec3 s, int cp, float ap, int cq, float aq, int cr, float ar, int cs, float as) {
        VertexConsumer v = b.out.getBuffer(IchigoFX.Paint.PEN);
        Vec3 e = b.eye;
        IchigoFX.pt(v, b.m, (float)(p.x - e.x), (float)(p.y - e.y), (float)(p.z - e.z), cp, ap);
        IchigoFX.pt(v, b.m, (float)(q.x - e.x), (float)(q.y - e.y), (float)(q.z - e.z), cq, aq);
        IchigoFX.pt(v, b.m, (float)(r.x - e.x), (float)(r.y - e.y), (float)(r.z - e.z), cr, ar);
        IchigoFX.pt(v, b.m, (float)(s.x - e.x), (float)(s.y - e.y), (float)(s.z - e.z), cs, as);
    }

    static void arc(
        Function<CineFX.Brush, Vec3> mid, Vec3 way, Vec3 across, double a0, double a1, float r, float thick, int life, int form, float strength, float wait
    ) {
        int c = hue(form);
        int sd = seed();
        Vec3 n = way.cross(across).normalize();
        CineFX.add(
            life + (int)Math.ceil((double)wait),
            (b, t0) -> {
                float t = t0 - wait;
                if (!(t < 0.0F)) {
                    float head = ease((t + 0.55F) / 2.3F);
                    float tail = unit((t - 1.1F) / ((float)life - 1.6F));
                    tail = tail * tail * 0.96F;
                    if (!(head - tail < 0.02F)) {
                        Vec3 o = mid.apply(b);
                        float fade = unit(((float)life - t) / ((float)life * 0.45F)) * strength;
                        float big = r * (1.0F + 0.05F * t);
                        Vec3[] out = new Vec3[27];
                        Vec3[] in = new Vec3[27];
                        Vec3[] core = new Vec3[27];
                        float[] w = new float[27];

                        for (int i = 0; i <= 26; i++) {
                            float u = tail + (head - tail) * (float)i / 26.0F;
                            float k = (float)i / 26.0F;
                            double an = a0 + (a1 - a0) * (double)u;
                            w[i] = (float)(Math.pow((double)k, 0.8) * Math.pow((double)(1.0F - k), 0.28) * 1.55) * thick * (1.0F - 0.5F * tail);
                            Vec3 d = way.scale(Math.cos(an)).add(across.scale(Math.sin(an)));
                            double wave = form == 60 ? 0.0 : 0.03 * Math.sin((double)(u * 19.0F + (float)sd));
                            out[i] = o.add(d.scale((double)big)).add(n.scale(wave));
                            in[i] = o.add(d.scale((double)(big * (1.0F - w[i])))).add(n.scale(wave));
                            core[i] = o.add(d.scale((double)big * (1.0 - (double)w[i] * 0.26))).add(n.scale(wave));
                        }

                        for (int i = 0; i < 26; i++) {
                            float k0 = (float)i / 26.0F;
                            float k1 = ((float)i + 1.0F) / 26.0F;
                            float a = fade * (0.25F + 0.75F * k0);
                            float a2 = fade * (0.25F + 0.75F * k1);
                            if (form == 60) {
                                quad(b, in[i], core[i], core[i + 1], in[i + 1], c, 0.0F, c, a * 0.5F, c, a2 * 0.5F, c, 0.0F);
                                quad(b, core[i], out[i], out[i + 1], core[i + 1], c, a * 0.5F, 16643839, a, 16643839, a2, c, a2 * 0.5F);
                            } else {
                                int deep = form == 61 ? 1055539 : 525839;
                                quad(b, in[i], core[i], core[i + 1], in[i + 1], deep, 0.0F, deep, a * 0.88F, deep, a2 * 0.88F, deep, 0.0F);
                                quad(
                                    b,
                                    core[i],
                                    out[i],
                                    out[i + 1],
                                    core[i + 1],
                                    form == 61 ? c : deep,
                                    a * 0.9F,
                                    form == 61 ? 16643839 : c,
                                    a,
                                    form == 61 ? 16643839 : c,
                                    a2,
                                    form == 61 ? c : deep,
                                    a2 * 0.9F
                                );
                            }

                            b.ribbon(
                                CineFX.STREAK,
                                out[i],
                                out[i + 1],
                                0.03F + 0.05F * w[i] * r,
                                0.03F + 0.05F * w[i + 1] * r,
                                form == 60 ? 16643839 : c,
                                a * 0.8F,
                                a2 * 0.8F
                            );
                        }

                        for (int h = 0; h < (form == 60 ? 1 : 4); h++) {
                            float off = 1.02F + 0.035F * (float)h + 0.03F * hash(sd + h);
                            float from = tail + (head - tail) * (0.12F + 0.4F * hash(sd + h * 3));
                            float to = tail + (head - tail) * (0.62F + 0.36F * hash(sd + h * 5));
                            Vec3 last = null;

                            for (int i = 0; i <= 9; i++) {
                                double an = a0 + (a1 - a0) * (double)(from + (to - from) * (float)i / 9.0F);
                                Vec3 q = o.add(way.scale(Math.cos(an) * (double)big * (double)off))
                                    .add(across.scale(Math.sin(an) * (double)big * (double)off));
                                if (last != null) {
                                    b.ribbon(
                                        IchigoFX.Paint.PEN,
                                        last,
                                        q,
                                        0.013F,
                                        0.013F,
                                        h % 2 == 0 ? c : (form == 62 ? 525839 : 16643839),
                                        fade * 0.7F,
                                        fade * 0.7F
                                    );
                                }

                                last = q;
                            }
                        }

                        if (tail < 0.3F) {
                            b.board(CineFX.FLARE, out[26], 0.42F * fade, t * 0.3F, 16643839, fade * 0.8F);
                        }
                    }
                }
            }
        );
    }

    private static void swing(Strike.S s, char kind, float size, float wait, double yaw, Vec3 from) {
        double lean = 0.0;
        double a = 1.75;
        double z = -1.75;
        switch (kind) {
            case 'A':
                lean = 0.8;
                a = -1.75;
                z = 1.9;
            case 'B':
            case 'D':
            case 'E':
            case 'F':
            case 'H':
            case 'I':
            case 'J':
            case 'K':
            case 'M':
            case 'N':
            case 'P':
            case 'Q':
            case 'T':
            default:
                break;
            case 'C':
                lean = 0.12;
                a = -1.5;
                z = 2.1;
                break;
            case 'G':
                lean = 0.1;
                a = -3.0;
                z = 3.1;
                break;
            case 'L':
                lean = 2.35;
                a = 2.0;
                z = -1.55;
                break;
            case 'O':
                lean = 1.6207963267948966;
                a = 2.3;
                z = -0.75;
                break;
            case 'R':
                lean = 0.8;
                a = 2.0;
                z = -1.55;
                break;
            case 'S':
                lean = 0.05;
                a = -2.6;
                z = 2.1;
                break;
            case 'U':
                lean = Math.PI / 2;
                a = -1.45;
                z = 2.0;
        }

        Vec3 way = yaw == 0.0 ? s.way : s.way.yRot((float)yaw);
        Vec3 side = new Vec3(-way.z, 0.0, way.x);
        Vec3 across = side.scale(Math.cos(lean)).add(0.0, Math.sin(lean), 0.0);
        float thick = s.f == 60 ? 0.26F : (s.f == 61 ? 0.5F : 0.4F);
        float power = s.own ? 0.42F : 1.0F;
        LivingEntity e = s.e;
        double up = (double)e.getBbHeight() * 0.62;
        arc(
            from != null ? b -> y(from, up) : b -> y(e.getPosition(b.partial), up).add(way.scale(0.15)),
            way,
            across,
            a,
            z,
            2.45F * size,
            thick,
            size > 1.3F ? 9 : 7,
            s.f,
            power,
            wait
        );
    }

    private static void needle(Strike.S s, float size) {
        Vec3 p = s.p(0.6, 1.22, 0.0);
        Vec3 way = s.way;
        Vec3 side = s.side;
        int c = Jin.color(s.f);
        float power = s.own ? 0.5F : 1.0F;
        CineFX.add(
            7,
            (b, t) -> {
                float go = ease((t + 0.6F) / 1.8F);
                float shut = unit((t - 1.4F) / 5.4F);
                float a = power * (1.0F - shut * shut);
                Vec3 q = p.add(way.scale(4.4 * (double)size * (double)go));
                Vec3 o = p.lerp(q, (double)shut * 0.85);
                float w = 0.2F * size * (1.0F - shut);
                Hit.stroke(b, o, q, 0.72, w * 1.5F, s.f == 60 ? c : 525839, a * 0.75F);
                Hit.stroke(b, o, q, 0.75, w * 0.62F, s.f == 60 ? 16643839 : c, a);
                Hit.stroke(b, o, q, 0.78, w * 0.2F, 16777215, a);

                for (int i = 0; i < 3; i++) {
                    float k = t - (float)i * 0.7F;
                    if (k > 0.0F) {
                        hoop(
                            b,
                            p.add(way.scale((double)size * (1.1 + (double)i * 1.05))),
                            way,
                            side,
                            (double)(size * (0.16F + 0.15F * k)),
                            0.035F,
                            c,
                            a * 0.75F
                        );
                    }
                }
            }
        );
    }

    static void hoop(CineFX.Brush b, Vec3 p, Vec3 n, Vec3 x, double r, float w, int c, float a) {
        Vec3 v = n.cross(x).normalize();
        Vec3 last = null;

        for (int i = 0; i <= 16; i++) {
            double an = (double)i * Math.PI / 8.0;
            Vec3 q = p.add(x.scale(Math.cos(an) * r)).add(v.scale(Math.sin(an) * r));
            if (last != null) {
                b.ribbon(IchigoFX.Paint.PEN, last, q, w, w, c, a, a);
            }

            last = q;
        }
    }

    static void petals(Vec3 at, int form, int count, double spread, Vec3 wind, int life) {
        int m = Math.max(4, CineFX.amount((double)count));
        int sd = seed();
        int c = hue(form);
        CineFX.add(
            life,
            (b, t) -> {
                for (int i = 0; i < m; i++) {
                    float h = hash(sd + i);
                    float g = hash(sd + i * 7 + 1);
                    float f = hash(sd + i * 13 + 2);
                    float age = t - g * 3.0F;
                    if (!(age < 0.0F)) {
                        float k = age / (float)(life - 3);
                        float a = unit(age / 1.5F) * unit((1.0F - k) * 2.4F);
                        double an = (double)i * 2.39996 + (double)sd;
                        double out = spread * (0.25 + 0.9 * (double)h) * (double)ease(k * 1.8F);
                        double up = form == 62
                            ? 0.35 + 1.9 * (double)k * (0.4 + (double)f)
                            : (0.9 * (double)f + 0.25) * spread * 0.6 * (double)ease(k * 2.5F)
                                - (form == 60 ? 1.3 : 2.6) * (double)k * (double)k
                                - 0.25 * (double)k;
                        Vec3 p = at.add(Math.cos(an + (double)k * 0.9) * out, up, Math.sin(an + (double)k * 0.9) * out)
                            .add(wind.scale((double)ease(k) * (0.6 + (double)g)));
                        double s1 = (double)age * (0.16 + 0.22 * (double)f) + (double)i;
                        double s2 = (double)age * (0.12 + 0.17 * (double)h) + (double)(i * 2);
                        float size = (form == 60 ? 0.075F : (form == 61 ? 0.085F : 0.06F)) * (0.6F + 0.9F * f);
                        Vec3 x = new Vec3(Math.cos(s1), Math.sin(s2) * 0.8, Math.sin(s1)).scale((double)size * (form == 61 ? 1.7 : 1.0));
                        Vec3 z = new Vec3(-Math.sin(s1) * Math.cos(s2), Math.cos(s2), Math.cos(s1) * Math.sin(s2))
                            .scale((double)size * (form == 61 ? 0.45 : 0.62));
                        int tone = form == 62 ? (i % 3 == 0 ? c : 525839) : (i % 3 == 0 ? c : (i % 3 == 1 ? 16777215 : 15590655));
                        b.solid(p.add(x), p.add(z), p.subtract(x), p.subtract(z), tone, a * 0.95F * unit((float)p.distanceTo(b.eye) / 1.6F - 1.0F));
                    }
                }
            }
        );
    }

    static void chips(Vec3 at, int form, int count, float power) {
        for (int i = 0; i < CineFX.amount((double)count); i++) {
            Vec3 v = CineFX.ball().add(0.0, 0.25, 0.0).scale((double)power * (0.35 + 0.4 * CineFX.R.nextDouble()));
            CineFX.spark(at, v, i % 3 == 0 ? 0.03F : 0.017F, 6.0F, 6 + i % 7, i % 3 == 0 ? 16643839 : hue(form), 0.02F);
        }
    }

    static void sigil(Vec3 at, Vec3 normal, int form, int life, float size, boolean script) {
        int c = hue(form);
        CineFX.add(life, (b, t) -> {
            float in = ease((t + 0.2F) / ((float)life * 0.35F));
            float a = in * unit(((float)life - t) / ((float)life * 0.32F));
            float s = size * (0.45F + 0.55F * in);
            b.disc(script ? SCRIPT : LOTUS, at, normal, s, t * 0.04F, c, a * 0.85F);
            b.disc(LOTUS, at.add(normal.scale(0.02)), normal, s * (script ? 0.34F : 0.72F), -t * 0.065F, 16643839, a * 0.7F);
        });
    }

    static void pool(Function<CineFX.Brush, Vec3> who, float size, int life, int form) {
        int sd = seed();
        int c = hue(form);
        CineFX.add(life, (b, t) -> {
            float in = ease(t / ((float)life * 0.35F));
            float a = unit(((float)life - t) / ((float)life * 0.3F));
            Vec3 o = y(who.apply(b), 0.05);
            Vec3 last = null;
            Vec3 edge = null;

            for (int i = 0; i <= 44; i++) {
                double an = (double)(i % 44) * Math.PI / 22.0;
                double arm = Math.pow(Math.abs(Math.sin(an * 3.5 + (double)sd)), 5.0);
                double r = (double)(size * in) * (0.55 + 0.1 * Math.sin(an * 5.0 + (double)t * 0.12 + (double)sd) + 0.42 * arm);
                Vec3 d = new Vec3(Math.cos(an), 0.0, Math.sin(an));
                Vec3 p = o.add(d.scale(r));
                Vec3 q = o.add(d.scale(r * 1.06 + 0.04));
                if (last != null) {
                    quad(b, o, last, p, o, 525839, 0.9F * a, 525839, 0.72F * a, 525839, 0.72F * a, 525839, 0.9F * a);
                    quad(b, last, edge, q, p, c, 0.55F * a, c, 0.0F, c, 0.0F, c, 0.55F * a);
                }

                last = p;
                edge = q;
            }
        });
    }

    static void thorns(Vec3 at, float radius, int count, float tall, int life, int form, Vec3 lean) {
        int sd = seed();
        int c = hue(form);
        CineFX.add(
            life,
            (b, t) -> {
                for (int i = 0; i < count; i++) {
                    float h = hash(sd + i);
                    float wait = 2.4F * hash(sd + i * 3);
                    float k = t - wait;
                    if (!(k < 0.0F)) {
                        float up = ease(k / 1.8F) * unit(((float)life - t) / 3.5F);
                        double an = (double)i * Math.PI * 2.0 / (double)count + (double)h * 0.5;
                        double r = (double)radius * (0.55 + 0.5 * (double)h);
                        Vec3 p = at.add(Math.cos(an) * r, -0.05, Math.sin(an) * r);
                        Vec3 tip = p.add(
                                Math.cos(an) * 0.35 * (double)tall, (double)tall * (0.6 + 0.6 * (double)h) * (double)up, Math.sin(an) * 0.35 * (double)tall
                            )
                            .add(lean.scale((double)up));
                        if (!(p.distanceToSqr(b.eye) < 6.0)) {
                            Hit.stroke(b, p, tip, 0.3, 0.15F * up, c, 0.95F);
                            Hit.stroke(b, p, tip, 0.3, 0.115F * up, 525839, 1.0F);
                            Hit.stroke(b, p, tip, 0.55, 0.018F, 16643839, 0.9F);
                        }
                    }
                }
            }
        );
    }

    static void wall(Vec3 at, Vec3 way, int life, float wide, float tall, int form) {
        Vec3 side = new Vec3(-way.z, 0.0, way.x);
        int c = hue(form);
        int sd = seed();
        int m = 9;
        CineFX.add(
            life,
            (b, t) -> {
                for (int i = 0; i < m; i++) {
                    double x = ((double)i - (double)(m - 1) / 2.0) / (double)m;
                    double bow = -1.3 * x * x * (double)wide * 0.5;
                    float k = t - (float)Math.abs(i - m / 2) * 0.35F;
                    if (!(k < 0.0F)) {
                        float up = ease(k / 2.6F);
                        float a = unit(((float)life - t) / 3.0F);
                        float h = tall * (0.78F + 0.34F * hash(sd + i)) * up;
                        Vec3 p = at.add(side.scale(x * (double)wide)).add(way.scale(bow));
                        Vec3 w = side.scale((double)(wide / (float)m) * 0.47).add(way.scale(-2.6 * x * (double)wide / (double)m * 0.3));
                        Vec3 top = p.add(0.0, (double)h, 0.0).add(way.scale(0.12));
                        quad(
                            b,
                            p.subtract(w),
                            p.add(w),
                            top.add(w.scale(0.8)),
                            top.subtract(w),
                            1055539,
                            0.62F * a,
                            1055539,
                            0.5F * a,
                            c,
                            0.16F * a,
                            c,
                            0.26F * a
                        );
                        b.ribbon(IchigoFX.Paint.PEN, p.subtract(w), top.subtract(w), 0.012F, 0.022F, 16643839, 0.25F * a, 0.9F * a);
                        b.ribbon(
                            CineFX.STREAK,
                            top.subtract(w),
                            top.add(w.scale(0.8)).add(0.0, 0.12 * (double)hash(sd + i * 5), 0.0),
                            0.05F,
                            0.05F,
                            c,
                            0.9F * a,
                            0.7F * a
                        );
                    }
                }
            }
        );
    }

    static void storm(Function<CineFX.Brush, Vec3> who, int life, double radius, float tall, int bands, boolean inward, int form) {
        int c = hue(form);
        int dark = form == 61 ? 1055539 : 525839;
        CineFX.add(
            life,
            (b, t) -> {
                float k = unit(t / (float)life);
                float a = unit((1.0F - k) * 3.0F) * unit((t + 1.0F) / 3.0F);
                Vec3 o = who.apply(b);

                for (int i = 0; i < bands; i++) {
                    Vec3 last = null;
                    float was = 0.0F;

                    for (int j = 0; j <= 22; j++) {
                        double u = (double)j / 22.0;
                        double an = ((double)(i * 2) * Math.PI / (double)bands + (double)t * (0.42 + (double)i * 0.02) - u * 3.4)
                            * (double)(i % 2 == 0 ? 1 : -1);
                        double r = 0.4 + radius * (inward ? 1.0 - (double)ease(k) * 0.85 : (double)ease(k)) * (0.8 + 0.2 * Math.cos(u * 2.5 + (double)i));
                        Vec3 q = o.add(
                            r * Math.cos(an), 0.1 + (double)tall * (0.3 + 0.7 * (double)k) * (0.12 + 0.8 * u) + (double)i * 0.1, r * Math.sin(an)
                        );
                        float w = (float)(Math.sin(u * Math.PI) * (0.05 + 0.03 * r) * (double)a);
                        if (last != null) {
                            if (form != 60) {
                                b.ribbon(IchigoFX.Paint.PEN, last, q, was, w, dark, a * 0.8F, a * 0.8F);
                            }

                            b.ribbon(
                                CineFX.STREAK,
                                last,
                                q,
                                was * (form == 60 ? 1.1F : 0.5F),
                                w * (form == 60 ? 1.1F : 0.5F),
                                form == 60 ? 16643839 : c,
                                a * 0.8F,
                                a * 0.8F
                            );
                        }

                        last = q;
                        was = w;
                    }
                }
            }
        );
    }

    static void spirit(Function<CineFX.Brush, Vec3> who, Vec3 way, int life, float size) {
        CineFX.add(life, (b, t) -> {
            float in = ease(t / 7.0F);
            float a = Math.min(in, unit(((float)life - t) / 6.0F));
            Vec3 p = y(who.apply(b), 1.2 + (double)(in * size) * 0.72 + 0.06 * Math.sin(0.33 * (double)t)).add(way.scale(-1.3));
            a *= unit((float)(p.distanceTo(b.eye) - (double)(size * 0.9F) - 1.2F) / 2.5F);
            if (!(a < 0.02F)) {
                b.board(PHANTOM, p, size * (0.62F + 0.38F * in), 0.015F * (float)Math.sin((double)t * 0.14), 16777215, 0.92F * a);
            }
        });
    }

    static void bind(Function<CineFX.Brush, Vec3> whom, float tall, Vec3 from, int life, int form) {
        int c = hue(form);
        int sd = seed();
        CineFX.add(
            life,
            (b, t) -> {
                Vec3 v = whom.apply(b);
                if (v != null) {
                    float in = ease((t + 0.3F) / 3.0F);
                    float a = unit(((float)life - t) / 2.5F);

                    for (int i = 0; i < 5; i++) {
                        double an = (double)i * Math.PI * 2.0 / 5.0 + (double)sd;
                        double high = (double)tall * (0.3 + 0.13 * (double)i);
                        Vec3 o = from.add(Math.cos(an) * 1.4, 0.0, Math.sin(an) * 1.4);
                        Vec3 last = null;
                        float was = 0.0F;

                        for (int j = 0; j <= 18; j++) {
                            double u = (double)j / 18.0 * (double)in;
                            double w = an + u * u * 9.0;
                            double r = 1.9 * (1.0 - u) + 0.38;
                            Vec3 q = u < 0.45
                                ? o.lerp(v.add(Math.cos(w) * r, high * u / 0.45, Math.sin(w) * r), u / 0.45)
                                : v.add(Math.cos(w) * r, high + 0.1 * Math.sin(w * 2.0 + (double)t * 0.6), Math.sin(w) * r);
                            float now = 0.075F * (1.1F - (float)((double)j / 18.0));
                            if (last != null) {
                                b.ribbon(IchigoFX.Paint.PEN, last, q, was * 1.5F, now * 1.5F, c, a * 0.85F, a * 0.85F);
                                b.ribbon(IchigoFX.Paint.PEN, last, q, was, now, 525839, a, a);
                            }

                            last = q;
                            was = now;
                        }
                    }
                }
            }
        );
    }

    static void horizon(Vec3 at, Vec3 along, float len, int life, int form, float wait) {
        Vec3 d = along.normalize();
        int c = hue(form);
        CineFX.add(life + (int)Math.ceil((double)wait), (b, t0) -> {
            float t = t0 - wait;
            if (!(t < 0.0F)) {
                float in = ease((t + 0.5F) / 1.6F);
                float open = unit((t - 2.5F) / ((float)life * 0.4F));
                float a = unit(((float)life - t) / ((float)life * 0.4F));
                Vec3 p = at.subtract(d.scale((double)(len * in)));
                Vec3 q = at.add(d.scale((double)(len * in)));
                float w = (0.014F + 0.05F * open * a) * Math.min(1.0F, 0.4F + len * 0.07F);
                b.ribbon(CineFX.STREAK, p, at, 0.0F, w * 4.5F, c, 0.0F, a * 0.7F);
                b.ribbon(CineFX.STREAK, at, q, w * 4.5F, 0.0F, c, a * 0.7F, 0.0F);
                Hit.stroke(b, p, q, 0.5, w * 2.0F, 525839, a);
                Hit.stroke(b, p, q, 0.5, w, 16643839, a);
            }
        });
    }

    static void furrow(Vec3 at, Vec3 way, float len, int life, int form, boolean ice) {
        Vec3 side = new Vec3(-way.z, 0.0, way.x);
        int sd = seed();
        int c = hue(form);
        int m = (int)(len * 1.5F);
        CineFX.add(
            life,
            (b, t) -> {
                for (int i = 0; i < m; i++) {
                    float k = t - (float)i * 4.2F / (float)m;
                    if (!(k < 0.0F)) {
                        float up = ease(k / 1.7F) * unit(((float)life - t) / 5.0F);
                        float h = hash(sd + i);
                        float big = 0.45F + 0.9F * (float)i / (float)m;
                        Vec3 p = at.add(way.scale(((double)i + 0.5) * (double)len / (double)m)).add(side.scale(((double)h - 0.5) * 1.1));
                        Vec3 tip = p.add(side.scale(((double)h - 0.5) * 1.5 * (double)big))
                            .add(way.scale(0.7 * (double)big))
                            .add(0.0, (double)big * (0.9 + (double)h) * (double)up, 0.0);
                        if (ice) {
                            Vec3 w = side.scale(0.2 * (double)big);
                            b.solid(p.subtract(w), p.add(way.scale(0.2)), tip, tip, 2243174, 0.9F * up);
                            b.solid(p.add(way.scale(0.2)), p.add(w), tip, tip, c, 0.92F * up);
                            b.ribbon(IchigoFX.Paint.PEN, p.add(way.scale(0.2)), tip, 0.02F, 0.008F, 16643839, up, up);
                        } else {
                            Hit.stroke(b, p, tip, 0.35, 0.13F * big * up, c, 0.9F);
                            Hit.stroke(b, p, tip, 0.35, 0.09F * big * up, 525839, 1.0F);
                        }
                    }
                }
            }
        );
    }

    private static void echoes(Strike.S s, int count, double far, char kind, float size, boolean round) {
        LivingEntity prey = s.prey(9.0);
        Vec3 mid = prey == null ? s.p(2.2, 0.0, 0.0) : prey.position();
        List<Vec3> who = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            double an = round ? (double)i * Math.PI * 2.0 / (double)count + 0.6 : ((double)i - (double)(count - 1) / 2.0) * 1.15;
            Vec3 d = s.way.scale(-Math.cos(an)).add(s.side.scale(Math.sin(an)));
            Vec3 p = mid.add(d.scale(far));
            who.add(p);
            Strike.S o = new Strike.S();
            o.e = s.e;
            o.f = s.f;
            o.ink = s.ink;
            o.at = p;
            o.own = false;
            o.aim = s.aim;
            o.look = d.scale(-1.0);
            o.way = d.scale(-1.0);
            o.side = new Vec3(d.z, 0.0, -d.x);
            swing(o, (char)(i % 2 == 0 ? kind : (kind == 'L' ? 'R' : 'L')), size, 1.2F + (float)i * 0.8F, 0.0, p);
        }

        CineFX.ghost(s.e, who, 9, 2363448, 0.7F);
    }

    private static void wake(Strike.S s, int t) {
        if (!s.own && t % 2 == 0) {
            CineFX.ghost(s.e, null, s.f == 62 ? 9 : 6, s.f == 60 ? 4600974 : (s.f == 61 ? 2375802 : 2363448), 0.34F);
        }

        for (int i = -1; i <= 1; i += 2) {
            double h = 0.25 + 0.27 * (double)((t + i + 2) % 6);
            Vec3 p = s.p(-2.1, h, (double)i * 0.45);
            Vec3 q = s.p(0.4, h + 0.1, (double)i * 0.32);
            int c = Jin.color(s.f);
            CineFX.add(5, (b, k) -> {
                float a = 1.0F - k / 5.0F;
                Hit.stroke(b, p, q, 0.8, 0.055F * a, s.f == 60 ? c : 525839, a * 0.7F);
                Hit.stroke(b, p, q, 0.85, 0.022F * a, s.f == 60 ? 16643839 : c, a);
            });
        }

        if (s.e.onGround()) {
            for (int i = 0; i < CineFX.amount(2.0); i++) {
                CineFX.puff(
                    s.p(-0.5, 0.1, 0.0), s.way.scale(-0.08).add(CineFX.ball().scale(0.05)), 0.35F, 0.05F, 14, s.f == 62 ? 2760758 : 15131374, 0.4F
                );
            }
        }
    }

    private static void ground(Strike.S s, double f, float size) {
        Vec3 p = s.p(f, 0.06, 0.0);
        CineFX.shock(p, UP, size, 10, Jin.color(s.f), Jin.color(s.f));
        if (s.f == 61) {
            thorns(p, size * 0.34F, 11, size * 0.32F, 13, 61, Vec3.ZERO);
        }
    }

    static void blow(Vec3 at, Vec3 dir, int power, int form) {
        if (power != 4) {
            Vec3 way = dir.multiply(1.0, 0.0, 1.0).lengthSqr() < 0.01 ? new Vec3(0.0, 0.0, 1.0) : dir.multiply(1.0, 0.0, 1.0).normalize();
            Vec3 side = new Vec3(way.z, 0.0, -way.x);
            float k = power >= 3 ? 1.15F : (power == 2 ? 0.8F : 0.58F);
            int c = hue(form);
            double tilt = (CineFX.R.nextDouble() - 0.5) * 1.5;
            if (form == 60) {
                Hit.cut(at, y(side, tilt), 4.4F * k, 0.05F * k, c, false, 0.0F);
                if (power >= 2) {
                    Hit.cut(at, y(side, -tilt * 0.8), 3.2F * k, 0.034F * k, c, false, 1.6F);
                }

                petals(at, 60, (int)(26.0F * k), 1.5 * (double)k, way.scale(0.9), 22);
            } else if (form == 61) {
                Hit.star(at, way, 0.82F * k, 7, power >= 3 ? 13 : 9, c);
                Hit.cut(at, y(side, tilt + 0.6), 3.0F * k, 0.13F * k, c, true, 0.0F);
                CineFX.shock(at, way, 1.9F * k, 8, c, c);
                petals(at, 61, (int)(18.0F * k), 1.6 * (double)k, way.scale(1.3), 16);
            } else {
                for (int i = 0; i < (power >= 3 ? 4 : (power == 2 ? 3 : 2)); i++) {
                    Hit.cut(
                        at.add(CineFX.ball().scale(0.2)),
                        y(side.scale(i % 2 == 0 ? 1.0 : -1.0), 0.5 + 0.35 * (double)i * (double)(i % 2 == 0 ? 1 : -1)),
                        3.3F * k,
                        0.085F * k,
                        c,
                        true,
                        (float)i * 0.9F
                    );
                }

                petals(at, 62, (int)(22.0F * k), 1.3 * (double)k, way.scale(0.7), 22);
            }

            if (power >= 3) {
                Hit.lines(at, way, k, 9, c);
            }

            chips(at, form, power >= 3 ? 12 : 5, 0.5F * k);
        }
    }

    static void at(Strike.S s, String m, int t) {
        int f = s.f;
        int c = Jin.color(f);
        if (m.startsWith("dodge")) {
            if (t >= 1 && t <= 5) {
                wake(s, t);
            }
        } else {
            String clock = CLOCK.get(f + m);

            float size = switch (m) {
                case "smash", "ultimate" -> 1.45F;
                case "signature", "wave", "cross" -> 1.3F;
                case "burst" -> 1.2F;
                case "flurry" -> 0.98F;
                default -> f == 61 ? 1.08F : 1.0F;
            };
            if (clock != null) {
                for (String x : clock.split(",")) {
                    int hit = Integer.parseInt(x.substring(0, x.length() - 1));
                    char k = x.charAt(x.length() - 1);
                    if (t == hit - 1) {
                        if (k == 'T') {
                            needle(s, size);
                        } else {
                            swing(s, k, size, 0.0F, 0.0, null);
                        }

                        if (f == 62 && !s.own && (m.startsWith("slash") || m.equals("counter"))) {
                            swing(s, k, size * 1.14F, 2.2F, 0.35, s.at);
                        }
                    }

                    if (t == hit && k == 'O') {
                        ground(s, 2.0, m.equals("ultimate") ? 7.0F : (m.equals("smash") ? 5.0F : 3.0F));
                    }

                    if (t == hit && f == 60 && k != 'T' && !s.own) {
                        petals(s.p(0.9, 1.1, 0.0), 60, 9, 1.7, s.way.scale(1.1), 20);
                    }
                }
            }

            switch (m) {
                case "dash":
                case "lunge":
                    if (t >= 1 && t <= 6) {
                        wake(s, t);
                    }
                    break;
                case "slash5":
                case "smash":
                    if (t == 7) {
                        CineFX.shock(s.p(0.0, 0.08, 0.0), UP, 2.4F, 8, c, c);
                    }
                    break;
                case "guard":
                case "parry":
                    if (t == 1) {
                        boolean hitx = m.equals("parry");
                        if (f == 61) {
                            wall(s.p(1.25, 0.0, 0.0), s.way, hitx ? 13 : 9, 3.4F, 2.1F, 61);
                        } else {
                            sigil(s.p(0.95, 1.13, 0.0), s.way, f, hitx ? 10 : 6, 1.05F, f == 62);
                        }

                        if (hitx) {
                            chips(s.p(0.9, 1.2, 0.0), f, 16, 0.6F);
                            CineFX.shock(s.p(0.95, 1.2, 0.0), s.way, 2.1F, 7, c, c);
                            petals(s.p(0.9, 1.2, 0.0), f, 16, 1.5, Vec3.ZERO, 16);
                        }
                    }
                    break;
                case "wave":
                    if (t == 3 && f == 60) {
                        storm(b -> s.e.getPosition(b.partial), 7, 2.2, 1.2F, 3, true, 60);
                        CineFX.shock(s.at.add(0.0, 0.08, 0.0), UP, 2.6F, 8, c, c);
                    }

                    if (t == 8) {
                        if (f == 60) {
                            horizon(s.p(4.5, 1.15, 0.0), s.side, 4.2F, 13, 60, 0.6F);
                            travel(s, 17.0, 2.2F, 0.0, 8);
                        } else if (f == 61) {
                            furrow(s.p(1.0, 0.02, 0.0), s.way, 10.0F, 22, 61, true);
                            travel(s, 10.0, 2.7F, 1.4, 8);
                        } else {
                            travel(s, 13.0, 2.2F, 0.35, 9);
                            travel(s, 12.0, 1.8F, -0.6, 10);
                            travel(s, 11.0, 1.6F, 1.3, 11);
                        }
                    }
                    break;
                case "cross":
                    if (f == 61 && t == 2) {
                        wall(s.p(1.35, 0.0, 0.0), s.way, 9, 3.6F, 2.3F, 61);
                    }

                    if (f == 61 && t == 7) {
                        CineFX.shock(s.p(1.4, 1.2, 0.0), s.way, 3.2F, 9, c, c);
                        chips(s.p(1.4, 1.2, 0.0), 61, 16, 0.6F);
                    }

                    if (f != 61 && (t == 7 || t == 13)) {
                        travel(s, 6.0, 1.9F, t == 7 ? 0.8 : -0.8, 7);
                    }

                    if (f == 62 && t == 11) {
                        echoes(s, 2, 2.6, 'L', 0.9F, false);
                    }
                    break;
                case "burst":
                    if (t == 2) {
                        storm(b -> s.e.getPosition(b.partial), 18, f == 62 ? 5.2 : 4.2, 1.9F, 4, false, f);
                    }

                    if (t == 6 || t == 12 || t == 18) {
                        CineFX.shock(s.at.add(0.0, 0.1, 0.0), UP, t == 18 ? 6.0F : 3.4F, 9, c, c);
                    }

                    if (f == 60 && t % 6 == 0 && t > 0 && t < 19) {
                        petals(y(s.at, 0.7), 60, 22, 3.6, Vec3.ZERO, 24);
                    }

                    if (f == 61 && (t == 6 || t == 18)) {
                        thorns(s.at, t == 18 ? 4.0F : 2.2F, t == 18 ? 18 : 11, t == 18 ? 1.9F : 1.1F, 14, 61, Vec3.ZERO);
                    }

                    if (f == 62 && t == 2) {
                        pool(b -> s.e.getPosition(b.partial), 5.6F, 22, 62);
                    }

                    if (f == 62 && (t == 11 || t == 17)) {
                        thorns(s.at, t == 17 ? 4.6F : 2.6F, t == 17 ? 17 : 11, 1.6F, 11, 62, Vec3.ZERO);
                    }
                    break;
                case "grip":
                    Entity v = s.e.level().getEntity(s.aim);
                    if (t == 3 && v != null) {
                        float tall = v.getBbHeight();
                        if (f == 62) {
                            pool(b -> v.getPosition(b.partial), 2.3F, 14, 62);
                            bind(b -> v.getPosition(b.partial), tall, v.position(), 10, 62);
                        } else {
                            CineFX.add(
                                8,
                                (b, kx) -> {
                                    Vec3 a = y(s.e.getPosition(b.partial), 1.15).add(s.way.scale(0.6));
                                    Vec3 z = y(v.getPosition(b.partial), (double)tall * 0.55);
                                    Vec3 lastx = a;
                                    float al = unit(1.2F - kx / 8.0F);

                                    for (int i = 1; i <= 16; i++) {
                                        Vec3 q = y(
                                            a.lerp(z, (double)i / 16.0),
                                            Math.sin(Math.PI * (double)i / 16.0) * Math.sin((double)i * 0.5 - (double)kx) * 0.18
                                        );
                                        b.ribbon(IchigoFX.Paint.PEN, lastx, q, 0.05F, 0.05F, f == 60 ? c : 1055539, al, al);
                                        b.ribbon(IchigoFX.Paint.PEN, lastx, q, 0.017F, 0.017F, 16643839, al, al);
                                        lastx = q;
                                    }
                                }
                            );
                        }
                    }

                    if (t == 9 && f == 61) {
                        CineFX.cone(s.p(1.2, 1.1, 0.0), s.way, 2.2F, s.ink);
                        CineFX.shock(s.p(1.0, 1.1, 0.0), s.way, 2.4F, 8, c, c);
                    }
                    break;
                case "flurry":
                    if (t % 3 == 0 && t < 20 && !s.own) {
                        CineFX.ghost(s.e, null, 6, f == 60 ? 4600974 : (f == 61 ? 2375802 : 2363448), 0.32F);
                    }

                    if (f == 62 && (t == 8 || t == 14)) {
                        echoes(s, 2, 2.4, (char)(t == 8 ? 'R' : 'L'), 0.85F, false);
                    }

                    if (f == 60 && t == 19) {
                        petals(s.p(2.4, 1.1, 0.0), 60, 34, 2.4, s.way.scale(1.2), 26);
                    }
                    break;
                case "signature":
                    signature(s, t, c);
                    break;
                case "ultimate":
                    ultimate(s, t, c);
                    break;
                case "shift":
                    if (t == 1) {
                        sigil(s.p(0.0, 0.065, 0.0), UP, f, 32, f == 62 ? 3.7F : 2.6F, f == 62);
                        storm(b -> s.e.getPosition(b.partial), 22, 2.6, 2.75F, 4, true, f);
                    }

                    if (f == 60 && t == 6) {
                        petals(y(s.at, 1.6), 60, 40, 2.6, Vec3.ZERO, 34);
                    }

                    if (f == 61 && t == 14) {
                        wall(s.p(1.6, 0.0, 0.0), s.way, 15, 4.6F, 3.0F, 61);
                    }

                    if (f == 62 && t == 3) {
                        pool(b -> s.e.getPosition(b.partial), 4.6F, 30, 62);
                        spirit(b -> s.e.getPosition(b.partial), s.way, 28, 2.1F);
                    }

                    if (t == 21) {
                        swing(s, (char)(f == 60 ? 'C' : (f == 61 ? 'O' : 'G')), 1.35F, 0.0F, 0.0, null);
                        chips(s.p(0.5, 1.2, 0.0), f, 20, 0.6F);
                        petals(s.p(0.0, 1.0, 0.0), f, 40, 3.2, Vec3.ZERO, 30);
                        CineFX.shock(s.p(0.0, 0.08, 0.0), UP, 5.0F, 12, c, c);
                        if (f == 61) {
                            thorns(s.at, 2.4F, 13, 1.3F, 16, 61, Vec3.ZERO);
                        }
                    }
                    break;
                case "execution":
                    if (t == 2) {
                        storm(b -> s.e.getPosition(b.partial), 20, 3.6, 2.2F, 4, true, f);
                        if (f == 62) {
                            spirit(b -> s.e.getPosition(b.partial), s.way, 28, 2.3F);
                        }
                    }

                    int i = Finale.index(f, t + 1);
                    if (i >= 0) {
                        boolean last = t + 1 == Finale.end(f);
                        swing(s, (char)(last ? (f == 60 ? 'C' : (f == 61 ? 'O' : 'G')) : (i % 2 == 0 ? 'R' : 'A')), last ? 1.7F : 1.1F, 0.0F, 0.0, null);
                        if (last) {
                            petals(s.p(2.0, 1.2, 0.0), f, 44, 3.0, s.way, 30);
                            ground(s, 2.0, 6.0F);
                            if (f == 60) {
                                horizon(s.p(2.0, 1.2, 0.0), s.side, 7.0F, 18, 60, 0.0F);
                            }
                        }
                    }
            }
        }
    }

    private static void travel(Strike.S s, double far, float r, double lean, int life) {
        Vec3 at = s.p(0.8, 1.15, 0.0);
        Vec3 way = s.way;
        Vec3 across = s.side.scale(Math.cos(lean)).add(0.0, Math.sin(lean), 0.0);
        int c = Jin.color(s.f);
        int f = s.f;
        float power = s.own ? 0.6F : 1.0F;
        CineFX.add(life, (b, t) -> {
            float k = ease(t / (float)life);
            float a = unit(((float)life - t) / 3.0F) * power;
            float open = ease((t + 1.0F) / 3.0F);
            Vec3 o = at.add(way.scale(far * (double)k - (double)r * 0.6));
            Vec3 la = null;
            Vec3 lb = null;
            Vec3 lc = null;

            for (int i = 0; i <= 18; i++) {
                double an = ((double)i / 18.0 - 0.5) * 2.5 * (double)open;
                double w = Math.sin(Math.PI * (double)i / 18.0) * (f == 60 ? 0.16 : 0.32);
                Vec3 d = way.scale(Math.cos(an)).add(across.scale(Math.sin(an)));
                Vec3 p = o.add(d.scale((double)r));
                Vec3 q = o.add(d.scale((double)r * (1.0 - w)));
                Vec3 z = o.add(d.scale((double)r * (1.0 - w * 3.0)));
                if (la != null) {
                    int deep = f == 60 ? c : (f == 61 ? 1055539 : 525839);
                    quad(b, lc, lb, q, z, deep, 0.0F, deep, a * 0.6F, deep, a * 0.6F, deep, 0.0F);
                    quad(b, lb, la, p, q, deep, a * 0.9F, f == 62 ? c : 16643839, a, f == 62 ? c : 16643839, a, deep, a * 0.9F);
                    b.ribbon(CineFX.STREAK, la, p, 0.07F, 0.07F, c, a * 0.8F, a * 0.8F);
                }

                la = p;
                lb = q;
                lc = z;
            }
        });
    }

    private static void signature(Strike.S s, int t, int c) {
        switch (s.f) {
            case 60:
                if (t == 2) {
                    sigil(s.p(0.0, 0.065, 0.0), UP, 60, 9, 1.7F, false);
                    storm(b -> s.e.getPosition(b.partial), 8, 2.4, 1.1F, 3, true, 60);
                }

                if (t >= 8 && t <= 14) {
                    wake(s, t);
                }

                if (t == 9) {
                    travel(s, 8.0, 2.1F, 0.1, 7);
                }

                if (t == 15) {
                    for (int i = 0; i < 4; i++) {
                        horizon(
                            s.p(1.6 + (double)i * 2.2, 0.8 + 0.25 * (double)i % 2.0, 0.0),
                            y(s.side, (double)(i % 2 == 0 ? 1 : -1) * 0.35 * (double)i),
                            3.0F,
                            12,
                            60,
                            (float)i * 0.8F
                        );
                    }
                }

                if (t == 17) {
                    petals(s.p(4.0, 1.1, 0.0), 60, 54, 4.2, s.way.scale(1.2), 34);
                }
                break;
            case 61:
                if (t == 1) {
                    wall(s.p(1.5, 0.0, 0.0), s.way, 12, 5.0F, 2.8F, 61);
                }

                if (t == 11) {
                    travel(s, 7.0, 2.8F, 0.05, 8);
                    CineFX.shock(s.p(1.4, 1.2, 0.0), s.way, 3.4F, 9, c, c);
                    furrow(s.p(1.0, 0.02, 0.0), s.way, 6.0F, 16, 61, true);
                }
                break;
            default:
                if (t == 1) {
                    pool(b -> s.e.getPosition(b.partial), 6.6F, 26, 62);
                    sigil(s.p(0.0, 0.07, 0.0), UP, 62, 22, 5.0F, true);
                }

                if (t == 5) {
                    for (LivingEntity v : s.around(6.6)) {
                        bind(b -> v.getPosition(b.partial), v.getBbHeight(), s.at, 12, 62);
                    }
                }

                if (t == 9) {
                    echoes(s, 4, 2.7, 'R', 0.95F, true);
                }

                if (t == 17) {
                    thorns(s.at, 5.4F, 19, 2.2F, 13, 62, Vec3.ZERO);
                }
        }
    }

    private static void ultimate(Strike.S s, int t, int c) {
        Function<CineFX.Brush, Vec3> me = b -> s.e.getPosition(b.partial);
        switch (s.f) {
            case 60:
                if (t == 1) {
                    storm(me, 21, 6.0, 2.6F, 5, true, 60);
                    sigil(s.p(0.0, 0.065, 0.0), UP, 60, 28, 3.4F, false);
                }

                if (t == 12) {
                    star(s.p(0.2, 0.0, 0.0), 10, c);
                }

                if (t == 22) {
                    travel(s, 19.0, 2.6F, 0.0, 11);
                    horizon(s.p(6.0, 1.2, 0.0), s.side, 9.0F, 18, 60, 0.5F);
                }

                if (t == 27) {
                    star(s.p(3.0, 0.0, 0.0), 12, c);
                    horizon(s.p(9.5, 0.6, 0.0), s.way, 9.5F, 20, 60, 0.0F);
                    petals(s.p(5.0, 1.4, 0.0), 60, 80, 6.5, s.way, 42);
                }
                break;
            case 61:
                if (t == 1) {
                    wall(s.p(1.8, 0.0, 0.0), s.way, 17, 6.5F, 3.6F, 61);
                }

                if (t == 6) {
                    storm(me, 14, 5.0, 3.0F, 4, true, 61);
                }

                if (t == 20) {
                    thorns(s.at, 2.6F, 13, 1.6F, 10, 61, Vec3.ZERO);
                    CineFX.shock(s.p(0.6, 0.1, 0.0), UP, 5.0F, 10, c, c);
                }

                if (t == 22) {
                    furrow(s.p(1.0, 0.02, 0.0), s.way, 9.0F, 26, 61, true);
                }

                if (t == 28) {
                    for (int i = -1; i <= 1; i++) {
                        furrow(s.p(1.5, 0.02, 0.0), s.way.yRot((float)i * 0.6F), 8.0F, 30, 61, true);
                    }

                    CineFX.cone(s.p(2.0, 0.6, 0.0), s.way, 5.0F, s.ink);
                }
                break;
            default:
                if (t == 1) {
                    sigil(s.p(0.0, 0.07, 0.0), UP, 62, 32, 7.0F, true);
                }

                if (t == 9) {
                    pool(me, 9.6F, 30, 62);
                    spirit(me, s.way, 26, 3.0F);
                    CineFX.shock(s.at.add(0.0, 0.1, 0.0), UP, 8.0F, 13, c, c);
                }

                if (t == 13) {
                    for (LivingEntity v : s.around(9.4)) {
                        bind(b -> v.getPosition(b.partial), v.getBbHeight(), s.at, 16, 62);
                    }
                }

                if (t == 20) {
                    echoes(s, 6, 2.9, 'R', 1.05F, true);
                }

                if (t == 24) {
                    echoes(s, 5, 3.3, 'L', 1.15F, true);
                }

                if (t == 27) {
                    thorns(s.at, 7.4F, 26, 3.0F, 15, 62, Vec3.ZERO);
                    storm(me, 12, 8.4, 2.4F, 5, false, 62);
                    petals(y(s.at, 0.5), 62, 70, 7.0, Vec3.ZERO, 34);
                }
        }
    }

    static void star(Vec3 at, int life, int c) {
        CineFX.add(
            life,
            (b, t) -> {
                float k = unit((t + 0.5F) / 3.0F);
                float a = unit(((float)life - t) / 5.0F);
                Vec3 top = at.add(0.0, 15.0, 0.0);
                Vec3 tip = top.lerp(at, (double)(k * k));
                Vec3 end = top.lerp(at, Math.max(0.0, (double)(k * k) - 0.55));
                Hit.stroke(b, end, tip, 0.86, 0.5F * a, c, a * 0.7F);
                Hit.stroke(b, end, tip, 0.9, 0.22F * a, 16643839, a);
                b.board(CineFX.FLARE, tip, 1.8F * a, t * 0.2F, 16643839, a);

                for (int i = 0; i < 4; i++) {
                    b.disc(
                        CineFX.RING,
                        at.add(0.0, 0.3 + (double)i * 1.5 * (double)(1.0F - t / (float)life), 0.0),
                        UP,
                        (1.1F + 0.5F * (float)i) * ease((t + 1.0F) / 4.0F),
                        0.0F,
                        c,
                        a * 0.6F
                    );
                }
            }
        );
    }

    static void art(Cinema.Play p, Script.Ev e, Vec3 actor, Vec3 body, Vec3 at) {
        LivingEntity a = p.actor();
        LivingEntity v = p.victim();
        if (a != null && v != null) {
            int f = p.scene.form();
            int life = Math.max(1, e.arg());
            int c = Jin.color(f);
            float w = e.power();
            Strike.S s = new Strike.S();
            s.e = a;
            s.f = f;
            s.ink = CineFX.ink(f);
            s.at = actor;
            s.aim = v.getId();
            Vec3 to = body.subtract(actor).multiply(1.0, 0.0, 1.0);
            s.way = to.lengthSqr() < 0.04 ? p.ground.dir() : to.normalize();
            s.look = s.way;
            s.side = new Vec3(-s.way.z, 0.0, s.way.x);
            s.own = a == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson();
            Function<CineFX.Brush, Vec3> me = b -> a.getPosition(b.partial);
            Function<CineFX.Brush, Vec3> him = b -> v.getPosition(b.partial);
            Vec3 feet = y(body, (double)(-v.getBbHeight()) * 0.5);
            if (e.cue().startsWith("jin_cut_")) {
                char k = e.cue().charAt(8);
                if (k == 'T') {
                    needle(s, w);
                } else {
                    swing(s, k, w, 0.0F, 0.0, null);
                }
            } else {
                String k = e.cue();
                switch (k) {
                    case "jin_storm":
                        storm(me, life, (double)w, w * 0.55F, 4, true, f);
                        break;
                    case "jin_gale":
                        storm(e.at() == null ? him : b -> at, life, (double)w, w * 0.6F, 5, false, f);
                        break;
                    case "jin_petals":
                        petals(e.at() == null ? body : at, f, (int)(24.0F * w), 1.6 * (double)w, s.way.scale(0.8), life);
                        break;
                    case "jin_sigil":
                        sigil(y(at, 0.07), UP, f, life, w, f == 62);
                        break;
                    case "jin_horizon":
                        horizon(e.at() == null ? body : at, s.side, w, life, f, 0.0F);
                        break;
                    case "jin_lines":
                        for (int i = 0; i < 5; i++) {
                            horizon(
                                body.add(CineFX.ball().scale(0.5)),
                                y(s.side.scale(i % 2 == 0 ? 1.0 : -1.0), (double)(i - 2) * 0.55),
                                w,
                                life,
                                f,
                                (float)i * 0.7F
                            );
                        }
                        break;
                    case "jin_wall":
                        wall(s.p(1.3, 0.0, 0.0), s.way, life, w * 1.7F, w, f);
                        break;
                    case "jin_ice":
                        furrow(s.p(0.8, 0.02, 0.0), s.way, w, life, f, true);
                        break;
                    case "jin_thorns":
                        thorns(e.at() == null ? feet : at, w, 15, w * 0.62F, life, f, Vec3.ZERO);
                        break;
                    case "jin_pool":
                        pool(e.at() == null ? me : b -> at, w, life, f);
                        break;
                    case "jin_spirit":
                        spirit(me, s.way, life, w);
                        break;
                    case "jin_bind":
                        bind(him, v.getBbHeight(), feet, life, f);
                        break;
                    case "jin_star":
                        star(e.at() == null ? feet : at, life, c);
                        break;
                    case "jin_echo":
                        echoes(s, (int)w, 2.7, (char)(life % 2 == 0 ? 'R' : 'L'), 1.0F, true);
                        break;
                    case "jin_travel":
                        travel(s, (double)w, 2.4F, f == 61 ? 1.3 : 0.1, life);
                        break;
                    case "jin_wake":
                        CineFX.add(life, (b, t) -> {
                        }, () -> {
                            s.at = a.position();
                            wake(s, (int)(a.level().getGameTime() % 1000L));
                        });
                }
            }
        }
    }

    static {
        for (int f = 0; f < 3; f++) {
            for (String x : SCORE[f]) {
                CLOCK.put(60 + f + x.substring(0, x.indexOf(58)), x.substring(x.indexOf(58) + 1));
            }
        }
    }
}
