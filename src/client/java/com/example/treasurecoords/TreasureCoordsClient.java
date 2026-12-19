package com.example.treasurecoords;

import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

public final class TreasureCoordsClient implements ClientModInitializer {
	private static final int HUD_COLOR = 0xFFFFAA00;
	private final MapLocations locations = new MapLocations();
	private final TreasureConfig config = TreasureConfig.load();
	private @Nullable String hudText;
	private Component hudLine = Component.empty();

	@Override
	public void onInitializeClient() {
		ItemTooltipCallback.EVENT.register((stack, tooltipContext, tooltipFlag, lines) -> {
			if (!config.tooltip || stack.getItem() != Items.FILLED_MAP) {
				return;
			}
			TooltipDisplay display = stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
			if (display.hideTooltip()) {
				return;
			}
			String text = locations.find(stack, Minecraft.getInstance());
			if (text != null) {
				lines.add(message(text));
			}
		});

		KeyMapping copyKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.treasurecoords.copy", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, KeyMapping.Category.MISC));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.gui.screen() != null) {
				// Drop any queued clicks while chat or another screen is open.
				while (copyKey.consumeClick()) {
				}
				return;
			}
			boolean copy = false;
			while (copyKey.consumeClick()) {
				copy = config.copyKey;
			}
			if (copy && client.player != null) {
				copyHeldMap(client, client.player);
			}
		});

		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("treasurecoords", "hud"), (graphics, deltaTracker) -> {
			Minecraft client = Minecraft.getInstance();
			if (!config.hud || client.player == null || client.gui.hud.isHidden()) {
				return;
			}
			String text = heldLocation(client, client.player);
			if (text != null) {
				// Component caches the visual ordering until the language changes.
				if (!text.equals(hudText)) {
					hudText = text;
					hudLine = Component.literal(text);
				}
				graphics.text(client.font, hudLine, 8, 8, HUD_COLOR, true);
			}
		});

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> dispatcher.register(
				ClientCommands.literal("treasurecoords")
						.then(ClientCommands.literal("tooltip").executes(context -> {
							config.tooltip = !config.tooltip;
							return toggled(context.getSource(), "Tooltip", config.tooltip);
						}))
						.then(ClientCommands.literal("hud").executes(context -> {
							config.hud = !config.hud;
							return toggled(context.getSource(), "HUD", config.hud);
						}))
						.then(ClientCommands.literal("copy").executes(context -> {
							config.copyKey = !config.copyKey;
							return toggled(context.getSource(), "Copy key", config.copyKey);
						}))
						.then(ClientCommands.literal("status").executes(context -> {
							context.getSource().sendFeedback(message("tooltip=" + onOff(config.tooltip)
									+ ", hud=" + onOff(config.hud) + ", copy=" + onOff(config.copyKey)));
							return 1;
						}))));
	}

	private @Nullable String heldLocation(Minecraft client, LocalPlayer player) {
		String main = locations.find(player.getMainHandItem(), client);
		return main != null ? main : locations.find(player.getOffhandItem(), client);
	}

	private void copyHeldMap(Minecraft client, LocalPlayer player) {
		String text = heldLocation(client, player);
		if (text != null) {
			client.keyboardHandler.setClipboard(text);
			player.sendOverlayMessage(Component.literal("Copied: " + text).withStyle(ChatFormatting.GREEN));
		} else {
			boolean filled = player.getMainHandItem().getItem() == Items.FILLED_MAP
					|| player.getOffhandItem().getItem() == Items.FILLED_MAP;
			if (!filled) {
				player.sendOverlayMessage(Component.literal("Hold a filled map in either hand").withStyle(ChatFormatting.RED));
			} else if (!isNetherOrEnd(client)) {
				// Maps do not track the Nether or End; stay silent there instead of reporting unavailable coordinates.
				player.sendOverlayMessage(Component.literal("Map coordinates unavailable").withStyle(ChatFormatting.RED));
			}
		}
	}

	private static boolean isNetherOrEnd(Minecraft client) {
		if (client.level == null) {
			return false;
		}
		var dimension = client.level.dimension();
		return dimension == Level.NETHER || dimension == Level.END;
	}

	private int toggled(FabricClientCommandSource source, String label, boolean enabled) {
		source.sendFeedback(message(label + ": " + onOff(enabled)));
		if (!config.save()) {
			source.sendError(Component.literal("Change applies to this session only. Check config/treasurecoords.json."));
		}
		return 1;
	}

	private static Component message(String text) {
		return Component.literal(text).withStyle(ChatFormatting.GOLD);
	}

	private static String onOff(boolean value) {
		return value ? "ON" : "OFF";
	}
}
