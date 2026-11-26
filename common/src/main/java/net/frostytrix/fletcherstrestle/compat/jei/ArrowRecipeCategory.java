package net.frostytrix.fletcherstrestle.compat.jei;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IIngredientAcceptor;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.component.ArrowAssembly;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.frostytrix.fletcherstrestle.material.ArrowFletchingDef;
import net.frostytrix.fletcherstrestle.material.ArrowShaftDef;
import net.frostytrix.fletcherstrestle.material.MaterialResolver;
import net.frostytrix.fletcherstrestle.material.Materials;
import net.frostytrix.fletcherstrestle.material.ModMaterialRegistries;
import net.frostytrix.fletcherstrestle.material.builtin.BuiltinArrowFletchings;
import net.frostytrix.fletcherstrestle.material.builtin.BuiltinArrowShafts;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.Objects;
import java.util.Optional;

/**
 * The Fletching Table's arrow tab: one page per arrow head, showing the item that makes it.
 *
 * <p>The shaft and fletching slots show a plain oak shaft and a feather until you look something up:
 * looking up an arrow fills them with that arrow's own parts, and looking up a shaft or fletching item
 * puts it in its slot. Every shaft and fletching item is listed with each page, out of sight, so looking
 * one up finds every head it can go with.</p>
 */
