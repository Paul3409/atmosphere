package de.paul3409.atmosphere;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class WeatherParticleMathTest {
    @Test
    void particleDensityScalesWithIntensity() {
        assertEquals(1, WeatherParticleMath.particlesPerBurst(0.0));
        assertEquals(8, WeatherParticleMath.particlesPerBurst(1.0));
        assertEquals(8, WeatherParticleMath.particlesPerBurst(4.0));
        assertEquals(1, WeatherParticleMath.particlesPerBurst(-2.0));
    }

    @Test
    void windAndFallSpeedsAreBounded() {
        assertEquals(0.0, WeatherParticleMath.windDrift(-10.0));
        assertEquals(160.0 / 360.0, WeatherParticleMath.windDrift(500.0), 1.0e-9);
        assertTrue(WeatherParticleMath.fallSpeed(WeatherState.Precipitation.SNOW, 1.0)
            < WeatherParticleMath.fallSpeed(WeatherState.Precipitation.RAIN, 1.0));
    }
}
