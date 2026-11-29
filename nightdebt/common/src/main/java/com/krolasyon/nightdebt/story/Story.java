package com.krolasyon.nightdebt.story;

import com.krolasyon.nightdebt.NightDebt;
import com.krolasyon.nightdebt.compat.WorldStore;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.Consumer;

/**
 * The story, shared by everyone in the world (one to four players), told in the Hollow: a world like ours, somewhere
 * else, where nothing of ours walks at night. It never takes the camera away; it happens in front of you. A chain of
 * stages, each waiting for something any of the players does, then things happen, Ilmen walks over and talks, and the
 * objective changes for everyone.
 *
 * Prologue (the stripped village) - 1 Broken Beds - 2 Night Leak - 3 The Keeper - 4 Sleepless - 5 Paying the Debt.
 */
public final class Story {
    private Story() {}

    // ================================================================== the shared state, kept with the world
    public static CompoundTag world(MinecraftServer s) {
        WorldStore w = WorldStore.of(s);
        w.setDirty();
        return w.tag;
    }

    public static CompoundTag st(ServerPlayer p) { return world(p.server); }

    public static String stage(MinecraftServer s) { return WorldStore.of(s).tag.getString("stage"); }
    public static String stage(ServerPlayer p) { return stage(p.server); }

    public static int act(MinecraftServer s) { return WorldStore.of(s).tag.getInt("act"); }
    public static int act(ServerPlayer p) { return act(p.server); }

    public static boolean running(MinecraftServer s) { String st = stage(s); return !st.isEmpty() && !st.equals("done"); }
    public static boolean running(ServerPlayer p) { return running(p.server); }

    /** a player's own flags (what they have seen and said) */
    static CompoundTag pst(ServerPlayer p) {
        CompoundTag d = p.getPersistentData();
        if (!d.contains("nightdebt_seen")) d.put("nightdebt_seen", new CompoundTag());
        return d.getCompound("nightdebt_seen");
    }

    static void stage(MinecraftServer s, String st) {
        CompoundTag t = world(s);
        t.putString("stage", st);
        t.putInt("t", 0);
        NightDebt.LOG.info("[STORY] -> {}", st);
    }

    static void act(MinecraftServer s, int n) {
        if (act(s) == n && world(s).contains("act")) return;
        world(s).putInt("act", n);
        for (ServerPlayer p : players(s)) { Net.toPlayer(p, Msg.of("act").i("n", n)); Debt.sync(p); }
        if (n >= 1) later(175, () -> { for (ServerPlayer p : players(s)) card(p, "act" + n); });
    }

    /** true the first time only, for the world */
    public static boolean once(MinecraftServer s, String flag) {
        CompoundTag t = world(s);
        if (t.getBoolean(flag)) return false;
        t.putBoolean(flag, true);
        return true;
    }

    /** true the first time only, for this player */
    public static boolean once(ServerPlayer p, String flag) {
        CompoundTag t = pst(p);
        if (t.getBoolean(flag)) return false;
        t.putBoolean(flag, true);
        return true;
    }

    public static BlockPos pos(MinecraftServer s, String k) {
        CompoundTag t = WorldStore.of(s).tag;
        return t.contains(k) ? BlockPos.of(t.getLong(k)) : null;
    }

    public static BlockPos pos(ServerPlayer p, String k) { return pos(p.server, k); }

    static void pos(MinecraftServer s, String k, BlockPos b) { world(s).putLong(k, b.asLong()); }

    // ------------------------------------------------------------------ the world and who is in it
    public static ServerLevel hollow(MinecraftServer s) {
        ServerLevel l = s.getLevel(Sets.HOLLOW);
        return l != null ? l : s.overworld();
    }

    public static boolean inHollow(ServerPlayer p) { return p.level().dimension() == Sets.HOLLOW; }

