package de.paul3409.atmosphere.weather;

import java.util.ArrayList;
import java.util.List;

/**
 * Converts a local weather state into a set of simultaneous cloud layers.
 * Cloud families overlap vertically and horizontally; they are not selected
 * from a single fixed altitude ladder.
 */
public final class CloudProfile {
    private CloudProfile() {}

    public static List<CloudLayer> layersFor(WeatherSnapshot weather) {
        List<CloudLayer> layers = new ArrayList<>();
        double cover = clamp(weather.cloudCover(), 0.0, 1.0);

        switch (weather.weather()) {
            case CLEAR -> {
                if (cover > 0.08) {
                    layers.add(layer(CloudType.CIRRUS, CloudLayer.Shape.PATCHES,
                            224, 240, 900, 620, Math.max(0.16, cover * 0.60), 0.40F, false, 1));
                }
                if (weather.orographicLift() > 0.34) {
                    layers.add(layer(CloudType.LENTICULAR, CloudLayer.Shape.PATCHES,
                            174, 185, 330, 82, 0.34, 0.62F, false, 2));
                }
            }
            case CLOUDY -> {
                layers.add(layer(CloudType.CIRROCUMULUS, CloudLayer.Shape.PATCHES,
                        216, 232, 1050, 780, Math.max(0.22, cover * 0.43), 0.46F, true, 3));
                layers.add(layer(CloudType.ALTOCUMULUS, CloudLayer.Shape.PATCHES,
                        185, 207, 820, 650, Math.max(0.30, cover * 0.72), 0.66F, true, 4));
                if (cover > 0.48) {
                    layers.add(layer(CloudType.STRATOCUMULUS, CloudLayer.Shape.PATCHES,
                            151, 174, 760, 620, cover * 0.56, 0.78F, true, 5));
                }
            }
            case OVERCAST -> {
                layers.add(layer(CloudType.ALTOSTRATUS, CloudLayer.Shape.SHEET,
                        184, 211, 1550, 1050, 0.97, 0.76F, true, 6));
                layers.add(layer(CloudType.STRATUS, CloudLayer.Shape.SHEET,
                        143, 166, 1450, 1120, 0.94, 0.88F, true, 7));
            }
            case RAIN, SNOW, SLEET -> {
                // A broad frontal precipitation shield: the high coverage threshold
                // intentionally leaves very few holes, unlike shower clouds.
                layers.add(layer(CloudType.ALTOSTRATUS, CloudLayer.Shape.SHEET,
                        188, 213, 1900, 1280, 0.84, 0.68F, true, 8));
                layers.add(layer(CloudType.NIMBOSTRATUS, CloudLayer.Shape.SHEET,
                        139, 188, 1850, 1220, 0.995, 0.97F, true, 9));
                layers.add(layer(CloudType.FRACTUS, CloudLayer.Shape.PATCHES,
                        122, 144, 920, 740, 0.50, 0.64F, true, 10));
            }
            case SHOWERS -> {
                layers.add(layer(CloudType.CUMULUS, CloudLayer.Shape.PATCHES,
                        147, 183, 1050, 820, Math.max(0.48, cover * 0.78), 0.88F, true, 11));
                layers.add(layer(CloudType.CUMULUS_CONGESTUS, CloudLayer.Shape.PATCHES,
                        141, 228, 700, 540, 0.34, 0.91F, true, 12));
                if (weather.orographicLift() > 0.28) {
                    layers.add(layer(CloudType.LENTICULAR, CloudLayer.Shape.PATCHES,
                            180, 192, 300, 75, 0.30, 0.62F, false, 13));
                }
            }
            case HAIL -> addThunderSystem(layers, 1.0, 0.96F, 208, 172, 300, 690, 325);
            case THUNDERSTORM -> addThunderSystem(layers, 0.94, 0.92F, 188, 154, 286, 620, 285);
            case SUPERCELL -> addThunderSystem(layers, 1.0, 0.99F, 252, 205, 308, 880, 360);
        }

        return List.copyOf(layers);
    }

    private static void addThunderSystem(List<CloudLayer> layers, double coverage,
                                         float opacity, double towerWidth, double towerDepth,
                                         double stormTop, double anvilWidth, double anvilDepth) {
        layers.add(layer(CloudType.CUMULONIMBUS, CloudLayer.Shape.STORM_TOWER,
                126, stormTop, towerWidth, towerDepth, coverage, opacity, true, 20));
        layers.add(layer(CloudType.ANVIL, CloudLayer.Shape.SHEET,
                stormTop - 18, stormTop + 1, anvilWidth, anvilDepth,
                0.985, opacity * 0.91F, true, 21));
        layers.add(layer(CloudType.SHELF, CloudLayer.Shape.SHEET,
                139, 165, anvilWidth * 0.80, 105, 0.82, opacity * 0.74F, true, 22));
        layers.add(layer(CloudType.MAMMATUS, CloudLayer.Shape.MAMMATUS,
                121, 145, towerWidth * 1.30, towerDepth * 1.22,
                0.72, opacity * 0.78F, true, 23));
    }

    private static CloudLayer layer(CloudType type, CloudLayer.Shape shape,
                                    double baseY, double topY, double halfWidth, double halfDepth,
                                    double coverage, float opacity, boolean windAligned, int seed) {
        return new CloudLayer(type, shape, baseY, topY, halfWidth, halfDepth,
                coverage, opacity, windAligned, seed);
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
