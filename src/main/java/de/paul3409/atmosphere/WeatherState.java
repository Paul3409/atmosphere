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
