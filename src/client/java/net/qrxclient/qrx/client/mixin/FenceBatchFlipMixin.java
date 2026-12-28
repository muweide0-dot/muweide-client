package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;

/** Makes the frame's one fence once the frame is flipped (see {@code util/FenceBatch}). */
//? if >=1.21.11 && <26.1 {
@Mixin(com.mojang.blaze3d.systems.RenderSystem.class)
public abstract class FenceBatchFlipMixin {

	@org.spongepowered.asm.mixin.injection.Inject(method = "flipFrame", at = @org.spongepowered.asm.mixin.injection.At("TAIL"), require = 0, remap = false)
	private static void qrx$frameFence(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		net.qrxclient.qrx.client.util.FenceBatch.endFrame();
	}
}
//?} else {
/*@Mixin(targets = "net.minecraft.client.Minecraft")
public abstract class FenceBatchFlipMixin {
	// 1.21.11 only (QrxMixinPlugin skips it elsewhere).
}
*///?}
