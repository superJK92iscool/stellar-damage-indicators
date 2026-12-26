package dev.stellar.indicators.core.ui;

import dev.sixik.unigui.api.layout.LayoutContext;
import dev.sixik.unigui.api.math.RectView;
import dev.sixik.unigui.api.render.DrawScope;
import dev.sixik.unigui.api.render.RenderContext;
import dev.sixik.unigui.impl.widget.WidgetBase;
import dev.stellar.indicators.core.DamageTracker;
import dev.stellar.indicators.core.Platform;
import dev.stellar.indicators.core.StellarCore;
import dev.stellar.indicators.core.TargetTracker;
import dev.stellar.indicators.core.WorldProjector;
import dev.stellar.indicators.core.config.StellarConfig;

/**
 * Root of the UniGUI HUD layer. Fills the screen and draws, back to front: health bars over mobs,
 * floating damage numbers and the target panel.
 */
public final class IndicatorHudWidget extends WidgetBase {
    private final TargetPanel panel = new TargetPanel();
    private float panelAlpha;
    private Object lastTarget;
    private long lastNanos;
    private boolean loggedError;

    public IndicatorHudWidget() {
        // Everything here animates or follows the config every frame. UniGUI caches the draw commands of leaf
        // widgets until they are invalidated, which froze the editor (and the HUD) on the modern backends.
        renderCachingEnabled(false);
    }

    @Override
    public void measure(LayoutContext context) {
        setDesiredSize(resolveDesiredSize(context, context.availableWidth(), context.availableHeight()));
    }

    // UniGUI 1.9 made render(RenderContext) final; widgets draw their own content here instead.
    @Override
    protected void paintContent(DrawScope draw) {
        RenderContext ctx = draw.context();
        Platform p = Platform.get();
        if (p.level() == null || p.player() == null || p.hideGui()) return;
        // The HUD editor draws its own preview.
        if (p.screenOpen() && HudEditorWidget.isOpen()) return;
        p.beforeHudFrame();

        long now = System.nanoTime();
        float dt = lastNanos == 0L ? 0.016f : Math.min(0.1f, (now - lastNanos) / 1.0e9f);
        lastNanos = now;

        RectView b = layoutBounds();
        try {
            drawWorldBars(ctx, b);
            drawDamageNumbers(ctx, b);
            drawTargetPanel(ctx, b, dt);
        } catch (RuntimeException e) {
            // Never take the game down because of a HUD drawing problem; log it once.
            if (!loggedError) {
                loggedError = true;
                StellarCore.LOGGER.error("Stellar Damage Indicators HUD failed to draw", e);
            }
        }
    }

    private void drawTargetPanel(RenderContext ctx, RectView b, float dt) {
        boolean show = StellarConfig.targetHud.enabled && TargetTracker.visible();
        Object target = TargetTracker.target();
        if (target != null) lastTarget = target;
        panelAlpha += ((show ? 1.0f : 0.0f) - panelAlpha) * Math.min(1.0f, dt * (show ? 10.0f : 6.0f));
        if (panelAlpha < 0.01f || lastTarget == null) return;
        panel.update(lastTarget);
        float w = TargetPanel.width();
        float h = TargetPanel.height(lastTarget);
        float x = b.x() + (float) StellarConfig.targetHud.x * Math.max(0.0f, b.width() - w);
        float y = b.y() + (float) StellarConfig.targetHud.y * Math.max(0.0f, b.height() - h);
        // Small slide-in from the left/top as it fades in.
        float slide = (1.0f - panelAlpha) * 6.0f;
        panel.draw(ctx, lastTarget, x - slide, y, panelAlpha, null);
    }

