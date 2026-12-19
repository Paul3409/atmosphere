package de.paul3409.atmosphere.core;

import de.paul3409.atmosphere.Atmosphere;
import de.paul3409.atmosphere.network.AtmosphereWeatherPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = Atmosphere.MOD_ID)
public final class AtmosphereWeatherEvents {
    private static final int SYNC_INTERVAL = 40;
    private AtmosphereWeatherEvents() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel overworld = event.getServer().overworld();
        GameRules.BooleanValue cycle = overworld.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE);
        if (cycle.get()) cycle.set(false, event.getServer());
        AtmosphereWorldData data = AtmosphereWorldData.get(overworld);
        data.tick();
        if (data.getSimulationTicks() % SYNC_INTERVAL == 0L) {
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) sendSample(player, data);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sendSample(player, AtmosphereWorldData.get(player.serverLevel()));
    }

    private static void sendSample(ServerPlayer player, AtmosphereWorldData data) {
        var pos = player.blockPosition();
        double base = AtmosphereClimate.temperatureCelsius(player.level(), pos,
                player.level().getDayTime(), data.getSeasonLengthDays());
        AtmosphereWorldData.Snapshot sample = data.sample(player.serverLevel(), pos.getX(), pos.getY(), pos.getZ(), base);
        PacketDistributor.sendToPlayer(player, new AtmosphereWeatherPayload(
                sample.pressureHpa(), sample.humidity(), sample.windX(), sample.windZ(),
                sample.windMidX(), sample.windMidZ(), sample.windHighX(), sample.windHighZ(),
                sample.pressureTendency(), sample.cloudCover(), sample.precipitationPotential(),
                sample.airTemperature(), sample.feelsLike(), sample.frontStrength(),
                sample.verticalLift(), sample.cloudGrowth(), sample.stormEnergy(), sample.orographicLift(),
                sample.front(), sample.weather(), sample.cloudType()));
    }
}