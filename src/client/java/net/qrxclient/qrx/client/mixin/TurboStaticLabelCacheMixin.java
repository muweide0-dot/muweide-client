package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.2 {
/*import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/**
 * QRX_ Turbo: a text display keeps its laid-out lines when only its transformation (or another non-text value) changed.
 * Vanilla throws the line cache away on every render-state update; servers animate holograms by sending a new
 * transformation every few ticks (LuckySMP's spawn, 2026-12-12: 99 of 165 text displays), so the lines were split again
 * and - new line objects - QRX_'s GPU text meshes were built again every time. Same text object, same line width: same
 * lines. Off with Turbo. 26.2+ and 1.21.11.
 */
//? if >=26.2 {
/*@Mixin(net.minecraft.world.entity.Display.TextDisplay.class)
public abstract class TurboStaticLabelCacheMixin {

	@Shadow
	private net.minecraft.world.entity.Display.TextDisplay.CachedInfo clientDisplayCache;
	@Shadow
	private net.minecraft.world.entity.Display.TextDisplay.TextRenderState textRenderState;

	@Unique
	private net.minecraft.world.entity.Display.TextDisplay.CachedInfo qrx$keptCache;
	@Unique
	private net.minecraft.world.entity.Display.TextDisplay.TextRenderState qrx$keptState;

	@Inject(method = "updateRenderSubState", at = @At("HEAD"), require = 0)
	private void qrx$keepLines(boolean shouldInterpolate, float progress, CallbackInfo ci) {
		qrx$keptCache = clientDisplayCache;
		qrx$keptState = textRenderState;
	}

	@Inject(method = "updateRenderSubState", at = @At("TAIL"), require = 0)
	private void qrx$restoreLines(boolean shouldInterpolate, float progress, CallbackInfo ci) {
		var old = qrx$keptState;
		var now = textRenderState;
		if (qrx$keptCache != null && old != null && now != null && java.util.Objects.equals(old.text(), now.text()) && old.lineWidth() == now.lineWidth()
				&& net.qrxclient.qrx.client.modules.performance.PerformanceBoostModule.turbo) {
			clientDisplayCache = qrx$keptCache;
		}
		qrx$keptCache = null;
		qrx$keptState = null;
	}
}
*///?} else if >=1.21.11 && <26.1 {
// 1.21.11 (Yarn): the same in TextDisplayEntity.refreshData - lines kept, so GPU text meshes stay keyed on them
@Mixin(net.minecraft.entity.decoration.DisplayEntity.TextDisplayEntity.class)
public abstract class TurboStaticLabelCacheMixin {

	@org.spongepowered.asm.mixin.Shadow
	private net.minecraft.entity.decoration.DisplayEntity.TextDisplayEntity.TextLines textLines;
	@org.spongepowered.asm.mixin.Shadow
	private net.minecraft.entity.decoration.DisplayEntity.TextDisplayEntity.Data data;

	@org.spongepowered.asm.mixin.Unique
	private net.minecraft.entity.decoration.DisplayEntity.TextDisplayEntity.TextLines qrx$keptLines;
	@org.spongepowered.asm.mixin.Unique
	private net.minecraft.entity.decoration.DisplayEntity.TextDisplayEntity.Data qrx$keptData;

	@org.spongepowered.asm.mixin.injection.Inject(method = "refreshData", at = @org.spongepowered.asm.mixin.injection.At("HEAD"), require = 0)
	private void qrx$keepLines(boolean shouldLerp, float lerpProgress, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		qrx$keptLines = textLines;
		qrx$keptData = data;
	}

	@org.spongepowered.asm.mixin.injection.Inject(method = "refreshData", at = @org.spongepowered.asm.mixin.injection.At("TAIL"), require = 0)
	private void qrx$restoreLines(boolean shouldLerp, float lerpProgress, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		var old = qrx$keptData;
		var now = data;
		if (qrx$keptLines != null && old != null && now != null && java.util.Objects.equals(old.text(), now.text()) && old.lineWidth() == now.lineWidth()
				&& net.qrxclient.qrx.client.modules.performance.PerformanceBoostModule.turbo) {
			textLines = qrx$keptLines;
		}
		qrx$keptLines = null;
		qrx$keptData = null;
	}
}
//?} else {
/*@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboStaticLabelCacheMixin {
	// 1.21.11 and 26.2+ only.
}
*///?}
