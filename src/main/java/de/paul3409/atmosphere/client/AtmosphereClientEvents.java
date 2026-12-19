package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.Atmosphere;
import de.paul3409.atmosphere.weather.WeatherSimulation;
import de.paul3409.atmosphere.weather.WeatherSnapshot;
import de.paul3409.atmosphere.weather.WeatherType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-side weather sampling, particles, storm effects and render hooks. */
@Mod.EventBusSubscriber(modid = Atmosphere.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class AtmosphereClientEvents {
    private AtmosphereClientEvents() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft minecraft = Minecraft.getInstance();
        var level = minecraft.level;
        LocalPlayer player = minecraft.player;
        if (level == null || player == null) return;

        long gameTime = level.getGameTime();
        if (AtmosphereClientState.current() == null || gameTime % 100L == 0L) {
            AtmosphereClientState.setCurrent(
                    WeatherSimulation.sample(level, player.blockPosition(), gameTime));
        }
        AtmosphereClientState.tick(gameTime);
        WeatherSnapshot current = AtmosphereClientState.current();
        if (current == null) return;

        if (AtmosphereKeyMappings.HUD.consumeClick()) {
            AtmosphereClientState.toggleHud();
        }
        while (AtmosphereKeyMappings.RADAR.consumeClick()) {
            minecraft.setScreen(new AtmosphereRadarScreen());
        }
        while (AtmosphereKeyMappings.SETTINGS.consumeClick()) {
            minecraft.setScreen(new AtmosphereSettingsScreen());
        }

        int tickInterval = AtmosphereClientState.particleSize >= 3 ? 1 : 2;
        if (gameTime % tickInterval == 0L) {
            spawnPrecipitation(level, player, current);
        }
        AtmosphereStormEffects.tick(level, player, current);
    }

    @SubscribeEvent
    public static void renderCloudsAtSkyStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) return;
        var cameraPosition = event.getCamera().getPosition();
        AtmosphereSkyRenderer.render(minecraft.level, event.getPoseStack(), minecraft.level.getDayTime());
        AtmosphereCloudRenderer.render(minecraft.level, event.getRenderTick(), event.getPartialTick(),
                event.getPoseStack(), cameraPosition.x, cameraPosition.y, cameraPosition.z);
    }

    @SubscribeEvent
    public static void renderPrecipitationAtWeatherStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) return;
        var camera = event.getCamera().getPosition();
        AtmospherePrecipitationRenderer.render(minecraft.level, event.getPoseStack(),
                camera.x, camera.y, camera.z);
    }

    private static void spawnPrecipitation(net.minecraft.client.multiplayer.ClientLevel level,
                                           LocalPlayer player, WeatherSnapshot weather) {
        if (!AtmosphereClientState.precipitationEnabled || !weather.weather().hasPrecipitation()) return;
        int density = AtmosphereClientState.densityFor(weather.weather());
        if (density <= 0 || weather.precipitation() < 0.08) return;

        double sizeScale = switch (AtmosphereClientState.particleSize) {
            case 1 -> 0.72;
            case 3 -> 1.30;
            case 4 -> 1.62;
            default -> 1.0;
        };
        int amount = Math.max(1, (int) Math.round(
                (1.0 + density * 1.8) * weather.precipitation() * sizeScale));
        boolean virga = AtmosphereClientState.virgaEnabled
                && (weather.relativeHumidity() < 0.82 || weather.precipitation() < 0.48);
        // Keep wind drift available for both the residual splash and hail impact effects.
        double windX = weather.windX() * 0.012;
        double windZ = weather.windZ() * 0.012;

        for (int i = 0; i < amount; i++) {
            double spread = 22.0 + density * 2.5;
            double x = player.getX() + player.getRandom().nextDouble() * spread * 2.0 - spread;
            double z = player.getZ() + player.getRandom().nextDouble() * spread * 2.0 - spread;
            int columnX = (int) Math.floor(x);
            int columnZ = (int) Math.floor(z);
            int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, columnX, columnZ);
            double evaporationHeight = virga
                    ? 18.0 + (0.82 - weather.relativeHumidity()) * 210.0
                    + (0.48 - weather.precipitation()) * 28.0 : 0.0;
            int minY = surfaceY + (int) evaporationHeight + 2;
            int maxY = Math.max(minY + 2, player.blockPosition().getY() + 18);
            int y = minY + player.getRandom().nextInt(Math.max(1, maxY - minY + 1));
            if (y > player.blockPosition().getY() + 28) continue;
            BlockPos spawnPos = BlockPos.containing(x, y, z);
            if (!level.canSeeSky(spawnPos)) continue;

            if ((weather.weather() == WeatherType.RAIN || weather.weather() == WeatherType.THUNDERSTORM
                    || weather.weather() == WeatherType.SUPERCELL) && player.getRandom().nextFloat() < 0.08F) {
                level.addParticle(ParticleTypes.SPLASH, x, surfaceY + 1.02, z,
                        windX * 0.3, 0.025, windZ * 0.3);
            }
            if (weather.weather() == WeatherType.HAIL && player.getRandom().nextFloat() < 0.16F) {
                level.addParticle(ParticleTypes.CRIT, x, y, z, windX * 0.4, -0.15, windZ * 0.4);
            }
        }
    }

}
