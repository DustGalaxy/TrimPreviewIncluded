package com.trimpreviewincluded.core;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Pure camera orbit and zoom state for the 3D armor preview viewport.
 */
public final class PreviewCameraState {
	public static final float DEFAULT_YAW = 30.0f;
	public static final float DEFAULT_PITCH = 25.0f;
	public static final float DEFAULT_ZOOM = 1.0f;

	public static final float MIN_PITCH = -60.0f;
	public static final float MAX_PITCH = 60.0f;
	public static final float MIN_ZOOM = 0.65f;
	public static final float MAX_ZOOM = 2.50f;

	public static final float YAW_SENSITIVITY = 1.8f;
	public static final float PITCH_SENSITIVITY = 1.2f;
	public static final float ZOOM_STEP = 0.12f;

	private float yaw;
	private float pitch;
	private float zoom;

	public PreviewCameraState() {
		reset();
	}

	public void reset() {
		this.yaw = DEFAULT_YAW;
		this.pitch = DEFAULT_PITCH;
		this.zoom = DEFAULT_ZOOM;
	}

	public void rotate(double deltaX, double deltaY) {
		this.yaw = normalizeYaw(this.yaw - (float) deltaX * YAW_SENSITIVITY);
		this.pitch = clamp(this.pitch + (float) deltaY * PITCH_SENSITIVITY, MIN_PITCH, MAX_PITCH);
	}

	public void zoomBy(double scrollDelta) {
		if (scrollDelta == 0.0) {
			return;
		}
		this.zoom = clamp(this.zoom + (float) scrollDelta * ZOOM_STEP, MIN_ZOOM, MAX_ZOOM);
	}

	public float yaw() {
		return this.yaw;
	}

	public float pitch() {
		return this.pitch;
	}

	public float zoom() {
		return this.zoom;
	}

	/**
	 * Builds the GUI entity rotation quaternion: flips Y-down GUI coordinates,
	 * tilts by pitch, and spins around the model's vertical axis by yaw.
	 */
	public Quaternionf computeRotationQuaternion() {
		return new Quaternionf()
			.rotateZ((float) Math.PI)
			.rotateX((float) Math.toRadians(this.pitch))
			.rotateY((float) Math.toRadians(this.yaw));
	}

	/**
	 * Computes the pre-rotation translation so the entity's midpoint stays centered
	 * in the preview box regardless of pitch angle.
	 */
	public Vector3f computeCenteredTranslation(float halfEntityHeight) {
		Vector3f centerOffset = new Vector3f(0.0f, halfEntityHeight, 0.0f);
		centerOffset.rotate(computeRotationQuaternion());
		return centerOffset.negate();
	}

	public static float normalizeYaw(float degrees) {
		float wrapped = degrees % 360.0f;
		return wrapped < 0.0f ? wrapped + 360.0f : wrapped;
	}

	private static float clamp(float value, float min, float max) {
		return Math.max(min, Math.min(max, value));
	}
}
