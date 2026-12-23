package com.minesupports;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SupportBlock extends Block {
    public enum Spot implements StringRepresentable {
        LOW, HIGH, NORTH, EAST, SOUTH, WEST;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final IntegerProperty CRACK = IntegerProperty.create("crack", 0, Cracks.MAX_STAGE);
    public static final EnumProperty<Spot> SPOT = EnumProperty.create("spot", Spot.class);
    public static final BooleanProperty POST = BooleanProperty.create("post");
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;

    private static final VoxelShape POST_SHAPE = box(4, 0, 4, 12, 16, 12);
    private static final VoxelShape JOINT_SHAPE = box(4, 8, 4, 12, 16, 12);

    private final boolean flammable;

    public SupportBlock(Properties properties, boolean flammable) {
        super(properties);
        this.flammable = flammable;
        registerDefaultState(stateDefinition.any()
                .setValue(POST, true)
                .setValue(NORTH, false)
                .setValue(EAST, false)
                .setValue(SOUTH, false)
                .setValue(WEST, false)
                .setValue(CRACK, 0)
                .setValue(SPOT, Spot.HIGH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POST, NORTH, EAST, SOUTH, WEST, CRACK, SPOT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return connect(defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return connect(state, level, pos);
    }

    private BlockState connect(BlockState state, BlockGetter level, BlockPos pos) {
        boolean north = level.getBlockState(pos.north()).getBlock() instanceof SupportBlock;
        boolean east = level.getBlockState(pos.east()).getBlock() instanceof SupportBlock;
        boolean south = level.getBlockState(pos.south()).getBlock() instanceof SupportBlock;
        boolean west = level.getBlockState(pos.west()).getBlock() instanceof SupportBlock;
        BlockState below = level.getBlockState(pos.below());
        boolean standing = below.getBlock() instanceof SupportBlock
                ? below.getValue(POST)
                : below.isFaceSturdy(level, pos.below(), Direction.UP);
        boolean alone = !north && !east && !south && !west;
        BlockState next = state.setValue(NORTH, north)
                .setValue(EAST, east)
                .setValue(SOUTH, south)
                .setValue(WEST, west)
                .setValue(POST, standing || alone);
        return exists(next, next.getValue(SPOT)) ? next : next.setValue(SPOT, Spot.HIGH);
    }

    private static boolean exists(BlockState state, Spot spot) {
        return switch (spot) {
            case LOW -> state.getValue(POST);
            case HIGH -> true;
            case NORTH -> state.getValue(NORTH);
            case EAST -> state.getValue(EAST);
            case SOUTH -> state.getValue(SOUTH);
            case WEST -> state.getValue(WEST);
        };
    }

    public static Spot randomSpot(BlockState state, RandomSource random) {
        List<Spot> spots = new ArrayList<>();
        for (Spot spot : Spot.values()) {
            if (exists(state, spot)) spots.add(spot);
        }
        return spots.get(random.nextInt(spots.size()));
    }

    public static Spot aimedSpot(BlockState state, BlockPos pos, Vec3 hit) {
        double x = hit.x - pos.getX();
        double y = hit.y - pos.getY();
        double z = hit.z - pos.getZ();
        if (state.getValue(NORTH) && z < 0.249) return Spot.NORTH;
        if (state.getValue(SOUTH) && z > 0.751) return Spot.SOUTH;
        if (state.getValue(WEST) && x < 0.249) return Spot.WEST;
        if (state.getValue(EAST) && x > 0.751) return Spot.EAST;
        return !state.getValue(POST) || y >= 0.5 ? Spot.HIGH : Spot.LOW;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = state.getValue(POST) ? POST_SHAPE : JOINT_SHAPE;
        if (state.getValue(NORTH)) shape = Shapes.or(shape, box(4, 8, 0, 12, 16, 4));
        if (state.getValue(SOUTH)) shape = Shapes.or(shape, box(4, 8, 12, 12, 16, 16));
        if (state.getValue(WEST)) shape = Shapes.or(shape, box(0, 8, 4, 4, 16, 12));
        if (state.getValue(EAST)) shape = Shapes.or(shape, box(12, 8, 4, 16, 16, 12));
        return shape;
    }

    @Override
    public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return flammable;
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return flammable ? 20 : 0;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return flammable ? 5 : 0;
    }
}
