# Atmosphere

**Atmosphere ALPHA v0.4.0** targets Minecraft Java Edition 1.21.1, NeoForge 21.1.x and Java 21. Single-player only.

## Implemented in v0.4.0-alpha
- Persistent pressure systems with gradual lifecycle changes, saved with the world and advanced independently of loaded chunks.
- Eight seeded high/low pressure systems with pressure, humidity and thermal anomaly fields.
- Local pressure sampling in hPa, humidity fields, thermal anomalies and pressure-gradient wind.
- Approximate northern-hemisphere geostrophic wind direction and speed.
- First-pass warm/cold front classification from pressure-gradient and thermal contrast.
- Server-authoritative weather snapshots synchronized through the NeoForge 1.21.1 custom payload API.
- Split compact HUD with temperature, feels-like temperature, pressure, humidity, wind and front status.
- Vanilla rain, thunder and weather cycle remain disabled; vanilla cloud rendering remains forced OFF.

## Limitations
The meteorological model is procedural and simplified, not a validated forecast model. Fronts are locally diagnosed, not yet tracked as complete moving front geometry. Weather labels describe atmospheric conditions; custom 3D clouds and custom precipitation are not implemented. The temperature outlook is still a climate projection, not a pressure-based forecast.

## Build
- JDK 21 required.
- Run build.bat.
- Copy the JAR from build/libs/ into the NeoForge 1.21.1 mods folder.

## Version scheme
- Vx.x.1: small fixes
- Vx.1.x: normal updates
- V1.x.x: major updates
