package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.weather.WeatherSnapshot;
import de.paul3409.atmosphere.weather.WeatherType;

/** Runtime client preferences and the latest local atmospheric sample. */
public final class AtmosphereClientState {
    private static final WeatherType[] OVERRIDES = {
            null, WeatherType.CLEAR, WeatherType.CLOUDY, WeatherType.OVERCAST,
            WeatherType.RAIN, WeatherType.SHOWERS, WeatherType.SNOW, WeatherType.SLEET,
            WeatherType.HAIL, WeatherType.THUNDERSTORM, WeatherType.SUPERCELL
    };

    public static boolean hudVisible = true;
    public static boolean precipitationEnabled = true;
    public static boolean customCloudsEnabled = true;
    public static boolean cloudShadingEnabled = true;

    /** Cloud detail: 1 low, 2 medium, 3 high, 4 ultra. */
    public static int cloudQuality = 2;
    /** Atmospheric lightmap strength: 1 low, 2 medium, 3 high. */
    public static int atmosphericLightingQuality = 2;
    public static int particleDensity = 2;

    private static int overrideIndex;
    private static WeatherSnapshot baseWeather;
    private static WeatherSnapshot current;

    private AtmosphereClientState() {}

    public static WeatherSnapshot current() {
        return current;
    }

    public static void setCurrent(WeatherSnapshot snapshot) {
        baseWeather = snapshot;
        applyOverride();
    }

    private static void applyOverride() {
        WeatherType override = OVERRIDES[overrideIndex];
        current = baseWeather == null || override == null
                ? baseWeather
                : baseWeather.withWeather(override);
    }

    public static WeatherType manualWeather() {
        return OVERRIDES[overrideIndex];
    }

    public static void cycleManualWeather() {
        overrideIndex = (overrideIndex + 1) % OVERRIDES.length;
        applyOverride();
    }

    public static void toggleHud() {
        hudVisible = !hudVisible;
    }

    public static void togglePrecipitation() {
        precipitationEnabled = !precipitationEnabled;
    }

    public static void toggleCustomClouds() {
        customCloudsEnabled = !customCloudsEnabled;
    }

    public static void toggleCloudShading() {
        cloudShadingEnabled = !cloudShadingEnabled;
    }

    public static void cycleParticleDensity() {
        particleDensity = particleDensity % 3 + 1;
    }

    public static void cycleCloudQuality() {
        cloudQuality = cloudQuality % 4 + 1;
    }

    public static void cycleAtmosphericLightingQuality() {
        atmosphericLightingQuality = atmosphericLightingQuality % 3 + 1;
    }

    public static String densityLabel() {
        return switch (particleDensity) {
            case 1 -> "Low";
            case 3 -> "High";
            default -> "Medium";
        };
    }

    public static String cloudQualityLabel() {
        return switch (cloudQuality) {
            case 1 -> "Low";
            case 3 -> "High";
            case 4 -> "Ultra";
            default -> "Medium";
        };
    }

    public static String atmosphericLightingLabel() {
        return switch (atmosphericLightingQuality) {
            case 1 -> "Low";
            case 3 -> "High";
            default -> "Medium";
        };
    }
}
