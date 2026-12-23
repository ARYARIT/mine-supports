package com.minesupports;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public record Strength(int radius, int capacity) {
    private static final Strength NONE = new Strength(0, 0);
    private static final Map<Block, Strength> CACHE = new ConcurrentHashMap<>();

    public static Strength of(Block block) {
        return CACHE.computeIfAbsent(block, Strength::compute);
    }

    public boolean supports() {
        return capacity > 0;
    }

    private static Strength compute(Block block) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        String n = id.getPath();
        if (!id.getNamespace().equals(MineSupports.ID) || n.equals("rubble") || n.endsWith("_mark") || n.equals("ceiling_crack")) return NONE;
        if (n.endsWith("lamp") || n.equals("torch_bracket") || n.equals("duct")) return NONE;
        if (n.equals("steel_beam") || n.equals("steel_brace")) return new Strength(6, 800);
        if (n.endsWith("concrete_arch") || n.startsWith("concrete_")) return new Strength(6, 600);
        if (n.endsWith("concrete")) return new Strength(4, 500);
        if (n.startsWith("iron_")) return new Strength(5, 400);
        if (n.startsWith("stone_") || n.startsWith("brick_")) return new Strength(4, 250);
        if (n.startsWith("steel_")) return new Strength(5, 500);
        if (n.startsWith("hermo") || n.equals("hatch")) return new Strength(3, 500);
        if (n.endsWith("_support") || n.endsWith("_brace") || n.endsWith("_lining")) return new Strength(3, 100);
        if (n.equals("wall_bracket") || n.equals("anchor")) return new Strength(3, 150);
        if (n.startsWith("grate") || n.equals("floor_plate")) return new Strength(3, 200);
        return new Strength(2, 40);
    }
}
