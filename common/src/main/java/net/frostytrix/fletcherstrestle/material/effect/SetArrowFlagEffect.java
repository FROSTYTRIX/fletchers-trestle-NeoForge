package net.frostytrix.fletcherstrestle.material.effect;

import net.frostytrix.fletcherstrestle.platform.Services;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.frostytrix.fletcherstrestle.material.MaterialEffect;
import net.frostytrix.fletcherstrestle.material.MaterialEffectType;
import net.frostytrix.fletcherstrestle.material.ModMaterialEffectTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * On-fire: sets a boolean flag on the projectile's persistent data, which the arrow entity reads
 * later for traits like {@code punch} (spruce limb) and {@code conductive} (copper riser).
 *
 * <p>JSON: {@code { "type": "fletcherstrestle:set_arrow_flag", "key": "fletcherstrestle:conductive",
 * "value": true }}
 */
public record SetArrowFlagEffect(String key, boolean value) implements MaterialEffect {

    public static final MapCodec<SetArrowFlagEffect> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Codec.STRING.fieldOf("key").forGetter(SetArrowFlagEffect::key),
            Codec.BOOL.optionalFieldOf("value", true).forGetter(SetArrowFlagEffect::value)
    ).apply(inst, SetArrowFlagEffect::new));

    /** A set flag reads as its own trait: {@code fletcherstrestle:punch} becomes "Punch". */
    @Override
    public java.util.Optional<net.minecraft.network.chat.Component> describe() {
        if (!value) return java.util.Optional.empty();
        return java.util.Optional.of(net.minecraft.network.chat.Component.translatable("trait." + key.replace(':', '.')));
    }

    @Override
    public MaterialEffectType<? extends MaterialEffect> type() {
        return ModMaterialEffectTypes.SET_ARROW_FLAG.get();
    }

    @Override
    public void onProjectileFired(LivingEntity shooter, ItemStack weapon, Entity projectile) {
        Services.PLATFORM.persistentData(projectile).putBoolean(key, value);
    }
}
