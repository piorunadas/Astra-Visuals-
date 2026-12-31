# ASTRA VISUALS

Client-side visual PvP mod for **Minecraft Java 1.21.11** using Fabric.

## Development setup
- Minecraft: 1.21.11
- Java: 21
- Fabric Loader: 0.18.6
- Fabric API: 0.141.7+1.21.11
- Yarn mappings: 1.21.11+build.4
- GUI key: J

## Build
Open the project in IntelliJ IDEA as a Gradle project and run:

```bash
gradle build
```

The built mod JAR will be in `build/libs/`.

## GitHub Actions
The workflow in `.github/workflows/build.yml` builds the project on pushes, pull requests, or manual dispatch. The resulting JAR is uploaded as an Actions artifact.

## Current features
- Purple ASTRA VISUALS click GUI opened with J
- HUD toggle
- FPS display
- Player ping display

This is an early starter build. Additional visual modules can be added incrementally.
