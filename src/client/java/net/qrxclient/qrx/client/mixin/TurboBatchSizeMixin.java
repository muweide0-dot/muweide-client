package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;

/** See BatchIndexSize; forgotten whenever the list is cleared, the only way its contents change. Only with Sodium. */
//? if >=1.21.11 && <26.2 {
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gl.device.MultiDrawBatch", remap = false)
public abstract class TurboBatchSizeMixin implements net.qrxclient.qrx.client.modules.performance.BatchIndexSize {

	@org.spongepowered.asm.mixin.Unique
	private int qrx$indexSize;

	@Override
	public int qrx$indexSize() {
		return qrx$indexSize;
	}

	@Override
	public void qrx$indexSize(int size) {
		qrx$indexSize = size;
	}

	@org.spongepowered.asm.mixin.injection.Inject(method = "clear", at = @org.spongepowered.asm.mixin.injection.At("HEAD"))
	private void qrx$forget(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		qrx$indexSize = 0;
	}
}
//?} else {
/*@Mixin(targets = "net.minecraft.client.Minecraft")
public abstract class TurboBatchSizeMixin {
	// Sodium 0.9 keeps this number itself
}
*///?}
