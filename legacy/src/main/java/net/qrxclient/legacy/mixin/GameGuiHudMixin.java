package net.qrxclient.legacy.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GameGui;
import net.qrxclient.legacy.feature.Modules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The QRX_ HUD on 1.8.9: drawn at the end of the vanilla HUD. */
@Mixin(GameGui.class)
public abstract class GameGuiHudMixin {

	@Inject(method = "render", at = @At("TAIL"))
	private void qrx$hud(float tickDelta, CallbackInfo ci) {
		net.qrxclient.legacy.feature.PvpModules.CustomCrosshair.draw(Minecraft.getInstance());
		Modules.renderHud(Minecraft.getInstance());
		net.qrxclient.legacy.dev.LegacyBench.frame();
	}
}
