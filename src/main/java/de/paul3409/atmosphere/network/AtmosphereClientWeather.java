package de.paul3409.atmosphere.network;

public final class AtmosphereClientWeather {
    private static volatile AtmosphereWeatherPayload latest;
    private AtmosphereClientWeather(){}
    public static void set(AtmosphereWeatherPayload payload){latest=payload;}
    public static AtmosphereWeatherPayload get(){return latest;}
    public static void clear(){latest=null;}
}
