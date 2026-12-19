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
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Procedural world-anchored cloud field.
 *
 * AFTER_SKY is fired before Minecraft pushes its camera matrix onto RenderSystem's
 * model-view stack. The event's model-view matrix must therefore be installed around
 * the custom draw. Cloud vertices are camera-relative; cloud simulation positions
 * remain anchored to absolute world coordinates.
 */
@EventBusSubscriber(modid = Atmosphere.MOD_ID, value = Dist.CLIENT)
public final class AtmosphereCloudRenderer {
    private static final double CELL_SIZE = 176.0;
    private static final int LATITUDE_SEGMENTS = 8;
    private static final int LONGITUDE_SEGMENTS = 12;
    private static final double WIND_BLOCKS_PER_TICK_PER_MPS = 0.05;
    private static final Map<CellKey, CloudCell> CLOUD_CELLS = new HashMap<>();

    private static ClientLevel activeLevel;
    private static long lastSimulationTick = Long.MIN_VALUE;
    private static double fieldWindX;
    private static double fieldWindZ;
    private static double fieldWindMidX, fieldWindMidZ;
    private static double fieldWindHighX, fieldWindHighZ;
    private static double fieldOffsetX, fieldOffsetZ;
    private static double fieldMidOffsetX, fieldMidOffsetZ;
    private static double fieldHighOffsetX, fieldHighOffsetZ;
    private static double fieldCover, cloudEvolutionPhase;

