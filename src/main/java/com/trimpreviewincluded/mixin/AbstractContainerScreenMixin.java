package com.trimpreviewincluded.mixin;

import com.trimpreviewincluded.client.SmithingScreenHooks;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents clicks over the Trim Browser panel from being treated as clicks outside
 * the container (which would otherwise drop the carried item stack).
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
	@Inject(method = "hasClickedOutside", at = @At("RETURN"), cancellable = true)
	private void trimPreview$preventOutsideDropOnPanel(
		double mx,
		double my,
		int xo,
		int yo,
		CallbackInfoReturnable<Boolean> cir
	) {
		if (cir.getReturnValue() && ((Object) this) instanceof SmithingScreenHooks hooks) {
			if (hooks.trimPreview$isPointInsideUi(mx, my)) {
				cir.setReturnValue(false);
			}
		}
	}
}
