package net.frostytrix.fletcherstrestle.compat.jei;

/**
 * JEI counts fluids in the loader's own units: millibuckets on NeoForge, 81 droplets to the
 * millibucket on Fabric. The mod's recipes say millibuckets.
 */
final class JeiFluids {
    private JeiFluids() {
    }

    /** The loader's bucket, in its own units; set as the plugin registers its categories. */
    static long bucket = 1000;

    static long units(int millibuckets) {
        return millibuckets * bucket / 1000;
    }
}
