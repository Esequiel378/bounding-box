# Bounding Box Outlines

A MiniHUD-style info-overlay NeoForge mod for **Minecraft 26.1.2**, with five
independently toggleable overlays:

1. **Structure boxes** — the whole-structure box plus every piece (rooms, jigsaw
   pieces) with optional floating labels. Server-authoritative (like
   [BBOR](https://modrinth.com/mod/bbor)) so it works for *any* structure —
   including datapack/overhaul structures (e.g. Dungeons & Taverns) — without the
   world seed. Default key **B**.
2. **Spawn sphere** — a wireframe sphere (default 128-block mob despawn range)
   centered on you, lockable to a fixed point. Client-side. Default key **K**
   (lock: **]**).
3. **Light overlay** — marks hostile-mob-spawnable blocks near you (red = any
   time, yellow = night only) as cheap colored crosses or numeric light values.
   Client-side, with a cached scan. Default key **F7**.
4. **Mob spawner** — for every spawner near you: the spawn-area box (±4 blocks
   horizontally, ±1 vertically) and the 16-block player-activation sphere.
   Client-side. Default key **J**.
5. **Beacon area of effect** — the range the beacon's effects actually cover,
   either as the true effect column up to the world ceiling or as a compact
   cube, with an F3+G-style grid on the boundary walls. Client-side. Default
   key **G**.

Each overlay has its own enable flag + config section + keybind, all editable in
the in-game config menu (Mods → Bounding Box Outlines → Config). The structure
overlay needs the mod on **both** server and client; the sphere, light, spawner
and beacon overlays are client-only. Non-modded clients can still connect (the structure
network channel is optional).

| | |
|---|---|
| **Minecraft** | 26.1.2 |
| **Loader** | NeoForge 26.1.2.76+ |
| **Java** | 25 |
| **Sides** | Server **and** client (install on both) |
| **License** | MIT |

---

## For AI agents / contributors working in this repo

> This section is the operating brief. Read it before changing code — it
> encodes hard-won facts about the 26.1 game that are **not** obvious and that
> cost real debugging to discover.

**Ground rules**

1. **Always verify by building.** Run `./gradlew build` (Windows: `.\gradlew.bat build`).
   The first build downloads Gradle 9.1, Java 25, and the 26.1.2 game (several
   minutes); later builds are seconds. A green build is the source of truth —
   do not claim a change works without it.
2. **The game is unobfuscated.** 26.1 ships real Mojang names. When unsure of an
   API, `javap` the artifacts under `build/moddev/artifacts/` (e.g.
   `minecraft-patched-26.1.2.76.jar`) or read `*-sources.jar` there. Don't guess
   from memory of older versions — many names changed.
3. **Don't trust 1.21.x knowledge.** 26.1 (the first 2026 calendar-versioned
   release, successor to 1.21.11) brought a deobfuscation pass **and** Mojang's
   render-state overhaul. See "26.1 API landmines" below.
4. **Building auto-installs the jar** into the maintainer's local Modrinth
   instance via the `deployToModrinth` Gradle task (guarded; skips if the folder
   is absent). Overridable with `-PmodrinthModsDir=...`.

**26.1 API landmines (verified, the expensive ones)**

- `ResourceLocation` → **`Identifier`** (`net.minecraft.resources.Identifier`).
- `ServerPlayer.serverLevel()` → **`level()`** (covariant, returns `ServerLevel`).
- `ChunkPos.x/.z` are **private** now — derive from `blockPos.getX() >> 4`.
- `KeyMapping` category is a **`KeyMapping.Category`** object (e.g. `.MISC`), not a String.
- Render overhaul: `RenderLevelStageEvent` has no `Stage` enum / `getStage()` /
  `getCamera()`. Subscribe to a **subclass** (`RenderLevelStageEvent.AfterTranslucentBlocks`);
  camera comes from `event.getLevelRenderState().cameraRenderState` (`.pos`, `.orientation`).
- `RenderType.lines()` moved → **`net.minecraft.client.renderer.rendertype.RenderTypes.lines()`**.
- `LevelRenderer.renderLineBox` is gone → **`ShapeRenderer.renderShape(pose, vc, VoxelShape, x, y, z, argb, width)`**
  with `Shapes.create(aabb)`.
