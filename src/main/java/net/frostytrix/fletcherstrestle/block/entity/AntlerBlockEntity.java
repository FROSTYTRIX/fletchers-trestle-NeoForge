package net.frostytrix.fletcherstrestle.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The plank a wall-mounted antler's plaque is made from, if it has one. Synced
 * so the renderer can draw the plaque in that wood.
 */
public class AntlerBlockEntity extends BlockEntity {

    private ItemStack plaque = ItemStack.EMPTY;

    public AntlerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ANTLER_BE.get(), pos, state);
    }

    public ItemStack getPlaque() {
        return plaque;
    }

    public void setPlaque(ItemStack stack) {
        this.plaque = stack;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        // Always written, even empty: an empty update tag never reaches the client,
        // so taking the plaque off wouldn't show.
        tag.put("Plaque", plaque.isEmpty() ? new CompoundTag() : plaque.save(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        plaque = tag.contains("Plaque") ? ItemStack.parseOptional(registries, tag.getCompound("Plaque")) : ItemStack.EMPTY;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
