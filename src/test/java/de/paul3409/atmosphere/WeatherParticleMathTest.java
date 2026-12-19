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

    @Test
    void compassWindDriftsAlongCorrectAxes() {
        double north = WeatherParticleMath.windDrift(36.0, WeatherState.WindDirection.NORTH.z());
        double east = WeatherParticleMath.windDrift(36.0, WeatherState.WindDirection.EAST.x());
        double south = WeatherParticleMath.windDrift(36.0, WeatherState.WindDirection.SOUTH.z());
        double west = WeatherParticleMath.windDrift(36.0, WeatherState.WindDirection.WEST.x());
        assertTrue(north < 0.0);
        assertTrue(east > 0.0);
        assertTrue(south > 0.0);
        assertTrue(west < 0.0);
        assertEquals(0.0, WeatherParticleMath.windDrift(36.0, WeatherState.WindDirection.NORTH.x()));
    }

    @Test
    void graupelAndHailFallFasterThanSnowAndRain() {
        double snow = WeatherParticleMath.fallSpeed(WeatherState.Precipitation.SNOW, 0.8);
        double rain = WeatherParticleMath.fallSpeed(WeatherState.Precipitation.RAIN, 0.8);
        double graupel = WeatherParticleMath.fallSpeed(WeatherState.Precipitation.GRAUPEL, 0.8);
        double hail = WeatherParticleMath.fallSpeed(WeatherState.Precipitation.HAIL, 0.8);
        assertTrue(snow < graupel);
        assertTrue(graupel < rain);
        assertTrue(rain < hail);
    }
}
