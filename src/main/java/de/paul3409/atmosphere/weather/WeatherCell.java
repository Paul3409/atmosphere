package de.paul3409.atmosphere.weather;
public record WeatherCell(double pressureHpa, double humidity, double temperatureC, double instability,
 double windX, double windZ, double shear, double cloudWater, double cloudGrowth,
 WeatherType weather, CloudType cloud, int precipitation, long updatedAt) {
 public WeatherCell withWeather(WeatherType type) {
  return new WeatherCell(pressureHpa, humidity, temperatureC, instability, windX, windZ, shear,
   cloudWater, cloudGrowth, type, cloud, precipitation, updatedAt);
 }
}
