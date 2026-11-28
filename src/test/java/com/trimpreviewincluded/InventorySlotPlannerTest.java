package com.trimpreviewincluded;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.trimpreviewincluded.core.InventorySlotPlanner;
import com.trimpreviewincluded.core.InventorySlotPlanner.ClickAction;
import com.trimpreviewincluded.core.InventorySlotPlanner.ClickStep;
import com.trimpreviewincluded.core.InventorySlotPlanner.SlotSnapshot;
import com.trimpreviewincluded.core.InventorySlotPlanner.TransferPlan;
import java.util.List;
import org.junit.jupiter.api.Test;

class InventorySlotPlannerTest {
	@Test
	void placesSingleTemplateAndStackedMaterialIntoEmptySmithingSlots() {
		List<SlotSnapshot> slots = List.of(
			new SlotSnapshot(0, null, 0, null),
			new SlotSnapshot(1, "minecraft:netherite_chestplate", 1, null),
			new SlotSnapshot(2, null, 0, null),
			new SlotSnapshot(3, null, 0, null),
			new SlotSnapshot(4, "minecraft:silence_armor_trim_smithing_template", 1, null),
			new SlotSnapshot(5, "minecraft:diamond", 12, "minecraft:diamond")
		);

		TransferPlan plan = InventorySlotPlanner.planTransfer(
			slots,
			"minecraft:silence_armor_trim_smithing_template",
			"minecraft:diamond"
		);

		assertTrue(plan.templateSatisfied());
		assertTrue(plan.materialSatisfied());
		assertEquals(
			List.of(
				new ClickStep(4, 0, ClickAction.PICKUP),
				new ClickStep(0, 0, ClickAction.PICKUP),
				new ClickStep(5, 0, ClickAction.PICKUP),
				new ClickStep(2, 1, ClickAction.PICKUP),
				new ClickStep(5, 0, ClickAction.PICKUP)
			),
			plan.steps()
		);
	}

	@Test
	void skipsSlotsThatAlreadyHoldDesiredItems() {
		List<SlotSnapshot> slots = List.of(
			new SlotSnapshot(0, "minecraft:dune_armor_trim_smithing_template", 1, null),
			new SlotSnapshot(2, "minecraft:quartz", 3, "minecraft:quartz"),
			new SlotSnapshot(6, "minecraft:dune_armor_trim_smithing_template", 1, null)
		);

		TransferPlan plan = InventorySlotPlanner.planTransfer(
			slots,
			"minecraft:dune_armor_trim_smithing_template",
			"minecraft:quartz"
		);

		assertTrue(plan.templateSatisfied());
		assertTrue(plan.materialSatisfied());
		assertFalse(plan.hasSteps());
	}

	@Test
	void swapsExistingDifferentItemInSlotWithoutDropping() {
		List<SlotSnapshot> slots = List.of(
			new SlotSnapshot(0, "minecraft:coast_armor_trim_smithing_template", 1, null),
			new SlotSnapshot(2, null, 0, null),
			new SlotSnapshot(8, "minecraft:tide_armor_trim_smithing_template", 1, null)
		);

		TransferPlan plan = InventorySlotPlanner.planTransfer(
			slots,
			"minecraft:tide_armor_trim_smithing_template",
			"minecraft:emerald"
		);

		assertTrue(plan.templateSatisfied());
		assertFalse(plan.materialSatisfied());
		assertEquals(
			List.of(
				new ClickStep(8, 0, ClickAction.PICKUP),
				new ClickStep(0, 0, ClickAction.PICKUP),
				new ClickStep(8, 0, ClickAction.PICKUP)
			),
			plan.steps()
		);
	}
}
