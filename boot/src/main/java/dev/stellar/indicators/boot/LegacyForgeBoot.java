package dev.stellar.indicators.boot;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** The mod class for Forge 1.7.10 (GTNH setups with lwjgl3ify and UniMixins). */
@Mod(modid = "stellarindicators", name = "Stellar Damage Indicators", version = BuildInfo.VERSION,
        dependencies = "required-after:unigui@[1.9.0,);required-after:lwjgl3ify;required-after:unimixins",
        acceptedMinecraftVersions = "[1.7.10]", acceptableRemoteVersions = "*")
public final class LegacyForgeBoot {
    private Object target;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        target = Targets.create("1.7.10", "gtnh", "StellarIndicators");
        Targets.call(target, "preInit", event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        Targets.call(target, "init", event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        Targets.call(target, "postInit", event);
    }
}
