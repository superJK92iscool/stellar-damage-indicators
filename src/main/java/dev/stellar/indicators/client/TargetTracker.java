package dev.stellar.indicators.client;

import dev.stellar.indicators.config.StellarConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.util.EntitySelectors;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Finds the living entity under the crosshair at a longer range than vanilla.
 *
 * <p>The ray test follows ToroHealth's 1.12.2 {@code ClientProxy#getMouseOver} (GPL-3.0), without changing
 * {@code Minecraft#pointedEntity}.</p>
 */
public final class TargetTracker {
    private static EntityLivingBase target;
    private static int ticksSinceSeen = Integer.MAX_VALUE / 2;

    private TargetTracker() {
    }

    public static EntityLivingBase target() {
        if (target == null) return null;
        if (target.world != Minecraft.getMinecraft().world || target.isDead && ticksSinceSeen > 20) {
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
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null) {
            target = null;
            return;
        }
        ticksSinceSeen++;
        EntityLivingBase hit = rayTrace(mc, StellarConfig.targetHud.range, 1.0f);
        if (hit != null) {
            target = hit;
            ticksSinceSeen = 0;
        }
    }

    private static EntityLivingBase rayTrace(Minecraft mc, double reach, float partialTicks) {
        Entity observer = mc.getRenderViewEntity();
        if (observer == null) return null;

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
}
