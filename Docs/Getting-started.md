# Useful Overlays 1.0.0: Five-Minute Orientation

Useful Overlays (`1.0.0`, commit `7351572` plus uncommitted working-tree edits) is a client-only Minecraft `1.21.5` Fabric mod (`environment: "client"`) providing an F7 spawnable-light overlay and, in the working tree, F8 128-block and F9 24-block anchored distance spheres.

## Key Facts to Know Immediately

- **Predicted blank overlay in both Hosted `7351572` and Working (source and API contract finding; no live game run was observed)**: Both subscribe to `WorldRenderEvents.LAST`. Under Fabric API `0.119.5+1.21.5`, shared `context.consumers()` is available from `BEFORE_ENTITIES` through translucent `BLOCK_OUTLINE`; both `AFTER_TRANSLUCENT` and `LAST` are outside that window, so `context.consumers()` returns `null`.
- **Baseline early exit vs working-tree conditional prep**: Hosted `7351572/LightLevelRenderer` checks `client.world`/`client.player` and then exits on `consumers == null` before scanning, logging a warning each frame. In the working tree, eligible frames can run CPU preparation before hitting the null-consumer return: F7 calls `LightLevelBatchRenderer.update(context.camera().getPos())` whenever more than 100 ms have elapsed (even while stationary) and writes `lastUpdateTime = currentTime` before rendering (`LightLevelOverlay.java:37-44`); inside `update`, a clean camera with `< 2` blocks of movement returns early without scanning (`LightLevelBatchRenderer.java:53-55`), which still advances `lastUpdateTime` so a subsequent move waits for the next `> 100 ms` window. F8/F9 run `SphereOverlay.collectSphereBlocks()` only when dirty or uncached (`16,974,593` and `117,649` are calculated loop counts, not measured frame timings). Action-bar toggle messages still print when `client.player != null` (`OverlayManager.java:46`) while zero mod vertices are submitted.
- **Atlas layout mismatch**: The working resource and existing client JAR both contain `light_level_numbers.png` as a `256x256` `4x4` grid of `64x64` glyphs (untracked in Git). The renderer's UV math assumes a `64x8` horizontal strip (`u1 = lightLevel * 4.0f / 64.0f`, `v = 0..1`), which crops `16x256` vertical columns across all rows rather than a single glyph cell.

## Active Controls (Working Tree)

1. **F7 (`OverlayManager[0]` -> `LightLevelOverlay` -> `LightLevelBatchRenderer`)**: 100 ms wall-clock throttle, 2-block camera movement gate, `5x5` chunk scan window per accepted update (the `chunkCache` map retains earlier chunks until `>128`-block horizontal eviction or disable, with a 100-tick age check), radius `24`, biome `MONSTER` spawn check plus `max(block, sky) < 8`, requesting digits from the mismatched `256x256` atlas and red X markers in one interleaved loop.
2. **F8 (`OverlayManager[1]` -> `SpawnSphereOverlay`)**: Red (`0xFF0000`, `alpha = 0.3f`) radius-128 hollow shell fixed at activation anchor (`16,974,593` calculated cube checks when dirty or uncached).
3. **F9 (`OverlayManager[2]` -> `NonSpawnableSphereOverlay`)**: Green (`0x00FF00`, `alpha = 0.3f`) radius-24 hollow shell with an independent activation anchor (`117,649` calculated cube checks when dirty or uncached).

## Recommended Reading Order

1. [Overview](Project-overview.md) and [Architecture Diagrams](Architecture.drawio) tab `00 System Overview`.
2. Tab `01 Controls & Render Timeline` and [Runtime](Runtime.md) for the exact Fabric `0.119.5` consumer window, cache staleness bugs, UV/vertex format issues, and shell geometry.
3. Tab `02 Light Cache & Decisions`, Tab `03 Render Paths Comparison`, and Tab `04 Sphere Lifecycle & Shell`.
4. Tab `05 Dependencies, Build & Release`, [Engineering](Engineering.md), [Version Comparison](Versions.md), and [Change Guide](Change-guide.md).
