package net.frostytrix.fletcherstrestle.fabric.platform;

import com.mojang.serialization.Codec;
import net.frostytrix.fletcherstrestle.platform.DataMap;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/** Fabric has no data maps of its own; the mod's are read here. */
final class FabricDataMaps {
    private FabricDataMaps() {
    }

    static <R, T> DataMap<R, T> create(ResourceKey<Registry<R>> registry, ResourceLocation id, Codec<T> codec) {
        // Reading data/<ns>/data_maps/... on Fabric comes with the Fabric events work; until then nothing is mapped.
        return holder -> null;
    }
}
