package net.frostytrix.fletcherstrestle.platform;

import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

import java.util.function.Supplier;

/** How each loader registers things: NeoForge through its registry events, Fabric straight away. */
public interface RegistrationPlatform {
    /** Puts an entry in a registry. */
    <R, T extends R> void register(ResourceKey<? extends Registry<R>> registry, ResourceKey<R> key, Supplier<T> factory);

    /** A new registry of the mod's own, synced to clients. */
    <R> Registry<R> createRegistry(ResourceKey<Registry<R>> key);

    /** A registry filled from datapacks ({@code data/<namespace>/<registry path>/}), synced to clients. */
    <R> void datapackRegistry(ResourceKey<Registry<R>> key, Codec<R> codec, Codec<R> networkCodec);
}
