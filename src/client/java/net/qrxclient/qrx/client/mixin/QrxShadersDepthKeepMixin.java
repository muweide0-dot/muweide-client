package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.3 {
/*import net.minecraft.client.renderer.GameRenderer;
import net.qrxclient.qrx.client.modules.rendering.QrxShaderPasses;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
*///?} else if >=26.2 {
/*import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.framegraph.FramePass;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.ResourceHandle;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.qrxclient.qrx.client.modules.rendering.QrxShaderPasses;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/**
 * QRX_-253: the level's "always on top" pass (gizmos drawn through walls - waypoint beams, Redstone Mode boxes, debug
 * renderers) clears the main depth before it draws. QRX_ Shaders' light pass and a shader pack's screen passes run
 * after the level and read that depth: every pixel looked like sky, so clouds, fog and sky light covered the blocks.
 * 26.2: the depth is kept in a copy right before that pass and put back before the screen passes. 26.3 already has the
 * fix built in (a separate depth target for those gizmos when post effects need the level's depth) - it is asked for.
 */
//? if >=26.3 {
/*@Mixin(GameRenderer.class)
public abstract class QrxShadersDepthKeepMixin {

	@ModifyArg(method = "renderLevel()V", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/LevelRenderer;render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZZ)V"),
			index = 6, require = 0)
	private boolean qrx$consistentDepth(boolean consistentDepthRequired) {
		return consistentDepthRequired || QrxShaderPasses.needsLevelDepth();
	}
}
*///?} else if >=26.2 {
/*@Mixin(LevelRenderer.class)
public abstract class QrxShadersDepthKeepMixin {

	@Shadow
	@Final
	private LevelTargetBundle targets;

	@Inject(method = "addAlwaysOnTopPass", at = @At("HEAD"), require = 0)
	private void qrx$keepDepth(FrameGraphBuilder frame, FeatureRenderDispatcher.PreparedFrame featureFrame,
			com.mojang.blaze3d.buffers.GpuBufferSlice fog, CallbackInfo ci) {
		if (!QrxShaderPasses.needsLevelDepth() || !featureFrame.hasAnyAlwaysOnTop() || Boolean.getBoolean("qrx.noDepthKeep")) {
			return;
		}
		FramePass pass = frame.addPass("qrx_keep_depth");
		targets.main = pass.readsAndWrites(targets.main);
		ResourceHandle<RenderTarget> main = targets.main;
		pass.executes(() -> {
			RenderTarget target = main.get();
			RenderTarget kept = QrxShaderPasses.keptDepth;
			if (kept == null || kept.width != target.width || kept.height != target.height) {
				if (kept != null) {
					kept.destroyBuffers();
				}
				kept = new com.mojang.blaze3d.pipeline.TextureTarget("QRX_ kept level depth", target.width, target.height, true,
						com.mojang.blaze3d.GpuFormat.RGBA8_UNORM);
				QrxShaderPasses.keptDepth = kept;
			}
			kept.copyDepthFrom(target);
			QrxShaderPasses.depthKept = true;
		});
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.Minecraft")
public abstract class QrxShadersDepthKeepMixin {
	// QRX_ Shaders: Vulkan versions only (QrxMixinPlugin skips it elsewhere).
}
//?}
