# Changelog

## Atmosphere ALPHA v1.2.0
- Added orographic lift and lee-side subsidence/drying derived from actual Minecraft terrain height samples along and across the local wind.
- Added four altitude-dependent wind layers with separate veering, speed, gust and spatial perturbation profiles.
- Added separate client advection offsets for surface, mid-level and upper-level cloud layers.
- Added deterministic per-cloud-cell spatial flow variation; cells retain consistent world-time offsets after cache eviction and recreation.
- Added terrain-aware local cloud refinement using only already-loaded client chunks.
- Cloud growth now responds to moisture, saturation, thermal convection, frontal lift, terrain uplift and descending lee flow.
- Added storm-energy and vertical-lift diagnostics to the weather snapshot payload.
- Cumulonimbus towers now expand with convective storm energy and their anvil is oriented by upper-level wind.
- Cloud cover and shape transitions remain smoothed over time to avoid abrupt popping.

## Atmosphere ALPHA v1.1.4
- Added gradual cloud-cover formation and dissipation with a slow response to changing atmospheric cover.
- Added continuously evolving low-amplitude cloud contours and subtle cloud-body expansion/contraction.
- Added world-time gust modulation to cloud advection.
- Added altitude-dependent cloud wind veering and increased high-level wind speed.
- Improved server wind-vector normalization and added near-surface friction plus coherent gust variation.
- Added persistent M-menu controls for gust intensity and vertical wind shear.

## Atmosphere ALPHA v1.1.3
- Corrected the actual AFTER_SKY camera rotation bug: NeoForge dispatches this stage before vanilla pushes the camera model-view matrix onto RenderSystem's global stack. The renderer now temporarily applies event.getModelViewMatrix() for the cloud draw, then restores the previous matrix in a finally block.
- Camera-relative vertex translation and the explicit event view rotation are now each applied exactly once; cloud simulation positions remain world-anchored.

## Atmosphere ALPHA v1.1.2
- Fixed cloud view-space submission: subtract camera position from world-space vertices before the active camera-rotation matrix is applied. Cloud cells remain anchored to deterministic world coordinates; camera yaw/pitch cannot move them around the world origin.
- Restored world-time wind advection for the cloud field. Wind displacement is independent from camera position and survives cloud-cell cache refreshes while the world is loaded.
- Added persistent M-menu controls for cloud height, visible range, density and wind-driven motion. Each control directly changes the renderer.

## Atmosphere ALPHA v1.1.1
- Fixed the AFTER_SKY coordinate-space mistake: the stage receives a fresh identity PoseStack, while Minecraft's active world model-view matrix already contains camera translation and rotation.
- Cloud vertices are now submitted in absolute world coordinates with an identity local transform; camera translation is no longer subtracted a second time.
- Temporarily disabled wind advection and wind-derived cloud heading to isolate the camera transform during in-game verification.
- Kept deterministic grid-based cloud positions, cloud shapes, height layers, and sun-angle shading.


## Atmosphere ALPHA v1.1.0
- Combined the camera/world-coordinate correction with the next cloud-rendering improvement pass.
- Cloud-cell positions are stable absolute world coordinates; camera position only selects nearby objects to render.
- Added a local cloud-cell cache with per-cell position and smoothed wind velocity, integrated on world simulation ticks rather than derived from camera motion.
- Removed camera/time-based global cloud offsets that made the entire field appear to drift as a unit.
- Increased cloud mesh tessellation and added deterministic multi-frequency contour irregularity.
- Added separate cloud shapes and altitude bands for Cirrus, Cumulus, Stratus, Stratocumulus, Nimbostratus and Cumulonimbus.
- Added wind-oriented cloud elongation, multi-layer clusters, cumulonimbus towers and anvil tops.
- Added analytical sun-angle lighting with diffuse highlights, ambient fill and darker undersides.
- Enabled depth testing for the sky-stage cloud geometry so subsequently rendered terrain can occlude distant clouds.

## Atmosphere ALPHA v1.0.0
- Connected cloud amount to humidity, dew-point saturation, pressure level, falling pressure, fronts and convective potential.
- Added local pressure tendency to the persistent atmospheric simulation and network snapshot.
- Added pressure-aware weather and cloud-type classification.
- Replaced flat cloud quads with rounded multi-puff 3D cloud clusters and shaded undersides.
- Added shape variations for Cirrus, Cumulus, Stratus, Nimbostratus and Cumulonimbus approximations.
- Anchored cloud cells to deterministic absolute world-grid coordinates.
- Corrected the AFTER_SKY camera-relative render transform for NeoForge 1.21.1.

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