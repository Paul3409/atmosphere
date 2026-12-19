# Changelog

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

### Known limitations

Cloud geometry is a lightweight multi-puff mesh, not a fully volumetric ray-marched system. Cloud lighting/shadowing is approximate. Weather, cloud fields and storm effects are client-side; there is no server-authoritative multiplayer weather synchronization yet. Vanilla world rain state, wet blocks and snow accumulation are not modified.

## 0.2.0 — Core weather update

- Added regional pressure, humidity and temperature fields.
- Added pressure-gradient wind, estimated vertical wind shear and terrain-driven orographic uplift / lee-side drying.
- Added cloud cover, cloud-growth tendency and cloud family classification.
- Added live precipitation particles for rain, snow, sleet and hail.
- Added the weather HUD, sampled local precipitation radar and client settings.
- Updated the build to Forge 1.21.1-52.1.22 and added Java 21 / Gradle CI.
