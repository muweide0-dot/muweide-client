package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.1 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?}

/**
 * QRX_ Turbo - the particle frustum check without Particle Core's wrapper cost (see
 * {@link net.qrxclient.qrx.client.modules.performance.ParticleCoreBridge}). Only applied when that mod is installed
 * (QrxMixinPlugin); this wrapper sits outside the mod's own, so while the mod only passes the call on, QRX_ asks the
 * frustum directly and never builds the Operation chain through the mod's handler. Any other case calls the original.
 */
//? if >=26.1 {
/*@Mixin(value = net.minecraft.client.particle.QuadParticleGroup.class, priority = 2000)
public abstract class TurboParticleCullFastMixin {

	@org.spongepowered.asm.mixin.Unique
	private static final boolean qrx$VERIFY = Boolean.getBoolean("qrx.particleCullVerify");

	@Inject(method = "extractRenderState", at = @At("HEAD"), require = 0)
	private void qrx$cullFrame(CallbackInfoReturnable<?> cir) {
		net.qrxclient.qrx.client.modules.performance.ParticleCoreBridge.beginFrame(net.minecraft.client.particle.QuadParticleGroup.class);
	}

	@WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/culling/Frustum;pointInFrustum(DDD)Z"), require = 0)
	private boolean qrx$cull(net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z, Operation<Boolean> original,
			@Local net.minecraft.client.particle.SingleQuadParticle particle) {
		if (net.qrxclient.qrx.client.modules.performance.ParticleCoreBridge.bypass) {
			boolean visible = frustum == null || net.qrxclient.qrx.client.modules.performance.ParticleCoreBridge.blacklisted(particle)
					|| frustum.pointInFrustum(x, y, z);
			if (qrx$VERIFY) {
				// dev check: the mod's own wrapper chain must give the same answer for every particle
				net.qrxclient.qrx.client.modules.performance.ParticleCoreBridge.verified(visible, original.call(frustum, x, y, z));
			}
			return visible;
		}
		return original.call(frustum, x, y, z);
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboParticleCullFastMixin {
	// 26.1+ only.
}
//?}
