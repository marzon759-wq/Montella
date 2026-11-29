package com.krolasyon.nightdebt.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A lantern with a shard of night burning inside: pale, steady, and the Sleepless will not come near it. */
public class SealLanternBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 9, 11);

    public SealLanternBlock(BlockBehaviour.Properties p) { super(p); }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPE; }

    @Override
    public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
        if (r.nextInt(3) == 0)
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5 + (r.nextDouble() - 0.5) * 0.3, pos.getY() + 0.45, pos.getZ() + 0.5 + (r.nextDouble() - 0.5) * 0.3, 0, 0.01, 0);
    }
}