    private void drawWorldBars(RenderContext ctx, RectView b) {
        if (!StellarConfig.worldBars.enabled) return;
        float cfg = (float) StellarConfig.worldBars.scale;
        for (WorldProjector.Projected<Object> p : WorldProjector.bars()) {
            Object entity = p.value();
            Platform platform = Platform.get();
            float pxPerBlock = p.blockFraction() * b.height();
            float w = Gfx.clamp(pxPerBlock * 0.9f, 22.0f, 60.0f) * cfg;
            float h = Math.max(3.0f, w * 0.1f);
            float cx = b.x() + p.fx() * b.width();
            float cy = b.y() + p.fy() * b.height();
            float max = Math.max(1.0f, platform.maxHealth(entity));
            float fraction = Gfx.clamp01(platform.health(entity) / max);
            float alpha = Gfx.clamp01(1.4f - p.depth() / Math.max(4.0f, StellarConfig.worldBars.range));
            float x = cx - w * 0.5f;
            float y = cy - h;
            ctx.roundedRectFilled(x - 2, y - 2, w + 4, h + 4, h * 0.5f + 2, Gfx.rgb(Gfx.PANEL_TINT, alpha * 0.55f));
            Gfx.bar(ctx, x, y, w, h, fraction, fraction, Gfx.healthColor(fraction), alpha);
            if (w >= 30.0f) {
                String text = TargetPanel.formatHealth(Math.max(0.0f, platform.health(entity))) + " / " + TargetPanel.formatHealth(max);
                float ts = Gfx.clamp(w / 80.0f, 0.45f, 0.8f);
                float tw = Gfx.textWidth(ctx, text) * ts;
                Gfx.outlinedText(ctx, text, cx - tw * 0.5f, y - Gfx.LINE_HEIGHT * ts - 1.5f, ts, Gfx.TEXT, alpha);
            }
        }
    }

    private void drawDamageNumbers(RenderContext ctx, RectView b) {
        if (!StellarConfig.damageNumbers.enabled) return;
        int damageRgb = StellarConfig.parseColor(StellarConfig.damageNumbers.damageColor, 0xFF6B8B);
        int healRgb = StellarConfig.parseColor(StellarConfig.damageNumbers.healColor, 0x5CFFC8);
        float cfg = (float) StellarConfig.damageNumbers.scale;
        float partial = WorldProjector.partialTicks();
        for (WorldProjector.Projected<DamageTracker.DamageNumber> p : WorldProjector.numbers()) {
            DamageTracker.DamageNumber n = p.value();
            float age = n.age + partial;
            float life = DamageTracker.NUMBER_LIFETIME;
            // Pop in with a small overshoot, then fade out over the last 40%.
            float t = Gfx.clamp01(age / 5.0f);
            float pop = 1.0f + 0.45f * (float) Math.sin(t * Math.PI) * (1.0f - t * 0.3f);
            float alpha = age < life * 0.6f ? 1.0f : Gfx.clamp01(1.0f - (age - life * 0.6f) / (life * 0.4f));
            float pxPerBlock = p.blockFraction() * b.height();
            float scale = Gfx.clamp(pxPerBlock / 30.0f, 0.6f, 2.2f) * cfg * pop * (n.big ? 1.4f : 1.0f);
            boolean heal = n.amount < 0;
            String text = heal ? "+" + n.text : n.text;
            int rgb = heal ? healRgb : (n.big ? Gfx.lerpRgb(damageRgb, 0xFFD27A, 0.55f) : damageRgb);
            float tw = Gfx.textWidth(ctx, text) * scale;
            float x = b.x() + p.fx() * b.width() - tw * 0.5f;
            float y = b.y() + p.fy() * b.height() - Gfx.LINE_HEIGHT * scale * 0.5f;
            // Soft glow behind the digits
            ctx.addCircleFilled(x + tw * 0.5f, y + Gfx.LINE_HEIGHT * scale * 0.5f, Math.max(tw, 9 * scale) * 0.65f,
                    Gfx.rgb(rgb, alpha * 0.10f), 20);
            Gfx.outlinedText(ctx, text, x, y, scale, rgb, alpha);
        }
    }
}
