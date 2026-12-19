# Atmosphere
**Atmosphere ALPHA v1.2.0** targets Minecraft Java Edition 1.21.1, NeoForge 21.1.219 and Java 21. Single-player only.

## Weather and atmospheric simulation
- Persistent pressure systems, humidity, thermal anomalies, pressure tendency and weather fronts.
- Local weather sampling from pressure gradients, humidity, saturation, convective potential and terrain-induced vertical motion.
- Server-side terrain sampling for windward ascent and lee-side descent/drying.
- Four calculated wind levels (surface, lower, middle and upper atmosphere) with independent direction veering, speed profiles, local spatial perturbation and gust variation.
- Wind layers are advected separately by the client cloud field; each deterministic cloud cell also receives a world-time spatial perturbation.
- Terrain refinements are sampled only from already-loaded client chunks, so cloud rendering does not generate distant terrain.
- Cloud cover grows and dissipates gradually in response to atmospheric conditions and uplift.
- Cloud shapes evolve over time; convective growth and storm energy change cumulonimbus towers and the upper-level anvil.
- Cloud cells are anchored to deterministic absolute world-grid coordinates.
- The NeoForge AFTER_SKY renderer uses the event camera matrix around the custom draw, with camera-relative vertices. Camera yaw and pitch do not translate or regenerate cloud cells.
- Procedural cloud forms include Cirrus, Cumulus, Stratus, Stratocumulus, Nimbostratus and Cumulonimbus approximations.
- Sun-angle diffuse shading, darker undersides and wind-sheared cloud forms.
- Vanilla clouds and vanilla weather remain disabled while Atmosphere is active.

## Controls
- **H** toggles the HUD.
- **M** opens persistent client settings.
- Settings include cloud height, visible range, density, cloud wind speed, gust intensity and vertical wind shear.

## Current limitations
- Orographic lift is a terrain-gradient approximation sampled in a local upwind/downwind window, not a full fluid simulation.
- The wind layers are separate parametric profiles derived from the pressure field, not a numerical Navier–Stokes solver.
- Client-side terrain refinement affects cloud cells only where the relevant chunks are already loaded.
- The weather field is currently sampled around the single-player character and synchronized to the client; a fully world-wide gridded weather forecast is future work.
- Cloud geometry is a procedural mesh approximation, not volumetric ray-marched rendering.
- Custom rain, snow, sleet, hail, lightning and precipitation particles are not yet implemented.
- Snow accumulation, radar and a complete manual-weather control panel remain future work.

## Build
- JDK 21 required.
- Run `build.bat`.
- Copy the JAR from `build/libs/` into the NeoForge 1.21.1 `mods` folder.
