package com.krolasyon.nightdebt.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A block that faces one of four ways, with a shape per kind: the stripped bed frame, a burnt-out torch. */
public class FacingBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final int BED = 0, TORCH = 1, WALL_TORCH = 2;
    private static final VoxelShape BED_SHAPE = Block.box(0, 0, 0, 16, 9, 16);
    private static final VoxelShape TORCH_SHAPE = Block.box(6, 0, 6, 10, 10, 10);
    private final int kind;

    public FacingBlock(BlockBehaviour.Properties p, int kind) {
        super(p);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) { return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()); }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (kind) {
            case BED -> BED_SHAPE;
            case TORCH -> TORCH_SHAPE;
            default -> switch (s.getValue(FACING)) {
                case SOUTH -> Block.box(5.5, 3, 0, 10.5, 13, 5);
                case WEST -> Block.box(11, 3, 5.5, 16, 13, 10.5);
                case EAST -> Block.box(0, 3, 5.5, 5, 13, 10.5);
                default -> Block.box(5.5, 3, 11, 10.5, 13, 16);
            };
        };
    }
}
