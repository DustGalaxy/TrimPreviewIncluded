package com.trimpreviewincluded.core;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Pure filtering, sorting, and template identifier inference for trim patterns and materials.
 */
public final class TrimCatalogLogic {
	private TrimCatalogLogic() {
	}

	/**
	 * Filters and orders trim patterns according to search query, inventory availability,
	 * and favorites. Favorites are kept in their relative position unless onlyFavorites is set,
	 * or sorted before non-favorites when sortFavoritesFirst is true.
	 */
	public static List<TrimPatternEntry> filterPatterns(
		List<TrimPatternEntry> patterns,
		TrimFilterCriteria criteria,
		Set<String> availableTemplateItemIds,
		Set<String> favoritePatternIds,
		boolean sortFavoritesFirst
	) {
		String query = criteria.searchQuery() == null
			? ""
			: criteria.searchQuery().trim().toLowerCase(Locale.ROOT);

		Comparator<TrimPatternEntry> comparator = Comparator
			.<TrimPatternEntry, Boolean>comparing(p -> sortFavoritesFirst && favoritePatternIds.contains(p.id()))
			.reversed()
			.thenComparing(TrimPatternEntry::isVanilla, Comparator.reverseOrder())
			.thenComparing(TrimPatternEntry::displayName, String.CASE_INSENSITIVE_ORDER)
			.thenComparing(TrimPatternEntry::id);

		return patterns.stream()
			.filter(entry -> !criteria.onlyFavorites() || favoritePatternIds.contains(entry.id()))
			.filter(entry -> !criteria.onlyInInventory() || (entry.templateItemId() != null && availableTemplateItemIds.contains(entry.templateItemId())))
			.filter(entry -> matchesQuery(entry.displayName(), entry.id(), entry.path(), query))
			.sorted(comparator)
			.toList();
	}

	/**
	 * Filters trim materials when inventory-only mode or search is used.
	 * Note: materials always remain sorted vanilla-first then by display name for visual consistency.
	 */
	public static List<TrimMaterialEntry> sortMaterials(List<TrimMaterialEntry> materials) {
		return materials.stream()
			.sorted(Comparator
				.comparing(TrimMaterialEntry::isVanilla, Comparator.reverseOrder())
				.thenComparing(TrimMaterialEntry::displayName, String.CASE_INSENSITIVE_ORDER)
				.thenComparing(TrimMaterialEntry::id))
			.toList();
	}

	public static boolean matchesQuery(String displayName, String id, String path, String normalizedQuery) {
		if (normalizedQuery == null || normalizedQuery.isEmpty()) {
			return true;
		}
		if (displayName != null && displayName.toLowerCase(Locale.ROOT).contains(normalizedQuery)) {
			return true;
		}
		if (id != null && id.toLowerCase(Locale.ROOT).contains(normalizedQuery)) {
			return true;
		}
		return path != null && path.toLowerCase(Locale.ROOT).contains(normalizedQuery);
	}

	/**
	 * Infers candidate item IDs for a TrimPattern when recipe-book resolution is unavailable
	 * (for example, before the player unlocks the smithing recipe on a server).
	 */
	public static List<String> candidateTemplateItemIds(String namespace, String path) {
		return List.of(
			namespace + ":" + path + "_armor_trim_smithing_template",
			namespace + ":" + path + "_trim_smithing_template",
			namespace + ":" + path + "_smithing_template"
		);
	}
}
