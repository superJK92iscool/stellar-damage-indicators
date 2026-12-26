package dev.stellar.indicators.core.ui;

import dev.sixik.unigui.api.core.UIContext;
import dev.sixik.unigui.api.event.Event;
import dev.sixik.unigui.api.event.EventPhase;
import dev.sixik.unigui.api.event.PointerEvent;
import dev.sixik.unigui.api.event.PointerMovedEvent;
import dev.sixik.unigui.api.event.PointerPressedEvent;
import dev.sixik.unigui.api.event.PointerReleasedEvent;
import dev.sixik.unigui.api.event.ScrollEvent;
import dev.sixik.unigui.api.input.PointerButton;
import dev.sixik.unigui.api.layout.LayoutContext;
import dev.sixik.unigui.api.math.RectView;
import dev.sixik.unigui.api.render.DrawScope;
import dev.sixik.unigui.api.render.RenderContext;
import dev.sixik.unigui.api.screen.UniScreen;
import dev.sixik.unigui.impl.widget.WidgetBase;
import dev.stellar.indicators.core.Platform;
import dev.stellar.indicators.core.StellarCore;
import dev.stellar.indicators.core.TargetTracker;
import dev.stellar.indicators.core.config.StellarConfig;

/**
 * Full-screen editor: drag the target panel to move it, scroll to resize, Reset / Done buttons.
 * Position and size are written to the config when the editor closes.
 */
public final class HudEditorWidget extends WidgetBase {
    private static boolean open;
    private static UniScreen screen;

    private final TargetPanel panel = new TargetPanel();
    private boolean dragging;
    private float grabX;
    private float grabY;
    private float mouseX = -1;
    private float mouseY = -1;

    public HudEditorWidget() {
        // Everything here animates or follows the config every frame. UniGUI caches the draw commands of leaf
        // widgets until they are invalidated, which froze the editor (and the HUD) on the modern backends.
        renderCachingEnabled(false);
    }

    public static boolean isOpen() {
        return open;
    }

    public static void openEditor() {
        if (open) return;
        open = true;
        HudEditorWidget root = new HudEditorWidget();
        screen = new UniScreen(Platform.get().translate("key.stellarindicators.edit_hud"), root)
                .pauseGame(false)
                .onClose(() -> {
                    open = false;
                    screen = null;
                    StellarConfig.save();
                });
        screen.openGui();
    }

    /** Safety net in case the screen was closed without its close callback running. */
    public static void tickWatchdog() {
        if (open && !Platform.get().screenOpen()) {
            open = false;
            screen = null;
            StellarConfig.save();
        }
    }

    private static void closeEditor() {
        if (screen != null) screen.closeGui();
    }

    @Override
    public void measure(LayoutContext context) {
        setDesiredSize(resolveDesiredSize(context, context.availableWidth(), context.availableHeight()));
    }

    private float panelX(RectView b) {
        return b.x() + (float) StellarConfig.targetHud.x * Math.max(0.0f, b.width() - TargetPanel.width());
    }

    private float panelY(RectView b) {
        return b.y() + (float) StellarConfig.targetHud.y * Math.max(0.0f, b.height() - TargetPanel.height(previewEntity()));
    }

    /** The mob shown in the preview: your current target, or yourself when nothing is targeted. */
    private static Object previewEntity() {
        Object target = TargetTracker.target();
        return target != null ? target : Platform.get().player();
    }

    // Buttons, centred: Style (76) · Reset (60) · Done (60), 6px gaps.
    private float[] styleButton(RectView b) {
        return new float[]{b.x() + b.width() * 0.5f - 104, b.y() + b.height() - 30, 76, 18};
    }

    private float[] resetButton(RectView b) {
        return new float[]{b.x() + b.width() * 0.5f - 22, b.y() + b.height() - 30, 60, 18};
    }

    private float[] doneButton(RectView b) {
        return new float[]{b.x() + b.width() * 0.5f + 44, b.y() + b.height() - 30, 60, 18};
    }

