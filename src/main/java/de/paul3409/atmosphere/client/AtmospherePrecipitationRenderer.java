package de.paul3409.atmosphere.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import de.paul3409.atmosphere.weather.WeatherSnapshot;
import de.paul3409.atmosphere.weather.WeatherType;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import org.joml.Matrix4f;

/**
 * Local precipitation particles plus irregular connected rain curtains.
 * Curtain opacity is driven by a 2D density field rather than parallel
 * full-height ribbons. Virga lowers and fades the curtain's bottom edge.
 */
public final class AtmospherePrecipitationRenderer {
    private static final int CURTAIN_COLUMNS = 42;
    private static final int CURTAIN_ROWS = 18;

    private AtmospherePrecipitationRenderer() {}

    public static void render(ClientLevel level, Matrix4f pose,
                              double cameraX, double cameraY, double cameraZ) {
        WeatherSnapshot weather = AtmosphereClientState.current();
        if (weather == null || !AtmosphereClientState.precipitationEnabled
                || !weather.weather().hasPrecipitation() || weather.precipitation() < 0.08) {
            return;
        }

        int density = AtmosphereClientState.densityFor(weather.weather());
        if (density <= 0) return;

        renderLocalParticles(level, pose, cameraX, cameraY, cameraZ, weather, density);

        boolean rainLike = weather.weather() != WeatherType.SNOW;
        boolean virga = AtmosphereClientState.virgaEnabled
                && rainLike
                && (weather.relativeHumidity() < 0.82 || weather.precipitation() < 0.48);
        if (AtmosphereClientState.rainCurtainsEnabled && rainLike && weather.precipitation() > 0.2
                || virga) {
            renderCurtains(level, pose, cameraX, cameraY, cameraZ, weather, density, virga);
        }
    }

