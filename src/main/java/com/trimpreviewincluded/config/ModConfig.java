package com.trimpreviewincluded.config;

import com.trimpreviewincluded.core.ArmorSetMaterial;
import com.trimpreviewincluded.core.PreviewMode;
import com.trimpreviewincluded.core.PreviewModelType;
import com.trimpreviewincluded.core.SavedArmorPreset;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Persistent user preferences stored in {@code config/trim_preview_included.json}.
 */
public final class ModConfig {
	public PreviewModelType modelType = PreviewModelType.ARMOR_STAND;
	public PreviewMode previewMode = PreviewMode.SLOT_ITEM;
	public ArmorSetMaterial armorSetMaterial = ArmorSetMaterial.NETHERITE;
	public boolean showWornArmor = true;
	public boolean panelCollapsed = false;
	public UiTheme uiTheme = UiTheme.DARK_SLATE;
	public Set<String> favoritePatterns = new LinkedHashSet<>();
	public List<SavedArmorPreset> favoriteArmorPresets = new ArrayList<>();

	public void sanitize() {
		if (this.modelType == null) {
			this.modelType = PreviewModelType.ARMOR_STAND;
		}
		if (this.previewMode == null) {
			this.previewMode = PreviewMode.SLOT_ITEM;
		}
		if (this.armorSetMaterial == null) {
			this.armorSetMaterial = ArmorSetMaterial.NETHERITE;
		}
		if (this.uiTheme == null) {
			this.uiTheme = UiTheme.DARK_SLATE;
		}
		if (this.favoritePatterns == null) {
			this.favoritePatterns = new LinkedHashSet<>();
		} else {
			this.favoritePatterns.removeIf(s -> s == null || s.isBlank());
		}
		if (this.favoriteArmorPresets == null) {
			this.favoriteArmorPresets = new ArrayList<>();
		} else {
			this.favoriteArmorPresets.removeIf(p -> p == null);
			this.favoriteArmorPresets.forEach(SavedArmorPreset::sanitize);
		}
	}
}
