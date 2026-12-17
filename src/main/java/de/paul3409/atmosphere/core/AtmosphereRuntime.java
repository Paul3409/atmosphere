package de.paul3409.atmosphere.core;

/** Central bootstrap point for the independent Atmosphere systems. */
public final class AtmosphereRuntime {
    private static boolean initialized;

    private AtmosphereRuntime() {
    }

    public static synchronized void initialize() {
        if (initialized) return;
        initialized = true;
    }
}
