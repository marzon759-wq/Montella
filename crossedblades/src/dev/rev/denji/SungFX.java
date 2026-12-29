package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Matrix3f;

final class SungFX {
    static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
    static final int INK = 460046;
    static final int HOT = 16184063;
    static final RenderType ABYSS = CineFX.Paints.of("sung_abyss", false);
    static final RenderType GATE = CineFX.Paints.of("sung_gate", true);
    static final RenderType HUD = CineFX.Paints.of("sung_hud", true);
    static final RenderType PLUME = CineFX.Paints.of("sung_wings", false);
    static final RenderType VEIL = CineFX.Paints.of("sung_wings", true);
    private static final int N = 22;
    private static final WeakHashMap<LivingEntity, Vec3> EYES = new WeakHashMap<>();
    private static final CineFX.Brush STILL = null;
    private static final Map<String, String> CLOCK = new HashMap<>();

    SungFX() {
    }

    private static float unit(float x) {
        return JinFX.unit(x);
    }

    private static float ease(float x) {
        return JinFX.ease(x);
    }

    private static float hash(int i) {
        return IchigoFX.hash(i);
    }

    private static int seed() {
        return CineFX.R.nextInt(9000);
    }

    private static Vec3 y(Vec3 p, double h) {
        return p.add(0.0, h, 0.0);
    }

    static Vec3 along(Vec3 p, Vec3 d, double k) {
        return p.add(d.scale(k));
    }

    private static double r() {
        return CineFX.r();
    }

    static boolean dark(int f) {
        return f >= 74 && f != 75 && f != 76;
    }

    private static int deep(int f) {
        return f == 75 ? 1196138 : (f == 76 ? 401468 : (f == 70 ? 2764342 : 460046));
    }

    private static float size(int f) {
        return f == 81 ? 1.7F : (f == 76 ? 1.28F : (f == 85 ? 1.5F : (f == 87 ? 1.3F : (f == 70 ? 0.86F : 1.0F))));
    }

    static void arc(
        Function<CineFX.Brush, Vec3> mid, Vec3 way, Vec3 across, double a0, double a1, float r, float thick, int life, int f, float strength, float wait
    ) {
        int c = Sung.color(f);
        int sd = seed();
        int deep = deep(f);
        Vec3 n = way.cross(across).normalize();
        boolean jag = f == 76;
        boolean clean = f == 70;
        CineFX.add(
            life + (int)Math.ceil((double)wait),
            (b, t0) -> {
                float t = t0 - wait;
                if (!(t < 0.0F)) {
                    float head = ease((t + 0.7F) / 2.0F);
                    float tail = unit((t - 0.9F) / ((float)life - 1.4F));
                    tail *= tail * 0.97F;
                    if (!(head - tail < 0.02F)) {
                        Vec3 o = mid.apply(b);
                        float fade = unit(((float)life - t) / ((float)life * 0.5F)) * strength;
                        float big = r * (1.0F + 0.035F * t);
                        Vec3 lo = null;
                        Vec3 li = null;
                        Vec3 lc = null;
                        Vec3 lg = null;
                        float la = 0.0F;

                        for (int i = 0; i <= 22; i++) {
                            float k = (float)i / 22.0F;
                            float u = tail + (head - tail) * k;
                            double an = a0 + (a1 - a0) * (double)u;
                            float w = (float)(Math.pow((double)k, 1.15) * Math.pow((double)(1.0F - k), 0.22) * 1.5) * thick;
                            Vec3 d = way.scale(Math.cos(an)).add(across.scale(Math.sin(an)));
                            double bend = jag ? 0.16 * ((double)hash(sd + i + (int)t * 31) - 0.5) : 0.035 * Math.sin((double)(u * 13.0F + (float)sd));
                            float rr = big * (0.84F + 0.16F * k + (jag ? 0.06F * (hash(sd + i * 3 + (int)t * 17) - 0.5F) : 0.0F));
                            Vec3 out = along(along(o, d, (double)rr), n, bend);
                            Vec3 core = along(along(o, d, (double)(rr * (1.0F - w * 0.22F))), n, bend);
                            Vec3 in = along(along(o, d, (double)(rr * (1.0F - w))), n, bend);
                            Vec3 glow = along(along(o, d, (double)(rr * (1.05F + w * 0.26F))), n, bend);
                            float a = fade * (0.12F + 0.88F * k);
                            if (lo != null) {
                                JinFX.quad(b, li, lc, core, in, deep, 0.0F, deep, la * 0.92F, deep, a * 0.92F, deep, 0.0F);
                                JinFX.quad(b, lc, lo, out, core, deep, la * 0.92F, c, la, c, a, deep, a * 0.92F);
                                JinFX.quad(b, lo, lg, glow, out, c, la * (clean ? 0.3F : 0.62F), c, 0.0F, c, 0.0F, c, a * (clean ? 0.3F : 0.62F));
                                b.ribbon(IchigoFX.Paint.PEN, lo, out, 0.012F + 0.02F * w * r, 0.012F + 0.02F * w * r, 16184063, la, a);
                            }

                            lo = out;
                            li = in;
                            lc = core;
                            lg = glow;
                            la = a;
                        }

                        for (int h = 0; h < 3; h++) {
                            float off = 1.08F + 0.07F * (float)h + 0.05F * hash(sd + h);
                            float from = tail + (head - tail) * (0.2F + 0.3F * hash(sd + h * 3));
                            float to = tail + (head - tail) * (0.7F + 0.28F * hash(sd + h * 5));
                            Vec3 last = null;

                            for (int i = 0; i <= 8; i++) {
                                double an = a0 + (a1 - a0) * (double)(from + (to - from) * (float)i / 8.0F);
                                Vec3 q = o.add(way.scale(Math.cos(an) * (double)big * (double)off))
                                    .add(across.scale(Math.sin(an) * (double)big * (double)off));
                                if (last != null) {
                                    b.ribbon(IchigoFX.Paint.PEN, last, q, 0.011F, 0.011F, h == 1 ? 16184063 : c, fade * 0.75F, fade * 0.75F);
                                }

                                last = q;
                            }
                        }

                        if (tail < 0.35F && lo != null) {
                            b.board(CineFX.FLARE, lo, 0.36F * fade * r / 2.0F, t * 0.4F, 16184063, fade);
                        }
                    }
                }
            }
        );
    }

    static void swing(Strike.S s, char kind, float k, float wait, double yaw, Vec3 from) {
        boolean other = Character.isLowerCase(kind);
        char u = Character.toUpperCase(kind);
        switch (u) {
            case 'D':
                swing(s, 'O', k, wait, yaw + 0.2, from);
                swing(s, 'o', k, wait, yaw - 0.2, from);
                return;
            case 'E':
            case 'F':
            case 'G':
            case 'H':
            case 'I':
            case 'J':
            case 'L':
            case 'M':
            case 'N':
            case 'O':
            case 'Q':
            case 'R':
            case 'S':
            case 'U':
            case 'V':
            default:
                double lean = 0.0;
                double a = 1.8;
                double z = -1.7;
                switch (u) {
                    case 'B':
                        lean = 0.7;
                        a = -1.6;
                        z = 1.9;
                    case 'C':
                    case 'D':
                    case 'E':
                    case 'F':
                    case 'G':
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
                    case 'L':
                        lean = -0.12;
                        a = -1.5;
                        z = 1.8;
                        break;
                    case 'O':
                        lean = 1.4707963267948965;
                        a = 2.2;
                        z = -0.85;
                        break;
                    case 'R':
                        lean = 0.75;
                        a = 1.95;
                        z = -1.5;
                        break;
                    case 'S':
                        lean = 0.06;
                        a = 2.6;
                        z = -2.3;
                        break;
                    case 'U':
                        lean = 1.3207963267948966;
                        a = -1.4;
                        z = 1.95;
                }

                Vec3 way = yaw == 0.0 ? s.way : s.way.yRot((float)yaw);
                Vec3 side = new Vec3(-way.z, 0.0, way.x).scale(other ? -1.0 : 1.0);
                Vec3 across = side.scale(Math.cos(lean)).add(0.0, Math.sin(lean), 0.0);
                float big = size(s.f);
                float power = s.own ? 0.45F : 1.0F;
                LivingEntity e = s.e;
                double up = (double)e.getBbHeight() * (s.f == 81 ? 0.8 : 0.62);
                arc(
                    from != null ? b -> y(from, up) : b -> y(e.getPosition(b.partial), up).add(way.scale(0.2)),
                    way,
                    across,
                    a,
                    z,
                    2.2F * k * big,
                    (s.f != 76 && s.f < 83 ? 0.74F : 0.6F) * (s.f == 70 ? 0.55F : 1.0F),
                    k > 1.25F ? 9 : 8,
                    s.f,
                    power,
                    wait
                );
                return;
            case 'K':
                kick(s, k);
                return;
            case 'P':
                fist(s, k, other);
                return;
            case 'T':
                needle(s, k, other ? -0.25 : 0.25, wait);
                return;
            case 'W':
                swing(s, 'S', k, wait, yaw, from);
                swing(s, 'S', k * 0.86F, wait + 0.3F, yaw + Math.PI, from);
                return;
            case 'X':
                swing(s, 'R', k, wait, yaw, from);
                swing(s, 'r', k, wait + 0.35F, yaw, from);
                return;
            case 'Y':
                swing(s, 'L', k, wait, yaw, from);
                swing(s, 'l', k, wait + 0.35F, yaw, from);
                return;
            case 'Z':
                needle(s, k, -0.3, wait);
                needle(s, k, 0.3, wait);
        }
    }

    static void needle(Strike.S s, float k, double off, float wait) {
        float big = k * size(s.f);
        float power = s.own ? 0.5F : 1.0F;
        Vec3 p = s.p(0.5, (double)s.e.getBbHeight() * 0.64, off);
        Vec3 way = s.way.add(s.side.scale(-off * 0.25)).normalize();
        int c = Sung.color(s.f);
        int deep = deep(s.f);
        CineFX.add(
            7 + (int)Math.ceil((double)wait),
            (b, t0) -> {
                float t = t0 - wait;
                if (!(t < 0.0F)) {
                    float go = ease((t + 0.8F) / 1.5F);
                    float shut = unit((t - 1.2F) / 5.2F);
                    float a = power * (1.0F - shut * shut);
                    float w = 0.17F * big * (1.0F - shut);
                    Vec3 q = along(p, way, 3.7 * (double)big * (double)go);
                    Vec3 o = p.lerp(q, (double)shut * 0.9);
                    Hit.stroke(b, o, q, 0.78, w * 1.9F, c, a * 0.5F);
                    Hit.stroke(b, o, q, 0.8, w * 1.25F, deep, a);
                    Hit.stroke(b, o, q, 0.84, w * 0.4F, 16184063, a);

                    for (int i = 0; i < 3; i++) {
                        float g = t - (float)i * 0.6F;
                        if (g > 0.0F) {
                            JinFX.hoop(
                                b,
                                along(p, way, (double)big * (1.0 + (double)i * 0.9)),
                                way,
                                new Vec3(-way.z, 0.0, way.x),
                                (double)(big * (0.12F + 0.13F * g)),
                                0.028F,
                                c,
                                a * 0.8F
                            );
                        }
                    }

                    if (t < 3.0F) {
                        b.board(CineFX.FLARE, q, 0.6F * big * (1.0F - t / 3.0F), 0.6F, 16184063, a);
                    }
                }
            }
        );
    }

    private static void kick(Strike.S s, float k) {
        Vec3 p = s.p(1.3, 1.1, 0.0);
        CineFX.cone(p, s.way, 1.9F * k, s.ink);
        CineFX.shock(p, s.way, 1.9F * k, 7, 16777215, Sung.color(s.f));
        Hit.lines(p, s.way, 0.7F * k, 8, Sung.color(s.f));
    }

    private static void fist(Strike.S s, float k, boolean other) {
        Vec3 p = s.p(1.7 * (double)size(s.f), (double)s.e.getBbHeight() * 0.7, other ? -0.4 : 0.4);
        CineFX.cone(p, s.way, 2.2F * k * size(s.f), s.ink);
        CineFX.shock(p, s.way, 2.0F * k * size(s.f), 8, 16777215, Sung.color(s.f));
        Hit.star(p, s.way, 0.7F * k, 5, 9, Sung.color(s.f));
    }

    static void smoke(Vec3 at, int f, int count, double spread, double rise, float size) {
        int c = Sung.color(f);

        for (int i = 0; i < CineFX.amount((double)count); i++) {
            Vec3 p = at.add(r() * spread, CineFX.R.nextDouble() * 0.4, r() * spread);
            if (i % 3 == 0) {
                CineFX.flame(
                    p,
                    new Vec3(r() * 0.02, rise * (0.7 + 0.5 * CineFX.R.nextDouble()), r() * 0.02),
                    size * 0.62F,
                    0.004F,
                    9 + CineFX.R.nextInt(7),
                    c,
                    460046,
                    0.8F
                );
            } else {
                CineFX.puff(
                    p,
                    new Vec3(r() * 0.03, rise * (0.5 + 0.7 * CineFX.R.nextDouble()), r() * 0.03),
                    size,
                    0.018F,
                    14 + CineFX.R.nextInt(12),
                    i % 2 == 0 ? 460046 : IchigoFX.mix(c, 460046, 0.72F),
                    0.62F
                );
            }
        }
    }

