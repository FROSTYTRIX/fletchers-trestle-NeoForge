package net.frostytrix.fletcherstrestle.entity.custom;

import net.frostytrix.fletcherstrestle.network.ArrowVelocityPayload;
import net.frostytrix.fletcherstrestle.platform.Services;
import net.frostytrix.fletcherstrestle.block.ModBlocks;
import net.frostytrix.fletcherstrestle.block.custom.RopeBlock;
import net.frostytrix.fletcherstrestle.component.ArrowAssembly;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.entity.ModEntities;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class ModularArrowEntity extends AbstractArrow {
    // Where the arrow began its flight, for distance-scaled effects. Set on its
    // first tick rather than in a constructor, so it's right however the arrow
    // got into the world (a bow, a dispenser, an emplacement moving it to its muzzle).
    @Nullable
    private Vec3 startPos = null;

    // Echo Shard Head
    private int resonanceTicks = -1;
    private int resonanceTargetId = -1;
    private float resonanceDamage = 0f;

    // The entity this arrow last hit or bounced off: findHitEntity's inside check skips it.
    private int lastHitId = -1;

    //Jungle Shaft Bounces
    private int bounceCount = 0;
    private static final int MAX_BOUNCES = 3;

    // Phasing (vex fletching): blocks passed through so far.
    private int phasedBlocks = 0;

    //Grappling
    private int hookTicks = 0;
    // The grapple effect's settings, copied in when it hooks.
    private int hookMaxTicks = 100;
    private double hookPull = 0.15;
    private double hookMaxDistance = 32;

    // Rope Deployment
    private boolean isDeployingRope = false;
    private int ropesPlaced = 0;
    private BlockPos ropeAnchorPos = null;
    private int ropeMaxLength = 20;

    private static final EntityDataAccessor<Boolean> IS_HOOKED =
            SynchedEntityData.defineId(ModularArrowEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<ItemStack> SYNCED_ITEM =
            SynchedEntityData.defineId(ModularArrowEntity.class, EntityDataSerializers.ITEM_STACK);

    public ModularArrowEntity(EntityType<? extends AbstractArrow> entityType, Level level) {
        super(entityType, level);
    }

    // This constructor is called by our Item when fired
    public ModularArrowEntity(Level level, LivingEntity shooter, ItemStack ammo, @Nullable ItemStack weapon) {
        super(ModEntities.MODULAR_ARROW.get(), shooter, level, ammo, weapon);
        this.entityData.set(SYNCED_ITEM, ammo.copyWithCount(1));
        applyFlightModifiers(ammo);
    }

    // Position-based constructor: used by the dispenser behaviour (no shooter).
    public ModularArrowEntity(Level level, double x, double y, double z, ItemStack ammo, @Nullable ItemStack weapon) {
        super(ModEntities.MODULAR_ARROW.get(), x, y, z, level, ammo, weapon);
        this.entityData.set(SYNCED_ITEM, ammo.copyWithCount(1));
        applyFlightModifiers(ammo);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        // Register it with a default empty arrow
        builder.define(SYNCED_ITEM, new ItemStack(ModItems.MODULAR_ARROW.get()));
        builder.define(IS_HOOKED, false);
    }

    public boolean isHooked() {
        return this.entityData.get(IS_HOOKED);
    }

    /**
     * Position at which this arrow began its flight. {@code null} until its
     * first tick. Used by distance-scaled
     * effects (e.g. {@link net.frostytrix.fletcherstrestle.material.effect.DamageMultiplierByDistanceEffect}).
     */
    public @Nullable Vec3 getStartPos() {
        return this.startPos;
    }

    /**
     * Public accessor for the protected vanilla
     * {@link net.minecraft.world.entity.projectile.AbstractArrow#getPickupItem()}.
     * Used by effects that need to drop the arrow stack on hit
     * (e.g. {@link net.frostytrix.fletcherstrestle.material.effect.DropSelfOnHitEffect}).
     */
    public ItemStack getPickupItemPublic() {
        return this.getPickupItem();
    }

    /**
     * True once the arrow has stuck into a block / become a pickup-able
     * entity. Mirrors the protected {@code inGround} field on AbstractArrow.
     * Effects use this to gate tick-time work to in-flight only.
     */
    public boolean isInGroundPublic() {
        return this.inGround;
    }

    /**
     * Number of times this arrow has bounced off a block.
     * Read by {@link net.frostytrix.fletcherstrestle.material.effect.BounceOnBlockEffect}.
     */
    public int getBounceCount() {
        return bounceCount;
    }

    /**
     * Increment the bounce counter. Called from the bounce effect after a successful bounce.
     */
    public void incrementBounceCount() {
        this.bounceCount++;
    }

    public ArrowAssembly getAssembly() {
        ItemStack pickupItem = this.getPickupItem();

        if (!pickupItem.isEmpty() && pickupItem.has(ModDataComponents.ARROW_ASSEMBLY.get())) {
            return pickupItem.get(ModDataComponents.ARROW_ASSEMBLY.get());
        }

        return new ArrowAssembly("flint", "oak", "feather");
    }

    /** The arrow's three parts' effects, head first. */
    private java.util.List<net.frostytrix.fletcherstrestle.material.MaterialEffect> partEffects() {
        ArrowAssembly assembly = this.getAssembly();
        java.util.List<net.frostytrix.fletcherstrestle.material.MaterialEffect> all = new java.util.ArrayList<>(
                net.frostytrix.fletcherstrestle.material.Materials.arrowHead(assembly.head()).effects());
        all.addAll(net.frostytrix.fletcherstrestle.material.Materials.arrowShaft(assembly.shaft()).effects());
        all.addAll(net.frostytrix.fletcherstrestle.material.Materials.arrowFletching(assembly.fletching()).effects());
        return all;
    }

    /** The first effect of this kind on any of the arrow's parts. */
    public <T extends net.frostytrix.fletcherstrestle.material.MaterialEffect> java.util.Optional<T> partEffect(Class<T> kind) {
        for (var effect : partEffects()) {
            if (kind.isInstance(effect)) return java.util.Optional.of(kind.cast(effect));
        }
        return java.util.Optional.empty();
    }

    private void applyFlightModifiers(ItemStack ammo) {
        ArrowAssembly assembly = ammo.get(ModDataComponents.ARROW_ASSEMBLY.get());
        if (assembly != null) {
            var shaft = net.frostytrix.fletcherstrestle.material.Materials.arrowShaft(assembly.shaft());
            var head = net.frostytrix.fletcherstrestle.material.Materials.arrowHead(assembly.head());
            var fletching = net.frostytrix.fletcherstrestle.material.Materials.arrowFletching(assembly.fletching());

            // Stats: base damage scaled by head, initial velocity scaled by shaft.
            this.setBaseDamage(this.getBaseDamage() * head.stats().damageMultiplier());
            this.setDeltaMovement(this.getDeltaMovement().scale(shaft.stats().velocityMultiplier()));

            // Spawn-time effects: PierceLevelEffect (dark_oak),
            // DamageMultiplierEffect (any), and anything else a modpack
            // attaches with onArrowSpawn semantics.
            head.effects().forEach(e -> e.onArrowSpawn(this));
            shaft.effects().forEach(e -> e.onArrowSpawn(this));
            fletching.effects().forEach(e -> e.onArrowSpawn(this));
        }
    }

    @Override
    protected double getDefaultGravity() {
        // Use the safe getAssembly() accessor rather than reading the stack directly.
        ArrowAssembly assembly = this.getAssembly();

        if (assembly != null) {
            var shaft = net.frostytrix.fletcherstrestle.material.Materials.arrowShaft(assembly.shaft());
            return super.getDefaultGravity() * shaft.stats().gravityMultiplier();
        }

        return super.getDefaultGravity();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        ArrowAssembly assembly = this.getAssembly();
        this.lastHitId = result.getEntity().getId();

        // An effect that takes the whole hit over goes first.
        for (var effect : partEffects()) {
            if (effect.replacesArrowHit(this, result)) return;
        }

        // Black hole: spawn the set-piece at impact and consume the arrow.
        if (partEffect(net.frostytrix.fletcherstrestle.material.effect.SpawnBlackHoleEffect.class).isPresent()) {
            BlackHoleEntity.spawnAt(this.level(), result.getLocation());
            this.discard();
            return;
        }

        // A potion-carrying head shatters on impact and splashes whatever potion
        // it was dipped in, instead of any other hit.
        var splash = partEffect(net.frostytrix.fletcherstrestle.material.effect.SplashPotionEffect.class);
        if (splash.isPresent()) {
            applyGlassVialEffect(result.getLocation(), splash.get().radius());
            return;
        }

        // Resonance: queues delayed damage. The arrow is frozen in the target only after the vanilla hit below,
        // which works its damage out from the arrow's speed.
        double velocityOnImpact = this.getDeltaMovement().length();
        var resonance = partEffect(net.frostytrix.fletcherstrestle.material.effect.ResonanceEffect.class);
        boolean resonating = resonance.isPresent() && result.getEntity() instanceof LivingEntity;
        if (resonating) {
            this.resonanceTicks = Math.max(1, resonance.get().delay());
            this.resonanceTargetId = result.getEntity().getId();
            this.resonanceDamage = (float) (this.getBaseDamage() * velocityOnImpact) * resonance.get().damageFactor();
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.WARDEN_HEARTBEAT, this.getSoundSource(), 1.0f, 2.0f);
        }

        // --- PRE-HIT effects: damage modifiers that need to influence
        // the damage value vanilla is about to apply.
        var head = net.frostytrix.fletcherstrestle.material.Materials.arrowHead(assembly.head());
        var shaft = net.frostytrix.fletcherstrestle.material.Materials.arrowShaft(assembly.shaft());
        var fletching = net.frostytrix.fletcherstrestle.material.Materials.arrowFletching(assembly.fletching());
        head.effects().forEach(e -> e.onPreArrowHit(this, result));
        shaft.effects().forEach(e -> e.onPreArrowHit(this, result));
        fletching.effects().forEach(e -> e.onPreArrowHit(this, result));

        // Vanilla hit resolution.
        super.onHitEntity(result);
        if (resonating) {
            this.setDeltaMovement(Vec3.ZERO);
            this.setNoGravity(true);
        }

        // --- POST-HIT effects: status effects, target pull, shooter heal,
        // teleport swap, drop-on-hit, etc.
        head.effects().forEach(e -> e.onArrowHit(this, result));
        shaft.effects().forEach(e -> e.onArrowHit(this, result));
        fletching.effects().forEach(e -> e.onArrowHit(this, result));

        // Copper "conductive" lightning: reads the persistent flag stamped
        // by the copper riser's set_arrow_flag effect at fire time. Only a hit
        // that landed calls it, not one a shield or the hit cooldown stopped.
        if (result.getEntity() instanceof LivingEntity target && target.getLastDamageSource() != null
                && target.getLastDamageSource().getDirectEntity() == this) {
            net.frostytrix.fletcherstrestle.entity.ArrowTraits.conduct(this, target);
        }
    }


    /**
     * Vanilla counts a hit only where the arrow's path enters a hitbox, so a mob that steps onto the spot the
     * arrow starts its next tick from (one walking at the archer, say) let the arrow fly straight through it.
     * Here a hitbox the path starts inside counts too, except the one the arrow last hit or bounced off.
     */
    @Override
    @Nullable
    protected EntityHitResult findHitEntity(Vec3 start, Vec3 end) {
        if (start.distanceToSqr(end) > 1.0E-4) {
            Entity inside = null;
            double nearest = Double.MAX_VALUE;
            AABB reach = this.getBoundingBox().expandTowards(this.getDeltaMovement()).inflate(1.0);
            for (Entity entity : this.level().getEntities(this, reach, this::canHitEntity)) {
                // 0.3: the margin vanilla adds round every hitbox for projectiles
                if (entity.getId() == this.lastHitId || !entity.getBoundingBox().inflate(0.3).contains(start)) continue;
                double distance = start.distanceToSqr(entity.getBoundingBox().getCenter());
                if (distance < nearest) {
                    nearest = distance;
                    inside = entity;
                }
            }
            if (inside != null) return new EntityHitResult(inside);
        }
        return super.findHitEntity(start, end);
    }

    @Override
    public void tick() {
        if (this.startPos == null) {
            this.startPos = this.position();
        }
        super.tick();
        ArrowAssembly assembly = this.getAssembly();
        var shaft = net.frostytrix.fletcherstrestle.material.Materials.arrowShaft(assembly.shaft());

        if (this.isDeployingRope && !this.level().isClientSide) {

            // Unspool 1 block every 2 game ticks (adjust this for faster/slower drops)
            if (this.tickCount % 2 == 0) {

                // Safety check in case the block breaks while deploying
                if (this.ropeAnchorPos == null) {
                    this.isDeployingRope = false;
                    return;
                }

                // Find the coordinate for the next block down
                BlockPos nextPos = this.ropeAnchorPos.below(this.ropesPlaced + 1);
                BlockState currentState = this.level().getBlockState(nextPos);

                // If the space is empty (or tall grass/water) AND we haven't hit the limit
                if (currentState.canBeReplaced() && this.ropesPlaced < this.ropeMaxLength) {

                    // Each new piece is placed as the bottom one; RopeBlock.updateShape
                    // turns the piece above it into a middle piece.
                    BlockState ropeState = ModBlocks.ROPE.get().defaultBlockState()
                            .setValue(RopeBlock.PERSISTENT, false)
                            .setValue(RopeBlock.BOTTOM, true);

                    // The '3' flag forces a block update to trigger the visual connections
                    this.level().setBlock(nextPos, ropeState, 3);

                    // Play a soft click for every block placed
                    this.playSound(SoundEvents.WOOL_PLACE, 0.7F, 1.2F);

                    this.ropesPlaced++;
                } else {
                    // We hit a solid floor or max length, stop deploying
                    this.isDeployingRope = false;
                }
            }
        }

        // Flight modifiers only apply when flying
        if (!this.inGround) {
            // Tick-time effects: acacia speed boost, serrated homing, and
            // anything else a modpack attaches.
            var head = net.frostytrix.fletcherstrestle.material.Materials.arrowHead(assembly.head());
            var fletching = net.frostytrix.fletcherstrestle.material.Materials.arrowFletching(assembly.fletching());
            head.effects().forEach(e -> e.onArrowTick(this));
            shaft.effects().forEach(e -> e.onArrowTick(this));
            fletching.effects().forEach(e -> e.onArrowTick(this));
        }

        // Resonance: the delayed hit.
        if (this.resonanceTicks > 0) {
            this.resonanceTicks--;

            Entity target = this.level().getEntity(this.resonanceTargetId);

            // Stick to the target while it's alive.
            if (target != null && target.isAlive()) {
                // Snap the arrow to the center of the target's body
                this.setPos(target.getX(), target.getY() + (target.getBbHeight() / 2.0), target.getZ());
            } else if (!this.level().isClientSide) {
                // Failsafe: If the target dies or vanishes before detonation, delete the arrow
                this.discard();
                return;
            }

            // DETONATION
            if (this.resonanceTicks == 0) {
                if (!this.level().isClientSide && target instanceof LivingEntity livingTarget) {

                    // Strip the target's i-frames
                    livingTarget.invulnerableTime = 0;

                    // Apply the delayed damage
                    livingTarget.hurt(this.damageSources().arrow(this, this.getOwner()), this.resonanceDamage);
                    if (this.level() instanceof ServerLevel serverLevel && this.resonanceTicks % 2 == 0) {
                        serverLevel.sendParticles(ParticleTypes.SONIC_BOOM,
                                this.getX(), this.getY(), this.getZ(),
                                1, 0, 0, 0, 0);
                    }
                    // Final Visual: The big blast
                    this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                            SoundEvents.WARDEN_SONIC_BOOM, this.getSoundSource(), 1.0f, 1.0f);
                }

                if (!this.level().isClientSide) {
                    this.discard(); // Finally allow the arrow to vanish
                }
            }
        }

        net.frostytrix.fletcherstrestle.entity.ArrowTraits.amphibiousTick(this);

        if (this.isHooked() && !this.level().isClientSide) {
            Entity owner = this.getOwner();

            if (owner instanceof Player player && player.isAlive()) {
                // Calculate the distance vector
                Vec3 arrowPos = this.position();
                Vec3 playerPos = player.position();
                Vec3 pullVec = arrowPos.subtract(playerPos);

                double distance = pullVec.length();

                // Apply the pull if the player isn't right on top of the hook
                if (distance > 1.5 && distance < this.hookMaxDistance) {
                    double pullStrength = this.hookPull;

                    // Normalize the direction and multiply by strength
                    Vec3 velocity = pullVec.normalize().scale(pullStrength);

                    // Add vertical lift to prevent dragging on the floor
                    double lift = 0.05;
                    player.addDeltaMovement(new Vec3(velocity.x, velocity.y + lift, velocity.z));
                    player.hurtMarked = true; // Forces the client to sync the new velocity

                    this.hookTicks++;
                } else {
                    // Break the hook if we arrive or get too far
                    this.breakHook();
                }

                // Time-out safety
                if (this.hookTicks > this.hookMaxTicks) {
                    this.breakHook();
                }
            } else {
                this.breakHook();
            }
        }
    }


    @Override
    public void remove(RemovalReason reason) {
        ArrowAssembly assembly = this.getAssembly();
        // If we are currently "resonating," we refuse to be removed
        // unless the world is closing or the entity is being discarded by a command.
        if (this.resonanceTicks > 0 && reason == RemovalReason.DISCARDED) {
            return;
        }
        super.remove(reason);
    }

    private void breakHook() {
        this.entityData.set(IS_HOOKED, false);
        this.discard(); // Arrow breaks after use
    }


    @Override
    protected void onHitBlock(BlockHitResult result) {
        ArrowAssembly assembly = this.getAssembly();

        // An effect that takes the whole hit over goes first.
        for (var effect : partEffects()) {
            if (effect.replacesArrowHitBlock(this, result)) return;
        }

        // Black hole: spawn the set-piece at impact and consume the arrow.
        if (partEffect(net.frostytrix.fletcherstrestle.material.effect.SpawnBlackHoleEffect.class).isPresent()) {
            BlackHoleEntity.spawnAt(this.level(), result.getLocation());
            this.discard();
            return;
        }

        // Phasing (vex fletching): pass through the first block(s) of cover,
        // skipping the impact and every other interaction with the surface.
        var phasing = partEffect(net.frostytrix.fletcherstrestle.material.effect.PhaseThroughBlocksEffect.class);
        if (phasing.isPresent() && this.phasedBlocks < phasing.get().blocks()) {
            phaseThrough(result);
            return;
        }

        var splash = partEffect(net.frostytrix.fletcherstrestle.material.effect.SplashPotionEffect.class);
        if (splash.isPresent()) {
            applyGlassVialEffect(result.getLocation(), splash.get().radius());
            return;
        }

        var grapple = partEffect(net.frostytrix.fletcherstrestle.material.effect.GrappleEffect.class);
        if (grapple.isPresent()) {
            this.hookPull = grapple.get().pull();
            this.hookMaxTicks = grapple.get().maxTicks();
            this.hookMaxDistance = grapple.get().maxDistance();
            this.entityData.set(IS_HOOKED, true);
            this.setSoundEvent(SoundEvents.TRIPWIRE_ATTACH); // Mechanical "clink"
            // We don't call super.onHitBlock yet if we want to keep it from "embedding" fully
            this.setDeltaMovement(Vec3.ZERO);
        }

        var rope = partEffect(net.frostytrix.fletcherstrestle.material.effect.DeployRopeEffect.class);
        if (rope.isPresent()) {

            // We ONLY deploy if the arrow hits the underside of a block (the ceiling)
            if (result.getDirection() == Direction.DOWN && !this.level().isClientSide) {
                // Start the deployment sequence.
                this.isDeployingRope = true;
                this.ropesPlaced = 0;
                this.ropeMaxLength = rope.get().maxLength();
                this.ropeAnchorPos = result.getBlockPos();
            }

            // Let the arrow physically embed into the ceiling to act as the anchor
            this.pickup = AbstractArrow.Pickup.DISALLOWED;
            super.onHitBlock(result);
            return;
        }

        // Dispatch block-hit effects (jungle bounce, future: phase-through,
        // sticky, etc.). Effects that mutate the arrow into a deflected
        // state signal it by bumping bounceCount: if that happened,
        // skip the vanilla embed path.
        int bounceBefore = this.bounceCount;
        var head = net.frostytrix.fletcherstrestle.material.Materials.arrowHead(assembly.head());
        var shaft = net.frostytrix.fletcherstrestle.material.Materials.arrowShaft(assembly.shaft());
        var fletching = net.frostytrix.fletcherstrestle.material.Materials.arrowFletching(assembly.fletching());
        head.effects().forEach(e -> e.onArrowHitBlock(this, result));
        shaft.effects().forEach(e -> e.onArrowHitBlock(this, result));
        fletching.effects().forEach(e -> e.onArrowHitBlock(this, result));
        if (this.bounceCount > bounceBefore) {
            return; // a bounce effect consumed the impact
        }

        super.onHitBlock(result);
    }

    /**
     * Carries a phasing arrow through the block it hit. Straight after a hit, vanilla moves the arrow by its motion
     * without looking for mobs on the way, so the arrow is put where its path leaves the block less one tick of
     * motion: the move ends at the far face and the next tick can hit a mob standing right behind the cover. A block
     * right behind the far face is hit (or phased through) at once, or the arrow would start the next tick inside it
     * and stay there without a hit.
     */
    private void phaseThrough(BlockHitResult result) {
        this.phasedBlocks++;
        Vec3 entry = result.getLocation();
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SOUL, entry.x, entry.y, entry.z, 6, 0.1, 0.1, 0.1, 0.04);
        }
        this.playSound(SoundEvents.CHORUS_FRUIT_TELEPORT, 0.4f, 1.6f);

        Vec3 motion = this.getDeltaMovement();
        Vec3 dir = motion.normalize();
        BlockPos pos = result.getBlockPos();
        double along = Double.POSITIVE_INFINITY;
        Direction.Axis through = Direction.Axis.X;
        for (Direction.Axis axis : Direction.Axis.values()) {
            double step = dir.get(axis);
            if (Math.abs(step) < 1.0E-9) continue;
            double face = pos.get(axis) + (step > 0 ? 1 : 0);
            double t = (face - entry.get(axis)) / step;
            if (t < along) {
                along = t;
                through = axis;
            }
        }
        Vec3 exit = entry.add(dir.scale(Math.max(along, 0.0)));
        Vec3 past = exit.add(dir.scale(0.01));
        this.setPos(past.x - motion.x, past.y - motion.y, past.z - motion.z);

        BlockPos behind = BlockPos.containing(past);
        for (AABB box : this.level().getBlockState(behind).getCollisionShape(this.level(), behind).toAabbs()) {
            if (box.move(behind).contains(past)) {
                Direction face = Direction.fromAxisAndDirection(through, dir.get(through) > 0
                        ? Direction.AxisDirection.NEGATIVE : Direction.AxisDirection.POSITIVE);
                this.onHitBlock(new BlockHitResult(exit, face, behind, false));
                return;
            }
        }
    }

    // Splash potion behavior for glass-vial arrows. Mirrors vanilla
    // ThrownPotion's distance-based dilution: full effect at impact point,
    // weaker the further you are, no effect past the radius. Glass breaks
    // regardless of whether the arrow held a potion.
    private void applyGlassVialEffect(Vec3 hitPos, double radius) {
        Level lvl = this.level();

        // Glass shatter: sound + neutral water splash particles.
        lvl.playSound(null, hitPos.x, hitPos.y, hitPos.z,
                SoundEvents.GLASS_BREAK, this.getSoundSource(), 1.0f, 1.0f);

        if (lvl instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SPLASH,
                    hitPos.x, hitPos.y, hitPos.z,
                    8, 0.3, 0.3, 0.3, 0.1);

            // Pull POTION_CONTENTS off the synced pickup stack (the dipping
            // recipe writes it there when dipping a glass-vial arrow).
            PotionContents potion = getPickupItem().get(DataComponents.POTION_CONTENTS);
            if (potion != null) {
                AABB area = new AABB(
                        hitPos.x - radius, hitPos.y - radius, hitPos.z - radius,
                        hitPos.x + radius, hitPos.y + radius, hitPos.z + radius);
                final java.util.List<LivingEntity> entities =
                        lvl.getEntitiesOfClass(LivingEntity.class, area);

                for (LivingEntity entity : entities) {
                    double d2 = entity.distanceToSqr(hitPos.x, hitPos.y, hitPos.z);
                    if (d2 >= radius * radius) continue;
                    final double intensity = 1.0 - Math.sqrt(d2) / radius;

                    potion.forEachEffect(eff -> {
                        int dur = Math.max(20, (int) (eff.getDuration() * intensity + 0.5));
                        entity.addEffect(new MobEffectInstance(
                                eff.getEffect(),
                                eff.getEffect().value().isInstantenous() ? eff.getDuration() : dur,
                                eff.getAmplifier(),
                                eff.isAmbient(),
                                eff.isVisible()), this.getOwner());
                    });
                }

                // Coloured cloud at the impact site so the splash is visible.
                int color = potion.getColor();
                float r = ((color >> 16) & 0xFF) / 255f;
                float g = ((color >> 8) & 0xFF) / 255f;
                float b = (color & 0xFF) / 255f;
                sl.sendParticles(new net.minecraft.core.particles.DustParticleOptions(
                                new org.joml.Vector3f(r, g, b), 1.0f),
                        hitPos.x, hitPos.y, hitPos.z,
                        30, 1.0, 1.0, 1.0, 0.1);
            }
        }

        this.discard();
    }

    // Spruce limb's "built-in Punch I": add an extra knockback impulse on
    // top of whatever vanilla applies. Uses the same formula vanilla uses
    // for arrow knockback (horizontal-velocity-based + KB resistance),
    // scaled to roughly match enchantment Punch I.
    @Override
    protected void doKnockback(LivingEntity entity, DamageSource damageSource) {
        super.doKnockback(entity, damageSource);
        net.frostytrix.fletcherstrestle.entity.ArrowTraits.punch(this, entity);
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.MODULAR_ARROW.get());
    }

    public ItemStack getSyncedItemStack() {
        return this.entityData.get(SYNCED_ITEM);
    }

    /** Vanilla calls this when the arrow is read back from a save or summoned with an item: keep its parts. */
    @Override
    protected void setPickupItemStack(ItemStack stack) {
        super.setPickupItemStack(stack);
        this.entityData.set(SYNCED_ITEM, getPickupItemStackOrigin().copyWithCount(1));
    }

    @Override
    protected ItemStack getPickupItem() {
        return getSyncedItemStack();
    }

    @Override
    public ItemStack getPickResult() {
        return this.getPickupItem().copy();
    }

    // ---------------------------------------------------------------
    // Spawn-time velocity sync
    //
    // Vanilla's entity spawn packet quantises velocity and clamps EACH AXIS
    // independently to ±3.9 blocks/tick (ClientboundAddEntityPacket). A fast
    // modular arrow blows past that: a full draw is ~3.0, and a High Tension
    // string (1.8x) puts it around 5.4. Because the clamp is per-axis, the
    // dominant axis gets capped while the others don't, which *rotates* the
    // client's velocity vector. The client then renders the arrow flying off
    // at the wrong angle until the server's real positions arrive and snap it
    // back, reading in-game as "the arrow strays off course, then teleports
    // right before hitting the target".
    //
    // Sending the true velocity ourselves and applying it on the client fixes
    // the rendered trajectory for any speed. On NeoForge these two ride along
    // with the spawn packet (neoforge's ModularArrowSpawnDataMixin); on Fabric
    // startSeenByPlayer sends an ArrowVelocityPayload right behind it.
    // ---------------------------------------------------------------
    @Override
    public void startSeenByPlayer(net.minecraft.server.level.ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (!Services.PLATFORM.sendsEntitySpawnData()) {
            Vec3 v = this.getDeltaMovement();
            Services.NETWORK.sendToPlayer(player, new ArrowVelocityPayload(getId(), v.x, v.y, v.z));
        }
    }

    public void writeSpawnData(net.minecraft.network.RegistryFriendlyByteBuf buffer) {
        Vec3 v = this.getDeltaMovement();
        buffer.writeDouble(v.x);
        buffer.writeDouble(v.y);
        buffer.writeDouble(v.z);
    }

    public void readSpawnData(net.minecraft.network.RegistryFriendlyByteBuf additionalData) {
        double x = additionalData.readDouble();
        double y = additionalData.readDouble();
        double z = additionalData.readDouble();
        this.setDeltaMovement(x, y, z);
    }
}