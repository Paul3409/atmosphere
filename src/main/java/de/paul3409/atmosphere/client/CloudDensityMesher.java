package de.paul3409.atmosphere.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import de.paul3409.atmosphere.weather.CloudLayer;
import de.paul3409.atmosphere.weather.CloudType;
import de.paul3409.atmosphere.weather.WeatherSnapshot;
import de.paul3409.atmosphere.weather.WeatherType;

import java.util.List;

/**
 * Builds soft, continuous cloud surfaces from a 3D density field using
 * marching tetrahedra. Unlike the 0.5 sheet renderer, it does not draw
 * independent top/bottom quads, so no rectangular cloud panels or stretched
 * triangles can appear at cloud-cell boundaries.
 *
 * Three low-opacity isosurfaces create a soft outer density transition around
 * a denser cloud core. This remains a mesh approximation, not ray marching.
 */
public final class CloudDensityMesher {
    private static final int[][] TETRAHEDRA = {
            {0, 5, 1, 6}, {0, 1, 2, 6}, {0, 2, 3, 6},
            {0, 3, 7, 6}, {0, 7, 4, 6}, {0, 4, 5, 6}
    };
    private static final int[] CORNER_X = {0, 1, 1, 0, 0, 1, 1, 0};
    private static final int[] CORNER_Y = {0, 0, 0, 0, 1, 1, 1, 1};
    private static final int[] CORNER_Z = {0, 0, 1, 1, 0, 0, 1, 1};
    private static final double[] ISO_LEVELS = {0.32, 0.58};
    private static final float[] SHELL_ALPHA = {0.15F, 0.34F};

    private CloudDensityMesher() {}

    public static float[] generate(List<CloudLayer> layers, WeatherSnapshot weather,
                                   int quality, int cloudDensity, int cloudSoftness,
                                   long dayTime, long gameTime,
                                   double originX, double originZ) {
        FloatCollector output = new FloatCollector(32_768);
        WindBasis wind = WindBasis.from(weather);
        for (CloudLayer layer : layers) {
            if (layer.shape() == CloudLayer.Shape.MAMMATUS) continue;
            emitLayer(output, layer, weather, wind, quality, cloudDensity,
                    cloudSoftness, dayTime, gameTime, originX, originZ);
        }
        return output.toArray();
    }

