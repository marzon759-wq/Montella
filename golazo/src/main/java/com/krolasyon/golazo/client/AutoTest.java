package com.krolasyon.golazo.client;

import com.krolasyon.golazo.Golazo;
import com.krolasyon.golazo.net.Net;
import com.krolasyon.golazo.sim.Match;
import com.krolasyon.golazo.world.PitchEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Development only: with -Dgolazo.autotest=... the client makes a world, plays by itself and takes pictures. */
final class AutoTest {
    private static String mode; private static int t = -1; private static boolean made; private static int shots;
    private static int stage, goalT = -1;
    private AutoTest() {}
    static void init() { mode = System.getProperty("golazo.autotest"); }

    private static void shot(String n) {
        Minecraft mc = Minecraft.getInstance();
        Golazo.LOG.info("[AUTOTEST] shot {} fps {}", n, mc.getFps());
        Screenshot.grab(mc.gameDirectory, n + ".png", mc.getMainRenderTarget(), c -> { });
    }
    static PitchEntity server() {
        var s = Minecraft.getInstance().getSingleplayerServer(); if (s == null) return null;
        for (var l : s.getAllLevels()) for (var e : l.getEntities(Golazo.PITCH.get(), x -> x.match != null)) return e;
        return null;
    }
    private static void run(Runnable r) { Minecraft.getInstance().getSingleplayerServer().execute(r); }
    private static void cmd(String c) { Minecraft mc = Minecraft.getInstance(); run(() -> { var p = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0); mc.getSingleplayerServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), c); }); }

    static void tick() {
        if (mode == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (!made) {
            if (mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
                made = true;
                mc.options.renderDistance().set(12); mc.options.pauseOnLostFocus = false; mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MUSIC).set(0.0);
                String n = "t" + System.currentTimeMillis() % 1000000;
                mc.createWorldOpenFlows().createFreshLevel(n, new LevelSettings(n, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(5, false, false), r -> r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions());
            } else if (mc.screen != null && !(mc.screen instanceof TitleScreen) && mc.level == null && mc.getOverlay() == null) mc.setScreen(new TitleScreen());
            return;
        }
        if (mc.level == null || mc.player == null) return;
        t++;
        if (left > 0) { if (t == left + 60) { Golazo.LOG.info("[AUTOTEST] home again in {} cam {}", mc.level.dimension().location(), mc.getCameraEntity() == mc.player); shot("home"); } if (t > left + 80) mc.stop(); return; }
        if (mode.startsWith("free")) { free(mc); return; }
        if (mode.startsWith("pad")) { pad(mc); return; }
        if (t == 40) mc.setScreen(new MenuScreen());
        if (t == 60) shot("menu");
        if (t == 62) { mc.setScreen(null); Net.CH.sendToServer(new Net.Start(mode.contains("club") ? 22 : 0, mode.contains("club") ? 23 : mode.contains("arg") ? 2 : 1, 4, 1, !mode.contains("day"), 0)); }
        if (!Director.active()) { if (t % 100 == 0) Golazo.LOG.info("[AUTOTEST] waiting {} dim {}", t, mc.level.dimension().location()); if (t > 3000) mc.stop(); return; }
        stage++;
        PitchView v = Director.v;
        if (stage == 12) shot("kickoff_close");
        if (!mode.contains("trick")) { if (stage == 52 || stage == 56) { Playback p = v.live; int i = stage == 52 ? 9 : 20; Director.autoEye = new double[]{p.b.x[i] + 1.3 * Math.cos(p.b.face[i]) + .5, 1.72, p.b.z[i] + 1.3 * Math.sin(p.b.face[i]) + .4, p.b.x[i], 1.5, p.b.z[i], 40}; } if (stage == 55) shot("portrait_a"); if (stage == 59) shot("portrait_b"); if (stage == 60) Director.autoEye = null; }
        if (stage == 66) shot("tele_a");
        // play like someone would: run at the goal, pass now and then, shoot when near
        if (stage > 60 && v.live.b != null && v.me < 22 && v.live.b.owner == v.me) {
            float d = v.state.getInt("half") == 1 ? 1 : -1, x = v.live.b.x[v.me] * d, z = v.live.b.z[v.me];
            Director.autoX = (int) d; Director.autoZ = Math.abs(z) < 9 ? 0 : z > 0 ? 1 : -1; Director.autoSprint = true;
            if (x > 29) { Director.autoBtn = Match.SHOOT; Director.autoPow = .5f; } else if (stage % 34 == 17) { Director.autoFinesse = stage % 4 == 1; Director.autoBtn = Match.SKILL; } else if (stage % 34 == 0) { Director.autoBtn = stage % 3 == 0 ? Match.THROUGH : Match.PASS; Director.autoPow = .4f; }
        } else { Director.autoX = Director.autoZ = 0; Director.autoSprint = false; if (stage % 25 == 0 && v.live.b != null && v.me < 22) Director.autoBtn = Match.SWITCH; }
        if (mode.contains("trick")) { tricks(v); return; }
        if (stage > 100 && stage % 160 == 0 && shots++ < 6) shot("play_" + shots);
        if (stage == 500) Director.view = Director.View.PRO;
        if (stage == 540) shot("pro"); if (stage == 542) Director.view = Director.View.NEAR;
        if (stage == 580) { shot("near"); Director.view = Director.View.TELE; }
        if (stage == 600) run(() -> { PitchEntity p = server(); if (p != null && p.match.phase == Match.Phase.PLAY) { var m = p.match; var s = m.all[9]; int d = m.dir(0); s.x = d * 12; s.z = 3; s.vx = d * 5; m.last = s; m.ball.set(d * 12.6, .13, 3); m.ball.vx = d * 5; m.ball.vz = 0; m.owner = s; } });
        if (stage == 1010) run(() -> { PitchEntity p = server(); if (p != null && p.match.phase == Match.Phase.PLAY) { var m = p.match; int d = m.dir(0); m.owner = null; m.last = m.all[13]; m.ball.set(d * 50.5, .13, 12); m.ball.vx = d * 5; } });
        if (stage == 1045) shot("corner");
        // a goal, to see the celebration and the replay
        if (stage == 760 && goalT < 0) run(() -> { PitchEntity p = server(); if (p != null && p.match.phase == Match.Phase.PLAY) { var m = p.match; m.owner = null; var s = m.all[9]; int d = m.dir(0); s.x = d * 34; s.z = 4; m.last = s; m.ball.set(d * 35, .2, 4); m.ball.vx = d * 27; m.ball.vz = -2.2; m.ball.vy = 4.5; m.keeper(1).z = 3; } });
        if (v.phase == Match.Phase.GOAL && goalT < 0) goalT = stage;
        if (goalT > 0) { int g = stage - goalT; if (g == 6) shot("goal_a"); if (g == 50) shot("goal_joy"); if (g == 80) shot("goal_joy2"); if (g > 135 && g <= 260 && g % 14 == 0) shot("replay_" + g); if (g > 260) { goalT = -9999; } }
        // a dead ball or two and the end
        if (stage == 1150) run(() -> { PitchEntity p = server(); if (p != null) p.match.clock = p.match.halfTicks; });
        if (stage == 1300) shot("half");
        if (stage == 1700) run(() -> { PitchEntity p = server(); if (p != null && p.match.half == 2) p.match.clock = p.match.halfTicks; });
        if (stage == 1650) shot("second");
        if (stage == 1890) shot("full");
        if (stage == 1900) { Golazo.LOG.info("[AUTOTEST] phase {} goals {}", v.phase, java.util.Arrays.toString(v.goals)); Net.CH.sendToServer(new Net.Leave()); left = t; }
    }
    private static int left;

    // every trick and every kick from close by, set up on an empty wing
    private static final int[][] TR = {{0, 0, 0}, {1, 0, 0}, {0, 1, 0}, {-1, 0, 0}, {0, 0, 1}, {1, 0, 1}, {0, 1, 1}, {-1, 0, 1}};
    private static void tricks(PitchView v) {
        int s = stage - 70, n = s / 60, k = s % 60; Director.autoX = Director.autoZ = 0; Director.autoSprint = false; Director.autoBtn = -1; Director.view = Director.View.TELE;
        if (s < 0) return;
        if (n >= 16) { Minecraft.getInstance().stop(); return; }
        if (mode.contains("pass") && n < 14) { stage = 70 + 14 * 60; return; }
        boolean kick = n >= 8; double x0 = kick ? 26 : -10, z0 = 14;
        if (k == 0) run(() -> { PitchEntity p = server(); if (p == null) return; var m = p.match; m.phase = Match.Phase.PLAY; var h = m.humans.get(0); var q = m.all[9];
            for (var o : m.all) { if (o == q) continue; if (o.id == 13) { o.x = x0 + 5.5; o.z = z0 + (kick ? 9 : 0); o.face = Math.PI; o.vx = o.vz = 0; o.fooledCd = 0; } else if (Math.abs(o.z - z0) < 9 && !o.keeper) o.z = -18 + o.slot; o.kick = null; if (!o.act.down()) o.start(com.krolasyon.golazo.sim.Act.NONE); }
            if (h.who != null) h.who.human = null; h.who = q; q.human = h; q.x = x0; q.z = z0; q.vx = 4; q.vz = 0; q.face = 0; q.start(com.krolasyon.golazo.sim.Act.NONE); q.kick = null; q.ballCd = 0; q.skillCd = -99; m.ball.set(x0 + .6, .13, z0); m.ball.vx = 4; m.owner = q; m.last = q; });
        Director.autoX = 1; int me = 9; Playback p = v.live; double x = p.b.x[me], z = p.b.z[me];
        Director.autoEye = new double[]{x + 3.2, 1.5, z + 3.6, x + .5, .95, z, 46};
        if (!kick) { int[] q = TR[n]; Director.autoFinesse = q[2] == 1 && k > 4 && k < 14; if (k > 4 && k < 12) { Director.autoX = q[0]; Director.autoZ = -q[1]; } if (k == 9) Director.autoBtn = Match.SKILL; if (k == 15 || k == 19 || k == 24) shot(String.format("t%d_%d", n, k)); }
        else if (n >= 14) { // a pass while jogging and one in full flight, picture by picture
            Director.style = 0; Director.autoSprint = n == 15; Director.autoEye = new double[]{x + .3, .75, z + 2.6, x + .3, .55, z, 42};
            if (k == 12) { Director.autoZ = 1; Director.autoBtn = Match.PASS; Director.autoPow = .25f; } if (k >= 11 && k <= 22) shot(String.format("p%d_%d", n - 14, k)); }
        else { Director.style = n - 8; if (k == 8) { Director.autoBtn = Match.SHOOT; Director.autoPow = .5f; } if (k == 14 || k == 16 || k == 19) shot(String.format("k%d_%d", n - 8, k)); }
    }

    // a whole attack with nothing but a (pretended) controller
    private static final java.util.Map<String, Integer> did = new java.util.TreeMap<>(); private static com.krolasyon.golazo.sim.Act lastAct;
    private static void pad(Minecraft mc) {
        if (t < 40) return;
        if (Pad.fakeAxes == null) { Pad.fakeAxes = new float[]{0, 0, 0, 0, -1, -1}; Pad.fakeButtons = new boolean[15]; }
        float[] a = Pad.fakeAxes; boolean[] b = Pad.fakeButtons; java.util.Arrays.fill(b, false); java.util.Arrays.fill(a, 0, 4, 0); a[4] = a[5] = -1;
        if (!Director.active()) {
            // open the menu, choose other home sides, go up to the length of the match and change it, come back and start
            if (t == 60) b[7] = true; if (t == 80 || t == 90) b[5] = true; if (t == 100) b[11] = true; if (t == 110) b[0] = true; if (t == 120) { shot("pad_menu"); Golazo.LOG.info("[AUTOTEST] pad menu {} on {}", mc.screen, mc.screen == null ? "-" : mc.screen.getFocused()); } if (t == 130) b[13] = true; if (t == 145) b[0] = true;
            if (t > 3000) mc.stop(); return;
        }
        int s = stage++; PitchView v = Director.v; if (v.live.b == null || v.me >= 22) return;
        double dir = v.state.getInt("half") == 1 ? 1 : -1, x = v.live.b.x[v.me] * dir, z = v.live.b.z[v.me];
        boolean mine = v.live.b.owner == v.me;
        // on the television the attack goes sideways
        if (mine) { a[0] = (float) dir; a[1] = Math.abs(z) < 9 ? 0 : (float) -Math.signum(z) * .6f; a[5] = 1; int q = s % 60; if (x > 28) b[1] = q % 12 < 8; else if (q < 5) b[0] = true; else if (q > 20 && q < 24) { a[4] = s % 120 < 60 ? 1 : -1; a[2] = (float) dir * (s % 180 < 60 ? 0 : 1); a[3] = s % 180 < 60 ? 1 : 0; } }
        else { double ox = v.live.b.bx - v.live.b.x[v.me], oz = v.live.b.bz - z, l = Math.max(.1, Math.hypot(ox, oz)); a[0] = (float) (ox / l); a[1] = (float) (oz / l); a[5] = 1; if (l < 1.6 && s % 14 < 3) b[0] = true; if (l > 14 && s % 20 == 0) b[4] = true; }
        if (s % 200 == 199) b[14] = true; // another way of kicking
        var act = com.krolasyon.golazo.sim.Act.ALL[v.live.b.act[v.me]]; if (act != lastAct && act != com.krolasyon.golazo.sim.Act.NONE) did.merge(act.name(), 1, Integer::sum); lastAct = act;
        if (s == 40 || s == 300 || s == 420) shot("pad_" + s);
        if (s == 900) { Golazo.LOG.info("[AUTOTEST] pad did {} style {} goals {} hints for pad {}", did, Director.style, java.util.Arrays.toString(v.goals), Pad.inUse); mc.stop(); }
    }

    private static void free(Minecraft mc) {
        if (t == 20) { cmd("time set noon"); cmd("tp @s 0 -60 0 -90 8"); }
        if (t == 40) run(() -> { var s = mc.getSingleplayerServer().overworld(); var g = Golazo.GOAL.get().create(s); g.moveTo(12, -60, 0, 0, 0); s.addFreshEntity(g); var b = Golazo.BALL.get().create(s); b.moveTo(3, -60, 0, 0, 0); s.addFreshEntity(b); s.setBlock(new net.minecraft.core.BlockPos(6, -60, 4), Golazo.B.get("seat_red").get().defaultBlockState(), 3); s.setBlock(new net.minecraft.core.BlockPos(5, -61, 4), Golazo.B.get("pitch_light").get().defaultBlockState(), 3); });
        if (t == 90) shot("free_a");
        if (t == 92) run(() -> { var s = mc.getSingleplayerServer(); var p = s.getPlayerList().getPlayers().get(0); for (var b : s.overworld().getEntities(Golazo.BALL.get(), x -> true)) p.attack(b); });
        if (t > 92 && t < 125) run(() -> { for (var b : mc.getSingleplayerServer().overworld().getEntities(Golazo.BALL.get(), x -> true)) Golazo.LOG.info("[AUTOTEST] ball {} {} {} v {}", String.format("%.2f", b.getX()), String.format("%.2f", b.getY()), String.format("%.2f", b.getZ()), String.format("%.1f", b.ball.speed())); });
        if (t == 104) shot("free_b");
        if (t == 140) { shot("free_c"); }
        if (t == 150) mc.stop();
    }
}
