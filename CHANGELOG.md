# Changelog

All notable changes to Treasure Coords are documented here.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

## [1.0.1] - 2026-12-18

### Fixed

- Empty maps and missing map data no longer show or copy the player's position as a map center.
- Each map retains its own estimated center during the session. Shared maps reject conflicting or off-map markers when estimating a new center.
- The HUD and copy key now choose the same readable map, including when an empty main-hand map would mask a filled offhand map. F1 hides the overlay.
- Exploration maps prefer the vanilla destination over extra pins and skip invalid coordinates.
- Invalid configuration files are preserved. Commands report when changes apply only to the current session.
- Pressing `K` with a filled map in the Nether or the End no longer shows "Map coordinates unavailable".
- The copy key is ignored while chat or any other screen is open.

### Changed

- Reuse formatted destination and center text across frames and release cached centers with their map data.
- Gradle selects an installed JDK 25 for the build daemon and compiler.

### Added

- `runClientGameTest` checks map coordinates, HUD rendering, copying and settings in Minecraft 26.2.

## [1.0.0] - 2026-12-14

### Added

- Gold tooltip line on map items showing the target coordinates (`Treasure`, `Mansion`,
  `Monument`, `Trial Chambers`, `Jungle Temple`, `Swamp Hut`, village maps) or the estimated
  map center when the map has no target X (`Map Center: X ..., Z ...`).
- Map center estimation for maps without a target, using the player's own map decoration offset
  snapped to the map center grid (`center = size / 2 - 64` modulo `size`).
- Top-left HUD line showing the held map's coordinates while a map is in either hand.
- `K` keybind ("Copy map coordinates", rebindable under Controls > Miscellaneous) that copies the
  held map's coordinates to the clipboard.
- Client commands `/treasurecoords tooltip`, `/treasurecoords hud`, `/treasurecoords copy` and
  `/treasurecoords status`.
- Config file `config/treasurecoords.json` with `tooltip`, `hud` and `copyKey` toggles.
