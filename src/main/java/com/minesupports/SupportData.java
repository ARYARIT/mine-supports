package com.minesupports;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Map;

public class SupportData extends SavedData {
    public final Map<BlockPos, Integer> health = new LinkedHashMap<>();

    public static SupportData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(SupportData::new, SupportData::load), "minesupports");
    }

    private static SupportData load(CompoundTag tag, HolderLookup.Provider registries) {
        SupportData data = new SupportData();
        long[] positions = tag.getLongArray("positions");
        int[] values = tag.getIntArray("values");
        for (int i = 0; i < Math.min(positions.length, values.length); i++) {
            data.health.put(BlockPos.of(positions[i]), values[i]);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray("positions", health.keySet().stream().mapToLong(BlockPos::asLong).toArray());
        tag.putIntArray("values", health.values().stream().mapToInt(Integer::intValue).toArray());
        return tag;
    }

    public void track(BlockPos pos, int capacity) {
        if (health.putIfAbsent(pos.immutable(), capacity) == null) setDirty();
    }
}
