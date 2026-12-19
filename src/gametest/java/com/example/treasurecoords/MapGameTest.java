package com.example.treasurecoords;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

import javax.imageio.ImageIO;

import org.lwjgl.glfw.GLFW;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

public final class MapGameTest implements FabricClientGameTest {
	public static String clipboard;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (var world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> {
			settings.setSeed("1");
			settings.setGameMode(SelectedGameMode.CREATIVE);
		}).create()) {
			world.getConnection().waitForChunksDownload();
			testTreasure(context, world);
			testCenters(context, world);
			context.runOnClient(MapLookupProbe::measure);
			context.runOnClient(client -> {
				assertNoCenter(client, new ItemStack(Items.MAP));
				assertNoCenter(client, new ItemStack(Items.FILLED_MAP));
				var map = new ItemStack(Items.FILLED_MAP);
				MapItemSavedData.addTargetDecoration(map, new BlockPos(100, 0, -19), "custom", MapDecorationTypes.TRIAL_CHAMBERS);
				assertTooltip(client, map, "Trial Chambers: X 100, Z -19");
				MapItemSavedData.addTargetDecoration(map, new BlockPos(-16, 0, -32), "+", MapDecorationTypes.RED_X);
				assertTooltip(client, map, "Treasure: X -7, Z -23");
				map.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, new LinkedHashSet<>()));
				if (!tooltip(client, map).isEmpty()) {
					throw new AssertionError("A hidden tooltip should stay empty");
				}
			});
			testUnseenMap(context, world);
		}
		testInvalidConfig();
	}

	private static void testTreasure(ClientGameTestContext context, TestSingleplayerContext world) {
		var server = world.getServer();
		BlockPos chest = server.computeOnServer(game -> game.overworld().findNearestMapStructure(
				StructureTags.ON_TREASURE_MAPS, BlockPos.ZERO, 100, false));
		if (chest == null) {
			throw new AssertionError("No buried treasure found on the test seed");
		}
		server.runOnServer(game -> {
			var level = game.overworld();
			for (int y = level.getMaxY(); y >= level.getMinY(); y--) {
				if (level.getBlockState(chest.atY(y)).getBlock() == Blocks.CHEST) {
					return;
				}
			}
			throw new AssertionError("No chest generated at " + chest);
		});
		server.runCommand("execute positioned " + chest.getX() + " 100 " + chest.getZ()
				+ " run loot give @p loot minecraft:chests/shipwreck_map");
		context.waitFor(client -> client.player.getMainHandItem().getItem() == Items.FILLED_MAP);
		String expected = "Treasure: X " + chest.getX() + ", Z " + chest.getZ();
		context.runOnClient(client -> assertTooltip(client, client.player.getMainHandItem(), expected));
		assertHud(context, "treasure-hud", true);
		context.getInput().pressKey(GLFW.GLFW_KEY_F1);
		context.waitTick();
		assertHud(context, "hidden-hud", false);
		context.getInput().pressKey(GLFW.GLFW_KEY_F1);

		server.runOnServer(game -> {
			var player = game.getPlayerList().getPlayers().getFirst();
			player.setItemInHand(InteractionHand.OFF_HAND, player.getMainHandItem());
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MAP));
		});
		context.waitFor(client -> client.player.getOffhandItem().getItem() == Items.FILLED_MAP);
		context.getInput().pressKey(GLFW.GLFW_KEY_K);
		context.waitFor(client -> expected.equals(clipboard));
		assertHud(context, "offhand-copy", true);
		context.runOnClient(client -> {
			KeyMapping mapping = KeyMapping.get("key.treasurecoords.copy");
			if (mapping == null || !List.of(client.options.keyMappings).contains(mapping)) {
				throw new AssertionError("Copy key is missing from the controls key bindings");
			}
		});
		clipboard = null;
		context.getInput().pressKey(GLFW.GLFW_KEY_T);
		context.waitFor(client -> client.gui.screen() instanceof ChatScreen);
		context.getInput().pressKey(GLFW.GLFW_KEY_K);
		context.getInput().typeChars("k");
		context.waitTick();
		context.runOnClient(client -> {
			if (clipboard != null) {
				throw new AssertionError("Copy key fired while chat was open");
			}
		});
		context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		context.waitFor(client -> client.gui.screen() == null);
		context.runOnClient(client -> {
			var connection = client.getConnection();
			connection.sendCommand("treasurecoords tooltip");
			connection.sendCommand("treasurecoords hud");
			connection.sendCommand("treasurecoords copy");
			connection.sendCommand("treasurecoords status");
			var saved = TreasureConfig.load();
			if (saved.tooltip || saved.hud || saved.copyKey || tooltip(client, client.player.getOffhandItem()).contains(expected)) {
				throw new AssertionError("Client commands failed to disable and persist the three settings");
			}
			clipboard = null;
		});
		context.getInput().pressKey(GLFW.GLFW_KEY_K);
		context.waitTick();
		assertHud(context, "disabled-hud", false);
		context.runOnClient(client -> {
			if (clipboard != null) {
				throw new AssertionError("Disabled copy key changed clipboard");
			}
			client.getConnection().sendCommand("treasurecoords tooltip");
			client.getConnection().sendCommand("treasurecoords hud");
			client.getConnection().sendCommand("treasurecoords copy");
		});
	}

	private static void assertHud(ClientGameTestContext context, String name, boolean visible) {
		// Count gold text in the upper left, independent of the terrain and player spawn.
		var path = context.takeScreenshot(name);
		try {
			var image = ImageIO.read(path.toFile());
			int gold = 0;
			for (int y = 0; y < image.getHeight() / 8; y++) {
				for (int x = 0; x < image.getWidth() / 2; x++) {
					if (image.getRGB(x, y) == 0xFFFFAA00) {
						gold++;
					}
				}
			}
			if ((gold > 50) != visible) {
				throw new AssertionError("Unexpected HUD visibility in " + path);
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static void testCenters(ClientGameTestContext context, TestSingleplayerContext world) {
		var server = world.getServer();
		server.runCommand("clear @p");
		server.runCommand("tp @p -142 120 22");
		context.waitFor(client -> client.player.getBlockX() == -142 && client.player.getOffhandItem().isEmpty());
		context.getInput().pressKey(GLFW.GLFW_KEY_K);
		context.waitTick();
		context.runOnClient(client -> {
			if (clipboard != null) {
				throw new AssertionError("Copied coordinates without a map");
			}
		});
		for (byte scale = 0; scale <= MapItemSavedData.MAX_SCALE; scale++) {
			byte zoom = scale;
			String expected = server.computeOnServer(game -> {
				var player = game.getPlayerList().getPlayers().getFirst();
				var stack = MapItem.create(player.level(), -142, 22, zoom, true, false);
				player.getInventory().setItem(zoom, stack);
				var data = player.level().getMapData(stack.get(DataComponents.MAP_ID));
				return "Map Center: X " + data.centerX + ", Z " + data.centerZ;
			});
			context.waitFor(client -> tooltip(client, client.player.getInventory().getItem(zoom)).contains(expected));
		}
		context.runOnClient(client -> {
			var stack = client.player.getMainHandItem();
			var id = stack.get(DataComponents.MAP_ID);
			var data = client.level.getMapData(id);
			data.addClientSideDecorations(List.of());
			assertTooltip(client, stack, "Map Center: X -128, Z 0");
			var shared = MapItemSavedData.createForClient((byte) 0, false, client.level.dimension());
			client.level.overrideMapData(id, shared);
			var other = new MapDecoration(MapDecorationTypes.PLAYER, (byte) 120, (byte) 120, (byte) 0, Optional.empty());
			updateMarkers(client, stack, List.of(other));
			assertNoCenter(client, stack);
			var own = new MapDecoration(MapDecorationTypes.PLAYER, (byte) -26, (byte) 45, (byte) 0, Optional.empty());
			var clamped = new MapDecoration(MapDecorationTypes.PLAYER_OFF_MAP, (byte) 127, (byte) 0, (byte) 0, Optional.empty());
			updateMarkers(client, stack, List.of(own, clamped));
			assertNoCenter(client, stack);
			updateMarkers(client, stack, List.of(other, own));
			assertTooltip(client, stack, "Map Center: X -128, Z 0");
		});
	}

	private static void updateMarkers(Minecraft client, ItemStack stack, List<MapDecoration> markers) {
		var id = stack.get(DataComponents.MAP_ID);
		client.getConnection().handleMapItemData(new ClientboundMapItemDataPacket(id, (byte) 0, false, markers, null));
	}

	private static void testUnseenMap(ClientGameTestContext context, TestSingleplayerContext world) {
		var server = world.getServer();
		server.runOnServer(game -> {
			var player = game.getPlayerList().getPlayers().getFirst();
			player.getInventory().setItem(12, MapItem.create(player.level(), -142, 22, (byte) 0, true, false));
		});
		context.waitFor(client -> hasMarker(client, 12, true));
		// Move by exactly one map width before this map's first tooltip is requested.
		server.runCommand("tp @p -14 120 22");
		context.waitFor(client -> client.player.getBlockX() == -14 && hasMarker(client, 12, false));
		context.runOnClient(client -> assertTooltip(client, client.player.getInventory().getItem(12), "Map Center: X -128, Z 0"));
	}

	private static boolean hasMarker(Minecraft client, int slot, boolean inside) {
		var id = client.player.getInventory().getItem(slot).get(DataComponents.MAP_ID);
		var data = id == null ? null : client.level.getMapData(id);
		if (data != null) {
			for (var marker : data.getDecorations()) {
				if (marker.type() == (inside ? MapDecorationTypes.PLAYER : MapDecorationTypes.PLAYER_OFF_MAP)) {
					return true;
				}
			}
		}
		return false;
	}

	private static void testInvalidConfig() {
		var path = FabricLoader.getInstance().getConfigDir().resolve("treasurecoords.json");
		String invalid = "{\"hud\":\"invalid\"}";
		try {
			String saved = Files.readString(path);
			try {
				Files.writeString(path, invalid);
				var defaults = TreasureConfig.load();
				if (!defaults.hud || defaults.save() || !Files.readString(path).equals(invalid)) {
					throw new AssertionError("Invalid configuration was used or overwritten");
				}
			} finally {
				Files.writeString(path, saved);
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static void assertNoCenter(Minecraft client, ItemStack stack) {
		var lines = tooltip(client, stack);
		if (lines.stream().anyMatch(line -> line.startsWith("Map Center:"))) {
			throw new AssertionError("Unexpected map center in " + lines);
		}
	}

	private static void assertTooltip(Minecraft client, ItemStack stack, String expected) {
		var lines = tooltip(client, stack);
		if (!lines.contains(expected)) {
			throw new AssertionError("Expected " + expected + " in " + lines);
		}
	}

	private static List<String> tooltip(Minecraft client, ItemStack stack) {
		return stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL)
				.stream().map(Component::getString).toList();
	}
}