    private AtmosphereCloudRenderer() {}

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            clearField();
            return;
        }

        AtmosphereWeatherPayload weather = AtmosphereClientWeather.get();
        if (weather == null) return;

        double terrainCloudBoost = Math.max(0.0, weather.orographicLift()) * 0.055
                - Math.max(0.0, -weather.orographicLift()) * 0.035;
        double cover = clamp((weather.cloudCover() + terrainCloudBoost)
                * AtmosphereClientSettings.getCloudDensityPercent() / 100.0, 0.0, 1.0);
        

        Camera camera = event.getCamera();
        Vec3 cameraPosition = camera.getPosition();
        updateCloudField(level, cameraPosition, weather, cover);
        if (fieldCover < 0.055) return;
        cloudEvolutionPhase = (level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false)) * 0.006;
        List<VisibleCloud> visibleClouds = collectVisibleClouds(cameraPosition, fieldCover, level.dimension().location().hashCode());
        if (visibleClouds.isEmpty()) return;

        double partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        SunLight sun = calculateSunLight(level.getSunAngle((float) partialTick));
        BufferBuilder buffer = Tesselator.getInstance().begin(
                VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        // AFTER_SKY is dispatched before LevelRenderer installs its camera matrix
        // on RenderSystem's global model-view stack. The event carries that exact
        // rotation matrix, so install it only for this draw. The mesh vertices are
        // camera-relative, while the simulated cloud centres remain world-anchored.
        Matrix4f cameraRelative = new Matrix4f().translation(
                (float) -cameraPosition.x, (float) -cameraPosition.y, (float) -cameraPosition.z);

        for (VisibleCloud visible : visibleClouds) {
            renderCloudCluster(buffer, cameraRelative, visible.cell(), weather, visible.opacity(),
                    sun, fieldOffsetX, fieldOffsetZ, fieldMidOffsetX, fieldMidOffsetZ,
                    fieldHighOffsetX, fieldHighOffsetZ);
        }

        MeshData mesh = buffer.build();
        if (mesh == null) return;

        var modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushMatrix().mul(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        try {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableDepthTest();
            RenderSystem.disableCull();
            RenderSystem.depthMask(true);
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferUploader.drawWithShader(mesh);
        } finally {
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
            modelViewStack.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    /**
     * Clouds are advanced from world ticks and atmospheric wind, never from camera
     * yaw, pitch or position. The separate offset also keeps newly streamed grid
     * cells aligned with clouds that have already been advected.
     */
    private static void updateCloudField(ClientLevel level, Vec3 camera, AtmosphereWeatherPayload weather, double targetCover) {
        if (activeLevel != level) {
            clearField();
            activeLevel = level;
            lastSimulationTick = level.getGameTime();
            fieldWindX = weather.windX();
            fieldWindZ = weather.windZ();
            fieldWindMidX = weather.windMidX();
            fieldWindMidZ = weather.windMidZ();
            fieldWindHighX = weather.windHighX();
            fieldWindHighZ = weather.windHighZ();
            fieldCover = targetCover;
        }

        long currentTick = level.getGameTime();
        long elapsed = currentTick - lastSimulationTick;
        if (elapsed > 0L) {
            long stepTicks = Math.min(elapsed, 1200L);
            double windBlend = 1.0 - Math.exp(-stepTicks / 180.0);
            fieldWindX += (weather.windX() - fieldWindX) * windBlend;
            fieldWindZ += (weather.windZ() - fieldWindZ) * windBlend;
            fieldWindMidX += (weather.windMidX() - fieldWindMidX) * windBlend;
            fieldWindMidZ += (weather.windMidZ() - fieldWindMidZ) * windBlend;
            fieldWindHighX += (weather.windHighX() - fieldWindHighX) * windBlend;
            fieldWindHighZ += (weather.windHighZ() - fieldWindHighZ) * windBlend;
            fieldCover += (targetCover - fieldCover) * (1.0 - Math.exp(-stepTicks / 360.0));
            double speedScale = AtmosphereClientSettings.getCloudWindPercent() / 100.0;
            double gustScale = AtmosphereClientSettings.getWindGustPercent() / 100.0;
            double gustPhase = currentTick * 0.013;
            double gust = Math.sin(gustPhase) * 0.22 * gustScale
                    + Math.sin(gustPhase * 0.37 + 1.7) * 0.10 * gustScale;
            double midGust = Math.sin(gustPhase * 0.81 + 1.1) * 0.17 * gustScale;
            double highGust = Math.sin(gustPhase * 0.63 + 2.4) * 0.14 * gustScale;
            double dt = WIND_BLOCKS_PER_TICK_PER_MPS * speedScale * stepTicks;
            fieldOffsetX += fieldWindX * (1.0 + gust) * dt;
            fieldOffsetZ += fieldWindZ * (1.0 + gust) * dt;
            fieldMidOffsetX += fieldWindMidX * (1.0 + midGust) * dt;
            fieldMidOffsetZ += fieldWindMidZ * (1.0 + midGust) * dt;
            fieldHighOffsetX += fieldWindHighX * (1.0 + highGust) * dt;
            fieldHighOffsetZ += fieldWindHighZ * (1.0 + highGust) * dt;
            lastSimulationTick = currentTick;
        }

        int renderRadius = AtmosphereClientSettings.getCloudRenderRadius();
        long centerX = (long) Math.floor((camera.x - fieldOffsetX) / CELL_SIZE);
        long centerZ = (long) Math.floor((camera.z - fieldOffsetZ) / CELL_SIZE);
        int dimensionSalt = level.dimension().location().hashCode();

        for (int dx = -renderRadius - 1; dx <= renderRadius + 1; dx++) {
            for (int dz = -renderRadius - 1; dz <= renderRadius + 1; dz++) {
                long gridX = centerX + dx;
                long gridZ = centerZ + dz;
                CellKey key = new CellKey(gridX, gridZ);
                CLOUD_CELLS.computeIfAbsent(key, ignored -> createCell(gridX, gridZ, dimensionSalt));
            }
        }

        double cloudRange = CELL_SIZE * (renderRadius + 1.65);
        // Each cell samples a deterministic spatial wind perturbation layered on
        // top of the three atmospheric wind levels. This prevents a rigid cloud sheet.
        if (elapsed > 0L) {
            double dt = WIND_BLOCKS_PER_TICK_PER_MPS
                    * AtmosphereClientSettings.getCloudWindPercent() / 100.0 * Math.min(elapsed, 1200L);
            for (CloudCell cell : CLOUD_CELLS.values()) {
                double altitude = (unit(mix(cell.seed + 53L)) > 0.72) ? 0.82
                        : (unit(mix(cell.seed + 53L)) > 0.36 ? 0.48 : 0.16);
                double wx = altitude < 0.5
                        ? fieldWindX + (fieldWindMidX - fieldWindX) * (altitude * 2.0)
                        : fieldWindMidX + (fieldWindHighX - fieldWindMidX) * ((altitude - 0.5) * 2.0);
                double wz = altitude < 0.5
                        ? fieldWindZ + (fieldWindMidZ - fieldWindZ) * (altitude * 2.0)
                        : fieldWindMidZ + (fieldWindHighZ - fieldWindMidZ) * ((altitude - 0.5) * 2.0);
                if (currentTick % 20L == 0L) {
                    cell.orographicLift = sampleOrographicLift(level, cell.x + cell.localOffsetX,
                            cell.z + cell.localOffsetZ, wx, wz);
                }
                double terrainSpeed = 1.0 + Math.max(0.0, cell.orographicLift) * 0.10
                        - Math.max(0.0, -cell.orographicLift) * 0.07;
                double phase = currentTick * 0.007 + cell.x * 0.0013 + cell.z * 0.0017;
                double crossFlow = Math.sin(phase) * 0.12 + Math.cos(phase * 0.43 + 0.8) * 0.06;
                double localX = (wx - wz * crossFlow) * terrainSpeed;
                double localZ = (wz + wx * crossFlow) * terrainSpeed;
                double localSpeed = Math.sqrt(localX * localX + localZ * localZ);
                double localAngle = Math.atan2(localZ, localX);
                double wave = Math.sin(phase * 0.55 + unit(mix(cell.seed + 97L)) * 6.28)
                        * (2.5 + Math.min(4.0, localSpeed * 0.20));
                double crossWave = Math.cos(phase * 0.31 + unit(mix(cell.seed + 101L)) * 6.28) * 1.6;
                // Analytic local offsets are deterministic in world time. A cell
                // recreated after culling therefore reappears at the same position.
                cell.localOffsetX = Math.cos(localAngle) * wave - Math.sin(localAngle) * crossWave;
                cell.localOffsetZ = Math.sin(localAngle) * wave + Math.cos(localAngle) * crossWave;
            }
        }

        double keepDistanceSquared = cloudRange * cloudRange * 1.7;
        Iterator<Map.Entry<CellKey, CloudCell>> iterator = CLOUD_CELLS.entrySet().iterator();
        while (iterator.hasNext()) {
            CloudCell cell = iterator.next().getValue();
            double dx = cell.x + fieldOffsetX + cell.localOffsetX - camera.x;
            double dz = cell.z + fieldOffsetZ + cell.localOffsetZ - camera.z;
            if (dx * dx + dz * dz > keepDistanceSquared) iterator.remove();
        }
    }

    /**
     * Client-side terrain refinement for cloud cells over loaded chunks. The
     * server sends the authoritative local atmospheric lift; this refinement
     * adds visible windward/lee structure across the nearby rendered terrain
     * without requesting or generating distant chunks.
     */
    private static double sampleOrographicLift(ClientLevel level, double x, double z,
                                                double windX, double windZ) {
        double speed = Math.sqrt(windX * windX + windZ * windZ);
        if (speed < 0.15) return 0.0;
        double ux = windX / speed;
        double uz = windZ / speed;
        int distance = 80;
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        int upX = bx - (int) Math.round(ux * distance);
        int upZ = bz - (int) Math.round(uz * distance);
        int downX = bx + (int) Math.round(ux * distance);
        int downZ = bz + (int) Math.round(uz * distance);
        BlockPos upPos = new BlockPos(upX, 0, upZ);
        BlockPos downPos = new BlockPos(downX, 0, downZ);
        if (!level.hasChunkAt(upPos) || !level.hasChunkAt(downPos)) return 0.0;
        int up = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, upX, upZ);
        int down = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, downX, downZ);
        double slope = (down - up) / (double) (distance * 2);
        return clamp(slope * speed * 0.62, -1.0, 1.0);
    }

    private static CloudCell createCell(long gridX, long gridZ, int dimensionSalt) {
        long seed = hashCell(gridX, gridZ, dimensionSalt);
        double offsetX = (unit(mix(seed + 11L)) - 0.5) * 62.0;
        double offsetZ = (unit(mix(seed + 23L)) - 0.5) * 62.0;
        double x = (gridX + 0.5) * CELL_SIZE + offsetX;
        double z = (gridZ + 0.5) * CELL_SIZE + offsetZ;
        double scale = 0.78 + unit(mix(seed + 37L)) * 0.54;
        double heading = unit(mix(seed + 41L)) * Math.PI * 2.0;
        return new CloudCell(seed, x, z, scale, heading);
    }

    private static List<VisibleCloud> collectVisibleClouds(Vec3 camera, double cover, int dimensionSalt) {
        List<VisibleCloud> visible = new ArrayList<>();
        double cloudRange = CELL_SIZE * (AtmosphereClientSettings.getCloudRenderRadius() + 1.65);
        double rangeSquared = cloudRange * cloudRange;
        for (CloudCell cell : CLOUD_CELLS.values()) {
            double dx = cell.x + fieldOffsetX + cell.localOffsetX - camera.x;
            double dz = cell.z + fieldOffsetZ + cell.localOffsetZ - camera.z;
            double distanceSquared = dx * dx + dz * dz;
            if (distanceSquared > rangeSquared) continue;

            double occupancy = unit(mix(cell.seed + 53L));
            double opacity = smoothstep(occupancy - 0.16, occupancy + 0.18, cover);
            if (opacity < 0.025) continue;

            visible.add(new VisibleCloud(cell, (float) opacity));
        }
        return visible;
    }

    private static void renderCloudCluster(BufferBuilder buffer, Matrix4f pose,
                                           CloudCell cell, AtmosphereWeatherPayload weather,
                                           float opacity, SunLight sun,
                                           double offsetX, double offsetZ,
                                           double midOffsetX, double midOffsetZ,
                                           double highOffsetX, double highOffsetZ) {
        String type = chooseLocalCloudType(weather.cloudType(), cell.seed);
        double baseY = cloudBase(type) + AtmosphereClientSettings.getCloudHeightOffset()
                + cell.orographicLift * 12.0
                + (unit(mix(cell.seed + 61L)) - 0.5) * 18.0;
        double altitudeFactor = clamp((baseY - 130.0) / 125.0, 0.0, 1.0);
        double offsetXAtHeight = altitudeFactor < 0.5
                ? offsetX + (midOffsetX - offsetX) * (altitudeFactor * 2.0)
                : midOffsetX + (highOffsetX - midOffsetX) * ((altitudeFactor - 0.5) * 2.0);
        double offsetZAtHeight = altitudeFactor < 0.5
                ? offsetZ + (midOffsetZ - offsetZ) * (altitudeFactor * 2.0)
                : midOffsetZ + (highOffsetZ - midOffsetZ) * ((altitudeFactor - 0.5) * 2.0);
        double localWindX = altitudeFactor < 0.5
                ? fieldWindX + (fieldWindMidX - fieldWindX) * (altitudeFactor * 2.0)
                : fieldWindMidX + (fieldWindHighX - fieldWindMidX) * ((altitudeFactor - 0.5) * 2.0);
        double localWindZ = altitudeFactor < 0.5
                ? fieldWindZ + (fieldWindMidZ - fieldWindZ) * (altitudeFactor * 2.0)
                : fieldWindMidZ + (fieldWindHighZ - fieldWindMidZ) * ((altitudeFactor - 0.5) * 2.0);
        double gustPhase = cloudEvolutionPhase * 0.8 + unit(mix(cell.seed + 83L)) * Math.PI * 2.0;
        double localGust = Math.sin(gustPhase) * 2.2 * AtmosphereClientSettings.getWindGustPercent() / 100.0;
        double spatialFlow = Math.sin(cell.x * 0.0011 + cell.z * 0.0017 + cloudEvolutionPhase * 0.7);
        double x = cell.x + offsetXAtHeight + cell.localOffsetX + Math.cos(cell.heading) * localGust
                + spatialFlow * 1.4;
        double z = cell.z + offsetZAtHeight + cell.localOffsetZ + Math.sin(cell.heading) * localGust
                - spatialFlow * 1.1;
        double windSpeed = Math.sqrt(localWindX * localWindX + localWindZ * localWindZ);
        double heading = windSpeed > 0.12 ? Math.atan2(localWindZ, localWindX) : cell.heading;
        double upperHeading = Math.sqrt(fieldWindHighX * fieldWindHighX + fieldWindHighZ * fieldWindHighZ) > 0.12
                ? Math.atan2(fieldWindHighZ, fieldWindHighX) : heading;
        double growth = clamp(weather.cloudGrowth() + Math.max(0.0, cell.orographicLift) * 0.20
                - Math.max(0.0, -cell.orographicLift) * 0.12, 0.0, 1.0);
        double stormEnergy = clamp(weather.stormEnergy(), 0.0, 1.0);
        opacity *= (float) clamp(0.96 + cell.orographicLift * 0.18, 0.72, 1.08);
        double scale = cell.scale * (0.90 + growth * 0.12 + stormEnergy * 0.035)
                * (1.0 + Math.sin(cloudEvolutionPhase + unit(mix(cell.seed + 89L)) * 6.28) * 0.022);
        double width = (68.0 + unit(mix(cell.seed + 67L)) * 44.0) * scale;
        double depth = (54.0 + unit(mix(cell.seed + 71L)) * 38.0) * scale;
        float precipitation = (float) clamp(weather.precipitationPotential(), 0.0, 1.0);
        CloudPalette palette = palette(precipitation, sun.daylight());
        double heading = cell.heading;
        long seed = cell.seed;

        switch (type) {
            case "Cirrus" -> renderCirrus(buffer, pose, x, baseY, z,
                    width, depth, seed, palette, opacity, heading, sun);
            case "Stratus" -> renderStratus(buffer, pose, x, baseY - 12.0, z,
                    width, depth, seed, palette, opacity, heading, sun, false);
            case "Nimbostratus" -> renderStratus(buffer, pose, x, baseY - 5.0, z,
                    width * 1.22, depth * 1.18, seed, palette, opacity, heading, sun, true);
            case "Cumulonimbus" -> renderCumulonimbus(buffer, pose, x, baseY, z,
                    width, depth, seed, palette, opacity, heading, sun, stormEnergy, upperHeading);
            case "Stratocumulus" -> renderStratocumulus(buffer, pose, x, baseY, z,
                    width, depth, seed, palette, opacity, heading, sun);
            default -> renderCumulus(buffer, pose, x, baseY, z,
                    width, depth, seed, palette, opacity, heading, sun);
        }
    }

    private static String chooseLocalCloudType(String modelType, long seed) {
        double variation = unit(mix(seed + 79L));
        if ("Cumulus".equals(modelType) && variation < 0.22) return "Stratocumulus";
        if ("Stratocumulus".equals(modelType) && variation < 0.18) return "Cumulus";
        if ("Nimbostratus".equals(modelType) && variation < 0.16) return "Stratus";
        if ("Keine".equals(modelType)) return variation < 0.5 ? "Cirrus" : "Cumulus";
        return modelType;
    }

    private static double cloudBase(String type) {
        return switch (type) {
            case "Cirrus" -> 238.0;
            case "Stratus" -> 142.0;
            case "Nimbostratus" -> 148.0;
            case "Cumulonimbus" -> 154.0;
            case "Stratocumulus" -> 158.0;
            default -> 166.0;
        };
    }

    private static void renderCumulus(BufferBuilder buffer, Matrix4f pose,
                                      double x, double y, double z, double width, double depth,
                                      long seed, CloudPalette palette, float opacity,
                                      double heading, SunLight sun) {
        ellipsoid(buffer, pose, x, y + 5.0, z, width * 0.48, 17.0, depth * 0.48,
                seed + 101L, palette, opacity * 0.94F, heading, sun, 0.035);
        for (int i = 0; i < 5; i++) {
            long puffSeed = seed + 120L + i * 13L;
            double angle = unit(mix(puffSeed)) * Math.PI * 2.0;
            double spread = 0.20 + unit(mix(puffSeed + 1L)) * 0.31;
            double cx = x + Math.cos(angle) * width * spread;
            double cz = z + Math.sin(angle) * depth * spread;
            double cy = y + 12.0 + unit(mix(puffSeed + 2L)) * 16.0;
            double rx = width * (0.25 + unit(mix(puffSeed + 3L)) * 0.13);
            double rz = depth * (0.25 + unit(mix(puffSeed + 4L)) * 0.13);
            double ry = 13.0 + unit(mix(puffSeed + 5L)) * 12.0;
            ellipsoid(buffer, pose, cx, cy, cz, rx, ry, rz, puffSeed,
                    palette, opacity * 0.94F, heading, sun, 0.075);
        }
        ellipsoid(buffer, pose, x, y - 4.0, z, width * 0.57, 7.0, depth * 0.53,
                seed + 191L, palette, opacity * 0.78F, heading, sun, 0.025);
    }

    private static void renderStratocumulus(BufferBuilder buffer, Matrix4f pose,
                                            double x, double y, double z, double width, double depth,
                                            long seed, CloudPalette palette, float opacity,
                                            double heading, SunLight sun) {
        for (int i = 0; i < 4; i++) {
            long puffSeed = seed + 211L + i * 17L;
            double angle = i * Math.PI * 0.5 + unit(mix(puffSeed)) * 0.45;
            double spread = 0.30 + unit(mix(puffSeed + 1L)) * 0.16;
            double cx = x + Math.cos(angle) * width * spread;
            double cz = z + Math.sin(angle) * depth * spread;
            double cy = y + unit(mix(puffSeed + 2L)) * 7.0;
            ellipsoid(buffer, pose, cx, cy, cz, width * 0.48, 13.0, depth * 0.43,
                    puffSeed, palette, opacity * 0.87F, heading, sun, 0.045);
        }
    }

    private static void renderStratus(BufferBuilder buffer, Matrix4f pose,
                                      double x, double y, double z, double width, double depth,
                                      long seed, CloudPalette palette, float opacity,
                                      double heading, SunLight sun, boolean nimbus) {
        int lobes = nimbus ? 5 : 4;
        for (int i = 0; i < lobes; i++) {
            long puffSeed = seed + 301L + i * 19L;
            double angle = i * Math.PI * 2.0 / lobes;
            double spread = nimbus ? 0.23 : 0.27;
            double cx = x + Math.cos(angle) * width * spread;
            double cz = z + Math.sin(angle) * depth * spread;
            ellipsoid(buffer, pose, cx, y + unit(mix(puffSeed)) * 3.0, cz,
                    width * (nimbus ? 0.47 : 0.51), nimbus ? 15.0 : 9.0,
                    depth * (nimbus ? 0.47 : 0.51), puffSeed, palette,
                    opacity * (nimbus ? 0.88F : 0.68F), heading, sun, 0.025);
        }
        ellipsoid(buffer, pose, x, y - 4.5, z, width * 0.88, nimbus ? 7.0 : 4.5,
                depth * 0.83, seed + 389L, palette, opacity * 0.80F, heading, sun, 0.02);
    }

    private static void renderCirrus(BufferBuilder buffer, Matrix4f pose,
                                    double x, double y, double z, double width, double depth,
                                    long seed, CloudPalette palette, float opacity,
                                    double heading, SunLight sun) {
        for (int i = 0; i < 4; i++) {
            long puffSeed = seed + 401L + i * 23L;
            double lateral = (unit(mix(puffSeed)) - 0.5) * depth * 0.62;
            double along = (unit(mix(puffSeed + 1L)) - 0.5) * width * 0.54;
            double cx = x + Math.cos(heading) * along - Math.sin(heading) * lateral;
            double cz = z + Math.sin(heading) * along + Math.cos(heading) * lateral;
            ellipsoid(buffer, pose, cx, y + (unit(mix(puffSeed + 2L)) - 0.5) * 8.0, cz,
                    width * (0.44 + unit(mix(puffSeed + 3L)) * 0.20),
                    3.5 + unit(mix(puffSeed + 4L)) * 2.4,
                    depth * (0.12 + unit(mix(puffSeed + 5L)) * 0.08),
                    puffSeed, palette, opacity * 0.42F, heading, sun, 0.11);
        }
    }

    private static void renderCumulonimbus(BufferBuilder buffer, Matrix4f pose,
                                           double x, double y, double z, double width, double depth,
                                           long seed, CloudPalette palette, float opacity,
                                           double heading, SunLight sun, double stormEnergy, double upperHeading) {
        double tower = 30.0 + stormEnergy * 42.0;
        ellipsoid(buffer, pose, x, y + 4.0, z, width * 0.55, 22.0 + stormEnergy * 8.0, depth * 0.55,
                seed + 501L, palette, opacity * 0.98F, heading, sun, 0.045);
        for (int i = 0; i < 5; i++) {
            long puffSeed = seed + 520L + i * 17L;
            double angle = i * Math.PI * 2.0 / 5.0 + unit(mix(puffSeed)) * 0.28;
            double spread = 0.18 + unit(mix(puffSeed + 1L)) * 0.20;
            double cx = x + Math.cos(angle) * width * spread;
            double cz = z + Math.sin(angle) * depth * spread;
            double cy = y + 23.0 + unit(mix(puffSeed + 2L)) * tower;
            ellipsoid(buffer, pose, cx, cy, cz, width * 0.29, 29.0 + stormEnergy * 12.0, depth * 0.29,
                    puffSeed, palette, opacity * 0.94F, heading, sun, 0.065);
        }
        // Wind-sheared anvil top: a broad, flatter cap at the upper cloud level.
        double anvilReach = width * (0.16 + stormEnergy * 0.48);
        ellipsoid(buffer, pose, x + Math.cos(upperHeading) * anvilReach, y + 66.0 + stormEnergy * 12.0,
                z + Math.sin(upperHeading) * anvilReach, width * (1.02 + stormEnergy * 0.50),
                12.0 + stormEnergy * 4.0, depth * (0.70 + stormEnergy * 0.18),
                seed + 599L, palette, opacity * 0.91F, heading, sun, 0.035);
        ellipsoid(buffer, pose, x, y - 8.0, z, width * 0.66, 10.0, depth * 0.63,
                seed + 601L, palette, opacity * 0.88F, heading, sun, 0.025);
    }

    /**
     * Smooth, slightly irregular ellipsoid. The radial harmonics produce a
     * natural broken contour while normals are evaluated analytically.
     */
    private static void ellipsoid(BufferBuilder buffer, Matrix4f pose,
                                  double cx, double cy, double cz,
                                  double rx, double ry, double rz, long seed,
                                  CloudPalette palette, float alpha, double heading,
                                  SunLight sun, double roughness) {
        double phase = unit(mix(seed + 7L)) * Math.PI * 2.0;
        double sinHeading = Math.sin(heading);
        double cosHeading = Math.cos(heading);

        for (int lat = 0; lat < LATITUDE_SEGMENTS; lat++) {
            double lat0 = -Math.PI * 0.5 + Math.PI * lat / LATITUDE_SEGMENTS;
            double lat1 = -Math.PI * 0.5 + Math.PI * (lat + 1) / LATITUDE_SEGMENTS;
            for (int lon = 0; lon < LONGITUDE_SEGMENTS; lon++) {
                double lon0 = Math.PI * 2.0 * lon / LONGITUDE_SEGMENTS;
                double lon1 = Math.PI * 2.0 * (lon + 1) / LONGITUDE_SEGMENTS;
                addVertex(buffer, pose, cx, cy, cz, rx, ry, rz, lat0, lon0, phase,
                        sinHeading, cosHeading, roughness, palette, alpha, sun);
                addVertex(buffer, pose, cx, cy, cz, rx, ry, rz, lat1, lon0, phase,
                        sinHeading, cosHeading, roughness, palette, alpha, sun);
                addVertex(buffer, pose, cx, cy, cz, rx, ry, rz, lat1, lon1, phase,
                        sinHeading, cosHeading, roughness, palette, alpha, sun);
                addVertex(buffer, pose, cx, cy, cz, rx, ry, rz, lat0, lon1, phase,
                        sinHeading, cosHeading, roughness, palette, alpha, sun);
            }
        }
    }

    private static void addVertex(BufferBuilder buffer, Matrix4f pose,
                                  double cx, double cy, double cz,
                                  double rx, double ry, double rz,
                                  double latitude, double longitude, double phase,
                                  double sinHeading, double cosHeading, double roughness,
                                  CloudPalette palette, float alpha, SunLight sun) {
        double ring = Math.cos(latitude);
        double nx = ring * Math.cos(longitude);
        double ny = Math.sin(latitude);
        double nz = ring * Math.sin(longitude);

        double evolvingPhase = phase + cloudEvolutionPhase;
        double warp = 1.0
                + roughness * Math.sin(3.0 * longitude + evolvingPhase) * Math.cos(2.0 * latitude)
                + roughness * 0.52 * Math.cos(5.0 * longitude - evolvingPhase * 1.7 + latitude * 2.4)
                + roughness * 0.24 * Math.sin(longitude * 7.0 + latitude * 5.0 + evolvingPhase);

        double localX = rx * nx * warp;
        double localZ = rz * nz * warp;
        double worldX = cx + localX * cosHeading - localZ * sinHeading;
        double worldZ = cz + localX * sinHeading + localZ * cosHeading;
        double worldY = cy + ry * ny * warp;

        // Ellipsoid normal, transformed by the same horizontal heading.
        double normalX = nx / Math.max(1.0, rx);
        double normalY = ny / Math.max(1.0, ry);
        double normalZ = nz / Math.max(1.0, rz);
        double rotatedNormalX = normalX * cosHeading - normalZ * sinHeading;
        double rotatedNormalZ = normalX * sinHeading + normalZ * cosHeading;
        double normalLength = Math.sqrt(rotatedNormalX * rotatedNormalX
                + normalY * normalY + rotatedNormalZ * rotatedNormalZ);
        rotatedNormalX /= normalLength;
        normalY /= normalLength;
        rotatedNormalZ /= normalLength;

        double diffuse = Math.max(0.0, rotatedNormalX * sun.x()
                + normalY * sun.y() + rotatedNormalZ * sun.z());
        double underside = smoothstep(-0.02, -0.82, normalY);
        double shade = 0.34 + sun.ambient() + diffuse * sun.diffuse();
        shade *= 1.0 - 0.30 * underside;
        shade = clamp(shade, 0.18, 1.22);

        float red = (float) clamp(palette.red() * shade, 0.0, 1.0);
        float green = (float) clamp(palette.green() * shade, 0.0, 1.0);
        float blue = (float) clamp(palette.blue() * shade, 0.0, 1.0);
        buffer.addVertex(pose, (float) worldX, (float) worldY, (float) worldZ)
                .setColor(red, green, blue, alpha);
    }

    private static SunLight calculateSunLight(float sunAngle) {
        double angle = sunAngle;
        double elevation = Math.sin(angle);
        double daylight = smoothstep(-0.16, 0.32, elevation);
        double sx = Math.cos(angle) * 0.72;
        double sy = Math.max(0.08, elevation);
        double sz = Math.sin(angle) * 0.48;
        double length = Math.sqrt(sx * sx + sy * sy + sz * sz);
        sx /= length;
        sy /= length;
        sz /= length;
        double ambient = 0.12 + daylight * 0.23;
        double diffuse = 0.24 + daylight * 0.52;
        return new SunLight(sx, sy, sz, ambient, diffuse, daylight);
    }

    private static CloudPalette palette(float precipitation, double daylight) {
        double storm = clamp(precipitation, 0.0, 1.0);
        double nightBlue = (1.0 - daylight) * 0.10;
        double red = 0.96 - storm * 0.24 - nightBlue * 0.18;
        double green = 0.975 - storm * 0.25 - nightBlue * 0.10;
        double blue = 1.0 - storm * 0.22;
        return new CloudPalette(red, green, blue);
    }

    private static long hashCell(long x, long z, int dimensionSalt) {
        long value = x * 0x4F9939F508L ^ Long.rotateLeft(z * 0x1EF1565BD5L, 23);
        return mix(value ^ (long) dimensionSalt * 0x9E3779B97F4A7C15L);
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

    private static void clearField() {
        CLOUD_CELLS.clear();
        activeLevel = null;
        lastSimulationTick = Long.MIN_VALUE;
        fieldWindX = 0.0;
        fieldWindZ = 0.0;
        fieldOffsetX = 0.0;
        fieldOffsetZ = 0.0;
        fieldWindMidX = fieldWindMidZ = 0.0;
        fieldWindHighX = fieldWindHighZ = 0.0;
        fieldMidOffsetX = fieldMidOffsetZ = 0.0;
        fieldHighOffsetX = fieldHighOffsetZ = 0.0;
        fieldCover = 0.0;
        cloudEvolutionPhase = 0.0;
    }

    private record CellKey(long x, long z) {}
    private record VisibleCloud(CloudCell cell, float opacity) {}
    private record CloudPalette(double red, double green, double blue) {}
    private record SunLight(double x, double y, double z, double ambient,
                            double diffuse, double daylight) {}

    private static final class CloudCell {
        private final long seed;
        private final double scale;
        private final double heading;
        private double x;
        private double z;
        private double localOffsetX;
        private double localOffsetZ;
        private double orographicLift;

        private CloudCell(long seed, double x, double z, double scale, double heading) {
            this.seed = seed;
            this.x = x;
            this.z = z;
            this.scale = scale;
            this.heading = heading;
        }
    }
}