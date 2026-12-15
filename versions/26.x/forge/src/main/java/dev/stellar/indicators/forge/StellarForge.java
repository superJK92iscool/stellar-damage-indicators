package dev.stellar.indicators.forge;

import dev.stellar.indicators.core.StellarCore;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Forge 26.x entry point. Client-only: on a server it does nothing. */
@Mod(StellarCore.MOD_ID)
public final class StellarForge {
    public StellarForge() {
        if (FMLEnvironment.dist.isClient()) ForgeClient.init();
    }
}
