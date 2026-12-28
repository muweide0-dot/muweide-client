package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;

/** See PlantBatchKey. Only with Sodium (QrxMixinPlugin). */
//? if >=1.21.11 {
//? if >=26.2 {
/*@Mixin(targets = "net.caffeinemc.mods.sodium.client.gpu.device.batch.MultiDrawBatch", remap = false)
*///?} else {
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gl.device.MultiDrawBatch", remap = false)
//?}
public abstract class TurboPlantBatchMixin implements net.qrxclient.qrx.client.modules.performance.PlantBatchKey {

	@org.spongepowered.asm.mixin.Unique
	private long qrx$cameraKey;

	@Override
	public long qrx$cameraKey() {
		return qrx$cameraKey;
	}

	@Override
	public void qrx$cameraKey(long key) {
		qrx$cameraKey = key;
	}
}
//?} else {
/*@Mixin(targets = "net.minecraft.client.Minecraft")
public abstract class TurboPlantBatchMixin {
	// not on this version
}
*///?}