    private static void emitLayer(FloatCollector output, CloudLayer layer, WeatherSnapshot weather,
                                  WindBasis wind, int quality, int cloudDensity, int cloudSoftness,
                                  long dayTime, long gameTime, double originX, double originZ) {
        int horizontal = switch (quality) {
            case 1 -> 18;
            case 3 -> 30;
            case 4 -> 36;
            default -> 24;
        };
        int nx = horizontal;
        int nz = Math.max(14, horizontal - 3);
        double thickness = layer.topY() - layer.baseY();
        int ny = clamp((int) Math.ceil(thickness / 10.0) + quality, 6, 15);

        WindBasis layerWind = windFor(layer, wind);
        double xStep = layer.halfWidth() * 2.0 / nx;
        double zStep = layer.halfDepth() * 2.0 / nz;
        double minY = layer.shape() == CloudLayer.Shape.STORM_TOWER
                ? layer.baseY() - 13.0 : layer.baseY();
        double yStep = (layer.topY() - minY) / ny;

        int sx = nx + 1;
        int sy = ny + 1;
        int sz = nz + 1;
        double[] density = new double[sx * sy * sz];
        double[] localX = new double[sx];
        double[] localZ = new double[sz];
        double[] heights = new double[sy];
        for (int i = 0; i <= nx; i++) localX[i] = -layer.halfWidth() + i * xStep;
        for (int k = 0; k <= nz; k++) localZ[k] = -layer.halfDepth() + k * zStep;
        for (int j = 0; j <= ny; j++) heights[j] = minY + j * yStep;

        double elapsed = gameTime + 0.5;
        int densityIndex = 0;
        for (int i = 0; i <= nx; i++) {
            double lx = localX[i];
            for (int j = 0; j <= ny; j++) {
                double y = heights[j];
                for (int k = 0; k <= nz; k++) {
                    double lz = localZ[k];
                    double worldX = originX + layerWind.crossX * lx + layerWind.directionX * lz;
                    double worldZ = originZ + layerWind.crossZ * lx + layerWind.directionZ * lz;
                    density[densityIndex++] = densityAt(worldX, worldZ, lx, lz, y,
                            layer, cloudDensity, cloudSoftness, elapsed);
                }
            }
        }

        for (double iso : ISO_LEVELS) {
            float alpha = layer.opacity() * shellAlpha(iso);
            for (int i = 0; i < nx; i++) {
                for (int j = 0; j < ny; j++) {
                    for (int k = 0; k < nz; k++) {
                        int[] cube = {
                                index(i, j, k, sy, sz),
                                index(i + 1, j, k, sy, sz),
                                index(i + 1, j, k + 1, sy, sz),
                                index(i, j, k + 1, sy, sz),
                                index(i, j + 1, k, sy, sz),
                                index(i + 1, j + 1, k, sy, sz),
                                index(i + 1, j + 1, k + 1, sy, sz),
                                index(i, j + 1, k + 1, sy, sz)
                        };
                        Point[] points = new Point[8];
                        double[] values = new double[8];
                        for (int c = 0; c < 8; c++) {
                            int ci = CORNER_X[c];
                            int cj = CORNER_Y[c];
                            int ck = CORNER_Z[c];
                            points[c] = new Point(localX[i + ci], heights[j + cj], localZ[k + ck]);
                            values[c] = density[cube[c]];
                        }

                        for (int[] tetra : TETRAHEDRA) {
                            polygonizeTetra(output, points, values, tetra, iso,
                                    alpha, layer, weather, wind, dayTime);
                        }
                    }
                }
            }
        }
    }

    private static double densityAt(double worldX, double worldZ, double localX,
                                    double localZ, double y, CloudLayer layer,
                                    int cloudDensity, int cloudSoftness, double elapsed) {
        double verticalRange = layer.topY() - layer.baseY();
        double verticalFraction = (y - layer.baseY()) / verticalRange;
        if (verticalFraction < -0.5 || verticalFraction > 1.05) return 0.0;

        double horizontalEdge;
        double localCoverage;
        if (layer.shape() == CloudLayer.Shape.STORM_TOWER) {
            double radiusFactor = stormRadius(verticalFraction);
            double radius = Math.sqrt(
                    square(localX / (layer.halfWidth() * radiusFactor))
                            + square(localZ / (layer.halfDepth() * radiusFactor)));
            horizontalEdge = 1.0 - smoothstep(0.78, 1.10, radius);
            localCoverage = 1.0;
        } else {
            double radius = Math.sqrt(square(localX / layer.halfWidth())
                    + square(localZ / layer.halfDepth()));
            horizontalEdge = 1.0 - smoothstep(0.83, 1.08, radius);
            localCoverage = layer.coverage();
        }
        if (horizontalEdge < 0.001) return 0.0;

        double broad = noise3(worldX * 0.00115, y * 0.0042,
                worldZ * 0.00115, layer.seed() + 13);
        double medium = noise3(worldX * 0.0037, y * 0.0105,
                worldZ * 0.0037, layer.seed() + 29);
        double fine = noise3(worldX * 0.0092, y * 0.023,
                worldZ * 0.0092, layer.seed() + 47);
        double billow = noise3(worldX * 0.0019 + elapsed * 0.000002,
                y * 0.006 + elapsed * 0.0000007,
                worldZ * 0.0019 - elapsed * 0.0000014, layer.seed() + 61);
        double cloudNoise = broad * 0.48 + medium * 0.27 + fine * 0.08 + billow * 0.17;

        double softness = 0.045 + cloudSoftness * 0.025;
        double coverageThreshold = 0.91 - localCoverage * 0.84
                + (3 - cloudDensity) * 0.052;
        double patchMask = smoothstep(coverageThreshold - softness,
                coverageThreshold + softness, cloudNoise);

        double basePerturbation = (noise3(worldX * 0.003, y * 0.003,
                worldZ * 0.003, layer.seed() + 79) - 0.5) * 4.0;
        double topPerturbation = (noise3(worldX * 0.002, y * 0.004,
                worldZ * 0.002, layer.seed() + 83) - 0.5) * 9.0;
        double lowerBoundary = layer.baseY() + basePerturbation;
        if (layer.shape() == CloudLayer.Shape.STORM_TOWER) {
            lowerBoundary -= mammatusBulge(localX, localZ, layer);
        }
        double upperBoundary = layer.topY() + topPerturbation;

        double lower = smoothstep(lowerBoundary - 2.0, lowerBoundary + Math.max(5.0, verticalRange * 0.16), y);
        double upper = 1.0 - smoothstep(upperBoundary - Math.max(5.0, verticalRange * 0.18),
                upperBoundary + 2.0, y);
        double verticalMask = Math.min(lower, upper);

        if (layer.shape() == CloudLayer.Shape.STORM_TOWER) {
            // Convective cores stay connected, with turbulent density variation
            // inside the broad base and the narrowing upper updraft.
            patchMask = 0.70 + cloudNoise * 0.52;
        } else if (layer.type() == CloudType.NIMBOSTRATUS
                || layer.type() == CloudType.ALTOSTRATUS
                || layer.type() == CloudType.STRATUS) {
            // Frontal decks remain nearly continuous but keep a gently undulating edge.
            patchMask = 0.78 + patchMask * 0.26;
        }

        return clamp(horizontalEdge * verticalMask * patchMask, 0.0, 1.0);
    }

