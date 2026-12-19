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
    /**
     * Manual weather selection changes the complete visible forecast, not only
     * the weather label. This keeps the cloud field and precipitation coherent.
     */
    public WeatherSnapshot withWeather(WeatherType forced) {
        CloudType forcedCloud;
        double forcedCover;
        double forcedGrowth;
        double forcedPrecipitation;
        double forcedInstability = instability;
        double forcedShear = windShear;

        switch (forced) {
            case CLEAR -> {
                forcedCloud = CloudType.NONE;
                forcedCover = 0.02;
                forcedGrowth = -0.42;
                forcedPrecipitation = 0.0;
            }
            case CLOUDY -> {
                forcedCloud = CloudType.STRATOCUMULUS;
                forcedCover = 0.42;
                forcedGrowth = -0.04;
                forcedPrecipitation = 0.0;
            }
            case OVERCAST -> {
                forcedCloud = CloudType.STRATUS;
                forcedCover = 0.96;
                forcedGrowth = 0.04;
                forcedPrecipitation = 0.04;
            }
            case RAIN -> {
                forcedCloud = CloudType.NIMBOSTRATUS;
                forcedCover = 0.91;
                forcedGrowth = 0.18;
                forcedPrecipitation = 0.72;
            }
            case SHOWERS -> {
                forcedCloud = CloudType.CUMULUS_CONGESTUS;
                forcedCover = 0.79;
                forcedGrowth = 0.34;
                forcedPrecipitation = 0.68;
                forcedInstability = Math.max(0.72, instability);
            }
            case SNOW -> {
                forcedCloud = CloudType.NIMBOSTRATUS;
                forcedCover = 0.93;
                forcedGrowth = 0.12;
                forcedPrecipitation = 0.66;
            }
            case SLEET -> {
                forcedCloud = CloudType.NIMBOSTRATUS;
                forcedCover = 0.91;
                forcedGrowth = 0.14;
                forcedPrecipitation = 0.70;
            }
            case HAIL -> {
                forcedCloud = CloudType.CUMULONIMBUS;
                forcedCover = 0.97;
                forcedGrowth = 0.64;
                forcedPrecipitation = 0.94;
                forcedInstability = Math.max(1.10, instability);
                forcedShear = Math.max(0.45, windShear);
            }
            case THUNDERSTORM -> {
                forcedCloud = CloudType.CUMULONIMBUS;
                forcedCover = 0.99;
                forcedGrowth = 0.72;
                forcedPrecipitation = 0.91;
                forcedInstability = Math.max(1.02, instability);
            }
            case SUPERCELL -> {
                forcedCloud = CloudType.ANVIL;
                forcedCover = 1.0;
                forcedGrowth = 0.88;
                forcedPrecipitation = 1.0;
                forcedInstability = Math.max(1.18, instability);
                forcedShear = Math.max(0.78, windShear);
            }
            default -> throw new IllegalStateException("Unhandled weather type: " + forced);
        }

        return new WeatherSnapshot(forced, forcedCloud, temperatureC, pressureHpa,
                relativeHumidity, windX, windZ, forcedShear, forcedInstability,
                forcedCover, forcedGrowth, orographicLift, forcedPrecipitation, sampledAt);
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
