package net.frostytrix.fletcherstrestle.neoforge.mixin;

import net.frostytrix.fletcherstrestle.block.entity.ArrowSlitBlockEntity;
import net.frostytrix.fletcherstrestle.client.model.ArrowSlitBakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Objects;

/** Hands an arrow slit's disguise to its model as NeoForge model data, and refreshes it when an update changes it. */
@Mixin(ArrowSlitBlockEntity.class)
public abstract class ArrowSlitModelDataMixin extends BlockEntity {
    private ArrowSlitModelDataMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Shadow
    public abstract BlockState getMimic();

    @Override
    public ModelData getModelData() {
        return ModelData.builder().with(ArrowSlitBakedModel.MIMIC, getMimic()).build();
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider lookup) {
        BlockState previous = getMimic();
        super.onDataPacket(connection, packet, lookup);
        if (level != null && level.isClientSide() && !Objects.equals(previous, getMimic())) {
            requestModelDataUpdate();
            ((ArrowSlitBlockEntity) (Object) this).onMimicSynced();
        }
    }
}
