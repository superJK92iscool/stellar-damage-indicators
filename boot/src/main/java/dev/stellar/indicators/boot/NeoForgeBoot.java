package dev.stellar.indicators.boot;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/** The mod class for NeoForge 1.21.1 and newer. Client only. */
@Mod(value = "stellarindicators", dist = Dist.CLIENT)
public final class NeoForgeBoot {
    public NeoForgeBoot(IEventBus modBus) {
        Targets.create(Targets.minecraftFromModList("net.neoforged.fml.ModList"), "neoforge",
                "neoforge.StellarNeoForge", modBus);
    }
}
