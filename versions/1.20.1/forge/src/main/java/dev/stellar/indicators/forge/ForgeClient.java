package dev.stellar.indicators.forge;

import dev.sixik.unigui.backend.minecraft_impl.HudRender;
import dev.stellar.indicators.mc.ModernClient;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.loading.FMLPaths;

/** Forge 1.20.1 client wiring. Everything else is shared. */
final class ForgeClient {
    private ForgeClient() {
    }

    static void init(IEventBus modBus) {
        ModernClient.init(FMLPaths.CONFIGDIR.get());
        modBus.addListener(ForgeClient::registerKeys);
        MinecraftForge.EVENT_BUS.addListener(ForgeClient::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(ForgeClient::onRenderLevel);
        MinecraftForge.EVENT_BUS.addListener(ForgeClient::registerCommands);
        MinecraftForge.EVENT_BUS.addListener(ForgeClient::onRenderGui);
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(ModernClient.EDIT_HUD);
        event.register(ModernClient.TOGGLE_HUD);
    }

    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) ModernClient.tick();
    }

    private static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            ModernClient.afterWorld(event.getPoseStack().last().pose(), event.getProjectionMatrix(), event.getCamera());
        }
    }

    /**
     * Forge 1.20.1 swaps in ForgeGui, whose render() never calls Gui.render(). UniGUI hooks the HUD at the end of
     * Gui.render(), so on Forge that hook never runs and the HUD stays empty. Draw UniGUI's HUD layers here instead.
     */
    private static void onRenderGui(RenderGuiEvent.Post event) {
        HudRender.render(event.getGuiGraphics(), event.getPartialTick());
    }

    private static void registerCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(ModernClient.command());
    }
}
