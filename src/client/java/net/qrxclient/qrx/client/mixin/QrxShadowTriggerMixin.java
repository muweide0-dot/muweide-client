package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;

/**
 * QRX_ Shaders on 26.3: runs the Sodium shadow pass ({@link net.qrxclient.qrx.client.modules.rendering.QrxShadowPassHook})
 * right before the level's frame graph executes - Sodium has prepared the camera's batches by then, and the terrain
 * pass (which 26.3 opens itself) isn't open yet. 26.2 runs it from Sodium's renderLayer instead.
 */
//? if >=26.3 {
/*@Mixin(net.minecraft.client.renderer.LevelRenderer.class)
public abstract class QrxShadowTriggerMixin {

	@org.spongepowered.asm.mixin.injection.Inject(method = "render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZZ)V",
			at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE",
					target = "Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder;execute(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder$Inspector;)V"),
			require = 0)
	private void qrx$shadowPass(com.mojang.blaze3d.resource.GraphicsResourceAllocator allocator, boolean outline,
			net.minecraft.client.renderer.state.level.CameraRenderState camera, com.mojang.renderpearl.api.buffers.GpuBufferSlice fog,
			org.joml.Vector4f fogColor, boolean sky, boolean consistentDepth, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		if (camera == null || camera.pos == null) {
			return;
		}
		boolean qrx = net.qrxclient.qrx.client.modules.rendering.QrxShadersModule.shadowMapActive();
		boolean pack = net.qrxclient.qrx.client.modules.rendering.ShaderPackTerrain.hook != null;
		if ((qrx || pack)
				&& net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer.instanceNullable() instanceof net.qrxclient.qrx.client.modules.rendering.QrxShadowPassHook hook) {
			if (qrx) {
				hook.qrx$shadowPass(camera.pos.x, camera.pos.y, camera.pos.z);
			}
			if (pack) {
				hook.qrx$packShadowPass(camera.pos.x, camera.pos.y, camera.pos.z);
			}
		}
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.Minecraft")
public abstract class QrxShadowTriggerMixin {
	// QRX_ Shaders: 26.3 only - 26.2 draws the shadow map from Sodium's renderLayer (QrxShadowSodiumMixin).
}
//?}
