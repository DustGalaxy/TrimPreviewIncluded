package com.trimpreviewincluded.core;

import com.trimpreviewincluded.core.SavedArmorPreset.SavedPiece;
import java.util.EnumMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * Pure per-piece armor customization state allowing independent base material,
 * trim pattern/material, and visibility toggles for head, chest, legs, and feet.
 */
public final class ArmorLoadoutState {
	public enum ArmorSlot {
		HEAD("head", "trim_preview_included.piece.head", "minecraft:iron_helmet"),
		CHEST("chest", "trim_preview_included.piece.chest", "minecraft:iron_chestplate"),
		LEGS("legs", "trim_preview_included.piece.legs", "minecraft:iron_leggings"),
		FEET("feet", "trim_preview_included.piece.feet", "minecraft:iron_boots");

		private final String id;
		private final String translationKey;
		private final String placeholderItemId;

		ArmorSlot(String id, String translationKey, String placeholderItemId) {
			this.id = id;
			this.translationKey = translationKey;
			this.placeholderItemId = placeholderItemId;
		}

		public String id() {
			return this.id;
		}

		public String translationKey() {
			return this.translationKey;
		}

		public String placeholderItemId() {
			return this.placeholderItemId;
		}
	}

	public static final class PieceConfig {
		private boolean visible = true;
		private @Nullable ArmorSetMaterial customMaterial;
		private @Nullable String trimPatternId;
		private @Nullable String trimMaterialId;

		public boolean isVisible() {
			return this.visible;
		}

		public void setVisible(boolean visible) {
			this.visible = visible;
		}

		public @Nullable ArmorSetMaterial customMaterial() {
			return this.customMaterial;
		}

		public void setCustomMaterial(@Nullable ArmorSetMaterial customMaterial) {
			this.customMaterial = customMaterial;
		}

		public @Nullable String trimPatternId() {
			return this.trimPatternId;
		}

		public @Nullable String trimMaterialId() {
			return this.trimMaterialId;
		}

		public void setTrim(@Nullable String patternId, @Nullable String materialId) {
			this.trimPatternId = patternId;
			this.trimMaterialId = materialId;
		}

		public boolean hasTrimOverride() {
			return this.trimPatternId != null && this.trimMaterialId != null;
		}

		public boolean hasAnyOverride() {
			return !this.visible || this.customMaterial != null || hasTrimOverride();
		}

		public void reset() {
			this.visible = true;
			this.customMaterial = null;
			this.trimPatternId = null;
			this.trimMaterialId = null;
		}
	}

	private final Map<ArmorSlot, PieceConfig> pieces = new EnumMap<>(ArmorSlot.class);
	private @Nullable ArmorSlot activeSlot = null; // null == ALL pieces

	public ArmorLoadoutState() {
		for (ArmorSlot slot : ArmorSlot.values()) {
			this.pieces.put(slot, new PieceConfig());
		}
	}

	public PieceConfig piece(ArmorSlot slot) {
		return this.pieces.get(slot);
	}

	public @Nullable ArmorSlot activeSlot() {
		return this.activeSlot;
	}

	public boolean isAllSelected() {
		return this.activeSlot == null;
	}

	public void selectAll() {
		this.activeSlot = null;
	}

	/**
	 * Selects a single armor slot for editing, or toggles back to ALL if already selected.
	 */
	public void toggleSlotSelection(ArmorSlot slot) {
		this.activeSlot = (this.activeSlot == slot) ? null : slot;
	}

	public void setActiveSlot(@Nullable ArmorSlot slot) {
		this.activeSlot = slot;
	}

	public void applyTrimToTarget(@Nullable String patternId, @Nullable String materialId) {
		if (this.activeSlot == null) {
			for (PieceConfig cfg : this.pieces.values()) {
				cfg.setTrim(patternId, materialId);
			}
		} else {
			this.pieces.get(this.activeSlot).setTrim(patternId, materialId);
		}
	}

	public void clearTrimOnTarget() {
		applyTrimToTarget(null, null);
	}

