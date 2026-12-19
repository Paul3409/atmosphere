package de.paul3409.atmosphere;

import java.util.Random;

/** Coupled weather model with deterministic, persistable simulation progress. */
public final class WeatherEngine {
    private static final long RANDOM_STEP = 0x9E3779B97F4A7C15L;
    private static final double UPDATE_STEP_HPA = 0.12;
    private static final double UPDATE_STEP_FRACTION = 0.08;
    private int daysPerYear = SeasonCalendar.DEFAULT_DAYS_PER_YEAR;
    private long calendarDayOffset;
    private SeasonCalendar calendar = new SeasonCalendar(SeasonCalendar.DEFAULT_DAYS_PER_YEAR);
    private final long worldSeed;
    private long updateCount;
    private long lastLoggedUpdate = -1;
    private double pressureHpa;
    private double cloudiness;
    private double humidity;
    private double windSpeedKmh;
    private double airMassTemperatureInfluence;
    private double inversionStrength;
    private WeatherState.WindDirection windDirection;
    private WeatherState latest;

    public WeatherEngine(long worldSeed) {
        this(worldSeed, new WeatherState(0L, 1013.0, 0.35, 0.55, 10.0, 5.0, 9.0,
            WeatherState.WindDirection.WEST, WeatherState.PressureSystem.NEUTRAL,
            WeatherState.FrontType.NONE, WeatherState.AirMass.TEMPERATE, WeatherState.Precipitation.NONE, 0.0), 0L);
    }

    public WeatherEngine(long worldSeed, WeatherState savedState, long savedUpdateCount) {
        this(worldSeed, savedState, savedUpdateCount, SeasonCalendar.DEFAULT_DAYS_PER_YEAR, 0L);
    }

    public WeatherEngine(long worldSeed, WeatherState savedState, long savedUpdateCount,
            int daysPerYear, long calendarDayOffset) {
        this.worldSeed = worldSeed;
        configureCalendar(daysPerYear, calendarDayOffset);
        this.latest = savedState;
        this.updateCount = Math.max(0L, savedUpdateCount);
        this.pressureHpa = savedState.pressureHpa();
        this.cloudiness = savedState.cloudiness();
        this.humidity = savedState.relativeHumidity();
        this.windSpeedKmh = savedState.windSpeedKmh();
        this.airMassTemperatureInfluence = savedState.temperatureCelsius()
            - (9.0 + 12.0 * Math.cos(2.0 * Math.PI * ((Math.floorDiv(savedState.gameTime(), 24_000L) + calendarDayOffset) - 18.0) / daysPerYear)
            + 5.0 * Math.cos(2.0 * Math.PI * (Math.floorMod(savedState.gameTime(), 24_000L) - 15_000.0) / 24_000.0)
            - savedState.cloudiness() * 1.4
            - (savedState.relativeHumidity() > 0.85 ? 1.0 : 0.0));
        this.windDirection = savedState.windDirection();
    }

