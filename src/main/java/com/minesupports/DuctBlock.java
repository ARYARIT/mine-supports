package com.minesupports;

import net.minecraft.core.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;

import java.util.Map;

public class DuctBlock extends Block {
    private static final Map<Direction, BooleanProperty> SIDES = PipeBlock.PROPERTY_BY_DIRECTION;

    public DuctBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any();
        for (BooleanProperty side : SIDES.values()) state = state.setValue(side, false);
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        PipeBlock.PROPERTY_BY_DIRECTION.values().forEach(builder::add);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Direction d : Direction.values()) {
            state = state.setValue(SIDES.get(d), context.getLevel().getBlockState(context.getClickedPos().relative(d)).is(this));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return state.setValue(SIDES.get(direction), neighbor.is(this));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = box(4, 4, 4, 12, 12, 12);
        for (Direction d : Direction.values()) {
            if (!state.getValue(SIDES.get(d))) continue;
            shape = Shapes.or(shape, box(
                    4 + Math.min(0, d.getStepX()) * 4 + Math.max(0, d.getStepX()) * 8,
                    4 + Math.min(0, d.getStepY()) * 4 + Math.max(0, d.getStepY()) * 8,
                    4 + Math.min(0, d.getStepZ()) * 4 + Math.max(0, d.getStepZ()) * 8,
                    12 + Math.min(0, d.getStepX()) * 8 + Math.max(0, d.getStepX()) * 4,
                    12 + Math.min(0, d.getStepY()) * 8 + Math.max(0, d.getStepY()) * 4,
                    12 + Math.min(0, d.getStepZ()) * 8 + Math.max(0, d.getStepZ()) * 4));
        }
        return shape;
    }
}
