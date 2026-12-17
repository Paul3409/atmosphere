package de.paul3409.atmosphere.network;

import de.paul3409.atmosphere.Atmosphere;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid=Atmosphere.MOD_ID,bus=EventBusSubscriber.Bus.MOD)
public final class AtmosphereNetwork {
    private AtmosphereNetwork(){}
    @SubscribeEvent public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(AtmosphereWeatherPayload.TYPE,AtmosphereWeatherPayload.STREAM_CODEC,
                (payload,context)->context.enqueueWork(()->AtmosphereClientWeather.set(payload)));
    }
}
