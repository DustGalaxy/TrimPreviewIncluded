package com.trimpreviewincluded.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Pure planner that inspects smithing and player inventory slots and computes
 * safe container-click sequences to move matching template and material items.
 */
public final class InventorySlotPlanner {
	public static final int SMITHING_TEMPLATE_SLOT = 0;
	public static final int SMITHING_BASE_SLOT = 1;
	public static final int SMITHING_ADDITIONAL_SLOT = 2;
	public static final int SMITHING_RESULT_SLOT = 3;
	public static final int PLAYER_INVENTORY_START_SLOT = 4;

	private InventorySlotPlanner() {
	}

	public enum ClickAction {
		PICKUP,
		QUICK_MOVE
	}

	public record SlotSnapshot(
		int slotIndex,
		String itemId,
		int count,
		String providedTrimMaterialId
	) {
		public boolean isEmpty() {
			return this.itemId == null || this.itemId.isEmpty() || this.count <= 0;
		}
	}

	public record ClickStep(
		int slotIndex,
		int button,
		ClickAction action
	) {
	}

	public record TransferPlan(
		List<ClickStep> steps,
		boolean templateSatisfied,
		boolean materialSatisfied
	) {
		public boolean hasSteps() {
			return !this.steps.isEmpty();
		}
	}

	/**
	 * Builds a click plan to place the target template (in slot 0) and/or target trim material
	 * (in slot 2) from player inventory slots (indices >= 4).
	 */
	public static TransferPlan planTransfer(
		List<SlotSnapshot> slots,
		String targetTemplateItemId,
		String targetMaterialId
	) {
		SlotSnapshot templateSlot = findSlot(slots, SMITHING_TEMPLATE_SLOT);
		SlotSnapshot additionSlot = findSlot(slots, SMITHING_ADDITIONAL_SLOT);

		List<ClickStep> steps = new ArrayList<>();

		boolean templateSatisfied = false;
		if (targetTemplateItemId != null && !targetTemplateItemId.isEmpty()) {
			if (matchesTemplate(templateSlot, targetTemplateItemId)) {
				templateSatisfied = true;
			} else {
				SlotSnapshot invTemplate = findFirstInventorySlot(
					slots,
					s -> matchesTemplate(s, targetTemplateItemId)
				);
				if (invTemplate != null) {
					appendPlaceOneStep(steps, invTemplate, templateSlot, SMITHING_TEMPLATE_SLOT);
					templateSatisfied = true;
				}
			}
		}

		boolean materialSatisfied = false;
		if (targetMaterialId != null && !targetMaterialId.isEmpty()) {
			if (matchesMaterial(additionSlot, targetMaterialId)) {
				materialSatisfied = true;
			} else {
				SlotSnapshot invMaterial = findFirstInventorySlot(
					slots,
					s -> matchesMaterial(s, targetMaterialId)
				);
				if (invMaterial != null) {
					appendPlaceOneStep(steps, invMaterial, additionSlot, SMITHING_ADDITIONAL_SLOT);
					materialSatisfied = true;
				}
			}
		}

		return new TransferPlan(List.copyOf(steps), templateSatisfied, materialSatisfied);
	}

	private static void appendPlaceOneStep(
		List<ClickStep> steps,
		SlotSnapshot sourceSlot,
		SlotSnapshot targetSlot,
		int targetSlotIndex
	) {
		steps.add(new ClickStep(sourceSlot.slotIndex(), 0, ClickAction.PICKUP));
		if (targetSlot == null || targetSlot.isEmpty()) {
			if (sourceSlot.count() > 1) {
				steps.add(new ClickStep(targetSlotIndex, 1, ClickAction.PICKUP));
				steps.add(new ClickStep(sourceSlot.slotIndex(), 0, ClickAction.PICKUP));
			} else {
				steps.add(new ClickStep(targetSlotIndex, 0, ClickAction.PICKUP));
			}
		} else {
			steps.add(new ClickStep(targetSlotIndex, 0, ClickAction.PICKUP));
			steps.add(new ClickStep(sourceSlot.slotIndex(), 0, ClickAction.PICKUP));
		}
	}

	private static SlotSnapshot findSlot(List<SlotSnapshot> slots, int slotIndex) {
		for (SlotSnapshot slot : slots) {
			if (slot.slotIndex() == slotIndex) {
				return slot;
			}
		}
		return null;
	}

	private static SlotSnapshot findFirstInventorySlot(
		List<SlotSnapshot> slots,
		java.util.function.Predicate<SlotSnapshot> predicate
	) {
		for (SlotSnapshot slot : slots) {
			if (slot.slotIndex() >= PLAYER_INVENTORY_START_SLOT && !slot.isEmpty() && predicate.test(slot)) {
				return slot;
			}
		}
		return null;
	}

	public static boolean matchesTemplate(SlotSnapshot slot, String targetTemplateItemId) {
		return slot != null && !slot.isEmpty() && Objects.equals(slot.itemId(), targetTemplateItemId);
	}

	public static boolean matchesMaterial(SlotSnapshot slot, String targetMaterialId) {
		return slot != null && !slot.isEmpty() && Objects.equals(slot.providedTrimMaterialId(), targetMaterialId);
	}
}
