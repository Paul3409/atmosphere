package de.paul3409.atmosphere;

import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Main entry point; the authoritative single-player simulation runs on the server. */
@Mod(Atmosphere.MOD_ID)
public final class Atmosphere {
    public static final String MOD_ID = "atmosphere";
    public static final Logger LOGGER = LogUtils.getLogger();
    private static Atmosphere instance;
    private WeatherEngine weatherEngine;
    private WeatherWorldData worldData;
    private long activeWorldSeed = Long.MIN_VALUE;

    public Atmosphere(net.neoforged.bus.api.IEventBus modEventBus) {
        instance = this;
        ParticleRegistry.PARTICLE_TYPES.register(modEventBus);
        WeatherNetwork.register(modEventBus);
        NeoForge.EVENT_BUS.register(this);
        LOGGER.info("Atmosphere weather system initialized.");
    }

    /** Applies a GUI-selected preset to the authoritative local-world simulation. */
    public static int controlMode() { return instance == null || instance.weatherEngine == null ? -1 : instance.weatherEngine.controlMode(); }

    public static void applyWeatherControl(net.minecraft.world.entity.player.Player player, int mode) {
        if (instance == null || !(player instanceof ServerPlayer serverPlayer)
                || serverPlayer.serverLevel() != serverPlayer.getServer().overworld()) return;
        if (instance.weatherEngine != null) instance.weatherEngine.setControlMode(mode);
        if (instance.worldData != null) instance.worldData.setControlMode(mode);
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        ServerLevel overworld = event.getServer().overworld();
        long seed = overworld.getSeed();
        if (weatherEngine == null || activeWorldSeed != seed) {
            worldData = WeatherWorldData.get(overworld);
            weatherEngine = new WeatherEngine(seed, worldData.state(), worldData.updateCount(),
                worldData.daysPerYear(), worldData.calendarDayOffset());
            weatherEngine.setControlMode(worldData.controlMode());
            activeWorldSeed = seed;
            LOGGER.info("Atmosphere simulation loaded for world; persisted updates={}", worldData.updateCount());
        }
        if (event.getServer().getTickCount() % 200 == 0) {
            WeatherState state = weatherEngine.update(overworld.getDayTime());
            worldData.setState(state, weatherEngine.updateCount());
            worldData.updateDailyExtremes(state);
            if (weatherEngine.shouldLogStatus()) {
                LOGGER.info("Atmosphere: pressure={} hPa ({}), front={}, airMass={}, clouds={}%, humidity={}%, temperature={} °C (feels like {} °C), wind={} km/h, gusts={} km/h ({}) from {}, precipitation={}",
                    Math.round(state.pressureHpa()), state.pressureSystem(), state.frontType(), state.airMass(),
                    Math.round(state.cloudiness() * 100.0), Math.round(state.relativeHumidity() * 100.0),
                    Math.round(state.temperatureCelsius()), Math.round(state.feelsLikeCelsius()),
                    Math.round(state.windSpeedKmh()), Math.round(state.windGustKmh()), state.gustCategory(),
                    state.windDirection(), state.precipitation());
            }
        }
        if (event.getServer().getTickCount() % 20 == 0 && worldData != null) {
            for (ServerPlayer player : overworld.players()) {
                WeatherNetwork.send(player, worldData.state(), worldData.dailyMinimum(), worldData.dailyMaximum(), worldData.updateCount());
            }
        }
        if (event.getServer().getTickCount() % 4 == 0 && worldData != null) {
            spawnWeatherParticles(overworld, worldData.state());
        }
    }

    private static void spawnWeatherParticles(ServerLevel level, WeatherState weather) {
        if (weather.precipitation() == WeatherState.Precipitation.NONE
            || weather.precipitationIntensity() <= 0.02) return;
        var particle = switch (weather.precipitation()) {
            case RAIN -> ParticleRegistry.RAIN.get();
            case SNOW -> ParticleRegistry.SNOW.get();
            case GRAUPEL -> ParticleRegistry.GRAUPEL.get();
            case HAIL -> ParticleRegistry.HAIL.get();
            case NONE -> null;
        };
        if (particle == null) return;
        double intensity = WeatherParticleMath.intensity(weather.precipitationIntensity());
        double windX = WeatherParticleMath.windDrift(weather.windSpeedKmh(), weather.windDirection().x());
        double windZ = WeatherParticleMath.windDrift(weather.windSpeedKmh(), weather.windDirection().z());
        int count = WeatherParticleMath.particlesPerBurst(intensity);
        if (weather.precipitation() == WeatherState.Precipitation.HAIL) count = Math.max(1, count / 2);
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !level.canSeeSky(player.blockPosition())) continue;
            for (int i = 0; i < count; i++) {
                double x = player.getX() + level.random.nextDouble() * 24.0 - 12.0;
                double z = player.getZ() + level.random.nextDouble() * 24.0 - 12.0;
                double y = player.getY() + 5.0 + level.random.nextDouble() * 8.0;
                double fall = -WeatherParticleMath.fallSpeed(weather.precipitation(), intensity);
                level.sendParticles(particle, x, y, z, 1, windX, fall, windZ, 0.025);
            }
        }
    }
}
