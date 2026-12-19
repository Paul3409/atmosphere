package de.paul3409.atmosphere.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import de.paul3409.atmosphere.weather.CloudProfile;
import de.paul3409.atmosphere.weather.WeatherSnapshot;
import de.paul3409.atmosphere.weather.WeatherSimulation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import org.joml.Matrix4f;

import java.util.Objects;

/**
 * Cached density-surface cloud renderer. Geometry is generated with marching
 * tetrahedra and reused for several frames, avoiding the old panel/strip mesh.
 */
public final class AtmosphereCloudRenderer {
    private static volatile int visibleCellCount;
    private static volatile long renderInvocations;

    private static ClientLevel cachedLevel;
    private static long cachedTick = Long.MIN_VALUE;
    private static int cachedOriginX = Integer.MIN_VALUE;
    private static int cachedOriginZ = Integer.MIN_VALUE;
    private static int cachedWeatherKey;
    private static int cachedQuality;
    private static int cachedDensity;
    private static int cachedSoftness;
    private static float[] cachedVertices = new float[0];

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

        long gameTime = level.getGameTime();
        int originX = Math.floorDiv((int) Math.floor(camX), 128) * 64;
        int originZ = Math.floorDiv((int) Math.floor(camZ), 128) * 64;
        int weatherKey = Objects.hash(weather.weather(), weather.cloud(),
                Math.round(weather.cloudCover() * 20.0),
                Math.round(weather.precipitation() * 20.0),
                Math.round(weather.windX()), Math.round(weather.windZ()));

        if (needsRebuild(level, gameTime, originX, originZ, weatherKey)) {
            cachedVertices = CloudDensityMesher.generate(
                    CloudProfile.layersFor(weather), weather,
                    AtmosphereClientState.cloudQuality,
                    AtmosphereClientState.cloudDensity,
                    AtmosphereClientState.cloudSoftness,
                    level.getDayTime(), gameTime, originX, originZ);
            cachedLevel = level;
            cachedTick = gameTime;
            cachedOriginX = originX;
            cachedOriginZ = originZ;
            cachedWeatherKey = weatherKey;
            cachedQuality = AtmosphereClientState.cloudQuality;
            cachedDensity = AtmosphereClientState.cloudDensity;
            cachedSoftness = AtmosphereClientState.cloudSoftness;
            visibleCellCount = cachedVertices.length / 21;
        }

        renderInvocations++;
        if (cachedVertices.length == 0) return;

        BufferBuilder buffer = Tesselator.getInstance().begin(
                VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        double offsetX = cachedOriginX - camX;
        double offsetZ = cachedOriginZ - camZ;

        for (int i = 0; i < cachedVertices.length; i += 7) {
            buffer.addVertex(pose,
                            cachedVertices[i] + (float) offsetX,
                            cachedVertices[i + 1] - (float) camY,
                            cachedVertices[i + 2] + (float) offsetZ)
                    .setColor(cachedVertices[i + 3], cachedVertices[i + 4],
                            cachedVertices[i + 5], cachedVertices[i + 6]);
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

    private static boolean needsRebuild(ClientLevel level, long gameTime,
                                        int originX, int originZ, int weatherKey) {
        return level != cachedLevel
                || gameTime - cachedTick >= 8L
                || originX != cachedOriginX
                || originZ != cachedOriginZ
                || weatherKey != cachedWeatherKey
                || cachedQuality != AtmosphereClientState.cloudQuality
                || cachedDensity != AtmosphereClientState.cloudDensity
                || cachedSoftness != AtmosphereClientState.cloudSoftness;
    }
}
