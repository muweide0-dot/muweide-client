package net.qrxclient.qrx.client.modules.rendering;

/**
 * QRX_ Shaders on 26.3: Sodium's world renderer (QrxShadowSodiumMixin) draws the shadow map when asked - 26.3 opens
 * the frame's terrain pass itself, so the shadow pass runs before that, from QrxShadowTriggerMixin.
 */
public interface QrxShadowPassHook {

	/** Draws the solid and cutout terrain from the sun into the shadow map (camera position in world space). */
	void qrx$shadowPass(double cameraX, double cameraY, double cameraZ);

	/** A running shader pack's shadow program: the same meshes into the pack's own shadow map (ShaderPackTerrain.hook). */
	default void qrx$packShadowPass(double cameraX, double cameraY, double cameraZ) {
	}
}
