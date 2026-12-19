# Atmosphere

A single-player weather and atmosphere mod for Minecraft 1.21.1 using NeoForge.

## Development status

The repository is being rebuilt from a clean slate. No code or assets from the previous project are reused.

### First implementation milestone

- NeoForge 1.21.1 / Java 21 project foundation.
- Server-owned weather simulation for integrated single-player worlds.
- Coupled baseline model for pressure, humidity, cloudiness, temperature, wind, gusts and rain/snow classification.
- Unit tests for value bounds and deterministic simulation.
- GitHub Actions build and test workflow; successful development JARs are retained as workflow artifacts.

The current weather model is an initial simulation core. World-persistent data, regional pressure systems, fronts, air masses, visual precipitation, cloud rendering, fog and the M/H interfaces are subsequent milestones.

## Build

Install Java 21 and Gradle 9.2.1, then run:

    gradle build

The mod JAR is written to build/libs/.
