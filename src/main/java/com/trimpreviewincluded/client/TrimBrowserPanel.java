package com.trimpreviewincluded.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.trimpreviewincluded.TrimPreviewClientMod;
import com.trimpreviewincluded.client.ui.slate.SlateIcon;
import com.trimpreviewincluded.client.ui.slate.SlateTheme;
import com.trimpreviewincluded.config.UiTheme;
import com.trimpreviewincluded.core.ArmorLoadoutState;
import com.trimpreviewincluded.core.ArmorLoadoutState.ArmorSlot;
import com.trimpreviewincluded.core.ArmorLoadoutState.PieceConfig;
import com.trimpreviewincluded.core.InventorySlotPlanner;
import com.trimpreviewincluded.core.PanelLayoutCalculator;
import com.trimpreviewincluded.core.SavedArmorPreset;
import com.trimpreviewincluded.core.SavedArmorPreset.SavedPiece;
import com.trimpreviewincluded.core.TrimCatalogLogic;
import com.trimpreviewincluded.core.TrimFilterCriteria;
import com.trimpreviewincluded.core.TrimMaterialEntry;
import com.trimpreviewincluded.core.TrimPatternEntry;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.PreeditEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Side panel rendered next to {@code SmithingScreen} allowing browsing, searching,
 * filtering, favoriting, per-piece customization, comparing, theme switching, and applying
 * all registered armor trims via an expandable pattern dropdown and material grid.
 */
public final class TrimBrowserPanel {
	private static final int ROW_HEIGHT = 16;
	private static final int MAX_DROPDOWN_ROWS = 8;
	private static final int MATERIAL_CELL_SIZE = 17;

	private final SmithingScreenController controller;
	private @Nullable EditBox searchBox;
	private String searchQuery = "";
	private boolean onlyInInventory = false;
	private boolean onlyFavorites = false;
	private boolean dropdownOpen = false;
	private boolean savedDropdownOpen = false;
	private boolean themeDropdownOpen = false;
	private int patternScrollOffset = 0;
	private int savedScrollOffset = 0;
	private int materialScrollRow = 0;
	private List<TrimPatternEntry> filteredPatterns = List.of();
	private PanelLayoutCalculator.Layout layout = PanelLayoutCalculator.calculate(0, 0, 176, 166, false);

	// Compare A/B pinned state
	private @Nullable String pinnedPatternId;
	private @Nullable String pinnedMaterialId;

	public TrimBrowserPanel(SmithingScreenController controller) {
		this.controller = controller;
	}

	public EditBox createOrUpdateSearchBox(Font font, PanelLayoutCalculator.Layout newLayout) {
		this.layout = newLayout;
		if (!newLayout.panelVisible()) {
			closeAllDropdowns();
		}
		int boxX = newLayout.panelX() + 20;
		int boxY = newLayout.panelY() + 23;
		int boxWidth = searchInputWidth(newLayout.panelWidth());

		EditBox box = new EditBox(font, boxX, boxY, boxWidth, 10, this.searchBox, Component.translatable("trim_preview_included.panel.search.placeholder"));
		box.setBordered(false);
		box.setMaxLength(64);
		box.setHint(Component.translatable("trim_preview_included.panel.search.placeholder").withStyle(EditBox.SEARCH_HINT_STYLE));
		box.setTextColor(SlateTheme.TEXT_PRIMARY);
		box.setTextColorUneditable(SlateTheme.TEXT_DISABLED);
		box.setTextShadow(SlateTheme.TEXT_SHADOW);
		box.setVisible(newLayout.panelVisible());
		box.active = newLayout.panelVisible();
		box.setResponder(text -> {
			if (!Objects.equals(this.searchQuery, text)) {
				this.searchQuery = text;
				this.patternScrollOffset = 0;
				if (!text.isEmpty() && this.layout.panelVisible()) {
					this.dropdownOpen = true;
					this.savedDropdownOpen = false;
					this.themeDropdownOpen = false;
				}
				updateSearchBoxWidth();
				refreshFilter();
			}
		});
		this.searchBox = box;
		refreshFilter();
		return box;
	}

	public void updateLayout(PanelLayoutCalculator.Layout newLayout) {
		this.layout = newLayout;
		if (!newLayout.panelVisible()) {
			closeAllDropdowns();
		}
		if (this.searchBox != null) {
			this.searchBox.setX(newLayout.panelX() + 20);
			this.searchBox.setY(newLayout.panelY() + 23);
			this.searchBox.setVisible(newLayout.panelVisible());
			this.searchBox.active = newLayout.panelVisible();
			updateSearchBoxWidth();
		}
		refreshFilter();
	}

	private int searchInputWidth(int panelWidth) {
		return Math.max(24, panelWidth - 28 - (this.searchQuery.isEmpty() ? 0 : 14));
	}

	private void updateSearchBoxWidth() {
		if (this.searchBox != null && this.layout.panelVisible()) {
			this.searchBox.setWidth(searchInputWidth(this.layout.panelWidth()));
		}
	}

	public void refreshFilter() {
		RegistryTrimCatalog catalog = this.controller.catalog();
		TrimFilterCriteria criteria = new TrimFilterCriteria(this.searchQuery, this.onlyInInventory, this.onlyFavorites);
		this.filteredPatterns = TrimCatalogLogic.filterPatterns(
			catalog.patterns(),
			criteria,
			this.controller.availableTemplateItemIds(),
			this.controller.favoritePatternIds(),
			true
		);
		int maxScroll = Math.max(0, this.filteredPatterns.size() - visibleDropdownRows());
		this.patternScrollOffset = Mth.clamp(this.patternScrollOffset, 0, maxScroll);
	}

	public void tick() {
		// Reserved for periodic state sync hooks.
	}

	public boolean isPointInside(double mouseX, double mouseY) {
		return this.layout.containsPanelPoint(mouseX, mouseY);
	}

	public boolean isPointInsideDropdownOverlay(double mouseX, double mouseY) {
		if (!this.layout.panelVisible()) {
			return false;
		}
		if (this.themeDropdownOpen) {
			ListBounds popup = themeDropdownPopupBounds();
			if (isHover(mouseX, mouseY, popup.x, popup.y, popup.w, popup.h)) {
				return true;
			}
		}
		if (this.dropdownOpen) {
			ListBounds popup = dropdownPopupBounds();
			if (isHover(mouseX, mouseY, popup.x, popup.y, popup.w, popup.h)) {
				return true;
			}
		}
		if (this.savedDropdownOpen) {
			ListBounds popup = savedDropdownPopupBounds();
			if (isHover(mouseX, mouseY, popup.x, popup.y, popup.w, popup.h)) {
				return true;
			}
		}
		return false;
	}

