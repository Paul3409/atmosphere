package de.paul3409.atmosphere;

/** Shared, bounded precipitation tuning used by the server particle emitter. */
public final class WeatherParticleMath {
    private WeatherParticleMath() {}
    public static double intensity(double value) { return clamp(value, 0.0, 1.0); }
    public static int particlesPerBurst(double intensity) {
        return (int) Math.round(1.0 + intensity(intensity) * 7.0);
    }
    public static double windDrift(double windSpeedKmh) {
        return clamp(windSpeedKmh, 0.0, 160.0) / 360.0;
    }
    public static double windDrift(double windSpeedKmh, double directionComponent) {
        return windDrift(windSpeedKmh) * clamp(directionComponent, -1.0, 1.0);
    }
    public static double fallSpeed(WeatherState.Precipitation type, double intensity) {
        double amount = intensity(intensity);
        return switch (type) {
            case SNOW -> 0.035 + amount * 0.035;
            case GRAUPEL -> 0.16 + amount * 0.12;
            case HAIL -> 0.34 + amount * 0.28;
            case RAIN -> 0.22 + amount * 0.18;
            case NONE -> 0.0;
        };
    }
    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
