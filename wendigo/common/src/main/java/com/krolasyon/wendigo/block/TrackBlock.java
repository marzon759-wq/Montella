package com.krolasyon.wendigo.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A print in the snow: one cloven hoof, too big for any deer, the stride far too long. Left and right in turn, pointing
 * the way it went, and red when it has been eating. The snow fills them in again after a while.
 */
public class TrackBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LEFT = BooleanProperty.create("left");
    public static final BooleanProperty BLOODY = BooleanProperty.create("bloody");
    private static final VoxelShape LAYER = Block.box(0, 0, 0, 16, 2, 16);

    public TrackBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LEFT, false).setValue(BLOODY, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, LEFT, BLOODY); }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return LAYER; }

    @Override
    public boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
        BlockState b = l.getBlockState(p.below());
        return !b.isAir() && b.isFaceSturdy(l, p.below(), Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState s, Direction d, BlockState o, LevelAccessor l, BlockPos p, BlockPos op) {
        return d == Direction.DOWN && !canSurvive(s, l, p) ? Blocks.AIR.defaultBlockState() : s;
    }

    @Override
    public void randomTick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
        // fire or a lamp close by melts it like any snow; otherwise the snow drifts back over it in a few minutes
        if (l.getBrightness(LightLayer.BLOCK, p) > 11) { l.removeBlock(p, false); return; }
        if (r.nextInt(s.getValue(BLOODY) ? 10 : 5) == 0) l.setBlock(p, Blocks.SNOW.defaultBlockState(), 3);
    }
}
