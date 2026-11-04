package net.frostytrix.fletcherstrestle.client.model;

/** Tint indices the mod's item models bake in, and its item colours read. */
public final class TintIndices {
    private TintIndices() {
    }

    /**
     * The layer a dyed bow's grip wrap is drawn on, which is also its tint index:
     * limb, riser, then the wrap, so the string and a nocked arrow still go over it.
     */
    public static final int BOW_GRIP_LAYER = 2;

    /** A modular arrow's potion liquid overlay (after shaft, fletching and head). */
    public static final int ARROW_LIQUID = 3;

    /** The tint index a quiver's dyed leather is drawn with: clear of the arrow's own, 0 to 3. */
    public static final int QUIVER_DYE = 16;
}
