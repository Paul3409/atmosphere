package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.weather.WeatherSnapshot;
import de.paul3409.atmosphere.weather.WeatherTransitionController;
import de.paul3409.atmosphere.weather.WeatherType;

/** Runtime client preferences and the smoothed local atmospheric sample. */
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
    public static boolean rainCurtainsEnabled = true;
    public static boolean virgaEnabled = true;

    /** Cloud detail: 1 low, 2 medium, 3 high, 4 ultra. */
    public static int cloudQuality = 2;
    /** Atmospheric lightmap strength: 1 low, 2 medium, 3 high. */
    public static int atmosphericLightingQuality = 2;
    /** Cloud density: 1 sparse through 5 very dense. */
    public static int cloudDensity = 3;
    /** Cloud edge softness: 1 defined through 5 very soft. */
    public static int cloudSoftness = 3;

    /** Per-precipitation density: 0 off, 1 very low, 2 low, 3 medium, 4 high. */
    public static int rainDensity = 3;
    public static int snowDensity = 2;
    public static int sleetDensity = 2;
    public static int hailDensity = 2;
    /** Overall particle scale: 1 small, 2 normal, 3 large, 4 extra large. */
    public static int particleSize = 2;

    /** Lightning frequency: 1 rare through 5 very frequent. */
    public static int lightningFrequency = 3;
    /** Lightning brightness: 1 subtle through 5 intense. */
    public static int lightningBrightness = 3;
    /** Thunder volume: 0 off through 5 loud. */
    public static int thunderVolume = 4;
    /** Storm daylight attenuation: 1 subtle through 5 very dark. */
    public static int stormDarkness = 3;
    /** Weather transition speed: 1 slow through 5 fast. */
    public static int weatherTransitionSpeed = 3;

    private static int overrideIndex;
    private static WeatherSnapshot baseWeather;
    private static WeatherSnapshot current;
    private static long gameTime;
    private static final WeatherTransitionController TRANSITIONS = new WeatherTransitionController();

    private AtmosphereClientState() {}

    public static WeatherSnapshot current() {
        return current;
    }

    public static void setCurrent(WeatherSnapshot snapshot) {
        if (snapshot == null) return;
        baseWeather = snapshot;
        WeatherSnapshot effective = applyOverride(snapshot);
        TRANSITIONS.setTarget(effective, snapshot.sampledAt(), transitionDurationTicks());
        current = TRANSITIONS.sample(snapshot.sampledAt());
        gameTime = snapshot.sampledAt();
    }

    public static void tick(long tick) {
        gameTime = tick;
        current = TRANSITIONS.sample(tick);
    }

    public static WeatherSnapshot applyOverride(WeatherSnapshot snapshot) {
        WeatherType override = OVERRIDES[overrideIndex];
        return snapshot == null || override == null ? snapshot : snapshot.withWeather(override);
    }

    public static WeatherType manualWeather() {
        return OVERRIDES[overrideIndex];
    }

    public static void cycleManualWeather() {
        overrideIndex = (overrideIndex + 1) % OVERRIDES.length;
        if (baseWeather != null) {
            TRANSITIONS.setTarget(applyOverride(baseWeather), gameTime, Math.max(160L, transitionDurationTicks() / 3L));
            current = TRANSITIONS.sample(gameTime);
        }
    }

    public static String transitionPhase() {
        return TRANSITIONS.phase(gameTime);
    }

    public static double transitionProgress() {
        return TRANSITIONS.progress(gameTime);
    }

    public static long transitionDurationTicks() {
        return switch (weatherTransitionSpeed) {
            case 1 -> 2_400L;
            case 2 -> 1_800L;
            case 4 -> 800L;
            case 5 -> 400L;
            default -> 1_200L;
        };
    }

    public static float stormDarknessMultiplier() {
        return switch (stormDarkness) {
            case 1 -> 0.55F;
            case 2 -> 0.78F;
            case 4 -> 1.18F;
            case 5 -> 1.34F;
            default -> 1.0F;
        };
    }

    public static void toggleHud() { hudVisible = !hudVisible; }
    public static void togglePrecipitation() { precipitationEnabled = !precipitationEnabled; }
    public static void toggleCustomClouds() { customCloudsEnabled = !customCloudsEnabled; }
    public static void toggleCloudShading() { cloudShadingEnabled = !cloudShadingEnabled; }
    public static void toggleRainCurtains() { rainCurtainsEnabled = !rainCurtainsEnabled; }
    public static void toggleVirga() { virgaEnabled = !virgaEnabled; }

    public static void cycleCloudQuality() { cloudQuality = cloudQuality % 4 + 1; }
    public static void cycleAtmosphericLightingQuality() {
        atmosphericLightingQuality = atmosphericLightingQuality % 3 + 1;
    }
    public static void cycleCloudDensity() { cloudDensity = cloudDensity % 5 + 1; }
    public static void cycleCloudSoftness() { cloudSoftness = cloudSoftness % 5 + 1; }

    public static void cycleRainDensity() { rainDensity = (rainDensity + 1) % 5; }
    public static void cycleSnowDensity() { snowDensity = (snowDensity + 1) % 5; }
    public static void cycleSleetDensity() { sleetDensity = (sleetDensity + 1) % 5; }
    public static void cycleHailDensity() { hailDensity = (hailDensity + 1) % 5; }
    public static void cycleParticleSize() { particleSize = particleSize % 4 + 1; }
    public static void cycleLightningFrequency() { lightningFrequency = lightningFrequency % 5 + 1; }
    public static void cycleLightningBrightness() { lightningBrightness = lightningBrightness % 5 + 1; }
    public static void cycleThunderVolume() { thunderVolume = thunderVolume % 6; }
    public static void cycleStormDarkness() { stormDarkness = stormDarkness % 5 + 1; }
    public static void cycleWeatherTransitionSpeed() {
        weatherTransitionSpeed = weatherTransitionSpeed % 5 + 1;
    }

    public static int densityFor(WeatherType weather) {
        return switch (weather) {
            case SNOW -> snowDensity;
            case SLEET -> sleetDensity;
            case HAIL -> hailDensity;
            case RAIN, SHOWERS, THUNDERSTORM, SUPERCELL -> rainDensity;
            default -> 0;
        };
    }

    public static String densityLabel(int value) {
        return switch (value) {
            case 0 -> "Off";
            case 1 -> "Very low";
            case 2 -> "Low";
            case 4 -> "High";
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

    public static String cloudDensityLabel() {
        return switch (cloudDensity) {
            case 1 -> "Sparse";
            case 2 -> "Light";
            case 4 -> "Dense";
            case 5 -> "Very dense";
            default -> "Normal";
        };
    }

    public static String cloudSoftnessLabel() {
        return switch (cloudSoftness) {
            case 1 -> "Defined";
            case 2 -> "Slightly soft";
            case 4 -> "Very soft";
            case 5 -> "Cloud-like";
            default -> "Soft";
        };
    }

    public static String atmosphericLightingLabel() {
        return switch (atmosphericLightingQuality) {
            case 1 -> "Low";
            case 3 -> "High";
            default -> "Medium";
        };
    }

    public static String particleSizeLabel() {
        return switch (particleSize) {
            case 1 -> "Small";
            case 3 -> "Large";
            case 4 -> "Extra large";
            default -> "Normal";
        };
    }

    public static String lightningFrequencyLabel() {
        return switch (lightningFrequency) {
            case 1 -> "Rare";
            case 2 -> "Low";
            case 4 -> "Frequent";
            case 5 -> "Very frequent";
            default -> "Normal";
        };
    }

    public static String stormDarknessLabel() {
        return switch (stormDarkness) {
            case 1 -> "Subtle";
            case 2 -> "Mild";
            case 4 -> "Dark";
            case 5 -> "Very dark";
            default -> "Normal";
        };
    }

    public static String weatherTransitionSpeedLabel() {
        return switch (weatherTransitionSpeed) {
            case 1 -> "Very slow";
            case 2 -> "Slow";
            case 4 -> "Fast";
            case 5 -> "Very fast";
            default -> "Natural";
        };
    }

    public static String lightningBrightnessLabel() {
        return switch (lightningBrightness) {
            case 1 -> "Subtle";
            case 2 -> "Low";
            case 4 -> "Bright";
            case 5 -> "Intense";
            default -> "Normal";
        };
    }
}
