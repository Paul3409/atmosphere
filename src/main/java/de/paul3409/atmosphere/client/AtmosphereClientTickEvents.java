package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.Atmosphere;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Handles HUD toggle input on the client game event bus. */
@EventBusSubscriber(modid = Atmosphere.MOD_ID, value = Dist.CLIENT)
public final class AtmosphereClientTickEvents {
    private AtmosphereClientTickEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        while (AtmosphereKeyMappings.TOGGLE_HUD.consumeClick()) {
            AtmosphereHud.toggle();
        }
    }
}
