package dev.stellar.indicators.client;

import dev.sixik.unigui.api.render.RenderContext;
import dev.sixik.unigui.gtnh.backend.GtnhGuiRenderBackend;
import dev.stellar.indicators.core.HudIcons;
import dev.stellar.indicators.core.MobKind;
import dev.stellar.indicators.core.Platform;
import dev.stellar.indicators.core.config.ConfigFile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import java.util.List;
import java.util.function.Consumer;

/** Minecraft 1.7.10 (GTNH) side of the shared code. */
final class GtnhPlatform implements Platform {
    private static final HudIcons ICONS = HudIcons.legacySheet();

    private final ConfigFile config;

    GtnhPlatform(ConfigFile config) {
        this.config = config;
    }

    private static Minecraft mc() {
        return Minecraft.getMinecraft();
    }

    private static EntityLivingBase living(Object entity) {
        return (EntityLivingBase) entity;
    }

    @Override
    public Object level() {
        return mc().theWorld;
    }

    @Override
    public Object player() {
        return mc().thePlayer;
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
        if (mc().theWorld == null) return;
        for (Object entity : mc().theWorld.loadedEntityList) {
            if (entity instanceof EntityLivingBase) sink.accept(entity);
        }
    }

    /**
     * Follows ToroHealth's {@code ClientProxy#getMouseOver} (GPL-3.0), without changing
     * {@code Minecraft#pointedEntity}.
     */
    @Override
    public Object pickTarget(double reach) {
        Minecraft mc = mc();
        EntityLivingBase observer = mc.renderViewEntity;
        if (observer == null || mc.theWorld == null) return null;
        float partialTicks = 1.0f;

        Vec3 eyes = observer.getPosition(partialTicks);
        Vec3 look = observer.getLook(partialTicks);
        Vec3 end = eyes.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);

        double distance = reach;
        // The 1.7.10 ray trace moves its start vector along the ray, so it gets its own copy.
        MovingObjectPosition blockHit = mc.theWorld.func_147447_a(
                Vec3.createVectorHelper(eyes.xCoord, eyes.yCoord, eyes.zCoord), end, false, true, true);
        if (blockHit != null && blockHit.hitVec != null) distance = blockHit.hitVec.distanceTo(eyes);

        List<?> candidates = mc.theWorld.getEntitiesWithinAABBExcludingEntity(observer,
                observer.boundingBox
                        .addCoord(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach)
                        .expand(1.0D, 1.0D, 1.0D));

        EntityLivingBase best = null;
        double bestDistance = distance;
        for (Object candidate : candidates) {
            if (!(candidate instanceof EntityLivingBase living)) continue;
            if (living.isInvisibleToPlayer(mc.thePlayer)) continue;
            float border = living.getCollisionBorderSize();
            AxisAlignedBB box = living.boundingBox.expand(border, border, border);
            MovingObjectPosition intercept = box.calculateIntercept(eyes, end);
            if (box.isVecInside(eyes)) {
                if (bestDistance >= 0.0D) {
                    best = living;
                    bestDistance = 0.0D;
                }
            } else if (intercept != null) {
                double d = eyes.distanceTo(intercept.hitVec);
                if (d < bestDistance || bestDistance == 0.0D) {
                    if (living == observer.ridingEntity && !observer.canRiderInteract()) {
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
        return living(entity).worldObj;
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

    /** Armor toughness was added in Minecraft 1.9. */
    @Override
    public float armorToughness(Object entity) {
        return 0.0f;
    }

    @Override
    public String displayName(Object entity) {
        // func_145748_c_ is getDisplayName: the name tag, the team-formatted player name or the mob's name.
        return living(entity).func_145748_c_().getUnformattedText();
    }

    @Override
    public MobKind kind(Object entity) {
        EntityLivingBase living = living(entity);
        if (living instanceof IBossDisplayData) return MobKind.BOSS;
        if (living instanceof EntityPlayer) return MobKind.PLAYER;
        if (living instanceof IMob) return MobKind.HOSTILE;
        if (living instanceof EntityTameable tame && tame.isTamed()) return MobKind.NEUTRAL;
        return MobKind.PASSIVE;
    }

    @Override
    public double distanceSq(Object a, Object b) {
        return ((Entity) a).getDistanceSqToEntity((Entity) b);
    }

    @Override
    public boolean hiddenFrom(Object entity, Object player) {
        Entity e = (Entity) entity;
        return e.isInvisibleToPlayer((EntityPlayer) player) || e.riddenByEntity == player;
    }

    @Override
    public boolean canSee(Object player, Object entity) {
        return ((EntityLivingBase) player).canEntityBeSeen((Entity) entity);
    }

    @Override
    public void position(Object entity, float partial, double[] out) {
        Entity e = (Entity) entity;
        out[0] = e.lastTickPosX + (e.posX - e.lastTickPosX) * partial;
        // yOffset is non-zero only for the local player, whose posY is at eye level on 1.7.10. Report the feet.
        out[1] = e.lastTickPosY + (e.posY - e.lastTickPosY) * partial - e.yOffset;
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
        config.save();
    }

    @Override
    public HudIcons icons() {
        return ICONS;
    }

    @Override
    public void drawPortrait(RenderContext ctx, Object entity, float x, float y, float size, float lookX, float lookY) {
        ctx.custom(backend -> {
            if (backend instanceof GtnhGuiRenderBackend minecraft) {
                minecraft.renderEntityPreview(living(entity), x, y, size, lookX, lookY, 1.0f);
            }
        });
    }
}
