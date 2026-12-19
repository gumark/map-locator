package com.example.treasurecoords;

import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.MapDecorations;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/** Resolves coordinates from the map components and map data available to the client. */
final class MapLocations {
	private static final Map<Holder<MapDecorationType>, String> TARGETS = Map.ofEntries(
			Map.entry(MapDecorationTypes.RED_X, "Treasure"),
			Map.entry(MapDecorationTypes.WOODLAND_MANSION, "Mansion"),
			Map.entry(MapDecorationTypes.OCEAN_MONUMENT, "Monument"),
			Map.entry(MapDecorationTypes.TRIAL_CHAMBERS, "Trial Chambers"),
			Map.entry(MapDecorationTypes.JUNGLE_TEMPLE, "Jungle Temple"),
			Map.entry(MapDecorationTypes.SWAMP_HUT, "Swamp Hut"),
			Map.entry(MapDecorationTypes.DESERT_VILLAGE, "Desert Village"),
			Map.entry(MapDecorationTypes.PLAINS_VILLAGE, "Plains Village"),
			Map.entry(MapDecorationTypes.SAVANNA_VILLAGE, "Savanna Village"),
			Map.entry(MapDecorationTypes.SNOWY_VILLAGE, "Snowy Village"),
			Map.entry(MapDecorationTypes.TAIGA_VILLAGE, "Taiga Village"));

	// The HUD and tooltip can alternate between two maps on every frame. Vanilla replaces
	// the component when pins change, so compare by identity without hashing all the pins.
	private record Target(MapDecorations pins, @Nullable String text) {}
	private @Nullable Target recent;
	private @Nullable Target previous;

	@Nullable String find(ItemStack stack, Minecraft client) {
		if (stack.getItem() != Items.FILLED_MAP || !client.isSameThread()) {
			return null;
		}

		MapDecorations decorations = stack.get(DataComponents.MAP_DECORATIONS);
		if (decorations != null && !decorations.decorations().isEmpty()) {
			String target = target(decorations);
			if (target != null) {
				return target;
			}
		}

		MapId id = stack.get(DataComponents.MAP_ID);
		if (id == null || client.level == null) {
			return null;
		}
		MapItemSavedData data = client.level.getMapData(id);
		return data == null ? null : MapCenters.get(data);
	}

	private @Nullable String target(MapDecorations decorations) {
		if (recent != null && recent.pins == decorations) {
			return recent.text;
		}
		if (previous != null && previous.pins == decorations) {
			return previous.text;
		}
		previous = recent;
		recent = new Target(decorations, findTarget(decorations.decorations()));
		return recent.text;
	}

	private static @Nullable String findTarget(Map<String, MapDecorations.Entry> entries) {
		// Vanilla's ExplorationMapFunction names the destination "+". Prefer it over extra pins.
		MapDecorations.Entry primary = entries.get("+");
		if (primary != null) {
			String text = targetText(primary);
			if (text != null) {
				return text;
			}
		}
		for (var entry : entries.values()) {
			String text = targetText(entry);
			if (text != null) {
				return text;
			}
		}
		return null;
	}

	private static @Nullable String targetText(MapDecorations.Entry entry) {
		// The component stores world coordinates. Reject invalid doubles before narrowing to int.
		String label = TARGETS.get(entry.type());
		if (label == null || !validCoordinate(entry.x()) || !validCoordinate(entry.z())) {
			return null;
		}
		int x = (int) Math.floor(entry.x());
		int z = (int) Math.floor(entry.z());
		if (entry.type() == MapDecorationTypes.RED_X) {
			// Buried treasure generates at local block (9, 9), including in negative chunks.
			x = Math.floorDiv(x, 16) * 16 + 9;
			z = Math.floorDiv(z, 16) * 16 + 9;
		}
		return label + ": X " + x + ", Z " + z;
	}

	private static boolean validCoordinate(double value) {
		return value >= -Level.MAX_LEVEL_SIZE && value < Level.MAX_LEVEL_SIZE;
	}

}
