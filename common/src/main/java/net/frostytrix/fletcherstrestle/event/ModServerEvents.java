package net.frostytrix.fletcherstrestle.event;

import net.frostytrix.fletcherstrestle.platform.Services;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.frostytrix.fletcherstrestle.block.ModBlocks;
import net.frostytrix.fletcherstrestle.block.entity.ArcheryTargetBlockEntity;
import net.frostytrix.fletcherstrestle.block.entity.ShotRecord;
import net.frostytrix.fletcherstrestle.config.FletcherConfig;
import net.frostytrix.fletcherstrestle.entity.custom.HeavyDummyEntity;
import net.frostytrix.fletcherstrestle.menu.FletchingMenu;
import net.frostytrix.fletcherstrestle.progression.ArcheryProgression;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.server.level.ServerPlayer;

// Game-bus events for things that can't easily live on items/entities:
//   - Right-clicking a vanilla fletching table opens our custom menu.
//   - Arrows striking an archery target block record a shot on its BE.
// Material-specific arrow effects (spruce punch, copper conductivity, etc.)
// live on the items/entities themselves: keep this file lean.
public class ModServerEvents {

    /** Returns the result to use instead of the block's own, or null to let the block act. */
    public static @Nullable InteractionResult onRightClickBlock(Player player, Level level, InteractionHand hand, BlockPos pos, ItemStack held) {
        InteractionResult result = null;
        if (!level.getBlockState(pos).is(Blocks.FLETCHING_TABLE)) return result;

        result = net.minecraft.world.InteractionResult.SUCCESS;

        if (!level.isClientSide()) {
            player.openMenu(new SimpleMenuProvider(
                    (id, inv, opener) -> new FletchingMenu(id, inv),
                    Component.translatable("block.minecraft.fletching_table")
            ));
        }
        return result;
    }

    // Items sitting in a transient workstation menu (e.g. the Fletching Table,
    // which is the vanilla block with no block entity to persist them) are
    // otherwise lost if the player logs out / quits with the GUI open: the
    // menu container never gets returned to the inventory before it's saved.
    // PlayerLoggedOutEvent fires in PlayerList.remove BEFORE the player save,
    // so force-closing the open menu here runs the menu's removed(), which
    // returns the craft slots to the inventory: in time to be persisted.
    public static void onPlayerLoggedOut(Player leaving) {
        net.frostytrix.fletcherstrestle.progression.DeadCalm.forget(leaving);
        if (leaving instanceof ServerPlayer player
                && player.containerMenu != player.inventoryMenu) {
            player.doCloseContainer();
        }
    }

    /** Push archery XP + skills to the client when the player joins. */
    public static void onPlayerLoggedIn(Player joining) {
        if (joining instanceof ServerPlayer player) {
            ArcheryProgression.syncToClient(player);
        }
    }

    // --- Marksmanship XP ---

    /** Awards archery XP when a player's arrow lands on a living target. */
    public static void onArrowDamage(LivingEntity entity, DamageSource source) {
        if (!FletcherConfig.ARCHERY_SKILL_ENABLED.get()) return;
        LivingEntity target = entity;
        if (target.level().isClientSide() || target instanceof HeavyDummyEntity) return; // dummy gives no XP

        Entity direct = source.getDirectEntity();
        if (!(direct instanceof AbstractArrow arrow)) return;
        if (!(arrow.getOwner() instanceof ServerPlayer shooter)) return;

        int xp = FletcherConfig.ARCHERY_XP_PER_HIT.get();
        // Headshot: arrow impact lands in the top ~30% of the target's hitbox.
        if (ArcheryProgression.isHeadshot(arrow, target)) {
            xp += FletcherConfig.ARCHERY_XP_HEADSHOT_BONUS.get();
            // Headshot ding, for the shooter only.
            shooter.playNotifySound(net.frostytrix.fletcherstrestle.sound.ModSounds.HEADSHOT.get(),
                    net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.0f);
            net.frostytrix.fletcherstrestle.progression.ModCriteria.HEADSHOT.get()
                    .trigger(shooter, shooter.distanceTo(target));
        }
        ArcheryProgression.addXp(shooter, xp);
    }

    /** Bonus archery XP when a player's arrow kills the target. */
    public static void onArrowKill(LivingEntity entity, DamageSource source) {
        if (!FletcherConfig.ARCHERY_SKILL_ENABLED.get()) return;
        LivingEntity target = entity;
        if (target.level().isClientSide() || target instanceof HeavyDummyEntity) return;

        Entity direct = source.getDirectEntity();
        if (!(direct instanceof AbstractArrow arrow)) return;
        if (!(arrow.getOwner() instanceof ServerPlayer shooter)) return;

        ArcheryProgression.addXp(shooter, FletcherConfig.ARCHERY_XP_PER_KILL.get());
    }

