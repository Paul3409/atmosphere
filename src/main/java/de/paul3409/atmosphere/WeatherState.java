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
    Precipitation precipitation,
    double precipitationIntensity
) {
    public enum Precipitation { NONE, RAIN, SNOW }
}
