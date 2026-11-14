package net.frostytrix.fletcherstrestle.garrison;

import net.frostytrix.fletcherstrestle.compat.teams.TeamCompat;
import net.frostytrix.fletcherstrestle.component.GarrisonOrders;
import net.frostytrix.fletcherstrestle.config.FletcherConfig;
import net.frostytrix.fletcherstrestle.entity.custom.GarrisonGolemEntity;
import net.frostytrix.fletcherstrestle.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Which players a Bolt Warden will shoot at.
 *
 * <p>Like a dog, a warden takes it out on a player who hurts it, hurts its owner
 * or tampers with one of its posts: for half a minute it treats them like a
 * hostile mob ({@code retaliate}). It never goes after whoever its owner
 * attacks, or a post would be a trap to lure people into. Its owner's teammates
 * count as owners ({@code teammates_are_owners}): vanilla teams and FTB Teams
 * parties.</p>
 *
 * <p>{@link GarrisonOrders} add friends, treated like teammates, and, with
 * {@code on_sight_orders} on, foes to shoot on sight, or have it shoot everyone
 * they don't name on sight.</p>
 *
 * <p>It never shoots its owner, a player in creative or spectator, a fake
 * player, a teammate its team won't let it hurt, or any player at all when the
 * server has pvp off.</p>
 */
public final class WardenTargeting {

    /** How long a grudge lasts after the last offence, in ticks. */
    public static final long GRUDGE_TICKS = 600;
    /** How far a warden watches over its owner. */
    private static final double GUARD_RANGE = 48.0;

    private WardenTargeting() {
    }

    /** The owner, (with {@code teammates_are_owners}) one of their teammates, or a friend its orders name. */
    public static boolean isFriend(GarrisonGolemEntity golem, Player player) {
        UUID owner = golem.getOwner();
        if (owner != null && ownerSide(golem.level(), owner, golem.getOwnerName(), player)) return true;
        GarrisonOrders.Entry entry = golem.getOrders().find(player);
        return entry != null && !entry.foe();
    }

    /** The owner, or (with {@code teammates_are_owners}) one of their teammates. */
    private static boolean ownerSide(Level level, UUID owner, String ownerName, Player player) {
        if (owner.equals(player.getUUID())) return true;
        return FletcherConfig.GARRISON_TEAMMATES_ARE_OWNERS.get() && TeamCompat.sameTeam(level, owner, ownerName, player);
    }

    /**
     * Whether this player may give a warden owned by {@code owner} orders, or copy
     * its orders: its owner or one of their teammates. Anyone may, for a warden
     * nobody owns.
     */
    public static boolean mayGiveOrders(Level level, @Nullable UUID owner, String ownerName, Player player) {
        return owner == null || ownerSide(level, owner, ownerName, player);
    }

    /** A player the rules let a warden shoot at all, grudge or not. */
    private static boolean fairGame(GarrisonGolemEntity golem, Player player) {
        if (player.isCreative() || player.isSpectator() || !player.isAlive() || Services.PLATFORM.isFakePlayer(player)) {
            return false;
        }
        if (golem.getServer() == null || !golem.getServer().isPvpAllowed()) return false;
        if (isFriend(golem, player)) return false;
        return !TeamCompat.friendlyFireBlocked(golem.level(), golem.getOwnerName(), player);
    }

    /** Whether the warden should shoot at this player now. */
    public static boolean shouldShoot(GarrisonGolemEntity golem, Player player) {
        if (!fairGame(golem, player)) return false;
        if (FletcherConfig.GARRISON_RETALIATE.get() && golem.hasGrudge(player)) return true;
        if (!FletcherConfig.GARRISON_ON_SIGHT_ORDERS.get()) return false;
        // Friends never get this far: what's left is a foe, or someone the orders don't name.
        GarrisonOrders orders = golem.getOrders();
        GarrisonOrders.Entry entry = orders.find(player);
        return entry != null ? entry.foe() : orders.othersOnSight();
    }

    /** Whether hurting the warden or its own makes it hold a grudge against this player. */
    public static boolean wouldHoldGrudge(GarrisonGolemEntity golem, Player player) {
        return FletcherConfig.GARRISON_RETALIATE.get() && fairGame(golem, player);
    }

    /** The player behind some damage: the one who swung, or whoever loosed the arrow. */
    @Nullable
    public static Player attacker(DamageSource source) {
        return source.getEntity() instanceof Player player ? player : null;
    }

    /** A player hurt another: wardens watching over the one who was hurt hold it against the attacker. */
    public static void onPlayerHurt(LivingEntity victim, DamageSource source) {
        if (!(victim instanceof Player hurt) || victim.level().isClientSide) return;
        Player attacker = attacker(source);
        if (attacker == null || attacker == hurt) return;
        for (GarrisonGolemEntity golem : victim.level().getEntitiesOfClass(GarrisonGolemEntity.class,
                victim.getBoundingBox().inflate(GUARD_RANGE))) {
            if (isFriend(golem, hurt)) {
                golem.holdGrudge(attacker);
            }
        }
    }

    /** Someone took from or started breaking a post: the wardens that crew it hold it against them. */
    public static void onPostDisturbed(Level level, BlockPos post, Player player) {
        if (level.isClientSide) return;
        int radius = GarrisonGolemEntity.homeRadius();
        for (GarrisonGolemEntity golem : level.getEntitiesOfClass(GarrisonGolemEntity.class,
                new AABB(post).inflate(radius + 8))) {
            if (golem.home().closerThan(post, radius + 1)) {
                golem.holdGrudge(player);
            }
        }
    }
}
