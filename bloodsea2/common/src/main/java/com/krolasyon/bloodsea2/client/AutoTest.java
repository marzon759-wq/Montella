package com.krolasyon.bloodsea2.client;

import com.krolasyon.bloodsea2.BloodSea2;
import com.krolasyon.bloodsea2.compat.TestWorld;
import com.krolasyon.bloodsea2.world.Regions;
import com.krolasyon.bloodsea2.world.SeaShape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Development only: with -Dbloodsea2.autotest=<mode> the client makes a world and plays it by itself.
 *   tour      - pictures of every island, lighthouse, the wreck, the creatures
 *   play      - the whole story, the way a player does it (right-clicks on the radio, the cans, the lamps), to an ending
 *               (-Dbloodsea2.ending=shore|white|tide)
 *   menu      - the title screen
 */
public final class AutoTest {
    private static String mode = null;
    private static int menu = 0, n = 0, at = 0;
    private static boolean created = false;
    private static final List<Object[]> cues = new ArrayList<>();
    public static float zoom = -1;

    private AutoTest() {}

    public static void init() {
        mode = System.getProperty("bloodsea2.autotest");
        if (mode == null || mode.isEmpty()) { mode = null; return; }
        BloodSea2.LOG.info("[AUTOTEST] {}", mode);
        build();
    }

    static void cue(int delay, Runnable r) { at += delay; cues.add(new Object[]{at, r}); }

