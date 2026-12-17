# Atmosphere
**Atmosphere ALPHA v1.0.0** targets Minecraft Java Edition 1.21.1, NeoForge 21.1.219 and Java 21. Single-player only.

## Included in v1.0.0-alpha
- Persistent world-level pressure systems, humidity and thermal anomalies.
- Local pressure, pressure tendency, humidity, pressure-gradient wind and first-pass front diagnostics.
- Server-authoritative weather snapshots over the NeoForge 1.21.1 custom payload API.
- Compact two-panel HUD with live atmospheric values and a preliminary temperature outlook.
- Weather-linked cloud cover using moisture/saturation, falling pressure, pressure-gradient fronts and convective potential together.
- Procedural rounded 3D cloud clusters with stable absolute world-grid coordinates, wind advection, cloud-type variations and shaded undersides.
- Camera movement changes only the view and visible cloud cells; it does not relocate the cloud field.
- Vanilla cloud rendering is disabled while Atmosphere's cloud layer is active.

## Known alpha limitations
- Cloud rendering is a procedural first pass, not physically based volumetric ray-marched clouds.
- Cloud types are Cirrus, Cumulus, Stratus, Nimbostratus, Cumulonimbus and Stratocumulus approximations.
- Custom rain, snow, hail, lightning and precipitation particles are not yet implemented. Vanilla precipitation remains disabled.
- Forecast temperatures are climate projections, not a fully evolving forecast model.
- The weather model is procedural and simplified, not a validated meteorological forecast model.
- Radar, main menu, complete settings UI, snow accumulation, and remaining planned systems are not yet implemented.

## Build
- JDK 21 required.
- Run build.bat.
- Copy the JAR from build/libs/ into the NeoForge 1.21.1 mods folder.

## Version scheme
- Vx.x.1: small fixes
- Vx.1.x: normal updates
- V1.x.x: major updates