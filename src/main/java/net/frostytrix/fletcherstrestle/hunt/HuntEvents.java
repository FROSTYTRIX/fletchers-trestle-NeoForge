package net.frostytrix.fletcherstrestle.hunt;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.config.FletcherConfig;
import net.frostytrix.fletcherstrestle.entity.custom.PheasantEntity;
import net.frostytrix.fletcherstrestle.progression.HuntTrigger;
import net.frostytrix.fletcherstrestle.progression.ModCriteria;
import net.frostytrix.fletcherstrestle.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Hunting garb at work: mobs see a concealed player from less far, and an arrow
 * loosed from hiding hits harder if its target hadn't marked the shooter.
 */
@EventBusSubscriber(modid = FletcherTrestle.MOD_ID)
public final class HuntEvents {
    private HuntEvents() {
    }

    /** Persistent-data flag on an arrow loosed from hiding. */
    public static final String AMBUSH_TAG = FletcherTrestle.MOD_ID + ".ambush";

    @SubscribeEvent
    public static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
        if (event.getEntity() instanceof Player player && event.getLookingEntity() instanceof Mob) {
            event.modifyVisibility(Concealment.factor(player));
        }
    }

    @SubscribeEvent
    public static void onArrowLoosed(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk()) return;
        if (!(event.getEntity() instanceof AbstractArrow arrow)) return;
        if (!(arrow.getOwner() instanceof ServerPlayer shooter)) return;
        if (Concealment.loose(shooter)) {
            arrow.getPersistentData().putBoolean(AMBUSH_TAG, true);
        }
    }

    @SubscribeEvent
    public static void onAmbush(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow arrow)) return;
        if (!arrow.getPersistentData().getBoolean(AMBUSH_TAG)) return;
        if (!(arrow.getOwner() instanceof ServerPlayer shooter)) return;
        LivingEntity target = event.getEntity();
        if (target == shooter) return;
        // Something already after the hunter saw them coming.
        if (target instanceof Mob mob && mob.getTarget() == shooter) return;

        event.setAmount(event.getAmount() * FletcherConfig.AMBUSH_DAMAGE.get().floatValue());
        if (target.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, target.getX(), target.getY(0.6), target.getZ(),
                    12, 0.25, 0.3, 0.25, 0.15);
            level.playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.AMBUSH.get(),
                    SoundSource.PLAYERS, 0.8f, 1.0f);
        }
        ModCriteria.HUNT.get().trigger(shooter, HuntTrigger.AMBUSH);
    }

    @SubscribeEvent
    public static void onWingShot(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof PheasantEntity pheasant) || !pheasant.isFlying()) return;
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow arrow)) return;
        if (arrow.getOwner() instanceof ServerPlayer shooter) {
            ModCriteria.HUNT.get().trigger(shooter, HuntTrigger.WING_SHOT);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Concealment.forget(event.getEntity());
    }
}
