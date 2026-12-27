package com.krolasyon.golazo.world;

import com.krolasyon.golazo.Golazo;
import com.krolasyon.golazo.net.Net;
import com.krolasyon.golazo.sim.Footballer;
import com.krolasyon.golazo.sim.Match;
import com.krolasyon.golazo.sim.Pitch;
import com.krolasyon.golazo.sim.Team;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.*;

/** Brings people to the stadium, starts matches, hands their keys to them and takes people home again. */
@Mod.EventBusSubscriber(modid = Golazo.ID)
public final class Arena {
    public static final ResourceKey<Level> DAY = ResourceKey.create(Registries.DIMENSION, Golazo.id("stadium_day")), NIGHT = ResourceKey.create(Registries.DIMENSION, Golazo.id("stadium_night"));
    /** the grass of the stadium dimensions is the block layer below this */
    public static final BlockPos CENTRE = new BlockPos(0, 4, 0);
    private static final String BACK = "golazo_back";

    private static final class Pending { ServerLevel level; BlockPos at; Net.Start cfg; UUID who; int t; }
    private static final List<Pending> pending = new ArrayList<>();
    private static final Map<UUID, PitchEntity> playing = new HashMap<>();

    private Arena() {}

    // ------------------------------------------------------------------ starting and stopping

    public static void start(ServerPlayer p, Net.Start c) {
        if (c.home() < 0 || c.away() < 0 || c.home() >= Team.ALL.length || c.away() >= Team.ALL.length) return;
        leaveMatch(p);
        // a stadium standing here is used, otherwise the one in its own dimension
        ServerLevel level = p.serverLevel(); BlockPos at = null;
        if (level.dimension() != DAY && level.dimension() != NIGHT) {
            for (PitchEntity e : level.getEntitiesOfClass(PitchEntity.class, p.getBoundingBox().inflate(110, 40, 110))) at = e.blockPosition();
        }
        if (at == null) {
            level = p.server.getLevel(c.night() ? NIGHT : DAY);
            if (level == null) { p.sendSystemMessage(Component.translatable("golazo.no_dimension")); return; }
            at = CENTRE;
            if (!level.getBlockState(at.below()).is(Golazo.B.get("pitch_light").get()) && !level.getBlockState(at.below()).is(Golazo.B.get("pitch_dark").get())) {
                p.displayClientMessage(Component.translatable("golazo.building"), true);
                Stadium.build(level, at);
            }
        }
        for (PitchEntity e : level.getEntitiesOfClass(PitchEntity.class, new AABB(at).inflate(4))) if (e.match != null && !e.match.humans.isEmpty()) {
            p.sendSystemMessage(Component.translatable("golazo.busy")); return;
        }
        rememberHome(p);
        seat(p, level, at);
        Pending q = new Pending(); q.level = level; q.at = at; q.cfg = c; q.who = p.getUUID();
        pending.add(q);
    }

    private static void rememberHome(ServerPlayer p) {
        if (p.level().dimension() == DAY || p.level().dimension() == NIGHT) return;
        CompoundTag t = new CompoundTag();
        t.putString("dim", p.level().dimension().location().toString()); t.putDouble("x", p.getX()); t.putDouble("y", p.getY()); t.putDouble("z", p.getZ()); t.putFloat("yaw", p.getYRot()); t.putFloat("pitch", p.getXRot());
        p.getPersistentData().put(BACK, t);
    }

    /** a place on the touchline, by the halfway line */
    private static void seat(ServerPlayer p, ServerLevel l, BlockPos at) {
        p.stopRiding();
        p.teleportTo(l, at.getX() + (p.getId() % 7) - 3, at.getY(), at.getZ() + Pitch.HW + 5.6, 180, 10);
        p.setDeltaMovement(0, 0, 0); p.fallDistance = 0;
    }

