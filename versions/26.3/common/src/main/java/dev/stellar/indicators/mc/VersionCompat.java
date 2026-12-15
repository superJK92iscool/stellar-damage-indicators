package dev.stellar.indicators.mc;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Calls that differ inside the 26.x line: Minecraft 26.3 (screens moved to Gui, the HUD to Hud). */
final class VersionCompat {
    private VersionCompat() {
    }

    static Screen screen(Minecraft mc) {
        return mc.gui.screen();
    }

    static boolean hideGui(Minecraft mc) {
        return mc.gui.hud().isHidden();
    }

    static Camera camera(Minecraft mc) {
        return mc.gameRenderer.mainCamera();
    }
}
