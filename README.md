# Atmosphere

**Atmosphere ALPHA v0.1.0** is the initial project foundation for a single-player weather simulation mod for Minecraft Java Edition 1.21.1 using NeoForge.

## Current scope

This alpha establishes the Gradle/ModDevGradle project, mod metadata, Java 21 toolchain, and Windows command scripts. It does **not** yet implement weather simulation, clouds, precipitation, the M/R/H screens, seasonal systems, or world persistence. Those features will be added in later development milestones.

## Requirements

- Windows 10/11 (for the included `.bat` scripts)
- JDK 21 (a JRE alone is not sufficient)
- Internet access for the first setup/build to retrieve Gradle and NeoForge dependencies
- PowerShell for the one-time Gradle Wrapper bootstrap

Gradle is supplied by the Gradle Wrapper; a separate Gradle installation is not required.

## Build and run

1. Install a 64-bit JDK 21 and ensure `java -version` reports Java 21.
2. Extract the project ZIP.
3. Run `setup.bat` once. It downloads the official Gradle Wrapper JAR if needed.
4. Run `build.bat` to compile the mod.
5. Run `run_client.bat` to launch the NeoForge development client.

The built mod JAR is placed in `build\\libs\\`.

## Version scheme

- `Vx.x.1`: small updates and bug fixes
- `Vx.1.x`: regular updates
- `V1.x.x`: major updates

Development release: **ALPHA v0.1.0**.
