package de.paul3409.atmosphere;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client-to-server request to change the local world's weather control preset. */
public record WeatherControlPayload(int mode) implements CustomPacketPayload {
    public static final Type<WeatherControlPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(Atmosphere.MOD_ID, "weather_control"));
    public static final StreamCodec<ByteBuf, WeatherControlPayload> STREAM_CODEC =
        StreamCodec.of((buf, value) -> buf.writeInt(value.mode), buf -> new WeatherControlPayload(buf.readInt()));

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}