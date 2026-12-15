package dev.stellar.indicators.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Takes the camera matrices captured during world rendering and projects world points to screen fractions,
 * so the in-world bars and damage numbers can be drawn by the UniGUI HUD layer later in the frame.
 */
public final class WorldProjector {
    private static final float[] MV = new float[16];
    private static final float[] PR = new float[16];
    private static final double[] POS = new double[3];

    private static final List<Projected<Object>> BARS = new ArrayList<>();
    private static final List<Projected<DamageTracker.DamageNumber>> NUMBERS = new ArrayList<>();
    private static float partialTicks;

    private WorldProjector() {
    }

    public static List<Projected<Object>> bars() {
        return BARS;
    }

    public static List<Projected<DamageTracker.DamageNumber>> numbers() {
        return NUMBERS;
    }

    public static float partialTicks() {
        return partialTicks;
    }

    /**
     * Called once per frame after the world is drawn.
     *
     * @param modelView  column-major camera rotation (world points are given relative to the camera)
     * @param projection column-major projection matrix
     */
    public static void capture(float[] modelView, float[] projection, double camX, double camY, double camZ,
                               float partial) {
        partialTicks = partial;
        BARS.clear();
        NUMBERS.clear();
        Platform p = Platform.get();
        if (p.level() == null) return;
        System.arraycopy(modelView, 0, MV, 0, 16);
        System.arraycopy(projection, 0, PR, 0, 16);

        for (Object entity : DamageTracker.barEntities()) {
            if (p.isGone(entity)) continue;
            p.position(entity, partial, POS);
            Projected<Object> projected = project(entity, POS[0] - camX,
                    POS[1] + p.height(entity) + 0.35 - camY, POS[2] - camZ);
            if (projected != null) BARS.add(projected);
        }
        // Far bars first so near ones draw on top.
        BARS.sort((a, b) -> Float.compare(b.depth, a.depth));

        for (DamageTracker.DamageNumber number : DamageTracker.numbers()) {
            double x = number.prevX + (number.x - number.prevX) * partial;
            double y = number.prevY + (number.y - number.prevY) * partial;
            double z = number.prevZ + (number.z - number.prevZ) * partial;
            Projected<DamageTracker.DamageNumber> projected = project(number, x - camX, y - camY, z - camZ);
            if (projected != null) NUMBERS.add(projected);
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
