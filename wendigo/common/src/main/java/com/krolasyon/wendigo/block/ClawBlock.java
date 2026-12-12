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
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * Claw marks gouged into the bark of a tree (or the planks by a door), higher than any bear reaches: pale wood in the
 * grooves, the bark torn away round them. It sits on the face it was cut into, and goes when that block does. The wood
 * greys over in time.
 */
public class ClawBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final Map<Direction, VoxelShape> SHAPE = new EnumMap<>(Direction.class);
    static {
        SHAPE.put(Direction.NORTH, Block.box(0, 0, 15.5, 16, 16, 16));
        SHAPE.put(Direction.SOUTH, Block.box(0, 0, 0, 16, 16, 0.5));
        SHAPE.put(Direction.WEST, Block.box(15.5, 0, 0, 16, 16, 16));
        SHAPE.put(Direction.EAST, Block.box(0, 0, 0, 0.5, 16, 16));
    }

    public ClawBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE.get(s.getValue(FACING)); }

    /** the block the marks are cut into */
    public static BlockPos support(BlockState s, BlockPos p) { return p.relative(s.getValue(FACING).getOpposite()); }

    @Override
    public boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
        BlockPos b = support(s, p);
        return l.getBlockState(b).isFaceSturdy(l, b, s.getValue(FACING));
    }

    @Override
    public BlockState updateShape(BlockState s, Direction d, BlockState o, LevelAccessor l, BlockPos p, BlockPos op) {
        return d == s.getValue(FACING).getOpposite() && !canSurvive(s, l, p) ? Blocks.AIR.defaultBlockState() : s;
    }

    @Override
    public void randomTick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
        if (r.nextInt(40) == 0) l.removeBlock(p, false);
    }
}
