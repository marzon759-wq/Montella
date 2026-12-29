package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;

final class GarouFX {
    private static final Minecraft MC = Minecraft.getInstance();
    static final Vec3 Y = new Vec3(0.0, 1.0, 0.0);
    static final RenderType SKY = CineFX.Paints.of("garou_cosmos", false);
    static final RenderType POOL = CineFX.Paints.of("garou_water", false);
    static final RenderType RIP = CineFX.Paints.of("garou_tear", false);
    static final RenderType MAW = CineFX.Paints.of("garou_vortex", false);
    static final RenderType GASH = CineFX.Paints.of("garou_claw", false);
    static final RenderType HUSH = CineFX.Paints.of("garou_press", false);
    static final RenderType STAR = CineFX.Paints.of("garou_star", false);
    static final RenderType WATER = CineFX.Paints.of("garou_water", true);
    static final RenderType TEAR = CineFX.Paints.of("garou_tear", true);
    static final RenderType VORTEX = CineFX.Paints.of("garou_vortex", true);
    static final RenderType CLAW = CineFX.Paints.of("garou_claw", true);
    static final RenderType PRESS = CineFX.Paints.of("garou_press", true);
    static final RenderType GLINT = CineFX.Paints.of("garou_star", true);
    static final RenderType RAY = CineFX.Paints.of("garou_beam", true);
    static final RenderType GALAXY = CineFX.Paints.of("garou_galaxy", true);
    static final RenderType[] DARK = new RenderType[]{SKY, POOL, HUSH, RIP, MAW, GASH, STAR};
    static final RenderType[] LIGHT = new RenderType[]{WATER, TEAR, VORTEX, CLAW, PRESS, GLINT, RAY, GALAXY};
    static final int[][] P = new int[][]{
        {666180, 2002912, 7331071, 15793663},
        {2359815, 14159658, 16730950, 16768212},
        {1511438, 12088384, 14476524, 16777215},
        {204842, 1026200, 6289630, 15138808},
        {656148, 6958320, 11439359, 16051967},
        {1444616, 12072218, 15759432, 16768200},
        {1705490, 13643904, 16161500, 16773114},
        {262927, 4930278, 10925311, 16777215}
    };
    static final Map<LivingEntity, Integer> copies = new WeakHashMap<>();
    private static final Map<LivingEntity, long[]> echoes = new WeakHashMap<>();
    private static final Map<Integer, Long> clashes = new HashMap<>();
    private static final Map<Integer, Long> walls = new HashMap<>();
    private static final Map<Integer, Integer> rage = new HashMap<>();
    private static final int RIGHT = 0;
    private static final int LEFT = 1;
    private static final int HEEL = 2;
    private static final int HEEL2 = 3;
    private static final int EXTRA = 4;
    private static final int EXTRA2 = 5;
    private static final int WING = 6;
    private static final int WING2 = 7;
    private static final int EYE = 8;
    private static final int EYE2 = 9;
    private static final int LIMBS = 10;
    private static final int KEEP = 96;
    private static final Map<String, Integer> INDEX = Map.of(
        "rightHand", 0, "leftHand", 1, "rightFoot", 2, "leftFoot", 3, "rightExtraHand", 4, "leftExtraHand", 5, "rightWingTip", 6, "leftWingTip", 7, "head", 8
    );
    private static final Map<LivingEntity, GarouFX.Trace> TRACES = new WeakHashMap<>();
    private static GarouFX.Trace open;
    private static float now;
    private static final Map<String, String> CLOCK = new HashMap<>();
    private static final Map<Integer, Vec3[]> BOLTS = new HashMap<>();
    private static int serial;
    private static final Map<LivingEntity, GarouFX.Ray> RAYS = new WeakHashMap<>();

    static boolean walled(LivingEntity e) {
        Long at = walls.get(e.getId());
        return at != null && e.level().getGameTime() - at < 3L;
    }

    private GarouFX() {
    }

    private static float sat(double x) {
        return (float)Math.max(0.0, Math.min(1.0, x));
    }

    private static float ease(double x) {
        float q = 1.0F - sat(x);
        return 1.0F - q * q;
    }

    private static float hash(int i) {
        return IchigoFX.hash(i * 7919 + 13);
    }

    private static double r() {
        return CineFX.r();
    }

    private static float rnd() {
        return CineFX.R.nextFloat();
    }

    private static Vec3 perp(Vec3 n) {
        return Math.abs(n.y) > 0.92 ? new Vec3(1.0, 0.0, 0.0) : n.cross(Y).normalize();
    }

    private static Vec3 mid(LivingEntity e, float p) {
        return e.getPosition(p).add(0.0, (double)e.getBbHeight() * 0.55, 0.0);
    }

    private static LivingEntity who(int id) {
        return MC.level != null && MC.level.getEntity(id) instanceof LivingEntity l ? l : null;
    }

    private static boolean own(LivingEntity e) {
        return e == MC.getCameraEntity() && MC.options.getCameraType().isFirstPerson();
    }

    private static double far(Vec3 at) {
        return MC.gameRenderer.getMainCamera().getPosition().distanceTo(at);
    }

    private static int n(Vec3 at, double k) {
        return CineFX.amount(k * (double)GarouTune.power() * Mth.clamp(1.25 - far(at) / 56.0, 0.12, 1.0));
    }

    private static boolean near(Vec3 at) {
        return far(at) < (double)(GarouTune.level() == 0 ? 20 : 48);
    }

    private static void later(int ticks, Runnable what) {
        int[] k = new int[]{0};
        CineFX.add(ticks + 1, (b, t) -> {
        }, () -> {
            if (++k[0] == ticks) {
                what.run();
            }
        });
    }

    private static int mix(int a, int b, double k) {
        return IchigoFX.mix(a, b, (float)k);
    }

    static int[] pal(int f) {
        return P[Mth.clamp(f - 90, 0, 7)];
    }

    private static int form(LivingEntity e) {
        if (e == null) {
            return 90;
        } else {
            Client.View v = Client.VIEWS.get(e.getId());
            int f = v != null ? v.form() : (e instanceof Rival q ? q.form() : 90);
            return Garou.is(f) ? f : 90;
        }
    }

    private static int[] tone(LivingEntity e, int f) {
        int k = echoing(e);
        int of = k >>> 8;
        if (k > 0 && !Garou.is(of)) {
            int[] c = pal(f);
            int o = CineFX.color(of);
            return new int[]{mix(c[0], mix(0, o, 0.25), 0.5), mix(c[1], o, 0.62), mix(c[2], o, 0.4), c[3]};
        } else {
            return Garou.is(of) && k > 0 ? pal(of) : pal(f);
        }
    }

    static int echoing(LivingEntity e) {
        if (e != null && MC.level != null) {
            long[] k = echoes.get(e);
            return k != null && k[1] >= MC.level.getGameTime() ? (int)k[0] : 0;
        } else {
            return 0;
        }
    }

    private static void flash(Vec3 at, int color, int ticks) {
        if (GarouTune.flash()) {
            WangLens.ink(at, color, ticks);
        }
    }

    private static void spray(Vec3 at, Vec3 way, double wide, double speed, double count, int[] c, int life, float fall) {
        for (int i = n(at, count); i > 0; i--) {
            CineFX.spark(
                at.add(CineFX.ball().scale(0.1)),
                way.scale(speed * (0.35 + (double)rnd())).add(CineFX.ball().scale(wide * (0.4 + (double)rnd()))),
                0.022F + 0.03F * rnd(),
                1.5F,
                life + CineFX.R.nextInt(6),
                c[i % 3 == 0 ? 3 : i % 3],
                fall
            );
        }
    }

    private static void smoke(Vec3 at, double wide, double count, int col, float size, int life, float alpha, double up) {
        for (int i = n(at, count); i > 0; i--) {
            CineFX.puff(
                at.add(CineFX.ball().scale(wide)),
                CineFX.ball().scale(0.04).add(0.0, up, 0.0),
                size * (0.6F + 0.7F * rnd()),
                size * 0.06F,
                life + CineFX.R.nextInt(10),
                col,
                alpha
            );
        }
    }

    private static void shade(LivingEntity e, int life, int col, float alpha) {
        if (e != null && !own(e) && GarouTune.level() > 0 && near(e.position())) {
            CineFX.ghost(e, null, life, col, alpha);
        }
    }

    static void begin(LivingEntity e, int f, float partial) {
        open = null;
        if (e != null && !CineFX.capturing() && MC.level != null && e.level() == MC.level && LuffyFX.viewed()) {
            open = TRACES.computeIfAbsent(e, k -> new GarouFX.Trace());
            open.form = f;
            open.seen = e.tickCount;
            now = (float)e.tickCount + partial;
        }
    }

    static void end() {
        open = null;
    }

    static void note(PoseStack pose, GeoBone b) {
        if (open != null) {
            Integer k = INDEX.get(b.getName());
            if (k != null) {
                PoseStack s = new PoseStack();
                s.last().pose().set(pose.last().pose());
                RenderUtils.prepMatrixForBone(s, b);
                float x = b.getPivotX();
                float y = b.getPivotY();
                float z = b.getPivotZ();
                if (k == 8) {
                    open.put(8, LuffyFX.world(s.last().pose(), (x - 0.85F) / 16.0F, (y + 2.55F) / 16.0F, (z - 2.05F) / 16.0F), now);
                    open.put(9, LuffyFX.world(s.last().pose(), (x + 0.85F) / 16.0F, (y + 2.55F) / 16.0F, (z - 2.05F) / 16.0F), now);
                } else {
                    float side = Math.signum(x);
                    if (k >= 6) {
                        x += side * 9.0F;
                        y += 2.0F;
                        z += 2.0F;
                    } else {
                        y -= k >= 2 && k <= 3 ? 0.9F : 2.0F;
                    }

                    open.put(k, LuffyFX.world(s.last().pose(), x / 16.0F, y / 16.0F, z / 16.0F), now);
                }
            }
        }
    }

    private static Vec3 limb(LivingEntity e, int k, Vec3 or) {
        GarouFX.Trace q = TRACES.get(e);
        Vec3 p = q != null && e.tickCount - q.seen <= 2 && !own(e) ? q.at(k) : null;
        return p != null && (or == null || !(p.distanceToSqr(or) > 36.0)) ? p : or;
    }

    private static Vec3 hand(Strike.S s, int k) {
        return limb(s.e, k, s.p(0.75, k != 2 && k != 3 ? 1.3 : 0.6, k == 1 ? -0.25 : 0.25));
    }

    private static List<Vec3> smooth(List<Vec3> p, int max) {
        if (p.size() < 3) {
            return p;
        } else {
            int each = Math.max(1, Math.min(5, max / p.size()));
            if (each == 1) {
                return p;
            } else {
                List<Vec3> o = new ArrayList<>();

                for (int i = 0; i + 1 < p.size(); i++) {
                    Vec3 a = p.get(Math.max(0, i - 1));
                    Vec3 b = p.get(i);
                    Vec3 c = p.get(i + 1);
                    Vec3 d = p.get(Math.min(p.size() - 1, i + 2));

                    for (int j = 0; j < each; j++) {
                        double t = (double)j / (double)each;
                        double t2 = t * t;
                        double t3 = t2 * t;
                        o.add(
                            a.scale(-0.5 * t3 + t2 - 0.5 * t)
                                .add(b.scale(1.5 * t3 - 2.5 * t2 + 1.0))
                                .add(c.scale(-1.5 * t3 + 2.0 * t2 + 0.5 * t))
                                .add(d.scale(0.5 * t3 - 0.5 * t2))
                        );
                    }
                }

                o.add(p.get(p.size() - 1));
                return o;
            }
        }
    }

    private static void strip(CineFX.Brush b, RenderType k, List<Vec3> p, float w, float u0, float u1, int col, float a, GarouFX.Bend bend) {
        int m = p.size();
        if (m >= 2 && !(a < 0.01F) && !(w <= 0.0F)) {
            VertexConsumer o = b.out.getBuffer(k);
            Vec3 l1 = null;
            Vec3 l2 = null;
            Vec3 keep = null;
            float lu = 0.0F;
            float la = 0.0F;

            for (int i = 0; i < m; i++) {
                float q = (float)i / (float)(m - 1);
                Vec3 c = p.get(i);
                Vec3 d = p.get(Math.min(m - 1, i + 1)).subtract(p.get(Math.max(0, i - 1)));
                if (d.lengthSqr() < 1.0E-8) {
                    if (keep == null) {
                        continue;
                    }

                    d = keep;
                }

                d = d.normalize();
                keep = d;
                Vec3 s = d.cross(c.subtract(b.eye));
                if (!(s.lengthSqr() < 1.0E-8)) {
                    s = s.normalize();
                    if (bend != null) {
                        c = bend.at(c, d, s, q);
                    }

                    float fat = w
                        * (float)(
                            Math.pow((double)q, 0.7) * (q > 0.86F ? Math.sqrt(Math.max(0.0, 1.0 - Math.pow(((double)q - 0.86) / 0.14, 2.0) * 0.86)) : 1.0)
                        );
                    float al = a * (float)Math.pow((double)q, 0.8) * sat((c.distanceTo(b.eye) - 0.35) / 0.6);
                    float u = Mth.lerp(q, u0, u1);
                    Vec3 h1 = c.add(s.scale((double)fat));
                    Vec3 h2 = c.subtract(s.scale((double)fat));
                    if (l1 != null) {
                        b.v(o, l1.x, l1.y, l1.z, lu, 0.02F, col, la);
                        b.v(o, h1.x, h1.y, h1.z, u, 0.02F, col, al);
                        b.v(o, h2.x, h2.y, h2.z, u, 0.98F, col, al);
                        b.v(o, l2.x, l2.y, l2.z, lu, 0.98F, col, la);
                    }

                    l1 = h1;
                    l2 = h2;
                    lu = u;
                    la = al;
                }
            }
        }
    }

    private static float length(List<Vec3> p) {
        double l = 0.0;

        for (int i = 1; i < p.size(); i++) {
            l += p.get(i).distanceTo(p.get(i - 1));
        }

        return (float)l;
    }

    private static void paint(CineFX.Brush b, int f, List<Vec3> p, float k, float a, float t, int[] c) {
        float l = length(p);
        a *= sat((double)l / 0.55);
        if (!(a < 0.01F)) {
            switch (f) {
                case 90:
                    strip(b, POOL, p, 0.3F * k, -t * 0.09F, l * 0.35F - t * 0.09F, mix(c[0], c[1], 0.45), a * 0.75F, null);
                    strip(b, WATER, p, 0.27F * k, -t * 0.16F, l * 0.45F - t * 0.16F, c[1], a, null);
                    strip(
                        b,
                        WATER,
                        p,
                        0.15F * k,
                        0.4F - t * 0.24F,
                        l * 0.7F - t * 0.24F,
                        c[2],
                        a,
                        (v, d, s, q) -> v.add(s.scale(0.1 * (double)k * Math.sin((double)(q * 9.0F) + (double)t * 0.7)))
                    );
                    strip(b, CineFX.STREAK, p, 0.045F * k, 0.0F, 1.0F, c[3], a, null);
                    break;
                case 91:
                    strip(b, RIP, p, 0.34F * k, 0.0F, 1.0F, c[0], a * 0.9F, null);
                    strip(b, TEAR, p, 0.26F * k, 0.0F, 1.0F, c[1], a, null);
                    strip(b, TEAR, p, 0.13F * k, 0.1F, 1.1F, c[2], a, (v, d, s, q) -> v.add(s.scale(0.09 * (double)k)));
                    strip(b, CineFX.STREAK, p, 0.032F * k, 0.0F, 1.0F, c[3], a, null);
                    break;
                case 92:
                    strip(b, TEAR, p, 0.3F * k, 0.0F, 1.0F, c[1], a * 0.42F, null);

                    for (int i = -1; i <= 1; i++) {
                        double o = (double)i * 0.125 * (double)k;
                        float w = k * (i == 0 ? 1.0F : 0.75F);
                        strip(b, RIP, p, 0.075F * w, 0.0F, 1.0F, c[0], a, (v, d, s, q) -> v.add(s.scale(o * (0.35 + 0.65 * (double)q))));
                        strip(b, CineFX.STREAK, p, 0.042F * w, 0.0F, 1.0F, c[2], a, (v, d, s, q) -> v.add(s.scale(o * (0.35 + 0.65 * (double)q))));
                    }
                    break;
                case 93:
                    strip(b, POOL, p, 0.24F * k, -t * 0.1F, l * 0.4F - t * 0.1F, c[0], a * 0.85F, null);
                    strip(b, WATER, p, 0.2F * k, -t * 0.2F, l * 0.5F - t * 0.2F, c[1], a, null);

                    for (int i = 0; i < 3; i++) {
                        double ph = (double)i * 2.094 - (double)t * 0.8;
                        strip(
                            b,
                            CineFX.STREAK,
                            p,
                            0.04F * k,
                            0.0F,
                            1.0F,
                            c[i == 0 ? 3 : 2],
                            a,
                            (v, d, s, q) -> {
                                double x = ph + (double)(q * l) * 3.2;
                                return v.add(s.scale(Math.cos(x) * 0.24 * (double)k * (double)q))
                                    .add(d.cross(s).scale(Math.sin(x) * 0.24 * (double)k * (double)q));
                            }
                        );
                    }
                    break;
                case 94:
                    strip(b, RIP, p, 0.21F * k, 0.0F, 1.0F, 327947, a, null);

                    for (int i = -1; i <= 1; i += 2) {
                        double o = (double)i * 0.115 * (double)k;
                        strip(
                            b,
                            CineFX.STREAK,
                            p,
                            0.038F * k,
                            0.0F,
                            1.0F,
                            c[i < 0 ? 1 : 2],
                            a,
                            (v, d, s, q) -> v.add(s.scale(o * Math.sin(Math.PI * Math.min(1.0, (double)q * 1.08))))
                        );
                    }

                    strip(b, TEAR, p, 0.17F * k, 0.0F, 1.0F, c[1], a * 0.6F, null);
                    break;
                case 95:
                    strip(b, RIP, p, 0.52F * k, 0.0F, 0.8F, c[0], a * 0.62F, null);
                    strip(b, TEAR, p, 0.44F * k, 0.0F, 0.8F, c[1], a * 0.55F, null);
                    strip(b, CineFX.STREAK, p, 0.1F * k, 0.0F, 1.0F, c[2], a * 0.6F, null);
                    break;
                case 96:
                    strip(b, TEAR, p, 0.3F * k, 0.0F, 1.0F, c[1], a * 0.6F, null);

                    for (int i = 0; i < 5; i++) {
                        double o = (double)(i - 2) * 0.085 * (double)k;
                        strip(
                            b,
                            CineFX.STREAK,
                            p,
                            (i == 2 ? 0.045F : 0.026F) * k,
                            0.0F,
                            1.0F,
                            i == 2 ? c[3] : c[2],
                            a * (i == 2 ? 1.0F : 0.8F),
                            (v, d, s, q) -> v.add(s.scale(o * (double)q)).subtract(d.scale(Math.abs(o) * 1.6))
                        );
                    }
                    break;
                default:
                    strip(b, SKY, p, 0.27F * k, 0.2F + t * 0.004F, 0.2F + l * 0.13F + t * 0.004F, 16777215, a * 0.8F, null);
                    strip(b, VORTEX, p, 0.24F * k, 0.1F - t * 0.03F, 0.1F + l * 0.3F - t * 0.03F, c[1], a * 0.55F, null);

                    for (int i = -1; i <= 1; i += 2) {
                        double o = (double)i * 0.27 * (double)k;
                        strip(
                            b,
                            CineFX.STREAK,
                            p,
                            0.045F * k,
                            0.0F,
                            1.0F,
                            c[i < 0 ? 1 : 2],
                            a,
                            (v, d, s, q) -> v.add(s.scale(o * Math.pow((double)q, 0.7)))
                        );
                    }

                    strip(b, CineFX.STREAK, p, 0.022F * k, 0.0F, 1.0F, c[3], a * 0.8F, null);
            }
        }
    }

    private static void stroke(LivingEntity e, int f, int limb, int run, float size, int[] c) {
        if (e != null && near(e.position())) {
            float from = (float)e.tickCount;
            int life = run + 6;
            int sub = GarouTune.level() == 0 ? 14 : 34;
            int[] k = new int[]{0};
            CineFX.add(
                life,
                (b, t) -> {
                    GarouFX.Trace q = TRACES.get(e);
                    if (q != null && !own(e) && !e.isRemoved()) {
                        float at = (float)e.tickCount + b.partial;
                        float out = 1.0F - sat((double)((t - (float)run) / 6.0F));
                        List<Vec3> p = smooth(q.between(limb, Math.max(from, at - 6.5F * (0.4F + 0.6F * out)), from + (float)run), sub);
                        if (p.size() > 1) {
                            Vec3 tip = p.get(p.size() - 1);
                            double wide = limb >= 2 && (limb <= 3 || limb >= 6) ? 0.55 : 1.35;

                            for (int i = 0; i < p.size() - 1; i++) {
                                Vec3 o = p.get(i).subtract(tip);
                                p.set(i, tip.add(o.scale(1.0 + wide * Math.min(1.0, 1.1 / (0.3 + o.length())))));
                            }

                            paint(b, f, p, size * (limb > 5 ? 1.0F : 0.72F), out, t, c);
                        }
                    }
                },
                () -> {
                    if (++k[0] <= run && !own(e)) {
                        GarouFX.Trace q = TRACES.get(e);
                        Vec3 p = q == null ? null : q.at(limb);
                        if (p != null && !(p.distanceToSqr(e.position()) > 30.0)) {
                            Vec3 v = q.n[limb] > 3 ? p.subtract(q.p[limb][(q.n[limb] + 96 - 3) % 96]) : Vec3.ZERO;
                            if (!(v.lengthSqr() < 0.01)) {
                                v = v.normalize();
                                switch (f) {
                                    case 90:
                                        for (int i = n(p, 1.6); i > 0; i--) {
                                            CineFX.spark(p, v.scale(0.16).add(CineFX.ball().scale(0.08)), 0.03F, 1.1F, 12, c[2], 0.03F);
                                        }
                                    case 91:
                                    case 92:
                                    case 93:
                                    case 96:
                                    default:
                                        break;
                                    case 94:
                                        if (k[0] % 2 == 0) {
                                            zap(p, p.subtract(v.scale(0.7)).add(CineFX.ball().scale(0.35)), 0.1F, 4, c);
                                        }
                                        break;
                                    case 95:
                                        smoke(p, 0.15, 0.8, 8287596, 0.28F, 12, 0.35F, 0.0);
                                        break;
                                    case 97:
                                        for (int i = n(p, 1.2); i > 0; i--) {
                                            star(
                                                p.add(CineFX.ball().scale(0.22)),
                                                v.scale(0.03).add(CineFX.ball().scale(0.02)),
                                                0.09F + 0.1F * rnd(),
                                                14 + CineFX.R.nextInt(8),
                                                c
                                            );
                                        }
                                }
                            }
                        }
                    }
                }
            );
        }
    }

    private static void stroke(Strike.S s, char limb, int run, float size) {
        int f = s.f;
        int[] c = tone(s.e, f);

        int[] l = switch (limb) {
            case 'A' -> new int[]{4};
            case 'B' -> new int[]{5};
            case 'D' -> new int[]{0, 1, 4, 5};
            case 'L' -> new int[]{1};
            case 'R' -> new int[]{0};
            case 'W' -> new int[]{6, 7};
            case 'l' -> new int[]{3};
            case 'r' -> new int[]{2};
            default -> new int[]{0, 1};
        };
        if (s.own) {
            boolean kick = l[0] == 2 || l[0] == 3;
            boolean left = l[0] == 1 || l[0] == 3 || l[0] == 5;
            double q = left ? -1.0 : 1.0;
            Vec3 y = s.side.scale(q * 0.86).add(0.0, kick ? -0.5 : -0.28, 0.0);
            Vec3 at = s.at.add(0.0, kick ? 0.95 : 1.28, 0.0);
            CineFX.add(run + 3, (b, t) -> {
                List<Vec3> p = new ArrayList<>();
                float h = ease((double)t / 3.4);
                float z = sat((double)((t - 2.0F) / (float)(run + 1))) * 0.8F;
                Vec3 o = s.e.getPosition(b.partial).add(at.subtract(s.at));

                for (int ix = 0; ix <= 16; ix++) {
                    double a = Mth.lerp((double)z + (double)((h - z) * (float)ix) / 16.0, 1.35, -0.18);
                    p.add(o.add(s.way.scale(Math.cos(a) * 1.35)).add(y.scale(Math.sin(a) * 1.35)));
                }

                if (h > z) {
                    paint(b, f, p, size * 0.8F, 0.8F * (1.0F - sat((double)((t - 3.0F) / (float)run))), t, c);
                }
            });
        } else {
            for (int i : l) {
                stroke(s.e, f, i, run, size, c);
            }
        }
    }

