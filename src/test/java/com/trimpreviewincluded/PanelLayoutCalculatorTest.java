package com.trimpreviewincluded;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.trimpreviewincluded.core.PanelLayoutCalculator;
import com.trimpreviewincluded.core.PanelLayoutCalculator.Layout;
import org.junit.jupiter.api.Test;

class PanelLayoutCalculatorTest {
	@Test
	void keepsSmithingCenteredWhenPlentyOfRoomExists() {
		Layout layout = PanelLayoutCalculator.calculate(640, 360, 176, 166, true);
		assertTrue(layout.panelVisible());
		assertEquals((640 - 176) / 2, layout.smithingLeftPos());
		assertEquals(layout.smithingLeftPos() + 176 + PanelLayoutCalculator.TOOLBAR_GAP, layout.toolbarX());
		assertEquals(layout.toolbarX() + PanelLayoutCalculator.TOOLBAR_WIDTH + PanelLayoutCalculator.PANEL_GAP, layout.panelX());
		assertEquals(PanelLayoutCalculator.DEFAULT_PANEL_WIDTH, layout.panelWidth());
	}

	@Test
	void shiftsLeftCleanlyOnModerateWidthsWithoutOverlapping() {
		Layout layout = PanelLayoutCalculator.calculate(360, 240, 176, 166, true);
		assertTrue(layout.panelVisible());
		assertTrue(layout.smithingLeftPos() >= PanelLayoutCalculator.SCREEN_MARGIN);
		assertTrue(layout.toolbarX() >= layout.smithingLeftPos() + 176);
		assertTrue(layout.panelX() >= layout.toolbarX() + layout.toolbarWidth());
		assertTrue(layout.panelX() + layout.panelWidth() <= 360 - PanelLayoutCalculator.SCREEN_MARGIN);
	}

	@Test
	void hidesPanelInsteadOfOverlappingAtExtremeGuiScale() {
		Layout layout = PanelLayoutCalculator.calculate(240, 200, 176, 166, true);
		assertFalse(layout.panelVisible());
		assertEquals((240 - 176) / 2, layout.smithingLeftPos());
		assertTrue(layout.toolbarX() + layout.toolbarWidth() <= 240 - PanelLayoutCalculator.SCREEN_MARGIN);
	}

	@Test
	void collapsedModeCentersVanillaScreenAndKeepsToolbarDocked() {
		Layout layout = PanelLayoutCalculator.calculate(640, 360, 176, 166, false);
		assertFalse(layout.panelVisible());
		assertEquals((640 - 176) / 2, layout.smithingLeftPos());
		assertTrue(layout.containsToolbarPoint(layout.toolbarX() + 4, layout.toolbarY() + 10));
		assertFalse(layout.containsPanelPoint(layout.smithingLeftPos() + 210, layout.smithingTopPos() + 20));
	}
}
