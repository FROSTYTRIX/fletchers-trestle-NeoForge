package net.frostytrix.fletcherstrestle.block.custom;

import com.mojang.serialization.MapCodec;
import net.frostytrix.fletcherstrestle.block.entity.ModBlockEntities;
import net.frostytrix.fletcherstrestle.block.entity.WardenStatueBlockEntity;
import net.frostytrix.fletcherstrestle.entity.custom.GarrisonGolemEntity;
import net.frostytrix.fletcherstrestle.garrison.WardenPose;
import net.frostytrix.fletcherstrestle.garrison.WardenWinding;
import net.frostytrix.fletcherstrestle.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A Bolt Warden that isn't wound: a statue, two blocks tall like a door, with the
 * warden kept in its lower half's block entity.
 *
 * <p>Building a warden (stripped logs, a gold block for its clockwork, a carved
 * pumpkin on top) makes one, standing to attention; a warden whose spring runs
 * out turns back into one, slumped. Empty-handed, use it to wind it up, or sneak
 * and use it to change its pose. Planks patch it up, as they do the warden.
 * Broken, it drops as an item that keeps the warden, so wardens can be moved.</p>
 */
public class WardenStatueBlock extends HorizontalDirectionalBlock implements EntityBlock {

    public static final MapCodec<WardenStatueBlock> CODEC = simpleCodec(WardenStatueBlock::new);
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final EnumProperty<WardenPose> POSE = EnumProperty.create("pose", WardenPose.class);

    // Facing north or south, its shoulders run east-west.
    private static final VoxelShape LOWER_NS = Block.box(1, 0, 4, 15, 16, 12);
    private static final VoxelShape LOWER_EW = Block.box(4, 0, 1, 12, 16, 15);
    private static final VoxelShape UPPER_NS = Block.box(1, 0, 4, 15, 15, 12);
    private static final VoxelShape UPPER_EW = Block.box(4, 0, 1, 12, 15, 15);

    public WardenStatueBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(HALF, DoubleBlockHalf.LOWER).setValue(POSE, WardenPose.ATTENTION));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, POSE);
    }

    public static boolean isLower(BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER;
    }

    /** Where the statue's lower half, and its block entity, are. */
    public static BlockPos base(BlockState state, BlockPos pos) {
        return isLower(state) ? pos : pos.below();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean eastWest = state.getValue(FACING).getAxis() == Direction.Axis.X;
        if (isLower(state)) {
            return eastWest ? LOWER_EW : LOWER_NS;
        }
        return eastWest ? UPPER_EW : UPPER_NS;
    }

    /** Drawn by its block-entity renderer, both halves at once from the lower one. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    // ---------------- placing and breaking ----------------

    /** It faces whoever sets it down, and needs room for its top half. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (pos.getY() >= level.getMaxBuildHeight() - 1 || !level.getBlockState(pos.above()).canBeReplaced(context)) {
            return null;
        }
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    /** Each half goes when the other does, and follows its facing and pose. */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
                                     BlockPos pos, BlockPos neighbourPos) {
        DoubleBlockHalf half = state.getValue(HALF);
        if (direction.getAxis() == Direction.Axis.Y && (half == DoubleBlockHalf.LOWER) == (direction == Direction.UP)) {
            return neighbour.is(this) && neighbour.getValue(HALF) != half
                    ? neighbour.setValue(HALF, half) : Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    /**
     * Only the lower half drops the statue. In survival, breaking the top half
     * takes the lower one with it, which drops it; in creative nothing drops.
     */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && !isLower(state)) {
            BlockPos below = pos.below();
            BlockState lower = level.getBlockState(below);
            if (lower.is(this) && isLower(lower)) {
                level.setBlock(below, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, LevelEvent.PARTICLES_DESTROY_BLOCK, below, Block.getId(lower));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    // ---------------- block entity ----------------

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isLower(state) ? new WardenStatueBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide && type == ModBlockEntities.WARDEN_STATUE_BE.get()
                ? (lvl, pos, st, be) -> ((WardenStatueBlockEntity) be).clientTick() : null;
    }

    // ---------------- using it ----------------

    @Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (held.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!held.is(ItemTags.PLANKS) || !(level.getBlockEntity(base(state, pos)) instanceof WardenStatueBlockEntity statue)
                || !statue.isDamaged()) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel server) {
            statue.repair(GarrisonGolemEntity.REPAIR_AMOUNT);
            server.playSound(null, pos, ModSounds.GARRISON_REPAIR.get(), SoundSource.BLOCKS, 1.0f,
                    1.0f + (server.random.nextFloat() - server.random.nextFloat()) * 0.2f);
            if (held.getItem() instanceof BlockItem plank) {
                BlockPos at = base(state, pos);
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, plank.getBlock().defaultBlockState()),
                        at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5, 12, 0.3, 0.5, 0.3, 0.1);
            }
            held.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos base = base(state, pos);
        if (!(level.getBlockEntity(base) instanceof WardenStatueBlockEntity statue)) {
            return InteractionResult.PASS;
        }
        if (player.isSecondaryUseActive()) {
            if (!level.isClientSide) {
                // The top half follows the bottom one's pose.
                BlockState lower = level.getBlockState(base);
                level.setBlock(base, lower.setValue(POSE, lower.getValue(POSE).next()), Block.UPDATE_ALL);
                level.playSound(null, base, ModSounds.GARRISON_POSE.get(), SoundSource.BLOCKS, 1.0f,
                        0.9f + level.random.nextFloat() * 0.2f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            WardenWinding.begin(serverPlayer, statue);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
