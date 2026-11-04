package net.frostytrix.fletcherstrestle.event;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.frostytrix.fletcherstrestle.entity.ArrowTraits;
import net.frostytrix.fletcherstrestle.entity.custom.ModularArrowEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;

/**
 * Gives the bow's arrow-borne traits to arrows that aren't the mod's own.
 *
 * <p>A modular bow stamps amphibious, punch and conductive onto whatever arrow it
 * fires. {@link ModularArrowEntity} handles them itself; these hooks apply the same
 * {@link ArrowTraits} to every other arrow, such as a vanilla arrow from a modular
 * bow or an armed mob's arrow.</p>
 */
public final class ArrowTraitEvents {
    private ArrowTraitEvents() {
    }

    public static void onArrowTick(Entity entity) {
        if (entity instanceof AbstractArrow arrow && !(arrow instanceof ModularArrowEntity)) {
            ArrowTraits.amphibiousTick(arrow);
        }
    }

    /** After the hit lands, while the arrow still carries its flight velocity. */
    public static void onArrowHit(LivingEntity entity, DamageSource source) {
        if (source.getDirectEntity() instanceof AbstractArrow arrow
                && !(arrow instanceof ModularArrowEntity)
                && !arrow.level().isClientSide()) {
            ArrowTraits.punch(arrow, entity);
            ArrowTraits.conduct(arrow, entity);
        }
    }
}
