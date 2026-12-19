# Atmosphere 0.4.0 — Forge 1.21.1

Atmosphere is a regional weather and custom cloud overhaul for **Minecraft 1.21.1 on Forge only**. It requires Java 21 and Forge 52.1.22 or newer in the 52.1.x line.

## 0.4 cloud and dynamic atmosphere update

- Replaces repeated smooth capsule meshes with noise-displaced 3D cloud formations.
- Distinct formations for cirrus, cirrostratus, altocumulus, altostratus, stratus, stratocumulus, nimbostratus, cumulus, towering cumulus, cumulonimbus and anvil clouds.
- Convective formations use stacked vertical towers and broad anvil tops; layered clouds use wide, flattened connected sheets.
- Multi-scale surface displacement, irregular lobe sizes, flattened cloud bases and top/bottom shading.
- New weather-tinted sky dome drawn between the sky and terrain passes. Storms and heavy precipitation darken the sky without reintroducing vanilla clouds.
- Forge lightmap adjustment reduces sky illumination during overcast, rain, hail and thunderstorms while preserving block-emitted light.
- Weather-dependent fog tint and thick storm-horizon fog.
- Manual weather presets now change cloud family, cloud cover, cloud growth and precipitation together. Thunderstorm and supercell presets no longer inherit a cirrostratus forecast.
- Settings now include Low / Medium / High / Ultra cloud detail, cloud shading and Low / Medium / High atmospheric lighting.

## Controls

- **H** — toggle weather HUD
- **R** — open precipitation radar
- **M** — open weather settings

The default bindings can be changed in Minecraft's Controls menu.

## Build

Requires JDK 21 and Gradle 8.8. From the project directory run:

```bash
gradle build
```

The mod JAR is written to `build/libs/atmosphere-0.4.0.jar`. GitHub Actions builds the project on pushes and pull requests and uploads the JAR as an artifact.

## Rendering scope

Clouds are now irregular, noise-sculpted 3D surface formations rather than the previous repeated ellipsoids. They use multiple displaced mesh layers and family-specific silhouettes. This milestone is **not yet a fully ray-marched volumetric shader**: light scattering, physically correct cloud self-shadowing and world-position cloud shadows remain future work.

The sky tint and sky-light dimming react to the local weather sample. Cloud shading is a broad regional approximation, not a directional shadow map that projects each individual cloud onto terrain. Weather and rendering remain client-side; vanilla world rain state, block wetness, crop hydration and snow accumulation are not modified. Multiplayer weather synchronization and server-authoritative weather remain future work.

Vanilla Overworld clouds remain suppressed in all Atmosphere settings. Turning off Atmosphere clouds leaves no vanilla cloud fallback.

No NeoForge dependencies, metadata, classes or build plugins are used.
