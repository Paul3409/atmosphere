# Changelog

## 0.6.0 — Density clouds and natural precipitation fields

- Replaced the flat top/bottom cloud-sheet renderer with a 3D density field extracted using marching tetrahedra.
- Added two nested low-opacity density surfaces for softer cloud edges and a denser cloud body.
- Added multi-scale 3D noise for broad cloud masses, billows and internal density variation.
- Added cached world-centred cloud geometry to avoid rebuilding the full cloud mesh on every rendered frame.
- Integrated mammatus into the cumulonimbus lower density boundary as broad rounded bulges rather than separate detached droplets.
- Preserved broad cumulonimbus bases, narrowing updrafts, tall storm tops, anvils and shelf layers.
- Replaced parallel rain ribbons with connected, irregular density-masked precipitation curtain sheets.
- Added smoothly varied rain curtain opacity, wind-driven warping and irregular curtain boundaries.
- Improved virga by ending and fading the curtain above terrain according to humidity and precipitation.
- Enlarged local rain streak, snowflake and hail geometry while retaining separate precipitation density and particle-size controls.
- Preserved the interactive radar, weather transition controller, lightning controls and three-page settings menu.
- Updated build metadata and CI artifact naming to 0.6.0.

### Known limitations

Clouds are connected density-isosurface meshes, not a fully ray-marched volumetric shader. Physical light scattering, cloud self-shadowing and terrain-projected cloud shadows remain future work. Weather transitions and radar remain client-side. Rain curtains and virga are visual effects; the vanilla world is not yet made wet and snow does not accumulate from the Atmosphere precipitation system.

## 0.5.0 — Weather effects, radar and transitions

- Increased cloud sheet resolution and added cloud density / edge-softness controls.
- Replaced pointed mammatus drops with shallow rounded pouches fused to the cloud underside.
- Rebuilt the radar with 15 × 15 regional sampling, three display modes, three ranges, a rotating sweep, cell selection and live sample details.
- Added distant rain curtains and virga.
- Added independent rain, snow, sleet and hail particle density settings plus particle-size scaling.
- Added rain splash and hail sparkle effects.
- Added smoothed weather transitions for cloud cover, temperature, pressure, humidity, wind and precipitation, with approaching/developing/dissipating storm labels.
- Added configurable lightning frequency, lightning brightness/branching and thunder volume.
- Added storm darkness and weather-transition-speed settings.
- Reworked the M settings screen into three pages for clouds/weather, precipitation, and lightning/transitions.

### Known limitations

Clouds remain procedural surface meshes rather than a ray-marched volumetric shader. Physical light scattering, self-shadowing, and terrain-projected cloud shadows remain future work. Weather transitions are client-side and not synchronized across multiplayer clients. Rain curtains and virga are visual effects; the vanilla world is not yet made wet and snow does not accumulate from the Atmosphere precipitation system.

## 0.4.1 — Natural cloud distribution and storm systems

- Added a cloud profile system that generates overlapping cloud layers from the local weather state.
- Replaced repeated per-cell cloud lobes with connected mesh sheets driven by multi-scale spatial density fields.
- Added natural coverage masks for thin high clouds, scattered cumulus, broken mid-level clouds and continuous precipitation decks.
- Added cirrocumulus, cumulus congestus, lenticular, mammatus, shelf-cloud and fractus cloud families.
- Added long, wind-aligned nimbostratus and altostratus precipitation shields for steady rain, snow and sleet.
- Added a connected ring-built cumulonimbus tower with a broad base, narrowing updraft and high storm top.
- Added broad wind-spread anvil layers and shelf clouds.
- Made automatic precipitation classifications select nimbostratus or cumulonimbus families instead of retaining unrelated high-level cloud labels.
- Reduced blanket thunderstorm fog so terrain remains visible during storms.

## 0.4.0 — Realistic cloud formations and dynamic atmosphere

- Replaced smooth capsule-like clouds with noise-displaced 3D cloud formations.
- Added separate geometry profiles for high wisps, layered clouds, cumulus turrets, towering cumulus, cumulonimbus towers and spreading anvils.
- Added nimbostratus and altocumulus cloud families.
- Added irregular cloud surface displacement and weather-dependent sky/lightmap effects.

## 0.3.1 — Cloud visibility fix

- Fixed unbounded wind advection that moved regional cloud meshes thousands of blocks away as world age increased.
- Added cloud mesh diagnostics to the HUD.

## 0.3.0 — Atmosphere and cloud rendering

- Registered Atmosphere's Overworld dimension effects using Forge's RegisterDimensionSpecialEffectsEvent.
- Suppressed vanilla cloud rendering and added a camera-relative 3D cloud mesh renderer.
- Added lightning particle chains, screen flashes and delayed thunder audio.

## 0.2.0 — Core weather update

- Added regional pressure, humidity, temperature, wind and weather fields.
- Added precipitation particles, weather HUD, radar and client settings.
