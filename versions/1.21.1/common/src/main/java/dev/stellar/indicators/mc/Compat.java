package dev.stellar.indicators.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.stellar.indicators.core.HudIcons;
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
}
