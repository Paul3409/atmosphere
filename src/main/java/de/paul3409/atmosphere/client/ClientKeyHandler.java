package de.paul3409.atmosphere.client;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Handles gameplay-bus client ticks separately from mod-bus key registration. */
public final class ClientKeyHandler {
    @SubscribeEvent
    public void onClientTick(ClientTickEvent.Post event) {
        ClientKeys.handleKeyClicks();
    }
}
