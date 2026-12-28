package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.1 {
/*import org.spongepowered.asm.mixin.Unique;
*///?}

/** QRX_ Turbo (26.1+): where a display entity keeps its two render states ({@code RecycledStates}). */
//? if >=26.1 {
/*@Mixin(net.minecraft.world.entity.Display.class)
public abstract class TurboStateSlotsMixin implements net.qrxclient.qrx.client.util.RecycledStates.Slots {

	@Unique
	private Object qrx$state0;
	@Unique
	private Object qrx$state1;
	@Unique
	private int qrx$stamp0;
	@Unique
	private int qrx$stamp1;

	@Override
	public Object qrx$state(int slot) {
		return slot == 0 ? qrx$state0 : qrx$state1;
	}

	@Override
	public int qrx$stamp(int slot) {
		return slot == 0 ? qrx$stamp0 : qrx$stamp1;
	}

	@Override
	public void qrx$keep(int slot, Object state, int stamp) {
		if (slot == 0) {
			qrx$state0 = state;
			qrx$stamp0 = stamp;
		} else {
			qrx$state1 = state;
			qrx$stamp1 = stamp;
		}
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboStateSlotsMixin {
}
//?}
