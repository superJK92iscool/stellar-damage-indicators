package dev.stellar.indicators.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.stellar.indicators.core.HudIcons;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.sixik.unigui.backend.minecraft_impl.MinecraftGuiRenderBackend;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL11;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The calls that differ between Minecraft versions: Minecraft 1.21.1. */
public final class Compat {
    /** Since 1.20.2 each HUD icon is its own sprite file. */
    public static final HudIcons ICONS = HudIcons.sprites();

    private static final TagKey<EntityType<?>> C_BOSSES =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("c", "bosses"));
    private static final TagKey<EntityType<?>> FORGE_BOSSES =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("forge", "bosses"));

    private Compat() {
    }

    public static Level level(LivingEntity entity) {
        return entity.level();
    }

    public static float armorToughness(LivingEntity entity) {
        AttributeInstance attribute = entity.getAttribute(Attributes.ARMOR_TOUGHNESS);
        return attribute == null ? 0.0f : (float) attribute.getValue();
    }

    public static boolean isBoss(LivingEntity entity) {
        EntityType<?> type = entity.getType();
        return entity instanceof EnderDragon || entity instanceof WitherBoss || type.is(C_BOSSES) || type.is(FORGE_BOSSES);
    }

    public static Vec3 cameraPosition(Camera camera) {
        return camera.getPosition();
    }

    public static float partialTick(Minecraft mc) {
        return mc.getTimer().getGameTimeDeltaPartialTick(true);
    }

    public static KeyMapping keyMapping(String name, int glfwKey) {
        return new KeyMapping(name, InputConstants.Type.KEYSYM, glfwKey, "key.categories.stellarindicators");
    }

    public static boolean screenOpen(Minecraft mc) {
        return mc.screen != null;
    }

    public static boolean hideGui(Minecraft mc) {
        return mc.options.hideGui;
    }

    /** Nothing to do: the loaders' world-render events feed {@link ModernClient#afterWorld}. */
    public static void beforeHudFrame(Minecraft mc) {
    }

    /**
     * Draws a living entity (the real one, not a copy) like an inventory preview into the square at (x, y),
     * turned toward (x + lookX, y + lookY). Same approach as UniGUI's own entity preview.
     */
    public static void drawLivingEntity(MinecraftGuiRenderBackend backend, LivingEntity entity, float x, float y,
                                        float size, float lookX, float lookY) {
        GuiGraphics graphics = backend.graphics();
        if (graphics == null || size <= 0.0f) return;
        int centerX = Math.round(x + size * 0.5f);
        int bottomY = Math.round(y + size * 0.92f);
        int scale = Math.max(1, Math.round(size * 0.72f / Math.max(1.0f, Math.max(entity.getBbHeight(), entity.getBbWidth() * 0.8f))));
        float angleX = (float) Math.atan((lookX - size * 0.5f) / 40.0f);
        float angleY = (float) Math.atan((lookY - size * 0.5f) / 40.0f);
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf cameraRotation = new Quaternionf().rotateX(angleY * 20.0f * ((float) Math.PI / 180.0f));
        rotation.mul(cameraRotation);

        float bodyYaw = entity.yBodyRot;
        float yaw = entity.getYRot();
        float pitch = entity.getXRot();
        float previousHeadYaw = entity.yHeadRotO;
        float headYaw = entity.yHeadRot;
        entity.yBodyRot = 180.0f + angleX * 20.0f;
        entity.setYRot(180.0f + angleX * 40.0f);
        entity.setXRot(-angleY * 20.0f);
        entity.yHeadRot = entity.getYRot();
        entity.yHeadRotO = entity.getYRot();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        try {
            InventoryScreen.renderEntityInInventory(graphics, centerX, bottomY, scale,
                    new org.joml.Vector3f(0.0f, 0.0f, 0.0f), rotation, cameraRotation, entity);
            graphics.flush();
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        } finally {
            entity.yBodyRot = bodyYaw;
            entity.setYRot(yaw);
            entity.setXRot(pitch);
            entity.yHeadRotO = previousHeadYaw;
            entity.yHeadRot = headYaw;
        }
    }
}
