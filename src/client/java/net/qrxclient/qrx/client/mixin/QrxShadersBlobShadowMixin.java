package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.2 {
/*import net.minecraft.client.renderer.SubmitNodeStorage;
import net.qrxclient.qrx.client.modules.rendering.QrxShadersModule;
import net.qrxclient.qrx.client.modules.rendering.QrxShadowMap;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/**
 * QRX_ Shaders: vanilla's round blob under each entity steps aside while real entity shadows are
 * in the sun shadow map (it showed as a dark disc inside your own shadow).
 */
//? if >=26.2 {
/*@Mixin(SubmitNodeStorage.class)
public abstract class QrxShadersBlobShadowMixin {

	@Inject(method = "submitShadow", at = @At("HEAD"), cancellable = true)
	private void qrx$noBlobShadow(CallbackInfo ci) {
		if (QrxShadowMap.valid && QrxShadersModule.entityShadowsActive()) {
			ci.cancel();
		}
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.Minecraft")
public abstract class QrxShadersBlobShadowMixin {
	// QRX_ Shaders: 26.2 only for now (QrxMixinPlugin skips it elsewhere).
}
//?}
