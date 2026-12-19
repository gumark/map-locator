package com.example.treasurecoords;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;

import net.fabricmc.loader.api.FabricLoader;

final class TreasureConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger("treasurecoords");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().setStrictness(Strictness.STRICT).create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("treasurecoords.json");

	boolean tooltip = true;
	boolean hud = true;
	boolean copyKey = true;
	private transient boolean writable = true;

	static TreasureConfig load() {
		try {
			JsonObject json = GSON.fromJson(Files.readString(PATH), JsonObject.class);
			if (json == null) {
				throw new JsonParseException("Expected a JSON object");
			}
			TreasureConfig config = new TreasureConfig();
			config.tooltip = readToggle(json, "tooltip");
			config.hud = readToggle(json, "hud");
			config.copyKey = readToggle(json, "copyKey");
			return config;
		} catch (NoSuchFileException e) {
			TreasureConfig config = new TreasureConfig();
			config.save();
			return config;
		} catch (IOException | JsonParseException e) {
			LOGGER.warn("Could not read {}. Using defaults and preserving the file.", PATH, e);
			TreasureConfig config = new TreasureConfig();
			config.writable = false;
			return config;
		}
	}

	private static boolean readToggle(JsonObject json, String key) {
		var value = json.get(key);
		if (value == null) {
			return true;
		}
		if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
			throw new JsonParseException("Expected a boolean for " + key);
		}
		return value.getAsBoolean();
	}

	boolean save() {
		if (!writable) {
			return false;
		}
		try {
			Files.createDirectories(PATH.getParent());
			Path temp = Files.createTempFile(PATH.getParent(), "treasurecoords-", ".tmp");
			try {
				Files.writeString(temp, GSON.toJson(this));
				try {
					Files.move(temp, PATH, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
				} catch (AtomicMoveNotSupportedException e) {
					Files.move(temp, PATH, StandardCopyOption.REPLACE_EXISTING);
				}
			} finally {
				Files.deleteIfExists(temp);
			}
			return true;
		} catch (IOException e) {
			LOGGER.warn("Could not write {}", PATH, e);
			return false;
		}
	}
}
