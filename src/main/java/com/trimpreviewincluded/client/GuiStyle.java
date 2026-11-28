package com.trimpreviewincluded.client;

import com.trimpreviewincluded.client.ui.slate.SlateTheme;
import com.trimpreviewincluded.config.UiTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.world.item.ItemStack;

/**
 * Shared themed panel, button, slot, and item rendering helpers aligned with the unified INCLUDED UI.
 */
public final class GuiStyle {
	private GuiStyle() {
	}

	public static void drawThemedPanel(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
		SlateTheme.drawPanel(graphics, x, y, w, h);
		if (SlateTheme.currentTheme() == UiTheme.CLASSIC_MC && w > 4 && h > 4) {
			// Subtle top-left classic highlight inside the outer border so it harmonizes with vanilla containers.
			graphics.fill(x + 1, y + 2, x + w - 2, y + 3, 0x99FFFFFF);
			graphics.fill(x + 1, y + 2, x + 2, y + h - 2, 0x99FFFFFF);
		}
	}

	public static void drawThemedButton(
		GuiGraphicsExtractor graphics,
		int x,
		int y,
		int w,
		int h,
		boolean enabled,
		boolean active,
		boolean hovered,
		boolean primaryAccent
	) {
		int bg;
		int border;
		if (!enabled) {
			bg = SlateTheme.INPUT_BG;
			border = SlateTheme.BORDER_SUBTLE;
		} else if (primaryAccent) {
			bg = hovered ? SlateTheme.ACCENT_FILL_HOVER : SlateTheme.ACCENT_FILL;
			border = hovered ? SlateTheme.ACCENT_CYAN : SlateTheme.ACCENT_BLUE;
		} else if (active) {
			bg = hovered ? SlateTheme.SURFACE_HOVER : SlateTheme.SURFACE_ACTIVE;
			border = SlateTheme.ACCENT_CYAN;
		} else {
			bg = hovered ? SlateTheme.SURFACE_HOVER : SlateTheme.SURFACE_BG;
			border = hovered ? SlateTheme.BORDER_HOVER : SlateTheme.BORDER_SUBTLE;
		}

		SlateTheme.drawCard(graphics, x, y, w, h, bg, border);
		if (enabled && active && !primaryAccent && w > 22 && h >= 10) {
			graphics.fill(x + 1, y + 3, x + 3, y + h - 3, SlateTheme.ACCENT_CYAN);
		}
	}

	public static void drawThemedSlot(
		GuiGraphicsExtractor graphics,
		int x,
		int y,
		int size,
		boolean selected,
		boolean subtleHighlight,
		boolean hidden,
		boolean hovered
	) {
		int border;
		if (selected) {
			border = SlateTheme.ACCENT_CYAN;
		} else if (subtleHighlight) {
			border = SlateTheme.ACCENT_BLUE;
		} else if (hovered) {
			border = SlateTheme.BORDER_HOVER;
		} else {
			border = SlateTheme.BORDER_SUBTLE;
		}

		SlateTheme.drawCard(graphics, x, y, size, size, SlateTheme.INPUT_BG, border);
		if (hidden) {
			graphics.fill(x + 1, y + 1, x + size - 1, y + size - 1, 0x55DC2626);
		}
		if (hovered) {
			int hoverOverlay = SlateTheme.currentTheme().isLight() ? 0x22000000 : 0x28FFFFFF;
			graphics.fill(x + 1, y + 1, x + size - 1, y + size - 1, hoverOverlay);
		}
	}

	public static void drawScaledItem(GuiGraphicsExtractor graphics, ItemStack stack, float x, float y, float targetSize) {
		if (stack.isEmpty()) {
			return;
		}
		float scale = targetSize / 16.0f;
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale, scale);
		graphics.item(stack, 0, 0);
		graphics.pose().popMatrix();
	}

	public static void drawPlayerOrFallbackHead(GuiGraphicsExtractor graphics, Minecraft minecraft, int x, int y) {
		if (minecraft.player != null) {
			PlayerFaceExtractor.extractRenderState(graphics, minecraft.player.getSkin(), x, y, 8);
			return;
		}
		graphics.fill(x, y, x + 8, y + 8, 0xFFD9A077);
		graphics.fill(x, y, x + 8, y + 2, 0xFF4A2E1B);
		graphics.fill(x + 1, y + 4, x + 3, y + 5, 0xFF382850);
		graphics.fill(x + 5, y + 4, x + 7, y + 5, 0xFF382850);
	}
}
