package de.paul3409.atmosphere.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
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
    private static final int CLOUD_RADIUS = 5;
    private static final double CELL_SIZE = 92.0;
    private static final double CLOUD_HEIGHT = 112.0;

    private AtmosphereCloudRenderer() {}

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) return;
        AtmosphereWeatherPayload weather = AtmosphereClientWeather.get();
        double coverage = coverage(weather);
        if (coverage < 0.035) return;

        Camera camera = event.getCamera();
        Vector3f cameraPosition = camera.getPosition().toVector3f();
        double time = level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double windX = weather == null ? 0.0 : weather.windX();
        double windZ = weather == null ? 0.0 : weather.windZ();
        double driftX = time * windX * 0.018;
        double driftZ = time * windZ * 0.018;
        double baseX = Math.floor((cameraPosition.x + driftX) / CELL_SIZE);
        double baseZ = Math.floor((cameraPosition.z + driftZ) / CELL_SIZE);
        double cloudY = Math.max(cameraPosition.y + 42.0, CLOUD_HEIGHT);

        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f pose = event.getPoseStack().last().pose();
        for (int gx = -CLOUD_RADIUS; gx <= CLOUD_RADIUS; gx++) {
            for (int gz = -CLOUD_RADIUS; gz <= CLOUD_RADIUS; gz++) {
                long seed = hash((long) baseX + gx, (long) baseZ + gz);
                double noise = unit(seed);
                if (noise < 1.0 - coverage) continue;
                double localX = ((baseX + gx) * CELL_SIZE) - driftX;
                double localZ = ((baseZ + gz) * CELL_SIZE) - driftZ;
                double width = 48.0 + unit(seed * 31L + 7L) * 58.0;
                double depth = 42.0 + unit(seed * 17L + 13L) * 54.0;
                double offsetX = (unit(seed + 19L) - 0.5) * 34.0;
                double offsetZ = (unit(seed + 29L) - 0.5) * 34.0;
                float alpha = (float) Math.min(0.78, (0.18 + noise * 0.36) * coverage);
                int shade = weather != null && weather.humidity() > 82.0 ? 184 : 232;
                float red = shade / 255.0F, green = (shade - 2) / 255.0F, blue = (shade - 7) / 255.0F;
                quad(buffer, pose, localX + offsetX, cloudY, localZ + offsetZ, width, depth, red, green, blue, alpha);
                if (coverage > 0.58 && noise > 0.76) {
                    quad(buffer, pose, localX + offsetX - 18.0, cloudY - 3.5, localZ + offsetZ + 9.0,
                            width * 0.56, depth * 0.62, red * 0.88F, green * 0.88F, blue * 0.90F, alpha * 0.72F);
                }
            }
        }
        MeshData mesh = buffer.build();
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

    private static void quad(BufferBuilder buffer, Matrix4f pose, double x, double y, double z,
                             double width, double depth, float r, float g, float b, float a) {
        float x0 = (float) (x - width * 0.5), x1 = (float) (x + width * 0.5);
        float z0 = (float) (z - depth * 0.5), z1 = (float) (z + depth * 0.5), yf = (float) y;
        buffer.addVertex(pose, x0, yf, z0).setColor(r, g, b, a);
        buffer.addVertex(pose, x0, yf, z1).setColor(r, g, b, a);
        buffer.addVertex(pose, x1, yf, z1).setColor(r, g, b, a);
        buffer.addVertex(pose, x1, yf, z0).setColor(r, g, b, a);
    }

    private static double coverage(AtmosphereWeatherPayload weather) {
        if (weather == null) return 0.34;
        String label = weather.weather();
        if (label.contains("Niederschlag")) return 0.96;
        if (label.contains("Stark bewölkt")) return 0.86;
        if (label.contains("Wolkig")) return 0.58;
        if (label.contains("Heiter")) return 0.16;
        return Math.max(0.12, Math.min(1.0, weather.humidity() / 100.0));
    }

    private static long hash(long x, long z) {
        long value = x * 0x4F9939F508L + z * 0x1EF1565BD5L;
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }

    private static double unit(long value) { return (value >>> 11) * 0x1.0p-53; }
}