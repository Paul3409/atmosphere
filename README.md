# Atmosphere
**Atmosphere ALPHA v1.1.4** targets Minecraft Java Edition 1.21.1, NeoForge 21.1.219 and Java 21. Single-player only.

## Included in v1.1.4-alpha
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
- Cloud cover now forms and dissipates gradually; cloud contours evolve continuously instead of remaining perfectly static.
- Cloud layers experience altitude-dependent wind veering and speed changes. Gust modulation is simulated in world time.
- Wind direction is normalized independently of speed and near-surface friction reduces the surface wind relative to the free-atmosphere flow.
- M settings now include persistent gust intensity and vertical wind shear controls.
- Cloud rendering is a procedural mesh approximation, not volumetric ray-marched cloud rendering.
- Wind is sampled from the player's current local weather snapshot and smoothed across nearby cloud objects. Vertical shear is a first-pass profile, not yet a globally solved 3D wind field for every cloud cell.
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