- **Do not interleave** `ShapeRenderer.renderShape` (lines) and `Font.drawInBatch`
  (text) on the same `BufferSource` in one loop — drawing text ends the shared
  line batch and the next box crashes with `IllegalStateException: Not building!`.
  Render **all** lines + `endBatch()`, **then** all labels + `endBatch()`.
- In-world text: copy vanilla's gizmo recipe
  (`net.minecraft.client.renderer.gizmos.DrawableGizmoPrimitives`):
  `pose.mulPose(cameraRenderState.orientation)` then `pose.scale(s, -s, s)` with a
  **positive** x-scale. A negative x-scale mirrors the quad so its back faces the
  camera and it culls to nothing (the classic nametag `scale(-s,-s,s)` idiom does
  **not** work here).
- NeoForge: `@EventBusSubscriber` dropped the `bus` attribute (auto-routed);
  `FMLEnvironment.dist` → `FMLEnvironment.getDist()`.
- `pack.mcmeta` `pack_format` for 26.1 is **65**.

**Data flow**

```
ServerTickEvent.Post (every scanIntervalTicks)
  └─ StructureScanner: for each player, scan loaded chunks within
     min(viewDistance, maxScanRadiusChunks); collect StructureStarts
     → main box (structure registry name) + piece boxes (jigsaw template
       name via PoolElementStructurePiece.getElement()/SinglePoolElement
       .getTemplateLocation(), else piece type)
  └─ send StructureBoxesPayload (optional channel; only to players who have it)

Client: ClientPayloadHandler → ClientBoxStore (latest structure-box snapshot)
  └─ ClientGameEvents (orchestrator):
     onClientTick: overlay keybinds → OverlayToggles.flip(config flag); drives
                   LightScanner / SpawnerScanner / BeaconScanner .maybeRescan
                   (tick thread, cached)
     onRenderLevel (RenderLevelStageEvent.AfterTranslucentBlocks):
        pass 1 LINES: structure boxes + spawn sphere + light crosses
                      + spawner boxes/spheres + beacon volumes → endBatch
        pass 2 TEXT:  structure labels + light numbers → endBatch
        (overlays never interleave lines/text or call endBatch themselves)
```

Overlay enable state lives in the CLIENT config (one `BooleanValue` each); keybinds
flip it via `OverlayToggles.flip` (`set()`+`save()`, guarded by `CLIENT_SPEC.isLoaded()`),
so keybind and config screen share one source of truth. Every overlay except the
structure boxes is pure client-side (no server packet). The light, spawner and
beacon scans are cached on the tick thread and only re-run on block-boundary
crossing or after their rescan interval.

**Repo map**

| Path | Purpose |
|---|---|
| `client/ClientGameEvents.java` | Orchestrator: keybinds, light-scan trigger, two-pass render of all overlays |
| `client/overlay/RenderUtil.java` | `addLine` (raw line segment) + `drawBillboardLabel` |
| `client/overlay/OverlayToggles.java` | Keybind ⇆ config `BooleanValue` bridge |
| `client/overlay/SpawnSphereRenderer.java` | Cached wireframe sphere + lock state |
| `client/overlay/LightScanner.java` | Cached spawnable-block scan (tick thread) |
| `client/overlay/LightOverlayRenderer.java` | Light markers (crosses) / numbers |
| `client/overlay/SpawnerScanner.java` | Cached nearby-spawner scan (tick thread) |
| `client/overlay/SpawnerOverlayRenderer.java` | Spawn-area box + activation sphere |
| `client/overlay/BeaconScanner.java` | Cached nearby-beacon scan + pyramid-level → range |
| `client/overlay/BeaconOverlayRenderer.java` | Beacon effect volume + boundary-wall grid |
| `client/overlay/SphereGeometry.java` | Smooth wireframe sphere point cache |
| `client/overlay/VoxelSphereGeometry.java` | Block-accurate ("voxel") sphere shell |
| `client/ClientBoxStore.java` | Latest received structure boxes |
| `client/Keybinds.java` | Keybinds (boxes B, sphere K, lock ], light F7, spawner J, beacon G, config F6) |
| `Config.java` | CLIENT (sectioned per overlay) + SERVER specs; `Detail` enum |
| `net/StructureBoxesPayload.java` | Server→client packet (AABB + main flag + label) |
| `server/StructureScanner.java` | Server scan + label computation |
| `BoundingBoxMod.java` | `@Mod` entry: configs, network channel, in-game config screen |
| `build.gradle` | ModDevGradle 2.0.141; `disableRecompilation`; `deployToModrinth` task |

