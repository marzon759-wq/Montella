package com.krolasyon.shadowpet.dev;

import com.krolasyon.shadowpet.ShadowPet;
import com.krolasyon.shadowpet.client.ClientSetup;
import com.krolasyon.shadowpet.compat.TestWorld;
import com.krolasyon.shadowpet.entity.Anim;
import com.krolasyon.shadowpet.entity.Mode;
import com.krolasyon.shadowpet.entity.ShadowEntity;
import com.krolasyon.shadowpet.game.ShadowData;
import com.krolasyon.shadowpet.game.ShadowManager;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Development only, and inactive unless the game is started with -Dshadowpet.autotest=&lt;mode&gt;: makes a world,
 * puts the shadow through its poses and abilities, checks the results in the log ("[AUTOTEST] CHECK ...") and takes
 * screenshots. Modes: "full" (everything), "shots" (pictures only), "video" (with "full": half speed, captions),
 * "promo" (pictures for the mod page, in a clearing of the real landscape).
 */
public final class AutoTest {
    private AutoTest() {}

    private static String mode;
    private static int clock, at;
    private static boolean created;
    private static final List<Object[]> cues = new ArrayList<>();
    private static final double[] mem = new double[12];

    public static void init() {
        mode = System.getProperty("shadowpet.autotest");
        if (mode == null || mode.isEmpty()) { mode = null; return; }
        ShadowPet.LOG.info("[AUTOTEST] mode {}", mode);
        video = mode.contains("video");
        if (mode.contains("promo")) promo(); else build();
    }

    private static void cue(int delay, Runnable r) { at += video ? delay * 2 : delay; cues.add(new Object[]{at, r}); }

    private static void log(String s) { ShadowPet.LOG.info("[AUTOTEST] {}", s); }

