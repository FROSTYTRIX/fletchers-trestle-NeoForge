package net.frostytrix.fletcherstrestle.registry;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.platform.Services;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * Registers the mod's entries in one vanilla registry, the same way on both loaders. A registry class
 * holds one of these and its entries; the loader's entry point loads the class (its {@code register()}
 * method) early enough for the loader to take them.
 */
public class Registrar<R> {
    private final ResourceKey<? extends Registry<R>> registry;
    private final List<RegistryEntry<R, ? extends R>> entries = new ArrayList<>();

    protected Registrar(ResourceKey<? extends Registry<R>> registry) {
        this.registry = registry;
    }

    public static <R> Registrar<R> create(ResourceKey<? extends Registry<R>> registry) {
        return new Registrar<>(registry);
    }

    public static Items items() {
        return new Items();
    }

    public static Blocks blocks() {
        return new Blocks();
    }

    public <T extends R> RegistryEntry<R, T> register(String name, Supplier<? extends T> factory) {
        ResourceKey<R> key = ResourceKey.create(registry, FletcherTrestle.id(name));
        Services.REGISTRATION.register(registry, key, factory::get);
        RegistryEntry<R, T> entry = entry(key);
        entries.add(entry);
        return entry;
    }

    /** Everything registered here, in order. */
    public Collection<RegistryEntry<R, ? extends R>> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    protected <T extends R> RegistryEntry<R, T> entry(ResourceKey<R> key) {
        return new RegistryEntry<>(key);
    }

    public static class Items extends Registrar<Item> {
        protected Items() {
            super(Registries.ITEM);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T extends Item> ItemEntry<T> register(String name, Supplier<? extends T> factory) {
            return (ItemEntry<T>) super.register(name, factory);
        }

        @Override
        protected <T extends Item> ItemEntry<T> entry(ResourceKey<Item> key) {
            return new ItemEntry<>(key);
        }
    }

    public static class Blocks extends Registrar<Block> {
        protected Blocks() {
            super(Registries.BLOCK);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T extends Block> BlockEntry<T> register(String name, Supplier<? extends T> factory) {
            return (BlockEntry<T>) super.register(name, factory);
        }

        @Override
        protected <T extends Block> BlockEntry<T> entry(ResourceKey<Block> key) {
            return new BlockEntry<>(key);
        }
    }
}