    static void presence(LivingEntity e, int f, boolean own) {
        if (Garou.is(f)) {
            GarouFX.presence(e, f, own);
        } else {
            Vec3 look = Vec3.directionFromRotation(0.0F, e.yHeadRot);
            Vec3 side = new Vec3(-look.z, 0.0, look.x);
            double tall = f == 81 ? 1.32 : (Ranks.is(f) ? (double)Ranks.SCALE[f - 83] : 1.0);
            Vec3 eye = f == 86
                ? e.position().add(look.scale(0.95 * tall)).add(0.0, 1.0 * tall, 0.0)
                : e.position().add(look.scale(0.2)).add(0.0, 1.72 * tall, 0.0);
            Vec3 was = EYES.put(e, eye);
            if (!own && f >= 74 && was != null) {
                double step = was.distanceTo(eye);
                int c = Sung.color(f);
                if (step > 0.3 && step < 1.5 && Math.abs(eye.subtract(was).normalize().dot(cam(eye))) < 0.8) {
                    for (int i = -1; i <= 1; i += 2) {
                        Vec3 o = side.scale(0.075 * (double)i * tall);
                        Vec3 p = was.add(o);
                        Vec3 q = eye.add(o);
                        CineFX.add(5, (b, t) -> {
                            float a = 1.0F - t / 5.0F;
                            b.ribbon(CineFX.STREAK, p, q, 0.05F * a * a, 0.055F * a, c, a * 0.8F, a);
                        });
                    }
                }

                if ((f == 78 || f == 79 || f == 81 || f >= 83) && e.tickCount % (f >= 83 ? 3 : 2) == 0) {
                    smoke(y(e.position(), 0.05), f, f == 81 ? 3 : 1, (double)e.getBbWidth() * 0.7, 0.05, f == 81 ? 0.42F : 0.24F);
                }
            }
        }
    }

    private static Vec3 cam(Vec3 at) {
        return at.subtract(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()).normalize();
    }

    private static void ghost(Strike.S s, float a) {
        if (!s.own) {
            CineFX.ghost(s.e, null, dark(s.f) ? 9 : 6, dark(s.f) ? 1708080 : IchigoFX.mix(Sung.color(s.f), 1054768, 0.55F), a);
        }
    }

    private static void rush(Strike.S s, int t) {
        if (t % 2 == 0) {
            ghost(s, 0.42F);
        }

        int c = Sung.color(s.f);

        for (int i = -1; i <= 1; i += 2) {
            double h = 0.3 + 0.24 * (double)((t * 2 + i + 1) % 6);
            Vec3 p = s.p(-2.6, h, (double)i * 0.5);
            Vec3 q = s.p(0.3, h + 0.05, (double)i * 0.36);
            CineFX.add(5, (b, k) -> {
                float a = 1.0F - k / 5.0F;
                Hit.stroke(b, p, q, 0.8, 0.05F * a, deep(s.f), a * 0.8F);
                Hit.stroke(b, p, q, 0.88, 0.018F * a, c, a);
            });
        }

        if (dark(s.f)) {
            smoke(s.p(-0.4, 0.5, 0.0), s.f, 3, 0.35, 0.03, 0.3F);
        } else if (s.e.onGround()) {
            for (int i = 0; i < CineFX.amount(2.0); i++) {
                CineFX.puff(s.p(-0.5, 0.1, 0.0), s.way.scale(-0.08).add(CineFX.ball().scale(0.05)), 0.32F, 0.05F, 13, 13618114, 0.4F);
            }
        }
    }

    private static void echoes(Strike.S s, int count, double far, String kinds, float k, boolean round) {
        LivingEntity prey = s.prey(9.0);
        Vec3 mid = prey == null ? s.p(2.2, 0.0, 0.0) : prey.position();
        List<Vec3> who = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            double an = round ? (double)i * Math.PI * 2.0 / (double)count + 0.5 : ((double)i - (double)(count - 1) / 2.0) * 1.2;
            Vec3 d = s.way.scale(-Math.cos(an)).add(s.side.scale(Math.sin(an)));
            Vec3 p = along(mid, d, far);
            who.add(p);
            Strike.S o = new Strike.S();
            o.e = s.e;
            o.f = s.f;
            o.ink = s.ink;
            o.at = p;
            o.own = false;
            o.aim = s.aim;
            o.look = d.scale(-1.0);
            o.way = o.look;
            o.side = new Vec3(d.z, 0.0, -d.x);
            swing(o, kinds.charAt(i % kinds.length()), k, 0.8F + (float)i * 0.7F, 0.0, p);
        }

