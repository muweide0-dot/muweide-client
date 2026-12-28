package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.21.1 has no HUD element registry (Fabric's HudElementRegistry came with 1.21.2+), so the vanilla parts QRX_'s own
 * modules replace - status effect icons, crosshair, boss bars, scoreboard - are skipped here instead. Newer versions do
 * this in {@link net.qrxclient.qrx.client.hud.HudManager#register()}; the class is empty there.
 */
@Mixin(net.minecraft.client.gui.hud.InGameHud.class)
public abstract class VanillaHudGateMixin {
	//? if <1.21.5 {
	/*@org.spongepowered.asm.mixin.injection.Inject(method = "renderStatusEffectOverlay", at = @org.spongepowered.asm.mixin.injection.At("HEAD"), cancellable = true, require = 0)
	private void qrx$effects(net.minecraft.client.gui.DrawContext context, net.minecraft.client.render.RenderTickCounter tick,
			org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		if (net.qrxclient.qrx.client.hud.HudManager.hidesVanillaEffects()) {
			ci.cancel();
		}
	}

	@org.spongepowered.asm.mixin.injection.Inject(method = "renderCrosshair", at = @org.spongepowered.asm.mixin.injection.At("HEAD"), cancellable = true, require = 0)
	private void qrx$crosshair(net.minecraft.client.gui.DrawContext context, net.minecraft.client.render.RenderTickCounter tick,
			org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		if (net.qrxclient.qrx.client.hud.HudManager.drawCustomCrosshair(context)) {
			ci.cancel();
		}
	}

	@org.spongepowered.asm.mixin.injection.Inject(method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V",
			at = @org.spongepowered.asm.mixin.injection.At("HEAD"), cancellable = true, require = 0)
	private void qrx$scoreboard(net.minecraft.client.gui.DrawContext context, net.minecraft.client.render.RenderTickCounter tick,
			org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		if (net.qrxclient.qrx.client.hud.HudManager.hidesVanillaScoreboard()) {
			ci.cancel();
		}
	}

	@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "method_55808", at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/hud/BossBarHud;render(Lnet/minecraft/client/gui/DrawContext;)V"), require = 0)
	private void qrx$bossBar(net.minecraft.client.gui.hud.BossBarHud bars, net.minecraft.client.gui.DrawContext context,
			com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
		if (!net.qrxclient.qrx.client.hud.HudManager.hidesVanillaBossBar()) {
			original.call(bars, context);
		}
	}
	*///?}
}
