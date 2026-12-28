package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.2 {
/*import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.qrxclient.qrx.client.devtools.RenderProfiler;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/** Dev-only whole-frame / extract timing for {@code RenderProfiler} (26.2). */
//? if >=26.2 {
/*@Mixin(GameRenderer.class)
public abstract class VulkanFrameProfileMixin {

	@Inject(method = "extract", at = @At("HEAD"))
	private void qrx$frameStart(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
		if (RenderProfiler.ENABLED) {
			RenderProfiler.frameEnd();
			RenderProfiler.frameBegin();
			RenderProfiler.begin();
		} else {
			net.qrxclient.qrx.client.devtools.MoveBench.onFrame();
		}
	}

	@Inject(method = "extract", at = @At("RETURN"))
	private void qrx$extractEnd(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
		if (RenderProfiler.ENABLED) {
			RenderProfiler.endExtract();
		}
	}
}
*///?} else if <26.1 {
// 1.21.x: frame times for MoveBench (-Dqrx.benchMove / -Dqrx.benchRecord), one call per rendered frame
@Mixin(net.minecraft.client.MinecraftClient.class)
public abstract class VulkanFrameProfileMixin {

	@org.spongepowered.asm.mixin.injection.Inject(method = "render", at = @org.spongepowered.asm.mixin.injection.At("HEAD"))
	private void qrx$benchFrame(boolean tick, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		net.qrxclient.qrx.client.devtools.MoveBench.onFrame();
	}
}
//?} else {
/*// 26.1: the same frame times for the dev FPS bench
@Mixin(net.minecraft.client.Minecraft.class)
public abstract class VulkanFrameProfileMixin {

	@org.spongepowered.asm.mixin.injection.Inject(method = "runTick", at = @org.spongepowered.asm.mixin.injection.At("HEAD"))
	private void qrx$benchFrame(boolean advanceGameTime, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		net.qrxclient.qrx.client.devtools.MoveBench.onFrame();
	}
}
*///?}
