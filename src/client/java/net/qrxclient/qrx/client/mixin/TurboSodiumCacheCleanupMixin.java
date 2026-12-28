package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.11 && <26.1 {
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//?} else if >=26.2 {
/*import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
*///?}

/**
 * QRX_ Turbo: Sodium walks its whole cloned-section cache every frame just to expire old entries (3% of the render
 * thread at high FPS). Expiry is measured in seconds, so four times a second is plenty; the cache's size limit is
 * enforced separately when entries are added. Only with Sodium on 26.2+ (QrxMixinPlugin).
 */
//? if >=1.21.11 && <26.1 {
@Mixin(value = net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager.class, remap = false)
public abstract class TurboSodiumCacheCleanupMixin {

	@Unique
	private long qrx$lastCleanup;

	@WrapOperation(method = "cleanupAndFlip", at = @At(value = "INVOKE",
			target = "Lnet/caffeinemc/mods/sodium/client/world/cloned/ClonedChunkSectionCache;cleanup()V"), require = 0)
	private void qrx$cleanupRarely(net.caffeinemc.mods.sodium.client.world.cloned.ClonedChunkSectionCache cache,
			Operation<Void> original) {
		long now = System.nanoTime();
		if (now - qrx$lastCleanup >= 250_000_000L || !net.qrxclient.qrx.client.modules.performance.PerformanceBoostModule.turbo) {
			qrx$lastCleanup = now;
			original.call(cache);
		}
	}
}
//?} else if >=26.2 {
/*@Mixin(value = net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager.class, remap = false)
public abstract class TurboSodiumCacheCleanupMixin {

	@Unique
	private long qrx$lastCleanup;

	@WrapOperation(method = "cleanupAndFlip", at = @At(value = "INVOKE",
			target = "Lnet/caffeinemc/mods/sodium/client/world/cloned/ClonedChunkSectionCache;cleanup()V"), require = 0)
	private void qrx$cleanupRarely(net.caffeinemc.mods.sodium.client.world.cloned.ClonedChunkSectionCache cache,
			Operation<Void> original) {
		long now = System.nanoTime();
		if (now - qrx$lastCleanup >= 250_000_000L || !net.qrxclient.qrx.client.modules.performance.PerformanceBoostModule.turbo) {
			qrx$lastCleanup = now;
			original.call(cache);
		}
	}
}
*///?} else {
/*@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboSodiumCacheCleanupMixin {
	// 26.2+ with Sodium only (QrxMixinPlugin skips it elsewhere).
}
*///?}
