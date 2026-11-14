package net.frostytrix.fletcherstrestle.entity.custom;

import net.frostytrix.fletcherstrestle.config.FletcherConfig;
import net.frostytrix.fletcherstrestle.entity.ModEntities;
import net.frostytrix.fletcherstrestle.entity.ai.deer.DeerFleeGoal;
import net.frostytrix.fletcherstrestle.entity.ai.deer.DeerGrazeGoal;
import net.frostytrix.fletcherstrestle.entity.ai.deer.DeerWatchGoal;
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
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/**
 * A wary deer. Bucks carry antlers, does and fawns don't.
 *
 * <p>It watches a player it spots from a distance and bolts, tail up, from one
 * that comes closer, from wolves and from anything that hurt it; the rest of the
 * herd runs with it. How far it spots a player depends on their
 * {@link Concealment}. Someone sneaking up with food in hand is let close enough
 * to feed it.</p>
 */
public class DeerEntity extends Animal {

    private static final EntityDataAccessor<Boolean> BUCK =
            SynchedEntityData.defineId(DeerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ALERT =
            SynchedEntityData.defineId(DeerEntity.class, EntityDataSerializers.BOOLEAN);

    /** Entity event that starts the grazing animation, as a sheep's does. */
    public static final byte EVENT_GRAZE = 10;
    public static final int GRAZE_TICKS = 40;

    /** How close a player it spots may come before it runs, in blocks, before concealment. */
    public static final double FLEE_RADIUS = 14.0;
    /** How far off it spots and watches a player, before concealment. */
    public static final double WATCH_RADIUS = 26.0;
    private static final double WOLF_RADIUS = 12.0;
    /** How far the alarm carries to the rest of the herd. */
    private static final double HERD_RADIUS = 16.0;
    /** How long being hurt, or the herd's alarm, keeps it running from something. */
    public static final int THREAT_MEMORY = 100;

    /** Blocks covered in one stride, walking and at a full gallop: the legs keep pace with the ground. */
    private static final float WALK_STRIDE = 1.4f;
    private static final float GALLOP_STRIDE = 3.0f;
    /** Ground speed, in blocks a tick, where the walk starts to break into a gallop, and where it has. */
    private static final float GALLOP_FROM = 0.14f;
    private static final float GALLOP_TO = 0.26f;

    /** Client: ticks left of the grazing animation. */
    private int grazeTicks;
    /** Client: how far through its strides it is (one per whole number), its smoothed ground speed, and its gait. */
    private float stride, strideO;
    private float pace, paceO;
    private float gallop, gallopO;
    /** Client: how alert it looks, eased so the head comes up and goes down over a few ticks. */
    private float alertness, alertnessO;
    /** What the herd is running from, passed on by the deer that saw it first. */
    @Nullable
    private LivingEntity alarm;
    private int alarmTicks;

    public DeerEntity(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    /** Natural spawns stay off when the server says so; spawn eggs always work. */
    public static boolean checkDeerSpawnRules(EntityType<DeerEntity> type, LevelAccessor level, MobSpawnType reason,
                                              BlockPos pos, RandomSource random) {
        if (reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION) {
            if (!FletcherConfig.HUNT_NATURAL_SPAWNING.get()) return false;
        }
        return Animal.checkAnimalSpawnRules(type, level, reason, pos, random);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new DeerFleeGoal(this));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        this.goalSelector.addGoal(3, new TemptGoal(this, 0.9, stack -> stack.is(ModTags.Items.DEER_FOOD), false));
        this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        this.goalSelector.addGoal(5, new DeerWatchGoal(this));
        this.goalSelector.addGoal(6, new DeerGrazeGoal(this));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BUCK, false);
        builder.define(ALERT, false);
    }

    public boolean isBuck() {
        return this.entityData.get(BUCK);
    }

    public void setBuck(boolean buck) {
        this.entityData.set(BUCK, buck);
    }

    /** Head up and watching, or running: the model raises the head and flags the tail. */
    public boolean isAlert() {
        return this.entityData.get(ALERT);
    }

