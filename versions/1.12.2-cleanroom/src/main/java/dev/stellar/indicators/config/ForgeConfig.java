package dev.stellar.indicators.config;

import dev.stellar.indicators.core.StellarCore;
import dev.stellar.indicators.core.config.ConfigFile;
import dev.stellar.indicators.core.config.StellarConfig;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Forge's view of the shared {@link StellarConfig}, so 1.12.2 keeps config/stellarindicators.cfg and the
 * Mods > Config screen. Values are copied to and from the shared config by field name.
 */
@Config(modid = StellarCore.MOD_ID, name = StellarCore.MOD_ID)
@Mod.EventBusSubscriber(modid = StellarCore.MOD_ID)
public final class ForgeConfig {

    @Config.Comment("Target panel shown for the mob you are looking at")
    public static final TargetHud targetHud = new TargetHud();

    @Config.Comment("Floating damage / heal numbers")
    public static final DamageNumbers damageNumbers = new DamageNumbers();

    @Config.Comment("Small health bars drawn above mobs in the world")
    public static final WorldBars worldBars = new WorldBars();

    public static final class TargetHud {
        @Config.Comment("Show the target panel")
        public boolean enabled = true;

        @Config.Comment("Horizontal position, 0 = left edge, 1 = right edge. Easier to set with the in-game editor (default key: H)")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public double x = 0.01;

        @Config.Comment("Vertical position, 0 = top edge, 1 = bottom edge")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public double y = 0.02;

        @Config.Comment("Panel size multiplier")
        @Config.RangeDouble(min = 0.5, max = 2.5)
        public double scale = 1.0;

        @Config.Comment("Show a 3D portrait of the mob")
        public boolean showPortrait = true;

        @Config.Comment("Show the mob's armor and armor toughness")
        public boolean showArmor = true;

        @Config.Comment("Show health as numbers (e.g. 14.5 / 20)")
        public boolean showNumbers = true;

        @Config.Comment("How health is shown on the target panel: BAR, HEARTS or BOTH. Can also be switched in the in-game editor (default key: H)")
        public StellarConfig.HealthStyle healthStyle = StellarConfig.HealthStyle.BAR;

        @Config.Comment("How long the panel stays after you look away, in ticks (20 = 1 second)")
        @Config.RangeInt(min = 0, max = 600)
        public int hideDelayTicks = 60;

        @Config.Comment("How far away a mob can be targeted, in blocks")
        @Config.RangeInt(min = 4, max = 128)
        public int range = 32;
    }

    public static final class DamageNumbers {
        @Config.Comment("Show floating damage numbers")
        public boolean enabled = true;

        @Config.Comment("Also show green numbers when a mob heals")
        public boolean showHealing = true;

        @Config.Comment("Text size multiplier")
        @Config.RangeDouble(min = 0.25, max = 4.0)
        public double scale = 1.0;

        @Config.Comment("Only track mobs within this many blocks")
        @Config.RangeInt(min = 4, max = 128)
        public int range = 32;

        @Config.Comment("Damage colour as hex RRGGBB")
        public String damageColor = "FF6B8B";

        @Config.Comment("Heal colour as hex RRGGBB")
        public String healColor = "5CFFC8";
    }

    public static final class WorldBars {
        @Config.Comment("Show a health bar above mobs that were recently hurt (and your current target)")
        public boolean enabled = true;

        @Config.Comment("How long the bar stays after a mob is hurt, in ticks")
        @Config.RangeInt(min = 0, max = 1200)
        public int showTicks = 100;

        @Config.Comment("Bar size multiplier")
        @Config.RangeDouble(min = 0.25, max = 4.0)
        public double scale = 1.0;

        @Config.Comment("Only show bars within this many blocks")
        @Config.RangeInt(min = 4, max = 128)
        public int range = 24;
    }

    private ForgeConfig() {
    }

    /** Forge config to shared config. */
    public static void pull() {
        ConfigFile.copyFields(targetHud, StellarConfig.targetHud);
        ConfigFile.copyFields(damageNumbers, StellarConfig.damageNumbers);
        ConfigFile.copyFields(worldBars, StellarConfig.worldBars);
    }

    /** Shared config to Forge config, then to disk. */
    public static void push() {
        ConfigFile.copyFields(StellarConfig.targetHud, targetHud);
        ConfigFile.copyFields(StellarConfig.damageNumbers, damageNumbers);
        ConfigFile.copyFields(StellarConfig.worldBars, worldBars);
        ConfigManager.sync(StellarCore.MOD_ID, Config.Type.INSTANCE);
    }

    @SubscribeEvent
    public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (StellarCore.MOD_ID.equals(event.getModID())) {
            ConfigManager.sync(StellarCore.MOD_ID, Config.Type.INSTANCE);
            pull();
        }
    }
}
