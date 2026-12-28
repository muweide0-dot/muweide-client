package net.qrxclient.qrx.client.mixin;

import net.qrxclient.qrx.client.modules.qol.InventoryScale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Inventory Size: the mouse in a scaled screen's own units. */
//? if <1.21.5 {
/*@Mixin(net.minecraft.client.Mouse.class)
public abstract class InventoryScaleMouseMixin implements net.qrxclient.qrx.client.modules.qol.ScaledScreen.Hooked {

	@com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = {"onMouseButton", "onMouseScroll", "tick"},
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/Window;getScaledWidth()I"))
	private int qrx$width(int original) {
		return InventoryScale.virtual(original, InventoryScale.current());
	}

	@com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = {"onMouseButton", "onMouseScroll", "tick"},
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/Window;getScaledHeight()I"))
	private int qrx$height(int original) {
		return InventoryScale.virtual(original, InventoryScale.current());
	}
}
*///?} else if <26.1 {
@Mixin(net.minecraft.client.Mouse.class)
public abstract class InventoryScaleMouseMixin implements net.qrxclient.qrx.client.modules.qol.ScaledScreen.Hooked {

	@com.llamalad7.mixinextras.injector.ModifyReturnValue(method = "scaleX", at = @At("RETURN"))
	private static double qrx$x(double original) {
		return original / InventoryScale.current();
	}

	@com.llamalad7.mixinextras.injector.ModifyReturnValue(method = "scaleY", at = @At("RETURN"))
	private static double qrx$y(double original) {
		return original / InventoryScale.current();
	}
}
//?} else {
/*@Mixin(net.minecraft.client.MouseHandler.class)
public abstract class InventoryScaleMouseMixin implements net.qrxclient.qrx.client.modules.qol.ScaledScreen.Hooked {

	@com.llamalad7.mixinextras.injector.ModifyReturnValue(method = "getScaledXPos(Lcom/mojang/blaze3d/platform/Window;D)D", at = @At("RETURN"))
	private static double qrx$x(double original) {
		return original / InventoryScale.current();
	}

	@com.llamalad7.mixinextras.injector.ModifyReturnValue(method = "getScaledYPos(Lcom/mojang/blaze3d/platform/Window;D)D", at = @At("RETURN"))
	private static double qrx$y(double original) {
		return original / InventoryScale.current();
	}
}
*///?}
