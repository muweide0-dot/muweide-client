package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.11 && <26.1 {
import net.qrxclient.qrx.client.modules.performance.EntityVisCache;
import org.spongepowered.asm.mixin.Unique;
//?} else if >=26.1 {
/*import net.qrxclient.qrx.client.modules.performance.EntityVisCache;
import org.spongepowered.asm.mixin.Unique;
*///?}

/** The per-entity fields of {@link net.qrxclient.qrx.client.modules.performance.EntityVisCache}. */
//? if >=1.21.11 && <26.1 {
@Mixin(net.minecraft.entity.Entity.class)
public abstract class TurboEntityVisFieldsMixin implements EntityVisCache {

	@Unique
	private long qrx$time;
	@Unique
	private double qrx$camX;
	@Unique
	private double qrx$camY;
	@Unique
	private double qrx$camZ;
	@Unique
	private float qrx$xRot;
	@Unique
	private float qrx$yRot;
	@Unique
	private float qrx$fov;
	@Unique
	private double qrx$x;
	@Unique
	private double qrx$y;
	@Unique
	private double qrx$z;
	@Unique
	private boolean qrx$result;

	@Override
	public long qrx$visTime() {
		return qrx$time;
	}

	@Override
	public boolean qrx$visMatches(double camX, double camY, double camZ, float xRot, float yRot, float fov, double x, double y, double z) {
		return camX == qrx$camX && camY == qrx$camY && camZ == qrx$camZ && xRot == qrx$xRot && yRot == qrx$yRot && fov == qrx$fov
				&& x == qrx$x && y == qrx$y && z == qrx$z;
	}

	@Override
	public boolean qrx$visResult() {
		return qrx$result;
	}

	@Override
	public void qrx$visStore(long time, double camX, double camY, double camZ, float xRot, float yRot, float fov, double x, double y,
			double z, boolean result) {
		qrx$time = time;
		qrx$camX = camX;
		qrx$camY = camY;
		qrx$camZ = camZ;
		qrx$xRot = xRot;
		qrx$yRot = yRot;
		qrx$fov = fov;
		qrx$x = x;
		qrx$y = y;
		qrx$z = z;
		qrx$result = result;
	}
}
//?} else if >=26.1 {
/*@Mixin(net.minecraft.world.entity.Entity.class)
public abstract class TurboEntityVisFieldsMixin implements EntityVisCache {

	@Unique
	private long qrx$time;
	@Unique
	private double qrx$camX;
	@Unique
	private double qrx$camY;
	@Unique
	private double qrx$camZ;
	@Unique
	private float qrx$xRot;
	@Unique
	private float qrx$yRot;
	@Unique
	private float qrx$fov;
	@Unique
	private double qrx$x;
	@Unique
	private double qrx$y;
	@Unique
	private double qrx$z;
	@Unique
	private boolean qrx$result;

	@Override
	public long qrx$visTime() {
		return qrx$time;
	}

	@Override
	public boolean qrx$visMatches(double camX, double camY, double camZ, float xRot, float yRot, float fov, double x, double y, double z) {
		return camX == qrx$camX && camY == qrx$camY && camZ == qrx$camZ && xRot == qrx$xRot && yRot == qrx$yRot && fov == qrx$fov
				&& x == qrx$x && y == qrx$y && z == qrx$z;
	}

	@Override
	public boolean qrx$visResult() {
		return qrx$result;
	}

	@Override
	public void qrx$visStore(long time, double camX, double camY, double camZ, float xRot, float yRot, float fov, double x, double y,
			double z, boolean result) {
		qrx$time = time;
		qrx$camX = camX;
		qrx$camY = camY;
		qrx$camZ = camZ;
		qrx$xRot = xRot;
		qrx$yRot = yRot;
		qrx$fov = fov;
		qrx$x = x;
		qrx$y = y;
		qrx$z = z;
		qrx$result = result;
	}
}
*///?} else {
/*@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboEntityVisFieldsMixin {
	// Vulkan-era versions only (QrxMixinPlugin skips TurboEntity* elsewhere).
}
*///?}
