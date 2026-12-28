package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.10 && <26.1 {
import org.spongepowered.asm.mixin.Unique;
//?} else if >=26.1 {
/*import org.spongepowered.asm.mixin.Unique;
*///?}

/** QRX_ Turbo: remembers each entity's last name tag component (see TurboEntityNameTagMixin). 26.2+ (QrxMixinPlugin). */
//? if >=1.21.10 && <26.1 {
@Mixin(net.minecraft.entity.Entity.class)
public abstract class TurboEntityNameMemoMixin implements net.qrxclient.qrx.client.util.StableName {

	@Unique
	private Object qrx$lastName;

	@Override
	public Object qrx$lastName() {
		return qrx$lastName;
	}

	@Override
	public void qrx$lastName(Object name) {
		qrx$lastName = name;
	}
}
//?} else if >=26.1 {
/*@Mixin(net.minecraft.world.entity.Entity.class)
public abstract class TurboEntityNameMemoMixin implements net.qrxclient.qrx.client.util.StableName {

	@Unique
	private Object qrx$lastName;
	@Unique
	private long qrx$nameStamp = Long.MIN_VALUE;
	@Unique
	private Object qrx$attrA, qrx$attrB, qrx$belowValue;
	@Unique
	private long qrx$belowStamp = Long.MIN_VALUE;

	@Override
	public Object qrx$lastName() {
		return qrx$lastName;
	}

	@Override
	public void qrx$lastName(Object name) {
		qrx$lastName = name;
	}

	@Override
	public Object qrx$attr(int slot) {
		return slot == 0 ? qrx$attrA : qrx$attrB;
	}

	@Override
	public void qrx$attr(int slot, Object value) {
		if (slot == 0) {
			qrx$attrA = value;
		} else {
			qrx$attrB = value;
		}
	}

	@Override
	public long qrx$belowStamp() {
		return qrx$belowStamp;
	}

	@Override
	public Object qrx$below() {
		return qrx$belowValue;
	}

	@Override
	public void qrx$below(long stamp, Object value) {
		qrx$belowStamp = stamp;
		qrx$belowValue = value;
	}

	@Override
	public long qrx$nameStamp() {
		return qrx$nameStamp;
	}

	@Override
	public void qrx$nameStamp(long stamp) {
		qrx$nameStamp = stamp;
	}
}
*///?} else {
/*@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboEntityNameMemoMixin {
	// 26.2+ only (QrxMixinPlugin skips it elsewhere).
}
*///?}
