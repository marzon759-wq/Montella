package com.krolasyon.nightdebt.game;

import com.krolasyon.nightdebt.NightDebt;
import com.krolasyon.nightdebt.entity.EchoEntity;
import com.krolasyon.nightdebt.net.Msg;
import com.krolasyon.nightdebt.registry.ModBlocks;
import com.krolasyon.nightdebt.registry.ModItems;
import com.krolasyon.nightdebt.story.Story;
import com.krolasyon.nightdebt.world.Sets;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.SleepFinishedTimeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Where the game hears what the player does: sleeping, building, dying, opening doors. */
public final class Events {
    private Events() {}

    public static void onClientMsg(ServerPlayer p, Msg m) {
        switch (m.type) {
            case "ending_done" -> Endings.finish(p);
            case "cut_done" -> Story.onCutDone(p);
            case "pick" -> Story.onPick(p, m.s("id"), m.s("pick"));
            default -> {}
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("nightdebt").requires(s -> s.hasPermission(2))
                .then(Commands.literal("start").executes(c -> { Story.start(c.getSource().getPlayerOrException()); return 1; }))
                .then(Commands.literal("stage").then(Commands.argument("s", StringArgumentType.word())
                        .executes(c -> { Story.jump(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "s")); return 1; })))
                .then(Commands.literal("debt").then(Commands.argument("n", IntegerArgumentType.integer(0, 99))
                        .executes(c -> { Debt.setDebt(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "n")); return 1; })))
                .then(Commands.literal("wake").then(Commands.argument("n", IntegerArgumentType.integer(0, 100))
                        .executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); Debt.d(p).putFloat("wake", IntegerArgumentType.getInteger(c, "n")); Debt.sync(p); return 1; })))
                .then(Commands.literal("crack").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    var look = p.getViewVector(1f);
                    Cracks.open(p.serverLevel(), p.getX() + look.x * 20, p.getZ() + look.z * 20, false, p);
                    return 1;
                }))
                .then(Commands.literal("house").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    var look = p.getViewVector(1f);
                    Cracks.open(p.serverLevel(), p.getX() + look.x * 24, p.getZ() + look.z * 24, true, p);
                    return 1;
                }))
                .then(Commands.literal("cut").then(Commands.argument("id", StringArgumentType.word())
                        .executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            Story.playAt(p, StringArgumentType.getString(c, "id"), p.serverLevel(), p.position(), p.getYRot(), () -> {});
                            return 1;
                        }))));
    }

    /** a new player in a new world wakes in the village at once: the story is the game */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Debt.sync(p);
        String test = System.getProperty("nightdebt.autotest", "");
        if (!test.isEmpty() && !test.contains("story")) return;
        var d = p.getPersistentData();
        if (d.getBoolean("nightdebt_began") || d.contains("nightdebt_story")) {
            // where the story left off
            String obj = Story.st(p).getString("obj");
            if (!obj.isEmpty()) Story.later(40, () -> Story.obj(p, obj, Story.st(p).getString("obj_a")));
            Story.later(40, () -> Net0.act(p));
            return;
        }
        d.putBoolean("nightdebt_began", true);
        Story.later(40, () -> { if (!p.hasDisconnected()) Story.start(p); });
    }

    /** the story lives on the player: carry it over to the one who respawns */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        var from = e.getOriginal().getPersistentData();
        var to = e.getEntity().getPersistentData();
        for (String k : from.getAllKeys()) if (k.startsWith("nightdebt")) to.put(k, from.get(k).copy());
        if (e.isWasDeath()) to.putBoolean("nightdebt_died_in_vault", e.getOriginal().level().dimension() == Sets.VAULT);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        var d = p.getPersistentData();
        if (d.getBoolean("nightdebt_died_in_vault")) {
            d.putBoolean("nightdebt_died_in_vault", false);
            p.server.execute(() -> Story.onVaultDeath(p));
        }
        Story.later(20, () -> Debt.sync(p));
    }

    // ------------------------------------------------------------------ sleep
    @SubscribeEvent
    public static void onSleep(PlayerSleepInBedEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        String why = Story.sleepBlocked(p, e.getPos());
        if (why != null) {
            com.krolasyon.nightdebt.compat.ServerCompat.refuseSleep(e);
            p.displayClientMessage(Component.translatable(why), true);
        }
    }

    /** the night was slept through: everyone who slept owes it */
    @SubscribeEvent
    public static void onSleepDone(SleepFinishedTimeEvent e) {
        if (!(e.getLevel() instanceof net.minecraft.server.level.ServerLevel l)) return;
        for (ServerPlayer p : l.players()) if (p.isSleeping() && Story.running(p)) {
            Debt.slept(p);
            Story.later(5, () -> Story.onSlept(p));
        }
    }

    // ------------------------------------------------------------------ hands on things
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock e) {
        var s = e.getLevel().getBlockState(e.getPos());
        if (s.is(ModBlocks.VAULT_DOOR.get())) {
            if (e.getEntity() instanceof ServerPlayer p) Story.onDoor(p);
            e.setCanceled(true);
        } else if (s.is(ModBlocks.EXTINGUISHED_BED.get()) && e.getItemStack().isEmpty()) {
            if (e.getEntity() instanceof ServerPlayer p) p.displayClientMessage(Component.translatable("hud.nightdebt.cold_bed"), true);
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && !e.getLevel().isClientSide()) {
            Sets.recordPlace(p, e.getPos());
            // a Seal Lantern set down anywhere inside a crack closes it
            if (e.getPlacedBlock().is(ModBlocks.SEAL_LANTERN.get())) {
                var c = Cracks.at(p.serverLevel(), net.minecraft.world.phys.Vec3.atCenterOf(e.getPos()));
                if (c != null) Cracks.beginClose(c);
            }
        }
    }

    /** Echoes leave a shard of the night they were made of, sometimes */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) {
        if (e.getEntity() instanceof EchoEntity echo && echo.getRandom().nextInt(3) == 0)
            e.getDrops().add(new ItemEntity(echo.level(), echo.getX(), echo.getY() + 0.5, echo.getZ(), new ItemStack(ModItems.NIGHT_SHARD.get())));
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) NightDebt.LOG.info("[DEATH] {} in {}", p.getName().getString(), p.level().dimension().location());
    }

    /** small helper: tell the client which act it is (after a reload) */
    static final class Net0 {
        static void act(ServerPlayer p) { Debt.sync(p); }
    }
}
