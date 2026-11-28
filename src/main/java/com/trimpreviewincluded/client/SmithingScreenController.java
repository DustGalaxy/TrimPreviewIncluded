package com.trimpreviewincluded.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.trimpreviewincluded.TrimPreviewClientMod;
import com.trimpreviewincluded.client.ui.slate.SlateIcon;
import com.trimpreviewincluded.client.ui.slate.SlateTheme;
import com.trimpreviewincluded.config.ModConfig;
import com.trimpreviewincluded.core.ArmorLoadoutState;
import com.trimpreviewincluded.core.ArmorLoadoutState.ArmorSlot;
import com.trimpreviewincluded.core.ArmorLoadoutState.PieceConfig;
import com.trimpreviewincluded.core.ArmorSetMaterial;
import com.trimpreviewincluded.core.InventorySlotPlanner;
import com.trimpreviewincluded.core.PanelLayoutCalculator;
import com.trimpreviewincluded.core.PreviewCameraState;
import com.trimpreviewincluded.core.PreviewMode;
import com.trimpreviewincluded.core.PreviewModelType;
import com.trimpreviewincluded.core.SavedArmorPreset;
import com.trimpreviewincluded.core.SavedArmorPreset.SavedPiece;
import com.trimpreviewincluded.core.TrimMaterialEntry;
import com.trimpreviewincluded.core.TrimPatternEntry;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.PreeditEvent;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import org.jspecify.annotations.Nullable;

/**
 * Coordinates interactive 3D preview controls, toolbar toggles, worn armor & per-piece
 * customization, inventory matching, and the {@link TrimBrowserPanel} inside {@code SmithingScreen}.
 */
public final class SmithingScreenController {
	private static final int PREVIEW_LEFT_OFFSET = 121;
	private static final int PREVIEW_TOP_OFFSET = 20;
	private static final int PREVIEW_RIGHT_OFFSET = 161;
	private static final int PREVIEW_BOTTOM_OFFSET = 80;
	private static final int TOOLBAR_BTN_SIZE = 14;
	private static final int TOOLBAR_BTN_STEP = 16;
	private static final int TOOLBAR_PAD_X = 4;
	private static final int TOOLBAR_PAD_Y = 4;
	private static final long DOUBLE_CLICK_MS = 320L;

	private final Minecraft minecraft;
	private final SmithingMenu menu;
	private final PreviewCameraState camera = new PreviewCameraState();
	private final ArmorLoadoutState loadout = new ArmorLoadoutState();
	private final TrimBrowserPanel browserPanel;

	private RegistryTrimCatalog catalog;
	private PanelLayoutCalculator.Layout layout = PanelLayoutCalculator.calculate(0, 0, 176, 166, false);

	private @Nullable String selectedPatternId;
	private @Nullable String selectedMaterialId;
	private Set<String> availableTemplateItemIds = Set.of();
	private Set<String> availableMaterialIds = Set.of();

	private boolean draggingPreview = false;
	private int draggingPreviewButton = -1;
	private boolean previewMovedDuringDrag = false;
	private long lastPreviewClickTime = 0L;
	private boolean prevBaseHadItem = false;
	private boolean prevResultHadItem = false;

	public SmithingScreenController(Minecraft minecraft, SmithingMenu menu) {
		this.minecraft = minecraft;
		this.menu = menu;
		this.catalog = RegistryTrimCatalog.build(minecraft);
		this.browserPanel = new TrimBrowserPanel(this);
		refreshInventoryAvailability();
		syncSlotPresence();
	}

	public PanelLayoutCalculator.Layout computeAndApplyLayout(int screenWidth, int screenHeight, int imageWidth, int imageHeight) {
		boolean expanded = !config().panelCollapsed;
		this.layout = PanelLayoutCalculator.calculate(screenWidth, screenHeight, imageWidth, imageHeight, expanded);
		this.browserPanel.updateLayout(this.layout);
		return this.layout;
	}

	public EditBox buildSearchBox(Font font) {
		return this.browserPanel.createOrUpdateSearchBox(font, this.layout);
	}

	public void onTick() {
		detectCraftCompletion();
		refreshInventoryAvailability();
		this.browserPanel.tick();
	}

	public void onSlotChanged() {
		detectCraftCompletion();
		refreshInventoryAvailability();
	}

