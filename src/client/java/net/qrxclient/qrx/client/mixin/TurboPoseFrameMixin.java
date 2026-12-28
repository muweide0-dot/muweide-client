package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.10 {
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

/** QRX_ Turbo (1.21.10+): a new frame for {@link net.qrxclient.qrx.client.util.PosePool}. */
//? if >=26.1 {
/*@Mixin(net.minecraft.client.renderer.GameRenderer.class)
public abstract class TurboPoseFrameMixin {

	@Inject(method = "render", at = @At("HEAD"), require = 0)
	private void qrx$nextPoses(CallbackInfo ci) {
		net.qrxclient.qrx.client.util.PosePool.nextFrame();
		net.qrxclient.qrx.client.modules.performance.GpuMeshesModule.newFrame();
	}
}
*///?} else if >=1.21.10 {
@Mixin(net.minecraft.client.render.GameRenderer.class)
public abstract class TurboPoseFrameMixin {

	@Inject(method = "render", at = @At("HEAD"), require = 0)
	private void qrx$nextPoses(CallbackInfo ci) {
		net.qrxclient.qrx.client.util.PosePool.nextFrame();
		net.qrxclient.qrx.client.modules.performance.GpuMeshesModule.newFrame();
	}
}
//?} else {
/*@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboPoseFrameMixin {
}
*///?}
