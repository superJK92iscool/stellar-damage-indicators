package dev.stellar.indicators.core;

import dev.stellar.indicators.core.config.StellarConfig;

/**
 * Remembers the living entity under the crosshair (found by each version's ray test, which follows ToroHealth's
 * longer-range {@code getMouseOver}, GPL-3.0) and how long ago it was seen.
 */
public final class TargetTracker {
    private static Object target;
    private static int ticksSinceSeen = Integer.MAX_VALUE / 2;

    private TargetTracker() {
    }

    public static Object target() {
        if (target == null) return null;
        Platform p = Platform.get();
        if (p.levelOf(target) != p.level() || p.isGone(target) && ticksSinceSeen > 20) {
            target = null;
        }
        return target;
    }

    /** Ticks since the crosshair was last on the target. */
    public static int ticksSinceSeen() {
        return ticksSinceSeen;
    }

    public static boolean visible() {
        return target() != null && ticksSinceSeen <= StellarConfig.targetHud.hideDelayTicks;
    }

    static void tick() {
        Platform p = Platform.get();
        if (p.level() == null || p.player() == null) {
            target = null;
            return;
        }
        ticksSinceSeen++;
        Object hit = p.pickTarget(StellarConfig.targetHud.range);
        if (hit != null) {
            target = hit;
            ticksSinceSeen = 0;
        }
    }
}
