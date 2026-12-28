package net.qrxclient.qrx.client.mixin;

import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Right before the menu blur runs: keep a sharp copy of the frame, so a QRX_ menu blurs only behind itself (SharpFrame). */
@Mixin(GameRenderer.class)
public abstract class GlassBlurCaptureMixin {

	//? if <26.1 {
	@Inject(method = "renderBlur", at = @At("HEAD"), require = 0)
	//?} else {
	/*@Inject(method = "processBlurEffect", at = @At("HEAD"), require = 0)
	*///?}
	private void qrx$keepSharpFrame(CallbackInfo ci) {
		net.qrxclient.qrx.client.gui.glass.SharpFrame.capture();
	}

	//? if <26.1 {
	@Inject(method = "renderBlur", at = @At("TAIL"), require = 0)
	//?} else {
	/*@Inject(method = "processBlurEffect", at = @At("TAIL"), require = 0)
	*///?}
	private void qrx$keepBlurredFrame(CallbackInfo ci) {
		net.qrxclient.qrx.client.gui.glass.SharpFrame.captureBlurred();
	}
}
