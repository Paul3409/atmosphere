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
    private int controlMode = -1;
    private int daysPerYear = SeasonCalendar.DEFAULT_DAYS_PER_YEAR;
    private long calendarDayOffset;
    private long extremaDay = Long.MIN_VALUE;
    private double dailyMinimum = Double.POSITIVE_INFINITY;
    private double dailyMaximum = Double.NEGATIVE_INFINITY;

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
        int savedMode = tag.contains("controlMode") ? tag.getInt("controlMode") : -1;
        data.controlMode = savedMode >= -1 && savedMode <= 4 ? savedMode : -1;
        int savedYearLength = tag.contains("daysPerYear") ? tag.getInt("daysPerYear") : SeasonCalendar.DEFAULT_DAYS_PER_YEAR;
        data.daysPerYear = SeasonCalendar.isValidYearLength(savedYearLength)
            ? savedYearLength : SeasonCalendar.DEFAULT_DAYS_PER_YEAR;
        data.calendarDayOffset = tag.getLong("calendarDayOffset");
        data.extremaDay = tag.contains("extremaDay") ? tag.getLong("extremaDay") : Long.MIN_VALUE;
        data.dailyMinimum = tag.contains("dailyMinimum") ? tag.getDouble("dailyMinimum") : Double.POSITIVE_INFINITY;
        data.dailyMaximum = tag.contains("dailyMaximum") ? tag.getDouble("dailyMaximum") : Double.NEGATIVE_INFINITY;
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
        tag.putInt("controlMode", controlMode);
        tag.putInt("daysPerYear", daysPerYear);
        tag.putLong("calendarDayOffset", calendarDayOffset);
        tag.putLong("extremaDay", extremaDay);
        if (Double.isFinite(dailyMinimum)) tag.putDouble("dailyMinimum", dailyMinimum);
        if (Double.isFinite(dailyMaximum)) tag.putDouble("dailyMaximum", dailyMaximum);
        return tag;
    }

    public WeatherState state() { return state; }
    public long updateCount() { return updateCount; }
    public int controlMode() { return controlMode; }
    public void setControlMode(int mode) {
        if (mode < -1 || mode > 4) throw new IllegalArgumentException("Invalid weather mode: " + mode);
        if (controlMode != mode) { controlMode = mode; setDirty(); }
    }
    public double dailyMinimum() { return Double.isFinite(dailyMinimum) ? dailyMinimum : state.temperatureCelsius(); }
    public double dailyMaximum() { return Double.isFinite(dailyMaximum) ? dailyMaximum : state.temperatureCelsius(); }
    public void updateDailyExtremes(WeatherState current) {
        long day = Math.floorDiv(current.gameTime(), 24000L);
        if (day != extremaDay) {
            extremaDay = day;
            dailyMinimum = current.temperatureCelsius();
            dailyMaximum = current.temperatureCelsius();
            setDirty();
            return;
        }
        double low = Math.min(dailyMinimum, current.temperatureCelsius());
        double high = Math.max(dailyMaximum, current.temperatureCelsius());
        if (low != dailyMinimum || high != dailyMaximum) {
            dailyMinimum = low; dailyMaximum = high; setDirty();
        }
    }
    public int daysPerYear() { return daysPerYear; }
    public long calendarDayOffset() { return calendarDayOffset; }

    /** Changes year length while preserving the current fractional position in the season year. */
    public void setDaysPerYear(int newLength, long worldDay) {
        if (!SeasonCalendar.isValidYearLength(newLength))
            throw new IllegalArgumentException("Invalid season year length: " + newLength);
        if (newLength == daysPerYear) return;
        double yearProgress = (double) Math.floorMod(worldDay + calendarDayOffset, (long) daysPerYear) / daysPerYear;
        long newDayOfYear = Math.round(yearProgress * newLength);
        daysPerYear = newLength;
        calendarDayOffset = newDayOfYear - worldDay;
        setDirty();
    }

    public void setState(WeatherState state, long updateCount) {
        this.state = state;
        this.updateCount = updateCount;
        setDirty();
    }
}