	public void renderBackground(GuiGraphicsExtractor graphics, Minecraft minecraft, Font font, int mouseX, int mouseY) {
		if (!this.layout.panelVisible()) {
			return;
		}

		int x = this.layout.panelX();
		int y = this.layout.panelY();
		int w = this.layout.panelWidth();
		int h = this.layout.panelHeight();

		GuiStyle.drawThemedPanel(graphics, x, y, w, h);

		if (this.searchBox != null) {
			this.searchBox.setTextColor(SlateTheme.TEXT_PRIMARY);
			this.searchBox.setTextColorUneditable(SlateTheme.TEXT_DISABLED);
			this.searchBox.setTextShadow(SlateTheme.TEXT_SHADOW);
		}

		// Header icon buttons: [🎨] [★] [✓] [↺]
		int btnY = y + 4;
		int resetX = x + w - 20;
		int invX = resetX - 15;
		int favX = invX - 15;
		int themeX = favX - 15;

		// Header title (ellipsized cleanly on narrow panels)
		Component title = Component.translatable("trim_preview_included.panel.title");
		int titleMaxW = Math.max(12, themeX - (x + 6) - 3);
		SlateTheme.drawText(graphics, font, SlateTheme.ellipsize(font, title, titleMaxW), x + 6, y + 7, SlateTheme.TEXT_PRIMARY);

		boolean themeHover = !anyDropdownOpen() && isHover(mouseX, mouseY, themeX, btnY, 14, 14);
		GuiStyle.drawThemedButton(graphics, themeX, btnY, 14, 14, true, this.themeDropdownOpen, themeHover, false);
		SlateIcon.PALETTE_THEME.drawCentered(
			graphics,
			themeX,
			btnY,
			14,
			14,
			(this.themeDropdownOpen || themeHover) ? SlateTheme.ACCENT_CYAN : SlateTheme.TEXT_PRIMARY
		);
		graphics.fill(themeX + 10, btnY + 10, themeX + 13, btnY + 13, SlateTheme.ACCENT_CYAN);

		boolean favHover = !anyDropdownOpen() && isHover(mouseX, mouseY, favX, btnY, 14, 14);
		GuiStyle.drawThemedButton(graphics, favX, btnY, 14, 14, true, this.onlyFavorites, favHover, false);
		SlateIcon favIcon = this.onlyFavorites ? SlateIcon.STAR_FILLED : SlateIcon.STAR_OUTLINE;
		favIcon.drawCentered(
			graphics,
			favX,
			btnY,
			14,
			14,
			this.onlyFavorites ? SlateTheme.WARNING : (favHover ? SlateTheme.ACCENT_CYAN : SlateTheme.TEXT_PRIMARY)
		);

		boolean invHover = !anyDropdownOpen() && isHover(mouseX, mouseY, invX, btnY, 14, 14);
		GuiStyle.drawThemedButton(graphics, invX, btnY, 14, 14, true, this.onlyInInventory, invHover, false);
		SlateIcon.CHECK.drawCentered(
			graphics,
			invX,
			btnY,
			14,
			14,
			this.onlyInInventory ? SlateTheme.SUCCESS : (invHover ? SlateTheme.ACCENT_CYAN : SlateTheme.TEXT_PRIMARY)
		);

		boolean hasPreviewOverride = this.controller.hasPreviewOverride();
		boolean resetHover = !anyDropdownOpen() && hasPreviewOverride && isHover(mouseX, mouseY, resetX, btnY, 14, 14);
		GuiStyle.drawThemedButton(graphics, resetX, btnY, 14, 14, hasPreviewOverride, false, resetHover, false);
		SlateIcon.RESET.drawCentered(
			graphics,
			resetX,
			btnY,
			14,
			14,
			hasPreviewOverride ? (resetHover ? SlateTheme.ACCENT_CYAN : SlateTheme.TEXT_PRIMARY) : SlateTheme.TEXT_DISABLED
		);

		// Themed search box frame + magnifying glass + clear button
		int searchX = x + 6;
		int searchY = y + 20;
		int searchW = w - 12;
		int searchH = 14;
		boolean searchFocused = this.searchBox != null && this.searchBox.isFocused();
		boolean searchHover = !anyDropdownOpen() && isHover(mouseX, mouseY, searchX, searchY, searchW, searchH);
		int searchBorder = searchFocused ? SlateTheme.ACCENT_CYAN : (searchHover ? SlateTheme.BORDER_HOVER : SlateTheme.BORDER_SUBTLE);
		SlateTheme.drawCard(graphics, searchX, searchY, searchW, searchH, SlateTheme.INPUT_BG, searchBorder);
		SlateIcon.SEARCH.draw(graphics, searchX + 2, searchY + 2, searchFocused ? SlateTheme.ACCENT_CYAN : SlateTheme.TEXT_MUTED);

		if (!this.searchQuery.isEmpty()) {
			int clearX = x + w - 19;
			int clearY = y + 20;
			boolean clearHover = !anyDropdownOpen() && isHover(mouseX, mouseY, clearX, clearY, 13, 13);
			SlateIcon.CLOSE.drawCentered(
				graphics,
				clearX,
				clearY,
				13,
				14,
				clearHover ? SlateTheme.DANGER : SlateTheme.TEXT_MUTED
			);
		}

		renderArmorPieceBar(graphics, font, mouseX, mouseY);
		renderDropdownSelector(graphics, font, mouseX, mouseY);
		renderMaterialGrid(graphics, font, mouseX, mouseY);
		renderSavedArmorBar(graphics, font, mouseX, mouseY);
		renderFooter(graphics, font, mouseX, mouseY);
	}

	/**
	 * Renders whichever dropdown list is currently open floating on top of the panel.
	 */
	public void renderOverlay(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
		if (!this.layout.panelVisible()) {
			return;
		}
		if (this.themeDropdownOpen) {
			renderThemeDropdownOverlay(graphics, font, mouseX, mouseY);
			return;
		}
		if (this.savedDropdownOpen) {
			renderSavedDropdownOverlay(graphics, font, mouseX, mouseY);
			return;
		}
		if (!this.dropdownOpen) {
			return;
		}

		ListBounds bounds = dropdownPopupBounds();
		graphics.fill(bounds.x + 2, bounds.y + 2, bounds.x + bounds.w + 2, bounds.y + bounds.h + 2, SlateTheme.DROPDOWN_SHADOW);
		SlateTheme.drawCard(graphics, bounds.x, bounds.y, bounds.w, bounds.h, SlateTheme.PANEL_BG, SlateTheme.ACCENT_CYAN);

		if (this.filteredPatterns.isEmpty()) {
			Component emptyText = Component.translatable("trim_preview_included.panel.empty");
			SlateTheme.drawCenteredText(graphics, font, emptyText, bounds.x + bounds.w / 2, bounds.y + bounds.h / 2 - 4, SlateTheme.TEXT_MUTED);
			return;
		}

		int rows = visibleDropdownRows();
		Set<String> availableTemplates = this.controller.availableTemplateItemIds();
		Set<String> favorites = this.controller.favoritePatternIds();
		String selectedPattern = this.controller.selectedPatternId();

		boolean needsScrollbar = this.filteredPatterns.size() > rows;
		int rowWidth = bounds.w - 4 - (needsScrollbar ? 7 : 0);

		graphics.enableScissor(bounds.x + 2, bounds.y + 2, bounds.x + bounds.w - 2, bounds.y + bounds.h - 2);
		for (int i = 0; i < rows; i++) {
			int idx = this.patternScrollOffset + i;
			if (idx >= this.filteredPatterns.size()) {
				break;
			}
			TrimPatternEntry entry = this.filteredPatterns.get(idx);
			int rowX = bounds.x + 2;
			int rowY = bounds.y + 2 + i * ROW_HEIGHT;

			boolean selected = Objects.equals(selectedPattern, entry.id());
			boolean hovered = isHover(mouseX, mouseY, rowX, rowY, rowWidth, ROW_HEIGHT);
			boolean inInventory = entry.templateItemId() != null && availableTemplates.contains(entry.templateItemId());
			boolean isFav = favorites.contains(entry.id());

			int rowBg;
			if (selected) {
				rowBg = SlateTheme.SURFACE_ACTIVE;
			} else if (hovered) {
				rowBg = SlateTheme.SURFACE_HOVER;
			} else if (inInventory) {
				rowBg = (SlateTheme.SUCCESS & 0x00FFFFFF) | 0x1E000000;
			} else {
				rowBg = SlateTheme.SURFACE_BG;
			}
			graphics.fill(rowX, rowY, rowX + rowWidth, rowY + ROW_HEIGHT - 1, rowBg);
			if (selected) {
				graphics.fill(rowX, rowY + 2, rowX + 2, rowY + ROW_HEIGHT - 3, SlateTheme.ACCENT_CYAN);
			} else if (hovered) {
				graphics.outline(rowX, rowY, rowWidth, ROW_HEIGHT - 1, SlateTheme.BORDER_HOVER);
			}

			ItemStack icon = this.controller.catalog().createTemplateIconStack(entry);
			GuiStyle.drawScaledItem(graphics, icon, rowX + 3.0f, rowY + 1.0f, 14.0f);

			int textX = rowX + 19;
			int rightReserve = inInventory ? 24 : 13;
			int maxTextW = Math.max(12, rowWidth - 19 - rightReserve);
			String label = SlateTheme.ellipsize(font, entry.displayName(), maxTextW);
			int textColor = selected ? SlateTheme.ACCENT_CYAN : (inInventory ? SlateTheme.TEXT_PRIMARY : SlateTheme.TEXT_SECONDARY);
			SlateTheme.drawText(graphics, font, label, textX, rowY + 4, textColor);

			if (inInventory) {
				SlateIcon.CHECK.draw(graphics, rowX + rowWidth - 23, rowY + 3, SlateTheme.SUCCESS);
			}

			int starX = rowX + rowWidth - 12;
			int starColor = isFav ? SlateTheme.WARNING : SlateTheme.TEXT_MUTED;
			(isFav ? SlateIcon.STAR_FILLED : SlateIcon.STAR_OUTLINE).draw(graphics, starX, rowY + 3, starColor);
		}
		graphics.disableScissor();

		if (needsScrollbar) {
			int barX = bounds.x + bounds.w - 6;
			int barY = bounds.y + 2;
			int barH = bounds.h - 4;
			int maxScroll = Math.max(1, this.filteredPatterns.size() - rows);
			SlateTheme.drawScrollbar(graphics, barX, barY, barH, this.patternScrollOffset, maxScroll, (double) rows / this.filteredPatterns.size());
		}
	}

	private void renderThemeDropdownOverlay(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
		ListBounds bounds = themeDropdownPopupBounds();
		graphics.fill(bounds.x + 2, bounds.y + 2, bounds.x + bounds.w + 2, bounds.y + bounds.h + 2, SlateTheme.DROPDOWN_SHADOW);
		SlateTheme.drawCard(graphics, bounds.x, bounds.y, bounds.w, bounds.h, SlateTheme.PANEL_BG, SlateTheme.ACCENT_CYAN);

		UiTheme[] themes = UiTheme.values();
		UiTheme current = SlateTheme.currentTheme();
		int rowWidth = bounds.w - 4;

		for (int i = 0; i < themes.length; i++) {
			UiTheme theme = themes[i];
			int rowX = bounds.x + 2;
			int rowY = bounds.y + 2 + i * ROW_HEIGHT;
			boolean isSelected = theme == current;
			boolean hovered = isHover(mouseX, mouseY, rowX, rowY, rowWidth, ROW_HEIGHT);

			int rowBg = isSelected
				? SlateTheme.SURFACE_ACTIVE
				: (hovered ? SlateTheme.SURFACE_HOVER : SlateTheme.SURFACE_BG);
			graphics.fill(rowX, rowY, rowX + rowWidth, rowY + ROW_HEIGHT - 1, rowBg);
			if (isSelected) {
				graphics.fill(rowX, rowY + 2, rowX + 2, rowY + ROW_HEIGHT - 3, SlateTheme.ACCENT_CYAN);
			} else if (hovered) {
				graphics.outline(rowX, rowY, rowWidth, ROW_HEIGHT - 1, SlateTheme.BORDER_HOVER);
			}

			SlateTheme.drawThemeSwatch(graphics, rowX + 5, rowY + 3, 10, theme);
			String label = SlateTheme.ellipsize(font, Component.translatable(theme.translationKey()), Math.max(12, rowWidth - 22));
			SlateTheme.drawText(graphics, font, label, rowX + 19, rowY + 4, isSelected ? SlateTheme.ACCENT_CYAN : SlateTheme.TEXT_PRIMARY);
		}
	}

