package net.frostytrix.fletcherstrestle.platform;

import net.minecraft.core.Holder;
import org.jetbrains.annotations.Nullable;

/**
 * Values datapacks attach to registry entries, from
 * {@code data/<namespace>/data_maps/<registry>/<name>.json}: NeoForge's data maps, read the loader's way.
 */
@FunctionalInterface
public interface DataMap<R, T> {
    @Nullable
    T get(Holder<R> holder);
}