    /** everyone taking part: the players in the Hollow */
    public static List<ServerPlayer> players(MinecraftServer s) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (inHollow(p) && !p.isSpectator()) out.add(p);
        return out;
    }

    static ServerPlayer nearest(MinecraftServer s, Vec3 at, double r) {
        ServerPlayer best = null;
        double bd = r * r;
        for (ServerPlayer p : players(s)) { double d = p.position().distanceToSqr(at); if (d < bd) { bd = d; best = p; } }
        return best;
    }

    // ------------------------------------------------------------------ telling everyone
    public static void obj(MinecraftServer s, String key) { obj(s, key, ""); }

    public static void obj(MinecraftServer s, String key, String arg) {
        world(s).putString("obj", key);
        world(s).putString("obj_a", arg);
        for (ServerPlayer p : players(s)) Net.toPlayer(p, Msg.of("obj").s("key", key).s("a", arg));
    }

    public static void obj(ServerPlayer p, String key, String arg) { Net.toPlayer(p, Msg.of("obj").s("key", key).s("a", arg)); }

    static void goal(MinecraftServer s, BlockPos b) { for (ServerPlayer p : players(s)) goal(p, b); }

    static void goal(ServerPlayer p, BlockPos b) {
        if (b == null) Net.toPlayer(p, Msg.of("goal").b("on", false));
        else Net.toPlayer(p, Msg.of("goal").b("on", true).i("x", b.getX()).i("y", b.getY()).i("z", b.getZ()));
    }

    /** a line, to one player */
    public static void say(ServerPlayer p, String key) { Net.toPlayer(p, Msg.of("say").s("key", key)); }

    /** a line, to everyone */
    public static void tell(MinecraftServer s, String key) { for (ServerPlayer p : players(s)) say(p, key); }

    /** a line, to everyone near a place */
    static void tellNear(MinecraftServer s, Vec3 at, double r, String key) {
        for (ServerPlayer p : players(s)) if (p.position().distanceToSqr(at) < r * r) say(p, key);
    }

    /** an explanation card: what is happening and what to do */
    public static void card(ServerPlayer p, String key) {
        if (once(p, "card_" + key)) Net.toPlayer(p, Msg.of("card").s("key", key));
    }

    public static void shake(ServerPlayer p, int ticks) { Net.toPlayer(p, Msg.of("shake").i("ticks", ticks)); }
    static void shakeAll(MinecraftServer s, int ticks) { for (ServerPlayer p : players(s)) shake(p, ticks); }

    public static void scare(ServerPlayer p, int ticks) { Net.toPlayer(p, Msg.of("scare").i("ticks", ticks)); }

    public static void fade(ServerPlayer p, int rgb, int in, int hold, int out) {
        Net.toPlayer(p, Msg.of("fade").i("rgb", rgb).i("in", in).i("hold", hold).i("out", out));
    }

    static void soundAll(MinecraftServer s, String name, float vol, float pitch) {
        for (ServerPlayer p : players(s)) p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get(name), SoundSource.MASTER, vol, pitch);
    }

    static void sound(ServerPlayer p, String name, float vol, float pitch) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.get(name), SoundSource.MASTER, vol, pitch);
    }

    static long day(MinecraftServer s) { return s.overworld().getDayTime() % 24000L; }

    static boolean isNight(MinecraftServer s) { long d = day(s); return d > 13000 && d < 23000; }

    public static boolean isNightFor(ServerPlayer p) { return isNight(p.server); }

    public static void setTimeOf(MinecraftServer s, long t) { setTime(s, t); }

    static void setTime(MinecraftServer s, long t) { s.overworld().setDayTime(s.overworld().getDayTime() / 24000L * 24000L + t); }

    // ================================================================== starting
    /** the first time anyone plays: the Hollow is made ready, a little each tick, and then everyone wakes up in its village */
    public static void start(MinecraftServer s) {
        if (PREP != null) return;
        ServerLevel l = hollow(s);
        CompoundTag old = world(s);
        boolean again = old.getBoolean("looped");
        // the long sleep wakes you in another village, far from the last
        BlockPos near = again && old.contains("village") ? BlockPos.of(old.getLong("village")).offset(1400 + l.random.nextInt(400), 0, 900 + l.random.nextInt(400)) : s.overworld().getSharedSpawnPos();
        CompoundTag t = new CompoundTag();
        t.putBoolean("looped", again);
        WorldStore w = WorldStore.of(s);
        w.tag = t;
        w.tag.putString("stage", "preparing");
        w.setDirty();
        PREP = new Prep(s, near);
        NightDebt.LOG.info("[STORY] preparing the Hollow near {}", near);
    }

    static Prep PREP;

    public static boolean preparing() { return PREP != null; }

    /** making the Hollow ready, one small piece per tick */
    static final class Prep {
        final MinecraftServer s;
        final BlockPos near;
        int step, i;
        BlockPos v, bed;
        final BlockPos[] camps = new BlockPos[3];

        Prep(MinecraftServer s, BlockPos near) { this.s = s; this.near = near; }

        /** true when it is done */
        boolean tick() {
            ServerLevel l = hollow(s);
            if (s.getTickCount() % 40 == 0) for (ServerPlayer p : s.getPlayerList().getPlayers())
                p.displayClientMessage(net.minecraft.network.chat.Component.translatable("hud.nightdebt.preparing"), true);
            switch (step) {
                case 0 -> {
                    // the tries that the biome alone rules out cost nothing: get past many of them at once
                    for (int k = 0; k < 60 && i < Sets.VILLAGE_TRIES && Sets.cheapNo(l, near, i); k++) i++;
                    BlockPos c = i < Sets.VILLAGE_TRIES ? Sets.villageCandidate(l, near, i++) : null;
                    if (c != null || i >= Sets.VILLAGE_TRIES) { v = c != null ? c : Sets.landNear(l, near); step = 1; }
                }
                case 1 -> { bed = Sets.village(l, v); Sets.writeNote(l, bed); step = 2; i = 0; }
                case 2, 3, 4 -> {
                    BlockPos c = Sets.campCandidate(l, v, step - 2, i++);
                    if (c != null) { camps[step - 2] = c; step++; i = 0; }
                }
                case 5 -> {
                    BlockPos c = Sets.pillarCandidate(l, v, i++);
                    if (c != null) { pos(s, "pillar", c); step = 6; }
                }
                default -> { finish(); return true; }
            }
            return false;
        }

        void finish() {
            pos(s, "village", v);
            pos(s, "bed", bed);
            for (int k = 0; k < 3; k++) pos(s, "camp" + k, camps[k]);
            s.overworld().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(true, s);
            s.overworld().getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(true, s);
            // late afternoon: the first night is only a minute away
            setTime(s, 11200);
            world(s).putInt("debt", world(s).getBoolean("looped") ? 1 : 0);
            stage(s, "intro");
            world(s).putInt("act", 0);
            for (ServerPlayer p : s.getPlayerList().getPlayers()) join(p);
            later(40, () -> tell(s, "pro.1"));
            later(160, () -> tell(s, "pro.2"));
        }
    }

    /** someone joins the story (at the start, or later on): into the Hollow, by the others */
    public static void join(ServerPlayer p) {
        MinecraftServer s = p.server;
        ServerLevel l = hollow(s);
        BlockPos v = pos(s, "village");
        if (v == null) return;
        p.getPersistentData().putBoolean("nightdebt_began", true);
        Vec3 at = null;
        for (ServerPlayer o : players(s)) if (o != p) { at = o.position(); break; }
        if (at == null) at = new Vec3(v.getX() + 0.5 + l.random.nextInt(3) - 1, v.getY(), v.getZ() - 2.5);
        p.teleportTo(l, at.x, at.y, at.z, 180f, 0f);
        p.setRespawnPosition(Sets.HOLLOW, v, 0f, true, false);
        Debt.d(p).putFloat("wake", 20);
        Net.toPlayer(p, Msg.of("act").i("n", act(s)));
        String obj = world(s).getString("obj");
        if (!obj.isEmpty()) obj(p, obj, world(s).getString("obj_a"));
        later(60, () -> card(p, "start"));
        Debt.sync(p);
        NightDebt.LOG.info("[STORY] {} joins", p.getName().getString());
    }

    /** development: straight to a stage */
    public static void jump(ServerPlayer p, String st) {
        MinecraftServer s = p.server;
        if (!running(s)) start(s);
        switch (st) {
            case "camps" -> { pillarUp(s, false); toCamps(s); }
            case "seal" -> { pillarUp(s, false); act2(s); }
            case "pillar" -> { pillarUp(s, false); act3(s); }
            case "night" -> { pillarUp(s, false); ilmenAtPillar(s); act4(s); }
            case "return" -> { pillarUp(s, false); ilmenAtPillar(s); act(s, 4); stage(s, "return"); obj(s, "return"); }
            case "door" -> { pillarUp(s, false); ilmenAtPillar(s); act(s, 4); giveKey(s); }
            case "vault" -> { pillarUp(s, false); giveKey(s); onDoor(p); goDown(p); }
            default -> stage(s, st);
        }
    }

    // ================================================================== once a second
    static void tick(MinecraftServer s) {
        if (!running(s)) return;
        List<ServerPlayer> ps = players(s);
        if (ps.isEmpty()) return;
        CompoundTag w = world(s);
        int t = w.getInt("t") + 1;
        w.putInt("t", t);
        String stage = stage(s);
        boolean night = isNight(s);
        for (ServerPlayer p : ps) Haunts.second(p, stage, night);
        if (act(s) >= 2 && !stage.equals("waves") && !stage.startsWith("vault") && !stage.startsWith("end") && !stage.equals("final"))
            for (ServerPlayer p : ps) Cracks.director(p);
        if (!TALKS.isEmpty() || ASKING != null) return;
        switch (stage) {
            case "intro" -> intro(s, ps, t);
            case "sleep" -> {
                if (night && once(s, "said_dark")) tell(s, "pro.dark");
                if (t % 10 == 1) goal(s, pos(s, "bed"));
            }
            case "camps" -> camps(s, ps, t);
            case "seal" -> seal(s, ps, t);
            case "pillar" -> {
                IlmenEntity il = ilmenAtPillar(s);
                if (t % 10 == 1) goal(s, il.blockPosition());
                ServerPlayer p = nearest(s, il.position(), 14);
                if (p != null) keeperTalk(s, p, il);
            }
            case "night" -> {
                if (!night && !w.getBoolean("dark")) {
                    if (t % 60 == 1) obj(s, "wait_night");
                } else if (night) {
                    if (!w.getBoolean("dark")) {
                        w.putBoolean("dark", true);
                        obj(s, "survive");
                        later(300, () -> tell(s, "sl.1"));
                        for (ServerPlayer p : ps) card(p, "sleepless");
                    }
                    if (t % 20 == 0) for (ServerPlayer p : ps) Net.toPlayer(p, Msg.of("dawn").i("secs", (int) ((23000 - day(s)) / 20)));
                } else {
                    for (ServerPlayer p : ps) Net.toPlayer(p, Msg.of("dawn").i("secs", 0));
                    stage(s, "return");
                    tell(s, "think.dawn");
                    obj(s, "return");
                }
            }
            case "return" -> {
                IlmenEntity il = ilmenAtPillar(s);
                if (t % 10 == 1) goal(s, il.blockPosition());
                ServerPlayer p = nearest(s, il.position(), 12);
                if (p != null) keyTalk(s, p, il);
            }
            case "door" -> {
                if (t % 10 == 1) goal(s, Sets.doorFront(pos(s, "pillar"), pos(s, "village")));
                boolean any = false;
                for (ServerPlayer p : ps) if (p.getInventory().contains(new ItemStack(ModItems.VAULT_KEY.get()))) any = true;
                if (!any && t % 30 == 0) ps.get(0).getInventory().add(new ItemStack(ModItems.VAULT_KEY.get()));
            }
            case "descend" -> {
                BlockPos c = pos(s, "vault");
                if (t % 10 == 1) goal(s, Sets.vaultEntry(c));
                for (ServerPlayer p : ps) if (inVault(p)) { vaultTalk(s, p); break; }
            }
            case "waves" -> waves(s, ps);
            default -> {}
        }
    }

    // ------------------------------------------------------------------ prologue
    static void intro(MinecraftServer s, List<ServerPlayer> ps, int t) {
        BlockPos v = pos(s, "village");
        CompoundTag w = world(s);
        if (!w.getBoolean("saw_bed")) {
            for (ServerPlayer p : ps)
                for (int[] h : new int[][]{{-12, -12}, {12, -12}, {-12, 12}})
                    if (!w.getBoolean("saw_bed") && p.blockPosition().distSqr(v.offset(h[0], 0, h[1])) < 3.5 * 3.5) {
                        w.putBoolean("saw_bed", true);
                        say(p, "pro.house");
                        later(110, () -> tell(s, "pro.3"));
                    }
            if (t > 25 && !w.getBoolean("saw_bed")) { w.putBoolean("saw_bed", true); tell(s, "pro.3"); }
            return;
        }
        // the wall writes itself when no one is looking at it
        if (!w.getBoolean("wall")) {
            double[] sp = Sets.wallSpot(v);
            Vec3 wall = new Vec3(sp[0], sp[1], sp[2]);
            boolean watched = false, near = false;
            for (ServerPlayer p : ps) {
                if (p.position().distanceTo(wall) < 18) near = true;
                if (p.getViewVector(1f).dot(wall.subtract(p.getEyePosition()).normalize()) > 0.2) watched = true;
            }
            if ((near && !watched && t > 8) || t > 40) {
                w.putBoolean("wall", true);
                Sets.writeWall(hollow(s), v);
                hollow(s).playSound(null, wall.x, wall.y, wall.z, ModSounds.get("scrawl"), SoundSource.MASTER, 1.8f, 1f);
                later(30, () -> { tell(s, "pro.4"); shakeAll(s, 8); });
                later(130, () -> tell(s, "pro.5"));
                later(250, () -> tell(s, "pro.6"));
                later(330, () -> { stage(s, "sleep"); obj(s, "sleep"); goal(s, pos(s, "bed")); });
            }
        }
    }

    /** a night was slept through */
    public static void onSlept(MinecraftServer s) {
        String st = stage(s);
        if (st.equals("sleep")) {
            stage(s, "morning");
            goal(s, null);
            later(60, () -> tell(s, "pil.1"));
            later(150, () -> {
                tell(s, "pil.2");
                shakeAll(s, 60);
                pillarUp(s, true);
                goal(s, pos(s, "pillar"));
            });
            later(290, () -> { tell(s, "pil.3"); soundAll(s, "count", 1.4f, 0.9f); shakeAll(s, 14); });
            later(340, () -> tell(s, "pil.4"));
            later(440, () -> toCamps(s));
        } else if (st.equals("long_sleep")) {
            stage(s, "end_sleep");
            for (ServerPlayer p : players(s)) { say(p, "ls.1"); fade(p, 0x000000, 20, 140, 0); }
            later(70, () -> { tell(s, "ls.2"); soundAll(s, "count", 1.4f, 0.9f); });
            later(170, () -> Endings.longSleep(s));
        }
    }

    static void pillarUp(MinecraftServer s, boolean slow) {
        if (world(s).getBoolean("pillar_up")) return;
        world(s).putBoolean("pillar_up", true);
        ServerLevel l = hollow(s);
        BlockPos pil = pos(s, "pillar"), v = pos(s, "village");
        Sets.plaza(l, pil);
        if (!slow) { Sets.pillar(l, pil, v); return; }
        for (int k = 0; k < Sets.PILLAR_H; k++) {
            final int kk = k;
            later(k / 2, () -> Sets.pillarLayer(l, pil, v, kk));
        }
        l.playSound(null, pil.getX(), pil.getY() + 20, pil.getZ(), ModSounds.get("pillar_rise"), SoundSource.AMBIENT, 30f, 0.8f);
    }

    // ------------------------------------------------------------------ act 1
    static void toCamps(MinecraftServer s) {
        pillarUp(s, false);
        stage(s, "camps");
        act(s, 1);
        ServerLevel l = hollow(s);
        for (int i = 0; i < 3; i++) if (once(s, "campbuilt" + i)) Sets.camp(l, pos(s, "camp" + i), i);
        later(60, () -> tell(s, "think.camps"));
        obj(s, "camps", "0");
    }

    static void camps(MinecraftServer s, List<ServerPlayer> ps, int t) {
        CompoundTag w = world(s);
        int n = 0;
        for (int i = 0; i < 3; i++) {
            Item j = ModItems.byName("journal_" + (i + 1));
            for (ServerPlayer p : ps) {
                if (!w.getBoolean("j" + i) && p.getInventory().contains(new ItemStack(j))) { w.putBoolean("j" + i, true); say(p, "think.journal"); }
                BlockPos c = pos(s, "camp" + i);
                if (c != null && p.blockPosition().distSqr(c) < 10 * 10 && once(p, "campseen" + i)) say(p, "think.camp");
            }
            if (w.getBoolean("j" + i)) n++;
        }
        if (!String.valueOf(n).equals(w.getString("obj_a"))) obj(s, "camps", String.valueOf(n));
        for (ServerPlayer p : ps) {
            BlockPos next = null;
            double nd = Double.MAX_VALUE;
            for (int i = 0; i < 3; i++) if (!w.getBoolean("j" + i)) {
                BlockPos c = pos(s, "camp" + i);
                if (c != null && c.distSqr(p.blockPosition()) < nd) { nd = c.distSqr(p.blockPosition()); next = c; }
            }
            if (next != null && t % 3 == 0) goal(p, next);
        }
        if (n >= 3 && t > 3) {
            goal(s, null);
            stage(s, "sealers");
            tell(s, "sea.1");
            later(170, () -> { tell(s, "sea.2"); soundAll(s, "whisper", 1f, 0.7f); });
            later(300, () -> { tell(s, "sea.3"); shakeAll(s, 30); soundAll(s, "pillar_rise", 0.6f, 0.6f); });
            later(440, () -> act2(s));
        }
    }

    // ------------------------------------------------------------------ act 2
    static final int SEALS = 2;

    static void act2(MinecraftServer s) {
        stage(s, "seal");
        act(s, 2);
        obj(s, "seal", world(s).getInt("sealed") + "|" + SEALS);
        if (once(s, "firstcrack")) {
            List<ServerPlayer> ps = players(s);
            if (ps.isEmpty()) return;
            ServerPlayer p = ps.get(0);
            Vec3 look = p.getViewVector(1f).multiply(1, 0, 1).normalize();
            if (look.lengthSqr() < 0.1) look = new Vec3(0, 0, 1);
            Vec3 at = p.position().add(look.scale(30));
            CrackEntity c = Cracks.open(hollow(s), at.x, at.z, true, p);
            if (c != null) {
                c.first = true;
                shakeAll(s, 20);
                later(30, () -> tell(s, "cr.1"));
            }
        }
    }

    static void seal(MinecraftServer s, List<ServerPlayer> ps, int t) {
        CompoundTag w = world(s);
        int n = w.getInt("sealed");
        String a = n + "|" + SEALS;
        if (!a.equals(w.getString("obj_a"))) obj(s, "seal", a);
        for (ServerPlayer p : ps) {
            if (t == 40 && !p.getInventory().contains(new ItemStack(ModBlocks.SEAL_LANTERN.get()))) say(p, "think.lantern");
            var cs = Cracks.around(hollow(s), p.position(), 220);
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
            if (cs.isEmpty() && t % 15 == 0) {
                double ang = hollow(s).random.nextDouble() * Math.PI * 2;
                Cracks.open(hollow(s), p.getX() + Math.cos(ang) * 35, p.getZ() + Math.sin(ang) * 35, false, p);
            }
        }
        if (n >= SEALS) act3(s);
    }

    public static void onSealed(MinecraftServer s) {
        if (!stage(s).equals("seal")) return;
        world(s).putInt("sealed", world(s).getInt("sealed") + 1);
    }

    // ------------------------------------------------------------------ act 3: Ilmen walks up and talks
    static void act3(MinecraftServer s) {
        stage(s, "pillar");
        act(s, 3);
        tell(s, "think.lean");
        obj(s, "pillar");
        ilmenAtPillar(s);
    }

    static void meet(IlmenEntity il, ServerPlayer p) {
        il.facing = p;
        il.rest = "talk";
        il.walkTo = il.position().add(p.position().subtract(il.position()).multiply(1, 0, 1).normalize().scale(Math.min(4, Math.max(0, il.distanceTo(p) - 3))));
    }

    static void keeperTalk(MinecraftServer s, ServerPlayer p, IlmenEntity il) {
        stage(s, "keeper");
        goal(s, null);
        obj(s, "listen");
        meet(il, p);
        talk(s, il, () -> ask(s, "believe"),
                "kp.0", "kp.1", "kp.2",
                (Runnable) () -> il.playAction("raise_lantern"), "kp.3",
                (Runnable) () -> il.setAnim("talk"), "kp.5", "kp.6",
                (Runnable) () -> il.playAction("point"), "kp.7",
                (Runnable) () -> { il.setAnim("seal"); shakeAll(s, 20); }, "kp.9", "kp.10",
                (Runnable) () -> il.setAnim("talk"), "kp.11");
    }

    static void act4(MinecraftServer s) {
        stage(s, "night");
        act(s, 4);
        world(s).putBoolean("dark", false);
        obj(s, "wait_night");
        IlmenEntity il = ilmenAtPillar(s);
        il.setAnim("");
        il.facing = null;
        // "the light is going": dusk comes on as he finishes
        if (!isNight(s)) setTime(s, 12300);
    }

    public static IlmenEntity ilmenAtPillar(MinecraftServer s) {
        ServerLevel l = hollow(s);
        BlockPos pil = pos(s, "pillar"), v = pos(s, "village");
        pillarUp(s, false);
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
    static void keyTalk(MinecraftServer s, ServerPlayer p, IlmenEntity il) {
        stage(s, "key");
        goal(s, null);
        obj(s, "listen");
        meet(il, p);
        talk(s, il, () -> { il.setAnim(""); giveKey(s); },
                "key.0",
                (Runnable) () -> { il.playAction("point"); p.getInventory().add(new ItemStack(ModItems.VAULT_KEY.get())); sound(p, "seal", 0.8f, 1.4f); }, "key.2",
                (Runnable) () -> il.setAnim("talk"), "key.3", "key.4",
                (Runnable) () -> il.playAction("bow"), "key.5");
    }

    static void giveKey(MinecraftServer s) {
        stage(s, "door");
        boolean any = false;
        for (ServerPlayer p : players(s)) if (p.getInventory().contains(new ItemStack(ModItems.VAULT_KEY.get()))) any = true;
        List<ServerPlayer> ps = players(s);
        if (!any && !ps.isEmpty()) ps.get(0).getInventory().add(new ItemStack(ModItems.VAULT_KEY.get()));
        act(s, 4);
        obj(s, "vault");
        goal(s, Sets.doorFront(pos(s, "pillar"), pos(s, "village")));
    }

    /** the key in the door: it opens on a stair winding down into the ground */
    public static void onDoor(ServerPlayer p) {
        MinecraftServer s = p.server;
        boolean key = p.getInventory().contains(new ItemStack(ModItems.VAULT_KEY.get()));
        if (!key || !stage(s).equals("door")) {
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable("hud.nightdebt.locked"), true);
            return;
        }
        ServerLevel l = hollow(s);
        BlockPos pil = pos(s, "pillar"), v = pos(s, "village");
        Sets.openDoor(l, pil, v);
        BlockPos c = Sets.vaultCenter(l, pil);
        pos(s, "vault", c);
        for (IlmenEntity e : l.getEntitiesOfClass(IlmenEntity.class, new AABB(pil).inflate(40), e -> !e.getTags().contains("nightdebt_apparition"))) {
            l.sendParticles(ParticleTypes.LARGE_SMOKE, e.getX(), e.getY() + 1, e.getZ(), 20, 0.3, 0.6, 0.3, 0.01);
            e.discard();
        }
        ilmenInVault(s);
        shakeAll(s, 30);
        stage(s, "descend");
        act(s, 5);
        obj(s, "descend");
        tell(s, "think.door");
        for (ServerPlayer o : players(s)) Debt.sync(o);
    }

    public static void goDown(ServerPlayer p) {
        BlockPos e = Sets.vaultEntry(pos(p.server, "vault"));
        p.teleportTo(hollow(p.server), e.getX() + 0.5, e.getY(), e.getZ() + 0.5, 0f, 0f);
    }

    static IlmenEntity ilmenInVault(MinecraftServer s) {
        ServerLevel l = hollow(s);
        BlockPos c = pos(s, "vault");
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
    static void vaultTalk(MinecraftServer s, ServerPlayer p) {
        stage(s, "vault_talk");
        goal(s, null);
        say(p, "va.1");
        IlmenEntity il = ilmenInVault(s);
        il.facing = p;
        int n = Math.max(1, players(s).size());
        world(s).putInt("waves", Mth.clamp(Debt.debt(s) + 1, 2, 6));
        world(s).putInt("wave", 0);
        world(s).putInt("pause", 6);
        world(s).putInt("crowd", n);
        sound(p, "toll", 1.5f, 0.6f);
        later(110, () -> talk(s, il, () -> {
            il.setAnim("seal");
            stage(s, "waves");
            obj(s, "waves", String.valueOf(world(s).getInt("waves")));
        }, (Runnable) () -> il.setAnim("talk"), "va.2"));
    }

    static void waves(MinecraftServer s, List<ServerPlayer> ps) {
        ServerLevel l = hollow(s);
        BlockPos c = pos(s, "vault");
        boolean anyIn = false;
        for (ServerPlayer p : ps) if (inVault(p)) anyIn = true;
        if (c == null || !anyIn) return;
        CompoundTag w = world(s);
        int total = w.getInt("waves"), wv = w.getInt("wave");
        int pause = w.getInt("pause");
        if (pause > 0) {
            w.putInt("pause", pause - 1);
            if (pause - 1 == 0) {
                if (wv >= total) { finale(s); return; }
                startWave(s, l, c, wv + 1, total);
            }
            return;
        }
        List<Mob> alive = l.getEntitiesOfClass(Mob.class, new AABB(c).inflate(60), m -> m.getTags().contains("nightdebt_wave") && m.isAlive());
        int el = w.getInt("wave_t") + 1;
        w.putInt("wave_t", el);
        for (Mob m : alive) if (m.getY() < c.getY() - 25) m.discard();
        if (alive.isEmpty() || el > 75) {
            for (Mob m : alive) { l.sendParticles(ParticleTypes.LARGE_SMOKE, m.getX(), m.getY() + 1, m.getZ(), 12, 0.3, 0.5, 0.3, 0.01); m.discard(); }
            for (ServerPlayer p : ps) Net.toPlayer(p, Msg.of("title").s("t", "hud.nightdebt.paid").s("s", "").s("a", ""));
            soundAll(s, "toll", 1.5f, 1.2f);
            Debt.setDebt(s, Debt.debt(s) - 1);
            for (ServerPlayer p : ps) Debt.addWake(p, -10);
            w.putInt("pause", 7);
            obj(s, "waves", String.valueOf(total - wv));
            NightDebt.LOG.info("[STORY] night {} of {} paid", wv, total);
        } else if (el % 12 == 0) {
            for (Mob m : alive) if (m.getTarget() == null) m.setTarget(nearest(s, m.position(), 80));
        }
    }

    /** a night in the vault: the things you owe come up the rows - more of them for more people */
    static void startWave(MinecraftServer s, ServerLevel l, BlockPos c, int wv, int total) {
        CompoundTag w = world(s);
        w.putInt("wave", wv);
        w.putInt("wave_t", 0);
        for (ServerPlayer p : players(s)) Net.toPlayer(p, Msg.of("title").s("t", "hud.nightdebt.night_n").s("s", "hud.nightdebt.night_sub").s("a", wv + "|" + total));
        soundAll(s, "toll", 2f, 0.7f);
        if (wv == 1 || wv == total) tell(s, "think.wave");
        int crowd = Math.max(1, players(s).size());
        int n = Math.min(14, 2 + wv + Debt.debt(s) / 2 + (crowd - 1) * 2);
        for (int i = 0; i < n; i++) {
            BlockPos at = Sets.vaultEdge(l, c, i + wv * 7);
            Mob m = (i % 3 == 0 && wv >= 2) ? ModEntities.ECHO.get().create(l) : ModEntities.SLEEPWALKER.get().create(l);
            if (m == null) continue;
            m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, l.random.nextFloat() * 360, 0);
            m.addTag("nightdebt_wave");
            m.setPersistenceRequired();
            if (m instanceof EchoEntity e) Haunts.mutate(e, Debt.debt(s));
            if (m instanceof SleepwalkerEntity sw) sw.awake = true;
            m.setTarget(nearest(s, m.position(), 80));
            l.addFreshEntity(m);
            l.sendParticles(ParticleTypes.LARGE_SMOKE, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 14, 0.3, 0.6, 0.3, 0.01);
        }
    }

    public static boolean inVault(ServerPlayer p) {
        BlockPos c = pos(p.server, "vault");
        return c != null && inHollow(p) && Sets.inVault(c, p.getX(), p.getY(), p.getZ());
    }

    /** dying in the vault: back at the foot of the stairs; if everyone is down, the night starts again */
    public static void onVaultDeath(ServerPlayer p) {
        MinecraftServer s = p.server;
        BlockPos c = pos(s, "vault");
        if (c == null) return;
        ServerLevel l = hollow(s);
        CompoundTag w = world(s);
        boolean others = false;
        for (ServerPlayer o : players(s)) if (o != p && inVault(o) && o.isAlive()) others = true;
        if (!others) {
            for (Mob m : l.getEntitiesOfClass(Mob.class, new AABB(c).inflate(60), m -> m.getTags().contains("nightdebt_wave"))) m.discard();
            if (stage(s).equals("waves") && w.getInt("pause") == 0) {
                w.putInt("wave", Math.max(0, w.getInt("wave") - 1));
                w.putInt("pause", 6);
            }
        }
        String st = stage(s);
        if (st.equals("waves") || st.equals("final") || st.startsWith("vault")) goDown(p);
        later(40, () -> say(p, "think.died"));
    }

    static void finale(MinecraftServer s) {
        stage(s, "final");
        ServerLevel l = hollow(s);
        BlockPos c = pos(s, "vault");
        for (SleeplessEntity e : l.getEntitiesOfClass(SleeplessEntity.class, new AABB(c).inflate(80))) e.discard();
        for (Mob m : l.getEntitiesOfClass(Mob.class, new AABB(c).inflate(50), m -> m instanceof net.minecraft.world.entity.monster.Enemy && !(m instanceof IlmenEntity))) {
            l.sendParticles(ParticleTypes.LARGE_SMOKE, m.getX(), m.getY() + 1, m.getZ(), 10, 0.3, 0.5, 0.3, 0.01);
            m.discard();
        }
        IlmenEntity il = ilmenInVault(s);
        ServerPlayer p = nearest(s, il.position(), 80);
        if (p != null) meet(il, p);
        obj(s, "listen");
        talk(s, il, () -> ask(s, "end"),
                "fin.1",
                (Runnable) () -> il.playAction("raise_lantern"), "fin.2",
                (Runnable) () -> il.setAnim("talk"), "fin.3",
                (Runnable) () -> il.playAction("point"), "fin.4");
    }

    // ================================================================== endings, played out where you stand
    static void ending(MinecraftServer s, String which) {
        IlmenEntity il = ilmenInVault(s);
        ServerLevel l = hollow(s);
        switch (which) {
            case "dawn" -> {
                stage(s, "end_dawn");
                il.setAnim("die");
                tell(s, "dw.1");
                soundAll(s, "seal", 2f, 0.6f);
                later(60, () -> l.sendParticles(ParticleTypes.END_ROD, il.getX(), il.getY() + 1.5, il.getZ(), 80, 0.8, 1.2, 0.8, 0.04));
                later(130, () -> tell(s, "dw.2"));
                later(200, () -> { for (ServerPlayer p : players(s)) { fade(p, 0xFFFFF4, 60, 60, 30); l.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 2, p.getZ(), 200, 8, 4, 8, 0.06); } });
                later(262, () -> Endings.dawn(s));
            }
            case "keeper" -> {
                stage(s, "end_keeper");
                tell(s, "ke.1");
                later(70, () -> { il.playAction("bow"); tell(s, "ke.2"); });
                later(160, () -> {
                    l.sendParticles(ParticleTypes.LARGE_SMOKE, il.getX(), il.getY() + 1.2, il.getZ(), 40, 0.4, 0.8, 0.4, 0.01);
                    soundAll(s, "whisper", 1.2f, 0.6f);
                    il.discard();
                });
                later(200, () -> { tell(s, "ke.3"); for (ServerPlayer p : players(s)) fade(p, 0x000000, 50, 60, 20); });
                later(262, () -> Endings.keeper(s));
            }
            default -> {
                stage(s, "long_sleep");
                il.setAnim("kneel");
                tell(s, "ls.0");
                obj(s, "lie_down");
                goal(s, pos(s, "bed"));
            }
        }
    }

    // ================================================================== sleep
    public static String sleepBlocked(ServerPlayer p, BlockPos bed) {
        if (!running(p) || !inHollow(p)) return null;
        String st = stage(p);
        if (st.equals("night") || ((st.equals("return") || st.equals("door") || st.equals("key") || st.equals("descend")) && act(p) >= 4 && isNight(p.server))) {
            Haunts.bedhead(p, bed);
            return "hud.nightdebt.nosleep";
        }
        if (st.equals("intro") || st.startsWith("end_") || st.equals("final") || st.equals("waves") || st.startsWith("vault") || !TALKS.isEmpty())
            return "hud.nightdebt.nosleep";
        return null;
    }

    // ================================================================== things the players do
    public static void onRead(ServerPlayer p, String id) {
        if (id.startsWith("journal_")) pst(p).putBoolean("read_" + id, true);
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
        int k = pst(p).getInt("awk") % 4;
        pst(p).putInt("awk", k + 1);
        a.playAction(k % 2 == 0 ? "whisper" : "flinch");
        a.lookAt(p, 360, 360);
        say(p, "aw." + (k + 1));
    }

    // ================================================================== talking: lines one after another, to everyone near
    static final class Talk {
        final MinecraftServer s;
        final Entity speaker;
        final Object[] steps;
        final Runnable then;
        int i, wait, away;
        boolean warned;

        Talk(MinecraftServer s, Entity speaker, Runnable then, Object[] steps) { this.s = s; this.speaker = speaker; this.then = then; this.steps = steps; }

        boolean tick() {
            ServerPlayer p = speaker == null ? null : nearest(s, speaker.position(), 400);
            if (speaker != null && speaker.isAlive() && (p == null || p.distanceToSqr(speaker) > 20 * 20)) {
                away++;
                if (away == 60 && !warned && p != null) { warned = true; tellNear(s, speaker.position(), 64, "kp.away"); }
                if (away % 40 == 0 && p != null && speaker instanceof IlmenEntity il) {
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
                if (speaker != null) tellNear(s, speaker.position(), 40, key);
                else tell(s, key);
                if (speaker instanceof IlmenEntity il && il.walkTo == null) {
                    boolean his = Lines.ALL.containsKey(key) && Lines.ALL.get(key).speaker().equals("ilmen");
                    String cur = il.getAnim();
                    if (his && (cur.isEmpty() || cur.equals("idle"))) il.setAnim("talk");
                    if (p != null) il.facing = p;
                }
                wait = Lines.ticks(key) + 8;
                return false;
            }
            return true;
        }
    }

    static final List<Talk> TALKS = new ArrayList<>();

    public static boolean talking(ServerPlayer p) { return !TALKS.isEmpty(); }

    static void talk(MinecraftServer s, Entity speaker, Runnable then, Object... steps) { TALKS.add(new Talk(s, speaker, then, steps)); }

    // ================================================================== choices: the first to answer answers for everyone
    static String ASKING;
    static Consumer<String> ASK_THEN;

    static void ask(MinecraftServer s, String id) {
        ASKING = id;
        ASK_THEN = pick -> afterChoice(s, id, pick);
        for (ServerPlayer p : players(s)) Net.toPlayer(p, Msg.of("choice").s("id", id).i("secs", id.equals("end") ? 40 : 20));
    }

    public static void onPick(ServerPlayer p, String id, String pick) {
        if (ASKING == null || !ASKING.equals(id)) return;
        String[] opts = Lines.CHOICES.get(id);
        if (opts == null) return;
        if (!Arrays.asList(opts).contains(pick)) pick = opts[0];
        Consumer<String> c = ASK_THEN;
        ASKING = null;
        ASK_THEN = null;
        NightDebt.LOG.info("[STORY] choice {} -> {} (by {})", id, pick, p.getName().getString());
        world(p.server).putString("pick_" + id, pick);
        for (ServerPlayer o : players(p.server)) if (o != p) Net.toPlayer(o, Msg.of("choice_close"));
        c.accept(pick);
    }

    static void afterChoice(MinecraftServer s, String id, String pick) {
        switch (id) {
            case "believe" -> {
                IlmenEntity il = ilmenAtPillar(s);
                talk(s, il, () -> act4(s), "kp." + pick, (Runnable) () -> il.playAction("bow"), "kp." + pick + "2");
            }
            case "end" -> ending(s, pick);
            default -> {}
        }
    }

    // ================================================================== the clock
    private static final List<Object[]> LATER = new ArrayList<>();
    private static int clock;

    public static void later(int ticks, Runnable r) { LATER.add(new Object[]{clock + ticks, r}); }

    public static void serverTick(MinecraftServer server) {
        clock++;
        if (PREP != null) {
            try { if (PREP.tick()) PREP = null; } catch (Throwable ex) { NightDebt.LOG.error("[STORY] preparing failed", ex); PREP = null; }
        }
        if (!LATER.isEmpty()) for (Object[] o : new ArrayList<>(LATER)) if ((int) o[0] <= clock) {
            LATER.remove(o);
            try { ((Runnable) o[1]).run(); } catch (Throwable ex) { NightDebt.LOG.error("[STORY] a later job failed", ex); }
        }
        for (Talk t : new ArrayList<>(TALKS)) {
            try {
                if (t.tick()) { TALKS.remove(t); t.then.run(); }
            } catch (Throwable ex) { NightDebt.LOG.error("[STORY] talk failed", ex); TALKS.remove(t); }
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            try { if (inHollow(p)) Haunts.tick(p); } catch (Throwable ex) { NightDebt.LOG.error("[STORY] haunt failed", ex); }
        }
        if (clock % 20 == 0) {
            try { tick(server); } catch (Throwable ex) { NightDebt.LOG.error("[STORY] tick failed", ex); }
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                try { Debt.tick(p); } catch (Throwable ex) { NightDebt.LOG.error("[STORY] debt failed", ex); }
            }
        }
    }

    /** a world that was closed and opened again: the story's people are not ticking any more */
    public static void reset() {
        PREP = null;
        TALKS.clear();
        LATER.clear();
        ASKING = null;
        ASK_THEN = null;
    }
}
