# Useful Overlays 1.0.0 Documentation Index

This documentation covers Useful Overlays (`1.0.0`, Minecraft `1.21.5` Fabric client mod), comparing the hosted baseline at commit `7351572` with uncommitted working-tree edits. Findings are based on static source inspection, Fabric API `0.119.5+1.21.5` documentation, and read-only inspection of existing local resources and JAR archives; no Minecraft client launch, clean Gradle build, CI run, or in-game render pass was executed.

## Five-Minute Entry and Reading Order

Start with [Five-Minute Orientation](Getting-started.md) and [Overview](Project-overview.md), then open [Architecture Diagrams](Architecture.drawio) tab `00 System Overview` -> `01 Controls & Render Timeline` -> `02 Light Cache & Decisions`, followed by [Runtime](Runtime.md), [Engineering](Engineering.md), [Version Comparison](Versions.md), and [Change guide](Change-guide.md).

## Written Documentation

| Document | Coverage |
|---|---|
| [Five-Minute Orientation](Getting-started.md) | Five-minute mental model, predicted blank overlay under the pinned Fabric API, controls, atlas mismatch, and reading order. |
| [Change guide](Change-guide.md) | Change lookup table and 10 source-level runtime, cache, asset, and build/checkout risks. |
| [Overview](Project-overview.md) | Controls, operating status, `WorldRenderEvents.LAST` contract cutoff, UV/atlas mismatch, and entry links. |
| [Architecture Diagrams](Architecture.drawio) | Six distinct dark-mode editable tabs covering the active overlays, unregistered alternative, hosted baseline, and build/CI pipeline, bidirectionally linked with `00 System Overview`. |
| [Runtime](Runtime.md) | Separate key drains, independent render callback, Fabric `0.119.5` consumer window, F7 cache and sampling rules, `256x256` 4x4 atlas vs `64x8` UV mismatch, single render loop, omitted `.light()`/`.normal()` vertex attributes, F8/F9 shell geometry, and 6-of-30 static config usage. |
| [Engineering](Engineering.md) | Dependencies (no internal cycles, moving `fabric-loom 1.10-SNAPSHOT`), local ignored `gradle-wrapper.jar` vs clean checkout failure, CI workflow prediction, CC0 vs MIT license conflict, `com.thezuse` mixin package drift (empty injection lists), tracked `128x128` `icon.png` vs untracked `256x256` atlas, and proposed verification matrix. |
| [Version Comparison](Versions.md) | Hosted `7351572`, working tree, unregistered `LightLevelOverlayOptimized`, and corrections to existing repository documents. |

## Architecture Diagrams (`Docs/Architecture.drawio`): Navigation

Each of the six tabs matches its layout to its engineering subject rather than repeating a grid. Code boxes identify their source files with line-level tooltips, distinguish code, in-memory stores, decisions, and build/host boundaries by shape and line style, use named layers, and link bidirectionally with `00 System Overview`.

| Tab | Title | Diagram Kind | Why This Kind Explains the Subject Best |
|---|---|---|---|
| `00` | `00 System Overview` | Client Process Boundary Map + Hosted/Unregistered Comparison Strip + Legend | Shows the single Minecraft `1.21.5` Fabric client boundary, the active 3-overlay `OverlayManager` tree feeding `LightLevelBatchRenderer`, and static comparisons with hosted `7351572` and unregistered `LightLevelOverlayOptimized`. |
| `01` | `01 Controls & Render Timeline` | 5-Lifeline Tick/Toggle Sequence + Separate Render Callback + Fabric Frame Event Timeline | Separates the three sequential `END_CLIENT_TICK` key drains and missing-player branch from the independent `WorldRenderEvents.LAST` callback and maps Fabric `0.119.5` shared-consumer availability (`BEFORE_ENTITIES` through translucent `BLOCK_OUTLINE`). |
| `02` | `02 Light Cache & Decisions` | Branching Decision Tree + Chunk/Visible Commit + In-Memory Store & Staleness Map | Traces the F7 predicate order (100 ms throttle -> 2-block move gate -> 10 s cleanup -> 100-tick cache -> non-creating `FULL` chunk lookup -> clamped-Y surface/biome/light `< 8` checks -> `chunkCache.put` / `visibleLights.addAll`) beside the 6-of-30 read config fields and 3 staleness bugs. |
| `03` | `03 Render Paths Comparison` | 3-Lane Renderer Pipeline Comparison with Early Exits | Places the active `LightLevelOverlay -> LightLevelBatchRenderer` path, unregistered `LightLevelOverlayOptimized`, and hosted `7351572/LightLevelRenderer` side by side to contrast early returns, single-loop interleaving vs separate text pass, atlas UV mismatch, and omitted vertex attributes. |
| `04` | `04 Sphere Lifecycle & Shell` | Anchoring State Machine + Class Hierarchy + Cache-Hit Bypass & 6-Neighbor Culling Pipeline | Separates the 4 anchor states (including dirty-to-disable before first render and the playerless inert state) and `SphereOverlay` subclasses from the cache-hit bypass, `[-r..+r]^3` shell scan (`16,974,593` vs `117,649` calculated iterations), loop join, and 6-direction face emission. |
| `05` | `05 Dependencies, Build & Release` | Acyclic Module DAG + External Version Matrix + Local vs Checkout Build/CI Pipeline | Shows the acyclic internal dependency graph (including `OverlayManager` error logging via `UsefulOverlaysMod`), pinned Minecraft/Fabric versions and moving `1.10-SNAPSHOT` Loom, and outcomes across a local working tree, a fresh checkout, and CI artifact upload. |

### Diagram Kinds Omitted and Reasons

- **Network / Server Protocol Diagram**: Omitted because `fabric.mod.json` declares `"environment": "client"` with zero server entrypoints, packets, or sockets.
- **Persistent Storage / Database Schema**: Omitted because no config file, database, or save NBT exists; all runtime caches and static config fields reside in client memory (covered on tabs `02` and `04`).
- **Multi-Process / Thread Concurrency Diagram**: Omitted because all key, tick, and render callbacks run synchronously on the single Minecraft client main/render thread (covered on tab `01`).
