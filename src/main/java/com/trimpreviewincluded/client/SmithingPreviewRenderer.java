package com.trimpreviewincluded.client;

import com.trimpreviewincluded.core.ArmorLoadoutState;
import com.trimpreviewincluded.core.ArmorLoadoutState.ArmorSlot;
import com.trimpreviewincluded.core.ArmorLoadoutState.PieceConfig;
import com.trimpreviewincluded.core.ArmorSetMaterial;
import com.trimpreviewincluded.core.PreviewCameraState;
import com.trimpreviewincluded.core.PreviewMode;
import com.trimpreviewincluded.core.PreviewModelType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Renders either the Armor Stand or the local Player entity inside the SmithingScreen
 * 3D preview box with interactive camera rotation, zoom, worn armor, and per-piece overrides.
 */
public final class SmithingPreviewRenderer {
	private static final float BASE_ENTITY_SCALE = 25.0f;
	private static final float ARMOR_STAND_HALF_HEIGHT = 1.0f;

	private SmithingPreviewRenderer() {
	}

	public static void render(
		Minecraft minecraft,
		GuiGraphicsExtractor graphics,
		ArmorStandRenderState vanillaStandState,
		RegistryTrimCatalog catalog,
		PreviewCameraState camera,
		PreviewModelType modelType,
		PreviewMode previewMode,
		ArmorSetMaterial setMaterial,
		boolean showWornArmor,
		ArmorLoadoutState loadout,
		ItemStack slotBaseStack,
		ItemStack slotResultStack,
		int x0,
		int y0,
		int x1,
		int y1
	) {
		EntityRenderState renderState;
		float halfHeight;

		if (modelType == PreviewModelType.PLAYER && minecraft.player != null) {
			AvatarRenderState playerState = extractNeutralPlayerState(minecraft, minecraft.player);
			if (playerState != null) {
				populateEquipment(
					minecraft,
					playerState,
					catalog,
					previewMode,
					setMaterial,
					showWornArmor,
					loadout,
					slotBaseStack,
					slotResultStack
				);
				renderState = playerState;
				halfHeight = playerState.boundingBoxHeight / 2.0f + 0.0625f;
			} else {
				prepareArmorStand(
					minecraft,
					vanillaStandState,
					catalog,
					previewMode,
					setMaterial,
					showWornArmor,
					loadout,
					slotBaseStack,
					slotResultStack
				);
				renderState = vanillaStandState;
				halfHeight = ARMOR_STAND_HALF_HEIGHT;
			}
		} else {
			prepareArmorStand(
				minecraft,
				vanillaStandState,
				catalog,
				previewMode,
				setMaterial,
				showWornArmor,
				loadout,
				slotBaseStack,
				slotResultStack
			);
			renderState = vanillaStandState;
			halfHeight = ARMOR_STAND_HALF_HEIGHT;
		}

		Quaternionf rotation = camera.computeRotationQuaternion();
		Vector3f translation = camera.computeCenteredTranslation(halfHeight);
		float scale = BASE_ENTITY_SCALE * camera.zoom();

		graphics.entity(renderState, scale, translation, rotation, null, x0, y0, x1, y1);
	}

