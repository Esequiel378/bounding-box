# Changelog

All notable changes to **Bounding Box Outlines** are documented here.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- **Sphere easy place** — a toggle (keybind **V**, or config) that makes normal right-click
  place the held block onto the spawn sphere's block shell, Litematica-style: aim at the shell
  (even over empty air) and hold right-click to build the sphere out of real blocks. Targets
  the exact shell cell your crosshair is on — the same cells the `BLOCKS`/`BOTH` render draws.
  - **Mid-air placement supported** via a server-authoritative placement packet, so a shell
    cell with no supporting neighbour still fills. **Requires the mod on the server.** The
    server enforces range/replaceable/can-survive checks and charges survival players a block.
  - Right-click is only intercepted while you're actually aiming at a shell cell within reach;
    aim away or stand far from the sphere and normal placement/interaction is untouched.
- **Persistent sphere lock** — the locked sphere center is saved to disk
  (`config/bbox-sphere-lock.json`) and restored on login, so you don't re-place it each session.

## [1.4.0] - 2026-07-27

### Added
- **Beacon range overlay** — for each nearby beacon, draws its actual area of effect:
  a square column extending `range` blocks horizontally (`range = level × 10 + 10`,
  so 20–50 by pyramid level) and, by default, up to the world ceiling — exactly the
  region the game applies effects to. The pyramid level (and thus range) is computed
  from the blocks client-side, so it works for any beacon you can see. Drawn as a
  grid mesh on the boundary walls (F3+G chunk-border style) so the edge stays legible
  from inside the area. Toggle with **G**; configurable color, scan radius, grid
  spacing, and a `fullColumn` option to draw a compact ±range cube instead of the
  full-height column. Client-side.

## [1.3.1] - 2026-07-20

### Fixed
- Mod author metadata was still the `YourName` placeholder; it now reads `Esequiel378`
  (shown in the in-game mod list).

## [1.3.0] - 2026-07-19

### Added
- **Block-accurate spawn sphere** — new **Shape Style** option for the spawn sphere:
  - `LINES` — the existing smooth wireframe (unchanged default).
  - `BLOCKS` — outlines the *actual blocks* sitting on the boundary, so you can tell
    exactly which block is inside the radius and which is outside.
  - `BOTH` — wireframe for the overall shape from any distance, plus the block shell
    once you get near the boundary.
- **Block Shell Draw Distance** option (default 24) controlling how much of the block
  shell is drawn around you. The full 128-radius shell is ~200k blocks, so only the
  patch near the camera is built; it is cached and rebuilt only when you cross into a
  new block, not every frame.

## [1.2.0] - 2026-07-06

### Added
- **Spawner overlay** — for each nearby mob spawner, draws the mob spawn-area box
  (±4 blocks) and the 16-block player-activation range sphere. Fully client-side
  (spawner block entities are synced), so it works for player-placed spawners too.
  Individually toggleable/configurable. (toggle: **J**)

## [1.1.0] - 2026-06-30

### Added
- **Spawn sphere** overlay — a wireframe sphere (default 128-block mob despawn
  range) centered on the player, locked/static by default with a "lock here"
  hotkey. (toggle: **K**, lock: **]**)
- **Light overlay** — marks hostile-mob-spawnable blocks near you (red = spawns
  any time, yellow = night only) as colored crosses, or a numeric light meter
  (green = safe). The scan is cached on the client tick thread. (toggle: **F7**)
- In-game **config menu** (NeoForge `ConfigurationScreen`) with friendly labels,
  a dedicated **"Bounding Box Outlines"** keybind category, and an
  **`/bbox-settings`** command plus an **F6** keybind to open it.

### Changed
- Reworked into a **MiniHUD-style multi-overlay** mod: structure boxes, spawn
  sphere, and light overlay are each individually toggleable and configurable,
  with per-overlay enable flags backed by the client config.
- Split the config into **client** (display) and **server** (scan) sections.

## [1.0.0]

### Added
- Initial release: server-authoritative **structure bounding boxes** with
  per-piece outlines and floating labels (BBOR-style) for Minecraft 26.1.2 on
  NeoForge — outline/label detail modes, in-game config, and auto-deploy tooling.