    /** Advances one simulation interval; called every 200 server ticks. */
    public WeatherState update(long gameTime) {
        updateCount++;
        Random random = new Random(worldSeed ^ 0x41544D4F535048L ^ (updateCount * RANDOM_STEP));
        double noise = random.nextDouble() - 0.5;
        double synopticWave = Math.sin(updateCount / 55.0) + 0.32 * Math.sin(updateCount / 19.0);
        double previousWave = Math.sin((updateCount - 1) / 55.0) + 0.32 * Math.sin((updateCount - 1) / 19.0);
        double waveTrend = synopticWave - previousWave;
        double pressureTarget = clamp(1013.0 - synopticWave * 8.5 + noise * 1.8, 985.0, 1040.0);
        double pressureGap = pressureTarget - pressureHpa;
        pressureHpa = approach(pressureHpa, pressureTarget, UPDATE_STEP_HPA);

        WeatherState.AirMass airMass = classifyAirMass(updateCount, worldSeed);
        // The named air mass is a category; its physical influence blends continuously
        // across boundaries so a front does not cause an artificial temperature jump.
        double airMassBelt = airMassBelt(updateCount, worldSeed);
        double previousAirMassBelt = airMassBelt(updateCount - 1, worldSeed);
        double airMassTrend = airMassBelt - previousAirMassBelt;
        double airMassHumidity = 0.02 + airMassBelt * 0.12;
        double humidityTarget = clamp(0.57 + (1013.0 - pressureHpa) * 0.014
            + airMassHumidity + noise * 0.12, 0.20, 0.99);
        humidity = approach(humidity, humidityTarget, UPDATE_STEP_FRACTION);
        double cloudTarget = clamp(0.42 + (1013.0 - pressureHpa) * 0.035 + (humidity - 0.50) * 0.72, 0.0, 1.0);
        cloudiness = approach(cloudiness, cloudTarget, UPDATE_STEP_FRACTION);

        long day = Math.floorDiv(gameTime, 24_000L);
        long timeOfDay = Math.floorMod(gameTime, 24_000L);
        double seasonalCycle = calendar.seasonalTemperatureOffset(day + calendarDayOffset);
        double dailyCycle = 5.0 * Math.cos(2.0 * Math.PI * (timeOfDay - 15_000.0) / 24_000.0);
        double windTarget = clamp(4.0 + Math.max(0.0, 1013.0 - pressureHpa) * 0.75
            + Math.abs(pressureGap) * 0.45, 0.0, 95.0);
        windSpeedKmh = approach(windSpeedKmh, windTarget, 0.35);
        if (random.nextDouble() < 0.22) windDirection = windDirection.rotate(random.nextBoolean() ? 1 : -1);
        double gust = Math.min(140.0, windSpeedKmh + 2.0 + random.nextDouble() * 8.0);
        double airMassTemperatureTarget = airMassBelt * 10.0;
        airMassTemperatureInfluence = approach(airMassTemperatureInfluence, airMassTemperatureTarget, 0.35);
        double seasonalPhaseCycle = calendar.seasonalPhaseTemperatureOffset(day + calendarDayOffset);
        double inversionTarget = pressureHpa >= 1018.0 && windSpeedKmh <= 14.0
            ? clamp((pressureHpa - 1018.0) / 12.0 * (1.0 - windSpeedKmh / 18.0), 0.0, 1.0)
            : 0.0;
        inversionStrength = approach(inversionStrength, inversionTarget, 0.04);
        double inversionCooling = inversionStrength * (humidity >= 0.82 ? 2.8 : 1.2);
        double temperature = 9.0 + seasonalCycle + seasonalPhaseCycle + dailyCycle + airMassTemperatureInfluence
            - cloudiness * 1.4 - (humidity > 0.85 ? 1.0 : 0.0) - inversionCooling;

        WeatherState.PressureSystem pressureSystem = pressureHpa <= 1007.0
            ? WeatherState.PressureSystem.LOW
            : pressureHpa >= 1019.0 ? WeatherState.PressureSystem.HIGH
            : WeatherState.PressureSystem.NEUTRAL;
        WeatherState.FrontType frontType = classifyFront(airMassTrend, waveTrend, pressureSystem, cloudiness);

        WeatherState.Precipitation precipitation = WeatherState.Precipitation.NONE;
        double intensity = 0.0;
        if (cloudiness >= 0.72 && humidity >= 0.78) {
            intensity = clamp((cloudiness - 0.68) * 1.8 + (humidity - 0.72) * 1.4, 0.0, 1.0);
            if (temperature <= 1.5) {
                precipitation = temperature >= -2.5 && windSpeedKmh >= 12.0
                    ? WeatherState.Precipitation.GRAUPEL : WeatherState.Precipitation.SNOW;
            } else {
                precipitation = WeatherState.Precipitation.RAIN;
                if (temperature >= 18.0 && humidity >= 0.88 && cloudiness >= 0.90
                    && windSpeedKmh >= 22.0 && intensity >= 0.55
                    && random.nextDouble() < 0.18) {
                    precipitation = WeatherState.Precipitation.HAIL;
                    intensity = Math.max(0.55, intensity);
                }
            }
        }
        // Front passages enhance lift and moisture convergence gradually.
        if (frontType != WeatherState.FrontType.NONE && precipitation != WeatherState.Precipitation.NONE) {
            intensity = clamp(intensity + 0.08, 0.0, 1.0);
        }
        latest = new WeatherState(gameTime, pressureHpa, cloudiness, humidity, temperature,
            windSpeedKmh, gust, windDirection, pressureSystem, frontType, airMass, precipitation, intensity);
        return latest;
    }

    private static double airMassBelt(long updateCount, long seed) {
        double phaseOffset = new Random(seed ^ 0x4149524D415353L).nextDouble() * Math.PI * 2.0;
        return Math.sin(updateCount / 210.0 + phaseOffset);
    }

    private static WeatherState.AirMass classifyAirMass(long updateCount, long seed) {
        double belt = airMassBelt(updateCount, seed);
        if (belt < -0.58) return WeatherState.AirMass.ARCTIC;
        if (belt < -0.08) return WeatherState.AirMass.POLAR;
        if (belt < 0.55) return WeatherState.AirMass.TEMPERATE;
        return WeatherState.AirMass.SUBTROPICAL;
    }

