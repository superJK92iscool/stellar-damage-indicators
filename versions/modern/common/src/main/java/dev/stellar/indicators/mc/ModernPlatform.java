package dev.stellar.indicators.mc;

import dev.sixik.unigui.api.render.RenderContext;
import dev.sixik.unigui.backend.minecraft_impl.MinecraftGuiRenderBackend;
import dev.stellar.indicators.core.HudIcons;
import dev.stellar.indicators.core.MobKind;
import dev.stellar.indicators.core.Platform;
import dev.stellar.indicators.core.config.ConfigFile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/**
 * Minecraft 1.20.1+ side of the shared code, the same for every loader. The few calls that differ between
 * Minecraft versions go through {@link Compat}, which each version folder provides.
 */
public final class ModernPlatform implements Platform {
    private final ConfigFile config;

    public ModernPlatform(ConfigFile config) {
        this.config = config;
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    private static LivingEntity living(Object entity) {
        return (LivingEntity) entity;
    }

    static boolean trackable(Entity entity) {
        return entity instanceof LivingEntity && !(entity instanceof ArmorStand);
    }

    @Override
    public Object level() {
        return mc().level;
    }

    @Override
    public Object player() {
        return mc().player;
    }

    @Override
    public boolean paused() {
        return mc().isPaused();
    }

    @Override
    public boolean hideGui() {
        return Compat.hideGui(mc());
    }

    @Override
    public boolean screenOpen() {
        return Compat.screenOpen(mc());
    }

    @Override
    public void forEachLiving(Consumer<Object> sink) {
        if (mc().level == null) return;
        for (Entity entity : mc().level.entitiesForRendering()) {
            if (trackable(entity)) sink.accept(entity);
        }
    }

    /**
     * Longer-range version of vanilla's crosshair pick, in the spirit of ToroHealth's {@code getMouseOver}
     * (GPL-3.0): blocks stop the ray, invisible mobs and armor stands are skipped.
     */
    @Override
    public Object pickTarget(double reach) {
        Minecraft mc = mc();
        Entity camera = mc.getCameraEntity();
        if (camera == null || mc.level == null || mc.player == null) return null;
        Vec3 eyes = camera.getEyePosition(1.0f);
        Vec3 look = camera.getViewVector(1.0f);
        Vec3 end = eyes.add(look.x * reach, look.y * reach, look.z * reach);

        double distance = reach;
        HitResult blockHit = mc.level.clip(new ClipContext(eyes, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE,
                camera));
        if (blockHit.getType() != HitResult.Type.MISS) {
            distance = blockHit.getLocation().distanceTo(eyes);
            end = eyes.add(look.x * distance, look.y * distance, look.z * distance);
        }
        AABB box = camera.getBoundingBox().expandTowards(look.x * reach, look.y * reach, look.z * reach)
                .inflate(1.0D, 1.0D, 1.0D);
        Entity player = mc.player;
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(camera, eyes, end, box,
                entity -> trackable(entity) && !entity.isSpectator() && !entity.isInvisibleTo((Player) player),
                distance * distance);
        return hit == null ? null : hit.getEntity();
    }

    @Override
    public boolean isGone(Object entity) {
        return living(entity).isRemoved();
    }

    @Override
    public Object levelOf(Object entity) {
        return Compat.level(living(entity));
    }

    @Override
    public int id(Object entity) {
        return living(entity).getId();
    }

    @Override
    public float health(Object entity) {
        return living(entity).getHealth();
    }

    @Override
    public float maxHealth(Object entity) {
        return living(entity).getMaxHealth();
    }

    @Override
    public int armor(Object entity) {
        return living(entity).getArmorValue();
    }

    @Override
    public float armorToughness(Object entity) {
        return Compat.armorToughness(living(entity));
    }

    @Override
    public String displayName(Object entity) {
        return living(entity).getDisplayName().getString();
    }

    @Override
    public MobKind kind(Object entity) {
        LivingEntity living = living(entity);
        if (Compat.isBoss(living)) return MobKind.BOSS;
        if (living instanceof Player) return MobKind.PLAYER;
        if (living instanceof Enemy) return MobKind.HOSTILE;
        if (living instanceof TamableAnimal tame && tame.isTame()) return MobKind.NEUTRAL;
        return MobKind.PASSIVE;
    }

    @Override
    public double distanceSq(Object a, Object b) {
        return ((Entity) a).distanceToSqr((Entity) b);
    }

    @Override
    public boolean hiddenFrom(Object entity, Object player) {
        Entity e = (Entity) entity;
        Player p = (Player) player;
        return e.isInvisibleTo(p) || e.hasPassenger(p);
    }

    @Override
    public boolean canSee(Object player, Object entity) {
        return ((LivingEntity) player).hasLineOfSight((Entity) entity);
    }

    @Override
    public void position(Object entity, float partial, double[] out) {
        Entity e = (Entity) entity;
        out[0] = Mth.lerp(partial, e.xo, e.getX());
        out[1] = Mth.lerp(partial, e.yo, e.getY());
        out[2] = Mth.lerp(partial, e.zo, e.getZ());
    }

    @Override
    public float width(Object entity) {
        return ((Entity) entity).getBbWidth();
    }

    @Override
    public float height(Object entity) {
        return ((Entity) entity).getBbHeight();
    }

    @Override
    public String translate(String key, Object... args) {
        return I18n.get(key, args);
    }

    @Override
    public void saveConfig() {
        config.save();
    }

    @Override
    public void beforeHudFrame() {
        Compat.beforeHudFrame(mc());
    }

    @Override
    public HudIcons icons() {
        return Compat.ICONS;
    }

    @Override
    public void drawPortrait(RenderContext ctx, Object entity, float x, float y, float size, float lookX, float lookY) {
        LivingEntity living = living(entity);
        // The real entity, like 1.12.2: UniGUI's own preview draws a fresh mob of the same type, which loses
        // armor, baby/variant looks and cannot be made for players at all.
        ctx.custom(backend -> {
            if (backend instanceof MinecraftGuiRenderBackend minecraft) {
                Compat.drawLivingEntity(minecraft, living, x, y, size, lookX, lookY);
            }
        });
    }
}