public class ArrowRecipeCategory implements IRecipeCategory<ArrowJeiRecipe> {
    public static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "modular_arrow_assembly");
    public static final ResourceLocation ARROW_TEXTURE = ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "textures/gui/fletching_table_arrow.png");

    public static final RecipeType<ArrowJeiRecipe> ARROW_TYPE = new RecipeType<>(UID, ArrowJeiRecipe.class);

    /** The table makes four arrows at a time. */
    private static final int ARROWS_MADE = 4;
    /** Where the head's name goes: right of the head slot, up to the page's edge. */
    private static final int NAME_X = 78;
    private static final int NAME_Y = 12;
    private static final int WIDTH = 150;

    private final IDrawable background;
    private final IDrawable icon;

    public ArrowRecipeCategory(IGuiHelper helper) {
        // Same 150x60 slice, from the Arrow tab texture.
        this.background = helper.createDrawable(ARROW_TEXTURE, 10, 10, WIDTH, 60);
        this.icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(Items.FLETCHING_TABLE));
    }

    @Override
    public RecipeType<ArrowJeiRecipe> getRecipeType() {
        return ARROW_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.fletcherstrestle.arrow_fletching");
    }

    @Override
    public IDrawable getBackground() {
        return this.background;
    }

    @Override
    public IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ArrowJeiRecipe recipe, IFocusGroup focuses) {
        var access = Objects.requireNonNull(Minecraft.getInstance().level).registryAccess();
        Registry<ArrowShaftDef> shafts = access.registryOrThrow(ModMaterialRegistries.ARROW_SHAFT);
        Registry<ArrowFletchingDef> fletchings = access.registryOrThrow(ModMaterialRegistries.ARROW_FLETCHING);

        ResourceLocation shaft = BuiltinArrowShafts.OAK.location();
        ResourceLocation fletching = BuiltinArrowFletchings.FEATHER.location();

        // An arrow looked up for its recipe: show its own shaft and fletching.
        ArrowAssembly lookedUp = focuses.getItemStackFocuses(RecipeIngredientRole.OUTPUT)
                .map(focus -> focus.getTypedValue().getIngredient().get(ModDataComponents.ARROW_ASSEMBLY.get()))
                .filter(Objects::nonNull)
                .findFirst().orElse(null);
        if (lookedUp != null) {
            shaft = MaterialResolver.resolveArrowShaftById(lookedUp.shaft()).map(h -> h.key().location()).orElse(shaft);
            fletching = MaterialResolver.resolveArrowFletchingById(lookedUp.fletching()).map(h -> h.key().location()).orElse(fletching);
        }
        // A shaft or fletching item looked up for its uses goes in its slot. The head's own item
        // stays a head (flint makes a head and a fletching).
        for (IFocus<ItemStack> focus : focuses.getItemStackFocuses(RecipeIngredientRole.INPUT).toList()) {
            ItemStack stack = focus.getTypedValue().getIngredient();
            if (recipe.ingredient().test(stack)) continue;
            shaft = MaterialResolver.resolveArrowShaft(access, stack).map(h -> h.key().location()).orElse(shaft);
            fletching = MaterialResolver.resolveArrowFletching(access, stack).map(h -> h.key().location()).orElse(fletching);
        }

        builder.addSlot(RecipeIngredientRole.INPUT, 56, 7)
                .addIngredients(recipe.ingredient())
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(part("gui.fletcherstrestle.head",
                        Materials.arrowHeadName(recipe.head().toString()))));
        builder.addSlot(RecipeIngredientRole.INPUT, 38, 25)
                .addIngredients(Optional.ofNullable(shafts.get(shaft)).map(ArrowShaftDef::ingredient).orElse(Ingredient.EMPTY))
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(part("gui.fletcherstrestle.shaft",
                        Materials.arrowShaftName(view.getDisplayedItemStack().map(this::shaftOf).orElse("")))));
        builder.addSlot(RecipeIngredientRole.INPUT, 20, 43)
                .addIngredients(Optional.ofNullable(fletchings.get(fletching)).map(ArrowFletchingDef::ingredient).orElse(Ingredient.EMPTY))
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(part("gui.fletcherstrestle.fletching",
                        Materials.arrowFletchingName(view.getDisplayedItemStack().map(this::fletchingOf).orElse("")))));
        builder.addSlot(RecipeIngredientRole.OUTPUT, 114, 25)
                .addItemStack(arrow(recipe.head(), shaft, fletching));

        // Any shaft and any fletching make this head's arrow, so each is listed with the page.
        IIngredientAcceptor<?> others = builder.addInvisibleIngredients(RecipeIngredientRole.INPUT);
        shafts.holders().map(Holder.Reference::value).forEach(def -> others.addIngredients(def.ingredient()));
        fletchings.holders().map(Holder.Reference::value).forEach(def -> others.addIngredients(def.ingredient()));
    }

    @Override
    public void draw(ArrowJeiRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        // The head's name beside its slot, shrunk if it would run off the page.
        Font font = Minecraft.getInstance().font;
        Component name = Materials.arrowHeadName(recipe.head().toString());
        float scale = Math.min(1.0f, (WIDTH - NAME_X) / (float) Math.max(1, font.width(name)));
        graphics.pose().pushPose();
        graphics.pose().translate(NAME_X, NAME_Y - font.lineHeight * scale / 2.0f + 1.0f, 0.0f);
        graphics.pose().scale(scale, scale, 1.0f);
        graphics.drawString(font, name, 0, 0, 0xFF404040, false);
        graphics.pose().popPose();
    }

    /** The arrow this page makes, as the table hands it out. */
    static ItemStack arrow(ResourceLocation head, ResourceLocation shaft, ResourceLocation fletching) {
        ItemStack arrow = new ItemStack(ModItems.MODULAR_ARROW.get(), ARROWS_MADE);
        arrow.set(ModDataComponents.ARROW_ASSEMBLY.get(),
                new ArrowAssembly(head.toString(), shaft.toString(), fletching.toString()));
        return arrow;
    }

    private String shaftOf(ItemStack stack) {
        return MaterialResolver.resolveArrowShaft(stack).map(h -> h.key().location().toString()).orElse("");
    }

    private String fletchingOf(ItemStack stack) {
        return MaterialResolver.resolveArrowFletching(stack).map(h -> h.key().location().toString()).orElse("");
    }

    private static Component part(String labelKey, Component name) {
        return Component.translatable(labelKey).append(": ").append(name).withStyle(ChatFormatting.GOLD);
    }
}
