package de.paul3409.atmosphere.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import de.paul3409.atmosphere.weather.WeatherSnapshot;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;

/**
 * Weather tint dome drawn after the vanilla sky and before terrain.
 * Terrain is rendered later and therefore remains naturally occluding.
 */
public final class AtmosphereSkyRenderer {
    private static final int RINGS = 12;
    private static final int SEGMENTS = 32;
    private static final float SKY_RADIUS = 220.0F;

    private AtmosphereSkyRenderer() {}

    public static void render(ClientLevel level, Matrix4f pose, long dayTime) {
        WeatherSnapshot weather = AtmosphereClientState.current();
        if (weather == null) return;

        float weatherDarkness = AtmosphereOverworldEffects.weatherDarkness(weather.weather());
        if (weatherDarkness < 0.025F) return;

        long time = Math.floorMod(dayTime, 24_000L);
        double sun = Math.max(0.0, Math.sin(time / 24_000.0 * Math.PI * 2.0));
        float dayAmount = (float) (0.24 + sun * 0.76);
        float coverage = (float) Math.max(0.0, Math.min(1.0, weather.cloudCover()));
        float alpha = weatherDarkness * (0.42F + coverage * 0.58F) * dayAmount;
        alpha = Math.min(0.72F, alpha);
        if (alpha < 0.015F) return;

        BufferBuilder buffer = Tesselator.getInstance().begin(
                VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        for (int ring = 0; ring < RINGS; ring++) {
            double latitude0 = -Math.PI / 2.0 + Math.PI * ring / RINGS;
            double latitude1 = -Math.PI / 2.0 + Math.PI * (ring + 1) / RINGS;
            for (int segment = 0; segment < SEGMENTS; segment++) {
                double longitude0 = Math.PI * 2.0 * segment / SEGMENTS;
                double longitude1 = Math.PI * 2.0 * (segment + 1) / SEGMENTS;

                addVertex(buffer, pose, latitude0, longitude0, alpha, weatherDarkness, dayAmount);
                addVertex(buffer, pose, latitude0, longitude1, alpha, weatherDarkness, dayAmount);
                addVertex(buffer, pose, latitude1, longitude1, alpha, weatherDarkness, dayAmount);
                addVertex(buffer, pose, latitude1, longitude0, alpha, weatherDarkness, dayAmount);
            }
        }

        var mesh = buffer.buildOrThrow();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        try {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferUploader.drawWithShader(mesh);
        } finally {
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
        }
    }

    private static void addVertex(BufferBuilder buffer, Matrix4f pose,
                                  double latitude, double longitude, float alpha,
                                  float darkness, float dayAmount) {
        double horizontal = Math.cos(latitude);
        double x = horizontal * Math.cos(longitude);
        double y = Math.sin(latitude);
        double z = horizontal * Math.sin(longitude);

        float height = (float) ((y + 1.0) * 0.5);
        float horizonBlend = (float) Math.pow(1.0 - height, 1.55);
        float stormBlue = darkness > 0.42F ? 0.15F : 0.22F;
        float topRed = 0.10F + (1.0F - darkness) * 0.13F;
        float topGreen = 0.13F + (1.0F - darkness) * 0.22F;
        float topBlue = 0.19F + (1.0F - darkness) * 0.40F;
        float horizonRed = 0.23F + stormBlue * 0.16F;
        float horizonGreen = 0.26F + stormBlue * 0.18F;
        float horizonBlue = 0.30F + stormBlue * 0.24F;

        float red = lerp(topRed, horizonRed, horizonBlend);
        float green = lerp(topGreen, horizonGreen, horizonBlend);
        float blue = lerp(topBlue, horizonBlue, horizonBlend);
        float daylight = 0.72F + dayAmount * 0.28F;
        red *= daylight;
        green *= daylight;
        blue *= daylight;

        buffer.addVertex(pose,
                        (float) (x * SKY_RADIUS),
                        (float) (y * SKY_RADIUS),
                        (float) (z * SKY_RADIUS))
                .setColor(red, green, blue, alpha);
    }

    private static float lerp(float from, float to, float amount) {
        return from + (to - from) * amount;
    }
}
