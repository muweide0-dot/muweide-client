package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.21.11 on QRX_'s Vulkan renderer: a shader pack's sun/moon uniforms read the sky state vanilla extracts each frame
 * (26.1 reads it in VkPackFramesMixin, 26.2+ in QrxShadersSkyMixin). Only applied on 1.21.11 (QrxMixinPlugin).
 */
//? if >=1.21.11 && <26.1 {
@Mixin(net.minecraft.client.render.SkyRendering.class)
public abstract class VkPackSkyMixin {

	@org.spongepowered.asm.mixin.injection.Inject(method = "updateRenderState", at = @org.spongepowered.asm.mixin.injection.At("RETURN"), require = 0)
	private void qrx$captureSky(net.minecraft.client.world.ClientWorld world, float tickProgress, net.minecraft.client.render.Camera camera,
			net.minecraft.client.render.state.SkyRenderState state, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		net.qrxclient.qrx.client.modules.rendering.QrxShadersModule.captureSky(state.sunAngle, state.skyColor,
				state.moonPhase == null ? 0 : state.moonPhase.ordinal());
	}
}
//?} else {
/*@Mixin(targets = "net.minecraft.client.Minecraft")
public abstract class VkPackSkyMixin {
	// 1.21.11 only (QrxMixinPlugin skips it elsewhere).
}
*///?}
