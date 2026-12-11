package dev.stellar.indicators;

import dev.stellar.indicators.client.ClientBootstrap;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Stellar Damage Indicators: a client-side, space-themed take on ToroHealth's target HUD and damage numbers,
 * drawn through UniGUI HUD layers.
 */
@Mod(
        modid = StellarIndicators.MOD_ID,
        name = StellarIndicators.MOD_NAME,
        version = StellarIndicators.VERSION,
        clientSideOnly = true,
        acceptedMinecraftVersions = "[1.12.2]",
        dependencies = "required-after:unigui"
)
public final class StellarIndicators {
    public static final String MOD_ID = "stellarindicators";
    public static final String MOD_NAME = "Stellar Damage Indicators";
    public static final String VERSION = "1.0.0";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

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
