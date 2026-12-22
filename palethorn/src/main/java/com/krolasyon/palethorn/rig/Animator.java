package com.krolasyon.palethorn.rig;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Brings one animal to life. The blades stand on real ground: every tip is planted in the world and only moves when the
 * body has left it behind, and the limbs are solved back from the tips. Performances ({@link Clip}) are laid on top.
 * Knows nothing of the game, so tools can run it too.
 */
public final class Animator {
    public interface Ground {
        /** first solid thing between a and b; true and the point in out if there is one */
        boolean cast(double ax, double ay, double az, double bx, double by, double bz, double[] out);
    }

    public interface Steps {
        void step(int limb, double x, double y, double z, float speed);
    }

    // ---- what the animal is doing, set before every update
    public double x, y, z;
    public float bodyYaw, headYaw, headPitch;
    public boolean crouching, climbing, airborne, frenzy;
    public boolean hasAim;
    public double aimX, aimY, aimZ;
    public int action;
    public float actionTime;
    public float hurtTime = -1;
    public Steps steps;

    /** skinning matrices, 3x4 row-major per bone, model space -> animal space (feet at the origin, unrotated) */
    public final float[] skin;
    /** where animal space sits in the world */
    public final Quaternionf frame = new Quaternionf();
    public double ox, oy, oz;

    private final MeshData mesh;
    private final Ground ground;
    private final int n;
    private final Quaternionf[] wq;
    private final Vector3f[] wp;
    private final int root, chest, neck1, neck2, head, jaw, pelvis, spine1, spine2;
    private final Limb[] limbs = new Limb[4];

    private double lastTime = Double.NaN;
    private double px, py, pz;
    private float vx, vy, vz, speed;
    private float wCrouch, wClimb, wAir, wRun, look, lookP, footY, footPitch, sway;
    private float twX, twY, twZ, twToX, twToY, twToZ;
    private double twitchAt;
    private final java.util.Random rnd;
    private final float seed;
    private final float[] tmp = new float[8], eul = new float[3], rt = new float[3];
    private final double[] hit = new double[3];

    private static final class Limb {
        int upper, fore, blade, clav;
        final Vector3f s0 = new Vector3f(), e0 = new Vector3f(), w0 = new Vector3f(), t0 = new Vector3f(), dir0 = new Vector3f(), pole0 = new Vector3f();
        float l1, l2, l3;
        final Matrix3f m1 = new Matrix3f(), m2 = new Matrix3f(), m3 = new Matrix3f();
        // the tip in the world
        double fx, fy, fz, sx, sy, sz, hx, hy, hz;
        boolean stepping, grounded;
        float t, dur, lift, err, still;
        final Vector3f tip = new Vector3f();
    }

    public Animator(MeshData mesh, Ground ground, long seed) {
        this.mesh = mesh;
        this.ground = ground;
        this.rnd = new java.util.Random(seed);
        this.seed = rnd.nextFloat() * 100;
        n = mesh.bones.length;
        skin = new float[n * 12];
        wq = new Quaternionf[n];
        wp = new Vector3f[n];
        for (int i = 0; i < n; i++) { wq[i] = new Quaternionf(); wp[i] = new Vector3f(mesh.pivot[i]); }
        root = mesh.bone("root"); pelvis = mesh.bone("pelvis"); spine1 = mesh.bone("spine1"); spine2 = mesh.bone("spine2");
        chest = mesh.bone("chest"); neck1 = mesh.bone("neck1"); neck2 = mesh.bone("neck2"); head = mesh.bone("head"); jaw = mesh.bone("jaw");
        String[][] c = {{"arm_l", "fore_l", "blade_l", "tip_l", "clav_l"}, {"arm_r", "fore_r", "blade_r", "tip_r", "clav_r"},
                {"thigh_l", "shin_l", "hock_l", "htip_l", "pelvis"}, {"thigh_r", "shin_r", "hock_r", "htip_r", "pelvis"}};
        for (int i = 0; i < 4; i++) {
            Limb l = limbs[i] = new Limb();
            l.upper = mesh.bone(c[i][0]); l.fore = mesh.bone(c[i][1]); l.blade = mesh.bone(c[i][2]); l.clav = mesh.bone(c[i][4]);
            l.s0.set(mesh.pivot[l.upper]); l.e0.set(mesh.pivot[l.fore]); l.w0.set(mesh.pivot[l.blade]); l.t0.set(mesh.pivot[mesh.bone(c[i][3])]);
            l.l1 = l.s0.distance(l.e0); l.l2 = l.e0.distance(l.w0); l.l3 = l.w0.distance(l.t0);
            l.w0.sub(l.t0, l.dir0).normalize();
            Vector3f u = l.w0.sub(l.s0, new Vector3f()).normalize();
            Vector3f se = l.e0.sub(l.s0, new Vector3f());
            se.fma(-se.dot(u), u, l.pole0).normalize();
            Vector3f nn = hinge(l.s0, l.e0, l.w0);
            basis(se.normalize(), nn, l.m1);
            basis(l.w0.sub(l.e0, new Vector3f()).normalize(), nn, l.m2);
            basis(l.dir0, nn, l.m3);
        }
    }

