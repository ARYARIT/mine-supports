package com.minesupports;

import net.minecraft.core.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;

public class LampCageBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    public LampCageBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case UP -> box(4, 0, 4, 12, 7, 12);
            case DOWN -> box(4, 9, 4, 12, 16, 12);
            case NORTH -> box(4, 4, 9, 12, 12, 16);
            case SOUTH -> box(4, 4, 0, 12, 12, 7);
            case WEST -> box(9, 4, 4, 16, 12, 12);
            case EAST -> box(0, 4, 4, 7, 12, 12);
        };
    }
}
