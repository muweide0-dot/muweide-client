package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.1 {
/*import net.minecraft.client.gui.render.pip.GuiEntityRenderer;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.qrxclient.qrx.client.modules.performance.GuiAnimThrottle;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?}

/**
 * The inventory's player preview (and every other GUI entity) rendered its entity into a texture on every frame - ~2.7% of
 * the render thread in the 2026-12-13 crystal profile. Vanilla has a "texture is ready" hook for exactly this: the preview at
 * the same place and size within {@link GuiAnimThrottle#PIP_NS} just shows the last picture again. Two previews of different
 * size/place never match each other's key, so they render like vanilla.
 */
//? if >=26.1 {
/*@Mixin(PictureInPictureRenderer.class)
public abstract class TurboPipEntityMixin {

	@Unique private long qrx$key;
	@Unique private int qrx$scale;
	@Unique private long qrx$at;

	@Inject(method = "textureIsReadyToBlit", at = @At("HEAD"), cancellable = true)
	private void qrx$sameAgain(PictureInPictureRenderState state, CallbackInfoReturnable<Boolean> cir) {
		if (!GuiAnimThrottle.PIP_ON || !((Object) this instanceof GuiEntityRenderer)) {
			return;
		}
		long key = (state.x0() & 0xFFFFL) | (state.y0() & 0xFFFFL) << 16 | (state.x1() & 0xFFFFL) << 32 | (state.y1() & 0xFFFFL) << 48;
		int scale = Float.floatToIntBits(state.scale());
		long now = System.nanoTime();
		if (key == this.qrx$key && scale == this.qrx$scale && now - this.qrx$at < GuiAnimThrottle.PIP_NS) {
			cir.setReturnValue(true);
			return;
		}
		this.qrx$key = key;
		this.qrx$scale = scale;
		this.qrx$at = now;
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboPipEntityMixin {
	// 26.1+ only (QrxMixinPlugin skips it elsewhere).
}
//?}
