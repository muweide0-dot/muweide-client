package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.10 && <26.1 {
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?} else if >=26.1 {
/*import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/**
 * QRX_ Turbo: fonts reloaded - drop every remembered glyph list (see
 * {@link net.qrxclient.qrx.client.modules.performance.FontPrepareMemo}). 26.2+ (QrxMixinPlugin).
 */
//? if >=1.21.10 && <26.1 {
@Mixin(net.minecraft.client.font.FontManager.class)
public abstract class TurboFontReloadMixin {

	@Inject(method = "reload(Lnet/minecraft/client/font/FontManager$ProviderIndex;Lnet/minecraft/util/profiler/Profiler;)V", at = @At("HEAD"))
	private void qrx$dropPreparedText(CallbackInfo ci) {
		net.qrxclient.qrx.client.modules.performance.FontPrepareMemo.clear();
		net.qrxclient.qrx.client.modules.performance.FontStringMemo.clear();
		net.qrxclient.qrx.client.modules.performance.NameTagWidths.clear();
		net.qrxclient.qrx.client.modules.performance.GpuHeldMeshes.clear(); // models are baked again in the same reload
		net.qrxclient.qrx.client.modules.performance.GpuTextMeshes.clear();
		net.qrxclient.qrx.client.modules.performance.GpuModelMeshes.clear();
		net.qrxclient.qrx.client.modules.performance.GpuBlockDisplays.clear();
		net.qrxclient.qrx.client.modules.performance.GpuParticles.clear();
	}
}
//?} else if >=26.2 {
/*@Mixin(net.minecraft.client.gui.font.FontManager.class)
public abstract class TurboFontReloadMixin {

	@Inject(method = "apply", at = @At("HEAD"))
	private void qrx$dropPreparedText(CallbackInfo ci) {
		net.qrxclient.qrx.client.modules.performance.FontPrepareMemo.clear();
		net.qrxclient.qrx.client.modules.performance.FontStringMemo.clear();
		net.qrxclient.qrx.client.modules.performance.NameTagWidths.clear();
		net.qrxclient.qrx.client.modules.performance.GpuHeldMeshes.clear(); // models are baked again in the same reload
		net.qrxclient.qrx.client.modules.performance.GpuTextMeshes.clear();
		net.qrxclient.qrx.client.modules.performance.GpuModelMeshes.clear();
		net.qrxclient.qrx.client.modules.performance.GpuBlockDisplays.clear();
		net.qrxclient.qrx.client.modules.performance.GpuParticles.clear();
	}
}
*///?} else if >=26.1 {
/*// 26.1: kept glyph lists, GPU entities and GPU block displays hold anything a reload replaces
@Mixin(net.minecraft.client.gui.font.FontManager.class)
public abstract class TurboFontReloadMixin {

	@Inject(method = "apply", at = @At("HEAD"))
	private void qrx$dropPreparedText(CallbackInfo ci) {
		net.qrxclient.qrx.client.modules.performance.FontPrepareMemo.clear();
		net.qrxclient.qrx.client.modules.performance.FontStringMemo.clear();
		net.qrxclient.qrx.client.modules.performance.NameTagWidths.clear();
		net.qrxclient.qrx.client.modules.performance.GpuModelMeshes.clear(); // models are baked again in the same reload
		net.qrxclient.qrx.client.modules.performance.GpuBlockDisplays.clear();
		net.qrxclient.qrx.client.modules.performance.GpuParticles.clear();
	}
}
*///?} else if >=1.21.9 && <1.21.11 {
/*// 1.21.10: only GPU entities keep anything that a reload replaces
@Mixin(net.minecraft.client.font.FontManager.class)
public abstract class TurboFontReloadMixin {

	@org.spongepowered.asm.mixin.injection.Inject(method = "reload(Lnet/minecraft/client/font/FontManager$ProviderIndex;Lnet/minecraft/util/profiler/Profiler;)V",
			at = @org.spongepowered.asm.mixin.injection.At("HEAD"))
	private void qrx$dropPreparedText(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		net.qrxclient.qrx.client.modules.performance.GpuModelMeshes.clear(); // models are baked again in the same reload
		net.qrxclient.qrx.client.modules.performance.GpuBlockDisplays.clear();
		net.qrxclient.qrx.client.modules.performance.GpuParticles.clear();
	}
}
*///?} else {
/*@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboFontReloadMixin {
	// 26.2+ only (QrxMixinPlugin skips it elsewhere).
}
*///?}
