package net.frostytrix.fletcherstrestle.material;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.frostytrix.fletcherstrestle.platform.Services;

/**
 * The six datapack registries holding material definitions. Each loads JSON from
 * {@code data/<namespace>/fletcherstrestle/<path>/<id>.json} where {@code <path>} matches the
 * registry-key path below. All six are <b>synced to clients</b> (renderer, JEI and tooltips read
 * them client-side), so a modpack adding a material def must ship its datapack on the client too.
 */
public final class ModMaterialRegistries {
    private ModMaterialRegistries() {
    }

    public static final ResourceKey<Registry<BowLimbDef>> BOW_LIMB =
            ResourceKey.createRegistryKey(rl("bow_limb"));
    public static final ResourceKey<Registry<BowRiserDef>> BOW_RISER =
            ResourceKey.createRegistryKey(rl("bow_riser"));
    public static final ResourceKey<Registry<BowStringDef>> BOW_STRING =
            ResourceKey.createRegistryKey(rl("bow_string"));
    public static final ResourceKey<Registry<ArrowHeadDef>> ARROW_HEAD =
            ResourceKey.createRegistryKey(rl("arrow_head"));
    public static final ResourceKey<Registry<ArrowShaftDef>> ARROW_SHAFT =
            ResourceKey.createRegistryKey(rl("arrow_shaft"));
    public static final ResourceKey<Registry<ArrowFletchingDef>> ARROW_FLETCHING =
            ResourceKey.createRegistryKey(rl("arrow_fletching"));

    private static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, path);
    }

    /**
     * Registers the datapack registries.
     */
    public static void register() {
        Services.REGISTRATION.datapackRegistry(BOW_LIMB, BowLimbDef.CODEC, BowLimbDef.CODEC);
        Services.REGISTRATION.datapackRegistry(BOW_RISER, BowRiserDef.CODEC, BowRiserDef.CODEC);
        Services.REGISTRATION.datapackRegistry(BOW_STRING, BowStringDef.CODEC, BowStringDef.CODEC);
        Services.REGISTRATION.datapackRegistry(ARROW_HEAD, ArrowHeadDef.CODEC, ArrowHeadDef.CODEC);
        Services.REGISTRATION.datapackRegistry(ARROW_SHAFT, ArrowShaftDef.CODEC, ArrowShaftDef.CODEC);
        Services.REGISTRATION.datapackRegistry(ARROW_FLETCHING, ArrowFletchingDef.CODEC, ArrowFletchingDef.CODEC);
    }
}
