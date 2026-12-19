# Atmosphere — Realistic Weather for Forge 1.21.1

Forge-only weather overhaul prototype for Minecraft 1.21.1 (Java 21).

## Systems
- Regional pressure, humidity, temperature, instability and wind fields.
- Cirrus, cirrostratus, altostratus, stratus, stratocumulus, cumulus, towering cumulus, cumulonimbus and anvil cloud classifications.
- Rain, snow, sleet, hail, showers, thunderstorms and supercell classification.
- Orographic uplift on exposed mountain slopes and lee-side drying.
- HUD (H), radar (R), and settings/manual weather screen (M).
- Server-side weather cell simulation.

## Build
Requires JDK 21. Run `./gradlew build` (Windows: `gradlew.bat build`). The JAR is in `build/libs/`.

## Limitations
The current cloud layer provides a density field for rendering integration; it is not yet a volumetric cloud renderer. Radar is a UI scaffold rather than a populated precipitation map. Weather cells are simplified deterministic approximations, not a meteorological fluid simulation. Hail is classified as a precipitation state but does not yet spawn hailstone entities.

Only Forge 1.21.1 dependencies, metadata and APIs are included.
