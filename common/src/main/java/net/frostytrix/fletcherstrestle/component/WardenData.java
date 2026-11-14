package net.frostytrix.fletcherstrestle.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;
import java.util.UUID;

/**
 * A Bolt Warden kept as a statue: the wood it's made of, the logs it drops, its
 * health, and who it serves. The statue block keeps it, and so does the statue's
 * item, so a warden can be picked up and set down somewhere else.
 */
public record WardenData(String wood, Optional<ResourceLocation> logs, float health, Optional<UUID> owner,
                         String ownerName) {

    public static final float MAX_HEALTH = 40.0f;
    public static final WardenData DEFAULT = new WardenData("oak", Optional.empty(), MAX_HEALTH, Optional.empty(), "");

    public static final Codec<WardenData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("wood", "oak").forGetter(WardenData::wood),
            ResourceLocation.CODEC.optionalFieldOf("logs").forGetter(WardenData::logs),
            Codec.FLOAT.optionalFieldOf("health", MAX_HEALTH).forGetter(WardenData::health),
            UUIDUtil.CODEC.optionalFieldOf("owner").forGetter(WardenData::owner),
            Codec.STRING.optionalFieldOf("owner_name", "").forGetter(WardenData::ownerName)
    ).apply(instance, WardenData::new));

    public static final StreamCodec<ByteBuf, WardenData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, WardenData::wood,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), WardenData::logs,
            ByteBufCodecs.FLOAT, WardenData::health,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), WardenData::owner,
            ByteBufCodecs.STRING_UTF8, WardenData::ownerName,
            WardenData::new);
}
