package de.paul3409.atmosphere;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class WeatherEngineTest {
    @Test
    void weatherValuesStayWithinModelBounds() {
        WeatherEngine engine = new WeatherEngine(123456789L);
        WeatherState state = engine.current();
        for (int i = 0; i < 2_000; i++) {
            state = engine.update(i * 200L);
            assertTrue(state.pressureHpa() >= 985.0 && state.pressureHpa() <= 1040.0);
            assertTrue(state.cloudiness() >= 0.0 && state.cloudiness() <= 1.0);
            assertTrue(state.relativeHumidity() >= 0.25 && state.relativeHumidity() <= 0.98);
            assertTrue(state.windSpeedKmh() >= 0.0 && state.windSpeedKmh() <= 95.0);
            assertTrue(state.windGustKmh() >= state.windSpeedKmh());
            assertNotNull(state.windDirection());
            assertNotNull(state.pressureSystem());
            assertNotNull(state.frontType());
            assertNotNull(state.airMass());
            assertTrue(state.precipitationIntensity() >= 0.0 && state.precipitationIntensity() <= 1.0);
        }
    }

    @Test
    void sameSeedProducesRepeatableWeather() {
        WeatherEngine first = new WeatherEngine(42L);
        WeatherEngine second = new WeatherEngine(42L);
        for (int i = 0; i < 100; i++) assertEquals(first.update(i * 200L), second.update(i * 200L));
    }

    @Test
    void restoredEngineContinuesSameWeatherSequence() {
        WeatherEngine uninterrupted = new WeatherEngine(77L);
        WeatherState saved = null;
        for (int i = 0; i < 80; i++) saved = uninterrupted.update(i * 200L);
        WeatherEngine restored = new WeatherEngine(77L, saved, uninterrupted.updateCount());
        for (int i = 80; i < 160; i++) assertEquals(uninterrupted.update(i * 200L), restored.update(i * 200L));
    }

    @Test
    void simulationProducesAllFourAirMassTypes() {
        WeatherEngine engine = new WeatherEngine(987654321L);
        java.util.Set<WeatherState.AirMass> observed = new java.util.HashSet<>();
        for (int i = 0; i < 12_000; i++) observed.add(engine.update(i * 200L).airMass());
        assertEquals(java.util.EnumSet.allOf(WeatherState.AirMass.class), observed);
    }

    @Test
    void sameSeedProducesSameAirMassSequence() {
        WeatherEngine a = new WeatherEngine(555L);
        WeatherEngine b = new WeatherEngine(555L);
        for (int i = 0; i < 500; i++)
            assertEquals(a.update(i * 200L).airMass(), b.update(i * 200L).airMass());
    }

    @Test
    void gustWarningsUseGustSpeedThresholds() {
        WeatherState base = new WeatherState(0, 1013, 0.4, 0.5, 15, 20, 89.9,
            WeatherState.WindDirection.WEST, WeatherState.PressureSystem.NEUTRAL,
            WeatherState.FrontType.NONE, WeatherState.AirMass.TEMPERATE,
            WeatherState.Precipitation.NONE, 0);
        assertEquals(WeatherState.GustCategory.STRONG, base.gustCategory());
        assertEquals(WeatherState.GustCategory.STORM_FORCE, withGust(base, 90).gustCategory());
        assertEquals(WeatherState.GustCategory.HURRICANE_FORCE, withGust(base, 118).gustCategory());
        assertEquals(WeatherState.GustCategory.NORMAL, withGust(base, 59.9).gustCategory());
    }

    @Test
    void feelsLikeTemperatureAccountsForWindChill() {
        WeatherState cold = new WeatherState(0, 1013, 0.4, 0.5, 0, 30, 40,
            WeatherState.WindDirection.WEST, WeatherState.PressureSystem.NEUTRAL,
            WeatherState.FrontType.NONE, WeatherState.AirMass.POLAR,
            WeatherState.Precipitation.NONE, 0);
        assertTrue(cold.feelsLikeCelsius() < cold.temperatureCelsius());
    }

    private static WeatherState withGust(WeatherState state, double gust) {
        return new WeatherState(state.gameTime(), state.pressureHpa(), state.cloudiness(),
            state.relativeHumidity(), state.temperatureCelsius(), state.windSpeedKmh(), gust,
            state.windDirection(), state.pressureSystem(), state.frontType(), state.airMass(),
            state.precipitation(), state.precipitationIntensity());
    }


    @Test
    void airMassAdvectionChangesTemperatureSmoothly() {
        WeatherEngine engine = new WeatherEngine(24680L);
        double previousTemperature = engine.current().temperatureCelsius();
        double largestStep = 0.0;
        for (int i = 0; i < 2_000; i++) {
            WeatherState state = engine.update(i * 200L);
            largestStep = Math.max(largestStep,
                Math.abs(state.temperatureCelsius() - previousTemperature));
            previousTemperature = state.temperatureCelsius();
        }
        assertTrue(largestStep < 2.0,
            "continuous air-mass influence should avoid abrupt temperature jumps; largest step was " + largestStep);
    }

    @Test
    void frontDirectionTracksAirMassAdvection() {
        WeatherEngine engine = new WeatherEngine(86420L);
        boolean sawWarm = false;
        boolean sawCold = false;
        for (int i = 0; i < 4_000; i++) {
            WeatherState state = engine.update(i * 200L);
            sawWarm |= state.frontType() == WeatherState.FrontType.WARM;
            sawCold |= state.frontType() == WeatherState.FrontType.COLD;
        }
        assertTrue(sawWarm, "warming air-mass advection should produce warm fronts");
        assertTrue(sawCold, "cooling air-mass advection should produce cold fronts");
    }

    @Test
    void engineAlwaysProvidesSnapshot() {
        WeatherEngine engine = new WeatherEngine(7L);
        assertNotNull(engine.current());
        assertNotNull(engine.update(24_000L).precipitation());
    }

    @Test
    void windDirectionChangesOnlyByOneCompassStepAtATime() {
        WeatherEngine engine = new WeatherEngine(123L);
        WeatherState.WindDirection previous = engine.current().windDirection();
        for (int i = 0; i < 500; i++) {
            WeatherState.WindDirection current = engine.update(i * 200L).windDirection();
            int difference = Math.floorMod(current.ordinal() - previous.ordinal(), 8);
            assertTrue(difference == 0 || difference == 1 || difference == 7);
            previous = current;
        }
    }

    @Test
    void pressureSystemsAndFrontsAreProducedBySimulation() {
        WeatherEngine engine = new WeatherEngine(314159L);
        boolean sawHigh = false, sawLow = false, sawFront = false;
        for (int i = 0; i < 4_000; i++) {
            WeatherState state = engine.update(i * 200L);
            sawHigh |= state.pressureSystem() == WeatherState.PressureSystem.HIGH;
            sawLow |= state.pressureSystem() == WeatherState.PressureSystem.LOW;
            sawFront |= state.frontType() != WeatherState.FrontType.NONE;
        }
        assertTrue(sawHigh, "simulation should produce high-pressure phases");
        assertTrue(sawLow, "simulation should produce low-pressure phases");
        assertTrue(sawFront, "simulation should produce frontal phases");
    }
}