    private static Vector3f hinge(Vector3f s, Vector3f e, Vector3f w) {
        Vector3f a = e.sub(s, new Vector3f()), b = w.sub(e, new Vector3f());
        return a.cross(b).normalize();
    }

    private static void basis(Vector3f d, Vector3f nn, Matrix3f out) {
        Vector3f m = nn.fma(-nn.dot(d), d, new Vector3f());
        if (m.lengthSquared() < 1e-6f) m.set(d.y, -d.x, 0.01f).fma(-m.dot(d), d);
        m.normalize();
        Vector3f b = d.cross(m, new Vector3f());
        out.set(d.x, d.y, d.z, m.x, m.y, m.z, b.x, b.y, b.z);
    }

    // ================================================================ every frame
    public void update(double time) {
        float dt = (float) (time - lastTime);
        boolean fresh = !(dt >= 0 && dt < 0.5f) || sq(x - px) + sq(y - py) + sq(z - pz) > 16;
        if (!fresh && dt < 1e-4f) return;          // drawn twice in one frame (shadow passes)
        lastTime = time;
        if (fresh) {
            dt = 0;
            vx = vy = vz = speed = 0;
            wCrouch = crouching ? 1 : 0; wClimb = climbing ? 1 : 0; wAir = airborne ? 1 : 0;
            look = headYaw; lookP = headPitch;
            twitchAt = time + 2;
        } else {
            float k = damp(14, dt);
            vx += ((float) ((x - px) / dt) - vx) * k;
            vy += ((float) ((y - py) / dt) - vy) * k;
            vz += ((float) ((z - pz) / dt) - vz) * k;
            speed = (float) Math.sqrt(vx * vx + vz * vz + (climbing ? vy * vy : 0));
            wCrouch += ((crouching ? 1 : 0) - wCrouch) * damp(7, dt);
            wClimb += ((climbing ? 1 : 0) - wClimb) * damp(7, dt);
            wAir += ((airborne && !climbing ? 1 : 0) - wAir) * damp(airborne ? 9 : 16, dt);
            wRun += (Math.min(1, Math.max(0, speed - 2f) / 5f) - wRun) * damp(5, dt);
            look += (headYaw - look) * damp(9, dt);
            lookP += (headPitch - lookP) * damp(9, dt);
        }
        px = x; py = y; pz = z;

        // ---- the frame: upright, or laid against a wall
        double yr = Math.toRadians(bodyYaw);
        float fwX = (float) -Math.sin(yr), fwZ = (float) Math.cos(yr);
        frame.rotationY((float) -yr).rotateX((float) Math.toRadians(-82) * wClimb);
        ox = x + fwX * 0.42 * wClimb; oy = y + 1.15 * wClimb; oz = z + fwZ * 0.42 * wClimb;

        walk(dt, fresh);
        pose((float) time, dt);
        limbs();
        write();
    }

