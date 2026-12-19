package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.Atmosphere;
import de.paul3409.atmosphere.weather.WeatherSimulation;
import de.paul3409.atmosphere.weather.WeatherSnapshot;
import de.paul3409.atmosphere.weather.WeatherType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-side sampling, precipitation, storm and cloud-stage driver. */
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
        WeatherSnapshot current = AtmosphereClientState.current();
        if (current == null || gameTime % 10L == 0L) {
            AtmosphereClientState.setCurrent(WeatherSimulation.sample(level, player.blockPosition(), gameTime));
            current = AtmosphereClientState.current();
        }

        if (AtmosphereKeyMappings.HUD.consumeClick()) {
            AtmosphereClientState.toggleHud();
        }
        while (AtmosphereKeyMappings.RADAR.consumeClick()) {
            minecraft.setScreen(new AtmosphereRadarScreen());
        }
        while (AtmosphereKeyMappings.SETTINGS.consumeClick()) {
            minecraft.setScreen(new AtmosphereSettingsScreen());
        }

        if (gameTime % 3L == 0L) {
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

    private static void spawnPrecipitation(net.minecraft.client.multiplayer.ClientLevel level,
                                           LocalPlayer player, WeatherSnapshot weather) {
        if (!AtmosphereClientState.precipitationEnabled || weather.precipitation() < 0.10
                || !weather.weather().hasPrecipitation()) {
            return;
        }

        int amount = Math.max(1, (int) Math.round(weather.precipitation()
                * (2 + AtmosphereClientState.particleDensity * 2)));
        for (int i = 0; i < amount; i++) {
            double x = player.getX() + player.getRandom().nextDouble() * 24.0 - 12.0;
            double z = player.getZ() + player.getRandom().nextDouble() * 24.0 - 12.0;
            int columnX = (int) Math.floor(x);
            int columnZ = (int) Math.floor(z);
            int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, columnX, columnZ);
            int y = Math.max(player.blockPosition().getY() + 8, surfaceY + 2);
            y = Math.min(y, player.blockPosition().getY() + 18);
            BlockPos spawnPos = BlockPos.containing(x, y, z);
            if (!level.canSeeSky(spawnPos)) continue;

            ParticleOptions particle = chooseParticle(weather.weather(), player.getRandom().nextFloat());
            double windX = weather.windX() * 0.012;
            double windZ = weather.windZ() * 0.012;
            double fallSpeed = switch (weather.weather()) {
                case HAIL -> -0.55;
                case SNOW -> -0.025;
                case SLEET -> -0.14;
                default -> -0.24;
            };
            level.addParticle(particle, x, y, z, windX, fallSpeed, windZ);
        }
    }

    private static ParticleOptions chooseParticle(WeatherType weather, float roll) {
        return switch (weather) {
            case SNOW -> ParticleTypes.SNOWFLAKE;
            case SLEET -> roll < 0.5F ? ParticleTypes.RAIN : ParticleTypes.SNOWFLAKE;
            case HAIL -> ParticleTypes.ITEM_SNOWBALL;
            default -> ParticleTypes.RAIN;
        };
    }
}