---

## Install (users)

1. Build the jar (below) or grab it from [Releases](../../releases) / Modrinth.
2. Put `bbox-<version>.jar` in the `mods/` folder of **both** your NeoForge server
   and each client that wants to see boxes. (Singleplayer: just the one instance.)
3. In-world, press **B** near a structure. A client without the mod simply sees
   nothing — the server skips sending to them.

## Build

The Gradle wrapper provisions Gradle 9.1 and Java 25 automatically:

```sh
./gradlew build            # Windows: .\gradlew.bat build
# output: build/libs/bbox-<version>.jar
# dev runs:
./gradlew runClient
./gradlew runServer
```

Set `neo_version` in `gradle.properties` to match your server's exact NeoForge
build if you like; not required (the dependency range is `[26.1.2,)`).

## Releasing (maintainers)

Version lives in one place: `mod_version` in `gradle.properties`. Cutting a
release is a single command from `main`:

```sh
./gradlew bumpMinor        # or bumpPatch / bumpMajor
```

This bumps `mod_version`, promotes the `CHANGELOG.md` `[Unreleased]` section to the
new version, commits, creates a `vX.Y.Z` tag, and pushes it. The tag triggers
`.github/workflows/release.yml`, which builds the jar and publishes a **GitHub
Release** with the jar attached and that version's changelog section as the notes.

Write the release notes under `## [Unreleased]` in `CHANGELOG.md` **before** bumping.
Flags: `-PdryRun` (preview the version, no changes) · `-Pforce` (allow off `main`).

## Configure

**Keybinds** (Options → Controls → Key Binds → **Bounding Box Outlines**, all rebindable):
Structure boxes **B** · Spawn sphere **K** · Lock sphere center **]** · Light overlay **F7** ·
Mob spawner **J** · Beacon area of effect **G** · Open config screen **F6**.
Every overlay except the structure boxes defaults to **off** — enable it in the config menu
or just press its key.

**In-game menu:** Mods list → **Bounding Box Outlines** → **Config**.

**Client** (`config/bbox-client.toml`), one section per overlay:
- `structureBoxes`: `enabled`, `mainColor`/`pieceColor` (0xAARRGGBB), `outlineMode`,
  `labelMode`. The two modes are independent and each is one of
  `OFF` · `STRUCTURES` (outer box only) · `ROOMS` (hides bare `jigsaw` connectors) · `ALL`.
- `spawnSphere`: `enabled`, `radius` (default 128), `segments` (wireframe density),
  `color`.
- `lightOverlay`: `enabled`, `radius` (block scan radius), `spawnThreshold`
  (block-light ≤ this = spawnable; 0 = 1.18+ mechanics), `rescanTicks`,
  `showNumbers` (false = colored crosses, true = numeric light), `colorAlways`
  (red), `colorNight` (yellow).
- `spawner`: `enabled`, `showSpawnBox`, `showActivationSphere`,
  `scanRadiusChunks` (default 6), `boxColor` (red), `sphereColor` (purple),
  `sphereSegments`.
- `beacon`: `enabled`, `scanRadiusChunks` (default 6), `beaconColor` (pale cyan),
  `fullColumn` (true = true effect column up to the world ceiling, false = compact
  ±range cube), `gridSpacing` (boundary-wall grid, in blocks; 1 = every block).

**Server** (`<world>/serverconfig/bbox-server.toml`):
- `scanIntervalTicks` — rescan cadence (20 = 1/second).
- `maxScanRadiusChunks` — scan radius cap in chunks (default 8; capped by view
  distance). Lower = fewer boxes, better FPS.

## How it works (short version)

Structure bounding boxes are server-side knowledge. Rather than guess positions
from the seed (which breaks on modified/datapack structures), the server reads
`ChunkAccess.getAllStarts()` on already-loaded chunks and sends the exact boxes
to clients. The client draws them with `ShapeRenderer` and labels them with
`Font.drawInBatch`. No Mixins — all public NeoForge events and APIs.

## License

MIT — see [LICENSE](LICENSE).
