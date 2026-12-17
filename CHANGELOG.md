# Changelog

## Atmosphere ALPHA v0.4.0
- Added evolving persistent pressure-system state with humidity and thermal anomalies.
- Added local pressure, humidity, wind and front diagnostics.
- Added server-authoritative weather snapshot networking using NeoForge 1.21.1 custom payload registration.
- Extended split HUD with pressure, humidity, wind, and front status.
- Kept vanilla weather and vanilla clouds disabled.

## Atmosphere ALPHA v0.3.0
- Reworked the HUD into two compact panels: live conditions top-left and preliminary outlook top-right.
- Reduced HUD scale and panel dimensions.
- Forced vanilla cloud rendering OFF while Atmosphere is active.
- Added six persistent moving high/low pressure systems.
- Added pressure sampling and a first-pass pressure-gradient wind vector.
- Pressure systems move in world coordinates, independent of loaded chunks, and persist with the world.

## Atmosphere ALPHA v0.2.0
- Added persistent world-level simulation data and a first-pass seasonal temperature model.
- Added a top-left HUD with a rebindable H toggle.
- Disabled vanilla precipitation and thunder.
