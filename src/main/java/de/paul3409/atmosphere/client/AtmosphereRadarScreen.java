package de.paul3409.atmosphere.client;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
public final class AtmosphereRadarScreen extends Screen {
 public AtmosphereRadarScreen(){super(Component.translatable("screen.atmosphere.radar"));}
 @Override public void render(GuiGraphics g,int mx,int my,float p){
  renderBackground(g,mx,my,p);int x=width/2,y=height/2,r=86;
  g.drawCenteredString(font,title,x,y-112,0xFFFFFF);g.fill(x-r,y-r,x+r,y+r,0xFF102536);
  for(int n=24;n<=r;n+=24){g.fill(x-n,y-1,x+n,y+1,0xFF42677A);g.fill(x-1,y-n,x+1,y+n,0xFF42677A);}
  g.fill(x-3,y-3,x+3,y+3,0xFFFFFFFF);
  g.drawCenteredString(font,"Radar display scaffold — regional precipitation feed pending",x,y+100,0xFFBBD5E4);super.render(g,mx,my,p);
 }
 @Override public boolean isPauseScreen(){return false;}
}
