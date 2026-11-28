package com.trimpreviewincluded.core;

import com.trimpreviewincluded.core.ArmorLoadoutState.ArmorSlot;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Serializable favorite armor preset representing either a single customized armor piece
 * or a full 4-piece outfit.
 */
public final class SavedArmorPreset {
	public String id = "";
	public String name = "";
	public boolean singlePiece = false;
	public @Nullable ArmorSlot targetSlot;
	public Map<ArmorSlot, SavedPiece> pieces = new EnumMap<>(ArmorSlot.class);

	public SavedArmorPreset() {
	}

	public SavedArmorPreset(
		String id,
		String name,
		boolean singlePiece,
		@Nullable ArmorSlot targetSlot,
		Map<ArmorSlot, SavedPiece> pieces
	) {
		this.id = id;
		this.name = name;
		this.singlePiece = singlePiece;
		this.targetSlot = targetSlot;
		this.pieces = new EnumMap<>(ArmorSlot.class);
		if (pieces != null) {
			this.pieces.putAll(pieces);
		}
	}

	public void sanitize() {
		if (this.id == null) {
			this.id = "";
		}
		if (this.name == null || this.name.isBlank()) {
			this.name = "Preset";
		}
		if (this.pieces == null) {
			this.pieces = new EnumMap<>(ArmorSlot.class);
		}
		this.pieces.values().removeIf(Objects::isNull);
	}

	public boolean matchesConfiguration(SavedArmorPreset other) {
		return other != null
			&& this.singlePiece == other.singlePiece
			&& this.targetSlot == other.targetSlot
			&& Objects.equals(this.pieces, other.pieces);
	}

	public static final class SavedPiece {
		public boolean visible = true;
		public @Nullable ArmorSetMaterial material;
		public @Nullable String trimPatternId;
		public @Nullable String trimMaterialId;

		public SavedPiece() {
		}

		public SavedPiece(
			boolean visible,
			@Nullable ArmorSetMaterial material,
			@Nullable String trimPatternId,
			@Nullable String trimMaterialId
		) {
			this.visible = visible;
			this.material = material;
			this.trimPatternId = trimPatternId;
			this.trimMaterialId = trimMaterialId;
		}

		@Override
		public boolean equals(Object obj) {
			if (this == obj) {
				return true;
			}
			if (!(obj instanceof SavedPiece other)) {
				return false;
			}
			return this.visible == other.visible
				&& this.material == other.material
				&& Objects.equals(this.trimPatternId, other.trimPatternId)
				&& Objects.equals(this.trimMaterialId, other.trimMaterialId);
		}

		@Override
		public int hashCode() {
			return Objects.hash(this.visible, this.material, this.trimPatternId, this.trimMaterialId);
		}
	}
}
