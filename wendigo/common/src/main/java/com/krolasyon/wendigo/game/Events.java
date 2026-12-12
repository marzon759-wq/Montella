package com.krolasyon.wendigo.game;

import net.minecraft.core.UUIDUtil;
import java.util.UUID;

import com.krolasyon.wendigo.entity.WendigoEntity;
import com.krolasyon.wendigo.registry.ModEntities;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** It listens: chat, doors, chests, axes, eating. And the /wendigo command. */
public final class Events {
    private Events() {}

    /** a new world in the cold: build the cabin the party wakes up at */
    @SubscribeEvent
    public static void started(net.minecraftforge.event.server.ServerStartedEvent e) {
        Memory.load(e.getServer());
        Camp.onServerStarted(e.getServer());
    }

    /** whatever it kills is not gone: the body stays where it fell, and it eats it */
    @SubscribeEvent
    public static void died(net.minecraftforge.event.entity.living.LivingDeathEvent e) {
        var v = e.getEntity();
        if (v instanceof ServerPlayer sp) Memory.rememberLook(sp);
        if (!(v.level() instanceof ServerLevel l) || v instanceof WendigoEntity) return;
        if (!(e.getSource().getEntity() instanceof WendigoEntity w)) return;
        var c = com.krolasyon.wendigo.entity.CorpseEntity.of(l, v);
        if (c != null) w.feedOn(c);
        if (!(v instanceof net.minecraft.world.entity.player.Player)) Gore.removeLater(v);
    }

    /** what it kills drops nothing but what was in their hands and pockets: the meat is its */
    @SubscribeEvent
    public static void drops(net.minecraftforge.event.entity.living.LivingDropsEvent e) {
        if (e.getSource().getEntity() instanceof WendigoEntity && !(e.getEntity() instanceof net.minecraft.world.entity.player.Player)) e.setCanceled(true);
    }

