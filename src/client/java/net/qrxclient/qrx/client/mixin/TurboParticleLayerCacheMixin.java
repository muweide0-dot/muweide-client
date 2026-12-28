package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.1 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/**
 * QRX_ Turbo - particle layer cache: every particle added to the frame's particle state looked its layer's storage up in a
 * HashMap (hash + equals per particle). Particles of one group come in long runs of the same layer, so the last layer and
 * its storage are kept and the map is only asked when the layer changes; cleared with the state each frame. Off with -Dqrx.particleReuse=false.
 */
//? if >=26.1 {
/*@Mixin(net.minecraft.client.renderer.state.level.QuadParticleRenderState.class)
public abstract class TurboParticleLayerCacheMixin {

	@Unique
	private static final boolean ON = !"false".equals(System.getProperty("qrx.particleReuse"));
	@Unique
	private Object qrx$lastLayer;
	@Unique
	private Object qrx$lastStorage;

	// WrapOperation (chains with other mods): the map (via original) is only asked when the layer changes
	@WrapOperation(method = "add", at = @At(value = "INVOKE", target = "Ljava/util/Map;computeIfAbsent(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;"),
			require = 0)
	private Object qrx$lastLayerStorage(java.util.Map<Object, Object> map, Object layer, java.util.function.Function<Object, Object> create,
			Operation<Object> original) {
		if (ON && layer == qrx$lastLayer && qrx$lastStorage != null) {
			return qrx$lastStorage;
		}
		Object storage = original.call(map, layer, create);
		qrx$lastLayer = layer;
		qrx$lastStorage = storage;
		return storage;
	}

	@Inject(method = "clear", at = @At("HEAD"), require = 0)
	private void qrx$forgetLayer(CallbackInfo ci) {
		qrx$lastLayer = null;
		qrx$lastStorage = null;
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboParticleLayerCacheMixin {
	// 26.2+ only.
}
//?}
