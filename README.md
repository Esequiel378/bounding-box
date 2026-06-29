# Bounding Box Outlines

A NeoForge mod for **Minecraft 26.1.2** that renders **structure bounding boxes**
in the world — the whole-structure box plus every individual piece (rooms,
jigsaw pieces), with optional floating labels. Think [BBOR](https://modrinth.com/mod/bbor),
but server-authoritative and built for the 2026 (26.1) game.

Because it runs on **both the server and the client**, it works for *any*
structure — including datapack/overhaul structures (e.g. Dungeons & Taverns) —
without needing the world seed.

- **Server** scans loaded chunks near each player and sends the boxes + names.
- **Client** renders outlines + labels, with an in-game config menu and a
  toggle key (default **B**).
- Non-modded clients can still connect (the network channel is optional).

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

Client: ClientPayloadHandler → ClientBoxStore (latest snapshot)
  └─ RenderLevelStageEvent.AfterTranslucentBlocks → ClientGameEvents:
     pass 1 outlines (filtered by outlineMode) → endBatch
     pass 2 labels  (filtered by labelMode, distance-culled) → endBatch
```

**Repo map**

| Path | Purpose |
|---|---|
| `src/main/java/com/bbox/BoundingBoxMod.java` | `@Mod` entry: configs, network channel (dist-guarded), in-game config screen |
| `src/main/java/com/bbox/Config.java` | CLIENT + SERVER specs; `Detail` enum (OFF/STRUCTURES/ROOMS/ALL) |
| `src/main/java/com/bbox/net/StructureBoxesPayload.java` | Server→client packet: list of boxes (AABB + main flag + label) |
| `src/main/java/com/bbox/server/StructureScanner.java` | Server scan + label computation |
| `src/main/java/com/bbox/client/ClientGameEvents.java` | Outline + label rendering, toggle key handling |
| `src/main/java/com/bbox/client/ClientBoxStore.java` | Latest received boxes + visibility flag |
| `src/main/java/com/bbox/client/Keybinds.java` | Toggle keybind |
| `build.gradle` | ModDevGradle 2.0.141; `disableRecompilation`; `deployToModrinth` task |

---

## Install (users)

1. Build the jar (below) or grab it from [Releases](../../releases) / Modrinth.
2. Put `bbox-1.0.0.jar` in the `mods/` folder of **both** your NeoForge server
   and each client that wants to see boxes. (Singleplayer: just the one instance.)
3. In-world, press **B** near a structure. A client without the mod simply sees
   nothing — the server skips sending to them.

## Build

The Gradle wrapper provisions Gradle 9.1 and Java 25 automatically:

```sh
./gradlew build            # Windows: .\gradlew.bat build
# output: build/libs/bbox-1.0.0.jar
# dev runs:
./gradlew runClient
./gradlew runServer
```

Set `neo_version` in `gradle.properties` to match your server's exact NeoForge
build if you like; not required (the dependency range is `[26.1.2,)`).

## Configure

**Toggle key:** Options → Controls → Key Binds → **Misc** → "Toggle Structure Boxes".

**In-game menu:** Mods list → **Bounding Box Outlines** → **Config**.

**Client** (`config/bbox-client.toml`):
- `mainColor` / `pieceColor` — `0xAARRGGBB` box colors.
- `outlineMode` — which **boxes** to draw (default `ALL`).
- `labelMode` — which **labels** to draw (default `ROOMS`).

  Both use the same scale, applied independently:
  `OFF` · `STRUCTURES` (outer box only) · `ROOMS` (structure + named rooms, hides
  bare `jigsaw` connectors) · `ALL`.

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
