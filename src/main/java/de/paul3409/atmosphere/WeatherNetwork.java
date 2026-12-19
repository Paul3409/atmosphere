package de.paul3409.atmosphere;

import de.paul3409.atmosphere.client.ClientWeatherData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.event.RegisterClientPayloadHandlersEvent;

/** Minimal server-to-client sync for the single-player weather displays. */
public final class WeatherNetwork {
    private WeatherNetwork() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(WeatherNetwork::registerPayloads);
        modBus.addListener(WeatherNetwork::registerClientPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(WeatherSyncPayload.TYPE,
            WeatherSyncPayload.STREAM_CODEC, (payload, context) -> { });
    }

    private static void registerClientPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(WeatherSyncPayload.TYPE,
            (payload, context) -> ClientWeatherData.accept(payload.toState()));
    }

    public static void send(net.minecraft.server.level.ServerPlayer player, WeatherState state) {
        PacketDistributor.sendToPlayer(player, WeatherSyncPayload.from(state));
    }
}
