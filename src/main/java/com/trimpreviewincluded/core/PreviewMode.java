package com.trimpreviewincluded.core;

/**
 * Determines whether the preview renders only the item from the smithing slot or a full armor set.
 */
public enum PreviewMode {
	SLOT_ITEM("trim_preview_included.preview.mode.slot_item"),
	FULL_SET("trim_preview_included.preview.mode.full_set");

	private final String translationKey;

	PreviewMode(String translationKey) {
		this.translationKey = translationKey;
	}

	public String translationKey() {
		return this.translationKey;
	}

	public PreviewMode next() {
		PreviewMode[] values = values();
		return values[(this.ordinal() + 1) % values.length];
	}
}
