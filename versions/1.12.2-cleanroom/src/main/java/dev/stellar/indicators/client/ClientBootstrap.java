package dev.stellar.indicators.client;

import dev.stellar.indicators.config.ForgeConfig;
import dev.stellar.indicators.core.StellarCore;
import dev.stellar.indicators.core.WorldProjector;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.BufferUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import java.nio.FloatBuffer;

/** Client wiring for 1.12.2: events, key bindings, the /stellarhud command and the UniGUI HUD layer. */
public final class ClientBootstrap {
    private static final KeyBinding EDIT_HUD = new KeyBinding("key.stellarindicators.edit_hud",
            KeyConflictContext.IN_GAME, Keyboard.KEY_H, "key.categories.stellarindicators");
    private static final KeyBinding TOGGLE_HUD = new KeyBinding("key.stellarindicators.toggle",
            KeyConflictContext.IN_GAME, Keyboard.KEY_NONE, "key.categories.stellarindicators");

    private static final FloatBuffer MODELVIEW = BufferUtils.createFloatBuffer(16);
    private static final FloatBuffer PROJECTION = BufferUtils.createFloatBuffer(16);
    private static final float[] MV = new float[16];
    private static final float[] PR = new float[16];

    private ClientBootstrap() {
    }

    public static void preInit() {
        StellarCore.init(new CleanroomPlatform());
        ForgeConfig.pull();
        MinecraftForge.EVENT_BUS.register(new ClientBootstrap.Events());
        // Registered here rather than with @Mod.EventBusSubscriber: in the merged jar, modern Forge would find that
        // annotation too and try to load this 1.12.2 class.
        MinecraftForge.EVENT_BUS.register(ForgeConfig.class);
    }

    public static void init() {
        ClientRegistry.registerKeyBinding(EDIT_HUD);
        ClientRegistry.registerKeyBinding(TOGGLE_HUD);
        ClientCommandHandler.instance.registerCommand(new EditCommand());
    }

    public static void postInit() {
        // UniGUI installs its client backend in its own preInit, which runs before ours (required-after:unigui).
        StellarCore.registerHud();
    }

    public static final class Events {
        @SubscribeEvent
        public void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            StellarCore.clientTick();
            if (Minecraft.getMinecraft().player == null) return;
            while (EDIT_HUD.isPressed()) StellarCore.requestEditor();
            while (TOGGLE_HUD.isPressed()) StellarCore.toggleHud();
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onRenderWorldLast(RenderWorldLastEvent event) {
            Minecraft mc = Minecraft.getMinecraft();
            Entity view = mc.getRenderViewEntity();
            if (view == null || mc.world == null) return;
            float partial = event.getPartialTicks();
            MODELVIEW.clear();
            PROJECTION.clear();
            GL11.glGetFloatv(GL11.GL_MODELVIEW_MATRIX, MODELVIEW);
            GL11.glGetFloatv(GL11.GL_PROJECTION_MATRIX, PROJECTION);
            MODELVIEW.get(MV);
            PROJECTION.get(PR);
            double camX = view.lastTickPosX + (view.posX - view.lastTickPosX) * partial;
            double camY = view.lastTickPosY + (view.posY - view.lastTickPosY) * partial;
            double camZ = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * partial;
            WorldProjector.capture(MV, PR, camX, camY, camZ, partial);
        }
    }

    /** {@code /stellarhud} opens the HUD editor (client-side command). */
    private static final class EditCommand extends CommandBase {
        @Override
        public String getName() {
            return "stellarhud";
        }

        @Override
        public String getUsage(ICommandSender sender) {
            return "/stellarhud - move and resize the target HUD";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
            return true;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
            StellarCore.requestEditor();
        }
    }
}
