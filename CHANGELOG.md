# Changelog

All notable changes to **Bounding Box Outlines** are documented here.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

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
