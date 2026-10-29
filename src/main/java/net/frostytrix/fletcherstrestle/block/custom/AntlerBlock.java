package net.frostytrix.fletcherstrestle.block.custom;

import com.mojang.serialization.MapCodec;
import net.frostytrix.fletcherstrestle.block.entity.AntlerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Antlers set down as decoration. One is a shed, lying on the ground or shown
 * flat on a wall; use a second on it to make a trophy rack, both antlers on a
 * skull cap as they grew, mounted on the wall or set on the ground.
 *
 * <p>Use planks on a wall mount to back it with a plaque in that wood, and an
 * axe to take the plaque off again. The antlers are drawn by
 * {@code AntlerRenderer} with the same model as the item.</p>
 */
public class AntlerBlock extends FaceAttachedHorizontalDirectionalBlock implements EntityBlock {

    public static final MapCodec<AntlerBlock> CODEC = simpleCodec(AntlerBlock::new);
    public static final int MAX_ANTLERS = 2;
    public static final IntegerProperty ANTLERS = IntegerProperty.create("antlers", 1, MAX_ANTLERS);

    private static final VoxelShape FLOOR = Block.box(2, 0, 2, 14, 3, 14);
    private static final VoxelShape FLOOR_RACK = Block.box(1, 0, 1, 15, 14, 15);
    private static final VoxelShape RACK_NORTH = Block.box(1, 1, 7, 15, 16, 16);
    private static final VoxelShape RACK_SOUTH = Block.box(1, 1, 0, 15, 16, 9);
    private static final VoxelShape RACK_WEST = Block.box(7, 1, 1, 16, 16, 15);
    private static final VoxelShape RACK_EAST = Block.box(0, 1, 1, 9, 16, 15);
    private static final VoxelShape WALL_NORTH = Block.box(2, 1, 12, 14, 15, 16);
    private static final VoxelShape WALL_SOUTH = Block.box(2, 1, 0, 14, 15, 4);
    private static final VoxelShape WALL_WEST = Block.box(12, 1, 2, 16, 15, 14);
    private static final VoxelShape WALL_EAST = Block.box(0, 1, 2, 4, 15, 14);

    public AntlerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACE, AttachFace.FLOOR)
                .setValue(FACING, Direction.NORTH).setValue(ANTLERS, 1));
    }

    @Override
    protected MapCodec<? extends FaceAttachedHorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACE, FACING, ANTLERS);
    }

    /** On the ground or on a wall, never hanging from a ceiling; onto an antler already there, a pair. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState existing = context.getLevel().getBlockState(context.getClickedPos());
        if (existing.is(this)) {
            return existing.setValue(ANTLERS, Math.min(MAX_ANTLERS, existing.getValue(ANTLERS) + 1));
        }
        for (Direction direction : context.getNearestLookingDirections()) {
            BlockState state;
            if (direction == Direction.DOWN) {
                state = defaultBlockState().setValue(FACE, AttachFace.FLOOR)
                        .setValue(FACING, context.getHorizontalDirection());
            } else if (direction.getAxis().isHorizontal()) {
                state = defaultBlockState().setValue(FACE, AttachFace.WALL).setValue(FACING, direction.getOpposite());
            } else {
                continue;
            }
            if (state.canSurvive(context.getLevel(), context.getClickedPos())) {
                return state;
            }
        }
        return null;
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return !context.isSecondaryUseActive() && context.getItemInHand().is(asItem())
                && state.getValue(ANTLERS) < MAX_ANTLERS || super.canBeReplaced(state, context);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean rack = state.getValue(ANTLERS) > 1;
        if (state.getValue(FACE) != AttachFace.WALL) {
            return rack ? FLOOR_RACK : FLOOR;
        }
        return switch (state.getValue(FACING)) {
            case SOUTH -> rack ? RACK_SOUTH : WALL_SOUTH;
            case WEST -> rack ? RACK_WEST : WALL_WEST;
            case EAST -> rack ? RACK_EAST : WALL_EAST;
            default -> rack ? RACK_NORTH : WALL_NORTH;
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(FACE) != AttachFace.WALL || !(level.getBlockEntity(pos) instanceof AntlerBlockEntity mount)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (mount.getPlaque().isEmpty() && stack.is(ItemTags.PLANKS)) {
            if (!level.isClientSide) {
                mount.setPlaque(stack.copyWithCount(1));
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0f, 1.0f);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!mount.getPlaque().isEmpty() && stack.getItem() instanceof AxeItem) {
            if (!level.isClientSide) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, mount.getPlaque());
                mount.setPlaque(ItemStack.EMPTY);
                level.playSound(null, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1.0f, 1.0f);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof AntlerBlockEntity mount
                && !mount.getPlaque().isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), mount.getPlaque());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AntlerBlockEntity(pos, state);
    }
}