    static void cmd(String c) {
        Minecraft mc = Minecraft.getInstance();
        var s = mc.getSingleplayerServer();
        if (s == null || mc.player == null) return;
        s.execute(() -> {
            ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID());
            if (p != null) s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), c);
        });
    }

    static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        BloodSea2.LOG.info("[AUTOTEST] shot {} at {}", name, mc.player == null ? "-" : mc.player.position());
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> {});
    }

    static void tp(double x, double y, double z, float yaw, float pitch) {
        cmd("execute in bloodsea2:blood_sea run tp @s " + x + " " + y + " " + z + " " + yaw + " " + pitch);
    }

    static void view(String name, double x, double y, double z, float yaw, float pitch, int time) {
        cue(5, () -> cmd("time set " + time));
        cue(5, () -> tp(x, y, z, yaw, pitch));
        cue(160, () -> shot(name));
    }

    /** right-click a block the way a player does */
    static void click(BlockPos b) {
        Minecraft mc = Minecraft.getInstance();
        var hit = new BlockHitResult(Vec3.atCenterOf(b), Direction.UP, b, false);
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
    }

    /** stand next to a block, look at it, right-click it */
    static void goClick(String name, BlockPos b, int wait) {
        cue(5, () -> tp(b.getX() + 1.5, b.getY(), b.getZ() + 0.5, 90, 30));
        cue(wait, () -> { click(b); BloodSea2.LOG.info("[AUTOTEST] clicked {} at {}", name, b); });
        cue(30, () -> shot("p_" + name));
    }

    static void state(String what) {
        Minecraft mc = Minecraft.getInstance();
        var s = mc.getSingleplayerServer();
        if (s == null) return;
        s.execute(() -> BloodSea2.LOG.info("[PLAYTEST] {}: stage={} lit={} oil(wreck)={} blood={}", what,
                com.krolasyon.bloodsea2.story.Story.stage(s), com.krolasyon.bloodsea2.story.Story.litCount(s),
                com.krolasyon.bloodsea2.story.Story.oil(s, "wreck"), ClientState.blood));
    }

    private static void build() {
        at = 60;
        if (mode.contains("tour")) {
            cue(200, () -> cmd("gamemode spectator"));
            view("t_wreck_isle", 30, 95, 70, 150, 30, 3000);
            view("t_margaret", 22, 72, 52, 140, 18, 1000);
            view("t_wheelhouse", 14.5, SeaShape.radioPos().getY() - 0.5, 36.5, -90, 15, 3000);
            view("t_hold", -6, 61.5, 37.5, -90, 20, 3000);
            view("t_lighthouse_wreck", 22, 80, -6, 135, 10, 13000);
            view("t_lamproom", 4.5 + 2.5, SeaShape.lampY(Regions.WRECK) + 1.2, -26.5 + 2.5, 135, 25, 6000);
            view("t_stair", 4.5, SeaShape.lampY(Regions.WRECK) - 12, -26.5 + 2.2, 0, 60, 6000);
            view("t_bone_isle", 50, 100, -380, 135, 25, 3000);
            view("t_bone_ground", 10, 78, -420, 200, 15, 1000);
            view("t_reef", 470, 90, 200, 150, 25, 3000);
            view("t_reef_close", 445, 68, 150, 160, 10, 23000);
            view("t_eye_isle", -380, 100, 160, 110, 22, 3000);
            view("t_eye_top", -405, 86, 125, 100, 8, 5000);
            view("t_deep", 40, 90, 390, 160, 15, 3000);
            view("t_night_wreck", 16, 74, 20, 200, 5, 18000);
            cue(20, () -> cmd("bloodsea2 stage deep"));
            cue(200, () -> cmd("gamemode spectator"));
            view("t_beams", 0, 110, -60, 0, 12, 15000);
            view("t_beams_cross", 0, 90, 300, 0, 8, 16000);
            view("t_beams_day", 0, 100, 40, 0, 5, 4000);
            cue(20, () -> Minecraft.getInstance().stop());
            return;
        }
        if (mode.contains("reach")) {
            cue(300, () -> {
                var s = Minecraft.getInstance().getSingleplayerServer();
                s.execute(() -> Reach.run(s));
            });
            cue(3000, () -> Minecraft.getInstance().stop());
            return;
        }
        if (mode.contains("export")) {
            cue(300, () -> {
                var s = Minecraft.getInstance().getSingleplayerServer();
                s.execute(() -> Export.run(s, new java.io.File(Minecraft.getInstance().gameDirectory, "export")));
            });
            cue(2400, () -> Minecraft.getInstance().stop());
            return;
        }
        if (mode.contains("mp")) {
            // on a dedicated server: the story starts by itself for whoever joins; a look round, then to the lights
            cue(500, () -> shot("mp_join"));
            cue(300, () -> shot("mp_join2"));
            cue(5, () -> Minecraft.getInstance().player.connection.sendCommand("bloodsea2 stage lights"));
            cue(500, () -> shot("mp_lights"));
            cue(5, () -> Minecraft.getInstance().player.connection.sendCommand("bloodsea2 stage swallow"));
            cue(900, () -> shot("mp_stomach"));
            cue(20, () -> Minecraft.getInstance().stop());
            return;
        }
        if (mode.contains("beasts")) {
            cue(400, () -> cmd("bloodsea2 stage lights"));
            cue(200, () -> { cmd("gamemode survival"); cmd("effect give @s resistance 99999 4 true"); cmd("effect give @s saturation 99999 0 true"); });
            cue(10, () -> cmd("time set 18000"));
            cue(5, () -> tp(-12.5, SeaShape.groundAt(-12, -6) + 1, -6.5, 0, 5));
            cue(60, () -> cmd("execute in bloodsea2:blood_sea run summon bloodsea2:drowned -12.5 " + (SeaShape.groundAt(-12, 6) + 1) + " 6.5"));
            cue(80, () -> shot("b_drowned_back"));
            cue(5, () -> cmd("bloodsea2 debug state 1"));
            cue(30, () -> shot("b_drowned_call"));
            cue(5, () -> tp(-12.5, SeaShape.groundAt(-12, 2) + 1, 2.0, 0, 5));
            cue(14, () -> shot("b_drowned_turn"));
            cue(12, () -> shot("b_drowned_turn2"));
            cue(20, () -> shot("b_drowned_chase"));
            cue(20, () -> shot("b_drowned_grab"));
            cue(5, () -> cmd("kill @e[type=bloodsea2:drowned]"));
            cue(10, () -> cmd("time set 3000"));
            cue(5, () -> tp(0.5, SeaShape.groundAt(0, -400) + 1, -399.5, 180, 0));
            cue(80, () -> cmd("bloodsea2 summon gatherer"));
            cue(120, () -> shot("b_gatherer"));
            cue(60, () -> shot("b_gatherer2"));
            cue(5, () -> cmd("kill @e[type=bloodsea2:gatherer]"));
            cue(5, () -> cmd("execute in bloodsea2:blood_sea run summon bloodsea2:raft 410.5 62.7 150.5"));
            cue(5, () -> tp(410.5, 64, 150.5, 0, 10));
            cue(20, () -> cmd("ride @s mount @e[type=bloodsea2:raft,limit=1,sort=nearest]"));
            cue(120, () -> shot("b_hair"));
            cue(60, () -> shot("b_hair2"));
            cue(5, () -> { var pl = Minecraft.getInstance().player; pl.setYRot(pl.getYRot() + 180); });
            cue(50, () -> shot("b_tide_mother"));
            cue(30, () -> shot("b_tide_mother2"));
            cue(30, () -> shot("b_tide_mother3"));
            cue(5, () -> cmd("kill @e[type=bloodsea2:tide_mother]"));
            cue(5, () -> cmd("dismount @s"));
            cue(5, () -> cmd("time set 5000"));
            cue(5, () -> tp(-420.5, SeaShape.groundAt(-420, 120) + 1, 120.5, 90, -25));
            cue(1900, () -> shot("b_eye_horn"));
            cue(90, () -> shot("b_eye_open"));
            cue(60, () -> shot("b_marked"));
            cue(200, () -> shot("b_marked2"));
            cue(5, () -> cmd("bloodsea2 blood 60"));
            cue(5, () -> cmd("time set 6000"));
            cue(5, () -> tp(-3.5, SeaShape.groundAt(-4, 26) + 1, 26.5, 0, 20));
            cue(60, () -> shot("b_blood60"));
            cue(5, () -> cmd("bloodsea2 blood 100"));
            cue(60, () -> shot("b_blood100"));
            cue(20, () -> Minecraft.getInstance().stop());
            return;
        }
        if (mode.contains("play")) {
            String ending = System.getProperty("bloodsea2.ending", "shore");
            cue(400, () -> { state("woke"); shot("p_wake"); });
            cue(300, () -> shot("p_wake2"));
            // the radio
            goClick("radio", SeaShape.radioPos(), 40);
            cue(700, () -> { state("after radio"); shot("p_radio_after"); });
            // the three cans on Wreck Isle
            for (SeaShape.Oil o : SeaShape.OIL) if (o.isle().equals("wreck")) goClick("oil_" + o.x(), SeaShape.oilPos(o), 60);
            cue(40, () -> state("three cans"));
            goClick("lamp_wreck", SeaShape.lampPos(Regions.WRECK), 60);
            cue(80, () -> { tp(14, SeaShape.lampY(Regions.WRECK) + 1, -16, 135, 10); });
            cue(120, () -> { shot("p_lit_wreck"); state("lit wreck"); });
            cue(900, () -> state("after anna"));
            // the other islands: a look at each thing, then their cans and lamps
            cue(5, () -> cmd("time set 3000"));
            for (String isle : new String[]{"bone", "reef", "eye"}) {
                Regions.Isle i = Regions.isle(isle);
                cue(5, () -> tp(i.x() + 0.5, SeaShape.groundAt(i.x(), i.z()) + 1.2, i.z() + 0.5, 0, 0));
                cue(400, () -> { shot("p_" + isle + "_arrive"); state("on " + isle); });
                for (SeaShape.Oil o : SeaShape.OIL) if (o.isle().equals(isle)) goClick("oil_" + o.x(), SeaShape.oilPos(o), 60);
                goClick("lamp_" + isle, SeaShape.lampPos(i), 60);
                cue(200, () -> state("lit " + isle));
            }
            cue(400, () -> { shot("p_all_lit"); state("all lit"); });
            cue(1400, () -> state("deep told"));
            // to the Deep
            cue(5, () -> cmd("execute in bloodsea2:blood_sea run summon bloodsea2:raft " + (Regions.DEEP_X + 0.5) + " 62.7 " + (Regions.DEEP_Z - 90.5)));
            cue(5, () -> tp(Regions.DEEP_X + 0.5, 64, Regions.DEEP_Z - 90.5, 0, 0));
            cue(20, () -> cmd("ride @s mount @e[type=bloodsea2:raft,limit=1,sort=nearest]"));
            cue(20, () -> cmd("execute as @e[type=bloodsea2:raft,limit=1,sort=nearest] run tp @s ~ ~ " + (Regions.DEEP_Z - 40.5)));
            cue(10, () -> shot("p_raft_deep"));
            cue(140, () -> shot("p_rising"));
            cue(110, () -> shot("p_rising2"));
            cue(60, () -> shot("p_roar"));
            cue(200, () -> cmd("bloodsea2 stage rise"));
            cue(500, () -> { shot("p_stomach_land"); state("in stomach"); });
            cue(20, () -> {
                BlockPos r = com.krolasyon.bloodsea2.story.Stomach.roomPos();
                tp(r.getX() + 3.5, r.getY(), r.getZ() + 2.5, 135, 15);
            });
            cue(120, () -> shot("p_white_room"));
            cue(5, () -> {
                Minecraft mc = Minecraft.getInstance();
                for (var e : mc.level.entitiesForRendering())
                    if (e instanceof com.krolasyon.bloodsea2.entity.ActorEntity a) {
                        mc.gameMode.interact(mc.player, a, InteractionHand.MAIN_HAND);
                        BloodSea2.LOG.info("[AUTOTEST] spoke to Elias");
                    }
            });
            cue(80, () -> shot("p_elias"));
            cue(5, () -> cmd("bloodsea2 goto heart"));
            cue(160, () -> shot("p_heart"));
            cue(5, () -> cmd("bloodsea2 goto heartfront"));
            cue(5, () -> {
                var pl = Minecraft.getInstance().player;
                BlockPos h = com.krolasyon.bloodsea2.story.Stomach.heartPos();
                float yaw = (float) Math.toDegrees(Math.atan2(-(h.getX() + 0.5 - pl.getX()), h.getZ() + 0.5 - pl.getZ()));
                pl.setYRot(yaw);
                pl.setXRot(-10);
            });
            cue(40, () -> {
                shot("p_heart_close");
                BlockPos h = com.krolasyon.bloodsea2.story.Stomach.heartPos();
                StringBuilder b = new StringBuilder();
                for (int dx = -8; dx <= 8; dx++) b.append(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(Minecraft.getInstance().level.getBlockState(h.offset(dx, 0, 0)).getBlock()).getPath()).append(' ');
                BloodSea2.LOG.info("[AUTOTEST] heart row at {}: {}", h, b);
            });
            switch (ending) {
                case "white" -> {
                    cue(5, () -> cmd("bloodsea2 goto room"));
                    cue(80, () -> click(com.krolasyon.bloodsea2.story.Stomach.roomPos()));
                }
                case "tide" -> {
                    cue(5, () -> cmd("bloodsea2 blood 100"));
                    cue(20, () -> {
                        var s = Minecraft.getInstance().getSingleplayerServer();
                        var w = com.krolasyon.bloodsea2.story.Story.world(s);
                        tp(w.getInt("pool_x") + 0.5, w.getInt("pool_y") + 0.2, w.getInt("pool_z") + 0.5, 90, 0);
                    });
                }
                default -> {
                    cue(5, () -> cmd("item replace entity @s weapon.mainhand with bloodsea2:flame"));

                    cue(5, () -> {
                        BlockPos h = com.krolasyon.bloodsea2.story.Stomach.heartPos();
                        var pl = Minecraft.getInstance().player;
                        java.util.List<BlockPos> cand = new java.util.ArrayList<>();
                        for (BlockPos q : BlockPos.betweenClosed(h.offset(-5, -5, -5), h.offset(5, 5, 5))) cand.add(q.immutable());
                        cand.sort(java.util.Comparator.comparingDouble(q -> q.distToCenterSqr(pl.getEyePosition())));
                        for (BlockPos q : cand) {
                            if (Minecraft.getInstance().level.getBlockState(q).getBlock() == com.krolasyon.bloodsea2.registry.ModBlocks.HEART.get()) {
                                click(q);
                                BloodSea2.LOG.info("[AUTOTEST] clicked heart at {}", q);
                                break;
                            }
                        }
                    });
                }
            }
            cue(60, () -> shot("p_end_" + ending));
            cue(200, () -> shot("p_end_" + ending + "_screen"));
            cue(300, () -> shot("p_end_" + ending + "_screen2"));
            cue(5, () -> { if (Minecraft.getInstance().screen instanceof EndingScreen es) es.keyPressed(256, 0, 0); });
            cue(120, () -> { shot("p_after_" + ending); state("after ending"); });
            cue(20, () -> Minecraft.getInstance().stop());
        }
    }

    public static void tick() {
        if (mode == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            if (mode.contains("menu")) {
                if (mc.screen instanceof TitleScreen) {
                    menu++;
                    if (menu == 80) Screenshot.grab(mc.gameDirectory, "m_menu.png", mc.getMainRenderTarget(), c -> {});
                    if (menu == 82 && mc.screen instanceof TitleMenu tm) tm.forceEye();
                    if (menu == 150) Screenshot.grab(mc.gameDirectory, "m_menu_eye.png", mc.getMainRenderTarget(), c -> {});
                    if (menu == 160) mc.stop();
                }
                return;
            }
            if (!created && mc.screen instanceof TitleScreen && ++menu > 40) {
                created = true;
                try {
                    if (mode.contains("mp")) TestWorld.connect("127.0.0.1:25565");
                    else TestWorld.create("bloodsea2_test_" + System.currentTimeMillis() % 100000);
                } catch (Throwable t) {
                    BloodSea2.LOG.error("[AUTOTEST] world creation failed", t);
                    mc.stop();
                }
            }
            return;
        }
        n++;
        for (Object[] c : cues) if ((int) c[0] == n) {
            try { ((Runnable) c[1]).run(); } catch (Throwable t) { BloodSea2.LOG.error("[AUTOTEST] cue failed", t); }
        }
    }
}
