package com.minesupports;

import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public enum WoodType {
    OAK("oak", ItemTags.OAK_LOGS, Blocks.OAK_PLANKS, true),
    SPRUCE("spruce", ItemTags.SPRUCE_LOGS, Blocks.SPRUCE_PLANKS, true),
    BIRCH("birch", ItemTags.BIRCH_LOGS, Blocks.BIRCH_PLANKS, true),
    JUNGLE("jungle", ItemTags.JUNGLE_LOGS, Blocks.JUNGLE_PLANKS, true),
    ACACIA("acacia", ItemTags.ACACIA_LOGS, Blocks.ACACIA_PLANKS, true),
    DARK_OAK("dark_oak", ItemTags.DARK_OAK_LOGS, Blocks.DARK_OAK_PLANKS, true),
    MANGROVE("mangrove", ItemTags.MANGROVE_LOGS, Blocks.MANGROVE_PLANKS, true),
    CHERRY("cherry", ItemTags.CHERRY_LOGS, Blocks.CHERRY_PLANKS, true),
    CRIMSON("crimson", ItemTags.CRIMSON_STEMS, Blocks.CRIMSON_PLANKS, false),
    WARPED("warped", ItemTags.WARPED_STEMS, Blocks.WARPED_PLANKS, false);

    public final String id;
    public final TagKey<Item> logs;
    public final Block planks;
    public final boolean flammable;

    WoodType(String id, TagKey<Item> logs, Block planks, boolean flammable) {
        this.id = id;
        this.logs = logs;
        this.planks = planks;
        this.flammable = flammable;
    }
}
