package com.krolasyon.shadowpet.game;

import com.krolasyon.shadowpet.ShadowConfig;
import com.krolasyon.shadowpet.entity.Personality;
import com.krolasyon.shadowpet.entity.ShadowEntity;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;

/**
 * /shadowpet                       your shadow's state
 * /shadowpet follow|stay|protect|scout|mark|vanish|appear
 * /shadowpet toggle                turn your own shadow off or on (progress is kept)
 * /shadowpet admin <player> stage|xp|personality|cooldowns|reset ...   (operators)
 */
public final class ShadowCommands {
    private ShadowCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("shadowpet").executes(ShadowCommands::info);
        for (String a : new String[]{"follow", "stay", "protect", "scout", "mark", "vanish", "appear"}) {
            root.then(Commands.literal(a).executes(c -> {
                ShadowManager.command(c.getSource().getPlayerOrException(), a, false);
                return 1;
            }));
        }
        root.then(Commands.literal("toggle").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            ShadowData data = ShadowData.of(p);
            data.setEnabled(!data.enabled());
            if (!data.enabled()) ShadowManager.despawn(p.getUUID());
            p.sendSystemMessage(Component.translatable(data.enabled() ? "shadowpet.toggle.on" : "shadowpet.toggle.off").withStyle(ChatFormatting.GRAY));
            ShadowManager.sendStatus(p);
            return 1;
        }));
        root.then(Commands.literal("admin").requires(s -> s.hasPermission(2))
                .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.literal("stage").then(Commands.argument("stage", IntegerArgumentType.integer(1, 3)).executes(c -> {
                            ServerPlayer p = EntityArgument.getPlayer(c, "player");
                            ShadowData data = ShadowData.of(p);
                            int st = IntegerArgumentType.getInteger(c, "stage");
                            data.setXp(Math.max(data.xp(), st == 1 ? 0 : Abilities.need(st - 1)));
                            if (st > data.stage()) Abilities.evolve(ShadowManager.get(p), p, data, st);
                            else {
                                data.setStage(st);
                                data.setXp(st == 1 ? 0 : Abilities.need(st - 1));
                                ShadowEntity s = ShadowManager.get(p);
                                if (s != null) s.setStage(st);
                                ShadowManager.sendStatus(p);
                            }
                            return done(c, p);
                        })))
                        .then(Commands.literal("xp").then(Commands.argument("amount", IntegerArgumentType.integer(1, 1000000)).executes(c -> {
                            ServerPlayer p = EntityArgument.getPlayer(c, "player");
                            ShadowData data = ShadowData.of(p);
                            data.setXp(data.xp() + IntegerArgumentType.getInteger(c, "amount"));
                            Abilities.checkEvolve(ShadowManager.get(p), p, data);
                            ShadowManager.sendStatus(p);
                            return done(c, p);
                        })))
                        .then(Commands.literal("personality").then(Commands.argument("personality", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Personality.values()).map(x -> x.name().toLowerCase(java.util.Locale.ROOT)), b))
                                .executes(c -> {
                                    ServerPlayer p = EntityArgument.getPlayer(c, "player");
                                    Personality pe = Personality.byName(StringArgumentType.getString(c, "personality"));
                                    if (pe == null) { c.getSource().sendFailure(Component.translatable("shadowpet.cmd.bad_personality")); return 0; }
                                    ShadowData.of(p).setPersonality(pe);
                                    ShadowEntity s = ShadowManager.get(p);
                                    if (s != null) s.setPersonality(pe);
                                    ShadowManager.sendStatus(p);
                                    return done(c, p);
                                })))
                        .then(Commands.literal("cooldowns").executes(c -> {
                            ServerPlayer p = EntityArgument.getPlayer(c, "player");
                            ShadowData.of(p).clearCooldowns();
                            ShadowManager.sendStatus(p);
                            return done(c, p);
                        }))
                        .then(Commands.literal("reset").executes(c -> {
                            ServerPlayer p = EntityArgument.getPlayer(c, "player");
                            ShadowManager.despawn(p.getUUID());
                            ShadowData.of(p).reset();
                            ShadowManager.sendStatus(p);
                            return done(c, p);
                        }))));
        d.register(root);
    }

    private static int done(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        c.getSource().sendSuccess(() -> Component.translatable("shadowpet.cmd.done", p.getDisplayName()), true);
        return 1;
    }

    private static int info(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ShadowData d = ShadowData.of(p);
        int st = d.stage();
        int next = Abilities.need(st);
        Component xp = next > 0 ? Component.literal(d.xp() + "/" + next) : Component.literal(String.valueOf(d.xp()));
        p.sendSystemMessage(Component.translatable("shadowpet.cmd.info",
                Component.translatable("shadowpet.stage." + st).withStyle(st >= 3 ? ChatFormatting.GOLD : ChatFormatting.LIGHT_PURPLE),
                xp, Component.translatable(d.personality().key()), Component.translatable(d.mode().key()),
                Component.translatable(!ShadowConfig.ENABLED.get() || !d.enabled() ? "shadowpet.cmd.off" : d.hidden() ? "shadowpet.cmd.hidden" : "shadowpet.cmd.present")));
        ShadowManager.sendStatus(p);
        return 1;
    }
}
