package de.paul3409.atmosphere;

import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Main entry point; the authoritative single-player simulation runs on the server. */
@Mod(Atmosphere.MOD_ID)
public final class Atmosphere {
    public static final String MOD_ID = "atmosphere";
    public static final Logger LOGGER = LogUtils.getLogger();

    private WeatherEngine weatherEngine;
    private WeatherWorldData worldData;
    private long activeWorldSeed = Long.MIN_VALUE;

    public Atmosphere() {
        NeoForge.EVENT_BUS.register(this);
        LOGGER.info("Atmosphere weather system initialized.");
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 200 != 0) return;
        ServerLevel overworld = event.getServer().overworld();
        long seed = overworld.getSeed();

        if (weatherEngine == null || activeWorldSeed != seed) {
            worldData = WeatherWorldData.get(overworld);
            weatherEngine = new WeatherEngine(seed, worldData.state(), worldData.updateCount());
            activeWorldSeed = seed;
            LOGGER.info("Atmosphere simulation loaded for world; persisted updates={}", worldData.updateCount());
        }

        WeatherState state = weatherEngine.update(overworld.getDayTime());
        worldData.setState(state, weatherEngine.updateCount());
        if (weatherEngine.shouldLogStatus()) {
            LOGGER.info("Atmosphere: pressure={} hPa, cloudiness={}%, humidity={}%, wind={} km/h, precipitation={}",
                Math.round(state.pressureHpa()),
                Math.round(state.cloudiness() * 100.0),
                Math.round(state.relativeHumidity() * 100.0),
                Math.round(state.windSpeedKmh()),
                state.precipitation());
        }
    }
}
