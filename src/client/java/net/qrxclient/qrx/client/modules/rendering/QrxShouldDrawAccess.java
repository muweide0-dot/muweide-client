package net.qrxclient.qrx.client.modules.rendering;

/**
 * QRX_ Shaders on 26.3: Sodium's chunk renderer (QrxShadowTargetMixin) remembers per pass whether the camera's lists
 * have anything to draw - the shadow pass prepares its own lists, so it puts the camera's flags back afterwards.
 */
public interface QrxShouldDrawAccess {

	boolean[] qrx$shouldDraw();
}
