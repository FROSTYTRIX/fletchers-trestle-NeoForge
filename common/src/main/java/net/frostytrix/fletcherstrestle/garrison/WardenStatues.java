package net.frostytrix.fletcherstrestle.garrison;

import net.frostytrix.fletcherstrestle.block.ModBlocks;
import net.frostytrix.fletcherstrestle.block.custom.WardenStatueBlock;
import net.frostytrix.fletcherstrestle.block.entity.WardenStatueBlockEntity;
import net.frostytrix.fletcherstrestle.component.GarrisonOrders;
import net.frostytrix.fletcherstrestle.component.WardenData;
import net.frostytrix.fletcherstrestle.entity.ModEntities;
import net.frostytrix.fletcherstrestle.entity.custom.GarrisonGolemEntity;
import net.frostytrix.fletcherstrestle.platform.Services;
import net.frostytrix.fletcherstrestle.sound.ModSounds;
import net.frostytrix.fletcherstrestle.tags.ModTags;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * Building a Bolt Warden, and turning it from statue to warden and back.
 *
 * <p>A warden is built like an iron golem: a T whose middle is a {@code
 * #fletcherstrestle:garrison_golem_core} block (gold: its clockwork), with
 * {@code #fletcherstrestle:garrison_golem_body} blocks (stripped logs and woods)
 * either side of it and under it, and a carved pumpkin or jack o'lantern on
 * top. The two spots beside the pumpkin and the two beside the bottom log must
 * be free. Placing the pumpkin turns the lot into a statue, unwound, that
 * belongs to whoever placed it.</p>
 *
 * <p>A statue wound far enough comes to life ({@link #wake}); a warden whose
 * spring runs out turns back into one ({@link #freeze}).</p>
 */
public final class WardenStatues {

    /** The least spring a statue can be wound to and come to life. */
    public static final float MIN_TO_WAKE = 0.05f;
    /** How far from the pumpkin its placer can be and still be the builder. */
    private static final double BUILDER_RANGE = 16.0;

    /** The player whose use of an item on a block is being handled on this thread. */
    private static final ThreadLocal<Player> PLACER = new ThreadLocal<>();

    private WardenStatues() {
    }

    /** Runs {@code action} with {@code player} as the one placing blocks, so a statue it builds knows its builder. */
    public static <T> T asPlacer(Player player, Supplier<T> action) {
        Player previous = PLACER.get();
        PLACER.set(player);
        try {
            return action.get();
        } finally {
            if (previous == null) {
                PLACER.remove();
            } else {
                PLACER.set(previous);
            }
        }
    }

    /** The blocks of a build whose pumpkin is (or would be) at {@code head}. */
    private record Build(BlockPos head, BlockPos core, BlockPos stem, BlockPos armA, BlockPos armB) {
        List<BlockPos> blocks() {
            return List.of(head, core, stem, armA, armB);
        }
    }

    @Nullable
    private static Build find(BlockGetter level, BlockPos head) {
        BlockPos core = head.below();
        BlockPos stem = core.below();
        if (!level.getBlockState(core).is(ModTags.Blocks.GARRISON_GOLEM_CORE) || !isBody(level.getBlockState(stem))) {
            return null;
        }
        for (Direction side : new Direction[]{Direction.EAST, Direction.SOUTH}) {
            BlockPos armA = core.relative(side);
            BlockPos armB = core.relative(side.getOpposite());
            if (isBody(level.getBlockState(armA)) && isBody(level.getBlockState(armB))
                    && free(level, head.relative(side)) && free(level, head.relative(side.getOpposite()))
                    && free(level, stem.relative(side)) && free(level, stem.relative(side.getOpposite()))) {
                return new Build(head, core, stem, armA, armB);
            }
        }
        return null;
    }

    private static boolean isBody(BlockState state) {
        return state.is(ModTags.Blocks.GARRISON_GOLEM_BODY);
    }

    private static boolean free(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).canBeReplaced();
    }

    /** Whether a pumpkin set at {@code head} would finish a build: what lets a dispenser place one there. */
    public static boolean canBuild(BlockGetter level, BlockPos head) {
        return find(level, head) != null;
    }

    /**
     * Turns the build under the pumpkin just placed at {@code head} into a
     * statue, and returns whether there was one.
     */
    public static boolean tryBuild(Level level, BlockPos head) {
        if (level.isClientSide) return false;
        Build build = find(level, head);
        if (build == null) return false;

        BlockState pumpkin = level.getBlockState(head);
        Direction facing = pumpkin.hasProperty(HorizontalDirectionalBlock.FACING)
                ? pumpkin.getValue(HorizontalDirectionalBlock.FACING) : Direction.SOUTH;
        BlockState stem = level.getBlockState(build.stem());
        String wood = GarrisonGolemEntity.woodOf(stem, level, build.stem());

        Player placer = PLACER.get();
        boolean builder = placer instanceof ServerPlayer && placer.level() == level && placer.isAlive()
                && !Services.PLATFORM.isFakePlayer(placer)
                && placer.distanceToSqr(head.getCenter()) <= BUILDER_RANGE * BUILDER_RANGE;

        for (BlockPos pos : build.blocks()) {
            BlockState old = level.getBlockState(pos);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(old));
        }
        BlockState statue = ModBlocks.WARDEN_STATUE.get().defaultBlockState()
                .setValue(WardenStatueBlock.FACING, facing)
                .setValue(WardenStatueBlock.POSE, WardenPose.ATTENTION);
        level.setBlock(build.stem(), statue, Block.UPDATE_ALL);
        level.setBlock(build.core(), statue.setValue(WardenStatueBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        if (level.getBlockEntity(build.stem()) instanceof WardenStatueBlockEntity entity) {
            entity.setBuild(wood, BuiltInRegistries.BLOCK.getKey(stem.getBlock()),
                    builder ? placer.getUUID() : null, builder ? placer.getGameProfile().getName() : "");
        }
        for (BlockPos pos : build.blocks()) {
            level.blockUpdated(pos, Blocks.AIR);
        }
        level.gameEvent(builder ? placer : null, GameEvent.BLOCK_PLACE, build.stem());
        level.playSound(null, build.core(), ModSounds.GARRISON_ASSEMBLE.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
        return true;
    }

    /**
     * Brings the statue whose lower half is at {@code base} to life with this
     * much spring. An unclaimed one becomes {@code winder}'s.
     */
    @Nullable
    public static GarrisonGolemEntity wake(ServerLevel level, BlockPos base, float spring, @Nullable ServerPlayer winder) {
        BlockState lower = level.getBlockState(base);
        if (!lower.is(ModBlocks.WARDEN_STATUE.get()) || !WardenStatueBlock.isLower(lower)
                || !(level.getBlockEntity(base) instanceof WardenStatueBlockEntity statue)) {
            return null;
        }
        GarrisonGolemEntity golem = ModEntities.GARRISON_GOLEM.get().create(level);
        if (golem == null) return null;
        WardenData data = statue.data();
        GarrisonOrders orders = statue.getOrders();
        Component name = statue.getCustomName();
        WardenPose pose = lower.getValue(WardenStatueBlock.POSE);
        float yaw = lower.getValue(WardenStatueBlock.FACING).toYRot();

        // The top half goes first, without telling the bottom one, which would break and drop.
        level.setBlock(base.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(base, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);

        golem.moveTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5, yaw, 0.0f);
        golem.setYHeadRot(yaw);
        golem.yBodyRot = yaw;
        golem.yBodyRotO = yaw;
        golem.yHeadRotO = yaw;
        Services.PLATFORM.finalizeSpawn(golem, level, level.getCurrentDifficultyAt(base), MobSpawnType.MOB_SUMMONED, null);
        golem.applyWardenData(data);
        golem.setOrders(orders);
        if (name != null) {
            golem.setCustomName(name);
        }
        if (golem.getOwner() == null && winder != null && !Services.PLATFORM.isFakePlayer(winder)) {
            golem.setOwner(winder);
        }
        golem.setHome(base);
        golem.setSpring(spring);
        golem.setRisingFrom(pose);
        level.addFreshEntity(golem);
        level.playSound(null, base, ModSounds.GARRISON_WOUND.get(), SoundSource.NEUTRAL, 1.0f, 1.0f);
        for (ServerPlayer nearby : level.getEntitiesOfClass(ServerPlayer.class, golem.getBoundingBox().inflate(5.0))) {
            CriteriaTriggers.SUMMONED_ENTITY.trigger(nearby, golem);
        }
        return golem;
    }

    /**
     * Turns a run-down warden into a statue where it stands, slumped, and
     * returns whether there was room for one.
     */
    public static boolean freeze(GarrisonGolemEntity golem) {
        Level level = golem.level();
        if (level.isClientSide || golem.isRemoved()) return false;
        BlockPos base = golem.blockPosition();
        if (!roomFor(level, base)) {
            // Standing on a slab or a path, its feet are in that block.
            base = base.above();
            if (!roomFor(level, base) || golem.getY() < base.getY() - 0.6) return false;
        }
        Direction facing = Direction.fromYRot(golem.getYRot());
        BlockState statue = ModBlocks.WARDEN_STATUE.get().defaultBlockState()
                .setValue(WardenStatueBlock.FACING, facing)
                .setValue(WardenStatueBlock.POSE, WardenPose.RUN_DOWN);
        level.setBlock(base, statue, Block.UPDATE_ALL);
        level.setBlock(base.above(), statue.setValue(WardenStatueBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        if (level.getBlockEntity(base) instanceof WardenStatueBlockEntity entity) {
            entity.copyFrom(golem);
        }
        level.gameEvent(golem, GameEvent.BLOCK_PLACE, base);
        if (golem.isLeashed()) {
            golem.dropLeash(true, true);
        }
        golem.discard();
        return true;
    }

    private static boolean roomFor(Level level, BlockPos base) {
        return base.getY() >= level.getMinBuildHeight() && base.getY() < level.getMaxBuildHeight() - 1
                && free(level, base) && free(level, base.above())
                && level.getFluidState(base).isEmpty() && level.getFluidState(base.above()).isEmpty();
    }
}