    /** decides when each blade lifts and where it comes down */
    private void walk(float dt, boolean fresh) {
        Quaternionf inv = frame.conjugate(new Quaternionf());
        Vector3f v = inv.transform(new Vector3f(vx, vy, vz));
        float dur = clamp(0.30f - speed * 0.022f, 0.12f, 0.30f);
        float ahead = dur * 0.95f;
        Vector3f up = frame.transform(new Vector3f(0, 1, 0)), p = new Vector3f(), q = new Vector3f();
        for (int i = 0; i < 4; i++) {
            Limb l = limbs[i];
            float hx = l.t0.x * (1 + 0.10f * wCrouch) + clamp(v.x * ahead, -0.8f, 0.8f), hz = l.t0.z + clamp(v.z * ahead, -1f, 1f) + (i < 2 ? 0.50f : -0.05f) * wCrouch;
            // do not reach through walls
            float h = 0.9f - 0.3f * wCrouch;
            if (cast(p.set(0, h, 0), q.set(hx * 1.08f, h, hz * 1.08f))) {
                inv.transform(p.set((float) (hit[0] - ox), (float) (hit[1] - oy), (float) (hit[2] - oz)));
                hx = p.x * 0.88f; hz = p.z * 0.88f;
            }
            l.grounded = cast(p.set(hx, 1.35f, hz), q.set(hx, -1.7f, hz));
            if (l.grounded) {
                l.hx = hit[0]; l.hy = hit[1]; l.hz = hit[2];
            } else {
                frame.transform(p.set(hx * 0.9f, -0.35f, hz * 0.9f));
                l.hx = ox + p.x; l.hy = oy + p.y; l.hz = oz + p.z;
            }
            if (fresh || wAir > 0.6f) {
                l.fx = l.hx; l.fy = l.hy; l.fz = l.hz; l.stepping = false;
            }
            l.err = (float) Math.sqrt(sq(l.fx - l.hx) + sq(l.fy - l.hy) + sq(l.fz - l.hz));
            l.still = speed < 0.3f && l.err > 0.10f ? l.still + dt : 0;
        }
        float limit = clamp(0.20f + speed * 0.055f, 0.2f, 0.62f);
        for (int i = 0; i < 4; i++) {
            Limb l = limbs[i];
            if (l.stepping) continue;
            boolean otherPair = limbs[i ^ 1].stepping || limbs[i ^ 2].stepping;
            boolean partner = limbs[3 - i].stepping && limbs[3 - i].t < 0.35f;
            if (l.err > 1.5f || !otherPair && (l.err > limit || partner && l.err > limit * 0.45f || l.still > 0.35f + 0.12f * i)) {
                l.stepping = true;
                l.t = 0; l.still = 0;
                l.sx = l.fx; l.sy = l.fy; l.sz = l.fz;
                l.dur = dur * (0.92f + rnd.nextFloat() * 0.16f);
                l.lift = clamp(0.20f + l.err * 0.28f, 0.2f, 0.62f) * (1 - 0.35f * wCrouch);
            }
        }
        for (int i = 0; i < 4; i++) {
            Limb l = limbs[i];
            if (l.stepping) {
                l.t += dt / l.dur;
                float t = Math.min(1, l.t), s = t * t * (3 - 2 * t), a = (float) Math.sin(Math.PI * Math.pow(t, 0.8)) * l.lift;
                l.fx = l.sx + (l.hx - l.sx) * s + up.x * a;
                l.fy = l.sy + (l.hy - l.sy) * s + up.y * a;
                l.fz = l.sz + (l.hz - l.sz) * s + up.z * a;
                if (l.t >= 1) {
                    l.stepping = false;
                    if (steps != null && l.grounded && wAir < 0.3f) steps.step(i, l.fx, l.fy, l.fz, speed);
                }
            }
            inv.transform(l.tip.set((float) (l.fx - ox), (float) (l.fy - oy), (float) (l.fz - oz)));
        }
    }

    private boolean cast(Vector3f a, Vector3f b) {
        frame.transform(a);
        frame.transform(b);
        return ground.cast(ox + a.x, oy + a.y, oz + a.z, ox + b.x, oy + b.y, oz + b.z, hit);
    }

    private Clip clip;
    private float clipT, shake, jawDeg;

