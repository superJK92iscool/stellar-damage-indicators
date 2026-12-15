package dev.stellar.indicators.forge;

import dev.stellar.indicators.mc.ModernClient;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * Forge 26.x client wiring. Forge 26 uses EventBus 7: every event has its own static {@code BUS}.
 * The world projection is read at HUD time on 26.x, so no render-stage event is needed.
 */
final class ForgeClient {
    private ForgeClient() {
    }

    static void init() {
        ModernClient.init(FMLPaths.CONFIGDIR.get());
        RegisterKeyMappingsEvent.BUS.addListener(event -> {
            event.register(ModernClient.EDIT_HUD);
            event.register(ModernClient.TOGGLE_HUD);
        });
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> ModernClient.tick());
        RegisterClientCommandsEvent.BUS.addListener(event -> event.getDispatcher().register(ModernClient.command()));
    }
}
