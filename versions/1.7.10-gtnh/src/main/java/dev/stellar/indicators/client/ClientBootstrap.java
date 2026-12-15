package dev.stellar.indicators.client;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import dev.stellar.indicators.core.StellarCore;
import dev.stellar.indicators.core.WorldProjector;
import dev.stellar.indicators.core.config.ConfigFile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.BufferUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import java.nio.FloatBuffer;
import java.nio.file.Path;

/** Client wiring for 1.7.10: events, key bindings, the /stellarhud command and the UniGUI HUD layer. */
public final class ClientBootstrap {
    private static final KeyBinding EDIT_HUD = new KeyBinding("key.stellarindicators.edit_hud",
            Keyboard.KEY_H, "key.categories.stellarindicators");
    private static final KeyBinding TOGGLE_HUD = new KeyBinding("key.stellarindicators.toggle",
            Keyboard.KEY_NONE, "key.categories.stellarindicators");

    private static final FloatBuffer MODELVIEW = BufferUtils.createFloatBuffer(16);
    private static final FloatBuffer PROJECTION = BufferUtils.createFloatBuffer(16);
    private static final float[] MV = new float[16];
    private static final float[] PR = new float[16];

    private ClientBootstrap() {
    }

    public static void preInit(Path configDir) {
        ConfigFile config = new ConfigFile(configDir.resolve(StellarCore.MOD_ID + ".cfg"));
        StellarCore.init(new GtnhPlatform(config));
        config.load();
        Events events = new Events();
        // 1.7.10 posts tick events on FML's own bus and render events on Forge's.
        FMLCommonHandler.instance().bus().register(events);
        MinecraftForge.EVENT_BUS.register(events);
    }

    public static void init() {
        ClientRegistry.registerKeyBinding(EDIT_HUD);
        ClientRegistry.registerKeyBinding(TOGGLE_HUD);
        ClientCommandHandler.instance.registerCommand(new EditCommand());
    }

    public static void postInit() {
        // UniGUI installs its client backend before this (required-after:unigui).
        StellarCore.registerHud();
    }

    public static final class Events {
        @SubscribeEvent
        public void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            StellarCore.clientTick();
            if (Minecraft.getMinecraft().thePlayer == null) return;
            while (EDIT_HUD.isPressed()) StellarCore.requestEditor();
            while (TOGGLE_HUD.isPressed()) StellarCore.toggleHud();
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onRenderWorldLast(RenderWorldLastEvent event) {
            Minecraft mc = Minecraft.getMinecraft();
            Entity view = mc.renderViewEntity;
            if (view == null || mc.theWorld == null) return;
            float partial = event.partialTicks;
            MODELVIEW.clear();
            PROJECTION.clear();
            GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MODELVIEW);
            GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, PROJECTION);
            MODELVIEW.get(MV);
            PROJECTION.get(PR);
            // The same origin RenderManager.renderPos* uses; on 1.7.10 the player's posY is already at eye level.
            double camX = view.lastTickPosX + (view.posX - view.lastTickPosX) * partial;
            double camY = view.lastTickPosY + (view.posY - view.lastTickPosY) * partial;
            double camZ = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * partial;
            WorldProjector.capture(MV, PR, camX, camY, camZ, partial);
        }
    }

    /** {@code /stellarhud} opens the HUD editor (client-side command). */
    private static final class EditCommand extends CommandBase {
        @Override
        public String getCommandName() {
            return "stellarhud";
        }

        @Override
        public String getCommandUsage(ICommandSender sender) {
            return "/stellarhud - move and resize the target HUD";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public boolean canCommandSenderUseCommand(ICommandSender sender) {
            return true;
        }

        @Override
        public void processCommand(ICommandSender sender, String[] args) {
            StellarCore.requestEditor();
        }
    }
}
