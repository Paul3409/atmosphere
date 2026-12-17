package de.paul3409.atmosphere.core;

import de.paul3409.atmosphere.Atmosphere;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Server-side lifecycle hooks for persistence and vanilla-weather isolation. */
@EventBusSubscriber(modid = Atmosphere.MOD_ID)
public final class AtmosphereWeatherEvents {
    private AtmosphereWeatherEvents() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Pre event) {
        if (event.getLevel() instanceof ServerLevel level) {
            level.setWeatherParameters(1_000_000, 0, false, false);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel overworld = event.getServer().overworld();
        GameRules.BooleanValue weatherCycle =
                overworld.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE);
        if (weatherCycle.get()) {
            weatherCycle.set(false, event.getServer());
        }
        AtmosphereWorldData.get(overworld).tick();
    }
}
