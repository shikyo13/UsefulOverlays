# Useful Overlays

The [version comparison](Docs/Navigation.md) distinguishes the hosted 1.0.0 implementation at `7351572` from the separate development variant. The development changes are outside this release.

A Minecraft 1.21.5 Fabric client mod. [Architecture diagrams](Docs/Architecture.drawio) | [Runtime and controls](Docs/Project-overview.md) | [Getting started](Docs/Getting-started.md) | [Version comparison](Docs/Versions.md)

## Baseline features at 7351572

### Light Level Overlay (F7)
- F7 toggles the overlay. The renderer can exit without drawing when shared vertex consumers are unavailable. See [render timing](Docs/Runtime.md).
- A light value of zero is marked red.
- Values from one through seven are marked yellow.
- Higher values are marked green. Light alone cannot establish spawn safety.
- Displays up to 24 blocks in all directions

### Features outside this baseline
- Spawn/Despawn sphere visualization
- Spawner activation radius
- Spawn chunks display
- The [version comparison](Docs/Versions.md) distinguishes local changes from committed behavior. Both versions report 1.0.0.

## Requirements
- Minecraft 1.21.5
- Fabric Loader 0.16.10+
- Fabric API

## Installation
1. Install Fabric Loader for Minecraft 1.21.5
2. Download the mod JAR file
3. Place it in your `.minecraft/mods` folder
4. Launch Minecraft with the Fabric profile

## License
MIT License

## Author
ZeroTheAbsolute

## Engineering documentation

[Navigation](Docs/Navigation.md) | [Build and packaging](Docs/Engineering.md) | [Change guide](Docs/Change-guide.md)
