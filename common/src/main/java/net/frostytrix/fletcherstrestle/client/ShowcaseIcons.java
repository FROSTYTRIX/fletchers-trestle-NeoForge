package net.frostytrix.fletcherstrestle.client;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Item renders for video graphics (the showcase director's {@code icons}): items drawn large on a flat
 * magenta key, one per square cell in rows from the top left, ready for a screenshot that a script cuts up.
 */
public class ShowcaseIcons extends Screen {
    /** The key colour behind the items: no item uses it. */
    public static final int KEY = 0xFFFF00FF;

    private final List<ItemStack> stacks;
    private final int cell;

    private ShowcaseIcons(List<ItemStack> stacks, int cell) {
        super(Component.empty());
        this.stacks = stacks;
        this.cell = cell;
    }

    /** {@code items} are /give-style item strings (components allowed) separated by "|". */
    public static ShowcaseIcons of(Minecraft minecraft, String items, int cell) {
        ItemArgument parser = ItemArgument.item(CommandBuildContext.simple(minecraft.level.registryAccess(),
                minecraft.level.enabledFeatures()));
        List<ItemStack> stacks = new ArrayList<>();
        for (String item : items.split("\\|")) {
            try {
                stacks.add(parser.parse(new StringReader(item.trim())).createItemStack(1, false));
            } catch (CommandSyntaxException e) {
                FletcherTrestle.LOGGER.warn("[showcase] can't draw {}: {}", item.trim(), e.getMessage());
                stacks.add(ItemStack.EMPTY);
            }
        }
        return new ShowcaseIcons(stacks, cell);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, KEY);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        int columns = Math.max(1, width / cell);
        float scale = cell / 16.0F;
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            if (stack.isEmpty()) continue;
            graphics.pose().pushPose();
            graphics.pose().translate((i % columns) * cell, (i / columns) * cell, 0.0F);
            graphics.pose().scale(scale, scale, scale);
            graphics.renderItem(stack, 0, 0);
            graphics.pose().popPose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
