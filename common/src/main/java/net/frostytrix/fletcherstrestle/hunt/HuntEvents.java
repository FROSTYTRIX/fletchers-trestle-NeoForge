package net.frostytrix.fletcherstrestle.hunt;

import net.frostytrix.fletcherstrestle.platform.Services;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.Entity;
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

/**
 * Hunting garb at work: mobs see a concealed player from less far, and an arrow
 * loosed from hiding hits harder if its target hadn't marked the shooter.
 */
public final class HuntEvents {
    private HuntEvents() {
    }

    /** Persistent-data flag on an arrow loosed from hiding. */
    public static final String AMBUSH_TAG = FletcherTrestle.MOD_ID + ".ambush";

    /** Returns how much to scale how far {@code looking} can see the entity. */
    public static double onVisibility(LivingEntity entity, @Nullable Entity looking) {
        double factor = 1.0;
        if (entity instanceof Player player && looking instanceof Mob) {
            factor *= Concealment.factor(player);
        }
        return factor;
    }

    public static void onArrowLoosed(Entity entity, Level level, boolean loadedFromDisk) {
        if (level.isClientSide() || loadedFromDisk) return;
        if (!(entity instanceof AbstractArrow arrow)) return;
        if (!(arrow.getOwner() instanceof ServerPlayer shooter)) return;
        if (Concealment.loose(shooter)) {
            Services.PLATFORM.persistentData(arrow).putBoolean(AMBUSH_TAG, true);
        }
    }

    /** Returns the damage to deal, changed or not. */
    public static float onAmbush(LivingEntity entity, DamageSource source, float amount) {
        if (!(source.getDirectEntity() instanceof AbstractArrow arrow)) return amount;
        if (!Services.PLATFORM.persistentData(arrow).getBoolean(AMBUSH_TAG)) return amount;
        if (!(arrow.getOwner() instanceof ServerPlayer shooter)) return amount;
        LivingEntity target = entity;
        if (target == shooter) return amount;
        // Something already after the hunter saw them coming.
        if (target instanceof Mob mob && mob.getTarget() == shooter) return amount;

        amount = amount * FletcherConfig.AMBUSH_DAMAGE.get().floatValue();
        if (target.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, target.getX(), target.getY(0.6), target.getZ(),
                    12, 0.25, 0.3, 0.25, 0.15);
            level.playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.AMBUSH.get(),
                    SoundSource.PLAYERS, 0.8f, 1.0f);
        }
        ModCriteria.HUNT.get().trigger(shooter, HuntTrigger.AMBUSH);
        return amount;
    }

    public static void onWingShot(LivingEntity entity, DamageSource source) {
        if (!(entity instanceof PheasantEntity pheasant) || !pheasant.isFlying()) return;
        if (!(source.getDirectEntity() instanceof AbstractArrow arrow)) return;
        if (arrow.getOwner() instanceof ServerPlayer shooter) {
            ModCriteria.HUNT.get().trigger(shooter, HuntTrigger.WING_SHOT);
        }
    }

    public static void onLogout(Player player) {
        Concealment.forget(player);
    }
}
