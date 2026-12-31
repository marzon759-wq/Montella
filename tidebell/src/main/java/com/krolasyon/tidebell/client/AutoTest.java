package com.krolasyon.tidebell.client;

import com.krolasyon.tidebell.Tidebell;
import com.krolasyon.tidebell.entity.Clockwork;
import com.krolasyon.tidebell.net.Net;
import com.krolasyon.tidebell.story.Story;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.player.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import java.util.Comparator;

/** Development only. -Dtidebell.autotest=play[:step][:skip][:still] makes a world and plays the story through the real inputs. */
public final class AutoTest {
    private static final String MODE = System.getProperty("tidebell.autotest", ""); private static int t, menu, shots, stuck; private static boolean made, started; private static float fwd, side; private static boolean jump; private static double lx, lz; private static String was = "", seen = ""; private static int seenT, over, relog, wait;
    public static boolean on() { return !MODE.isEmpty(); }
    private static void shot(String n) { Minecraft mc = Minecraft.getInstance(); Screenshot.grab(mc.gameDirectory, String.format("%03d_%s.png", shots++, n), mc.getMainRenderTarget(), c -> {}); }
    static void input(Input i) { if (!on() || CutPlayer.active()) return; i.forwardImpulse = fwd; i.leftImpulse = side; i.up = fwd > 0; i.jumping = jump; }

