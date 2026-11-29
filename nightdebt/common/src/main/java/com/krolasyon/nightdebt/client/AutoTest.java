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
                stageNow().equals(stage) && !(Minecraft.getInstance().screen instanceof ChoiceScreen)});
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
        if (mode.contains("mp")) {
            // a client on a real server: the story must have started there, and brought us into the Hollow
            cue(200, () -> log("mp in " + Minecraft.getInstance().level.dimension().location()));
            cue(20, () -> shot("mp_join"));
            cue(1500, () -> shot("mp_later"));
            cue(20, () -> { log("mp done in " + Minecraft.getInstance().level.dimension().location() + " on=" + ClientState.on + " act=" + ClientState.act); Minecraft.getInstance().stop(); });
            return;
        }
        if (mode.contains("mut")) {
            // the player changed: third person from the front, then your own arm; a sleepwalker at night
            gate("intro");
            cue(100, () -> { cmd("nightdebt debt 5"); cmd("time set 6000"); cmd("effect give @s resistance 99999 4 true"); });
            // up in the open, on a block of glass, so nothing is between the camera and the face
            cue(20, () -> server(p -> { var l = p.serverLevel(); var b = p.blockPosition().above(12);
                l.setBlock(b, net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState(), 3);
                p.teleportTo(l, b.getX() + 0.5, b.getY() + 1, b.getZ() + 0.5, 0f, 0f); }));
            cue(300, () -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            cue(60, () -> shot("mut_front"));
            cue(10, () -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            cue(10, () -> server(p -> p.getInventory().clearContent()));
            cue(40, () -> shot("mut_arm"));
            cue(10, () -> { cmd("time set 16000"); cmd("tp @s ~ ~ ~ 0 0"); cmd("summon nightdebt:sleepwalker ^ ^ ^5"); });
            cue(80, () -> shot("mut_sleepwalker"));
            cue(10, () -> cmd("summon nightdebt:sleepless ^3 ^ ^8"));
            cue(60, () -> shot("mut_sleepless"));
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
        // ---------------------------------------------------------------- the whole story, played the way a player would
        String ending = System.getProperty("nightdebt.ending", "dawn");
        cue(300, () -> { log("prologue"); cmd("effect give @s resistance 99999 4 true"); cmd("effect give @s saturation 99999 0 true"); });
        cue(60, () -> shot("s_wake"));
        // walk into a house: the stripped beds
        cue(20, () -> server(p -> { var v = com.krolasyon.nightdebt.story.Story.pos(p, "village"); p.teleportTo(p.serverLevel(), v.getX() + 12.5, v.getY(), v.getZ() - 11.5, 90f, 20f); }));
        cue(100, () -> shot("s_house"));
        // turn away from the wall, then back: it has written itself
        cue(20, () -> server(p -> { var v = com.krolasyon.nightdebt.story.Story.pos(p, "village"); p.teleportTo(p.serverLevel(), v.getX() - 2.5, v.getY(), v.getZ() - 10.5, -90f, 0f); }));
        cue(200, () -> server(p -> { var v = com.krolasyon.nightdebt.story.Story.pos(p, "village"); p.teleportTo(p.serverLevel(), v.getX() - 2.5, v.getY(), v.getZ() - 11.5, 90f, 0f); }));
        cue(60, () -> shot("s_wall"));
        gate("sleep");
        cue(20, () -> shot("s_obj_sleep"));
        cue(10, () -> { cmd("time set 13000"); server(p -> { com.krolasyon.nightdebt.game.Debt.nightSlept(p.server); com.krolasyon.nightdebt.story.Story.onSlept(p.server); }); });
        cue(10, () -> cmd("time set 1000"));
        cue(240, () -> server(p -> { var pil = com.krolasyon.nightdebt.story.Story.pos(p, "pillar"); var v = com.krolasyon.nightdebt.story.Story.pos(p, "village");
            float yaw = (float) Math.toDegrees(Math.atan2(-(pil.getX() - v.getX()), pil.getZ() - v.getZ()));
            p.teleportTo(p.serverLevel(), v.getX() + 0.5, v.getY(), v.getZ() + 0.5, yaw, -12f); }));
        cue(60, () -> shot("s_pillar_rising"));
        cue(100, () -> shot("s_pillar_up"));
        gate("camps");
        for (int i = 0; i < 3; i++) {
            final int k = i;
            cue(40, () -> server(p -> {
                var c = com.krolasyon.nightdebt.story.Story.pos(p, "camp" + k);
                p.teleportTo(p.serverLevel(), c.getX() + 0.5, c.getY() + 0.2, c.getZ() + 4.5, 180f, 15f);
            }));
            cue(120, () -> shot("s_camp" + k));
            cue(10, () -> server(p -> p.getInventory().add(new net.minecraft.world.item.ItemStack(com.krolasyon.nightdebt.registry.ModItems.byName("journal_" + (k + 1))))));
        }
        gate("seal");
        cue(60, () -> shot("s_crack_opened"));
        for (int i = 0; i < 3; i++) {
            final int k = i;
            cue(60, () -> server(p -> {
                var l = p.serverLevel();
                var cs = com.krolasyon.nightdebt.game.Cracks.around(l, p.position(), 300);
                com.krolasyon.nightdebt.entity.CrackEntity c = null;
                for (var x : cs) if (x.b() == 0 && (c == null || x.distanceToSqr(p) < c.distanceToSqr(p))) c = x;
                if (c == null) c = com.krolasyon.nightdebt.game.Cracks.open(l, p.getX() + 30, p.getZ(), false, p);
                p.teleportTo(l, c.getX() + 2, c.getY() + 0.5, c.getZ() + 2, 135f, 10f);
                log("crack " + k + " at " + c.blockPosition() + " house=" + c.house);
            }));
            cue(100, () -> shot("s_crack_in" + k));
            cue(10, () -> server(p -> {
                var cs = com.krolasyon.nightdebt.game.Cracks.at(p.serverLevel(), p.position());
                if (cs == null) { log("not in a crack!"); return; }
                p.serverLevel().setBlock(cs.blockPosition().offset(1, 0, 1), com.krolasyon.nightdebt.registry.ModBlocks.SEAL_LANTERN.get().defaultBlockState(), 3);
            }));
            cue(260, () -> log("sealed " + k));
        }
        gate("pillar");
        // walk up to the pillar; Ilmen comes to meet you and talks while you stand there
        cue(20, () -> server(p -> {
            var il = com.krolasyon.nightdebt.story.Story.ilmenAtPillar(p.server);
            var dir = il.getLookAngle().multiply(1, 0, 1).normalize();
            p.teleportTo(p.serverLevel(), il.getX() + dir.x * 10, il.getY(), il.getZ() + dir.z * 10, il.getYRot() + 180f, 0f);
        }));
        for (int i = 0; i < 6; i++) { final int k = i; cue(200, () -> shot("s_keeper_" + k)); }
        gate("night");
        cue(20, () -> cmd("time set 14000"));
        cue(200, () -> shot("s_night"));
        cue(10, () -> cmd("tp @s ~ ~ ~ ~180 0"));
        cue(80, () -> shot("s_night_turn"));
        cue(10, () -> server(p -> {
            var bed = com.krolasyon.nightdebt.story.Story.pos(p, "bed");
            com.krolasyon.nightdebt.story.Story.sleepBlocked(p, bed);
            // stand at the foot of the bed, looking at its head
            var sl = p.serverLevel().getEntitiesOfClass(com.krolasyon.nightdebt.entity.SleeplessEntity.class, new net.minecraft.world.phys.AABB(bed).inflate(4)).stream().findFirst();
            sl.ifPresent(e -> { double dx = e.getX() - (bed.getX() + 0.5), dz = e.getZ() - (bed.getZ() + 0.5);
                double d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
                p.teleportTo(p.serverLevel(), bed.getX() + 0.5 - dx / d * 2.5, bed.getY(), bed.getZ() + 0.5 - dz / d * 2.5, (float) Math.toDegrees(Math.atan2(-dx, dz)), -15f); });
        }));
        cue(20, () -> shot("s_bedhead"));
        cue(160, () -> cmd("time set 23100"));
        gate("return");
        cue(40, () -> server(p -> {
            var il = com.krolasyon.nightdebt.story.Story.ilmenAtPillar(p.server);
            p.teleportTo(p.serverLevel(), il.getX() + 6, il.getY(), il.getZ(), 90f, 0f);
        }));
        for (int i = 0; i < 3; i++) { final int k = i; cue(200, () -> shot("s_key_" + k)); }
        gate("door");
        cue(20, () -> server(p -> {
            var f = com.krolasyon.nightdebt.world.Sets.doorFront(com.krolasyon.nightdebt.story.Story.pos(p, "pillar"), com.krolasyon.nightdebt.story.Story.pos(p, "village"));
            p.teleportTo(p.serverLevel(), f.getX() + 0.5, f.getY(), f.getZ() + 0.5, 0f, 0f);
            com.krolasyon.nightdebt.story.Story.onDoor(p);
        }));
        cue(100, () -> server(p -> {
            var f = com.krolasyon.nightdebt.world.Sets.doorFront(com.krolasyon.nightdebt.story.Story.pos(p, "pillar"), com.krolasyon.nightdebt.story.Story.pos(p, "village"));
            var pil = com.krolasyon.nightdebt.story.Story.pos(p, "pillar");
            float yaw = (float) Math.toDegrees(Math.atan2(-(pil.getX() - f.getX()), pil.getZ() - f.getZ()));
            p.teleportTo(p.serverLevel(), f.getX() + 0.5, f.getY(), f.getZ() + 0.5, yaw, 10f);
        }));
        cue(40, () -> shot("s_door_open"));
        // the stairs: halfway down, then the bottom
        cue(20, () -> server(p -> {
            var pil = com.krolasyon.nightdebt.story.Story.pos(p, "pillar");
            var c = com.krolasyon.nightdebt.story.Story.pos(p, "vault");
            p.teleportTo(p.serverLevel(), pil.getX() + 0.5, c.getY() + 16, pil.getZ() - 6.5, 0f, 20f);
        }));
        cue(80, () -> shot("s_stairs_bottom"));
        cue(10, () -> cmd("nightdebt down"));
        gate("waves");
        cue(30, () -> shot("s_vault"));
        for (int i = 0; i < 40; i++) {
            cue(100, () -> cmd("kill @e[tag=nightdebt_wave]"));
            if (i == 2) cue(20, () -> shot("s_wave"));
        }
    }

    static boolean sleptForEnding;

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
                if (mode.contains("mp")) TestWorld.connect("127.0.0.1:25565");
                else TitleWorldStart.go();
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
        // the long sleep: it ends when you lie down
        if (ending.equals("sleep") && !sleptForEnding && stageNow().equals("long_sleep")) {
            sleptForEnding = true;
            shot("s_long_sleep");
            cmd("time set 13000");
            server(p -> { com.krolasyon.nightdebt.game.Debt.nightSlept(p.server); com.krolasyon.nightdebt.story.Story.onSlept(p.server); });
        }
        if (stageNow().startsWith("end_") && ++cutShots % 60 == 30) shot("s_" + stageNow() + "_" + cutShots);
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
