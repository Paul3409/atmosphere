package de.paul3409.atmosphere.core;

/** Central bootstrap point. Systems are registered here as development progresses. */
public final class AtmosphereRuntime {
    private static boolean initialized;
    private AtmosphereRuntime() { }

    public static synchronized void initialize() {
        if (initialized) return;
        // Alpha 0.1.0 intentionally contains only the stable project foundation.
        initialized = true;
    }
}
