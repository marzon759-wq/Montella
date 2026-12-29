package dev.rev.denji;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class WangFX {
    private static final Minecraft MC = Minecraft.getInstance();
    static final Vec3 Y = new Vec3(0.0, 1.0, 0.0);
    private static final Vec3 O = Vec3.ZERO;
    private static final RenderType INKED = CineFX.Paints.of("wang_brush", false);
    private static final RenderType PAPER = CineFX.Paints.of("wang_charm", false);
    private static final RenderType VOID = CineFX.Paints.of("wang_void", false);
    private static final RenderType WOOD = CineFX.Paints.of("wang_sword", false);
    private static final RenderType HANDS = CineFX.Paints.of("wang_palm", false);
    private static final RenderType DEEP = CineFX.Paints.of("wang_flow", false);
    private static final RenderType GULF = CineFX.Paints.of("wang_rift", false);
    private static final RenderType BRUSH = CineFX.Paints.of("wang_brush", true);
    private static final RenderType DAO = CineFX.Paints.of("wang_dao", true);
    private static final RenderType TAIJI = CineFX.Paints.of("wang_taiji", true);
    private static final RenderType SWORD = CineFX.Paints.of("wang_sword", true);
    private static final RenderType FLOW = CineFX.Paints.of("wang_flow", true);
    private static final RenderType GLASS = CineFX.Paints.of("wang_glass", true);
    private static final RenderType RIFT = CineFX.Paints.of("wang_rift", true);
    private static final RenderType PALM = CineFX.Paints.of("wang_palm", true);
    private static final RenderType SPIRAL = CineFX.Paints.of("wang_spiral", true);
    private static final RenderType ARCS = CineFX.Paints.of("wang_arcs", true);
    static final RenderType[] DARK = new RenderType[]{DEEP, VOID, GULF, INKED, HANDS, PAPER, WOOD};
    static final RenderType[] LIGHT = new RenderType[]{FLOW, BRUSH, RIFT, GLASS, SPIRAL, TAIJI, DAO, PALM, ARCS, SWORD};
    private static final int[][] PAL = new int[][]{
        {1454142, 8176878, 13495295, 16777215},
        {3802373, 14690332, 16747122, 16774116},
        {338458, 3137686, 11075546, 16056314},
        {2752520, 15734840, 16738936, 16772332},
        {3804674, 16734756, 16752752, 16773864},
        {1182252, 10124543, 14470143, 16777215}
    };
    private static final int[] GHOST = new int[]{2242634, 8786958, 813636, 8783390, 8786946, 4403354};
    private static final Map<Integer, Vec3> EYE = new HashMap<>();
    private static final Map<Integer, Integer> ORBITS = new HashMap<>();
    private static int stopSeen = -1;
    private static final Map<Integer, Integer> SLIPS = new HashMap<>();
    private static final Map<Integer, Vec3[]> BOLTS = new HashMap<>();

    WangFX() {
    }

    static int c(int f, int i) {
        return (f >= 90 ? GarouFX.pal(f) : PAL[Mth.clamp(f - 63, 0, 5)])[i];
    }

    static IchigoFX.Ink ink(int f) {
        int[] p = f >= 90 ? GarouFX.pal(f) : PAL[Mth.clamp(f - 63, 0, 5)];
        return new IchigoFX.Ink(p[0], p[1], p[1], p[2], p[1]);
    }

    static float sat(float x) {
        return Math.max(0.0F, Math.min(1.0F, x));
    }

    static float ease(float x) {
        float q = 1.0F - sat(x);
        return 1.0F - q * q;
    }

    static float hash(int i) {
        return IchigoFX.hash(i * 7919 + 13);
    }

    static double r() {
        return CineFX.r();
    }

    static float rnd() {
        return CineFX.R.nextFloat();
    }

    static Vec3 perp(Vec3 n) {
        Vec3 x = Math.abs(n.y) > 0.92 ? new Vec3(1.0, 0.0, 0.0) : n.cross(Y);
        return x.normalize();
    }

    static Vec3 mid(LivingEntity e, float p) {
        return e.getPosition(p).add(0.0, (double)e.getBbHeight() * 0.55, 0.0);
    }

    static LivingEntity who(int id) {
        return MC.level != null && MC.level.getEntity(id) instanceof LivingEntity l ? l : null;
    }

    static boolean own(LivingEntity e) {
        return e == MC.getCameraEntity() && MC.options.getCameraType().isFirstPerson();
    }

    static void quad(CineFX.Brush b, RenderType t, Vec3 p, Vec3 q, Vec3 r, Vec3 s, float u0, float v0, float u1, float v1, int c, float a0, float a1) {
        VertexConsumer o = b.out.getBuffer(t);
        b.v(o, p.x, p.y, p.z, u0, v0, c, a0);
        b.v(o, q.x, q.y, q.z, u1, v0, c, a1);
        b.v(o, r.x, r.y, r.z, u1, v1, c, a1);
        b.v(o, s.x, s.y, s.z, u0, v1, c, a0);
    }

    static void sweep(Vec3 at, Vec3 x, Vec3 y, double a0, double a1, float r0, float r1, int life, int dark, int glow, int core, float alpha) {
        CineFX.add(life, (b, t) -> {
            float head = ease(t / 2.4F);
            float tail = sat((t - 2.0F) / ((float)life - 2.0F));
            float out = alpha * (1.0F - tail * tail);
            tail *= 0.75F;
            int n = 22;

            for (int layer = 0; layer < 3; layer++) {
                RenderType k = layer == 0 ? INKED : BRUSH;
                int col = layer == 0 ? dark : (layer == 1 ? glow : core);
                float in = layer == 2 ? Mth.lerp(0.62F, r0, r1) : (layer == 0 ? r0 * 0.94F : r0);
                float ou = r1 * (layer == 0 ? 1.03F : 1.0F) + t * 0.03F;
                float al = out * (layer == 0 ? 0.85F : (layer == 1 ? 1.0F : 0.8F));
                Vec3 lo = null;
                Vec3 li = null;
                float lu = 0.0F;

                for (int i = 0; i <= n; i++) {
                    float u = tail + (head - tail) * (float)i / (float)n;
                    double a = a0 + (a1 - a0) * (double)u;
                    float w = (float)Math.sin(Math.PI * Math.pow((double)sat(u), 1.35)) * 0.92F + 0.08F;
                    Vec3 d = x.scale(Math.cos(a)).add(y.scale(Math.sin(a)));
                    Vec3 po = at.add(d.scale((double)ou));
                    Vec3 pi = at.add(d.scale((double)(ou - (ou - in) * w)));
                    if (lo != null && head > tail) {
                        quad(b, k, lo, po, pi, li, lu, 0.02F, u, 0.98F, col, al * (0.25F + 0.75F * lu), al * (0.25F + 0.75F * u));
                    }

                    lo = po;
                    li = pi;
                    lu = u;
                }
            }
        });
    }

    static void arc(Strike.S s, double up, double fwd, double roll, double a0, double a1, float r0, float r1, int life, float alpha) {
        double q = Math.toRadians(roll);
        Vec3 y = s.side.scale(Math.cos(q)).add(0.0, Math.sin(q), 0.0);
        sweep(s.p(fwd, up, 0.0), s.way, y, Math.toRadians(a0), Math.toRadians(a1), r0, r1, life, c(s.f, 0), c(s.f, 1), c(s.f, 3), s.own ? alpha * 0.8F : alpha);
    }

    static void sphere(Function<Float, Vec3> at, float from, float to, int life, int col, float alpha, boolean half) {
        CineFX.add(life, (b, t) -> {
            float k = ease(t / (float)life);
            float size = Mth.lerp(k, from, to);
            float a = alpha * (1.0F - t / (float)life);
            Vec3 m = at.apply(b.partial);
            shell(b, m, size, col, a, half, t * 0.03F);
        });
    }

    static void shell(CineFX.Brush b, Vec3 m, float size, int col, float a, boolean half, float flow) {
        if (!(a < 0.01F) && !(size < 0.05F)) {
            int U = 20;
            int V = half ? 6 : 10;
            Vec3[][] g = new Vec3[V + 1][U + 1];
            float[][] al = new float[V + 1][U + 1];

            for (int j = 0; j <= V; j++) {
                for (int i = 0; i <= U; i++) {
                    double la = half ? (double)j * Math.PI / 2.0 / (double)V : (double)j * Math.PI / (double)V - (Math.PI / 2);
                    double lo = (double)i * Math.PI * 2.0 / (double)U;
                    Vec3 n = new Vec3(Math.cos(la) * Math.cos(lo), Math.sin(la), Math.cos(la) * Math.sin(lo));
                    Vec3 p = m.add(n.scale((double)size));
                    float d = (float)Math.abs(n.dot(p.subtract(b.eye).normalize()));
                    float f = 1.0F - d;
                    g[j][i] = p;
                    al[j][i] = a * f * f * f * (float)(p.distanceToSqr(b.eye) < 1.0 ? 0 : 1);
                }
            }

            VertexConsumer o = b.out.getBuffer(FLOW);
            VertexConsumer w = b.out.getBuffer(IchigoFX.Paint.PEN);

            for (int j = 0; j < V; j++) {
                for (int i = 0; i < U; i++) {
                    float u0 = (float)i * 4.0F / (float)U + flow;
                    float u1 = (float)(i + 1) * 4.0F / (float)U + flow;
                    float v0 = (float)j * 2.0F / (float)V - flow * 2.0F;
                    float v1 = (float)(j + 1) * 2.0F / (float)V - flow * 2.0F;
                    int[][] q = new int[][]{{j, i}, {j, i + 1}, {j + 1, i + 1}, {j + 1, i}};
                    float[] uu = new float[]{u0, u1, u1, u0};
                    float[] vv = new float[]{v0, v0, v1, v1};

                    for (int z = 0; z < 4; z++) {
                        Vec3 p = g[q[z][0]][q[z][1]];
                        b.v(o, p.x, p.y, p.z, uu[z], vv[z], col, al[q[z][0]][q[z][1]]);
                    }

                    for (int z = 0; z < 4; z++) {
                        Vec3 p = g[q[z][0]][q[z][1]];
                        IchigoFX.pt(
                            w,
                            b.m,
                            (float)(p.x - b.eye.x),
                            (float)(p.y - b.eye.y),
                            (float)(p.z - b.eye.z),
                            col,
                            al[q[z][0]][q[z][1]] * 0.42F
                        );
                    }
                }
            }
        }
    }

    static void sleeve(CineFX.Brush b, Vec3 foot, float w0, float w1, float tall, float flow, int col, float a, boolean deep) {
        if (!(a < 0.01F)) {
            VertexConsumer o = b.out.getBuffer(deep ? DEEP : FLOW);
            int U = 16;
            int V = 4;

            for (int j = 0; j < V; j++) {
                float k0 = (float)j / (float)V;
                float k1 = ((float)j + 1.0F) / (float)V;

                for (int i = 0; i < U; i++) {
                    for (int z = 0; z < 4; z++) {
                        int ii = z != 1 && z != 2 ? i : i + 1;
                        float k = z >= 2 ? k1 : k0;
                        float w = Mth.lerp(k, w0, w1) * (1.0F + 0.1F * Mth.sin((float)ii * 2.4F * 3.1416F / (float)U * 5.0F + flow * 9.0F + k * 5.0F));
                        double an = (double)ii * Math.PI * 2.0 / (double)U + (double)flow * 0.7;
                        double x = foot.x + Math.cos(an) * (double)w;
                        double y = foot.y + (double)(tall * k);
                        double q = foot.z + Math.sin(an) * (double)w;
                        double nx = Math.cos(an);
                        double nz = Math.sin(an);
                        double ex = x - b.eye.x;
                        double ez = q - b.eye.z;
                        double el = Math.max(0.3, Math.hypot(ex, ez));
                        float rim = 1.0F - (float)Math.abs((nx * ex + nz * ez) / el);
                        b.v(
                            o,
                            x,
                            y,
                            q,
                            (float)ii * 3.0F / (float)U,
                            k * 1.6F + flow,
                            col,
                            a * (0.25F + 0.75F * rim) * (1.0F - k) * Math.min(1.0F, 0.35F + k * 4.0F)
                        );
                    }
                }
            }
        }
    }

    static void aura(LivingEntity e, int f, int life, float power) {
        boolean me = own(e);
        CineFX.add(life, (b, t) -> {
            if (!e.isRemoved()) {
                float a = Math.min(1.0F, t / 4.0F) * sat(((float)life - t) / 8.0F) * (me ? 0.28F : 0.8F);
                Vec3 at = e.getPosition(b.partial).add(0.0, -0.05, 0.0);
                sleeve(b, at, 0.75F * power, 1.15F * power, 2.5F * power, -t * 0.05F, IchigoFX.mix(c(f, 0), c(f, 1), 0.4F), a * 0.8F, true);
                sleeve(b, at, 0.6F * power, 0.95F * power, 2.7F * power, -t * 0.075F, c(f, 1), a, false);
                sleeve(b, at, 0.45F * power, 0.5F * power, 3.3F * power, -t * 0.11F, c(f, 2), a * 0.7F, false);
                if (!me) {
                    b.board(CineFX.GLOW, b.behind(at.add(0.0, 1.0, 0.0), 0.9), 1.5F * power, 0.0F, c(f, 1), a * 0.3F);
                }
            }
        });
    }

    static void column(Vec3 at, float w, float tall, int life, int f, boolean down) {
        CineFX.add(life, (b, t) -> {
            float in = ease(t / 6.0F);
            float a = in * sat(((float)life - t) / 8.0F);
            float s = down ? 1.0F : -1.0F;
            sleeve(b, at, w * 1.05F, w * 1.05F, tall * in, s * t * 0.09F, IchigoFX.mix(c(f, 0), c(f, 1), 0.45F), a * 0.95F, true);
            sleeve(b, at, w, w * 0.96F, tall * in, s * t * 0.13F, c(f, 1), a, false);
            sleeve(b, at, w * 0.6F, w * 0.6F, tall * in * 0.9F, s * t * 0.2F, c(f, 2), a * 0.7F, false);
        });
    }

    static void sign(RenderType t0, Function<Float, Vec3> at, Vec3 n, float size, int life, int col, float alpha, float spin) {
        CineFX.add(life, (b, t) -> {
            float in = ease(t / 5.0F);
            float a = alpha * in * sat(((float)life - t) / 7.0F);
            b.disc(t0, at.apply(b.partial), n, size * (0.55F + 0.45F * in), t * spin, col, a);
        });
    }

    static void sign(RenderType t0, Vec3 at, Vec3 n, float size, int life, int col, float alpha, float spin) {
        sign(t0, (Function<Float, Vec3>)(p -> at), n, size, life, col, alpha, spin);
    }

    static void arcs(Function<Float, Vec3> from, Function<Float, Vec3> to, float w, int life, int glow, int core) {
        int seed = CineFX.R.nextInt(999);
        CineFX.add(life, (b, t) -> {
            float a = 1.0F - t / (float)life;
            int fr = seed + (int)(t * 0.8F) & 3;
            Vec3 p = from.apply(b.partial);
            Vec3 q = to.apply(b.partial);
            Vec3 d = q.subtract(p);
            Vec3 look = p.add(q).scale(0.5).subtract(b.eye);
            Vec3 s = d.cross(look);
            if (!(s.lengthSqr() < 1.0E-8)) {
                s = s.normalize();

                for (int i = 0; i < 2; i++) {
                    Vec3 h = s.scale((double)w * (i == 0 ? 1.7 : 0.9));
                    float v0 = (float)fr * 0.25F + 0.004F;
                    float v1 = v0 + 0.242F;
                    quad(b, ARCS, p.add(h), q.add(h), q.subtract(h), p.subtract(h), 0.0F, v0, 1.0F, v1, i == 0 ? glow : core, a, a);
                }
            }
        });
    }

    static void arcs(Vec3 a, Vec3 b, float w, int life, int f) {
        arcs(p -> a, p -> b, w, life, c(f, 1), c(f, 3));
    }

    static void stones(Vec3 at, float radius, int n, int life, float rise) {
        for (int i = 0; i < CineFX.amount((double)n); i++) {
            double a = (double)rnd() * 6.283;
            double d = (double)radius * Math.sqrt(0.12 + 0.88 * (double)rnd());
            Vec3 p = CineFX.under(at.add(Math.cos(a) * d, 0.6, Math.sin(a) * d));
            BlockState g = CineFX.ground(p);
            CineFX.Chunk k = CineFX.chunk(
                g,
                p.add(0.0, 0.25, 0.0),
                new Vec3(r() * 0.01, 0.02 + (double)rnd() * 0.03, r() * 0.01),
                0.1F + rnd() * rnd() * 0.42F,
                life + CineFX.R.nextInt(10)
            );
            if (k != null) {
                k.lift = 0.052F + rise * (0.4F + rnd());
                k.spin *= 0.14F;
                if (i % 2 == 0) {
                    CineFX.puff(p.add(0.0, 0.1, 0.0), new Vec3(r() * 0.03, 0.03, r() * 0.03), 0.3F, 0.03F, 20, CineFX.dust(g, p), 0.4F);
                }
            }
        }
    }

    static void rubble(Vec3 at, float power, int n) {
        BlockState g = CineFX.ground(at);

        for (int i = 0; i < CineFX.amount((double)n); i++) {
            double a = (double)rnd() * 6.283;
            double o = 0.08 + (double)rnd() * 0.1 * (double)power;
            CineFX.chunk(
                g,
                at.add(Math.cos(a) * 0.5 * (double)power, 0.3, Math.sin(a) * 0.5 * (double)power),
                new Vec3(Math.cos(a) * o, 0.26 + (double)rnd() * 0.11 * (double)power, Math.sin(a) * o),
                0.12F + rnd() * rnd() * 0.12F * (2.0F + power),
                36 + CineFX.R.nextInt(24)
            );
        }
    }

    static void dust(Vec3 at, float power, int n) {
        int col = CineFX.dust(CineFX.ground(at), at);
        n = CineFX.amount((double)n);

        for (int i = 0; i < n; i++) {
            double a = (double)((float)i + rnd()) * 6.283 / (double)Math.max(1, n);
            double v = (0.1 + 0.1 * (double)rnd()) * Math.sqrt((double)power) * 1.3;
            CineFX.puff(
                at.add(Math.cos(a) * (double)power * 0.4, 0.25 + (double)rnd() * 0.4, Math.sin(a) * (double)power * 0.4),
                new Vec3(Math.cos(a) * v, 0.015 + (double)rnd() * 0.04, Math.sin(a) * v),
                0.4F + power * 0.09F,
                0.045F + power * 0.007F,
                22 + CineFX.R.nextInt(16),
                col,
                0.5F
            );
        }
    }

    static void cracks(Vec3 at, float size, int life, int f, float glow) {
        Vec3 flat = new Vec3(at.x, (double)Mth.floor(at.y + 0.3) + 0.03, at.z);
        List<int[]> cells = new ArrayList<>();
        int[] n = new int[]{0};
        float s = Math.min(11.0F, size);
        float turn = rnd() * 6.28F;
        CineFX.survey(cells, flat, s);
        CineFX.add(life, (b, t) -> {
            float k = ease(t / 5.0F);
            float out = sat(((float)life - t) / 20.0F);
            b.drape(GULF, cells, flat, s * k, turn, 0.021F, 460038, 0.95F * out);
            b.drape(GULF, cells, flat, s * k * 0.75F, turn + 1.9F, 0.024F, 460038, 0.75F * out);
            float g = glow * sat(1.0F - t / Math.min((float)life, 34.0F)) * (0.8F + 0.2F * Mth.sin(t * 0.9F));
            b.drape(RIFT, cells, flat, s * k * 0.97F, turn, 0.034F, c(f, 1), g);
            b.drape(RIFT, cells, flat, s * k * 0.72F, turn + 1.9F, 0.038F, c(f, 2), g * 0.7F);
        }, () -> {
            n[0]++;
            if (n[0] == 3 || n[0] == 7 || n[0] == 12) {
                CineFX.survey(cells, flat, s);
            }
        });
    }

    static void ring(Vec3 at, Vec3 n, float size, int life, int f) {
        float turn = rnd() * 6.0F;
        CineFX.add(life, (b, t) -> {
            float k = ease(t / (float)life);
            float a = 1.0F - t / (float)life;
            b.disc(CineFX.RING, at, n, size * (0.1F + 0.9F * k), turn, c(f, 3), a * 0.8F);
            b.disc(CineFX.RING, at, n, size * (0.08F + 0.75F * k), -turn, c(f, 1), a);
        });
    }

    static void needles(Vec3 at, Vec3 way, double wide, float speed, int n, int f, int life) {
        for (int i = 0; i < CineFX.amount((double)n); i++) {
            CineFX.spark(
                at.add(CineFX.ball().scale(0.12)),
                way.scale((double)speed * (0.5 + (double)rnd())).add(CineFX.ball().scale(wide)),
                0.03F + 0.02F * rnd(),
                1.8F,
                life + CineFX.R.nextInt(6),
                c(f, i % 3 == 0 ? 3 : (i % 3 == 1 ? 1 : 2)),
                0.012F
            );
        }
    }

    static void sword(CineFX.Brush b, Vec3 tail, Vec3 tip, float w, int f, float a) {
        Vec3 d = tip.subtract(tail);
        Vec3 x = perp(d.normalize()).scale((double)w);
        Vec3 y = d.normalize().cross(x);
        boolean wood = f == 65;

        for (int i = 0; i < 2; i++) {
            Vec3 h = i == 0 ? x : y;
            blade(b, WOOD, tail, tip, h.scale(wood ? 1.0 : 1.15), wood ? 10977106 : 15222812, a);
            blade(b, SWORD, tail, tip, h.scale(wood ? 1.25 : 0.62), wood ? c(f, 1) : c(f, 2), a * (wood ? 0.55F : 0.55F));
        }

        b.ribbon(CineFX.STREAK, tail, tip, w * 1.6F, w * 0.4F, c(f, 1), a * 0.45F, a * 0.45F);
    }

    static void blade(CineFX.Brush b, RenderType t, Vec3 tail, Vec3 tip, Vec3 h, int col, float a) {
        VertexConsumer o = b.out.getBuffer(t);
        b.v(o, tail.x - h.x, tail.y - h.y, tail.z - h.z, 0.0F, 1.0F, col, a);
        b.v(o, tail.x + h.x, tail.y + h.y, tail.z + h.z, 1.0F, 1.0F, col, a);
        b.v(o, tip.x + h.x, tip.y + h.y, tip.z + h.z, 1.0F, 0.0F, col, a);
        b.v(o, tip.x - h.x, tip.y - h.y, tip.z - h.z, 0.0F, 0.0F, col, a);
    }

    static void paper(CineFX.Brush b, Vec3 at, Vec3 n, float size, float turn, float a) {
        Vec3 x = perp(n);
        Vec3 y = x.cross(n).normalize();
        if (y.y < 0.0) {
            y = y.scale(-1.0);
            x = x.scale(-1.0);
        }

        double k = Math.cos((double)turn);
        double s = Math.sin((double)turn);
        b.plane(
            PAPER,
            at,
            x.scale(k).add(y.scale(s)).scale((double)size * 0.5),
            y.scale(k).subtract(x.scale(s)).scale((double)size),
            16777215,
            a
        );
    }

    static void rift(Vec3 at, Vec3 along, float len, int life, int f, float open) {
        Vec3 d = along.normalize();
        CineFX.add(life, (b, t) -> {
            float in = ease(t / 2.0F);
            float out = sat(((float)life - t) / ((float)life * 0.5F));
            float w = open * len * 0.16F * in * out;
            Vec3 n = d.cross(at.subtract(b.eye)).normalize();
            Vec3 p = at.subtract(d.scale((double)(len * in)));
            Vec3 q = at.add(d.scale((double)(len * in)));

            for (int l = 0; l < 3; l++) {
                float k = l == 0 ? 2.6F : (l == 1 ? 1.35F : 1.0F);
                Vec3 h = n.scale((double)(w * k) + 0.012);
                if (l < 2) {
                    float g = out * (life > 20 ? 0.5F : 0.85F);
                    b.ribbon(CineFX.STREAK, at, p, w * k * 1.5F + 0.03F, 0.0F, c(f, l == 0 ? 1 : 2), g, g * 0.3F);
                    b.ribbon(CineFX.STREAK, at, q, w * k * 1.5F + 0.03F, 0.0F, c(f, l == 0 ? 1 : 2), g, g * 0.3F);
                } else {
                    b.solid(p, at.add(h), q, at.subtract(h), 262666, out);
                }
            }
        });
    }

    static void glass(Vec3 at, Vec3 n, float size, int life, int f) {
        float turn = rnd() * 6.28F;
        CineFX.add(life, (b, t) -> {
            float in = ease(t / 3.0F);
            float a = sat(((float)life - t) / ((float)life * 0.6F));
            b.disc(VOID, at, n, size * (0.7F + 0.3F * in), turn, 525338, a * 0.75F);
            b.disc(GLASS, at, n, size * (0.7F + 0.35F * in), turn, c(f, 2), a);
            b.disc(GLASS, at, n, size * (0.5F + 0.2F * in), turn + 2.0F, c(f, 1), a * 0.7F);
        });

        for (int i = 0; i < CineFX.amount((double)(10.0F * size)); i++) {
            CineFX.spark(
                at.add(CineFX.ball().scale((double)size * 0.5)),
                CineFX.ball().scale(0.22),
                0.05F,
                1.2F,
                12 + CineFX.R.nextInt(10),
                c(f, i % 2 == 0 ? 2 : 3),
                0.02F
            );
        }
    }

    static void ghost(LivingEntity e, int f, int life, float a) {
        if (!own(e)) {
            CineFX.ghost(e, null, life, f >= 90 ? IchigoFX.mix(0, c(f, 1), 0.35F) : GHOST[f - 63], a * 0.7F);
        }
    }

    static void wind(Strike.S s, double back, int n) {
        if (!s.own) {
            for (int i = 0; i < CineFX.amount((double)n); i++) {
                Vec3 p = s.p(-0.2 - (double)rnd() * back, 0.2 + (double)rnd() * 1.6, r() * 0.55);
                CineFX.spark(p, s.way.scale(-0.12), 0.035F, 8.0F, 6, c(s.f, i % 2 == 0 ? 2 : 1), 0.0F);
            }
        }
    }

    static void at(Strike.S s, String m, int t) {
        if (t >= 0 && !CineFX.capturing()) {
            int f = s.f;
            presence(s, m, t);
            if (m.equals("shift")) {
                rite(s, t);
            } else if (m.equals("execution")) {
                finish(s, t);
            } else if (!m.startsWith("dodge")) {
                if (!m.equals("guard") && !m.equals("parry")) {
                    switch (f) {
                        case 63:
                            calm(s, m, t);
                            break;
                        case 64:
                            seals(s, m, t);
                            break;
                        case 65:
                            wood(s, m, t);
                            break;
                        case 66:
                            loose(s, m, t);
                            break;
                        case 67:
                            swords(s, m, t);
                            break;
                        default:
                            king(s, m, t);
                    }
                } else {
                    guard(s, m, t);
                }
            } else {
                if (t == 1 || t == 3) {
                    ghost(s.e, f, 9, 0.55F);
                }

                if (t == 1 && f != 68) {
                    dust(s.at, 1.1F, 5);
                    if (f == 66) {
                        CineFX.shock(s.p(0.0, 0.9, 0.0), s.way, 1.3F, 6, c(f, 3), c(f, 1));
                    }
                }

                if (f == 64 && t == 2 && !s.own) {
                    for (int i = 0; i < 5; i++) {
                        leaf(s.p(r() * 0.5, 0.5 + (double)rnd() * 1.2, r() * 0.5), CineFX.ball().scale(0.09), 14);
                    }
                }

                if (f == 65 && t == 3) {
                    wind(s, 1.6, 4);
                }

                if (f == 67 && t == 2 && !s.own) {
                    Vec3 a = s.p(0.0, 0.9, 0.0);
                    CineFX.add(10, (b, k) -> {
                        for (int i = -1; i <= 1; i++) {
                            Vec3 q = a.add(s.side.scale((double)i * 0.4));
                            sword(b, q.add(0.0, -0.7, 0.0), q.add(0.0, 0.7, 0.0), 0.14F, 67, (1.0F - k / 10.0F) * 0.6F);
                        }
                    });
                }
            }
        }
    }

    static void presence(Strike.S s, String m, int t) {
        Vec3 look = Vec3.directionFromRotation(0.0F, s.e.yHeadRot);
        Vec3 side = new Vec3(-look.z, 0.0, look.x);
        Vec3 eye = s.e.position().add(look.scale(0.2)).add(0.0, (double)s.e.getBbHeight() * 0.9, 0.0);
        Vec3 was = EYE.put(s.e.getId(), eye);
        if (!s.own && was != null && s.f != 63) {
            double step = was.distanceTo(eye);
            if (step > 0.25 && step < 1.8) {
                for (int i = -1; i <= 1; i += 2) {
                    Vec3 p = was.add(side.scale(0.075 * (double)i));
                    Vec3 q = eye.add(side.scale(0.075 * (double)i));
                    CineFX.add(7, (b, k) -> {
                        float ax = 1.0F - k / 7.0F;
                        b.ribbon(CineFX.STREAK, p, q, 0.045F * ax * ax, 0.05F * ax, c(s.f, 1), ax * 0.8F, ax);
                    });
                }
            }

            if (s.f == 66 && t % 4 == 0) {
                Vec3 a = s.p(r() * 0.5, (double)rnd() * 1.6, r() * 0.5);
                arcs(a, a.add(CineFX.ball().scale(0.7)), 0.14F, 4, 66);
            }
        }
    }

    static void leaf(Vec3 at, Vec3 v, int life) {
        Vec3 n = CineFX.ball().normalize();
        float turn = rnd() * 6.0F;
        CineFX.add(
            life,
            (b, t) -> paper(
                    b,
                    at.add(v.scale((double)t)).add(0.0, -0.004 * (double)t * (double)t, 0.0),
                    n.add(0.0, 0.0, Math.sin((double)t * 0.4)).normalize(),
                    0.2F,
                    turn + t * 0.12F,
                    sat(((float)life - t) / 5.0F)
                )
        );
    }

    static void guard(Strike.S s, String m, int t) {
        int f = s.f;
        Vec3 at = s.p(1.05, (double)s.e.getBbHeight() * 0.7, 0.0);
        Vec3 n = s.way;
        if (m.equals("parry")) {
            if (t == 1) {
                CineFX.shock(at, n, 1.9F, 7, c(f, 3), c(f, 1));
                needles(at, n, 0.35, 0.3F, 16, f, 8);
                WangLens.ripple(at, 5.0F, 1.0F, 9);
                WangLens.jolt(at, 1.1F);
                switch (f) {
                    case 63:
                        sign(TAIJI, at, n, 0.8F, 9, c(f, 2), 0.8F, 0.2F);
                        break;
                    case 64:
                        CineFX.add(10, (b, k) -> paper(b, at, n, 0.8F, 0.0F, 1.0F - k / 10.0F));
                        break;
                    case 68:
                        glass(at, n, 1.2F, 12, f);
                        break;
                    default:
                        CineFX.slash(at, n, 1.1F, 2, ink(f));
                }
            }
        } else if (t == 1 || t % 16 == 0) {
            float a = s.own ? 0.22F : 0.7F;
            Function<Float, Vec3> p = q -> s.e
                    .getPosition(q)
                    .add(Vec3.directionFromRotation(0.0F, s.e.getViewYRot(q)).scale(1.0))
                    .add(0.0, (double)s.e.getBbHeight() * 0.68, 0.0);
            int life = 10;
            switch (f) {
                case 63:
                    sign(TAIJI, p, n, 0.42F, life, c(f, 2), a, 0.08F);
                    break;
                case 64:
                    CineFX.add(
                        life,
                        (b, k) -> {
                            for (int i = -1; i <= 1; i++) {
                                paper(
                                    b,
                                    p.apply(b.partial).add(s.side.scale((double)i * 0.42)),
                                    n,
                                    0.42F,
                                    (float)i * 0.12F,
                                    a * sat(((float)life - k) / 4.0F)
                                );
                            }
                        }
                    );
                case 65:
                case 67:
                default:
                    break;
                case 66:
                    aura(s.e, f, 16, 0.8F);
                    break;
                case 68:
                    sign(GLASS, p, n, 0.8F, life, c(f, 2), a, 0.01F);
            }
        }
    }

    static void draw(Strike.S s, Vec3 at, float power, int life) {
        if (!s.own) {
            int f = s.f;
            int seed = CineFX.R.nextInt(500);
            CineFX.add(
                life,
                (b, t) -> {
                    for (int i = 0; i < 12; i++) {
                        float u = (t / (float)life + hash(i + seed)) % 1.0F;
                        float an = (float)i * 2.4F;
                        float y = hash(i + seed + 40) * 2.0F - 1.0F;
                        Vec3 d = new Vec3((double)Mth.cos(an), (double)y, (double)Mth.sin(an)).normalize();
                        double q = 2.6 * (double)power * (double)(1.0F - u * u);
                        b.ribbon(
                            CineFX.STREAK,
                            at.add(d.scale(q)),
                            at.add(d.scale(q + 0.5 * (double)power)),
                            0.03F * power,
                            0.0F,
                            c(f, i % 3 == 0 ? 3 : 1),
                            u * 0.9F,
                            0.0F
                        );
                    }
                }
            );
        }
    }

    static void calm(Strike.S s, String m, int t) {
        switch (m) {
            case "slash1":
                if (t == 4) {
                    puffRing(s.p(0.9, 1.35, 0.15), s.way, 0.45F);
                }

                if (t == 7) {
                    arc(s, 1.1, 0.2, 0.0, -50.0, 8.0, 0.9F, 1.7F, 6, 0.4F);
                }

                if (t == 8) {
                    puffRing(s.p(1.5, 1.05, 0.0), s.way, 0.7F);
                }
                break;
            case "slash2":
                if (t == 3) {
                    arc(s, 0.55, 0.1, 4.0, 80.0, -40.0, 0.9F, 1.6F, 7, 0.42F);
                }

                if (t == 4) {
                    puffRing(s.p(1.2, 0.45, 0.0), s.way, 0.4F);
                }

                if (t == 7) {
                    arc(s, 1.35, 0.1, 24.0, 95.0, -45.0, 1.0F, 1.9F, 9, 0.5F);
                }

                if (t == 8) {
                    puffRing(s.p(1.35, 1.6, 0.0), s.way, 0.75F);
                }
                break;
            case "slash3":
                if (t == 5) {
                    arc(s, 1.05, 0.0, 6.0, 250.0, 0.0, 0.9F, 1.8F, 9, 0.42F);
                }

                if (t == 7) {
                    puffRing(s.p(1.6, 1.15, 0.0), s.way, 0.95F);
                    WangLens.ripple(s.p(1.5, 1.1, 0.0), 4.0F, 0.6F, 9);
                }
                break;
            case "slash4":
                if (t == 5) {
                    puffRing(s.p(0.9, 1.1, 0.0), s.way, 0.45F);
                }

                if (t == 8) {
                    arc(s, 0.9, 0.2, 90.0, -70.0, 85.0, 1.0F, 1.9F, 10, 0.55F);
                }

                if (t == 9) {
                    puffRing(s.p(1.0, 1.9, 0.0), Y, 0.7F);
                }
                break;
            case "slash5":
                if (t == 5) {
                    draw(s, s.p(0.9, 1.6, 0.1), 0.6F, 5);
                }
                break;
            case "counter":
                if (t == 5) {
                    draw(s, s.p(0.9, 1.3, 0.0), 0.7F, 4);
                }
                break;
            case "dash":
                if (t == 1 || t == 2) {
                    ghost(s.e, 63, 12, 0.6F);
                }
                break;
            case "wave":
                if (t == 3) {
                    draw(s, s.p(1.0, 1.4, 0.0), 0.9F, 6);
                }

                if (t == 9) {
                    puffRing(s.p(1.2, 1.4, 0.0), s.way, 1.1F);
                    WangLens.ripple(s.p(1.4, 1.4, 0.0), 6.0F, 1.1F, 12);
                }
                break;
            case "burst":
                if (t == 10) {
                    Vec3 a = s.at;
                    sphere(p -> a, 0.4F, 7.5F, 22, c(63, 2), 0.75F, true);
                    WangLens.ripple(s.p(0.0, 1.0, 0.0), 14.0F, 0.9F, 24);
                    ring(a.add(0.0, 0.12, 0.0), Y, 8.0F, 20, 63);
                    dust(a, 3.0F, 16);
                }
                break;
            case "smash":
                if (t == 13) {
                    cracks(s.p(1.0, 0.0, 0.0), 2.4F, 40, 63, 0.35F);
                    dust(s.p(1.0, 0.0, 0.0), 1.0F, 6);
                    CineFX.shock(s.p(0.8, 0.1, 0.0), Y, 1.6F, 7, 16777215, c(63, 1));
                }
                break;
            case "signature":
                if (t == 20) {
                    draw(s, s.p(1.0, 1.4, 0.0), 0.8F, 3);
                }
                break;
            case "ultimate":
                if (t == 10) {
                    sign(DAO, s.p(0.0, 0.06, 0.0), Y, 2.8F, 26, c(63, 1), 0.45F, 0.05F);
                    stones(s.at, 5.0F, 10, 26, 0.004F);
                }
        }
    }

    static void ember(Vec3 p, Vec3 v, float size, float grow, int life, int color, int to, float alpha) {
        CineFX.puff(p, v, size, grow, life, IchigoFX.mix(color, to, 0.62F), alpha * 0.55F);
        CineFX.puff(p, v.scale(1.15), size * 0.5F, grow * 0.6F, Math.max(4, life * 2 / 3), IchigoFX.mix(color, 13113360, 0.55F), alpha * 0.8F);
        CineFX.spark(p, v.scale(1.6).add(0.0, 0.03, 0.0), 0.03F, 3.0F, life, color, 0.0F);
    }

    static void puffRing(Vec3 at, Vec3 n, float size) {
        CineFX.shock(at, n, size, 7, 16777215, c(63, 1));

        for (int i = 0; i < CineFX.amount((double)(5.0F * size + 3.0F)); i++) {
            CineFX.puff(
                at,
                perp(n).scale(r() * 0.1 * (double)size).add(n.scale(0.08 + (double)rnd() * 0.12)).add(0.0, r() * 0.1 * (double)size, 0.0),
                0.16F * size,
                0.04F,
                9,
                16055039,
                0.4F
            );
        }
    }

    static void seals(Strike.S s, String m, int t) {
        switch (m) {
            case "slash1":
                if (t == 3) {
                    arc(s, 1.3, 0.1, 18.0, -60.0, 40.0, 0.9F, 1.6F, 8, 0.8F);
                }

                if (t == 7) {
                    arc(s, 1.3, 0.1, -14.0, 75.0, -45.0, 1.0F, 1.8F, 10, 0.95F);
                }

                if (t == 8) {
                    CineFX.shock(s.p(1.2, 1.3, 0.0), s.way, 0.9F, 7, c(64, 3), c(64, 1));
                }
                break;
            case "slash2":
                if (t == 3) {
                    arc(s, 0.55, 0.2, -4.0, -85.0, 45.0, 0.9F, 1.8F, 9, 0.8F);
                }

                if (t == 7) {
                    arc(s, 1.35, 0.1, 8.0, 85.0, -30.0, 0.7F, 1.6F, 9, 1.0F);
                }
                break;
            case "slash3":
                if (t == 6) {
                    arc(s, 1.3, 0.0, 0.0, -200.0, 160.0, 1.0F, 1.9F, 12, 0.8F);
                }
                break;
            case "slash4":
                if (t == 5) {
                    CineFX.shock(s.p(0.9, 1.1, 0.0), s.way, 0.6F, 6, c(64, 3), c(64, 1));
                }

                if (t == 8) {
                    arc(s, 0.9, 0.3, 90.0, -70.0, 85.0, 1.1F, 2.2F, 12, 1.0F);
                    sign(TAIJI, s.p(1.4, 1.9, 0.0), s.way, 0.7F, 12, c(64, 1), 0.9F, 0.12F);
                }
                break;
            case "slash5":
                if (t == 9) {
                    CineFX.shock(s.p(0.7, 1.3, 0.0), s.way, 1.6F, 8, c(64, 3), c(64, 1));
                    WangLens.ripple(s.p(0.7, 1.3, 0.0), 7.0F, 0.8F, 12);
                }
                break;
            case "counter":
                if (t == 7) {
                    arc(s, 1.2, 0.2, 40.0, 90.0, -90.0, 1.2F, 2.6F, 11, 1.0F);
                }
                break;
            case "wave":
                if (t == 3) {
                    Function<Float, Vec3> p = q -> s.e.getPosition(q).add(Vec3.directionFromRotation(0.0F, s.e.getViewYRot(q)).scale(1.1)).add(0.0, 1.35, 0.0);
                    sign(DAO, p, s.way, 0.95F, 10, c(64, 1), 1.0F, 0.1F);
                }
                break;
            case "burst":
                if (t == 6) {
                    cracks(s.at, 3.0F, 40, 64, 0.8F);
                }
                break;
            case "smash":
                if (t == 4) {
                    arc(s, 1.6, 0.1, 80.0, 100.0, -40.0, 1.1F, 2.0F, 10, 0.8F);
                }
                break;
            case "lunge":
                if (t == 2 || t == 4) {
                    ghost(s.e, 64, 8, 0.5F);
                }

                if (t == 6) {
                    Vec3 a = s.p(1.3, 1.2, 0.2);

                    for (int i = 0; i < 3; i++) {
                        arcs(a, a.add(s.way.scale(1.5)).add(CineFX.ball().scale(1.0)), 0.3F, 7, 64);
                    }

                    CineFX.shock(a, s.way, 2.0F, 8, c(64, 3), c(64, 1));
                }
                break;
            case "flurry":
                if (t == 21) {
                    CineFX.shock(s.p(0.6, 1.3, 0.0), s.way, 1.3F, 7, c(64, 3), c(64, 1));
                }
                break;
            case "signature":
                if (t == 3) {
                    arc(s, 1.3, 0.1, 90.0, 80.0, -60.0, 1.0F, 1.6F, 9, 0.8F);
                }
                break;
            case "ultimate":
                if (t == 6) {
                    sign(DAO, s.p(0.0, 0.06, 0.0), Y, 3.2F, 30, c(64, 1), 0.85F, 0.035F);
                    stones(s.at, 5.0F, 8, 28, 0.004F);
                }
        }
    }

    static void jade(Strike.S s, double up, double roll, double a0, double a1, float r, int life) {
        double q = Math.toRadians(roll);
        Vec3 y = s.side.scale(Math.cos(q)).add(0.0, Math.sin(q), 0.0);
        Vec3 at = s.p(0.3, up, 0.0);
        sweep(at, s.way, y, Math.toRadians(a0), Math.toRadians(a1), r * 0.66F, r, life, 267534, c(65, 1), 16777215, s.own ? 0.75F : 1.0F);
        if (!s.own) {
            CineFX.add(
                6,
                (b, t) -> {
                    for (int i = 0; i < 3; i++) {
                        double a = Math.toRadians(Mth.lerp(0.35 + (double)i * 0.3, a0, a1));
                        Vec3 d = s.way.scale(Math.cos(a)).add(y.scale(Math.sin(a)));
                        sword(
                            b,
                            at.add(d.scale(0.5)),
                            at.add(d.scale((double)r * 0.98)),
                            0.1F,
                            65,
                            0.42F * (1.0F - t / 6.0F) * (float)(i + 1) / 3.0F
                        );
                    }
                }
            );
        }
    }

    static void wood(Strike.S s, String m, int t) {
        switch (m) {
            case "slash1":
                if (t == 3) {
                    jade(s, 1.2, 14.0, 88.0, -88.0, 3.0F, 9);
                }
                break;
            case "slash2":
                if (t == 3) {
                    jade(s, 1.2, -24.0, -92.0, 86.0, 3.1F, 9);
                }

                if (t == 8) {
                    CineFX.shock(s.p(1.5, 1.05, 0.0), s.way, 1.0F, 7, 16777215, c(65, 1));
                }
                break;
            case "slash3":
                if (t == 4) {
                    wind(s, 1.0, 4);
                }
                break;
            case "slash5":
                if (t == 8) {
                    jade(s, 1.3, 78.0, 100.0, -70.0, 3.4F, 10);
                }
                break;
            case "counter":
                if (t == 6) {
                    draw(s, s.p(0.0, 1.0, 0.0), 0.8F, 3);
                    ghost(s.e, 65, 12, 0.6F);
                }
                break;
            case "dash":
                if (t == 2) {
                    draw(s, s.p(-0.2, 0.9, -0.3), 0.9F, 3);
                    ghost(s.e, 65, 14, 0.6F);
                }
                break;
            case "wave":
                if (t == 8) {
                    jade(s, 1.1, 8.0, 95.0, -95.0, 3.3F, 9);
                }
                break;
            case "cross":
                if (t == 6) {
                    jade(s, 1.3, 48.0, 95.0, -85.0, 3.4F, 11);
                }

                if (t == 12) {
                    jade(s, 1.3, -48.0, -95.0, 85.0, 3.4F, 11);
                }
                break;
            case "burst":
                if (t == 8) {
                    ring(s.p(0.0, 1.0, 0.0), Y, 3.4F, 12, 65);
                    jade(s, 1.1, 0.0, -180.0, 170.0, 2.8F, 12);
                }
                break;
            case "smash":
                if (t == 12) {
                    jade(s, 1.5, 90.0, 115.0, -65.0, 3.8F, 11);
                }
                break;
            case "lunge":
                if (t >= 3 && t <= 6) {
                    wind(s, 2.2, 5);
                }
                break;
            case "flurry":
                int i = t == 3 ? 0 : (t == 6 ? 1 : (t == 9 ? 2 : (t == 12 ? 3 : (t == 18 ? 4 : -1))));
                if (i >= 0) {
                    double[] roll = new double[]{20.0, -30.0, 62.0, -66.0, 86.0};
                    boolean h = i % 2 == 0;
                    jade(s, 1.25, roll[i], h ? 90.0 : -90.0, h ? -85.0 : 85.0, i == 4 ? 3.8F : 2.9F, i == 4 ? 11 : 7);
                }
                break;
            case "ultimate":
                if (t == 4) {
                    aura(s.e, 65, 30, 1.0F);
                    sign(DAO, s.p(0.0, 0.06, 0.0), Y, 2.4F, 30, c(65, 1), 0.55F, 0.04F);
                }
        }
    }

    static void fist(Strike.S s, Vec3 at, Vec3 way, float k) {
        CineFX.shock(at, way, 1.5F * k, 7, c(66, 3), c(66, 1));
        sphere(p -> at, 0.2F, 1.5F * k, 6, c(66, 2), 0.7F, false);
        needles(at, way, 0.28 * (double)k, 0.55F * k, (int)(14.0F * k), 66, 7);

        for (int i = 0; i < 2; i++) {
            arcs(at, at.add(way.scale(1.2 * (double)k)).add(CineFX.ball().scale(0.9 * (double)k)), 0.24F * k, 5, 66);
        }

        for (int i = 0; i < CineFX.amount((double)(5.0F * k)); i++) {
            ember(
                at.add(CineFX.ball().scale(0.2)),
                way.scale(0.12 + (double)rnd() * 0.2).add(CineFX.ball().scale(0.05)),
                0.32F * k,
                0.03F,
                9,
                c(66, 1),
                c(66, 0),
                0.8F
            );
        }
    }

    static void loose(Strike.S s, String m, int t) {
        switch (m) {
            case "slash1":
                if (t == 4) {
                    fist(s, s.p(1.3, 1.4, -0.15), s.way, 0.5F);
                }

                if (t == 8) {
                    fist(s, s.p(1.65, 1.35, 0.12), s.way, 0.95F);
                    wind(s, 1.2, 3);
                }
                break;
            case "slash2":
                if (t == 3) {
                    arc(s, 0.5, 0.1, 4.0, 85.0, -30.0, 0.8F, 1.7F, 7, 0.8F);
                }

                if (t == 4) {
                    fist(s, s.p(1.25, 0.5, 0.0), s.way, 0.5F);
                }

                if (t == 7) {
                    arc(s, 1.35, 0.1, 5.0, -85.0, 40.0, 0.7F, 1.8F, 8, 0.8F);
                }

                if (t == 8) {
                    fist(s, s.p(1.4, 1.4, 0.0), s.side.scale(1.0).add(s.way).normalize(), 0.9F);
                }
                break;
            case "slash3":
                if (t == 4) {
                    arc(s, 1.4, 0.0, 2.0, -220.0, 10.0, 0.7F, 1.7F, 8, 0.7F);
                }

                if (t == 5) {
                    fist(s, s.p(1.3, 1.45, 0.0), s.way, 0.6F);
                }

                if (t == 9) {
                    arc(s, 1.35, 0.0, -16.0, -200.0, 40.0, 1.3F, 2.6F, 11, 1.0F);
                    wind(s, 1.0, 3);
                }

                if (t == 10) {
                    fist(s, s.p(1.5, 1.55, 0.0), s.way, 1.1F);
                    WangLens.ripple(s.p(1.0, 1.3, 0.0), 8.0F, 0.9F, 12);
                    dust(s.at, 2.0F, 10);
                }
                break;
            case "slash4":
                if (t == 5) {
                    fist(s, s.p(0.95, 1.05, 0.0), s.way, 0.6F);
                }

                if (t == 8) {
                    arc(s, 0.9, 0.5, 90.0, -75.0, 95.0, 0.9F, 2.4F, 11, 1.0F);
                }

                if (t == 9) {
                    fist(s, s.p(1.2, 1.95, 0.0), Y, 0.95F);
                }
                break;
            case "slash5":
                if (t == 3) {
                    draw(s, s.p(0.2, 2.3, 0.0), 0.9F, 5);
                }

                if (t == 8) {
                    arc(s, 1.5, 0.2, 90.0, 110.0, -50.0, 1.0F, 2.7F, 10, 1.0F);
                }
                break;
            case "counter":
                if (t == 7) {
                    fist(s, s.p(1.7, 1.3, 0.0), s.way, 1.4F);
                }
                break;
            case "dash":
                if (t <= 5) {
                    ghost(s.e, 66, 8, 0.6F);
                    wind(s, 2.5, 6);
                    if (t % 2 == 1) {
                        CineFX.shock(s.p(0.3, 1.0, 0.0), s.way, 1.6F, 7, c(66, 3), c(66, 1));
                    }
                }

                if (t == 1) {
                    rubble(s.at, 1.0F, 5);
                    cracks(s.at, 1.8F, 30, 66, 0.7F);
                }
                break;
            case "wave":
                if (t == 4) {
                    draw(s, s.p(0.6, 1.4, 0.0), 1.2F, 5);
                }

                if (t == 9) {
                    CineFX.cone(s.p(1.2, 1.3, 0.0), s.way, 3.2F, ink(66));
                    WangLens.ripple(s.p(1.6, 1.3, 0.0), 10.0F, 1.6F, 12);
                    WangLens.jolt(s.at, 1.3F);
                }
                break;
            case "cross":
                if (t == 7) {
                    fist(s, s.p(1.2, 1.1, 0.0), Y.add(s.way).normalize(), 1.0F);
                }

                if (t == 12) {
                    arc(s, 1.6, 0.2, 70.0, 95.0, -60.0, 0.8F, 2.1F, 9, 0.9F);
                }

                if (t == 13) {
                    fist(s, s.p(1.4, 1.3, 0.0), s.way.add(0.0, -0.4, 0.0).normalize(), 1.2F);
                }
                break;
            case "burst":
                if (t == 3) {
                    aura(s.e, 66, 24, 1.1F);
                }
                break;
            case "smash":
                if (t == 4) {
                    aura(s.e, 66, 14, 1.0F);
                }

                if (t == 12) {
                    arc(s, 1.4, 0.4, 90.0, 120.0, -55.0, 1.1F, 3.2F, 11, 1.0F);
                }

                if (t == 13) {
                    WangLens.jolt(s.p(2.0, 0.0, 0.0), 2.1F);
                }
                break;
            case "lunge":
                if (t == 3) {
                    ghost(s.e, 66, 9, 0.6F);
                }

                if (t == 6) {
                    fist(s, s.p(1.6, 1.35, 0.1), s.way, 1.5F);
                }
                break;
            case "flurry":
                if (t == 4 || t == 7 || t == 10 || t == 13 || t == 16) {
                    boolean h = t % 2 == 0;
                    fist(s, s.p(1.45, 1.1 + 0.12 * (double)(t % 5), h ? 0.25 : -0.25), s.way, 0.75F);
                }

                if (t == 19) {
                    fist(s, s.p(1.6, 1.3, 0.0), s.way, 1.5F);
                }
                break;
            case "signature":
                if (t == 4) {
                    aura(s.e, 66, 18, 1.0F);
                }

                if (t == 10) {
                    arc(s, 0.8, 0.5, 90.0, -85.0, 100.0, 1.0F, 3.0F, 13, 1.0F);
                }

                if (t >= 10 && t <= 15) {
                    for (int i = 0; i < CineFX.amount(6.0); i++) {
                        double a = (double)t * 1.1 + (double)i;
                        ember(
                            s.p(0.7, 0.4 + (double)(t - 10) * 0.45, 0.0).add(Math.cos(a) * 0.5, (double)rnd() * 0.4, Math.sin(a) * 0.5),
                            new Vec3(r() * 0.04, 0.24, r() * 0.04),
                            0.5F,
                            0.04F,
                            14,
                            IchigoFX.mix(c(66, 2), c(66, 1), rnd()),
                            c(66, 0),
                            0.9F
                        );
                    }
                }
                break;
            case "ultimate":
                if (t == 3) {
                    aura(s.e, 66, 38, 1.2F);
                }

                if (t == 34) {
                    WangLens.jolt(s.at, 3.0F);
                }
        }
    }

    static void fan(Strike.S s, double up, double roll, double a0, double a1, float r, int life, int n) {
        double q = Math.toRadians(roll);
        Vec3 y = s.side.scale(Math.cos(q)).add(0.0, Math.sin(q), 0.0);
        Vec3 at = s.p(0.2, up, 0.0);
        sweep(at, s.way, y, Math.toRadians(a0), Math.toRadians(a1), r * 0.62F, r, life, c(67, 0), c(67, 1), c(67, 3), s.own ? 0.7F : 1.0F);
        CineFX.add(life + 2, (b, t) -> {
            for (int i = 0; i < n; i++) {
                float k = ease((t - (float)i * 0.45F) / 3.0F);
                float a = sat(((float)(life + 2) - t) / 5.0F) * (t > (float)i * 0.45F ? 0.85F : 0.0F);
                double an = Math.toRadians(Mth.lerp((double)k, a0, a1 + (a0 - a1) * (double)i * 0.11));
                Vec3 d = s.way.scale(Math.cos(an)).add(y.scale(Math.sin(an)));
                sword(b, at.add(d.scale((double)r * 0.55)), at.add(d.scale((double)r * 1.12)), 0.11F, 67, a);
            }
        });
    }

    static void swords(Strike.S s, String m, int t) {
        switch (m) {
            case "slash1":
                if (t == 3) {
                    fan(s, 1.2, 12.0, 90.0, -88.0, 3.1F, 9, 3);
                }
                break;
            case "slash2":
                if (t == 3) {
                    fan(s, 1.2, -20.0, -90.0, 88.0, 3.1F, 9, 3);
                }

                if (t == 8) {
                    CineFX.shock(s.p(1.5, 1.05, 0.0), s.way, 1.1F, 7, c(67, 3), c(67, 1));
                }
                break;
            case "slash3":
                if (t == 6) {
                    fan(s, 1.1, 5.0, -230.0, 130.0, 3.4F, 12, 6);
                }
                break;
            case "slash4":
                if (t == 4) {
                    fan(s, 0.9, 88.0, -80.0, 100.0, 3.0F, 11, 4);
                }
                break;
            case "slash5":
                if (t == 8) {
                    fan(s, 1.4, 70.0, 110.0, -60.0, 3.5F, 10, 4);
                }
                break;
            case "counter":
                if (t == 6) {
                    fan(s, 1.2, 30.0, 100.0, -100.0, 3.8F, 11, 5);
                }
                break;
            case "wave":
                if (t == 8) {
                    fan(s, 1.1, 0.0, 95.0, -95.0, 3.4F, 9, 2);
                }

                if (t == 5) {
                    aura(s.e, 67, 14, 0.9F);
                }
                break;
            case "lunge":
                if (t >= 3 && t <= 7) {
                    ghost(s.e, 67, 7, 0.5F);
                    wind(s, 2.5, 6);
                }
                break;
            case "flurry":
                if (t == 4) {
                    WangLens.rim(0.45F, 16);
                    ghost(s.e, 67, 16, 0.6F);
                }

                if (t == 21) {
                    CineFX.shock(s.p(1.0, 1.2, 0.0), s.way, 2.0F, 8, c(67, 3), c(67, 1));
                }
                break;
            case "ultimate":
                if (t == 5) {
                    aura(s.e, 67, 34, 1.1F);
                    sign(DAO, s.p(0.0, 0.06, 0.0), Y, 3.0F, 34, c(67, 1), 0.7F, 0.05F);
                }
                break;
            case "signature":
                if (t == 11) {
                    CineFX.shock(s.p(0.4, 1.5, 0.0), s.way, 2.2F, 8, c(67, 3), c(67, 1));
                }
        }
    }

    static void king(Strike.S s, String m, int t) {
        switch (m) {
            case "slash1":
            case "slash2":
                if (t == 1) {
                    draw(s, s.p(0.8, 1.4, 0.0), 0.6F, 3);
                }

                if (t == 8) {
                    Vec3 a = s.p(1.5, m.equals("slash1") ? 1.35 : 1.1, 0.0);
                    CineFX.shock(a, s.way, 1.4F, 8, c(68, 3), c(68, 1));
                    glass(a, s.way, 0.8F, 9, 68);
                    WangLens.ripple(a, 5.0F, 0.7F, 9);
                }
                break;
            case "slash3":
                if (t == 6) {
                    arc(s, 1.3, 0.2, 0.0, -80.0, 85.0, 1.6F, 2.7F, 12, 0.6F);
                }
                break;
            case "counter":
                if (t == 2) {
                    draw(s, s.p(0.8, 1.3, 0.0), 0.8F, 5);
                }

                if (t == 7) {
                    Vec3 a = s.p(1.3, 1.3, 0.0);
                    sign(DAO, a, s.way, 1.7F, 16, c(68, 1), 1.0F, 0.02F);
                    glass(a, s.way, 1.5F, 15, 68);
                    rift(s.p(2.2, 1.2, 0.0), s.side.add(0.0, 0.5, 0.0), 3.0F, 20, 68, 0.6F);
                    WangLens.ripple(a, 7.0F, 1.1F, 12);
                    WangLens.jolt(a, 0.9F);
                }
                break;
            case "dash":
                if (t == 2 && !s.own) {
                    glass(s.p(0.0, 1.0, 0.0), s.way, 1.4F, 14, 68);
                }
                break;
            case "wave":
                if (t == 4) {
                    draw(s, s.p(1.0, 1.4, 0.0), 1.0F, 5);
                }
                break;
            case "smash":
                if (t == 3) {
                    sign(DAO, s.p(0.0, 0.06, 0.0), Y, 2.4F, 18, c(68, 1), 0.8F, 0.06F);
                }
                break;
            case "signature":
                if (t == 1) {
                    Function<Float, Vec3> p = q -> s.e.getPosition(q).add(0.0, 1.1, 0.0);
                    sign(DAO, p, s.way, 1.9F, 22, c(68, 2), s.own ? 0.4F : 0.9F, -0.35F);
                    sign(TAIJI, p, s.way, 0.9F, 22, 16777215, s.own ? 0.3F : 0.8F, -0.5F);
                }
                break;
            case "ultimate":
                if (t == 2) {
                    aura(s.e, 68, 20, 1.1F);
                    draw(s, s.p(0.0, 1.4, 0.0), 1.6F, 11);
                    sign(DAO, s.p(0.0, 0.06, 0.0), Y, 5.0F, 60, c(68, 1), 0.9F, 0.03F);
                }
        }
    }

    static void rite(Strike.S s, int t) {
        int f = s.aim >= 63 && s.aim <= 68 ? s.aim : s.f;
        int at = Wang.REVEAL[f - 63];
        LivingEntity e = s.e;
        Vec3 here = s.at;
        float k = (float)t / (float)at;
        if (t == 1) {
            aura(e, f, at + 16, f == 63 ? 0.7F : 0.9F + (float)(f - 63) * 0.06F);
            if (f >= 66) {
                CineFX.dusk(f == 68 ? 0.62F : 0.46F, at + 18, IchigoFX.mix(0, c(f, 0), 0.8F));
            } else if (f != 63) {
                CineFX.dusk(0.26F, at + 8, IchigoFX.mix(0, c(f, 0), 0.6F));
            }

            WangLens.rim(0.55F, at + 6);
            if (f != 63) {
                WangLens.tint(c(f, 2), 0.35F, at + 10);
            }
        }

        if (t == 4 && !s.own) {
            CineFX.add(at + 8, (b, q) -> {
                Vec3 look = Vec3.directionFromRotation(e.getViewXRot(b.partial), Mth.rotLerp(b.partial, e.yHeadRotO, e.yHeadRot));
                Vec3 sd = new Vec3(-look.z, 0.0, look.x).normalize();
                Vec3 eye = e.getPosition(b.partial).add(look.scale(0.27)).add(0.0, (double)e.getBbHeight() * 0.895, 0.0);
                float ax = ease(q / 8.0F) * sat(((float)(at + 8) - q) / 6.0F);

                for (int ix = -1; ix <= 1; ix += 2) {
                    Vec3 px = eye.add(sd.scale((double)ix * 0.085));
                    b.board(CineFX.GLOW, px, 0.085F * ax, 0.0F, c(f, 3), ax);
                    b.board(CineFX.FLARE, px, 0.36F * ax, 0.0F, c(f, 1), ax * 0.8F);
                }
            });
        }

        if (t < at) {
            if (t % 6 == 3 && f != 63) {
                cracks(here, 1.6F + 3.2F * k, 40, f, 0.9F);
                WangLens.ripple(here.add(0.0, 1.0, 0.0), 4.0F + 6.0F * k, 0.45F + 0.5F * k, 14);
                WangLens.jolt(here, 0.35F + 0.7F * k);
            }

            if (t % 4 == 0) {
                stones(here, 2.2F + 4.0F * k, f == 63 ? 2 : 4 + (f - 63), at - t + 14, 0.003F + 0.003F * k);
            }

            if (t % 5 == 0 && f != 63) {
                ring(here.add(0.0, 0.1, 0.0), Y, 3.0F + 4.0F * k, 12, f);
            }
        }

        Function<Float, Vec3> body = px -> e.getPosition(px).add(0.0, 1.1, 0.0);
        switch (f) {
            case 63:
                if (t == 3) {
                    sign(DAO, body, s.way, 2.4F, 24, c(63, 1), 0.55F, 0.1F);
                    sign(TAIJI, px -> here.add(0.0, 0.07, 0.0), Y, 2.0F, 28, c(63, 1), 0.4F, 0.09F);
                }

                if (t < at && t % 2 == 0) {
                    draw(s, body.apply(1.0F), 0.9F, 6);
                }
                break;
            case 64:
                if (t == 2 && !s.own) {
                    CineFX.add(
                        at,
                        (b, q) -> {
                            for (int ix = 0; ix < 8; ix++) {
                                float gone = sat((q - 8.0F - (float)ix * 2.6F) / 7.0F);
                                double ax = (double)ix * 0.785 + (double)q * 0.03;
                                Vec3 d = new Vec3(Math.cos(ax), 0.0, Math.sin(ax));
                                paper(
                                    b,
                                    body.apply(b.partial)
                                        .add(d.scale(0.8 + (double)gone * 2.6))
                                        .add(0.0, Math.sin((double)ix * 2.2) * 0.5 + (double)gone * 0.9, 0.0),
                                    d,
                                    0.42F,
                                    gone * 5.0F,
                                    1.0F - gone
                                );
                            }
                        }
                    );
                }

                if (t % 5 == 0 && t < at) {
                    for (int i = 0; i < 2; i++) {
                        Vec3 a = here.add(r() * 0.6, (double)rnd() * 1.8, r() * 0.6);
                        arcs(a, a.add(CineFX.ball().scale(1.8)), 0.3F, 6, 64);
                    }
                }
                break;
            case 65:
                if (t == 5) {
                    CineFX.add(at - 3, (b, q) -> {
                        float u = ease(q / ((float)at - 6.0F));
                        Vec3 px = here.add(s.side.scale(0.7)).add(s.way.scale(0.5)).add(0.0, (double)(11.0F * (1.0F - u)) + 1.0, 0.0);
                        sword(b, px.add(0.0, 1.3, 0.0), px.add(0.0, -1.1, 0.0), 0.24F, 65, sat(q / 5.0F));
                        b.ribbon(CineFX.STREAK, px.add(0.0, 1.0, 0.0), px.add(0.0, 5.0, 0.0), 0.25F, 0.0F, c(65, 1), 0.7F, 0.0F);
                    });
                }

                if (t < at && t % 3 == 0) {
                    for (int i = 0; i < 3; i++) {
                        double a = (double)rnd() * 6.28;
                        CineFX.spark(
                            here.add(Math.cos(a) * 2.0, 0.1, Math.sin(a) * 2.0),
                            new Vec3(-Math.cos(a) * 0.09, 0.26, -Math.sin(a) * 0.09),
                            0.05F,
                            2.0F,
                            14,
                            c(65, 1),
                            0.0F
                        );
                    }
                }
                break;
            case 66:
                if (t % 3 == 0 && t < at) {
                    for (int i = 0; i < 2; i++) {
                        double a = (double)rnd() * 6.28;
                        double d = (double)(1.0F + 3.0F * k);
                        Vec3 p = CineFX.under(here.add(Math.cos(a) * d, 0.5, Math.sin(a) * d));
                        arcs(p, here.add(0.0, 0.5 + (double)rnd() * 1.4, 0.0), 0.42F, 6, 66);
                    }
                }

                if (t == 10 || t == 20) {
                    sphere(px -> here, 1.0F, 5.0F + (float)t * 0.12F, 12, c(66, 1), 0.7F, true);
                }
                break;
            case 67:
                if (t == 4) {
                    CineFX.add(
                        at + 14,
                        (b, q) -> {
                            for (int ix = 0; ix < 16; ix++) {
                                float u = ease((q - (float)ix * 0.9F) / 10.0F);
                                float out = sat(((float)(at + 14) - q) / 8.0F);
                                double ax = (double)ix * 0.3927 + (double)q * 0.05 * (double)u;
                                Vec3 d = new Vec3(Math.cos(ax), 0.0, Math.sin(ax));
                                Vec3 px = here.add(d.scale(2.1 + (double)(ix % 2) * 0.9))
                                    .add(0.0, -1.7 + (double)u * (2.4 + (double)(ix % 2) * 0.5), 0.0);
                                sword(b, px.add(0.0, -0.7, 0.0), px.add(d.scale(0.12)).add(0.0, 0.8, 0.0), 0.15F, 67, u * out);
                            }
                        }
                    );
                }
                break;
            default:
                if (t == 3) {
                    Vec3 up = here.add(0.0, 17.0, 0.0);
                    sign(DAO, up, Y, 17.0F, 62, c(68, 1), 1.0F, 0.012F);
                    sign(DAO, up.add(0.0, 1.4, 0.0), Y, 10.0F, 60, c(68, 2), 0.9F, -0.02F);
                    sign(TAIJI, up.add(0.0, 2.4, 0.0), Y, 5.0F, 58, 16777215, 0.8F, 0.03F);
                }

                if (t == 12 || t == 20 || t == 28) {
                    glass(here.add(r() * 2.6, 1.6 + (double)rnd() * 1.4, r() * 2.6), CineFX.ball().normalize(), 1.6F, 30, 68);
                }

                if (t == 16) {
                    WangLens.shatter(here.add(0.0, 1.2, 0.0), 0.5F, at - 16);
                }

                if (t == 6) {
                    WangLens.gray(0.6F, at - 6);
                }
        }

        if (t == at) {
            int far = f == 63 ? 5 : 7 + (f - 63);
            Vec3 heart = here.add(0.0, 1.1, 0.0);
            sphere(px -> here, 0.5F, (float)far, 16, c(f, 2), f == 63 ? 0.6F : 1.0F, true);
            ring(here.add(0.0, 0.12, 0.0), Y, (float)far * 1.15F, 18, f);
            dust(here, f == 63 ? 1.5F : 3.2F, f == 63 ? 8 : 26);
            WangLens.ripple(heart, (float)far * 1.6F, f == 63 ? 0.7F : 1.7F, 20);
            WangLens.jolt(here, f == 63 ? 0.6F : 1.6F + (float)(f - 63) * 0.25F);
            if (f != 63) {
                WangLens.ink(heart, c(f, 1), 2);
                cracks(here, 4.5F + (float)(f - 63) * 0.7F, 90, f, 1.0F);
                rubble(here, 2.5F, 14);
                column(here, 1.1F + (float)(f - 63) * 0.12F, 15.0F, 26, f, false);
                if (f == 64) {
                    for (int i = 0; i < 12; i++) {
                        leaf(heart, CineFX.ball().normalize().scale(0.22), 26);
                    }

                    sign(DAO, here.add(0.0, 0.09, 0.0), Y, 5.0F, 44, c(64, 1), 1.0F, 0.03F);
                }

                if (f == 65) {
                    jadeCross(heart, s.way);
                    sign(DAO, here.add(0.0, 0.09, 0.0), Y, 4.4F, 40, c(65, 1), 0.8F, 0.03F);
                }

                if (f == 66) {
                    for (int i = 0; i < 9; i++) {
                        double a = (double)i * 0.7;
                        arcs(heart, here.add(Math.cos(a) * 6.0, 0.2 + (double)(rnd() * 3.0F), Math.sin(a) * 6.0), 0.7F, 9, 66);
                    }
                }

                if (f == 67) {
                    CineFX.add(20, (b, q) -> {
                        for (int ix = 0; ix < 16; ix++) {
                            double ax = (double)ix * 0.3927;
                            Vec3 d = new Vec3(Math.cos(ax), 0.35, Math.sin(ax)).normalize();
                            Vec3 px = heart.add(d.scale((double)(1.0F + ease(q / 14.0F) * 9.0F)));
                            sword(b, px, px.add(d.scale(1.6)), 0.15F, 67, 1.0F - q / 20.0F);
                        }
                    });
                }

                if (f == 68) {
                    glass(heart, s.way, 5.0F, 26, 68);
                    WangLens.shatter(heart, 1.0F, 6);
                }
            }
        }
    }

    static void jadeCross(Vec3 at, Vec3 way) {
        rift(at, perp(way).add(0.0, 0.7, 0.0), 5.0F, 14, 65, 0.35F);
        rift(at, perp(way).add(0.0, -0.7, 0.0), 5.0F, 14, 65, 0.35F);
    }

    static void finish(Strike.S s, int t) {
        int f = s.f;
        if (t == 1) {
            WangLens.rim(0.5F, Wang.FINISH[f - 63] - 12);
            WangLens.lines(s.p(1.0, 1.0, 0.0), 0.35F, 5);
            aura(s.e, f, f == 63 ? 10 : 30, 1.0F);
        }

        switch (f) {
            case 63:
                if (t == 14 || t == 13 || t == 35) {
                    ghost(s.e, 63, 10, 0.6F);
                }

                if (t == 31) {
                    CineFX.dusk(0.3F, 26, 661026);
                }

                if (t == 37) {
                    sign(TAIJI, p -> s.e.getPosition(p).add(0.0, 2.6, 0.0), Y, 3.4F, 14, c(63, 2), 0.8F, 0.1F);
                }
                break;
            case 64:
                if (t < 36 && t % 4 == 2) {
                    arc(s, 1.3, 0.1, t % 8 == 2 ? 50.0 : -50.0, 90.0, -80.0, 1.0F, 1.8F, 9, 0.9F);
                }
                break;
            case 65:
                if (t == 14) {
                    draw(s, s.p(-0.2, 0.9, 0.0), 1.2F, 11);
                }
                break;
            case 66:
                if (t == 6 || t == 30) {
                    fist(s, s.p(1.4, 1.3, 0.0), s.way, 1.1F);
                }

                if (t == 11 || t == 34) {
                    fist(s, s.p(1.2, 1.0, 0.0), s.way.add(0.0, 0.5, 0.0).normalize(), 1.2F);
                }

                if (t == 16 || t == 38) {
                    fist(s, s.p(1.3, 1.4, 0.0), s.way, 1.3F);
                }

                if (t == 21) {
                    arc(s, 0.9, 0.5, 90.0, -85.0, 100.0, 1.0F, 3.2F, 13, 1.0F);
                }

                if (t == 22) {
                    fist(s, s.p(1.2, 2.0, 0.0), Y, 1.7F);
                }

                if (t == 45) {
                    arc(s, 1.8, 0.2, 90.0, 110.0, -60.0, 1.0F, 3.0F, 11, 1.0F);
                }

                if (t == 50) {
                    aura(s.e, 66, 30, 1.4F);
                }
                break;
            case 67:
                if (t == 5) {
                    fan(s, 1.2, 15.0, 95.0, -90.0, 3.4F, 10, 4);
                }

                if (t == 13) {
                    fan(s, 0.9, 88.0, -80.0, 100.0, 3.4F, 12, 6);
                }

                if (t == 26) {
                    aura(s.e, 67, 60, 1.1F);
                }
                break;
            default:
                if (t == 4) {
                    draw(s, s.p(0.6, 1.5, 0.0), 1.2F, 3);
                }
        }
    }

    static void event(Denji.Impact e) {
        if (!CineFX.capturing()) {
            LivingEntity a = who(e.actor());
            LivingEntity v = who(e.target());
            if (e.power() == 103 || e.power() == 102 || e.power() == 104) {
                time(e, a, v);
            }

            Vec3 at = e.position();
            Vec3 d = e.direction();
            if (!(MC.gameRenderer.getMainCamera().getPosition().distanceToSqr(at) > 16384.0)) {
                Client.View view = Client.VIEWS.get(e.actor());
                int f = view != null && Wang.live(view.form()) ? view.form() : 68;
                int n = e.seed();
                Vec3 way = d.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : d.normalize();
                switch (e.power()) {
                    case 100:
                        gone(at, f, a);
                        break;
                    case 101:
                        came(at, f, a);
                        if (f != 63 && f != 68) {
                            trail(at.subtract(d), at, f);
                        }
                    case 102:
                    case 103:
                    case 104:
                    default:
                        break;
                    case 105:
                        flick(at, way, f, n);
                        break;
                    case 106:
                        if ((n & 256) != 0) {
                            boomerang(a, d, n & 0xFF);
                        } else if ((n & 512) != 0) {
                            ride(a, n & 0xFF);
                        } else {
                            flung(v, d, f, n);
                        }
                        break;
                    case 107:
                        CineFX.shock(at, way, 3.2F, 9, 16777215, c(f, 1));
                        dust(at, 2.0F, 12);
                        rubble(at, 1.6F, 9);
                        WangLens.ripple(at, 7.0F, 1.1F, 10);
                        WangLens.jolt(at, 1.5F);
                        needles(at, way.scale(-1.0), 0.4, 0.3F, 12, f, 10);
                        break;
                    case 108:
                        crash(at, (float)n / 10.0F, f);
                        break;
                    case 109:
                        if (v != null) {
                            stuck(v, n);
                        }
                        break;
                    case 110:
                        blast(v != null && f == 64 && n < 12 ? mid(v, 1.0F) : at.add(0.0, v == null ? 0.4 : 0.0, 0.0), n, f);
                        break;
                    case 111:
                        bolt(at, d, n & 0xFF, n >> 8, a);
                        break;
                    case 112:
                        field(at, (float)d.x, n & 4095, n >> 12);
                        break;
                    case 113:
                        if (v != null) {
                            seek(at, v, n & 0xFF, n >> 8);
                        }
                        break;
                    case 114:
                        if (v != null) {
                            marked(v, f, n);
                        }
                        break;
                    case 115:
                        erupt(at, d, n, f, v);
                        break;
                    case 116:
                        LivingEntity o = who(n & 1073741823);
                        if (v != null && o != null) {
                            link(v, o, (n & 1073741824) != 0);
                        }
                        break;
                    case 117:
                        line(at, d, n, f);
                        break;
                    case 118:
                        palm(at, way, n & 0xFF, (float)(n >> 8 & 0xFF) / 10.0F, n >> 16 == 0 ? 63 : n >> 16);
                        break;
                    case 119:
                        stop(at, way, n);
                        break;
                    case 120:
                        CineFX.shock(at, way, 1.1F, 7, 16777215, c(f, 1));
                        sign(f == 64 ? DAO : TAIJI, at, way, 0.9F, 9, c(f, 2), 0.9F, 0.2F);
                        needles(at, way, 0.15, 0.6F, 9, f, 8);
                        WangLens.ripple(at, 3.0F, 0.7F, 8);
                        break;
                    case 121:
                        if (v != null) {
                            held(v, f, n);
                        }
                        break;
                    case 122:
                        cut(at, d, n >> 8, n & 0xFF, v);
                        break;
                    case 123:
                        if (v != null) {
                            float turn = (float)n * 0.7F;
                            Function<Float, Vec3> p = q -> mid(v, q);
                            CineFX.shock(p.apply(1.0F), CineFX.ball(), 0.9F, 8, 16777215, c(f, 1));
                            sign(
                                GLASS,
                                p,
                                new Vec3(Math.cos((double)turn), 0.4, Math.sin((double)turn)),
                                0.5F + 0.09F * (float)Math.min(8, n),
                                34,
                                c(f, 2),
                                0.7F,
                                0.0F
                            );
                        }
                        break;
                    case 124:
                        hole(at, n);
                        break;
                    case 125:
                        columnAt(at, (float)d.length(), n >> 8, n & 0xFF);
                        break;
                    case 126:
                        portal(at, way, n);
                        break;
                    case 127:
                        halt(at, (float)d.x, n);
                        break;
                    case 128:
                        resume(at, (float)d.x, n == 1);
                        break;
                    case 129:
                        rewind(a, v, at, d, n);
                        break;
                    case 130:
                        stamp(at, n & 0xFF, (float)(n >> 8) / 10.0F);
                        break;
                    case 131:
                        cage(v, at, n);
                        break;
                    case 132:
                        sky(at, n >> 8, n & 0xFF);
                        break;
                    case 133:
                        if (a != null) {
                            orbit(a, n & 0xFF, n >> 8);
                        }
                        break;
                    case 134:
                        if (v != null) {
                            burn(v, f, n);
                        }
                        break;
                    case 135:
                        if ((n & 256) != 0) {
                            WangLens.gray(1.0F, n & 0xFF);
                            WangLens.rim(0.9F, n & 0xFF);
                        } else {
                            crackRun(at, d, n == 1, f);
                        }
                        break;
                    case 136:
                        shield(at, way, n, a);
                        break;
                    case 137:
                        if (v != null) {
                            chains(v, n, 6);
                        }
                        break;
                    case 138:
                        if (a != null) {
                            ghost(a, 63, 12, 0.6F);
                            CineFX.add(
                                8,
                                (b, t) -> b.ribbon(
                                        CineFX.STREAK,
                                        at.add(way.scale(1.6)),
                                        at.subtract(way.scale(1.8)),
                                        0.05F,
                                        0.0F,
                                        16777215,
                                        1.0F - t / 8.0F,
                                        0.0F
                                    )
                            );
                            WangLens.ripple(at, 3.0F, 0.5F, 8);
                        }
                        break;
                    case 139:
                        twin(a, v, at, way, n);
                        break;
                    case 140:
                        giant(at, way, n >> 8, n & 0xFF, v);
                        break;
                    case 141:
                        if (n >> 8 == 1) {
                            river(at, v, d);
                        } else {
                            rush(at, d, n >> 8, n & 0xFF);
                        }
                        break;
                    case 142:
                        WangLens.shatter(at, 1.0F, n + 4);

                        for (int i = 0; i < 7; i++) {
                            Vec3 p = at.add(r() * 7.0, r() * 3.0, r() * 7.0);
                            glass(p, CineFX.ball().normalize(), 2.0F + rnd() * 3.0F, n + 12, 68);
                        }
                        break;
                    case 143:
                        three(at, n);
                        break;
                    case 144:
                        CineFX.shock(at, way, n == 3 ? 2.6F : 1.9F, 8, c(f, 3), c(f, 1));
                        sphere(px -> at, 0.2F, n == 1 ? 2.2F : 1.7F, 8, c(f, 2), 0.85F, false);
                        CineFX.cone(at, way, 1.6F, ink(f));
                        needles(at, way, 0.3, 0.7F, 16, f, 8);
                        WangLens.ripple(at, 5.0F, n >= 2 ? 1.2F : 0.9F, 10);
                        WangLens.jolt(at, n >= 2 ? 1.5F : 1.0F);
                        if (f == 66) {
                            for (int i = 0; i < 3; i++) {
                                arcs(at, at.add(way.scale(2.4)).add(CineFX.ball().scale(1.4)), 0.4F, 7, 66);
                            }
                        }

                        if (n == 3) {
                            WangLens.ink(at, c(f, 1), 1);
                        }
                        break;
                    case 145:
                        end(at, way, n & 15, (n & 16) != 0);
                }
            }
        }
    }

    static void struck(Denji.Impact e, int f) {
        Vec3 at = e.position();
        Vec3 way = e.direction();
        int p = e.power();
        float k = p >= 3 ? 1.35F : (p == 2 ? 1.0F : 0.72F);
        Vec3 look = at.subtract(MC.gameRenderer.getMainCamera().getPosition());
        switch (f) {
            case 63:
                CineFX.shock(at, way, 0.9F * k, 7, 16777215, c(63, 1));
                CineFX.flash(at, 0.22F * k, ink(63), 3);
                break;
            case 64:
                CineFX.add(8, (b, t) -> b.board(CineFX.FLARE, at, k * (0.5F + 0.05F * t), 0.6F, c(64, 2), 1.0F - t / 8.0F));

                for (int i = 0; (float)i < 2.0F + 2.0F * k; i++) {
                    leaf(at, CineFX.ball().scale(0.12), 9);
                }

                needles(at, way, 0.25, 0.2F, 7, 64, 7);
                break;
            case 65:
                CineFX.slash(at, look, 0.9F * k, p >= 3 ? 2 : 1, ink(65));
                needles(at, way, 0.18, 0.25F, 7, 65, 8);
                break;
            case 66:
                CineFX.shock(at, way, 1.2F * k, 7, c(66, 3), c(66, 1));
                needles(at, way, 0.4, 0.3F, (int)(12.0F * k), 66, 7);
                arcs(at, at.add(CineFX.ball().scale(1.1 * (double)k)), 0.25F, 5, 66);
                break;
            case 67:
                CineFX.slash(at, look, 0.8F * k, 2, ink(67));
                needles(at, way, 0.3, 0.2F, 11, 67, 10);
                break;
            default:
                glass(at, look.normalize(), 0.55F * k, 10, 68);
        }

        WangLens.jolt(at, 0.42F * k);
        if (p >= 3) {
            WangLens.ripple(at, 4.0F, 0.8F, 9);
            WangLens.lines(at, 0.5F, 3);
        }
    }

    static void time(Denji.Impact e, LivingEntity a, LivingEntity v) {
        long now = MC.level.getGameTime();
        int id = e.target();
        int n = e.seed();
        if (e.power() == 103) {
            Wang.STILL.remove(id);
            if (v != null) {
                Vec3 m = mid(v, 1.0F);
                CineFX.shock(m, Y, 1.6F, 8, 16777215, c(68, 1));
                if (n > 1) {
                    glass(m, m.subtract(MC.gameRenderer.getMainCamera().getPosition()).normalize(), 0.9F + 0.16F * (float)Math.min(10, n), 16, 68);
                    CineFX.slash(m, m.subtract(MC.gameRenderer.getMainCamera().getPosition()), 1.2F + 0.12F * (float)Math.min(10, n), Math.min(6, n), ink(68));
                    WangLens.jolt(m, 1.2F);
                    WangLens.ripple(m, 6.0F, 1.1F, 10);
                }
            }
        } else if (e.power() == 104) {
            Wang.LAZY.put(id, now + (long)n);
            if (v != null) {
                Function<Float, Vec3> p = q -> v.getPosition(q).add(0.0, 0.06, 0.0);
                sign(TAIJI, p, Y, 0.8F + v.getBbWidth() * 0.4F, n, c(68, 1), 0.6F, 0.02F);
            }
        } else {
            Wang.STILL.put(id, now + (long)n);
            if (v != null) {
                CineFX.add(n, (b, t) -> {
                    if (!v.isRemoved() && Wang.STILL.getOrDefault(id, 0L) > MC.level.getGameTime()) {
                        float in = ease(t / 4.0F);
                        Vec3 foot = v.getPosition(b.partial).add(0.0, 0.05, 0.0);
                        b.disc(DAO, foot, Y, (1.0F + v.getBbWidth() * 0.7F) * in, 0.4F, c(68, 1), 0.9F);
                        if (v != MC.getCameraEntity()) {
                            b.board(DAO, b.behind(mid(v, b.partial), 0.5), v.getBbHeight() * 0.85F * (1.5F - 0.5F * in), (float)id * 1.3F, c(68, 1), 0.8F * in);
                            b.board(GLASS, b.behind(mid(v, b.partial), 0.4), v.getBbHeight() * 0.62F, (float)id * 1.3F, c(68, 1), 0.5F * in);
                        }
                    }
                });
            }
        }
    }

    static void halt(Vec3 at, float range, int n) {
        sphere(px -> at.add(0.0, 1.0, 0.0), 0.6F, range, 16, c(68, 2), 1.0F, false);
        WangLens.ripple(at.add(0.0, 1.0, 0.0), range, 2.2F, 18);
        WangLens.jolt(at, 1.4F);
        Vec3 me = MC.gameRenderer.getMainCamera().getPosition();
        if (me.distanceTo(at) < (double)(range + 6.0F)) {
            WangLens.gray(1.0F, n);
            WangLens.ink(at.add(0.0, 1.0, 0.0), c(68, 1), 1);
        }

        stones(at, Math.min(13.0F, range * 0.55F), 22, n + 6, 0.0016F);
        sign(DAO, at.add(0.0, 0.08, 0.0), Y, 9.0F, n, c(68, 1), 0.8F, 0.004F);
        Vec3 up = at.add(0.0, 13.0, 0.0);
        sign(DAO, up, Y, 13.0F, n, c(68, 1), 0.7F, 0.006F);
        sign(TAIJI, up.add(0.0, 0.6, 0.0), Y, 6.0F, n, 16777215, 0.6F, -0.008F);

        for (int i = 0; i < CineFX.amount(40.0); i++) {
            Vec3 p = at.add(r() * 9.0, (double)(rnd() * 5.0F), r() * 9.0);
            float z = 0.03F + 0.05F * rnd();
            CineFX.add(n, (b, t) -> b.board(CineFX.GLOW, p, z, 0.0F, 16777215, ease(t / 6.0F) * sat(((float)n - t) / 4.0F) * 0.7F));
        }
    }

    static void resume(Vec3 at, float range, boolean end) {
        WangLens.thaw();
        sphere(p -> at.add(0.0, 1.0, 0.0), range, 0.5F, 7, c(68, 2), 1.0F, false);
        WangLens.ripple(at.add(0.0, 1.0, 0.0), range, end ? 3.0F : 2.0F, 16);
        WangLens.jolt(at, end ? 3.4F : 1.6F);
        ring(at.add(0.0, 0.2, 0.0), Y, range * 0.8F, 18, 68);
        if (end) {
            WangLens.ink(at, c(68, 1), 3);
            CineFX.dusk(0.0F, 1, 0);
        }
    }

    static void rewind(LivingEntity a, LivingEntity v, Vec3 at, Vec3 d, int n) {
        if (n > 0 && a != null) {
            WangLens.gray(0.75F, 9);
            WangLens.ripple(at.add(0.0, 1.0, 0.0), 9.0F, 1.6F, 14);
            ghost(a, 68, 22, 0.8F);
            Vec3 m = at.add(0.0, 1.1, 0.0);
            CineFX.add(
                14,
                (b, t) -> {
                    float k = 1.0F - t / 14.0F;

                    for (int i = 0; i < 3; i++) {
                        b.disc(
                            DAO,
                            m,
                            new Vec3(Math.sin((double)i * 2.1 + (double)t * 0.1), 0.4, Math.cos((double)i * 2.1 + (double)t * 0.1)),
                            (3.2F - (float)i * 0.6F) * (0.3F + k),
                            -t * (0.25F + (float)i * 0.1F),
                            c(68, 1 + i % 2),
                            k
                        );
                    }
                }
            );
        } else {
            if (v != null && d.lengthSqr() > 0.1) {
                Vec3 p = at.add(0.0, (double)v.getBbHeight() * 0.5, 0.0);
                Vec3 q = p.add(d);
                CineFX.add(14, (b, t) -> {
                    float u = ease(t / 9.0F);
                    b.ribbon(CineFX.STREAK, p.lerp(q, (double)u), p, 0.4F, 0.05F, c(68, 1), 1.0F - t / 14.0F, 0.0F);
                    b.ribbon(CineFX.STREAK, p.lerp(q, (double)u), p, 0.14F, 0.0F, 16777215, 1.0F - t / 14.0F, 0.0F);
                });
                ghost(v, 68, 14, 0.6F);
            }
        }
    }

    static void gone(Vec3 at, int f, LivingEntity a) {
        Vec3 m = at.add(0.0, 1.0, 0.0);
        if (a != null) {
            ghost(a, f, f == 63 ? 14 : 10, 0.7F);
        }

        switch (f) {
            case 63:
                CineFX.shock(at.add(0.0, 0.1, 0.0), Y, 1.3F, 8, 16777215, c(63, 1));
                dust(at, 0.7F, 5);
                break;
            case 64:
                for (int i = 0; i < 9; i++) {
                    leaf(m.add(CineFX.ball().scale(0.5)), CineFX.ball().scale(0.1), 18);
                }

                sign(TAIJI, at.add(0.0, 0.07, 0.0), Y, 1.1F, 14, c(64, 1), 0.9F, 0.2F);
                break;
            case 65:
                needles(m, Y, 0.2, 0.2F, 10, 65, 9);
                CineFX.shock(m, Y, 1.4F, 7, 16777215, c(65, 1));
                break;
            case 66:
            case 67:
            default:
                CineFX.shock(m, Y, 2.0F, 8, c(f, 3), c(f, 1));
                needles(m, Y, 0.3, 0.2F, 14, f, 9);
                break;
            case 68:
                glass(m, CineFX.ball().multiply(1.0, 0.3, 1.0).normalize(), 1.5F, 16, 68);
        }
    }

    static void came(Vec3 at, int f, LivingEntity a) {
        Vec3 m = at.add(0.0, 1.0, 0.0);
        if (f == 68) {
            glass(m, CineFX.ball().multiply(1.0, 0.3, 1.0).normalize(), 1.2F, 12, 68);
            WangLens.ripple(m, 5.0F, 1.0F, 10);
        } else {
            CineFX.shock(at.add(0.0, 0.12, 0.0), Y, f == 63 ? 1.1F : 2.0F, 8, 16777215, c(f, 1));
            if (f == 66) {
                cracks(at, 1.6F, 24, 66, 0.7F);
                WangLens.ripple(m, 5.0F, 0.9F, 9);
            }
        }
    }

    static void trail(Vec3 p0, Vec3 q0, int f) {
        Vec3 p = p0.add(0.0, 1.1, 0.0);
        Vec3 q = q0.add(0.0, 1.1, 0.0);
        if (!(p.distanceTo(q) > 40.0)) {
            CineFX.add(9, (b, t) -> {
                float a = 1.0F - t / 9.0F;
                b.ribbon(CineFX.STREAK, p.lerp(q, (double)sat(t / 9.0F)), q, 0.05F, 0.45F * a, c(f, 1), 0.0F, a);
                b.ribbon(CineFX.STREAK, p.lerp(q, (double)sat(t / 9.0F)), q, 0.01F, 0.14F * a, c(f, 3), 0.0F, a);
            });
        }
    }

    static void rush(Vec3 at, Vec3 d, int f, int n) {
        Vec3 q = at.add(d);

        for (int i = 0; i < 3; i++) {
            arcs(at, q, 0.5F + 0.3F * (float)i, n + i * 2, f);
        }

        CineFX.add(n + 3, (b, t) -> {
            float a = 1.0F - t / (float)(n + 3);
            b.ribbon(CineFX.STREAK, at, q, 0.1F, 0.8F * a, c(f, 1), a * 0.4F, a);
            if (f == 67) {
                Vec3 w = d.normalize();

                for (int ix = -2; ix <= 2; ix++) {
                    Vec3 o = perp(w).scale((double)ix * 0.4);
                    sword(b, q.add(o).subtract(w.scale(1.2)), q.add(o).add(w.scale(1.6 - (double)Math.abs(ix) * 0.4)), 0.13F, 67, a);
                }
            }
        });
        WangLens.ripple(q, 6.0F, 1.0F, 10);
    }

    static void flung(LivingEntity v, Vec3 d, int f, int n) {
        if (v != null) {
            Vec3 way = d.normalize();
            int[] k = new int[]{0};
            Vec3[] last = new Vec3[]{mid(v, 1.0F)};
            WangLens.jolt(last[0], 1.2F);
            CineFX.add(
                n + 2,
                (b, t) -> {
                    if (!v.isRemoved()) {
                        Vec3 m = mid(v, b.partial);
                        float a = sat(((float)(n + 2) - t) / 4.0F) * Math.min(1.0F, t / 2.0F);

                        for (int i = 0; i < 9; i++) {
                            double an = (double)i * 0.698 + (double)t * 0.12;
                            Vec3 x = perp(way);
                            Vec3 y = way.cross(x);
                            Vec3 o = x.scale(Math.cos(an))
                                .add(y.scale(Math.sin(an)))
                                .scale((double)v.getBbHeight() * (0.32 + 0.1 * (double)hash(i)));
                            b.ribbon(
                                CineFX.STREAK,
                                m.add(o),
                                m.add(o.scale(0.5)).subtract(way.scale(2.5 + (double)(3.0F * hash(i + 9)))),
                                0.05F,
                                0.0F,
                                c(f, i % 3 == 0 ? 3 : 1),
                                a * 0.8F,
                                0.0F
                            );
                        }

                        for (int i = 0; i < 3; i++) {
                            b.disc(
                                CineFX.RING,
                                m.add(way.scale(0.7 - (double)i * 0.55)),
                                way,
                                v.getBbHeight() * (0.38F + (float)i * 0.26F),
                                0.0F,
                                i == 0 ? 16777215 : c(f, 1),
                                a * (0.85F - (float)i * 0.22F)
                            );
                        }
                    }
                },
                () -> {
                    if (!v.isRemoved() && ++k[0] < n) {
                        Vec3 m = mid(v, 1.0F);
                        if (k[0] % 3 == 1) {
                            CineFX.shock(m, way, 2.0F, 9, 16777215, c(f, 1));
                        }

                        Vec3 g = CineFX.under(m);
                        if (m.y - g.y < 2.4 && m.y - g.y > 0.01) {
                            dust(g, 0.9F, 3);
                            if (k[0] % 2 == 0) {
                                rubble(g, 0.8F, 2);
                            }
                        }
                    }
                }
            );
        }
    }

    static void flick(Vec3 at, Vec3 way, int f, int n) {
        float k = n == 0 ? 0.6F : (n == 4 ? 0.8F : 1.0F + 0.35F * (float)n);
        Vec3 back = at.subtract(way.scale(0.5));
        CineFX.add(4, (b, t) -> {
            b.board(CineFX.FLARE, back, 0.9F * k * (1.0F - t / 4.0F), 0.4F, 16777215, 1.0F);
            b.board(CineFX.GLOW, back, 0.4F * k, 0.0F, c(f, 2), 1.0F - t / 4.0F);
        });

        for (int i = 0; i < (n >= 2 ? 4 : 2); i++) {
            int j = i;
            CineFX.add(
                8 + i * 2,
                (b, t) -> {
                    float q = ease(t / (8.0F + (float)j * 2.0F));
                    b.disc(
                        CineFX.RING,
                        back.add(way.scale((double)j * 1.1 * (double)q)),
                        way,
                        k * (0.4F + 1.5F * q) * (1.0F - (float)j * 0.14F),
                        0.0F,
                        j == 0 ? 16777215 : c(f, 1),
                        1.0F - t / (8.0F + (float)j * 2.0F)
                    );
                }
            );
        }

        needles(at, way, 0.16 * (double)k, 0.6F * k, (int)(8.0F * k), f, 7);
        WangLens.ripple(back, 4.0F + 3.0F * k, 0.6F + 0.5F * k, 10);
        WangLens.jolt(at, 0.6F * k);
        if (n >= 2 && n < 4) {
            sphere(p -> back, 0.2F, 2.6F * k, 9, c(f, 2), 0.9F, false);
            WangLens.lines(at, 0.7F, 4);
        }

        if (n == 3) {
            WangLens.ink(at, c(f, 1), 2);
        }
    }

    static void crash(Vec3 at, float r, int f) {
        float s = Math.max(1.0F, r);
        Vec3 g = at.add(0.0, 0.12, 0.0);
        cracks(at, s * 1.9F, (int)(40.0F + 6.0F * s), f, f == 63 ? 0.45F : 1.0F);
        ring(g, Y, s * 2.6F, 12 + (int)s, f);
        CineFX.shock(g.add(0.0, 0.3, 0.0), Y, s * 1.9F, 9 + (int)s, 16777215, c(f, 1));
        dust(at, s, (int)(9.0F + s * 5.0F));
        rubble(at, s, (int)(4.0 + (double)s * 3.4));
        WangLens.ripple(at.add(0.0, 0.6, 0.0), s * 3.4F, Math.min(2.6F, 0.5F + s * 0.28F), 12 + (int)s);
        WangLens.jolt(at, Math.min(4.2F, 0.7F + s * 0.42F));
        if (!(s < 2.4F)) {
            sphere(p -> at, 0.4F, s * 2.2F, 12 + (int)s, c(f, 2), 0.9F, true);
            if (!(s < 4.5F)) {
                column(at, s * 0.5F, s * 3.2F, 20, f, false);
                WangLens.ink(at.add(0.0, 1.0, 0.0), c(f, 1), 2);
                int col = CineFX.dust(CineFX.ground(at), at);

                for (int i = 0; i < CineFX.amount(30.0); i++) {
                    double a = (double)rnd() * 6.283;
                    double d = (double)s * (0.35 + 0.5 * (double)rnd());
                    CineFX.puff(
                        at.add(Math.cos(a) * d, 0.3, Math.sin(a) * d),
                        new Vec3(Math.cos(a) * 0.08, 0.25 + (double)rnd() * 0.45, Math.sin(a) * 0.08),
                        0.9F + s * 0.08F,
                        0.08F,
                        40 + CineFX.R.nextInt(24),
                        CineFX.dim(col, 0.85F + 0.2F * rnd()),
                        0.62F
                    );
                }

                stones(at, s * 1.2F, 18, 60, 0.0022F);

                for (int i = 1; i <= 2; i++) {
                    int w = i * 4;
                    int[] k = new int[]{0};
                    CineFX.add(w + 1, (b, t) -> {
                    }, () -> {
                        if (++k[0] == w) {
                            ring(g, Y, s * (2.6F + (float)w * 0.25F), 16, f);
                            WangLens.ripple(at, s * 4.0F, 0.9F, 16);
                            dust(at, s * 1.4F, 16);
                        }
                    });
                }
            }
        }
    }

    static void crackRun(Vec3 at, Vec3 d, boolean open, int f) {
        double far = d.length();
        Vec3 w = d.normalize();
        Vec3 side = perp(w);
        int life = 46;
        List<Vec3> p = new ArrayList<>();

        for (int i = 0; (double)i <= far * 1.4; i++) {
            p.add(
                CineFX.under(
                        at.add(w.scale((double)i / 1.4))
                            .add(side.scale(((double)hash(i * 3 + (int)at.x) - 0.5) * (open ? 1.1 : 0.6)))
                            .add(0.0, 1.2, 0.0)
                    )
                    .add(0.0, 0.05, 0.0)
            );
        }

        CineFX.add(
            life,
            (b, t) -> {
                int n = Math.min(p.size() - 1, (int)(t * 2.8F) + 1);
                float out = sat(((float)life - t) / 14.0F);
                float g = sat(1.0F - t / 26.0F);

                for (int i = 0; i < n; i++) {
                    Vec3 a = p.get(i);
                    Vec3 q = p.get(i + 1);
                    Vec3 h = side.scale((open ? 0.42 : 0.13) * (0.6 + 0.8 * (double)hash(i)));
                    b.solid(a.subtract(h), a.add(h), q.add(h.scale(0.8)), q.subtract(h.scale(0.8)), 328452, 0.92F * out);
                    b.plane(
                        CineFX.STREAK,
                        a.lerp(q, 0.5).add(0.0, 0.02, 0.0),
                        h.scale(2.6),
                        q.subtract(a).scale(0.55),
                        c(f, 1),
                        g * (open ? 1.0F : 0.7F)
                    );
                }
            }
        );
        int[] k = new int[]{0};
        CineFX.add((int)(far / 2.0) + 1, (b, t) -> {
        }, () -> {
            Vec3 q = p.get(Math.min(p.size() - 1, ++k[0] * 3));
            dust(q, open ? 1.6F : 0.8F, 5);
            rubble(q, open ? 1.6F : 0.8F, open ? 5 : 2);
            if (open) {
                for (int i = 0; i < CineFX.amount(3.0); i++) {
                    ember(q.add(r() * 0.4, 0.0, r() * 0.4), new Vec3(0.0, 0.16 + (double)rnd() * 0.2, 0.0), 0.5F, 0.03F, 14, c(f, 1), c(f, 0), 0.85F);
                }
            }
        });
    }

    static void erupt(Vec3 at, Vec3 d, int n, int f, LivingEntity v) {
        if (n != 3) {
            if (n >= 4) {
                Vec3 g = CineFX.under(at.add(0.0, 0.5, 0.0));
                CineFX.add(16, (b, t) -> {
                    float u = ease(t / 4.0F);
                    float out = sat((16.0F - t) / 6.0F);
                    int c0 = n == 4 ? 1 : 3;

                    for (int ix = 0; ix < c0; ix++) {
                        double ax = (double)ix * 2.09;
                        Vec3 q = g.add(Math.cos(ax) * (c0 == 1 ? 0.0 : 0.55), -2.0 + (double)u * 3.2, Math.sin(ax) * (c0 == 1 ? 0.0 : 0.55));
                        sword(b, q.add(0.0, -1.0, 0.0), q.add(0.0, 1.4, 0.0), 0.24F, f, out);
                    }
                });
                cracks(g, 1.7F, 26, f, 0.9F);
                dust(g, 1.0F, 6);
                rubble(g, 1.0F, 4);
                ring(g.add(0.0, 0.1, 0.0), Y, 2.0F, 9, f);
                WangLens.jolt(g, 0.8F);
            } else {
                dust(at, n == 2 ? 1.6F : 1.3F, 9);
                rubble(at, 2.0F, 8);
                cracks(at, 2.2F, 40, f, n == 1 ? 1.0F : 0.4F);
                CineFX.shock(at.add(0.0, 0.2, 0.0), Y, 2.6F, 9, 16777215, c(f, 1));
                column(at, 0.7F, 5.0F, 12, f, false);
                WangLens.jolt(at, 1.1F);
                WangLens.ripple(at.add(0.0, 0.8, 0.0), 5.0F, 0.9F, 10);
            }
        } else {
            float r = (float)d.x;
            ring(at.add(0.0, 0.15, 0.0), Y, r * 1.15F, 14, f);
            sphere(p -> at, 0.6F, r, 13, c(f, 1), 0.85F, true);

            for (int i = 0; i < 5; i++) {
                double a = (double)i * 1.257 + (double)r;
                arcs(at.add(0.0, 0.2, 0.0), at.add(Math.cos(a) * (double)r, 0.3 + (double)rnd(), Math.sin(a) * (double)r), 0.5F, 7, f);
            }
        }
    }

    static void stop(Vec3 at, Vec3 way, int n) {
        sign(TAIJI, at, way, 1.15F, 14, c(63, 2), 1.0F, 0.14F);
        sign(DAO, at.add(way.scale(0.05)), way, 1.9F, 12, c(63, 1), 0.6F, -0.08F);
        CineFX.shock(at, way, 3.2F, 10, 16777215, c(63, 1));
        CineFX.shock(at, way, 1.4F, 6, 16777215, 16777215);
        Vec3 x = perp(way);
        Vec3 y = way.cross(x);

        for (int i = 0; i < CineFX.amount(18.0); i++) {
            double a = (double)i * 0.35;
            Vec3 o = x.scale(Math.cos(a)).add(y.scale(Math.sin(a)));
            CineFX.spark(at.add(o.scale(0.2)), o.scale(0.5 + 0.3 * (double)rnd()), 0.03F, 3.0F, 8, i % 2 == 0 ? 16777215 : c(63, 1), 0.0F);
        }

        WangLens.ripple(at, 8.0F, 1.6F, 14);
        WangLens.jolt(at, 1.3F);
        if (n == 0) {
            WangLens.ink(at, c(63, 1), 2);
        }
    }

    static void shield(Vec3 at, Vec3 way, int n, LivingEntity a) {
        if (n == 63) {
            if (a != null && !own(a)) {
                CineFX.add(17, (b, t) -> {
                    b.board(CineFX.GLOW, at, 0.12F + 0.02F * Mth.sin(t), 0.0F, 16777215, 0.9F * sat((17.0F - t) / 3.0F));
                    b.disc(CineFX.RING, at, way, 0.25F + 0.5F * (t * 0.12F % 1.0F), 0.0F, c(63, 1), 0.7F * (1.0F - t * 0.12F % 1.0F));
                });
            }
        } else if (n != 1 && n != 64) {
            CineFX.shock(at, way, 1.6F, 7, 16777215, c(n, 1));
            needles(at, way, 0.4, 0.25F, 18, n, 9);
            CineFX.slash(at, way, 1.2F, 2, ink(n));
            WangLens.ripple(at, 5.0F, 0.9F, 9);
            WangLens.jolt(at, 0.9F);
        } else {
            Vec3 x = perp(way);
            CineFX.add(
                16,
                (b, t) -> {
                    float out = sat((16.0F - t) / 8.0F);

                    for (int i = -2; i <= 2; i++) {
                        for (int j = 0; j < 2; j++) {
                            paper(
                                b,
                                at.add(x.scale((double)i * 0.52))
                                    .add(0.0, (n == 1 ? 0.7 : -0.35) + (double)j * 0.9, 0.0)
                                    .add(way.scale(0.02 * (double)t)),
                                way,
                                0.44F,
                                0.0F,
                                ease((t + 1.0F - (float)Math.abs(i) * 0.6F) / 2.0F) * out
                            );
                        }
                    }
                }
            );
            sign(DAO, at.add(0.0, n == 1 ? 1.2 : 0.0, 0.0), way, 1.9F, 14, c(64, 1), 1.0F, 0.1F);
            CineFX.shock(at.add(0.0, n == 1 ? 1.2 : 0.0, 0.0), way, 2.6F, 9, c(64, 3), c(64, 1));
            WangLens.ripple(at, 6.0F, 1.2F, 11);
            WangLens.jolt(at, 1.1F);
        }
    }

    static void stuck(LivingEntity v, int n) {
        int id = v.getId();
        boolean fresh = !SLIPS.containsKey(id);
        SLIPS.put(id, n);
        CineFX.shock(mid(v, 1.0F), CineFX.ball(), 0.8F, 6, c(64, 3), c(64, 1));
        if (fresh) {
            int[] age = new int[]{0};
            slips(v, id, age);
        }
    }

    static void slips(LivingEntity v, int id, int[] age) {
        CineFX.add(
            200,
            (b, t) -> {
                Integer n = SLIPS.get(id);
                if (n != null && !v.isRemoved() && v.isAlive()) {
                    float w = v.getBbWidth() * 0.56F + 0.06F;
                    float yaw = Mth.rotLerp(b.partial, v.yBodyRotO, v.yBodyRot) * 0.01745F;

                    for (int i = 0; i < n; i++) {
                        double a = (double)yaw + (double)i * 2.4;
                        Vec3 d = new Vec3(Math.cos(a), 0.0, Math.sin(a));
                        paper(
                            b,
                            v.getPosition(b.partial).add(d.scale((double)w)).add(0.0, (double)v.getBbHeight() * (0.32 + 0.5 * (double)hash(i + 3)), 0.0),
                            d,
                            0.24F,
                            (hash(i) - 0.5F) * 0.9F,
                            1.0F
                        );
                        if ((t + (float)(i * 3)) % 12.0F < 4.0F) {
                            b.board(
                                CineFX.GLOW,
                                v.getPosition(b.partial)
                                    .add(d.scale((double)w + 0.03))
                                    .add(0.0, (double)v.getBbHeight() * (0.32 + 0.5 * (double)hash(i + 3)), 0.0),
                                0.17F,
                                0.0F,
                                c(64, 1),
                                0.7F
                            );
                        }
                    }
                }
            },
            () -> {
                if (++age[0] % 200 == 199) {
                    if (SLIPS.containsKey(id) && v.isAlive() && !v.isRemoved() && age[0] < 1200) {
                        slips(v, id, age);
                    } else {
                        SLIPS.remove(id);
                    }
                }
            }
        );
    }

    static void blast(Vec3 at, int n, int f) {
        LivingEntity near = null;
        float k = 0.8F + (float)n * 0.14F;
        if (f == 64) {
            for (LivingEntity l : MC.level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(1.6))) {
                SLIPS.remove(l.getId());
            }
        }

        if (n >= 12) {
            WangLens.hole(at, 1.4F, 7);
            WangLens.ink(at, c(f, 1), 3);
            sphere(p -> at, 7.0F, 0.3F, 5, c(f, 1), 1.0F, false);
            int[] w = new int[]{0};
            CineFX.add(6, (b, t) -> b.board(CineFX.GLOW, at, 2.4F * (1.0F - t / 6.0F), 0.0F, 16777215, 1.0F), () -> {
                if (++w[0] == 4) {
                    seal(at, 5.0F, f);
                    sphere(p -> at, 0.5F, (float)n * 0.45F, 14, c(f, 2), 1.0F, false);
                    CineFX.shock(at, Y, (float)n * 0.6F, 15, 16777215, c(f, 1));
                    needles(at, Y, 0.9, 0.3F, 40, f, 16);

                    for (int i = 0; i < 26; i++) {
                        leaf(at, CineFX.ball().normalize().scale(0.2 + 0.3 * (double)rnd()), 30);
                    }

                    WangLens.ripple(at, (float)n * 0.8F, 2.4F, 18);
                    WangLens.jolt(at, 3.0F);
                }
            });
        } else {
            seal(at, k, f);
            sphere(p -> at, 0.2F, 1.5F * k, 8, c(f, 2), 0.9F, false);
            CineFX.shock(at, CineFX.ball(), 2.0F * k, 8, c(f, 3), c(f, 1));
            needles(at, O, 0.45 * (double)k, 0.0F, (int)(12.0F * k), f, 9);
            if (f == 64) {
                for (int i = 0; i < 5; i++) {
                    leaf(at, CineFX.ball().scale(0.24), 13);
                }
            }

            WangLens.ripple(at, 3.5F * k, 0.7F * k, 9);
            WangLens.jolt(at, 0.7F * k);
        }
    }

    static void seal(Vec3 at, float k, int f) {
        float turn = rnd() * 6.0F;
        CineFX.add(11, (b, t) -> {
            float u = ease(t / 11.0F);
            float a = 1.0F - t / 11.0F;
            Vec3 n = at.subtract(b.eye).normalize();
            b.disc(DAO, at, n, k * (0.6F + 1.3F * u), turn + t * 0.09F, c(f, 1), a);
            b.disc(RIFT, at, n, k * (0.5F + 1.5F * u), turn, c(f, 2), a);
            b.board(CineFX.FLARE, at, k * 1.6F * a, turn, c(f, 3), a);
        });
    }

    static void marked(LivingEntity v, int f, int n) {
        Function<Float, Vec3> p = q -> v.getPosition(q).add(0.0, (double)v.getBbHeight() + 0.45, 0.0);
        CineFX.add(n, (b, t) -> {
            if (!v.isRemoved() && v.isAlive()) {
                float a = ease(t / 3.0F) * sat(((float)n - t) / 4.0F);
                b.board(f == 64 ? DAO : TAIJI, p.apply(b.partial), 0.28F, t * 0.06F, c(f, f == 64 ? 1 : 2), a);
            }
        });
        CineFX.shock(mid(v, 1.0F), CineFX.ball(), 0.8F, 7, 16777215, c(f, 1));
    }

    static void chain(CineFX.Brush b, Vec3 p, Vec3 q, float w, int f, float a, float run) {
        Vec3 d = q.subtract(p);
        int n = Mth.clamp((int)(d.length() / ((double)w * 2.6)), 2, 40);
        Vec3 u = d.scale(1.0 / (double)n);
        Vec3 x = perp(d.normalize());
        Vec3 y = d.normalize().cross(x);

        for (int i = 0; (float)i < (float)n * run; i++) {
            Vec3 m = p.add(u.scale((double)i + 0.5));
            Vec3 h = (i % 2 == 0 ? x : y).scale((double)w);
            b.plane(CineFX.RING, m, h, u.scale(0.72), 0 | c(f, 1), a);
            b.plane(CineFX.RING, m, h.scale(0.8), u.scale(0.62), c(f, 3), a * 0.6F);
        }

        b.ribbon(CineFX.STREAK, p, p.add(d.scale((double)run)), w * 0.6F, w * 0.6F, c(f, 1), a * 0.4F, a * 0.4F);
    }

    static void chains(LivingEntity v, int n, int count) {
        int seed = CineFX.R.nextInt(100);
        Vec3 g = v.position();
        CineFX.add(n, (b, t) -> {
            if (!v.isRemoved()) {
                float a = sat(((float)n - t) / 6.0F);

                for (int i = 0; i < count; i++) {
                    double an = (double)i * 6.283 / (double)count + (double)seed;
                    Vec3 p = g.add(Math.cos(an) * 2.8, i % 2 == 0 ? 0.05 : 3.0, Math.sin(an) * 2.8);
                    chain(b, p, mid(v, b.partial), 0.11F, 64, a, ease((t - (float)i * 0.4F) / 4.0F));
                    b.disc(TAIJI, p, mid(v, 1.0F).subtract(p), 0.4F, t * 0.1F, c(64, 1), a);
                }
            }
        });
    }

    static void link(LivingEntity v, LivingEntity o, boolean pulse) {
        if (pulse) {
            CineFX.add(
                7,
                (b, t) -> b.ribbon(
                        CineFX.STREAK, mid(v, b.partial), mid(o, b.partial), 0.3F * (1.0F - t / 7.0F), 0.3F * (1.0F - t / 7.0F), c(64, 2), 1.0F, 1.0F
                    )
            );
            blast(mid(v, 1.0F), 1, 64);
        } else {
            CineFX.add(170, (b, t) -> {
                if (!v.isRemoved() && !o.isRemoved() && v.isAlive() && o.isAlive()) {
                    float a = ease(t / 5.0F) * sat((170.0F - t) / 12.0F);
                    if (v != o) {
                        chain(b, mid(v, b.partial), mid(o, b.partial), 0.09F, 64, a * 0.75F, ease(t / 5.0F));
                    }

                    b.board(TAIJI, b.behind(mid(v, b.partial), -0.6), 0.26F, t * 0.08F, c(64, 1), a);
                }
            });
        }
    }

    static void stamp(Vec3 at, int wait, float r) {
        int life = wait + 26;
        CineFX.add(
            life,
            (b, t) -> {
                float u = sat(t / (float)wait);
                float y = (1.0F - u * u * u) * 9.0F;
                float a = ease(t / 4.0F) * sat(((float)life - t) / 12.0F);
                b.disc(DAO, at.add(0.0, 0.12 + (double)y, 0.0), Y, r, 0.4F, c(64, 1), a);
                b.disc(TAIJI, at.add(0.0, 0.14 + (double)y, 0.0), Y, r * 0.42F, 0.4F, c(64, 3), a);
                if (u < 1.0F) {
                    b.disc(CineFX.RING, at.add(0.0, 0.1, 0.0), Y, r * 0.96F, 0.0F, c(64, 1), 0.5F);

                    for (int i = 0; i < 4; i++) {
                        double q = (double)i * 1.571 + 0.785;
                        Vec3 e = new Vec3(Math.cos(q) * (double)r * 0.7, 0.0, Math.sin(q) * (double)r * 0.7);
                        b.ribbon(
                            CineFX.STREAK,
                            at.add(e).add(0.0, (double)y, 0.0),
                            at.add(e).add(0.0, (double)(y + 4.0F), 0.0),
                            0.2F,
                            0.0F,
                            c(64, 1),
                            a,
                            0.0F
                        );
                    }
                }
            }
        );
    }

    static void cage(LivingEntity v, Vec3 at, int n) {
        if ((n & 4096) != 0) {
            if (v != null) {
                int i = n >> 8 & 15;
                int life = Math.max(6, n & 0xFF);
                double an = (double)i * 0.785;
                Vec3 p = at.add(Math.cos(an) * 4.2, 0.4 + (double)(i % 2) * 2.6, Math.sin(an) * 4.2);
                CineFX.add(life, (b, t) -> {
                    Vec3 m = mid(v, b.partial);
                    Vec3 w = m.subtract(p).normalize();
                    float a = ease(t / 3.0F) * sat(((float)life - t) / 3.0F);
                    b.disc(DAO, p, w, 1.3F, t * 0.07F, c(64, 1), a);
                    b.disc(TAIJI, p.add(w.scale(0.05)), w, 0.55F, -t * 0.1F, c(64, 3), a);
                    chain(b, p, m, 0.15F, 64, a, ease(t / 3.0F));
                });
                CineFX.shock(p, mid(v, 1.0F).subtract(p), 2.0F, 8, c(64, 3), c(64, 1));
                WangLens.jolt(p, 0.8F);
                WangLens.ripple(mid(v, 1.0F), 4.0F, 0.7F, 8);
            }
        } else {
            CineFX.add(n, (b, t) -> {
                float in = ease(t / 7.0F);
                float out = sat(((float)n - t) / 4.0F);
                float r = 5.2F;
                float h = 5.0F * in;

                for (int ix = 0; ix < 8; ix++) {
                    double a = (double)ix * 0.7854 + 0.39;
                    double a2 = a + 0.7854;
                    Vec3 px = at.add(Math.cos(a) * (double)r, 0.0, Math.sin(a) * (double)r);
                    Vec3 q = at.add(Math.cos(a2) * (double)r, 0.0, Math.sin(a2) * (double)r);
                    Vec3 m = px.lerp(q, 0.5);
                    Vec3 w = at.subtract(m).normalize();
                    b.solid(px, q, q.add(0.0, (double)h, 0.0), px.add(0.0, (double)h, 0.0), c(64, 1), 0.09F * out);
                    b.ribbon(CineFX.STREAK, px, px.add(0.0, (double)h, 0.0), 0.13F, 0.13F, c(64, 1), out, out * 0.7F);
                    b.ribbon(CineFX.STREAK, px.add(0.0, (double)h, 0.0), q.add(0.0, (double)h, 0.0), 0.1F, 0.1F, c(64, 1), out, out);
                    b.disc(DAO, m.add(0.0, (double)h * 0.5, 0.0), w, 1.5F * in, t * 0.05F, c(64, 1), out);
                }

                b.disc(DAO, at.add(0.0, 0.09, 0.0), Y, r * 1.05F * in, t * 0.03F, c(64, 1), out);
                b.disc(TAIJI, at.add(0.0, (double)h, 0.0), Y, r * 0.6F * in, -t * 0.05F, c(64, 2), out * 0.8F);
            });
            WangLens.ripple(at.add(0.0, 1.0, 0.0), 10.0F, 1.1F, 16);
            WangLens.jolt(at, 1.2F);
        }
    }

    static void seek(Vec3 from, LivingEntity v, int n, int kind) {
        Vec3 bow = CineFX.ball().scale(kind == 0 ? 0.8 : 0.45 * Math.min(3.0, from.distanceTo(mid(v, 1.0F)) * 0.2));
        int f = kind != 0 && kind != 3 ? (kind == 1 ? 65 : 67) : (kind == 3 ? 67 : 64);
        int life = n + (kind == 3 ? 10 : 4);
        Function<Float, Vec3> path = u -> {
            Vec3 m = mid(v, 1.0F);
            double q = (double)Math.min(1.0F, u);
            q = q * q * (1.6 - 0.6 * q);
            return from.lerp(m, q).add(bow.scale(Math.sin(q * Math.PI)));
        };
        if (kind == 3) {
            LivingEntity[] var10000 = new LivingEntity[]{null};
            CineFX.add(life, (b, t) -> chain(b, from, path.apply(t / (float)n), 0.13F, 67, sat(((float)life - t) / 5.0F), 1.0F));
        } else {
            CineFX.add(life, (b, t) -> {
                float u = t / (float)n;
                float a = sat(((float)life - t) / 4.0F);
                Vec3 p = path.apply(u);
                Vec3 q = path.apply(Math.max(0.0F, u - 0.12F));
                Vec3 d = p.subtract(q);
                if (d.lengthSqr() < 1.0E-6) {
                    d = mid(v, b.partial).subtract(from);
                }

                d = d.normalize();
                if (kind == 0) {
                    paper(b, p, d.cross(Y).lengthSqr() < 0.01 ? Y : perp(d), 0.26F, t * 0.6F, a);
                } else {
                    sword(b, p.subtract(d.scale(1.0)), p.add(d.scale(0.5)), kind == 1 ? 0.15F : 0.12F, f, a);
                }

                Vec3 z = path.apply(Math.max(0.0F, u - 0.35F));
                b.ribbon(CineFX.STREAK, p, z, kind == 0 ? 0.06F : 0.13F, 0.0F, c(f, 1), a * 0.85F, 0.0F);
                b.ribbon(CineFX.STREAK, p, z, 0.035F, 0.0F, c(f, 3), a, 0.0F);
            });
        }
    }

    static void orbit(LivingEntity e, int n, int kind) {
        int id = e.getId();
        int mine = ORBITS.merge(id, 1, Integer::sum);
        if (n != 0) {
            boolean me = own(e);
            if (kind != 1 && kind != 2) {
                ring(e.position().add(0.0, 0.8, 0.0), Y, 2.6F, 10, kind);
            }

            CineFX.add(
                n,
                (b, t) -> {
                    if (!e.isRemoved() && (kind == 1 || ORBITS.getOrDefault(id, 0) == mine)) {
                        float a = ease(t / 5.0F) * sat(((float)n - t) / 6.0F) * (me ? 0.6F : 1.0F);
                        Vec3 at = e.getPosition(b.partial).add(0.0, 1.05, 0.0);
                        switch (kind) {
                            case 2: {
                                Vec3 w = Vec3.directionFromRotation(0.0F, e.getViewYRot(b.partial));
                                Vec3 sd = new Vec3(-w.z, 0.0, w.x);

                                for (int i = 0; i < 8; i++) {
                                    double q = (double)i * 0.785;
                                    Vec3 px = at.add(sd.scale(Math.cos(q) * 1.9)).add(0.0, 0.55 + Math.sin(q) * 1.9, 0.0);
                                    sword(b, px.subtract(w.scale(0.7)), px.add(w.scale(0.8)), 0.13F, 67, a);
                                }

                                b.disc(DAO, at.add(0.0, 0.55, 0.0), w, 2.3F, t * 0.08F, c(67, 1), a * 0.7F);
                                break;
                            }
                            case 64:
                                for (int i = 0; i < 6; i++) {
                                    double q = (double)i * 1.047 + (double)t * 0.09;
                                    Vec3 d = new Vec3(Math.cos(q), 0.0, Math.sin(q));
                                    paper(
                                        b,
                                        at.add(d.scale(1.35)).add(0.0, 0.12 * Math.sin((double)t * 0.12 + (double)i), 0.0),
                                        d,
                                        0.42F,
                                        0.1F * Mth.sin(t * 0.1F + (float)i),
                                        a
                                    );
                                }

                                b.disc(DAO, at.add(0.0, -0.98, 0.0), Y, 1.7F, t * 0.05F, c(64, 1), a * 0.8F);
                                break;
                            case 65:
                                for (int i = 0; i < 3; i++) {
                                    double q = (double)i * 2.094 + (double)t * 0.34;
                                    Vec3 d = new Vec3(Math.cos(q), 0.0, Math.sin(q));
                                    Vec3 k = new Vec3(-Math.sin(q), 0.0, Math.cos(q));
                                    Vec3 px = at.add(d.scale(1.9)).add(0.0, 0.2 * Math.sin((double)t * 0.2 + (double)(i * 2)), 0.0);
                                    sword(b, px.subtract(k.scale(0.9)), px.add(k.scale(0.75)), 0.15F, 65, a);
                                    Vec3 z = at.add(new Vec3(Math.cos(q - 0.9), 0.0, Math.sin(q - 0.9)).scale(1.9));
                                    b.ribbon(CineFX.STREAK, px, z, 0.1F, 0.0F, c(65, 1), a * 0.8F, 0.0F);
                                }
                                break;
                            case 67:
                                for (int i = 0; i < 8; i++) {
                                    double q = (double)i * 0.785 + (double)t * 0.26 * (double)(i % 2 == 0 ? 1 : -1);
                                    Vec3 d = new Vec3(Math.cos(q), 0.0, Math.sin(q));
                                    Vec3 px = at.add(d.scale(i % 2 == 0 ? 1.7 : 2.3)).add(0.0, i % 2 == 0 ? 0.25 : -0.2, 0.0);
                                    sword(b, px.add(0.0, -0.75, 0.0), px.add(d.scale(0.1)).add(0.0, 0.8, 0.0), 0.12F, 67, a);
                                }

                                sleeve(b, at.add(0.0, -1.1, 0.0), 2.2F, 2.5F, 2.2F, -t * 0.09F, c(67, 1), a * 0.35F, false);
                                break;
                            default: {
                                Vec3 w = Vec3.directionFromRotation(0.0F, e.getViewYRot(b.partial));
                                Vec3 sd = new Vec3(-w.z, 0.0, w.x);
                                Vec3 p = at.add(sd.scale(1.1)).add(0.0, 1.2 + 0.12 * Math.sin((double)t * 0.13), 0.0);
                                sword(
                                    b, p.subtract(w.scale(0.7)), p.add(w.scale(0.8)), 0.16F, 65, a * (t % 11.0F < 7.0F && t > 11.0F ? 0.35F : 1.0F)
                                );
                            }
                        }
                    }
                }
            );
        }
    }

    static void boomerang(LivingEntity e, Vec3 d, int n) {
        if (e != null) {
            Vec3 w = d.normalize();
            double far = d.length();
            CineFX.add(n, (b, t) -> {
                float u = t < (float)n / 2.0F ? ease(t / ((float)n / 2.0F)) : 1.0F - (t - (float)n / 2.0F) / ((float)n / 2.0F);
                Vec3 p = e.getPosition(b.partial).add(0.0, 1.15, 0.0).add(w.scale(0.6 + (double)u * far));
                Vec3 sd = perp(w);
                double q = (double)t * 1.35;
                Vec3 k = w.scale(Math.cos(q)).add(sd.scale(Math.sin(q)));
                sword(b, p.subtract(k.scale(0.95)), p.add(k.scale(0.95)), 0.17F, 65, 1.0F);
                b.disc(BRUSH, p, Y, 0.01F, 0.0F, 0, 0.0F);
                b.disc(CineFX.RING, p, Y, 1.15F, 0.0F, c(65, 1), 0.7F);
                b.disc(SPIRAL, p, Y, 1.1F, (float)(-q), c(65, 2), 0.55F);
            });
        }
    }

    static void ride(LivingEntity e, int n) {
        if (e != null) {
            int[] k = new int[]{0};
            CineFX.add(
                n,
                (b, t) -> {
                    Client.View w = Client.VIEWS.get(e.getId());
                    if (!e.isRemoved() && w != null && w.packet().move() == Denji.Move.DASH) {
                        Vec3 look = e.getViewVector(b.partial);
                        Vec3 d = new Vec3(look.x, Mth.clamp(look.y, -0.6, 0.6), look.z).normalize();
                        Vec3 p = e.getPosition(b.partial).add(0.0, -0.1, 0.0);
                        sword(b, p.subtract(d.scale(1.6)), p.add(d.scale(1.75)), 0.34F, 67, 1.0F);

                        for (int i = -1; i <= 1; i++) {
                            b.ribbon(
                                CineFX.STREAK,
                                p.subtract(d.scale(1.2)).add(perp(d).scale((double)i * 0.2)),
                                p.subtract(d.scale(5.5 - (double)Math.abs(i))).add(perp(d).scale((double)i * 0.5)),
                                0.17F,
                                0.0F,
                                c(67, i == 0 ? 3 : 1),
                                0.85F,
                                0.0F
                            );
                        }
                    }
                },
                () -> {
                    Client.View w = Client.VIEWS.get(e.getId());
                    if (++k[0] < n && w != null && w.packet().move() == Denji.Move.DASH) {
                        Vec3 g = CineFX.under(e.position());
                        if (e.getY() - g.y < 2.5) {
                            dust(g, 0.7F, 2);
                        }

                        for (int i = 0; i < CineFX.amount(2.0); i++) {
                            ember(e.position().add(r() * 0.3, -0.1, r() * 0.3), CineFX.ball().scale(0.04), 0.3F, 0.02F, 12, c(67, 1), c(67, 0), 0.8F);
                        }

                        if (k[0] % 5 == 1) {
                            CineFX.shock(
                                e.position().add(0.0, 0.6, 0.0),
                                e.getDeltaMovement().lengthSqr() < 0.01 ? e.getViewVector(1.0F) : e.getDeltaMovement(),
                                1.6F,
                                8,
                                c(67, 3),
                                c(67, 1)
                            );
                        }
                    }
                }
            );
        }
    }

    static void giant(Vec3 at, Vec3 way, int f, int n, LivingEntity v) {
        if (n == 3) {
            CineFX.add(30, (b, t) -> {
                Vec3 g = v != null && !v.isRemoved() ? v.getPosition(b.partial) : at;
                float u = sat((t - 13.0F) / 3.0F);
                float in = ease(t / 10.0F);
                float a = sat((30.0F - t) / 8.0F);
                double y = (double)Mth.lerp(u * u, 15.0F, 1.5F);
                sword(b, g.add(0.0, y + (double)(13.0F * in), 0.0), g.add(0.0, y - 1.5, 0.0), 2.6F, 67, a);

                for (int i = 0; i < 28; i++) {
                    double q = (double)i * 2.4 + (double)t * 0.12;
                    double r = (double)((1.0F - in) * 9.0F) + 1.7;
                    Vec3 p = g.add(Math.cos(q) * r, y + (double)(i % 14) * 0.95 * (double)in, Math.sin(q) * r);
                    sword(b, p.add(0.0, 0.8, 0.0), p.add(0.0, -0.8, 0.0), 0.13F, 67, a);
                }
            });
        } else {
            int wait = n == 2 ? 7 : 4;
            if (f == 65 && n != 2) {
                Vec3 s = way.normalize();
                Vec3 w = Y.cross(s).normalize();
                CineFX.add(13, (b, t) -> {
                    float u = ease(t / ((float)wait + 3.0F));
                    float a = sat((13.0F - t) / 5.0F);
                    double an = Mth.lerp((double)u, -1.5, 1.5);
                    Vec3 hub = at.subtract(w.scale(5.0)).add(0.0, 1.4, 0.0);
                    Vec3 d = w.scale(Math.cos(an)).add(s.scale(Math.sin(an)));
                    sword(b, hub.add(d.scale(0.6)), hub.add(d.scale(10.0)), 0.95F, 65, a);
                });
                sweep(at.subtract(w.scale(5.0)).add(0.0, 1.4, 0.0), w, s, -1.4, 1.4, 6.0F, 10.0F, 14, 267534, c(65, 1), 16777215, 0.9F);
                int[] k = new int[]{0};
                CineFX.add(5, (b, t) -> {
                }, () -> {
                    if (++k[0] == 4) {
                        WangLens.jolt(at, 1.4F);
                        WangLens.ripple(at.add(0.0, 1.0, 0.0), 8.0F, 1.0F, 11);
                        dust(at, 2.4F, 12);
                    }
                });
            } else {
                CineFX.add(
                    wait + 30,
                    (b, t) -> {
                        float u = sat(t / (float)wait);
                        float a = Math.min(1.0F, t / 2.0F) * sat(((float)(wait + 30) - t) / 12.0F);
                        double y = (double)((1.0F - u * u) * 13.0F);
                        sword(b, at.add(0.0, y + 9.0, 0.0), at.add(0.0, y - 1.6, 0.0), 1.15F, f, a);
                        if (u < 1.0F) {
                            for (int i = 0; i < 4; i++) {
                                b.ribbon(
                                    CineFX.STREAK,
                                    at.add(Math.cos((double)i * 1.57) * 0.6, y + 2.0, Math.sin((double)i * 1.57) * 0.6),
                                    at.add(Math.cos((double)i * 1.57) * 0.6, y + 14.0, Math.sin((double)i * 1.57) * 0.6),
                                    0.3F,
                                    0.0F,
                                    c(f, 1),
                                    0.7F,
                                    0.0F
                                );
                            }
                        }
                    }
                );
                sign(DAO, at.add(0.0, 0.08, 0.0), Y, 4.4F, wait + 24, c(f, 1), 0.9F, 0.05F);
            }
        }
    }

    static void river(Vec3 at, LivingEntity v, Vec3 d) {
        if (v != null) {
            int seed = CineFX.R.nextInt(900);
            Vec3 side = perp(d.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : d.multiply(1.0, 0.0, 1.0).normalize());
            Vec3 bow = side.scale((double)((seed % 2 == 0 ? 1 : -1) * 7)).add(0.0, 3.0, 0.0);
            CineFX.add(
                16,
                (b, t) -> {
                    Vec3 m = mid(v, b.partial);

                    for (int i = 0; i < 26; i++) {
                        float u = (t - (float)i * 0.28F) / 5.0F;
                        if (!(u <= 0.0F) && !(u >= 1.5F)) {
                            float q = Math.min(1.25F, u);
                            Vec3 o = new Vec3((double)hash(seed + i) - 0.5, (double)hash(seed + i + 60) - 0.5, (double)hash(seed + i + 120) - 0.5)
                                .scale(2.4 * (1.0 - 0.7 * (double)Math.min(1.0F, q)));
                            Vec3 p = at.lerp(m, (double)q).add(bow.scale(Math.sin((double)Math.min(1.0F, q) * Math.PI))).add(o);
                            Vec3 z = at.lerp(m, (double)q - 0.07).add(bow.scale(Math.sin(Math.min(1.0, (double)q - 0.07) * Math.PI))).add(o);
                            Vec3 w = p.subtract(z).normalize();
                            sword(b, p.subtract(w.scale(0.8)), p.add(w.scale(0.7)), 0.12F, 67, sat((1.5F - u) * 3.0F));
                            if (i % 2 == 0) {
                                b.ribbon(CineFX.STREAK, p, p.subtract(w.scale(3.2)), 0.12F, 0.0F, c(67, 1), 0.7F, 0.0F);
                            }
                        }
                    }
                }
            );
        }
    }

    static void rainOf(Vec3 at, float r, int n) {
        sign(DAO, at.add(0.0, 14.0, 0.0), Y, r * 1.25F, n + 8, c(67, 1), 1.0F, 0.03F);
        sign(DAO, at.add(0.0, 0.09, 0.0), Y, r, n + 6, c(67, 1), 0.6F, -0.02F);
        int[] k = new int[]{0};
        CineFX.add(n, (b, t) -> {
        }, () -> {
            if (++k[0] < n - 1) {
                if (k[0] % 6 == 0) {
                    WangLens.jolt(at, 0.6F);
                }

                for (int i = 0; i < Math.max(2, CineFX.amount(6.0)); i++) {
                    double a = (double)rnd() * 6.283;
                    double d = (double)r * Math.sqrt((double)rnd());
                    Vec3 g = CineFX.under(at.add(Math.cos(a) * d, 2.4, Math.sin(a) * d));
                    Vec3 w = new Vec3(0.12, -1.0, 0.05).normalize();
                    CineFX.add(24, (b, t) -> {
                        float u = sat(t / 4.0F);
                        float out = sat((24.0F - t) / 8.0F);
                        Vec3 p = g.subtract(w.scale((double)(14.0F * (1.0F - u)) + 0.3));
                        sword(b, p.subtract(w.scale(1.5)), p.add(w.scale(0.1)), 0.13F, 67, out);
                        if (u < 1.0F) {
                            b.ribbon(CineFX.STREAK, p, p.subtract(w.scale(5.0)), 0.14F, 0.0F, c(67, 1), 0.8F, 0.0F);
                        } else if (t < 9.0F) {
                            b.disc(CineFX.RING, g.add(0.0, 0.06, 0.0), Y, 0.25F * (t - 3.0F), 0.0F, c(67, 1), 1.0F - (t - 4.0F) / 5.0F);
                        }
                    });
                }
            }
        });
    }

    static void line(Vec3 at, Vec3 d, int n, int f) {
        int kind = n & 0xFF;
        int wait = n >> 8;
        if (kind == 2) {
            crackRun(at.subtract(0.0, 0.2, 0.0), d, false, f);
            Vec3 w = d.normalize();
            CineFX.add(14, (b, t) -> {
                float u = ease(t / 4.0F);
                float a = 1.0F - t / 14.0F;
                Vec3 qx = at.add(d.scale((double)u));
                Vec3 h = new Vec3(0.0, 3.2 * (double)a, 0.0);
                b.solid(at, qx, qx.add(h.scale(0.4)), at.add(h), c(65, 1), 0.28F * a);
                b.ribbon(CineFX.STREAK, at.add(h), qx.add(h.scale(0.4)), 0.12F, 0.12F, 16777215, a, a);
                b.ribbon(CineFX.STREAK, at, qx, 0.5F, 0.3F, c(65, 1), a, a);
            });
            WangLens.jolt(at, 1.6F);
            WangLens.ripple(at.add(d.scale(0.4)), 9.0F, 1.0F, 12);
        } else {
            Vec3 q = at.add(d);
            if (kind == 3) {
                CineFX.add(10, (b, t) -> {
                    float a = 1.0F - t / 10.0F;
                    b.ribbon(CineFX.STREAK, at, q, 0.35F * a, 0.02F, c(65, 1), a, a);
                    b.ribbon(CineFX.STREAK, at, q, 0.1F * a, 0.01F, 16777215, a, a);
                    Vec3 w = d.normalize();

                    for (int i = 0; i < 3; i++) {
                        b.disc(CineFX.RING, at.add(d.scale(0.25 + (double)i * 0.25)), w, 0.3F + 0.09F * t, 0.0F, c(65, 2), a * 0.7F);
                    }
                });
            } else {
                boolean end = kind == 1;
                int life = wait + (end ? 26 : 12);
                CineFX.add(life, (b, t) -> {
                    float in = ease(t / 2.0F);
                    if (t < (float)wait) {
                        float g = 0.7F + 0.3F * Mth.sin(t * 1.3F);
                        b.ribbon(CineFX.STREAK, at, at.add(d.scale((double)in)), 0.035F, 0.035F, c(65, 1), g, g);
                        b.ribbon(CineFX.STREAK, at, at.add(d.scale((double)in)), 0.012F, 0.012F, 16777215, 1.0F, 1.0F);
                    } else {
                        float u = (t - (float)wait) / (float)(life - wait);
                        float o = (float)Math.sin(Math.min(1.0, (double)u * 1.6 + 0.12) * Math.PI) * (end ? 0.75F : 0.13F);
                        float a = 1.0F - u * u;
                        Vec3 up = new Vec3(0.0, 1.0, 0.0).add(perp(d.normalize()).scale(0.35)).normalize().scale((double)o);
                        Vec3 m = at.add(d.scale(0.5));

                        for (int l = 0; l < 3; l++) {
                            float s = l == 0 ? 3.0F : (l == 1 ? 1.5F : 1.0F);
                            Vec3 h = up.scale((double)s);
                            b.solid(at, m.add(h), q, m.subtract(h), l == 0 ? c(65, 1) : (l == 1 ? 15269878 : 133126), l == 0 ? 0.35F * a : a);
                        }

                        b.ribbon(CineFX.STREAK, m, at, o * 2.4F + 0.05F, 0.0F, c(65, 1), a, a * 0.4F);
                        b.ribbon(CineFX.STREAK, m, q, o * 2.4F + 0.05F, 0.0F, c(65, 1), a, a * 0.4F);
                    }
                });
                int[] k = new int[]{0};
                CineFX.add(
                    wait + 1,
                    (b, t) -> {
                    },
                    () -> {
                        if (++k[0] == wait) {
                            Vec3 m = at.add(d.scale(0.5));

                            for (int i = 0; i < CineFX.amount(end ? 60.0 : 14.0); i++) {
                                CineFX.spark(
                                    at.add(d.scale((double)rnd())),
                                    new Vec3(r() * 0.12, 0.1 + (double)rnd() * 0.4, r() * 0.12),
                                    0.05F,
                                    2.2F,
                                    14,
                                    c(65, i % 2 == 0 ? 1 : 3),
                                    0.012F
                                );
                            }

                            WangLens.ripple(m, end ? 18.0F : 6.0F, end ? 2.6F : 0.9F, end ? 18 : 10);
                            WangLens.jolt(m, end ? 3.2F : 0.9F);
                            if (end) {
                                WangLens.thaw();
                                WangLens.ink(m, c(65, 1), 3);
                                crackRun(CineFX.under(at), d, true, 65);

                                for (int i = 1; i < 5; i++) {
                                    dust(CineFX.under(at.add(d.scale((double)i * 0.2))), 3.0F, 12);
                                }

                                rubble(CineFX.under(m), 4.0F, 20);
                            }
                        }
                    }
                );
            }
        }
    }

    static void bolt(Vec3 at, Vec3 d, int n, int kind, LivingEntity a) {
        Vec3 w = d.normalize();
        Vec3 x = perp(w);
        Vec3 y = w.cross(x);
        int life = n + 1;
        stopSeen++;
        int id = stopSeen;
        BOLTS.put(id, new Vec3[]{at, d});
        CineFX.add(
            life,
            (b, t) -> {
                if (BOLTS.containsKey(id)) {
                    Vec3 p = at.add(d.scale((double)t));
                    float in = ease(t / 2.0F);
                    switch (kind) {
                        case 0:
                            for (int i = 0; i < 5; i++) {
                                b.disc(
                                    CineFX.RING,
                                    p.subtract(w.scale((double)i * 0.5)),
                                    w,
                                    in * (0.45F + 0.2F * (float)i),
                                    t + (float)i,
                                    i == 0 ? 16777215 : c(63, 1),
                                    0.85F - (float)i * 0.15F
                                );
                            }

                            b.disc(SPIRAL, p.subtract(w.scale(0.4)), w, 0.95F * in, -t * 0.9F, c(63, 2), 0.7F);

                            for (int i = 0; i < 6; i++) {
                                double q = (double)i * 1.047 + (double)t * 0.7;
                                Vec3 o = x.scale(Math.cos(q)).add(y.scale(Math.sin(q))).scale(0.75);
                                b.ribbon(CineFX.STREAK, p.add(o.scale(0.5)), p.add(o).subtract(w.scale(3.0)), 0.05F, 0.0F, 16777215, 0.6F, 0.0F);
                            }
                            break;
                        case 1:
                            b.disc(DAO, p, w, 1.15F * in, t * 0.22F, c(64, 1), 1.0F);
                            b.disc(TAIJI, p.add(w.scale(0.05)), w, 0.5F * in, -t * 0.3F, c(64, 3), 1.0F);
                            paper(b, p.add(w.scale(0.1)), w, 0.42F, 0.0F, 1.0F);

                            for (int i = 0; i < 4; i++) {
                                double q = (double)i * 1.571 + (double)t * 0.3;
                                Vec3 o = x.scale(Math.cos(q)).add(y.scale(Math.sin(q)));
                                b.ribbon(CineFX.STREAK, p.add(o), p.add(o.scale(0.6)).subtract(w.scale(3.0)), 0.09F, 0.0F, c(64, 1), 0.8F, 0.0F);
                            }
                            break;
                        case 2:
                        case 3:
                            int f = kind == 2 ? 65 : 67;
                            float r = kind == 2 ? 2.7F : 3.4F;
                            Vec3 o = p.subtract(w.scale((double)r * 0.75));

                            for (int l = 0; l < 3; l++) {
                                Vec3 lo = null;
                                Vec3 li = null;

                                for (int i = 0; i <= 16; i++) {
                                    double q = ((double)i / 8.0 - 1.0) * 1.25;
                                    double th = (l == 0 ? 0.42 : (l == 1 ? 0.26 : 0.1)) * Math.cos(q * 1.2);
                                    Vec3 k = w.scale(Math.cos(q)).add(x.scale(Math.sin(q) * 1.12)).add(y.scale(Math.sin(q) * 0.16));
                                    Vec3 po = o.add(k.scale((double)(r * in)));
                                    Vec3 pi = o.add(k.scale((double)(r * in) * (1.0 - th)));
                                    if (lo != null) {
                                        quad(
                                            b,
                                            l == 0 ? INKED : BRUSH,
                                            lo,
                                            po,
                                            pi,
                                            li,
                                            (float)(i - 1) / 16.0F,
                                            0.03F,
                                            (float)i / 16.0F,
                                            0.97F,
                                            l == 0 ? (kind == 2 ? 678972 : 13119500) : (l == 1 ? c(f, 1) : 16777215),
                                            1.0F,
                                            1.0F
                                        );
                                    }

                                    lo = po;
                                    li = pi;
                                }
                            }

                            b.ribbon(CineFX.STREAK, p, p.subtract(w.scale(3.4)), 0.5F, 0.0F, c(f, 1), 0.6F, 0.0F);
                            break;
                        case 4:
                            paper(b, p, x, 0.3F, 1.57F, 1.0F);
                            b.ribbon(CineFX.STREAK, p, p.subtract(w.scale(1.6)), 0.1F, 0.0F, c(64, 1), 0.9F, 0.0F);
                            break;
                        default:
                            for (int i = 0; i < 6; i++) {
                                float r = (1.1F + 0.28F * (float)i) * in;
                                b.disc(
                                    CineFX.RING,
                                    p.subtract(w.scale((double)i * 0.8)),
                                    w,
                                    r,
                                    (float)i,
                                    i == 0 ? c(66, 3) : c(66, 1),
                                    0.95F - (float)i * 0.14F
                                );
                            }

                            b.disc(SPIRAL, p, w, 1.9F * in, t * 0.8F, c(66, 1), 0.9F);
                            b.disc(SPIRAL, p.subtract(w.scale(1.0)), w, 1.5F * in, -t * 0.6F, c(66, 2), 0.6F);

                            for (int i = 0; i < 9; i++) {
                                double q = (double)i * 0.698 + (double)t * 0.5;
                                Vec3 o = x.scale(Math.cos(q)).add(y.scale(Math.sin(q))).scale(1.8);
                                b.ribbon(
                                    CineFX.STREAK,
                                    p.add(o),
                                    p.add(o.scale(0.8)).subtract(w.scale(5.0)),
                                    0.14F,
                                    0.0F,
                                    c(66, i % 3 == 0 ? 3 : 1),
                                    0.8F,
                                    0.0F
                                );
                            }
                    }
                }
            },
            () -> {
                Vec3[] z = BOLTS.get(id);
                if (z != null) {
                    z[0] = z[0].add(d);
                    Vec3 p = z[0];
                    Vec3 g = CineFX.under(p);
                    if (kind == 3) {
                        for (int i = 0; i < CineFX.amount(6.0); i++) {
                            ember(
                                p.add(x.scale(r() * 2.2)).add(y.scale(r() * 0.3)),
                                w.scale(0.1).add(0.0, 0.05, 0.0),
                                0.5F,
                                0.03F,
                                12,
                                IchigoFX.mix(c(67, 1), c(67, 2), rnd()),
                                c(67, 0),
                                0.9F
                            );
                        }
                    }

                    if (kind == 5) {
                        rubble(g, 1.2F, 2);
                        if (p.y - g.y < 3.0) {
                            dust(g, 1.6F, 5);
                        }

                        WangLens.ripple(p, 5.0F, 0.9F, 8);
                    } else if (kind == 0) {
                        if (p.y - g.y < 3.0) {
                            dust(g, 0.8F, 2);
                        }

                        WangLens.ripple(p, 2.6F, 0.8F, 6);
                    }
                }
            }
        );
    }

    static void end(Vec3 at, Vec3 way, int kind, boolean wall) {
        int best = -1;
        double near = 40.0;

        for (Entry<Integer, Vec3[]> e : BOLTS.entrySet()) {
            double q = e.getValue()[0].distanceToSqr(at);
            if (q < near) {
                near = q;
                best = e.getKey();
            }
        }

        if (best >= 0) {
            BOLTS.remove(best);
        }

        if (BOLTS.size() > 40) {
            BOLTS.clear();
        }

        int f = kind == 0 ? 63 : (kind != 1 && kind != 4 ? (kind == 2 ? 65 : (kind == 3 ? 67 : 66)) : 64);
        float k = kind == 4 ? 0.5F : (kind == 5 ? 1.8F : 1.1F);
        CineFX.shock(at, way, 2.2F * k, 9, c(f, 3), c(f, 1));
        sphere(p -> at, 0.2F, 2.0F * k, 9, c(f, 2), 0.9F, false);
        if (f == 64) {
            seal(at, k, 64);
        }

        needles(at, way.scale(wall ? -1.0 : 1.0), 0.35 * (double)k, 0.35F, (int)(14.0F * k), f, 9);
        if (wall) {
            dust(at, 1.4F * k, 9);
            rubble(at, 1.2F * k, 6);
        }

        WangLens.ripple(at, 5.0F * k, 0.9F * k, 10);
        WangLens.jolt(at, 0.8F * k);
    }

    static void palm(Vec3 at, Vec3 way, int wait, float r, int f) {
        Vec3 side = perp(way);
        int life = wait + 22;
        sign(DAO, at.add(0.0, 0.08, 0.0), Y, r * 1.15F, wait + 6, c(f, 1), 0.7F, 0.04F);
        CineFX.add(
            life,
            (b, t) -> {
                float u = sat(t / (float)wait);
                float y = (float)(1.0 - Math.pow((double)u, 5.0)) * 15.0F + 0.35F;
                float in = ease(t / 6.0F);
                float a = in * sat(((float)life - t) / 14.0F);
                float z = r * (0.55F + 0.45F * in);
                Vec3 p = at.add(0.0, (double)y, 0.0);

                for (int i = 0; i < 5; i++) {
                    b.plane(
                        HANDS,
                        p.add(0.0, 0.8 - (double)i * 0.16, 0.0),
                        side.scale((double)z * (0.95 + (double)i * 0.01)),
                        way.scale((double)z * (0.95 + (double)i * 0.01)),
                        IchigoFX.mix(c(f, 0), c(f, 1), (float)i * 0.1F),
                        a * 0.55F
                    );
                }

                b.plane(HANDS, p, side.scale((double)z), way.scale((double)z), c(f, 1), a * 0.95F);
                b.plane(PALM, p.add(0.0, 0.02, 0.0), side.scale((double)z), way.scale((double)z), c(f, 1), a * (0.25F + 0.35F * u));
                b.plane(PALM, p.add(0.0, -0.08, 0.0), side.scale((double)z), way.scale((double)z), c(f, 1), a * (0.25F + 0.35F * u));

                for (int i = -1; i <= 1; i += 2) {
                    b.disc(DAO, p.add(way.scale(-0.35 * (double)z)).add(0.0, (double)i * 0.12, 0.0), Y, z * 0.34F, t * 0.09F, c(f, 2), a * 0.7F);
                }

                if (u < 1.0F) {
                    for (int i = 0; i < 10; i++) {
                        double q = (double)i * 0.628;
                        Vec3 e = new Vec3(Math.cos(q) * (double)z * 0.85, 0.0, Math.sin(q) * (double)z * 0.85);
                        b.ribbon(
                            CineFX.STREAK,
                            p.add(e),
                            p.add(e).add(0.0, (double)(5.0F + 3.0F * hash(i)), 0.0),
                            0.22F,
                            0.0F,
                            c(f, 1),
                            0.8F * a * u,
                            0.0F
                        );
                    }
                }

                b.disc(CineFX.RING, at.add(0.0, 0.1, 0.0), Y, z * (1.05F - 0.1F * Mth.sin(t * 0.8F)), 0.0F, c(f, 2), a * u * 0.8F);
            }
        );
        stones(at, r, 12, wait, 0.003F);
        WangLens.rim(0.4F, wait);
    }

    static void field(Vec3 at, float r, int n, int kind) {
        switch (kind) {
            case 0:
                sign(TAIJI, at.add(0.0, 0.07, 0.0), Y, r * 0.45F, n, c(63, 0), 0.8F, 0.02F);
                sign(DAO, at.add(0.0, 0.08, 0.0), Y, r, n, c(63, 1), 0.35F, -0.01F);
                CineFX.add(
                    n,
                    (b, t) -> {
                        float a = ease(t / 6.0F) * sat(((float)n - t) / 8.0F);

                        for (int ix = 0; ix < 26; ix++) {
                            double qx = (double)ix * 2.4;
                            double d = (double)r * Math.sqrt((double)hash(ix));
                            float u = (t * 0.07F + hash(ix + 70)) % 1.0F;
                            Vec3 px = at.add(Math.cos(qx) * d, 4.5 * (double)(1.0F - u), Math.sin(qx) * d);
                            b.ribbon(
                                CineFX.STREAK,
                                px,
                                px.add(0.0, 1.1, 0.0),
                                0.035F,
                                0.0F,
                                ix % 3 == 0 ? 16777215 : c(63, 1),
                                a * 0.55F * (float)Math.sin((double)u * Math.PI),
                                0.0F
                            );
                        }

                        b.disc(CineFX.RING, at.add(0.0, 0.1, 0.0), Y, r * (1.0F - t * 0.04F % 1.0F), 0.0F, c(63, 2), a * 0.4F);
                    }
                );
                break;
            case 1:
                column(at, r, 9.0F, n, 68, true);
                break;
            case 2:
                sign(DAO, at.add(0.0, 0.08, 0.0), Y, 8.4F, n, c(64, 1), 0.9F, 0.012F);
                sign(TAIJI, at.add(0.0, 0.1, 0.0), Y, 2.2F, n, c(64, 2), 0.8F, -0.03F);
                CineFX.add(n, (b, t) -> {
                    float in = ease(t / 8.0F);
                    float a = in * sat(((float)n - t) / 8.0F);

                    for (int ix = 0; ix < 8; ix++) {
                        double qx = (double)ix * 0.7854;
                        Vec3 d = new Vec3(Math.cos(qx), 0.0, Math.sin(qx));
                        Vec3 s = new Vec3(-d.z, 0.0, d.x);
                        Vec3 px = at.add(d.scale(7.6));
                        Vec3 l = px.subtract(s.scale(0.85));
                        Vec3 g = px.add(s.scale(0.85));
                        double h = 3.6 * (double)in;
                        b.solid(l, g, g.add(0.0, h, 0.0), l.add(0.0, h, 0.0), 2360068, 0.42F * a);
                        b.ribbon(CineFX.STREAK, l, l.add(0.0, h, 0.0), 0.16F, 0.16F, c(64, 1), a, a);
                        b.ribbon(CineFX.STREAK, g, g.add(0.0, h, 0.0), 0.16F, 0.16F, c(64, 1), a, a);
                        b.ribbon(CineFX.STREAK, l.add(0.0, h, 0.0), g.add(0.0, h, 0.0), 0.2F, 0.2F, c(64, 2), a, a);
                        b.disc(TAIJI, px.add(0.0, h * 0.55, 0.0), d, 0.6F, t * 0.05F + (float)ix, c(64, 1), a);
                        paper(b, px.add(0.0, h * 0.9, 0.0).subtract(d.scale(0.06)), d, 0.34F, 0.0F, a);
                    }
                });

                for (int i = 0; i < 8; i++) {
                    double q = (double)i * 0.7854;
                    Vec3 p = at.add(Math.cos(q) * 7.6, 0.0, Math.sin(q) * 7.6);
                    dust(p, 0.8F, 3);
                }

                WangLens.jolt(at, 1.2F);
                break;
            case 3:
                rainOf(at, r, n);
                break;
            case 4:
                sign(DAO, at.add(0.0, 0.08, 0.0), Y, r, n, c(68, 1), 0.8F, 0.006F);
                CineFX.add(
                    n,
                    (b, t) -> {
                        float a = ease(t / 8.0F) * sat(((float)n - t) / 8.0F);
                        shell(b, at, r, c(68, 1), 0.8F * a, true, t * 0.002F);

                        for (int ixx = 0; ixx < 2; ixx++) {
                            double qxx = (double)t * (ixx == 0 ? 0.02 : 0.004) + (double)ixx;
                            Vec3 d = new Vec3(Math.cos(qxx), 0.0, Math.sin(qxx));
                            b.ribbon(
                                CineFX.STREAK,
                                at.add(0.0, 0.12, 0.0),
                                at.add(d.scale((double)r * (ixx == 0 ? 0.85 : 0.55))).add(0.0, 0.12, 0.0),
                                0.12F,
                                0.03F,
                                c(68, 2),
                                a,
                                a
                            );
                        }

                        for (int ix = 0; ix < 20; ix++) {
                            double qx = (double)ix * 2.4;
                            float d = r * hash(ix);
                            Vec3 px = at.add(Math.cos(qx) * (double)d, 0.3 + 3.4 * (double)hash(ix + 31) + (double)t * 0.002, Math.sin(qx) * (double)d);
                            b.board(CineFX.GLOW, px, 0.06F, 0.0F, 16777215, a * 0.7F);
                        }
                    }
                );
                WangLens.ripple(at.add(0.0, 1.0, 0.0), 12.0F, 1.1F, 18);
                break;
            default:
                CineFX.add(n, (b, t) -> {
                    float a = ease(t / 5.0F) * sat(((float)n - t) / 6.0F) * (0.45F + 0.2F * Mth.sin(t * 0.25F));
                    b.disc(DAO, at.add(0.0, 0.07, 0.0), Y, r, t * 0.03F, c(64, 1), a);
                    paper(b, at.add(0.0, 0.09, 0.0), Y, 0.4F, t * 0.01F, a);
                });
        }
    }

    static void burn(LivingEntity v, int f, int n) {
        int[] k = new int[]{0};
        CineFX.add(
            n,
            (b, t) -> {
            },
            () -> {
                if (!v.isRemoved() && v.isAlive() && ++k[0] < n) {
                    for (int i = 0; i < CineFX.amount(2.0); i++) {
                        double a = (double)k[0] * 0.9 + (double)i * 3.1;
                        ember(
                            v.position()
                                .add(
                                    Math.cos(a) * (double)v.getBbWidth() * 0.55, (double)(rnd() * v.getBbHeight()) * 0.7, Math.sin(a) * (double)v.getBbWidth() * 0.55
                                ),
                            new Vec3(r() * 0.02, 0.07 + (double)rnd() * 0.06, r() * 0.02),
                            0.26F,
                            0.02F,
                            12,
                            IchigoFX.mix(c(f, 1), c(f, 2), rnd()),
                            c(f, 0),
                            0.9F
                        );
                    }
                }
            }
        );
    }

    static void held(LivingEntity v, int f, int n) {
        CineFX.add(
            n,
            (b, t) -> {
                if (!v.isRemoved()) {
                    float a = ease(t / 3.0F) * sat(((float)n - t) / 4.0F);
                    Vec3 m = mid(v, b.partial);

                    for (int i = 0; i < 3; i++) {
                        b.disc(
                            CineFX.RING,
                            m,
                            new Vec3(Math.sin((double)t * 0.1 + (double)i * 2.1), 0.8, Math.cos((double)t * 0.1 + (double)i * 2.1)),
                            v.getBbHeight() * 0.62F,
                            0.0F,
                            c(f, i == 0 ? 3 : 1),
                            a * 0.7F
                        );
                    }

                    shell(b, m, v.getBbHeight() * 0.7F, c(f, 1), a * 0.8F, false, t * 0.02F);
                }
            }
        );
        stones(v.position(), 1.6F, 7, n + 6, 0.005F);
        WangLens.ripple(mid(v, 1.0F), 4.0F, 0.7F, 10);
    }

    static void columnAt(Vec3 at, float r, int f, int n) {
        if (f == 66) {
            sign(DAO, at.add(0.0, 0.08, 0.0), Y, 9.0F, n + 8, c(66, 1), 1.0F, 0.05F);
            column(at, 4.5F, 8.0F, n + 2, 66, false);
            stones(at, 9.0F, 34, n + 4, 0.011F);
            cracks(at, 8.0F, 60, 66, 1.0F);
            WangLens.tint(c(66, 2), 0.4F, n);
            WangLens.rim(0.6F, n);
            CineFX.dusk(0.4F, n + 6, 1310724);
        } else if (f == 67) {
            column(at, r, 13.0F, n, 68, true);
            sign(DAO, at.add(0.0, 12.0, 0.0), Y, r * 1.5F, n, c(68, 1), 1.0F, 0.06F);
            sign(DAO, at.add(0.0, 0.08, 0.0), Y, r, n, c(68, 1), 0.8F, -0.04F);
            WangLens.ripple(at.add(0.0, 1.0, 0.0), 7.0F, 1.0F, 12);
        } else {
            column(at, r, 6.0F, n + 4, 68, false);
            stones(at, r, 14, n + 12, 0.013F);
            ring(at.add(0.0, 0.1, 0.0), Y, r * 1.3F, 10, 68);
        }
    }

    static void hole(Vec3 at, int n) {
        WangLens.hole(at, 1.5F, n);
        CineFX.add(
            n + 4,
            (b, t) -> {
                float a = ease(t / 6.0F) * sat(((float)(n + 4) - t) / 4.0F);
                float s = 1.1F * a;
                Vec3 look = at.subtract(b.eye).normalize();
                Vec3 tilt = new Vec3(0.25, 1.0, 0.12).normalize();
                b.disc(SPIRAL, at, tilt, 3.6F * a, t * 0.22F, c(68, 1), a);
                b.disc(SPIRAL, at, tilt, 2.6F * a, t * 0.34F, 16777215, a * 0.7F);
                Vec3 x = perp(look);
                Vec3 y = look.cross(x);

                for (int i = 0; i < 20; i++) {
                    double p = (double)i * 0.31416;
                    double q = p + 0.31416;
                    b.solid(
                        at,
                        at.add(x.scale(Math.cos(p) * (double)s)).add(y.scale(Math.sin(p) * (double)s)),
                        at.add(x.scale(Math.cos(q) * (double)s)).add(y.scale(Math.sin(q) * (double)s)),
                        at,
                        0,
                        1.0F
                    );
                }

                b.disc(CineFX.RING, at.subtract(look.scale(0.1)), look, s * 1.32F, 0.0F, 16777215, a);
                b.disc(CineFX.RING, at.subtract(look.scale(0.1)), look, s * 1.6F, 0.0F, c(68, 1), a);

                for (int i = 0; i < 18; i++) {
                    float u = (t * 0.06F + hash(i)) % 1.0F;
                    double p = (double)i * 2.4 + (double)(u * 5.0F);
                    double d = 6.5 * (double)(1.0F - u) + 0.9;
                    Vec3 q = at.add(Math.cos(p) * d, ((double)hash(i + 40) - 0.5) * 4.0 * (double)(1.0F - u), Math.sin(p) * d);
                    Vec3 z = at.add(
                        Math.cos(p - 0.35) * (d + 0.7), ((double)hash(i + 40) - 0.5) * 4.0 * (double)(1.0F - u) + 0.1, Math.sin(p - 0.35) * (d + 0.7)
                    );
                    b.ribbon(CineFX.STREAK, q, z, 0.07F, 0.0F, c(68, i % 2 + 1), a * u, 0.0F);
                }
            }
        );
        stones(at.subtract(0.0, 1.5, 0.0), 5.0F, 16, n, 0.01F);
        int[] k = new int[]{0};
        CineFX.add(n + 1, (b, t) -> {
        }, () -> {
            if (++k[0] == n) {
                CineFX.shock(at, Y, 7.0F, 12, 16777215, c(68, 1));
                sphere(p -> at, 0.4F, 6.0F, 11, c(68, 2), 1.0F, false);
                WangLens.ripple(at, 12.0F, 1.9F, 14);
                WangLens.jolt(at, 1.8F);
            }
        });
    }

    static void portal(Vec3 at, Vec3 n, int kind) {
        if (kind == 2) {
            glass(at, n, 1.5F, 15, 68);
            WangLens.ripple(at, 5.0F, 1.0F, 10);
        } else {
            CineFX.add(
                16,
                (b, t) -> {
                    float a = ease(t / 3.0F) * sat((16.0F - t) / 6.0F);
                    float r = (kind == 1 ? 1.05F : 0.75F) * a;
                    Vec3 x = perp(n);
                    Vec3 y = n.cross(x);

                    for (int i = 0; i < 16; i++) {
                        double p = (double)i * 0.3927;
                        double q = p + 0.3927;
                        b.solid(
                            at,
                            at.add(x.scale(Math.cos(p) * (double)r * 0.9)).add(y.scale(Math.sin(p) * (double)r * 0.9)),
                            at.add(x.scale(Math.cos(q) * (double)r * 0.9)).add(y.scale(Math.sin(q) * (double)r * 0.9)),
                            at,
                            328206,
                            0.95F * a
                        );
                    }

                    b.disc(SPIRAL, at.add(n.scale(0.03)), n, r, t * 0.4F, c(68, 1), a);
                    b.disc(CineFX.RING, at, n, r * 1.12F, 0.0F, 16777215, a);
                    b.disc(GLASS, at.subtract(n.scale(0.04)), n, r * 1.7F, 1.0F, c(68, 2), a);
                    if (kind == 1 && t > 1.0F) {
                        float u = ease((t - 1.0F) / 2.0F) * sat((13.0F - t) / 4.0F);
                        Vec3 p = at.add(n.scale(1.5 * (double)u));
                        b.ribbon(CineFX.STREAK, at, p, 0.34F, 0.5F, c(68, 1), 0.7F * u, u);
                        b.ribbon(CineFX.STREAK, at, p, 0.16F, 0.3F, 16777215, 0.6F * u, u);
                        b.board(CineFX.GLOW, p, 0.42F, 0.0F, 16777215, u);
                        b.disc(CineFX.RING, p, n, 0.4F + 0.08F * t, 0.0F, c(68, 2), u);
                    }
                }
            );
        }
    }

    static void cut(Vec3 at, Vec3 d, int f, int n, LivingEntity v) {
        if (f == 67) {
            Vec3 s = d.lengthSqr() < 0.01 ? perp(CineFX.ball().normalize()) : d.normalize();
            Vec3 m = v == null ? at : mid(v, 1.0F);
            if (n < 2 && !(d.lengthSqr() < 0.01)) {
                Vec3 up = new Vec3(0.0, n == 0 ? 0.8 : -0.8, 0.0).add(s).normalize();
                CineFX.add(11, (b, t) -> {
                    float u = ease(t / 4.0F);
                    float a = sat((11.0F - t) / 5.0F);

                    for (int i = -1; i <= 1; i += 2) {
                        Vec3 p = m.add(up.scale((double)i * (3.4 - 3.6 * (double)u))).add(s.scale((double)i * 0.4));
                        sword(b, p.add(up.scale((double)i * 1.4)), p.subtract(up.scale((double)i * 1.4)), 0.34F, 67, a);
                    }
                });
                rift(m, up, 3.2F, 11, 67, 0.3F);
                WangLens.jolt(m, 0.9F);
            } else {
                CineFX.slash(m, m.subtract(MC.gameRenderer.getMainCamera().getPosition()), 2.4F, 3, ink(67));
            }
        } else if (n != 9) {
            Vec3 m = v == null ? at : mid(v, 1.0F);
            Vec3 look = m.subtract(MC.gameRenderer.getMainCamera().getPosition()).normalize();
            if (n >= 3) {
                double a = (double)n * 1.9;
                Vec3 x = perp(look);
                Vec3 y = look.cross(x);
                rift(m, x.scale(Math.cos(a)).add(y.scale(Math.sin(a))), 2.4F + 0.4F * (float)(n - 3), 30, 68, 0.55F);
                WangLens.ripple(m, 5.0F, 0.7F, 9);
            } else {
                Vec3 s = d.lengthSqr() < 0.01 ? perp(look) : d.normalize();
                rift(m, s.add(0.0, n == 1 ? 0.8 : 0.35, 0.0), n == 2 ? 3.4F : 2.4F, 14, 68, 0.6F);
                glass(m, look, n == 2 ? 2.2F : 1.3F, 13, 68);
                WangLens.ripple(m, 5.0F, 1.0F, 10);
                WangLens.jolt(m, 0.8F);
            }
        } else {
            Vec3 m = at.add(d.scale(0.5));
            rift(m, d, (float)d.length() * 0.5F, 18, 68, 0.6F);

            for (int i = 1; i < 6; i++) {
                Vec3 p = at.add(d.scale((double)i / 6.0));
                glass(p, d.normalize(), 1.5F, 14 + i, 68);
            }

            WangLens.ripple(m, 14.0F, 1.8F, 14);
            WangLens.shatter(m, 0.4F, 5);
            WangLens.jolt(at, 1.2F);
        }
    }

    static void twin(LivingEntity a, LivingEntity v, Vec3 at, Vec3 way, int f) {
        if (a != null) {
            List<Vec3> one = List.of(at);
            CineFX.ghost(a, one, f == 64 ? 22 : 16, GHOST[f - 63], 0.85F);
            Vec3 m = at.add(0.0, 1.1, 0.0);
            if (f == 68) {
                glass(m, way, 1.6F, 16, 68);
            }

            if (f == 65) {
                Vec3 x = perp(way);
                int[] k = new int[]{0};
                CineFX.add(4, (b, t) -> {
                }, () -> {
                    if (++k[0] == 2) {
                        sweep(m, way, x, -1.5, 1.5, 2.4F, 3.0F, 9, 267534, c(65, 1), 16777215, 1.0F);
                    }
                });
            }

            if (f == 64) {
                for (int i = 0; i < 7; i++) {
                    leaf(m, CineFX.ball().scale(0.08), 22);
                }
            }
        }
    }

    static void sky(Vec3 at, int f, int n) {
        Vec3 up = at.add(0.0, 18.0, 0.0);
        CineFX.dusk(0.55F, n + 6, IchigoFX.mix(0, c(f, 0), 0.8F));
        WangLens.tint(c(f, 2), 0.25F, n);
        sign(DAO, up, Y, 19.0F, n + 10, c(f, 1), 1.0F, 0.014F);
        sign(DAO, up.add(0.0, 1.6, 0.0), Y, 12.0F, n + 10, c(f, 2), 0.9F, -0.024F);
        sign(TAIJI, up.add(0.0, 2.6, 0.0), Y, 6.0F, n + 10, c(f, 3), 0.9F, 0.04F);
        WangLens.ripple(up, 24.0F, 1.4F, 22);
        if (f != 67) {
            CineFX.add(
                n,
                (b, t) -> {
                    for (int i = 0; i < 8; i++) {
                        double a = (double)i * 0.785 + (double)t * 0.014;
                        Vec3 p = up.add(Math.cos(a) * 15.0, 0.0, Math.sin(a) * 15.0);
                        b.ribbon(
                            CineFX.STREAK,
                            p,
                            at.add(Math.cos(a) * 5.0, 0.0, Math.sin(a) * 5.0),
                            0.5F,
                            0.08F,
                            c(f, 1),
                            0.5F * ease(t / 10.0F) * sat(((float)n - t) / 5.0F),
                            0.0F
                        );
                    }
                }
            );
        } else {
            CineFX.add(
                n + 4,
                (b, t) -> {
                    float a = ease(t / 12.0F) * sat(((float)(n + 4) - t) / 6.0F);

                    for (int g = 0; g < 3; g++) {
                        int c0 = 14 + g * 8;
                        float r = 5.5F + (float)(g * 4);

                        for (int i = 0; i < c0; i++) {
                            double q = (double)i * 6.2832 / (double)c0 + (double)t * (0.05 - 0.014 * (double)g) * (double)(g == 1 ? -1 : 1);
                            Vec3 p = at.add(
                                Math.cos(q) * (double)r, 9.0 + (double)g * 2.6 + 0.5 * Math.sin(q * 3.0 + (double)t * 0.1), Math.sin(q) * (double)r
                            );
                            Vec3 w = at.add(0.0, 4.0, 0.0).subtract(p).normalize();
                            sword(b, p.subtract(w.scale(0.9)), p.add(w.scale(0.9)), 0.16F, 67, a);
                        }
                    }

                    for (int i = 0; i < 90; i++) {
                        double q = (double)i * 2.39996 + (double)t * 0.03;
                        float r = 4.0F + 15.0F * hash(i);
                        Vec3 p = at.add(Math.cos(q) * (double)r, (double)(10.0F + 8.0F * hash(i + 200)), Math.sin(q) * (double)r);
                        b.ribbon(CineFX.STREAK, p, p.add(0.0, -0.9, 0.0), 0.05F, 0.02F, c(67, i % 3 == 0 ? 3 : 1), a * 0.9F, a * 0.9F);
                    }
                }
            );
        }
    }

    static void three(Vec3 at, int n) {
        CineFX.dusk(0.5F, n, 1313328);
        Vec3 up = at.add(0.0, 20.0, 0.0);
        sign(DAO, at.add(0.0, 0.1, 0.0), Y, 14.0F, n, c(68, 1), 1.0F, 0.008F);
        sign(DAO, up, Y, 24.0F, n, c(68, 1), 1.0F, -0.007F);
        sign(TAIJI, up.add(0.0, 1.0, 0.0), Y, 10.0F, n, 16777215, 0.9F, 0.012F);

        for (int i = 0; i < 4; i++) {
            int j = i;
            CineFX.add(n, (b, t) -> {
                float u = ease((t - 6.0F - (float)(j * 9)) / 9.0F);
                float a = u * sat(((float)n - t) / 4.0F);
                if (!(a <= 0.0F)) {
                    double q = (double)j * 1.571 + 0.785 + (double)t * 0.002;
                    Vec3 d = new Vec3(Math.cos(q), 0.0, Math.sin(q));
                    Vec3 p = at.add(d.scale(17.0)).add(0.0, 7.0, 0.0);
                    b.disc(DAO, p, d, 8.5F * u, t * 0.012F * (float)(j % 2 == 0 ? 1 : -1), c(68, 1 + j % 2), a);
                    b.disc(TAIJI, p.subtract(d.scale(0.2)), d, 3.2F * u, -t * 0.02F, 16777215, a * 0.9F);
                }
            });
        }

        CineFX.add(
            n,
            (b, t) -> {
                for (int ix = 0; ix < 60; ix++) {
                    double q = (double)ix * 2.39996;
                    float r = 3.0F + 12.0F * hash(ix);
                    Vec3 p = at.add(Math.cos(q) * (double)r, 0.5 + (double)(9.0F * hash(ix + 77)), Math.sin(q) * (double)r);
                    b.board(
                        CineFX.GLOW,
                        p,
                        0.05F + 0.05F * hash(ix + 5),
                        0.0F,
                        ix % 3 == 0 ? 16777215 : c(68, 1),
                        ease(t / 10.0F) * sat(((float)n - t) / 3.0F) * 0.8F
                    );
                }
            }
        );
    }

    static void tick() {
        if (MC.level == null) {
            reset();
        } else if (!MC.isPaused()) {
            WangLens.tick();
            GarouFX.tick();
            long now = MC.level.getGameTime();
            if (now % 20L == 0L) {
                Wang.STILL.values().removeIf(x -> x <= now);
                Wang.LAZY.values().removeIf(x -> x <= now);
                if (EYE.size() > 64) {
                    EYE.clear();
                }
            }
        }
    }

    static void reset() {
        Wang.STILL.clear();
        Wang.LAZY.clear();
        SLIPS.clear();
        ORBITS.clear();
        BOLTS.clear();
        EYE.clear();
        WangLens.clear();
        GarouFX.reset();
    }
}
