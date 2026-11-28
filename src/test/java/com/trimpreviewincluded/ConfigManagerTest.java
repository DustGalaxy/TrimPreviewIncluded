package com.trimpreviewincluded;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.trimpreviewincluded.config.ConfigManager;
import com.trimpreviewincluded.config.ModConfig;
import com.trimpreviewincluded.config.UiTheme;
import com.trimpreviewincluded.core.ArmorLoadoutState.ArmorSlot;
import com.trimpreviewincluded.core.ArmorSetMaterial;
import com.trimpreviewincluded.core.PreviewMode;
import com.trimpreviewincluded.core.PreviewModelType;
import com.trimpreviewincluded.core.SavedArmorPreset;
import com.trimpreviewincluded.core.SavedArmorPreset.SavedPiece;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigManagerTest {
	@Test
	void roundTripsPreferencesToJson(@TempDir Path tempDir) {
		Path cfgPath = tempDir.resolve("trim_preview_included.json");
		ConfigManager writer = new ConfigManager(cfgPath);
		writer.config().modelType = PreviewModelType.PLAYER;
		writer.config().previewMode = PreviewMode.FULL_SET;
		writer.config().armorSetMaterial = ArmorSetMaterial.COPPER;
		writer.config().showWornArmor = false;
		writer.config().panelCollapsed = true;
		writer.config().uiTheme = UiTheme.CLASSIC_MC;
		writer.config().favoritePatterns.add("minecraft:silence");
		writer.config().favoriteArmorPresets.add(new SavedArmorPreset(
			"preset-1",
			"Helmet: Eye",
			true,
			ArmorSlot.HEAD,
			Map.of(ArmorSlot.HEAD, new SavedPiece(true, ArmorSetMaterial.NETHERITE, "minecraft:eye", "minecraft:gold"))
		));
		writer.save();

		assertTrue(Files.exists(cfgPath));

		ConfigManager reader = new ConfigManager(cfgPath);
		reader.load();
		ModConfig loaded = reader.config();
		assertEquals(PreviewModelType.PLAYER, loaded.modelType);
		assertEquals(PreviewMode.FULL_SET, loaded.previewMode);
		assertEquals(ArmorSetMaterial.COPPER, loaded.armorSetMaterial);
		assertEquals(false, loaded.showWornArmor);
		assertTrue(loaded.panelCollapsed);
		assertEquals(UiTheme.CLASSIC_MC, loaded.uiTheme);
		assertTrue(loaded.favoritePatterns.contains("minecraft:silence"));
		assertEquals(1, loaded.favoriteArmorPresets.size());
		assertEquals("Helmet: Eye", loaded.favoriteArmorPresets.get(0).name);
		assertEquals(ArmorSlot.HEAD, loaded.favoriteArmorPresets.get(0).targetSlot);
	}

	@Test
	void fallsBackToDefaultsOnCorruptJson(@TempDir Path tempDir) throws Exception {
		Path cfgPath = tempDir.resolve("trim_preview_included.json");
		Files.writeString(cfgPath, "{ invalid json !!!");

		ConfigManager manager = new ConfigManager(cfgPath);
		manager.load();
		assertEquals(PreviewModelType.ARMOR_STAND, manager.config().modelType);
		assertEquals(PreviewMode.SLOT_ITEM, manager.config().previewMode);
		assertEquals(ArmorSetMaterial.NETHERITE, manager.config().armorSetMaterial);
		assertEquals(UiTheme.DARK_SLATE, manager.config().uiTheme);
	}

	@Test
	void roundTripsEveryUiTheme(@TempDir Path tempDir) {
		Path cfgPath = tempDir.resolve("themes.json");
		ConfigManager manager = new ConfigManager(cfgPath);
		for (UiTheme theme : UiTheme.values()) {
			manager.config().uiTheme = theme;
			manager.save();
			ConfigManager reloaded = new ConfigManager(cfgPath);
			reloaded.load();
			assertEquals(theme, reloaded.config().uiTheme);
		}
	}
}
