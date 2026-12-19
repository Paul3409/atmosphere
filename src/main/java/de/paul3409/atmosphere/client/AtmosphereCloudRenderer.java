package de.paul3409.atmosphere.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import de.paul3409.atmosphere.weather.CloudType;
import de.paul3409.atmosphere.weather.WeatherSnapshot;
import de.paul3409.atmosphere.weather.WeatherSimulation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import org.joml.Matrix4f;

/**
 * Noise-sculpted 3D cloud formations.
 *
 * Each weather cell builds an irregular surface from displaced spherical
 * lobes. Layer clouds use broad, flattened formations; convective clouds use
 * stacked towers and anvils. This is a geometry-density approximation, not a
 * ray-marched volumetric shader.
 */
public final class AtmosphereCloudRenderer {
    private static final int GRID = 7;
    private static final int HALF_GRID = GRID / 2;
    private static final int SPACING = 80;
    private static final long SAMPLE_INTERVAL = 20L;
    private static final WeatherSnapshot[][] FIELD = new WeatherSnapshot[GRID][GRID];

    private static ClientLevel cachedLevel;
    private static int cachedTileX = Integer.MIN_VALUE;
    private static int cachedTileZ = Integer.MIN_VALUE;
    private static long cachedTime = Long.MIN_VALUE;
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
        if (!AtmosphereClientState.customCloudsEnabled) return;

        int centerTileX = Math.floorDiv((int) Math.floor(camX), SPACING);
        int centerTileZ = Math.floorDiv((int) Math.floor(camZ), SPACING);
        long gameTime = level.getGameTime();
        if (level != cachedLevel || centerTileX != cachedTileX || centerTileZ != cachedTileZ
                || gameTime - cachedTime >= SAMPLE_INTERVAL || cachedTime == Long.MIN_VALUE) {
            refreshField(level, centerTileX, centerTileZ, gameTime);
        }

        int cellCount = 0;
        for (int row = 0; row < GRID; row++) {
            for (int column = 0; column < GRID; column++) {
                WeatherSnapshot sample = FIELD[row][column];
                if (sample != null && sample.cloudCover() >= 0.16
                        && sample.cloud() != CloudType.NONE) {
                    cellCount++;
                }
            }
        }
        visibleCellCount = cellCount;
        renderInvocations++;
        if (cellCount == 0) return;

