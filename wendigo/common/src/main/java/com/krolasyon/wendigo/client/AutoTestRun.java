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
        if (mc.level != null) for (var e : mc.level.entitiesForRendering())
            if (e instanceof com.krolasyon.wendigo.entity.CorpseEntity || e instanceof com.krolasyon.wendigo.entity.WendigoEntity)
                WendigoMod.LOG.info("[AUTOTEST]   {} at {} (player at {})", e.getType().getDescriptionId(), e.position(), mc.player.position());
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> {});
    }

    static double[] deathAt;

    /** stand `dist` from the nearest body, looking at it through a long lens */
    static void frameCorpse(double dist, int fov) {
        server(p -> {
            var cs = p.serverLevel().getEntitiesOfClass(com.krolasyon.wendigo.entity.CorpseEntity.class, p.getBoundingBox().inflate(96));
            if (cs.isEmpty()) return;
            var c = cs.stream().min(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(p))).get();
            double a = Math.toRadians(225);
            double x = c.getX() + Math.cos(a) * dist, z = c.getZ() + Math.sin(a) * dist;
            var g = com.krolasyon.wendigo.game.Senses.ground(p.serverLevel(), x, z);
            double dy = c.getY() + 0.4 - (g.getY() + 1.62 + 1.5);
            float yaw = (float) Math.toDegrees(Math.atan2(c.getZ() - z, c.getX() - x)) - 90f;
            float pitch = (float) -Math.toDegrees(Math.atan2(dy, dist));
            p.teleportTo(p.serverLevel(), x, g.getY() + 1.5, z, yaw, pitch);
        });
        Minecraft.getInstance().options.fov().set(fov);
    }

    /** the update's new things: a hunt and a meal, what is left after, a carcass found, a person eaten, a person taken */
    static void gore() {
        cue(140, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doWeatherCycle false");
            cmd("gamerule doImmediateRespawn true");
            cmd("gamerule doMobSpawning false");
            cmd("weather clear");
            cmd("time set 6000");
            cmd("wendigo set daytime true");
            cmd("wendigo set spawnRate 0");
            cmd("effect give @s resistance 99999 4 true");
            cmd("effect give @s saturation 99999 0 true");
            server(p -> {
                var l = p.serverLevel();
                var found = l.findClosestBiome3d(h -> h.is(Biomes.SNOWY_TAIGA) || h.is(Biomes.OLD_GROWTH_SPRUCE_TAIGA), p.blockPosition(), 6400, 32, 64);
                var b = found == null ? p.blockPosition() : found.getFirst();
                l.getChunk(b);
                // away from the cabin
                l.getChunk(b.offset(90, 0, 0));
                var g = com.krolasyon.wendigo.game.Senses.ground(l, b.getX() + 90.5, b.getZ() + 0.5);
                WendigoMod.LOG.info("[AUTOTEST] taiga at {}", g);
                p.teleportTo(l, g.getX() + 0.5, g.getY(), g.getZ() + 0.5, 0f, 8f);
            });
        });
        cue(100, () -> {
            cmd("fill ~-14 ~ ~-6 ~14 ~24 ~30 air");
            cmd("fill ~-14 ~-1 ~-6 ~14 ~-1 ~30 snow_block");
            cmd("fill ~-14 ~ ~-6 ~14 ~ ~30 snow");
            cmd("tp @s ~ ~ ~ 0 12");
            cmd("kill @e[type=!player]");
            cmd("kill @e[type=item]");
            Minecraft.getInstance().options.hideGui = true;
            Minecraft.getInstance().options.fov().set(45);
        });
        // a cow, and the Wendigo that kills it and eats it
        cue(60, () -> { cmd("summon cow ~ ~ ~8"); cmd("summon wendigo:wendigo ~5 ~ ~16"); });
        cue(40, () -> cmd("wendigo hunt"));
        cue(80, () -> { cmd("kill @e[type=item]"); shot("w_g_hunt"); });
        cue(40, () -> frameCorpse(17, 30));
        cue(40, () -> shot("w_g_feed1"));
        cue(100, () -> frameCorpse(17, 30));
        cue(40, () -> { shot("w_g_feed2"); cmd("wendigo memory"); });
        cue(160, () -> frameCorpse(17, 30));
        cue(40, () -> shot("w_g_feed3"));
        cue(120, () -> cmd("kill @e[type=wendigo:wendigo]"));
        cue(20, () -> frameCorpse(6, 50));
        cue(40, () -> { shot("w_g_remains"); cmd("wendigo memory"); });
        // a carcass left in the forest
        cue(40, () -> { cmd("tp @s ~ ~ ~ 180 20"); Minecraft.getInstance().options.fov().set(60); });
        cue(10, () -> { cmd("kill @e[type=item]"); cmd("wendigo omen"); });
        cue(40, () -> shot("w_g_omen"));
        // a person: it kills you, and you come back to find it eating you
        cue(20, () -> { cmd("tp @s ~ ~ ~ 0 20"); cmd("effect clear @s resistance"); cmd("summon wendigo:wendigo ~ ~ ~5"); });
        cue(30, () -> server(p -> {
            deathAt = new double[]{p.getX(), p.getY(), p.getZ()};
            var ws = p.serverLevel().getEntitiesOfClass(com.krolasyon.wendigo.entity.WendigoEntity.class, p.getBoundingBox().inflate(16));
            if (!ws.isEmpty()) p.hurt(p.damageSources().mobAttack(ws.get(0)), 1000f);
        }));
        cue(60, () -> server(p -> {
            p.teleportTo(p.serverLevel(), deathAt[0] - 12, deathAt[1] + 2, deathAt[2] - 12, -45f, 12f);
            Minecraft.getInstance().options.fov().set(30);
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 99999, 4, false, false));
        }));
        cue(20, () -> frameCorpse(17, 30));
        cue(40, () -> shot("w_g_player1"));
        cue(160, () -> frameCorpse(17, 30));
        cue(40, () -> { shot("w_g_player2"); cmd("wendigo memory"); });
        cue(200, () -> frameCorpse(17, 30));
        cue(40, () -> { shot("w_g_player3"); cmd("wendigo memory"); });
        cue(10, () -> cmd("kill @e[type=wendigo:wendigo]"));
        // taken: carried off; then fighting free
        cue(20, () -> { Minecraft.getInstance().options.fov().set(70); cmd("tp @s ~ ~ ~ 0 0"); cmd("summon wendigo:wendigo ~ ~ ~3"); });
        cue(30, () -> { cmd("wendigo grab"); Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); });
        cue(40, () -> shot("w_g_carry1"));
        cue(60, () -> shot("w_g_carry2"));
        cue(10, () -> Minecraft.getInstance().options.keyShift.setDown(true));
        cue(160, () -> { Minecraft.getInstance().options.keyShift.setDown(false); shot("w_g_free"); });
        cue(20, () -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        // the rest: let it live a while, to see what it says now that it has eaten
        cue(40, () -> { Minecraft.getInstance().options.hideGui = false; cmd("kill @e[type=wendigo:wendigo]"); cmd("wendigo here"); });
        for (int i = 0; i < 12; i++) {
            final int k = i;
            cue(100, () -> { if (k % 4 == 3) cmd("tp @s ~ ~ ~ ~180 0"); shot("w_g_live_" + k); });
        }
        cue(20, () -> Minecraft.getInstance().stop());
    }

    static void build(String mode) {
        if (mode.equals("gore")) { gore(); return; }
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
