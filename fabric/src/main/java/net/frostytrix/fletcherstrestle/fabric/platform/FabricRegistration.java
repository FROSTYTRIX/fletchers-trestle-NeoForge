package net.frostytrix.fletcherstrestle.fabric.platform;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.fabricmc.fabric.api.event.registry.RegistryAttribute;
import net.frostytrix.fletcherstrestle.platform.RegistrationPlatform;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;

import java.util.function.Supplier;

/** Fabric registers straight away, while the mod initialises. */
public class FabricRegistration implements RegistrationPlatform {
    @Override
    @SuppressWarnings("unchecked")
    public <R, T extends R> void register(ResourceKey<? extends Registry<R>> registry, ResourceKey<R> key, Supplier<T> factory) {
        Registry<R> target = (Registry<R>) BuiltInRegistries.REGISTRY.get(registry.location());
        if (target == null) {
            throw new IllegalStateException("Registry " + registry.location() + " doesn't exist, for " + key);
        }
        Registry.register(target, key, factory.get());
    }

    @Override
    public <R> Registry<R> createRegistry(ResourceKey<Registry<R>> key) {
        return FabricRegistryBuilder.createSimple(key).attribute(RegistryAttribute.SYNCED).buildAndRegister();
    }

    @Override
    public <R> void datapackRegistry(ResourceKey<Registry<R>> key, Codec<R> codec, Codec<R> networkCodec) {
        DynamicRegistries.registerSynced(key, codec, networkCodec);
    }
}