    private static double mammatusBulge(double x, double z, CloudLayer layer) {
        double deepest = 0.0;
        for (int i = 0; i < 9; i++) {
            double cx = (hashUnit(i, layer.seed(), 17) * 1.42 - 0.71) * layer.halfWidth();
            double cz = (hashUnit(i, layer.seed() + 5, 31) * 1.42 - 0.71) * layer.halfDepth();
            double rx = layer.halfWidth() * (0.085 + hashUnit(i, layer.seed() + 9, 43) * 0.055);
            double rz = layer.halfDepth() * (0.095 + hashUnit(i, layer.seed() + 13, 59) * 0.055);
            double distance = square((x - cx) / rx) + square((z - cz) / rz);
            double bulge = Math.exp(-distance * 1.65) * (5.0 + hashUnit(i, layer.seed() + 23, 71) * 8.0);
            deepest = Math.max(deepest, bulge);
        }
        return deepest;
    }

    private static void polygonizeTetra(FloatCollector output, Point[] cubePoints,
                                        double[] cubeValues, int[] tetra, double iso,
                                        float alpha, CloudLayer layer, WeatherSnapshot weather,
                                        WindBasis wind, long dayTime) {
        Point[] inside = new Point[4];
        Point[] outside = new Point[4];
        int insideCount = 0;
        int outsideCount = 0;

        for (int idx : tetra) {
            if (cubeValues[idx] >= iso) inside[insideCount++] = cubePoints[idx];
            else outside[outsideCount++] = cubePoints[idx];
        }
        if (insideCount == 0 || insideCount == 4) return;

        if (insideCount == 1) {
            Point a = interpolate(inside[0], outside[0], iso, cubeValues, tetra, cubePoints);
            Point b = interpolate(inside[0], outside[1], iso, cubeValues, tetra, cubePoints);
            Point c = interpolate(inside[0], outside[2], iso, cubeValues, tetra, cubePoints);
            emitTriangle(output, a, b, c, alpha, layer, weather, wind, dayTime);
        } else if (insideCount == 3) {
            Point a = interpolate(outside[0], inside[0], iso, cubeValues, tetra, cubePoints);
            Point b = interpolate(outside[0], inside[1], iso, cubeValues, tetra, cubePoints);
            Point c = interpolate(outside[0], inside[2], iso, cubeValues, tetra, cubePoints);
            emitTriangle(output, a, c, b, alpha, layer, weather, wind, dayTime);
        } else {
            Point a = interpolate(inside[0], outside[0], iso, cubeValues, tetra, cubePoints);
            Point b = interpolate(inside[0], outside[1], iso, cubeValues, tetra, cubePoints);
            Point c = interpolate(inside[1], outside[0], iso, cubeValues, tetra, cubePoints);
            Point d = interpolate(inside[1], outside[1], iso, cubeValues, tetra, cubePoints);
            emitTriangle(output, a, b, c, alpha, layer, weather, wind, dayTime);
            emitTriangle(output, b, d, c, alpha, layer, weather, wind, dayTime);
        }
    }

