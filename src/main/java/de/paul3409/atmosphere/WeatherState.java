package de.paul3409.atmosphere;

/** Immutable meteorological snapshot shared by simulation, rendering and UI. */
public record WeatherState(
    long gameTime,
    double pressureHpa,
    double cloudiness,
    double relativeHumidity,
    double temperatureCelsius,
    double windSpeedKmh,
    double windGustKmh,
    WindDirection windDirection,
    PressureSystem pressureSystem,
    FrontType frontType,
    AirMass airMass,
    Precipitation precipitation,
    double precipitationIntensity
) {
    public enum Precipitation { NONE, RAIN, SNOW, GRAUPEL, HAIL }
    public enum PressureSystem { HIGH, NEUTRAL, LOW }
    public enum FrontType { NONE, WARM, COLD, OCCLUDED }
    public enum AirMass { ARCTIC, POLAR, TEMPERATE, SUBTROPICAL }
    public enum GustCategory { NORMAL, STRONG, STORM_FORCE, HURRICANE_FORCE }

    /** Wind chill below 10 °C; humid-heat approximation above 27 °C. */
    public double feelsLikeCelsius() {
        double temperature = temperatureCelsius;
        double wind = windSpeedKmh;
        if (temperature <= 10.0 && wind >= 4.8) {
            double windPower = Math.pow(wind, 0.16);
            double chill = 13.12 + 0.6215 * temperature - 11.37 * windPower
                + 0.3965 * temperature * windPower;
            return Math.min(temperature, chill);
        }
        if (temperature >= 27.0) {
            double humidity = relativeHumidity * 100.0;
            double vaporPressure = humidity / 100.0 * 6.105
                * Math.exp(17.27 * temperature / (237.7 + temperature));
            return temperature + (0.33 * vaporPressure - 0.70 * (wind / 3.6) - 4.0) / 1.8;
        }
        return temperature;
    }

    /** Severity is based on gusts, never on sustained wind speed. */
    public GustCategory gustCategory() {
        if (windGustKmh >= 118.0) return GustCategory.HURRICANE_FORCE;
        if (windGustKmh >= 90.0) return GustCategory.STORM_FORCE;
        if (windGustKmh >= 60.0) return GustCategory.STRONG;
        return GustCategory.NORMAL;
    }

    /** Eight-point compass rose with Minecraft world-axis vectors. */
    public enum WindDirection {
        NORTH(0.0, -1.0), NORTH_EAST(Math.sqrt(0.5), -Math.sqrt(0.5)),
        EAST(1.0, 0.0), SOUTH_EAST(Math.sqrt(0.5), Math.sqrt(0.5)),
        SOUTH(0.0, 1.0), SOUTH_WEST(-Math.sqrt(0.5), Math.sqrt(0.5)),
        WEST(-1.0, 0.0), NORTH_WEST(-Math.sqrt(0.5), -Math.sqrt(0.5));

        private final double x;
        private final double z;
        WindDirection(double x, double z) { this.x = x; this.z = z; }
        public double x() { return x; }
        public double z() { return z; }
        public WindDirection rotate(int steps) {
            WindDirection[] directions = values();
            return directions[Math.floorMod(ordinal() + steps, directions.length)];
        }
    }
}
