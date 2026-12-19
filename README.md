# Atmosphere
**Atmosphere ALPHA v1.1.3** targets Minecraft Java Edition 1.21.1, NeoForge 21.1.219 and Java 21. Single-player only.

## Included in v1.1.1-alpha
- Persistent world-level pressure systems, humidity, thermal anomalies, pressure tendency, wind and front diagnostics.
- Server-authoritative weather snapshots over the NeoForge 1.21.1 custom payload API.
- Compact two-panel HUD with live atmospheric values and a preliminary temperature outlook.
- Weather-linked cloud cover using moisture/saturation, falling pressure, pressure-gradient fronts and convective potential together.
- Cloud cells are anchored to deterministic absolute world-grid coordinates. Camera position is used only to select and render nearby cloud objects; camera movement does not translate or regenerate existing cloud cells.
- AFTER_SKY drawing explicitly installs the NeoForge event camera matrix around the custom draw and uses camera-relative vertices. Cloud simulation coordinates remain absolute world coordinates; camera yaw/pitch are applied exactly once.
- Cloud cells are advected using local atmospheric wind in world time. The speed factor is configurable.
- Procedural cloud geometry has higher mesh resolution, irregular ellipsoid contours, individual cloud layers/heights, cloud-type-specific forms, wind-sheared shapes and sun-angle-based diffuse/ambient shading.
- Types include Cirrus, Cumulus, Stratus, Stratocumulus, Nimbostratus and Cumulonimbus approximations.
- Cloud rendering runs at AFTER_SKY using Minecraft's active world model-view matrix exactly once; cloud vertices are submitted in absolute world coordinates without a second camera translation.
- Vanilla cloud rendering is disabled while Atmosphere's cloud layer is active.

- Press M to open persistent client cloud settings: cloud height, visible range, density and wind-driven motion. Press H to toggle the HUD.

## Known alpha limitations
- Wind-driven cloud motion is temporarily disabled for v1.1.1 camera-transform verification and will return only after the in-game camera test passes.
- Cloud rendering is a procedural mesh approximation, not volumetric ray-marched cloud rendering.
- Wind is sampled from the player's current local weather snapshot and smoothed across nearby cloud objects; a fully global, independently solved 3D wind field for every cloud cell remains future work.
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