package com.trimpreviewincluded.core;

/**
 * Computes responsive positions for the SmithingScreen, the docked preview toolbar,
 * and the Trim Browser side panel across screen resolutions and GUI scales.
 */
public final class PanelLayoutCalculator {
	public static final int DEFAULT_PANEL_WIDTH = 168;
	public static final int MIN_PANEL_WIDTH = 104;
	public static final int TOOLBAR_GAP = 2;
	public static final int TOOLBAR_WIDTH = 22;
	public static final int TOOLBAR_HEIGHT = 86;
	public static final int PANEL_GAP = 3;
	public static final int SCREEN_MARGIN = 4;

	private PanelLayoutCalculator() {
	}

	public record Layout(
		int smithingLeftPos,
		int smithingTopPos,
		int toolbarX,
		int toolbarY,
		int toolbarWidth,
		int toolbarHeight,
		int panelX,
		int panelY,
		int panelWidth,
		int panelHeight,
		boolean panelVisible
	) {
		public boolean containsToolbarPoint(double x, double y) {
			return x >= this.toolbarX
				&& x < this.toolbarX + this.toolbarWidth
				&& y >= this.toolbarY
				&& y < this.toolbarY + this.toolbarHeight;
		}

		public boolean containsPanelPoint(double x, double y) {
			return this.panelVisible
				&& x >= this.panelX
				&& x < this.panelX + this.panelWidth
				&& y >= this.panelY
				&& y < this.panelY + this.panelHeight;
		}
	}

	public static Layout calculate(
		int screenWidth,
		int screenHeight,
		int imageWidth,
		int imageHeight,
		boolean panelExpanded
	) {
		int centeredLeft = Math.max(0, (screenWidth - imageWidth) / 2);
		int topPos = Math.max(0, (screenHeight - imageHeight) / 2);

		int toolbarSpan = TOOLBAR_GAP + TOOLBAR_WIDTH;

		if (!panelExpanded) {
			int leftPos = centeredLeft;
			if (leftPos + imageWidth + toolbarSpan + SCREEN_MARGIN > screenWidth) {
				leftPos = Math.max(SCREEN_MARGIN, (screenWidth - (imageWidth + toolbarSpan)) / 2);
			}
			int toolbarX = leftPos + imageWidth + TOOLBAR_GAP;
			return new Layout(leftPos, topPos, toolbarX, topPos, TOOLBAR_WIDTH, TOOLBAR_HEIGHT, 0, topPos, 0, imageHeight, false);
		}

		int maxAvailableForPanel = screenWidth - imageWidth - toolbarSpan - PANEL_GAP - SCREEN_MARGIN * 2;
		if (maxAvailableForPanel < MIN_PANEL_WIDTH) {
			int leftPos = centeredLeft;
			if (leftPos + imageWidth + toolbarSpan + SCREEN_MARGIN > screenWidth) {
				leftPos = Math.max(SCREEN_MARGIN, (screenWidth - (imageWidth + toolbarSpan)) / 2);
			}
			int toolbarX = leftPos + imageWidth + TOOLBAR_GAP;
			return new Layout(leftPos, topPos, toolbarX, topPos, TOOLBAR_WIDTH, TOOLBAR_HEIGHT, 0, topPos, 0, imageHeight, false);
		}

		int panelWidth = Math.min(DEFAULT_PANEL_WIDTH, maxAvailableForPanel);
		int rightSideWidth = toolbarSpan + PANEL_GAP + panelWidth;
		int neededRightEdge = centeredLeft + imageWidth + rightSideWidth + SCREEN_MARGIN;

		int smithingLeftPos;
		if (neededRightEdge <= screenWidth) {
			smithingLeftPos = centeredLeft;
		} else {
			int combinedWidth = imageWidth + rightSideWidth;
			smithingLeftPos = Math.max(SCREEN_MARGIN, (screenWidth - combinedWidth) / 2);
		}

		int toolbarX = smithingLeftPos + imageWidth + TOOLBAR_GAP;
		int panelX = toolbarX + TOOLBAR_WIDTH + PANEL_GAP;
		int panelHeight = Math.min(imageHeight, Math.max(100, screenHeight - SCREEN_MARGIN * 2));
		return new Layout(
			smithingLeftPos,
			topPos,
			toolbarX,
			topPos,
			TOOLBAR_WIDTH,
			TOOLBAR_HEIGHT,
			panelX,
			topPos,
			panelWidth,
			panelHeight,
			true
		);
	}
}