	private boolean anyDropdownOpen() {
		return this.dropdownOpen || this.savedDropdownOpen || this.themeDropdownOpen;
	}

	private void closeAllDropdowns() {
		this.dropdownOpen = false;
		this.savedDropdownOpen = false;
		this.themeDropdownOpen = false;
	}

	private void renderSavedArmorBar(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
		SavedBarBounds bar = savedBarBounds();
		List<SavedArmorPreset> presets = this.controller.favoriteArmorPresets();

		boolean selHover = !anyDropdownOpen() && isHover(mouseX, mouseY, bar.selX, bar.y, bar.selW, bar.h);
		GuiStyle.drawThemedButton(
			graphics,
			bar.selX,
			bar.y,
			bar.selW,
			bar.h,
			true,
			this.savedDropdownOpen || !presets.isEmpty(),
			selHover,
			false
		);

		(!presets.isEmpty() ? SlateIcon.STAR_FILLED : SlateIcon.STAR_OUTLINE).draw(
			graphics,
			bar.selX + 4,
			bar.y + 4,
			!presets.isEmpty() ? SlateTheme.WARNING : SlateTheme.TEXT_MUTED
		);

		String rawText = Component.translatable("trim_preview_included.saved.placeholder", presets.size()).getString();
		String text = SlateTheme.ellipsize(font, rawText, Math.max(12, bar.selW - 30));
		SlateTheme.drawText(graphics, font, text, bar.selX + 16, bar.y + 5, selHover ? SlateTheme.ACCENT_CYAN : SlateTheme.TEXT_PRIMARY);
		(this.savedDropdownOpen ? SlateIcon.CHEVRON_UP : SlateIcon.CHEVRON_DOWN).draw(
			graphics,
			bar.selX + bar.selW - 13,
			bar.y + 4,
			(this.savedDropdownOpen || selHover) ? SlateTheme.ACCENT_CYAN : SlateTheme.TEXT_SECONDARY
		);

		boolean saveHover = !anyDropdownOpen() && isHover(mouseX, mouseY, bar.saveX, bar.y, bar.saveW, bar.h);
		GuiStyle.drawThemedButton(graphics, bar.saveX, bar.y, bar.saveW, bar.h, true, false, saveHover, false);
		SlateIcon.PLUS.drawCentered(graphics, bar.saveX, bar.y, bar.saveW, bar.h, saveHover ? SlateTheme.ACCENT_CYAN : SlateTheme.WARNING);
	}

	private void renderSavedDropdownOverlay(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
		ListBounds bounds = savedDropdownPopupBounds();
		graphics.fill(bounds.x + 2, bounds.y + 2, bounds.x + bounds.w + 2, bounds.y + bounds.h + 2, SlateTheme.DROPDOWN_SHADOW);
		SlateTheme.drawCard(graphics, bounds.x, bounds.y, bounds.w, bounds.h, SlateTheme.PANEL_BG, SlateTheme.ACCENT_CYAN);

		List<SavedArmorPreset> presets = this.controller.favoriteArmorPresets();
		if (presets.isEmpty()) {
			Component empty = Component.translatable("trim_preview_included.saved.empty");
			SlateTheme.drawCenteredText(graphics, font, empty, bounds.x + bounds.w / 2, bounds.y + bounds.h / 2 - 4, SlateTheme.TEXT_MUTED);
			return;
		}

		int rows = visibleSavedDropdownRows();
		boolean needsScrollbar = presets.size() > rows;
		int rowWidth = bounds.w - 4 - (needsScrollbar ? 7 : 0);

		graphics.enableScissor(bounds.x + 2, bounds.y + 2, bounds.x + bounds.w - 2, bounds.y + bounds.h - 2);
		for (int i = 0; i < rows; i++) {
			int idx = this.savedScrollOffset + i;
			if (idx >= presets.size()) {
				break;
			}
			SavedArmorPreset preset = presets.get(idx);
			int rowX = bounds.x + 2;
			int rowY = bounds.y + 2 + i * ROW_HEIGHT;
			boolean hovered = isHover(mouseX, mouseY, rowX, rowY, rowWidth, ROW_HEIGHT);

			int rowBg = hovered ? SlateTheme.SURFACE_HOVER : SlateTheme.SURFACE_BG;
			graphics.fill(rowX, rowY, rowX + rowWidth, rowY + ROW_HEIGHT - 1, rowBg);
			if (hovered) {
				graphics.outline(rowX, rowY, rowWidth, ROW_HEIGHT - 1, SlateTheme.BORDER_HOVER);
			}

			int iconAreaEnd = renderSavedPresetIcons(graphics, preset, rowX + 2, rowY);
			int maxTextW = Math.max(12, rowX + rowWidth - 15 - iconAreaEnd);
			String label = SlateTheme.ellipsize(font, preset.name, maxTextW);
			SlateTheme.drawText(graphics, font, label, iconAreaEnd + 2, rowY + 4, hovered ? SlateTheme.ACCENT_CYAN : SlateTheme.TEXT_PRIMARY);

			int delX = rowX + rowWidth - 12;
			boolean delHover = isHover(mouseX, mouseY, delX - 1, rowY + 2, 12, 12);
			SlateIcon.TRASH.draw(graphics, delX, rowY + 3, delHover ? SlateTheme.DANGER : SlateTheme.TEXT_MUTED);
		}
		graphics.disableScissor();

		if (needsScrollbar) {
			int barX = bounds.x + bounds.w - 6;
			int barY = bounds.y + 2;
			int barH = bounds.h - 4;
			int maxScroll = Math.max(1, presets.size() - rows);
			SlateTheme.drawScrollbar(graphics, barX, barY, barH, this.savedScrollOffset, maxScroll, (double) rows / presets.size());
		}
	}

	private int renderSavedPresetIcons(GuiGraphicsExtractor graphics, SavedArmorPreset preset, int x, int rowY) {
		if (preset.singlePiece && preset.targetSlot != null) {
			ItemStack stack = buildIconForSavedPiece(preset.targetSlot, preset.pieces.get(preset.targetSlot));
			GuiStyle.drawScaledItem(graphics, stack, x, rowY + 2.0f, 12.0f);
			return x + 13;
		}
		int curX = x;
		for (ArmorSlot slot : ArmorSlot.values()) {
			SavedPiece sp = preset.pieces.get(slot);
			if (sp != null && sp.visible) {
				ItemStack stack = buildIconForSavedPiece(slot, sp);
				if (!stack.isEmpty()) {
					GuiStyle.drawScaledItem(graphics, stack, curX, rowY + 3.0f, 10.0f);
					curX += 10;
				}
			}
		}
		return Math.max(x + 12, curX);
	}

	private ItemStack buildIconForSavedPiece(ArmorSlot slot, @Nullable SavedPiece sp) {
		if (sp == null) {
			return ItemStack.EMPTY;
		}
		String itemId = sp.material != null ? ArmorLoadoutState.itemIdForSlot(sp.material, slot) : slot.placeholderItemId();
		net.minecraft.world.item.equipment.trim.ArmorTrim trim = this.controller.catalog().buildTrim(sp.trimPatternId, sp.trimMaterialId);
		ItemStack stack = RegistryTrimCatalog.createArmorPiece(itemId, trim);
		if (stack.isEmpty()) {
			stack = RegistryTrimCatalog.createArmorPiece(slot.placeholderItemId(), trim);
		}
		return stack;
	}