	public static ItemStack resolveSlotPieceStack(
		Minecraft minecraft,
		RegistryTrimCatalog catalog,
		ArmorSlot armorSlot,
		PreviewMode previewMode,
		ArmorSetMaterial setMaterial,
		boolean showWornArmor,
		ArmorLoadoutState loadout,
		ItemStack slotBaseStack,
		ItemStack slotResultStack
	) {
		PieceConfig cfg = loadout.piece(armorSlot);
		if (!cfg.isVisible()) {
			return ItemStack.EMPTY;
		}

		ArmorTrim pieceTrim = catalog.buildTrim(cfg.trimPatternId(), cfg.trimMaterialId());

		if (cfg.customMaterial() != null) {
			return RegistryTrimCatalog.createArmorPiece(
				ArmorLoadoutState.itemIdForSlot(cfg.customMaterial(), armorSlot),
				pieceTrim
			);
		}

		if (previewMode == PreviewMode.FULL_SET) {
			return RegistryTrimCatalog.createArmorPiece(
				ArmorLoadoutState.itemIdForSlot(setMaterial, armorSlot),
				pieceTrim
			);
		}

		// SLOT_ITEM mode: check if the smithing table input/result targets this slot.
		EquipmentSlot targetEquipSlot = toEquipmentSlot(armorSlot);
		ItemStack smithingCandidate = pickSmithingSlotCandidate(slotBaseStack, slotResultStack, pieceTrim != null);
		if (!smithingCandidate.isEmpty()) {
			Equippable eq = smithingCandidate.get(DataComponents.EQUIPPABLE);
			if (eq != null && eq.slot() == targetEquipSlot) {
				return pieceTrim != null
					? RegistryTrimCatalog.applyPreviewTrim(smithingCandidate, pieceTrim)
					: smithingCandidate.copy();
			}
		}

		if (showWornArmor && minecraft.player != null) {
			ItemStack worn = minecraft.player.getItemBySlot(targetEquipSlot);
			if (!worn.isEmpty()) {
				return pieceTrim != null
					? RegistryTrimCatalog.applyPreviewTrim(worn, pieceTrim)
					: worn.copy();
			}
		}

		return ItemStack.EMPTY;
	}

	private static @Nullable AvatarRenderState extractNeutralPlayerState(Minecraft minecraft, AbstractClientPlayer player) {
		EntityRenderDispatcher dispatcher = minecraft.getEntityRenderDispatcher();
		EntityRenderer<? super AbstractClientPlayer, ?> renderer = dispatcher.getRenderer(player);
		EntityRenderState state = renderer.createRenderState(player, 1.0f);
		state.shadowPieces.clear();
		state.outlineColor = 0;

		if (!(state instanceof AvatarRenderState avatar)) {
			return null;
		}

		avatar.bodyRot = 180.0f;
		avatar.yRot = 0.0f;
		avatar.xRot = 0.0f;
		avatar.isCrouching = false;
		avatar.isFallFlying = false;
		avatar.isVisuallySwimming = false;
		avatar.isPassenger = false;
		avatar.isUsingItem = false;
		avatar.swimAmount = 0.0f;
		avatar.walkAnimationPos = 0.0f;
		avatar.walkAnimationSpeed = 0.0f;
		avatar.capeFlap = 0.0f;
		avatar.capeLean = 0.0f;
		avatar.capeLean2 = 0.0f;

		avatar.boundingBoxWidth /= avatar.scale;
		avatar.boundingBoxHeight /= avatar.scale;
		avatar.scale = 1.0f;
		return avatar;
	}

	private static void prepareArmorStand(
		Minecraft minecraft,
		ArmorStandRenderState stand,
		RegistryTrimCatalog catalog,
		PreviewMode previewMode,
		ArmorSetMaterial setMaterial,
		boolean showWornArmor,
		ArmorLoadoutState loadout,
		ItemStack slotBaseStack,
		ItemStack slotResultStack
	) {
		stand.bodyRot = 180.0f;
		stand.yRot = 0.0f;
		stand.xRot = 0.0f;
		stand.wiggle = 0.0f;
		populateEquipment(
			minecraft,
			stand,
			catalog,
			previewMode,
			setMaterial,
			showWornArmor,
			loadout,
			slotBaseStack,
			slotResultStack
		);
	}

