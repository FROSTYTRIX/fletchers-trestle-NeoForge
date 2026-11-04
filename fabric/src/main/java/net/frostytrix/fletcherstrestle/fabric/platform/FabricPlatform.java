package net.frostytrix.fletcherstrestle.fabric.platform;

import com.mojang.serialization.Codec;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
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
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public class FabricPlatform implements Platform {
    /** Stands in for NeoForge's entity persistent data. */
    private static final AttachmentType<CompoundTag> PERSISTENT_DATA = AttachmentRegistry.<CompoundTag>builder()
            .persistent(CompoundTag.CODEC)
            .initializer(CompoundTag::new)
            .buildAndRegister(FletcherTrestle.id("persistent_data"));

    @Nullable
    private static MinecraftServer server;

    /** Called from the entry point: keeps track of the running server. */
    public static void init() {
        ServerLifecycleEvents.SERVER_STARTING.register(s -> server = s);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> server = null);
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public boolean isDevelopment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public boolean isClient() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
    }

    @Override
    @Nullable
    public MinecraftServer currentServer() {
        return server;
    }

    @Override
    public CompoundTag persistentData(Entity entity) {
        return entity.getAttachedOrCreate(PERSISTENT_DATA);
    }

    @Override
    public boolean isFakePlayer(Player player) {
        return player instanceof FakePlayer;
    }

    @Override
    public SpawnEggItem spawnEgg(Supplier<? extends EntityType<? extends Mob>> type, int background, int highlight,
                                 Item.Properties properties) {
        return new SpawnEggItem(type.get(), background, highlight, properties);
    }

    @Override
    public int onArrowLoose(ItemStack bow, Level level, Player player, int charge, boolean hasAmmo) {
        return charge;
    }

    @Override
    public boolean canCropGrow(ServerLevel level, BlockPos pos, BlockState state, boolean grow) {
        return grow;
    }

    @Override
    public float cropGrowthSpeed(BlockState state, BlockGetter level, BlockPos pos) {
        return CropGrowth.speed(state, level, pos);
    }

    @Override
    public int lightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getLightEmission();
    }

    @Override
    @Nullable
    public net.minecraft.world.entity.MobSpawnType spawnType(Mob mob) {
        return FabricSpawnTypes.of(mob);
    }

    @Override
    @Nullable
    @SuppressWarnings("deprecation")
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(Mob mob, net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty, net.minecraft.world.entity.MobSpawnType reason,
            @Nullable net.minecraft.world.entity.SpawnGroupData data) {
        return mob.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override
    public net.minecraft.world.item.CreativeModeTab.Builder creativeTab(net.minecraft.resources.ResourceLocation after) {
        return net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup.builder();
    }

    @Override
    public boolean sendsEntitySpawnData() {
        return false;
    }

    @Override
    public void cropGrown(ServerLevel level, BlockPos pos, BlockState state) {
    }

    @Override
    public <T> DataAttachment<T> attachment(String name, Supplier<T> defaultValue, @Nullable Codec<T> codec,
                                            boolean copyOnDeath) {
        AttachmentRegistry.Builder<T> builder = AttachmentRegistry.<T>builder().initializer(defaultValue);
        if (codec != null) {
            builder.persistent(codec);
        }
        if (copyOnDeath) {
            builder.copyOnDeath();
        }
        AttachmentType<T> type = builder.buildAndRegister(FletcherTrestle.id(name));
        return new DataAttachment<>() {
            @Override
            public T get(Entity holder) {
                return holder.getAttachedOrCreate(type);
            }

            @Override
            public void set(Entity holder, T value) {
                holder.setAttached(type, value);
            }
        };
    }

    @Override
    public <R, T> DataMap<R, T> dataMap(ResourceKey<Registry<R>> registry, String name, Codec<T> codec, boolean synced) {
        return FabricDataMaps.create(registry, FletcherTrestle.id(name), codec);
    }
}
