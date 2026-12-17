package de.paul3409.atmosphere.core;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Persistent, world-wide Atmosphere state stored on the Overworld. */
public final class AtmosphereWorldData extends SavedData {
    public static final String DATA_NAME = "atmosphere_world";
    public static final int DEFAULT_SEASON_LENGTH_DAYS = 30;
    public static final SavedData.Factory<AtmosphereWorldData> FACTORY =
            new SavedData.Factory<>(AtmosphereWorldData::new, AtmosphereWorldData::load, null);

    private long simulationTicks;
    private int seasonLengthDays = DEFAULT_SEASON_LENGTH_DAYS;
    private String weatherState = "CLEAR";

    public static AtmosphereWorldData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public static AtmosphereWorldData load(CompoundTag tag, HolderLookup.Provider registries) {
        AtmosphereWorldData data = new AtmosphereWorldData();
        data.simulationTicks = Math.max(0L, tag.getLong("simulationTicks"));
        data.seasonLengthDays = Math.max(1, tag.getInt("seasonLengthDays"));
        String savedWeather = tag.getString("weatherState");
        data.weatherState = savedWeather.isBlank() ? "CLEAR" : savedWeather;
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("simulationTicks", simulationTicks);
        tag.putInt("seasonLengthDays", seasonLengthDays);
        tag.putString("weatherState", weatherState);
        return tag;
    }

    /** Advance only while the world is open. */
    public void tick() {
        simulationTicks++;
        if (simulationTicks % 20L == 0L) setDirty();
    }

    public long getSimulationTicks() {
        return simulationTicks;
    }

    public int getSeasonLengthDays() {
        return seasonLengthDays;
    }

    public String getWeatherState() {
        return weatherState;
    }
}
