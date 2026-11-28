package com.trimpreviewincluded;

import com.trimpreviewincluded.client.ui.slate.SlateTheme;
import com.trimpreviewincluded.config.ConfigManager;
import com.trimpreviewincluded.config.UiTheme;
import net.fabricmc.api.ClientModInitializer;

/**
 * Client entrypoint for Trim Preview Included.
 */
public final class TrimPreviewClientMod implements ClientModInitializer {
	public static final String MOD_ID = "trim_preview_included";
	private static ConfigManager configManager;

	@Override
	public void onInitializeClient() {
		configManager = ConfigManager.createDefault();
		SlateTheme.apply(configManager.config().uiTheme);
	}

	public static ConfigManager configManager() {
		if (configManager == null) {
			configManager = ConfigManager.createDefault();
		}
		return configManager;
	}

	public static void applyAndSaveTheme(UiTheme theme) {
		SlateTheme.apply(theme);
		configManager().config().uiTheme = theme;
		configManager().save();
	}
}
