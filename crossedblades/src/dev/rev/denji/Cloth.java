package dev.rev.denji;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;

/**
 * V34: hair, skirts, sashes, wraps and the four silks answer to real motion (speed, stops, turns, falls and the flips of
 * the clip itself) through damped springs. Added on top of the clips; every bone has its own stiffness, limits and phase.
 */
final class Cloth {
    private static final Map<String, Part> PARTS = new HashMap<>();
    private final Map<String, float[]> state = new HashMap<>();
    private Vec3 was;
    private Vec3 speed = Vec3.ZERO;
    private Vec3 push = Vec3.ZERO;
    private float yaw;
    private float spin;
    private float time = -100.0F;
    private float step;
    private float leanX;
    private float leanZ;
    private float leanXv;
    private float leanZv;
    private final Quaternionf last = new Quaternionf();
    private final Vector3f whirl = new Vector3f();
    private boolean ready;
    private float dip;
    private float dipV;
    private float swing;
    private float swingV;
    private float open;

    /** once a frame, before the bones are posed: how the body really moves, seen from the model */
    void feel(LivingEntity e, float time, float partial, float yaw) {
        Vec3 at = e.getPosition(partial);
        float dt = time - this.time;
        this.time = time;
        if (this.was == null || dt <= 0.0F || dt > 6.0F || at.distanceToSqr(this.was) > 16.0) {
            if (dt != 0.0F) {
                this.was = at;
                this.yaw = yaw;
                this.speed = Vec3.ZERO;
                this.push = Vec3.ZERO;
                this.spin = 0.0F;
                this.ready = false;
                if (dt < 0.0F || dt > 6.0F) {
                    this.state.clear();
                }
            }
            this.step = 0.0F;
            return;
        }
        Vec3 v = at.subtract(this.was).scale(1.0 / dt);
        this.was = at;
        double r = Math.toRadians(yaw);
        // x = right, y = up, z = back
        Vec3 f = new Vec3(-Math.sin(r), 0.0, Math.cos(r));
        Vec3 s = new Vec3(-f.z, 0.0, f.x);
        Vec3 m = new Vec3(v.dot(s), v.y, -v.dot(f));
        float k = 1.0F - (float)Math.exp(-dt / 0.9F);
        Vec3 n = this.speed.lerp(m, k);
        Vec3 a = n.subtract(this.speed).scale(1.0 / dt);
        this.push = this.push.lerp(a, 1.0F - (float)Math.exp(-dt / 0.6F));
        this.speed = n;
        float w = -Mth.wrapDegrees(yaw - this.yaw) * Mth.DEG_TO_RAD / dt;
        this.yaw = yaw;
        this.spin = Mth.lerp(k, this.spin, Mth.clamp(w, -0.9F, 0.9F));
        this.step = dt;
    }

    private static void turn(Quaternionf q, CoreGeoBone b) {
        if (b != null) {
            q.rotateZ(b.getRotZ()).rotateY(b.getRotY()).rotateX(b.getRotX());
        }
    }

