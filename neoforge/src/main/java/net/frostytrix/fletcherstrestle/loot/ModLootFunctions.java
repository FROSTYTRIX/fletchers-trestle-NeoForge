package net.frostytrix.fletcherstrestle.loot;

import net.frostytrix.fletcherstrestle.registry.Registrar;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;

import java.util.function.Supplier;

/** Custom loot functions, usable from any loot table. */
public final class ModLootFunctions {
    private ModLootFunctions() {
    }

    public static final Registrar<LootItemFunctionType<?>> FUNCTIONS =
            Registrar.create(Registries.LOOT_FUNCTION_TYPE);

    public static final Supplier<LootItemFunctionType<RandomAssemblyFunction>> RANDOM_ASSEMBLY =
            FUNCTIONS.register("random_assembly", () -> new LootItemFunctionType<>(RandomAssemblyFunction.CODEC));

    public static void register() {
    }
}
