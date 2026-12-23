package com.minesupports;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public class SupportRecipe extends CustomRecipe {
    private static final int RESULT_COUNT = 4;

    public SupportRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !find(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return find(input);
    }

    private ItemStack find(CraftingInput input) {
        if (input.width() != 2 || input.height() != 2) return ItemStack.EMPTY;
        if (!input.getItem(0, 0).is(ItemTags.AXES) || !input.getItem(1, 1).isEmpty()) return ItemStack.EMPTY;
        ItemStack right = input.getItem(1, 0);
        ItemStack bottom = input.getItem(0, 1);
        for (WoodType wood : WoodType.values()) {
            if (right.is(wood.logs) && bottom.is(wood.logs)) {
                return new ItemStack(MineSupports.SUPPORTS.get(wood.ordinal()).get(), RESULT_COUNT);
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (!stack.is(ItemTags.AXES)) continue;
            ItemStack axe = stack.copyWithCount(1);
            if (axe.isDamageableItem()) {
                axe.setDamageValue(axe.getDamageValue() + 1);
                if (axe.getDamageValue() >= axe.getMaxDamage()) continue;
            }
            remaining.set(i, axe);
        }
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 2 && height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return MineSupports.SUPPORT_RECIPE.get();
    }
}
