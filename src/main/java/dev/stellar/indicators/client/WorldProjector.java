package dev.stellar.indicators.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * Captures the camera matrices during world rendering and projects world points to screen fractions,
 * so the in-world bars and damage numbers can be drawn by the UniGUI HUD layer later in the frame.
 */
public final class WorldProjector {
    private static final FloatBuffer MODELVIEW = BufferUtils.createFloatBuffer(16);
    private static final FloatBuffer PROJECTION = BufferUtils.createFloatBuffer(16);
    private static final float[] MV = new float[16];
    private static final float[] PR = new float[16];

    private static final List<Projected<EntityLivingBase>> BARS = new ArrayList<>();
    private static final List<Projected<DamageTracker.DamageNumber>> NUMBERS = new ArrayList<>();
    private static float partialTicks;

    private WorldProjector() {
    }

    public static List<Projected<EntityLivingBase>> bars() {
        return BARS;
    }

    public static List<Projected<DamageTracker.DamageNumber>> numbers() {
        return NUMBERS;
    }

    public static float partialTicks() {
        return partialTicks;
    }

    /** Called from RenderWorldLastEvent, while the camera transform is still loaded. */
    static void capture(float partial) {
        partialTicks = partial;
        BARS.clear();
        NUMBERS.clear();
        Minecraft mc = Minecraft.getMinecraft();
        Entity view = mc.getRenderViewEntity();
        if (view == null || mc.world == null) return;

        MODELVIEW.clear();
        PROJECTION.clear();
        GL11.glGetFloatv(GL11.GL_MODELVIEW_MATRIX, MODELVIEW);
        GL11.glGetFloatv(GL11.GL_PROJECTION_MATRIX, PROJECTION);
        MODELVIEW.get(MV);
        PROJECTION.get(PR);

        double camX = view.lastTickPosX + (view.posX - view.lastTickPosX) * partial;
        double camY = view.lastTickPosY + (view.posY - view.lastTickPosY) * partial;
        double camZ = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * partial;

        for (EntityLivingBase entity : DamageTracker.barEntities()) {
            if (entity.isDead) continue;
            double x = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partial;
            double y = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partial + entity.height + 0.35;
            double z = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partial;
            Projected<EntityLivingBase> p = project(entity, x - camX, y - camY, z - camZ);
            if (p != null) BARS.add(p);
        }
        // Far bars first so near ones draw on top.
        BARS.sort((a, b) -> Float.compare(b.depth, a.depth));

        for (DamageTracker.DamageNumber number : DamageTracker.numbers()) {
            double x = number.prevX + (number.x - number.prevX) * partial;
            double y = number.prevY + (number.y - number.prevY) * partial;
            double z = number.prevZ + (number.z - number.prevZ) * partial;
            Projected<DamageTracker.DamageNumber> p = project(number, x - camX, y - camY, z - camZ);
            if (p != null) NUMBERS.add(p);
        }
        NUMBERS.sort((a, b) -> Float.compare(b.depth, a.depth));
    }

    private static <T> Projected<T> project(T value, double rx, double ry, double rz) {
        float x = (float) rx, y = (float) ry, z = (float) rz;
        // Column-major OpenGL matrices: eye = MV * p, clip = PR * eye.
        float ex = MV[0] * x + MV[4] * y + MV[8] * z + MV[12];
        float ey = MV[1] * x + MV[5] * y + MV[9] * z + MV[13];
        float ez = MV[2] * x + MV[6] * y + MV[10] * z + MV[14];
        float ew = MV[3] * x + MV[7] * y + MV[11] * z + MV[15];
        float cx = PR[0] * ex + PR[4] * ey + PR[8] * ez + PR[12] * ew;
        float cy = PR[1] * ex + PR[5] * ey + PR[9] * ez + PR[13] * ew;
        float cw = PR[3] * ex + PR[7] * ey + PR[11] * ez + PR[15] * ew;
        if (cw <= 0.05f) return null;
        float ndcX = cx / cw;
        float ndcY = cy / cw;
        if (ndcX < -1.3f || ndcX > 1.3f || ndcY < -1.3f || ndcY > 1.3f) return null;
        // Screen height covered by one world unit at this depth, as a fraction of the screen height.
        float blockFraction = PR[5] * 0.5f / cw;
        return new Projected<>(value, ndcX * 0.5f + 0.5f, 0.5f - ndcY * 0.5f, blockFraction, cw);
    }

    /**
     * @param fx            0..1 from the left of the screen
     * @param fy            0..1 from the top of the screen
     * @param blockFraction fraction of the screen height one block covers at this distance
     * @param depth         distance along the view direction
     */
    public record Projected<T>(T value, float fx, float fy, float blockFraction, float depth) {
    }
}
