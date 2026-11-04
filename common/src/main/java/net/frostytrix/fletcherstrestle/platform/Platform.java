package net.frostytrix.fletcherstrestle.platform;

import com.mojang.serialization.Codec;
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

/** Loader hooks that don't fit anywhere else. */
public interface Platform {
    boolean isModLoaded(String modId);

    /** True when running from the development workspace, not an installed jar. */
    boolean isDevelopment();

    /** True in the game client (singleplayer included), false on a dedicated server. */
    boolean isClient();

    /** The running server, if this side has one. */
    @Nullable
    MinecraftServer currentServer();

    /** Saved flags of the mod's own on an entity: NeoForge's persistent data, a Fabric data attachment. */
    CompoundTag persistentData(Entity entity);

    /** A player another mod is faking (machines and the like), not a person. */
    boolean isFakePlayer(Player player);

    SpawnEggItem spawnEgg(Supplier<? extends EntityType<? extends Mob>> type, int background, int highlight,
                          Item.Properties properties);

    /** Lets other mods change a bow's charge as it looses, or cancel the shot with a negative charge. */
    int onArrowLoose(ItemStack bow, Level level, Player player, int charge, boolean hasAmmo);

    /** Lets other mods (seasons, say) stop a crop growing. {@code grow} is the crop's own roll. */
    boolean canCropGrow(ServerLevel level, BlockPos pos, BlockState state, boolean grow);

    /** How fast a crop grows here, from its farmland and neighbours (NeoForge lets modded farmland count). */
    float cropGrowthSpeed(BlockState state, BlockGetter level, BlockPos pos);

    /** Light a block gives off where it stands (NeoForge lets blocks vary it by position). */
    int lightEmission(BlockState state, BlockGetter level, BlockPos pos);

    /** How a mob came to be (natural, a spawner, a command); null if it was never finalized, as /summon with NBT. */
    @Nullable
    net.minecraft.world.entity.MobSpawnType spawnType(Mob mob);

    /** Finishes spawning a mob (equipment, variants) the way a spawn egg would, letting other mods join in. */
    @Nullable
    net.minecraft.world.entity.SpawnGroupData finalizeSpawn(Mob mob, net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty, net.minecraft.world.entity.MobSpawnType reason,
            @Nullable net.minecraft.world.entity.SpawnGroupData data);

    /** A creative tab builder; NeoForge places the tab after {@code after}. */
    net.minecraft.world.item.CreativeModeTab.Builder creativeTab(net.minecraft.resources.ResourceLocation after);

    /** Whether entities can send extra data with their spawn packet (NeoForge's IEntityWithComplexSpawn). */
    boolean sendsEntitySpawnData();

    /** Tells other mods a crop grew. */
    void cropGrown(ServerLevel level, BlockPos pos, BlockState state);

    /**
     * A value kept on entities. Saved with the entity when it has a codec, and carried over to a
     * respawned player when {@code copyOnDeath}. Create attachments while the mod loads.
     */
    <T> DataAttachment<T> attachment(String name, Supplier<T> defaultValue, @Nullable Codec<T> codec, boolean copyOnDeath);

    /** A data map of the mod's on a registry; {@code synced} sends it to clients too. Create while the mod loads. */
    <R, T> DataMap<R, T> dataMap(ResourceKey<Registry<R>> registry, String name, Codec<T> codec,
                                 boolean synced);
}
