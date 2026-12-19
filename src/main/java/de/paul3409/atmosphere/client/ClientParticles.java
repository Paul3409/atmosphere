package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.Atmosphere;
import de.paul3409.atmosphere.ParticleRegistry;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** Client-only particle factories; all precipitation decisions remain server-side. */
@EventBusSubscriber(modid = Atmosphere.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientParticles {
    private ClientParticles() {}

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ParticleRegistry.RAIN.get(), RainParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.SNOW.get(), SnowParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.GRAUPEL.get(), IcePelletParticle.GraupelProvider::new);
        event.registerSpriteSet(ParticleRegistry.HAIL.get(), IcePelletParticle.HailProvider::new);
    }
}
