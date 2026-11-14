package net.frostytrix.fletcherstrestle.garrison;

import net.minecraft.util.StringRepresentable;

/**
 * How a Bolt Warden statue stands. A newly built statue stands to attention, a
 * warden that runs down slumps, and sneaking and using one empty-handed moves it
 * on to the next pose.
 */
public enum WardenPose implements StringRepresentable {
    ATTENTION("attention"),
    SALUTE("salute"),
    AT_EASE("at_ease"),
    ON_GUARD("on_guard"),
    RUN_DOWN("run_down");

    private final String name;

    WardenPose(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The pose after this one, for posing a statue by hand. */
    public WardenPose next() {
        WardenPose[] poses = values();
        return poses[(ordinal() + 1) % poses.length];
    }
}
