package net.frostytrix.fletcherstrestle.fluid;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentHolder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/**
 * An amount of one fluid, in millibuckets, with components (a poured potion's, say): what a
 * {@link net.frostytrix.fletcherstrestle.storage.LiquidTank} holds. It saves the way NeoForge's
 * FluidStack does ({@code id}, {@code amount}, {@code components}), so tanks saved before keep their fluid.
 */
public final class LiquidStack implements DataComponentHolder {
    public static final LiquidStack EMPTY = new LiquidStack(Fluids.EMPTY, 0, DataComponentPatch.EMPTY);

    private static final Codec<Holder<Fluid>> NON_EMPTY_FLUID = BuiltInRegistries.FLUID.holderByNameCodec()
            .validate(fluid -> fluid.value() == Fluids.EMPTY
                    ? DataResult.error(() -> "Fluid must not be minecraft:empty") : DataResult.success(fluid));

    public static final Codec<LiquidStack> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            NON_EMPTY_FLUID.fieldOf("id").forGetter(stack -> stack.fluid.builtInRegistryHolder()),
            ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(LiquidStack::getAmount),
            DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY)
                    .forGetter(LiquidStack::getComponentsPatch)
    ).apply(instance, (fluid, amount, components) -> new LiquidStack(fluid.value(), amount, components)));

    private final Fluid fluid;
    private int amount;
    private final PatchedDataComponentMap components;

    public LiquidStack(Fluid fluid, int amount) {
        this(fluid, amount, DataComponentPatch.EMPTY);
    }

    public LiquidStack(Fluid fluid, int amount, DataComponentPatch components) {
        this.fluid = fluid;
        this.amount = amount;
        this.components = PatchedDataComponentMap.fromPatch(DataComponentMap.EMPTY, components);
    }

    public Fluid getFluid() {
        return isEmpty() ? Fluids.EMPTY : fluid;
    }

    public boolean is(Fluid other) {
        return getFluid() == other;
    }

    public int getAmount() {
        return isEmpty() ? 0 : amount;
    }

    public void setAmount(int amount) {
        this.amount = amount;
    }

    public void grow(int by) {
        amount += by;
    }

    public void shrink(int by) {
        amount -= by;
    }

    public boolean isEmpty() {
        return this == EMPTY || fluid == Fluids.EMPTY || amount <= 0;
    }

    public LiquidStack copy() {
        return copyWithAmount(amount);
    }

    public LiquidStack copyWithAmount(int amount) {
        return isEmpty() ? EMPTY : new LiquidStack(fluid, amount, getComponentsPatch());
    }

    @Override
    public DataComponentMap getComponents() {
        return components;
    }

    public DataComponentPatch getComponentsPatch() {
        return components.asPatch();
    }

    public void applyComponents(DataComponentPatch patch) {
        components.applyPatch(patch);
    }

    @Nullable
    public <T> T set(DataComponentType<? super T> type, @Nullable T value) {
        return components.set(type, value);
    }

    /** Same fluid with the same components, whatever the amounts. Two empty stacks match. */
    public static boolean isSameFluidSameComponents(LiquidStack first, LiquidStack second) {
        if (first.isEmpty() || second.isEmpty()) {
            return first.isEmpty() && second.isEmpty();
        }
        return first.fluid == second.fluid && first.getComponentsPatch().equals(second.getComponentsPatch());
    }

    public Tag save(HolderLookup.Provider registries) {
        return CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), this).getOrThrow();
    }

    public static LiquidStack parseOptional(HolderLookup.Provider registries, CompoundTag tag) {
        if (tag.isEmpty()) {
            return EMPTY;
        }
        return CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag)
                .resultOrPartial(error -> FletcherTrestle.LOGGER.error("Couldn't read a fluid: {}", error))
                .orElse(EMPTY);
    }

    @Override
    public String toString() {
        return amount + " " + BuiltInRegistries.FLUID.getKey(fluid);
    }
}