        CineFX.ghost(s.e, who, 9, dark(s.f) ? 1708080 : (s.f == 72 ? 4984864 : 1585228), 0.7F);
    }

    static void grave(Function<CineFX.Brush, Vec3> who, float size, int life, int f) {
        int c = Sung.color(f);
        CineFX.add(life, (b, t) -> {
            float in = ease(t / Math.min(9.0F, (float)life * 0.4F));
            float a = unit(((float)life - t) / ((float)life * 0.3F));
            Vec3 p = y(who.apply(b), 0.045);
            b.disc(ABYSS, p, UP, size * 1.3F * in, t * 0.05F, 460046, a);
            b.disc(ABYSS, y(p, 0.01), UP, size * 0.98F * in, -t * 0.075F, 460046, a);
            b.disc(GATE, y(p, 0.022), UP, size * 1.36F * in, t * 0.05F, c, a * 0.95F);
            b.disc(GATE, y(p, 0.028), UP, size * 0.72F * in, -t * 0.09F, IchigoFX.mix(c, 16184063, 0.3F), a * 0.5F);
        }, () -> {
        });
        JinFX.pool(who, size * 0.8F, life, f);
    }

    static void pillar(Vec3 at, float wide, float tall, int life, int f) {
        int c = Sung.color(f);
        int sd = seed();
        CineFX.add(life, (b, t) -> {
            float up = ease((t + 0.5F) / 5.0F);
            float a = unit(((float)life - t) / ((float)life * 0.55F)) * unit((float)(y(at, 1.2).distanceTo(b.eye) - 1.8) / 2.6F);

            for (int pass = 0; pass < 2; pass++) {
                for (int i = 0; i < 9; i++) {
                    double an = (double)i * Math.PI * 2.0 / 9.0 + (double)sd;
                    Vec3 last = null;
                    float lw = 0.0F;

                    for (int j = 0; j <= 9; j++) {
                        double u = (double)j / 9.0;
                        double turn = an + u * 1.4 + (double)t * 0.12;
                        double rr = (double)wide * (0.95 - 0.55 * u + 0.12 * Math.sin(u * 7.0 - (double)t * 0.7 + (double)i));
                        Vec3 q = at.add(Math.cos(turn) * rr, (double)tall * u * (double)up * (0.65 + 0.5 * (double)hash(sd + i)), Math.sin(turn) * rr);
                        float w = wide * 0.3F * (float)(1.0 - u) * a;
                        float z0 = (float)(1.0 - (u - 0.111) * 0.75) * a;
                        float z1 = (float)(1.0 - u * 0.75) * a;
                        if (last != null) {
                            if (pass == 0) {
                                b.ribbon(CineFX.STREAK, last, q, lw * 2.1F, w * 2.1F, c, z0 * 0.5F, z1 * 0.5F);
                            } else {
                                b.ribbon(IchigoFX.Paint.PEN, last, q, lw, w, 460046, z0 * 0.92F, z1 * 0.92F);
                            }
                        }

                        last = q;
                        lw = w;
                    }
                }
            }
        });
    }

    static void hands(Vec3 at, float radius, int count, float tall, int life, int f) {
        int c = Sung.color(f);
        int sd = seed();
        CineFX.add(life, (b, t) -> {
            for (int i = 0; i < count; i++) {
                float k = t - 3.0F * hash(sd + i * 3);
                if (!(k < 0.0F)) {
                    float up = ease(k / 3.0F) * unit(((float)life - t) / 4.0F);
                    float h = tall * (0.7F + 0.5F * hash(sd + i));
                    double an = (double)i * Math.PI * 2.0 / (double)count + (double)hash(sd + i * 7);
                    double rr = (double)radius * (0.5 + 0.5 * (double)hash(sd + i * 5));
                    Vec3 in = new Vec3(-Math.cos(an), 0.0, -Math.sin(an));
                    Vec3 s = new Vec3(-in.z, 0.0, in.x);
                    Vec3 p = at.add(Math.cos(an) * rr, 0.0, Math.sin(an) * rr);
                    Vec3 wrist = along(p, in, 0.12).add(0.0, (double)(h * up), 0.0);
                    b.ribbon(IchigoFX.Paint.PEN, p, wrist, 0.115F, 0.075F, c, 0.25F * up, 0.8F * up);
                    b.ribbon(IchigoFX.Paint.PEN, p, wrist, 0.09F, 0.055F, 460046, up, up);

                    for (int j = -2; j <= 2; j++) {
                        double open = 0.7 + 0.35 * Math.sin((double)t * 0.5 + (double)i + (double)j);
                        Vec3 m = wrist.add(s.scale((double)j * 0.055)).add(0.0, 0.13 * (double)up, 0.0).add(in.scale(-0.03));
                        Vec3 tip = m.add(s.scale((double)j * 0.03 * open)).add(in.scale(0.13 * (1.5 - open))).add(0.0, 0.1 * open, 0.0);
                        b.ribbon(IchigoFX.Paint.PEN, wrist, m, 0.03F, 0.026F, 460046, up, up);
                        b.ribbon(IchigoFX.Paint.PEN, m, tip, 0.026F, 0.008F, 460046, up, up);
                        b.ribbon(IchigoFX.Paint.PEN, m, tip, 0.006F, 0.004F, c, up, up);
                    }
                }
            }
        });
    }

    static void authority(Function<CineFX.Brush, Vec3> whom, Vec3 way, float size, int life, int f) {
        int c = Sung.color(f);
        Vec3 side = new Vec3(-way.z, 0.0, way.x);
        CineFX.add(
            life,
            (b, t) -> {
                Vec3 o = whom.apply(b);
                if (o != null) {
                    float in = unit((t + 0.5F) / 3.0F);
                    float shut = ease((t - 1.5F) / 3.0F);
                    float a = in * unit(((float)life - t) / 3.0F);

                    for (int i = 0; i < 5; i++) {
                        boolean thumb = i == 0;
                        double h = thumb ? -0.12 : 0.42 - 0.27 * (double)(i - 1);
                        double sgn = thumb ? 1.0 : -1.0;
                        Vec3 last = null;
                        float lw = 0.0F;

                        for (int j = 0; j <= 10; j++) {
                            double u = (double)j / 10.0;
                            double an = (1.75 - u * (1.4 + 1.35 * (double)shut)) * sgn;
                            double rr = (double)size * (1.15 - 0.42 * (double)shut);
                            Vec3 q = o.add(side.scale(Math.sin(an) * rr))
                                .add(way.scale(-Math.cos(an) * rr))
                                .add(0.0, h * (double)size + 0.05 * Math.sin((double)t * 0.7 + (double)i), 0.0);
                            float w = size * (0.135F - 0.055F * (float)u) * (float)Math.sqrt(Math.max(0.03, 1.0 - u * 0.9)) * (j != 3 && j != 6 ? 1.0F : 1.14F);
                            if (last != null) {
                                b.ribbon(IchigoFX.Paint.PEN, last, q, lw * 1.25F, w * 1.25F, c, a * 0.4F, a * 0.4F);
                                b.ribbon(IchigoFX.Paint.PEN, last, q, lw, w, 460046, a * 0.55F, a * 0.55F);
                                b.ribbon(CineFX.STREAK, last, q, lw * 1.6F, w * 1.6F, c, a * 0.55F, a * 0.55F);
                            }

                            last = q;
                            lw = w;
                        }

                        if (last != null) {
                            b.board(CineFX.GLOW, last, 0.16F * size, 0.0F, 16184063, a * 0.7F);
                        }
                    }

                    for (int i = 0; i < 3; i++) {
                        b.disc(
                            CineFX.RING,
                            y(o, (double)(i - 1) * 0.55 * (double)size),
                            UP,
                            size * (1.25F - 0.45F * shut) * (1.0F + 0.05F * (float)Math.sin((double)(t + (float)i))),
                            t * 0.1F,
                            c,
                            a * 0.5F
                        );
                    }
                }
            },
            () -> {
                Vec3 g = null;

                for (int i = 0; i < CineFX.amount(2.0); i++) {
                    CineFX.spark(
                        at0(whom).add(CineFX.ball().scale((double)size * 1.3)),
                        new Vec3(0.0, 0.09, 0.0),
                        0.022F,
                        5.0F,
                        8,
                        i % 2 == 0 ? 16184063 : c,
                        -0.004F
                    );
                }
            }
        );
    }

    private static Vec3 at0(Function<CineFX.Brush, Vec3> f) {
        try {
            Vec3 v = f.apply(STILL);
            return v == null ? Vec3.ZERO : v;
        } catch (RuntimeException var2) {
            return new Vec3(0.0, -999.0, 0.0);
        }
    }

    static void window(Vec3 at, Vec3 face, float w, float h, int life, int f, boolean alarm) {
        Vec3 side = new Vec3(-face.z, 0.0, face.x).normalize();
        int c = alarm ? 16728144 : (f == 71 ? 3655935 : Sung.color(f));
        int sd = seed();
        CineFX.add(
            life,
            (b, t) -> {
                float open = ease((t + 0.4F) / 3.0F);
                float a = unit(((float)life - t) / 3.5F) * unit((float)p(b, at) / 1.4F - 0.6F);
                float ww = w * open;
                float hh = h * (0.12F + 0.88F * ease((t - 1.2F) / 3.0F));
                Vec3 x = side.scale((double)ww);
                Vec3 v = new Vec3(0.0, (double)hh, 0.0);
                Vec3[] q = new Vec3[]{at.subtract(x).subtract(v), at.add(x).subtract(v), at.add(x).add(v), at.subtract(x).add(v)};
                JinFX.quad(b, q[0], q[1], q[2], q[3], 267310, 0.62F * a, 267310, 0.62F * a, 666709, 0.42F * a, 666709, 0.42F * a);

                for (int i = 0; i < 4; i++) {
                    b.ribbon(CineFX.STREAK, q[i], q[(i + 1) % 4], 0.07F, 0.07F, c, a * 0.7F, a * 0.7F);
                    b.ribbon(IchigoFX.Paint.PEN, q[i], q[(i + 1) % 4], 0.012F, 0.012F, 16184063, a, a);
                }

                for (int i = 0; i < 4; i++) {
                    Vec3 k = q[i].subtract(at).scale(1.09);
                    b.ribbon(IchigoFX.Paint.PEN, at.add(k), at.add(k.multiply(0.72, 1.0, 0.72)), 0.016F, 0.004F, c, a, a);
                    b.ribbon(IchigoFX.Paint.PEN, at.add(k), at.add(k.multiply(1.0, 0.5, 1.0)), 0.016F, 0.004F, c, a, a);
                }

                int rows = 5;

                for (int i = 0; i < rows; i++) {
                    float type = unit((t - 3.0F - (float)i * 0.7F) / 2.0F);
                    if (!(type <= 0.0F)) {
                        double u = 0.66 - 0.32 * (double)i;
                        double l = i == 0 ? 0.42 : 0.35 + 0.4 * (double)hash(sd + i);
                        Vec3 m = at.add(0.0, (double)hh * u, 0.0);
                        Vec3 from = m.subtract(side.scale((double)ww * (i == 0 ? l : 0.8)));
                        b.ribbon(
                            IchigoFX.Paint.PEN,
                            from,
                            from.add(side.scale((double)(ww * 2.0F) * l * (double)type)),
                            hh * (i == 0 ? 0.07F : 0.035F),
                            hh * (i == 0 ? 0.07F : 0.035F),
                            i == 0 ? 16184063 : c,
                            a * 0.95F,
                            a * 0.8F
                        );
                    }
                }
            }
        );
    }

    private static double p(CineFX.Brush b, Vec3 at) {
        return at.distanceTo(b.eye);
    }

    static void bolt(Vec3 from, Vec3 to, int c, float w, int life) {
        int sd = seed();
        Vec3 d = to.subtract(from);
        Vec3 x = (Math.abs(d.normalize().y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : d.cross(UP)).normalize();
        Vec3 z = d.cross(x).normalize();
        int m = Math.max(5, Math.min(22, (int)(d.length() * 1.8)));
        double wide = Math.min(0.6, d.length() * 0.08);
        CineFX.add(
            life,
            (b, t) -> {
                int beat = (int)(t / 2.0F) * 57 + sd;
                float a = unit(((float)life - t) / ((float)life * 0.6F)) * (0.72F + 0.28F * hash(beat));
                Vec3 last = from;

                for (int i = 1; i <= m; i++) {
                    double u = (double)i / (double)m;
                    double k = i == m ? 0.0 : wide;
                    Vec3 q = from.add(d.scale(u))
                        .add(x.scale(((double)hash(beat + i) - 0.5) * 2.0 * k))
                        .add(z.scale(((double)hash(beat + i * 7) - 0.5) * 2.0 * k));
                    b.ribbon(CineFX.STREAK, last, q, w * 0.36F, w * 0.36F, c, a * 0.7F, a * 0.7F);
                    b.ribbon(IchigoFX.Paint.PEN, last, q, w * 0.11F, w * 0.11F, c, a, a);
                    b.ribbon(IchigoFX.Paint.PEN, last, q, w * 0.055F, w * 0.055F, 16777215, a, a);
                    if (i < m && hash(beat + i * 13) > 0.55F) {
                        Vec3 o = q.add(x.scale(((double)hash(beat + i * 17) - 0.5) * 3.4 * wide))
                            .add(z.scale(((double)hash(beat + i * 19) - 0.5) * 3.4 * wide))
                            .add(d.scale(0.07));
                        Vec3 n = o.add(x.scale(((double)hash(beat + i * 23) - 0.5) * 1.8 * wide)).add(d.scale(0.05));
                        b.ribbon(CineFX.STREAK, q, o, w * 0.3F, w * 0.2F, c, a * 0.7F, a * 0.5F);
                        b.ribbon(IchigoFX.Paint.PEN, q, o, w * 0.05F, w * 0.03F, 16777215, a, a);
                        b.ribbon(IchigoFX.Paint.PEN, o, n, w * 0.03F, 0.002F, c, a, 0.0F);
                    }

                    last = q;
                }

                b.board(CineFX.FLARE, to, w * 1.5F * a, (float)sd, 16184063, a);
            }
        );
    }

    private static void crystal(CineFX.Brush b, Vec3 p, Vec3 tip, double w, float a, float turn) {
        Vec3[] m = new Vec3[5];
        Vec3[] n = new Vec3[5];
        Vec3 neck = p.lerp(tip, 0.72);

        for (int i = 0; i < 5; i++) {
            double an = (double)turn + (double)i * Math.PI * 2.0 / 5.0;
            Vec3 d = new Vec3(Math.cos(an) * w, 0.0, Math.sin(an) * w);
            m[i] = p.add(d);
            n[i] = neck.add(d.scale(0.72));
        }

        int[] face = new int[]{4166614, 9426175, 14546687, 7060464, 11855615};

        for (int i = 0; i < 5; i++) {
            int j = (i + 1) % 5;
            JinFX.quad(b, m[i], m[j], n[j], n[i], 1859230, a * 0.86F, 1859230, a * 0.86F, face[i], a * 0.8F, face[i], a * 0.8F);
            JinFX.quad(b, n[i], n[j], tip, tip, face[i], a * 0.8F, face[i], a * 0.8F, 16777215, a * 0.95F, 16777215, a * 0.95F);
            b.ribbon(IchigoFX.Paint.PEN, m[i], n[i], 0.008F, 0.012F, 15727615, a * 0.5F, a);
            b.ribbon(IchigoFX.Paint.PEN, n[i], tip, 0.012F, 0.006F, 16777215, a, a);
        }
    }

    static void ice(Vec3 at, float radius, int count, float tall, int life) {
        int sd = seed();
        CineFX.add(
            life,
            (b, t) -> {
                for (int i = 0; i < count; i++) {
                    float h = hash(sd + i);
                    float k = t - 2.2F * hash(sd + i * 3);
                    if (!(k < 0.0F)) {
                        float up = ease(k / 1.8F) * unit(((float)life - t) / 3.0F);
                        double an = (double)i * Math.PI * 2.0 / (double)count + (double)h * 0.5;
                        double r = (double)radius * (0.5 + 0.55 * (double)h);
                        Vec3 p = at.add(Math.cos(an) * r, -0.08, Math.sin(an) * r);
                        Vec3 tip = p.add(
                            Math.cos(an) * 0.42 * (double)tall * (double)h,
                            (double)tall * (0.5 + 0.65 * (double)h) * (double)up,
                            Math.sin(an) * 0.42 * (double)tall * (double)h
                        );
                        crystal(
                            b,
                            p,
                            tip,
                            (0.1 + 0.07 * (double)tall) * (0.7 + 0.5 * (double)h) * (0.4 + 0.6 * (double)up),
                            unit((float)p.distanceTo(b.eye) / 1.5F - 0.8F),
                            (float)(sd + i)
                        );
                    }
                }

                b.disc(CineFX.RING, y(at, 0.05), UP, radius * 1.5F * ease(t / 5.0F), 0.0F, 12577791, unit(((float)life - t) / (float)life) * 0.7F);
            }
        );
    }

    static void glacier(Vec3 at, Vec3 way, float len, int life) {
        Vec3 side = new Vec3(-way.z, 0.0, way.x);
        int sd = seed();
        int m = (int)(len * 1.6F);
        CineFX.add(
            life,
            (b, t) -> {
                for (int i = 0; i < m; i++) {
                    float k = t - (float)i * 4.2F / (float)m;
                    if (!(k < 0.0F)) {
                        float up = ease(k / 1.7F) * unit(((float)life - t) / 4.0F);
                        float h = hash(sd + i);
                        float big = 0.5F + 0.85F * (float)i / (float)m;
                        Vec3 p = at.add(way.scale(((double)i + 0.5) * (double)len / (double)m)).add(side.scale(((double)h - 0.5) * 1.3));
                        Vec3 tip = p.add(side.scale(((double)h - 0.5) * 1.3 * (double)big))
                            .add(way.scale(0.55 * (double)big))
                            .add(0.0, (double)big * (0.8 + (double)h) * (double)up, 0.0);
                        crystal(b, p, tip, 0.17 * (double)big, unit((float)p.distanceTo(b.eye) / 1.5F - 0.8F), (float)(sd + i));
                    }
                }
            }
        );
    }

    private static void crackle(Strike.S s, int n) {
        if (!s.own) {
            for (int i = 0; i < n; i++) {
                Vec3 p = s.p(r() * 0.7, 0.2 + CineFX.R.nextDouble() * 1.7, r() * 0.7);
                bolt(p, p.add(CineFX.ball().scale(0.9)), Sung.color(s.f), 0.16F, 3);
            }
        }
    }

    private static void knife(CineFX.Brush b, Vec3 tip, Vec3 d, float len, int c, float a) {
        Vec3 look = tip.subtract(b.eye);
        Vec3 s = d.cross(look);
        if (!(s.lengthSqr() < 1.0E-7)) {
            s = s.normalize().scale((double)len * 0.1);
            Vec3 neck = tip.subtract(d.scale((double)len * 0.68));
            Vec3 butt = tip.subtract(d.scale((double)len));
            Vec3 belly = tip.subtract(d.scale((double)len * 0.34));
            b.ribbon(CineFX.STREAK, tip.add(d.scale(0.2)), butt.subtract(d.scale((double)len * 2.4)), len * 0.17F, 0.0F, c, a * 0.95F, 0.0F);
            JinFX.quad(b, tip, belly.add(s.scale(1.25)), neck.add(s.scale(0.7)), neck, 16184063, a, c, a, c, a, 460046, a);
            JinFX.quad(b, tip, belly.subtract(s.scale(0.7)), neck.subtract(s.scale(0.6)), neck, 16184063, a, 460046, a, 460046, a, 460046, a);
            b.ribbon(IchigoFX.Paint.PEN, neck.subtract(s.scale(1.5)), neck.add(s.scale(1.5)), len * 0.035F, len * 0.035F, 460046, a, a);
            b.ribbon(IchigoFX.Paint.PEN, neck, butt, len * 0.05F, len * 0.04F, 460046, a, a);
        }
    }

    static void toss(Vec3 from, Vec3 to, int f, float len, int life, float wait) {
        int c = f == 75 ? 10217727 : Sung.color(f);
        Vec3 d = to.subtract(from).normalize();
        double far = from.distanceTo(to);
        double pace = Math.max(1.6, far / Math.max(3.0, (double)life * 0.6));
        CineFX.add(life + (int)Math.ceil((double)wait), (b, t0) -> {
            float t = t0 - wait;
            if (!(t < 0.0F)) {
                double k = Math.min(far, 0.7 + (double)t * pace);
                knife(b, along(from, d, k), d, len, c, unit(((float)life - t) / 2.5F));
                if (k >= far) {
                    b.board(CineFX.FLARE, to, 0.5F * unit(((float)life - t) / 4.0F), t, 16184063, unit(((float)life - t) / 4.0F));
                }
            }
        });
    }

    static void rain(Vec3 mid, float radius, int count, int f, int hang, int life) {
        int c = Sung.color(f);
        int sd = seed();
        CineFX.add(life, (b, t) -> {
            for (int i = 0; i < count; i++) {
                float in = unit((t - 0.18F * (float)(i % 20)) / 2.5F);
                float go = t - (float)hang - 0.32F * (float)(i % 25);
                if (!(in <= 0.0F)) {
                    double an = (double)i * 2.39996 + (double)sd;
                    double rr = (double)radius * Math.sqrt(((double)i + 0.5) / (double)count);
                    Vec3 end = mid.add(Math.cos(an) * rr, 0.25, Math.sin(an) * rr);
                    Vec3 top = mid.add(Math.cos(an) * rr * 1.25, 6.2 + 1.8 * (double)hash(sd + i), Math.sin(an) * rr * 1.25);
                    Vec3 d = end.subtract(top).normalize();
                    double all = top.distanceTo(end);
                    double k = go <= 0.0F ? -0.35 * (double)unit((t - (float)hang + 4.0F) / 4.0F) : Math.min(all, (double)go * 2.6);
                    float a = in * (k >= all ? unit(1.0F - (float)((double)go * 2.6 - all) / 14.0F) : 1.0F);
                    if (a > 0.0F) {
                        knife(b, along(top, d, k), d, 0.95F, c, a);
                    }
                }
            }
        });
    }

    static void rift(Vec3 at, Vec3 along, float len, int life, int f, float wait) {
        int c = Sung.color(f);
        int sd = seed();
        Vec3 d = along.normalize();
        CineFX.add(life + (int)Math.ceil((double)wait), (b, t0) -> {
            float t = t0 - wait;
            if (!(t < 0.0F)) {
                Vec3 s = d.cross(at.subtract(b.eye));
                if (!(s.lengthSqr() < 0.001)) {
                    s = s.normalize();
                    float in = ease((t + 0.6F) / 2.0F);
                    float open = ease((t - 0.8F) / 4.0F) * unit(((float)life - t) / ((float)life * 0.35F));
                    float a = unit(((float)life - t) / 3.0F);
                    Vec3 lp = null;
                    Vec3 lq = null;
                    int m = 14;

                    for (int i = 0; i <= m; i++) {
                        double u = (double)i / (double)m * 2.0 - 1.0;
                        double w = (1.0 - u * u) * (double)len * (0.022 + 0.17 * (double)open);
                        double j = ((double)hash(sd + i) - 0.5) * (double)len * 0.11;
                        Vec3 o = along(along(at, d, u * (double)len * (double)in), s, j);
                        Vec3 p = along(o, s, w * (0.6 + 0.8 * (double)hash(sd + i * 3)));
                        Vec3 q = along(o, s, -w * (0.6 + 0.8 * (double)hash(sd + i * 5)));
                        if (lp != null) {
                            JinFX.quad(b, lp, p, q, lq, 328459, a, 328459, a, 328459, a, 328459, a);
                            b.ribbon(CineFX.STREAK, lp, p, 0.16F, 0.16F, c, a, a);
                            b.ribbon(CineFX.STREAK, lq, q, 0.16F, 0.16F, c, a, a);
                            b.ribbon(IchigoFX.Paint.PEN, lp, p, 0.022F, 0.022F, 16184063, a, a);
                            b.ribbon(IchigoFX.Paint.PEN, lq, q, 0.022F, 0.022F, 16184063, a, a);
                        }

                        lp = p;
                        lq = q;
                    }
                }
            }
        });
    }

    static void pulse(Vec3 at, float size, int life, int f) {
        int c = Sung.color(f);
        CineFX.add(life, (b, t) -> {
            float k = ease((t + 0.4F) / (float)life);
            float a = unit(((float)life - t) / ((float)life * 0.6F));

            for (int i = 0; i < 2; i++) {
                float r = size * k * (1.0F - 0.22F * (float)i);
                b.disc(CineFX.RING, y(at, 0.1 - Math.min(1.0, at.y)), UP, 0.0F, 0.0F, c, 0.0F);
                b.board(CineFX.RING, at, r, t * 0.05F, i == 0 ? c : 16184063, a * (i == 0 ? 0.9F : 0.4F));
            }

            b.disc(CineFX.RING, along(at, UP, -0.95), UP, size * k * 1.15F, 0.0F, c, a);
            if (t < 4.0F) {
                b.board(CineFX.FLARE, at, size * 0.36F * (1.0F - t / 4.0F), 0.78F, 16184063, 1.0F - t / 4.0F);
            }
        });
    }

    static void giant(Vec3 from, Vec3 to, float size, int life, int f, int land) {
        int c = Sung.color(f);
        Vec3 way = to.subtract(from).multiply(1.0, 0.0, 1.0).normalize();
        Vec3 side = new Vec3(-way.z, 0.0, way.x);
        Vec3 up = from.add(0.0, (double)size * 3.1, 0.0);
        CineFX.add(life, (b, t) -> {
            float k = unit(t / (float)land);
            float go = k * k * k;
            float a = unit((t + 1.0F) / 3.0F) * unit(((float)life - t) / 5.0F);
            Vec3 hand = up.lerp(y(to, (double)size * 0.32), (double)go);
            Vec3 last = from.add(way.scale((double)(-size) * 0.6)).add(0.0, (double)size * 0.8, 0.0);
            float near = unit((float)hand.distanceTo(b.eye) / size - 0.7F);
            a *= near;
            Vec3 elbow = last.lerp(hand, 0.5).add(0.0, (double)size * 0.75 * (double)(1.0F - go), 0.0).add(side.scale((double)size * 0.35));
            Vec3 l = last;
            float lw = size * 0.3F;

            for (int i = 1; i <= 10; i++) {
                double u = (double)i / 10.0;
                Vec3 q = last.lerp(elbow, u).lerp(elbow.lerp(hand, u), u);
                float w = size * (0.3F - 0.08F * (float)u);
                b.ribbon(IchigoFX.Paint.PEN, l, q, lw * 1.22F, w * 1.22F, c, a * 0.55F, a * 0.55F);
                b.ribbon(IchigoFX.Paint.PEN, l, q, lw, w, 460046, a * 0.94F, a * 0.94F);
                l = q;
                lw = w;
            }

            Vec3 d = hand.subtract(elbow).normalize();

            for (int i = -2; i <= 2; i++) {
                Vec3 o = hand.add(side.scale((double)((float)i * size) * 0.13));
                Vec3 m = o.add(d.scale((double)size * 0.34)).add(0.0, (double)size * 0.06, 0.0);
                Vec3 n = m.add(d.scale((double)size * 0.16)).add(0.0, (double)(-size) * 0.22, 0.0);
                b.ribbon(IchigoFX.Paint.PEN, o, m, size * 0.1F, size * 0.085F, c, a * 0.5F, a * 0.5F);
                b.ribbon(IchigoFX.Paint.PEN, o, m, size * 0.08F, size * 0.07F, 460046, a, a);
                b.ribbon(IchigoFX.Paint.PEN, m, n, size * 0.07F, size * 0.02F, 460046, a, a);
                b.ribbon(CineFX.STREAK, m, n, size * 0.06F, 0.01F, c, a * 0.8F, a);
            }
        }, () -> {
        });
    }

    static void crescent(Strike.S s, double far, float r, double lean, int life) {
        Vec3 at = s.p(0.8, (double)s.e.getBbHeight() * 0.62, 0.0);
        Vec3 way = s.way;
        Vec3 across = s.side.scale(Math.cos(lean)).add(0.0, Math.sin(lean), 0.0);
        int c = Sung.color(s.f);
        int deep = deep(s.f);
        int sd = seed();
        float power = s.own ? 0.6F : 1.0F;
        CineFX.add(life, (b, t) -> {
            float k = ease(t / (float)life);
            float a = unit(((float)life - t) / 3.0F) * power;
            float open = ease((t + 1.0F) / 3.0F);
            Vec3 o = along(at, way, far * (double)k - (double)r * 0.6);
            Vec3 la = null;
            Vec3 lb = null;
            Vec3 lc = null;

            for (int i = 0; i <= 18; i++) {
                double an = ((double)i / 18.0 - 0.5) * 2.5 * (double)open;
                double w = Math.sin(Math.PI * (double)i / 18.0) * 0.34;
                double z = s.f == 76 ? 0.1 * ((double)hash(sd + i + (int)t * 9) - 0.5) : 0.0;
                Vec3 d = way.scale(Math.cos(an)).add(across.scale(Math.sin(an)));
                Vec3 p = o.add(d.scale((double)r * (1.0 + z)));
                Vec3 q = o.add(d.scale((double)r * (1.0 - w + z)));
                Vec3 g = o.add(d.scale((double)r * (1.0 - w * 2.8)));
                if (la != null) {
                    JinFX.quad(b, lc, lb, q, g, deep, 0.0F, deep, a * 0.7F, deep, a * 0.7F, deep, 0.0F);
                    JinFX.quad(b, lb, la, p, q, deep, a, c, a, c, a, deep, a);
                    b.ribbon(CineFX.STREAK, la, p, 0.11F, 0.11F, c, a, a);
                    b.ribbon(IchigoFX.Paint.PEN, la, p, 0.018F, 0.018F, 16184063, a, a);
                }

                la = p;
                lb = q;
                lc = g;
            }
        });
    }

    static void wings(LivingEntity e, Vec3 way, int f, float big, int life) {
        float size = f == 81 ? big * 0.6F : Math.min(1.5F, big * 0.55F);
        int c = Sung.color(f);
        Vec3 side = new Vec3(-way.z, 0.0, way.x);
        CineFX.add(
            life,
            (b, t) -> {
                float in = ease((t + 0.3F) / 6.0F);
                float a = in * unit(((float)life - t) / 6.0F);
                float beat = 0.12F * (float)Math.sin((double)t * 0.35);
                Vec3 root = e.getPosition(b.partial).add(0.0, (double)e.getBbHeight() * 0.72, 0.0).add(way.scale(-0.35));
                a *= unit((float)(root.distanceTo(b.eye) - 2.2) / 2.6F);

                for (int i = -1; i <= 1; i += 2) {
                    Vec3 x = side.scale((double)((float)i * size) * (0.55 + 0.45 * (double)in))
                        .add(way.scale((double)(-size) * 0.42 * (1.15 - (double)in)));
                    Vec3 v = new Vec3(0.0, (double)size * (0.8 + (double)beat), 0.0).add(way.scale(-0.2));
                    Vec3 m = root.add(x).add(0.0, (double)size * 0.42, 0.0);
                    b.plane(PLUME, m, x, v, 460046, a * 0.95F);
                    b.plane(VEIL, m.add(way.scale(0.03)), x.scale(1.03), v.scale(1.03), c, a * 0.2F);
                }
            }
        );
    }

    static void soldier(int kind, Vec3 at, Vec3 to, String move, int life, double slide) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            Shade e = new Shade((EntityType<? extends Shade>)Shade.TYPE.get(), mc.level);
            Vec3 d = to.subtract(at).multiply(1.0, 0.0, 1.0);
            Vec3 way = d.lengthSqr() < 0.01 ? new Vec3(0.0, 0.0, 1.0) : d.normalize();
            float yaw = (float)Math.toDegrees(Math.atan2(-way.x, way.z));
            e.getEntityData().set(Shade.ROLE, kind);
            e.moveTo(at.x, at.y, at.z, yaw, 0.0F);
            e.yBodyRot = e.yBodyRotO = e.yHeadRot = e.yHeadRotO = yaw;
            e.setOnGround(true);
            e.play(move);
            e.started = e.tickCount;
            int c = Sung.color(kind);
            pillar(at, 0.9F, 2.6F, 9, kind);
            smoke(at, kind, 12, 0.6, 0.12, 0.5F);
            CineFX.add(life, (b, t) -> {
                PoseStack s = new PoseStack();
                s.last().pose().set(b.m);
                s.last().normal().set(new Matrix3f(b.m));
                Vec3 p = e.getPosition(b.partial);
                if (!(p.distanceTo(b.eye) < 1.7)) {
                    s.translate(p.x - b.eye.x, p.y - b.eye.y, p.z - b.eye.z);
                    BufferSource out = mc.renderBuffers().bufferSource();

                    try {
                        mc.getEntityRenderDispatcher().getRenderer(e).render(e, yaw, b.partial, s, out, 15728880);
                    } catch (RuntimeException var9x) {
                        return;
                    }

                    out.endBatch();
                }
            }, () -> {
                e.xo = e.xOld = e.getX();
                e.yo = e.yOld = e.getY();
                e.zo = e.zOld = e.getZ();
                e.tickCount++;
                int t = e.tickCount;
                if (slide > 0.0 && t < 9) {
                    e.setPos(e.getX() + way.x * slide / 8.0, e.getY(), e.getZ() + way.z * slide / 8.0);
                }

                if (t == life - 2) {
                    smoke(y(e.position(), 0.3), kind, 16, 0.6, 0.1, 0.6F);
                    pillar(e.position(), 0.8F, 2.2F, 8, kind);
                }
            });
        }
    }

    static void blow(Vec3 at, Vec3 dir, int power, int f) {
        if (Mori.is(f)) {
            MoriFX.blow(at, dir, power, f);
        } else if (Garou.is(f)) {
            GarouFX.blow(at, dir, power, f);
        } else if (power != 4) {
            Vec3 way = dir.multiply(1.0, 0.0, 1.0).lengthSqr() < 0.01 ? new Vec3(0.0, 0.0, 1.0) : dir.multiply(1.0, 0.0, 1.0).normalize();
            Vec3 side = new Vec3(way.z, 0.0, -way.x);
            float k = (power >= 3 ? 1.2F : (power == 2 ? 0.85F : 0.62F)) * (f != 81 && f != 86 ? 1.0F : 1.3F);
            int c = Sung.color(f);
            double tilt = (CineFX.R.nextDouble() - 0.5) * 1.6;
            boolean two = Sung.dual(f) || f == 84;
            if (f != 86 && (f != 81 || power < 2)) {
                Hit.cut(at, y(side, tilt), 3.7F * k, 0.075F * k, c, f != 75 && f != 76 && f != 70, 0.0F);
                if (two || power >= 3) {
                    Hit.cut(at, y(side, -tilt - (Math.abs(tilt) < 0.3 ? 0.8 : 0.0)), 3.4F * k, 0.065F * k, c, f != 75 && f != 76, 0.7F);
                }

                if (power >= 2) {
                    CineFX.shock(at, way, 1.4F * k, 7, 16777215, c);
                }
            } else {
                Hit.star(at, way, 1.1F * k, 7, 11, c);
                CineFX.shock(at, way, 2.6F * k, 9, 16777215, c);
            }

            switch (f) {
                case 70:
                case 71:
                case 73:
                    JinFX.chips(at, f, 5, 0.45F * k);
                    break;
                case 72:
                    Hit.drops(at, way, 1.1F * k, (int)(16.0F * k), 12587040, 5243916);
                    JinFX.petals(at, 72, (int)(8.0F * k), 0.8, Vec3.ZERO, 16);
                    break;
                case 74:
                case 77:
                case 78:
                case 79:
                case 80:
                case 81:
                case 82:
                case 83:
                case 84:
                case 85:
                case 86:
                case 87:
                default:
                    smoke(at.add(0.0, -0.3, 0.0), f, (int)(8.0F * k), 0.35, 0.06, 0.36F * k);
                    JinFX.petals(at, f, (int)(12.0F * k), 1.1 * (double)k, way.scale(0.7), 18);
                    break;
                case 75:
                    JinFX.petals(at, 61, (int)(20.0F * k), 1.5 * (double)k, way.scale(1.2), 16);
                    if (power >= 2) {
                        ice(at.add(0.0, -0.9, 0.0), 0.6F * k, 7, 1.1F * k, 9);
                    }
                    break;
                case 76:
                    for (int i = 0; i < (power >= 3 ? 5 : 2); i++) {
                        bolt(at, at.add(CineFX.ball().add(way.scale(0.6)).scale(1.6 * (double)k)), c, 0.3F * k, 5);
                    }
                    break;
                case 88:
                    for (int i = 0; i < CineFX.amount(12.0); i++) {
                        CineFX.flame(at, CineFX.ball().scale(0.14).add(0.0, 0.05, 0.0), 0.5F * k, 0.03F, 12, 16742944, 3802120, 0.9F);
                    }
            }

            if (power >= 3) {
                Hit.lines(at, way, k, 10, c);
                if (f == 78) {
                    pulse(at, 2.6F, 9, f);
                }

                if (f == 82) {
                    rift(at, y(side, tilt * 1.6), 1.8F, 11, f, 0.5F);
                }
            }
        }
    }

    private static Vec3 settle(Vec3 at) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null) {
            BlockHitResult hit = mc.level.clip(new ClipContext(y(at, 0.4), y(at, -7.0), Block.COLLIDER, Fluid.NONE, mc.player));
            return hit.getType() == Type.MISS ? at : hit.getLocation();
        } else {
            return at;
        }
    }

    static void end(Vec3 at, Vec3 dir, float power, int f, IchigoFX.Ink ink) {
        int c = Sung.color(f);
        int sd = seed();
        float big = Math.min(f == 70 ? 2.6F : 6.5F, power * (f == 70 ? 0.5F : 0.9F));
        Vec3 mid = y(at, 0.9);
        Vec3 way = dir.multiply(1.0, 0.0, 1.0).lengthSqr() < 0.01 ? new Vec3(0.0, 0.0, 1.0) : dir.multiply(1.0, 0.0, 1.0).normalize();
        CineFX.boom(at, Math.min(3.0F, power * 0.35F), ink, true, false);
        CineFX.shock(y(at, 0.15), UP, big * 1.3F, 13, 16777215, c);
        Hit.star(mid, way, big * 0.42F, 9, 13, c);
        if (f == 70) {
            JinFX.chips(mid, f, 26, 0.9F);
        } else {
            grave(b -> settle(at), big * 0.62F, 26, f);
            CineFX.add(17, (b, t) -> {
                float go = ease((t + 0.8F) / 2.4F);
                float a = unit((17.0F - t) / 9.0F);

                for (int ix = 0; ix < 26; ix++) {
                    float h = hash(sd + ix);
                    float g = hash(sd + ix * 5 + 1);
                    double anx = (double)ix * 2.39996 + (double)sd;
                    double up = -0.1 + 1.15 * (double)g;
                    Vec3 d = new Vec3(Math.cos(anx), up, Math.sin(anx)).normalize();
                    Vec3 p = mid.add(d.scale((double)big * (0.12 + 0.5 * (double)ease(t / 14.0F)) * (double)go));
                    Vec3 q = mid.add(d.scale((double)big * (0.55 + 0.6 * (double)h) * (double)go));
                    float w = big * 0.035F * (0.5F + h) * a;
                    float near = unit((float)q.distanceTo(b.eye) / 2.0F - 0.8F);
                    b.ribbon(CineFX.STREAK, p, q, w * 3.0F, w * 0.6F, c, a * 0.6F * near, 0.0F);
                    b.ribbon(IchigoFX.Paint.PEN, p, q, w * 1.4F, 0.0F, c, a * near, a * near);
                    b.ribbon(IchigoFX.Paint.PEN, p, q, w, 0.0F, 460046, a * near, a * near);
                }

                if (t < 5.0F) {
                    b.board(CineFX.FLARE, mid, big * 0.62F * (1.0F - t / 5.0F), 0.4F, 16184063, 1.0F - t / 5.0F);
                }
            });
            smoke(mid, f, 34, (double)big * 0.3, 0.2, 0.8F);
            JinFX.petals(mid, f == 75 ? 61 : f, 60, (double)big * 0.7, way.scale(2.0), 34);
            switch (f) {
                case 75:
                    ice(at, big * 0.5F, 17, big * 0.55F, 34);
                    break;
                case 76:
                    for (int i = 0; i < 7; i++) {
                        double an = (double)i * 0.9 + (double)sd;
                        bolt(
                            at.add(Math.cos(an) * (double)big * 0.7, 9.0, Math.sin(an) * (double)big * 0.7),
                            at.add(Math.cos(an) * (double)big * 0.5, 0.0, Math.sin(an) * (double)big * 0.5),
                            c,
                            0.42F,
                            8
                        );
                    }
                    break;
                case 77:
                case 79:
                case 80:
                case 81:
                default:
                    pillar(at, big * 0.24F, big * 1.5F, 18, f);
                    break;
                case 78:
                    pulse(mid, big * 1.2F, 14, f);
                    pulse(mid, big * 0.7F, 10, f);
                    break;
                case 82:
                    rift(mid, UP, big * 0.7F, 18, f, 0.8F);
            }
        }
    }

    private static void score(int f, String... x) {
        for (String q : x) {
            CLOCK.put(f + q.substring(0, q.indexOf(58)), q.substring(q.indexOf(58) + 1));
        }
    }

    static void at(Strike.S s, String m, int t) {
        if (Mori.is(s.f)) {
            MoriFX.at(s, m, t);
        } else if (Garou.is(s.f)) {
            GarouFX.at(s, m, t);
        } else if (Wang.is(s.f)) {
            WangFX.at(s, m, t);
        } else if (t >= 0 && !CineFX.capturing()) {
            int f = s.f;
            int c = Sung.color(f);
            presence(s.e, f, s.own);
            if (m.startsWith("dodge")) {
                if (t >= 1 && t <= 6) {
                    rush(s, t);
                }

                if (t == 1 && dark(f)) {
                    smoke(y(s.at, 0.4), f, 14, 0.5, 0.05, 0.5F);
                    JinFX.pool(b -> s.at, 1.1F, 9, f);
                }
            } else {
                String clock = CLOCK.get(f + m);

                float k = switch (m) {
                    case "ultimate" -> 1.5F;
                    case "smash" -> 1.35F;
                    case "signature", "cross" -> 1.3F;
                    case "burst" -> 1.35F;
                    case "wave" -> 1.3F;
                    case "flurry" -> 1.0F;
                    default -> 1.08F;
                };
                if (clock != null) {
                    for (String x : clock.split(",")) {
                        int hit = Integer.parseInt(x.substring(0, x.length() - 1));
                        char q = x.charAt(x.length() - 1);
                        if (t == hit - 1) {
                            swing(s, q, k, 0.0F, 0.0, null);
                            if (f == 76) {
                                crackle(s, 1);
                            }

                            if (f == 82 && !s.own && !m.equals("burst")) {
                                swing(s, q, k * 1.18F, 1.6F, 0.12, null);
                            }
                        }

                        if (t == hit && (q == 'O' || q == 'o' || q == 'D')) {
                            ground(s, 1.7, m.equals("ultimate") ? 6.5F : (m.equals("smash") ? 4.8F : 2.4F));
                        }
                    }
                }

                switch (m) {
                    case "dash":
                    case "lunge":
                        if (t >= 1 && t <= 6) {
                            rush(s, t);
                        }

                        if (t == 1 && dark(f)) {
                            JinFX.pool(b -> s.at, 1.2F, 9, f);
                        }
                        break;
                    case "guard":
                    case "parry":
                        if (t == 1) {
                            guard(s, m.equals("parry"));
                        }
                        break;
                    case "wave":
                        wave(s, t);
                        break;
                    case "burst":
                        burst(s, t);
                        break;
                    case "grip":
                        grip(s, t);
                        break;
                    case "smash":
                        if (t == 7) {
                            CineFX.shock(s.p(0.0, 0.08, 0.0), UP, 2.6F, 8, 16777215, c);
                        }

                        if (t == 8 || t == 11) {
                            ghost(s, 0.5F);
                        }
                        break;
                    case "flurry":
                        if (t % 3 == 0 && t < 20) {
                            ghost(s, 0.36F);
                        }

                        if ((f == 77 || f == 79 || f == 82 || f == 72) && (t == 8 || t == 14)) {
                            echoes(s, 2, 2.4, "RL", 0.85F, false);
                        }
                        break;
                    case "signature":
                        if (f >= 74) {
                            arise(s, t);
                        } else {
                            stealth(s, t);
                        }
                        break;
                    case "ultimate":
                        ultimate(s, t);
                        break;
                    case "shift":
                        shift(s, t);
                        break;
                    case "execution":
                        int[] beats = Sung.BEATS[Sung.idx(f)];

                        for (int i = 0; i < beats.length; i++) {
                            if (t == beats[i] - 1) {
                                boolean last = i == beats.length - 1;
                                ghost(s, 0.5F);
                                swing(s, (char)(last ? (Sung.dual(f) ? 'D' : 'O') : (i % 2 == 0 ? 'R' : 'L')), last ? 1.6F : 1.1F, 0.0F, 0.0, null);
                                if (last) {
                                    ground(s, 2.0, 6.0F);
                                }
                            }
                        }
                }
            }
        }
    }

    private static void ground(Strike.S s, double fwd, float size) {
        Vec3 p = CineFX.under(s.p(fwd, 0.3, 0.0)).add(0.0, 0.05, 0.0);
        int f = s.f;
        int c = Sung.color(f);
        CineFX.shock(p, UP, size, 10, 16777215, c);
        if (!(size < 3.0F)) {
            switch (f) {
                case 75:
                    ice(p, size * 0.4F, 13, size * 0.34F, 16);
                    JinFX.petals(p, 61, 24, 2.0, Vec3.ZERO, 22);
                    break;
                case 76:
                    bolt(p.add(r(), 11.0, r()), p, c, 1.1F, 9);
                    break;
                case 77:
                case 78:
                case 79:
                case 80:
                default:
                    if (dark(f)) {
                        smoke(p, f, 22, (double)size * 0.35, 0.12, 0.6F);
                        JinFX.thorns(p, size * 0.34F, 11, size * 0.26F, 11, f, Vec3.ZERO);
                    }
                    break;
                case 81:
                    JinFX.thorns(p, size * 0.5F, 15, size * 0.3F, 14, f, Vec3.ZERO);
                    CineFX.cone(p, UP, size * 0.6F, s.ink);
                    break;
                case 82:
                    rift(p.add(0.0, 0.9, 0.0), s.side.add(0.0, 0.7, 0.0), size * 0.45F, 13, f, 0.0F);
            }
        }
    }

    private static void guard(Strike.S s, boolean parry) {
        int f = s.f;
        int c = Sung.color(f);
        Vec3 p = s.p(1.0, (double)s.e.getBbHeight() * 0.65, 0.0);
        if (f == 71 && !s.own) {
            window(p, s.way.scale(-1.0), 0.75F, 0.5F, parry ? 11 : 7, f, parry);
        } else {
            CineFX.add(parry ? 9 : 6, (b, t) -> {
                float a = (1.0F - t / (float)(parry ? 9 : 6)) * (s.own ? 0.35F : 0.9F);
                b.disc(f >= 74 ? GATE : HUD, p, s.way, 0.62F + 0.05F * t, t * 0.12F, c, a);
            });
        }

        if (parry) {
            Hit.star(p, s.way, 0.62F, 6, 9, c);
            CineFX.shock(p, s.way, 1.9F, 7, 16777215, c);
            JinFX.chips(p, f, 18, 0.65F);
        }
    }

    private static void wave(Strike.S s, int t) {
        int f = s.f;
        if (t == 3 && f == 76) {
            Vec3 p = s.p(0.0, 3.2, 0.3);
            bolt(p.add(0.0, 9.0, 0.0), p, Sung.color(f), 0.8F, 7);
        }

        if (t == 6 && f == 76) {
            crackle(s, 3);
        }

        if (t == 7 && f == 79) {
            echoes(s, 0, 1.0, "R", 1.0F, false);
        }

        if (t == 8) {
            Vec3 from = s.eye().add(s.look.scale(0.6));
            Vec3 to = s.end(17.0);
            switch (f) {
                case 75:
                case 77:
                    for (int i = -1; i <= 1; i += 2) {
                        toss(from.add(s.side.scale(0.35 * (double)i)), to, f, 0.85F, 10, 0.0F);
                    }

                    if (f == 75) {
                        glacier(s.p(1.0, 0.02, 0.0), s.way, 9.0F, 16);
                    } else {
                        for (int i = -2; i <= 2; i++) {
                            toss(s.p(-0.4, 2.2, (double)i * 0.7), to.add(s.side.scale((double)i * 0.5)), f, 0.7F, 11, 1.2F);
                        }
                    }
                    break;
                case 76:
                    crescent(s, 18.0, 2.7F, 1.35, 9);

                    for (int i = 0; i < 4; i++) {
                        Vec3 p = CineFX.under(s.p(3.0 + (double)i * 3.6, 1.0, r() * 1.2));
                        bolt(p.add(r() * 2.0, 7.0, r() * 2.0), p, Sung.color(f), 0.7F, 6 + i);
                    }
                    break;
                case 78:
                case 80:
                default:
                    toss(from.add(s.side.scale(0.3)), to, f, f == 70 ? 0.55F : 0.8F, 10, 0.0F);
                    if (f == 72) {
                        for (int i = -1; i <= 1; i += 2) {
                            toss(from.add(s.side.scale(0.3 * (double)i)), to.add(s.side.scale((double)i * 1.1)), f, 0.6F, 10, 0.6F);
                        }
                    }

                    if (f >= 74) {
                        crescent(s, 13.0, 1.4F, 0.6, 8);
                    }
                    break;
                case 79:
                    for (int i = -3; i <= 3; i++) {
                        toss(
                            s.p(-0.8 - (double)Math.abs(i) * 0.25, 2.1 - (double)Math.abs(i) * 0.16, (double)i * 0.65),
                            to.add(s.side.scale((double)i * 0.35)),
                            f,
                            0.85F,
                            11,
                            (float)Math.abs(i) * 0.5F
                        );
                    }

                    crescent(s, 14.0, 1.7F, 0.1, 9);
                    break;
                case 81:
                    giant(s.p(-1.6, 0.0, 0.6), CineFX.under(s.p(7.0, 1.0, 0.0)), 2.9F, 16, f, 5);
                    crescent(s, 13.0, 3.4F, 0.1, 10);
                    break;
                case 82:
                    for (int i = -1; i <= 1; i++) {
                        toss(s.p(0.4, 1.4, (double)i * 0.5), to.add(s.side.scale((double)i * 0.4)), f, 0.8F, 10, 0.0F);
                    }

                    rift(s.p(1.5, 1.3, 0.0), UP.add(s.side.scale(0.4)), 1.2F, 9, f, 0.0F);
            }

            CineFX.shock(s.p(1.2, (double)s.e.getBbHeight() * 0.64, 0.0), s.way, 1.5F, 7, 16777215, Sung.color(f));
        }
    }

    private static void burst(Strike.S s, int t) {
        int f = s.f;
        int c = Sung.color(f);
        Function<CineFX.Brush, Vec3> me = b -> s.e.getPosition(b.partial);
        boolean beat = t == 6 || t == 12 || t == 18;
        if (beat) {
            CineFX.shock(y(s.at, 0.1), UP, t == 18 ? 6.0F : 3.6F, 9, 16777215, c);
        }

        switch (f) {
            case 70:
                break;
            case 71:
            case 72:
            case 73:
            case 74:
            case 77:
            case 80:
            default:
                if (t == 2) {
                    JinFX.storm(me, 18, f >= 77 ? 5.0 : 4.0, 2.0F, 4, false, f);
                }

                if (f == 77 && beat) {
                    for (int i = 0; i < 8; i++) {
                        double an = (double)i * Math.PI / 4.0 + (double)t;
                        Vec3 d = new Vec3(Math.cos(an), 0.0, Math.sin(an));
                        toss(y(s.at, 1.1).add(d), y(s.at, 0.4).add(d.scale(6.0)), f, 0.8F, 8, 0.0F);
                    }
                }

                if (f == 74 && t == 2) {
                    grave(me, 4.0F, 20, f);
                }

                if (f == 82 && beat) {
                    rift(y(s.at, 1.2).add(s.way.yRot((float)t).scale(2.4)), UP.add(s.side.scale(0.5)), 1.5F, 10, f, 0.0F);
                }
                break;
            case 75:
                if (beat) {
                    float r = t == 6 ? 2.0F : (t == 12 ? 3.4F : 5.0F);
                    ice(s.at, r, 9 + t, 0.9F + (float)t * 0.09F, 24 - t / 2);
                    JinFX.petals(y(s.at, 0.8), 61, 26, (double)r, Vec3.ZERO, 24);
                }

                if (t == 2) {
                    JinFX.storm(me, 20, 4.6, 2.2F, 4, false, 61);
                }
                break;
            case 76:
                if (t == 2) {
                    JinFX.storm(me, 18, 4.6, 2.4F, 4, false, f);
                }

                if (t >= 4 && t < 20 && t % 2 == 0) {
                    double an = (double)t * 1.3;
                    Vec3 p = CineFX.under(s.at.add(Math.cos(an) * 3.4, 1.0, Math.sin(an) * 3.4));
                    bolt(p.add(0.0, 8.0, 0.0), p, c, 0.7F, 5);
                }
                break;
            case 78:
                if (beat) {
                    pulse(y(s.at, 1.1), t == 18 ? 7.0F : 4.4F, 10, f);
                    smoke(y(s.at, 0.4), f, 20, 1.2, 0.1, 0.6F);
                    JinFX.thorns(s.at, (float)t * 0.24F, 13, 1.2F, 9, f, Vec3.ZERO);
                    if (!s.own) {
                        CineFX.flash(y(s.at, 1.1), 1.2F, s.ink, 5);
                    }
                }
                break;
            case 79:
                if (t == 2) {
                    grave(me, 5.4F, 22, f);
                    JinFX.storm(me, 20, 5.4, 3.0F, 5, false, f);
                }

                if (t == 6 && !s.own) {
                    wings(s.e, s.way, f, 2.1F, 16);
                }

                if (t == 17) {
                    JinFX.thorns(s.at, 5.0F, 21, 2.4F, 14, f, Vec3.ZERO);
                    smoke(s.at, f, 30, 3.0, 0.12, 0.7F);
                }
                break;
            case 81:
                if (beat) {
                    Vec3 p = t == 18 ? s.at : s.p(0.6, 0.0, t == 6 ? -0.7 : 0.7);
                    JinFX.thorns(p, t == 18 ? 6.0F : 3.0F, 17, t == 18 ? 2.6F : 1.4F, 15, f, Vec3.ZERO);
                    CineFX.boom(p, t == 18 ? 3.0F : 1.8F, s.ink, true, false);
                }
        }
    }

    private static void grip(Strike.S s, int t) {
        int f = s.f;
        int c = Sung.color(f);
        Entity v = s.e.level().getEntity(s.aim);
        if (f >= 74) {
            if (t == 3) {
                Vec3 p = s.p(0.95, (double)s.e.getBbHeight() * 0.72, -0.35);
                CineFX.add(8, (b, k) -> {
                    float a = unit((8.0F - k) / 4.0F) * (s.own ? 0.4F : 1.0F);
                    b.disc(GATE, p, s.way, 0.34F + 0.06F * k, k * 0.2F, c, a);
                    b.disc(CineFX.RING, p, s.way, 0.2F + 0.16F * k, 0.0F, 16184063, a * 0.7F);
                });
                if (v != null) {
                    float tall = v.getBbHeight();
                    authority(b -> y(b == null ? v.position() : v.getPosition(b.partial), (double)tall * 0.55), s.way, Math.max(0.95F, tall * 0.55F), 11, f);
                }
            }

            if (t == 6 && v != null) {
                CineFX.shock(y(v.position(), 1.0), s.way, 2.0F, 7, 16777215, c);
                JinFX.chips(y(v.position(), 0.2), f, 12, 0.5F);
            }
        } else {
            if (t == 3 && v != null) {
                float tall = v.getBbHeight();
                CineFX.add(9, (b, k) -> {
                    Vec3 a = y(s.e.getPosition(b.partial), 1.25).add(s.way.scale(0.55)).add(s.side.scale(-0.3));
                    Vec3 z = y(v.getPosition(b.partial), (double)tall * 0.6);
                    float out = ease((k + 0.6F) / 1.8F);
                    float al = unit((9.0F - k) / 3.0F);
                    z = a.lerp(z, (double)out);
                    int n = Math.max(4, (int)(a.distanceTo(z) * 5.0));
                    Vec3 d = z.subtract(a).normalize();
                    Vec3 x = new Vec3(-d.z, 0.0, d.x);

                    for (int i = 0; i < n; i++) {
                        Vec3 p = y(a.lerp(z, ((double)i + 0.1) / (double)n), Math.sin((double)i * 0.8 - (double)k) * 0.06);
                        Vec3 q = y(a.lerp(z, ((double)i + 0.95) / (double)n), Math.sin((double)i * 0.8 + 0.6 - (double)k) * 0.06);
                        Vec3 o = i % 2 == 0 ? x.scale(0.035) : UP.scale(0.035);
                        b.ribbon(IchigoFX.Paint.PEN, p.add(o), q.add(o), 0.013F, 0.013F, i % 2 == 0 ? 13095648 : c, al, al);
                        b.ribbon(IchigoFX.Paint.PEN, p.subtract(o), q.subtract(o), 0.013F, 0.013F, i % 2 == 0 ? 13095648 : c, al, al);
                    }

                    Hit.stroke(b, z.subtract(d.scale(0.1)), z.add(d.scale(0.35)), 0.3, 0.09F, 16184063, al);
                });
            }
        }
    }

    private static void stealth(Strike.S s, int t) {
        int f = s.f;
        int c = Sung.color(f);
        if (t == 2) {
            smoke(y(s.at, 0.5), f, f == 70 ? 8 : 20, 0.5, 0.04, 0.5F);
            if (f == 71 && !s.own) {
                window(s.p(1.1, 1.5, -0.8), s.way.scale(-1.0), 0.7F, 0.42F, 12, f, false);
            }
        }

        if (t == 4) {
            CineFX.vanish(y(s.at, 1.0), 1.0F, s.ink);
            ghost(s, 0.6F);
        }

        if (t >= 5 && t <= 9) {
            rush(s, t);
        }

        LivingEntity v = s.prey(8.0);
        if (v != null) {
            Vec3 heart = y(v.position(), (double)v.getBbHeight() * 0.7);
            if (t == 6 && f == 72) {
                CineFX.add(9, (b, k) -> {
                    Vec3 p = y(v.getPosition(b.partial), (double)v.getBbHeight() * 0.7);
                    float a = unit(k / 2.0F) * unit((9.0F - k) / 2.0F);
                    b.board(CineFX.FLARE, p, 0.5F, k * 0.2F, 16719920, a);
                    b.board(HUD, p, 1.5F - 0.12F * k, -k * 0.15F, 16719920, a);
                });
            }

            if (t == 9 && f == 73) {
                echoes(s, 3, 2.2, "RLS", 0.95F, true);
            }

            if (t == 11) {
                Hit.cut(heart, s.way.add(0.0, 0.12, 0.0), 5.6F, 0.1F, c, true, 0.0F);
                JinFX.horizon(heart, s.way.add(s.side.scale(0.25)), 3.2F, 12, f, 1.0F);
                if (f == 72) {
                    Hit.drops(heart, s.way, 1.8F, 34, 12587040, 5243916);
                    JinFX.petals(heart, f, 20, 1.2, Vec3.ZERO, 24);
                }

                CineFX.shock(heart, s.way, 2.6F, 8, 16777215, c);
            }
        }
    }

    private static void arise(Strike.S s, int t) {
        int f = s.f;
        int c = Sung.color(f);
        float big = f == 81 ? 5.2F : (f == 79 ? 5.0F : 4.0F);
        if (t == 1) {
            grave(b -> s.e.getPosition(b.partial), big, 34, f);
            JinFX.storm(b -> s.e.getPosition(b.partial), 11, (double)big, 1.4F, 4, true, f != 75 && f != 76 ? f : 79);
        }

        if (t == 5) {
            hands(s.at, big * 0.9F, 13, 0.95F, 19, f);
        }

        if (t >= 4 && t <= 20 && t % 2 == 0) {
            smoke(s.at, f, 12, (double)big * 0.7, 0.13, 0.55F);
        }

        if (t == 10) {
            for (int i = 0; i < 7; i++) {
                double an = (double)i * Math.PI * 2.0 / 7.0 + 0.4;
                pillar(s.at.add(Math.cos(an) * (double)big * 0.78, 0.0, Math.sin(an) * (double)big * 0.78), 0.62F, 3.4F + (float)(i % 3) * 0.9F, 17, f);
            }

            CineFX.shock(y(s.at, 0.1), UP, big * 1.7F, 13, 16777215, c);
            CineFX.shock(y(s.at, 1.4), UP, big * 0.9F, 10, c, c);
            JinFX.petals(y(s.at, 0.3), f, 50, (double)big, Vec3.ZERO, 32);
            if (!s.own) {
                Vec3 p = s.p(0.6, 2.1, -0.35);
                CineFX.flash(p, 0.9F, s.ink, 7);
                if (f >= 78) {
                    wings(s.e, s.way, f, f == 81 ? 3.2F : 2.2F, 18);
                }
            }

            if (s.e == Minecraft.getInstance().player) {
                CineFX.darken(0.42F, 18, f);
            }
        }
    }

    private static void ultimate(Strike.S s, int t) {
        int f = s.f;
        int c = Sung.color(f);
        Function<CineFX.Brush, Vec3> me = b -> s.e.getPosition(b.partial);
        LivingEntity v = s.prey(14.0);
        Vec3 there = v == null ? s.p(4.0, 0.0, 0.0) : v.position();
        boolean mine = s.e == Minecraft.getInstance().player;
        if (f < 74) {
            if (t == 1) {
                JinFX.storm(me, 10, 3.6, 1.8F, 4, true, f);
            }

            if (t >= 9 && t <= 28 && t % 5 == 1) {
                ghost(s, 0.55F);
            }

            switch (f) {
                case 70:
                    if (t == 9) {
                        JinFX.chips(s.p(0.4, 1.2, 0.0), f, 22, 0.7F);
                        Hit.lines(s.p(0.4, 1.3, 0.0), s.way, 1.1F, 14, c);
                    }

                    if (t == 28) {
                        JinFX.horizon(y(there, 1.0), s.side, 4.0F, 14, f, 0.0F);
                        ground(s, 1.8, 5.0F);
                    }
                    break;
                case 71:
                    if (t == 3 && !s.own) {
                        window(s.p(1.6, 1.55, 0.0), s.way.scale(-1.0), 1.25F, 0.8F, 14, f, false);
                    }

                    if (t == 9) {
                        for (int i = 0; i < 6; i++) {
                            double an = (double)i * Math.PI / 3.0;
                            window(
                                there.add(Math.cos(an) * 3.2, 1.6, Math.sin(an) * 3.2),
                                new Vec3(-Math.cos(an), 0.0, -Math.sin(an)),
                                1.0F,
                                1.5F,
                                26,
                                f,
                                i % 2 == 1
                            );
                        }
                    }

                    if (t == 13 || t == 18 || t == 23) {
                        echoes(s, 2, 2.5, "RL", 0.95F, false);
                    }

                    if (t == 28) {
                        crescent(s, 6.0, 2.2F, 1.4, 8);
                        JinFX.petals(y(there, 1.0), f, 34, 2.6, Vec3.ZERO, 24);
                    }
                    break;
                case 72:
                    if (t == 8) {
                        JinFX.pool(b -> there, 4.4F, 26, f);
                    }

                    if (t == 13 || t == 18 || t == 23) {
                        echoes(s, 3, 2.6, "RLS", 1.0F, true);
                    }

                    if (t == 28) {
                        for (int i = 0; i < 6; i++) {
                            JinFX.horizon(
                                y(there, 0.7 + 0.22 * (double)i),
                                y(s.side.scale(i % 2 == 0 ? 1.0 : -1.0), ((double)i - 2.5) * 0.5),
                                3.4F,
                                13,
                                f,
                                (float)i * 0.4F
                            );
                        }

                        Hit.drops(y(there, 1.0), UP, 2.0F, 50, 12587040, 5243916);
                    }
                    break;
                default:
                    if (t == 8) {
                        JinFX.sigil(y(there, 0.07), UP, f, 28, 4.2F, false);
                        CineFX.shock(y(there, 0.1), UP, 6.0F, 12, 16777215, c);
                    }

                    if (t == 13 || t == 23) {
                        CineFX.cone(y(there, 0.4), UP, 2.6F, s.ink);
                    }

                    if (t == 18) {
                        echoes(s, 4, 2.7, "SK", 1.0F, true);
                    }

                    if (t == 28) {
                        JinFX.star(there, 12, c);
                        JinFX.petals(y(there, 1.0), f, 40, 3.4, Vec3.ZERO, 28);
                    }
            }
        } else {
            if (t == 1) {
                JinFX.storm(me, 13, 6.0, 2.6F, 5, true, f == 75 ? 61 : f);
                grave(me, f == 81 ? 8.0F : 6.0F, 38, f);
            }

            if (t == 12) {
                if (mine) {
                    CineFX.darken(0.55F, 24, f);
                }

                CineFX.shock(y(s.at, 0.1), UP, 10.0F, 14, 16777215, c);
                if (!s.own) {
                    CineFX.flash(y(s.at, 1.4), 1.6F, s.ink, 8);
                }
            }

            if (t >= 10 && t <= 32 && t % 2 == 0 && f != 75 && f != 76) {
                smoke(s.at, f, 10, 4.4, 0.14, 0.6F);
            }

            switch (f) {
                case 74:
                    if (t == 13) {
                        hands(there, 3.4F, 17, 1.7F, 18, f);
                    }

                    if (t == 14) {
                        for (int i = 0; i < 8; i++) {
                            double an = (double)i * Math.PI / 4.0;
                            pillar(there.add(Math.cos(an) * 3.6, 0.0, Math.sin(an) * 3.6), 0.6F, 3.8F, 20, f);
                        }
                    }

                    if (t == 27) {
                        JinFX.thorns(there, 4.4F, 21, 2.8F, 13, f, Vec3.ZERO);
                    }
                    break;
                case 75:
                    if (t == 13) {
                        JinFX.storm(b -> there, 24, 6.0, 4.4F, 6, false, 61);
                        JinFX.petals(y(there, 1.5), 61, 80, 6.0, s.side.scale(3.0), 34);
                    }

                    if (t == 16) {
                        ice(there, 4.0F, 17, 1.6F, 20);
                    }

                    if (t == 22) {
                        for (int i = -1; i <= 1; i++) {
                            glacier(s.p(0.8, 0.02, 0.0), s.way.yRot((float)i * 0.4F), 8.0F, 24);
                        }
                    }

                    if (t == 28) {
                        ice(there, 1.7F, 13, 4.4F, 18);
                        JinFX.petals(y(there, 1.4), 61, 70, 4.0, Vec3.ZERO, 30);
                    }
                    break;
                case 76:
                    if (t == 12) {
                        Vec3 p = s.p(0.1, 3.4, 0.3);
                        bolt(p.add(0.0, 15.0, 0.0), p, c, 1.9F, 14);
                    }

                    if (t > 12 && t < 34 && t % 2 == 1) {
                        double an = (double)t * 2.1;
                        Vec3 p = CineFX.under(there.add(Math.cos(an) * (1.2 + (double)(t % 5)), 1.5, Math.sin(an) * (1.2 + (double)(t % 5))));
                        bolt(p.add(r() * 3.0, 13.0, r() * 3.0), p, c, 1.1F, 6);
                        CineFX.shock(p.add(0.0, 0.05, 0.0), UP, 1.8F, 7, 16777215, c);
                        crackle(s, 1);
                    }

                    if (t == 22) {
                        crescent(s, 18.0, 3.0F, 0.2, 10);
                    }

                    if (t == 28) {
                        for (int i = 0; i < 4; i++) {
                            bolt(there.add(r() * 1.4, 18.0, r() * 1.4), there, c, 2.3F, 13);
                        }

                        crescent(s, 20.0, 3.4F, 1.45, 11);
                    }
                    break;
                case 77:
                    if (t == 11) {
                        rain(there, 5.0F, 46, f, 7, 34);
                    }

                    if (t == 17 || t == 21) {
                        echoes(s, 4, 3.0, "XY", 1.0F, true);
                    }

                    if (t == 28) {
                        for (int i = 0; i < 6; i++) {
                            Hit.cut(
                                y(there, 1.1), y(s.side.scale(i % 2 == 0 ? 1.0 : -1.0), ((double)i - 2.5) * 0.45), 6.4F, 0.11F, c, true, (float)i * 0.45F
                            );
                        }
                    }
                    break;
                case 78:
                    if (t == 12 || t == 17 || t == 21 || t == 27) {
                        pulse(y(s.at, 1.2), 5.0F + (float)(t - 12) * 0.32F, 11, f);
                        smoke(y(s.at, 0.6), f, 26, 2.0, 0.12, 0.7F);
                        if (t > 12) {
                            JinFX.thorns(s.at, (float)(t - 8) * 0.38F, 19, 2.2F, 10, f, Vec3.ZERO);
                        }
                    }

                    if (t == 28) {
                        CineFX.boom(there, 3.0F, s.ink, true, false);
                    }
                    break;
                case 79:
                    if (t == 12 && !s.own) {
                        wings(s.e, s.way, f, 3.0F, 24);
                    }

                    if (t == 13) {
                        grave(b -> there, 6.4F, 28, f);
                        hands(there, 4.6F, 21, 1.9F, 20, f);
                    }

                    if (t == 15) {
                        soldier(83, there.add(s.side.scale(2.7)), there, "slash3", 24, 0.8);
                        soldier(84, there.add(s.side.scale(-2.7)).add(s.way.scale(0.6)), there, "slash3", 24, 0.6);
                    }

                    if (t == 21) {
                        for (int i = 0; i < 9; i++) {
                            toss(y(s.at, (double)(4 + i % 3)).add(s.side.scale((double)(i - 4) * 0.9)), y(there, 0.8), f, 1.1F, 12, (float)i * 0.35F);
                        }
                    }

                    if (t == 27) {
                        echoes(s, 6, 3.2, "LRS", 1.2F, true);
                        JinFX.thorns(there, 5.6F, 25, 3.4F, 16, f, Vec3.ZERO);
                    }
                    break;
                case 80:
                default:
                    if (t == 12) {
                        rift(y(there, 1.8), UP.add(s.side.scale(0.35)), 4.4F, 28, f, 0.0F);
                    }

                    if (t == 15 || t == 19 || t == 23) {
                        for (int i = 0; i < 3; i++) {
                            double an = (double)i * 2.1 + (double)t;
                            rift(y(there, 1.3).add(Math.cos(an) * 2.6, r(), Math.sin(an) * 2.6), y(CineFX.ball(), 0.6), 1.7F, 12, f, (float)i * 0.6F);
                        }
                    }

                    if (t == 17 || t == 24) {
                        echoes(s, 5, 3.0, "YWL", 1.05F, true);
                    }

                    if (t == 28) {
                        JinFX.horizon(y(there, 1.1), s.side, 9.0F, 18, f, 0.0F);
                        JinFX.petals(y(there, 1.0), f, 60, 5.0, Vec3.ZERO, 32);
                    }
                    break;
                case 81:
                    if (t == 15) {
                        giant(s.p(-2.5, 0.0, 1.8), there, 4.6F, 17, f, 8);
                    }

                    if (t == 20) {
                        giant(s.p(-2.5, 0.0, -1.8), there, 5.4F, 19, f, 8);
                    }

                    if (t == 23 || t == 28) {
                        CineFX.boom(there, t == 28 ? 5.0F : 3.4F, s.ink, true, t == 28);
                        JinFX.thorns(there, t == 28 ? 7.0F : 4.0F, 23, 3.0F, 16, f, Vec3.ZERO);
                    }
            }
        }
    }

    private static void shift(Strike.S s, int t) {
        int f = s.f;
        int c = Sung.color(f);
        Function<CineFX.Brush, Vec3> me = b -> s.e.getPosition(b.partial);
        if (t == 1) {
            JinFX.storm(me, 22, 3.0, 2.9F, 5, true, f == 75 ? 61 : f);
            if (f >= 74) {
                grave(me, 3.6F, 34, f);
            } else {
                JinFX.sigil(s.p(0.0, 0.065, 0.0), UP, f, 30, 2.2F, false);
            }
        }

        if (t == 6 && !s.own && f <= 74) {
            window(s.p(1.25, 1.4, 0.0), s.way.scale(-1.0), 1.05F, 0.66F, 17, f, f == 73);
        }

        if (f >= 74 && t < 24 && t % 2 == 0) {
            smoke(s.at, f, 9, 1.4, 0.14, 0.5F);
        }

        if (f == 74 && t == 8) {
            hands(s.at, 2.8F, 13, 1.2F, 22, f);
        }

        if (f == 75 && t % 6 == 0 && t < 20) {
            JinFX.petals(y(s.at, 1.0), 61, 22, 2.6, Vec3.ZERO, 22);
        }

        if (f == 76 && t > 4 && t < 26 && t % 4 == 0) {
            Vec3 p = CineFX.under(s.at.add(r() * 2.6, 1.0, r() * 2.6));
            bolt(p.add(0.0, 11.0, 0.0), p, c, 0.9F, 6);
        }

        if (f == 77 && t == 6) {
            rain(s.at, 3.0F, 22, f, 13, 30);
        }

        if (f == 78 && (t == 6 || t == 12 || t == 18)) {
            pulse(y(s.at, 1.1), 2.0F + (float)t * 0.12F, 10, f);
        }

        if (t == 21) {
            CineFX.shock(y(s.at, 0.1), UP, 6.0F, 13, 16777215, c);
            CineFX.shock(y(s.at, 1.2), UP, 3.2F, 9, c, c);
            JinFX.petals(y(s.at, 1.0), f == 75 ? 61 : f, 44, 3.4, Vec3.ZERO, 30);
            if (!s.own) {
                CineFX.flash(y(s.at, 1.2), 1.7F, s.ink, 8);
            }

            switch (f) {
                case 75:
                    ice(s.at, 2.6F, 15, 1.7F, 17);
                    break;
                case 76:
                    bolt(y(s.at, 14.0), y(s.at, 0.1), c, 2.2F, 12);
                    break;
                case 77:
                case 80:
                default:
                    if (f >= 74) {
                        for (int i = 0; i < 5; i++) {
                            double an = (double)i * 1.257;
                            pillar(s.at.add(Math.cos(an) * 1.9, 0.0, Math.sin(an) * 1.9), 0.5F, 3.0F, 15, f);
                        }
                    }
                    break;
                case 78:
                case 79:
                    if (!s.own) {
                        wings(s.e, s.way, f, f == 79 ? 2.7F : 1.9F, 18);
                    }
                    break;
                case 81:
                    CineFX.boom(s.at, 2.8F, s.ink, true, false);
                    JinFX.thorns(s.at, 4.0F, 19, 2.4F, 15, f, Vec3.ZERO);
                    break;
                case 82:
                    for (int i = 0; i < 5; i++) {
                        double an = (double)i * 1.257;
                        rift(
                            y(s.at, 1.4).add(Math.cos(an) * 2.0, 0.0, Math.sin(an) * 2.0),
                            UP.add(CineFX.ball().scale(0.4)),
                            1.5F,
                            14,
                            f,
                            (float)i * 0.4F
                        );
                    }
            }
        }
    }

    static void art(Cinema.Play p, Script.Ev e, Vec3 actor, Vec3 body, Vec3 at) {
        LivingEntity a = p.actor();
        LivingEntity v = p.victim();
        if (a != null && v != null) {
            int f = p.scene.form();
            int life = Math.max(1, e.arg());
            int c = Sung.color(f);
            float w = e.power();
            Minecraft mc = Minecraft.getInstance();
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
            s.own = a == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
            Function<CineFX.Brush, Vec3> me = b -> a.getPosition(b.partial);
            Function<CineFX.Brush, Vec3> him = b -> v.getPosition(b.partial);
            Vec3 feet = y(body, (double)(-v.getBbHeight()) * 0.5);
            Vec3 mark = e.at() == null ? body : at;
            String cue = e.cue().substring(5);
            if (cue.startsWith("cut_")) {
                swing(s, cue.charAt(4), w, 0.0F, 0.0, null);
            } else if (cue.startsWith("men_")) {
                String[] q = cue.split("_");
                soldier(Integer.parseInt(q[1]), at, feet, q[2], life, (double)w);
            } else {
                switch (cue) {
                    case "storm":
                        JinFX.storm(me, life, (double)w, w * 0.55F, 4, true, f == 75 ? 61 : f);
                        break;
                    case "gale":
                        JinFX.storm(e.at() == null ? him : b -> at, life, (double)w, w * 0.6F, 5, false, f == 75 ? 61 : f);
                        break;
                    case "petals":
                        JinFX.petals(mark, f == 75 ? 61 : f, (int)(24.0F * w), 1.6 * (double)w, s.way.scale(0.8), life);
                        break;
                    case "grave":
                        grave(e.at() == null ? me : b -> at, w, life, f);
                        break;
                    case "hands":
                        hands(e.at() == null ? feet : at, w, (int)(6.0F + w * 3.0F), 0.9F + w * 0.18F, life, f);
                        break;
                    case "smoke":
                        smoke(e.at() == null ? feet : at, f, (int)(16.0F * w), 0.6 * (double)w, 0.12, 0.6F);
                        break;
                    case "pillar":
                        pillar(e.at() == null ? feet : at, w * 0.3F, w, life, f);
                        break;
                    case "pillars":
                        for (int i = 0; i < 8; i++) {
                            double an = (double)i * Math.PI / 4.0 + 0.2;
                            pillar(at.add(Math.cos(an) * (double)w, 0.0, Math.sin(an) * (double)w), 0.6F, 3.6F, life, f);
                        }
                        break;
                    case "thorns":
                        if (f == 75) {
                            ice(e.at() == null ? feet : at, w, 13, w * 0.6F, life);
                        } else {
                            JinFX.thorns(e.at() == null ? feet : at, w, 15, w * 0.62F, life, f, Vec3.ZERO);
                        }
                        break;
                    case "ice":
                        glacier(s.p(0.8, 0.02, 0.0), s.way, w, life);
                        break;
                    case "coffin":
                        ice(feet, 1.1F, 11, 2.8F * w, life);
                        ice(feet, 0.55F, 7, 3.4F * w, life);
                        JinFX.petals(body, 61, 40, 2.2, Vec3.ZERO, life);
                        break;
                    case "authority":
                        authority(
                            b -> b == null
                                    ? v.position().add(0.0, (double)v.getBbHeight() * 0.55, 0.0)
                                    : v.getPosition(b.partial).add(0.0, (double)v.getBbHeight() * 0.55, 0.0),
                            s.way,
                            w,
                            life,
                            f
                        );
                        break;
                    case "window":
                        window(e.at() == null ? s.p(1.3, 1.6, 0.0) : at, s.way.scale(-1.0), w, w * 0.62F, life, f, false);
                        break;
                    case "dungeon":
                        for (int i = 0; i < 6; i++) {
                            double an = (double)i * Math.PI / 3.0;
                            window(
                                at.add(Math.cos(an) * (double)w, 1.7, Math.sin(an) * (double)w),
                                new Vec3(-Math.cos(an), 0.0, -Math.sin(an)),
                                1.1F,
                                1.6F,
                                life,
                                f,
                                i % 2 == 0
                            );
                        }
                        break;
                    case "bolt":
                        Vec3 g = e.at() == null ? feet : at;
                        bolt(g.add(r() * 2.0, 14.0, r() * 2.0), g, c, w, life);
                        break;
                    case "crackle":
                        CineFX.add(life, (b, t) -> {
                        }, () -> {
                            s.at = a.position();
                            if (a.tickCount % 2 == 0) {
                                crackle(s, 2);
                            }
                        });
                        break;
                    case "knives":
                        for (int i = 0; i < (int)w; i++) {
                            toss(
                                y(actor, 1.3)
                                    .add(s.side.scale((double)((float)i - (w - 1.0F) / 2.0F) * 0.5))
                                    .add(0.0, 0.12 * (double)(i % 2), 0.0),
                                body.add(CineFX.ball().scale(0.35)),
                                f,
                                0.8F,
                                life,
                                (float)i * 0.4F
                            );
                        }
                        break;
                    case "rain":
                        rain(e.at() == null ? feet : at, w, 40, f, life / 4, life);
                        break;
                    case "rift":
                        rift(mark, UP.add(s.side.scale(CineFX.r())), w, life, f, 0.0F);
                        break;
                    case "crack":
                        rift(mark, y(s.side, 0.3), w, life, f, 0.0F);
                        break;
                    case "pulse":
                        pulse(e.at() == null ? y(actor, 1.1) : at, w, life, f);
                        break;
                    case "giant":
                        giant(s.p(-2.2, 0.0, life % 2 == 0 ? 1.4 : -1.4), e.at() == null ? feet : at, w, life + 9, f, life);
                        break;
                    case "wings":
                        if (!s.own) {
                            wings(a, s.way, f, w, life);
                        }
                        break;
                    case "lines":
                        for (int i = 0; i < 6; i++) {
                            JinFX.horizon(
                                body.add(CineFX.ball().scale(0.5)),
                                y(s.side.scale(i % 2 == 0 ? 1.0 : -1.0), ((double)i - 2.5) * 0.5),
                                w,
                                life,
                                f,
                                (float)i * 0.5F
                            );
                        }
                        break;
                    case "line":
                        JinFX.horizon(mark, s.way.add(0.0, 0.05, 0.0), w, life, f, 0.0F);
                        break;
                    case "echo":
                        echoes(s, (int)w, 2.6, Sung.dual(f) ? "XYL" : "RLS", 1.0F, true);
                        break;
                    case "wave":
                        crescent(s, (double)w, 2.6F, 1.2, life);
                        break;
                    case "star":
                        JinFX.star(e.at() == null ? feet : at, life, c);
                        break;
                    case "kick":
                        kick(s, w);
                        break;
                    case "fist":
                        fist(s, w, life % 2 == 0);
                        break;
                    case "rush":
                        CineFX.add(life, (b, t) -> {
                        }, () -> {
                            s.at = a.position();
                            rush(s, a.tickCount);
                        });
                }
            }
        }
    }

    static {
        score(
            70,
            "slash1:4R",
            "slash2:4L",
            "slash3:7O",
            "slash4:5K",
            "slash5:9O",
            "counter:7T",
            "smash:13O",
            "lunge:6T",
            "dash:5T",
            "flurry:4R,7L,10O,13T,16R,19O",
            "cross:7R,13L",
            "burst:6R,12L,18O",
            "grip:11T",
            "signature:11T",
            "ultimate:14R,19L,24T,29O"
        );
        score(
            71,
            "slash1:4T",
            "slash2:4L",
            "slash3:7K",
            "slash4:5U",
            "slash5:4R,9S",
            "counter:3L,7T",
            "smash:13O",
            "lunge:6T",
            "dash:5T",
            "flurry:4T,7R,10L,13T,16U,19O",
            "cross:7R,13B",
            "burst:6S,12S,18S",
            "grip:11T",
            "signature:11T",
            "ultimate:14R,19T,24L,29O"
        );
        score(
            72,
            "slash1:4R",
            "slash2:4L",
            "slash3:7S",
            "slash4:5U",
            "slash5:4L,9O",
            "counter:3K,7O",
            "smash:13O",
            "lunge:6L",
            "dash:5L",
            "flurry:4R,7L,10U,13O,16L,19S",
            "cross:7R,13L",
            "burst:6S,12S,18S",
            "grip:11L",
            "signature:11L",
            "ultimate:14R,19L,24U,29O"
        );
        score(
            73,
            "slash1:4L",
            "slash2:4R",
            "slash3:7K",
            "slash4:5K",
            "slash5:4S,9O",
            "counter:3K,7S",
            "smash:13O",
            "lunge:6K",
            "dash:5L",
            "flurry:4R,7K,10L,13K,16T,19O",
            "cross:7S,13K",
            "burst:6S,12S,18S",
            "grip:11L",
            "signature:11S",
            "ultimate:14K,19S,24K,29O"
        );
        score(
            74,
            "slash1:4R",
            "slash2:4r",
            "slash3:7X",
            "slash4:5u",
            "slash5:4Y,9W",
            "counter:3l,7T",
            "smash:13D",
            "lunge:6Z",
            "dash:5T",
            "flurry:4R,7r,10L,13l,16X,19Y",
            "cross:7X,13Y",
            "burst:6W,12W,18W",
            "grip:11T",
            "ultimate:23X,28D"
        );
        score(
            75,
            "slash1:4R",
            "slash2:4r",
            "slash3:7Y",
            "slash4:5u",
            "slash5:4X,9W",
            "counter:3l,7O",
            "smash:13O",
            "lunge:6X",
            "dash:5O",
            "flurry:4R,7r,10L,13l,16X,19Y",
            "cross:7X,13Y",
            "burst:12W",
            "grip:11O",
            "ultimate:23W,28O"
        );
        score(
            76,
            "slash1:4L",
            "slash2:4L",
            "slash3:7O",
            "slash4:5B",
            "slash5:9S",
            "counter:7L",
            "smash:13O",
            "lunge:6T",
            "dash:5O",
            "flurry:4R,7L,10U,13O,16L,19S",
            "wave:9O",
            "cross:7R,13B",
            "burst:6S,12S,18S",
            "grip:11O",
            "ultimate:23S,28O"
        );
        score(
            77,
            "slash1:4Y",
            "slash2:4l",
            "slash3:7W",
            "slash4:5K",
            "slash5:4X,9D",
            "counter:3K,7X",
            "smash:13D",
            "lunge:6Z",
            "dash:5X",
            "flurry:4R,7r,10W,13X,16Y,19D",
            "cross:7X,13W",
            "burst:6W,12W,18W",
            "grip:11X",
            "ultimate:23W,28D"
        );
        score(
            78,
            "slash1:4O",
            "slash2:4o",
            "slash3:7X",
            "slash4:5K",
            "slash5:4Y,9D",
            "counter:3K,7X",
            "smash:13D",
            "lunge:6Z",
            "dash:5X",
            "flurry:4O,7o,10R,13r,16X,19D",
            "cross:7X,13D",
            "grip:11X",
            "ultimate:23X,28D"
        );
        score(
            79,
            "slash1:4L",
            "slash2:4l",
            "slash3:7X",
            "slash4:5U",
            "slash5:4Y,9W",
            "counter:3u,7Y",
            "smash:13O",
            "lunge:6Y",
            "dash:5L",
            "flurry:4R,7r,10L,13l,16X,19Y",
            "cross:7X,13Y",
            "burst:12W",
            "grip:11L",
            "ultimate:23Y,28W"
        );
        score(
            81,
            "slash1:4R",
            "slash2:4r",
            "slash3:7D",
            "slash4:5K",
            "slash5:4Y,9D",
            "counter:3K,7P",
            "smash:13D",
            "lunge:6P",
            "dash:5P",
            "flurry:4P,7p,10R,13r,16X,19D",
            "wave:9l",
            "cross:7X,13D",
            "grip:11P",
            "ultimate:23P,28D"
        );
        score(
            82,
            "slash1:4L",
            "slash2:4l",
            "slash3:7K",
            "slash4:5Y",
            "slash5:4W,9O",
            "counter:3K,7W",
            "smash:13O",
            "lunge:6Z",
            "dash:5Y",
            "flurry:4R,7l,10K,13W,16X,19Y",
            "cross:7W,13X",
            "burst:6W,12W,18W",
            "grip:11Y",
            "ultimate:23Y,28W"
        );
    }
}
