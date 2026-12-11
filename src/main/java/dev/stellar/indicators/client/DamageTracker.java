package dev.stellar.indicators.client;

import dev.stellar.indicators.config.StellarConfig;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Watches the health of nearby mobs on the client and spawns floating numbers when it changes,
 * the same client-only approach ToroHealth uses.
 */
public final class DamageTracker {
    public static final int NUMBER_LIFETIME = 26;

    private static final Random RANDOM = new Random();
    private static final List<DamageNumber> NUMBERS = new ArrayList<>();
    private static final List<EntityLivingBase> BAR_ENTITIES = new ArrayList<>();
    private static Int2FloatOpenHashMap lastHealth = new Int2FloatOpenHashMap();
    private static Int2FloatOpenHashMap nextHealth = new Int2FloatOpenHashMap();
    /** Entity id to the tick it was last hurt or healed. */
    private static final Int2IntOpenHashMap LAST_CHANGE = new Int2IntOpenHashMap();

    static {
        LAST_CHANGE.defaultReturnValue(Integer.MIN_VALUE / 2);
    }
    private static World lastWorld;
    private static int clientTicks;

    private DamageTracker() {
    }

    public static List<DamageNumber> numbers() {
        return NUMBERS;
    }

    /** Living entities that should get an in-world health bar this tick. */
    public static List<EntityLivingBase> barEntities() {
        return BAR_ENTITIES;
    }

    public static int clientTicks() {
        return clientTicks;
    }

    static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        clientTicks++;
        if (mc.world == null || mc.player == null) {
            reset();
            return;
        }
        if (mc.world != lastWorld) {
            reset();
            lastWorld = mc.world;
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
        EntityLivingBase target = TargetTracker.visible() ? TargetTracker.target() : null;

        BAR_ENTITIES.clear();
        nextHealth.clear();
        for (Entity entity : mc.world.loadedEntityList) {
            if (!(entity instanceof EntityLivingBase living) || entity instanceof EntityArmorStand) continue;
            double distanceSq = entity.getDistanceSq(mc.player);
            if (distanceSq > trackRangeSq) continue;

            float health = living.getHealth();
            nextHealth.put(entity.getEntityId(), health);
            if (lastHealth.containsKey(entity.getEntityId())) {
                float delta = lastHealth.get(entity.getEntityId()) - health;
                if (Math.abs(delta) >= 0.05f) {
                    LAST_CHANGE.put(entity.getEntityId(), clientTicks);
                    if (entity != mc.player && distanceSq <= numberRangeSq) spawn(living, delta);
                }
            }

            if (entity == mc.player || !StellarConfig.worldBars.enabled || distanceSq > barRangeSq) continue;
            if (entity.isInvisibleToPlayer(mc.player) || entity.isBeingRidden() && entity.getPassengers().contains(mc.player)) continue;
            boolean recentlyChanged = clientTicks - LAST_CHANGE.get(entity.getEntityId())
                    <= StellarConfig.worldBars.showTicks;
            if ((recentlyChanged || living == target) && mc.player.canEntityBeSeen(entity)) BAR_ENTITIES.add(living);
        }
        Int2FloatOpenHashMap swap = lastHealth;
        lastHealth = nextHealth;
        nextHealth = swap;
        if (LAST_CHANGE.size() > 512) LAST_CHANGE.clear();
    }

    private static void spawn(EntityLivingBase entity, float damage) {
        if (!StellarConfig.damageNumbers.enabled) return;
        if (damage < 0 && !StellarConfig.damageNumbers.showHealing) return;
        double x = entity.posX + (RANDOM.nextDouble() - 0.5) * entity.width * 0.6;
        double y = entity.posY + entity.height + 0.15 + RANDOM.nextDouble() * 0.2;
        double z = entity.posZ + (RANDOM.nextDouble() - 0.5) * entity.width * 0.6;
        float maxHealth = Math.max(1.0f, entity.getMaxHealth());
        NUMBERS.add(new DamageNumber(x, y, z, damage, Math.abs(damage) / maxHealth >= 0.3f));
        if (NUMBERS.size() > 96) NUMBERS.remove(0);
    }

    private static void reset() {
        NUMBERS.clear();
        BAR_ENTITIES.clear();
        lastHealth.clear();
        nextHealth.clear();
        LAST_CHANGE.clear();
        lastWorld = null;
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
            this.text = format(Math.abs(amount));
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

        private static String format(float value) {
            float rounded = Math.round(value * 10.0f) / 10.0f;
            if (Math.abs(rounded - Math.round(rounded)) < 0.05f) return Integer.toString(Math.round(rounded));
            return String.format(java.util.Locale.ROOT, "%.1f", rounded);
        }
    }
}
