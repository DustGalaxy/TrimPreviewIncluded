package com.trimpreviewincluded.core;

/**
 * Pure metadata representing a TrimMaterial registered in world registries.
 */
public record TrimMaterialEntry(
	String id,
	String namespace,
	String path,
	String displayName,
	int colorRgb,
	String materialItemId
) {
	public boolean isVanilla() {
		return "minecraft".equals(this.namespace);
	}
}
