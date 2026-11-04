package net.frostytrix.fletcherstrestle.neoforge.platform;

import com.mojang.serialization.Codec;
import net.frostytrix.fletcherstrestle.platform.RegistrationPlatform;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** One DeferredRegister per registry, put on the mod's event bus the first time it's needed. */
public class NeoForgeRegistration implements RegistrationPlatform {
    private final Map<ResourceKey<?>, DeferredRegister<?>> registers = new HashMap<>();

    @Override
    public <R, T extends R> void register(ResourceKey<? extends Registry<R>> registry, ResourceKey<R> key, Supplier<T> factory) {
        deferred(registry, key.location().getNamespace()).register(key.location().getPath(), factory);
    }

    @Override
    public <R> Registry<R> createRegistry(ResourceKey<Registry<R>> key) {
        Registry<R> registry = new RegistryBuilder<>(key).sync(true).create();
        modBus(key.location().getNamespace()).addListener((NewRegistryEvent event) -> event.register(registry));
        return registry;
    }

    @Override
    public <R> void datapackRegistry(ResourceKey<Registry<R>> key, Codec<R> codec, Codec<R> networkCodec) {
        modBus(key.location().getNamespace()).addListener(
                (DataPackRegistryEvent.NewRegistry event) -> event.dataPackRegistry(key, codec, networkCodec));
    }

    private static IEventBus modBus(String namespace) {
        return ModList.get().getModContainerById(namespace).orElseThrow().getEventBus();
    }

    @SuppressWarnings("unchecked")
    private synchronized <R> DeferredRegister<R> deferred(ResourceKey<? extends Registry<R>> registry, String namespace) {
        return (DeferredRegister<R>) registers.computeIfAbsent(registry, k -> {
            DeferredRegister<R> created = DeferredRegister.create(registry, namespace);
            created.register(modBus(namespace));
            return created;
        });
    }
}