    private static void renderCurtains(ClientLevel level, Matrix4f pose,
                                       double cameraX, double cameraY, double cameraZ,
                                       WeatherSnapshot weather, int density, boolean virga) {
        BufferBuilder buffer = Tesselator.getInstance().begin(
                VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        WindBasis wind = WindBasis.from(weather);
        int bands = weather.weather().isConvective() ? 2 : 1;
        double halfWidth = weather.weather().isConvective() ? 250.0 : 210.0;
        double cloudBase = weather.weather().isConvective() ? 150.0 : 166.0;
        double topY = Math.min(cloudBase, Math.max(cameraY + 28.0, cloudBase - 3.0));
        long tick = level.getGameTime();
        int emitted = 0;

        for (int band = 0; band < bands; band++) {
            double forward = 82.0 + band * 96.0;
            double centerX = cameraX + wind.directionX * forward;
            double centerZ = cameraZ + wind.directionZ * forward;
            double[][] xs = new double[CURTAIN_COLUMNS + 1][CURTAIN_ROWS + 1];
            double[][] ys = new double[CURTAIN_COLUMNS + 1][CURTAIN_ROWS + 1];
            double[][] zs = new double[CURTAIN_COLUMNS + 1][CURTAIN_ROWS + 1];
            float[][] alphas = new float[CURTAIN_COLUMNS + 1][CURTAIN_ROWS + 1];

            for (int column = 0; column <= CURTAIN_COLUMNS; column++) {
                double lateral = ((double) column / CURTAIN_COLUMNS * 2.0 - 1.0) * halfWidth;
                double lateralNoise = valueNoise(lateral * 0.012, band * 1.7 + tick * 0.001,
                        0x41 + band) - 0.5;
                double curtainX = centerX + wind.crossX * (lateral + lateralNoise * 17.0);
                double curtainZ = centerZ + wind.crossZ * (lateral + lateralNoise * 17.0);
                int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        (int) Math.floor(curtainX), (int) Math.floor(curtainZ));

                double evaporationHeight = virga
                        ? 22.0 + (0.82 - weather.relativeHumidity()) * 170.0
                        + Math.max(0.0, 0.50 - weather.precipitation()) * 45.0
                        : 1.0;
                double bottomY = groundY + evaporationHeight;
                bottomY = Math.min(bottomY, topY - 5.0);

                for (int row = 0; row <= CURTAIN_ROWS; row++) {
                    double vertical = (double) row / CURTAIN_ROWS;
                    double y = bottomY + (topY - bottomY) * vertical;
                    double turbulence = valueNoise(lateral * 0.009 + tick * 0.0014,
                            vertical * 5.0 + band * 2.1, 0x71 + band);
                    double fine = valueNoise(lateral * 0.035 - tick * 0.002,
                            vertical * 11.0, 0xA3 + band);
                    double lateralWarp = (turbulence - 0.5) * 13.0 + (fine - 0.5) * 4.0;
                    double depthWarp = (valueNoise(lateral * 0.018, vertical * 4.2 + tick * 0.001,
                            0xB7 + band) - 0.5) * 22.0;
                    double windLean = weather.windSpeed() * vertical * 0.32;
                    xs[column][row] = curtainX + wind.crossX * lateralWarp
                            + wind.directionX * (depthWarp + windLean);
                    zs[column][row] = curtainZ + wind.crossZ * lateralWarp
                            + wind.directionZ * (depthWarp + windLean);
                    ys[column][row] = y;

                    double field = turbulence * 0.66 + fine * 0.34;
                    double cloudEdge = Math.min(1.0,
                            Math.min(column / 4.0, (CURTAIN_COLUMNS - column) / 4.0));
                    double fieldMask = smoothstep(0.19, 0.77, field) * cloudEdge;
                    double verticalFade = virga
                            ? Math.pow(Math.max(0.0, vertical), 0.38) : 0.75 + vertical * 0.25;
                    double baseAlpha = 0.11 + weather.precipitation() * 0.13;
                    if (weather.weather().isConvective()) baseAlpha *= 1.23;
                    if (weather.weather() == WeatherType.SLEET) baseAlpha *= 0.78;
                    alphas[column][row] = (float) Math.max(0.0,
                            baseAlpha * fieldMask * verticalFade * (0.75 + density * 0.08));
                }
            }

            float[] color = curtainColor(weather);
            for (int column = 0; column < CURTAIN_COLUMNS; column++) {
                for (int row = 0; row < CURTAIN_ROWS; row++) {
                    float a00 = alphas[column][row];
                    float a10 = alphas[column + 1][row];
                    float a11 = alphas[column + 1][row + 1];
                    float a01 = alphas[column][row + 1];
                    if (a00 + a10 + a11 + a01 < 0.035F) continue;

                    addCurtainQuad(buffer, pose,
                            xs[column][row] - cameraX, ys[column][row] - cameraY, zs[column][row] - cameraZ,
                            xs[column + 1][row] - cameraX, ys[column + 1][row] - cameraY,
                            zs[column + 1][row] - cameraZ,
                            xs[column + 1][row + 1] - cameraX, ys[column + 1][row + 1] - cameraY,
                            zs[column + 1][row + 1] - cameraZ,
                            xs[column][row + 1] - cameraX, ys[column][row + 1] - cameraY,
                            zs[column][row + 1] - cameraZ,
                            color, a00, a10, a11, a01);
                    emitted++;
                }
            }
        }

        if (emitted == 0) return;
        draw(buffer);
    }

    private static float[] curtainColor(WeatherSnapshot weather) {
        if (weather.weather() == WeatherType.HAIL) return new float[]{0.52F, 0.60F, 0.70F};
        if (weather.weather() == WeatherType.SLEET) return new float[]{0.62F, 0.72F, 0.82F};
        if (weather.weather().isConvective()) return new float[]{0.42F, 0.49F, 0.58F};
        return new float[]{0.60F, 0.70F, 0.80F};
    }

    private static void addCurtainQuad(BufferBuilder buffer, Matrix4f pose,
                                       double x0, double y0, double z0,
                                       double x1, double y1, double z1,
                                       double x2, double y2, double z2,
                                       double x3, double y3, double z3,
                                       float[] color, float a0, float a1, float a2, float a3) {
        buffer.addVertex(pose, (float) x0, (float) y0, (float) z0)
                .setColor(color[0], color[1], color[2], a0);
        buffer.addVertex(pose, (float) x1, (float) y1, (float) z1)
                .setColor(color[0], color[1], color[2], a1);
        buffer.addVertex(pose, (float) x2, (float) y2, (float) z2)
                .setColor(color[0], color[1], color[2], a2);
        buffer.addVertex(pose, (float) x3, (float) y3, (float) z3)
                .setColor(color[0], color[1], color[2], a3);
    }

