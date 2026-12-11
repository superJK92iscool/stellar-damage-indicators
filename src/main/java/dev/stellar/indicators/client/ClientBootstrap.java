package dev.stellar.indicators.client;

import dev.sixik.unigui.api.screen.UniHudRender;
import dev.sixik.unigui.api.screen.UniRenderLayer;
import dev.sixik.unigui.api.screen.UniRenderLayerRegistration;
import dev.stellar.indicators.StellarIndicators;
import dev.stellar.indicators.client.ui.HudEditorWidget;
import dev.stellar.indicators.client.ui.IndicatorHudWidget;
import dev.stellar.indicators.config.StellarConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

/** Client wiring: events, key bindings, the /stellarhud command and the UniGUI HUD layer. */
public final class ClientBootstrap {
    private static final KeyBinding EDIT_HUD = new KeyBinding("key.stellarindicators.edit_hud",
            KeyConflictContext.IN_GAME, Keyboard.KEY_H, "key.categories.stellarindicators");
    private static final KeyBinding TOGGLE_HUD = new KeyBinding("key.stellarindicators.toggle",
            KeyConflictContext.IN_GAME, Keyboard.KEY_NONE, "key.categories.stellarindicators");

    private static UniRenderLayerRegistration hudLayer;
    private static boolean openEditorNextTick;

    private ClientBootstrap() {
    }

    public static void preInit() {
        MinecraftForge.EVENT_BUS.register(new ClientBootstrap.Events());
    }

    public static void init() {
        ClientRegistry.registerKeyBinding(EDIT_HUD);
        ClientRegistry.registerKeyBinding(TOGGLE_HUD);
        ClientCommandHandler.instance.registerCommand(new EditCommand());
    }

    public static void postInit() {
        // UniGUI installs its client backend in its own preInit, which runs before ours (required-after:unigui).
        try {
            hudLayer = UniHudRender.register(new UniRenderLayer(new IndicatorHudWidget()), ignored -> true, 50);
        } catch (RuntimeException | LinkageError e) {
            StellarIndicators.LOGGER.error("Could not register the UniGUI HUD layer", e);
        }
    }

    public static final class Events {
        @SubscribeEvent
        public void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getMinecraft();
            if (!mc.isGamePaused()) {
                TargetTracker.tick();
                DamageTracker.tick();
            }
            HudEditorWidget.tickWatchdog();
            if (mc.player == null) return;
            while (EDIT_HUD.isPressed()) openEditorNextTick = true;
            while (TOGGLE_HUD.isPressed()) {
                StellarConfig.targetHud.enabled = !StellarConfig.targetHud.enabled;
                StellarConfig.save();
            }
            if (openEditorNextTick && mc.currentScreen == null) {
                openEditorNextTick = false;
                HudEditorWidget.openEditor();
            }
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onRenderWorldLast(RenderWorldLastEvent event) {
            WorldProjector.capture(event.getPartialTicks());
        }
    }

    /** {@code /stellarhud} opens the HUD editor (client-side command). */
    private static final class EditCommand extends CommandBase {
        @Override
        public String getName() {
            return "stellarhud";
        }

        @Override
        public String getUsage(ICommandSender sender) {
            return "/stellarhud - move and resize the target HUD";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
            return true;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
            // The chat screen is still closing; open on the next tick.
            openEditorNextTick = true;
        }
    }
}
