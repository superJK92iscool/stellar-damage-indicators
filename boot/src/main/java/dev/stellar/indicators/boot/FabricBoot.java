package dev.stellar.indicators.boot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/** The client entrypoint for Fabric. */
public final class FabricBoot implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        String minecraft = FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata()
                .getVersion().getFriendlyString();
        Targets.call(Targets.create(minecraft, "fabric", "fabric.StellarFabric"), "onInitializeClient");
    }
}
