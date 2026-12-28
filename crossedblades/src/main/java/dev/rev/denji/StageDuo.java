package dev.rev.denji;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** never in the release: lets a real server's console play two real clients against each other */
@Mod.EventBusSubscriber(modid = "denji")
final class StageDuo {
   private StageDuo() {}

   @SubscribeEvent
   static void commands(RegisterCommandsEvent e) {
      e.getDispatcher().register(Commands.literal("duo")
         .then(Commands.literal("form").then(Commands.argument("who", EntityArgument.player()).then(Commands.argument("f", IntegerArgumentType.integer(1, 97)).executes(c -> {
            ServerPlayer p = EntityArgument.getPlayer(c, "who");
            Combat k = Combat.players.computeIfAbsent(p, x -> new Combat());
            Ichigo.progress(p).putInt("CrossedBladesLinks", 1022);
            k.clearAction();
            k.bound = Wang.is(IntegerArgumentType.getInteger(c, "f")) ? 8 : Garou.is(IntegerArgumentType.getInteger(c, "f")) ? 9 : 7;
            Jin.shift(k, p, IntegerArgumentType.getInteger(c, "f"));
            return 1;
         }))))
         .then(Commands.literal("key").then(Commands.argument("who", EntityArgument.player()).then(Commands.argument("k", StringArgumentType.word()).executes(c -> {
            ServerPlayer p = EntityArgument.getPlayer(c, "who");
            Combat k = Combat.players.get(p);
            k.energy = 100; k.drive = 100;
            Combat.input(p, Denji.Key.valueOf(StringArgumentType.getString(c, "k")));
            return 1;
         }))))
         .then(Commands.literal("use").then(Commands.argument("who", EntityArgument.player()).executes(c -> {
            ServerPlayer p = EntityArgument.getPlayer(c, "who");
            return Combat.useRelic(p, p.getMainHandItem()) ? 1 : 0;
         })))
         .then(Commands.literal("say").executes(c -> {
            for (ServerPlayer p : c.getSource().getServer().getPlayerList().getPlayers()) {
               Combat k = Combat.players.get(p);
               c.getSource().sendSuccess(() -> Component.literal(String.format("DUO %s form=%d move=%s hp=%.1f at=%.1f,%.1f,%.1f", p.getGameProfile().getName(), k == null ? 0 : k.form, k == null ? "-" : k.move, p.getHealth(), p.getX(), p.getY(), p.getZ())), false);
            }
            return 1;
         })));
   }
}
