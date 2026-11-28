package com.trimpreviewincluded.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Shared Minecraft-native GUI button, slot, and pixel-art icon rendering helpers.
 */
public final class GuiStyle {
	public static final WidgetSprites BUTTON_SPRITES = new WidgetSprites(
		Identifier.withDefaultNamespace("widget/button"),
		Identifier.withDefaultNamespace("widget/button_disabled"),
		Identifier.withDefaultNamespace("widget/button_highlighted")
	);

	public static final WidgetSprites CROSS_BUTTON_SPRITES = new WidgetSprites(
		Identifier.withDefaultNamespace("widget/cross_button"),
		Identifier.withDefaultNamespace("widget/cross_button_highlighted")
	);

	public static final Identifier SCROLLER_SPRITE = Identifier.withDefaultNamespace("widget/scroller");
	public static final Identifier SCROLLER_BG_SPRITE = Identifier.withDefaultNamespace("widget/scroller_background");

	public static final int TINT_ACTIVE_GREEN = 0xFFB8F5B8;
	public static final int TINT_ACTIVE_GOLD = 0xFFFFE699;
	public static final int TINT_ACTIVE_BLUE = 0xFFB8D8FF;

	private GuiStyle() {
	}

	public static void drawVanillaButton(
		GuiGraphicsExtractor graphics,
		int x,
		int y,
		int w,
		int h,
		boolean enabled,
		boolean active,
		boolean hovered,
		int activeTint
	) {
		Identifier sprite = BUTTON_SPRITES.get(enabled, hovered);
		int tint = enabled && active ? activeTint : -1;
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, w, h, tint);
	}

	public static void drawVanillaPanel(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
		int x1 = x + w;
		int y1 = y + h;

		// Inner gray body (#C6C6C6) matching smithing.png
		graphics.fill(x + 2, y + 2, x1 - 2, y1 - 2, 0xFFC6C6C6);

		// Top & left 2px white highlight (#FFFFFF)
		graphics.fill(x + 2, y + 1, x1 - 3, y + 3, 0xFFFFFFFF);
		graphics.fill(x + 1, y + 2, x + 3, y1 - 3, 0xFFFFFFFF);
		graphics.fill(x + 3, y + 3, x + 4, y + 4, 0xFFFFFFFF);

		// Bottom & right 2px dark shadow (#555555)
		graphics.fill(x + 3, y1 - 3, x1 - 2, y1 - 1, 0xFF555555);
		graphics.fill(x1 - 3, y + 3, x1 - 1, y1 - 2, 0xFF555555);
		graphics.fill(x1 - 4, y1 - 4, x1 - 3, y1 - 3, 0xFF555555);

		// Corner bevel transitions (#C6C6C6) matching smithing.png corners
		graphics.fill(x1 - 3, y + 2, x1 - 2, y + 3, 0xFFC6C6C6);
		graphics.fill(x + 2, y1 - 3, x + 3, y1 - 2, 0xFFC6C6C6);

		// Outer black border with rounded 2px/3px stepped corners
		graphics.fill(x + 2, y, x1 - 3, y + 1, 0xFF000000);         // top edge
		graphics.fill(x + 3, y1 - 1, x1 - 2, y1, 0xFF000000);       // bottom edge
		graphics.fill(x, y + 2, x + 1, y1 - 3, 0xFF000000);         // left edge
		graphics.fill(x1 - 1, y + 3, x1, y1 - 2, 0xFF000000);       // right edge

		// Rounded corner diagonal pixels
		graphics.fill(x + 1, y + 1, x + 2, y + 2, 0xFF000000);      // top-left
		graphics.fill(x1 - 3, y + 1, x1 - 2, y + 2, 0xFF000000);    // top-right step 1
		graphics.fill(x1 - 2, y + 2, x1 - 1, y + 3, 0xFF000000);    // top-right step 2
		graphics.fill(x + 1, y1 - 3, x + 2, y1 - 2, 0xFF000000);    // bottom-left step 1
		graphics.fill(x + 2, y1 - 2, x + 3, y1 - 1, 0xFF000000);    // bottom-left step 2
		graphics.fill(x1 - 2, y1 - 2, x1 - 1, y1 - 1, 0xFF000000);  // bottom-right
	}

	public static void drawVanillaSlot(
		GuiGraphicsExtractor graphics,
		int x,
		int y,
		int size,
		boolean selected,
		boolean subtleHighlight,
		boolean hidden,
		boolean hovered
	) {
		int bg = hidden ? 0xFF5A3636 : 0xFF8B8B8B;
		graphics.fill(x, y, x + size, y + size, bg);
		// Classic recessed inventory slot bevel
		graphics.fill(x, y, x + size - 1, y + 1, 0xFF373737);
		graphics.fill(x, y, x + 1, y + size - 1, 0xFF373737);
		graphics.fill(x + 1, y + size - 1, x + size, y + size, 0xFFFFFFFF);
		graphics.fill(x + size - 1, y + 1, x + size, y + size, 0xFFFFFFFF);

		if (hovered) {
			graphics.fill(x + 1, y + 1, x + size - 1, y + size - 1, 0x44FFFFFF);
		}
		if (selected) {
			graphics.outline(x, y, size, size, 0xFFFFD700);
		} else if (subtleHighlight) {
			graphics.outline(x, y, size, size, 0x88FFD700);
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
		// Fallback Steve-like 8x8 head
		graphics.fill(x, y, x + 8, y + 8, 0xFFD9A077);
		graphics.fill(x, y, x + 8, y + 2, 0xFF4A2E1B);
		graphics.fill(x + 1, y + 4, x + 3, y + 5, 0xFF382850);
		graphics.fill(x + 5, y + 4, x + 7, y + 5, 0xFF382850);
	}

	public static void drawArmorStandIcon(GuiGraphicsExtractor graphics, int x, int y) {
		int wood = 0xFFD2A66E;
		int shade = 0xFF8A653A;
		int base = 0xFFA6A6A6;
		// Head peg
		graphics.fill(x + 3, y, x + 5, y + 2, wood);
		// Shoulders crossbar
		graphics.fill(x + 1, y + 2, x + 7, y + 3, wood);
		graphics.fill(x + 1, y + 3, x + 7, y + 4, shade);
		// Spine
		graphics.fill(x + 3, y + 3, x + 5, y + 6, wood);
		// Legs
		graphics.fill(x + 2, y + 5, x + 3, y + 7, shade);
		graphics.fill(x + 5, y + 5, x + 6, y + 7, shade);
		// Base plate
		graphics.fill(x + 1, y + 7, x + 7, y + 8, base);
	}

	public static void drawPreviewModeIcon(GuiGraphicsExtractor graphics, int x, int y, boolean fullSet, int color) {
		if (!fullSet) {
			// Single centered square
			graphics.outline(x + 1, y + 1, 6, 6, color);
			graphics.fill(x + 2, y + 2, x + 6, y + 6, (color & 0x00FFFFFF) | 0x55000000);
		} else {
			// 2x2 grid representing all 4 armor slots
			graphics.fill(x, y, x + 3, y + 3, color);
			graphics.fill(x + 5, y, x + 8, y + 3, color);
			graphics.fill(x, y + 5, x + 3, y + 8, color);
			graphics.fill(x + 5, y + 5, x + 8, y + 8, color);
		}
	}

	public static void drawResetArrowIcon(GuiGraphicsExtractor graphics, int x, int y, int color) {
		// 8x8 crisp counter-clockwise / circular refresh arrow
		graphics.fill(x + 2, y + 1, x + 6, y + 2, color);
		graphics.fill(x + 1, y + 2, x + 2, y + 6, color);
		graphics.fill(x + 2, y + 6, x + 6, y + 7, color);
		graphics.fill(x + 6, y + 4, x + 7, y + 6, color);
		// Arrow head at top-right
		graphics.fill(x + 5, y, x + 6, y + 3, color);
		graphics.fill(x + 6, y + 1, x + 7, y + 2, color);
	}

	public static void drawChevronIcon(GuiGraphicsExtractor graphics, int x, int y, boolean left, int color) {
		// 5x7 crisp chevron centered inside 8x8 area
		if (left) {
			graphics.fill(x + 4, y + 1, x + 5, y + 6, color);
			graphics.fill(x + 3, y + 2, x + 4, y + 5, color);
			graphics.fill(x + 2, y + 3, x + 3, y + 4, color);
		} else {
			graphics.fill(x + 2, y + 1, x + 3, y + 6, color);
			graphics.fill(x + 3, y + 2, x + 4, y + 5, color);
			graphics.fill(x + 4, y + 3, x + 5, y + 4, color);
		}
	}

	public static void drawVerticalChevronIcon(GuiGraphicsExtractor graphics, int x, int y, boolean up, int color) {
		if (up) {
			graphics.fill(x + 3, y + 2, x + 4, y + 3, color);
			graphics.fill(x + 2, y + 3, x + 5, y + 4, color);
			graphics.fill(x + 1, y + 4, x + 6, y + 5, color);
		} else {
			graphics.fill(x + 1, y + 2, x + 6, y + 3, color);
			graphics.fill(x + 2, y + 3, x + 5, y + 4, color);
			graphics.fill(x + 3, y + 4, x + 4, y + 5, color);
		}
	}

	public static void drawStarIcon(GuiGraphicsExtractor graphics, int x, int y, boolean filled, int color) {
		// 7x7 crisp pixel-art star
		graphics.fill(x + 3, y, x + 4, y + 2, color);
		graphics.fill(x, y + 2, x + 7, y + 3, color);
		if (filled) {
			graphics.fill(x + 1, y + 3, x + 6, y + 4, color);
			graphics.fill(x + 2, y + 4, x + 5, y + 5, color);
		} else {
			graphics.fill(x + 1, y + 3, x + 2, y + 4, color);
			graphics.fill(x + 5, y + 3, x + 6, y + 4, color);
			graphics.fill(x + 2, y + 4, x + 3, y + 5, color);
			graphics.fill(x + 4, y + 4, x + 5, y + 5, color);
		}
		graphics.fill(x + 1, y + 5, x + 3, y + 6, color);
		graphics.fill(x + 4, y + 5, x + 6, y + 6, color);
		graphics.fill(x + 1, y + 6, x + 2, y + 7, color);
		graphics.fill(x + 5, y + 6, x + 6, y + 7, color);
	}

	public static void drawCheckmarkIcon(GuiGraphicsExtractor graphics, int x, int y, int color) {
		// 7x6 crisp checkmark
		graphics.fill(x, y + 3, x + 1, y + 4, color);
		graphics.fill(x + 1, y + 4, x + 2, y + 5, color);
		graphics.fill(x + 2, y + 5, x + 3, y + 6, color);
		graphics.fill(x + 3, y + 4, x + 4, y + 5, color);
		graphics.fill(x + 4, y + 3, x + 5, y + 4, color);
		graphics.fill(x + 5, y + 2, x + 6, y + 3, color);
		graphics.fill(x + 6, y + 1, x + 7, y + 2, color);
	}

	public static void drawCrossIcon(GuiGraphicsExtractor graphics, int x, int y, int color) {
		// 7x7 crisp diagonal cross
		for (int i = 0; i < 7; i++) {
			graphics.fill(x + i, y + i, x + i + 1, y + i + 1, color);
			graphics.fill(x + 6 - i, y + i, x + 7 - i, y + i + 1, color);
		}
	}

	public static void drawPlusIcon(GuiGraphicsExtractor graphics, int x, int y, int color) {
		graphics.fill(x + 3, y + 1, x + 4, y + 6, color);
		graphics.fill(x + 1, y + 3, x + 6, y + 4, color);
	}
}
