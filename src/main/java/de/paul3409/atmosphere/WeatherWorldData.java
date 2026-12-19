package de.paul3409.atmosphere;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

/** Persistent weather snapshot stored in the Overworld save. */
public final class WeatherWorldData extends SavedData {
    private static final String DATA_NAME = "atmosphere_weather";
    private WeatherState state = new WeatherState(0L, 1013.0, 0.35, 0.55, 10.0, 5.0, 9.0,
        WeatherState.WindDirection.WEST, WeatherState.PressureSystem.NEUTRAL,
        WeatherState.FrontType.NONE, WeatherState.AirMass.TEMPERATE, WeatherState.Precipitation.NONE, 0.0);
    private long updateCount;

    public static WeatherWorldData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
            new Factory<>(WeatherWorldData::new, WeatherWorldData::load, DataFixTypes.LEVEL),
            DATA_NAME);
    }

    private static WeatherWorldData load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        WeatherWorldData data = new WeatherWorldData();
        WeatherState.Precipitation precipitation = WeatherState.Precipitation.NONE;
        try { precipitation = WeatherState.Precipitation.valueOf(tag.getString("precipitation")); }
        catch (IllegalArgumentException ignored) { }
        WeatherState.WindDirection direction = WeatherState.WindDirection.WEST;
        try {
            if (tag.contains("windDirection"))
                direction = WeatherState.WindDirection.valueOf(tag.getString("windDirection"));
        } catch (IllegalArgumentException ignored) { }
        WeatherState.PressureSystem pressureSystem = WeatherState.PressureSystem.NEUTRAL;
        try {
            if (tag.contains("pressureSystem"))
                pressureSystem = WeatherState.PressureSystem.valueOf(tag.getString("pressureSystem"));
        } catch (IllegalArgumentException ignored) { }
        WeatherState.FrontType frontType = WeatherState.FrontType.NONE;
        try {
            if (tag.contains("frontType"))
                frontType = WeatherState.FrontType.valueOf(tag.getString("frontType"));
        } catch (IllegalArgumentException ignored) { }

        WeatherState.AirMass airMass = WeatherState.AirMass.TEMPERATE;
        try {
            if (tag.contains("airMass")) airMass = WeatherState.AirMass.valueOf(tag.getString("airMass"));
        } catch (IllegalArgumentException ignored) { }

        data.state = new WeatherState(tag.getLong("gameTime"), tag.getDouble("pressure"),
            tag.getDouble("cloudiness"), tag.getDouble("humidity"), tag.getDouble("temperature"),
            tag.getDouble("windSpeed"), tag.getDouble("windGust"), direction, pressureSystem,
            frontType, airMass, precipitation, tag.getDouble("precipitationIntensity"));
        data.updateCount = Math.max(0L, tag.getLong("updateCount"));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        tag.putLong("gameTime", state.gameTime());
        tag.putDouble("pressure", state.pressureHpa());
        tag.putDouble("cloudiness", state.cloudiness());
        tag.putDouble("humidity", state.relativeHumidity());
        tag.putDouble("temperature", state.temperatureCelsius());
        tag.putDouble("windSpeed", state.windSpeedKmh());
        tag.putDouble("windGust", state.windGustKmh());
        tag.putString("windDirection", state.windDirection().name());
        tag.putString("pressureSystem", state.pressureSystem().name());
        tag.putString("frontType", state.frontType().name());
        tag.putString("airMass", state.airMass().name());
        tag.putString("precipitation", state.precipitation().name());
        tag.putDouble("precipitationIntensity", state.precipitationIntensity());
        tag.putLong("updateCount", updateCount);
        return tag;
    }

    public WeatherState state() { return state; }
    public long updateCount() { return updateCount; }
    public void setState(WeatherState state, long updateCount) {
        this.state = state;
        this.updateCount = updateCount;
        setDirty();
    }
}
