package com.trimpreviewincluded.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handles loading and saving {@link ModConfig} to JSON on disk.
 */
public final class ConfigManager {
	public static final String CONFIG_FILE_NAME = "trim_preview_included.json";
	private static final Logger LOGGER = LoggerFactory.getLogger("trim_preview_included");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Path configPath;
	private ModConfig config;

	public ConfigManager(Path configPath) {
		this.configPath = configPath;
		this.config = new ModConfig();
	}

	public static ConfigManager createDefault() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve(CONFIG_FILE_NAME);
		ConfigManager manager = new ConfigManager(path);
		manager.load();
		return manager;
	}

	public ModConfig config() {
		return this.config;
	}

	public void load() {
		if (!Files.exists(this.configPath)) {
			this.config = new ModConfig();
			this.config.sanitize();
			save();
			return;
		}

		try (Reader reader = Files.newBufferedReader(this.configPath, StandardCharsets.UTF_8)) {
			ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
			this.config = loaded != null ? loaded : new ModConfig();
			this.config.sanitize();
		} catch (IOException | JsonParseException ex) {
			LOGGER.warn("Failed to read config at {}, falling back to defaults", this.configPath, ex);
			this.config = new ModConfig();
			this.config.sanitize();
		}
	}

	public void save() {
		this.config.sanitize();
		try {
			Path parent = this.configPath.getParent();
			if (parent != null) {
				Files.createDirectories(parent);
			}
			try (Writer writer = Files.newBufferedWriter(this.configPath, StandardCharsets.UTF_8)) {
				GSON.toJson(this.config, writer);
			}
		} catch (IOException ex) {
			LOGGER.warn("Failed to save config at {}", this.configPath, ex);
		}
	}
}
