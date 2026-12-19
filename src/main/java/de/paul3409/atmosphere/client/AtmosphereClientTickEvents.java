package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.Atmosphere;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Handles Atmosphere controls and disables the vanilla cloud renderer. */
@EventBusSubscriber(modid = Atmosphere.MOD_ID, value = Dist.CLIENT)
public final class AtmosphereClientTickEvents {
    private static boolean settingsLoaded;

    private AtmosphereClientTickEvents() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!settingsLoaded) {
            AtmosphereClientSettings.load();
            settingsLoaded = true;
        }

        while (AtmosphereKeyMappings.TOGGLE_HUD.consumeClick()) {
            AtmosphereHud.toggle();
        }

        Minecraft minecraft = Minecraft.getInstance();
        while (AtmosphereKeyMappings.OPEN_SETTINGS.consumeClick()) {
            if (minecraft.screen == null) {
                minecraft.setScreen(new AtmosphereSettingsScreen());
            }
        }

        if (minecraft.options.cloudStatus().get() != CloudStatus.OFF) {
            minecraft.options.cloudStatus().set(CloudStatus.OFF);
        }
    }
}
