package com.krolasyon.tidebell.story;

import com.krolasyon.tidebell.Tidebell;
import com.krolasyon.tidebell.combat.Combat;
import com.krolasyon.tidebell.entity.*;
import com.krolasyon.tidebell.entity.Clockwork.Kind;
import com.krolasyon.tidebell.net.Net;
import com.krolasyon.tidebell.world.SeaMap;
import com.mojang.brigadier.Command;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.*;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/** The story: a list of steps, each a cutscene, a place to reach, or a fight. One captain per world. */
@Mod.EventBusSubscriber(modid = Tidebell.ID)
public final class Story {
    record Spawn(Kind k, double x, double z) {}
    record Step(String type, String cut, String goal, Vec3 at, double r, String music, Spawn[][] waves) {}
    static final double Q = SeaMap.QUAY + 1, B = SeaMap.BED + 1, K = SeaMap.KEEP + 1, D = SeaMap.DIAL + 1;
    private static Step cut(String c) { return new Step("cut", c, "", Vec3.ZERO, 0, "", null); }
    private static Step go(String goal, double x, double y, double z, double r) { return new Step("go", null, goal, new Vec3(x, y, z), r, "explore", null); }
    private static Step fight(String goal, double x, double y, double z, String music, Spawn[]... w) { return new Step("fight", null, goal, new Vec3(x, y, z), 0, music, w); }
    private static Spawn[] w(Object... o) { Spawn[] s = new Spawn[o.length / 3]; for (int i = 0; i < s.length; i++) s[i] = new Spawn((Kind) o[i * 3], ((Number) o[i * 3 + 1]).doubleValue(), ((Number) o[i * 3 + 2]).doubleValue()); return s; }
    static final Kind DE = Kind.DECKHAND, GU = Kind.GUNNER, BR = Kind.BRUTE;
    static final Step[] STEPS = {
            cut("intro"), go("nil", .5, Q, -17, 4), cut("nil"),
            fight("first", .5, Q, -15, "combat", w(DE, -2, -3, DE, 3, -4)), cut("nil2"),
            go("sea", .5, B, 56, 9), fight("ambush", 0, B, 52, "combat", w(DE, -4, 64, DE, 3, 66, DE, 0, 69, GU, -7, 72)),
            go("wreck", .5, B, 114, 5), cut("wreck"),
            fight("escape", .5, B, 122, "combat", w(DE, -3, 111, DE, 3, 112), w(BR, 0, 108, DE, -4, 110)),
            go("ship", -4, B + 1, 191, 8), cut("ship"),
            fight("defend", -5, B + 1, 212, "combat", w(DE, -8, 230, DE, 2, 231, DE, -2, 233), w(DE, 4, 226, GU, -8, 232, GU, 3, 233, DE, -10, 226), w(BR, -2, 232, DE, 4, 228, DE, -9, 228)),
            cut("breach"), go("gate", .5, K, 262, 7), cut("fortress"),
            fight("court", .5, K, 272, "combat", w(DE, -4, 290, DE, 4, 290, GU, 9, 294), w(DE, 0, 292, DE, -6, 292, GU, 9, 294), w(BR, 0, 294, DE, -6, 292)),
            go("dial", .5, D, 313, 5), cut("admiral"),
            fight("boss", .5, D, 322, "boss", w(Kind.ADMIRAL, .5, 334)), cut("choice"),
            new Step("choice", null, "", new Vec3(.5, D, 331), 0, "sad", null), cut("tide")};

