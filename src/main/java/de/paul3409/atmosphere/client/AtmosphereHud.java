package de.paul3409.atmosphere.client;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
public final class AtmosphereHud {
 private boolean visible=true;
 @SubscribeEvent public void tick(TickEvent.ClientTickEvent e){
  if(e.phase!=TickEvent.Phase.END)return; Minecraft mc=Minecraft.getInstance();
  while(AtmosphereKeyMappings.HUD.consumeClick())visible=!visible;
  while(AtmosphereKeyMappings.RADAR.consumeClick())mc.setScreen(new AtmosphereRadarScreen());
  while(AtmosphereKeyMappings.SETTINGS.consumeClick())mc.setScreen(new AtmosphereSettingsScreen());
 }
 @SubscribeEvent public void render(RenderGuiEvent.Post e){
  if(!visible)return;Minecraft mc=Minecraft.getInstance();if(mc.player==null||mc.level==null)return;
  GuiGraphics g=e.getGuiGraphics();int x=8,y=8;
  g.fill(x-4,y-4,x+190,y+68,0x9909121D);
  g.drawString(mc.font,"ATMOSPHERE",x,y,0xFFE5F4FF,false);
  g.drawString(mc.font,"Local atmospheric conditions",x,y+13,0xFF9BB7C9,false);
  g.drawString(mc.font,"Weather telemetry initializing",x,y+28,0xFFFFFFFF,false);
  g.drawString(mc.font,"H HUD  R Radar  M Settings",x,y+48,0xFFB7CFDF,false);
 }
}
