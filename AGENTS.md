# AGENTS.md

Guidance for AI agents working on this repository.

## Project overview

Treasure Coords is a **client-side only** Fabric mod for Minecraft Java Edition 26.2. It shows world
coordinates for maps: the target position for exploration maps (buried treasure, woodland mansion,
ocean monument, trial chambers, jungle temple, swamp hut, village maps) and an estimated map center
when the map has no target X.

Features:

- Gold tooltip line on map items (works in any inventory slot, no need to hold the map).
- Top-left HUD line while a map is held in either hand.
- `K` keybind (rebindable) copies the held map's coordinates to the clipboard.
- Client commands `/treasurecoords tooltip|hud|copy|status`.
- Config persisted to `config/treasurecoords.json`.

## Build and run

Requires **JDK 25**.

```bash
./gradlew build        # produces build/libs/treasurecoords-<mod_version>.jar
./gradlew runClient    # starts the dev client with the mod loaded
```

On Windows use `gradlew.bat` instead of `./gradlew`.

Versions: Minecraft 26.2, Fabric Loader 0.20.1, Fabric API 0.161.2+26.2, Fabric Loom
1.19-SNAPSHOT (1.19.7), Gradle 9.8.2, Java 25. Minecraft 26.x uses Mojang's official names;
there are **no Yarn mappings**.

## Source layout

```
src/main/resources/                  # fabric.mod.json, assets (lang, icon) — shared
src/client/java/com/example/treasurecoords/
    TreasureCoordsClient.java        # entrypoint: registers tooltip, keybind, HUD, commands
    MapLocations.java                # core logic: resolves a map stack to coordinates
    TreasureConfig.java              # loads/saves config/treasurecoords.json
```

The mod uses Loom's `splitEnvironmentSourceSets()`; all gameplay code lives in the `client`
source set because the mod is `environment: "client"` in `fabric.mod.json`.

## Conventions and gotchas

- **Client-only**: never add server-side entrypoints or common (main) gameplay code. `src/main`
  holds only resources.
- **Map center fallback**: the client never receives the real map center from the server. The
  center is estimated from the player's own map decoration offset plus the map scale, then snapped
  to the grid `center = size / 2 - 64` modulo `size`, where `size = 128 << scale`. Read the
  "Map center fallback" section of `README.md` before touching `MapLocations`.
- **26.2 map decorations**: `map_decorations` stores world x/z values (from
  `ServerLevel.findNearestMapStructure`), not map pixels. Buried treasure has
  `locate_offset: [9, 0, 9]`; the mod snaps the red X to chunk + (9, 9).
- Keep `README.md` in sync with behavior changes — it is the user-facing documentation.
- Keep `CHANGELOG.md` updated for every user-visible change (see below).
- **Versioning**: every change bumps `mod_version` in `gradle.properties` using semantic versioning —
  patch (1.0.x) for bug fixes and small behavior corrections, minor (1.x.0) for backward-compatible
  features, major (x.0.0) for breaking changes. Move the `[Unreleased]` changelog entries under the
  new version heading with today's date, and update jar filenames mentioned in `README.md`.
- Tabs for indentation match the existing Java sources.

## Testing

Run `./gradlew runClientGameTest` for the Fabric client tests in `src/gametest`. These require a
graphical desktop and use a disposable world. Manual test steps are in the "Test" section of `README.md`
(buried treasure map via `/loot give @s loot minecraft:chests/shipwreck_map`, `/locate` comparison,
map center fallback with a plain `minecraft:map`, config toggles).

## Change log for this file

Every change made to `AGENTS.md` must be appended to the table below, including which model made
it. Do not edit or remove existing rows; append a new row at the end.

| # | Date | Model | Change |
|---|------|-------|--------|
| 1 | 2026-12-14 | MiMo-V2.6-Flash Free (opencode, `mimo-v2.6-flash-free`) | Initial creation: project overview, build/run commands, source layout, conventions and gotchas, testing notes, and this change log section. |
| 2 | 2026-12-14 | GPT-6.3 Astra (`xingchi/gpt-6.3-astra`) | Documented the Fabric client game test and its run command. |
| 3 | 2026-12-18 | DeepSeek V4.1 Flash (`agentrouter/deepseek-v4.1-flash`) | Added the versioning rule (semver bumps, changelog release heading, README jar filenames) and updated the build output path. |
