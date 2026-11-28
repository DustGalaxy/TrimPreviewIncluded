package com.trimpreviewincluded.core;

/**
 * Pure filter parameters for narrowing visible trim patterns.
 */
public record TrimFilterCriteria(
	String searchQuery,
	boolean onlyInInventory,
	boolean onlyFavorites
) {
	public static final TrimFilterCriteria NONE = new TrimFilterCriteria("", false, false);
}
