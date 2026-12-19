package com.example.treasurecoords;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/** Learn a map's center at marker update time, even if the player never holds or hovers it. */
public final class MapCenters {
	// Map IDs repeat across worlds. Weak keys tie estimates to the lifetime of each client map.
	private static final Map<MapItemSavedData, String> centers = new WeakHashMap<>();

	private MapCenters() {
	}

	static @Nullable String get(MapItemSavedData data) {
		return centers.get(data);
	}

	public static void observe(MapId id, List<MapDecoration> markers) {
		Minecraft client = Minecraft.getInstance();
		if (markers.isEmpty() || client.level == null || client.player == null) {
			return;
		}
		MapItemSavedData data = client.level.getMapData(id);
		if (data == null || data.scale < 0 || data.scale > MapItemSavedData.MAX_SCALE || centers.containsKey(data)) {
			return;
		}

		int unit = 1 << data.scale;
		int size = 128 * unit;
		int gridOffset = size / 2 - 64;
		double x = client.player.getX();
		double z = client.player.getZ();
		// Allow a pixel of rounding and a few blocks of movement between updates.
		int tolerance = unit + 3;
		int centerX = 0;
		int centerZ = 0;
		boolean found = false;
		for (MapDecoration marker : markers) {
			// The client receives anonymous markers. The clamped marker could be ours.
			if (marker.type() == MapDecorationTypes.PLAYER_OFF_MAP || marker.type() == MapDecorationTypes.PLAYER_OFF_LIMITS) {
				return;
			}
			if (marker.type() != MapDecorationTypes.PLAYER) {
				continue;
			}
			double estimatedX = x - marker.x() * 0.5 * unit;
			double estimatedZ = z - marker.y() * 0.5 * unit;
			int snappedX = snap(estimatedX, size, gridOffset);
			int snappedZ = snap(estimatedZ, size, gridOffset);
			if (Math.abs(snappedX - estimatedX) > tolerance || Math.abs(snappedZ - estimatedZ) > tolerance) {
				continue;
			}
			if (found && (snappedX != centerX || snappedZ != centerZ)) {
				return;
			}
			centerX = snappedX;
			centerZ = snappedZ;
			found = true;
		}
		// Maps on item frames can send markers for other players.
		if (found && carried(client.player.getInventory(), id)) {
			centers.put(data, "Map Center: X " + centerX + ", Z " + centerZ);
		}
	}

	private static boolean carried(Inventory inventory, MapId id) {
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			var stack = inventory.getItem(slot);
			if (stack.getItem() == Items.FILLED_MAP && id.equals(stack.get(DataComponents.MAP_ID))) {
				return true;
			}
		}
		return false;
	}

	private static int snap(double estimate, int size, int gridOffset) {
		return (int) Math.round((estimate - gridOffset) / size) * size + gridOffset;
	}
}
