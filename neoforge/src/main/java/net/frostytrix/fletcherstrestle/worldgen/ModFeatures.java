package net.frostytrix.fletcherstrestle.worldgen;

import net.frostytrix.fletcherstrestle.registry.Registrar;
import net.frostytrix.fletcherstrestle.registry.RegistryEntry;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class ModFeatures {
    public static final Registrar<Feature<?>> FEATURES =
            Registrar.create(Registries.FEATURE);

    public static final RegistryEntry<Feature<?>, EagleNestFeature> EAGLE_NEST =
            FEATURES.register("eagle_nest",
                    () -> new EagleNestFeature(NoneFeatureConfiguration.CODEC));

    public static void register() {
    }
}
