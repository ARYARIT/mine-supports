package com.minesupports;

import net.minecraft.core.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;

import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.sounds.SoundSource;

public class BraceBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LINKED = BooleanProperty.create("linked");

    public BraceBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LINKED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LINKED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        Direction facing = face.getAxis().isHorizontal() ? face.getOpposite() : context.getHorizontalDirection();
        return link(defaultBlockState().setValue(FACING, facing), context.getLevel(), context.getClickedPos());
    }

    private BlockState link(BlockState state, BlockGetter level, BlockPos pos) {
        BlockPos side = pos.relative(state.getValue(FACING));
        boolean linked = level.getBlockState(side).getBlock() instanceof SupportBlock
                && level.getBlockState(pos.above()).getBlock() instanceof SupportBlock;
        return state.setValue(LINKED, linked);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return link(state, level, pos);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(asItem()) || player.isShiftKeyDown()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        Direction facing = state.getValue(FACING);
        BlockPos next = pos;
        for (int i = 0; i < 16 && level.getBlockState(next).is(this); i++) {
            next = next.relative(facing.getOpposite()).above();
        }
        if (!level.getBlockState(next).canBeReplaced() || !level.mayInteract(player, next) || !player.mayBuild()) {
            return ItemInteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            level.setBlockAndUpdate(next, link(defaultBlockState().setValue(FACING, facing), level, next));
            level.playSound(null, next, getSoundType(state, level, next, player).getPlaceSound(), SoundSource.BLOCKS, 1F, 0.8F);
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = Shapes.empty();
        for (int i = 0; i < 16; i += 4) {
            shape = Shapes.or(shape, Shapes2.rotated(state.getValue(FACING), i, i, 6, i + 4, i + 4, 10));
        }
        return shape;
    }
}
