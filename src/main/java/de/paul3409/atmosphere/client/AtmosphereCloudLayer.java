package de.paul3409.atmosphere.client;
/** Low-cost animated cloud density field for the cloud renderer integration. */
public final class AtmosphereCloudLayer {
 private AtmosphereCloudLayer(){}
 public static float densityAt(double x,double z,long time,int quality){
  double a=Math.sin((x+time*.015)*.006)*Math.cos((z-time*.009)*.005);
  double b=Math.sin((x-z+time*.007)*.018)*.22;
  return (float)Math.max(0,Math.min(1,(a+b+.35)*quality*.32));
 }
}
