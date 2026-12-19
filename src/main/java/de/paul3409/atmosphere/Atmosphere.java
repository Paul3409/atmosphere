package de.paul3409.atmosphere;

import de.paul3409.atmosphere.client.AtmosphereClient;
import de.paul3409.atmosphere.weather.WeatherManager;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Atmosphere.MOD_ID)
public final class Atmosphere {
    public static final String MOD_ID = "atmosphere";
    public Atmosphere(FMLJavaModLoadingContext context) {
        MinecraftForge.EVENT_BUS.register(this);
        DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> AtmosphereClient::register);
    }
    @SubscribeEvent public void onServerStarting(ServerStartingEvent event) {
        WeatherManager.initialize(event.getServer());
    }
}
