package com.krolasyon.nightdebt.client;

import com.krolasyon.nightdebt.NightDebt;
import com.krolasyon.nightdebt.compat.TestWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Development only: with -Dnightdebt.autotest=<mode> the client makes a world and plays the story through by itself,
 * taking pictures. Modes: "story" (the whole thing, every act, the ending named by -Dnightdebt.ending), "menu",
 * "creatures" (each thing in front of the camera).
 */
public final class AutoTest {
    private static String mode = null;
    private static int menu = 0, at = 0, clock = 0;
    private static boolean created = false;
    private static final List<Object[]> cues = new ArrayList<>();
    public static float zoom = -1;

    private AutoTest() {}

    public static void init() {
        mode = System.getProperty("nightdebt.autotest");
        if (mode == null || mode.isEmpty()) { mode = null; return; }
        NightDebt.LOG.info("[AUTOTEST] {}", mode);
        build();
    }

    static void cue(int delay, Runnable r) { at += delay; cues.add(new Object[]{at, r, null}); }

    /** hold the test's clock here until the story has reached a stage (and no cutscene is playing) */
    static void gate(String stage) {
        at += 1;
        cues.add(new Object[]{at, (Runnable) () -> log("gate " + stage + " passed"), (java.util.function.BooleanSupplier) () ->
                stageNow().equals(stage) && !(Minecraft.getInstance().screen instanceof CutScreen) && !(Minecraft.getInstance().screen instanceof ChoiceScreen)});
    }