	private void detectCraftCompletion() {
		boolean baseHasItem = !this.menu.getSlot(InventorySlotPlanner.SMITHING_BASE_SLOT).getItem().isEmpty();
		boolean resultHasItem = !this.menu.getSlot(InventorySlotPlanner.SMITHING_RESULT_SLOT).getItem().isEmpty();
		if (this.prevBaseHadItem && this.prevResultHadItem && !baseHasItem && !resultHasItem) {
			clearPreviewSelection();
		}
		this.prevBaseHadItem = baseHasItem;
		this.prevResultHadItem = resultHasItem;
	}

	private void syncSlotPresence() {
		this.prevBaseHadItem = !this.menu.getSlot(InventorySlotPlanner.SMITHING_BASE_SLOT).getItem().isEmpty();
		this.prevResultHadItem = !this.menu.getSlot(InventorySlotPlanner.SMITHING_RESULT_SLOT).getItem().isEmpty();
	}

	public void refreshInventoryAvailability() {
		Set<String> templateItems = new HashSet<>();
		Set<String> materialIds = new HashSet<>();
		for (Slot slot : this.menu.slots) {
			ItemStack stack = slot.getItem();
			if (stack.isEmpty()) {
				continue;
			}
			String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
			templateItems.add(itemId);
			Holder<TrimMaterial> matHolder = stack.get(DataComponents.PROVIDES_TRIM_MATERIAL);
			if (matHolder != null) {
				matHolder.unwrapKey().ifPresent(key -> materialIds.add(key.identifier().toString()));
			}
		}
		boolean changed = !templateItems.equals(this.availableTemplateItemIds) || !materialIds.equals(this.availableMaterialIds);
		this.availableTemplateItemIds = Set.copyOf(templateItems);
		this.availableMaterialIds = Set.copyOf(materialIds);
		if (changed) {
			this.browserPanel.refreshFilter();
		}
	}

	public void renderPreviewEntity(
		GuiGraphicsExtractor graphics,
		ArmorStandRenderState vanillaStandState,
		int x0,
		int y0,
		int x1,
		int y1
	) {
		ModConfig cfg = config();
		ItemStack baseStack = this.menu.getSlot(InventorySlotPlanner.SMITHING_BASE_SLOT).getItem();
		ItemStack resultStack = this.menu.getSlot(InventorySlotPlanner.SMITHING_RESULT_SLOT).getItem();

		SmithingPreviewRenderer.render(
			this.minecraft,
			graphics,
			vanillaStandState,
			this.catalog,
			this.camera,
			cfg.modelType,
			cfg.previewMode,
			cfg.armorSetMaterial,
			cfg.showWornArmor,
			this.loadout,
			baseStack,
			resultStack,
			x0,
			y0,
			x1,
			y1
		);
	}