    void apply(Collection<? extends CoreGeoBone> bones, float size, boolean acting) {
        Map<String, CoreGeoBone> by = new HashMap<>();
        for (CoreGeoBone b : bones) {
            by.put(b.getName(), b);
        }
        float dt = Math.min(this.step, 3.0F);
        this.lean(by, dt, acting);
        this.weigh(by, dt, acting);
        Quaternionf hips = new Quaternionf();
        turn(hips, by.get("root"));
        turn(hips, by.get("hips"));
        Quaternionf body = new Quaternionf(hips);
        turn(body, by.get("body"));
        Quaternionf head = new Quaternionf(body);
        turn(head, by.get("neck"));
        turn(head, by.get("head"));
        if (dt > 0.0F) {
            if (this.ready) {
                Quaternionf d = new Quaternionf(body).mul(new Quaternionf(this.last).invert());
                float sign = d.w < 0.0F ? -1.0F : 1.0F;
                Vector3f o = new Vector3f(d.x, d.y, d.z).mul(2.0F * sign / dt);
                if (o.length() > 1.3F) {
                    o.normalize(1.3F);
                }
                this.whirl.lerp(o, 1.0F - (float)Math.exp(-dt / 0.7F));
            } else {
                this.whirl.zero();
            }
            this.last.set(body);
            this.ready = true;
        }
        Vector3f w = new Vector3f(this.whirl).add(0.0F, this.spin, 0.0F);
        Quaternionf ih = hips.invert(new Quaternionf());
        Quaternionf ib = body.invert(new Quaternionf());
        Quaternionf in = head.invert(new Quaternionf());
        Vector3f down = new Vector3f(0.0F, -1.0F, 0.0F);
        for (Map.Entry<String, Part> x : PARTS.entrySet()) {
            Part p = x.getValue();
            CoreGeoBone b = by.get(x.getKey());
            if (b == null) {
                continue;
            }
            Quaternionf frame = p.on == 0 ? ih : (p.on == 1 ? ib : in);
            // arm from the hips to the middle of this piece, in blocks
            Vector3f arm = new Vector3f(b.getPivotX(), b.getPivotY() - 16.0F, b.getPivotZ()).div(16.0F).add(new Vector3f(p.dir).mul(p.long_));
            Vector3f at = frame.invert(new Quaternionf()).transform(new Vector3f(arm));
            Vector3f v = new Vector3f(w).cross(at).add((float)this.speed.x, (float)this.speed.y, (float)this.speed.z);
            Vector3f out = new Vector3f(w).cross(at).cross(w); // centrifugal
            Vector3f f = new Vector3f(v).mul(-p.drag * (1.0F + 0.5F * Math.min(1.5F, v.length())));
            f.add(new Vector3f((float)this.push.x, (float)this.push.y, (float)this.push.z).mul(-p.mass));
            f.add(out.mul(p.mass * 0.9F));
            float gust = p.air * (0.4F + Math.min(1.0F, v.length() * 1.6F));
            f.add(
                gust * Mth.sin(this.time * p.beat + p.phase),
                0.0F,
                gust * (0.6F + Mth.sin(this.time * p.beat * 0.73F + p.phase * 1.9F))
            );
            Vector3f g = new Vector3f(down).mul(p.weight);
            frame.transform(f);
            Vector3f sag = frame.transform(new Vector3f(g)).sub(g);
            f.add(sag);
            Vector3f t = new Vector3f(p.dir).cross(f);
            float[] s = this.state.computeIfAbsent(x.getKey(), k -> new float[6]);
            for (float left = dt; left > 0.0F; left -= 0.4F) {
                float h = Math.min(0.4F, left);
                spring(s, 0, t.x, p, h);
                spring(s, 1, t.y * 0.6F, p, h);
                spring(s, 2, t.z, p, h);
            }
            s[0] = limit(s, 0, p.minX, p.maxX);
            s[1] = limit(s, 1, -p.maxY, p.maxY);
            s[2] = limit(s, 2, p.minZ, p.maxZ);
            b.updateRotation(b.getRotX() + s[0], b.getRotY() + s[1], b.getRotZ() + s[2]);
            b.resetStateChanges();
        }
    }

    private static void spring(float[] s, int i, float to, Part p, float h) {
        s[i + 3] += (p.stiff * (to - s[i]) - p.damp * s[i + 3]) * h;
        s[i] += s[i + 3] * h;
    }

    private static float limit(float[] s, int i, float lo, float hi) {
        if (s[i] < lo) {
            s[i + 3] = Math.max(0.0F, s[i + 3]);
            return lo;
        } else if (s[i] > hi) {
            s[i + 3] = Math.min(0.0F, s[i + 3]);
            return hi;
        } else {
            return s[i];
        }
    }

