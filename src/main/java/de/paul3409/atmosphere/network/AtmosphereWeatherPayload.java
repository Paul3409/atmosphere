package de.paul3409.atmosphere.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record AtmosphereWeatherPayload(double pressure,double humidity,double windX,double windZ,
        double airTemperature,double feelsLike,double frontStrength,String front,String weather) implements CustomPacketPayload {
    public static final Type<AtmosphereWeatherPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("atmosphere","weather_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf,AtmosphereWeatherPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.DOUBLE,AtmosphereWeatherPayload::pressure,
                    ByteBufCodecs.DOUBLE,AtmosphereWeatherPayload::humidity,
                    ByteBufCodecs.DOUBLE,AtmosphereWeatherPayload::windX,
                    ByteBufCodecs.DOUBLE,AtmosphereWeatherPayload::windZ,
                    ByteBufCodecs.DOUBLE,AtmosphereWeatherPayload::airTemperature,
                    ByteBufCodecs.DOUBLE,AtmosphereWeatherPayload::feelsLike,
                    ByteBufCodecs.DOUBLE,AtmosphereWeatherPayload::frontStrength,
                    ByteBufCodecs.STRING_UTF8,AtmosphereWeatherPayload::front,
                    ByteBufCodecs.STRING_UTF8,AtmosphereWeatherPayload::weather,AtmosphereWeatherPayload::new);
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
