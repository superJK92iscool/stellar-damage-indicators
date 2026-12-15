package dev.stellar.indicators.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.stellar.indicators.core.HudIcons;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * The calls that differ between Minecraft versions: the 26.x line (unobfuscated Minecraft). The handful of calls
 * that also differ inside 26.x are in {@code VersionCompat}, one per version folder.
 */
public final class Compat {
    public static final HudIcons ICONS = HudIcons.sprites();

    private static final Identifier CATEGORY_ID = Identifier.fromNamespaceAndPath("stellarindicators", "main");
    /** NeoForge registers key categories through its own event; it sets this before any key is created. */
    public static boolean loaderRegistersCategory;
    private static KeyMapping.Category category;

    private Compat() {
    }

    public static KeyMapping.Category category() {
        if (category == null) {
            category = loaderRegistersCategory ? new KeyMapping.Category(CATEGORY_ID) : KeyMapping.Category.register(CATEGORY_ID);
        }
        return category;
    }

    public static Level level(LivingEntity entity) {
        return entity.level();
    }

    public static float armorToughness(LivingEntity entity) {
        AttributeInstance attribute = entity.getAttribute(Attributes.ARMOR_TOUGHNESS);
        return attribute == null ? 0.0f : (float) attribute.getValue();
    }

    public static boolean isBoss(LivingEntity entity) {
        return entity instanceof EnderDragon || entity instanceof WitherBoss;
    }

    public static Vec3 cameraPosition(Camera camera) {
        return camera.position();
    }

    public static float partialTick(Minecraft mc) {
        return mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
    }

    public static KeyMapping keyMapping(String name, int glfwKey) {
        return new KeyMapping(name, InputConstants.Type.KEYSYM, glfwKey, category());
    }

    public static boolean screenOpen(Minecraft mc) {
        return VersionCompat.screen(mc) != null;
    }

    public static boolean hideGui(Minecraft mc) {
        return VersionCompat.hideGui(mc);
    }

    /**
     * 26.x renders the world from extracted state, and not every loader has an "after world" event any more,
     * so the camera matrices are read here, at the start of each HUD frame, for every loader alike.
     */
    public static void beforeHudFrame(Minecraft mc) {
        Camera camera = VersionCompat.camera(mc);
        if (camera == null || mc.level == null) return;
        Matrix4f view = camera.getViewRotationMatrix(new Matrix4f());
        Matrix4f viewProjection = camera.getViewRotationProjectionMatrix(new Matrix4f());
        // viewProjection = projection * view, and view is a pure rotation, so projection = viewProjection * view^-1.
        Matrix4f projection = new Matrix4f(viewProjection).mul(new Matrix4f(view).invert());
        ModernClient.afterWorld(view, projection, camera);
    }
}
