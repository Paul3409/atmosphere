package de.paul3409.atmosphere.weather;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Lightweight deterministic regional atmosphere model.
 *
 * It uses smooth multi-scale pressure and moisture fields rather than per-chunk
 * random weather, so adjacent locations evolve continuously and repeatably.
 */
public final class WeatherSimulation {
    private WeatherSimulation() {}

    public static WeatherSnapshot sample(Level level, BlockPos requestedPos, long gameTime) {
        int x = requestedPos.getX();
        int z = requestedPos.getZ();
        int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos biomePos = new BlockPos(x, groundY, z);

        double pressure = pressureAt(x, z, gameTime);
        double pressureEast = pressureAt(x + 96, z, gameTime) - pressureAt(x - 96, z, gameTime);
        double pressureSouth = pressureAt(x, z + 96, gameTime) - pressureAt(x, z - 96, gameTime);

        double rawX = -pressureEast * 0.75 - pressureSouth * 0.25;
        double rawZ = -pressureSouth * 0.75 + pressureEast * 0.25;
        double magnitude = Math.sqrt(rawX * rawX + rawZ * rawZ);
        double directionX = magnitude < 1.0e-5 ? 0.7071 : rawX / magnitude;
        double directionZ = magnitude < 1.0e-5 ? 0.7071 : rawZ / magnitude;
        double windSpeed = clamp(3.0 + magnitude * 55.0 + (1013.25 - pressure) * 0.12, 1.0, 24.0);
        double windX = directionX * windSpeed;
        double windZ = directionZ * windSpeed;

        double upperX = -((pressureAt(x + 96, z, gameTime + 2_400) - pressureAt(x - 96, z, gameTime + 2_400)) * 0.75
                + (pressureAt(x, z + 96, gameTime + 2_400) - pressureAt(x, z - 96, gameTime + 2_400)) * 0.25);
        double upperZ = -((pressureAt(x, z + 96, gameTime + 2_400) - pressureAt(x, z - 96, gameTime + 2_400)) * 0.75
                - (pressureAt(x + 96, z, gameTime + 2_400) - pressureAt(x - 96, z, gameTime + 2_400)) * 0.25);
        double upperMagnitude = Math.sqrt(upperX * upperX + upperZ * upperZ);
        double upperSpeed = clamp(3.0 + upperMagnitude * 55.0, 1.0, 28.0);
        double upperDirX = upperMagnitude < 1.0e-5 ? directionX : upperX / upperMagnitude;
        double upperDirZ = upperMagnitude < 1.0e-5 ? directionZ : upperZ / upperMagnitude;
        double windShear = clamp(Math.sqrt(
                Math.pow(upperDirX * upperSpeed - windX, 2)
                        + Math.pow(upperDirZ * upperSpeed - windZ, 2)) / 28.0, 0.0, 1.0);

        int upwindY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                x - (int) Math.round(directionX * 64), z - (int) Math.round(directionZ * 64));
        int downwindY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                x + (int) Math.round(directionX * 64), z + (int) Math.round(directionZ * 64));
        double orographicLift = clamp((downwindY - upwindY) / 128.0, -0.8, 0.8);

        double biomeTemperature = level.getBiome(biomePos).value().getBaseTemperature();
        double seasonal = Math.sin(gameTime * (Math.PI * 2.0 / (24_000.0 * 80.0))) * 4.0;
        double diurnal = Math.sin(gameTime * (Math.PI * 2.0 / 24_000.0)) * 2.0;
        double temperature = 15.0 + (biomeTemperature - 0.8) * 18.0
                - Math.max(0, groundY - 64) * 0.0065 + seasonal + diurnal
                + valueNoise(x / 900.0, z / 900.0, gameTime / 8_000.0, 0x1A2B3C) * 2.0;

        double moistureField = valueNoise(x / 720.0, z / 720.0, gameTime / 5_500.0, 0x5EED)
                * 0.17 + valueNoise(x / 2_300.0, z / 2_300.0, gameTime / 18_000.0, 0xBEEF) * 0.13;
        double humidity = clamp(0.67 + moistureField
                + (1013.25 - pressure) * 0.008 + orographicLift * 0.24, 0.08, 0.99);
        double instability = clamp((temperature - 7.0) / 35.0
                + (humidity - 0.56) * 0.82
                + valueNoise(x / 1_100.0, z / 1_100.0, gameTime / 1_400.0, 0xC0FFEE) * 0.12,
                0.0, 1.35);

        double cloudGrowth = (humidity - 0.61) * 0.74 + orographicLift * 0.32
                + instability * 0.17 - 0.18;
        double cloudCover = clamp(0.48 + cloudGrowth * 0.74
                + moistureField * 0.75 + (pressure < 1005.0 ? 0.12 : 0.0), 0.0, 1.0);

        CloudType cloud = classifyCloud(cloudCover, humidity, instability, pressure, temperature);
        double precipitation = clamp((cloudCover - 0.48) * 1.35
                + (humidity - 0.70) * 0.72 + Math.max(0, orographicLift) * 0.08, 0.0, 1.0);
        WeatherType weather = classifyWeather(temperature, humidity, instability,
                windShear, cloudCover, precipitation);

        // Align the dominant cloud label with the diagnosed precipitation system.
        cloud = switch (weather) {
            case RAIN, SNOW, SLEET -> CloudType.NIMBOSTRATUS;
            case SHOWERS -> instability > 0.88
                    ? CloudType.CUMULUS_CONGESTUS : CloudType.TOWERING_CUMULUS;
            case HAIL, THUNDERSTORM -> CloudType.CUMULONIMBUS;
            case SUPERCELL -> CloudType.ANVIL;
            default -> cloud;
        };

        return new WeatherSnapshot(weather, cloud, temperature, pressure, humidity,
                windX, windZ, windShear, instability, cloudCover, cloudGrowth,
                orographicLift, precipitation, gameTime);
    }

    private static double pressureAt(double x, double z, long time) {
        double slowTime = time / 12_000.0;
        double broadSystem = valueNoise(x / 2_600.0, z / 2_600.0, slowTime, 0xA7105);
        double mesoSystem = valueNoise(x / 880.0, z / 880.0, slowTime * 1.7, 0x51A7);
        double wave = Math.sin((x + z * 0.63) / 1_450.0 + slowTime * 0.8) * 2.0;
        return 1013.25 + broadSystem * 10.5 + mesoSystem * 3.8 + wave;
    }

    private static CloudType classifyCloud(double cover, double humidity, double instability,
                                           double pressure, double temperature) {
        if (cover < 0.10) return humidity < 0.40 ? CloudType.NONE : CloudType.CIRRUS;
        if (cover < 0.24) return humidity < 0.58 ? CloudType.CIRRUS : CloudType.CIRROSTRATUS;
        if (instability > 1.12 && cover > 0.84) return CloudType.ANVIL;
        if (instability > 0.82 && cover > 0.66) return CloudType.CUMULONIMBUS;
        if (humidity > 0.78 && pressure < 1008.0 && instability < 0.72 && cover > 0.58) {
            return CloudType.NIMBOSTRATUS;
        }
        if (cover < 0.42) {
            if (pressure < 1008.0) return CloudType.ALTOSTRATUS;
            if (humidity > 0.66) return CloudType.ALTOCUMULUS;
            return cover > 0.30 ? CloudType.CIRROCUMULUS : CloudType.CIRROSTRATUS;
        }
        if (instability > 0.63 && cover > 0.54) return CloudType.TOWERING_CUMULUS;
        if (cover > 0.88 && instability < 0.38) return CloudType.STRATUS;
        if (cover > 0.68) return CloudType.STRATOCUMULUS;
        if (temperature < -10.0 && cover > 0.5) return CloudType.ALTOSTRATUS;
        return CloudType.CUMULUS;
    }

    private static WeatherType classifyWeather(double temperature, double humidity,
                                                double instability, double shear,
                                                double cloudCover, double precipitation) {
        boolean convective = instability > 0.82 && humidity > 0.73 && cloudCover > 0.66;
        if (convective && shear > 0.58 && instability > 0.96) return WeatherType.SUPERCELL;
        if (convective && instability > 1.08 && shear > 0.38) return WeatherType.HAIL;
        if (convective) return WeatherType.THUNDERSTORM;
        if (precipitation < 0.12) {
            if (cloudCover > 0.82) return WeatherType.OVERCAST;
            if (cloudCover > 0.28) return WeatherType.CLOUDY;
            return WeatherType.CLEAR;
        }
        if (temperature <= -1.5) return WeatherType.SNOW;
        if (temperature < 2.5) return WeatherType.SLEET;
        if (instability > 0.66) return WeatherType.SHOWERS;
        return WeatherType.RAIN;
    }

    private static double valueNoise(double x, double z, double t, long seed) {
        int x0 = (int) Math.floor(x);
        int z0 = (int) Math.floor(z);
        int t0 = (int) Math.floor(t);
        double fx = fade(x - x0);
        double fz = fade(z - z0);
        double ft = fade(t - t0);

        double a = lerp(hash(x0, z0, t0, seed), hash(x0 + 1, z0, t0, seed), fx);
        double b = lerp(hash(x0, z0 + 1, t0, seed), hash(x0 + 1, z0 + 1, t0, seed), fx);
        double c = lerp(hash(x0, z0, t0 + 1, seed), hash(x0 + 1, z0, t0 + 1, seed), fx);
        double d = lerp(hash(x0, z0 + 1, t0 + 1, seed), hash(x0 + 1, z0 + 1, t0 + 1, seed), fx);
        return lerp(lerp(a, b, fz), lerp(c, d, fz), ft);
    }

    private static double hash(int x, int z, int t, long seed) {
        long value = seed ^ (long) x * 0x9E3779B97F4A7C15L
                ^ (long) z * 0xC2B2AE3D27D4EB4FL ^ (long) t * 0x165667B19E3779F9L;
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        value ^= value >>> 31;
        return ((value >>> 11) * 0x1.0p-53) * 2.0 - 1.0;
    }

    private static double fade(double value) {
        return value * value * value * (value * (value * 6.0 - 15.0) + 10.0);
    }

    private static double lerp(double a, double b, double amount) {
        return a + (b - a) * amount;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
