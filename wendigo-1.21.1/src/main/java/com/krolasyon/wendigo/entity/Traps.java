package com.krolasyon.wendigo.entity;

import com.krolasyon.wendigo.mind.Dossier;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.TripWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/** Its eye for what players build against it. It has to notice a trap first; every one it falls for makes the eye better. */
final class Traps {
   private final WendigoEntity w;
   private final Set<Long> avoid = new HashSet<>();
   private final Set<Long> judged = new HashSet<>();
   private Dossier of;
   private double fallFrom;
   private boolean falling;
   private int inspectCd;

   Traps(WendigoEntity w) {
      this.w = w;
   }

   void about(Dossier d) {
      if (this.of != d) {
         this.of = d;
         this.avoid.clear();
         this.judged.clear();
         if (d != null) {
            d.traps().forEach(p -> this.avoid.add(p.asLong()));
         }
      }
   }

   boolean avoids(int x, int y, int z) {
      return !this.avoid.isEmpty() && this.avoid.contains(BlockPos.asLong(x, y, z));
   }

   private static boolean harmful(BlockState s) {
      return s.is(Blocks.MAGMA_BLOCK)
         || s.is(Blocks.CACTUS)
         || s.is(Blocks.LAVA)
         || s.is(Blocks.POWDER_SNOW)
         || s.is(Blocks.WITHER_ROSE)
         || s.is(Blocks.FIRE)
         || s.is(Blocks.SOUL_FIRE)
         || s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT);
   }

   /** the cell its feet would be in */
   static boolean looksWrong(BlockGetter l, BlockPos p) {
      BlockState at = l.getBlockState(p);
      BlockState under = l.getBlockState(p.below());
      if (at.is(BlockTags.PRESSURE_PLATES) || at.is(Blocks.TRIPWIRE) || at.getBlock() instanceof TripWireBlock || harmful(at) || harmful(under) || under.is(Blocks.TNT)) {
         return true;
      }

      boolean lid = under.getBlock() instanceof TrapDoorBlock || at.getBlock() instanceof TrapDoorBlock && l.getBlockState(p.below()).isAir();
      boolean gap = under.isAir() || under.getCollisionShape(l, p.below()).isEmpty() && under.getFluidState().isEmpty();
      if (lid || gap || under.is(BlockTags.WOOL_CARPETS) || under.is(BlockTags.SAND) && l.getBlockState(p.below(2)).isAir()) {
         // a hole, open or covered, narrow and deeper than it can step out of
         int deep = 0;

         for (BlockPos q = p.below(lid || !gap ? 2 : 1); deep < 6 && l.getBlockState(q).getCollisionShape(l, q).isEmpty(); q = q.below()) {
            if (harmful(l.getBlockState(q))) {
               return true;
            }

            deep++;
         }

         if (deep >= 3) {
            int walls = 0;

            for (Direction d : Direction.Plane.HORIZONTAL) {
               for (int i = 1; i <= 3; i++) {
                  BlockPos q = p.below(2).relative(d, i);
                  if (!l.getBlockState(q).getCollisionShape(l, q).isEmpty()) {
                     walls++;
                     break;
                  }
               }
            }

            return walls >= 3;
         }
      }

      return false;
   }

   void tick(ServerLevel l) {
      if (this.inspectCd > 0) {
         this.inspectCd--;
      }

      if (this.of == null) {
         return;
      }

      // did it just drop into something?
      if (this.w.onGround()) {
         if (this.falling && this.fallFrom - this.w.getY() >= 2.6 && this.enclosed(l)) {
            BlockPos lip = BlockPos.containing(this.w.getX(), this.fallFrom, this.w.getZ());
            this.fell(l, lip);
         }

         this.falling = false;
         this.fallFrom = this.w.getY();
      } else if (!this.w.clinging()) {
         this.falling = true;
      }

      if (this.w.tickCount % 6 == 0) {
         Path path = this.w.getNavigation().getPath();
         if (path != null && !path.isDone()) {
            for (int i = path.getNextNodeIndex(); i < Math.min(path.getNodeCount(), path.getNextNodeIndex() + 6); i++) {
               BlockPos p = path.getNodePos(i);
               if (this.judge(l, p)) {
                  this.w.getNavigation().stop();
                  this.w.getNavigation().recomputePath();
                  if (this.inspectCd == 0 && this.w.state() == WendigoEntity.PLAN) {
                     this.inspectCd = 400;
                     this.w.getLookControl().setLookAt(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                     this.w.act("trap_inspect", 46);
                  }

                  break;
               }
            }
         }
      }
   }

   /** true when a trap was noticed right now */
   private boolean judge(ServerLevel l, BlockPos p) {
      long key = p.asLong();
      if (this.avoid.contains(key)) {
         if (l.isLoaded(p) && !looksWrong(l, p)) {
            this.avoid.remove(key);
            this.of.forgetTrap(p);
         }

         return false;
      }

      if (!this.judged.contains(key) && looksWrong(l, p)) {
         if (this.judged.size() > 256) {
            this.judged.clear();
         }

         this.judged.add(key);
         float care = this.w.state() == WendigoEntity.CHASE ? 0.55F : 1.0F;
         if (this.w.getRandom().nextFloat() < this.of.suspicion() * care) {
            this.learn(l, p, false);
            return true;
         }
      }

      return false;
   }

   private boolean enclosed(Level l) {
      int walls = 0;

      for (Direction d : Direction.Plane.HORIZONTAL) {
         for (int i = 1; i <= 3; i++) {
            BlockPos q = this.w.blockPosition().above(2).relative(d, i);
            if (!l.getBlockState(q).getCollisionShape(l, q).isEmpty()) {
               walls++;
               break;
            }
         }
      }

      return walls >= 3;
   }

   void fell(ServerLevel l, BlockPos at) {
      this.learn(l, at, true);
   }

   private void learn(ServerLevel l, BlockPos at, boolean fell) {
      if (this.of != null) {
         // one plate or one hole: remember the cells that belong to it
         for (BlockPos q : BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(2, 1, 2))) {
            if (q.equals(at) || l.isLoaded(q) && looksWrong(l, q)) {
               this.avoid.add(q.asLong());
            }
         }

         this.of.trap(at, l.getGameTime(), fell);
      }
   }

   int known() {
      return this.avoid.size();
   }

   /** walks like any ground mob, but not into what it knows */
   static final class Stepper extends GroundPathNavigation {
      Stepper(Mob m, Level l) {
         super(m, l);
      }

      @Override
      protected PathFinder createPathFinder(int range) {
         this.nodeEvaluator = new WalkNodeEvaluator() {
            @Override
            public PathType getPathType(PathfindingContext c, int x, int y, int z) {
               return Stepper.this.mob instanceof WendigoEntity w && w.traps() != null && w.traps().avoids(x, y, z) ? PathType.DAMAGE_OTHER : super.getPathType(c, x, y, z);
            }
         };
         this.nodeEvaluator.setCanPassDoors(true);
         return new PathFinder(this.nodeEvaluator, range);
      }
   }
}
