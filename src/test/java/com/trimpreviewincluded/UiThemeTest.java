package com.trimpreviewincluded;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.trimpreviewincluded.client.ui.slate.SlateTheme;
import com.trimpreviewincluded.config.UiTheme;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class UiThemeTest {
	@Test
	void allThemesHaveUniqueIdsAndCycleCleanly() {
		Set<String> ids = new HashSet<>();
		UiTheme[] values = UiTheme.values();
		assertEquals(7, values.length);
		for (int i = 0; i < values.length; i++) {
			UiTheme theme = values[i];
			assertFalse(theme.id().isBlank());
			assertTrue(ids.add(theme.id()), "Duplicate theme id: " + theme.id());
			assertEquals(theme, UiTheme.fromId(theme.id()));
			assertEquals(theme, UiTheme.fromId("  " + theme.id().toUpperCase() + "  "));
			assertEquals("trim_preview_included.theme." + theme.id(), theme.translationKey());
			assertEquals(values[(i + 1) % values.length], theme.next());
		}
		assertEquals(UiTheme.DARK_SLATE, UiTheme.fromId(null));
		assertEquals(UiTheme.DARK_SLATE, UiTheme.fromId("unknown"));
	}

	@Test
	void slateThemeAppliesLightAndDarkPolarityCorrectly() {
		try {
			for (UiTheme theme : UiTheme.values()) {
				SlateTheme.apply(theme);
				assertEquals(theme, SlateTheme.currentTheme());
				assertEquals(theme.panelBg(), SlateTheme.PANEL_BG);
				assertEquals(theme.surfaceBg(), SlateTheme.SURFACE_BG);
				assertEquals(theme.inputBg(), SlateTheme.INPUT_BG);
				assertEquals(theme.textPrimary(), SlateTheme.TEXT_PRIMARY);
				assertEquals(theme.textOnAccent(), SlateTheme.TEXT_ON_ACCENT);
				assertEquals(theme.dropdownShadow(), SlateTheme.DROPDOWN_SHADOW);
				assertEquals(!theme.isLight(), SlateTheme.TEXT_SHADOW);
			}
			assertTrue(UiTheme.LIGHT_PAPER.isLight());
			assertTrue(UiTheme.CLASSIC_MC.isLight());
			assertEquals(0x45000000, UiTheme.CLASSIC_MC.dropdownShadow());
			assertFalse(UiTheme.DARK_SLATE.isLight());
			assertEquals(0x90000000, UiTheme.DARK_SLATE.dropdownShadow());
		} finally {
			SlateTheme.apply(UiTheme.DARK_SLATE);
		}
	}
}
