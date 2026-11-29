package com.krolasyon.nightdebt.story;

import com.krolasyon.nightdebt.NightDebt;
import com.krolasyon.nightdebt.entity.*;
import com.krolasyon.nightdebt.game.Cracks;
import com.krolasyon.nightdebt.game.Debt;
import com.krolasyon.nightdebt.game.Endings;
import com.krolasyon.nightdebt.game.Haunts;
import com.krolasyon.nightdebt.net.Msg;
import com.krolasyon.nightdebt.net.Net;
import com.krolasyon.nightdebt.registry.ModBlocks;
import com.krolasyon.nightdebt.registry.ModEntities;
import com.krolasyon.nightdebt.registry.ModItems;
import com.krolasyon.nightdebt.registry.ModSounds;
import com.krolasyon.nightdebt.world.Sets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.Consumer;

/**
 * The story, run on the server, in the player's own world and never taking the camera from them. A chain of stages,
 * each waiting for something the player does (a sleep, three journals, three sealed cracks, walking up to the pillar,
 * living to dawn, going down the stairs); what happens then happens in front of them: the ground opens, the pillar
 * comes up, Ilmen walks over and talks while they stand there, things come up out of the dark.
 *
 * Prologue (the stripped village) - 1 Broken Beds (the journals of the Awake) - 2 Night Leak (the Crack Shadows) -
 * 3 The Keeper (Ilmen at the pillar) - 4 Sleepless (one night, awake, with it) - 5 Paying the Debt (the vault under the
 * pillar) - an ending.
 */
public final class Story {
    private Story() {}

    // ================================================================== state, kept on the player
    public static CompoundTag st(ServerPlayer p) {
        CompoundTag d = p.getPersistentData();
        if (!d.contains("nightdebt_story")) d.put("nightdebt_story", new CompoundTag());
        return d.getCompound("nightdebt_story");
    }

    public static String stage(ServerPlayer p) { return p.getPersistentData().getCompound("nightdebt_story").getString("stage"); }

    public static int act(ServerPlayer p) { return p.getPersistentData().getCompound("nightdebt_story").getInt("act"); }

    public static boolean running(ServerPlayer p) {
        String s = stage(p);
        return !s.isEmpty() && !s.equals("done");
    }

    static void stage(ServerPlayer p, String s) {
        CompoundTag t = st(p);
        t.putString("stage", s);
        t.putInt("t", 0);
        NightDebt.LOG.info("[STORY] {} -> {}", p.getName().getString(), s);
    }

    static void act(ServerPlayer p, int n) {
        if (act(p) == n && st(p).contains("act")) return;
        st(p).putInt("act", n);
        Net.toPlayer(p, Msg.of("act").i("n", n));
        Debt.sync(p);
    }

    public static boolean once(ServerPlayer p, String flag) {
        CompoundTag t = st(p);
        if (t.getBoolean(flag)) return false;
        t.putBoolean(flag, true);
        return true;
    }

    /** reading never creates a story (a new player must still be seen as new) */
    public static BlockPos pos(ServerPlayer p, String k) {
        CompoundTag t = p.getPersistentData().getCompound("nightdebt_story");
        return t.contains(k) ? BlockPos.of(t.getLong(k)) : null;
    }

    static void pos(ServerPlayer p, String k, BlockPos b) { st(p).putLong(k, b.asLong()); }

    public static void obj(ServerPlayer p, String key) { obj(p, key, ""); }

    public static void obj(ServerPlayer p, String key, String arg) {
        st(p).putString("obj", key);
        st(p).putString("obj_a", arg);
        Net.toPlayer(p, Msg.of("obj").s("key", key).s("a", arg));
    }

    static void goal(ServerPlayer p, BlockPos b) {
        if (b == null) { st(p).remove("goal"); Net.toPlayer(p, Msg.of("goal").b("on", false)); return; }
        st(p).putLong("goal", b.asLong());
        Net.toPlayer(p, Msg.of("goal").b("on", true).i("x", b.getX()).i("y", b.getY()).i("z", b.getZ()));
    }

    public static void say(ServerPlayer p, String key) { Net.toPlayer(p, Msg.of("say").s("key", key)); }

    public static void shake(ServerPlayer p, int ticks) { Net.toPlayer(p, Msg.of("shake").i("ticks", ticks)); }

    public static void scare(ServerPlayer p, int ticks) { Net.toPlayer(p, Msg.of("scare").i("ticks", ticks)); }

    /** the screen goes to a colour and back (in, hold, out, in ticks) */
    public static void fade(ServerPlayer p, int rgb, int in, int hold, int out) {
        Net.toPlayer(p, Msg.of("fade").i("rgb", rgb).i("in", in).i("hold", hold).i("out", out));
    }

