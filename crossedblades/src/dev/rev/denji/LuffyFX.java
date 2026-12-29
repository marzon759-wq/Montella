package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;

final class LuffyFX {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
    private static final int KEEP = 28;
    private static final String[] LIMB = new String[]{
        "rightArm",
        "rightForearm",
        "rightHand",
        "rightUpperSkin",
        "rightLowerSkin",
        "leftArm",
        "leftForearm",
        "leftHand",
        "leftUpperSkin",
        "leftLowerSkin",
        "rightLeg",
        "rightShin",
        "rightFoot",
        "rightThighSkin",
        "rightShinSkin",
        "leftLeg",
        "leftShin",
        "leftFoot",
        "leftThighSkin",
        "leftShinSkin"
    };
    private static final Map<String, Integer> INDEX = new HashMap<>();
    private static final Map<LivingEntity, LuffyFX.Track> TRACKS;
    static final Matrix4f VIEW;
    private static boolean viewed;
    private static LuffyFX.Track open;
    private static LivingEntity who;
    private static float partial;
    private static Rig rig;
    private static boolean measured;
    private static final float[] pull;
    private static final Matrix4f[] swing;
    private static final boolean[] swung;
    private static final int SKIN = 14921346;
    private static final int IRON = 1512220;
    private static final LuffyFX.Tone[] TONES;
    private static final Map<LivingEntity, Integer> LIVE;
    private static final double[] SPAN;

    private LuffyFX() {
    }

    static void view(Matrix4f m) {
        VIEW.set(m).invert();
        viewed = true;
    }

    static void clear() {
        TRACKS.clear();
    }

    static LuffyFX.Track track(LivingEntity e) {
        return TRACKS.computeIfAbsent(e, k -> new LuffyFX.Track());
    }

    static void begin(LivingEntity e, Rig r, int form, String move, float age, float p) {
        open = null;
        if (viewed && MC.level != null && !CineFX.capturing() && e != null) {
            LuffyFX.Track t = track(e);
            if (t.n > 0 && (Math.abs((float)e.tickCount + p - t.now) > 6.0F || t.form != form)) {
                t.n = 0;
            }

            if (!move.equals(t.move)) {
                t.move = move;
                if (move.isEmpty() || move.startsWith("c_")) {
                    t.aim = null;
                }
            }

            t.form = form;
            Kata.clock = age;
            open = t;
            who = e;
            rig = r;
            partial = p;
            measured = false;

            for (int i = 0; i < 4; i++) {
                pull[i] = 1.0F;
                swung[i] = false;
            }
        }
    }

    static void end() {
        open = null;
    }

    static boolean viewed() {
        return viewed;
    }

    static Vec3 world(Matrix4f pose, float x, float y, float z) {
        Vector3f q = VIEW.transformPosition(pose.transformPosition(x, y, z, new Vector3f()));
        return MC.gameRenderer.getMainCamera().getPosition().add((double)q.x, (double)q.y, (double)q.z);
    }

    private static GeoBone bone(String n) {
        return (GeoBone)rig.renderer.getGeoModel().getBakedModel(rig.mesh).getBone(n).orElse(null);
    }

    private static Vector3f pivot(PoseStack s, GeoBone b, float down) {
        return s.last().pose().transformPosition(new Vector3f(b.getPivotX() / 16.0F, (b.getPivotY() - down) / 16.0F, b.getPivotZ() / 16.0F));
    }

    private static void chain(PoseStack s, String... names) {
        for (String n : names) {
            GeoBone b = bone(n);
            if (b != null) {
                RenderUtils.prepMatrixForBone(s, b);
            }
        }
    }

    private static float out(int limb) {
        GeoBone a = bone(LIMB[limb * 5 + 1]);
        GeoBone b = bone(LIMB[limb * 5 + 2]);
        return a != null && b != null ? Math.max(0.0F, -a.getPosY()) + Math.max(0.0F, -b.getPosY()) : 0.0F;
    }

    private static void measure(PoseStack at) {
        measured = true;
        LuffyFX.Track t = open;
        if (t.aim != null) {
            Matrix4f here = new Matrix4f(at.last().pose());
            Vec3 cam = MC.gameRenderer.getMainCamera().getPosition();
            LivingEntity prey = t.prey >= 0 && MC.level.getEntity(t.prey) instanceof LivingEntity l && l.isAlive() ? l : null;
            Vec3 goal = prey == null ? t.aim : prey.getPosition(partial).add(0.0, (double)prey.getBbHeight() * 0.62, 0.0);
            Vector3f g = new Matrix4f(here)
                .invert()
                .transformPosition(
                    new Matrix4f(VIEW)
                        .invert()
                        .transformPosition(
                            new Vector3f((float)(goal.x - cam.x), (float)(goal.y - cam.y), (float)(goal.z - cam.z))
                        )
                );

            for (int i = 0; i < 4; i++) {
                float peak = Reach.of(t.form, t.move, i);
                if (!(peak < 7.0F)) {
                    float now = out(i);
                    float k = Mth.clamp(now / peak, 0.0F, 1.0F);
                    if (t.move.equals("execution")) {
                        k *= Kata.grip(t.form, Kata.clock, i);
                    }

                    if (!(k < 0.12F)) {
                        k = k * k * (3.0F - 2.0F * k);
                        String side = i % 2 == 0 ? "right" : "left";
                        PoseStack s = new PoseStack();
                        chain(s, "root", "hips");
                        if (i < 2) {
                            chain(s, "body");
                        }

                        chain(s, LIMB[i * 5]);
                        Vector3f from = pivot(s, bone(LIMB[i * 5]), 0.0F);
                        chain(s, LIMB[i * 5 + 1], LIMB[i * 5 + 2]);
                        Vector3f tip = pivot(s, bone(LIMB[i * 5 + 2]), 1.0F);
                        Vector3f have = tip.sub(from, new Vector3f());
                        Vector3f want = g.sub(from, new Vector3f());
                        float len = have.length();
                        float rest = Math.max(0.2F, len - now / 16.0F);
                        float need = Math.max(0.3F, want.length() - (prey == null ? 0.0F : 0.28F));
                        if (!(len < 0.2F) && !(want.length() < 0.3F)) {
                            float f = Mth.clamp((need - rest) / Math.max(0.05F, peak / 16.0F), 0.22F, 5.0F);
                            pull[i] = Mth.lerp(k, 1.0F, f);
                            have.normalize();
                            want.normalize();
                            if (!(have.dot(want) < (t.move.equals("grip") ? 0.55F : -0.1F))) {
                                Quaternionf q = new Quaternionf().rotationTo(have, want);
                                q = new Quaternionf().slerp(q, k);
                                swing[i].set(here).translate(from).rotate(q).translate(from.negate(new Vector3f())).mul(new Matrix4f(here).invert());
                                swung[i] = true;
                            }
                        }
                    }
                }
            }
        }
    }

    static LuffyView.Backup before(PoseStack pose, GeoBone b) {
        if (open == null) {
            return null;
        } else {
            if (!measured) {
                measure(pose);
            }

            Integer at = INDEX.get(b.getName());
            if (at == null) {
                return null;
            } else {
                int limb = at / 5;
                int part = at % 5;
                float f = pull[limb];
                LuffyView.Backup back = null;
                if (f != 1.0F || swung[limb]) {
                    back = new LuffyView.Backup(b);
                    if (part == 0 && swung[limb]) {
                        pose.last().pose().mulLocal(swing[limb]);
                        pose.last().normal().mulLocal(swing[limb].normal(new Matrix3f()));
                    } else if (part == 1 || part == 2) {
                        if (b.getPosY() < 0.0F) {
                            b.updatePosition(b.getPosX(), b.getPosY() * f, b.getPosZ());
                        }
                    } else if (part >= 3) {
                        GeoBone next = bone(LIMB[limb * 5 + part - 2]);
                        float base = limb < 2 ? 5.0F : 6.7F;
                        float d = next == null ? 0.0F : Math.max(0.0F, -next.getPosY());
                        if (d > 0.0F) {
                            b.updateScale(b.getScaleX(), b.getScaleY() * (base + d * f) / (base + d), b.getScaleZ());
                        }
                    }
                }

                return back;
            }
        }
    }

    static void note(PoseStack pose, GeoBone b) {
        if (open != null) {
            Integer at = INDEX.get(b.getName());
            if (at != null && at % 5 <= 2) {
                int limb = at / 5;
                int part = at % 5;
                PoseStack s = new PoseStack();
                s.last().pose().set(pose.last().pose());
                RenderUtils.prepMatrixForBone(s, b);
                Vec3 p = world(s.last().pose(), b.getPivotX() / 16.0F, (b.getPivotY() - (float)(part == 2 ? 1 : 0)) / 16.0F, b.getPivotZ() / 16.0F);
                if (part == 0) {
                    open.root[limb] = p;
                } else if (part == 1) {
                    open.knee[limb] = p;
                } else {
                    float time = (float)who.tickCount + partial;
                    if (open.n == 0 || time - open.now > 0.02F) {
                        open.n++;
                        open.now = time;
                        open.when[(open.n - 1) % 28] = time;

                        for (int i = 0; i < 4; i++) {
                            open.tip[i][(open.n - 1) % 28] = open.n > 1 ? open.tip[i][(open.n - 2) % 28] : p;
                        }
                    }

                    open.tip[limb][(open.n - 1) % 28] = p;
                    open.thick[limb] = 0.075F * LuffyView.size(open.form) * Math.abs(b.getScaleX());
                    open.far[limb] = open.root[limb] == null ? 0.0F : (float)open.root[limb].distanceTo(p);
                    open.shown = MC.level.getGameTime();
                    if (open.n > 2 && !LIVE.containsKey(who)) {
                        ride(who, open);
                    }
                }
            }
        }
    }

    static LuffyFX.Tone tone(int form) {
        return TONES[Mth.clamp(form - 50, 0, 9)];
    }

    private static void ride(final LivingEntity e, final LuffyFX.Track t) {
        LIVE.put(e, 1);
        final int life = 200;
        CineFX.add(life, (b, age) -> {
            if (!e.isRemoved() && t.fresh()) {
                wind(b, t, (float)e.tickCount + b.partial);
            }
        }, new Runnable() {
            int n;

            @Override
            public void run() {
                if (++this.n >= life - 1) {
                    LuffyFX.LIVE.remove(e);
                }

                if (!e.isRemoved() && t.fresh()) {
                    LuffyFX.shed(e, t);
                }
            }
        });
    }

    private static Vec3 past(LuffyFX.Track t, int limb, float when) {
        Vec3 last = null;
        float lt = 0.0F;

        for (int i = t.n - 1; i >= Math.max(0, t.n - 28 + 1); i--) {
            Vec3 p = t.tip[limb][i % 28];
            float w = t.when[i % 28];
            if (p == null) {
                return last;
            }

            if (w <= when) {
                return last == null ? p : p.lerp(last, (double)Mth.clamp((when - w) / Math.max(0.001F, lt - w), 0.0F, 1.0F));
            }

            last = p;
            lt = w;
        }

        return last;
    }