    /** it learns what each of you looks like */
    @SubscribeEvent
    public static void joined(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) Memory.rememberLook(sp);
    }

    @SubscribeEvent
    public static void chat(ServerChatEvent e) {
        Mimicry.heardChat(e.getPlayer(), e.getRawText());
    }

    @SubscribeEvent
    public static void use(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getLevel() instanceof ServerLevel l)) return;
        BlockState s = l.getBlockState(e.getPos());
        String id = s.is(BlockTags.WOODEN_DOORS) ? "minecraft:block.wooden_door.open"
                : s.is(BlockTags.WOODEN_TRAPDOORS) ? "minecraft:block.wooden_trapdoor.open"
                : s.is(BlockTags.FENCE_GATES) ? "minecraft:block.fence_gate.open"
                : s.is(net.minecraft.world.level.block.Blocks.CHEST) ? "minecraft:block.chest.open"
                : s.is(net.minecraft.world.level.block.Blocks.BARREL) ? "minecraft:block.barrel.open"
                : s.is(net.minecraft.world.level.block.Blocks.CRAFTING_TABLE) ? "minecraft:block.wood.place" : null;
        if (id != null) Mimicry.heardSound(l, id);
    }

    @SubscribeEvent
    public static void broke(BlockEvent.BreakEvent e) {
        if (!(e.getLevel() instanceof ServerLevel l)) return;
        BlockState s = e.getState();
        if (s.is(BlockTags.LOGS)) Mimicry.heardSound(l, "minecraft:block.wood.break");
        else if (s.is(BlockTags.BASE_STONE_OVERWORLD)) Mimicry.heardSound(l, "minecraft:block.stone.break");
        else if (s.is(BlockTags.SNOW)) Mimicry.heardSound(l, "minecraft:block.snow.break");
    }

    @SubscribeEvent
    public static void ate(LivingEntityUseItemEvent.Finish e) {
        if (e.getEntity() instanceof ServerPlayer p && p.level() instanceof ServerLevel l && com.krolasyon.wendigo.compat.Compat.MC != null
                && e.getItem().getUseAnimation() == net.minecraft.world.item.UseAnim.EAT) {
            Mimicry.heardSound(l, "minecraft:entity.player.burp");
        }
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("wendigo")
                .then(Commands.literal("summon").requires(s -> s.hasPermission(2)).executes(c -> summon(c.getSource(), false)))
                .then(Commands.literal("here").requires(s -> s.hasPermission(2)).executes(c -> summon(c.getSource(), true)))
                .then(Commands.literal("remove").requires(s -> s.hasPermission(2)).executes(c -> {
                    int n = 0;
                    for (ServerLevel l : c.getSource().getServer().getAllLevels())
                        for (var w : l.getEntities(ModEntities.WENDIGO.get(), x -> true)) { w.discard(); n++; }
                    int k = n;
                    c.getSource().sendSuccess(() -> Component.translatable("wendigo.cmd.removed", k), true);
                    return n;
                }))
                .then(Commands.literal("anim").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("name", StringArgumentType.word()).executes(c -> {
                            String a = StringArgumentType.getString(c, "name");
                            var pos = c.getSource().getPosition();
                            for (var w : c.getSource().getLevel().getEntitiesOfClass(WendigoEntity.class, new AABB(pos, pos).inflate(24)))
                                w.setAnim(a.equals("none") ? "" : a);
                            return 1;
                        })))
                .then(Commands.literal("memory").requires(s -> s.hasPermission(2)).executes(c -> {
                    c.getSource().sendSuccess(() -> Component.literal(Memory.describe()), false);
                    return 1;
                }))
                .then(Commands.literal("feed").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("meals", com.mojang.brigadier.arguments.IntegerArgumentType.integer(-1000, 1000)).executes(c -> {
                            Memory.feed(com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "meals"));
                            for (var l : c.getSource().getServer().getAllLevels())
                                for (var en : l.getAllEntities()) if (en instanceof com.krolasyon.wendigo.entity.WendigoEntity w) w.grow(true);
                            c.getSource().sendSuccess(() -> Component.literal(Memory.describe()), true);
                            return 1;
                        })))
                .then(Commands.literal("disguise").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("name", StringArgumentType.word()).executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            String name = StringArgumentType.getString(c, "name");
                            UUID id = Memory.idOf(name);
                            if (id == null) {
                                // for testing: someone it has not eaten, in their offline-mode identity
                                ServerPlayer on = c.getSource().getServer().getPlayerList().getPlayerByName(name);
                                id = on != null ? on.getUUID() : UUIDUtil.createOfflinePlayerUUID(name);
                                if (on != null) Memory.rememberLook(on);
                            }
                            WendigoEntity w = null;
                            double best = 1e9;
                            for (var en : p.serverLevel().getEntitiesOfClass(WendigoEntity.class, p.getBoundingBox().inflate(128)))
                                if (en.isAlive() && en.distanceTo(p) < best) { best = en.distanceTo(p); w = en; }
                            if (w == null) { c.getSource().sendFailure(Component.literal("no Wendigo near")); return 0; }
                            w.disguiseAs(p.serverLevel(), p, id, name);
                            return 1;
                        })))
                .then(Commands.literal("forget").requires(s -> s.hasPermission(2)).executes(c -> {
                    Memory.forget();
                    for (var l : c.getSource().getServer().getAllLevels())
                        for (var en : l.getAllEntities()) if (en instanceof com.krolasyon.wendigo.entity.WendigoEntity w) w.grow(false);
                    c.getSource().sendSuccess(() -> Component.literal(Memory.describe()), true);
                    return 1;
                }))
                .then(Commands.literal("omen").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayer();
                    return p != null && Spawner.omen(p.serverLevel(), p, true) ? 1 : 0;
                }))
                .then(Commands.literal("hunt").requires(s -> s.hasPermission(2)).executes(c -> {
                    var pos = c.getSource().getPosition();
                    int n = 0;
                    for (var w : c.getSource().getLevel().getEntitiesOfClass(WendigoEntity.class, new AABB(pos, pos).inflate(64))) n += w.huntNow() ? 1 : 0;
                    return n;
                }))
                .then(Commands.literal("raid").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("how", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(new String[]{"door", "roof", "window"}, b))
                                .executes(c -> {
                                    ServerPlayer p = c.getSource().getPlayer();
                                    if (p == null) return 0;
                                    String how = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "how");
                                    for (var w : p.serverLevel().getEntitiesOfClass(WendigoEntity.class, p.getBoundingBox().inflate(64)))
                                        if (w.raidNow(p, how)) return 1;
                                    return 0;
                                })))
                .then(Commands.literal("grab").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayer();
                    if (p == null) return 0;
                    int n = 0;
                    for (var w : p.serverLevel().getEntitiesOfClass(WendigoEntity.class, p.getBoundingBox().inflate(32))) { if (w.grabNow(p)) { n++; break; } }
                    return n;
                }))
                .then(Commands.literal("settings").executes(c -> {
                    c.getSource().sendSuccess(() -> Component.literal(Settings.describe()), false);
                    return 1;
                }))
                .then(Commands.literal("voice").requires(s -> s.hasPermission(2))
                        .executes(c -> voice(c.getSource(), false))
                        .then(Commands.literal("test").executes(c -> voice(c.getSource(), true))))
                .then(Commands.literal("set").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("name", StringArgumentType.word())
                                .then(Commands.argument("value", StringArgumentType.word()).executes(c -> {
                                    boolean ok = Settings.set(StringArgumentType.getString(c, "name"), StringArgumentType.getString(c, "value"));
                                    if (ok) c.getSource().sendSuccess(() -> Component.literal(Settings.describe()), true);
                                    else c.getSource().sendFailure(Component.translatable("wendigo.cmd.bad"));
                                    return ok ? 1 : 0;
                                })))));
    }

    /** the nearest Wendigo says back the last thing you said into your microphone (Simple Voice Chat) */
    static int voice(CommandSourceStack src, boolean test) {
        ServerPlayer p = src.getPlayer();
        if (p == null) return 0;
        if (!com.krolasyon.wendigo.voice.VoiceBridge.available()) {
            src.sendFailure(Component.translatable("wendigo.cmd.novoice"));
            return 0;
        }
        if (test) com.krolasyon.wendigo.voice.VoiceBridge.injectTest(p.getUUID());
        if (!com.krolasyon.wendigo.voice.VoiceBridge.hasClips(p.getUUID())) {
            src.sendFailure(Component.translatable("wendigo.cmd.noclips"));
            return 0;
        }
        var ws = p.serverLevel().getEntitiesOfClass(WendigoEntity.class, p.getBoundingBox().inflate(64));
        net.minecraft.world.phys.Vec3 at = ws.isEmpty() ? p.position().add(p.getViewVector(1f).scale(-8)).add(0, 2, 0)
                : ws.stream().min(java.util.Comparator.comparingDouble(w -> w.distanceTo(p))).get().position().add(0, 2.6, 0);
        boolean ok = com.krolasyon.wendigo.voice.VoiceBridge.play(p.serverLevel(), at, p.getUUID(), p.getUUID(), 0.5f);
        com.krolasyon.wendigo.WendigoMod.LOG.info("[Wendigo] voice playback {} at {}", ok ? "started" : "failed", at);
        if (ok) src.sendSuccess(() -> Component.translatable("wendigo.cmd.voice"), false);
        return ok ? 1 : 0;
    }

    static int summon(CommandSourceStack src, boolean here) {
        ServerPlayer p = src.getPlayer();
        if (p == null) return 0;
        ServerLevel l = p.serverLevel();
        WendigoEntity w;
        if (here) {
            Vec3 at = p.position().add(p.getViewVector(1f).multiply(1, 0, 1).normalize().scale(8));
            var g = Senses.ground(l, at.x, at.z);
            w = ModEntities.WENDIGO.get().create(l);
            if (w == null) return 0;
            w.moveTo(g.getX() + 0.5, g.getY(), g.getZ() + 0.5, p.getYRot() + 180, 0);
            l.addFreshEntity(w);
            w.emerge();
        } else {
            w = Spawner.spawnNear(l, p, 28, 44);
        }
        if (w == null) { src.sendFailure(Component.translatable("wendigo.cmd.nospot")); return 0; }
        src.sendSuccess(() -> Component.translatable("wendigo.cmd.summoned"), true);
        return 1;
    }
}
