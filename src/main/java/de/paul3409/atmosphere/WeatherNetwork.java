package de.paul3409.atmosphere;

import de.paul3409.atmosphere.client.ClientWeatherData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Weather snapshot synchronization and local-world control requests. */
public final class WeatherNetwork {
    private WeatherNetwork() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(WeatherNetwork::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(WeatherControlPayload.TYPE, WeatherControlPayload.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(
                () -> Atmosphere.applyWeatherControl(context.player(), payload.mode())));
        event.registrar("1").playToClient(WeatherSyncPayload.TYPE, WeatherSyncPayload.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(
                () -> ClientWeatherData.accept(payload.toState(), payload.controlMode(), payload.dailyMinimum(), payload.dailyMaximum(), payload.updateSequence(), payload.radarEcho())));
    }

    public static void send(net.minecraft.server.level.ServerPlayer player, WeatherState state,
            double dailyMinimum, double dailyMaximum, long updateSequence) {
        PacketDistributor.sendToPlayer(player, WeatherSyncPayload.from(state, Atmosphere.controlMode(),
            dailyMinimum, dailyMaximum, player.serverLevel().getSeed(), updateSequence));
    }
}
