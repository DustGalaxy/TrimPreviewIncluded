package com.trimpreviewincluded.core;

/**
 * Target entity model displayed in the smithing preview viewport.
 */
public enum PreviewModelType {
	ARMOR_STAND("trim_preview_included.preview.model.armor_stand"),
	PLAYER("trim_preview_included.preview.model.player");

	private final String translationKey;

	PreviewModelType(String translationKey) {
		this.translationKey = translationKey;
	}

	public String translationKey() {
		return this.translationKey;
	}

	public PreviewModelType next() {
		PreviewModelType[] values = values();
		return values[(this.ordinal() + 1) % values.length];
	}
}