    // ---------------------------------------------------------------- what is saved
    static final class Data extends SavedData {
        int step = -1; UUID who; String backDim = "minecraft:overworld"; double bx, by, bz; int mode; boolean dirty, still, offered;
        static Data load(CompoundTag t) { Data d = new Data(); d.step = t.getInt("step"); if (t.hasUUID("who")) d.who = t.getUUID("who"); d.backDim = t.getString("dim"); d.bx = t.getDouble("x"); d.by = t.getDouble("y"); d.bz = t.getDouble("z"); d.mode = t.getInt("mode"); d.dirty = t.getBoolean("worldDirty"); d.still = t.getBoolean("still"); d.offered = t.getBoolean("offered"); return d; }
        @Override public CompoundTag save(CompoundTag t) { t.putInt("step", step); if (who != null) t.putUUID("who", who); t.putString("dim", backDim); t.putDouble("x", bx); t.putDouble("y", by); t.putDouble("z", bz); t.putInt("mode", mode); t.putBoolean("worldDirty", dirty); t.putBoolean("still", still); t.putBoolean("offered", offered); return t; }
    }
    private static Data data(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, "tidebell_story"); }

    // ---------------------------------------------------------------- the running state
    private static boolean waiting; private static Cut cut; private static int cutT, wave, pause, fallT = -1, floodY = -1, floodT, stepT;
    private static final Map<String, Puppet> cast = new HashMap<>(); private static final List<Clockwork> foes = new ArrayList<>();
    private static Clockwork boss; private static int bossPhase = 1;                       // a fall keeps the phase already reached

    public static boolean running(ServerPlayer p) { Data d = data(p.server); return d.step >= 0 && p.getUUID().equals(d.who); }
    private static Step step(ServerPlayer p) { return STEPS[Math.min(data(p.server).step, STEPS.length - 1)]; }
    public static boolean canAct(ServerPlayer p) { return running(p) && cut == null && !waiting && fallT < 0; }
    public static boolean fighting(ServerPlayer p) { return canAct(p) && step(p).type.equals("fight"); }
    public static String debug(ServerPlayer p) { Data d = data(p.server); return "step " + d.step + " " + (d.step >= 0 ? step(p).type + ":" + (step(p).cut != null ? step(p).cut : step(p).goal) : "-") + " wave " + wave + " foes " + foes.size() + (cut != null ? " cut " + cut.id + "@" + cutT : ""); }

    public static void start(ServerPlayer p, int step) { bossPhase = 1; Combat.FALLS.clear();
        Data d = data(p.server);
        if (!Tidebell.inSea(p.level())) { d.backDim = p.level().dimension().location().toString(); d.bx = p.getX(); d.by = p.getY(); d.bz = p.getZ(); d.mode = p.gameMode.getGameModeForPlayer().getId(); }
        clear(); cut = null; d.who = p.getUUID(); d.step = step; d.offered = true; ServerLevel l = p.server.getLevel(Tidebell.SEA);
        if (l == null) { p.sendSystemMessage(Component.translatable("tidebell.no_dimension")); return; }
        if (d.dirty) { restore(l); d.dirty = false; }
        d.setDirty(); p.setGameMode(GameType.ADVENTURE); waiting = true; fallT = -1; floodY = -1;
        Net.to(p, "load", t -> {}); Vec3 v = spot(step); p.teleportTo(l, v.x, ground(l, v.x, v.y, v.z), v.z, 0, 0);
    }
    /** where the captain stands when a step begins */
    private static Vec3 spot(int i) { Step s = STEPS[Math.min(i, STEPS.length - 1)]; if (s.type.equals("cut")) return Cuts.get(s.cut).heroAt(0); if (s.type.equals("go") && i > 0) { Step b = STEPS[i - 1]; return b.type.equals("cut") ? Cuts.get(b.cut).heroAt(9999) : b.at; } return s.at; }

    public static void stop(ServerPlayer p) {
        Data d = data(p.server); clear(); cut = null; waiting = false; d.step = -1; d.setDirty(); Net.to(p, "quit", t -> {});
        p.setGameMode(GameType.byId(d.mode)); p.setHealth(p.getMaxHealth()); p.getFoodData().setFoodLevel(20);
        ServerLevel l = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(d.backDim))); if (l == null) l = p.server.overworld(); p.teleportTo(l, d.bx, d.by, d.bz, p.getYRot(), 0);
    }
    private static void clear() { cast.values().forEach(Puppet::discard); cast.clear(); foes.forEach(Clockwork::discard); foes.clear(); boss = null; }

    private static void begin(ServerPlayer p) {
        Data d = data(p.server); Step s = step(p); clear(); wave = 0; pause = 0; stepT = 0; Vec3 v = spot(d.step);
        p.getFoodData().setFoodLevel(17); p.getFoodData().setSaturation(0);
        Tidebell.LOG.info("[STORY] {}", debug(p));
        if (s.type.equals("cut")) { play(p, s.cut.equals("tide") && data(p.server).still ? "still" : s.cut); return; }
        if (s.type.equals("choice")) { Net.to(p, "choice", t -> {}); return; }
        if (p.position().distanceTo(v) > 60) p.teleportTo(p.serverLevel(), v.x, v.y, v.z, 0, 0);
        Net.to(p, "hud", t -> { t.putString("goal", s.goal); t.putBoolean("go", s.type.equals("go")); t.putBoolean("fight", s.type.equals("fight")); t.putDouble("x", s.at.x); t.putDouble("y", s.at.y); t.putDouble("z", s.at.z); });
        Net.to(p, "music", t -> t.putString("m", s.music));
        if (s.goal.equals("nil")) actor(p.serverLevel(), "nil", .5, Q, -21, 0).anim("plead");
        if (s.goal.equals("first")) actor(p.serverLevel(), "nil", -7.5, Q, -19, -30).anim("plead");
        if (s.goal.equals("defend")) actor(p.serverLevel(), "lodos", -4.8, B + 1, 207.4, 0).anim("idle");
        if (s.type.equals("fight")) spawnWave(p, s);
        if (s.goal.equals("ambush")) say(p, "am1");
    }
    private static void next(ServerPlayer p) { Combat.FALLS.remove(p.getUUID()); bossPhase = 1; Data d = data(p.server); d.step++; d.setDirty(); if (d.step >= STEPS.length) { finish(p); return; } begin(p); }
    private static void finish(ServerPlayer p) { Data d = data(p.server); d.step = STEPS.length - 1; Net.to(p, "credits", t -> t.putBoolean("still", d.still)); waiting = true; }
    private static void say(ServerPlayer p, String id) { Net.to(p, "say", t -> t.putString("id", id)); }

    private static int ground(ServerLevel l, double x, double y, double z) { BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos((int) Math.floor(x), (int) y + 3, (int) Math.floor(z)); while (m.getY() > 30 && l.getBlockState(m).getCollisionShape(l, m).isEmpty()) m.move(0, -1, 0); return m.getY() + 1; }
    private static void spawnWave(ServerPlayer p, Step s) {
        ServerLevel l = p.serverLevel(); int i = 0;
        for (Spawn q : s.waves[wave]) { Clockwork c = add(l, q.k, q.x, s.at.y, q.z); if (q.k == Kind.ADMIRAL) { boss = c; if (bossPhase > 1) c.setHealth(c.getMaxHealth() * (bossPhase == 2 ? .65f : .32f)); } i++; }
        if (s.goal.equals("defend") && wave > 0) say(p, wave == 1 ? "sh6" : "sh7");
    }
    private static Clockwork add(ServerLevel l, Kind k, double x, double y, double z) {
        Clockwork c = new Clockwork(Tidebell.CLOCKWORK.get(), l); c.kind(k); c.setPos(x, ground(l, x, y, z), z); c.face(180); l.addFreshEntity(c); foes.add(c);
        l.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, x, c.getY() + .6, z, 14, .4, .6, .4, .03); l.playSound(null, x, c.getY(), z, Tidebell.sound("sfx.rewind"), SoundSource.HOSTILE, .8f, 1.2f); return c;
    }
    private static Puppet actor(ServerLevel l, String who, double x, double y, double z, float yaw) {
        Puppet a = cast.remove(who); if (a != null) a.discard();
        a = new Puppet(Tidebell.PUPPET.get(), l); a.rig(who); a.noPhysics = true; a.setPos(x, y, z); a.face(yaw); a.anim(who.equals("sarkac") ? "guard" : "idle"); l.addFreshEntity(a); cast.put(who, a); return a;
    }

    // ---------------------------------------------------------------- cutscenes
    private static void play(ServerPlayer p, String id) { hold = 0; cut = Cuts.get(id); cutT = 0; Vec3 v = cut.heroAt(0); Combat.of(p).block = -1; p.teleportTo(p.serverLevel(), v.x, v.y, v.z, cut.mark(0).yaw(), 0); Net.to(p, "cut", t -> t.putString("id", id)); }
    private static int hold;                                                       // the client is still drawing the place: the scene stands still
    private static void cutTick(ServerPlayer p) {
        if (hold > 0) { hold--; return; }
        ServerLevel l = p.serverLevel();
        for (Cut.Cue c : cut.cues) if (c.at() == cutT) run(p, l, c);
        if (cutT % 100 == 0 && data(p.server).step >= STEPS.length - 3) l.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL, new net.minecraft.world.level.ChunkPos(0, 2), 8, new BlockPos(0, 60, 32));   // the harbour, ready before the ending cuts to it
        for (Cut.Mark m : cut.hero) if (m.at() == cutT && m.len() == 0 && p.position().distanceToSqr(m.b()) > 400) p.teleportTo(l, m.b().x, m.b().y, m.b().z, m.yaw(), 0);   // a cut to another place: the chunks there have to follow
        if (++cutT > cut.length) endCut(p);
    }
    private static void run(ServerPlayer p, ServerLevel l, Cut.Cue c) {
        Puppet a = cast.get(c.who());
        switch (c.op()) {
            case "spawn" -> actor(l, c.who(), c.to().x, c.to().y, c.to().z, c.yaw());
            case "anim" -> { if (a != null) a.anim(c.arg()); }
            case "walk" -> { if (a != null) { a.anim("none"); a.walk(c.to(), c.len()); } }
            case "face" -> { if (a != null) a.face(c.yaw()); }
            case "leave" -> { if (a != null) { a.discard(); cast.remove(c.who()); } }
            case "fx" -> fx(p, l, c.arg());
        }
    }
    private static void fx(ServerPlayer p, ServerLevel l, String s) {
        Data d = data(p.server);
        switch (s) {
            case "arm" -> Combat.reset(p, true);
            case "clapper" -> { l.setBlock(new BlockPos(0, SeaMap.BED + 2, 126), Blocks.AIR.defaultBlockState(), 3); d.dirty = true; }
            case "cannon" -> { l.sendParticles(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE, -2.5, B + 3.6, 217, 40, .5, .4, .8, .05); l.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION, -2.5, B + 3.4, 217, 3, .2, .2, .2, 0); Net.to(p, "shake", t -> t.putFloat("k", 1.6f)); }
            case "breach" -> { d.dirty = true; for (int x = -5; x <= 5; x++) for (int y = SeaMap.KEEP + 1; y <= SeaMap.KEEP + 10; y++) for (int z = 0; z < 3; z++) { BlockPos q = new BlockPos(x, y, SeaMap.GATE + z); BlockState st = l.getBlockState(q); if (st.is(Blocks.DARK_OAK_PLANKS) || st.is(Blocks.WAXED_CUT_COPPER)) { l.setBlock(q, Blocks.AIR.defaultBlockState(), 2); l.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, st), x + .5, y + .5, SeaMap.GATE, 8, .4, .4, .4, .3); } } l.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER, .5, K + 4, SeaMap.GATE, 3, 2, 2, 1, 0); l.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, .5, K + 4, SeaMap.GATE, 80, 2, 2, 1, .06); Net.to(p, "shake", t -> t.putFloat("k", 2f)); }
            case "bell" -> { Net.to(p, "shake", t -> t.putFloat("k", 1.2f)); l.sendParticles(net.minecraft.core.particles.ParticleTypes.SONIC_BOOM, .5, D + 8, SeaMap.BELLZ - 6, 1, 0, 0, 0, 0); }
            case "flood" -> { d.dirty = true; floodY = 36; floodT = 0; }
        }
    }
    private static void endCut(ServerPlayer p) { Cut c = cut; cut = null; Vec3 v = c.heroAt(c.length); p.teleportTo(p.serverLevel(), v.x, v.y, v.z, c.mark(c.length).yaw(), 5); Net.to(p, "cutend", t -> {}); if (Combat.of(p).armed) Combat.reset(p, true); next(p); }
    private static void skip(ServerPlayer p) { if (cut == null || cutT < 5) return; for (Cut.Cue c : cut.cues) if (c.at() >= cutT && c.op().equals("fx")) fx(p, p.serverLevel(), c.arg()); endCut(p); }

    /** the tide: one layer at a time, wherever there is air */
    private static final int FLOOD_TOP = 48;
    private static void flood(ServerLevel l) {
        if (floodY < 0 || hold > 0 || ++floodT % 6 != 0) return; BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(); BlockState w = Blocks.WATER.defaultBlockState();
        for (int x = -66; x <= 66; x++) for (int z = 1; z <= 96; z++) { m.set(x, floodY, z); if (l.getBlockState(m).isAir()) l.setBlock(m, w, 2 | 16); }
        if (++floodY > FLOOD_TOP) floodY = -1;
    }
    private static void restore(ServerLevel l) {
        SeaMap s = SeaMap.get(); BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -76; x <= 76; x++) for (int z = 1; z <= 106; z++) for (int y = 34; y <= FLOOD_TOP; y++) { m.set(x, y, z); if (!l.getFluidState(m).isEmpty()) l.setBlock(m, s.at(x, y, z), 2 | 16); }
        for (int x = -5; x <= 5; x++) for (int y = SeaMap.KEEP + 1; y <= SeaMap.KEEP + 10; y++) for (int z = SeaMap.GATE; z < SeaMap.GATE + 3; z++) { m.set(x, y, z); l.setBlock(m, s.at(x, y, z), 2 | 16); }
        m.set(0, SeaMap.BED + 2, 126); l.setBlock(m, s.at(0, SeaMap.BED + 2, 126), 3);
    }

    public static void fell(ServerPlayer p) { fallT = 0; }

    // ---------------------------------------------------------------- every tick
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || !running(p)) return;
        if (!Tidebell.inSea(p.level())) return;
        ServerLevel l = p.serverLevel(); flood(l); if (waiting) return;
        p.getFoodData().setFoodLevel(17); p.getFoodData().setSaturation(0); p.fallDistance = 0; stepT++;
        if (cut != null) { cutTick(p); return; }
        Combat.tick(p);
        if (fallT >= 0) { fallT++; if (fallT == 24) Net.to(p, "fade", t -> { t.putBoolean("out", true); t.putInt("len", 20); }); if (fallT == 52) { fallT = -1; Combat.reset(p, true); Vec3 v = spot(data(p.server).step); p.teleportTo(l, v.x, ground(l, v.x, v.y, v.z), v.z, 0, 0); Combat.anim(p, "none"); begin(p); Net.to(p, "fade", t -> t.putInt("len", 20)); } return; }
        Step s = step(p);
        // the edges of the stage
        double x = p.getX(), z = p.getZ(), mx = Math.max(-64, Math.min(64, x)), mz = Math.max(-68, Math.min(382, z)); if (s.goal.equals("boss")) { double dx = x - .5, dz = z - 330.5, r = Math.hypot(dx, dz); if (r > 22) { mx = .5 + dx / r * 21.5; mz = 330.5 + dz / r * 21.5; } } if (mx != x || mz != z || p.getY() < 20) p.teleportTo(l, mx, p.getY() < 20 ? s.at.y + 1 : p.getY(), mz, p.getYRot(), p.getXRot());
        if (s.type.equals("go")) { if (Math.hypot(p.getX() - s.at.x, p.getZ() - s.at.z) < s.r && Math.abs(p.getY() - s.at.y) < 6) next(p); return; }
        if (!s.type.equals("fight")) return;
        foes.removeIf(c -> c.isRemoved() || (c.isDeadOrDying() && c.deathTime > 20));
        for (Clockwork c : foes) if (c.getY() < 20) c.setPos(s.at.x, s.at.y + 1, s.at.z);
        if (boss != null) {
            float hp = boss.defeated ? 0 : boss.getHealth() / boss.getMaxHealth(); if (stepT % 4 == 0) Net.to(p, "boss", t -> t.putFloat("hp", hp));
            int ph = boss.newPhase(); bossPhase = Math.max(bossPhase, boss.phase()); if (ph >= 2 && !boss.defeated) { say(p, ph == 2 ? "bo1" : "bo2"); add(l, DE, -10, D, 340); add(l, ph == 2 ? DE : GU, 11, D, 340); }
            if (boss.defeated && ++pause > 50) { Net.to(p, "boss", t -> t.putFloat("hp", -1)); next(p); }
            return;
        }
        if (foes.isEmpty() && ++pause > 30) { pause = 0; if (++wave < s.waves.length) spawnWave(p, s); else next(p); }
        if (stepT % 10 == 0) Net.to(p, "foes", t -> { t.putInt("n", foes.size()); t.putInt("w", wave + 1); t.putInt("of", s.waves.length); });
    }

    public static void fromClient(ServerPlayer p, String what, CompoundTag d) {
        if (!running(p)) return;
        switch (what) {
            case "ready" -> { if (waiting && data(p.server).step >= 0) { waiting = false; Combat.reset(p, data(p.server).step > 2); begin(p); } }
            case "hold" -> hold = 3;
            case "skip" -> skip(p);
            case "choice" -> { if (step(p).type.equals("choice") && cut == null) { Data q = data(p.server); q.still = d.getBoolean("still"); q.step++; q.setDirty(); clear(); play(p, q.still ? "still" : "tide"); } }
            case "leave" -> stop(p);
            default -> Combat.ask(p, what, d.getFloat("yaw"));
        }
    }

    // ---------------------------------------------------------------- hooks
    @SubscribeEvent public static void hurt(LivingAttackEvent e) { if (e.getEntity() instanceof ServerPlayer p && Tidebell.inSea(p.level()) && running(p)) e.setCanceled(true); }
    @SubscribeEvent public static void heal(net.minecraftforge.event.entity.living.LivingHealEvent e) { if (e.getEntity() instanceof ServerPlayer p && Tidebell.inSea(p.level()) && running(p)) e.setCanceled(true); }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return; Data d = data(p.server);
        if (running(p) && Tidebell.inSea(p.level())) { clear(); cut = null; fallT = -1; waiting = true; p.setGameMode(GameType.ADVENTURE); Net.to(p, "load", t -> {}); Vec3 v = spot(d.step); p.teleportTo(p.serverLevel(), v.x, v.y, v.z, 0, 0); }
        else if (!d.offered) p.sendSystemMessage(Component.translatable("tidebell.welcome").withStyle(s -> s.withColor(0xE0A02C).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tidebell start")).withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("/gelgit basla")))));
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent e) { cast.clear(); foes.clear(); boss = null; cut = null; waiting = false; fallT = -1; floodY = -1; }
    @SubscribeEvent public static void commands(RegisterCommandsEvent e) {
        for (String[] n : new String[][]{{"tidebell", "start", "stop", "chapter"}, {"gelgit", "basla", "bitir", "bolum"}})
            e.getDispatcher().register(Commands.literal(n[0])
                    .then(Commands.literal(n[1]).executes(c -> { start(c.getSource().getPlayerOrException(), 0); return Command.SINGLE_SUCCESS; }))
                    .then(Commands.literal(n[2]).executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); if (running(p)) stop(p); return Command.SINGLE_SUCCESS; }))
                    .then(Commands.literal(n[3]).then(Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 5)).executes(c -> { start(c.getSource().getPlayerOrException(), new int[]{0, 5, 10, 14, 17}[com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "n") - 1]); return Command.SINGLE_SUCCESS; }))));
    }
}
