package de.paul3409.atmosphere.client;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.api.distmarker.Dist;
import org.lwjgl.glfw.GLFW;
@Mod.EventBusSubscriber(modid="atmosphere",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class AtmosphereKeyMappings {
 public static final KeyMapping HUD=new KeyMapping("key.atmosphere.hud",KeyConflictContext.IN_GAME,InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_H,"key.categories.misc");
 public static final KeyMapping RADAR=new KeyMapping("key.atmosphere.radar",KeyConflictContext.IN_GAME,InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_R,"key.categories.misc");
 public static final KeyMapping SETTINGS=new KeyMapping("key.atmosphere.settings",KeyConflictContext.IN_GAME,InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_M,"key.categories.misc");
 private AtmosphereKeyMappings(){}
 @SubscribeEvent public static void register(RegisterKeyMappingsEvent e){e.register(HUD);e.register(RADAR);e.register(SETTINGS);}
}
