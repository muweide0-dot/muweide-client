package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.2 {
/*import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Unique;
*///?}

/** QRX_ static displays: a display's freeze record - see {@link net.qrxclient.qrx.client.modules.performance.StaticDisplays}. 26.2+. */
//? if >=26.2 {
/*@Mixin(net.minecraft.world.entity.Display.class)
public abstract class TurboStaticDisplayMixin implements net.qrxclient.qrx.client.modules.performance.StaticDisplays.Holder {

	@Shadow
	private int interpolationDuration;
	@Shadow
	private long interpolationStartClientTick;

	@Shadow
	private float getViewRange() {
		throw new AssertionError();
	}

	@Unique
	private Object qrx$frozen;

	@Inject(method = "onSyncedDataUpdated", at = @At("HEAD"), require = 0)
	private void qrx$changed(net.minecraft.network.syncher.EntityDataAccessor<?> accessor, CallbackInfo ci) {
		net.qrxclient.qrx.client.modules.performance.StaticDisplays.changed(qrx$frozen, this, accessor.id(),
				qrx$frozen == null ? null : ((net.minecraft.world.entity.Entity) (Object) this).getEntityData().get(accessor));
	}

	@Inject(method = "setPos(DDD)V", at = @At("TAIL"), require = 0)
	private void qrx$moved(double x, double y, double z, CallbackInfo ci) {
		if (qrx$frozen != null) {
			net.qrxclient.qrx.client.modules.performance.StaticDisplays.moved(qrx$frozen, (net.minecraft.world.entity.Display) (Object) this);
		}
	}

	@Override
	public float qrx$viewRange() {
		return getViewRange();
	}

	@Override
	public Object qrx$frozen() {
		return qrx$frozen;
	}

	@Override
	public void qrx$setFrozen(Object frozen) {
		qrx$frozen = frozen;
	}

	@Override
	public boolean qrx$settled() {
		return interpolationDuration <= 0
				|| ((net.minecraft.world.entity.Entity) (Object) this).tickCount - interpolationStartClientTick >= interpolationDuration;
	}
}
*///?} else if >=1.21.11 && <26.1 {
@Mixin(net.minecraft.entity.decoration.DisplayEntity.class)
public abstract class TurboStaticDisplayMixin implements net.qrxclient.qrx.client.modules.performance.StaticDisplays.Holder {

	@org.spongepowered.asm.mixin.Shadow
	private int interpolationDuration;
	@org.spongepowered.asm.mixin.Shadow
	private long interpolationStart;

	@org.spongepowered.asm.mixin.Shadow
	private float getViewRange() {
		throw new AssertionError();
	}

	@org.spongepowered.asm.mixin.Unique
	private Object qrx$frozen;

	@org.spongepowered.asm.mixin.injection.Inject(method = "onTrackedDataSet", at = @org.spongepowered.asm.mixin.injection.At("HEAD"), require = 0)
	private void qrx$changed(net.minecraft.entity.data.TrackedData<?> data, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		if (qrx$frozen != null) {
			net.qrxclient.qrx.client.modules.performance.StaticDisplays.changed(qrx$frozen, this, data.id(),
					((net.minecraft.entity.Entity) (Object) this).getDataTracker().get(data));
		}
	}

	@Override
	public float qrx$viewRange() {
		return getViewRange();
	}

	@Override
	public Object qrx$frozen() {
		return qrx$frozen;
	}

	@Override
	public void qrx$setFrozen(Object frozen) {
		qrx$frozen = frozen;
	}

	@Override
	public boolean qrx$settled() {
		return interpolationDuration <= 0 || ((net.minecraft.entity.Entity) (Object) this).age - interpolationStart >= interpolationDuration;
	}
}
//?} else {
/*@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboStaticDisplayMixin {
	// 1.21.11 and 26.2+ only.
}
*///?}