	private void renderArmorPieceBar(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
		PieceBarLayout bar = pieceBarLayout();
		ArmorLoadoutState loadout = this.controller.loadout();

		boolean allSelected = loadout.isAllSelected();
		boolean allHover = !anyDropdownOpen() && isHover(mouseX, mouseY, bar.allX, bar.y, bar.allW, 16);
		GuiStyle.drawThemedButton(graphics, bar.allX, bar.y, bar.allW, 16, true, allSelected, allHover, false);
		String allText = SlateTheme.ellipsize(font, Component.translatable("trim_preview_included.piece.all"), bar.allW - 4);
		SlateTheme.drawCenteredText(
			graphics,
			font,
			allText,
			bar.allX + bar.allW / 2,
			bar.y + 4,
			allSelected ? SlateTheme.ACCENT_CYAN : SlateTheme.TEXT_PRIMARY
		);

		ArmorSlot[] slots = ArmorSlot.values();
		for (int i = 0; i < slots.length; i++) {
			ArmorSlot slot = slots[i];
			int sx = bar.slotStartX + i * bar.slotStep;
			PieceConfig pieceCfg = loadout.piece(slot);
			boolean selected = loadout.activeSlot() == slot;
			boolean hovered = !anyDropdownOpen() && isHover(mouseX, mouseY, sx, bar.y, 16, 16);

			GuiStyle.drawThemedSlot(graphics, sx, bar.y, 16, selected, allSelected, !pieceCfg.isVisible(), hovered);

			ItemStack icon = this.controller.resolveSlotIcon(slot);
			if (!icon.isEmpty()) {
				GuiStyle.drawScaledItem(graphics, icon, sx + 2.0f, bar.y + 2.0f, 12.0f);
			} else {
				ItemStack placeholder = RegistryTrimCatalog.createArmorPiece(slot.placeholderItemId(), null);
				GuiStyle.drawScaledItem(graphics, placeholder, sx + 2.0f, bar.y + 2.0f, 12.0f);
				graphics.fill(sx + 1, bar.y + 1, sx + 15, bar.y + 15, pieceCfg.isVisible() ? 0x88141821 : 0xAA3A1414);
			}

			if (!pieceCfg.isVisible()) {
				SlateIcon.CLOSE.drawCentered(graphics, sx, bar.y, 16, 16, SlateTheme.DANGER);
			} else if (pieceCfg.hasTrimOverride()) {
				graphics.fill(sx + 12, bar.y + 1, sx + 15, bar.y + 4, SlateTheme.ACCENT_CYAN);
			}
		}

		if (bar.matW > 0) {
			boolean matHover = !anyDropdownOpen() && isHover(mouseX, mouseY, bar.matX, bar.y, bar.matW, 16);
			boolean hasCustomMat = loadout.activeSlot() != null && loadout.piece(loadout.activeSlot()).customMaterial() != null;
			GuiStyle.drawThemedButton(graphics, bar.matX, bar.y, bar.matW, 16, true, hasCustomMat, matHover, false);
			ItemStack matIcon = RegistryTrimCatalog.representativeArmorIcon(this.controller.effectiveTargetMaterial());
			GuiStyle.drawScaledItem(graphics, matIcon, bar.matX + 3.0f, bar.y + 3.0f, 10.0f);
		}

		if (bar.clrW > 0) {
			boolean canClear = this.controller.hasPreviewOverride();
			boolean clrHover = !anyDropdownOpen() && canClear && isHover(mouseX, mouseY, bar.clrX, bar.y, bar.clrW, 16);
			GuiStyle.drawThemedButton(graphics, bar.clrX, bar.y, bar.clrW, 16, canClear, false, clrHover, false);
			SlateIcon.CLOSE.drawCentered(
				graphics,
				bar.clrX,
				bar.y,
				bar.clrW,
				16,
				canClear ? (clrHover ? SlateTheme.DANGER : SlateTheme.TEXT_PRIMARY) : SlateTheme.TEXT_DISABLED
			);
		}
	}

	private void renderDropdownSelector(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
		ListBounds box = dropdownSelectorBounds();
		TrimPatternEntry selected = findPatternById(this.controller.selectedPatternId());
		boolean hovered = !anyDropdownOpen() && isHover(mouseX, mouseY, box.x, box.y, box.w, box.h);

		GuiStyle.drawThemedButton(
			graphics,
			box.x,
			box.y,
			box.w,
			box.h,
			true,
			this.dropdownOpen || selected != null,
			hovered,
			false
		);

		ItemStack icon = selected != null
			? this.controller.catalog().createTemplateIconStack(selected)
			: new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE);
		GuiStyle.drawScaledItem(graphics, icon, box.x + 4.0f, box.y + 3.0f, 12.0f);
		if (selected == null) {
			graphics.fill(box.x + 4, box.y + 3, box.x + 16, box.y + 15, 0x66141821);
		}

		boolean inInv = selected != null
			&& selected.templateItemId() != null
			&& this.controller.availableTemplateItemIds().contains(selected.templateItemId());
		boolean isFav = selected != null && this.controller.favoritePatternIds().contains(selected.id());

		int rightReserve = 16 + (inInv ? 11 : 0) + (isFav ? 11 : 0);
		int textX = box.x + 19;
		int maxTextW = Math.max(12, box.w - 19 - rightReserve);

		String rawLabel = selected != null
			? selected.displayName()
			: Component.translatable("trim_preview_included.panel.pattern.placeholder").getString();
		String label = SlateTheme.ellipsize(font, rawLabel, maxTextW);
		int textColor = selected != null
			? (hovered ? SlateTheme.ACCENT_CYAN : SlateTheme.TEXT_PRIMARY)
			: SlateTheme.TEXT_MUTED;
		SlateTheme.drawText(graphics, font, label, textX, box.y + 5, textColor);

