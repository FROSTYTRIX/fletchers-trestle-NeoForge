package net.frostytrix.fletcherstrestle.event;

import net.minecraft.world.damagesource.DamageSource;
import net.frostytrix.fletcherstrestle.entity.custom.EagleEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Guarding eagles defend their owner: when a mob hurts a player, every eagle of
 * theirs nearby that's on guard and free stoops on the attacker. Other players
 * and the owner's own pets are never targeted.
 */
public final class EagleGuardEvents {
    private EagleGuardEvents() {
    }

    private static final double GUARD_RANGE = 32.0;

    public static void onOwnerHurt(LivingEntity entity, DamageSource source) {
        if (!(entity instanceof Player owner) || owner.level().isClientSide) return;
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == owner) return;
        if (attacker instanceof Player) return;
        if (attacker instanceof OwnableEntity pet && owner.getUUID().equals(pet.getOwnerUUID())) return;

        for (EagleEntity eagle : owner.level().getEntitiesOfClass(EagleEntity.class,
                owner.getBoundingBox().inflate(GUARD_RANGE),
                e -> e.isOwnedBy(owner) && e.isGuarding() && !e.isOrderedToSit()
                        && e.getEagleState() == EagleEntity.STATE_IDLE)) {
            eagle.setHuntTarget(attacker);
        }
    }
}
