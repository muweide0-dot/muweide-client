package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.1 {
/*import org.spongepowered.asm.mixin.Unique;
*///?}

/** QRX_ GPU block displays: the block state a block display's render state was extracted from. 26.1+. */
//? if >=26.1 {
/*@Mixin(net.minecraft.client.renderer.entity.state.BlockDisplayEntityRenderState.class)
public abstract class TurboEntityBlockDisplayStateMixin implements net.qrxclient.qrx.client.modules.performance.GpuBlockDisplays.Keyed {

	@Unique
	private Object qrx$block;

	@Override
	public Object qrx$block() {
		return qrx$block;
	}

	@Override
	public void qrx$setBlock(Object state) {
		qrx$block = state;
	}

	@Unique
	private Object qrx$frozen;

	@Override
	public Object qrx$frozen() {
		return qrx$frozen;
	}

	@Override
	public void qrx$setFrozen(Object frozen) {
		qrx$frozen = frozen;
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboEntityBlockDisplayStateMixin {
	// 26.2+ only (QrxMixinPlugin skips it elsewhere).
}
//?}
