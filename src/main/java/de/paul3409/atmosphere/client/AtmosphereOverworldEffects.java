package de.paul3409.atmosphere.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Overworld dimension effects that retain the vanilla sky and fog, but replace
 * the vanilla cloud and precipitation passes with Atmosphere's own renderers.
 */
public final class AtmosphereOverworldEffects extends DimensionSpecialEffects {
    public AtmosphereOverworldEffects() {
        super(192.0F, true, SkyType.NORMAL, false, false);
    }

    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick,
                                PoseStack poseStack, double camX, double camY, double camZ,
                                Matrix4f modelViewMatrix, Matrix4f projectionMatrix) {
        AtmosphereCloudRenderer.render(level, ticks, partialTick, poseStack, camX, camY, camZ);
        // true tells Forge not to render the vanilla cloud sheet.
        return true;
    }

    @Override
    public boolean renderSnowAndRain(ClientLevel level, int ticks, float partialTick,
                                     LightTexture lightTexture, double camX, double camY, double camZ) {
        // Vanilla precipitation is suppressed; local Atmosphere particles own this pass.
        return true;
    }

    @Override
    public boolean tickRain(ClientLevel level, int ticks, Camera camera) {
        return true;
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        return fogColor.multiply(
                brightness * 0.94 + 0.06,
                brightness * 0.94 + 0.06,
                brightness * 0.91 + 0.09
        );
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }
}