    private static void quad(CineFX.Brush b, RenderType k, Vec3 p, Vec3 q, Vec3 r, Vec3 s, float u0, float v0, float u1, float v1, int c, float a0, float a1) {
        WangFX.quad(b, k, p, q, r, s, u0, v0, u1, v1, c, a0, a1);
    }

    private static void zap(Vec3 a, Vec3 b, float w, int life, int[] c) {
        WangFX.arcs(p -> a, p -> b, w, life, c[1], c[3]);
    }

    private static void zaps(Vec3 at, double r, double count, float w, int life, int[] c) {
        for (int i = n(at, count); i > 0; i--) {
            zap(
                at.add(CineFX.ball().scale(r * 0.15)),
                at.add(CineFX.ball().normalize().scale(r * (0.6 + 0.5 * (double)rnd()))),
                w,
                life + CineFX.R.nextInt(4),
                c
            );
        }
    }

    private static void star(Vec3 at, Vec3 v, float size, int life, int[] c) {
        float turn = rnd() * 1.5F;
        int seed = CineFX.R.nextInt(999);
        CineFX.add(life, (b, t) -> {
            float a = Math.min(1.0F, t / 3.0F) * sat((double)(((float)life - t) / 6.0F)) * (0.65F + 0.35F * Mth.sin(t * 1.1F + (float)seed));
            Vec3 p = at.add(v.scale((double)t));
            b.board(CineFX.FLARE, p, size, turn, seed % 3 == 0 ? c[2] : c[3], a);
            b.board(CineFX.GLOW, p, size * 0.8F, 0.0F, c[1], a * 0.7F);
        });
    }

    private static void press(Vec3 at, Vec3 nor, float size, int life, int[] c, float alpha) {
        float turn = rnd() * 6.0F;
        CineFX.add(life, (b, t) -> {
            float k = ease((double)(t / (float)life));
            float a = alpha * (1.0F - t / (float)life);
            float s = size * (0.14F + 0.86F * k);
            b.disc(HUSH, at, nor, s * 1.05F, turn, c[0], a * 0.62F);
            b.disc(PRESS, at, nor, s, turn, c[1], a);
            b.disc(PRESS, at, nor, s * 0.86F, -turn, c[2], a * 0.7F);
        });
    }

    private static void inked(Vec3 at, float size, int life, int[] c) {
        if (GarouTune.level() != 0) {
            float turn = rnd() * 6.0F;
            CineFX.add(life, (b, t) -> {
                float a = 1.0F - sat((double)((t - 1.0F) / (float)(life - 1)));
                float s = size * (0.62F + 0.38F * ease((double)(t / 3.0F)));
                b.board(STAR, at, s * 1.06F, turn, c[0], a);
                b.board(GLINT, at, s * 0.82F, turn + 0.09F, c[2], a);
            });
        }
    }

    private static void gash(Vec3 at, Vec3 x, Vec3 y, float size, int life, int[] c) {
        CineFX.add(life, (b, t) -> {
            float in = ease((double)(t / 2.0F));
            float a = sat((double)((float)life - t) / ((double)life * 0.6));
            Vec3 h = x.normalize().scale((double)(size * in));
            Vec3 v = y.normalize().scale((double)size * 0.62);
            b.plane(CLAW, at, h.scale(1.04), v.scale(1.16), c[1], a * 0.55F);
            b.plane(GASH, at, h, v, c[0], a);
            b.plane(CLAW, at, h.scale(0.96), v.scale(0.98), c[2], a * (t < 3.0F ? 1.0F : 0.65F));
        });
    }

    private static void gash(Vec3 at, Vec3 way, float size, int life, int[] c) {
        double q = (double)rnd() * 6.28;
        Vec3 x = perp(way);
        Vec3 y = way.cross(x);
        gash(at, x.scale(Math.cos(q)).add(y.scale(Math.sin(q))), y.scale(Math.cos(q)).subtract(x.scale(Math.sin(q))), size, life, c);
    }

    private static void whirl(Vec3 at, Vec3 nor, float from, float to, int life, int[] c, float spin, float alpha) {
        CineFX.add(life, (b, t) -> {
            float k = ease((double)(t / (float)life));
            float a = alpha * Math.min(1.0F, t / 3.0F) * sat((double)((float)life - t) / ((double)life * 0.45));
            float s = Mth.lerp(k, from, to);
            b.disc(MAW, at, nor, s * 1.05F, t * spin * 0.8F, c[0], a * 0.9F);
            b.disc(VORTEX, at, nor, s, t * spin, c[1], a);
            b.disc(VORTEX, at.add(nor.scale(0.05)), nor, s * 0.66F, t * spin * 1.7F, c[2], a * 0.85F);
        });
    }

    private static void crown(Vec3 at, float r0, float r1, float tall, int life, RenderType k, int col, float alpha, float lean) {
        int seed = CineFX.R.nextInt(999);
        int m = GarouTune.level() == 0 ? 14 : 26;
        CineFX.add(life, (b, t) -> {
            float q = ease((double)(t / (float)life));
            float r = Mth.lerp(q, r0, r1);
            float h = tall * (float)Math.sin(Math.PI * Math.pow((double)sat((double)(t / (float)life)), 0.62));
            float a = alpha * sat((double)((float)life - t) / ((double)life * 0.55));
            Vec3 l0 = null;
            Vec3 l1 = null;

            for (int i = 0; i <= m; i++) {
                double an = (double)i * Math.PI * 2.0 / (double)m;
                float x = 0.7F + 0.6F * hash(seed + i % m);
                Vec3 d = new Vec3(Math.cos(an), 0.0, Math.sin(an));
                Vec3 p0 = at.add(d.scale((double)r));
                Vec3 p1 = at.add(d.scale((double)(r + lean * h * x))).add(0.0, (double)(h * x), 0.0);
                if (l0 != null) {
                    quad(b, k, l0, p0, p1, l1, (float)i * 0.22F, 0.55F, (float)(i + 1) * 0.22F, 0.03F, col, a, a);
                }

                l0 = p0;
                l1 = p1;
            }
        });
    }

    private static void helix(Vec3 a, Vec3 d, float r0, float r1, float turns, int arms, int life, float spin, float w, int[] c, float alpha) {
        Vec3 z = d.normalize();
        Vec3 x = perp(z);
        Vec3 y = z.cross(x);
        int m = 22;
        CineFX.add(life, (b, t) -> {
            float in = ease((double)t / Math.min(6.0, (double)life * 0.5));
            float tail = sat(((double)t - (double)life * 0.45) / ((double)life * 0.55));
            float al = alpha * (1.0F - tail * tail);

            for (int j = 0; j < arms; j++) {
                List<Vec3> p = new ArrayList<>();

                for (int i = 0; i <= m; i++) {
                    double u = (double)tail * 0.6 + ((double)in - (double)tail * 0.6) * (double)i / (double)m;
                    double an = (double)j * Math.PI * 2.0 / (double)arms + u * (double)turns * 6.283 - (double)(t * spin);
                    float r = Mth.lerp((float)u, r0, r1);
                    p.add(a.add(d.scale(u)).add(x.scale(Math.cos(an) * (double)r)).add(y.scale(Math.sin(an) * (double)r)));
                }

                strip(b, POOL, p, w * 1.5F, -t * 0.1F, 1.6F - t * 0.1F, c[0], al * 0.7F, null);
                strip(b, WATER, p, w * 1.3F, -t * 0.2F, 1.6F - t * 0.2F, c[1], al, null);
                strip(b, CineFX.STREAK, p, w * 0.32F, 0.0F, 1.0F, c[j % 2 == 0 ? 3 : 2], al, null);
            }
        });
    }

    private static void gust(Vec3 at, Vec3 way, double wide, double len, int life, double count, int[] c, float w) {
        Vec3 z = way.normalize();
        Vec3 x = perp(z);
        Vec3 y = z.cross(x);
        int m = Math.max(2, n(at, count));
        int seed = CineFX.R.nextInt(9999);
        CineFX.add(life, (b, t) -> {
            float q = ease((double)(t / (float)life));
            float a = 1.0F - sat(((double)t - (double)life * 0.35) / ((double)life * 0.65));

            for (int i = 0; i < m; i++) {
                double an = (double)i * 2.4 + (double)seed;
                double r = wide * Math.sqrt((double)hash(seed + i)) * (0.55 + 0.45 * (double)q);
                double s = len * (0.65 + 0.6 * (double)hash(seed + i + 50));
                Vec3 o = at.add(x.scale(Math.cos(an) * r)).add(y.scale(Math.sin(an) * r * 0.8));
                Vec3 h = o.add(z.scale(s * (double)q + 0.5));
                Vec3 g = o.add(z.scale(s * Math.max(0.0, (double)q * 1.5 - 0.62)));
                Vec3 k = z.cross(h.subtract(b.eye));
                if (!(k.lengthSqr() < 1.0E-6)) {
                    k = k.normalize().scale((double)w * (0.7 + 0.7 * (double)hash(seed + i + 90)));
                    float f = a * sat((h.distanceTo(b.eye) - 0.8) / 1.5);
                    quad(b, RIP, g.add(k), h.add(k), h.subtract(k), g.subtract(k), 0.0F, 0.0F, 1.0F, 1.0F, c[0], f * 0.5F, f * 0.5F);
                    quad(b, TEAR, g.add(k), h.add(k), h.subtract(k), g.subtract(k), 0.0F, 0.0F, 1.0F, 1.0F, c[i % 3 == 0 ? 3 : i % 3], f * 0.8F, f);
                }
            }
        });
    }

    private static void fan(
        RenderType dark, RenderType light, Vec3 at, Vec3 x, Vec3 y, double a0, double a1, float r0, float r1, float grow, int life, int[] c, float alpha
    ) {
        int m = GarouTune.level() == 0 ? 12 : 24;
        CineFX.add(
            life,
            (b, t) -> {
                float head = ease((double)(t / 3.0F));
                float tail = sat((double)(t - 2.0F) / ((double)life - 2.0)) * 0.7F;
                float out = alpha * (1.0F - sat(((double)t - (double)life * 0.4) / ((double)life * 0.6)));
                float g = grow * ease((double)(t / (float)life));
                if (!(head <= tail)) {
                    for (int l = 0; l < 3; l++) {
                        Vec3 lo = null;
                        Vec3 li = null;
                        float lu = 0.0F;
                        float in = l == 2 ? Mth.lerp(0.55F, r0, r1) : r0;

                        for (int i = 0; i <= m; i++) {
                            float u = tail + (head - tail) * (float)i / (float)m;
                            float w = (float)Math.sin(Math.PI * Math.pow((double)u, 1.2)) * 0.93F + 0.07F;
                            double a = a0 + (a1 - a0) * (double)u;
                            Vec3 d = x.scale(Math.cos(a)).add(y.scale(Math.sin(a)));
                            Vec3 po = at.add(d.scale((double)(r1 + g)));
                            Vec3 pi = at.add(d.scale((double)(r1 + g - (r1 - in) * w)));
                            if (lo != null) {
                                quad(
                                    b,
                                    l == 0 ? dark : light,
                                    lo,
                                    po,
                                    pi,
                                    li,
                                    lu * 1.6F - t * 0.05F * (float)l,
                                    0.03F,
                                    u * 1.6F - t * 0.05F * (float)l,
                                    0.97F,
                                    l == 0 ? c[0] : (l == 1 ? c[1] : c[2]),
                                    out * (0.3F + 0.7F * lu),
                                    out * (0.3F + 0.7F * u)
                                );
                            }

                            lo = po;
                            li = pi;
                            lu = u;
                        }
                    }
                }
            }
        );
    }

    private static void feathers(Vec3 at, Vec3 v, double wide, double count, int life, int[] c) {
        int m = n(at, count);
        int seed = CineFX.R.nextInt(9999);
        if (m != 0) {
            CineFX.add(
                life,
                (b, t) -> {
                    float a = Math.min(1.0F, t / 2.0F) * sat((double)((float)life - t) / ((double)life * 0.5));

                    for (int i = 0; i < m; i++) {
                        double go = (1.0 - Math.exp((double)(-t) * 0.16)) / 0.16;
                        double s = (double)hash(seed + i) * 6.28;
                        double sway = Math.sin((double)t * 0.32 + s) * 0.22;
                        Vec3 d = new Vec3(Math.cos((double)i * 2.4 + s), 0.5 * (double)hash(seed + i + 30) + 0.1, Math.sin((double)i * 2.4 + s))
                            .scale(wide * (0.05 + 0.09 * (double)hash(seed + i + 60)));
                        Vec3 p = at.add(v.add(d).scale(go))
                            .add(sway, -0.0045 * (double)t * (double)t * (0.4 + (double)hash(seed + i + 80)), Math.cos((double)t * 0.27 + s) * 0.2);
                        Vec3 x = new Vec3(Math.cos((double)t * 0.21 + s), Math.sin((double)t * 0.33 + s) * 0.7, Math.sin((double)t * 0.21 + s))
                            .normalize()
                            .scale(0.16);
                        Vec3 y = x.cross(Y).normalize().scale(0.045);
                        b.solid(p.subtract(x), p.add(y), p.add(x), p.subtract(y), i % 3 == 0 ? c[1] : c[0], a);
                        b.plane(CineFX.STREAK, p, x.scale(1.2), y.scale(0.5), c[2], a * 0.7F);
                    }
                }
            );
        }
    }

    private static void ball(CineFX.Brush b, Vec3 m, float size, float a, float flow, int[] c) {
        if (!(a < 0.01F) && !(size < 0.04F)) {
            int U = 18;
            int V = 10;
            VertexConsumer o = b.out.getBuffer(SKY);
            Vec3[][] g = new Vec3[V + 1][U + 1];

            for (int j = 0; j <= V; j++) {
                for (int i = 0; i <= U; i++) {
                    double la = (double)j * Math.PI / (double)V - (Math.PI / 2);
                    double lo = (double)i * Math.PI * 2.0 / (double)U;
                    g[j][i] = m.add(new Vec3(Math.cos(la) * Math.cos(lo), Math.sin(la), Math.cos(la) * Math.sin(lo)).scale((double)size));
                }
            }

            for (int j = 0; j < V; j++) {
                for (int i = 0; i < U; i++) {
                    Vec3 q = g[j][i].add(g[j + 1][i + 1]).scale(0.5);
                    if (!(q.subtract(m).dot(b.eye.subtract(q)) < -0.12 * (double)size * (double)size) || !(b.eye.distanceTo(m) > (double)size)) {
                        int[][] z = new int[][]{{j, i}, {j, i + 1}, {j + 1, i + 1}, {j + 1, i}};

                        for (int[] k : z) {
                            Vec3 p = g[k[0]][k[1]];
                            b.v(
                                o,
                                p.x,
                                p.y,
                                p.z,
                                (float)k[1] * 2.0F / (float)U + flow,
                                (float)k[0] * 1.0F / (float)V + flow * 0.4F,
                                16777215,
                                a
                            );
                        }
                    }
                }
            }

            b.board(CineFX.RING, m, size * 1.16F, 0.0F, c[2], a * 0.9F);
        }
    }

    private static void globe(Function<Float, Vec3> at, float from, float to, int life, int[] c, float alpha) {
        CineFX.add(
            life,
            (b, t) -> ball(
                    b,
                    at.apply(b.partial),
                    Mth.lerp(ease((double)(t / (float)life)), from, to),
                    alpha * (1.0F - sat(((double)t - (double)life * 0.45) / ((double)life * 0.55))),
                    t * 0.01F,
                    c
                )
        );
    }

    private static void galaxy(Function<Float, Vec3> at, Vec3 nor, float size, int life, float spin, float alpha) {
        CineFX.add(life, (b, t) -> {
            float in = ease((double)t / ((double)life * 0.3));
            float a = alpha * in * sat((double)((float)life - t) / ((double)life * 0.4));
            Vec3 p = at.apply(b.partial);
            b.disc(HUSH, p, nor, size * in * 1.1F, 0.0F, 328463, a * 0.72F);
            float dim = size > 3.0F ? 0.42F : (size > 1.7F ? 0.6F : 0.78F);
            b.disc(GALAXY, p, nor, size * in, t * spin, 13221631, a * dim);
            b.disc(GALAXY, p.add(nor.normalize().scale(0.04)), nor, size * in * 0.7F, t * spin * 1.4F, 8161023, a * dim * 0.55F);
        });
    }

    private static void gate(Function<Float, Vec3> at, Vec3 nor, float size, int life, int[] c) {
        Vec3 z = nor.normalize();
        Vec3 x = perp(z);
        Vec3 y = z.cross(x);
        int seed = CineFX.R.nextInt(999);
        CineFX.add(life, (b, t) -> {
            float in = ease((double)t / 3.5);
            float out = sat((double)(((float)life - t) / 4.0F));
            float r = size * in * (0.35F + 0.65F * out);
            float a = Math.min(1.0F, t) * Math.min(1.0F, out * 1.6F);
            Vec3 p = at.apply(b.partial);
            VertexConsumer o = b.out.getBuffer(SKY);
            int m = 20;

            for (int i = 0; i < m; i++) {
                double q0 = (double)i * Math.PI * 2.0 / (double)m;
                double q1 = (double)(i + 1) * Math.PI * 2.0 / (double)m;
                Vec3 e0 = p.add(x.scale(Math.cos(q0) * (double)r)).add(y.scale(Math.sin(q0) * (double)r));
                Vec3 e1 = p.add(x.scale(Math.cos(q1) * (double)r)).add(y.scale(Math.sin(q1) * (double)r));
                Vec3 look = p.subtract(b.eye).normalize();
                float u = (float)(look.x + look.z) * 0.4F + (float)seed * 0.13F;
                float v = (float)look.y * 0.4F;
                b.v(o, p.x, p.y, p.z, u, v, 16777215, a);
                b.v(o, e0.x, e0.y, e0.z, u + (float)Math.cos(q0) * 0.16F, v + (float)Math.sin(q0) * 0.16F, 16777215, a);
                b.v(o, e1.x, e1.y, e1.z, u + (float)Math.cos(q1) * 0.16F, v + (float)Math.sin(q1) * 0.16F, 16777215, a);
                b.v(o, p.x, p.y, p.z, u, v, 16777215, a);
            }

            b.disc(VORTEX, p, z, r * 1.24F, t * 0.42F, c[1], a);
            b.disc(CineFX.RING, p, z, r * 1.13F, 0.0F, c[3], a);
            b.disc(CineFX.RING, p.subtract(z.scale(0.05)), z, r * 1.34F, 0.0F, c[1], a * 0.7F);
        });
        WangLens.ripple(at.apply(1.0F), size * 3.2F, 0.8F, 10);
    }

    private static void drops(Vec3 at, Vec3 way, double speed, double count, int[] c) {
        for (int i = n(at, count); i > 0; i--) {
            CineFX.spark(
                at,
                way.scale(speed * (0.3 + (double)rnd())).add(CineFX.ball().scale(0.17)).add(0.0, 0.1, 0.0),
                0.028F + 0.03F * rnd(),
                1.2F,
                15 + CineFX.R.nextInt(9),
                c[1 + i % 3],
                0.034F
            );
        }
    }

    private static void splash(Vec3 at, float k, int[] c) {
        crown(at, 0.2F, 1.7F * k, 0.9F * k, 13, POOL, mix(c[0], c[1], 0.4), 0.7F, 0.5F);
        crown(at, 0.2F, 1.8F * k, 1.05F * k, 13, WATER, c[2], 0.95F, 0.55F);
        drops(at.add(0.0, 0.2, 0.0), Y, 0.3 * (double)k, (double)(12.0F * k), c);
    }

    private static void boulders(Vec3 at, double r, double count, double up) {
        for (int i = n(at, count); i > 0; i--) {
            double a = (double)rnd() * 6.283;
            double d = r * (0.35 + 0.75 * (double)rnd());
            Vec3 p = CineFX.under(at.add(Math.cos(a) * d, 0.8, Math.sin(a) * d));
            CineFX.Chunk k = CineFX.chunk(
                CineFX.ground(p),
                p.add(0.0, 0.2, 0.0),
                new Vec3(Math.cos(a) * 0.05, up * (0.6 + 0.7 * (double)rnd()), Math.sin(a) * 0.05),
                0.35F + 0.5F * rnd(),
                40 + CineFX.R.nextInt(26)
            );
            if (k != null) {
                k.spin *= 0.5F;
            }
        }
    }

    static void blow(Vec3 at, Vec3 dir, int power, int f) {
        if (power != 4 && !CineFX.capturing()) {
            hit(at, dir, power, f, pal(f));
        }
    }