	private static void populateEquipment(
		Minecraft minecraft,
		HumanoidRenderState state,
		RegistryTrimCatalog catalog,
		PreviewMode previewMode,
		ArmorSetMaterial setMaterial,
		boolean showWornArmor,
		ArmorLoadoutState loadout,
		ItemStack slotBaseStack,
		ItemStack slotResultStack
	) {
		state.leftHandItemStack = ItemStack.EMPTY;
		state.leftHandItemState.clear();
		state.rightHandItemStack = ItemStack.EMPTY;
		state.rightHandItemState.clear();
		state.headEquipment = ItemStack.EMPTY;
		state.headItem.clear();
		state.chestEquipment = ItemStack.EMPTY;
		state.legsEquipment = ItemStack.EMPTY;
		state.feetEquipment = ItemStack.EMPTY;

		if (state instanceof AvatarRenderState avatar) {
			avatar.heldOnHead.clear();
		}

		ItemStack headStack = resolveSlotPieceStack(
			minecraft, catalog, ArmorSlot.HEAD, previewMode, setMaterial, showWornArmor, loadout, slotBaseStack, slotResultStack
		);
		applyHeadStack(minecraft, state, headStack);

		state.chestEquipment = resolveSlotPieceStack(
			minecraft, catalog, ArmorSlot.CHEST, previewMode, setMaterial, showWornArmor, loadout, slotBaseStack, slotResultStack
		);
		state.legsEquipment = resolveSlotPieceStack(
			minecraft, catalog, ArmorSlot.LEGS, previewMode, setMaterial, showWornArmor, loadout, slotBaseStack, slotResultStack
		);
		state.feetEquipment = resolveSlotPieceStack(
			minecraft, catalog, ArmorSlot.FEET, previewMode, setMaterial, showWornArmor, loadout, slotBaseStack, slotResultStack
		);

		// Non-armor smithing items (tools, shields, etc.) render in left hand in SLOT_ITEM mode.
		if (previewMode == PreviewMode.SLOT_ITEM) {
			ItemStack smithingCandidate = pickSmithingSlotCandidate(slotBaseStack, slotResultStack, loadout.hasAnyOverride());
			if (!smithingCandidate.isEmpty()) {
				Equippable eq = smithingCandidate.get(DataComponents.EQUIPPABLE);
				EquipmentSlot eqSlot = eq != null ? eq.slot() : null;
				if (eqSlot == null || (eqSlot != EquipmentSlot.HEAD && eqSlot != EquipmentSlot.CHEST
					&& eqSlot != EquipmentSlot.LEGS && eqSlot != EquipmentSlot.FEET)) {
					state.leftHandItemStack = smithingCandidate.copy();
					minecraft.getItemModelResolver().updateForTopItem(
						state.leftHandItemState,
						smithingCandidate,
						ItemDisplayContext.THIRD_PERSON_LEFT_HAND,
						minecraft.level,
						null,
						0
					);
				}
			}
		}
	}

	private static void applyHeadStack(Minecraft minecraft, HumanoidRenderState state, ItemStack headStack) {
		if (headStack.isEmpty()) {
			return;
		}
		if (HumanoidArmorLayer.shouldRender(headStack, EquipmentSlot.HEAD)) {
			state.headEquipment = headStack.copy();
		} else {
			ItemModelResolver itemModelResolver = minecraft.getItemModelResolver();
			itemModelResolver.updateForTopItem(state.headItem, headStack, ItemDisplayContext.HEAD, minecraft.level, null, 0);
		}
	}

	private static ItemStack pickSmithingSlotCandidate(ItemStack slotBaseStack, ItemStack slotResultStack, boolean preferBase) {
		if (preferBase) {
			return !slotBaseStack.isEmpty() ? slotBaseStack : slotResultStack;
		}
		return !slotResultStack.isEmpty() ? slotResultStack : slotBaseStack;
	}

	public static EquipmentSlot toEquipmentSlot(ArmorSlot slot) {
		return switch (slot) {
			case HEAD -> EquipmentSlot.HEAD;
			case CHEST -> EquipmentSlot.CHEST;
			case LEGS -> EquipmentSlot.LEGS;
			case FEET -> EquipmentSlot.FEET;
		};
	}
}
