package dev.stellar.indicators.core;

import dev.sixik.unigui.api.screen.UniHudRender;
import dev.sixik.unigui.api.screen.UniRenderLayer;
import dev.stellar.indicators.core.config.StellarConfig;
import dev.stellar.indicators.core.ui.HudEditorWidget;
import dev.stellar.indicators.core.ui.IndicatorHudWidget;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Shared entry points. Each Minecraft version calls {@link #init} once on the client, {@link #clientTick} at the end
 * of every client tick, and forwards its key presses / command to {@link #requestEditor} and {@link #toggleHud}.
 */
public final class StellarCore {
    public static final String MOD_ID = "stellarindicators";
    public static final String MOD_NAME = "Stellar Damage Indicators";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    private static boolean openEditorNextTick;
    private static boolean registered;

    private StellarCore() {
    }

    public static void init(Platform platform) {
        Platform.install(platform);
    }

    /** Adds the HUD layer. Call once UniGUI's client backend is installed. */
    public static void registerHud() {
        if (registered) return;
        try {
            UniHudRender.register(new UniRenderLayer(new IndicatorHudWidget()), ignored -> true, 50);
            registered = true;
        } catch (RuntimeException | LinkageError e) {
            LOGGER.error("Could not register the UniGUI HUD layer", e);
        }
    }

    /** End of every client tick. */
    public static void clientTick() {
        Platform p = Platform.get();
        if (!p.paused()) {
            TargetTracker.tick();
            DamageTracker.tick();
        }
        HudEditorWidget.tickWatchdog();
        if (p.player() == null) return;
        if (openEditorNextTick && !p.screenOpen()) {
            openEditorNextTick = false;
            HudEditorWidget.openEditor();
        }
    }

    /** Opens the HUD editor on the next tick (a chat screen may still be closing). */
    public static void requestEditor() {
        openEditorNextTick = true;
    }

    public static void toggleHud() {
        StellarConfig.targetHud.enabled = !StellarConfig.targetHud.enabled;
        StellarConfig.save();
    }
}
