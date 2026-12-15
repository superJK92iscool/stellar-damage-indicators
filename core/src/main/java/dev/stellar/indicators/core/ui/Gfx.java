package dev.stellar.indicators.core.ui;

import dev.sixik.unigui.api.math.MutableColor;
import dev.sixik.unigui.api.math.Transform;
import dev.sixik.unigui.api.render.DrawPoint;
import dev.sixik.unigui.api.render.Paint;
import dev.sixik.unigui.api.render.RenderContext;
import dev.stellar.indicators.core.HudIcons;
import dev.stellar.indicators.core.Platform;

/** Small drawing helpers and the space palette shared by every widget. */
final class Gfx {
    // Palette
    static final int TEXT = 0xEAF2FF;
    static final int TEXT_DIM = 0x9FB3E8;
    static final int PANEL_TINT = 0x070C26;
    static final int BORDER = 0x5B8CFF;
    static final int BORDER_HI = 0xA8D0FF;
    static final int GLOW = 0x3A5BFF;
    static final int TRACK = 0x0A1030;
    static final int TRACK_EDGE = 0x2A3A7A;
    static final int CYAN = 0x4FD1FF;
    static final int VIOLET = 0x7B5CFF;
    static final int CRIMSON = 0xFF4F7B;
    static final int ARMOR = 0x8FB8FF;
    static final int SHADOW = 0x02040F;

    static final float LINE_HEIGHT = 9.0f;

    private Gfx() {
    }

    static MutableColor rgb(int rgb, float alpha) {
        return MutableColor.rgba(((rgb >> 16) & 0xFF) / 255.0f, ((rgb >> 8) & 0xFF) / 255.0f,
                (rgb & 0xFF) / 255.0f, clamp01(alpha));
    }

