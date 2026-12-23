package com.minesupports;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class FacingBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public enum Kind { BRACE, PANEL, BRACKET, ARCH }

    private final Kind kind;

    public FacingBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        Direction facing = face.getAxis().isHorizontal() ? face.getOpposite() : context.getHorizontalDirection();
        if (kind == Kind.ARCH) facing = context.getHorizontalDirection();
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        if (kind == Kind.PANEL) return Shapes2.rotated(facing, 0, 0, 0, 2, 16, 16);
        if (kind == Kind.BRACKET) return Shapes2.rotated(facing, -4, 3, 6, 4, 13, 10);
        if (kind == Kind.BRACE) {
            return Shapes.or(Shapes2.rotated(facing, 0, 12, 6, 4, 16, 10), Shapes2.rotated(facing, 4, 14, 6, 8, 16, 10));
        }
        Direction side = facing.getAxis() == Direction.Axis.Z ? Direction.WEST : Direction.NORTH;
        VoxelShape shape = Shapes.empty();
        int[] bottoms = {0, 7, 11, 13, 13, 11, 7, 0};
        for (int i = 0; i < bottoms.length; i++) {
            shape = Shapes.or(shape, Shapes2.rotated(side, i * 2, bottoms[i], 0, i * 2 + 2, 16, 16));
        }
        return shape;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (kind != Kind.BRACKET) return;
        Direction facing = state.getValue(FACING);
        double x = pos.getX() + 0.5 + facing.getStepX() * 0.31;
        double z = pos.getZ() + 0.5 + facing.getStepZ() * 0.31;
        level.addParticle(ParticleTypes.FLAME, x, pos.getY() + 0.88, z, 0, 0, 0);
        level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 0.93, z, 0, 0, 0);
    }
}
