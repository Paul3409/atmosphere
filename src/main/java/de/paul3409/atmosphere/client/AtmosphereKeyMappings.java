package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.Atmosphere;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

/** Rebindable client controls for Atmosphere. */
@EventBusSubscriber(modid = Atmosphere.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class AtmosphereKeyMappings {
    public static final KeyMapping TOGGLE_HUD = new KeyMapping(
            "key.atmosphere.toggle_hud",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            "key.categories.atmosphere"
    );

    private AtmosphereKeyMappings() {
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_HUD);
    }

    @EventBusSubscriber(modid = Atmosphere.MOD_ID, value = Dist.CLIENT)
    public static final class GameplayEvents {
        private GameplayEvents() {
        }

        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            while (TOGGLE_HUD.consumeClick()) {
                AtmosphereHud.toggle();
            }
        }
    }
}
