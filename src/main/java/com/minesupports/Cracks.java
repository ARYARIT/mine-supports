package com.minesupports;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class Cracks {
    public static final int MAX_STAGE = 3;

    public static int stage(int health, int capacity) {
        if (health * 4 > capacity * 3) return 0;
        if (health * 2 > capacity) return 1;
        if (health * 4 > capacity) return 2;
        return MAX_STAGE;
    }

    public static int healthFor(int stage, int capacity) {
        return capacity * (4 - stage) / 4;
    }

    public static void show(ServerLevel level, BlockPos pos, int health, int capacity) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof SupportBlock)) return;
        int stage = stage(health, capacity);
        BlockState next = state.setValue(SupportBlock.CRACK, stage);
        if (stage > 0 && state.getValue(SupportBlock.CRACK) == 0) {
            next = next.setValue(SupportBlock.SPOT, SupportBlock.randomSpot(state, level.random));
        }
        if (next != state) level.setBlock(pos, next, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private Cracks() {
    }
}