	public void cycleMaterialOnTarget(ArmorSetMaterial fallbackDefault, boolean forward) {
		if (this.activeSlot == null) {
			ArmorSetMaterial next = forward ? fallbackDefault.next() : fallbackDefault.previous();
			for (PieceConfig cfg : this.pieces.values()) {
				cfg.setCustomMaterial(next);
			}
		} else {
			PieceConfig cfg = this.pieces.get(this.activeSlot);
			ArmorSetMaterial current = cfg.customMaterial() != null ? cfg.customMaterial() : fallbackDefault;
			cfg.setCustomMaterial(forward ? current.next() : current.previous());
		}
	}

	public void setMaterialOnTarget(@Nullable ArmorSetMaterial material) {
		if (this.activeSlot == null) {
			for (PieceConfig cfg : this.pieces.values()) {
				cfg.setCustomMaterial(material);
			}
		} else {
			this.pieces.get(this.activeSlot).setCustomMaterial(material);
		}
	}

	public void togglePieceVisibility(ArmorSlot slot) {
		PieceConfig cfg = this.pieces.get(slot);
		cfg.setVisible(!cfg.isVisible());
	}

	public boolean hasAnyOverride() {
		for (PieceConfig cfg : this.pieces.values()) {
			if (cfg.hasAnyOverride()) {
				return true;
			}
		}
		return false;
	}

	public void resetAll() {
		for (PieceConfig cfg : this.pieces.values()) {
			cfg.reset();
		}
		this.activeSlot = null;
	}

	/**
	 * Captures the currently focused piece (or all 4 pieces when ALL is active) into a {@link SavedArmorPreset}.
	 */
	public SavedArmorPreset capturePreset(String id, String name, ArmorSetMaterial fallbackMaterial) {
		Map<ArmorSlot, SavedPiece> snapshot = new EnumMap<>(ArmorSlot.class);
		if (this.activeSlot != null) {
			PieceConfig cfg = this.pieces.get(this.activeSlot);
			ArmorSetMaterial mat = cfg.customMaterial() != null ? cfg.customMaterial() : fallbackMaterial;
			snapshot.put(
				this.activeSlot,
				new SavedPiece(cfg.isVisible(), mat, cfg.trimPatternId(), cfg.trimMaterialId())
			);
			return new SavedArmorPreset(id, name, true, this.activeSlot, snapshot);
		}

		for (ArmorSlot slot : ArmorSlot.values()) {
			PieceConfig cfg = this.pieces.get(slot);
			ArmorSetMaterial mat = cfg.customMaterial() != null ? cfg.customMaterial() : fallbackMaterial;
			snapshot.put(
				slot,
				new SavedPiece(cfg.isVisible(), mat, cfg.trimPatternId(), cfg.trimMaterialId())
			);
		}
		return new SavedArmorPreset(id, name, false, null, snapshot);
	}

	/**
	 * Applies a saved single-piece or full-set preset onto this loadout.
	 */
	public void applyPreset(SavedArmorPreset preset) {
		if (preset == null || preset.pieces == null) {
			return;
		}
		if (preset.singlePiece && preset.targetSlot != null) {
			SavedPiece saved = preset.pieces.get(preset.targetSlot);
			if (saved != null) {
				PieceConfig cfg = this.pieces.get(preset.targetSlot);
				cfg.setVisible(saved.visible);
				cfg.setCustomMaterial(saved.material);
				cfg.setTrim(saved.trimPatternId, saved.trimMaterialId);
				this.activeSlot = preset.targetSlot;
			}
			return;
		}

		for (ArmorSlot slot : ArmorSlot.values()) {
			PieceConfig cfg = this.pieces.get(slot);
			SavedPiece saved = preset.pieces.get(slot);
			if (saved != null) {
				cfg.setVisible(saved.visible);
				cfg.setCustomMaterial(saved.material);
				cfg.setTrim(saved.trimPatternId, saved.trimMaterialId);
			} else {
				cfg.reset();
			}
		}
		this.activeSlot = null;
	}

	/**
	 * Resolves the item ID for a given {@link ArmorSlot} and {@link ArmorSetMaterial},
	 * returning {@code null} if that material has no piece in that slot (e.g. Turtle leggings).
	 */
	public static @Nullable String itemIdForSlot(ArmorSetMaterial material, ArmorSlot slot) {
		return switch (slot) {
			case HEAD -> material.helmetItemId();
			case CHEST -> material.chestplateItemId();
			case LEGS -> material.leggingsItemId();
			case FEET -> material.bootsItemId();
		};
	}
}
