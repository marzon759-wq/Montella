package com.krolasyon.palethorn;

import com.krolasyon.palethorn.entity.PalethornEntity;
import com.krolasyon.palethorn.rig.Clips;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;

import java.util.Arrays;
import java.util.Comparator;

/** /palethorn act &lt;performance&gt;: the nearest one performs it. /palethorn hunt | calm: drops the act, or calms it. For filming and testing. */
public final class PalethornCommand {
    private PalethornCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("palethorn").requires(s -> s.hasPermission(2))
                .then(Commands.literal("act").then(Commands.argument("name", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Clips.NAMES).skip(1), b))
                        .executes(c -> {
                            int id = Arrays.asList(Clips.NAMES).indexOf(StringArgumentType.getString(c, "name"));
                            PalethornEntity p = nearest(c.getSource());
                            if (p == null || id < 1) return fail(c.getSource());
                            if (id == PalethornEntity.DEATH) p.kill(); else p.perform(id);
                            return 1;
                        })))
                .then(Commands.literal("hunt").executes(c -> {
                    PalethornEntity p = nearest(c.getSource());
                    if (p == null) return fail(c.getSource());
                    if (p.getTarget() == null) p.setTarget(prey(p));
                    p.enrage();
                    return 1;
                }))
                .then(Commands.literal("calm").executes(c -> {
                    PalethornEntity p = nearest(c.getSource());
                    if (p == null) return fail(c.getSource());
                    p.calm();
                    return 1;
                })));
    }

    private static net.minecraft.world.entity.player.Player prey(PalethornEntity p) {
        return p.level().getNearestPlayer(p.getX(), p.getY(), p.getZ(), 64, net.minecraft.world.entity.EntitySelector.NO_CREATIVE_OR_SPECTATOR);
    }

    private static int fail(CommandSourceStack s) {
        s.sendFailure(Component.translatable("command.palethorn.none"));
        return 0;
    }

    private static PalethornEntity nearest(CommandSourceStack s) {
        return s.getLevel().getEntitiesOfClass(PalethornEntity.class, AABB.ofSize(s.getPosition(), 128, 128, 128)).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(s.getPosition()))).orElse(null);
    }
}
