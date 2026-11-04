package net.frostytrix.fletcherstrestle.fabric;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.loot.ParrotFeatherFunction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The loot NeoForge adds through the mod's global loot modifiers ({@code data/fletcherstrestle/loot_modifiers}),
 * added on Fabric as extra pools on each target table. The modifiers are read from the mod's own files, so a
 * datapack that overrides them on NeoForge doesn't change them here.
 */
final class FabricLootModifiers {
    private FabricLootModifiers() {
    }

    private record Modifier(String name, JsonObject json, List<JsonObject> conditions) {
    }

    static void register() {
        Map<ResourceKey<LootTable>, List<Modifier>> byTable = new HashMap<>();
        for (JsonObject modifier : read()) {
            String name = modifier.get("_name").getAsString();
            ResourceKey<LootTable> target = null;
            List<JsonObject> conditions = new ArrayList<>();
            for (JsonElement element : modifier.getAsJsonArray("conditions")) {
                JsonObject condition = element.getAsJsonObject();
                String type = condition.get("condition").getAsString();
                if (type.equals("neoforge:loot_table_id")) {
                    target = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(condition.get("loot_table_id").getAsString()));
                    continue;
                }
                if (type.equals("minecraft:block_state_property") && target == null) {
                    target = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(condition.get("block").getAsString())).getLootTable();
                }
                conditions.add(condition);
            }
            if (target == null) {
                FletcherTrestle.LOGGER.warn("Loot modifier {} names no loot table, so Fabric can't apply it", name);
                continue;
            }
            byTable.computeIfAbsent(target, key -> new ArrayList<>()).add(new Modifier(name, modifier, conditions));
        }
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            List<Modifier> modifiers = byTable.get(key);
            if (modifiers == null) return;
            for (Modifier modifier : modifiers) {
                try {
                    apply(modifier, table, registries);
                } catch (RuntimeException e) {
                    FletcherTrestle.LOGGER.error("Couldn't apply loot modifier {} to {}", modifier.name(), key.location(), e);
                }
            }
        });
    }

    private static void apply(Modifier modifier, LootTable.Builder table, HolderLookup.Provider registries) {
        String type = modifier.json().get("type").getAsString();
        if (type.equals("fletcherstrestle:parrot_feather")) {
            table.apply(() -> ParrotFeatherFunction.INSTANCE);
            return;
        }
        LootPoolEntryContainer.Builder<?> entry = switch (type) {
            case "fletcherstrestle:add_item" -> {
                int min = modifier.json().has("min_count") ? modifier.json().get("min_count").getAsInt() : 1;
                int max = modifier.json().has("max_count") ? modifier.json().get("max_count").getAsInt() : 1;
                int lo = Math.max(1, Math.min(min, max));
                int hi = Math.max(lo, max);
                yield LootItem.lootTableItem(BuiltInRegistries.ITEM.get(ResourceLocation.parse(modifier.json().get("item").getAsString())))
                        .apply(SetItemCountFunction.setCount(lo == hi ? ConstantValue.exactly(lo) : UniformGenerator.between(lo, hi)));
            }
            case "neoforge:add_table" -> NestedLootTable.lootTableReference(
                    ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(modifier.json().get("table").getAsString())));
            default -> throw new IllegalArgumentException("unknown loot modifier type " + type);
        };
        var ops = registries.createSerializationContext(JsonOps.INSTANCE);
        LootPool.Builder pool = LootPool.lootPool().setRolls(ConstantValue.exactly(1)).add(entry);
        for (JsonObject condition : modifier.conditions()) {
            LootItemCondition parsed = LootItemCondition.DIRECT_CODEC.parse(ops, condition).getOrThrow();
            pool.when(() -> parsed);
        }
        table.withPool(pool);
    }

    /** The modifiers global_loot_modifiers.json lists, each with its id under "_name". */
    private static List<JsonObject> read() {
        List<JsonObject> modifiers = new ArrayList<>();
        var mod = FabricLoader.getInstance().getModContainer(FletcherTrestle.MOD_ID).orElseThrow();
        Path list = mod.findPath("data/neoforge/loot_modifiers/global_loot_modifiers.json").orElse(null);
        if (list == null) return modifiers;
        try {
            JsonArray entries = parse(list).getAsJsonArray("entries");
            for (JsonElement entry : entries) {
                ResourceLocation id = ResourceLocation.parse(entry.getAsString());
                Path file = mod.findPath("data/" + id.getNamespace() + "/loot_modifiers/" + id.getPath() + ".json").orElse(null);
                if (file == null) {
                    FletcherTrestle.LOGGER.warn("Loot modifier {} is listed but missing", id);
                    continue;
                }
                JsonObject modifier = parse(file);
                modifier.addProperty("_name", id.toString());
                modifiers.add(modifier);
            }
        } catch (IOException e) {
            FletcherTrestle.LOGGER.error("Couldn't read the mod's loot modifiers", e);
        }
        return modifiers;
    }

    private static JsonObject parse(Path path) throws IOException {
        try (Reader reader = Files.newBufferedReader(path)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
