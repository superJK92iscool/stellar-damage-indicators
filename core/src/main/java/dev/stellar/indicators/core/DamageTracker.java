package dev.stellar.indicators.core;

import dev.stellar.indicators.core.config.StellarConfig;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Watches the health of nearby mobs on the client and spawns floating numbers when it changes,
 * the same client-only approach ToroHealth uses.
 */
public final class DamageTracker {
    public static final int NUMBER_LIFETIME = 26;

    private static final Random RANDOM = new Random();
    private static final List<DamageNumber> NUMBERS = new ArrayList<>();
    private static final List<Object> BAR_ENTITIES = new ArrayList<>();
    private static Map<Integer, Float> lastHealth = new HashMap<>();
    private static Map<Integer, Float> nextHealth = new HashMap<>();
    /** Entity id to the tick it was last hurt or healed. */
    private static final Map<Integer, Integer> LAST_CHANGE = new HashMap<>();
    private static final double[] POS = new double[3];
    private static Object lastLevel;
    private static int clientTicks;

    private DamageTracker() {
    }

    public static List<DamageNumber> numbers() {
        return NUMBERS;
    }

    /** Living entities that should get an in-world health bar this tick. */
    public static List<Object> barEntities() {
        return BAR_ENTITIES;
    }

    public static int clientTicks() {
        return clientTicks;
    }

    static void tick() {
        Platform p = Platform.get();
        clientTicks++;
        Object level = p.level();
        Object player = p.player();
        if (level == null || player == null) {
            reset();
            return;
        }
        if (level != lastLevel) {
            reset();
            lastLevel = level;
        }

        for (Iterator<DamageNumber> it = NUMBERS.iterator(); it.hasNext(); ) {
            DamageNumber number = it.next();
            number.tick();
            if (number.age >= NUMBER_LIFETIME) it.remove();
        }

        int trackRange = Math.max(StellarConfig.damageNumbers.range, StellarConfig.worldBars.range);
        double trackRangeSq = (double) trackRange * trackRange;
        double numberRangeSq = (double) StellarConfig.damageNumbers.range * StellarConfig.damageNumbers.range;
        double barRangeSq = (double) StellarConfig.worldBars.range * StellarConfig.worldBars.range;
        Object target = TargetTracker.visible() ? TargetTracker.target() : null;

        BAR_ENTITIES.clear();
        nextHealth.clear();
        p.forEachLiving(entity -> {
            double distanceSq = p.distanceSq(entity, player);
            if (distanceSq > trackRangeSq) return;

            int id = p.id(entity);
            float health = p.health(entity);
            nextHealth.put(id, health);
            Float last = lastHealth.get(id);
            if (last != null) {
                float delta = last - health;
                if (Math.abs(delta) >= 0.05f) {
                    LAST_CHANGE.put(id, clientTicks);
                    if (entity != player && distanceSq <= numberRangeSq) spawn(p, entity, delta);
                }
            }

            if (entity == player || !StellarConfig.worldBars.enabled || distanceSq > barRangeSq) return;
            if (p.hiddenFrom(entity, player)) return;
            boolean recentlyChanged = clientTicks - LAST_CHANGE.getOrDefault(id, Integer.MIN_VALUE / 2)
                    <= StellarConfig.worldBars.showTicks;
            if ((recentlyChanged || entity == target) && p.canSee(player, entity)) BAR_ENTITIES.add(entity);
        });
        Map<Integer, Float> swap = lastHealth;
        lastHealth = nextHealth;
        nextHealth = swap;
        if (LAST_CHANGE.size() > 512) LAST_CHANGE.clear();
    }

    private static void spawn(Platform p, Object entity, float damage) {
        if (!StellarConfig.damageNumbers.enabled) return;
        if (damage < 0 && !StellarConfig.damageNumbers.showHealing) return;
        p.position(entity, 1.0f, POS);
        float width = p.width(entity);
        double x = POS[0] + (RANDOM.nextDouble() - 0.5) * width * 0.6;
        double y = POS[1] + p.height(entity) + 0.15 + RANDOM.nextDouble() * 0.2;
        double z = POS[2] + (RANDOM.nextDouble() - 0.5) * width * 0.6;
        float maxHealth = Math.max(1.0f, p.maxHealth(entity));
        NUMBERS.add(new DamageNumber(x, y, z, damage, Math.abs(damage) / maxHealth >= 0.3f));
        if (NUMBERS.size() > 96) NUMBERS.remove(0);
    }

    private static void reset() {
        NUMBERS.clear();
        BAR_ENTITIES.clear();
        lastHealth.clear();
        nextHealth.clear();
        LAST_CHANGE.clear();
        lastLevel = null;
    }

    /** One floating number. Positions are world coordinates, moved each client tick. */
    public static final class DamageNumber {
        public double x, y, z;
        public double prevX, prevY, prevZ;
        private double motionX, motionY, motionZ;
        public final float amount;
        public final boolean big;
        public final String text;
        public int age;

        DamageNumber(double x, double y, double z, float amount, boolean big) {
            this.x = this.prevX = x;
            this.y = this.prevY = y;
            this.z = this.prevZ = z;
            this.amount = amount;
            this.big = big;
            this.motionX = RANDOM.nextGaussian() * 0.012;
            this.motionY = 0.085;
            this.motionZ = RANDOM.nextGaussian() * 0.012;
            this.text = formatAmount(Math.abs(amount));
        }

        void tick() {
            prevX = x;
            prevY = y;
            prevZ = z;
            x += motionX;
            y += motionY;
            z += motionZ;
            motionX *= 0.9;
            motionZ *= 0.9;
            motionY = motionY * 0.82;
            age++;
        }
    }

    /** 14.5 stays 14.5, 14.0 becomes 14. */
    public static String formatAmount(float value) {
        float rounded = Math.round(value * 10.0f) / 10.0f;
        if (Math.abs(rounded - Math.round(rounded)) < 0.05f) return Integer.toString(Math.round(rounded));
        return String.format(Locale.ROOT, "%.1f", rounded);
    }
}
