package com.krolasyon.golazo.client;

import com.krolasyon.golazo.net.Net;
import com.krolasyon.golazo.sim.Match;
import com.krolasyon.golazo.sim.Pitch;
import com.krolasyon.golazo.world.PitchEntity;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;

/** The broadcast: where the camera is, and what the player's keys mean while they are on the pitch. */
public final class Director {
    public enum View { TELE, NEAR, PRO }
    static View view = View.TELE;
    private static Marker eye;
    static PitchView v;
    private static double fx, fz, fx0, fz0, tx, tz;
    private static double px, py, pz, lx, ly, lz, fov = 28;
    private static boolean cut = true; private static int shot = -1; private static long last;
    static final int[] charge = new int[4];
    static final float[] shown = new float[1];
    private static float yaw;

    private Director() {}

    static boolean active() { return v != null && v.on() && v.me >= 0 && eye != null; }
    static boolean playing() { Minecraft mc = Minecraft.getInstance(); return active() && mc.screen == null; }
    static float zoom() { return active() ? (float) (Math.tan(Math.toRadians(fov / 2)) / Math.tan(Math.toRadians(35))) : 1; }
    static double fov() { return fov; }

    static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) { v = null; eye = null; return; }
        PitchView now = null;
        for (var e : mc.level.entitiesForRendering()) if (e instanceof PitchEntity p) { PitchView w = PitchView.of(p); if (!mc.isPaused()) w.tick(); if (w.on() && w.me >= 0) now = w; }
        if (now != v) { v = now; cut = true; }
        if (v == null) {
            if (eye != null) { if (mc.getCameraEntity() == eye) mc.setCameraEntity(mc.player); eye = null; }
            return;
        }
        if (eye == null || eye.level() != mc.level) { eye = new Marker(EntityType.MARKER, mc.level); cut = true; }
        if (mc.getCameraEntity() != eye) mc.setCameraEntity(eye);
        follow();
        if (!mc.isPaused()) keys(mc);
    }

    private static void follow() {
        Playback p = v.live;
        fx0 = fx; fz0 = fz;
        double bx = p.b.bx, bz = p.b.bz;
        // look a little ahead of the ball, and never far past the ends
        double vx = Mth.clamp((p.b.bx - p.a.bx) * 20, -14, 14);
        tx = Mth.clamp(bx + vx * .35, -37, 37); tz = Mth.clamp(bz, -30, 32);
        fx += (tx - fx) * .11; fz += (tz - fz) * .09;
        if (cut || !(Math.abs(tx - fx) <= 40)) { fx = fx0 = tx; fz = fz0 = tz; }
    }

    /** called before every frame */
    static void frame(float pt) {
        if (!active() || v.live.a == null) return;
        Vec3 o = v.pitch.position();
        double x = Mth.lerp(pt, fx0, fx), z = Mth.lerp(pt, fz0, fz), wx, wy, wz, ax, ay, az, f;
        int s;
        if (v.replaying) {
            float t = v.partial(pt); Playback p = v.replay;
            double g = Math.signum(v.live.b.bx == 0 ? 1 : v.goalSide == (v.state.getInt("half") == 1 ? 0 : 1) ? 1 : -1), bx = p.bx(t), by = p.by(t), bz = p.bz(t);
            s = 20 + v.angle;
            switch (v.angle) {
                case 0 -> { wx = g * 57; wy = 3.4; wz = 7; ax = bx; ay = by * .6 + .5; az = bz; f = 38; }          // behind the goal
                case 1 -> { wx = bx * .5 + g * 14; wy = 1.7; wz = 34.5; ax = bx; ay = by * .5 + .8; az = bz; f = 24; } // touchline, grass level
                default -> { wx = bx - g * 9; wy = 4.2; wz = bz + 4.5; ax = bx + g * 5; ay = by * .6 + .3; az = bz * .8; f = 50; } // on the shooter's shoulder
            }
        } else if (v.afterGoal()) {
            Playback p = v.live; int i = Math.max(0, v.scorer);
            if (i / 11 != v.goalSide) i = v.goalSide * 11 + 9;
            double a = v.phaseAge * .012 + pt * .012 + i;
            // from infield, so that the crowd is behind the players
            double c = p.x(i, pt), q = p.z(i, pt), d = 7.5;
            wx = c - Math.signum(c) * d * .75 + Math.cos(a) * 1.5; wz = q - Math.signum(q) * d * .75; wy = 2.0; ax = c; ay = 1.15; az = q; f = 44; s = 10;
        } else if (v.phase == Match.Phase.HALFTIME || v.phase == Match.Phase.FULLTIME && v.phaseAge > 60) {
            double a = (v.phaseAge + pt) * .004 + 1.2;
            wx = Math.cos(a) * 46; wz = Math.sin(a) * 30; wy = 17; ax = 0; ay = 1; az = 0; f = 56; s = 11;
        } else if (v.phase == Match.Phase.KICKOFF && v.phaseAge < 26 && v.clock() == 0) {
            double a = (v.phaseAge + pt) / 26; wx = 9 - a * 2; wy = 2.4; wz = 13 - a * 2; ax = 0; ay = 1; az = 0; f = 46; s = 12;
        } else if (view == View.PRO && v.me < 22) {
            Playback p = v.live; int i = v.me;
            double d = (v.me < 11) == (v.state.getInt("half") == 1) ? 1 : -1;
            wx = p.x(i, pt) - d * 6.5; wz = p.z(i, pt) + (p.z(i, pt) * -.03); wy = 3.4; ax = p.x(i, pt) + d * 7; ay = .6; az = p.z(i, pt) * .93 + (z - p.z(i, pt)) * .2; f = 58; s = 2;
        } else {
            boolean near = view != View.TELE;
            wx = x * .93; wy = near ? 14 : 18.5; wz = 53; ax = x; ay = 0; az = z * .52 - 1.5; f = near ? 22 : 28.5; s = near ? 1 : 0;
        }
        if (autoEye != null) { wx = autoEye[0]; wy = autoEye[1]; wz = autoEye[2]; ax = autoEye[3]; ay = autoEye[4]; az = autoEye[5]; f = autoEye[6]; s = 1; }
        if (!Double.isFinite(wx + wy + wz + ax + ay + az)) return; // vanilla's culling never ends on a camera that is nowhere
        long t = System.nanoTime(); double dt = Math.min(.1, (t - last) / 1e9); last = t;
        // cuts between shots, smooth inside them
        boolean jump = cut || s != shot;
        double k = jump || s <= 1 ? 1 : 1 - Math.exp(-dt * (s == 2 ? 9 : s >= 20 ? 16 : 7));
        cut = false; shot = s;
        px += (wx - px) * k; py += (wy - py) * k; pz += (wz - pz) * k; lx += (ax - lx) * k; ly += (ay - ly) * k; lz += (az - lz) * k; fov = f;
        double dx = lx - px, dy = ly - py, dz = lz - pz;
        yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        eye.setPos(o.x + px, o.y + py, o.z + pz);
        eye.xo = eye.xOld = eye.getX(); eye.yo = eye.yOld = eye.getY(); eye.zo = eye.zOld = eye.getZ();
        eye.setYRot(yaw); eye.setXRot(pitch); eye.yRotO = yaw; eye.xRotO = pitch;
    }

    // ------------------------------------------------------------------ keys

    private static final boolean[] was = new boolean[4];
    static int autoX, autoZ; static boolean autoSprint; static int autoBtn = -1; static float autoPow;

    /** the way of striking the ball chosen with the number keys or the wheel */
    static int style; static final int STYLES = com.krolasyon.golazo.sim.Footballer.Kick.STYLES;
    static boolean autoFinesse; static double[] autoEye;
    static void wheel(double d) { style = Math.floorMod(style + (d > 0 ? -1 : 1), STYLES); }

    private static void keys(Minecraft mc) {
        LocalPlayer me = mc.player;
        // the hands of the block world have the day off
        KeyMapping[] mute = {mc.options.keyInventory, mc.options.keyDrop, mc.options.keySwapOffhand, mc.options.keyAttack, mc.options.keyUse, mc.options.keyPickItem, mc.options.keyAdvancements, mc.options.keyTogglePerspective};
        for (KeyMapping k : mute) while (k.consumeClick()) { }
        for (int i = 0; i < 9; i++) while (mc.options.keyHotbarSlots[i].consumeClick()) if (i < STYLES && mc.screen == null) style = i;
        if (mc.screen != null) { for (int i = 0; i < 4; i++) { was[i] = false; charge[i] = 0; } Net.CH.sendToServer(new Net.Input(0, 0, false, false)); while (Keys.CAMERA.consumeClick() || Keys.SWITCH.consumeClick() || Keys.SKILL.consumeClick()) { } return; }
        int st = Pad.styleTap(); if (st != 0) style = Math.floorMod(style + st, STYLES);
        if (Pad.cameraTap()) view = View.values()[(view.ordinal() + 1) % View.values().length];
        while (Keys.CAMERA.consumeClick()) view = View.values()[(view.ordinal() + 1) % View.values().length];
        float f = (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0) + autoZ, r = (mc.options.keyRight.isDown() ? 1 : 0) - (mc.options.keyLeft.isDown() ? 1 : 0) + autoX;
        if (f != 0 || r != 0 || Keys.PASS.isDown() || Keys.SHOOT.isDown()) Pad.inUse = false;
        else { f = -Pad.moveY(); r = Pad.moveX(); }
        double a = Math.toRadians(shot <= 2 ? view == View.PRO && v.me < 22 ? yaw : 180 : 180), sx = -Math.sin(a), sz = Math.cos(a);
        // right of the way the camera looks
        float mx = (float) (sx * f - sz * r), mz = (float) (sz * f + sx * r);
        float[] fl = Pad.trick();
        if (fl != null) {
            // the trick goes where the right stick was flicked, whatever the left one does
            Net.CH.sendToServer(new Net.Input((float) (-sx * fl[1] - sz * fl[0]), (float) (-sz * fl[1] + sx * fl[0]), false, Pad.second()));
            Net.CH.sendToServer(new Net.Button(Match.SKILL, true, 0, style));
        }
        Net.CH.sendToServer(new Net.Input(mx, mz, Keys.SPRINT.isDown() || Pad.sprint() || autoSprint, Keys.FINESSE.isDown() || Pad.finesse() || autoFinesse));
        for (int i = 0; i < 4; i++) {
            KeyMapping k = Keys.KICKS[i];
            boolean down = k.isDown() || Pad.kickDown(i), click = Pad.kickTap(i);
            while (k.consumeClick()) click = true;
            if (down && !was[i]) { Net.CH.sendToServer(new Net.Button(i, true, 0, style)); charge[i] = 1; }
            else if (down) charge[i]++;
            else if (was[i]) { Net.CH.sendToServer(new Net.Button(i, false, power(i), style)); charge[i] = 0; }
            else if (click) { Net.CH.sendToServer(new Net.Button(i, true, 0, style)); Net.CH.sendToServer(new Net.Button(i, false, .12f, style)); }
            was[i] = down;
        }
        if (autoBtn >= 0) { Net.CH.sendToServer(new Net.Button(autoBtn, true, 0, style)); if (autoBtn < 4) Net.CH.sendToServer(new Net.Button(autoBtn, false, autoPow, style)); autoBtn = -1; }
        if (Pad.switchTap()) Net.CH.sendToServer(new Net.Button(Match.SWITCH, true, 0, style));
        while (Keys.SWITCH.consumeClick()) Net.CH.sendToServer(new Net.Button(Match.SWITCH, true, 0, style));
        while (Keys.SKILL.consumeClick()) Net.CH.sendToServer(new Net.Button(Match.SKILL, true, 0, style));
    }

    static float power(int i) { return Math.min(1, charge[i] / (i == Match.SHOOT ? 17f : 14f)); }
    static float power() { float m = 0; for (int i = 0; i < 4; i++) m = Math.max(m, charge[i] == 0 ? 0 : power(i)); return m; }
}
