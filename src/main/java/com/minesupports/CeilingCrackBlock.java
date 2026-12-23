package com.minesupports;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CeilingCrackBlock extends Block {
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 1, 3);
    private static final int LIFE = 40;

    public CeilingCrackBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STAGE, 1));
    }

    private static Block self() {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(MineSupports.ID, "ceiling_crack"));
    }

    public static void show(ServerLevel level, BlockPos ceiling, int stage) {
        BlockPos pos = ceiling.below();
        BlockState current = level.getBlockState(pos);
        Block crack = self();
        if (!current.isAir() && !current.is(crack)) return;
        BlockState next = crack.defaultBlockState().setValue(STAGE, stage);
        if (current != next) level.setBlock(pos, next, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    public static void clear(ServerLevel level, BlockPos ceiling) {
        BlockPos pos = ceiling.below();
        if (level.getBlockState(pos).is(self())) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide) level.scheduleTick(pos, this, LIFE);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (Mining.pending(level, pos.above())) level.scheduleTick(pos, this, LIFE);
        else level.removeBlock(pos, false);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.UP && neighbor.canBeReplaced() ? Blocks.AIR.defaultBlockState() : state;
    }
}
