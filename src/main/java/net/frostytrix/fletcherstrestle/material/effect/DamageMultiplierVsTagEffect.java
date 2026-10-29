package net.frostytrix.fletcherstrestle.material.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.frostytrix.fletcherstrestle.entity.custom.ModularArrowEntity;
import net.frostytrix.fletcherstrestle.material.MaterialEffect;
import net.frostytrix.fletcherstrestle.material.MaterialEffectType;
import net.frostytrix.fletcherstrestle.material.ModMaterialEffectTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.EntityHitResult;

import java.util.Optional;

/**
 * On-hit: if the target's type is in {@code tag}, multiply base damage by
 * {@code multiplier}. Backs the antler head's hunting point.
 *
 * <p>JSON: {@code { "type": "fletcherstrestle:damage_multiplier_vs_tag",
 * "tag": "#fletcherstrestle:game", "multiplier": 1.5 }}</p>
 */
public record DamageMultiplierVsTagEffect(TagKey<EntityType<?>> tag, float multiplier) implements MaterialEffect {

    public static final MapCodec<DamageMultiplierVsTagEffect> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            TagKey.hashedCodec(Registries.ENTITY_TYPE).fieldOf("tag").forGetter(DamageMultiplierVsTagEffect::tag),
            Codec.FLOAT.fieldOf("multiplier").forGetter(DamageMultiplierVsTagEffect::multiplier)
    ).apply(inst, DamageMultiplierVsTagEffect::new));

    @Override
    public Optional<Component> describe() {
        return Optional.of(Component.translatable("trait.fletcherstrestle.vs_tag",
                Component.translatable("tag.entity_type." + tag.location().getNamespace() + "." + tag.location().getPath().replace('/', '.'))));
    }

    @Override
    public MaterialEffectType<? extends MaterialEffect> type() {
        return ModMaterialEffectTypes.DAMAGE_MULTIPLIER_VS_TAG.get();
    }

    @Override
    public void onPreArrowHit(ModularArrowEntity arrow, EntityHitResult result) {
        if (result.getEntity().getType().is(tag)) {
            arrow.setBaseDamage(arrow.getBaseDamage() * multiplier);
        }
    }
}
