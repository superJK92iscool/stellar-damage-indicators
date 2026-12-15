package dev.stellar.indicators.client;

import dev.sixik.unigui.api.render.RenderContext;
import dev.sixik.unigui.cleanroom.backend.CleanroomGuiRenderBackend;
import dev.stellar.indicators.config.ForgeConfig;
import dev.stellar.indicators.core.HudIcons;
import dev.stellar.indicators.core.MobKind;
import dev.stellar.indicators.core.Platform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EntitySelectors;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.function.Consumer;

/** Minecraft 1.12.2 (Cleanroom) side of the shared code. */
final class CleanroomPlatform implements Platform {
    private static final HudIcons ICONS = HudIcons.legacySheet();

    private static Minecraft mc() {
        return Minecraft.getMinecraft();
    }

    private static EntityLivingBase living(Object entity) {
        return (EntityLivingBase) entity;
    }

    @Override
    public Object level() {
        return mc().world;
    }

    @Override
    public Object player() {
        return mc().player;
    }

    @Override
    public boolean paused() {
        return mc().isGamePaused();
    }

    @Override
    public boolean hideGui() {
        return mc().gameSettings.hideGUI;
    }

    @Override
    public boolean screenOpen() {
        return mc().currentScreen != null;
    }

    @Override
    public void forEachLiving(Consumer<Object> sink) {
        if (mc().world == null) return;
        for (Entity entity : mc().world.loadedEntityList) {
            if (entity instanceof EntityLivingBase && !(entity instanceof EntityArmorStand)) sink.accept(entity);
        }
    }

    /**
     * Follows ToroHealth's 1.12.2 {@code ClientProxy#getMouseOver} (GPL-3.0), without changing
     * {@code Minecraft#pointedEntity}.
     */
    @Override
    public Object pickTarget(double reach) {
        Minecraft mc = mc();
        Entity observer = mc.getRenderViewEntity();
        if (observer == null || mc.world == null) return null;
        float partialTicks = 1.0f;

        Vec3d eyes = observer.getPositionEyes(partialTicks);
        Vec3d look = observer.getLook(partialTicks);
        Vec3d end = eyes.add(look.x * reach, look.y * reach, look.z * reach);

        double distance = reach;
        RayTraceResult blockHit = mc.world.rayTraceBlocks(eyes, end, false, true, true);
        if (blockHit != null && blockHit.hitVec != null) distance = blockHit.hitVec.distanceTo(eyes);

        List<Entity> candidates = mc.world.getEntitiesInAABBexcluding(observer,
                observer.getEntityBoundingBox()
                        .expand(look.x * reach, look.y * reach, look.z * reach)
                        .grow(1.0D, 1.0D, 1.0D),
                EntitySelectors.NOT_SPECTATING);

        EntityLivingBase best = null;
        double bestDistance = distance;
        for (Entity entity : candidates) {
            if (!(entity instanceof EntityLivingBase living) || entity instanceof EntityArmorStand) continue;
            if (entity.isInvisibleToPlayer(mc.player)) continue;
            AxisAlignedBB box = entity.getEntityBoundingBox().grow(entity.getCollisionBorderSize());
            RayTraceResult intercept = box.calculateIntercept(eyes, end);
            if (box.contains(eyes)) {
                if (bestDistance >= 0.0D) {
                    best = living;
                    bestDistance = 0.0D;
                }
            } else if (intercept != null) {
                double d = eyes.distanceTo(intercept.hitVec);
                if (d < bestDistance || bestDistance == 0.0D) {
                    if (entity.getLowestRidingEntity() == observer.getLowestRidingEntity() && !observer.canRiderInteract()) {
                        if (bestDistance == 0.0D) best = living;
                    } else {
                        best = living;
                        bestDistance = d;
                    }
                }
            }
        }
        return best;
    }

    @Override
    public boolean isGone(Object entity) {
        return living(entity).isDead;
    }

    @Override
    public Object levelOf(Object entity) {
        return living(entity).world;
    }

    @Override
    public int id(Object entity) {
        return living(entity).getEntityId();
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
        return living(entity).getTotalArmorValue();
    }

    @Override
    public float armorToughness(Object entity) {
        IAttributeInstance attribute = living(entity).getEntityAttribute(SharedMonsterAttributes.ARMOR_TOUGHNESS);
        return attribute == null ? 0.0f : (float) attribute.getAttributeValue();
    }

    @Override
    public String displayName(Object entity) {
        return living(entity).getDisplayName().getUnformattedText();
    }

    @Override
    public MobKind kind(Object entity) {
        EntityLivingBase living = living(entity);
        if (!living.isNonBoss()) return MobKind.BOSS;
        if (living instanceof EntityPlayer) return MobKind.PLAYER;
        if (living instanceof IMob) return MobKind.HOSTILE;
        if (living instanceof EntityTameable tame && tame.isTamed()) return MobKind.NEUTRAL;
        return MobKind.PASSIVE;
    }

    @Override
    public double distanceSq(Object a, Object b) {
        return ((Entity) a).getDistanceSq((Entity) b);
    }

    @Override
    public boolean hiddenFrom(Object entity, Object player) {
        Entity e = (Entity) entity;
        EntityPlayer p = (EntityPlayer) player;
        return e.isInvisibleToPlayer(p) || e.isBeingRidden() && e.getPassengers().contains(p);
    }

    @Override
    public boolean canSee(Object player, Object entity) {
        return ((EntityLivingBase) player).canEntityBeSeen((Entity) entity);
    }

    @Override
    public void position(Object entity, float partial, double[] out) {
        Entity e = (Entity) entity;
        out[0] = e.lastTickPosX + (e.posX - e.lastTickPosX) * partial;
        out[1] = e.lastTickPosY + (e.posY - e.lastTickPosY) * partial;
        out[2] = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial;
    }

    @Override
    public float width(Object entity) {
        return ((Entity) entity).width;
    }

    @Override
    public float height(Object entity) {
        return ((Entity) entity).height;
    }

    @Override
    public String translate(String key, Object... args) {
        return I18n.format(key, args);
    }

    @Override
    public void saveConfig() {
        ForgeConfig.push();
    }

    @Override
    public HudIcons icons() {
        return ICONS;
    }

    @Override
    public void drawPortrait(RenderContext ctx, Object entity, float x, float y, float size, float lookX, float lookY) {
        ctx.custom(backend -> {
            if (backend instanceof CleanroomGuiRenderBackend minecraft) {
                minecraft.renderEntityPreview(living(entity), x, y, size, lookX, lookY, 1.0f);
            }
        });
    }
}