    private static void hit(Vec3 at, Vec3 dir, int power, int f, int[] c) {
        Vec3 way = dir.lengthSqr() < 0.01 ? new Vec3(0.0, 0.0, 1.0) : dir.normalize();
        Vec3 g = CineFX.under(at);
        boolean low = at.y - g.y < 1.7;
        float k = power >= 5 ? 0.85F : (power >= 3 ? 1.3F : (power == 2 ? 0.95F : 0.66F));
        Vec3 x = perp(way);
        Vec3 up = way.cross(x);
        switch (f) {
            case 90:
                for (int i = 0; i < (power >= 3 ? 3 : 2); i++) {
                    int j = i;
                    Vec3 p = at.add(way.scale(0.35 * (double)i));
                    later(1 + i * 2, () -> CineFX.add(9, (b, t) -> {
                            float q = ease((double)(t / 9.0F));
                            float a = 1.0F - t / 9.0F;
                            b.disc(CineFX.RING, p, way, k * (0.25F + (0.9F - (float)j * 0.2F) * q), 0.0F, c[j == 0 ? 3 : 2], a * 0.9F);
                        }));
                }

                drops(at, way, 0.34 * (double)k, (double)(9.0F * k), c);
                if (power >= 3) {
                    fan(
                        POOL,
                        WATER,
                        at.subtract(way.scale(0.5)),
                        way,
                        up.scale((double)rnd() < 0.5 ? 1.0 : -1.0).add(x.scale(0.4)).normalize(),
                        -0.9,
                        1.1,
                        0.5F,
                        1.35F,
                        0.7F,
                        10,
                        c,
                        0.9F
                    );
                    if (low) {
                        splash(g.add(way.scale(0.4)), 0.7F, c);
                    }
                }
                break;
            case 91:
                inked(at, 0.75F * k, 5, c);
                press(at, way, 1.05F * k, 7, c, 0.9F);
                gust(at, way, 0.35 * (double)k, 1.9 * (double)k, 7, (double)(5.0F * k), c, 0.1F);
                spray(at, way, 0.2, 0.55 * (double)k, (double)(8.0F * k), c, 7, 0.012F);
                break;
            case 92:
                gash(at.subtract(way.scale(0.1)), MC.gameRenderer.getMainCamera().getPosition().subtract(at).normalize(), 0.95F * k, power >= 3 ? 12 : 9, c);
                spray(at, way, 0.24, 0.45 * (double)k, (double)(8.0F * k), c, 9, 0.02F);
                if (power >= 3) {
                    gust(at, way, 0.5, 2.2, 8, 6.0, c, 0.08F);
                }
                break;
            case 93:
                whirl(at, way, 0.2F, 1.25F * k, 10, c, power % 2 == 0 ? -0.85F : 0.85F, 0.95F);
                spray(at, way, 0.16, 0.5 * (double)k, (double)(6.0F * k), c, 9, 0.0F);
                if (power >= 3) {
                    helix(at.subtract(way.scale(0.2)), way.scale(2.2 * (double)k), 0.15F, 0.75F, 1.3F, 3, 10, 0.7F, 0.08F, c, 1.0F);
                }
                break;
            case 94:
                CineFX.add(5, (b, t) -> {
                    float a = 1.0F - t / 5.0F;
                    b.board(CineFX.FLARE, at, 0.85F * k * (0.4F + a), 0.78F, c[3], a);
                    b.board(CineFX.GLOW, at, 0.5F * k, 0.0F, c[1], a);
                });
                Vec3 out = at.add(way.scale(0.7));
                zaps(out, 1.15 * (double)k, (double)(3.0F + 2.0F * k), 0.17F, 5, c);
                if (power >= 2) {
                    WangFX.glass(out, way, 0.55F * k, 10, 94);
                }

                if (power >= 3) {
                    CineFX.add(
                        8,
                        (b, t) -> {
                            float a = 1.0F - t / 8.0F;
                            List<Vec3> px = List.of(
                                at,
                                at.add(way.scale(1.8 * (double)ease((double)(t / 3.0F)))),
                                at.add(way.scale(3.4 * (double)ease((double)(t / 3.0F))))
                            );
                            strip(b, RIP, px, 0.6F * a, 0.0F, 1.0F, 327947, a, null);
                            strip(b, TEAR, px, 0.42F * a, 0.0F, 1.0F, c[1], a, null);
                        }
                    );
                }
                break;
            case 95:
                press(at, way, 1.7F * k, 9, c, 1.0F);
                later(2, () -> press(at.add(way.scale(0.5)), way, 2.3F * k, 9, c, 0.6F));
                smoke(at, 0.3, (double)(4.0F * k), 9208440, 0.5F, 16, 0.45F, 0.01);
                if (low && power >= 2) {
                    WangFX.dust(g, 1.1F * k, (int)(6.0F * k));
                    WangFX.rubble(g, 1.1F * k, (int)(4.0F * k));
                }

                if (power >= 3) {
                    inked(at, 1.5F, 5, c);
                }
                break;
            case 96:
                fan(
                    RIP,
                    TEAR,
                    at.subtract(way.scale(0.7)),
                    way,
                    up.scale(0.8).add(x.scale((double)rnd() < 0.5 ? 0.7 : -0.7)).normalize(),
                    -1.0,
                    1.0,
                    0.8F,
                    1.25F * k,
                    0.8F,
                    8,
                    c,
                    0.95F
                );
                feathers(at, way.scale(0.09), 1.0, (double)(3.0F * k), 24, c);
                if (power >= 3) {
                    press(at, way, 1.6F, 8, c, 0.8F);
                }
                break;
            default:
                galaxy(px -> at, way, 0.95F * k, power >= 3 ? 14 : 10, 0.4F, 1.0F);

                for (int i = n(at, (double)(5.0F * k)); i > 0; i--) {
                    star(
                        at.add(CineFX.ball().scale(0.2)),
                        way.scale(0.1 * (double)k).add(CineFX.ball().scale(0.09 * (double)k)),
                        0.14F + 0.16F * rnd(),
                        10 + CineFX.R.nextInt(10),
                        c
                    );
                }

                WangLens.ripple(at, 2.6F * k, 0.55F * k, 8);
                if (power >= 3) {
                    press(at, way, 1.9F, 9, c, 0.7F);
                }
        }

        float w = f == 95 ? 0.75F : (f == 97 ? 0.55F : (f == 90 ? 0.3F : 0.42F));
        WangLens.jolt(at, w * k);
        if (power >= 3 && f != 97) {
            WangLens.ripple(at, f == 95 ? 5.0F : 3.0F, f == 95 ? 1.0F : 0.55F, 9);
        }

        if (power >= 3 && f != 90) {
            WangLens.lines(at, 0.4F, 3);
        }
    }

    private static void score(int f, String x) {
        for (String q : x.split(" ")) {
            CLOCK.put(f + q.substring(0, q.indexOf(58)), q.substring(q.indexOf(58) + 1));
        }
    }

    static void poses() {
        for (Entry<String, String> e : CLOCK.entrySet()) {
            int f = Integer.parseInt(e.getKey().substring(0, 2));
            int n = 0;
            String ways = new String[]{"pru", "fdr", "rrd", "fpr", "fup", "dpd", "rfr", "ppu"}[f - 90];
            StringBuilder o = new StringBuilder();

            for (String q : e.getValue().split(",")) {
                int at = Integer.parseInt(q.substring(0, q.length() - 1));
                char w = e.getKey().endsWith("smash") ? 100 : (e.getKey().endsWith("grip") && n == 0 ? 102 : ways.charAt(n % 3));
                switch (q.charAt(q.length() - 1)) {
                    case 'A':
                    case 'R':
                        o.append('R').append(at).append(w).append(';');
                        break;
                    case 'B':
                    case 'L':
                        o.append('L').append(at).append(w).append(';');
                        break;
                    case 'l':
                        o.append('R').append(at).append("u;");
                        break;
                    case 'r':
                        o.append('L').append(at).append("u;");
                        break;
                    default:
                        o.append('R').append(at).append(w).append(";L").append(at).append(w).append(';');
                }

                n++;
            }

            Hands.acts(f, e.getKey().substring(2) + " " + o);
        }

        Hands.acts(91, "burst R2-9d;L2-9d;R12-17u;L12-17u");
        Hands.acts(93, "signature R2-8u;L2-8u;R11f");
        Hands.acts(
            97,
            "signature L6p;R11p;R15f",
            "ultimate R4-18u;L6-18u;R22-34p;L22-34p",
            "execution R10p;L18f;R24f;L30p;R36f;L46u;R66r;L66r;R76-96u;L76-96u;R98-111p;L98-111p"
        );
    }

    static void at(Strike.S s, String m, int t) {
        if (t >= 0 && !CineFX.capturing()) {
            int f = s.f;
            if (m.startsWith("shift")) {
                rite(s, t);
            } else {
                String b = CLOCK.get(f + m);
                if (b != null) {
                    for (String q : b.split(",")) {
                        int at = Integer.parseInt(q.substring(0, q.length() - 1));
                        if (t == Math.max(1, at - 3)) {
                            stroke(s, q.charAt(q.length() - 1), 5, size(f, m, at));
                        }
                    }
                }

                if (m.startsWith("dodge") || m.equals("dash") || m.equals("lunge")) {
                    rush(s, m, t);
                }

                if (echoing(s.e) <= 0) {
                    if (m.equals("execution")) {
                        finish(s, t);
                    } else {
                        cast(s, m, t);
                    }
                }
            }
        }
    }

    private static float size(int f, String m, int at) {
        float k = switch (f) {
            case 94 -> 0.95F;
            case 95 -> 1.35F;
            default -> 1.0F;
            case 97 -> 1.15F;
        };

        return k * switch (m) {
            case "slash5", "smash", "wave", "ultimate" -> 1.3F;
            case "execution" -> at > 45 ? 1.55F : 1.2F;
            case "flurry" -> 0.85F;
            default -> 1.0F;
        };
    }

    private static void rush(Strike.S s, String m, int t) {
        int f = s.f;
        int len = m.equals("dash") ? 11 : (m.equals("lunge") ? 7 : 6);
        if (t >= 1 && t <= len) {
            int[] c = tone(s.e, f);
            Vec3 v = s.e.getDeltaMovement();
            Vec3 way = v.horizontalDistanceSqr() > 0.01 ? v.normalize() : s.way;
            Vec3 mid = s.p(0.0, 1.0, 0.0);
            Vec3 foot = CineFX.under(mid);
            boolean low = s.at.y - foot.y < 0.6;
            switch (f) {
                case 90:
                    if (low && t % 2 == 1) {
                        Vec3 q = foot.add(0.0, 0.05, 0.0);
                        CineFX.add(13, (b, k) -> b.disc(CineFX.RING, q, Y, 0.3F + 0.9F * ease((double)(k / 13.0F)), 0.0F, c[2], (1.0F - k / 13.0F) * 0.75F));
                        drops(q, way.scale(-1.0), 0.2, 3.0, c);
                    }

                    if (t == 2) {
                        trail(s.e, f, 7, 0.55F, c);
                    }
                    break;
                case 91:
                    if (t % 3 == 1) {
                        shade(s.e, 7, 4850700, 0.55F);
                    }

                    if (t == 1) {
                        press(mid, way, 1.3F, 7, c, 0.6F);
                        if (low) {
                            WangFX.dust(foot, 0.7F, 4);
                        }
                    }
                    break;
                case 92:
                    if (low && t % 2 == 0) {
                        WangFX.dust(foot, 0.6F, 2);
                        Vec3 q = foot.add(0.0, 0.04, 0.0);
                        gash(q, way, s.side, 0.55F, 22, new int[]{657158, 2759698, 3812384, 0});
                    }

                    if (t == 2) {
                        gust(mid.subtract(way.scale(0.6)), way.scale(-1.0), 0.5, 1.6, 7, 4.0, c, 0.06F);
                    }
                    break;
                case 93:
                    if (t == 2) {
                        LivingEntity e = s.e;
                        int life = len + 5;
                        Vec3[] var10000 = new Vec3[]{null};
                        List<Vec3> path = new ArrayList<>();
                        CineFX.add(life, (b, k) -> {
                            if (path.size() >= 2) {
                                float a = sat((double)(((float)life - k) / 5.0F));
                                List<Vec3> p = smooth(path, 30);

                                for (int i = 0; i < 3; i++) {
                                    double ph = (double)i * 2.094 - (double)k * 0.5;
                                    strip(b, WATER, p, 0.16F, -k * 0.2F, 2.0F - k * 0.2F, c[1], a, (x, d, h, q) -> {
                                        double z = ph + (double)(q * 9.0F);
                                        return x.add(h.scale(Math.cos(z) * 0.62)).add(d.cross(h).scale(Math.sin(z) * 0.62));
                                    });
                                    strip(b, CineFX.STREAK, p, 0.045F, 0.0F, 1.0F, c[3], a, (x, d, h, q) -> {
                                        double z = ph + (double)(q * 9.0F);
                                        return x.add(h.scale(Math.cos(z) * 0.62)).add(d.cross(h).scale(Math.sin(z) * 0.62));
                                    });
                                }
                            }
                        }, () -> {
                            if (path.size() < len) {
                                path.add(mid(e, 1.0F));
                            }
                        });
                    }
                    break;
                case 94:
                    if (t % 2 == 1) {
                        shade(s.e, 6, 1443112, 0.8F);
                    }

                    if (t % 3 == 0) {
                        zap(mid.add(CineFX.ball().scale(0.4)), mid.subtract(way.scale(1.6)).add(CineFX.ball().scale(0.5)), 0.16F, 5, c);
                    }
                    break;
                case 95:
                    if (t == 1) {
                        press(mid, way, 1.8F, 8, c, 0.7F);
                    }

                    if (low && t % 3 == 0) {
                        WangFX.dust(foot, 1.0F, 4);
                        WangFX.rubble(foot, 0.8F, 2);
                    }
                    break;
                case 96:
                    if (t == 1) {
                        press(mid.subtract(way.scale(0.7)), way, 2.1F, 9, c, 0.8F);
                        feathers(mid, way.scale(-0.05), 1.3, 5.0, 26, c);
                        gust(mid.subtract(way.scale(0.4)), way.scale(-1.0), 0.9, 2.6, 9, 7.0, c, 0.09F);
                        if (low) {
                            WangFX.dust(foot, 1.0F, 5);
                        }
                    }
                    break;
                default:
                    if (t == 1) {
                        gate(p -> mid, way, 0.95F, 9, c);
                        shade(s.e, 9, 1840720, 0.7F);
                    }

                    if (t == 2) {
                        trail(s.e, f, 8, 0.8F, c);
                    }

                    if (t == len) {
                        WangLens.ripple(mid, 3.0F, 0.6F, 8);
                    }
            }
        }
    }

    private static void trail(LivingEntity e, int f, int run, float w, int[] c) {
        if (!own(e)) {
            List<Vec3> path = new ArrayList<>();
            CineFX.add(run + 7, (b, t) -> {
                if (path.size() >= 2) {
                    List<Vec3> p = new ArrayList<>(path);
                    if (t < (float)run) {
                        p.add(mid(e, b.partial));
                    }

                    paint(b, f, smooth(p, 28), w * 1.7F, 1.0F - sat((double)((t - (float)run) / 7.0F)), t, c);
                }
            }, () -> {
                if (path.size() < run) {
                    path.add(mid(e, 1.0F));
                }
            });
        }
    }

    private static void cast(Strike.S s, String m, int t) {
        int f = s.f;
        int[] c = pal(f);
        switch (f) {
            case 90:
                if (m.equals("signature") && t == 1) {
                    ring(s, c, 18);
                }

                if (m.equals("ultimate") && t == 2) {
                    helix(s.at, new Vec3(0.0, 2.4, 0.0), 1.5F, 0.6F, 1.6F, 3, 16, 0.3F, 0.16F, c, 0.9F);
                }

                if (m.equals("counter") && t == 2) {
                    fan(POOL, WATER, s.p(0.1, 1.35, 0.0), s.way, s.side.scale(-0.8).add(0.0, 0.6, 0.0), 1.3, -1.1, 0.75F, 1.2F, 0.2F, 11, c, 0.9F);
                }
                break;
            case 91:
                if (m.equals("burst") && t >= 2 && t <= 9 && t % 2 == 0) {
                    Vec3 p = s.p(0.0, 0.3, 0.0);

                    for (int i = n(p, 5.0); i > 0; i--) {
                        Vec3 o = CineFX.ball().multiply(1.0, 0.3, 1.0).normalize().scale(2.4);
                        CineFX.spark(p.add(o), o.scale(-0.13), 0.035F, 2.0F, 9, c[1], 0.0F);
                    }

                    smoke(s.at.add(0.0, 0.2, 0.0), 0.7, 2.0, c[0], 0.4F, 18, 0.55F, 0.02);
                }

                if (m.equals("signature") && t == 4) {
                    shade(s.e, 14, 5899792, 0.7F);
                    press(s.p(0.0, 1.0, 0.0), s.way, 1.4F, 8, c, 0.8F);
                }
                break;
            case 92:
                if (m.equals("burst") || m.equals("ultimate")) {
                    int a = m.equals("burst") ? 4 : 6;
                    int z = m.equals("burst") ? 18 : 25;
                    if (t >= a && t <= z && t % 3 == 0) {
                        double q = (double)t * 1.9;
                        Vec3 x = new Vec3(Math.cos(q), 0.12 * Math.sin(q * 2.0), Math.sin(q));
                        fan(
                            GASH,
                            CLAW,
                            s.p(0.0, 0.7 + 0.5 * (double)(t / 3 % 3), 0.0),
                            x,
                            new Vec3(-x.z, 0.15 * Math.cos(q), x.x),
                            0.0,
                            3.9,
                            1.4F,
                            2.5F,
                            1.3F,
                            9,
                            c,
                            0.9F
                        );
                    }
                }
                break;
            case 93:
                if (m.equals("ultimate") && t == 30) {
                    drill(s, 8, c);
                }

                if (m.equals("smash") && t == 9 || m.equals("slash5") && t == 7) {
                    drill(s, 5, c);
                }

                if ((m.equals("wave") || m.equals("grip")) && t == 3) {
                    whirl(s.p(0.9, 1.25, 0.0), s.way, 1.6F, 0.3F, 7, c, 0.9F, 0.9F);
                }
                break;
            case 94:
                if (m.equals("signature") && t >= 3 && t <= 9 && t % 2 == 1) {
                    Vec3 p = hand(s, 0);
                    zap(p, p.add(CineFX.ball().scale(0.7)), 0.12F, 4, c);
                }

                if (m.equals("ultimate") && t >= 8 && t <= 26 && t % 2 == 0) {
                    shade(s.e, 7, 1837112, 0.6F);
                }
                break;
            case 95:
                if ((m.equals("signature") || m.equals("smash")) && t == 3) {
                    WangFX.stones(s.at, 3.4F, (int)(10.0F * GarouTune.power()), 12, 0.02F);
                }
                break;
            case 96:
                if ((m.equals("wave") || m.equals("signature")) && t == 3) {
                    smoke(s.p(-0.6, 1.4, 0.0), 0.8, 3.0, 14207188, 0.4F, 10, 0.3F, 0.0);
                }
                break;
            default:
                if (m.equals("wave") && t == 2 || m.equals("slash5") && t == 2) {
                    orb(s, 0, 7, 0.34F, c);
                }

                if (m.equals("smash") && t == 2) {
                    orb(s, 0, 10, 0.5F, c);
                }
        }
    }

    private static void ring(Strike.S s, int[] c, int life) {
        LivingEntity e = s.e;
        CineFX.add(
            life,
            (b, t) -> {
                float a = Math.min(1.0F, t / 3.0F) * sat((double)(((float)life - t) / 4.0F)) * (own(e) ? 0.4F : 1.0F);
                Vec3 m = e.getPosition(b.partial).add(0.0, 1.25, 0.0);

                for (int j = 0; j < 3; j++) {
                    List<Vec3> p = new ArrayList<>();
                    double tilt = (double)(j - 1) * 0.55;
                    double ph = (double)t * (0.42 + (double)j * 0.05) + (double)j * 2.1;

                    for (int i = 0; i <= 26; i++) {
                        double q = ph + (double)i * 0.19;
                        p.add(
                            m.add(
                                Math.cos(q) * (1.15 + 0.1 * (double)j),
                                Math.sin(q) * tilt + 0.12 * Math.sin(q * 3.0 + (double)t * 0.3),
                                Math.sin(q) * (1.15 + 0.1 * (double)j)
                            )
                        );
                    }

                    strip(b, POOL, p, 0.17F, -t * 0.1F, 1.3F - t * 0.1F, mix(c[0], c[1], 0.4), a * 0.7F, null);
                    strip(b, WATER, p, 0.16F, -t * 0.18F, 1.3F - t * 0.18F, c[2], a, null);
                    strip(b, CineFX.STREAK, p, 0.03F, 0.0F, 1.0F, c[3], a, null);
                }
            }
        );
    }

    private static void drill(Strike.S s, int life, int[] c) {
        LivingEntity e = s.e;
        CineFX.add(
            life + 4,
            (b, t) -> {
                float a = Math.min(1.0F, t / 2.0F) * sat((double)(((float)(life + 4) - t) / 4.0F));
                Vec3 w = Vec3.directionFromRotation(0.0F, e.getViewYRot(b.partial));
                Vec3 p = limb(e, 0, e.getPosition(b.partial).add(0.0, 1.3, 0.0).add(w.scale(0.9)));
                Vec3 x = perp(w);
                Vec3 y = w.cross(x);

                for (int i = 0; i < 5; i++) {
                    float k = (float)i / 4.0F;
                    b.disc(
                        i % 2 == 0 ? VORTEX : MAW,
                        p.subtract(w.scale((double)k * 1.5 - 0.25)),
                        w,
                        0.22F + k * 0.85F,
                        t * (1.1F - 0.12F * (float)i),
                        i % 2 == 0 ? c[i == 0 ? 3 : 1] : c[0],
                        a
                    );
                }

                for (int j = 0; j < 3; j++) {
                    List<Vec3> q = new ArrayList<>();

                    for (int i = 0; i <= 18; i++) {
                        double u = 1.0 - (double)i / 18.0;
                        double an = (double)j * 2.094 + u * 7.0 - (double)t * 1.1;
                        q.add(p.subtract(w.scale(u * 1.8 - 0.4)).add(x.scale(Math.cos(an) * u * 0.95)).add(y.scale(Math.sin(an) * u * 0.95)));
                    }

                    strip(b, CineFX.STREAK, q, 0.07F, 0.0F, 1.0F, c[2], a, null);
                }
            }
        );
    }

    private static void orb(Strike.S s, int limb, int life, float size, int[] c) {
        LivingEntity e = s.e;
        CineFX.add(life, (b, t) -> {
            Vec3 p = limb(e, limb, null);
            if (p == null || own(e)) {
                p = e.getEyePosition(b.partial).add(e.getViewVector(b.partial).scale(1.1)).add(0.0, -0.45, 0.0);
            }

            float kx = size * ease((double)(t / 5.0F)) * (1.0F + 0.08F * Mth.sin(t * 2.3F));
            float a = sat((double)(((float)life - t) / 2.0F));
            ball(b, p, kx * 0.62F, a, t * 0.02F, c);
            b.board(CineFX.GLOW, p, kx * 2.1F, 0.0F, c[1], a * 0.8F);
            b.board(CineFX.FLARE, p, kx * 1.6F, t * 0.1F, c[3], a * 0.8F);
        });
        int[] k = new int[]{0};
        CineFX.add(life - 2, (b, t) -> {
        }, () -> {
            if (k[0]++ % 2 == 0) {
                Vec3 p = limb(e, limb, mid(e, 1.0F));

                for (int i = n(p, 2.5); i > 0; i--) {
                    Vec3 o = CineFX.ball().normalize().scale(1.1);
                    CineFX.spark(p.add(o), o.scale(-0.16), 0.028F, 1.6F, 6, c[2], 0.0F);
                }
            }
        });
    }