    private static void wind(CineFX.Brush b, LuffyFX.Track t, float now) {
        LuffyFX.Tone c = tone(t.form);

        for (int i = 0; i < 4; i++) {
            Vec3 tip = t.at(i);
            if (tip != null && t.root[i] != null) {
                float w = t.thick[i];
                double fast = tip.distanceTo(past(t, i, now - 1.2F));
                if (fast > 0.55 && !t.move.isEmpty()) {
                    float a = Mth.clamp((float)(fast - 0.55) / 1.1F, 0.0F, 1.0F);
                    Vec3 l = tip;

                    for (int k = 1; k <= 9; k++) {
                        Vec3 q = past(t, i, now - (float)k * 0.34F);
                        float u = 1.0F - (float)k / 9.0F;
                        float v = 1.0F - (float)(k - 1) / 9.0F;
                        if (l.distanceToSqr(q) > 1.0E-5) {
                            b.ribbon(CineFX.STREAK, l, q, w * 2.1F * v, w * 2.1F * u, c.glow, a * v * v * 0.34F, a * u * u * 0.34F);
                            b.ribbon(CineFX.STREAK, l, q, w * 0.8F * v, w * 0.8F * u, c.haki ? c.glow : c.air, a * v * v * 0.5F, a * u * u * 0.5F);
                            if (c.haki) {
                                b.ribbon(CineFX.SMOKE, l, q, w * 1.5F * v, w * 1.5F * u, 525322, a * v, a * u);
                            }
                        }

                        l = q;
                    }
                }

                float far = t.far[i] / LuffyView.size(t.form);
                if (far > 1.7F && !t.move.isEmpty()) {
                    arm(b, t, i, now, c, Mth.clamp((far - 1.7F) / 1.2F, 0.0F, 1.0F), fast);
                }
            }
        }
    }