    /** the spine, neck and head */
    private void pose(float time, float dt) {
        clip = Clips.byId(action);
        clipT = actionTime;
        if (clip != null && clipT > clip.length) { if (clip.hold) clipT = clip.length; else clip = null; }
        boolean dead = action == 8;
        float alive = dead ? clamp(1 - clipT / 2.6f, 0, 1) : 1;
        shake = clip != null ? clip.sampleShake(clipT, tmp) : 0;
        jawDeg = clip != null ? clip.sampleJaw(clipT, tmp) : 0;

        float lf = lifted(0) + lifted(2), rf = lifted(1) + lifted(3);
        sway += ((lf - rf) - sway) * damp(12, dt);
        float front = (limbs[0].tip.y + limbs[1].tip.y) * 0.5f, hind = (limbs[2].tip.y + limbs[3].tip.y) * 0.5f;
        footY += (clamp((front + hind) * 0.5f, -0.6f, 0.6f) - footY) * damp(6, dt);
        footPitch += (clamp(hind - front, -1f, 1f) - footPitch) * damp(5, dt);
        float reach = clamp((limbs[0].tip.z - limbs[1].tip.z), -1.2f, 1.2f);

        // ---- small sudden snaps of the head
        if (time > twitchAt || twitchAt - time > 30) {
            boolean on = twToX == 0 && twToZ == 0;
            float a = frenzy ? 1.4f : 1f;
            twToX = on ? (rnd.nextFloat() - 0.6f) * 22 * a : 0;
            twToY = on ? (rnd.nextFloat() - 0.5f) * 30 * a : 0;
            twToZ = on ? (rnd.nextBoolean() ? 1 : -1) * (14 + rnd.nextFloat() * 22) * a : 0;
            twitchAt = time + (on ? 0.12 + rnd.nextFloat() * 1.3 : (frenzy ? 0.5 : 2.2) + rnd.nextFloat() * (frenzy ? 1.5 : 5));
        }
        float k = damp(26, dt) * alive;
        twX += (twToX - twX) * k; twY += (twToY - twY) * k; twZ += (twToZ - twZ) * k;

        float br = (float) Math.sin(time * (frenzy ? 5.2 : 2.1) + seed) * alive;
        float slow = (float) Math.sin(time * 0.63 + seed) * alive, slow2 = (float) Math.sin(time * 0.41 + seed * 2) * alive;
        float c = wCrouch * (1 - wAir), r = wRun * (1 - wAir) * (1 - 0.6f * wCrouch), cl = wClimb, air = wAir;
        float airPitch = clamp(-vy * 3.2f, -28, 34) * air;

        // root
        clear(rt);
        if (clip != null) clip.sampleRoot(clipT, rt);
        float bob = (lf + rf) * 0.06f;
        float ry = footY * 0.75f + bob + br * 0.012f - 1.02f * c - 0.16f * r - 0.62f * cl - 0.15f * air + rt[1] + shake * jit(time, 1) * 0.035f;
        float rx = sway * 0.05f + rt[0] + shake * jit(time, 2) * 0.03f;
        float rz = -0.34f * c - 0.10f * r + rt[2];
        wq[root].identity().rotateX(rad(footPitch * 22 + airPitch)).rotateZ(rad(-sway * 5));
        wp[root].set(rx, ry, rz);

        float hl = clamp(look, -85, 85) * alive, hp = clamp(lookP, -60, 60) * alive;
        joint(pelvis, 18 * c + 6 * r + 26 * cl - 10 * air, reach * -5 * (1 - air), sway * 4, time, 0.4f);
        joint(spine1, 14 * c + 3 * r + 10 * cl, reach * 2, sway * -2, time, 0.4f);
        joint(spine2, 20 * c + 6 * r + 14 * cl + 12 * air + br * 0.8f, reach * 4 - hl * 0.08f, sway * -2 + slow, time, 0.7f);
        joint(chest, 14 * c + 5 * r + 8 * cl + 14 * air + br * 1.6f, reach * 5 - hl * 0.10f, sway * -3 + slow2 * 1.5f, time, 1);
        joint(neck1, -34 * c - 14 * r - 26 * cl - 22 * air - br * 1.2f + hp * 0.25f + slow * 2, -hl * 0.24f - reach * 4 + slow2 * 3, 0, time, 1);
        joint(neck2, -22 * c - 6 * r - 18 * cl - 12 * air + hp * 0.25f, -hl * 0.24f + twY * 0.4f, twZ * 0.25f, time, 1);
        joint(head, -20 * c + 4 * r - 10 * cl - 6 * air + hp * 0.40f + slow2 * 3 + twX, -hl * 0.32f + slow * 3 + twY * 0.6f, twZ * 0.75f + slow * 3, time, 2.2f);
        float mouth = jawDeg + r * 9 + air * 34 + (frenzy ? 7 + br * 3 : Math.max(0, br) * 1.5f) + Math.abs(twZ) * 0.12f;
        joint(jaw, clamp(mouth, 0, 66) + shake * Math.abs(jit(time, 9)) * 7, 0, 0, time, 0);
        joint(limbs[0].clav, 0, reach * -7, sway * 3 + br * 1.4f, time, 0.5f);
        joint(limbs[1].clav, 0, reach * -7, sway * 3 - br * 1.4f, time, 0.5f);
    }

