# Atmosphere 0.3.0 — Forge 1.21.1

Atmosphere is an evolving regional weather overhaul for **Minecraft 1.21.1 on Forge only**. It requires Java 21 and Forge 52.1.22 or newer in the 52.1.x line.

## 0.3 atmosphere update

- Replaces the Overworld dimension effects with Atmosphere effects.
- **Suppresses vanilla cloud rendering** and draws Atmosphere's own cloud field instead.
- 3D cloud meshes with multiple puffs and cloud-family-specific silhouettes.
- Cirrus/cirrostratus streaks, layered stratus and altostratus, stratocumulus, cumulus, towering cumulus, cumulonimbus towers and anvil structures.
- Cloud formations have bounded wind-driven sway and remain anchored to their local world region; cloud fields refresh as the player travels and as weather evolves.
- Cloud shade and opacity respond to cloud cover and storm conditions.
- Lightning bolt particle chains, screen flashes and delayed thunder audio for convective weather.
- Custom precipitation particles remain in use; the vanilla rain/snow render pass is suppressed to avoid double-rendering.
- Cloud visibility and cloud detail controls added to the settings menu.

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

The mod JAR is written to `build/libs/atmosphere-0.3.0.jar`. GitHub Actions builds the project on pushes and pull requests and uploads the JAR as an artifact.

## Scope of this milestone

Atmosphere clouds now replace the vanilla Overworld cloud pass. The renderer creates translucent 3D cloud meshes from regional cloud data; it is a lightweight geometry renderer, **not yet a fully volumetric ray-marched atmosphere**. Cloud family selection and morphology are weather-driven approximations. The HUD reports how many regional cloud cells the renderer submitted so rendering failures are easier to diagnose. Cloud lighting, precipitation, lightning, sound and cloud movement are client-side.

Manual weather overrides and graphics preferences are client-local. Weather does not yet change vanilla world rain state, block wetness, crop hydration or snow accumulation. Multiplayer synchronization, server-authoritative weather, advanced volumetric lighting/shadows, and physically simulated storm dynamics remain future work.

No NeoForge dependencies, metadata, classes or build plugins are used.
