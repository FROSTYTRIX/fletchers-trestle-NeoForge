package net.frostytrix.fletcherstrestle.recipe;

import com.mojang.serialization.MapCodec;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.item.custom.ModularQuiverItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;

/**
 * A shaped recipe that upgrades a quiver. The new quiver keeps everything the
 * old one carried (its arrows, enchantments, dye and name), the way the smithing
 * table keeps them on a netherite upgrade. Only the slot count is the new
 * quiver's own.
 *
 * <p>The JSON is a {@code minecraft:crafting_shaped} recipe with this type; the
 * first quiver in the grid is the one that is upgraded.</p>
 */
public class QuiverUpgradeRecipe extends ShapedRecipe {

    public QuiverUpgradeRecipe(String group, CraftingBookCategory category, ShapedRecipePattern pattern,
                               ItemStack result, boolean showNotification) {
        super(group, category, pattern, result, showNotification);
    }

    /** The same recipe, upgrading instead of replacing. */
    public static QuiverUpgradeRecipe of(ShapedRecipe recipe) {
        return new QuiverUpgradeRecipe(recipe.getGroup(), recipe.category(), recipe.pattern,
                recipe.getResultItem(null), recipe.showNotification());
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack result = super.assemble(input, registries);
        for (int i = 0; i < input.size(); i++) {
            ItemStack old = input.getItem(i);
            if (old.getItem() instanceof ModularQuiverItem) {
                ItemStack upgraded = old.transmuteCopy(result.getItem(), result.getCount());
                upgraded.applyComponents(result.getComponentsPatch());
                // Setting the new quiver's own count drops any count the old stack carried.
                upgraded.set(ModDataComponents.MAX_QUIVER_SLOTS.get(), result.get(ModDataComponents.MAX_QUIVER_SLOTS.get()));
                return upgraded;
            }
        }
        return result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.QUIVER_UPGRADE_SERIALIZER.get();
    }

    public static class Serializer implements RecipeSerializer<QuiverUpgradeRecipe> {
        private static final MapCodec<QuiverUpgradeRecipe> CODEC =
                ShapedRecipe.Serializer.CODEC.xmap(QuiverUpgradeRecipe::of, recipe -> recipe);
        private static final StreamCodec<RegistryFriendlyByteBuf, QuiverUpgradeRecipe> STREAM_CODEC =
                ShapedRecipe.Serializer.STREAM_CODEC.map(QuiverUpgradeRecipe::of, recipe -> recipe);

        @Override
        public MapCodec<QuiverUpgradeRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, QuiverUpgradeRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
