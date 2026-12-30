package com.krolasyon.wendigo.game;

import com.krolasyon.wendigo.block.ClawBlock;
import com.krolasyon.wendigo.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

/** What it leaves on walls. The marks lie in the air in front of a block, so the building itself is never changed. */
public final class Marks {
   private Marks() {
   }

   /** beside or above the opening it was scratching at, on the side the creature stands on */
   public static boolean claw(ServerLevel l, Entity w, BlockPos opening) {
      if (!Settings.clawMarks || opening == null || !ForgeEventFactory.getMobGriefingEvent(l, w)) {
         return false;
      }

      Vec3 to = w.position().subtract(Vec3.atBottomCenterOf(opening));
      Direction out = Direction.getNearest(to.x, 0.0, to.z);
      Direction side = out.getClockWise();
      BlockPos[] tries = {opening.above().relative(side), opening.above().relative(side.getOpposite()), opening.relative(side), opening.relative(side.getOpposite()), opening.above(2), opening.above(2).relative(side)};

      for (int i = 0; i < tries.length; i++) {
         if (put(l, tries[i].relative(out), out)) {
            return true;
         }
      }

      return false;
   }

   public static boolean put(ServerLevel l, BlockPos p, Direction out) {
      BlockState s = ModBlocks.CLAW_MARKS.get().defaultBlockState().setValue(ClawBlock.FACING, out);
      return l.isLoaded(p) && l.getBlockState(p).isAir() && s.canSurvive(l, p) && l.setBlock(p, s, 3);
   }
}
