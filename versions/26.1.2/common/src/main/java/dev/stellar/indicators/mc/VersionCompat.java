package dev.stellar.indicators.mc;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Calls that differ inside the 26.x line: Minecraft 26.1.2. */
final class VersionCompat {
    private VersionCompat() {
    }

    static Screen screen(Minecraft mc) {
        return mc.screen;
    }

    static boolean hideGui(Minecraft mc) {
        return mc.options.hideGui;
    }

    static Camera camera(Minecraft mc) {
        return mc.gameRenderer.getMainCamera();
    }
}
