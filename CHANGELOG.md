# Changelog

## 0.2.0 — Core weather update

- Replaced chunk-region step noise with smoothly interpolated, multi-scale pressure and moisture fields.
- Added pressure-gradient wind, estimated vertical wind shear and terrain-driven orographic uplift / lee-side drying.
- Added cloud cover, cloud-growth tendency and cloud family classification.
- Added live precipitation particles for rain, snow, sleet and hail.
- Reworked the weather HUD to use Forge's 1.21.1 layered GUI registration event.
- Added a sampled local precipitation radar.
- Added functional client-session controls for manual weather, HUD visibility, precipitation and particle density.
- Updated the build to Forge 1.21.1-52.1.22 and added a Java 21 / Gradle CI build.

### Known limitations

Cloud types are currently simulated data rather than a bespoke volumetric cloud renderer. Weather does not yet alter vanilla world rainfall, block wetness, crop hydration or snow accumulation. Weather overrides are client-local, and lightning/thunder audio plus multiplayer weather synchronization are planned for later milestones.
