package net.frostytrix.fletcherstrestle.fabric;

import net.fabricmc.api.ModInitializer;
import net.frostytrix.fletcherstrestle.fabric.platform.FabricNetwork;
import net.frostytrix.fletcherstrestle.fabric.platform.FabricPlatform;

/** The mod's entry point on Fabric. */
public class FletcherTrestleFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        FabricPlatform.init();
        FabricNetwork.init();
    }
}
