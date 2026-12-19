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

/** Camera-relative 3D cloud geometry sampled from Atmosphere's regional weather field. */
public final class AtmosphereCloudRenderer {
    private static final int GRID = 9;
    private static final int HALF_GRID = GRID / 2;
    private static final int SPACING = 52;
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

        int playerTileX = Math.floorDiv((int) Math.floor(camX), SPACING);
        int playerTileZ = Math.floorDiv((int) Math.floor(camZ), SPACING);
        long gameTime = level.getGameTime();
        if (level != cachedLevel || playerTileX != cachedTileX || playerTileZ != cachedTileZ
                || gameTime - cachedTime >= SAMPLE_INTERVAL || cachedTime == Long.MIN_VALUE) {
            refreshField(level, playerTileX, playerTileZ, gameTime);
        }

        int cloudCells = 0;
        for (int row = 0; row < GRID; row++) {
            for (int column = 0; column < GRID; column++) {
                WeatherSnapshot sample = FIELD[row][column];
                if (sample != null && sample.cloudCover() >= 0.13) cloudCells++;
            }
        }
        visibleCellCount = cloudCells;
        renderInvocations++;
        if (cloudCells == 0) return;

        BufferBuilder buffer = Tesselator.getInstance().begin(
                VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        double elapsed = gameTime + partialTick;

        for (int row = 0; row < GRID; row++) {
            for (int column = 0; column < GRID; column++) {
                WeatherSnapshot sample = FIELD[row][column];
                if (sample == null || sample.cloudCover() < 0.13) continue;

                int tileX = cachedTileX + column - HALF_GRID;
                int tileZ = cachedTileZ + row - HALF_GRID;
                double worldX = tileX * (double) SPACING + jitter(tileX, tileZ, 11) * 13.0;
                double worldZ = tileZ * (double) SPACING + jitter(tileX, tileZ, 17) * 13.0;
                // Cloud positions are world-anchored. Never multiply wind by total world age:
                // that made clouds drift thousands of blocks away after a few in-game days.
                // A small bounded sway gives the formations visible wind motion without runaway drift.
                double windSpeed = Math.max(0.1, sample.windSpeed());
                double swayPhase = elapsed * 0.0008 + tileX * 0.17 + tileZ * 0.13;
                double sway = Math.sin(swayPhase) * (1.5 + Math.min(3.0, windSpeed * 0.12));
                worldX += (sample.windX() / windSpeed) * sway;
                worldZ += (sample.windZ() / windSpeed) * sway;

                double baseY = cloudBase(sample.cloud());
                double cover = sample.cloudCover();
                double scale = 0.72 + cover * 0.60;
                float alpha = (float) clamp(0.43 + cover * 0.48, 0.0, 0.92);
                float[] tint = cloudTint(sample, level.getDayTime());

                addCloudCell(buffer, pose, worldX - camX, baseY - camY, worldZ - camZ,
                        tileX, tileZ, sample, scale, alpha, tint);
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
            RenderSystem.disableBlend();
        }
    }

    private static void refreshField(ClientLevel level, int centerX, int centerZ, long time) {
        for (int row = 0; row < GRID; row++) {
            for (int column = 0; column < GRID; column++) {
                int tileX = centerX + column - HALF_GRID;
                int tileZ = centerZ + row - HALF_GRID;
                int x = tileX * SPACING;
                int z = tileZ * SPACING;
                FIELD[row][column] = WeatherSimulation.sample(level, new BlockPos(x, 0, z), time);
            }
        }
        cachedLevel = level;
        cachedTileX = centerX;
        cachedTileZ = centerZ;
        cachedTime = time;
    }

    private static void addCloudCell(BufferBuilder buffer, Matrix4f pose,
                                     double x, double y, double z, int tileX, int tileZ,
                                     WeatherSnapshot sample, double scale, float alpha, float[] tint) {
        CloudType type = sample.cloud();
        int quality = AtmosphereClientState.cloudQuality;

        if (type == CloudType.CIRRUS || type == CloudType.CIRROSTRATUS) {
            double streak = type == CloudType.CIRRUS ? 1.55 : 1.20;
            addEllipsoid(buffer, pose, x, y + 19, z, 27 * scale * streak,
                    2.4 * scale, 9.5 * scale, tint, alpha * 0.58F);
            if (quality >= 2) {
                addEllipsoid(buffer, pose, x - 13, y + 21, z + 6, 18 * scale * streak,
                        1.7 * scale, 6 * scale, tint, alpha * 0.44F);
                addEllipsoid(buffer, pose, x + 12, y + 17, z - 5, 16 * scale * streak,
                        1.6 * scale, 5.5 * scale, tint, alpha * 0.42F);
            }
            return;
        }

        if (type == CloudType.ALTOSTRATUS || type == CloudType.STRATUS
                || type == CloudType.STRATOCUMULUS) {
            double width = type == CloudType.STRATUS ? 35 : 28;
            double thickness = type == CloudType.STRATUS ? 3.2 : 5.0;
            addEllipsoid(buffer, pose, x, y + 5, z, width * scale, thickness,
                    width * 0.78 * scale, tint, alpha * 0.72F);
            if (quality >= 2) {
                addEllipsoid(buffer, pose, x + 12, y + 8, z - 8, width * 0.68 * scale,
                        thickness * 0.82, width * 0.58 * scale, tint, alpha * 0.52F);
            }
            if (type == CloudType.STRATOCUMULUS && quality >= 3) {
                addEllipsoid(buffer, pose, x - 15, y + 11, z + 8, 15 * scale,
                        6.0 * scale, 13 * scale, tint, alpha * 0.55F);
            }
            return;
        }

        if (type == CloudType.CUMULONIMBUS || type == CloudType.ANVIL) {
            addEllipsoid(buffer, pose, x, y + 8, z, 23 * scale, 10 * scale,
                    21 * scale, tint, alpha * 0.91F);
            addEllipsoid(buffer, pose, x - 5, y + 24, z + 2, 16 * scale,
                    18 * scale, 15 * scale, tint, alpha * 0.94F);
            addEllipsoid(buffer, pose, x + 3, y + 48, z - 2, 18 * scale,
                    24 * scale, 17 * scale, tint, alpha * 0.96F);
            addEllipsoid(buffer, pose, x + 1, y + 76, z, 24 * scale,
                    5.0 * scale, 21 * scale, tint, alpha * 0.90F);
            addEllipsoid(buffer, pose, x - 13, y + 78, z + 2, 23 * scale,
                    3.7 * scale, 15 * scale, tint, alpha * 0.82F);
            if (quality >= 2) {
                addEllipsoid(buffer, pose, x + 23, y + 75, z - 7, 17 * scale,
                        3.4 * scale, 12 * scale, tint, alpha * 0.78F);
            }
            return;
        }

        int puffs = 2 + (int) Math.round(sample.cloudCover() * (quality + 1));
        for (int puff = 0; puff < puffs; puff++) {
            double angle = puff * 2.399963229728653 + jitter(tileX, tileZ, puff + 31);
            double distance = 4.0 + (puff % 3) * 5.2;
            double px = x + Math.cos(angle) * distance;
            double pz = z + Math.sin(angle) * distance;
            double width = (9.0 + unit(tileX, tileZ, puff + 41) * 8.0) * scale;
            double height = (5.0 + sample.instability() * 7.0) * scale;
            double py = y + 5 + unit(tileX, tileZ, puff + 53) * 5.0;
            addEllipsoid(buffer, pose, px, py, pz, width, height, width * 0.85,
                    tint, alpha * 0.87F);
        }

        if (type == CloudType.TOWERING_CUMULUS) {
            addEllipsoid(buffer, pose, x, y + 18, z, 12 * scale,
                    15 * scale, 12 * scale, tint, alpha * 0.91F);
            if (quality >= 2) {
                addEllipsoid(buffer, pose, x + 2, y + 36, z - 1, 13 * scale,
                        13 * scale, 12 * scale, tint, alpha * 0.88F);
            }
        }
    }

    private static void addEllipsoid(BufferBuilder buffer, Matrix4f pose,
                                     double centerX, double centerY, double centerZ,
                                     double radiusX, double radiusY, double radiusZ,
                                     float[] tint, float alpha) {
        final int rings = 6;
        final int segments = 12;
        for (int ring = 0; ring < rings; ring++) {
            double lat0 = -Math.PI / 2.0 + Math.PI * ring / rings;
            double lat1 = -Math.PI / 2.0 + Math.PI * (ring + 1) / rings;
            for (int segment = 0; segment < segments; segment++) {
                double lon0 = Math.PI * 2.0 * segment / segments;
                double lon1 = Math.PI * 2.0 * (segment + 1) / segments;
                vertex(buffer, pose, centerX, centerY, centerZ, radiusX, radiusY, radiusZ,
                        lat0, lon0, tint, alpha);
                vertex(buffer, pose, centerX, centerY, centerZ, radiusX, radiusY, radiusZ,
                        lat0, lon1, tint, alpha);
                vertex(buffer, pose, centerX, centerY, centerZ, radiusX, radiusY, radiusZ,
                        lat1, lon1, tint, alpha);
                vertex(buffer, pose, centerX, centerY, centerZ, radiusX, radiusY, radiusZ,
                        lat1, lon0, tint, alpha);
            }
        }
    }

    private static void vertex(BufferBuilder buffer, Matrix4f pose,
                              double cx, double cy, double cz,
                              double rx, double ry, double rz,
                              double latitude, double longitude, float[] tint, float alpha) {
        double horizontal = Math.cos(latitude);
        double nx = horizontal * Math.cos(longitude);
        double ny = Math.sin(latitude);
        double nz = horizontal * Math.sin(longitude);
        float shade = (float) (0.72 + Math.max(0.0, ny) * 0.28);
        buffer.addVertex(pose, (float) (cx + nx * rx), (float) (cy + ny * ry),
                        (float) (cz + nz * rz))
                .setColor(tint[0] * shade, tint[1] * shade, tint[2] * shade, alpha);
    }

    private static double cloudBase(CloudType type) {
        return switch (type) {
            case CIRRUS, CIRROSTRATUS -> 212.0;
            case ALTOSTRATUS -> 184.0;
            case STRATUS, STRATOCUMULUS -> 158.0;
            case TOWERING_CUMULUS, CUMULONIMBUS, ANVIL -> 137.0;
            case CUMULUS -> 164.0;
            case NONE -> 192.0;
        };
    }

    private static float[] cloudTint(WeatherSnapshot sample, long dayTime) {
        float darkness = sample.weather().isConvective() ? 0.55F
                : sample.cloudCover() > 0.82 ? 0.72F : 0.90F;
        long time = Math.floorMod(dayTime, 24_000L);
        double sun = Math.max(0.0, Math.sin(time / 24_000.0 * Math.PI * 2.0));
        float daylight = (float) (0.48 + sun * 0.52);
        float shade = darkness * daylight;
        return new float[]{shade, shade * 1.015F, shade * 1.04F};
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
