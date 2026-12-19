package de.paul3409.atmosphere;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server-authoritative weather snapshot sent to the local client for the HUD screens. */
public record WeatherSyncPayload(long gameTime, double pressure, double clouds, double humidity,
        double temperature, double wind, double gust, int controlMode, int direction, int pressureSystem,
        int front, int airMass, int precipitation, double intensity, double dailyMinimum, double dailyMaximum, long updateSequence, int[] radarEcho) implements CustomPacketPayload {
    public static final Type<WeatherSyncPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(Atmosphere.MOD_ID, "weather_sync"));

    public static final StreamCodec<ByteBuf, WeatherSyncPayload> STREAM_CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeLong(p.gameTime);
            buf.writeDouble(p.pressure);
            buf.writeDouble(p.clouds);
            buf.writeDouble(p.humidity);
            buf.writeDouble(p.temperature);
            buf.writeDouble(p.wind);
            buf.writeDouble(p.gust);
            buf.writeInt(p.controlMode);
            buf.writeInt(p.direction);
            buf.writeInt(p.pressureSystem);
            buf.writeInt(p.front);
            buf.writeInt(p.airMass);
            buf.writeInt(p.precipitation);
            buf.writeDouble(p.intensity);
            buf.writeDouble(p.dailyMinimum);
            buf.writeDouble(p.dailyMaximum);
            buf.writeLong(p.updateSequence);
            for (int echo : p.radarEcho) buf.writeInt(echo);
        },
        buf -> new WeatherSyncPayload(buf.readLong(), buf.readDouble(), buf.readDouble(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readInt(),
            buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readLong(), readRadarEcho(buf))
    );

    private static int[] readRadarEcho(ByteBuf buf) {
        int[] echo = new int[WeatherRadarModel.CELL_COUNT];
        for (int i = 0; i < echo.length; i++) echo[i] = Math.max(0, Math.min(1000, buf.readInt()));
        return echo;
    }

    public static WeatherSyncPayload from(WeatherState s, int controlMode, double dailyMinimum,
            double dailyMaximum, long worldSeed, long updateSequence) {
        return new WeatherSyncPayload(s.gameTime(), s.pressureHpa(), s.cloudiness(),
            s.relativeHumidity(), s.temperatureCelsius(), s.windSpeedKmh(), s.windGustKmh(), controlMode,
            s.windDirection().ordinal(), s.pressureSystem().ordinal(), s.frontType().ordinal(),
            s.airMass().ordinal(), s.precipitation().ordinal(), s.precipitationIntensity(), dailyMinimum, dailyMaximum, updateSequence, WeatherRadarModel.generate(s, worldSeed, updateSequence));
    }

    public WeatherState toState() {
        return new WeatherState(gameTime, pressure, clouds, humidity, temperature, wind, gust,
            WeatherState.WindDirection.values()[safe(direction, WeatherState.WindDirection.values().length)],
            WeatherState.PressureSystem.values()[safe(pressureSystem, WeatherState.PressureSystem.values().length)],
            WeatherState.FrontType.values()[safe(front, WeatherState.FrontType.values().length)],
            WeatherState.AirMass.values()[safe(airMass, WeatherState.AirMass.values().length)],
            WeatherState.Precipitation.values()[safe(precipitation, WeatherState.Precipitation.values().length)],
            intensity);
    }

    private static int safe(int value, int length) {
        return Math.max(0, Math.min(length - 1, value));
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
