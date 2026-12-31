# Useful Overlays 1.0.0 engineering guide

## Environment and dependencies

| Dependency | Role and source |
| --- | --- |
| Java 21, Gradle 8.12.1 binary | `build.gradle:52-64` sets release, source, and target. `gradle/wrapper/gradle-wrapper.properties:1-7` uses the Gradle user cache and a `10,000` ms download timeout. `gradle.properties:1-3` sets `-Xmx1G` and parallel execution. |
| Loom `1.10-SNAPSHOT`, Maven Publish | `build.gradle:1-31,74-90` splits common and client source sets under a literal `"modid"` group (`build.gradle:25`). `fabric-loom 1.10-SNAPSHOT` is a moving snapshot. `settings.gradle:1-10` lists Fabric Maven, Maven Central, and the Gradle Plugin Portal. The Maven publication has no target repository. |
| Minecraft `1.21.5`, Yarn `1.21.5+build.1` v2 | Game and development mappings used by both entrypoints (`gradle.properties:7-9`, `build.gradle:33-40`). |
| Fabric Loader `0.16.10` and Fabric API `0.119.5+1.21.5` | Loader entrypoints and client key, tick, and render callbacks. `fabric.mod.json:27-37` accepts Loader `>=0.16.10`, Minecraft `~1.21.5`, Java `>=21`, and any Fabric API (`*`). Wider runtime compatibility remains untested (`gradle.properties:7-17`). |
| GLFW, JOML, SLF4J | Key constants, transform matrix, and logger in `UsefulOverlaysClient.java:3-9`, `SphereOverlay.java:3-13`, and `UsefulOverlaysMod.java:3-13`. No independent versions are pinned in `build.gradle`. |
| Mixin `0.8` minimum, Java 21 | Both mixin JSON configurations require it, with empty injection arrays (no active mixin classes). Common mixin config `usefuloverlays.mixins.json:4` names `com.thezuse.usefuloverlays.mixin`, differing from client mixin config `usefuloverlays.client.mixins.json:4` (`com.zerotheabsolute.usefuloverlays.mixin.client`). |

No dependency on ZeroMods Core appears in the build or imports. `OverlayManager` instantiates concrete overlay classes implementing `api/Overlay` (`List<Overlay>` backed by `ArrayList`), and logs caught render exceptions through `UsefulOverlaysMod.LOGGER` (`OverlayManager.java:35`). `LightLevelOverlay` owns `LightLevelBatchRenderer`, which reads 6 of 30 static config fields and submits to Minecraft. Both sphere subclasses extend `SphereOverlay`. Neither path calls back into `OverlayManager`.

## Build and packaging

A fresh checkout of `7351572` tracks `gradle/wrapper/gradle-wrapper.properties`, `gradlew`, and `gradlew.bat`, but lacks `gradle/wrapper/gradle-wrapper.jar`. The local working tree has that JAR on disk (containing `org/gradle/wrapper/GradleWrapperMain.class`), ignored by `.gitignore:37` (`*.jar`). `gradlew:117,216` and `gradlew.bat:73,77` require that classpath entry for `GradleWrapperMain`. A fresh checkout cannot bootstrap from the tracked launchers alone because the Gradle distribution URL does not supply the bootstrap JAR. `.gitattributes:4-8` explains the Windows launcher CRLF handling.

The project declares `./gradlew build` for packaging and `./gradlew runClient` for a development client (`HANDOVER.md:84-95`). Neither command was executed for this review. `build.gradle:6-11,44-72` expands version `1.0.0` in `fabric.mod.json`, builds a sources JAR, and renames `LICENSE` to `LICENSE_usefuloverlays`. The client installation target for the non-sources JAR is the Fabric profile's `mods/` folder with Fabric API installed. No separate server component is declared.

The GitHub Actions workflow (`build.yml:6-30`) runs on push and pull request on `ubuntu-24.04`. Steps run `actions/checkout@v4`, `gradle/actions/wrapper-validation@v4` (`lines 15-16`), `actions/setup-java@v4` (Microsoft Java 21), `chmod +x ./gradlew`, `./gradlew build` (`lines 24-25`), and `actions/upload-artifact@v4` uploading `build/libs/` (`lines 26-30`). Because `wrapper-validation@v4` defaults to one required wrapper JAR with no override configured, a fresh checkout is predicted to fail validation before JDK setup and the build step (no workflow run was observed). The workflow does not launch Minecraft, verify rendered frames, or publish a release, and the repository contains no automated test suite.

