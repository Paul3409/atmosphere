package de.paul3409.atmosphere.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import de.paul3409.atmosphere.weather.CloudLayer;
import de.paul3409.atmosphere.weather.CloudProfile;
import de.paul3409.atmosphere.weather.CloudType;
import de.paul3409.atmosphere.weather.WeatherSnapshot;
import de.paul3409.atmosphere.weather.WeatherSimulation;
import de.paul3409.atmosphere.weather.WeatherType;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Builds overlapping cloud systems from continuous spatial density fields.
 *
 * Stratiform clouds are broad connected sheets. Cumulus fields use patchy
 * density masks, while cumulonimbus uses one connected, vertically-developed
 * storm tower with a separate wind-spread anvil. This is a geometric cloud
 * renderer rather than a ray-marched volumetric shader.
 */
public final class AtmosphereCloudRenderer {
    private static volatile int visibleCellCount;
    private static volatile long renderInvocations;

    private AtmosphereCloudRenderer() {}

    public static int getVisibleCellCount() {
        return visibleCellCount;
    }

    public static long getRenderInvocations() {
        return renderInvocations;
    }

    public static void render(ClientLevel level, int ticks, float partialTick,
                              Matrix4f pose, double camX, double camY, double camZ) {
        if (!AtmosphereClientState.customCloudsEnabled) {
            visibleCellCount = 0;
            return;
        }

        WeatherSnapshot weather = AtmosphereClientState.current();
        if (weather == null) {
            weather = WeatherSimulation.sample(level,
                    BlockPos.containing(camX, camY, camZ), level.getGameTime());
        }

        List<CloudLayer> layers = CloudProfile.layersFor(weather);
        if (layers.isEmpty()) {
            visibleCellCount = 0;
            return;
        }

        BufferBuilder buffer = Tesselator.getInstance().begin(
                VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        long gameTime = level.getGameTime();
        double elapsed = gameTime + partialTick;
        int quality = AtmosphereClientState.cloudQuality;
        int quads = 0;

        for (CloudLayer layer : layers) {
            quads += switch (layer.shape()) {
                case SHEET, PATCHES -> renderSheet(buffer, pose, layer, weather,
                        camX, camY, camZ, elapsed, quality, level.getDayTime());
                case STORM_TOWER -> renderStormTowers(buffer, pose, layer, weather,
                        camX, camY, camZ, elapsed, quality, level.getDayTime());
                case MAMMATUS -> renderMammatus(buffer, pose, layer, weather,
                        camX, camY, camZ, elapsed, quality, level.getDayTime());
            };
        }

        visibleCellCount = quads;
        renderInvocations++;
        if (quads == 0) return;

        var mesh = buffer.buildOrThrow();
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        try {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferUploader.drawWithShader(mesh);
        } finally {
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
        }
    }

    private static int renderSheet(BufferBuilder buffer, Matrix4f pose, CloudLayer layer,
                                   WeatherSnapshot weather, double camX, double camY, double camZ,
                                   double elapsed, int quality, long dayTime) {
        int maxCells = switch (quality) {
            case 1 -> 24;
            case 3 -> 40;
            case 4 -> 48;
            default -> 32;
        };
        int cellsX = clamp((int) Math.ceil(layer.halfWidth() * 2.0 / desiredCellSize(quality)),
                12, maxCells);
        int cellsZ = clamp((int) Math.ceil(layer.halfDepth() * 2.0 / desiredCellSize(quality)),
                10, maxCells);
        double stepX = layer.halfWidth() * 2.0 / cellsX;
        double stepZ = layer.halfDepth() * 2.0 / cellsZ;

        WindBasis wind = WindBasis.from(weather);
        double drift = elapsed * 0.00018;
        double driftX = wind.directionX * drift;
        double driftZ = wind.directionZ * drift;
        double threshold = 0.85 - layer.coverage() * 0.72;
        boolean solidSheet = layer.type() == CloudType.NIMBOSTRATUS
                || layer.type() == CloudType.ALTOSTRATUS
                || layer.type() == CloudType.STRATUS;

        int quads = 0;
        for (int ix = 0; ix < cellsX; ix++) {
            double localX0 = -layer.halfWidth() + ix * stepX;
            double localX1 = localX0 + stepX;
            for (int iz = 0; iz < cellsZ; iz++) {
                double localZ0 = -layer.halfDepth() + iz * stepZ;
                double localZ1 = localZ0 + stepZ;

                Point p00 = worldPoint(localX0, localZ0, layer, wind, camX, camZ);
                Point p10 = worldPoint(localX1, localZ0, layer, wind, camX, camZ);
                Point p11 = worldPoint(localX1, localZ1, layer, wind, camX, camZ);
                Point p01 = worldPoint(localX0, localZ1, layer, wind, camX, camZ);

                double a00 = cloudAlpha(p00.x - driftX, p00.z - driftZ,
                        localX0, localZ0, layer, threshold, solidSheet, elapsed);
                double a10 = cloudAlpha(p10.x - driftX, p10.z - driftZ,
                        localX1, localZ0, layer, threshold, solidSheet, elapsed);
                double a11 = cloudAlpha(p11.x - driftX, p11.z - driftZ,
                        localX1, localZ1, layer, threshold, solidSheet, elapsed);
                double a01 = cloudAlpha(p01.x - driftX, p01.z - driftZ,
                        localX0, localZ1, layer, threshold, solidSheet, elapsed);
                double average = (a00 + a10 + a11 + a01) * 0.25;
                if (average < 0.025) continue;

                double base00 = layer.baseY() + surfaceOffset(p00.x, p00.z, layer, elapsed, 2.4);
                double base10 = layer.baseY() + surfaceOffset(p10.x, p10.z, layer, elapsed, 2.4);
                double base11 = layer.baseY() + surfaceOffset(p11.x, p11.z, layer, elapsed, 2.4);
                double base01 = layer.baseY() + surfaceOffset(p01.x, p01.z, layer, elapsed, 2.4);
                double topAmplitude = solidSheet ? 5.0 : 13.0;
                double top00 = layer.topY() + surfaceOffset(p00.x, p00.z, layer, elapsed, topAmplitude);
                double top10 = layer.topY() + surfaceOffset(p10.x, p10.z, layer, elapsed, topAmplitude);
                double top11 = layer.topY() + surfaceOffset(p11.x, p11.z, layer, elapsed, topAmplitude);
                double top01 = layer.topY() + surfaceOffset(p01.x, p01.z, layer, elapsed, topAmplitude);

                float[] top = topColor(layer, weather, dayTime);
                float[] underside = undersideColor(layer, weather, dayTime);

                emitQuad(buffer, pose,
                        p00.x - camX, base00 - camY, p00.z - camZ,
                        p01.x - camX, base01 - camY, p01.z - camZ,
                        p11.x - camX, base11 - camY, p11.z - camZ,
                        p10.x - camX, base10 - camY, p10.z - camZ,
                        underside, layer.opacity() * 0.90F,
                        a00, a01, a11, a10);
                emitQuad(buffer, pose,
                        p00.x - camX, top00 - camY, p00.z - camZ,
                        p10.x - camX, top10 - camY, p10.z - camZ,
                        p11.x - camX, top11 - camY, p11.z - camZ,
                        p01.x - camX, top01 - camY, p01.z - camZ,
                        top, layer.opacity(),
                        a00, a10, a11, a01);
                quads += 2;
            }
        }
        return quads;
    }

    private static int renderStormTowers(BufferBuilder buffer, Matrix4f pose, CloudLayer layer,
                                         WeatherSnapshot weather, double camX, double camY, double camZ,
                                         double elapsed, int quality, long dayTime) {
        WindBasis wind = WindBasis.from(weather);
        int towerCount = weather.weather() == WeatherType.SUPERCELL ? 1 : 2;
        int segments = switch (quality) {
            case 1 -> 28;
            case 3 -> 44;
            case 4 -> 52;
            default -> 36;
        };
        int rings = switch (quality) {
            case 1 -> 12;
            case 3 -> 18;
            case 4 -> 22;
            default -> 15;
        };

        // Broad lower base, narrowing mid-level updraft, then a modestly
        // expanding glaciated crown. The anvil is rendered as its own layer.
        double[] radii = {0.82, 0.95, 0.91, 0.82, 0.72, 0.63,
                0.56, 0.52, 0.51, 0.55, 0.62, 0.68};
        float[] top = topColor(layer, weather, dayTime);
        float[] base = undersideColor(layer, weather, dayTime);
        double downwindOffset = weather.weather() == WeatherType.SUPERCELL ? 170.0 : 125.0;
        double sideSpacing = weather.weather() == WeatherType.HAIL ? 300.0 : 270.0;
        int quads = 0;

        for (int tower = 0; tower < towerCount; tower++) {
            double side = (tower - (towerCount - 1) * 0.5) * sideSpacing;
            double centerX = camX + wind.directionX * downwindOffset + wind.crossX * side;
            double centerZ = camZ + wind.directionZ * downwindOffset + wind.crossZ * side;

            for (int ring = 0; ring < rings; ring++) {
                double t0 = ring / (double) rings;
                double t1 = (ring + 1) / (double) rings;
                double y0 = layer.baseY() + (layer.topY() - layer.baseY()) * t0;
                double y1 = layer.baseY() + (layer.topY() - layer.baseY()) * t1;
                double radius0 = interpolateRadius(radii, t0);
                double radius1 = interpolateRadius(radii, t1);

                for (int segment = 0; segment < segments; segment++) {
                    double angle0 = Math.PI * 2.0 * segment / segments;
                    double angle1 = Math.PI * 2.0 * (segment + 1) / segments;
                    Point a = towerPoint(centerX, centerZ, wind, layer, radius0, angle0, t0, elapsed);
                    Point b = towerPoint(centerX, centerZ, wind, layer, radius0, angle1, t0, elapsed);
                    Point c = towerPoint(centerX, centerZ, wind, layer, radius1, angle1, t1, elapsed);
                    Point d = towerPoint(centerX, centerZ, wind, layer, radius1, angle0, t1, elapsed);

                    float blend0 = (float) (0.32 + t0 * 0.50);
                    float blend1 = (float) (0.32 + t1 * 0.50);
                    float[] color0 = mix(base, top, blend0);
                    float[] color1 = mix(base, top, blend1);
                    float alpha = layer.opacity() * 0.96F;

                    emitGradientQuad(buffer, pose,
                            a.x - camX, y0 - camY, a.z - camZ,
                            b.x - camX, y0 - camY, b.z - camZ,
                            c.x - camX, y1 - camY, c.z - camZ,
                            d.x - camX, y1 - camY, d.z - camZ,
                            color0, color1, alpha);
                    quads++;
                }
            }

            // A broad dark base underside makes the storm's horizontal footprint legible.
            quads += renderStormBase(buffer, pose, centerX, centerZ, wind, layer,
                    camX, camY, camZ, elapsed, segments, base);
        }
        return quads;
    }

    private static int renderStormBase(BufferBuilder buffer, Matrix4f pose,
                                       double centerX, double centerZ, WindBasis wind,
                                       CloudLayer layer, double camX, double camY, double camZ,
                                       double elapsed, int segments, float[] color) {
        double radiusX = layer.halfWidth() * 0.80;
        double radiusZ = layer.halfDepth() * 0.78;
        double y = layer.baseY() + 1.5;
        int quads = 0;
        for (int segment = 0; segment < segments; segment++) {
            double a0 = Math.PI * 2.0 * segment / segments;
            double a1 = Math.PI * 2.0 * (segment + 1) / segments;
            Point p0 = ellipsePoint(centerX, centerZ, wind, radiusX, radiusZ, a0, 0.0);
            Point p1 = ellipsePoint(centerX, centerZ, wind, radiusX, radiusZ, a1, 0.0);
            emitQuad(buffer, pose,
                    centerX - camX, y - camY, centerZ - camZ,
                    p0.x - camX, y - camY, p0.z - camZ,
                    p1.x - camX, y - camY, p1.z - camZ,
                    centerX - camX, y - camY, centerZ - camZ,
                    color, layer.opacity() * 0.92F, 1, 1, 1, 1);
            quads++;
        }
        return quads;
    }

    private static Point towerPoint(double centerX, double centerZ, WindBasis wind,
                                    CloudLayer layer, double radiusFactor, double angle,
                                    double heightFraction, double elapsed) {
        double turbulence = valueNoise(
                Math.cos(angle) * 2.8 + layer.seed(),
                Math.sin(angle) * 2.8 + heightFraction * 3.2 + elapsed * 0.00004,
                layer.seed() + 83);
        double irregular = 1.0 + (turbulence - 0.5) * 0.22;
        double rx = layer.halfWidth() * radiusFactor * irregular;
        double rz = layer.halfDepth() * radiusFactor * irregular;
        return ellipsePoint(centerX, centerZ, wind, rx, rz, angle, 0.0);
    }

    private static double interpolateRadius(double[] radii, double t) {
        double position = clamp(t, 0.0, 1.0) * (radii.length - 1);
        int index = Math.min(radii.length - 2, (int) Math.floor(position));
        double fraction = position - index;
        return radii[index] + (radii[index + 1] - radii[index]) * fraction;
    }

    private static int renderMammatus(BufferBuilder buffer, Matrix4f pose, CloudLayer layer,
                                      WeatherSnapshot weather, double camX, double camY, double camZ,
                                      double elapsed, int quality, long dayTime) {
        WindBasis wind = WindBasis.from(weather);
        int columns = quality >= 3 ? 9 : 7;
        int rows = quality >= 3 ? 7 : 5;
        double gapX = layer.halfWidth() * 2.0 / columns;
        double gapZ = layer.halfDepth() * 2.0 / rows;
        float[] color = undersideColor(layer, weather, dayTime);
        int quads = 0;

        for (int ix = 0; ix < columns; ix++) {
            for (int iz = 0; iz < rows; iz++) {
                double jitterX = (unit(ix, iz, layer.seed()) - 0.5) * gapX * 0.72;
                double jitterZ = (unit(ix, iz, layer.seed() + 3) - 0.5) * gapZ * 0.72;
                double localX = -layer.halfWidth() + gapX * (ix + 0.5) + jitterX;
                double localZ = -layer.halfDepth() + gapZ * (iz + 0.5) + jitterZ;
                double presence = valueNoise(localX * 0.012, localZ * 0.012, layer.seed() + 111);
                if (presence < 1.0 - layer.coverage() * 0.72) continue;

                Point world = worldPoint(localX, localZ, layer, wind, camX, camZ);
                double radius = 5.0 + unit(ix, iz, layer.seed() + 9) * 6.0;
                double length = 10.0 + unit(ix, iz, layer.seed() + 13) * 12.0;
                quads += addMammatusDrop(buffer, pose, world.x - camX,
                        layer.topY() - camY, world.z - camZ, radius, length,
                        color, layer.opacity() * (float) (0.72 + presence * 0.2),
                        quality >= 3 ? 14 : 10);
            }
        }
        return quads;
    }

    private static int addMammatusDrop(BufferBuilder buffer, Matrix4f pose,
                                       double x, double topY, double z, double radius,
                                       double length, float[] color, float alpha, int segments) {
        double[] ringScale = {0.48, 0.78, 1.0, 0.96, 0.78, 0.48, 0.19, 0.035};
        int rings = ringScale.length;
        int quads = 0;
        for (int ring = 0; ring < rings - 1; ring++) {
            double y0 = topY - length * ring / (rings - 1.0);
            double y1 = topY - length * (ring + 1) / (rings - 1.0);
            for (int segment = 0; segment < segments; segment++) {
                double a0 = Math.PI * 2.0 * segment / segments;
                double a1 = Math.PI * 2.0 * (segment + 1) / segments;
                double r0 = radius * ringScale[ring];
                double r1 = radius * ringScale[ring + 1];

                emitQuad(buffer, pose,
                        x + Math.cos(a0) * r0, y0, z + Math.sin(a0) * r0,
                        x + Math.cos(a1) * r0, y0, z + Math.sin(a1) * r0,
                        x + Math.cos(a1) * r1, y1, z + Math.sin(a1) * r1,
                        x + Math.cos(a0) * r1, y1, z + Math.sin(a0) * r1,
                        color, alpha, 1, 1, 1, 1);
                quads++;
            }
        }
        return quads;
    }

    /**
     * Continuous world-space height noise. Shared vertices in neighbouring
     * grid cells receive identical heights, removing visible tile seams.
     */
    private static double surfaceOffset(double worldX, double worldZ,
                                        CloudLayer layer, double elapsed, double amplitude) {
        double broad = valueNoise(
                worldX * 0.0028 + elapsed * 0.000006,
                worldZ * 0.0028 - elapsed * 0.000004,
                layer.seed() + 67);
        double fine = valueNoise(
                worldX * 0.0095 - elapsed * 0.000003,
                worldZ * 0.0095 + elapsed * 0.000005,
                layer.seed() + 71);
        return ((broad - 0.5) * 0.72 + (fine - 0.5) * 0.28) * amplitude * 2.0;
    }

    private static double cloudAlpha(double worldX, double worldZ,
                                     double localX, double localZ, CloudLayer layer,
                                     double threshold, boolean solidSheet, double elapsed) {
        double density = densityAt(worldX, worldZ, layer.seed(), elapsed);
        double mask = smoothstep(threshold - 0.075, threshold + (solidSheet ? 0.10 : 0.20), density);
        double edgeX = localX / layer.halfWidth();
        double edgeZ = localZ / layer.halfDepth();
        double edgeDistance = Math.sqrt(edgeX * edgeX + edgeZ * edgeZ);
        double edgeFade = 1.0 - smoothstep(0.90, 1.0, edgeDistance);
        return clamp(mask * edgeFade, 0.0, 1.0);
    }

    private static double densityAt(double x, double z, int seed, double elapsed) {
        double warpX = (valueNoise(x * 0.0015, z * 0.0015, seed + 17) - 0.5) * 54.0;
        double warpZ = (valueNoise(x * 0.0015, z * 0.0015, seed + 31) - 0.5) * 54.0;
        double wx = x + warpX;
        double wz = z + warpZ;
        double broad = valueNoise(wx * 0.00165, wz * 0.00165, seed + 1);
        double medium = valueNoise(wx * 0.0051, wz * 0.0051, seed + 2);
        double fine = valueNoise(wx * 0.014, wz * 0.014, seed + 3);
        double billow = valueNoise(wx * 0.0028 + elapsed * 0.000002,
                wz * 0.0028 - elapsed * 0.0000014, seed + 7);
        return clamp(broad * 0.45 + medium * 0.28 + fine * 0.10 + billow * 0.17, 0.0, 1.0);
    }

    private static Point worldPoint(double localX, double localZ, CloudLayer layer,
                                    WindBasis wind, double centerX, double centerZ) {
        if (!layer.windAligned()) {
            return new Point(centerX + localX, centerZ + localZ);
        }
        return new Point(centerX + wind.crossX * localX + wind.directionX * localZ,
                centerZ + wind.crossZ * localX + wind.directionZ * localZ);
    }

    private static Point ellipsePoint(double centerX, double centerZ, WindBasis wind,
                                      double radiusX, double radiusZ, double angle, double offset) {
        double localX = Math.cos(angle) * radiusX + offset;
        double localZ = Math.sin(angle) * radiusZ;
        return new Point(centerX + wind.crossX * localX + wind.directionX * localZ,
                centerZ + wind.crossZ * localX + wind.directionZ * localZ);
    }

    private static void emitGradientQuad(BufferBuilder buffer, Matrix4f pose,
                                         double x0, double y0, double z0,
                                         double x1, double y1, double z1,
                                         double x2, double y2, double z2,
                                         double x3, double y3, double z3,
                                         float[] lowerColor, float[] upperColor, float alpha) {
        buffer.addVertex(pose, (float) x0, (float) y0, (float) z0)
                .setColor(lowerColor[0], lowerColor[1], lowerColor[2], alpha);
        buffer.addVertex(pose, (float) x1, (float) y1, (float) z1)
                .setColor(lowerColor[0], lowerColor[1], lowerColor[2], alpha);
        buffer.addVertex(pose, (float) x2, (float) y2, (float) z2)
                .setColor(upperColor[0], upperColor[1], upperColor[2], alpha);
        buffer.addVertex(pose, (float) x3, (float) y3, (float) z3)
                .setColor(upperColor[0], upperColor[1], upperColor[2], alpha);
    }

    private static void emitQuad(BufferBuilder buffer, Matrix4f pose,
                                 double x0, double y0, double z0,
                                 double x1, double y1, double z1,
                                 double x2, double y2, double z2,
                                 double x3, double y3, double z3,
                                 float[] color, float opacity,
                                 double a0, double a1, double a2, double a3) {
        buffer.addVertex(pose, (float) x0, (float) y0, (float) z0)
                .setColor(color[0], color[1], color[2], opacity * (float) a0);
        buffer.addVertex(pose, (float) x1, (float) y1, (float) z1)
                .setColor(color[0], color[1], color[2], opacity * (float) a1);
        buffer.addVertex(pose, (float) x2, (float) y2, (float) z2)
                .setColor(color[0], color[1], color[2], opacity * (float) a2);
        buffer.addVertex(pose, (float) x3, (float) y3, (float) z3)
                .setColor(color[0], color[1], color[2], opacity * (float) a3);
    }

    private static float[] topColor(CloudLayer layer, WeatherSnapshot weather, long dayTime) {
        float daylight = daylight(dayTime);
        float brightness = 0.92F * daylight;
        if (layer.type() == CloudType.NIMBOSTRATUS || layer.type() == CloudType.ALTOSTRATUS) {
            brightness *= 0.76F;
        }
        if (weather.weather().isConvective()) {
            brightness *= 0.83F;
        }
        return new float[]{brightness * 0.98F, brightness * 0.99F, brightness};
    }

    private static float[] undersideColor(CloudLayer layer, WeatherSnapshot weather, long dayTime) {
        float daylight = daylight(dayTime);
        float shade;
        if (weather.weather().isConvective()) {
            shade = 0.34F;
        } else if (layer.type() == CloudType.NIMBOSTRATUS) {
            shade = 0.40F;
        } else if (layer.type() == CloudType.ALTOSTRATUS || layer.type() == CloudType.STRATUS) {
            shade = 0.52F;
        } else {
            shade = 0.63F;
        }
        shade *= 0.72F + daylight * 0.28F;
        return new float[]{shade * 0.90F, shade * 0.93F, shade * 0.98F};
    }

    private static float daylight(long dayTime) {
        long time = Math.floorMod(dayTime, 24_000L);
        double angle = time / 24_000.0 * Math.PI * 2.0;
        return (float) (0.50 + Math.max(0.0, Math.sin(angle)) * 0.50);
    }

    private static float[] mix(float[] from, float[] to, float amount) {
        return new float[]{
                from[0] + (to[0] - from[0]) * amount,
                from[1] + (to[1] - from[1]) * amount,
                from[2] + (to[2] - from[2]) * amount
        };
    }

    private static double valueNoise(double x, double z, int seed) {
        int x0 = (int) Math.floor(x);
        int z0 = (int) Math.floor(z);
        double fx = fade(x - x0);
        double fz = fade(z - z0);
        double a = hash(x0, z0, seed);
        double b = hash(x0 + 1, z0, seed);
        double c = hash(x0, z0 + 1, seed);
        double d = hash(x0 + 1, z0 + 1, seed);
        return lerp(lerp(a, b, fx), lerp(c, d, fx), fz);
    }

    private static double hash(int x, int z, int seed) {
        long value = (long) x * 0x9E3779B97F4A7C15L
                ^ (long) z * 0xC2B2AE3D27D4EB4FL
                ^ (long) seed * 0x165667B19E3779F9L;
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        value ^= value >>> 31;
        return (value >>> 11) * 0x1.0p-53;
    }

    private static double fade(double value) {
        return value * value * value * (value * (value * 6.0 - 15.0) + 10.0);
    }

    private static double lerp(double a, double b, double amount) {
        return a + (b - a) * amount;
    }

    private static double smoothstep(double edge0, double edge1, double value) {
        if (edge0 == edge1) return value < edge0 ? 0.0 : 1.0;
        double t = clamp((value - edge0) / (edge1 - edge0), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    private static double desiredCellSize(int quality) {
        return switch (quality) {
            case 1 -> 64.0;
            case 3 -> 38.0;
            case 4 -> 32.0;
            default -> 48.0;
        };
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private static double unit(int x, int z, int seed) {
        return hash(x, z, seed);
    }

    private record Point(double x, double z) {}

    private record WindBasis(double directionX, double directionZ, double crossX, double crossZ) {
        private static WindBasis from(WeatherSnapshot weather) {
            double speed = Math.max(0.001, weather.windSpeed());
            double x = weather.windX() / speed;
            double z = weather.windZ() / speed;
            return new WindBasis(x, z, -z, x);
        }
    }
}
