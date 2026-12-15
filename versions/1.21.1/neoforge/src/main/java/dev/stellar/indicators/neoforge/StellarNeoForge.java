package dev.stellar.indicators.neoforge;

import dev.stellar.indicators.core.StellarCore;
import dev.stellar.indicators.mc.ModernClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge 1.21.1 entry point (client only). Everything else is shared. */
@Mod(value = StellarCore.MOD_ID, dist = Dist.CLIENT)
public final class StellarNeoForge {
    public StellarNeoForge(IEventBus modBus) {
        ModernClient.init(FMLPaths.CONFIGDIR.get());
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> {
            event.register(ModernClient.EDIT_HUD);
            event.register(ModernClient.TOGGLE_HUD);
        });
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> ModernClient.tick());
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.class, event -> {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
                ModernClient.afterWorld(event.getModelViewMatrix(), event.getProjectionMatrix(), event.getCamera());
            }
        });
        NeoForge.EVENT_BUS.addListener(RegisterClientCommandsEvent.class,
                event -> event.getDispatcher().register(ModernClient.command()));
    }
}
