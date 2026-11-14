package net.frostytrix.fletcherstrestle.gametest;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.component.ArrowAssembly;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.entity.ModEntities;
import net.frostytrix.fletcherstrestle.entity.custom.ModularArrowEntity;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Modular arrows keep their parts through a save and a load (a stuck arrow when the world is reopened). */
@GameTestHolder(FletcherTrestle.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArrowGameTests {
    private ArrowGameTests() {
    }

    @GameTest(template = "range_test")
    public static void partsSurviveReload(GameTestHelper helper) {
        ArrowAssembly parts = new ArrowAssembly("antler", "birch", "brown_feather");
        ItemStack ammo = new ItemStack(ModItems.MODULAR_ARROW.get());
        ammo.set(ModDataComponents.ARROW_ASSEMBLY.get(), parts);
        BlockPos at = helper.absolutePos(new BlockPos(3, 2, 3));
        ModularArrowEntity fired = new ModularArrowEntity(helper.getLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5,
                ammo, null);
        CompoundTag saved = new CompoundTag();
        fired.saveWithoutId(saved);

        ModularArrowEntity loaded = ModEntities.MODULAR_ARROW.get().create(helper.getLevel());
        helper.assertTrue(loaded != null, "couldn't create an arrow");
        loaded.load(saved);
        helper.assertTrue(parts.equals(loaded.getAssembly()), "the loaded arrow is " + loaded.getAssembly());
        helper.assertTrue(parts.equals(loaded.getSyncedItemStack().get(ModDataComponents.ARROW_ASSEMBLY.get())),
                "the loaded arrow shows as " + loaded.getSyncedItemStack());
        helper.succeed();
    }
}
