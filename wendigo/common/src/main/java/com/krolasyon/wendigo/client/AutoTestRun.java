package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.WendigoMod;
import com.krolasyon.wendigo.compat.TestWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.biome.Biomes;

import java.util.ArrayList;
import java.util.List;

/** Development only: makes a world, goes to a snowy taiga at night, shows the Wendigo and lets it hunt, taking pictures. */
final class AutoTestRun {
    private AutoTestRun() {}

    static int menu, clock, at;
    static boolean created, built;
    static final List<Object[]> cues = new ArrayList<>();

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

    static void server(java.util.function.Consumer<ServerPlayer> f) {
        Minecraft mc = Minecraft.getInstance();
        var s = mc.getSingleplayerServer();
        if (s == null || mc.player == null) return;
        s.execute(() -> { ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID()); if (p != null) f.accept(p); });
    }

    /** stand at an offset from the world spawn (the cabin's door) */
    static void at(double dx, double dy, double dz, float yaw, float pitch) {
        server(p -> {
            var sp = p.serverLevel().getSharedSpawnPos();
            p.teleportTo(p.serverLevel(), sp.getX() + 0.5 + dx, sp.getY() + dy, sp.getZ() + 0.5 + dz, yaw, pitch);
        });
    }

    static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        WendigoMod.LOG.info("[AUTOTEST] shot {}", name);
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> {});
    }

    static void build(String mode) {
        // where a new world starts: the cabin in the frozen forest
        cue(140, () -> { Minecraft.getInstance().options.hideGui = true; Minecraft.getInstance().getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE); });
        cue(20, () -> shot("w_camp_door"));
        cue(5, () -> at(0, 4, 9, 180, 16));
        cue(30, () -> shot("w_camp_view"));
        cue(5, () -> at(9, 3, 0, 120, 15));
        cue(30, () -> shot("w_camp_side"));
        cue(5, () -> at(0, 0, -4, 180, 18));
        cue(30, () -> shot("w_camp_inside"));
        cue(5, () -> at(0, 0, -3, 90, 25));
        cue(30, () -> shot("w_camp_inside2"));
        cue(5, () -> Minecraft.getInstance().options.hideGui = false);
        cue(200, () -> {
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doWeatherCycle false");
            cmd("weather clear");
            cmd("effect give @s resistance 99999 4 true");
            cmd("effect give @s regeneration 99999 2 true");
            cmd("effect give @s saturation 99999 0 true");
            server(p -> {
                var l = p.serverLevel();
                var found = l.findClosestBiome3d(h -> h.is(Biomes.SNOWY_TAIGA) || h.is(Biomes.OLD_GROWTH_SPRUCE_TAIGA), p.blockPosition(), 6400, 32, 64);
                if (found == null) { WendigoMod.LOG.info("[AUTOTEST] no taiga"); return; }
                var b = found.getFirst();
                l.getChunk(b);
                var g = com.krolasyon.wendigo.game.Senses.ground(l, b.getX() + 0.5, b.getZ() + 0.5);
                WendigoMod.LOG.info("[AUTOTEST] taiga at {}", g);
                p.teleportTo(l, g.getX() + 0.5, g.getY(), g.getZ() + 0.5, 0f, 0f);
            });
        });
        cue(100, () -> {
            cmd("fill ~-10 ~ ~-4 ~10 ~24 ~18 air");
            cmd("fill ~-10 ~-1 ~-4 ~10 ~-1 ~18 snow_block");
            cmd("tp @s ~ ~ ~ 0 8");
            Minecraft mc = Minecraft.getInstance();
            mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            mc.options.hideGui = true;
        });
        cue(100, () -> cmd("time set 6000"));
        cue(60, () -> cmd("summon wendigo:wendigo ~ ~ ~7 {NoAI:1b,Rotation:[180f,0f]}"));
        cue(80, () -> shot("w_day_model"));
        String[] poses = {"sprint", "scream", "crouch", "hide", "beckon", "stalk", "mimic"};
        for (String a : poses) {
            cue(10, () -> cmd("wendigo anim " + a));
            cue(a.equals("scream") ? 22 : 40, () -> shot("w_pose_" + a));
        }
        cue(10, () -> cmd("wendigo anim none"));
        cue(10, () -> cmd("execute as @e[type=wendigo:wendigo] at @s run tp @s ~ ~ ~ 120 0"));
        cue(20, () -> shot("w_day_side"));
        cue(10, () -> { cmd("time set 18000"); cmd("effect give @s night_vision 99999 0 true"); });
        cue(80, () -> shot("w_night_vision"));
        cue(10, () -> cmd("effect clear @s night_vision"));
        cue(60, () -> shot("w_night_fog"));
        cue(10, () -> cmd("kill @e[type=wendigo:wendigo]"));
        // now a live one: let it hunt for a while
        cue(40, () -> { Minecraft.getInstance().options.hideGui = false; cmd("wendigo summon"); cmd("tp @s ~ ~ ~ 0 0"); });
        for (int i = 0; i < 24; i++) {
            final int k = i;
            cue(100, () -> {
                // turn round now and then, as a nervous player would
                if (k % 4 == 3) cmd("tp @s ~ ~ ~ ~180 0");
                if (k == 2 || k == 6) cmd("wendigo voice test");
                shot("w_hunt_" + k);
            });
        }
        cue(20, () -> Minecraft.getInstance().stop());
    }

    static void tick(String mode) {
        Minecraft mc = Minecraft.getInstance();
        if (!created) {
            if ((mc.screen instanceof TitleScreen || (mc.screen != null && mc.screen.getClass().getSimpleName().contains("Onboarding"))) && ++menu > 40) {
                created = true;
                TestWorld.create("wendigo_test_" + System.currentTimeMillis() % 100000);
            }
            return;
        }
        if (mc.player == null || mc.level == null) return;
        if (!built) { built = true; build(mode); }
        clock++;
        while (!cues.isEmpty() && (int) cues.get(0)[0] <= clock) ((Runnable) cues.remove(0)[1]).run();
    }
}
