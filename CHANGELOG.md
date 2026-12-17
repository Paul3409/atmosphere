# Changelog

## Atmosphere ALPHA v0.3.0
- Reworked the HUD into two compact panels: live conditions top-left and preliminary outlook top-right.
- Reduced HUD scale and panel dimensions.
- Forced vanilla cloud rendering OFF while Atmosphere is active.
- Added six persistent moving high/low pressure systems.
- Added pressure sampling and a first-pass pressure-gradient wind vector.
- Pressure systems move in world coordinates, independent of loaded chunks, and persist with the world.

## Atmosphere ALPHA v0.2.0
- Added persistent world-wide Atmosphere data stored with the Overworld.
- Added a saved simulation clock that pauses while the world is closed.
- Added first-pass biome, altitude, daily-cycle, and seasonal temperature calculations.
- Added a top-left HUD with time, season, weather status, and temperature.
- Added the rebindable H key to toggle the HUD.
- Disabled the vanilla weather cycle and held vanilla precipitation/thunder off in every dimension.
- Updated build and client-launch scripts to bootstrap the Gradle Wrapper automatically.
- Added German and English key-mapping translations.

## Atmosphere ALPHA v0.1.0
- Created the initial NeoForge 1.21.1 project structure.
- Added Java 21 and Gradle ModDevGradle configuration.
- Added Windows CMD scripts for setup checks, building, launching the dev client, and cleaning.
- Added initial mod metadata and documentation.