    private static void rite(Strike.S s, int t) {
        Client.View v = Client.VIEWS.get(s.e.getId());
        int to = v != null && Garou.is(v.packet().target()) ? v.packet().target() : s.f;
        int i = to - 90;
        int r = GarouArt.REVEAL[i];
        int[] c = pal(to);
        Vec3 m = s.p(0.0, 1.1, 0.0);
        Vec3 g = CineFX.under(s.at.add(0.0, 0.5, 0.0));
        LivingEntity e = s.e;
        boolean mine = e == MC.player;
        float k = sat((double)((float)t / (float)r));
        if (t == 1 && mine) {
            if (i >= 3) {
                CineFX.dusk(new float[]{0.0F, 0.0F, 0.0F, 0.25F, 0.45F, 0.35F, 0.4F, 0.78F}[i], r + 14, mix(0, c[0], 0.9));
            }

            if (i >= 4) {
                WangLens.rim(0.35F + 0.06F * (float)i, r);
            }
        }

        if (t < r) {
            switch (to) {
                case 90:
                    if (t == 2) {
                        helix(s.at, new Vec3(0.0, 2.3, 0.0), 1.35F, 0.35F, 1.5F, 2, r + 4, 0.16F, 0.12F, c, 0.9F);
                    }

                    if (t % 6 == 3) {
                        Vec3 q = g.add(0.0, 0.05, 0.0);
                        CineFX.add(18, (b, z) -> b.disc(CineFX.RING, q, Y, 0.4F + 2.2F * ease((double)(z / 18.0F)), 0.0F, c[2], (1.0F - z / 18.0F) * 0.7F));
                    }
                    break;
                case 91:
                    if (t % 2 == 0) {
                        smoke(g.add(0.0, 0.2, 0.0), 0.8, 2.4, mix(c[0], c[1], 0.2), 0.5F, 24, 0.6F, 0.035);
                    }

                    if (t % 5 == 0) {
                        press(m, Y, 1.0F + 1.5F * k, 8, c, 0.35F + 0.4F * k);
                    }

                    if (t == r - 7) {
                        glint(e, 12, c);
                    }
                    break;
                case 92:
                    if (t % 3 == 0) {
                        gash(m.add(CineFX.ball().scale(0.9)), CineFX.ball().normalize(), 0.4F + 0.5F * k, 10, c);
                    }

                    if (t % 6 == 0) {
                        WangFX.dust(g, 0.8F, 5);
                        gust(g.add(0.0, 0.3, 0.0), Y, 1.1, 2.2, 10, 5.0, c, 0.06F);
                    }

                    if (t == r - 6) {
                        glint(e, 12, c);
                    }
                    break;
                case 93:
                    if (t == 2) {
                        whirl(g.add(0.0, 0.07, 0.0), Y, 0.6F, 3.4F, r + 10, c, 0.34F, 0.85F);
                    }

                    if (t == 6) {
                        helix(s.at, new Vec3(0.0, 3.0, 0.0), 1.9F, 0.5F, 2.2F, 3, r, 0.34F, 0.15F, c, 1.0F);
                    }

                    if (t % 4 == 0) {
                        inward(m, 3.0, 5.0, c);
                    }
                    break;
                case 94:
                    if (t % 2 == 0) {
                        zap(limb(e, CineFX.R.nextInt(4), m), m.add(CineFX.ball().scale(0.8 + 1.3 * (double)k)), 0.12F + 0.1F * k, 5, c);
                    }

                    if (t % 7 == 0) {
                        WangFX.rift(m.add(CineFX.ball().multiply(1.6, 1.0, 1.6)), CineFX.ball(), 0.5F + 0.6F * k, 16, 94, 0.5F);
                    }

                    if (t % 4 == 0) {
                        smoke(m, 0.5, 2.0, 656148, 0.6F, 20, 0.75F, 0.01);
                    }

                    if (t == r - 8) {
                        glint(e, 14, c);
                    }
                    break;
                case 95:
                    if (t == 3) {
                        WangFX.stones(s.at, 4.6F, (int)(26.0F * GarouTune.power()), r, 0.004F);
                    }

                    if (t == 14 || t == 18 || t == 22 || t == 26) {
                        WangFX.cracks(g, 1.6F + 0.09F * (float)t, 60, 95, 0.6F);
                        crown(g, 0.6F, 2.6F + 0.06F * (float)t, 1.1F, 14, RIP, 9076080, 0.7F, 0.4F);
                        WangFX.dust(g, 1.4F, 8);
                        WangLens.jolt(m, 0.5F);
                    }

                    if (t % 5 == 0) {
                        press(m, Y, 2.0F + 1.6F * k, 9, c, 0.4F);
                    }

                    if (t == r - 7) {
                        glint(e, 14, c);
                    }
                    break;
                case 96:
                    if (t % 4 == 0) {
                        crown(g, 2.7F, 1.0F, 2.6F, 12, TEAR, c[1], 0.35F + 0.4F * k, 0.12F);
                        inward(m, 2.6, 4.0, c);
                    }

                    if (t == 8 || t == 18 || t == 28) {
                        feathers(m, new Vec3(0.0, 0.07, 0.0), 2.0, 7.0, 34, c);
                    }

                    if (t % 5 == 2) {
                        smoke(m, 0.7, 2.0, c[0], 0.6F, 18, 0.7F, 0.015);
                    }

                    if (t == r - 7) {
                        glint(e, 14, c);
                    }
                    break;
                default:
                    if (t == 4) {
                        galaxy(p -> g.add(0.0, 0.08, 0.0), Y, 5.2F, r + 26, 0.045F, 0.95F);
                    }

                    if (t == 8) {
                        heavens(e, r + 18, c);
                    }

                    if (t == 14) {
                        WangLens.hole(m, 1.3F, r - 12);
                        WangFX.stones(s.at, 5.0F, (int)(16.0F * GarouTune.power()), r, 0.003F);
                    }

                    if (t == 18) {
                        CineFX.add(
                            r - 14,
                            (b, z) -> {
                                float qx = ease((double)(z / ((float)r - 18.0F)));
                                ball(
                                    b,
                                    e.getPosition(b.partial).add(0.0, 1.05, 0.0),
                                    2.3F - 0.85F * qx,
                                    0.62F * qx * sat((double)(((float)(r - 14) - z) / 4.0F)) * (float)(own(e) ? 0 : 1),
                                    z * 0.012F,
                                    c
                                );
                            }
                        );
                    }

                    if (t % 3 == 0) {
                        inward(m, 4.5, 4.0, c);
                    }
            }
        }

        if (t == r - 2 && i >= 3) {
            WangLens.ripple(m, 6.0F, -0.7F, 5);
        }

        if (t == r) {
            reveal(to, m, g, s.way, c);
            if (mine) {
                flash(m, c[1], i >= 4 ? 2 : 1);
                WangLens.jolt(m, 0.8F + 0.25F * (float)i);
            }

            WangLens.ripple(m, (float)(4 + 2 * i), 0.7F + 0.16F * (float)i, 14);
        }

        if (t == r + 6 && to == 97) {
            WangLens.ripple(m, 18.0F, 1.2F, 22);
        }
    }

    private static void reveal(int f, Vec3 m, Vec3 g, Vec3 way, int[] c) {
        switch (f) {
            case 90:
                splash(g, 1.6F, c);
                break;
            case 91:
                press(m, Y, 4.2F, 11, c, 1.0F);
                gust(m, way, 0.8, 3.4, 10, 9.0, c, 0.12F);
                inked(m, 1.9F, 5, c);
                WangFX.dust(g, 1.3F, 9);
                break;
            case 92:
                for (int j = 0; j < 4; j++) {
                    int q = j;
                    later(1 + j, () -> gash(m.add(CineFX.ball().scale(0.7)), Vec3.directionFromRotation(0.0F, (float)(q * 90)), 1.5F, 12, c));
                }

                WangFX.dust(g, 1.5F, 10);
                WangFX.rubble(g, 1.1F, 5);
                press(m, Y, 3.4F, 10, c, 0.7F);
                break;
            case 93:
                helix(g, new Vec3(0.0, 5.5, 0.0), 0.7F, 2.6F, 2.4F, 4, 20, 0.6F, 0.24F, c, 1.0F);
                whirl(m, Y, 0.5F, 4.6F, 14, c, -0.7F, 1.0F);
                drops(m, Y, 0.4, 18.0, c);
                break;
            case 94:
                zaps(m, 4.0, 10.0, 0.4F, 9, c);
                WangFX.glass(m, way, 2.1F, 18, 94);
                smoke(m, 0.8, 9.0, 656148, 0.9F, 30, 0.8F, 0.03);
                inked(m, 2.6F, 6, c);
                WangFX.cracks(g, 3.4F, 60, 94, 1.0F);
                break;
            case 95:
                crown(g, 0.8F, 7.0F, 2.4F, 20, RIP, 9405560, 0.9F, 0.6F);
                crown(g, 0.8F, 6.0F, 1.6F, 16, TEAR, c[1], 0.7F, 0.6F);
                boulders(g, 3.6, 12.0, 0.5);
                WangFX.cracks(g, 6.0F, 90, 95, 0.9F);
                WangFX.dust(g, 3.0F, 20);
                press(m, Y, 6.0F, 14, c, 1.0F);
                inked(m, 2.8F, 6, c);
                break;
            case 96:
                crown(g, 0.6F, 6.5F, 3.4F, 18, TEAR, c[2], 0.9F, 0.35F);
                feathers(m, new Vec3(0.0, 0.12, 0.0), 4.0, 22.0, 46, c);
                press(m, way, 5.0F, 12, c, 1.0F);
                gust(m, way, 1.8, 5.0, 12, 12.0, c, 0.15F);
                break;
            default:
                nova(m, 6.5F, 1, c);
                galaxy(p -> m, way, 6.0F, 34, 0.12F, 1.0F);

                for (int j = n(m, 26.0); j > 0; j--) {
                    star(m.add(CineFX.ball().scale(1.4)), CineFX.ball().scale(0.14), 0.16F + 0.24F * rnd(), 26 + CineFX.R.nextInt(26), c);
                }
        }
    }

    private static void inward(Vec3 m, double r, double count, int[] c) {
        for (int i = n(m, count); i > 0; i--) {
            Vec3 o = CineFX.ball().normalize().scale(r * (0.7 + 0.5 * (double)rnd()));
            Vec3 v = o.scale(-0.11).add(o.cross(Y).scale(0.045));
            CineFX.spark(m.add(o), v, 0.04F, 2.2F, 9, c[1 + i % 2], 0.0F);
        }
    }

    private static void glint(LivingEntity e, int life, int[] c) {
        CineFX.add(life, (b, t) -> {
            if (!own(e)) {
                float a = Math.min(1.0F, t / 2.0F) * sat((double)(((float)life - t) / 5.0F));

                for (int i = 8; i <= 9; i++) {
                    Vec3 p = limb(e, i, null);
                    if (p == null) {
                        return;
                    }

                    Vec3 q = p.add(b.eye.subtract(p).normalize().scale(0.05));
                    b.board(CineFX.FLARE, q, 0.34F * a, 0.0F, c[2], a);
                    b.board(CineFX.GLOW, q, 0.17F, 0.0F, c[1], a);
                }
            }
        });
    }

    private static void heavens(LivingEntity e, int life, int[] c) {
        int m = Math.max(12, (int)(70.0F * GarouTune.power()));
        int seed = CineFX.R.nextInt(9999);
        CineFX.add(life, (b, t) -> {
            float a = sat((double)(t / 14.0F)) * sat((double)(((float)life - t) / 14.0F));
            Vec3 at = e.getPosition(b.partial).add(0.0, 1.0, 0.0);

            for (int i = 0; i < m; i++) {
                double an = (double)hash(seed + i) * 6.283 + (double)t * 0.004;
                double up = 0.12 + 1.35 * (double)hash(seed + i + 400);
                double rr = (double)(11.0F + 7.0F * hash(seed + i + 800));
                Vec3 p = at.add(Math.cos(an) * Math.cos(up) * rr, Math.sin(up) * rr, Math.sin(an) * Math.cos(up) * rr);
                float w = a * (0.55F + 0.45F * Mth.sin(t * 0.35F + (float)i));
                b.board(CineFX.FLARE, p, 0.12F + 0.28F * hash(seed + i + 90) * hash(seed + i + 7), 0.0F, i % 4 == 0 ? c[2] : c[3], w);
            }
        });
    }

    private static void finish(Strike.S s, int t) {
        int f = s.f;
        int[] c = pal(f);
        switch (f) {
            case 90:
                if (t == 24) {
                    ring(s, c, 24);
                }

                if (t == 48) {
                    helix(s.at, new Vec3(0.0, 3.4, 0.0), 1.4F, 0.4F, 2.0F, 3, 18, 0.5F, 0.18F, c, 1.0F);
                }

                if (t >= 60 && t <= 70 && t % 3 == 0) {
                    press(s.p(0.0, 1.0, 0.0), Y, 1.6F, 7, c, 0.5F);
                }
                break;
            case 91:
                if (t < 72 && t % 3 == 0) {
                    shade(s.e, 6, 4850700, 0.5F);
                }

                if (t >= 41 && t <= 53 && t % 2 == 0) {
                    Vec3 g = CineFX.under(s.p(1.0, 0.6, 0.0));
                    WangFX.dust(g, 1.0F, 4);
                    WangFX.rubble(g, 1.0F, 3);
                    gust(s.p(-0.4, 0.8, 0.0), s.way.scale(-1.0), 0.6, 2.0, 7, 4.0, c, 0.09F);
                }

                if (t == 60) {
                    glint(s.e, 16, c);
                }
                break;
            case 92:
                if (t >= 24 && t <= 45 && t % 3 == 0) {
                    double q = (double)t * 2.3;
                    Vec3 x = new Vec3(Math.cos(q), 0.25 * Math.sin(q), Math.sin(q));
                    fan(
                        GASH,
                        CLAW,
                        s.p(0.4, 0.6 + (double)(t % 4) * 0.35, 0.0),
                        x,
                        new Vec3(-x.z, 0.2, x.x),
                        0.0,
                        4.2,
                        1.8F,
                        3.3F,
                        1.8F,
                        9,
                        c,
                        1.0F
                    );
                }

                if (t == 52) {
                    glint(s.e, 20, c);
                    smoke(CineFX.under(s.at).add(0.0, 0.3, 0.0), 1.0, 7.0, 10129284, 0.6F, 26, 0.5F, 0.01);
                }

                if (t == 62) {
                    crown(CineFX.under(s.at), 0.4F, 3.0F, 0.9F, 12, RIP, 10129284, 0.7F, 0.5F);
                }
                break;
            case 93:
                if (t == 54) {
                    helix(s.p(-0.3, 1.2, 0.0), s.way.scale(1.8), 1.5F, 0.2F, 2.4F, 3, 16, 0.9F, 0.15F, c, 1.0F);
                    whirl(s.p(0.4, 1.25, 0.0), s.way, 2.6F, 0.4F, 15, c, 0.9F, 1.0F);
                }

                if (t == 66) {
                    drill(s, 19, c);
                }

                if (t > 54 && t < 68 && t % 3 == 0) {
                    inward(s.p(0.6, 1.2, 0.0), 3.0, 6.0, c);
                }
                break;
            case 94:
                if (t >= 12 && t <= 45 && t % 3 == 0) {
                    shade(s.e, 8, 1705524, 0.75F);
                }

                if (t == 48) {
                    WangLens.gray(0.85F, 13);
                    WangLens.rim(0.8F, 16);
                }

                if (t == 50) {
                    orb(s, 0, 12, 0.3F, c);
                }
                break;
            case 95:
                if (t == 60) {
                    WangFX.dust(CineFX.under(s.at), 2.0F, 12);
                    crown(CineFX.under(s.at), 0.5F, 4.0F, 1.4F, 14, RIP, 9405560, 0.8F, 0.5F);
                }

                if (t == 66) {
                    glint(s.e, 12, c);
                }
                break;
            case 96:
                if (t >= 25 && t <= 56 && t % 6 == 1) {
                    Vec3 p = s.p(0.0, 0.6, 0.0);
                    press(p, Y, 3.0F, 10, c, 0.8F);
                    feathers(p, new Vec3(0.0, -0.05, 0.0), 2.0, 4.0, 26, c);
                    crown(p.subtract(0.0, 1.2, 0.0), 0.6F, 2.6F, -2.2F, 11, TEAR, c[2], 0.6F, -0.2F);
                }

                if (t == 77) {
                    trail(s.e, f, 12, 1.5F, c);
                }

                if (t >= 78 && t <= 86 && t % 2 == 0) {
                    press(s.p(0.0, 0.6, 0.0), Y, 2.4F, 8, c, 0.7F);
                }
                break;
            default:
                if (t == 4) {
                    heavens(s.e, 108, c);
                }

                if (t == 78) {
                    orb(s, 0, 22, 0.8F, c);
                }

                if (t >= 84 && t <= 97 && t % 3 == 0) {
                    inward(s.p(1.0, 1.2, 0.0), 6.0, 10.0, c);
                }
        }
    }

    static boolean event(Denji.Impact e) {
        int code = e.power();
        if (code < 100) {
            return false;
        } else if (MC.level == null) {
            return code >= 210;
        } else {
            LivingEntity a = who(e.actor());
            LivingEntity v = who(e.target());
            if (code == 107 && v != null) {
                walls.put(v.getId(), MC.level.getGameTime());
            }

            Client.View view = Client.VIEWS.get(e.actor());
            int f = view != null ? view.form() : (a instanceof Rival q ? q.form() : 0);
            if (code >= 240 && code <= 243) {
                learned(e, a, f);
                return true;
            } else if (code >= 210 || Garou.is(f) && echoing(a) <= 0) {
                if (code > 230) {
                    return false;
                } else if (!CineFX.capturing() && !(far(e.position()) > 128.0)) {
                    if (!Garou.is(f)) {
                        f = code != 222 && code != 214 ? 90 : e.seed();
                    }

                    f = Mth.clamp(f, 90, 97);
                    Vec3 at = e.position();
                    Vec3 d = e.direction();
                    Vec3 way = d.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : d.normalize();
                    int k = e.seed();
                    int[] c = tone(a, f);
                    switch (code) {
                        case 100:
                            gone(at, d, f, a, c);
                            break;
                        case 101:
                            came(at, d, f, c);
                            break;
                        case 105:
                            hit(at, way, k >= 2 ? 3 : 2, f, c);
                            break;
                        case 106:
                            if ((k & 768) != 0) {
                                return false;
                            }

                            flung(v, d, f, k, c);
                            break;
                        case 107:
                            wall(at, way, f, c);
                            break;
                        case 108:
                            crash(at, (float)k / 10.0F, f, c);
                            break;
                        case 110:
                            hit(at, Y, 3, f, c);
                            press(at, Y, 2.4F + 0.2F * (float)k, 11, c, 0.9F);
                            break;
                        case 111:
                            bolt(at, d, k & 0xFF, k >> 8, f, c);
                            break;
                        case 119:
                        case 120:
                            press(at, way, 0.9F, 7, c, 0.9F);
                            spray(at, way, 0.2, 0.5, 6.0, c, 7, 0.0F);
                            WangLens.ripple(at, 2.4F, 0.6F, 7);
                            break;
                        case 144:
                            gust(at, way, 0.7, 2.8, 9, 7.0, c, 0.1F);
                            press(at, way, 1.7F, 8, c, 0.7F);
                            break;
                        case 145:
                            endBolt(at, way, k & 15, (k & 16) != 0, f, c);
                            break;
                        case 210:
                            art(a, v, at, d, way, f, Denji.Move.values()[Mth.clamp(k >> 8, 0, Denji.Move.values().length - 1)], k & 0xFF, c);
                            break;
                        case 211:
                            press(at.subtract(way.scale(0.45)), way, 0.8F + 0.12F * (float)k, 6, c, 0.55F);
                            spray(at, way.scale(-1.0), 0.2, 0.2, 5.0, c, 7, 0.02F);
                            WangLens.jolt(at, 0.25F);
                            break;
                        case 212:
                            inked(at, 1.7F, 6, c);
                            WangFX.glass(at, way, 1.1F, 14, f);
                            press(at, way, 2.6F, 10, c, 1.0F);
                            hit(at, way, 3, f, c);
                            WangLens.lines(at, 0.6F, 4);
                            break;
                        case 213:
                            inked(at, 1.25F, 6, c);
                            CineFX.add(6, (b, t) -> {
                                float qx = 1.0F - t / 6.0F;
                                b.board(CineFX.FLARE, at, 1.5F * qx, 0.78F, c[3], qx);
                            });
                            WangLens.lines(at, 0.45F, 3);
                            break;
                        case 214:
                            slip(a, at, way, f, c);
                            break;
                        case 215:
                            Vec3 x = perp(way);
                            Vec3 y = way.cross(x);
                            double qx = (double)k * 2.1;
                            Vec3 o = x.scale(Math.cos(qx)).add(y.scale(Math.sin(qx)));
                            fan(POOL, WATER, at.subtract(way.scale(0.7)), way, o, -1.25, 1.35, 0.7F, 1.15F, 0.35F, 11, c, 1.0F);
                            drops(at, o, 0.35, 9.0, c);
                            CineFX.add(9, (b, t) -> b.disc(CineFX.RING, at, way, 0.2F + 0.9F * ease((double)(t / 9.0F)), 0.0F, c[3], 1.0F - t / 9.0F));
                            break;
                        case 216:
                            portal(a, v, at, way, k, c);
                            break;
                        case 217:
                            if (a != null && !own(a)) {
                                float qxx = 0.3F + 0.04F * (float)k;
                                CineFX.add(12, (b, t) -> {
                                    float z = Math.min(1.0F, t / 2.0F) * sat((double)((12.0F - t) / 7.0F));
                                    Vec3 p = mid(a, b.partial);
                                    b.board(CineFX.RING, p, 1.1F - 0.4F * ease((double)(t / 8.0F)), 0.0F, c[2], z * q);
                                    b.board(CineFX.RING, p, 1.35F - 0.5F * ease((double)(t / 8.0F)), 0.0F, c[1], z * q);
                                });
                            }
                            break;
                        case 218:
                            beam(a, at, d, c);
                            break;
                        case 219:
                            nova(at, (float)(k & 0xFF) / 10.0F, k >> 8, c);
                            break;
                        case 220:
                            fall(at, way, v, k & 0xFF, (k & 256) != 0, c);
                            break;
                        case 222:
                            clashes.put(e.actor(), MC.level.getGameTime());
                            inked(at, 1.5F, 6, c);
                            press(at, way, 2.2F, 9, c, 0.9F);
                            press(at, perp(way), 1.6F, 8, c, 0.5F);
                            hit(at, way, 2, f, c);
                            WangLens.ripple(at, 6.0F, 1.0F, 10);
                            WangLens.jolt(at, 1.0F);
                            Vec3 g = CineFX.under(at);
                            if (at.y - g.y < 2.2) {
                                WangFX.dust(g, 1.2F, 8);
                                crown(g, 0.4F, 3.0F, 0.8F, 12, RIP, CineFX.dust(CineFX.ground(at), at), 0.6F, 0.5F);
                            }
                            break;
                        case 223:
                            if (a != null) {
                                rage.put(a.getId(), k);
                                if (k >= 40) {
                                    WangLens.ripple(mid(a, 1.0F), 2.4F, 0.3F, 10);
                                    smoke(a.position().add(0.0, 0.6, 0.0), 0.5, 5.0, pal(92)[0], 0.6F, 26, 0.5F, 0.03);
                                }
                            }
                            break;
                        default:
                            return false;
                    }

                    return true;
                } else {
                    return code >= 210 || own(code);
                }
            } else {
                return false;
            }
        }
    }

    private static boolean own(int code) {
        return code == 100 || code == 101 || code == 105 || code == 107 || code == 108 || code == 110;
    }

    private static void slip(LivingEntity a, Vec3 at, Vec3 way, int f, int[] c) {
        shade(a, 14, new int[]{805498, 5899792, 4861976, 678480, 2493008, 4856332, 6953032, 2234986}[f - 90], 0.75F);
        switch (f) {
            case 90:
                CineFX.add(
                    14, (b, t) -> b.disc(CineFX.RING, at.subtract(0.0, 0.9, 0.0), Y, 0.4F + 1.8F * ease((double)(t / 14.0F)), 0.0F, c[2], 1.0F - t / 14.0F)
                );
                drops(at, way, 0.2, 7.0, c);
                break;
            case 91:
            case 92:
            case 95:
            case 96:
            default:
                press(at, Y, 1.7F, 10, c, 0.7F);
                break;
            case 93:
                whirl(at, Y, 0.4F, 1.6F, 11, c, 0.7F, 0.8F);
                break;
            case 94:
                zaps(at, 1.3, 4.0, 0.2F, 7, c);
                break;
            case 97:
                gate(p -> at, way, 0.8F, 11, c);
        }

        WangLens.ripple(at, 3.4F, 0.6F, 9);
        if (a == MC.player) {
            WangLens.gray(0.55F, 5);
            WangLens.rim(0.5F, 8);
        }
    }

