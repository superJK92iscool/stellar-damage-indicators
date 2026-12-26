package dev.stellar.indicators;

import dev.stellar.indicators.client.ClientBootstrap;
import dev.stellar.indicators.core.StellarCore;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Stellar Damage Indicators for Cleanroom 1.12.2: a client-side, space-themed take on ToroHealth's target HUD and
 * damage numbers, drawn through UniGUI HUD layers. The drawing and tracking logic is shared with every other
 * Minecraft version (see the {@code core} folder); this class and {@code client/} adapt it to 1.12.2.
 */
@Mod(
        modid = StellarCore.MOD_ID,
        name = StellarCore.MOD_NAME,
        version = StellarIndicators.VERSION,
        clientSideOnly = true,
        acceptedMinecraftVersions = "[1.12.2]",
        dependencies = "required-after:unigui@[1.9.0,)"
)
public final class StellarIndicators {
    /** Keep in step with mod_version in the root gradle.properties. */
    public static final String VERSION = "1.2.0";

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        if (FMLCommonHandler.instance().getSide() == Side.CLIENT) ClientBootstrap.preInit();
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
