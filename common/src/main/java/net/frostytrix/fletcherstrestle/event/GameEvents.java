package net.frostytrix.fletcherstrestle.event;

import net.frostytrix.fletcherstrestle.armory.ArmoryEvents;
import net.frostytrix.fletcherstrestle.enchantment.ModEvents;
import net.frostytrix.fletcherstrestle.entity.ArrowTraits;
import net.frostytrix.fletcherstrestle.garrison.GarrisonEvents;
import net.frostytrix.fletcherstrestle.garrison.WardenTargeting;
import net.frostytrix.fletcherstrestle.garrison.WardenWinding;
import net.frostytrix.fletcherstrestle.hunt.HuntEvents;
import net.frostytrix.fletcherstrestle.tournament.TournamentEvents;
import net.frostytrix.fletcherstrestle.trades.ArrowOfferCleanup;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Every game event the mod listens to, with the handlers each one runs, in order. Each loader calls
 * these from its own events and hooks, so the list lives in one place.
 */
public final class GameEvents {
    private GameEvents() {
    }

    /** An entity is added to a level; {@code loadedFromDisk} when it comes back with its chunk. */
    public static void entityJoin(Entity entity, Level level, boolean loadedFromDisk) {
        ArmoryEvents.onMobJoin(entity, level, loadedFromDisk);
        ModEvents.onArrowSpawn(entity, level, loadedFromDisk);
        ArrowPhysicsEvents.onArrowSpawn(entity, level, loadedFromDisk);
        GarrisonEvents.onBoltJoin(entity, level, loadedFromDisk);
        HuntEvents.onArrowLoosed(entity, level, loadedFromDisk);
        TournamentEvents.onArrowLoosed(entity, level, loadedFromDisk);
        ArrowOfferCleanup.onVillagerJoin(entity, level, loadedFromDisk);
    }

    /** A projectile is about to hit something. */
    public static void projectileImpact(Projectile projectile, HitResult hit) {
        ModEvents.onFollowThrough(projectile, hit);
        ModEvents.onArrowImpact(projectile, hit);
        ModServerEvents.onArrowHitTarget(projectile, hit);
        TournamentEvents.onArrowLanded(projectile, hit);
    }

    /** Before damage is dealt: returns the damage to deal. */
    public static float incomingDamage(LivingEntity entity, DamageSource source, float amount) {
        amount = ModServerEvents.onCalledShot(entity, source, amount);
        amount = HuntEvents.onAmbush(entity, source, amount);
        return amount;
    }

    /** After damage was dealt. */
    public static void damageTaken(LivingEntity entity, DamageSource source) {
        ArrowTraitEvents.onArrowHit(entity, source);
        EagleGuardEvents.onOwnerHurt(entity, source);
        ModServerEvents.onArrowDamage(entity, source);
        WardenTargeting.onPlayerHurt(entity, source);
        if (entity instanceof Player player) {
            WardenWinding.onPlayerHurt(player);
        }
    }

    public static void death(LivingEntity entity, DamageSource source) {
        ModServerEvents.onArrowKill(entity, source);
        GarrisonEvents.onCaptainDeath(entity, source);
        HuntEvents.onWingShot(entity, source);
    }

    /** At the end of every player's tick, on both sides. */
    public static void playerTick(Player player) {
        ModEvents.onPlayerTick(player);
        ModServerEvents.onPlayerTick(player);
        SpyglassHuntHandler.onPlayerTick(player);
        WardenWinding.onPlayerTick(player);
    }

    /** At the end of every entity's tick, on both sides. */
    public static void entityTick(Entity entity) {
        ArrowTraitEvents.onArrowTick(entity);
    }

    /** At the end of every server level's tick. */
    public static void levelTick(ServerLevel level) {
        ArrowTraits.strikeTick(level);
    }

    public static void loggedIn(Player player) {
        ModServerEvents.onPlayerLoggedIn(player);
    }

    /** As a player leaves, before they're saved. */
    public static void loggedOut(Player player) {
        ModServerEvents.onPlayerLoggedOut(player);
        SpyglassHuntHandler.onPlayerLogout(player);
        HuntEvents.onLogout(player);
        WardenWinding.onLogout(player);
    }

    /** A player uses a block, on both sides. Returns the result to use instead of the block's own, or null. */
    @Nullable
    public static InteractionResult useBlock(Player player, Level level, InteractionHand hand, BlockPos pos, ItemStack held) {
        return ModServerEvents.onRightClickBlock(player, level, hand, pos, held);
    }

    /** How much to scale how far {@code looking} can see {@code entity}. */
    public static double visibility(LivingEntity entity, @Nullable Entity looking) {
        return HuntEvents.onVisibility(entity, looking);
    }

    /** A player is about to pick up an item. True if the mod took it all, so the pickup is done. */
    public static boolean itemPickup(Player player, ItemEntity item, @Nullable Boolean forced) {
        return QuiverEvents.onItemPickup(player, item, forced);
    }
}