    public void setAlert(boolean alert) {
        this.entityData.set(ALERT, alert);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Buck", isBuck());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setBuck(tag.getBoolean("Buck"));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType reason, @Nullable SpawnGroupData data) {
        setBuck(this.random.nextBoolean());
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ModTags.Items.DEER_FOOD);
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        DeerEntity fawn = ModEntities.DEER.get().create(level);
        if (fawn != null) {
            fawn.setBuck(this.random.nextBoolean());
        }
        return fawn;
    }

    // ---------------------------------------------------------------- wariness

    /**
     * What this deer should be running from, if anything: whatever hurt it
     * lately, the herd's alarm, a wolf close by, or the nearest player it spots
     * close up. A player sneaking up with its food in hand doesn't count.
     */
    public @Nullable LivingEntity findThreat() {
        LivingEntity hurtBy = getLastHurtByMob();
        if (hurtBy != null && hurtBy.isAlive() && this.tickCount - getLastHurtByMobTimestamp() < THREAT_MEMORY) {
            return hurtBy;
        }
        if (alarm != null && alarmTicks > 0 && alarm.isAlive()) {
            return alarm;
        }
        Wolf wolf = this.level().getNearestEntity(Wolf.class,
                net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat().range(WOLF_RADIUS),
                this, getX(), getY(), getZ(), getBoundingBox().inflate(WOLF_RADIUS));
        if (wolf != null && !wolf.isOrderedToSit()) {
            return wolf;
        }
        return Concealment.nearestNoticed(this, FLEE_RADIUS, player -> !offersFood(player));
    }

    /** Sneaking up holding something it eats. */
    public boolean offersFood(Player player) {
        return player.isShiftKeyDown() && (isFood(player.getMainHandItem()) || isFood(player.getOffhandItem()));
    }

    /** Called by a deer of the same herd that has just seen {@code threat}. */
    public void alarm(LivingEntity threat) {
        this.alarm = threat;
        this.alarmTicks = THREAT_MEMORY;
    }

    /** Passes the alarm to every other deer within earshot. */
    public void alarmHerd(LivingEntity threat) {
        for (DeerEntity other : this.level().getEntitiesOfClass(DeerEntity.class,
                getBoundingBox().inflate(HERD_RADIUS), deer -> deer != this)) {
            other.alarm(threat);
        }
    }

    /** A deer killed outright never gets to run, so the herd takes the alarm from its fall. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide() && source.getEntity() instanceof LivingEntity killer && killer != this) {
            alarmHerd(killer);
        }
    }

    // ---------------------------------------------------------------- ticking and animation

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) {
            grazeTicks = Math.max(0, grazeTicks - 1);
            float moved = (float) Math.sqrt((getX() - xo) * (getX() - xo) + (getZ() - zo) * (getZ() - zo));
            paceO = pace;
            pace += (moved - pace) * 0.35f;
            gallopO = gallop;
            gallop = Mth.clamp((pace - GALLOP_FROM) / (GALLOP_TO - GALLOP_FROM), 0.0f, 1.0f);
            strideO = stride;
            stride += moved / Mth.lerp(gallop, WALK_STRIDE, GALLOP_STRIDE);
            alertnessO = alertness;
            alertness = Mth.approach(alertness, isAlert() ? 1.0f : 0.0f, 0.2f);
        } else if (alarmTicks > 0 && --alarmTicks == 0) {
            alarm = null;
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_GRAZE) {
            grazeTicks = GRAZE_TICKS;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** How many strides it has taken: the fraction is where each leg is in its step. */
    public float stride(float partialTick) {
        return Mth.lerp(partialTick, strideO, stride);
    }

    /** Its ground speed, smoothed, in blocks a tick. */
    public float pace(float partialTick) {
        return Mth.lerp(partialTick, paceO, pace);
    }

    /** How alert it looks, 0 to 1: up over five ticks when it notices something, down over five after. */
    public float alertness(float partialTick) {
        return Mth.lerp(partialTick, alertnessO, alertness);
    }

    /** How far its walk has broken into a gallop, 0 to 1. */
    public float gallop(float partialTick) {
        return Mth.lerp(partialTick, gallopO, gallop);
    }

    /** How far the head is lowered to graze, 0 to 1: down over four ticks, up over four. */
    public float grazeAmount(float partialTick) {
        if (grazeTicks <= 0) return 0.0f;
        float t = grazeTicks - partialTick;
        return Mth.clamp(Math.min(t, GRAZE_TICKS - t) / 4.0f, 0.0f, 1.0f);
    }

    // ---------------------------------------------------------------- sounds

    /** Deer are quiet; only a fawn bleats now and then, calling for its mother. */
    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return isBaby() ? ModSounds.DEER_AMBIENT.get() : null;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.DEER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.DEER_DEATH.get();
    }

    /** A fawn's voice is high, a doe's in between, and a buck's deep: his bawls and snorts come out low. */
    @Override
    public float getVoicePitch() {
        float base = isBaby() ? 1.3f : isBuck() ? 0.72f : 0.95f;
        return base + this.random.nextFloat() * 0.1f;
    }
}
