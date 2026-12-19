package de.paul3409.atmosphere;

import net.minecraftforge.fml.common.Mod;

/**
 * Atmosphere entry point. Client-only handlers are isolated in the client package
 * and loaded through Forge's sided event subscribers.
 */
@Mod(Atmosphere.MOD_ID)
public final class Atmosphere {
    public static final String MOD_ID = "atmosphere";

    public Atmosphere() {
        // All event listeners are registered with @Mod.EventBusSubscriber.
    }
}
