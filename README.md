# Atmosphere 0.6.0 — Forge 1.21.1

Atmosphere is a regional weather and custom cloud overhaul for **Minecraft 1.21.1 on Forge only**. It requires Java 21 and Forge 52.1.22 or newer in the 52.1.x line.

## 0.6.0 — Density clouds and natural precipitation fields

### Cloud renderer overhaul
- Replaced the 0.5.0 top/bottom cloud-sheet quad grid with a three-dimensional density field extracted using marching tetrahedra.
- Renders two nested low-opacity density surfaces: a soft outer cloud boundary and a denser inner body.
- Uses multi-scale 3D noise for broad structure, medium billows and fine internal variation.
- Builds connected surfaces rather than independent rectangular top/bottom panels, removing the source of the large grid rectangles and stretched panel triangles from earlier screenshots.
- Caches world-centred cloud vertex data and reuses it across several render frames to reduce repeated CPU meshing.
- Cloud detail, density and softness settings remain active and affect the new density surface.
- Cumulonimbus retains a broad lower base, narrowing updraft and high storm top; the underside uses smooth density bulges for integrated mammatus instead of separate hanging droplets.
- Anvil and shelf layers remain separate atmospheric parts of the same storm profile.

### Rain curtains and virga
- Replaced evenly spaced vertical rain ribbons with irregular, connected translucent curtain surfaces.
- Curtain opacity uses a smooth density field with broad and fine variation, wind warp and irregular edges.
- Multiple distant curtain bands can appear under large convective systems.
- Virga lowers the curtain's end point above terrain according to humidity and precipitation and fades the lower edge so the rain appears to evaporate.
- Curtain geometry is independent of the local close-up particle geometry.

### Precipitation particles
- Enlarged camera-local rain streaks, snowflake crosses and faceted hail pellets.
- Particle size and independent rain / snow / sleet / hail density controls remain adjustable.
- Sleet mixes rain streaks and snowflakes; hail has its own pellet and impact appearance.
- Rain splash and hail impact accents remain enabled where applicable.
- Vanilla rain and snow rendering remains suppressed to prevent duplicate particles.

### Retained 0.5 weather tools
- Interactive 15 × 15 radar with precipitation, cloud cover and wind modes.
- Short, medium and long radar range, rotating sweep, click-to-inspect cells and live local readings.
- Gradual weather transitions for temperature, pressure, humidity, wind, cloud cover and precipitation.
- Approaching, developing and dissipating storm status in the HUD.
- Configurable lightning frequency, brightness/branching, thunder volume and storm darkness.
- Three-page settings for clouds, precipitation, lightning and transitions.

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

The mod JAR is written to `build/libs/atmosphere-0.6.0.jar`. GitHub Actions builds the project on pushes and pull requests and uploads the JAR as an artifact.

## Rendering scope and limitations

Clouds use a three-dimensional density field and connected marching-tetrahedra mesh surfaces. This is a volumetric-style surface approximation, **not a ray-marched participating-media shader**. It does not yet calculate physically based light scattering, per-sample cloud self-shadowing or terrain-projected cloud shadow maps. Those remain future rendering milestones.

Rain curtains and virga are visual precipitation effects. Weather transitions and regional radar samples remain client-side; they are not yet authoritative synchronized multiplayer weather. Atmosphere precipitation does not yet wet blocks or accumulate snow on the ground.

No NeoForge dependencies, metadata, classes or build plugins are used.
