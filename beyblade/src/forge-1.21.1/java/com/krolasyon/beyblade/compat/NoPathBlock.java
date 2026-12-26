package com.krolasyon.beyblade.compat;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.pathfinder.PathComputationType;

public class NoPathBlock extends Block {
    public NoPathBlock(Properties p) {
        super(p);
    }

    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
