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
            case "pick" -> Story.onPick(p, m.s("id"), m.s("pick"));
            default -> {}
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("nightdebt").requires(s -> s.hasPermission(2))
                .then(Commands.literal("start").executes(c -> { Story.start(c.getSource().getServer()); return 1; }))
                .then(Commands.literal("stage").then(Commands.argument("s", StringArgumentType.word())
                        .executes(c -> { Story.jump(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "s")); return 1; })))
                .then(Commands.literal("debt").then(Commands.argument("n", IntegerArgumentType.integer(0, 99))
                        .executes(c -> { Debt.setDebt(c.getSource().getServer(), IntegerArgumentType.getInteger(c, "n")); return 1; })))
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
                .then(Commands.literal("down").executes(c -> { Story.goDown(c.getSource().getPlayerOrException()); return 1; })));
    }

    /** the first player in a new world starts the story; anyone who joins later is brought into it */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Debt.sync(p);
        String test = System.getProperty("nightdebt.autotest", "");
        if (!test.isEmpty() && !test.contains("story") && !test.contains("mut")) return;
        var s = p.server;
        String stage = Story.stage(s);
        // a world that was closed while the Hollow was still being made: make it again
        if (stage.equals("preparing") && !Story.preparing()) stage = "";
        if (stage.isEmpty()) {
            Story.later(40, () -> { if (!p.hasDisconnected() && !Story.preparing() && (Story.stage(s).isEmpty() || Story.stage(s).equals("preparing"))) Story.start(s); else if (!p.hasDisconnected() && !Story.inHollow(p)) Story.join(p); });
            return;
        }
        if (Story.running(s) && !Story.inHollow(p)) Story.later(40, () -> { if (!p.hasDisconnected()) Story.join(p); });
        else if (Story.running(s)) Story.later(40, () -> {
            String obj = Story.world(s).getString("obj");
            if (!obj.isEmpty()) Story.obj(p, obj, Story.world(s).getString("obj_a"));
            Debt.sync(p);
        });
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        var from = e.getOriginal().getPersistentData();
        var to = e.getEntity().getPersistentData();
        for (String k : from.getAllKeys()) if (k.startsWith("nightdebt")) to.put(k, from.get(k).copy());
        if (e.isWasDeath()) to.putBoolean("nightdebt_died_in_vault", e.getOriginal() instanceof ServerPlayer op && Story.inVault(op));
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        var d = p.getPersistentData();
        if (d.getBoolean("nightdebt_died_in_vault")) {
            d.putBoolean("nightdebt_died_in_vault", false);
            p.server.execute(() -> Story.onVaultDeath(p));
        } else if (Story.running(p.server) && !Story.inHollow(p)) {
            // the Hollow does not let go of you that easily
            p.server.execute(() -> Story.join(p));
        }
        Story.later(20, () -> Debt.sync(p));
    }

    /** only the Hollow's own things walk there: nothing of ours */
    @SubscribeEvent
    public static void onJoinLevel(net.minecraftforge.event.entity.EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide() || e.getLevel().dimension() != Sets.HOLLOW) return;
        var en = e.getEntity();
        if (en instanceof net.minecraft.world.entity.monster.Enemy) {
            var id = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(en.getType());
            if (id != null && !id.getNamespace().equals(NightDebt.MODID)) e.setCanceled(true);
        }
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

    /** the night was slept through in the Hollow: its time is the world's time, so the morning is made there; the world owes it */
    @SubscribeEvent
    public static void onSleepDone(SleepFinishedTimeEvent e) {
        if (!(e.getLevel() instanceof net.minecraft.server.level.ServerLevel l) || l.dimension() != Sets.HOLLOW) return;
        var s = l.getServer();
        s.overworld().setDayTime(e.getNewTime());
        if (!Story.running(s)) return;
        Debt.nightSlept(s);
        Story.later(5, () -> Story.onSlept(s));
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

    @SubscribeEvent
    public static void onServerStop(net.minecraftforge.event.server.ServerStoppedEvent e) { Story.reset(); }
}
