package net.qrxclient.legacy.mixin;

import net.minecraft.client.Screenshot;
import net.minecraft.client.render.pipeline.RenderTarget;
import net.minecraft.client.render.platform.GLX;
import net.minecraft.text.Text;
import net.qrxclient.legacy.perf.DirectRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Direct rendering: screenshots read the window (the frame is not in the offscreen framebuffer). */
@Mixin(Screenshot.class)
public abstract class ScreenshotDirectMixin {

	@Unique
	private static boolean qrx$direct;

	@Inject(method = "take(Ljava/io/File;Ljava/lang/String;IILnet/minecraft/client/render/pipeline/RenderTarget;)Lnet/minecraft/text/Text;", at = @At("HEAD"))
	private static void qrx$mode(java.io.File dir, String name, int width, int height, RenderTarget target, CallbackInfoReturnable<Text> cir) {
		qrx$direct = DirectRendering.skips(target);
	}

	@Redirect(method = "take(Ljava/io/File;Ljava/lang/String;IILnet/minecraft/client/render/pipeline/RenderTarget;)Lnet/minecraft/text/Text;",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GLX;useFbo()Z"))
	private static boolean qrx$useFbo() {
		return !qrx$direct && GLX.useFbo();
	}
}
