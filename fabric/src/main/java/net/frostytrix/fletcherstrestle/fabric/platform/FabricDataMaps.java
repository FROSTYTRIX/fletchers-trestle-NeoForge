package net.frostytrix.fletcherstrestle.fabric.platform;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.platform.DataMap;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import org.jetbrains.annotations.Nullable;

import java.io.Reader;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * NeoForge's data maps, read on Fabric: {@code data/<namespace>/data_maps/<registry>/<name>.json}, every
 * pack's copy in order, keys by id or {@code #tag}, {@code "replace": true} starting over and
 * {@code "remove"} dropping keys. Tags are matched when a value is looked up.
 */
final class FabricDataMaps {
    private FabricDataMaps() {
    }

    static <R, T> DataMap<R, T> create(ResourceKey<Registry<R>> registry, ResourceLocation id, Codec<T> codec) {
        Loaded<R, T> map = new Loaded<>(registry, id, codec);
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(
                ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "data_map/" + id.getPath()),
                registries -> map.listener(registries.createSerializationContext(JsonOps.INSTANCE)));
        return map::get;
    }

    private static final class Loaded<R, T> {
        private final ResourceKey<Registry<R>> registry;
        private final ResourceLocation id;
        private final Codec<T> codec;
        private volatile Map<ResourceLocation, T> byId = Map.of();
        private volatile Map<TagKey<R>, T> byTag = Map.of();

        Loaded(ResourceKey<Registry<R>> registry, ResourceLocation id, Codec<T> codec) {
            this.registry = registry;
            this.id = id;
            this.codec = codec;
        }

        @Nullable
        T get(Holder<R> holder) {
            T value = holder.unwrapKey().map(key -> byId.get(key.location())).orElse(null);
            if (value != null) {
                return value;
            }
            for (Map.Entry<TagKey<R>, T> entry : byTag.entrySet()) {
                if (holder.is(entry.getKey())) {
                    return entry.getValue();
                }
            }
            return null;
        }

        SimpleSynchronousResourceReloadListener listener(DynamicOps<JsonElement> ops) {
            ResourceLocation file = ResourceLocation.fromNamespaceAndPath(id.getNamespace(),
                    "data_maps/" + registry.location().getPath() + "/" + id.getPath() + ".json");
            return new SimpleSynchronousResourceReloadListener() {
                @Override
                public ResourceLocation getFabricId() {
                    return ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "data_map/" + id.getPath());
                }

                @Override
                public void onResourceManagerReload(ResourceManager manager) {
                    Map<ResourceLocation, T> ids = new LinkedHashMap<>();
                    Map<TagKey<R>, T> tags = new LinkedHashMap<>();
                    for (Resource resource : manager.getResourceStack(file)) {
                        try (Reader reader = resource.openAsReader()) {
                            read(JsonParser.parseReader(reader).getAsJsonObject(), ops, ids, tags);
                        } catch (Exception e) {
                            FletcherTrestle.LOGGER.error("Couldn't read data map {} from {}", id, resource.sourcePackId(), e);
                        }
                    }
                    byId = ids;
                    byTag = tags;
                }
            };
        }

        private void read(JsonObject json, DynamicOps<JsonElement> ops, Map<ResourceLocation, T> ids, Map<TagKey<R>, T> tags) {
            if (json.has("replace") && json.get("replace").getAsBoolean()) {
                ids.clear();
                tags.clear();
            }
            if (json.has("values")) {
                for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("values").entrySet()) {
                    JsonElement raw = entry.getValue();
                    // A value may be wrapped as {"value": ..., "replace": ...}.
                    if (raw.isJsonObject() && raw.getAsJsonObject().has("value")) {
                        raw = raw.getAsJsonObject().get("value");
                    }
                    T value = codec.parse(ops, raw).getOrThrow(message -> new IllegalArgumentException(entry.getKey() + ": " + message));
                    put(entry.getKey(), value, ids, tags);
                }
            }
            if (json.has("remove")) {
                for (JsonElement key : json.getAsJsonArray("remove")) {
                    String name = key.getAsString();
                    if (name.startsWith("#")) {
                        tags.remove(TagKey.create(registry, ResourceLocation.parse(name.substring(1))));
                    } else {
                        ids.remove(ResourceLocation.parse(name));
                    }
                }
            }
        }

        private void put(String key, T value, Map<ResourceLocation, T> ids, Map<TagKey<R>, T> tags) {
            if (key.startsWith("#")) {
                tags.put(TagKey.create(registry, ResourceLocation.parse(key.substring(1))), value);
            } else {
                ids.put(ResourceLocation.parse(key), value);
            }
        }
    }
}