    private static void check(String name, boolean ok, String detail) {
        ShadowPet.LOG.info("[AUTOTEST] CHECK {} {} {}", name, ok ? "PASS" : "FAIL", detail);
        if (video) {
            String line = (ok ? "\u00a7a\u2714 " : "\u00a7c\u2718 ") + name + (ok ? " PASS" : " FAIL") + (detail.isEmpty() ? "" : "\u00a77  " + detail);
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().gui.getChat().addMessage(net.minecraft.network.chat.Component.literal(line)));
        }
    }

    /** video mode: everything runs at half speed, with a caption in chat for each part */
    private static boolean video;

    private static void caption(String text) {
        if (!video) return;
        cue(1, () -> {
            log("caption " + text);
            Minecraft.getInstance().gui.getChat().addMessage(net.minecraft.network.chat.Component.literal("\u00a76\u00a7l\u25b6 " + text));
        });
    }

    private static void cmd(String c) { server(p -> p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), c)); }

    private static void server(Consumer<ServerPlayer> f) {
        Minecraft mc = Minecraft.getInstance();
        var s = mc.getSingleplayerServer();
        if (s == null || mc.player == null) return;
        s.execute(() -> { ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID()); if (p != null) f.accept(p); });
    }

    /** back onto the test platform, dz blocks south of its centre, looking north */
    private static void home(double dz) {
        server(p -> p.teleportTo(p.serverLevel(), mem[9], mem[10], mem[11] + dz, 180f, 10f));
    }

    /** the server player, for wait conditions (read from the client thread; good enough for a dev test) */
    private static ServerPlayer player() {
        Minecraft mc = Minecraft.getInstance();
        var s = mc.getSingleplayerServer();
        return s == null || mc.player == null ? null : s.getPlayerList().getPlayer(mc.player.getUUID());
    }

    private static int waited;

    /** every run starts from a fresh world, so nothing (cooldowns, experience) carries over from the last one */
    private static void deleteOldWorld(java.nio.file.Path dir) {
        if (!java.nio.file.Files.isDirectory(dir)) return;
        try (var w = java.nio.file.Files.walk(dir)) {
            w.sorted(java.util.Comparator.reverseOrder()).forEach(f -> f.toFile().delete());
        } catch (java.io.IOException e) {
            ShadowPet.LOG.warn("[AUTOTEST] could not delete the old test world", e);
        }
    }

    /** holds every later cue until the condition holds or max ticks pass */
    private static void waitFor(int max, java.util.function.BooleanSupplier cond) {
        at += 1;
        cues.add(new Object[]{at, cond, max});
    }

    private static void shadow(java.util.function.BiConsumer<ServerPlayer, ShadowEntity> f) {
        server(p -> { ShadowEntity s = ShadowManager.get(p); if (s != null) f.accept(p, s); else log("no shadow!"); });
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        log("shot " + name);
        Screenshot.grab(mc.gameDirectory, "sp_" + name + ".png", mc.getMainRenderTarget(), c -> {});
    }

    /** the shadow stands 3.2 blocks in front of the camera, facing it */
    private static void stage(Anim a, int ticks) {
        shadow((p, s) -> {
            s.brain().endTask();
            s.setMode(Mode.STAY);
            ShadowData.of(p).setMode(Mode.STAY);
            ShadowData.of(p).setStay(BlockPos.containing(p.getX(), p.getY(), p.getZ() - 3.2), p.level().dimension().location().toString());
            s.moveTo(p.getX(), p.getY(), p.getZ() - 3.2, 0f, 0f);
            s.setYHeadRot(0f);
            s.yBodyRot = 0f;
            if (a != Anim.NONE) s.brain().devPose(a, ticks);
        });
    }

    private static void build() {
        cue(40, () -> log("waiting for world"));
        // ------------------------------------------------ set the scene: a flat stone floor at noon
        cue(220, () -> {
            cmd("gamerule sendCommandFeedback false"); cmd("gamerule doDaylightCycle false"); cmd("gamerule doWeatherCycle false"); cmd("gamerule doMobSpawning false");
            cmd("time set 6000"); cmd("weather clear"); cmd("gamemode creative"); cmd("difficulty normal");
            cmd("effect give @s resistance 99999 4 true"); cmd("effect give @s saturation 99999 0 true");
        });
        cue(20, () -> server(p -> {
            var l = p.serverLevel();
            BlockPos c = p.blockPosition().above(20);
            for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) {
                l.setBlock(c.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                for (int y = 0; y < 6; y++) l.setBlock(c.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
            }
            p.teleportTo(l, c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 180f, 8f);
            mem[9] = c.getX() + 0.5; mem[10] = c.getY(); mem[11] = c.getZ() + 0.5;
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
        }));
        cue(80, () -> shadow((p, s) -> check("spawned", s.isAlive() && s.ownerId().equals(p.getUUID()), "at " + s.blockPosition() + " personality " + s.personality())));
        cue(5, () -> server(p -> check("one_shadow", p.serverLevel().getEntities(com.krolasyon.shadowpet.registry.ModEntities.SHADOW.get(), e -> true).size() == 1, "")));

        // ------------------------------------------------ portraits, stage 1
        caption("Gölgen doğdu: Temel Gölge ve hareketleri (el sallama, oturma, gerinme, işaret, korku...)");
        cue(10, () -> stage(Anim.NONE, 0));
        cue(60, () -> shot("s1_idle"));
        Anim[] poses = {Anim.WAVE, Anim.SIT, Anim.STRETCH, Anim.POINT, Anim.SCARED, Anim.TILT, Anim.BOW, Anim.HEAD_TURN, Anim.GUARD, Anim.SHIVER, Anim.CROUCH, Anim.MOURN};
        int[] at = {20, 30, 25, 30, 20, 25, 20, 40, 25, 15, 30, 30};
        for (int i = 0; i < poses.length; i++) {
            final Anim a = poses[i];
            final int t = at[i];
            cue(10, () -> stage(a, 80));
            if (a == Anim.POINT) cue(1, () -> shadow((p, s) -> s.setPointPos(p.blockPosition().offset(4, 1, -2))));
            cue(t, () -> shot("s1_" + a.name().toLowerCase()));
        }
        cue(10, () -> stage(Anim.SINK, 20));
        cue(12, () -> shot("s1_sink"));
        cue(5, () -> stage(Anim.FLAT, 200));
        cue(30, () -> shot("s1_flat"));
        // ------------------------------------------------ evolution
        caption("Evrim: Uyanmış Gölge, sonra Kadim Gölge");
        cue(10, () -> { stage(Anim.NONE, 0); cmd("shadowpet admin @s stage 2"); });
        cue(40, () -> shot("evolve_mid"));
        cue(70, () -> shadow((p, s) -> check("stage2", s.stage() == 2 && ShadowData.of(p).stage() == 2, "")));
        cue(10, () -> stage(Anim.NONE, 0));
        cue(40, () -> shot("s2_idle"));
        cue(5, () -> stage(Anim.WAVE, 60));
        cue(20, () -> shot("s2_wave"));
        cue(10, () -> { stage(Anim.NONE, 0); cmd("shadowpet admin @s stage 3"); });
        cue(130, () -> stage(Anim.NONE, 0));
        cue(40, () -> shot("s3_idle"));
        cue(5, () -> stage(Anim.LEVITATE, 120));
        cue(40, () -> shot("s3_levitate"));
        cue(5, () -> stage(Anim.SPLIT, 60));
        cue(30, () -> shot("s3_split"));
        // ------------------------------------------------ night
        caption("Gece: karanlıkta gölge güçlenir, gözleri parlar");
        cue(10, () -> { cmd("time set 18000"); stage(Anim.NONE, 0); });
        cue(60, () -> shot("s3_night"));
        cue(10, () -> { cmd("shadowpet admin @s stage 1"); stage(Anim.NONE, 0); });
        cue(40, () -> shot("s1_night"));
        cue(10, () -> { cmd("time set 6000"); cmd("shadowpet admin @s stage 3"); });
        // ------------------------------------------------ the menu
        caption("Menü: sağ tık veya G tuşu");
        cue(20, () -> ClientSetup.openMenu());
        cue(30, () -> shot("menu"));
        cue(5, () -> Minecraft.getInstance().setScreen(null));
        cue(5, () -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK));
        if (mode.contains("shots")) { cue(20, () -> Minecraft.getInstance().stop()); return; }

        // ------------------------------------------------ following
        caption("Takip: oyuncunun peşinden gelir, çok uzaklaşınca yanında yeniden belirir");
        cue(10, () -> { cmd("shadowpet follow"); cmd("gamemode survival"); });
        cue(40, () -> server(p -> p.teleportTo(p.serverLevel(), p.getX() + 8, p.getY(), p.getZ(), 180f, 30f)));
        cue(100, () -> shadow((p, s) -> check("follows", s.distanceTo(p) < 6, "dist " + String.format("%.1f", s.distanceTo(p)) + " task " + s.brain().taskName())));
        cue(5, () -> shot("follow"));
        cue(5, () -> server(p -> p.teleportTo(p.serverLevel(), p.getX() - 40, p.getY() + 1, p.getZ(), 180f, 30f)));
        cue(60, () -> shadow((p, s) -> check("reforms_when_far", s.distanceTo(p) < 6, "dist " + String.format("%.1f", s.distanceTo(p)))));
        cue(5, () -> home(-4));
        // ------------------------------------------------ stay
        caption("Bekle emri: yerinden kıpırdamaz; Takip Et ile geri gelir");
        cue(10, () -> { cmd("shadowpet stay"); shadow((p, s) -> { mem[0] = s.getX(); mem[1] = s.getZ(); }); });
        cue(10, () -> server(p -> p.teleportTo(p.serverLevel(), p.getX() + 9, p.getY(), p.getZ(), 180f, 30f)));
        cue(100, () -> shadow((p, s) -> check("stays", Math.abs(s.getX() - mem[0]) < 2 && Math.abs(s.getZ() - mem[1]) < 2, "moved " + String.format("%.1f", Math.hypot(s.getX() - mem[0], s.getZ() - mem[1])))));
        cue(5, () -> cmd("shadowpet follow"));
        cue(80, () -> shadow((p, s) -> check("follow_again", s.distanceTo(p) < 7, "dist " + String.format("%.1f", s.distanceTo(p)))));
        // ------------------------------------------------ vanish / appear
        caption("Kaybol / Geri Gel");
        cue(10, () -> cmd("shadowpet vanish"));
        cue(40, () -> shadow((p, s) -> check("vanish", s.hidden() && s.isInvisible() && ShadowData.of(p).hidden(), "")));
        cue(10, () -> cmd("shadowpet appear"));
        cue(30, () -> shadow((p, s) -> check("appear", !s.hidden() && !s.isInvisible() && s.distanceTo(p) < 5, "dist " + String.format("%.1f", s.distanceTo(p)))));
        // ------------------------------------------------ item finder (Awakened and up)
        caption("Eşya Bulucu: yerdeki elmasları gösterir, asla almaz veya kopyalamaz");
        cue(5, () -> home(0));
        cue(10, () -> server(p -> {
            ItemEntity it = new ItemEntity(p.serverLevel(), p.getX() + 7, p.getY() + 0.5, p.getZ() + 4, new ItemStack(Items.DIAMOND, 3));
            it.setPickUpDelay(32767);
            p.serverLevel().addFreshEntity(it);
            mem[2] = it.getId();
        }));
        cue(80, () -> shadow((p, s) -> check("item_finder", s.brain().wasNoticed((int) mem[2]), "task " + s.brain().taskName() + " anim " + s.anim())));
        cue(30, () -> server(p -> { var e = p.serverLevel().getEntity((int) mem[2]); check("no_dupe", e instanceof ItemEntity ie && ie.getItem().getCount() == 3, ""); if (e != null) e.discard(); }));
        // ------------------------------------------------ scout: a chest down the road
        caption("Gölge İzci: ileri koşar, etrafı tarar, sandığı bulup işaretler");
        cue(10, () -> home(8));
        cue(20, () -> server(p -> {
            var l = p.serverLevel();
            BlockPos ch = BlockPos.containing(p.getX() + 2, p.getY(), p.getZ() - 13);
            l.setBlock(ch, Blocks.CHEST.defaultBlockState(), 3);
            mem[3] = ch.asLong();
        }));
        cue(20, () -> cmd("shadowpet scout"));
        cue(30, () -> shadow((p, s) -> check("scout_started", s.brain().taskName().equals("ScoutTask"), "task " + s.brain().taskName() + " bar " + com.krolasyon.shadowpet.game.Abilities.lastBar)));
        cue(10, () -> shot("scout_out"));
        waitFor(800, () -> { var p = player(); var s = p == null ? null : ShadowManager.get(p); return s != null && !s.brain().taskName().equals("ScoutTask"); });
        cue(10, () -> server(p -> {
            ShadowData d = ShadowData.of(p);
            check("scout_returned", !ShadowManager.get(p).brain().taskName().equals("ScoutTask"), "after " + waited + " ticks");
            check("scout_marked_chest", d.markPos() != null && d.markPos().asLong() == (long) mem[3], "mark " + d.markPos());
        }));
        cue(20, () -> shot("mark"));
        cue(10, () -> cmd("shadowpet scout"));
        cue(10, () -> server(p -> check("scout_cooldown", !ShadowManager.get(p).brain().taskName().equals("ScoutTask"), "")));
        // ------------------------------------------------ warning: a husk (does not burn at noon) behind you
        caption("Uyarı Sistemi: arkadan gelen düşman");
        cue(10, () -> home(0));
        cue(10, () -> server(p -> {
            var l = p.serverLevel();
            Zombie z = EntityType.HUSK.create(l);
            z.moveTo(p.getX(), p.getY(), p.getZ() + 9, 180f, 0f);
            z.setTarget(p);
            l.addFreshEntity(z);
            mem[4] = z.getId();
        }));
        cue(30, () -> shadow((p, s) -> check("warning", s.brain().lastWarn >= 0 && p.level().getGameTime() - s.brain().lastWarn < 200, "task " + s.brain().taskName() + " alert " + s.flag(ShadowEntity.F_ALERT))));
        cue(5, () -> shot("warning"));
        // ------------------------------------------------ protect: the grip
        caption("Koru modu: Gölge Kavrama (yavaşlatır, hasar vermez)");
        cue(10, () -> cmd("shadowpet protect"));
        cue(60, () -> server(p -> {
            var z = (Zombie) p.serverLevel().getEntity((int) mem[4]);
            check("grip", z != null && (z.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN) || !ShadowData.of(p).ready("grip", p.level().getGameTime())),
                    z == null ? "no husk" : "dist " + String.format("%.1f", z.distanceTo(p)) + " target " + (z.getTarget() == p) + " task " + ShadowManager.get(p).brain().taskName() + " mode " + ShadowManager.get(p).mode());
            check("no_damage", z != null && z.getHealth() >= z.getMaxHealth(), z == null ? "" : "hp " + z.getHealth());
        }));
        cue(10, () -> shot("grip"));
        // ------------------------------------------------ emergency rescue
        caption("Acil Kurtarma: canın azken seni güvenli yere çeker");
        cue(5, () -> home(0));
        cue(10, () -> server(p -> {
            p.removeAllEffects();
            p.setHealth(5f);
            var z = (Zombie) p.serverLevel().getEntity((int) mem[4]);
            mem[5] = p.getX(); mem[6] = p.getZ();
            if (z != null) { z.moveTo(p.getX() + 1, p.getY(), p.getZ(), 0f, 0f); p.hurt(p.damageSources().mobAttack(z), 1f); }
        }));
        cue(10, () -> server(p -> {
            double moved = Math.hypot(p.getX() - mem[5], p.getZ() - mem[6]);
            check("rescue", moved > 3 && !ShadowData.of(p).ready("rescue", p.level().getGameTime()), "moved " + String.format("%.1f", moved) + " hp " + p.getHealth() + " husk " + (p.serverLevel().getEntity((int) mem[4]) != null) + " stage " + ShadowData.of(p).stage());
        }));
        cue(5, () -> shot("rescue"));
        cue(10, () -> server(p -> {
            p.setHealth(4f);
            mem[5] = p.getX(); mem[6] = p.getZ();
            mem[8] = ShadowData.of(p).remaining("rescue", p.level().getGameTime()) + p.level().getGameTime();
            var z = (Zombie) p.serverLevel().getEntity((int) mem[4]);
            if (z != null) { z.moveTo(p.getX() + 1, p.getY(), p.getZ(), 0f, 0f); p.hurt(p.damageSources().mobAttack(z), 1f); z.discard(); }
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 200, 4));
        }));
        cue(10, () -> server(p -> check("rescue_cooldown", ShadowData.of(p).remaining("rescue", p.level().getGameTime()) + p.level().getGameTime() == (long) mem[8] && Math.hypot(p.getX() - mem[5], p.getZ() - mem[6]) < 3, "moved " + String.format("%.1f", Math.hypot(p.getX() - mem[5], p.getZ() - mem[6])))));
        cue(5, () -> server(p -> { var z = p.serverLevel().getEntity((int) mem[4]); if (z != null) z.discard(); p.setHealth(20f); }));
        // ------------------------------------------------ cannot be killed; comes back
        caption("Ölümsüz: /kill işe yaramaz, silinirse geri gelir");
        cue(10, () -> { cmd("shadowpet follow"); cmd("kill @e[type=shadowpet:shadow]"); });
        cue(10, () -> shadow((p, s) -> check("unkillable", s.isAlive(), "")));
        cue(5, () -> shadow((p, s) -> { mem[7] = s.getId(); s.discard(); }));
        cue(120, () -> shadow((p, s) -> check("reforms_after_removal", s.isAlive() && s.getId() != (int) mem[7], "")));
        // ------------------------------------------------ save and load
        caption("Kayıt: gölgenin hafızası oyuncu verisinde saklanır");
        cue(10, () -> server(p -> {
            ShadowData d = ShadowData.of(p);
            var tag = new net.minecraft.nbt.CompoundTag();
            p.saveWithoutId(tag);
            var fd = tag.getCompound("ForgeData").getCompound(ShadowData.KEY);
            check("saved", fd.getInt("stage") == 3 && fd.getInt("xp") == d.xp(), "stage " + fd.getInt("stage") + " xp " + fd.getInt("xp"));
        }));
        cue(5, () -> server(p -> {
            ShadowData d = ShadowData.of(p);
            long now = p.level().getGameTime();
            d.setReady("scout", now + 900_000_000L);
            d.setReady("mark", now + 100);
            d.sanitize(now);
            check("stale_cooldown_cleared", d.ready("scout", now) && !d.ready("mark", now), "");
            d.clearCooldowns();
        }));
        cue(10, () -> server(p -> check("shadow_not_saved_in_world", !ShadowManager.get(p).shouldBeSaved(), "")));
        cue(40, () -> { log("done"); Minecraft.getInstance().stop(); });
    }

    // ================================================================== promo pictures

    /** puts the shadow at an offset from the clearing's centre, facing yaw, holding a pose */
    private static void place(double dx, double dz, float yaw, Anim a, int ticks) {
        shadow((p, s) -> {
            s.brain().endTask();
            s.setMode(Mode.STAY);
            ShadowData d = ShadowData.of(p);
            d.setMode(Mode.STAY);
            BlockPos at = BlockPos.containing(mem[9] + dx, mem[10], mem[11] + dz);
            d.setStay(at, p.level().dimension().location().toString());
            s.moveTo(mem[9] + dx, mem[10], mem[11] + dz, yaw, 0f);
            s.setYHeadRot(yaw);
            s.yBodyRot = yaw;
            if (a != Anim.NONE) s.brain().devPose(a, ticks);
        });
    }

    private static void me(double dx, double dz, float yaw, float pitch) {
        server(p -> p.teleportTo(p.serverLevel(), mem[9] + dx, mem[10], mem[11] + dz, yaw, pitch));
    }

    private static void camera(CameraType t) { Minecraft.getInstance().options.setCameraType(t); }

    /** extra, motionless shadows for group pictures (promo only; removed again right after) */
    private static final List<ShadowEntity> extras = new ArrayList<>();

    private static void extra(double dx, double dz, float yaw, int stage, com.krolasyon.shadowpet.entity.Personality per, Anim a) {
        server(p -> {
            var l = p.serverLevel();
            ShadowEntity e = com.krolasyon.shadowpet.registry.ModEntities.SHADOW.get().create(l);
            if (e == null) return;
            e.moveTo(mem[9] + dx, mem[10], mem[11] + dz, yaw, 0f);
            e.setYHeadRot(yaw);
            e.yBodyRot = yaw;
            e.setOwner(p);
            e.setStage(stage);
            e.setPersonality(per);
            e.setMode(Mode.STAY);
            e.setNoAi(true);
            l.addFreshEntity(e);
            if (a != Anim.NONE) e.playAnim(a);
            extras.add(e);
        });
    }

    private static void clearExtras() { server(p -> { for (ShadowEntity e : extras) e.discard(); extras.clear(); }); }

    private static void hud(boolean on) { Minecraft.getInstance().options.hideGui = !on; }

    private static void block(double dx, int dy, double dz, net.minecraft.world.level.block.state.BlockState st) {
        server(p -> p.serverLevel().setBlock(BlockPos.containing(mem[9] + dx, mem[10] + dy, mem[11] + dz), st, 3));
    }

    private static BlockPos flattest(ServerPlayer p) {
        var l = p.serverLevel();
        var hm = net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
        BlockPos o = p.blockPosition(), best = null;
        int bestScore = Integer.MAX_VALUE;
        for (int cx = -96; cx <= 96; cx += 8) for (int cz = -96; cz <= 96; cz += 8) {
            int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE, water = 0;
            for (int x = -12; x <= 12; x += 3) for (int z = -16; z <= 12; z += 3) {
                BlockPos g = l.getHeightmapPos(hm, o.offset(cx + x, 0, cz + z));
                lo = Math.min(lo, g.getY()); hi = Math.max(hi, g.getY());
                if (!l.getFluidState(g.below()).isEmpty() || !l.getFluidState(g).isEmpty()) water++;
            }
            int score = (hi - lo) * 10 + water * 30 + (Math.abs(cx) + Math.abs(cz)) / 16;
            if (score < bestScore) { bestScore = score; best = l.getHeightmapPos(hm, o.offset(cx, 0, cz)); }
        }
        return best;
    }

    private static void promo() {
        cue(40, () -> log("waiting for world"));
        cue(220, () -> {
            cmd("gamerule sendCommandFeedback false"); cmd("gamerule doDaylightCycle false"); cmd("gamerule doWeatherCycle false");
            cmd("gamerule doMobSpawning false"); cmd("weather clear"); cmd("gamemode creative"); cmd("difficulty normal");
            cmd("effect give @s resistance 99999 4 true"); cmd("effect give @s saturation 99999 0 true");
            com.krolasyon.shadowpet.ShadowConfig.HIDE_FIRST_PERSON_CLOSE.set(false);
        });
        // the flattest open ground nearby, made into a tidy grass clearing that blends into the landscape
        cue(20, () -> server(p -> {
            var l = p.serverLevel();
            BlockPos g = flattest(p);
            for (int x = -12; x <= 12; x++) for (int z = -18; z <= 12; z++) {
                if (x * x / 144.0 + (z < 0 ? z * z / 324.0 : z * z / 144.0) > 1) continue;
                for (int y = -4; y <= -2; y++) l.setBlock(g.offset(x, y, z), Blocks.DIRT.defaultBlockState(), 3);
                l.setBlock(g.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                for (int y = 0; y < 14; y++) l.setBlock(g.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
            }
            mem[9] = g.getX() + 0.5; mem[10] = g.getY(); mem[11] = g.getZ() + 0.5;
            p.teleportTo(l, mem[9], mem[10], mem[11], 180f, 5f);
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            log("clearing at " + g);
        }));
        cue(80, () -> { cmd("shadowpet admin @s personality playful"); cmd("shadowpet admin @s stage 2"); });
        cue(140, () -> {});

        // 01: side by side, golden hour
        cue(5, () -> { cmd("time set 11600"); me(0, 0, 180f, 4f); camera(CameraType.THIRD_PERSON_FRONT); });
        cue(5, () -> place(1.2, 0.2, 180f, Anim.NONE, 0));
        cue(50, () -> shot("promo_01_together"));

        // 02: three stages, at dusk
        cue(5, () -> { cmd("shadowpet vanish"); cmd("time set 12700"); camera(CameraType.FIRST_PERSON); me(0, 2.2, 180f, 6f); });
        cue(25, () -> {
            extra(-2.1, -2.2, 10f, 1, com.krolasyon.shadowpet.entity.Personality.MYSTERIOUS, Anim.NONE);
            extra(0, -2.6, 0f, 2, com.krolasyon.shadowpet.entity.Personality.MYSTERIOUS, Anim.NONE);
            extra(2.1, -2.2, -10f, 3, com.krolasyon.shadowpet.entity.Personality.MYSTERIOUS, Anim.NONE);
        });
        cue(40, () -> shot("promo_02_stages"));
        cue(5, () -> clearExtras());

        // 03: four personalities
        cue(10, () -> { cmd("time set 6000"); me(0, 2.6, 180f, 6f); });
        cue(10, () -> {
            extra(-3.0, -2.4, 15f, 2, com.krolasyon.shadowpet.entity.Personality.CURIOUS, Anim.TILT);
            extra(-1.0, -2.8, 5f, 2, com.krolasyon.shadowpet.entity.Personality.PROTECTIVE, Anim.SALUTE);
            extra(1.0, -2.8, -5f, 2, com.krolasyon.shadowpet.entity.Personality.PLAYFUL, Anim.WAVE);
            extra(3.0, -2.4, -15f, 2, com.krolasyon.shadowpet.entity.Personality.MYSTERIOUS, Anim.HEAD_TURN);
        });
        cue(16, () -> shot("promo_03_personalities"));
        cue(5, () -> clearExtras());

        // 04 + 05: Shadow Scout runs off and comes back with a report
        cue(10, () -> { cmd("shadowpet appear"); cmd("time set 5000"); });
        cue(10, () -> {
            block(2, 0, -11, Blocks.CHEST.defaultBlockState());
            block(-2, -1, -9, Blocks.DIAMOND_ORE.defaultBlockState());
            block(-1, -1, -9, Blocks.IRON_ORE.defaultBlockState());
            block(-3, 0, -12, Blocks.SPAWNER.defaultBlockState());
            server(p -> {
                var l = p.serverLevel();
                var h = EntityType.HUSK.create(l); h.moveTo(mem[9] + 3.5, mem[10], mem[11] - 14, 0f, 0f); h.setNoAi(true); l.addFreshEntity(h);
                for (int i = 0; i < 2; i++) { var c = EntityType.COW.create(l); c.moveTo(mem[9] - 5 + i * 2, mem[10], mem[11] - 13, 90f, 0f); c.setNoAi(true); l.addFreshEntity(c); }
            });
        });
        cue(40, () -> { cmd("shadowpet follow"); me(0, 5, 180f, 8f); camera(CameraType.THIRD_PERSON_BACK); hud(true); });
        cue(30, () -> Minecraft.getInstance().gui.getChat().clearMessages(false));
        cue(5, () -> cmd("shadowpet scout"));
        cue(24, () -> shot("promo_04_scout_running"));
        waitFor(600, () -> { var p = player(); var sh = p == null ? null : ShadowManager.get(p); return sh != null && !sh.brain().taskName().equals("ScoutTask"); });
        cue(30, () -> shot("promo_05_scout_report"));
        cue(5, () -> { hud(false); server(p -> {
            var l = p.serverLevel();
            for (var e : l.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(40), m -> !(m instanceof ShadowEntity))) e.discard();
            l.setBlock(BlockPos.containing(mem[9] + 2, mem[10], mem[11] - 11), Blocks.AIR.defaultBlockState(), 3);
            l.setBlock(BlockPos.containing(mem[9] - 3, mem[10], mem[11] - 12), Blocks.AIR.defaultBlockState(), 3);
            l.setBlock(BlockPos.containing(mem[9] - 2, mem[10] - 1, mem[11] - 9), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
            l.setBlock(BlockPos.containing(mem[9] - 1, mem[10] - 1, mem[11] - 9), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
        }); });

        // 06: the Item Finder points at diamonds and tells you
        cue(10, () -> { cmd("shadowpet admin @s cooldowns"); cmd("shadowpet admin @s personality curious"); me(0, 2, 180f, 22f); camera(CameraType.FIRST_PERSON); });
        cue(30, () -> server(p -> {
            ItemEntity it = new ItemEntity(p.serverLevel(), mem[9] + 2.5, mem[10] + 0.3, mem[11] - 3.5, new ItemStack(Items.DIAMOND, 4));
            it.setPickUpDelay(32767);
            p.serverLevel().addFreshEntity(it);
            mem[2] = it.getId();
        }));
        cue(1, () -> hud(true));
        waitFor(300, () -> { var p = player(); var sh = p == null ? null : ShadowManager.get(p); return sh != null && sh.brain().wasNoticed((int) mem[2]); });
        cue(28, () -> shot("promo_06_item_finder"));
        cue(5, () -> { hud(false); server(p -> { var e = p.serverLevel().getEntity((int) mem[2]); if (e != null) e.discard(); }); });

        // 07: the Warning System: a husk behind you
        cue(10, () -> { cmd("gamemode survival"); cmd("shadowpet admin @s personality protective"); me(0, 0, 180f, 6f); camera(CameraType.THIRD_PERSON_FRONT); });
        cue(20, () -> server(p -> {
            var l = p.serverLevel();
            var h = EntityType.HUSK.create(l);
            h.moveTo(mem[9] + 1.5, mem[10], mem[11] + 9, 180f, 0f);
            h.setTarget(p);
            l.addFreshEntity(h);
            mem[4] = h.getId();
            ShadowManager.get(p).brain().lastWarn = -1;
        }));
        cue(1, () -> hud(true));
        waitFor(200, () -> { var p = player(); var sh = p == null ? null : ShadowManager.get(p); return sh != null && sh.brain().lastWarn >= 0; });
        cue(6, () -> shot("promo_07_warning"));

        // 08: Protect mode: the Shadow Grip slows the attacker, without hurting it
        cue(5, () -> cmd("shadowpet protect"));
        waitFor(300, () -> { var p = player(); return p != null && !ShadowData.of(p).ready("grip", p.level().getGameTime()); });
        cue(5, () -> shot("promo_08_grip"));
        cue(30, () -> { hud(false); server(p -> { var e = p.serverLevel().getEntity((int) mem[4]); if (e != null) e.discard(); }); cmd("gamemode creative"); });

        // 09: the Shadow Mark on a chest
        cue(10, () -> { cmd("shadowpet follow"); cmd("shadowpet admin @s cooldowns"); block(0, 0, -8, Blocks.CHEST.defaultBlockState()); });
        cue(10, () -> { me(0, 4, 180f, 5.5f); camera(CameraType.THIRD_PERSON_BACK); });
        cue(30, () -> { hud(true); cmd("shadowpet mark"); });
        cue(30, () -> shot("promo_09_mark"));
        cue(5, () -> hud(false));

        // 10 + 11: Ancient, at night, among lanterns
        cue(5, () -> { cmd("shadowpet admin @s personality mysterious"); cmd("shadowpet admin @s stage 3"); block(0, 0, -8, Blocks.AIR.defaultBlockState()); });
        cue(150, () -> {
            int[][] spots = {{-3, -4}, {3, -5}, {-5, -1}, {5, -2}};
            for (int[] sp : spots) block(sp[0], 0, sp[1], Blocks.LANTERN.defaultBlockState());
        });
        cue(5, () -> { cmd("time set 18000"); camera(CameraType.FIRST_PERSON); me(0, 1.2, 180f, 3f); });
        cue(5, () -> place(0, -1.6, 0f, Anim.NONE, 0));
        cue(60, () -> shot("promo_10_ancient_night"));
        cue(5, () -> place(0, -1.8, 0f, Anim.LEVITATE, 120));
        cue(45, () -> shot("promo_11_levitate"));

        // 12: Mysterious after-images, by day
        cue(5, () -> { cmd("time set 4000"); me(0, 1.2, 180f, 3f); });
        cue(5, () -> place(0, -1.8, 0f, Anim.SPLIT, 60));
        cue(30, () -> shot("promo_12_split"));

        // 13: sitting together at sunset
        cue(5, () -> { cmd("shadowpet admin @s stage 1"); cmd("time set 12300"); me(0, 0, 180f, 8f); camera(CameraType.THIRD_PERSON_FRONT); });
        cue(40, () -> place(-1.2, 0.3, 180f, Anim.SIT, 300));
        cue(40, () -> shot("promo_13_sunset"));

        // 14: the menu
        cue(5, () -> { cmd("shadowpet admin @s stage 3"); cmd("time set 6000"); camera(CameraType.FIRST_PERSON); me(0, 2, 180f, 2f); });
        cue(150, () -> place(0, -2.4, 0f, Anim.NONE, 0));
        cue(20, () -> ClientSetup.openMenu());
        cue(30, () -> shot("promo_14_menu"));
        cue(5, () -> Minecraft.getInstance().setScreen(null));

        // logo: a close portrait in the dark, several frames so one has its eyes open
        for (int st = 2; st <= 3; st++) {
            final int stage = st;
            cue(10, () -> { cmd("shadowpet vanish"); cmd("time set 18000"); camera(CameraType.FIRST_PERSON); me(0, 3.5, 180f, 1f); });
            cue(20, () -> server(p -> { for (int[] sp : new int[][]{{-3, -4}, {3, -5}, {-5, -1}, {5, -2}}) p.serverLevel().setBlock(BlockPos.containing(mem[9] + sp[0], mem[10], mem[11] + sp[1]), Blocks.AIR.defaultBlockState(), 3); }));
            cue(5, () -> extra(0, 1.65, 0f, stage, com.krolasyon.shadowpet.entity.Personality.MYSTERIOUS, Anim.NONE));
            for (int i = 0; i < 4; i++) { final int n = i; cue(i == 0 ? 50 : 9, () -> shot("logo_s" + stage + "_" + n)); }
            cue(5, () -> clearExtras());
        }
        cue(20, () -> { log("done"); Minecraft.getInstance().stop(); });
    }

    public static void tick() {
        if (mode == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (!created) {
            if (mc.screen instanceof TitleScreen || mc.screen != null && mc.screen.getClass().getSimpleName().contains("AccessibilityOnboarding")) {
                created = true;
                deleteOldWorld(mc.gameDirectory.toPath().resolve("saves").resolve("shadowtest"));
                TestWorld.create("shadowtest");
            }
            return;
        }
        if (mc.player == null || mc.level == null) return;
        clock++;
        if (clock == 1) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = !video;
            mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            if (video) { mc.options.chatScale().set(0.6); mc.options.chatWidth().set(0.6); }
        }
        while (!cues.isEmpty() && (int) cues.get(0)[0] <= clock) {
            Object[] c = cues.get(0);
            if (c[1] instanceof java.util.function.BooleanSupplier cond) {
                boolean ok;
                try { ok = cond.getAsBoolean(); } catch (Exception e) { ok = false; }
                if (!ok && waited < (int) c[2]) {
                    waited++;
                    for (Object[] o : cues) o[0] = (int) o[0] + 1;
                    break;
                }
                cues.remove(0);
                continue;
            }
            cues.remove(0);
            try { ((Runnable) c[1]).run(); } catch (Exception e) { ShadowPet.LOG.error("[AUTOTEST] cue failed", e); }
        }
    }
}
