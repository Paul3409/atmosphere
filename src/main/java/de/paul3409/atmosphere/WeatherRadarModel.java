package de.paul3409.atmosphere;

/**
 * Deterministic regional radar field. Storm-cell centers drift over the 11x11
 * local map as simulation time advances; intensity remains coupled to the
 * authoritative precipitation state.
 */
public final class WeatherRadarModel {
    public static final int SIDE = 11;
    public static final int CELL_COUNT = SIDE * SIDE;

    private WeatherRadarModel() {}

    public static int[] generate(WeatherState weather, long worldSeed, long updateSequence) {
        int[] field = new int[CELL_COUNT];
        if (weather.precipitation() == WeatherState.Precipitation.NONE
                || weather.precipitationIntensity() <= 0.01) return field;

        double time = updateSequence;
        double driftX = weather.windDirection().x() * Math.min(0.018, weather.windSpeedKmh() / 9000.0);
        double driftZ = weather.windDirection().z() * Math.min(0.018, weather.windSpeedKmh() / 9000.0);
        double base = weather.precipitationIntensity();
        int cells = base > 0.72 ? 3 : 2;
        for (int cell = 0; cell < cells; cell++) {
            double phase = ((worldSeed >>> (cell * 11)) & 1023L) / 1023.0 * Math.PI * 2.0;
            double radius = 0.25 + cell * 0.12;
            double centerX = Math.sin(time * (0.035 + cell * 0.009) + phase) * radius
                + Math.sin(time * 0.006 + phase) * driftX * 2.0;
            double centerZ = Math.cos(time * (0.029 + cell * 0.007) + phase) * radius
                + Math.cos(time * 0.005 + phase) * driftZ * 2.0;
            double cellStrength = base * (cell == 0 ? 1.0 : 0.72 - cell * 0.08);
            for (int z = 0; z < SIDE; z++) for (int x = 0; x < SIDE; x++) {
                double nx = (x - 5) / 5.0 - centerX;
                double nz = (z - 5) / 5.0 - centerZ;
                double shape = Math.exp(-(nx * nx * 8.0 + nz * nz * 11.0));
                double edge = 0.88 + 0.12 * Math.sin((x * 17 + z * 31 + cell * 13 + time * 0.2) * 0.17);
                int value = (int)Math.round(Math.max(0.0, Math.min(1.0, cellStrength * shape * edge)) * 1000.0);
                int index = z * SIDE + x;
                field[index] = Math.max(field[index], value);
            }
        }
        return field;
    }
}
