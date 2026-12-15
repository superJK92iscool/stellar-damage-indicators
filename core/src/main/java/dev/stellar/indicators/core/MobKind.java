package dev.stellar.indicators.core;

/** The type tag shown on the target panel. */
public enum MobKind {
    BOSS("stellarindicators.tag.boss", 0xC77DFF),
    PLAYER("stellarindicators.tag.player", 0x4FD1FF),
    HOSTILE("stellarindicators.tag.hostile", 0xFF5C7A),
    NEUTRAL("stellarindicators.tag.neutral", 0xFFD166),
    PASSIVE("stellarindicators.tag.passive", 0x5CFFB0);

    public final String key;
    public final int rgb;

    MobKind(String key, int rgb) {
        this.key = key;
        this.rgb = rgb;
    }
}
