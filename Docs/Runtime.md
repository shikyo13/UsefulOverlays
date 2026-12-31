# Useful Overlays 1.0.0 runtime

Paths below use the working tree. Client Java files are relative to `src/client/java/com/zerotheabsolute/usefuloverlays/`. The [version comparison](Versions.md) identifies the earlier hosted paths.

## From keystroke to render callback

1. `fabric.mod.json:16-31` selects the client environment. `UsefulOverlaysMod.onInitialize` logs startup on the main entrypoint (`UsefulOverlaysMod.java:7-14`). `UsefulOverlaysClient.java:11-40` acquires the singleton and registers the three key bindings. Its English key names come from `en_us.json:1-6`. Neither mixin JSON lists any injection classes.
2. `OverlayManager.java:13-27` creates `LightLevelOverlay`, `SpawnSphereOverlay`, and `NonSpawnableSphereOverlay` once, in that order. The client drains all F7 presses, then all F8, then F9 at the end of each client tick (`UsefulOverlaysClient.onInitializeClient:43-54`), rather than one cross-key FIFO. Each consumes a separate toggle; a pair leaves the flag unchanged but can reset caches or anchors.
3. `OverlayManager.toggleOverlay:41-54` ignores an invalid index. For a valid index it flips the flag on line 44 even if no player exists. `if (client.player != null)` on line 46 gates only the action-bar message, which confirms only the flag. `getOverlay:56-61` returns null out of range. `getOverlays:63-65` exposes the actual mutable `ArrayList<Overlay>`; reordering it changes key destinations.
4. Every `WorldRenderEvents.LAST` callback passes the render context into `OverlayManager.render` independently of the tick loop. Disabled overlays are skipped (`isEnabled()` runs outside the `try`). Exceptions thrown inside an enabled overlay's render call are logged via `UsefulOverlaysMod.LOGGER.error` with that overlay's name and the loop continues (`OverlayManager.java:29-39`). There is no automatic disable, backoff, or render-state repair, so an error may recur on every subsequent frame (`UsefulOverlaysClient.java:56-61`).
5. The [Fabric event sequence](https://maven.fabricmc.net/docs/fabric-api-0.119.5%2B1.21.5/net/fabricmc/fabric/api/client/rendering/v1/WorldRenderEvents.html) places `AFTER_TRANSLUCENT` and `LAST` after translucent outlines. The [0.119.5 consumer contract](https://maven.fabricmc.net/docs/fabric-api-0.119.5%2B1.21.5/net/fabricmc/fabric/api/client/rendering/v1/WorldRenderContext.html#consumers%28%29) starts shared consumer availability at `BEFORE_ENTITIES` (`matrixStack` is available from `AFTER_ENTITIES`, while `START` has no frustum) and ends it after the translucent `BLOCK_OUTLINE` event. All registered renderers return on null consumers, so eligible lighting or shell preparation can consume CPU without emitting a vertex.

All state belongs to the client process. Tick callbacks change flags. World-render callbacks inspect the client world, build collections, and submit geometry synchronously. No project worker, synchronization, server packet, database, saved configuration, or explicit client-world unload callback occurs in these paths. The lists, anchors, and flags outlive world changes while the singleton survives.

## F7 sampling and freshness

`overlays/LightLevelOverlay.java:21-45,53-61` starts disabled. Enable marks the batch dirty without resetting `lastUpdateTime`. Disable clears its chunk map and visible list. A missing player or world skips the frame. The controller reads the clock on line 37, calls `update` only when more than 100 wall-clock milliseconds have passed (`line 38`, `UPDATE_INTERVAL = 100` on line 26), records `lastUpdateTime` even on a movement-based return, and then calls `batchRenderer.render(...)` on each eligible frame (using the existing `visibleLights`, which may be current, empty, or stale).

| Stage in `render/LightLevelBatchRenderer.java` | Decision and effect |
| --- | --- |
| `update:51-68` | If clean and squared camera displacement is below 4.0 (`line 53`), return immediately. At exactly two blocks movement qualifies. Accepted updates save camera position, clear dirty, then check the world. Only these updates can run cleanup, after more than 10,000 ms (`lines 63-66`). |
| `update:70-84` | Clear visible records. Floor camera coordinates. Compute chunk radius as `(radius >> 4) + 1`. Default `24` visits a five-by-five square of chunk positions per accepted update (this is the scan window; `chunkCache` can retain earlier chunks until evicted). No frustum test occurs. |
| `update:85-104`, `ChunkLightData:294-306` | Accept a hit if `cached != null` and `Math.abs(world.getTime() - worldTime) < 100`. Filter previously saved records via `light.pos.isWithinDistance(cameraPos, radius)` and add matches to `visibleLights`. On miss or expiry, call `world.getChunk(cx, cz, ChunkStatus.FULL, false)`. A `null` lookup skips processing without erasing an expired entry, and a stationary camera prevents retry even if the chunk loads later. A non-null chunk runs `processChunk`, stores `chunkCache.put(...)` (`line 99`), and appends `visibleLights.addAll(...)` (`line 100`). |
| `processChunk:107-151` | Scan each column from `Math.min(world.getHeight() + world.getBottomY() - 1, playerPos.getY() + radius)` down to `Math.max(world.getBottomY(), playerPos.getY() - radius)`. Skip outside radius measured from floored `playerPos`. Require `isSideSolidFullSquare(..., Direction.UP)`, `!stateUp.isSolidBlock(...)`, and `stateUp.getFluidState().isEmpty()`. Sample block and sky light above the surface and save their maximum. |
| `canMobsSpawn:154-175` | Unless `LIGHT_LEVEL_SKIP_BLOCK_CHECK` is true, require at least one `MONSTER` spawn entry in the biome (`line 165`). Then require combined light strictly below `LIGHT_LEVEL_THRESHOLD_SAFE` (`8`, `line 174`). The flag bypasses only the biome test; physical surface checks already ran. `stateBelow` is unused. |
| `cleanCache:257-271`, `cleanup:273-280` | Remove individual map entries via `iter.remove()` (`line 268`) when chunk center horizontal `distSq > 128 * 128` (`line 267`). Disabling F7 clears both collections. |

A `LightInfo` stores an immutable `BlockPos`, an integer `lightLevel`, and a boolean `canSpawn` (`lines 145, 282-292`); it does not store colors or marker geometry. The map key is `ChunkPos` alone (`lines 39-45`). A cached chunk contains only the intersection with the earlier camera sphere. The following staleness cases are independent:

* A changed light or late-arriving chunk at a stationary camera can remain stale indefinitely because the `distSq < 4.0` gate runs before tick expiry and chunk lookup.
* A short move can expose new blocks inside a still-valid chunk; filtering an earlier subset cannot add them. Hits also test distance against the `Vec3d` camera position while misses test against floored `BlockPos`.
* A new dimension at the same coordinates can reuse prior cache entries because no world identifier participates in the key or movement check. The same applies to sphere anchors.

An off/on cycle clears the light data and marks dirty for the next eligible update, but does not fix the render-event mismatch.

## F7 display path with a usable provider

`render:177-209` begins with a separate guard checking `mc.world == null || visibleLights.isEmpty() || consumers == null` (`line 178`) before pushing the camera-relative matrix. It requests `RenderLayer.getText(NUMBERS_TEXTURE)` (`line 189`) and `RenderLayer.getLines()` (`line 193`) upfront before entering a **single loop** (`lines 196-205`) that interleaves `renderLightLevelNumber` and, when `light.canSpawn` is true, `renderMarker` per `LightInfo` record (not two separate loops/passes). A provider that reuses a fallback buffer may flush the first layer on that switch; finishing one pass before acquiring the next and restoring the matrix in a `finally` block would avoid that conditional risk. The `projectionMatrix` parameter is unused.

`renderLightLevelNumber:211-237` computes `u1 = lightLevel * 4.0f / 64.0f`, `u2 = (lightLevel + 1) * 4.0f / 64.0f`, `v1 = 0.0f`, `v2 = 1.0f` based on a source comment assuming a `64x8` horizontal strip. However, the actual untracked working resource and packaged client JAR contain a **`256x256` PNG arranged as a `4x4` grid** of `64x64` glyphs (`0` through `15`). Against that real texture, the UV formula crops full-height **`16x256` vertical columns across all four rows** (for example, level `5` selects X `80-95` across every row) instead of one `64x64` cell. Each quad spans `0.5x0.5` blocks at `Y + 1.01`, selecting `COLOR_LIGHT_LEVEL_NUMBER_BLOCK_DARK` (red) when `canSpawn` is true and `COLOR_LIGHT_LEVEL_NUMBER_BLOCK_LIT` (yellow) otherwise (`lines 227-228`). `renderMarker:239-255` draws crossed red lines (`COLOR_LIGHT_LEVEL_MARKER_DARK`, `line 246`) at `Y + 1.0625`.

Two vertex attributes are omitted relative to standard `RenderLayer` vertex formats:
* `renderLightLevelNumber` (`lines 233-236`) submits `.vertex(...).texture(...).color(...)` on `RenderLayer.getText(...)` without `.light(...)`.
* `renderMarker` (`lines 251-254`) submits `.vertex(...).color(...)` on `RenderLayer.getLines()` without `.normal(...)`.

Both the dual-buffer acquisition order and the two omitted vertex attributes merit a live client check; no specific crash or GPU draw-call count was measured here.

## F8 and F9 geometry

`overlays/SpawnSphereOverlay.java:3-15` and `overlays/NonSpawnableSphereOverlay.java:3-15` extend `SphereOverlay` (`line 3`) and supply radius, RGB, alpha `0.3`, and display label. Each instance owns its own enabled flag, anchor, dirty bit, and cached `Set<BlockPos>`. `overlays/SphereOverlay.setEnabled:165-176` records `client.player.getPos()` and sets `needsUpdate = true` when enabled with a player present; when `client.player == null`, it skips anchor assignment without overwriting it. Disable clears both `anchorPos` and `cachedSphereBlocks` (including if disabled while dirty before the first render scan).

`render:35-60` requires enabled, world, player, and non-null anchor (`line 37`). When `needsUpdate || cachedSphereBlocks == null` (`line 40`), `collectSphereBlocks:89-111` runs before the null-consumer check, scanning integer offsets in `[-r..+r]^3` around the floored anchor and retaining offsets where `(r - 1.5)^2 <= d^2 <= r^2`. F8 checks `16,974,593` offsets and F9 checks `117,649` (calculated loop counts, not measured frame timings). Cached frames bypass `collectSphereBlocks()`.

After the collection or cache-hit bypass, `render` pushes and translates the matrix once (`lines 48-50`), then checks `consumers == null` (`lines 52-55`, popping and returning without drawing). With consumers present, `renderSphere:63-87` examines six neighbors per cached block each frame and emits faces adjacent to positions absent from the shell set (including inner faces). `renderBlockFace:113-157` subtracts `(float) anchorPos` from world coordinates and submits four colored vertices per exposed face to `RenderLayer.getDebugQuads()`. An exception during submission would bypass the final `matrices.pop()` (`line 60`).

## Configuration actually used

`config/LightLevelConfig.java:11-52` defines **30 public static fields** (2 thresholds, 3 render, 3 marker, 8 number, 4 behavior, 10 color). There is no file reader, options UI, or save path. Six fields are referenced by `LightLevelBatchRenderer` and 24 are unread there:

| Fields | Effect |
| --- | --- |
| `LIGHT_LEVEL_RANGE` = `24`, `LIGHT_LEVEL_SKIP_BLOCK_CHECK` = `false`, `LIGHT_LEVEL_THRESHOLD_SAFE` = `8` | Scan radius, biome bypass, and light bound at `LightLevelBatchRenderer.java:75, 155, 174` |
| `COLOR_LIGHT_LEVEL_NUMBER_BLOCK_DARK`, `COLOR_LIGHT_LEVEL_NUMBER_BLOCK_LIT`, `COLOR_LIGHT_LEVEL_MARKER_DARK` | Default red, yellow, and red colors at `lines 227-228, 246` (reached only after the `consumers == null` guard) |
| Remaining 24 fields | Unread by `LightLevelBatchRenderer` (includes dim threshold `11`, marker/number modes and conditions, render offset, through-block flag, marker size, rotation, offsets, collision, underwater, auto-height, and remaining colors). |

`util/LightLevelMarkerMode.java:3-16`, `util/LightLevelNumberMode.java:3-17`, and `util/LightLevelRenderCondition.java:3-23` supply static default values in `LightLevelConfig`, but their mode logic does not drive the active renderer. Specifically, `LightLevelRenderCondition` (`util/LightLevelRenderCondition.java:3-5,17-22`) declares `ALWAYS` (returns `true`) and `SPAWNABLE` (returns `blockLight < safeThreshold`, a strict `<` comparison that ignores `dimThreshold`).

[Build and verification](Engineering.md) · [Version comparison](Versions.md) · [Index](Navigation.md)