	public void renderBackgroundOverlays(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
		int xo = this.layout.smithingLeftPos();
		int yo = this.layout.smithingTopPos();

		// Subtle frame around interactive 3D preview box on hover/drag
		int px0 = xo + PREVIEW_LEFT_OFFSET;
		int py0 = yo + PREVIEW_TOP_OFFSET;
		int px1 = xo + PREVIEW_RIGHT_OFFSET;
		int py1 = yo + PREVIEW_BOTTOM_OFFSET;
		if (this.draggingPreview || isHover(mouseX, mouseY, px0, py0, px1 - px0, py1 - py0)) {
			graphics.outline(
				px0,
				py0,
				px1 - px0,
				py1 - py0,
				this.draggingPreview ? SlateTheme.ACCENT_CYAN : SlateTheme.BORDER_HOVER
			);
		}

		// Docked themed vertical control strip between SmithingScreen and Trims panel
		int stripX = this.layout.toolbarX();
		int stripY = this.layout.toolbarY();
		int stripW = this.layout.toolbarWidth();
		int stripH = this.layout.toolbarHeight();
		GuiStyle.drawThemedPanel(graphics, stripX, stripY, stripW, stripH);

		int btnX = stripX + TOOLBAR_PAD_X;
		int btnY = stripY + TOOLBAR_PAD_Y;
		ModConfig cfg = config();

		// 0. Panel collapse/expand toggle
		boolean expanded = !cfg.panelCollapsed;
		boolean toggleHover = isHover(mouseX, mouseY, btnX, btnY, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE);
		GuiStyle.drawThemedButton(graphics, btnX, btnY, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE, true, false, toggleHover, false);
		SlateIcon toggleIcon = expanded ? SlateIcon.CHEVRON_LEFT : SlateIcon.CHEVRON_RIGHT;
		toggleIcon.drawCentered(graphics, btnX, btnY, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE, toggleHover ? SlateTheme.ACCENT_CYAN : SlateTheme.TEXT_PRIMARY);

		// 1. Model toggle (Armor Stand / Player)
		int modelY = btnY + TOOLBAR_BTN_STEP;
		boolean modelHover = isHover(mouseX, mouseY, btnX, modelY, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE);
		boolean isPlayer = cfg.modelType == PreviewModelType.PLAYER;
		GuiStyle.drawThemedButton(graphics, btnX, modelY, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE, true, isPlayer, modelHover, false);
		if (isPlayer) {
			GuiStyle.drawPlayerOrFallbackHead(graphics, this.minecraft, btnX + 3, modelY + 3);
		} else {
			SlateIcon.ARMOR_STAND.drawCentered(graphics, btnX, modelY, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE, modelHover ? SlateTheme.ACCENT_CYAN : SlateTheme.TEXT_PRIMARY);
		}

		// 2. Worn Armor toggle
		int wornY = btnY + TOOLBAR_BTN_STEP * 2;
		boolean wornActive = cfg.previewMode == PreviewMode.SLOT_ITEM && cfg.showWornArmor;
		boolean wornHover = isHover(mouseX, mouseY, btnX, wornY, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE);
		GuiStyle.drawThemedButton(graphics, btnX, wornY, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE, true, wornActive, wornHover, false);
		GuiStyle.drawScaledItem(graphics, representativeWornArmorIcon(), btnX + 2.0f, wornY + 2.0f, 10.0f);

		// 3. Preview Mode toggle (Slot Item / Full Armor Set)
		int modeY = btnY + TOOLBAR_BTN_STEP * 3;
		boolean isFullSet = cfg.previewMode == PreviewMode.FULL_SET;
		boolean modeHover = isHover(mouseX, mouseY, btnX, modeY, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE);
		GuiStyle.drawThemedButton(graphics, btnX, modeY, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE, true, isFullSet, modeHover, false);
		SlateIcon modeIcon = isFullSet ? SlateIcon.FULL_SET : SlateIcon.SINGLE_SLOT;
		modeIcon.drawCentered(
			graphics,
			btnX,
			modeY,
			TOOLBAR_BTN_SIZE,
			TOOLBAR_BTN_SIZE,
			(isFullSet || modeHover) ? SlateTheme.ACCENT_CYAN : SlateTheme.TEXT_PRIMARY
		);

		// 4. Reset Camera
		int resetY = btnY + TOOLBAR_BTN_STEP * 4;
		boolean resetHover = isHover(mouseX, mouseY, btnX, resetY, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE);
		GuiStyle.drawThemedButton(graphics, btnX, resetY, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE, true, false, resetHover, false);
		SlateIcon.RESET.drawCentered(graphics, btnX, resetY, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE, resetHover ? SlateTheme.ACCENT_CYAN : SlateTheme.TEXT_PRIMARY);

		this.browserPanel.renderBackground(graphics, this.minecraft, font, mouseX, mouseY);
	}

