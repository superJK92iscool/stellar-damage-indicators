package dev.stellar.indicators.client.ui;

import dev.sixik.unigui.api.render.DrawPoint;
import dev.sixik.unigui.api.render.RenderContext;
import dev.sixik.unigui.api.render.SimpleTextureHandle;
import dev.sixik.unigui.api.render.TextureHandle;
import dev.sixik.unigui.cleanroom.backend.CleanroomGuiRenderBackend;
import dev.stellar.indicators.StellarIndicators;
import dev.stellar.indicators.config.StellarConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;

import java.util.Locale;

/**
 * Draws the target panel: starfield card, 3D portrait, name + type tag, health bar, health numbers and armor.
 * Holds the smoothing state (eased health and the delayed damage "trail").
 */
final class TargetPanel {
    static final float BASE_WIDTH = 176.0f;
    static final float BASE_HEIGHT = 58.0f;
    private static final float RADIUS = 7.0f;
    private static final float PORTRAIT = 44.0f;

    static final TextureHandle BACKGROUND = new SimpleTextureHandle(
            StellarIndicators.MOD_ID + ":textures/gui/space_bg.png", 1920, 1280);

    private int entityId = Integer.MIN_VALUE;
    private float shownHealth;
    private float trailHealth;
    private float trailHold;
    private long lastNanos;

    static float width() {
        return BASE_WIDTH * scale();
    }

    /** Panel height for this mob with the current health style (heart rows can add height). */
    static float height(EntityLivingBase entity) {
        return unscaledHeight(entity) * scale();
    }

    private static float heartsTop() {
        return StellarConfig.targetHud.healthStyle.bar() ? 30.0f : 19.0f;
    }

    /** Unscaled y offset of the numbers row (heart + health, armor). */
    private static float numbersRow(EntityLivingBase entity) {
        StellarConfig.HealthStyle style = StellarConfig.targetHud.healthStyle;
        if (!style.hearts()) return 33.0f;
        float max = entity == null ? 20.0f : Math.max(1.0f, entity.getMaxHealth());
        return heartsTop() + Gfx.heartRows(max) * Gfx.HEART_ROW_STEP + 4.0f;
    }

    private static float unscaledHeight(EntityLivingBase entity) {
        return Math.max(BASE_HEIGHT, numbersRow(entity) + 25.0f);
    }

    static float scale() {
        return (float) StellarConfig.targetHud.scale;
    }

    /** Eases the displayed values toward the entity's real health. Call once per frame. */
    void update(EntityLivingBase entity) {
        long now = System.nanoTime();
        float dt = lastNanos == 0L ? 0.016f : Math.min(0.1f, (now - lastNanos) / 1.0e9f);
        lastNanos = now;
        if (entity == null) return;
        float health = Math.max(0.0f, entity.getHealth());
        if (entity.getEntityId() != entityId) {
            entityId = entity.getEntityId();
            shownHealth = health;
            trailHealth = health;
            trailHold = 0.0f;
            return;
        }
        shownHealth += (health - shownHealth) * Math.min(1.0f, dt * 14.0f);
        if (health >= trailHealth) {
            trailHealth = health;
            trailHold = 0.0f;
        } else {
            trailHold += dt;
            if (trailHold > 0.4f) trailHealth += (health - trailHealth) * Math.min(1.0f, dt * 4.0f);
        }
    }