    /**
     * Centre-ring radius on the target face, as a fraction of the block. The red
     * ring in {@code archery_target.png} sits about 2 pixels from the centre, and
     * the face maps 1:1 onto block pixels, so a hit on or inside it counts.
     */
    private static final float BULLSEYE_RADIUS = 2f / 16f;

    /**
     * Called Shot, the Crit capstone: a headshot is always a crit. It runs before
     * damage is applied and skips arrows whose ordinary crit roll already landed,
     * so a lucky roll and the capstone never stack. Returns the damage to deal.
     */
    public static float onCalledShot(LivingEntity entity, DamageSource source, float amount) {
        if (!(source.getDirectEntity() instanceof AbstractArrow arrow)) return amount;
        if (!(arrow.getOwner() instanceof ServerPlayer shooter)) return amount;
        if (!ArcheryProgression.hasCapstone(shooter, net.frostytrix.fletcherstrestle.progression.ArcherySkill.CRIT)) return amount;
        if (Services.PLATFORM.persistentData(arrow).getBoolean(ArcheryProgression.SKILL_CRIT_TAG)) return amount;

        LivingEntity target = entity;
        if (!ArcheryProgression.isHeadshot(arrow, target)) return amount;

        amount = amount * 1.5f;
        if (target.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,
                    target.getX(), target.getEyeY(), target.getZ(), 10, 0.2, 0.2, 0.2, 0.2);
        }
        return amount;
    }

    /** Dead Calm needs to know, every tick and on both sides, how long each archer has held still. */
    public static void onPlayerTick(Player player) {
        boolean settled = net.frostytrix.fletcherstrestle.progression.DeadCalm.tick(player);
        if (settled && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.playNotifySound(net.frostytrix.fletcherstrestle.sound.ModSounds.CAPSTONE.get(),
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.4f, 0.9f);
        }
    }

    public static void onArrowHitTarget(Projectile projectile, HitResult hit) {
        if (projectile.level().isClientSide()) return;
        if (!(projectile instanceof AbstractArrow arrow)) return;
        if (!(hit instanceof BlockHitResult blockHit)) return;

        BlockPos hitPos = blockHit.getBlockPos();
        if (!(arrow.level().getBlockEntity(hitPos) instanceof ArcheryTargetBlockEntity target)) return;

        BlockState state = arrow.level().getBlockState(hitPos);
        if (!state.is(ModBlocks.ARCHERY_TARGET.get())) return;

        double localX = blockHit.getLocation().x - hitPos.getX();
        double localY = blockHit.getLocation().y - hitPos.getY();
        double localZ = blockHit.getLocation().z - hitPos.getZ();
        float[] face = net.frostytrix.fletcherstrestle.tournament.TargetFace.uv(state, blockHit);
        float u = face[0];
        float v = face[1];

        float speed = (float) arrow.getDeltaMovement().length();
        float estimatedDamage = (float) (arrow.getBaseDamage() * Math.max(0.25D, speed));

        target.addShot(new ShotRecord(
                localX, localY, localZ, u, v, estimatedDamage, speed,
                arrow.level().getGameTime()
        ));

        // The thunk of straw taking an arrow, and a bell for the centre ring.
        // The face spans 2/16 to 14/16 of the block, so its centre is (0.5, 0.5).
        var level = arrow.level();
        level.playSound(null, hitPos, net.frostytrix.fletcherstrestle.sound.ModSounds.TARGET_HIT.get(),
                net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 0.9f + level.getRandom().nextFloat() * 0.2f);
        float offCentre = (float) Math.hypot(u - 0.5f, v - 0.5f);
        if (offCentre <= BULLSEYE_RADIUS) {
            // The archer hears the bell however far off the target is (like vanilla's hit ding);
            // everyone else hears it at the target.
            ServerPlayer archer = arrow.getOwner() instanceof ServerPlayer owner ? owner : null;
            level.playSound(archer, hitPos, net.frostytrix.fletcherstrestle.sound.ModSounds.TARGET_BULLSEYE.get(),
                    net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
            if (archer != null) {
                archer.playNotifySound(net.frostytrix.fletcherstrestle.sound.ModSounds.TARGET_BULLSEYE.get(),
                        net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
            }
        }

        for (var player : arrow.level().players()) {
            if (player.containerMenu instanceof net.frostytrix.fletcherstrestle.menu.ArcheryTargetMenu menu
                    && menu.isFor(hitPos)
                    && player instanceof net.minecraft.server.level.ServerPlayer sp) {
                menu.syncToClient(sp);
            }
        }
    }
}