    /** weight: the torso leans into a start, a brake, a turn or a knock, in the direction it really came from */
    private void lean(Map<String, CoreGeoBone> by, float dt, boolean acting) {
        CoreGeoBone b = by.get("body");
        if (b == null) {
            return;
        }
        float power = acting ? 0.35F : 1.0F;
        float x = Mth.clamp((float)this.push.z * 1.5F, -0.30F, 0.30F) * power;
        float z = Mth.clamp((float)(-this.push.x * 1.4F) + this.spin * (float)Math.min(0.5, this.speed.horizontalDistance()) * 0.9F, -0.26F, 0.26F) * power;
        for (float left = dt; left > 0.0F; left -= 0.4F) {
            float h = Math.min(0.4F, left);
            this.leanXv += (0.28F * (x - this.leanX) - 0.62F * this.leanXv) * h;
            this.leanX += this.leanXv * h;
            this.leanZv += (0.28F * (z - this.leanZ) - 0.62F * this.leanZv) * h;
            this.leanZ += this.leanZv * h;
        }
        b.updateRotation(b.getRotX() + this.leanX, b.getRotY(), b.getRotZ() + this.leanZ);
        b.resetStateChanges();
        CoreGeoBone n = by.get("head");
        if (n != null) {
            n.updateRotation(n.getRotX() - this.leanX * 0.7F, n.getRotY(), n.getRotZ() - this.leanZ * 0.7F);
            n.resetStateChanges();
        }
    }

    /** knees take the landing, arms arrive after the body and open while it falls; silent during attacks, so contacts keep their place */
    private void weigh(Map<String, CoreGeoBone> by, float dt, boolean acting) {
        float down = acting ? 0.0F : Mth.clamp((float)this.push.y * 9.0F, 0.0F, 1.7F);
        float back = acting ? 0.0F : Mth.clamp((float)this.push.z * 2.2F, -0.32F, 0.32F);
        float fall = acting ? 0.0F : Mth.clamp((float)(-this.speed.y - 0.25) * 0.6F, 0.0F, 0.45F);
        for (float left = dt; left > 0.0F; left -= 0.4F) {
            float h = Math.min(0.4F, left);
            this.dipV += (0.42F * (down - this.dip) - 0.78F * this.dipV) * h;
            this.dip = Math.max(0.0F, this.dip + this.dipV * h);
            this.swingV += (0.17F * (back - this.swing) - 0.42F * this.swingV) * h;
            this.swing += this.swingV * h;
            this.open += (fall - this.open) * 0.22F * h;
        }
        // the feet stay where they are: what the hips lose, thigh and shin fold away. Not while rising, there is no floor then
        CoreGeoBone hips = by.get("hips");
        if (hips != null && this.dip > 0.02F && this.speed.y < 0.12) {
            float bend = (float)Math.acos(1.0F - Math.min(2.2F, this.dip) / 13.3F);
            hips.updatePosition(hips.getPosX(), hips.getPosY() - Math.min(2.2F, this.dip), hips.getPosZ());
            hips.resetStateChanges();
            for (String s : new String[]{"right", "left"}) {
                add(by.get(s + "Leg"), bend, 0.0F);
                add(by.get(s + "Shin"), -2.0F * bend, 0.0F);
                add(by.get(s + "Foot"), bend, 0.0F);
            }
        }
        for (String s : new String[]{"right", "left"}) {
            CoreGeoBone a = by.get(s + "Arm");
            if (a != null) {
                float side = a.getPivotX() > 0.0F ? 1.0F : -1.0F;
                add(a, this.swing, side * this.open - this.leanZ * 0.5F);
                add(by.get(s + "Forearm"), Math.abs(this.swing) * 0.5F, 0.0F);
            }
        }
    }

    private static void add(CoreGeoBone b, float x, float z) {
        if (b != null) {
            b.updateRotation(b.getRotX() + x, b.getRotY(), b.getRotZ() + z);
            b.resetStateChanges();
        }
    }

    private static Part put(String name, int on, double x, double y, double z, double stiff, double damp, double drag, double mass) {
        Part p = new Part();
        p.on = on;
        p.dir = new Vector3f((float)x, (float)y, (float)z).normalize();
        p.stiff = (float)stiff;
        p.damp = (float)damp;
        p.drag = (float)drag;
        p.mass = (float)mass;
        p.phase = PARTS.size() * 1.37F;
        p.beat = 0.21F + 0.017F * (PARTS.size() % 7);
        PARTS.put(name, p);
        return p;
    }

