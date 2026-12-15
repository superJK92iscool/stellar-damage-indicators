package dev.stellar.indicators.fabric;

import dev.stellar.indicators.mc.ModernClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;

/** Fabric 26.x entry point. Everything else is shared; the world projection is read at HUD time on 26.x. */
public final class StellarFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModernClient.init(FabricLoader.getInstance().getConfigDir());
        KeyMappingHelper.registerKeyMapping(ModernClient.EDIT_HUD);
        KeyMappingHelper.registerKeyMapping(ModernClient.TOGGLE_HUD);
        ClientTickEvents.END_CLIENT_TICK.register(client -> ModernClient.tick());
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ModernClient.command()));
    }
}
