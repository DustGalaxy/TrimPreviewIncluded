package com.trimpreviewincluded.core;

/**
 * Pure metadata representing a TrimPattern registered in world registries.
 */
public record TrimPatternEntry(
	String id,
	String namespace,
	String path,
	String displayName,
	String templateItemId
) {
	public boolean isVanilla() {
		return "minecraft".equals(this.namespace);
	}
}