    private static Point interpolate(Point a, Point b, double iso,
                                     double[] cubeValues, int[] tetra, Point[] cubePoints) {
        double va = valueAt(a, cubeValues, tetra, cubePoints);
        double vb = valueAt(b, cubeValues, tetra, cubePoints);
        double t = Math.abs(vb - va) < 1.0e-8 ? 0.5 : clamp((iso - va) / (vb - va), 0.0, 1.0);
        return new Point(lerp(a.x, b.x, t), lerp(a.y, b.y, t), lerp(a.z, b.z, t));
    }

    private static double valueAt(Point point, double[] values, int[] tetra, Point[] cubePoints) {
        for (int i = 0; i < tetra.length; i++) {
            Point corner = cubePoints[tetra[i]];
            if (Math.abs(point.x - corner.x) < 1.0e-8
                    && Math.abs(point.y - corner.y) < 1.0e-8
                    && Math.abs(point.z - corner.z) < 1.0e-8) return values[tetra[i]];
        }
        // Interpolated points are only passed with their source endpoints; this
        // fallback is not used by the marching-tetrahedra edge path.
        return 0.5;
    }

    private static void emitTriangle(FloatCollector output, Point a, Point b, Point c,
                                     float alpha, CloudLayer layer,
                                     WeatherSnapshot weather, WindBasis wind, long dayTime) {
        double vertical = clamp(((a.y + b.y + c.y) / 3.0 - layer.baseY())
                / (layer.topY() - layer.baseY()), 0.0, 1.0);
        float daylight = daylight(dayTime);
        float baseShade = weather.weather().isConvective() ? 0.31F
                : layer.type() == CloudType.NIMBOSTRATUS ? 0.39F : 0.52F;
        float brightness = baseShade + (float) vertical * 0.43F;
        brightness *= 0.82F + daylight * 0.18F;
        float stormBlue = weather.weather().isConvective() ? 0.96F : 1.0F;
        float red = brightness * 0.94F;
        float green = brightness * 0.97F;
        float blue = brightness * stormBlue;
        output.add((float) (wind.crossX * a.x + wind.directionX * a.z),
                (float) a.y, (float) (wind.crossZ * a.x + wind.directionZ * a.z),
                red, green, blue, alpha);
        output.add((float) (wind.crossX * b.x + wind.directionX * b.z),
                (float) b.y, (float) (wind.crossZ * b.x + wind.directionZ * b.z),
                red, green, blue, alpha);
        output.add((float) (wind.crossX * c.x + wind.directionX * c.z),
                (float) c.y, (float) (wind.crossZ * c.x + wind.directionZ * c.z),
                red, green, blue, alpha);
    }

    private static WindBasis windFor(CloudLayer layer, WindBasis wind) {
        return layer.windAligned() ? wind : new WindBasis(0.0, 1.0, 1.0, 0.0);
    }

    private static double stormRadius(double height) {
        double[] profile = {0.96, 1.00, 0.93, 0.79, 0.66, 0.56, 0.51, 0.54, 0.62, 0.72, 0.80};
        double position = clamp(height, 0.0, 1.0) * (profile.length - 1);
        int index = Math.min(profile.length - 2, (int) Math.floor(position));
        return lerp(profile[index], profile[index + 1], position - index);
    }

