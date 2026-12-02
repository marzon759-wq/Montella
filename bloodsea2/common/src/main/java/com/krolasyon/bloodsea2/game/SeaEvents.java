package com.krolasyon.bloodsea2.game;

import com.krolasyon.bloodsea2.BloodSea2;
import com.krolasyon.bloodsea2.compat.Compat;
import com.krolasyon.bloodsea2.entity.ActorEntity;
import com.krolasyon.bloodsea2.net.Msg;
import com.krolasyon.bloodsea2.net.Net;
import com.krolasyon.bloodsea2.story.Endings;
import com.krolasyon.bloodsea2.story.Stomach;
import com.krolasyon.bloodsea2.story.Story;
import com.krolasyon.bloodsea2.world.Regions;
import com.krolasyon.bloodsea2.world.SeaShape;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Getting there, the commands, what the players do with their hands, and every-second upkeep for each player. */
public final class SeaEvents {
    public static final ResourceKey<Level> SEA = ResourceKey.create(Registries.DIMENSION, Compat.rl("blood_sea"));

    private static final Map<UUID, Regions.Region> REGION = new HashMap<>();

    private SeaEvents() {}

    public static boolean inSea(ServerPlayer p) { return p.level().dimension() == SEA; }

    // ================================================================== commands
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        LiteralArgumentBuilder<CommandSourceStack> c = Commands.literal("bloodsea2");
        c.then(Commands.literal("start").executes(ctx -> { Story.start(ctx.getSource().getServer()); return 1; }));
        c.then(Commands.literal("stage").requires(s -> s.hasPermission(2)).then(Commands.argument("name", StringArgumentType.word())
                .executes(ctx -> { Story.jump(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "name")); return 1; })));
        c.then(Commands.literal("goto").requires(s -> s.hasPermission(2)).then(Commands.argument("isle", StringArgumentType.word())
                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(new String[]{"wreck", "bone", "reef", "eye", "deep", "lamp_wreck", "lamp_bone", "lamp_reef", "lamp_eye", "radio", "stomach", "room", "heart", "heartfront"}, b))
                .executes(ctx -> { go(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "isle")); return 1; })));
        c.then(Commands.literal("blood").requires(s -> s.hasPermission(2)).then(Commands.argument("v", IntegerArgumentType.integer(-100, 100))
                .executes(ctx -> { var p = ctx.getSource().getPlayerOrException(); Blood.set(p, IntegerArgumentType.getInteger(ctx, "v")); return 1; })));
        c.then(Commands.literal("summon").requires(s -> s.hasPermission(2))
                .then(Commands.argument("kind", StringArgumentType.word())
                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(new String[]{"wake", "gatherer", "caller", "changer", "leviathan", "drowned", "tide_mother"}, b))
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            return Creatures.spawn(p.serverLevel(), p, StringArgumentType.getString(ctx, "kind")) ? 1 : 0;
                        })));
        c.then(Commands.literal("debug").requires(s -> s.hasPermission(2))
                .then(Commands.literal("freeze").then(Commands.argument("on", BoolArgumentType.bool()).executes(ctx -> {
                    com.krolasyon.bloodsea2.entity.SeaCreature.FROZEN = BoolArgumentType.getBool(ctx, "on");
                    return 1;
                })))
                .then(Commands.literal("state").then(Commands.argument("s", IntegerArgumentType.integer(0))
                        .executes(ctx -> debugState(ctx.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(ctx, "s"), null))
                        .then(Commands.argument("action", StringArgumentType.word()).executes(ctx ->
                                debugState(ctx.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(ctx, "s"), StringArgumentType.getString(ctx, "action")))))));
        c.then(Commands.literal("omen").requires(s -> s.hasPermission(2)).then(Commands.argument("kind", StringArgumentType.word())
                .executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    Omens.force(StringArgumentType.getString(ctx, "kind"), p, p.serverLevel(), nearRaft(p));
                    return 1;
                })));
        c.then(Commands.literal("where").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            p.sendSystemMessage(Component.literal(Regions.at(p.getX(), p.getZ()) + " (" + (int) p.getX() + ", " + (int) p.getZ() + ") stage=" + Story.stage(p.server)));
            return 1;
        }));
        e.getDispatcher().register(c);
    }

    private static int debugState(ServerPlayer p, int state, String action) {
        for (var c : p.serverLevel().getEntitiesOfClass(com.krolasyon.bloodsea2.entity.SeaCreature.class, p.getBoundingBox().inflate(120))) {
            c.go(state);
            if (action != null) c.playAction(action);
        }
        return 1;
    }

    /** development: go straight somewhere */
    static void go(ServerPlayer p, String where) {
        ServerLevel sea = p.server.getLevel(SEA);
        BlockPos to = switch (where) {
            case "deep" -> new BlockPos(Regions.DEEP_X, Regions.SEA + 2, Regions.DEEP_Z - 80);
            case "radio" -> SeaShape.radioPos().west();
            case "stomach" -> Stomach.landing();
            case "room" -> Stomach.roomPos().above().south(3);
            case "heart" -> Stomach.heartPos().west(14);
            case "heartfront" -> Stomach.heartFront(sea);
            default -> {
                if (where.startsWith("lamp_")) {
                    Regions.Isle i = Regions.isle(where.substring(5));
                    yield i == null ? null : SeaShape.lampPos(i).east(2);
                }
                Regions.Isle i = Regions.isle(where);
                yield i == null ? null : new BlockPos(i.x(), 0, i.z());
            }
        };
        if (to == null) return;
        sea.getChunkAt(to);
        int y = to.getY() == 0 ? SeaShape.top(to.getX(), to.getZ()) + 1 : to.getY();
        p.teleportTo(sea, to.getX() + 0.5, y, to.getZ() + 0.5, p.getYRot(), p.getXRot());
    }

    static com.krolasyon.bloodsea2.entity.RaftEntity nearRaft(ServerPlayer p) {
        var l = p.serverLevel().getEntitiesOfClass(com.krolasyon.bloodsea2.entity.RaftEntity.class, p.getBoundingBox().inflate(16), r -> !r.isGhost());
        return l.isEmpty() ? null : l.get(0);
    }

    // ================================================================== hands
    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) {
            var b = e.getLevel().getBlockState(e.getPos()).getBlock();
            if (b == com.krolasyon.bloodsea2.registry.ModBlocks.RADIO.get() || b == com.krolasyon.bloodsea2.registry.ModBlocks.OIL_CAN.get()
                    || b == com.krolasyon.bloodsea2.registry.ModBlocks.LAMP.get() || b == com.krolasyon.bloodsea2.registry.ModBlocks.HEART.get()
                    || b == com.krolasyon.bloodsea2.registry.ModBlocks.WATER_TANK.get()) e.setCanceled(true);
            return;
        }
        if (e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        if (Story.use(p, e.getPos())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onEntity(PlayerInteractEvent.EntityInteract e) {
        if (e.getTarget() instanceof ActorEntity a && a.getTags().contains("bloodsea2_elias")) {
            if (e.getEntity() instanceof ServerPlayer p && e.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND) Stomach.talk(p, a);
            e.setCanceled(true);
        }
    }

    public static void onClientMsg(ServerPlayer p, Msg m) {
        if (m.type.equals("ending_done")) Endings.finish(p);
    }

    // ================================================================== every tick
    /** kept for the version glue: nothing kills you outright in the blood any more, it gets into you instead */
    public static void bloodTick(ServerPlayer p) {}

    public static void playerTick(ServerPlayer p) {
        int now = p.server.getTickCount();
        if (p == p.server.getPlayerList().getPlayers().get(0)) {
            ServerLevel sea = p.server.getLevel(SEA);
            if (sea != null) com.krolasyon.bloodsea2.item.FlareItem.tick(sea);
            if (now % 20 == 0) Creatures.worldTick(p.server);
        }
        if (!inSea(p) || now % 20 != 0) return;
        ServerLevel lvl = p.serverLevel();
        // where you are: the name of the island comes up as you reach it
        Regions.Region r = Regions.at(p.getX(), p.getZ());
        if (REGION.get(p.getUUID()) != r && !Stomach.inside(p)) {
            Regions.Region was = REGION.put(p.getUUID(), r);
            if (was != null && r != Regions.Region.OPEN) Net.toPlayer(p, Msg.of("title").s("t", "bs2.region." + Regions.key(r)).s("s", "bs2.region." + Regions.key(r) + ".sub").s("a", ""));
        }
        if (!Story.running(p.server)) return;
        Blood.tick(p);
        Creatures.tick(p, lvl);
        Omens.tick(p, lvl, nearRaft(p));
        if (now % 100 == 0) Blood.sync(p);
    }

    // ================================================================== coming and going
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        String test = System.getProperty("bloodsea2.autotest", "");
        if (test.equals("tour") || test.equals("models") || test.equals("export") || test.equals("reach")) return;
        Story.onLogin(p);
    }

    /** the story lives partly on the player: carried over to the one who respawns */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        var from = e.getOriginal().getPersistentData();
        var to = e.getEntity().getPersistentData();
        for (String k : from.getAllKeys()) if (k.startsWith("bloodsea2")) to.put(k, from.get(k).copy());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !Story.running(p.server)) return;
        p.server.execute(() -> {
            Blood.sync(p);
            Story.sendObj(p);
            Story.beams(p.server);
            // dying out here puts you back where you last slept, or on the beach by the wreck
            if (!inSea(p)) {
                if (Story.stage(p.server).equals("stomach")) Stomach.arrive(p);
                else Story.arrive(p);
            }
            Story.later(30, () -> Story.say(p, "t.died"));
        });
    }

    @SubscribeEvent
    public static void onSleepDone(net.minecraftforge.event.level.SleepFinishedTimeEvent e) {
        if (!(e.getLevel() instanceof ServerLevel l) || l.dimension() != SEA) return;
        l.getServer().overworld().setDayTime(e.getNewTime());
        for (ServerPlayer p : l.players()) if (p.isSleeping()) Blood.slept(p);
    }

    public static void log(String s, Object... a) { BloodSea2.LOG.info(s, a); }
}