## Release issues and packaged resources

* **Existing local JAR vs clean checkout**: The existing non-sources client JAR declares version `1.0.0` and contains `OverlayManager`, `LightLevelBatchRenderer`, and unregistered `LightLevelOverlayOptimized`, plus both PNG resources byte-identical to the working resources. Existing local packaging does not establish a clean build, an installed mod, or visible rendered numbers.
* **Tracked icon vs untracked atlas**: `src/main/resources/assets/usefuloverlays/icon.png` (`128x128`, referenced by `fabric.mod.json:15`) is tracked in Git HEAD and packaged in the existing client JAR. `src/main/resources/assets/usefuloverlays/textures/misc/light_level_numbers.png` (`256x256` `4x4` grid, credited to MiniHUD in `HANDOVER.md:23-26` and referenced by `LightLevelBatchRenderer.java:35,189,213-217`) exists locally and in the existing client JAR, but is untracked in Git (absent from a clean checkout), lacks documented distribution permission, and does not match the renderer's `64x8` UV strip math. A separately cleared asset with matching UV math or a native text path would remove both the provenance and rendering defects.
* **License and metadata mismatch**: `README.md:31-32` and `fabric.mod.json:14` declare MIT, while the bundled `LICENSE:1-121` is CC0 1.0 Universal. Manifest contact URLs at `fabric.mod.json:10-13` also differ from the hosted repository URL.
* **Runtime defects and version collision**: A clean build alone would leave the [render callback, atlas UV, and cache faults](Runtime.md) unresolved. Hosted `7351572` and the working tree both declare `1.0.0` and need distinct versions before comparing field reports.

## Proposed change and verification matrix

These are proposed verification cases only, not executed tests or recorded passes.

| Intended change | Implementation and related files | Proposed observable check |
| --- | --- | --- |
| Restore visible geometry & fix atlas UVs | `UsefulOverlaysClient.onInitializeClient:56-58`, `LightLevelBatchRenderer.render:177-255`, `SphereOverlay.render:35-60` | Move rendering into a documented shared-buffer event with matrix stack (such as `AFTER_ENTITIES`) or own an explicit draw path; fix `4x4` `256x256` UV math (or switch to native text); split text/line passes; verify `.light(...)`/`.normal(...)`, depth, and matrix restoration on a live `1.21.5` client. |
| Restore light freshness | `LightLevelOverlay.render:33-45`, `LightLevelBatchRenderer.update:51-105`, `processChunk:107-151`, `ChunkLightData:294-306` | Change a light without camera motion, load a missing chunk while stationary, move two blocks near a cached boundary, then change dimensions at identical coordinates. Compare fresh and cached sets. |
| Adjust classification | `canMobsSpawn:154-175`, `LightLevelConfig.java:11-52`, labels and docs | Hold block light at `0` and vary sky light from `7` to `8` with and without `MONSTER` biome entries. Check fluid, non-full top, and `LIGHT_LEVEL_SKIP_BLOCK_CHECK` independently. |
| Reduce shell work | `SphereOverlay.collectSphereBlocks:89-111`, `renderSphere:63-87`, both parameter subclasses | Check `consumers == null` before scanning; compare cell membership and inner/outer faces at both radii, including fractional and negative anchors. Measure first-frame vs steady frame cost separately. |
| Add an overlay | `api/Overlay.java:5-10`, `OverlayManager.java:18-23,41-65`, key registration, locale JSON, world teardown | Test every earlier key after registration, consecutive presses, missing player, disconnect, and render exception isolation so a failed overlay leaves the matrix stack balanced. |
| Prepare a release | `gradle-wrapper.jar`, `.gitignore:37`, pinned Loom version, `LICENSE`, `fabric.mod.json`, texture provenance, CI workflow `build.yml` | Verify a clean checkout passes `wrapper-validation@v4` and `./gradlew build` without ignored files. Inspect the non-sources JAR, entrypoints, license, and resources, then test in a live client before tagging. |

## Recovery

Turning off a failing overlay stops its render attempts and releases its cached records. Re-enabling it with a player present selects a fresh anchor or marks lighting dirty. An enabled message followed by no geometry warrants checking the render event and `context.consumers()` before diagnosing textures. Repeated overlay exceptions log through `OverlayManager.java:29-39`. No persistent state needs migration, and no server-side repair command is present.

[Runtime](Runtime.md) · [Version comparison](Versions.md) · [Index](Navigation.md)
