package net.qrxclient.qrx.client.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.qrxclient.qrx.client.gui.window.DenseGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws a dense QRX_ window (and its tooltips) at its finer scale (see {@link DenseGui}). */
@Mixin(Screen.class)
public abstract class DenseGuiScreenMixin {

	@Unique
	private boolean qrx$densePushed;

	//? if <26.1 {
	@Inject(method = "renderWithTooltip", at = @At("HEAD"))
	//?} else {
	/*@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
	*///?}
	private void qrx$denseBegin(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		qrx$densePushed = DenseGui.appliesTo(this);
		if (qrx$densePushed) {
			float s = 1f / DenseGui.factor();
			context.getMatrices().pushMatrix();
			context.getMatrices().scale(s, s);
		}
	}

	//? if <26.1 {
	@Inject(method = "renderWithTooltip", at = @At("RETURN"))
	//?} else {
	/*@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("RETURN"))
	*///?}
	private void qrx$denseEnd(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (qrx$densePushed) {
			qrx$densePushed = false;
			context.getMatrices().popMatrix();
		}
	}
}
