package dev.stellar.indicators.forge;

import dev.stellar.indicators.core.StellarCore;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Forge entry point. Client-only: on a server it does nothing. */
@Mod(StellarCore.MOD_ID)
public final class StellarForge {
    public StellarForge() {
        if (FMLEnvironment.dist == Dist.CLIENT) ForgeClient.init(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
