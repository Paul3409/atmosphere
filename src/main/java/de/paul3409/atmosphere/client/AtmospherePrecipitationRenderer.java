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
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import org.joml.Matrix4f;

/** Distant precipitation curtains and virga rendered as soft wind-driven streaks. */
public final class AtmospherePrecipitationRenderer {
    private AtmospherePrecipitationRenderer() {}

    public static void render(ClientLevel level, Matrix4f pose,
                              double cameraX, double cameraY, double cameraZ) {
        WeatherSnapshot weather = AtmosphereClientState.current();
        if (weather == null || !AtmosphereClientState.precipitationEnabled
                || !weather.weather().hasPrecipitation() || weather.precipitation() < 0.22) {
            return;
        }

        boolean storm = weather.weather().isConvective();
        boolean snow = weather.weather() == WeatherType.SNOW;
        boolean virga = AtmosphereClientState.virgaEnabled
                && (weather.relativeHumidity() < 0.82 || weather.precipitation() < 0.48);
        int density = AtmosphereClientState.densityFor(weather.weather());
        if (density == 0) return;

        renderLocalParticles(level, pose, cameraX, cameraY, cameraZ, weather, density);
        if (!AtmosphereClientState.rainCurtainsEnabled && !virga) return;

        BufferBuilder buffer = Tesselator.getInstance().begin(
                VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        WindBasis wind = WindBasis.from(weather);
        int curtains = storm ? 4 : 3;
        int streaks = 20 + density * 5;
        int segments = virga ? 9 : 6;
        int emitted = 0;
        long seed = level.getGameTime() / 4L;

        for (int curtain = 0; curtain < curtains; curtain++) {
            double forward = 55.0 + curtain * 54.0;
            double curtainCenterX = cameraX + wind.directionX * forward;
            double curtainCenterZ = cameraZ + wind.directionZ * forward;
            double halfWidth = storm ? 100.0 : 88.0;

            for (int streak = 0; streak < streaks; streak++) {
                double lateral = ((streak + 0.5) / streaks - 0.5) * halfWidth * 2.0;
                double jitter = noise(streak, curtain, (int) seed) * 3.2;
                double x = curtainCenterX + wind.crossX * (lateral + jitter);
                double z = curtainCenterZ + wind.crossZ * (lateral + jitter);

                int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        (int) Math.floor(x), (int) Math.floor(z));
                double topY = Math.max(groundY + 28.0, Math.min(cameraY + 82.0, 205.0));
                double evaporationHeight = virga
                        ? 18.0 + (0.82 - weather.relativeHumidity()) * 210.0
                        + (0.48 - weather.precipitation()) * 28.0
                        : 1.5;
                double bottomY = groundY + Math.max(1.5, evaporationHeight);
                bottomY = Math.min(bottomY, topY - 5.0);
                if (topY <= bottomY) continue;

                double width = 0.55 + noise(streak, curtain, 19) * 0.70;
                double lean = (weather.windSpeed() * 0.42) + curtain * 1.8;
                double leanX = wind.directionX * lean;
                double leanZ = wind.directionZ * lean;
                float baseAlpha = (float) (0.075 + weather.precipitation() * 0.12);
                if (storm) baseAlpha *= 1.32F;
                if (snow) baseAlpha *= 0.62F;

                for (int segment = 0; segment < segments; segment++) {
                    double t0 = segment / (double) segments;
                    double t1 = (segment + 1) / (double) segments;
                    double y0 = topY - (topY - bottomY) * t0;
                    double y1 = topY - (topY - bottomY) * t1;

                    float fade0 = virga ? (float) Math.pow(1.0 - t0, 1.55) : 1.0F;
                    float fade1 = virga ? (float) Math.pow(1.0 - t1, 1.55) : 1.0F;
                    float alpha0 = Math.max(0.012F, baseAlpha * fade0);
                    float alpha1 = Math.max(0.006F, baseAlpha * fade1);
                    float[] color = snow
                            ? new float[]{0.72F, 0.80F, 0.88F}
                            : storm ? new float[]{0.38F, 0.43F, 0.51F}
                            : new float[]{0.57F, 0.65F, 0.73F};

                    double bend0 = Math.sin(t0 * 3.7 + streak * 0.37 + seed * 0.08) * 1.4;
                    double bend1 = Math.sin(t1 * 3.7 + streak * 0.37 + seed * 0.08) * 1.4;
                    double x0 = x + leanX * t0 + wind.crossX * bend0;
                    double z0 = z + leanZ * t0 + wind.crossZ * bend0;
                    double x1 = x + leanX * t1 + wind.crossX * bend1;
                    double z1 = z + leanZ * t1 + wind.crossZ * bend1;

                    addRibbon(buffer, pose,
                            x0 - cameraX, y0 - cameraY, z0 - cameraZ,
                            x1 - cameraX, y1 - cameraY, z1 - cameraZ,
                            wind.crossX * width, wind.crossZ * width,
                            color, alpha0, alpha1);
                    emitted++;
                }
            }
        }

        if (emitted == 0) return;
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

    /**
     * Camera-local visible precipitation. These geometry particles are larger
     * than the tiny vanilla weather sprites and respond to the particle-size
     * setting, while still being advected by the local wind.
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
        boolean rain = !snow && !sleet && !hail;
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
                double flake = (0.19 + noise(i, 37, 0xB9) * 0.18) * scale;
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
                double pellet = (0.16 + noise(i, 43, 0xD3) * 0.16) * scale;
                addHailDiamond(buffer, pose, x - cameraX, y - cameraY, z - cameraZ,
                        pellet, alpha);
                emitted += 4;
            } else {
                double streakWidth = (0.045 + noise(i, 47, 0xE5) * 0.035) * scale;
                double streakLength = (0.85 + noise(i, 53, 0xF7) * 0.72) * scale;
                double lean = weather.windSpeed() * 0.008;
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

        if (emitted == 0) return;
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

    private static void addRibbon(BufferBuilder buffer, Matrix4f pose,
                                  double x0, double y0, double z0,
                                  double x1, double y1, double z1,
                                  double widthX, double widthZ,
                                  float[] color, float alpha0, float alpha1) {
        buffer.addVertex(pose, (float) (x0 - widthX), (float) y0, (float) (z0 - widthZ))
                .setColor(color[0], color[1], color[2], alpha0);
        buffer.addVertex(pose, (float) (x0 + widthX), (float) y0, (float) (z0 + widthZ))
                .setColor(color[0], color[1], color[2], alpha0);
        buffer.addVertex(pose, (float) (x1 + widthX), (float) y1, (float) (z1 + widthZ))
                .setColor(color[0], color[1], color[2], alpha1);
        buffer.addVertex(pose, (float) (x1 - widthX), (float) y1, (float) (z1 - widthZ))
                .setColor(color[0], color[1], color[2], alpha1);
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

    private record WindBasis(double directionX, double directionZ, double crossX, double crossZ) {
        private static WindBasis from(WeatherSnapshot weather) {
            double speed = Math.max(0.001, weather.windSpeed());
            double x = weather.windX() / speed;
            double z = weather.windZ() / speed;
            return new WindBasis(x, z, -z, x);
        }
    }
}
