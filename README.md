# Atmosphere

**Atmosphere ALPHA v0.3.0** targets Minecraft Java Edition 1.21.1 with NeoForge and Java 21. The mod is single-player and is designed to own its weather simulation.

## Implemented in v0.3.0-alpha

- Compact split HUD: current conditions in the upper-left, forecast in the upper-right.
- HUD is scaled down and remains toggleable with the rebindable H key.
- Vanilla weather cycle, precipitation, and thunder are disabled.
- Vanilla cloud rendering is forced OFF in the client graphics options while Atmosphere is active.
- Persistent world-level simulation clock and weather state.
- Six persistent, moving pressure systems (alternating high and low pressure) initialized from the world seed.
- Pressure field sampling in hPa and a first-pass wind vector derived from local pressure gradients.
- Pressure systems advance independently of loaded chunks and are saved with the world.

## Current limitations

This is the first pressure/wind foundation, not a finished global meteorological model. Pressure systems currently use simplified Gaussian pressure fields and steady drift. There are not yet custom clouds, fronts, humidity, custom precipitation, lightning, radar, or a forecast derived from pressure systems. The HUD forecast remains a preliminary clear-sky temperature projection. Feels-like temperature remains equal to air temperature until humidity and wind chill are connected.

## Requirements

- Windows 10/11 for the included batch scripts
- 64-bit JDK 21
- Internet access for the first Gradle/NeoForge dependency download

## Build and run

1. Download and extract the project ZIP.
2. Run setup.bat if you want to verify Java and Gradle setup.
3. Run build.bat to compile the mod.
4. Copy the resulting JAR from build/libs/ into your NeoForge mods folder, replacing the older Atmosphere JAR.
5. Launch Minecraft 1.21.1 with NeoForge.

## Version scheme

- Vx.x.1: small updates and bug fixes
- Vx.1.x: regular updates
- V1.x.x: major updates

Development release: **ALPHA v0.3.0**.
