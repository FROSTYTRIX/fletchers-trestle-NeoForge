package net.frostytrix.fletcherstrestle.entity.custom;

import net.frostytrix.fletcherstrestle.config.FletcherConfig;
import net.frostytrix.fletcherstrestle.entity.ModEntities;
import net.frostytrix.fletcherstrestle.entity.ai.pheasant.PheasantFlushGoal;
import net.frostytrix.fletcherstrestle.hunt.Concealment;
import net.frostytrix.fletcherstrestle.sound.ModSounds;
import net.frostytrix.fletcherstrestle.tags.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A pheasant: a ground bird that sits tight until something comes close, then
 * bursts up in a whirr of wings and glides away to land some way off. Cocks are
 * the bright ones, hens are mottled brown.
 *
 * <p>The flight is plain physics: a jump up and away, a few ticks of climbing,
 * then a long shallow glide that holds most of its speed.</p>
 */
public class PheasantEntity extends Animal {

    private static final EntityDataAccessor<Boolean> HEN =
            SynchedEntityData.defineId(PheasantEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FLYING =
            SynchedEntityData.defineId(PheasantEntity.class, EntityDataSerializers.BOOLEAN);

    /** How close a player it spots may come before it flushes, before concealment. */
    public static final double FLUSH_RADIUS = 9.0;
    private static final double PREDATOR_RADIUS = 6.0;
    private static final int THREAT_MEMORY = 100;

    /** The burst: speed away from the threat, and up. */
    private static final double BURST_SPEED = 0.6;
    private static final double BURST_LIFT = 0.75;
    /** Ticks it keeps climbing on beating wings before it starts to glide. */
    public static final int CLIMB_TICKS = 16;
    /** What its horizontal speed keeps per tick in flight: air drag alone would keep 0.91. */
    private static final double GLIDE_KEEP = 0.975;
    /** Its fastest fall while gliding. */
    private static final double GLIDE_SINK = -0.12;

    /** Blocks covered in one stride on foot: quick, short steps. */
    private static final float STRIDE = 0.45f;

    private int flightTicks;
    /** Client: when the current flight started, for the wingbeat. */
    private int flightStart;
    /** Client: how far through its strides it is (one per whole number), and its smoothed ground speed. */
    private float stride, strideO;
    private float pace, paceO;
    /** Client: how far into flight its body is, eased: wings out fast on the flush, folded slower on landing. */
    private float flight, flightO;

    public PheasantEntity(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    /** Natural spawns stay off when the server says so; spawn eggs always work. */
    public static boolean checkPheasantSpawnRules(EntityType<PheasantEntity> type, LevelAccessor level,
                                                  MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION) {
            if (!FletcherConfig.HUNT_NATURAL_SPAWNING.get()) return false;
        }
        return Animal.checkAnimalSpawnRules(type, level, reason, pos, random);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PheasantFlushGoal(this));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.0, stack -> stack.is(ModTags.Items.PHEASANT_FOOD), false));
        this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HEN, false);
        builder.define(FLYING, false);
    }

    public boolean isHen() {
        return this.entityData.get(HEN);
    }

    public void setHen(boolean hen) {
        this.entityData.set(HEN, hen);
    }

    public boolean isFlying() {
        return this.entityData.get(FLYING);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (FLYING.equals(key) && isFlying()) {
            flightStart = this.tickCount;
        }
    }

    /** Client: ticks since this flight began, for the wings. */
    public float ticksFlying(float partialTick) {
        return isFlying() ? this.tickCount - flightStart + partialTick : 0.0f;
    }

    /** How far into its flight pose it is, 0 on foot to 1 on the wing. */
    public float flight(float partialTick) {
        return Mth.lerp(partialTick, flightO, flight);
    }

    /** How many strides it has taken on foot: the fraction is where each leg is in its step. */
    public float stride(float partialTick) {
        return Mth.lerp(partialTick, strideO, stride);
    }

    /** Its ground speed, smoothed, in blocks a tick. */
    public float pace(float partialTick) {
        return Mth.lerp(partialTick, paceO, pace);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Hen", isHen());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setHen(tag.getBoolean("Hen"));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType reason, @Nullable SpawnGroupData data) {
        setHen(this.random.nextBoolean());
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ModTags.Items.PHEASANT_FOOD);
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        PheasantEntity chick = ModEntities.PHEASANT.get().create(level);
        if (chick != null) {
            chick.setHen(this.random.nextBoolean());
        }
        return chick;
    }

    // ---------------------------------------------------------------- wariness and flight

    /** Whatever hurt it lately, a fox, wolf or cat close by, or a player it spots close up. */
    public @Nullable LivingEntity findThreat() {
        LivingEntity hurtBy = getLastHurtByMob();
        if (hurtBy != null && hurtBy.isAlive() && this.tickCount - getLastHurtByMobTimestamp() < THREAT_MEMORY) {
            return hurtBy;
        }
        LivingEntity predator = this.level().getNearestEntity(
                this.level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(PREDATOR_RADIUS),
                        e -> (e instanceof Fox || e instanceof Ocelot || (e instanceof net.minecraft.world.entity.animal.Cat cat && !cat.isOrderedToSit())
                                || (e instanceof Wolf wolf && !wolf.isOrderedToSit()))),
                net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat(), this, getX(), getY(), getZ());
        if (predator != null) {
            return predator;
        }
        return Concealment.nearestNoticed(this, FLUSH_RADIUS, player -> !offersFood(player));
    }

    public boolean offersFood(Player player) {
        return player.isShiftKeyDown() && (isFood(player.getMainHandItem()) || isFood(player.getOffhandItem()));
    }

    /** Bursts up and away from {@code threat}. */
    public void flush(LivingEntity threat) {
        Vec3 away = position().subtract(threat.position()).multiply(1.0, 0.0, 1.0);
        if (away.lengthSqr() < 1.0E-4) {
            away = new Vec3(this.random.nextDouble() - 0.5, 0.0, this.random.nextDouble() - 0.5);
        }
        away = away.normalize();
        // A little sideways jink, so a flush isn't a straight line.
        away = away.yRot((this.random.nextFloat() - 0.5f) * 0.8f);
        setDeltaMovement(away.x * BURST_SPEED, BURST_LIFT, away.z * BURST_SPEED);
        setYRot((float) (Math.atan2(-away.x, away.z) * 180.0 / Math.PI));
        this.yBodyRot = getYRot();
        this.hasImpulse = true;
        getNavigation().stop();
        flightTicks = 1;
        this.entityData.set(FLYING, true);
        playSound(ModSounds.PHEASANT_FLUSH.get(), 1.0f, getVoicePitch());
        // A cock crows as he bursts up.
        if (!isHen() && !isBaby()) {
            playSound(ModSounds.PHEASANT_AMBIENT.get(), 1.0f, getVoicePitch());
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) {
            float moved = onGround() ? (float) Math.sqrt((getX() - xo) * (getX() - xo) + (getZ() - zo) * (getZ() - zo)) : 0.0f;
            paceO = pace;
            pace += (moved - pace) * 0.4f;
            strideO = stride;
            stride += moved / STRIDE;
            flightO = flight;
            flight = Mth.approach(flight, isFlying() ? 1.0f : 0.0f, isFlying() ? 0.5f : 0.25f);
            return;
        }
        if (flightTicks == 0) return;
        flightTicks++;
        Vec3 motion = getDeltaMovement();
        if (flightTicks > 3 && onGround()) {
            flightTicks = 0;
            this.entityData.set(FLYING, false);
            return;
        }
        if (flightTicks <= CLIMB_TICKS) {
            // Beating wings: hold the climb a little, keep the speed up.
            setDeltaMovement(motion.x / 0.91 * GLIDE_KEEP, Math.max(motion.y, 0.08), motion.z / 0.91 * GLIDE_KEEP);
        } else {
            setDeltaMovement(motion.x / 0.91 * GLIDE_KEEP, Math.max(motion.y, GLIDE_SINK), motion.z / 0.91 * GLIDE_KEEP);
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    // ---------------------------------------------------------------- sounds

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return isHen() ? null : ModSounds.PHEASANT_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.PHEASANT_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.PHEASANT_DEATH.get();
    }
}
