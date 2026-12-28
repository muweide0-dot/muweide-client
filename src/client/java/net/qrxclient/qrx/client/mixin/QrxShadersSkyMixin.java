package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.2 {
/*import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.qrxclient.qrx.client.modules.rendering.QrxShadersModule;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/**
 * QRX_ Shaders: hands the sun angle, sky colour and moon phase to the shaders, and - while the
 * shader sky is on - skips vanilla's sun, moon, stars and sunrise fan, which the pack's sky shader
 * draws itself (procedural sun, phased moon, twinkling stars, aurora).
 */
//? if >=26.2 {
/*@Mixin(SkyRenderer.class)
public abstract class QrxShadersSkyMixin {

	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void qrx$captureSky(net.minecraft.client.multiplayer.ClientLevel level, float partialTick, net.minecraft.client.Camera camera,
			SkyRenderState state, CallbackInfo ci) {
		QrxShadersModule.captureSky(state.sunAngle, net.qrxclient.qrx.client.modules.rendering.QrxShaderCompat.skyColor(state), state.moonPhase == null ? 0 : state.moonPhase.ordinal());
	}

	@Inject(method = {"renderSunMoonAndStars", "renderSunriseAndSunset"}, at = @At("HEAD"), cancellable = true)
	private void qrx$shaderSkyDrawsThese(CallbackInfo ci) {
		if (QrxShadersModule.skyActive()) {
			ci.cancel();
		}
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.Minecraft")
public abstract class QrxShadersSkyMixin {
	// QRX_ Shaders: 26.2 only for now (QrxMixinPlugin skips it elsewhere).
}
//?}
