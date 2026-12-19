# Atmosphere 0.2.0 — Forge 1.21.1

Atmosphere is an evolving weather overhaul for **Minecraft 1.21.1 on Forge only**. It requires Java 21 and Forge 52.1.22 or newer in the 52.1.x line.

## 0.2 core update

- Deterministic, smoothly varying regional pressure and humidity fields.
- Pressure-gradient wind direction, speed and upper/lower-level shear estimates.
- Orographic uplift on rising windward terrain and drying on descending leeward terrain.
- Temperature lapse rate, cloud growth/dissipation tendency, cloud cover and cloud-family classification.
- Weather classifications for clear, cloudy, overcast, rain, showers, snow, sleet, hail, thunderstorms and supercells.
- Client-side precipitation particles using vanilla rain, snowflake and snowball particle types.
- Live top-left HUD with weather, cloud type, temperature, pressure, humidity and wind.
- Radar screen samples and displays a local precipitation field.
- Settings screen with local manual weather override, HUD toggle, precipitation toggle and particle density.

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

The mod JAR is written to `build/libs/atmosphere-0.2.0.jar`. A GitHub Actions workflow also builds the project on pushes and pull requests.

## Scope of this milestone

Weather is currently calculated deterministically on each client from world time, biome temperature, location and nearby terrain. This keeps local weather consistent for players at the same place without adding a network protocol yet. Manual overrides are client-local.

Precipitation is a real particle effect, but it does not yet change vanilla world rainfall, wet blocks, crop hydration or snow accumulation. Radar is a sampled local forecast map, not a long-range Doppler/radar physics model. Cloud families and cloud evolution are simulated as data; a dedicated volumetric cloud renderer, lightning bolt entities and thunder audio remain future work.

No NeoForge dependencies, metadata, classes or build plugins are used.
