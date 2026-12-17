# Atmosphere

**Atmosphere ALPHA v0.2.0** targets Minecraft Java Edition 1.21.1 with NeoForge and Java 21. The mod is designed for single-player worlds and owns its weather simulation instead of modifying vanilla weather.

## Implemented in v0.2.0-alpha

- Persistent world-level Atmosphere data stored with the Overworld.
- A simulation clock that advances while the world is open and is saved with the world.
- A first-pass temperature model using biome baseline, season, time of day, and altitude.
- Four 30-day seasons: spring, summer, autumn, and winter.
- A top-left HUD with Minecraft time, season, clear-weather status, and air/feels-like temperature.
- Rebindable H key to toggle the HUD (Options → Controls → Atmosphere).
- Vanilla weather cycle disabled and vanilla rain/thunder forcibly held off in every dimension.
- Build and development-client scripts automatically bootstrap the Gradle Wrapper JAR when it is missing.

## Current limitations

This milestone is the foundation, not the finished weather simulation. The weather state is currently clear; there are no custom clouds, rain, snow, fronts, wind, radar, or meteorological forecast yet. The forecast area is reserved for the next weather-engine milestones. The feels-like temperature currently equals air temperature until wind and humidity are implemented.

## Requirements

- Windows 10/11 for the included batch scripts
- 64-bit JDK 21
- Internet access for the first Gradle/NeoForge dependency download

## Build and run

1. Extract the project ZIP.
2. Run setup.bat once if you want to verify Java and Gradle setup.
3. Run build.bat to compile the mod. It bootstraps the wrapper automatically if needed.
4. Run run_client.bat to launch the NeoForge development client.

The built mod JAR is placed in build/libs/.

## Version scheme

- Vx.x.1: small updates and bug fixes
- Vx.1.x: regular updates
- V1.x.x: major updates

Development release: **ALPHA v0.2.0**.
