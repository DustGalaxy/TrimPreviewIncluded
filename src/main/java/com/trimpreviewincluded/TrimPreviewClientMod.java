package com.trimpreviewincluded;

import com.trimpreviewincluded.config.ConfigManager;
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
	}

	public static ConfigManager configManager() {
		if (configManager == null) {
			configManager = ConfigManager.createDefault();
		}
		return configManager;
	}
}
