package com.minesupports;

import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;

public final class Doors {
    public static class Door extends DoorBlock {
        public Door(BlockBehaviour.Properties properties) {
            super(BlockSetType.COPPER, properties);
        }
    }

    public static class Hatch extends TrapDoorBlock {
        public Hatch(BlockBehaviour.Properties properties) {
            super(BlockSetType.COPPER, properties);
        }
    }
}