    public static void join(ServerPlayer p, int side) {
        PitchEntity best = null;
        for (ServerLevel l : p.server.getAllLevels()) for (var e : l.getEntities(Golazo.PITCH.get(), x -> x.match != null && x.match.phase != Match.Phase.FULLTIME)) if (best == null || l == p.level()) best = e;
        if (best == null) { p.sendSystemMessage(Component.translatable("golazo.no_match")); return; }
        leaveMatch(p);
        rememberHome(p);
        seat(p, (ServerLevel) best.level(), best.blockPosition());
        best.join(p, side == 1 ? 1 : 0);
        playing.put(p.getUUID(), best);
        p.server.getPlayerList().broadcastSystemMessage(Component.translatable("golazo.joined", p.getDisplayName(), Component.translatable("golazo.team." + best.match.teams[side == 1 ? 1 : 0].id())), false);
    }

    private static void leaveMatch(ServerPlayer p) {
        PitchEntity e = playing.remove(p.getUUID());
        pending.removeIf(q -> q.who.equals(p.getUUID()));
        if (e != null) { e.leave(p.getUUID()); if (e.match != null && e.match.humans.isEmpty()) e.stop(); }
    }

    public static void leave(ServerPlayer p) {
        leaveMatch(p);
        CompoundTag t = p.getPersistentData().getCompound(BACK);
        if (!t.contains("dim")) {
            if (p.level().dimension() == DAY || p.level().dimension() == NIGHT) { ServerLevel o = p.server.overworld(); BlockPos s = o.getSharedSpawnPos(); p.teleportTo(o, s.getX() + .5, s.getY(), s.getZ() + .5, 0, 0); }
            return;
        }
        ServerLevel l = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(t.getString("dim"))));
        p.getPersistentData().remove(BACK);
        if (l != null) p.teleportTo(l, t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), t.getFloat("yaw"), t.getFloat("pitch"));
    }

    private static Footballer.Human human(ServerPlayer p) {
        PitchEntity e = playing.get(p.getUUID());
        if (e == null || e.match == null) return null;
        for (Footballer.Human h : e.match.humans) if (h.key.equals(p.getUUID())) return h;
        return null;
    }

    public static void input(ServerPlayer p, Net.Input i) {
        Footballer.Human h = human(p);
        if (h == null || !Float.isFinite(i.mx()) || !Float.isFinite(i.mz())) return;
        double l = Math.max(1, Math.hypot(i.mx(), i.mz()));
        h.mx = i.mx() / l; h.mz = i.mz() / l; h.sprint = i.sprint(); h.finesse = i.finesse();
    }

    public static void button(ServerPlayer p, Net.Button b) {
        Footballer.Human h = human(p);
        if (h == null || !Float.isFinite(b.power())) return;
        playing.get(p.getUUID()).match.button(h, b.b(), b.down(), b.power(), b.style());
    }

    // ------------------------------------------------------------------ events

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || pending.isEmpty()) return;
        var server = ServerLifecycleHooks.getCurrentServer();
        for (Pending q : new ArrayList<>(pending)) {
            ServerPlayer p = server.getPlayerList().getPlayer(q.who);
            if (p == null) { pending.remove(q); continue; }
            q.t++;
            // the entity comes back with its chunk a little later than the player does
            PitchEntity f = null;
            for (PitchEntity x : q.level.getEntitiesOfClass(PitchEntity.class, new AABB(q.at).inflate(4))) if (f == null || x.getId() < f.getId()) f = x;
            if (f == null) {
                if (q.t < 30 || !q.level.isPositionEntityTicking(q.at)) { if (q.t < 400) continue; pending.remove(q); continue; }
                f = Golazo.PITCH.get().create(q.level);
                f.moveTo(q.at.getX(), q.at.getY(), q.at.getZ(), 0, 0);
                q.level.addFreshEntity(f);
            }
            if (q.t < 10) continue;
            pending.remove(q);
            f.start(Team.ALL[q.cfg.home()], Team.ALL[q.cfg.away()], Math.max(1, Math.min(20, q.cfg.minutes())) * 30, Math.max(0, Math.min(2, q.cfg.level())));
            f.join(p, q.cfg.side() == 1 ? 1 : 0);
            playing.put(p.getUUID(), f);
        }
    }

    @SubscribeEvent public static void out(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) leaveMatch(p); }
    @SubscribeEvent public static void in(PlayerEvent.PlayerLoggedInEvent e) {
        // someone who left the game in the middle of a match wakes up at home
        if (e.getEntity() instanceof ServerPlayer p && (p.level().dimension() == DAY || p.level().dimension() == NIGHT) && p.getPersistentData().contains(BACK)) leave(p);
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent e) { pending.clear(); playing.clear(); }
    @SubscribeEvent public static void hurt(LivingAttackEvent e) { if (e.getEntity() instanceof ServerPlayer p && playing.containsKey(p.getUUID())) e.setCanceled(true); }
    @SubscribeEvent public static void moved(PlayerEvent.PlayerChangedDimensionEvent e) { if (e.getEntity() instanceof ServerPlayer p) { PitchEntity x = playing.get(p.getUUID()); if (x != null && x.level() != p.level()) leaveMatch(p); } }
    @SubscribeEvent public static void clone(PlayerEvent.Clone e) { if (e.getOriginal().getPersistentData().contains(BACK)) e.getEntity().getPersistentData().put(BACK, e.getOriginal().getPersistentData().getCompound(BACK)); }

    // ------------------------------------------------------------------ commands

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent e) {
        var teams = (com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack>) (c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Team.ALL).map(Team::id), b);
        var root = Commands.literal("golazo");
        for (String s : new String[]{"start", "mac"}) root.then(Commands.literal(s).executes(c -> go(c.getSource().getPlayerOrException(), "turkiye", "brazil", 6))
                .then(Commands.argument("home", StringArgumentType.word()).suggests(teams).then(Commands.argument("away", StringArgumentType.word()).suggests(teams)
                        .executes(c -> go(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "home"), StringArgumentType.getString(c, "away"), 6))
                        .then(Commands.argument("minutes", IntegerArgumentType.integer(1, 20)).executes(c -> go(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "home"), StringArgumentType.getString(c, "away"), IntegerArgumentType.getInteger(c, "minutes")))))));
        for (String s : new String[]{"join", "katil"}) root.then(Commands.literal(s).then(Commands.literal("home").executes(c -> { join(c.getSource().getPlayerOrException(), 0); return 1; })).then(Commands.literal("away").executes(c -> { join(c.getSource().getPlayerOrException(), 1); return 1; })));
        for (String s : new String[]{"leave", "cik"}) root.then(Commands.literal(s).executes(c -> { leave(c.getSource().getPlayerOrException()); return 1; }));
        // builds over whatever is there, so it wants to be asked for by its full name
        root.then(Commands.literal("build_stadium_here").requires(s -> s.hasPermission(2)).executes(c -> { c.getSource().sendSuccess(() -> Component.translatable("golazo.build_warn"), false); return 1; })
                .then(Commands.literal("confirm").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    BlockPos at = p.blockPosition();
                    Stadium.build(p.serverLevel(), at);
                    PitchEntity f = Golazo.PITCH.get().create(p.serverLevel());
                    f.moveTo(at.getX(), at.getY(), at.getZ(), 0, 0); p.serverLevel().addFreshEntity(f);
                    c.getSource().sendSuccess(() -> Component.translatable("golazo.built"), true);
                    return 1;
                })));
        e.getDispatcher().register(root);
    }

    private static int go(ServerPlayer p, String a, String b, int min) {
        int h = -1, w = -1;
        for (Team t : Team.ALL) { if (t.id().equals(a)) h = t.ordinal(); if (t.id().equals(b)) w = t.ordinal(); }
        if (h < 0 || w < 0) { p.sendSystemMessage(Component.translatable("golazo.unknown_team")); return 0; }
        start(p, new Net.Start(h, w, min, 1, true, 0));
        return 1;
    }
}
