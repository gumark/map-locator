package com.example.treasurecoords;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.maps.*;

class MapLookupProbe {
	static void measure(Minecraft client) {
		var data = MapItemSavedData.createForClient((byte) 0, false, client.level.dimension());
		var markers = new ArrayList<MapDecoration>();
		for (byte n = 0; n < 100; n++) {
			markers.add(new MapDecoration(MapDecorationTypes.RED_BANNER, n, n, (byte) 0, Optional.empty()));
		}
		data.addClientSideDecorations(markers);
		var map = new ItemStack(Items.FILLED_MAP);
		var id = new MapId(54217);
		client.level.overrideMapData(id, data);
		map.set(DataComponents.MAP_ID, id);
		var first = new ItemStack(Items.FILLED_MAP);
		var second = new ItemStack(Items.FILLED_MAP);
		MapItemSavedData.addTargetDecoration(first, new BlockPos(136, 0, -72), "+", MapDecorationTypes.RED_X);
		MapItemSavedData.addTargetDecoration(second, new BlockPos(2016, 0, 608), "+", MapDecorationTypes.WOODLAND_MANSION);
		run(client, "Unresolved100", map, map);
		run(client, "Single", first, first);
		run(client, "Alternating", first, second);
	}
	static void run(Minecraft client, String label, ItemStack a, ItemStack b) {
		var resolver = new MapLocations();
		var bean = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
		int count = 150000;
		long best = Long.MAX_VALUE;
		long bytes = Long.MAX_VALUE;
		long sum = 0;
		for (int n = 0; n < 5; n++) {
			long mem = bean.getCurrentThreadAllocatedBytes();
			long start = System.nanoTime();
			for (int i = 0; i < count; i++) {
				var line = resolver.find((i & 1) == 0 ? a : b, client);
				sum += line == null ? 0 : line.length();
			}
			best = Math.min(best, System.nanoTime() - start);
			bytes = Math.min(bytes, bean.getCurrentThreadAllocatedBytes() - mem);
		}
		System.out.println("PROBE " + label + " ns/lookup=" + best / count + " bytes/lookup=" + bytes / count + " sum=" + sum);
	}
}
