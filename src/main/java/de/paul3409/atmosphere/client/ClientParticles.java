package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.Atmosphere;
import de.paul3409.atmosphere.ParticleRegistry;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** Client-only particle factories; all precipitation decisions remain server-side. */
@Mod.EventBusSubscriber(modid = Atmosphere.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientParticles {
    private ClientParticles() {}

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ParticleRegistry.RAIN.get(), RainParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.SNOW.get(), SnowParticle.Provider::new);
    }
}