    void draw(RenderContext ctx, EntityLivingBase entity, float x, float y, float alpha, String nameOverride) {
        if (entity == null || alpha <= 0.01f) return;
        float s = scale();
        float w = BASE_WIDTH * s;
        float h = unscaledHeight(entity) * s;
        float r = RADIUS * s;
        float time = (System.nanoTime() / 1.0e9f) % 10000.0f;

        // Outer glow
        ctx.roundedRectFilled(x - 3 * s, y - 3 * s, w + 6 * s, h + 6 * s, r + 3 * s, Gfx.rgb(Gfx.GLOW, alpha * 0.07f));
        ctx.roundedRectFilled(x - 1.5f * s, y - 1.5f * s, w + 3 * s, h + 3 * s, r + 1.5f * s, Gfx.rgb(Gfx.GLOW, alpha * 0.12f));

        // Starfield background with a slow drift, then a navy tint so text stays readable.
        float drift = 0.075f + 0.075f * (float) Math.sin(time * 0.05f);
        float uSpan = 0.85f;
        float vSpan = Gfx.clamp(uSpan * 1920.0f / (w / h) / 1280.0f, 0.1f, 1.0f);
        float v0 = 0.5f - vSpan * 0.5f;
        ctx.addImageRounded(BACKGROUND, x, y, w, h, new DrawPoint(drift, v0), new DrawPoint(drift + uSpan, v0 + vSpan),
                Gfx.rgb(0xFFFFFF, alpha), r);
        ctx.roundedRectFilled(x, y, w, h, r, Gfx.rgb(Gfx.PANEL_TINT, alpha * 0.48f));

        // Border with a highlight along the top edge.
        ctx.roundedRectStroke(x, y, w, h, r, Gfx.rgb(Gfx.BORDER, alpha * 0.75f), Math.max(0.75f, s));
        ctx.addLine(x + r, y + 0.75f * s, x + w - r, y + 0.75f * s, Gfx.rgb(Gfx.BORDER_HI, alpha * 0.35f), 0.75f);

        float contentX = x + 8 * s;
        if (StellarConfig.targetHud.showPortrait) {
            drawPortrait(ctx, entity, x + 7 * s, y + 7 * s, PORTRAIT * s, alpha, time);
            contentX = x + (7 + PORTRAIT + 7) * s;
        }
        float contentW = x + w - 8 * s - contentX;

        // Name and type tag
        Tag tag = Tag.of(entity);
        String tagText = I18n.format(tag.key);
        float tagScale = 0.62f * s;
        float tagW = Gfx.textWidth(ctx, tagText) * tagScale + 7 * s;
        float tagH = 8.5f * s;
        float tagX = x + w - 8 * s - tagW;
        float tagY = y + 7.5f * s;
        ctx.roundedRectFilled(tagX, tagY, tagW, tagH, tagH * 0.5f, Gfx.rgb(tag.rgb, alpha * 0.18f));
        ctx.roundedRectStroke(tagX, tagY, tagW, tagH, tagH * 0.5f, Gfx.rgb(tag.rgb, alpha * 0.7f), 0.6f);
        Gfx.text(ctx, tagText, tagX + 3.5f * s, tagY + (tagH - Gfx.LINE_HEIGHT * tagScale) * 0.5f + 0.4f * s,
                tagScale, tag.rgb, alpha);

        String name = nameOverride != null ? nameOverride : entity.getDisplayName().getUnformattedText();
        float nameMax = (tagX - 4 * s) - contentX;
        name = ellipsize(ctx, name, nameMax / s);
        Gfx.shadowText(ctx, name, contentX, y + 7 * s, s, Gfx.TEXT, alpha);

        // Health bar
        float max = Math.max(1.0f, entity.getMaxHealth());
        float fraction = Gfx.clamp01(shownHealth / max);
        float trail = Gfx.clamp01(trailHealth / max);
        int fill = Gfx.healthColor(fraction);
        if (fraction < 0.25f) {
            float pulse = 0.5f + 0.5f * (float) Math.sin(time * 8.0f);
            fill = Gfx.lerpRgb(fill, 0xFFFFFF, pulse * 0.25f);
        }
        float barY = y + 20 * s;
        StellarConfig.HealthStyle style = StellarConfig.targetHud.healthStyle;
        if (style.bar()) {
            Gfx.bar(ctx, contentX, barY, contentW, 7 * s, fraction, trail, fill, alpha);
        }
        if (style.hearts()) {
            Gfx.heartRows(ctx, contentX, y + heartsTop() * s, s, Math.max(0.0f, entity.getHealth()), max, alpha);
        }

        // Numbers row: heart + health, armor (+ toughness)
        float rowY = y + numbersRow(entity) * s;
        float cursor = contentX;
        float icon = 9 * s; // vanilla HUD icons are 9x9 pixels
        if (StellarConfig.targetHud.showNumbers) {
            Gfx.heart(ctx, cursor, rowY - 0.5f * s, icon, alpha);
            cursor += icon + 3 * s;
            String hp = formatHealth(Math.max(0.0f, entity.getHealth()));
            Gfx.shadowText(ctx, hp, cursor, rowY, s, Gfx.TEXT, alpha);
            cursor += Gfx.textWidth(ctx, hp) * s;
            String maxText = " / " + formatHealth(max);
            Gfx.shadowText(ctx, maxText, cursor, rowY, s, Gfx.TEXT_DIM, alpha);
            cursor += Gfx.textWidth(ctx, maxText) * s + 8 * s;
        }
        if (StellarConfig.targetHud.showArmor) {
            int armor = entity.getTotalArmorValue();
            float toughness = toughness(entity);
            Gfx.armor(ctx, cursor, rowY - 0.5f * s, icon, armor, alpha);
            cursor += icon + 3 * s;
            String armorText = Integer.toString(armor);
            Gfx.shadowText(ctx, armorText, cursor, rowY, s, armor > 0 ? Gfx.TEXT : Gfx.TEXT_DIM, alpha);
            cursor += Gfx.textWidth(ctx, armorText) * s;
            if (toughness >= 0.5f) {
                String t = " +" + formatHealth(toughness);
                Gfx.shadowText(ctx, t, cursor, rowY + 1.5f * s, 0.75f * s, Gfx.ARMOR, alpha);
            }
        }

        // Bottom line: percentage and distance
        float infoY = rowY + 12 * s;
        String pct = Math.round(Gfx.clamp01(entity.getHealth() / max) * 100.0f) + "%";
        Gfx.text(ctx, pct, contentX, infoY, 0.7f * s, Gfx.TEXT_DIM, alpha * 0.9f);
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player != null && entity != mc.player) {
            String dist = String.format(Locale.ROOT, "%.1fm", mc.player.getDistance(entity));
            float dw = Gfx.textWidth(ctx, dist) * 0.7f * s;
            Gfx.text(ctx, dist, x + w - 8 * s - dw, infoY, 0.7f * s, Gfx.TEXT_DIM, alpha * 0.9f);
        }
    }

    private static void drawPortrait(RenderContext ctx, EntityLivingBase entity, float px, float py, float size,
                                     float alpha, float time) {
        float r = 5.0f * (size / PORTRAIT);
        ctx.roundedRectFilled(px, py, size, size, r, Gfx.rgb(0x050822, alpha * 0.7f));
        // Faint radial "nebula" behind the mob
        ctx.addCircleFilled(px + size * 0.5f, py + size * 0.55f, size * 0.42f, Gfx.rgb(Gfx.VIOLET, alpha * 0.14f), 28);
        ctx.addCircleFilled(px + size * 0.5f, py + size * 0.55f, size * 0.26f, Gfx.rgb(Gfx.CYAN, alpha * 0.10f), 24);
        if (alpha > 0.35f) {
            float lookX = size * 0.5f + 40.0f * (float) Math.sin(time * 0.6f) + 25.0f;
            float lookY = size * 0.25f;
            float inset = 2.0f;
            ctx.pushClip(px + 1, py + 1, size - 2, size - 2);
            ctx.custom(backend -> {
                if (backend instanceof CleanroomGuiRenderBackend minecraft) {
                    minecraft.renderEntityPreview(entity, px + inset, py + inset, size - inset * 2, lookX, lookY, 1.0f);
                }
            });
            ctx.popClip();
        }
        ctx.roundedRectStroke(px, py, size, size, r, Gfx.rgb(Gfx.BORDER, alpha * 0.55f), 0.75f);
    }

    private static float toughness(EntityLivingBase entity) {
        IAttributeInstance attribute = entity.getEntityAttribute(SharedMonsterAttributes.ARMOR_TOUGHNESS);
        return attribute == null ? 0.0f : (float) attribute.getAttributeValue();
    }

    static String formatHealth(float value) {
        float rounded = Math.round(value * 10.0f) / 10.0f;
        if (Math.abs(rounded - Math.round(rounded)) < 0.05f) return Integer.toString(Math.round(rounded));
        return String.format(Locale.ROOT, "%.1f", rounded);
    }

    private static String ellipsize(RenderContext ctx, String text, float maxWidth) {
        if (Gfx.textWidth(ctx, text) <= maxWidth) return text;
        String cut = text;
        while (cut.length() > 1 && Gfx.textWidth(ctx, cut + "...") > maxWidth) cut = cut.substring(0, cut.length() - 1);
        return cut + "...";
    }

    private enum Tag {
        BOSS("stellarindicators.tag.boss", 0xC77DFF),
        PLAYER("stellarindicators.tag.player", Gfx.CYAN),
        HOSTILE("stellarindicators.tag.hostile", 0xFF5C7A),
        NEUTRAL("stellarindicators.tag.neutral", 0xFFD166),
        PASSIVE("stellarindicators.tag.passive", 0x5CFFB0);

        final String key;
        final int rgb;

        Tag(String key, int rgb) {
            this.key = key;
            this.rgb = rgb;
        }

        static Tag of(EntityLivingBase entity) {
            if (!entity.isNonBoss()) return BOSS;
            if (entity instanceof EntityPlayer) return PLAYER;
            if (entity instanceof IMob) return HOSTILE;
            if (entity instanceof EntityTameable tame && tame.isTamed()) return NEUTRAL;
            return PASSIVE;
        }
    }
}
