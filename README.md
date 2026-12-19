# Treasure Coords

Client-side Fabric mod for Minecraft Java Edition 26.2. It shows the target of an exploration map or estimates the center of an ordinary filled map.

## What it does

- Hover a filled map in any inventory slot to see its coordinates in gold, such as `Treasure: X -439, Z -343` or `Map Center: X -128, Z 0`.
- Supported targets include buried treasure, woodland mansions, ocean monuments, trial chambers, jungle temples, swamp huts and desert, plains, savanna, snowy and taiga villages. The mod prefers the vanilla `+` destination when a map has extra pins.
- Hold a map to see the same line in the top left. F1 hides it with the rest of the HUD.
- Press `K` to copy the line. Rebind **Copy map coordinates** under **Controls > Miscellaneous**. The HUD and copy key use the main hand first, then the offhand if the main hand has no readable coordinates.

If a map is unused or its coordinates are unavailable, the mod hides the line. Pressing `K` explains the problem and leaves your clipboard alone. In the Nether or the End, `K` stays silent when a filled map has no coordinates instead of showing an error. The copy key is ignored while chat or another screen is open.

## Settings

Use `/treasurecoords tooltip`, `/treasurecoords hud` or `/treasurecoords copy` to toggle a feature. `/treasurecoords status` lists the current settings. The mod saves `tooltip`, `hud` and `copyKey` as booleans in `config/treasurecoords.json`. All three default to `true`.

If the file is invalid or unreadable at startup, the mod preserves it and uses defaults for that session. If a setting cannot be saved, the command tells you. Fix or rename the file and restart Minecraft to load your settings again.

## Map center fallback

Minecraft leaves the map center and player IDs out of map updates. The mod uses the map scale and player markers to estimate the center.

1. While you carry the map, the mod subtracts each on-map player marker's scaled offset from your position.
2. Vanilla centers follow a grid with `center = size / 2 - 64` modulo `size`, where `size = 128 << scale`. The mod snaps plausible estimates to the grid, allowing for rounding and movement between updates.
3. The mod remembers a center for each map during the session. Switching maps or walking off the edge keeps the last known center available.

If no center is known yet, stand inside the map area with the map in your inventory and wait for an update. Missing data, off-map markers or conflicting estimates can prevent a new estimate. Shared maps are approximate because two players can have similar marker offsets. Exploration map destinations come directly from the item and work even when you are far away.

## Coordinates in 26.2

The `map_decorations` component stores world X and Z values. They come from `ServerLevel.findNearestMapStructure`, which uses `StructurePlacement.getLocatePos(chunkPos)`.

- For buried treasure, `buried_treasures.json` has `locate_offset: [9, 0, 9]`. The buried treasure chest is at chunk corner + (9, 9), so the stored value is already the chest position. The mod snaps the red X to its chunk + (9, 9), which gives the same value here and also gives the chest if a map stores the chunk corner or chunk center.
- Woodland mansion, ocean monument and trial chambers use no locate offset, so their stored value is the chunk corner where `/locate` points.

## Build

Install JDK 25. Gradle selects it for the build daemon and compiler. Run the following command from the project folder. On Windows, use `.\gradlew.bat` in place of `./gradlew`.

```bash
./gradlew build
```

The mod jar is written to `build/libs/treasurecoords-1.0.1.jar`.

`./gradlew runClient` starts the development client with the mod loaded.

The build uses Minecraft 26.2, Fabric Loader 0.20.1, Fabric API 0.161.2+26.2, Fabric Loom 1.19-SNAPSHOT (1.19.7), Gradle 9.8.2 and Java 25. Minecraft 26.x uses Mojang's official names.

## Install

1. Install Fabric Loader 0.20.1 or newer for Minecraft 26.2.
2. Put `treasurecoords-1.0.1.jar` and Fabric API for 26.2 into `.minecraft/mods`.
3. Start the game. The mod is client-only, so it also works on servers without installing anything on the server.

## Test

Run `./gradlew runClientGameTest` with a graphical desktop available. Fabric starts Minecraft in a disposable world, checks a real shipwreck map against a generated chest, compares all five map scales with saved centers, and exercises shared markers, the HUD, the copy key and settings. Screenshots go to `build/run/clientGameTest/screenshots`. A test-only clipboard captures copy requests.

### Manual checks

1. Create a test world with cheats enabled. Creative mode is easiest.
2. Use the shipwreck map loot table near buried treasure. Its default search radius is 50 chunks. If the search fails, you may get an empty map named "Buried Treasure Map". Find a treasure first and move near it.

   ```mcfunction
   /locate structure minecraft:buried_treasure
   /tp @s <X> 120 <Z>
   ```

   Use the X and Z from the `/locate` result. Then generate the loot.

   ```mcfunction
   /loot give @s loot minecraft:chests/shipwreck_map
   ```

   Check that the item is a `minecraft:filled_map` with an X.
3. Hover the map in your inventory. The tooltip should show `Treasure: X ..., Z ...` in gold.
4. Hold the map in either hand and press `K`. Paste the result into chat to compare it with the HUD. Check that F1 hides the line.
5. Compare the coordinates with the game's locate command.

   ```mcfunction
   /locate structure minecraft:buried_treasure
   ```

   Run `/locate` near where you generated the map so it finds the same treasure. The X and Z should match the tooltip. Dig at those coordinates to check for the chest.
6. Trade with a cartographer for other exploration maps. Use `/locate structure` near the target to compare coordinates. A cartographer can skip previously discovered structures.
7. Get an unused map with `/give @s minecraft:map`. Check that it has no coordinates. Use it, wait for the player marker, then check that the center stays fixed as you walk or switch maps.
8. Toggle each setting, use `/treasurecoords status`, and restart Minecraft to verify the values persist.
