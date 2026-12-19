# Changelog

## 0.4.1 — Natural cloud distribution and storm systems

- Added a cloud profile system that generates overlapping cloud layers from the local weather state.
- Replaced repeated per-cell cloud lobes with connected mesh sheets driven by multi-scale spatial density fields.
- Added natural coverage masks for thin high clouds, scattered cumulus, broken mid-level clouds and continuous precipitation decks.
- Added cirrocumulus, cumulus congestus, lenticular, mammatus, shelf-cloud and fractus cloud families.
- Added long, wind-aligned nimbostratus and altostratus precipitation shields for steady rain, snow and sleet.
- Added a connected ring-built cumulonimbus tower with a broad base, narrowing updraft column and high storm top.
- Added broad wind-spread anvil layers, shelf clouds and mammatus beneath severe storm formations.
- Made automatic precipitation classifications select nimbostratus or cumulonimbus families instead of retaining unrelated high-level cloud labels.
- Reduced blanket thunderstorm fog so terrain remains visible during storms.
- Updated the build, mod metadata and CI artifact to 0.4.1.

### Known limitations

Clouds are connected procedural surface meshes, not a fully ray-marched volumetric shader. Physical light scattering, cloud self-shadowing and projected world cloud shadows are not implemented. Weather and rendering remain client-side; server-authoritative multiplayer synchronization and vanilla world precipitation effects remain future work.

## 0.4.0 — Realistic cloud formations and dynamic atmosphere

- Replaced smooth capsule-like clouds with noise-displaced 3D cloud formations.
- Added separate geometry profiles for high wisps, layered cloud sheets, cumulus turrets, towering cumulus, cumulonimbus towers and spreading anvils.
- Added nimbostratus and altocumulus cloud families.
- Added irregular cloud surface displacement, more natural cloud bases and storm-darkened cloud undersides.
- Added an independent weather-tinted sky dome between the sky and terrain rendering stages.
- Added weather-dependent sky-light attenuation through Forge's lightmap extension, plus fog tint and storm-horizon fog.
- Increased cloud detail settings to Low / Medium / High / Ultra.
- Added cloud-shading and atmospheric-lighting controls.
- Corrected manual weather presets so their cloud type, cloud cover, cloud growth and precipitation agree with the selected weather.
- Kept the vanilla Overworld cloud and vanilla precipitation render passes suppressed.

## 0.3.1 — Cloud visibility fix

- Fixed unbounded wind advection that moved regional cloud meshes thousands of blocks away as world age increased.
- Replaced cumulative displacement with bounded wind-aligned sway while keeping cloud cells anchored to world regions.
- Added cloud mesh cell diagnostics to the HUD to verify the render stage is submitting cloud geometry.

## 0.3.0 — Atmosphere and cloud rendering

- Registered Atmosphere's Overworld dimension effects using Forge's RegisterDimensionSpecialEffectsEvent.
- Suppressed vanilla cloud rendering and added a camera-relative 3D cloud mesh renderer.
- Added cloud silhouettes for high wisps, layered clouds, cumulus, towering cumulus, cumulonimbus and anvils.
- Added wind advection, regional cloud samples, cloud shading and quality levels.
- Suppressed vanilla precipitation rendering so the Atmosphere precipitation particles are not doubled.
- Added lightning particle chains, screen flashes and delayed thunder audio.
- Added custom cloud visibility and cloud detail controls to the settings screen.

## 0.2.0 — Core weather update

- Added regional pressure, humidity and temperature fields.
- Added pressure-gradient wind, estimated vertical wind shear and terrain-driven orographic uplift / lee-side drying.
- Added cloud cover, cloud-growth tendency and cloud family classification.
- Added live precipitation particles for rain, snow, sleet and hail.
- Added the weather HUD, sampled local precipitation radar and client settings.
- Updated the build to Forge 1.21.1-52.1.22 and added Java 21 / Gradle CI.
