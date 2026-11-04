package net.frostytrix.fletcherstrestle.worldgen;

import net.frostytrix.fletcherstrestle.registry.Registrar;
import net.frostytrix.fletcherstrestle.registry.RegistryEntry;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;

public class ModStructureTypes {
    public static final Registrar<StructureType<?>> STRUCTURE_TYPES =
            Registrar.create(Registries.STRUCTURE_TYPE);

    /** A jigsaw structure that only generates on level, dry ground: see {@link LevelJigsawStructure}. */
    public static final RegistryEntry<StructureType<?>, StructureType<LevelJigsawStructure>> LEVEL_JIGSAW =
            STRUCTURE_TYPES.register("level_jigsaw", () -> () -> LevelJigsawStructure.CODEC);

    public static void register() {
    }
}