    static void tick() {
        if (!on()) return; Minecraft mc = Minecraft.getInstance(); t++;
        if (!made) { if (mc.screen instanceof TitleScreen && ++menu > 20) { made = true; mc.options.renderDistance().set(8); mc.options.pauseOnLostFocus = false; mc.createWorldOpenFlows().createFreshLevel("t" + System.currentTimeMillis(), new LevelSettings("t", GameType.SURVIVAL, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(1, false, false), r -> r.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions()); } return; }
        if (relog == 1 && mc.player == null && mc.screen != null && t % 60 == 0) { Tidebell.LOG.info("[AUTOTEST] SCREEN {}", mc.screen.getClass().getSimpleName()); shot("screen"); if (mc.screen instanceof net.minecraft.client.gui.screens.ConfirmScreen || mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen) mc.screen.children().stream().filter(q -> q instanceof net.minecraft.client.gui.components.Button).map(q -> (net.minecraft.client.gui.components.Button) q).skip(mc.screen instanceof net.minecraft.client.gui.screens.ConfirmScreen ? 0 : 1).findFirst().ifPresent(net.minecraft.client.gui.components.Button::onPress); }
        if (mc.player == null) return; String[] m = MODE.split(":");
        if (!started) { if (mc.screen == null && ++menu > 80) { started = true; rails(); int st = m.length > 1 ? Integer.parseInt(m[1]) : 0; server(p -> Story.start(p, st)); } return; }
        if (over > 0 && !Tidebell.inSea(mc.level)) { if (++over == 60) { Tidebell.LOG.info("[AUTOTEST] BACK HOME {} mode {}", mc.level.dimension().location(), mc.gameMode.getPlayerMode()); shot("home"); server(p -> Story.start(p, 0)); } if (over < 60) return; }
        if (over >= 60 && CutPlayer.active() && ++over == 200) { shot("again"); Tidebell.LOG.info("[AUTOTEST] SECOND RUN OK"); mc.stop(); return; }
        if (MODE.contains("relog") && relog == 0 && StoryHud.fight && ++wait > 60) { relog = 1; String n = mc.getSingleplayerServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toAbsolutePath().normalize().getFileName().toString(); Tidebell.LOG.info("[AUTOTEST] RELOG {}", n); mc.level.disconnect(); mc.clearLevel(); mc.createWorldOpenFlows().loadLevel(new TitleScreen(), n); return; }
        if (!Tidebell.inSea(mc.level)) return;
        if (t % 100 == 0) server(p -> Tidebell.LOG.info("[AUTOTEST] {} pos {} {} {} hp {} fps {}", Story.debug(p), (int) p.getX(), (int) p.getY(), (int) p.getZ(), StoryHud.hp, mc.getFps()));
        if (mc.screen instanceof Screens.Choice) { if (t % 40 == 0) { shot("choice"); boolean still = MODE.contains("still"); mc.setScreen(null); Net.up("choice", d -> d.putBoolean("still", still)); } return; }
        if (mc.screen instanceof Screens.End) { if (++menu == 140) { shot("end"); Tidebell.LOG.info("[AUTOTEST] STORY FINISHED"); } if (menu == 160) { mc.setScreen(null); Net.up("leave", d -> {}); over = 1; } return; }
        if (CutPlayer.active()) { String k = CutPlayer.name() + CutPlayer.time() / 45; if (!k.equals(was) && CutPlayer.time() % 45 == 30) { was = k; shot("cut_" + CutPlayer.name() + "_" + CutPlayer.time()); } if (MODE.contains("skip") && CutPlayer.time() == 80) Net.up("skip", d -> {}); return; }
        LocalPlayer p = mc.player; fwd = side = 0; jump = false; if (StoryHud.loading) return;
        Clockwork c = StoryHud.fight ? p.level().getEntitiesOfClass(Clockwork.class, p.getBoundingBox().inflate(40), q -> q.isAlive() && q.deathTime == 0).stream().min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null) : null;
        double gx = c != null ? c.getX() : StoryHud.gx, gz = c != null ? c.getZ() : StoryHud.gz, d; if (StoryHud.goal.equals("dial") && p.getZ() < 296 + 8 && Math.abs(p.getX()) > 4) { gx = 0; gz = p.getZ() > 294 ? 292 : 295; if (Math.abs(p.getX()) > 5 && p.getZ() > 294) gx = p.getX(); } d = Math.hypot(gx - p.getX(), gz - p.getZ());
        if (c != null || StoryHud.go) {
            float y = (float) Math.toDegrees(Math.atan2(-(gx - p.getX()), gz - p.getZ())); p.setYRot(Mth.approachDegrees(p.getYRot(), y + (stuck > 30 ? (stuck / 30 % 2 == 0 ? 70 : -70) : 0), 25)); p.setXRot(12);
            if (d > (c != null ? 2.4 : 1)) { fwd = 1; p.setSprinting(true); if (Math.hypot(p.getX() - lx, p.getZ() - lz) < .05) stuck++; else if (stuck > 0 && t % 3 == 0) stuck--; jump = stuck > 5 && t % 10 < 3; } lx = p.getX(); lz = p.getZ();
        }
        if (c != null) {
            String a = Mover.of(c).playing(); boolean threat = d < 5 && (a.equals("e_slash") || a.equals("e_thrust")), fire = d < 6 && a.equals("e_smash");
            if (!a.equals(seen)) { seen = a; seenT = 0; } else seenT++;
            if (fire && seenT == 17) { side = 1; p.input.leftImpulse = 1; ClientEvents.roll(); }
            else if (a.equals("b_pulse")) jump = t % 8 < 3; else if (threat && seenT >= 8 && seenT < 18) ClientEvents.block(true); else { ClientEvents.block(false); if (d < 3.4 && t % 5 == 0) ClientEvents.ask(t % 60 == 0 ? "heavy" : "light"); if (d > 5 && t % 30 == 0) ClientEvents.ask("shoot"); if (StoryHud.hp < .4f && t % 20 == 0) ClientEvents.ask("heal"); }
        }
        if (t % 70 == 0) shot("play_" + StoryHud.goal);
    }
    /** does any camera path run through something solid, and what is the smallest step aside that frees it? */
    private static void rails() {
        for (String id : new String[]{"intro", "nil", "nil2", "wreck", "ship", "breach", "fortress", "admiral", "choice", "tide", "still"}) { int n = 0; for (var q : com.krolasyon.tidebell.story.Cuts.get(id).shots) {
            int bad = blocked(q, Vec3.ZERO); Vec3 best = null;
            if (bad > 0) for (double x = -5; x <= 5; x += .5) for (double y = -2; y <= 5; y += .5) for (double z = -5; z <= 5; z += .5) { Vec3 o = new Vec3(x, y, z); if ((best == null || o.lengthSqr() < best.lengthSqr()) && blocked(q, o) == 0) best = o; }
            if (bad > 0) Tidebell.LOG.info("[AUTOTEST] RAIL {} shot {} at {}: {} blocked, free at {}", id, n, q.at(), bad, best); n++; } }
        Tidebell.LOG.info("[AUTOTEST] RAILS CHECKED");
    }
    private static int blocked(com.krolasyon.tidebell.story.Cut.Shot q, Vec3 o) {
        var map = com.krolasyon.tidebell.world.SeaMap.get(); int bad = 0;
        for (int i = 0; i <= 60; i++) { Vec3 v = q.a().lerp(q.b(), i / 60.0).add(o), l = q.la().lerp(q.lb(), i / 60.0).subtract(v); boolean hit = false;
            for (int k = 0; k < 8; k++) hit |= !map.at(Mth.floor(v.x + (k & 1) * .5 - .25), Mth.floor(v.y + (k >> 1 & 1) * .5 - .25), Mth.floor(v.z + (k >> 2) * .5 - .25)).isAir();
            if (o != Vec3.ZERO) for (double d = .5; d < Math.min(4, l.length() - 1.2); d += .5) { Vec3 w = v.add(l.normalize().scale(d)); hit |= !map.at(Mth.floor(w.x), Mth.floor(w.y), Mth.floor(w.z)).isAir(); }
            if (hit) bad++; }
        return bad;
    }
    private static void server(java.util.function.Consumer<ServerPlayer> f) { Minecraft mc = Minecraft.getInstance(); var s = mc.getSingleplayerServer(); if (s != null) s.execute(() -> { ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID()); if (p != null) f.accept(p); }); }
}
