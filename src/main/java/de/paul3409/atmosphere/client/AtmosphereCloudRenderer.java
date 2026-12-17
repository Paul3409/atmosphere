package de.paul3409.atmosphere.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import de.paul3409.atmosphere.Atmosphere;
import de.paul3409.atmosphere.network.AtmosphereClientWeather;
import de.paul3409.atmosphere.network.AtmosphereWeatherPayload;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(modid = Atmosphere.MOD_ID, value = Dist.CLIENT)
public final class AtmosphereCloudRenderer {
    private static final int RENDER_RADIUS = 6;
    private static final double CELL_SIZE = 112.0;
    private static final double CLOUD_BASE_Y = 172.0;
    private static final int LATITUDE_SEGMENTS = 5;
    private static final int LONGITUDE_SEGMENTS = 9;

    private AtmosphereCloudRenderer() {}

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) return;

        AtmosphereWeatherPayload weather = AtmosphereClientWeather.get();
        if (weather == null || weather.cloudCover() < 0.035) return;

        Camera camera = event.getCamera();
        Vector3f cameraPosition = camera.getPosition().toVector3f();

        /*
         * Stable world anchoring:
         * - Cell coordinates depend only on absolute X/Z world coordinates.
         * - World time and the player's sampled wind are deliberately NOT used
         *   to offset the cloud field. That old global advection moved every
         *   cloud by ~45 blocks between the supplied test screenshots.
         * - Camera position only selects the nearby cells to render.
         * - Vertex coordinates are transformed by the standard world view
         *   (inverse camera rotation) and camera translation.
         */
        long centerCellX = (long) Math.floor(cameraPosition.x / CELL_SIZE);
        long centerCellZ = (long) Math.floor(cameraPosition.z / CELL_SIZE);

        BufferBuilder buffer = Tesselator.getInstance().begin(
                VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(-cameraPosition.x, -cameraPosition.y, -cameraPosition.z);
        Matrix4f pose = poseStack.last().pose();

        double cover = clamp(weather.cloudCover(), 0.0, 1.0);
        for (int gx = -RENDER_RADIUS; gx <= RENDER_RADIUS; gx++) {
            for (int gz = -RENDER_RADIUS; gz <= RENDER_RADIUS; gz++) {
                long cellX = centerCellX + gx;
                long cellZ = centerCellZ + gz;
                long seed = hashCell(cellX, cellZ);
                double occupancy = unit(mix(seed + 1L));
                double fade = smoothstep(occupancy - 0.10, occupancy + 0.12, cover);
                if (fade < 0.025) continue;

                // These are absolute, fixed world coordinates.
                double worldX = (cellX + 0.5) * CELL_SIZE;
                double worldZ = (cellZ + 0.5) * CELL_SIZE;
                double offsetX = (unit(mix(seed + 2L)) - 0.5) * 28.0;
                double offsetZ = (unit(mix(seed + 3L)) - 0.5) * 28.0;
                double width = 58.0 + unit(mix(seed + 4L)) * 58.0;
                double depth = 46.0 + unit(mix(seed + 5L)) * 48.0;

                renderCloudCluster(buffer, pose, worldX + offsetX, CLOUD_BASE_Y,
                        worldZ + offsetZ, width, depth, seed, weather, (float) fade);
            }
        }

        MeshData mesh = buffer.build();
        poseStack.popPose();
        if (mesh == null) return;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(mesh);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void renderCloudCluster(BufferBuilder buffer, Matrix4f pose,
                                           double x, double y, double z,
                                           double width, double depth, long seed,
                                           AtmosphereWeatherPayload weather, float fade) {
        String type = weather.cloudType();
        float cover = (float) clamp(weather.cloudCover(), 0.0, 1.0);
        float rain = (float) clamp(weather.precipitationPotential(), 0.0, 1.0);

        float topR = 0.86F - rain * 0.10F;
        float topG = 0.89F - rain * 0.12F;
        float topB = 0.94F - rain * 0.14F;
        float bottomR = 0.53F - rain * 0.16F;
        float bottomG = 0.59F - rain * 0.17F;
        float bottomB = 0.68F - rain * 0.17F;
        float alpha = (0.62F + cover * 0.24F) * fade;

        if ("Cirrus".equals(type)) {
            puff(buffer, pose, x, y + 58.0, z, width * 1.25, 5.5, depth * 0.36,
                    topR, topG, topB, alpha * 0.43F);
            puff(buffer, pose, x - 24.0, y + 63.0, z + 16.0, width * 0.64, 4.0, depth * 0.24,
                    topR, topG, topB, alpha * 0.32F);
            return;
        }

        if ("Stratus".equals(type) || "Nimbostratus".equals(type)) {
            boolean nimbus = "Nimbostratus".equals(type);
            float layerAlpha = nimbus ? alpha * 0.82F : alpha * 0.56F;
            double layerY = y + (unit(mix(seed + 8L)) - 0.5) * 8.0;
            puff(buffer, pose, x, layerY, z, width * 1.28, nimbus ? 18.0 : 8.0,
                    depth * 1.20, topR, topG, topB, layerAlpha);
            puff(buffer, pose, x + width * 0.28, layerY - 5.0, z - depth * 0.12,
                    width * 0.70, 7.0, depth * 0.78,
                    bottomR, bottomG, bottomB, layerAlpha * 0.55F);
            return;
        }

        boolean tower = "Cumulonimbus".equals(type);
        int puffs = tower ? 6 : 5;
        for (int i = 0; i < puffs; i++) {
            long puffSeed = mix(seed + 20L + i);
            double angle = unit(mix(puffSeed + 1L)) * Math.PI * 2.0;
            double spread = i == 0 ? 0.0 : 0.20 + unit(mix(puffSeed + 2L)) * 0.38;
            double puffX = x + Math.cos(angle) * width * spread;
            double puffZ = z + Math.sin(angle) * depth * spread;
            double puffY = y + 4.0 + unit(mix(puffSeed + 3L)) * (tower ? 34.0 : 15.0);
            double radiusX = width * (0.30 + unit(mix(puffSeed + 4L)) * 0.18);
            double radiusZ = depth * (0.30 + unit(mix(puffSeed + 5L)) * 0.18);
            double radiusY = tower ? 22.0 + unit(mix(puffSeed + 6L)) * 27.0
                    : 14.0 + unit(mix(puffSeed + 6L)) * 12.0;
            puff(buffer, pose, puffX, puffY, puffZ, radiusX, radiusY, radiusZ,
                    topR, topG, topB, alpha * (i == 0 ? 0.88F : 0.72F));
        }

        puff(buffer, pose, x, y - 5.0, z, width * 0.66, 7.0, depth * 0.62,
                bottomR, bottomG, bottomB, alpha * 0.44F);
    }

    private static void puff(BufferBuilder buffer, Matrix4f pose,
                             double cx, double cy, double cz,
                             double rx, double ry, double rz,
                             float r, float g, float b, float alpha) {
        for (int lat = 0; lat < LATITUDE_SEGMENTS; lat++) {
            double lat0 = -Math.PI * 0.5 + Math.PI * lat / LATITUDE_SEGMENTS;
            double lat1 = -Math.PI * 0.5 + Math.PI * (lat + 1) / LATITUDE_SEGMENTS;
            for (int lon = 0; lon < LONGITUDE_SEGMENTS; lon++) {
                double lon0 = Math.PI * 2.0 * lon / LONGITUDE_SEGMENTS;
                double lon1 = Math.PI * 2.0 * (lon + 1) / LONGITUDE_SEGMENTS;
                vertex(buffer, pose, cx, cy, cz, rx, ry, rz, lat0, lon0, r, g, b, alpha);
                vertex(buffer, pose, cx, cy, cz, rx, ry, rz, lat1, lon0, r, g, b, alpha);
                vertex(buffer, pose, cx, cy, cz, rx, ry, rz, lat1, lon1, r, g, b, alpha);
                vertex(buffer, pose, cx, cy, cz, rx, ry, rz, lat0, lon1, r, g, b, alpha);
            }
        }
    }

    private static void vertex(BufferBuilder buffer, Matrix4f pose,
                              double cx, double cy, double cz, double rx, double ry, double rz,
                              double latitude, double longitude,
                              float red, float green, float blue, float alpha) {
        double ring = Math.cos(latitude);
        double x = cx + rx * ring * Math.cos(longitude);
        double y = cy + ry * Math.sin(latitude);
        double z = cz + rz * ring * Math.sin(longitude);

        float verticalLight = (float) (0.76 + 0.24 * Math.max(0.0, Math.sin(latitude)));
        float light = verticalLight * (latitude < -0.18 ? 0.78F : 1.0F);
        buffer.addVertex(pose, (float) x, (float) y, (float) z)
                .setColor(red * light, green * light, blue * light, alpha);
    }

    private static long hashCell(long x, long z) {
        return mix(x * 0x4F9939F508L ^ Long.rotateLeft(z * 0x1EF1565BD5L, 23));
    }

    private static long mix(long value) {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }

    private static double unit(long value) {
        return (value >>> 11) * 0x1.0p-53;
    }

    private static double smoothstep(double edge0, double edge1, double value) {
        double t = clamp((value - edge0) / (edge1 - edge0), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}