    static void sound(ServerPlayer p, String name, float vol, float pitch) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get(name), SoundSource.MASTER, vol, pitch);
    }

    static ServerLevel ow(ServerPlayer p) { return p.server.overworld(); }

    static long day(ServerPlayer p) { return ow(p).getDayTime() % 24000L; }

    static boolean isNight(ServerPlayer p) { long d = day(p); return d > 13000 && d < 23000; }

    public static boolean isNightFor(ServerPlayer p) { return isNight(p); }

    // ================================================================== starting
    /** a new player in a new world: the village is round them, the spawn is in it, the prologue begins as they look about */
    public static void start(ServerPlayer p) {
        ServerLevel l = ow(p);
        boolean again = st(p).getBoolean("looped");
        CompoundTag t = new CompoundTag();
        t.putBoolean("looped", again);
        p.getPersistentData().put("nightdebt_story", t);
        p.getPersistentData().putBoolean("nightdebt_began", true);
        // the long sleep wakes you in another village, far from the last
        BlockPos near = again ? p.blockPosition().offset(1400 + l.random.nextInt(400), 0, 900 + l.random.nextInt(400)) : l.getSharedSpawnPos();
        BlockPos v = Sets.villageSite(l, near);
        BlockPos bed = Sets.village(l, v);
        Sets.writeNote(l, bed);
        pos(p, "village", v);
        pos(p, "bed", bed);
        BlockPos[] camps = Sets.campSites(l, v);
        for (int i = 0; i < 3; i++) pos(p, "camp" + i, camps[i]);
        pos(p, "pillar", Sets.pillarSite(l, v));
        l.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(true, p.server);
        // the world's spawn is the village: you are simply there, as if you had always been
        l.setDefaultSpawnPos(v, 0f);
        p.setRespawnPosition(Level.OVERWORLD, v, 0f, true, false);
        p.teleportTo(l, v.getX() + 0.5, v.getY(), v.getZ() - 2.5, 180f, 0f);
        Debt.setDebt(p, again ? 1 : 0);
        Debt.d(p).putFloat("wake", 20);
        act(p, 0);
        stage(p, "intro");
        obj(p, "explore");
        later(60, () -> say(p, "pro.1"));
        later(200, () -> say(p, "pro.2"));
    }

    /** development: straight to a stage */
    public static void jump(ServerPlayer p, String s) {
        if (!running(p)) start(p);
        switch (s) {
            case "camps" -> { pillarUp(p, false); toCamps(p); }
            case "seal" -> { pillarUp(p, false); act2(p); }
            case "pillar" -> { pillarUp(p, false); act3(p); }
            case "night" -> { pillarUp(p, false); ilmenAtPillar(p); act4(p); }
            case "return" -> { pillarUp(p, false); ilmenAtPillar(p); act(p, 4); stage(p, "return"); obj(p, "return"); }
            case "door" -> { pillarUp(p, false); ilmenAtPillar(p); act(p, 4); giveKey(p); }
            case "vault" -> { pillarUp(p, false); giveKey(p); onDoor(p); goDown(p); }
            default -> stage(p, s);
        }
    }

    // ================================================================== every second, for each player in the story
    public static void tick(ServerPlayer p) {
        if (!running(p)) return;
        CompoundTag s = st(p);
        int t = s.getInt("t") + 1;
        s.putInt("t", t);
        String stage = stage(p);
        boolean night = isNight(p);
        Haunts.second(p, stage, night);
        if (act(p) >= 2 && !stage.equals("waves") && !stage.startsWith("vault") && !stage.startsWith("end") && !stage.equals("final")) Cracks.director(p);
        if (TALKS.containsKey(p.getUUID()) || ASKING.containsKey(p.getUUID())) return;
        switch (stage) {
            case "intro" -> intro(p, t);
            case "sleep" -> {
                if (night && once(p, "said_dark")) say(p, "pro.dark");
                if (t % 10 == 1) goal(p, pos(p, "bed"));
            }
            case "camps" -> camps(p, t);
            case "seal" -> seal(p, t);
            case "pillar" -> {
                IlmenEntity il = ilmenAtPillar(p);
                if (t % 10 == 1) goal(p, il.blockPosition());
                if (p.distanceToSqr(il) < 14 * 14) keeperTalk(p, il);
            }
            case "night" -> {
                if (!night && !s.getBoolean("dark")) {
                    if (t % 60 == 1) obj(p, "wait_night");
                } else if (night) {
                    if (!s.getBoolean("dark")) {
                        s.putBoolean("dark", true);
                        obj(p, "survive");
                        later(400, () -> say(p, "sl.1"));
                    }
                    if (t % 20 == 0) Net.toPlayer(p, Msg.of("dawn").i("secs", (int) ((23000 - day(p)) / 20)));
                } else {
                    Net.toPlayer(p, Msg.of("dawn").i("secs", 0));
                    stage(p, "return");
                    say(p, "think.dawn");
                    obj(p, "return");
                }
            }
            case "return" -> {
                IlmenEntity il = ilmenAtPillar(p);
                if (t % 10 == 1) goal(p, il.blockPosition());
                if (p.distanceToSqr(il) < 12 * 12) keyTalk(p, il);
            }
            case "door" -> {
                if (t % 10 == 1) goal(p, Sets.doorFront(pos(p, "pillar"), pos(p, "village")));
                if (!p.getInventory().contains(new ItemStack(ModItems.VAULT_KEY.get())) && t % 30 == 0) p.getInventory().add(new ItemStack(ModItems.VAULT_KEY.get()));
            }
            case "descend" -> {
                BlockPos c = pos(p, "vault");
                if (t % 10 == 1) goal(p, Sets.vaultEntry(c));
                if (Sets.inVault(c, p.getX(), p.getY(), p.getZ())) vaultTalk(p);
            }
            case "waves" -> waves(p);
            default -> {}
        }
    }

    // ------------------------------------------------------------------ prologue
    static void intro(ServerPlayer p, int t) {
        BlockPos v = pos(p, "village");
        // into one of the houses: the stripped beds
        if (!st(p).getBoolean("saw_bed")) {
            for (int[] h : new int[][]{{-12, -12}, {12, -12}, {-12, 12}}) {
                if (p.blockPosition().distSqr(v.offset(h[0], 0, h[1])) < 3.5 * 3.5) {
                    st(p).putBoolean("saw_bed", true);
                    say(p, "pro.house");
                    later(140, () -> say(p, "pro.3"));
                }
            }
            if (t > 70) { st(p).putBoolean("saw_bed", true); say(p, "pro.3"); }
            return;
        }
        // the wall: it writes itself when you are looking the other way
        if (!st(p).getBoolean("wall")) {
            double[] w = Sets.wallSpot(v);
            Vec3 wall = new Vec3(w[0], w[1], w[2]);
            double d = p.position().distanceTo(wall);
            Vec3 look = p.getViewVector(1f);
            boolean away = look.dot(wall.subtract(p.getEyePosition()).normalize()) < 0.1;
            if ((d < 16 && away && t > 12) || t > 120) {
                st(p).putBoolean("wall", true);
                Sets.writeWall(ow(p), v);
                ow(p).playSound(null, wall.x, wall.y, wall.z, ModSounds.get("scrawl"), SoundSource.MASTER, 1.6f, 1f);
                later(30, () -> { say(p, "pro.4"); shake(p, 8); });
                later(150, () -> say(p, "pro.5"));
                later(290, () -> say(p, "pro.6"));
                later(420, () -> { stage(p, "sleep"); obj(p, "sleep"); goal(p, pos(p, "bed")); });
            }
        }
    }

    /** after the first sleep: the pillar comes up on the horizon while you watch */
    public static void onSlept(ServerPlayer p) {
        String s = stage(p);
        if (s.equals("sleep")) {
            stage(p, "morning");
            goal(p, null);
            later(60, () -> say(p, "pil.1"));
            later(180, () -> {
                say(p, "pil.2");
                shake(p, 60);
                pillarUp(p, true);
                goal(p, pos(p, "pillar"));
            });
            later(340, () -> { say(p, "pil.3"); sound(p, "count", 1.4f, 0.9f); shake(p, 14); });
            later(400, () -> say(p, "pil.4"));
            later(520, () -> toCamps(p));
        } else if (s.equals("long_sleep")) {
            stage(p, "end_sleep");
            say(p, "ls.1");
            fade(p, 0x000000, 20, 140, 0);
            later(70, () -> { say(p, "ls.2"); sound(p, "count", 1.4f, 0.9f); });
            later(170, () -> Endings.longSleep(p));
        }
    }

    static void pillarUp(ServerPlayer p, boolean slow) {
        if (st(p).getBoolean("pillar_up")) return;
        st(p).putBoolean("pillar_up", true);
        ServerLevel l = ow(p);
        BlockPos pil = pos(p, "pillar"), v = pos(p, "village");
        Sets.plaza(l, pil);
        if (!slow) { Sets.pillar(l, pil, v); return; }
        for (int k = 0; k < Sets.PILLAR_H; k++) {
            final int kk = k;
            later(k / 2, () -> Sets.pillarLayer(l, pil, v, kk));
        }
        l.playSound(null, pil.getX(), pil.getY() + 20, pil.getZ(), ModSounds.get("pillar_rise"), SoundSource.AMBIENT, 30f, 0.8f);
    }

    // ------------------------------------------------------------------ act 1
    static void toCamps(ServerPlayer p) {
        pillarUp(p, false);
        act(p, 1);
        stage(p, "camps");
        ServerLevel l = ow(p);
        for (int i = 0; i < 3; i++) if (once(p, "campbuilt" + i)) Sets.camp(l, pos(p, "camp" + i), i);
        later(60, () -> say(p, "think.camps"));
        obj(p, "camps", "0");
    }

    static void camps(ServerPlayer p, int t) {
        CompoundTag s = st(p);
        int n = 0;
        for (int i = 0; i < 3; i++) {
            Item j = ModItems.byName("journal_" + (i + 1));
            if (!s.getBoolean("j" + i) && p.getInventory().contains(new ItemStack(j))) { s.putBoolean("j" + i, true); say(p, "think.journal"); }
            if (s.getBoolean("j" + i)) n++;
            BlockPos c = pos(p, "camp" + i);
            if (c != null && p.blockPosition().distSqr(c) < 10 * 10 && once(p, "campseen" + i)) say(p, "think.camp");
        }
        if (!String.valueOf(n).equals(s.getString("obj_a"))) obj(p, "camps", String.valueOf(n));
        BlockPos next = null;
        double nd = Double.MAX_VALUE;
        for (int i = 0; i < 3; i++) if (!s.getBoolean("j" + i)) {
            BlockPos c = pos(p, "camp" + i);
            if (c != null && c.distSqr(p.blockPosition()) < nd) { nd = c.distSqr(p.blockPosition()); next = c; }
        }
        if (next != null && (!s.contains("goal") || s.getLong("goal") != next.asLong())) goal(p, next);
        if (n >= 3 && t > 3) {
            goal(p, null);
            stage(p, "sealers");
            // what the journals add up to: the ground answers
            say(p, "sea.1");
            later(170, () -> { say(p, "sea.2"); sound(p, "whisper", 1f, 0.7f); });
            later(300, () -> { say(p, "sea.3"); shake(p, 30); sound(p, "pillar_rise", 0.6f, 0.6f); });
            later(460, () -> act2(p));
        }
    }

    // ------------------------------------------------------------------ act 2
    static void act2(ServerPlayer p) {
        act(p, 2);
        stage(p, "seal");
        obj(p, "seal", String.valueOf(st(p).getInt("sealed")));
        if (once(p, "firstcrack")) {
            ServerLevel l = ow(p);
            Vec3 look = p.getViewVector(1f).multiply(1, 0, 1).normalize();
            if (look.lengthSqr() < 0.1) look = new Vec3(0, 0, 1);
            Vec3 at = p.position().add(look.scale(34));
            CrackEntity c = Cracks.open(l, at.x, at.z, true, p);
            if (c != null) {
                c.first = true;
                shake(p, 20);
                later(30, () -> say(p, "cr.1"));
            }
        }
    }

    static void seal(ServerPlayer p, int t) {
        CompoundTag s = st(p);
        int n = s.getInt("sealed");
        if (!String.valueOf(n).equals(s.getString("obj_a"))) obj(p, "seal", String.valueOf(n));
        if (t == 60 && !p.getInventory().contains(new ItemStack(ModBlocks.SEAL_LANTERN.get()))) say(p, "think.lantern");
        var cs = Cracks.around(ow(p), p.position(), 220);
        CrackEntity near = null;
        for (CrackEntity c : cs) if (c.b() == 0 && (near == null || c.distanceToSqr(p) < near.distanceToSqr(p))) near = c;
        if (near != null && t % 3 == 0) goal(p, near.blockPosition());
        if (near != null && near.contains(p.getX(), p.getY() + 1, p.getZ()) && once(p, "incrack")) {
            say(p, "cr.2");
            later(150, () -> say(p, "cr.3"));
        }
        if (near != null && near.house && near.distanceToSqr(p) < 12 * 12 && once(p, "sawhouse")) {
            say(p, "think.house");
            later(140, () -> say(p, "think.echo"));
        }
        if (cs.isEmpty() && t % 20 == 0) {
            double a = ow(p).random.nextDouble() * Math.PI * 2;
            Cracks.open(ow(p), p.getX() + Math.cos(a) * 45, p.getZ() + Math.sin(a) * 45, false, p);
        }
        if (n >= 3) act3(p);
    }

    // ------------------------------------------------------------------ act 3: Ilmen walks up and talks
    static void act3(ServerPlayer p) {
        act(p, 3);
        stage(p, "pillar");
        say(p, "think.lean");
        obj(p, "pillar");
        ilmenAtPillar(p);
    }

    static void keeperTalk(ServerPlayer p, IlmenEntity il) {
        stage(p, "keeper");
        goal(p, null);
        obj(p, "listen");
        il.facing = p;
        // he comes to meet you, a few steps, and stops
        Vec3 meet = il.position().add(p.position().subtract(il.position()).multiply(1, 0, 1).normalize().scale(Math.min(4, Math.max(0, il.distanceTo(p) - 3))));
        il.rest = "talk";
        il.walkTo = meet;
        talk(p, il, () -> ask(p, "believe"),
                "kp.0", "kp.1", "kp.2",
                (Runnable) () -> il.playAction("raise_lantern"), "kp.3",
                (Runnable) () -> il.setAnim("talk"), "kp.4", "kp.5", "kp.6",
                (Runnable) () -> il.playAction("point"), "kp.7", "kp.8",
                (Runnable) () -> { il.setAnim("seal"); shake(p, 20); }, "kp.9", "kp.10",
                (Runnable) () -> il.setAnim("talk"), "kp.11");
    }

    static void act4(ServerPlayer p) {
        act(p, 4);
        stage(p, "night");
        st(p).putBoolean("dark", false);
        obj(p, "wait_night");
        IlmenEntity il = ilmenAtPillar(p);
        il.setAnim("");
        il.facing = null;
    }

    public static IlmenEntity ilmenAtPillar(ServerPlayer p) {
        ServerLevel l = ow(p);
        BlockPos pil = pos(p, "pillar"), v = pos(p, "village");
        pillarUp(p, false);
        Direction d = Sets.doorSide(pil, v);
        BlockPos at = pil.relative(d, 7);
        var have = l.getEntitiesOfClass(IlmenEntity.class, new AABB(at).inflate(32), e -> !e.getTags().contains("nightdebt_apparition"));
        if (!have.isEmpty()) return have.get(0);
        IlmenEntity e = ModEntities.ILMEN.get().create(l);
        e.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, d.toYRot(), 0);
        e.setYHeadRot(d.toYRot());
        e.setYBodyRot(d.toYRot());
        l.addFreshEntity(e);
        return e;
    }

    // ------------------------------------------------------------------ dawn: the key
    static void keyTalk(ServerPlayer p, IlmenEntity il) {
        stage(p, "key");
        goal(p, null);
        obj(p, "listen");
        il.facing = p;
        il.rest = "talk";
        il.walkTo = il.position().add(p.position().subtract(il.position()).multiply(1, 0, 1).normalize().scale(Math.min(4, Math.max(0, il.distanceTo(p) - 3))));
        talk(p, il, () -> { il.setAnim(""); giveKey(p); },
                "key.0", "key.1",
                (Runnable) () -> { il.playAction("point"); p.getInventory().add(new ItemStack(ModItems.VAULT_KEY.get())); sound(p, "seal", 0.8f, 1.4f); }, "key.2",
                (Runnable) () -> il.setAnim("talk"), "key.3", "key.4",
                (Runnable) () -> il.playAction("bow"), "key.5");
    }

    static void giveKey(ServerPlayer p) {
        stage(p, "door");
        if (!p.getInventory().contains(new ItemStack(ModItems.VAULT_KEY.get()))) p.getInventory().add(new ItemStack(ModItems.VAULT_KEY.get()));
        act(p, 4);
        obj(p, "vault");
        goal(p, Sets.doorFront(pos(p, "pillar"), pos(p, "village")));
    }

    /** the key in the door: it opens on a stair winding down into the ground */
    public static void onDoor(ServerPlayer p) {
        String s = stage(p);
        boolean key = p.getInventory().contains(new ItemStack(ModItems.VAULT_KEY.get()));
        if (!key || !s.equals("door")) {
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable("hud.nightdebt.locked"), true);
            return;
        }
        ServerLevel l = ow(p);
        BlockPos pil = pos(p, "pillar"), v = pos(p, "village");
        Sets.openDoor(l, pil, v);
        BlockPos c = Sets.vaultCenter(l, pil);
        pos(p, "vault", c);
        // Ilmen has gone ahead, down to the bottom
        for (IlmenEntity e : l.getEntitiesOfClass(IlmenEntity.class, new AABB(pil).inflate(40), e -> !e.getTags().contains("nightdebt_apparition"))) {
            l.sendParticles(ParticleTypes.LARGE_SMOKE, e.getX(), e.getY() + 1, e.getZ(), 20, 0.3, 0.6, 0.3, 0.01);
            e.discard();
        }
        ilmenInVault(p);
        shake(p, 30);
        act(p, 5);
        stage(p, "descend");
        obj(p, "descend");
        say(p, "think.door");
        Debt.sync(p);
    }

    /** development: put the player at the foot of the stairs */
    public static void goDown(ServerPlayer p) {
        BlockPos e = Sets.vaultEntry(pos(p, "vault"));
        p.teleportTo(ow(p), e.getX() + 0.5, e.getY(), e.getZ() + 0.5, 0f, 0f);
    }

    static IlmenEntity ilmenInVault(ServerPlayer p) {
        ServerLevel l = ow(p);
        BlockPos c = pos(p, "vault");
        var have = l.getEntitiesOfClass(IlmenEntity.class, new AABB(c).inflate(40), e -> !e.getTags().contains("nightdebt_apparition"));
        if (!have.isEmpty()) return have.get(0);
        IlmenEntity e = ModEntities.ILMEN.get().create(l);
        e.moveTo(c.getX() + 0.5, c.getY() + 1, c.getZ() + 8.5, 180f, 0);
        e.setYHeadRot(180f);
        e.setYBodyRot(180f);
        l.addFreshEntity(e);
        return e;
    }

    // ------------------------------------------------------------------ act 5: every owed night, one after another
    static void vaultTalk(ServerPlayer p) {
        stage(p, "vault_talk");
        goal(p, null);
        say(p, "va.1");
        IlmenEntity il = ilmenInVault(p);
        il.facing = p;
        int debt = Debt.debt(p);
        st(p).putInt("waves", Mth.clamp(debt + 2, 3, 10));
        st(p).putInt("wave", 0);
        st(p).putInt("pause", 6);
        sound(p, "toll", 1.5f, 0.6f);
        later(130, () -> talk(p, il, () -> {
            il.setAnim("seal");
            stage(p, "waves");
            obj(p, "waves", String.valueOf(st(p).getInt("waves")));
        }, (Runnable) () -> il.setAnim("talk"), "va.2"));
    }

    static void waves(ServerPlayer p) {
        ServerLevel l = ow(p);
        BlockPos c = pos(p, "vault");
        if (c == null || !Sets.inVault(c, p.getX(), p.getY(), p.getZ())) return;
        CompoundTag s = st(p);
        int total = s.getInt("waves"), w = s.getInt("wave");
        int pause = s.getInt("pause");
        if (pause > 0) {
            s.putInt("pause", pause - 1);
            if (pause - 1 == 0) {
                if (w >= total) { finale(p); return; }
                startWave(p, l, c, w + 1, total);
            }
            return;
        }
        List<Mob> alive = l.getEntitiesOfClass(Mob.class, new AABB(c).inflate(60), m -> m.getTags().contains("nightdebt_wave") && m.isAlive());
        int el = s.getInt("wave_t") + 1;
        s.putInt("wave_t", el);
        for (Mob m : alive) if (m.getY() < c.getY() - 25) m.discard();
        if (alive.isEmpty() || el > 90) {
            for (Mob m : alive) { l.sendParticles(ParticleTypes.LARGE_SMOKE, m.getX(), m.getY() + 1, m.getZ(), 12, 0.3, 0.5, 0.3, 0.01); m.discard(); }
            Net.toPlayer(p, Msg.of("title").s("t", "hud.nightdebt.paid").s("s", "").s("a", ""));
            sound(p, "toll", 1.5f, 1.2f);
            Debt.setDebt(p, Debt.debt(p) - 1);
            Debt.addWake(p, -10);
            s.putInt("pause", 8);
            obj(p, "waves", String.valueOf(total - w));
            NightDebt.LOG.info("[STORY] night {} of {} paid", w, total);
        } else if (el % 15 == 0) {
            for (Mob m : alive) if (m.getTarget() == null) m.setTarget(p);
        }
    }

    static void startWave(ServerPlayer p, ServerLevel l, BlockPos c, int w, int total) {
        CompoundTag s = st(p);
        s.putInt("wave", w);
        s.putInt("wave_t", 0);
        Net.toPlayer(p, Msg.of("title").s("t", "hud.nightdebt.night_n").s("s", "hud.nightdebt.night_sub").s("a", w + "|" + total));
        sound(p, "toll", 2f, 0.7f);
        if (w == 1 || w == total) say(p, "think.wave");
        int n = Math.min(12, 2 + w + Debt.debt(p) / 3);
        for (int i = 0; i < n; i++) {
            BlockPos at = Sets.vaultEdge(l, c, i + w * 7);
            int k = l.random.nextInt(10);
            EntityType<? extends Mob> type;
            if (w >= 2 && k < 3) type = ModEntities.ECHO.get();
            else if (k < 5) type = EntityType.ZOMBIE;
            else if (k < 7) type = EntityType.SKELETON;
            else if (k < 8 && w >= 3) type = EntityType.STRAY;
            else if (k < 9) type = EntityType.SPIDER;
            else type = w >= 4 ? EntityType.WITHER_SKELETON : EntityType.HUSK;
            Mob m = type.create(l);
            if (m == null) continue;
            m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, l.random.nextFloat() * 360, 0);
            m.addTag("nightdebt_wave");
            m.setPersistenceRequired();
            if (type == EntityType.SKELETON || type == EntityType.STRAY) m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(net.minecraft.world.item.Items.BOW));
            if (type == EntityType.WITHER_SKELETON) m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(net.minecraft.world.item.Items.STONE_SWORD));
            if (m instanceof EchoEntity e) Haunts.mutate(e, Debt.debt(p));
            m.setTarget(p);
            l.addFreshEntity(m);
            l.sendParticles(ParticleTypes.LARGE_SMOKE, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 14, 0.3, 0.6, 0.3, 0.01);
        }
        if (w >= 5) for (int i = 0; i < Math.min(3, w - 4); i++) {
            Mob ph = EntityType.PHANTOM.create(l);
            if (ph == null) continue;
            ph.moveTo(c.getX() + l.random.nextInt(20) - 10, c.getY() + 14, c.getZ() + l.random.nextInt(20) - 10, 0, 0);
            ph.addTag("nightdebt_wave");
            ph.setPersistenceRequired();
            l.addFreshEntity(ph);
        }
    }

    public static boolean inVault(ServerPlayer p) {
        BlockPos c = pos(p, "vault");
        return c != null && p.level().dimension() == Level.OVERWORLD && Sets.inVault(c, p.getX(), p.getY(), p.getZ());
    }

    /** dying in the vault: back at the foot of the stairs, and the night you were living starts again */
    public static void onVaultDeath(ServerPlayer p) {
        BlockPos c = pos(p, "vault");
        if (c == null) return;
        ServerLevel l = ow(p);
        for (Mob m : l.getEntitiesOfClass(Mob.class, new AABB(c).inflate(60), m -> m.getTags().contains("nightdebt_wave"))) m.discard();
        CompoundTag s = st(p);
        if (stage(p).equals("waves") && s.getInt("pause") == 0) {
            s.putInt("wave", Math.max(0, s.getInt("wave") - 1));
            s.putInt("pause", 6);
        }
        String st = stage(p);
        if (st.equals("waves") || st.equals("final") || st.startsWith("vault")) {
            BlockPos e = Sets.vaultEntry(c);
            p.teleportTo(l, e.getX() + 0.5, e.getY(), e.getZ() + 0.5, 0f, 0f);
        }
        later(40, () -> say(p, "think.died"));
    }

    static void finale(ServerPlayer p) {
        stage(p, "final");
        ServerLevel l = ow(p);
        BlockPos c = pos(p, "vault");
        for (SleeplessEntity e : l.getEntitiesOfClass(SleeplessEntity.class, new AABB(c).inflate(80))) e.discard();
        // the last night is paid: whatever else crawled in out of the dark goes back to it
        for (Mob m : l.getEntitiesOfClass(Mob.class, new AABB(c).inflate(50), m -> m instanceof net.minecraft.world.entity.monster.Enemy && !(m instanceof IlmenEntity))) {
            l.sendParticles(ParticleTypes.LARGE_SMOKE, m.getX(), m.getY() + 1, m.getZ(), 10, 0.3, 0.5, 0.3, 0.01);
            m.discard();
        }
        IlmenEntity il = ilmenInVault(p);
        il.facing = p;
        il.rest = "talk";
        il.walkTo = il.position().add(p.position().subtract(il.position()).multiply(1, 0, 1).normalize().scale(Math.min(5, Math.max(0, il.distanceTo(p) - 3))));
        obj(p, "listen");
        talk(p, il, () -> ask(p, "end"),
                "fin.1",
                (Runnable) () -> il.playAction("raise_lantern"), "fin.2",
                (Runnable) () -> il.setAnim("talk"), "fin.3",
                (Runnable) () -> il.playAction("point"), "fin.4");
    }

    // ================================================================== endings, played out where you stand
    static void ending(ServerPlayer p, String which) {
        IlmenEntity il = ilmenInVault(p);
        il.facing = p;
        ServerLevel l = ow(p);
        switch (which) {
            case "dawn" -> {
                stage(p, "end_dawn");
                il.setAnim("die");
                say(p, "dw.1");
                sound(p, "seal", 2f, 0.6f);
                later(60, () -> l.sendParticles(ParticleTypes.END_ROD, il.getX(), il.getY() + 1.5, il.getZ(), 80, 0.8, 1.2, 0.8, 0.04));
                later(130, () -> say(p, "dw.2"));
                later(200, () -> { fade(p, 0xFFFFF4, 60, 60, 30); l.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 2, p.getZ(), 200, 8, 4, 8, 0.06); });
                later(262, () -> Endings.dawn(p));
            }
            case "keeper" -> {
                stage(p, "end_keeper");
                say(p, "ke.1");
                later(70, () -> { il.playAction("bow"); say(p, "ke.2"); });
                later(160, () -> {
                    l.sendParticles(ParticleTypes.LARGE_SMOKE, il.getX(), il.getY() + 1.2, il.getZ(), 40, 0.4, 0.8, 0.4, 0.01);
                    sound(p, "whisper", 1.2f, 0.6f);
                    il.discard();
                });
                later(200, () -> { say(p, "ke.3"); fade(p, 0x000000, 50, 60, 20); });
                later(262, () -> Endings.keeper(p));
            }
            default -> {
                // you go back up the stairs, and lie down: the next sleep is the last one
                stage(p, "long_sleep");
                il.setAnim("kneel");
                say(p, "ls.0");
                obj(p, "lie_down");
                goal(p, pos(p, "bed"));
            }
        }
    }

    // ================================================================== sleep
    /** may the player sleep now? (null: yes; otherwise why not, and something may happen instead) */
    public static String sleepBlocked(ServerPlayer p, BlockPos bed) {
        if (!running(p)) return null;
        String s = stage(p);
        if (s.equals("night") || ((s.equals("return") || s.equals("door") || s.equals("key")) && act(p) >= 4 && isNight(p))) {
            Haunts.bedhead(p, bed);
            return "hud.nightdebt.nosleep";
        }
        if (s.equals("intro") || s.startsWith("end_") || s.equals("final") || s.equals("waves") || s.startsWith("vault") || TALKS.containsKey(p.getUUID()))
            return "hud.nightdebt.nosleep";
        return null;
    }

    // ================================================================== things the player does
    public static void onRead(ServerPlayer p, String id) {
        if (id.startsWith("journal_")) st(p).putBoolean("read_" + id, true);
    }

    public static void onSealed(ServerPlayer p) {
        if (!stage(p).equals("seal")) return;
        st(p).putInt("sealed", st(p).getInt("sealed") + 1);
    }

    public static void onAwake(ServerPlayer p, AwakeVillagerEntity a) {
        ItemStack held = p.getMainHandItem();
        if (held.is(ModItems.NIGHT_SHARD.get())) {
            held.shrink(1);
            p.getInventory().add(new ItemStack(ModItems.DAWN_TINCTURE.get()));
            a.playAction("offer");
            say(p, "aw.trade");
            a.level().playSound(null, a.getX(), a.getY(), a.getZ(), net.minecraft.sounds.SoundEvents.BREWING_STAND_BREW, SoundSource.NEUTRAL, 1f, 0.8f);
            return;
        }
        int k = st(p).getInt("awk") % 4;
        st(p).putInt("awk", k + 1);
        a.playAction(k % 2 == 0 ? "whisper" : "flinch");
        a.lookAt(p, 360, 360);
        say(p, "aw." + (k + 1));
    }

    // ================================================================== talking: lines one after another, while you stand there
    /** a conversation in progress: lines (keys) and things that happen between them (Runnables) */
    static final class Talk {
        final ServerPlayer p;
        final Entity speaker;
        final Object[] steps;
        final Runnable then;
        int i, wait, away;
        boolean warned;

        Talk(ServerPlayer p, Entity speaker, Runnable then, Object[] steps) { this.p = p; this.speaker = speaker; this.then = then; this.steps = steps; }

        /** every tick; true when it is over */
        boolean tick() {
            if (p.hasDisconnected()) return true;
            if (speaker != null && speaker.isAlive() && (speaker.level() != p.level() || speaker.distanceToSqr(p) > 20 * 20)) {
                // you walked off: he waits for you, says so, and then comes after you
                away++;
                if (away == 60 && !warned) { warned = true; say(p, "kp.away"); p.displayClientMessage(net.minecraft.network.chat.Component.translatable("hud.nightdebt.talk"), true); }
                if (away % 40 == 0 && speaker instanceof IlmenEntity il && speaker.level() == p.level()) {
                    Vec3 to = p.position().subtract(il.position()).multiply(1, 0, 1);
                    if (to.length() > 48) il.moveTo(p.getX() - to.normalize().x * 6, p.getY(), p.getZ() - to.normalize().z * 6, il.getYRot(), 0);
                    else { il.rest = "talk"; il.walkTo = il.position().add(to.normalize().scale(to.length() - 4)); }
                }
                return false;
            }
            away = 0;
            if (wait > 0) { wait--; return false; }
            while (i < steps.length) {
                Object o = steps[i++];
                if (o instanceof Runnable r) { r.run(); continue; }
                String key = (String) o;
                say(p, key);
                if (speaker instanceof IlmenEntity il && il.walkTo == null) {
                    boolean his = Lines.ALL.containsKey(key) && Lines.ALL.get(key).speaker().equals("ilmen");
                    String cur = il.getAnim();
                    if (his && (cur.isEmpty() || cur.equals("idle"))) il.setAnim("talk");
                }
                wait = Lines.ticks(key) + 8;
                return false;
            }
            return true;
        }
    }

    static final Map<UUID, Talk> TALKS = new HashMap<>();

    public static boolean talking(ServerPlayer p) { return TALKS.containsKey(p.getUUID()); }

    static void talk(ServerPlayer p, Entity speaker, Runnable then, Object... steps) {
        TALKS.put(p.getUUID(), new Talk(p, speaker, then, steps));
    }

    // ================================================================== choices
    static final Map<UUID, Consumer<String>> ASKING = new HashMap<>();

    static void ask(ServerPlayer p, String id) {
        ASKING.put(p.getUUID(), pick -> afterChoice(p, id, pick));
        Net.toPlayer(p, Msg.of("choice").s("id", id).i("secs", id.equals("end") ? 40 : 20));
    }

    public static void onPick(ServerPlayer p, String id, String pick) {
        Consumer<String> c = ASKING.remove(p.getUUID());
        if (c == null) return;
        String[] opts = Lines.CHOICES.get(id);
        if (opts == null) return;
        if (!Arrays.asList(opts).contains(pick)) pick = opts[0];
        NightDebt.LOG.info("[STORY] choice {} -> {}", id, pick);
        st(p).putString("pick_" + id, pick);
        c.accept(pick);
    }

    static void afterChoice(ServerPlayer p, String id, String pick) {
        switch (id) {
            case "believe" -> {
                IlmenEntity il = ilmenAtPillar(p);
                talk(p, il, () -> act4(p), "kp." + pick, (Runnable) () -> il.playAction("bow"), "kp." + pick + "2");
            }
            case "end" -> ending(p, pick);
            default -> {}
        }
    }

    // ================================================================== the clock
    private static final List<Object[]> LATER = new ArrayList<>();
    private static int clock;

    public static void later(int ticks, Runnable r) { LATER.add(new Object[]{clock + ticks, r}); }

    public static void serverTick(MinecraftServer server) {
        clock++;
        if (!LATER.isEmpty()) for (Object[] o : new ArrayList<>(LATER)) if ((int) o[0] <= clock) {
            LATER.remove(o);
            try { ((Runnable) o[1]).run(); } catch (Throwable ex) { NightDebt.LOG.error("[STORY] a later job failed", ex); }
        }
        for (Talk t : new ArrayList<>(TALKS.values())) {
            try {
                if (t.tick()) { TALKS.remove(t.p.getUUID()); t.then.run(); }
            } catch (Throwable ex) { NightDebt.LOG.error("[STORY] talk failed", ex); TALKS.remove(t.p.getUUID()); }
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            try { Haunts.tick(p); } catch (Throwable ex) { NightDebt.LOG.error("[STORY] haunt failed", ex); }
        }
        if (clock % 20 == 0) for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            try { tick(p); Debt.tick(p); } catch (Throwable ex) { NightDebt.LOG.error("[STORY] tick failed", ex); }
        }
    }
}
