# Atmosphere 0.4.1 — Forge 1.21.1

Atmosphere is a regional weather and custom cloud overhaul for **Minecraft 1.21.1 on Forge only**. It requires Java 21 and Forge 52.1.22 or newer in the 52.1.x line.

## 0.4.1 — Natural cloud distribution and storm systems

### Cloud distribution
- Replaces one-cloud-type-per-region rendering with simultaneous high-, mid- and low-level cloud layers.
- Uses continuous multi-scale spatial density fields and domain warping to create connected cloud formations rather than repeated capsule/ellipsoid meshes.
- Cloud coverage controls gaps and fragments: scattered cumulus, broken stratocumulus, thin high cloud and nearly continuous precipitation shields.
- Cloud fields are wind-aligned and advect slowly without the unbounded displacement bug from early prototypes.
- Adds cirrocumulus, cumulus congestus, lenticular cloud, mammatus, shelf cloud and fractus cloud families.
- Retains separate altitude ranges for high, middle, low and vertically-developed cloud systems.

### Rain systems
- Adds broad, wind-aligned nimbostratus shields for steady rain, snow and sleet.
- Nimbostratus decks span large regions with very high coverage and few clear-sky holes.
- Adds higher altostratus layers and low fractus/scud fragments beneath precipitation decks.
- Keeps shower clouds broken and cellular rather than turning every rain event into an overcast sheet.

### Thunderstorms and hail
- Replaces stacked isolated storm blobs with a connected ring-built cumulonimbus tower.
- Gives storm towers broad bases, narrower rising cores and high glaciated tops.
- Adds wide, wind-spread anvil layers above the storm tops.
- Adds shelf-cloud formations at the leading edge and mammatus pouches below severe storm bases.
- Uses larger and taller storm profiles for supercells than ordinary thunderstorms.
- Manual hail, thunderstorm and supercell settings generate their corresponding cloud systems.

### Atmosphere and visibility
- Reduces the previous blanket storm fog that washed out the landscape.
- Keeps weather-dependent sky tint and sky-light attenuation.
- Keeps vanilla Overworld cloud rendering disabled.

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

The mod JAR is written to `build/libs/atmosphere-0.4.1.jar`. GitHub Actions builds the project on pushes and pull requests and uploads the JAR as an artifact.

## Rendering scope and limitations

Clouds use continuous spatial density fields rendered as connected 3D surface meshes. Cumulonimbus towers use a separate connected ring-built volume and anvil layer. This is a more structured cloud system than the previous per-cell lobes, but it is **not yet a fully ray-marched volumetric shader**. Physically-based light scattering, individual cloud self-shadowing and world-position cloud shadow maps remain future work.

Cloud heights are mapped into Minecraft's vertical coordinate range; they are atmospheric proportions rather than literal real-world metre-to-block measurements. Weather simulation and cloud rendering remain client-side. Multiplayer weather synchronization and server-authoritative weather are not implemented yet.

Vanilla Overworld clouds remain suppressed in all Atmosphere settings. Turning off Atmosphere clouds leaves no vanilla cloud fallback.

No NeoForge dependencies, metadata, classes or build plugins are used.
