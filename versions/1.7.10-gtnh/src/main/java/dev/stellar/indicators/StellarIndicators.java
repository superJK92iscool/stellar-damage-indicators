package dev.stellar.indicators;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.relauncher.Side;
import dev.stellar.indicators.client.ClientBootstrap;
import dev.stellar.indicators.core.StellarCore;

/**
 * Stellar Damage Indicators for Minecraft 1.7.10 (GTNH setup: lwjgl3ify and Java 21+, which UniGUI needs there).
 * The drawing and tracking logic is shared with every other Minecraft version (see the {@code core} folder); this
 * class and {@code client/} adapt it to 1.7.10.
 */
@Mod(
        modid = StellarCore.MOD_ID,
        name = StellarCore.MOD_NAME,
        version = StellarIndicators.VERSION,
        acceptedMinecraftVersions = "[1.7.10]",
        // Client-side only: 1.7.10 has no clientSideOnly, so accept servers with or without the mod.
        acceptableRemoteVersions = "*",
        // UniGUI's 1.7.10 build needs lwjgl3ify (Java 21+) and UniMixins, so require them here too for a clear error.
        dependencies = "required-after:unigui@[1.9.0,);required-after:lwjgl3ify;required-after:unimixins"
)
public final class StellarIndicators {
    /** Keep in step with mod_version in the root gradle.properties. */
    public static final String VERSION = "1.2.0";

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        if (FMLCommonHandler.instance().getSide() == Side.CLIENT) {
            ClientBootstrap.preInit(event.getModConfigurationDirectory().toPath());
        }
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        if (FMLCommonHandler.instance().getSide() == Side.CLIENT) ClientBootstrap.init();
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        if (FMLCommonHandler.instance().getSide() == Side.CLIENT) ClientBootstrap.postInit();
    }
}
