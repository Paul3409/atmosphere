package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.Atmosphere;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Handles HUD input and keeps vanilla cloud rendering disabled. */
@EventBusSubscriber(modid = Atmosphere.MOD_ID, value = Dist.CLIENT)
public final class AtmosphereClientTickEvents {
    private AtmosphereClientTickEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        while (AtmosphereKeyMappings.TOGGLE_HUD.consumeClick()) {
            AtmosphereHud.toggle();
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.cloudStatus().get() != CloudStatus.OFF) {
            minecraft.options.cloudStatus().set(CloudStatus.OFF);
        }
    }
}
