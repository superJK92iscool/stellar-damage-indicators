package dev.stellar.indicators.boot;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

/**
 * The mod class for Forge 1.20.1 and newer (and NeoForge 1.20.1), and for 1.12.2 (Cleanroom). Their {@code @Mod}
 * annotations share a name but not their members: modern Forge reads {@code value}, 1.12.2 the others, and each
 * ignores what it doesn't know.
 */
@Mod(value = "stellarindicators", modid = "stellarindicators", name = "Stellar Damage Indicators",
        version = BuildInfo.VERSION, dependencies = "required-after:unigui@[1.9.0,)",
        acceptedMinecraftVersions = "[1.12.2]", clientSideOnly = true)
public final class ForgeBoot {
    /** 1.12.2 only: the version's own mod class, which gets the three loading events. */
    private Object legacy;

    public ForgeBoot() {
        if (!isLegacy()) {
            // Checks for the client itself, like the single-version jar did.
            Targets.create(Targets.minecraftFromModList("net.minecraftforge.fml.ModList"), "forge", "forge.StellarForge");
        }
    }

    private static boolean isLegacy() {
        try {
            Class.forName("net.minecraftforge.fml.common.Loader", false, ForgeBoot.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /** 1.12.2 only. */
    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        legacy = Targets.create("1.12.2", "cleanroom", "StellarIndicators");
        Targets.call(legacy, "preInit", event);
    }

    /** 1.12.2 only. */
    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        Targets.call(legacy, "init", event);
    }

    /** 1.12.2 only. */
    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        Targets.call(legacy, "postInit", event);
    }
}
