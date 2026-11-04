package net.frostytrix.fletcherstrestle.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.frostytrix.fletcherstrestle.fabric.platform.FabricClientNetwork;

/** The mod's client entry point on Fabric. */
public class FletcherTrestleFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FabricClientNetwork.init();
    }
}
