package net.frostytrix.fletcherstrestle.recipe;

import net.frostytrix.fletcherstrestle.fluid.LiquidStack;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

public record DippingRecipeInput(ItemStack item, LiquidStack fluid) implements RecipeInput {
    @Override
    public ItemStack getItem(int index) {
        return index == 0 ? item : ItemStack.EMPTY;
    }

    @Override
    public int size() {
        return 1;
    }
}