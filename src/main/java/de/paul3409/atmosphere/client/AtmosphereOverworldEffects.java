package de.paul3409.atmosphere.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import de.paul3409.atmosphere.weather.WeatherSnapshot;
import de.paul3409.atmosphere.weather.WeatherType;

/** Keeps vanilla sky geometry but replaces its clouds and weather with Atmosphere effects. */
public final class AtmosphereOverworldEffects extends DimensionSpecialEffects {
    public AtmosphereOverworldEffects() {
        super(192.0F, true, SkyType.NORMAL, false, false);
    }

    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick,
                                PoseStack poseStack, double camX, double camY, double camZ,
                                Matrix4f projectionMatrix) {
        // AtmosphereCloudRenderer draws at RenderLevelStageEvent.Stage.AFTER_SKY.
        return true;
    }

    @Override
    public boolean renderSnowAndRain(ClientLevel level, int ticks, float partialTick,
                                     LightTexture lightTexture, double camX, double camY, double camZ) {
        return true;
    }

    @Override
    public boolean tickRain(ClientLevel level, int ticks, Camera camera) {
        return true;
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        WeatherSnapshot weather = AtmosphereClientState.current();
        float darkness = weather == null ? 0.0F : weatherDarkness(weather.weather());
        double dim = 1.0 - darkness * 0.58;
        double sun = brightness * 0.94 + 0.06;
        return new Vec3(
                fogColor.x * sun * dim,
                fogColor.y * sun * dim * (1.0 - darkness * 0.035),
                fogColor.z * sun * dim * (1.0 - darkness * 0.07)
        );
    }

    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTicks,
                                     float skyDarken, float blockLightRedFlicker,
                                     float skyLight, int pixelX, int pixelY, Vector3f colors) {
        WeatherSnapshot weather = AtmosphereClientState.current();
        if (weather == null) return;

        float weatherDarkness = weatherDarkness(weather.weather());
        float cloudShade = AtmosphereClientState.cloudShadingEnabled
                ? (float) weather.cloudCover() * 0.28F
                : 0.0F;

        float quality = switch (AtmosphereClientState.atmosphericLightingQuality) {
            case 1 -> 0.48F;
            case 3 -> 1.0F;
            default -> 0.74F;
        };

        // Only attenuate the sky component. Block-emitted light remains readable.
        float skyAmount = clamp(skyLight, 0.0F, 1.0F);
        float attenuation = clamp((weatherDarkness * 0.62F + cloudShade) * quality * skyAmount,
                0.0F, 0.68F);
        float red = 1.0F - attenuation;
        float green = 1.0F - attenuation * 0.97F;
        float blue = 1.0F - attenuation * 0.91F;
        colors.mul(red, green, blue);
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        WeatherSnapshot weather = AtmosphereClientState.current();
        // Avoid the old blanket fog below Y=150, which erased the landscape
        // during every thunderstorm. Reserve denser fog for ground-level severe
        // precipitation only.
        return weather != null
                && weather.precipitation() > 0.92
                && (weather.weather() == WeatherType.SUPERCELL
                    || weather.weather() == WeatherType.HAIL)
                && y < 82;
    }

    public static float weatherDarkness(WeatherType weather) {
        float base = switch (weather) {
            case CLEAR -> 0.0F;
            case CLOUDY -> 0.08F;
            case OVERCAST -> 0.22F;
            case RAIN -> 0.34F;
            case SHOWERS -> 0.30F;
            case SNOW -> 0.16F;
            case SLEET -> 0.30F;
            case HAIL -> 0.46F;
            case THUNDERSTORM -> 0.56F;
            case SUPERCELL -> 0.66F;
        };
        return clamp(base * AtmosphereClientState.stormDarknessMultiplier(), 0.0F, 0.88F);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
