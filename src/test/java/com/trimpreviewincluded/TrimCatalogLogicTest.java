package com.trimpreviewincluded;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.trimpreviewincluded.core.TrimCatalogLogic;
import com.trimpreviewincluded.core.TrimFilterCriteria;
import com.trimpreviewincluded.core.TrimPatternEntry;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TrimCatalogLogicTest {
	private static final List<TrimPatternEntry> SAMPLE = List.of(
		new TrimPatternEntry("minecraft:sentry", "minecraft", "sentry", "Sentry Armor Trim", "minecraft:sentry_armor_trim_smithing_template"),
		new TrimPatternEntry("minecraft:silence", "minecraft", "silence", "Silence Armor Trim", "minecraft:silence_armor_trim_smithing_template"),
		new TrimPatternEntry("custompack:aurora", "custompack", "aurora", "Аврора", "custompack:aurora_armor_trim_smithing_template")
	);

	@Test
	void filtersByQueryAcrossDisplayNameAndIdentifier() {
		List<TrimPatternEntry> byName = TrimCatalogLogic.filterPatterns(
			SAMPLE,
			new TrimFilterCriteria("sil", false, false),
			Set.of(),
			Set.of(),
			false
		);
		assertEquals(List.of("minecraft:silence"), byName.stream().map(TrimPatternEntry::id).toList());

		List<TrimPatternEntry> byModId = TrimCatalogLogic.filterPatterns(
			SAMPLE,
			new TrimFilterCriteria("custompack", false, false),
			Set.of(),
			Set.of(),
			false
		);
		assertEquals(List.of("custompack:aurora"), byModId.stream().map(TrimPatternEntry::id).toList());

		List<TrimPatternEntry> byCyrillic = TrimCatalogLogic.filterPatterns(
			SAMPLE,
			new TrimFilterCriteria("авр", false, false),
			Set.of(),
			Set.of(),
			false
		);
		assertEquals(List.of("custompack:aurora"), byCyrillic.stream().map(TrimPatternEntry::id).toList());
	}

	@Test
	void filtersByInventoryAvailabilityAndFavoritesWithFavoritesFirst() {
		Set<String> availableTemplates = Set.of(
			"minecraft:sentry_armor_trim_smithing_template",
			"custompack:aurora_armor_trim_smithing_template"
		);
		Set<String> favorites = Set.of("custompack:aurora");

		List<TrimPatternEntry> invOnly = TrimCatalogLogic.filterPatterns(
			SAMPLE,
			new TrimFilterCriteria("", true, false),
			availableTemplates,
			favorites,
			true
		);
		assertEquals(List.of("custompack:aurora", "minecraft:sentry"), invOnly.stream().map(TrimPatternEntry::id).toList());

		List<TrimPatternEntry> favOnly = TrimCatalogLogic.filterPatterns(
			SAMPLE,
			new TrimFilterCriteria("", false, true),
			availableTemplates,
			favorites,
			true
		);
		assertEquals(List.of("custompack:aurora"), favOnly.stream().map(TrimPatternEntry::id).toList());
	}

	@Test
	void generatesCandidateTemplateIdsForVanillaAndDatapacks() {
		List<String> candidates = TrimCatalogLogic.candidateTemplateItemIds("modid", "warden_crest");
		assertTrue(candidates.contains("modid:warden_crest_armor_trim_smithing_template"));
		assertTrue(candidates.contains("modid:warden_crest_trim_smithing_template"));
	}
}
