package net.frostytrix.fletcherstrestle.registry;

import com.mojang.datafixers.util.Either;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * One of the mod's registry entries. It knows its key from the start and finds its object in the
 * registry when first asked, so it can be declared before the loader has registered anything. It is
 * also a {@link Holder}, so it goes wherever vanilla wants one (armour materials, mob effects).
 */
public class RegistryEntry<R, T extends R> implements Holder<R>, Supplier<T> {
    protected final ResourceKey<R> key;
    @Nullable
    private Holder<R> holder;

    protected RegistryEntry(ResourceKey<R> key) {
        this.key = key;
    }

    public ResourceKey<R> getKey() {
        return key;
    }

    public ResourceLocation getId() {
        return key.location();
    }

    @Override
    @SuppressWarnings("unchecked")
    public T get() {
        return (T) value();
    }

    @Override
    public R value() {
        return getDelegate().value();
    }

    /** The registry's own holder for this entry. On NeoForge this is also its holder delegate. */
    @SuppressWarnings("unchecked")
    public Holder<R> getDelegate() {
        if (holder == null) {
            Registry<R> registry = (Registry<R>) BuiltInRegistries.REGISTRY.get(key.registry());
            if (registry == null) {
                throw new IllegalStateException("Registry " + key.registry() + " doesn't exist yet, for " + key);
            }
            holder = registry.getHolderOrThrow(key);
        }
        return holder;
    }

    @Override
    public boolean isBound() {
        Registry<?> registry = BuiltInRegistries.REGISTRY.get(key.registry());
        return registry != null && registry.containsKey(key.location()) && getDelegate().isBound();
    }

    @Override
    public boolean is(ResourceLocation location) {
        return key.location().equals(location);
    }

    @Override
    public boolean is(ResourceKey<R> resourceKey) {
        return key == resourceKey;
    }

    @Override
    public boolean is(Predicate<ResourceKey<R>> predicate) {
        return predicate.test(key);
    }

    @Override
    public boolean is(TagKey<R> tagKey) {
        return getDelegate().is(tagKey);
    }

    @Override
    public boolean is(Holder<R> other) {
        return other.is(key);
    }

    @Override
    public Stream<TagKey<R>> tags() {
        return getDelegate().tags();
    }

    @Override
    public Either<ResourceKey<R>, R> unwrap() {
        return Either.left(key);
    }

    @Override
    public Optional<ResourceKey<R>> unwrapKey() {
        return Optional.of(key);
    }

    @Override
    public Kind kind() {
        return Kind.REFERENCE;
    }

    @Override
    public boolean canSerializeIn(HolderOwner<R> owner) {
        return getDelegate().canSerializeIn(owner);
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof Holder<?> h && h.kind() == Kind.REFERENCE
                && h.unwrapKey().filter(key::equals).isPresent();
    }

    @Override
    public int hashCode() {
        return key.hashCode();
    }

    @Override
    public String toString() {
        return "RegistryEntry{" + key + "}";
    }
}
