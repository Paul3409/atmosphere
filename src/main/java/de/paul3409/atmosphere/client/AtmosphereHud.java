package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.Atmosphere;
import de.paul3409.atmosphere.core.AtmosphereClimate;
import de.paul3409.atmosphere.network.AtmosphereClientWeather;
import de.paul3409.atmosphere.network.AtmosphereWeatherPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import java.util.Locale;

@EventBusSubscriber(modid=Atmosphere.MOD_ID,value=Dist.CLIENT)
public final class AtmosphereHud {
    private static boolean enabled=true;
    private static final float HUD_SCALE=0.78F;
    private static final int[] HOURS={8,14,19,2};
    private static final String[] LABELS={"Morgen","Mittag","Abend","Nacht"};
    private AtmosphereHud(){}
    public static void toggle(){enabled=!enabled;}

    @SubscribeEvent public static void onRenderGui(RenderGuiEvent.Post event) {
        if(!enabled)return;
        Minecraft mc=Minecraft.getInstance();
        if(mc.player==null||mc.level==null||mc.screen!=null)return;
        Level level=mc.level;BlockPos pos=mc.player.blockPosition();long day=level.getDayTime();
        AtmosphereWeatherPayload w=AtmosphereClientWeather.get();
        double base=AtmosphereClimate.temperatureCelsius(level,pos,day,30);
        double temp=w==null?base:w.airTemperature(),feels=w==null?temp:w.feelsLike();
        GuiGraphics g=event.getGuiGraphics();g.pose().pushPose();g.pose().scale(HUD_SCALE,HUD_SCALE,1.0F);
        int width=(int)(mc.getWindow().getGuiScaledWidth()/HUD_SCALE);
        int lx=8,ty=8,lw=176,lh=124;
        panel(g,lx,ty,lw,lh);
        g.drawString(mc.font,"ATMOSPHERE",lx+8,ty+7,0xFFBFE8FF,false);
        g.drawString(mc.font,"Zeit: "+time(day),lx+8,ty+21,0xFFE7EEF5,false);
        g.drawString(mc.font,"Jahreszeit: "+AtmosphereClimate.getSeason(day,30),lx+8,ty+33,0xFFE7EEF5,false);
        g.drawString(mc.font,"Wetter: "+(w==null?"Wird geladen":w.weather()),lx+8,ty+45,0xFFE7EEF5,false);
        g.drawString(mc.font,String.format(Locale.ROOT,"Temperatur: %.1f °C",temp),lx+8,ty+57,0xFFFFD18A,false);
        g.drawString(mc.font,String.format(Locale.ROOT,"Gefühlt: %.1f °C",feels),lx+8,ty+69,0xFFE7EEF5,false);
        if(w!=null){
            g.drawString(mc.font,String.format(Locale.ROOT,"Luftdruck: %.1f hPa",w.pressure()),lx+8,ty+82,0xFFE7EEF5,false);
            g.drawString(mc.font,String.format(Locale.ROOT,"Feuchte: %.0f %%",w.humidity()),lx+8,ty+94,0xFFE7EEF5,false);
            g.drawString(mc.font,String.format(Locale.ROOT,"Wind: %s %.1f m/s",direction(w.windX(),w.windZ()),Math.sqrt(w.windX()*w.windX()+w.windZ()*w.windZ())),lx+8,ty+106,0xFFE7EEF5,false);
        }
        int rw=174,rh=82,rx=Math.max(lx+lw+12,width-rw-8);
        panel(g,rx,ty,rw,rh);g.drawString(mc.font,"WETTERAUSBLICK",rx+8,ty+7,0xFFBFE8FF,false);
        for(int i=0;i<HOURS.length;i++){
            long future=nextHour(day,HOURS[i]);
            double ft=AtmosphereClimate.temperatureCelsius(level,pos,future,30);
            g.drawString(mc.font,String.format(Locale.ROOT,"%-7s %5.1f °C",LABELS[i],ft),rx+8,ty+22+i*12,0xFFE7EEF5,false);
        }
        if(w!=null)g.drawString(mc.font,"Front: "+w.front(),rx+8,ty+70,0xFFFFD18A,false);
        g.pose().popPose();
    }
    private static void panel(GuiGraphics g,int x,int y,int w,int h){g.fill(x,y,x+w,y+h,0xB9101722);g.fill(x,y,x+w,y+2,0xFF79BFE8);g.fill(x,y+2,x+1,y+h,0xFF405A70);}
    private static String direction(double x,double z){double d=(Math.toDegrees(Math.atan2(x,-z))+360)%360;String[] a={"N","NO","O","SO","S","SW","W","NW"};return a[((int)Math.round(d/45))%8];}
    private static long nextHour(long now,int h){long start=now-Math.floorMod(now,24000L);long target=start+Math.floorMod(h-6,24)*1000L;return target<now?target+24000L:target;}
    private static String time(long t){long n=Math.floorMod(t,24000L);return String.format(Locale.ROOT,"%02d:%02d",(n/1000+6)%24,(n%1000)*60/1000);}
}