    private static void learned(Denji.Impact e, LivingEntity a, int f) {
        int code = e.power();
        int k = e.seed();
        int of = k >>> 8;
        if ((code == 240 || code == 243) && MC.player != null && MC.player.getId() == e.actor()) {
            copies.put(MC.player, k);
        }

        if (code != 243) {
            Vec3 at = e.position();
            Vec3 d = e.direction();
            if (!Garou.is(f)) {
                f = 90;
            }

            int[] mine = pal(f);
            int[] c = Garou.is(of) ? pal(of) : new int[]{mix(0, CineFX.color(of), 0.2), CineFX.color(of), mix(CineFX.color(of), 16777215, 0.35), 16777215};
            if (code == 240) {
                if (a != null) {
                    CineFX.add(16, (b, t) -> {
                        if (!own(a)) {
                            float z = Math.min(1.0F, t / 3.0F) * sat((double)((16.0F - t) / 6.0F));
                            float q = 1.0F - ease((double)(t / 10.0F));
                            Vec3 p = limb(a, 8, a.getEyePosition(b.partial));
                            b.board(CineFX.RING, p, 0.18F + 0.8F * q, 0.0F, c[1], z);
                            b.board(CineFX.RING, p, 0.12F + 1.3F * q, 0.0F, mine[2], z * 0.7F);
                            b.board(CineFX.FLARE, p, 0.4F * z, t * 0.1F, c[2], z);
                        }
                    });
                }
            } else if (code == 241) {
                if (a != null) {
                    echoes.put(a, new long[]{(long)k, MC.level.getGameTime() + 21L});
                }

                if (a != null) {
                    LivingEntity who = a;

                    for (int i = 0; i < 2; i++) {
                        int j = i;
                        CineFX.add(10, (b, t) -> {
                            if (!own(who)) {
                                Vec3 p = limb(who, j, mid(who, b.partial));
                                float z = Math.min(1.0F, t / 3.0F) * sat((double)((10.0F - t) / 4.0F));
                                b.board(CineFX.GLOW, p, 0.55F, 0.0F, c[1], z * 0.8F);
                                b.board(CineFX.FLARE, p, 0.4F, t * 0.2F, c[2], z);
                            }
                        });
                    }
                }
            } else {
                int[] tone = a == null ? c : tone(a, f);
                Vec3 way = d.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : d.normalize();
                Vec3 y = perp(way);
                switch (Denji.Move.values()[Mth.clamp(k & 0xFF, 0, Denji.Move.values().length - 1)]) {
                    case WAVE:
                    case CERO:
                    case SAW_THROW:
                    case CROSS:
                        Vec3 up = way.cross(y);
                        fan(RIP, TEAR, at, way, up.add(y.scale(0.5)).normalize(), -1.1, 1.1, 1.1F, 2.0F, 2.4F, 11, tone, 1.0F);
                        if ((k & 0xFF) == Denji.Move.CROSS.ordinal()) {
                            fan(RIP, TEAR, at, way, up.add(y.scale(-0.5)).normalize(), -1.1, 1.1, 1.1F, 2.0F, 2.4F, 11, tone, 1.0F);
                        }

                        gust(at, way, 0.8, 5.0, 11, 7.0, tone, 0.1F);
                        break;
                    case BURST:
                    case CYCLONE:
                        press(at, Y, 5.5F, 12, tone, 1.0F);
                        crown(CineFX.under(at), 0.6F, 5.0F, 1.6F, 13, TEAR, tone[1], 0.8F, 0.5F);
                        break;
                    case GRIP:
                    case HOOK:
                        inward(at.add(way.scale(1.4)), 1.8, 9.0, tone);
                        press(at.add(way.scale(1.2)), way, 1.3F, 8, tone, 0.8F);
                        break;
                    default:
                        gust(at, way, 0.6, 3.4, 9, 9.0, tone, 0.12F);
                        press(at.add(way.scale(0.8)), way, 1.7F, 9, tone, 1.0F);
                        spray(at, way, 0.25, 0.8, 10.0, tone, 9, 0.01F);
                }
            }
        }
    }

    private static void gone(Vec3 at, Vec3 d, int f, LivingEntity a, int[] c) {
        Vec3 m = at.add(0.0, 1.0, 0.0);
        shade(a, f == 94 ? 12 : 9, mix(0, c[1], 0.32), 0.7F);
        switch (f) {
            case 91:
                smoke(m, 0.4, 6.0, c[0], 0.5F, 18, 0.7F, 0.01);
                gust(m, d.lengthSqr() < 0.01 ? Y : d, 0.5, 2.4, 8, 6.0, c, 0.09F);
                break;
            case 92:
                WangFX.dust(at, 0.9F, 6);
                gash(m, d.lengthSqr() < 0.01 ? Y : d.normalize(), 0.8F, 9, c);
                break;
            case 93:
                whirl(m, Y, 1.5F, 0.2F, 9, c, 0.9F, 1.0F);
                break;
            case 94:
                zaps(m, 1.5, 5.0, 0.24F, 7, c);
                smoke(m, 0.4, 4.0, 656148, 0.5F, 14, 0.8F, 0.0);
                break;
            case 95:
                WangFX.dust(at, 1.3F, 8);
                WangFX.rubble(at, 1.0F, 4);
                press(m, Y, 2.4F, 9, c, 0.7F);
                break;
            case 96:
                feathers(m, new Vec3(0.0, 0.05, 0.0), 1.4, 7.0, 28, c);
                press(m, Y, 2.0F, 9, c, 0.7F);
                break;
            case 97:
                gate(p -> m, d.lengthSqr() < 0.01 ? new Vec3(0.0, 0.0, 1.0) : d, 1.15F, 11, c);
                break;
            default:
                CineFX.add(
                    12, (b, t) -> b.disc(CineFX.RING, at.add(0.0, 0.08, 0.0), Y, 0.3F + 1.4F * ease((double)(t / 12.0F)), 0.0F, c[2], 1.0F - t / 12.0F)
                );
        }
    }

    private static void came(Vec3 at, Vec3 d, int f, int[] c) {
        Vec3 m = at.add(0.0, 1.0, 0.0);
        Vec3 from = m.subtract(d);
        if (f == 97) {
            gate(px -> m, d.lengthSqr() < 0.01 ? new Vec3(0.0, 0.0, 1.0) : d, 1.0F, 10, c);
        } else {
            if (d.length() < 30.0 && d.length() > 1.0) {
                List<Vec3> p = new ArrayList<>();

                for (int i = 0; i <= 10; i++) {
                    p.add(from.lerp(m, (double)i / 10.0));
                }

                CineFX.add(8, (b, t) -> paint(b, f, p, 1.25F, 1.0F - t / 8.0F, t, c));
            }

            if (f == 94) {
                zaps(m, 1.2, 3.0, 0.2F, 6, c);
            }

            if (f == 95) {
                WangFX.cracks(at, 1.9F, 34, 95, 0.4F);
                WangFX.dust(at, 1.3F, 8);
                WangLens.jolt(at, 0.7F);
            } else {
                press(at.add(0.0, 0.12, 0.0), Y, 1.6F, 8, c, 0.6F);
            }
        }
    }

    private static void flung(LivingEntity v, Vec3 d, int f, int run, int[] c) {
        if (v != null && !(d.lengthSqr() < 1.0E-6)) {
            Vec3 way = d.normalize();
            List<Vec3> path = new ArrayList<>();
            int[] k = new int[]{0};
            float w = v.getBbHeight() * (f != 95 && f != 97 ? 0.8F : 1.05F);
            WangLens.jolt(mid(v, 1.0F), f == 95 ? 1.3F : 0.8F);
            path.add(mid(v, 0.0F));
            CineFX.add(run + 6, (b, t) -> {
                if (!v.isRemoved()) {
                    List<Vec3> p = new ArrayList<>(path);
                    float a = 1.0F - sat((double)((t - (float)run) / 6.0F));
                    Vec3 m = mid(v, b.partial);
                    if (t < (float)run) {
                        p.add(m);
                    }

                    if (p.size() > 8) {
                        p = new ArrayList<>(p.subList(p.size() - 8, p.size()));
                    }

                    paint(b, f, smooth(p, 30), w * 1.5F, a * 0.8F, t, c);
                    if (t < (float)run && p.size() > 1) {
                        Vec3 z = p.get(p.size() - 1).subtract(p.get(p.size() - 2));
                        if (z.lengthSqr() > 0.04) {
                            z = z.normalize();
                            b.disc(PRESS, m.add(z.scale(0.55)), z, v.getBbHeight() * 0.62F, t, c[2], a * 0.6F);
                        }
                    }
                }
            }, () -> {
                if (!v.isRemoved() && ++k[0] <= run) {
                    Vec3 m = mid(v, 1.0F);
                    Vec3 g = CineFX.under(m);
                    path.add(m);
                    if (k[0] % (f == 95 ? 2 : 4) == 1) {
                        press(m, way, f == 95 ? 2.4F : 1.5F, 9, c, 0.6F);
                    }

                    if (m.y - g.y < 2.2) {
                        WangFX.dust(g, 0.9F, 3);
                        if (k[0] % 2 == 0) {
                            WangFX.rubble(g, 0.8F, f == 95 ? 3 : 1);
                        }

                        if (f == 90) {
                            drops(g, way, 0.2, 3.0, c);
                        }
                    }

                    if (f == 96) {
                        feathers(m, Vec3.ZERO, 0.8, 1.0, 20, c);
                    }
                }
            });
        }
    }

    private static void wall(Vec3 at, Vec3 way, int f, int[] c) {
        Vec3 back = way.scale(-1.0);
        Vec3 p = at.add(back.scale(0.08));
        CineFX.add(60, (b, t) -> {
            float in = ease((double)(t / 3.0F));
            float a = sat((double)((60.0F - t) / 20.0F));
            b.disc(CineFX.CRACK, p, way, 1.7F * in, 0.6F, 525830, 0.9F * a);
            b.disc(CineFX.CRACK, p, way, 1.15F * in, 2.4F, 525830, 0.7F * a);
        });
        press(p, way, 2.7F, 10, c, 0.95F);
        WangFX.dust(at, 1.7F, 10);
        WangFX.rubble(at, 1.4F, 8);
        spray(at, back, 0.35, 0.35, 10.0, c, 10, 0.02F);
        if (f == 90) {
            drops(at, back, 0.4, 10.0, c);
        }

        if (f == 97) {
            galaxy(q -> p, way, 1.9F, 20, 0.2F, 0.9F);
        }

        if (f == 94) {
            zaps(p, 1.8, 6.0, 0.24F, 8, c);
        }

        WangLens.ripple(at, 6.0F, 1.0F, 10);
        WangLens.jolt(at, 1.4F);
    }

    private static void crash(Vec3 at, float r, int f, int[] c) {
        float s = Math.max(1.0F, r);
        Vec3 g = at.add(0.0, 0.06, 0.0);
        Vec3 up = at.add(0.0, 0.8, 0.0);
        int soil = CineFX.dust(CineFX.ground(at), at);
        WangFX.cracks(at, s * (f == 95 ? 2.3F : 1.7F), (int)(44.0F + 7.0F * s), f, f == 90 ? 0.35F : (f == 92 ? 0.2F : 0.85F));
        WangFX.dust(at, s * 0.9F, (int)((6.0F + s * 4.0F) * GarouTune.power()));
        WangFX.rubble(at, s, (int)((4.0F + s * 3.0F) * GarouTune.power()));
        switch (f) {
            case 90:
                splash(g, 0.7F + s * 0.42F, c);
                if (s > 2.4F) {
                    later(4, () -> {
                        crown(g, s * 0.8F, s * 2.2F, 0.8F, 15, WATER, c[1], 0.8F, 0.7F);
                        drops(up, Y, 0.55, 16.0, c);
                    });
                }
                break;
            case 91:
                press(g, Y, s * 2.3F, 11, c, 1.0F);
                crown(g, 0.3F, s * 1.9F, s * 0.7F, 12, TEAR, c[1], 0.9F, 0.7F);
                inked(up, 0.9F + s * 0.35F, 6, c);
                break;
            case 92:
                for (int i = 0; i < (s > 2.4F ? 4 : 2); i++) {
                    double q = (double)i * 0.9 + (double)rnd();
                    gash(
                        g.add(0.0, 0.05 + 0.01 * (double)i, 0.0),
                        new Vec3(Math.cos(q), 0.0, Math.sin(q)),
                        new Vec3(-Math.sin(q), 0.0, Math.cos(q)),
                        s * 1.25F,
                        34,
                        c
                    );
                }

                crown(g, 0.4F, s * 1.8F, s * 0.6F, 13, RIP, soil, 0.8F, 0.6F);
                break;
            case 93:
                whirl(g.add(0.0, 0.08, 0.0), Y, 0.5F, s * 2.3F, 20, c, 0.55F, 1.0F);
                helix(g, new Vec3(0.0, (double)s * 1.7, 0.0), s * 0.35F, s * 0.95F, 1.7F, 3, 16, 0.6F, 0.12F + 0.03F * s, c, 1.0F);
                break;
            case 94:
                for (int i = n(at, (double)(4.0F + s)); i > 0; i--) {
                    double q = (double)rnd() * 6.28;
                    Vec3 o = g.add(Math.cos(q) * (double)s * 1.4, 0.0, Math.sin(q) * (double)s * 1.4);
                    zap(g, o, 0.3F, 7, c);
                    zap(o, o.add(r() * 0.4, 1.0 + 1.4 * (double)rnd(), r() * 0.4), 0.2F, 8, c);
                }

                press(g, Y, s * 2.2F, 11, c, 1.0F);
                smoke(up, (double)s * 0.4, 5.0, 656148, 0.8F, 22, 0.8F, 0.03);
                if (s > 3.0F) {
                    WangFX.glass(up, Y, s * 0.6F, 14, 94);
                }
                break;
            case 95:
                crown(g, 0.6F, s * 2.6F, 0.6F + s * 0.5F, 20, RIP, soil, 0.95F, 0.6F);
                crown(g, 0.6F, s * 2.2F, 0.5F + s * 0.3F, 14, TEAR, c[1], 0.6F, 0.6F);
                boulders(at, (double)s * 1.2, (double)(3.0F + s * 2.0F), 0.34 + 0.05 * (double)s);
                if (s > 2.4F) {
                    later(5, () -> {
                        crown(g, s, s * 3.6F, 0.9F, 22, RIP, soil, 0.8F, 0.8F);
                        WangFX.dust(at, s * 1.5F, 12);
                    });
                    press(g.add(0.0, 0.2, 0.0), Y, s * 3.0F, 15, c, 0.9F);
                }
                break;
            case 96:
                crown(g, 0.4F, s * 2.4F, s * 0.9F, 14, TEAR, c[2], 0.85F, 0.35F);
                feathers(up, new Vec3(0.0, 0.08, 0.0), (double)s, (double)(4.0F + 2.0F * s), 34, c);
                press(g, Y, s * 2.1F, 11, c, 0.8F);
                break;
            default:
                galaxy(p -> g.add(0.0, 0.05, 0.0), Y, s * 1.9F, 46, 0.1F, 1.0F);
                press(up, Y, s * 2.6F, 13, c, 0.9F);

                for (int i = n(at, (double)(5.0F + 2.0F * s)); i > 0; i--) {
                    star(
                        up.add(CineFX.ball().scale((double)s * 0.5)),
                        new Vec3(r() * 0.05, 0.05 + 0.1 * (double)rnd(), r() * 0.05),
                        0.12F + 0.2F * rnd(),
                        24 + CineFX.R.nextInt(20),
                        c
                    );
                }

                if (s > 3.0F) {
                    globe(p -> up, 0.3F, s * 0.9F, 12, c, 0.95F);
                }
        }

        WangLens.ripple(up, s * 3.0F, Math.min(2.4F, 0.45F + s * 0.27F), 11 + (int)s);
        WangLens.jolt(at, Math.min(4.0F, (f == 95 ? 1.0F : 0.6F) + s * 0.42F));
        if (s >= 4.4F) {
            flash(up, c[1], 2);
            WangFX.stones(at, s * 1.1F, (int)(14.0F * GarouTune.power()), 46, 0.0024F);
        }
    }

