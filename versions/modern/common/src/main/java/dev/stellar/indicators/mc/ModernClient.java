package dev.stellar.indicators.mc;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.stellar.indicators.core.StellarCore;
import dev.stellar.indicators.core.WorldProjector;
import dev.stellar.indicators.core.config.ConfigFile;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4fc;
import com.mojang.blaze3d.platform.InputConstants;

import java.nio.file.Path;

/** What every modern loader calls into. The loader classes only forward their events here. */
public final class ModernClient {
    /** Registered by each loader in its own way. */
    public static final KeyMapping EDIT_HUD = Compat.keyMapping("key.stellarindicators.edit_hud", InputConstants.KEY_H);
    public static final KeyMapping TOGGLE_HUD = Compat.keyMapping("key.stellarindicators.toggle", InputConstants.UNKNOWN.getValue());

    private static final float[] MV = new float[16];
    private static final float[] PR = new float[16];
    private static boolean hudRegistered;

    private ModernClient() {
    }

    public static void init(Path configDir) {
        ConfigFile config = new ConfigFile(configDir.resolve(StellarCore.MOD_ID + ".cfg"));
        StellarCore.init(new ModernPlatform(config));
        config.load();
    }

    /** End of every client tick. */
    public static void tick() {
        if (!hudRegistered) {
            // Registered on the first tick so UniGUI's client backend is surely installed, whatever the mod order.
            hudRegistered = true;
            StellarCore.registerHud();
        }
        StellarCore.clientTick();
        if (Minecraft.getInstance().player == null) return;
        while (EDIT_HUD.consumeClick()) StellarCore.requestEditor();
        while (TOGGLE_HUD.consumeClick()) StellarCore.toggleHud();
    }

    /** {@code /stellarhud}: opens the HUD editor. Works with any loader's client command source. */
    public static <S> LiteralArgumentBuilder<S> command() {
        return LiteralArgumentBuilder.<S>literal("stellarhud").executes(context -> {
            StellarCore.requestEditor();
            return 1;
        });
    }

    /**
     * Called once per frame after the world is drawn.
     *
     * @param modelView  camera rotation matrix of the world pass
     * @param projection projection matrix of the world pass (includes view bobbing)
     */
    public static void afterWorld(Matrix4fc modelView, Matrix4fc projection, Camera camera) {
        if (Minecraft.getInstance().level == null || camera == null) return;
        modelView.get(MV);
        projection.get(PR);
        Vec3 pos = Compat.cameraPosition(camera);
        WorldProjector.capture(MV, PR, pos.x, pos.y, pos.z, Compat.partialTick(Minecraft.getInstance()));
    }
}