	public void renderTooltips(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
		this.browserPanel.renderOverlay(graphics, font, mouseX, mouseY);

		if (this.browserPanel.isPointInsideDropdownOverlay(mouseX, mouseY)) {
			this.browserPanel.renderTooltips(graphics, font, mouseX, mouseY);
			return;
		}

		int btnX = this.layout.toolbarX() + TOOLBAR_PAD_X;
		int btnY = this.layout.toolbarY() + TOOLBAR_PAD_Y;
		ModConfig cfg = config();

		if (isHover(mouseX, mouseY, btnX, btnY, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE)) {
			boolean expanded = !cfg.panelCollapsed;
			graphics.setTooltipForNextFrame(
				font,
				Component.translatable(expanded ? "trim_preview_included.panel.toggle.close" : "trim_preview_included.panel.toggle.open"),
				mouseX,
				mouseY
			);
			return;
		}
		if (isHover(mouseX, mouseY, btnX, btnY + TOOLBAR_BTN_STEP, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE)) {
			graphics.setTooltipForNextFrame(font, Component.translatable(cfg.modelType.translationKey()), mouseX, mouseY);
			return;
		}
		if (isHover(mouseX, mouseY, btnX, btnY + TOOLBAR_BTN_STEP * 2, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE)) {
			boolean wornOn = cfg.previewMode == PreviewMode.SLOT_ITEM && cfg.showWornArmor;
			graphics.setTooltipForNextFrame(
				font,
				Component.translatable(wornOn ? "trim_preview_included.preview.worn_armor.on" : "trim_preview_included.preview.worn_armor.off"),
				mouseX,
				mouseY
			);
			return;
		}
		if (isHover(mouseX, mouseY, btnX, btnY + TOOLBAR_BTN_STEP * 3, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE)) {
			graphics.setTooltipForNextFrame(font, Component.translatable(cfg.previewMode.translationKey()), mouseX, mouseY);
			return;
		}
		if (isHover(mouseX, mouseY, btnX, btnY + TOOLBAR_BTN_STEP * 4, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE)) {
			graphics.setTooltipForNextFrame(font, Component.translatable("trim_preview_included.preview.reset_camera"), mouseX, mouseY);
			return;
		}

		if (isInsidePreviewBox(mouseX, mouseY) && !this.draggingPreview) {
			graphics.setTooltipForNextFrame(font, Component.translatable("trim_preview_included.preview.hint"), mouseX, mouseY);
			return;
		}

		this.browserPanel.renderTooltips(graphics, font, mouseX, mouseY);
	}

	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick, Runnable reinitScreen) {
		double mx = event.x();
		double my = event.y();
		int button = event.button();

		if (this.browserPanel.handleOverlayClick(event)) {
			return true;
		}

		int btnX = this.layout.toolbarX() + TOOLBAR_PAD_X;
		int btnY = this.layout.toolbarY() + TOOLBAR_PAD_Y;

		// Docked toolbar buttons
		if (button == InputConstants.MOUSE_BUTTON_LEFT && isHover(mx, my, btnX, btnY, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE)) {
			config().panelCollapsed = !config().panelCollapsed;
			TrimPreviewClientMod.configManager().save();
			playClick();
			reinitScreen.run();
			return true;
		}
		if (button == InputConstants.MOUSE_BUTTON_LEFT && isHover(mx, my, btnX, btnY + TOOLBAR_BTN_STEP, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE)) {
			config().modelType = config().modelType.next();
			TrimPreviewClientMod.configManager().save();
			playClick();
			return true;
		}
		if (button == InputConstants.MOUSE_BUTTON_LEFT && isHover(mx, my, btnX, btnY + TOOLBAR_BTN_STEP * 2, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE)) {
			toggleWornArmor();
			playClick();
			return true;
		}
		if (button == InputConstants.MOUSE_BUTTON_LEFT && isHover(mx, my, btnX, btnY + TOOLBAR_BTN_STEP * 3, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE)) {
			config().previewMode = config().previewMode.next();
			TrimPreviewClientMod.configManager().save();
			playClick();
			return true;
		}
		if ((button == InputConstants.MOUSE_BUTTON_LEFT || button == InputConstants.MOUSE_BUTTON_MIDDLE)
			&& isHover(mx, my, btnX, btnY + TOOLBAR_BTN_STEP * 4, TOOLBAR_BTN_SIZE, TOOLBAR_BTN_SIZE)) {
			this.camera.reset();
			playClick();
			return true;
		}
		if (this.layout.containsToolbarPoint(mx, my)) {
			return true;
		}

		// 3D Preview drag (LMB/MMB), double-click LMB reset, or single-click MMB reset
		if (isInsidePreviewBox(mx, my)
			&& (button == InputConstants.MOUSE_BUTTON_LEFT || button == InputConstants.MOUSE_BUTTON_MIDDLE)) {
			if (button == InputConstants.MOUSE_BUTTON_LEFT) {
				long now = Util.getMillis();
				if (doubleClick || (now - this.lastPreviewClickTime) < DOUBLE_CLICK_MS) {
					this.camera.reset();
					this.lastPreviewClickTime = 0L;
				} else {
					this.lastPreviewClickTime = now;
				}
			}
			this.draggingPreview = true;
			this.draggingPreviewButton = button;
			this.previewMovedDuringDrag = false;
			return true;
		}

		return this.browserPanel.mouseClicked(event, doubleClick);
	}

	public boolean mouseReleased(MouseButtonEvent event) {
		if (this.draggingPreview && event.button() == this.draggingPreviewButton) {
			if (this.draggingPreviewButton == InputConstants.MOUSE_BUTTON_MIDDLE && !this.previewMovedDuringDrag) {
				this.camera.reset();
				this.lastPreviewClickTime = 0L;
				playClick();
			}
			this.draggingPreview = false;
			this.draggingPreviewButton = -1;
			this.previewMovedDuringDrag = false;
			return true;
		}
		return false;
	}

	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (this.draggingPreview && event.button() == this.draggingPreviewButton) {
			if (Math.abs(dx) > 0.25 || Math.abs(dy) > 0.25) {
				this.previewMovedDuringDrag = true;
			}
			this.camera.rotate(dx, dy);
			return true;
		}
		return false;
	}

	public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
		if (this.browserPanel.handleOverlayScroll(mouseX, mouseY, scrollY)) {
			return true;
		}
		if (isInsidePreviewBox(mouseX, mouseY)) {
			this.camera.zoomBy(scrollY);
			return true;
		}
		return this.browserPanel.mouseScrolled(mouseX, mouseY, scrollY);
	}

	public boolean keyPressed(KeyEvent event) {
		return this.browserPanel.keyPressed(event);
	}

	public boolean charTyped(CharacterEvent event) {
		return this.browserPanel.charTyped(event);
	}

	public boolean preeditUpdated(PreeditEvent event) {
		return this.browserPanel.preeditUpdated(event);
	}

	public boolean isPointInsideUi(double mouseX, double mouseY) {
		return this.browserPanel.isPointInside(mouseX, mouseY)
			|| this.browserPanel.isPointInsideDropdownOverlay(mouseX, mouseY)
			|| this.layout.containsToolbarPoint(mouseX, mouseY)
			|| isInsidePreviewBox(mouseX, mouseY);
	}

	public void toggleWornArmor() {
		ModConfig cfg = config();
		if (cfg.previewMode == PreviewMode.FULL_SET) {
			cfg.previewMode = PreviewMode.SLOT_ITEM;
			cfg.showWornArmor = true;
			// Clear per-piece base material overrides so worn armor is revealed cleanly.
			for (ArmorSlot slot : ArmorSlot.values()) {
				this.loadout.piece(slot).setCustomMaterial(null);
			}
		} else {
			cfg.showWornArmor = !cfg.showWornArmor;
		}
		TrimPreviewClientMod.configManager().save();
	}

	public void cycleBaseMaterial(boolean forward) {
		ModConfig cfg = config();
		if (this.loadout.isAllSelected()) {
			cfg.armorSetMaterial = forward ? cfg.armorSetMaterial.next() : cfg.armorSetMaterial.previous();
			this.loadout.setMaterialOnTarget(null);
			if (cfg.previewMode != PreviewMode.FULL_SET) {
				cfg.previewMode = PreviewMode.FULL_SET;
			}
			TrimPreviewClientMod.configManager().save();
		} else {
			this.loadout.cycleMaterialOnTarget(cfg.armorSetMaterial, forward);
		}
	}

	public void cyclePieceBaseMaterial(ArmorSlot slot, boolean forward) {
		this.loadout.setActiveSlot(slot);
		this.loadout.cycleMaterialOnTarget(config().armorSetMaterial, forward);
		syncSelectionFromActiveSlot();
	}

	public void toggleArmorSlotSelection(ArmorSlot slot) {
		this.loadout.toggleSlotSelection(slot);
		syncSelectionFromActiveSlot();
	}

	public void selectAllArmorSlots() {
		this.loadout.selectAll();
	}

	public void togglePieceVisibility(ArmorSlot slot) {
		this.loadout.togglePieceVisibility(slot);
	}

	public void clearTrimOnTarget() {
		this.loadout.clearTrimOnTarget();
		if (this.loadout.isAllSelected() || !this.loadout.hasAnyOverride()) {
			this.selectedPatternId = null;
			this.selectedMaterialId = null;
		} else {
			syncSelectionFromActiveSlot();
		}
	}

	private void syncSelectionFromActiveSlot() {
		ArmorSlot active = this.loadout.activeSlot();
		if (active == null) {
			return;
		}
		PieceConfig cfg = this.loadout.piece(active);
		if (cfg.hasTrimOverride()) {
			this.selectedPatternId = cfg.trimPatternId();
			this.selectedMaterialId = cfg.trimMaterialId();
		}
	}

	public void selectPattern(String patternId) {
		this.selectedPatternId = patternId;
		if (this.selectedMaterialId == null) {
			this.selectedMaterialId = chooseDefaultMaterialId();
		}
		if (this.selectedMaterialId != null) {
			this.loadout.applyTrimToTarget(this.selectedPatternId, this.selectedMaterialId);
		}
	}

	public void selectMaterial(String materialId) {
		this.selectedMaterialId = materialId;
		if (this.selectedPatternId == null && !this.catalog.patterns().isEmpty()) {
			this.selectedPatternId = this.catalog.patterns().get(0).id();
		}
		if (this.selectedPatternId != null) {
			this.loadout.applyTrimToTarget(this.selectedPatternId, this.selectedMaterialId);
		}
	}

	public void selectTrimPair(String patternId, String materialId) {
		this.selectedPatternId = patternId;
		this.selectedMaterialId = materialId;
		this.loadout.applyTrimToTarget(patternId, materialId);
	}

	public void clearPreviewSelection() {
		this.selectedPatternId = null;
		this.selectedMaterialId = null;
		this.loadout.resetAll();
	}

	public boolean hasPreviewOverride() {
		return this.loadout.hasAnyOverride() || (this.selectedPatternId != null && this.selectedMaterialId != null);
	}

	public ArmorSetMaterial effectiveTargetMaterial() {
		ArmorSlot active = this.loadout.activeSlot();
		if (active != null && this.loadout.piece(active).customMaterial() != null) {
			return this.loadout.piece(active).customMaterial();
		}
		return config().armorSetMaterial;
	}

	public ItemStack resolveSlotIcon(ArmorSlot slot) {
		ModConfig cfg = config();
		ItemStack baseStack = this.menu.getSlot(InventorySlotPlanner.SMITHING_BASE_SLOT).getItem();
		ItemStack resultStack = this.menu.getSlot(InventorySlotPlanner.SMITHING_RESULT_SLOT).getItem();
		return SmithingPreviewRenderer.resolveSlotPieceStack(
			this.minecraft,
			this.catalog,
			slot,
			cfg.previewMode,
			cfg.armorSetMaterial,
			cfg.showWornArmor,
			this.loadout,
			baseStack,
			resultStack
		);
	}

	private ItemStack representativeWornArmorIcon() {
		if (this.minecraft.player != null) {
			for (ArmorSlot slot : new ArmorSlot[] {ArmorSlot.CHEST, ArmorSlot.HEAD, ArmorSlot.LEGS, ArmorSlot.FEET}) {
				ItemStack worn = this.minecraft.player.getItemBySlot(SmithingPreviewRenderer.toEquipmentSlot(slot));
				if (!worn.isEmpty()) {
					return worn;
				}
			}
		}
		return new ItemStack(Items.IRON_CHESTPLATE);
	}

	public void toggleFavoritePattern(String patternId) {
		Set<String> favs = config().favoritePatterns;
		if (favs.contains(patternId)) {
			favs.remove(patternId);
		} else {
			favs.add(patternId);
		}
		TrimPreviewClientMod.configManager().save();
	}

	public InventorySlotPlanner.TransferPlan computeTransferPlan() {
		String targetTemplateItemId = null;
		if (this.selectedPatternId != null) {
			for (TrimPatternEntry p : this.catalog.patterns()) {
				if (p.id().equals(this.selectedPatternId)) {
					targetTemplateItemId = p.templateItemId();
					break;
				}
			}
		}

		List<InventorySlotPlanner.SlotSnapshot> snapshots = new ArrayList<>(this.menu.slots.size());
		for (Slot slot : this.menu.slots) {
			ItemStack stack = slot.getItem();
			if (stack.isEmpty()) {
				snapshots.add(new InventorySlotPlanner.SlotSnapshot(slot.index, null, 0, null));
			} else {
				String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
				String matId = null;
				Holder<TrimMaterial> matHolder = stack.get(DataComponents.PROVIDES_TRIM_MATERIAL);
				if (matHolder != null) {
					matId = matHolder.unwrapKey().map(k -> k.identifier().toString()).orElse(null);
				}
				snapshots.add(new InventorySlotPlanner.SlotSnapshot(slot.index, itemId, stack.getCount(), matId));
			}
		}

		return InventorySlotPlanner.planTransfer(snapshots, targetTemplateItemId, this.selectedMaterialId);
	}

	public boolean executePutInSlots() {
		if (this.minecraft.player == null || this.minecraft.gameMode == null) {
			return false;
		}
		if (!this.menu.getCarried().isEmpty()) {
			return false;
		}
		InventorySlotPlanner.TransferPlan plan = computeTransferPlan();
		if (!plan.hasSteps()) {
			return false;
		}
		for (InventorySlotPlanner.ClickStep step : plan.steps()) {
			ContainerInput input = step.action() == InventorySlotPlanner.ClickAction.QUICK_MOVE
				? ContainerInput.QUICK_MOVE
				: ContainerInput.PICKUP;
			this.minecraft.gameMode.handleContainerInput(
				this.menu.containerId,
				step.slotIndex(),
				step.button(),
				input,
				this.minecraft.player
			);
		}
		refreshInventoryAvailability();
		return true;
	}

	private @Nullable String chooseDefaultMaterialId() {
		for (TrimMaterialEntry m : this.catalog.materials()) {
			if (this.availableMaterialIds.contains(m.id())) {
				return m.id();
			}
		}
		for (TrimMaterialEntry m : this.catalog.materials()) {
			if ("minecraft:diamond".equals(m.id())) {
				return m.id();
			}
		}
		return this.catalog.materials().isEmpty() ? null : this.catalog.materials().get(0).id();
	}

	private boolean isInsidePreviewBox(double mx, double my) {
		int xo = this.layout.smithingLeftPos();
		int yo = this.layout.smithingTopPos();
		return isHover(
			mx,
			my,
			xo + PREVIEW_LEFT_OFFSET,
			yo + PREVIEW_TOP_OFFSET,
			PREVIEW_RIGHT_OFFSET - PREVIEW_LEFT_OFFSET,
			PREVIEW_BOTTOM_OFFSET - PREVIEW_TOP_OFFSET
		);
	}

	public RegistryTrimCatalog catalog() {
		return this.catalog;
	}

	public ArmorLoadoutState loadout() {
		return this.loadout;
	}

	public @Nullable String selectedPatternId() {
		return this.selectedPatternId;
	}

	public @Nullable String selectedMaterialId() {
		return this.selectedMaterialId;
	}

	public Set<String> availableTemplateItemIds() {
		return this.availableTemplateItemIds;
	}

	public Set<String> availableMaterialIds() {
		return this.availableMaterialIds;
	}

	public Set<String> favoritePatternIds() {
		return config().favoritePatterns;
	}

	public List<SavedArmorPreset> favoriteArmorPresets() {
		return config().favoriteArmorPresets;
	}

	public SavedArmorPreset saveCurrentArmorToFavorites() {
		ArmorSetMaterial fallback = config().armorSetMaterial;
		ArmorSlot active = this.loadout.activeSlot();
		SavedArmorPreset candidate;

		if (active != null) {
			SavedPiece piece = snapshotEffectivePiece(active, fallback);
			String name = buildPresetName(true, active, Map.of(active, piece));
			candidate = new SavedArmorPreset(UUID.randomUUID().toString(), name, true, active, Map.of(active, piece));
		} else {
			Map<ArmorSlot, SavedPiece> map = new EnumMap<>(ArmorSlot.class);
			for (ArmorSlot slot : ArmorSlot.values()) {
				map.put(slot, snapshotEffectivePiece(slot, fallback));
			}
			String name = buildPresetName(false, null, map);
			candidate = new SavedArmorPreset(UUID.randomUUID().toString(), name, false, null, map);
		}

		for (SavedArmorPreset existing : config().favoriteArmorPresets) {
			if (existing.matchesConfiguration(candidate)) {
				return existing;
			}
		}

		config().favoriteArmorPresets.add(0, candidate);
		TrimPreviewClientMod.configManager().save();
		return candidate;
	}

	public void applySavedPreset(SavedArmorPreset preset) {
		this.loadout.applyPreset(preset);
		if (!preset.singlePiece) {
			config().previewMode = PreviewMode.FULL_SET;
			TrimPreviewClientMod.configManager().save();
		}
		ArmorSlot syncSlot = preset.singlePiece && preset.targetSlot != null ? preset.targetSlot : ArmorSlot.CHEST;
		PieceConfig cfg = this.loadout.piece(syncSlot);
		if (cfg.hasTrimOverride()) {
			this.selectedPatternId = cfg.trimPatternId();
			this.selectedMaterialId = cfg.trimMaterialId();
		} else {
			this.selectedPatternId = null;
			this.selectedMaterialId = null;
		}
	}

	public void deleteSavedPreset(String presetId) {
		config().favoriteArmorPresets.removeIf(p -> Objects.equals(p.id, presetId));
		TrimPreviewClientMod.configManager().save();
	}

	private SavedPiece snapshotEffectivePiece(ArmorSlot slot, ArmorSetMaterial fallback) {
		PieceConfig cfg = this.loadout.piece(slot);
		ArmorSetMaterial mat = cfg.customMaterial() != null ? cfg.customMaterial() : fallback;
		String patternId = cfg.trimPatternId();
		String materialId = cfg.trimMaterialId();

		// If no override is active, read trim/armor material from the live preview stack if present.
		ItemStack liveStack = resolveSlotIcon(slot);
		if (!liveStack.isEmpty()) {
			if (cfg.customMaterial() == null) {
				String itemId = BuiltInRegistries.ITEM.getKey(liveStack.getItem()).toString();
				ArmorSetMaterial inferred = inferSetMaterialFromItemId(itemId);
				if (inferred != null) {
					mat = inferred;
				}
			}
			if (patternId == null || materialId == null) {
				net.minecraft.world.item.equipment.trim.ArmorTrim liveTrim = liveStack.get(DataComponents.TRIM);
				if (liveTrim != null) {
					patternId = liveTrim.pattern().unwrapKey().map(k -> k.identifier().toString()).orElse(patternId);
					materialId = liveTrim.material().unwrapKey().map(k -> k.identifier().toString()).orElse(materialId);
				}
			}
		}

		return new SavedPiece(cfg.isVisible(), mat, patternId, materialId);
	}

	private String buildPresetName(boolean singlePiece, @Nullable ArmorSlot slot, Map<ArmorSlot, SavedPiece> pieces) {
		if (singlePiece && slot != null) {
			SavedPiece p = pieces.get(slot);
			String slotLabel = Component.translatable(slot.translationKey()).getString();
			return slotLabel + ": " + describePieceStyle(p);
		}
		SavedPiece first = pieces.get(ArmorSlot.HEAD);
		boolean uniform = first != null && pieces.values().stream().allMatch(p -> Objects.equals(p, first));
		if (uniform) {
			return describePieceStyle(first);
		}
		int visibleCount = (int) pieces.values().stream().filter(p -> p.visible).count();
		return describePieceStyle(first) + " (" + visibleCount + ")";
	}

	private String describePieceStyle(@Nullable SavedPiece piece) {
		if (piece == null || !piece.visible) {
			return Component.translatable("trim_preview_included.piece.hidden").getString();
		}
		String patName = null;
		if (piece.trimPatternId != null) {
			for (TrimPatternEntry p : this.catalog.patterns()) {
				if (p.id().equals(piece.trimPatternId)) {
					patName = p.displayName();
					break;
				}
			}
		}
		String matName = null;
		if (piece.trimMaterialId != null) {
			for (TrimMaterialEntry m : this.catalog.materials()) {
				if (m.id().equals(piece.trimMaterialId)) {
					matName = m.displayName();
					break;
				}
			}
		}
		if (patName != null && matName != null) {
			return shortenTrimLabel(patName) + " • " + shortenTrimLabel(matName);
		}
		if (piece.material != null) {
			return Component.translatable(piece.material.translationKey()).getString();
		}
		return "Armor";
	}

	private static String shortenTrimLabel(String raw) {
		String s = raw
			.replace(" Armor Trim", "")
			.replace(" Material", "")
			.replace("Отделка «", "")
			.replace("»", "")
			.trim();
		return s.isEmpty() ? raw : s;
	}

	private static @Nullable ArmorSetMaterial inferSetMaterialFromItemId(String itemId) {
		for (ArmorSetMaterial mat : ArmorSetMaterial.values()) {
			if (Objects.equals(mat.helmetItemId(), itemId)
				|| Objects.equals(mat.chestplateItemId(), itemId)
				|| Objects.equals(mat.leggingsItemId(), itemId)
				|| Objects.equals(mat.bootsItemId(), itemId)) {
				return mat;
			}
		}
		return null;
	}

	private static ModConfig config() {
		return TrimPreviewClientMod.configManager().config();
	}

	private static boolean isHover(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private static void playClick() {
		AbstractWidget.playButtonClickSound(Minecraft.getInstance().getSoundManager());
	}
}