    private static void bolt(Vec3 at, Vec3 d, int run, int kind, int f, int[] c) {
        Vec3 w = d.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : d.normalize();
        Vec3 x = perp(w);
        Vec3 y = w.cross(x);
        int id = ++serial;
        int seed = CineFX.R.nextInt(99);
        if (BOLTS.size() > 40) {
            BOLTS.clear();
        }

        BOLTS.put(id, new Vec3[]{at});
        CineFX.add(
            run + 1,
            (b, t) -> {
                Vec3[] z = BOLTS.get(id);
                if (z != null) {
                    Vec3 p = z[0].add(d.scale((double)b.partial));
                    float in = ease((double)(t / 3.0F));
                    if (kind == 2) {
                        for (int i = 0; i < 7; i++) {
                            float k = (float)i / 6.0F;
                            b.disc(
                                i % 2 == 0 ? VORTEX : MAW,
                                p.subtract(w.scale((double)k * 2.6 - 0.8)),
                                w,
                                in * (0.2F + 1.25F * k),
                                t * (1.2F - 0.1F * (float)i),
                                i % 2 == 0 ? c[i == 0 ? 3 : (i < 4 ? 2 : 1)] : c[0],
                                1.0F - k * 0.35F
                            );
                        }

                        for (int j = 0; j < 4; j++) {
                            List<Vec3> q = new ArrayList<>();

                            for (int i = 0; i <= 20; i++) {
                                double u = 1.0 - (double)i / 20.0;
                                double an = (double)j * 1.571 + u * 8.0 - (double)t * 1.15;
                                q.add(
                                    p.subtract(w.scale(u * 3.4 - 1.0))
                                        .add(x.scale(Math.cos(an) * u * 1.4 * (double)in))
                                        .add(y.scale(Math.sin(an) * u * 1.4 * (double)in))
                                );
                            }

                            strip(b, WATER, q, 0.16F, -t * 0.2F, 1.2F - t * 0.2F, c[1], 0.9F, null);
                            strip(b, CineFX.STREAK, q, 0.06F, 0.0F, 1.0F, c[j % 2 == 0 ? 3 : 2], 1.0F, null);
                        }
                    } else {
                        int m = kind == 1 ? 3 : (kind == 3 ? 2 : 1);
                        float big = kind == 0 ? 2.0F : (kind == 1 ? 1.65F : 2.1F);

                        for (int j = 0; j < m; j++) {
                            double tilt = kind == 0 ? 0.12 : (kind == 1 ? 0.9 + (double)(seed % 2) * 1.3 : (j == 0 ? 0.5 : -0.5));
                            double back = kind == 1 ? (double)(j - 1) * 0.42 : 0.0;
                            Vec3 h = x.scale(Math.cos(tilt)).add(y.scale(Math.sin(tilt)));
                            Vec3 o = p.subtract(w.scale((double)big * 0.8)).add(h.cross(w).scale(back));
                            Vec3 lo = null;
                            Vec3 li = null;

                            for (int l = 0; l < 3; l++) {
                                lo = null;

                                for (int i = 0; i <= 18; i++) {
                                    double q = ((double)i / 9.0 - 1.0) * 1.22;
                                    double th = (l == 0 ? 0.4 : (l == 1 ? 0.3 : 0.1)) * (kind == 1 ? 0.6 : 1.0) * Math.cos(q * 1.25);
                                    Vec3 k = w.scale(Math.cos(q)).add(h.scale(Math.sin(q) * 1.1));
                                    Vec3 po = o.add(k.scale((double)(big * in)));
                                    Vec3 pi = o.add(k.scale((double)(big * in) * (1.0 - th)));
                                    if (lo != null) {
                                        quad(
                                            b,
                                            l == 0 ? (kind == 0 ? POOL : RIP) : (l == 2 ? CineFX.STREAK : (kind == 0 ? WATER : TEAR)),
                                            lo,
                                            po,
                                            pi,
                                            li,
                                            (float)(i - 1) / 9.0F - t * 0.06F * (float)(l == 2 ? 0 : 1),
                                            0.04F,
                                            (float)i / 9.0F - t * 0.06F * (float)(l == 2 ? 0 : 1),
                                            0.96F,
                                            l == 0 ? c[0] : (l == 1 ? c[1 + j % 2] : c[3]),
                                            l == 0 ? 0.85F : 1.0F,
                                            l == 0 ? 0.85F : 1.0F
                                        );
                                    }

                                    lo = po;
                                    li = pi;
                                }
                            }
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
                    if (p.y - g.y < 2.4) {
                        if (kind == 0) {
                            splash(g, 0.45F, c);
                        } else {
                            WangFX.dust(g, 0.8F, 2);
                        }
                    }

                    if (kind == 2) {
                        WangLens.ripple(p, 3.4F, 0.7F, 7);
                        if (p.y - g.y < 2.4) {
                            WangFX.rubble(g, 1.0F, 2);
                        }
                    }

                    if (kind == 3) {
                        feathers(p, w.scale(0.05), 1.0, 1.4, 22, c);
                    }
                }
            }
        );
    }

    private static void endBolt(Vec3 at, Vec3 way, int kind, boolean wall, int f, int[] c) {
        int best = -1;
        double near = 60.0;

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

        hit(at, wall ? way.scale(-1.0) : way, 3, f, c);
        if (kind == 2) {
            whirl(at, way, 0.4F, 3.0F, 13, c, 1.0F, 1.0F);
            helix(at, way.scale(3.4), 0.3F, 1.5F, 1.6F, 4, 12, 0.9F, 0.14F, c, 1.0F);
        }

        if (kind == 0) {
            splash(CineFX.under(at), 1.2F, c);
            drops(at, way, 0.5, 12.0, c);
        }

        if (wall) {
            WangFX.dust(at, 1.3F, 8);
            WangFX.rubble(at, 1.1F, 5);
        }
    }

    private static void portal(LivingEntity a, LivingEntity v, Vec3 at, Vec3 way, int k, int[] c) {
        gate(p -> at, way, k == 0 ? 0.62F : (k >= 3 ? 1.15F : 0.85F), k >= 3 ? 16 : 12, c);
        if (k != 0) {
            if (v == null) {
                press(at, way, 1.5F, 9, c, 0.7F);
            } else {
                float s = k >= 3 ? 1.5F : 1.0F;
                Vec3 x = perp(way);
                Vec3 y = way.cross(x);
                CineFX.add(9, (b, t) -> {
                    float u = ease((double)t / 1.6) * sat((double)((9.0F - t) / 4.0F));
                    float l = 1.35F * u * s;
                    if (!(l < 0.05F)) {
                        Vec3 z = at.add(way.scale((double)l));
                        VertexConsumer o = b.out.getBuffer(SKY);

                        for (int i = 0; i < 6; i++) {
                            double q0 = (double)i * 1.0472;
                            double q1 = q0 + 1.0472;
                            Vec3 h0 = x.scale(Math.cos(q0)).add(y.scale(Math.sin(q0)));
                            Vec3 h1 = x.scale(Math.cos(q1)).add(y.scale(Math.sin(q1)));
                            Vec3 p0 = at.add(h0.scale(0.17 * (double)s));
                            Vec3 p1 = at.add(h1.scale(0.17 * (double)s));
                            Vec3 p2 = z.add(h1.scale(0.12 * (double)s));
                            Vec3 p3 = z.add(h0.scale(0.12 * (double)s));
                            b.v(o, p0.x, p0.y, p0.z, (float)i * 0.06F, 0.0F, 16777215, 1.0F);
                            b.v(o, p1.x, p1.y, p1.z, (float)i * 0.06F + 0.06F, 0.0F, 16777215, 1.0F);
                            b.v(o, p2.x, p2.y, p2.z, (float)i * 0.06F + 0.06F, 0.3F, 16777215, 1.0F);
                            b.v(o, p3.x, p3.y, p3.z, (float)i * 0.06F, 0.3F, 16777215, 1.0F);
                        }

                        ball(b, z.add(way.scale(0.06)), 0.21F * s, 1.0F, 0.3F, c);
                        b.ribbon(CineFX.STREAK, at, z, 0.34F * s, 0.42F * s, c[1], 0.3F, 0.8F * u);
                    }
                });
            }
        } else {
            for (int i = n(at, 5.0); i > 0; i--) {
                star(at.add(CineFX.ball().scale(0.5)), way.scale(-0.05), 0.12F, 12, c);
            }
        }
    }

    private static void nova(Vec3 at, float r, int stages, int[] c) {
        if (r < 0.3F) {
            r = 0.3F;
        }

        float s = r;
        int life = 12 + (int)s;
        CineFX.add(3, (b, t) -> {
            b.board(CineFX.FLARE, at, s * 0.7F * (1.0F - t / 3.0F), 0.4F, c[3], 1.0F);
            b.board(CineFX.GLOW, at, s * 0.45F, 0.0F, c[1], t / 3.0F);
        });
        later(
            2,
            () -> {
                globe(p -> at, s * 0.16F, s * 0.72F, life, c, 0.96F);
                Vec3 n1 = new Vec3(0.35, 1.0, 0.1).normalize();
                Vec3 n2 = new Vec3(-0.7, 0.55, 0.5).normalize();
                CineFX.add(life + 2, (b, t) -> {
                    float k = ease((double)(t / (float)life));
                    float a = 1.0F - sat((double)(t / (float)(life + 2)));
                    b.disc(GALAXY, at, n1, s * (0.4F + 0.9F * k), t * 0.18F, 16777215, a);
                    b.disc(CineFX.RING, at, n1, s * (0.2F + 1.05F * k), 0.0F, c[3], a);
                    b.disc(CineFX.RING, at, n2, s * (0.2F + 0.85F * k), 0.0F, c[1], a);
                    b.board(CineFX.FLARE, at, s * (0.95F - 0.5F * k), 0.3F, c[3], a * a);
                    b.board(CineFX.GLOW, at, s * (0.6F + 0.5F * k), 0.0F, c[1], a * 0.8F);
                });

                for (int i = n(at, 4.0 + 2.4 * (double)s); i > 0; i--) {
                    Vec3 v = CineFX.ball().normalize();
                    CineFX.spark(
                        at.add(v.scale((double)s * 0.3)),
                        v.scale(0.12 + 0.085 * (double)s * (double)rnd()),
                        0.03F + 0.007F * s,
                        2.2F,
                        12 + CineFX.R.nextInt(10),
                        c[1 + i % 3],
                        0.0F
                    );
                    if (i % 3 == 0) {
                        star(at.add(v.scale((double)s * 0.5)), v.scale(0.05), 0.14F + 0.03F * s, 20 + CineFX.R.nextInt(14), c);
                    }
                }

                Vec3 g = CineFX.under(at);
                if (s > 2.0F && at.y - g.y < (double)s) {
                    WangFX.dust(g, s * 0.8F, (int)(8.0F + s));
                    crown(g, s * 0.3F, s * 1.6F, s * 0.3F, 15, RIP, CineFX.dust(CineFX.ground(g), g), 0.7F, 0.5F);
                }

                WangLens.ripple(at, s * 2.6F, Math.min(2.4F, 0.4F + s * 0.24F), 12 + (int)(s * 0.6F));
                WangLens.jolt(at, Math.min(3.4F, 0.35F * s));
                if (stages > 0 && s >= 5.0F) {
                    flash(at, c[1], 2);
                    WangLens.hole(at, s * 0.16F, 7);
                }
            }
        );
    }

    private static void beam(LivingEntity a, Vec3 at, Vec3 d, int[] c) {
        if (a != null && !(d.lengthSqr() < 0.1)) {
            GarouFX.Ray q = RAYS.get(a);
            if (q != null && q.left > 0) {
                q.was = q.dir;
                q.from = at;
                q.dir = d;
                q.left = 4;
            } else {
                GarouFX.Ray z = new GarouFX.Ray();
                z.from = at;
                z.dir = z.was = d;
                z.left = 4;
                RAYS.put(a, z);
                flash(at.add(d.normalize().scale(2.0)), c[1], 2);
                WangLens.jolt(at, 2.0F);
                CineFX.Fx[] own = new CineFX.Fx[]{
                    CineFX.add(
                        64,
                        (b, t) -> {
                            if (z.age >= 0) {
                                float in = ease((double)(t / 3.0F));
                                float out = sat((double)(((float)(z.left + 1) - b.partial) / 3.0F));
                                float k = in * out * (own(a) ? 0.5F : 1.0F);
                                float pulse = 1.0F + 0.08F * Mth.sin(t * 2.7F);
                                if (!(k < 0.02F)) {
                                    Vec3 w = z.was.lerp(z.dir, 0.5);
                                    Vec3 n = w.normalize();
                                    Vec3 p0 = z.from.add(own(a) ? new Vec3(0.0, -0.35, 0.0).add(n.scale(1.2)) : Vec3.ZERO);
                                    float len = (float)w.length() * ease((double)t / 2.4);
                                    List<Vec3> p = new ArrayList<>();
                                    int m = 14;

                                    for (int i = m; i >= 0; i--) {
                                        p.add(p0.add(n.scale((double)len * Math.pow((double)i / (double)m, 1.4))));
                                    }

                                    float u = len / 9.0F;
                                    float go = t * 0.42F;
                                    line(b, SKY, p, 1.75F * k * pulse, u * 0.6F + go * 0.2F, go * 0.2F, 16777215, 0.88F * Math.min(1.0F, k * 2.0F));
                                    line(b, RAY, p, 2.4F * k * pulse, u - go, -go, c[1], 0.95F);
                                    line(b, RAY, p, 1.35F * k, u * 1.4F - go * 1.7F, -go * 1.7F, c[2], 1.0F);
                                    line(b, CineFX.GLOW, p, 0.62F * k * pulse, 0.5F, 0.5F, c[3], 1.0F);
                                    line(b, CineFX.GLOW, p, 0.34F * k, 0.5F, 0.5F, c[3], 1.0F);
                                    Vec3 x = perp(n);
                                    Vec3 y = n.cross(x);

                                    for (int j = 0; j < 2; j++) {
                                        List<Vec3> h = new ArrayList<>();

                                        for (int i = 0; i <= 40; i++) {
                                            double g = (double)(len * (float)i) / 40.0;
                                            double an = (double)j * Math.PI + g * 0.62 - (double)t * 0.9;
                                            double r = 1.25 * (double)k * Math.min(1.0, 0.3 + g * 0.2);
                                            h.add(p0.add(n.scale(g)).add(x.scale(Math.cos(an) * r)).add(y.scale(Math.sin(an) * r)));
                                        }

                                        line(b, CineFX.STREAK, h, 0.11F * k, 0.0F, 1.0F, c[j == 0 ? 2 : 3], 0.9F);
                                    }

                                    for (int i = 0; i < 4; i++) {
                                        double g = ((double)t * 1.9 + (double)((float)i * len / 4.0F)) % (double)Math.max(1.0F, len);
                                        b.disc(
                                            PRESS,
                                            p0.add(n.scale(g)),
                                            n,
                                            k * (1.7F + 0.5F * (float)i % 2.0F),
                                            t * 0.3F,
                                            c[1],
                                            0.55F * (float)(1.0 - g / (double)len)
                                        );
                                    }

                                    if (!own(a)) {
                                        b.disc(GALAXY, p0, n, 2.3F * k, t * 0.3F, 16777215, 1.0F);
                                        b.disc(VORTEX, p0.add(n.scale(0.2)), n, 1.5F * k, -t * 0.5F, c[2], 0.9F);
                                        b.board(CineFX.FLARE, p0, 2.2F * k * pulse, t * 0.05F, c[3], 0.9F);
                                    }

                                    Vec3 e = p0.add(n.scale((double)len));
                                    b.board(CineFX.FLARE, e, 3.4F * k * pulse, t * 0.13F, c[3], 1.0F);
                                    b.board(CineFX.GLOW, e, 3.0F * k, 0.0F, c[1], 1.0F);
                                }
                            }
                        },
                        () -> {
                            if (z.age >= 0) {
                                z.age++;
                                if (--z.left < 0) {
                                    z.age = -1;
                                } else {
                                    Vec3 e = z.from.add(z.dir);
                                    Vec3 n = z.dir.normalize();
                                    spray(e, n.scale(-1.0), 0.5, 0.4, 7.0, c, 11, 0.01F);
                                    if (z.age % 2 == 0) {
                                        WangFX.dust(e, 2.0F, 5);
                                        WangFX.rubble(e, 1.6F, 3);
                                        WangLens.ripple(e, 7.0F, 1.1F, 8);
                                        WangLens.jolt(z.from, 0.9F);
                                    }

                                    for (int i = n(z.from, 2.0); i > 0; i--) {
                                        double g = (double)rnd() * z.dir.length();
                                        star(
                                            z.from.add(n.scale(g)).add(CineFX.ball().scale(1.3)), n.scale(0.1), 0.16F + 0.16F * rnd(), 14, c
                                        );
                                    }
                                }
                            }
                        }
                    )
                };
            }
        }
    }

    private static void line(CineFX.Brush b, RenderType k, List<Vec3> p, float w, float u0, float u1, int col, float a) {
        VertexConsumer o = b.out.getBuffer(k);
        Vec3 l1 = null;
        Vec3 l2 = null;
        float lu = 0.0F;
        float la = 0.0F;
        int m = p.size();

        for (int i = 0; i < m; i++) {
            Vec3 c = p.get(i);
            Vec3 s = p.get(Math.min(m - 1, i + 1)).subtract(p.get(Math.max(0, i - 1))).cross(c.subtract(b.eye));
            if (!(s.lengthSqr() < 1.0E-9)) {
                s = s.normalize().scale((double)w);
                float u = Mth.lerp((float)i / (float)(m - 1), u0, u1);
                float al = a * sat((c.distanceTo(b.eye) - 0.4) / 1.2);
                Vec3 h1 = c.add(s);
                Vec3 h2 = c.subtract(s);
                if (l1 != null) {
                    b.v(o, l1.x, l1.y, l1.z, lu, 0.02F, col, la);
                    b.v(o, h1.x, h1.y, h1.z, u, 0.02F, col, al);
                    b.v(o, h2.x, h2.y, h2.z, u, 0.98F, col, al);
                    b.v(o, l2.x, l2.y, l2.z, lu, 0.98F, col, la);
                }

                l1 = h1;
                l2 = h2;
                lu = u;
                la = al;
            }
        }
    }

    private static void fall(Vec3 at, Vec3 way, LivingEntity v, int run, boolean down, int[] c) {
        int ticks = Math.max(3, run);
        if (down) {
            Vec3 from = at.add(way.scale(-9.0)).add(0.0, 26.0, 0.0);
            CineFX.add(
                ticks + 1,
                (b, t) -> {
                    float k = sat((double)(t / (float)ticks));
                    k *= k;
                    Vec3 p = from.lerp(at, (double)k);
                    Vec3 d = at.subtract(from).normalize();
                    List<Vec3> l = List.of(
                        p.subtract(d.scale((double)(11.0F * Math.min(1.0F, k * 3.0F)))),
                        p.subtract(d.scale((double)(5.0F * Math.min(1.0F, k * 3.0F)))),
                        p.add(d.scale(0.4))
                    );
                    strip(b, SKY, l, 2.0F, 0.0F, 1.0F, 16777215, 0.95F, null);
                    strip(b, RAY, l, 2.6F, -t * 0.3F, 1.0F - t * 0.3F, c[1], 1.0F, null);
                    strip(b, RAY, l, 1.3F, -t * 0.5F, 1.0F - t * 0.5F, c[3], 0.9F, null);
                    ball(b, p, 1.15F, 1.0F, t * 0.03F, c);
                    b.board(CineFX.GLOW, p, 3.0F, 0.0F, c[1], 0.9F);
                    b.board(CineFX.FLARE, p, 3.2F, t * 0.1F, c[3], 0.9F);
                    b.disc(CineFX.RING, at.add(0.0, 0.1, 0.0), Y, 4.4F * (1.15F - k), 0.0F, c[2], 0.25F + 0.7F * k);
                }
            );
        } else {
            Vec3 x = perp(way);
            Vec3 y = way.cross(x);

            for (int i = 0; i < 2; i++) {
                int j = i;
                List<Vec3> path = new ArrayList<>();
                CineFX.add(ticks + 5, (b, t) -> {
                    float k = sat((double)(t / (float)ticks));
                    float q = 5.6F * (1.0F - k * k) + 0.1F;
                    float a = 1.0F - sat((double)((t - (float)ticks) / 5.0F));
                    double an = (double)j * Math.PI + (double)k * 3.4;
                    Vec3 m = v == null ? at : mid(v, b.partial);
                    Vec3 p = m.add(x.scale(Math.cos(an) * (double)q)).add(y.scale(Math.sin(an) * (double)q * 0.55));
                    if (t <= (float)ticks) {
                        path.add(p);
                        if (path.size() > 26) {
                            path.remove(0);
                        }
                    }

                    strip(b, SKY, path, 0.42F, 0.0F, 0.6F, 16777215, a, null);
                    strip(b, CineFX.STREAK, path, 0.5F, 0.0F, 1.0F, c[1 + j], a, null);
                    if (t <= (float)ticks) {
                        ball(b, p, 0.42F, 1.0F, t * 0.03F + (float)j * 0.5F, c);
                        b.board(CineFX.GLOW, p, 1.15F, 0.0F, c[1 + j], 1.0F);
                        b.board(CineFX.FLARE, p, 1.2F, t * 0.1F, c[3], 1.0F);
                    }
                });
            }
        }
    }

    private static void art(LivingEntity a, LivingEntity v, Vec3 at, Vec3 d, Vec3 w, int f, Denji.Move m, int n, int[] c) {
        Vec3 side = perp(w);
        Vec3 g = CineFX.under(at.add(0.0, 0.4, 0.0));
        Vec3 up = side.cross(w).normalize();
        boolean low = at.y - g.y < 2.4;
        if (m == Denji.Move.EXECUTION) {
            last(a, v, at, w, side, g, f, n, c);
        } else {
            switch (f) {
                case 90:
                    switch (m) {
                        case BURST:
                            if (n == 0) {
                                if (a != null) {
                                    helix(at.add(0.0, 0.2, 0.0), new Vec3(0.0, 1.8, 0.0), 1.7F, 1.3F, 1.8F, 4, 16, 0.55F, 0.2F, c, 1.0F);
                                }

                                whirl(g.add(0.0, 0.06, 0.0), Y, 0.8F, 3.4F, 17, c, 0.5F, 0.8F);
                            } else {
                                splash(g, 2.4F, c);
                                crown(g, 0.8F, 6.0F, 1.7F, 16, WATER, c[1], 1.0F, 0.6F);
                                drops(at.add(0.0, 1.0, 0.0), Y, 0.45, 20.0, c);
                                WangLens.ripple(at.add(0.0, 1.0, 0.0), 7.0F, 1.0F, 12);
                            }

                            return;
                        case CYCLONE:
                        case HOOK:
                        default:
                            CineFX.add(
                                10,
                                (b, t) -> {
                                    for (int ix = 0; ix < 3; ix++) {
                                        b.disc(
                                            CineFX.RING,
                                            at.add(w.scale((double)ix * 0.55 * (double)ease((double)(t / 10.0F)))),
                                            w,
                                            0.3F + (1.0F - 0.22F * (float)ix) * ease((double)(t / 10.0F)),
                                            0.0F,
                                            c[ix == 0 ? 3 : 2],
                                            (1.0F - t / 10.0F) * (1.0F - (float)ix * 0.2F)
                                        );
                                    }
                                }
                            );
                            gust(at, w, 0.5, 3.0, 10, 7.0, c, 0.1F);
                            drops(at, w, 0.5, 9.0, c);
                            WangLens.ripple(at, 3.2F, 0.6F, 9);
                            return;
                        case GRIP:
                            fan(POOL, WATER, at, w, up, -1.6, 1.6, 0.9F, 1.6F, 0.6F, 12, c, 1.0F);
                            gust(at, w, 0.5, 2.6, 9, 6.0, c, 0.1F);
                            return;
                        case SIGNATURE:
                            if (n == 0) {
                                return;
                            }

                            float k = 0.9F + 0.3F * (float)n;
                            gust(at, w, 0.6 * (double)k, (double)(4.0F * k), 12, (double)(9.0F * k), c, 0.13F);

                            for (int i = 0; i < n + 1; i++) {
                                int j = i;
                                later(
                                    1 + i,
                                    () -> fan(
                                            POOL,
                                            WATER,
                                            at.add(w.scale((double)j * 0.8 - 0.6)),
                                            w,
                                            side.scale(j % 2 == 0 ? 1.0 : -1.0).add(0.0, 0.7 - 0.3 * (double)j, 0.0).normalize(),
                                            -1.2,
                                            1.2,
                                            1.1F,
                                            1.7F + 0.2F * (float)j,
                                            1.4F,
                                            12,
                                            c,
                                            1.0F
                                        )
                                );
                            }

                            drops(at, w, 0.7, (double)(10.0F * k), c);
                            WangLens.ripple(at, 4.0F * k, 0.6F * k, 11);
                            if (n >= 3) {
                                flash(at, c[1], 2);
                            }

                            return;
                        case ULTIMATE:
                            for (int i = 0; i < 3; i++) {
                                double q = (double)i * 2.094;
                                fan(
                                    POOL,
                                    WATER,
                                    at.subtract(w.scale(0.4)),
                                    w,
                                    side.scale(Math.cos(q)).add(up.scale(Math.sin(q))),
                                    -1.3,
                                    1.3,
                                    1.3F,
                                    2.3F,
                                    2.6F,
                                    15,
                                    c,
                                    1.0F
                                );
                            }

                            helix(at, w.scale(6.0), 0.4F, 1.7F, 1.8F, 4, 16, 0.8F, 0.24F, c, 1.0F);
                            gust(at, w, 1.1, 6.5, 13, 12.0, c, 0.16F);
                            if (low) {
                                splash(g.add(w.scale(1.4)), 2.0F, c);
                            }

                            drops(at, w, 0.9, 24.0, c);
                            flash(at, c[1], 2);
                            WangLens.ripple(at, 8.0F, 1.3F, 14);
                            WangLens.jolt(at, 1.6F);
                            return;
                    }
                case 91:
                    switch (m) {
                        case WAVE:
                            gust(at, w, 1.2, 10.0, 12, 14.0, c, 0.2F);

                            for (int ix = 0; ix < 3; ix++) {
                                later(
                                    1 + ix * 2,
                                    () -> press(at.add(w.scale(1.0 + 2.6 * (double)i)), w, 1.3F + 0.75F * (float)i, 9, c, 1.0F - 0.2F * (float)i)
                                );
                            }

                            if (low) {
                                for (int ix = 1; ix < 5; ix++) {
                                    Vec3 q = CineFX.under(at.add(w.scale((double)(ix * 2))));
                                    WangFX.dust(q, 1.0F, 3);
                                    WangFX.rubble(q, 0.9F, 2);
                                }
                            }

                            WangLens.ripple(at.add(w.scale(2.0)), 6.0F, 1.1F, 11);
                            WangLens.jolt(at, 1.0F);
                            return;
                        case BURST:
                            press(at.add(0.0, 1.0, 0.0), Y, 3.6F + 1.7F * (float)n, 11, c, 1.0F);
                            crown(g, 0.6F, 4.0F + 1.6F * (float)n, 1.5F, 12, TEAR, c[1], 0.9F, 0.7F);
                            if (n == 0) {
                                inked(at.add(0.0, 1.2, 0.0), 2.1F, 6, c);
                                if (a != null) {
                                    glint(a, 10, c);
                                }

                                smoke(at.add(0.0, 0.6, 0.0), 0.9, 6.0, c[0], 0.7F, 24, 0.7F, 0.02);
                            }

                            WangFX.dust(g, 1.4F, 7);
                            WangLens.ripple(at.add(0.0, 1.0, 0.0), (float)(6 + 2 * n), 1.1F, 11);
                            WangLens.jolt(at, 1.0F);
                            return;
                        case ULTIMATE:
                            inked(at.add(0.0, 1.0, 0.0), 2.7F, 7, c);
                            crown(g, 0.6F, 6.0F, 2.2F, 15, TEAR, c[1], 1.0F, 0.6F);
                            press(at.add(0.0, 0.6, 0.0), Y, 6.0F, 13, c, 1.0F);
                            flash(at.add(0.0, 1.0, 0.0), c[1], 2);
                            return;
                        default:
                            inked(at, 1.2F, 6, c);
                            gust(at, w, 0.7, 4.0, 10, 9.0, c, 0.15F);
                            press(at, w, 1.6F, 9, c, 1.0F);
                            return;
                    }
                case 92:
                    switch (m) {
                        case CROSS:
                            gash(at, side.add(up).normalize(), up.subtract(side).normalize(), 1.7F, 14, c);
                            gash(at, side.subtract(up).normalize(), up.add(side).normalize(), 1.7F, 14, c);
                            gust(at, w, 0.8, 3.4, 9, 7.0, c, 0.1F);
                            return;
                        case BURST:
                        case ULTIMATE:
                            if (n == 0) {
                                int life = m == Denji.Move.BURST ? 17 : 16;
                                float big = m == Denji.Move.BURST ? 1.0F : 1.35F;
                                CineFX.add(
                                    life,
                                    (b, t) -> {
                                        Vec3 o = a == null ? at : a.getPosition(b.partial);
                                        float kx = ease((double)(t / 5.0F)) * sat((double)(((float)life - t) / 5.0F));

                                        for (int ix = 0; ix < 9; ix++) {
                                            double ph = (double)ix * 1.3 + (double)t * (0.9 + 0.06 * (double)ix);
                                            float r = big * (1.2F + 0.27F * (float)ix) * kx;
                                            List<Vec3> p = new ArrayList<>();

                                            for (int jx = 0; jx <= 14; jx++) {
                                                double qx = ph + (double)jx * 0.17;
                                                p.add(
                                                    o.add(
                                                        Math.cos(qx) * (double)r,
                                                        0.15 + (double)ix * 0.36 * (double)big + 0.1 * Math.sin(qx * 2.0),
                                                        Math.sin(qx) * (double)r
                                                    )
                                                );
                                            }

                                            strip(b, RIP, p, 0.16F * big, 0.0F, 1.0F, c[0], kx * 0.8F, null);
                                            strip(b, TEAR, p, 0.13F * big, 0.0F, 1.0F, c[ix % 3 == 0 ? 1 : 2], kx, null);
                                            strip(b, CineFX.STREAK, p, 0.03F, 0.0F, 1.0F, c[3], kx, null);
                                        }
                                    }
                                );
                                crown(g, 1.0F, 4.0F * big, 1.0F, 14, RIP, CineFX.dust(CineFX.ground(at), at), 0.6F, 0.4F);
                                WangFX.dust(g, 1.6F, 9);
                                WangFX.rubble(g, 1.1F, 5);
                                return;
                            }

                            for (int ix = 0; ix < 3; ix++) {
                                double qx = (double)ix * 1.05;
                                gash(
                                    at.add(0.0, 1.2, 0.0),
                                    side.scale(Math.cos(qx)).add(up.scale(Math.sin(qx))),
                                    side.scale(-Math.sin(qx)).add(up.scale(Math.cos(qx))),
                                    2.7F,
                                    15,
                                    c
                                );
                            }

                            gust(at.add(0.0, 1.0, 0.0), w, 1.4, 5.0, 11, 12.0, c, 0.13F);
                            WangFX.cracks(g, 3.6F, 60, 92, 0.2F);
                            flash(at.add(0.0, 1.0, 0.0), c[1], 2);
                            return;
                        case CYCLONE:
                        case GRIP:
                        case HOOK:
                        default: {
                            double q = m == Denji.Move.SMASH ? 1.4 : 0.5;
                            gash(
                                at.add(0.0, m == Denji.Move.SMASH ? 1.0 : 0.0, 0.0),
                                side.scale(Math.cos(q)).add(up.scale(Math.sin(q))),
                                side.scale(-Math.sin(q)).add(up.scale(Math.cos(q))),
                                1.8F,
                                13,
                                c
                            );
                            gust(at, w, 0.7, 3.0, 9, 6.0, c, 0.1F);
                            return;
                        }
                        case SIGNATURE: {
                            double q = (double)n * 1.05 + 0.3;
                            gash(
                                at.add(w.scale(0.25 * (double)n)),
                                side.scale(Math.cos(q)).add(up.scale(Math.sin(q))),
                                side.scale(-Math.sin(q)).add(up.scale(Math.cos(q))),
                                1.45F + 0.3F * (float)n,
                                15 + 2 * n,
                                c
                            );
                            gust(at, w, 0.7, 2.4 + (double)n, 8, 5.0, c, 0.09F);
                            return;
                        }
                    }
                case 93:
                    switch (m) {
                        case BURST:
                        case SIGNATURE:
                        case ULTIMATE:
                            if (n == 0) {
                                float r = m == Denji.Move.BURST ? 4.0F : (m == Denji.Move.ULTIMATE ? 3.8F : 3.0F);
                                int life = m == Denji.Move.BURST ? 16 : (m == Denji.Move.ULTIMATE ? 28 : 9);
                                Vec3 q = m == Denji.Move.BURST ? at.add(0.0, 0.9, 0.0) : at;
                                Vec3 nor = m == Denji.Move.ULTIMATE ? w : Y;
                                whirl(q, nor, r, 0.7F, life, c, 0.75F, 1.0F);
                                whirl(q.add(nor.scale(0.35)), nor, r * 0.7F, 0.4F, life, c, 1.1F, 0.8F);
                                if (low) {
                                    whirl(g.add(0.0, 0.07, 0.0), Y, r * 1.2F, 1.0F, life, c, 0.5F, 0.6F);
                                }

                                int[] k = new int[]{0};
                                CineFX.add(life, (b, t) -> {
                                }, () -> {
                                    if (k[0]++ % 2 == 0) {
                                        inward(q, (double)r * 1.3, 5.0, c);
                                    }
                                });
                                WangLens.hole(q, 0.7F, life);
                                WangFX.stones(g, r, (int)(8.0F * GarouTune.power()), life, 0.012F);
                                return;
                            }

                            Vec3 q = m == Denji.Move.BURST ? at.add(0.0, 0.9, 0.0) : at;
                            if (m == Denji.Move.ULTIMATE) {
                                helix(q, w.scale(9.0), 0.5F, 1.9F, 2.6F, 5, 18, 1.0F, 0.24F, c, 1.0F);

                                for (int ix = 0; ix < 4; ix++) {
                                    later(
                                        1 + ix * 2,
                                        () -> whirl(
                                                q.add(w.scale(1.5 + 1.8 * (double)i)),
                                                w,
                                                0.6F,
                                                1.7F + 0.5F * (float)i,
                                                11,
                                                c,
                                                i % 2 == 0 ? 1.0F : -1.0F,
                                                1.0F
                                            )
                                    );
                                }

                                gust(q, w, 1.2, 8.0, 14, 10.0, c, 0.15F);
                                flash(q, c[1], 2);
                                WangLens.ripple(q, 9.0F, 1.4F, 14);
                                WangLens.jolt(q, 1.6F);
                            } else {
                                helix(q.subtract(0.0, 1.0, 0.0), new Vec3(0.0, 4.0, 0.0), 0.4F, 2.4F, 1.8F, 4, 14, 0.8F, 0.18F, c, 1.0F);
                                whirl(q, Y, 0.6F, 4.0F, 13, c, -0.8F, 1.0F);
                                spray(q, Y, 0.5, 0.3, 16.0, c, 12, 0.02F);
                                WangLens.ripple(q, 6.0F, 1.1F, 11);
                                WangLens.jolt(q, 0.9F);
                            }

                            return;
                        case CYCLONE:
                        case GRIP:
                        case HOOK:
                        default:
                            whirl(at, w, 0.3F, 1.5F, 11, c, 0.95F, 1.0F);
                            helix(at.subtract(w.scale(0.3)), w.scale(3.0), 0.2F, 0.85F, 1.6F, 3, 11, 0.8F, 0.11F, c, 1.0F);
                            if (m == Denji.Move.SLASH5) {
                                gust(at, w, 0.6, 3.6, 10, 6.0, c, 0.1F);
                            }

                            return;
                        case SLASH4:
                            helix(at, new Vec3(0.0, 4.0, 0.0), 0.5F, 1.4F, 2.0F, 3, 13, 0.8F, 0.15F, c, 1.0F);
                            whirl(g.add(0.0, 0.07, 0.0), Y, 0.6F, 2.4F, 12, c, 0.8F, 1.0F);
                            return;
                    }
                case 94:
                    switch (m) {
                        case WAVE:
                            WangFX.rift(at.add(d.scale(0.5)), d, 10.0F, 16, 94, 0.18F);

                            for (int i = 1; i < 6; i++) {
                                Vec3 p = at.add(d.scale((double)i / 6.0));
                                zaps(p, 0.9, 2.0, 0.16F, 6, c);
                                if (i % 2 == 0) {
                                    press(p, w, 1.2F, 8, c, 0.6F);
                                }
                            }

                            gust(at, w, 0.4, 7.0, 10, 6.0, c, 0.09F);
                            WangLens.ripple(at.add(w.scale(3.0)), 5.0F, 0.9F, 10);
                            return;
                        case CERO:
                        case SAW_THROW:
                        case CROSS:
                        case CYCLONE:
                        case GRIP:
                        case HOOK:
                        case SLASH4:
                        default:
                            inked(at, 1.0F, 5, c);
                            zaps(at, 1.5, 5.0, 0.24F, 7, c);
                            gust(at, w, 0.5, 4.4, 9, 6.0, c, 0.1F);
                            return;
                        case BURST:
                            if (n < 5) {
                                zaps(at, 1.5, 5.0, 0.26F, 6, c);
                                inked(at, 0.95F, 5, c);
                                if (a != null) {
                                    shade(a, 9, 1837112, 0.75F);
                                    return;
                                }
                            } else {
                                press(at.add(0.0, 1.0, 0.0), Y, 7.0F, 12, c, 1.0F);
                                zaps(at.add(0.0, 1.0, 0.0), 5.0, 9.0, 0.42F, 9, c);
                                WangFX.cracks(g, 4.4F, 54, 94, 1.0F);
                                smoke(at.add(0.0, 1.0, 0.0), 0.8, 7.0, 656148, 0.9F, 24, 0.8F, 0.02);
                                flash(at.add(0.0, 1.0, 0.0), c[1], 2);
                                WangLens.ripple(at.add(0.0, 1.0, 0.0), 8.0F, 1.2F, 12);
                            }

                            return;
                        case SIGNATURE:
                            if (n == 0) {
                                Vec3 p = at.subtract(w.scale(1.6));
                                CineFX.add(16, (b, t) -> {
                                    float z = Math.min(1.0F, t) * sat((double)((16.0F - t) / 12.0F));
                                    b.ribbon(CineFX.STREAK, p, at.add(w.scale(2.6 * (double)ease((double)(t / 3.0F)))), 0.02F, 0.1F * z, c[3], z, z);
                                    b.ribbon(CineFX.GLOW, p, at.add(w.scale(2.6 * (double)ease((double)(t / 3.0F)))), 0.05F, 0.3F * z, c[1], z, z);
                                });
                                later(6, () -> zaps(at, 0.9, 4.0, 0.14F, 6, c));
                                later(10, () -> inward(at, 1.6, 9.0, c));
                            } else {
                                nil(at, 2.1F, c);
                                zaps(at, 2.4, 9.0, 0.34F, 9, c);
                            }

                            return;
                        case ULTIMATE:
                            Vec3 q = at.add(w.scale(1.2));
                            nil(q, 2.6F, c);

                            for (int i = 0; i < 7; i++) {
                                zap(q, q.add(w.scale((double)(5.0F + 3.0F * rnd()))).add(CineFX.ball().scale(2.4)), 0.5F, 9 + i % 3, c);
                            }

                            gust(at, w, 1.1, 9.0, 14, 13.0, c, 0.18F);
                            WangFX.glass(q, w, 2.6F, 20, 94);
                            press(q, w, 5.0F, 13, c, 1.0F);
                            flash(q, c[1], 2);
                            WangLens.shatter(q, 0.55F, 9);
                            WangLens.ripple(q, 10.0F, 1.7F, 15);
                            WangLens.jolt(q, 2.0F);
                            if (low) {
                                WangFX.cracks(g.add(w.scale(2.0)), 4.6F, 70, 94, 1.0F);
                            }

                            return;
                        case DASH:
                        case LUNGE:
                            Vec3 q = m == Denji.Move.LUNGE ? at.add(d) : (v == null ? at : mid(v, 1.0F));

                            for (int i = 0; i < 3; i++) {
                                zap(
                                    at.add(CineFX.ball().scale(0.3)).add(0.0, m == Denji.Move.DASH ? 1.0 : 0.0, 0.0),
                                    q.add(CineFX.ball().scale(0.4)),
                                    0.35F,
                                    6 + i,
                                    c
                                );
                            }

                            if (m == Denji.Move.LUNGE) {
                                CineFX.add(10, (b, t) -> {
                                    float z = 1.0F - t / 10.0F;
                                    List<Vec3> l = List.of(at, at.lerp(q, 0.5), q);
                                    strip(b, RIP, l, 0.34F * z, 0.0F, 1.0F, 327947, z, null);
                                    strip(b, TEAR, l, 0.22F * z, 0.0F, 1.0F, c[2], z, null);
                                });
                            }

                            return;
                    }
                case 95:
                    int soil = CineFX.dust(CineFX.ground(at), at);
                    switch (m) {
                        case WAVE:
                            crown(g, 0.4F, 2.6F, 1.4F, 13, RIP, soil, 0.9F, 0.5F);
                            boulders(g.add(w.scale(1.6)), 1.4, 5.0, 0.42);
                            WangFX.dust(g, 1.5F, 8);
                            press(at.add(0.0, 0.3, 0.0), Y, 3.4F, 11, c, 0.9F);
                            WangLens.jolt(g, 1.5F);
                            return;
                        case BURST:
                            float r = 3.0F + 1.7F * (float)n;
                            crown(g, 0.6F, r * 1.6F, 0.9F + 0.55F * (float)n, 14 + 2 * n, RIP, soil, 0.95F, 0.6F);
                            if (n == 2) {
                                crown(g, 0.6F, r * 1.35F, 1.4F, 13, TEAR, c[1], 0.7F, 0.6F);
                                inked(g.add(0.0, 1.2, 0.0), 2.6F, 6, c);
                                flash(g.add(0.0, 1.0, 0.0), c[1], 2);
                            }

                            boulders(g, 1.6 + (double)n, (double)(3 + 3 * n), 0.32 + 0.07 * (double)n);
                            WangFX.dust(g, 1.5F + 0.5F * (float)n, 9 + 4 * n);
                            WangLens.ripple(g.add(0.0, 0.5, 0.0), r * 1.8F, 1.0F + 0.3F * (float)n, 12);
                            WangLens.jolt(g, 1.2F + 0.6F * (float)n);
                            return;
                        case ULTIMATE:
                            if (n == 0) {
                                for (int i = 0; i < 4; i++) {
                                    later(1 + i * 2, () -> {
                                        press(at.add(0.0, 2.1, 0.0), Y, 3.0F + (float)i * 1.6F, 11, c, 0.8F);
                                        WangLens.ripple(at.add(0.0, 2.0, 0.0), (float)(5 + 2 * i), 0.7F, 9);
                                    });
                                }

                                WangFX.stones(at, 5.5F, (int)(20.0F * GarouTune.power()), 26, 0.006F);
                                if (a != null) {
                                    glint(a, 14, c);
                                }

                                WangLens.jolt(at, 1.2F);
                                return;
                            }

                            float k = n == 3 ? 2.0F : 1.0F;
                            crown(g, 0.6F, 5.0F * k, 1.5F * k, 14 + (int)(5.0F * k), RIP, soil, 1.0F, 0.6F);
                            boulders(g.add(w.scale(n == 3 ? 3.0 : 0.0)), (double)(2.0F * k), (double)(5.0F * k), 0.34 + 0.16 * (double)k);
                            WangFX.dust(g, 1.6F * k, (int)(9.0F * k));
                            WangLens.ripple(g.add(0.0, 0.6, 0.0), 7.0F * k, 0.9F * k, 13);
                            WangLens.jolt(g, 1.4F * k);
                            if (n == 3) {
                                crown(g, 0.8F, 8.0F, 2.1F, 16, TEAR, c[1], 0.8F, 0.6F);
                                inked(g.add(0.0, 1.6, 0.0), 3.4F, 7, c);
                                flash(g.add(0.0, 1.0, 0.0), c[1], 2);
                            }

                            return;
                        case DASH:
                            WangFX.cracks(g, 1.5F, 40, 95, 0.35F);
                            crown(g, 0.3F, 2.0F, 0.7F, 11, RIP, soil, 0.8F, 0.5F);
                            WangFX.dust(g, 1.2F, 6);
                            WangFX.rubble(g, 1.1F, 4);
                            WangLens.jolt(g, 0.7F);
                            return;
                        default:
                            float k = m != Denji.Move.SIGNATURE && m != Denji.Move.SMASH ? 1.0F : 1.5F;
                            press(g.add(0.0, 0.35, 0.0), Y, 4.0F * k, 12, c, 1.0F);
                            crown(g, 0.5F, 3.4F * k, 1.3F * k, 15, RIP, soil, 0.95F, 0.55F);
                            boulders(g, 1.4 * (double)k, (double)(4.0F * k), 0.4);
                            WangFX.dust(g, 1.4F * k, (int)(8.0F * k));
                            if (k > 1.0F) {
                                inked(g.add(0.0, 1.2, 0.0), 2.4F, 6, c);
                            }

                            WangLens.jolt(g, 1.3F * k);
                            return;
                    }
                case 96:
                    switch (m) {
                        case WAVE:
                        case SIGNATURE:
                            if (m == Denji.Move.SIGNATURE && n == 0) {
                                press(at.add(0.0, 0.6, 0.0), Y, 3.4F, 10, c, 0.9F);
                                feathers(at.add(0.0, 1.0, 0.0), new Vec3(0.0, 0.1, 0.0), 1.8, 8.0, 28, c);
                                if (low) {
                                    WangFX.dust(g, 1.5F, 9);
                                }

                                return;
                            }

                            Vec3 o = side.scale(1.2);
                            gust(at.add(o), w, 1.4, 11.0, 14, 12.0, c, 0.2F);
                            gust(at.subtract(o), w, 1.4, 11.0, 14, 12.0, c, 0.2F);

                            for (int i = -1; i <= 1; i += 2) {
                                fan(
                                    RIP,
                                    TEAR,
                                    at.subtract(w.scale(0.6)),
                                    w,
                                    side.scale((double)i).add(0.0, 0.35, 0.0).normalize(),
                                    0.1,
                                    1.5,
                                    1.6F,
                                    3.2F,
                                    3.0F,
                                    12,
                                    c,
                                    1.0F
                                );
                            }

                            for (int i = 0; i < 3; i++) {
                                later(1 + i * 2, () -> press(at.add(w.scale(1.5 + 2.6 * (double)i)), w, 2.2F + (float)i, 10, c, 0.9F - 0.2F * (float)i));
                            }

                            feathers(at.add(w), w.scale(0.28), 2.0, 12.0, 32, c);
                            WangLens.ripple(at.add(w.scale(3.0)), 9.0F, 1.2F, 13);
                            WangLens.jolt(at, 1.1F);
                            return;
                        case CERO:
                        case SAW_THROW:
                        case CROSS:
                        case CYCLONE:
                        case GRIP:
                        case HOOK:
                        default:
                            fan(RIP, TEAR, at.subtract(w.scale(0.8)), w, side.add(0.0, 0.5, 0.0).normalize(), -1.3, 1.3, 1.0F, 1.9F, 1.2F, 11, c, 1.0F);
                            fan(
                                RIP,
                                TEAR,
                                at.subtract(w.scale(0.8)),
                                w,
                                side.scale(-1.0).add(0.0, 0.5, 0.0).normalize(),
                                -1.3,
                                1.3,
                                1.0F,
                                1.9F,
                                1.2F,
                                11,
                                c,
                                1.0F
                            );
                            gust(at, w, 0.8, 4.0, 10, 7.0, c, 0.12F);
                            feathers(at, w.scale(0.13), 1.4, 6.0, 28, c);
                            return;
                        case BURST:
                            int life = 17;
                            CineFX.add(life, (b, t) -> {
                                Vec3 o = a == null ? at : a.getPosition(b.partial);
                                float kx = ease((double)(t / 5.0F)) * sat((double)(((float)life - t) / 5.0F));

                                for (int ix = 0; ix < 8; ix++) {
                                    double ph = (double)(-ix) * 0.9 - (double)t * (0.62 - 0.02 * (double)ix);
                                    float r = (0.9F + 0.42F * (float)ix) * kx;
                                    List<Vec3> p = new ArrayList<>();

                                    for (int jx = 14; jx >= 0; jx--) {
                                        double q = ph + (double)jx * 0.2;
                                        p.add(o.add(Math.cos(q) * (double)r, -0.3 + (double)ix * 0.55, Math.sin(q) * (double)r));
                                    }

                                    strip(b, RIP, p, 0.22F, 0.0F, 1.0F, c[0], kx * 0.6F, null);
                                    strip(b, TEAR, p, 0.22F, 0.0F, 1.0F, c[1 + ix % 2], kx * 0.9F, null);
                                }
                            });
                            feathers(at.add(0.0, 1.5, 0.0), new Vec3(0.0, 0.05, 0.0), 3.4, 15.0, 34, c);
                            crown(g, 1.0F, 5.0F, 1.4F, 16, RIP, CineFX.dust(CineFX.ground(at), at), 0.6F, 0.4F);
                            WangLens.ripple(at.add(0.0, 1.0, 0.0), 6.0F, 0.8F, 12);
                            return;
                        case ULTIMATE:
                            if (n == 0) {
                                press(at.add(0.0, 0.5, 0.0), Y, 5.0F, 12, c, 1.0F);
                                crown(g, 0.6F, 4.6F, 2.0F, 14, TEAR, c[2], 0.8F, 0.3F);
                                feathers(at.add(0.0, 1.0, 0.0), new Vec3(0.0, 0.22, 0.0), 2.4, 14.0, 40, c);
                                gust(at, Y, 1.0, 7.0, 13, 10.0, c, 0.13F);
                                return;
                            }

                            inked(at, 2.8F, 7, c);
                            press(at, Y, 6.0F, 13, c, 1.0F);
                            gust(at, w, 1.4, 9.0, 12, 12.0, c, 0.18F);
                            flash(at, c[1], 2);
                            return;
                        case SLASH4:
                            press(at.add(0.0, 0.5, 0.0), Y, 2.8F, 10, c, 0.9F);
                            feathers(at.add(0.0, 1.0, 0.0), new Vec3(0.0, 0.15, 0.0), 1.5, 7.0, 30, c);
                            gust(at.add(0.0, 0.6, 0.0), Y, 0.7, 4.0, 10, 8.0, c, 0.1F);
                            if (low) {
                                WangFX.dust(g, 1.2F, 7);
                            }

                            return;
                    }
                default:
                    switch (m) {
                        case BURST:
                            if (n == 0) {
                                galaxy(p -> g.add(0.0, 0.08, 0.0), Y, 8.4F, 15, 0.08F, 1.0F);
                                Vec3 top = at.add(0.0, 5.4, 0.0);
                                CineFX.add(14, (b, t) -> {
                                    float kx = ease((double)(t / 6.0F));
                                    ball(b, top, 1.05F * kx, sat((double)((14.0F - t) / 2.0F)), t * 0.03F, c);
                                    b.board(CineFX.GLOW, top, 3.2F * kx, 0.0F, c[1], 0.8F);
                                    b.disc(GALAXY, top, new Vec3(0.2, 1.0, 0.1), 3.6F * kx, t * 0.3F, 16777215, kx * sat((double)((14.0F - t) / 3.0F)));
                                });
                                WangFX.stones(at, 7.0F, (int)(22.0F * GarouTune.power()), 13, 0.014F);
                                WangLens.hole(top, 1.6F, 13);
                            } else {
                                crown(g, 8.0F, 0.6F, 2.6F, 9, TEAR, c[1], 0.8F, 0.1F);
                                press(g.add(0.0, 0.2, 0.0), Y, 10.0F, 13, c, 1.0F);
                                WangFX.cracks(g, 8.0F, 70, 97, 0.8F);
                                CineFX.add(8, (b, t) -> {
                                    for (int ix = 0; ix < 26; ix++) {
                                        double q = (double)ix * 2.4;
                                        double r = (double)(1.0F + 7.0F * hash(ix));
                                        float z = 1.0F - t / 8.0F;
                                        Vec3 p = g.add(Math.cos(q) * r, (double)(7.0F * (1.0F - ease((double)(t / 3.0F)))), Math.sin(q) * r);
                                        b.ribbon(CineFX.STREAK, p, p.add(0.0, (double)(5.0F * z), 0.0), 0.12F, 0.0F, c[1 + ix % 3], z, 0.0F);
                                    }
                                });
                                WangFX.dust(g, 3.0F, 18);
                                WangLens.ripple(g.add(0.0, 0.5, 0.0), 16.0F, 1.6F, 14);
                                WangLens.jolt(g, 2.0F);
                            }
                            break;
                        case CYCLONE:
                        case HOOK:
                        case SIGNATURE:
                        case SLASH4:
                        case DASH:
                        case LUNGE:
                        default:
                            galaxy(p -> at.add(w.scale(0.25)), w, 1.7F, 13, 0.4F, 1.0F);
                            press(at, w, 2.0F, 10, c, 0.9F);
                            gust(at, w, 0.5, 4.4, 10, 6.0, c, 0.11F);

                            for (int i = n(at, 7.0); i > 0; i--) {
                                star(at, w.scale(0.1 + 0.16 * (double)rnd()).add(CineFX.ball().scale(0.06)), 0.14F + 0.16F * rnd(), 14, c);
                            }

                            WangLens.ripple(at, 4.0F, 0.8F, 9);
                            break;
                        case GRIP:
                            if (n == 0) {
                                galaxy(p -> v == null ? at : mid(v, p), new Vec3(0.3, 1.0, 0.2), 1.9F, 15, 0.35F, 1.0F);
                                if (v != null) {
                                    CineFX.add(
                                        8,
                                        (b, t) -> {
                                            Vec3 p = mid(v, b.partial);
                                            float z = sat((double)((8.0F - t) / 4.0F));

                                            for (int ix = 0; ix < 3; ix++) {
                                                b.disc(
                                                    CineFX.RING,
                                                    p,
                                                    new Vec3(Math.sin((double)ix * 2.1 + (double)t * 0.2), 0.7, Math.cos((double)ix * 2.1 + (double)t * 0.2)),
                                                    1.5F - 0.5F * ease((double)(t / 6.0F)),
                                                    0.0F,
                                                    c[1 + ix % 3],
                                                    z
                                                );
                                            }
                                        }
                                    );
                                }
                            } else {
                                press(at, Y, 3.0F, 10, c, 1.0F);
                                gust(at, w, 0.6, 5.0, 9, 7.0, c, 0.12F);
                            }
                            break;
                        case ULTIMATE:
                            if (n == 0) {
                                CineFX.add(
                                    20,
                                    (b, t) -> {
                                        if (a != null) {
                                            Vec3 p = limb(a, 0, a.getEyePosition(b.partial).add(a.getViewVector(b.partial).scale(1.3)).add(0.0, -0.3, 0.0));
                                            float kx = ease((double)(t / 16.0F)) * (own(a) ? 0.55F : 1.0F);
                                            Vec3 z = a.getViewVector(b.partial);
                                            ball(b, p, 0.52F * kx, 1.0F, t * 0.04F, c);
                                            b.board(CineFX.GLOW, p, 2.4F * kx, 0.0F, c[1], 0.9F);
                                            b.board(CineFX.FLARE, p, 2.6F * kx, t * 0.12F, c[3], 0.9F);

                                            for (int ix = 0; ix < 3; ix++) {
                                                b.disc(
                                                    ix == 0 ? GALAXY : CineFX.RING,
                                                    p,
                                                    z.add(Math.sin((double)t * 0.13 + (double)(ix * 2)), Math.cos((double)t * 0.1 + (double)ix), 0.0)
                                                        .normalize(),
                                                    kx * (1.9F - 0.35F * (float)ix),
                                                    t * 0.2F,
                                                    ix == 0 ? 16777215 : c[ix],
                                                    0.95F
                                                );
                                            }
                                        }
                                    }
                                );
                                int[] k = new int[]{0};
                                CineFX.add(18, (b, t) -> {
                                }, () -> {
                                    k[0]++;
                                    Vec3 p = limb(a, 0, at);
                                    inward(p, 4.6, 5.0, c);
                                    if (k[0] % 5 == 0) {
                                        WangLens.ripple(p, 5.0F, -0.6F, 6);
                                    }
                                });
                                WangLens.hole(at, 0.9F, 19);
                                if (a == MC.player) {
                                    CineFX.dusk(0.55F, 38, 131594);
                                    WangLens.rim(0.7F, 34);
                                }
                            } else {
                                press(at, w, 5.0F, 13, c, 1.0F);
                                galaxy(p -> at, w, 4.4F, 18, 0.4F, 1.0F);
                                WangLens.ripple(at, 9.0F, 1.6F, 14);
                                WangLens.lines(at, 0.8F, 8);
                            }
                            break;
                        case SMASH:
                            nova(at.add(0.0, 1.0, 0.0), 5.4F, 1, c);
                            crown(g, 0.8F, 8.0F, 1.7F, 17, RIP, CineFX.dust(CineFX.ground(at), at), 0.9F, 0.6F);
                    }
            }
        }
    }

    private static void nil(Vec3 at, float r, int[] c) {
        CineFX.add(
            11,
            (b, t) -> {
                float k = ease((double)(t / 4.0F)) * r;
                float a = sat((double)((11.0F - t) / 6.0F));
                float z = k * 0.42F * a;
                Vec3 n = at.subtract(b.eye).normalize();
                Vec3 x = perp(n);
                Vec3 y = n.cross(x);

                for (int i = 0; i < 18; i++) {
                    double p = (double)i * 0.349;
                    double q = p + 0.349;
                    b.solid(
                        at,
                        at.add(x.scale(Math.cos(p) * (double)z)).add(y.scale(Math.sin(p) * (double)z)),
                        at.add(x.scale(Math.cos(q) * (double)z)).add(y.scale(Math.sin(q) * (double)z)),
                        at,
                        131078,
                        1.0F
                    );
                }

                b.board(CineFX.RING, at, z * 1.3F, 0.0F, c[3], a);
                b.board(CineFX.GLOW, at, k * 1.1F, 0.0F, c[1], a * 0.8F);
                b.board(GLINT, at, k * 1.25F, 0.4F, c[1], a);
            }
        );
    }

    private static void last(LivingEntity a, LivingEntity v, Vec3 at, Vec3 w, Vec3 side, Vec3 g, int f, int n, int[] c) {
        int[] beats = GarouArt.BEATS[f - 90];
        boolean end = n == beats.length - 1;
        switch (f) {
            case 90:
                double qx = (double)n * 1.9;
                Vec3 o = side.scale(Math.cos(qx)).add(0.0, Math.sin(qx), 0.0);
                fan(POOL, WATER, at.subtract(w.scale(0.7)), w, o, -1.4, 1.4, 0.9F, end ? 2.6F : 1.5F, end ? 2.0F : 0.7F, end ? 16 : 11, c, 1.0F);
                if (n == 2 || end) {
                    helix(at.subtract(0.0, end ? 0.0 : 1.0, 0.0), new Vec3(0.0, end ? -3.4 : 4.0, 0.0), 0.4F, 1.6F, 1.8F, 4, 15, 0.8F, 0.18F, c, 1.0F);
                    drops(at, Y, 0.6, 18.0, c);
                }

                if (n > 2 && !end) {
                    press(at, Y, 1.4F, 8, c, 0.6F);
                }

                if (end) {
                    flash(at, c[1], 2);
                    gust(at, new Vec3(0.0, -1.0, 0.0), 1.2, 6.0, 11, 10.0, c, 0.16F);
                }
                break;
            case 91:
                inked(at, end ? 2.6F : 1.05F, 6, c);
                if (n % 2 == 0 || end) {
                    press(at, w, end ? 5.0F : 1.9F, 10, c, 1.0F);
                }

                gust(at, end ? new Vec3(0.0, -1.0, 0.0) : w, 0.6, end ? 5.0 : 2.6, 9, end ? 12.0 : 5.0, c, 0.13F);
                if (end) {
                    flash(at, c[1], 2);
                }
                break;
            case 92:
                double q = (double)n * 1.35 + 0.4;
                Vec3 up = new Vec3(0.0, 1.0, 0.0);
                float k = end ? 3.1F : (n < 4 ? 1.0F : 1.6F);
                gash(
                    at,
                    side.scale(Math.cos(q)).add(up.scale(Math.sin(q))),
                    side.scale(-Math.sin(q)).add(up.scale(Math.cos(q))),
                    k,
                    end ? 26 : 13,
                    c
                );
                if (end) {
                    gash(
                        at,
                        side.scale(Math.cos(q + 1.57)).add(up.scale(Math.sin(q + 1.57))),
                        side.scale(-Math.sin(q + 1.57)).add(up.scale(Math.cos(q + 1.57))),
                        k,
                        26,
                        c
                    );
                    gust(at, w, 1.4, 7.0, 13, 14.0, c, 0.14F);
                    flash(at, c[1], 2);
                    WangLens.ripple(at, 7.0F, 1.2F, 12);
                }
                break;
            case 93:
                if (n == 100) {
                    whirl(at, w, 4.2F, 0.8F, 24, c, 0.8F, 1.0F);
                    if (at.y - g.y < 3.0) {
                        whirl(g.add(0.0, 0.07, 0.0), Y, 5.0F, 1.0F, 26, c, 0.45F, 0.8F);
                    }

                    WangLens.hole(at, 0.9F, 20);
                    return;
                }

                whirl(at, w, 0.3F, end ? 5.0F : 1.8F, end ? 20 : 11, c, n % 2 == 0 ? 0.9F : -0.9F, 1.0F);
                if (end) {
                    helix(at, w.scale(10.0), 0.6F, 2.4F, 3.0F, 6, 22, 1.1F, 0.26F, c, 1.0F);

                    for (int i = 0; i < 5; i++) {
                        int j = i;
                        later(
                            2 + 2 * i,
                            () -> whirl(at.add(w.scale((double)(2 * j))), w, 0.6F, 2.0F + 0.5F * (float)j, 12, c, j % 2 == 0 ? 1.0F : -1.0F, 1.0F)
                        );
                    }

                    flash(at, c[1], 2);
                    WangLens.ripple(at, 11.0F, 1.7F, 16);
                    WangLens.jolt(at, 2.0F);
                }
                break;
            case 94:
                if (end) {
                    nil(at, 4.0F, c);
                    zaps(at, 5.0, 14.0, 0.5F, 12, c);
                    WangFX.glass(at, w, 3.2F, 24, 94);
                    press(at, w, 7.0F, 15, c, 1.0F);
                    WangLens.shatter(at, 0.8F, 12);
                    flash(at, c[1], 2);
                    WangLens.ripple(at, 13.0F, 2.0F, 17);
                    smoke(at, 1.0, 10.0, 656148, 1.1F, 34, 0.85F, 0.03);
                } else {
                    zaps(at, 1.3, 4.0, 0.24F, 5, c);
                    if (n % 3 == 0) {
                        inked(at, 1.0F, 5, c);
                    }

                    if (n == beats.length - 2) {
                        WangLens.thaw();
                        zaps(at, 2.4, 6.0, 0.3F, 9, c);
                    }
                }
                break;
            case 95:
                int soil = CineFX.dust(CineFX.ground(g), g);
                boolean low = at.y - g.y < 3.0;
                press(at, end ? Y : w, end ? 8.0F : 3.0F, end ? 17 : 11, c, 1.0F);
                if (low) {
                    crown(g, 0.6F, end ? 10.0F : 4.0F, end ? 3.0F : 1.4F, end ? 24 : 15, RIP, soil, 1.0F, 0.6F);
                    boulders(g, end ? 5.0 : 2.0, end ? 16.0 : 5.0, end ? 0.62 : 0.4);
                    WangFX.dust(g, end ? 3.4F : 1.7F, end ? 22 : 9);
                }

                inked(at, end ? 3.8F : 1.8F, 7, c);
                if (end) {
                    flash(at, c[1], 2);
                }
                break;
            case 96:
                if (n == 100) {
                    return;
                }

                feathers(at, new Vec3(0.0, end ? 0.2 : 0.04, 0.0), end ? 4.0 : 1.4, end ? 26.0 : 4.0, 34, c);
                if (end) {
                    crown(g, 0.8F, 9.0F, 3.6F, 21, TEAR, c[2], 1.0F, 0.35F);
                    press(at, Y, 8.0F, 16, c, 1.0F);
                    inked(at, 3.2F, 7, c);
                    flash(at, c[1], 2);
                } else {
                    fan(
                        RIP,
                        TEAR,
                        at.subtract(w.scale(0.8)),
                        w,
                        side.scale(n % 2 == 0 ? 1.0 : -1.0).add(0.0, 0.6 - 0.4 * (double)(n % 4), 0.0).normalize(),
                        -1.2,
                        1.2,
                        1.0F,
                        1.7F,
                        1.0F,
                        10,
                        c,
                        1.0F
                    );
                }
                break;
            default:
                switch (n) {
                    case 100:
                        if (a == MC.player || v == MC.player) {
                            CineFX.dusk(0.8F, 112, 131592);
                            WangLens.rim(0.6F, 106);
                        }

                        galaxy(p -> g.add(0.0, 0.09, 0.0), Y, 11.0F, 104, 0.02F, 0.95F);
                        WangLens.ripple(at.add(0.0, 1.0, 0.0), 16.0F, 1.3F, 18);
                        break;
                    case 101:
                        galaxy(p -> v == null ? at : mid(v, p), new Vec3(0.2, 1.0, 0.3), 2.8F, 24, 0.25F, 1.0F);
                        WangFX.stones(at, 6.0F, (int)(20.0F * GarouTune.power()), 22, 0.01F);
                        WangLens.hole(at, 1.0F, 14);
                        break;
                    case 102:
                        WangFX.rift(at, side.add(0.0, 1.1, 0.0), 4.6F, 24, 97, 0.7F);
                        gate(p -> at, w, 2.6F, 20, c);
                        WangLens.shatter(at, 0.8F, 12);
                        WangLens.jolt(at, 1.6F);
                        break;
                    case 103:
                        WangLens.hole(at, 1.1F, 22);
                        if (a == MC.player || v == MC.player) {
                            WangLens.rim(0.95F, 34);
                        }

                        WangFX.stones(g, 7.0F, (int)(24.0F * GarouTune.power()), 26, 0.008F);
                        break;
                    default:
                        galaxy(p -> at, w, 2.2F, 14, 0.35F, 1.0F);
                        inked(at, 1.5F, 6, c);
                }
        }
    }

    static void presence(LivingEntity e, int f, boolean own) {
    }

    private static void live(LivingEntity e, GarouFX.Trace q) {
        int f = q.form;
        int t = e.tickCount;
        int[] c = pal(f);
        Vec3 m = mid(e, 1.0F);
        Vec3 was = q.was;
        q.was = m;
        if (!own(e) && !e.isInvisible() && near(m) && was != null) {
            double v = m.distanceTo(was);
            if (f != 90 && f != 93 && v > 0.17 && v < 3.0 && t % 4 == 0) {
                for (int i = 8; i <= 9; i++) {
                    float from = (float)t;
                    CineFX.add(9, (b, k) -> {
                        if (!own(e)) {
                            List<Vec3> px = smooth(q.between(i, Math.max(from, (float)e.tickCount + b.partial - 5.0F), from + 4.0F), 20);
                            float a = 1.0F - sat((double)((k - 3.0F) / 6.0F));
                            strip(b, CineFX.STREAK, px, 0.052F, 0.0F, 1.0F, c[f == 97 ? 2 : 1], a, null);
                            strip(b, CineFX.STREAK, px, 0.018F, 0.0F, 1.0F, c[3], a, null);
                        }
                    });
                }
            }

            switch (f) {
                case 90:
                    if (v < 0.03 && t % 58 == 0) {
                        Vec3 h = limb(e, 8, e.getEyePosition());
                        Vec3 wx = Vec3.directionFromRotation(0.0F, e.yHeadRot);

                        for (int i = 0; i < 2; i++) {
                            CineFX.puff(
                                h.add(0.0, -0.14, 0.0),
                                wx.scale(0.022 + 0.01 * (double)i).add(0.0, 0.004, 0.0),
                                0.07F,
                                0.012F,
                                20,
                                14543086,
                                0.22F
                            );
                        }
                    }
                    break;
                case 91:
                    if (t % 9 == 0) {
                        smoke(e.position().add(0.0, 0.15, 0.0), 0.25, 1.0, c[0], 0.3F, 20, 0.45F, 0.012);
                    }
                    break;
                case 92:
                    int w = rage.getOrDefault(e.getId(), 0);
                    if (w >= 20 && t % (w >= 60 ? 6 : 12) == 0) {
                        smoke(m.add(CineFX.ball().scale(0.35)), 0.2, 1.0, c[0], 0.3F + (float)w * 0.003F, 22, 0.35F + (float)w * 0.003F, 0.035);
                    }

                    if (w >= 40 && v > 0.12 && t % 4 == 0) {
                        for (int i = 0; i < 2; i++) {
                            stroke(e, 92, i, 5, 0.16F + (float)w * 0.002F, c);
                        }
                    }

                    if (w >= 60 && t % 40 < 20 && t % 10 == 0) {
                        Vec3 h = limb(e, 8, e.getEyePosition());
                        CineFX.puff(h.add(0.0, -0.2, 0.0), Vec3.directionFromRotation(0.0F, e.yHeadRot).scale(0.05), 0.12F, 0.014F, 18, 15261916, 0.4F);
                    }
                    break;
                case 93:
                    if (t % 34 == 0) {
                        Vec3 p = limb(e, t % 68 == 0 ? 0 : 1, null);
                        if (p != null) {
                            int l = t % 68 == 0 ? 0 : 1;
                            CineFX.add(24, (b, k) -> {
                                Vec3 h = limb(e, l, null);
                                if (h != null && !own(e)) {
                                    float a = Math.min(1.0F, k / 6.0F) * sat((double)((24.0F - k) / 8.0F));
                                    List<Vec3> s = new ArrayList<>();

                                    for (int ix = 0; ix <= 16; ix++) {
                                        double an = (double)ix * 0.55 + (double)k * 0.28;
                                        s.add(h.add(Math.cos(an) * 0.17, 0.42 - (double)ix * 0.034, Math.sin(an) * 0.17));
                                    }

                                    strip(b, WATER, s, 0.045F, 0.0F, 1.0F, c[1], a, null);
                                    strip(b, CineFX.STREAK, s, 0.016F, 0.0F, 1.0F, c[2], a, null);
                                }
                            });
                        }
                    }
                    break;
                case 94:
                    if (t % 13 == 0) {
                        Vec3 p = limb(e, CineFX.R.nextInt(4), null);
                        if (p != null) {
                            zap(p, p.lerp(m, 0.55).add(CineFX.ball().scale(0.2)), 0.075F, 5, c);
                        }
                    }
                case 95:
                default:
                    break;
                case 96:
                    if (!e.onGround() && t % 11 == 0) {
                        feathers(m, new Vec3(0.0, -0.02, 0.0), 0.7, 1.4, 28, c);
                    }

                    if (!e.onGround() && v > 0.3 && t % 5 == 0) {
                        for (int i = 6; i <= 7; i++) {
                            stroke(e, 96, i, 5, 0.45F, c);
                        }
                    }
                    break;
                case 97:
                    if (t % 15 == 0) {
                        star(m.add(CineFX.ball().scale(0.8)), new Vec3(r() * 0.01, 0.012, r() * 0.01), 0.1F + 0.08F * rnd(), 26, c);
                    }

                    if (t % 90 == 0 && v < 0.05) {
                        WangLens.ripple(m, 3.0F, 0.28F, 30);
                    }
            }

            if (f == 95 || f == 92) {
                for (int i = 0; i < 2; i++) {
                    Vec3 p = q.at(2 + i);
                    if (p != null) {
                        Vec3 g = CineFX.under(p.add(0.0, 0.4, 0.0));
                        boolean on = p.y - g.y < 0.17;
                        if (on && !q.down[i] && v > 0.06) {
                            if (f == 95) {
                                boolean run = v > 0.2;
                                WangFX.cracks(g, run ? 1.05F : 0.65F, 46, 95, run ? 0.3F : 0.1F);
                                WangFX.dust(g, run ? 0.9F : 0.5F, run ? 5 : 3);
                                if (run) {
                                    WangFX.rubble(g, 0.7F, 2);
                                    crown(g, 0.2F, 1.2F, 0.35F, 9, RIP, CineFX.dust(CineFX.ground(g), g), 0.6F, 0.5F);
                                }

                                WangLens.jolt(g, run ? 0.34F : 0.14F);
                            } else if (v > 0.2) {
                                WangFX.dust(g, 0.4F, 2);
                            }
                        }

                        q.down[i] = on;
                    }
                }
            }
        }
    }

    static String clip(Client.View v, String clip) {
        if (!Garou.is(v.form()) || MC.level == null) {
            return clip;
        } else if (clip.equals("parry")) {
            Long at = clashes.get(v.packet().entity());
            return at != null && MC.level.getGameTime() - at < 10L ? "clash" : clip;
        } else if (!clip.equals("signature")) {
            return clip;
        } else {
            int k = echoing(who(v.packet().entity()));
            if (k <= 0) {
                return clip;
            } else {
                return switch (Denji.Move.values()[Mth.clamp(k & 0xFF, 0, Denji.Move.values().length - 1)]) {
                    case WAVE, CERO, SAW_THROW, SIGNATURE -> "wave";
                    case CROSS -> "cross";
                    case BURST, CYCLONE -> "burst";
                    case GRIP, HOOK -> "grip";
                    default -> "slash5";
                    case SLASH4 -> "slash4";
                    case DASH, LUNGE -> "lunge";
                    case SMASH -> "smash";
                    case FLURRY -> "flurry";
                    case SLASH1 -> "slash1";
                    case SLASH2 -> "slash2";
                    case SLASH3 -> "slash3";
                };
            }
        }
    }

    static void tick() {
        if (MC.level == null) {
            reset();
        } else if (!MC.isPaused()) {
            long time = MC.level.getGameTime();
            TRACES.entrySet()
                .removeIf(
                    ex -> ((LivingEntity)ex.getKey()).isRemoved()
                            || ((LivingEntity)ex.getKey()).level() != MC.level
                            || ((LivingEntity)ex.getKey()).tickCount - ((GarouFX.Trace)ex.getValue()).seen > 200
                );

            for (Entry<LivingEntity, GarouFX.Trace> e : List.copyOf(TRACES.entrySet())) {
                if (e.getKey().tickCount - e.getValue().seen <= 2 && Garou.is(e.getValue().form)) {
                    live(e.getKey(), e.getValue());
                }
            }

            if (time % 40L == 0L) {
                clashes.values().removeIf(x -> time - x > 20L);
                walls.values().removeIf(x -> time - x > 20L);
                echoes.values().removeIf(x -> x[1] < time);
            }
        }
    }

    static void reset() {
        TRACES.clear();
        BOLTS.clear();
        RAYS.clear();
        echoes.clear();
        clashes.clear();
        walls.clear();
        rage.clear();
        copies.clear();
        open = null;
    }

    static {
        score(
            90,
            "slash1:4R,8L slash2:4L,8R slash3:6L,11R slash4:5r,9L slash5:9H counter:3L,6R,10l wave:9R cross:7R,13L burst:6R,9L,12R,15L,18H grip:6R,10R smash:13R lunge:6R flurry:4R,6L,8R,10L,12R,14L,17r,21L signature:5H,9H,13H,20R ultimate:8R,11L,14R,17L,20R,23L,26r,33R execution:8L,14R,20r,30R,34L,38R,42L,46r,52H,58H,72R"
        );
        score(
            91,
            "slash1:4R,8L slash2:4r,8R slash3:6l,11r slash4:5R,9r slash5:9H counter:6R,11L wave:9R cross:7R,13L grip:6R,9r,11l,13R smash:13R lunge:6R flurry:4R,6L,8R,10L,13R,15L,17r,21R signature:11R,15L ultimate:8R,12L,16R,20L,24r,32H execution:6R,10L,16R,22r,28L,34R,41R,56R,71R"
        );
        score(
            92,
            "slash1:4R,8L slash2:4H,8r slash3:6R,11L slash4:5R,9L slash5:9H counter:6R,11L wave:9R cross:7H,13H burst:6H,9H,12H,15H,18H grip:6R,11R smash:13R lunge:6H flurry:4R,6L,8R,10L,12R,14L,17H,21H signature:6R,9L,13R ultimate:8H,11H,14H,17H,20H,23H,31H execution:8H,12R,15L,18R,26H,29H,32H,35H,38H,41H,44H,52H,70H"
        );
        score(
            93,
            "slash1:4R,8L slash2:4r,8l slash3:6L,11R slash4:5l,9R slash5:9R counter:3L,6R,11R wave:9H cross:7R,13L burst:6H,9H,12H,15H,18H grip:6R,11R smash:13R lunge:6R flurry:4R,7L,10R,13L,16R,20R signature:11R ultimate:12H,16H,20H,32R execution:12H,16H,20H,28R,32L,36R,40L,44R,55H,61H,70R,77R"
        );
        score(
            94,
            "slash1:3R,6L,9R slash2:3r,6L,9r slash3:5R,8L,12r slash4:4R,8l slash5:8R counter:5L,8R,11r wave:9R cross:7R,13L burst:4R,6L,8R,10L,12R,14L,18H grip:6R,11R smash:13R lunge:6R flurry:3R,5L,7R,9L,11R,13L,15R,17r,21R signature:11R ultimate:8R,10L,12R,14L,16r,19L,21R,23L,25R,32R execution:10L,14R,17L,20R,23L,26r,29R,32L,35R,38l,41L,44R,62R,72H"
        );
        score(
            95,
            "slash1:6R slash2:6L slash3:8R slash4:7L slash5:11H counter:7L,12R wave:9R cross:7R,13L burst:6r,12l,18H grip:6H,11H smash:13H lunge:6R flurry:5R,9L,14R,20H signature:11H ultimate:13r,20l,29H execution:14r,24R,34H,40H,48H,56H,76R"
        );
        score(
            96,
            "slash1:4R,6L,8A,10B slash2:4R,8L slash3:7R,12r slash4:5D slash5:9D counter:5R,8A,11r dash:4W,8W wave:9W cross:7W,13W burst:6D,9D,12D,15D,18D grip:6D,11D smash:6W,13D lunge:6D flurry:4R,6L,8A,10B,12R,14L,17A,21D signature:5W,11W ultimate:8W,15R,17L,20A,23B,33D execution:8R,11L,14A,17B,22D,27W,33W,39W,45W,51W,60R,63L,66A,69B,73D,80W,88D"
        );
        score(
            97,
            "slash1:4R,8L slash2:4R,8r slash3:7L,12r slash4:5R,9L slash5:9R counter:3L,7R wave:9R cross:7R,13L burst:6R,15L grip:6R,11R smash:13R lunge:6R flurry:4R,7L,10R,13L,16R,21R signature:6L,11R,15R execution:10R,18R,24L,30R,36L,46R,66H"
        );
    }

    private interface Bend {
        Vec3 at(Vec3 var1, Vec3 var2, Vec3 var3, float var4);
    }

    private static final class Ray {
        Vec3 from;
        Vec3 dir;
        Vec3 was;
        int left;
        int age;

        private Ray() {
        }
    }

    private static final class Trace {
        final Vec3[][] p = new Vec3[10][96];
        final float[][] t = new float[10][96];
        final int[] n = new int[10];
        final boolean[] down = new boolean[2];
        int form;
        int seen;
        Vec3 was;

        private Trace() {
        }

        void put(int k, Vec3 at, float now) {
            int last = (this.n[k] + 96 - 1) % 96;
            if (this.n[k] > 0 && now - this.t[k][last] < 0.02F && now >= this.t[k][last]) {
                this.p[k][last] = at;
            } else {
                if (this.n[k] > 0 && (now < this.t[k][last] || now - this.t[k][last] > 8.0F)) {
                    this.n[k] = 0;
                }

                this.p[k][this.n[k] % 96] = at;
                this.t[k][this.n[k] % 96] = now;
                if (++this.n[k] >= 96000) {
                    this.n[k] = 96;
                }
            }
        }

        Vec3 at(int k) {
            return this.n[k] == 0 ? null : this.p[k][(this.n[k] + 96 - 1) % 96];
        }

        List<Vec3> between(int k, float from, float to) {
            List<Vec3> l = new ArrayList<>();

            for (int i = Math.max(0, this.n[k] - 96); i < this.n[k]; i++) {
                if (this.t[k][i % 96] >= from && this.t[k][i % 96] <= to) {
                    l.add(this.p[k][i % 96]);
                }
            }

            return l;
        }
    }
}