    private static String styleLabel() {
        String key = "stellarindicators.style." + StellarConfig.targetHud.healthStyle.name().toLowerCase(java.util.Locale.ROOT);
        return Platform.get().translate("stellarindicators.editor.style", Platform.get().translate(key));
    }

    private static boolean inside(float[] r, float x, float y) {
        return x >= r[0] && y >= r[1] && x <= r[0] + r[2] && y <= r[1] + r[3];
    }

    @Override
    public void handle(Event event) {
        if (event instanceof PointerEvent pointer && pointer.phase() == EventPhase.CAPTURE) return;
        RectView b = layoutBounds();
        if (event instanceof PointerMovedEvent moved) {
            mouseX = moved.rootX();
            mouseY = moved.rootY();
        }
        if (event instanceof PointerPressedEvent pointer && pointer.button() == PointerButton.PRIMARY) {
            float x = pointer.rootX(), y = pointer.rootY();
            if (inside(styleButton(b), x, y)) {
                StellarConfig.targetHud.healthStyle = StellarConfig.targetHud.healthStyle.next();
                StellarConfig.save();
                event.cancel();
                return;
            }
            if (inside(resetButton(b), x, y)) {
                StellarConfig.targetHud.x = 0.01;
                StellarConfig.targetHud.y = 0.02;
                StellarConfig.targetHud.scale = 1.0;
                StellarConfig.save();
                event.cancel();
                return;
            }
            if (inside(doneButton(b), x, y)) {
                event.cancel();
                closeEditor();
                return;
            }
            float px = panelX(b), py = panelY(b);
            if (x >= px && y >= py && x <= px + TargetPanel.width() && y <= py + TargetPanel.height(previewEntity())) {
                dragging = true;
                grabX = x - px;
                grabY = y - py;
                UIContext context = uiContext();
                if (context != null) context.capturePointer(pointer.pointerId(), this);
                event.cancel();
            }
        } else if (event instanceof PointerMovedEvent pointer && dragging) {
            moveTo(b, pointer.rootX() - grabX, pointer.rootY() - grabY);
            event.cancel();
        } else if (event instanceof PointerReleasedEvent pointer && dragging && pointer.button() == PointerButton.PRIMARY) {
            moveTo(b, pointer.rootX() - grabX, pointer.rootY() - grabY);
            dragging = false;
            UIContext context = uiContext();
            if (context != null) context.releasePointer(pointer.pointerId(), this);
            StellarConfig.save();
            event.cancel();
        } else if (event instanceof ScrollEvent scroll && scroll.deltaY() != 0.0f) {
            double next = StellarConfig.targetHud.scale + Math.signum(scroll.deltaY()) * 0.05;
            StellarConfig.targetHud.scale = Math.round(Math.max(0.5, Math.min(2.5, next)) * 100.0) / 100.0;
            event.cancel();
        }
    }

    private void moveTo(RectView b, float x, float y) {
        float freeW = Math.max(1.0f, b.width() - TargetPanel.width());
        float freeH = Math.max(1.0f, b.height() - TargetPanel.height(previewEntity()));
        double fx = Gfx.clamp01((x - b.x()) / freeW);
        double fy = Gfx.clamp01((y - b.y()) / freeH);
        // Snap to the centre lines and edges when close.
        if (Math.abs(fx - 0.5) * freeW < 4) fx = 0.5;
        if (Math.abs(fy - 0.5) * freeH < 4) fy = 0.5;
        StellarConfig.targetHud.x = Math.round(fx * 1000.0) / 1000.0;
        StellarConfig.targetHud.y = Math.round(fy * 1000.0) / 1000.0;
    }

    // UniGUI 1.9 made render(RenderContext) final; widgets draw their own content here instead.
    @Override
    protected void paintContent(DrawScope draw) {
        RenderContext ctx = draw.context();
        try {
            renderEditor(ctx);
        } catch (RuntimeException e) {
            StellarCore.LOGGER.error("HUD editor failed to draw", e);
            closeEditor();
        }
    }

