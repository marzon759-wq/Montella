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

    static double[] O;

    /** put the camera at origin+(x,y,z) (eye height y), looking at origin+(tx,ty,tz) */
    static void cam(double x, double y, double z, double tx, double ty, double tz) {
        server(p -> {
            double dx = tx - x, dy = ty - y, dz = tz - z;
            float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
            float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
            p.teleportTo(p.serverLevel(), O[0] + x, O[1] + y - 1.62, O[2] + z, yaw, pitch);
            if (y > 1.7) {
                // hold the camera where it was put: up in the air it would otherwise drop to the ground
                p.getAbilities().mayfly = true;
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
            }
        });
    }

    static void wendigo(double x, double z, float yaw, String anim) {
        cmd("wendigo remove");
        cmd(String.format(java.util.Locale.ROOT, "summon wendigo:wendigo %.1f %.1f %.1f {NoAI:1b,Rotation:[%.0ff,0f]}", O[0] + x, O[1], O[2] + z, yaw));
        cmd("wendigo anim " + anim);
    }

    static void corpse(double x, double z, String kind, float eaten, float yaw, boolean person) {
        server(p -> {
            var c = com.krolasyon.wendigo.entity.CorpseEntity.left(p.serverLevel(), new net.minecraft.world.phys.Vec3(O[0] + x, O[1], O[2] + z), kind, eaten, yaw);
            if (c != null && person) c.setOwner(p.getUUID() + "|" + p.getGameProfile().getName());
        });
    }

    /** pictures for the mod's page: close, at full size, no interface */
    static void promo() {
        stage();
        promoShots();
    }

    /** the same Wendigo starved, half fed and gorged: side on, the whole of it */
    static void grow() {
        stage();
        cue(10, () -> { cmd("wendigo forget"); wendigo(0, 8, 90, "idle"); cam(-11, 3.2, 8, 0, 3.0, 8); });
        cue(140, () -> shot("g_0"));
        cue(5, () -> cmd("wendigo feed 10"));
        cue(80, () -> shot("g_1"));
        cue(5, () -> cmd("wendigo feed 50"));
        cue(80, () -> shot("g_2"));
        cue(5, () -> { cmd("wendigo anim stare"); cam(-5, 2.2, 4, 0, 4.2, 8); });
        cue(60, () -> shot("g_2face"));
        cue(5, () -> { cmd("wendigo anim walk"); cam(-11, 3.2, 8, 0, 3.0, 8); });
        cue(60, () -> { shot("g_2walk"); cmd("wendigo memory"); });
        cue(40, () -> Minecraft.getInstance().stop());
    }

    /** the three things it becomes: starved, fed, a giant; then a giant coming for you through the trees */
    static void stages() {
        stage();
        cue(10, () -> { cmd("wendigo forget"); cmd("wendigo set omens false"); wendigo(0, 8, 90, "idle"); body(1f); });
        cue(120, () -> { shot("s0"); cmd("wendigo memory"); });
        cue(5, () -> back(1f));
        cue(30, () -> shot("s0_back"));
        cue(5, () -> { cmd("wendigo anim stare"); face(1f); });
        cue(40, () -> shot("s0_face"));
        cue(5, () -> { cmd("wendigo feed 10"); cmd("wendigo anim idle"); body(1.245f); });
        cue(80, () -> { shot("s1"); cmd("wendigo memory"); });
        cue(5, () -> back(1.245f));
        cue(30, () -> shot("s1_back"));
        cue(5, () -> { cmd("wendigo anim stare"); face(1.245f); });
        cue(40, () -> shot("s1_face"));
        cue(5, () -> { cmd("wendigo feed 20"); cmd("wendigo anim idle"); back(1.43f); });
        cue(14, () -> shot("s2_sprout"));
        cue(26, () -> shot("s2_sprout2"));
        cue(60, () -> { shot("s2_back"); cmd("wendigo memory"); });
        cue(5, () -> body(1.43f));
        cue(30, () -> shot("s2"));
        cue(5, () -> { cmd("wendigo anim stare"); face(1.43f); });
        cue(40, () -> shot("s2_face"));
        cue(5, () -> { cmd("wendigo anim run"); body(1.43f); });
        cue(40, () -> shot("s2_run"));
        // a giant coming through the trees
        cue(5, () -> {
            cmd("wendigo remove");
            cmd("gamerule mobGriefing true");
            int bx = (int) Math.floor(O[0]), by = (int) O[1], bz = (int) Math.floor(O[2]);
            cmd(String.format(java.util.Locale.ROOT, "fill %d %d %d %d %d %d air", bx - 9, by, bz + 16, bx + 9, by + 20, bz + 32));
            cmd(String.format(java.util.Locale.ROOT, "fill %d %d %d %d %d %d snow_block", bx - 9, by - 1, bz + 16, bx + 9, by - 1, bz + 32));
            for (int x = -3; x <= 3; x += 3)
                for (int z = 9; z <= 17; z += 4) {
                    int tx = bx + x, tz = bz + z + (x == 0 ? 2 : 0);
                    cmd(String.format(java.util.Locale.ROOT, "fill %d %d %d %d %d %d minecraft:spruce_leaves keep", tx - 1, by + 2, tz - 1, tx + 1, by + 8, tz + 1));
                    cmd(String.format(java.util.Locale.ROOT, "fill %d %d %d %d %d %d minecraft:spruce_log replace", tx, by, tz, tx, by + 7, tz));
                }
            cam(1.5, 1.62, -1, 0, 3.5, 16);
        });
        cue(20, () -> { trees("before"); cmd(String.format(java.util.Locale.ROOT, "summon wendigo:wendigo %.1f %.1f %.1f", O[0], O[1], O[2] + 24)); });
        cue(20, () -> { cmd("wendigo disguise Steve"); });
        cue(10, () -> cmd("damage @e[type=wendigo:wendigo,limit=1] 1 minecraft:player_attack by @p"));
        cue(60, () -> probe("chase"));
        for (int i = 0; i < 9; i++) { int n = i; cue(15, () -> { shot("s2_chase" + n); probe("chase"); }); }
        cue(10, () -> trees("during"));
        for (int i = 0; i < 4; i++) cue(20, () -> probe("chase"));
        cue(5, () -> trees("after"));
        cue(20, () -> Minecraft.getInstance().stop());
    }

    static String fmt(String f, Object... a) { return String.format(java.util.Locale.ROOT, f, a); }

    /** a spruce made of blocks at origin+(x, z): trunk h high, leaves from 3 up */
    static void tree(int x, int z, int h) {
        int bx = (int) Math.floor(O[0]) + x, by = (int) O[1], bz = (int) Math.floor(O[2]) + z;
        cmd(fmt("fill %d %d %d %d %d %d minecraft:spruce_leaves keep", bx - 2, by + 4, bz - 2, bx + 2, by + 6, bz + 2));
        cmd(fmt("fill %d %d %d %d %d %d minecraft:spruce_leaves keep", bx - 1, by + 7, bz - 1, bx + 1, by + h, bz + 1));
        cmd(fmt("fill %d %d %d %d %d %d minecraft:spruce_log replace", bx, by, bz, bx, by + h - 1, bz));
    }

    static void wendigos(String what) {
        server(p -> {
            for (var w : p.serverLevel().getEntitiesOfClass(com.krolasyon.wendigo.entity.WendigoEntity.class, p.getBoundingBox().inflate(64)))
                WendigoMod.LOG.info("[RAID] {}: state={} pos={} dist={} anim={} ground={} nav={} path={} dm={}", what, w.state(), w.position(), String.format("%.1f", w.distanceTo(p)),
                        w.loopAnim(), w.onGround(), w.getNavigation().isInProgress(), w.getNavigation().getPath() == null ? "-" : w.getNavigation().getPath().getTarget() + " reach=" + w.getNavigation().getPath().canReach(),
                        w.getDeltaMovement());
        });
    }

    static void count(String what) {
        server(p -> {
            int tracks = 0, bloody = 0, claws = 0;
            var l = p.serverLevel();
            for (int x = -10; x <= 10; x++) for (int y = -1; y <= 6; y++) for (int z = -7; z <= 17; z++) {
                var st = l.getBlockState(net.minecraft.core.BlockPos.containing(O[0] + x, O[1] + y, O[2] + z));
                if (st.is(com.krolasyon.wendigo.registry.ModBlocks.TRACK.get())) { tracks++; if (st.getValue(com.krolasyon.wendigo.block.TrackBlock.BLOODY)) bloody++; }
                if (st.is(com.krolasyon.wendigo.registry.ModBlocks.CLAW_MARKS.get())) claws++;
            }
            WendigoMod.LOG.info("[SIGNS] {}: tracks={} bloody={} claws={}", what, tracks, bloody, claws);
        });
    }

    /** the signs it leaves, and the camp: the fire put out, then the door, the window, the roof */
    static void raid() {
        stage();
        cue(10, () -> { cmd("wendigo set daytime true"); cmd("wendigo forget"); cmd("wendigo set omens false"); cmd("gamerule randomTickSpeed 0"); });
        // prints: it runs a cow down across the clearing, eats, and walks off with blood on it
        cue(10, () -> { cmd(fmt("summon cow %.1f %.1f %.1f", O[0] - 7, O[1], O[2] - 4)); cmd(fmt("summon wendigo:wendigo %.1f %.1f %.1f", O[0] + 7, O[1], O[2] + 15)); });
        cue(20, () -> cmd("wendigo hunt"));
        cue(160, () -> { count("hunted"); wendigos("feeding"); });
        // with blood on it, after another
        cue(120, () -> { cmd("kill @e[type=wendigo:corpse]"); cmd(fmt("summon sheep %.1f %.1f %.1f", O[0] + 7, O[1], O[2] + 14)); });
        cue(10, () -> cmd("wendigo hunt"));
        cue(160, () -> { count("walked off"); cmd("wendigo remove"); cmd("kill @e[type=item]"); cam(0, 16, 4, 0, 0, 5.5); });
        cue(40, () -> shot("r_tracks"));
        cue(5, () -> cam(-2, 3.2, -4, 0, 0, 4));
        cue(30, () -> shot("r_tracks2"));
        // claw marks on a tree
        cue(5, () -> {
            tree(-6, 2, 9);
            cmd(fmt("summon wendigo:wendigo %.1f %.1f %.1f {NoAI:1b}", O[0] - 4.5, O[1], O[2] + 2.5));
        });
        cue(20, () -> server(p -> {
            for (var w : p.serverLevel().getEntitiesOfClass(com.krolasyon.wendigo.entity.WendigoEntity.class, p.getBoundingBox().inflate(64)))
                WendigoMod.LOG.info("[SIGNS] scratched: {}", w.scratch(p.serverLevel(), p));
        }));
        cue(10, () -> { count("scratched"); cmd("wendigo remove"); cam(-2.5, 2.6, 4.5, -6, 2.6, 2); });
        cue(30, () -> shot("r_claws"));
        // a carcass hung in the trees
        cue(5, () -> {
            tree(-6, 9, 9);
            tree(-2, 14, 10);
            cam(-4, 1.62, -1, -4, 1.62, 12);
        });
        cue(20, () -> { com.krolasyon.wendigo.game.Spawner.hangNext = true; cmd("wendigo omen"); });
        cue(20, () -> server(p -> {
            for (var c : p.serverLevel().getEntitiesOfClass(com.krolasyon.wendigo.entity.CorpseEntity.class, p.getBoundingBox().inflate(64)))
                WendigoMod.LOG.info("[SIGNS] carcass {} at {} hang={}", c.getKind(), c.position(), c.getHang());
        }));
        cue(10, () -> frameCorpse(5, 60));
        cue(40, () -> shot("r_hung"));
        cue(5, () -> frameCorpse(9, 50));
        cue(30, () -> shot("r_hung2"));
        // the cabin: planks, a door to the north, a window to the west, snow on the roof; a campfire by the east wall
        cue(5, () -> {
            cabin();
            // inside, by the window, the fire at your back through the wall
            cam(1, 1.62, 7, -3, 1.8, 7);
            cmd(fmt("summon wendigo:wendigo %.1f %.1f %.1f", O[0] + 8, O[1], O[2] - 3));
        });
        campTail();
    }

    static void cabin() {
            cmd("kill @e[type=wendigo:corpse]");
            int bx = (int) Math.floor(O[0]), by = (int) O[1], bz = (int) Math.floor(O[2]);
            cmd(fmt("fill %d %d %d %d %d %d air", bx - 10, by, bz - 6, bx + 9, by + 14, bz + 16));
            cmd(fmt("fill %d %d %d %d %d %d snow", bx - 10, by, bz - 6, bx + 9, by, bz + 16));
            cmd(fmt("fill %d %d %d %d %d %d spruce_planks", bx - 3, by, bz + 4, bx + 3, by + 2, bz + 10));
            cmd(fmt("fill %d %d %d %d %d %d air", bx - 2, by, bz + 5, bx + 2, by + 2, bz + 9));
            cmd(fmt("fill %d %d %d %d %d %d spruce_planks", bx - 4, by + 3, bz + 3, bx + 4, by + 3, bz + 11));
            cmd(fmt("fill %d %d %d %d %d %d snow", bx - 4, by + 4, bz + 3, bx + 4, by + 4, bz + 11));
            cmd(fmt("setblock %d %d %d spruce_door[facing=south,half=lower]", bx, by, bz + 4));
            cmd(fmt("setblock %d %d %d spruce_door[facing=south,half=upper]", bx, by + 1, bz + 4));
            cmd(fmt("fill %d %d %d %d %d %d glass_pane[north=true,south=true]", bx - 3, by + 1, bz + 7, bx - 3, by + 2, bz + 7));
            cmd(fmt("setblock %d %d %d campfire[lit=true]", bx + 5, by, bz + 7));
            tree(-8, 0, 9);
            tree(7, 14, 9);
            tree(-7, 15, 10);
    }

    static void campTail() {
        for (int i = 0; i < 10; i++) cue(40, () -> wendigos("camp"));
        cue(5, () -> server(p -> WendigoMod.LOG.info("[RAID] campfire lit={}", p.serverLevel().getBlockState(net.minecraft.core.BlockPos.containing(O[0] + 5, O[1], O[2] + 7)).getValue(net.minecraft.world.level.block.CampfireBlock.LIT))));
        for (int i = 0; i < 6; i++) cue(40, () -> wendigos("after fire"));
        // a face at the window
        cue(5, () -> { cmd("wendigo raid window"); cam(-0.5, 1.62, 7, 1, 1.62, 7); });
        for (int i = 0; i < 16; i++) { int n = i; cue(12, () -> { wendigos("window"); if (n == 6) cam(1.5, 1.62, 7, -3, 1.9, 7); if (n >= 7) shot("r_window" + n); }); }
        // on the roof, right over you
        cue(40, () -> { cmd("wendigo raid roof"); cam(0, 1.62, 7, 0.3, 3, 7.6); });
        for (int i = 0; i < 4; i++) { int n = i; cue(30, () -> { wendigos("roof"); shot("r_roof" + n); }); }
        cue(5, () -> cam(6, 2.5, -2, 0, 4.5, 7));
        cue(6, () -> shot("r_roof_out"));
        cue(30, () -> { wendigos("roof seen"); shot("r_roof_out2"); });
        // and the door
        cue(60, () -> { cam(0, 1.62, 8, 0, 1.6, 4); cmd("wendigo raid door"); });
        for (int i = 0; i < 10; i++) cue(40, () -> wendigos("door"));
        cue(5, () -> { count("door"); cmd("wendigo remove"); cam(-2, 2.0, -1.5, 0, 1.2, 4); });
        cue(30, () -> shot("r_door"));
        cue(20, () -> { cam(-6, 2.2, 1, 0, 2, 7); });
        cue(30, () -> shot("r_cabin"));
        cue(20, () -> Minecraft.getInstance().stop());
    }

    /** only the roof and the window, quickly */
    static void roofOnly() {
        stage();
        cue(10, () -> { cmd("wendigo set daytime true"); cmd("wendigo forget"); cmd("wendigo set omens false"); cabin(); cam(1, 1.62, 7, -3, 1.8, 7); });
        cue(10, () -> { cmd(fmt("summon wendigo:wendigo %.1f %.1f %.1f", O[0] + 8, O[1], O[2] - 3));
            cmd(fmt("setblock %d %d %d campfire[lit=false]", (int) Math.floor(O[0]) + 5, (int) O[1], (int) Math.floor(O[2]) + 7)); });
        cue(20, () -> { cmd("wendigo raid roof"); cam(0, 1.62, 7, 0.3, 3, 7.6); });
        for (int i = 0; i < 8; i++) { int n = i; cue(20, () -> { wendigos("roof"); if (n % 2 == 1) shot("q_roof" + n); }); }
        cue(5, () -> cam(6, 2.5, -2, 0, 4.5, 7));
        for (int i = 0; i < 4; i++) { int n = i; cue(10, () -> { wendigos("roof seen"); shot("q_roof_out" + n); }); }
        cue(60, () -> { wendigos("after leap"); cam(1.5, 1.62, 7, -3, 1.9, 7); });
        cue(10, () -> cmd("wendigo raid window"));
        for (int i = 0; i < 8; i++) { int n = i; cue(25, () -> { wendigos("window"); if (n >= 3) shot("q_window" + n); }); }
        cue(20, () -> Minecraft.getInstance().stop());
    }

    static void body(float k) { cam(-6.5 * k, 2.0 * k, 8 - 3.2 * k, 0, 2.0 * k, 8); }
    static void back(float k) { cam(3.8 * k, 3.6 * k, 8 + 4.2 * k, 0, 2.8 * k, 8); }
    static void face(float k) { cam(-2.9 * k, 3.3 * k, 8 - 0.9 * k, 0, 3.25 * k, 8); }

    static void trees(String when) {
        server(p -> {
            int logs = 0, leaves = 0;
            var l = p.serverLevel();
            for (int x = -4; x <= 4; x++) for (int y = 0; y < 14; y++) for (int z = 6; z <= 22; z++) {
                var st = l.getBlockState(net.minecraft.core.BlockPos.containing(O[0] + x, O[1] + y, O[2] + z));
                if (st.is(net.minecraft.tags.BlockTags.LOGS)) logs++;
                if (st.is(net.minecraft.tags.BlockTags.LEAVES)) leaves++;
            }
            com.krolasyon.wendigo.WendigoMod.LOG.info("[STAGES] trees {}: logs={} leaves={}", when, logs, leaves);
        });
    }

    /** it comes as someone it has ate, walks up, and opens; then again, and is struck */
    static void disguise() {
        stage();
        cue(10, () -> {
            Minecraft.getInstance().options.hideGui = true;
            cmd("wendigo set daytime true");
            cmd("wendigo remove");
            cam(0, 1.62, 0, 0, 1.6, 10);
            cmd("summon wendigo:wendigo ~ ~ ~9");
        });
        cue(30, () -> { cmd("wendigo disguise Alex"); probe("start"); });
        cue(25, () -> { look(); shot("t_0"); cmd("damage @e[type=wendigo:wendigo,limit=1] 1 minecraft:player_attack by @p"); });
        int[] at = {5, 6, 6, 5, 3, 3, 3, 3, 4, 5, 6};
        for (int i = 0; i < at.length; i++) {
            int n = i + 1;
            cue(at[i], () -> { if (n == 1) look(); shot("t_" + n); probe("tear " + n); });
        }
        cue(20, () -> { look(); shot("t_end"); probe("end"); });
        // and once more, found out by walking up to it in someone's shape
        cue(20, () -> { cmd("wendigo remove"); cam(0, 1.62, 0, 0, 1.6, 10); cmd("summon wendigo:wendigo ~ ~ ~16"); });
        cue(30, () -> { cmd("wendigo disguise Steve"); probe("start2"); Minecraft.getInstance().options.hideGui = false; });
        cue(30, () -> { look(); Minecraft.getInstance().options.hideGui = false; shot("d_far"); probe("far"); });
        cue(40, () -> { look(); probe("near"); });
        cue(30, () -> { probe("after"); });
        cue(40, () -> Minecraft.getInstance().stop());
    }

    static void look() { cmd("tp @s ~ ~ ~ facing entity @e[type=wendigo:wendigo,limit=1] eyes"); }

    static void probe(String what) {
        server(p -> {
            for (var w : p.serverLevel().getEntitiesOfClass(com.krolasyon.wendigo.entity.WendigoEntity.class, p.getBoundingBox().inflate(64)))
                com.krolasyon.wendigo.WendigoMod.LOG.info("[DISGUISE] {}: disguised={} as={} state={} dist={} height={} nav={} spd={} attr={} gs={} pos={} hc={} wanted={} grief={} me={} cam={}", what, w.isDisguised(),
                        w.getDisguise().isEmpty() ? "-" : w.getDisguise().split("\\|")[1], w.state(), String.format("%.1f", w.distanceTo(p)),
                        String.format("%.2f", w.getBbHeight()), w.getNavigation().isInProgress(), String.format("%.3f", w.getDeltaMovement().horizontalDistance()),
                        w.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED), w.getSpeed(), w.blockPosition(), w.horizontalCollision, w.getMoveControl().hasWanted(),
                        p.serverLevel().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING), p.blockPosition(),
                        Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
        });
    }

    static void stage() {
        cue(140, () -> {
            Minecraft.getInstance().getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            for (String c : new String[]{"gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "gamerule doMobSpawning false",
                    "weather clear", "time set 7000", "wendigo set spawnRate 0", "effect give @s resistance 99999 4 true", "effect give @s saturation 99999 0 true"}) cmd(c);
            server(p -> {
                var l = p.serverLevel();
                var found = l.findClosestBiome3d(h -> h.is(Biomes.SNOWY_TAIGA) || h.is(Biomes.OLD_GROWTH_SPRUCE_TAIGA), p.blockPosition(), 6400, 32, 64);
                var b = (found == null ? p.blockPosition() : found.getFirst()).offset(-70, 0, 40);
                l.getChunk(b);
                var g = com.krolasyon.wendigo.game.Senses.ground(l, b.getX() + 0.5, b.getZ() + 0.5);
                O = new double[]{g.getX() + 0.5, g.getY(), g.getZ() + 0.5};
                p.teleportTo(l, O[0], O[1], O[2], 0f, 0f);
            });
        });
        cue(80, () -> {
            // a clearing with the forest standing round it
            cmd("fill ~-9 ~ ~-6 ~9 ~20 ~16 air");
            cmd("fill ~-9 ~-1 ~-6 ~9 ~-1 ~16 snow_block");
            cmd("fill ~-9 ~ ~-6 ~9 ~ ~16 snow");
            cmd("kill @e[type=!player]");
            Minecraft mc = Minecraft.getInstance();
            mc.options.hideGui = true;
            mc.options.fov().set(60);
        });
    }

    static void promoShots() {
        // its face, from below: for the logo
        cue(40, () -> { wendigo(0, 6, 180, "stare"); cam(0, 2.2, 3.3, 0, 3.15, 6); });
        cue(60, () -> shot("p_face"));
        cue(5, () -> { cmd("wendigo anim mimic"); cam(0.6, 2.6, 4.0, 0, 3.1, 6); });
        cue(50, () -> shot("p_face2"));
        // the scream, the whole of it
        cue(5, () -> { wendigo(0, 9, 180, "scream"); cam(0, 1.7, 0, 0, 2.2, 9); });
        cue(26, () -> shot("p_scream"));
        cue(5, () -> { wendigo(-1, 10, 200, "stalk"); cam(2, 1.7, 0, -1, 1.8, 10); });
        cue(40, () -> shot("p_stalk"));
        cue(5, () -> { wendigo(0, 11, 180, "beckon"); cam(0, 1.7, 0, 0, 2.4, 11); });
        cue(40, () -> shot("p_beckon"));
        // eating, among the blood
        cue(5, () -> {
            cmd("kill @e[type=wendigo:corpse]");
            corpse(0.3, 6.2, "minecraft:cow", 0.45f, 70f, false);
            wendigo(0.4, 7.4, 180, "feed");
            cam(-3.4, 2.2, 2.2, 0.2, 1.2, 6.6);
        });
        cue(60, () -> shot("p_feed"));
        cue(5, () -> cam(3.6, 1.8, 3.4, 0.2, 1.4, 6.6));
        cue(40, () -> shot("p_feed2"));
        // what is left of a friend
        cue(5, () -> {
            cmd("wendigo remove");
            cmd("kill @e[type=wendigo:corpse]");
            corpse(0, 5, "player", 0.5f, 120f, true);
            cam(-1.5, 2.4, 1.8, 0, 0.3, 5);
        });
        cue(50, () -> shot("p_remains_player"));
        cue(5, () -> { cmd("kill @e[type=wendigo:corpse]"); corpse(0, 4, "minecraft:sheep", 0.85f, 30f, false); cam(1.2, 1.6, 2.0, 0, 0.2, 4); });
        cue(50, () -> { cmd("kill @e[type=item]"); });
        cue(10, () -> shot("p_bones"));
        // taken
        cue(5, () -> { cmd("kill @e[type=wendigo:corpse]"); wendigo(0, 4, 180, "carry"); cam(0, 1.7, 0, 0, 2, 4); });
        cue(20, () -> cmd("ride @s mount @e[type=wendigo:wendigo,limit=1]"));
        cue(10, () -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
        cue(50, () -> shot("p_carry"));
        cue(5, () -> { cmd("ride @s dismount"); Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); });
        // night, by the fire
        cue(10, () -> {
            cmd("time set 18000");
            cmd(String.format(java.util.Locale.ROOT, "setblock %.0f %.0f %.0f lantern", Math.floor(O[0]) + 2, O[1], Math.floor(O[2]) + 4));
            wendigo(0.5, 9, 180, "stare");
            cam(0.5, 1.7, -1, 0.5, 2.6, 9);
        });
        cue(100, () -> shot("p_night_fire"));
        cue(5, () -> { wendigo(3, 10, 200, "hide"); });
        cue(60, () -> shot("p_night_hide"));
        cue(20, () -> Minecraft.getInstance().stop());
    }

    static void build(String mode) {
        if (mode.equals("gore")) { gore(); return; }
        if (mode.equals("promo")) { promo(); return; }
        if (mode.equals("grow")) { grow(); return; }
        if (mode.equals("disguise")) { disguise(); return; }
        if (mode.equals("stages")) { stages(); return; }
        if (mode.equals("raid")) { raid(); return; }
        if (mode.equals("roof")) { roofOnly(); return; }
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
