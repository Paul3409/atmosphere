package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.WeatherState;

/** Last authoritative snapshot received from the integrated server. */
public final class ClientWeatherData {
    private static WeatherState latest;
    private ClientWeatherData() {}
    public static void accept(WeatherState state) { latest = state; }
    public static WeatherState latest() { return latest; }
}
