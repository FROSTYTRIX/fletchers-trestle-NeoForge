package net.frostytrix.fletcherstrestle.compat.jei;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;

/** One page of JEI's arrow category: an arrow head and the item that makes it. */
public record ArrowJeiRecipe(ResourceLocation head, Ingredient ingredient) {
}
