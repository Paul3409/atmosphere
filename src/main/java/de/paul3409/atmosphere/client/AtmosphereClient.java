package de.paul3409.atmosphere.client;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid="atmosphere",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class AtmosphereClient {
 private AtmosphereClient(){}
 public static void register(){FMLJavaModLoadingContext.get().getModEventBus().addListener(AtmosphereClient::setup);}
 private static void setup(FMLClientSetupEvent e){e.enqueueWork(()->{AtmosphereKeyMappings.register();MinecraftForge.EVENT_BUS.register(new AtmosphereHud());});}
}
