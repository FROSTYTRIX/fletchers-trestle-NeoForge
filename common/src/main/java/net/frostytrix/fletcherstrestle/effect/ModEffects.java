package net.frostytrix.fletcherstrestle.effect;

import net.frostytrix.fletcherstrestle.registry.Registrar;
import net.minecraft.core.registries.Registries;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public class ModEffects {
    public static final Registrar<MobEffect> MOB_EFFECTS =
            Registrar.create(Registries.MOB_EFFECT);

    public static final Holder<MobEffect> BLEED_EFFECT = MOB_EFFECTS.register("bleed",
            () -> new BleedEffect(MobEffectCategory.HARMFUL, 0x980002));

    public static void register() {
    }
}
