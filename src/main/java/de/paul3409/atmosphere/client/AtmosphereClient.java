package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.Atmosphere;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-only mod-bus registration. */
@Mod.EventBusSubscriber(modid = Atmosphere.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AtmosphereClient {
    private AtmosphereClient() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(AtmosphereKeyMappings.HUD);
        event.register(AtmosphereKeyMappings.RADAR);
        event.register(AtmosphereKeyMappings.SETTINGS);
    }

    @SubscribeEvent
    public static void registerHudLayer(AddGuiOverlayLayersEvent event) {
        event.getLayeredDraw().add(
                ResourceLocation.fromNamespaceAndPath(Atmosphere.MOD_ID, "weather_hud"),
                AtmosphereHud::render
        );
    }

    @SubscribeEvent
    public static void registerOverworldEffects(RegisterDimensionSpecialEffectsEvent event) {
        // Replacing the Overworld effects lets Atmosphere render its own cloud
        // geometry and suppress the vanilla cloud and rain passes.
        event.register(Level.OVERWORLD.location(), new AtmosphereOverworldEffects());
    }
}
