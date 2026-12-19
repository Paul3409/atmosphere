package de.paul3409.atmosphere.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Local atmospheric sample with independent wind layers and lift diagnostics. */
public record AtmosphereWeatherPayload(
        double pressure, double humidity,
        double windX, double windZ,
        double windMidX, double windMidZ,
        double windHighX, double windHighZ,
        double pressureTendency, double cloudCover, double precipitationPotential,
        double airTemperature, double feelsLike, double frontStrength,
        double verticalLift, double cloudGrowth, double stormEnergy, double orographicLift,
        String front, String weather, String cloudType) implements CustomPacketPayload {

    public static final Type<AtmosphereWeatherPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("atmosphere", "weather_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AtmosphereWeatherPayload> STREAM_CODEC =
            StreamCodec.of((buf, value) -> {
                buf.writeDouble(value.pressure()); buf.writeDouble(value.humidity());
                buf.writeDouble(value.windX()); buf.writeDouble(value.windZ());
                buf.writeDouble(value.windMidX()); buf.writeDouble(value.windMidZ());
                buf.writeDouble(value.windHighX()); buf.writeDouble(value.windHighZ());
                buf.writeDouble(value.pressureTendency()); buf.writeDouble(value.cloudCover());
                buf.writeDouble(value.precipitationPotential());
                buf.writeDouble(value.airTemperature()); buf.writeDouble(value.feelsLike());
                buf.writeDouble(value.frontStrength()); buf.writeDouble(value.verticalLift());
                buf.writeDouble(value.cloudGrowth()); buf.writeDouble(value.stormEnergy());
                buf.writeDouble(value.orographicLift());
                buf.writeUtf(value.front(), 64); buf.writeUtf(value.weather(), 64);
                buf.writeUtf(value.cloudType(), 64);
            }, buf -> new AtmosphereWeatherPayload(
                    buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readUtf(64), buf.readUtf(64), buf.readUtf(64)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
