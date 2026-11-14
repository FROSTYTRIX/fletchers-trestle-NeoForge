package net.frostytrix.fletcherstrestle.block.entity;

import net.frostytrix.fletcherstrestle.component.GarrisonOrders;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.component.WardenData;
import net.frostytrix.fletcherstrestle.entity.custom.GarrisonGolemEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Crackiness;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * The warden inside a Bolt Warden statue: its wood, the logs it drops, its
 * health, who it serves, its name and its orders. All of it goes onto the statue's item when
 * the statue is broken, and back into the block when it's set down, and it
 * becomes the warden again when the statue is wound.
 *
 * <p>While someone winds it, its key turns: that is synced, but never saved.</p>
 */
public class WardenStatueBlockEntity extends BlockEntity {

    private String wood = "oak";
    @Nullable
    private ResourceLocation logs;
    private float health = WardenData.MAX_HEALTH;
    @Nullable
    private UUID owner;
    private String ownerName = "";
    @Nullable
    private Component customName;
    private GarrisonOrders orders = GarrisonOrders.NONE;
    private boolean winding;

    // Client: the key's spin.
    private float keyAngle;
    private float keyAngleO;
    private float keySpeed;

    public WardenStatueBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WARDEN_STATUE_BE.get(), pos, state);
    }

    // ---------------- the warden ----------------

    public String getWood() {
        return wood;
    }

    @Nullable
    public ResourceLocation getLogs() {
        return logs;
    }

    public float getHealth() {
        return health;
    }

    @Nullable
    public UUID getOwner() {
        return owner;
    }

    public String getOwnerName() {
        return ownerName;
    }

    @Nullable
    public Component getCustomName() {
        return customName;
    }

    public GarrisonOrders getOrders() {
        return orders;
    }

    public void setOrders(GarrisonOrders orders) {
        this.orders = orders;
        changed();
    }

    public WardenData data() {
        return new WardenData(wood, Optional.ofNullable(logs), health, Optional.ofNullable(owner), ownerName);
    }

    public void setData(WardenData data) {
        this.wood = GarrisonGolemEntity.WOODS.containsKey(data.wood()) ? data.wood() : "oak";
        this.logs = data.logs().orElse(null);
        this.health = Mth.clamp(data.health(), 1.0f, WardenData.MAX_HEALTH);
        this.owner = data.owner().orElse(null);
        this.ownerName = data.ownerName();
        changed();
    }

    /** A statue just built: its wood and logs, and whoever built it. */
    public void setBuild(String wood, ResourceLocation logs, @Nullable UUID owner, String ownerName) {
        setData(new WardenData(wood, Optional.of(logs), WardenData.MAX_HEALTH, Optional.ofNullable(owner), ownerName));
    }

    /** A warden that ran down becomes this statue, keeping its wood, cracks, owner, name and orders. */
    public void copyFrom(GarrisonGolemEntity golem) {
        setData(golem.wardenData());
        this.customName = golem.getCustomName();
        this.orders = golem.getOrders();
        changed();
    }

    public void setCustomName(@Nullable Component name) {
        this.customName = name;
        setChanged();
    }

    public Crackiness.Level getCrackiness() {
        return Crackiness.GOLEM.byFraction(health / WardenData.MAX_HEALTH);
    }

    public boolean isDamaged() {
        return health < WardenData.MAX_HEALTH;
    }

    public void repair(float amount) {
        health = Math.min(WardenData.MAX_HEALTH, health + amount);
        changed();
    }

    /** Shows the key turning while someone winds it. */
    public void setWinding(boolean winding) {
        if (this.winding != winding) {
            this.winding = winding;
            changed();
        }
    }

    public boolean isWinding() {
        return winding;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // ---------------- client ----------------

    public void clientTick() {
        keyAngleO = keyAngle;
        keySpeed += ((winding ? 0.55f : 0.0f) - keySpeed) * 0.15f;
        keyAngle += keySpeed;
        if (keyAngle > Mth.TWO_PI) {
            keyAngle -= Mth.TWO_PI;
            keyAngleO -= Mth.TWO_PI;
        }
    }

    public float keyAngle(float partial) {
        return Mth.lerp(partial, keyAngleO, keyAngle);
    }

    // ---------------- save, sync and the item ----------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("Wood", wood);
        if (logs != null) {
            tag.putString("Logs", logs.toString());
        }
        tag.putFloat("Health", health);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        if (!ownerName.isEmpty()) {
            tag.putString("OwnerName", ownerName);
        }
        if (customName != null) {
            tag.putString("CustomName", Component.Serializer.toJson(customName, registries));
        }
        if (!orders.isEmpty()) {
            GarrisonOrders.CODEC.encodeStart(NbtOps.INSTANCE, orders).ifSuccess(encoded -> tag.put("Orders", encoded));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Wood")) {
            wood = GarrisonGolemEntity.WOODS.containsKey(tag.getString("Wood")) ? tag.getString("Wood") : "oak";
        }
        logs = tag.contains("Logs") ? ResourceLocation.tryParse(tag.getString("Logs")) : null;
        if (logs != null && !BuiltInRegistries.BLOCK.containsKey(logs)) {
            logs = null;
        }
        if (tag.contains("Health")) {
            health = Mth.clamp(tag.getFloat("Health"), 1.0f, WardenData.MAX_HEALTH);
        }
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        customName = tag.contains("CustomName") ? parseCustomNameSafe(tag.getString("CustomName"), registries) : null;
        orders = tag.contains("Orders") ? GarrisonOrders.CODEC.parse(NbtOps.INSTANCE, tag.get("Orders")).result()
                .map(GarrisonOrders::sanitized).orElse(GarrisonOrders.NONE) : GarrisonOrders.NONE;
        // Only in updates from the server; never saved.
        winding = tag.getBoolean("Winding");
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(ModDataComponents.WARDEN.get(), data());
        if (customName != null) {
            components.set(DataComponents.CUSTOM_NAME, customName);
        }
        if (!orders.isEmpty()) {
            components.set(ModDataComponents.ORDERS.get(), orders);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        WardenData data = input.get(ModDataComponents.WARDEN.get());
        if (data != null) {
            setData(data);
        }
        customName = input.get(DataComponents.CUSTOM_NAME);
        orders = input.getOrDefault(ModDataComponents.ORDERS.get(), GarrisonOrders.NONE).sanitized();
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        for (String key : new String[]{"Wood", "Logs", "Health", "Owner", "OwnerName", "CustomName", "Orders"}) {
            tag.remove(key);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        tag.putBoolean("Winding", winding);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