    private void renderEditor(RenderContext ctx) {
        RectView b = layoutBounds();

        // Dim the game and draw a faint alignment grid.
        ctx.rectFilled(b.x(), b.y(), b.width(), b.height(), Gfx.rgb(0x02040F, 0.55f));
        for (float gx = b.x(); gx < b.x() + b.width(); gx += 20) {
            ctx.addLine(gx, b.y(), gx, b.y() + b.height(), Gfx.rgb(Gfx.BORDER, 0.06f), 1.0f);
        }
        for (float gy = b.y(); gy < b.y() + b.height(); gy += 20) {
            ctx.addLine(b.x(), gy, b.x() + b.width(), gy, Gfx.rgb(Gfx.BORDER, 0.06f), 1.0f);
        }
        float midX = b.x() + b.width() * 0.5f, midY = b.y() + b.height() * 0.5f;
        ctx.addLine(midX, b.y(), midX, b.y() + b.height(), Gfx.rgb(Gfx.CYAN, 0.18f), 1.0f);
        ctx.addLine(b.x(), midY, b.x() + b.width(), midY, Gfx.rgb(Gfx.CYAN, 0.18f), 1.0f);

        // Preview with the current target, or yourself if nothing is targeted.
        Object preview = TargetTracker.target();
        String nameOverride = null;
        if (preview == null) {
            preview = Platform.get().player();
            nameOverride = Platform.get().translate("stellarindicators.editor.preview");
        }
        float px = panelX(b), py = panelY(b);
        float w = TargetPanel.width(), h = TargetPanel.height(preview);
        if (preview != null) {
            panel.update(preview);
            panel.draw(ctx, preview, px, py, 1.0f, nameOverride);
        }
        boolean hover = mouseX >= px && mouseY >= py && mouseX <= px + w && mouseY <= py + h;
        ctx.roundedRectStroke(px - 3, py - 3, w + 6, h + 6, 9, Gfx.rgb(Gfx.CYAN, dragging ? 0.95f : hover ? 0.7f : 0.4f), 1.0f);
        String size = Math.round(StellarConfig.targetHud.scale * 100) + "%";
        Gfx.outlinedText(ctx, size, px + w - Gfx.textWidth(ctx, size) * 0.7f, py + h + 5, 0.7f, Gfx.CYAN, 0.9f);

        // Hint
        String hint = Platform.get().translate("stellarindicators.editor.hint");
        float hw = Gfx.textWidth(ctx, hint) * 0.8f;
        float hx = midX - hw * 0.5f, hy = b.y() + b.height() - 48;
        ctx.roundedRectFilled(hx - 8, hy - 4, hw + 16, 15, 7.5f, Gfx.rgb(Gfx.PANEL_TINT, 0.85f));
        ctx.roundedRectStroke(hx - 8, hy - 4, hw + 16, 15, 7.5f, Gfx.rgb(Gfx.BORDER, 0.6f), 0.75f);
        Gfx.text(ctx, hint, hx, hy, 0.8f, Gfx.TEXT_DIM, 1.0f);

        button(ctx, styleButton(b), styleLabel(), false);
        button(ctx, resetButton(b), Platform.get().translate("stellarindicators.editor.reset"), false);
        button(ctx, doneButton(b), Platform.get().translate("stellarindicators.editor.done"), true);
    }

    private void button(RenderContext ctx, float[] r, String label, boolean primary) {
        boolean hover = inside(r, mouseX, mouseY);
        int base = primary ? Gfx.BORDER : Gfx.TRACK_EDGE;
        ctx.roundedRectFilled(r[0], r[1], r[2], r[3], 6, Gfx.rgb(primary ? 0x1B2A6B : Gfx.PANEL_TINT, hover ? 0.98f : 0.85f));
        ctx.roundedRectStroke(r[0], r[1], r[2], r[3], 6, Gfx.rgb(hover ? Gfx.CYAN : base, 0.9f), 1.0f);
        float tw = Gfx.textWidth(ctx, label);
        Gfx.shadowText(ctx, label, r[0] + (r[2] - tw) * 0.5f, r[1] + (r[3] - Gfx.LINE_HEIGHT) * 0.5f + 0.5f, 1.0f,
                Gfx.TEXT, 1.0f);
    }
}