    private static WeatherState.FrontType classifyFront(double airMassTrend, double waveTrend,
            WeatherState.PressureSystem system, double cloudiness) {
        if (system == WeatherState.PressureSystem.LOW && cloudiness >= 0.82
            && Math.abs(airMassTrend) < 0.0015 && Math.abs(waveTrend) < 0.012) {
            return WeatherState.FrontType.OCCLUDED;
        }
        // A warming air-mass advection signals a warm front; cooling advection a cold front.
        if (airMassTrend > 0.0015) return WeatherState.FrontType.WARM;
        if (airMassTrend < -0.0015) return WeatherState.FrontType.COLD;
        return WeatherState.FrontType.NONE;
    }

    public void configureCalendar(int daysPerYear, long calendarDayOffset) {
        this.calendar = new SeasonCalendar(daysPerYear);
        this.daysPerYear = daysPerYear;
        this.calendarDayOffset = calendarDayOffset;
    }

    public WeatherState current() { return latest; }
    public long updateCount() { return updateCount; }
    public boolean shouldLogStatus() {
        long currentDay = Math.floorDiv(latest.gameTime(), 24_000L);
        if (currentDay == lastLoggedUpdate) return false;
        lastLoggedUpdate = currentDay;
        return true;
    }
    private static double approach(double current, double target, double maximumStep) {
        return current + clamp(target - current, -maximumStep, maximumStep);
    }
    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}        long savedDay = Math.floorDiv(savedState.gameTime(), 24_000L) + calendarDayOffset;
        double savedSeasonal = calendar.seasonalTemperatureOffset(savedDay)
            + calendar.seasonalPhaseTemperatureOffset(savedDay);
        double savedDaily = 5.0 * Math.cos(2.0 * Math.PI
            * (Math.floorMod(savedState.gameTime(), 24_000L) - 15_000.0) / 24_000.0);
        this.inversionStrength = savedState.pressureHpa() >= 1018.0
            && savedState.windSpeedKmh() <= 14.0 ? 0.5 : 0.0;
        double savedInversionCooling = inversionStrength
            * (savedState.relativeHumidity() >= 0.82 ? 2.8 : 1.2);
        this.airMassTemperatureInfluence = savedState.temperatureCelsius()
            - (9.0 + savedSeasonal + savedDaily - savedState.cloudiness() * 1.4
            - (savedState.relativeHumidity() > 0.85 ? 1.0 : 0.0) - savedInversionCooling);
        this.windDirection = savedState.windDirection();
    }

    /** Advances one simulation interval; called every 200 server ticks. */
    public WeatherState update(long gameTime) {
        updateCount++;
        Random random = new Random(worldSeed ^ 0x41544D4F535048L ^ (updateCount * RANDOM_STEP));
        double noise = random.nextDouble() - 0.5;
        double synopticWave = Math.sin(updateCount / 55.0) + 0.32 * Math.sin(updateCount / 19.0);
        double previousWave = Math.sin((updateCount - 1) / 55.0) + 0.32 * Math.sin((updateCount - 1) / 19.0);
        double waveTrend = synopticWave - previousWave;
        double pressureTarget = clamp(1013.0 - synopticWave * 8.5 + noise * 1.8, 985.0, 1040.0);
        double pressureGap = pressureTarget - pressureHpa;
        pressureHpa = approach(pressureHpa, pressureTarget, UPDATE_STEP_HPA);

        WeatherState.AirMass airMass = classifyAirMass(updateCount, worldSeed);
        // The named air mass is a category; its physical influence blends continuously
        // across boundaries so a front does not cause an artificial temperature jump.
        double airMassBelt = airMassBelt(updateCount, worldSeed);
        double previousAirMassBelt = airMassBelt(updateCount - 1, worldSeed);
        double airMassTrend = airMassBelt - previousAirMassBelt;
        double airMassHumidity = 0.02 + airMassBelt * 0.12;
        double humidityTarget = clamp(0.57 + (1013.0 - pressureHpa) * 0.014
            + airMassHumidity + noise * 0.12, 0.20, 0.99);
        humidity = approach(humidity, humidityTarget, UPDATE_STEP_FRACTION);
        double cloudTarget = clamp(0.42 + (1013.0 - pressureHpa) * 0.035 + (humidity - 0.50) * 0.72, 0.0, 1.0);
        cloudiness = approach(cloudiness, cloudTarget, UPDATE_STEP_FRACTION);

        long day = Math.floorDiv(gameTime, 24_000L);
        long timeOfDay = Math.floorMod(gameTime, 24_000L);
        double seasonalCycle = calendar.seasonalTemperatureOffset(day + calendarDayOffset);
        double dailyCycle = 5.0 * Math.cos(2.0 * Math.PI * (timeOfDay - 15_000.0) / 24_000.0);
        double windTarget = clamp(4.0 + Math.max(0.0, 1013.0 - pressureHpa) * 0.75
            + Math.abs(pressureGap) * 0.45, 0.0, 95.0);
        windSpeedKmh = approach(windSpeedKmh, windTarget, 0.35);
        if (random.nextDouble() < 0.22) windDirection = windDirection.rotate(random.nextBoolean() ? 1 : -1);
        double gust = Math.min(140.0, windSpeedKmh + 2.0 + random.nextDouble() * 8.0);
        double airMassTemperatureTarget = airMassBelt * 10.0;
        airMassTemperatureInfluence = approach(airMassTemperatureInfluence, airMassTemperatureTarget, 0.35);
        double temperature = 9.0 + seasonalCycle + dailyCycle + airMassTemperatureInfluence
            - cloudiness * 1.4 - (humidity > 0.85 ? 1.0 : 0.0);

        WeatherState.PressureSystem pressureSystem = pressureHpa <= 1007.0
            ? WeatherState.PressureSystem.LOW
            : pressureHpa >= 1019.0 ? WeatherState.PressureSystem.HIGH
            : WeatherState.PressureSystem.NEUTRAL;
        WeatherState.FrontType frontType = classifyFront(airMassTrend, waveTrend, pressureSystem, cloudiness);

        WeatherState.Precipitation precipitation = WeatherState.Precipitation.NONE;
        double intensity = 0.0;
        if (cloudiness >= 0.72 && humidity >= 0.78) {
            intensity = clamp((cloudiness - 0.68) * 1.8 + (humidity - 0.72) * 1.4, 0.0, 1.0);
            if (temperature <= 1.5) {
                precipitation = temperature >= -2.5 && windSpeedKmh >= 12.0
                    ? WeatherState.Precipitation.GRAUPEL : WeatherState.Precipitation.SNOW;
            } else {
                precipitation = WeatherState.Precipitation.RAIN;
                if (temperature >= 18.0 && humidity >= 0.88 && cloudiness >= 0.90
                    && windSpeedKmh >= 22.0 && intensity >= 0.55
                    && random.nextDouble() < 0.18) {
                    precipitation = WeatherState.Precipitation.HAIL;
                    intensity = Math.max(0.55, intensity);
                }
            }
        }
        // Front passages enhance lift and moisture convergence gradually.
        if (frontType != WeatherState.FrontType.NONE && precipitation != WeatherState.Precipitation.NONE) {
            intensity = clamp(intensity + 0.08, 0.0, 1.0);
        }
        latest = new WeatherState(gameTime, pressureHpa, cloudiness, humidity, temperature,
            windSpeedKmh, gust, windDirection, pressureSystem, frontType, airMass, precipitation, intensity);
        return latest;
    }

    private static double airMassBelt(long updateCount, long seed) {
        double phaseOffset = new Random(seed ^ 0x4149524D415353L).nextDouble() * Math.PI * 2.0;
        return Math.sin(updateCount / 210.0 + phaseOffset);
    }

    private static WeatherState.AirMass classifyAirMass(long updateCount, long seed) {
        double belt = airMassBelt(updateCount, seed);
        if (belt < -0.58) return WeatherState.AirMass.ARCTIC;
        if (belt < -0.08) return WeatherState.AirMass.POLAR;
        if (belt < 0.55) return WeatherState.AirMass.TEMPERATE;
        return WeatherState.AirMass.SUBTROPICAL;
    }

    private static WeatherState.FrontType classifyFront(double airMassTrend, double waveTrend,
            WeatherState.PressureSystem system, double cloudiness) {
        if (system == WeatherState.PressureSystem.LOW && cloudiness >= 0.82
            && Math.abs(airMassTrend) < 0.0015 && Math.abs(waveTrend) < 0.012) {
            return WeatherState.FrontType.OCCLUDED;
        }
        // A warming air-mass advection signals a warm front; cooling advection a cold front.
        if (airMassTrend > 0.0015) return WeatherState.FrontType.WARM;
        if (airMassTrend < -0.0015) return WeatherState.FrontType.COLD;
        return WeatherState.FrontType.NONE;
    }

    public void configureCalendar(int daysPerYear, long calendarDayOffset) {
        this.calendar = new SeasonCalendar(daysPerYear);
        this.daysPerYear = daysPerYear;
        this.calendarDayOffset = calendarDayOffset;
    }

    public WeatherState current() { return latest; }
    public long updateCount() { return updateCount; }
    public boolean shouldLogStatus() {
        long currentDay = Math.floorDiv(latest.gameTime(), 24_000L);
        if (currentDay == lastLoggedUpdate) return false;
        lastLoggedUpdate = currentDay;
        return true;
    }
    private static double approach(double current, double target, double maximumStep) {
        return current + clamp(target - current, -maximumStep, maximumStep);
    }
    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
