package com.krolasyon.wendigo.game;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "wendigo",
   bus = Bus.FORGE
)
public final class LodgeRepair {
   private static final Pattern MARKER = Pattern.compile("camp at (-?[0-9]+),\\s*(-?[0-9]+),\\s*(-?[0-9]+)");

   private LodgeRepair() {
   }

   @SubscribeEvent
   public static void commands(RegisterCommandsEvent e) {
      e.getDispatcher()
         .register(
            (LiteralArgumentBuilder)Commands.literal("wendigo")
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("repair").requires(s -> s.hasPermission(2)))
                     .executes(ctx -> repair((CommandSourceStack)ctx.getSource()))
               )
         );
   }

   private static int fail(CommandSourceStack src, String msg) {
      src.sendFailure(Component.translatable("wendigo.repair." + msg));
      return 0;
   }

   public static int repair(CommandSourceStack src) {
      ServerLevel l = src.getLevel();
      if (!l.dimension().equals(Level.OVERWORLD)) {
         return fail(src, "near");
      } else {
         BlockPos at;
         try {
            Path path = Camp.marker(src.getServer());
            if (!Files.isRegularFile(path) || Files.size(path) > 128L) {
               return fail(src, "missing");
            }

            Matcher m = MARKER.matcher(Files.readString(path).trim());
            if (!m.matches()) {
               return fail(src, "missing");
            }

            at = new BlockPos(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
         } catch (Exception var11) {
            return fail(src, "missing");
         }

         if (at.closerToCenterThan(src.getPosition(), 32.0) && l.hasChunksAt(at.offset(-4, 0, -3), at.offset(4, 4, 3))) {
            if (l.getBlockState(at.below()).is(Blocks.SPRUCE_PLANKS) && l.getBlockState(at.south(3)).is(Blocks.SPRUCE_DOOR)) {
               for (int x : new int[]{-3, 3}) {
                  for (int z : new int[]{-2, 3}) {
                     if (!l.getBlockState(at.offset(x, 3, z)).is(Blocks.SPRUCE_LOG)) {
                        return fail(src, "changed");
                     }
                  }
               }

               int n = apply(l, at);
               src.sendSuccess(() -> Component.translatable(n == 0 ? "wendigo.repair.unchanged" : "wendigo.repair.ok", new Object[]{n}), true);
               return n;
            } else {
               return fail(src, "changed");
            }
         } else {
            return fail(src, "near");
         }
      }
   }

   static int apply(ServerLevel l, BlockPos at) {
      int n = 0;
      BlockState pile = (BlockState)Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.Z);
      boolean untouched = true;

      for (int y = 0; y < 2; y++) {
         for (int z = -1; z <= 3; z++) {
            BlockState old = l.getBlockState(at.offset(4, y, z));
            if (z <= 1 ? old != pile : !old.isAir() && !old.is(Blocks.SNOW)) {
               untouched = false;
            }
         }
      }

      if (untouched) {
         for (int y = 0; y < 2; y++) {
            for (int zx = -1; zx <= 0; zx++) {
               l.setBlock(at.offset(4, y, zx + 3), pile, 18);
               l.setBlock(at.offset(4, y, zx), Blocks.AIR.defaultBlockState(), 18);
            }
         }

         n++;
      }

      BlockPos lantern = at.above(3);
      BlockState lamp = l.getBlockState(lantern);
      boolean clear = lamp.is(Blocks.LANTERN)
         && (Boolean)lamp.getValue(LanternBlock.HANGING)
         && l.getBlockState(at.offset(3, 3, 0)).is(Blocks.SPRUCE_LOG)
         && l.getBlockState(at.offset(-3, 3, 0)).is(Blocks.SPRUCE_LOG);

      for (int x = -3; x <= 3; x++) {
         if (!l.getBlockState(at.offset(x, 4, 0)).isAir()) {
            clear = false;
         }
      }

      if (clear) {
         BlockState beam = (BlockState)pile.setValue(RotatedPillarBlock.AXIS, Axis.X);

         for (int xx = -3; xx <= 3; xx++) {
            l.setBlock(at.offset(xx, 4, 0), beam, 18);
         }

         n++;
      }

      for (int s : new int[]{-1, 1}) {
         for (BlockPos glass : new BlockPos[]{at.offset(s * 3, 1, 0), at.offset(s, 1, -2)}) {
            BlockState current = l.getBlockState(glass);
            if (current.is(Blocks.GLASS_PANE)) {
               BlockState fixed = Block.updateFromNeighbourShapes(current, l, glass);
               if (fixed.is(Blocks.GLASS_PANE) && fixed != current && l.setBlock(glass, fixed, 18)) {
                  n++;
               }
            }
         }
      }

      return n;
   }
}
