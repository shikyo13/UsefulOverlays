# Useful Overlays 1.0.0

Useful Overlays is a Fabric client mod for Minecraft 1.21.5. It samples surface brightness and marks fixed distances from a player position. Both versions carry the same `1.0.0` version string. Only the working tree includes the sphere controls and replacement light renderer. The hosted commit `7351572` has a single F7 control.

## Operating status

A toggle can confirm activation while the display stays empty. Both versions attach to `WorldRenderEvents.LAST` and request the world's shared vertex consumers. Fabric API `0.119.5+1.21.5` starts shared consumer availability at `BEFORE_ENTITIES` and ends it after the translucent `BLOCK_OUTLINE` event, placing both `AFTER_TRANSLUCENT` and `LAST` outside that window. The renderers return before submitting geometry. This is a source and API contract finding; no in-game display, measured frame rate, or successful clean build is established here.

Even with a usable provider, the active light renderer's UV math (`u1 = lightLevel * 4.0f / 64.0f`, `v = 0..1`) assumes a `64x8` horizontal strip, whereas the untracked local and packaged `light_level_numbers.png` is a `256x256` four-by-four grid of `64x64` glyphs, cropping `16x256` vertical columns across all rows rather than selecting single glyphs.

| Default key | Working tree behavior | State after disable |
| --- | --- | --- |
| F7 | Samples surfaces near the camera using the brighter of block and sky light. Below 8 with a hostile biome entry requests red digits and a red X marker; other candidates request yellow digits (subject to the atlas UV mismatch above). | Clears both light collections |
| F8 | Red 128-block shell anchored at activation, independent of later player motion | Clears anchor and shell |
| F9 | Green 24-block shell with a separate anchor | Clears anchor and shell |

Key names are localized, while toggle confirmations are English literals gated by `if (client.player != null)` (`OverlayManager.java:46`). Repeated presses toggle repeatedly. A shell enabled without a player lacks an anchor; switching it off and on with a player present selects a new anchor. These are geometry and lighting aids; actual spawn eligibility includes conditions the code never evaluates.

## Entry points

1. [Five-minute orientation](Getting-started.md) and [Architecture diagrams (6 dark-mode tabs)](Architecture.drawio) starting at tab `00 System Overview`.
2. [Controls, frame scheduling and cache behavior](Runtime.md) follows the three actions, exact branch order, UV/vertex format issues, and failure paths.
3. [Build, packaging and maintenance](Engineering.md) lists the toolchain, local vs clean checkout status, asset provenance, and proposed verification cases.
4. [Version comparison](Versions.md) separates hosted, local, and unregistered implementations. [Where to change what and fragile areas](Change-guide.md) and [Documentation index](Navigation.md) map every edit and risk area.

The active path is `UsefulOverlaysClient.java:11-61`, `OverlayManager.java:13-54`, `LightLevelOverlay.java:21-66`, `LightLevelBatchRenderer.java:51-105,154-207,213-254`, and `SphereOverlay.java:35-60,164-176`. See the [Fabric event order](https://maven.fabricmc.net/docs/fabric-api-0.119.5%2B1.21.5/net/fabricmc/fabric/api/client/rendering/v1/WorldRenderEvents.html) and [consumer lifetime](https://maven.fabricmc.net/docs/fabric-api-0.119.5%2B1.21.5/net/fabricmc/fabric/api/client/rendering/v1/WorldRenderContext.html#consumers%28%29).
