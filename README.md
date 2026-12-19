# Atmosphere 0.5.0 — Forge 1.21.1

Atmosphere is a regional weather and custom cloud overhaul for **Minecraft 1.21.1 on Forge only**. It requires Java 21 and Forge 52.1.22 or newer in the 52.1.x line.

## 0.5.0 — Weather effects, radar and transitions

### Cloud rendering
- Increased cloud-sheet mesh resolution at every quality level to reduce visible rectangular panels.
- Added user-adjustable cloud density and edge softness.
- Increased storm-tower mesh resolution and replaced pointed mammatus drops with shallow, rounded pouches joined to the cloud underside.
- Reworked mammatus into broad, shallow rounded pouches fused to the storm underside instead of pointed hanging drops.
- Increased storm-tower ring and segment resolution.
- Kept the custom Overworld cloud renderer; vanilla clouds remain suppressed.

### Interactive radar
- Rebuilt the radar around a sampled 15 × 15 regional weather grid with short, medium and long range.
- Added precipitation, cloud-cover and wind modes.
- Added an animated sweep indicator, a selectable map cell and a live readout for its weather, cloud type, precipitation and wind.
- Radar samples now apply the active manual weather override, so manually selected storms are visible on the radar.

### Precipitation effects
- Added distant rain curtains as wind-driven translucent streak sheets under precipitation systems.
- Added virga: rain streaks fade and terminate above terrain when humidity/precipitation conditions favour evaporation.
- Added wind-driven fall variation and precipitation-specific density controls for rain, snow, sleet and hail.
- Added camera-local rain streaks, cross-shaped snowflakes and faceted hail pellets whose visible geometry responds to the particle-size control.
- Added rain splash particles and hail impact sparkle particles.
- Vanilla rain and snow rendering remains suppressed to prevent duplicate weather.

### Weather development and storm effects
- Added a weather transition controller that eases temperature, pressure, humidity, wind, cloud cover and precipitation over time.
- Weather category changes progress through approaching/developing/dissipating phases rather than switching instantly.
- Added adjustable lightning frequency and brightness, branching bolts on higher settings, and adjustable thunder volume.
- The HUD now displays weather transition phases while a front or storm is changing.

### Settings
The M menu is now split into three compact pages.

**Clouds & Weather**
- Manual weather
- Atmosphere cloud visibility
- Cloud detail
- Cloud shading / atmospheric lighting quality
- Cloud density
- Cloud softness
- HUD visibility

**Precipitation**
- Global precipitation particles on/off
- Independent rain, snow, sleet and hail density
- Particle size
- Distant rain curtains
- Virga / evaporation

**Lightning & Transitions**
- Lightning frequency
- Lightning brightness and branching
- Thunder volume
- Storm darkness
- Weather transition speed
- Storm darkness
- Weather transition speed

## Controls

- **H** — toggle weather HUD
- **R** — open interactive weather radar
- **M** — open Atmosphere settings

The default bindings can be changed in Minecraft's Controls menu.

## Build

Requires JDK 21 and Gradle 8.8. From the project directory run:

```bash
gradle build
```

The mod JAR is written to `build/libs/atmosphere-0.5.0.jar`. GitHub Actions builds the project on pushes and pull requests and uploads the JAR as an artifact.

## Rendering and simulation scope

Clouds remain procedural 3D surface meshes rather than a fully ray-marched volumetric shader. This version increases mesh density, smooths cloud-edge alpha, and changes mammatus geometry, but physically based light scattering, individual cloud self-shadowing and world-position shadow maps remain future work.

Weather transitions are client-side eased regional samples. They provide visible approach/development/dissipation rather than server-authoritative, network-synchronised weather fronts. Radar is generated from the local deterministic weather field. Rain curtains and virga are visual precipitation effects; precipitation does not yet wet blocks or accumulate snow in the world.

No NeoForge dependencies, metadata, classes or build plugins are used.
