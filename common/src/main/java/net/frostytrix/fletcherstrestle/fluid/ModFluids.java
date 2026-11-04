package net.frostytrix.fletcherstrestle.fluid;

import net.frostytrix.fletcherstrestle.platform.Services;
import net.frostytrix.fletcherstrestle.registry.Registrar;
import net.frostytrix.fletcherstrestle.registry.RegistryEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;

public class ModFluids {
    public static final Registrar<Fluid> FLUIDS = Registrar.create(Registries.FLUID);

    // Source fluid (the static one held in the tank).
    public static final RegistryEntry<Fluid, FlowingFluid> LIQUID_POTION_SOURCE = FLUIDS.register("liquid_potion",
            () -> Services.STORAGE.potionFluid(true));

    // Flowing fluid (both loaders want one, though this one never flows).
    public static final RegistryEntry<Fluid, FlowingFluid> LIQUID_POTION_FLOWING = FLUIDS.register("flowing_liquid_potion",
            () -> Services.STORAGE.potionFluid(false));

    public static void register() {
    }
}