    static void cmd(String c) {
        Minecraft mc = Minecraft.getInstance();
        var s = mc.getSingleplayerServer();
        if (s == null || mc.player == null) return;
        s.execute(() -> {
            ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID());
            if (p != null) s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), c);
        });
    }

    static void server(java.util.function.Consumer<ServerPlayer> f) {
        Minecraft mc = Minecraft.getInstance();
        var s = mc.getSingleplayerServer();
        if (s == null || mc.player == null) return;
        s.execute(() -> { ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID()); if (p != null) f.accept(p); });
    }

    static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        NightDebt.LOG.info("[AUTOTEST] shot {} at {} screen={}", name, mc.player == null ? "-" : mc.player.position(), mc.screen == null ? "none" : mc.screen.getClass().getSimpleName());
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> {});
    }

    static void log(String s) { NightDebt.LOG.info("[AUTOTEST] {}", s); }

    /** wait until a cutscene has played (pictures along the way), then until it has gone */
    static void watchCut(String name, int shots, int gap) {
        for (int i = 0; i < shots; i++) { final int k = i; cue(gap, () -> shot("c_" + name + "_" + k)); }
    }

    static void build() {
        if (mode.contains("menu")) {
            cue(60, () -> shot("menu_a"));
            cue(200, () -> shot("menu_b_eyes"));
            cue(20, () -> Minecraft.getInstance().stop());
            return;
        }
        if (mode.contains("creatures")) {
            cue(200, () -> { cmd("gamerule doDaylightCycle false"); cmd("time set 6000"); cmd("gamemode creative"); cmd("kill @e[type=!player]"); });
            String[][] cs = {{"sleepless", "freeze_b"}, {"ilmen", ""}, {"echo", ""}, {"awake_villager", ""}};
            for (String[] c : cs) {
                cue(40, () -> cmd("kill @e[type=!player]"));
                cue(10, () -> cmd("tp @s ~ ~ ~ 0 5"));
                cue(20, () -> cmd("summon nightdebt:" + c[0] + " ^ ^ ^4 {NoAI:1b,Rotation:[180f,0f]}"));
                cue(80, () -> shot("cr_" + c[0]));
            }
            cue(20, () -> cmd("nightdebt crack"));
            cue(120, () -> shot("cr_crack_outside"));
            cue(10, () -> cmd("tp @s ^ ^ ^20"));
            cue(80, () -> shot("cr_crack_inside"));
            cue(20, () -> Minecraft.getInstance().stop());
            return;
        }
        // ---------------------------------------------------------------- the whole story
        String ending = System.getProperty("nightdebt.ending", "dawn");
        cue(400, () -> { log("prologue"); cmd("effect give @s resistance 99999 4 true"); cmd("effect give @s saturation 99999 0 true"); });
        watchCut("prologue", 6, 100);
        cue(160, () -> shot("s_after_prologue"));
        // sleep in the last bed: the server is told the night was slept through
        gate("sleep");
        cue(20, () -> { cmd("time set 13000"); server(p -> { com.krolasyon.nightdebt.game.Debt.slept(p); com.krolasyon.nightdebt.story.Story.onSlept(p); }); });
        cue(20, () -> cmd("time set 1000"));
        watchCut("pillar", 5, 90);
        cue(200, () -> shot("s_act1"));
        // the three camps: go to each and take the journal
        gate("camps");
        for (int i = 0; i < 3; i++) {
            final int k = i;
            cue(40, () -> server(p -> {
                var c = net.minecraft.core.BlockPos.of(com.krolasyon.nightdebt.story.Story.st(p).getLong("camp" + k));
                p.teleportTo(p.serverLevel(), c.getX() + 0.5, c.getY() + 0.2, c.getZ() + 4.5, 180f, 15f);
            }));
            cue(120, () -> shot("s_camp" + k));
            cue(10, () -> server(p -> p.getInventory().add(new net.minecraft.world.item.ItemStack(com.krolasyon.nightdebt.registry.ModItems.byName("journal_" + (k + 1))))));
            if (k == 0) {
                cue(40, () -> com.krolasyon.nightdebt.item.BookItem.OPEN.accept("journal_1", 0));
                cue(40, () -> shot("s_journal"));
                cue(10, () -> Minecraft.getInstance().setScreen(null));
            }
        }
        watchCut("sealers", 5, 95);
        cue(60, () -> log("act2"));
        watchCut("crack", 5, 100);
        cue(60, () -> shot("s_act2"));
        // seal three cracks: walk into the nearest, set a lantern down
        gate("seal");
        for (int i = 0; i < 3; i++) {
            final int k = i;
            cue(60, () -> server(p -> {
                var l = p.serverLevel();
                var cs = com.krolasyon.nightdebt.game.Cracks.around(l, p.position(), 300);
                com.krolasyon.nightdebt.entity.CrackEntity c = null;
                for (var x : cs) if (x.b() == 0 && (c == null || x.distanceToSqr(p) < c.distanceToSqr(p))) c = x;
                if (c == null) c = com.krolasyon.nightdebt.game.Cracks.open(l, p.getX() + 30, p.getZ(), false, p);
                p.teleportTo(p.serverLevel(), c.getX() + 2, c.getY() + 0.5, c.getZ() + 2, 135f, 10f);
                log("crack " + k + " at " + c.blockPosition() + " house=" + c.house);
            }));
            cue(100, () -> shot("s_crack_in" + k));
            cue(10, () -> server(p -> {
                var cs = com.krolasyon.nightdebt.game.Cracks.at(p.serverLevel(), p.position());
                if (cs == null) { log("not in a crack!"); return; }
                var at = cs.blockPosition().offset(1, 0, 1);
                p.serverLevel().setBlock(at, com.krolasyon.nightdebt.registry.ModBlocks.SEAL_LANTERN.get().defaultBlockState(), 3);
            }));
            cue(260, () -> log("sealed " + k));
        }
        gate("pillar");
        cue(100, () -> shot("s_act3"));
        cue(10, () -> server(p -> {
            var st = com.krolasyon.nightdebt.story.Story.st(p);
            var f = com.krolasyon.nightdebt.world.Sets.doorFront(net.minecraft.core.BlockPos.of(st.getLong("pillar")), net.minecraft.core.BlockPos.of(st.getLong("village")));
            p.teleportTo(p.serverLevel(), f.getX() + 0.5, f.getY() + 0.2, f.getZ() + 0.5, 0f, 0f);
        }));
        watchCut("keeper", 9, 160);
        cue(300, () -> shot("s_act4"));
        // the night with the Sleepless: make it night, look away, look back
        gate("night");
        cue(20, () -> cmd("time set 14000"));
        cue(200, () -> shot("s_night"));
        cue(10, () -> cmd("tp @s ~ ~ ~ ~180 0"));
        cue(80, () -> shot("s_night_turn"));
        cue(10, () -> server(p -> {
            var bed = net.minecraft.core.BlockPos.of(com.krolasyon.nightdebt.story.Story.st(p).getLong("bed"));
            com.krolasyon.nightdebt.story.Story.sleepBlocked(p, bed);
        }));
        watchCut("bedhead", 3, 40);
        cue(120, () -> cmd("time set 23100"));
        cue(80, () -> shot("s_dawn"));
        cue(20, () -> server(p -> {
            var st = com.krolasyon.nightdebt.story.Story.st(p);
            var f = com.krolasyon.nightdebt.world.Sets.doorFront(net.minecraft.core.BlockPos.of(st.getLong("pillar")), net.minecraft.core.BlockPos.of(st.getLong("village")));
            p.teleportTo(p.serverLevel(), f.getX() + 0.5, f.getY() + 0.2, f.getZ() + 0.5, 0f, 0f);
        }));
        watchCut("key", 5, 130);
        gate("door");
        cue(60, () -> server(com.krolasyon.nightdebt.story.Story::onDoor));
        watchCut("vault", 4, 80);
        cue(100, () -> shot("s_vault"));
        gate("waves");
        // the nights: kill what comes, until the last
        for (int i = 0; i < 12; i++) {
            cue(200, () -> { cmd("kill @e[tag=nightdebt_wave]"); });
            if (i == 1) cue(40, () -> shot("s_wave"));
        }
        // from here the test watches for the choice and the ending screen itself (see tick)
        for (int i = 0; i < 30; i++) cue(100, () -> cmd("kill @e[tag=nightdebt_wave]"));
    }

    static String stageNow() {
        Minecraft mc = Minecraft.getInstance();
        var s = mc.getSingleplayerServer();
        if (s == null || mc.player == null) return "?";
        ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID());
        return p == null ? "?" : com.krolasyon.nightdebt.story.Story.stage(p);
    }

    public static void tick() {
        if (mode == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (!created) {
            if (mc.screen instanceof TitleScreen && ++menu > 40) {
                if (mode.contains("menu")) { created = true; return; }
                created = true;
                TitleWorldStart.go();
            }
            if (mode.contains("menu") && created) {}
            return;
        }
        if (mode.contains("menu")) { clock++; run(); return; }
        if (mc.player == null || mc.level == null) return;
        clock++;
        run();
        watchEnd(mc);
    }

    static int endT = -1, afterT = -1, cutShots;
    static String lastCut = "";

    /** the parts whose timing is not known in advance: the choices, the ending screen, coming back from it */
    static void watchEnd(Minecraft mc) {
        if (!mode.contains("story")) return;
        String ending = System.getProperty("nightdebt.ending", "dawn");
        if (mc.screen instanceof ChoiceScreen cs) {
            if (cs.id().equals("end")) { shot("s_choice_end"); cs.pickForTest(ending); }
            else if (cs.id().equals("believe") && clock % 40 == 0) { shot("s_choice_believe"); cs.pickForTest("believe"); }
        }
        if (mc.screen instanceof CutScreen) {
            if (++cutShots % 90 == 45 && at < clock) shot("c_late_" + clock);
        }
        if (mc.screen instanceof EndingScreen es) {
            if (endT < 0) endT = clock;
            if (clock - endT == 260) shot("s_ending_screen");
            if (clock - endT == 420) es.keyPressed(256, 0, 0);
        } else if (endT >= 0 && afterT < 0) afterT = clock;
        if (afterT >= 0 && clock - afterT == 300) shot("s_after");
        if (afterT >= 0 && clock - afterT == 340) { log("done stage=" + stageNow()); mc.stop(); }
    }

    static void run() {
        for (Object[] c : new ArrayList<>(cues)) if ((int) c[0] <= clock && c[2] != null && !((java.util.function.BooleanSupplier) c[2]).getAsBoolean()) { clock--; return; }
        for (Object[] c : new ArrayList<>(cues)) if ((int) c[0] <= clock) {
            cues.remove(c);
            try { ((Runnable) c[1]).run(); } catch (Throwable e) { NightDebt.LOG.error("[AUTOTEST] cue failed", e); }
        }
    }

    static final class TitleWorldStart {
        static void go() {
            Minecraft.getInstance().options.renderDistance().set(12);
            TestWorld.create("nightdebt_test_" + System.currentTimeMillis() % 100000);
        }
    }
}
