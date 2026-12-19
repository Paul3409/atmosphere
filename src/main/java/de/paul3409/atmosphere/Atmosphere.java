package de.paul3409.atmosphere;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Main entry point; weather simulation runs on the logical server. */
@Mod(Atmosphere.MOD_ID)
public final class Atmosphere {
    public static final String MOD_ID = "atmosphere";
    public static final Logger LOGGER = LogUtils.getLogger();
    private WeatherEngine weatherEngine;

    public Atmosphere() {
        NeoForge.EVENT_BUS.register(this);
        LOGGER.info("Atmosphere weather system initialized.");
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 200 != 0) return;
        var overworld = event.getServer().overworld();
        if (weatherEngine == null) {
            weatherEngine = new WeatherEngine(overworld.getSeed());
            LOGGER.info("Atmosphere simulation started for the current world.");
        }
        WeatherState state = weatherEngine.update(overworld.getDayTime());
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