    static int lerpRgb(int a, int b, float t) {
        t = clamp01(t);
        int r = Math.round(((a >> 16) & 0xFF) + (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * t);
        int g = Math.round(((a >> 8) & 0xFF) + (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * t);
        int bl = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
        return (r << 16) | (g << 8) | bl;
    }

    /** Cyan when healthy, violet in the middle, crimson when low. */
    static int healthColor(float fraction) {
        if (fraction > 0.5f) return lerpRgb(VIOLET, CYAN, (fraction - 0.5f) * 2.0f);
        return lerpRgb(CRIMSON, VIOLET, fraction * 2.0f);
    }

    static float clamp01(float v) {
        return v < 0.0f ? 0.0f : Math.min(1.0f, v);
    }

    static float clamp(float v, float min, float max) {
        return v < min ? min : Math.min(max, v);
    }

    static float textWidth(RenderContext ctx, String text) {
        return ctx.backend().measureTextWidth(text);
    }

    /** Draws text with its top-left corner at (x, y), scaled from that corner. */
    static void text(RenderContext ctx, String text, float x, float y, float scale, int rgb, float alpha) {
        if (text == null || text.isEmpty() || alpha <= 0.01f) return;
        float width = textWidth(ctx, text) + 2.0f;
        Paint paint = Paint.fill(rgb(rgb, alpha));
        if (scale == 1.0f) {
            // UniGUI's text(..., transform) overload does not accept a null transform.
            ctx.text(text, x, y, width, LINE_HEIGHT, paint);
            return;
        }
        Transform transform = new Transform();
        transform.scale().set(scale, scale);
        transform.pivot().set(0.0f, 0.0f);
        ctx.text(text, x, y, width, LINE_HEIGHT, paint, transform);
    }

    /** Text with a soft dark drop shadow for readability over the starfield. */
    static void shadowText(RenderContext ctx, String text, float x, float y, float scale, int rgb, float alpha) {
        text(ctx, text, x + 0.75f * scale, y + 0.75f * scale, scale, SHADOW, alpha * 0.85f);
        text(ctx, text, x, y, scale, rgb, alpha);
    }

    /** Text with a dark outline, used for the floating numbers. */
    static void outlinedText(RenderContext ctx, String text, float x, float y, float scale, int rgb, float alpha) {
        float o = Math.max(0.6f, scale * 0.8f);
        float a = alpha * 0.7f;
        text(ctx, text, x - o, y, scale, SHADOW, a);
        text(ctx, text, x + o, y, scale, SHADOW, a);
        text(ctx, text, x, y - o, scale, SHADOW, a);
        text(ctx, text, x, y + o, scale, SHADOW, a);
        text(ctx, text, x + o, y + o, scale, SHADOW, a);
        text(ctx, text, x, y, scale, rgb, alpha);
    }

    /*
     * Heart and armor icons come from the game's own HUD textures, loaded through Minecraft's texture manager,
     * so they follow whatever resource pack is active (custom hearts included). Nothing is bundled in this jar.
     */
    private static void icon(RenderContext ctx, HudIcons.Icon icon, float x, float y, float size, float alpha) {
        ctx.addImage(icon.texture(), x, y, size, size, new DrawPoint(icon.u0(), icon.v0()),
                new DrawPoint(icon.u1(), icon.v1()), rgb(0xFFFFFF, alpha));
    }

    /** Vanilla heart: the dark container with a full red heart on top. */
    static void heart(RenderContext ctx, float x, float y, float size, float alpha) {
        HudIcons icons = Platform.get().icons();
        icon(ctx, icons.heartContainer(), x, y, size, alpha);
        icon(ctx, icons.heartFull(), x, y, size, alpha);
    }

    static final int HEARTS_PER_ROW = 10;
    static final int MAX_HEARTS = 20;
    static final float HEART_SPACING = 8.0f; // vanilla overlaps its 9px hearts by one pixel
    static final float HEART_ROW_STEP = 10.0f;

    /** Health one heart stands for: 2 like vanilla, more for big mobs so it all fits in 20 hearts. */
    static float healthPerHeart(float maxHealth) {
        return maxHealth > MAX_HEARTS * 2.0f ? maxHealth / MAX_HEARTS : 2.0f;
    }

    static int heartCount(float maxHealth) {
        return Math.max(1, Math.min(MAX_HEARTS, (int) Math.ceil(maxHealth / healthPerHeart(maxHealth) - 1.0e-4f)));
    }

    static int heartRows(float maxHealth) {
        return (heartCount(maxHealth) + HEARTS_PER_ROW - 1) / HEARTS_PER_ROW;
    }

    /** Vanilla-style rows of hearts (10 per row): container, then a full, half or no heart on top. */
    static void heartRows(RenderContext ctx, float x, float y, float s, float health, float maxHealth, float alpha) {
        float perHeart = healthPerHeart(maxHealth);
        int count = heartCount(maxHealth);
        float size = 9.0f * s;
        HudIcons icons = Platform.get().icons();
        for (int i = 0; i < count; i++) {
            float hx = x + (i % HEARTS_PER_ROW) * HEART_SPACING * s;
            float hy = y + (i / HEARTS_PER_ROW) * HEART_ROW_STEP * s;
            icon(ctx, icons.heartContainer(), hx, hy, size, alpha);
            float left = health - i * perHeart;
            if (left >= perHeart - 1.0e-3f) icon(ctx, icons.heartFull(), hx, hy, size, alpha);
            else if (left > 1.0e-3f) icon(ctx, icons.heartHalf(), hx, hy, size, alpha);
        }
    }

    /** Vanilla chestplate armor icon: full when the mob has armor, the empty outline when it has none. */
    static void armor(RenderContext ctx, float x, float y, float size, int armor, float alpha) {
        HudIcons icons = Platform.get().icons();
        icon(ctx, armor > 0 ? icons.armorFull() : icons.armorEmpty(), x, y, size, alpha);
    }

    /** A glossy rounded bar: track, delayed "trail" chunk, fill and a soft top highlight. */
    static void bar(RenderContext ctx, float x, float y, float w, float h, float fraction, float trailFraction,
                    int fillRgb, float alpha) {
        float r = h * 0.5f;
        ctx.roundedRectFilled(x - 1.0f, y - 1.0f, w + 2.0f, h + 2.0f, r + 1.0f, rgb(fillRgb, alpha * 0.10f));
        ctx.roundedRectFilled(x, y, w, h, r, rgb(TRACK, alpha * 0.92f));
        float trailW = w * clamp01(trailFraction);
        float fillW = w * clamp01(fraction);
        if (trailW > fillW + 0.5f) {
            ctx.roundedRectFilled(x, y, Math.max(h, trailW), h, r, rgb(0xFFE3F0, alpha * 0.55f));
        }
        if (fillW > 0.25f) {
            float drawW = Math.max(Math.min(h, w), fillW);
            ctx.roundedRectFilled(x, y, drawW, h, r, rgb(fillRgb, alpha));
            ctx.roundedRectFilled(x + 0.5f, y + 0.5f, Math.max(0.0f, drawW - 1.0f), h * 0.42f, r * 0.8f,
                    rgb(0xFFFFFF, alpha * 0.28f));
        }
        ctx.roundedRectStroke(x, y, w, h, r, rgb(TRACK_EDGE, alpha * 0.9f), 0.75f);
    }
}
