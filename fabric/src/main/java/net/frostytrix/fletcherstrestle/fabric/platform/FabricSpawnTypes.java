package net.frostytrix.fletcherstrestle.fabric.platform;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * How each mob was spawned, which NeoForge keeps on the mob and vanilla doesn't. Filled in by
 * {@code MobSpawnTypeMixin} as a mob is finalized; only needed until it joins the world.
 */
public final class FabricSpawnTypes {
    private static final Map<Mob, MobSpawnType> TYPES = new WeakHashMap<>();

    private FabricSpawnTypes() {
    }

    public static synchronized void record(Mob mob, MobSpawnType type) {
        TYPES.put(mob, type);
    }

    @Nullable
    static synchronized MobSpawnType of(Mob mob) {
        return TYPES.get(mob);
    }
}
