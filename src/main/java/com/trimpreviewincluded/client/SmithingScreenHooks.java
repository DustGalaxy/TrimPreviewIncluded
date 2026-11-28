package com.trimpreviewincluded.client;

/**
 * Duck interface exposed by {@code SmithingScreenMixin} for container-level hooks.
 */
public interface SmithingScreenHooks {
	boolean trimPreview$isPointInsideUi(double mouseX, double mouseY);
}
