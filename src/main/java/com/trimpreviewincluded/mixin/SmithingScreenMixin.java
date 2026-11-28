package com.trimpreviewincluded.mixin;

import com.trimpreviewincluded.client.SmithingScreenController;
import com.trimpreviewincluded.client.SmithingScreenHooks;
import com.trimpreviewincluded.core.PanelLayoutCalculator;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ItemCombinerScreen;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.PreeditEvent;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionfc;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Integrates {@link SmithingScreenController} into {@link SmithingScreen} for interactive
 * 3D preview rotation/zoom and the dynamic trim browser side panel.
 */
@Mixin(SmithingScreen.class)
public abstract class SmithingScreenMixin extends ItemCombinerScreen<SmithingMenu> implements SmithingScreenHooks {
	@Shadow
	@Final
	private ArmorStandRenderState armorStandPreview;

	@Unique
	private @Nullable SmithingScreenController trimPreview$controller;

	protected SmithingScreenMixin(SmithingMenu menu, Inventory inventory, Component title, Identifier menuResource) {
		super(menu, inventory, title, menuResource);
	}

	@Inject(method = "subInit", at = @At("HEAD"))
	private void trimPreview$onSubInit(CallbackInfo ci) {
		if (this.trimPreview$controller == null) {
			this.trimPreview$controller = new SmithingScreenController(this.minecraft, this.menu);
		}
		PanelLayoutCalculator.Layout layout = this.trimPreview$controller.computeAndApplyLayout(
			this.width,
			this.height,
			this.imageWidth,
			this.imageHeight
		);
		this.leftPos = layout.smithingLeftPos();
		this.topPos = layout.smithingTopPos();
		this.addRenderableWidget(this.trimPreview$controller.buildSearchBox(this.font));
	}

	@Inject(method = "containerTick", at = @At("TAIL"))
	private void trimPreview$onTick(CallbackInfo ci) {
		if (this.trimPreview$controller != null) {
			this.trimPreview$controller.onTick();
		}
	}

	@Inject(method = "slotChanged", at = @At("TAIL"))
	private void trimPreview$onSlotChanged(AbstractContainerMenu container, int slotIndex, ItemStack itemStack, CallbackInfo ci) {
		if (this.trimPreview$controller != null) {
			this.trimPreview$controller.onSlotChanged();
		}
	}

	@Redirect(
		method = "extractBackground",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;entity(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FLorg/joml/Vector3fc;Lorg/joml/Quaternionfc;Lorg/joml/Quaternionfc;IIII)V"
		)
	)
	private void trimPreview$redirectEntityPreview(
		GuiGraphicsExtractor graphics,
		EntityRenderState renderState,
		float scale,
		Vector3fc translation,
		Quaternionfc rotation,
		@Nullable Quaternionfc overrideCameraAngle,
		int x0,
		int y0,
		int x1,
		int y1
	) {
		if (this.trimPreview$controller != null) {
			this.trimPreview$controller.renderPreviewEntity(graphics, this.armorStandPreview, x0, y0, x1, y1);
		} else {
			graphics.entity(renderState, scale, translation, rotation, overrideCameraAngle, x0, y0, x1, y1);
		}
	}

	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void trimPreview$afterExtractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		if (this.trimPreview$controller != null) {
			this.trimPreview$controller.renderBackgroundOverlays(graphics, this.font, mouseX, mouseY);
		}
	}

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void trimPreview$afterExtractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		if (this.trimPreview$controller != null) {
			this.trimPreview$controller.renderTooltips(graphics, this.font, mouseX, mouseY);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (this.trimPreview$controller != null
			&& this.trimPreview$controller.mouseClicked(event, doubleClick, () -> this.init(this.width, this.height))) {
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (this.trimPreview$controller != null && this.trimPreview$controller.mouseReleased(event)) {
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (this.trimPreview$controller != null && this.trimPreview$controller.mouseDragged(event, dx, dy)) {
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (this.trimPreview$controller != null && this.trimPreview$controller.mouseScrolled(x, y, scrollY)) {
			return true;
		}
		return super.mouseScrolled(x, y, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.trimPreview$controller != null && this.trimPreview$controller.keyPressed(event)) {
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (this.trimPreview$controller != null && this.trimPreview$controller.charTyped(event)) {
			return true;
		}
		return super.charTyped(event);
	}

	@Override
	public boolean preeditUpdated(PreeditEvent event) {
		if (this.trimPreview$controller != null && this.trimPreview$controller.preeditUpdated(event)) {
			return true;
		}
		return super.preeditUpdated(event);
	}

	@Override
	public boolean trimPreview$isPointInsideUi(double mouseX, double mouseY) {
		return this.trimPreview$controller != null && this.trimPreview$controller.isPointInsideUi(mouseX, mouseY);
	}
}
