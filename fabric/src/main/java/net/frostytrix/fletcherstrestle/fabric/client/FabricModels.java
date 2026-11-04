package net.frostytrix.fletcherstrestle.fabric.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.client.ModClient;
import net.frostytrix.fletcherstrestle.client.model.ModularUnbakedModel;
import net.frostytrix.fletcherstrestle.client.model.QuiverBakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import org.apache.commons.io.IOUtils;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * The mod's custom models on Fabric. NeoForge reads the {@code loader} key of a model JSON and wraps
 * models in a baking event; here the JSONs naming the mod's loader are found up front, and the
 * quivers and arrow slit are wrapped after baking.
 */
public final class FabricModels {
    private static final ResourceLocation ARROW_SLIT = FletcherTrestle.id("arrow_slit");
    private static final Set<ResourceLocation> QUIVERS = Set.of(
            FletcherTrestle.id("leather_quiver"), FletcherTrestle.id("iron_quiver"),
            FletcherTrestle.id("diamond_quiver"), FletcherTrestle.id("netherite_quiver"));

    private FabricModels() {
    }

    public static void register() {
        PreparableModelLoadingPlugin.register(FabricModels::findModularModels, (modular, context) -> {
            ModClient.standaloneModels(context::addModels);
            context.resolveModel().register(resolver -> {
                String basePath = modular.get(resolver.id());
                return basePath == null ? null : new ModularUnbakedModel(basePath);
            });
            context.modifyModelAfterBake().register((model, after) -> {
                ModelResourceLocation id = after.topLevelId();
                if (model == null || id == null) return model;
                if (id.id().equals(ARROW_SLIT)) return new FabricArrowSlitModel(model);
                if (QUIVERS.contains(id.id()) && ModelResourceLocation.INVENTORY_VARIANT.equals(id.variant())) {
                    return new QuiverBakedModel(model);
                }
                return model;
            });
        });
    }

    /** Every item model JSON naming the mod's loader, by model id, with its base path. */
    private static CompletableFuture<Map<ResourceLocation, String>> findModularModels(ResourceManager manager, Executor executor) {
        return CompletableFuture.supplyAsync(() -> {
            Map<ResourceLocation, String> found = new HashMap<>();
            for (Map.Entry<ResourceLocation, Resource> entry : manager.listResources("models/item", path -> path.getPath().endsWith(".json")).entrySet()) {
                try (Reader reader = entry.getValue().openAsReader()) {
                    String text = IOUtils.toString(reader);
                    if (!text.contains(ModularUnbakedModel.LOADER)) continue;
                    JsonObject json = JsonParser.parseString(text).getAsJsonObject();
                    if (json.has("loader") && ModularUnbakedModel.LOADER.equals(json.get("loader").getAsString())) {
                        String path = entry.getKey().getPath();
                        ResourceLocation id = entry.getKey().withPath(path.substring("models/".length(), path.length() - ".json".length()));
                        found.put(id, json.has("base_path") ? json.get("base_path").getAsString() : "");
                    }
                } catch (Exception ignored) {
                    // Not a JSON object, or unreadable: vanilla's model loader reports it.
                }
            }
            return found;
        }, executor);
    }
}
