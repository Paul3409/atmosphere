package de.paul3409.atmosphere;

import de.paul3409.atmosphere.core.AtmosphereRuntime;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(Atmosphere.MOD_ID)
public final class Atmosphere {
    public static final String MOD_ID = "atmosphere";
    public static final String MOD_VERSION = "1.1.3-alpha";
    public static final Logger LOGGER = LoggerFactory.getLogger("Atmosphere");

    public Atmosphere() {
        LOGGER.info("Atmosphere {} starting. Camera-correct world-anchored clouds and local cloud controls are enabled.", MOD_VERSION);
        AtmosphereRuntime.initialize();
    }
}
