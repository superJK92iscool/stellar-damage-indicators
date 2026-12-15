package dev.stellar.indicators.core;

import dev.sixik.unigui.api.render.RenderContext;

import java.util.function.Consumer;

/**
 * Everything the shared code needs from Minecraft. Each Minecraft version / loader implements this once.
 *
 * <p>Entities are passed around as plain {@code Object}s (the version's own living-entity class), so the shared
 * code never touches Minecraft classes directly.</p>
 */
public interface Platform {

    // ---- Game state -------------------------------------------------------------------------------------------

    /** The current client level, or null when not in a world. Only compared by identity. */
    Object level();

    /** The local player, or null. */
    Object player();

    boolean paused();

    /** True when F1 hid the HUD. */
    boolean hideGui();

    /** True when any screen (chat, inventory, ...) is open. */
    boolean screenOpen();

    /** Feeds every loaded living entity in the current level (armor stands excluded) to {@code sink}. */
    void forEachLiving(Consumer<Object> sink);

    /** The living entity under the crosshair within {@code reach} blocks (not stopped by entities), or null. */
    Object pickTarget(double reach);

    // ---- Entities ---------------------------------------------------------------------------------------------

    /** Removed from the world or dead. */
    boolean isGone(Object entity);

    Object levelOf(Object entity);

    int id(Object entity);

    float health(Object entity);

    float maxHealth(Object entity);

    int armor(Object entity);

    float armorToughness(Object entity);

    String displayName(Object entity);

    MobKind kind(Object entity);

    double distanceSq(Object a, Object b);

    /** Invisible to the player, or the player is riding it. */
    boolean hiddenFrom(Object entity, Object player);

    boolean canSee(Object player, Object entity);

    /** Writes the entity's position, interpolated by {@code partialTicks}, into {@code out[0..2]}. */
    void position(Object entity, float partialTicks, double[] out);

    float width(Object entity);

    float height(Object entity);

    // ---- Client -----------------------------------------------------------------------------------------------

    String translate(String key, Object... args);

    /** Writes the config to disk. */
    void saveConfig();

    HudIcons icons();

    /**
     * Called at the start of every HUD frame. Versions that cannot hook the end of world rendering capture the
     * camera for {@link WorldProjector} here instead.
     */
    default void beforeHudFrame() {
    }

    /** Draws a 3D preview of the entity into the square at (x, y). */
    void drawPortrait(RenderContext ctx, Object entity, float x, float y, float size, float lookX, float lookY);

    // ---- Holder -----------------------------------------------------------------------------------------------

    final class Holder {
        private static Platform instance;

        private Holder() {
        }
    }

    static Platform get() {
        Platform platform = Holder.instance;
        if (platform == null) throw new IllegalStateException("Stellar Damage Indicators platform not installed");
        return platform;
    }

    static void install(Platform platform) {
        Holder.instance = platform;
    }
}
