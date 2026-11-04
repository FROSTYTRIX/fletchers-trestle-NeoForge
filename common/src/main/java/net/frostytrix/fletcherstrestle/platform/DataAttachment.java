package net.frostytrix.fletcherstrestle.platform;

import net.minecraft.world.entity.Entity;

/** A value the mod keeps on an entity (a player's archery XP, say), stored the loader's way. */
public interface DataAttachment<T> {
    T get(Entity holder);

    void set(Entity holder, T value);
}
