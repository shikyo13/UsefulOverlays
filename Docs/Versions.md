# Useful Overlays 1.0.0 version comparison

## Hosted main `7351572`

The tracked client (`UsefulOverlaysClient.java:12-49`) owns one static F7 flag, logs the change when a player exists, and calls `LightLevelRenderer.render` on `WorldRenderEvents.LAST`. No manager, F8, or F9 binding exists in that commit. The tracked locale has only the light control and category (`en_us.json:1-4`).

`LightLevelRenderer.java:18-35` checks `client.world` and `client.player` (`line 19`), pushes and translates the matrix, and warns, pops, and returns if `consumers == null` (`lines 30-35`). This check runs before the scan. Under the [pinned Fabric API](https://maven.fabricmc.net/docs/fabric-api-0.119.5%2B1.21.5/net/fabricmc/fabric/api/client/rendering/v1/WorldRenderContext.html#consumers%28%29), the late callback therefore predicts a repeated warning while enabled (no live run was executed). If usable buffers are supplied, `lines 41-68` examine a `49x49x49` cube centered at `client.player.getBlockPos()` every frame. A full opaque cube with air above qualifies. The brighter of block and sky light above the cube is classified as red at `0`, yellow through `7`, and green otherwise. `renderLightLevel` (`lines 71-133`) is called once per qualifying block and draws its inset `RenderLayer.getDebugLineStrip(6.0)` outline and centered outlined text together (no second pass). No biome or exact spawning test occurs.

## Working tree

The uncommitted working tree replaces that renderer with the [manager and three controls](Runtime.md). `OverlayManager` slot `0` registers `LightLevelOverlay`, which delegates to `LightLevelBatchRenderer`. The camera-centered light scan uses a floored camera block and spherical radius instead of the original cube, no longer requires air above, and uses a two-color, biome-aware heuristic. It interleaves number quads and optional red X markers in one loop over `visibleLights`. Spheres are anchored at the player position independently of camera movement. `gradle.properties:12` keeps `mod_version=1.0.0`. In the common mixin manifest (`usefuloverlays.mixins.json:4`), tracked `HEAD` declares `com.zerotheabsolute.usefuloverlays.mixin` whereas the working tree changes it to `com.thezuse.usefuloverlays.mixin` (distinct from the separate client mixin package `com.zerotheabsolute.usefuloverlays.mixin.client` in `usefuloverlays.client.mixins.json:4`); neither mixin file names any active injection classes.

## Unregistered alternative

`overlays/LightLevelOverlayOptimized.java` implements `Overlay`, but `OverlayManager.java:18-23` constructs `LightLevelOverlay` instead. The alternative caches precolored combined-light records (`lines 43-48`: red at `0`, yellow `1-7`, green `8-15`) within radius `16`. Its `shouldUpdate` check (`lines 82-86`) runs on first update (`lastUpdatePos == null`) and thereafter only when squared camera movement is strictly greater than `16` (strictly greater than four blocks). Unlike the active renderer's `BlockPos.ofFloored(cameraPos)`, its chunk-center casts `(int) cameraPos.x` and `(int) cameraPos.z` (`lines 93-94`) truncate toward zero at negative fractional positions. It calls 2-argument `world.getChunk(chunkPos.x, chunkPos.z)` on the client world (`line 102`; chunk loading/creation side effects are unverified), scans non-empty chunk sections (`lines 111-163`), requires solid ground with no opaque full cube above, and excludes bedrock and barriers.

In `render` (`lines 66-79`), an empty cache returns before matrix push (`line 66`), and `consumers == null` pops and returns at `lines 71-74` (line `70` is blank; the normal outer `matrices.pop()` is at `line 79`, with line `78` blank). Unlike both the active and hosted renderers, `renderBatched` (`lines 168-210`) runs **two separate loops**: first `RenderLayer.getLines()` outlines up to 16 blocks (omitting `.normal(...)`), then a second loop (`lines 205-210`, distance cutoff `distSq <= 64` at `line 207`) calling `renderNumber` to draw native `textRenderer.drawWithOutline()` (`line 224`) with per-number `matrices.pop()` (`line 235`). Disabling clears the list and `lastUpdatePos` (`lines 243-250`). The native text pass avoids PNG atlas dependencies, though its update gate would still miss stationary lighting changes.

## Existing documents

| Document | Assessment | Replacement or retained content |
| --- | --- | --- |
| `README.md:7-18,20-32` | Corrected | F7 colors describe the hosted drawing code. Sphere status, working display rules, full spawn claims, wrapper availability, and conflicting license require the [current overview](Project-overview.md) and [engineering guide](Engineering.md). |
| `HANDOVER.md:10-80,84-119,138-155` | Corrected | The registered renderer, controls, and MiniHUD atlas attribution are useful. However, `HANDOVER.md` (and the inline comment at `LightLevelBatchRenderer.java:213`) describe a `64x8` horizontal strip, whereas the actual local and packaged `light_level_numbers.png` is a `256x256` `4x4` grid of `64x64` glyphs, causing the `i*4/64` UVs to crop `16x256` vertical columns across all rows. In addition, cache age is a world-tick test behind a movement gate, the active renderer interleaves numbers and markers in a single loop (no frustum culling or proven two GPU draw calls), missing-resource fallback is unverified, and `WorldRenderEvents.LAST` does not supply shared consumers under the pinned API. |
| `LICENSE:1-121` | Preserved, unresolved | CC0 1.0 Universal text is present. The conflicting MIT declaration and atlas provenance require separate owner decisions. |

There is no separate tracked changelog in the reviewed tip. This comparison describes the observed working delta without implying another published release.

[Runtime](Runtime.md) · [Engineering](Engineering.md) · [Index](Navigation.md)
