package com.krolasyon.tidebell.client;

import com.krolasyon.tidebell.Tidebell;
import com.krolasyon.tidebell.entity.CameraEntity;
import com.krolasyon.tidebell.story.*;
import net.minecraft.client.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Films a cutscene: moves the camera, plays the lines, and walks the captain through the marks. */
public final class CutPlayer {
    private static Cut cut; private static int t; private static CameraEntity cam; public static float fov = 70; private static float fovO = 70; private static Cut.Shot last;
    public static boolean active() { return cut != null; }
    public static int time() { return t; }
    public static String name() { return cut == null ? "" : cut.id; }
    public static float fov(float pt) { return Mth.lerp(pt, fovO, fov); }

    public static void start(String id) { Minecraft mc = Minecraft.getInstance(); cut = Cuts.get(id); t = 0; last = null; cam = new CameraEntity(Tidebell.CAMERA.get(), mc.level); mc.options.setCameraType(CameraType.FIRST_PERSON); StoryHud.cutStart(); if (mc.screen != null) mc.setScreen(null); place(true); mc.setCameraEntity(cam); step(); }
    public static void stop() { Minecraft mc = Minecraft.getInstance(); if (cut == null) return; cut = null; cam = null; if (mc.player != null) { mc.setCameraEntity(mc.player); Mover.of(mc.player).play(mc.player, "none", mc.player.tickCount); } mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); StoryHud.cutEnd(); }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance(); if (cut == null || mc.player == null) return;
        if (mc.getCameraEntity() != cam) mc.setCameraEntity(cam);
        if (++t > cut.length) t = cut.length; step(); place(false);
    }
    private static void step() {
        LocalPlayer p = Minecraft.getInstance().player; Vec3 h = cut.heroAt(t); Cut.Mark m = cut.mark(t);
        Vec3 o = t > 0 && t != m.at() ? cut.heroAt(t - 1) : h; p.setPos(h); p.xo = p.xOld = o.x; p.yo = p.yOld = o.y; p.zo = p.zOld = o.z; p.setDeltaMovement(Vec3.ZERO); p.setSprinting(false);
        p.setYRot(m.yaw()); p.yRotO = m.yaw(); p.yBodyRot = p.yBodyRotO = m.yaw(); p.yHeadRot = p.yHeadRotO = m.yaw(); p.setXRot(0); p.xRotO = 0;
        p.walkAnimation.update(m.len() > 0 && t < m.at() + m.len() ? Math.min(1, (float) h.distanceTo(o) * 4) : 0, .5f);
        for (Cut.Say s : cut.says) if (s.at() == t) StoryHud.say(s.id(), s.who(), s.len());
        for (Cut.Cue c : cut.cues) if (c.at() == t) switch (c.op()) {
            case "anim" -> { if (c.who().equals("hero")) Mover.of(p).play(p, c.arg(), p.tickCount); }
            case "sfx" -> StoryHud.sound("sfx." + c.arg(), 1); case "music" -> Music.play(c.arg()); case "in" -> StoryHud.fade(false, c.len()); case "out" -> StoryHud.fade(true, c.len()); case "title" -> StoryHud.title(c.arg());
        }
    }
    private static void place(boolean first) {
        int i = 0; for (int k = 0; k < cut.shots.size(); k++) if (cut.shots.get(k).at() <= t) i = k;
        Cut.Shot s = cut.shots.get(i); int end = i + 1 < cut.shots.size() ? cut.shots.get(i + 1).at() : cut.length; double f = Mth.clamp((t - s.at()) / (double) Math.max(1, end - s.at()), 0, 1); f = f * f * (3 - 2 * f) * .7 + f * .3;
        Vec3 a = s.a().lerp(s.b(), f), l = s.la().lerp(s.lb(), f), d = l.subtract(a); float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())); boolean snap = s != last; last = s;
        if (snap) { cam.setPos(a); cam.xo = cam.xOld = a.x; cam.yo = cam.yOld = a.y; cam.zo = cam.zOld = a.z; cam.setYRot(yaw); cam.setXRot(pitch); cam.yRotO = yaw; cam.xRotO = pitch; fov = fovO = s.fov(); }
        else { cam.xo = cam.xOld = cam.getX(); cam.yo = cam.yOld = cam.getY(); cam.zo = cam.zOld = cam.getZ(); cam.yRotO = cam.getYRot(); cam.xRotO = cam.getXRot(); cam.setPos(a); cam.setYRot(cam.yRotO + Mth.wrapDegrees(yaw - cam.yRotO)); cam.setXRot(pitch); fovO = fov; }
    }
}