    private static double noise3(double x, double y, double z, int seed) {
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);
        int z0 = (int) Math.floor(z);
        double fx = fade(x - x0);
        double fy = fade(y - y0);
        double fz = fade(z - z0);
        double c000 = hash(x0, y0, z0, seed);
        double c100 = hash(x0 + 1, y0, z0, seed);
        double c010 = hash(x0, y0 + 1, z0, seed);
        double c110 = hash(x0 + 1, y0 + 1, z0, seed);
        double c001 = hash(x0, y0, z0 + 1, seed);
        double c101 = hash(x0 + 1, y0, z0 + 1, seed);
        double c011 = hash(x0, y0 + 1, z0 + 1, seed);
        double c111 = hash(x0 + 1, y0 + 1, z0 + 1, seed);
        double x00 = lerp(c000, c100, fx);
        double x10 = lerp(c010, c110, fx);
        double x01 = lerp(c001, c101, fx);
        double x11 = lerp(c011, c111, fx);
        return lerp(lerp(x00, x10, fy), lerp(x01, x11, fy), fz);
    }

    private static double hash(int x, int y, int z, int seed) {
        long value = (long) x * 0x9E3779B97F4A7C15L
                ^ (long) y * 0xC2B2AE3D27D4EB4FL
                ^ (long) z * 0x165667B19E3779F9L
                ^ (long) seed * 0x85EBCA77C2B2AE63L;
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        value ^= value >>> 31;
        return (value >>> 11) * 0x1.0p-53;
    }

    private static double hashUnit(int a, int b, int seed) {
        return hash(a, b, seed, seed + 1);
    }

    private static float shellAlpha(double iso) {
        return iso < 0.45 ? SHELL_ALPHA[0] : SHELL_ALPHA[1];
    }

    private static float daylight(long dayTime) {
        long time = Math.floorMod(dayTime, 24_000L);
        return (float) (0.58 + Math.max(0.0, Math.sin(time / 24_000.0 * Math.PI * 2.0)) * 0.42);
    }

    private static int index(int x, int y, int z, int sy, int sz) {
        return (x * sy + y) * sz + z;
    }

    private static double smoothstep(double edge0, double edge1, double value) {
        double t = clamp((value - edge0) / (edge1 - edge0), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    private static double fade(double value) {
        return value * value * value * (value * (value * 6.0 - 15.0) + 10.0);
    }

    private static double square(double value) {
        return value * value;
    }

    private static double lerp(double a, double b, double amount) {
        return a + (b - a) * amount;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private record Point(double x, double y, double z) {}

    private record WindBasis(double directionX, double directionZ, double crossX, double crossZ) {
        private static WindBasis from(WeatherSnapshot weather) {
            double speed = weather.windSpeed();
            if (speed < 0.05) return new WindBasis(0.0, 1.0, 1.0, 0.0);
            double x = weather.windX() / speed;
            double z = weather.windZ() / speed;
            return new WindBasis(x, z, -z, x);
        }
    }

    private static final class FloatCollector {
        private float[] data;
        private int size;

        private FloatCollector(int initialCapacity) {
            data = new float[initialCapacity];
        }

        private void add(float x, float y, float z, float r, float g, float b, float a) {
            ensure(7);
            data[size++] = x;
            data[size++] = y;
            data[size++] = z;
            data[size++] = r;
            data[size++] = g;
            data[size++] = b;
            data[size++] = a;
        }

        private void ensure(int amount) {
            if (size + amount <= data.length) return;
            float[] expanded = new float[Math.max(data.length * 2, size + amount)];
            System.arraycopy(data, 0, expanded, 0, size);
            data = expanded;
        }

        private float[] toArray() {
            float[] result = new float[size];
            System.arraycopy(data, 0, result, 0, size);
            return result;
        }
    }
}
