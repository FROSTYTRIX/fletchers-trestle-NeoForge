package net.frostytrix.fletcherstrestle.worldgen;

import com.mojang.datafixers.util.Pair;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Adds our buildings to other structures' template pools. Each pool at
 * {@code fletcherstrestle:additions/<namespace>/<path>} has its elements
 * appended, with their weights, to the pool {@code <namespace>:<path>} when
 * the server starts, before any chunk is generated. That is how the archery
 * range joins the village house pools.
 *
 * <p>A datapack can override an additions pool to change its weights or empty
 * it, or add new ones to put our buildings in other mods' pools.</p>
 */
@EventBusSubscriber(modid = FletcherTrestle.MOD_ID)
public final class PoolAdditions {
    private static final String PREFIX = "additions/";

    private PoolAdditions() {
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        Registry<StructureTemplatePool> pools = event.getServer().registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        for (Map.Entry<ResourceKey<StructureTemplatePool>, StructureTemplatePool> entry : pools.entrySet()) {
            ResourceLocation id = entry.getKey().location();
            if (!id.getNamespace().equals(FletcherTrestle.MOD_ID) || !id.getPath().startsWith(PREFIX)) continue;
            String target = id.getPath().substring(PREFIX.length());
            int slash = target.indexOf('/');
            ResourceLocation targetId = slash < 0 ? null
                    : ResourceLocation.tryBuild(target.substring(0, slash), target.substring(slash + 1));
            StructureTemplatePool into = targetId == null ? null : pools.get(targetId);
            if (into == null) {
                FletcherTrestle.LOGGER.debug("No template pool {} to add {} to", targetId, id);
                continue;
            }
            append(into, entry.getValue());
            FletcherTrestle.LOGGER.debug("Added {} to template pool {}", id, targetId);
        }
    }

    private static void append(StructureTemplatePool into, StructureTemplatePool from) {
        List<Pair<StructurePoolElement, Integer>> raw = new ArrayList<>(into.rawTemplates);
        for (Pair<StructurePoolElement, Integer> pair : from.rawTemplates) {
            raw.add(pair);
            for (int i = 0; i < pair.getSecond(); i++) {
                into.templates.add(pair.getFirst());
            }
        }
        into.rawTemplates = raw;
    }
}
