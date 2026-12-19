package de.paul3409.atmosphere;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class WeatherRadarModelTest {
    private WeatherState rainyState(long gameTime) {
        return new WeatherState(gameTime, 995.0, 0.96, 0.94, 12.0, 32.0, 48.0,
            WeatherState.WindDirection.SOUTH_WEST, WeatherState.PressureSystem.LOW,
            WeatherState.FrontType.COLD, WeatherState.AirMass.POLAR,
            WeatherState.Precipitation.RAIN, 0.85);
    }

    @Test
    void radarFieldHasExpectedDimensionsAndBoundedValues() {
        int[] field = WeatherRadarModel.generate(rainyState(0), 1234L, 10L);
        assertEquals(WeatherRadarModel.CELL_COUNT, field.length);
        for (int echo : field) assertTrue(echo >= 0 && echo <= 1000);
        assertTrue(java.util.Arrays.stream(field).anyMatch(value -> value > 0));
    }

    @Test
    void movingCellsAreDeterministicAndChangeWithSimulationTime() {
        int[] first = WeatherRadarModel.generate(rainyState(0), 1234L, 10L);
        int[] repeat = WeatherRadarModel.generate(rainyState(0), 1234L, 10L);
        int[] later = WeatherRadarModel.generate(rainyState(0), 1234L, 45L);
        assertArrayEquals(first, repeat);
        assertFalse(java.util.Arrays.equals(first, later),
            "storm cells should move as the authoritative simulation advances");
    }

    @Test
    void dryWeatherHasNoPrecipitationEcho() {
        WeatherState dry = new WeatherState(0, 1024, 0.2, 0.3, 18, 5, 8,
            WeatherState.WindDirection.WEST, WeatherState.PressureSystem.HIGH,
            WeatherState.FrontType.NONE, WeatherState.AirMass.TEMPERATE,
            WeatherState.Precipitation.NONE, 0.0);
        int[] field = WeatherRadarModel.generate(dry, 55L, 100L);
        assertEquals(0, java.util.Arrays.stream(field).sum());
    }
}
