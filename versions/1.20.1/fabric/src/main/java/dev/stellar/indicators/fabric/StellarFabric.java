package dev.stellar.indicators.fabric;

import dev.stellar.indicators.mc.ModernClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;

/** Fabric 1.20.1 entry point. Everything else is shared. */
public final class StellarFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModernClient.init(FabricLoader.getInstance().getConfigDir());
        KeyBindingHelper.registerKeyBinding(ModernClient.EDIT_HUD);
        KeyBindingHelper.registerKeyBinding(ModernClient.TOGGLE_HUD);
        ClientTickEvents.END_CLIENT_TICK.register(client -> ModernClient.tick());
        WorldRenderEvents.LAST.register(context -> ModernClient.afterWorld(
                context.matrixStack().last().pose(), context.projectionMatrix(), context.camera()));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ModernClient.command()));
    }
}
