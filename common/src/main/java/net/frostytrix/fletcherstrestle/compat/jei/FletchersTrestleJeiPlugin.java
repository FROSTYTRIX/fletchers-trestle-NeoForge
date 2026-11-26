package net.frostytrix.fletcherstrestle.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.runtime.IJeiRuntime;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.block.ModBlocks;
import net.frostytrix.fletcherstrestle.component.ArrowAssembly;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.frostytrix.fletcherstrestle.material.Materials;
import net.frostytrix.fletcherstrestle.material.ModMaterialRegistries;
import net.frostytrix.fletcherstrestle.material.builtin.BuiltinArrowHeads;
import net.frostytrix.fletcherstrestle.recipe.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.RecipeManager;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@JeiPlugin
public class FletchersTrestleJeiPlugin implements IModPlugin {
    private static IJeiRuntime runtime;

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }

    /** Opens JEI on one of the mod's recipe categories, by id path (the showcase director's {@code jei}). */
    public static void showCategory(String path) {
        if (runtime != null) {
            runtime.getRecipeManager().getRecipeType(FletcherTrestle.id(path))
                    .ifPresent(type -> runtime.getRecipesGui().showTypes(List.of(type)));
        }
    }

    /**
     * Opens JEI as pressing R over this stack does (the recipes that make it) or, with {@code uses},
     * as U does (the recipes it goes into): the showcase director's {@code jei recipe|uses <item>}.
     */
    public static void showRecipesFor(ItemStack stack, boolean uses) {
        if (runtime != null) {
            runtime.getRecipesGui().show(runtime.getJeiHelpers().getFocusFactory().createFocus(
                    uses ? mezz.jei.api.recipe.RecipeIngredientRole.INPUT : mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                    mezz.jei.api.constants.VanillaTypes.ITEM_STACK, stack));
        }
    }

    /**
     * Shows or hides JEI's ingredient list beside inventories, as its Ctrl+O does (the showcase
     * director's {@code jei list on|off}, for filming). JEI has no API for it, so this reaches its
     * internal toggle and does nothing if that ever moves.
     */
    public static void showIngredientList(boolean show) {
        try {
            Object state = Class.forName("mezz.jei.common.Internal").getMethod("getClientToggleState").invoke(null);
            boolean shown = (boolean) state.getClass().getMethod("isOverlayEnabled").invoke(state);
            if (shown != show) {
                state.getClass().getMethod("toggleOverlayEnabled").invoke(state);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            FletcherTrestle.LOGGER.warn("[showcase] couldn't switch JEI's ingredient list: {}", e.toString());
        }
    }

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        JeiFluids.bucket = registration.getJeiHelpers().getPlatformFluidHelper().bucketVolume();
        registration.addRecipeCategories(
                new FletchingRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new ArrowRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new SteamingRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new ShavingRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new DippingRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new CrossbowBenchRecipeCategory(registration.getJeiHelpers().getGuiHelper())
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        RecipeManager recipeManager = Minecraft.getInstance().level.getRecipeManager();

        List<ModularWeaponRecipe> bowRecipes = recipeManager.getAllRecipesFor(ModRecipes.MODULAR_WEAPON_TYPE.get())
                .stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).toList();
        registration.addRecipes(FletchingRecipeCategory.FLETCHING_TYPE, bowRecipes);

        registration.addRecipes(ArrowRecipeCategory.ARROW_TYPE, arrowPages());

        // Load Steaming Recipes
        List<SteamingRecipe> steamingRecipes = recipeManager.getAllRecipesFor(ModRecipes.STEAMING_TYPE.get())
                .stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).toList();
        registration.addRecipes(SteamingRecipeCategory.STEAMING_TYPE, steamingRecipes);

        // Load Shaving Recipes
        List<ShavingHorseRecipe> shavingRecipes = recipeManager.getAllRecipesFor(ModRecipes.SHAVING_TYPE.get())
                .stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).toList();
        registration.addRecipes(ShavingRecipeCategory.SHAVING_TYPE, shavingRecipes);

        // --- LOAD DIPPING RECIPES (AVEC ÉCLATEMENT DYNAMIQUE) ---
        List<DippingRecipe> dippingRecipes = new ArrayList<>();
        for (var holder : recipeManager.getAllRecipesFor(ModRecipes.DIPPING_TYPE.get())) {
            DippingRecipe recipe = holder.value();

            // Generic potion-arrow recipes (no required_potion, output is the
            // generic "any tipped arrow / any modular potion arrow"): explode
            // into one synthetic recipe per vanilla potion so JEI indexes them
            // by their final item: searching "Jump Boost Arrow" finds the
            // jump-boost-specific variant.
            boolean isGenericTipped = recipe.requiredPotion().isEmpty() && recipe.output().is(Items.TIPPED_ARROW);
            boolean isGenericModular = recipe.requiredPotion().isEmpty() && recipe.output().is(ModItems.MODULAR_ARROW.get());

            if (isGenericTipped || isGenericModular) {
                BuiltInRegistries.POTION.holders().forEach(potionHolder -> {
                    String potionId = BuiltInRegistries.POTION.getKey(potionHolder.value()).toString();
                    if (potionId.equals("minecraft:empty") || potionId.equals("minecraft:water")) return;

                    ItemStack specificArrow = recipe.output().copy();
                    specificArrow.set(DataComponents.POTION_CONTENTS,
                            new net.minecraft.world.item.alchemy.PotionContents(potionHolder));
                    // For modular arrows, set a sample assembly so the model
                    // renders the head as a glass vial (otherwise JEI shows
                    // an "unfinished" arrow icon).
                    if (isGenericModular) {
                        specificArrow.set(ModDataComponents.ARROW_ASSEMBLY.get(),
                                new ArrowAssembly("glass_vial", "oak", "feather"));
                    }

                    dippingRecipes.add(new DippingRecipe(
                            recipe.inputItem(),
                            recipe.inputCount(),
                            java.util.Optional.of(potionId),
                            recipe.fluidAmount(),
                            specificArrow
                    ));
                });
            } else {
                // Recipes with a specific required_potion (e.g. golden apple
                // dipping for some custom effect) pass through unchanged.
                dippingRecipes.add(recipe);
            }
        }
        registration.addRecipes(DippingRecipeCategory.DIPPING_TYPE, dippingRecipes);

        // Crossbow Bench: bow + trigger -> crossbow, and one entry per
        // attachment def (crossbow + attachment -> attached crossbow).
        registration.addRecipes(CrossbowBenchRecipeCategory.TYPE, buildCrossbowBenchRecipes());
    }

    /** One arrow page per head the table can fit: the plain flint arrow first, the rest by name. */
    private static List<ArrowJeiRecipe> arrowPages() {
        var heads = Minecraft.getInstance().level.registryAccess().registryOrThrow(ModMaterialRegistries.ARROW_HEAD);
        ResourceLocation flint = BuiltinArrowHeads.FLINT.location();
        return heads.entrySet().stream()
                .filter(entry -> !entry.getValue().ingredient().isEmpty())
                .map(entry -> new ArrowJeiRecipe(entry.getKey().location(), entry.getValue().ingredient()))
                .sorted(Comparator.comparing((ArrowJeiRecipe page) -> !page.head().equals(flint))
                        .thenComparing(page -> Materials.arrowHeadName(page.head().toString()).getString()))
                .toList();
    }

    /**
     * Tells modular arrows apart by head and potion, so looking up an arrow finds the page for its
     * head, and a vial arrow its own dipping. The shaft and fletching are left out: any of them goes
     * with any head, and the arrow page fills them in from the arrow looked up.
     */
    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(ModItems.MODULAR_ARROW.get(), new ISubtypeInterpreter<>() {
            @Override
            public @Nullable Object getSubtypeData(ItemStack stack, UidContext context) {
                ArrowAssembly assembly = stack.get(ModDataComponents.ARROW_ASSEMBLY.get());
                PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
                if (assembly == null && potion == null) return null;
                return new ArrowSubtype(assembly == null ? "" : headId(assembly.head()),
                        potion == null ? "" : potion.potion().map(Holder::getRegisteredName).orElse(""),
                        potion == null ? List.of() : potion.customEffects());
            }

            @Override
            @SuppressWarnings("removal")
            public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                Object data = getSubtypeData(stack, context);
                return data == null ? "" : data.toString();
            }
        });
    }

    private record ArrowSubtype(String head, String potion, List<MobEffectInstance> customEffects) {
    }

    /** A stored head id in one form: arrows from commands say "broadhead", the table "fletcherstrestle:broadhead". */
    private static String headId(String stored) {
        int colon = stored.indexOf(':');
        String namespace = colon >= 0 ? stored.substring(0, colon) : FletcherTrestle.MOD_ID;
        return namespace + ":" + Materials.normaliseId(stored);
    }

    private static List<CrossbowBenchJeiRecipe> buildCrossbowBenchRecipes() {
        List<CrossbowBenchJeiRecipe> recipes = new ArrayList<>();
        var assembly = new net.frostytrix.fletcherstrestle.component.BowAssembly("oak", "wood", "flax", 1.0f);

        ItemStack sampleBow = new ItemStack(ModItems.MODULAR_BOW.get());
        sampleBow.set(ModDataComponents.BOW_ASSEMBLY.get(), assembly);
        ItemStack sampleCrossbow = new ItemStack(ModItems.MODULAR_CROSSBOW.get());
        sampleCrossbow.set(ModDataComponents.BOW_ASSEMBLY.get(), assembly);

        // Assembly: bow + mechanical trigger -> crossbow.
        recipes.add(new CrossbowBenchJeiRecipe(
                List.of(sampleBow, new ItemStack(ModItems.MECHANICAL_TRIGGER.get())),
                sampleCrossbow.copy()));

        // One entry per attachment def in the datapack registry.
        var registry = Minecraft.getInstance().level.registryAccess()
                .registryOrThrow(net.frostytrix.fletcherstrestle.attachment.ModCrossbowAttachments.CROSSBOW_ATTACHMENT);
        for (var entry : registry.entrySet()) {
            ItemStack[] items = entry.getValue().ingredient().getItems();
            if (items.length == 0) continue;
            ItemStack attached = sampleCrossbow.copy();
            net.frostytrix.fletcherstrestle.item.custom.ModularCrossbowItem.fitAttachment(attached, entry.getKey().location(), entry.getValue());
            recipes.add(new CrossbowBenchJeiRecipe(
                    List.of(sampleCrossbow.copy(), items[0].copy()),
                    attached));
        }
        return recipes;
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(Items.FLETCHING_TABLE), FletchingRecipeCategory.FLETCHING_TYPE);
        registration.addRecipeCatalyst(new ItemStack(Items.FLETCHING_TABLE), ArrowRecipeCategory.ARROW_TYPE);

        // Steam Box Catalyst
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.STEAM_BOX.get()), SteamingRecipeCategory.STEAMING_TYPE);

        // Shaving Horse Catalysts
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SHAVING_HORSE.get()), ShavingRecipeCategory.SHAVING_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.DRAWKNIFE.get()), ShavingRecipeCategory.SHAVING_TYPE);

        // Dipping Vat Catalyst
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.DIPPING_VAT.get()), DippingRecipeCategory.DIPPING_TYPE);

        // Crossbow Bench Catalyst
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CROSSBOW_BENCH.get()), CrossbowBenchRecipeCategory.TYPE);
    }
}