		int badgeX = box.x + box.w - 13;
		(this.dropdownOpen ? SlateIcon.CHEVRON_UP : SlateIcon.CHEVRON_DOWN).draw(
			graphics,
			badgeX,
			box.y + 4,
			(this.dropdownOpen || hovered) ? SlateTheme.ACCENT_CYAN : SlateTheme.TEXT_SECONDARY
		);
		if (isFav) {
			badgeX -= 11;
			SlateIcon.STAR_FILLED.draw(graphics, badgeX, box.y + 4, SlateTheme.WARNING);
		}
		if (inInv) {
			badgeX -= 11;
			SlateIcon.CHECK.draw(graphics, badgeX, box.y + 4, SlateTheme.SUCCESS);
		}
	}

	public void renderTooltips(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
		if (!this.layout.panelVisible()) {
			return;
		}

		if (this.themeDropdownOpen && isPointInsideDropdownOverlay(mouseX, mouseY)) {
			UiTheme hoveredTheme = themeAtInDropdown(mouseX, mouseY);
			if (hoveredTheme != null) {
				graphics.setTooltipForNextFrame(font, Component.translatable(hoveredTheme.translationKey()), mouseX, mouseY);
			}
			return;
		}

		if (this.savedDropdownOpen && isPointInsideDropdownOverlay(mouseX, mouseY)) {
			SavedArmorPreset hoveredPreset = savedPresetAtInDropdown(mouseX, mouseY);
			if (hoveredPreset != null) {
				String key = isOverSavedDeleteButton(mouseX)
					? "trim_preview_included.saved.delete"
					: "trim_preview_included.saved.tooltip";
				graphics.setTooltipForNextFrame(font, Component.translatable(key), mouseX, mouseY);
			}
			return;
		}

		// When dropdown is open, handle only dropdown tooltips so underlying elements don't bleed through.
		if (this.dropdownOpen && isPointInsideDropdownOverlay(mouseX, mouseY)) {
			TrimPatternEntry hoveredPattern = patternAtInDropdown(mouseX, mouseY);
			if (hoveredPattern != null) {
				if (isOverDropdownStar(mouseX)) {
					boolean fav = this.controller.favoritePatternIds().contains(hoveredPattern.id());
					graphics.setTooltipForNextFrame(
						font,
						Component.translatable(fav ? "trim_preview_included.panel.favorite.remove" : "trim_preview_included.panel.favorite.add"),
						mouseX,
						mouseY
					);
					return;
				}
				renderPatternTooltip(graphics, font, hoveredPattern, mouseX, mouseY);
			}
			return;
		}

		if (!isPointInside(mouseX, mouseY) || anyDropdownOpen()) {
			return;
		}

		int x = this.layout.panelX();
		int y = this.layout.panelY();
		int w = this.layout.panelWidth();
		int btnY = y + 4;
		int resetX = x + w - 20;
		int invX = resetX - 15;
		int favX = invX - 15;
		int themeX = favX - 15;

		if (isHover(mouseX, mouseY, themeX, btnY, 14, 14)) {
			graphics.setTooltipForNextFrame(
				font,
				Component.translatable(
					"trim_preview_included.theme.tooltip",
					Component.translatable(SlateTheme.currentTheme().translationKey())
				),
				mouseX,
				mouseY
			);
			return;
		}
		if (isHover(mouseX, mouseY, favX, btnY, 14, 14)) {
			graphics.setTooltipForNextFrame(font, Component.translatable("trim_preview_included.panel.filter.favorites"), mouseX, mouseY);
			return;
		}
		if (isHover(mouseX, mouseY, invX, btnY, 14, 14)) {
			graphics.setTooltipForNextFrame(font, Component.translatable("trim_preview_included.panel.filter.inventory"), mouseX, mouseY);
			return;
		}
		if (isHover(mouseX, mouseY, resetX, btnY, 14, 14)) {
			graphics.setTooltipForNextFrame(font, Component.translatable("trim_preview_included.panel.reset_real"), mouseX, mouseY);
			return;
		}
		if (!this.searchQuery.isEmpty() && isHover(mouseX, mouseY, x + w - 19, y + 20, 13, 13)) {
			graphics.setTooltipForNextFrame(font, Component.translatable("trim_preview_included.panel.search.clear"), mouseX, mouseY);
			return;
		}

		PieceBarLayout bar = pieceBarLayout();
		if (isHover(mouseX, mouseY, bar.allX, bar.y, bar.allW, 16)) {
			graphics.setTooltipForNextFrame(font, Component.translatable("trim_preview_included.piece.all.tooltip"), mouseX, mouseY);
			return;
		}
		ArmorSlot hoveredPiece = armorPieceAt(mouseX, mouseY);
		if (hoveredPiece != null) {
			PieceConfig cfg = this.controller.loadout().piece(hoveredPiece);
			Component pieceName = Component.translatable(hoveredPiece.translationKey());
			Component header = Component.translatable("trim_preview_included.piece.tooltip", pieceName);
			if (!cfg.isVisible()) {
				graphics.setComponentTooltipForNextFrame(
					font,
					List.of(header, Component.translatable("trim_preview_included.piece.hidden").withStyle(s -> s.withColor(0xFFFF6666))),
					mouseX,
					mouseY
				);
			} else if (cfg.customMaterial() != null) {
				Component matName = Component.translatable(cfg.customMaterial().translationKey());
				graphics.setComponentTooltipForNextFrame(
					font,
					List.of(header, matName.copy().withStyle(s -> s.withColor(0xFFAAAAAA))),
					mouseX,
					mouseY
				);
			} else {
				graphics.setTooltipForNextFrame(font, header, mouseX, mouseY);
			}
			return;
		}
		if (bar.matW > 0 && isHover(mouseX, mouseY, bar.matX, bar.y, bar.matW, 16)) {
			Component matName = Component.translatable(this.controller.effectiveTargetMaterial().translationKey());
			graphics.setTooltipForNextFrame(
				font,
				Component.translatable("trim_preview_included.preview.armor_material", matName),
				mouseX,
				mouseY
			);
			return;
		}
		if (bar.clrW > 0 && isHover(mouseX, mouseY, bar.clrX, bar.y, bar.clrW, 16)) {
			graphics.setTooltipForNextFrame(font, Component.translatable("trim_preview_included.piece.clear"), mouseX, mouseY);
			return;
		}

		ListBounds box = dropdownSelectorBounds();
		if (isHover(mouseX, mouseY, box.x, box.y, box.w, box.h)) {
			TrimPatternEntry selected = findPatternById(this.controller.selectedPatternId());
			if (selected != null) {
				renderPatternTooltip(graphics, font, selected, mouseX, mouseY);
			} else {
				graphics.setTooltipForNextFrame(font, Component.translatable("trim_preview_included.panel.pattern.placeholder"), mouseX, mouseY);
			}
			return;
		}

		TrimMaterialEntry hoveredMat = materialAt(mouseX, mouseY);
		if (hoveredMat != null) {
			boolean hasMat = this.controller.availableMaterialIds().contains(hoveredMat.id());
			List<Component> lines = List.of(
				this.controller.catalog().materialComponent(hoveredMat).copy(),
				Component.literal(hoveredMat.id()).withStyle(style -> style.withColor(0xFF888888)),
				Component.translatable(hasMat ? "trim_preview_included.panel.in_inventory" : "trim_preview_included.panel.not_in_inventory")
					.withStyle(style -> style.withColor(hasMat ? 0xFF55FF55 : 0xFFAAAAAA))
			);
			graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
			return;
		}

		SavedBarBounds savedBar = savedBarBounds();
		if (isHover(mouseX, mouseY, savedBar.saveX, savedBar.y, savedBar.saveW, savedBar.h)) {
			graphics.setTooltipForNextFrame(font, Component.translatable("trim_preview_included.saved.save"), mouseX, mouseY);
			return;
		}
		if (isHover(mouseX, mouseY, savedBar.selX, savedBar.y, savedBar.selW, savedBar.h)) {
			graphics.setTooltipForNextFrame(font, Component.translatable("trim_preview_included.saved.tooltip"), mouseX, mouseY);
			return;
		}

		FooterBounds footer = footerBounds();
		if (isHover(mouseX, mouseY, footer.putX, footer.y, footer.putW, footer.h)) {
			InventorySlotPlanner.TransferPlan plan = this.controller.computeTransferPlan();
			String key;
			if (plan.hasSteps()) {
				key = "trim_preview_included.panel.put_in_slots.tooltip";
			} else if (plan.templateSatisfied() && plan.materialSatisfied()) {
				key = "trim_preview_included.panel.put_in_slots.already";
			} else {
				key = "trim_preview_included.panel.put_in_slots.none";
			}
			graphics.setTooltipForNextFrame(font, Component.translatable(key), mouseX, mouseY);
		} else if (isHover(mouseX, mouseY, footer.cmpX, footer.y, footer.cmpW, footer.h)) {
			graphics.setTooltipForNextFrame(font, Component.translatable("trim_preview_included.panel.compare.tooltip"), mouseX, mouseY);
		}
	}

	private void renderPatternTooltip(GuiGraphicsExtractor graphics, Font font, TrimPatternEntry pattern, int mouseX, int mouseY) {
		boolean hasTemplate = pattern.templateItemId() != null
			&& this.controller.availableTemplateItemIds().contains(pattern.templateItemId());
		List<Component> lines = List.of(
			this.controller.catalog().patternComponent(pattern).copy(),
			Component.literal(pattern.id()).withStyle(style -> style.withColor(0xFF888888)),
			Component.translatable(hasTemplate ? "trim_preview_included.panel.in_inventory" : "trim_preview_included.panel.not_in_inventory")
				.withStyle(style -> style.withColor(hasTemplate ? 0xFF55FF55 : 0xFFAAAAAA))
		);
		graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
	}

	private void renderMaterialGrid(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
		ListBounds bounds = materialGridBounds();
		SlateTheme.drawCard(graphics, bounds.x, bounds.y, bounds.w, bounds.h, SlateTheme.INPUT_BG, SlateTheme.BORDER_SUBTLE);

		List<TrimMaterialEntry> materials = this.controller.catalog().materials();
		int cols = materialCols(bounds.w);
		int visibleRows = visibleMaterialRows(bounds.h);
		Set<String> availableMats = this.controller.availableMaterialIds();
		String selectedMat = this.controller.selectedMaterialId();

		graphics.enableScissor(bounds.x + 1, bounds.y + 1, bounds.x + bounds.w - 1, bounds.y + bounds.h - 1);
		for (int r = 0; r < visibleRows; r++) {
			int actualRow = this.materialScrollRow + r;
			for (int c = 0; c < cols; c++) {
				int idx = actualRow * cols + c;
				if (idx >= materials.size()) {
					break;
				}
				TrimMaterialEntry entry = materials.get(idx);
				int cellX = bounds.x + 3 + c * MATERIAL_CELL_SIZE;
				int cellY = bounds.y + 3 + r * MATERIAL_CELL_SIZE;

				boolean selected = Objects.equals(selectedMat, entry.id());
				boolean hovered = !anyDropdownOpen() && isHover(mouseX, mouseY, cellX, cellY, 16, 16);
				boolean inInv = availableMats.contains(entry.id());

				if (selected) {
					graphics.fill(cellX, cellY, cellX + 16, cellY + 16, (SlateTheme.ACCENT_CYAN & 0x00FFFFFF) | 0x44000000);
					graphics.outline(cellX, cellY, 16, 16, SlateTheme.ACCENT_CYAN);
				} else if (hovered) {
					graphics.fill(cellX, cellY, cellX + 16, cellY + 16, SlateTheme.SURFACE_HOVER);
					graphics.outline(cellX, cellY, 16, 16, SlateTheme.BORDER_HOVER);
				}

				Item matItem = this.controller.catalog().materialItem(entry.id());
				if (matItem != null) {
					graphics.item(new ItemStack(matItem), cellX, cellY);
				} else {
					graphics.fill(cellX + 3, cellY + 3, cellX + 13, cellY + 13, entry.colorRgb());
					graphics.outline(cellX + 3, cellY + 3, 10, 10, SlateTheme.BORDER_HOVER);
				}

				if (inInv) {
					graphics.fill(cellX + 11, cellY + 11, cellX + 15, cellY + 15, SlateTheme.PANEL_BG | 0xFF000000);
					graphics.fill(cellX + 12, cellY + 12, cellX + 14, cellY + 14, SlateTheme.SUCCESS);
				}
			}
		}
		graphics.disableScissor();
	}

	private void renderFooter(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
		FooterBounds footer = footerBounds();
		InventorySlotPlanner.TransferPlan plan = this.controller.computeTransferPlan();
		boolean canTransfer = plan.hasSteps();

		boolean putHover = !anyDropdownOpen() && canTransfer && isHover(mouseX, mouseY, footer.putX, footer.y, footer.putW, footer.h);
		GuiStyle.drawThemedButton(
			graphics,
			footer.putX,
			footer.y,
			footer.putW,
			footer.h,
			canTransfer,
			canTransfer,
			putHover,
			canTransfer
		);

		int putIconTint = !canTransfer
			? SlateTheme.TEXT_DISABLED
			: (putHover ? SlateTheme.ACCENT_CYAN : SlateTheme.TEXT_PRIMARY);
		boolean showPutIcon = footer.putW >= 54;
		int putTextAreaX = footer.putX + (showPutIcon ? 15 : 4);
		int putMaxTextW = Math.max(8, footer.putW - (showPutIcon ? 18 : 8));
		if (showPutIcon) {
			SlateIcon.PUT_IN_SLOTS.draw(graphics, footer.putX + 3, footer.y + (footer.h - SlateIcon.ICON_SIZE) / 2, putIconTint);
		}
		Component putLabel = Component.translatable("trim_preview_included.panel.put_in_slots");
		String putText = SlateTheme.ellipsize(font, putLabel, putMaxTextW);
		int putTextColor = !canTransfer ? SlateTheme.TEXT_DISABLED : SlateTheme.TEXT_PRIMARY;
		if (showPutIcon) {
			SlateTheme.drawText(graphics, font, putText, putTextAreaX, footer.y + (footer.h - 8) / 2, putTextColor);
		} else {
			SlateTheme.drawCenteredText(graphics, font, putText, footer.putX + footer.putW / 2, footer.y + (footer.h - 8) / 2, putTextColor);
		}

		boolean hasPin = this.pinnedPatternId != null && this.pinnedMaterialId != null;
		boolean cmpHover = !anyDropdownOpen() && isHover(mouseX, mouseY, footer.cmpX, footer.y, footer.cmpW, footer.h);
		GuiStyle.drawThemedButton(
			graphics,
			footer.cmpX,
			footer.y,
			footer.cmpW,
			footer.h,
			true,
			hasPin,
			cmpHover,
			false
		);

		boolean showCmpIcon = footer.cmpW >= 46;
		int cmpIconTint = (hasPin || cmpHover) ? SlateTheme.ACCENT_CYAN : SlateTheme.TEXT_PRIMARY;
		if (showCmpIcon) {
			SlateIcon.COMPARE.draw(graphics, footer.cmpX + 3, footer.y + (footer.h - SlateIcon.ICON_SIZE) / 2, cmpIconTint);
		}
		Component cmpLabel = Component.translatable(hasPin ? "trim_preview_included.panel.compare.swap" : "trim_preview_included.panel.compare.pin");
		int cmpMaxTextW = Math.max(8, footer.cmpW - (showCmpIcon ? 18 : 8));
		String cmpText = SlateTheme.ellipsize(font, cmpLabel, cmpMaxTextW);
		int cmpTextColor = hasPin ? SlateTheme.ACCENT_CYAN : SlateTheme.TEXT_PRIMARY;
		if (showCmpIcon) {
			SlateTheme.drawText(graphics, font, cmpText, footer.cmpX + 15, footer.y + (footer.h - 8) / 2, cmpTextColor);
		} else {
			SlateTheme.drawCenteredText(graphics, font, cmpText, footer.cmpX + footer.cmpW / 2, footer.y + (footer.h - 8) / 2, cmpTextColor);
		}
	}

	/**
	 * Handles clicks while any floating dropdown overlay is open before other screen handlers run.
	 */
	public boolean handleOverlayClick(MouseButtonEvent event) {
		if (!anyDropdownOpen() || !this.layout.panelVisible()) {
			return false;
		}
		double mx = event.x();
		double my = event.y();
		int button = event.button();

		if (this.themeDropdownOpen) {
			if (isPointInsideDropdownOverlay(mx, my)) {
				UiTheme theme = themeAtInDropdown(mx, my);
				if (theme != null && button == InputConstants.MOUSE_BUTTON_LEFT) {
					TrimPreviewClientMod.applyAndSaveTheme(theme);
					this.themeDropdownOpen = false;
					playClick();
				}
				return true;
			}
			int x = this.layout.panelX();
			int y = this.layout.panelY();
			int w = this.layout.panelWidth();
			int themeX = x + w - 20 - 15 - 15 - 15;
			if (isHover(mx, my, themeX, y + 4, 14, 14)) {
				if (button == InputConstants.MOUSE_BUTTON_LEFT) {
					this.themeDropdownOpen = false;
					playClick();
				}
				return true;
			}
			this.themeDropdownOpen = false;
			return true;
		}

		if (this.savedDropdownOpen) {
			if (isPointInsideDropdownOverlay(mx, my)) {
				SavedArmorPreset preset = savedPresetAtInDropdown(mx, my);
				if (preset != null && button == InputConstants.MOUSE_BUTTON_LEFT) {
					if (isOverSavedDeleteButton(mx)) {
						this.controller.deleteSavedPreset(preset.id);
						int maxScroll = Math.max(0, this.controller.favoriteArmorPresets().size() - visibleSavedDropdownRows());
						this.savedScrollOffset = Mth.clamp(this.savedScrollOffset, 0, maxScroll);
					} else {
						this.controller.applySavedPreset(preset);
						this.savedDropdownOpen = false;
					}
					playClick();
				}
				return true;
			}
			SavedBarBounds savedBar = savedBarBounds();
			if (isHover(mx, my, savedBar.selX, savedBar.y, savedBar.selW, savedBar.h)) {
				if (button == InputConstants.MOUSE_BUTTON_LEFT) {
					this.savedDropdownOpen = false;
					playClick();
				}
				return true;
			}
			this.savedDropdownOpen = false;
			return true;
		}

		if (isPointInsideDropdownOverlay(mx, my)) {
			TrimPatternEntry pattern = patternAtInDropdown(mx, my);
			if (pattern != null) {
				if (button == InputConstants.MOUSE_BUTTON_LEFT) {
					if (isOverDropdownStar(mx)) {
						this.controller.toggleFavoritePattern(pattern.id());
						refreshFilter();
					} else {
						this.controller.selectPattern(pattern.id());
						this.dropdownOpen = false;
					}
					playClick();
				} else if (button == InputConstants.MOUSE_BUTTON_MIDDLE) {
					this.controller.toggleFavoritePattern(pattern.id());
					refreshFilter();
					playClick();
				}
			}
			return true;
		}

		// Allow clicking the selector button to close, or interacting with search box directly.
		ListBounds box = dropdownSelectorBounds();
		if (isHover(mx, my, box.x, box.y, box.w, box.h)) {
			if (button == InputConstants.MOUSE_BUTTON_LEFT) {
				this.dropdownOpen = false;
				playClick();
			}
			return true;
		}

		if (this.searchBox != null && this.searchBox.isMouseOver(mx, my)) {
			return false;
		}

		// Dismiss dropdown on any outside click so underlying controls don't trigger unintentionally.
		this.dropdownOpen = false;
		return true;
	}

	public boolean handleOverlayScroll(double mouseX, double mouseY, double scrollY) {
		if (!anyDropdownOpen() || !this.layout.panelVisible()) {
			return false;
		}
		if (this.themeDropdownOpen) {
			return isPointInsideDropdownOverlay(mouseX, mouseY);
		}
		if (this.savedDropdownOpen && isPointInsideDropdownOverlay(mouseX, mouseY)) {
			int maxScroll = Math.max(0, this.controller.favoriteArmorPresets().size() - visibleSavedDropdownRows());
			int delta = scrollY > 0 ? -1 : 1;
			this.savedScrollOffset = Mth.clamp(this.savedScrollOffset + delta, 0, maxScroll);
			return true;
		}
		if (this.dropdownOpen && isPointInsideDropdownOverlay(mouseX, mouseY)) {
			int maxScroll = Math.max(0, this.filteredPatterns.size() - visibleDropdownRows());
			int delta = scrollY > 0 ? -1 : 1;
			this.patternScrollOffset = Mth.clamp(this.patternScrollOffset + delta, 0, maxScroll);
			return true;
		}
		return false;
	}

	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (!this.layout.panelVisible() || !isPointInside(event.x(), event.y())) {
			if (this.searchBox != null) {
				this.searchBox.setFocused(false);
			}
			return false;
		}

		double mx = event.x();
		double my = event.y();
		int button = event.button();
		int x = this.layout.panelX();
		int y = this.layout.panelY();
		int w = this.layout.panelWidth();

		// Clear button inside search box takes priority over EditBox click
		if (button == InputConstants.MOUSE_BUTTON_LEFT
			&& !this.searchQuery.isEmpty()
			&& isHover(mx, my, x + w - 19, y + 20, 13, 13)) {
			if (this.searchBox != null) {
				this.searchBox.setValue("");
				this.searchBox.setFocused(true);
			}
			this.searchQuery = "";
			this.patternScrollOffset = 0;
			updateSearchBoxWidth();
			refreshFilter();
			playClick();
			return true;
		}

		if (this.searchBox != null && (this.searchBox.mouseClicked(event, doubleClick) || isHover(mx, my, x + 6, y + 20, w - 12, 14))) {
			this.searchBox.setFocused(true);
			return true;
		}
		if (this.searchBox != null) {
			this.searchBox.setFocused(false);
		}

		int btnY = y + 4;
		int resetX = x + w - 20;
		int invX = resetX - 15;
		int favX = invX - 15;
		int themeX = favX - 15;

		// Theme switcher button
		if (isHover(mx, my, themeX, btnY, 14, 14)) {
			if (button == InputConstants.MOUSE_BUTTON_LEFT) {
				this.dropdownOpen = false;
				this.savedDropdownOpen = false;
				this.themeDropdownOpen = !this.themeDropdownOpen;
				playClick();
				return true;
			}
			if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
				this.themeDropdownOpen = false;
				TrimPreviewClientMod.applyAndSaveTheme(SlateTheme.currentTheme().next());
				playClick();
				return true;
			}
		}

		// Dropdown selector toggle
		ListBounds box = dropdownSelectorBounds();
		if (button == InputConstants.MOUSE_BUTTON_LEFT && isHover(mx, my, box.x, box.y, box.w, box.h)) {
			this.savedDropdownOpen = false;
			this.themeDropdownOpen = false;
			this.dropdownOpen = !this.dropdownOpen;
			if (this.dropdownOpen) {
				scrollSelectedPatternIntoView();
			}
			playClick();
			return true;
		}

		// Saved armor bar clicks
		SavedBarBounds savedBar = savedBarBounds();
		if (button == InputConstants.MOUSE_BUTTON_LEFT && isHover(mx, my, savedBar.selX, savedBar.y, savedBar.selW, savedBar.h)) {
			this.dropdownOpen = false;
			this.themeDropdownOpen = false;
			this.savedDropdownOpen = !this.savedDropdownOpen;
			this.savedScrollOffset = 0;
			playClick();
			return true;
		}
		if (button == InputConstants.MOUSE_BUTTON_LEFT && isHover(mx, my, savedBar.saveX, savedBar.y, savedBar.saveW, savedBar.h)) {
			this.controller.saveCurrentArmorToFavorites();
			playClick();
			return true;
		}

		// Armor piece customizer bar clicks
		PieceBarLayout bar = pieceBarLayout();
		if (button == InputConstants.MOUSE_BUTTON_LEFT && isHover(mx, my, bar.allX, bar.y, bar.allW, 16)) {
			this.controller.selectAllArmorSlots();
			playClick();
			return true;
		}
		ArmorSlot clickedPiece = armorPieceAt(mx, my);
		if (clickedPiece != null) {
			if (button == InputConstants.MOUSE_BUTTON_LEFT) {
				this.controller.toggleArmorSlotSelection(clickedPiece);
				playClick();
				return true;
			}
			if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
				this.controller.cyclePieceBaseMaterial(clickedPiece, true);
				playClick();
				return true;
			}
			if (button == InputConstants.MOUSE_BUTTON_MIDDLE) {
				this.controller.togglePieceVisibility(clickedPiece);
				playClick();
				return true;
			}
		}
		if (bar.matW > 0 && isHover(mx, my, bar.matX, bar.y, bar.matW, 16)) {
			if (button == InputConstants.MOUSE_BUTTON_LEFT
				|| button == InputConstants.MOUSE_BUTTON_RIGHT
				|| button == InputConstants.MOUSE_BUTTON_MIDDLE) {
				this.controller.cycleBaseMaterial(button == InputConstants.MOUSE_BUTTON_LEFT);
				playClick();
				return true;
			}
		}
		if (bar.clrW > 0 && button == InputConstants.MOUSE_BUTTON_LEFT && isHover(mx, my, bar.clrX, bar.y, bar.clrW, 16)) {
			this.controller.clearTrimOnTarget();
			playClick();
			return true;
		}

		if (button == InputConstants.MOUSE_BUTTON_LEFT) {
			if (isHover(mx, my, favX, btnY, 14, 14)) {
				this.onlyFavorites = !this.onlyFavorites;
				this.patternScrollOffset = 0;
				refreshFilter();
				playClick();
				return true;
			}
			if (isHover(mx, my, invX, btnY, 14, 14)) {
				this.onlyInInventory = !this.onlyInInventory;
				this.patternScrollOffset = 0;
				refreshFilter();
				playClick();
				return true;
			}
			if (isHover(mx, my, resetX, btnY, 14, 14)) {
				if (this.controller.hasPreviewOverride()) {
					this.controller.clearPreviewSelection();
					playClick();
				}
				return true;
			}

			TrimMaterialEntry material = materialAt(mx, my);
			if (material != null) {
				this.controller.selectMaterial(material.id());
				playClick();
				return true;
			}

			FooterBounds footer = footerBounds();
			if (isHover(mx, my, footer.putX, footer.y, footer.putW, footer.h)) {
				if (this.controller.executePutInSlots()) {
					playClick();
				}
				return true;
			}
			if (isHover(mx, my, footer.cmpX, footer.y, footer.cmpW, footer.h)) {
				handleCompareClick(false);
				playClick();
				return true;
			}
		} else if (button == InputConstants.MOUSE_BUTTON_MIDDLE || button == InputConstants.MOUSE_BUTTON_RIGHT) {
			FooterBounds footer = footerBounds();
			if (isHover(mx, my, footer.cmpX, footer.y, footer.cmpW, footer.h)) {
				handleCompareClick(true);
				playClick();
				return true;
			}
		}

		return true;
	}

	private void handleCompareClick(boolean clearOnly) {
		if (clearOnly) {
			this.pinnedPatternId = null;
			this.pinnedMaterialId = null;
			return;
		}
		String curPattern = this.controller.selectedPatternId();
		String curMaterial = this.controller.selectedMaterialId();
		if (this.pinnedPatternId == null || this.pinnedMaterialId == null) {
			if (curPattern != null && curMaterial != null) {
				this.pinnedPatternId = curPattern;
				this.pinnedMaterialId = curMaterial;
			}
			return;
		}
		String nextPattern = this.pinnedPatternId;
		String nextMaterial = this.pinnedMaterialId;
		if (curPattern != null && curMaterial != null) {
			this.pinnedPatternId = curPattern;
			this.pinnedMaterialId = curMaterial;
		}
		this.controller.selectTrimPair(nextPattern, nextMaterial);
	}

	public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
		if (!this.layout.panelVisible() || !isPointInside(mouseX, mouseY)) {
			return false;
		}

		// Quick-step patterns when scrolling over the closed dropdown button
		ListBounds box = dropdownSelectorBounds();
		if (isHover(mouseX, mouseY, box.x, box.y, box.w, box.h) && !this.filteredPatterns.isEmpty()) {
			int delta = scrollY > 0 ? -1 : 1;
			String curId = this.controller.selectedPatternId();
			int curIdx = -1;
			for (int i = 0; i < this.filteredPatterns.size(); i++) {
				if (Objects.equals(this.filteredPatterns.get(i).id(), curId)) {
					curIdx = i;
					break;
				}
			}
			int nextIdx = curIdx < 0
				? 0
				: Math.floorMod(curIdx + delta, this.filteredPatterns.size());
			this.controller.selectPattern(this.filteredPatterns.get(nextIdx).id());
			return true;
		}

		ListBounds mBounds = materialGridBounds();
		if (isHover(mouseX, mouseY, mBounds.x, mBounds.y, mBounds.w, mBounds.h)) {
			int cols = materialCols(mBounds.w);
			int visibleRows = visibleMaterialRows(mBounds.h);
			int totalRows = (this.controller.catalog().materials().size() + cols - 1) / Math.max(1, cols);
			int maxRowScroll = Math.max(0, totalRows - visibleRows);
			int delta = scrollY > 0 ? -1 : 1;
			this.materialScrollRow = Mth.clamp(this.materialScrollRow + delta, 0, maxRowScroll);
			return true;
		}
		return true;
	}

	public boolean keyPressed(KeyEvent event) {
		if (!this.layout.panelVisible()) {
			return false;
		}
		if (anyDropdownOpen() && event.isEscape()) {
			closeAllDropdowns();
			return true;
		}
		if (this.searchBox == null) {
			return false;
		}
		if (this.searchBox.keyPressed(event)) {
			return true;
		}
		return this.searchBox.capturesInput() && !event.isEscape();
	}

	public boolean charTyped(CharacterEvent event) {
		if (!this.layout.panelVisible() || this.searchBox == null) {
			return false;
		}
		return this.searchBox.charTyped(event);
	}

	public boolean preeditUpdated(PreeditEvent event) {
		if (!this.layout.panelVisible() || this.searchBox == null) {
			return false;
		}
		return this.searchBox.preeditUpdated(event);
	}

	private void scrollSelectedPatternIntoView() {
		String selectedId = this.controller.selectedPatternId();
		if (selectedId == null) {
			return;
		}
		int idx = -1;
		for (int i = 0; i < this.filteredPatterns.size(); i++) {
			if (Objects.equals(this.filteredPatterns.get(i).id(), selectedId)) {
				idx = i;
				break;
			}
		}
		if (idx >= 0) {
			int rows = visibleDropdownRows();
			if (idx < this.patternScrollOffset) {
				this.patternScrollOffset = idx;
			} else if (idx >= this.patternScrollOffset + rows) {
				this.patternScrollOffset = Math.max(0, idx - rows + 1);
			}
		}
	}

	private @Nullable TrimPatternEntry findPatternById(@Nullable String patternId) {
		if (patternId == null) {
			return null;
		}
		for (TrimPatternEntry entry : this.controller.catalog().patterns()) {
			if (Objects.equals(entry.id(), patternId)) {
				return entry;
			}
		}
		return null;
	}

	private @Nullable ArmorSlot armorPieceAt(double mx, double my) {
		PieceBarLayout bar = pieceBarLayout();
		if (my < bar.y || my >= bar.y + 16) {
			return null;
		}
		ArmorSlot[] slots = ArmorSlot.values();
		for (int i = 0; i < slots.length; i++) {
			int sx = bar.slotStartX + i * bar.slotStep;
			if (mx >= sx && mx < sx + 16) {
				return slots[i];
			}
		}
		return null;
	}

	private @Nullable TrimPatternEntry patternAtInDropdown(double mx, double my) {
		ListBounds bounds = dropdownPopupBounds();
		if (!isHover(mx, my, bounds.x + 2, bounds.y + 2, bounds.w - 4, bounds.h - 4)) {
			return null;
		}
		int row = ((int) my - (bounds.y + 2)) / ROW_HEIGHT;
		int idx = this.patternScrollOffset + row;
		if (row < 0 || row >= visibleDropdownRows() || idx < 0 || idx >= this.filteredPatterns.size()) {
			return null;
		}
		return this.filteredPatterns.get(idx);
	}

	private @Nullable UiTheme themeAtInDropdown(double mx, double my) {
		ListBounds bounds = themeDropdownPopupBounds();
		if (!isHover(mx, my, bounds.x + 2, bounds.y + 2, bounds.w - 4, bounds.h - 4)) {
			return null;
		}
		int row = ((int) my - (bounds.y + 2)) / ROW_HEIGHT;
		UiTheme[] themes = UiTheme.values();
		return row >= 0 && row < themes.length ? themes[row] : null;
	}

	private boolean isOverDropdownStar(double mx) {
		ListBounds bounds = dropdownPopupBounds();
		boolean hasBar = this.filteredPatterns.size() > visibleDropdownRows();
		int rowRight = bounds.x + bounds.w - 2 - (hasBar ? 7 : 0);
		return mx >= rowRight - 14 && mx <= rowRight;
	}

	private @Nullable TrimMaterialEntry materialAt(double mx, double my) {
		ListBounds bounds = materialGridBounds();
		if (!isHover(mx, my, bounds.x + 3, bounds.y + 3, bounds.w - 6, bounds.h - 6)) {
			return null;
		}
		int cols = materialCols(bounds.w);
		int visibleRows = visibleMaterialRows(bounds.h);
		int col = ((int) mx - (bounds.x + 3)) / MATERIAL_CELL_SIZE;
		int row = ((int) my - (bounds.y + 3)) / MATERIAL_CELL_SIZE;
		if (col < 0 || col >= cols || row < 0 || row >= visibleRows) {
			return null;
		}
		int idx = (this.materialScrollRow + row) * cols + col;
		List<TrimMaterialEntry> materials = this.controller.catalog().materials();
		return idx >= 0 && idx < materials.size() ? materials.get(idx) : null;
	}

	private @Nullable SavedArmorPreset savedPresetAtInDropdown(double mx, double my) {
		ListBounds bounds = savedDropdownPopupBounds();
		if (!isHover(mx, my, bounds.x + 2, bounds.y + 2, bounds.w - 4, bounds.h - 4)) {
			return null;
		}
		int row = ((int) my - (bounds.y + 2)) / ROW_HEIGHT;
		int idx = this.savedScrollOffset + row;
		List<SavedArmorPreset> presets = this.controller.favoriteArmorPresets();
		if (row < 0 || row >= visibleSavedDropdownRows() || idx < 0 || idx >= presets.size()) {
			return null;
		}
		return presets.get(idx);
	}

	private boolean isOverSavedDeleteButton(double mx) {
		ListBounds bounds = savedDropdownPopupBounds();
		boolean hasBar = this.controller.favoriteArmorPresets().size() > visibleSavedDropdownRows();
		int rowRight = bounds.x + bounds.w - 2 - (hasBar ? 7 : 0);
		return mx >= rowRight - 14 && mx <= rowRight;
	}

	private int visibleSavedDropdownRows() {
		ListBounds popup = savedDropdownPopupBounds();
		return Math.max(1, (popup.h - 4) / ROW_HEIGHT);
	}

	private int visibleDropdownRows() {
		ListBounds popup = dropdownPopupBounds();
		return Math.max(1, (popup.h - 4) / ROW_HEIGHT);
	}

	private int materialCols(int gridWidth) {
		return Math.max(1, (gridWidth - 6) / MATERIAL_CELL_SIZE);
	}

	private int visibleMaterialRows(int gridHeight) {
		return Math.max(1, (gridHeight - 6) / MATERIAL_CELL_SIZE);
	}

	private PieceBarLayout pieceBarLayout() {
		int x = this.layout.panelX() + 6;
		int y = this.layout.panelY() + 35;
		int innerW = this.layout.panelWidth() - 12;
		int allW = innerW >= 130 ? 24 : 20;
		int slotStartX = x + allW + 3;
		int slotStep = 17;
		int slotsEnd = slotStartX + 4 * slotStep;
		int remaining = x + innerW - slotsEnd;

		int matW = remaining >= 18 ? 16 : 0;
		int matX = x + innerW - matW - (remaining >= 36 ? 18 : 0);
		int clrW = remaining >= 36 ? 16 : 0;
		int clrX = x + innerW - clrW;

		return new PieceBarLayout(y, x, allW, slotStartX, slotStep, matX, matW, clrX, clrW);
	}

	private ListBounds dropdownSelectorBounds() {
		int x = this.layout.panelX() + 6;
		int y = this.layout.panelY() + 54;
		int w = this.layout.panelWidth() - 12;
		return new ListBounds(x, y, w, 18);
	}

	private ListBounds themeDropdownPopupBounds() {
		int x = this.layout.panelX();
		int y = this.layout.panelY();
		int w = this.layout.panelWidth();
		int popupW = Math.min(Math.max(92, w - 12), 130);
		int popupX = x + w - 6 - popupW;
		int popupY = y + 20;
		int popupH = UiTheme.values().length * ROW_HEIGHT + 4;
		return new ListBounds(popupX, popupY, popupW, popupH);
	}

	private ListBounds dropdownPopupBounds() {
		ListBounds selector = dropdownSelectorBounds();
		int count = this.filteredPatterns.isEmpty() ? 2 : this.filteredPatterns.size();
		int desiredRows = Math.min(MAX_DROPDOWN_ROWS, count);
		int desiredH = desiredRows * ROW_HEIGHT + 4;
		int screenH = Minecraft.getInstance().getWindow().getGuiScaledHeight();
		int popupY = selector.y + selector.h + 1;
		int availableBelow = Math.max(ROW_HEIGHT + 4, screenH - popupY - 4);
		int popupH = Math.min(desiredH, availableBelow);
		return new ListBounds(selector.x, popupY, selector.w, popupH);
	}

	private ListBounds materialGridBounds() {
		int x = this.layout.panelX() + 6;
		int y = this.layout.panelY() + 74;
		int w = this.layout.panelWidth() - 12;
		int h = Math.max(MATERIAL_CELL_SIZE + 6, this.layout.panelHeight() - 124);
		return new ListBounds(x, y, w, h);
	}

	private SavedBarBounds savedBarBounds() {
		int x = this.layout.panelX() + 6;
		int y = this.layout.panelY() + this.layout.panelHeight() - 46;
		int totalW = this.layout.panelWidth() - 12;
		int saveW = 18;
		int selW = Math.max(40, totalW - saveW - 2);
		return new SavedBarBounds(x, y, selW, x + selW + 2, saveW, 18);
	}

	private ListBounds savedDropdownPopupBounds() {
		SavedBarBounds bar = savedBarBounds();
		int count = this.controller.favoriteArmorPresets().size();
		int desiredRows = Math.min(6, count == 0 ? 2 : count);
		int desiredH = desiredRows * ROW_HEIGHT + 4;
		int screenH = Minecraft.getInstance().getWindow().getGuiScaledHeight();
		int belowY = bar.y + bar.h + 1;
		int availableBelow = screenH - belowY - 4;
		int availableAbove = bar.y - 4;
		int popupW = bar.selW + bar.saveW + 2;
		if (availableBelow >= desiredH || availableBelow >= availableAbove) {
			int popupH = Math.min(desiredH, Math.max(ROW_HEIGHT + 4, availableBelow));
			return new ListBounds(bar.selX, belowY, popupW, popupH);
		}
		int popupH = Math.min(desiredH, Math.max(ROW_HEIGHT + 4, availableAbove));
		return new ListBounds(bar.selX, bar.y - popupH - 1, popupW, popupH);
	}

	private FooterBounds footerBounds() {
		int x = this.layout.panelX() + 6;
		int y = this.layout.panelY() + this.layout.panelHeight() - 24;
		int totalW = this.layout.panelWidth() - 12;
		int cmpW = Math.max(44, (totalW - 3) * 41 / 100);
		int putW = totalW - cmpW - 3;
		return new FooterBounds(x, y, putW, x + putW + 3, cmpW, 17);
	}

	private static boolean isHover(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private static void playClick() {
		AbstractWidget.playButtonClickSound(Minecraft.getInstance().getSoundManager());
	}

	private record PieceBarLayout(
		int y,
		int allX,
		int allW,
		int slotStartX,
		int slotStep,
		int matX,
		int matW,
		int clrX,
		int clrW
	) {
	}

	private record SavedBarBounds(int selX, int y, int selW, int saveX, int saveW, int h) {
	}

	private record ListBounds(int x, int y, int w, int h) {
	}

	private record FooterBounds(int putX, int y, int putW, int cmpX, int cmpW, int h) {
	}
}
