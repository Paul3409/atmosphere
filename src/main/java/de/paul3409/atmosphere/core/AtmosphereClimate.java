package de.paul3409.atmosphere.core;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Deterministic first-pass climate model; later weather fields will feed into it. */
public final class AtmosphereClimate {
    private static final double TWO_PI = Math.PI * 2.0;

    private AtmosphereClimate() {
    }

    public static String getSeason(long dayTime, int daysPerSeason) {
        long day = Math.max(0L, dayTime / 24_000L);
        int season = (int) ((day / Math.max(1, daysPerSeason)) % 4L);
        return switch (season) {
            case 1 -> "Sommer";
            case 2 -> "Herbst";
            case 3 -> "Winter";
            default -> "Frühling";
        };
    }

    public static double temperatureCelsius(Level level, BlockPos pos, long dayTime, int daysPerSeason) {
        double biomeTemperature = level.getBiome(pos).value().getBaseTemperature();
        double biomeBaseline = 15.0 + (biomeTemperature - 0.8) * 18.0;

        long day = Math.max(0L, dayTime / 24_000L);
        double seasonDays = Math.max(1, daysPerSeason) * 4.0;
        double seasonProgress = (day % seasonDays) / seasonDays;
        double seasonalOffset = Math.cos(TWO_PI * (seasonProgress - 0.25)) * 8.0;

        double dayProgress = (dayTime % 24_000L) / 24_000.0;
        double dailyOffset = Math.cos(TWO_PI * (dayProgress - 0.58)) * 4.0;
        double altitudeOffset = (pos.getY() - 64.0) * -0.0065;

        return Math.max(-60.0, Math.min(55.0,
                biomeBaseline + seasonalOffset + dailyOffset + altitudeOffset));
    }
}