    /**
     * Camera-local rain, snow, sleet and hail meshes. Geometry size is
     * independent of Minecraft's tiny default weather particles.
     */
    private static void renderLocalParticles(ClientLevel level, Matrix4f pose,
                                             double cameraX, double cameraY, double cameraZ,
                                             WeatherSnapshot weather, int density) {
        BufferBuilder buffer = Tesselator.getInstance().begin(
                VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int sizeOption = AtmosphereClientState.particleSize;
        double scale = switch (sizeOption) {
            case 1 -> 0.72;
            case 3 -> 1.28;
            case 4 -> 1.62;
            default -> 1.0;
        };
        int count = (int) Math.round((18 + density * 22) * weather.precipitation());
        int radius = 19 + density * 2;
        long tick = level.getGameTime();
        double windSpeed = Math.max(0.1, weather.windSpeed());
        double windX = weather.windX() / windSpeed;
        double windZ = weather.windZ() / windSpeed;
        double rightX = -windZ;
        double rightZ = windX;
        boolean snow = weather.weather() == WeatherType.SNOW;
        boolean sleet = weather.weather() == WeatherType.SLEET;
        boolean hail = weather.weather() == WeatherType.HAIL;
        int emitted = 0;

        for (int i = 0; i < count; i++) {
            double rx = (noise(i, 11, 0x31) * 2.0 - 1.0) * radius;
            double rz = (noise(i, 17, 0x53) * 2.0 - 1.0) * radius;
            double speed = snow ? 0.20 + noise(i, 23, 0x71) * 0.18
                    : hail ? 0.75 + noise(i, 23, 0x71) * 0.65
                    : 0.95 + noise(i, 23, 0x71) * 0.55;
            double fallRange = 34.0;
            double fall = (tick * speed * 0.055 + noise(i, 29, 0x93) * fallRange) % fallRange;
            double x = cameraX + rx + windX * (tick * 0.002 + fall * 0.12);
            double z = cameraZ + rz + windZ * (tick * 0.002 + fall * 0.12);
            double y = cameraY + 17.0 - fall;
            if (y < cameraY - 14.0 || y > cameraY + 20.0) continue;

            float alpha = (float) (0.62 + noise(i, 31, 0xA7) * 0.32);
            if (snow || (sleet && (i & 1) == 1)) {
                double flake = (0.25 + noise(i, 37, 0xB9) * 0.21) * scale;
                double rotation = noise(i, 41, 0xC1) * Math.PI * 2.0;
                double wobble = Math.sin(tick * 0.07 + i * 0.9) * 0.16;
                addLocalQuad(buffer, pose,
                        x - cameraX, y - cameraY, z - cameraZ,
                        rightX * flake, rightZ * flake,
                        Math.sin(rotation) * flake * 0.42 + wobble,
                        Math.cos(rotation) * flake * 0.42,
                        new float[]{0.80F, 0.88F, 0.96F}, alpha);
                addLocalQuad(buffer, pose,
                        x - cameraX, y - cameraY, z - cameraZ,
                        Math.cos(rotation) * flake * 0.42,
                        Math.sin(rotation) * flake * 0.42,
                        rightX * flake, rightZ * flake,
                        new float[]{0.88F, 0.93F, 1.0F}, alpha * 0.92F);
                emitted += 2;
            } else if (hail) {
                double pellet = (0.20 + noise(i, 43, 0xD3) * 0.19) * scale;
                addHailDiamond(buffer, pose, x - cameraX, y - cameraY, z - cameraZ,
                        pellet, alpha);
                emitted += 4;
            } else {
                double streakWidth = (0.075 + noise(i, 47, 0xE5) * 0.055) * scale;
                double streakLength = (1.15 + noise(i, 53, 0xF7) * 1.0) * scale;
                double lean = weather.windSpeed() * 0.012;
                addLocalQuad(buffer, pose,
                        x - cameraX, y - cameraY, z - cameraZ,
                        rightX * streakWidth, rightZ * streakWidth,
                        lean, -streakLength,
                        sleet ? new float[]{0.67F, 0.80F, 0.89F}
                                : new float[]{0.58F, 0.70F, 0.81F},
                        alpha * 0.88F);
                emitted++;
            }
        }

        if (emitted > 0) draw(buffer);
    }

    private static void addLocalQuad(BufferBuilder buffer, Matrix4f pose,
                                     double x, double y, double z,
                                     double ax, double az, double bx, double by,
                                     float[] color, float alpha) {
        buffer.addVertex(pose, (float) (x - ax - bx), (float) (y - by), (float) (z - az))
                .setColor(color[0], color[1], color[2], alpha);
        buffer.addVertex(pose, (float) (x + ax - bx), (float) (y - by), (float) (z + az))
                .setColor(color[0], color[1], color[2], alpha);
        buffer.addVertex(pose, (float) (x + ax + bx), (float) (y + by), (float) (z + az))
                .setColor(color[0], color[1], color[2], alpha);
        buffer.addVertex(pose, (float) (x - ax + bx), (float) (y + by), (float) (z - az))
                .setColor(color[0], color[1], color[2], alpha);
    }

    private static void addHailDiamond(BufferBuilder buffer, Matrix4f pose,
                                       double x, double y, double z, double radius, float alpha) {
        float[] ice = {0.70F, 0.83F, 0.94F};
        float[] highlight = {0.96F, 0.99F, 1.0F};
        double top = y + radius;
        double bottom = y - radius;
        double[][] ring = {
                {x + radius, y, z}, {x, y, z + radius},
                {x - radius, y, z}, {x, y, z - radius}
        };
        for (int i = 0; i < 4; i++) {
            double[] a = ring[i];
            double[] b = ring[(i + 1) % 4];
            buffer.addVertex(pose, (float) x, (float) top, (float) z)
                    .setColor(highlight[0], highlight[1], highlight[2], alpha);
            buffer.addVertex(pose, (float) a[0], (float) a[1], (float) a[2])
                    .setColor(highlight[0], highlight[1], highlight[2], alpha);
            buffer.addVertex(pose, (float) b[0], (float) b[1], (float) b[2])
                    .setColor(ice[0], ice[1], ice[2], alpha);
            buffer.addVertex(pose, (float) x, (float) bottom, (float) z)
                    .setColor(ice[0], ice[1], ice[2], alpha);
        }
    }

    private static double noise(int x, int z, int seed) {
        long value = (long) x * 0x9E3779B97F4A7C15L
                ^ (long) z * 0xC2B2AE3D27D4EB4FL
                ^ (long) seed * 0x165667B19E3779F9L;
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        value ^= value >>> 31;
        return (value >>> 11) * 0x1.0p-53;
    }

    private static double valueNoise(double x, double y, int seed) {
        double broad = Math.sin(x * 1.21 + Math.cos(y * 0.71 + seed));
        double small = Math.cos(y * 1.73 - Math.sin(x * 0.63 + seed * 0.3));
        return 0.5 + broad * 0.25 + small * 0.25;
    }

    private static double smoothstep(double edge0, double edge1, double value) {
        double t = Math.max(0.0, Math.min(1.0, (value - edge0) / (edge1 - edge0)));
        return t * t * (3.0 - 2.0 * t);
    }

    private static void draw(BufferBuilder buffer) {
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

    private record WindBasis(double directionX, double directionZ, double crossX, double crossZ) {
        private static WindBasis from(WeatherSnapshot weather) {
            double speed = weather.windSpeed();
            if (speed < 0.05) return new WindBasis(0.0, 1.0, 1.0, 0.0);
            double x = weather.windX() / speed;
            double z = weather.windZ() / speed;
            return new WindBasis(x, z, -z, x);
        }
    }
}
