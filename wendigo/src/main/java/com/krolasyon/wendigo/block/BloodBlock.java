package com.krolasyon.wendigo.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BloodBlock extends Block {
   private static final VoxelShape FLAT = Block.box(0.0, 0.0, 0.0, 16.0, 0.5, 16.0);
   private static final VoxelShape LAYER = Block.box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0);
   private final boolean snow;

   public BloodBlock(Properties p, boolean snow) {
      super(p);
      this.snow = snow;
   }

   public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
      return this.snow ? LAYER : FLAT;
   }

   public boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
      BlockState b = l.getBlockState(p.below());
      return !b.isAir() && b.isFaceSturdy(l, p.below(), Direction.UP);
   }

   public BlockState updateShape(BlockState s, Direction d, BlockState o, LevelAccessor l, BlockPos p, BlockPos op) {
      return d == Direction.DOWN && !this.canSurvive(s, l, p) ? Blocks.AIR.defaultBlockState() : s;
   }

   public void randomTick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
      if (r.nextInt(14) == 0) {
         l.setBlock(p, this.snow ? Blocks.SNOW.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
      }
   }
}