    /** one bone: the live layer, plus the clip, plus the flinch */
    private void joint(int b, float ax, float ay, float az, float time, float trem) {
        String name = mesh.bones[b];
        clear(eul);
        if (clip != null && clip.sampleBone(name, clipT, eul)) { ax += eul[0]; ay += eul[1]; az += eul[2]; }
        if (hurtTime >= 0 && hurtTime < Clips.HURT.length && Clips.HURT.sampleBone(name, hurtTime, eul)) { ax += eul[0]; ay += eul[1]; az += eul[2]; }
        if (shake > 0 && trem > 0) {
            ax += jit(time, b * 3 + 11) * shake * trem * 2.4f;
            ay += jit(time, b * 3 + 12) * shake * trem * 2.4f;
            az += jit(time, b * 3 + 13) * shake * trem * 2.4f;
        }
        int p = mesh.parent[b];
        Vector3f d = mesh.pivot[b].sub(mesh.pivot[p], new Vector3f());
        wq[p].transform(d).add(wp[p]);
        wp[b].set(d);
        wq[b].set(wq[p]).rotateY(rad(ay)).rotateX(rad(ax)).rotateZ(rad(az));
    }

    // ================================================================ limbs
    private static final float[][] AIR = {
            {0.55f, 1.95f, 2.25f, -0.10f, 0.05f, -1.4f}, {-0.55f, 1.95f, 2.25f, 0.10f, 0.05f, -1.4f},
            {0.62f, 0.55f, -2.05f, -0.15f, 0.75f, 1.15f}, {-0.62f, 0.55f, -2.05f, 0.15f, 0.75f, 1.15f}};

    private void limbs() {
        Vector3f s = new Vector3f(), f = new Vector3f(), dir = new Vector3f(), t = new Vector3f(), d2 = new Vector3f(), aim = null;
        if (hasAim) {
            aim = new Vector3f((float) (aimX - ox), (float) (aimY - oy), (float) (aimZ - oz));
            frame.conjugate(new Quaternionf()).transform(aim);
        }
        for (int i = 0; i < 4; i++) {
            Limb l = limbs[i];
            int par = l.clav;
            s.set(l.s0).sub(mesh.pivot[par]);
            wq[par].transform(s).add(wp[par]);
            f.set(l.tip);
            float w = 0;
            if (wAir > 0.01f) {
                f.lerp(t.set(AIR[i][0], AIR[i][1], AIR[i][2]), wAir);
                dir.set(AIR[i][3], AIR[i][4], AIR[i][5]).normalize();
                w = wAir;
            }
            if (clip != null && clip.sampleTip(i, clipT, tmp) && tmp[6] > 0.001f) {
                float cw = tmp[6];
                t.set(tmp[0], tmp[1], tmp[2]);
                if (aim != null && tmp[7] > 0) t.lerp(reachable(s, aim, l), tmp[7]);
                f.lerp(t, cw);
                d2.set(tmp[3], tmp[4], tmp[5]).normalize();
                if (w > 0) dir.lerp(d2, cw).normalize(); else dir.set(d2);
                w = Math.max(w, cw);
            }
            solve(l, s, f, dir, w);
        }
    }

    /** the victim, or as near to it as the arm goes; the blade runs a little past it */
    private Vector3f reachable(Vector3f s, Vector3f aim, Limb l) {
        Vector3f d = aim.sub(s, new Vector3f());
        float len = d.length(), max = (l.l1 + l.l2 + l.l3) * 0.93f;
        return d.mul(clamp(len + (action == 5 ? 0.75f : 0.25f), 0.9f, max) / Math.max(len, 1e-3f)).add(s);
    }

