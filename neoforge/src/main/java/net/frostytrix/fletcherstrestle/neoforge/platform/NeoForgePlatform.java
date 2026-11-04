package net.frostytrix.fletcherstrestle.neoforge.platform;

import com.mojang.serialization.Codec;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.platform.DataAttachment;
import net.frostytrix.fletcherstrestle.platform.DataMap;
import net.frostytrix.fletcherstrestle.platform.Platform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public class NeoForgePlatform implements Platform {
    private DeferredRegister<AttachmentType<?>> attachmentTypes;

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public boolean isDevelopment() {
        return !FMLEnvironment.production;
    }

    @Override
    public boolean isClient() {
        return FMLEnvironment.dist == Dist.CLIENT;
    }

    @Override
    @Nullable
    public MinecraftServer currentServer() {
        return ServerLifecycleHooks.getCurrentServer();
    }

    @Override
    public CompoundTag persistentData(Entity entity) {
        return entity.getPersistentData();
    }

    @Override
    public boolean isFakePlayer(Player player) {
        return player instanceof FakePlayer;
    }

    @Override
    public SpawnEggItem spawnEgg(Supplier<? extends EntityType<? extends Mob>> type, int background, int highlight,
                                 Item.Properties properties) {
        return new DeferredSpawnEggItem(type, background, highlight, properties);
    }

    @Override
    public int onArrowLoose(ItemStack bow, Level level, Player player, int charge, boolean hasAmmo) {
        return EventHooks.onArrowLoose(bow, level, player, charge, hasAmmo);
    }

    @Override
    public boolean canCropGrow(ServerLevel level, BlockPos pos, BlockState state, boolean grow) {
        return CommonHooks.canCropGrow(level, pos, state, grow);
    }

    @Override
    public float cropGrowthSpeed(BlockState state, BlockGetter level, BlockPos pos) {
        return CropGrowth.speed(state, level, pos);
    }

    @Override
    public int lightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getLightEmission(level, pos);
    }

    @Override
    @Nullable
    public net.minecraft.world.entity.MobSpawnType spawnType(Mob mob) {
        return mob.getSpawnType();
    }

    @Override
    @Nullable
    @SuppressWarnings("deprecation")
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(Mob mob, net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty, net.minecraft.world.entity.MobSpawnType reason,
            @Nullable net.minecraft.world.entity.SpawnGroupData data) {
        return net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(mob, level, difficulty, reason, data);
    }

    @Override
    public net.minecraft.world.item.CreativeModeTab.Builder creativeTab(net.minecraft.resources.ResourceLocation after) {
        return net.minecraft.world.item.CreativeModeTab.builder().withTabsBefore(after);
    }

    @Override
    public boolean sendsEntitySpawnData() {
        return true;
    }

    @Override
    public void cropGrown(ServerLevel level, BlockPos pos, BlockState state) {
        CommonHooks.fireCropGrowPost(level, pos, state);
    }

    @Override
    public synchronized <T> DataAttachment<T> attachment(String name, Supplier<T> defaultValue, @Nullable Codec<T> codec,
                                                         boolean copyOnDeath) {
        if (attachmentTypes == null) {
            attachmentTypes = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, FletcherTrestle.MOD_ID);
            attachmentTypes.register(modBus());
        }
        Supplier<AttachmentType<T>> type = attachmentTypes.register(name, () -> {
            AttachmentType.Builder<T> builder = AttachmentType.builder(defaultValue);
            if (codec != null) {
                builder.serialize(codec);
            }
            if (copyOnDeath) {
                builder.copyOnDeath();
            }
            return builder.build();
        });
        return new DataAttachment<>() {
            @Override
            public T get(Entity holder) {
                return holder.getData(type.get());
            }

            @Override
            public void set(Entity holder, T value) {
                holder.setData(type.get(), value);
            }
        };
    }

    @Override
    public <R, T> DataMap<R, T> dataMap(ResourceKey<Registry<R>> registry, String name, Codec<T> codec, boolean synced) {
        DataMapType.Builder<T, R> builder = DataMapType.builder(FletcherTrestle.id(name), registry, codec);
        if (synced) {
            builder.synced(codec, false);
        }
        DataMapType<R, T> type = builder.build();
        modBus().addListener((RegisterDataMapTypesEvent event) -> event.register(type));
        return holder -> holder.getData(type);
    }

    private static net.neoforged.bus.api.IEventBus modBus() {
        return ModList.get().getModContainerById(FletcherTrestle.MOD_ID).orElseThrow().getEventBus();
    }
}