        BufferBuilder buffer = Tesselator.getInstance().begin(
                VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        double elapsed = gameTime + partialTick;
        int quality = AtmosphereClientState.cloudQuality;

        for (int row = 0; row < GRID; row++) {
            for (int column = 0; column < GRID; column++) {
                WeatherSnapshot sample = FIELD[row][column];
                if (sample == null || sample.cloudCover() < 0.16
                        || sample.cloud() == CloudType.NONE) continue;

                int tileX = cachedTileX + column - HALF_GRID;
                int tileZ = cachedTileZ + row - HALF_GRID;
                double windSpeed = Math.max(0.1, sample.windSpeed());
                double phase = elapsed * 0.00055 + tileX * 0.11 + tileZ * 0.09;
                double sway = Math.sin(phase) * (1.0 + Math.min(3.0, windSpeed * 0.10));
                double worldX = tileX * (double) SPACING + jitter(tileX, tileZ, 11) * 15.0;
                double worldZ = tileZ * (double) SPACING + jitter(tileX, tileZ, 17) * 15.0;
                worldX += sample.windX() / windSpeed * sway;
                worldZ += sample.windZ() / windSpeed * sway;

                double cover = clamp(sample.cloudCover(), 0.0, 1.0);
                double scale = 0.78 + cover * 0.52;
                float alpha = (float) clamp(0.46 + cover * 0.42, 0.0, 0.88);
                float[] tint = cloudTint(sample, level.getDayTime());
                addFormation(buffer, pose, worldX - camX, cloudBase(sample.cloud()) - camY,
                        worldZ - camZ, tileX, tileZ, sample, scale, alpha, tint, quality);
            }
        }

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

    private static void refreshField(ClientLevel level, int centerX, int centerZ, long time) {
        for (int row = 0; row < GRID; row++) {
            for (int column = 0; column < GRID; column++) {
                int tileX = centerX + column - HALF_GRID;
                int tileZ = centerZ + row - HALF_GRID;
                FIELD[row][column] = WeatherSimulation.sample(
                        level, new BlockPos(tileX * SPACING, 0, tileZ * SPACING), time);
            }
        }
        cachedLevel = level;
        cachedTileX = centerX;
        cachedTileZ = centerZ;
        cachedTime = time;
    }

    private static void addFormation(BufferBuilder buffer, Matrix4f pose,
                                     double x, double y, double z, int tileX, int tileZ,
                                     WeatherSnapshot sample, double scale, float alpha,
                                     float[] tint, int quality) {
        CloudType type = sample.cloud();
        double seed = tileX * 0.73 + tileZ * 1.17;

        if (type.isHighLevel()) {
            double streakScale = type == CloudType.CIRRUS ? 1.9 : 1.45;
            addNoisyLobe(buffer, pose, x, y + 23, z,
                    40 * scale * streakScale, 2.8 * scale, 12 * scale,
                    tint, alpha * 0.54F, seed + 2.0, quality, false);
            addNoisyLobe(buffer, pose, x - 18, y + 26, z + 10,
                    26 * scale * streakScale, 2.0 * scale, 8 * scale,
                    tint, alpha * 0.40F, seed + 4.0, quality, false);
            addNoisyLobe(buffer, pose, x + 17, y + 20, z - 11,
                    23 * scale * streakScale, 1.7 * scale, 7 * scale,
                    tint, alpha * 0.35F, seed + 7.0, quality, false);
            return;
        }

        if (type.isLayered()) {
            boolean stormSheet = type == CloudType.NIMBOSTRATUS;
            double width = stormSheet ? 53 : 47;
            double depth = stormSheet ? 43 : 39;
            double thickness = type == CloudType.STRATUS ? 5.2
                    : stormSheet ? 8.0 : 7.0;
            addNoisyLobe(buffer, pose, x, y + 4, z,
                    width * scale, thickness * scale, depth * scale,
                    tint, alpha * 0.86F, seed + 1.0, quality, stormSheet);
            addNoisyLobe(buffer, pose, x + 20, y + 6, z - 12,
                    width * 0.68 * scale, thickness * 0.82 * scale,
                    depth * 0.72 * scale, tint, alpha * 0.68F, seed + 3.0, quality, stormSheet);
            addNoisyLobe(buffer, pose, x - 19, y + 5, z + 15,
                    width * 0.62 * scale, thickness * 0.76 * scale,
                    depth * 0.66 * scale, tint, alpha * 0.60F, seed + 5.0, quality, stormSheet);
            return;
        }

        if (type == CloudType.ANVIL) {
            // Broad, flattened top spreading away from a vigorous central tower.
            addNoisyLobe(buffer, pose, x, y + 7, z, 29 * scale, 12 * scale,
                    25 * scale, tint, alpha * 0.94F, seed + 1.0, quality, true);
            addNoisyLobe(buffer, pose, x - 4, y + 31, z + 2, 20 * scale, 27 * scale,
                    18 * scale, tint, alpha * 0.96F, seed + 2.0, quality, true);
            addNoisyLobe(buffer, pose, x + 1, y + 63, z, 25 * scale, 9 * scale,
                    22 * scale, tint, alpha * 0.93F, seed + 3.0, quality, true);
            addNoisyLobe(buffer, pose, x - 20, y + 68, z + 4, 28 * scale, 5 * scale,
                    16 * scale, tint, alpha * 0.86F, seed + 4.0, quality, true);
            addNoisyLobe(buffer, pose, x + 24, y + 67, z - 7, 24 * scale, 4.5 * scale,
                    15 * scale, tint, alpha * 0.82F, seed + 5.0, quality, true);
            return;
        }

        if (type == CloudType.CUMULONIMBUS) {
            addNoisyLobe(buffer, pose, x, y + 7, z, 33 * scale, 13 * scale,
                    28 * scale, tint, alpha * 0.94F, seed + 1.0, quality, true);
            addNoisyLobe(buffer, pose, x - 5, y + 28, z + 1, 21 * scale, 26 * scale,
                    19 * scale, tint, alpha * 0.96F, seed + 2.0, quality, true);
            addNoisyLobe(buffer, pose, x + 3, y + 57, z - 2, 22 * scale, 27 * scale,
                    18 * scale, tint, alpha * 0.96F, seed + 3.0, quality, true);
            addNoisyLobe(buffer, pose, x + 2, y + 88, z, 31 * scale, 6.0 * scale,
                    23 * scale, tint, alpha * 0.91F, seed + 4.0, quality, true);
            if (quality >= 3) {
                addNoisyLobe(buffer, pose, x - 22, y + 86, z + 3, 25 * scale,
                        4.2 * scale, 15 * scale, tint, alpha * 0.82F, seed + 5.0, quality, true);
            }
            return;
        }

        if (type == CloudType.TOWERING_CUMULUS) {
            addNoisyLobe(buffer, pose, x, y + 5, z, 34 * scale, 12 * scale,
                    28 * scale, tint, alpha * 0.88F, seed + 1.0, quality, false);
            addNoisyLobe(buffer, pose, x - 3, y + 22, z + 1, 19 * scale, 19 * scale,
                    17 * scale, tint, alpha * 0.92F, seed + 2.0, quality, false);
            addNoisyLobe(buffer, pose, x + 2, y + 46, z - 2, 16 * scale, 20 * scale,
                    15 * scale, tint, alpha * 0.90F, seed + 3.0, quality, false);
            if (quality >= 3) {
                addNoisyLobe(buffer, pose, x - 9, y + 66, z + 4, 12 * scale,
                        13 * scale, 12 * scale, tint, alpha * 0.86F, seed + 4.0, quality, false);
            }
            return;
        }

        // Cumulus and altocumulus: a connected base with non-uniform cauliflower turrets.
        boolean alto = type == CloudType.ALTOCUMULUS;
        addNoisyLobe(buffer, pose, x, y + 3, z, 34 * scale, 9.0 * scale,
                28 * scale, tint, alpha * 0.78F, seed + 1.0, quality, false);
        int lobes = (alto ? 4 : 5) + Math.max(0, quality - 2);
        for (int lobe = 0; lobe < lobes; lobe++) {
            double angle = lobe * 2.399963229728653 + jitter(tileX, tileZ, lobe + 31);
            double distance = 7.0 + unit(tileX, tileZ, lobe + 41) * 12.0;
            double px = x + Math.cos(angle) * distance;
            double pz = z + Math.sin(angle) * distance;
            double radius = (alto ? 11.0 : 13.0) + unit(tileX, tileZ, lobe + 53) * 8.0;
            double height = (alto ? 6.0 : 9.0) + sample.instability() * 5.0;
            double py = y + 8.0 + unit(tileX, tileZ, lobe + 67) * 7.0;
            addNoisyLobe(buffer, pose, px, py, pz, radius * scale,
                    height * scale, radius * 0.86 * scale, tint,
                    alpha * 0.88F, seed + lobe + 9.0, quality, false);
        }
    }

    private static void addNoisyLobe(BufferBuilder buffer, Matrix4f pose,
                                     double centerX, double centerY, double centerZ,
                                     double radiusX, double radiusY, double radiusZ,
                                     float[] tint, float alpha, double seed,
                                     int quality, boolean stormCloud) {
        int rings = 7 + quality;
        int segments = 12 + quality * 3;
        for (int ring = 0; ring < rings; ring++) {
            double latitude0 = -Math.PI / 2.0 + Math.PI * ring / rings;
            double latitude1 = -Math.PI / 2.0 + Math.PI * (ring + 1) / rings;
            for (int segment = 0; segment < segments; segment++) {
                double longitude0 = Math.PI * 2.0 * segment / segments;
                double longitude1 = Math.PI * 2.0 * (segment + 1) / segments;
                addNoisyVertex(buffer, pose, centerX, centerY, centerZ,
                        radiusX, radiusY, radiusZ, latitude0, longitude0,
                        tint, alpha, seed, stormCloud);
                addNoisyVertex(buffer, pose, centerX, centerY, centerZ,
                        radiusX, radiusY, radiusZ, latitude0, longitude1,
                        tint, alpha, seed, stormCloud);
                addNoisyVertex(buffer, pose, centerX, centerY, centerZ,
                        radiusX, radiusY, radiusZ, latitude1, longitude1,
                        tint, alpha, seed, stormCloud);
                addNoisyVertex(buffer, pose, centerX, centerY, centerZ,
                        radiusX, radiusY, radiusZ, latitude1, longitude0,
                        tint, alpha, seed, stormCloud);
            }
        }
    }

    private static void addNoisyVertex(BufferBuilder buffer, Matrix4f pose,
                                       double cx, double cy, double cz,
                                       double rx, double ry, double rz,
                                       double latitude, double longitude,
                                       float[] tint, float alpha, double seed,
                                       boolean stormCloud) {
        double horizontal = Math.cos(latitude);
        double nx = horizontal * Math.cos(longitude);
        double ny = Math.sin(latitude);
        double nz = horizontal * Math.sin(longitude);

        double broad = noise3(nx * 2.8 + seed, ny * 2.5 - seed * 0.17, nz * 2.8 + seed * 0.31);
        double medium = noise3(nx * 6.4 - seed * 0.23, ny * 5.8 + seed, nz * 6.4 + seed * 0.11);
        double fine = noise3(nx * 13.0 + seed * 0.13, ny * 11.0 - seed, nz * 13.0);
        double displacement = 1.0 + broad * 0.16 + medium * 0.075 + fine * 0.025;
        double bottomFlatten = ny < 0.0 ? 1.0 + ny * 0.12 : 1.0;
        double topBillow = ny > 0.15 ? 1.0 + ny * 0.055 : 1.0;

        double px = cx + nx * rx * displacement;
        double py = cy + ny * ry * displacement * bottomFlatten * topBillow;
        double pz = cz + nz * rz * displacement;

        float upperLight = (float) (0.76 + Math.max(0.0, ny) * 0.27);
        float lowerDark = (float) (Math.max(0.0, -ny) * (stormCloud ? 0.43 : 0.23));
        float turbulenceShade = (float) (0.96 + broad * 0.055 + medium * 0.025);
        float shade = Math.max(0.30F, (upperLight - lowerDark) * turbulenceShade);

        buffer.addVertex(pose, (float) px, (float) py, (float) pz)
                .setColor(tint[0] * shade, tint[1] * shade, tint[2] * shade,
                        alpha * (float) (0.91 + Math.max(0.0, ny) * 0.09));
    }

    private static double cloudBase(CloudType type) {
        return switch (type) {
            case CIRRUS, CIRROSTRATUS -> 212.0;
            case ALTOCUMULUS, ALTOSTRATUS -> 188.0;
            case STRATUS, STRATOCUMULUS -> 160.0;
            case NIMBOSTRATUS -> 145.0;
            case TOWERING_CUMULUS, CUMULONIMBUS, ANVIL -> 137.0;
            case CUMULUS -> 165.0;
            case NONE -> 192.0;
        };
    }

    private static float[] cloudTint(WeatherSnapshot sample, long dayTime) {
        boolean storm = sample.weather().isConvective()
                || sample.cloud() == CloudType.NIMBOSTRATUS;
        float top = storm ? 0.77F : 0.96F;
        long time = Math.floorMod(dayTime, 24_000L);
        double sun = Math.max(0.0, Math.sin(time / 24_000.0 * Math.PI * 2.0));
        float daylight = (float) (0.58 + sun * 0.42);
        float shade = top * daylight;
        if (sample.weather().isConvective()) {
            shade *= 0.82F;
        } else if (sample.cloudCover() > 0.84) {
            shade *= 0.91F;
        }
        return new float[]{shade, shade * 1.015F, shade * 1.045F};
    }

    private static double noise3(double x, double y, double z) {
        double a = Math.sin(x * 1.71 + Math.cos(z * 1.13 + y * 0.27));
        double b = Math.cos(y * 1.93 + Math.sin(x * 0.83 - z * 0.41));
        double c = Math.sin(z * 1.57 + x * 0.63 + y * 0.91);
        return (a * 0.46 + b * 0.34 + c * 0.20);
    }

    private static double jitter(int x, int z, int salt) {
        return unit(x, z, salt) * 2.0 - 1.0;
    }

    private static double unit(int x, int z, int salt) {
        long value = (long) x * 0x9E3779B97F4A7C15L
                ^ (long) z * 0xC2B2AE3D27D4EB4FL
                ^ (long) salt * 0x165667B19E3779F9L;
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        value ^= value >>> 31;
        return (value >>> 11) * 0x1.0p-53;
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
