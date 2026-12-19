package de.paul3409.atmosphere.weather;

/**
 * Immutable local atmospheric sample. Wind components are metres per second:
 * positive X is east and positive Z is south.
 */
public record WeatherSnapshot(
        WeatherType weather,
        CloudType cloud,
        double temperatureC,
        double pressureHpa,
        double relativeHumidity,
        double windX,
        double windZ,
        double windShear,
        double instability,
        double cloudCover,
        double cloudGrowth,
        double orographicLift,
        double precipitation,
        long sampledAt
) {
    public WeatherSnapshot withWeather(WeatherType forced) {
        double forcedPrecipitation = switch (forced) {
            case CLEAR, CLOUDY, OVERCAST -> 0.0;
            case SHOWERS, RAIN, SNOW, SLEET -> Math.max(0.55, precipitation);
            case HAIL, THUNDERSTORM, SUPERCELL -> Math.max(0.82, precipitation);
        };
        return new WeatherSnapshot(forced, cloud, temperatureC, pressureHpa, relativeHumidity,
                windX, windZ, windShear, instability, cloudCover, cloudGrowth,
                orographicLift, forcedPrecipitation, sampledAt);
    }

    public double windSpeed() {
        return Math.sqrt(windX * windX + windZ * windZ);
    }

    /** Compass bearing from which the wind is coming, with north at 0 degrees. */
    public int windFromDegrees() {
        double degrees = Math.toDegrees(Math.atan2(-windX, -windZ));
        return (int) Math.floor((degrees + 360.0) % 360.0);
    }

    public String windDirection() {
        String[] points = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        return points[(int) Math.round(windFromDegrees() / 45.0) % 8];
    }

    public double precipitationMmPerHour() {
        return precipitation * 24.0;
    }
}
