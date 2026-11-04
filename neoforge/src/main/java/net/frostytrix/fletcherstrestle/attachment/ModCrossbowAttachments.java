package net.frostytrix.fletcherstrestle.attachment;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.platform.Services;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/**
 * The datapack registry that holds crossbow-attachment definitions, loaded
 * from {@code data/<ns>/fletcherstrestle/crossbow_attachment/<id>.json}.
 *
 * <p>Mirrors {@code material/ModMaterialRegistries}: the same codec is passed
 * as both data- and network-codec so the full def syncs to clients (JEI's
 * attachment category and the aim/zoom logic both run client-side).</p>
 *
 * <p>Call {@link #register()} from the mod's entry point.</p>
 */
public final class ModCrossbowAttachments {
    private ModCrossbowAttachments() {
    }

    public static final ResourceKey<Registry<CrossbowAttachmentDef>> CROSSBOW_ATTACHMENT =
            ResourceKey.createRegistryKey(
                    ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "crossbow_attachment"));

    public static void register() {
        Services.REGISTRATION.datapackRegistry(CROSSBOW_ATTACHMENT, CrossbowAttachmentDef.CODEC, CrossbowAttachmentDef.CODEC);
    }

    /** Translation key for an attachment's display name: {@code attachment.<ns>.<path>}. */
    public static String displayKey(ResourceLocation id) {
        return "attachment." + id.getNamespace() + "." + id.getPath();
    }

    /** Localized display name for an attachment def id. */
    public static net.minecraft.network.chat.Component displayName(ResourceLocation id) {
        return net.minecraft.network.chat.Component.translatable(displayKey(id));
    }
}
