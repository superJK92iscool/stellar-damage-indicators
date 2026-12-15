package dev.stellar.indicators.core.config;

import dev.stellar.indicators.core.Platform;

/**
 * All settings. The values live here for every Minecraft version; each version decides how they are stored
 * (Forge's config on 1.12.2, {@link ConfigFile} elsewhere).
 */
public final class StellarConfig {

    /** Target panel shown for the mob you are looking at. */
    public static final TargetHud targetHud = new TargetHud();

    /** Floating damage / heal numbers. */
    public static final DamageNumbers damageNumbers = new DamageNumbers();

    /** Small health bars drawn above mobs in the world. */
    public static final WorldBars worldBars = new WorldBars();

    public static final class TargetHud {
        @Comment("Show the target panel")
        public boolean enabled = true;

        @Comment("Horizontal position, 0 = left edge, 1 = right edge. Easier to set with the in-game editor (default key: H)")
        @Range(min = 0.0, max = 1.0)
        public double x = 0.01;

        @Comment("Vertical position, 0 = top edge, 1 = bottom edge")
        @Range(min = 0.0, max = 1.0)
        public double y = 0.02;

        @Comment("Panel size multiplier")
        @Range(min = 0.5, max = 2.5)
        public double scale = 1.0;

        @Comment("Show a 3D portrait of the mob")
        public boolean showPortrait = true;

        @Comment("Show the mob's armor and armor toughness")
        public boolean showArmor = true;

        @Comment("Show health as numbers (e.g. 14.5 / 20)")
        public boolean showNumbers = true;

        @Comment("How health is shown on the target panel: BAR, HEARTS or BOTH. Can also be switched in the in-game editor (default key: H)")
        public HealthStyle healthStyle = HealthStyle.BAR;

        @Comment("How long the panel stays after you look away, in ticks (20 = 1 second)")
        @Range(min = 0, max = 600)
        public int hideDelayTicks = 60;

        @Comment("How far away a mob can be targeted, in blocks")
        @Range(min = 4, max = 128)
        public int range = 32;
    }

    public enum HealthStyle {
        BAR, HEARTS, BOTH;

        public boolean bar() {
            return this != HEARTS;
        }

        public boolean hearts() {
            return this != BAR;
        }

        public HealthStyle next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    public static final class DamageNumbers {
        @Comment("Show floating damage numbers")
        public boolean enabled = true;

        @Comment("Also show green numbers when a mob heals")
        public boolean showHealing = true;

        @Comment("Text size multiplier")
        @Range(min = 0.25, max = 4.0)
        public double scale = 1.0;

        @Comment("Only track mobs within this many blocks")
        @Range(min = 4, max = 128)
        public int range = 32;

        @Comment("Damage colour as hex RRGGBB")
        public String damageColor = "FF6B8B";

        @Comment("Heal colour as hex RRGGBB")
        public String healColor = "5CFFC8";
    }

    public static final class WorldBars {
        @Comment("Show a health bar above mobs that were recently hurt (and your current target)")
        public boolean enabled = true;

        @Comment("How long the bar stays after a mob is hurt, in ticks")
        @Range(min = 0, max = 1200)
        public int showTicks = 100;

        @Comment("Bar size multiplier")
        @Range(min = 0.25, max = 4.0)
        public double scale = 1.0;

        @Comment("Only show bars within this many blocks")
        @Range(min = 4, max = 128)
        public int range = 24;
    }

    /** Section name to section object, in file order. */
    public static Object[][] sections() {
        return new Object[][]{
                {"targetHud", "Target panel shown for the mob you are looking at", targetHud},
                {"damageNumbers", "Floating damage / heal numbers", damageNumbers},
                {"worldBars", "Small health bars drawn above mobs in the world", worldBars},
        };
    }

    private StellarConfig() {
    }

    public static void save() {
        Platform.get().saveConfig();
    }

    public static int parseColor(String hex, int fallback) {
        if (hex == null) return fallback;
        String clean = hex.trim();
        if (clean.startsWith("#")) clean = clean.substring(1);
        if (clean.startsWith("0x") || clean.startsWith("0X")) clean = clean.substring(2);
        try {
            return (int) Long.parseLong(clean, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME)
    @java.lang.annotation.Target(java.lang.annotation.ElementType.FIELD)
    public @interface Comment {
        String value();
    }

    @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME)
    @java.lang.annotation.Target(java.lang.annotation.ElementType.FIELD)
    public @interface Range {
        double min();

        double max();
    }
}
