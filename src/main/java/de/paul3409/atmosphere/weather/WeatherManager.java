package de.paul3409.atmosphere.weather;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber
public final class WeatherManager {
 private static final Map<UUID,WeatherCell> CELLS=new ConcurrentHashMap<>();
 private static final Map<UUID,WeatherType> OVERRIDES=new ConcurrentHashMap<>();
 private static long tick;
 private WeatherManager(){}
 public static void initialize(MinecraftServer server){CELLS.clear();OVERRIDES.clear();tick=0;}
 @SubscribeEvent public static void onLevelTick(TickEvent.LevelTickEvent e){
  if(e.phase!=TickEvent.Phase.END || !(e.level instanceof ServerLevel level) || level.dimension()!=Level.OVERWORLD || level.getGameTime()%40!=0)return;
  tick++;
  for(var player:level.players()){
   BlockPos p=player.blockPosition(); UUID id=regionId(regionKey(p));
   WeatherCell cell=simulate(level,p,regionKey(p),CELLS.get(id));
   WeatherType forced=OVERRIDES.get(id); if(forced!=null)cell=cell.withWeather(forced);
   CELLS.put(id,cell);
  }
 }
 private static WeatherCell simulate(ServerLevel level,BlockPos p,long region,WeatherCell old){
  double n1=noise(region,tick/90),n2=noise(region^0x5DEECE66DL,tick/210),n3=noise(region^0xBEEF,tick/35);
  double altitude=p.getY(),temp=(level.getBiome(p).value().getBaseTemperature()-.8)*32-Math.max(0,altitude-64)*.006+n1*4.5;
  double humidity=clamp(.52+n2*.31+Math.sin(tick*.006+region*.000013)*.12,.05,.99);
  double pressure=1013.25+n1*13+n3*5,instability=clamp(temp/34+humidity*.82-.72+n3*.15,0,1.4);
  double angle=tick*.00162+ n1*1.6,speed=.08+Math.abs(n2)*.32+(1013.25-pressure)*.012;
  double wx=Math.cos(angle)*speed,wz=Math.sin(angle)*speed,shear=clamp(Math.abs(n3)*.7+speed*.45,0,1);
  int surface=level.getHeight(Heightmap.Types.MOTION_BLOCKING,p.getX(),p.getZ());
  double relief=Math.max(0,surface-90),exposure=(wx+wz)*.5*Math.min(1,relief/90);
  humidity=clamp(humidity+exposure*.17-Math.max(0,-exposure)*.13,.02,1);
  double growth=humidity*.55+instability*.3+Math.max(0,exposure)*.3-.37;
  double water=clamp((old==null?.18:old.cloudWater())+growth*.08-(growth<0?.035:0),0,1);
  CloudType cloud=cloud(water,instability,humidity,pressure);
  WeatherType weather=weather(humidity,instability,temp,cloud,shear);
  int precip=weather==WeatherType.CLEAR||weather==WeatherType.CLOUDY?0:(int)clamp((humidity-.48)*170+water*70,0,100);
  return new WeatherCell(pressure,humidity,temp,instability,wx,wz,shear,water,growth,weather,cloud,precip,level.getGameTime());
 }
 private static CloudType cloud(double w,double i,double h,double p){
  if(w<.12)return h<.35?CloudType.NONE:CloudType.CIRRUS;
  if(w<.25)return CloudType.CIRROSTRATUS;
  if(w<.38)return p<1008?CloudType.ALTOSTRATUS:CloudType.STRATOCUMULUS;
  if(i>.95&&w>.68)return CloudType.CUMULONIMBUS;
  if(i>.62&&w>.48)return CloudType.TOWERING_CUMULUS;
  if(h>.82)return CloudType.STRATUS;
  return CloudType.CUMULUS;
 }
 private static WeatherType weather(double h,double i,double t,CloudType c,double shear){
  if(c==CloudType.CUMULONIMBUS&&i>1.05&&shear>.62)return WeatherType.SUPERCELL;
  if(c==CloudType.CUMULONIMBUS||(i>.92&&h>.78))return WeatherType.THUNDERSTORM;
  if(h<.5)return c==CloudType.NONE?WeatherType.CLEAR:WeatherType.CLOUDY;
  if(h<.69)return WeatherType.CLOUDY;
  if(t<=-1.5)return WeatherType.SNOW;
  if(t<2.5)return WeatherType.SLEET;
  if(i>.7)return WeatherType.SHOWERS;
  return WeatherType.RAIN;
 }
 private static long regionKey(BlockPos p){return ((long)Math.floorDiv(p.getX(),512)<<32)^(Math.floorDiv(p.getZ(),512)&0xffffffffL);}
 private static UUID regionId(long k){return new UUID(k,k*31+17);}
 private static double noise(long seed,long step){long x=seed^(step*0x9E3779B97F4A7C15L);x^=x>>>30;x*=0xBF58476D1CE4E5B9L;x^=x>>>27;x*=0x94D049BB133111EBL;x^=x>>>31;return ((x>>>11)*0x1.0p-53)*2-1;}
 private static double clamp(double v,double a,double b){return Math.max(a,Math.min(b,v));}
 public static WeatherCell get(ServerLevel l,BlockPos p){return CELLS.getOrDefault(regionId(regionKey(p)),new WeatherCell(1013,.45,14,.2,.1,.1,.1,.15,0,WeatherType.CLEAR,CloudType.NONE,0,l.getGameTime()));}
 public static void setOverride(ServerLevel l,BlockPos p,WeatherType t){OVERRIDES.put(regionId(regionKey(p)),t);}
 public static void clearOverride(ServerLevel l,BlockPos p){OVERRIDES.remove(regionId(regionKey(p)));}
}
