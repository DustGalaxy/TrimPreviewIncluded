package com.trimpreviewincluded;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.trimpreviewincluded.core.PreviewCameraState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class PreviewCameraStateTest {
	@Test
	void defaultsAndResetRestoreExpectedAngles() {
		PreviewCameraState camera = new PreviewCameraState();
		assertEquals(PreviewCameraState.DEFAULT_YAW, camera.yaw(), 1e-5f);
		assertEquals(PreviewCameraState.DEFAULT_PITCH, camera.pitch(), 1e-5f);
		assertEquals(PreviewCameraState.DEFAULT_ZOOM, camera.zoom(), 1e-5f);

		camera.rotate(120.0, -30.0);
		camera.zoomBy(4.0);
		camera.reset();

		assertEquals(PreviewCameraState.DEFAULT_YAW, camera.yaw(), 1e-5f);
		assertEquals(PreviewCameraState.DEFAULT_PITCH, camera.pitch(), 1e-5f);
		assertEquals(PreviewCameraState.DEFAULT_ZOOM, camera.zoom(), 1e-5f);
	}

	@Test
	void yawWrapsCleanlyAcross360Degrees() {
		PreviewCameraState camera = new PreviewCameraState();
		camera.rotate(500.0, 0.0);
		assertTrue(camera.yaw() >= 0.0f && camera.yaw() < 360.0f);

		camera.rotate(-1000.0, 0.0);
		assertTrue(camera.yaw() >= 0.0f && camera.yaw() < 360.0f);

		assertEquals(0.0f, PreviewCameraState.normalizeYaw(360.0f), 1e-5f);
		assertEquals(350.0f, PreviewCameraState.normalizeYaw(-10.0f), 1e-5f);
	}

	@Test
	void pitchAndZoomAreClampedToBounds() {
		PreviewCameraState camera = new PreviewCameraState();
		camera.rotate(0.0, 500.0);
		assertEquals(PreviewCameraState.MAX_PITCH, camera.pitch(), 1e-5f);

		camera.rotate(0.0, -1000.0);
		assertEquals(PreviewCameraState.MIN_PITCH, camera.pitch(), 1e-5f);

		camera.zoomBy(100.0);
		assertEquals(PreviewCameraState.MAX_ZOOM, camera.zoom(), 1e-5f);

		camera.zoomBy(-100.0);
		assertEquals(PreviewCameraState.MIN_ZOOM, camera.zoom(), 1e-5f);
	}

	@Test
	void centeredTranslationKeepsEntityMidpointAtOriginAfterRotation() {
		PreviewCameraState camera = new PreviewCameraState();
		camera.rotate(75.0, 20.0);

		float halfHeight = 1.0f;
		Quaternionf rotation = camera.computeRotationQuaternion();
		Vector3f translation = camera.computeCenteredTranslation(halfHeight);

		Vector3f rotatedMidpoint = new Vector3f(0.0f, halfHeight, 0.0f).rotate(rotation).add(translation);
		assertEquals(0.0f, rotatedMidpoint.x(), 1e-4f);
		assertEquals(0.0f, rotatedMidpoint.y(), 1e-4f);
		assertEquals(0.0f, rotatedMidpoint.z(), 1e-4f);
	}
}
