package de.paul3409.atmosphere.client;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
public final class AtmosphereSettingsScreen extends Screen {
 private int quality=2;private String manual="Automatic";
 public AtmosphereSettingsScreen(){super(Component.translatable("screen.atmosphere.settings"));}
 @Override protected void init(){
  int cx=width/2,y=height/2-62;
  addRenderableWidget(Button.builder(Component.literal("Cloud detail: "+quality),b->{quality=quality%3+1;b.setMessage(Component.literal("Cloud detail: "+quality));}).bounds(cx-100,y,200,20).build());
  addRenderableWidget(Button.builder(Component.literal("Weather: "+manual),b->{String[] m={"Automatic","Clear","Rain","Snow","Thunderstorm","Supercell"};int n=0;for(int i=0;i<m.length;i++)if(m[i].equals(manual))n=i;manual=m[(n+1)%m.length];b.setMessage(Component.literal("Weather: "+manual));}).bounds(cx-100,y+26,200,20).build());
  addRenderableWidget(Button.builder(Component.literal("Done"),b->onClose()).bounds(cx-100,y+60,200,20).build());
 }
 @Override public void render(GuiGraphics g,int mx,int my,float p){renderBackground(g,mx,my,p);g.drawCenteredString(font,title,width/2,height/2-91,0xFFFFFF);g.drawCenteredString(font,"Visual and manual controls (local preview)",width/2,height/2-77,0xAFC8D8);super.render(g,mx,my,p);}
 @Override public boolean isPauseScreen(){return false;}
}