    private void solve(Limb l, Vector3f s, Vector3f f, Vector3f dirO, float w) {
        Vector3f toS = s.sub(f, new Vector3f());
        Quaternionf q = new Quaternionf().rotationTo(l.s0.sub(l.t0, new Vector3f()).normalize(), toS.normalize(new Vector3f()));
        Vector3f dir = q.transform(new Vector3f(l.dir0));
        if (w > 0) {
            dir.lerp(dirO, w);
            if (dir.lengthSquared() < 1e-4f) dir.set(dirO);
            dir.normalize();
        }
        Vector3f wr = new Vector3f(), u = new Vector3f(), ts = toS.normalize(new Vector3f());
        float max = (l.l1 + l.l2) * 0.985f, min = Math.abs(l.l1 - l.l2) + 0.12f, dist = 0;
        for (int k = 0; k < 14; k++) {
            dir.mul(l.l3, wr).add(f);
            wr.sub(s, u);
            dist = u.length();
            if (dist <= max) break;
            dir.lerp(ts, 0.22f).normalize();
        }
        u.div(Math.max(dist, 1e-4f));
        dist = clamp(dist, min, max);
        s.fma(dist, u, wr);
        Vector3f pole = q.transform(new Vector3f(l.pole0));
        float side = Math.signum(l.s0.x);
        float up = Math.max(wCrouch, wClimb * 0.8f);
        pole.add(0.55f * side * up, 1.1f * up, 0);
        pole.fma(-pole.dot(u), u);
        if (pole.lengthSquared() < 1e-4f) pole.set(side, 0.3f, 0).fma(-pole.dot(u), u);
        pole.normalize();
        float cos = clamp((l.l1 * l.l1 + dist * dist - l.l2 * l.l2) / (2 * l.l1 * dist), -1, 1), sin = (float) Math.sqrt(1 - cos * cos);
        Vector3f e = s.fma(l.l1 * cos, u, new Vector3f()).fma(l.l1 * sin, pole);
        Vector3f nn = hinge(s, e, wr);
        place(l.upper, l.m1, e.sub(s, new Vector3f()).normalize(), nn, s);
        place(l.fore, l.m2, wr.sub(e, new Vector3f()).normalize(), nn, e);
        place(l.blade, l.m3, dir, nn, wr);
    }

    private void place(int b, Matrix3f rest, Vector3f d, Vector3f nn, Vector3f at) {
        Matrix3f m = new Matrix3f();
        basis(d, nn, m);
        m.mul(rest.transpose(new Matrix3f()));
        wq[b].setFromNormalized(m);
        wp[b].set(at);
    }

    private void write() {
        Matrix3f m = new Matrix3f();
        Vector3f t = new Vector3f();
        for (int b = 0; b < n; b++) {
            m.set(wq[b]);
            m.transform(t.set(mesh.pivot[b])).negate().add(wp[b]);
            int o = b * 12;
            skin[o] = m.m00; skin[o + 1] = m.m10; skin[o + 2] = m.m20; skin[o + 3] = t.x;
            skin[o + 4] = m.m01; skin[o + 5] = m.m11; skin[o + 6] = m.m21; skin[o + 7] = t.y;
            skin[o + 8] = m.m02; skin[o + 9] = m.m12; skin[o + 10] = m.m22; skin[o + 11] = t.z;
        }
    }

    /** the tip of a limb, in the world */
    public void tipWorld(int limb, double[] out) {
        Limb l = limbs[limb];
        Vector3f t = wq[l.blade].transform(l.t0.sub(l.w0, new Vector3f())).add(wp[l.blade]);
        frame.transform(t);
        out[0] = ox + t.x; out[1] = oy + t.y; out[2] = oz + t.z;
    }

    private float lifted(int i) { return limbs[i].stepping ? (float) Math.sin(Math.PI * Math.min(1, limbs[i].t)) : 0; }

    private float jit(float t, int ch) {
        double a = t * 41 + ch * 17.3 + seed;
        return (float) (Math.sin(a) * 0.5 + Math.sin(a * 1.73 + ch) * 0.35 + Math.sin(a * 2.91) * 0.25);
    }

    private static void clear(float[] a) { java.util.Arrays.fill(a, 0); }
    private static double sq(double v) { return v * v; }
    private static float rad(float d) { return d * 0.017453292f; }
    private static float damp(float rate, float dt) { return 1 - (float) Math.exp(-rate * dt); }
    static float clamp(float v, float a, float b) { return v < a ? a : Math.min(v, b); }
}
