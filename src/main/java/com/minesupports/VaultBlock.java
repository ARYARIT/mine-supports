package com.minesupports;

import net.minecraft.core.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import java.util.*;

public class VaultBlock extends Block {
    public enum Profile { ARCH, HALF, CORNER_IN, CORNER_OUT, SLOPE }

    public enum Part implements StringRepresentable {
        SINGLE, LEFT, MIDDLE, RIGHT;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Style implements StringRepresentable {
        ROUND(new int[]{0, 7, 11, 13, 13, 11, 7, 0}, new int[]{0, 5, 8, 10, 11, 12, 13, 13}),
        POINTED(new int[]{0, 5, 10, 14, 14, 10, 5, 0}, new int[]{0, 3, 6, 8, 10, 12, 13, 14}),
        SLANT(new int[]{0, 4, 8, 12, 12, 8, 4, 0}, new int[]{0, 2, 4, 6, 8, 10, 12, 14}),
        FLAT(new int[]{0, 11, 13, 13, 13, 13, 11, 0}, new int[]{0, 8, 12, 13, 13, 13, 13, 13});

        private final int[] single;
        private final int[] quarter;

        Style(int[] single, int[] quarter) {
            this.single = single;
            this.quarter = quarter;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Tier implements StringRepresentable {
        NONE, LEG, CROWN;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    public static final EnumProperty<Style> STYLE = EnumProperty.create("style", Style.class);
    public static final EnumProperty<Tier> TIER = EnumProperty.create("tier", Tier.class);

    private final Profile profile;
    private final Map<BlockState, VoxelShape> shapes = new java.util.concurrent.ConcurrentHashMap<>();

    public VaultBlock(Properties properties, Profile profile) {
        super(properties);
        this.profile = profile;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HALF, Half.TOP)
                .setValue(PART, Part.SINGLE).setValue(STYLE, Style.ROUND).setValue(TIER, Tier.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, PART, STYLE, TIER);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        double y = context.getClickLocation().y - context.getClickedPos().getY();
        boolean bottom = face == Direction.UP || face != Direction.DOWN && y < 0.5;
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection())
                .setValue(HALF, bottom ? Half.BOTTOM : Half.TOP);
        for (BlockPos other : neighbors(state, pos)) {
            BlockState near = level.getBlockState(other);
            if (!same(state, near)) continue;
            state = state.setValue(STYLE, near.getValue(STYLE));
            break;
        }
        return connect(state, level, pos);
    }

    private List<BlockPos> neighbors(BlockState state, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        return List.of(pos.relative(facing.getCounterClockWise()), pos.relative(facing.getClockWise()), pos.above(), pos.below());
    }

    private BlockState connect(BlockState state, BlockGetter level, BlockPos pos) {
        if (profile != Profile.ARCH) return state;
        Direction facing = state.getValue(FACING);
        boolean left = same(state, level.getBlockState(pos.relative(facing.getCounterClockWise())));
        boolean right = same(state, level.getBlockState(pos.relative(facing.getClockWise())));
        boolean top = state.getValue(HALF) == Half.TOP;
        boolean outer = same(state, level.getBlockState(top ? pos.above() : pos.below()));
        boolean inner = same(state, level.getBlockState(top ? pos.below() : pos.above()));
        Part part = left && right ? Part.MIDDLE : left ? Part.RIGHT : right ? Part.LEFT : Part.SINGLE;
        Tier tier = outer ? Tier.LEG : inner ? Tier.CROWN : Tier.NONE;
        return state.setValue(PART, part).setValue(TIER, tier);
    }

    private boolean same(BlockState state, BlockState other) {
        return other.is(this) && other.getValue(FACING) == state.getValue(FACING) && other.getValue(HALF) == state.getValue(HALF);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return connect(state, level, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (profile != Profile.ARCH || !player.mayBuild()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            Style next = Style.values()[(state.getValue(STYLE).ordinal() + 1) % Style.values().length];
            Set<BlockPos> found = new LinkedHashSet<>();
            Deque<BlockPos> queue = new ArrayDeque<>(List.of(pos));
            while (!queue.isEmpty() && found.size() < 64) {
                BlockPos current = queue.poll();
                if (!same(state, level.getBlockState(current)) || !level.mayInteract(player, current) || !found.add(current)) continue;
                queue.addAll(neighbors(state, current));
            }
            for (BlockPos target : found) {
                level.setBlock(target, level.getBlockState(target).setValue(STYLE, next), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private int bottom(BlockState state, int x, int z) {
        int[] quarter = Style.ROUND.quarter;
        return switch (profile) {
            case ARCH -> {
                Style style = state.getValue(STYLE);
                int height = switch (state.getValue(PART)) {
                    case SINGLE -> style.single[x];
                    case LEFT -> style.quarter[x];
                    case RIGHT -> style.quarter[7 - x];
                    case MIDDLE -> style.quarter[7];
                };
                yield switch (state.getValue(TIER)) {
                    case NONE -> height;
                    case LEG -> Math.min(15, height * 2);
                    case CROWN -> Math.max(0, height * 2 - 16);
                };
            }
            case HALF -> quarter[x];
            case SLOPE -> x * 2;
            case CORNER_IN -> Math.min(quarter[x], quarter[z]);
            case CORNER_OUT -> Math.max(quarter[x], quarter[z]);
        };
    }
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.computeIfAbsent(state, this::build);
    }

    private VoxelShape build(BlockState state) {
        Direction side = state.getValue(FACING).getCounterClockWise();
        boolean flip = state.getValue(HALF) == Half.BOTTOM;
        VoxelShape shape = Shapes.empty();
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                int b = bottom(state, x, z);
                shape = Shapes.or(shape, flip
                        ? Shapes2.rotated(side, x * 2, 0, 14 - z * 2, x * 2 + 2, 16 - b, 16 - z * 2)
                        : Shapes2.rotated(side, x * 2, b, z * 2, x * 2 + 2, 16, z * 2 + 2));
            }
        }
        return shape.optimize();
    }
}
