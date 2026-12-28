package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.2 {
/*import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.qrxclient.qrx.client.modules.rendering.QrxShadersModule;
import net.qrxclient.qrx.client.modules.rendering.QrxShadowEntities;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/**
 * QRX_ Shaders: keeps this frame's entity render states for the entity shadow pass - vanilla clears
 * the list right after submitting them, before the shadow pass runs.
 */
//? if >=26.2 {
/*@Mixin(LevelRenderer.class)
public abstract class QrxShadowEntityStatesMixin {

	@Inject(method = "submitFeatures(Lnet/minecraft/client/renderer/state/level/LevelRenderState;Lnet/minecraft/client/renderer/SubmitNodeCollector;Z)V",
			at = @At("HEAD"), require = 1)
	private void qrx$keepEntityStates(LevelRenderState state, net.minecraft.client.renderer.SubmitNodeCollector collector, boolean outlines, CallbackInfo ci) {
		QrxShadowEntities.FRAME_STATES.clear();
		if (QrxShadersModule.entityShadowsActive()) {
			QrxShadowEntities.FRAME_STATES.addAll(state.entityRenderStates);
		}
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.Minecraft")
public abstract class QrxShadowEntityStatesMixin {
	// QRX_ Shaders: 26.2 only for now (QrxMixinPlugin skips it elsewhere).
}
//?}