    private static void arm(CineFX.Brush b, LuffyFX.Track t, int limb, float now, LuffyFX.Tone c, float a, double fast) {
        Vec3 r = t.root[limb];
        Vec3 k = t.knee[limb] == null ? r.lerp(t.at(limb), 0.5) : t.knee[limb];
        Vec3 z = t.at(limb);
        Vec3 d = z.subtract(r);
        if (!(d.lengthSqr() < 0.1)) {
            Vec3 n = d.normalize();
            Vec3 x = Math.abs(n.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : n.cross(UP).normalize();
            Vec3 y = x.cross(n);
            float w = t.thick[limb];
            double len = d.length();
            int steps = Mth.clamp((int)(len * 5.0), 12, 60);

            for (int s = 0; s < 2; s++) {
                Vec3 l = null;

                for (int i = 0; i <= steps; i++) {
                    double u = (double)i / (double)steps;
                    double an = u * len * 2.1 - (double)now * 1.5 + (double)s * Math.PI;
                    double rr = (double)w * (1.5 + 1.5 * (1.0 - u)) * Math.sin(Math.PI * Math.min(1.0, u * 1.05));
                    Vec3 mid = u < 0.5 ? r.lerp(k, u * 2.0) : k.lerp(z, u * 2.0 - 1.0);
                    Vec3 q = mid.add(x.scale(Math.cos(an) * rr)).add(y.scale(Math.sin(an) * rr));
                    if (l != null) {
                        b.ribbon(CineFX.STREAK, l, q, w * 0.34F, w * 0.34F, s == 0 ? c.air : c.glow, a * 0.8F * (float)u, a * 0.8F * (float)u);
                    }

                    l = q;
                }
            }

            for (int i = 0; i < 1; i++) {
                double u = ((double)now * 0.16 + (double)i / 3.0) % 1.0;
                Vec3 q = u < 0.5 ? r.lerp(k, u * 2.0) : k.lerp(z, u * 2.0 - 1.0);
                b.disc(CineFX.RING, q, n, w * (1.7F + 1.1F * (float)u), 0.0F, c.air, a * (float)Math.sin(Math.PI * u) * 0.45F);
            }

            if (fast > 0.8) {
                b.disc(CineFX.RING, z.add(n.scale((double)w * 1.6)), n, w * 2.0F, 0.0F, 16777215, a * 0.4F);
            }
        }
    }

    private static void shed(LivingEntity e, LuffyFX.Track t) {
        LuffyFX.Tone c = tone(t.form);

        for (int i = 0; i < 4; i++) {
            Vec3 z = t.at(i);
            Vec3 r = t.root[i];
            if (z != null && r != null && !t.move.isEmpty()) {
                float far = t.far[i] / LuffyView.size(t.form);
                double fast = z.distanceTo(past(t, i, t.now - 1.0F));
                if (fast > 1.2) {
                    Vec3 back = past(t, i, t.now - 1.0F).subtract(z).normalize();

                    for (int k = 0; k < CineFX.amount(2.0); k++) {
                        CineFX.spark(
                            z.add(CineFX.ball().scale((double)(t.thick[i] * 2.0F))),
                            back.scale(0.18),
                            0.03F,
                            5.0F,
                            5,
                            k == 0 ? 16777215 : c.glow,
                            0.0F
                        );
                    }
                }

                if (!(far < 1.8F)) {
                    Vec3 q = r.lerp(z, CineFX.R.nextDouble());
                    if (c.steam && CineFX.amount(1.0) > 0) {
                        steam(q, 1, t.thick[i] * 2.6F, c);
                    }

                    if (c.cloud && CineFX.amount(1.0) > 0) {
                        CineFX.puff(q, new Vec3(CineFX.r() * 0.02, 0.01, CineFX.r() * 0.02), t.thick[i] * 1.8F, 0.012F, 11, 16777215, 0.55F);
                    }
                }
            }
        }
    }

    private static float near(Vec3 at) {
        return !MC.options.getCameraType().isFirstPerson() ? 1.0F : Mth.clamp((float)MC.gameRenderer.getMainCamera().getPosition().distanceTo(at) / 7.0F, 0.5F, 1.0F);
    }

    static void gust(Vec3 at, Vec3 way, float r, int life, int c0, int c1) {
        Vec3 n = way.lengthSqr() < 0.001 ? UP : way.normalize();
        float size = r * (Math.abs(n.y) > 0.8 ? 0.8F : 0.55F * near(at));
        float turn = CineFX.R.nextFloat() * 6.0F;
        CineFX.add(life, (b, t) -> {
            float k = IchigoFX.ease(t / (float)life);
            float a = 1.0F - t / (float)life;
            b.disc(CineFX.RING, at, n, size * (0.35F + 0.65F * k), turn, c0, a * a * 0.5F);
            b.disc(CineFX.RING, at.subtract(n.scale(0.12)), n, size * (0.25F + 0.55F * k), turn + 1.0F, c1, a * 0.55F);
        });
    }

    static void steam(Vec3 at, int n, float size, LuffyFX.Tone c) {
        for (int i = 0; i < CineFX.amount((double)n); i++) {
            CineFX.puff(
                at.add(CineFX.ball().scale((double)size)),
                new Vec3(CineFX.r() * 0.025, 0.05 + 0.06 * CineFX.R.nextDouble(), CineFX.r() * 0.025),
                size * (0.8F + 0.5F * CineFX.R.nextFloat()),
                0.028F,
                13 + CineFX.R.nextInt(9),
                IchigoFX.mix(16777215, c.air, 0.7F),
                0.42F
            );
        }
    }

    static void clouds(Vec3 at, int n, float size, double push) {
        for (int i = 0; i < CineFX.amount((double)n); i++) {
            double a = ((double)i + CineFX.R.nextDouble()) * Math.PI * 2.0 / (double)Math.max(1, n);
            CineFX.puff(
                at.add(Math.cos(a) * (double)size, CineFX.r() * 0.2, Math.sin(a) * (double)size),
                new Vec3(Math.cos(a) * push, 0.02 + 0.04 * CineFX.R.nextDouble(), Math.sin(a) * push),
                size * 0.55F,
                0.03F,
                17 + CineFX.R.nextInt(8),
                i % 4 == 0 ? 16773576 : 16777215,
                0.8F
            );
        }
    }

    static void dust(Vec3 at, int n, float size, double push) {
        int c = CineFX.dust(CineFX.ground(at), at);

        for (int i = 0; i < CineFX.amount((double)n); i++) {
            double a = CineFX.R.nextDouble() * 6.28;
            CineFX.puff(
                at.add(Math.cos(a) * (double)size * 0.4, 0.12, Math.sin(a) * (double)size * 0.4),
                new Vec3(Math.cos(a) * push, 0.03 + 0.04 * CineFX.R.nextDouble(), Math.sin(a) * push),
                0.32F * size,
                0.045F,
                14 + CineFX.R.nextInt(10),
                c,
                0.5F
            );
        }
    }

    static void crackle(Vec3 at, float size, int n, int life, LuffyFX.Tone c) {
        float seed = CineFX.R.nextFloat() * 90.0F;
        CineFX.add(
            life,
            (b, t) -> {
                float a = Mth.clamp(((float)life - t) / ((float)life * 0.6F), 0.0F, 1.0F);

                for (int i = 0; i < n; i++) {
                    int s = (int)(seed + (float)(i * 31) + (float)((int)(t / 1.6F) * 17));
                    Vec3 d = new Vec3((double)IchigoFX.hash(s) - 0.5, (double)IchigoFX.hash(s + 1) - 0.42, (double)IchigoFX.hash(s + 2) - 0.5).normalize();
                    Vec3 l = at.add(d.scale((double)size * 0.15));

                    for (int k = 1; k <= 5; k++) {
                        Vec3 q = at.add(d.scale((double)size * (0.15 + 0.85 * (double)k / 5.0)))
                            .add(
                                ((double)IchigoFX.hash(s + k * 5) - 0.5) * (double)size * 0.42,
                                ((double)IchigoFX.hash(s + k * 5 + 1) - 0.5) * (double)size * 0.42,
                                ((double)IchigoFX.hash(s + k * 5 + 2) - 0.5) * (double)size * 0.42
                            );
                        float w = 0.05F * size * (1.1F - (float)k / 5.0F) + 0.012F;
                        b.ribbon(CineFX.STREAK, l, q, w * 1.7F, w * 1.3F, c.glow, a * 0.85F, a * 0.7F);
                        strip(b, l, q, w * 0.75F, w * 0.5F, 656392, a);
                        l = q;
                    }
                }
            }
        );
    }

    private static void strip(CineFX.Brush b, Vec3 p, Vec3 q, float w0, float w1, int c, float a) {
        Vec3 s = q.subtract(p).cross(p.add(q).scale(0.5).subtract(b.eye));
        if (!(s.lengthSqr() < 1.0E-9)) {
            s = s.normalize();
            b.solid(
                p.subtract(s.scale((double)w0)),
                p.add(s.scale((double)w0)),
                q.add(s.scale((double)w1)),
                q.subtract(s.scale((double)w1)),
                c,
                a
            );
        }
    }

    private static void flames(Vec3 at, Vec3 way, int n, float size, double push) {
        for (int i = 0; i < CineFX.amount((double)n); i++) {
            CineFX.flame(
                at.add(CineFX.ball().scale((double)size * 0.5)),
                way.scale(push * CineFX.R.nextDouble()).add(CineFX.ball().scale(push * 0.45)).add(0.0, 0.04, 0.0),
                size * (0.45F + 0.4F * CineFX.R.nextFloat()),
                0.02F,
                9 + CineFX.R.nextInt(9),
                i % 3 == 0 ? 16751224 : 16727576,
                8259590,
                0.9F
            );
        }
    }

    private static void box(CineFX.Brush b, Vec3 p, Vec3 q, float w0, float w1, int color, float a) {
        Vec3 d = q.subtract(p);
        if (!(d.lengthSqr() < 1.0E-6) && !(a < 0.01F)) {
            Vec3 n = d.normalize();
            Vec3 x = (Math.abs(n.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : n.cross(UP)).normalize();
            Vec3 y = x.cross(n);
            Vec3[] g = new Vec3[]{x.add(y), x.subtract(y), x.scale(-1.0).subtract(y), y.subtract(x)};
            Vec3[] face = new Vec3[]{x, y.scale(-1.0), x.scale(-1.0), y};

            for (int i = 0; i < 4; i++) {
                Vec3 u = g[i];
                Vec3 v = g[(i + 1) % 4];
                Vec3 f = face[i];
                if (!(f.dot(b.eye.subtract(p.add(f.scale((double)w0)))) <= 0.0)) {
                    b.solid(
                        p.add(u.scale((double)w0)),
                        p.add(v.scale((double)w0)),
                        q.add(v.scale((double)w1)),
                        q.add(u.scale((double)w1)),
                        CineFX.dim(color, (float)(0.78 + 0.22 * f.y - 0.08 * Math.abs(f.x))),
                        a
                    );
                }
            }

            for (int e = 0; e < 2; e++) {
                Vec3 c = e == 0 ? p : q;
                Vec3 f = e == 0 ? n.scale(-1.0) : n;
                float w = e == 0 ? w0 : w1;
                if (f.dot(b.eye.subtract(c)) > 0.0) {
                    b.solid(
                        c.add(g[0].scale((double)w)),
                        c.add(g[1].scale((double)w)),
                        c.add(g[2].scale((double)w)),
                        c.add(g[3].scale((double)w)),
                        CineFX.dim(color, 0.86F),
                        a
                    );
                }
            }
        }
    }

    private static void throwArm(Function<Float, Vec3> from, Vec3[] path, float w, float fist, float out, float hold, float back, LuffyFX.Tone c, float alpha) {
        float life = out + hold + back;
        CineFX.add(
            (int)Math.ceil((double)life),
            (b, t) -> {
                if (!(t > life)) {
                    float k = t < out
                        ? 1.0F - (float)Math.pow((double)(1.0F - t / out), 2.4)
                        : (t < out + hold ? 1.0F : 1.0F - (float)Math.pow((double)((t - out - hold) / back), 1.6));
                    float a = alpha * Mth.clamp((life - t) / 1.4F, 0.0F, 1.0F);
                    Vec3 r = from.apply(b.partial);
                    if (r != null) {
                        double total = 0.0;
                        Vec3 l = r;

                        for (Vec3 p : path) {
                            total += p.distanceTo(l);
                            l = p;
                        }

                        double left = total * (double)k;
                        l = r;
                        Vec3 dir = path[0].subtract(r).normalize();

                        for (Vec3 p : path) {
                            double s = p.distanceTo(l);
                            if (!(s < 1.0E-4)) {
                                dir = p.subtract(l).scale(1.0 / s);
                                Vec3 e = left >= s ? p : l.add(dir.scale(left));
                                box(b, l, e, w, w, c.arm, a);
                                if (l != r && path.length < 5) {
                                    box(b, l.subtract(dir.scale((double)w)), l.add(dir.scale((double)w)), w * 1.12F, w * 1.12F, c.arm, a);
                                }

                                left -= s;
                                l = e;
                                if (left <= 0.0) {
                                    break;
                                }
                            }
                        }

                        box(b, l.subtract(dir.scale((double)fist * 0.6)), l.add(dir.scale((double)fist)), fist, fist * 0.94F, c.fist, a);
                        b.board(CineFX.GLOW, l, fist * 3.4F, 0.0F, c.glow, a * 0.55F);
                        if (t < out + 1.0F) {
                            for (int i = 0; i < 2; i++) {
                                b.disc(
                                    CineFX.RING,
                                    l.subtract(dir.scale((double)((float)i * fist) * 2.2)),
                                    dir,
                                    fist * (2.2F + (float)i),
                                    0.0F,
                                    i == 0 ? 16777215 : c.glow,
                                    a * 0.8F
                                );
                            }
                        }

                        b.ribbon(CineFX.STREAK, l, l.subtract(dir.scale(Math.min(2.4, total * (double)k))), fist * 1.7F, 0.0F, c.air, a * 0.7F, 0.0F);
                    }
                }
            }
        );
    }

    static void hit(Vec3 at, Vec3 way, float power, int form) {
        LuffyFX.Tone c = tone(form);
        Vec3 n = way.lengthSqr() < 0.01 ? UP : way.normalize();
        Vec3 x = (Math.abs(n.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : n.cross(UP)).normalize();
        Vec3 y = x.cross(n);
        float s = (0.55F + 0.36F * power) * near(at);
        float turn = CineFX.R.nextFloat() * 6.28F;
        int life = 6 + (int)(power * 1.6F);
        CineFX.add(
            life,
            (b, t) -> {
                float a = Mth.clamp(1.0F - t / (float)life, 0.0F, 1.0F);
                float k = IchigoFX.ease(t / ((float)life * 0.5F));
                b.disc(CineFX.RING, at.add(n.scale(-0.1)), n, s * (0.4F + 1.05F * k), turn, 16777215, a * a * 0.75F);
                b.disc(CineFX.RING, at.add(n.scale(0.35 * (double)s * (double)k)), n, s * (0.3F + 0.75F * k), turn + 1.0F, c.glow, a * 0.8F);
                int m = power >= 2.0F ? 18 : 11;

                for (int ix = 0; ix < m; ix++) {
                    double an = (double)turn + (double)ix * Math.PI * 2.0 / (double)m + 0.22 * (double)IchigoFX.hash(ix);
                    Vec3 d = x.scale(Math.cos(an)).add(y.scale(Math.sin(an))).add(n.scale(0.25 + 0.5 * (double)IchigoFX.hash(ix + 40)));
                    double r0 = (double)s * (0.35 + 1.9 * (double)k * (0.7 + 0.3 * (double)IchigoFX.hash(ix + 9)));
                    double r1 = r0 + (double)s * (0.55 + 0.7 * (double)IchigoFX.hash(ix + 20)) * (double)a;
                    b.ribbon(
                        CineFX.STREAK,
                        at.add(d.scale(r0)),
                        at.add(d.scale(r1)),
                        0.075F * s * a + 0.01F,
                        0.0F,
                        ix % 3 == 0 ? c.glow : c.air,
                        a,
                        0.0F
                    );
                }
            }
        );
        if (c.steam && power >= 1.0F) {
            steam(at, (int)(3.0F + 3.0F * power), 0.22F * s + 0.1F, c);
        }

        if (c.haki && power >= 1.5F) {
            crackle(at, 0.8F * s + 0.4F, 3 + (int)power, 6 + (int)power, c);
        }

        if (c.cloud && power >= 1.0F) {
            clouds(at, (int)(5.0F + 4.0F * power), 0.32F * s, 0.07 + 0.02 * (double)power);
        }

        if (power >= 2.0F) {
            for (int i = 0; i < 3; i++) {
                int j = i;
                CineFX.add(
                    9 + 3 * i,
                    (b, t) -> {
                        float l = (float)(9 + 3 * j);
                        float k = IchigoFX.ease(t / l);
                        b.disc(
                            CineFX.RING,
                            at.add(n.scale((double)s * (0.5 + 1.5 * (double)j) * (0.35 + (double)k))),
                            n,
                            s * (0.4F + 0.55F * k) * (1.0F + 0.3F * (float)j),
                            (float)j,
                            j == 1 ? c.glow : 16777215,
                            0.5F * (1.0F - t / l)
                        );
                    }
                );
            }

            for (int i = 0; i < CineFX.amount((double)(5.0F * power)); i++) {
                CineFX.spark(
                    at.add(CineFX.ball().scale(0.4 * (double)s)),
                    n.scale(0.5 + 0.5 * CineFX.R.nextDouble()).add(CineFX.ball().scale(0.12)),
                    0.045F,
                    3.4F,
                    7 + CineFX.R.nextInt(5),
                    i % 2 == 0 ? 16777215 : c.glow,
                    0.0F
                );
            }

            if (CineFX.ground(at) != null && MC.level.getBlockState(BlockPos.containing(at.add(0.0, -2.2, 0.0))).isSolid()) {
                dust(new Vec3(at.x, Math.floor(at.y - 0.9) + 0.05, at.z), (int)(4.0F * power), 1.0F + 0.2F * power, 0.12);
            }
        }
    }

    private static void stars(Vec3 at, Vec3 n, int count, float s) {
        float seed = CineFX.R.nextFloat() * 40.0F;
        CineFX.add(
            16,
            (b, t) -> {
                float a = Mth.clamp((16.0F - t) / 6.0F, 0.0F, 1.0F);

                for (int i = 0; i < count; i++) {
                    double an = (double)seed + (double)i * 2.4;
                    Vec3 d = new Vec3(Math.cos(an), 0.35 + 0.8 * (double)IchigoFX.hash(i + (int)seed), Math.sin(an));
                    Vec3 q = at.add(d.scale((double)s * (0.5 + 1.7 * (1.0 - Math.exp((double)(-t) * 0.22)))))
                        .add(n.scale(0.3 * (double)s))
                        .add(0.0, -0.006 * (double)t * (double)t, 0.0);
                    Vec3 x = new Vec3(b.right);
                    Vec3 y = new Vec3(b.up);
                    double r = 0.13 * (double)s + 0.05;
                    double sp = (double)t * 0.22 + (double)i;

                    for (int k = 0; k < 5; k++) {
                        double u = sp + (double)k * Math.PI * 0.4;
                        double v = u + (Math.PI / 5);
                        double w = u - (Math.PI / 5);
                        b.solid(
                            q,
                            q.add(x.scale(Math.cos(v) * r * 0.45)).add(y.scale(Math.sin(v) * r * 0.45)),
                            q.add(x.scale(Math.cos(u) * r)).add(y.scale(Math.sin(u) * r)),
                            q.add(x.scale(Math.cos(w) * r * 0.45)).add(y.scale(Math.sin(w) * r * 0.45)),
                            k % 2 == 0 ? 16777215 : 16762086,
                            a
                        );
                    }
                }
            }
        );
    }

    static void ripple(Vec3 at, float r, int life, LuffyFX.Tone c) {
        CineFX.add(life, (b, t) -> {
            float a = Mth.clamp(((float)life - t) / ((float)life * 0.6F), 0.0F, 1.0F);

            for (int j = 0; j < 3; j++) {
                float k = (t - (float)(j * 3)) / (float)(life - 3);
                if (!(k <= 0.0F) && !(k > 1.0F)) {
                    double rr = (double)(r * IchigoFX.ease(k));
                    double tall = 0.5 * (double)(1.0F - k) * (1.0 - (double)j * 0.25);
                    Vec3 l = null;
                    Vec3 m = null;

                    for (int i = 0; i <= 40; i++) {
                        double an = (double)i * Math.PI / 20.0;
                        Vec3 d = new Vec3(Math.cos(an), 0.0, Math.sin(an));
                        Vec3 g = at.add(d.scale(rr)).add(0.0, 0.06, 0.0);
                        Vec3 h = at.add(d.scale(rr * 1.05)).add(0.0, 0.08 + tall, 0.0);
                        if (l != null) {
                            b.solid(l, g, h, m, c.air, a * (1.0F - k) * 0.42F);
                            b.ribbon(CineFX.STREAK, m, h, 0.1F, 0.1F, c.glow, a * (1.0F - k), a * (1.0F - k));
                        }

                        l = g;
                        m = h;
                    }
                }
            }
        });
    }

    private static void swell(LivingEntity e, int limb, int life, float size, LuffyFX.Tone c) {
        LuffyFX.Track t = track(e);
        CineFX.add(
            life,
            (b, u) -> {
                Vec3 z = t.fresh() ? t.at(limb) : null;
                if (z != null) {
                    float k = u / (float)life;
                    float a = Math.min(1.0F, u / 2.0F) * Mth.clamp(((float)life - u) / 2.0F, 0.0F, 1.0F);
                    float w = Math.max(size * 0.4F, t.thick[limb] * 3.0F);

                    for (int i = 0; i < 12; i++) {
                        float q = (u * 0.13F + IchigoFX.hash(i)) % 1.0F;
                        Vec3 d = new Vec3(
                                Math.cos((double)i * 2.4 + (double)u * 0.1),
                                (double)(IchigoFX.hash(i + 8) * 2.0F - 1.0F),
                                Math.sin((double)i * 2.4 + (double)u * 0.1)
                            )
                            .normalize();
                        b.ribbon(
                            CineFX.STREAK,
                            z.add(d.scale((double)w * (0.5 + 2.6 * (double)(1.0F - q)))),
                            z.add(d.scale((double)w * (0.9 + 2.9 * (double)(1.0F - q)))),
                            0.05F * size + 0.02F,
                            0.0F,
                            i % 3 == 0 ? 16777215 : c.glow,
                            a * q,
                            0.0F
                        );
                    }

                    b.board(CineFX.GLOW, z, w * (1.3F + k), 0.0F, c.glow, a * 0.55F * k);

                    for (int i = 0; i < 2; i++) {
                        b.disc(
                            CineFX.RING,
                            z,
                            UP,
                            w * (2.6F - 1.9F * ((u * 0.12F + (float)i * 0.5F) % 1.0F)),
                            0.0F,
                            c.air,
                            a * ((u * 0.12F + (float)i * 0.5F) % 1.0F) * 0.8F
                        );
                    }
                }
            }
        );
    }

    private static void lane(Vec3 from, Vec3 to, float w, int life, LuffyFX.Tone c, boolean fire) {
        Vec3 d = to.subtract(from);
        double len = d.length();
        if (!(len < 0.5)) {
            Vec3 n = d.scale(1.0 / len);
            int rings = Mth.clamp((int)(len / 1.3), 2, 12);
            CineFX.add(
                life,
                (b, t) -> {
                    for (int ix = 0; ix < rings; ix++) {
                        float at = t - (float)ix * 0.28F;
                        if (!(at < 0.0F)) {
                            float k = Math.min(1.0F, at / ((float)life * 0.6F));
                            float a = 1.0F - k;
                            b.disc(
                                CineFX.RING,
                                from.add(n.scale(len * ((double)ix + 0.6) / (double)rings)),
                                n,
                                w * (0.5F + 0.75F * IchigoFX.ease(k)) * (0.7F + 0.5F * (float)ix / (float)rings),
                                (float)ix,
                                ix % 2 == 0 ? 16777215 : c.glow,
                                a * 0.6F
                            );
                        }
                    }

                    float a = Mth.clamp(1.0F - t / ((float)life * 0.6F), 0.0F, 1.0F);
                    b.ribbon(CineFX.STREAK, from, to, w * 0.35F, w * 0.9F, c.air, 0.0F, a * 0.7F);
                }
            );

            for (int i = 0; i < CineFX.amount(len * 1.2); i++) {
                Vec3 q = from.add(n.scale(len * CineFX.R.nextDouble()));
                Vec3 g = MC.level.clip(new ClipContext(q, q.add(0.0, -2.6, 0.0), Block.COLLIDER, Fluid.NONE, MC.player)).getLocation();
                if (g.y > q.y - 2.5) {
                    CineFX.puff(
                        g.add(0.0, 0.1, 0.0),
                        n.scale(0.1).add(CineFX.r() * 0.05, 0.035, CineFX.r() * 0.05),
                        0.3F * w + 0.12F,
                        0.035F,
                        13 + CineFX.R.nextInt(8),
                        CineFX.dust(CineFX.ground(g), g),
                        0.42F
                    );
                }

                if (fire) {
                    flames(q, n, 2, 0.34F * w, 0.12);
                }
            }
        }
    }

    private static void wheel(Strike.S s, float r, float w, int life, LuffyFX.Tone c, int arms, float speed) {
        LivingEntity e = s.e;
        CineFX.add(
            life,
            (b, t) -> {
                if (!e.isRemoved()) {
                    float a = Math.min(1.0F, t / 2.0F) * Mth.clamp(((float)life - t) / 3.0F, 0.0F, 1.0F);
                    Vec3 m = e.getPosition(b.partial).add(0.0, (double)e.getBbHeight() * 0.62, 0.0);

                    for (int j = 0; j < 3; j++) {
                        for (int i = 0; i < arms; i++) {
                            Vec3 l = null;
                            double head = (double)i * Math.PI * 2.0 / (double)arms - (double)(t * speed);

                            for (int k = 0; k <= 9; k++) {
                                double an = head + (double)k * 0.13;
                                Vec3 q = m.add(
                                    Math.cos(an) * (double)r * (1.0 - 0.16 * (double)j),
                                    Math.sin(an * 1.0 + (double)i) * 0.16 + (double)(j - 1) * 0.12,
                                    Math.sin(an) * (double)r * (1.0 - 0.16 * (double)j)
                                );
                                float v = 1.0F - (float)k / 9.0F;
                                if (l != null) {
                                    b.ribbon(
                                        CineFX.STREAK,
                                        l,
                                        q,
                                        w * (j == 0 ? 2.4F : 1.1F) * v,
                                        w * (j == 0 ? 2.4F : 1.1F) * v,
                                        j == 0 ? c.air : c.glow,
                                        a * v * 0.8F,
                                        a * v * 0.7F
                                    );
                                }

                                l = q;
                            }
                        }
                    }

                    b.disc(CineFX.RING, m, UP, r * 1.06F, t * 0.3F, c.air, a * 0.5F);
                }
            },
            () -> {
                if (e.onGround()) {
                    dust(e.position().add(CineFX.r() * (double)r * 0.7, 0.05, CineFX.r() * (double)r * 0.7), 2, 0.9F, 0.09);
                }
            }
        );
    }

    private static double range(int f, String m) {
        return switch (m) {
            case "lunge" -> SPAN[f - 50];
            case "wave" -> f == 57 ? 16.0 : 10.5;
            case "cross" -> f == 59 ? 12.0 : 8.0;
            case "signature" -> f <= 51 ? 13.0 : (f != 52 && f != 57 ? 6.0 : 9.0);
            case "ultimate" -> f == 57 ? 17.0 : (f == 59 ? 15.0 : 11.0);
            case "grip" -> 14.0;
            case "flurry" -> f == 57 ? 9.0 : (f == 59 ? 8.0 : 6.6);
            case "smash" -> f == 59 ? 7.0 : 5.0;
            case "burst" -> f == 59 ? 7.0 : 5.5;
            default -> f == 59 ? 6.8 : (f == 53 ? 5.6 : 4.6);
        };
    }

    private static int contact(String m) {
        return LuffyView.contact(m);
    }

    private static Vec3 body(Strike.S s, LuffyFX.Track t) {
        LivingEntity l = t.prey >= 0 && MC.level.getEntity(t.prey) instanceof LivingEntity q ? q : null;
        return l == null ? null : l.position().add(0.0, (double)l.getBbHeight() * 0.62, 0.0);
    }

    private static Vec3 land(Strike.S s, LuffyFX.Track t, String m) {
        Vec3 b = body(s, t);
        if (b != null) {
            Vec3 d = b.subtract(s.eye());
            return b.subtract(d.normalize().scale(Math.min(0.34, d.length() * 0.3)));
        } else {
            int limb = Reach.limb(t.form, m);
            if (!s.own && t.fresh() && limb >= 0 && t.at(limb) != null) {
                return t.at(limb);
            } else {
                return t.aim != null ? t.aim : s.p(1.6, 1.2, 0.0);
            }
        }
    }

    private static Vec3 shoulder(Strike.S s, int limb) {
        LuffyFX.Track t = track(s.e);
        return !s.own && t.fresh() && limb >= 0 && t.root[limb] != null
            ? t.root[limb]
            : s.p(0.2, (double)s.e.getBbHeight() * 0.74 * tall(s.f), limb % 2 == 0 ? 0.3 : -0.3);
    }

    private static double tall(int f) {
        return f == 59 ? 2.1 : (double)LuffyView.size(f);
    }

    private static void quake(Strike.S s, float p) {
        Strike.quake(s, p);
    }

    static void at(Strike.S s, String m, int t) {
        int f = s.f;
        LuffyFX.Tone c = tone(f);
        LuffyFX.Track k = track(s.e);
        float big = f == 59 ? 2.1F : (f != 53 && f != 55 && f != 56 ? 1.0F : 1.35F);
        if (m.equals("shift")) {
            change(s, t, c, big);
        } else if (m.equals("dash") || m.startsWith("dodge_")) {
            step(s, m, t, c, big);
        } else if (m.equals("parry")) {
            if (t == 1) {
                hit(s.p(0.7, 1.35 * tall(f), 0.0), s.way, 1.2F, f);
                if (f == 56 || f == 55) {
                    sway(s, 1.6F, 8, c);
                }
            }
        } else {
            int touch = contact(m);
            boolean many = m.equals("flurry") || m.equals("burst");
            if (touch >= 0 || many) {
                if (many || t <= touch) {
                    double r = range(f, m);
                    LivingEntity l = s.prey(r + 1.0);
                    Vec3 end = s.end(!m.startsWith("slash") && !m.equals("counter") ? r * 0.9 : Math.min(3.2 * (double)big, r));
                    k.range = r;
                    k.prey = l != null
                            && (double)l.distanceTo(s.e) <= r + 1.0
                            && !m.equals("burst")
                            && l.position().subtract(s.at).multiply(1.0, 0.0, 1.0).normalize().dot(s.way) > 0.2
                        ? l.getId()
                        : -1;
                    k.aim = m.equals("burst") ? null : (m.equals("smash") ? null : end);
                }

                int limb = Reach.limb(f, m);
                switch (m) {
                    case "slash1":
                    case "slash2":
                    case "slash3":
                    case "slash4":
                    case "slash5":
                    case "counter":
                        float p = !m.equals("counter") && !m.equals("slash5") ? (m.equals("slash3") ? 1.5F : 1.0F) : 2.2F;
                        if (t == 1 && p >= 2.0F && f >= 51) {
                            swell(s.e, Math.max(0, limb), touch - 1, 0.7F * big, c);
                        }

                        if (t == touch) {
                            Vec3 at = land(s, k, m);
                            Vec3 way = at.subtract(shoulder(s, limb));
                            hit(at, way, p * (big > 1.0F ? 1.3F : 1.0F), f);
                            if (p > 2.0F) {
                                lane(shoulder(s, limb), at, 0.5F * big, 9, c, false);
                                quake(s, 0.35F * big);
                            }

                            flavour(s, at, way, p, t, c);
                        }
                        break;
                    case "lunge":
                        if (t == 1) {
                            stance(s, c, 1.0F);
                            if (f != 57) {
                                swell(s.e, Math.max(0, limb), 4, 0.6F * big, c);
                            }
                        }

                        if (f == 57 && t == 2) {
                            snakes(s, k, 2, 4, c);
                        }

                        if (t == touch) {
                            far(s, k, m, 2.2F * (big > 1.0F ? 1.25F : 1.0F), c, limb, false);
                        }
                        break;
                    case "wave":
                        boolean fire = f == 51 || f == 52 || f == 55;
                        if (t == 1) {
                            stance(s, c, 1.3F);
                            swell(s.e, Math.max(0, limb), 8, 0.9F * big, c);
                        }

                        if (fire && t >= 3 && t <= 9 && !s.own && k.fresh() && limb >= 0) {
                            flames(k.at(limb), UP, 5, 0.32F * big, 0.08);
                        }

                        if (f == 57 && t == 5) {
                            snakes(s, k, 3, 5, c);
                        }

                        if (t == touch) {
                            far(s, k, m, 2.8F * (big > 1.0F ? 1.2F : 1.0F), c, limb, fire);
                            if (!fire) {
                                corkscrew(shoulder(s, limb), land(s, k, m), 0.42F * big, 10, c);
                            } else {
                                burn(s, k, land(s, k, m), big);
                            }
                        }
                        break;
                    case "cross":
                        if (t == 1) {
                            stance(s, c, 1.4F);
                            swell(s.e, 0, 10, 0.8F * big, c);
                            swell(s.e, 1, 10, 0.8F * big, c);
                        }

                        if (t == touch) {
                            far(s, k, m, 3.0F * (big > 1.0F ? 1.2F : 1.0F), c, 0, false);
                            Vec3 at = land(s, k, m);
                            Vec3 n = at.subtract(s.eye()).normalize();

                            for (int i = 0; i < 2; i++) {
                                gust(at.add(s.side.scale(i == 0 ? 0.35 * (double)big : -0.35 * (double)big)), n, 2.6F * big, 11, 16777215, c.glow);
                            }

                            CineFX.cone(at, n, 2.5F * big, LuffyView.ink(f));
                        }
                        break;
                    case "grip":
                        if (t == 1) {
                            stance(s, c, 0.9F);
                        }

                        if (t == touch) {
                            Vec3 at = land(s, k, m);
                            hit(at, s.side.scale(-1.0).add(s.way.scale(0.3)), 1.9F * (big > 1.0F ? 1.2F : 1.0F), f);
                            sweep(s, (float)Math.min(range(f, m), at.distanceTo(s.eye())), 0.34F * big, c);
                            quake(s, 0.3F * big);
                        }
                        break;
                    case "smash":
                        if (t == 2) {
                            stance(s, c, 1.0F);
                            swell(s.e, Math.max(0, limb), 9, 0.9F * big, c);
                        }

                        if (t == 11) {
                            CineFX.add(5, (b, u) -> {
                                Vec3 z = !s.own && k.fresh() && limb >= 0 ? k.at(limb) : s.p(1.4, 2.4, 0.0);
                                b.ribbon(CineFX.STREAK, z, z.add(0.0, 3.4 * (double)big, 0.0), 0.5F * big, 0.0F, c.air, 1.0F - u / 5.0F, 0.0F);
                            });
                        }

                        if (t == touch) {
                            slam(s, k, big, c, limb);
                        }
                        break;
                    case "flurry":
                        storm(s, k, t, big, c, false);
                        break;
                    case "burst":
                        if (t == 1) {
                            stance(s, c, 1.2F);
                            wheel(s, (float)range(f, m) * 0.86F, 0.2F * big, 22, c, f == 57 ? 5 : 3, f != 52 && f != 57 ? 0.56F : 0.78F);
                        }

                        if (t == 7 || t == 12 || t == 17) {
                            boolean last = t == 17;

                            for (LivingEntity l : s.around(range(f, m))) {
                                Vec3 at = l.position().add(0.0, (double)l.getBbHeight() * 0.6, 0.0);
                                hit(at, at.subtract(s.at).multiply(1.0, 0.0, 1.0), last ? 2.2F : 1.0F, f);
                            }

                            gust(s.at.add(0.0, 0.9 * tall(f), 0.0), UP, (float)range(f, m) * (last ? 1.5F : 1.0F), last ? 14 : 8, 16777215, c.glow);
                            if (last) {
                                dust(s.at.add(0.0, 0.05, 0.0), 20, 1.5F, 0.3);
                                quake(s, 0.6F * big);
                                if (c.haki) {
                                    crackle(s.p(0.0, 1.1, 0.0), 3.4F, 7, 10, c);
                                }

                                if (c.cloud) {
                                    clouds(s.p(0.0, 0.4, 0.0), 16, 1.6F, 0.22);
                                }
                            }
                        }
                        break;
                    case "signature":
                        art(s, k, t, big, c, limb);
                        break;
                    case "ultimate":
                        end(s, k, t, big, c, limb);
                }
            }
        }
    }

    static void rush(Strike.S s, LivingEntity v, Vec3 mid, int i, boolean last) {
        int f = s.f;
        int limb = i % 2;
        LuffyFX.Tone c = tone(f);
        LuffyFX.Track k = track(s.e);
        float big = f == 59 ? 2.0F : (f != 53 && f != 55 && f != 56 ? 1.0F : 1.35F);
        k.prey = v == null ? -1 : v.getId();
        k.aim = mid;
        k.range = 9.0;
        Vec3 from = !s.own && k.fresh() && k.root[limb] != null ? k.root[limb] : s.eye().add(s.side.scale(limb == 0 ? 0.35 : -0.35));
        Vec3 way = mid.subtract(from);
        Vec3 foot = CineFX.under(new Vec3(mid.x, v == null ? s.at.y : v.getY(), mid.z));
        if (f == 57) {
            snakes(s, k, last ? 3 : 1, 5, c);
        }

        throwArm(
            b -> from,
            new Vec3[]{from, from.lerp(mid, 0.5).add(0.0, 0.1 * (double)(limb == 0 ? 1 : -1), 0.0), mid},
            0.11F * big,
            0.24F * big,
            1.2F,
            1.2F,
            3.4F,
            c,
            s.own ? 0.8F : 0.95F
        );
        hit(mid, way, (last ? 3.4F : 1.2F + 0.2F * (float)i) * (big > 1.0F ? 1.2F : 1.0F), f);
        if (!last) {
            lane(from, mid, 0.34F * big, 7, c, false);
            flavour(s, mid, way, 1.2F, 0, c);
        } else {
            lane(from, mid, 0.9F * big, 13, c, f == 51 || f == 52 || f == 55);
            Hit.lines(mid, way, 2.2F * (big > 1.0F ? 1.4F : 1.0F), 28, c.glow);
            gust(mid, way, 4.2F * big, 13, 16777215, c.glow);
            flavour(s, mid, way, 3.0F, 0, c);
            switch (f) {
                case 50:
                    corkscrew(from, mid, 0.5F, 10, c);
                    dust(foot, 14, 1.4F, 0.2);
                    break;
                case 51:
                case 52:
                    burn(s, k, mid, 1.4F);
                    if (f == 51) {
                        crackle(mid, 2.4F, 9, 11, c);
                    } else {
                        steam(mid, 14, 0.7F, c);
                    }
                    break;
                case 53:
                    CineFX.boom(foot, 2.6F, LuffyView.ink(f), false, false);
                    dust(foot, 20, 1.8F, 0.3);
                    break;
                case 54:
                    for (int j = 0; j < 5; j++) {
                        Hit.cut(mid.add(CineFX.ball().scale(0.4)), CineFX.ball(), 5.0F, 0.08F, c.glow, j % 2 == 0, (float)j * 0.4F);
                    }

                    CineFX.boom(foot, 1.8F, LuffyView.ink(f), false, false);
                    break;
                case 55:
                case 56:
                    CineFX.boom(foot, 3.0F, LuffyView.ink(f), false, false);
                    crackle(mid, 3.2F, 12, 12, c);
                    steam(mid, 14, 0.9F, c);
                    break;
                case 57:
                    crackle(mid, 3.0F, 12, 12, c);
                    break;
                default:
                    ripple(foot, 5.5F * big, 24, c);
                    clouds(mid, 22, 0.9F * big, 0.24);
                    stars(mid, UP, 10, 1.5F * big);
                    bolts(mid, 4.0F * big, c);
                    if (f == 59) {
                        CineFX.boom(foot, 3.2F, LuffyView.ink(f), false, true);
                    }
            }
        }
    }

    private static void bolts(Vec3 at, float size, LuffyFX.Tone c) {
        crackle(at, size, 10, 14, c);

        for (int i = 0; i < 2; i++) {
            CineFX.bolt(at.add(CineFX.r() * (double)size, -0.8, CineFX.r() * (double)size), LuffyView.ink(58), 8);
        }
    }

    private static void stance(Strike.S s, LuffyFX.Tone c, float p) {
        if (s.e.onGround()) {
            gust(s.at.add(0.0, 0.07, 0.0), UP, 2.1F * p * (s.f == 59 ? 1.8F : 1.0F), 10, 16777215, c.glow);
            dust(s.at, (int)(6.0F * p), p, 0.11);
            if (c.steam) {
                steam(s.p(0.0, 0.7, 0.0), (int)(5.0F * p), 0.4F, c);
            }
        }
    }

    private static void far(Strike.S s, LuffyFX.Track k, String m, float p, LuffyFX.Tone c, int limb, boolean fire) {
        Vec3 at = land(s, k, m);
        Vec3 from = shoulder(s, limb);
        hit(at, at.subtract(from), p, s.f);
        lane(from, at, 0.42F + 0.17F * p, 11 + (int)p, c, fire);
        gust(from.add(at.subtract(from).normalize().scale(0.7)), at.subtract(from), 1.4F + 0.4F * p, 8, 16777215, c.glow);
        quake(s, 0.2F * p);
        flavour(s, at, at.subtract(from), p, contact(m), c);
    }

    private static void flavour(Strike.S s, Vec3 at, Vec3 way, float p, int t, LuffyFX.Tone c) {
        Vec3 n = way.lengthSqr() < 0.01 ? s.way : way.normalize();
        switch (s.f) {
            case 50:
                for (int i = 0; i < 3; i++) {
                    int j = i;
                    CineFX.add(
                        8 + 2 * i,
                        (b, u) -> b.disc(
                                CineFX.RING,
                                at.subtract(n.scale(0.5 + ((double)u + (double)j * 1.6) * 0.42)),
                                n,
                                0.42F + 0.1F * (float)j,
                                0.0F,
                                16777215,
                                0.6F * (1.0F - u / (float)(8 + 2 * j))
                            )
                    );
                }
                break;
            case 51:
                if (p > 1.3F) {
                    Hit.lines(s.p(-0.4, 1.0, 0.0), n, 0.9F, 7, c.glow);
                }
                break;
            case 52:
                Hit.lines(s.p(-0.7, 1.0, 0.0), n, 1.1F, 10, c.glow);
                steam(s.p(-0.4, 0.9, 0.0), 4, 0.35F, c);
                break;
            case 53:
                gust(at, n, 1.7F + p, 12, 16777215, c.glow);
                dust(s.p(0.6, 0.05, 0.0), 8, 1.3F, 0.16);
                break;
            case 54:
                CineFX.ghost(s.e, List.of(s.p(-0.4, 0.0, 0.7), s.p(-0.4, 0.0, -0.7)), 8, 4090879, 0.17F);

                for (int i = 0; i < CineFX.amount(7.0); i++) {
                    CineFX.puff(at.add(CineFX.ball().scale(0.4)), n.scale(0.05).add(0.0, 0.04, 0.0), 0.3F, 0.03F, 14, 659504, 0.75F);
                }
                break;
            case 55:
                gust(at.subtract(n.scale(0.9)), n, 1.5F + 0.5F * p, 9, 16777215, c.glow);
                gust(at.add(n.scale(1.2)), n, 1.9F + 0.6F * p, 12, 16777215, c.glow);
                break;
            case 56:
                gust(s.at.add(0.0, 0.08, 0.0), UP, 2.4F + p, 13, 16777215, c.glow);
                dust(s.at, 9, 1.4F, 0.18);
                break;
            case 57:
                for (int i = 0; i < 3; i++) {
                    CineFX.spark(at, n.scale(-0.4).add(CineFX.ball().scale(0.35)), 0.06F, 4.0F, 9, c.glow, 0.0F);
                }
                break;
            case 58:
            case 59:
                if (p > 1.3F && s.e.onGround()) {
                    ripple(new Vec3(at.x, s.at.y, at.z), 1.8F + p, 16, c);
                }
        }
    }

    private static void sway(Strike.S s, float r, int life, LuffyFX.Tone c) {
        LivingEntity e = s.e;
        CineFX.add(
            life,
            (b, t) -> {
                float a = 1.0F - t / (float)life;
                float k = r * (0.75F + 0.35F * Mth.sin(t * 1.7F) * a);
                Vec3 m = e.getPosition(b.partial).add(0.0, (double)e.getBbHeight() * 0.62 * tall(s.f), 0.0);

                for (int i = 0; i < 3; i++) {
                    b.disc(
                        CineFX.RING,
                        m,
                        new Vec3(Math.sin((double)i * 2.1), 0.6 * (double)i - 0.5, Math.cos((double)i * 2.1)),
                        k * (1.0F + 0.12F * (float)i),
                        0.0F,
                        i == 0 ? 16777215 : c.glow,
                        a * 0.85F
                    );
                }

                b.board(CineFX.GLOW, b.behind(m, 0.6), k * 1.5F, 0.0F, c.glow, a * 0.6F);
            }
        );
    }

    private static void snakes(Strike.S s, LuffyFX.Track k, int n, int ticks, LuffyFX.Tone c) {
        Vec3 to = land(s, k, k.move.isEmpty() ? "lunge" : k.move);
        LivingEntity e = s.e;

        for (int i = 0; i < n; i++) {
            double side = i % 2 == 0 ? 1.0 : -1.0;
            double wide = 0.9 + 0.5 * CineFX.R.nextDouble();
            Vec3 from = shoulder(s, i % 2);
            Vec3 d = to.subtract(from);
            Vec3 right = d.normalize().cross(UP).normalize();
            Vec3[] path = new Vec3[]{
                from.add(d.scale(0.22)).add(right.scale(side * wide * 1.4)).add(0.0, 0.4 * (double)i, 0.0),
                from.add(d.scale(0.5)).add(right.scale(side * wide * 1.5)).add(0.0, 1.0 + 0.3 * (double)i, 0.0),
                from.add(d.scale(0.66)).add(right.scale(-side * wide)).add(0.0, 0.7, 0.0),
                to
            };
            int limb = i % 2;
            throwArm(
                p -> e.isRemoved() ? null : (s.own ? from : (track(e).fresh() && track(e).root[limb] != null ? track(e).root[limb] : from)),
                curve(from, path, 5),
                0.075F,
                0.15F,
                (float)ticks,
                1.5F,
                3.0F,
                c,
                0.92F
            );
        }
    }

    private static Vec3[] curve(Vec3 from, Vec3[] p, int cut) {
        Vec3[] o = new Vec3[p.length * cut];

        for (int i = 0; i < p.length; i++) {
            Vec3 b = i == 0 ? from : p[i - 1];
            Vec3 c = p[i];
            Vec3 a = i == 0 ? b : (i == 1 ? from : p[i - 2]);
            Vec3 d = i + 1 < p.length ? p[i + 1] : c;

            for (int k = 1; k <= cut; k++) {
                double u = (double)k / (double)cut;
                double v = u * u;
                double w = v * u;
                o[i * cut + k - 1] = a.scale(-0.5 * w + v - 0.5 * u)
                    .add(b.scale(1.5 * w - 2.5 * v + 1.0))
                    .add(c.scale(-1.5 * w + 2.0 * v + 0.5 * u))
                    .add(d.scale(0.5 * w - 0.5 * v));
            }
        }

        return o;
    }

    static void corkscrew(Vec3 from, Vec3 to, float w, int life, LuffyFX.Tone c) {
        Vec3 d = to.subtract(from);
        if (!(d.lengthSqr() < 0.3)) {
            Vec3 n = d.normalize();
            Vec3 x = (Math.abs(n.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : n.cross(UP)).normalize();
            Vec3 y = x.cross(n);
            double len = d.length() + 1.5;
            CineFX.add(
                life,
                (b, t) -> {
                    float a = Mth.clamp(((float)life - t) / ((float)life * 0.7F), 0.0F, 1.0F);

                    for (int s = 0; s < 3; s++) {
                        Vec3 l = null;

                        for (int i = 0; i <= 44; i++) {
                            double u = (double)i / 44.0;
                            double an = u * len * 1.9 - (double)t * 1.1 + (double)s * 2.094;
                            double r = (double)w * (0.4 + 1.8 * u) * (1.0 + 0.06 * (double)t);
                            Vec3 q = from.add(n.scale(len * u)).add(x.scale(Math.cos(an) * r)).add(y.scale(Math.sin(an) * r));
                            if (l != null) {
                                b.ribbon(
                                    CineFX.STREAK,
                                    l,
                                    q,
                                    0.13F * w + 0.03F,
                                    0.13F * w + 0.03F,
                                    s == 0 ? 16777215 : (s == 1 ? c.air : c.glow),
                                    a * (float)u,
                                    a * (float)u
                                );
                            }

                            l = q;
                        }
                    }
                }
            );
        }
    }

    private static void burn(Strike.S s, LuffyFX.Track k, Vec3 at, float big) {
        Vec3 n = at.subtract(s.eye()).normalize();
        flames(at, n, 26, 0.75F * big, 0.42);
        flames(at.add(n.scale(1.2)), n, 14, 0.6F * big, 0.5);
        CineFX.add(12, (b, t) -> {
            float a = 1.0F - t / 12.0F;
            float r = big * (0.8F + 1.8F * IchigoFX.ease(t / 8.0F));
            b.board(CineFX.GLOW, at, r * 1.5F, 0.0F, 15739408, a * 0.7F);
            b.board(CineFX.GLOW, at, r * 0.5F, 0.0F, 16777215, a * a * a);
            b.disc(CineFX.RING, at.add(n.scale(0.12 * (double)t)), n, r * 1.5F, t * 0.2F, 16726550, a);
        });
        if (s.e.onGround()) {
            CineFX.boom(new Vec3(at.x, s.at.y, at.z), 1.1F * big, LuffyView.ink(51), false, false);
        }
    }

    private static void sweep(Strike.S s, float r, float w, LuffyFX.Tone c) {
        LivingEntity e = s.e;
        Vec3 way = s.way;
        Vec3 side = s.side;
        double high = 0.9 * tall(s.f);
        float rr = Mth.clamp(r, 1.8F, 14.0F);
        CineFX.add(10, (b, t) -> {
            double head = Math.min(1.0, ((double)t + 1.5) / 3.0);
            double tail = Mth.clamp(((double)t - 1.5) / 7.0, 0.0, 1.0);
            float a = Mth.clamp((10.0F - t) / 5.0F, 0.0F, 1.0F);
            Vec3 m = e.getPosition(b.partial).add(0.0, high, 0.0);
            Vec3 l = null;
            Vec3 li = null;

            for (int ix = 0; ix <= 26; ix++) {
                double u = tail + (head - tail) * (double)ix / 26.0;
                double anx = 1.75 - 3.1 * u;
                Vec3 dx = way.scale(Math.cos(anx)).add(side.scale(Math.sin(anx)));
                Vec3 q = m.add(dx.scale((double)rr));
                Vec3 in = m.add(dx.scale((double)rr * (0.86 - 0.12 * Math.sin(Math.PI * (double)ix / 26.0))));
                float v = (float)ix / 26.0F;
                if (l != null) {
                    b.solid(l, q, in, li, c.air, a * v * 0.4F);
                    b.ribbon(CineFX.STREAK, l, q, w * v, w * v, 16777215, a * v, a * v);
                    b.ribbon(CineFX.STREAK, li, in, w * 2.2F * v, w * 2.2F * v, c.glow, a * v * 0.8F, a * v * 0.8F);
                }

                l = q;
                li = in;
            }
        });
        if (s.e.onGround()) {
            for (int i = 0; i < CineFX.amount(9.0); i++) {
                double an = 1.4 - 2.8 * CineFX.R.nextDouble();
                Vec3 d = way.scale(Math.cos(an)).add(side.scale(Math.sin(an)));
                dust(s.at.add(d.scale((double)rr * (0.6 + 0.35 * CineFX.R.nextDouble()))), 1, 0.9F, 0.05);
            }
        }
    }

    private static void slam(Strike.S s, LuffyFX.Track k, float big, LuffyFX.Tone c, int limb) {
        Vec3 z = !s.own && k.fresh() && limb >= 0 ? k.at(limb) : s.p(1.8 * (double)big, 0.0, 0.0);
        Vec3 at = new Vec3(z.x, s.at.y, z.z);
        if (at.distanceTo(s.at) > 5.5 * (double)big || at.distanceTo(s.at) < 0.8) {
            at = s.p(1.9 * (double)big, 0.0, 0.0);
        }

        CineFX.boom(at, 1.9F * big, LuffyView.ink(s.f), false, big > 2.0F);
        hit(at.add(0.0, 0.25, 0.0), UP, 2.6F * (big > 1.0F ? 1.2F : 1.0F), s.f);

        for (int i = 0; i < 4; i++) {
            double a = (double)i * Math.PI / 2.0 + 0.6;
            Strike.gouge(at, new Vec3(Math.cos(a), 0.0, Math.sin(a)), 2.4 * (double)big, 0.45F * big);
        }

        if (c.cloud) {
            ripple(at, 5.0F * big, 22, c);
            clouds(at.add(0.0, 0.3, 0.0), 14, 0.9F * big, 0.2);
        }

        if (c.haki) {
            crackle(at.add(0.0, 0.6, 0.0), 2.2F * big, 6, 10, c);
        }

        if (c.steam) {
            steam(at.add(0.0, 0.4, 0.0), 10, 0.6F, c);
        }

        quake(s, 0.75F * big);
    }

    private static void storm(Strike.S s, LuffyFX.Track k, int t, float big, LuffyFX.Tone c, boolean grand) {
        int first = grand ? 12 : 4;
        int last = grand ? 23 : 18;
        if (t == 1) {
            stance(s, c, 1.2F);
        }

        if (t >= first - 1 && t <= last) {
            Vec3 mid = land(s, k, grand ? "ultimate" : "flurry");
            Vec3 d = mid.subtract(s.eye());
            if (d.length() > range(s.f, grand ? "ultimate" : "flurry")) {
                d = d.normalize().scale(range(s.f, "flurry"));
            }

            Vec3 n = d.normalize();
            Vec3 x = (Math.abs(n.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : n.cross(UP)).normalize();
            Vec3 y = x.cross(n);
            LivingEntity e = s.e;
            int arms = CineFX.amount((s.f != 52 && s.f != 57 ? (big > 1.0F ? 2.2 : 3.0) : 4.2) * (grand ? 1.35 : 1.0));
            float w = 0.07F * (s.f == 59 ? 2.2F : (big > 1.0F ? 1.25F : 1.0F));
            float fist = w * (s.f != 53 && s.f != 55 && s.f != 59 ? (s.f == 54 ? 2.4F : 1.75F) : 3.2F);
            double wide = (0.75 + 0.1 * d.length()) * (big > 1.0F ? 1.35 : 1.0);

            for (int i = 0; i < arms; i++) {
                int side = (t + i) % 2;
                double an = CineFX.R.nextDouble() * 6.28;
                double r = wide * Math.sqrt(CineFX.R.nextDouble());
                Vec3 to = s.eye()
                    .add(d.scale(0.88 + 0.16 * CineFX.R.nextDouble()))
                    .add(x.scale(Math.cos(an) * r))
                    .add(y.scale(Math.sin(an) * r));
                Vec3 from = shoulder(s, side);
                Vec3[] path = s.f == 57
                    ? new Vec3[]{from.lerp(to, 0.45).add(x.scale(Math.cos(an) * 1.3)).add(y.scale(Math.sin(an) * 1.1)), to}
                    : new Vec3[]{to};
                throwArm(
                    p -> e.isRemoved() ? null : (track(e).fresh() && !s.own && track(e).root[side] != null ? track(e).root[side] : from),
                    path,
                    w,
                    fist,
                    1.1F,
                    0.4F,
                    1.9F,
                    c,
                    s.own ? 0.6F : 0.85F
                );
                if (i % 2 == 0) {
                    CineFX.add(5, (b, u) -> {
                        float a = 1.0F - u / 5.0F;
                        b.disc(CineFX.RING, to, n, fist * (1.6F + 0.9F * u), 0.0F, 16777215, a);
                        b.board(CineFX.FLARE, to, fist * 2.6F, (float)an, c.core, a * a);
                    });
                }
            }

            if (t % 2 == 0 && t >= first) {
                hit(mid.add(x.scale(CineFX.r() * 0.35)).add(y.scale(CineFX.r() * 0.4)), n, t == last ? 2.3F : 0.4F, s.f);
                if (t % 4 == 0 || t == last) {
                    gust(s.eye().add(n.scale(0.9)), n, 1.5F * big, 6, 16777215, c.glow);
                }

                quake(s, t == last ? 0.55F * big : 0.13F);
            }

            if (t == last && !grand) {
                lane(s.eye(), mid, 0.8F * big, 12, c, false);
                flavour(s, mid, d, 2.0F, t, c);
            }

            if (c.steam && t % 3 == 0) {
                steam(s.p(0.0, 1.2, 0.0), 3, 0.4F, c);
            }
        }
    }

    private static void art(Strike.S s, LuffyFX.Track k, int t, float big, LuffyFX.Tone c, int limb) {
        int f = s.f;
        if (f == 54 || f == 56) {
            k.aim = null;
            if (t == 1) {
                stance(s, c, 1.3F);
                sway(s, 1.5F * big, 10, c);
            }

            if (t == 11) {
                sway(s, 2.8F * big, 12, c);
                gust(s.p(0.0, 1.1, 0.0), UP, 7.5F, 14, 16777215, c.glow);
                gust(s.p(0.0, 0.1, 0.0), UP, 6.0F, 16, 16777215, c.glow);

                for (LivingEntity l : s.around(5.8)) {
                    Vec3 at = l.position().add(0.0, (double)l.getBbHeight() * 0.6, 0.0);
                    hit(at, at.subtract(s.at), 2.4F, f);
                }

                if (c.haki) {
                    crackle(s.p(0.0, 1.2, 0.0), 3.0F, 7, 10, c);
                } else {
                    CineFX.ghost(s.e, List.of(s.p(0.0, 0.0, 1.0), s.p(0.0, 0.0, -1.0), s.p(1.0, 0.0, 0.0), s.p(-1.0, 0.0, 0.0)), 11, 4090879, 0.19F);
                }

                dust(s.at, 18, 1.6F, 0.3);
                quake(s, 0.85F);
            }
        } else if (f == 52 || f == 57) {
            k.aim = t < 11 ? k.aim : null;
            if (t == 1) {
                stance(s, c, 1.0F);
            }

            if (t == 5) {
                CineFX.vanish(s.p(0.0, 1.0, 0.0), 1.2F, LuffyView.ink(f));
                steam(s.p(0.0, 0.8, 0.0), 10, 0.5F, c);
            }

            if (t >= 6 && t <= 10) {
                CineFX.ghost(s.e, null, 8, c.glow, 0.19F);
                if (t % 2 == 0) {
                    gust(s.p(0.0, 1.0, 0.0), s.way, 1.6F, 7, 16777215, c.glow);
                }
            }

            if (f == 57 && t == 6) {
                snakes(s, k, 4, 5, c);
            }

            if (t == 11) {
                far(s, k, "signature", 2.6F, c, limb, false);
                gust(s.p(0.6, 1.0, 0.0), s.way, 3.4F, 10, 16777215, c.glow);
            }
        } else if (f <= 51) {
            if (t == 1) {
                stance(s, c, 1.0F);
            }

            if (t == 11) {
                far(s, k, "signature", 2.3F, c, limb, false);
                Vec3 at = land(s, k, "signature");
                corkscrew(at, s.eye(), 0.3F, 9, c);

                for (int i = 0; i < CineFX.amount(14.0); i++) {
                    CineFX.spark(
                        at.add(CineFX.ball()), s.eye().subtract(at).normalize().scale(0.8), 0.05F, 4.0F, 9, i % 2 == 0 ? 16777215 : c.glow, 0.0F
                    );
                }
            }
        } else if (f == 58) {
            if (t == 1) {
                stance(s, c, 1.3F);
            }

            if (t == 11) {
                gust(s.p(0.6, 1.2, 0.0), s.way, 2.4F, 8, 16777215, c.glow);
            }
        } else {
            if (t == 1) {
                stance(s, c, 1.3F);
                swell(s.e, Math.max(0, limb), 9, 1.1F * big, c);
            }

            if (t == 11) {
                Vec3 at = land(s, k, "signature");
                Vec3 foot = new Vec3(at.x, s.at.y, at.z);
                hit(at, new Vec3(0.0, 1.0, 0.0).add(s.way.scale(0.35)), 2.8F * (big > 1.0F ? 1.15F : 1.0F), f);
                rise(foot, 1.1F * big, 7.0F * big, 14, c);
                gust(foot.add(0.0, 0.1, 0.0), UP, 4.2F * big, 14, 16777215, c.glow);
                dust(foot, 14, 1.4F * big, 0.24);
                if (c.cloud) {
                    ripple(foot, 5.5F * big, 24, c);
                    clouds(foot.add(0.0, 0.3, 0.0), 14, big, 0.2);
                }

                quake(s, 0.7F * big);
            }
        }
    }

    private static void rise(Vec3 foot, float w, float tall, int life, LuffyFX.Tone c) {
        CineFX.add(life, (b, t) -> {
            float a = Mth.clamp(((float)life - t) / ((float)life * 0.7F), 0.0F, 1.0F);
            float up = IchigoFX.ease(t / 5.0F);

            for (int s = 0; s < 4; s++) {
                Vec3 l = null;

                for (int i = 0; i <= 30; i++) {
                    double u = (double)i / 30.0;
                    double an = u * 7.0 + (double)t * 0.9 + (double)s * Math.PI / 2.0;
                    double r = (double)w * (0.35 + 1.1 * u);
                    Vec3 q = foot.add(Math.cos(an) * r, (double)tall * u * (double)up, Math.sin(an) * r);
                    float v = a * (float)Math.sin(Math.PI * Math.min(1.0, u + 0.06));
                    if (l != null) {
                        b.ribbon(CineFX.STREAK, l, q, 0.3F * w, 0.3F * w, s % 2 == 0 ? c.air : c.glow, v * 0.6F, v * 0.6F);
                        b.ribbon(CineFX.STREAK, l, q, 0.09F * w, 0.09F * w, 16777215, v, v);
                    }

                    l = q;
                }
            }

            for (int i = 0; i < 3; i++) {
                float u = (t * 0.09F + (float)i / 3.0F) % 1.0F;
                b.disc(CineFX.RING, foot.add(0.0, (double)(tall * u * up), 0.0), UP, w * (0.8F + 1.6F * u), 0.0F, 16777215, a * (1.0F - u));
            }
        });
    }

    private static void end(Strike.S s, LuffyFX.Track k, int t, float big, LuffyFX.Tone c, int limb) {
        int f = s.f;
        boolean storm = f == 50 || f == 52 || f == 54;
        if (t == 1) {
            stance(s, c, 1.5F);
            if (!s.own) {
                CineFX.flash(s.p(0.0, 1.1, 0.0), 1.3F, LuffyView.ink(f), 7);
            }
        }

        if (t == 3 && f != 56) {
            swell(s.e, Math.max(0, limb), storm ? 8 : 18, 1.5F * big, c);
        }

        if (t >= 4 && t <= 20 && t % 4 == 0 && s.e.onGround()) {
            gust(s.at.add(0.0, 0.08, 0.0), UP, 2.0F + (float)t * 0.12F * big, 9, 16777215, c.glow);
            dust(s.at, 6, 1.1F * big, 0.14);
            if (c.haki) {
                crackle(!s.own && k.fresh() && limb >= 0 ? k.at(limb) : s.p(0.5, 1.6, 0.0), 0.8F * big + (float)t * 0.03F, 4, 6, c);
            }

            quake(s, 0.1F + (float)t * 0.012F);
        }

        if (c.steam && t < 22 && t % 2 == 0) {
            steam(s.p(0.0, 0.9, 0.0), 4, 0.55F, c);
        }

        if (c.cloud && t < 22 && t % 3 == 0) {
            clouds(s.p(0.0, 0.3, 0.0), 6, 0.9F * big, 0.1);
        }

        if (storm && t >= 11 && t <= 23) {
            storm(s, k, t, big, c, true);
        }

        if (f == 57 && t >= 14 && t <= 20 && t % 3 == 2) {
            snakes(s, k, 3, 24 - t, c);
        }

        if (f == 56 && t >= 6 && t <= 22 && t % 4 == 2) {
            sway(s, 1.2F + (float)t * 0.05F, 6, c);
        }

        if (t == 24) {
            Vec3 at = land(s, k, "ultimate");
            Vec3 from = shoulder(s, Math.max(0, limb));
            Vec3 way = at.subtract(from);
            Vec3 n = way.normalize();
            Vec3 foot = new Vec3(at.x, s.at.y, at.z);
            hit(at, way, 4.2F * (big > 1.0F ? 1.15F : 1.0F), f);
            lane(from, at, 1.2F * big, 17, c, f == 55);
            CineFX.cone(at, way, 4.2F * big, LuffyView.ink(f));

            for (int i = 0; i < 3; i++) {
                gust(at.add(n.scale((double)i * 1.1)), n, (3.4F + 1.5F * (float)i) * big, 12 + 3 * i, 16777215, c.glow);
            }

            if (at.y - s.at.y < 5.0) {
                CineFX.boom(foot, 2.6F * big, LuffyView.ink(f), true, f == 59);
                Strike.gouge(foot, new Vec3(n.x, 0.0, n.z).normalize(), (double)(5.0F * big), 0.8F * big);
            }

            if (c.haki) {
                crackle(at, 3.2F * big, 9, 14, c);
            }

            if (c.cloud) {
                ripple(foot, 9.0F * big, 30, c);
                clouds(foot.add(0.0, 0.4, 0.0), 24, 1.6F * big, 0.28);
                stars(at, n, 12, 1.8F * big);
            }

            if (f == 55 || f == 51) {
                flames(at, n, 24, 0.7F * big, 0.42);
            }

            if (f == 54) {
                CineFX.ghost(s.e, List.of(s.p(-0.8, 0.0, 1.2), s.p(-0.8, 0.0, -1.2), s.p(-1.4, 0.0, 0.0)), 12, 4090879, 0.21F);
            }

            if (f == 56) {
                sway(s, 3.0F * big, 12, c);
                rise(foot, 1.3F, 6.0F, 16, c);
            }

            quake(s, 1.25F * Math.min(1.6F, big));
        }
    }

    private static void step(Strike.S s, String m, int t, LuffyFX.Tone c, float big) {
        boolean dash = m.equals("dash");
        Vec3 mid = s.p(0.0, 1.0 * tall(s.f), 0.0);
        switch (s.f) {
            case 52:
            case 57:
                if (t == 1) {
                    CineFX.vanish(mid, 1.1F, LuffyView.ink(s.f));
                    steam(s.p(0.0, 0.6, 0.0), 8, 0.4F, c);
                    gust(s.at.add(0.0, 0.08, 0.0), UP, 2.2F, 8, 16777215, c.glow);
                }

                if (t >= 2 && t <= 8) {
                    CineFX.ghost(s.e, null, 7, c.glow, 0.18F);
                }

                if (dash && t == 6) {
                    CineFX.vanish(mid, 0.8F, LuffyView.ink(s.f));
                }
                break;
            case 53:
            default:
                if (t == 1) {
                    dust(s.at, 9 * (int)Math.ceil((double)big), 1.1F * big, 0.15);
                    gust(s.at.add(0.0, 0.08, 0.0), UP, 1.9F * big, 8, 16777215, c.glow);
                }

                if (dash && t >= 2 && t <= 7) {
                    dust(s.at, 3, 0.8F, 0.06);
                    if (t % 3 == 0) {
                        gust(mid, s.way, 1.3F, 7, 16777215, c.air);
                    }
                }
                break;
            case 54:
                if (t >= 1 && t <= 8 && t % 2 == 1) {
                    CineFX.ghost(s.e, null, 9, 4090879, 0.19F);
                }

                if (t == 1) {
                    dust(s.at, 6, 1.0F, 0.12);
                }
                break;
            case 55:
            case 56:
            case 58:
            case 59:
                if (t == 1 || dash && t == 5) {
                    for (int i = 0; i < 3; i++) {
                        int j = i;
                        Vec3 at = s.at.add(0.0, 0.08, 0.0);
                        CineFX.add(
                            9 + 2 * i,
                            (b, u) -> b.disc(
                                    CineFX.RING,
                                    at.add(0.0, -0.05 * (double)j, 0.0),
                                    UP,
                                    big * (0.5F + 0.34F * u * (1.0F - (float)j * 0.2F)),
                                    0.0F,
                                    j == 1 ? c.glow : 16777215,
                                    1.0F - u / (float)(9 + 2 * j)
                                )
                        );
                    }

                    if (c.cloud) {
                        clouds(s.at.add(0.0, 0.2, 0.0), 8, 0.6F * big, 0.12);
                    } else {
                        steam(s.at.add(0.0, 0.2, 0.0), 8, 0.5F * big, c);
                    }

                    if (s.e.onGround()) {
                        dust(s.at, 8, 1.1F * big, 0.16);
                    }
                }

                if (dash && t >= 2 && t <= 8 && t % 2 == 0) {
                    gust(mid, s.way, 1.5F * big, 7, 16777215, c.glow);
                    CineFX.ghost(s.e, null, 6, c.glow, 0.13F);
                }
        }

        if (dash && t >= 1 && t <= 7 && !s.own) {
            for (int i = 0; i < CineFX.amount(4.0); i++) {
                CineFX.spark(
                    mid.add(CineFX.ball().scale(0.75 * (double)big)), s.way.scale(-0.4), 0.045F, 10.0F, 6, i % 2 == 0 ? 16777215 : c.air, 0.0F
                );
            }
        }
    }

    private static void change(Strike.S s, int t, LuffyFX.Tone c, float big) {
        Vec3 foot = s.at.add(0.0, 0.08, 0.0);
        Vec3 mid = s.p(0.0, 1.1, 0.0);
        if (t == 2) {
            stance(s, c, 1.2F);
        }

        if (s.f != 52 && s.f != 55 && s.f != 56 && s.f != 57) {
            if (c.cloud) {
                if (t >= 4 && t <= 30 && t % 5 == 0) {
                    ripple(s.at, 1.6F + (float)t * 0.1F, 14, c);
                    clouds(s.p(0.0, 0.3, 0.0), 7, 0.8F, 0.1);
                }
            } else if (t >= 5 && t <= 30 && t % 5 == 0) {
                gust(foot, UP, 1.4F + (float)t * 0.06F, 10, 16777215, c.glow);
                dust(s.at, 5, 1.0F, 0.12);
                if (c.haki) {
                    crackle(mid, 1.2F, 3, 6, c);
                }
            }
        } else if (t == 6 || t == 12 || t == 17 || t == 21 || t == 25 || t == 28) {
            float p = 0.6F + (float)t * 0.035F;
            gust(mid, UP, 1.6F * p, 8, 16777215, c.glow);
            gust(foot, UP, 2.4F * p, 10, 16777215, c.glow);
            steam(s.p(0.0, 0.9, 0.0), 4 + t / 4, 0.55F, c);
            if (t > 14 && c.haki) {
                crackle(mid, 1.0F + p, 4, 6, c);
            }

            quake(s, 0.12F * p);
        }

        if (t == 32) {
            hit(mid, UP, 3.2F * (big > 1.0F ? 1.2F : 1.0F), s.f);
            rise(s.at, 1.2F * big, 6.0F * big, 20, c);
            if (c.cloud) {
                ripple(s.at, 8.0F * big, 30, c);
                clouds(s.p(0.0, 0.4, 0.0), 26, 1.4F * big, 0.26);
                stars(mid, UP, 12, 1.6F * big);
            }

            if (c.steam) {
                steam(mid, 26, 0.9F * big, c);
            }

            if (c.haki) {
                crackle(mid, 3.0F * big, 8, 13, c);
            }

            if (s.f == 54) {
                CineFX.ghost(s.e, List.of(s.p(0.0, 0.0, 1.4), s.p(0.0, 0.0, -1.4), s.p(1.4, 0.0, 0.0), s.p(-1.4, 0.0, 0.0)), 14, 4090879, 0.21F);
            }
        }
    }

    static {
        for (int i = 0; i < LIMB.length; i++) {
            INDEX.put(LIMB[i], i);
        }

        TRACKS = new WeakHashMap<>();
        VIEW = new Matrix4f();
        pull = new float[4];
        swing = new Matrix4f[]{new Matrix4f(), new Matrix4f(), new Matrix4f(), new Matrix4f()};
        swung = new boolean[4];
        TONES = new LuffyFX.Tone[]{
            new LuffyFX.Tone(15660280, 12573938, 16777215, 14921346, 14921346, false, false, false),
            new LuffyFX.Tone(15262438, 16726568, 16767432, 14921346, 1512220, true, false, false),
            new LuffyFX.Tone(16767184, 16743558, 16777215, 15704202, 15902868, false, false, true),
            new LuffyFX.Tone(16051430, 16758688, 16777215, 14921346, 14921346, false, false, false),
            new LuffyFX.Tone(12176370, 4881663, 14477567, 5992360, 5005210, false, false, false),
            new LuffyFX.Tone(16765122, 16728870, 16771542, 8265500, 1512220, true, false, true),
            new LuffyFX.Tone(16109504, 15885372, 16770258, 9054752, 1512220, true, false, true),
            new LuffyFX.Tone(16762074, 16723822, 16770800, 8002094, 1512220, true, false, true),
            new LuffyFX.Tone(16777215, 7331071, 16777215, 16052726, 16777215, false, true, false),
            new LuffyFX.Tone(16777215, 14384127, 16777215, 16052726, 1512220, true, true, false)
        };
        LIVE = new WeakHashMap<>();
        SPAN = new double[]{9.5, 9.5, 9.5, 9.5, 9.5, 9.5, 9.5, 14.0, 9.5, 13.0};
    }

    static record Tone(int air, int glow, int core, int arm, int fist, boolean haki, boolean cloud, boolean steam) {
    }

    static final class Track {
        final Vec3[][] tip = new Vec3[4][28];
        final float[] when = new float[28];
        final Vec3[] root = new Vec3[4];
        final Vec3[] knee = new Vec3[4];
        final float[] thick = new float[]{0.12F, 0.12F, 0.12F, 0.12F};
        final float[] far = new float[4];
        int n;
        int form = 50;
        float now = -100.0F;
        String move = "";
        long shown = -1000L;
        Vec3 aim;
        int prey = -1;
        double range;

        Track() {
        }

        Vec3 at(int limb) {
            return this.n == 0 ? null : this.tip[limb][(this.n - 1) % 28];
        }

        boolean fresh() {
            return LuffyFX.MC.level != null && LuffyFX.MC.level.getGameTime() - this.shown < 3L;
        }
    }
}
