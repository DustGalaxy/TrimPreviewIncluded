package com.trimpreviewincluded;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.trimpreviewincluded.core.ArmorLoadoutState;
import com.trimpreviewincluded.core.ArmorLoadoutState.ArmorSlot;
import com.trimpreviewincluded.core.ArmorSetMaterial;
import com.trimpreviewincluded.core.SavedArmorPreset;
import org.junit.jupiter.api.Test;

class ArmorLoadoutStateTest {
	@Test
	void appliesTrimsAndBaseMaterialsToSingleOrAllSlots() {
		ArmorLoadoutState loadout = new ArmorLoadoutState();
		assertTrue(loadout.isAllSelected());

		loadout.applyTrimToTarget("minecraft:silence", "minecraft:diamond");
		for (ArmorSlot slot : ArmorSlot.values()) {
			assertEquals("minecraft:silence", loadout.piece(slot).trimPatternId());
			assertEquals("minecraft:diamond", loadout.piece(slot).trimMaterialId());
		}

		// Focus only HEAD and customize its trim and base armor material independently
		loadout.toggleSlotSelection(ArmorSlot.HEAD);
		assertEquals(ArmorSlot.HEAD, loadout.activeSlot());
		loadout.applyTrimToTarget("minecraft:eye", "minecraft:gold");
		loadout.cycleMaterialOnTarget(ArmorSetMaterial.NETHERITE, true);

		assertEquals("minecraft:eye", loadout.piece(ArmorSlot.HEAD).trimPatternId());
		assertEquals("minecraft:gold", loadout.piece(ArmorSlot.HEAD).trimMaterialId());
		assertEquals(ArmorSetMaterial.DIAMOND, loadout.piece(ArmorSlot.HEAD).customMaterial());

		// Chestplate keeps its previous trim and has no per-piece material override
		assertEquals("minecraft:silence", loadout.piece(ArmorSlot.CHEST).trimPatternId());
		assertNull(loadout.piece(ArmorSlot.CHEST).customMaterial());

		// Clicking HEAD again returns to ALL
		loadout.toggleSlotSelection(ArmorSlot.HEAD);
		assertTrue(loadout.isAllSelected());
	}

	@Test
	void togglesVisibilityAndResetsCleanly() {
		ArmorLoadoutState loadout = new ArmorLoadoutState();
		loadout.togglePieceVisibility(ArmorSlot.FEET);
		assertFalse(loadout.piece(ArmorSlot.FEET).isVisible());
		assertTrue(loadout.piece(ArmorSlot.HEAD).isVisible());
		assertTrue(loadout.hasAnyOverride());

		loadout.toggleSlotSelection(ArmorSlot.HEAD);
		loadout.applyTrimToTarget("minecraft:ward", "minecraft:emerald");
		loadout.clearTrimOnTarget();
		assertFalse(loadout.piece(ArmorSlot.HEAD).hasTrimOverride());

		loadout.resetAll();
		assertTrue(loadout.isAllSelected());
		assertTrue(loadout.piece(ArmorSlot.FEET).isVisible());
		assertFalse(loadout.hasAnyOverride());
	}

	@Test
	void capturesAndAppliesSinglePieceAndFullSetPresets() {
		ArmorLoadoutState loadout = new ArmorLoadoutState();
		loadout.toggleSlotSelection(ArmorSlot.CHEST);
		loadout.setMaterialOnTarget(ArmorSetMaterial.GOLD);
		loadout.applyTrimToTarget("minecraft:eye", "minecraft:lapis");

		SavedArmorPreset chestPreset = loadout.capturePreset("p1", "Chest: Eye", ArmorSetMaterial.NETHERITE);
		assertTrue(chestPreset.singlePiece);
		assertEquals(ArmorSlot.CHEST, chestPreset.targetSlot);

		loadout.resetAll();
		loadout.applyPreset(chestPreset);
		assertEquals(ArmorSlot.CHEST, loadout.activeSlot());
		assertEquals(ArmorSetMaterial.GOLD, loadout.piece(ArmorSlot.CHEST).customMaterial());
		assertEquals("minecraft:eye", loadout.piece(ArmorSlot.CHEST).trimPatternId());
		assertEquals("minecraft:lapis", loadout.piece(ArmorSlot.CHEST).trimMaterialId());

		loadout.selectAll();
		loadout.applyTrimToTarget("minecraft:silence", "minecraft:diamond");
		loadout.toggleSlotSelection(ArmorSlot.CHEST);
		loadout.applyTrimToTarget("minecraft:eye", "minecraft:lapis");
		loadout.selectAll();
		SavedArmorPreset fullPreset = loadout.capturePreset("p2", "Mixed Silence", ArmorSetMaterial.DIAMOND);
		assertFalse(fullPreset.singlePiece);
		assertEquals(4, fullPreset.pieces.size());

		loadout.resetAll();
		loadout.applyPreset(fullPreset);
		assertTrue(loadout.isAllSelected());
		assertEquals("minecraft:silence", loadout.piece(ArmorSlot.HEAD).trimPatternId());
		assertEquals("minecraft:eye", loadout.piece(ArmorSlot.CHEST).trimPatternId());
	}
}