    static {
        // hips: panels may only swing away from the legs
        put("skirtBack", 0, 0, -1, .32, .30, .42, 1.5, .9).x(-1.15, .06).z(-.35, .35).of(.5, .5);
        put("skirtFront", 0, 0, -1, -.26, .34, .5, 1.2, .8).x(-.06, .85).z(-.3, .3).of(.5, .5);
        put("skirtRight", 0, .3, -1, .08, .32, .46, 1.3, .85).x(-.75, .3).z(-.05, .8).of(.5, .5);
        put("skirtLeft", 0, -.3, -1, .08, .32, .46, 1.3, .85).x(-.75, .3).z(-.8, .05).of(.5, .5);
        put("sash", 0, 0, -1, -.1, .26, .3, 1.0, 1.0).x(-.25, .7).z(-.5, .5).of(.4, .45);
        put("rightBelt", 0, .15, -1, -.05, .2, .22, 1.5, 1.4).x(-.5, .9).z(-.7, .9).of(.35, .4);
        put("leftBelt", 0, -.15, -1, -.05, .23, .26, 1.35, 1.2).x(-.5, .9).z(-.9, .7).of(.35, .4);
        put("sheath", 0, 0, -.6, .6, .4, .5, .35, .5).x(-.3, .2).z(-.2, .2).of(.3, .2);
        put("sash1", 0, .3, -1, .1, .24, .3, 1.35, 1.2).x(-.95, .35).z(-.12, .95).of(.4, .4);
        put("sash2", 0, .3, -1, .1, .16, .2, 1.7, 1.5).x(-1.0, .5).z(-.3, .9).of(.3, .3);
        // torso
        put("scarf", 1, 0, -.75, .55, .28, .34, 1.1, .8).x(-.8, .08).z(-.35, .35).of(.4, .35);
        put("cloak", 1, 0, -1, .3, .2, .27, 1.55, 1.2).x(-1.2, .1).z(-.5, .5).of(.7, .5);
        put("rightWing", 1, .8, .1, .5, .3, .36, .7, .6).x(-.3, .3).z(-.35, .3).of(.4, .1);
        put("leftWing", 1, -.8, .1, .5, .3, .36, .7, .6).x(-.3, .3).z(-.3, .35).of(.4, .1);
        // head: short hair is stiff, the long tail is not
        put("fringe", 2, 0, -.7, -.6, .5, .62, .42, .32).x(-.16, .3).z(-.16, .16).of(.15, .1);
        put("crown", 2, 0, .8, .5, .5, .6, .4, .3).x(-.2, .24).z(-.16, .16).of(.15, .08);
        put("mane", 2, 0, -.6, .8, .38, .48, .75, .5).x(-.5, .16).z(-.24, .24).of(.25, .18);
        put("tail", 2, 0, -.95, .35, .2, .24, 1.3, 1.0).x(-1.2, .18).z(-.6, .6).of(.45, .4);
        // four silks: every link is softer and later than the one before it, no two bands alike
        String[] band = {"silkR0_", "silkR1_", "silkL0_", "silkL1_"};
        for (int b = 0; b < 4; b++) {
            for (int i = 0; i < 6; i++) {
                double s = b < 2 ? 1 : -1;
                Part p = put(band[b] + i, 1, s * .8, b % 2 == 0 ? .3 : 0, .5, .24 - i * .026 - b * .006, .3 - i * .022 + b * .008, .34 + i * .07 + b * .02, .32 + i * .07);
                p.x(-.34, .3).z(-.42, .42).of(.45, .16);
                p.air = .05F + .012F * i;
                p.beat = .13F + .021F * b;
                p.phase = b * 2.3F - i * (.62F + .06F * b);
                p.maxY = .42F;
            }
        }
    }

    private static final class Part {
        int on;
        Vector3f dir;
        float stiff;
        float damp;
        float drag;
        float mass;
        float long_ = 0.4F;
        float weight = 0.35F;
        float air = 0.03F;
        float beat;
        float phase;
        float minX = -0.5F;
        float maxX = 0.5F;
        float minZ = -0.5F;
        float maxZ = 0.5F;
        float maxY = 0.2F;

        Part x(double lo, double hi) {
            this.minX = (float)lo;
            this.maxX = (float)hi;
            return this;
        }

        Part z(double lo, double hi) {
            this.minZ = (float)lo;
            this.maxZ = (float)hi;
            return this;
        }

        Part of(double long_, double weight) {
            this.long_ = (float)long_;
            this.weight = (float)weight;
            return this;
        }
    }
}
