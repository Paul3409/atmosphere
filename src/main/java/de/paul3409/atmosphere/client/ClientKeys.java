package de.paul3409.atmosphere.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.api.distmarker.Dist;
import org.lwjgl.glfw.GLFW;

/** Client-only M/H/R key bindings and screen dispatch. */
@EventBusSubscriber(modid = "atmosphere", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientKeys {
    private static KeyMapping settings;
    private static KeyMapping info;
    private static KeyMapping radar;

    private ClientKeys() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        settings = new KeyMapping("key.atmosphere.settings", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, "key.categories.atmosphere");
        info = new KeyMapping("key.atmosphere.info", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.atmosphere");
        radar = new KeyMapping("key.atmosphere.radar", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.atmosphere");
        event.register(settings);
        event.register(info);
        event.register(radar);
        NeoForge.EVENT_BUS.register(ClientKeys.class);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (settings != null && settings.consumeClick()) WeatherScreens.openSettings();
        if (info != null && info.consumeClick()) WeatherScreens.openInfo();
        if (radar != null && radar.consumeClick()) WeatherScreens.openRadar();
    }
}
