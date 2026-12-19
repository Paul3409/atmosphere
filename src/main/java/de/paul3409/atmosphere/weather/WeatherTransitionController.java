package de.paul3409.atmosphere.weather;

/**
 * Eases weather classification and scalar atmospheric properties over time.
 * It prevents local weather from flipping instantly between clear, rain and
 * convective states when the regional simulation field changes.
 */
public final class WeatherTransitionController {
    private WeatherSnapshot from;
    private WeatherSnapshot target;
    private long startedAt;
    private long duration = 1_200L;
    private long lastTick;

    public void setTarget(WeatherSnapshot next, long gameTime, long transitionTicks) {
        if (next == null) return;
        lastTick = gameTime;

        if (target == null) {
            from = next;
            target = next;
            startedAt = gameTime;
            duration = 1L;
            return;
        }

        boolean categoryChanged = next.weather() != target.weather()
                || next.cloud() != target.cloud();
        if (categoryChanged) {
            from = sample(gameTime);
            target = next;
            startedAt = gameTime;
            duration = Math.max(100L, transitionTicks);
        } else {
            // Keep the same transition clock while refreshing its destination values.
            target = next;
        }
    }

    public WeatherSnapshot sample(long gameTime) {
        lastTick = gameTime;
        if (target == null) return null;
        if (from == null || duration <= 1L) return target;

        double raw = clamp((gameTime - startedAt) / (double) duration, 0.0, 1.0);
        double eased = raw * raw * (3.0 - 2.0 * raw);
        WeatherSnapshot a = from;
        WeatherSnapshot b = target;
        de.paul3409.atmosphere.weather.WeatherType displayWeather =
                raw >= 0.56 ? b.weather() : a.weather();
        CloudType displayCloud = raw >= 0.56 ? b.cloud() : a.cloud();

        return new WeatherSnapshot(
                displayWeather,
                displayCloud,
                lerp(a.temperatureC(), b.temperatureC(), eased),
                lerp(a.pressureHpa(), b.pressureHpa(), eased),
                lerp(a.relativeHumidity(), b.relativeHumidity(), eased),
                lerp(a.windX(), b.windX(), eased),
                lerp(a.windZ(), b.windZ(), eased),
                lerp(a.windShear(), b.windShear(), eased),
                lerp(a.instability(), b.instability(), eased),
                lerp(a.cloudCover(), b.cloudCover(), eased),
                lerp(a.cloudGrowth(), b.cloudGrowth(), eased),
                lerp(a.orographicLift(), b.orographicLift(), eased),
                lerp(a.precipitation(), b.precipitation(), eased),
                gameTime
        );
    }

    public double progress(long gameTime) {
        if (target == null || duration <= 1L) return 1.0;
        return clamp((gameTime - startedAt) / (double) duration, 0.0, 1.0);
    }

    public boolean isTransitioning(long gameTime) {
        return target != null && progress(gameTime) < 1.0;
    }

    public WeatherSnapshot target() {
        return target;
    }

    public WeatherSnapshot previous() {
        return from;
    }

    public String phase(long gameTime) {
        if (!isTransitioning(gameTime) || from == null || target == null) return "";
        boolean wasStorm = from.weather().isConvective();
        boolean isStorm = target.weather().isConvective();
        if (!wasStorm && isStorm) {
            return progress(gameTime) < 0.55 ? "Storm approaching" : "Storm developing";
        }
        if (wasStorm && !isStorm) return "Storm dissipating";
        return progress(gameTime) < 0.55 ? "Weather approaching" : "Weather changing";
    }

    private static double lerp(double a, double b, double amount) {
        return a + (b - a) * amount;
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

}
